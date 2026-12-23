import re
from bs4 import BeautifulSoup

from .. import client, config, htmlparse

ICON = re.compile(r"EquipIcons/(lol_[A-Za-z0-9_]+)\.png")


def parse(html):
    soup = BeautifulSoup(html, 'html.parser')
    
    # Extraer patch del HTML
    patch = None
    patch_match = re.search(r"Patch\s+(\d+(?:\.\d+)+[a-z]?)", html)
    if patch_match:
        patch = patch_match.group(1)
    
    # Extraer items de la sección "Most-used items & runes"
    freq = []
    # Buscar la sección de items con porcentajes
    bvariant_divs = soup.find_all('div', class_='bvariant')
    for bv in bvariant_divs:
        bk = bv.find('div', class_='bk')
        if bk and 'Items' in bk.get_text():
            # Esta es la sección de items
            bicons = bv.find_all('div', class_='bicon')
            for bicon in bicons:
                img = bicon.find('img')
                if img and 'EquipIcons' in img.get('src', ''):
                    src = img.get('src', '')
                    m = ICON.search(src)
                    if m:
                        slug = m.group(1)
                        name = img.get('alt', '')
                        # Buscar porcentaje
                        pct_div = bicon.find('div', class_='t30-pct')
                        if pct_div:
                            pct_text = pct_div.get_text().strip()
                            pct_match = re.search(r'(\d+(?:\.\d+)?)%', pct_text)
                            if pct_match:
                                pct = float(pct_match.group(1))
                            else:
                                # Intentar parsear fracción X/Y
                                frac_match = re.search(r'(\d+)/(\d+)', pct_text)
                                if frac_match:
                                    num, den = int(frac_match.group(1)), int(frac_match.group(2))
                                    pct = (num / den) * 100 if den > 0 else 0.0
                                else:
                                    pct = 0.0
                        else:
                            pct = 0.0
                        freq.append((slug, name, pct))
    
    # Extraer core items de las combinaciones
    core = []
    for bv in bvariant_divs:
        bk = bv.find('div', class_='bk')
        if bk and 'Core items' in bk.get_text():
            combos = bv.find_all('div', class_='combo')
            if combos:
                # Tomar el primer combo (el más usado)
                first_combo = combos[0]
                bicons = first_combo.find_all('div', class_='bicon')
                for bicon in bicons:
                    img = bicon.find('img')
                    if img and 'EquipIcons' in img.get('src', ''):
                        src = img.get('src', '')
                        m = ICON.search(src)
                        if m:
                            core.append(m.group(1))
                break
    
    # Obtener nombres de todos los items encontrados
    names = [(s, n) for s, n, _ in freq]
    for slug in core:
        # Encontrar el nombre correspondiente
        for s, n, _ in freq:
            if s == slug:
                names.append((s, n))
                break
    
    return {
        "patch": patch,
        "core": list(dict.fromkeys(core))[:3],
        "freq": [(s, p) for s, _, p in sorted(freq, key=lambda x: -x[2])],
        "names": names,
    }


def fetch(slug):
    return parse(client.get(f"{config.BASE_WR}/c/{slug}/").text)
