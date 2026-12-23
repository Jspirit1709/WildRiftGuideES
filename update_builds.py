"""
Script para actualizar patch_pack.json con builds de 6 items desde wrchina
"""
import json
import sys
import io
import re
from pathlib import Path

# Configurar stdout para UTF-8
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8', errors='replace')

# Agregar el directorio riftwise al path
sys.path.insert(0, str(Path(__file__).parent))

from riftwise import build, config, registry
from riftwise.connectors import tencent, wrchina

# Mapeo de slug wrchina -> ID del proyecto
# Se genera automáticamente basado en nombres
SLUG_TO_PROJECT_ID = {
    "lol_zjtkz": "amaranths_twinguard",
}


def load_project_items():
    """Carga los items del proyecto para mapeo por nombre"""
    pack_path = Path("app/src/main/assets/data/patch_pack.json")
    data = json.loads(pack_path.read_text(encoding="utf-8"))
    return {item["id"]: item["nameEn"].lower() for item in data.get("items", [])}


def auto_map_slug(slug, name, project_items):
    """Intenta mapear un slug basado en el nombre del item"""
    if slug in SLUG_TO_PROJECT_ID:
        return SLUG_TO_PROJECT_ID[slug]
    
    name_lower = name.lower()
    for pid, pname in project_items.items():
        if name_lower in pname or pname in name_lower:
            return pid
    return None


def update_patch_pack():
    """Actualiza patch_pack.json con builds de 6 items"""
    pack_path = Path("app/src/main/assets/data/patch_pack.json")
    data = json.loads(pack_path.read_text(encoding="utf-8"))
    
    project_items = load_project_items()
    print(f"  Loaded {len(project_items)} project items")
    
    champs = registry.champions()
    print(f"  Loaded {len(champs)} champions from wrchina")
    
    # Crear mapeo: hero_id wrchina (string numérico) -> hero_id proyecto (string slug)
    # El project usa hero_id numérico en "portraitUrl" pero id es slug
    wrchina_to_project = {}
    for champ_data in data["champions"]:
        project_id = champ_data["id"]
        # Extraer hero_id numérico del portraitUrl
        portrait = champ_data.get("portraitUrl", "")
        import re
        m = re.search(r"H_S_(\d+)\.png", portrait)
        if m:
            hero_id_num = m.group(1)
            wrchina_to_project[hero_id_num] = project_id
    
    print(f"  Mapped {len(wrchina_to_project)} champions (by hero_id)")
    
    stats = tencent.stats()
    print(f"  Loaded stats for {len(stats)} heroes")
    
    updated_count = 0
    # Procesar todos los campeones
    for i, champ_data in enumerate(data["champions"]):
        project_id = champ_data["id"]
        # Obtener hero_id numérico de wrchina
        portrait = champ_data.get("portraitUrl", "")
        m = re.search(r"H_S_(\d+)\.png", portrait)
        if not m:
            print(f"  [SKIP] No hero_id in portrait for {project_id}")
            continue
        
        wrchina_hero_id = m.group(1)
        print(f"  Processing {project_id} (wrchina hero_id={wrchina_hero_id})")
        
        # Obtener builds de wrchina para cada línea
        for lane in config.LANES.values():
            try:
                b = build.assemble(wrchina_hero_id, lane)
                print(f"    {lane}: {len(b['items'])} items")
                
                # Mapear slugs de wrchina a IDs del proyecto
                mapped_ids = []
                for item in b["items"]:
                    project_item_id = auto_map_slug(item["slug"], item["name"], project_items)
                    if project_item_id and not item["boot"]:  # No incluir botas en core
                        mapped_ids.append(project_item_id)
                    elif not project_item_id:
                        print(f"      [DEBUG] No mapeado: {item['slug']} -> {item['name']}")
                
                # Actualizar laneOverrides si existe, o crear uno nuevo
                lane_override = next((lo for lo in champ_data.get("laneOverrides", []) 
                                     if lo["lane"].upper() == lane.upper()), None)
                
                if lane_override:
                    lane_override["coreItemIds"] = mapped_ids[:5]  # Max 5 items + botas
                else:
                    # Para la línea principal (default)
                    if len(mapped_ids) >= 4:
                        champ_data["coreItemIds"] = mapped_ids[:5]
                        print(f"      [UPDATE] {project_id} ({lane}): {mapped_ids[:5]}")
                        updated_count += 1
                        break  # Solo actualizar la línea principal por ahora
                    
            except build.BuildUnavailable as e:
                print(f"      Skip {project_id}/{lane}: {e}".encode('utf-8', errors='ignore').decode('utf-8'))
    
    # Guardar el archivo actualizado
    pack_path.write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"[OK] Actualizado {updated_count} campeones")
    print(f"[OK] Guardado en {pack_path}")


if __name__ == "__main__":
    print("Updating patch_pack.json with 6-slot builds from wrchina...")
    update_patch_pack()
