"""Lectura/escritura JSON y caché 24h. La caché vive en su propia carpeta."""
import json
import os
import time

from . import config


def read_json(path, default):
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return default


def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    tmp = path.with_suffix(".tmp")
    tmp.write_text(json.dumps(data, ensure_ascii=False, indent=1), encoding="utf-8")
    os.replace(tmp, path)


def _builds():
    return config.CACHE_DIR / "builds"


def load(key):
    d = read_json(_builds() / f"{key}.json", None)
    if not d or time.time() - d.get("fetched_at", 0) > config.TTL:
        return None
    return d["payload"]


def save(key, payload):
    write_json(_builds() / f"{key}.json",
               {"fetched_at": time.time(), "payload": payload})


def clear_builds():
    for f in _builds().glob("*.json"):
        f.unlink()


def check_patch(patch):
    """Borra las builds si el patch cambió. No toca campeones ni items."""
    marker = config.CACHE_DIR / "patch.json"
    old = read_json(marker, None)
    if old != patch:
        if old:
            clear_builds()
        write_json(marker, patch)
