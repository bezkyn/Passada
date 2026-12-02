"""Gera os ícones de interface do Stride no estilo das atividades (act_*):
Font Awesome Free sólido (CC BY 4.0), inclinado 10° e, nos ícones de movimento,
com os dois rastros de velocidade. Uso: python3 gen.py <res_dir> [--preview out.html]"""
import math, os, re, sys

FA = os.environ.get("FA_SVGS", "fa6/svgs/solid")  # pasta svgs/solid do Font Awesome 6 (github.com/FortAwesome/Font-Awesome, ramo 6.x)
SKEW = math.tan(math.radians(10))
TRAIL1 = "M16.0,88.8H58.0A10.0,10.0,0,0,1,58.0,108.8H16.0A10.0,10.0,0,0,1,16.0,88.8Z"
TRAIL2 = "M28.0,128.0H52.0A10.0,10.0,0,0,1,52.0,148.0H28.0A10.0,10.0,0,0,1,28.0,128.0Z"

# drawable -> (ícone Font Awesome, rastros)
MAP = {
    "ph_caret_right": ("angle-right", 0), "ph_caret_left": ("angle-left", 0),
    "ph_caret_down": ("angle-down", 0), "ph_caret_down_r": ("caret-down", 0),
    "ph_steps_duo": ("shoe-prints", 1), "ic_steps": ("shoe-prints", 1),
    "ph_path": ("route", 0), "ph_path_fill": ("route", 0), "ic_distance": ("route", 0),
    "ph_timer": ("stopwatch", 0), "ph_timer_fill": ("stopwatch", 0), "ic_clock": ("stopwatch", 0),
    "ph_lightning": ("bolt", 1), "ph_fire": ("fire", 0), "ph_fire_fill": ("fire", 0),
    "ph_bell": ("bell", 0), "ph_bell_ringing_duo": ("bell", 0),
    "ic_person": ("user", 0), "ph_user_fill": ("user", 0), "ph_user_bold": ("user", 0),
    "ic_bug_report": ("bug", 0), "ph_bug_duo": ("bug", 0),
    "ph_sneaker_duo": ("shoe-prints", 0), "ph_sneaker_move_fill": ("person-running", 1),
    "ph_shield": ("shield-halved", 0), "ic_privacy": ("shield-halved", 0),
    "ph_lock": ("lock", 0), "ph_lock_simple_fill": ("lock", 0),
    "ph_plus_bold": ("plus", 0), "ph_plus": ("plus", 0), "ic_add_white": ("plus", 0),
    "ph_map": ("map", 0), "ph_map_trifold": ("map", 0), "ph_map_duo": ("map", 0),
    "ph_heartbeat": ("heart-pulse", 0), "ph_gauge": ("gauge-high", 1),
    "ph_flag_duo": ("flag", 0), "ph_flag_fill": ("flag", 0), "ph_flag_checkered_fill": ("flag-checkered", 0),
    "ph_dots_three_vertical": ("ellipsis-vertical", 0), "ic_more_horiz": ("ellipsis", 0),
    "ph_check_fat": ("check", 0), "ph_check": ("check", 0),
    "ph_camera": ("camera", 0), "ph_x": ("xmark", 0),
    "ph_walk": ("person-walking", 1), "ph_walk_duo": ("person-walking", 1), "ic_walk": ("person-walking", 1),
    "ph_run_duo": ("person-running", 1), "ic_run": ("person-running", 1),
    "ph_upload_duo": ("upload", 0), "ph_download_duo": ("download", 0),
    "ph_trophy_fill": ("trophy", 0), "ph_trophy_duo": ("trophy", 0),
    "ph_trend_up": ("arrow-trend-up", 0), "ph_arrow_up_right": ("arrow-trend-up", 0),
    "ph_arrow_down_right": ("arrow-trend-down", 0),
    "ph_translate": ("language", 0), "ic_language": ("language", 0),
    "ph_theme_duo": ("circle-half-stroke", 0), "ph_palette_duo": ("palette", 0), "ic_palette": ("palette", 0),
    "ph_target_duo": ("bullseye", 0), "ph_crosshair": ("location-crosshairs", 0),
    "ic_gps_fixed": ("location-crosshairs", 0), "ic_gps_no_fix": ("satellite", 0),
    "ph_share": ("share-nodes", 0), "ic_share": ("share-nodes", 0), "ph_search": ("magnifying-glass", 0),
    "ph_record_duo": ("circle-dot", 1), "ic_record_24dp": ("circle-dot", 1),
    "ph_play_fill": ("play", 0), "ic_resume": ("play", 0), "ph_pause_fill": ("pause", 0),
    "ph_pencil": ("pen", 0), "ic_edit": ("pen", 0), "ph_out": ("arrow-right-from-bracket", 0),
    "ph_mountains_fill": ("mountain", 0), "ph_mountains": ("mountain", 0),
    "ph_medal_duo": ("medal", 0), "ph_manual_duo": ("pen-to-square", 0),
    "ph_info_duo": ("circle-info", 0), "ic_info": ("circle-info", 0), "ic_help": ("circle-question", 0),
    "ph_image": ("image", 0), "ph_house_fill": ("house", 0), "ic_home": ("house", 0),
    "ph_history_fill": ("clock-rotate-left", 0), "ic_history": ("clock-rotate-left", 0),
    "ph_gear_six": ("gear", 0), "ph_funnel": ("filter", 0), "ph_fork": ("code-fork", 0),
    "ph_floppy_fill": ("floppy-disk", 0), "ic_save": ("floppy-disk", 0),
    "ph_database_duo": ("database", 0), "ic_database": ("database", 0), "ic_storage": ("database", 0),
    "ph_code": ("code", 0), "ic_code": ("code", 0), "ph_chat": ("comment", 0),
    "ph_chart_bar_fill": ("chart-simple", 0), "ic_bar_chart": ("chart-simple", 0),
    "ph_calendar_check_fill": ("calendar-check", 0), "ph_calendar": ("calendar-days", 0),
    "ph_list": ("list", 0), "ic_list": ("list", 0), "ic_swap_vertical": ("arrows-up-down", 0),
    "ic_map_zoomout": ("magnifying-glass-minus", 0), "ic_map_zoomin": ("magnifying-glass-plus", 0),
    "ic_arrow_left": ("arrow-left", 0), "ic_arrow_right": ("arrow-right", 0), "ic_delete": ("trash-can", 0),
    "ic_changes": ("newspaper", 0), "ic_email": ("envelope", 0), "ic_group": ("users", 0),
    "ic_library_books": ("book", 0),
}

# ---------- leitura de caminho SVG para segmentos absolutos (M, L, C, Z) ----------
TOK = re.compile(r"[MmLlHhVvCcSsQqTtAaZz]|[-+]?(?:\d*\.\d+|\d+\.?)(?:[eE][-+]?\d+)?")

def arc_to_cubic(x1, y1, rx, ry, phi, fa, fs, x2, y2):
    if rx == 0 or ry == 0:
        return [(x1, y1, x2, y2, x2, y2)]
    phi = math.radians(phi); cp, sp = math.cos(phi), math.sin(phi)
    dx, dy = (x1 - x2) / 2, (y1 - y2) / 2
    x1p, y1p = cp * dx + sp * dy, -sp * dx + cp * dy
    rx, ry = abs(rx), abs(ry)
    lam = x1p ** 2 / rx ** 2 + y1p ** 2 / ry ** 2
    if lam > 1:
        rx *= math.sqrt(lam); ry *= math.sqrt(lam)
    num = rx * rx * ry * ry - rx * rx * y1p * y1p - ry * ry * x1p * x1p
    den = rx * rx * y1p * y1p + ry * ry * x1p * x1p
    co = math.sqrt(max(0, num / den)) if den else 0
    if fa == fs: co = -co
    cxp, cyp = co * rx * y1p / ry, -co * ry * x1p / rx
    cx = cp * cxp - sp * cyp + (x1 + x2) / 2
    cy = sp * cxp + cp * cyp + (y1 + y2) / 2
    def ang(ux, uy, vx, vy):
        a = math.atan2(ux * vy - uy * vx, ux * vx + uy * vy)
        return a
    t1 = ang(1, 0, (x1p - cxp) / rx, (y1p - cyp) / ry)
    dt = ang((x1p - cxp) / rx, (y1p - cyp) / ry, (-x1p - cxp) / rx, (-y1p - cyp) / ry)
    if not fs and dt > 0: dt -= 2 * math.pi
    elif fs and dt < 0: dt += 2 * math.pi
    n = max(1, int(math.ceil(abs(dt) / (math.pi / 2) - 1e-9)))
    d = dt / n; k = 4 / 3 * math.tan(d / 4)
    out = []
    def pt(t):
        x, y = rx * math.cos(t), ry * math.sin(t)
        return cp * x - sp * y + cx, sp * x + cp * y + cy
    def der(t):
        x, y = -rx * math.sin(t), ry * math.cos(t)
        return cp * x - sp * y, sp * x + cp * y
    t = t1
    for _ in range(n):
        p0 = pt(t); p3 = pt(t + d); d0 = der(t); d3 = der(t + d)
        out.append((p0[0] + k * d0[0], p0[1] + k * d0[1], p3[0] - k * d3[0], p3[1] - k * d3[1], p3[0], p3[1]))
        t += d
    return out

def parse(d):
    toks = TOK.findall(d); i = 0; segs = []
    x = y = sx = sy = 0; cmd = None; lc = None  # last control (for S/T)
    def num():
        nonlocal i; v = float(toks[i]); i += 1; return v
    while i < len(toks):
        if re.match(r"[A-Za-z]", toks[i]):
            cmd = toks[i]; i += 1
        rel = cmd.islower(); C = cmd.upper()
        ox, oy = (x, y) if rel else (0, 0)
        if C == "M":
            x, y = num() + ox, num() + oy; sx, sy = x, y; segs.append(("M", x, y)); lc = None
            cmd = "l" if rel else "L"
        elif C == "L":
            x, y = num() + ox, num() + oy; segs.append(("L", x, y)); lc = None
        elif C == "H":
            x = num() + (x if rel else 0); segs.append(("L", x, y)); lc = None
        elif C == "V":
            y = num() + (y if rel else 0); segs.append(("L", x, y)); lc = None
        elif C == "C":
            a, b, c, e, f, g = [num() for _ in range(6)]
            segs.append(("C", a + ox, b + oy, c + ox, e + oy, f + ox, g + oy)); lc = ("C", c + ox, e + oy); x, y = f + ox, g + oy
        elif C == "S":
            c, e, f, g = [num() for _ in range(4)]
            a, b = (2 * x - lc[1], 2 * y - lc[2]) if lc and lc[0] == "C" else (x, y)
            segs.append(("C", a, b, c + ox, e + oy, f + ox, g + oy)); lc = ("C", c + ox, e + oy); x, y = f + ox, g + oy
        elif C in "QT":
            if C == "Q":
                qx, qy = num() + ox, num() + oy
            else:
                qx, qy = (2 * x - lc[1], 2 * y - lc[2]) if lc and lc[0] == "Q" else (x, y)
            ex, ey = num() + ox, num() + oy
            segs.append(("C", x + 2 / 3 * (qx - x), y + 2 / 3 * (qy - y), ex + 2 / 3 * (qx - ex), ey + 2 / 3 * (qy - ey), ex, ey))
            lc = ("Q", qx, qy); x, y = ex, ey
        elif C == "A":
            rx, ry, ph = num(), num(), num(); fa, fs = int(num()), int(num()); ex, ey = num() + ox, num() + oy
            for c in arc_to_cubic(x, y, rx, ry, ph, fa, fs, ex, ey):
                segs.append(("C",) + c)
            x, y = ex, ey; lc = None
        elif C == "Z":
            segs.append(("Z",)); x, y = sx, sy; lc = None
    return segs

def points(segs):
    for s in segs:
        if s[0] != "Z":
            for j in range(1, len(s), 2):
                yield s[j], s[j + 1]

def transform(segs, f):
    out = []
    for s in segs:
        if s[0] == "Z": out.append(s); continue
        v = [s[0]]
        for j in range(1, len(s), 2):
            v += list(f(s[j], s[j + 1]))
        out.append(tuple(v))
    return out

def fmt(segs):
    r = []
    for s in segs:
        if s[0] == "Z": r.append("Z")
        else: r.append(s[0] + ",".join(f"{v:.2f}".rstrip("0").rstrip(".") for v in s[1:]))
    return "".join(r)

def glyph(name, trails):
    svg = open(os.path.join(FA, name + ".svg")).read()
    d = " ".join(re.findall(r' d="([^"]+)"', svg))
    segs = parse(d)
    skewed = transform(segs, lambda x, y: (x - SKEW * y, y))  # inclina para a direita (topo à frente)
    xs, ys = zip(*points(skewed))
    w, h = max(xs) - min(xs), max(ys) - min(ys)
    if trails:
        box = (74, 30, 236, 226)   # à direita dos rastros
    else:
        box = (28, 28, 228, 228)
    bw, bh = box[2] - box[0], box[3] - box[1]
    s = min(bw / w, bh / h)
    cx, cy = (box[0] + box[2]) / 2, (box[1] + box[3]) / 2
    mx, my = (max(xs) + min(xs)) / 2, (max(ys) + min(ys)) / 2
    return fmt(transform(skewed, lambda x, y: ((x - mx) * s + cx, (y - my) * s + cy)))

def vector(res, drawable, fa, trails):
    path = None
    for sub in ("drawable-anydpi", "drawable"):
        p = os.path.join(res, sub, drawable + ".xml")
        if os.path.exists(p): path = p; break
    old = open(path).read() if path else ""
    color = "@android:color/white" if "@android:color/white" in old else "#FF000000"
    tint = re.search(r'android:tint="([^"]+)"', old)
    mirror = 'android:autoMirrored="true"' in old
    attrs = ""
    if tint: attrs += f'\n    android:tint="{tint.group(1)}"'
    if mirror: attrs += '\n    android:autoMirrored="true"'
    body = ""
    if trails:
        body += f'    <path android:fillColor="{color}" android:fillAlpha="0.55" android:pathData="{TRAIL1}" />\n'
        body += f'    <path android:fillColor="{color}" android:fillAlpha="0.35" android:pathData="{TRAIL2}" />\n'
    body += f'    <path android:fillColor="{color}" android:pathData="{glyph(fa, trails)}" />\n'
    xml = f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Stride: ícone "{fa}" do Font Awesome Free (CC BY 4.0, https://fontawesome.com), inclinado 10°{" e com rastros de velocidade" if trails else ""} -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp" android:height="24dp"
    android:viewportWidth="256" android:viewportHeight="256"{attrs}>
{body}</vector>
'''
    return path, xml

if __name__ == "__main__":
    res = sys.argv[1]
    prev = sys.argv[3] if len(sys.argv) > 3 and sys.argv[2] == "--preview" else None
    cells = []
    for drawable, (fa, tr) in MAP.items():
        path, xml = vector(res, drawable, fa, tr)
        if path is None:
            print("sem arquivo:", drawable); continue
        if not prev:
            open(path, "w").write(xml)
        ds = re.findall(r'(?:android:fillAlpha="([\d.]+)" )?android:pathData="([^"]+)"', xml)
        svg = "".join(f'<path d="{d}" fill="#F4F6F8" fill-opacity="{a or 1}"/>' for a, d in ds)
        cells.append(f'<div class="c"><svg viewBox="0 0 256 256" width="48" height="48">{svg}</svg><span>{drawable}<br>{fa}</span></div>')
    if prev:
        open(prev, "w").write('<html><body style="margin:0;background:#0E1116;font:11px sans-serif;color:#9aa"><style>.c{display:flex;flex-direction:column;align-items:center;gap:6px;width:120px;text-align:center}</style><div style="display:flex;flex-wrap:wrap;gap:14px;padding:16px;width:1240px">' + "".join(cells) + "</div></body></html>")
    print(len(cells), "ícones")
