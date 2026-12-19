"""Pruebas locales del backend NUBE (sin servidor real ni motores pesados)."""

import base64
import os
import sys
from pathlib import Path

os.environ["MICMASK_TOKEN"] = "token-de-prueba"
os.environ["MICMASK_DATA_DIR"] = str(Path(__file__).parent / ".tmp-data")
sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from fastapi.testclient import TestClient  # noqa: E402

from app.main import app  # noqa: E402

client = TestClient(app)
AUTH = {"Authorization": "Bearer token-de-prueba"}


def test_health_sin_token():
    r = client.get("/health")
    assert r.status_code == 200 and r.json()["ok"] is True


def test_status_exige_token_y_reporta_estado_real():
    assert client.get("/api/v1/status").status_code == 401
    assert client.get("/api/v1/status", headers={"Authorization": "Bearer malo"}).status_code == 401
    r = client.get("/api/v1/status", headers=AUTH)
    assert r.status_code == 200
    body = r.json()
    assert body["version"]
    assert "gpu" in body and "engines" in body and "models" in body
    assert body["limits"]["rate_per_min"] >= 1


def test_frase_texto_mismo_idioma_sin_motor():
    r = client.post("/api/v1/phrase", headers=AUTH,
                    json={"text": "hola mundo", "src": "es", "dst": "es"})
    assert r.status_code == 200
    body = r.json()
    assert body["translated"] == "hola mundo"
    assert body["audio_b64"] == ""  # sin Piper: la app lee en local, dicho en la nota
    assert "voz clonada local" in body["audio_note"]


def test_traduccion_sin_motor_es_honesta():
    r = client.post("/api/v1/phrase", headers=AUTH,
                    json={"text": "hola", "src": "es", "dst": "en"})
    # Sin argostranslate instalado debe decirlo (503), nunca inventar.
    if r.status_code != 200:
        assert r.status_code == 503
        assert "traducción" in r.json()["detail"]


def test_audio_sin_reconocimiento_es_honesto():
    wav = base64.b64encode(b"RIFF" + b"\x00" * 100).decode()
    r = client.post("/api/v1/phrase", headers=AUTH,
                    json={"src": "es", "dst": "es", "audio_b64": wav})
    if r.status_code != 200:
        assert r.status_code == 503
        assert "reconocimiento" in r.json()["detail"]


def test_idioma_no_admitido_y_frase_vacia():
    assert client.post("/api/v1/phrase", headers=AUTH,
                       json={"text": "hola", "src": "xx", "dst": "es"}).status_code == 400
    assert client.post("/api/v1/phrase", headers=AUTH,
                       json={"text": "", "src": "es", "dst": "es"}).status_code == 400


def test_websocket_exige_token_y_responde_ping():
    with client.websocket_connect("/ws/audio", headers=AUTH) as ws:
        ws.send_json({"type": "ping"})
        assert ws.receive_json()["type"] == "pong"
        ws.send_json({"type": "start", "src": "es", "dst": "es"})
        assert ws.receive_json()["type"] == "ready"


def test_status_modulos_nube_y_ram_reales():
    r = client.get("/api/v1/status", headers=AUTH)
    body = r.json()
    assert len(body["modules"]) == 21
    assert all("id" in m and isinstance(m["installed"], bool) for m in body["modules"])
    assert "total_bytes" in body["ram"]


def _wav_b64(payload=b"\x00\x00" * 160):
    wav = b"RIFF" + (36 + len(payload)).to_bytes(4, "little") + b"WAVEfmt " \
        + (16).to_bytes(4, "little") + b"\x01\x00\x01\x00\x80\x3e\x00\x00" \
        + b"\x00\x7d\x00\x00\x02\x00\x10\x00data" \
        + len(payload).to_bytes(4, "little") + payload
    return base64.b64encode(wav).decode(), wav


def test_seed_vc_exige_token_y_sin_configurar_es_honesto(monkeypatch):
    monkeypatch.delenv("MICMASK_SEEDVC_DIR", raising=False)
    body = {"source_b64": _wav_b64()[0], "reference_b64": _wav_b64()[0]}
    assert client.post("/api/v1/modules/seed-vc/convert", json=body).status_code == 401
    r = client.post("/api/v1/modules/seed-vc/convert", headers=AUTH, json=body)
    assert r.status_code == 503
    assert "MICMASK_SEEDVC_DIR" in r.json()["detail"]
    assert "archivado" in r.json()["detail"]
    mods = {m["id"]: m for m in client.get("/api/v1/status", headers=AUTH).json()["modules"]}
    assert mods["seed-vc"]["experimental"] is True
    assert mods["seed-vc"]["endpoint"] == "/api/v1/modules/seed-vc/convert"


def test_seed_vc_convierte_con_checkout_real(monkeypatch, tmp_path):
    # Checkout falso local: inference.py copia el origen a la salida. Prueba
    # el camino real (validación, subproceso sin shell, temporales, respuesta)
    # sin descargar Seed-VC ni pesos.
    checkout = tmp_path / "seed-vc"
    checkout.mkdir()
    (checkout / "inference.py").write_text(
        "import argparse, pathlib, shutil\n"
        "p = argparse.ArgumentParser()\n"
        "p.add_argument('--source'); p.add_argument('--target')\n"
        "p.add_argument('--output'); p.add_argument('--diffusion-steps')\n"
        "p.add_argument('--length-adjust'); p.add_argument('--inference-cfg-rate')\n"
        "p.add_argument('--f0-condition'); p.add_argument('--auto-f0-adjust')\n"
        "p.add_argument('--semi-tone-shift')\n"
        "a = p.parse_args()\n"
        "assert pathlib.Path(a.target).is_file()\n"
        "shutil.copy(a.source, pathlib.Path(a.output) / 'converted.wav')\n",
        encoding="utf-8")
    monkeypatch.setenv("MICMASK_SEEDVC_DIR", str(checkout))
    monkeypatch.setenv("MICMASK_SEEDVC_PYTHON", sys.executable)
    src_b64, src_wav = _wav_b64()
    r = client.post("/api/v1/modules/seed-vc/convert", headers=AUTH, json={
        "source_b64": src_b64, "reference_b64": _wav_b64()[0]})
    assert r.status_code == 200, r.text
    body = r.json()
    assert body["module"] == "seed-vc" and body["experimental"] is True
    assert base64.b64decode(body["audio_b64"]) == src_wav
    assert "no estable" in body["note"]
    mods = {m["id"]: m for m in client.get("/api/v1/status", headers=AUTH).json()["modules"]}
    assert mods["seed-vc"]["installed"] is True
    # Entradas inválidas: error completo, nunca resultado inventado.
    bad = client.post("/api/v1/modules/seed-vc/convert", headers=AUTH, json={
        "source_b64": base64.b64encode(b"no es wav").decode(),
        "reference_b64": _wav_b64()[0]})
    assert bad.status_code == 400 and "origen" in bad.json()["detail"]
    assert client.post("/api/v1/modules/seed-vc/convert", headers=AUTH, json={
        "source_b64": src_b64, "reference_b64": _wav_b64()[0],
        "diffusion_steps": 0}).status_code == 422


def test_seed_vc_fallo_del_servidor_error_completo(monkeypatch, tmp_path):
    checkout = tmp_path / "seed-vc-roto"
    checkout.mkdir()
    (checkout / "inference.py").write_text(
        "import sys; print('falta un peso de prueba', file=sys.stderr); sys.exit(3)\n",
        encoding="utf-8")
    monkeypatch.setenv("MICMASK_SEEDVC_DIR", str(checkout))
    monkeypatch.setenv("MICMASK_SEEDVC_PYTHON", sys.executable)
    r = client.post("/api/v1/modules/seed-vc/convert", headers=AUTH, json={
        "source_b64": _wav_b64()[0], "reference_b64": _wav_b64()[0]})
    assert r.status_code == 503
    assert "código 3" in r.json()["detail"]
    assert "falta un peso de prueba" in r.json()["detail"]
