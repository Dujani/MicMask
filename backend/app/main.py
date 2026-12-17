"""NUBE propia de MicMask (fase 10).

Backend independiente FastAPI para correr en la computadora de casa o en un
servidor rentado. Sin dependencia de una nube comercial: reconocimiento,
traducción y voz son motores opcionales que se instalan en el servidor; si
un motor no está instalado, la respuesta lo dice en español en vez de
inventar un resultado.

Seguridad: token generado por el servidor (o fijado por entorno), límites
por token, temporales borrados al terminar cada frase y HTTPS mediante el
proxy inverso incluido (Caddy). En casa se recomienda red local o Tailscale
sin abrir puertos a internet.
"""

from __future__ import annotations

import base64
import hashlib
import hmac
import importlib.util
import os
import secrets
import shutil
import subprocess
import tempfile
import time
from collections import defaultdict, deque
from pathlib import Path

from fastapi import Depends, FastAPI, Header, HTTPException, WebSocket, WebSocketDisconnect
from pydantic import BaseModel, Field

VERSION = "1.1.0"
STARTED = time.time()
LANGS = {"auto", "es", "en", "pt", "fr", "de", "it", "ja", "zh"}


def _env(name: str, default: str = "") -> str:
    return os.environ.get(name, default).strip()


DATA_DIR = Path(_env("MICMASK_DATA_DIR", "data"))
MODELS_DIR = Path(_env("MICMASK_MODELS_DIR", str(DATA_DIR / "models")))
TMP_DIR = DATA_DIR / "tmp"
RATE_PER_MIN = max(1, int(_env("MICMASK_RATE_PER_MIN", "30") or "30"))
MAX_AUDIO_BYTES = max(1, int(_env("MICMASK_MAX_AUDIO_MB", "10") or "10")) * 1024 * 1024
WHISPER_MODEL = _env("MICMASK_WHISPER_MODEL")
PIPER_VOICE = _env("MICMASK_PIPER_VOICE")
PIPER_BIN = _env("MICMASK_PIPER_BIN", "piper")


def _load_or_create_token() -> str:
    fixed = _env("MICMASK_TOKEN")
    if fixed:
        return fixed
    DATA_DIR.mkdir(parents=True, exist_ok=True)
    token_file = DATA_DIR / "token.txt"
    if token_file.exists():
        value = token_file.read_text(encoding="utf-8").strip()
        if value:
            return value
    value = secrets.token_urlsafe(32)
    token_file.write_text(value + "\n", encoding="utf-8")
    try:
        token_file.chmod(0o600)
    except OSError:
        pass
    return value


TOKEN = _load_or_create_token()
_hits: dict[str, deque[float]] = defaultdict(deque)
_whisper = None


def _check_rate(token: str) -> None:
    now = time.time()
    key = hashlib.sha256(token.encode()).hexdigest()
    bucket = _hits[key]
    while bucket and now - bucket[0] > 60:
        bucket.popleft()
    if len(bucket) >= RATE_PER_MIN:
        raise HTTPException(429, "Límite de frases por minuto alcanzado en tu servidor. Espera un poco.")
    bucket.append(now)


def require_token(authorization: str = Header(default="")) -> str:
    token = authorization[7:].strip() if authorization.lower().startswith("bearer ") else ""
    if not token or not hmac.compare_digest(token, TOKEN):
        raise HTTPException(401, "Token no válido. Copia el token de tu servidor en la aplicación.")
    _check_rate(token)
    return token


def _module(name: str) -> bool:
    return importlib.util.find_spec(name) is not None


def engines() -> dict:
    return {
        "asr": {
            "available": _module("faster_whisper") and bool(WHISPER_MODEL),
            "engine": "faster-whisper" if _module("faster_whisper") else None,
            "model": WHISPER_MODEL or None,
        },
        "translate": {
            "available": _module("argostranslate"),
            "engine": "argostranslate" if _module("argostranslate") else None,
        },
        "tts": {
            "available": bool(PIPER_VOICE) and Path(PIPER_VOICE).exists()
            and shutil.which(PIPER_BIN) is not None,
            "engine": "piper" if shutil.which(PIPER_BIN) else None,
            "voice": Path(PIPER_VOICE).name if PIPER_VOICE else None,
        },
    }


def gpu_info() -> dict:
    try:
        import torch  # type: ignore

        if torch.cuda.is_available():
            return {"available": True, "name": torch.cuda.get_device_name(0)}
    except Exception:
        pass
    if Path("/dev/nvidia0").exists():
        return {"available": True, "name": "GPU NVIDIA detectada"}
    return {"available": False, "name": None}


def models_list() -> list[dict]:
    if not MODELS_DIR.exists():
        return []
    return [
        {"name": p.name, "bytes": p.stat().st_size}
        for p in sorted(MODELS_DIR.iterdir())
        if p.is_file()
    ][:100]


def cleanup_tmp(max_age_s: int = 3600) -> int:
    removed = 0
    if TMP_DIR.exists():
        now = time.time()
        for p in TMP_DIR.iterdir():
            if p.is_file() and now - p.stat().st_mtime > max_age_s:
                p.unlink(missing_ok=True)
                removed += 1
    return removed


def transcribe(wav: bytes, src: str) -> str:
    if not _module("faster_whisper") or not WHISPER_MODEL:
        raise HTTPException(
            503,
            "Tu servidor no tiene reconocimiento instalado. Instala el extra "
            "faster-whisper y fija MICMASK_WHISPER_MODEL (ver docs/nube-propia.md).",
        )
    global _whisper
    TMP_DIR.mkdir(parents=True, exist_ok=True)
    tmp = None
    try:
        with tempfile.NamedTemporaryFile(dir=TMP_DIR, suffix=".wav", delete=False) as fh:
            fh.write(wav)
            tmp = Path(fh.name)
        if _whisper is None:
            from faster_whisper import WhisperModel  # type: ignore

            device = "cuda" if gpu_info()["available"] else "cpu"
            _whisper = WhisperModel(WHISPER_MODEL, device=device)
        segments, _info = _whisper.transcribe(
            str(tmp), language=None if src == "auto" else src, vad_filter=True
        )
        return " ".join(s.text.strip() for s in segments).strip()
    finally:
        if tmp is not None:
            tmp.unlink(missing_ok=True)


def translate(text: str, src: str, dst: str) -> str:
    if src == dst or not dst:
        return text
    if src == "auto":
        raise HTTPException(400, "Elige el idioma de origen para traducir en tu servidor.")
    if not _module("argostranslate"):
        raise HTTPException(
            503,
            "Tu servidor no tiene traducción instalada. Instala el extra "
            "argostranslate y su paquete de idioma (ver docs/nube-propia.md).",
        )
    try:
        import argostranslate.translate as argos  # type: ignore

        installed = argos.get_installed_languages()
        from_lang = next((l for l in installed if l.code == src), None)
        to_lang = next((l for l in installed if l.code == dst), None)
        if from_lang is None or to_lang is None:
            raise HTTPException(
                503,
                f"Tu servidor no tiene el paquete de traducción {src}→{dst} de Argos Translate.",
            )
        return from_lang.get_translation(to_lang).translate(text)
    except HTTPException:
        raise
    except Exception as exc:  # motor presente pero paquete roto
        raise HTTPException(503, f"La traducción de tu servidor falló: {exc}") from exc


def synthesize(text: str) -> bytes | None:
    """Voz base Piper si está configurada; si no, la app lee en local."""
    if not (PIPER_VOICE and Path(PIPER_VOICE).exists() and shutil.which(PIPER_BIN)):
        return None
    TMP_DIR.mkdir(parents=True, exist_ok=True)
    tmp = None
    try:
        with tempfile.NamedTemporaryFile(dir=TMP_DIR, suffix=".wav", delete=False) as fh:
            tmp = Path(fh.name)
        subprocess.run(
            [PIPER_BIN, "--model", PIPER_VOICE, "--output_file", str(tmp)],
            input=text.encode("utf-8"), check=True, timeout=120,
            stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL,
        )
        return tmp.read_bytes()
    except Exception as exc:
        raise HTTPException(503, f"La voz Piper de tu servidor falló: {exc}") from exc
    finally:
        if tmp is not None:
            tmp.unlink(missing_ok=True)


class PhraseIn(BaseModel):
    text: str = Field(default="", max_length=1000)
    src: str = "auto"
    dst: str = "en"
    audio_b64: str = ""


def process_phrase(payload: PhraseIn) -> dict:
    if payload.src not in LANGS or payload.dst not in LANGS or payload.dst == "auto":
        raise HTTPException(400, "Idioma no admitido por tu servidor.")
    t0 = time.time()
    cleanup_tmp()
    recognized = ""
    text = payload.text.strip()
    if payload.audio_b64:
        try:
            wav = base64.b64decode(payload.audio_b64, validate=True)
        except Exception as exc:
            raise HTTPException(400, "El audio recibido no es válido.") from exc
        if len(wav) > MAX_AUDIO_BYTES:
            raise HTTPException(413, "La frase es demasiado larga para tu servidor.")
        recognized = transcribe(wav, payload.src)
        if not recognized:
            raise HTTPException(422, "Tu servidor no reconoció voz en la grabación.")
        text = recognized
    if not text:
        raise HTTPException(400, "Escribe una frase o graba tu voz.")
    translated = translate(text, payload.src, payload.dst)
    audio = synthesize(translated)
    return {
        "recognized": recognized,
        "translated": translated,
        "audio_b64": base64.b64encode(audio).decode() if audio else "",
        "audio_note": "" if audio else
        "Sin voz Piper en el servidor: la aplicación lee con tu voz clonada local.",
        "elapsed_ms": int((time.time() - t0) * 1000),
    }


# Módulos NUBE instalables uno por uno (No. 23). El servidor detecta de
# verdad qué hay instalado (módulo Python o binario); lo no instalado se
# reporta como tal, nunca como disponible. Licencias en docs/nube-propia.md.
CLOUD_MODULES = [
    ("xtts", "TTS"), ("openvoice", "openvoice"), ("gpt-sovits", "gpt_sovits"),
    ("cosyvoice", "cosyvoice"), ("f5-tts", "f5_tts"), ("fish-speech", "fish_speech"),
    ("spark-tts", "sparktts"), ("styletts2", "styletts2"), ("melotts", "melo"),
    ("seed-vc", "seed_vc"), ("speechbrain", "speechbrain"), ("nemo", "nemo"),
    ("praat", "parselmouth"), ("opensmile", "opensmile"), ("librosa", "librosa"),
    ("whisperx", "whisperx"), ("mfa", "montreal_forced_aligner"),
    ("world", "pyworld"), ("hifigan", "hifigan"), ("bigvgan", "bigvgan"),
    ("vocos", "vocos"),
]


def cloud_modules() -> list[dict]:
    return [
        {"id": mid, "installed": _module(detect) or shutil.which(detect) is not None}
        for mid, detect in CLOUD_MODULES
    ]


def ram_info() -> dict:
    total = available = None
    try:
        for line in Path("/proc/meminfo").read_text().splitlines():
            if line.startswith("MemTotal:"):
                total = int(line.split()[1]) * 1024
            elif line.startswith("MemAvailable:"):
                available = int(line.split()[1]) * 1024
    except Exception:
        pass
    return {"total_bytes": total, "available_bytes": available}


app = FastAPI(title="MicMask NUBE propia", version=VERSION)


@app.get("/health")
def health() -> dict:
    return {"ok": True, "version": VERSION}


@app.get("/")
def root() -> dict:
    return {"service": "MicMask NUBE propia", "version": VERSION, "docs": "/docs"}


@app.get("/api/v1/status")
def status(_token: str = Depends(require_token)) -> dict:
    return {
        "version": VERSION,
        "uptime_s": int(time.time() - STARTED),
        "gpu": gpu_info(),
        "ram": ram_info(),
        "modules": cloud_modules(),
        "engines": engines(),
        "models": models_list(),
        "limits": {"rate_per_min": RATE_PER_MIN, "max_audio_bytes": MAX_AUDIO_BYTES},
    }


@app.get("/api/v1/models")
def models(_token: str = Depends(require_token)) -> dict:
    return {"models": models_list()}


@app.post("/api/v1/phrase")
def phrase(payload: PhraseIn, _token: str = Depends(require_token)) -> dict:
    return process_phrase(payload)


@app.post("/api/v1/admin/token/rotate")
def rotate_token(_token: str = Depends(require_token)) -> dict:
    global TOKEN
    if _env("MICMASK_TOKEN"):
        raise HTTPException(409, "El token está fijado por entorno; cámbialo allí y reinicia.")
    TOKEN = secrets.token_urlsafe(32)
    DATA_DIR.mkdir(parents=True, exist_ok=True)
    token_file = DATA_DIR / "token.txt"
    token_file.write_text(TOKEN + "\n", encoding="utf-8")
    try:
        token_file.chmod(0o600)
    except OSError:
        pass
    return {"token": TOKEN, "note": "Guárdalo ahora: sustituye al anterior."}


@app.delete("/api/v1/admin/tmp")
def clear_tmp(_token: str = Depends(require_token)) -> dict:
    return {"removed": cleanup_tmp(max_age_s=0)}


@app.websocket("/ws/audio")
async def ws_audio(ws: WebSocket) -> None:
    """Audio por WebSocket: JSON start, trozos binarios WAV, JSON end."""
    auth = ws.headers.get("authorization", "")
    token = auth[7:].strip() if auth.lower().startswith("bearer ") else ws.query_params.get("token", "")
    if not token or not hmac.compare_digest(token, TOKEN):
        await ws.close(code=4401)
        return
    await ws.accept()
    src, dst = "auto", "en"
    chunks: list[bytes] = []
    total = 0
    try:
        while True:
            msg = await ws.receive()
            if msg.get("type") == "websocket.disconnect":
                return
            if msg.get("bytes"):
                total += len(msg["bytes"])
                if total > MAX_AUDIO_BYTES:
                    await ws.send_json({"error": "La frase es demasiado larga para tu servidor."})
                    chunks, total = [], 0
                    continue
                chunks.append(msg["bytes"])
                continue
            text = msg.get("text") or ""
            if not text:
                continue
            import json

            try:
                data = json.loads(text)
            except ValueError:
                await ws.send_json({"error": "Mensaje no válido."})
                continue
            kind = data.get("type")
            if kind == "start":
                src = str(data.get("src", "auto"))
                dst = str(data.get("dst", "en"))
                chunks, total = [], 0
                await ws.send_json({"type": "ready"})
            elif kind == "end":
                try:
                    _check_rate(token)
                    result = process_phrase(PhraseIn(
                        src=src, dst=dst,
                        audio_b64=base64.b64encode(b"".join(chunks)).decode(),
                    ))
                    await ws.send_json({"type": "result", **result})
                except HTTPException as exc:
                    await ws.send_json({"type": "error", "error": exc.detail})
                chunks, total = [], 0
            elif kind == "ping":
                await ws.send_json({"type": "pong"})
    except WebSocketDisconnect:
        return
