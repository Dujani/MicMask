#!/usr/bin/env python3
"""No.29 comparación offline tokens vs referencias 21-30 (sin emulador:
no SSIM/PSNR; distancia RGB de acento/secundario/fondo medidos)."""
import re,math
REF={21:("#000000","#7A5DCB","#0ADCF8"),22:("#000000","#85D511","#BDFF2B"),
23:("#000000","#D85510","#FE8B2E"),24:("#000000","#D6BB2D","#F3C17D"),
25:("#000000","#CA0D85","#FA3AD6"),26:("#000000","#5B9CCE","#68E4F9"),
27:("#000000","#05CCCC","#FF7A66"),28:("#000000","#FFC602","#E2C67A"),
29:("#000000","#D8DDE3","#FFFFFF"),30:("#000000","#43E6A6","#2B7DDE")}
src=open('app/src/main/kotlin/com/taocrypt/micmask/ui2/DesignThemes.kt').read()
def rgb(h): return tuple(int(h[i:i+2],16) for i in (1,3,5))
def dist(a,b): return round(math.sqrt(sum((x-y)**2 for x,y in zip(rgb(a),rgb(b)))),1)
rows=[]
for n,(bg,pri,sec) in REF.items():
    m=re.search(r'p\(%d,.*?0xFF([0-9A-F]{6}), 0xFF[0-9A-F]{6}, 0xFF[0-9A-F]{6}, 0xFF([0-9A-F]{6}), 0xFF[0-9A-F]{6}, 0xFF([0-9A-F]{6})'%n,src,re.S)
    got=tuple('#'+g for g in m.groups())
    rows.append((n,dist(got[0],bg),dist(got[1],pri),dist(got[2],sec)))
out=["# No. 29 — Comparación offline tokens vs referencias 21–30","",
"Sin captura de emulador/dispositivo en CI: no hay SSIM/PSNR honestos.",
"Distancia RGB (0 = idéntico) fondo/acento/secundario token vs píxel medido:","",
"| N.º | Fondo | Acento | Secundario |","|---|---|---|---|"]
out+=[f"| {n} | {a} | {b} | {c} |" for n,a,b,c in rows]
out+=["","Diferencias pendientes: geometría/material/glow exactos y SSIM/PSNR",
"requieren captura en emulador o RedMagic; la captura de Dujani manda."]
open('docs/diseno-29-comparacion.md','w').write("\n".join(out)+"\n")
print(rows)
