# Leading a production incident

[All incidents](https://github.com/anandraoS/senior-architect/tree/codex/production-scenarios/production-scenarios) · [Monitoring field guide](MONITORING.md)

## First five minutes

1. Establish customer impact. Which journey, regions, versions and cohorts fail? Count affected requests **and** distinct users if permitted. Record the first observed UTC time and the last known healthy time. Name the data source and sampling window.
2. Assign an incident lead to own decisions, an investigator to compare evidence, an operator to make approved changes and a communications owner. Agree on a next update time. Use your own incident policy for severity.
3. Check correctness separately from availability. A successful HTTP response may hide duplicate charges, stale balances or missing notifications. For possible financial or data integrity damage, involve the business owner immediately, contain affected writes under the approved procedure and preserve records.
4. Collect one slow and one fast trace for the **same operation**, preferably in the same minute. Compare route template, request size, result size, pod, deployment, tenant cohort, cache state, retries and dependency spans. Use approved identifiers. Keep tokens, customer data and full payloads out of the incident room.
5. Identify the last change in traffic, code, configuration, infrastructure or dependency behavior. A timestamp match is a hypothesis. Seek a healthy control instance or cohort.

## Where did the missing seconds go?

**Illustrative example.** Two people call the same order API. One sees 45 ms, the other 12 s.

- Browser 12 s, gateway 70 ms, application 45 ms. Check client queueing, DNS, TLS, connection reuse, download size and rendering. Verify the gateway timing boundary. See projects 14 and 28.
- Gateway 12 s, application 45 ms. Check ingress queueing, upstream retries and whether you matched the final attempt only. See 04, 22 and 26.
- Application 12 s, SQL span 11.8 s. Check wait events, blocking PIDs and query cardinality. See 05, 15, 17 and 19.
- Application 12 s, SQL execution 30 ms, pool acquisition 11 s. Check connection holder stacks and transaction duration. See 16.
- Application 12 s, several overlapping spans. Follow the longest dependent path. Avoid adding overlapping calls or subtracting unrelated percentiles. See 21–23 and 27.
- A long uninstrumented gap calls for thread samples, CPU profiles, GC pauses and queue timings. Missing spans alone do not establish CPU as the cause.

## Decide whether to mitigate

| Evidence | Decision to discuss | Guardrail |
| --- | --- | --- |
| Failure concentrated on new build | Pause rollout or send a small cohort back to the healthy revision | Confirm old code can read current data and schema |
| One replica is saturated | Drain it after preserving evidence | Confirm remaining healthy capacity can handle the shift |
| Downstream overloaded | Shed optional work and cap concurrency | Keep critical checks and preserve accepted operations |
| Possible duplicate write | Contain retries and reconcile authoritative records | Do not replay until idempotency and ownership are understood |
| Queue backlog rising | Add capacity at the measured bottleneck | Preserve partition order and monitor the downstream database |
| No evidence yet | Extend sampling narrowly and time-box the next hypothesis | Avoid multiple simultaneous changes that hide the cause |

For every intervention record the owner, time, expected signal, observation window, reversal trigger and rollback action. Ask for an explicit go/no-go decision from the change owner. Use the smallest reversible change.

## Evidence for the incident channel

> **Impact** [affected journey and percentage, numerator / denominator, window] since [UTC].
> **Confirmed** [measurement and affected cohort] compared with [healthy control].
> **Investigating** [hypothesis] with [owner and next check].
> **Action** [change, risk and reversal trigger].
> **Next update** [UTC]. Data correctness [verified, uncertain or affected].

## Recovery and follow-up

Confirm the affected cohort meets its service objective across a representative traffic window. Compare request volume, error percentage, p95/p99, queue age, dependency headroom and business completions with the baseline. Check delayed, duplicated and dropped work. Verify with the affected user journey. A quiet graph after traffic stops is insufficient.

Write a blameless timeline with customer impact, trigger, contributing conditions, time to detect, time to mitigate and time to recover. Assign owners and due dates for one prevention control, one detection improvement and one repeatable recovery exercise.

## Facilitator exercise

Hide the implementation during the first pass. Give the responder only the symptom. Ask for two competing explanations and one observation that separates them. At the incident phase, ask who owns the next check and what change would be reversible. At recovery, require both a technical signal and a business outcome. Score each of those four behaviors as demonstrated or missing.
