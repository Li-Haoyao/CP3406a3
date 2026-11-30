#!/usr/bin/env python3
"""Optional live connectivity check of the six public, read-only content endpoints."""
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timezone
import json
import urllib.request

slugs = ["hello-world", "leap", "difference-of-squares", "reverse-string", "simple-linked-list", "grade-school"]

def check(slug):
    url = f"https://raw.githubusercontent.com/exercism/cpp/main/exercises/practice/{slug}/.docs/instructions.md"
    try:
        with urllib.request.urlopen(url, timeout=30) as response:
            body = response.read(120_001)
            text = body.decode("utf-8").strip()
            ok = response.status == 200 and bool(text) and len(body) <= 120_000
            return {"slug": slug, "status": response.status, "bytes": len(body), "valid": ok, "url": url}
    except Exception as error:
        return {"slug": slug, "valid": False, "error": str(error), "url": url}

if __name__ == "__main__":
    with ThreadPoolExecutor(max_workers=6) as pool:
        results = list(pool.map(check, slugs))
    print(json.dumps({"checked_at_utc": datetime.now(timezone.utc).isoformat(), "results": results}, indent=2))
    raise SystemExit(0 if all(item["valid"] for item in results) else 1)
