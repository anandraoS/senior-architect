# ADR-014: A small source-reading Coupling tool measures the two apps, and its numbers are indicative, not a verdict

## Status

- Decision status: ACCEPTED for Week 07.
- Evidence status: GENERATED / NOT EXECUTED. The tool was never run. Every number in this ADR is a hand estimate by the reviewer or a PREDICTED value, labelled UNVERIFIED, and the measurement table is BLANK. Checks C-15 (the tool runs on JDK 21 and its output is plausible), C-19 (recounted test counts) and C-20 (documentation spot check) are open. Verify on the Mac.
- Date: 2026-12-08 (generation date).
- Limits: 17 section 8 items 1, 6, 13 and 14 (all OPEN).
- Related: [ADR-001](ADR-001-modular-monolith-with-a-measured-tightly-coupled-baseline.md), [ADR-002](ADR-002-module-boundaries-with-archunit-instead-of-spring-modulith.md), [ADR-003](ADR-003-module-public-api-and-internal-package-convention.md), [ADR-016](ADR-016-when-to-stay-modular-and-when-to-extract.md).

## Context

### Business context

"The modular app is less coupled than the baseline" is a slogan until something counts it. ADR-001 promises a MEASURED contrast; this ADR fixes what is measured, how, and how far the numbers may be trusted. The tool must work on code that was never compiled (nothing is built here), on a JDK alone, and on two apps that are structured differently: the modular app by package (`catalog`, `ordering`, ...), the baseline by technical layer (`controller`, `service`, `repository`, `model`) with the business area visible only in the class name.

### Functional requirements (brief section 7)

- `java tools/Coupling.java --app NAME=PATH:STYLE [--app ...] [--format flat|table]` run from `week-07`; PATH is an app directory (the tool scans `PATH/src/main/java` and `PATH/src/test/java`); STYLE is `package` or `name`.
- Single-file JDK source program, no network, never writes a file, exit 0 (measured), 1 (an unreadable source file), 2 (usage error).
- Flat output, one `app.<name>.<key>=<value>` per line, keys in this order: `classes`, `areas_with_classes`, `area_edges`, `bidirectional_area_pairs`, `area_cycles`, `fan_out_max`, `fan_out_avg_x100`, `cross_area_internal_refs`, `main_files`, `main_lines`, `test_files`, `test_methods`, `tests_plain`, `tests_with_spring`. Table output has the same columns. Lines end with LF only so that shell scripts never see a stray CR.
- Reference metrics use MAIN sources only; the test metrics use the test sources.

### Constraints

- Nothing may be compiled (no `javap`, no class files): the tool reads TEXT. It strips line and block comments, string literals, character literals and text blocks with a small scanner, then reads `import` lines, simple class names used as words, and `@Test` annotations.
- `scripts/compare.sh` runs the tool on `modular=apps/modular:package` and `baseline=apps/baseline:name`; scenario S07-12 asserts the directions.

## Alternatives considered

| Option | Viable? | Assessment (criteria: (1) works on uncompiled sources with a JDK only, (2) the same keys for two structures, (3) every number explainable in one sentence, (4) no new dependency) |
|---|---|---|
| A. One single-file Java program reading text (chosen) | Yes | Meets all four. Pays for it with the limits below. |
| B. Use ArchUnit for both apps and count violations | Partly | ArchUnit enforces rules on class files; for the baseline there is no rule set to count against, and it needs a build. It is used for enforcement (ADR-002), not for measurement. |
| C. `jdeps` from the JDK on compiled classes | Yes, later | Reads real bytecode, so it sees what text matching misses; needs compiled classes, which this generation cannot produce. A good cross-check on the Mac. |
| D. A third-party analyser (Structure101, a code-quality server, JDepend) | Yes | A dependency, a licence question and a server for two small apps; numbers are harder to explain than five lines of set arithmetic. |
| E. Spring Modulith's module documentation and verification | Not this week | Modulith 2.x for Boot 4 could not be verified (ADR-002, 17 section 8 item 9). |
| F. Hand counting | Yes | What the reviewer did to produce the predictions below; not repeatable and not auditable. |
| G. Lines of code or complexity metrics | No | Measure size, not coupling. `main_lines` is reported only as context. |

## Decision

Option A, with the definitions below. The tool gives no verdict; it prints numbers.

### What each key means

| Key | Definition | Package style (modular) | Name style (baseline) |
|---|---|---|---|
| `classes`, `main_files` | top-level classes, one per `.java` file under `src/main/java` (equal by construction) | same | same |
| `areas_with_classes` | business areas that own at least one class | areas are the five module packages | areas from class-name keywords |
| `area_edges` | distinct directed pairs of different business areas A to B with at least one class reference; area `other` is excluded | `shared`, `platform` and the root application class are `other`, so edges to the kernel and from the composition root are not counted | `Json`, `Api`, `Lab`, `Startup` names and `Baseline*Application` are `other` |
| `bidirectional_area_pairs` | unordered pairs with an edge each way | same | same |
| `area_cycles` | strongly connected components with more than one area (transitive closure over at most five nodes) | same | same |
| `fan_out_max`, `fan_out_avg_x100` | maximum and mean (times 100, integer division) over business-area classes of the number of distinct project classes of OTHER business areas that one class references | same | same |
| `cross_area_internal_refs` | package style: references from a class outside module m to a class in `m.internal` (a class of `other`, for example the platform, counts as outside); name style: references from a class of one area to a class of another area whose simple name ends in `Repository` or `Record` | the module rule of ADR-003 | the "repository reach-through" of baseline flaw 1 |
| `main_lines` | raw line count of main files (comments included) | context only | context only |
| `test_files` | `.java` files under `src/test/java`, probes and helpers included | same | same |
| `test_methods` | occurrences of the `@Test` annotation (not `@ParameterizedTest`, not `@TestConfiguration`) | same | same |
| `tests_plain`, `tests_with_spring` | test files without or with an `org.springframework` import | same | same |

A class refers to another project class by an `import` of a project class (the primary signal; a nested type or static member resolves to its top-level class; a wildcard import of a package counts a class only if its simple name appears as a word in the body), or by a same-package use of a simple class name (word match).

### Predicted results (hand estimates by the reviewer, UNVERIFIED; the right-hand column is BLANK until the Mac run)

| Key | modular (PREDICTED) | baseline (PREDICTED) | measured modular / baseline |
|---|---|---|---|
| `classes` = `main_files` | about 70 (a directory count gives 70 files) | about 37 (a directory count gives 37 files) | blank |
| `areas_with_classes` | 5 | 5 | blank |
| `area_edges` | 2 (`ordering` to `catalog`, `ordering` to `inventory`) | about 8 | blank |
| `bidirectional_area_pairs` | 0 | about 3 | blank |
| `area_cycles` | 0 | 1 | blank |
| `fan_out_max` | about 3 (`OrderService` references `CatalogApi`, `ProductView` and `InventoryApi`) | about 7 | blank |
| `fan_out_avg_x100` | ESTIMATE: single digits to low double digits (only `OrderService` leaves its area; 300 over about 43 business-area classes gives 6) | not estimated | blank |
| `cross_area_internal_refs` | 0 | about 13 | blank |
| `test_files` | 47 by a directory count (probes and helpers included) | 16 by a directory count | blank |
| `test_methods` | 344 if every declared test carries one `@Test` | 56 on the same condition | blank |

The contract suites (`OrderTownContract` 60, `ShipmentContract` 20) sit outside `src/test/java` of any app and are NOT in these counts, which is why the modular figure is 344 and not 404.

### The criterion, and when the prediction would be wrong

The only criterion is STRUCTURAL coupling of source files between business areas. PREDICTED direction: the modular app shows zero cycles, zero bidirectional pairs and zero references into another module's internals; the baseline shows more than zero on each. The prediction is wrong if the modular app shows a cycle or an internal reference (a real cross-area import in `src/main/java`: find it with a text search for the offending import), if the baseline shows zeros (the tool or the area rules fail to see the tangle, or the baseline is not tangled), or if the two disagree with the ArchUnit view: `cross_area_internal_refs` 0 for modular main sources should coincide with rule MR1 passing, and the baseline numbers should coincide with the assertions of `BaselineShapeTest`.

## Consequences

### Positive

- Every number is explainable in one sentence and can be reproduced by hand on a whiteboard; the code is one file with no dependency.
- It runs before anything compiles, so it can gate a generation pass and a review round, and it works on test-only probe classes without counting them (reference metrics read main sources only).
- It gives the contrast a number with a stated criterion, instead of an adjective.

### Negative (limits, all part of 17 section 8 item 14 unless noted)

- Text, not bytecode: reflection, Spring wiring by name, fully qualified names written inline in a body, annotation-based wiring and runtime proxies are invisible (item 6 makes the same point for ArchUnit).
- Word matching can both invent and miss references: a same-package class whose simple name appears as an identifier is counted; a reference through a wildcard import is counted only when the name is used as a word; a name written only in a comment or string is stripped before reading.
- Area assignment is a convention, not a fact: the package style trusts the folder; the name style trusts keywords (first match wins, in the order Catalog/Product, Inventory/Stock, Invoice/Billing, Shipment/Fulfil, Order) and sends every other class to `other`, so a baseline class named without a keyword is invisible to `area_edges` (item 14). Moving a class between packages or renaming it moves the numbers.
- The two styles do not measure the same thing: `cross_area_internal_refs` means "reaches into `m.internal`" for the modular app and "touches another area's Repository or Record" for the baseline. Compare directions, not magnitudes.
- Coupling through events is invisible: the event types live in the shared kernel, an allowed dependency of everyone, so a design can reach zero area edges by moving every call into an event and still be tightly coupled in behaviour (item 6; ADR-004 and ADR-005 discuss it). Zero is a necessary sign of modularity, not a sufficient one.
- Goodhart risk: once a number is a target, code can be shaped to it (splitting a class lowers `fan_out_max` without reducing coupling).
- `main_lines` counts comments, and these apps are heavily documented; it says nothing about complexity. `test_methods` misses parameterised and repeated tests (none are expected here) and ignores an `@Test` that sits in a comment, because comments are stripped before counting.
- The number of classes differs by structure (about 70 versus about 37 files), so absolute counts of edges are not comparable without that context.
- A claim that the modular design is better, simpler or faster is NOT supported by this tool; it measures coupling only. The week states no throughput or latency difference between the two apps.

## Validation

All items are PREDICTED to pass, none was run.

| Evidence | Where | Check ID |
|---|---|---|
| The tool on both apps, direction of the five reference metrics (9 assertions: exit 0, both read, cycles 0 versus at least 1, internal references 0 versus at least 1, bidirectional pairs 0 versus at least 1) | [S07-12](../../scenarios/S07-12.sh), [compare.sh](../../scripts/compare.sh) | C-15 |
| Independent ArchUnit view of the modular side: all rule factories pass on production classes and every probe fails its rule (MR1 passes for the catalog probe because it uses only an API) | [ModuleBoundaryTest](../../apps/modular/src/test/java/com/senior/ordertown/architecture/ModuleBoundaryTest.java), [ModuleBoundaryViolationProbeTest](../../apps/modular/src/test/java/com/senior/ordertown/architecture/ModuleBoundaryViolationProbeTest.java) | C-08, C-15 |
| Independent ArchUnit view of the baseline tangle: `orderServiceUsesTheRepositoriesOfFourOtherAreasDirectly`, `orderAndBillingDependOnEachOther`, `orderAndShipmentDependOnEachOther`, `orderAndInventoryDependOnEachOther`, `theTechnicalPackagesFormACycle`, `positiveControlsShowThatTheRulesCanPass` | [BaselineShapeTest](../../apps/baseline/src/test/java/com/senior/ordertown/baseline/BaselineShapeTest.java) | C-18 |
| The test counts the tool reports (`test_methods`, `test_files`, `tests_plain`) against the recount in 10-TESTING and 17-VERIFICATION | [10-TESTING](../10-TESTING.md), [17-VERIFICATION](../17-VERIFICATION.md) | C-19 |
| The pattern-to-class tables of the documents name real classes | [06-CODE-WALKTHROUGH](../06-CODE-WALKTHROUGH.md) | C-20 |

On the Mac, run `bash scripts/compare.sh --format flat` from `week-07` and record the outcome in the blank column above; then cross-check one metric with `jdeps` on the built jars (alternative C) to see whether text matching and bytecode agree.

## Reversibility

HIGH. The tool is one file with no dependents except `scripts/compare.sh`, `scripts/tool.sh` and scenario S07-12; replacing it with a bytecode analyser changes the numbers' reliability, not the architecture.

## Migration trigger

Reconsider when the numbers are used for decisions rather than illustration: move to bytecode analysis (jdeps or ArchUnit slices) and track the trend per merge, add a metric for event coupling (which subscriber handles which event type), or retire the name style once the baseline is only a historical exhibit. Reconsider the area rules the moment a class is moved or renamed.

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md) (fitness functions), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-14)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../10-TESTING.md](../10-TESTING.md), [../11-PERFORMANCE.md](../11-PERFORMANCE.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md), [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md)
- Source: [Coupling.java](../../tools/Coupling.java), [compare.sh](../../scripts/compare.sh), [tool.sh](../../scripts/tool.sh), [ArchitectureRules](../../apps/modular/src/test/java/com/senior/ordertown/architecture/ArchitectureRules.java), [baseline OrderService](../../apps/baseline/src/main/java/com/senior/ordertown/baseline/service/OrderService.java), [modular OrderService](../../apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderService.java)
- Known limitations: 17 section 8 [item 1](../17-VERIFICATION.md), [item 6](../17-VERIFICATION.md), [item 13](../17-VERIFICATION.md), [item 14](../17-VERIFICATION.md)
