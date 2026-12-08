# Week 01 documentation brief (template for later weeks)

Instructions for whoever writes the Markdown documentation of a week. Week 01 (BookNest) is the worked example; later weeks
copy this structure and replace the project facts. The authority is
[../00-foundation/spec/Senior_Architect_Claude_Master_Prompt_v3.md](../00-foundation/spec/Senior_Architect_Claude_Master_Prompt_v3.md)
(sections 5, 7, 7A.A-E). Documentation is Markdown only; diagrams are Mermaid with quoted labels.

## 0. Rules for every document

1. **Read the code first.** Read every source file, script, scenario and test of the week before writing; describe what the
   files really do. Where the code and the spec disagree, document the code and report the difference. Never edit source,
   scripts, scenarios, tests or the `06a`-`06c` listings (a tool regenerates the listings). Report defects you find instead of
   fixing them.
2. **Honesty.** Status of every document is `GENERATED / NOT EXECUTED`. Nothing was compiled or run. Label numbers
   `PREDICTED` (derived from stated assumptions), `ILLUSTRATIVE` (worked example), `ESTIMATE` or `UNVERIFIED`. Never present a
   measurement. Measurement tables are blank. Commands that depend on macOS, JDK output formats or Boot 4 behaviour are marked
   "verify on the Mac".
3. **Security.** No secrets, no real tokens; the admin token is generated per run into `.run/admin-token` and is never put on a
   command line. Say plainly that JFR recordings and heap dumps may contain the environment.
4. **Layout.** The repository root `senior-architect/` holds only folders. All Week 01 files live in `week-01/`; foundation
   files live in `00-foundation/`. Links from `week-01/docs/*.md` to foundation files use `../../00-foundation/X.md`; from
   `week-01/README.md` use `../00-foundation/X.md`; from `week-01/docs/adr/*.md` use `../../../00-foundation/X.md`. Commands state
   their working directory (`week-01` unless noted) and are copyable fenced blocks. The parent folder name contains a space, so
   quote paths.
5. **Fictional data only**; no real company claims; every monetary amount is simulated.
6. **Depth.** Dense, correct and specific; no filler, no "TODO", no ellipses in code or tables meant to be complete.
7. Reuse the facts below instead of inventing; when a fact is not here, read the code.

## 1. Project facts (Week 01, BookNest)

- Fictional online bookstore performance lab. Customers search books and view recommendations; an administrator imports the
  catalogue by CSV. Fixture: 10,000 synthetic books, 100 customers, deterministic (`SyntheticData`, no randomness).
- Java 21, Spring Boot 4.0.0 (pinned, UNVERIFIED), Spring MVC on platform threads by default, `--vthreads` switch, Maven, no
  wrapper generated, no database, no containers. Port 20101 (rule `20000 + week*100 + 1`), bound to 127.0.0.1.
- Endpoints: `GET /books`, `GET /books/{id}`, `GET /recommendations`, `GET /cache/stats`, `POST /admin/import`,
  `POST /admin/cache/clear`, lab-only `GET /lab/allocate|cpu|contend`, actuator `health` and `metrics` only.
- Design: immutable `CatalogSnapshot` swapped through one volatile reference in `CatalogStore` (copy-on-write, writers
  `synchronized`); one `Tokens` tokenizer shared by `LinearBookSearch` (intentional CPU-hotspot baseline) and
  `IndexedBookSearch` (sorted-posting-list inverted index) with shared `SearchOrdering` (rating descending, id ascending);
  recommendation score `ratingTenths*10 + (genre==favourite ? 150 : 0) + max(0, year-2000)` (integers only); cache key
  `version|customerId|limit|session` where `session` is the deliberate leak trigger; `BoundedRecommendationCache` (LRU) is the
  fix and `LeakyRecommendationCache` (unbounded) the flawed baseline, selectable only with `booknest.lab.enabled=true`.
- Security defaults: admin disabled (503) while `booknest.admin.token` is empty; constant-time token compare (401); body cap
  5 MiB (413); media type must be exactly `text/csv` (415); at most 50,000 rows and 200,000 books; `/lab/*` and the `engine=`
  search override exist only in lab mode (404 / 400); actuator exposes only health and metrics.
- Tools in `lab/`: `LoadGenerator` (closed and open models, latency from the intended send time, loopback-only guard,
  `--requests N`), `GcWorkload`, `OomDrill`, `LookupBenchmark`, `SeedCsv`.
- Scenarios: S01-01 leaky vs bounded cache; S01-02 allocation pressure; S01-03 G1 vs generational ZGC; S01-04 CPU hotspot
  (linear vs indexed, JFR); S01-05 thread dump (BLOCKED threads); S01-06 JFR allocation analysis; S01-07 search equivalence over
  HTTP; S01-08 controlled OOM in a 64 MiB JVM plus a guard variant; S01-09 ArrayList vs HashMap lookup; S01-10 CSV import.
- ADRs (numbered per week): 001 Java 21 LTS; 002 Spring Boot 4 with Spring MVC; 003 in-memory catalogue, no database;
  004 immutable snapshot copy-on-write; 005 inverted index vs linear scan; 006 bounded LRU cache with a leaky baseline;
  007 G1 default with ZGC comparison; 008 JFR as the profiler; 009 hand-written timing harness vs JMH; 010 custom load generator
  vs k6/JMeter; 011 loopback binding, token admin, lab endpoints; 012 shell scripts and Maven wrapper bootstrap; 013 no
  containers in Week 01.

## 2. Check IDs used across the documents (defined in `17-VERIFICATION.md` section 4; do not renumber)

C-01 Boot 4.0.0 and the starter artifacts resolve; C-02 JSON output shape; C-03 test discovery count and `local.server.port`;
C-04 ZGC flags; C-05 JFR `print` layout parsed by `jfr-hotspots.sh`; C-06 actuator metric JSON; C-07 Maven wrapper generation;
C-08 `env.example` naming; C-09 bash 3.2 compatibility; C-10 Micrometer metric names; C-11 `jcmd` attach on macOS; C-12 S01-08
retained MiB versus G1 humongous allocation; C-13 token exposure through `ps eww` and JFR environment events; C-14 macOS
file-descriptor limit for open-model load; C-15 Boot 4 package locations at compile time; C-16 the `--vthreads` property;
C-17 a heap dump is written for a caught OOM; C-18 `jcmd` and `jfr` on `PATH` from the same JDK; C-19 relaxed binding of
`BOOKNEST_ADMIN_TOKEN`; C-20 whether SIGTERM lets the JFR file be written before SIGKILL.
`17-VERIFICATION.md` section 8 is the numbered known-defects and limitations list with a Status column (OPEN / FIXED); other
documents cite it as "17 section 8".

## 3. The 22 documents (spec sections 5 and 7A.B) and what each must contain

- `README.md`: business story, architecture summary, prerequisites, quick start, test, scenario and stop commands with expected
  outputs (predicted), links to every doc.
- `01-REQUIREMENTS`: actors, use cases, acceptance criteria (with an acceptance matrix requirement -> file -> scenario -> test ->
  evidence), functional and non-functional requirements, invariants, assumptions, scope and exclusions.
- `02-SETUP`: separate office-generation and personal-execution parts; exact software, purpose, versions, Apple Silicon commands,
  verification, disk and RAM, ports, troubleshooting; reuse installed tools.
- `03-ARCHITECTURE`: C4 context/container/component, deployment, success and failure sequence diagrams, data flow, in-memory
  model (no schema, say why), boundaries, sync/async, scaling evolution, alternatives and trade-offs.
- `04-CONCEPTS`: deep explanation of JVM, class loading, JIT, heap/stack, GC (G1, ZGC), Java 21 collections, immutability,
  profiling, complexity; internals, misconceptions, when to use or not; mark what the project does not demonstrate.
- `05-NOTES`: study notes, formulas, mental models, production checklist, anti-patterns, glossary (no duplication of 03).
- `06-CODE-WALKTHROUGH`: tree, file-by-file, class-by-class, method-by-method explanations, runtime call flow, concurrency,
  exception handling, design decisions; the full sources are in generated volumes `06a`, `06b`, `06c` (link them; do not paste
  every file again).
- `07-CONFIGURATION`: every property and environment variable, defaults, overrides, restart needs, tuning, ports, secrets.
- `08-RUNBOOK`: bootstrap, start order, readiness, sample requests, logs, health, stop and reset (reset is explicit and opt-in),
  troubleshooting decision tree, cleanup.
- `09-SCENARIOS`: indexed scenarios S01-01..S01-10 with business context, initial state, exact commands, fault injection,
  expected evidence, invariants, recovery, cleanup, pass/fail criteria, production implications.
- `10-TESTING`: every test class and test, determinism, negative tests, limitations, pending tests P-01 ...
- `11-PERFORMANCE`: workload assumptions, Little's Law, open vs closed, coordinated omission, load commands, blank result
  templates, tuning experiments (section 12), interpretation.
- `12-SECURITY`: threat model, trust boundaries, abuse cases, lab-only shortcuts, residual risks.
- `13-QUESTIONS`: at least 25 substantive interview questions with answers, follow-ups, trade-offs, plus five senior-architect
  defence questions.
- `14-CLOUD-MAPPING`: production service, local substitute, semantics, differences, migration, operations.
- `15-LEADERSHIP`: stakeholder discussion, requirement clarification, ADR defence, delegation to a team, risk register,
  estimation, code review, incident communication.
- `16-DAILY-LESSONS`: `## Day 1` .. `## Day 6` (each 20 min concepts + 20 design + 30 code + 10 failure simulation + 10
  communication), `## Revision day (optional)`, `## Mastery rubric`; core 90-minute work separated from optional extended work.
- `17-VERIFICATION`: see section 2 above; GENERATED / NOT EXECUTED; commands for the Mac; results template.
- `18-TECHNOLOGY-COMPARISONS`: ArrayList vs HashMap, G1 vs ZGC, linear vs indexed, bounded vs leaky cache, JFR vs alternatives,
  platform vs virtual threads; exact commands, expected observations (predicted), blank result tables, counterexamples.
- `19-CAPACITY-PLANNING`: traffic model, SLOs, concurrency, memory/CPU/connection budgets, scaling stages, estimated cost with
  assumptions, cross-reference to `../../00-foundation/CAPACITY_MODEL.md` (Week 15 hosts the full model).
- `20-INCIDENTS-AND-RCA`: scenario-specific runbooks, diagnostic decision trees, mitigation, postmortems (fictional, blameless).
- `21-MIGRATION-AND-EVOLUTION`: triggers to change architecture, compatibility, validation, phased rollout, rollback, risks, and
  one executable drill built only from existing scripts.
- `22-DECISION-DEFENSE`: stakeholder questions, competing proposals, quantified trade-offs, ADR references, reversal conditions.
- `adr/`: `README.md` index and ADR-001 .. ADR-013, each with status, context, options (at least two, rejected alternatives and
  why), decision, consequences, reversibility, evidence (or pending experiment), migration trigger.
