"""Blind incident practice. Store only the latest self-score and attempt count."""
import json
import random
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent
SAVE = ROOT / ".run" / "progress.json"
QUESTIONS = (
    "Which customer operation is affected? Name the owner and next update time.",
    "Give two possible causes and explain how to distinguish them.",
    "Which signal and healthy comparison would you inspect first?",
    "Choose a reversible mitigation and a rollback trigger.",
    "How will you prove recovery and check for residual customer harm?",
)


def ask(prompt):
    while True:
        answer = input(prompt + " ").strip()
        if answer:
            return answer


def main():
    cases = {p.parent.name[:2]: p for p in ROOT.glob("[0-9][0-9]-*/README.md")}
    scores = json.loads(SAVE.read_text()) if SAVE.exists() else {}
    unseen = sorted(cases.keys() - scores.keys())
    retry = sorted(k for k in cases if k in scores and scores[k]["score"] < 5)
    print(f"Solved {len(cases)-len(unseen)-len(retry)}/{len(cases)}")
    choice = sys.argv[1] if len(sys.argv) > 1 else ""
    if choice == "status":
        print("Unseen", *unseen)
        print("Retry", *retry)
        return
    if not choice and not (unseen or retry):
        print("All cases solved. Supply an ID to revisit a case.")
        return
    key = choice.zfill(2) if choice else random.choice(unseen or retry)
    if key not in cases:
        raise SystemExit("Choose an incident ID from the index or use status.")
    guide = cases[key].read_text(encoding="utf-8")
    ticket = next(line for line in guide.splitlines() if line.startswith("**Customer report**"))
    print(key, ticket.split("—", 1)[-1].strip())
    for number, question in enumerate(QUESTIONS, 1):
        ask(f"{number}. {question}")
    print(guide.splitlines()[0])
    print(guide.split("## Investigate", 1)[1].split("</details>")[0])
    print("Give one point per specific, defensible answer. Revisit any missed decision.")
    for question in QUESTIONS:
        print("-", question)
    score = ask("Points earned (0–5)?")
    while score not in list("012345"):
        score = ask("Enter a single digit from 0 to 5.")
    scores[key] = {"attempts": scores.get(key, {}).get("attempts", 0) + 1,
                   "score": int(score)}
    SAVE.parent.mkdir(exist_ok=True)
    temp = SAVE.with_suffix(".tmp")
    temp.write_text(json.dumps(scores, indent=2, sort_keys=True) + "\n")
    temp.replace(SAVE)
    print("Solved" if score == "5" else "Queued for retry")
    print("Inspect the evidence with bash production-scenarios/run.sh", key)


if __name__ == "__main__":
    main()
