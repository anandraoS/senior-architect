"""Create a self-contained, offline dashboard using only local lab captures."""
import csv
import json
import os
from pathlib import Path


def capture(project):
    folder = Path(".run") / project.name
    with (folder / "samples.tsv").open(encoding="utf-8") as stream:
        reader = csv.reader(stream, delimiter="\t", quoting=csv.QUOTE_NONE)
        next(reader)
        rows = list(reader)
    if any(len(row) != 9 for row in rows) or not all(
        sum(row[1] == phase for row in rows) >= 5
        for phase in ("baseline", "incident", "recovery")
    ):
        raise ValueError(f"Incomplete capture for {project.name}")
    lines = (project / "README.md").read_text(encoding="utf-8").splitlines()

    def guide(label):
        return next(line.split("—", 1)[1].strip() for line in lines if label in line and "—" in line)

    return dict(name=project.name, title=lines[0].removeprefix("# "),
                report=guide("**Customer report"), action="Mitigation · " + guide("**Mitigation"),
                criteria="Verify · " + guide("**Recovery criteria"), rows=rows)


def build():
    os.chdir(Path(__file__).resolve().parent)
    os.umask(0o077)
    cases = [capture(p.parent) for p in sorted(Path(".").glob("[0-9][0-9]-*/Scenario.java"))]
    data = json.dumps(cases, separators=(",", ":")).replace("<", "\\u003c")
    template = Path("shared/dashboard.html").read_text(encoding="utf-8")
    template = template.replace("/* INLINE_FAULTS */", Path("shared/faults.js").read_text(encoding="utf-8"))
    page = template.replace("const archive = null;", "const archive = " + data + ";", 1)
    output = Path(".run/dashboard.html")
    tmp = output.with_suffix(".tmp")
    tmp.write_text(page, encoding="utf-8")
    tmp.replace(output)
    print(len(cases), "recordings,", sum(len(case["rows"]) for case in cases), "probes")
    print(output.resolve().as_uri())


if __name__ == "__main__":
    build()
