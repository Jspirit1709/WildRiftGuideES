from fastapi import FastAPI, HTTPException

from . import build, config, registry

app = FastAPI(title="RiftWise builds")


@app.get("/builds/{hero_id}")
def get_build(hero_id: str, lane: str = "mid"):
    if lane not in config.LANE_NAMES:
        raise HTTPException(400, f"lane inválido: {sorted(config.LANE_NAMES)}")
    try:
        return build.assemble(hero_id, lane)
    except build.BuildUnavailable as e:
        raise HTTPException(404, str(e))
    except Exception as e:
        raise HTTPException(503, f"fuente caída: {e}")


@app.get("/items/pending")
def items_pending():
    return registry.pending()
