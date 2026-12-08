# ADR-011: Local TLS on a second connector with a per-machine self-signed keystore, trusted only by passing the PEM

## Status

- Decision status: ACCEPTED for Week 04.
- Evidence status: GENERATED / NOT EXECUTED. The programmatic extra Tomcat 11 connector, `SSLHostConfig` and `SSLHostConfigCertificate` calls, ALPN `h2` through `Http2Protocol` (C-05), the keytool options `-storepass:file`, `-keypass:file`, `-ext SAN=...`, `-exportcert -rfc` on the macOS JDK 21 (C-06) and the macOS curl flags (C-07) are UNVERIFIED. Limits: 17 section 8 items 5, 6 and 11 (OPEN); item 24 (FIXED in the files, not run).
- Date: 2026-12-08 (generation date).
- Related: [ADR-010](ADR-010-http2-and-connection-reuse-policy.md), [ADR-013](ADR-013-loopback-token-and-lab-endpoints.md), [ADR-004](ADR-004-grpc-protobuf-second-protocol.md).

## Context

### Business context

Partner traffic crosses networks that cannot be trusted, so tracking and courier events travel over TLS in production. A learner must see what TLS adds (a handshake, certificate verification, protocol negotiation with ALPN) without a certificate authority, a domain name or a paid service.

### Functional requirements

- `bash scripts/tls-setup.sh` creates `.run/tls/keystore.p12` (PKCS12, RSA 2048, alias `parcelpath`, `CN=localhost`, SAN `dns:localhost,ip:127.0.0.1`, validity 30 days), `.run/tls/keystore.pass` (random 32 hexadecimal characters, mode 600) and the PEM certificate `.run/tls/parcelpath-localhost.pem` (the trust anchor for `curl --cacert` and for the lab tools' `--cacert`).
- `bash scripts/start.sh --tls` adds the connector on `127.0.0.1:20403`: TLS 1.3 and 1.2 only, ALPN `h2` and `http/1.1`, same routes as the cleartext connector; mvc runtimes only (the reactive runtime has none: item 4).
- The `.run/tls-enabled` flag file records whether TLS was requested; `.run/tls/` is only the keystore directory (item 24, FIXED in the files: both used to be `.run/tls`).
- Trust is never global: a client without the PEM must fail verification (S04-08).

### Non-functional requirements

- The keystore password never appears on a command line or in a log: keytool reads it with `-storepass:file` and `-keypass:file`, the JVM gets it only as `PB_TLS_KEYSTORE_PASSWORD` from the environment, `ParcelPathProperties.Tls.toString` masks it.
- gRPC over TLS and mutual TLS are not demonstrated (items 4 and 5).

### Constraints

- The certificate is self-signed, valid 30 days, with no revocation and no rotation drill (item 6). The password is visible to the same OS user through `ps eww` and the mode-600 files (item 11).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Self-signed PKCS12 keystore from `keytool`, PEM exported for explicit trust, second Tomcat connector (chosen) | Yes | Needs only the JDK; shows handshake, SAN checking and ALPN; trust is opt-in per client. |
| B. A local certificate authority (mkcert or a hand-made CA) | Yes | Closer to production trust chains and lets browsers trust it; installs a root into a trust store, which this lab does not do. |
| C. Spring Boot `server.ssl.*` on the main port | Yes | Fewer lines; makes TLS the only transport and breaks cleartext scenarios (h2c, plain keep-alive). |
| D. TLS terminated by a reverse proxy | Yes | The production layout; another component and not a Java topic. |
| E. Add the certificate to the JVM or system trust store | No | Global trust of a self-signed key; unsafe habit. |
| F. Disable certificate verification in clients ("insecure" flags) | No | Defeats the lesson and trains a dangerous habit. |

Selection criteria, in order: (1) no global trust change, (2) both cleartext and TLS scenarios run, (3) the password stays out of command lines, (4) honest limits.

## Decision

Option A. If the safest option and the convenient option differ, the safest is chosen: the PEM is passed explicitly to every client (`curl --cacert`, `connbench --cacert`) instead of trusting the certificate system-wide or disabling verification.

- [TlsConnectorConfig](../../backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/config/TlsConnectorConfig.java) exists only when `parcelpath.tls.enabled=true` (`@ConditionalOnProperty`): an `Http11NioProtocol` connector bound to `127.0.0.1`, `SSLHostConfig` with `setProtocols("TLSv1.3+TLSv1.2")`, one RSA certificate from the PKCS12 keystore (absolute path), `Http2Protocol` as upgrade protocol for ALPN. It publishes the bound port to `RuntimeInfo` after start.
- [StartupChecks](../../backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/config/StartupChecks.java) refuses `tls.enabled=true` without a keystore path, a password from the environment, an existing file and a key alias.
- [tls-setup.sh](../../scripts/tls-setup.sh) refuses to overwrite an existing keystore without `--force`, refuses a symbolic-link `.run` or `.run/tls`, removes partial files if keytool fails, prints the SHA-256 fingerprint line and never prints the password.
- `start.sh --tls` refuses to start when the keystore, the password file or the PEM is missing and when combined with `--runtime reactive`; `ready_all` checks the TLS port with `curl --cacert`.
- Worked example (ILLUSTRATIVE): the handshake of a new TLS 1.3 connection costs one extra round trip plus an asymmetric signature on each side; `connbench --mode tls-h1-new` pays that on every request, `tls-h1` and `tls-h2` only once per connection. Measurements: none exist; the S04-08 prediction is direction only.

## Rejected alternatives and reasons

- B: right for a team that needs browsers to trust local services; adds root-store changes.
- C: removes the cleartext baselines.
- D: a later cloud-mapping topic ([../14-CLOUD-MAPPING.md](../14-CLOUD-MAPPING.md)).
- E and F: unsafe; a lab should not teach them.

## Consequences

### Positive

- The lab shows, with one flag, the effect of TLS on the same routes: S04-08 predicts HTTPS 200 with the PEM, a verification failure without it, a failure for plain HTTP to 20403, `curl --http2 -w '%{http_version}'` printing 2 and TLS 1.1 refused (if the local `openssl s_client` supports the flag).
- The certificate carries `localhost` and `127.0.0.1` in the SAN, so host-name verification is exercised, not skipped.
- Secrets are generated per machine and are git-ignored; nothing secret is in the repository (`env.example` holds no secret).

### Negative

- Self-signed, valid 30 days, no revocation or rotation drill (item 6); the learner must recreate it with `--force` after expiry.
- Same-user visibility of the password through `ps eww` and the files (item 11), accepted for a local lab.
- TLS is demonstrated for REST only; gRPC remains plaintext (items 4, 5).
- A TLS connector written against the Tomcat 11 API is untested code until a run.

## Risks and failure modes

- keytool rejects an option (C-06): the script prints its failure, deletes partial files and exits 1.
- ALPN does not select `h2` (C-05): `curl` prints `1.1`; `connbench --mode tls-h2` reports `http_version_seen=HTTP/1.1`.
- The certificate expires: clients fail verification with an expiry error; recreate with `bash scripts/tls-setup.sh --force`.
- A learner copies the "trust the PEM" habit to production; the record states it is a lab shortcut and what production does instead (an internal CA or a public certificate, rotation, short lifetimes, secrets in a vault).

## Operational burden

Low: `bash scripts/tls-setup.sh`, `bash scripts/start.sh --tls --lab`, `bash scripts/reset.sh --yes` deletes `.run/` including key material.

## Reversibility

HIGH: the connector is one conditional bean; removing `--tls` removes the port.

## Evidence and verification

- Tests (PREDICTED to pass, not run): `TlsTest` (9: `httpsNegotiatesHttp2ThroughAlpn`, `aClientWithTheDefaultTrustStoreRejectsTheSelfSignedCertificate`, `plainHttpToTheTlsPortDoesNotSucceed`, `aTls11ClientFailsTheHandshake`, `aTls12OnlyClientIsAccepted`, `theTlsPortServesTheSameBodyAsTheCleartextPort`), `SecureDefaultsTest.theServerIsBoundToTheLoopbackAddress`.
- Scenarios: S04-08 (after `tls-setup.sh`, then `start.sh --tls`).
- Pending checks: C-05, C-06, C-07, C-17.

## Migration trigger

Reconsider if: TLS 1.3 or ALPN does not behave as predicted (adjust the connector or move to `server.ssl.*` on a separate port); mutual TLS or gRPC over TLS is required (a later security week); a public hostname appears (use a real certificate and a rotation process); browsers must trust the endpoint (adopt option B).

## Links

- [../../../00-foundation/CLOUD_EQUIVALENCE.md](../../../00-foundation/CLOUD_EQUIVALENCE.md) (secrets, API gateway), [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md)
- [../02-SETUP.md](../02-SETUP.md), [../08-RUNBOOK.md](../08-RUNBOOK.md), [../12-SECURITY.md](../12-SECURITY.md), [../14-CLOUD-MAPPING.md](../14-CLOUD-MAPPING.md)
- Known limitations: [17 section 8 item 4](../17-VERIFICATION.md), [item 5](../17-VERIFICATION.md), [item 6](../17-VERIFICATION.md), [item 11](../17-VERIFICATION.md), [item 24](../17-VERIFICATION.md)
