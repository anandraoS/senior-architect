"""Compare Grafana's Prometheus data with every completed local recording."""
from pathlib import Path
from datetime import datetime
import json
import sys
import time
from urllib.parse import urlencode
from urllib.request import urlopen

ROOT = Path(__file__).resolve().parent
GRAFANA = "http://127.0.0.1:3000/api/"


def get(path):
    with urlopen(GRAFANA + path, timeout=20) as response:
        return json.load(response)


def query(expr, **options):
    endpoint = "query_range" if options else "query"
    params = urlencode(dict(query=expr, **options))
    return get("datasources/proxy/uid/kafka-prom/api/v1/" + endpoint + "?" + params)["data"]["result"]


def main():
    dashboard = get("dashboards/uid/production-incidents")["dashboard"]
    menu = next(v for v in dashboard["templating"]["list"] if v["name"] == "scenario")
    keys = {option["value"] for option in menu["options"]}
    if keys != {f"{n:02d}" for n in range(1, 73)}:
        sys.exit("Incomplete scenario selector")
    captures = {}
    for project in ROOT.glob("[0-9][0-9]-*/Scenario.java"):
        key = project.parent.name[:2]
        rows = (ROOT / ".run" / project.parent.name / "samples.tsv").read_text().splitlines()[1:]
        captures[key] = [line.split("\t") for line in rows]
    if set(captures) != keys and not (len(captures) == 1 and set(captures) <= keys):
        sys.exit("Expected the full index or one dedicated scenario branch")
    keys = set(captures)
    data = {}
    for series in query('{job="production-incidents",__name__=~"lab_(capture_start_seconds|recovered|signal|probes|affected_probes|problem_observed)"}'):
        labels = series["metric"]
        key = labels["scenario"], labels["__name__"], labels.get("phase")
        if key in data:
            sys.exit(f"Duplicate series for {key}")
        data[key] = float(series["value"][1])
    failed = []
    for key, rows in sorted(captures.items()):
        start = datetime.fromisoformat(rows[0][0].replace("Z", "+00:00")).timestamp()
        valid = abs(data.get((key,"lab_capture_start_seconds",None),0)-start) < .002
        for metric in ("lab_problem_observed","lab_recovered"):
            valid &= data.get((key,metric,None)) == 1
        for phase in ("baseline","incident","recovery"):
            count = sum(r[1] == phase for r in rows)
            valid &= count >= 5 and data.get((key,"lab_probes",phase)) == count
            valid &= (key,"lab_signal",phase) in data
        valid &= data.get((key,"lab_affected_probes","baseline")) == 0
        valid &= data.get((key,"lab_affected_probes","incident"),0) > 0
        if not valid:
            failed.append(key)
    if failed:
        sys.exit("Missing, stale or unresolved captures: " + ", ".join(failed))
    print(f"Grafana verified {len(keys)} recording(s), {3*len(keys)} phase counts and {3*len(keys)} signal measurements.")
    if "--history" in sys.argv:
        now = int(time.time())
        first = int(min(data[k,"lab_capture_start_seconds",None] for k in keys))
        last = int(max(data[k,"lab_capture_start_seconds",None] for k in keys))
        if last-first > 10000:
            sys.exit("Run a fresh batch before checking widely separated captures")
        opts = dict(start=first,end=min(now,last+90),step="1s")
        def traces(metric):
            expr = 'max by (scenario) (lab_'+metric+'{job="production-incidents"} and (time() - lab_last_probe_seconds{job="production-incidents"} < 4))'
            return {s["metric"]["scenario"]:s["values"] for s in query(expr,**opts)}
        phases = traces("phase")
        faults = traces("recent_fault_percent")
        for key in sorted(keys):
            since = data[key,"lab_capture_start_seconds",None]
            end = datetime.fromisoformat(captures[key][-1][0].replace("Z", "+00:00")).timestamp()
            times = [t for t,v in phases.get(key,[]) if since<=t<=end+4]
            if end-since > 65 or not times or max(b-a for a,b in zip([since]+times, times+[end])) > 5:
                failed.append(key)
                continue
            sequence = [int(float(v)) for t,v in phases.get(key,[]) if t>=since]
            values = [float(v) for t,v in faults.get(key,[]) if t>=since]
            if sorted(set(sequence)) != [1,2,3] or sequence != sorted(sequence) or not values or max(values)<=0 or values[-1]!=0:
                failed.append(key)
        if failed:
            sys.exit("Incomplete live timelines during recorded runs: " + ", ".join(failed))
        print(f"Verified {len(keys)} timeline(s) through baseline, incident, recovery and a return to zero recent faults.")


if __name__ == "__main__":
    main()
