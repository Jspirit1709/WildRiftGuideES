"""Convierte HTML en una lista ordenada de tokens: ('text'|'img'|'link', ...)."""
import re
from html.parser import HTMLParser


class _Tokens(HTMLParser):
    def __init__(self):
        super().__init__(convert_charrefs=True)
        self.out = []
        self.skip = 0

    def handle_starttag(self, tag, attrs):
        a = {k: v or "" for k, v in attrs}
        if tag in ("script", "style"):
            self.skip += 1
        elif tag == "img":
            src = a.get("src", "")
            if not src or src.startswith("data:"):
                src = a.get("data-src", "")
            self.out.append(("img", src, a.get("alt", "").strip()))
        elif tag == "a":
            self.out.append(("link", a.get("href", ""), ""))

    def handle_endtag(self, tag):
        if tag in ("script", "style") and self.skip:
            self.skip -= 1
        elif tag == "a":
            self.out.append(("endlink", "", ""))

    def handle_data(self, data):
        text = data.strip()
        if text and not self.skip:
            self.out.append(("text", text, ""))


def tokens(html):
    p = _Tokens()
    p.feed(html)
    p.close()
    return p.out


def section(toks, start, stops):
    """Tokens entre el título `start` y el primer título de `stops`."""
    out, inside = [], False
    # Normalizar start y stops (convertir &amp; a &)
    start_clean = start.replace("&amp;", "&").lower()
    stops_clean = {s.replace("&amp;", "&").lower() for s in stops}
    # Agregar "runes" como stop adicional
    stops_clean.add("runes")
    for t in toks:
        if t[0] == "text":
            low = t[1].replace("&amp;", "&").lower()
            if inside:
                # Si estamos dentro, chequear si encontramos un stop exacto
                if low in stops_clean:
                    return out
            # Chequear si encontramos el start (búsqueda por substring)
            if start_clean in low:
                inside = True
                continue
        if inside:
            out.append(t)
    return out


def first(pattern, toks):
    text = " ".join(t[1] for t in toks if t[0] == "text")
    m = re.search(pattern, text, re.I)
    return m.group(1) if m else None
