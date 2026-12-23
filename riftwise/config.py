import os
from pathlib import Path

BASE_WR     = "https://wrchina.gg"
URL_TENCENT = "https://mlol.qt.qq.com/go/lgame_battle_info/hero_rank_list_v2"
URL_SEEMETA = "https://seemeta.com/en/wild-rift/champions"

CACHE_DIR = Path(os.getenv("RIFTWISE_CACHE", ".cache/riftwise"))
PACK_FILE = Path(os.getenv("RIFTWISE_PACK", "patch_pack.json"))
TTL           = 24 * 3600
MAX_STATS_AGE = 2      # días
RATE          = 1.0    # segundos entre requests
TIMEOUT       = 20
RETRIES       = 3
MIN_CHAMPIONS = 100

# SIN VERIFICAR: compruébalo con: python -m riftwise.cli check
RANKS = {"0": "all", "1": "diamond_plus", "2": "master_plus",
         "3": "challenger_plus", "4": "sovereign"}
RANK_DEFAULT = "1"
LANES = {"1": "mid", "2": "baron", "3": "ad", "4": "support", "5": "jungle"}
LANE_NAMES = set(LANES.values())

SLOTS    = 6
MIN_FREQ = 8           # % mínimo para rellenar slots

# Semilla; lo demás se aprende y se guarda en items.json
ITEM_MAP = {
    "lol_ldhs": "Luden's Echo", "lol_wyzh": "Lich Bane",
    "lol_mszdswzm": "Rabadon's Deathcap", "lol_cy": "Malignance",
    "lol_InfinityOrb": "Infinity Orb", "lol_mllmd": "Morellonomicon",
    "lol_lns": "Ionian Boots of Lucidity",
}
BOOT_WORDS = ("Boots", "Greaves", "Shoes", "Treads")
