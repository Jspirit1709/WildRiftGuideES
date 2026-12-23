"""Fallback. Devuelve NOMBRES de items; build.py los traduce a slugs."""
from .. import client, config, htmlparse


def parse(html):
    toks = htmlparse.tokens(html)
    sec = htmlparse.section(toks, "core items", {"runes", "skill order", "spells"})
    names = [alt for kind, _, alt in sec if kind == "img" and alt]
    return {"patch": htmlparse.first(r"Patch\s+(\d+(?:\.\d+)+[a-z]?)", toks),
            "core": list(dict.fromkeys(names))[:6]}


def fetch(slug):
    return parse(client.get(f"{config.URL_SEEMETA}/{slug}").text)
