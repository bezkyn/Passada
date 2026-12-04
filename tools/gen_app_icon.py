"""Gera o ícone do app (S vazado, opção H do mockup) a partir da fonte do próprio app:
o contorno do "S" em Barlow Condensed ExtraBold Itálico, só com traço, sem preenchimento.
Uso: python3 tools/gen_app_icon.py  (na raiz do repositório; requer fontTools)"""
from fontTools.ttLib import TTFont
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.boundsPen import BoundsPen
from fontTools.pens.transformPen import TransformPen
import os

RES = "app/src/main/res"
font = TTFont(os.path.join(RES, "font/barlow_condensed_extrabold_italic.ttf"))
gs = font.getGlyphSet()
name = font.getBestCmap()[ord("S")]
bp = BoundsPen(gs); gs[name].draw(bp)
x0, y0, x1, y1 = bp.bounds
gw, gh = x1 - x0, y1 - y0

def s_path(cx, cy, height):
    """Contorno do S com altura [height], centrado em (cx, cy), no sistema do vetor (y para baixo)."""
    k = height / gh
    # fonte: y para cima -> vetor: y para baixo
    t = (k, 0, 0, -k, cx - (x0 + gw / 2) * k, cy + (y0 + gh / 2) * k)
    pen = SVGPathPen(gs, ntos=lambda v: f"{v:.2f}".rstrip("0").rstrip("."))
    gs[name].draw(TransformPen(pen, t))
    return pen.getCommands()

INK, CORAL = "#FF0E1116", "#FFFF4B3E"
HEAD = '<?xml version="1.0" encoding="utf-8"?>\n'

def vec(comment, w, vw, body):
    return (f'{HEAD}<!-- Stride: {comment} -->\n<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
            f'    android:width="{w}dp" android:height="{w}dp"\n    android:viewportWidth="{vw}" android:viewportHeight="{vw}">\n{body}</vector>\n')

def stroke(d, color, width):
    return (f'    <path android:pathData="{d}" android:fillColor="#00000000" android:strokeColor="{color}"\n'
            f'        android:strokeWidth="{width}" android:strokeLineJoin="round" />\n')

def fill(d, color):
    return f'    <path android:fillColor="{color}" android:pathData="{d}" />\n'

files = {}
# Ícone adaptativo (108 dp; a área visível depois do recorte é ~72 dp no centro)
fg = s_path(54, 54, 44)
files["drawable/logo_foreground.xml"] = vec('ícone do app, "S" vazado coral (Barlow Condensed ExtraBold Itálico)', 108, 108, stroke(fg, CORAL, 4.2))
files["drawable/logo_background.xml"] = vec("fundo do ícone do app (tinta #0E1116)", 108, 108, fill("M0,0 H108 V108 H0 Z", INK))
files["drawable/logo_monochrome.xml"] = vec('versão monocromática do "S" vazado (ícones temáticos do Android 13+)', 108, 108, stroke(fg, "#FF000000", 4.6))
# Telas e widget: quadrado arredondado tinta (112)
sm = s_path(56, 56, 66)
files["drawable/logo_small.xml"] = vec('"S" vazado em quadrado arredondado (tinta), para telas e widget', 48, 112,
    fill("M28,0 H84 A28,28 0 0 1 112,28 V84 A28,28 0 0 1 84,112 H28 A28,28 0 0 1 0,84 V28 A28,28 0 0 1 28,0 Z", INK) + stroke(sm, CORAL, 7))
files["drawable/logo_combined.xml"] = vec('"S" vazado sobre fundo tinta, quadrado (as telas recortam os cantos)', 108, 112,
    fill("M0,0 H112 V112 H0 Z", INK) + stroke(sm, CORAL, 7))
# Notificação: silhueta branca; traço mais grosso para ler em 24 dp
nt = s_path(12, 12, 19)
files["drawable/notification.xml"] = vec('ícone da notificação, "S" vazado (silhueta branca, exigência do Android)', 24, 24, stroke(nt, "#FFFFFFFF", 2.2))

for rel, xml in files.items():
    open(os.path.join(RES, rel), "w").write(xml)
    print("escrito", rel)
