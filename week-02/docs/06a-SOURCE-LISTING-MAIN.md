# Source listing A - build, configuration and main code

Status: GENERATED / NOT EXECUTED. Produced by `00-foundation/shared/tools/gen-source-listing.sh` from the files on disk; do not hand-edit.
Regenerate after any source change: `bash 00-foundation/shared/tools/gen-source-listing.sh week-02` (run from the repository root).

Build file, environment template, ignore rules, container and database initialisation files (when present), configuration and every main source file.

Every file is shown completely. The sha256 lets you check that a copy of the file is identical to the one listed.

## Index

| # | File | Lines | sha256 |
|---|---|---|---|
| 1 | `pom.xml` | 67 | `d063db87964d74219b1ca0432b1bf4fbdd20c056cf03b910849f4d15e904e2f0` |
| 2 | `env.example` | 24 | `904cc3dcf302118cf1628bb60f4a17d2bde6f92a9889a3e8a32b515efa62e34c` |
| 3 | `.gitignore` | 10 | `d903fb3863fd640fa65d3ca6de87da79b8bceb002894173b3601f8a6041b2e04` |
| 4 | `compose.yaml` | 61 | `d73a409a15b2a97899736a0920a9f3de4a69cee96bdd1e353e19c3373cbbc21a` |
| 5 | `db/init/10-roles-and-schemas.sh` | 69 | `903aae02191fbcb16135de3b251a711d47a7403ac8d5288666079f6cb1faf0d1` |
| 6 | `src/main/java/com/senior/phonerush/PhoneRushApplication.java` | 20 | `d6ec8d5f5444808eb6a00e57ec9ff675c4250aaa6109046fe8c65cfaaa6d8b3d` |
| 7 | `src/main/java/com/senior/phonerush/admin/AdminAuth.java` | 35 | `17f8a858822647ecb1b8c7ee074e63cca53ba4778c77c26cbe14b3a5d2f3706b` |
| 8 | `src/main/java/com/senior/phonerush/admin/AdminController.java` | 123 | `3810d9a49e7babc0854f95053bd1eb3228f99b418b6d99d37842bf039fd5245a` |
| 9 | `src/main/java/com/senior/phonerush/admission/Admission.java` | 44 | `03d55b4c336d381e99c9b6f8ebfc4163e6021e0b1e30c8a773d81e8ead64ae24` |
| 10 | `src/main/java/com/senior/phonerush/admission/AdmissionGate.java` | 127 | `df51274201c6287cb732dbb36ea351d2cdbed87395e3a8bb691d91f548b2b76c` |
| 11 | `src/main/java/com/senior/phonerush/api/ApiError.java` | 11 | `e351506e9cb83904b312a7c83f83afd7189b07e332e7c0c55f07dcb88bb5c15c` |
| 12 | `src/main/java/com/senior/phonerush/api/ApiException.java` | 37 | `f44b4ab0f7d9a36ce2e1f945d3f9357f19138f94ecc34cdfc0d948381c3b92a9` |
| 13 | `src/main/java/com/senior/phonerush/api/ApiExceptionHandler.java` | 95 | `0f6097bc78b532611d08dae2eda3c0f44f23e73043cd18e356b7c8a804e4e897` |
| 14 | `src/main/java/com/senior/phonerush/api/CartController.java` | 53 | `a880e8a6de917c80b50c28e33c925cac15846fece53effb202a4cd50d6a98950` |
| 15 | `src/main/java/com/senior/phonerush/api/CheckoutController.java` | 32 | `8429b19cab3c58c7940da7306a99689a025d834ea03fe2b9877adf40b8a2365a` |
| 16 | `src/main/java/com/senior/phonerush/api/Ids.java` | 45 | `03611c5aec300c7449104e0b5d3e295c11ead90d44d8b16b34820878d24901d2` |
| 17 | `src/main/java/com/senior/phonerush/api/InventoryController.java` | 24 | `60ac2f3f0488e821b3c5b949af2c0471ac50f3a679888a461c0dce08f2d1ed79` |
| 18 | `src/main/java/com/senior/phonerush/api/ProductController.java` | 26 | `d07e5d35f6fa95e0e4cc70ec30d510b960b105d2f113594bf96fd17437c4f3a9` |
| 19 | `src/main/java/com/senior/phonerush/api/RequestContext.java` | 119 | `8e9360ac57c37a89ef351f9cced9044e0fffdf25a7f35d83ff30b1434ab5f174` |
| 20 | `src/main/java/com/senior/phonerush/api/RequestContextFilter.java` | 58 | `960b71558299573f9c79237196e55e9488f13a3c182ad250e3dd50d3839e50d7` |
| 21 | `src/main/java/com/senior/phonerush/api/ReservationController.java` | 50 | `7fb62dfe7a112c83c70dec4c6055e1aca33006de126d51db827fcaedd72f633d` |
| 22 | `src/main/java/com/senior/phonerush/api/ReservationResponse.java` | 24 | `6bc80dd735fa3cfe8014d8741c1c8c87477f9ab77d32902683f14816b6e5e10d` |
| 23 | `src/main/java/com/senior/phonerush/config/ClockConfig.java` | 20 | `16ecfb933b61e5862527354d4cbe6d5d0507e55f8c3f5914554159fff9b3b9ac` |
| 24 | `src/main/java/com/senior/phonerush/config/PhoneRushProperties.java` | 47 | `ba8b6795bd43b0a8419b1ee536184dc81b1c7f5ab0dc53b1c8b1c7c00da068ee` |
| 25 | `src/main/java/com/senior/phonerush/config/StrategyConfig.java` | 52 | `c2d8bd2960512b84f63f87881f4d1df2da18ced40355203b38f53e7bcc25b469` |
| 26 | `src/main/java/com/senior/phonerush/domain/CartLine.java` | 5 | `682fbd704c0e5ed3ced615836d555663866d9f503828bd8ca05d984bbf6ac3fc` |
| 27 | `src/main/java/com/senior/phonerush/domain/Product.java` | 5 | `d982fc225275898e4b5f9924728a7b2a21e5ff3eca2d5374e16f525802681cdc` |
| 28 | `src/main/java/com/senior/phonerush/domain/Reservation.java` | 31 | `f23f518c3719bc6a8fded4ad111c0e12e5b684a63fb3c8cf686c3a0f876be3bb` |
| 29 | `src/main/java/com/senior/phonerush/domain/ReservationStatus.java` | 8 | `eb2b797ba27e63c22a275115e95807bb8174c557530f84012e284cca8eb575ec` |
| 30 | `src/main/java/com/senior/phonerush/domain/StockView.java` | 14 | `7049d40e2f41fce81c089e8a9c5824fef255eaedb2e6a326f8ee4044d790eff0` |
| 31 | `src/main/java/com/senior/phonerush/lab/Cli.java` | 154 | `575a5fac964e6d092f1688a5399e48cba092b9e2c409be0ca14cdba36b282903` |
| 32 | `src/main/java/com/senior/phonerush/lab/FlashSaleClient.java` | 421 | `6e0cdad548e5b3ce8b2f1299950c016dc88b2fede948c7ec231ca87673e009c0` |
| 33 | `src/main/java/com/senior/phonerush/lab/LabController.java` | 218 | `17ca09d10382e91d2bd043ea96e33ad2a8abd06ce842b16f4dead8ae69f2e6f5` |
| 34 | `src/main/java/com/senior/phonerush/lab/LittleLaw.java` | 64 | `fa1b9aeaac240a6da2d9c1b5319fcf8e50943e418440c976202538cd48e5218e` |
| 35 | `src/main/java/com/senior/phonerush/lab/LoadGenerator.java` | 577 | `f8bcb1fbd7c5036c0c2d41e204b95d095e878091e23d25d715fa89479c6ffba8` |
| 36 | `src/main/java/com/senior/phonerush/repo/CartRepository.java` | 50 | `28a8a13304552328ddf024739596610315aa6cd3c6877deb7997d86003c9cb9c` |
| 37 | `src/main/java/com/senior/phonerush/repo/FixtureRepository.java` | 51 | `cc55929b6bb47808f25b6e90f2ea0fdecab028da48b9f0ce11c3d65d8d6bdfbf` |
| 38 | `src/main/java/com/senior/phonerush/repo/InventoryRepository.java` | 100 | `329b867bd291b5ee31f7c677df90cf651ce387b5f9f6216a4dbf9de2e38585e7` |
| 39 | `src/main/java/com/senior/phonerush/repo/ReservationRepository.java` | 132 | `244fe1944324174a793d12ee43e4d67ba5c6b493bf688a7e6c1aeb7378fd20c8` |
| 40 | `src/main/java/com/senior/phonerush/repo/Sql.java` | 23 | `70b6fe068286092d70e9ae8912b69f271ec21e0e070e09fe8f7b6ab0c7c94214` |
| 41 | `src/main/java/com/senior/phonerush/repo/StockEventRepository.java` | 48 | `2122190c4ebc25f7fe39e4d3086f2c0bc5bf1a06259d3dd07f6d77c0568dce6f` |
| 42 | `src/main/java/com/senior/phonerush/service/AtomicCheckoutStrategy.java` | 123 | `d8d6f5299cf6fc3faf4b810a510a6798b9f2c7502edebdd7ff77b7ee9aaa84c3` |
| 43 | `src/main/java/com/senior/phonerush/service/CartService.java` | 49 | `5d7b44b883b6844893a47500a73e334b47a7e24b0f5c6d5b4105c884c74cbbf4` |
| 44 | `src/main/java/com/senior/phonerush/service/CheckoutService.java` | 27 | `e0f9906b2e5be5f448aab6a632f8c694dfca9855d8a46a902319f5d4b84fbfb2` |
| 45 | `src/main/java/com/senior/phonerush/service/CheckoutStrategy.java` | 14 | `6991a2d13c133c11d7efa2fa9948cb581b2e5390406fe85774d3521a186a535d` |
| 46 | `src/main/java/com/senior/phonerush/service/ConfirmService.java` | 57 | `516c281b36061da457e500cc5eca0e140c630f218e20707116688db8c32af05d` |
| 47 | `src/main/java/com/senior/phonerush/service/ExpiryService.java` | 74 | `b4471d99e4e6d873c624384e66601ea3ef6f03c28276e2eae7b03581073b4202` |
| 48 | `src/main/java/com/senior/phonerush/service/ExpiryWorker.java` | 47 | `df60a481cd9fd9a2e9f0afade754992a628044f5b1eaaa460daa336d013139ae` |
| 49 | `src/main/java/com/senior/phonerush/service/FixtureService.java` | 85 | `2ce5e15d822406990b4ebb8ff94f05e4c1f3dade6b33aa38023a5e28db6e7b74` |
| 50 | `src/main/java/com/senior/phonerush/service/InventoryService.java` | 28 | `713909e39a4ed597c3cd0c4443aea16cde61da33d3a2b1e7c8a63e82310d0ab2` |
| 51 | `src/main/java/com/senior/phonerush/service/ProductService.java` | 64 | `a2b8625bb401a9e2d6bf02e686749fdde13e9d3019aa7236a458cf3155730b94` |
| 52 | `src/main/java/com/senior/phonerush/service/ReserveCommand.java` | 8 | `6598469412961a7627427498c54001d40049bc74f69467ddeab05dae3c9d5194` |
| 53 | `src/main/java/com/senior/phonerush/service/ReserveOutcome.java` | 7 | `70261cbcfd178aabd4760412fbba2390718228f0fdb7f70541b616ac6a687b9a` |
| 54 | `src/main/java/com/senior/phonerush/service/SimulatedPayment.java` | 30 | `1b19f1e657968f05e23e943b3ce45540e77606ea56306d05577162cc3dac8702` |
| 55 | `src/main/java/com/senior/phonerush/service/UnsafeCheckoutStrategy.java` | 102 | `6d5d888bf292f3cd92cf3342e13ffc5132cec8b798d31c75dc477e0727df38bb` |
| 56 | `src/main/resources/application.properties` | 51 | `93eea0c50c3af620e8a259bfd6303130f255bf04163815ed3c2f19e602f425dc` |
| 57 | `src/main/resources/db/schema.sql` | 56 | `12f9d81f07c59fdc8bd15c04002cd8219ab803c34acb2fdd74391b87b641fa92` |

## `pom.xml`

`````xml
<?xml version="1.0" encoding="UTF-8"?>
<!--
  PhoneRush (Week 02) - single-module Maven build.
  Versions are pinned through the Spring Boot parent. Spring Boot 4.0.0 is the pinned release for this curriculum; it has
  NOT been resolved or built on the generation machine (static generation only). Verify on the Mac first: see
  docs/17-VERIFICATION.md check C-01. No Maven Wrapper is committed: generate it on the Mac (docs/02-SETUP.md).
  The PostgreSQL driver version is managed by the Boot parent; HikariCP arrives through spring-boot-starter-jdbc.
  No JPA, no Flyway, no H2: the tests need the real PostgreSQL started by scripts/db-up.sh.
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

    <groupId>com.senior</groupId>
    <artifactId>phonerush</artifactId>
    <version>1.0.0</version>
    <name>phonerush</name>
    <description>Week 02 - PhoneRush flash-sale reservation laboratory (fictional smartphone shop)</description>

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
        <finalName>phonerush</finalName>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
`````

## `env.example`

`````bash
# PhoneRush (Week 02) environment template.
#
# The spec names this file ".env.example"; the generation tool refuses to write paths starting with ".env", so the
# template is stored as "env.example". On the Mac, if you want the dotted name:  cp env.example .env
# scripts/lib.sh reads KEY=VALUE lines from ".env" for the keys below ONLY (it never sources the file as shell code, and
# an exported variable always wins over the file). ".env" is git-ignored.
#
# NO SECRETS ARE STORED HERE. The database passwords and the admin token are generated randomly per run by
# scripts/db-up.sh and scripts/start.sh into .run/ (mode 600, git-ignored) and travel only through environment
# variables and curl's stdin configuration, never through a command line. Do not add a password or token to this file:
# the scripts ignore PHONERUSH_DB_PASSWORD, PHONERUSH_DB_ADMIN_PASSWORD and PHONERUSH_ADMIN_TOKEN from here.

# Main application port (rule 20000 + week*100 + 1). The database is 20202 and the flawed baseline instance is 20203
# (both fixed). If you change this, scripts/start.sh also records it in .run/port for the other scripts.
PHONERUSH_PORT=20201

# Heap for the application JVM started by scripts/start.sh
PHONERUSH_HEAP=512m

# Defaults for start.sh --pool, --tomcat-threads and --ttl-seconds (the command-line flag wins). These equal the
# defaults in src/main/resources/application.properties.
PHONERUSH_POOL_SIZE=10
PHONERUSH_TOMCAT_THREADS=200
PHONERUSH_TTL_SECONDS=120
`````

## `.gitignore`

`````text
.run/
target/
.env
*.hprof
*.jfr
*.log
.idea/
*.iml
.vscode/
.DS_Store
`````

## `compose.yaml`

`````yaml
# PhoneRush (Week 02) - PostgreSQL 16 for the lab. GENERATED / NOT EXECUTED: nothing here has been started or tested.
#
# Start it through the script, never with a bare 'docker compose up':   bash scripts/db-up.sh
# The script generates the two database passwords (one per run, kept in .run/, mode 600) and exports them as
# PHONERUSH_DB_ADMIN_PASSWORD and PHONERUSH_DB_PASSWORD. This file refuses to start without them (the ':?' form), so a
# password can never be defaulted to a literal in a committed file.
#
# Security notes
#  - Loopback only: the database port is published on 127.0.0.1 and nowhere else.
#  - Passwords are generated per run and are only handed to the container through environment variables. Anyone who can
#    run 'docker inspect phonerush-w02-db' on this machine can read them (container environment is not secret storage).
#    That is acceptable for a local laboratory and wrong for production (use a secret store, see docs/adr/014).
#  - Every script in scripts/ addresses this stack with '-p phonerush-w02' or the container name phonerush-w02-db only.
#    Nothing here prunes, removes or stops any other container, image, network or volume.
name: phonerush-w02

services:
  db:
    # postgres:16 is a multi-architecture image (it has an ARM64 variant for Apple Silicon). Verify with
    # 'docker manifest inspect postgres:16' (check C-02). On the Mac, pin it by digest once you have verified it:
    #   image: postgres:16@sha256:<digest printed by 'docker buildx imagetools inspect postgres:16'>
    image: postgres:16
    container_name: phonerush-w02-db
    restart: "no"
    ports:
      - "127.0.0.1:20202:5432"
    environment:
      POSTGRES_DB: phonerush
      POSTGRES_USER: phonerush_admin
      POSTGRES_PASSWORD: "${PHONERUSH_DB_ADMIN_PASSWORD:?run scripts/db-up.sh}"
      # Read by db/init/10-roles-and-schemas.sh (first start with an empty volume) to set the application role's password, and
      # by the psql wrapper in scripts/lib.sh (dc_exec_psql), which runs 'sh -c' INSIDE this container and sets PGPASSWORD from
      # this variable there, so no password is put on a host command line and the host never has to export PGPASSWORD.
      PHONERUSH_DB_PASSWORD: "${PHONERUSH_DB_PASSWORD:?run scripts/db-up.sh}"
    volumes:
      - phonerush-w02-pgdata:/var/lib/postgresql/data
      - ./db/init:/docker-entrypoint-initdb.d:ro
    healthcheck:
      # -h 127.0.0.1 forces a TCP check: during first-start initialisation the server only listens on a unix socket, so a
      # socket-based pg_isready would report healthy before the init script has run.
      test: ["CMD-SHELL", "pg_isready -h 127.0.0.1 -p 5432 -U phonerush_admin -d phonerush"]
      interval: 3s
      timeout: 3s
      retries: 20
      start_period: 5s
    mem_limit: 512m
    shm_size: 128m
    command:
      - postgres
      - -c
      - max_connections=100
      - -c
      - shared_preload_libraries=pg_stat_statements
      - -c
      - log_min_duration_statement=250
      - -c
      - track_activity_query_size=2048

volumes:
  phonerush-w02-pgdata:
    name: phonerush-w02-pgdata
`````

## `db/init/10-roles-and-schemas.sh`

`````bash
#!/usr/bin/env bash
# 10-roles-and-schemas.sh - runs INSIDE the postgres container, once, on the first start with an empty data volume
# (mounted read-only into /docker-entrypoint-initdb.d by compose.yaml). GENERATED / NOT EXECUTED.
#
# It creates the application role and the three schemas:
#   role   phonerush_app  LOGIN, NOSUPERUSER, password from the environment variable PHONERUSH_DB_PASSWORD
#   schema phonerush       normal application schema           (owner phonerush_app)
#   schema baseline        flawed-baseline instance on :20203  (owner phonerush_app)
#   schema phonerush_test  schema used by the automated tests  (owner phonerush_app)
#
# No password literal exists in this file. The password is read with psql's \getenv (psql 15 and later; the postgres:16
# image ships psql 16), so it never appears on a command line, not even inside the container. It is bound with :'name',
# which psql quotes as an SQL literal.
#
# The image's entrypoint SOURCES *.sh files that are not executable (a ZIP or a Windows checkout loses the exec bit), so the
# whole body runs in a subshell: 'set -eu' here must not leak into the entrypoint's own shell. A failing psql makes the
# subshell fail, which makes the entrypoint (set -e) abort the first start loudly instead of continuing half-initialised.
(
  set -eu

  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<'EOSQL'
\getenv app_password PHONERUSH_DB_PASSWORD
\if :{?app_password}
\else
  \echo 'PHONERUSH_DB_PASSWORD is not set in the container environment: refusing to create the application role'
  -- a deliberate error: with ON_ERROR_STOP psql exits non-zero, so the first start fails loudly
  SELECT 1 / 0;
\endif

-- The statement below carries the CLEARTEXT password in its text (psql substitutes :'app_password' on the client side before
-- sending it). Unless the logging below is switched off for this session, that text can be written to the server log
-- (log_statement, log_min_duration_statement, log_min_error_statement when the statement fails) or recorded by
-- pg_stat_statements. This session runs as the superuser (POSTGRES_USER), so it is allowed to change these settings; they
-- only affect this one psql session, nothing is changed permanently.
SET log_statement = 'none';
SET log_min_duration_statement = -1;
SET log_min_error_statement = 'panic';
-- pg_stat_statements.track exists only when the library is loaded (shared_preload_libraries in compose.yaml). The DO block
-- makes the statement tolerant: if the setting cannot be changed for any reason the init script still continues.
DO $guard$
BEGIN
  EXECUTE 'SET pg_stat_statements.track = ''none''';
EXCEPTION WHEN OTHERS THEN
  RAISE NOTICE 'pg_stat_statements.track could not be set (%): continuing', SQLERRM;
END
$guard$;

CREATE ROLE phonerush_app LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE PASSWORD :'app_password';
-- (no RESET statements: the settings die with this psql session, and RESET of a setting that may not exist could fail)

CREATE SCHEMA phonerush AUTHORIZATION phonerush_app;
CREATE SCHEMA baseline AUTHORIZATION phonerush_app;
CREATE SCHEMA phonerush_test AUTHORIZATION phonerush_app;

-- pg_stat_statements needs shared_preload_libraries (set in compose.yaml) to collect data; the extension itself is
-- created here by the superuser because phonerush_app is not allowed to.
CREATE EXTENSION IF NOT EXISTS pg_stat_statements;

-- Nobody but the application role (and the superuser) may even connect to the database.
REVOKE ALL ON DATABASE phonerush FROM PUBLIC;
GRANT CONNECT ON DATABASE phonerush TO phonerush_app;

-- Least-privilege trade-off: pg_monitor lets scripts/db.sh (which connects as phonerush_app, not as the superuser) read the
-- query text and wait events of OTHER sessions in pg_stat_activity and pg_stat_statements. The cost is that the application
-- role can then see every session's SQL text on this database. Acceptable for a local laboratory; in production give the
-- monitoring tool its own role and keep the application role without pg_monitor.
GRANT pg_monitor TO phonerush_app;
EOSQL
)
`````

## `src/main/java/com/senior/phonerush/PhoneRushApplication.java`

`````java
package com.senior.phonerush;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * PhoneRush: a fictional smartphone flash sale used to study inventory consistency, idempotency, connection pools and
 * Java 21 threading against a real PostgreSQL. Every shopper, SKU and amount is invented; payments are simulated.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class PhoneRushApplication {

    public static void main(String[] args) {
        SpringApplication.run(PhoneRushApplication.class, args);
    }
}
`````

## `src/main/java/com/senior/phonerush/admin/AdminAuth.java`

`````java
package com.senior.phonerush.admin;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.senior.phonerush.api.ApiException;

/**
 * Token check for the admin endpoints.
 *
 * <p>Secure by default: while {@code phonerush.admin.token} is empty the admin endpoints answer 503 to everyone, even a
 * caller that presents a token. With a token configured, a missing or wrong token gives 401. The comparison is constant-time
 * ({@link MessageDigest#isEqual}) so response timing does not leak the token. The token is never logged.
 */
@Component
public class AdminAuth {

    private final byte[] token;

    public AdminAuth(@Value("${phonerush.admin.token:}") String token) {
        this.token = token.getBytes(StandardCharsets.UTF_8);
    }

    public void require(String presented) {
        if (token.length == 0) {
            throw new ApiException(503, "admin_disabled", "admin endpoints are disabled: no admin token is configured");
        }
        if (presented == null || !MessageDigest.isEqual(token, presented.getBytes(StandardCharsets.UTF_8))) {
            throw new ApiException(401, "unauthorized", "missing or invalid admin token");
        }
    }
}
`````

## `src/main/java/com/senior/phonerush/admin/AdminController.java`

`````java
package com.senior.phonerush.admin;

import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Logger;

import javax.sql.DataSource;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.phonerush.admission.Admission;
import com.senior.phonerush.admission.AdmissionGate;
import com.senior.phonerush.api.ApiException;
import com.senior.phonerush.service.ExpiryService;
import com.senior.phonerush.service.FixtureService;
import com.senior.phonerush.config.PhoneRushProperties;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;

/** Token-protected administration: run the expiry sweep, reset the fixture of this schema, read live statistics. */
@RestController
public class AdminController {

    static final String RESET_CONFIRMATION = "RESET-PHONERUSH";

    private static final Logger LOG = Logger.getLogger(AdminController.class.getName());

    /** Result of {@code POST /admin/expire}. */
    public record ExpireResponse(int expired) {
    }

    /** Result of {@code POST /admin/fixture/reset}. */
    public record ResetResponse(String sku, int stock, int shoppers) {
    }

    /** Connection pool gauges; {@code -1} when the pool has not started yet. */
    public record PoolStats(int active, int idle, int pending, int total, int max) {
    }

    /** Expiry counters. */
    public record ExpiryStats(long expiredTotal, String lastRunAt, boolean workerEnabled) {
    }

    /** Result of {@code GET /admin/stats}. */
    public record StatsResponse(
            Map<String, AdmissionGate.Stats> admission, PoolStats pool, boolean virtualThreads,
            ExpiryStats expiry) {
    }

    private final AdminAuth auth;
    private final ExpiryService expiry;
    private final FixtureService fixture;
    private final Admission admission;
    private final DataSource dataSource;
    private final Clock clock;
    private final PhoneRushProperties props;

    public AdminController(
            AdminAuth auth, ExpiryService expiry, FixtureService fixture, Admission admission,
            DataSource dataSource, Clock clock, PhoneRushProperties props) {
        this.auth = auth;
        this.expiry = expiry;
        this.fixture = fixture;
        this.admission = admission;
        this.dataSource = dataSource;
        this.clock = clock;
        this.props = props;
    }

    /** Runs one expiry sweep now (deterministic alternative to waiting for the worker). */
    @PostMapping("/admin/expire")
    public ExpireResponse expire(@RequestHeader(name = "X-Admin-Token", required = false) String token) {
        auth.require(token);
        int released = expiry.expireDue(clock.instant(), props.expiry().batch());
        LOG.info("admin expire: released=" + released);
        return new ExpireResponse(released);
    }

    /** Destructive for THIS schema only, and only with the exact confirmation value. */
    @PostMapping("/admin/fixture/reset")
    public ResetResponse reset(
            @RequestHeader(name = "X-Admin-Token", required = false) String token,
            @RequestParam(name = "stock", defaultValue = "3") int stock,
            @RequestParam(name = "confirm", required = false) String confirm) {
        auth.require(token);
        if (!RESET_CONFIRMATION.equals(confirm)) {
            throw new ApiException(400, "invalid_request", "confirm=" + RESET_CONFIRMATION + " is required");
        }
        int applied = fixture.reset(stock);
        LOG.info("admin fixture reset: stock=" + applied);
        return new ResetResponse(fixture.sku(), applied, FixtureService.SHOPPERS);
    }

    @GetMapping("/admin/stats")
    public StatsResponse stats(@RequestHeader(name = "X-Admin-Token", required = false) String token) {
        auth.require(token);
        Map<String, AdmissionGate.Stats> lanes = new LinkedHashMap<>();
        lanes.put("checkout", admission.checkout().stats());
        lanes.put("read", admission.read().stats());
        return new StatsResponse(
                lanes, poolStats(), Thread.currentThread().isVirtual(),
                new ExpiryStats(expiry.expiredTotal(),
                        expiry.lastRunAt() == null ? null : expiry.lastRunAt().toString(),
                        props.expiry().workerEnabled()));
    }

    private PoolStats poolStats() {
        if (dataSource instanceof HikariDataSource hikari) {
            HikariPoolMXBean pool = hikari.getHikariPoolMXBean();
            if (pool != null) {
                return new PoolStats(pool.getActiveConnections(), pool.getIdleConnections(),
                        pool.getThreadsAwaitingConnection(), pool.getTotalConnections(), hikari.getMaximumPoolSize());
            }
            return new PoolStats(-1, -1, -1, -1, hikari.getMaximumPoolSize());
        }
        return new PoolStats(-1, -1, -1, -1, -1);
    }
}
`````

## `src/main/java/com/senior/phonerush/admission/Admission.java`

`````java
package com.senior.phonerush.admission;

import java.util.Locale;

import org.springframework.stereotype.Component;

import com.senior.phonerush.config.PhoneRushProperties;

/**
 * The two admission lanes. Separate lanes are a bulkhead: reads can saturate their own permits without taking any
 * checkout permit, so the money path keeps protected capacity. UNBOUNDED mode is refused unless lab mode is on, because it
 * removes the protection on purpose.
 */
@Component
public class Admission {

    private final AdmissionGate checkout;
    private final AdmissionGate read;

    public Admission(PhoneRushProperties props) {
        AdmissionGate.Mode mode = switch (props.admission().mode().toLowerCase(Locale.ROOT)) {
            case "bounded" -> AdmissionGate.Mode.BOUNDED;
            case "unbounded" -> AdmissionGate.Mode.UNBOUNDED;
            default -> throw new IllegalStateException(
                    "phonerush.admission.mode must be bounded or unbounded, was: " + props.admission().mode());
        };
        if (mode == AdmissionGate.Mode.UNBOUNDED && !props.lab().enabled()) {
            throw new IllegalStateException(
                    "phonerush.admission.mode=unbounded is a flawed lab baseline and requires phonerush.lab.enabled=true");
        }
        PhoneRushProperties.Lane c = props.admission().checkout();
        PhoneRushProperties.Lane r = props.admission().read();
        this.checkout = new AdmissionGate("checkout", mode, c.maxConcurrent(), c.maxQueue(), c.maxWaitMs());
        this.read = new AdmissionGate("read", mode, r.maxConcurrent(), r.maxQueue(), r.maxWaitMs());
    }

    public AdmissionGate checkout() {
        return checkout;
    }

    public AdmissionGate read() {
        return read;
    }
}
`````

## `src/main/java/com/senior/phonerush/admission/AdmissionGate.java`

`````java
package com.senior.phonerush.admission;

import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.LongAdder;
import java.util.function.Supplier;

import com.senior.phonerush.api.ApiException;

/**
 * One admission lane: a counting semaphore plus a bounded waiting room. In BOUNDED mode a caller that cannot get a permit
 * immediately waits only if fewer than {@code maxQueue} callers already wait, and for at most {@code maxWaitMs} (or the
 * caller's remaining deadline, whichever is smaller); otherwise it is shed with 503 {@code admission_rejected}. This turns
 * overload into fast, explicit rejections instead of unbounded queues. UNBOUNDED mode (lab only) admits everyone and exists
 * to show what happens without the gate.
 *
 * <p>The semaphore is fair, so waiters are served roughly in arrival order, but no strict first-in-first-out guarantee is
 * promised to clients (a request that finds a free permit is admitted without queueing). The gate holds no database
 * connection: it limits how many requests may try to use one, and HikariCP independently bounds the connections.
 */
public final class AdmissionGate {

    /** Whether the gate limits anything. */
    public enum Mode { BOUNDED, UNBOUNDED }

    /** Immutable view of the counters, for {@code /admin/stats}. */
    public record Stats(
            String lane, String mode, int maxConcurrent, int maxQueue, long maxWaitMs,
            int inflight, int waiting, int peakWaiting,
            long admitted, long rejectedQueueFull, long rejectedWaitTimeout) {
    }

    private final String lane;
    private final Mode mode;
    private final int maxConcurrent;
    private final int maxQueue;
    private final long maxWaitMs;
    private final Semaphore permits;
    private final AtomicInteger waiting = new AtomicInteger();
    private final AtomicInteger inflight = new AtomicInteger();
    private final AtomicInteger peakWaiting = new AtomicInteger();
    private final LongAdder admitted = new LongAdder();
    private final LongAdder rejectedQueueFull = new LongAdder();
    private final LongAdder rejectedWaitTimeout = new LongAdder();

    public AdmissionGate(String lane, Mode mode, int maxConcurrent, int maxQueue, long maxWaitMs) {
        if (maxConcurrent < 1 || maxQueue < 0 || maxWaitMs < 0) {
            throw new IllegalArgumentException("lane " + lane + ": maxConcurrent >= 1, maxQueue >= 0, maxWaitMs >= 0 required");
        }
        this.lane = lane;
        this.mode = mode;
        this.maxConcurrent = maxConcurrent;
        this.maxQueue = maxQueue;
        this.maxWaitMs = maxWaitMs;
        this.permits = new Semaphore(maxConcurrent, true);
    }

    /**
     * Runs {@code work} when admitted.
     *
     * @param remainingDeadlineMs milliseconds the caller still has; {@code Long.MAX_VALUE} means no deadline
     * @throws ApiException 503 admission_rejected when shed, 504 deadline_exceeded when the deadline is already spent
     */
    public <T> T execute(long remainingDeadlineMs, Supplier<T> work) {
        if (remainingDeadlineMs <= 0) {
            throw new ApiException(504, "deadline_exceeded", "request deadline already exceeded");
        }
        if (mode == Mode.UNBOUNDED) {
            admitted.increment();
            return runCounted(work);
        }
        if (!permits.tryAcquire()) {
            awaitPermit(remainingDeadlineMs);
        }
        try {
            admitted.increment();
            return runCounted(work);
        } finally {
            permits.release();
        }
    }

    private void awaitPermit(long remainingDeadlineMs) {
        int queued = waiting.incrementAndGet();
        try {
            if (queued > maxQueue) {
                rejectedQueueFull.increment();
                throw shed("queue full on lane " + lane);
            }
            peakWaiting.accumulateAndGet(queued, Math::max);
            long waitMs = Math.min(maxWaitMs, remainingDeadlineMs);
            boolean acquired;
            try {
                acquired = permits.tryAcquire(waitMs, TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new ApiException(503, "admission_rejected", "interrupted while waiting on lane " + lane, 1);
            }
            if (!acquired) {
                rejectedWaitTimeout.increment();
                throw shed("wait timed out on lane " + lane);
            }
        } finally {
            waiting.decrementAndGet();
        }
    }

    private <T> T runCounted(Supplier<T> work) {
        inflight.incrementAndGet();
        try {
            return work.get();
        } finally {
            inflight.decrementAndGet();
        }
    }

    private static ApiException shed(String reason) {
        return new ApiException(503, "admission_rejected", "server is busy: " + reason, 1);
    }

    public Stats stats() {
        return new Stats(lane, mode.name().toLowerCase(java.util.Locale.ROOT), maxConcurrent, maxQueue, maxWaitMs,
                inflight.get(), waiting.get(), peakWaiting.get(),
                admitted.sum(), rejectedQueueFull.sum(), rejectedWaitTimeout.sum());
    }
}
`````

## `src/main/java/com/senior/phonerush/api/ApiError.java`

`````java
package com.senior.phonerush.api;

/**
 * The single error body shape of the API. It never contains stack traces, SQL, class names or internal paths.
 *
 * @param status  HTTP status code
 * @param error   stable machine-readable code, for example {@code out_of_stock}
 * @param message human-readable explanation that is safe to show to a client
 */
public record ApiError(int status, String error, String message) {
}
`````

## `src/main/java/com/senior/phonerush/api/ApiException.java`

`````java
package com.senior.phonerush.api;

/**
 * A client-visible error with an HTTP status, a stable machine code and a message that is safe to show. A positive
 * {@code retryAfterSeconds} becomes a {@code Retry-After} header (used for 503 load shedding).
 */
public final class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int status;
    private final String code;
    private final int retryAfterSeconds;

    public ApiException(int status, String code, String message) {
        this(status, code, message, 0);
    }

    public ApiException(int status, String code, String message, int retryAfterSeconds) {
        super(message);
        this.status = status;
        this.code = code;
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public int status() {
        return status;
    }

    public String code() {
        return code;
    }

    public int retryAfterSeconds() {
        return retryAfterSeconds;
    }
}
`````

## `src/main/java/com/senior/phonerush/api/ApiExceptionHandler.java`

`````java
package com.senior.phonerush.api;

import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.transaction.TransactionTimedOutException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Turns every failure into the {@link ApiError} body and maps database trouble to honest statuses: no connection within
 * Hikari's timeout is 503 {@code db_busy}; a statement cancelled by its timeout is 504 {@code deadline_exceeded}. SQL text,
 * constraint names and stack traces are logged server-side only and never returned. Extending
 * {@link ResponseEntityExceptionHandler} keeps the framework statuses for standard MVC problems (404, 400, 405, 415 ...).
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = Logger.getLogger(ApiExceptionHandler.class.getName());

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ApiError> handleApi(ApiException e) {
        ResponseEntity.BodyBuilder builder = ResponseEntity.status(e.status());
        if (e.retryAfterSeconds() > 0) {
            builder.header(HttpHeaders.RETRY_AFTER, Integer.toString(e.retryAfterSeconds()));
        }
        return builder.body(new ApiError(e.status(), e.code(), e.getMessage()));
    }

    @ExceptionHandler({CannotGetJdbcConnectionException.class, CannotCreateTransactionException.class,
            DataAccessResourceFailureException.class})
    ResponseEntity<ApiError> handleNoConnection(Exception e) {
        LOG.log(Level.WARNING, "database connection unavailable: " + e.getClass().getSimpleName());
        return ResponseEntity.status(503).header(HttpHeaders.RETRY_AFTER, "1")
                .body(new ApiError(503, "db_busy", "the database is busy, retry shortly"));
    }

    @ExceptionHandler({QueryTimeoutException.class, TransactionTimedOutException.class})
    ResponseEntity<ApiError> handleTimeout(Exception e) {
        LOG.log(Level.WARNING, "statement or transaction timed out: " + e.getClass().getSimpleName());
        return ResponseEntity.status(504).body(new ApiError(504, "deadline_exceeded", "the operation timed out"));
    }

    /** A lock wait or deadlock victim: the work did not happen, a retry is safe (PostgreSQL SQLSTATE 40P01 / 55P03). */
    @ExceptionHandler(PessimisticLockingFailureException.class)
    ResponseEntity<ApiError> handleLockFailure(Exception e) {
        LOG.log(Level.WARNING, "lock failure, caller may retry: " + e.getClass().getSimpleName());
        return ResponseEntity.status(503).header(HttpHeaders.RETRY_AFTER, "1")
                .body(new ApiError(503, "db_busy", "the database could not take the lock, retry shortly"));
    }

    /**
     * Fallback for any other data-access failure. Spring's translators do not map every PostgreSQL SQLSTATE (for example
     * 57014 query_canceled), so the cause chain is inspected: a cancelled statement is a 504, anything else a generic 500.
     */
    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<ApiError> handleDataAccess(DataAccessException e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof SQLException sql && "57014".equals(sql.getSQLState())) {
                LOG.log(Level.WARNING, "statement cancelled (57014)");
                return ResponseEntity.status(504).body(new ApiError(504, "deadline_exceeded", "the operation timed out"));
            }
        }
        LOG.log(Level.SEVERE, "unexpected data-access error", e);
        return ResponseEntity.status(500).body(new ApiError(500, "internal_error", "unexpected server error"));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> handleUnexpected(Exception e) {
        LOG.log(Level.SEVERE, "unexpected error", e);
        return ResponseEntity.status(500).body(new ApiError(500, "internal_error", "unexpected server error"));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        String reason = statusCode instanceof HttpStatus status ? status.getReasonPhrase() : "request error";
        String code = statusCode.value() == 400 ? "invalid_request" : "request_error";
        return ResponseEntity.status(statusCode).headers(headers)
                .body(new ApiError(statusCode.value(), code, reason));
    }
}
`````

## `src/main/java/com/senior/phonerush/api/CartController.java`

`````java
package com.senior.phonerush.api;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.senior.phonerush.domain.CartLine;
import com.senior.phonerush.service.CartService;

/** Cart endpoints. Adding a line never reserves stock. */
@RestController
public class CartController {

    /** Request body of the cart upsert. {@code qty} is boxed so a missing field is detected. */
    public record CartItemRequest(Integer qty) {
    }

    /** Response of the cart upsert. */
    public record CartItemResponse(String shopperId, String sku, int qty) {
    }

    /** Response of the cart read. */
    public record CartResponse(String shopperId, List<CartLine> lines) {
    }

    private final CartService carts;

    public CartController(CartService carts) {
        this.carts = carts;
    }

    @PutMapping("/carts/{shopperId}/items/{sku}")
    public CartItemResponse put(
            @PathVariable String shopperId, @PathVariable String sku, @RequestBody CartItemRequest body) {
        String shopper = Ids.shopper(shopperId);
        String checkedSku = Ids.sku(sku);
        if (body == null || body.qty() == null || body.qty() < 1 || body.qty() > 2) {
            throw new ApiException(400, "invalid_request", "qty must be 1 or 2");
        }
        CartLine line = carts.put(shopper, checkedSku, body.qty());
        return new CartItemResponse(shopper, line.sku(), line.qty());
    }

    @GetMapping("/carts/{shopperId}")
    public CartResponse get(@PathVariable String shopperId) {
        String shopper = Ids.shopper(shopperId);
        return new CartResponse(shopper, carts.lines(shopper));
    }
}
`````

## `src/main/java/com/senior/phonerush/api/CheckoutController.java`

`````java
package com.senior.phonerush.api;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.senior.phonerush.service.CheckoutService;
import com.senior.phonerush.service.ReserveCommand;
import com.senior.phonerush.service.ReserveOutcome;

/** Checkout: reserves the stock for the shopper's cart line. Idempotent per {@code Idempotency-Key}. */
@RestController
public class CheckoutController {

    private final CheckoutService checkout;

    public CheckoutController(CheckoutService checkout) {
        this.checkout = checkout;
    }

    /** 201 for a new reservation, 200 when the same key replays an earlier one. */
    @PostMapping("/checkout/{shopperId}/reserve")
    public ResponseEntity<ReservationResponse> reserve(
            @PathVariable String shopperId,
            @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey) {
        ReserveOutcome outcome = checkout.reserve(
                new ReserveCommand(Ids.shopper(shopperId), Ids.idempotencyKey(idempotencyKey)));
        return ResponseEntity.status(outcome.replayed() ? 200 : 201).body(ReservationResponse.of(outcome));
    }
}
`````

## `src/main/java/com/senior/phonerush/api/Ids.java`

`````java
package com.senior.phonerush.api;

import java.util.UUID;
import java.util.regex.Pattern;

/** Strict validation of every identifier that arrives from a client, before it reaches SQL or a log line. */
public final class Ids {

    private static final Pattern SHOPPER = Pattern.compile("[A-Za-z0-9_-]{1,32}");
    private static final Pattern SKU = Pattern.compile("[A-Za-z0-9-]{1,32}");
    private static final Pattern KEY = Pattern.compile("[A-Za-z0-9_-]{8,64}");

    private Ids() {
    }

    public static String shopper(String value) {
        return require(SHOPPER, value, "shopperId must be 1-32 characters of A-Z a-z 0-9 _ -");
    }

    public static String sku(String value) {
        return require(SKU, value, "sku must be 1-32 characters of A-Z a-z 0-9 -");
    }

    public static String idempotencyKey(String value) {
        if (value == null) {
            throw new ApiException(400, "invalid_request", "the Idempotency-Key header is required");
        }
        return require(KEY, value, "Idempotency-Key must be 8-64 characters of A-Z a-z 0-9 _ -");
    }

    public static UUID reservationId(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            throw new ApiException(400, "invalid_request", "reservation id must be a UUID");
        }
    }

    private static String require(Pattern pattern, String value, String message) {
        if (value == null || !pattern.matcher(value).matches()) {
            throw new ApiException(400, "invalid_request", message);
        }
        return value;
    }
}
`````

## `src/main/java/com/senior/phonerush/api/InventoryController.java`

`````java
package com.senior.phonerush.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.senior.phonerush.domain.StockView;
import com.senior.phonerush.service.InventoryService;

/** Inventory reconciliation view. Contains no personal data and no secrets, so it needs no token. */
@RestController
public class InventoryController {

    private final InventoryService inventory;

    public InventoryController(InventoryService inventory) {
        this.inventory = inventory;
    }

    @GetMapping("/inventory/{sku}")
    public StockView get(@PathVariable String sku) {
        return inventory.view(Ids.sku(sku));
    }
}
`````

## `src/main/java/com/senior/phonerush/api/ProductController.java`

`````java
package com.senior.phonerush.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.phonerush.domain.Product;
import com.senior.phonerush.service.ProductService;

/** Product read endpoint (the uncached read path). */
@RestController
public class ProductController {

    private final ProductService products;

    public ProductController(ProductService products) {
        this.products = products;
    }

    /** {@code holdMs} (lab mode only) keeps the database connection busy first to emulate a slow query. */
    @GetMapping("/products/{sku}")
    public Product get(@PathVariable String sku, @RequestParam(name = "holdMs", defaultValue = "0") int holdMs) {
        return products.get(Ids.sku(sku), holdMs);
    }
}
`````

## `src/main/java/com/senior/phonerush/api/RequestContext.java`

`````java
package com.senior.phonerush.api;

import java.util.function.Supplier;

/**
 * Per-request context: a request id and an optional absolute deadline. It lives in a {@link ThreadLocal}, which works on
 * platform and virtual threads alike but is NOT inherited by threads the application starts itself. Work handed to another
 * thread must capture the context explicitly with {@link #wrap(Runnable)} (scenario S02-10 shows the failure and the fix).
 * Java 21 offers scoped values only as a preview feature, so they are deliberately not used.
 */
public final class RequestContext {

    private static final ThreadLocal<RequestContext> CURRENT = new ThreadLocal<>();

    private final String requestId;
    private final long deadlineNanos;
    private final boolean hasDeadline;

    private RequestContext(String requestId, long deadlineNanos, boolean hasDeadline) {
        this.requestId = requestId;
        this.deadlineNanos = deadlineNanos;
        this.hasDeadline = hasDeadline;
    }

    /** Creates a context; {@code deadlineMs <= 0} means no deadline. */
    public static RequestContext of(String requestId, long deadlineMs) {
        if (deadlineMs <= 0) {
            return new RequestContext(requestId, 0L, false);
        }
        return new RequestContext(requestId, System.nanoTime() + deadlineMs * 1_000_000L, true);
    }

    static void set(RequestContext context) {
        CURRENT.set(context);
    }

    static void clear() {
        CURRENT.remove();
    }

    /** The context bound to the calling thread, or null when none was bound. */
    public static RequestContext current() {
        return CURRENT.get();
    }

    /** The request id on this thread, or {@code "none"} when the context did not reach it. */
    public static String currentRequestId() {
        RequestContext context = CURRENT.get();
        return context == null ? "none" : context.requestId;
    }

    /** Milliseconds left before the deadline on this thread; {@code Long.MAX_VALUE} when there is none. */
    public static long remainingMs() {
        RequestContext context = CURRENT.get();
        if (context == null || !context.hasDeadline) {
            return Long.MAX_VALUE;
        }
        long left = (context.deadlineNanos - System.nanoTime()) / 1_000_000L;
        return Math.max(left, 0L);
    }

    /** Throws 504 when a deadline exists and is spent. Call between the steps of a request. */
    public static void requireTime() {
        if (remainingMs() == 0L) {
            throw new ApiException(504, "deadline_exceeded", "request deadline exceeded");
        }
    }

    public String requestId() {
        return requestId;
    }

    /** Captures this thread's context and re-binds it on whichever thread runs the returned task. */
    public static Runnable wrap(Runnable task) {
        RequestContext captured = CURRENT.get();
        return () -> {
            RequestContext previous = CURRENT.get();
            if (captured == null) {
                CURRENT.remove();
            } else {
                CURRENT.set(captured);
            }
            try {
                task.run();
            } finally {
                if (previous == null) {
                    CURRENT.remove();
                } else {
                    CURRENT.set(previous);
                }
            }
        };
    }

    /**
     * Supplier flavour of {@link #wrap(Runnable)}. It has its own name on purpose: a method reference such as
     * {@code RequestContext::currentRequestId} fits both functional interfaces, so overloading {@code wrap} would be ambiguous.
     */
    public static <T> Supplier<T> wrapSupplier(Supplier<T> task) {
        RequestContext captured = CURRENT.get();
        return () -> {
            RequestContext previous = CURRENT.get();
            if (captured == null) {
                CURRENT.remove();
            } else {
                CURRENT.set(captured);
            }
            try {
                return task.get();
            } finally {
                if (previous == null) {
                    CURRENT.remove();
                } else {
                    CURRENT.set(previous);
                }
            }
        };
    }
}
`````

## `src/main/java/com/senior/phonerush/api/RequestContextFilter.java`

`````java
package com.senior.phonerush.api;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Binds a {@link RequestContext} to the serving thread. {@code X-Request-Id} is accepted only when it is 1-64 characters of
 * {@code [A-Za-z0-9_-]} (so a client cannot inject log-forging characters); otherwise a UUID is generated. The optional
 * {@code X-Deadline-Ms} header (1..30000) is the caller's remaining time budget; anything else is rejected with 400 before
 * the request does any work. The id is echoed in the {@code X-Request-Id} response header.
 */
@Component
public class RequestContextFilter extends OncePerRequestFilter {

    private static final Pattern ID = Pattern.compile("[A-Za-z0-9_-]{1,64}");
    private static final long MAX_DEADLINE_MS = 30_000L;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String presentedId = request.getHeader("X-Request-Id");
        String requestId = presentedId != null && ID.matcher(presentedId).matches() ? presentedId : UUID.randomUUID().toString();
        long deadlineMs = 0L;
        String deadlineHeader = request.getHeader("X-Deadline-Ms");
        if (deadlineHeader != null) {
            try {
                deadlineMs = Long.parseLong(deadlineHeader.trim());
            } catch (NumberFormatException e) {
                deadlineMs = -1L;
            }
            if (deadlineMs < 1L || deadlineMs > MAX_DEADLINE_MS) {
                response.setStatus(400);
                response.setContentType("application/json");
                response.getOutputStream().write(
                        ("{\"status\":400,\"error\":\"invalid_request\",\"message\":\"X-Deadline-Ms must be 1..30000\"}")
                                .getBytes(StandardCharsets.UTF_8));
                return;
            }
        }
        response.setHeader("X-Request-Id", requestId);
        RequestContext.set(RequestContext.of(requestId, deadlineMs));
        try {
            chain.doFilter(request, response);
        } finally {
            RequestContext.clear();
        }
    }
}
`````

## `src/main/java/com/senior/phonerush/api/ReservationController.java`

`````java
package com.senior.phonerush.api;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.senior.phonerush.admission.Admission;
import com.senior.phonerush.repo.ReservationRepository;
import com.senior.phonerush.service.ConfirmService;

/** Reservation read and confirm endpoints. */
@RestController
public class ReservationController {

    /** Request body of the confirm call. */
    public record ConfirmRequest(String paymentMethod) {
    }

    private final ConfirmService confirm;
    private final ReservationRepository reservations;
    private final Admission admission;

    public ReservationController(ConfirmService confirm, ReservationRepository reservations, Admission admission) {
        this.confirm = confirm;
        this.reservations = reservations;
        this.admission = admission;
    }

    @PostMapping("/reservations/{id}/confirm")
    public ReservationResponse confirm(@PathVariable String id, @RequestBody ConfirmRequest body) {
        UUID reservationId = Ids.reservationId(id);
        if (body == null || body.paymentMethod() == null) {
            throw new ApiException(400, "invalid_request", "paymentMethod is required");
        }
        return ReservationResponse.of(confirm.confirm(reservationId, body.paymentMethod()));
    }

    @GetMapping("/reservations/{id}")
    public ReservationResponse get(@PathVariable String id) {
        UUID reservationId = Ids.reservationId(id);
        RequestContext.requireTime();
        return admission.read().execute(RequestContext.remainingMs(), () -> reservations.findById(reservationId)
                .map(ReservationResponse::of)
                .orElseThrow(() -> new ApiException(404, "reservation_not_found", "no such reservation")));
    }
}
`````

## `src/main/java/com/senior/phonerush/api/ReservationResponse.java`

`````java
package com.senior.phonerush.api;

import com.senior.phonerush.domain.Reservation;
import com.senior.phonerush.service.ReserveOutcome;

/**
 * JSON view of a reservation. Times are ISO-8601 UTC strings; {@code replayed} is true when the response repeats an earlier
 * result for the same idempotency key (or an already confirmed reservation).
 */
public record ReservationResponse(
        String reservationId, String shopperId, String sku, int qty, String status, String expiresAt,
        String paymentRef, boolean replayed) {

    public static ReservationResponse of(ReserveOutcome outcome) {
        Reservation r = outcome.reservation();
        return new ReservationResponse(
                r.id().toString(), r.shopperId(), r.sku(), r.qty(), r.status().name(), r.expiresAt().toString(),
                r.paymentRef(), outcome.replayed());
    }

    public static ReservationResponse of(Reservation r) {
        return of(new ReserveOutcome(r, false));
    }
}
`````

## `src/main/java/com/senior/phonerush/config/ClockConfig.java`

`````java
package com.senior.phonerush.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The single source of time. Reservation deadlines and the expiry sweep take "now" from this clock instead of SQL
 * {@code now()}, so tests can substitute a controllable clock. Trade-off (ADR-006): replicas with skewed clocks would
 * disagree about expiry; one database clock would not.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
`````

## `src/main/java/com/senior/phonerush/config/PhoneRushProperties.java`

`````java
package com.senior.phonerush.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed view of the {@code phonerush.*} properties. Defaults live in {@code application.properties}; the nested records
 * only describe the shape. Unsafe or unbounded choices are validated in {@link StrategyConfig}, not here.
 *
 * @param fixture     the seeded product and its stock
 * @param reservation reservation time-to-live and the checkout strategy
 * @param expiry      the background expiry worker
 * @param admission   bounded-admission lanes
 * @param admin       the administration token (empty means admin disabled)
 * @param lab         lab-only switches
 */
@ConfigurationProperties(prefix = "phonerush")
public record PhoneRushProperties(
        Fixture fixture, Reservation reservation, Expiry expiry, Admission admission, Admin admin, Lab lab) {

    /** Seeded SKU and initial stock. */
    public record Fixture(String sku, int stock) {
    }

    /** {@code mode} is {@code atomic} (correct) or {@code unsafe} (flawed baseline, lab only). */
    public record Reservation(int ttlSeconds, String mode) {
    }

    /** The expiry worker: enabled flag, period in milliseconds and the maximum rows swept per run. */
    public record Expiry(boolean workerEnabled, long intervalMs, int batch) {
    }

    /** {@code mode} is {@code bounded} or {@code unbounded} (lab only); one {@link Lane} per class of work. */
    public record Admission(String mode, Lane checkout, Lane read) {
    }

    /** Limits of one admission lane. */
    public record Lane(int maxConcurrent, int maxQueue, long maxWaitMs) {
    }

    /** Administration token; empty disables the admin endpoints. */
    public record Admin(String token) {
    }

    /** Lab switch and the optional gap that widens the unsafe read-modify-write window. */
    public record Lab(boolean enabled, long unsafeGapMs) {
    }
}
`````

## `src/main/java/com/senior/phonerush/config/StrategyConfig.java`

`````java
package com.senior.phonerush.config;

import java.time.Clock;
import java.time.Duration;
import java.util.Locale;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

import com.senior.phonerush.repo.CartRepository;
import com.senior.phonerush.repo.InventoryRepository;
import com.senior.phonerush.repo.ReservationRepository;
import com.senior.phonerush.repo.StockEventRepository;
import com.senior.phonerush.service.AtomicCheckoutStrategy;
import com.senior.phonerush.service.CheckoutStrategy;
import com.senior.phonerush.service.UnsafeCheckoutStrategy;

/**
 * Chooses the checkout implementation. The flawed baseline cannot be selected unless lab mode is on, so a production-like
 * start can never run it by accident (the application refuses to start instead).
 */
@Configuration
public class StrategyConfig {

    @Bean
    public CheckoutStrategy checkoutStrategy(
            PhoneRushProperties props, InventoryRepository inventory, CartRepository carts,
            ReservationRepository reservations, StockEventRepository events,
            PlatformTransactionManager txManager, Clock clock) {
        if (props.reservation().ttlSeconds() < 1) {
            throw new IllegalStateException("phonerush.reservation.ttl-seconds must be at least 1");
        }
        if (props.expiry().batch() < 1 || props.expiry().intervalMs() < 50) {
            throw new IllegalStateException("phonerush.expiry.batch must be >= 1 and phonerush.expiry.interval-ms >= 50");
        }
        Duration ttl = Duration.ofSeconds(props.reservation().ttlSeconds());
        return switch (props.reservation().mode().toLowerCase(Locale.ROOT)) {
            case "atomic" -> new AtomicCheckoutStrategy(inventory, carts, reservations, events, txManager, clock, ttl);
            case "unsafe" -> {
                if (!props.lab().enabled()) {
                    throw new IllegalStateException(
                            "phonerush.reservation.mode=unsafe is a flawed lab baseline and requires phonerush.lab.enabled=true");
                }
                yield new UnsafeCheckoutStrategy(
                        inventory, carts, reservations, events, clock, ttl, Math.max(0L, props.lab().unsafeGapMs()));
            }
            default -> throw new IllegalStateException(
                    "phonerush.reservation.mode must be atomic or unsafe, was: " + props.reservation().mode());
        };
    }
}
`````

## `src/main/java/com/senior/phonerush/domain/CartLine.java`

`````java
package com.senior.phonerush.domain;

/** One line of a shopper's cart. Adding a line never touches stock. */
public record CartLine(String sku, int qty) {
}
`````

## `src/main/java/com/senior/phonerush/domain/Product.java`

`````java
package com.senior.phonerush.domain;

/** A sellable product with its current availability. Amounts are simulated, in minor units of {@code currency}. */
public record Product(String sku, String name, long priceMinor, String currency, int available) {
}
`````

## `src/main/java/com/senior/phonerush/domain/Reservation.java`

`````java
package com.senior.phonerush.domain;

import java.time.Instant;
import java.util.UUID;

/**
 * A stock reservation row.
 *
 * @param id             server-generated identifier
 * @param idempotencyKey the client's key; unique across all reservations
 * @param shopperId      the buyer
 * @param sku            the reserved product
 * @param qty            reserved units (positive)
 * @param status         current lifecycle state
 * @param paymentRef     simulated payment reference once confirmed, otherwise null
 * @param createdAt      creation time (injected clock)
 * @param expiresAt      deadline after which an unconfirmed reservation is released
 * @param updatedAt      last state change
 */
public record Reservation(
        UUID id,
        String idempotencyKey,
        String shopperId,
        String sku,
        int qty,
        ReservationStatus status,
        String paymentRef,
        Instant createdAt,
        Instant expiresAt,
        Instant updatedAt) {
}
`````

## `src/main/java/com/senior/phonerush/domain/ReservationStatus.java`

`````java
package com.senior.phonerush.domain;

/** Lifecycle of a reservation. RESERVED holds stock; CONFIRMED keeps it; EXPIRED returned it. */
public enum ReservationStatus {
    RESERVED,
    CONFIRMED,
    EXPIRED
}
`````

## `src/main/java/com/senior/phonerush/domain/StockView.java`

`````java
package com.senior.phonerush.domain;

/**
 * Inventory reconciliation for one SKU.
 *
 * @param sku        product
 * @param total      units in the fixture
 * @param available  units not held by any reservation
 * @param reserved   units held by RESERVED reservations
 * @param confirmed  units held by CONFIRMED reservations
 * @param reconciled invariant INV-STOCK: {@code available + reserved + confirmed == total} and {@code 0 <= available <= total}
 */
public record StockView(String sku, int total, int available, int reserved, int confirmed, boolean reconciled) {
}
`````

## `src/main/java/com/senior/phonerush/lab/Cli.java`

`````java
package com.senior.phonerush.lab;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tiny strict argument parser shared by the Week 02 lab command-line tools.
 *
 * <p>Three kinds of options, each declared up front (anything else is rejected):
 * <ul>
 *   <li><b>value options</b> {@code --key value}: at most once; a second occurrence fails ("given twice").</li>
 *   <li><b>flags</b> {@code --flag}: bare switches, at most once.</li>
 *   <li><b>repeatable options</b> {@code --header Name=Value}: may occur many times (at most 50); read them back
 *       with {@link #all(String)} in command-line order.</li>
 * </ul>
 *
 * <p>Rules: every argument must start with {@code --}; a value must exist and must not itself start with {@code --}
 * (so a forgotten value is reported instead of silently swallowing the next option); {@code --key=value} is NOT
 * supported. All failures are {@link IllegalArgumentException}s with a message that never echoes a rejected value,
 * so a secret passed by mistake does not end up in logs.
 *
 * <p>Public (package-level) API, deliberately small: {@code parse}, {@code has}, {@code required}, {@code string},
 * {@code integer}, {@code flag}, {@code all}.
 */
final class Cli {

    /** Upper bound for occurrences of one repeatable option. */
    private static final int MAX_REPEATS = 50;

    private final Map<String, String> values = new HashMap<>();
    private final Map<String, List<String>> repeated = new HashMap<>();
    private final Set<String> flags = new HashSet<>();
    private final Set<String> repeatableKeys;

    private Cli(Set<String> repeatableKeys) {
        this.repeatableKeys = Set.copyOf(repeatableKeys);
    }

    /** Parses with no repeatable options. */
    static Cli parse(String[] args, Set<String> valueKeys, Set<String> flagKeys) {
        return parse(args, valueKeys, flagKeys, Set.of());
    }

    /**
     * Parses {@code args} against the declared option names (without the leading dashes).
     *
     * @throws IllegalArgumentException for an unknown option, a duplicate non-repeatable option, a missing value or a
     *                                  stray argument
     * @throws IllegalStateException    when the same name is declared in more than one of the three sets (a bug in
     *                                  the calling tool, not a user error)
     */
    static Cli parse(String[] args, Set<String> valueKeys, Set<String> flagKeys, Set<String> repeatableKeys) {
        for (String key : repeatableKeys) {
            if (valueKeys.contains(key) || flagKeys.contains(key)) {
                throw new IllegalStateException("option declared twice: " + key);
            }
        }
        for (String key : flagKeys) {
            if (valueKeys.contains(key)) {
                throw new IllegalStateException("option declared twice: " + key);
            }
        }
        Cli cli = new Cli(repeatableKeys);
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (!arg.startsWith("--") || arg.length() == 2) {
                throw new IllegalArgumentException("unexpected argument (options start with --)");
            }
            String key = arg.substring(2);
            if (flagKeys.contains(key)) {
                if (!cli.flags.add(key)) {
                    throw new IllegalArgumentException("--" + key + " given twice");
                }
            } else if (valueKeys.contains(key) || repeatableKeys.contains(key)) {
                if (i + 1 >= args.length || args[i + 1].startsWith("--")) {
                    throw new IllegalArgumentException("--" + key + " needs a value");
                }
                String value = args[++i];
                if (repeatableKeys.contains(key)) {
                    List<String> list = cli.repeated.computeIfAbsent(key, k -> new ArrayList<>());
                    if (list.size() >= MAX_REPEATS) {
                        throw new IllegalArgumentException("--" + key + " given more than " + MAX_REPEATS + " times");
                    }
                    list.add(value);
                } else if (cli.values.putIfAbsent(key, value) != null) {
                    throw new IllegalArgumentException("--" + key + " given twice");
                }
            } else {
                throw new IllegalArgumentException("unknown option: --" + key);
            }
        }
        return cli;
    }

    /** True when the value option {@code key} was given. */
    boolean has(String key) {
        return values.containsKey(key);
    }

    /** The value of {@code key}, or {@code defaultValue} (which may be null) when it was not given. */
    String string(String key, String defaultValue) {
        return values.getOrDefault(key, defaultValue);
    }

    /** The value of {@code key}; fails with "--key is required" when it was not given. */
    String required(String key) {
        String value = values.get(key);
        if (value == null) {
            throw new IllegalArgumentException("--" + key + " is required");
        }
        return value;
    }

    /** Integer value of {@code key} restricted to {@code min..max}; {@code defaultValue} is returned unchecked when absent. */
    int integer(String key, int defaultValue, int min, int max) {
        String text = values.get(key);
        if (text == null) {
            return defaultValue;
        }
        int value;
        try {
            value = Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("--" + key + " must be an integer");
        }
        if (value < min || value > max) {
            throw new IllegalArgumentException("--" + key + " must be " + min + ".." + max + ", was " + value);
        }
        return value;
    }

    /** True when the bare flag {@code key} was given. */
    boolean flag(String key) {
        return flags.contains(key);
    }

    /**
     * All occurrences of a repeatable option in command-line order (empty when never given); the list is unmodifiable.
     *
     * @throws IllegalStateException when {@code name} was not declared repeatable in {@code parse} (a bug in the tool)
     */
    List<String> all(String name) {
        if (!repeatableKeys.contains(name)) {
            throw new IllegalStateException("option not declared repeatable: " + name);
        }
        List<String> list = repeated.get(name);
        return list == null ? List.of() : Collections.unmodifiableList(list);
    }
}
`````

## `src/main/java/com/senior/phonerush/lab/FlashSaleClient.java`

`````java
package com.senior.phonerush.lab;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The flash-sale shopper flow over HTTP for scenarios S02-01 .. S02-03: N shoppers add a phone to a cart, then all try
 * to reserve it at the same moment. The tool only REPORTS what happened; the scenario scripts assert on the output.
 *
 * <p>Command line:
 * <pre>
 *   --base URL            default http://127.0.0.1:20201 (loopback only: 127.0.0.1, localhost or [::1]; http only)
 *   --shoppers N          1..200, default 10; shopper ids are S001, S002, ...
 *   --sku SKU             default PHONE-001 (1..64 characters of letters, digits, _ and -)
 *   --qty Q               1..10, default 1 (the server accepts 1..2; anything else is a 400 reported as a failed cart)
 *   --key-mode unique|same|per-shopper   default unique
 *   --run-id TEXT         default run1 (1..32 characters of letters, digits, _ and -); makes keys deterministic
 *   --repeat-same-key N   1..10, default 1: each shopper sends its reserve request N times with the same key
 *   --sequential          flag: send the reserve calls one after another instead of releasing them together
 *   --stock-check         flag: after the tally, GET /inventory/{sku} and print inventory_* lines
 *   --timeout-ms N        100..60000, default 10000 (per request)
 * </pre>
 * {@code shoppers * repeat-same-key} is limited to 1000 concurrent requests.
 *
 * <p>Idempotency keys (always 8..64 characters of {@code [A-Za-z0-9_-]}, as the server requires):
 * <ul>
 *   <li>{@code unique}: {@code flash-<runId>-<NNN>} where NNN is the 3-digit shopper index; different per shopper,
 *       deterministic for a given run id.</li>
 *   <li>{@code same}: {@code flash-<runId>-shared}, ONE key for all shoppers. The first request wins; the others
 *       should get 422 idempotency_key_reused, and exactly one unit should be reserved.</li>
 *   <li>{@code per-shopper}: {@code shopper-<S###>}, derived from the shopper id only (the run id is ignored), so
 *       running the client again replays the earlier reservations instead of creating new ones.</li>
 * </ul>
 * With {@code --repeat-same-key N > 1} every shopper's N requests use that shopper's key (concurrent duplicate-key
 * test: one 201, the rest replays or in-flight conflicts).
 *
 * <p>Flow. Step 1 (sequential, one shopper at a time, so connection limits do not distort setup):
 * {@code PUT /carts/S001/items/<sku>} body {@code {"qty":Q}}, 200 expected. When EVERY cart fails the tool prints the
 * summary (with {@code reserve_requests=0}) and exits 1 without reserving. Otherwise step 2 runs for ALL shoppers
 * (a shopper whose cart failed will typically show up as {@code other}, from a 404 cart_empty): each request is
 * {@code POST /checkout/<id>/reserve} with header {@code Idempotency-Key}. Unless {@code --sequential}, all requests
 * are created first, wait on a start gate (a {@link CountDownLatch}) and are released together; each request runs on its
 * own virtual thread. Step 3 tallies.
 *
 * <p>Response parsing is plain regex extraction, NOT a JSON parser. Assumptions: the body is a flat JSON object with
 * double-quoted keys; string values contain no escaped quotes (true for ids, codes and enum names); the error body is
 * {@code {"status":409,"error":"out_of_stock","message":"..."}} ({@code "error":"..."} is read); a reservation body
 * contains {@code "reservationId":"<uuid>"} and {@code "replayed":true|false}; the inventory body contains numeric
 * {@code total}, {@code available}, {@code reserved}, {@code confirmed} and boolean {@code reconciled}. The first 8192
 * characters of a body are examined. The {@code "status"} field of the body is not used: classification uses the HTTP
 * status code plus the {@code error} code.
 *
 * <p>Output (one {@code key=value} per line):
 * <ul>
 *   <li>{@code base}, {@code shoppers}, {@code sku}, {@code qty}, {@code key_mode}, {@code run_id},
 *       {@code repeat_same_key}, {@code sequential}: configuration echoed.</li>
 *   <li>{@code carts_ok} (HTTP 200), {@code carts_failed} (anything else, including timeouts).</li>
 *   <li>{@code reserve_requests}: reserve requests issued (shoppers * repeat-same-key); the next eight keys partition
 *       them: {@code reserved} (HTTP 201), {@code replayed} (HTTP 200 whose body has {@code "replayed":true}),
 *       {@code out_of_stock} (409 with error out_of_stock), {@code already_reserved} (409 with error
 *       already_reserved), {@code key_reused} (422 with error idempotency_key_reused), {@code rejected_503} (any 503:
 *       admission_rejected or db_busy), {@code deadline_504} (any 504), {@code other} (everything else, including
 *       timeouts and connection errors); when {@code other > 0}, {@code other_status_<code>} lines give the HTTP status
 *       breakdown ({@code timeout} and {@code connection_error} for requests without a response).</li>
 *   <li>{@code distinct_reservation_ids}: number of distinct reservationId values seen in 201 and replayed 200 bodies,
 *       then one line {@code reservation_id=<id> shopper=<S###>} per id, sorted by id (shopper = the shopper whose
 *       request first returned that id, in shopper order).</li>
 *   <li>With {@code --stock-check}: {@code inventory_total}, {@code inventory_available}, {@code inventory_reserved},
 *       {@code inventory_confirmed}, {@code inventory_reconciled}, or {@code inventory_check=failed}.</li>
 * </ul>
 *
 * <p>Exit status: 0 when the run completed (whatever the outcomes), 2 on usage errors (including a refused
 * non-loopback target), 1 when cart setup failed for every shopper.
 */
public final class FlashSaleClient {

    private static final Pattern SKU = Pattern.compile("[A-Za-z0-9_-]{1,64}");
    private static final Pattern RUN_ID = Pattern.compile("[A-Za-z0-9_-]{1,32}");
    private static final int MAX_REQUESTS = 1_000;
    private static final int MAX_BODY_CHARS = 8_192;
    private static final int STATUS_TIMEOUT = -2;
    private static final int STATUS_CONNECTION_ERROR = -1;

    private record Config(String origin, int shoppers, String sku, int qty, String keyMode, String runId,
                          int repeat, boolean sequential, boolean stockCheck, long timeoutMs) {
    }

    /** One finished HTTP exchange; status is negative when no response arrived. */
    private record Outcome(int shopperIndex, int status, String body) {
    }

    private FlashSaleClient() {
    }

    public static void main(String[] args) throws InterruptedException {
        Config config;
        try {
            config = parseConfig(args);
        } catch (IllegalArgumentException e) {
            usage(e.getMessage());
            return;
        }
        HttpClient client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .proxy(HttpClient.Builder.NO_PROXY)
                .followRedirects(HttpClient.Redirect.NEVER)
                .connectTimeout(Duration.ofMillis(Math.min(config.timeoutMs(), 5_000L)))
                .build();
        int exitCode = run(config, client);
        System.out.flush();
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }

    private static void usage(String message) {
        System.err.println("error: " + message);
        System.err.println("usage: FlashSaleClient [--base URL] [--shoppers 1..200] [--sku SKU] [--qty 1..10]");
        System.err.println("       [--key-mode unique|same|per-shopper] [--run-id TEXT] [--repeat-same-key 1..10]");
        System.err.println("       [--sequential] [--stock-check] [--timeout-ms 100..60000]");
        System.err.println("       --base must be http://127.0.0.1:PORT, http://localhost:PORT or http://[::1]:PORT");
        System.exit(2);
    }

    private static Config parseConfig(String[] args) {
        Cli cli = Cli.parse(args,
                Set.of("base", "shoppers", "sku", "qty", "key-mode", "run-id", "repeat-same-key", "timeout-ms"),
                Set.of("sequential", "stock-check"));
        String origin = LoadGenerator.requireLoopback(cli.string("base", "http://127.0.0.1:20201"));
        int shoppers = cli.integer("shoppers", 10, 1, 200);
        String sku = cli.string("sku", "PHONE-001");
        if (!SKU.matcher(sku).matches()) {
            throw new IllegalArgumentException("--sku must be 1..64 characters of letters, digits, _ and -");
        }
        int qty = cli.integer("qty", 1, 1, 10);
        String keyMode = cli.string("key-mode", "unique");
        switch (keyMode) {
            case "unique", "same", "per-shopper" -> {
            }
            default -> throw new IllegalArgumentException("--key-mode must be unique, same or per-shopper");
        }
        String runId = cli.string("run-id", "run1");
        if (!RUN_ID.matcher(runId).matches()) {
            throw new IllegalArgumentException("--run-id must be 1..32 characters of letters, digits, _ and -");
        }
        int repeat = cli.integer("repeat-same-key", 1, 1, 10);
        if ((long) shoppers * repeat > MAX_REQUESTS) {
            throw new IllegalArgumentException("--shoppers times --repeat-same-key must not exceed " + MAX_REQUESTS);
        }
        long timeoutMs = cli.integer("timeout-ms", 10_000, 100, 60_000);
        return new Config(origin, shoppers, sku, qty, keyMode, runId, repeat, cli.flag("sequential"),
                cli.flag("stock-check"), timeoutMs);
    }

    // ------------------------------------------------------------------------------------------------- the flow

    private static int run(Config config, HttpClient client) throws InterruptedException {
        // Step 1: carts, one shopper at a time.
        int cartsOk = 0;
        int cartsFailed = 0;
        for (int i = 1; i <= config.shoppers(); i++) {
            Outcome outcome = send(client, cartRequest(config, i), i, config.timeoutMs());
            if (outcome.status() == 200) {
                cartsOk++;
            } else {
                cartsFailed++;
            }
        }

        // Step 2: reserve, all released together unless --sequential.
        Outcome[] outcomes = new Outcome[0];
        if (cartsOk > 0) {
            outcomes = config.sequential() ? reserveSequentially(config, client) : reserveTogether(config, client);
        }

        // Step 3: tally.
        int reserved = 0;
        int replayed = 0;
        int outOfStock = 0;
        int alreadyReserved = 0;
        int keyReused = 0;
        int rejected503 = 0;
        int deadline504 = 0;
        int other = 0;
        Map<Integer, Integer> otherStatuses = new TreeMap<>();
        Map<String, String> reservationShopper = new TreeMap<>();
        for (Outcome outcome : outcomes) {
            int status = outcome.status();
            String error = jsonString(outcome.body(), "error");
            if (status == 201) {
                reserved++;
                rememberReservation(reservationShopper, outcome);
            } else if (status == 200 && "true".equals(jsonBoolean(outcome.body(), "replayed"))) {
                replayed++;
                rememberReservation(reservationShopper, outcome);
            } else if (status == 409 && "out_of_stock".equals(error)) {
                outOfStock++;
            } else if (status == 409 && "already_reserved".equals(error)) {
                alreadyReserved++;
            } else if (status == 422 && "idempotency_key_reused".equals(error)) {
                keyReused++;
            } else if (status == 503) {
                rejected503++;
            } else if (status == 504) {
                deadline504++;
            } else {
                other++;
                otherStatuses.merge(status, 1, Integer::sum);
            }
        }

        System.out.println("base=" + config.origin());
        System.out.println("shoppers=" + config.shoppers());
        System.out.println("sku=" + config.sku());
        System.out.println("qty=" + config.qty());
        System.out.println("key_mode=" + config.keyMode());
        System.out.println("run_id=" + config.runId());
        System.out.println("repeat_same_key=" + config.repeat());
        System.out.println("sequential=" + config.sequential());
        System.out.println("carts_ok=" + cartsOk);
        System.out.println("carts_failed=" + cartsFailed);
        System.out.println("reserve_requests=" + outcomes.length);
        System.out.println("reserved=" + reserved);
        System.out.println("replayed=" + replayed);
        System.out.println("out_of_stock=" + outOfStock);
        System.out.println("already_reserved=" + alreadyReserved);
        System.out.println("key_reused=" + keyReused);
        System.out.println("rejected_503=" + rejected503);
        System.out.println("deadline_504=" + deadline504);
        System.out.println("other=" + other);
        for (Map.Entry<Integer, Integer> entry : otherStatuses.entrySet()) {
            String name = entry.getKey() == STATUS_TIMEOUT ? "timeout"
                    : entry.getKey() == STATUS_CONNECTION_ERROR ? "connection_error" : Integer.toString(entry.getKey());
            System.out.println("other_status_" + name + "=" + entry.getValue());
        }
        System.out.println("distinct_reservation_ids=" + reservationShopper.size());
        for (Map.Entry<String, String> entry : reservationShopper.entrySet()) {
            System.out.println("reservation_id=" + entry.getKey() + " shopper=" + entry.getValue());
        }
        if (config.stockCheck()) {
            printInventory(config, client);
        }
        return cartsOk == 0 ? 1 : 0;
    }

    private static void rememberReservation(Map<String, String> reservationShopper, Outcome outcome) {
        String id = jsonString(outcome.body(), "reservationId");
        if (id != null) {
            reservationShopper.putIfAbsent(id, shopperId(outcome.shopperIndex()));
        }
    }

    private static Outcome[] reserveSequentially(Config config, HttpClient client) throws InterruptedException {
        int total = config.shoppers() * config.repeat();
        Outcome[] outcomes = new Outcome[total];
        for (int task = 0; task < total; task++) {
            int shopper = task / config.repeat() + 1;
            outcomes[task] = send(client, reserveRequest(config, shopper), shopper, config.timeoutMs());
        }
        return outcomes;
    }

    private static Outcome[] reserveTogether(Config config, HttpClient client) throws InterruptedException {
        int total = config.shoppers() * config.repeat();
        CountDownLatch ready = new CountDownLatch(total);
        CountDownLatch go = new CountDownLatch(1);
        Outcome[] outcomes = new Outcome[total];
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<Outcome>> futures = new ArrayList<>(total);
            for (int task = 0; task < total; task++) {
                final int shopper = task / config.repeat() + 1;
                Callable<Outcome> work = () -> {
                    ready.countDown();
                    try {
                        go.await();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return new Outcome(shopper, STATUS_CONNECTION_ERROR, "");
                    }
                    return send(client, reserveRequest(config, shopper), shopper, config.timeoutMs());
                };
                futures.add(executor.submit(work));
            }
            if (!ready.await(30, TimeUnit.SECONDS)) {
                System.err.println("warning: not every request reached the start gate within 30 s; releasing anyway");
            }
            go.countDown();
            long waitMs = config.timeoutMs() + 30_000L;
            for (int task = 0; task < total; task++) {
                int shopper = task / config.repeat() + 1;
                try {
                    outcomes[task] = futures.get(task).get(waitMs, TimeUnit.MILLISECONDS);
                } catch (ExecutionException | TimeoutException e) {
                    outcomes[task] = new Outcome(shopper, STATUS_CONNECTION_ERROR, "");
                }
            }
        }
        return outcomes;
    }

    // ---------------------------------------------------------------------------------------------- requests

    private static String shopperId(int index) {
        return String.format(Locale.ROOT, "S%03d", index);
    }

    private static String keyFor(Config config, int shopperIndex) {
        return switch (config.keyMode()) {
            case "same" -> "flash-" + config.runId() + "-shared";
            case "per-shopper" -> "shopper-" + shopperId(shopperIndex);
            default -> "flash-" + config.runId() + "-" + String.format(Locale.ROOT, "%03d", shopperIndex);
        };
    }

    private static HttpRequest cartRequest(Config config, int shopperIndex) {
        return HttpRequest.newBuilder(URI.create(config.origin() + "/carts/" + shopperId(shopperIndex)
                        + "/items/" + config.sku()))
                .timeout(Duration.ofMillis(config.timeoutMs()))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString("{\"qty\":" + config.qty() + "}"))
                .build();
    }

    private static HttpRequest reserveRequest(Config config, int shopperIndex) {
        return HttpRequest.newBuilder(URI.create(config.origin() + "/checkout/" + shopperId(shopperIndex) + "/reserve"))
                .timeout(Duration.ofMillis(config.timeoutMs()))
                .header("Idempotency-Key", keyFor(config, shopperIndex))
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();
    }

    /** Sends one request; never throws except for interruption. No response means a negative status. */
    private static Outcome send(HttpClient client, HttpRequest request, int shopperIndex, long timeoutMs)
            throws InterruptedException {
        try {
            HttpResponse<String> response = client.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            String body = response.body();
            if (body == null) {
                body = "";
            } else if (body.length() > MAX_BODY_CHARS) {
                body = body.substring(0, MAX_BODY_CHARS);
            }
            return new Outcome(shopperIndex, response.statusCode(), body);
        } catch (HttpTimeoutException e) {
            return new Outcome(shopperIndex, STATUS_TIMEOUT, "");
        } catch (IOException | RuntimeException e) {
            return new Outcome(shopperIndex, STATUS_CONNECTION_ERROR, "");
        }
    }

    private static void printInventory(Config config, HttpClient client) throws InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(config.origin() + "/inventory/" + config.sku()))
                .timeout(Duration.ofMillis(config.timeoutMs()))
                .header("Accept", "application/json")
                .GET()
                .build();
        Outcome outcome = send(client, request, 0, config.timeoutMs());
        String total = jsonNumber(outcome.body(), "total");
        String available = jsonNumber(outcome.body(), "available");
        if (outcome.status() != 200 || total == null || available == null) {
            System.out.println("inventory_check=failed");
            return;
        }
        System.out.println("inventory_total=" + total);
        System.out.println("inventory_available=" + available);
        System.out.println("inventory_reserved=" + orUnknown(jsonNumber(outcome.body(), "reserved")));
        System.out.println("inventory_confirmed=" + orUnknown(jsonNumber(outcome.body(), "confirmed")));
        System.out.println("inventory_reconciled=" + orUnknown(jsonBoolean(outcome.body(), "reconciled")));
    }

    private static String orUnknown(String value) {
        return value == null ? "unknown" : value;
    }

    // ------------------------------------------------------------------------------------ response extraction

    private static String extract(String body, String key, String valuePattern) {
        Matcher matcher = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*" + valuePattern).matcher(body);
        return matcher.find() ? matcher.group(1) : null;
    }

    /** Value of {@code "key":"..."}, or null when absent or not a string. */
    private static String jsonString(String body, String key) {
        return extract(body, key, "\"([^\"\\\\]*)\"");
    }

    /** "true" or "false" for {@code "key":true|false}, or null. */
    private static String jsonBoolean(String body, String key) {
        return extract(body, key, "(true|false)");
    }

    /** Digits of {@code "key":123} (optionally negative), or null. */
    private static String jsonNumber(String body, String key) {
        return extract(body, key, "(-?\\d{1,18})");
    }
}
`````

## `src/main/java/com/senior/phonerush/lab/LabController.java`

`````java
package com.senior.phonerush.lab;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

import javax.sql.DataSource;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.phonerush.admission.Admission;
import com.senior.phonerush.api.ApiException;
import com.senior.phonerush.api.RequestContext;
import com.senior.phonerush.repo.InventoryRepository;

import jakarta.annotation.PreDestroy;

/**
 * LAB-ONLY endpoints that deliberately misbehave so that connection pools, deadlines, pinning and context propagation can
 * be observed. The whole controller exists only when {@code phonerush.lab.enabled=true} (otherwise the paths answer 404),
 * and the server is bound to 127.0.0.1. Every duration is capped at 5000 ms.
 */
@RestController
@ConditionalOnProperty(prefix = "phonerush.lab", name = "enabled", havingValue = "true")
public class LabController {

    private static final int MAX_MS = 5000;
    private static final int STRIPES = 64;

    /** Result of {@code /lab/hold}. */
    public record HoldResponse(int heldMs) {
    }

    /** Result of {@code /lab/slow} when the statement finished before its deadline. */
    public record SlowResponse(int sleptMs, int deadlineMs) {
    }

    /** Result of {@code /lab/pin} and {@code /lab/nopin}. */
    public record PinResponse(String variant, int ms, boolean virtualThread) {
    }

    /** What request id each kind of thread saw; {@code none} means the context did not reach that thread. */
    public record ContextResponse(
            String requestThread, String naivePlatform, String wrappedPlatform, String naiveVirtual,
            String wrappedVirtual) {
    }

    private final Admission admission;
    private final InventoryRepository inventory;
    private final TransactionTemplate readTx;
    private final DataSource dataSource;
    private final Object[] monitors = new Object[STRIPES];
    private final ReentrantLock[] locks = new ReentrantLock[STRIPES];
    private final AtomicInteger stripe = new AtomicInteger();
    private final ExecutorService platformPool = Executors.newFixedThreadPool(2, daemonFactory("lab-platform-"));
    private final ExecutorService virtualPool = Executors.newVirtualThreadPerTaskExecutor();

    public LabController(
            Admission admission, InventoryRepository inventory, PlatformTransactionManager txManager,
            DataSource dataSource) {
        this.admission = admission;
        this.inventory = inventory;
        this.readTx = new TransactionTemplate(txManager);
        this.readTx.setReadOnly(true);
        this.readTx.setTimeout(10);
        this.dataSource = dataSource;
        for (int i = 0; i < STRIPES; i++) {
            monitors[i] = new Object();
            locks[i] = new ReentrantLock();
        }
    }

    @PreDestroy
    void shutdown() {
        platformPool.shutdownNow();
        virtualPool.shutdownNow();
    }

    /**
     * Holds one pooled connection for {@code ms} inside a read-only transaction ({@code pg_sleep} runs in PostgreSQL). Uses
     * the read admission lane. The read-only transaction has a 10 s timeout, which Spring also applies as the statement
     * timeout inside the transaction, so the default 2 s query timeout does NOT cut a hold here (it does cut statements
     * that run outside a transaction template).
     */
    @GetMapping("/lab/hold")
    public HoldResponse hold(@RequestParam("ms") int ms) {
        checkMs(ms);
        RequestContext.requireTime();
        return admission.read().execute(RequestContext.remainingMs(), () -> readTx.execute(status -> {
            inventory.sleep(ms / 1000.0);
            return new HoldResponse(ms);
        }));
    }

    /**
     * A statement with its own server-side deadline: {@code SET LOCAL statement_timeout} makes PostgreSQL cancel the query
     * (SQLSTATE 57014) after {@code deadlineMs}, which is mapped to 504. This shows real cancellation. A client that merely
     * disconnects cancels nothing: see scenario S02-10.
     */
    @GetMapping("/lab/slow")
    public SlowResponse slow(@RequestParam("ms") int ms, @RequestParam(name = "deadlineMs", defaultValue = "0") int deadlineMs) {
        checkMs(ms);
        if (deadlineMs < 0 || deadlineMs > MAX_MS) {
            throw new ApiException(400, "invalid_request", "deadlineMs must be 0.." + MAX_MS);
        }
        RequestContext.requireTime();
        return admission.read().execute(RequestContext.remainingMs(), () -> runSlow(ms, deadlineMs));
    }

    private SlowResponse runSlow(int ms, int deadlineMs) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                if (deadlineMs > 0) {
                    try (Statement statement = connection.createStatement()) {
                        statement.execute("SET LOCAL statement_timeout = " + deadlineMs);
                    }
                }
                try (PreparedStatement sleep = connection.prepareStatement("SELECT pg_sleep(?)")) {
                    sleep.setDouble(1, ms / 1000.0);
                    sleep.execute();
                }
                connection.commit();
                return new SlowResponse(ms, deadlineMs);
            } catch (SQLException e) {
                connection.rollback();
                if ("57014".equals(e.getSQLState())) {
                    throw new ApiException(504, "deadline_exceeded", "the statement was cancelled by its deadline");
                }
                throw new ApiException(503, "db_busy", "database error while running the slow statement");
            }
        } catch (SQLException e) {
            throw new ApiException(503, "db_busy", "no database connection available");
        }
    }

    /**
     * Waits {@code ms} while holding a {@code synchronized} monitor. On Java 21 a virtual thread that blocks inside
     * {@code synchronized} is PINNED to its carrier thread, so with few carriers the whole server stalls. Striped monitors
     * keep contention low and prevent the JIT from eliding the lock.
     */
    @GetMapping("/lab/pin")
    public PinResponse pin(@RequestParam("ms") int ms) throws InterruptedException {
        checkMs(ms);
        synchronized (monitors[Math.floorMod(stripe.getAndIncrement(), STRIPES)]) {
            Thread.sleep(ms);
        }
        return new PinResponse("synchronized", ms, Thread.currentThread().isVirtual());
    }

    /** The same wait with {@link ReentrantLock}: a virtual thread unmounts while it sleeps, so no carrier is pinned. */
    @GetMapping("/lab/nopin")
    public PinResponse nopin(@RequestParam("ms") int ms) throws InterruptedException {
        checkMs(ms);
        ReentrantLock lock = locks[Math.floorMod(stripe.getAndIncrement(), STRIPES)];
        lock.lockInterruptibly();
        try {
            Thread.sleep(ms);
        } finally {
            lock.unlock();
        }
        return new PinResponse("reentrantlock", ms, Thread.currentThread().isVirtual());
    }

    /**
     * Context propagation: the request id as seen on the request thread, on a naively started executor thread (the
     * {@link ThreadLocal} does not follow, so it prints {@code none}) and on a thread that ran a task captured with
     * {@link RequestContext#wrapSupplier}. Both a platform pool and a virtual-thread-per-task executor are shown.
     */
    @GetMapping("/lab/context")
    public ContextResponse context() throws Exception {
        String requestThread = RequestContext.currentRequestId();
        return new ContextResponse(
                requestThread,
                await(CompletableFuture.supplyAsync(RequestContext::currentRequestId, platformPool)),
                await(CompletableFuture.supplyAsync(RequestContext.wrapSupplier(RequestContext::currentRequestId), platformPool)),
                await(CompletableFuture.supplyAsync(RequestContext::currentRequestId, virtualPool)),
                await(CompletableFuture.supplyAsync(RequestContext.wrapSupplier(RequestContext::currentRequestId), virtualPool)));
    }

    private static String await(CompletableFuture<String> future) throws Exception {
        try {
            return future.get(2, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            throw new ApiException(504, "deadline_exceeded", "helper thread did not answer in time");
        }
    }

    private static void checkMs(int ms) {
        if (ms < 1 || ms > MAX_MS) {
            throw new ApiException(400, "invalid_request", "ms must be 1.." + MAX_MS);
        }
    }

    private static ThreadFactory daemonFactory(String prefix) {
        AtomicInteger counter = new AtomicInteger();
        return runnable -> {
            Thread thread = new Thread(runnable, prefix + counter.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
    }
}
`````

## `src/main/java/com/senior/phonerush/lab/LittleLaw.java`

`````java
package com.senior.phonerush.lab;

import java.util.Locale;
import java.util.Set;

/**
 * Little's Law arithmetic for a connection pool (scenarios S02-05 and S02-06). Pure calculation, no network.
 *
 * <p>Command line: {@code --pool N} (1..10000, required) {@code --hold-ms M} (1..3600000, required)
 * {@code [--concurrency C]} (1..1000000).
 *
 * <p>Everything printed is ILLUSTRATIVE, an upper bound from arithmetic, not a measurement:
 * <ul>
 *   <li>{@code ideal_max_tps} = {@code N / (M / 1000)}: with N connections each held M milliseconds per request, at
 *       most this many requests per second can complete, assuming perfect packing and zero overhead.</li>
 *   <li>With {@code --concurrency C}: C requests arrive at the same instant and are served in waves of N, each wave
 *       taking M ms. {@code expected_wait_ms} is the AVERAGE time a request waits for a connection before its own hold
 *       starts (wave index times M, averaged over all C requests); {@code worst_wait_ms} is the wait of the last wave;
 *       {@code last_completion_ms} is when the final request finishes (waves times M).</li>
 * </ul>
 */
public final class LittleLaw {

    private LittleLaw() {
    }

    public static void main(String[] args) {
        try {
            Cli cli = Cli.parse(args, Set.of("pool", "hold-ms", "concurrency"), Set.of());
            if (!cli.has("pool") || !cli.has("hold-ms")) {
                throw new IllegalArgumentException("--pool and --hold-ms are required");
            }
            long pool = cli.integer("pool", 0, 1, 10_000);
            long holdMs = cli.integer("hold-ms", 0, 1, 3_600_000);
            boolean withConcurrency = cli.has("concurrency");
            long concurrency = cli.integer("concurrency", 0, 1, 1_000_000);

            System.out.println("ILLUSTRATIVE: Little's Law upper bound from arithmetic, not a measurement");
            System.out.println("pool=" + pool);
            System.out.println("hold_ms=" + holdMs);
            System.out.printf(Locale.ROOT, "ideal_max_tps=%.2f%n", pool / (holdMs / 1000.0));
            if (withConcurrency) {
                long fullWaves = concurrency / pool;
                long remainder = concurrency % pool;
                long waves = fullWaves + (remainder > 0 ? 1 : 0);
                // Requests in wave k (k = 0, 1, ...) wait k * holdMs. Waves 0..fullWaves-1 hold `pool` requests each,
                // the partial wave (index fullWaves) holds `remainder` requests.
                long waveIndexSum = pool * (fullWaves * (fullWaves - 1) / 2) + remainder * fullWaves;
                double averageWaitMs = (double) holdMs * waveIndexSum / concurrency;
                System.out.println("concurrency=" + concurrency);
                System.out.printf(Locale.ROOT, "expected_wait_ms=%.1f%n", averageWaitMs);
                System.out.println("worst_wait_ms=" + (waves - 1) * holdMs);
                System.out.println("last_completion_ms=" + waves * holdMs);
            }
            System.out.println("note=This is an upper bound before overhead (network, parsing, scheduling, lock waits)"
                    + " and perfect packing; virtual threads do not change it, they only let more requests wait"
                    + " cheaply while the same pool of connections is the bottleneck.");
        } catch (IllegalArgumentException e) {
            System.err.println("error: " + e.getMessage());
            System.err.println("usage: LittleLaw --pool 1..10000 --hold-ms 1..3600000 [--concurrency 1..1000000]");
            System.exit(2);
        }
    }
}
`````

## `src/main/java/com/senior/phonerush/lab/LoadGenerator.java`

`````java
package com.senior.phonerush.lab;

import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.LockSupport;
import java.util.regex.Pattern;

/**
 * Small, bounded HTTP load generator that only targets loopback addresses (Week 02 scenarios S02-05 .. S02-10).
 *
 * <p>Command line (all options take a value except where noted):
 * <pre>
 *   --base URL            required, origin only, e.g. http://127.0.0.1:20201 (127.0.0.1, localhost or [::1]; http only)
 *   --path /products/PHONE-001   required, must start with '/'; {n} is replaced by the request sequence number
 *   --method GET|POST|PUT        default GET
 *   --header Name=Value          repeatable; {n} allowed in the value (e.g. Idempotency-Key=load-{n})
 *   --body TEXT                  optional (POST/PUT only); {n} allowed
 *   --content-type TYPE          only with --body; default application/json (a --header Content-Type=... also works)
 *   --token-env NAME             name of an environment variable holding the admin token; sent as X-Admin-Token.
 *                                The token itself is NEVER accepted as an argument and is never printed.
 *   --users N (1..200)           closed model          --rate R (1..2000) open model; give at most one of the two
 *   --max-inflight N (1..1024)   open model only, default 256
 *   --duration SECONDS (1..120)  default 10            --warmup SECONDS (0..60) default 2 (0 when --requests is given)
 *   --requests N (1..1000000)    optional: stop after N requests
 *   --timeout-ms N (100..60000)  default 5000          --label TEXT      printed as label=
 *   --expect-statuses 200,503    optional list of acceptable HTTP statuses
 * </pre>
 * With neither {@code --users} nor {@code --rate} the closed model with 4 users runs.
 *
 * <p>Two arrival models, because they answer different questions:
 * <ul>
 *   <li><b>closed</b> ({@code --users N}): N virtual users each send the next request as soon as the previous one
 *       finishes. Offered load falls when the server slows down, so this model can hide overload
 *       ("coordinated omission" by construction).</li>
 *   <li><b>open</b> ({@code --rate R}): requests are scheduled at R per second whatever the server does. Each latency
 *       is measured from the INTENDED send time, so queueing delay inside the generator is counted, not hidden. When
 *       more than {@code --max-inflight} requests are still outstanding, further arrivals are DROPPED and counted
 *       in {@code dropped} (the generator refuses to build an unbounded backlog).</li>
 * </ul>
 *
 * <p>{@code --requests N}: closed model stops after N requests have been SENT; open model stops after N ARRIVALS
 * (dropped arrivals count). Warm-up requests count towards N, which is why the warm-up defaults to 0 then.
 * {@code --duration} remains a safety cap in both cases.
 *
 * <p>Output is one {@code key=value} line per key (numbers formatted with {@code Locale.ROOT}). What each key counts:
 * <ul>
 *   <li>{@code label}, {@code model} (closed|open), {@code users} (closed) or {@code rate} and {@code max_inflight}
 *       (open), {@code duration_s}, {@code warmup_s}: the configuration echoed back.</li>
 *   <li>{@code sent}: every request actually issued, INCLUDING warm-up (the only key that includes warm-up).
 *       Dropped arrivals are not sent.</li>
 *   <li>{@code measured_completed}: requests issued inside the measured window (intended send time at or after the
 *       end of warm-up) that received ANY HTTP response, whatever the status. Timeouts and connection errors are
 *       not included.</li>
 *   <li>{@code measured_seconds}: wall time from the end of warm-up to the end of the run (includes the tail while
 *       in-flight requests finish). {@code throughput_rps} = {@code measured_completed / measured_seconds}; any HTTP
 *       status counts, so a fast stream of 503 responses is high "throughput".</li>
 *   <li>{@code status_<code>}: responses per HTTP status in the measured window only, sorted by code, printed only
 *       for statuses that occurred.</li>
 *   <li>{@code timeouts}: measured-window requests that hit {@code --timeout-ms} (connect or response timeout).</li>
 *   <li>{@code connection_errors}: measured-window requests that failed with any other I/O error (refused, reset,
 *       ...) or an unexpected runtime exception.</li>
 *   <li>{@code dropped}: open-model arrivals refused because {@code --max-inflight} was reached (whole run, all
 *       windows; they have no latency sample).</li>
 *   <li>{@code unexpected}: measured-window RESPONSES whose status is not in {@code --expect-statuses}. Always 0
 *       when the option is absent (then {@code expect_statuses=none}). Timeouts, connection errors and drops are not
 *       responses and are reported by their own keys.</li>
 *   <li>{@code p50_ms}, {@code p95_ms}, {@code p99_ms}, {@code max_ms}: nearest-rank percentiles over measured
 *       completed responses (any status), from intended send time to full response headers and body discard.</li>
 *   <li>{@code generator_max_lag_ms}: worst delay between a request's intended time and its dispatch (open model); a
 *       large value means the generator, not the server, was the bottleneck.</li>
 *   <li>{@code percentiles_optimistic=true}: printed ONLY when {@code dropped > 0}, or {@code timeouts +
 *       connection_errors > 0}, or latency samples had to be discarded ({@code latency_samples_discarded}), because
 *       those requests have no latency sample and the percentiles therefore look better than reality.</li>
 * </ul>
 *
 * <p>Security: only loopback targets (the host is resolved and every address must be a loopback address), no
 * redirects, no proxy, admin token only from the environment, at most 200 closed-model workers, at most 1024
 * in-flight open-model requests, at most 120 s of load, at most 5,000,000 latency samples.
 */
public final class LoadGenerator {

    private static final Set<String> LOOPBACK_HOSTS = Set.of("127.0.0.1", "localhost", "[::1]");
    private static final Set<String> RESTRICTED_HEADERS =
            Set.of("host", "content-length", "connection", "expect", "upgrade", "transfer-encoding");
    private static final Pattern HEADER_NAME = Pattern.compile("[A-Za-z0-9-]{1,64}");
    private static final Pattern ENV_NAME = Pattern.compile("[A-Za-z_][A-Za-z0-9_]{0,63}");
    private static final Pattern LABEL = Pattern.compile("[A-Za-z0-9 _.:/=+@-]{1,80}");
    private static final int MAX_SAMPLES = 5_000_000;

    /** Everything that identifies one request. The token must never be printed, so toString hides it. */
    private record Target(String origin, String pathTemplate, String method, List<String[]> headers,
                          String bodyTemplate, String token) {
        @Override
        public String toString() {
            return "Target[" + origin + pathTemplate + "]";
        }
    }

    private record Config(Target target, boolean open, int users, int rate, int maxInflight, int duration,
                          int warmup, int requestLimit, long timeoutMs, String label, Set<Integer> expected) {
    }

    private final HttpClient client;
    private final Config config;
    private final LatencyRecorder recorder = new LatencyRecorder();
    private final AtomicLong sent = new AtomicLong();
    private final AtomicLong measuredCompleted = new AtomicLong();
    private final AtomicLong timeouts = new AtomicLong();
    private final AtomicLong connectionErrors = new AtomicLong();
    private final AtomicLong dropped = new AtomicLong();
    private final AtomicLong unexpected = new AtomicLong();
    private final Map<Integer, AtomicLong> statuses = new ConcurrentHashMap<>();

    private LoadGenerator(Config config) {
        this.config = config;
        this.client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .proxy(HttpClient.Builder.NO_PROXY)
                .followRedirects(HttpClient.Redirect.NEVER)
                .connectTimeout(Duration.ofMillis(Math.min(config.timeoutMs(), 5_000L)))
                .build();
    }

    public static void main(String[] args) throws InterruptedException {
        Config config;
        try {
            config = parseConfig(args);
        } catch (IllegalArgumentException e) {
            usage(e.getMessage());
            return;
        }
        LoadGenerator generator = new LoadGenerator(config);
        long t0 = System.nanoTime();
        long measureStart = t0 + config.warmup() * 1_000_000_000L;
        long deadline = t0 + (config.warmup() + config.duration()) * 1_000_000_000L;
        double maxLagMs = 0;
        if (config.open()) {
            maxLagMs = generator.runOpen(t0, measureStart, deadline);
        } else {
            generator.runClosed(measureStart, deadline);
        }
        long end = System.nanoTime();
        generator.report(Math.max(1L, end - measureStart), maxLagMs);
    }

    private static void usage(String message) {
        System.err.println("error: " + message);
        System.err.println("usage: LoadGenerator --base URL --path /p [--method GET|POST|PUT] [--header Name=Value]...");
        System.err.println("       [--body TEXT] [--content-type TYPE] [--token-env ENV_NAME]");
        System.err.println("       [--users 1..200 | --rate 1..2000 [--max-inflight 1..1024]]");
        System.err.println("       [--duration 1..120] [--warmup 0..60] [--requests 1..1000000] [--timeout-ms 100..60000]");
        System.err.println("       [--label TEXT] [--expect-statuses 200,503]");
        System.err.println("       {n} in --path, --body and header values is the request sequence number.");
        System.err.println("       --base must be http://127.0.0.1:PORT, http://localhost:PORT or http://[::1]:PORT");
        System.exit(2);
    }

    // ------------------------------------------------------------------------------------------ configuration

    private static Config parseConfig(String[] args) {
        Cli cli = Cli.parse(args,
                Set.of("base", "path", "method", "body", "content-type", "token-env", "users", "rate",
                        "max-inflight", "duration", "warmup", "requests", "timeout-ms", "label", "expect-statuses"),
                Set.of(),
                Set.of("header"));
        String origin = requireLoopback(cli.required("base"));
        String path = cli.required("path");
        if (!path.startsWith("/")) {
            throw new IllegalArgumentException("--path must start with /");
        }
        String method = cli.string("method", "GET");
        switch (method) {
            case "GET", "POST", "PUT" -> {
            }
            default -> throw new IllegalArgumentException("--method must be GET, POST or PUT");
        }

        if (cli.has("users") && cli.has("rate")) {
            throw new IllegalArgumentException("give --users (closed model) or --rate (open model), not both");
        }
        boolean open = cli.has("rate");
        if (cli.has("max-inflight") && !open) {
            throw new IllegalArgumentException("--max-inflight applies to --rate (open model) only");
        }
        int users = cli.integer("users", 4, 1, 200);
        int rate = cli.integer("rate", 50, 1, 2_000);
        int maxInflight = cli.integer("max-inflight", 256, 1, 1_024);
        int duration = cli.integer("duration", 10, 1, 120);
        int requestLimit = cli.has("requests") ? cli.integer("requests", 0, 1, 1_000_000) : -1;
        int warmup = cli.integer("warmup", requestLimit >= 0 ? 0 : 2, 0, 60);
        long timeoutMs = cli.integer("timeout-ms", 5_000, 100, 60_000);

        String label = cli.string("label", "unlabelled");
        if (!LABEL.matcher(label).matches()) {
            throw new IllegalArgumentException("--label must be 1..80 characters of letters, digits and _ . : / = + @ - or space");
        }
        Set<Integer> expected = cli.has("expect-statuses")
                ? parseStatuses(cli.required("expect-statuses")) : Set.of();

        List<String[]> headers = new ArrayList<>();
        boolean hasContentType = false;
        for (String header : cli.all("header")) {
            int eq = header.indexOf('=');
            if (eq <= 0) {
                throw new IllegalArgumentException("--header must look like Name=Value");
            }
            String name = header.substring(0, eq).trim();
            String value = header.substring(eq + 1).trim();
            String lower = name.toLowerCase(Locale.ROOT);
            if (!HEADER_NAME.matcher(name).matches()) {
                throw new IllegalArgumentException("--header name must be 1..64 characters of letters, digits and -");
            }
            if (lower.equals("x-admin-token")) {
                throw new IllegalArgumentException("the admin token is never passed as an argument; use --token-env NAME");
            }
            if (RESTRICTED_HEADERS.contains(lower)) {
                throw new IllegalArgumentException("--header " + name + " is restricted by java.net.http and cannot be set");
            }
            if (lower.equals("content-type")) {
                hasContentType = true;
            }
            headers.add(new String[] {name, value});
        }

        String body = cli.string("body", null);
        String contentType = cli.string("content-type", null);
        if (body != null && method.equals("GET")) {
            throw new IllegalArgumentException("--body needs --method POST or PUT");
        }
        if (contentType != null && body == null) {
            throw new IllegalArgumentException("--content-type needs --body");
        }
        if (contentType != null && hasContentType) {
            throw new IllegalArgumentException("Content-Type given twice (--content-type and --header)");
        }
        if (body != null && !hasContentType) {
            headers.add(new String[] {"Content-Type", contentType != null ? contentType : "application/json"});
        }

        String token = null;
        String tokenEnv = cli.string("token-env", null);
        if (tokenEnv != null) {
            if (!ENV_NAME.matcher(tokenEnv).matches()) {
                throw new IllegalArgumentException("--token-env must be the NAME of an environment variable, never the token");
            }
            String fromEnv = System.getenv(tokenEnv);
            if (fromEnv == null || fromEnv.isBlank()) {
                // The name is deliberately not echoed: if someone pasted a token here by mistake it must not be logged.
                throw new IllegalArgumentException("the environment variable named by --token-env is not set or is empty");
            }
            token = fromEnv.strip();
        }

        Target target = new Target(origin, path, method, List.copyOf(headers), body, token);
        validateRequest(target, timeoutMs, origin);
        return new Config(target, open, users, rate, maxInflight, duration, warmup, requestLimit, timeoutMs, label,
                Set.copyOf(expected));
    }

    private static Set<Integer> parseStatuses(String text) {
        String[] parts = text.split(",", -1);
        if (parts.length > 50) {
            throw new IllegalArgumentException("--expect-statuses lists too many codes");
        }
        Set<Integer> codes = new HashSet<>();
        for (String part : parts) {
            int code;
            try {
                code = Integer.parseInt(part.trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("--expect-statuses must be a comma-separated list of HTTP status codes");
            }
            if (code < 100 || code > 599) {
                throw new IllegalArgumentException("--expect-statuses codes must be 100..599");
            }
            codes.add(code);
        }
        return codes;
    }

    /** Builds request 0 once at start-up so bad paths, headers or tokens fail as usage errors, never mid-run. */
    private static void validateRequest(Target target, long timeoutMs, String origin) {
        HttpRequest request;
        try {
            request = buildRequest(target, timeoutMs, 0);
        } catch (IllegalArgumentException e) {
            // java.net.http messages may quote header values; the token must not leak, so say nothing specific.
            throw new IllegalArgumentException("request rejected by java.net.http: illegal character in --path, --header,"
                    + " --body or the token (values not shown)");
        }
        String expectedHost = URI.create(origin).getHost();
        if (request.uri().getHost() == null || !request.uri().getHost().equalsIgnoreCase(expectedHost)) {
            throw new IllegalArgumentException("--path changed the target host; refused");
        }
    }

    /**
     * Refuses any target that is not loopback. The host must be 127.0.0.1, localhost or [::1] AND must resolve only to
     * loopback addresses. Returns the normalised origin {@code http://host[:port]} (no path, query or credentials).
     */
    static String requireLoopback(String base) {
        URI uri;
        try {
            uri = URI.create(base.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("--base is not a valid URL");
        }
        if (!"http".equals(uri.getScheme())) {
            throw new IllegalArgumentException("--base must use http (loopback targets only)");
        }
        if (uri.getUserInfo() != null) {
            throw new IllegalArgumentException("--base must not contain credentials");
        }
        String rawPath = uri.getRawPath();
        if ((rawPath != null && !rawPath.isEmpty() && !rawPath.equals("/"))
                || uri.getRawQuery() != null || uri.getRawFragment() != null) {
            throw new IllegalArgumentException("--base must be an origin only (http://host:port); use --path for the path");
        }
        String host = uri.getHost();
        if (host == null) {
            throw new IllegalArgumentException("--base has no host");
        }
        host = host.toLowerCase(Locale.ROOT);
        if (!LOOPBACK_HOSTS.contains(host)) {
            throw new IllegalArgumentException("refusing non-loopback target: " + host);
        }
        String bare = host.startsWith("[") ? host.substring(1, host.length() - 1) : host;
        try {
            for (InetAddress address : InetAddress.getAllByName(bare)) {
                if (!address.isLoopbackAddress()) {
                    throw new IllegalArgumentException("refusing target: " + host + " does not resolve to a loopback address");
                }
            }
        } catch (UnknownHostException e) {
            throw new IllegalArgumentException("cannot resolve " + host);
        }
        return "http://" + host + (uri.getPort() < 0 ? "" : ":" + uri.getPort());
    }

    static String expand(String template, long n) {
        return template.replace("{n}", Long.toString(n));
    }

    private static HttpRequest buildRequest(Target target, long timeoutMs, long n) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(target.origin() + expand(target.pathTemplate(), n)))
                .timeout(Duration.ofMillis(timeoutMs));
        for (String[] header : target.headers()) {
            builder.header(header[0], expand(header[1], n));
        }
        if (target.token() != null) {
            builder.header("X-Admin-Token", target.token());
        }
        HttpRequest.BodyPublisher publisher = target.bodyTemplate() == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(expand(target.bodyTemplate(), n));
        return builder.method(target.method(), publisher).build();
    }

    // -------------------------------------------------------------------------------------------- closed model

    private void runClosed(long measureStart, long deadline) throws InterruptedException {
        int users = config.users();
        int requestLimit = config.requestLimit();
        AtomicLong sequence = new AtomicLong();
        Thread[] threads = new Thread[users];
        for (int i = 0; i < users; i++) {
            threads[i] = new Thread(() -> {
                while (deadline - System.nanoTime() > 0) {
                    long n = sequence.getAndIncrement();
                    if (requestLimit >= 0 && n >= requestLimit) {
                        return;
                    }
                    long begin = System.nanoTime();
                    if (!execute(n, begin, begin - measureStart >= 0)) {
                        return;
                    }
                }
            }, "load-user-" + i);
            threads[i].start();
        }
        for (Thread thread : threads) {
            thread.join();
        }
    }

    // ---------------------------------------------------------------------------------------------- open model

    private double runOpen(long t0, long measureStart, long deadline) throws InterruptedException {
        int requestLimit = config.requestLimit();
        Semaphore inflight = new Semaphore(config.maxInflight());
        long intervalNanos = 1_000_000_000L / config.rate();
        long maxLagNanos = 0;
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            long n = 0;
            while (true) {
                if (requestLimit >= 0 && n >= requestLimit) {
                    break;
                }
                long intended = t0 + n * intervalNanos;
                if (intended - deadline >= 0) {
                    break;
                }
                long wait = intended - System.nanoTime();
                if (wait > 0) {
                    LockSupport.parkNanos(wait);
                    continue;
                }
                maxLagNanos = Math.max(maxLagNanos, -wait);
                final long sequence = n++;
                if (!inflight.tryAcquire()) {
                    dropped.incrementAndGet();
                    continue;
                }
                final boolean measured = intended - measureStart >= 0;
                executor.execute(() -> {
                    try {
                        execute(sequence, intended, measured);
                    } finally {
                        inflight.release();
                    }
                });
            }
            executor.shutdown();
            executor.awaitTermination(config.timeoutMs() + 5_000L, TimeUnit.MILLISECONDS);
        }
        return maxLagNanos / 1e6;
    }

    // ------------------------------------------------------------------------------------------ one request

    /**
     * Sends one request and records the outcome. Latency runs from {@code startNanos} to completion (in the open
     * model startNanos is the intended send time). Returns false when the thread was interrupted.
     */
    private boolean execute(long n, long startNanos, boolean measured) {
        sent.incrementAndGet();
        int status;
        try {
            HttpRequest request = buildRequest(config.target(), config.timeoutMs(), n);
            status = client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
        } catch (HttpTimeoutException e) {
            if (measured) {
                timeouts.incrementAndGet();
            }
            return true;
        } catch (IOException | RuntimeException e) {
            if (measured) {
                connectionErrors.incrementAndGet();
            }
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
        long latency = System.nanoTime() - startNanos;
        if (measured) {
            measuredCompleted.incrementAndGet();
            statuses.computeIfAbsent(status, key -> new AtomicLong()).incrementAndGet();
            if (!config.expected().isEmpty() && !config.expected().contains(status)) {
                unexpected.incrementAndGet();
            }
            recorder.add(latency);
        }
        return true;
    }

    // -------------------------------------------------------------------------------------------------- report

    private void report(long measuredNanos, double maxLagMs) {
        long[] latencies = recorder.sortedCopy();
        long discarded = recorder.discarded();
        double seconds = measuredNanos / 1e9;
        long completed = measuredCompleted.get();
        System.out.println("label=" + config.label());
        System.out.println("model=" + (config.open() ? "open" : "closed"));
        if (config.open()) {
            System.out.println("rate=" + config.rate());
            System.out.println("max_inflight=" + config.maxInflight());
        } else {
            System.out.println("users=" + config.users());
        }
        System.out.println("duration_s=" + config.duration());
        System.out.println("warmup_s=" + config.warmup());
        System.out.println("sent=" + sent.get());
        System.out.println("measured_completed=" + completed);
        System.out.printf(Locale.ROOT, "measured_seconds=%.2f%n", seconds);
        System.out.printf(Locale.ROOT, "throughput_rps=%.1f%n", completed / seconds);
        for (Map.Entry<Integer, AtomicLong> entry : new TreeMap<>(statuses).entrySet()) {
            System.out.println("status_" + entry.getKey() + "=" + entry.getValue().get());
        }
        System.out.println("timeouts=" + timeouts.get());
        System.out.println("connection_errors=" + connectionErrors.get());
        System.out.println("dropped=" + dropped.get());
        System.out.println("unexpected=" + unexpected.get());
        if (config.expected().isEmpty()) {
            System.out.println("expect_statuses=none");
        } else {
            StringBuilder list = new StringBuilder();
            for (int code : new TreeSet<>(config.expected())) {
                if (list.length() > 0) {
                    list.append(',');
                }
                list.append(code);
            }
            System.out.println("expect_statuses=" + list);
        }
        System.out.printf(Locale.ROOT, "p50_ms=%.3f%n", percentile(latencies, 50));
        System.out.printf(Locale.ROOT, "p95_ms=%.3f%n", percentile(latencies, 95));
        System.out.printf(Locale.ROOT, "p99_ms=%.3f%n", percentile(latencies, 99));
        System.out.printf(Locale.ROOT, "max_ms=%.3f%n", latencies.length == 0 ? 0.0 : latencies[latencies.length - 1] / 1e6);
        System.out.printf(Locale.ROOT, "generator_max_lag_ms=%.3f%n", maxLagMs);
        if (discarded > 0) {
            System.out.println("latency_samples_discarded=" + discarded);
        }
        if (dropped.get() > 0 || timeouts.get() + connectionErrors.get() > 0 || discarded > 0) {
            System.out.println("percentiles_optimistic=true");
        }
    }

    private static double percentile(long[] sortedNanos, double p) {
        if (sortedNanos.length == 0) {
            return 0.0;
        }
        int index = (int) Math.ceil(p / 100.0 * sortedNanos.length) - 1;
        return sortedNanos[Math.max(0, Math.min(sortedNanos.length - 1, index))] / 1e6;
    }

    /** Append-only, thread-safe growable array of latency samples, hard-capped at {@link #MAX_SAMPLES}. */
    private static final class LatencyRecorder {
        private long[] data = new long[1 << 12];
        private int size;
        private long discarded;

        synchronized void add(long nanos) {
            if (size >= MAX_SAMPLES) {
                discarded++;
                return;
            }
            if (size == data.length) {
                data = Arrays.copyOf(data, Math.min(MAX_SAMPLES, data.length * 2));
            }
            data[size++] = nanos;
        }

        synchronized long discarded() {
            return discarded;
        }

        synchronized long[] sortedCopy() {
            long[] copy = Arrays.copyOf(data, size);
            Arrays.sort(copy);
            return copy;
        }
    }
}
`````

## `src/main/java/com/senior/phonerush/repo/CartRepository.java`

`````java
package com.senior.phonerush.repo;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.senior.phonerush.domain.CartLine;

/** Cart SQL. A cart line is only a statement of intent: it never changes inventory. */
@Repository
public class CartRepository {

    private final JdbcClient jdbc;

    public CartRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Insert or replace the line for (shopper, sku). Idempotent by construction. */
    public void upsert(String shopperId, String sku, int qty, Instant now) {
        jdbc.sql("""
                        INSERT INTO carts (shopper_id, sku, qty, updated_at)
                        VALUES (:shopper, :sku, :qty, :now)
                        ON CONFLICT (shopper_id, sku) DO UPDATE SET qty = EXCLUDED.qty, updated_at = EXCLUDED.updated_at
                        """)
                .param("shopper", shopperId)
                .param("sku", sku)
                .param("qty", Integer.valueOf(qty))
                .param("now", Sql.ts(now))
                .update();
    }

    public Optional<CartLine> find(String shopperId, String sku) {
        return jdbc.sql("SELECT sku, qty FROM carts WHERE shopper_id = :shopper AND sku = :sku")
                .param("shopper", shopperId)
                .param("sku", sku)
                .query((rs, n) -> new CartLine(rs.getString("sku"), rs.getInt("qty")))
                .optional();
    }

    public List<CartLine> lines(String shopperId) {
        return jdbc.sql("SELECT sku, qty FROM carts WHERE shopper_id = :shopper ORDER BY sku")
                .param("shopper", shopperId)
                .query((rs, n) -> new CartLine(rs.getString("sku"), rs.getInt("qty")))
                .list();
    }
}
`````

## `src/main/java/com/senior/phonerush/repo/FixtureRepository.java`

`````java
package com.senior.phonerush.repo;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Seeding SQL: the startup fixture (insert if missing) and the explicit, destructive reset of THIS schema. */
@Repository
public class FixtureRepository {

    private final JdbcClient jdbc;

    public FixtureRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void ensureProduct(String sku, String name, long priceMinor, String currency) {
        jdbc.sql("""
                        INSERT INTO products (sku, name, price_minor, currency)
                        VALUES (:sku, :name, :price, :currency)
                        ON CONFLICT (sku) DO NOTHING
                        """)
                .param("sku", sku)
                .param("name", name)
                .param("price", priceMinor)
                .param("currency", currency)
                .update();
    }

    public void ensureInventory(String sku, int stock) {
        jdbc.sql("""
                        INSERT INTO inventory (sku, total, available)
                        VALUES (:sku, :stock, :stock)
                        ON CONFLICT (sku) DO NOTHING
                        """)
                .param("sku", sku)
                .param("stock", Integer.valueOf(stock))
                .update();
    }

    /** Sets total and available to {@code stock}; the caller has already emptied carts, reservations and events. */
    public void setStock(String sku, int stock) {
        jdbc.sql("UPDATE inventory SET total = :stock, available = :stock WHERE sku = :sku")
                .param("stock", Integer.valueOf(stock))
                .param("sku", sku)
                .update();
    }

    public int deleteCarts() {
        return jdbc.sql("DELETE FROM carts").update();
    }
}
`````

## `src/main/java/com/senior/phonerush/repo/InventoryRepository.java`

`````java
package com.senior.phonerush.repo;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.senior.phonerush.domain.Product;
import com.senior.phonerush.domain.StockView;

/**
 * Product and stock SQL. {@link #tryDecrement} is the heart of the correct design: one conditional UPDATE that both
 * checks and changes the stock under the row lock, so two concurrent buyers can never both take the last unit.
 * {@link #readAvailable} and {@link #writeAvailable} exist only for the flawed baseline.
 */
@Repository
public class InventoryRepository {

    private final JdbcClient jdbc;

    public InventoryRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Product> findProduct(String sku) {
        return jdbc.sql("""
                        SELECT p.sku, p.name, p.price_minor, p.currency, i.available
                          FROM products p JOIN inventory i ON i.sku = p.sku
                         WHERE p.sku = :sku
                        """)
                .param("sku", sku)
                .query((rs, n) -> new Product(
                        rs.getString("sku"), rs.getString("name"), rs.getLong("price_minor"),
                        rs.getString("currency"), rs.getInt("available")))
                .optional();
    }

    /** Lab only: occupies the current connection for {@code seconds} inside PostgreSQL ({@code pg_sleep}). */
    public void sleep(double seconds) {
        jdbc.sql("SELECT pg_sleep(:s)").param("s", seconds).query().listOfRows();
    }

    /** Atomic conditional decrement. Returns true when exactly one row changed, false when stock was insufficient. */
    public boolean tryDecrement(String sku, int qty) {
        int rows = jdbc.sql("UPDATE inventory SET available = available - :qty WHERE sku = :sku AND available >= :qty")
                .param("qty", Integer.valueOf(qty))
                .param("sku", sku)
                .update();
        return rows == 1;
    }

    public void increment(String sku, int qty) {
        jdbc.sql("UPDATE inventory SET available = available + :qty WHERE sku = :sku")
                .param("qty", Integer.valueOf(qty))
                .param("sku", sku)
                .update();
    }

    /** Flawed baseline, step 1: a plain read with no lock. */
    public Optional<Integer> readAvailable(String sku) {
        return jdbc.sql("SELECT available FROM inventory WHERE sku = :sku")
                .param("sku", sku)
                .query(Integer.class)
                .optional();
    }

    /** Flawed baseline, step 2: writes an ABSOLUTE value computed from the earlier read (lost update). */
    public void writeAvailable(String sku, int value) {
        jdbc.sql("UPDATE inventory SET available = :value WHERE sku = :sku")
                .param("value", Integer.valueOf(value))
                .param("sku", sku)
                .update();
    }

    /** One statement, therefore one snapshot: the numbers are consistent with each other. */
    public Optional<StockView> view(String sku) {
        List<StockView> rows = jdbc.sql("""
                        SELECT i.sku, i.total, i.available,
                               COALESCE((SELECT sum(r.qty) FROM reservations r
                                          WHERE r.sku = i.sku AND r.status = 'RESERVED'), 0) AS reserved,
                               COALESCE((SELECT sum(r.qty) FROM reservations r
                                          WHERE r.sku = i.sku AND r.status = 'CONFIRMED'), 0) AS confirmed
                          FROM inventory i
                         WHERE i.sku = :sku
                        """)
                .param("sku", sku)
                .query((rs, n) -> {
                    int total = rs.getInt("total");
                    int available = rs.getInt("available");
                    int reserved = rs.getInt("reserved");
                    int confirmed = rs.getInt("confirmed");
                    boolean reconciled = available >= 0 && available <= total
                            && available + reserved + confirmed == total;
                    return new StockView(rs.getString("sku"), total, available, reserved, confirmed, reconciled);
                })
                .list();
        return rows.stream().findFirst();
    }
}
`````

## `src/main/java/com/senior/phonerush/repo/ReservationRepository.java`

`````java
package com.senior.phonerush.repo;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.senior.phonerush.domain.Reservation;
import com.senior.phonerush.domain.ReservationStatus;

/**
 * Reservation SQL. Two guarded UPDATEs ({@link #confirm} and {@link #expireOne}) both require {@code status='RESERVED'},
 * so for any one reservation at most one of them can succeed: confirm and expiry are mutually exclusive without locks.
 */
@Repository
public class ReservationRepository {

    /** Units to return to stock after a successful expiry. */
    public record Released(String sku, int qty) {
    }

    private static final String COLUMNS =
            "id, idempotency_key, shopper_id, sku, qty, status, payment_ref, created_at, expires_at, updated_at";

    private static final RowMapper<Reservation> MAPPER = (rs, n) -> new Reservation(
            rs.getObject("id", UUID.class),
            rs.getString("idempotency_key"),
            rs.getString("shopper_id"),
            rs.getString("sku"),
            rs.getInt("qty"),
            ReservationStatus.valueOf(rs.getString("status")),
            rs.getString("payment_ref"),
            Sql.instant(rs, "created_at"),
            Sql.instant(rs, "expires_at"),
            Sql.instant(rs, "updated_at"));

    private final JdbcClient jdbc;

    public ReservationRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Reservation> findByKey(String idempotencyKey) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM reservations WHERE idempotency_key = :key")
                .param("key", idempotencyKey)
                .query(MAPPER)
                .optional();
    }

    public Optional<Reservation> findById(UUID id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM reservations WHERE id = :id")
                .param("id", id)
                .query(MAPPER)
                .optional();
    }

    /**
     * Inserts a reservation. A {@link org.springframework.dao.DuplicateKeyException} means either the idempotency key or
     * the one-active-reservation-per-shopper index was violated; the caller tells them apart by re-reading the key.
     */
    public void insert(Reservation r) {
        jdbc.sql("""
                        INSERT INTO reservations
                            (id, idempotency_key, shopper_id, sku, qty, status, payment_ref, created_at, expires_at, updated_at)
                        VALUES (:id, :key, :shopper, :sku, :qty, :status, :ref, :created, :expires, :updated)
                        """)
                .param("id", r.id())
                .param("key", r.idempotencyKey())
                .param("shopper", r.shopperId())
                .param("sku", r.sku())
                .param("qty", Integer.valueOf(r.qty()))
                .param("status", r.status().name())
                .param("ref", r.paymentRef())
                .param("created", Sql.ts(r.createdAt()))
                .param("expires", Sql.ts(r.expiresAt()))
                .param("updated", Sql.ts(r.updatedAt()))
                .update();
    }

    /** RESERVED to CONFIRMED, only before the deadline. Returns the number of rows changed (0 or 1). */
    public int confirm(UUID id, String paymentRef, Instant now) {
        return jdbc.sql("""
                        UPDATE reservations
                           SET status = 'CONFIRMED', payment_ref = :ref, updated_at = :now
                         WHERE id = :id AND status = 'RESERVED' AND expires_at > :now
                        """)
                .param("ref", paymentRef)
                .param("now", Sql.ts(now))
                .param("id", id)
                .update();
    }

    /** Ids of reservations whose deadline has passed, oldest first (a hint; each is re-guarded by {@link #expireOne}). */
    public List<UUID> findDueIds(Instant now, int batch) {
        return jdbc.sql("""
                        SELECT id FROM reservations
                         WHERE status = 'RESERVED' AND expires_at <= :now
                         ORDER BY expires_at
                         LIMIT :batch
                        """)
                .param("now", Sql.ts(now))
                .param("batch", Integer.valueOf(batch))
                .query((rs, n) -> rs.getObject("id", UUID.class))
                .list();
    }

    /** RESERVED to EXPIRED if still due; returns what to give back, or empty when someone else won the race. */
    public Optional<Released> expireOne(UUID id, Instant now) {
        return jdbc.sql("""
                        UPDATE reservations
                           SET status = 'EXPIRED', updated_at = :now
                         WHERE id = :id AND status = 'RESERVED' AND expires_at <= :now
                        RETURNING sku, qty
                        """)
                .param("now", Sql.ts(now))
                .param("id", id)
                .query((rs, n) -> new Released(rs.getString("sku"), rs.getInt("qty")))
                .optional();
    }

    public int deleteAll() {
        return jdbc.sql("DELETE FROM reservations").update();
    }

    public long count() {
        return jdbc.sql("SELECT count(*) FROM reservations").query(Long.class).single();
    }
}
`````

## `src/main/java/com/senior/phonerush/repo/Sql.java`

`````java
package com.senior.phonerush.repo;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/** Small conversions shared by the repositories. PostgreSQL's driver binds {@code OffsetDateTime}, not {@code Instant}. */
final class Sql {

    private Sql() {
    }

    static OffsetDateTime ts(Instant instant) {
        return OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    static Instant instant(ResultSet rs, String column) throws SQLException {
        OffsetDateTime value = rs.getObject(column, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }
}
`````

## `src/main/java/com/senior/phonerush/repo/StockEventRepository.java`

`````java
package com.senior.phonerush.repo;

import java.time.Instant;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Append-only audit of every stock movement, written in the same transaction as the movement itself. */
@Repository
public class StockEventRepository {

    private final JdbcClient jdbc;

    public StockEventRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** {@code reason} must be one of RESERVE, EXPIRE, RESET, UNSAFE_RESERVE (enforced by a CHECK constraint). */
    public void append(String sku, int delta, String reason, UUID reservationId, Instant now) {
        jdbc.sql("""
                        INSERT INTO stock_events (sku, delta, reason, reservation_id, at)
                        VALUES (:sku, :delta, :reason, :rid, :at)
                        """)
                .param("sku", sku)
                .param("delta", Integer.valueOf(delta))
                .param("reason", reason)
                .param("rid", reservationId)
                .param("at", Sql.ts(now))
                .update();
    }

    /** Sum of all recorded deltas for the SKU (equals available - total-at-reset when the audit is complete). */
    public long netDelta(String sku) {
        return jdbc.sql("SELECT COALESCE(sum(delta), 0) FROM stock_events WHERE sku = :sku")
                .param("sku", sku)
                .query(Long.class)
                .single();
    }

    public long count() {
        return jdbc.sql("SELECT count(*) FROM stock_events").query(Long.class).single();
    }

    public int deleteAll() {
        return jdbc.sql("DELETE FROM stock_events").update();
    }
}
`````

## `src/main/java/com/senior/phonerush/service/AtomicCheckoutStrategy.java`

`````java
package com.senior.phonerush.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.phonerush.api.ApiException;
import com.senior.phonerush.domain.CartLine;
import com.senior.phonerush.domain.Reservation;
import com.senior.phonerush.domain.ReservationStatus;
import com.senior.phonerush.repo.CartRepository;
import com.senior.phonerush.repo.InventoryRepository;
import com.senior.phonerush.repo.ReservationRepository;
import com.senior.phonerush.repo.StockEventRepository;

/**
 * The correct reservation. One transaction does everything that must be all-or-nothing:
 * <ol>
 *   <li>look up the idempotency key (a known key replays the original reservation);</li>
 *   <li>read the cart line;</li>
 *   <li>{@code UPDATE inventory SET available = available - :qty WHERE sku = :sku AND available >= :qty}: the database checks
 *       and changes the stock under the row lock, so concurrent buyers serialise on that row; zero rows changed means
 *       409 {@code out_of_stock};</li>
 *   <li>insert the reservation; a duplicate key (a concurrent request with the same key) rolls the whole transaction back,
 *       which returns the unit, and the winner's row is then replayed;</li>
 *   <li>append a stock event.</li>
 * </ol>
 * No connection is held while anything slow happens: payment is simulated elsewhere, outside any transaction.
 */
public class AtomicCheckoutStrategy implements CheckoutStrategy {

    private final InventoryRepository inventory;
    private final CartRepository carts;
    private final ReservationRepository reservations;
    private final StockEventRepository events;
    private final TransactionTemplate tx;
    private final Clock clock;
    private final Duration ttl;

    public AtomicCheckoutStrategy(
            InventoryRepository inventory, CartRepository carts, ReservationRepository reservations,
            StockEventRepository events, PlatformTransactionManager txManager, Clock clock, Duration ttl) {
        this.inventory = inventory;
        this.carts = carts;
        this.reservations = reservations;
        this.events = events;
        this.tx = new TransactionTemplate(txManager);
        this.tx.setTimeout(5);
        this.clock = clock;
        this.ttl = ttl;
    }

    @Override
    public ReserveOutcome reserve(ReserveCommand command) {
        try {
            return tx.execute(status -> doReserve(command));
        } catch (DuplicateKeyException e) {
            // The failed statement aborted the transaction and the template rolled it back (the unit is returned).
            // Which unique constraint fired? If the key now exists, a concurrent request with this key won.
            Optional<Reservation> winner = reservations.findByKey(command.idempotencyKey());
            if (winner.isPresent()) {
                return replayOrConflict(winner.get(), command);
            }
            throw new ApiException(409, "already_reserved", "shopper already holds a reservation for this product");
        }
    }

    private ReserveOutcome doReserve(ReserveCommand command) {
        Optional<Reservation> known = reservations.findByKey(command.idempotencyKey());
        if (known.isPresent()) {
            return replayOrConflict(known.get(), command);
        }
        CartLine line = CartLines.single(carts.lines(command.shopperId()));
        if (!inventory.tryDecrement(line.sku(), line.qty())) {
            // The conditional UPDATE waited for the row lock, so a concurrent request with the same key may have just taken
            // the last unit and committed. Under READ COMMITTED this new statement sees that commit: replay, do not reject.
            Optional<Reservation> concurrentWinner = reservations.findByKey(command.idempotencyKey());
            if (concurrentWinner.isPresent()) {
                return replayOrConflict(concurrentWinner.get(), command);
            }
            throw new ApiException(409, "out_of_stock", "not enough stock for " + line.sku());
        }
        Instant now = clock.instant();
        Reservation reservation = new Reservation(
                UUID.randomUUID(), command.idempotencyKey(), command.shopperId(), line.sku(), line.qty(),
                ReservationStatus.RESERVED, null, now, now.plus(ttl), now);
        reservations.insert(reservation);
        events.append(line.sku(), -line.qty(), "RESERVE", reservation.id(), now);
        return new ReserveOutcome(reservation, false);
    }

    /** Same key and same shopper: replay. Same key but another shopper: the key was reused, which is a client error. */
    static ReserveOutcome replayOrConflict(Reservation existing, ReserveCommand command) {
        if (!existing.shopperId().equals(command.shopperId())) {
            throw new ApiException(422, "idempotency_key_reused", "the idempotency key belongs to a different shopper");
        }
        return new ReserveOutcome(existing, true);
    }

    /** Small helper shared with the unsafe strategy. */
    static final class CartLines {

        private CartLines() {
        }

        static CartLine single(List<CartLine> lines) {
            if (lines.isEmpty()) {
                throw new ApiException(404, "cart_empty", "the cart has no lines");
            }
            if (lines.size() > 1) {
                throw new ApiException(400, "invalid_request", "this lab reserves exactly one cart line per shopper");
            }
            return lines.get(0);
        }
    }
}
`````

## `src/main/java/com/senior/phonerush/service/CartService.java`

`````java
package com.senior.phonerush.service;

import java.time.Clock;
import java.util.List;

import org.springframework.stereotype.Service;

import com.senior.phonerush.admission.Admission;
import com.senior.phonerush.api.ApiException;
import com.senior.phonerush.api.RequestContext;
import com.senior.phonerush.domain.CartLine;
import com.senior.phonerush.repo.CartRepository;
import com.senior.phonerush.repo.InventoryRepository;

/**
 * Cart operations. Adding to a cart is only a statement of intent and never reserves stock, so all ten shoppers can fill
 * their carts even though only three phones exist (ADR-005). Cart work shares the {@code read} lane.
 */
@Service
public class CartService {

    private final Admission admission;
    private final CartRepository carts;
    private final InventoryRepository inventory;
    private final Clock clock;

    public CartService(Admission admission, CartRepository carts, InventoryRepository inventory, Clock clock) {
        this.admission = admission;
        this.carts = carts;
        this.inventory = inventory;
        this.clock = clock;
    }

    public CartLine put(String shopperId, String sku, int qty) {
        RequestContext.requireTime();
        return admission.read().execute(RequestContext.remainingMs(), () -> {
            if (inventory.findProduct(sku).isEmpty()) {
                throw new ApiException(404, "unknown_sku", "unknown product");
            }
            carts.upsert(shopperId, sku, qty, clock.instant());
            return new CartLine(sku, qty);
        });
    }

    public List<CartLine> lines(String shopperId) {
        RequestContext.requireTime();
        return admission.read().execute(RequestContext.remainingMs(), () -> carts.lines(shopperId));
    }
}
`````

## `src/main/java/com/senior/phonerush/service/CheckoutService.java`

`````java
package com.senior.phonerush.service;

import org.springframework.stereotype.Service;

import com.senior.phonerush.admission.Admission;
import com.senior.phonerush.api.RequestContext;

/**
 * Entry point for checkout: spend the request's remaining deadline on admission, then reserve through whichever strategy is
 * configured. Admission uses the protected {@code checkout} lane, so reads can never take its permits.
 */
@Service
public class CheckoutService {

    private final Admission admission;
    private final CheckoutStrategy strategy;

    public CheckoutService(Admission admission, CheckoutStrategy strategy) {
        this.admission = admission;
        this.strategy = strategy;
    }

    public ReserveOutcome reserve(ReserveCommand command) {
        RequestContext.requireTime();
        return admission.checkout().execute(RequestContext.remainingMs(), () -> strategy.reserve(command));
    }
}
`````

## `src/main/java/com/senior/phonerush/service/CheckoutStrategy.java`

`````java
package com.senior.phonerush.service;

/**
 * How stock is reserved. Two implementations share one contract and one database schema so they can be compared under the
 * same workload: {@link AtomicCheckoutStrategy} (correct) and {@link UnsafeCheckoutStrategy} (flawed baseline, lab only).
 */
public interface CheckoutStrategy {

    /**
     * @throws com.senior.phonerush.api.ApiException 404 cart_empty, 409 out_of_stock, 409 already_reserved,
     *                                               422 idempotency_key_reused
     */
    ReserveOutcome reserve(ReserveCommand command);
}
`````

## `src/main/java/com/senior/phonerush/service/ConfirmService.java`

`````java
package com.senior.phonerush.service;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.senior.phonerush.admission.Admission;
import com.senior.phonerush.api.ApiException;
import com.senior.phonerush.api.RequestContext;
import com.senior.phonerush.domain.Reservation;
import com.senior.phonerush.domain.ReservationStatus;
import com.senior.phonerush.repo.ReservationRepository;

/**
 * Confirms a reservation after a simulated payment. The payment runs between two short database calls, never inside one.
 * The confirming UPDATE requires {@code status = 'RESERVED' AND expires_at > now}; the expiry UPDATE requires
 * {@code status = 'RESERVED' AND expires_at <= now}. A reservation therefore ends up either CONFIRMED or EXPIRED, never both.
 */
@Service
public class ConfirmService {

    private final Admission admission;
    private final ReservationRepository reservations;
    private final Clock clock;

    public ConfirmService(Admission admission, ReservationRepository reservations, Clock clock) {
        this.admission = admission;
        this.reservations = reservations;
        this.clock = clock;
    }

    public ReserveOutcome confirm(UUID id, String paymentMethod) {
        RequestContext.requireTime();
        return admission.checkout().execute(RequestContext.remainingMs(), () -> doConfirm(id, paymentMethod));
    }

    private ReserveOutcome doConfirm(UUID id, String paymentMethod) {
        Reservation current = reservations.findById(id).orElseThrow(this::notFound);
        String ref = SimulatedPayment.authorise(paymentMethod, id);
        Instant now = clock.instant();
        if (reservations.confirm(id, ref, now) == 1) {
            return new ReserveOutcome(reservations.findById(id).orElseThrow(this::notFound), false);
        }
        Reservation latest = reservations.findById(id).orElseThrow(this::notFound);
        if (latest.status() == ReservationStatus.CONFIRMED) {
            return new ReserveOutcome(latest, true);
        }
        String why = latest.status() == ReservationStatus.EXPIRED ? "has expired" : "is past its deadline";
        throw new ApiException(409, "reservation_expired", "reservation " + current.id() + " " + why);
    }

    private ApiException notFound() {
        return new ApiException(404, "reservation_not_found", "no such reservation");
    }
}
`````

## `src/main/java/com/senior/phonerush/service/ExpiryService.java`

`````java
package com.senior.phonerush.service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.phonerush.repo.InventoryRepository;
import com.senior.phonerush.repo.ReservationRepository;
import com.senior.phonerush.repo.StockEventRepository;

/**
 * Releases unpaid reservations. Each candidate is handled in its own short transaction: the guarded
 * {@code UPDATE ... WHERE status='RESERVED' AND expires_at <= now RETURNING sku, qty} either wins (exactly one row) and the
 * same transaction gives exactly that quantity back, or returns nothing because a confirm or another sweeper got there first.
 * Running two sweepers at once is therefore safe: each reservation is released at most once.
 */
@Service
public class ExpiryService {

    private final ReservationRepository reservations;
    private final InventoryRepository inventory;
    private final StockEventRepository events;
    private final TransactionTemplate tx;
    private final AtomicLong expiredTotal = new AtomicLong();
    private volatile Instant lastRunAt;

    public ExpiryService(
            ReservationRepository reservations, InventoryRepository inventory, StockEventRepository events,
            PlatformTransactionManager txManager) {
        this.reservations = reservations;
        this.inventory = inventory;
        this.events = events;
        this.tx = new TransactionTemplate(txManager);
        this.tx.setTimeout(5);
    }

    /** Expires up to {@code batch} due reservations as of {@code now}; returns how many this call actually released. */
    public int expireDue(Instant now, int batch) {
        List<UUID> due = reservations.findDueIds(now, batch);
        int expired = 0;
        for (UUID id : due) {
            Boolean released = tx.execute(status -> {
                Optional<ReservationRepository.Released> won = reservations.expireOne(id, now);
                if (won.isEmpty()) {
                    return Boolean.FALSE;
                }
                ReservationRepository.Released r = won.get();
                inventory.increment(r.sku(), r.qty());
                events.append(r.sku(), r.qty(), "EXPIRE", id, now);
                return Boolean.TRUE;
            });
            if (Boolean.TRUE.equals(released)) {
                expired++;
            }
        }
        expiredTotal.addAndGet(expired);
        lastRunAt = now;
        return expired;
    }

    public long expiredTotal() {
        return expiredTotal.get();
    }

    public Instant lastRunAt() {
        return lastRunAt;
    }
}
`````

## `src/main/java/com/senior/phonerush/service/ExpiryWorker.java`

`````java
package com.senior.phonerush.service;

import java.time.Clock;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.senior.phonerush.config.PhoneRushProperties;

/**
 * Background sweep. It runs even when no request arrives, so unpaid stock returns on its own. Scenarios start the
 * application with the worker disabled and call {@code POST /admin/expire} instead, so timing never decides a result.
 * The worker takes database connections directly (it is not behind an admission lane); at a pool size of 1 or 2 that is
 * visible, which is why its batch is small.
 */
@Component
public class ExpiryWorker {

    private static final Logger LOG = Logger.getLogger(ExpiryWorker.class.getName());

    private final ExpiryService service;
    private final PhoneRushProperties props;
    private final Clock clock;

    public ExpiryWorker(ExpiryService service, PhoneRushProperties props, Clock clock) {
        this.service = service;
        this.props = props;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${phonerush.expiry.interval-ms:1000}", initialDelayString = "${phonerush.expiry.interval-ms:1000}")
    public void sweep() {
        if (!props.expiry().workerEnabled()) {
            return;
        }
        try {
            int released = service.expireDue(clock.instant(), props.expiry().batch());
            if (released > 0) {
                LOG.info("expiry sweep released " + released + " reservation(s)");
            }
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "expiry sweep failed, will retry: " + e.getClass().getSimpleName());
        }
    }
}
`````

## `src/main/java/com/senior/phonerush/service/FixtureService.java`

`````java
package com.senior.phonerush.service;

import java.time.Clock;
import java.util.logging.Logger;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.phonerush.api.ApiException;
import com.senior.phonerush.config.PhoneRushProperties;
import com.senior.phonerush.repo.FixtureRepository;
import com.senior.phonerush.repo.ReservationRepository;
import com.senior.phonerush.repo.StockEventRepository;

/**
 * The deterministic fixture: one product and its stock. Startup seeding only inserts what is missing, so a restart never
 * resets stock. {@link #reset} is the explicit, destructive reset of THIS schema (carts, reservations, stock events), used
 * by scenarios to start from a known state; it is reachable only through the token-protected admin endpoint.
 */
@Service
public class FixtureService {

    public static final String PRODUCT_NAME = "PhoneRush X1";
    public static final long PRICE_MINOR = 4_999_900L;
    public static final String CURRENCY = "INR";
    public static final int MAX_STOCK = 1000;
    public static final int SHOPPERS = 10;

    private static final Logger LOG = Logger.getLogger(FixtureService.class.getName());

    private final FixtureRepository fixture;
    private final ReservationRepository reservations;
    private final StockEventRepository events;
    private final PhoneRushProperties props;
    private final TransactionTemplate tx;
    private final Clock clock;

    public FixtureService(
            FixtureRepository fixture, ReservationRepository reservations, StockEventRepository events,
            PhoneRushProperties props, PlatformTransactionManager txManager, Clock clock) {
        this.fixture = fixture;
        this.reservations = reservations;
        this.events = events;
        this.props = props;
        this.tx = new TransactionTemplate(txManager);
        this.clock = clock;
    }

    /** Inserts the product and inventory rows when absent. Runs once the application is ready. */
    @EventListener(ApplicationReadyEvent.class)
    public void ensureFixture() {
        String sku = props.fixture().sku();
        tx.executeWithoutResult(status -> {
            fixture.ensureProduct(sku, PRODUCT_NAME, PRICE_MINOR, CURRENCY);
            fixture.ensureInventory(sku, props.fixture().stock());
        });
        LOG.info("fixture ensured for " + sku);
    }

    /** Empties this schema's carts, reservations and events and sets stock to {@code stock}. */
    public int reset(int stock) {
        if (stock < 0 || stock > MAX_STOCK) {
            throw new ApiException(400, "invalid_request", "stock must be 0.." + MAX_STOCK);
        }
        String sku = props.fixture().sku();
        tx.executeWithoutResult(status -> {
            fixture.ensureProduct(sku, PRODUCT_NAME, PRICE_MINOR, CURRENCY);
            fixture.ensureInventory(sku, stock);
            events.deleteAll();
            reservations.deleteAll();
            fixture.deleteCarts();
            fixture.setStock(sku, stock);
            events.append(sku, 0, "RESET", null, clock.instant());
        });
        LOG.info("fixture reset: sku=" + sku + " stock=" + stock);
        return stock;
    }

    public String sku() {
        return props.fixture().sku();
    }
}
`````

## `src/main/java/com/senior/phonerush/service/InventoryService.java`

`````java
package com.senior.phonerush.service;

import org.springframework.stereotype.Service;

import com.senior.phonerush.admission.Admission;
import com.senior.phonerush.api.ApiException;
import com.senior.phonerush.api.RequestContext;
import com.senior.phonerush.domain.StockView;
import com.senior.phonerush.repo.InventoryRepository;

/** Reconciliation read: checks invariant INV-STOCK with one consistent SQL statement. */
@Service
public class InventoryService {

    private final Admission admission;
    private final InventoryRepository inventory;

    public InventoryService(Admission admission, InventoryRepository inventory) {
        this.admission = admission;
        this.inventory = inventory;
    }

    public StockView view(String sku) {
        RequestContext.requireTime();
        return admission.read().execute(RequestContext.remainingMs(),
                () -> inventory.view(sku).orElseThrow(() -> new ApiException(404, "unknown_sku", "unknown product")));
    }
}
`````

## `src/main/java/com/senior/phonerush/service/ProductService.java`

`````java
package com.senior.phonerush.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.phonerush.admission.Admission;
import com.senior.phonerush.api.ApiException;
import com.senior.phonerush.api.RequestContext;
import com.senior.phonerush.config.PhoneRushProperties;
import com.senior.phonerush.domain.Product;
import com.senior.phonerush.repo.InventoryRepository;

/**
 * The product read path (uncached on purpose: every call reads the database, which is what exhausts a small pool in the
 * read-saturation scenarios). {@code holdMs} is a lab-only knob that keeps the connection busy inside PostgreSQL first,
 * emulating a slow query; outside lab mode it is rejected.
 */
@Service
public class ProductService {

    private static final int MAX_HOLD_MS = 5000;

    private final Admission admission;
    private final InventoryRepository inventory;
    private final TransactionTemplate readTx;
    private final boolean lab;

    public ProductService(
            Admission admission, InventoryRepository inventory, PlatformTransactionManager txManager,
            PhoneRushProperties props) {
        this.admission = admission;
        this.inventory = inventory;
        this.readTx = new TransactionTemplate(txManager);
        this.readTx.setReadOnly(true);
        // Inside a transaction Spring applies the REMAINING transaction time as the statement timeout, which overrides
        // spring.jdbc.template.query-timeout; 10 s leaves room for the largest lab hold (5000 ms) plus the follow-up query.
        this.readTx.setTimeout(10);
        this.lab = props.lab().enabled();
    }

    public Product get(String sku, int holdMs) {
        if (holdMs != 0 && !lab) {
            throw new ApiException(400, "lab_only", "holdMs is only available when lab mode is enabled");
        }
        if (holdMs < 0 || holdMs > MAX_HOLD_MS) {
            throw new ApiException(400, "invalid_request", "holdMs must be 0.." + MAX_HOLD_MS);
        }
        RequestContext.requireTime();
        return admission.read().execute(RequestContext.remainingMs(), () -> {
            if (holdMs == 0) {
                return inventory.findProduct(sku).orElseThrow(ProductService::unknown);
            }
            return readTx.execute(status -> {
                inventory.sleep(holdMs / 1000.0);
                return inventory.findProduct(sku).orElseThrow(ProductService::unknown);
            });
        });
    }

    private static ApiException unknown() {
        return new ApiException(404, "unknown_sku", "unknown product");
    }
}
`````

## `src/main/java/com/senior/phonerush/service/ReserveCommand.java`

`````java
package com.senior.phonerush.service;

/**
 * A checkout request: which shopper, under which idempotency key. The quantity and SKU come from the shopper's cart, read
 * inside the reserving transaction.
 */
public record ReserveCommand(String shopperId, String idempotencyKey) {
}
`````

## `src/main/java/com/senior/phonerush/service/ReserveOutcome.java`

`````java
package com.senior.phonerush.service;

import com.senior.phonerush.domain.Reservation;

/** Result of a checkout: the reservation and whether it is a replay of an earlier request with the same key. */
public record ReserveOutcome(Reservation reservation, boolean replayed) {
}
`````

## `src/main/java/com/senior/phonerush/service/SimulatedPayment.java`

`````java
package com.senior.phonerush.service;

import java.util.UUID;

import com.senior.phonerush.api.ApiException;

/**
 * A deterministic stand-in for a payment provider. It touches no network and no database, and it is called OUTSIDE any
 * transaction: holding a database connection while waiting for a payment provider is a classic way to exhaust a pool.
 * {@code SIMULATED_OK} authorises, {@code SIMULATED_DECLINE} declines; anything else is a client error.
 */
public final class SimulatedPayment {

    public static final String OK = "SIMULATED_OK";
    public static final String DECLINE = "SIMULATED_DECLINE";

    private SimulatedPayment() {
    }

    /** Returns the simulated payment reference, or throws 402 {@code payment_declined} / 400 for an unknown method. */
    public static String authorise(String method, UUID reservationId) {
        if (OK.equals(method)) {
            return "SIM-" + reservationId.toString().substring(0, 8);
        }
        if (DECLINE.equals(method)) {
            throw new ApiException(402, "payment_declined", "the simulated payment was declined");
        }
        throw new ApiException(400, "invalid_request", "paymentMethod must be SIMULATED_OK or SIMULATED_DECLINE");
    }
}
`````

## `src/main/java/com/senior/phonerush/service/UnsafeCheckoutStrategy.java`

`````java
package com.senior.phonerush.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.dao.DuplicateKeyException;

import com.senior.phonerush.api.ApiException;
import com.senior.phonerush.domain.CartLine;
import com.senior.phonerush.domain.Reservation;
import com.senior.phonerush.domain.ReservationStatus;
import com.senior.phonerush.repo.CartRepository;
import com.senior.phonerush.repo.InventoryRepository;
import com.senior.phonerush.repo.ReservationRepository;
import com.senior.phonerush.repo.StockEventRepository;

/**
 * INTENTIONALLY FLAWED BASELINE (lab only, never the default). It reads the stock, decides in Java, then writes an absolute
 * value, each statement in its own auto-commit transaction:
 * <pre>
 *   available = SELECT available ...        -- two buyers can both read 3
 *   (optional gap, amplifies the race)
 *   UPDATE inventory SET available = :available - :qty   -- lost update: both write 2
 *   INSERT reservation ...                  -- no constraint stops the sale of units that do not exist
 * </pre>
 * Consequences: more reservations than stock (oversell); {@code available} no longer matches the reservations (INV-STOCK
 * broken); and because nothing is transactional, a duplicate idempotency key fails at the INSERT AFTER the stock was already
 * written. Whether that shows up as a double decrement depends on the interleaving: two requests that both read 3 both write
 * the same absolute value 2, which hides the second decrement, whereas a request that reads after the first write but looked
 * up the key before the first insert writes 1 for a single reservation. The CHECK constraints on {@code inventory} cannot
 * detect any of this: that is the point of the demonstration. The race exists without the gap; the gap only makes it
 * reliable to observe.
 */
public class UnsafeCheckoutStrategy implements CheckoutStrategy {

    private final InventoryRepository inventory;
    private final CartRepository carts;
    private final ReservationRepository reservations;
    private final StockEventRepository events;
    private final Clock clock;
    private final Duration ttl;
    private final long gapMs;

    public UnsafeCheckoutStrategy(
            InventoryRepository inventory, CartRepository carts, ReservationRepository reservations,
            StockEventRepository events, Clock clock, Duration ttl, long gapMs) {
        this.inventory = inventory;
        this.carts = carts;
        this.reservations = reservations;
        this.events = events;
        this.clock = clock;
        this.ttl = ttl;
        this.gapMs = gapMs;
    }

    @Override
    public ReserveOutcome reserve(ReserveCommand command) {
        Optional<Reservation> known = reservations.findByKey(command.idempotencyKey());
        if (known.isPresent()) {
            return AtomicCheckoutStrategy.replayOrConflict(known.get(), command);
        }
        CartLine line = AtomicCheckoutStrategy.CartLines.single(carts.lines(command.shopperId()));
        int available = inventory.readAvailable(line.sku())
                .orElseThrow(() -> new ApiException(404, "unknown_sku", "unknown product"));
        if (available < line.qty()) {
            throw new ApiException(409, "out_of_stock", "not enough stock for " + line.sku());
        }
        pauseForGap();
        inventory.writeAvailable(line.sku(), available - line.qty());
        Instant now = clock.instant();
        Reservation reservation = new Reservation(
                UUID.randomUUID(), command.idempotencyKey(), command.shopperId(), line.sku(), line.qty(),
                ReservationStatus.RESERVED, null, now, now.plus(ttl), now);
        try {
            reservations.insert(reservation);
        } catch (DuplicateKeyException e) {
            // Flaw: the stock was already decremented above and nothing rolls it back.
            Optional<Reservation> winner = reservations.findByKey(command.idempotencyKey());
            if (winner.isPresent()) {
                return AtomicCheckoutStrategy.replayOrConflict(winner.get(), command);
            }
            throw new ApiException(409, "already_reserved", "shopper already holds a reservation for this product");
        }
        events.append(line.sku(), -line.qty(), "UNSAFE_RESERVE", reservation.id(), now);
        return new ReserveOutcome(reservation, false);
    }

    private void pauseForGap() {
        if (gapMs <= 0) {
            return;
        }
        try {
            Thread.sleep(gapMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(503, "interrupted", "interrupted during the unsafe gap");
        }
    }
}
`````

## `src/main/resources/application.properties`

`````properties
# PhoneRush (Week 02) defaults. Secure by default: loopback only, admin and lab endpoints off, tight actuator exposure.
# Every value can be overridden by an environment variable through Spring relaxed binding, for example
# PHONERUSH_LAB_ENABLED=true or SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE=2 (docs/07-CONFIGURATION.md).
spring.application.name=phonerush

# --- HTTP server: loopback only (never exposed beyond this machine) -------------------------------------------------
server.address=127.0.0.1
server.port=20201
server.tomcat.threads.max=200
server.tomcat.accept-count=100
server.tomcat.max-connections=2000
server.tomcat.connection-timeout=10s
server.tomcat.max-http-form-post-size=16KB
server.max-http-request-header-size=16KB
spring.threads.virtual.enabled=false

# --- Database: real PostgreSQL started by scripts/db-up.sh; the password only ever comes from the environment --------
spring.datasource.url=${PHONERUSH_DB_URL:jdbc:postgresql://127.0.0.1:20202/phonerush?currentSchema=phonerush}
spring.datasource.username=phonerush_app
spring.datasource.password=${PHONERUSH_DB_PASSWORD:}
spring.datasource.hikari.pool-name=phonerush
spring.datasource.hikari.maximum-pool-size=10
spring.datasource.hikari.minimum-idle=10
spring.datasource.hikari.connection-timeout=1000
spring.datasource.hikari.initialization-fail-timeout=10000
spring.jdbc.template.query-timeout=2s
spring.sql.init.mode=always
spring.sql.init.schema-locations=classpath:db/schema.sql

# --- Actuator: health and metrics only -------------------------------------------------------------------------------
management.endpoints.web.exposure.include=health,metrics
management.endpoint.health.show-details=never

# --- Application ------------------------------------------------------------------------------------------------------
phonerush.fixture.sku=PHONE-001
phonerush.fixture.stock=3
phonerush.reservation.ttl-seconds=120
phonerush.reservation.mode=atomic
phonerush.expiry.worker-enabled=true
phonerush.expiry.interval-ms=1000
phonerush.expiry.batch=50
phonerush.admission.mode=bounded
phonerush.admission.checkout.max-concurrent=4
phonerush.admission.checkout.max-queue=8
phonerush.admission.checkout.max-wait-ms=500
phonerush.admission.read.max-concurrent=4
phonerush.admission.read.max-queue=8
phonerush.admission.read.max-wait-ms=500
phonerush.admin.token=
phonerush.lab.enabled=false
phonerush.lab.unsafe-gap-ms=0
`````

## `src/main/resources/db/schema.sql`

`````sql
-- PhoneRush schema. Executed at every start by spring.sql.init.mode=always, so every statement is idempotent.
-- The target schema is chosen by the JDBC URL (currentSchema=phonerush, baseline or phonerush_test); the schemas and the
-- phonerush_app role are created by db/init/10-roles-and-schemas.sh when the Compose database is first initialised.
-- All money is simulated (INR minor units).

CREATE TABLE IF NOT EXISTS products (
    sku         text   PRIMARY KEY,
    name        text   NOT NULL,
    price_minor bigint NOT NULL CHECK (price_minor > 0),
    currency    text   NOT NULL
);

CREATE TABLE IF NOT EXISTS inventory (
    sku       text    PRIMARY KEY REFERENCES products (sku),
    total     integer NOT NULL CHECK (total >= 0),
    available integer NOT NULL CHECK (available >= 0),
    CHECK (available <= total)
);

CREATE TABLE IF NOT EXISTS carts (
    shopper_id text        NOT NULL,
    sku        text        NOT NULL REFERENCES products (sku),
    qty        integer     NOT NULL CHECK (qty BETWEEN 1 AND 2),
    updated_at timestamptz NOT NULL,
    PRIMARY KEY (shopper_id, sku)
);

CREATE TABLE IF NOT EXISTS reservations (
    id              uuid        PRIMARY KEY,
    idempotency_key text        NOT NULL UNIQUE,
    shopper_id      text        NOT NULL,
    sku             text        NOT NULL REFERENCES products (sku),
    qty             integer     NOT NULL CHECK (qty > 0),
    status          text        NOT NULL CHECK (status IN ('RESERVED', 'CONFIRMED', 'EXPIRED')),
    payment_ref     text,
    created_at      timestamptz NOT NULL,
    expires_at      timestamptz NOT NULL,
    updated_at      timestamptz NOT NULL
);

-- One live reservation per shopper and SKU; an EXPIRED row does not block a new attempt.
CREATE UNIQUE INDEX IF NOT EXISTS reservations_one_active_per_shopper
    ON reservations (shopper_id, sku) WHERE status IN ('RESERVED', 'CONFIRMED');

-- The expiry sweep only ever looks at RESERVED rows ordered by deadline.
CREATE INDEX IF NOT EXISTS reservations_expiry
    ON reservations (expires_at) WHERE status = 'RESERVED';

CREATE TABLE IF NOT EXISTS stock_events (
    id             bigserial   PRIMARY KEY,
    sku            text        NOT NULL,
    delta          integer     NOT NULL,
    reason         text        NOT NULL CHECK (reason IN ('RESERVE', 'EXPIRE', 'RESET', 'UNSAFE_RESERVE')),
    reservation_id uuid,
    at             timestamptz NOT NULL
);
`````

