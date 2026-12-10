"""Draws the GhastSpeed icon: a happy ghast wearing a harness with its goggles down, in a round
gauge whose dial runs from blue through yellow to red, with a white slider at level III.

    python3 -I tools/icon/make_icon.py

Writes docs/ghastspeed-icon.svg and the 512, 128 and 64 pixel PNGs next to it. The PNGs are
rendered with the system's librsvg and cairo (no Python packages needed). The ghast's colours come
from the game's textures (happy_ghast.png and the harness textures).
"""
import ctypes, math, os, sys

C = dict(body="#f3f3f3", body2="#fafafa", shade="#dcdada", under="#d8cccc", eye="#737373",
         leather="#7d4e29", leatherD="#5e371a", trim="#b53129", trimD="#7d1b2f",
         t1="#cf620e", t2="#de8a1c", t3="#ffd519", frame="#442712", frameD="#301b0d",
         lens="#8bc1cd", lensL="#d0eae9", lensD="#6d98a1", metal="#a8a8a8")
f = lambda v: f"{v:.2f}".rstrip("0").rstrip(".")
def R(x, y, w, h, fill, extra=""): return f'<rect x="{f(x)}" y="{f(y)}" width="{f(w)}" height="{f(h)}" fill="{fill}" {extra}/>'

def goggles(cx, x, s, gy):
    g = R(x - s*0.01, gy + s*0.055, s*1.02, s*0.05, C["frame"])
    for d in (-1, 1):
        lx = cx + d*s*0.2 - s*0.12
        g += R(lx, gy, s*0.24, s*0.17, C["frame"], f'rx="{f(s*0.03)}"')
        g += R(lx + s*0.025, gy + s*0.025, s*0.19, s*0.12, C["lens"], f'rx="{f(s*0.015)}"')
        g += R(lx + s*0.025, gy + s*0.105, s*0.19, s*0.04, C["lensD"], 'opacity=".7"')
        g += R(lx + s*0.045, gy + s*0.04, s*0.05, s*0.035, C["lensL"])
    g += R(cx - s*0.06, gy + s*0.06, s*0.12, s*0.04, C["frameD"])
    return g

def ghast_front(cx, cy, s, down=True):
    x, y = cx - s/2, cy - s/2
    g = ""
    for fr in (0.33, 0.67): g += R(x + s*fr - s*0.05, y + s*0.9, s*0.1, s*0.27, "#e2e0e0")
    for fr, h in ((0.17, 0.26), (0.5, 0.33), (0.83, 0.23)):
        g += R(x + s*fr - s*0.055, y + s*0.9, s*0.11, s*h, C["body2"])
        g += R(x + s*fr - s*0.055, y + s*(0.9 + h) - s*0.03, s*0.11, s*0.03, C["shade"])
    g += R(x, y, s, s, C["body"], f'rx="{f(s*0.025)}"')
    g += R(x, y + s*0.93, s, s*0.07, C["shade"], f'rx="{f(s*0.02)}"')
    g += R(x + s*0.1, y + s*0.3, s*0.02, s*0.5, "#eae9e9") + R(x + s*0.86, y + s*0.34, s*0.02, s*0.44, "#eae9e9")
    g += R(x, y, s, s*0.09, C["leather"], f'rx="{f(s*0.02)}"') + R(x, y + s*0.03, s, s*0.012, C["leatherD"])
    g += R(x, y + s*0.09, s, s*0.04, C["trim"]) + R(x, y + s*0.125, s, s*0.012, C["trimD"])
    tc = (C["t1"], C["t2"], C["t3"])
    for i in range(8): g += R(x + s*(0.1 + i*0.112), y + s*0.135, s*0.045, s*(0.06 if i % 2 else 0.08), tc[i % 3])
    for sx in (x, x + s - s*0.07):
        g += R(sx, y + s*0.13, s*0.07, s*0.66, C["leather"]) + R(sx + (s*0.055 if sx == x else 0), y + s*0.13, s*0.015, s*0.66, C["leatherD"])
        g += R(sx - s*0.01, y + s*0.6, s*0.09, s*0.07, C["metal"]) + R(sx + s*0.015, y + s*0.615, s*0.04, s*0.04, C["leather"])
    ey = y + s*0.52
    if not down:
        g += f'<path d="M{f(cx-s*0.32)} {f(ey)} L{f(cx-s*0.14)} {f(ey+s*0.035)} M{f(cx+s*0.32)} {f(ey)} L{f(cx+s*0.14)} {f(ey+s*0.035)}" stroke="{C["eye"]}" stroke-width="{f(s*0.04)}" stroke-linecap="round"/>'
    g += R(cx - s*0.3, ey + s*0.1, s*0.11, s*0.035, C["under"], f'rx="{f(s*0.015)}"') + R(cx + s*0.19, ey + s*0.1, s*0.11, s*0.035, C["under"], f'rx="{f(s*0.015)}"')
    g += goggles(cx, x, s, ey - s*0.08 if down else y + s*0.22)
    return g

def pt(cx, cy, r, a): return cx + r*math.cos(math.radians(a)), cy - r*math.sin(math.radians(a))
def arc(cx, cy, r, a1, a2, stroke, w, extra=""):
    (x1, y1), (x2, y2) = pt(cx, cy, r, a1), pt(cx, cy, r, a2)
    return f'<path d="M{f(x1)} {f(y1)} A{f(r)} {f(r)} 0 {1 if a1-a2 > 180 else 0} 1 {f(x2)} {f(y2)}" fill="none" stroke="{stroke}" stroke-width="{f(w)}" {extra}/>'
# Blue at the cold end, blending through cyan and green so it reaches yellow at level I (t 0.11) without going grey; then orange at II, red at III.
HEAT = [(0, (47, 125, 255)), (0.04, (34, 190, 235)), (0.08, (140, 215, 70)), (0.11, (255, 213, 25)), (0.5, (255, 140, 26)), (0.89, (226, 40, 60)), (1, (190, 24, 48))]
def heat(t):
    t = max(0, min(1, t))
    for (t0, c0), (t1, c1) in zip(HEAT, HEAT[1:]):
        if t <= t1:
            k = (t - t0)/(t1 - t0)
            return "#%02x%02x%02x" % tuple(round(a + (b - a)*k) for a, b in zip(c0, c1))

def ticks(cx, cy, r1, r2, angles, col, w):
    out = ""
    for a in angles:
        (x1, y1), (x2, y2) = pt(cx, cy, r1, a), pt(cx, cy, r2, a)
        out += f'<line x1="{f(x1)}" y1="{f(y1)}" x2="{f(x2)}" y2="{f(y2)}" stroke="{col}" stroke-width="{w}" stroke-linecap="round"/>'
    return out
def label(cx, cy, r, a, t, col, size):
    x, y = pt(cx, cy, r, a)
    return f'<text x="{f(x)}" y="{f(y + size*0.36)}" text-anchor="middle" font-family="DejaVu Serif, Georgia, serif" font-weight="700" font-size="{size}" fill="{col}">{t}</text>'
# ---------- the gauge ----------
LEVEL_T = {"I": 0.11, "II": 0.5, "III": 0.89}          # where each level sits along the dial (0..1)
TICK_T = [0, 0.11, 0.25, 0.375, 0.5, 0.625, 0.75, 0.89, 1]

def band(cx, cy, r, w, a1, a2, n=150):
    """The dial, coloured by heat along its length."""
    g = ""
    for i in range(n):
        t0, t1 = i/n, (i+1)/n
        b0 = a1 + (a2 - a1)*t0; b1 = a1 + (a2 - a1)*t1 + (-0.5 if i < n-1 else 0)
        g += arc(cx, cy, r, b0, b1, heat((t0+t1)/2), w)
    return g

def slider(cx, cy, r, a, length):
    x, y = pt(cx, cy, r, a)
    return (f'<rect x="{f(x-3.2)}" y="{f(y-length/2)}" width="6.4" height="{f(length)}" rx="2.6" fill="#ffffff" stroke="#1d2433" stroke-width="2" '
            f'transform="rotate({f(90-a)} {f(x)} {f(y)})"/>')

def icon(level="III"):
    cx, cy, r, w, a1, a2 = 64, 64, 47, 7, 215, -35     # a 250-degree dial
    ang = lambda t: a1 + (a2 - a1)*t
    inner = ('<circle cx="64" cy="64" r="58" fill="url(#face)" stroke="#9aa5b8" stroke-width="3.5"/>'
             '<circle cx="64" cy="64" r="54.5" fill="none" stroke="#0e121b" stroke-width="1.5"/>'
             + band(cx, cy, r, w, a1, a2)
             + ticks(cx, cy, 37, 41, [ang(t) for t in TICK_T], "#9fb0c4", 2)
             + "".join(label(cx, cy, 32, ang(t), n, "#e6eef5", 10) for n, t in LEVEL_T.items())
             + slider(cx, cy, r, ang(LEVEL_T[level]), w + 9)
             + ghast_front(64, 64, 34, down=True))
    return ('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 128 128" width="128" height="128">'
            '<defs><clipPath id="c"><rect width="128" height="128" rx="24"/></clipPath>'
            '<radialGradient id="face" cx=".5" cy=".45" r=".6"><stop offset="0" stop-color="#2c3650"/><stop offset="1" stop-color="#161c29"/></radialGradient></defs>'
            f'<g clip-path="url(#c)"><rect width="128" height="128" fill="#1d2433"/>{inner}</g></svg>')

# ---------- rendering ----------
def render_png(src, dst, size):
    rsvg = ctypes.CDLL("librsvg-2.so.2"); cairo = ctypes.CDLL("libcairo.so.2")
    rsvg.rsvg_handle_new_from_file.restype = ctypes.c_void_p
    rsvg.rsvg_handle_new_from_file.argtypes = [ctypes.c_char_p, ctypes.c_void_p]
    cairo.cairo_image_surface_create.restype = ctypes.c_void_p
    cairo.cairo_create.restype = ctypes.c_void_p; cairo.cairo_create.argtypes = [ctypes.c_void_p]
    class Rect(ctypes.Structure): _fields_ = [("x", ctypes.c_double), ("y", ctypes.c_double), ("w", ctypes.c_double), ("h", ctypes.c_double)]
    rsvg.rsvg_handle_render_document.argtypes = [ctypes.c_void_p, ctypes.c_void_p, ctypes.POINTER(Rect), ctypes.c_void_p]
    cairo.cairo_surface_write_to_png.argtypes = [ctypes.c_void_p, ctypes.c_char_p]
    h = rsvg.rsvg_handle_new_from_file(src.encode(), None)
    if not h:
        sys.exit("could not read svg")
    surf = cairo.cairo_image_surface_create(0, size, size)  # ARGB32
    cr = cairo.cairo_create(surf)
    ok = rsvg.rsvg_handle_render_document(h, cr, ctypes.byref(Rect(0, 0, size, size)), None)
    if not ok or cairo.cairo_surface_write_to_png(surf, dst.encode()) != 0:
        sys.exit(f"could not render {dst}")

if __name__ == "__main__":
    docs = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "docs")
    svg = os.path.normpath(os.path.join(docs, "ghastspeed-icon.svg"))
    with open(svg, "w") as out:
        out.write(icon() + "\n")
    for size in (512, 128, 64):
        render_png(svg, svg.replace(".svg", f"-{size}.png"), size)
    print("wrote", svg, "and the 512, 128 and 64 px PNGs")
