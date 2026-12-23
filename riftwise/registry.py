"""Campeones (hero_id -> slug, nombre) e items (slug -> nombre)."""
import re

from . import client, config, htmlparse, store

HERO = re.compile(r"H_S_(\d+)\.png")
CHAMP = re.compile(r"/c/([a-z0-9-]+)/?$")


def _champ_file():
    return config.CACHE_DIR / "champions.json"


def parse_champions(html):
    out, slug = {}, None
    for kind, val, alt in htmlparse.tokens(html):
        if kind == "link":
            m = CHAMP.search(val)
            slug = m.group(1) if m else None
        elif kind == "endlink":
            slug = None
        elif kind == "img" and slug:
            m = HERO.search(val)
            if m:
                name = alt or slug.replace("-", " ").title()
                out[m.group(1)] = {"slug": slug, "name": name}
    return out


def refresh_champions():
    out = parse_champions(client.get(f"{config.BASE_WR}/c/").text)
    if len(out) < config.MIN_CHAMPIONS:
        raise RuntimeError(f"registro incompleto: {len(out)} campeones "
                           "(revisa el HTML de wrchina)")
    store.write_json(_champ_file(), out)
    return out


def champions():
    return store.read_json(_champ_file(), None) or refresh_champions()


def items():
    return {**config.ITEM_MAP,
            **store.read_json(config.CACHE_DIR / "items.json", {})}


def pending():
    return store.read_json(config.CACHE_DIR / "items_pending.json", [])


def learn_items(found):
    """found = [(slug, nombre_o_vacío)]. Sin nombre -> pendiente."""
    known = items()
    learned = store.read_json(config.CACHE_DIR / "items.json", {})
    waiting = set(pending())
    for slug, name in found:
        if name and slug not in known:
            learned[slug] = known[slug] = name
        if slug in known:
            waiting.discard(slug)
        else:
            waiting.add(slug)
    store.write_json(config.CACHE_DIR / "items.json", learned)
    store.write_json(config.CACHE_DIR / "items_pending.json", sorted(waiting))


def is_boot(slug, names):
    return any(w in names.get(slug, "") for w in config.BOOT_WORDS)


def slug_for(name, names):
    norm = lambda s: re.sub(r"[^a-z0-9]", "", s.lower())
    return next((k for k, v in names.items() if norm(v) == norm(name)), None)
