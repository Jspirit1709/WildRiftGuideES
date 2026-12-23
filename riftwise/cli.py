import argparse
import json

from . import build, config, registry, store
from .connectors import tencent, wrchina


def refresh():
    champs = registry.refresh_champions()
    stats = tencent.stats()
    store.clear_builds()
    ok = partial = fail = 0
    for hero_id in champs:
        for lane in stats.get(hero_id, {}):
            try:
                b = build.assemble(hero_id, lane)
                ok += 1
                partial += b["partial"]
            except build.BuildUnavailable as e:
                fail += 1
                print(e)
    print(f"ok={ok} parciales={partial} fallos={fail} campeones={len(champs)}")


def check():
    """Diagnóstico: compara esto con lo que muestran las páginas."""
    champs = registry.refresh_champions()
    print("campeones:", len(champs))
    stats = tencent.stats()
    for lane in config.LANES.values():
        ex = [champs[h]["name"] for h, l in stats.items()
              if lane in l and h in champs][:5]
        print(f"{lane}: {ex}")
    first = next(iter(champs.values()))
    w = wrchina.fetch(first["slug"])
    print(first["name"], {k: w[k] for k in ("patch", "core", "freq")})


def main():
    ap = argparse.ArgumentParser(prog="riftwise")
    ap.add_argument("cmd", choices=["check", "refresh", "build", "pending"])
    ap.add_argument("hero_id", nargs="?")
    ap.add_argument("--lane", default="mid", choices=sorted(config.LANE_NAMES))
    a = ap.parse_args()
    if a.cmd == "check":
        check()
    elif a.cmd == "refresh":
        refresh()
    elif a.cmd == "pending":
        print(json.dumps(registry.pending(), indent=2))
    else:
        if not a.hero_id:
            ap.error("build necesita hero_id")
        try:
            print(json.dumps(build.assemble(a.hero_id, a.lane),
                             ensure_ascii=False, indent=2))
        except build.BuildUnavailable as e:
            raise SystemExit(str(e))


if __name__ == "__main__":
    main()
