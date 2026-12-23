"""Stats oficiales. Una sola descarga por hora para todos los campeones."""
import time

from .. import client, config

_memo = {"at": 0.0, "data": None}


def parse(data):
    out = {}
    block = data.get(config.RANK_DEFAULT) or {}
    for lane_key, heroes in block.items():
        lane = config.LANES.get(str(lane_key))
        if not lane:
            continue
        for h in heroes:
            d = str(h["dtstatdate"])
            out.setdefault(str(h["hero_id"]), {})[lane] = {
                "wr": float(h["win_rate_percent"]),
                "pick": float(h["appear_rate_percent"]),
                "ban": float(h["forbid_rate_percent"]),
                "tier": int(h["strength_level"]),
                "date": f"{d[:4]}-{d[4:6]}-{d[6:8]}",
            }
    return out


def stats():
    if _memo["data"] is None or time.time() - _memo["at"] > 3600:
        data = parse(client.get(config.URL_TENCENT).json()["data"])
        if not data:
            raise RuntimeError("Tencent respondió sin stats")
        _memo.update(at=time.time(), data=data)
    return _memo["data"]
