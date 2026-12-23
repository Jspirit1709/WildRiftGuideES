import datetime as dt, os, tempfile
os.environ["RIFTWISE_CACHE"] = tempfile.mkdtemp()
from riftwise import build, config, registry
from riftwise.connectors import tencent, wrchina, seemeta
config.MIN_CHAMPIONS = 1
idx = '<a href="/c/ahri/"><img src="x/H_S_10038.png" alt="Ahri"></a>'
assert registry.parse_champions(idx)["10038"]["slug"] == "ahri"
img = lambda s, n: f'<img src="/EquipIcons/{s}.png" alt="{n}">'
page = ("<p>Patch 7.3j</p><h2>Core items</h2>" + img("lol_ldhs", "") + img("lol_cy", "") + img("lol_wyzh", "")
        + "<h2>Most-used items</h2>" + img("lol_lns", "") + "<span>60%</span>" + img("lol_mllmd", "") + "<span>20%</span>"
        + img("lol_InfinityOrb", "") + "<span>15%</span>" + "<h2>Runes</h2>")
w = wrchina.parse(page)
assert w["patch"] == "7.3j" and len(w["core"]) == 3 and w["freq"][0] == ("lol_lns", 60.0)
registry.champions = lambda: {"10038": {"slug": "ahri", "name": "Ahri"}}
today = dt.date.today().isoformat()
tencent.stats = lambda: {"10038": {"mid": {"date": today}}}
wrchina.fetch = lambda s: w
b = build.assemble("10038", "mid")
assert len(b["items"]) == 6 and not b["partial"], b
def down(s): raise RuntimeError("down")
wrchina.fetch = down
seemeta.fetch = lambda s: {"patch": "7.3j", "core": ["Luden's Echo"]}
tencent.stats = lambda: {"10038": {"ad": {"date": today}}}
b = build.assemble("10038", "ad")
assert b["partial"] and "seemeta" in b["stamp"] and len(b["items"]) == 1
registry.learn_items([("lol_nuevo", "")]); assert registry.pending() == ["lol_nuevo"]
print("OK")
