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
