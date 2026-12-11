# Dayline Local Figma Bridge MCP

Zero-dependency local MCP server (`python3` stdlib) + Figma Desktop plugin (`manifest.json`).

## 1. Import the Plugin Manifest in Figma Desktop

1. Open **Figma Desktop** and open your design file.
2. Go to **Plugins → Development → Import plugin from manifest...**
3. Select:
   `/Users/dhruv/Development/Projects/DayFrames/figma-bridge-mcp/plugin/manifest.json`

## 2. Add the MCP Server to Antigravity (`~/.gemini/config/mcp_config.json`)

```json
{
  "mcpServers": {
    "figma-bridge": {
      "command": "/usr/bin/python3",
      "args": [
        "/Users/dhruv/Development/Projects/DayFrames/figma-bridge-mcp/server.py"
      ]
    }
  }
}
```

*(Optionally set `"env": { "FIGMA_BRIDGE_PORT": "3055" }` if you need a custom port.)*

## 3. Connect & Use

1. Restart/reload MCP servers in your client so `figma-bridge` launches and listens on `ws://127.0.0.1:3055`.
2. In Figma Desktop, run **Plugins → Development → Dayline Local MCP Bridge**.
3. The plugin panel will switch to **Connected**.

### Available MCP Tools
- `figma_bridge_status` — Verify plugin connection, open file name, active page, and selection.
- `figma_get_pages` — List all pages in the open document.
- `figma_get_selection` — Read layout, styles, typography, and children of the current selection.
- `figma_get_node` — Deep-read any page or frame (`nodeId`, `depth`).
- `figma_get_variables` — Read local variables, collections, paint styles, text styles, and effect styles.
- `figma_set_page` — Switch active Figma page.
- `figma_create_nodes` — Draw a new design from a JSON layout spec (`specPath`, `x`, `y`). Adds layers only.
- `figma_export_node` — Export any node as `PNG`, `SVG`, or `JPG` (and optionally save to `savePath`).
