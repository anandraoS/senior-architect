# Senior Architect Masterclass

A 24-week, hands-on curriculum that trains a technical lead to design, defend, implement and operate enterprise Java
systems. Each week is one independent, runnable project built around a fictional business, with a flawed baseline where it
teaches something, a corrected implementation, failure-first scenarios, architecture decision records and daily lessons.

The authoritative specification is [spec/Senior_Architect_Claude_Master_Prompt_v3.md](spec/Senior_Architect_Claude_Master_Prompt_v3.md)
(v1 and v2 are kept beside it as history). Everything here is an educational simulation of fictional businesses.

## Honest status

| Question | Answer |
|---|---|
| Was anything compiled, tested or run on the generation machine? | **No.** The generation machine is a restricted office laptop: text and source files only. |
| Which weeks exist? | Week 01 (BookNest) only. Status `generated`, `NOT EXECUTED`. See [GENERATION_MANIFEST.md](GENERATION_MANIFEST.md). |
| Are performance numbers measured? | **No.** Every number is `PREDICTED` or `ILLUSTRATIVE` until you record measurements on the Mac. |
| Who decides a week is verified? | You. Create `week-NN/.executed` only after the tests and scenarios you claim have passed on your Mac. |

## Layout (a strict rule)

`senior-architect/` holds **only folders**. Nothing is generated directly into it.

```text
senior-architect/
  00-foundation/            repository-wide files (this folder)
    README.md AGENTS.md ROADMAP.md PROGRESS.md GENERATION_MANIFEST.md
    LOCAL_ENVIRONMENT.md CLOUD_EQUIVALENCE.md ARCHITECTURE_CATALOG.md
    SCENARIO_COVERAGE.md TECHNOLOGY_DECISION_MATRIX.md CAPACITY_MODEL.md
    spec/                   the three specification files, verbatim
    shared/                 generator tools and manifest header/footer
  week-01/                  Week 01 - BookNest, EVERYTHING for the week is inside
    README.md pom.xml env.example src/ scripts/ scenarios/ docs/ (01-22 + adr/)
    SCENARIO_COVERAGE.md MANIFEST.md GENERATION_BRIEF.md
  week-02/ ... week-24/     same structure, generated one at a time (pending)
```

## Where to start

1. Read [LOCAL_ENVIRONMENT.md](LOCAL_ENVIRONMENT.md) on your Mac and verify your tools (reuse what is installed).
2. Open [../week-01/README.md](../week-01/README.md) and follow its quick start.
3. Follow [../week-01/docs/17-VERIFICATION.md](../week-01/docs/17-VERIFICATION.md) to check the generated code for the first time.
4. Work through `week-01/docs/16-DAILY-LESSONS.md`, tracking yourself in [PROGRESS.md](PROGRESS.md).

## Map of this folder

| File | Purpose |
|---|---|
| [ROADMAP.md](ROADMAP.md) | all 24 weeks, concepts, labs, ports, status |
| [LOCAL_ENVIRONMENT.md](LOCAL_ENVIRONMENT.md) | personal-machine tools, ports, resource budget, verification order |
| [CLOUD_EQUIVALENCE.md](CLOUD_EQUIVALENCE.md) | local substitute versus cloud service, and what a laptop cannot validate |
| [ARCHITECTURE_CATALOG.md](ARCHITECTURE_CATALOG.md) | index of styles, patterns and technologies and where each is demonstrated |
| [TECHNOLOGY_DECISION_MATRIX.md](TECHNOLOGY_DECISION_MATRIX.md) | decision criteria for the major technology choices |
| [CAPACITY_MODEL.md](CAPACITY_MODEL.md) | reusable capacity calculations (Little's Law, connection budgets, queues) |
| [SCENARIO_COVERAGE.md](SCENARIO_COVERAGE.md) | requirement-to-evidence mapping across weeks |
| [GENERATION_MANIFEST.md](GENERATION_MANIFEST.md) | what exists on disk, generated from the files |
| [PROGRESS.md](PROGRESS.md) | your own learning tracker (generated code never marks learning complete) |
| [AGENTS.md](AGENTS.md) | rules for anyone (or any agent) that extends this repository |
