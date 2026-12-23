"""Ensambla la build. Nunca inventa items y siempre dice de dónde salieron."""
import datetime as dt
import logging

from . import config, registry, store
from .connectors import seemeta, tencent, wrchina

log = logging.getLogger("riftwise")


class BuildUnavailable(Exception):
    pass


def _pack(hero_id, lane):
    pack = store.read_json(config.PACK_FILE, {})
    return pack.get("items", {}).get(hero_id, {}).get(lane, [])


def assemble(hero_id, lane):
    champ = registry.champions().get(hero_id)
    if not champ:
        raise BuildUnavailable(f"hero_id desconocido: {hero_id}")

    cached = store.load(f"{hero_id}_{lane}")
    if cached:
        return cached

    try:
        st = tencent.stats().get(hero_id, {}).get(lane)
    except Exception as e:
        raise BuildUnavailable(f"stats no disponibles: {e}") from e
    if not st:
        raise BuildUnavailable(f"sin stats {champ['name']}/{lane}")

    warnings, chosen = [], []      # chosen = [(slug, fuente)]
    patch = None

    def add(slug, source):
        names = registry.items()
        used = [s for s, _ in chosen]
        if slug not in names or slug in used or len(chosen) >= config.SLOTS:
            return
        if registry.is_boot(slug, names) and any(
                registry.is_boot(s, names) for s in used):
            return
        chosen.append((slug, source))

    try:
        w = wrchina.fetch(champ["slug"])
        registry.learn_items(w["names"])
        patch = w["patch"]
        for slug in w["core"]:
            add(slug, "wrchina")
        for slug, pct in w["freq"]:
            if pct >= config.MIN_FREQ:
                add(slug, "wrchina")
    except Exception as e:
        log.warning("wrchina %s: %s", champ["slug"], e)

    if not chosen:
        try:
            sm = seemeta.fetch(champ["slug"])
            patch = patch or sm["patch"]
            names = registry.items()
            for name in sm["core"]:
                add(registry.slug_for(name, names), "seemeta")
        except Exception as e:
            log.warning("seemeta %s: %s", champ["slug"], e)

    for slug in _pack(hero_id, lane):
        add(slug, "patch_pack")

    if not chosen:
        raise BuildUnavailable(f"sin items para {champ['name']}/{lane}")

    names = registry.items()
    sources = sorted({src for _, src in chosen})
    age = (dt.date.today() - dt.date.fromisoformat(st["date"])).days
    if age > config.MAX_STATS_AGE:
        warnings.append(f"stats con {age} días")
    if not patch:
        warnings.append("patch desconocido")
    if len(chosen) < config.SLOTS:
        warnings.append(f"solo {len(chosen)}/{config.SLOTS} items")
    if not any(registry.is_boot(s, names) for s, _ in chosen):
        warnings.append("sin botas")
    if sources != ["wrchina"]:
        warnings.append("usa fuente de respaldo")

    payload = {
        "champion": {"hero_id": hero_id, **champ},
        "lane": lane,
        "items": [{"slug": s, "name": names[s], "source": src,
                   "boot": registry.is_boot(s, names)} for s, src in chosen],
        "stats": st,
        "patch": patch,
        "partial": bool(warnings),
        "warnings": warnings,
        "stamp": (f"patch {patch or '?'} · stats {st['date']} (Tencent) · "
                  f"items: {', '.join(sources)}"),
    }
    if patch:
        store.check_patch(patch)
    if not warnings:               # las parciales se reintentan
        store.save(f"{hero_id}_{lane}", payload)
    return payload
