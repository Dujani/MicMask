#!/usr/bin/env python3
"""No. 42 OMEGA 300: verifica integración física en la APK final.

Comprueba tamaño/SHA-256, ABI de bibliotecas nativas, presencia de la
composición Lottie local y descriptores de clases de los motores
externos en los DEX. No instala ni ejecuta la APK.
Uso: omega_verify_apk.py <apk>
"""
import hashlib
import json
import os
import sys
import zipfile

ENGINES = {
    "haze": b"Ldev/chrisbanes/haze/",
    "haze_materials": b"Ldev/chrisbanes/haze/materials/",
    "miuix_blur": b"Ltop/yukonga/miuix/kmp/blur/",
    "lottie": b"Lcom/airbnb/lottie/",
    "lottie_compose": b"Lcom/airbnb/lottie/compose/",
    "sceneview": b"Lio/github/sceneview/",
    "filament": b"Lcom/google/android/filament/",
    "omega_3d_adapter": b"Lcom/taocrypt/micmask/ui2/Omega3DHeroKt;",
    "omega_adapter": b"Lcom/taocrypt/micmask/ui2/OmegaVisual;",
}


def main() -> int:
    if len(sys.argv) != 2:
        print(__doc__)
        return 2
    apk = sys.argv[1]
    data = open(apk, "rb").read()
    result = {
        "apk": os.path.basename(apk),
        "size_bytes": len(data),
        "sha256": hashlib.sha256(data).hexdigest(),
        "engines_in_dex": {},
        "native_libraries": [],
        "lottie_resource_entries": [],
    }
    with zipfile.ZipFile(apk) as z:
        names = z.namelist()
        dex = b"".join(z.read(n) for n in names if n.startswith("classes") and n.endswith(".dex"))
        result["dex_entries"] = [n for n in names if n.startswith("classes") and n.endswith(".dex")]
        for name, marker in ENGINES.items():
            result["engines_in_dex"][name] = marker in dex
        result["native_libraries"] = sorted(n for n in names if n.startswith("lib/") and n.endswith(".so"))
        result["lottie_resource_entries"] = sorted(
            n for n in names if "omega_wave" in n or n.endswith("/omega_wave.json")
        )
        # El recurso raw puede quedar renombrado por AAPT; el nombre lógico
        # también aparece en resources.arsc.
        arsc = z.read("resources.arsc") if "resources.arsc" in names else b""
        result["omega_wave_in_resources_arsc"] = b"omega_wave" in arsc or "omega_wave".encode("utf-16le") in arsc
    result["verified"] = bool(
        all(result["engines_in_dex"].values())
        and (result["lottie_resource_entries"] or result["omega_wave_in_resources_arsc"])
    )
    print(json.dumps(result, indent=2, ensure_ascii=False))
    return 0 if result["verified"] else 1


if __name__ == "__main__":
    sys.exit(main())
