#!/usr/bin/env python3
"""End-to-end test for the local Figma Bridge MCP stdio + WebSocket server."""

import base64
import hashlib
import json
import os
import socket
import struct
import subprocess
import sys
import tempfile
import threading
import time
from pathlib import Path

WS_MAGIC = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11"
SERVER_PATH = Path(__file__).with_name("server.py")


def find_free_port() -> int:
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as s:
        s.bind(("127.0.0.1", 0))
        return s.getsockname()[1]


def ws_recv_frame(sock: socket.socket):
    hdr = sock.recv(2)
    while len(hdr) < 2:
        hdr += sock.recv(2 - len(hdr))
    opcode = hdr[0] & 0x0F
    length = hdr[1] & 0x7F
    if length == 126:
        length = struct.unpack("!H", sock.recv(2))[0]
    elif length == 127:
        length = struct.unpack("!Q", sock.recv(8))[0]
    buf = bytearray()
    while len(buf) < length:
        buf.extend(sock.recv(length - len(buf)))
    return opcode, bytes(buf)


def ws_send_masked_text(sock: socket.socket, text: str) -> None:
    payload = text.encode("utf-8")
    mask = b"\x12\x34\x56\x78"
    header = bytearray([0x81])
    n = len(payload)
    if n < 126:
        header.append(0x80 | n)
    elif n < 65536:
        header.append(0x80 | 126)
        header.extend(struct.pack("!H", n))
    else:
        header.append(0x80 | 127)
        header.extend(struct.pack("!Q", n))
    header.extend(mask)
    masked = bytes(b ^ mask[i % 4] for i, b in enumerate(payload))
    sock.sendall(bytes(header) + masked)


def run_test() -> None:
    port = find_free_port()
    env = os.environ.copy()
    env["FIGMA_BRIDGE_PORT"] = str(port)
    proc = subprocess.Popen(
        [sys.executable, str(SERVER_PATH)],
        stdin=subprocess.PIPE,
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        text=True,
        env=env,
    )
    assert proc.stdin and proc.stdout

    def rpc(req):
        proc.stdin.write(json.dumps(req) + "\n")
        proc.stdin.flush()
        if "id" not in req:
            return None
        line = proc.stdout.readline()
        assert line, f"EOF waiting for response to {req}"
        return json.loads(line)

    try:
        init = rpc({"jsonrpc": "2.0", "id": 1, "method": "initialize", "params": {"protocolVersion": "2024-11-05"}})
        assert init["result"]["serverInfo"]["name"] == "figma-bridge-mcp"
        rpc({"jsonrpc": "2.0", "method": "notifications/initialized"})

        tools = rpc({"jsonrpc": "2.0", "id": 2, "method": "tools/list"})
        tool_names = {t["name"] for t in tools["result"]["tools"]}
        assert {"figma_bridge_status", "figma_get_pages", "figma_get_node", "figma_export_node"}.issubset(tool_names)

        # Disconnected status check
        disconnected = rpc({
            "jsonrpc": "2.0",
            "id": 3,
            "method": "tools/call",
            "params": {"name": "figma_bridge_status", "arguments": {}},
        })
        assert json.loads(disconnected["result"]["content"][0]["text"])["connected"] is False

        # Connect simulated Figma plugin WebSocket client
        ws = socket.create_connection(("127.0.0.1", port), timeout=5)
        key = base64.b64encode(os.urandom(16)).decode("ascii")
        ws.sendall(
            (
                f"GET / HTTP/1.1\r\n"
                f"Host: 127.0.0.1:{port}\r\n"
                f"Upgrade: websocket\r\n"
                f"Connection: Upgrade\r\n"
                f"Sec-WebSocket-Key: {key}\r\n"
                f"Sec-WebSocket-Version: 13\r\n\r\n"
            ).encode("ascii")
        )
        handshake = ws.recv(4096).decode("latin-1")
        expected_accept = base64.b64encode(hashlib.sha1((key + WS_MAGIC).encode("ascii")).digest()).decode("ascii")
        assert f"Sec-WebSocket-Accept: {expected_accept}" in handshake

        large_payload = b"PNGDATA_" * 12000  # >96 KB to verify 64-bit / >64KB WebSocket framing

        def plugin_loop():
            while True:
                try:
                    opcode, raw = ws_recv_frame(ws)
                except OSError:
                    break
                if opcode != 1:
                    break
                req = json.loads(raw.decode("utf-8"))
                method = req["method"]
                if method == "ping":
                    result = {"fileName": "Dayline", "currentPageId": "4:22", "currentPageName": "5 · Capture", "selection": []}
                elif method == "export_node":
                    result = {
                        "nodeId": req["params"]["nodeId"],
                        "name": "Capture",
                        "format": "PNG",
                        "width": 402,
                        "height": 874,
                        "byteLength": len(large_payload),
                        "base64": base64.b64encode(large_payload).decode("ascii"),
                    }
                else:
                    result = {"ok": True}
                ws_send_masked_text(ws, json.dumps({"id": req["id"], "result": result, "error": None}))

        t = threading.Thread(target=plugin_loop, daemon=True)
        t.start()
        time.sleep(0.1)

        connected = rpc({
            "jsonrpc": "2.0",
            "id": 4,
            "method": "tools/call",
            "params": {"name": "figma_bridge_status", "arguments": {}},
        })
        status_json = json.loads(connected["result"]["content"][0]["text"])
        assert status_json["connected"] is True
        assert status_json["fileName"] == "Dayline"

        with tempfile.TemporaryDirectory() as tmp:
            out_file = Path(tmp) / "capture.png"
            exported = rpc({
                "jsonrpc": "2.0",
                "id": 5,
                "method": "tools/call",
                "params": {
                    "name": "figma_export_node",
                    "arguments": {"nodeId": "4:2324", "format": "PNG", "savePath": str(out_file)},
                },
            })
            exp_json = json.loads(exported["result"]["content"][0]["text"])
            assert exp_json["byteLength"] == len(large_payload)
            assert out_file.read_bytes() == large_payload

        ws.close()
        print("ALL BRIDGE MCP TESTS PASSED")
    finally:
        proc.stdin.close()
        proc.wait(timeout=5)


if __name__ == "__main__":
    run_test()
