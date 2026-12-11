#!/usr/bin/env python3
"""Zero-dependency local Figma Bridge MCP server (MCP stdio + RFC 6455 WebSocket)."""

import base64
import hashlib
import json
import os
import socket
import struct
import sys
import threading
import uuid
from pathlib import Path
from typing import Any, Dict, Optional, Tuple


WS_MAGIC = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11"
DEFAULT_PORT = int(os.environ.get("FIGMA_BRIDGE_PORT", "3055"))
DEFAULT_HOST = os.environ.get("FIGMA_BRIDGE_HOST", "127.0.0.1")


LOG_FILE = Path(__file__).with_name("bridge.log")


def log(msg: str) -> None:
    line = f"[figma-bridge-mcp] {msg}\n"
    sys.stderr.write(line)
    sys.stderr.flush()
    try:
        with LOG_FILE.open("a", encoding="utf-8") as fh:
            fh.write(line)
    except OSError:
        pass


class WebSocketBridge:
    """Minimal RFC 6455 WebSocket server bridging RPC calls to the Figma plugin UI."""

    def __init__(self, host: str = DEFAULT_HOST, port: int = DEFAULT_PORT) -> None:
        self.host = host
        self.port = port
        self._lock = threading.Lock()
        self._send_lock = threading.Lock()
        self._client_sock: Optional[socket.socket] = None
        self._pending: Dict[str, Tuple[threading.Event, Dict[str, Any]]] = {}
        self._server_socks: list[socket.socket] = []
        self._stop = threading.Event()

    def start(self) -> int:
        srv = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
        srv.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
        srv.bind((self.host, self.port))
        srv.listen(4)
        self.port = srv.getsockname()[1]
        self._server_socks.append(srv)
        threading.Thread(target=self._accept_loop, args=(srv,), daemon=True).start()

        if self.host in ("127.0.0.1", "localhost"):
            try:
                srv6 = socket.socket(socket.AF_INET6, socket.SOCK_STREAM)
                srv6.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
                srv6.setsockopt(socket.IPPROTO_IPV6, socket.IPV6_V6ONLY, 1)
                srv6.bind(("::1", self.port))
                srv6.listen(4)
                self._server_socks.append(srv6)
                threading.Thread(target=self._accept_loop, args=(srv6,), daemon=True).start()
            except OSError:
                pass

        log(f"WebSocket bridge listening on ws://localhost:{self.port}")
        return self.port

    def stop(self) -> None:
        self._stop.set()
        with self._lock:
            if self._client_sock is not None:
                try:
                    self._client_sock.close()
                except OSError:
                    pass
                self._client_sock = None
        for srv in self._server_socks:
            try:
                srv.close()
            except OSError:
                pass

    def is_connected(self) -> bool:
        with self._lock:
            return self._client_sock is not None

    def _accept_loop(self, srv: socket.socket) -> None:
        while not self._stop.is_set():
            try:
                conn, addr = srv.accept()
            except OSError:
                break
            t = threading.Thread(target=self._handle_client, args=(conn, addr), daemon=True)
            t.start()

    def _handle_client(self, conn: socket.socket, addr: Tuple[str, int]) -> None:
        try:
            if not self._perform_handshake(conn):
                conn.close()
                return
            log(f"Figma plugin connected from {addr[0]}:{addr[1]}")
            with self._lock:
                old = self._client_sock
                self._client_sock = conn
                if old is not None and old is not conn:
                    try:
                        old.close()
                    except OSError:
                        pass

            fragments: bytearray = bytearray()
            while not self._stop.is_set():
                opcode, payload = self._recv_frame(conn)
                if opcode is None:
                    break
                if opcode == 0x8:  # Close
                    break
                if opcode == 0x9:  # Ping
                    self._send_frame(conn, 0xA, payload)
                    continue
                if opcode == 0xA:  # Pong
                    continue
                if opcode in (0x1, 0x2, 0x0):
                    fragments.extend(payload)
                    # Wait for FIN bit handled in _recv_frame; _recv_frame returns full message
                    text = fragments.decode("utf-8", errors="replace")
                    fragments.clear()
                    self._on_message(text)
        except (OSError, ValueError) as exc:
            log(f"WebSocket client closed: {exc}")
        finally:
            with self._lock:
                if self._client_sock is conn:
                    self._client_sock = None
            try:
                conn.close()
            except OSError:
                pass

    def _perform_handshake(self, conn: socket.socket) -> bool:
        data = b""
        while b"\r\n\r\n" not in data:
            chunk = conn.recv(4096)
            if not chunk:
                return False
            data += chunk
            if len(data) > 16384:
                return False

        header_text = data.split(b"\r\n\r\n", 1)[0].decode("latin-1")
        key = None
        for line in header_text.split("\r\n")[1:]:
            if ":" in line:
                k, v = line.split(":", 1)
                if k.strip().lower() == "sec-websocket-key":
                    key = v.strip()
                    break
        if not key:
            return False

        accept = base64.b64encode(
            hashlib.sha1((key + WS_MAGIC).encode("ascii")).digest()
        ).decode("ascii")
        resp = (
            "HTTP/1.1 101 Switching Protocols\r\n"
            "Upgrade: websocket\r\n"
            "Connection: Upgrade\r\n"
            f"Sec-WebSocket-Accept: {accept}\r\n\r\n"
        )
        conn.sendall(resp.encode("ascii"))
        return True

    def _recv_exact(self, conn: socket.socket, n: int) -> Optional[bytes]:
        buf = bytearray()
        while len(buf) < n:
            chunk = conn.recv(n - len(buf))
            if not chunk:
                return None
            buf.extend(chunk)
        return bytes(buf)

    def _recv_frame(self, conn: socket.socket) -> Tuple[Optional[int], bytes]:
        assembled = bytearray()
        first_opcode: Optional[int] = None
        while True:
            hdr = self._recv_exact(conn, 2)
            if hdr is None:
                return None, b""
            b1, b2 = hdr[0], hdr[1]
            fin = bool(b1 & 0x80)
            opcode = b1 & 0x0F
            if first_opcode is None and opcode != 0x0:
                first_opcode = opcode
            masked = bool(b2 & 0x80)
            length = b2 & 0x7F
            if length == 126:
                ext = self._recv_exact(conn, 2)
                if ext is None:
                    return None, b""
                length = struct.unpack("!H", ext)[0]
            elif length == 127:
                ext = self._recv_exact(conn, 8)
                if ext is None:
                    return None, b""
                length = struct.unpack("!Q", ext)[0]

            mask_key = self._recv_exact(conn, 4) if masked else b""
            if masked and mask_key is None:
                return None, b""

            payload = self._recv_exact(conn, length) if length > 0 else b""
            if length > 0 and payload is None:
                return None, b""

            if masked and payload:
                payload = bytes(b ^ mask_key[i % 4] for i, b in enumerate(payload))

            if opcode in (0x8, 0x9, 0xA):
                return opcode, payload

            assembled.extend(payload)
            if fin:
                return first_opcode if first_opcode is not None else opcode, bytes(assembled)

    def _send_frame(self, conn: socket.socket, opcode: int, payload: bytes) -> None:
        header = bytearray([0x80 | (opcode & 0x0F)])
        length = len(payload)
        if length < 126:
            header.append(length)
        elif length < 65536:
            header.append(126)
            header.extend(struct.pack("!H", length))
        else:
            header.append(127)
            header.extend(struct.pack("!Q", length))
        with self._send_lock:
            conn.sendall(bytes(header) + payload)

    def _on_message(self, text: str) -> None:
        try:
            msg = json.loads(text)
        except json.JSONDecodeError:
            return
        req_id = msg.get("id")
        if not req_id:
            return
        with self._lock:
            entry = self._pending.pop(req_id, None)
        if entry is not None:
            ev, box = entry
            box["response"] = msg
            ev.set()

    def call(self, method: str, params: Optional[Dict[str, Any]] = None, timeout: float = 30.0) -> Any:
        with self._lock:
            conn = self._client_sock
        if conn is None:
            raise RuntimeError(
                f"No Figma plugin connected on ws://{self.host}:{self.port}. "
                "Open Figma Desktop -> Plugins -> Development -> Dayline Local MCP Bridge."
            )

        req_id = str(uuid.uuid4())
        ev = threading.Event()
        box: Dict[str, Any] = {}
        with self._lock:
            self._pending[req_id] = (ev, box)

        payload = json.dumps({"id": req_id, "method": method, "params": params or {}}).encode("utf-8")
        try:
            with self._lock:
                if self._client_sock is not conn:
                    raise RuntimeError("Figma plugin disconnected before sending request.")
                self._send_frame(conn, 0x1, payload)
        except OSError as exc:
            with self._lock:
                self._pending.pop(req_id, None)
            raise RuntimeError(f"Failed sending to Figma plugin: {exc}") from exc

        if not ev.wait(timeout):
            with self._lock:
                self._pending.pop(req_id, None)
            raise TimeoutError(f"Timed out waiting for Figma plugin response to {method}")

        resp = box.get("response", {})
        if resp.get("error"):
            raise RuntimeError(str(resp["error"]))
        return resp.get("result")


TOOLS = [
    {
        "name": "figma_bridge_status",
        "description": "Check whether Figma Desktop is connected to the local WebSocket bridge and inspect the open file, active page, and selection.",
        "inputSchema": {
            "type": "object",
            "properties": {},
            "additionalProperties": False,
        },
    },
    {
        "name": "figma_get_pages",
        "description": "List all pages (id and name) in the currently open Figma document.",
        "inputSchema": {
            "type": "object",
            "properties": {},
            "additionalProperties": False,
        },
    },
    {
        "name": "figma_get_selection",
        "description": "Get detailed layout, typography, colors, borders, and children for the currently selected node(s) in Figma Desktop.",
        "inputSchema": {
            "type": "object",
            "properties": {
                "depth": {
                    "type": "integer",
                    "description": "Maximum child tree depth to serialize (default 4).",
                    "default": 4,
                }
            },
            "additionalProperties": False,
        },
    },
    {
        "name": "figma_get_node",
        "description": "Get detailed design specs (bounds, auto-layout, spacing, fills, strokes, radii, effects, text, children) for a Figma node or page ID.",
        "inputSchema": {
            "type": "object",
            "properties": {
                "nodeId": {
                    "type": "string",
                    "description": "Node or page ID, e.g. '4:22' or '4-22'.",
                },
                "depth": {
                    "type": "integer",
                    "description": "Maximum child tree depth to serialize (default 6).",
                    "default": 6,
                },
            },
            "required": ["nodeId"],
            "additionalProperties": False,
        },
    },
    {
        "name": "figma_get_variables",
        "description": "Fetch all local Figma variable collections, variables, paint styles, text styles, and effect styles.",
        "inputSchema": {
            "type": "object",
            "properties": {},
            "additionalProperties": False,
        },
    },
    {
        "name": "figma_set_page",
        "description": "Switch the active page in Figma Desktop to the given pageId.",
        "inputSchema": {
            "type": "object",
            "properties": {
                "pageId": {
                    "type": "string",
                    "description": "Target page ID, e.g. '4:22'.",
                }
            },
            "required": ["pageId"],
            "additionalProperties": False,
        },
    },
    {
        "name": "figma_create_nodes",
        "description": "Draw a new design on the current Figma page from a JSON layout spec file. Only adds layers; never edits or deletes existing ones.",
        "inputSchema": {
            "type": "object",
            "properties": {
                "specPath": {
                    "type": "string",
                    "description": "Absolute path of the JSON spec, e.g. written by designs/cleanai.py.",
                },
                "x": {"type": "number", "description": "Canvas x position (default 0).", "default": 0},
                "y": {"type": "number", "description": "Canvas y position (default 0).", "default": 0},
            },
            "required": ["specPath"],
            "additionalProperties": False,
        },
    },
    {
        "name": "figma_export_node",
        "description": "Export a Figma node or frame as PNG, SVG, or JPG. Optionally save directly to savePath on disk.",
        "inputSchema": {
            "type": "object",
            "properties": {
                "nodeId": {
                    "type": "string",
                    "description": "Node ID to export, e.g. '4:2324'.",
                },
                "format": {
                    "type": "string",
                    "enum": ["PNG", "SVG", "JPG"],
                    "default": "PNG",
                },
                "scale": {
                    "type": "number",
                    "description": "Raster export scale multiplier (default 2).",
                    "default": 2,
                },
                "savePath": {
                    "type": "string",
                    "description": "Optional absolute file path to write the exported bytes.",
                },
            },
            "required": ["nodeId"],
            "additionalProperties": False,
        },
    },
]


def handle_tool_call(bridge: WebSocketBridge, name: str, args: Dict[str, Any]) -> Dict[str, Any]:
    try:
        if name == "figma_bridge_status":
            if not bridge.is_connected():
                return {
                    "content": [{
                        "type": "text",
                        "text": json.dumps({
                            "connected": False,
                            "wsUrl": f"ws://{bridge.host}:{bridge.port}",
                            "hint": "Run 'Dayline Local MCP Bridge' from Plugins > Development in Figma Desktop.",
                        }, indent=2),
                    }]
                }
            info = bridge.call("ping")
            return {
                "content": [{
                    "type": "text",
                    "text": json.dumps({"connected": True, **info}, indent=2),
                }]
            }

        if name == "figma_get_pages":
            res = bridge.call("get_pages")
            return {"content": [{"type": "text", "text": json.dumps(res, indent=2)}]}

        if name == "figma_get_selection":
            res = bridge.call("get_selection", {"depth": args.get("depth", 4)})
            return {"content": [{"type": "text", "text": json.dumps(res, indent=2)}]}

        if name == "figma_get_node":
            res = bridge.call("get_node", {"nodeId": args["nodeId"], "depth": args.get("depth", 6)})
            return {"content": [{"type": "text", "text": json.dumps(res, indent=2)}]}

        if name == "figma_get_variables":
            res = bridge.call("get_variables")
            return {"content": [{"type": "text", "text": json.dumps(res, indent=2)}]}

        if name == "figma_set_page":
            res = bridge.call("set_page", {"pageId": args["pageId"]})
            return {"content": [{"type": "text", "text": json.dumps(res, indent=2)}]}

        if name == "figma_create_nodes":
            spec = json.loads(Path(args["specPath"]).read_text(encoding="utf-8"))
            res = bridge.call(
                "create_nodes",
                {"spec": spec, "x": args.get("x", 0), "y": args.get("y", 0)},
                timeout=120.0,
            )
            return {"content": [{"type": "text", "text": json.dumps(res, indent=2)}]}

        if name == "figma_export_node":
            fmt = str(args.get("format", "PNG")).upper()
            res = bridge.call(
                "export_node",
                {
                    "nodeId": args["nodeId"],
                    "format": fmt,
                    "scale": args.get("scale", 2),
                },
                timeout=60.0,
            )
            raw = base64.b64decode(res["base64"])
            save_path = args.get("savePath")
            if save_path:
                out_path = Path(save_path)
                out_path.parent.mkdir(parents=True, exist_ok=True)
                out_path.write_bytes(raw)
                return {
                    "content": [{
                        "type": "text",
                        "text": json.dumps({
                            "saved": str(out_path),
                            "nodeId": res["nodeId"],
                            "name": res["name"],
                            "format": fmt,
                            "byteLength": len(raw),
                        }, indent=2),
                    }]
                }

            if fmt == "SVG":
                return {"content": [{"type": "text", "text": raw.decode("utf-8", errors="replace")}]}

            mime = "image/jpeg" if fmt == "JPG" else "image/png"
            return {
                "content": [
                    {
                        "type": "text",
                        "text": json.dumps({
                            "nodeId": res["nodeId"],
                            "name": res["name"],
                            "width": res.get("width"),
                            "height": res.get("height"),
                            "byteLength": len(raw),
                        }),
                    },
                    {"type": "image", "data": res["base64"], "mimeType": mime},
                ]
            }

        return {
            "isError": True,
            "content": [{"type": "text", "text": f"Unknown tool: {name}"}],
        }
    except Exception as exc:
        return {
            "isError": True,
            "content": [{"type": "text", "text": str(exc)}],
        }


def write_rpc(obj: Dict[str, Any]) -> None:
    line = json.dumps(obj, separators=(",", ":")) + "\n"
    sys.stdout.write(line)
    sys.stdout.flush()


def run_mcp_stdio(bridge: WebSocketBridge) -> None:
    while True:
        raw_line = sys.stdin.readline()
        if not raw_line:
            break
        line = raw_line.strip()
        if not line:
            continue
        try:
            req = json.loads(line)
        except json.JSONDecodeError as exc:
            log(f"Invalid JSON on stdin: {exc}")
            continue

        req_id = req.get("id")
        method = req.get("method")
        params = req.get("params") or {}

        if method == "initialize":
            client_version = params.get("protocolVersion") or "2024-11-05"
            write_rpc({
                "jsonrpc": "2.0",
                "id": req_id,
                "result": {
                    "protocolVersion": client_version,
                    "capabilities": {"tools": {}},
                    "serverInfo": {"name": "figma-bridge-mcp", "version": "1.0.0"},
                },
            })
        elif method == "notifications/initialized":
            continue
        elif method == "ping":
            if req_id is not None:
                write_rpc({"jsonrpc": "2.0", "id": req_id, "result": {}})
        elif method == "tools/list":
            write_rpc({"jsonrpc": "2.0", "id": req_id, "result": {"tools": TOOLS}})
        elif method == "tools/call":
            tool_name = params.get("name", "")
            tool_args = params.get("arguments") or {}
            result = handle_tool_call(bridge, tool_name, tool_args)
            write_rpc({"jsonrpc": "2.0", "id": req_id, "result": result})
        elif req_id is not None:
            write_rpc({
                "jsonrpc": "2.0",
                "id": req_id,
                "error": {"code": -32601, "message": f"Method not found: {method}"},
            })


def main() -> None:
    log("Starting figma-bridge-mcp...")
    bridge = WebSocketBridge(host=DEFAULT_HOST, port=DEFAULT_PORT)
    try:
        bridge.start()
        run_mcp_stdio(bridge)
    except Exception as exc:
        log(f"Fatal error: {exc}")
        raise
    finally:
        bridge.stop()
        log("Stopped figma-bridge-mcp.")


if __name__ == "__main__":
    main()
