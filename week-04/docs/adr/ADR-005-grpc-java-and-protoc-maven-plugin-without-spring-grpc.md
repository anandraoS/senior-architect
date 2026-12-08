# ADR-005: grpc-java and the protobuf Maven plugin directly, without a Spring gRPC starter

## Status

- Decision status: ACCEPTED for Week 04.
- Evidence status: GENERATED / NOT EXECUTED. Every version and artefact name in this record (grpc-java 1.71.0, protobuf-java 3.25.5, `io.github.ascopes:protobuf-maven-plugin` 3.3.0, `protoc-gen-grpc-java` for macOS arm64, the plugin option syntax `@generated=omit`) is UNVERIFIED: verify on the Mac (check C-02).
- Date: 2026-12-08 (generation date).
- Related: [ADR-001](ADR-001-java-21-boot-4-mvc-default-with-webflux-variant.md), [ADR-004](ADR-004-grpc-protobuf-second-protocol.md), [ADR-012](ADR-012-additive-only-evolution-with-consumer-contract-tests.md), [ADR-016](ADR-016-multi-module-maven-and-script-driven-runtime-modes.md).

## Context

### Business context

The gRPC server must start with the Boot application, stop with it and follow the same threading switch as Tomcat. It must also build with Maven alone: the learner has no `protoc` installed and the lab must not ask for installations.

### Functional requirements

- Generate message and stub classes from one proto file into `com.senior.parcelpath.grpc.v1` (`java_multiple_files`, outer class `ParcelTrackingProto`).
- Start grpc-java on `127.0.0.1:20402` with a lifecycle tied to the Spring context; bind a free port when the property is 0 (tests); report the bound port through `RuntimeInfo`.
- Keep the generated classes in their own module so the lab tools can use the client stubs without Spring.

### Non-functional requirements

- No Netty version clash between the gRPC server, Tomcat and Reactor Netty: `grpc-netty-shaded` carries its own relocated Netty ([tracking-mvc pom](../../backend/tracking-mvc/pom.xml)).
- Versions must match: grpc-java 1.71.0 is built against protobuf-java 3.25.5 (comment in the [parent POM](../../pom.xml); the BOM `grpc-bom` is imported, `protobuf-java` is pinned).
- No `javax.annotation` dependency: `@generated=omit` stops the generator from emitting `@javax.annotation.Generated`.

### Constraints

- Whether a Spring gRPC starter exists for Boot 4 at a version that matches grpc-java 1.71.0 could not be checked offline; a starter would also hide the lifecycle this week wants to read.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. grpc-java plus `io.github.ascopes:protobuf-maven-plugin`, a `SmartLifecycle` bean owns the server (chosen) | Yes | Few moving parts, visible lifecycle, no Boot-version coupling beyond `SmartLifecycle`; the plugin downloads `protoc` and the gRPC plugin from Maven Central for the build OS and CPU. |
| B. Spring gRPC (the Spring project) starter | Yes | Less glue code; its Boot 4 compatibility and version alignment with grpc-java are unknown here and it hides the executor and lifecycle choices. |
| C. A community Boot starter (`grpc-spring-boot-starter` family) | Yes | Popular for Boot 2 and 3; support for Boot 4 is unknown; third-party maintenance risk. |
| D. `org.xolstice.maven.plugins:protobuf-maven-plugin` with `os-maven-plugin` | Yes | The long-standing plugin, documented as the fallback; needs OS detection for the `protoc` classifier. |
| E. Hand-written Java classes instead of generated code | No | Loses the contract-first property and the wire compatibility. |
| F. Armeria or another server that speaks gRPC and HTTP on one port | Yes | Interesting for one port; another framework next to Tomcat. |

Selection criteria, in order: (1) builds with Maven only, (2) the server lifecycle is visible in a few lines, (3) a documented fallback exists, (4) low coupling to Boot 4 internals.

## Decision

Option A.

- [grpc-contract pom](../../backend/grpc-contract/pom.xml): `protobuf-maven-plugin` with `protocVersion` `${protobuf.version}` and a `binaryMavenPlugin` `io.grpc:protoc-gen-grpc-java:${grpc.version}` with option `@generated=omit`; dependencies `grpc-stub`, `grpc-protobuf`, `protobuf-java`.
- Parent POM properties: `grpc.version` 1.71.0, `protobuf.version` 3.25.5, `protobuf.maven.plugin.version` 3.3.0 (UNVERIFIED); documented fallback: the xolstice plugin with `os-maven-plugin`, the proto file does not change.
- [GrpcServerLifecycle](../../backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/config/GrpcServerLifecycle.java): `NettyServerBuilder.forAddress(127.0.0.1, port)`, `maxInboundMessageSize` from `parcelpath.grpc.max-inbound-message-bytes`, phase just below the embedded web server's (the code comment says gRPC starts shortly before Tomcat accepts requests and stops after Tomcat has stopped; UNVERIFIED), graceful `shutdown()` with a 2 s wait then `shutdownNow()`. `parcelpath.grpc.enabled=false` skips the server and reports port -1.
- The lab tools (`lab-tools`) depend on the same generated module, so client and server share the stubs.

## Rejected alternatives and reasons

- B and C: unknown Boot 4 and grpc-java alignment, and they hide the executor decision that ADR-001 and ADR-004 discuss.
- D: kept as the fallback, not the first choice, because the ascopes plugin avoids OS-specific classifier configuration.
- E: contradicts contract-first.
- F: a second server framework for no lesson.

## Consequences

### Positive

- The whole gRPC integration is two small classes ([GrpcServerLifecycle](../../backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/config/GrpcServerLifecycle.java), [ParcelTrackingGrpcService](../../backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/grpc/ParcelTrackingGrpcService.java)) that can be read in ten minutes.
- No dependency on a gRPC Boot starter whose release schedule may lag Boot 4.
- Shaded Netty avoids a transitive version conflict on the same class path as Tomcat.

### Negative

- No Boot integration for health, metrics, interceptors or TLS configuration; each would be hand-written (item 5: plaintext only, no reflection).
- Build needs network access on the first run to download `protoc` and the plugin binaries (see ADR-016 for the build script); offline builds fail until the Maven cache is warm.
- Manual lifecycle code is code the team owns: graceful shutdown, executor choice and bind errors.

## Risks and failure modes

- The plugin version 3.3.0, the `@generated=omit` option or the macOS arm64 binaries may not resolve: the build of `grpc-contract` fails first, and so does everything that depends on it (`tracking-mvc`, `lab-tools`).
- grpc-java 1.71.0 with protobuf-java 3.25.5 may not be the supported pair; the runtime symptom is a `NoSuchMethodError` or a startup failure in `tracking-mvc`.
- Port 20402 is taken by another process: `start.sh` refuses to start (it checks the port first); a direct `java -jar` run would throw `IllegalStateException("gRPC server could not bind ...")`.

## Operational burden

Low: upgrade `grpc.version` and `protobuf.version` together; regenerate by building. Add `protoc-gen-grpc-java` classifiers if a CI runner has a different OS or CPU.

## Reversibility

HIGH: switching plugins or adding a Boot starter touches the POM and one lifecycle class; the proto file and the service class stay.

## Evidence and verification

- Tests (PREDICTED to pass, not run): `ProtoCompatibilityTest` (generated classes), `GrpcApiTest` (real channel to the real port with an ephemeral port property), `GrpcApiTest.anOversizedInboundMessageIsResourceExhausted`.
- Scenario S04-01 (parity over gRPC) needs the stubs to exist.
- Pending check: C-02 (resolution of grpc-java 1.71.0, protobuf 3.25.5, the plugin and `protoc` / `protoc-gen-grpc-java` for macOS arm64).

## Migration trigger

Reconsider if: the ascopes plugin cannot resolve (use the xolstice fallback); a Spring-supported gRPC starter for Boot 4 exists and removes real glue code (adopt it for health and interceptors, keep the proto file); a later week needs gRPC TLS or interceptors for authentication (add them to the lifecycle or move to the starter).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-08), [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md)
- [../02-SETUP.md](../02-SETUP.md), [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../07-CONFIGURATION.md](../07-CONFIGURATION.md), [../17-VERIFICATION.md](../17-VERIFICATION.md)
- Known limitations: [17 section 8 item 4](../17-VERIFICATION.md), [item 5](../17-VERIFICATION.md)
