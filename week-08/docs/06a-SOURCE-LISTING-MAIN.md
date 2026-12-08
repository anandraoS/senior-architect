# Source listing A - build, configuration and main code

Status: GENERATED / NOT EXECUTED. Produced by `00-foundation/shared/tools/gen-source-listing.sh` from the files on disk; do not hand-edit.
Regenerate after any source change: `bash 00-foundation/shared/tools/gen-source-listing.sh week-08` (run from the repository root).

Build file, environment template, ignore rules, container and database initialisation files (when present), configuration and every main source file.

Every file is shown completely. The sha256 lets you check that a copy of the file is identical to the one listed.

## Index

| # | File | Lines | sha256 |
|---|---|---|---|
| 1 | `env.example` | 10 | `33615250d42c393558fe43a0b0013a7148c9d78ce535124f25dffe00e7dbe279` |
| 2 | `.gitignore` | 3 | `5b6f8a52a49e83d8c94e80a7e1c29960fc5997f0f4fa40e4e8853105063b0fff` |
| 3 | `compose.yaml` | 58 | `cc4eeb3d9e31faee79b2a8e433822e2c3bb3d000dd484d7fe633c983f64f05bf` |
| 4 | `db/init/10-roles-and-schemas.sh` | 49 | `6ddcd764c4c160689c2f70879307daa06283977f1975374be8fcdfec44426252` |
| 5 | `apps/crud/pom.xml` | 97 | `a895ec605964938d96de909c08c9842f384767a8c1c1fdd1f19070afb12be0f1` |
| 6 | `apps/eventsourced/pom.xml` | 107 | `6cc503be5e753cd51b9c1ef7b3854de4890321cedb1dfda4d0602ff64799935c` |
| 7 | `apps/crud/src/main/java/com/senior/coinledger/crud/CrudApplication.java` | 27 | `d1113ef245d2b4d3b48e58b726e5f4bb630ccdbb47c52616e85631fbcde17bbc` |
| 8 | `apps/crud/src/main/java/com/senior/coinledger/crud/LedgerException.java` | 112 | `056e2555229b51de00e45c31b51e51dcfc98487bf3d3281c23d970260a11f260` |
| 9 | `apps/crud/src/main/java/com/senior/coinledger/crud/LedgerRepository.java` | 77 | `47f13c5cc503f3f391525044ac67eee5842d4a0cdee9d79f96494eae3b117b45` |
| 10 | `apps/crud/src/main/java/com/senior/coinledger/crud/LedgerService.java` | 357 | `5f325a80e4c716edc10e1363f3ed281fdb960fd361627b5d1176716b36655029` |
| 11 | `apps/crud/src/main/java/com/senior/coinledger/crud/MemberAccount.java` | 75 | `7eb0fd8cc93fc5b7eb9bb1cee9be25aac29d71094223d9905be598634f46996f` |
| 12 | `apps/crud/src/main/java/com/senior/coinledger/crud/TransactionRecord.java` | 129 | `fb584a6e95a9b3c8decb32b2ed450fb04cc88c0b5b578fcb69b024b798ed77bd` |
| 13 | `apps/crud/src/main/java/com/senior/coinledger/crud/config/CrudProperties.java` | 31 | `7480db0ccabd9f7cf549a7521e5ba71f44d44d6cd98af30418bbdd01db1c0d7c` |
| 14 | `apps/crud/src/main/java/com/senior/coinledger/crud/config/StartupChecks.java` | 45 | `5119e9464b90152cc6f7f175ed090c4d1d079470db293c9115570990228fb5ae` |
| 15 | `apps/crud/src/main/java/com/senior/coinledger/crud/web/ApiExceptionHandler.java` | 115 | `fe3ee4e49adb206029ee9af69a487b6f811c136b8e1cd2ee2b18193dbfc867dc` |
| 16 | `apps/crud/src/main/java/com/senior/coinledger/crud/web/ApiJson.java` | 268 | `d2159f694f5a1108a1e15ab2afcfc26494946769c6300e757d3bc5ee4917c4b9` |
| 17 | `apps/crud/src/main/java/com/senior/coinledger/crud/web/LabController.java` | 130 | `e18ea5056d407db0dc53688e284113c066b36f9634af73e8f9af305008a2c202` |
| 18 | `apps/crud/src/main/java/com/senior/coinledger/crud/web/LabGuard.java` | 151 | `cff8bf993551be04a9295fd880336e7e1ef50656fc47236bd2e6cc813a04b7a1` |
| 19 | `apps/crud/src/main/java/com/senior/coinledger/crud/web/LabGuardFilter.java` | 65 | `23c130a151fe0ebc65490170337b7efcb9ccf08c191531c1b7d7f90c3e6a350e` |
| 20 | `apps/crud/src/main/java/com/senior/coinledger/crud/web/LedgerController.java` | 195 | `1d5385e169d74bdc1af11a4ab8d572406a3116f0e9dd082b07cd878ba98f2e72` |
| 21 | `apps/crud/src/main/resources/application.properties` | 20 | `5bec166dfc8716048188d15dc4bb37d7e14e8f8a28e81ff95153824902b8a44d` |
| 22 | `apps/eventsourced/src/main/java/com/senior/coinledger/CoinLedgerApplication.java` | 38 | `ee24dc9b03efa8bdd696e63446035a34f94100f7ec538f4580bc576d00d0f1b8` |
| 23 | `apps/eventsourced/src/main/java/com/senior/coinledger/adapter/jdbc/JdbcCheckpointStore.java` | 54 | `c0159754d71190f9b8acc15b051c786403a6c9c7ab4f062704974079835cfc8f` |
| 24 | `apps/eventsourced/src/main/java/com/senior/coinledger/adapter/jdbc/JdbcEventStore.java` | 276 | `78a7dba94cc9ac789b881f3d455f648b6f8d050e7eec45b6e81fc4d3fb02650d` |
| 25 | `apps/eventsourced/src/main/java/com/senior/coinledger/adapter/jdbc/JdbcReadModelStore.java` | 145 | `80ea839da76277bf2095165a6746c91c3e6a279bd176beb6d487092f8e1118dc` |
| 26 | `apps/eventsourced/src/main/java/com/senior/coinledger/adapter/jdbc/JdbcSchema.java` | 88 | `cde34d4e43ebfb06b56af5775c35bc1d4b3a51ba623e7cba8663e8cd266467cb` |
| 27 | `apps/eventsourced/src/main/java/com/senior/coinledger/adapter/jdbc/JdbcSnapshotStore.java` | 74 | `8ced36e991081992b04d7307d4f3a589edaf9502a84460f4420583f577209d4f` |
| 28 | `apps/eventsourced/src/main/java/com/senior/coinledger/adapter/jdbc/JdbcSupport.java` | 62 | `c28f93c4e3d6e421ee71a5c7244f2622bf62ac843b3d5f3fb2e17fb9ca0def6a` |
| 29 | `apps/eventsourced/src/main/java/com/senior/coinledger/adapter/memory/InMemoryCheckpointStore.java` | 42 | `2e9e575331acd28f70995fe8e96b2f6ed0d55f311312f7c2e9d12e3442c510eb` |
| 30 | `apps/eventsourced/src/main/java/com/senior/coinledger/adapter/memory/InMemoryEventStore.java` | 198 | `2dd542bc0f54cd3c50ee1f1c7da552f000130a79ae841a4b5e285196d1a31ef1` |
| 31 | `apps/eventsourced/src/main/java/com/senior/coinledger/adapter/memory/InMemoryReadModelStore.java` | 95 | `0c5f25ed231a15329c6be6f9820d2f0f67cf7bf2bdd688fa91db21754e827fc3` |
| 32 | `apps/eventsourced/src/main/java/com/senior/coinledger/adapter/memory/InMemorySnapshotStore.java` | 58 | `e62f4588475c24e0f7d5c7d306d3dc618c1e6a6c665a0feec3b83c3f747de42a` |
| 33 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/CommandConflictException.java` | 43 | `836aa0c59b8ce88eaac014b2c4f4edec44802dc8d1c902cc9c83e2506729b281` |
| 34 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/CommandResult.java` | 14 | `43a5bd8cff3939ae005ca41d80eaa9e1d9d4357fb411f06cfbfcc3fb48641705` |
| 35 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/DeliveryOutcome.java` | 16 | `f0a0bc2fff9e5cfeb34b58d0d3668bbcf474bd871330900a97eebe938a08e944` |
| 36 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/EventSerde.java` | 201 | `f84e9090f26492bfdcfce89acdb594d7e44df474f38c7f1bf956a3c5bdc60e5f` |
| 37 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/MemberNotFoundException.java` | 31 | `d90a7e64fb0f60f2b0321d9db10d342b41a542e63dee776da465c10876fc9283` |
| 38 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/ProjectionService.java` | 322 | `6fab691247d0cd1cf16149f28a68cdab4b17d6fc797c70d122b8292632c6b6a8` |
| 39 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/ProjectionStatus.java` | 24 | `95d7d55596964211410aa97e2c2bd6a1a27b81b83ad5d27fca8ce86ad26f077c` |
| 40 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/ProjectionWorker.java` | 195 | `9a2269c98ac735672d46aa680b3d61f2a0ec8d3e023f69169879658207e807da` |
| 41 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/RebuildResult.java` | 10 | `b0912d3bc3860f72e7769f3dffeb114fb09b4951ba9cf8399654fe66a3a732c1` |
| 42 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/ReconcileReport.java` | 43 | `99d1e8cfa9443ce4b27cbe7285a82a91793835e3ab587acf9887406c0fdfcf5f` |
| 43 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/ReconciliationService.java` | 161 | `102926f1461f7c751414fa20a4816e42db25d611dbe5e732bbd62d53854c7ac7` |
| 44 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/SnapshotService.java` | 92 | `f3e2343eea177623d7a31aebe876daf12af2a08d3bfeb60f876a30e3deb3b9e6` |
| 45 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/StepResult.java` | 14 | `cb9770ac57e87a76728669fd024c57d48f90795c1d06b6b7acb0b4b6cc97c922` |
| 46 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/UnknownEventException.java` | 20 | `5cb6a437e57cf70b599f4f8092323009f917f70828096e98888a08433fc7e6ce` |
| 47 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/VersionConflictException.java` | 31 | `6fd3b29e5815224f6e243dddb8bd9a647c9c7a6c36851c037b44361b2d85812f` |
| 48 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/WalletCommandHandler.java` | 141 | `141fc0cfc691de7e6c8c05c27880038e3f2dd0df1a9a881edb46cb0dd9521a80` |
| 49 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/WalletQueryService.java` | 141 | `cce3eb584233a12ad56afd6d9ec080b7b334ba1cc832adb7633c4ae4537d6980` |
| 50 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/port/AppendOutcome.java` | 38 | `56167cb2435830df892528d611145f8dcf39a5bd5665a2df486bc88c97e11059` |
| 51 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/port/CheckpointStore.java` | 30 | `d67c5686e6d2aa85dc6ea0e47d80ecafd7ef9d49eae9a7d57a8b8e304bc9ebef` |
| 52 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/port/EventStore.java` | 97 | `01fa88b84dba5d7fc4296d9805aa2e335e578ad9d8014eb2183ba4cf2e024fff` |
| 53 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/port/HistoryEntry.java` | 16 | `f930a0c92eb0134e6e43dd71591083c1cd430c97c9adc8ddaa1a3ef594c63085` |
| 54 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/port/NewEvent.java` | 12 | `45586deb9666920aba0b14d7a3bd2aee50b2a8841d7d886601aa943368220a80` |
| 55 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/port/ReadModelStore.java` | 61 | `71b455afae14c2ee902ceab8bc01a435345e114c713bb0542fcb43b456ea6c98` |
| 56 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/port/Snapshot.java` | 12 | `1fad066a4c6e57e31e6014fb6b3a211411271ca6f55a5a5482ce7a9deeef165e` |
| 57 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/port/SnapshotStore.java` | 43 | `c1f7808f9e3f104c41965e145c4b39583b90f6b13a6be2122a38d6c709eb8bb0` |
| 58 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/port/StoreException.java` | 32 | `ba24e91b0274a38edbc94af4d88759fa0ff8b5266e2aadfc2772b5022eac1600` |
| 59 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/port/StoredEvent.java` | 46 | `6aa022023e9e314e3b612c804bb6aa028909f75fe5168f2ecfae82c8cec917ba` |
| 60 | `apps/eventsourced/src/main/java/com/senior/coinledger/application/port/WalletView.java` | 11 | `776f13bfc33fd297f9332f1801a3ec7297bb834606fcc3fc1fd6c09f064bc66f` |
| 61 | `apps/eventsourced/src/main/java/com/senior/coinledger/config/ClockConfig.java` | 25 | `a948f37acfb41f91e79ecbad49a1018712035d5dde766ab941ff7188f7c00c53` |
| 62 | `apps/eventsourced/src/main/java/com/senior/coinledger/config/CoinLedgerProperties.java` | 122 | `b722f01eeb7fca430ccf22ca1c400be51e1c8c8995ae88b995cf337329f62cf0` |
| 63 | `apps/eventsourced/src/main/java/com/senior/coinledger/config/JdbcWiring.java` | 175 | `852398596f3b8a2a5befca6fa734ad370b31fad6f41219ce1f8b7e91118a6e1d` |
| 64 | `apps/eventsourced/src/main/java/com/senior/coinledger/config/MemoryWiring.java` | 87 | `a8b1f85a9fa63982d6457ab5c7be0f1360fc3f4e1369f940c422d0758fd88cb6` |
| 65 | `apps/eventsourced/src/main/java/com/senior/coinledger/config/ProjectionWorkerLifecycle.java` | 55 | `d8581fa908c757293929b42be31d94c1d7c83bacbbdf13bf903f5b8d0442c6ff` |
| 66 | `apps/eventsourced/src/main/java/com/senior/coinledger/config/ServiceWiring.java` | 126 | `59f546b3385908eaa9dd3bc95eedc9404e04c6a1d8063711f0518fc7eb5a1d36` |
| 67 | `apps/eventsourced/src/main/java/com/senior/coinledger/config/StartupChecks.java` | 154 | `a20c5b3f85572a7d9555ca931e3fa82aa51e906b983af8599c63e8159b8f2c46` |
| 68 | `apps/eventsourced/src/main/java/com/senior/coinledger/domain/DomainException.java` | 21 | `9614cde4186e23a2aad7f5541654d4dc39452ec96b73e82cf20f7ec88a7fdd43` |
| 69 | `apps/eventsourced/src/main/java/com/senior/coinledger/domain/InsufficientPointsException.java` | 43 | `b76d1bad802d15f3ba1ca374d41a10de32d1f627edb4b2eaee3e3b001457211c` |
| 70 | `apps/eventsourced/src/main/java/com/senior/coinledger/domain/InvalidPointsException.java` | 31 | `67b4592d2710532432460fb878b54af785b8ac3555392794f44c3f1bcf0aea7b` |
| 71 | `apps/eventsourced/src/main/java/com/senior/coinledger/domain/PointsEarned.java` | 10 | `052e7b7eda59358983bc71f26bd68749ddcbb265d079eb6e03847ca8a66ead21` |
| 72 | `apps/eventsourced/src/main/java/com/senior/coinledger/domain/PointsRedeemed.java` | 10 | `b348b7cabef9fb6737959493922cb8aae79779dfd1e2ced095fd80ecdde8e6f6` |
| 73 | `apps/eventsourced/src/main/java/com/senior/coinledger/domain/WalletEvent.java` | 25 | `d40d38d58f47a03c8ccb8e62fe4fd0baba883092e063beb38c9010be83643067` |
| 74 | `apps/eventsourced/src/main/java/com/senior/coinledger/domain/WalletRules.java` | 118 | `747bc3da6bc90bb4c8c14c5bd2c061f31f1f6d11e3ab7825cd7de73483174142` |
| 75 | `apps/eventsourced/src/main/java/com/senior/coinledger/domain/WalletState.java` | 62 | `21d16a4532b78f7c3047451832ed6a479fb6d0cfbaae3374a34cf218ff8c42a9` |
| 76 | `apps/eventsourced/src/main/java/com/senior/coinledger/web/ApiException.java` | 56 | `270739ed9361218644b62ca2b5ec31e356feec87cc6ed16e1b49773be91868bc` |
| 77 | `apps/eventsourced/src/main/java/com/senior/coinledger/web/ApiExceptionHandler.java` | 158 | `fc1c3157ac33fc18de23b1e4541a4c93f3943917c807e18c53da358e2b5d2e0e` |
| 78 | `apps/eventsourced/src/main/java/com/senior/coinledger/web/ApiJson.java` | 312 | `6fbae7b9d5ed221cabab17340ce21d9a6c2b9d4e46c7bc8921b125863b3608a4` |
| 79 | `apps/eventsourced/src/main/java/com/senior/coinledger/web/CommandController.java` | 141 | `e48f7416250563867cd4a2f22cb450d67258875041c01096efd1c672b8fe61a4` |
| 80 | `apps/eventsourced/src/main/java/com/senior/coinledger/web/LabController.java` | 395 | `2e6602577b6b8cd457e07a2eb1a117a09e4df56031a98cc3d6e0ca65e27ecaa1` |
| 81 | `apps/eventsourced/src/main/java/com/senior/coinledger/web/LabGuard.java` | 151 | `9a078f30166c6b07296fe0f833e83ad7d8ad02e19003c41e8932386d032c650d` |
| 82 | `apps/eventsourced/src/main/java/com/senior/coinledger/web/LabGuardFilter.java` | 65 | `fa4735e317877cb77d51b9b5af83736d9a5c5406ba0c18a95b0b9923448e7ba5` |
| 83 | `apps/eventsourced/src/main/java/com/senior/coinledger/web/LegacyAppender.java` | 64 | `3631f29e307025274f79358d0780ff47bdbc9c654f2842290943378896c98118` |
| 84 | `apps/eventsourced/src/main/java/com/senior/coinledger/web/ProjectionFacade.java` | 55 | `7a696c93bd7aa2f041e2a1a6857387c0738b1b5ffee62857de2093897846aeec` |
| 85 | `apps/eventsourced/src/main/java/com/senior/coinledger/web/QueryController.java` | 186 | `b4645d580fdda3ea2c089251c7eabc8d5d1db8db038cc5df5b23149a0716e671` |
| 86 | `apps/eventsourced/src/main/resources/application.properties` | 39 | `0fa9f76bdd540d70c81557d5ac04865a0782d3cca929637ceaf758293dae3382` |
| 87 | `apps/eventsourced/src/main/resources/coinledger-schema.sql` | 56 | `c8466b0cc9e11cfa886d75a6c7abea4b16c817012b8fbf0409938a343d97f53b` |

## `env.example`

`````bash
# env.example - the only tunable that may be kept in a local ".env" file (copy this file to .env; .env is git-ignored).
# scripts/lib.sh reads ONLY the keys listed here, line by line; the file is never sourced, so it cannot run code.
# A variable that is already exported in your shell wins over the file.
#
# There is NO secret here and there must never be one: the database passwords are generated per lab by scripts/db-up.sh into
# .run/db-password and .run/db-admin-password (mode 600) and travel only through process environments (CL_DB_PASSWORD,
# CL_DB_ADMIN_PASSWORD), never through this file.
#
# CL_HEAP: -Xmx of the application JVM (for example 256m or 1g). Default when unset: 256m. Overridden by: start.sh --heap
CL_HEAP=256m
`````

## `.gitignore`

`````text
.run/
target/
.env
`````

## `compose.yaml`

`````yaml
# CoinLedger (Week 08) - PostgreSQL 16 for the event-sourced app in storage mode jdbc (one database, one schema).
# GENERATED / NOT EXECUTED: nothing here has been started or tested (checks C-03, C-14 and C-15 in docs/17-VERIFICATION.md).
#
# Start it through the scripts, never with a bare 'docker compose up':
#   bash scripts/db-up.sh            start (generates the passwords on the first run)
#   bash scripts/db-down.sh          stop and remove the container, keep the data volume
#   bash scripts/db-down.sh --volumes   also remove the data volume (all lab data is lost)
# The scripts generate every secret (48 hex characters each, kept in .run/, mode 600) and export them as CL_DB_ADMIN_PASSWORD and
# CL_DB_PASSWORD. This file refuses to start without them (the ':?' form), so a secret can never be defaulted to a literal in a
# committed file.
#
# Security notes
#  - Loopback only: the database port is published on 127.0.0.1 and nowhere else (20805, rule 20000 + week*100 + n).
#  - Secrets are generated per lab and are only handed to the container through environment variables. Anyone who can run
#    'docker inspect coinledger-w08-db' on this machine can read them (container environment is not secret storage). That is
#    acceptable for a local laboratory and wrong for production (use a secret store, see known defect 17).
#  - The container superuser coinledger_admin is used by the image and the init script only; no application ever uses it.
#    The application connects as coinledger_app (not a superuser), which owns the one schema coinledger.
#  - Every script in scripts/ addresses this stack with '-p coinledger-w08' or the container name coinledger-w08-db only. Nothing
#    here prunes, removes or stops any other container, image, network or volume.
name: coinledger-w08

services:
  db:
    # postgres:16 is a multi-architecture image (it has an ARM64 variant for Apple Silicon). Verify with
    # 'docker manifest inspect postgres:16'. On the Mac, pin it by digest once you have verified it:
    #   image: postgres:16@sha256:<digest printed by 'docker buildx imagetools inspect postgres:16'>
    image: postgres:16
    container_name: coinledger-w08-db
    restart: "no"
    ports:
      - "127.0.0.1:20805:5432"
    environment:
      POSTGRES_DB: coinledger
      POSTGRES_USER: coinledger_admin
      POSTGRES_PASSWORD: "${CL_DB_ADMIN_PASSWORD:?run scripts/db-up.sh}"
      # Read by db/init/10-roles-and-schemas.sh (first start with an empty volume) to set the application role's password, and by the
      # login check in scripts/db-up.sh, which runs 'sh -c' INSIDE this container and sets PGPASSWORD from this variable there, so
      # no password is put on a host command line.
      CL_DB_PASSWORD: "${CL_DB_PASSWORD:?run scripts/db-up.sh}"
    volumes:
      - coinledger-w08-pgdata:/var/lib/postgresql/data
      # The init script is mounted read-only: it runs once, on the first start with an empty volume.
      - ./db/init/10-roles-and-schemas.sh:/docker-entrypoint-initdb.d/10-roles-and-schemas.sh:ro
    healthcheck:
      # -h 127.0.0.1 forces a TCP check: during first-start initialisation the server only listens on a unix socket, so a
      # socket-based pg_isready would report healthy before the init script has run.
      test: ["CMD-SHELL", "pg_isready -h 127.0.0.1 -p 5432 -U coinledger_admin -d coinledger"]
      interval: 3s
      timeout: 3s
      retries: 20
      start_period: 5s
    mem_limit: 512m
    shm_size: 128m

volumes:
  coinledger-w08-pgdata:
    name: coinledger-w08-pgdata
`````

## `db/init/10-roles-and-schemas.sh`

`````bash
#!/usr/bin/env bash
# 10-roles-and-schemas.sh - runs INSIDE the postgres container, once, on the first start with an empty data volume
# (mounted read-only into /docker-entrypoint-initdb.d by compose.yaml). GENERATED / NOT EXECUTED (check C-14).
#
# It creates the application role and the one schema of the event-sourced app:
#   role   coinledger_app   LOGIN, NOSUPERUSER, NOCREATEDB, NOCREATEROLE, password from the environment variable CL_DB_PASSWORD
#   schema coinledger       owned by coinledger_app
# The superuser role coinledger_admin and the database coinledger are created by the image itself (POSTGRES_USER, POSTGRES_DB).
# The application creates its TABLES itself at startup (the idempotent classpath script coinledger-schema.sql, applied by JdbcSchema),
# inside the schema selected by the JDBC URL parameter currentSchema=coinledger; this script only makes the schema and the role.
#
# No password literal exists in this file. The password is read with psql's \getenv (psql 15 and later; the postgres:16 image ships
# psql 16), so it never appears on a command line, not even inside the container. It is bound with :'name', which psql quotes as an
# SQL literal. The statement that carries it is protected from statement logging (see below).
#
# The image's entrypoint SOURCES *.sh files that are not executable (a ZIP or a Windows checkout loses the exec bit), so the whole
# body runs in a subshell: 'set -eu' here must not leak into the entrypoint's own shell. A failing psql makes the subshell fail, which
# makes the entrypoint (set -e) abort the first start loudly instead of continuing half-initialised.
(
  set -eu

  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<'EOSQL'
\getenv app_password CL_DB_PASSWORD
\if :{?app_password}
\else
  \echo 'CL_DB_PASSWORD is not set in the container environment: refusing to create the application role'
  -- a deliberate error: with ON_ERROR_STOP psql exits non-zero, so the first start fails loudly
  SELECT 1 / 0;
\endif

-- The statement below carries the CLEARTEXT password in its text (psql substitutes :'app_password' on the client side before
-- sending it). Unless the logging below is switched off for this session, that text can be written to the server log
-- (log_statement, log_min_duration_statement, log_min_error_statement when the statement fails). This session runs as the
-- superuser (POSTGRES_USER), so it is allowed to change these settings; they only affect this one psql session.
SET log_statement = 'none';
SET log_min_duration_statement = -1;
SET log_min_error_statement = 'panic';

-- Not a superuser, cannot create databases or roles: the application can only work inside what it owns.
CREATE ROLE coinledger_app LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE PASSWORD :'app_password';

-- One schema, owned by the application role (the owner may create the event tables in it).
CREATE SCHEMA coinledger AUTHORIZATION coinledger_app;

-- Nobody but the application role (and the superuser) may even connect to the database.
REVOKE ALL ON DATABASE coinledger FROM PUBLIC;
GRANT CONNECT ON DATABASE coinledger TO coinledger_app;
EOSQL
)
`````

## `apps/crud/pom.xml`

`````xml
<?xml version="1.0" encoding="UTF-8"?>
<!--
  CoinLedger (Week 08), app CRUD (the deliberately flawed baseline) - independent Maven build, no shared parent.
  GENERATED / NOT EXECUTED: nothing here was resolved, compiled or run on the generation machine.
  UNVERIFIED (check C-01): Spring Boot 4.0.0 and the starter names below.
  UNVERIFIED (check C-02): build-helper-maven-plugin adds the SHARED contract test sources of ../../contract to this build.
  No database driver, no JDBC starter: the baseline is memory only.
  Run from week-08: mvn -f apps/crud/pom.xml test
-->
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>4.0.0</version>
        <relativePath/>
    </parent>

    <groupId>com.senior.coinledger</groupId>
    <artifactId>coinledger-crud</artifactId>
    <version>1.0.0</version>
    <name>coinledger-crud</name>
    <description>Week 08 - CoinLedger CRUD ledger baseline (port 20802)</description>

    <properties>
        <java.version>21</java.version>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    </properties>

    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-webmvc</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-actuator</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <finalName>coinledger-crud</finalName>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <configuration>
                    <mainClass>com.senior.coinledger.crud.CrudApplication</mainClass>
                </configuration>
                <executions>
                    <execution>
                        <id>repackage</id>
                        <goals>
                            <goal>repackage</goal>
                        </goals>
                    </execution>
                </executions>
            </plugin>
            <plugin>
                <groupId>org.codehaus.mojo</groupId>
                <artifactId>build-helper-maven-plugin</artifactId>
                <version>3.6.0</version>
                <executions>
                    <execution>
                        <id>add-shared-contract-tests</id>
                        <phase>generate-test-sources</phase>
                        <goals>
                            <goal>add-test-source</goal>
                        </goals>
                        <configuration>
                            <sources>
                                <!-- Shared black-box contract suites, compiled into every app. -->
                                <source>${project.basedir}/../../contract/src/test/java</source>
                            </sources>
                        </configuration>
                    </execution>
                </executions>
            </plugin>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-surefire-plugin</artifactId>
                <configuration>
                    <forkCount>1</forkCount>
                    <reuseForks>true</reuseForks>
                </configuration>
            </plugin>
        </plugins>
    </build>
</project>
`````

## `apps/eventsourced/pom.xml`

`````xml
<?xml version="1.0" encoding="UTF-8"?>
<!--
  CoinLedger (Week 08), app EVENTSOURCED - independent Maven build, no shared parent.
  GENERATED / NOT EXECUTED: nothing here was resolved, compiled or run on the generation machine.
  UNVERIFIED (check C-01): Spring Boot 4.0.0 and the starter names below.
  UNVERIFIED (check C-02): build-helper-maven-plugin adds the SHARED contract test sources of ../../contract to this build.
  UNVERIFIED (check C-03): the PostgreSQL JDBC driver and HikariCP (versions managed by the Boot parent) resolve and connect.
  No ArchUnit, no Spring Data, no JPA, no event-sourcing framework.
  Run from week-08: mvn -f apps/eventsourced/pom.xml test
-->
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>4.0.0</version>
        <relativePath/>
    </parent>

    <groupId>com.senior.coinledger</groupId>
    <artifactId>coinledger-eventsourced</artifactId>
    <version>1.0.0</version>
    <name>coinledger-eventsourced</name>
    <description>Week 08 - CoinLedger event-sourced CQRS wallet (port 20801)</description>

    <properties>
        <java.version>21</java.version>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    </properties>

    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-webmvc</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-jdbc</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-actuator</artifactId>
        </dependency>
        <dependency>
            <groupId>org.postgresql</groupId>
            <artifactId>postgresql</artifactId>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <finalName>coinledger-eventsourced</finalName>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <configuration>
                    <mainClass>com.senior.coinledger.CoinLedgerApplication</mainClass>
                </configuration>
                <executions>
                    <execution>
                        <id>repackage</id>
                        <goals>
                            <goal>repackage</goal>
                        </goals>
                    </execution>
                </executions>
            </plugin>
            <plugin>
                <groupId>org.codehaus.mojo</groupId>
                <artifactId>build-helper-maven-plugin</artifactId>
                <version>3.6.0</version>
                <executions>
                    <execution>
                        <id>add-shared-contract-tests</id>
                        <phase>generate-test-sources</phase>
                        <goals>
                            <goal>add-test-source</goal>
                        </goals>
                        <configuration>
                            <sources>
                                <!-- Shared black-box contract suites, compiled into every app. -->
                                <source>${project.basedir}/../../contract/src/test/java</source>
                            </sources>
                        </configuration>
                    </execution>
                </executions>
            </plugin>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-surefire-plugin</artifactId>
                <configuration>
                    <forkCount>1</forkCount>
                    <reuseForks>true</reuseForks>
                </configuration>
            </plugin>
        </plugins>
    </build>
</project>
`````

## `apps/crud/src/main/java/com/senior/coinledger/crud/CrudApplication.java`

`````java
package com.senior.coinledger.crud;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Role: application entry point of the CoinLedger CRUD BASELINE (Week 08, port 20802): the same HTTP contract as the
 * event-sourced app, implemented as one mutable balance and one mutable transaction list per member, in memory only.
 *
 * <p>BASELINE FLAW: this app is deliberately flawed (no idempotency, no version check, mutable history, no time travel) and
 * the flaws are pinned by {@code CrudFlawTest}; they must never be "fixed". Component scanning wires the whole tree.
 * GENERATED / NOT EXECUTED.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class CrudApplication {

    /**
     * Starts the application.
     *
     * @param args command line arguments (for example {@code --coinledger.lab.enabled=true})
     */
    public static void main(String[] args) {
        SpringApplication.run(CrudApplication.class, args);
    }
}
`````

## `apps/crud/src/main/java/com/senior/coinledger/crud/LedgerException.java`

`````java
package com.senior.coinledger.crud;

/**
 * Role: the one business or request failure of the CRUD baseline. It carries the HTTP status and the contract error code
 * (the body is {@code {"status":..,"error":"..","message":".."}}), so {@code web.ApiExceptionHandler} needs no table.
 * Spring-free on purpose: the service, the strict JSON reader and the lab guard all raise it and plain tests can catch it.
 *
 * <p>The message texts of the service-level codes live here (one place); the generic codes (not_found, 405, 415, 500, the lab
 * guard) get their text from {@code web.ApiJson#standardMessage}. A message never contains a value taken from the request.
 */
public final class LedgerException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int status;
    private final String code;

    /**
     * Creates a failure.
     *
     * @param status  the HTTP status
     * @param code    the contract error code
     * @param message the human readable message (free text, never a request value)
     */
    public LedgerException(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    /**
     * Returns the HTTP status.
     *
     * @return the status
     */
    public int status() {
        return status;
    }

    /**
     * Returns the contract error code.
     *
     * @return the code
     */
    public String code() {
        return code;
    }

    /**
     * 400 {@code invalid_request}: a request shape problem.
     *
     * @param detail what is wrong, without echoing a value
     * @return the exception
     */
    public static LedgerException invalidRequest(String detail) {
        return new LedgerException(400, "invalid_request", detail);
    }

    /**
     * 415 {@code unsupported_media_type}: the body is not JSON in UTF-8.
     *
     * @return the exception
     */
    public static LedgerException unsupportedMediaType() {
        return new LedgerException(415, "unsupported_media_type", "the request body must be application/json in UTF-8");
    }

    /**
     * 422 {@code invalid_points}: points outside 1..1000000.
     *
     * @return the exception
     */
    public static LedgerException invalidPoints() {
        return new LedgerException(422, "invalid_points", "points must be between 1 and 1000000");
    }

    /**
     * 422 {@code insufficient_points}: a redeem larger than the balance.
     *
     * @return the exception
     */
    public static LedgerException insufficientPoints() {
        return new LedgerException(422, "insufficient_points", "the balance is lower than the points to redeem");
    }

    /**
     * 404 {@code member_not_found}: the member has no transactions.
     *
     * @return the exception
     */
    public static LedgerException memberNotFound() {
        return new LedgerException(404, "member_not_found", "no such member");
    }

    /**
     * 404 {@code version_not_found}: the member has no transaction with that version.
     *
     * @return the exception
     */
    public static LedgerException versionNotFound() {
        return new LedgerException(404, "version_not_found", "no such version");
    }

    /**
     * 501 {@code not_supported}: the baseline cannot answer a past balance (BASELINE FLAW: no time travel).
     *
     * @return the exception
     */
    public static LedgerException notSupported() {
        return new LedgerException(501, "not_supported", "the CRUD ledger keeps no past balances");
    }
}
`````

## `apps/crud/src/main/java/com/senior/coinledger/crud/LedgerRepository.java`

`````java
package com.senior.coinledger.crud;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Repository;

/**
 * Role: the in-memory store of the CRUD baseline: a map from member id to its mutable {@link MemberAccount} and the global
 * counter of transaction ids ({@code TX-000001}, restarted by {@link #reset()}). Memory only: nothing survives a restart.
 *
 * <p>BASELINE FLAW: the store hands out the live mutable account objects; the only protection is the per-account
 * {@code synchronized} block in {@link LedgerService}.
 */
@Repository
public class LedgerRepository {

    private final Map<String, MemberAccount> accounts = new ConcurrentHashMap<>();
    private final AtomicLong transactionCounter = new AtomicLong();

    /**
     * Finds an account.
     *
     * @param memberId the member id
     * @return the live account, or null when the member has no transactions yet
     */
    public MemberAccount find(String memberId) {
        return accounts.get(memberId);
    }

    /**
     * Finds an account or creates an empty one (the first earn creates the member).
     *
     * @param memberId the member id
     * @return the live account
     */
    public MemberAccount findOrCreate(String memberId) {
        return accounts.computeIfAbsent(memberId, MemberAccount::new);
    }

    /**
     * Returns every member id (unsorted).
     *
     * @return a copy of the ids
     */
    public List<String> memberIds() {
        return new ArrayList<>(accounts.keySet());
    }

    /**
     * Returns every account (unsorted).
     *
     * @return a copy of the list of live accounts
     */
    public List<MemberAccount> allAccounts() {
        return new ArrayList<>(accounts.values());
    }

    /**
     * Takes the next transaction id.
     *
     * @return {@code TX-} plus six digits from the global counter
     */
    public String nextTransactionId() {
        return String.format(Locale.ROOT, "TX-%06d", transactionCounter.incrementAndGet());
    }

    /** Clears every account and restarts the transaction counter (lab reset). */
    public void reset() {
        accounts.clear();
        transactionCounter.set(0);
    }
}
`````

## `apps/crud/src/main/java/com/senior/coinledger/crud/LedgerService.java`

`````java
package com.senior.coinledger.crud;

import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Role: the whole business logic of the CRUD baseline: earn, redeem and the queries over one mutable balance and one mutable
 * transaction list per member. Failures are {@link LedgerException} (status and contract code included).
 *
 * <p>Order of checks (the shared contract, the ones that exist in the baseline): points outside 1..1000000 (422), redeem for a
 * member without transactions (404), the domain rule (redeem larger than the balance, 422). The web layer has already judged
 * the request shape and media type.
 *
 * <p>BASELINE FLAWS pinned here (see {@code CrudFlawTest}; never "fix" them):
 * <ol>
 *   <li>NO IDEMPOTENCY: {@code commandId} is validated by the web layer and ignored here; the same command twice earns twice.</li>
 *   <li>NO VERSION CHECK: {@code expectedVersion} is validated by the web layer and ignored here.</li>
 *   <li>MUTABLE HISTORY: {@link #editTransaction} rewrites a row without touching the balance; {@link #consistency} can
 *       expose the drift but cannot say which side is right.</li>
 *   <li>NO TIME TRAVEL: only the present is stored; the controller answers 501 for a past balance.</li>
 *   <li>The balance is updated in place under a per-member {@code synchronized} block, so in memory there is NO lost
 *       update; the weakness is the missing history and idempotency, not a data race.</li>
 * </ol>
 */
@Service
public class LedgerService {

    /** Smallest points value of a command. */
    public static final int MIN_POINTS = 1;

    /** Largest points value of a command. */
    public static final int MAX_POINTS = 1_000_000;

    /** Reason used when a command carries none. */
    public static final String DEFAULT_REASON = "UNSPECIFIED";

    private static final Pattern MEMBER_ID = Pattern.compile("M[0-9]{1,6}");
    private static final Pattern COMMAND_ID = Pattern.compile("[A-Za-z0-9_-]{1,64}");
    private static final Pattern REASON = Pattern.compile("[A-Za-z0-9 _.-]{1,40}");

    /** Sorts member ids by their numeric part, then by text (ids that match the regex only). */
    private static final Comparator<String> MEMBER_ORDER = Comparator
            .comparingLong((String id) -> Long.parseLong(id.substring(1)))
            .thenComparing(Comparator.naturalOrder());

    /**
     * Answer of a successful earn or redeem.
     *
     * @param memberId      the member
     * @param transactionId the transaction id ({@code TX-000001}), sent as {@code eventId} by the baseline
     * @param version       the number of rows after this one
     * @param type          {@code PointsEarned} or {@code PointsRedeemed}
     * @param points        the points of the command
     * @param balance       the balance after the command
     */
    public record Receipt(String memberId, String transactionId, int version, String type, long points, long balance) {
    }

    /**
     * The balance row of a member.
     *
     * @param memberId the member
     * @param balance  the stored balance
     * @param version  the number of transaction rows
     */
    public record WalletView(String memberId, long balance, int version) {
    }

    /**
     * One history row as read now.
     *
     * @param version       position in the list, from 1
     * @param transactionId the transaction id
     * @param type          {@code PointsEarned} or {@code PointsRedeemed}
     * @param points        the points as currently stored (may have been rewritten)
     * @param reason        the reason text
     * @param recordedAt    the UTC timestamp text
     * @param balanceAfter  the balance copy taken when the row was written
     */
    public record HistoryRow(int version, String transactionId, String type, long points, String reason,
                             String recordedAt, long balanceAfter) {
    }

    /**
     * Answer of the lab edit.
     *
     * @param memberId the member
     * @param version  the edited row
     * @param points   the new points of the row
     */
    public record EditResult(String memberId, int version, long points) {
    }

    /**
     * The consistency check of the lab.
     *
     * @param consistent true when no member has a violation
     * @param violations one text per member whose balance differs from the signed sum of its rows
     */
    public record Consistency(boolean consistent, List<String> violations) {
    }

    private final LedgerRepository repository;
    private final Clock clock;

    /**
     * Creates the service with the system clock (the Spring constructor).
     *
     * @param repository the store
     */
    @Autowired
    public LedgerService(LedgerRepository repository) {
        this(repository, Clock.systemUTC());
    }

    /**
     * Creates the service with an explicit clock (plain tests use a fixed one).
     *
     * @param repository the store
     * @param clock      the time source for {@code recordedAt}
     */
    public LedgerService(LedgerRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    /**
     * Tells whether a text is a member id ({@code M} and one to six digits).
     *
     * @param value the candidate, may be null
     * @return true when valid
     */
    public static boolean validMemberId(String value) {
        return value != null && MEMBER_ID.matcher(value).matches();
    }

    /**
     * Tells whether a text is a command id (1..64 letters, digits, underscore or hyphen).
     *
     * @param value the candidate, may be null
     * @return true when valid
     */
    public static boolean validCommandId(String value) {
        return value != null && COMMAND_ID.matcher(value).matches();
    }

    /**
     * Tells whether a text is a reason (1..40 letters, digits, space, underscore, dot or hyphen).
     *
     * @param value the candidate, may be null
     * @return true when valid
     */
    public static boolean validReason(String value) {
        return value != null && REASON.matcher(value).matches();
    }

    /**
     * Adds points to a member (the first earn creates the member).
     *
     * <p>BASELINE FLAW: {@code commandId} and {@code expectedVersion} are accepted and ignored.
     *
     * @param memberId        a valid member id
     * @param commandId       a valid command id (ignored: no idempotency)
     * @param points          the points, checked against 1..1000000
     * @param reason          a valid reason or null for {@link #DEFAULT_REASON}
     * @param expectedVersion the version the client believes (ignored: no version check), may be null
     * @return the receipt
     * @throws LedgerException 422 {@code invalid_points}
     */
    public Receipt earn(String memberId, String commandId, long points, String reason, Integer expectedVersion) {
        requirePointsInRange(points);
        MemberAccount account = repository.findOrCreate(memberId);
        synchronized (account) {
            return append(account, TransactionRecord.EARNED, points, reason);
        }
    }

    /**
     * Removes points from a member.
     *
     * <p>BASELINE FLAW: {@code commandId} and {@code expectedVersion} are accepted and ignored.
     *
     * @param memberId        a valid member id
     * @param commandId       a valid command id (ignored: no idempotency)
     * @param points          the points, checked against 1..1000000
     * @param reason          a valid reason or null for {@link #DEFAULT_REASON}
     * @param expectedVersion the version the client believes (ignored: no version check), may be null
     * @return the receipt
     * @throws LedgerException 422 {@code invalid_points}, 404 {@code member_not_found}, 422 {@code insufficient_points}
     */
    public Receipt redeem(String memberId, String commandId, long points, String reason, Integer expectedVersion) {
        requirePointsInRange(points);
        MemberAccount account = repository.find(memberId);
        if (account == null) {
            throw LedgerException.memberNotFound();
        }
        synchronized (account) {
            requireTransactions(account);
            if (points > account.balance()) {
                throw LedgerException.insufficientPoints();
            }
            return append(account, TransactionRecord.REDEEMED, points, reason);
        }
    }

    /**
     * Lists the members that have at least one transaction.
     *
     * @return the ids sorted by numeric part, then by text
     */
    public List<String> members() {
        List<String> ids = new ArrayList<>();
        for (MemberAccount account : repository.allAccounts()) {
            synchronized (account) {
                if (account.version() > 0) {
                    ids.add(account.memberId());
                }
            }
        }
        ids.sort(MEMBER_ORDER);
        return ids;
    }

    /**
     * Reads the balance row (this is the strongest and only read the baseline has).
     *
     * @param memberId any text (an id that does not match the pattern is a member that does not exist)
     * @return the balance and the number of rows
     * @throws LedgerException 404 {@code member_not_found}
     */
    public WalletView wallet(String memberId) {
        MemberAccount account = existing(memberId);
        synchronized (account) {
            requireTransactions(account);
            return new WalletView(account.memberId(), account.balance(), account.version());
        }
    }

    /**
     * Reads the transaction rows as they are now (including any rewritten row).
     *
     * @param memberId any text
     * @return the rows ordered by version
     * @throws LedgerException 404 {@code member_not_found}
     */
    public List<HistoryRow> history(String memberId) {
        MemberAccount account = existing(memberId);
        synchronized (account) {
            requireTransactions(account);
            List<HistoryRow> rows = new ArrayList<>();
            for (TransactionRecord row : account.transactions()) {
                rows.add(new HistoryRow(row.version(), row.transactionId(), row.type(), row.points(), row.reason(),
                        row.recordedAt(), row.balanceAfter()));
            }
            return rows;
        }
    }

    /**
     * Lab only: rewrites the points of one history row WITHOUT touching the balance (what "fix it in the database" does).
     *
     * <p>BASELINE FLAW (mutable history): afterwards the rows no longer add up to the balance and nothing records which of
     * the two is right.
     *
     * @param memberId any text
     * @param version  the 1-based row to rewrite
     * @param points   the new points, checked against 1..1000000
     * @return the edit
     * @throws LedgerException 404 {@code member_not_found}, 404 {@code version_not_found}, 422 {@code invalid_points}
     */
    public EditResult editTransaction(String memberId, int version, long points) {
        MemberAccount account = existing(memberId);
        synchronized (account) {
            requireTransactions(account);
            if (version < 1 || version > account.version()) {
                throw LedgerException.versionNotFound();
            }
            requirePointsInRange(points);
            account.transactions().get(version - 1).setPoints(points);
            return new EditResult(account.memberId(), version, points);
        }
    }

    /**
     * Lab only: compares every balance with the signed sum of its rows (earned plus, redeemed minus).
     *
     * @return {@code consistent} and one violation text per drifting member, ordered by member
     */
    public Consistency consistency() {
        List<MemberAccount> accounts = repository.allAccounts();
        accounts.sort(Comparator.comparing(MemberAccount::memberId, MEMBER_ORDER));
        List<String> violations = new ArrayList<>();
        for (MemberAccount account : accounts) {
            synchronized (account) {
                long sum = 0;
                for (TransactionRecord row : account.transactions()) {
                    sum += row.signedPoints();
                }
                if (sum != account.balance()) {
                    violations.add("member " + account.memberId() + ": balance " + account.balance()
                            + " differs from the signed sum of its history rows " + sum);
                }
            }
        }
        return new Consistency(violations.isEmpty(), violations);
    }

    /** Lab only: clears every member and restarts the transaction counter. */
    public void reset() {
        repository.reset();
    }

    private MemberAccount existing(String memberId) {
        MemberAccount account = validMemberId(memberId) ? repository.find(memberId) : null;
        if (account == null) {
            throw LedgerException.memberNotFound();
        }
        return account;
    }

    /** An account created by a concurrent first earn that has not written its row yet does not exist for readers. */
    private static void requireTransactions(MemberAccount account) {
        if (account.version() == 0) {
            throw LedgerException.memberNotFound();
        }
    }

    private static void requirePointsInRange(long points) {
        if (points < MIN_POINTS || points > MAX_POINTS) {
            throw LedgerException.invalidPoints();
        }
    }

    /** Caller holds the monitor of the account. */
    private Receipt append(MemberAccount account, String type, long points, String reason) {
        long signed = TransactionRecord.EARNED.equals(type) ? points : -points;
        // BASELINE FLAW: the balance is changed in place (balance = balance + points); the old value is gone for ever.
        account.addToBalance(signed);
        int version = account.version() + 1;
        TransactionRecord row = new TransactionRecord(repository.nextTransactionId(), version, type, points,
                reason == null ? DEFAULT_REASON : reason, timestamp(), account.balance());
        account.transactions().add(row);
        return new Receipt(account.memberId(), row.transactionId(), version, type, points, account.balance());
    }

    private String timestamp() {
        return DateTimeFormatter.ISO_INSTANT.format(clock.instant().truncatedTo(ChronoUnit.SECONDS));
    }
}
`````

## `apps/crud/src/main/java/com/senior/coinledger/crud/MemberAccount.java`

`````java
package com.senior.coinledger.crud;

import java.util.ArrayList;
import java.util.List;

/**
 * Role: the mutable account of one member in the CRUD baseline: ONE balance that is updated in place and ONE list of
 * {@link TransactionRecord} rows. This is the classic "current state" model: only the present is stored.
 *
 * <p>BASELINE FLAW: the balance is {@code balance = balance + points} in place and the transaction list is an ordinary mutable
 * list; the two are kept in step only by {@link LedgerService}. Nothing can answer "what was the balance at version 1" and
 * nothing proves that the rows add up to the balance. Callers must hold the monitor of the account
 * ({@code synchronized (account)}) around every read or write: that per-member lock is why this in-memory baseline has no
 * lost update (a database CRUD ledger without a lock or a version column would).
 */
public final class MemberAccount {

    private final String memberId;
    private long balance;
    private final List<TransactionRecord> transactions = new ArrayList<>();

    /**
     * Creates an empty account.
     *
     * @param memberId the member id
     */
    public MemberAccount(String memberId) {
        this.memberId = memberId;
    }

    /**
     * Returns the member id.
     *
     * @return the id
     */
    public String memberId() {
        return memberId;
    }

    /**
     * Returns the current balance.
     *
     * @return the balance
     */
    public long balance() {
        return balance;
    }

    /**
     * Updates the balance in place (BASELINE FLAW: the previous value is gone).
     *
     * @param delta the signed change
     */
    public void addToBalance(long delta) {
        balance = balance + delta;
    }

    /**
     * Returns the LIVE mutable list of rows (BASELINE FLAW: no copy, no immutability).
     *
     * @return the rows in version order
     */
    public List<TransactionRecord> transactions() {
        return transactions;
    }

    /**
     * Returns the version of the account: the number of rows.
     *
     * @return the row count
     */
    public int version() {
        return transactions.size();
    }
}
`````

## `apps/crud/src/main/java/com/senior/coinledger/crud/TransactionRecord.java`

`````java
package com.senior.coinledger.crud;

/**
 * Role: one row of a member's transaction list in the CRUD baseline (mutable entity).
 *
 * <p>BASELINE FLAW (mutable history): {@link #setPoints} rewrites the row in place. Nothing links the row to the member's
 * balance except the code path that wrote it, so a rewritten row and the balance silently disagree and nothing records which
 * of the two is right. The event-sourced app stores immutable events instead. {@code balanceAfter} is a copy taken at write
 * time and is not recomputed either.
 */
public final class TransactionRecord {

    /** Type text of an earn row (the same text the event-sourced app uses for its event type). */
    public static final String EARNED = "PointsEarned";

    /** Type text of a redeem row. */
    public static final String REDEEMED = "PointsRedeemed";

    private final String transactionId;
    private final int version;
    private final String type;
    private long points;
    private final String reason;
    private final String recordedAt;
    private final long balanceAfter;

    /**
     * Creates a row.
     *
     * @param transactionId the id {@code TX-} plus six digits from the global counter
     * @param version       the 1-based position in the member's list
     * @param type          {@link #EARNED} or {@link #REDEEMED}
     * @param points        the points of the row (mutable afterwards)
     * @param reason        the reason text
     * @param recordedAt    the UTC ISO-8601 timestamp text
     * @param balanceAfter  the balance after this row at the time it was written
     */
    public TransactionRecord(String transactionId, int version, String type, long points, String reason,
                             String recordedAt, long balanceAfter) {
        this.transactionId = transactionId;
        this.version = version;
        this.type = type;
        this.points = points;
        this.reason = reason;
        this.recordedAt = recordedAt;
        this.balanceAfter = balanceAfter;
    }

    /**
     * Returns the transaction id.
     *
     * @return {@code TX-000001} style id
     */
    public String transactionId() {
        return transactionId;
    }

    /**
     * Returns the version (position in the member's list, from 1).
     *
     * @return the version
     */
    public int version() {
        return version;
    }

    /**
     * Returns the type text.
     *
     * @return {@link #EARNED} or {@link #REDEEMED}
     */
    public String type() {
        return type;
    }

    /**
     * Returns the current points of the row (they may have been rewritten).
     *
     * @return the points
     */
    public long points() {
        return points;
    }

    /**
     * Rewrites the points of the row. BASELINE FLAW: the balance is NOT touched.
     *
     * @param points the new points
     */
    public void setPoints(long points) {
        this.points = points;
    }

    /**
     * Returns the reason text.
     *
     * @return the reason
     */
    public String reason() {
        return reason;
    }

    /**
     * Returns the timestamp text.
     *
     * @return UTC ISO-8601 with seconds
     */
    public String recordedAt() {
        return recordedAt;
    }

    /**
     * Returns the balance after the row as it was when the row was written.
     *
     * @return the stored balance copy
     */
    public long balanceAfter() {
        return balanceAfter;
    }

    /**
     * Returns the signed effect of the row on a balance.
     *
     * @return plus the points for an earn row, minus for a redeem row
     */
    public long signedPoints() {
        return EARNED.equals(type) ? points : -points;
    }
}
`````

## `apps/crud/src/main/java/com/senior/coinledger/crud/config/CrudProperties.java`

`````java
package com.senior.coinledger.crud.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Role: typed view of the {@code coinledger.*} properties of the CRUD baseline (only the lab flag exists). The default lives in
 * {@code application.properties} ({@code false}); the nested record only describes the shape. Registered by
 * {@code @ConfigurationPropertiesScan} on the application class.
 *
 * @param lab the lab block ({@code coinledger.lab.*})
 */
@ConfigurationProperties("coinledger")
public record CrudProperties(Lab lab) {

    /**
     * Lab settings.
     *
     * @param enabled true exposes {@code /lab/**} (loopback Host and the {@code X-CoinLedger-Lab} header required)
     */
    public record Lab(boolean enabled) {
    }

    /**
     * Tells whether the lab endpoints are on.
     *
     * @return false when the lab block is absent (the secure default)
     */
    public boolean labEnabled() {
        return lab != null && lab.enabled();
    }
}
`````

## `apps/crud/src/main/java/com/senior/coinledger/crud/config/StartupChecks.java`

`````java
package com.senior.coinledger.crud.config;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Role: configuration safety of the CRUD baseline: refuses to start with an unsafe address. The only rule:
 * {@code server.address} must be exactly {@code 127.0.0.1} (a local lab, nothing here is meant for the network; a missing value
 * would bind every interface and is refused too). The message names the PROPERTY, never a value. The rule is the static
 * {@link #check} method, which needs no Spring and is tested with plain JUnit. An {@link InitializingBean} is enough here: the
 * baseline has no bean whose failure could hide the refusal (the event-sourced app uses a {@code BeanFactoryPostProcessor}
 * because it does).
 */
@Component
public class StartupChecks implements InitializingBean {

    private final Environment environment;

    /**
     * Creates the check.
     *
     * @param environment used to read {@code server.address}
     */
    public StartupChecks(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void afterPropertiesSet() {
        check(environment.getProperty("server.address"));
    }

    /**
     * Runs the rule.
     *
     * @param serverAddress the value of {@code server.address}, may be null
     * @throws IllegalStateException with a message that names the property and never a value
     */
    public static void check(String serverAddress) {
        if (!"127.0.0.1".equals(serverAddress)) {
            throw new IllegalStateException("server.address must be 127.0.0.1: the CoinLedger baseline is a local lab");
        }
    }
}
`````

## `apps/crud/src/main/java/com/senior/coinledger/crud/web/ApiExceptionHandler.java`

`````java
package com.senior.coinledger.crud.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.senior.coinledger.crud.LedgerException;

/**
 * Role: the ONE place that turns every failure into the contract error body
 * {@code {"status":..,"error":"..","message":".."}}.
 * <ul>
 *   <li>{@link LedgerException}: carries its own status and code;</li>
 *   <li>framework problems (through {@link ResponseEntityExceptionHandler}): 400 {@code invalid_request}, 404
 *       {@code not_found} (also every unmapped path, and therefore every {@code /lab/**} path the baseline does not have),
 *       405 {@code method_not_allowed}, 415 {@code unsupported_media_type}, any 5xx {@code internal_error};</li>
 *   <li>everything else: 500 {@code internal_error} with a generic message; the details go to the server log only, never an
 *       exception class or a stack to the client.</li>
 * </ul>
 * The body is written as a JSON String, so it does not depend on message converter selection.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /**
     * Maps a framework status to the status the client sees.
     *
     * @param frameworkStatus the status the framework chose
     * @return 500 for any 5xx, otherwise the same status
     */
    static int clientStatusFor(int frameworkStatus) {
        return frameworkStatus >= 500 ? 500 : frameworkStatus;
    }

    /**
     * Maps a framework status to the contract error code.
     *
     * @param frameworkStatus the status the framework chose
     * @return the code
     */
    static String codeFor(int frameworkStatus) {
        if (frameworkStatus >= 500) {
            return "internal_error";
        }
        return switch (frameworkStatus) {
            case 404 -> "not_found";
            case 405 -> "method_not_allowed";
            case 415 -> "unsupported_media_type";
            default -> ApiJson.INVALID_REQUEST;
        };
    }

    /**
     * Builds the contract body of a framework failure.
     *
     * @param frameworkStatus the status the framework chose
     * @return the JSON text
     */
    static String frameworkBody(int frameworkStatus) {
        String code = codeFor(frameworkStatus);
        return ApiJson.error(clientStatusFor(frameworkStatus), code, ApiJson.standardMessage(code));
    }

    /**
     * Business and request-shape failures.
     *
     * @param e the exception
     * @return the response
     */
    @ExceptionHandler(LedgerException.class)
    ResponseEntity<String> handleLedger(LedgerException e) {
        return json(e.status(), ApiJson.error(e.status(), e.code(), e.getMessage()));
    }

    /**
     * Last resort: no stack trace, class name or message reaches the client.
     *
     * @param e the exception
     * @return 500 internal_error
     */
    @ExceptionHandler(Exception.class)
    ResponseEntity<String> handleUnexpected(Exception e) {
        LOG.error("unexpected error", e);
        return json(500, frameworkBody(500));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        int status = statusCode.value();
        if (status >= 500) {
            LOG.error("framework error {}", status, ex);
        }
        // keep protocol headers such as Allow on a 405; the body is always the contract JSON
        HttpHeaders copy = new HttpHeaders();
        if (headers != null) {
            copy.putAll(headers);
        }
        copy.setContentType(MediaType.APPLICATION_JSON);
        return new ResponseEntity<>(frameworkBody(status), copy, HttpStatusCode.valueOf(clientStatusFor(status)));
    }

    private static ResponseEntity<String> json(int status, String body) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(body);
    }
}
`````

## `apps/crud/src/main/java/com/senior/coinledger/crud/web/ApiJson.java`

`````java
package com.senior.coinledger.crud.web;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.senior.coinledger.crud.LedgerException;
import com.senior.coinledger.crud.LedgerService;

import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Role: the ONE strict JSON helper of the CRUD baseline (reading and writing), free of any Spring type so it is tested with
 * plain JUnit.
 * <ul>
 *   <li>Writing: {@link LinkedHashMap} keeps insertion order (Jackson 3 sorts alphabetically by default, which is switched
 *       off). Controllers answer with {@code ResponseEntity<String>} built from {@link #write}.</li>
 *   <li>Reading: the body is parsed into a tree by a strict mapper (duplicate names and trailing tokens are errors) and
 *       every type is checked from the tree, never by Spring's message converter. Every shape violation is a
 *       {@link LedgerException} 400 {@code invalid_request}; parser messages (which may quote the body) are never returned.</li>
 * </ul>
 */
public final class ApiJson {

    /** Largest accepted request body in bytes. */
    public static final int MAX_BODY_BYTES = 16 * 1024;

    /** The error code of every request-shape problem. */
    public static final String INVALID_REQUEST = "invalid_request";

    private static final Set<String> COMMAND_FIELDS = Set.of("commandId", "points", "reason", "expectedVersion");

    private static final JsonMapper MAPPER = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
            .build();

    private ApiJson() {
    }

    /**
     * The shape-checked content of an earn or redeem request.
     *
     * @param commandId       the command id (matches its pattern)
     * @param points          the points as sent (the range is the service's business)
     * @param reason          the reason (matches its pattern) or null when absent
     * @param expectedVersion the expected version (&gt;= 0) or null when absent
     */
    public record CommandBody(String commandId, long points, String reason, Integer expectedVersion) {
    }

    /**
     * Writes a value as JSON text, properties in insertion order.
     *
     * @param value a map, a list or a scalar
     * @return the JSON text
     */
    public static String write(Object value) {
        return MAPPER.writeValueAsString(value);
    }

    /**
     * Builds the contract error body {@code {"status":..,"error":"..","message":".."}} (these three fields, this order).
     *
     * @param status  the HTTP status repeated in the body
     * @param code    the stable error code
     * @param message the message; a null message is replaced by the standard text of the code
     * @return the JSON text
     */
    public static String error(int status, String code, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", status);
        body.put("error", code);
        body.put("message", message == null ? standardMessage(code) : message);
        return write(body);
    }

    /**
     * The one place that owns the message text of the generic error codes.
     *
     * @param code an error code
     * @return its standard message, or a neutral text for a code without one
     */
    public static String standardMessage(String code) {
        return switch (code) {
            case "not_found" -> "no such resource";
            case "method_not_allowed" -> "the method is not allowed for this resource";
            case "unsupported_media_type" -> "the request body must be application/json in UTF-8";
            case INVALID_REQUEST -> "the request is not valid";
            case "internal_error" -> "the server could not process the request";
            case "forbidden_host" -> "the Host header must be 127.0.0.1:<port> or localhost:<port>";
            case "lab_header_required" -> "POST to /lab needs the header X-CoinLedger-Lab: 1";
            default -> "the request failed";
        };
    }

    /**
     * Parses a request body that must be exactly one JSON object.
     *
     * @param body the body text
     * @return the root object node
     * @throws LedgerException 400 {@code invalid_request} for an empty body, malformed JSON, a duplicate property, trailing
     *                         tokens or a root that is not an object
     */
    public static JsonNode parseObject(String body) {
        if (body == null || body.isBlank()) {
            throw invalid("the request body must be a JSON object");
        }
        JsonNode root;
        try {
            root = MAPPER.readTree(body);
        } catch (JacksonException e) {
            throw invalid("the request body is not valid JSON");
        }
        if (root == null || !root.isObject()) {
            throw invalid("the request body must be a JSON object");
        }
        return root;
    }

    /**
     * Parses raw request bytes: at most {@link #MAX_BODY_BYTES}, strict UTF-8, then {@link #parseObject(String)}.
     *
     * @param body the raw body
     * @return the root object node
     * @throws LedgerException 400 {@code invalid_request} as above, also for malformed UTF-8 or an oversize body
     */
    public static JsonNode parseObject(byte[] body) {
        if (body == null || body.length == 0 || body.length > MAX_BODY_BYTES) {
            throw invalid("the request body must be a JSON object of reasonable size");
        }
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(body))
                    .toString();
        } catch (CharacterCodingException e) {
            throw invalid("the request body is not valid UTF-8");
        }
        return parseObject(text);
    }

    /**
     * Reads a request body from a stream, at most {@link #MAX_BODY_BYTES} plus one byte.
     *
     * @param in the request stream
     * @return the bytes (never more than {@code MAX_BODY_BYTES + 1}; {@link #parseObject(byte[])} refuses the extra byte)
     * @throws IOException when the stream fails
     */
    public static byte[] readLimited(InputStream in) throws IOException {
        return in.readNBytes(MAX_BODY_BYTES + 1);
    }

    /**
     * Parses and shape-checks an earn or redeem body: an object with only the properties {@code commandId} (string,
     * pattern), {@code points} (integral number that fits a long), {@code reason} (optional string, pattern) and
     * {@code expectedVersion} (optional integral number, 0..int range).
     *
     * @param body the raw body
     * @return the checked content
     * @throws LedgerException 400 {@code invalid_request} for every shape violation
     */
    public static CommandBody parseCommand(byte[] body) {
        JsonNode root = parseObject(body);
        for (String name : root.propertyNames()) {
            if (!COMMAND_FIELDS.contains(name)) {
                throw invalid("unknown property");
            }
        }
        String commandId = requiredText(root, "commandId");
        if (!LedgerService.validCommandId(commandId)) {
            throw invalid("property 'commandId' does not match its pattern");
        }
        JsonNode pointsNode = root.get("points");
        if (pointsNode == null || !pointsNode.isIntegralNumber() || !pointsNode.canConvertToLong()) {
            throw invalid("property 'points' must be an integer");
        }
        String reason = null;
        if (root.has("reason")) {
            reason = requiredText(root, "reason");
            if (!LedgerService.validReason(reason)) {
                throw invalid("property 'reason' does not match its pattern");
            }
        }
        Integer expectedVersion = null;
        if (root.has("expectedVersion")) {
            JsonNode versionNode = root.get("expectedVersion");
            if (!versionNode.isIntegralNumber() || !versionNode.canConvertToInt() || versionNode.intValue() < 0) {
                throw invalid("property 'expectedVersion' must be an integer of 0 or more");
            }
            expectedVersion = versionNode.intValue();
        }
        return new CommandBody(commandId, pointsNode.longValue(), reason, expectedVersion);
    }

    /**
     * Judges a {@code Content-Type} header: {@code application/json}, and a charset parameter only if it is UTF-8.
     *
     * @param contentType the raw header, may be null
     * @return true when acceptable
     */
    public static boolean isJsonUtf8(String contentType) {
        if (contentType == null) {
            return false;
        }
        String[] parts = contentType.split(";", -1);
        if (!"application/json".equalsIgnoreCase(parts[0].strip())) {
            return false;
        }
        for (int i = 1; i < parts.length; i++) {
            String parameter = parts[i].strip();
            int equals = parameter.indexOf('=');
            if (equals < 0) {
                continue;
            }
            String name = parameter.substring(0, equals).strip().toLowerCase(Locale.ROOT);
            if ("charset".equals(name)) {
                String value = parameter.substring(equals + 1).strip();
                if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
                    value = value.substring(1, value.length() - 1);
                }
                if (!"utf-8".equalsIgnoreCase(value)) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Requires a JSON UTF-8 {@code Content-Type} (the first check of every command).
     *
     * @param contentType the raw header, may be null
     * @throws LedgerException 415 {@code unsupported_media_type}
     */
    public static void requireJsonUtf8(String contentType) {
        if (!isJsonUtf8(contentType)) {
            throw LedgerException.unsupportedMediaType();
        }
    }

    private static String requiredText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isString()) {
            throw invalid("property '" + field + "' must be a string");
        }
        return value.stringValue();
    }

    private static LedgerException invalid(String detail) {
        return LedgerException.invalidRequest(detail);
    }
}
`````

## `apps/crud/src/main/java/com/senior/coinledger/crud/web/LabController.java`

`````java
package com.senior.coinledger.crud.web;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.coinledger.crud.LedgerException;
import com.senior.coinledger.crud.LedgerService;

/**
 * Role: the {@code /lab/**} endpoints of the CRUD baseline: {@code POST /lab/reset}, {@code GET /lab/info},
 * {@code POST /lab/edit-transaction}, {@code GET /lab/consistency}. Every request has already passed
 * {@link LabGuardFilter}, which also answers 404 for the whole {@code /lab/**} tree while the flag is off.
 *
 * <p>There is deliberately NO {@code /lab/events}, {@code /lab/projection/**}, {@code /lab/snapshot/**},
 * {@code /lab/append-legacy} or {@code /lab/reconcile}: the baseline has no events, no read model and no snapshots, so those
 * paths are unmapped and answer 404 {@code not_found}.
 *
 * <p>BASELINE FLAW (mutable history): {@code edit-transaction} is what "fix it in the database" does in a CRUD ledger: it
 * rewrites a history row and leaves the balance alone. {@code consistency} exposes the drift but cannot tell which side is
 * right.
 */
@RestController
@RequestMapping("/lab")
public class LabController {

    private static final Pattern VERSION = Pattern.compile("[0-9]{1,9}");
    private static final Pattern POINTS = Pattern.compile("-?[0-9]{1,18}");

    private final LedgerService service;

    /**
     * Creates the controller.
     *
     * @param service the ledger service
     */
    public LabController(LedgerService service) {
        this.service = service;
    }

    /**
     * Clears every member and restarts the transaction counter.
     *
     * @return 200 {@code {"status":"reset"}}
     */
    @PostMapping("/reset")
    public ResponseEntity<String> reset() {
        service.reset();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "reset");
        return json(body);
    }

    /**
     * Describes the running application in the shape of the shared lab info.
     *
     * @return 200 with application {@code crud} and the event-sourcing fields at their "none" values
     */
    @GetMapping("/info")
    public ResponseEntity<String> info() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("application", "crud");
        body.put("storage", "memory");
        body.put("projectionMode", "none");
        body.put("projectionPaused", false);
        body.put("snapshotEvery", 0);
        body.put("schemaVersion", 0);
        body.put("labEnabled", true);
        return json(body);
    }

    /**
     * Rewrites the points of one history row without touching the balance.
     *
     * @param member  member id
     * @param version 1-based row
     * @param points  new points
     * @return 200 {@code {"memberId","version","points"}}; 400 invalid_request for a missing or malformed parameter, 404
     *         member_not_found, 404 version_not_found, 422 invalid_points
     */
    @PostMapping("/edit-transaction")
    public ResponseEntity<String> editTransaction(
            @RequestParam(name = "member", required = false) String member,
            @RequestParam(name = "version", required = false) String version,
            @RequestParam(name = "points", required = false) String points) {
        if (!LedgerService.validMemberId(member)) {
            throw LedgerException.invalidRequest("parameter 'member' must be a member id");
        }
        if (version == null || !VERSION.matcher(version).matches()) {
            throw LedgerException.invalidRequest("parameter 'version' must be a non-negative integer");
        }
        if (points == null || !POINTS.matcher(points).matches()) {
            throw LedgerException.invalidRequest("parameter 'points' must be an integer");
        }
        // BASELINE FLAW (mutable history): the row changes, the balance does not.
        LedgerService.EditResult edit = service.editTransaction(member, Integer.parseInt(version),
                Long.parseLong(points));
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("memberId", edit.memberId());
        body.put("version", edit.version());
        body.put("points", edit.points());
        return json(body);
    }

    /**
     * The consistency check: balance against the signed sum of the history rows, per member.
     *
     * @return 200 {@code {"consistent":true|false,"violations":[...]}}
     */
    @GetMapping("/consistency")
    public ResponseEntity<String> consistency() {
        LedgerService.Consistency report = service.consistency();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("consistent", report.consistent());
        body.put("violations", report.violations());
        return json(body);
    }

    private static ResponseEntity<String> json(Object body) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(ApiJson.write(body));
    }
}
`````

## `apps/crud/src/main/java/com/senior/coinledger/crud/web/LabGuard.java`

`````java
package com.senior.coinledger.crud.web;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

/**
 * Role: the decision logic of the LAB GUARD as plain static methods (no servlet type), so every rule is tested with plain
 * JUnit; {@link LabGuardFilter} only reads the request and calls {@link #check}.
 *
 * <p>Why it exists: a token-less loopback lab can still be reached by a browser through a simple cross-origin POST or a
 * DNS-rebinding page. Two cheap checks raise the bar: the {@code Host} header must be {@code 127.0.0.1:<port>} or
 * {@code localhost:<port>} (a rebound name carries another host), and every POST must carry {@code X-CoinLedger-Lab: 1} (a
 * custom header forces a CORS preflight, which no endpoint answers). It is not authentication. The order of the checks is part
 * of the contract: flag off (404) first, then host (403), then header (400).
 */
public final class LabGuard {

    /** The custom header every lab POST must carry. */
    public static final String HEADER = "X-CoinLedger-Lab";

    /** The only accepted value of {@link #HEADER}. */
    public static final String HEADER_VALUE = "1";

    private LabGuard() {
    }

    /**
     * A refusal of the guard.
     *
     * @param status  the HTTP status
     * @param code    the error code of the contract body
     * @param message the message of the contract body
     */
    public record Rejection(int status, String code, String message) {

        /**
         * Returns the contract error body of this refusal.
         *
         * @return the JSON text
         */
        public String body() {
            return ApiJson.error(status, code, message);
        }
    }

    /**
     * Tells whether a request URI addresses {@code /lab/**}. It errs on the side of matching: path parameters
     * ({@code ;x=y}), percent-encoding, repeated slashes, dot segments and letter case are normalised the way a router
     * might, so that a disguised path cannot slip past the guard. An undecodable URI counts as a lab path.
     *
     * @param requestUri the raw request URI (not the decoded path)
     * @return true when the first path segment is {@code lab}
     */
    public static boolean isLabPath(String requestUri) {
        if (requestUri == null) {
            return false;
        }
        String path = stripPathParameters(requestUri);
        try {
            path = URLDecoder.decode(path.replace("+", "%2B"), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return true;
        }
        path = stripPathParameters(path);
        Deque<String> segments = new ArrayDeque<>();
        for (String segment : path.split("/")) {
            if (segment.isEmpty() || ".".equals(segment)) {
                continue;
            }
            if ("..".equals(segment)) {
                segments.pollLast();
                continue;
            }
            segments.addLast(segment);
        }
        return !segments.isEmpty() && "lab".equalsIgnoreCase(segments.peekFirst());
    }

    /**
     * Tells whether a {@code Host} header names this server on a loopback name.
     *
     * @param hostHeader the Host header value, may be null
     * @param localPort  the port the request arrived on (taken from the connection, not from the header)
     * @return true for {@code 127.0.0.1:<port>} or {@code localhost:<port>}
     */
    public static boolean isAllowedHost(String hostHeader, int localPort) {
        if (hostHeader == null) {
            return false;
        }
        return hostHeader.equals("127.0.0.1:" + localPort) || hostHeader.equalsIgnoreCase("localhost:" + localPort);
    }

    /**
     * Tells whether the lab header value is the required one.
     *
     * @param value the value of {@link #HEADER}, may be null
     * @return true only for {@code 1}
     */
    public static boolean hasLabHeader(String value) {
        return HEADER_VALUE.equals(value);
    }

    /**
     * Applies the guard to one {@code /lab/**} request.
     *
     * @param labEnabled the value of {@code coinledger.lab.enabled}
     * @param method     the HTTP method
     * @param hostHeader the Host header, may be null
     * @param localPort  the local port of the connection
     * @param labHeader  the value of {@link #HEADER}, may be null
     * @return the refusal, or empty when the request may proceed
     */
    public static Optional<Rejection> check(boolean labEnabled, String method, String hostHeader, int localPort,
                                            String labHeader) {
        if (!labEnabled) {
            return Optional.of(reject(404, "not_found"));
        }
        if (!isAllowedHost(hostHeader, localPort)) {
            return Optional.of(reject(403, "forbidden_host"));
        }
        if ("POST".equals(method) && !hasLabHeader(labHeader)) {
            return Optional.of(reject(400, "lab_header_required"));
        }
        return Optional.empty();
    }

    private static Rejection reject(int status, String code) {
        return new Rejection(status, code, ApiJson.standardMessage(code));
    }

    /** Removes {@code ;...} up to the next slash from every segment. */
    private static String stripPathParameters(String path) {
        StringBuilder out = new StringBuilder(path.length());
        boolean skipping = false;
        for (int i = 0; i < path.length(); i++) {
            char c = path.charAt(i);
            if (c == '/') {
                skipping = false;
                out.append(c);
            } else if (c == ';') {
                skipping = true;
            } else if (!skipping) {
                out.append(c);
            }
        }
        return out.toString();
    }
}
`````

## `apps/crud/src/main/java/com/senior/coinledger/crud/web/LabGuardFilter.java`

`````java
package com.senior.coinledger.crud.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.senior.coinledger.crud.config.CrudProperties;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Role: the servlet filter in front of every {@code /lab/**} request. It only reads the request and applies
 * {@link LabGuard#check}: flag off gives 404 {@code not_found} for EVERY method (before the guard, so a probe cannot tell
 * whether a lab exists), then the Host check (403 {@code forbidden_host}), then the header check for POST (400
 * {@code lab_header_required}). Rejections are written here, in the contract body, before any controller runs. The port
 * compared with the Host header is the port of the connection ({@code getLocalPort}), never a value taken from a header. No
 * CORS configuration exists anywhere.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class LabGuardFilter extends OncePerRequestFilter {

    private final CrudProperties props;

    /**
     * Creates the filter.
     *
     * @param props the bound properties (the lab flag)
     */
    public LabGuardFilter(CrudProperties props) {
        this.props = props;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !LabGuard.isLabPath(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Optional<LabGuard.Rejection> rejection = LabGuard.check(props.labEnabled(), request.getMethod(),
                request.getHeader("Host"), request.getLocalPort(), request.getHeader(LabGuard.HEADER));
        if (rejection.isEmpty()) {
            chain.doFilter(request, response);
            return;
        }
        LabGuard.Rejection refused = rejection.get();
        byte[] body = refused.body().getBytes(StandardCharsets.UTF_8);
        response.setStatus(refused.status());
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setContentLength(body.length);
        response.getOutputStream().write(body);
        response.getOutputStream().flush();
    }
}
`````

## `apps/crud/src/main/java/com/senior/coinledger/crud/web/LedgerController.java`

`````java
package com.senior.coinledger.crud.web;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.coinledger.crud.LedgerException;
import com.senior.coinledger.crud.LedgerService;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Role: controller of {@code /api/v1} in the CRUD baseline: the two commands and the queries of the shared contract. Thin: it
 * checks the HTTP shape (media type, strict JSON, id patterns), calls {@link LedgerService} and writes the answer as text so
 * field order and status are under its control. Failures are thrown and answered by {@link ApiExceptionHandler}.
 *
 * <p>Order of checks: media type 415; body shape, ids, reason, expectedVersion 400; then the service (points 422, redeem
 * for an unknown member 404, insufficient points 422).
 *
 * <p>BASELINE FLAWS visible here: {@code commandId} and {@code expectedVersion} are validated and then IGNORED (no
 * idempotency, no version check; the header {@code Idempotent-Replay} is never sent); {@code asOfVersion} answers 501
 * {@code not_supported} (no time travel); {@code /balance} and {@code /history} read the same mutable row as {@code /wallet}
 * and are never stale because there is no projection.
 */
@RestController
@RequestMapping("/api/v1")
public class LedgerController {

    private static final Pattern AS_OF_VERSION = Pattern.compile("[0-9]{1,18}");

    private final LedgerService service;

    /**
     * Creates the controller.
     *
     * @param service the ledger service
     */
    public LedgerController(LedgerService service) {
        this.service = service;
    }

    /**
     * Earns points.
     *
     * @param memberId the member id from the path
     * @param request  the servlet request (the body is read here, strictly)
     * @return 201 with the receipt
     * @throws IOException when the body cannot be read
     */
    @PostMapping("/members/{memberId}/earn")
    public ResponseEntity<String> earn(@PathVariable("memberId") String memberId, HttpServletRequest request)
            throws IOException {
        return command(memberId, request, true);
    }

    /**
     * Redeems points.
     *
     * @param memberId the member id from the path
     * @param request  the servlet request (the body is read here, strictly)
     * @return 201 with the receipt
     * @throws IOException when the body cannot be read
     */
    @PostMapping("/members/{memberId}/redeem")
    public ResponseEntity<String> redeem(@PathVariable("memberId") String memberId, HttpServletRequest request)
            throws IOException {
        return command(memberId, request, false);
    }

    /**
     * Lists the members that have at least one transaction.
     *
     * @return 200 {@code {"members":[...]}}
     */
    @GetMapping("/members")
    public ResponseEntity<String> members() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("members", service.members());
        return json(200, body);
    }

    /**
     * The balance row (never stale in the baseline).
     *
     * @param memberId   the member id from the path
     * @param asOfVersion optional past version; the baseline cannot answer it
     * @return 200 {@code {"memberId","balance","version"}}
     */
    @GetMapping("/members/{memberId}/wallet")
    public ResponseEntity<String> wallet(@PathVariable("memberId") String memberId,
                                         @RequestParam(name = "asOfVersion", required = false) String asOfVersion) {
        if (asOfVersion != null) {
            if (!AS_OF_VERSION.matcher(asOfVersion).matches()) {
                throw LedgerException.invalidRequest("asOfVersion must be a non-negative integer");
            }
            service.wallet(memberId); // an unknown member is 404 before 501, as in the event-sourced app
            // BASELINE FLAW (no time travel): only the present is stored, no past balance can be answered.
            throw LedgerException.notSupported();
        }
        LedgerService.WalletView wallet = service.wallet(memberId);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("memberId", wallet.memberId());
        body.put("balance", wallet.balance());
        body.put("version", wallet.version());
        return json(200, body);
    }

    /**
     * The balance in the shape of the read-model query. The baseline has no read model: the same row is read and
     * {@code asOfVersion} equals {@code headVersion}, {@code stale} is always false.
     *
     * @param memberId the member id from the path
     * @return 200 {@code {"memberId","balance","asOfVersion","headVersion","stale"}}
     */
    @GetMapping("/members/{memberId}/balance")
    public ResponseEntity<String> balance(@PathVariable("memberId") String memberId) {
        LedgerService.WalletView wallet = service.wallet(memberId);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("memberId", wallet.memberId());
        body.put("balance", wallet.balance());
        body.put("asOfVersion", wallet.version());
        body.put("headVersion", wallet.version());
        body.put("stale", false);
        return json(200, body);
    }

    /**
     * The transaction rows as they are stored now (they can have been rewritten, see the lab edit).
     *
     * @param memberId the member id from the path
     * @return 200 with the entries ordered by version
     */
    @GetMapping("/members/{memberId}/history")
    public ResponseEntity<String> history(@PathVariable("memberId") String memberId) {
        List<LedgerService.HistoryRow> rows = service.history(memberId);
        List<Map<String, Object>> entries = new ArrayList<>();
        for (LedgerService.HistoryRow row : rows) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("version", row.version());
            entry.put("eventId", row.transactionId());
            entry.put("type", row.type());
            entry.put("points", row.points());
            entry.put("reason", row.reason());
            entry.put("recordedAt", row.recordedAt());
            entry.put("balanceAfter", row.balanceAfter());
            entries.add(entry);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("memberId", memberId);
        body.put("asOfVersion", rows.size());
        body.put("headVersion", rows.size());
        body.put("stale", false);
        body.put("entries", entries);
        return json(200, body);
    }

    private ResponseEntity<String> command(String memberId, HttpServletRequest request, boolean earn)
            throws IOException {
        ApiJson.requireJsonUtf8(request.getContentType());
        ApiJson.CommandBody command = ApiJson.parseCommand(ApiJson.readLimited(request.getInputStream()));
        if (!LedgerService.validMemberId(memberId)) {
            throw LedgerException.invalidRequest("the member id does not match its pattern");
        }
        // BASELINE FLAW (no idempotency, no version check): commandId and expectedVersion were validated above and are
        // passed on only to be ignored by the service; the same command twice is applied twice.
        LedgerService.Receipt receipt = earn
                ? service.earn(memberId, command.commandId(), command.points(), command.reason(), command.expectedVersion())
                : service.redeem(memberId, command.commandId(), command.points(), command.reason(),
                        command.expectedVersion());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("memberId", receipt.memberId());
        body.put("eventId", receipt.transactionId());
        body.put("version", receipt.version());
        body.put("type", receipt.type());
        body.put("points", receipt.points());
        body.put("balance", receipt.balance());
        return json(201, body);
    }

    private static ResponseEntity<String> json(int status, Object body) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(ApiJson.write(body));
    }
}
`````

## `apps/crud/src/main/resources/application.properties`

`````properties
# CoinLedger (Week 08), app CRUD (the deliberately flawed baseline). GENERATED / NOT EXECUTED: no value here was verified by running the service.
# No secret exists in this file or anywhere in this application (no database, no tokens).

# ---- HTTP server ----
# Loopback only: a local lab. StartupChecks refuses any other address.
server.address=127.0.0.1
server.port=20802

spring.main.banner-mode=off
# Every error is answered in the contract body by ApiExceptionHandler; problem details and static resources stay off.
spring.mvc.problemdetails.enabled=false
spring.web.resources.add-mappings=false

# ---- Actuator: health only ----
management.endpoints.web.exposure.include=health
management.endpoint.health.show-details=never

# ---- CoinLedger ----
# true exposes /lab/** behind the lab guard (Host header, X-CoinLedger-Lab header). false: every /lab/** request answers 404 not_found.
coinledger.lab.enabled=false
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/CoinLedgerApplication.java`

`````java
package com.senior.coinledger;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * CoinLedger, the EVENT-SOURCED loyalty wallet (Week 08). Role: application entry point, the only class in the root package.
 *
 * <p>The component scan covers the whole {@code com.senior.coinledger} tree, but only the {@code web} and {@code config}
 * packages contain Spring components: the domain, the application services and the adapters are plain classes that
 * {@code config} wires by hand (see {@code ServiceWiring}, {@code MemoryWiring} and {@code JdbcWiring}). HTTP listens on
 * 127.0.0.1:20801.
 *
 * <p>The DataSource auto-configuration is EXCLUDED (the starter is on the class path only for {@code JdbcClient} and HikariCP):
 * in the default storage mode {@code memory} no database exists, no pool is created and no password is read; in mode
 * {@code jdbc} the pool is built by hand in {@code JdbcWiring} from the typed properties. Both the Boot 4 package
 * ({@code org.springframework.boot.jdbc.autoconfigure}) and the Boot 3 package are listed: a name whose class does not exist is
 * ignored by Boot, so the exclusion holds in either layout. GENERATED / NOT EXECUTED.
 */
@SpringBootApplication(excludeName = {
    "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration",
    "org.springframework.boot.jdbc.autoconfigure.DataSourceTransactionManagerAutoConfiguration",
    "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration",
    "org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration"
})
@ConfigurationPropertiesScan
public class CoinLedgerApplication {

    /**
     * Starts the application.
     *
     * @param args command line arguments (for example {@code --coinledger.lab.enabled=true})
     */
    public static void main(String[] args) {
        SpringApplication.run(CoinLedgerApplication.class, args);
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/adapter/jdbc/JdbcCheckpointStore.java`

`````java
package com.senior.coinledger.adapter.jdbc;

import java.util.Objects;

import org.springframework.jdbc.core.simple.JdbcClient;

import com.senior.coinledger.application.port.CheckpointStore;

/**
 * Adapter (jdbc, PostgreSQL 16) for the {@link CheckpointStore} port: the position a named projector has reached, one
 * row per name in {@code projector_checkpoint}. Because it lives in the database, the projector resumes after a restart
 * where it stopped and never projects an event twice.
 *
 * <p>Constructor shape: {@code new JdbcCheckpointStore(JdbcClient jdbc)}; every method is a single statement.
 */
public final class JdbcCheckpointStore implements CheckpointStore {

    private final JdbcClient jdbc;

    /**
     * Creates the store.
     *
     * @param jdbc the JDBC client of the pool
     */
    public JdbcCheckpointStore(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public long get(String name) {
        return JdbcSupport.guard("checkpoint get", () -> jdbc.sql(
                        "SELECT position FROM projector_checkpoint WHERE name = :name")
                .param("name", name)
                .query(Long.class)
                .optional()
                .orElse(0L));
    }

    @Override
    public void set(String name, long position) {
        Objects.requireNonNull(name, "name");
        JdbcSupport.guard("checkpoint set", () -> jdbc.sql(
                        "INSERT INTO projector_checkpoint (name, position) VALUES (:name, :position) "
                                + "ON CONFLICT (name) DO UPDATE SET position = EXCLUDED.position")
                .param("name", name)
                .param("position", position)
                .update());
    }

    @Override
    public void reset() {
        JdbcSupport.guard("checkpoint reset", () -> jdbc.sql("DELETE FROM projector_checkpoint").update());
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/adapter/jdbc/JdbcEventStore.java`

`````java
package com.senior.coinledger.adapter.jdbc;

import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.coinledger.application.port.AppendOutcome;
import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.NewEvent;
import com.senior.coinledger.application.port.StoreException;
import com.senior.coinledger.application.port.StoredEvent;

/**
 * Adapter (jdbc, PostgreSQL 16) for the {@link EventStore} port: the append-only {@code events} table.
 *
 * <p>Append is ONE transaction: it first takes {@code pg_advisory_xact_lock(8008)} (appenders run one at a time, so the
 * order of commits equals the order of positions; otherwise a projector that polls {@code position > checkpoint} could
 * skip an event whose transaction commits late), then looks up the command id (Duplicate), compares the current version
 * (Conflict), takes the next position from {@code event_position_seq} and inserts. The unique constraints
 * {@code (member_id, version)} and {@code (member_id, command_id)} stay the authoritative guards even if the lock were
 * removed: a unique violation is translated AFTER the transaction has rolled back (a PostgreSQL transaction that hit an
 * error is aborted and cannot be queried), by a fresh read that decides Duplicate or Conflict.
 *
 * <p>Constructor shape (documented for the wiring in {@code config}): {@code new JdbcEventStore(JdbcClient jdbc,
 * TransactionTemplate transactions, Clock clock)}. The {@code TransactionTemplate} must be built over a
 * {@code DataSourceTransactionManager} of the SAME {@code DataSource} the {@code JdbcClient} uses, otherwise the lock
 * and the insert would not share a transaction.
 */
public final class JdbcEventStore implements EventStore {

    private static final String COLUMNS =
            "position, event_id, member_id, version, schema_version, type, payload, command_id, recorded_at";

    private static final RowMapper<StoredEvent> MAPPER = (rs, rowNum) -> new StoredEvent(
            rs.getLong("position"),
            rs.getString("event_id"),
            rs.getString("member_id"),
            rs.getInt("version"),
            rs.getInt("schema_version"),
            rs.getString("type"),
            rs.getString("payload"),
            rs.getString("command_id"),
            rs.getString("recorded_at"));

    private final JdbcClient jdbc;
    private final TransactionTemplate transactions;
    private final Clock clock;

    /**
     * Creates the store.
     *
     * @param jdbc the JDBC client of the pool
     * @param transactions the transaction template over the same data source
     * @param clock the clock that stamps {@code recordedAt}
     */
    public JdbcEventStore(JdbcClient jdbc, TransactionTemplate transactions, Clock clock) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public AppendOutcome append(String memberId, int expectedVersion, NewEvent event) {
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(event, "event");
        try {
            AppendOutcome outcome = transactions.execute(status -> appendInTransaction(memberId, expectedVersion, event));
            if (outcome == null) {
                throw new StoreException("event append produced no outcome");
            }
            return outcome;
        } catch (DuplicateKeyException violation) {
            // The transaction has rolled back and is gone: it is safe (and necessary) to read again, outside of it.
            return resolveViolation(memberId, expectedVersion, event);
        } catch (DataAccessException | TransactionException e) {
            throw JdbcSupport.failure("event append", e);
        }
    }

    private AppendOutcome appendInTransaction(String memberId, int expectedVersion, NewEvent event) {
        jdbc.sql("SELECT pg_advisory_xact_lock(8008)").query(JdbcSupport.ROW_NUMBER).list();
        Optional<StoredEvent> existing = selectByCommand(memberId, event.commandId());
        if (existing.isPresent()) {
            return new AppendOutcome.Duplicate(existing.get());
        }
        int actual = selectCurrentVersion(memberId);
        if (actual != expectedVersion) {
            return new AppendOutcome.Conflict(actual);
        }
        Long position = jdbc.sql("SELECT nextval('event_position_seq')").query(Long.class).single();
        StoredEvent stored = new StoredEvent(position, eventId(position), memberId, actual + 1, event.schemaVersion(),
                event.type(), event.payload(), event.commandId(), now());
        jdbc.sql("INSERT INTO events (" + COLUMNS + ") VALUES (:position, :eventId, :memberId, :version, :schemaVersion, "
                        + ":type, :payload, :commandId, :recordedAt)")
                .param("position", stored.position())
                .param("eventId", stored.eventId())
                .param("memberId", stored.memberId())
                .param("version", stored.version())
                .param("schemaVersion", stored.schemaVersion())
                .param("type", stored.type())
                .param("payload", stored.payload())
                .param("commandId", stored.commandId())
                .param("recordedAt", stored.recordedAt())
                .update();
        return new AppendOutcome.Appended(stored);
    }

    /** Decides Duplicate or Conflict after a unique violation, with fresh reads and no open transaction. */
    private AppendOutcome resolveViolation(String memberId, int expectedVersion, NewEvent event) {
        Optional<StoredEvent> existing = findByCommand(memberId, event.commandId());
        if (existing.isPresent()) {
            return new AppendOutcome.Duplicate(existing.get());
        }
        int actual = currentVersion(memberId);
        if (actual != expectedVersion) {
            return new AppendOutcome.Conflict(actual);
        }
        throw new StoreException(
                "event append refused by a unique constraint that no read can explain");
    }

    @Override
    public Optional<StoredEvent> findByCommand(String memberId, String commandId) {
        return JdbcSupport.guard("find by command", () -> selectByCommand(memberId, commandId));
    }

    @Override
    public List<StoredEvent> loadStream(String memberId, int afterVersion) {
        return JdbcSupport.guard("load stream", () -> jdbc.sql("SELECT " + COLUMNS
                        + " FROM events WHERE member_id = :memberId AND version > :afterVersion ORDER BY version")
                .param("memberId", memberId)
                .param("afterVersion", afterVersion)
                .query(MAPPER)
                .list());
    }

    @Override
    public int currentVersion(String memberId) {
        return JdbcSupport.guard("current version", () -> selectCurrentVersion(memberId));
    }

    @Override
    public List<StoredEvent> readAfter(long position, int limit) {
        if (limit <= 0) {
            return List.of();
        }
        return JdbcSupport.guard("read after", () -> jdbc.sql("SELECT " + COLUMNS
                        + " FROM events WHERE position > :position ORDER BY position LIMIT :limit")
                .param("position", position)
                .param("limit", limit)
                .query(MAPPER)
                .list());
    }

    @Override
    public long headPosition() {
        return JdbcSupport.guard("head position", () -> {
            Long head = jdbc.sql("SELECT COALESCE(MAX(position), 0) FROM events").query(Long.class).single();
            return head;
        });
    }

    @Override
    public Optional<StoredEvent> findByEventId(String eventId) {
        return JdbcSupport.guard("find by event id", () -> jdbc.sql("SELECT " + COLUMNS
                        + " FROM events WHERE event_id = :eventId")
                .param("eventId", eventId)
                .query(MAPPER)
                .optional());
    }

    @Override
    public List<String> memberIds() {
        List<String> ids = new ArrayList<>(JdbcSupport.guard("member ids",
                () -> jdbc.sql("SELECT DISTINCT member_id FROM events").query(String.class).list()));
        ids.sort(JdbcEventStore::compareMembers);
        return List.copyOf(ids);
    }

    @Override
    public List<StoredEvent> recent(String memberOrNull, int limit) {
        if (limit <= 0) {
            return List.of();
        }
        List<StoredEvent> newestFirst;
        if (memberOrNull == null) {
            newestFirst = JdbcSupport.guard("recent events", () -> jdbc.sql("SELECT " + COLUMNS
                            + " FROM events ORDER BY position DESC LIMIT :limit")
                    .param("limit", limit)
                    .query(MAPPER)
                    .list());
        } else {
            newestFirst = JdbcSupport.guard("recent events", () -> jdbc.sql("SELECT " + COLUMNS
                            + " FROM events WHERE member_id = :memberId ORDER BY position DESC LIMIT :limit")
                    .param("memberId", memberOrNull)
                    .param("limit", limit)
                    .query(MAPPER)
                    .list());
        }
        List<StoredEvent> oldestFirst = new ArrayList<>(newestFirst);
        Collections.reverse(oldestFirst);
        return List.copyOf(oldestFirst);
    }

    /**
     * Empties EVERY table of the schema and restarts the position sequence at 1, in one transaction that also takes the
     * append lock so that no appender interleaves.
     */
    @Override
    public void reset() {
        JdbcSupport.guard("reset", () -> transactions.execute(status -> {
            jdbc.sql("SELECT pg_advisory_xact_lock(8008)").query(JdbcSupport.ROW_NUMBER).list();
            // Lock order: history_view BEFORE wallet_view, the order in which JdbcReadModelStore.append touches them, so a
            // projector transaction that is still running cannot deadlock with this statement (TRUNCATE locks in list order).
            jdbc.sql("TRUNCATE TABLE events, snapshots, history_view, wallet_view, projector_checkpoint").update();
            // setval(..., false): the NEXT nextval returns 1. Needs no ownership of the sequence.
            jdbc.sql("SELECT setval('event_position_seq', 1, false)").query(Long.class).single();
            return Boolean.TRUE;
        }));
    }

    private Optional<StoredEvent> selectByCommand(String memberId, String commandId) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM events WHERE member_id = :memberId AND command_id = :commandId")
                .param("memberId", memberId)
                .param("commandId", commandId)
                .query(MAPPER)
                .optional();
    }

    private int selectCurrentVersion(String memberId) {
        Integer version = jdbc.sql("SELECT COALESCE(MAX(version), 0) FROM events WHERE member_id = :memberId")
                .param("memberId", memberId)
                .query(Integer.class)
                .single();
        return version;
    }

    private String now() {
        return DateTimeFormatter.ISO_INSTANT.format(clock.instant().truncatedTo(ChronoUnit.SECONDS));
    }

    private static String eventId(long position) {
        // Locale.ROOT: the default locale could print non-ASCII digits.
        return String.format(Locale.ROOT, "EV-%06d", position);
    }

    /** Sorts member ids by their numeric part first, then as text; ids without a numeric part sort last. */
    private static int compareMembers(String a, String b) {
        int byNumber = Long.compare(numericPart(a), numericPart(b));
        return byNumber != 0 ? byNumber : a.compareTo(b);
    }

    private static long numericPart(String memberId) {
        if (memberId.length() > 1 && memberId.charAt(0) == 'M') {
            try {
                return Long.parseLong(memberId.substring(1));
            } catch (NumberFormatException e) {
                return Long.MAX_VALUE;
            }
        }
        return Long.MAX_VALUE;
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/adapter/jdbc/JdbcReadModelStore.java`

`````java
package com.senior.coinledger.adapter.jdbc;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.coinledger.application.port.HistoryEntry;
import com.senior.coinledger.application.port.ReadModelStore;
import com.senior.coinledger.application.port.StoreException;
import com.senior.coinledger.application.port.WalletView;

/**
 * Adapter (jdbc, PostgreSQL 16) for the {@link ReadModelStore} port: the query side of CQRS in the tables
 * {@code wallet_view} and {@code history_view}, written only by the projector.
 *
 * <p>{@code append} inserts the history row and upserts the wallet row in ONE transaction. A second history row for the
 * same member and version violates the primary key {@code (member_id, version)}: the transaction rolls back (the wallet
 * row stays as it was) and the violation is reported as a {@link StoreException}, never silently overwritten.
 *
 * <p>Constructor shape: {@code new JdbcReadModelStore(JdbcClient jdbc, TransactionTemplate transactions)}; the template
 * must be built over the same {@code DataSource} as the client.
 */
public final class JdbcReadModelStore implements ReadModelStore {

    private static final RowMapper<WalletView> WALLET_MAPPER = (rs, rowNum) -> new WalletView(
            rs.getString("member_id"),
            rs.getLong("balance"),
            rs.getInt("last_version"));

    private static final RowMapper<HistoryEntry> HISTORY_MAPPER = (rs, rowNum) -> new HistoryEntry(
            rs.getInt("version"),
            rs.getString("event_id"),
            rs.getString("type"),
            rs.getLong("points"),
            rs.getString("reason"),
            rs.getString("recorded_at"),
            rs.getLong("balance_after"));

    private final JdbcClient jdbc;
    private final TransactionTemplate transactions;

    /**
     * Creates the store.
     *
     * @param jdbc the JDBC client of the pool
     * @param transactions the transaction template over the same data source
     */
    public JdbcReadModelStore(JdbcClient jdbc, TransactionTemplate transactions) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
    }

    @Override
    public Optional<WalletView> wallet(String memberId) {
        return JdbcSupport.guard("wallet read", () -> jdbc.sql(
                        "SELECT member_id, balance, last_version FROM wallet_view WHERE member_id = :memberId")
                .param("memberId", memberId)
                .query(WALLET_MAPPER)
                .optional());
    }

    @Override
    public List<HistoryEntry> history(String memberId) {
        return JdbcSupport.guard("history read", () -> jdbc.sql(
                        "SELECT version, event_id, type, points, reason, recorded_at, balance_after "
                                + "FROM history_view WHERE member_id = :memberId ORDER BY version")
                .param("memberId", memberId)
                .query(HISTORY_MAPPER)
                .list());
    }

    @Override
    public int lastVersion(String memberId) {
        return JdbcSupport.guard("last version read", () -> jdbc.sql(
                        "SELECT last_version FROM wallet_view WHERE member_id = :memberId")
                .param("memberId", memberId)
                .query(Integer.class)
                .optional()
                .orElse(0));
    }

    @Override
    public void append(String memberId, HistoryEntry entry) {
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(entry, "entry");
        try {
            transactions.executeWithoutResult(status -> {
                jdbc.sql("INSERT INTO history_view (member_id, version, event_id, type, points, reason, recorded_at, "
                                + "balance_after) VALUES (:memberId, :version, :eventId, :type, :points, :reason, "
                                + ":recordedAt, :balanceAfter)")
                        .param("memberId", memberId)
                        .param("version", entry.version())
                        .param("eventId", entry.eventId())
                        .param("type", entry.type())
                        .param("points", entry.points())
                        .param("reason", entry.reason())
                        .param("recordedAt", entry.recordedAt())
                        .param("balanceAfter", entry.balanceAfter())
                        .update();
                jdbc.sql("INSERT INTO wallet_view (member_id, balance, last_version) "
                                + "VALUES (:memberId, :balance, :lastVersion) "
                                + "ON CONFLICT (member_id) DO UPDATE SET balance = EXCLUDED.balance, "
                                + "last_version = EXCLUDED.last_version")
                        .param("memberId", memberId)
                        .param("balance", entry.balanceAfter())
                        .param("lastVersion", entry.version())
                        .update();
            });
        } catch (DuplicateKeyException violation) {
            // Reported after the rollback, outside the aborted transaction.
            throw new StoreException("history row already exists for " + memberId + " version " + entry.version());
        } catch (DataAccessException | TransactionException e) {
            throw JdbcSupport.failure("read model append", e);
        }
    }

    @Override
    public void clear() {
        // One statement: both tables are emptied atomically. history_view is listed first because append() touches the
        // tables in that order (TRUNCATE locks in list order), which keeps the two operations deadlock-free.
        JdbcSupport.guard("read model clear", () -> jdbc.sql("TRUNCATE TABLE history_view, wallet_view").update());
    }

    @Override
    public boolean corrupt(String memberId, long balance) {
        int rows = JdbcSupport.guard("read model corrupt", () -> jdbc.sql(
                        "UPDATE wallet_view SET balance = :balance WHERE member_id = :memberId")
                .param("balance", balance)
                .param("memberId", memberId)
                .update());
        return rows > 0;
    }

    @Override
    public void reset() {
        clear();
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/adapter/jdbc/JdbcSchema.java`

`````java
package com.senior.coinledger.adapter.jdbc;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Adapter (jdbc) helper: applies the idempotent classpath script {@code coinledger-schema.sql} once at startup,
 * statement by statement through {@link JdbcClient} (Boot's {@code spring.sql.init} is deliberately not used). Every
 * statement is {@code CREATE ... IF NOT EXISTS}, so a restart keeps the data.
 *
 * <p>Constructor shape: {@code new JdbcSchema(JdbcClient)}. The wiring in {@code config} calls {@link #apply()} (for
 * example as the init method of the bean); {@link #afterPropertiesSet()} does the same so the bean also works without
 * an explicit init method. The class is only created when {@code coinledger.storage=jdbc}.
 */
public final class JdbcSchema implements InitializingBean {

    private static final String RESOURCE = "/coinledger-schema.sql";

    private final JdbcClient jdbc;

    /**
     * Creates the schema applier.
     *
     * @param jdbc the JDBC client of the pool built for the {@code coinledger} schema
     */
    public JdbcSchema(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Applies every statement of the script; safe to call any number of times. */
    public void apply() {
        for (String statement : statements(loadScript())) {
            JdbcSupport.guard("schema script", () -> jdbc.sql(statement).update());
        }
    }

    @Override
    public void afterPropertiesSet() {
        apply();
    }

    /**
     * Reads the schema script from the class path.
     *
     * @return the script text
     */
    public static String loadScript() {
        try (InputStream in = JdbcSchema.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("coinledger-schema.sql is missing from the class path");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Splits a script into statements: lines that start with two dashes are dropped, the rest is cut at each semicolon.
     * The script must not contain a semicolon inside a literal.
     *
     * @param script the script text
     * @return the non-empty statements without the trailing semicolon, in order
     */
    public static List<String> statements(String script) {
        StringBuilder withoutComments = new StringBuilder();
        for (String line : script.split("\\R")) {
            if (!line.strip().startsWith("--")) {
                withoutComments.append(line).append('\n');
            }
        }
        List<String> result = new ArrayList<>();
        for (String part : withoutComments.toString().split(";")) {
            String statement = part.strip();
            if (!statement.isEmpty()) {
                result.add(statement);
            }
        }
        return result;
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/adapter/jdbc/JdbcSnapshotStore.java`

`````java
package com.senior.coinledger.adapter.jdbc;

import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;

import com.senior.coinledger.application.port.Snapshot;
import com.senior.coinledger.application.port.SnapshotStore;

/**
 * Adapter (jdbc, PostgreSQL 16) for the {@link SnapshotStore} port: one row per member in {@code snapshots}, replaced
 * by an upsert. A snapshot is an optimisation, never a source of truth: nothing here is part of the event history.
 *
 * <p>Constructor shape: {@code new JdbcSnapshotStore(JdbcClient jdbc)}; every method is a single statement, so no
 * transaction template is needed.
 */
public final class JdbcSnapshotStore implements SnapshotStore {

    private static final RowMapper<Snapshot> MAPPER = (rs, rowNum) -> new Snapshot(
            rs.getString("member_id"),
            rs.getInt("version"),
            rs.getLong("balance"));

    private final JdbcClient jdbc;

    /**
     * Creates the store.
     *
     * @param jdbc the JDBC client of the pool
     */
    public JdbcSnapshotStore(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Optional<Snapshot> find(String memberId) {
        return JdbcSupport.guard("snapshot find", () -> jdbc.sql(
                        "SELECT member_id, version, balance FROM snapshots WHERE member_id = :memberId")
                .param("memberId", memberId)
                .query(MAPPER)
                .optional());
    }

    @Override
    public void save(Snapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        JdbcSupport.guard("snapshot save", () -> jdbc.sql(
                        "INSERT INTO snapshots (member_id, version, balance) VALUES (:memberId, :version, :balance) "
                                + "ON CONFLICT (member_id) DO UPDATE SET version = EXCLUDED.version, balance = EXCLUDED.balance")
                .param("memberId", snapshot.memberId())
                .param("version", snapshot.version())
                .param("balance", snapshot.balance())
                .update());
    }

    @Override
    public int deleteOne(String memberId) {
        return JdbcSupport.guard("snapshot delete", () -> jdbc.sql("DELETE FROM snapshots WHERE member_id = :memberId")
                .param("memberId", memberId)
                .update());
    }

    @Override
    public int deleteAll() {
        return JdbcSupport.guard("snapshot delete all", () -> jdbc.sql("DELETE FROM snapshots").update());
    }

    @Override
    public void reset() {
        deleteAll();
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/adapter/jdbc/JdbcSupport.java`

`````java
package com.senior.coinledger.adapter.jdbc;

import java.sql.SQLException;
import java.util.function.Supplier;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.transaction.TransactionException;

import com.senior.coinledger.application.port.StoreException;

/**
 * Package-private helpers shared by the jdbc adapters: the translation of every Spring data or transaction exception
 * into the port's {@link StoreException}, and a trivial row mapper.
 *
 * <p>Security rule: the message of a {@link StoreException} is built only from the operation name, the exception CLASS
 * name and the five-character SQLSTATE. It never copies the original message (which may carry SQL text, connection
 * details or server detail lines), so neither the password nor a URL can reach a log line or an HTTP error.
 */
final class JdbcSupport {

    /** Row mapper that only returns the row number: used for statements whose single column has no useful type. */
    static final RowMapper<Integer> ROW_NUMBER = (rs, rowNum) -> rowNum;

    private JdbcSupport() {
    }

    /**
     * Runs a read or a single statement and converts infrastructure failures into {@link StoreException}.
     *
     * @param what a short operation name for the message
     * @param action the work
     * @param <T> the result type
     * @return the result of the action
     */
    static <T> T guard(String what, Supplier<T> action) {
        try {
            return action.get();
        } catch (DataAccessException | TransactionException e) {
            throw failure(what, e);
        }
    }

    /**
     * Builds the store exception for a failed operation without copying the original message.
     *
     * @param what a short operation name
     * @param e the original exception
     * @return the exception to throw
     */
    static StoreException failure(String what, RuntimeException e) {
        StringBuilder message = new StringBuilder(what).append(" failed (").append(e.getClass().getSimpleName());
        Throwable cause = e.getCause();
        while (cause != null && !(cause instanceof SQLException)) {
            cause = cause.getCause();
        }
        if (cause instanceof SQLException sql && sql.getSQLState() != null) {
            message.append(", SQLSTATE ").append(sql.getSQLState());
        }
        return new StoreException(message.append(')').toString());
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/adapter/memory/InMemoryCheckpointStore.java`

`````java
package com.senior.coinledger.adapter.memory;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import com.senior.coinledger.application.port.CheckpointStore;

/**
 * Adapter (in-memory) for the {@link CheckpointStore} port: the position up to which a named projector has processed
 * the event log. The checkpoint belongs to the read side: it is cleared together with the read model on a rebuild.
 * One lock guards the map.
 *
 * <p>Constructor shape: {@code new InMemoryCheckpointStore()}.
 */
public final class InMemoryCheckpointStore implements CheckpointStore {

    private final Object lock = new Object();
    private final Map<String, Long> positions = new HashMap<>();

    @Override
    public long get(String name) {
        synchronized (lock) {
            return positions.getOrDefault(name, 0L);
        }
    }

    @Override
    public void set(String name, long position) {
        Objects.requireNonNull(name, "name");
        synchronized (lock) {
            positions.put(name, position);
        }
    }

    @Override
    public void reset() {
        synchronized (lock) {
            positions.clear();
        }
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/adapter/memory/InMemoryEventStore.java`

`````java
package com.senior.coinledger.adapter.memory;

import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.senior.coinledger.application.port.AppendOutcome;
import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.NewEvent;
import com.senior.coinledger.application.port.StoredEvent;

/**
 * Adapter (in-memory) for the {@link EventStore} port: the append-only log of every member's events, kept in a list.
 *
 * <p>Semantics that the PostgreSQL adapter must reproduce: positions are global, start at 1 and have no gaps; versions
 * are contiguous per member from 1; {@code append} answers {@code Duplicate} before it answers {@code Conflict}; the
 * event id is {@code EV-} plus the position padded to six digits; {@code recordedAt} is the clock instant truncated to
 * seconds in ISO-8601. One lock guards the whole store, so the check-then-append sequence is atomic (the in-memory
 * equivalent of the unique constraints plus the advisory lock of the jdbc adapter). No sleeps, fully deterministic.
 *
 * <p>Constructor shape: {@code new InMemoryEventStore(Clock)}.
 */
public final class InMemoryEventStore implements EventStore {

    private final Clock clock;
    private final Object lock = new Object();
    /** Every event in position order: the event at index i has position i + 1. */
    private final List<StoredEvent> log = new ArrayList<>();
    /** Events of one member in version order: the event at index i has version i + 1. */
    private final Map<String, List<StoredEvent>> streams = new HashMap<>();
    /** The dedupe index: member, then command id. */
    private final Map<String, Map<String, StoredEvent>> commands = new HashMap<>();
    private final Map<String, StoredEvent> byEventId = new HashMap<>();

    /**
     * Creates an empty store.
     *
     * @param clock the clock that stamps {@code recordedAt}
     */
    public InMemoryEventStore(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public AppendOutcome append(String memberId, int expectedVersion, NewEvent event) {
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(event, "event");
        synchronized (lock) {
            Map<String, StoredEvent> memberCommands = commands.get(memberId);
            if (memberCommands != null) {
                StoredEvent existing = memberCommands.get(event.commandId());
                if (existing != null) {
                    // The duplicate check comes first: a retried command must be recognised even when the stream moved on.
                    return new AppendOutcome.Duplicate(existing);
                }
            }
            int actual = versionOf(memberId);
            if (actual != expectedVersion) {
                return new AppendOutcome.Conflict(actual);
            }
            long position = log.size() + 1L;
            StoredEvent stored = new StoredEvent(position, eventId(position), memberId, actual + 1, event.schemaVersion(),
                    event.type(), event.payload(), event.commandId(), now());
            log.add(stored);
            streams.computeIfAbsent(memberId, key -> new ArrayList<>()).add(stored);
            commands.computeIfAbsent(memberId, key -> new HashMap<>()).put(event.commandId(), stored);
            byEventId.put(stored.eventId(), stored);
            return new AppendOutcome.Appended(stored);
        }
    }

    @Override
    public Optional<StoredEvent> findByCommand(String memberId, String commandId) {
        synchronized (lock) {
            Map<String, StoredEvent> memberCommands = commands.get(memberId);
            return memberCommands == null ? Optional.empty() : Optional.ofNullable(memberCommands.get(commandId));
        }
    }

    @Override
    public List<StoredEvent> loadStream(String memberId, int afterVersion) {
        synchronized (lock) {
            List<StoredEvent> stream = streams.get(memberId);
            if (stream == null) {
                return List.of();
            }
            int from = Math.max(afterVersion, 0);
            if (from >= stream.size()) {
                return List.of();
            }
            // Version v lives at index v - 1, so versions greater than afterVersion start at index afterVersion.
            return List.copyOf(stream.subList(from, stream.size()));
        }
    }

    @Override
    public int currentVersion(String memberId) {
        synchronized (lock) {
            return versionOf(memberId);
        }
    }

    @Override
    public List<StoredEvent> readAfter(long position, int limit) {
        synchronized (lock) {
            if (limit <= 0) {
                return List.of();
            }
            int from = (int) Math.max(Math.min(position, log.size()), 0L);
            int to = (int) Math.min((long) from + limit, log.size());
            // Position p lives at index p - 1, so positions greater than `position` start at index `position`.
            return List.copyOf(log.subList(from, to));
        }
    }

    @Override
    public long headPosition() {
        synchronized (lock) {
            return log.size();
        }
    }

    @Override
    public Optional<StoredEvent> findByEventId(String eventId) {
        synchronized (lock) {
            return Optional.ofNullable(byEventId.get(eventId));
        }
    }

    @Override
    public List<String> memberIds() {
        synchronized (lock) {
            List<String> ids = new ArrayList<>(streams.keySet());
            ids.sort(InMemoryEventStore::compareMembers);
            return List.copyOf(ids);
        }
    }

    @Override
    public List<StoredEvent> recent(String memberOrNull, int limit) {
        synchronized (lock) {
            if (limit <= 0) {
                return List.of();
            }
            List<StoredEvent> source = memberOrNull == null ? log : streams.getOrDefault(memberOrNull, List.of());
            int from = Math.max(source.size() - limit, 0);
            return List.copyOf(source.subList(from, source.size()));
        }
    }

    @Override
    public void reset() {
        synchronized (lock) {
            log.clear();
            streams.clear();
            commands.clear();
            byEventId.clear();
        }
    }

    private int versionOf(String memberId) {
        List<StoredEvent> stream = streams.get(memberId);
        return stream == null ? 0 : stream.size();
    }

    private String now() {
        return DateTimeFormatter.ISO_INSTANT.format(clock.instant().truncatedTo(ChronoUnit.SECONDS));
    }

    private static String eventId(long position) {
        // Locale.ROOT: the default locale could print non-ASCII digits.
        return String.format(Locale.ROOT, "EV-%06d", position);
    }

    /** Sorts member ids by their numeric part first, then as text; ids without a numeric part sort last. */
    private static int compareMembers(String a, String b) {
        int byNumber = Long.compare(numericPart(a), numericPart(b));
        return byNumber != 0 ? byNumber : a.compareTo(b);
    }

    private static long numericPart(String memberId) {
        if (memberId.length() > 1 && memberId.charAt(0) == 'M') {
            try {
                return Long.parseLong(memberId.substring(1));
            } catch (NumberFormatException e) {
                return Long.MAX_VALUE;
            }
        }
        return Long.MAX_VALUE;
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/adapter/memory/InMemoryReadModelStore.java`

`````java
package com.senior.coinledger.adapter.memory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

import com.senior.coinledger.application.port.HistoryEntry;
import com.senior.coinledger.application.port.ReadModelStore;
import com.senior.coinledger.application.port.StoreException;
import com.senior.coinledger.application.port.WalletView;

/**
 * Adapter (in-memory) for the {@link ReadModelStore} port: the query side of CQRS, one wallet row and an ordered list
 * of history rows per member, written only by the projector.
 *
 * <p>{@code append} changes the history and the wallet row under one lock, so a reader never sees a history row
 * without the matching wallet balance. A second row for the same member and version is refused with a
 * {@link StoreException} (the in-memory twin of the primary key {@code (member_id, version)}): the projector's
 * idempotence is checked in its own code, this is the last line of defence.
 *
 * <p>Constructor shape: {@code new InMemoryReadModelStore()}.
 */
public final class InMemoryReadModelStore implements ReadModelStore {

    private final Object lock = new Object();
    private final Map<String, WalletView> wallets = new HashMap<>();
    private final Map<String, TreeMap<Integer, HistoryEntry>> histories = new HashMap<>();

    @Override
    public Optional<WalletView> wallet(String memberId) {
        synchronized (lock) {
            return Optional.ofNullable(wallets.get(memberId));
        }
    }

    @Override
    public List<HistoryEntry> history(String memberId) {
        synchronized (lock) {
            TreeMap<Integer, HistoryEntry> rows = histories.get(memberId);
            return rows == null ? List.of() : List.copyOf(new ArrayList<>(rows.values()));
        }
    }

    @Override
    public int lastVersion(String memberId) {
        synchronized (lock) {
            WalletView view = wallets.get(memberId);
            return view == null ? 0 : view.lastVersion();
        }
    }

    @Override
    public void append(String memberId, HistoryEntry entry) {
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(entry, "entry");
        synchronized (lock) {
            TreeMap<Integer, HistoryEntry> rows = histories.computeIfAbsent(memberId, key -> new TreeMap<>());
            if (rows.containsKey(entry.version())) {
                throw new StoreException("history row already exists for " + memberId + " version " + entry.version());
            }
            rows.put(entry.version(), entry);
            wallets.put(memberId, new WalletView(memberId, entry.balanceAfter(), entry.version()));
        }
    }

    @Override
    public void clear() {
        synchronized (lock) {
            wallets.clear();
            histories.clear();
        }
    }

    @Override
    public boolean corrupt(String memberId, long balance) {
        synchronized (lock) {
            WalletView view = wallets.get(memberId);
            if (view == null) {
                return false;
            }
            // Only the balance changes: the history rows stay as they are, which is what reconciliation will notice.
            wallets.put(memberId, new WalletView(memberId, balance, view.lastVersion()));
            return true;
        }
    }

    @Override
    public void reset() {
        clear();
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/adapter/memory/InMemorySnapshotStore.java`

`````java
package com.senior.coinledger.adapter.memory;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.senior.coinledger.application.port.Snapshot;
import com.senior.coinledger.application.port.SnapshotStore;

/**
 * Adapter (in-memory) for the {@link SnapshotStore} port: at most one snapshot per member, replaced on every save.
 * A snapshot is an optimisation only; losing it (a lab reset, a delete) never changes an answer, only the cost of
 * loading. One lock guards the map.
 *
 * <p>Constructor shape: {@code new InMemorySnapshotStore()}.
 */
public final class InMemorySnapshotStore implements SnapshotStore {

    private final Object lock = new Object();
    private final Map<String, Snapshot> snapshots = new HashMap<>();

    @Override
    public Optional<Snapshot> find(String memberId) {
        synchronized (lock) {
            return Optional.ofNullable(snapshots.get(memberId));
        }
    }

    @Override
    public void save(Snapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        synchronized (lock) {
            snapshots.put(snapshot.memberId(), snapshot);
        }
    }

    @Override
    public int deleteOne(String memberId) {
        synchronized (lock) {
            return snapshots.remove(memberId) == null ? 0 : 1;
        }
    }

    @Override
    public int deleteAll() {
        synchronized (lock) {
            int count = snapshots.size();
            snapshots.clear();
            return count;
        }
    }

    @Override
    public void reset() {
        deleteAll();
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/CommandConflictException.java`

`````java
package com.senior.coinledger.application;

/**
 * Application exception: a command id was reused for a DIFFERENT command (another type or other points), HTTP 409
 * {@code command_conflict}. The same command id with the same type and points is a harmless replay, not an error.
 */
public final class CommandConflictException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String memberId;
    private final String commandId;

    /**
     * Creates the exception.
     *
     * @param memberId  the member id
     * @param commandId the reused command id
     */
    public CommandConflictException(String memberId, String commandId) {
        super("command " + commandId + " was already used for a different command");
        this.memberId = memberId;
        this.commandId = commandId;
    }

    /**
     * The member the command id was used on.
     *
     * @return the member id
     */
    public String memberId() {
        return memberId;
    }

    /**
     * The reused command id.
     *
     * @return the command id
     */
    public String commandId() {
        return commandId;
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/CommandResult.java`

`````java
package com.senior.coinledger.application;

import com.senior.coinledger.application.port.StoredEvent;

/**
 * Application result: the outcome of a successful command.
 *
 * @param replay       true when the command id had already been applied (nothing was appended; HTTP 200 and the header
 *                     {@code Idempotent-Replay: true}), false for a new event (HTTP 201)
 * @param event        the stored event (the new one, or the original one on a replay)
 * @param balanceAfter the balance right after that event (on a replay the balance AT that version, not the current one)
 */
public record CommandResult(boolean replay, StoredEvent event, long balanceAfter) {
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/DeliveryOutcome.java`

`````java
package com.senior.coinledger.application;

/**
 * Result type of {@link ProjectionService#deliver}: what the projector did with ONE delivered event.
 *
 * <p>The three outcomes are the whole delivery contract of an at-least-once, possibly reordered feed:
 * apply what is next, ignore what was already applied, hold what arrived too early.
 */
public enum DeliveryOutcome {
    /** The event was exactly the next version of its member: it was written to the read model. */
    APPLIED,
    /** The read model already contains this version (or the same event is already held): nothing changed. */
    DUPLICATE_IGNORED,
    /** The event skips ahead: it is kept in memory until its predecessors have been applied. */
    HELD_OUT_OF_ORDER
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/EventSerde.java`

`````java
package com.senior.coinledger.application;

import com.senior.coinledger.application.port.NewEvent;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.domain.PointsEarned;
import com.senior.coinledger.domain.PointsRedeemed;
import com.senior.coinledger.domain.WalletEvent;
import com.senior.coinledger.domain.WalletRules;

import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * Serialisation and UPCASTING of wallet events (the only application class that knows JSON).
 *
 * <p>Writing always produces the CURRENT schema (version {@value #CURRENT_SCHEMA}: {@code {"points":N,"reason":"..."}}, field
 * order fixed). Reading accepts every schema version up to the current one and converts older shapes on the fly: this is
 * the upcast chain. The stored row is never rewritten, so history written years ago stays byte-for-byte as it was and the
 * domain only ever sees the current shape.
 * <ul>
 *   <li>Schema 1 {@code PointsEarned {"points":N}} becomes {@code PointsEarned(N, "LEGACY")}.</li>
 *   <li>Schema 1 {@code PointsRedeemed {"amount":N}} becomes {@code PointsRedeemed(N, "LEGACY")} (a field rename).</li>
 *   <li>Schema 2 is read as it is.</li>
 * </ul>
 * Reading is strict: duplicate or unknown or missing fields, a non-integral number or an out-of-range value, an unknown
 * event type and a schema version above the current one are all refused with {@link UnknownEventException}, because
 * guessing at an unreadable fact would corrupt every balance computed from it.
 */
public final class EventSerde {

    /** The schema version this code writes and the highest it can read. */
    public static final int CURRENT_SCHEMA = 2;

    /** Event type name of {@link PointsEarned}. */
    public static final String TYPE_EARNED = "PointsEarned";

    /** Event type name of {@link PointsRedeemed}. */
    public static final String TYPE_REDEEMED = "PointsRedeemed";

    private static final String FIELD_POINTS = "points";
    private static final String FIELD_AMOUNT = "amount";
    private static final String FIELD_REASON = "reason";

    private final ObjectMapper mapper;

    /** Creates a serde with its own strict mapper. */
    public EventSerde() {
        this(JsonMapper.builder()
                .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
                .build());
    }

    /**
     * Creates a serde around a given mapper (it should be strict like the default one).
     *
     * @param mapper the Jackson 3 mapper
     */
    public EventSerde(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * The stored type name of a domain event.
     *
     * @param event the event
     * @return {@link #TYPE_EARNED} or {@link #TYPE_REDEEMED}
     */
    public static String typeName(WalletEvent event) {
        return switch (event) {
            case PointsEarned earned -> TYPE_EARNED;
            case PointsRedeemed redeemed -> TYPE_REDEEMED;
        };
    }

    /**
     * Converts a domain event into an event to append, in the current schema.
     *
     * @param event     the domain event
     * @param commandId the idempotency key of the command
     * @return the new event (schema version 2, payload {@code {"points":N,"reason":"..."}})
     */
    public NewEvent toNew(WalletEvent event, String commandId) {
        // The reason is escaped by the mapper; the field order is written by hand so it never depends on a mapper setting.
        String payload = "{\"" + FIELD_POINTS + "\":" + event.points()
                + ",\"" + FIELD_REASON + "\":" + mapper.writeValueAsString(event.reason()) + "}";
        return new NewEvent(typeName(event), CURRENT_SCHEMA, payload, commandId);
    }

    /**
     * Builds a LEGACY (schema 1) event, as an old version of the application would have written it. Only the lab uses
     * this, to show that old rows stay readable.
     *
     * @param type      {@link #TYPE_EARNED} ({@code {"points":N}}) or {@link #TYPE_REDEEMED} ({@code {"amount":N}})
     * @param amount    the points
     * @param commandId the command id
     * @return the new event with schema version 1
     * @throws IllegalArgumentException for another type
     */
    public NewEvent legacy(String type, long amount, String commandId) {
        String payload;
        if (TYPE_EARNED.equals(type)) {
            payload = "{\"" + FIELD_POINTS + "\":" + amount + "}";
        } else if (TYPE_REDEEMED.equals(type)) {
            payload = "{\"" + FIELD_AMOUNT + "\":" + amount + "}";
        } else {
            throw new IllegalArgumentException("unknown event type");
        }
        return new NewEvent(type, 1, payload, commandId);
    }

    /**
     * Reads a stored event as a current-schema domain event, applying the upcast chain.
     *
     * @param stored the stored event
     * @return the domain event
     * @throws UnknownEventException for an unknown type, a schema version below 1 or above {@link #CURRENT_SCHEMA}, or a
     *                               payload that does not match its schema
     */
    public WalletEvent toDomain(StoredEvent stored) {
        int schema = stored.schemaVersion();
        if (schema < 1 || schema > CURRENT_SCHEMA) {
            throw new UnknownEventException("unsupported event schema version " + schema);
        }
        boolean earned = TYPE_EARNED.equals(stored.type());
        if (!earned && !TYPE_REDEEMED.equals(stored.type())) {
            throw new UnknownEventException("unknown event type " + stored.type());
        }
        JsonNode tree = parse(stored.payload());
        // To add schema 3: add a step that turns the version-2 shape into the version-3 shape and chain it here.
        CurrentFields fields = schema == 1 ? upcastV1ToV2(earned, tree) : readV2(tree);
        if (fields.points() < WalletRules.MIN_POINTS || fields.points() > WalletRules.MAX_POINTS) {
            throw new UnknownEventException("event points are out of range");
        }
        return earned
                ? new PointsEarned(fields.points(), fields.reason())
                : new PointsRedeemed(fields.points(), fields.reason());
    }

    /** The fields of the current schema, as read from any version. */
    private record CurrentFields(long points, String reason) {
    }

    /** The upcast step 1 to 2: the legacy shape gets the reason LEGACY; a redeem's field {@code amount} is renamed to points. */
    private static CurrentFields upcastV1ToV2(boolean earned, JsonNode tree) {
        String field = earned ? FIELD_POINTS : FIELD_AMOUNT;
        requireExactFields(tree, field);
        return new CurrentFields(requireLong(tree, field), WalletRules.LEGACY_REASON);
    }

    private static CurrentFields readV2(JsonNode tree) {
        requireExactFields(tree, FIELD_POINTS, FIELD_REASON);
        JsonNode reason = tree.get(FIELD_REASON);
        if (!reason.isString() || !WalletRules.validReason(reason.stringValue())) {
            throw new UnknownEventException("event payload field " + FIELD_REASON + " is not valid");
        }
        return new CurrentFields(requireLong(tree, FIELD_POINTS), reason.stringValue());
    }

    private JsonNode parse(String payload) {
        if (payload == null) {
            throw new UnknownEventException("event payload is missing");
        }
        JsonNode tree;
        try {
            tree = mapper.readTree(payload);
        } catch (JacksonException e) {
            throw new UnknownEventException("event payload is not valid JSON");
        }
        if (tree == null || !tree.isObject()) {
            throw new UnknownEventException("event payload is not a JSON object");
        }
        return tree;
    }

    /** The object must have exactly these fields: no missing one and, by the size check, no unknown one. */
    private static void requireExactFields(JsonNode tree, String... names) {
        if (tree.size() != names.length) {
            throw new UnknownEventException("event payload has an unexpected set of fields");
        }
        for (String name : names) {
            if (tree.get(name) == null) {
                throw new UnknownEventException("event payload lacks the field " + name);
            }
        }
    }

    private static long requireLong(JsonNode tree, String field) {
        JsonNode value = tree.get(field);
        if (value == null || !value.isIntegralNumber() || !value.canConvertToLong()) {
            throw new UnknownEventException("event payload field " + field + " is not an integer");
        }
        return value.longValue();
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/MemberNotFoundException.java`

`````java
package com.senior.coinledger.application;

/**
 * Application exception: the member has no events (HTTP 404 {@code member_not_found}). A member is not created by a
 * separate step; the first {@code earn} creates the stream, so "not found" means "no events".
 */
public final class MemberNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String memberId;

    /**
     * Creates the exception.
     *
     * @param memberId the member id that has no events
     */
    public MemberNotFoundException(String memberId) {
        super("member " + memberId + " has no events");
        this.memberId = memberId;
    }

    /**
     * The member that was not found.
     *
     * @return the member id
     */
    public String memberId() {
        return memberId;
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/ProjectionService.java`

`````java
package com.senior.coinledger.application;

import com.senior.coinledger.application.port.CheckpointStore;
import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.HistoryEntry;
import com.senior.coinledger.application.port.ReadModelStore;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.application.port.WalletView;
import com.senior.coinledger.domain.PointsEarned;
import com.senior.coinledger.domain.PointsRedeemed;
import com.senior.coinledger.domain.WalletEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Projection (CQRS read side builder): turns the stored events into the read model (wallet rows and
 * history rows) and remembers how far it got in a checkpoint.
 *
 * <p>Principles shown here:
 * <ul>
 *   <li>PULL: the projector asks the event store for "everything after my checkpoint"; nothing is pushed.</li>
 *   <li>At-least-once, any order: {@link #deliver} is idempotent per (member, version). A version that was
 *       already applied is ignored; a version that skips ahead is held until its predecessors arrive.
 *       The primary key of the read model is the last line of defence and refuses a second row.</li>
 *   <li>The projector never reads the event store beyond the event it was given: the balance after an event
 *       is the previous projected balance plus or minus the event's points.</li>
 *   <li>ONE lock serialises step, deliver, rebuild, status and reset, so the worker thread, the lab
 *       endpoints and the tests never interleave.</li>
 * </ul>
 *
 * <p>A plain class: wired in the composition root, no Spring annotation.
 */
public final class ProjectionService {

    /** Name under which the projector stores its checkpoint. */
    public static final String PROJECTOR_NAME = "wallet-projection";

    private final EventStore events;
    private final ReadModelStore readModel;
    private final CheckpointStore checkpoints;
    private final EventSerde serde;
    private final int rebuildBatch;

    private final ReentrantLock lock = new ReentrantLock();

    // Everything below is guarded by 'lock'.
    private final Map<String, TreeMap<Integer, StoredEvent>> held = new HashMap<>();
    private long applied;
    private long duplicatesIgnored;
    private long outOfOrderHeld;
    private long rebuilds;

    /**
     * @param events       event store (read side of it only)
     * @param readModel    read model store
     * @param checkpoints  checkpoint store
     * @param serde        event serde (upcasts old schema versions on read)
     * @param rebuildBatch batch size of the replay in {@link #rebuild()}, at least 1
     */
    public ProjectionService(EventStore events, ReadModelStore readModel, CheckpointStore checkpoints,
                             EventSerde serde, int rebuildBatch) {
        if (rebuildBatch < 1) {
            throw new IllegalArgumentException("rebuildBatch must be at least 1");
        }
        this.events = events;
        this.readModel = readModel;
        this.checkpoints = checkpoints;
        this.serde = serde;
        this.rebuildBatch = rebuildBatch;
    }

    /**
     * One projector pass: reads at most {@code max} events after the checkpoint, delivers them in order and
     * moves the checkpoint to the position of the last event delivered. If a delivery fails, the checkpoint
     * still covers the events delivered before it (and a re-delivery would only be ignored as a duplicate).
     *
     * @param max at least 1
     * @return the counts of this pass only
     */
    public StepResult step(int max) {
        if (max < 1) {
            throw new IllegalArgumentException("max must be at least 1");
        }
        lock.lock();
        try {
            long start = checkpoints.get(PROJECTOR_NAME);
            long appliedBefore = applied;
            long heldBefore = outOfOrderHeld;
            long duplicatesBefore = duplicatesIgnored;
            long last = start;
            try {
                for (StoredEvent event : events.readAfter(start, max)) {
                    deliverLocked(event);
                    last = event.position();
                }
            } finally {
                if (last != start) {
                    checkpoints.set(PROJECTOR_NAME, last);
                }
            }
            return new StepResult(applied - appliedBefore, outOfOrderHeld - heldBefore,
                    duplicatesIgnored - duplicatesBefore, last, events.headPosition());
        } finally {
            lock.unlock();
        }
    }

    /**
     * Delivers ONE event directly, ignoring the checkpoint order (used by the lab to inject a duplicate or
     * an event that skips ahead). Does not move the checkpoint.
     */
    public DeliveryOutcome deliver(StoredEvent event) {
        lock.lock();
        try {
            return deliverLocked(event);
        } finally {
            lock.unlock();
        }
    }

    /**
     * Full rebuild: clears the read model, the checkpoint and the held events, then replays the whole event
     * store in position order in batches. Counts as one rebuild. The projector lock is held for the whole
     * replay, so a rebuild pauses projection.
     */
    public RebuildResult rebuild() {
        lock.lock();
        try {
            readModel.clear();
            checkpoints.set(PROJECTOR_NAME, 0L);
            held.clear();
            long replayed = 0;
            Set<String> members = new HashSet<>();
            long cursor = 0;
            try {
                while (true) {
                    List<StoredEvent> batch = events.readAfter(cursor, rebuildBatch);
                    if (batch.isEmpty()) {
                        break;
                    }
                    for (StoredEvent event : batch) {
                        deliverLocked(event);
                        cursor = event.position();
                        replayed++;
                        members.add(event.memberId());
                    }
                }
            } finally {
                if (cursor != 0L) {
                    checkpoints.set(PROJECTOR_NAME, cursor);
                }
            }
            rebuilds++;
            return new RebuildResult(replayed, members.size());
        } finally {
            lock.unlock();
        }
    }

    /**
     * Snapshot of checkpoint, head and counters.
     *
     * @param mode   "auto" or "manual" (configuration, passed in)
     * @param paused whether the worker is paused (worker state, passed in)
     */
    public ProjectionStatus status(String mode, boolean paused) {
        lock.lock();
        try {
            long checkpoint = checkpoints.get(PROJECTOR_NAME);
            long head = events.headPosition();
            return new ProjectionStatus(mode, paused, checkpoint, head, Math.max(0L, head - checkpoint),
                    applied, duplicatesIgnored, outOfOrderHeld, heldCount(), rebuilds);
        } finally {
            lock.unlock();
        }
    }

    /**
     * Forgets the held events and zeroes the counters; the stores themselves are reset by the caller. The lab
     * reset should use {@link #resetAll(Runnable)} instead, which also holds the lock while the stores are cleared.
     */
    public void reset() {
        lock.lock();
        try {
            held.clear();
            applied = 0;
            duplicatesIgnored = 0;
            outOfOrderHeld = 0;
            rebuilds = 0;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Lab reset of the whole world under the projector lock: runs {@code storeResets} (which clears the event
     * store, the snapshots, the read model and the checkpoint) and then forgets the held events and zeroes the
     * counters, all while holding the one projector lock.
     *
     * <p>Why: a projector pass that was already past the worker's pause check would otherwise be able to read
     * the old events, write the old read model or, worst, set the checkpoint to an old position AFTER the
     * stores were cleared; with the position counter restarting at 1 the projector would then skip the first
     * events of the new world. Under the lock a pass either finished before the reset or starts after it and
     * sees empty stores and checkpoint 0. The lock order (projector lock, then a store's own lock) is the
     * same as in {@link #step}, and no store ever takes the projector lock, so this cannot deadlock.
     *
     * @param storeResets the resets of the stores, run exactly once with the lock held; must not call back into
     *                    this service from another thread and wait for it
     */
    public void resetAll(Runnable storeResets) {
        lock.lock();
        try {
            storeResets.run();
            held.clear();
            applied = 0;
            duplicatesIgnored = 0;
            outOfOrderHeld = 0;
            rebuilds = 0;
        } finally {
            lock.unlock();
        }
    }

    /** Number of events currently on hold. */
    public int heldNow() {
        lock.lock();
        try {
            return heldCount();
        } finally {
            lock.unlock();
        }
    }

    // ---- everything below runs with the lock held ----

    private int heldCount() {
        int total = 0;
        for (TreeMap<Integer, StoredEvent> perMember : held.values()) {
            total += perMember.size();
        }
        return total;
    }

    private DeliveryOutcome deliverLocked(StoredEvent event) {
        String member = event.memberId();
        int lastVersion = readModel.lastVersion(member);
        if (event.version() <= lastVersion) {
            duplicatesIgnored++;
            return DeliveryOutcome.DUPLICATE_IGNORED;
        }
        if (event.version() == lastVersion + 1) {
            applyLocked(event);
            drainHeld(member);
            return DeliveryOutcome.APPLIED;
        }
        TreeMap<Integer, StoredEvent> perMember = held.computeIfAbsent(member, k -> new TreeMap<>());
        if (perMember.containsKey(event.version())) {
            duplicatesIgnored++;
            return DeliveryOutcome.DUPLICATE_IGNORED;
        }
        perMember.put(event.version(), event);
        outOfOrderHeld++;
        return DeliveryOutcome.HELD_OUT_OF_ORDER;
    }

    /** Writes the next event of a member to the read model (history row, wallet balance, last version). */
    private void applyLocked(StoredEvent event) {
        WalletEvent domainEvent = serde.toDomain(event);
        long previous = readModel.wallet(event.memberId()).map(WalletView::balance).orElse(0L);
        long points = pointsOf(domainEvent);
        String reason = reasonOf(domainEvent);
        long balanceAfter = switch (domainEvent) {
            case PointsEarned earned -> previous + earned.points();
            case PointsRedeemed redeemed -> previous - redeemed.points();
        };
        readModel.append(event.memberId(), new HistoryEntry(event.version(), event.eventId(), event.type(),
                points, reason, event.recordedAt(), balanceAfter));
        applied++;
    }

    /** Applies the held events of a member that have become the next version, and drops stale ones. */
    private void drainHeld(String member) {
        TreeMap<Integer, StoredEvent> perMember = held.get(member);
        if (perMember == null) {
            return;
        }
        while (true) {
            int lastVersion = readModel.lastVersion(member);
            // A held event whose version has been applied meanwhile (for example by the poller) is stale.
            perMember.headMap(lastVersion, true).clear();
            StoredEvent next = perMember.get(lastVersion + 1);
            if (next == null) {
                break;
            }
            applyLocked(next);
            perMember.remove(lastVersion + 1);
        }
        if (perMember.isEmpty()) {
            held.remove(member);
        }
    }

    private static long pointsOf(WalletEvent event) {
        return switch (event) {
            case PointsEarned earned -> earned.points();
            case PointsRedeemed redeemed -> redeemed.points();
        };
    }

    private static String reasonOf(WalletEvent event) {
        return switch (event) {
            case PointsEarned earned -> earned.reason();
            case PointsRedeemed redeemed -> redeemed.reason();
        };
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/ProjectionStatus.java`

`````java
package com.senior.coinledger.application;

/**
 * Result type of {@link ProjectionService#status}: a snapshot of the projector for monitoring.
 *
 * <p>The counters are cumulative since the last {@link ProjectionService#reset()}. {@code mode} and
 * {@code paused} are not known to the service (they belong to the worker and the configuration), so the
 * caller passes them in.
 *
 * @param mode             "auto" or "manual"
 * @param paused           whether the worker is paused
 * @param checkpoint       position of the last event the poller delivered
 * @param headPosition     event store head position
 * @param lagEvents        {@code headPosition - checkpoint}, never below 0
 * @param applied          events written to the read model
 * @param duplicatesIgnored events ignored as duplicates
 * @param outOfOrderHeld   events that were ever put on hold
 * @param heldNow          events on hold right now
 * @param rebuilds         number of full rebuilds
 */
public record ProjectionStatus(String mode, boolean paused, long checkpoint, long headPosition,
                               long lagEvents, long applied, long duplicatesIgnored,
                               long outOfOrderHeld, int heldNow, long rebuilds) {
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/ProjectionWorker.java`

`````java
package com.senior.coinledger.application;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;

/**
 * The polling loop of the projector: a daemon thread that repeatedly asks {@link ProjectionService} to run
 * one pass, unless paused, and sleeps {@code pollMillis} between iterations.
 *
 * <p>Designed to be testable without timing: the poll interval is injected, one loop iteration is available
 * as {@link #runOnce()} (no thread, no sleep), and an optional {@link IterationHook} is called after every
 * iteration of the thread so a test can wait for "the loop ran again" instead of sleeping.
 *
 * <p>In {@code manual} mode the composition root never calls {@link #start()}: no thread exists and
 * {@link #pause()} / {@link #resume()} only flip the flag. The thread is started and stopped by the
 * composition root (never in a constructor).
 */
public final class ProjectionWorker {

    /** Longest time {@link #stop()} waits for the thread to end. */
    public static final long STOP_WAIT_MILLIS = 2_000L;

    /** Observer of the loop, for tests and diagnostics. Must not block for long and must not throw. */
    @FunctionalInterface
    public interface IterationHook {
        /**
         * Called on the worker thread after each iteration.
         *
         * @param skippedPaused true when the iteration did nothing because the worker is paused
         * @param result        the pass result, or null when the iteration was skipped or the pass failed
         */
        void onIteration(boolean skippedPaused, StepResult result);
    }

    private final ProjectionService service;
    private final int batch;
    private final long pollMillis;
    private final IterationHook hook;

    private volatile boolean paused;
    private volatile Thread thread;

    /**
     * Held for the length of one pass (pause check plus step). It makes {@link #pause()} exact: once pause()
     * has returned, no pass is running and no later pass can start, so a write that follows the pause can
     * never be projected by a pass that had already passed the flag check.
     */
    private final ReentrantLock passLock = new ReentrantLock();

    private final AtomicLong passes = new AtomicLong();
    private final AtomicLong failures = new AtomicLong();

    /** Worker without an iteration hook. */
    public ProjectionWorker(ProjectionService service, int batch, long pollMillis) {
        this(service, batch, pollMillis, null);
    }

    /**
     * @param service    the projector
     * @param batch      events per pass, at least 1
     * @param pollMillis sleep between iterations, at least 1
     * @param hook       optional observer (may be null)
     */
    public ProjectionWorker(ProjectionService service, int batch, long pollMillis, IterationHook hook) {
        if (batch < 1) {
            throw new IllegalArgumentException("batch must be at least 1");
        }
        if (pollMillis < 1) {
            throw new IllegalArgumentException("pollMillis must be at least 1");
        }
        this.service = service;
        this.batch = batch;
        this.pollMillis = pollMillis;
        this.hook = hook;
    }

    /** Starts the daemon thread; does nothing when it is already running. */
    public synchronized void start() {
        if (thread != null && thread.isAlive()) {
            return;
        }
        Thread created = new Thread(this::loop, "coinledger-projection");
        created.setDaemon(true);
        thread = created;
        created.start();
    }

    /**
     * Interrupts the thread and waits at most {@link #STOP_WAIT_MILLIS} for it to end.
     *
     * @return true when no thread is running afterwards
     */
    public synchronized boolean stop() {
        Thread current = thread;
        if (current == null) {
            return true;
        }
        current.interrupt();
        try {
            current.join(STOP_WAIT_MILLIS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        boolean ended = !current.isAlive();
        if (ended) {
            thread = null;
        }
        return ended;
    }

    /** True while the thread exists and is alive. */
    public boolean isRunning() {
        Thread current = thread;
        return current != null && current.isAlive();
    }

    /**
     * Stops applying events (the read model becomes visibly stale). A pass already running completes first:
     * this method waits for it, at most {@link #STOP_WAIT_MILLIS} (a long rebuild must not hang the caller), so
     * normally no pass is running and none can start once it has returned.
     */
    public void pause() {
        paused = true;
        try {
            if (passLock.tryLock(STOP_WAIT_MILLIS, TimeUnit.MILLISECONDS)) {
                passLock.unlock();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Resumes applying events. */
    public void resume() {
        paused = false;
    }

    /** Whether the worker is paused. */
    public boolean isPaused() {
        return paused;
    }

    /** Number of passes (not skipped, not failed) run by this worker, including {@link #runOnce()}. */
    public long passes() {
        return passes.get();
    }

    /** Number of passes that threw; the loop survives them and tries again. */
    public long failures() {
        return failures.get();
    }

    /**
     * One loop iteration without thread and sleep: when not paused runs one pass and returns its result;
     * when paused returns null. A failing pass is counted and answers null.
     */
    public StepResult runOnce() {
        passLock.lock();
        try {
            if (paused) {
                return null;
            }
            try {
                StepResult result = service.step(batch);
                passes.incrementAndGet();
                return result;
            } catch (RuntimeException e) {
                failures.incrementAndGet();
                return null;
            }
        } finally {
            passLock.unlock();
        }
    }

    private void loop() {
        while (!Thread.currentThread().isInterrupted()) {
            boolean skipped = paused;
            StepResult result = skipped ? null : runOnce();
            if (hook != null) {
                try {
                    hook.onIteration(skipped, result);
                } catch (RuntimeException ignored) {
                    // an observer must never kill the projector
                }
            }
            try {
                Thread.sleep(pollMillis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/RebuildResult.java`

`````java
package com.senior.coinledger.application;

/**
 * Result type of {@link ProjectionService#rebuild}: how much of the event store a full replay covered.
 *
 * @param replayed number of stored events read and delivered
 * @param members  number of distinct members among them
 */
public record RebuildResult(long replayed, int members) {
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/ReconcileReport.java`

`````java
package com.senior.coinledger.application;

import java.util.List;

/**
 * Result type of {@link ReconciliationService#reconcile()}: the write side (events) checked against the
 * read side (projection) and the optimisation (snapshot), member by member.
 *
 * @param consistent true when every member is {@code ok}
 * @param members    one entry per member that has events, ordered by member id
 */
public record ReconcileReport(boolean consistent, List<MemberReport> members) {

    /** Defensive copy so the report is immutable. */
    public ReconcileReport {
        members = List.copyOf(members);
    }

    /**
     * Findings for ONE member.
     *
     * @param memberId          member id
     * @param headVersion       number of events in the stream (full replay)
     * @param replayBalance     balance from a FULL replay of the stream, never through a snapshot
     * @param projectionVersion last version the read model has applied (0 when none)
     * @param projectionBalance read model wallet balance (0 when none)
     * @param lagging           the projection is behind the head; this is NOT a problem
     * @param snapshotVersion   version of the stored snapshot, or null when there is none
     * @param snapshotBalance   balance of the stored snapshot, or null when there is none
     * @param ok                true when {@code problems} is empty
     * @param problems          one text per finding
     */
    public record MemberReport(String memberId, int headVersion, long replayBalance,
                               int projectionVersion, long projectionBalance, boolean lagging,
                               Integer snapshotVersion, Long snapshotBalance,
                               boolean ok, List<String> problems) {

        /** Defensive copy so the entry is immutable. */
        public MemberReport {
            problems = List.copyOf(problems);
        }
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/ReconciliationService.java`

`````java
package com.senior.coinledger.application;

import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.HistoryEntry;
import com.senior.coinledger.application.port.ReadModelStore;
import com.senior.coinledger.application.port.Snapshot;
import com.senior.coinledger.application.port.SnapshotStore;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.application.port.WalletView;
import com.senior.coinledger.domain.WalletEvent;
import com.senior.coinledger.domain.WalletState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Reconciliation: proves (or disproves) that the derived data agrees with the source of truth.
 *
 * <p>The events are the truth. For every member the service replays the WHOLE stream (never through a
 * snapshot, because the snapshot is one of the things being checked) and compares the result with the read
 * model and with the snapshot. A projection that is merely BEHIND the head is normal for an asynchronous
 * read model and is reported as {@code lagging}, not as a problem.
 *
 * <p>Cost: every call replays every stream, O(total events): fine for a lab, wrong for load.
 *
 * <p>A plain class: wired in the composition root, no Spring annotation.
 */
public final class ReconciliationService {

    private static final String EARNED = "PointsEarned";
    private static final String REDEEMED = "PointsRedeemed";

    private final EventStore events;
    private final ReadModelStore readModel;
    private final SnapshotStore snapshots;
    private final EventSerde serde;

    /** Creates the service over the three stores and the serde. */
    public ReconciliationService(EventStore events, ReadModelStore readModel, SnapshotStore snapshots,
                                 EventSerde serde) {
        this.events = events;
        this.readModel = readModel;
        this.snapshots = snapshots;
        this.serde = serde;
    }

    /** Checks every member that has at least one event, ordered by member id. */
    public ReconcileReport reconcile() {
        List<String> memberIds = new ArrayList<>(events.memberIds());
        Comparator<String> byNumber = Comparator.comparingLong(ReconciliationService::numericPart);
        memberIds.sort(byNumber.thenComparing(Comparator.<String>naturalOrder()));
        List<ReconcileReport.MemberReport> reports = new ArrayList<>();
        boolean consistent = true;
        for (String memberId : memberIds) {
            ReconcileReport.MemberReport report = reconcileMember(memberId);
            consistent &= report.ok();
            reports.add(report);
        }
        return new ReconcileReport(consistent, reports);
    }

    private ReconcileReport.MemberReport reconcileMember(String memberId) {
        // Read the derived data BEFORE the stream: while the projector runs concurrently the projection can
        // then only be behind the replay, never ahead of it, so a live system does not produce false alarms.
        Optional<WalletView> wallet = readModel.wallet(memberId);
        List<HistoryEntry> history = readModel.history(memberId);
        Optional<Snapshot> snapshot = snapshots.find(memberId);
        List<StoredEvent> stream = events.loadStream(memberId, 0);

        List<String> problems = new ArrayList<>();

        // Full replay; balances.get(v - 1) is the balance at version v.
        List<Long> balances = new ArrayList<>();
        WalletState state = WalletState.empty(memberId);
        for (StoredEvent stored : stream) {
            try {
                WalletEvent event = serde.toDomain(stored);
                state = state.apply(event);
                balances.add(state.balance());
            } catch (RuntimeException e) {
                problems.add("stream cannot be replayed at version " + stored.version()
                        + " (" + e.getClass().getSimpleName() + ")");
                break;
            }
        }
        int headVersion = stream.isEmpty() ? 0 : stream.get(stream.size() - 1).version();
        long replayBalance = balances.isEmpty() ? 0L : balances.get(balances.size() - 1);

        int projectionVersion = wallet.map(WalletView::lastVersion).orElse(0);
        long projectionBalance = wallet.map(WalletView::balance).orElse(0L);
        boolean lagging = projectionVersion < headVersion;

        if (projectionVersion > headVersion) {
            problems.add("projection version " + projectionVersion + " is ahead of the event store head "
                    + headVersion);
        } else if (projectionVersion == headVersion && projectionBalance != replayBalance) {
            problems.add("projection balance " + projectionBalance + " differs from the replay balance "
                    + replayBalance + " at head version " + headVersion);
        }

        checkHistory(history, projectionVersion, projectionBalance, problems);

        Integer snapshotVersion = null;
        Long snapshotBalance = null;
        if (snapshot.isPresent()) {
            snapshotVersion = snapshot.get().version();
            snapshotBalance = snapshot.get().balance();
            if (snapshotVersion > headVersion) {
                problems.add("snapshot version " + snapshotVersion + " is greater than the head version "
                        + headVersion);
            } else if (snapshotVersion < 0 || snapshotVersion > balances.size()) {
                problems.add("snapshot version " + snapshotVersion + " cannot be checked against the replay");
            } else {
                long expected = snapshotVersion == 0 ? 0L : balances.get(snapshotVersion - 1);
                if (snapshotBalance != expected) {
                    problems.add("snapshot balance " + snapshotBalance + " differs from the replay balance "
                            + expected + " at snapshot version " + snapshotVersion);
                }
            }
        }

        return new ReconcileReport.MemberReport(memberId, headVersion, replayBalance, projectionVersion,
                projectionBalance, lagging, snapshotVersion, snapshotBalance, problems.isEmpty(), problems);
    }

    /**
     * The history rows (up to the version the wallet row claims) must add up to the wallet balance. Rows
     * above that version are ignored: they can only come from a projector pass running concurrently.
     */
    private static void checkHistory(List<HistoryEntry> history, int walletVersion, long walletBalance,
                                     List<String> problems) {
        long sum = 0;
        for (HistoryEntry row : history) {
            if (row.version() > walletVersion) {
                continue;
            }
            if (EARNED.equals(row.type())) {
                sum += row.points();
            } else if (REDEEMED.equals(row.type())) {
                sum -= row.points();
            } else {
                problems.add("history row at version " + row.version() + " has an unknown type");
                return;
            }
        }
        if (sum != walletBalance) {
            problems.add("history rows add up to " + sum + " but the projection balance is " + walletBalance);
        }
    }

    /** Numeric part of an id like M12 (for ordering); ids that do not parse sort last. */
    private static long numericPart(String memberId) {
        try {
            return Long.parseLong(memberId.substring(1));
        } catch (RuntimeException e) {
            return Long.MAX_VALUE;
        }
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/SnapshotService.java`

`````java
package com.senior.coinledger.application;

import java.util.concurrent.atomic.AtomicLong;

import com.senior.coinledger.application.port.Snapshot;
import com.senior.coinledger.application.port.SnapshotStore;
import com.senior.coinledger.domain.WalletState;

/**
 * Application service: decides when to snapshot and takes snapshots.
 *
 * <p>A snapshot is an optimisation, never a source of truth. Therefore {@link #maybeSnapshot(WalletState)}, which runs after
 * a command was already stored, swallows any failure and only counts it: a broken snapshot store must not turn a
 * successful, durable command into an error for the client.
 */
public final class SnapshotService {

    private final SnapshotStore store;
    private final WalletQueryService query;
    private final int snapshotEvery;
    private final AtomicLong failures = new AtomicLong();

    /**
     * Creates the service.
     *
     * @param store         the snapshot store port
     * @param query         the query service (a snapshot is taken from a FULL replay)
     * @param snapshotEvery a snapshot is saved when {@code version % snapshotEvery == 0}; 0 or less turns automatic snapshots off
     */
    public SnapshotService(SnapshotStore store, WalletQueryService query, int snapshotEvery) {
        this.store = store;
        this.query = query;
        this.snapshotEvery = snapshotEvery;
    }

    /**
     * Saves a snapshot when the version is a multiple of the interval. Never throws for a failure of the store.
     *
     * @param state the state right after an event was stored
     */
    public void maybeSnapshot(WalletState state) {
        if (snapshotEvery <= 0 || state.version() <= 0 || state.version() % snapshotEvery != 0) {
            return;
        }
        try {
            store.save(new Snapshot(state.memberId(), state.version(), state.balance()));
        } catch (RuntimeException e) {
            failures.incrementAndGet();
        }
    }

    /**
     * Takes a snapshot of a member now, from a full replay of the stream (so a corrupted older snapshot cannot be copied
     * forward). A failure here is NOT swallowed: the caller asked for the snapshot explicitly.
     *
     * @param memberId the member id
     * @return the snapshot that was saved
     * @throws MemberNotFoundException when the member has no events
     */
    public Snapshot take(String memberId) {
        WalletState state = query.fullReplay(memberId);
        if (state.version() == 0) {
            throw new MemberNotFoundException(memberId);
        }
        Snapshot snapshot = new Snapshot(memberId, state.version(), state.balance());
        store.save(snapshot);
        return snapshot;
    }

    /**
     * How many automatic snapshot saves failed since the last {@link #resetCounters()}.
     *
     * @return the failure count
     */
    public long failures() {
        return failures.get();
    }

    /**
     * The configured interval.
     *
     * @return the number of events between snapshots (0 for off)
     */
    public int snapshotEvery() {
        return snapshotEvery;
    }

    /** Clears the failure counter (lab reset). */
    public void resetCounters() {
        failures.set(0);
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/StepResult.java`

`````java
package com.senior.coinledger.application;

/**
 * Result type of one projector pass ({@link ProjectionService#step}); the counts are for THIS pass only.
 *
 * @param applied          events written to the read model in this pass (including held events drained by it)
 * @param heldOutOfOrder   events that were put on hold in this pass
 * @param duplicatesIgnored events ignored in this pass because the read model already had them
 * @param checkpoint       the projector checkpoint after the pass
 * @param headPosition     the event store head position when the pass finished
 */
public record StepResult(long applied, long heldOutOfOrder, long duplicatesIgnored,
                         long checkpoint, long headPosition) {
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/UnknownEventException.java`

`````java
package com.senior.coinledger.application;

/**
 * Application exception: a stored event cannot be understood (unknown type, schema version above the current one, or a
 * payload that does not match its schema). This is a data or deployment problem, not a client mistake: the web layer
 * answers 500 {@code internal_error}.
 */
public final class UnknownEventException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message a neutral description (never the payload text)
     */
    public UnknownEventException(String message) {
        super(message);
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/VersionConflictException.java`

`````java
package com.senior.coinledger.application;

/**
 * Application exception: the stream is not at the version the caller expected (optimistic concurrency), HTTP 409
 * {@code version_conflict}. The message names the current version so a client can re-read and decide again.
 */
public final class VersionConflictException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int currentVersion;

    /**
     * Creates the exception.
     *
     * @param currentVersion the actual current version of the member's stream
     */
    public VersionConflictException(int currentVersion) {
        super("the member stream is at version " + currentVersion);
        this.currentVersion = currentVersion;
    }

    /**
     * The actual version of the stream.
     *
     * @return the current version
     */
    public int currentVersion() {
        return currentVersion;
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/WalletCommandHandler.java`

`````java
package com.senior.coinledger.application;

import java.util.Optional;

import com.senior.coinledger.application.port.AppendOutcome;
import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.domain.WalletEvent;
import com.senior.coinledger.domain.WalletRules;
import com.senior.coinledger.domain.WalletState;

/**
 * Application service on the WRITE side (command handler): load the aggregate, decide, append the resulting event.
 *
 * <p>The order of the checks is part of the HTTP contract and is the same for both commands: points range
 * ({@code invalid_points}); redeem for a member without events ({@code member_not_found}); replay of the command id
 * (same type and points: the original answer again, nothing appended; otherwise {@code command_conflict}); the
 * caller's {@code expectedVersion} ({@code version_conflict}); the domain rule ({@code insufficient_points}).
 *
 * <p>Concurrency is optimistic: the append carries the version that was loaded, and the store refuses it if another
 * writer got there first. Without an {@code expectedVersion} the handler simply reloads and decides again, at most
 * {@value #MAX_ATTEMPTS} attempts in total (a bounded retry, never a loop without end); with an {@code expectedVersion} the
 * client's belief is stale, so the conflict goes back to the client. Retrying re-DECIDES against fresh state, so the
 * balance invariant holds even when two redeems race.
 */
public final class WalletCommandHandler {

    /** Attempts in total (the first try plus retries) when no expected version was given. */
    public static final int MAX_ATTEMPTS = 3;

    private final EventStore events;
    private final EventSerde serde;
    private final WalletQueryService query;
    private final SnapshotService snapshots;

    /**
     * Creates the handler.
     *
     * @param events    the event store port
     * @param serde     the event serde
     * @param query     the query service (loads the aggregate state)
     * @param snapshots the snapshot service (asked after each successful append)
     */
    public WalletCommandHandler(EventStore events, EventSerde serde, WalletQueryService query, SnapshotService snapshots) {
        this.events = events;
        this.serde = serde;
        this.query = query;
        this.snapshots = snapshots;
    }

    /**
     * Handles an earn command.
     *
     * @param memberId        the member id (already validated by the web layer)
     * @param commandId       the idempotency key
     * @param points          the points
     * @param reason          the reason, or null for the default
     * @param expectedVersion the version the client believes the stream is at, or null for "any"
     * @return the result (a replay or a new event)
     * @throws com.senior.coinledger.domain.InvalidPointsException when the points are out of range
     * @throws CommandConflictException                            when the command id was used for a different command
     * @throws VersionConflictException                            when the expected version is stale or retries ran out
     */
    public CommandResult earn(String memberId, String commandId, long points, String reason, Integer expectedVersion) {
        return handle(true, memberId, commandId, points, reason, expectedVersion);
    }

    /**
     * Handles a redeem command.
     *
     * @param memberId        the member id (already validated by the web layer)
     * @param commandId       the idempotency key
     * @param points          the points
     * @param reason          the reason, or null for the default
     * @param expectedVersion the version the client believes the stream is at, or null for "any"
     * @return the result (a replay or a new event)
     * @throws com.senior.coinledger.domain.InvalidPointsException      when the points are out of range
     * @throws MemberNotFoundException                                  when the member has no events
     * @throws CommandConflictException                                 when the command id was used for a different command
     * @throws VersionConflictException                                 when the expected version is stale or retries ran out
     * @throws com.senior.coinledger.domain.InsufficientPointsException when the points exceed the balance
     */
    public CommandResult redeem(String memberId, String commandId, long points, String reason, Integer expectedVersion) {
        return handle(false, memberId, commandId, points, reason, expectedVersion);
    }

    private CommandResult handle(boolean earn, String memberId, String commandId, long points, String reason,
                                 Integer expectedVersion) {
        WalletRules.requirePointsInRange(points);
        String type = earn ? EventSerde.TYPE_EARNED : EventSerde.TYPE_REDEEMED;
        int lastConflictVersion = 0;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            WalletState state = query.currentState(memberId);
            if (!earn && state.version() == 0) {
                throw new MemberNotFoundException(memberId);
            }
            Optional<StoredEvent> earlier = events.findByCommand(memberId, commandId);
            if (earlier.isPresent()) {
                return replayOrConflict(earlier.get(), type, points);
            }
            if (expectedVersion != null && expectedVersion != state.version()) {
                throw new VersionConflictException(state.version());
            }
            WalletEvent decided = earn
                    ? WalletRules.decideEarn(state, points, reason)
                    : WalletRules.decideRedeem(state, points, reason);
            AppendOutcome outcome = events.append(memberId, state.version(), serde.toNew(decided, commandId));
            switch (outcome) {
                case AppendOutcome.Appended appended -> {
                    WalletState after = state.apply(decided);
                    // After the durable append: a snapshot failure must never fail the command (see SnapshotService).
                    snapshots.maybeSnapshot(after);
                    return new CommandResult(false, appended.event(), after.balance());
                }
                case AppendOutcome.Duplicate duplicate -> {
                    // Another request with the same command id won the race between our lookup and our append.
                    return replayOrConflict(duplicate.existing(), type, points);
                }
                case AppendOutcome.Conflict conflict -> {
                    lastConflictVersion = conflict.actualVersion();
                    if (expectedVersion != null) {
                        throw new VersionConflictException(lastConflictVersion);
                    }
                    // No expected version: loop, reload the stream and decide again on fresh state.
                }
            }
        }
        throw new VersionConflictException(lastConflictVersion);
    }

    /** A stored event for the same command id: the same command is a replay, a different one is a conflict. */
    private CommandResult replayOrConflict(StoredEvent existing, String type, long points) {
        WalletEvent original = serde.toDomain(existing);
        if (!existing.type().equals(type) || original.points() != points) {
            throw new CommandConflictException(existing.memberId(), existing.commandId());
        }
        // The balance AT the original version, not today's balance: the replay answers exactly what the first call answered.
        long balanceThen = query.stateAsOf(existing.memberId(), existing.version()).balance();
        return new CommandResult(true, existing, balanceThen);
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/WalletQueryService.java`

`````java
package com.senior.coinledger.application;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.Snapshot;
import com.senior.coinledger.application.port.SnapshotStore;
import com.senior.coinledger.application.port.StoreException;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.domain.WalletEvent;
import com.senior.coinledger.domain.WalletState;

/**
 * Application service on the WRITE side's read path: rebuilds the aggregate state of a member from the event store.
 *
 * <p>These answers are strongly consistent because they come from the event log itself (never from the read model).
 * A snapshot only shortens the replay: it is used when it is plausible (its version is not above the head of the stream)
 * and the events after it are folded on top. A missing or implausible snapshot is ignored and the whole stream is
 * replayed, so a snapshot can never make an answer wrong by being absent and can only do so by being wrong in its
 * balance, which reconciliation detects.
 */
public final class WalletQueryService {

    private final EventStore events;
    private final SnapshotStore snapshots;
    private final EventSerde serde;

    /**
     * Creates the service.
     *
     * @param events    the event store port
     * @param snapshots the snapshot store port
     * @param serde     the event serde (upcasting on read)
     */
    public WalletQueryService(EventStore events, SnapshotStore snapshots, EventSerde serde) {
        this.events = events;
        this.snapshots = snapshots;
        this.serde = serde;
    }

    /**
     * The current state of a member: a usable snapshot plus the tail events, or a full replay.
     *
     * @param memberId the member id
     * @return the state; version 0 and balance 0 for a member without events
     */
    public WalletState currentState(String memberId) {
        int head = events.currentVersion(memberId);
        if (head == 0) {
            return WalletState.empty(memberId);
        }
        WalletState start = usableSnapshot(memberId, head);
        return replayFrom(memberId, start, Integer.MAX_VALUE);
    }

    /**
     * The state of a member as of a version (time travel): the fold of the first {@code version} events. A snapshot is used
     * only when its version is not above the requested version (and not above the head).
     *
     * <p>A version above the head is not an error here: the result then has the head version, and the caller compares
     * {@code state.version()} with the requested one to answer "version not found".
     *
     * @param memberId the member id
     * @param version  the version (0 gives the empty state)
     * @return the state at {@code min(version, head)}
     * @throws IllegalArgumentException for a negative version
     */
    public WalletState stateAsOf(String memberId, int version) {
        if (version < 0) {
            throw new IllegalArgumentException("version must not be negative");
        }
        if (version == 0) {
            return WalletState.empty(memberId);
        }
        int head = events.currentVersion(memberId);
        if (head == 0) {
            return WalletState.empty(memberId);
        }
        WalletState start = usableSnapshot(memberId, Math.min(head, version));
        return replayFrom(memberId, start, version);
    }

    /**
     * The state from a FULL replay of the stream, never through a snapshot (used to take a trustworthy snapshot and by
     * reconciliation-style checks).
     *
     * @param memberId the member id
     * @return the state
     */
    public WalletState fullReplay(String memberId) {
        return replayFrom(memberId, WalletState.empty(memberId), Integer.MAX_VALUE);
    }

    /**
     * Tests whether a member has at least one event.
     *
     * @param memberId the member id
     * @return true when the stream is not empty
     */
    public boolean exists(String memberId) {
        return events.currentVersion(memberId) > 0;
    }

    /** The snapshot as a starting state when its version is between 1 and {@code limit}; the empty state otherwise. */
    private WalletState usableSnapshot(String memberId, int limit) {
        Optional<Snapshot> found;
        try {
            found = snapshots.find(memberId);
        } catch (StoreException e) {
            // A snapshot is an optimisation: when it cannot be read, replay the stream instead of failing the request.
            return WalletState.empty(memberId);
        }
        if (found.isPresent()) {
            Snapshot snapshot = found.get();
            if (snapshot.version() >= 1 && snapshot.version() <= limit) {
                return new WalletState(memberId, snapshot.balance(), snapshot.version());
            }
        }
        return WalletState.empty(memberId);
    }

    /** Loads the events after the start state, keeps those up to {@code lastVersion}, upcasts and folds them. */
    private WalletState replayFrom(String memberId, WalletState start, int lastVersion) {
        List<StoredEvent> stored = events.loadStream(memberId, start.version());
        List<WalletEvent> decoded = new ArrayList<>(stored.size());
        int expected = start.version();
        for (StoredEvent event : stored) {
            if (event.version() > lastVersion) {
                break;
            }
            expected++;
            if (event.version() != expected) {
                throw new StoreException("the event stream of a member is not contiguous");
            }
            decoded.add(serde.toDomain(event));
        }
        return WalletState.rehydrate(memberId, start, decoded);
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/port/AppendOutcome.java`

`````java
package com.senior.coinledger.application.port;

/**
 * Port value: the three possible answers of {@link EventStore#append}. Sealed, so a {@code switch} must handle all of them.
 *
 * <ul>
 *   <li>{@link Appended}: the event was stored.</li>
 *   <li>{@link Duplicate}: the member already has an event with this command id (idempotency); nothing was stored.</li>
 *   <li>{@link Conflict}: another writer got there first (optimistic concurrency); nothing was stored.</li>
 * </ul>
 * A store checks Duplicate BEFORE Conflict, so a retried command whose first attempt succeeded is never reported as a conflict.
 */
public sealed interface AppendOutcome permits AppendOutcome.Appended, AppendOutcome.Duplicate, AppendOutcome.Conflict {

    /**
     * The event was stored.
     *
     * @param event the stored event
     */
    record Appended(StoredEvent event) implements AppendOutcome {
    }

    /**
     * An event with the same member and command id exists.
     *
     * @param existing the event that was stored earlier
     */
    record Duplicate(StoredEvent existing) implements AppendOutcome {
    }

    /**
     * The expected version did not match the stream.
     *
     * @param actualVersion the actual current version of the member's stream
     */
    record Conflict(int actualVersion) implements AppendOutcome {
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/port/CheckpointStore.java`

`````java
package com.senior.coinledger.application.port;

/**
 * Port: storage of named projector checkpoints (the global position up to which a projector has delivered events).
 * The wallet projector uses the name {@link #WALLET_PROJECTION}. Every method may throw {@link StoreException}.
 */
public interface CheckpointStore {

    /** The checkpoint name of the wallet projector. */
    String WALLET_PROJECTION = "wallet-projection";

    /**
     * Reads a checkpoint.
     *
     * @param name the projector name
     * @return the position, 0 when unknown
     */
    long get(String name);

    /**
     * Writes a checkpoint.
     *
     * @param name     the projector name
     * @param position the position
     */
    void set(String name, long position);

    /** Removes every checkpoint (lab reset). */
    void reset();
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/port/EventStore.java`

`````java
package com.senior.coinledger.application.port;

import java.util.List;
import java.util.Optional;

/**
 * Port: the append-only event log, the single source of truth. Implemented by the memory and the PostgreSQL adapters,
 * which must agree on every rule below.
 *
 * <p>Rules: global positions start at 1, ascend and (in memory) have no gaps; versions per member are contiguous from 1;
 * the event id is {@code EV-} plus the six-digit position ({@link StoredEvent#eventIdFor(long)}); {@code recordedAt} comes
 * from the injected clock ({@link StoredEvent#recordedAtNow(java.time.Clock)}); {@link #reset()} restarts everything,
 * including the position counter. Every method may throw {@link StoreException} for an infrastructure failure.
 */
public interface EventStore {

    /**
     * Appends one event atomically.
     *
     * @param memberId        the member id
     * @param expectedVersion the version the caller believes the stream is at (0 for no events)
     * @param event           the event to store
     * @return {@link AppendOutcome.Duplicate} when the member already has an event with this command id (checked FIRST);
     *         {@link AppendOutcome.Conflict} with the actual version when it differs from {@code expectedVersion};
     *         otherwise {@link AppendOutcome.Appended} with the event stored at {@code expectedVersion + 1}
     */
    AppendOutcome append(String memberId, int expectedVersion, NewEvent event);

    /**
     * Finds the event a command already produced.
     *
     * @param memberId  the member id
     * @param commandId the command id
     * @return the event, or empty
     */
    Optional<StoredEvent> findByCommand(String memberId, String commandId);

    /**
     * Loads a member's events after a version.
     *
     * @param memberId     the member id
     * @param afterVersion events with a version greater than this are returned
     * @return the events in ascending version order (empty for an unknown member)
     */
    List<StoredEvent> loadStream(String memberId, int afterVersion);

    /**
     * The current version of a member's stream.
     *
     * @param memberId the member id
     * @return the highest version, 0 when the member has no events
     */
    int currentVersion(String memberId);

    /**
     * Reads the global log after a position (what the projector polls).
     *
     * @param position events with a position greater than this are returned
     * @param limit    the most events to return
     * @return the events in ascending position order
     */
    List<StoredEvent> readAfter(long position, int limit);

    /**
     * The highest position in the log.
     *
     * @return the position, 0 for an empty log
     */
    long headPosition();

    /**
     * Finds one event by its id.
     *
     * @param eventId the event id
     * @return the event, or empty
     */
    Optional<StoredEvent> findByEventId(String eventId);

    /**
     * Lists every member that has at least one event.
     *
     * @return the member ids (order not specified; the caller sorts)
     */
    List<String> memberIds();

    /**
     * The most recent events (for the lab view).
     *
     * @param memberOrNull a member id, or null for every member
     * @param limit        the most events to return (the LAST {@code limit} events)
     * @return those events, oldest first
     */
    List<StoredEvent> recent(String memberOrNull, int limit);

    /** Removes every event and restarts the position counter at 1 (lab reset). */
    void reset();
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/port/HistoryEntry.java`

`````java
package com.senior.coinledger.application.port;

/**
 * Read model row: one line of a member's history, built by the projector from one (upcast) event.
 *
 * @param version      the event version
 * @param eventId      the event id
 * @param type         the event type name
 * @param points       the points moved
 * @param reason       the reason (LEGACY for an upcast legacy event)
 * @param recordedAt   the recording instant text of the event
 * @param balanceAfter the projected balance after this event
 */
public record HistoryEntry(int version, String eventId, String type, long points, String reason, String recordedAt,
                           long balanceAfter) {
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/port/NewEvent.java`

`````java
package com.senior.coinledger.application.port;

/**
 * Port value: an event about to be appended (no position, no id, no version, no time yet: the event store assigns them).
 *
 * @param type          the event type name ({@code PointsEarned} or {@code PointsRedeemed})
 * @param schemaVersion the payload schema version (1 legacy, 2 current)
 * @param payload       the payload as JSON text
 * @param commandId     the idempotency key of the command that caused the event
 */
public record NewEvent(String type, int schemaVersion, String payload, String commandId) {
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/port/ReadModelStore.java`

`````java
package com.senior.coinledger.application.port;

import java.util.List;
import java.util.Optional;

/**
 * Port: storage of the read model (the wallet row and the history rows per member) written only by the projector.
 * Every method may throw {@link StoreException}.
 */
public interface ReadModelStore {

    /**
     * Finds the projected wallet.
     *
     * @param memberId the member id
     * @return the wallet row, or empty when nothing was projected for the member
     */
    Optional<WalletView> wallet(String memberId);

    /**
     * Lists the projected history.
     *
     * @param memberId the member id
     * @return the rows ordered by version (empty when unknown)
     */
    List<HistoryEntry> history(String memberId);

    /**
     * The last projected version of a member.
     *
     * @param memberId the member id
     * @return the version, 0 when unknown
     */
    int lastVersion(String memberId);

    /**
     * Appends one history row and updates the wallet row in ONE atomic step: the wallet balance becomes
     * {@code entry.balanceAfter()} and its last version {@code entry.version()}.
     *
     * @param memberId the member id
     * @param entry    the history row
     * @throws StoreException when a row with the same member and version already exists (the primary key is the last line
     *                        of defence: a row is never silently overwritten)
     */
    void append(String memberId, HistoryEntry entry);

    /** Removes every wallet and history row (the first step of a rebuild). */
    void clear();

    /**
     * Overwrites a wallet row balance, leaving the history untouched (lab corruption).
     *
     * @param memberId the member id
     * @param balance  the wrong balance to write
     * @return true when the member had a wallet row
     */
    boolean corrupt(String memberId, long balance);

    /** Removes everything (lab reset). */
    void reset();
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/port/Snapshot.java`

`````java
package com.senior.coinledger.application.port;

/**
 * Port value: a snapshot, the folded state of a member at one version. An optimisation only: the events stay the
 * source of truth and a snapshot can be deleted at any time without changing any answer.
 *
 * @param memberId the member id
 * @param version  the version the balance is valid for
 * @param balance  the balance after that version
 */
public record Snapshot(String memberId, int version, long balance) {
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/port/SnapshotStore.java`

`````java
package com.senior.coinledger.application.port;

import java.util.Optional;

/**
 * Port: storage of snapshots (at most one per member). A snapshot is a cache of a fold, never a source of truth.
 * Every method may throw {@link StoreException}.
 */
public interface SnapshotStore {

    /**
     * Finds a member's snapshot.
     *
     * @param memberId the member id
     * @return the snapshot, or empty
     */
    Optional<Snapshot> find(String memberId);

    /**
     * Saves a snapshot, replacing the member's previous one.
     *
     * @param snapshot the snapshot
     */
    void save(Snapshot snapshot);

    /**
     * Deletes one member's snapshot.
     *
     * @param memberId the member id
     * @return the number of snapshots deleted (0 or 1)
     */
    int deleteOne(String memberId);

    /**
     * Deletes every snapshot.
     *
     * @return the number deleted
     */
    int deleteAll();

    /** Removes everything (lab reset). */
    void reset();
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/port/StoreException.java`

`````java
package com.senior.coinledger.application.port;

/**
 * Infrastructure failure of a port (unchecked): the store could not do its job (connection lost, constraint violated
 * where the code promised it could not be, corrupt stream). The web layer answers 500 {@code internal_error}.
 *
 * <p>The message must never contain a password, a connection URL with credentials or a stack; implementations wrap the
 * cause but pass only a neutral text.
 */
public class StoreException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message a neutral description
     */
    public StoreException(String message) {
        super(message);
    }

    /**
     * Creates the exception with a cause.
     *
     * @param message a neutral description
     * @param cause   the underlying failure
     */
    public StoreException(String message, Throwable cause) {
        super(message, cause);
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/port/StoredEvent.java`

`````java
package com.senior.coinledger.application.port;

import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/**
 * Port value: an event as the store holds it (the immutable fact plus its place in the log).
 *
 * <p>The two static helpers give every store implementation the same id and time format, so that the memory store and the
 * database store cannot drift apart.
 *
 * @param position      the global position in the log (from 1, ascending)
 * @param eventId       {@code EV-} plus the position as six digits
 * @param memberId      the member (aggregate) id
 * @param version       the per-member version (contiguous from 1)
 * @param schemaVersion the payload schema version the row was written with (never rewritten)
 * @param type          the event type name
 * @param payload       the raw stored JSON text
 * @param commandId     the idempotency key of the causing command
 * @param recordedAt    UTC ISO-8601 instant with seconds, from the application clock at append time
 */
public record StoredEvent(long position, String eventId, String memberId, int version, int schemaVersion, String type,
                          String payload, String commandId, String recordedAt) {

    /**
     * The event id of a global position.
     *
     * @param position the global position (at least 1)
     * @return for example {@code EV-000001}
     */
    public static String eventIdFor(long position) {
        return String.format(Locale.ROOT, "EV-%06d", position);
    }

    /**
     * The {@code recordedAt} text for the current instant of a clock.
     *
     * @param clock the application clock
     * @return an ISO-8601 UTC instant truncated to seconds, for example {@code 2026-01-01T00:00:05Z}
     */
    public static String recordedAtNow(Clock clock) {
        return DateTimeFormatter.ISO_INSTANT.format(clock.instant().truncatedTo(ChronoUnit.SECONDS));
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/application/port/WalletView.java`

`````java
package com.senior.coinledger.application.port;

/**
 * Read model row: the projected wallet of one member (eventually consistent with the event store).
 *
 * @param memberId    the member id
 * @param balance     the projected balance
 * @param lastVersion the last event version that was projected
 */
public record WalletView(String memberId, long balance, int lastVersion) {
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/config/ClockConfig.java`

`````java
package com.senior.coinledger.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Composition root (config): the single time source of the app. The event store stamps {@code recordedAt} from this
 * {@link Clock} (UTC), so tests can substitute a fixed one and no class calls {@code Instant.now()} directly. Timestamps in JSON
 * are Strings: the {@code Instant} truncated to seconds and formatted with {@code ISO_INSTANT}.
 */
@Configuration(proxyBeanMethods = false)
public class ClockConfig {

    /**
     * The UTC system clock.
     *
     * @return the clock bean
     */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/config/CoinLedgerProperties.java`

`````java
package com.senior.coinledger.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Composition root (config): typed view of the {@code coinledger.*} properties. Defaults live in
 * {@code application.properties}; the records only describe the shape, and every range and cross-field rule is enforced by
 * {@link StartupChecks} BEFORE any bean is created. Registered by {@code @ConfigurationPropertiesScan} on the application class.
 *
 * <p>The database password is bound here (from the environment variable {@code CL_DB_PASSWORD} through
 * {@code coinledger.db.password}) and must never leave this object: {@link Db#toString()} hides it, so no log line or exception
 * message that prints the properties can leak it.
 *
 * @param storage    {@code memory} or {@code jdbc}
 * @param projection the projector settings
 * @param snapshot   the snapshot settings
 * @param lab        the lab switch
 * @param db         the database settings (used only in storage mode jdbc)
 */
@ConfigurationProperties("coinledger")
public record CoinLedgerProperties(String storage, Projection projection, Snapshot snapshot, Lab lab, Db db) {

    /**
     * The projector settings.
     *
     * @param mode   {@code auto} (a worker thread polls) or {@code manual} (only the lab step endpoint projects)
     * @param pollMs the worker's pause between passes, 10..5000
     * @param batch  events per pass and per rebuild batch, 1..1000
     */
    public record Projection(String mode, int pollMs, int batch) {
    }

    /**
     * The snapshot settings.
     *
     * @param every a snapshot is saved when the version is a multiple of this value; 0 turns snapshots off; 0..1000
     */
    public record Snapshot(int every) {
    }

    /**
     * The lab switch.
     *
     * @param enabled true exposes {@code /lab/**} (guarded, loopback only)
     */
    public record Lab(boolean enabled) {
    }

    /**
     * The database settings.
     *
     * @param url      the JDBC URL (loopback only, no credentials in it)
     * @param user     the database user
     * @param password the database password, from the environment only
     */
    public record Db(String url, String user, String password) {

        /**
         * Describes the settings without the password.
         *
         * @return a text that never contains the password
         */
        @Override
        public String toString() {
            return "Db[url=" + url + ", user=" + user + ", password=<hidden>]";
        }
    }

    /**
     * Returns the storage mode for reporting and wiring.
     *
     * @return the configured mode, {@code memory} when absent
     */
    public String storageMode() {
        return storage == null ? "memory" : storage;
    }

    /**
     * Returns the projection mode.
     *
     * @return the configured mode, {@code auto} when absent
     */
    public String projectionMode() {
        return projection == null || projection.mode() == null ? "auto" : projection.mode();
    }

    /**
     * Returns the worker poll interval.
     *
     * @return milliseconds, 100 when absent
     */
    public int pollMs() {
        return projection == null || projection.pollMs() == 0 ? 100 : projection.pollMs();
    }

    /**
     * Returns the batch size.
     *
     * @return events per pass, 100 when absent
     */
    public int batch() {
        return projection == null || projection.batch() == 0 ? 100 : projection.batch();
    }

    /**
     * Returns the snapshot interval.
     *
     * @return the interval, 0 (off) when absent; the shipped default in {@code application.properties} is 5
     */
    public int snapshotEvery() {
        return snapshot == null ? 0 : snapshot.every();
    }

    /**
     * Tells whether the lab endpoints are on.
     *
     * @return false when the lab block is absent
     */
    public boolean labEnabled() {
        return lab != null && lab.enabled();
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/config/JdbcWiring.java`

`````java
package com.senior.coinledger.config;

import java.time.Clock;

import javax.sql.DataSource;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.coinledger.adapter.jdbc.JdbcCheckpointStore;
import com.senior.coinledger.adapter.jdbc.JdbcEventStore;
import com.senior.coinledger.adapter.jdbc.JdbcReadModelStore;
import com.senior.coinledger.adapter.jdbc.JdbcSchema;
import com.senior.coinledger.adapter.jdbc.JdbcSnapshotStore;
import com.senior.coinledger.application.port.CheckpointStore;
import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.ReadModelStore;
import com.senior.coinledger.application.port.SnapshotStore;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

/**
 * Composition root (config): the PostgreSQL adapter set, created ONLY when {@code coinledger.storage=jdbc}. In memory mode no
 * {@code DataSource} exists at all: the DataSource auto-configuration is excluded on the application class and the pool is built
 * here, by hand, from the typed properties.
 *
 * <ul>
 *   <li>The pool: HikariCP, at most 10 connections, {@code connectionTimeout} 3000 ms, so a database that is down fails the
 *       start fast instead of hanging. The URL and the user come from {@code coinledger.db.*}; the password only from the
 *       environment variable {@code CL_DB_PASSWORD} (through {@code coinledger.db.password}). It is handed to the pool and
 *       nowhere else: never logged, never part of a message.</li>
 *   <li>ONE {@code DataSource} feeds both the {@code JdbcClient} and the {@code TransactionTemplate}
 *       ({@code DataSourceTransactionManager}), so a transaction opened by the template is the one the client's statements run
 *       in.</li>
 *   <li>The schema script ({@code JdbcSchema}, idempotent) runs once at startup, before any adapter exists.</li>
 * </ul>
 *
 * <p>Each adapter constructor call sits in ONE private factory method, so a different constructor shape is a one-line change.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "coinledger.storage", havingValue = "jdbc")
public class JdbcWiring {

    private static final int MAX_POOL_SIZE = 10;
    private static final long CONNECTION_TIMEOUT_MS = 3000L;

    /**
     * The connection pool.
     *
     * @param props the bound properties (URL, user, password)
     * @return the pool; it connects at creation, so an unreachable database refuses the start
     */
    @Bean(destroyMethod = "close")
    public HikariDataSource coinLedgerDataSource(CoinLedgerProperties props) {
        CoinLedgerProperties.Db db = props.db();
        HikariConfig config = new HikariConfig();
        config.setPoolName("coinledger");
        config.setJdbcUrl(db.url());
        config.setUsername(db.user());
        config.setPassword(db.password());
        config.setMaximumPoolSize(MAX_POOL_SIZE);
        config.setConnectionTimeout(CONNECTION_TIMEOUT_MS);
        return new HikariDataSource(config);
    }

    /**
     * The JDBC client over the pool.
     *
     * @param dataSource the pool
     * @return the client
     */
    @Bean
    public JdbcClient coinLedgerJdbcClient(DataSource dataSource) {
        return JdbcClient.create(dataSource);
    }

    /**
     * The transaction template over the SAME pool.
     *
     * @param dataSource the pool
     * @return the template
     */
    @Bean
    public TransactionTemplate coinLedgerTransactions(DataSource dataSource) {
        return new TransactionTemplate(new DataSourceTransactionManager(dataSource));
    }

    /**
     * Applies the idempotent schema script (the bean's {@code afterPropertiesSet} runs it once, at startup).
     *
     * @param jdbc the JDBC client
     * @return the schema applier
     */
    @Bean
    public JdbcSchema jdbcSchema(JdbcClient jdbc) {
        return newSchema(jdbc);
    }

    /**
     * The PostgreSQL event store.
     *
     * @param jdbc         the JDBC client
     * @param transactions the transaction template
     * @param clock        the time source for {@code recordedAt}
     * @return the store
     */
    @Bean
    @DependsOn("jdbcSchema")
    public EventStore eventStore(JdbcClient jdbc, TransactionTemplate transactions, Clock clock) {
        return newEventStore(jdbc, transactions, clock);
    }

    /**
     * The PostgreSQL snapshot store.
     *
     * @param jdbc the JDBC client
     * @return the store
     */
    @Bean
    @DependsOn("jdbcSchema")
    public SnapshotStore snapshotStore(JdbcClient jdbc) {
        return newSnapshotStore(jdbc);
    }

    /**
     * The PostgreSQL read model store.
     *
     * @param jdbc         the JDBC client
     * @param transactions the transaction template
     * @return the store
     */
    @Bean
    @DependsOn("jdbcSchema")
    public ReadModelStore readModelStore(JdbcClient jdbc, TransactionTemplate transactions) {
        return newReadModelStore(jdbc, transactions);
    }

    /**
     * The PostgreSQL checkpoint store.
     *
     * @param jdbc the JDBC client
     * @return the store
     */
    @Bean
    @DependsOn("jdbcSchema")
    public CheckpointStore checkpointStore(JdbcClient jdbc) {
        return newCheckpointStore(jdbc);
    }

    private static JdbcSchema newSchema(JdbcClient jdbc) {
        return new JdbcSchema(jdbc);
    }

    private static EventStore newEventStore(JdbcClient jdbc, TransactionTemplate transactions, Clock clock) {
        return new JdbcEventStore(jdbc, transactions, clock);
    }

    private static SnapshotStore newSnapshotStore(JdbcClient jdbc) {
        return new JdbcSnapshotStore(jdbc);
    }

    private static ReadModelStore newReadModelStore(JdbcClient jdbc, TransactionTemplate transactions) {
        return new JdbcReadModelStore(jdbc, transactions);
    }

    private static CheckpointStore newCheckpointStore(JdbcClient jdbc) {
        return new JdbcCheckpointStore(jdbc);
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/config/MemoryWiring.java`

`````java
package com.senior.coinledger.config;

import java.time.Clock;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.senior.coinledger.adapter.memory.InMemoryCheckpointStore;
import com.senior.coinledger.adapter.memory.InMemoryEventStore;
import com.senior.coinledger.adapter.memory.InMemoryReadModelStore;
import com.senior.coinledger.adapter.memory.InMemorySnapshotStore;
import com.senior.coinledger.application.port.CheckpointStore;
import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.ReadModelStore;
import com.senior.coinledger.application.port.SnapshotStore;

/**
 * Composition root (config): the in-memory adapter set, the DEFAULT ({@code coinledger.storage=memory}, also when the property
 * is absent). Exactly one adapter set exists in either mode; the set that is not chosen is never even instantiated. No
 * {@code DataSource} exists in this mode: the DataSource auto-configuration is excluded on the application class and the pool is
 * built by hand in {@link JdbcWiring}.
 *
 * <p>ASSUMED constructor shapes (author E2): {@code InMemoryEventStore(Clock)} and no-argument constructors for the other
 * three. Each constructor call sits in ONE private factory method, so a different shape is a one-line change.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "coinledger.storage", havingValue = "memory", matchIfMissing = true)
public class MemoryWiring {

    /**
     * The in-memory event store.
     *
     * @param clock the time source for {@code recordedAt}
     * @return the store
     */
    @Bean
    public EventStore eventStore(Clock clock) {
        return newEventStore(clock);
    }

    /**
     * The in-memory snapshot store.
     *
     * @return the store
     */
    @Bean
    public SnapshotStore snapshotStore() {
        return newSnapshotStore();
    }

    /**
     * The in-memory read model store.
     *
     * @return the store
     */
    @Bean
    public ReadModelStore readModelStore() {
        return newReadModelStore();
    }

    /**
     * The in-memory checkpoint store.
     *
     * @return the store
     */
    @Bean
    public CheckpointStore checkpointStore() {
        return newCheckpointStore();
    }

    private static EventStore newEventStore(Clock clock) {
        return new InMemoryEventStore(clock);
    }

    private static SnapshotStore newSnapshotStore() {
        return new InMemorySnapshotStore();
    }

    private static ReadModelStore newReadModelStore() {
        return new InMemoryReadModelStore();
    }

    private static CheckpointStore newCheckpointStore() {
        return new InMemoryCheckpointStore();
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/config/ProjectionWorkerLifecycle.java`

`````java
package com.senior.coinledger.config;

import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import com.senior.coinledger.application.ProjectionWorker;

/**
 * Composition root (config): starts and stops the projection worker with the application context. The thread is NEVER started in
 * a constructor (a half-built object must not run a thread) and only in mode {@code coinledger.projection.mode=auto}; in
 * {@code manual} mode no thread exists and only the lab step endpoint projects. On shutdown the worker is interrupted and joined
 * with a bounded wait (see {@code ProjectionWorker.stop}), so a test context that closes never leaves a thread behind.
 *
 * <p>The phase is the default (last to start, first to stop): the web server is already answering when the projector starts, and
 * the projector is gone before the stores are released.
 */
@Component
public class ProjectionWorkerLifecycle implements SmartLifecycle {

    private final ProjectionWorker worker;
    private final CoinLedgerProperties props;
    private volatile boolean started;

    /**
     * Creates the lifecycle bean.
     *
     * @param worker the projection worker
     * @param props  the bound properties (the projection mode)
     */
    public ProjectionWorkerLifecycle(ProjectionWorker worker, CoinLedgerProperties props) {
        this.worker = worker;
        this.props = props;
    }

    @Override
    public void start() {
        if ("auto".equals(props.projectionMode())) {
            worker.start();
            started = true;
        }
    }

    @Override
    public void stop() {
        if (started) {
            worker.stop();
            started = false;
        }
    }

    @Override
    public boolean isRunning() {
        return started;
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/config/ServiceWiring.java`

`````java
package com.senior.coinledger.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.senior.coinledger.application.EventSerde;
import com.senior.coinledger.application.ProjectionService;
import com.senior.coinledger.application.ProjectionWorker;
import com.senior.coinledger.application.ReconciliationService;
import com.senior.coinledger.application.SnapshotService;
import com.senior.coinledger.application.WalletCommandHandler;
import com.senior.coinledger.application.WalletQueryService;
import com.senior.coinledger.application.port.CheckpointStore;
import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.ReadModelStore;
import com.senior.coinledger.application.port.SnapshotStore;

/**
 * Composition root (config): creates the application services as beans. The services are plain classes with constructor
 * injection and carry no Spring annotation, so the domain and the use cases can be read, and tested, without a framework; THIS
 * class is the one place that knows how they are put together. The ports ({@code EventStore}, {@code SnapshotStore},
 * {@code ReadModelStore}, {@code CheckpointStore}) come from {@link MemoryWiring} or {@link JdbcWiring}: the services never learn
 * which adapter set runs underneath.
 *
 * <p>Every constructor call sits in its own bean method, so a changed constructor of a service is a one-line change here. The
 * projection worker bean exists in BOTH modes (the lab pauses and resumes it, and in manual mode that only flips a flag); the
 * thread itself is started by {@link ProjectionWorkerLifecycle}, and only in mode {@code auto}.
 */
@Configuration(proxyBeanMethods = false)
public class ServiceWiring {

    /**
     * Reads and writes event payloads (schema versions, upcasting).
     *
     * @return the serde
     */
    @Bean
    public EventSerde eventSerde() {
        return new EventSerde();
    }

    /**
     * The strongly consistent read path (snapshot plus tail, or a full replay).
     *
     * @param events    the event store port
     * @param snapshots the snapshot store port
     * @param serde     the serde
     * @return the query service
     */
    @Bean
    public WalletQueryService walletQueryService(EventStore events, SnapshotStore snapshots, EventSerde serde) {
        return new WalletQueryService(events, snapshots, serde);
    }

    /**
     * Decides when to snapshot and takes snapshots.
     *
     * @param snapshots the snapshot store port
     * @param query     the query service
     * @param props     the bound properties (the snapshot interval)
     * @return the snapshot service
     */
    @Bean
    public SnapshotService snapshotService(SnapshotStore snapshots, WalletQueryService query,
                                           CoinLedgerProperties props) {
        return new SnapshotService(snapshots, query, props.snapshotEvery());
    }

    /**
     * The write side: load the aggregate, decide, append.
     *
     * @param events    the event store port
     * @param serde     the serde
     * @param query     the query service
     * @param snapshots the snapshot service
     * @return the command handler
     */
    @Bean
    public WalletCommandHandler walletCommandHandler(EventStore events, EventSerde serde, WalletQueryService query,
                                                     SnapshotService snapshots) {
        return new WalletCommandHandler(events, serde, query, snapshots);
    }

    /**
     * The projector: builds the read model from the event store.
     *
     * @param events      the event store port
     * @param readModel   the read model port
     * @param checkpoints the checkpoint port
     * @param serde       the serde
     * @param props       the bound properties (the rebuild batch)
     * @return the projection service
     */
    @Bean
    public ProjectionService projectionService(EventStore events, ReadModelStore readModel, CheckpointStore checkpoints,
                                               EventSerde serde, CoinLedgerProperties props) {
        return new ProjectionService(events, readModel, checkpoints, serde, props.batch());
    }

    /**
     * The polling loop around the projector (not started here).
     *
     * @param projection the projection service
     * @param props      the bound properties (batch and poll interval)
     * @return the worker
     */
    @Bean
    public ProjectionWorker projectionWorker(ProjectionService projection, CoinLedgerProperties props) {
        return new ProjectionWorker(projection, props.batch(), props.pollMs());
    }

    /**
     * Proves that events, projection and snapshots agree.
     *
     * @param events    the event store port
     * @param readModel the read model port
     * @param snapshots the snapshot store port
     * @param serde     the serde
     * @return the reconciliation service
     */
    @Bean
    public ReconciliationService reconciliationService(EventStore events, ReadModelStore readModel,
                                                       SnapshotStore snapshots, EventSerde serde) {
        return new ReconciliationService(events, readModel, snapshots, serde);
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/config/StartupChecks.java`

`````java
package com.senior.coinledger.config;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.context.EnvironmentAware;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Composition root (config): refuses to start with an unsafe or inconsistent configuration; Spring Boot then exits non-zero.
 * Messages name the PROPERTY (or the environment variable) and never a value. The refusals (brief section 4.5), in this order:
 * <ul>
 *   <li>{@code coinledger.storage} other than {@code memory} or {@code jdbc};</li>
 *   <li>{@code coinledger.projection.mode} other than {@code auto} or {@code manual};</li>
 *   <li>{@code coinledger.projection.poll-ms} outside 10..5000, {@code coinledger.projection.batch} outside 1..1000,
 *       {@code coinledger.snapshot.every} outside 0..1000, or any of them not a number;</li>
 *   <li>{@code server.address} other than {@code 127.0.0.1} (a missing value would bind every interface and is refused too);</li>
 *   <li>storage {@code jdbc} with an empty database password (the message names the environment variable
 *       {@code CL_DB_PASSWORD}), or with a URL that is not {@code jdbc:postgresql://127.0.0.1:<port>/<db>[?...]} or
 *       {@code jdbc:postgresql://localhost:<port>/<db>[?...]} (loopback only, port 1..65535, no user info, no credentials in the
 *       query).</li>
 * </ul>
 * The rules are the static {@link #check} method, which needs no Spring and is tested with plain JUnit.
 *
 * <p>WHY a {@link BeanFactoryPostProcessor}: it runs after the bean definitions are loaded and BEFORE the first singleton is
 * created. A plain bean would be created in registration order, after the adapters and services: with
 * {@code coinledger.storage=bogus} neither adapter set exists, and the wiring of the first service would fail with an anonymous
 * "no qualifying bean" error before the refusal that names the property was ever reached. The values are read from the
 * {@link Environment} (the same property sources and relaxed names that the binder and {@code @ConditionalOnProperty} use), so
 * no other bean is needed yet.
 */
@Component
public class StartupChecks implements BeanFactoryPostProcessor, EnvironmentAware {

    private static final Set<String> STORAGE_MODES = Set.of("memory", "jdbc");
    private static final Set<String> PROJECTION_MODES = Set.of("auto", "manual");
    private static final Pattern DATABASE_PATH = Pattern.compile("^/[A-Za-z0-9_.-]+$");

    private Environment environment;

    @Override
    public void setEnvironment(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) {
        check(environment.getProperty("coinledger.storage"),
                environment.getProperty("coinledger.projection.mode"),
                environment.getProperty("coinledger.projection.poll-ms"),
                environment.getProperty("coinledger.projection.batch"),
                environment.getProperty("coinledger.snapshot.every"),
                environment.getProperty("server.address"),
                environment.getProperty("coinledger.db.password"),
                environment.getProperty("coinledger.db.url"));
    }

    /**
     * Runs every rule; the first violation throws.
     *
     * @param storage       the value of {@code coinledger.storage}
     * @param projectionMode the value of {@code coinledger.projection.mode}
     * @param pollMs        the raw value of {@code coinledger.projection.poll-ms}
     * @param batch         the raw value of {@code coinledger.projection.batch}
     * @param snapshotEvery the raw value of {@code coinledger.snapshot.every}
     * @param serverAddress the value of {@code server.address}
     * @param dbPassword    the value of {@code coinledger.db.password} (only its presence is examined, it is never echoed)
     * @param dbUrl         the value of {@code coinledger.db.url}
     * @throws IllegalStateException with a message that names the property and never a value
     */
    public static void check(String storage, String projectionMode, String pollMs, String batch, String snapshotEvery,
                             String serverAddress, String dbPassword, String dbUrl) {
        require(storage != null && STORAGE_MODES.contains(storage), "coinledger.storage must be memory or jdbc");
        require(projectionMode != null && PROJECTION_MODES.contains(projectionMode),
                "coinledger.projection.mode must be auto or manual");
        require(inRange(pollMs, 10, 5000), "coinledger.projection.poll-ms must be a number between 10 and 5000");
        require(inRange(batch, 1, 1000), "coinledger.projection.batch must be a number between 1 and 1000");
        require(inRange(snapshotEvery, 0, 1000), "coinledger.snapshot.every must be a number between 0 and 1000");
        require("127.0.0.1".equals(serverAddress), "server.address must be 127.0.0.1: CoinLedger is a local lab");
        if ("jdbc".equals(storage)) {
            require(dbPassword != null && !dbPassword.isBlank(),
                    "coinledger.storage=jdbc needs the database password in the environment variable CL_DB_PASSWORD");
            require(isLoopbackJdbcUrl(dbUrl),
                    "coinledger.db.url must be jdbc:postgresql://127.0.0.1:<port>/<database> or "
                            + "jdbc:postgresql://localhost:<port>/<database> (loopback only, no credentials in the URL)");
        }
    }

    /**
     * Tells whether a JDBC URL is a loopback PostgreSQL URL: prefix {@code jdbc:postgresql:}, host {@code 127.0.0.1} or
     * {@code localhost}, an explicit port 1..65535, a single simple database name as the path, no user info, no fragment, and
     * no {@code user} or {@code password} parameter in the query. A comma separated multi-host URL has no single host and is
     * refused.
     *
     * @param url the candidate, may be null
     * @return true when acceptable
     */
    public static boolean isLoopbackJdbcUrl(String url) {
        String prefix = "jdbc:postgresql:";
        if (url == null || !url.startsWith(prefix)) {
            return false;
        }
        URI uri;
        try {
            uri = new URI("postgresql:" + url.substring(prefix.length()));
        } catch (URISyntaxException e) {
            return false;
        }
        String host = uri.getHost();
        String path = uri.getRawPath();
        boolean hostOk = host != null && ("127.0.0.1".equals(host) || "localhost".equalsIgnoreCase(host));
        return hostOk
                && uri.getRawUserInfo() == null
                && uri.getPort() >= 1 && uri.getPort() <= 65_535
                && path != null && DATABASE_PATH.matcher(path).matches()
                && uri.getRawFragment() == null
                && !hasCredentialParameter(uri.getRawQuery());
    }

    private static boolean hasCredentialParameter(String rawQuery) {
        if (rawQuery == null) {
            return false;
        }
        for (String pair : rawQuery.split("&", -1)) {
            int equals = pair.indexOf('=');
            String name = (equals < 0 ? pair : pair.substring(0, equals)).strip().toLowerCase(Locale.ROOT);
            if ("user".equals(name) || "password".equals(name)) {
                return true;
            }
        }
        return false;
    }

    /** True for a plain decimal integer (no sign, no spaces) within the range. */
    private static boolean inRange(String raw, int min, int max) {
        if (raw == null || !raw.matches("[0-9]{1,9}")) {
            return false;
        }
        int value = Integer.parseInt(raw);
        return value >= min && value <= max;
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/domain/DomainException.java`

`````java
package com.senior.coinledger.domain;

/**
 * Base type of every business-rule violation of the wallet aggregate (domain exception, unchecked).
 *
 * <p>A domain exception means "the command was understood but the rules forbid it". It never carries an infrastructure
 * cause; the web layer maps each subclass to one HTTP status and error code.
 */
public abstract class DomainException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message a human readable text (never a secret, never a stack)
     */
    protected DomainException(String message) {
        super(message);
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/domain/InsufficientPointsException.java`

`````java
package com.senior.coinledger.domain;

/**
 * Domain exception: a redeem asks for more points than the wallet holds (HTTP 422 {@code insufficient_points}). This is the
 * invariant "the balance never goes below zero".
 */
public final class InsufficientPointsException extends DomainException {

    private static final long serialVersionUID = 1L;

    private final long balance;
    private final long requested;

    /**
     * Creates the exception.
     *
     * @param balance   the balance at decision time
     * @param requested the points the command wanted to redeem
     */
    public InsufficientPointsException(long balance, long requested) {
        super("cannot redeem " + requested + " points, the balance is " + balance);
        this.balance = balance;
        this.requested = requested;
    }

    /**
     * The balance the decision was taken against.
     *
     * @return the balance
     */
    public long balance() {
        return balance;
    }

    /**
     * The points the command asked for.
     *
     * @return the requested points
     */
    public long requested() {
        return requested;
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/domain/InvalidPointsException.java`

`````java
package com.senior.coinledger.domain;

/**
 * Domain exception: the number of points of a command is outside {@link WalletRules#MIN_POINTS}..{@link WalletRules#MAX_POINTS}
 * (HTTP 422 {@code invalid_points}).
 */
public final class InvalidPointsException extends DomainException {

    private static final long serialVersionUID = 1L;

    private final long points;

    /**
     * Creates the exception.
     *
     * @param points the rejected value
     */
    public InvalidPointsException(long points) {
        super("points must be between " + WalletRules.MIN_POINTS + " and " + WalletRules.MAX_POINTS);
        this.points = points;
    }

    /**
     * The rejected value.
     *
     * @return the points that were refused
     */
    public long points() {
        return points;
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/domain/PointsEarned.java`

`````java
package com.senior.coinledger.domain;

/**
 * Domain event: the member earned points (adds to the balance).
 *
 * @param points the points earned
 * @param reason the business reason
 */
public record PointsEarned(long points, String reason) implements WalletEvent {
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/domain/PointsRedeemed.java`

`````java
package com.senior.coinledger.domain;

/**
 * Domain event: the member redeemed points (subtracts from the balance).
 *
 * @param points the points redeemed
 * @param reason the business reason
 */
public record PointsRedeemed(long points, String reason) implements WalletEvent {
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/domain/WalletEvent.java`

`````java
package com.senior.coinledger.domain;

/**
 * Domain event of the wallet aggregate: an immutable fact that already happened, named in the past tense.
 *
 * <p>The event is the CURRENT-schema shape (points and reason). Older stored shapes are upcast to this type on read
 * by the application layer; the domain never sees a legacy shape. The interface is sealed so that every
 * {@code switch} over events is checked for completeness by the compiler.
 */
public sealed interface WalletEvent permits PointsEarned, PointsRedeemed {

    /**
     * The number of points this event moves (always positive; the event type gives the sign).
     *
     * @return the points
     */
    long points();

    /**
     * The business reason of the movement ({@link WalletRules#LEGACY_REASON} for upcast legacy events).
     *
     * @return the reason text
     */
    String reason();
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/domain/WalletRules.java`

`````java
package com.senior.coinledger.domain;

import java.util.regex.Pattern;

/**
 * The business rules of the wallet (domain service of pure static functions).
 *
 * <p>A decision takes the current state and a request and either returns the event that now happens or throws a
 * {@link DomainException}. No I/O, no clock, no ids: the same inputs always give the same answer, which is what makes
 * given-when-then tests trivial. Also owns the id and text formats of the contract.
 */
public final class WalletRules {

    /** Smallest points value of one command. */
    public static final long MIN_POINTS = 1;

    /** Largest points value of one command. */
    public static final long MAX_POINTS = 1_000_000;

    /** The reason used when a command gives none. */
    public static final String DEFAULT_REASON = "UNSPECIFIED";

    /** The reason of an event upcast from the legacy schema. */
    public static final String LEGACY_REASON = "LEGACY";

    private static final Pattern MEMBER_ID = Pattern.compile("M[0-9]{1,6}");
    private static final Pattern REASON = Pattern.compile("[A-Za-z0-9 _.-]{1,40}");
    private static final Pattern COMMAND_ID = Pattern.compile("[A-Za-z0-9_-]{1,64}");

    private WalletRules() {
    }

    /**
     * Decides an earn command.
     *
     * @param state  the current state (not consulted: earning never fails on the balance)
     * @param points the points requested
     * @param reason the reason, or null for {@link #DEFAULT_REASON}
     * @return the event that happens
     * @throws InvalidPointsException   when the points are outside the range
     * @throws IllegalArgumentException when a non-null reason does not match the reason format (the web layer validates first)
     */
    public static WalletEvent decideEarn(WalletState state, long points, String reason) {
        requirePointsInRange(points);
        return new PointsEarned(points, resolveReason(reason));
    }

    /**
     * Decides a redeem command.
     *
     * @param state  the current state
     * @param points the points requested
     * @param reason the reason, or null for {@link #DEFAULT_REASON}
     * @return the event that happens
     * @throws InvalidPointsException      when the points are outside the range
     * @throws InsufficientPointsException when the points are greater than the balance (the balance never goes below zero)
     * @throws IllegalArgumentException    when a non-null reason does not match the reason format
     */
    public static WalletEvent decideRedeem(WalletState state, long points, String reason) {
        requirePointsInRange(points);
        if (points > state.balance()) {
            throw new InsufficientPointsException(state.balance(), points);
        }
        return new PointsRedeemed(points, resolveReason(reason));
    }

    /**
     * Checks the points range only (used by callers that must report {@code invalid_points} before any other check).
     *
     * @param points the points
     * @throws InvalidPointsException when outside {@link #MIN_POINTS}..{@link #MAX_POINTS}
     */
    public static void requirePointsInRange(long points) {
        if (points < MIN_POINTS || points > MAX_POINTS) {
            throw new InvalidPointsException(points);
        }
    }

    /**
     * Tests a member id.
     *
     * @param value the candidate
     * @return true for {@code M} plus one to six digits
     */
    public static boolean validMemberId(String value) {
        return value != null && MEMBER_ID.matcher(value).matches();
    }

    /**
     * Tests a reason.
     *
     * @param value the candidate
     * @return true for 1..40 characters of letters, digits, space, underscore, dot and hyphen
     */
    public static boolean validReason(String value) {
        return value != null && REASON.matcher(value).matches();
    }

    /**
     * Tests a command id (idempotency key).
     *
     * @param value the candidate
     * @return true for 1..64 characters of letters, digits, underscore and hyphen
     */
    public static boolean validCommandId(String value) {
        return value != null && COMMAND_ID.matcher(value).matches();
    }

    private static String resolveReason(String reason) {
        if (reason == null) {
            return DEFAULT_REASON;
        }
        if (!validReason(reason)) {
            throw new IllegalArgumentException("the reason does not match the reason format");
        }
        return reason;
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/domain/WalletState.java`

`````java
package com.senior.coinledger.domain;

import java.util.List;

/**
 * Aggregate state of one member's wallet: the fold of the member's events (a value object, immutable).
 *
 * <p>The state is never stored as the source of truth; it is always recomputed from events (optionally starting from a
 * snapshot). {@link #apply(WalletEvent)} only records what happened and NEVER validates: validation belongs to the
 * decision ({@link WalletRules}), before the event exists. That is what lets history written under older rules be
 * replayed without being rejected.
 *
 * @param memberId the member id
 * @param balance  the points held after the last applied event
 * @param version  the number of events applied (0 for a member without events)
 */
public record WalletState(String memberId, long balance, int version) {

    /**
     * The state of a member without events.
     *
     * @param memberId the member id
     * @return balance 0, version 0
     */
    public static WalletState empty(String memberId) {
        return new WalletState(memberId, 0L, 0);
    }

    /**
     * Applies one event: earned adds, redeemed subtracts, the version grows by one. Never validates.
     *
     * @param event the event
     * @return the next state
     */
    public WalletState apply(WalletEvent event) {
        long next = switch (event) {
            case PointsEarned earned -> balance + earned.points();
            case PointsRedeemed redeemed -> balance - redeemed.points();
        };
        return new WalletState(memberId, next, version + 1);
    }

    /**
     * Folds events onto a starting state (a snapshot or the empty state).
     *
     * @param memberId the member id (used when {@code from} is null)
     * @param from     the starting state, or null for the empty state
     * @param events   the events AFTER the starting state, in version order
     * @return the resulting state
     * @throws IllegalArgumentException when {@code from} belongs to another member
     */
    public static WalletState rehydrate(String memberId, WalletState from, List<? extends WalletEvent> events) {
        WalletState state = from == null ? empty(memberId) : from;
        if (!state.memberId().equals(memberId)) {
            throw new IllegalArgumentException("the starting state belongs to another member");
        }
        for (WalletEvent event : events) {
            state = state.apply(event);
        }
        return state;
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/web/ApiException.java`

`````java
package com.senior.coinledger.web;

/**
 * Web layer: a failure the web layer itself detects (a malformed request, an unknown lab id, a refused lab parameter). It
 * carries the HTTP status and the contract error code; {@link ApiExceptionHandler} turns it into the contract error body
 * {@code {"status":..,"error":"..","message":".."}}. Failures of the business code (domain and application exceptions) are
 * NOT converted into this class: the handler maps them by type, so the application layer stays free of HTTP.
 */
public class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int status;
    private final String code;

    /**
     * Creates a failure with the standard message of its code.
     *
     * @param status the HTTP status
     * @param code   the contract error code
     */
    public ApiException(int status, String code) {
        this(status, code, ApiJson.standardMessage(code));
    }

    /**
     * Creates a failure with an explicit message.
     *
     * @param status  the HTTP status
     * @param code    the contract error code
     * @param message the message of the error body (never a secret, never a stack trace)
     */
    public ApiException(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    /**
     * Returns the HTTP status.
     *
     * @return the status
     */
    public int status() {
        return status;
    }

    /**
     * Returns the contract error code.
     *
     * @return the code
     */
    public String code() {
        return code;
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/web/ApiExceptionHandler.java`

`````java
package com.senior.coinledger.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.senior.coinledger.application.CommandConflictException;
import com.senior.coinledger.application.MemberNotFoundException;
import com.senior.coinledger.application.VersionConflictException;
import com.senior.coinledger.domain.InsufficientPointsException;
import com.senior.coinledger.domain.InvalidPointsException;

/**
 * Web layer: the ONE place that turns every failure into the contract error body
 * {@code {"status":..,"error":"..","message":".."}}. Controllers catch nothing: they let exceptions fly and rely on this advice.
 * <ul>
 *   <li>{@link ApiException} (a web-layer detection): its own status and code;</li>
 *   <li>business failures, mapped BY TYPE so the application layer knows no HTTP: {@link InvalidPointsException} 422
 *       {@code invalid_points}, {@link InsufficientPointsException} 422 {@code insufficient_points},
 *       {@link MemberNotFoundException} 404 {@code member_not_found}, {@link CommandConflictException} 409
 *       {@code command_conflict}, {@link VersionConflictException} 409 {@code version_conflict} (the message names the
 *       current version);</li>
 *   <li>framework problems (through {@link ResponseEntityExceptionHandler}): 400 {@code invalid_request}, 404
 *       {@code not_found} (also every unmapped path: Spring 7 raises {@code NoResourceFoundException}, handled here), 405
 *       {@code method_not_allowed}, 415 {@code unsupported_media_type}, any 5xx {@code internal_error};</li>
 *   <li>everything else, a {@code StoreException} included: 500 {@code internal_error} with a generic message; the details go to
 *       the server log only, never an exception class or a stack to the client.</li>
 * </ul>
 * The mapping itself is the static {@link #problemOf} and {@link #frameworkProblem}, testable without Spring. The body is written
 * as a JSON String, so it does not depend on message converter selection.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /**
     * What the client sees for one failure.
     *
     * @param status  the HTTP status
     * @param code    the contract error code
     * @param message the message of the body
     */
    record Problem(int status, String code, String message) {

        /**
         * Returns the contract error body.
         *
         * @return the JSON text
         */
        String body() {
            return ApiJson.error(status, code, message);
        }
    }

    /**
     * Maps a business or web failure to its contract problem; anything unknown is a generic 500.
     *
     * @param failure the exception
     * @return the problem (never null)
     */
    static Problem problemOf(Throwable failure) {
        if (failure instanceof ApiException e) {
            return new Problem(e.status(), e.code(), e.getMessage());
        }
        if (failure instanceof InvalidPointsException) {
            return standard(422, "invalid_points");
        }
        if (failure instanceof InsufficientPointsException) {
            return standard(422, "insufficient_points");
        }
        if (failure instanceof MemberNotFoundException) {
            return standard(404, "member_not_found");
        }
        if (failure instanceof CommandConflictException) {
            return standard(409, "command_conflict");
        }
        if (failure instanceof VersionConflictException e) {
            return new Problem(409, "version_conflict", ApiJson.versionConflictMessage(e.currentVersion()));
        }
        return standard(500, "internal_error");
    }

    /**
     * Maps a status chosen by the framework to the problem the client sees.
     *
     * @param frameworkStatus the status the framework chose
     * @return the problem: any 5xx becomes 500 {@code internal_error}; 404, 405 and 415 keep their status with their
     *         code; every other 4xx keeps its status with {@code invalid_request}
     */
    static Problem frameworkProblem(int frameworkStatus) {
        if (frameworkStatus >= 500) {
            return standard(500, "internal_error");
        }
        return switch (frameworkStatus) {
            case 404 -> standard(404, "not_found");
            case 405 -> standard(405, "method_not_allowed");
            case 415 -> standard(415, "unsupported_media_type");
            default -> standard(frameworkStatus, ApiJson.INVALID_REQUEST);
        };
    }

    private static Problem standard(int status, String code) {
        return new Problem(status, code, ApiJson.standardMessage(code));
    }

    /**
     * Business and web failures with a known contract answer.
     *
     * @param e the exception
     * @return the response
     */
    @ExceptionHandler({ApiException.class, InvalidPointsException.class, InsufficientPointsException.class,
        MemberNotFoundException.class, CommandConflictException.class, VersionConflictException.class})
    ResponseEntity<String> handleKnown(RuntimeException e) {
        return json(problemOf(e));
    }

    /**
     * Last resort: no stack trace, class name or message reaches the client.
     *
     * @param e the exception
     * @return 500 internal_error
     */
    @ExceptionHandler(Exception.class)
    ResponseEntity<String> handleUnexpected(Exception e) {
        LOG.error("unexpected error", e);
        return json(problemOf(e));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        int status = statusCode.value();
        if (status >= 500) {
            LOG.error("framework error {}", status, ex);
        }
        Problem problem = frameworkProblem(status);
        // keep protocol headers such as Allow on a 405; the body is always the contract JSON
        HttpHeaders copy = new HttpHeaders();
        if (headers != null) {
            copy.putAll(headers);
        }
        copy.setContentType(MediaType.APPLICATION_JSON);
        return new ResponseEntity<>(problem.body(), copy, HttpStatusCode.valueOf(problem.status()));
    }

    private static ResponseEntity<String> json(Problem problem) {
        return ResponseEntity.status(problem.status()).contentType(MediaType.APPLICATION_JSON).body(problem.body());
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/web/ApiJson.java`

`````java
package com.senior.coinledger.web;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.http.MediaType;
import org.springframework.web.HttpMediaTypeNotSupportedException;

import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Web layer: the ONE strict JSON helper of the event-sourced app.
 * <ul>
 *   <li>Writing: records and {@link LinkedHashMap} keep declaration or insertion order (Jackson 3 sorts properties
 *       alphabetically by default, which is switched off), so response fields keep the contract order. Controllers answer with
 *       {@code ResponseEntity<String>} built from {@link #write}.</li>
 *   <li>Reading: the body is parsed into a tree by a strict mapper (duplicate property names and trailing tokens are errors)
 *       and every type is checked from the tree, never by Spring's message converter. Every shape violation is an
 *       {@link ApiException} 400 {@code invalid_request}; parser messages are never returned to the client.</li>
 *   <li>The one owner of the message text of the generic error codes: the same code carries the same text everywhere.</li>
 * </ul>
 */
public final class ApiJson {

    /** Largest accepted request body in bytes; at most this plus one byte is ever read. */
    public static final int MAX_BODY_BYTES = 16 * 1024;

    /** The error code for every request-shape problem. */
    public static final String INVALID_REQUEST = "invalid_request";

    private static final JsonMapper MAPPER = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
            .build();

    private ApiJson() {
    }

    /**
     * Writes a value as JSON text, properties in declaration or insertion order.
     *
     * @param value a record, a map, a list, a tree node or a scalar
     * @return the JSON text
     */
    public static String write(Object value) {
        return MAPPER.writeValueAsString(value);
    }

    /**
     * Reads the whole request body, never more than {@link #MAX_BODY_BYTES} plus one byte.
     *
     * @param in the request stream
     * @return the bytes (possibly one more than the limit: {@link #parseObject(byte[])} refuses that)
     * @throws IOException when the stream cannot be read
     */
    public static byte[] readBody(InputStream in) throws IOException {
        return in.readNBytes(MAX_BODY_BYTES + 1);
    }

    /**
     * Parses a request body that must be exactly one JSON object.
     *
     * @param body the body text
     * @return the root object node
     * @throws ApiException 400 {@code invalid_request} for an empty body, malformed JSON, a duplicate property, trailing
     *                      tokens or a root that is not an object
     */
    public static JsonNode parseObject(String body) {
        if (body == null || body.isBlank()) {
            throw invalid("the request body must be a JSON object");
        }
        JsonNode root;
        try {
            root = MAPPER.readTree(body);
        } catch (JacksonException e) {
            throw invalid("the request body is not valid JSON");
        }
        if (root == null || !root.isObject()) {
            throw invalid("the request body must be a JSON object");
        }
        return root;
    }

    /**
     * Parses raw request bytes: at most {@link #MAX_BODY_BYTES}, strict UTF-8 decoding, then {@link #parseObject(String)}.
     *
     * @param body the raw body
     * @return the root object node
     * @throws ApiException 400 {@code invalid_request} as above, also for malformed UTF-8, an empty or an oversize body
     */
    public static JsonNode parseObject(byte[] body) {
        if (body == null || body.length == 0 || body.length > MAX_BODY_BYTES) {
            throw invalid("the request body must be a JSON object of reasonable size");
        }
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(body))
                    .toString();
        } catch (CharacterCodingException e) {
            throw invalid("the request body is not valid UTF-8");
        }
        return parseObject(text);
    }

    /**
     * Requires a string property.
     *
     * @param node  the object node
     * @param field the property name
     * @return the text
     * @throws ApiException 400 {@code invalid_request} when the property is missing or not a JSON string
     */
    public static String requiredText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isString()) {
            throw invalid("property '" + field + "' must be a string");
        }
        return value.stringValue();
    }

    /**
     * Reads an optional string property.
     *
     * @param node  the object node
     * @param field the property name
     * @return the text, or null when the property is absent
     * @throws ApiException 400 {@code invalid_request} when the property is present but not a JSON string (null included)
     */
    public static String optionalText(JsonNode node, String field) {
        if (!node.has(field)) {
            return null;
        }
        return requiredText(node, field);
    }

    /**
     * Requires an integral number that fits a {@code long} (a string, a fraction, an exponent or a huge value is refused).
     *
     * @param node  the object node
     * @param field the property name
     * @return the value
     * @throws ApiException 400 {@code invalid_request} otherwise
     */
    public static long requiredLong(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isIntegralNumber() || !value.canConvertToLong()) {
            throw invalid("property '" + field + "' must be an integer");
        }
        return value.longValue();
    }

    /**
     * Reads an optional integral property that must be at least zero and fit an {@code int}.
     *
     * @param node  the object node
     * @param field the property name
     * @return the value, or null when the property is absent
     * @throws ApiException 400 {@code invalid_request} when present but not such a number (null included)
     */
    public static Integer optionalNonNegativeInt(JsonNode node, String field) {
        if (!node.has(field)) {
            return null;
        }
        JsonNode value = node.get(field);
        if (!value.isIntegralNumber() || !value.canConvertToInt() || value.intValue() < 0) {
            throw invalid("property '" + field + "' must be an integer of at least 0");
        }
        return value.intValue();
    }

    /**
     * Refuses unknown properties.
     *
     * @param node    the object node
     * @param allowed the only property names that may appear
     * @throws ApiException 400 {@code invalid_request} for the first property not in the set
     */
    public static void requireOnlyFields(JsonNode node, Set<String> allowed) {
        for (String name : node.propertyNames()) {
            if (!allowed.contains(name)) {
                throw invalid("unknown property '" + name + "'");
            }
        }
    }

    /**
     * Builds the contract error body {@code {"status":..,"error":"..","message":".."}} (these three fields, this order).
     *
     * @param status  the HTTP status repeated in the body
     * @param code    the stable error code
     * @param message the human readable message; a null message is replaced by the standard text of the code
     * @return the JSON text
     */
    public static String error(int status, String code, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", status);
        body.put("error", code);
        body.put("message", message == null ? standardMessage(code) : message);
        return write(body);
    }

    /**
     * The one place that owns the message text of the error codes.
     *
     * @param code an error code
     * @return its standard message, or a neutral text for a code without one
     */
    public static String standardMessage(String code) {
        return switch (code) {
            case "not_found" -> "no such resource";
            case "method_not_allowed" -> "the method is not allowed for this resource";
            case "unsupported_media_type" -> "the request body must be application/json in UTF-8";
            case INVALID_REQUEST -> "the request is not valid";
            case "internal_error" -> "the server could not process the request";
            case "forbidden_host" -> "the Host header must be 127.0.0.1:<port> or localhost:<port>";
            case "lab_header_required" -> "POST to /lab needs the header X-CoinLedger-Lab: 1";
            case "member_not_found" -> "the member has no events";
            case "invalid_points" -> "points must be an integer between 1 and 1000000";
            case "insufficient_points" -> "the member has fewer points than the redemption asks for";
            case "command_conflict" -> "the command id was already used for a different command";
            case "version_not_found" -> "the member has no such version";
            case "event_not_found" -> "no such event";
            case "snapshot_not_found" -> "the member has no snapshot";
            default -> "the request failed";
        };
    }

    /**
     * The message of a {@code version_conflict}: it names the version the stream is really at.
     *
     * @param currentVersion the current version of the member's stream
     * @return the message text
     */
    public static String versionConflictMessage(int currentVersion) {
        return "the expected version does not match; the member is at version " + currentVersion;
    }

    /**
     * Judges a {@code Content-Type} header: {@code application/json}, and a charset parameter only if it is UTF-8.
     *
     * @param contentType the raw header, may be null
     * @return true when acceptable
     */
    public static boolean isJsonUtf8(String contentType) {
        if (contentType == null) {
            return false;
        }
        String[] parts = contentType.split(";", -1);
        if (!"application/json".equalsIgnoreCase(parts[0].strip())) {
            return false;
        }
        for (int i = 1; i < parts.length; i++) {
            String parameter = parts[i].strip();
            int equals = parameter.indexOf('=');
            if (equals < 0) {
                continue;
            }
            String name = parameter.substring(0, equals).strip().toLowerCase(Locale.ROOT);
            if ("charset".equals(name)) {
                String value = parameter.substring(equals + 1).strip();
                if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
                    value = value.substring(1, value.length() - 1);
                }
                if (!"utf-8".equalsIgnoreCase(value)) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Requires a JSON UTF-8 {@code Content-Type}. The check is done by hand because Spring's {@code consumes} matching ignores
     * the charset parameter.
     *
     * @param contentType the raw header, may be null
     * @throws HttpMediaTypeNotSupportedException answered as 415 {@code unsupported_media_type} by the exception handler
     */
    public static void requireJsonUtf8(String contentType) throws HttpMediaTypeNotSupportedException {
        if (!isJsonUtf8(contentType)) {
            throw new HttpMediaTypeNotSupportedException((MediaType) null, List.of(MediaType.APPLICATION_JSON));
        }
    }

    /**
     * Creates the 400 failure of this class.
     *
     * @param message the message (never a parser message or a value that could be a secret)
     * @return the exception, to be thrown by the caller
     */
    public static ApiException invalid(String message) {
        return new ApiException(400, INVALID_REQUEST, message);
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/web/CommandController.java`

`````java
package com.senior.coinledger.web;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.coinledger.application.CommandResult;
import com.senior.coinledger.application.EventSerde;
import com.senior.coinledger.application.WalletCommandHandler;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.domain.PointsEarned;
import com.senior.coinledger.domain.PointsRedeemed;
import com.senior.coinledger.domain.WalletRules;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.databind.JsonNode;

/**
 * Web layer, COMMAND side of CQRS: {@code POST /api/v1/members/{memberId}/earn} and {@code .../redeem}.
 *
 * <p>It is a thin adapter: media type (415), then the strict shape of the body and the id patterns (400
 * {@code invalid_request}), then one call to {@link WalletCommandHandler}, which owns the rest of the order of checks (points
 * range, unknown member, replay, expected version, domain rule). The body is read by hand and parsed with {@link ApiJson},
 * never by Spring's converter, so duplicate properties, trailing tokens and a string where a number belongs cannot slip
 * through. Business failures are thrown by the handler and mapped by {@link ApiExceptionHandler}.
 *
 * <p>Success is 201 with the event that was appended; a REPLAY of a command already applied is 200 with the same body (rebuilt
 * from the stored event) and the header {@code Idempotent-Replay: true}.
 */
@RestController
@RequestMapping("/api/v1/members")
public class CommandController {

    private static final Set<String> FIELDS = Set.of("commandId", "points", "reason", "expectedVersion");

    private final WalletCommandHandler handler;
    private final EventSerde serde;

    /**
     * Creates the controller.
     *
     * @param handler the command handler (application layer)
     * @param serde   used to read the points of the stored event for the response (the upcast event, never the raw payload)
     */
    public CommandController(WalletCommandHandler handler, EventSerde serde) {
        this.handler = handler;
        this.serde = serde;
    }

    /**
     * Earns points.
     *
     * @param memberId the member id from the path
     * @param request  the servlet request (media type and body are read here, strictly)
     * @return 201 with the new event, or 200 with {@code Idempotent-Replay: true} for a replay
     * @throws IOException                        when the body stream cannot be read
     * @throws HttpMediaTypeNotSupportedException for a media type other than JSON in UTF-8 (answered as 415)
     */
    @PostMapping("/{memberId}/earn")
    public ResponseEntity<String> earn(@PathVariable("memberId") String memberId, HttpServletRequest request)
            throws IOException, HttpMediaTypeNotSupportedException {
        Command command = parse(memberId, request);
        return respond(handler.earn(memberId, command.commandId(), command.points(), command.reason(),
                command.expectedVersion()));
    }

    /**
     * Redeems points.
     *
     * @param memberId the member id from the path
     * @param request  the servlet request (media type and body are read here, strictly)
     * @return 201 with the new event, or 200 with {@code Idempotent-Replay: true} for a replay
     * @throws IOException                        when the body stream cannot be read
     * @throws HttpMediaTypeNotSupportedException for a media type other than JSON in UTF-8 (answered as 415)
     */
    @PostMapping("/{memberId}/redeem")
    public ResponseEntity<String> redeem(@PathVariable("memberId") String memberId, HttpServletRequest request)
            throws IOException, HttpMediaTypeNotSupportedException {
        Command command = parse(memberId, request);
        return respond(handler.redeem(memberId, command.commandId(), command.points(), command.reason(),
                command.expectedVersion()));
    }

    /** The shape-checked request: everything the handler needs, nothing it must validate again for the HTTP shape. */
    private record Command(String commandId, long points, String reason, Integer expectedVersion) {
    }

    private static Command parse(String memberId, HttpServletRequest request)
            throws IOException, HttpMediaTypeNotSupportedException {
        ApiJson.requireJsonUtf8(request.getContentType());
        JsonNode root = ApiJson.parseObject(ApiJson.readBody(request.getInputStream()));
        ApiJson.requireOnlyFields(root, FIELDS);
        String commandId = ApiJson.requiredText(root, "commandId");
        if (!WalletRules.validCommandId(commandId)) {
            throw ApiJson.invalid("commandId must match [A-Za-z0-9_-]{1,64}");
        }
        long points = ApiJson.requiredLong(root, "points");
        String reason = ApiJson.optionalText(root, "reason");
        if (reason == null) {
            reason = WalletRules.DEFAULT_REASON;
        } else if (!WalletRules.validReason(reason)) {
            throw ApiJson.invalid("reason must match [A-Za-z0-9 _.-]{1,40}");
        }
        Integer expectedVersion = ApiJson.optionalNonNegativeInt(root, "expectedVersion");
        if (!WalletRules.validMemberId(memberId)) {
            throw ApiJson.invalid("the member id must match M[0-9]{1,6}");
        }
        return new Command(commandId, points, reason, expectedVersion);
    }

    private ResponseEntity<String> respond(CommandResult result) {
        StoredEvent event = result.event();
        long points = switch (serde.toDomain(event)) {
            case PointsEarned earned -> earned.points();
            case PointsRedeemed redeemed -> redeemed.points();
        };
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("memberId", event.memberId());
        body.put("eventId", event.eventId());
        body.put("version", event.version());
        body.put("type", event.type());
        body.put("points", points);
        body.put("balance", result.balanceAfter());
        ResponseEntity.BodyBuilder builder = ResponseEntity.status(result.replay() ? HttpStatus.OK : HttpStatus.CREATED)
                .contentType(MediaType.APPLICATION_JSON);
        if (result.replay()) {
            builder.header("Idempotent-Replay", "true");
        }
        return builder.body(ApiJson.write(body));
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/web/LabController.java`

`````java
package com.senior.coinledger.web;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.coinledger.application.EventSerde;
import com.senior.coinledger.application.ProjectionService;
import com.senior.coinledger.application.ProjectionWorker;
import com.senior.coinledger.application.ReconciliationService;
import com.senior.coinledger.application.SnapshotService;
import com.senior.coinledger.application.WalletQueryService;
import com.senior.coinledger.application.port.CheckpointStore;
import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.ReadModelStore;
import com.senior.coinledger.application.port.Snapshot;
import com.senior.coinledger.application.port.SnapshotStore;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.config.CoinLedgerProperties;
import com.senior.coinledger.domain.WalletRules;

/**
 * Web layer: the lab endpoints {@code /lab/**} of brief section 3.3. The class exists only when
 * {@code coinledger.lab.enabled=true}; {@link LabGuardFilter} answers 404 for every lab path when the flag is off and enforces
 * the Host and header guard BEFORE any method here runs. The lab is how a learner makes the event-sourcing mechanisms visible
 * (a paused projector, a duplicate or out-of-order delivery, a corrupted read model or snapshot, a legacy event schema) and how
 * the scenarios and the contract tests reset the world. POST endpoints take their parameters from the query string and read
 * no body.
 */
@RestController
@RequestMapping("/lab")
@ConditionalOnProperty(name = "coinledger.lab.enabled", havingValue = "true")
public class LabController {

    private static final Pattern EVENT_ID = Pattern.compile("^EV-[0-9]{6}$");
    private static final Pattern SIGNED_NUMBER = Pattern.compile("^-?[0-9]{1,18}$");
    private static final Pattern STEP_MAX = Pattern.compile("^[0-9]{1,9}$");
    private static final int MAX_EVENTS_SHOWN = 1000;

    private final EventStore events;
    private final SnapshotStore snapshots;
    private final ReadModelStore readModel;
    private final CheckpointStore checkpoints;
    private final WalletQueryService query;
    private final SnapshotService snapshotService;
    private final ProjectionWorker worker;
    private final ReconciliationService reconciliation;
    private final CoinLedgerProperties props;
    private final ProjectionFacade projection;
    private final LegacyAppender legacy;

    /**
     * Creates the controller.
     *
     * @param events          the event store port
     * @param snapshots       the snapshot store port
     * @param readModel       the read model port
     * @param checkpoints     the checkpoint port
     * @param query           the strongly consistent reads
     * @param snapshotService the snapshot use case
     * @param serde           the event serialisation (legacy events)
     * @param projectionService the projector
     * @param worker          the projection worker (pause and resume)
     * @param reconciliation  the reconciliation use case
     * @param props           the bound properties
     */
    public LabController(EventStore events, SnapshotStore snapshots, ReadModelStore readModel, CheckpointStore checkpoints,
                         WalletQueryService query, SnapshotService snapshotService, EventSerde serde,
                         ProjectionService projectionService, ProjectionWorker worker,
                         ReconciliationService reconciliation, CoinLedgerProperties props) {
        this.events = events;
        this.snapshots = snapshots;
        this.readModel = readModel;
        this.checkpoints = checkpoints;
        this.query = query;
        this.snapshotService = snapshotService;
        this.worker = worker;
        this.reconciliation = reconciliation;
        this.props = props;
        this.projection = new ProjectionFacade(projectionService);
        this.legacy = new LegacyAppender(events, query, serde);
    }

    /**
     * Clears EVERYTHING a test could observe: events (the position restarts at 1), snapshots, read model, checkpoint, held events
     * and counters of the projector, the snapshot failure counter and the paused flag. The worker is paused first (it waits,
     * bounded, for a running pass), then every store is cleared while the projector lock is held, so no pass can read old
     * events or write an old checkpoint into the new world; the held events and counters of the projector are cleared inside the
     * same critical section. The worker is resumed at the end (the paused flag is false afterwards).
     *
     * @return 200 {@code {"status":"reset"}}
     */
    @PostMapping("/reset")
    public ResponseEntity<String> reset() {
        worker.pause();
        projection.resetAll(() -> {
            events.reset();
            snapshots.reset();
            readModel.reset();
            checkpoints.reset();
            snapshotService.resetCounters();
        });
        worker.resume();
        return ok(map("status", "reset"));
    }

    /**
     * Describes the running app.
     *
     * @return 200 with application, storage, projection mode, paused flag, snapshot interval, schema version and lab flag
     */
    @GetMapping("/info")
    public ResponseEntity<String> info() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("application", "eventsourced");
        body.put("storage", props.storageMode());
        body.put("projectionMode", props.projectionMode());
        body.put("projectionPaused", worker.isPaused());
        body.put("snapshotEvery", props.snapshotEvery());
        body.put("schemaVersion", EventSerde.CURRENT_SCHEMA);
        body.put("labEnabled", props.labEnabled());
        return ok(body);
    }

    /**
     * Shows the raw stored events, oldest first, at most the last 1000.
     *
     * @param member optional member filter
     * @return 200 {@code {"events":[...]}} with the RAW stored payload (a legacy row keeps its old field names)
     */
    @GetMapping("/events")
    public ResponseEntity<String> events(@RequestParam(value = "member", required = false) String member) {
        String filter = member == null ? null : memberParam(member);
        List<Map<String, Object>> items = new ArrayList<>();
        for (StoredEvent event : events.recent(filter, MAX_EVENTS_SHOWN)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("position", event.position());
            item.put("eventId", event.eventId());
            item.put("memberId", event.memberId());
            item.put("version", event.version());
            item.put("type", event.type());
            item.put("schemaVersion", event.schemaVersion());
            item.put("commandId", event.commandId());
            item.put("recordedAt", event.recordedAt());
            item.put("payload", ApiJson.parseObject(event.payload()));
            items.add(item);
        }
        return ok(map("events", items));
    }

    /**
     * Appends a SCHEMA v1 event through the normal append path.
     *
     * @param member the member id
     * @param type   {@code PointsEarned} or {@code PointsRedeemed}
     * @param amount points, 1..1000000
     * @return 201 {@code {"eventId","version","schemaVersion":1}}; 400 {@code invalid_request}; 422 {@code invalid_points} or
     *         {@code insufficient_points}
     */
    @PostMapping("/append-legacy")
    public ResponseEntity<String> appendLegacy(@RequestParam(value = "member", required = false) String member,
                                               @RequestParam(value = "type", required = false) String type,
                                               @RequestParam(value = "amount", required = false) String amount) {
        String memberId = memberParam(member);
        if (!"PointsEarned".equals(type) && !"PointsRedeemed".equals(type)) {
            throw ApiJson.invalid("type must be PointsEarned or PointsRedeemed");
        }
        long points = numberParam(amount, "amount");
        if (points < WalletRules.MIN_POINTS || points > WalletRules.MAX_POINTS) {
            throw new ApiException(422, "invalid_points");
        }
        StoredEvent stored = legacy.append(memberId, type, points);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("eventId", stored.eventId());
        body.put("version", stored.version());
        body.put("schemaVersion", stored.schemaVersion());
        return ResponseEntity.status(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body(ApiJson.write(body));
    }

    /**
     * Pauses the projection worker (the read model becomes visibly stale).
     *
     * @return 200 {@code {"paused":true}}
     */
    @PostMapping("/projection/pause")
    public ResponseEntity<String> pause() {
        worker.pause();
        return ok(map("paused", worker.isPaused()));
    }

    /**
     * Resumes the projection worker.
     *
     * @return 200 {@code {"paused":false}}
     */
    @PostMapping("/projection/resume")
    public ResponseEntity<String> resume() {
        worker.resume();
        return ok(map("paused", worker.isPaused()));
    }

    /**
     * Runs one projector pass now, in every mode and also while paused.
     *
     * @param max optional, 1..1000, default 1000
     * @return 200 with the numbers of this pass
     */
    @PostMapping("/projection/step")
    public ResponseEntity<String> step(@RequestParam(value = "max", required = false) String max) {
        int limit = MAX_EVENTS_SHOWN;
        if (max != null) {
            if (!STEP_MAX.matcher(max).matches()) {
                throw ApiJson.invalid("max must be an integer between 1 and 1000");
            }
            limit = Integer.parseInt(max);
            if (limit < 1 || limit > MAX_EVENTS_SHOWN) {
                throw ApiJson.invalid("max must be an integer between 1 and 1000");
            }
        }
        return ok(projection.step(limit));
    }

    /**
     * The cumulative projector counters.
     *
     * @return 200 with mode, paused flag, checkpoint, head position, lag and counters
     */
    @GetMapping("/projection/status")
    public ResponseEntity<String> status() {
        return ok(projection.status(props.projectionMode(), worker.isPaused()));
    }

    /**
     * Delivers a stored event directly to the projector, ignoring the checkpoint order.
     *
     * @param eventId an {@code EV-} id
     * @return 200 {@code {"eventId","outcome"}}; 400 {@code invalid_request}; 404 {@code event_not_found}
     */
    @PostMapping("/projection/inject")
    public ResponseEntity<String> inject(@RequestParam(value = "eventId", required = false) String eventId) {
        if (eventId == null || !EVENT_ID.matcher(eventId).matches()) {
            throw ApiJson.invalid("eventId must look like EV-000001");
        }
        StoredEvent event = events.findByEventId(eventId).orElseThrow(() -> new ApiException(404, "event_not_found"));
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("eventId", eventId);
        body.put("outcome", projection.deliver(event));
        return ok(body);
    }

    /**
     * Rebuilds the read model from the whole event store.
     *
     * @return 200 {@code {"replayed":N,"members":M}}
     */
    @PostMapping("/projection/rebuild")
    public ResponseEntity<String> rebuild() {
        return ok(projection.rebuild());
    }

    /**
     * Overwrites the balance of a member's read-model wallet row (history untouched) so reconciliation has something to find.
     *
     * @param member  the member id
     * @param balance the wrong balance
     * @return 200 {@code {"memberId","balance"}}; 404 {@code member_not_found} without a wallet row
     */
    @PostMapping("/projection/corrupt")
    public ResponseEntity<String> corruptProjection(@RequestParam(value = "member", required = false) String member,
                                                    @RequestParam(value = "balance", required = false) String balance) {
        String memberId = memberParam(member);
        long wrong = numberParam(balance, "balance");
        if (!readModel.corrupt(memberId, wrong)) {
            throw new ApiException(404, "member_not_found");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("memberId", memberId);
        body.put("balance", wrong);
        return ok(body);
    }

    /**
     * Shows the stored snapshot of a member.
     *
     * @param member the member id
     * @return 200 {@code {"memberId","version","balance"}}; 404 {@code snapshot_not_found}
     */
    @GetMapping("/snapshot")
    public ResponseEntity<String> snapshot(@RequestParam(value = "member", required = false) String member) {
        String memberId = memberParam(member);
        Snapshot found = snapshots.find(memberId).orElseThrow(() -> new ApiException(404, "snapshot_not_found"));
        return ok(snapshotJson(found));
    }

    /**
     * Takes a snapshot now at the member's current version.
     *
     * @param member the member id
     * @return 200 with the snapshot; 404 {@code member_not_found} without events
     */
    @PostMapping("/snapshot/take")
    public ResponseEntity<String> takeSnapshot(@RequestParam(value = "member", required = false) String member) {
        String memberId = memberParam(member);
        if (!query.exists(memberId)) {
            throw new ApiException(404, "member_not_found");
        }
        return ok(snapshotJson(snapshotService.take(memberId)));
    }

    /**
     * Corrupts the balance of a stored snapshot (its version is kept) so reconciliation has something to find.
     *
     * @param member  the member id
     * @param balance the wrong balance
     * @return 200 with the corrupted snapshot; 404 {@code snapshot_not_found}
     */
    @PostMapping("/snapshot/corrupt")
    public ResponseEntity<String> corruptSnapshot(@RequestParam(value = "member", required = false) String member,
                                                  @RequestParam(value = "balance", required = false) String balance) {
        String memberId = memberParam(member);
        long wrong = numberParam(balance, "balance");
        Snapshot found = snapshots.find(memberId).orElseThrow(() -> new ApiException(404, "snapshot_not_found"));
        Snapshot corrupted = new Snapshot(memberId, found.version(), wrong);
        snapshots.save(corrupted);
        return ok(snapshotJson(corrupted));
    }

    /**
     * Deletes the snapshot of one member or of all members.
     *
     * @param member a member id or {@code all}
     * @return 200 {@code {"deleted":n}}
     */
    @PostMapping("/snapshot/delete")
    public ResponseEntity<String> deleteSnapshots(@RequestParam(value = "member", required = false) String member) {
        int deleted = "all".equals(member) ? snapshots.deleteAll() : snapshots.deleteOne(memberParam(member));
        return ok(map("deleted", deleted));
    }

    /**
     * Compares the three views of every member: full replay, projection, snapshot.
     *
     * @return 200 with the reconcile report (its records are declared in the order of the JSON body)
     */
    @GetMapping("/reconcile")
    public ResponseEntity<String> reconcile() {
        return ok(reconciliation.reconcile());
    }

    private Map<String, Object> snapshotJson(Snapshot snapshot) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("memberId", snapshot.memberId());
        body.put("version", snapshot.version());
        body.put("balance", snapshot.balance());
        return body;
    }

    /** A required member id query parameter; 400 {@code invalid_request} when missing or not matching. */
    private static String memberParam(String member) {
        if (member == null || !WalletRules.validMemberId(member)) {
            throw ApiJson.invalid("member must match M[0-9]{1,6}");
        }
        return member;
    }

    /** A required integral query parameter that fits a long; 400 {@code invalid_request} otherwise. */
    private static long numberParam(String raw, String name) {
        if (raw == null || !SIGNED_NUMBER.matcher(raw).matches()) {
            throw ApiJson.invalid(name + " must be an integer");
        }
        return Long.parseLong(raw);
    }

    private static Map<String, Object> map(String key, Object value) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put(key, value);
        return body;
    }

    private static ResponseEntity<String> ok(Object body) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(ApiJson.write(body));
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/web/LabGuard.java`

`````java
package com.senior.coinledger.web;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

/**
 * Web layer: the decision logic of the LAB GUARD as plain static methods (no servlet type), so every rule is tested with plain
 * JUnit; the servlet filter only reads the request and calls {@link #check}.
 *
 * <p>Why it exists (ADR-014): a token-less loopback lab can still be reached by a browser through a simple cross-origin POST or
 * a DNS-rebinding page. Two cheap checks raise the bar: the {@code Host} header must be {@code 127.0.0.1:<port>} or
 * {@code localhost:<port>} (a rebound name carries another host), and every POST must carry {@code X-CoinLedger-Lab: 1} (a
 * custom header forces a CORS preflight, which no endpoint answers). It is not authentication. The order of the checks is part
 * of the contract: flag off (404) first, then host (403), then header (400).
 */
public final class LabGuard {

    /** The custom header every lab POST must carry. */
    public static final String HEADER = "X-CoinLedger-Lab";

    /** The only accepted value of {@link #HEADER}. */
    public static final String HEADER_VALUE = "1";

    private LabGuard() {
    }

    /**
     * A refusal of the guard.
     *
     * @param status  the HTTP status
     * @param code    the error code of the contract body
     * @param message the message of the contract body
     */
    public record Rejection(int status, String code, String message) {

        /**
         * Returns the contract error body of this refusal.
         *
         * @return the JSON text
         */
        public String body() {
            return ApiJson.error(status, code, message);
        }
    }

    /**
     * Tells whether a request URI addresses {@code /lab/**}. It errs on the side of matching: path parameters
     * ({@code ;x=y}), percent-encoding, repeated slashes, dot segments and letter case are normalised the way a router might,
     * so that a disguised path cannot slip past the guard. An undecodable URI counts as a lab path.
     *
     * @param requestUri the raw request URI (not the decoded path)
     * @return true when the first path segment is {@code lab}
     */
    public static boolean isLabPath(String requestUri) {
        if (requestUri == null) {
            return false;
        }
        String path = stripPathParameters(requestUri);
        try {
            path = URLDecoder.decode(path.replace("+", "%2B"), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return true;
        }
        path = stripPathParameters(path);
        Deque<String> segments = new ArrayDeque<>();
        for (String segment : path.split("/")) {
            if (segment.isEmpty() || ".".equals(segment)) {
                continue;
            }
            if ("..".equals(segment)) {
                segments.pollLast();
                continue;
            }
            segments.addLast(segment);
        }
        return !segments.isEmpty() && "lab".equalsIgnoreCase(segments.peekFirst());
    }

    /**
     * Tells whether a {@code Host} header names this server on a loopback name.
     *
     * @param hostHeader the Host header value, may be null
     * @param localPort  the port the request arrived on (taken from the connection, not from the header)
     * @return true for {@code 127.0.0.1:<port>} or {@code localhost:<port>}
     */
    public static boolean isAllowedHost(String hostHeader, int localPort) {
        if (hostHeader == null) {
            return false;
        }
        return hostHeader.equals("127.0.0.1:" + localPort) || hostHeader.equalsIgnoreCase("localhost:" + localPort);
    }

    /**
     * Tells whether the lab header value is the required one.
     *
     * @param value the value of {@link #HEADER}, may be null
     * @return true only for {@code 1}
     */
    public static boolean hasLabHeader(String value) {
        return HEADER_VALUE.equals(value);
    }

    /**
     * Applies the guard to one {@code /lab/**} request.
     *
     * @param labEnabled the value of {@code coinledger.lab.enabled}
     * @param method     the HTTP method
     * @param hostHeader the Host header, may be null
     * @param localPort  the local port of the connection
     * @param labHeader  the value of {@link #HEADER}, may be null
     * @return the refusal, or empty when the request may proceed
     */
    public static Optional<Rejection> check(boolean labEnabled, String method, String hostHeader, int localPort,
                                            String labHeader) {
        if (!labEnabled) {
            return Optional.of(reject(404, "not_found"));
        }
        if (!isAllowedHost(hostHeader, localPort)) {
            return Optional.of(reject(403, "forbidden_host"));
        }
        if ("POST".equals(method) && !hasLabHeader(labHeader)) {
            return Optional.of(reject(400, "lab_header_required"));
        }
        return Optional.empty();
    }

    private static Rejection reject(int status, String code) {
        return new Rejection(status, code, ApiJson.standardMessage(code));
    }

    /** Removes {@code ;...} up to the next slash from every segment. */
    private static String stripPathParameters(String path) {
        StringBuilder out = new StringBuilder(path.length());
        boolean skipping = false;
        for (int i = 0; i < path.length(); i++) {
            char c = path.charAt(i);
            if (c == '/') {
                skipping = false;
                out.append(c);
            } else if (c == ';') {
                skipping = true;
            } else if (!skipping) {
                out.append(c);
            }
        }
        return out.toString();
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/web/LabGuardFilter.java`

`````java
package com.senior.coinledger.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.senior.coinledger.config.CoinLedgerProperties;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Web layer: the servlet filter in front of every {@code /lab/**} request. It only reads the request and applies
 * {@link LabGuard#check}: flag off gives 404 {@code not_found} for EVERY method (before the guard, so a probe cannot tell
 * whether a lab exists), then the Host check (403 {@code forbidden_host}), then the header check for POST (400
 * {@code lab_header_required}). Rejections are written here, in the contract body, before any controller or other lab logic
 * runs. The port compared with the Host header is the port of the connection ({@code getLocalPort}), never a value taken from a
 * header. No CORS configuration exists anywhere (ADR-014).
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class LabGuardFilter extends OncePerRequestFilter {

    private final CoinLedgerProperties props;

    /**
     * Creates the filter.
     *
     * @param props the bound properties (the lab flag)
     */
    public LabGuardFilter(CoinLedgerProperties props) {
        this.props = props;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !LabGuard.isLabPath(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Optional<LabGuard.Rejection> rejection = LabGuard.check(props.labEnabled(), request.getMethod(),
                request.getHeader("Host"), request.getLocalPort(), request.getHeader(LabGuard.HEADER));
        if (rejection.isEmpty()) {
            chain.doFilter(request, response);
            return;
        }
        LabGuard.Rejection refused = rejection.get();
        byte[] body = refused.body().getBytes(StandardCharsets.UTF_8);
        response.setStatus(refused.status());
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setContentLength(body.length);
        response.getOutputStream().write(body);
        response.getOutputStream().flush();
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/web/LegacyAppender.java`

`````java
package com.senior.coinledger.web;

import com.senior.coinledger.application.EventSerde;
import com.senior.coinledger.application.WalletQueryService;
import com.senior.coinledger.application.port.AppendOutcome;
import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.domain.WalletState;

/**
 * Web layer (lab): appends a SCHEMA v1 (legacy) event through the NORMAL append path, which is what makes the schema-evolution
 * lesson honest: the legacy row is subject to the version check and to the unique constraints like any other event, and it is
 * stored exactly as an old writer would have stored it (the upcast happens on READ only). Its {@code commandId} is
 * {@code legacy-} plus the global position the event is expected to get. The invariant holds for history written through the lab
 * too: a legacy redemption larger than the balance is refused.
 */
final class LegacyAppender {

    private static final int MAX_ATTEMPTS = 3;

    private final EventStore events;
    private final WalletQueryService query;
    private final EventSerde serde;

    LegacyAppender(EventStore events, WalletQueryService query, EventSerde serde) {
        this.events = events;
        this.query = query;
        this.serde = serde;
    }

    /**
     * Appends one legacy event.
     *
     * @param memberId a valid member id
     * @param type     {@code PointsEarned} or {@code PointsRedeemed}
     * @param amount   points, already range-checked
     * @return the stored event
     * @throws ApiException 422 {@code insufficient_points} for a too large redemption; 409 {@code version_conflict} when
     *                      concurrent appends win {@value #MAX_ATTEMPTS} times
     */
    StoredEvent append(String memberId, String type, long amount) {
        boolean redeem = "PointsRedeemed".equals(type);
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            WalletState state = query.currentState(memberId);
            if (redeem && amount > state.balance()) {
                throw new ApiException(422, "insufficient_points");
            }
            String commandId = "legacy-" + (events.headPosition() + 1);
            AppendOutcome outcome = events.append(memberId, state.version(), serde.legacy(type, amount, commandId));
            switch (outcome) {
                case AppendOutcome.Appended appended -> {
                    return appended.event();
                }
                case AppendOutcome.Duplicate duplicate -> {
                    // the guessed command id was taken: guess again from the new head
                }
                case AppendOutcome.Conflict conflict -> {
                    // another writer got in between: reload the state and decide again
                }
            }
        }
        throw new ApiException(409, "version_conflict", ApiJson.versionConflictMessage(events.currentVersion(memberId)));
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/web/ProjectionFacade.java`

`````java
package com.senior.coinledger.web;

import com.senior.coinledger.application.ProjectionService;
import com.senior.coinledger.application.port.StoredEvent;

/**
 * Web layer: the ONE place where the lab endpoints touch {@link ProjectionService}. Every call and every assumption about the
 * shape of its result types sits here, so a change of the projector's API is a change of this file only.
 *
 * <p>Results are handed to {@link ApiJson#write} as they are: the result records of the projector (step, rebuild, status) are
 * declared with the component names and the order of the JSON bodies of brief section 3.3, so the contract field order is the
 * declaration order of those records. The delivery outcome travels as its name ({@code APPLIED}, {@code DUPLICATE_IGNORED},
 * {@code HELD_OUT_OF_ORDER}).
 */
final class ProjectionFacade {

    private final ProjectionService service;

    ProjectionFacade(ProjectionService service) {
        this.service = service;
    }

    /** One projector pass of at most {@code max} events; the result is the JSON body of {@code /lab/projection/step}. */
    Object step(int max) {
        return service.step(max);
    }

    /** Delivers one stored event directly, ignoring the checkpoint order; returns the outcome name. */
    String deliver(StoredEvent event) {
        return String.valueOf(service.deliver(event));
    }

    /** Clears the read model and the checkpoint and replays everything; the result is the body of {@code /rebuild}. */
    Object rebuild() {
        return service.rebuild();
    }

    /** The cumulative counters; the result is the body of {@code /lab/projection/status}. */
    Object status(String mode, boolean paused) {
        return service.status(mode, paused);
    }

    /** Clears the held events and the counters (under the projector lock). */
    void reset() {
        service.reset();
    }

    /**
     * Lab reset of the whole world: runs the store resets AND clears the projector state while the projector lock is held, so
     * no projector pass can interleave with the clearing of the stores.
     */
    void resetAll(Runnable storeResets) {
        service.resetAll(storeResets);
    }
}
`````

## `apps/eventsourced/src/main/java/com/senior/coinledger/web/QueryController.java`

`````java
package com.senior.coinledger.web;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.coinledger.application.WalletQueryService;
import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.HistoryEntry;
import com.senior.coinledger.application.port.ReadModelStore;
import com.senior.coinledger.application.port.WalletView;
import com.senior.coinledger.domain.WalletRules;
import com.senior.coinledger.domain.WalletState;

/**
 * Web layer, QUERY side of CQRS: the five reads of brief section 3.2, split by consistency.
 * <ul>
 *   <li>{@code /wallet} is STRONGLY consistent: it replays events (snapshot plus tail) through {@link WalletQueryService} and
 *       never touches the read model; {@code ?asOfVersion=N} is time travel (replay of the first N events);</li>
 *   <li>{@code /balance} and {@code /history} come from the READ MODEL, which a projector fills asynchronously: they carry
 *       {@code asOfVersion} (last version projected), {@code headVersion} (the event store's version) and {@code stale}, so a
 *       client can see how far behind the read side is;</li>
 *   <li>{@code /members} lists every member that has at least one event (event store).</li>
 * </ul>
 * Member ids that do not match the id pattern are answered like unknown members (404 {@code member_not_found}).
 */
@RestController
@RequestMapping("/api/v1/members")
public class QueryController {

    private static final Pattern AS_OF = Pattern.compile("^[0-9]{1,18}$");

    private final WalletQueryService query;
    private final EventStore events;
    private final ReadModelStore readModel;

    /**
     * Creates the controller.
     *
     * @param query     the strongly consistent reads (replay)
     * @param events    the event store port (member list, head version)
     * @param readModel the read model port (balance, history)
     */
    public QueryController(WalletQueryService query, EventStore events, ReadModelStore readModel) {
        this.query = query;
        this.events = events;
        this.readModel = readModel;
    }

    /**
     * Lists the members that have events.
     *
     * @return 200 {@code {"members":[...]}} sorted by numeric id, then text
     */
    @GetMapping
    public ResponseEntity<String> members() {
        List<String> ids = new ArrayList<>(events.memberIds());
        ids.sort(Comparator.<String>comparingLong(QueryController::numericPart).thenComparing(Comparator.<String>naturalOrder()));
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("members", ids);
        return ok(body);
    }

    /**
     * The wallet, strongly consistent.
     *
     * @param memberId  the member id
     * @param asOfVersion optional version for time travel
     * @return 200 {@code {"memberId","balance","version"}}; 400 {@code invalid_request} for a bad {@code asOfVersion}; 404
     *         {@code member_not_found} or {@code version_not_found}
     */
    @GetMapping("/{memberId}/wallet")
    public ResponseEntity<String> wallet(@PathVariable("memberId") String memberId,
                                         @RequestParam(value = "asOfVersion", required = false) String asOfVersion) {
        Long asOf = null;
        if (asOfVersion != null) {
            if (!AS_OF.matcher(asOfVersion).matches()) {
                throw ApiJson.invalid("asOfVersion must be a non-negative integer");
            }
            asOf = Long.valueOf(asOfVersion);
        }
        requireMember(memberId);
        WalletState state;
        if (asOf == null) {
            state = query.currentState(memberId);
        } else {
            if (asOf > events.currentVersion(memberId)) {
                throw new ApiException(404, "version_not_found");
            }
            state = query.stateAsOf(memberId, asOf.intValue());
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("memberId", memberId);
        body.put("balance", state.balance());
        body.put("version", state.version());
        return ok(body);
    }

    /**
     * The balance from the read model.
     *
     * @param memberId the member id
     * @return 200 {@code {"memberId","balance","asOfVersion","headVersion","stale"}}; 404 {@code member_not_found}
     */
    @GetMapping("/{memberId}/balance")
    public ResponseEntity<String> balance(@PathVariable("memberId") String memberId) {
        requireMember(memberId);
        // Read the projection FIRST and the head AFTER: the head only grows, so asOfVersion can never exceed headVersion.
        WalletView view = readModel.wallet(memberId).orElse(null);
        int asOfVersion = view == null ? 0 : view.lastVersion();
        long balance = view == null ? 0L : view.balance();
        int head = events.currentVersion(memberId);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("memberId", memberId);
        body.put("balance", balance);
        body.put("asOfVersion", asOfVersion);
        body.put("headVersion", head);
        body.put("stale", asOfVersion < head);
        return ok(body);
    }

    /**
     * The history from the read model.
     *
     * @param memberId the member id
     * @return 200 with the entries ordered by version; 404 {@code member_not_found}
     */
    @GetMapping("/{memberId}/history")
    public ResponseEntity<String> history(@PathVariable("memberId") String memberId) {
        requireMember(memberId);
        List<HistoryEntry> rows = readModel.history(memberId);
        // asOfVersion comes from the rows themselves, so entries and asOfVersion always describe the same state.
        int asOfVersion = rows.isEmpty() ? 0 : rows.get(rows.size() - 1).version();
        int head = events.currentVersion(memberId);
        List<Map<String, Object>> entries = new ArrayList<>();
        for (HistoryEntry row : rows) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("version", row.version());
            entry.put("eventId", row.eventId());
            entry.put("type", row.type());
            entry.put("points", row.points());
            entry.put("reason", row.reason());
            entry.put("recordedAt", row.recordedAt());
            entry.put("balanceAfter", row.balanceAfter());
            entries.add(entry);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("memberId", memberId);
        body.put("asOfVersion", asOfVersion);
        body.put("headVersion", head);
        body.put("stale", asOfVersion < head);
        body.put("entries", entries);
        return ok(body);
    }

    /** 404 {@code member_not_found} for a malformed id and for a member without events. */
    private void requireMember(String memberId) {
        if (!WalletRules.validMemberId(memberId) || !query.exists(memberId)) {
            throw new ApiException(404, "member_not_found");
        }
    }

    private static long numericPart(String memberId) {
        try {
            return Long.parseLong(memberId.substring(1));
        } catch (RuntimeException e) {
            return Long.MAX_VALUE;
        }
    }

    private static ResponseEntity<String> ok(Map<String, Object> body) {
        return ResponseEntity.status(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(ApiJson.write(body));
    }
}
`````

## `apps/eventsourced/src/main/resources/application.properties`

`````properties
# CoinLedger (Week 08), app EVENTSOURCED. GENERATED / NOT EXECUTED: no value here was verified by running the service.
# No secret is stored in this file: the only secret, the database password, is read from the environment variable
# CL_DB_PASSWORD (generated per run by scripts/start.sh) and is used only when coinledger.storage=jdbc.

# ---- HTTP server ----
# Loopback only: a local lab (ADR-014). StartupChecks refuses any other address.
server.address=127.0.0.1
server.port=20801

spring.main.banner-mode=off
# The web layer answers every error in the contract body; Boot's problem details and static resources stay off.
spring.mvc.problemdetails.enabled=false
spring.web.resources.add-mappings=false

# ---- Actuator: health only, and health never depends on the database ----
management.endpoints.web.exposure.include=health
management.endpoint.health.show-details=never
management.health.db.enabled=false

# ---- CoinLedger ----
# memory (default, no database) | jdbc (PostgreSQL 16 on 127.0.0.1:20805, needs CL_DB_PASSWORD).
coinledger.storage=memory
# auto: a worker thread polls the event store. manual: no thread, only POST /lab/projection/step projects.
coinledger.projection.mode=auto
# Worker pause between passes in ms, 10..5000.
coinledger.projection.poll-ms=100
# Events per pass and per rebuild batch, 1..1000.
coinledger.projection.batch=100
# A snapshot is saved when the version is a multiple of this value; 0 turns snapshots off; 0..1000.
coinledger.snapshot.every=5
# true exposes /lab/** (guarded by Host and X-CoinLedger-Lab, loopback only). false: every /lab/** request answers 404 not_found.
coinledger.lab.enabled=false

# ---- Database (read only when coinledger.storage=jdbc; no DataSource exists in memory mode) ----
# Loopback only, no credentials in the URL (StartupChecks refuses anything else).
coinledger.db.url=jdbc:postgresql://127.0.0.1:20805/coinledger?currentSchema=coinledger
coinledger.db.user=coinledger_app
# Empty default: the value comes ONLY from the environment. jdbc mode with an empty value is refused at startup.
coinledger.db.password=${CL_DB_PASSWORD:}
`````

## `apps/eventsourced/src/main/resources/coinledger-schema.sql`

`````sql
-- CoinLedger (Week 08), PostgreSQL 16 schema. GENERATED / NOT EXECUTED.
-- Applied statement by statement by adapter.jdbc.JdbcSchema at every start with coinledger.storage=jdbc, so every
-- statement is idempotent and a restart keeps the data. The schema (coinledger) and the role (coinledger_app) are created by
-- db/init/10-roles-and-schemas.sh and selected with the JDBC URL parameter currentSchema.
-- Event-sourcing notes: the events table is append-only and is the source of truth. Its unique constraints are the
-- authoritative guards: (member_id, version) is optimistic concurrency, (member_id, command_id) is the idempotency key.
-- payload and recorded_at are plain text on purpose (no driver-specific type mapping).
--
-- Script-splitting note: JdbcSchema cuts the script at the semicolon and drops lines that start with two dashes, so this file
-- must not contain a semicolon inside a literal or a dollar-quoted block, and no colon or question mark in a statement.

CREATE SEQUENCE IF NOT EXISTS event_position_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE IF NOT EXISTS events (
    position       bigint  PRIMARY KEY,
    event_id       text    NOT NULL UNIQUE,
    member_id      text    NOT NULL,
    version        integer NOT NULL CHECK (version >= 1),
    schema_version integer NOT NULL CHECK (schema_version >= 1),
    type           text    NOT NULL,
    payload        text    NOT NULL,
    command_id     text    NOT NULL,
    recorded_at    text    NOT NULL,
    CONSTRAINT events_member_version_key UNIQUE (member_id, version),
    CONSTRAINT events_member_command_key UNIQUE (member_id, command_id)
);

CREATE TABLE IF NOT EXISTS snapshots (
    member_id text    PRIMARY KEY,
    version   integer NOT NULL,
    balance   bigint  NOT NULL
);

CREATE TABLE IF NOT EXISTS wallet_view (
    member_id    text    PRIMARY KEY,
    balance      bigint  NOT NULL,
    last_version integer NOT NULL
);

-- The primary key (member_id, version) is the last line of defence against a history row being projected twice.
CREATE TABLE IF NOT EXISTS history_view (
    member_id     text    NOT NULL,
    version       integer NOT NULL,
    event_id      text    NOT NULL,
    type          text    NOT NULL,
    points        bigint  NOT NULL,
    reason        text    NOT NULL,
    recorded_at   text    NOT NULL,
    balance_after bigint  NOT NULL,
    PRIMARY KEY (member_id, version)
);

CREATE TABLE IF NOT EXISTS projector_checkpoint (
    name     text   PRIMARY KEY,
    position bigint NOT NULL
);
`````

