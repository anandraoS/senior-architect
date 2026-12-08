# ADR-016: How to choose between layered, clean, hexagonal and onion: a decision framework, not a winner

## Status

- Decision status: ACCEPTED for Week 06 as the way the lab asks the question. Every recommendation below is PREDICTED (reasoned from the structure of the four variants and from the foundation matrix, not from a measurement on any team's code). No style is declared better; each recommendation names its criterion and when it would be wrong.
- Evidence status: GENERATED / NOT EXECUTED. The four variants, their rules, the Compare tool and the scenarios exist as generated files only. Every measurement slot is BLANK. Limits: 17 section 8 item 1 (at this size the extra layers cost more than they give; the lab shows the shape of each style, not that one is best), items 7, 11 and 14 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-003](ADR-003-layered-variant-and-its-honest-weaknesses.md), [ADR-004](ADR-004-clean-architecture-variant.md), [ADR-005](ADR-005-hexagonal-variant-ports-and-adapters.md), [ADR-006](ADR-006-onion-variant.md), [ADR-007](ADR-007-transaction-placement-per-variant.md), [ADR-009](ADR-009-archunit-core-library-rules-and-violation-probes.md), [ADR-015](ADR-015-compare-tool-metrics-for-coupling-and-testability.md).

## Context

### Business context

A team lead is asked "which architecture should the new service use?" The honest answer is a question: for what, with whom, and what do you expect to change? Week 06 builds the same transfer use case four times behind one HTTP contract and one shared contract suite, so the four can be compared without the use case, the persistence or the framework version changing. That makes the differences in coupling, testability and ceremony visible. It does not make any style the answer. This ADR turns the comparison into a method that a team can apply to its own situation, and states in advance what each criterion predicts.

### Functional requirements

- A small set of criteria that a team can assess in an hour: domain complexity, adapter count, team conventions, test speed, change rate.
- For each criterion, an observable indicator (something that can be counted or checked), a prediction of which style it favours, and the condition under which the prediction flips.
- Worked examples, one of which is the lab itself.
- Explicit separation of what the lab can show (structure, coupling, testability proxies) from what it cannot (throughput, team learning cost, long-term maintenance).

### Non-functional requirements

- No claim that one architecture is better, faster or simpler before it is measured or without stating the criterion (brief section 8, 17 section 8 item 1).
- No numeric weights: scores with weights give false precision on judgements that are not precise.
- Reversibility is part of the decision: how costly is it to move to a neighbouring style later.

### Constraints

- Four small implementations (about 2,400 to 3,500 main lines each, ESTIMATE) of one use case: the structural differences are real, the quantitative differences are small, and at this size extra layers cost more than they give (17 section 8 item 1).
- The four were written in one generation session by one process: team familiarity and learning cost are not represented at all.
- No throughput or latency difference is claimed: the variants share the lock order and the SQL shape, so a difference would come from configuration, not architecture (brief section 8; the performance document keeps its numbers BLANK).

## Options considered

| Option | Viable? | Assessment |
|---|---|---|
| A. A criteria-based framework with indicators, PREDICTED recommendations per archetype and explicit flip conditions (chosen) | Yes | Teaches how to decide and can be re-applied; every recommendation is falsifiable. Requires judgement. |
| B. A single recommended default ("always hexagonal", or "always layered until it hurts") | Yes | Simple to teach and to follow. Wrong for part of the space in both directions, and it hides the criterion. |
| C. A weighted scoring matrix that outputs a number per style | Yes | Looks objective. The weights are opinions, small changes flip the winner, and the output is quoted without its inputs. |
| D. Choose by what the team already knows or what is fashionable | Yes | Team conventions ARE a criterion (below); as the only criterion it ignores the problem. |
| E. No architecture, grow organically | Yes | Valid for a throwaway; it is the "layered by accident" case and it is cheap until the first change that crosses the code. |

Selection criteria, in order: (1) each recommendation can be shown wrong, (2) the inputs are observable, (3) the output does not pretend to be a measurement, (4) reversibility is visible, (5) the lab's evidence plugs in.

## Decision

Option A. Five criteria, each with an indicator, a PREDICTED direction, and a flip condition. Then archetypes. Then a procedure. All directions are hypotheses.

### The five criteria

| Criterion | Indicator (what to count or ask) | PREDICTED direction | Flips when |
|---|---|---|---|
| 1. Domain complexity | Rules per use case that are not CRUD; invariants spanning entities; how often an expert corrects a rule. In the lab: amount range, same account, key format, idempotency, funds, balanced ledger: six rules, small | Low favours layered; medium and high favour a style with an explicit inner ring (clean, onion) or an explicit core (hexagonal), because the rules deserve to run alone | Rules are many but are all lookups and mappings (high count, low logic): the inner ring stays thin and layered is enough |
| 2. Adapter count | Distinct external technologies per side (web, messaging, database, third-party APIs) and whether one must be swapped, doubled or faked (memory next to jdbc in the lab) | One adapter per side, never swapped: layered. Two or more on a side, or a swap needed: ports are earning their keep (hexagonal names this most directly; clean and onion reach it through gateway and repository interfaces) | Adapters are many but pass-through with no rules in between (integration glue): a thin layered or pipeline structure is simpler than ports everywhere |
| 3. Team conventions | Does the team share a vocabulary (use case, port, ring)? Can rules be enforced in CI (ArchUnit, ADR-009)? Onboarding time for a newcomer | Shared vocabulary decides among clean, hexagonal and onion, which enforce the same inward dependency rule with different names. No shared vocabulary: layered with rules enforced, then evolve | A champion exists and the rules are in the build: the team can adopt a stricter style safely. The foundation matrix puts it plainly: onion with a team that has no agreed layer conventions is the case NOT to choose it |
| 4. Test speed | Share of business rules that can be tested without a container or a database; CI minutes available. Lab proxy: `tests_plain` against `tests_with_spring` (Compare, ESTIMATE 16/4, 30/3, 28/3, 18/4 for layered, clean, hexagonal, onion) | Rules tested in milliseconds without a context favour the three inner-ring styles; if the real-database test suite for the rules already runs inside the team's CI budget, the saving is smaller than it looks | The database suite is fast (a local container, a small schema) and rules rarely change: layered tests against the real database are simpler and prove more |
| 5. Change rate | Which side changes more often: rules (pricing, limits, eligibility) or infrastructure (providers, stores, transport)? How many people touch the code at once | Rules change more: a domain-centric inner ring (clean, onion) localises the change. Infrastructure changes more: ports and adapters (hexagonal) localise it. Both stable: layered | Change concentrates in one place that all four styles handle equally (a new field, a new endpoint): the style does not matter; the cost of the extra layers does |

Beyond the five: expected lifetime (a prototype that lives for years is the common failure), and audit or regulatory pressure to show where a rule lives (favours an explicit core). These modify the confidence, they are not scored.

### What each style asks of you and gives you (from the lab's code)

| Style | The question it asks | What the lab shows | What it costs here (ESTIMATE, indicative) |
|---|---|---|---|
| Layered | Which layer does this belong to? | Smallest solution (46 main files, 1 interface). Transaction is a declarative annotation inside the service layer: 8 annotation lines in 3 service classes. Business logic reaches Spring and the concrete repositories; no inner ring free of the framework (inner Spring imports 10). Needs PostgreSQL to run at all (ADR-003) | Lowest ceremony; coupling to persistence is unconstrained by the rules (the rules do not forbid it) |
| Clean | Which ring may depend on which? | Use case calls a `TransactionBoundary` port; the result leaves through an output boundary and a presenter. Entities and use cases have no Spring (inner Spring imports 0). 73 main files, 8 interfaces | More types and a presenter; the most files of the four |
| Hexagonal | Is this a driving or a driven port? | Input ports, output ports, adapters; the core has no transaction code at all: a decorator in the composition root wraps the input port. 59 main files, 11 interfaces | Port discipline; retry of an idempotency race lives in the decorator |
| Onion | Is this the model, a domain service, or an application service? | Repository and `UnitOfWork` interfaces owned by the domain ring; the application service opens the unit of work. 69 main files, 7 interfaces | Concept overlap with clean and hexagonal; the convention must be agreed |

All four pass the same contract suite (PREDICTED), so none of them wins on behaviour. Whether the extra types of clean, hexagonal and onion pay for themselves is the criterion question above, not a property of the style.

### PREDICTED recommendations by archetype

| Archetype | PREDICTED fit (hypothesis) | Why (criteria) | It would be wrong if |
|---|---|---|---|
| Internal admin tool, a handful of tables, 2 to 3 developers, one stable database | Layered | Low complexity, one adapter, fast database tests, low ceremony | A rule appears that must be tested without the database and the database test is slow, or a second adapter (a queue) arrives |
| Money core like PocketBank: few critical rules, one database plus an in-memory double for tests, a test-first team | Clean or hexagonal (a close call); onion if that is the team's vocabulary | Rules matter, a second adapter exists (memory), plain tests are fast | The team is one or two people and the database tests are quick: layered would give the same safety with fewer types |
| Integration hub: several inbound and outbound technologies, moderate rules | Hexagonal | Adapter count is the dominant criterion and the vocabulary maps to it | Adapters are pass-through with no rules: a thin layered or pipeline style is simpler |
| Long-lived rich domain (pricing, underwriting, eligibility), rules change monthly, a team that already thinks in domain models | Onion or clean | Domain complexity and change rate on the rules side | Infrastructure churn dominates (providers swapped yearly): hexagonal; or the team has no shared domain vocabulary: layered with rules first |
| Throwaway prototype or a two-week spike | Layered, or no architecture | Lifetime short, cost of structure not repaid | The prototype is still alive after a few months: plan the extraction now |
| Team with mixed experience and no agreed conventions | Layered with ArchUnit rules in CI, then evolve | Conventions are the binding constraint (criterion 3) | A champion and a written rule set exist: a stricter style becomes safe |
| Strict CI budget, many business rules, slow framework start-up | Any of the three inner-ring styles | Test speed (criterion 4) | The real-database suite already fits the budget |

### Procedure (five questions, in this order)

1. Must the rules run without the framework or the database, and how often do they change? (criteria 1, 4, 5) If no and no: layered. If yes: continue.
2. How many adapters per side, and must one be swapped or faked? (criterion 2) Two or more, or a swap: make the ports explicit.
3. Which vocabulary does the team share? (criterion 3) Pick among clean, hexagonal and onion by that, not by the diagrams: they enforce one inward rule.
4. Does change concentrate on rules or on infrastructure? (criterion 5) Rules: domain-centric. Infrastructure: port-centric.
5. Can the rule be enforced in the build? (criterion 3, ADR-009) If not, choose the style with the fewest rules to forget.

### Worked examples

1. The lab itself. Criteria: complexity low to medium (six rules), adapters two (jdbc and memory, swapped by property), team conventions: none to assume (generated), test speed: the lab wants plain tests, change rate: not applicable. PREDICTED: clean or hexagonal or onion for the swap and the plain tests, layered as the deliberate foil that needs PostgreSQL and tests its service through the database (ADR-003). The same contract passes in all four; the difference the lab measures is coupling and where the transaction lives, not speed. A reader who needs only the jdbc adapter and has a fast database should expect the layered column to look better in `main_files` and worse in `inner_spring_imports`, and should decide by which of the two their team feels more.
2. A reporting back office. Six tables, one reporting database, rules are sums and filters, two developers, change is mostly new columns. Criteria: low, one, informal, database tests fast, low. PREDICTED: layered. Flip: a pricing rule with branches appears whose tests need ten rows of setup in the database; then extract that rule into a plain class first (the first step towards an inner ring) before changing the whole structure.
3. A payments gateway. Four provider adapters, a webhook receiver, a queue, rules moderate, providers change twice a year, the team uses ports vocabulary already. Criteria: medium, many, shared, plain tests wanted, infrastructure change high. PREDICTED: hexagonal. Flip: if the providers were pass-through and the rules grow, onion or clean would localise the rules better; the dominant criterion changed.
4. The same money core with one person and no swap. Criteria: low, one, none, database tests fast, low. PREDICTED: layered; the ports would be ceremony. This is example 1 with two inputs changed, and the recommendation flips: the method, not the style, is the content.

## Rejected alternatives and reasons

- B (one default): a default is a decision that was made once for someone else's context; the lab's point is that the context decides.
- C (weighted score): produces a number that outlives its inputs.
- D (fashion or habit alone): habit is criterion 3, not the whole answer.
- E (no architecture): acceptable for a throwaway; otherwise it is layered by accident without the rules.

## Consequences

### Positive

- A team can apply five questions to its own project and disagree about a specific input, not about the style.
- Each recommendation can be checked later: if a team chose layered for example 2 and the flip condition occurred, the framework says what to extract first.
- The lab's own numbers (the Compare keys, the rule counts, the plain-test counts) slot in as indicators once measured, without changing the method.

### Negative

- It needs judgement; two experienced people can score a project differently.
- The directions are predictions from one small use case; they have not been tested on a team. At this size the extra layers cost more than they give (17 section 8 item 1) and the lab cannot show the payoff, which appears only when the model grows (item 11: the money is a bare `long` and the model is thin even in the three richer variants).
- Team familiarity and learning cost are the strongest real-world factors and the least represented here.
- The indicators lean on Compare (text counts, 17 section 8 item 14) and on ArchUnit (static dependencies only, item 7).

## Risks and failure modes

- The table is quoted as a verdict: "the lab says clean is for money cores". It says PREDICTED and gives the flip conditions; read both.
- Style as identity: the debate becomes clean against hexagonal while the dependency rule they share is what matters; the lab's rules (ADR-009) are nearly the same set under four names.
- Over-fitting to a diagram: the pattern is adopted without the enforcement, and the first deadline erodes it. The probes (ADR-009) show how to make the rule fail loudly.
- Premature structure: the extra layers were paid for before the second adapter or the second rule arrived. The reverse failure, the prototype that lived, is equally common.

## Operational burden

None at run time. As documentation, the framework needs a review when a variant changes or when measured numbers arrive: replace the ESTIMATE labels in this ADR and in ADR-015 with the measured table, and re-read the flip conditions against them.

## Reversibility

MEDIUM-HIGH for the choice between clean, hexagonal and onion: the four variants show that the same transfer steps appear in the same order (ADR-012) and the same ArchUnit idea (inward dependencies, framework-free inner rings) is enforced under different package names; moving between them is largely renaming, moving the transaction and the fault seam interfaces, and re-deriving the rules (a mechanical but not free change, UNVERIFIED effort). MEDIUM for layered to any inner-ring style: it means introducing interfaces for the repositories, moving the transaction annotation out of the service or accepting a decorator, and extracting the rules from services that today depend on `JdbcClient` through concrete classes. The cost is real and grows with the code, which is why the first extraction (one rule into a plain class) is the recommended small step. Going back from an inner-ring style to layered is cheaper in code and expensive in the tests that lose their fakes.

## Evidence and verification

- What exists (GENERATED, not run): the four variants and their ArchUnit rules and probes (ADR-009), the shared contract suite (ADR-010), the Compare tool (ADR-015), and the scenarios S06-08 (rules and probes green), S06-09 (plain tests and inner Spring imports), S06-10 (transaction placement report), S06-12 (the full unit suite per variant).
- What would test the predictions on the team's own code: run the Compare tool on the team's modules (blank until run), count the rules testable without the framework, time the plain and database suites, and record a change request through each candidate structure (the lab's equivalent: add a rule and see which files change).
- What the lab cannot test: throughput and latency (the performance document keeps its tables blank and the four share their lock order and SQL), team learning cost, maintenance over years.
- Checks: C-13 (every rule passes and every probe fails as intended), C-14 (inner-ring tests run without Spring), C-15 (swapping `memory` and `jdbc` needs no change in any inner ring), C-17 (Compare output plausible), C-20 (tables name real classes).

## Migration trigger

Reconsider this framework if: a team applies it and the outcome differs from the PREDICTED fit (update the flip conditions with the reason); measured Compare, test-time and change-request numbers become available (replace the ESTIMATE labels); a sixth criterion proves decisive in practice (regulatory audit, deployment topology: then Week 07's module boundaries become part of the question); or a style appears that changes the options (a modular monolith with enforced module APIs, Week 07).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-13 in-process structure: choose when and do not choose when), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md) (architecture styles), [../../../00-foundation/ROADMAP.md](../../../00-foundation/ROADMAP.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../15-LEADERSHIP.md](../15-LEADERSHIP.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md), [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md)
- Known limitations: [17 section 8 item 1](../17-VERIFICATION.md), [item 7](../17-VERIFICATION.md), [item 11](../17-VERIFICATION.md), [item 14](../17-VERIFICATION.md)
