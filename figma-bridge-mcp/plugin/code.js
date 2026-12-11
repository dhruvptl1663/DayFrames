figma.showUI(__html__, { width: 290, height: 155, themeColors: true });

const BASE64_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";

function uint8ToBase64(bytes) {
  let out = "";
  const len = bytes.length;
  for (let i = 0; i < len; i += 3) {
    const b0 = bytes[i];
    const b1 = i + 1 < len ? bytes[i + 1] : 0;
    const b2 = i + 2 < len ? bytes[i + 2] : 0;
    const n = (b0 << 16) | (b1 << 8) | b2;
    out += BASE64_CHARS[(n >> 18) & 63];
    out += BASE64_CHARS[(n >> 12) & 63];
    out += i + 1 < len ? BASE64_CHARS[(n >> 6) & 63] : "=";
    out += i + 2 < len ? BASE64_CHARS[n & 63] : "=";
  }
  return out;
}

function safeVal(val) {
  if (val === undefined || val === null) return null;
  if (typeof val === "symbol") return "MIXED";
  return val;
}

function rgbaToHex(color, opacity) {
  if (!color) return null;
  const r = Math.round((color.r || 0) * 255);
  const g = Math.round((color.g || 0) * 255);
  const b = Math.round((color.b || 0) * 255);
  const a = opacity !== undefined ? opacity : (color.a !== undefined ? color.a : 1);
  const hex =
    "#" +
    [r, g, b].map((c) => c.toString(16).padStart(2, "0")).join("").toUpperCase();
  if (a < 0.999) {
    return hex + Math.round(a * 255).toString(16).padStart(2, "0").toUpperCase();
  }
  return hex;
}

function serializePaints(paints) {
  if (!paints || typeof paints === "symbol") return safeVal(paints);
  if (!Array.isArray(paints)) return null;
  return paints
    .filter((p) => p && p.visible !== false)
    .map((p) => {
      const out = { type: p.type, opacity: p.opacity !== undefined ? p.opacity : 1 };
      if (p.type === "SOLID" && p.color) {
        out.hex = rgbaToHex(p.color, p.opacity);
      } else if (p.gradientStops) {
        out.gradientStops = p.gradientStops.map((s) => ({
          position: s.position,
          hex: rgbaToHex(s.color),
        }));
      } else if (p.imageHash) {
        out.imageHash = p.imageHash;
        out.scaleMode = p.scaleMode;
      }
      return out;
    });
}

function serializeEffects(effects) {
  if (!effects || !Array.isArray(effects)) return [];
  return effects
    .filter((e) => e && e.visible !== false)
    .map((e) => ({
      type: e.type,
      radius: e.radius,
      spread: e.spread,
      offset: e.offset || null,
      hex: e.color ? rgbaToHex(e.color) : null,
    }));
}

async function serializeNode(node, depth, maxDepth) {
  if (!node) return null;
  const out = {
    id: node.id,
    name: node.name,
    type: node.type,
  };
  if ("visible" in node) out.visible = node.visible;
  if ("opacity" in node && node.opacity !== 1) out.opacity = node.opacity;
  if ("x" in node) out.x = Math.round(node.x * 100) / 100;
  if ("y" in node) out.y = Math.round(node.y * 100) / 100;
  if ("width" in node) out.width = Math.round(node.width * 100) / 100;
  if ("height" in node) out.height = Math.round(node.height * 100) / 100;
  if ("rotation" in node && node.rotation) out.rotation = Math.round(node.rotation * 100) / 100;

  if ("layoutMode" in node && node.layoutMode && node.layoutMode !== "NONE") {
    out.layout = {
      mode: node.layoutMode,
      itemSpacing: node.itemSpacing,
      paddingTop: node.paddingTop,
      paddingRight: node.paddingRight,
      paddingBottom: node.paddingBottom,
      paddingLeft: node.paddingLeft,
      primaryAxisAlignItems: node.primaryAxisAlignItems,
      counterAxisAlignItems: node.counterAxisAlignItems,
    };
  }

  if ("cornerRadius" in node) {
    const cr = safeVal(node.cornerRadius);
    if (cr === "MIXED") {
      out.cornerRadii = {
        topLeft: node.topLeftRadius,
        topRight: node.topRightRadius,
        bottomRight: node.bottomRightRadius,
        bottomLeft: node.bottomLeftRadius,
      };
    } else if (cr) {
      out.cornerRadius = cr;
    }
  }

  if ("fills" in node) {
    const fills = serializePaints(node.fills);
    if (fills && (!Array.isArray(fills) || fills.length > 0)) out.fills = fills;
  }
  if ("strokes" in node) {
    const strokes = serializePaints(node.strokes);
    if (strokes && (!Array.isArray(strokes) || strokes.length > 0)) {
      out.strokes = strokes;
      out.strokeWeight = safeVal(node.strokeWeight);
    }
  }
  if ("effects" in node) {
    const effects = serializeEffects(node.effects);
    if (effects.length > 0) out.effects = effects;
  }

  if (node.type === "TEXT") {
    out.characters = node.characters;
    out.fontSize = safeVal(node.fontSize);
    out.fontName = safeVal(node.fontName);
    out.lineHeight = safeVal(node.lineHeight);
    out.letterSpacing = safeVal(node.letterSpacing);
    out.textAlignHorizontal = node.textAlignHorizontal;
  }

  if (node.type === "INSTANCE") {
    try {
      const mc = await node.getMainComponentAsync();
      if (mc) out.mainComponent = { id: mc.id, name: mc.name };
    } catch (_) {}
  }

  if ("children" in node && Array.isArray(node.children)) {
    if (depth < maxDepth) {
      out.children = await Promise.all(
        node.children.map((c) => serializeNode(c, depth + 1, maxDepth))
      );
    } else {
      out.childCount = node.children.length;
    }
  }
  return out;
}

async function resolveNodeOrPage(nodeId) {
  if (!nodeId) return figma.currentPage;
  const normalized = String(nodeId).replace(/-/g, ":");
  let node = await figma.getNodeByIdAsync(normalized);
  if (!node) {
    for (const page of figma.root.children) {
      if (page.id === normalized) {
        await page.loadAsync();
        return page;
      }
    }
  }
  if (node && node.type === "PAGE") {
    await node.loadAsync();
  }
  return node;
}

function hexPaint(hex) {
  const n = parseInt(hex.slice(1), 16);
  return [{
    type: "SOLID",
    color: { r: ((n >> 16) & 255) / 255, g: ((n >> 8) & 255) / 255, b: (n & 255) / 255 },
  }];
}

// Builds one spec node (F = frame, T = text, S = svg) inside parent.
async function buildNode(spec, parent) {
  let node;
  if (spec.t === "T") {
    node = figma.createText();
    parent.appendChild(node);
    const fontName = { family: "Inter", style: spec.weight };
    await figma.loadFontAsync(fontName);
    node.fontName = fontName;
    node.fontSize = spec.size;
    node.lineHeight = { unit: "PIXELS", value: spec.lh };
    node.fills = hexPaint(spec.color);
    node.textAlignHorizontal = spec.align;
    node.characters = spec.s;
  } else if (spec.t === "S") {
    node = figma.createNodeFromSvg(spec.svg);
    parent.appendChild(node);
    node.name = spec.name;
  } else if (spec.t === "F") {
    node = figma.createFrame();
    parent.appendChild(node);
    node.name = spec.name;
    node.fills = spec.fill ? hexPaint(spec.fill) : [];
    node.clipsContent = !!spec.clip;
    if (spec.r) node.cornerRadius = spec.r;
    if (spec.op !== undefined) node.opacity = spec.op;
    if (spec.stroke) {
      node.strokes = hexPaint(spec.stroke);
      node.strokeWeight = spec.sw || 1;
      node.strokeAlign = "INSIDE";
    }
    node.layoutMode = spec.dir === "H" ? "HORIZONTAL" : "VERTICAL";
    node.itemSpacing = spec.gap;
    node.paddingTop = spec.p[0];
    node.paddingRight = spec.p[1];
    node.paddingBottom = spec.p[2];
    node.paddingLeft = spec.p[3];
    node.primaryAxisAlignItems = spec.main;
    node.counterAxisAlignItems = spec.cross;
  } else {
    throw new Error(`Unknown spec node type: ${spec.t}`);
  }

  // FILL only works for in-flow children of an auto-layout parent.
  const inAutoLayout = parent.type === "FRAME" && parent.layoutMode !== "NONE";
  if (spec.abs && inAutoLayout) node.layoutPositioning = "ABSOLUTE";
  const canFill = inAutoLayout && !spec.abs;
  if (spec.t === "F") {
    const w = typeof spec.w === "number" ? spec.w : null;
    const h = typeof spec.h === "number" ? spec.h : null;
    // Resize first: resize() turns a FILL or HUG axis into FIXED.
    if (w !== null || h !== null) node.resize(w !== null ? w : node.width, h !== null ? h : node.height);
    node.layoutSizingHorizontal = w !== null ? "FIXED" : spec.w === "fill" && canFill ? "FILL" : "HUG";
    node.layoutSizingVertical = h !== null ? "FIXED" : spec.h === "fill" && canFill ? "FILL" : "HUG";
  } else if (spec.t === "T" && spec.w === "fill" && canFill) {
    node.textAutoResize = "HEIGHT";
    node.layoutSizingHorizontal = "FILL";
  }
  if (spec.abs) {
    node.x = spec.x;
    node.y = spec.y;
  }
  for (const kid of spec.kids || []) await buildNode(kid, node);
  return node;
}

async function handleRpc(method, params) {
  switch (method) {
    case "ping": {
      return {
        fileName: figma.root.name,
        currentPageId: figma.currentPage.id,
        currentPageName: figma.currentPage.name,
        selection: figma.currentPage.selection.map((n) => ({
          id: n.id,
          name: n.name,
          type: n.type,
        })),
      };
    }

    case "get_pages": {
      return {
        fileName: figma.root.name,
        currentPageId: figma.currentPage.id,
        pages: figma.root.children.map((p) => ({ id: p.id, name: p.name })),
      };
    }

    case "get_selection": {
      const depth = typeof params.depth === "number" ? params.depth : 4;
      return {
        pageId: figma.currentPage.id,
        pageName: figma.currentPage.name,
        nodes: await Promise.all(
          figma.currentPage.selection.map((n) => serializeNode(n, 0, depth))
        ),
      };
    }

    case "get_node": {
      const depth = typeof params.depth === "number" ? params.depth : 6;
      const node = await resolveNodeOrPage(params.nodeId);
      if (!node) throw new Error(`Node not found: ${params.nodeId}`);
      return await serializeNode(node, 0, depth);
    }

    case "set_page": {
      const page = await resolveNodeOrPage(params.pageId);
      if (!page || page.type !== "PAGE") throw new Error(`Page not found: ${params.pageId}`);
      await figma.setCurrentPageAsync(page);
      return { pageId: page.id, pageName: page.name };
    }

    case "get_variables": {
      const collections = await figma.variables.getLocalVariableCollectionsAsync();
      const variables = await figma.variables.getLocalVariablesAsync();
      const paintStyles = await figma.getLocalPaintStylesAsync();
      const textStyles = await figma.getLocalTextStylesAsync();
      const effectStyles = await figma.getLocalEffectStylesAsync();

      return {
        collections: collections.map((c) => ({
          id: c.id,
          name: c.name,
          modes: c.modes,
        })),
        variables: variables.map((v) => ({
          id: v.id,
          name: v.name,
          resolvedType: v.resolvedType,
          valuesByMode: v.valuesByMode,
        })),
        paintStyles: paintStyles.map((s) => ({
          id: s.id,
          name: s.name,
          paints: serializePaints(s.paints),
        })),
        textStyles: textStyles.map((s) => ({
          id: s.id,
          name: s.name,
          fontName: s.fontName,
          fontSize: s.fontSize,
          lineHeight: s.lineHeight,
          letterSpacing: s.letterSpacing,
        })),
        effectStyles: effectStyles.map((s) => ({
          id: s.id,
          name: s.name,
          effects: serializeEffects(s.effects),
        })),
      };
    }

    case "create_nodes": {
      const before = new Set(figma.currentPage.children.map((n) => n.id));
      try {
        const node = await buildNode(params.spec, figma.currentPage);
        node.x = params.x || 0;
        node.y = params.y || 0;
        figma.currentPage.selection = [node];
        figma.viewport.scrollAndZoomIntoView([node]);
        return { nodeId: node.id, name: node.name, width: node.width, height: node.height };
      } catch (err) {
        // Leave nothing half-built behind.
        for (const n of figma.currentPage.children) if (!before.has(n.id)) n.remove();
        throw err;
      }
    }

    case "export_node": {
      const node = await resolveNodeOrPage(params.nodeId);
      if (!node || !("exportAsync" in node)) {
        throw new Error(`Exportable node not found: ${params.nodeId}`);
      }
      const format = (params.format || "PNG").toUpperCase();
      const scale = typeof params.scale === "number" ? params.scale : 2;
      const settings =
        format === "SVG"
          ? { format: "SVG" }
          : { format: format === "JPG" ? "JPG" : "PNG", constraint: { type: "SCALE", value: scale } };
      const bytes = await node.exportAsync(settings);
      return {
        nodeId: node.id,
        name: node.name,
        format,
        width: "width" in node ? node.width : null,
        height: "height" in node ? node.height : null,
        byteLength: bytes.length,
        base64: uint8ToBase64(bytes),
      };
    }

    default:
      throw new Error(`Unknown method: ${method}`);
  }
}

figma.ui.onmessage = async (msg) => {
  if (!msg || msg.type !== "rpc-request") return;
  try {
    const result = await handleRpc(msg.method, msg.params || {});
    figma.ui.postMessage({ type: "rpc-response", id: msg.id, result, error: null });
  } catch (err) {
    figma.ui.postMessage({
      type: "rpc-response",
      id: msg.id,
      result: null,
      error: err && err.message ? err.message : String(err),
    });
  }
};
