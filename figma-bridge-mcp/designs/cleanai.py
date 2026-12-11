#!/usr/bin/env python3
"""CleanAI simplified UI. Writes cleanai.json (drawn in Figma by figma_create_nodes)
and cleanai-preview.html (same layout tree rendered with flexbox)."""
import html, json, math
from pathlib import Path

INK, SUB, LINE, BG, WHITE = "#0F172A", "#5B677A", "#E8EBF0", "#F6F7F9", "#FFFFFF"
BLUE, TINT, RED, GREEN, TRACK = "#2F6BFF", "#EAF1FF", "#DC2F45", "#15803D", "#E3E7EE"

# ---- tree helpers -------------------------------------------------------
def F(*kids, name="Frame", dir="V", w="hug", h="hug", gap=0, p=(0, 0, 0, 0), main="MIN", cross="MIN", **k):
    return dict(t="F", name=name, dir=dir, w=w, h=h, gap=gap, p=list(p), main=main, cross=cross,
                kids=[x for x in kids if x], **k)
def T(s, size=16, weight="Regular", color=INK, w="hug", align="LEFT", lh=None):
    return dict(t="T", s=s, size=size, weight=weight, color=color, w=w, align=align, lh=lh or round(size * 1.35))
def SVG(body, w, h, vb=None, name="Icon"):
    return dict(t="S", name=name, w=w, h=h, svg=f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="{vb or f"0 0 {w} {h}"}" fill="none">{body}</svg>')

ICON = {
 "image": '<rect x="3" y="3" width="18" height="18" rx="3"/><circle cx="9" cy="9" r="2"/><path d="M21 15l-4-4L6 21"/>',
 "video": '<rect x="2" y="6" width="13" height="12" rx="2.5"/><path d="M15 11l6-4v10l-6-4"/>',
 "copy": '<rect x="9" y="9" width="12" height="12" rx="2.5"/><path d="M5 15H4a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1h10a1 1 0 0 1 1 1v1"/>',
 "layers": '<path d="M12 3l9 5-9 5-9-5z"/><path d="M3 13l9 5 9-5"/>',
 "mail": '<rect x="3" y="5" width="18" height="14" rx="2.5"/><path d="M3 8l9 6 9-6"/>',
 "users": '<circle cx="9" cy="8" r="3.5"/><path d="M2.5 20a6.5 6.5 0 0 1 13 0"/><path d="M16 4.9a3.5 3.5 0 0 1 0 6.2M18.5 14.5a6.5 6.5 0 0 1 3 5.5"/>',
 "lock": '<rect x="4" y="11" width="16" height="10" rx="2.5"/><path d="M8 11V7a4 4 0 0 1 8 0v4"/>',
 "tools": '<path d="M14.5 6.5a4 4 0 0 1 5-3l-2.5 2.5 1 2 2 1 2-2.5a4.500 4.500 0 0 1-6 5L8 19.500a2.100 2.100 0 0 1-3-3l8-8a4 4 0 0 1 1.500-2z"/>',
 "home": '<path d="M3 11l9-8 9 8v9a1 1 0 0 1-1 1h-5v-7H9v7H4a1 1 0 0 1-1-1z"/>',
 "left": '<path d="M15 5l-7 7 7 7"/>', "right": '<path d="M9 5l7 7-7 7"/>', "check": '<path d="M5 12.500l4.500 4.500L19 7.500"/>',
 "trash": '<path d="M4 7h16M9 7V4h6v3M6 7l1 14h10l1-14"/>',
 "screen": '<path d="M4 8V5a1 1 0 0 1 1-1h3M16 4h3a1 1 0 0 1 1 1v3M20 16v3a1 1 0 0 1-1 1h-3M8 20H5a1 1 0 0 1-1-1v-3M8 12h8"/>',
 "box": '<path d="M12 3l8 4.500v9L12 21l-8-4.500v-9z"/><path d="M4 7.500l8 4.500 8-4.500M12 12v9"/>',
 "sliders": '<path d="M4 7h9M17 7h3M4 17h3M11 17h9"/><circle cx="15" cy="7" r="2"/><circle cx="9" cy="17" r="2"/>',
 "calendar": '<rect x="3" y="5" width="18" height="16" rx="2.500"/><path d="M3 10h18M8 3v4M16 3v4"/>',
 "drop": '<path d="M12 3s7 7 7 11.500a7 7 0 0 1-14 0C5 10 12 3 12 3z"/>',
 "shrink": '<path d="M9 4v5H4M15 4v5h5M9 20v-5H4M15 20v-5h5"/>',
 "speaker": '<path d="M4 9v6h4l5 4V5L8 9z"/><path d="M16.500 9a4 4 0 0 1 0 6"/>',
}
def icon(n, size=22, color=BLUE):
    return SVG(f'<g stroke="{color}" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">{ICON[n]}</g>', size, size, "0 0 24 24", n)

def arc(pct, size, sw, color, track):
    r, c = (size - sw) / 2, size / 2
    a = 2 * math.pi * pct - math.pi / 2
    x, y = c + r * math.cos(a), c + r * math.sin(a)
    return SVG(f'<circle cx="{c}" cy="{c}" r="{r}" stroke="{track}" stroke-width="{sw}"/>'
               f'<path d="M{c} {sw/2}A{r} {r} 0 {int(pct > .5)} 1 {x:.2f} {y:.2f}" stroke="{color}" stroke-width="{sw}" stroke-linecap="round"/>', size, size, name="Progress ring")

PALETTES = {"sea": ("#CFE3F5", "#8FB9DC", "#5E93C1"), "dusk": ("#E4DAF0", "#B7A2D3", "#8D76B0"),
            "warm": ("#F8E3CC", "#E6B583", "#C98F57"), "leaf": ("#D6EBDB", "#93C4A0", "#639B73")}
def photo(pal, w, h):
    a, b, c = PALETTES[pal]
    return SVG(f'<rect width="{w}" height="{h}" fill="{a}"/><circle cx="{w*.72}" cy="{h*.28}" r="{w*.09}" fill="#FFFFFF"/>'
               f'<path d="M0 {h*.8}L{w*.35} {h*.42}L{w*.7} {h}H0Z" fill="{b}"/><path d="M{w*.25} {h}L{w*.7} {h*.55}L{w} {h*.85}V{h}Z" fill="{c}"/>', w, h, name="Photo")

# ---- components ---------------------------------------------------------
W = 353
def tile(n): return F(icon(n), name="Icon tile", w=44, h=44, r=12, fill=TINT, main="CENTER", cross="CENTER")
def check(on):
    return F(icon("check", 14, WHITE) if on else None, name="Checkbox " + ("on" if on else "off"), w=24, h=24, r=12, main="CENTER", cross="CENTER",
             **(dict(fill=BLUE) if on else dict(stroke="#B4BDCB", sw=2)))
def row(lead, title, sub=None, value=None, trail=None):
    return F(lead, F(T(title, 17, "Semi Bold"), T(sub, 14, color=SUB) if sub else None, name="Labels", w="fill", gap=1),
             T(value, 16, "Medium", INK) if value else None, trail, name=title, dir="H", w="fill", h=72, gap=12, p=(0, 16, 0, 16), cross="CENTER")
CHEV = lambda: icon("right", 18, "#8C97A8")
def card(*rows):
    out = []
    for i, r in enumerate(rows):
        if i: out.append(F(F(name="Line", w="fill", h=1, fill=LINE), name="Divider", w="fill", p=(0, 0, 0, 72)))
        out.append(r)
    return F(*out, name="List", w="fill", fill=WHITE, r=20)
def button(s, kind="primary"):
    bg, fg = {"primary": (BLUE, WHITE), "danger": (RED, WHITE), "quiet": (None, INK)}[kind]
    return F(T(s, 17, "Semi Bold", fg), name="Button / " + s, w="fill", h=54 if kind != "quiet" else 48, r=16, main="CENTER", cross="CENTER", **({"fill": bg} if bg else {}))
def status():
    sig = SVG(f'<g fill="{INK}"><rect x="0" y="8" width="3" height="4" rx="1"/><rect x="5" y="5" width="3" height="7" rx="1"/><rect x="10" y="2" width="3" height="10" rx="1"/></g><rect x="20.500" y="0.500" width="22" height="11" rx="3.500" stroke="{INK}"/><rect x="22" y="2" width="17" height="8" rx="2" fill="{INK}"/>', 44, 12, name="Signal and battery")
    return F(T("9:41", 16, "Semi Bold"), F(name="Dynamic island", w=122, h=35, r=18, fill="#000000"), sig,
             name="Status bar", dir="H", w="fill", h=58, p=(6, 32, 0, 36), main="SPACE_BETWEEN", cross="CENTER")
def nav(title=None, action=None):
    return F(F(icon("left", 24, INK), name="Back", w=44, h=44, main="CENTER", cross="CENTER"),
             T(title or "", 17, "Semi Bold") if title else None,
             F(T(action, 16, "Medium", BLUE) if action else None, name="Action", w=44, h=44, main="CENTER", cross="CENTER"),
             name="Nav", dir="H", w="fill", h=48, p=(0, 10, 0, 10), main="SPACE_BETWEEN", cross="CENTER")
def big(title, sub=None, trail=None):
    return F(F(T(title, 32, "Bold", lh=40), T(sub, 16, color=SUB) if sub else None, name="Title", w="fill", gap=2), trail, name="Header", dir="H", w="fill", cross="CENTER")
def homebar(): return F(F(name="Home indicator", w=134, h=5, r=3, fill=INK), name="Home bar", w="fill", h=30, main="CENTER", cross="CENTER")
def tabs(active):
    return F(*[F(icon(i, 24, BLUE if n == active else "#667286"), T(n, 12, "Semi Bold" if n == active else "Medium", BLUE if n == active else "#667286"),
                 name="Tab " + n, w="fill", gap=3, cross="CENTER") for n, i in (("Home", "home"), ("Photos", "image"), ("Tools", "tools"), ("Vault", "lock"))],
             name="Tab bar", dir="H", w="fill", p=(10, 8, 2, 8), fill=WHITE)
def bottom(*b): return F(*b, name="Actions", w="fill", gap=4, p=(12, 20, 4, 20))
def phone(name, *body, foot=(), gap=24, tab=False, top=None, center=False):
    content = F(*body, name="Content", w="fill", h="fill", gap=gap, p=(8, 20, 0, 20), clip=True, **(dict(main="CENTER", cross="CENTER") if center else {}))
    end = [tabs(tab), F(homebar(), name="Base", w="fill", fill=WHITE)] if tab else [homebar()]
    return F(status(), top, content, *foot, *end, name=name, w=393, h=852, fill=BG, r=44, clip=True)

# ---- screens ------------------------------------------------------------
def bar(used):
    return F(F(name="Used", w=round(W * used), h=10, r=5, fill=BLUE), name="Storage bar", dir="H", w="fill", h=10, r=5, fill=TRACK)

def home():
    return phone("1 Home",
        big("Storage", trail=F(icon("sliders", 24, INK), name="Settings", w=44, h=44, main="CENTER", cross="CENTER")),
        F(F(T("18.7 GB", 52, "Bold", lh=60), T("can be freed", 17, color=SUB), name="Headline", gap=0),
          F(bar(.675), F(T("86.4 GB used", 14, color=SUB), T("41.6 GB free", 14, color=SUB), name="Legend", dir="H", w="fill", main="SPACE_BETWEEN"), name="Usage", w="fill", gap=8),
          button("Scan iPhone"), name="Summary", w="fill", gap=20),
        F(T("Clean by type", 18, "Semi Bold"),
          card(row(tile("image"), "Photos", value="11.2 GB", trail=CHEV()), row(tile("video"), "Videos", value="4.8 GB", trail=CHEV()), row(tile("box"), "Apps", value="1.6 GB", trail=CHEV()), row(tile("mail"), "Email", value="1.1 GB", trail=CHEV())), name="Section", w="fill", gap=12),
        tab="Home", gap=28)

def scanning():
    ring = F(arc(.64, 232, 12, BLUE, TRACK), F(T("64%", 52, "Bold", lh=60), name="Percent", w=232, h=232, main="CENTER", cross="CENTER", abs=True, x=0, y=0), name="Progress", w=232, h=232)
    return phone("2 Scanning", ring, F(T("Scanning your iPhone", 24, "Bold"), T("7.9 GB found so far", 17, color=SUB), name="Message", gap=6, cross="CENTER"),
                 foot=[bottom(button("Cancel", "quiet"))], center=True, gap=40, top=nav())

def results():
    R = [("layers", "Similar photos", "6.2 GB", 1), ("video", "Large videos", "4.8 GB", 1), ("copy", "Duplicates", "3.1 GB", 1), ("screen", "Screenshots", "1.9 GB", 1), ("box", "Unused apps", "1.6 GB", 0), ("mail", "Old emails", "1.1 GB", 0)]
    return phone("3 Results", big("18.7 GB found", "Choose what to clean"), card(*[row(tile(i), n, value=v, trail=check(c)) for i, n, v, c in R]),
                 foot=[bottom(button("Review 16.0 GB"))], top=nav())

def similar_body():
    def group(title, sub, pal):
        a, b = 112, 112
        def th(keep):
            mark = F(T("Keep", 13, "Semi Bold", INK), name="Keep", p=(3, 9, 3, 9), r=12, fill=WHITE, abs=True, x=8, y=80) if keep else dict(check(True), abs=True, x=80, y=80)
            return F(photo(pal, a, b), mark, name="Thumb", w=a, h=b, r=14, clip=True)
        return F(F(T(title, 17, "Semi Bold"), T(sub, 14, color=SUB), name="Group title", dir="H", w="fill", main="SPACE_BETWEEN", cross="CENTER"),
                 F(th(True), th(False), th(False), name="Photos", dir="H", gap=8), name="Group", w="fill", gap=10)
    return [big("Similar photos", "We keep the best shot of each"), group("Santa Monica", "Mar 12", "sea"), group("Birthday", "Feb 28", "dusk"), group("Dinner", "Feb 14", "warm")]

def similar(name="4 Similar photos"):
    return phone(name, *similar_body(), foot=[bottom(button("Delete 128 photos"))], top=nav())

def confirm():
    s = similar("5 Confirm delete")
    dim = F(name="Dim", w=393, h=852, fill="#0F172A", op=.45, abs=True, x=0, y=0)
    sheet = F(F(name="Grabber", w=36, h=5, r=3, fill="#CBD2DC"),
              F(T("Delete 128 photos?", 24, "Bold"), T("This frees 1.4 GB. You can restore them from Recently Deleted for 30 days.", 16, color=SUB, w="fill", align="CENTER", lh=23), name="Message", w="fill", gap=8, cross="CENTER"),
              F(button("Delete photos", "danger"), button("Cancel", "quiet"), name="Actions", w="fill", gap=6), homebar(),
              name="Sheet", w=393, h=308, fill=WHITE, r=28, p=(10, 20, 0, 20), gap=20, cross="CENTER", abs=True, x=0, y=544)
    s["kids"] += [dim, sheet]
    return s

def success():
    badge = F(icon("check", 52, WHITE), name="Success", w=104, h=104, r=52, fill="#22A652", main="CENTER", cross="CENTER")
    return phone("6 Done", badge, F(T("1.4 GB freed", 32, "Bold", lh=40), T("You now have 43.0 GB free", 17, color=SUB), name="Message", gap=6, cross="CENTER"),
                 foot=[bottom(button("Keep cleaning"), button("Done", "quiet"))], center=True, gap=32)

def photos():
    R = [("layers", "Similar", "4,812 photos", "6.2 GB"), ("copy", "Duplicates", "2,341 photos", "3.1 GB"), ("screen", "Screenshots", "1,206 photos", "1.9 GB"), ("drop", "Blurry", "318 photos", "0.8 GB"), ("image", "Other photos", "3,120 photos", "4.4 GB"), ("video", "Videos", "486 videos", "21.6 GB")]
    return phone("7 Photos", big("Photos", "38.0 GB to review"), card(*[row(tile(i), n, s, v, CHEV()) for i, n, s, v in R]), tab="Photos")

def videos():
    R = [("sea", "Beach", "Aug 2", "4.2 GB", 1), ("dusk", "Wedding", "Jun 14", "3.1 GB", 1), ("leaf", "Drone", "May 1", "2.5 GB", 1), ("sea", "Screen recording", "Apr 12", "1.4 GB", 0), ("warm", "Concert", "Mar 9", "1.1 GB", 0)]
    th = lambda p: F(photo(p, 48, 48), name="Thumb", w=48, h=48, r=12, clip=True)
    return phone("8 Large videos", big("Large videos", "Biggest first"), card(*[row(th(p), n, d, v, check(c)) for p, n, d, v, c in R]),
                 foot=[bottom(button("Compress 3 videos"), button("Delete instead", "quiet"))], top=nav())

def email():
    R = [("M", "Medium", "1,204 emails", 1), ("A", "Amazon", "862 emails", 1), ("L", "LinkedIn", "611 emails", 1), ("U", "Uber Eats", "402 emails", 1), ("S", "Spotify", "288 emails", 0), ("Z", "Zara", "115 emails", 0)]
    av = lambda c: F(T(c, 17, "Semi Bold", BLUE), name="Avatar", w=44, h=44, r=22, fill=TINT, main="CENTER", cross="CENTER")
    return phone("9 Email", big("Promotions", "Senders who email you most"), card(*[row(av(l), n, s, None, check(c)) for l, n, s, c in R]),
                 foot=[bottom(button("Delete 3,079 emails"))], top=nav())

def tools():
    R = [("mail", "Email", "Delete bulk mail"), ("users", "Contacts", "Merge duplicates"), ("shrink", "Compress", "Shrink large videos"), ("box", "Apps", "Remove unused apps"), ("calendar", "Calendar", "Clear past events"), ("speaker", "Speaker", "Push out dust and water")]
    return phone("10 Tools", big("Tools"), card(*[row(tile(i), n, s, None, CHEV()) for i, n, s in R]), tab="Tools")

NOTES = [(home, "Home", "One number, one button"), (scanning, "Scanning", "Progress only"), (results, "Results", "Tick what to clean"), (similar, "Similar photos", "Best shot is kept for you"), (confirm, "Confirm delete", "Red appears only here"),
         (success, "Done", "One clear next step"), (photos, "Photos", "Six cards are now one list"), (videos, "Large videos", "One main action"), (email, "Email", "Tick senders, delete"), (tools, "Tools", "Every extra in one place")]
def board():
    cells = [F(F(T(f"{i+1}. {n}", 26, "Bold"), T(d, 18, color=SUB), name="Caption", gap=4), f(), name=f"Screen {i+1}", gap=28) for i, (f, n, d) in enumerate(NOTES)]
    return F(F(T("CleanAI, simplified", 64, "Bold", lh=76), T("Core screens, rebuilt with one accent colour and one main action each", 26, color=SUB), name="Board title", gap=8),
             *[F(*cells[i:i+5], name="Row", dir="H", gap=80) for i in (0, 5)], name="CleanAI simplified", fill="#E9EBF2", p=(120, 120, 120, 120), gap=96)

# ---- html preview -------------------------------------------------------
WT = {"Regular": 400, "Medium": 500, "Semi Bold": 600, "Bold": 700}
AL = {"MIN": "flex-start", "CENTER": "center", "MAX": "flex-end", "SPACE_BETWEEN": "space-between"}
def css_size(n, pdir):
    out = ""
    for ax, key in (("H", "w"), ("V", "h")):
        v, prop = n.get(key, "hug"), "width" if key == "w" else "height"
        if v == "fill": out += f"flex:1 1 0;min-{prop}:0;" if ax == pdir else "align-self:stretch;"
        elif v != "hug": out += f"{prop}:{v}px;flex-shrink:0;"
        elif ax == pdir: out += "flex-shrink:0;"
    if n.get("abs"): out += f"position:absolute;left:{n['x']}px;top:{n['y']}px;"
    return out
def to_html(n, pdir="V"):
    s = css_size(n, pdir)
    if n["t"] == "T":
        ws = "normal" if n["w"] == "fill" else "nowrap"
        return f'<div style="{s}font:{WT[n["weight"]]} {n["size"]}px/{n["lh"]}px Inter,-apple-system,sans-serif;color:{n["color"]};text-align:{n["align"].lower()};white-space:{ws}">{html.escape(n["s"])}</div>'
    if n["t"] == "S": return f'<div style="{s}line-height:0">{n["svg"]}</div>'
    p = n["p"]
    s += f'{"" if n.get("abs") else "position:relative;"}box-sizing:border-box;display:flex;flex-direction:{"row" if n["dir"]=="H" else "column"};gap:{n["gap"]}px;padding:{p[0]}px {p[1]}px {p[2]}px {p[3]}px;justify-content:{AL[n["main"]]};align-items:{AL[n["cross"]]};'
    if n.get("fill"): s += f'background:{n["fill"]};'
    if n.get("r"): s += f'border-radius:{n["r"]}px;'
    if n.get("stroke"): s += f'box-shadow:inset 0 0 0 {n["sw"]}px {n["stroke"]};'
    if n.get("clip"): s += "overflow:hidden;"
    if n.get("op"): s += f'opacity:{n["op"]};'
    return f'<div style="{s}">' + "".join(to_html(c, n["dir"]) for c in n["kids"]) + "</div>"

if __name__ == "__main__":
    here, b = Path(__file__).parent, board()
    (here / "cleanai.json").write_text(json.dumps(b), encoding="utf-8")
    (here / "cleanai-preview.html").write_text(f'<!doctype html><meta charset="utf-8"><title>CleanAI simplified</title><body style="margin:0;width:max-content">{to_html(b)}</body>', encoding="utf-8")
