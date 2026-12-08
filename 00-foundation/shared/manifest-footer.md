## Unresolved compatibility checks (every week inherits these until verified on the Mac)

| ID | Check | Where it is tracked |
|---|---|---|
| C-01 | Spring Boot 4.0.0 resolves from Maven Central and the starter artifact names used in each `pom.xml` exist | `week-NN/docs/17-VERIFICATION.md` |
| C-02 | JSON output shape under the Jackson version that Spring Boot 4 uses (record serialisation, field order) | same |
| C-03 | JUnit and Spring test behaviour (`local.server.port`, test discovery counts) | same |
| C-04 | ZGC flags on the installed JDK 21 build (`-XX:+UseZGC -XX:+ZGenerational`) | same |
| C-05 | JFR `print` text layout parsed by `jfr-hotspots.sh` | same |
| C-06 | Actuator metric JSON read by the scripts | same |
| C-07 | Maven Wrapper generation (`mvn -N wrapper:wrapper`) | `week-NN/docs/02-SETUP.md` |
| C-08 | `env.example` versus `.env.example` naming (the generation tool refuses to write paths starting with `.env`) | `AGENTS.md` |
| C-09 | bash 3.2 compatibility of every script on macOS | `week-NN/docs/17-VERIFICATION.md` |

All performance numbers anywhere in this repository are PREDICTED or ILLUSTRATIVE until the user records measured results.

## How to resume generation

1. Read `00-foundation/AGENTS.md` and the newest finished week's `GENERATION_BRIEF.md` (the documentation template).
2. Run `bash 00-foundation/shared/tools/gen-manifest.sh` from the repository root.
3. Take the first week whose status is not `generated`; create its folder `week-NN/`; write code, tests, scripts and scenarios
   first, then the documentation, then run the source-listing tool and the manifest tool again.
4. Never write a file directly into `senior-architect/`; never mark a week `executed`.
