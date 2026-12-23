import time

import httpx

from . import config

_last = 0.0
HEADERS = {"User-Agent": "RiftWise/1.0"}
RETRY_CODES = {429, 500, 502, 503, 504}


def get(url):
    global _last
    error = None
    for attempt in range(config.RETRIES):
        wait = config.RATE - (time.monotonic() - _last)
        if wait > 0:
            time.sleep(wait)
        try:
            r = httpx.get(url, headers=HEADERS, timeout=config.TIMEOUT,
                          follow_redirects=True)
        except httpx.TransportError as e:
            error = e
        else:
            if r.status_code not in RETRY_CODES:
                r.raise_for_status()
                return r
            error = RuntimeError(f"HTTP {r.status_code}")
        finally:
            _last = time.monotonic()
        if attempt < config.RETRIES - 1:
            time.sleep(2 ** attempt)
    raise RuntimeError(f"fallo tras {config.RETRIES} intentos: {url}: {error}")
