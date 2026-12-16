"""Capture full-length rehearsals without opening 72 HTTP servers."""
import concurrent.futures
import os
from pathlib import Path
import subprocess
import sys

from replay import build

os.chdir(Path(__file__).resolve().parent)
os.umask(0o077)
Path(".run").mkdir(exist_ok=True)


def run(key):
    path = Path(".run") / (key + ".log")
    with path.open("w") as log:
        result = subprocess.run(["bash", "run.sh", key, "--batch"],
                                stdout=log, stderr=subprocess.STDOUT)
    print(key, "complete" if not result.returncode else f"failed, see {path}", flush=True)
    return result.returncode


if __name__ == "__main__":
    keys = sys.argv[1:] or [p.parent.name[:2] for p in sorted(Path(".").glob("[0-9][0-9]-*/Scenario.java"))]
    if len(set(keys)) != len(keys) or not all(len(k) == 2 and k.isascii() and k.isdigit() for k in keys):
        sys.exit("Provide unique two-digit IDs")
    with concurrent.futures.ThreadPoolExecutor(max_workers=12) as pool:
        results = list(pool.map(run, keys))
    if any(results):
        sys.exit("Some cases failed. Review the logs above before rebuilding the replay.")
    if not sys.argv[1:]:
        build()
