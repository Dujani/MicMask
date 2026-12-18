#!/usr/bin/env python3
"""No. 42 OMEGA 300: validación visual imagen por imagen captura CI vs referencia.

Mide SSIM, PSNR, MAE, RMSE y Delta E (CIE76 en LAB) global y por
regiones 4x6; genera superposición 50 % y mapa de diferencias.
Uso: visual_compare.py <capturas_dir> <referencias_dir> <salida_dir>
Capturas: diseno-01.png ... diseno-30.png (1008x2240).
Referencias: 01.webp ... 30.webp (pantalla interior recortada si la
imagen traía marco de teléfono, ver manifiesto.json) a mitad de resolución (504 px de
ancho); la captura se reduce a ese tamaño para comparar 1:1 en esa
escala. Clasificación A-E por SSIM/DeltaE, sin afirmar 100 % salvo
SSIM=1 y DeltaE=0 medidos.
"""
import json, math, os, sys
import numpy as np
from PIL import Image


def box_mean(x, k=11):
    p = k // 2
    xp = np.pad(x, ((p, p), (p, p)), mode="edge")
    c = xp.cumsum(0).cumsum(1)
    c = np.pad(c, ((1, 0), (1, 0)))
    s = c[k:, k:] - c[:-k, k:] - c[k:, :-k] + c[:-k, :-k]
    return s / (k * k)


def ssim(a, b):
    a = a.astype(np.float64); b = b.astype(np.float64)
    c1, c2 = (0.01 * 255) ** 2, (0.03 * 255) ** 2
    ma, mb = box_mean(a), box_mean(b)
    va = box_mean(a * a) - ma * ma
    vb = box_mean(b * b) - mb * mb
    cov = box_mean(a * b) - ma * mb
    m = ((2 * ma * mb + c1) * (2 * cov + c2)) / ((ma ** 2 + mb ** 2 + c1) * (va + vb + c2))
    return float(m.mean())


def lab(rgb):
    x = rgb.astype(np.float64) / 255.0
    x = np.where(x > 0.04045, ((x + 0.055) / 1.055) ** 2.4, x / 12.92)
    m = np.array([[0.4124, 0.3576, 0.1805], [0.2126, 0.7152, 0.0722], [0.0193, 0.1192, 0.9505]])
    xyz = x @ m.T / np.array([0.95047, 1.0, 1.08883])
    f = np.where(xyz > 0.008856, np.cbrt(xyz), 7.787 * xyz + 16 / 116)
    return np.stack([116 * f[..., 1] - 16, 500 * (f[..., 0] - f[..., 1]),
                     200 * (f[..., 1] - f[..., 2])], -1)


def classify(s, de):
    if s >= 0.999 and de <= 0.5: return "A"
    if s >= 0.90 and de <= 6: return "B"
    if s >= 0.75 and de <= 12: return "C"
    if s >= 0.50: return "D"
    return "E"


def main():
    cap_dir, ref_dir, out_dir = sys.argv[1:4]
    os.makedirs(out_dir, exist_ok=True)
    rows = []
    inventory = {}
    manifest_p = os.path.join(ref_dir, "manifiesto.json")
    if os.path.exists(manifest_p):
        try:
            for item in json.load(open(manifest_p, encoding="utf-8")):
                inventory[int(item["number"])] = item
        except Exception:
            inventory = {}
    for n in range(1, 31):
        cap_p = os.path.join(cap_dir, f"diseno-{n:02d}.png")
        ref_p = os.path.join(ref_dir, f"{n:02d}.webp")
        if not os.path.exists(cap_p):
            rows.append({"id": f"MICMASK-REF-{n:02d}", "number": n, "error": "sin captura", "state": "DIFFERENCES_DETECTED"}); continue
        ref = Image.open(ref_p).convert("RGB")
        cap = Image.open(cap_p).convert("RGB")
        # No. 41 criterio 1:1: normalizar sin deformar. Lienzo común
        # 504x1120 (proporción de la captura 1008x2240); la referencia se
        # recorta al centro a esa proporción en vez de estirarse (antes
        # diseños como el 18 se deformaban un 56 % y el SSIM medía eso).
        W, H = 504, 1120
        rw, rh = ref.size
        target = W / H
        if rw / rh > target:
            nw = int(rh * target); x0 = (rw - nw) // 2
            ref = ref.crop((x0, 0, x0 + nw, rh))
        else:
            nh = int(rw / target); y0 = (rh - nh) // 2
            ref = ref.crop((0, y0, rw, y0 + nh))
        ref = ref.resize((W, H), Image.LANCZOS)
        cap_small = cap.resize((W, H), Image.LANCZOS)
        # Enmascarar barra de estado y gesto inferior: hora/batería de la
        # lámina nunca coinciden con el emulador y no son diseño de la app.
        a = np.asarray(cap_small).astype(np.float64)[45:H - 30]
        b = np.asarray(ref).astype(np.float64)[45:H - 30]
        diff = a - b
        mae = float(np.abs(diff).mean()); rmse = float(np.sqrt((diff ** 2).mean()))
        psnr = float(20 * math.log10(255 / rmse)) if rmse > 0 else float("inf")
        s = float(np.mean([ssim(a[..., c], b[..., c]) for c in range(3)]))
        de_map = np.sqrt(((lab(a) - lab(b)) ** 2).sum(-1))
        de = float(de_map.mean())
        h, w = de_map.shape; regions = []
        for r in range(6):
            for c in range(4):
                cell = de_map[r * h // 6:(r + 1) * h // 6, c * w // 4:(c + 1) * w // 4]
                regions.append(round(float(cell.mean()), 2))
        ref.save(os.path.join(out_dir, f"original-{n:02d}.png"))
        cap_small.save(os.path.join(out_dir, f"captura-{n:02d}.png"))
        Image.blend(cap_small, ref, 0.5).save(os.path.join(out_dir, f"superposicion-{n:02d}.png"))
        Image.fromarray(np.clip(np.abs(diff) * 3, 0, 255).astype(np.uint8)).save(
            os.path.join(out_dir, f"diferencias-{n:02d}.png"))
        cls = classify(s, de)
        worst = int(np.argmax(regions))
        discrepancies = []
        if s < 0.20:
            discrepancies.append({"severity": "critica", "type": "geometria/estructura",
                "detail": f"SSIM {s:.4f}: la distribucion renderizada difiere de forma importante de la referencia."})
        elif s < 0.50:
            discrepancies.append({"severity": "alta", "type": "geometria/estructura",
                "detail": f"SSIM {s:.4f}: diferencias estructurales visibles."})
        elif s < 0.90:
            discrepancies.append({"severity": "media", "type": "geometria/estructura",
                "detail": f"SSIM {s:.4f}: diferencias parciales de distribucion."})
        if de > 30:
            discrepancies.append({"severity": "critica", "type": "cromatica/material",
                "detail": f"DeltaE medio {de:.2f}: color/material alejados de la lamina."})
        elif de > 12:
            discrepancies.append({"severity": "alta", "type": "cromatica/material",
                "detail": f"DeltaE medio {de:.2f}: diferencias cromaticas visibles."})
        elif de > 6:
            discrepancies.append({"severity": "media", "type": "cromatica/material",
                "detail": f"DeltaE medio {de:.2f}: diferencias cromaticas parciales."})
        discrepancies.append({"severity": "media", "type": "tipografia/iconografia",
            "detail": "Fuente e iconos exactos de la lamina no identificables con licencia verificable; sustitucion documentada sistema/Miuix + Material."})
        discrepancies.append({"severity": "baja", "type": "region-peor",
            "detail": f"Peor region 4x6: fila {worst // 4 + 1}, columna {worst % 4 + 1}, DeltaE {regions[worst]:.2f}."})
        if cls in ("A", "B") and de <= 6:
            state = "VISUAL_VALIDATED"
        elif cls == "C":
            state = "VALIDATED_WITH_DOCUMENTED_LIMITATIONS"
        else:
            state = "DIFFERENCES_DETECTED"
        inv = inventory.get(n, {})
        rows.append({"id": f"MICMASK-REF-{n:02d}", "number": n,
                     "reference": inv.get("original"), "reference_sha256": inv.get("sha256"),
                     "reference_size": inv.get("original_size"), "inner_crop_px": inv.get("inner_crop_px"),
                     "capture_size": list(cap.size), "compare_size": [504, 1120],
                     "normalization": "recorte central sin deformar a 504x1120; barra de estado y gesto enmascarados",
                     "files": {"original": f"original-{n:02d}.png", "capture": f"captura-{n:02d}.png",
                               "overlay": f"superposicion-{n:02d}.png", "difference_map": f"diferencias-{n:02d}.png"},
                     "ssim": round(s, 4), "psnr_db": round(psnr, 2), "mae": round(mae, 2),
                     "rmse": round(rmse, 2), "delta_e_mean": round(de, 2),
                     "delta_e_regions_4x6": regions,
                     "pixels_delta_e_gt_12_pct": round(float((de_map > 12).mean() * 100), 2),
                     "pixels_delta_e_gt_30_pct": round(float((de_map > 30).mean() * 100), 2),
                     "class": cls, "state": state, "discrepancies": discrepancies,
                     "corrections_applied": [
                         "Material OMEGA por familia (cristal/metal/carbono/pastel/perla/madera/mate) con textura, reflejos y bisel.",
                         "Cristal Haze Materials en navegacion/top bar/desplegables y onda Lottie local en el heroe.",
                         "Fondo 2.5D con horizonte/perspectiva en disenos 01-30, sin captura de fondo."],
                     "result": state})
        print(rows[-1])
    ok = [r for r in rows if "ssim" in r]
    report = {"designs": rows,
              "mean_ssim": round(float(np.mean([r["ssim"] for r in ok])), 4) if ok else None,
              "mean_delta_e": round(float(np.mean([r["delta_e_mean"] for r in ok])), 2) if ok else None,
              "note": "No. 42 OMEGA 300: lienzo normalizado 504x1120 sin deformar (recorte central "
                      "de la referencia), barra de estado y gesto enmascarados; "
                      "captura 1008x2240. 100% solo si SSIM=1 y DeltaE=0."}
    json.dump(report, open(os.path.join(out_dir, "informe.json"), "w"), indent=2, ensure_ascii=False)
    md = ["# No. 42 OMEGA 300 — Validación visual imagen por imagen (diseños 1–30)", "",
          "| ID | SSIM | PSNR dB | MAE | RMSE | DeltaE | Clase | Estado |", "|---|---|---|---|---|---|---|---|"]
    for r in rows:
        md.append(f"| {r['id']} | {r.get('ssim','—')} | {r.get('psnr_db','—')} | {r.get('mae','—')} "
                  f"| {r.get('rmse','—')} | {r.get('delta_e_mean','—')} | {r.get('class', r.get('error','—'))} | {r.get('state','—')} |")
    md += ["", f"SSIM medio: {report['mean_ssim']} · DeltaE medio: {report['mean_delta_e']}",
           "", report["note"],
           "Clases: A verificada (SSIM≥0.999, ΔE≤0.5), B alta, C parcial, D funcional con diferencias, E incompleta."]
    open(os.path.join(out_dir, "informe.md"), "w").write("\n".join(md) + "\n")
    for r in rows:
        lines = [f"# {r['id']} — Informe individual", "",
                 f"- Referencia: {r.get('reference')} · SHA-256 {r.get('reference_sha256')}",
                 f"- Tamaño referencia: {r.get('reference_size')} · recorte interior: {r.get('inner_crop_px')}",
                 f"- Captura CI: {r.get('capture_size')} · normalización: {r.get('normalization')}",
                 f"- Archivos: {r.get('files')}",
                 f"- Métricas: SSIM {r.get('ssim')} · PSNR {r.get('psnr_db')} dB · MAE {r.get('mae')} · RMSE {r.get('rmse')} · DeltaE {r.get('delta_e_mean')}",
                 f"- Píxeles DeltaE>12: {r.get('pixels_delta_e_gt_12_pct')} % · DeltaE>30: {r.get('pixels_delta_e_gt_30_pct')} %",
                 f"- Clase: {r.get('class')} · Estado: {r.get('state')}", "", "## Discrepancias"]
        for d in r.get("discrepancies", []):
            lines.append(f"- [{d['severity']}] {d['type']}: {d['detail']}")
        lines += ["", "## Correcciones aplicadas"]
        for c in r.get("corrections_applied", []):
            lines.append(f"- {c}")
        lines += ["", f"## Resultado\n\n{r.get('result')}"]
        open(os.path.join(out_dir, f"informe-{r['number']:02d}.md"), "w").write("\n".join(lines) + "\n")
    print("\n".join(md))
    return 0 if len(ok) == 30 else 1


if __name__ == "__main__":
    sys.exit(main())
