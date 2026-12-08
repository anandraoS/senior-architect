# Source listing A - build, configuration and main code

Status: GENERATED / NOT EXECUTED. Produced by `00-foundation/shared/tools/gen-source-listing.sh` from the files on disk; do not hand-edit.
Regenerate after any source change: `bash 00-foundation/shared/tools/gen-source-listing.sh week-03` (run from the repository root).

Build file, environment template, ignore rules, container and database initialisation files (when present), configuration and every main source file.

Every file is shown completely. The sha256 lets you check that a copy of the file is identical to the one listed.

## Index

| # | File | Lines | sha256 |
|---|---|---|---|
| 1 | `pom.xml` | 107 | `ab0722c76164d2975b32ffaf8766aedfce0965fee9ba9f5dd5bed236baa62336` |
| 2 | `env.example` | 22 | `affb4ce0770f7a3cc2e5cdd9ad393c73e5df1f4945e676e0ce50b6253a514a4b` |
| 3 | `.gitignore` | 10 | `d903fb3863fd640fa65d3ca6de87da79b8bceb002894173b3601f8a6041b2e04` |
| 4 | `compose.yaml` | 117 | `1ec63d91951d669d313636396fb3c30ab94443ad3c43dd88bf34669bac61b8ef` |
| 5 | `db/init/10-roles-and-schemas.sh` | 57 | `edb6cf1691f5919dc3ada9b667c4d2a3b7573849b475894ed3c47d36e89563d4` |
| 6 | `db/mongo/init-replset.js` | 65 | `a8160ed6ed26c8065644797fb4d6395864c5fa02fa813a5e75fb7250b5be135b` |
| 7 | `db/mongo/init-replset.sh` | 23 | `d1e556d1615ca2b5d2ec69385d0238c6a90846140425fd6307939cbfea6951be` |
| 8 | `src/main/java/com/senior/pocketbank/PocketBankApplication.java` | 19 | `ea2fee98f7fd92760a1fe871032434919ea486c97512889235abba94bf8bade6` |
| 9 | `src/main/java/com/senior/pocketbank/admin/AdminAuth.java` | 36 | `84186d8305cc472683f3353186afd957478747174f6ee8515f27548f0cdffd47` |
| 10 | `src/main/java/com/senior/pocketbank/admin/AdminController.java` | 157 | `887aa2419f71b54c3bedd88b3b9554db59c283af7d584330fe956d8d4a4f83ef` |
| 11 | `src/main/java/com/senior/pocketbank/api/AccountController.java` | 67 | `ef956a8ebfd38dbe9590131f71a1cdd0892b0259d01ff18c51c6ed3fcb5de9c7` |
| 12 | `src/main/java/com/senior/pocketbank/api/ApiError.java` | 11 | `abbc64e9d2b4a92a60a12ccac3feeb374631b468cdb238874476d67c417a7bc1` |
| 13 | `src/main/java/com/senior/pocketbank/api/ApiException.java` | 37 | `89791c31393902083d54b1220f7afda075a797172e7df762bac71b082099e8bc` |
| 14 | `src/main/java/com/senior/pocketbank/api/ApiExceptionHandler.java` | 193 | `a4383c73fd21cf0d355aa42c034270b1d7225badaef8afaa178b44c11ce8ab8c` |
| 15 | `src/main/java/com/senior/pocketbank/api/AuditController.java` | 24 | `449dfaa86ff34d280dd03a1612e45d9ed69f2b89027d7766f6ef66d64f0323be` |
| 16 | `src/main/java/com/senior/pocketbank/api/Ids.java` | 86 | `913214fe12fba75ab0720c0d0e3b31df98293c7718a6927a82d1f90ed554c26b` |
| 17 | `src/main/java/com/senior/pocketbank/api/LabDisabledController.java` | 21 | `c308182712a2dea485e6ec2da55dd8ef98fc85ecdb48115f71c31fd8e9c3328a` |
| 18 | `src/main/java/com/senior/pocketbank/api/RequestContext.java` | 27 | `bc07862eb4c311a8cdd5c49f3bd32e66d5dce3295dee895abd7784f321b11a1b` |
| 19 | `src/main/java/com/senior/pocketbank/api/RequestContextFilter.java` | 38 | `cc077e5cfb37b8229791cf39e8c3f3b4607968abf48207f8687cf66340be78db` |
| 20 | `src/main/java/com/senior/pocketbank/api/TransferController.java` | 57 | `6f843c122653de00333711baf99c27205358c23b3cb5b20dad4d78b4a02baeb7` |
| 21 | `src/main/java/com/senior/pocketbank/config/ClockConfig.java` | 20 | `6d36e4a65b8506855aecb7a90ac067bd1dbdd19e978ea87fbe49a5d6259d4b73` |
| 22 | `src/main/java/com/senior/pocketbank/config/EngineConfig.java` | 93 | `9acc4350e8c6d69ec16e6c81008edfc29a98f9a6e8dabc5108df098cb3f9d760` |
| 23 | `src/main/java/com/senior/pocketbank/config/PocketBankProperties.java` | 57 | `b468705439a62138f9521b83eb353956950903cd297f774f206cd330d89d34b3` |
| 24 | `src/main/java/com/senior/pocketbank/domain/Account.java` | 5 | `d16461f9b688c3c8ca96c9a2824eefd1e9812bf191a5945cf67139bd6f26c9f3` |
| 25 | `src/main/java/com/senior/pocketbank/domain/AccountRecon.java` | 6 | `073f4c01c4444513d376bb3cf34c3dfefd21bb5e6008c3fb931fad7dcedbcb67` |
| 26 | `src/main/java/com/senior/pocketbank/domain/FailAt.java` | 9 | `2c63f6480fdc1fbb77d18ef223023477c7a92a01395bdfa0cbf91d32cb2d0563` |
| 27 | `src/main/java/com/senior/pocketbank/domain/IdempotencyConflictException.java` | 8 | `71dac8808baa7b063abeb40e27c70616de52d785a94e59ea43b9c00976164f75` |
| 28 | `src/main/java/com/senior/pocketbank/domain/InjectedFailureException.java` | 8 | `ff95d1f9c1c964e0c40943ebf163e6bc03f2c6338d0e2b3f7aec61553432a8ec` |
| 29 | `src/main/java/com/senior/pocketbank/domain/InsufficientFundsException.java` | 8 | `3051f0e995163b12c1967f5b7f8c29921376fe27c6852e464254add57134fbfb` |
| 30 | `src/main/java/com/senior/pocketbank/domain/Isolation.java` | 8 | `202c4ec47a155e72e6e924c45730d065f63f116cca87615786c99257747d6218` |
| 31 | `src/main/java/com/senior/pocketbank/domain/LedgerEntry.java` | 9 | `91dc9a4b36aac5a7cdf74e3d7774f71063e217f79ca6c839eb0561567383938f` |
| 32 | `src/main/java/com/senior/pocketbank/domain/LockOrder.java` | 9 | `7b95d6f58071240d0f75d0409d5094d6e0aa12ab9b81345029d480ffb0cd897f` |
| 33 | `src/main/java/com/senior/pocketbank/domain/Reconciliation.java` | 9 | `ae7c0eaa9d88e873db03380f58eeaef490783b8126241a59e7a561e9844d18bc` |
| 34 | `src/main/java/com/senior/pocketbank/domain/RetryableTransferException.java` | 22 | `f70ce444e7cc8ed61642cc748371458866efff54011c7fbe26da6c398fd16293` |
| 35 | `src/main/java/com/senior/pocketbank/domain/Strategy.java` | 13 | `68b3c34c88a89d52ecdfda94afa5e3f1fabc5619233c178cd34b20a47a111466` |
| 36 | `src/main/java/com/senior/pocketbank/domain/TransferCommand.java` | 5 | `ded2267e0441d48fc3b031975ee89cddbe02cefcb858147c1d57e87b20bece22` |
| 37 | `src/main/java/com/senior/pocketbank/domain/TransferOptions.java` | 16 | `1b88d4ec89793e3b81a982a42d35db9624382b16045036e102270c7a5ec99056` |
| 38 | `src/main/java/com/senior/pocketbank/domain/TransferResult.java` | 15 | `02f792487db8412e2a68dfb636f37c8aebea768a8d5f2566f5f687d817905860` |
| 39 | `src/main/java/com/senior/pocketbank/domain/UnknownAccountException.java` | 8 | `cfa425d3d1f896685d36e1d75ca5078be85d6e1095a62b9a78f12edb105cb78a` |
| 40 | `src/main/java/com/senior/pocketbank/domain/UnsupportedOptionException.java` | 8 | `3d1ed7306db494a706f1be31249054d3e67f9e0c827fc0ed07a8a9d66be7cd39` |
| 41 | `src/main/java/com/senior/pocketbank/engine/jdbc/JdbcAuditEngine.java` | 106 | `605ab7b9f65229ce78a576e6f738a8d822cc128acf68677b262750efe1f32c10` |
| 42 | `src/main/java/com/senior/pocketbank/engine/jdbc/JdbcFixtureEngine.java` | 93 | `72fa9ba074f779a53f1fe2445c4da83aeeff5377da64c8bdcf57501bca9c5203` |
| 43 | `src/main/java/com/senior/pocketbank/engine/jdbc/JdbcSql.java` | 163 | `2be82c6027e6aff98b7b23e6722e1c02d4d670ec49f117db57dce10777f52f73` |
| 44 | `src/main/java/com/senior/pocketbank/engine/jdbc/JdbcTransferEngine.java` | 513 | `c7f361d414df992ab9c41b132350645f1a07f84774538e271438c9f8327d5ca9` |
| 45 | `src/main/java/com/senior/pocketbank/engine/jdbc/SqlStates.java` | 112 | `34909a4182987895e0033a31a1cff72baca1e25ed3eb25089e99dafab051514a` |
| 46 | `src/main/java/com/senior/pocketbank/engine/jpa/AccountEntity.java` | 59 | `cbb051572a27ad5e4f9f906de9cef856f2653f3dbbf541c27ad68d5d9b8125f1` |
| 47 | `src/main/java/com/senior/pocketbank/engine/jpa/JpaTransferEngine.java` | 474 | `45ced0a62b17b95cae4d537190c4b5f105c5b5ce3ccbe5fa3cc3611c6a0ee49e` |
| 48 | `src/main/java/com/senior/pocketbank/engine/jpa/LedgerEntryEntity.java` | 62 | `4700bff3eb25de2b3aa3ef4cf0ccf6823ab878bd4e5aba49ecde40763f063cf7` |
| 49 | `src/main/java/com/senior/pocketbank/engine/jpa/TransferEntity.java` | 54 | `aef3ea9b0410479e008ff9ba71d439ce60a41a996bdf8d96a3c180f95e32469d` |
| 50 | `src/main/java/com/senior/pocketbank/engine/mongo/MongoAuditEngine.java` | 175 | `5596854623965d4817c7e195051f5bb391fd705b609222416db983236405c8ae` |
| 51 | `src/main/java/com/senior/pocketbank/engine/mongo/MongoConfig.java` | 146 | `0be9b2c09a78b6f7ceb555e15369c612ec2787d6d2e7382da1eff6c467f59bac` |
| 52 | `src/main/java/com/senior/pocketbank/engine/mongo/MongoDocs.java` | 57 | `7d7cffa0fed37d198dc27a0e83d76cb4c3a3d8f557ad53c39c9886607143bc7f` |
| 53 | `src/main/java/com/senior/pocketbank/engine/mongo/MongoFixtureEngine.java` | 84 | `da779da180f48a8e2e53dd937aea34c1277964f5c93e0e77eb6f4da6c794aeae` |
| 54 | `src/main/java/com/senior/pocketbank/engine/mongo/MongoTransferEngine.java` | 518 | `a391a094c0171134701a8bb921f9d23690bc34bc6f82685839c352114bdb1ff0` |
| 55 | `src/main/java/com/senior/pocketbank/engine/mongo/MongoUnavailableException.java` | 19 | `89f985c095a0f52c9e394ca3613bcb85a029dc400af0cddfdb1c8f33c1094dfe` |
| 56 | `src/main/java/com/senior/pocketbank/lab/Cli.java` | 206 | `7ce93862b0c63f97f0dee5423e3a0cd17ea3e9679554dcbc7f7defae2a808dfb` |
| 57 | `src/main/java/com/senior/pocketbank/lab/IsolationProbe.java` | 488 | `97782fd326a732e802410cef6aa196ca6b49de80899aba2ab21b77c5adcb7c31` |
| 58 | `src/main/java/com/senior/pocketbank/lab/LabController.java` | 187 | `c23c2d931060e22b08ab136ac892089c2c7b68f6c0fa6aec9408294b4aad1ce6` |
| 59 | `src/main/java/com/senior/pocketbank/lab/LoadGenerator.java` | 623 | `b6c14193233c4a88c5f04c5e7a72fd2a6708fa3cda43d556486ff313175c8ebf` |
| 60 | `src/main/java/com/senior/pocketbank/lab/TransferClient.java` | 552 | `e31f628ac9166d436a664696334e76e00722e98edd2aa2bdb5c94880d6ffe2e0` |
| 61 | `src/main/java/com/senior/pocketbank/port/AuditEngine.java` | 23 | `9575f95631d61d7c668d3be763e8c9fd9b15ffc9293a1390fdbc1e0401cdeb07` |
| 62 | `src/main/java/com/senior/pocketbank/port/FixtureEngine.java` | 15 | `91b96eb7e1e9ef5344569366d76225830c8bfdb54b3e16851685931dfe2a45e2` |
| 63 | `src/main/java/com/senior/pocketbank/port/TransferEngine.java` | 36 | `89e0fa07bebf497260ded187facd840f3cb404c4ab1516d5b90e184edf94f782` |
| 64 | `src/main/java/com/senior/pocketbank/service/AuditService.java` | 45 | `b0e311666c3f63f65cdbb7bf47d45e6a5aa2aa5fd8870b40d9a7e7bb568e8f83` |
| 65 | `src/main/java/com/senior/pocketbank/service/FixtureService.java` | 57 | `1a0e17e7b3910cb769c5d75a30145a4f30bcecef942a5a1758a772ff9ceea3db` |
| 66 | `src/main/java/com/senior/pocketbank/service/RetryPolicy.java` | 49 | `7e38e02bb9964cfbd5fe0ee2a654876c4625cc098733743198872460956bbeca` |
| 67 | `src/main/java/com/senior/pocketbank/service/TransferMetrics.java` | 105 | `c1deb0a13b10c037fc6ddf9a02210046f8123a4a1c3111432c392793c75c9e74` |
| 68 | `src/main/java/com/senior/pocketbank/service/TransferService.java` | 117 | `5b9799ca61ce176ad13a259d4df1f8b66ccff59ef5305ec70a39f3a575bc95f8` |
| 69 | `src/main/resources/application.properties` | 86 | `6b9730f37d45f9cf1f13c5e8f6027a11a619c047c2f745e7ddd44986f6ed67ee` |
| 70 | `src/main/resources/db/lab/plan-lab.sql` | 39 | `6d049511c86d320e99d2c7b2c7b451377d9c1ae453e3cbdbdcdb007276af270c` |
| 71 | `src/main/resources/db/schema.sql` | 69 | `862f9844afc1b16fe3885e693d86e7cdf7d7f69696bf2c076235d763fcce754e` |

## `pom.xml`

`````xml
<?xml version="1.0" encoding="UTF-8"?>
<!--
  PocketBank (Week 03) - single-module Maven build.
  GENERATED / NOT EXECUTED: nothing here was resolved, compiled or run on the generation machine.
  Spring Boot 4.0.0 is the pinned release for this curriculum. The Boot 4.0.0 starter names used below
  (spring-boot-starter-webmvc, spring-boot-starter-jdbc, spring-boot-starter-data-jpa, spring-boot-starter-actuator)
  are UNVERIFIED: check C-01 in docs/17-VERIFICATION.md first. No Maven Wrapper is committed.
  PostgreSQL driver and HikariCP versions are managed by the Boot parent (HikariCP arrives through the JDBC starter).
  JPA (Hibernate) is only the comparison adapter (pocketbank.persistence=jpa); it is on the class path in every mode.
  The tests need the real PostgreSQL started by scripts/db-up.sh (never H2).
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
    <artifactId>pocketbank</artifactId>
    <version>1.0.0</version>
    <name>pocketbank</name>
    <description>Week 03 - PocketBank transfer and ledger laboratory (fictional retail bank, simulated money)</description>

    <properties>
        <java.version>21</java.version>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    </properties>

    <dependencies>
        <!-- Boot 4.0.0 starter names: UNVERIFIED (check C-01). -->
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
            <artifactId>spring-boot-starter-data-jpa</artifactId>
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
        <!--
          Plain MongoDB synchronous driver (no Spring Data MongoDB, no Boot Mongo starter). The version is expected to be managed
          by the Boot BOM: UNVERIFIED (check C-14). If the BOM does not manage it, pin a version here.
        -->
        <dependency>
            <groupId>org.mongodb</groupId>
            <artifactId>mongodb-driver-sync</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <finalName>pocketbank</finalName>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <configuration>
                    <!-- Explicit: lab/Cli, lab/LoadGenerator and lab/TransferClient also have a main method. -->
                    <mainClass>com.senior.pocketbank.PocketBankApplication</mainClass>
                </configuration>
                <executions>
                    <execution>
                        <!-- Same id as the parent's execution, so this merges with it instead of adding a second 'default'. -->
                        <id>repackage</id>
                        <goals>
                            <goal>repackage</goal>
                        </goals>
                    </execution>
                </executions>
            </plugin>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-surefire-plugin</artifactId>
                <configuration>
                    <!--
                      One forked JVM, test classes strictly one after another: the tests share one PostgreSQL schema and
                      reset the fixture before each test, so parallel execution would corrupt them.
                    -->
                    <forkCount>1</forkCount>
                    <reuseForks>true</reuseForks>
                </configuration>
            </plugin>
        </plugins>
    </build>
</project>
`````

## `env.example`

`````bash
# PocketBank (Week 03) environment template.
#
# The spec names this file ".env.example"; the generation tool refuses to write paths starting with ".env", so the
# template is stored as "env.example". On the Mac, if you want the dotted name:  cp env.example .env
# scripts/lib.sh reads KEY=VALUE lines from ".env" for the three keys below ONLY (it never sources the file as shell code, and
# an exported variable always wins over the file). ".env" is git-ignored.
#
# NO SECRETS ARE STORED HERE. The database passwords, the Mongo root password, the replica-set keyfile content and the admin token
# are generated randomly per run by scripts/db-up.sh and scripts/start.sh into .run/ (mode 600, git-ignored) and travel only
# through environment variables and curl's stdin configuration, never through a command line. Do not add a password or token
# to this file: the scripts ignore PB_DB_PASSWORD, PB_DB_ADMIN_PASSWORD, PB_ADMIN_TOKEN, PB_MONGO_ROOT_PASSWORD and
# PB_MONGO_KEYFILE_CONTENT from here.

# Main application port (rule 20000 + week*100 + n). PostgreSQL is 20302 and MongoDB 20303 (both fixed in compose.yaml).
# If you change this, scripts/start.sh also records the port it really used in .run/port for the other scripts.
POCKETBANK_PORT=20301

# Heap for the application JVM started by scripts/start.sh
POCKETBANK_HEAP=512m

# Default for start.sh --pool (the command-line flag wins), 1..50. Equals the default in src/main/resources/application.properties.
POCKETBANK_POOL_SIZE=10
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
# PocketBank (Week 03) - PostgreSQL 16 for the lab, plus an OPTIONAL single-node MongoDB 7 replica set (profile "mongo").
# GENERATED / NOT EXECUTED: nothing here has been started or tested. The whole mongo service is UNVERIFIED (checks C-13, C-14).
#
# Start it through the scripts, never with a bare 'docker compose up':
#   bash scripts/db-up.sh            PostgreSQL only
#   bash scripts/db-up.sh --mongo    PostgreSQL and MongoDB (generates the Mongo secrets first)
# The scripts generate every secret (one set per run, kept in .run/, mode 600) and export them as PB_DB_ADMIN_PASSWORD,
# PB_DB_PASSWORD, PB_MONGO_ROOT_PASSWORD and PB_MONGO_KEYFILE_CONTENT. This file refuses to start without them (the ':?' form),
# so a secret can never be defaulted to a literal in a committed file.
#
# NOTE on the ':?' form and profiles (UNVERIFIED): Compose interpolates the whole file, also services of an inactive profile, so
# scripts/lib.sh (function dc) exports a non-secret placeholder for the two Mongo variables when no real value exists. The mongo
# service is never started without its profile, and db-up.sh --mongo generates real values before it starts it.
#
# Security notes
#  - Loopback only: both database ports are published on 127.0.0.1 and nowhere else.
#  - Secrets are generated per run and are only handed to the containers through environment variables. Anyone who can run
#    'docker inspect pocketbank-w03-db' (or '-mongo') on this machine can read them (container environment is not secret storage).
#    That is acceptable for a local laboratory and wrong for production (use a secret store, see docs/adr/ADR-015).
#  - Every script in scripts/ addresses this stack with '-p pocketbank-w03' or the container names pocketbank-w03-db and
#    pocketbank-w03-mongo only. Nothing here prunes, removes or stops any other container, image, network or volume.
name: pocketbank-w03

services:
  db:
    # postgres:16 is a multi-architecture image (it has an ARM64 variant for Apple Silicon). Verify with
    # 'docker manifest inspect postgres:16' (check C-02). On the Mac, pin it by digest once you have verified it:
    #   image: postgres:16@sha256:<digest printed by 'docker buildx imagetools inspect postgres:16'>
    image: postgres:16
    container_name: pocketbank-w03-db
    restart: "no"
    ports:
      - "127.0.0.1:20302:5432"
    environment:
      POSTGRES_DB: pocketbank
      POSTGRES_USER: pocketbank_admin
      POSTGRES_PASSWORD: "${PB_DB_ADMIN_PASSWORD:?run scripts/db-up.sh}"
      # Read by db/init/10-roles-and-schemas.sh (first start with an empty volume) to set the application role's password, and
      # by the psql wrapper in scripts/lib.sh (dc_exec_psql), which runs 'sh -c' INSIDE this container and sets PGPASSWORD from
      # this variable there, so no password is put on a host command line and the host never has to export PGPASSWORD.
      PB_DB_PASSWORD: "${PB_DB_PASSWORD:?run scripts/db-up.sh}"
    volumes:
      - pocketbank-w03-pgdata:/var/lib/postgresql/data
      - ./db/init:/docker-entrypoint-initdb.d:ro
    healthcheck:
      # -h 127.0.0.1 forces a TCP check: during first-start initialisation the server only listens on a unix socket, so a
      # socket-based pg_isready would report healthy before the init script has run.
      test: ["CMD-SHELL", "pg_isready -h 127.0.0.1 -p 5432 -U pocketbank_admin -d pocketbank"]
      interval: 3s
      timeout: 3s
      retries: 20
      start_period: 5s
    mem_limit: 512m
    shm_size: 128m
    command:
      - postgres
      - -c
      # The PostgreSQL default is 1s. 500ms makes the controlled deadlock of scenario S03-06 finish quickly (check C-07).
      - deadlock_timeout=500ms
      - -c
      - max_connections=100
      - -c
      # Logs a line for every lock wait longer than deadlock_timeout: evidence for the lock scenarios (S03-06, S03-10).
      - log_lock_waits=on

  mongo:
    # UNVERIFIED (C-13): mongo:7 is a multi-architecture image; the single-node replica set exists only because MongoDB
    # multi-document transactions require a replica set. Nothing here claims that MongoDB lacks ACID.
    # Only started with the profile: docker compose --profile mongo up -d   (scripts/db-up.sh --mongo does exactly that).
    profiles: ["mongo"]
    image: mongo:7
    container_name: pocketbank-w03-mongo
    restart: "no"
    ports:
      - "127.0.0.1:20303:27017"
    environment:
      # The image creates this root user on the first start with an empty data volume (needs MONGO_INITDB_* both set).
      MONGO_INITDB_ROOT_USERNAME: pb_mongo_admin
      MONGO_INITDB_ROOT_PASSWORD: "${PB_MONGO_ROOT_PASSWORD:?run scripts/db-up.sh --mongo}"
      # The replica-set keyfile content (random base64, generated per run). It is only a variable here; the command below
      # writes it to a file INSIDE the container, because mongod insists on a keyfile with mode 400 owned by mongodb.
      PB_MONGO_KEYFILE_CONTENT: "${PB_MONGO_KEYFILE_CONTENT:?run scripts/db-up.sh --mongo}"
    volumes:
      - pocketbank-w03-mongodata:/data/db
      # The replica-set helper used by the health check (read-only): init-replset.sh calls mongosh with init-replset.js.
      - ./db/mongo:/pb-mongo:ro
    # The command runs as root (the image's default user), in four steps joined by '&&':
    #   1. write the keyfile content to /tmp/keyfile ('$$' is Compose's escape: the shell inside the container expands it);
    #   2. chmod 400: mongod refuses a keyfile that group or others can read;
    #   3. chown mongodb:mongodb: the server process runs as that user after the entrypoint drops privileges;
    #   4. exec the image's own entrypoint script with the real server command. The entrypoint creates the root user on the first
    #      start using a TEMPORARY server that (UNVERIFIED: depends on the image's entrypoint) runs without the replica set and
    #      without authentication on 127.0.0.1, then restarts mongod with the arguments given here.
    # rs.initiate is NOT done by an initdb script: those scripts run on that temporary server, which is not a replica-set member.
    # The health check below runs rs.initiate once (when the set is not initiated yet) and then reports PRIMARY.
    command:
      - sh
      - -c
      - |
        printf '%s' "$$PB_MONGO_KEYFILE_CONTENT" > /tmp/keyfile && chmod 400 /tmp/keyfile && chown mongodb:mongodb /tmp/keyfile && exec docker-entrypoint.sh mongod --replSet rs0 --keyFile /tmp/keyfile --bind_ip_all
    healthcheck:
      # Exit status 0 only when this node is PRIMARY of rs0. The script authenticates from JavaScript with the root password read from
      # THIS container's environment (process.env), so the password is on no command line (host or container), and it initiates the
      # replica set when it is not initiated yet. Until the root user exists (first start) the login fails and the container simply
      # stays "starting" or "unhealthy" for a few checks.
      test: ["CMD-SHELL", "sh /pb-mongo/init-replset.sh"]
      interval: 5s
      timeout: 20s
      retries: 30
      start_period: 15s
    mem_limit: 1g

volumes:
  pocketbank-w03-pgdata:
    name: pocketbank-w03-pgdata
  pocketbank-w03-mongodata:
    name: pocketbank-w03-mongodata
`````

## `db/init/10-roles-and-schemas.sh`

`````bash
#!/usr/bin/env bash
# 10-roles-and-schemas.sh - runs INSIDE the postgres container, once, on the first start with an empty data volume
# (mounted read-only into /docker-entrypoint-initdb.d by compose.yaml). GENERATED / NOT EXECUTED.
#
# It creates the application role and the two schemas:
#   role   pocketbank_app   LOGIN, NOSUPERUSER, password from the environment variable PB_DB_PASSWORD
#   schema pocketbank        application schema                    (owner pocketbank_app)
#   schema pocketbank_test   schema used by the automated tests    (owner pocketbank_app)
# The superuser role pocketbank_admin and the database pocketbank are created by the image itself (POSTGRES_USER, POSTGRES_DB).
# No extension is created here: the server runs WITHOUT shared_preload_libraries, so pg_stat_statements is not available and
# nothing in this project refers to it.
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
\getenv app_password PB_DB_PASSWORD
\if :{?app_password}
\else
  \echo 'PB_DB_PASSWORD is not set in the container environment: refusing to create the application role'
  -- a deliberate error: with ON_ERROR_STOP psql exits non-zero, so the first start fails loudly
  SELECT 1 / 0;
\endif

-- The statement below carries the CLEARTEXT password in its text (psql substitutes :'app_password' on the client side before
-- sending it). Unless the logging below is switched off for this session, that text can be written to the server log
-- (log_statement, log_min_duration_statement, log_min_error_statement when the statement fails). This session runs as the
-- superuser (POSTGRES_USER), so it is allowed to change these settings; they only affect this one psql session, nothing is
-- changed permanently.
SET log_statement = 'none';
SET log_min_duration_statement = -1;
SET log_min_error_statement = 'panic';

CREATE ROLE pocketbank_app LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE PASSWORD :'app_password';
-- (no RESET statements: the settings die with this psql session)

CREATE SCHEMA pocketbank AUTHORIZATION pocketbank_app;
CREATE SCHEMA pocketbank_test AUTHORIZATION pocketbank_app;

-- Nobody but the application role (and the superuser) may even connect to the database.
REVOKE ALL ON DATABASE pocketbank FROM PUBLIC;
GRANT CONNECT ON DATABASE pocketbank TO pocketbank_app;

-- Least-privilege trade-off: pg_monitor lets scripts/db.sh (which connects as pocketbank_app, not as the superuser) read the
-- query text and wait events of OTHER sessions in pg_stat_activity and pg_locks. The cost is that the application role can
-- then see every session's SQL text on this database. Acceptable for a local laboratory; in production give the monitoring
-- tool its own role and keep the application role without pg_monitor.
GRANT pg_monitor TO pocketbank_app;
EOSQL
)
`````

## `db/mongo/init-replset.js`

`````javascript
// init-replset.js - run by db/mongo/init-replset.sh through mongosh INSIDE the mongo container. GENERATED / NOT EXECUTED (UNVERIFIED, C-13).
//
// 0. Authenticate as the root user pb_mongo_admin with the password from this container's environment (process.env, so the password
//    is on no command line). A failed login quits with status 1 (expected until the first-start user creation has finished).
// 1. Ask the server for its replica-set status. On an un-initiated node replSetGetStatus FAILS with error code 94 (NotYetInitialized);
//    mongosh surfaces that failure as a thrown MongoServerError, so the catch block below turns it into a status object carrying the
//    error code and codeName. Code 94 / NotYetInitialized means "initiate now": run rs.initiate once with this single member. Any
//    other error means "not usable yet" and exits non-zero (the health check retries).
// 2. Report PRIMARY (exit 0) when this node is the writable primary, otherwise exit 1 so the health check retries.
//
// The member host is the container's own loopback address; applications connect with directConnection=true to 127.0.0.1:20303
// (the published host port), so the host name stored in the replica-set configuration is never used for discovery.
// No secret is printed here.

var adminDb = db.getSiblingDB("admin");
var rootPassword = process.env.MONGO_INITDB_ROOT_PASSWORD;
if (!rootPassword) {
  print("MONGO_INITDB_ROOT_PASSWORD is not set in the container environment");
  quit(2);
}
try {
  adminDb.auth("pb_mongo_admin", rootPassword);
} catch (e) {
  // the message of a failed login never contains the password
  print("login as pb_mongo_admin failed (expected until the root user exists): " + e.message);
  quit(1);
}

var status;
try {
  status = adminDb.runCommand({ replSetGetStatus: 1 });
} catch (e) {
  // not initiated: the driver throws a MongoServerError with code 94 / codeName NotYetInitialized; keep the details
  status = { ok: 0, code: e.code, codeName: e.codeName, errmsg: String(e.message) };
}

if (status.ok !== 1) {
  var notInitiated = status.code === 94 || status.codeName === "NotYetInitialized" ||
    /no replset config has been received/i.test(String(status.errmsg || ""));
  if (notInitiated) {
    print("replica set not initiated: running rs.initiate for rs0");
    var result;
    try {
      result = rs.initiate({ _id: "rs0", members: [{ _id: 0, host: "127.0.0.1:27017" }] });
    } catch (e) {
      print("rs.initiate threw (code " + e.code + "): " + e.message);
      quit(1);
    }
    if (result.ok !== 1) {
      print("rs.initiate failed: " + tojson(result));
      quit(1);
    }
  } else {
    print("replSetGetStatus not usable yet: " + tojson(status));
    quit(1);
  }
}

var hello = adminDb.runCommand({ hello: 1 });
if (hello.ok === 1 && hello.isWritablePrimary === true) {
  print("PRIMARY");
  quit(0);
}
print("not primary yet (isWritablePrimary=" + hello.isWritablePrimary + ")");
quit(1);
`````

## `db/mongo/init-replset.sh`

`````bash
#!/bin/sh
# init-replset.sh - runs INSIDE the pocketbank-w03-mongo container as its health check (compose.yaml mounts db/mongo read-only at
# /pb-mongo). GENERATED / NOT EXECUTED; the whole Mongo stack is UNVERIFIED (checks C-13, C-14).
#
# Exit status 0 only when this node is PRIMARY of the replica set rs0; any other state exits non-zero, so the container health
# check stays "unhealthy" until the set is up. The script also INITIATES the replica set when it is not initiated yet (this is
# the only place that does it: initdb scripts run on a temporary server that is not a replica-set member).
#
# SECURITY: mongosh is started WITHOUT credentials and /pb-mongo/init-replset.js authenticates as the root user pb_mongo_admin with
# process.env.MONGO_INITDB_ROOT_PASSWORD (this container's own environment), so the password is on NO command line, not even inside the
# container (this script runs every 5 seconds as the health check). UNVERIFIED: that mongosh exposes process.env to a --file script and
# that auth() on an unauthenticated connection is accepted (check C-13). Until the root user exists (first start) the login fails and the
# script exits non-zero: that is expected.
#
# Usage inside the container:  sh /pb-mongo/init-replset.sh
# Prints PRIMARY on success. Also used by scripts/db-up.sh --mongo to wait for the primary.

if [ -z "${MONGO_INITDB_ROOT_PASSWORD:-}" ]; then
  echo "MONGO_INITDB_ROOT_PASSWORD is not set in the container environment" >&2
  exit 2
fi

exec mongosh --quiet --host 127.0.0.1 --port 27017 --file /pb-mongo/init-replset.js
`````

## `src/main/java/com/senior/pocketbank/PocketBankApplication.java`

`````java
package com.senior.pocketbank;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * PocketBank: a fictional retail bank used to study money transfers, an immutable ledger, locking strategies, isolation levels,
 * retry and idempotency against a real PostgreSQL (and, as a variant, a MongoDB replica set). Every account, holder and amount
 * is invented; all money is simulated. GENERATED / NOT EXECUTED.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class PocketBankApplication {

    public static void main(String[] args) {
        SpringApplication.run(PocketBankApplication.class, args);
    }
}
`````

## `src/main/java/com/senior/pocketbank/admin/AdminAuth.java`

`````java
package com.senior.pocketbank.admin;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.senior.pocketbank.api.ApiException;

/**
 * Token check for the admin endpoints.
 *
 * <p>Secure by default: while {@code pocketbank.admin.token} is empty the admin endpoints answer 503 to everyone, even a caller
 * that presents a token. With a token configured, a missing or wrong token gives 401. The comparison is constant-time
 * ({@link MessageDigest#isEqual}) so response timing does not leak the token. The token is never logged. There is no rate limit
 * on guesses (documented limitation; the server is bound to loopback).
 */
@Component
public class AdminAuth {

    private final byte[] token;

    public AdminAuth(@Value("${pocketbank.admin.token:}") String token) {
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

## `src/main/java/com/senior/pocketbank/admin/AdminController.java`

`````java
package com.senior.pocketbank.admin;

import java.sql.SQLException;
import java.util.logging.Logger;

import javax.sql.DataSource;

import org.springframework.context.annotation.DependsOn;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.api.ApiException;
import com.senior.pocketbank.service.FixtureService;
import com.senior.pocketbank.service.TransferMetrics;
import com.senior.pocketbank.service.TransferService;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;

/**
 * Token-protected administration: reset the fixture of THIS schema or database, read live statistics, zero the counters.
 * {@code @DependsOn("engineConfig")} makes a bad {@code pocketbank.persistence} fail with EngineConfig's clear message first.
 */
@RestController
@DependsOn("engineConfig")
public class AdminController {

    static final String RESET_CONFIRMATION = "RESET-POCKETBANK";

    private static final long DEFAULT_BALANCE_MINOR = 1_000_000L;
    private static final int DEFAULT_ACCOUNTS = 2;

    private static final Logger LOG = Logger.getLogger(AdminController.class.getName());

    /** Result of {@code POST /admin/fixture/reset}. */
    public record ResetResponse(int accounts, long balanceMinor, long totalMinor) {
    }

    /** Connection pool gauges; {@code -1} when the pool has not started yet. */
    public record PoolStats(int active, int idle, int pending, int total, int max) {
    }

    /** Result of {@code GET /admin/stats}: field order is part of the contract. */
    public record StatsResponse(String persistence, PoolStats pool, TransferMetrics.Snapshot transfers) {
    }

    /** Result of {@code POST /admin/stats/reset}. */
    public record StatsResetResponse(boolean reset) {
    }

    private final AdminAuth auth;
    private final FixtureService fixture;
    private final TransferService transfers;
    private final DataSource dataSource;

    public AdminController(AdminAuth auth, FixtureService fixture, TransferService transfers, DataSource dataSource) {
        this.auth = auth;
        this.fixture = fixture;
        this.transfers = transfers;
        this.dataSource = dataSource;
    }

    /** Destructive for THIS schema or database only, and only with the exact confirmation value. */
    @PostMapping("/admin/fixture/reset")
    public ResetResponse reset(
            @RequestHeader(name = "X-Admin-Token", required = false) String token,
            @RequestParam(name = "balanceMinor", required = false) String balanceText,
            @RequestParam(name = "accounts", required = false) String accountsText,
            @RequestParam(name = "confirm", required = false) String confirm) {
        // Numbers arrive as text so that authentication runs BEFORE any parameter binding or validation error can be returned.
        auth.require(token);
        if (!RESET_CONFIRMATION.equals(confirm)) {
            throw new ApiException(400, "invalid_request", "confirm=" + RESET_CONFIRMATION + " is required");
        }
        long balanceMinor = parseBalance(balanceText);
        int accounts = parseAccounts(accountsText);
        if (balanceMinor < 0L || balanceMinor > FixtureService.MAX_BALANCE_MINOR) {
            throw new ApiException(400, "invalid_request", "balanceMinor must be 0.." + FixtureService.MAX_BALANCE_MINOR);
        }
        if (accounts < FixtureService.MIN_ACCOUNTS || accounts > FixtureService.MAX_ACCOUNTS) {
            throw new ApiException(400, "invalid_request",
                    "accounts must be " + FixtureService.MIN_ACCOUNTS + ".." + FixtureService.MAX_ACCOUNTS);
        }
        fixture.reset(balanceMinor, accounts);
        LOG.info("admin fixture reset: accounts=" + accounts + " balanceMinor=" + balanceMinor);
        return new ResetResponse(accounts, balanceMinor, balanceMinor * accounts);
    }

    /** Absent means the default fixture balance; an empty or non-numeric value is a 400. */
    private static long parseBalance(String text) {
        if (text == null) {
            return DEFAULT_BALANCE_MINOR;
        }
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            throw new ApiException(400, "invalid_request", "balanceMinor must be an integer 0.." + FixtureService.MAX_BALANCE_MINOR);
        }
    }

    /** Absent means two accounts; an empty or non-numeric value is a 400. */
    private static int parseAccounts(String text) {
        if (text == null) {
            return DEFAULT_ACCOUNTS;
        }
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new ApiException(400, "invalid_request",
                    "accounts must be an integer " + FixtureService.MIN_ACCOUNTS + ".." + FixtureService.MAX_ACCOUNTS);
        }
    }

    @GetMapping("/admin/stats")
    public StatsResponse stats(@RequestHeader(name = "X-Admin-Token", required = false) String token) {
        auth.require(token);
        return new StatsResponse(transfers.engine().name(), poolStats(), transfers.metrics().snapshot());
    }

    /** Zeroes the transfer counters (not the database). */
    @PostMapping("/admin/stats/reset")
    public StatsResetResponse resetStats(@RequestHeader(name = "X-Admin-Token", required = false) String token) {
        auth.require(token);
        transfers.metrics().reset();
        return new StatsResetResponse(true);
    }

    /** The pool behind the DataSource bean, which may be wrapped by a proxy; null when it is not a Hikari pool. */
    private HikariDataSource hikari() {
        if (dataSource instanceof HikariDataSource direct) {
            return direct;
        }
        try {
            if (dataSource.isWrapperFor(HikariDataSource.class)) {
                return dataSource.unwrap(HikariDataSource.class);
            }
        } catch (SQLException e) {
            LOG.warning("cannot unwrap the DataSource: " + e.getClass().getSimpleName());
        }
        return null;
    }

    private PoolStats poolStats() {
        HikariDataSource hikari = hikari();
        if (hikari != null) {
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

## `src/main/java/com/senior/pocketbank/api/AccountController.java`

`````java
package com.senior.pocketbank.api;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.LedgerEntry;
import com.senior.pocketbank.service.AuditService;

/** Read endpoints for accounts and their ledger statement. Reads never lock rows. */
@RestController
public class AccountController {

    private static final int DEFAULT_LIMIT = 20;
    private static final int MAX_LIMIT = 200;

    /** JSON shape of an account (the opening balance stays internal to the reconciliation). */
    public record AccountView(String id, String holder, String currency, long balanceMinor, long version) {

        static AccountView of(Account account) {
            return new AccountView(
                    account.id(), account.holder(), account.currency(), account.balanceMinor(), account.version());
        }
    }

    /** JSON shape of one ledger line; the timestamp is an ISO-8601 instant string. */
    public record LedgerView(
            long id, String transferId, String accountId, String direction, long amountMinor, long balanceAfterMinor,
            String createdAt) {

        static LedgerView of(LedgerEntry entry) {
            return new LedgerView(
                    entry.id(), entry.transferId(), entry.accountId(), entry.direction(), entry.amountMinor(),
                    entry.balanceAfterMinor(), entry.createdAt().toString());
        }
    }

    private final AuditService audit;

    public AccountController(AuditService audit) {
        this.audit = audit;
    }

    @GetMapping("/accounts")
    public List<AccountView> list() {
        return audit.accounts().stream().map(AccountView::of).toList();
    }

    @GetMapping("/accounts/{id}")
    public AccountView get(@PathVariable("id") String id) {
        return AccountView.of(audit.account(Ids.account(id, "id")));
    }

    /** Newest first; {@code limit} 1..200 (default 20). */
    @GetMapping("/accounts/{id}/ledger")
    public List<LedgerView> ledger(
            @PathVariable("id") String id, @RequestParam(name = "limit", required = false) String limitText) {
        String accountId = Ids.account(id, "id");
        // Parsed here (not by Spring) so that "limit=" is a 400 instead of silently meaning the default.
        int limit = Ids.optionalInt(limitText, DEFAULT_LIMIT, 1, MAX_LIMIT, "limit");
        return audit.ledger(accountId, limit).stream().map(LedgerView::of).toList();
    }
}
`````

## `src/main/java/com/senior/pocketbank/api/ApiError.java`

`````java
package com.senior.pocketbank.api;

/**
 * The single error body shape of the API. It never contains stack traces, SQL, constraint names, class names or internal paths.
 *
 * @param status  HTTP status code
 * @param error   stable machine-readable code, for example {@code insufficient_funds}
 * @param message human-readable explanation that is safe to show to a client
 */
public record ApiError(int status, String error, String message) {
}
`````

## `src/main/java/com/senior/pocketbank/api/ApiException.java`

`````java
package com.senior.pocketbank.api;

/**
 * A client-visible error with an HTTP status, a stable machine code and a message that is safe to show. A positive
 * {@code retryAfterSeconds} becomes a {@code Retry-After} header (used for 503).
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

## `src/main/java/com/senior/pocketbank/api/ApiExceptionHandler.java`

`````java
package com.senior.pocketbank.api;

import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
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

import com.senior.pocketbank.domain.IdempotencyConflictException;
import com.senior.pocketbank.domain.InjectedFailureException;
import com.senior.pocketbank.domain.InsufficientFundsException;
import com.senior.pocketbank.domain.RetryableTransferException;
import com.senior.pocketbank.domain.UnknownAccountException;
import com.senior.pocketbank.domain.UnsupportedOptionException;
import com.senior.pocketbank.engine.jdbc.SqlStates;
import com.senior.pocketbank.engine.mongo.MongoUnavailableException;

/**
 * Turns every failure into the {@link ApiError} body and maps database trouble to honest statuses:
 * business errors 404/422, a retry budget that ran out 503 {@code try_again}, no connection within Hikari's timeout or a lock
 * failure 503 {@code db_busy}, a cancelled statement or timed-out transaction 504 {@code deadline_exceeded}. SQLSTATE codes are
 * read through the cause chain (40001, 40P01, 55P03 and 57014 that reach this class outside the retry loop must still map to
 * 503/504, never 500). SQL text, constraint names and stack traces are logged server side only. Extending
 * {@link ResponseEntityExceptionHandler} keeps the framework statuses for standard MVC problems; every framework 400
 * (unreadable JSON, missing header, type mismatch) becomes {@code invalid_request}.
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

    @ExceptionHandler(IdempotencyConflictException.class)
    ResponseEntity<ApiError> handleIdempotencyConflict(IdempotencyConflictException e) {
        return body(422, "idempotency_key_reused", "the Idempotency-Key was already used with a different from, to or amount");
    }

    @ExceptionHandler(InsufficientFundsException.class)
    ResponseEntity<ApiError> handleInsufficientFunds(InsufficientFundsException e) {
        return body(422, "insufficient_funds", "the source account does not hold enough money; nothing was moved");
    }

    @ExceptionHandler(UnknownAccountException.class)
    ResponseEntity<ApiError> handleUnknownAccount(UnknownAccountException e) {
        return body(404, "unknown_account", "the account does not exist");
    }

    @ExceptionHandler(InjectedFailureException.class)
    ResponseEntity<ApiError> handleInjectedFailure(InjectedFailureException e) {
        return body(500, "injected_failure", "injected failure; all legs rolled back");
    }

    @ExceptionHandler(UnsupportedOptionException.class)
    ResponseEntity<ApiError> handleUnsupportedOption(UnsupportedOptionException e) {
        return body(400, "unsupported_option", e.getMessage());
    }

    /** Retry budget used up (the service rethrows the last retryable failure): money did NOT move, the same key may be retried. */
    @ExceptionHandler(RetryableTransferException.class)
    ResponseEntity<ApiError> handleRetryExhausted(RetryableTransferException e) {
        LOG.log(Level.WARNING, "request " + RequestContext.currentRequestId() + ": retry attempts exhausted, kind=" + e.kind());
        return ResponseEntity.status(503).header(HttpHeaders.RETRY_AFTER, "1").body(new ApiError(
                503, "try_again", "the transfer could not complete under contention; nothing was moved, retry with the same Idempotency-Key"));
    }

    @ExceptionHandler({CannotGetJdbcConnectionException.class, CannotCreateTransactionException.class,
            DataAccessResourceFailureException.class})
    ResponseEntity<ApiError> handleNoConnection(Exception e) {
        LOG.log(Level.WARNING, "database connection unavailable: " + e.getClass().getSimpleName());
        return dbBusy("the database is busy, retry shortly");
    }

    /** The MongoDB adapter could not reach the server or select a node in time: same honest answer as a busy PostgreSQL pool. */
    @ExceptionHandler(MongoUnavailableException.class)
    ResponseEntity<ApiError> handleMongoUnavailable(MongoUnavailableException e) {
        LOG.log(Level.WARNING, "mongodb unavailable: " + e.getClass().getSimpleName());
        return dbBusy("the database is busy, retry shortly");
    }

    @ExceptionHandler({QueryTimeoutException.class, TransactionTimedOutException.class})
    ResponseEntity<ApiError> handleTimeout(Exception e) {
        LOG.log(Level.WARNING, "statement or transaction timed out: " + e.getClass().getSimpleName());
        return deadline();
    }

    /** A lock wait or deadlock victim that escaped the retry loop: the work did not happen, a retry is safe. */
    @ExceptionHandler(PessimisticLockingFailureException.class)
    ResponseEntity<ApiError> handleLockFailure(Exception e) {
        LOG.log(Level.WARNING, "lock failure, caller may retry: " + e.getClass().getSimpleName());
        return dbBusy("the database could not take the lock, retry shortly");
    }

    /** Spring's translators do not map every PostgreSQL SQLSTATE, so the cause chain decides before the generic 500. */
    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<ApiError> handleDataAccess(DataAccessException e) {
        ResponseEntity<ApiError> mapped = mapDatabaseFailure(e);
        if (mapped != null) {
            return mapped;
        }
        LOG.log(Level.SEVERE, "unexpected data-access error, request " + RequestContext.currentRequestId(), e);
        return internal();
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> handleUnexpected(Exception e) {
        // A transaction commit failure arrives wrapped in a TransactionException, not a DataAccessException.
        ResponseEntity<ApiError> mapped = mapDatabaseFailure(e);
        if (mapped != null) {
            return mapped;
        }
        LOG.log(Level.SEVERE, "unexpected error, request " + RequestContext.currentRequestId(), e);
        return internal();
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        String reason = statusCode instanceof HttpStatus status ? status.getReasonPhrase() : "request error";
        String code = switch (statusCode.value()) {
            case 400 -> "invalid_request";
            case 404 -> "not_found";
            case 405 -> "method_not_allowed";
            case 406 -> "not_acceptable";
            case 415 -> "unsupported_media_type";
            default -> "request_error";
        };
        return ResponseEntity.status(statusCode).headers(headers)
                .body(new ApiError(statusCode.value(), code, reason));
    }

    /**
     * Cause-chain classification: 57014 is 504; 40001/40P01/55P03 and connection-level failures are 503; anything else is not
     * a database failure this class understands (null).
     */
    private ResponseEntity<ApiError> mapDatabaseFailure(Throwable e) {
        if (SqlStates.isCancelled(e)) {
            LOG.log(Level.WARNING, "statement cancelled (57014)");
            return deadline();
        }
        if (SqlStates.classify(e).isPresent()) {
            LOG.log(Level.WARNING, "retryable database failure outside the retry loop: " + SqlStates.classify(e).get());
            return dbBusy("the database could not complete the request, retry shortly");
        }
        int depth = 0;
        for (Throwable t = e; t != null && depth < 32; t = t.getCause(), depth++) {
            if (t instanceof SQLTransientConnectionException
                    || (t instanceof SQLException sql && sql.getSQLState() != null && sql.getSQLState().startsWith("08"))) {
                LOG.log(Level.WARNING, "database connection failure");
                return dbBusy("the database is busy, retry shortly");
            }
        }
        return null;
    }

    private static ResponseEntity<ApiError> body(int status, String code, String message) {
        return ResponseEntity.status(status).body(new ApiError(status, code, message));
    }

    private static ResponseEntity<ApiError> dbBusy(String message) {
        return ResponseEntity.status(503).header(HttpHeaders.RETRY_AFTER, "1").body(new ApiError(503, "db_busy", message));
    }

    private static ResponseEntity<ApiError> deadline() {
        return body(504, "deadline_exceeded", "the operation timed out");
    }

    private static ResponseEntity<ApiError> internal() {
        return body(500, "internal_error", "unexpected server error");
    }
}
`````

## `src/main/java/com/senior/pocketbank/api/AuditController.java`

`````java
package com.senior.pocketbank.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.domain.Reconciliation;
import com.senior.pocketbank.service.AuditService;

/** The auditor's endpoint: checks INV-TOTAL, INV-LEDGER and INV-PAIRED against one consistent snapshot. */
@RestController
public class AuditController {

    private final AuditService audit;

    public AuditController(AuditService audit) {
        this.audit = audit;
    }

    /** The domain record is serialised as is: its component order is the JSON field order of the contract. */
    @GetMapping("/audit/reconciliation")
    public Reconciliation reconciliation() {
        return audit.reconcile();
    }
}
`````

## `src/main/java/com/senior/pocketbank/api/Ids.java`

`````java
package com.senior.pocketbank.api;

import java.util.regex.Pattern;

import com.senior.pocketbank.domain.TransferCommand;

/** Strict validation of every value that arrives from a client, before it reaches SQL or a log line. */
public final class Ids {

    public static final long MIN_AMOUNT_MINOR = 1L;
    public static final long MAX_AMOUNT_MINOR = 100_000_000L;

    private static final Pattern ACCOUNT = Pattern.compile("[A-Za-z0-9-]{1,32}");
    private static final Pattern KEY = Pattern.compile("[A-Za-z0-9_-]{8,64}");

    private Ids() {
    }

    public static String account(String value, String field) {
        if (value == null || !ACCOUNT.matcher(value).matches()) {
            throw new ApiException(400, "invalid_request", field + " must be 1-32 characters of A-Z a-z 0-9 -");
        }
        return value;
    }

    public static String idempotencyKey(String value) {
        if (value == null) {
            throw new ApiException(400, "invalid_request", "the Idempotency-Key header is required");
        }
        if (!KEY.matcher(value).matches()) {
            throw new ApiException(400, "invalid_request", "Idempotency-Key must be 8-64 characters of A-Z a-z 0-9 _ -");
        }
        return value;
    }

    /**
     * Validates header and body fields of a transfer request (shared by /transfers and /lab/transfers).
     * {@code amountMinor} arrives as the untyped JSON value (the request records declare it as {@code Object}) so that the JSON
     * mapper cannot silently coerce 500.9 to 500 or "50000" to 50000: only an Integer or a Long (a JSON integer number that fits
     * a long) is accepted; Double, BigDecimal, BigInteger, String, Boolean and anything else is a 400.
     */
    public static TransferCommand transferCommand(String idempotencyKey, String from, String to, Object amountMinor) {
        String key = idempotencyKey(idempotencyKey);
        if (from == null || to == null || amountMinor == null) {
            throw new ApiException(400, "invalid_request", "from, to and amountMinor are required");
        }
        String fromId = account(from, "from");
        String toId = account(to, "to");
        if (fromId.equals(toId)) {
            throw new ApiException(400, "invalid_request", "from and to must be different accounts");
        }
        long amount;
        if (amountMinor instanceof Integer i) {
            amount = i.longValue();
        } else if (amountMinor instanceof Long l) {
            amount = l.longValue();
        } else {
            throw new ApiException(400, "invalid_request", "amountMinor must be an integer number of minor units");
        }
        if (amount < MIN_AMOUNT_MINOR || amount > MAX_AMOUNT_MINOR) {
            throw new ApiException(400, "invalid_request",
                    "amountMinor must be " + MIN_AMOUNT_MINOR + ".." + MAX_AMOUNT_MINOR);
        }
        return new TransferCommand(key, fromId, toId, amount);
    }

    /**
     * Parses an optional integer query parameter: absent (null) gives the default; an empty, non-numeric or out-of-range value is a
     * 400 {@code invalid_request} (Spring's {@code defaultValue} would treat an empty string as absent).
     */
    public static int optionalInt(String raw, int defaultValue, int min, int max, String field) {
        if (raw == null) {
            return defaultValue;
        }
        int value;
        try {
            value = Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new ApiException(400, "invalid_request", field + " must be an integer " + min + ".." + max);
        }
        if (value < min || value > max) {
            throw new ApiException(400, "invalid_request", field + " must be " + min + ".." + max + " (default " + defaultValue + ")");
        }
        return value;
    }
}
`````

## `src/main/java/com/senior/pocketbank/api/LabDisabledController.java`

`````java
package com.senior.pocketbank.api;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Answers every {@code /lab/**} request with 404 while lab mode is off. Without it the static resource handler (mapped to
 * {@code /**}) would answer a POST with 405 instead of 404, revealing that the path family is special. Exists only when
 * {@code pocketbank.lab.enabled} is false or absent, so it never competes with the real {@code LabController}.
 */
@RestController
@ConditionalOnProperty(prefix = "pocketbank.lab", name = "enabled", havingValue = "false", matchIfMissing = true)
public class LabDisabledController {

    /** Handles all HTTP methods (no {@code method} restriction on the mapping). */
    @RequestMapping("/lab/**")
    public void notFound() {
        throw new ApiException(404, "not_found", "not found");
    }
}
`````

## `src/main/java/com/senior/pocketbank/api/RequestContext.java`

`````java
package com.senior.pocketbank.api;

/**
 * Per-request context: the request id. It lives in a {@link ThreadLocal}, which is NOT inherited by threads the application
 * starts itself; the lab probes that use their own threads therefore do not carry it (and do not need it).
 */
public final class RequestContext {

    private static final ThreadLocal<String> CURRENT = new ThreadLocal<>();

    private RequestContext() {
    }

    static void set(String requestId) {
        CURRENT.set(requestId);
    }

    static void clear() {
        CURRENT.remove();
    }

    /** The request id bound to the calling thread, or {@code "none"} when no request is being served on it. */
    public static String currentRequestId() {
        String id = CURRENT.get();
        return id == null ? "none" : id;
    }
}
`````

## `src/main/java/com/senior/pocketbank/api/RequestContextFilter.java`

`````java
package com.senior.pocketbank.api;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Binds a request id to the serving thread. {@code X-Request-Id} is accepted only when it is 1-64 characters of
 * {@code [A-Za-z0-9_-]} (so a client cannot inject log-forging characters); otherwise a UUID is generated. The id is echoed in
 * the {@code X-Request-Id} response header.
 */
@Component
public class RequestContextFilter extends OncePerRequestFilter {

    private static final Pattern ID = Pattern.compile("[A-Za-z0-9_-]{1,64}");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String presented = request.getHeader("X-Request-Id");
        String requestId = presented != null && ID.matcher(presented).matches() ? presented : UUID.randomUUID().toString();
        response.setHeader("X-Request-Id", requestId);
        RequestContext.set(requestId);
        try {
            chain.doFilter(request, response);
        } finally {
            RequestContext.clear();
        }
    }
}
`````

## `src/main/java/com/senior/pocketbank/api/TransferController.java`

`````java
package com.senior.pocketbank.api;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.domain.TransferCommand;
import com.senior.pocketbank.domain.TransferResult;
import com.senior.pocketbank.service.TransferService;

/**
 * The production transfer endpoint. Always uses the options built from the application properties (EngineConfig refused unsafe
 * defaults at startup); the per-request lab options exist only on {@code /lab/transfers}. Idempotent per {@code Idempotency-Key}.
 */
@RestController
public class TransferController {

    /**
     * Request body. Wrapper types so a missing field is {@code null} and can be rejected with 400; {@code amountMinor} is an
     * untyped {@code Object} on purpose so {@link Ids#transferCommand} can accept only a true JSON integer (no 500.9 or "50000").
     */
    public record TransferRequest(String from, String to, Object amountMinor) {
    }

    /** Response body; field order is part of the contract. */
    public record TransferResponse(
            String transferId, String from, String to, long amountMinor, long fromBalanceMinor, long toBalanceMinor,
            boolean replayed, int attempts) {

        static TransferResponse of(TransferResult result) {
            return new TransferResponse(
                    result.transferId(), result.from(), result.to(), result.amountMinor(), result.fromBalanceMinor(),
                    result.toBalanceMinor(), result.replayed(), result.attempts());
        }
    }

    private final TransferService transfers;

    public TransferController(TransferService transfers) {
        this.transfers = transfers;
    }

    /** 201 for a new transfer, 200 when the same key replays an earlier one. */
    @PostMapping("/transfers")
    public ResponseEntity<TransferResponse> transfer(
            @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestBody(required = false) TransferRequest body) {
        if (body == null) {
            throw new ApiException(400, "invalid_request", "a JSON body {from, to, amountMinor} is required");
        }
        TransferCommand command = Ids.transferCommand(idempotencyKey, body.from(), body.to(), body.amountMinor());
        TransferResult result = transfers.transfer(command, transfers.defaultOptions());
        return ResponseEntity.status(result.replayed() ? 200 : 201).body(TransferResponse.of(result));
    }
}
`````

## `src/main/java/com/senior/pocketbank/config/ClockConfig.java`

`````java
package com.senior.pocketbank.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The single source of time. Transfers, ledger entries and the fixture take "now" from this clock instead of SQL {@code now()},
 * so tests can substitute a controllable clock. Trade-off: several application instances with skewed clocks would stamp rows
 * inconsistently; one database clock would not (only one instance runs in this lab).
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
`````

## `src/main/java/com/senior/pocketbank/config/EngineConfig.java`

`````java
package com.senior.pocketbank.config;

import java.util.Set;
import java.util.logging.Logger;

import org.springframework.context.annotation.Configuration;

import com.senior.pocketbank.domain.LockOrder;
import com.senior.pocketbank.domain.Strategy;

import jakarta.annotation.PostConstruct;

/**
 * Startup validation of the settings that decide how money moves. A flawed or unbounded choice cannot be selected by accident:
 * the application refuses to start (IllegalStateException with a clear message) instead of running it.
 *
 * <ul>
 *   <li>{@code pocketbank.persistence} must be jdbc, jpa or mongo;</li>
 *   <li>{@code UNSAFE_READ_MODIFY_WRITE} and {@code LockOrder.REQUEST} as DEFAULTS need {@code pocketbank.lab.enabled=true}
 *       (the per-request lab options {@code gapMs} and {@code failAt} exist only on the lab endpoint, which exists only in lab
 *       mode, so they have no default to validate);</li>
 *   <li>retry and timeout settings must be sane (bounded).</li>
 * </ul>
 */
@Configuration
public class EngineConfig {

    private static final Logger LOG = Logger.getLogger(EngineConfig.class.getName());
    private static final Set<String> PERSISTENCE = Set.of("jdbc", "jpa", "mongo");

    private final PocketBankProperties props;

    public EngineConfig(PocketBankProperties props) {
        this.props = props;
    }

    @PostConstruct
    void validate() {
        if (props.persistence() == null || !PERSISTENCE.contains(props.persistence())) {
            throw new IllegalStateException(
                    "pocketbank.persistence must be one of jdbc, jpa, mongo (lower case), was: " + props.persistence());
        }
        if (props.transfer() == null || props.transfer().strategy() == null || props.transfer().isolation() == null
                || props.transfer().lockOrder() == null) {
            throw new IllegalStateException(
                    "pocketbank.transfer.strategy, .isolation and .lock-order must all be set (see application.properties)");
        }
        boolean lab = props.lab() != null && props.lab().enabled();
        if (props.transfer().strategy() == Strategy.UNSAFE_READ_MODIFY_WRITE && !lab) {
            throw new IllegalStateException(
                    "pocketbank.transfer.strategy=UNSAFE_READ_MODIFY_WRITE is a flawed lab baseline and requires pocketbank.lab.enabled=true");
        }
        if (props.transfer().lockOrder() == LockOrder.REQUEST && !lab) {
            throw new IllegalStateException(
                    "pocketbank.transfer.lock-order=REQUEST can deadlock and requires pocketbank.lab.enabled=true");
        }
        if (props.transactionTimeoutSeconds() < 1 || props.transactionTimeoutSeconds() > 60) {
            throw new IllegalStateException("pocketbank.transaction-timeout-seconds must be 1..60, was: "
                    + props.transactionTimeoutSeconds());
        }
        if (props.retry() == null) {
            throw new IllegalStateException("pocketbank.retry.* must be set (see application.properties)");
        }
        PocketBankProperties.Retry retry = props.retry();
        if (retry.maxAttempts() < 1 || retry.maxAttempts() > 20) {
            throw new IllegalStateException("pocketbank.retry.max-attempts must be 1..20, was: " + retry.maxAttempts());
        }
        if (retry.baseBackoffMs() < 1 || retry.baseBackoffMs() > 10_000) {
            throw new IllegalStateException("pocketbank.retry.base-backoff-ms must be 1..10000, was: " + retry.baseBackoffMs());
        }
        if (retry.maxBackoffMs() < retry.baseBackoffMs() || retry.maxBackoffMs() > 10_000) {
            throw new IllegalStateException(
                    "pocketbank.retry.max-backoff-ms must be >= base-backoff-ms and <= 10000, was: " + retry.maxBackoffMs());
        }
        if (props.fixture() == null || props.fixture().balanceMinor() < 0 || props.fixture().balanceMinor() > 100_000_000L
                || props.fixture().accounts() < 2 || props.fixture().accounts() > 20) {
            throw new IllegalStateException(
                    "pocketbank.fixture.balance-minor must be 0..100000000 and pocketbank.fixture.accounts 2..20");
        }
        if ("mongo".equals(props.persistence())
                && (props.mongo() == null || isBlank(props.mongo().uri()) || isBlank(props.mongo().database()))) {
            throw new IllegalStateException("pocketbank.persistence=mongo needs pocketbank.mongo.uri and pocketbank.mongo.database");
        }
        LOG.info("effective settings: persistence=" + props.persistence() + " strategy=" + props.transfer().strategy()
                + " isolation=" + props.transfer().isolation() + " lockOrder=" + props.transfer().lockOrder()
                + " lab=" + lab + " maxAttempts=" + retry.maxAttempts()
                + " txTimeoutSeconds=" + props.transactionTimeoutSeconds());
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
`````

## `src/main/java/com/senior/pocketbank/config/PocketBankProperties.java`

`````java
package com.senior.pocketbank.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import com.senior.pocketbank.domain.Isolation;
import com.senior.pocketbank.domain.LockOrder;
import com.senior.pocketbank.domain.Strategy;

/**
 * Typed view of the {@code pocketbank.*} properties. Defaults live in {@code application.properties}; the nested records only
 * describe the shape. Unsafe or unbounded choices are validated in {@link EngineConfig}, not here. Registered by
 * {@code @ConfigurationPropertiesScan} on the application class.
 *
 * @param persistence               {@code jdbc} (default), {@code jpa} or {@code mongo}: which adapter writes transfers
 * @param transactionTimeoutSeconds upper bound of one transfer attempt
 * @param transfer                  default strategy, isolation and lock order of {@code POST /transfers}
 * @param retry                     retry policy for retryable failures
 * @param fixture                   the startup fixture
 * @param lab                       lab switch
 * @param admin                     administration token (empty means admin disabled)
 * @param mongo                     MongoDB connection settings (the password is never a property)
 */
@ConfigurationProperties(prefix = "pocketbank")
public record PocketBankProperties(
        String persistence, int transactionTimeoutSeconds, Transfer transfer, Retry retry, Fixture fixture, Lab lab,
        Admin admin, Mongo mongo) {

    /** Defaults for the production transfer endpoint. */
    public record Transfer(Strategy strategy, Isolation isolation, LockOrder lockOrder) {
    }

    /** At most {@code maxAttempts} attempts; backoff ceiling {@code min(maxBackoffMs, baseBackoffMs * 2^(attempt-1))}. */
    public record Retry(int maxAttempts, long baseBackoffMs, long maxBackoffMs) {
    }

    /** Fixture seeded when the accounts table is empty. */
    public record Fixture(long balanceMinor, int accounts) {
    }

    /** Lab endpoints and unsafe defaults exist only when {@code enabled} is true. */
    public record Lab(boolean enabled) {
    }

    /** Administration token; empty disables the admin endpoints. */
    public record Admin(String token) {

        /** Masks the token so that logging a whole {@link PocketBankProperties} can never leak it. */
        @Override
        public String toString() {
            return "Admin[token=***]";
        }
    }

    /** MongoDB variant: connection URI without password, and the database name. */
    public record Mongo(String uri, String database) {
    }
}
`````

## `src/main/java/com/senior/pocketbank/domain/Account.java`

`````java
package com.senior.pocketbank.domain;

/** An account as stored. All amounts are minor units (paise) of INR. */
public record Account(String id, String holder, String currency, long balanceMinor, long openingMinor, long version) {
}
`````

## `src/main/java/com/senior/pocketbank/domain/AccountRecon.java`

`````java
package com.senior.pocketbank.domain;

/** Reconciliation of one account: expected = opening + credits - debits, ok when it equals the stored balance. */
public record AccountRecon(
        String id, long balanceMinor, long openingMinor, long creditsMinor, long debitsMinor, long expectedMinor, boolean ok) {
}
`````

## `src/main/java/com/senior/pocketbank/domain/FailAt.java`

`````java
package com.senior.pocketbank.domain;

/** Where a lab transfer throws {@link InjectedFailureException}, inside the transaction. */
public enum FailAt {
    NONE,
    AFTER_DEBIT,
    AFTER_CREDIT,
    AFTER_LEDGER
}
`````

## `src/main/java/com/senior/pocketbank/domain/IdempotencyConflictException.java`

`````java
package com.senior.pocketbank.domain;

/** The Idempotency-Key is already bound to a different from/to/amount. */
public class IdempotencyConflictException extends RuntimeException {
    public IdempotencyConflictException(String message) {
        super(message);
    }
}
`````

## `src/main/java/com/senior/pocketbank/domain/InjectedFailureException.java`

`````java
package com.senior.pocketbank.domain;

/** Deliberate lab failure thrown inside a transaction to prove that both legs roll back. Never retried. */
public class InjectedFailureException extends RuntimeException {
    public InjectedFailureException(String message) {
        super(message);
    }
}
`````

## `src/main/java/com/senior/pocketbank/domain/InsufficientFundsException.java`

`````java
package com.senior.pocketbank.domain;

/** The source account cannot cover the amount. Nothing was written. */
public class InsufficientFundsException extends RuntimeException {
    public InsufficientFundsException(String message) {
        super(message);
    }
}
`````

## `src/main/java/com/senior/pocketbank/domain/Isolation.java`

`````java
package com.senior.pocketbank.domain;

/** Transaction isolation requested for one transfer attempt. PostgreSQL has no real READ UNCOMMITTED, so it is not offered. */
public enum Isolation {
    READ_COMMITTED,
    REPEATABLE_READ,
    SERIALIZABLE
}
`````

## `src/main/java/com/senior/pocketbank/domain/LedgerEntry.java`

`````java
package com.senior.pocketbank.domain;

import java.time.Instant;

/** One immutable ledger line; {@code direction} is DEBIT or CREDIT. */
public record LedgerEntry(
        long id, String transferId, String accountId, String direction, long amountMinor, long balanceAfterMinor,
        Instant createdAt) {
}
`````

## `src/main/java/com/senior/pocketbank/domain/LockOrder.java`

`````java
package com.senior.pocketbank.domain;

/** Order in which the two account rows are locked or written. {@link #REQUEST} is lab only (it can deadlock). */
public enum LockOrder {
    /** Smaller account id first, whatever the direction of the transfer. Cannot deadlock between transfers. */
    ID,
    /** Source account first, then target. Opposite-direction transfers can deadlock. */
    REQUEST
}
`````

## `src/main/java/com/senior/pocketbank/domain/Reconciliation.java`

`````java
package com.senior.pocketbank.domain;

import java.util.List;

/** Result of the auditor's check of INV-TOTAL, INV-LEDGER and INV-PAIRED. */
public record Reconciliation(
        boolean ok, long totalBalanceMinor, long totalOpeningMinor, boolean totalOk, long ledgerEntries,
        long unpairedTransfers, List<AccountRecon> accounts) {
}
`````

## `src/main/java/com/senior/pocketbank/domain/RetryableTransferException.java`

`````java
package com.senior.pocketbank.domain;

/**
 * The attempt failed in a way that left nothing committed and that a new attempt may avoid (serialization failure,
 * deadlock victim, stale version, lock timeout, MongoDB transient transaction error). Only this type is retried.
 */
public class RetryableTransferException extends RuntimeException {

    /** Why the attempt must be repeated; the service counts each kind separately. */
    public enum Kind { SERIALIZATION, DEADLOCK, VERSION_CONFLICT, LOCK_TIMEOUT, MONGO_TRANSIENT }

    private final Kind kind;

    public RetryableTransferException(Kind kind, String message, Throwable cause) {
        super(message, cause);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
`````

## `src/main/java/com/senior/pocketbank/domain/Strategy.java`

`````java
package com.senior.pocketbank.domain;

/** How a transfer moves money. See week-03/GENERATION_BRIEF.md section 4 (Strategies). */
public enum Strategy {
    /** Default and correct: guarded single-statement UPDATEs in a fixed lock order. */
    CONDITIONAL_UPDATE,
    /** Row locks first (SELECT ... FOR UPDATE), checks in Java, then plain updates. */
    PESSIMISTIC,
    /** No locks while reading; version-checked writes; a stale version is a retryable conflict. */
    OPTIMISTIC,
    /** Flawed lab baseline: read, decide in Java, write absolute values (lost update). Lab mode only. */
    UNSAFE_READ_MODIFY_WRITE
}
`````

## `src/main/java/com/senior/pocketbank/domain/TransferCommand.java`

`````java
package com.senior.pocketbank.domain;

/** A validated transfer request. {@code idempotencyKey} is 8..64 characters of [A-Za-z0-9_-]. */
public record TransferCommand(String idempotencyKey, String from, String to, long amountMinor) {
}
`````

## `src/main/java/com/senior/pocketbank/domain/TransferOptions.java`

`````java
package com.senior.pocketbank.domain;

/**
 * Per-request knobs. The production endpoint always uses {@link #defaults(Strategy, Isolation, LockOrder)} built from the
 * application properties; only the lab endpoint can set the other fields.
 *
 * @param gapMs         pause between the first and the second write or lock (0..2000), an amplifier for races
 * @param transactional false only for the MongoDB variant (two independent writes, no session)
 */
public record TransferOptions(
        Strategy strategy, Isolation isolation, LockOrder lockOrder, int gapMs, FailAt failAt, boolean transactional) {

    public static TransferOptions defaults(Strategy strategy, Isolation isolation, LockOrder lockOrder) {
        return new TransferOptions(strategy, isolation, lockOrder, 0, FailAt.NONE, true);
    }
}
`````

## `src/main/java/com/senior/pocketbank/domain/TransferResult.java`

`````java
package com.senior.pocketbank.domain;

/**
 * Outcome of a committed (or replayed) transfer. {@code attempts} is filled in by the service (an engine returns 1).
 * {@code isolation} is the label actually used by the engine (MongoDB reports SNAPSHOT).
 */
public record TransferResult(
        String transferId, String from, String to, long amountMinor, long fromBalanceMinor, long toBalanceMinor,
        boolean replayed, int attempts, String isolation) {

    public TransferResult withAttempts(int newAttempts) {
        return new TransferResult(
                transferId, from, to, amountMinor, fromBalanceMinor, toBalanceMinor, replayed, newAttempts, isolation);
    }
}
`````

## `src/main/java/com/senior/pocketbank/domain/UnknownAccountException.java`

`````java
package com.senior.pocketbank.domain;

/** An account id does not exist. */
public class UnknownAccountException extends RuntimeException {
    public UnknownAccountException(String message) {
        super(message);
    }
}
`````

## `src/main/java/com/senior/pocketbank/domain/UnsupportedOptionException.java`

`````java
package com.senior.pocketbank.domain;

/** The active persistence adapter cannot honour a requested option (for example UNSAFE_READ_MODIFY_WRITE on JPA). */
public class UnsupportedOptionException extends RuntimeException {
    public UnsupportedOptionException(String message) {
        super(message);
    }
}
`````

## `src/main/java/com/senior/pocketbank/engine/jdbc/JdbcAuditEngine.java`

`````java
package com.senior.pocketbank.engine.jdbc;

import java.util.List;
import java.util.Optional;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.pocketbank.config.PocketBankProperties;
import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.AccountRecon;
import com.senior.pocketbank.domain.LedgerEntry;
import com.senior.pocketbank.domain.Reconciliation;
import com.senior.pocketbank.port.AuditEngine;

/**
 * Read side for the PostgreSQL tables, shared by the {@code jdbc} and {@code jpa} adapters (same tables, same DataSource).
 * Reads never take row locks.
 *
 * <p>{@link #reconcile()} runs in ONE read-only REPEATABLE READ transaction: PostgreSQL then gives every statement the same
 * snapshot, so the per-account sums, the ledger count and the unpaired-transfer count cannot disagree because a transfer
 * committed in between (at READ COMMITTED each statement would see a different moment and the auditor could report a false
 * mismatch while transfers run).
 */
@Component
@ConditionalOnExpression("!'${pocketbank.persistence:jdbc}'.equalsIgnoreCase('mongo')")
public class JdbcAuditEngine implements AuditEngine {

    private final JdbcClient jdbc;
    private final TransactionTemplate snapshot;

    public JdbcAuditEngine(JdbcClient jdbc, PlatformTransactionManager txManager, PocketBankProperties props) {
        this.jdbc = jdbc;
        this.snapshot = new TransactionTemplate(txManager);
        this.snapshot.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
        this.snapshot.setReadOnly(true);
        this.snapshot.setTimeout(props.transactionTimeoutSeconds());
    }

    @Override
    public List<Account> accounts() {
        return jdbc.sql(JdbcSql.ACCOUNTS_ALL)
                .query((rs, n) -> new Account(
                        rs.getString("id"), rs.getString("holder"), rs.getString("currency"), rs.getLong("balance_minor"),
                        rs.getLong("opening_minor"), rs.getLong("version")))
                .list();
    }

    @Override
    public Optional<Account> account(String id) {
        return jdbc.sql(JdbcSql.ACCOUNT_BY_ID)
                .param("id", id)
                .query((rs, n) -> new Account(
                        rs.getString("id"), rs.getString("holder"), rs.getString("currency"), rs.getLong("balance_minor"),
                        rs.getLong("opening_minor"), rs.getLong("version")))
                .optional();
    }

    @Override
    public List<LedgerEntry> ledger(String accountId, int limit) {
        return jdbc.sql(JdbcSql.LEDGER_OF_ACCOUNT)
                .param("accountId", accountId)
                .param("limit", Integer.valueOf(limit))
                .query((rs, n) -> new LedgerEntry(
                        rs.getLong("id"), rs.getString("transfer_id"), rs.getString("account_id"), rs.getString("direction"),
                        rs.getLong("amount_minor"), rs.getLong("balance_after_minor"),
                        rs.getObject("created_at", java.time.OffsetDateTime.class).toInstant()))
                .list();
    }

    @Override
    public Reconciliation reconcile() {
        return snapshot.execute(status -> {
            List<AccountRecon> accounts = jdbc.sql(JdbcSql.RECON_ACCOUNTS)
                    .query((rs, n) -> {
                        long balance = rs.getLong("balance_minor");
                        long opening = rs.getLong("opening_minor");
                        long credits = rs.getLong("credits");
                        long debits = rs.getLong("debits");
                        long expected = opening + credits - debits;
                        return new AccountRecon(rs.getString("id"), balance, opening, credits, debits, expected, expected == balance);
                    })
                    .list();
            Long ledgerEntries = jdbc.sql(JdbcSql.RECON_LEDGER_COUNT).query(Long.class).single();
            Long unpaired = jdbc.sql(JdbcSql.RECON_UNPAIRED).query(Long.class).single();
            long totalBalance = 0L;
            long totalOpening = 0L;
            boolean accountsOk = true;
            for (AccountRecon account : accounts) {
                totalBalance += account.balanceMinor();
                totalOpening += account.openingMinor();
                accountsOk &= account.ok();
            }
            boolean totalOk = totalBalance == totalOpening;
            long unpairedCount = unpaired == null ? 0L : unpaired;
            boolean ok = totalOk && accountsOk && unpairedCount == 0L;
            return new Reconciliation(
                    ok, totalBalance, totalOpening, totalOk, ledgerEntries == null ? 0L : ledgerEntries, unpairedCount,
                    accounts);
        });
    }
}
`````

## `src/main/java/com/senior/pocketbank/engine/jdbc/JdbcFixtureEngine.java`

`````java
package com.senior.pocketbank.engine.jdbc;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.pocketbank.config.PocketBankProperties;
import com.senior.pocketbank.port.FixtureEngine;

/**
 * Deterministic fixture for the PostgreSQL tables (used by {@code jdbc} and {@code jpa}). {@link #reset} is destructive for THIS
 * schema only: it truncates the ledger and the transfers, upserts ACC-A, ACC-B, ACC-C, ... and deletes accounts beyond the
 * requested count, all in one transaction.
 *
 * <p>Guard: the unqualified TRUNCATE acts on the schema selected by the JDBC URL, and the engine refuses to run unless that
 * schema is one of PocketBank's own ({@code pocketbank} or {@code pocketbank_test}), so a mis-pointed URL cannot wipe another
 * schema. The append-only trigger does not block TRUNCATE (documented limitation: a guard, not an audit-grade control).
 */
@Component
@ConditionalOnExpression("!'${pocketbank.persistence:jdbc}'.equalsIgnoreCase('mongo')")
public class JdbcFixtureEngine implements FixtureEngine {

    private static final Logger LOG = Logger.getLogger(JdbcFixtureEngine.class.getName());

    private final JdbcClient jdbc;
    private final Clock clock;
    private final TransactionTemplate tx;

    public JdbcFixtureEngine(
            JdbcClient jdbc, PlatformTransactionManager txManager, Clock clock, PocketBankProperties props) {
        this.jdbc = jdbc;
        this.clock = clock;
        this.tx = new TransactionTemplate(txManager);
        this.tx.setTimeout(props.transactionTimeoutSeconds());
    }

    @Override
    public boolean isEmpty() {
        Boolean empty = jdbc.sql(JdbcSql.ACCOUNTS_EMPTY).query(Boolean.class).single();
        return empty != null && empty;
    }

    @Override
    public void reset(long balanceMinor, int accounts) {
        if (balanceMinor < 0L || balanceMinor > 100_000_000L || accounts < 2 || accounts > 20) {
            throw new IllegalArgumentException("balanceMinor must be 0..100000000 and accounts 2..20");
        }
        tx.executeWithoutResult(status -> {
            String schema = jdbc.sql(JdbcSql.CURRENT_SCHEMA).query(String.class).single();
            if (!"pocketbank".equals(schema) && !"pocketbank_test".equals(schema)) {
                throw new IllegalStateException("fixture reset refused: the current schema is not a PocketBank schema");
            }
            jdbc.sql(JdbcSql.TRUNCATE_LEDGER_AND_TRANSFERS).update();
            OffsetDateTime now = OffsetDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
            List<String> keep = new ArrayList<>();
            for (int i = 0; i < accounts; i++) {
                String id = accountId(i);
                keep.add(id);
                jdbc.sql(JdbcSql.UPSERT_ACCOUNT)
                        .param("id", id)
                        .param("holder", holder(i))
                        .param("balance", balanceMinor)
                        .param("now", now)
                        .update();
            }
            jdbc.sql(JdbcSql.DELETE_ACCOUNTS_NOT_IN).param("keep", keep).update();
        });
        LOG.info("fixture reset: accounts=" + accounts + " balanceMinor=" + balanceMinor);
    }

    /** ACC-A, ACC-B, ... ACC-T. */
    static String accountId(int index) {
        return "ACC-" + (char) ('A' + index);
    }

    /** "Asha Rao", "Bala Iyer", then "Holder C", "Holder D", ... */
    static String holder(int index) {
        return switch (index) {
            case 0 -> "Asha Rao";
            case 1 -> "Bala Iyer";
            default -> "Holder " + (char) ('A' + index);
        };
    }
}
`````

## `src/main/java/com/senior/pocketbank/engine/jdbc/JdbcSql.java`

`````java
package com.senior.pocketbank.engine.jdbc;

/**
 * Every SQL statement of the JDBC adapters in one place (named parameters, no string concatenation of client values).
 * The only fragment ever assembled at run time is a table name chosen from a fixed whitelist in {@code LabController}.
 *
 * <p>Account ids are ordered with {@code COLLATE "C"} wherever the database sorts them, so the order matches Java's
 * {@code String.compareTo} for the ASCII ids that are allowed: two transactions that sort in different places (SQL versus Java)
 * must still agree on which account comes first, otherwise the ordered-lock rule would not prevent a deadlock.
 */
public final class JdbcSql {

    private JdbcSql() {
    }

    // ---- idempotency ----------------------------------------------------------------------------------------------

    public static final String FIND_TRANSFER_BY_KEY = """
            SELECT id, from_account, to_account, amount_minor
              FROM transfers
             WHERE idempotency_key = :key
            """;

    /** The two ledger lines of a stored transfer: the balances after it, which a replay reports. */
    public static final String LEDGER_BALANCES_OF_TRANSFER = """
            SELECT direction, balance_after_minor
              FROM ledger_entries
             WHERE transfer_id = :transferId
            """;

    // ---- reads inside a transfer -------------------------------------------------------------------------------------

    public static final String ACCOUNT_IDS_EXISTING = "SELECT id FROM accounts WHERE id IN (:a, :b)";

    public static final String ACCOUNT_EXISTS = "SELECT count(*) FROM accounts WHERE id = :id";

    /** PESSIMISTIC, lock order ID: both rows in one ordered statement; the rows are locked in the order returned. */
    public static final String LOCK_BOTH_ORDERED = """
            SELECT id, balance_minor
              FROM accounts
             WHERE id IN (:a, :b)
             ORDER BY id COLLATE "C"
               FOR UPDATE
            """;

    /** PESSIMISTIC, lock order REQUEST: one row per statement. */
    public static final String LOCK_ONE = "SELECT balance_minor FROM accounts WHERE id = :id FOR UPDATE";

    /** OPTIMISTIC: no locks, the version is remembered for the later write. */
    public static final String READ_WITH_VERSION = "SELECT id, balance_minor, version FROM accounts WHERE id IN (:a, :b)";

    /** UNSAFE_READ_MODIFY_WRITE: a plain read with no lock. */
    public static final String READ_BALANCES = "SELECT id, balance_minor FROM accounts WHERE id IN (:a, :b)";

    // ---- money movement --------------------------------------------------------------------------------------------

    /** CONDITIONAL_UPDATE debit: the funds check and the debit are ONE statement under the row lock. 0 rows = not enough money. */
    public static final String DEBIT_GUARDED = """
            UPDATE accounts
               SET balance_minor = balance_minor - :amount, version = version + 1, updated_at = :now
             WHERE id = :id AND balance_minor >= :amount
            RETURNING balance_minor
            """;

    /** Signed relative update (credit with +amount; the debit of PESSIMISTIC with -amount, funds already checked under lock). */
    public static final String ADJUST = """
            UPDATE accounts
               SET balance_minor = balance_minor + :delta, version = version + 1, updated_at = :now
             WHERE id = :id
            RETURNING balance_minor
            """;

    /** OPTIMISTIC write: succeeds only when nobody changed the row since it was read. 0 rows = version conflict. */
    public static final String WRITE_IF_VERSION = """
            UPDATE accounts
               SET balance_minor = :newBalance, version = version + 1, updated_at = :now
             WHERE id = :id AND version = :version
            """;

    /** UNSAFE_READ_MODIFY_WRITE write: an ABSOLUTE value computed from an earlier read (the lost-update flaw). */
    public static final String WRITE_ABSOLUTE = """
            UPDATE accounts
               SET balance_minor = :newBalance, version = version + 1, updated_at = :now
             WHERE id = :id
            """;

    // ---- records of the transfer -----------------------------------------------------------------------------------

    public static final String INSERT_TRANSFER = """
            INSERT INTO transfers (id, idempotency_key, from_account, to_account, amount_minor, created_at)
            VALUES (:id, :key, :from, :to, :amount, :now)
            """;

    public static final String INSERT_LEDGER = """
            INSERT INTO ledger_entries (transfer_id, account_id, direction, amount_minor, balance_after_minor, created_at)
            VALUES (:transferId, :accountId, :direction, :amount, :balanceAfter, :now)
            """;

    // ---- audit reads -------------------------------------------------------------------------------------------------

    public static final String ACCOUNTS_ALL = """
            SELECT id, holder, currency, balance_minor, opening_minor, version
              FROM accounts
             ORDER BY id
            """;

    public static final String ACCOUNT_BY_ID = """
            SELECT id, holder, currency, balance_minor, opening_minor, version
              FROM accounts
             WHERE id = :id
            """;

    public static final String LEDGER_OF_ACCOUNT = """
            SELECT id, transfer_id, account_id, direction, amount_minor, balance_after_minor, created_at
              FROM ledger_entries
             WHERE account_id = :accountId
             ORDER BY id DESC
             LIMIT :limit
            """;

    /** One row per account with its credits and debits; sums are cast so the driver returns bigint. */
    public static final String RECON_ACCOUNTS = """
            SELECT a.id, a.balance_minor, a.opening_minor,
                   CAST(COALESCE(SUM(CASE WHEN l.direction = 'CREDIT' THEN l.amount_minor END), 0) AS bigint) AS credits,
                   CAST(COALESCE(SUM(CASE WHEN l.direction = 'DEBIT' THEN l.amount_minor END), 0) AS bigint) AS debits
              FROM accounts a
              LEFT JOIN ledger_entries l ON l.account_id = a.id
             GROUP BY a.id, a.balance_minor, a.opening_minor
             ORDER BY a.id
            """;

    public static final String RECON_LEDGER_COUNT = "SELECT count(*) FROM ledger_entries";

    /** INV-PAIRED: a transfer is unpaired unless it has exactly one DEBIT and one CREDIT entry, each with the transfer's amount. */
    public static final String RECON_UNPAIRED = """
            SELECT count(*)
              FROM transfers t
             WHERE (SELECT count(*) FROM ledger_entries l
                     WHERE l.transfer_id = t.id AND l.direction = 'DEBIT' AND l.amount_minor = t.amount_minor) <> 1
                OR (SELECT count(*) FROM ledger_entries l
                     WHERE l.transfer_id = t.id AND l.direction = 'CREDIT' AND l.amount_minor = t.amount_minor) <> 1
                OR (SELECT count(*) FROM ledger_entries l WHERE l.transfer_id = t.id) <> 2
            """;

    // ---- fixture -----------------------------------------------------------------------------------------------------

    public static final String CURRENT_SCHEMA = "SELECT current_schema()";

    public static final String ACCOUNTS_EMPTY = "SELECT NOT EXISTS (SELECT 1 FROM accounts)";

    /** Not blocked by the append-only row triggers; allowed for the owner role only. Lists both tables: they reference each other. */
    public static final String TRUNCATE_LEDGER_AND_TRANSFERS = "TRUNCATE TABLE ledger_entries, transfers";

    public static final String UPSERT_ACCOUNT = """
            INSERT INTO accounts (id, holder, currency, balance_minor, opening_minor, version, updated_at)
            VALUES (:id, :holder, 'INR', :balance, :balance, 0, :now)
            ON CONFLICT (id) DO UPDATE
               SET holder = EXCLUDED.holder, balance_minor = EXCLUDED.balance_minor,
                   opening_minor = EXCLUDED.opening_minor, version = 0, updated_at = EXCLUDED.updated_at
            """;

    public static final String DELETE_ACCOUNTS_NOT_IN = "DELETE FROM accounts WHERE id NOT IN (:keep)";
}
`````

## `src/main/java/com/senior/pocketbank/engine/jdbc/JdbcTransferEngine.java`

`````java
package com.senior.pocketbank.engine.jdbc;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.pocketbank.config.PocketBankProperties;
import com.senior.pocketbank.domain.FailAt;
import com.senior.pocketbank.domain.IdempotencyConflictException;
import com.senior.pocketbank.domain.InjectedFailureException;
import com.senior.pocketbank.domain.InsufficientFundsException;
import com.senior.pocketbank.domain.Isolation;
import com.senior.pocketbank.domain.LockOrder;
import com.senior.pocketbank.domain.RetryableTransferException;
import com.senior.pocketbank.domain.Strategy;
import com.senior.pocketbank.domain.TransferCommand;
import com.senior.pocketbank.domain.TransferOptions;
import com.senior.pocketbank.domain.TransferResult;
import com.senior.pocketbank.domain.UnknownAccountException;
import com.senior.pocketbank.port.TransferEngine;

/**
 * The primary write path: plain SQL through {@link JdbcClient} inside a {@link TransactionTemplate}. {@link #transfer} performs
 * exactly ONE attempt in ONE transaction at the requested isolation level; retry lives in {@code TransferService}.
 *
 * <p>Inside the transaction: idempotency pre-check, money movement per {@link Strategy} and {@link LockOrder}, the
 * {@code transfers} row, the two ledger lines (DEBIT first), the {@code failAt} hooks. Anything thrown rolls back every leg.
 *
 * <p>The idempotency race: two requests with the same key can both pass the pre-check. The loser fails on the unique
 * constraint when it inserts the {@code transfers} row. PostgreSQL has aborted that transaction by then, so the violation is
 * caught OUTSIDE the template and the key is re-read in a NEW short transaction, which yields the winner's result (replay) or
 * an {@link IdempotencyConflictException}; it is never an error.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "jdbc", matchIfMissing = true)
public class JdbcTransferEngine implements TransferEngine {

    /** Name given explicitly to the unique constraint in schema.sql. */
    static final String IDEMPOTENCY_CONSTRAINT = "transfers_idempotency_key_key";

    private static final String INJECTED_MESSAGE = "injected failure; all legs rolled back";

    private final JdbcClient jdbc;
    private final Clock clock;
    /** One template per isolation level, all over the single transaction manager (check C-05). */
    private final Map<Isolation, TransactionTemplate> templates = new EnumMap<>(Isolation.class);

    public JdbcTransferEngine(
            JdbcClient jdbc, PlatformTransactionManager txManager, Clock clock, PocketBankProperties props) {
        this.jdbc = jdbc;
        this.clock = clock;
        for (Isolation isolation : Isolation.values()) {
            TransactionTemplate template = new TransactionTemplate(txManager);
            template.setIsolationLevel(level(isolation));
            template.setTimeout(props.transactionTimeoutSeconds());
            templates.put(isolation, template);
        }
    }

    @Override
    public TransferResult transfer(TransferCommand command, TransferOptions options) {
        TransactionTemplate template = templates.get(options.isolation());
        try {
            return template.execute(status -> attempt(command, options));
        } catch (RuntimeException e) {
            if (e instanceof RetryableTransferException) {
                throw e;
            }
            if (SqlStates.isUniqueViolation(e, IDEMPOTENCY_CONSTRAINT)) {
                return replayAfterRace(command, options, e);
            }
            if (e instanceof InsufficientFundsException) {
                // A concurrent duplicate of the same key may have committed between our pre-check and our guarded debit, which
                // then matched 0 rows. Such a request must end as a replay, never as an error for a transfer that committed.
                return replayOrRethrow(command, options, e);
            }
            Optional<RetryableTransferException.Kind> kind = SqlStates.classify(e);
            if (kind.isPresent()) {
                // Nothing was committed (also true for a commit-time 40001): a new attempt may succeed.
                throw new RetryableTransferException(kind.get(), "transfer attempt failed: " + kind.get(), e);
            }
            // 57014 (statement timeout), connection failures and everything else are left to ApiExceptionHandler.
            throw e;
        }
    }

    @Override
    public String name() {
        return "jdbc";
    }

    @Override
    public Set<Strategy> supportedStrategies() {
        return EnumSet.allOf(Strategy.class);
    }

    @Override
    public boolean supportsNonTransactional() {
        return false;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // one attempt
    // ---------------------------------------------------------------------------------------------------------------

    private TransferResult attempt(TransferCommand cmd, TransferOptions opt) {
        Optional<TransferResult> replay = findReplay(cmd, opt);
        if (replay.isPresent()) {
            return replay.get();
        }
        OffsetDateTime now = OffsetDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
        Balances after = switch (opt.strategy()) {
            case CONDITIONAL_UPDATE -> conditionalUpdate(cmd, opt, now);
            case PESSIMISTIC -> pessimistic(cmd, opt, now);
            case OPTIMISTIC -> optimistic(cmd, opt, now);
            case UNSAFE_READ_MODIFY_WRITE -> unsafeReadModifyWrite(cmd, opt, now);
        };
        UUID transferId = UUID.randomUUID();
        jdbc.sql(JdbcSql.INSERT_TRANSFER)
                .param("id", transferId)
                .param("key", cmd.idempotencyKey())
                .param("from", cmd.from())
                .param("to", cmd.to())
                .param("amount", cmd.amountMinor())
                .param("now", now)
                .update();
        insertLedger(transferId, cmd.from(), "DEBIT", cmd.amountMinor(), after.from(), now);
        insertLedger(transferId, cmd.to(), "CREDIT", cmd.amountMinor(), after.to(), now);
        failIf(opt, FailAt.AFTER_LEDGER);
        return new TransferResult(
                transferId.toString(), cmd.from(), cmd.to(), cmd.amountMinor(), after.from(), after.to(), false, 1,
                opt.isolation().name());
    }

    /** Correct default: the funds check and the debit are one guarded UPDATE; credit is a plain relative UPDATE. */
    private Balances conditionalUpdate(TransferCommand cmd, TransferOptions opt, OffsetDateTime now) {
        requireBothExist(cmd);
        boolean debitFirst = debitFirst(cmd, opt);
        long fromBalance = 0L;
        long toBalance = 0L;
        for (int step = 0; step < 2; step++) {
            boolean debitStep = (step == 0) == debitFirst;
            if (debitStep) {
                fromBalance = debitGuarded(cmd, now);
                failIf(opt, FailAt.AFTER_DEBIT);
            } else {
                toBalance = adjust(cmd.to(), cmd.amountMinor(), now);
                failIf(opt, FailAt.AFTER_CREDIT);
            }
            if (step == 0) {
                pause(opt.gapMs());
            }
        }
        return new Balances(fromBalance, toBalance);
    }

    /** Row locks first, funds checked in Java under the locks, then plain relative updates. */
    private Balances pessimistic(TransferCommand cmd, TransferOptions opt, OffsetDateTime now) {
        long fromBalance;
        long toBalance;
        if (opt.lockOrder() == LockOrder.ID) {
            // One ordered statement: the rows are locked in ascending id order whatever the direction.
            List<Row> rows = jdbc.sql(JdbcSql.LOCK_BOTH_ORDERED)
                    .param("a", cmd.from())
                    .param("b", cmd.to())
                    .query((rs, n) -> new Row(rs.getString("id"), rs.getLong("balance_minor")))
                    .list();
            fromBalance = balanceOf(rows, cmd.from());
            toBalance = balanceOf(rows, cmd.to());
        } else {
            // Lab only: request order, with the optional gap between the two lock statements (opposite directions deadlock).
            fromBalance = lockOne(cmd.from());
            pause(opt.gapMs());
            toBalance = lockOne(cmd.to());
        }
        if (fromBalance < cmd.amountMinor()) {
            throw new InsufficientFundsException("insufficient funds in " + cmd.from());
        }
        boolean debitFirst = debitFirst(cmd, opt);
        long newFrom = 0L;
        long newTo = 0L;
        for (int step = 0; step < 2; step++) {
            boolean debitStep = (step == 0) == debitFirst;
            if (debitStep) {
                newFrom = adjust(cmd.from(), -cmd.amountMinor(), now);
                failIf(opt, FailAt.AFTER_DEBIT);
            } else {
                newTo = adjust(cmd.to(), cmd.amountMinor(), now);
                failIf(opt, FailAt.AFTER_CREDIT);
            }
            if (step == 0 && opt.lockOrder() == LockOrder.ID) {
                pause(opt.gapMs());
            }
        }
        return new Balances(newFrom, newTo);
    }

    /** No locks while reading; each write is guarded by the version that was read. A stale version is retryable. */
    private Balances optimistic(TransferCommand cmd, TransferOptions opt, OffsetDateTime now) {
        List<VersionedRow> rows = jdbc.sql(JdbcSql.READ_WITH_VERSION)
                .param("a", cmd.from())
                .param("b", cmd.to())
                .query((rs, n) -> new VersionedRow(rs.getString("id"), rs.getLong("balance_minor"), rs.getLong("version")))
                .list();
        VersionedRow from = versioned(rows, cmd.from());
        VersionedRow to = versioned(rows, cmd.to());
        if (from.balance() < cmd.amountMinor()) {
            throw new InsufficientFundsException("insufficient funds in " + cmd.from());
        }
        long newFrom = from.balance() - cmd.amountMinor();
        long newTo = to.balance() + cmd.amountMinor();
        boolean debitFirst = debitFirst(cmd, opt);
        for (int step = 0; step < 2; step++) {
            boolean debitStep = (step == 0) == debitFirst;
            if (debitStep) {
                writeIfVersion(from.id(), newFrom, from.version(), now);
                failIf(opt, FailAt.AFTER_DEBIT);
            } else {
                writeIfVersion(to.id(), newTo, to.version(), now);
                failIf(opt, FailAt.AFTER_CREDIT);
            }
            if (step == 0) {
                pause(opt.gapMs());
            }
        }
        return new Balances(newFrom, newTo);
    }

    /**
     * FLAWED lab baseline: read both balances with no lock, decide in Java, optionally wait (the gap widens the race window
     * between the read and the writes), then write ABSOLUTE values. At READ COMMITTED a concurrent transfer's effect is lost
     * (money is created or destroyed); at REPEATABLE READ and SERIALIZABLE PostgreSQL aborts the second writer with 40001.
     */
    private Balances unsafeReadModifyWrite(TransferCommand cmd, TransferOptions opt, OffsetDateTime now) {
        List<Row> rows = jdbc.sql(JdbcSql.READ_BALANCES)
                .param("a", cmd.from())
                .param("b", cmd.to())
                .query((rs, n) -> new Row(rs.getString("id"), rs.getLong("balance_minor")))
                .list();
        long fromBalance = balanceOf(rows, cmd.from());
        long toBalance = balanceOf(rows, cmd.to());
        if (fromBalance < cmd.amountMinor()) {
            throw new InsufficientFundsException("insufficient funds in " + cmd.from());
        }
        pause(opt.gapMs());
        long newFrom = fromBalance - cmd.amountMinor();
        long newTo = toBalance + cmd.amountMinor();
        boolean debitFirst = debitFirst(cmd, opt);
        for (int step = 0; step < 2; step++) {
            boolean debitStep = (step == 0) == debitFirst;
            if (debitStep) {
                writeAbsolute(cmd.from(), newFrom, now);
                failIf(opt, FailAt.AFTER_DEBIT);
            } else {
                writeAbsolute(cmd.to(), newTo, now);
                failIf(opt, FailAt.AFTER_CREDIT);
            }
        }
        return new Balances(newFrom, newTo);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // statements
    // ---------------------------------------------------------------------------------------------------------------

    /** Guarded debit: 0 rows means either the account is missing or the money is not there; the second write never runs. */
    private long debitGuarded(TransferCommand cmd, OffsetDateTime now) {
        Optional<Long> balance = jdbc.sql(JdbcSql.DEBIT_GUARDED)
                .param("amount", cmd.amountMinor())
                .param("now", now)
                .param("id", cmd.from())
                .query(Long.class)
                .optional();
        if (balance.isPresent()) {
            return balance.get();
        }
        if (!accountExists(cmd.from())) {
            throw new UnknownAccountException("unknown account: " + cmd.from());
        }
        throw new InsufficientFundsException("insufficient funds in " + cmd.from());
    }

    /** Relative update by a signed delta; returns the new balance. */
    private long adjust(String accountId, long delta, OffsetDateTime now) {
        Optional<Long> balance = jdbc.sql(JdbcSql.ADJUST)
                .param("delta", delta)
                .param("now", now)
                .param("id", accountId)
                .query(Long.class)
                .optional();
        return balance.orElseThrow(() -> new UnknownAccountException("unknown account: " + accountId));
    }

    private long lockOne(String accountId) {
        Optional<Long> balance = jdbc.sql(JdbcSql.LOCK_ONE).param("id", accountId).query(Long.class).optional();
        return balance.orElseThrow(() -> new UnknownAccountException("unknown account: " + accountId));
    }

    private void writeIfVersion(String accountId, long newBalance, long version, OffsetDateTime now) {
        int rows = jdbc.sql(JdbcSql.WRITE_IF_VERSION)
                .param("newBalance", newBalance)
                .param("now", now)
                .param("id", accountId)
                .param("version", version)
                .update();
        if (rows != 1) {
            // The caller returns immediately: the second write must never run after a 0-row first write.
            throw new RetryableTransferException(
                    RetryableTransferException.Kind.VERSION_CONFLICT, "account " + accountId + " changed since it was read", null);
        }
    }

    private void writeAbsolute(String accountId, long newBalance, OffsetDateTime now) {
        int rows = jdbc.sql(JdbcSql.WRITE_ABSOLUTE)
                .param("newBalance", newBalance)
                .param("now", now)
                .param("id", accountId)
                .update();
        if (rows != 1) {
            throw new UnknownAccountException("unknown account: " + accountId);
        }
    }

    private void insertLedger(
            UUID transferId, String accountId, String direction, long amount, long balanceAfter, OffsetDateTime now) {
        jdbc.sql(JdbcSql.INSERT_LEDGER)
                .param("transferId", transferId)
                .param("accountId", accountId)
                .param("direction", direction)
                .param("amount", amount)
                .param("balanceAfter", balanceAfter)
                .param("now", now)
                .update();
    }

    private void requireBothExist(TransferCommand cmd) {
        List<String> existing = jdbc.sql(JdbcSql.ACCOUNT_IDS_EXISTING)
                .param("a", cmd.from())
                .param("b", cmd.to())
                .query(String.class)
                .list();
        if (!existing.contains(cmd.from())) {
            throw new UnknownAccountException("unknown account: " + cmd.from());
        }
        if (!existing.contains(cmd.to())) {
            throw new UnknownAccountException("unknown account: " + cmd.to());
        }
    }

    private boolean accountExists(String accountId) {
        Long count = jdbc.sql(JdbcSql.ACCOUNT_EXISTS).param("id", accountId).query(Long.class).single();
        return count != null && count > 0L;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // idempotency
    // ---------------------------------------------------------------------------------------------------------------

    /** Returns the stored result for a known key with the same from/to/amount; throws for the same key with other values. */
    private Optional<TransferResult> findReplay(TransferCommand cmd, TransferOptions opt) {
        Optional<StoredTransfer> found = jdbc.sql(JdbcSql.FIND_TRANSFER_BY_KEY)
                .param("key", cmd.idempotencyKey())
                .query((rs, n) -> new StoredTransfer(
                        rs.getObject("id", UUID.class), rs.getString("from_account"), rs.getString("to_account"),
                        rs.getLong("amount_minor")))
                .optional();
        if (found.isEmpty()) {
            return Optional.empty();
        }
        StoredTransfer stored = found.get();
        if (!stored.from().equals(cmd.from()) || !stored.to().equals(cmd.to()) || stored.amount() != cmd.amountMinor()) {
            throw new IdempotencyConflictException("the Idempotency-Key was already used with a different from, to or amount");
        }
        List<BalanceLine> lines = jdbc.sql(JdbcSql.LEDGER_BALANCES_OF_TRANSFER)
                .param("transferId", stored.id())
                .query((rs, n) -> new BalanceLine(rs.getString("direction"), rs.getLong("balance_after_minor")))
                .list();
        Long fromBalance = null;
        Long toBalance = null;
        for (BalanceLine line : lines) {
            if ("DEBIT".equals(line.direction())) {
                fromBalance = line.balance();
            } else if ("CREDIT".equals(line.direction())) {
                toBalance = line.balance();
            }
        }
        if (fromBalance == null || toBalance == null) {
            throw new IllegalStateException("stored transfer " + stored.id() + " has no complete ledger pair");
        }
        return Optional.of(new TransferResult(
                stored.id().toString(), stored.from(), stored.to(), stored.amount(), fromBalance, toBalance, true, 1,
                opt.isolation().name()));
    }

    /** The losing side of an idempotency race: re-read the key in a fresh transaction (the failed one is aborted). */
    private TransferResult replayAfterRace(TransferCommand cmd, TransferOptions opt, RuntimeException original) {
        TransferResult result = lookupReplayFresh(cmd, opt);
        if (result == null) {
            throw new IllegalStateException("unique violation on the idempotency key but no stored transfer was found", original);
        }
        return result;
    }

    /**
     * Business failure of the guarded statements (insufficient funds): re-read the key in a fresh transaction. A stored result
     * means a concurrent duplicate committed first and is returned as a replay; an {@link IdempotencyConflictException}
     * propagates; otherwise the original exception is rethrown (a failing lookup is attached as suppressed, never masks it).
     */
    private TransferResult replayOrRethrow(TransferCommand cmd, TransferOptions opt, RuntimeException original) {
        TransferResult known;
        try {
            known = lookupReplayFresh(cmd, opt);
        } catch (IdempotencyConflictException conflict) {
            throw conflict;
        } catch (RuntimeException lookupFailure) {
            original.addSuppressed(lookupFailure);
            throw original;
        }
        if (known != null) {
            return known;
        }
        throw original;
    }

    /** The replay lookup in a NEW short READ_COMMITTED transaction (the failed one is aborted); null when the key is unknown. */
    private TransferResult lookupReplayFresh(TransferCommand cmd, TransferOptions opt) {
        TransactionTemplate fresh = templates.get(Isolation.READ_COMMITTED);
        return fresh.execute(status -> findReplay(cmd, opt).orElse(null));
    }

    // ---------------------------------------------------------------------------------------------------------------
    // helpers
    // ---------------------------------------------------------------------------------------------------------------

    /** LockOrder.ID: the smaller id first (byte order, same as COLLATE "C"); REQUEST: the source first. */
    private static boolean debitFirst(TransferCommand cmd, TransferOptions opt) {
        return opt.lockOrder() == LockOrder.REQUEST || cmd.from().compareTo(cmd.to()) < 0;
    }

    private static void failIf(TransferOptions opt, FailAt point) {
        if (opt.failAt() == point) {
            throw new InjectedFailureException(INJECTED_MESSAGE);
        }
    }

    /** Lab gap: holds the row locks already taken (and the connection) on purpose. */
    private static void pause(int gapMs) {
        if (gapMs <= 0) {
            return;
        }
        try {
            Thread.sleep(gapMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted during the lab gap", e);
        }
    }

    private static long balanceOf(List<Row> rows, String accountId) {
        for (Row row : rows) {
            if (row.id().equals(accountId)) {
                return row.balance();
            }
        }
        throw new UnknownAccountException("unknown account: " + accountId);
    }

    private static VersionedRow versioned(List<VersionedRow> rows, String accountId) {
        for (VersionedRow row : rows) {
            if (row.id().equals(accountId)) {
                return row;
            }
        }
        throw new UnknownAccountException("unknown account: " + accountId);
    }

    private static int level(Isolation isolation) {
        return switch (isolation) {
            case READ_COMMITTED -> TransactionDefinition.ISOLATION_READ_COMMITTED;
            case REPEATABLE_READ -> TransactionDefinition.ISOLATION_REPEATABLE_READ;
            case SERIALIZABLE -> TransactionDefinition.ISOLATION_SERIALIZABLE;
        };
    }

    private record Balances(long from, long to) {
    }

    private record Row(String id, long balance) {
    }

    private record VersionedRow(String id, long balance, long version) {
    }

    private record StoredTransfer(UUID id, String from, String to, long amount) {
    }

    private record BalanceLine(String direction, long balance) {
    }
}
`````

## `src/main/java/com/senior/pocketbank/engine/jdbc/SqlStates.java`

`````java
package com.senior.pocketbank.engine.jdbc;

import java.sql.SQLException;
import java.util.Optional;

import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.CannotSerializeTransactionException;
import org.springframework.dao.DeadlockLoserDataAccessException;
import org.springframework.dao.DuplicateKeyException;

import com.senior.pocketbank.domain.RetryableTransferException;

/**
 * Pure static helpers that read PostgreSQL SQLSTATE codes from an exception's cause chain. Spring's exception translation does
 * not cover every PostgreSQL code (and wraps commit-time failures differently), so the SQLSTATE of the underlying
 * {@link SQLException} is the primary signal and Spring's own exception types are only the fallback (check C-06).
 *
 * <ul>
 *   <li>40001 serialization_failure, 40P01 deadlock_detected, 55P03 lock_not_available: retryable, nothing committed;</li>
 *   <li>57014 query_canceled: statement timeout (not retried; mapped to 504 by the exception handler);</li>
 *   <li>23505 unique_violation: for example the idempotency key.</li>
 * </ul>
 * The helpers take hand-made {@link SQLException} objects, so tests can call them without a database.
 */
public final class SqlStates {

    /** Guard against cyclic cause chains. */
    private static final int MAX_DEPTH = 32;

    private SqlStates() {
    }

    /** Maps a retryable SQLSTATE found anywhere in the cause chain (or, failing that, a Spring exception type) to a kind. */
    public static Optional<RetryableTransferException.Kind> classify(Throwable t) {
        int depth = 0;
        for (Throwable c = t; c != null && depth < MAX_DEPTH; c = c.getCause(), depth++) {
            if (c instanceof SQLException sql) {
                RetryableTransferException.Kind kind = fromState(sql.getSQLState());
                if (kind != null) {
                    return Optional.of(kind);
                }
            }
        }
        depth = 0;
        for (Throwable c = t; c != null && depth < MAX_DEPTH; c = c.getCause(), depth++) {
            if (c instanceof CannotSerializeTransactionException) {
                return Optional.of(RetryableTransferException.Kind.SERIALIZATION);
            }
            if (c instanceof DeadlockLoserDataAccessException) {
                return Optional.of(RetryableTransferException.Kind.DEADLOCK);
            }
            if (c instanceof CannotAcquireLockException) {
                return Optional.of(RetryableTransferException.Kind.LOCK_TIMEOUT);
            }
        }
        return Optional.empty();
    }

    /** True when a SQLSTATE 57014 (query_canceled, for example statement_timeout) appears in the cause chain. */
    public static boolean isCancelled(Throwable t) {
        return hasState(t, "57014");
    }

    /**
     * True for a unique violation (23505) in the cause chain. With a non-null {@code constraintFragment} the server message
     * must also contain it (for example {@code transfers_idempotency_key_key}); {@code null} accepts any unique violation.
     */
    public static boolean isUniqueViolation(Throwable t, String constraintFragment) {
        int depth = 0;
        for (Throwable c = t; c != null && depth < MAX_DEPTH; c = c.getCause(), depth++) {
            if (c instanceof SQLException sql && "23505".equals(sql.getSQLState())
                    && (constraintFragment == null || contains(sql.getMessage(), constraintFragment))) {
                return true;
            }
        }
        // Fallback: Spring already translated it and the SQLSTATE is not reachable (unlikely); match on the messages instead.
        depth = 0;
        for (Throwable c = t; c != null && depth < MAX_DEPTH; c = c.getCause(), depth++) {
            if (c instanceof DuplicateKeyException
                    && (constraintFragment == null || contains(c.getMessage(), constraintFragment))) {
                return true;
            }
        }
        return false;
    }

    private static RetryableTransferException.Kind fromState(String state) {
        if (state == null) {
            return null;
        }
        return switch (state) {
            case "40001" -> RetryableTransferException.Kind.SERIALIZATION;
            case "40P01" -> RetryableTransferException.Kind.DEADLOCK;
            case "55P03" -> RetryableTransferException.Kind.LOCK_TIMEOUT;
            default -> null;
        };
    }

    private static boolean hasState(Throwable t, String state) {
        int depth = 0;
        for (Throwable c = t; c != null && depth < MAX_DEPTH; c = c.getCause(), depth++) {
            if (c instanceof SQLException sql && state.equals(sql.getSQLState())) {
                return true;
            }
        }
        return false;
    }

    private static boolean contains(String message, String fragment) {
        return message != null && message.contains(fragment);
    }
}
`````

## `src/main/java/com/senior/pocketbank/engine/jpa/AccountEntity.java`

`````java
package com.senior.pocketbank.engine.jpa;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * JPA mapping of the {@code accounts} table, used only by {@link JpaTransferEngine}. The id is assigned by the application
 * (for example {@code ACC-A}). {@code version} is the optimistic-locking column: Hibernate adds {@code AND version = ?} to its
 * UPDATE and raises an optimistic-lock failure when no row matches. The class is a plain holder (package-private fields,
 * field access); it exists but is unused when {@code pocketbank.persistence} is {@code jdbc} or {@code mongo}.
 */
@Entity
@Table(name = "accounts")
public class AccountEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    String id;

    @Column(name = "holder", nullable = false)
    String holder;

    @Column(name = "currency", nullable = false)
    String currency;

    @Column(name = "balance_minor", nullable = false)
    long balanceMinor;

    @Column(name = "opening_minor", nullable = false)
    long openingMinor;

    @Version
    @Column(name = "version", nullable = false)
    long version;

    @Column(name = "updated_at", nullable = false)
    Instant updatedAt;

    /** Required by JPA. */
    protected AccountEntity() {
    }

    public String getId() {
        return id;
    }

    public long getBalanceMinor() {
        return balanceMinor;
    }

    public long getVersion() {
        return version;
    }
}
`````

## `src/main/java/com/senior/pocketbank/engine/jpa/JpaTransferEngine.java`

`````java
package com.senior.pocketbank.engine.jpa;

import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.senior.pocketbank.domain.FailAt;
import com.senior.pocketbank.domain.IdempotencyConflictException;
import com.senior.pocketbank.domain.InjectedFailureException;
import com.senior.pocketbank.domain.InsufficientFundsException;
import com.senior.pocketbank.domain.Isolation;
import com.senior.pocketbank.domain.LockOrder;
import com.senior.pocketbank.domain.RetryableTransferException;
import com.senior.pocketbank.domain.Strategy;
import com.senior.pocketbank.domain.TransferCommand;
import com.senior.pocketbank.domain.TransferOptions;
import com.senior.pocketbank.domain.TransferResult;
import com.senior.pocketbank.domain.UnknownAccountException;
import com.senior.pocketbank.domain.UnsupportedOptionException;
import com.senior.pocketbank.engine.jdbc.SqlStates;
import com.senior.pocketbank.port.TransferEngine;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Comparison adapter: the same transfer contract as the JDBC engine, written with a plain {@link EntityManager} (no Spring
 * Data repositories). One call performs exactly one attempt in one transaction; retries belong to the service.
 *
 * <p>Strategies: {@code CONDITIONAL_UPDATE} uses a native guarded UPDATE ... RETURNING (no entity is loaded), {@code PESSIMISTIC}
 * uses {@code em.find(..., PESSIMISTIC_WRITE)} per account in lock order, {@code OPTIMISTIC} loads both entities without a
 * lock and lets Hibernate's {@code @Version} check fail the flush. {@code UNSAFE_READ_MODIFY_WRITE} and non-transactional
 * mode are refused before anything is written.
 *
 * <p>Hooks: {@code failAt} fires immediately after the physical write it names. With lock order ID the credit leg can run
 * before the debit leg, in which case AFTER_DEBIT fires after both legs; every variant still rolls back completely.
 *
 * <p>Idempotency: a pre-check in a short read-only transaction replays or rejects a known key. A concurrent insert of the
 * same key ends in a unique violation (SQLSTATE 23505) inside the transaction; that is handled OUTSIDE it, by re-reading
 * in a NEW transaction (the failed one is rolled back and cannot be used).
 *
 * <p>Several APIs are UNVERIFIED on Spring Boot 4 / Hibernate 7: UPDATE ... RETURNING through {@code getResultList()},
 * binding of {@code Instant} in native queries, and the exact exception types raised by a stale-version flush.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "jpa")
public class JpaTransferEngine implements TransferEngine {

    private static final String UNIQUE_VIOLATION = "23505";
    private static final int MAX_CAUSE_DEPTH = 16;

    // The guard (balance_minor >= :a) and the debit are ONE statement: no window between the check and the write.
    private static final String SQL_DEBIT =
            "UPDATE accounts SET balance_minor = balance_minor - :a, version = version + 1, updated_at = :now "
                    + "WHERE id = :id AND balance_minor >= :a RETURNING balance_minor";
    private static final String SQL_CREDIT =
            "UPDATE accounts SET balance_minor = balance_minor + :a, version = version + 1, updated_at = :now "
                    + "WHERE id = :id RETURNING balance_minor";
    private static final String SQL_EXISTS = "SELECT count(*) FROM accounts WHERE id = :id";
    private static final String SQL_EXISTING_IDS = "SELECT id FROM accounts WHERE id IN (:first, :second)";

    private final Clock clock;
    private final Map<Isolation, TransactionTemplate> templates = new EnumMap<>(Isolation.class);
    private final TransactionTemplate readTemplate;

    @PersistenceContext
    private EntityManager em;

    public JpaTransferEngine(
            PlatformTransactionManager transactionManager,
            Clock clock,
            @Value("${pocketbank.transaction-timeout-seconds:5}") int timeoutSeconds) {
        this.clock = clock;
        for (Isolation isolation : Isolation.values()) {
            TransactionTemplate template = new TransactionTemplate(transactionManager);
            template.setIsolationLevel(level(isolation));
            template.setTimeout(timeoutSeconds);
            templates.put(isolation, template);
        }
        TransactionTemplate read = new TransactionTemplate(transactionManager);
        read.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        read.setReadOnly(true);
        read.setTimeout(timeoutSeconds);
        this.readTemplate = read;
    }

    @Override
    public String name() {
        return "jpa";
    }

    @Override
    public Set<Strategy> supportedStrategies() {
        return Set.of(Strategy.CONDITIONAL_UPDATE, Strategy.PESSIMISTIC, Strategy.OPTIMISTIC);
    }

    @Override
    public boolean supportsNonTransactional() {
        return false;
    }

    @Override
    public TransferResult transfer(TransferCommand command, TransferOptions options) {
        // Refuse unsupported options first: nothing may be written (or even read) for them.
        if (!options.transactional()) {
            throw new UnsupportedOptionException("the jpa adapter cannot run without a transaction");
        }
        if (options.strategy() == Strategy.UNSAFE_READ_MODIFY_WRITE) {
            throw new UnsupportedOptionException("strategy UNSAFE_READ_MODIFY_WRITE is not supported by the jpa adapter");
        }
        try {
            TransferResult known = replayOrConflict(command, options);
            if (known != null) {
                return known;
            }
            return templates.get(options.isolation()).execute(status -> attempt(command, options));
        } catch (RuntimeException e) {
            if (hasSqlState(e, UNIQUE_VIOLATION) || e instanceof InsufficientFundsException) {
                // A concurrent request with the same key committed first (its insert collided, or its debit made our guarded
                // debit match 0 rows): its transaction is visible now, so the loser must end as a replay, not as an error.
                TransferResult known = replayAfterFailure(command, options, e);
                if (known != null) {
                    return known;
                }
            }
            throw translate(e);
        }
    }

    /**
     * Re-reads the key in a NEW read transaction after a failed attempt. Returns the replay, or null when the key is unknown
     * (the caller then rethrows the original failure). An idempotency conflict propagates; any other lookup failure is attached
     * to the original exception as suppressed and never masks it.
     */
    private TransferResult replayAfterFailure(TransferCommand cmd, TransferOptions opts, RuntimeException original) {
        try {
            return replayOrConflict(cmd, opts);
        } catch (IdempotencyConflictException conflict) {
            throw conflict;
        } catch (RuntimeException lookupFailure) {
            original.addSuppressed(lookupFailure);
            return null;
        }
    }

    // ------------------------------------------------------------------ one attempt, inside the transaction

    private TransferResult attempt(TransferCommand cmd, TransferOptions opts) {
        Instant now = clock.instant();
        long[] balances = switch (opts.strategy()) {
            case CONDITIONAL_UPDATE -> conditionalUpdate(cmd, opts, now);
            case PESSIMISTIC -> pessimistic(cmd, opts, now);
            case OPTIMISTIC -> optimistic(cmd, opts, now);
            case UNSAFE_READ_MODIFY_WRITE ->
                    throw new UnsupportedOptionException("strategy UNSAFE_READ_MODIFY_WRITE is not supported by the jpa adapter");
        };
        long fromBalance = balances[0];
        long toBalance = balances[1];

        UUID transferId = UUID.randomUUID();
        em.persist(new TransferEntity(transferId, cmd.idempotencyKey(), cmd.from(), cmd.to(), cmd.amountMinor(), now));
        // The ledger id is IDENTITY (inserted at persist time), so the parent row must reach the database first.
        em.flush();
        em.persist(new LedgerEntryEntity(transferId, cmd.from(), "DEBIT", cmd.amountMinor(), fromBalance, now));
        em.persist(new LedgerEntryEntity(transferId, cmd.to(), "CREDIT", cmd.amountMinor(), toBalance, now));
        em.flush();
        failIf(opts, FailAt.AFTER_LEDGER);

        return new TransferResult(
                transferId.toString(), cmd.from(), cmd.to(), cmd.amountMinor(), fromBalance, toBalance, false, 1,
                opts.isolation().name());
    }

    /** Guarded native UPDATEs in lock order; the row locks are taken by the UPDATE statements themselves. */
    private long[] conditionalUpdate(TransferCommand cmd, TransferOptions opts, Instant now) {
        // Same validation order as the JDBC adapter: both accounts must exist before any write.
        requireBothExist(cmd);
        boolean debitFirst = firstId(cmd, opts).equals(cmd.from());
        long fromBalance = 0;
        long toBalance = 0;
        for (int step = 0; step < 2; step++) {
            if (step == 1) {
                gap(opts);
            }
            boolean debitLeg = (step == 0) == debitFirst;
            if (debitLeg) {
                fromBalance = debit(cmd.from(), cmd.amountMinor(), now);
                failIf(opts, FailAt.AFTER_DEBIT);
            } else {
                toBalance = credit(cmd.to(), cmd.amountMinor(), now);
                failIf(opts, FailAt.AFTER_CREDIT);
            }
        }
        return new long[] {fromBalance, toBalance};
    }

    /** Row locks first (one find per account, in lock order), funds check in Java, then Hibernate writes both rows. */
    private long[] pessimistic(TransferCommand cmd, TransferOptions opts, Instant now) {
        String first = firstId(cmd, opts);
        String second = first.equals(cmd.from()) ? cmd.to() : cmd.from();
        boolean requestOrder = opts.lockOrder() == LockOrder.REQUEST;
        AccountEntity firstRow = lockedAccount(first);
        if (requestOrder) {
            // Lab only: the gap sits BETWEEN the two lock acquisitions (opposite directions then deadlock), as in the JDBC adapter.
            gap(opts);
        }
        AccountEntity secondRow = lockedAccount(second);
        AccountEntity from = first.equals(cmd.from()) ? firstRow : secondRow;
        AccountEntity to = first.equals(cmd.from()) ? secondRow : firstRow;
        // Lock order ID: both rows are locked in id order with no gap between the locks; the gap is taken after the locks,
        // between the two writes (same placement as the JDBC adapter), so the locks are held while the lab waits.
        return applyEntities(cmd, opts, now, from, to, first.equals(cmd.from()), !requestOrder);
    }

    /** No lock while reading; a concurrent change makes the version predicate of Hibernate's UPDATE match 0 rows. */
    private long[] optimistic(TransferCommand cmd, TransferOptions opts, Instant now) {
        String first = firstId(cmd, opts);
        String second = first.equals(cmd.from()) ? cmd.to() : cmd.from();
        AccountEntity firstRow = plainAccount(first);
        AccountEntity secondRow = plainAccount(second);
        AccountEntity from = first.equals(cmd.from()) ? firstRow : secondRow;
        AccountEntity to = first.equals(cmd.from()) ? secondRow : firstRow;
        return applyEntities(cmd, opts, now, from, to, first.equals(cmd.from()), true);
    }

    /**
     * Shared by PESSIMISTIC and OPTIMISTIC: funds check, then mutate and flush the two entities in lock order. For the
     * optimistic strategy the flush is where a stale version surfaces (OptimisticLockException); for the pessimistic one it
     * only writes rows this transaction already holds locks on. {@code gapBetweenWrites} is false only for the pessimistic
     * strategy with lock order REQUEST, whose gap was already taken between the two lock acquisitions.
     */
    private long[] applyEntities(
            TransferCommand cmd, TransferOptions opts, Instant now, AccountEntity from, AccountEntity to,
            boolean debitFirst, boolean gapBetweenWrites) {
        if (from.balanceMinor < cmd.amountMinor()) {
            throw new InsufficientFundsException("insufficient funds in " + from.id);
        }
        for (int step = 0; step < 2; step++) {
            if (step == 1 && gapBetweenWrites) {
                gap(opts);
            }
            boolean debitLeg = (step == 0) == debitFirst;
            if (debitLeg) {
                from.balanceMinor -= cmd.amountMinor();
                from.updatedAt = now;
                em.flush();
                failIf(opts, FailAt.AFTER_DEBIT);
            } else {
                to.balanceMinor += cmd.amountMinor();
                to.updatedAt = now;
                em.flush();
                failIf(opts, FailAt.AFTER_CREDIT);
            }
        }
        return new long[] {from.balanceMinor, to.balanceMinor};
    }

    // ------------------------------------------------------------------ statements

    private long debit(String accountId, long amount, Instant now) {
        List<?> rows = em.createNativeQuery(SQL_DEBIT)
                .setParameter("a", amount)
                .setParameter("now", now)
                .setParameter("id", accountId)
                .getResultList();
        if (rows.isEmpty()) {
            // 0 rows: either the account is missing or the guard failed. Nothing has been written by this statement and the
            // caller never runs the second write after this exception.
            if (accountExists(accountId)) {
                throw new InsufficientFundsException("insufficient funds in " + accountId);
            }
            throw new UnknownAccountException("unknown account " + accountId);
        }
        return ((Number) rows.get(0)).longValue();
    }

    private long credit(String accountId, long amount, Instant now) {
        List<?> rows = em.createNativeQuery(SQL_CREDIT)
                .setParameter("a", amount)
                .setParameter("now", now)
                .setParameter("id", accountId)
                .getResultList();
        if (rows.isEmpty()) {
            throw new UnknownAccountException("unknown account " + accountId);
        }
        return ((Number) rows.get(0)).longValue();
    }

    private void requireBothExist(TransferCommand cmd) {
        List<?> existing = em.createNativeQuery(SQL_EXISTING_IDS)
                .setParameter("first", cmd.from())
                .setParameter("second", cmd.to())
                .getResultList();
        if (!existing.contains(cmd.from())) {
            throw new UnknownAccountException("unknown account " + cmd.from());
        }
        if (!existing.contains(cmd.to())) {
            throw new UnknownAccountException("unknown account " + cmd.to());
        }
    }

    private boolean accountExists(String accountId) {
        Object count = em.createNativeQuery(SQL_EXISTS).setParameter("id", accountId).getSingleResult();
        return ((Number) count).longValue() > 0;
    }

    private AccountEntity lockedAccount(String accountId) {
        AccountEntity row = em.find(AccountEntity.class, accountId, LockModeType.PESSIMISTIC_WRITE);
        if (row == null) {
            throw new UnknownAccountException("unknown account " + accountId);
        }
        return row;
    }

    private AccountEntity plainAccount(String accountId) {
        AccountEntity row = em.find(AccountEntity.class, accountId);
        if (row == null) {
            throw new UnknownAccountException("unknown account " + accountId);
        }
        return row;
    }

    // ------------------------------------------------------------------ idempotency

    /** Returns the stored result as a replay, throws on a key bound to other parameters, or returns null for a new key. */
    private TransferResult replayOrConflict(TransferCommand cmd, TransferOptions opts) {
        Optional<Stored> stored = readTemplate.execute(status -> findStored(cmd.idempotencyKey()));
        if (stored == null || stored.isEmpty()) {
            return null;
        }
        Stored s = stored.get();
        if (!s.from().equals(cmd.from()) || !s.to().equals(cmd.to()) || s.amountMinor() != cmd.amountMinor()) {
            throw new IdempotencyConflictException("the idempotency key was already used with different parameters");
        }
        return new TransferResult(
                s.transferId(), s.from(), s.to(), s.amountMinor(), s.fromBalanceMinor(), s.toBalanceMinor(), true, 1,
                opts.isolation().name());
    }

    private Optional<Stored> findStored(String idempotencyKey) {
        List<TransferEntity> rows = em.createQuery(
                        "select t from TransferEntity t where t.idempotencyKey = :k", TransferEntity.class)
                .setParameter("k", idempotencyKey)
                .getResultList();
        if (rows.isEmpty()) {
            return Optional.empty();
        }
        TransferEntity t = rows.get(0);
        List<LedgerEntryEntity> entries = em.createQuery(
                        "select l from LedgerEntryEntity l where l.transferId = :id", LedgerEntryEntity.class)
                .setParameter("id", t.id)
                .getResultList();
        long fromBalance = 0;
        long toBalance = 0;
        for (LedgerEntryEntity entry : entries) {
            if ("DEBIT".equals(entry.direction)) {
                fromBalance = entry.balanceAfterMinor;
            } else {
                toBalance = entry.balanceAfterMinor;
            }
        }
        return Optional.of(new Stored(
                t.id.toString(), t.fromAccount, t.toAccount, t.amountMinor, fromBalance, toBalance));
    }

    private record Stored(
            String transferId, String from, String to, long amountMinor, long fromBalanceMinor, long toBalanceMinor) {
    }

    // ------------------------------------------------------------------ helpers

    private static String firstId(TransferCommand cmd, TransferOptions opts) {
        if (opts.lockOrder() == LockOrder.REQUEST) {
            return cmd.from();
        }
        // LockOrder.ID: the smaller id first whatever the direction, so two opposite transfers cannot wait for each other.
        return cmd.from().compareTo(cmd.to()) <= 0 ? cmd.from() : cmd.to();
    }

    private static void failIf(TransferOptions opts, FailAt point) {
        if (opts.failAt() == point) {
            throw new InjectedFailureException("injected failure " + point);
        }
    }

    /** Lab amplifier: sleeps while holding whatever the transaction holds so far (connection, and row locks). */
    private static void gap(TransferOptions opts) {
        if (opts.gapMs() <= 0) {
            return;
        }
        try {
            Thread.sleep(opts.gapMs());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted during the lab gap", e);
        }
    }

    private static int level(Isolation isolation) {
        return switch (isolation) {
            case READ_COMMITTED -> TransactionDefinition.ISOLATION_READ_COMMITTED;
            case REPEATABLE_READ -> TransactionDefinition.ISOLATION_REPEATABLE_READ;
            case SERIALIZABLE -> TransactionDefinition.ISOLATION_SERIALIZABLE;
        };
    }

    /**
     * Maps what escaped the transaction. Business exceptions pass through; database serialization, deadlock and lock timeout
     * go through {@link SqlStates#classify(Throwable)}; a stale version becomes VERSION_CONFLICT. The messages never carry SQL
     * text; the original exception stays as the cause for server-side logging.
     */
    private static RuntimeException translate(RuntimeException e) {
        if (e instanceof UnknownAccountException
                || e instanceof InsufficientFundsException
                || e instanceof IdempotencyConflictException
                || e instanceof InjectedFailureException
                || e instanceof UnsupportedOptionException
                || e instanceof RetryableTransferException) {
            return e;
        }
        Optional<RetryableTransferException.Kind> kind = SqlStates.classify(e);
        if (kind.isPresent()) {
            return new RetryableTransferException(kind.get(), "retryable database failure: " + kind.get(), e);
        }
        if (isOptimisticFailure(e)) {
            return new RetryableTransferException(
                    RetryableTransferException.Kind.VERSION_CONFLICT, "stale account version", e);
        }
        return e;
    }

    /**
     * True when the cause chain holds a stale-version failure: the jakarta OptimisticLockException (possibly inside a
     * RollbackException), Spring's translated ObjectOptimisticLockingFailureException, or Hibernate's own stale-state
     * exceptions (matched by simple name so that this class does not depend on Hibernate internals; UNVERIFIED for Hibernate 7).
     */
    private static boolean isOptimisticFailure(Throwable error) {
        int depth = 0;
        for (Throwable c = error; c != null && depth < MAX_CAUSE_DEPTH; c = c.getCause(), depth++) {
            if (c instanceof OptimisticLockException || c instanceof OptimisticLockingFailureException) {
                return true;
            }
            String simple = c.getClass().getSimpleName();
            if (simple.equals("StaleObjectStateException") || simple.equals("StaleStateException")) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasSqlState(Throwable error, String state) {
        int depth = 0;
        for (Throwable c = error; c != null && depth < MAX_CAUSE_DEPTH; c = c.getCause(), depth++) {
            if (c instanceof SQLException sql && state.equals(sql.getSQLState())) {
                return true;
            }
        }
        return false;
    }
}
`````

## `src/main/java/com/senior/pocketbank/engine/jpa/LedgerEntryEntity.java`

`````java
package com.senior.pocketbank.engine.jpa;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * JPA mapping of the {@code ledger_entries} table. The id is a {@code bigserial}, so the strategy is IDENTITY: Hibernate
 * inserts the row at {@code persist} time (not at flush), which is why the engine flushes the parent {@code transfers} row
 * BEFORE persisting a ledger entry. Rows are only ever inserted (a database trigger rejects UPDATE and DELETE).
 */
@Entity
@Table(name = "ledger_entries")
public class LedgerEntryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    Long id;

    @Column(name = "transfer_id", nullable = false, updatable = false)
    UUID transferId;

    @Column(name = "account_id", nullable = false, updatable = false)
    String accountId;

    @Column(name = "direction", nullable = false, updatable = false)
    String direction;

    @Column(name = "amount_minor", nullable = false, updatable = false)
    long amountMinor;

    @Column(name = "balance_after_minor", nullable = false, updatable = false)
    long balanceAfterMinor;

    @Column(name = "created_at", nullable = false, updatable = false)
    Instant createdAt;

    /** Required by JPA. */
    protected LedgerEntryEntity() {
    }

    LedgerEntryEntity(
            UUID transferId, String accountId, String direction, long amountMinor, long balanceAfterMinor, Instant createdAt) {
        this.transferId = transferId;
        this.accountId = accountId;
        this.direction = direction;
        this.amountMinor = amountMinor;
        this.balanceAfterMinor = balanceAfterMinor;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }
}
`````

## `src/main/java/com/senior/pocketbank/engine/jpa/TransferEntity.java`

`````java
package com.senior.pocketbank.engine.jpa;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * JPA mapping of the {@code transfers} table. The id is a UUID generated by the engine; {@code idempotency_key} carries the
 * UNIQUE constraint that makes one key move money at most once (INV-ONCE). Rows are only ever inserted.
 */
@Entity
@Table(name = "transfers")
public class TransferEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    UUID id;

    @Column(name = "idempotency_key", nullable = false, updatable = false)
    String idempotencyKey;

    @Column(name = "from_account", nullable = false, updatable = false)
    String fromAccount;

    @Column(name = "to_account", nullable = false, updatable = false)
    String toAccount;

    @Column(name = "amount_minor", nullable = false, updatable = false)
    long amountMinor;

    @Column(name = "created_at", nullable = false, updatable = false)
    Instant createdAt;

    /** Required by JPA. */
    protected TransferEntity() {
    }

    TransferEntity(UUID id, String idempotencyKey, String fromAccount, String toAccount, long amountMinor, Instant createdAt) {
        this.id = id;
        this.idempotencyKey = idempotencyKey;
        this.fromAccount = fromAccount;
        this.toAccount = toAccount;
        this.amountMinor = amountMinor;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }
}
`````

## `src/main/java/com/senior/pocketbank/engine/mongo/MongoAuditEngine.java`

`````java
package com.senior.pocketbank.engine.mongo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mongodb.ReadConcern;
import com.mongodb.TransactionOptions;
import com.mongodb.client.ClientSession;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.Sorts;
import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.AccountRecon;
import com.senior.pocketbank.domain.LedgerEntry;
import com.senior.pocketbank.domain.Reconciliation;
import com.senior.pocketbank.port.AuditEngine;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Read side for the MongoDB variant (UNVERIFIED, never run). Plain reads take no locks. {@link #reconcile()} computes the same
 * checks and the same result shape as the SQL version, but in Java over the collections, because MongoDB has no cross-collection
 * constraint to lean on: INV-TOTAL (sum of balances equals sum of opening balances), INV-LEDGER (per account opening + credits
 * - debits equals the balance) and INV-PAIRED (every transfer has exactly one DEBIT and one CREDIT of its amount; a ledger
 * entry whose transfer does not exist also counts as unpaired). The reads run in one read-only snapshot transaction so that a
 * concurrent transfer cannot make a correct state look broken.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "mongo")
public class MongoAuditEngine implements AuditEngine {

    private static final Logger LOG = LoggerFactory.getLogger(MongoAuditEngine.class);

    private final MongoClient client;
    private final MongoCollection<Document> accounts;
    private final MongoCollection<Document> transfers;
    private final MongoCollection<Document> ledger;

    public MongoAuditEngine(MongoClient client, MongoDatabase database) {
        this.client = client;
        this.accounts = database.getCollection(MongoDocs.ACCOUNTS);
        this.transfers = database.getCollection(MongoDocs.TRANSFERS);
        this.ledger = database.getCollection(MongoDocs.LEDGER);
    }

    @Override
    public List<Account> accounts() {
        List<Document> docs = accounts.find().sort(Sorts.ascending("_id")).into(new ArrayList<>());
        List<Account> result = new ArrayList<>(docs.size());
        for (Document doc : docs) {
            result.add(MongoDocs.toAccount(doc));
        }
        return result;
    }

    @Override
    public Optional<Account> account(String id) {
        Document doc = accounts.find(Filters.eq("_id", id)).first();
        return doc == null ? Optional.empty() : Optional.of(MongoDocs.toAccount(doc));
    }

    @Override
    public List<LedgerEntry> ledger(String accountId, int limit) {
        // The compound index (accountId, _id desc) serves this query without a sort stage.
        List<Document> docs = ledger.find(Filters.eq("accountId", accountId))
                .sort(Sorts.descending("_id"))
                .limit(limit)
                .into(new ArrayList<>());
        List<LedgerEntry> result = new ArrayList<>(docs.size());
        for (Document doc : docs) {
            result.add(MongoDocs.toLedgerEntry(doc));
        }
        return result;
    }

    @Override
    public Reconciliation reconcile() {
        try (ClientSession session = client.startSession()) {
            boolean finished = false;
            try {
                session.startTransaction(TransactionOptions.builder().readConcern(ReadConcern.SNAPSHOT).build());
                Reconciliation result = reconcileIn(session);
                session.commitTransaction();
                finished = true;
                return result;
            } finally {
                if (!finished) {
                    abortQuietly(session);
                }
            }
        }
    }

    private Reconciliation reconcileIn(ClientSession session) {
        List<Document> accountDocs = accounts.find(session).sort(Sorts.ascending("_id")).into(new ArrayList<>());

        // Ledger pass: per-account credit/debit sums and per-transfer counts, streamed (no full copy in memory).
        Map<String, long[]> perAccount = new HashMap<>();   // [credits, debits]
        Map<String, long[]> perTransfer = new HashMap<>();  // [debitCount, creditCount, debitAmount, creditAmount]
        long ledgerEntries = 0;
        try (MongoCursor<Document> cursor = ledger.find(session)
                .projection(Projections.include("transferId", "accountId", "direction", "amountMinor"))
                .iterator()) {
            while (cursor.hasNext()) {
                Document entry = cursor.next();
                ledgerEntries++;
                boolean debit = "DEBIT".equals(entry.getString("direction"));
                long amount = MongoDocs.num(entry, "amountMinor");
                long[] sums = perAccount.computeIfAbsent(entry.getString("accountId"), k -> new long[2]);
                sums[debit ? 1 : 0] += amount;
                long[] pair = perTransfer.computeIfAbsent(entry.getString("transferId"), k -> new long[4]);
                pair[debit ? 0 : 1]++;
                pair[debit ? 2 : 3] += amount;
            }
        }

        // Transfer pass: INV-PAIRED. Entries are removed from the map as their transfer is matched; what is left over
        // belongs to a transfer that does not exist.
        long unpaired = 0;
        try (MongoCursor<Document> cursor = transfers.find(session)
                .projection(Projections.include("amountMinor"))
                .iterator()) {
            while (cursor.hasNext()) {
                Document transfer = cursor.next();
                long amount = MongoDocs.num(transfer, "amountMinor");
                long[] pair = perTransfer.remove(transfer.getString("_id"));
                boolean paired = pair != null && pair[0] == 1 && pair[1] == 1 && pair[2] == amount && pair[3] == amount;
                if (!paired) {
                    unpaired++;
                }
            }
        }
        unpaired += perTransfer.size();

        List<AccountRecon> recon = new ArrayList<>(accountDocs.size());
        long totalBalance = 0;
        long totalOpening = 0;
        boolean allAccountsOk = true;
        for (Document doc : accountDocs) {
            String id = doc.getString("_id");
            long balance = MongoDocs.num(doc, "balanceMinor");
            long opening = MongoDocs.num(doc, "openingMinor");
            long[] sums = perAccount.getOrDefault(id, new long[2]);
            long expected = opening + sums[0] - sums[1];
            boolean ok = expected == balance;
            allAccountsOk &= ok && balance >= 0; // balance >= 0 is INV-NONNEG
            totalBalance += balance;
            totalOpening += opening;
            recon.add(new AccountRecon(id, balance, opening, sums[0], sums[1], expected, ok));
        }
        boolean totalOk = totalBalance == totalOpening;
        return new Reconciliation(
                totalOk && unpaired == 0 && allAccountsOk, totalBalance, totalOpening, totalOk, ledgerEntries, unpaired, recon);
    }

    private static void abortQuietly(ClientSession session) {
        try {
            if (session.hasActiveTransaction()) {
                session.abortTransaction();
            }
        } catch (RuntimeException e) {
            LOG.debug("abortTransaction failed: {}", e.getClass().getSimpleName());
        }
    }
}
`````

## `src/main/java/com/senior/pocketbank/engine/mongo/MongoConfig.java`

`````java
package com.senior.pocketbank.engine.mongo;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.MongoCredential;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;
import org.bson.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MongoDB wiring, active only when {@code pocketbank.persistence=mongo}. The whole MongoDB variant is UNVERIFIED (never run).
 *
 * <p>Credentials: {@code pocketbank.mongo.uri} names the user but carries NO password; the password comes from the
 * environment variable {@code PB_MONGO_ROOT_PASSWORD} and is attached through {@link MongoCredential}; the user name is read
 * from the URI user-info and the authentication database from {@code pocketbank.mongo.auth-source} (default {@code admin}).
 * Neither the URI nor the
 * password is ever logged, and error messages here do not repeat them. The application uses the root user of the lab
 * container (known limitation 17: a dedicated least-privilege role would be the production choice).
 *
 * <p>Startup also creates the indexes the engines rely on (idempotent {@code createIndex}): the UNIQUE index on
 * {@code transfers.idempotencyKey} is the MongoDB equivalent of the PostgreSQL constraint behind INV-ONCE. Startup therefore
 * fails fast (server selection timeout 3 s) when MongoDB is unreachable.
 */
@Configuration
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "mongo")
public class MongoConfig {

    @Bean(destroyMethod = "close")
    public MongoClient mongoClient(
            @Value("${pocketbank.mongo.uri}") String uri,
            @Value("${pocketbank.mongo.auth-source:admin}") String authSource,
            @Value("${PB_MONGO_ROOT_PASSWORD:}") String password) {
        if (password == null || password.isEmpty()) {
            throw new IllegalStateException(
                    "pocketbank.persistence=mongo needs the environment variable PB_MONGO_ROOT_PASSWORD (it is empty)");
        }
        if (authSource == null || authSource.isBlank()) {
            throw new IllegalStateException("pocketbank.mongo.auth-source must not be blank");
        }
        // The user name comes from the standard java.net.URI user-info (no dependence on how the driver parses a user-only
        // URI), the authentication database from its own property. Failure messages never repeat the URI.
        String rawUserInfo;
        String user;
        try {
            URI parsed = URI.create(uri);
            rawUserInfo = parsed.getRawUserInfo();
            user = parsed.getUserInfo();
        } catch (IllegalArgumentException e) {
            // Deliberately not chained: the parser's message quotes the URI.
            throw new IllegalStateException("pocketbank.mongo.uri is not a valid MongoDB connection string");
        }
        if (user == null || user.isBlank()) {
            throw new IllegalStateException("pocketbank.mongo.uri must name the user (without a password)");
        }
        if (rawUserInfo.indexOf(':') >= 0) {
            throw new IllegalStateException("pocketbank.mongo.uri must not contain a password; use PB_MONGO_ROOT_PASSWORD");
        }
        ConnectionString connectionString;
        try {
            connectionString = new ConnectionString(withoutUserInfo(uri));
        } catch (IllegalArgumentException e) {
            // Deliberately not chained: the parser's message can quote parts of the URI.
            throw new IllegalStateException("pocketbank.mongo.uri is not a valid MongoDB connection string");
        }

        MongoClientSettings settings = MongoClientSettings.builder()
                .applyConnectionString(connectionString)
                .credential(MongoCredential.createCredential(user, authSource, password.toCharArray()))
                .applyToClusterSettings(cluster -> cluster.serverSelectionTimeout(3000, TimeUnit.MILLISECONDS))
                .build();
        return MongoClients.create(settings);
    }

    /**
     * Removes the {@code user@} part from the authority of a connection string by plain string manipulation, so the driver's
     * parser never sees a user name (the credential is attached explicitly instead). A URI without user-info is returned as is.
     */
    static String withoutUserInfo(String uri) {
        int schemeEnd = uri.indexOf("://");
        if (schemeEnd < 0) {
            return uri;
        }
        int authorityStart = schemeEnd + 3;
        int authorityEnd = uri.length();
        for (int i = authorityStart; i < uri.length(); i++) {
            char c = uri.charAt(i);
            if (c == '/' || c == '?' || c == '#') {
                authorityEnd = i;
                break;
            }
        }
        int at = uri.lastIndexOf('@', authorityEnd - 1);
        if (at < authorityStart) {
            return uri;
        }
        return uri.substring(0, authorityStart) + uri.substring(at + 1);
    }

    @Bean
    public MongoDatabase mongoDatabase(
            MongoClient client, @Value("${pocketbank.mongo.database:pocketbank}") String databaseName) {
        MongoDatabase database = client.getDatabase(databaseName);
        initialise(database);
        return database;
    }

    /** Creates collections, indexes and the ledger counter if they are missing; safe to run on every start. */
    static void initialise(MongoDatabase database) {
        List<String> existing = database.listCollectionNames().into(new ArrayList<>());
        for (String name : List.of(MongoDocs.ACCOUNTS, MongoDocs.TRANSFERS, MongoDocs.LEDGER, MongoDocs.COUNTERS)) {
            if (!existing.contains(name)) {
                database.createCollection(name);
            }
        }
        database.getCollection(MongoDocs.TRANSFERS)
                .createIndex(Indexes.ascending("idempotencyKey"), new IndexOptions().unique(true));
        MongoCollection<Document> ledger = database.getCollection(MongoDocs.LEDGER);
        ledger.createIndex(Indexes.compoundIndex(Indexes.ascending("accountId"), Indexes.descending("_id")));
        ledger.createIndex(Indexes.ascending("transferId"));
        seedLedgerCounter(database);
    }

    /** The counter document must exist before transactions run, so that no transaction has to insert it concurrently. */
    static void seedLedgerCounter(MongoDatabase database) {
        database.getCollection(MongoDocs.COUNTERS).updateOne(
                Filters.eq("_id", MongoDocs.LEDGER_COUNTER_ID),
                Updates.setOnInsert("seq", 0L),
                new UpdateOptions().upsert(true));
    }
}
`````

## `src/main/java/com/senior/pocketbank/engine/mongo/MongoDocs.java`

`````java
package com.senior.pocketbank.engine.mongo;

import java.time.Instant;
import java.util.Date;

import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.LedgerEntry;
import org.bson.Document;

/**
 * Collection names, the ledger counter id and the document-to-record mapping shared by the three MongoDB engines. Money is
 * always stored as a BSON int64 (a Java {@code long}); reads go through {@link #num} so a value that some tool stored as int32
 * still reads correctly.
 */
final class MongoDocs {

    static final String ACCOUNTS = "accounts";
    static final String TRANSFERS = "transfers";
    static final String LEDGER = "ledger_entries";
    static final String COUNTERS = "counters";

    /** Id of the single counter document that hands out ledger entry ids. */
    static final String LEDGER_COUNTER_ID = "ledger";

    private MongoDocs() {
    }

    static long num(Document doc, String field) {
        Object value = doc.get(field);
        if (value instanceof Number number) {
            return number.longValue();
        }
        throw new IllegalStateException("document field " + field + " is not a number");
    }

    static Account toAccount(Document doc) {
        return new Account(
                doc.getString("_id"),
                doc.getString("holder"),
                doc.getString("currency"),
                num(doc, "balanceMinor"),
                num(doc, "openingMinor"),
                num(doc, "version"));
    }

    static LedgerEntry toLedgerEntry(Document doc) {
        Date created = doc.getDate("createdAt");
        return new LedgerEntry(
                num(doc, "_id"),
                doc.getString("transferId"),
                doc.getString("accountId"),
                doc.getString("direction"),
                num(doc, "amountMinor"),
                num(doc, "balanceAfterMinor"),
                created == null ? Instant.EPOCH : created.toInstant());
    }
}
`````

## `src/main/java/com/senior/pocketbank/engine/mongo/MongoFixtureEngine.java`

`````java
package com.senior.pocketbank.engine.mongo;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import com.senior.pocketbank.port.FixtureEngine;
import org.bson.Document;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Deterministic fixture for the MongoDB variant (UNVERIFIED, never run). The reset deletes every document of
 * {@code transfers}, {@code ledger_entries} and {@code counters} of THIS database (indexes stay), re-seeds the ledger counter,
 * upserts {@code ACC-A}, {@code ACC-B}, {@code ACC-C}, ... with the given balance as balance and opening balance (version 0)
 * and removes every account beyond the requested count. It is not atomic (three independent deletes); the admin endpoint is
 * guarded and meant for an idle system.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "mongo")
public class MongoFixtureEngine implements FixtureEngine {

    private final MongoDatabase database;
    private final Clock clock;
    private final MongoCollection<Document> accounts;
    private final MongoCollection<Document> transfers;
    private final MongoCollection<Document> ledger;
    private final MongoCollection<Document> counters;

    public MongoFixtureEngine(MongoDatabase database, Clock clock) {
        this.database = database;
        this.clock = clock;
        this.accounts = database.getCollection(MongoDocs.ACCOUNTS);
        this.transfers = database.getCollection(MongoDocs.TRANSFERS);
        this.ledger = database.getCollection(MongoDocs.LEDGER);
        this.counters = database.getCollection(MongoDocs.COUNTERS);
    }

    @Override
    public boolean isEmpty() {
        return accounts.find().first() == null;
    }

    @Override
    public void reset(long balanceMinor, int accountCount) {
        // Ledger first, then transfers: the reverse of the order in which a transfer writes them.
        ledger.deleteMany(new Document());
        transfers.deleteMany(new Document());
        counters.deleteMany(new Document());
        MongoConfig.seedLedgerCounter(database);

        Date now = Date.from(clock.instant());
        List<String> keep = new ArrayList<>();
        for (int i = 0; i < accountCount; i++) {
            char letter = (char) ('A' + i);
            String id = "ACC-" + letter;
            keep.add(id);
            Document doc = new Document("_id", id)
                    .append("holder", holder(i, letter))
                    .append("currency", "INR")
                    .append("balanceMinor", balanceMinor)
                    .append("openingMinor", balanceMinor)
                    .append("version", 0L)
                    .append("updatedAt", now);
            accounts.replaceOne(Filters.eq("_id", id), doc, new ReplaceOptions().upsert(true));
        }
        accounts.deleteMany(Filters.nin("_id", keep));
    }

    private static String holder(int index, char letter) {
        if (index == 0) {
            return "Asha Rao";
        }
        if (index == 1) {
            return "Bala Iyer";
        }
        return "Holder " + letter;
    }
}
`````

## `src/main/java/com/senior/pocketbank/engine/mongo/MongoTransferEngine.java`

`````java
package com.senior.pocketbank.engine.mongo;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import com.mongodb.MongoException;
import com.mongodb.MongoExecutionTimeoutException;
import com.mongodb.MongoSocketException;
import com.mongodb.MongoTimeoutException;
import com.mongodb.ReadConcern;
import com.mongodb.TransactionOptions;
import com.mongodb.WriteConcern;
import com.mongodb.client.ClientSession;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.Updates;
import com.mongodb.client.result.UpdateResult;
import com.senior.pocketbank.domain.FailAt;
import com.senior.pocketbank.domain.IdempotencyConflictException;
import com.senior.pocketbank.domain.InjectedFailureException;
import com.senior.pocketbank.domain.InsufficientFundsException;
import com.senior.pocketbank.domain.RetryableTransferException;
import com.senior.pocketbank.domain.Strategy;
import com.senior.pocketbank.domain.TransferCommand;
import com.senior.pocketbank.domain.TransferOptions;
import com.senior.pocketbank.domain.TransferResult;
import com.senior.pocketbank.domain.UnknownAccountException;
import com.senior.pocketbank.domain.UnsupportedOptionException;
import com.senior.pocketbank.port.TransferEngine;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Document-database variant of the transfer write path (mongodb-driver-sync only). The whole MongoDB variant is UNVERIFIED:
 * it was written against the driver API from memory and never run.
 *
 * <p><b>Transactional mode</b> (the default): one {@link ClientSession} transaction with read concern SNAPSHOT and write
 * concern MAJORITY (needs a replica set). The driver's {@code withTransaction} helper is deliberately NOT used because its
 * internal retry would hide the retries the service counts; an attempt that hits a transient error is aborted and reported as
 * {@code RetryableTransferException(MONGO_TRANSIENT)}. MongoDB has no row locks and no isolation choice per transaction here:
 * {@code isolation} and {@code lockOrder} of the request are ignored (the two updates always run in account id order, which
 * keeps the write order stable) and the result reports isolation SNAPSHOT. Conflicts are detected by the server as
 * WriteConflict (code 112) and surface as a transient error. An UnknownTransactionCommitResult is also mapped to a retry:
 * the retry begins with the idempotency pre-check, which replays the transfer if the first commit did in fact succeed.
 *
 * <p>The ledger id comes from the {@code counters} collection ({@code $inc} inside the transaction). That makes one counter
 * document a global hot spot: concurrent transfers conflict on it and retry. The increment is the last write of a transaction
 * to keep the conflict window short; the limitation is real and is part of the lesson.
 *
 * <p><b>Non-transactional mode</b> ({@code options.transactional() == false}, CONDITIONAL_UPDATE only): no session, every
 * write is independent and durable on its own. The transfer document is inserted first (so the unique idempotency key still
 * guards concurrent duplicates), then debit, credit, ledger entries. A {@code failAt} thrown between the writes leaves the
 * earlier writes in place: with AFTER_DEBIT the debit stays and the credit never happens, and the reconciliation reports
 * INV-TOTAL, INV-LEDGER and INV-PAIRED as broken. That partial failure is the lab demonstration. Business failures detected
 * before any account write (unknown account, insufficient funds) leave nothing behind (the transfer document is removed).
 * The result reports isolation NONE.
 *
 * <p>PESSIMISTIC and UNSAFE_READ_MODIFY_WRITE are refused with {@link UnsupportedOptionException} before anything is written.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "mongo")
public class MongoTransferEngine implements TransferEngine {

    private static final Logger LOG = LoggerFactory.getLogger(MongoTransferEngine.class);

    private static final int DUPLICATE_KEY = 11000;
    private static final int WRITE_CONFLICT = 112;

    private static final FindOneAndUpdateOptions RETURN_AFTER =
            new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER);

    private final MongoClient client;
    private final Clock clock;
    private final TransactionOptions transactionOptions;
    private final MongoCollection<Document> accounts;
    private final MongoCollection<Document> transfers;
    private final MongoCollection<Document> ledger;
    private final MongoCollection<Document> counters;

    public MongoTransferEngine(
            MongoClient client,
            MongoDatabase database,
            Clock clock,
            @Value("${pocketbank.transaction-timeout-seconds:5}") int timeoutSeconds) {
        this.client = client;
        this.clock = clock;
        this.accounts = database.getCollection(MongoDocs.ACCOUNTS);
        this.transfers = database.getCollection(MongoDocs.TRANSFERS);
        this.ledger = database.getCollection(MongoDocs.LEDGER);
        this.counters = database.getCollection(MongoDocs.COUNTERS);
        this.transactionOptions = TransactionOptions.builder()
                .readConcern(ReadConcern.SNAPSHOT)
                .writeConcern(WriteConcern.MAJORITY)
                .maxCommitTime(timeoutSeconds * 1000L, TimeUnit.MILLISECONDS)
                .build();
    }

    @Override
    public String name() {
        return "mongo";
    }

    @Override
    public Set<Strategy> supportedStrategies() {
        return Set.of(Strategy.CONDITIONAL_UPDATE, Strategy.OPTIMISTIC);
    }

    @Override
    public boolean supportsNonTransactional() {
        return true;
    }

    @Override
    public TransferResult transfer(TransferCommand command, TransferOptions options) {
        if (options.strategy() != Strategy.CONDITIONAL_UPDATE && options.strategy() != Strategy.OPTIMISTIC) {
            throw new UnsupportedOptionException("strategy " + options.strategy() + " is not supported by the mongo adapter");
        }
        if (!options.transactional() && options.strategy() != Strategy.CONDITIONAL_UPDATE) {
            throw new UnsupportedOptionException("the non-transactional mongo mode supports only CONDITIONAL_UPDATE");
        }
        try {
            TransferResult known = replayOrConflict(command, options);
            if (known != null) {
                return known;
            }
            return options.transactional() ? transactional(command, options) : nonTransactional(command, options);
        } catch (RuntimeException e) {
            if (isDuplicateKey(e) || e instanceof InsufficientFundsException) {
                // Same key committed concurrently (our insert collided, or its debit made our guarded debit match nothing):
                // re-read OUTSIDE the failed transaction (the session is closed and aborted) so the loser ends as a replay.
                TransferResult known = replayAfterFailure(command, options, e);
                if (known != null) {
                    return known;
                }
            }
            throw translate(e);
        }
    }

    /**
     * Re-reads the key after a failed attempt (no session involved). Returns the replay, or null when the key is unknown (the
     * caller rethrows the original failure). An idempotency conflict or an incomplete earlier attempt (retryable) propagates;
     * any other lookup failure is attached to the original exception as suppressed and never masks it.
     */
    private TransferResult replayAfterFailure(TransferCommand cmd, TransferOptions opts, RuntimeException original) {
        try {
            return replayOrConflict(cmd, opts);
        } catch (IdempotencyConflictException | RetryableTransferException decided) {
            throw decided;
        } catch (RuntimeException lookupFailure) {
            original.addSuppressed(lookupFailure);
            return null;
        }
    }

    /** Both accounts must exist before any write, as in the JDBC adapter (unknown account is 404, never 422 or 500). */
    private void requireBothExist(Ops ops, TransferCommand cmd) {
        if (ops.find(accounts, Filters.eq("_id", cmd.from())) == null) {
            throw new UnknownAccountException("unknown account " + cmd.from());
        }
        if (ops.find(accounts, Filters.eq("_id", cmd.to())) == null) {
            throw new UnknownAccountException("unknown account " + cmd.to());
        }
    }

    // ------------------------------------------------------------------ transactional mode

    private TransferResult transactional(TransferCommand cmd, TransferOptions opts) {
        try (ClientSession session = client.startSession()) {
            boolean committed = false;
            try {
                session.startTransaction(transactionOptions);
                TransferResult result = transactionalBody(new Ops(session), cmd, opts, clock.instant());
                session.commitTransaction();
                committed = true;
                return result;
            } finally {
                if (!committed) {
                    abortQuietly(session);
                }
            }
        }
    }

    private TransferResult transactionalBody(Ops ops, TransferCommand cmd, TransferOptions opts, Instant now) {
        Date nowDate = Date.from(now);
        long[] balances = switch (opts.strategy()) {
            case CONDITIONAL_UPDATE -> conditionalUpdate(ops, cmd, opts, nowDate);
            case OPTIMISTIC -> optimistic(ops, cmd, opts, nowDate);
            default -> throw new UnsupportedOptionException(
                    "strategy " + opts.strategy() + " is not supported by the mongo adapter");
        };
        String transferId = UUID.randomUUID().toString();
        ops.insertOne(transfers, transferDocument(transferId, cmd, nowDate));
        insertLedger(ops, transferId, cmd, balances[0], balances[1], nowDate);
        failIf(opts, FailAt.AFTER_LEDGER);
        return result(transferId, cmd, balances[0], balances[1], "SNAPSHOT");
    }

    /** Guarded findOneAndUpdate for the debit; the two updates run in account id order (lockOrder is ignored here). */
    private long[] conditionalUpdate(Ops ops, TransferCommand cmd, TransferOptions opts, Date nowDate) {
        requireBothExist(ops, cmd);
        boolean debitFirst = cmd.from().compareTo(cmd.to()) <= 0;
        long fromBalance = 0;
        long toBalance = 0;
        for (int step = 0; step < 2; step++) {
            if (step == 1) {
                gap(opts);
            }
            if ((step == 0) == debitFirst) {
                fromBalance = debit(ops, cmd.from(), cmd.amountMinor(), nowDate);
                failIf(opts, FailAt.AFTER_DEBIT);
            } else {
                toBalance = credit(ops, cmd.to(), cmd.amountMinor(), nowDate);
                failIf(opts, FailAt.AFTER_CREDIT);
            }
        }
        return new long[] {fromBalance, toBalance};
    }

    /** Reads both documents, checks funds in Java, then writes each with a version filter (id order, lockOrder ignored). */
    private long[] optimistic(Ops ops, TransferCommand cmd, TransferOptions opts, Date nowDate) {
        Document fromDoc = ops.find(accounts, Filters.eq("_id", cmd.from()));
        Document toDoc = ops.find(accounts, Filters.eq("_id", cmd.to()));
        if (fromDoc == null) {
            throw new UnknownAccountException("unknown account " + cmd.from());
        }
        if (toDoc == null) {
            throw new UnknownAccountException("unknown account " + cmd.to());
        }
        long fromBalance = MongoDocs.num(fromDoc, "balanceMinor");
        if (fromBalance < cmd.amountMinor()) {
            throw new InsufficientFundsException("insufficient funds in " + cmd.from());
        }
        long newFrom = fromBalance - cmd.amountMinor();
        long newTo = MongoDocs.num(toDoc, "balanceMinor") + cmd.amountMinor();
        long fromVersion = MongoDocs.num(fromDoc, "version");
        long toVersion = MongoDocs.num(toDoc, "version");

        boolean debitFirst = cmd.from().compareTo(cmd.to()) <= 0;
        for (int step = 0; step < 2; step++) {
            if (step == 1) {
                gap(opts);
            }
            if ((step == 0) == debitFirst) {
                versionedWrite(ops, cmd.from(), fromVersion, newFrom, nowDate);
                failIf(opts, FailAt.AFTER_DEBIT);
            } else {
                versionedWrite(ops, cmd.to(), toVersion, newTo, nowDate);
                failIf(opts, FailAt.AFTER_CREDIT);
            }
        }
        return new long[] {newFrom, newTo};
    }

    private void versionedWrite(Ops ops, String accountId, long expectedVersion, long newBalance, Date nowDate) {
        UpdateResult updated = ops.updateOne(
                accounts,
                Filters.and(Filters.eq("_id", accountId), Filters.eq("version", expectedVersion)),
                Updates.combine(
                        Updates.set("balanceMinor", newBalance), Updates.inc("version", 1L), Updates.set("updatedAt", nowDate)));
        if (updated.getMatchedCount() == 0) {
            throw new RetryableTransferException(
                    RetryableTransferException.Kind.VERSION_CONFLICT, "stale account version", null);
        }
    }

    // ------------------------------------------------------------------ non-transactional mode

    private TransferResult nonTransactional(TransferCommand cmd, TransferOptions opts) {
        Ops ops = new Ops(null);
        Date nowDate = Date.from(clock.instant());
        // Validate existence before the first write, so an unknown account leaves nothing behind.
        requireBothExist(ops, cmd);
        String transferId = UUID.randomUUID().toString();
        // Claims the idempotency key first: the unique index is the only guard without a transaction.
        ops.insertOne(transfers, transferDocument(transferId, cmd, nowDate));

        long fromBalance;
        try {
            fromBalance = debit(ops, cmd.from(), cmd.amountMinor(), nowDate);
        } catch (InsufficientFundsException | UnknownAccountException e) {
            removeTransferQuietly(transferId); // nothing moved yet: do not leave a transfer document without effect
            throw e;
        }
        // No lock is held between independent writes, so request order (debit then credit) is used: this is what makes the
        // partial-failure demonstration readable.
        failIf(opts, FailAt.AFTER_DEBIT);
        gap(opts);
        long toBalance = credit(ops, cmd.to(), cmd.amountMinor(), nowDate);
        failIf(opts, FailAt.AFTER_CREDIT);
        insertLedger(ops, transferId, cmd, fromBalance, toBalance, nowDate);
        failIf(opts, FailAt.AFTER_LEDGER);
        return result(transferId, cmd, fromBalance, toBalance, "NONE");
    }

    private void removeTransferQuietly(String transferId) {
        try {
            transfers.deleteOne(Filters.eq("_id", transferId));
        } catch (RuntimeException e) {
            LOG.warn("could not remove the transfer document {} after a rejected transfer: {}", transferId, e.getClass().getSimpleName());
        }
    }

    // ------------------------------------------------------------------ writes shared by both modes

    private long debit(Ops ops, String accountId, long amount, Date nowDate) {
        Document after = ops.findOneAndUpdate(
                accounts,
                Filters.and(Filters.eq("_id", accountId), Filters.gte("balanceMinor", amount)),
                Updates.combine(
                        Updates.inc("balanceMinor", -amount), Updates.inc("version", 1L), Updates.set("updatedAt", nowDate)),
                RETURN_AFTER);
        if (after == null) {
            // No match: the account is missing or the guard failed. Nothing was written by this statement.
            if (ops.find(accounts, Filters.eq("_id", accountId)) != null) {
                throw new InsufficientFundsException("insufficient funds in " + accountId);
            }
            throw new UnknownAccountException("unknown account " + accountId);
        }
        return MongoDocs.num(after, "balanceMinor");
    }

    private long credit(Ops ops, String accountId, long amount, Date nowDate) {
        Document after = ops.findOneAndUpdate(
                accounts,
                Filters.eq("_id", accountId),
                Updates.combine(
                        Updates.inc("balanceMinor", amount), Updates.inc("version", 1L), Updates.set("updatedAt", nowDate)),
                RETURN_AFTER);
        if (after == null) {
            throw new UnknownAccountException("unknown account " + accountId);
        }
        return MongoDocs.num(after, "balanceMinor");
    }

    private static Document transferDocument(String transferId, TransferCommand cmd, Date nowDate) {
        return new Document("_id", transferId)
                .append("idempotencyKey", cmd.idempotencyKey())
                .append("from", cmd.from())
                .append("to", cmd.to())
                .append("amountMinor", cmd.amountMinor())
                .append("createdAt", nowDate);
    }

    /** Takes two consecutive ledger ids from the counter, then inserts DEBIT (first id) and CREDIT (second id). */
    private void insertLedger(
            Ops ops, String transferId, TransferCommand cmd, long fromBalance, long toBalance, Date nowDate) {
        Document counter = ops.findOneAndUpdate(
                counters,
                Filters.eq("_id", MongoDocs.LEDGER_COUNTER_ID),
                Updates.inc("seq", 2L),
                new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER));
        long creditId = MongoDocs.num(counter, "seq");
        long debitId = creditId - 1;
        ops.insertOne(ledger, ledgerDocument(debitId, transferId, cmd.from(), "DEBIT", cmd.amountMinor(), fromBalance, nowDate));
        ops.insertOne(ledger, ledgerDocument(creditId, transferId, cmd.to(), "CREDIT", cmd.amountMinor(), toBalance, nowDate));
    }

    private static Document ledgerDocument(
            long id, String transferId, String accountId, String direction, long amount, long balanceAfter, Date nowDate) {
        return new Document("_id", id)
                .append("transferId", transferId)
                .append("accountId", accountId)
                .append("direction", direction)
                .append("amountMinor", amount)
                .append("balanceAfterMinor", balanceAfter)
                .append("createdAt", nowDate);
    }

    private static TransferResult result(String transferId, TransferCommand cmd, long fromBalance, long toBalance, String label) {
        return new TransferResult(
                transferId, cmd.from(), cmd.to(), cmd.amountMinor(), fromBalance, toBalance, false, 1, label);
    }

    // ------------------------------------------------------------------ idempotency

    /** Replay for a known key with the same parameters, conflict for different ones, null for a new key. */
    private TransferResult replayOrConflict(TransferCommand cmd, TransferOptions opts) {
        Document stored = transfers.find(Filters.eq("idempotencyKey", cmd.idempotencyKey())).first();
        if (stored == null) {
            return null;
        }
        if (!cmd.from().equals(stored.getString("from"))
                || !cmd.to().equals(stored.getString("to"))
                || MongoDocs.num(stored, "amountMinor") != cmd.amountMinor()) {
            throw new IdempotencyConflictException("the idempotency key was already used with different parameters");
        }
        String transferId = stored.getString("_id");
        Long fromBalanceOrNull = null;
        Long toBalanceOrNull = null;
        List<Document> entries = ledger.find(Filters.eq("transferId", transferId)).into(new ArrayList<>());
        for (Document entry : entries) {
            if ("DEBIT".equals(entry.getString("direction"))) {
                fromBalanceOrNull = MongoDocs.num(entry, "balanceAfterMinor");
            } else if ("CREDIT".equals(entry.getString("direction"))) {
                toBalanceOrNull = MongoDocs.num(entry, "balanceAfterMinor");
            }
        }
        if (fromBalanceOrNull == null || toBalanceOrNull == null) {
            // Non-transactional mode only: the first attempt is still running (the transfer document is written first) or
            // failed half-way. Never invent balances; the client or the service may retry later with the same key.
            throw new RetryableTransferException(
                    RetryableTransferException.Kind.MONGO_TRANSIENT,
                    "the earlier attempt with this idempotency key is incomplete (its ledger entries are missing); retry later",
                    null);
        }
        long fromBalance = fromBalanceOrNull;
        long toBalance = toBalanceOrNull;
        return new TransferResult(
                transferId, cmd.from(), cmd.to(), cmd.amountMinor(), fromBalance, toBalance, true, 1,
                opts.transactional() ? "SNAPSHOT" : "NONE");
    }

    // ------------------------------------------------------------------ errors and helpers

    private static boolean isDuplicateKey(RuntimeException e) {
        return e instanceof MongoException mongo && mongo.getCode() == DUPLICATE_KEY;
    }

    /**
     * TransientTransactionError (the server asks for a whole new attempt), WriteConflict (code 112) and
     * UnknownTransactionCommitResult are retried by the service as MONGO_TRANSIENT; timeouts and socket failures become
     * {@link MongoUnavailableException} (503 db_busy); everything else passes through.
     */
    private static RuntimeException translate(RuntimeException e) {
        if (e instanceof MongoException mongo
                && (mongo.hasErrorLabel(MongoException.TRANSIENT_TRANSACTION_ERROR_LABEL)
                        || mongo.hasErrorLabel(MongoException.UNKNOWN_TRANSACTION_COMMIT_RESULT_LABEL)
                        || mongo.getCode() == WRITE_CONFLICT)) {
            return new RetryableTransferException(
                    RetryableTransferException.Kind.MONGO_TRANSIENT, "transient MongoDB transaction error", e);
        }
        if (e instanceof MongoTimeoutException
                || e instanceof MongoSocketException
                || e instanceof MongoExecutionTimeoutException) {
            // Fixed message: the driver's text can name hosts; the original stays as the cause for server-side logs only.
            return new MongoUnavailableException("MongoDB did not answer in time or the connection failed", e);
        }
        return e;
    }

    private static void abortQuietly(ClientSession session) {
        try {
            if (session.hasActiveTransaction()) {
                session.abortTransaction();
            }
        } catch (RuntimeException e) {
            LOG.debug("abortTransaction failed: {}", e.getClass().getSimpleName());
        }
    }

    private static void failIf(TransferOptions opts, FailAt point) {
        if (opts.failAt() == point) {
            throw new InjectedFailureException("injected failure " + point);
        }
    }

    private static void gap(TransferOptions opts) {
        if (opts.gapMs() <= 0) {
            return;
        }
        try {
            Thread.sleep(opts.gapMs());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted during the lab gap", e);
        }
    }

    /** Runs each operation inside the session when there is one, and as an independent write when the session is null. */
    private static final class Ops {

        private final ClientSession session;

        Ops(ClientSession session) {
            this.session = session;
        }

        Document find(MongoCollection<Document> collection, Bson filter) {
            return session == null ? collection.find(filter).first() : collection.find(session, filter).first();
        }

        Document findOneAndUpdate(
                MongoCollection<Document> collection, Bson filter, Bson update, FindOneAndUpdateOptions options) {
            return session == null
                    ? collection.findOneAndUpdate(filter, update, options)
                    : collection.findOneAndUpdate(session, filter, update, options);
        }

        UpdateResult updateOne(MongoCollection<Document> collection, Bson filter, Bson update) {
            return session == null ? collection.updateOne(filter, update) : collection.updateOne(session, filter, update);
        }

        void insertOne(MongoCollection<Document> collection, Document document) {
            if (session == null) {
                collection.insertOne(document);
            } else {
                collection.insertOne(session, document);
            }
        }
    }
}
`````

## `src/main/java/com/senior/pocketbank/engine/mongo/MongoUnavailableException.java`

`````java
package com.senior.pocketbank.engine.mongo;

/**
 * The MongoDB deployment could not serve the request in time: no suitable server (server selection timeout), a socket or
 * network failure, or a server-side execution time limit. Unlike a transient transaction error it is not retried by the
 * transfer service; the API layer maps it to 503 {@code db_busy}. Nothing is known to have been committed when this is
 * thrown by an attempt that did not reach the commit; a client retry is safe only with the same Idempotency-Key.
 *
 * <p>The message is a fixed text that never contains a connection string, host list or credential; the driver exception is
 * kept as the cause for server-side logging only.
 */
public class MongoUnavailableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public MongoUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
`````

## `src/main/java/com/senior/pocketbank/lab/Cli.java`

`````java
package com.senior.pocketbank.lab;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tiny strict argument parser shared by the Week 03 lab command-line tools ({@link LoadGenerator} and
 * {@link TransferClient}). GENERATED / NOT EXECUTED: nothing here was compiled or run.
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
 * supported. All failures are {@link IllegalArgumentException}s whose message names the offending option and never
 * echoes a rejected text value, so a secret passed by mistake does not end up in logs. (Out-of-range numbers are
 * echoed: they are digits only.)
 *
 * <p>{@code --help} is handled outside the parser: a tool calls {@link #wantsHelp(String[])} before parsing, prints
 * its usage text on standard output and exits with status 0.
 *
 * <p>Package-level API, deliberately small: {@code parse}, {@code wantsHelp}, {@code has}, {@code required},
 * {@code string}, {@code choice}, {@code integer}, {@code longValue}, {@code flag}, {@code all}.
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

    /** True when {@code --help} (or {@code -h}) appears anywhere on the command line. */
    static boolean wantsHelp(String[] args) {
        for (String arg : args) {
            if (arg.equals("--help") || arg.equals("-h")) {
                return true;
            }
        }
        return false;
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
                // Never echo anything after '=': a mistyped "--admin-token=SECRET" must not reach the terminal or a log.
                int equals = key.indexOf('=');
                throw new IllegalArgumentException("unknown option: --" + (equals >= 0 ? key.substring(0, equals) : key));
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

    /**
     * The value of {@code key}, which must be exactly one of {@code allowed} (case-sensitive), or {@code defaultValue}
     * (returned unchecked) when absent. The message lists the allowed values and does not echo the rejected one.
     */
    String choice(String key, String defaultValue, String... allowed) {
        String text = values.get(key);
        if (text == null) {
            return defaultValue;
        }
        for (String candidate : allowed) {
            if (candidate.equals(text)) {
                return text;
            }
        }
        throw new IllegalArgumentException("--" + key + " must be one of " + String.join("|", allowed));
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

    /** Like {@link #integer} for 64-bit values (seeds, amounts in minor units); same range check. */
    long longValue(String key, long defaultValue, long min, long max) {
        String text = values.get(key);
        if (text == null) {
            return defaultValue;
        }
        long value;
        try {
            value = Long.parseLong(text.trim());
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

## `src/main/java/com/senior/pocketbank/lab/IsolationProbe.java`

`````java
package com.senior.pocketbank.lab;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
import java.sql.Statement;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.sql.DataSource;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.senior.pocketbank.api.ApiException;
import com.senior.pocketbank.domain.Isolation;
import com.senior.pocketbank.engine.jdbc.SqlStates;
import com.zaxxer.hikari.HikariDataSource;

/**
 * LAB-ONLY demonstration of isolation anomalies with two threads on two separate pooled connections, ordered with latches and
 * barriers (never with sleeps). It bypasses the transfer engines and talks plain JDBC so the isolation level is exactly the one
 * requested.
 *
 * <ul>
 *   <li>{@code non-repeatable-read}: T1 reads {@code ACC-A} twice, T2 commits a transfer of 1 minor unit ACC-B to ACC-A
 *       in between (full transfer with ledger lines, so reconciliation stays {@code ok}); the anomaly is that the two reads
 *       differ. PostgreSQL shows it at READ COMMITTED but not at REPEATABLE READ or SERIALIZABLE.</li>
 *   <li>{@code write-skew}: table {@code lab_joint}, rows J1 and J2 reset to 100; rule "the SUM must stay >= 0". T1 and T2 each
 *       read the sum, each subtracts 150 from a DIFFERENT row when the sum minus 150 is still >= 0, both commit. Anomaly: the
 *       final sum is negative. PostgreSQL shows it at READ COMMITTED and REPEATABLE READ; SERIALIZABLE aborts one transaction
 *       with 40001.</li>
 * </ul>
 * Every wait has a timeout of a few seconds. The probe holds two connections for its whole run, so it refuses to run when the
 * pool can hold fewer than three (a pool of one or two could deadlock itself). The non-repeatable-read probe moves 1 minor unit
 * from ACC-B to ACC-A each time it runs (the total is unchanged).
 */
@Component
@ConditionalOnProperty(prefix = "pocketbank.lab", name = "enabled", havingValue = "true")
public class IsolationProbe {

    /** JSON result of {@code /lab/isolation-probe}. */
    public record Result(
            String scenario, String isolation, Map<String, Object> observations, boolean anomalyObserved,
            String secondTransaction) {
    }

    private static final Logger LOG = Logger.getLogger(IsolationProbe.class.getName());
    private static final long STEP_TIMEOUT_SECONDS = 5L;
    private static final long TOTAL_TIMEOUT_SECONDS = 15L;
    private static final long SKEW_AMOUNT = 150L;
    private static final AtomicInteger THREAD_COUNTER = new AtomicInteger();

    private final DataSource dataSource;
    private final Clock clock;

    public IsolationProbe(DataSource dataSource, Clock clock) {
        this.dataSource = dataSource;
        this.clock = clock;
    }

    /** Runs one probe; {@code scenario} is {@code non-repeatable-read} or {@code write-skew}. */
    public Result run(String scenario, Isolation isolation) {
        requirePool();
        return switch (scenario) {
            case "non-repeatable-read" -> nonRepeatableRead(isolation);
            case "write-skew" -> writeSkew(isolation);
            default -> throw new ApiException(400, "invalid_request", "scenario must be non-repeatable-read or write-skew");
        };
    }

    // ---------------------------------------------------------------------------------------------------------------
    // non-repeatable read
    // ---------------------------------------------------------------------------------------------------------------

    private Result nonRepeatableRead(Isolation isolation) {
        CountDownLatch firstReadDone = new CountDownLatch(1);
        CountDownLatch writerFinished = new CountDownLatch(1);
        ExecutorService exec = Executors.newFixedThreadPool(2, daemonFactory());
        try (Connection c1 = dataSource.getConnection(); Connection c2 = dataSource.getConnection();
                WorkerStop stop = new WorkerStop(exec)) {
            Future<long[]> reader = exec.submit(() -> readTwice(c1, isolation, firstReadDone, writerFinished));
            Future<Boolean> writer = exec.submit(() -> commitSmallTransfer(c2, firstReadDone, writerFinished));
            long[] reads = reader.get(TOTAL_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            writer.get(TOTAL_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            restore(c1);
            restore(c2);
            Map<String, Object> observations = new LinkedHashMap<>();
            observations.put("firstRead", reads[0]);
            observations.put("secondRead", reads[1]);
            return new Result("non-repeatable-read", isolation.name(), observations, reads[0] != reads[1], "committed");
        } catch (ExecutionException e) {
            throw fail(e.getCause());
        } catch (TimeoutException e) {
            throw new ApiException(504, "deadline_exceeded", "the isolation probe timed out");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(503, "db_busy", "the isolation probe was interrupted");
        } catch (SQLException e) {
            throw fail(e);
        } finally {
            exec.shutdownNow();
        }
    }

    private long[] readTwice(Connection c, Isolation isolation, CountDownLatch firstReadDone, CountDownLatch writerFinished)
            throws Exception {
        try {
            c.setTransactionIsolation(level(isolation));
            c.setAutoCommit(false);
            long first = readBalance(c, "ACC-A");
            firstReadDone.countDown();
            if (!writerFinished.await(STEP_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                throw new IllegalStateException("the second transaction did not finish in time");
            }
            long second = readBalance(c, "ACC-A");
            c.commit();
            return new long[] {first, second};
        } catch (Exception e) {
            firstReadDone.countDown();
            rollbackQuietly(c);
            throw e;
        }
    }

    private Boolean commitSmallTransfer(Connection c, CountDownLatch firstReadDone, CountDownLatch writerFinished)
            throws Exception {
        try {
            if (!firstReadDone.await(STEP_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                throw new IllegalStateException("the first transaction did not read in time");
            }
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            c.setAutoCommit(false);
            plainTransfer(c, "ACC-B", "ACC-A", 1L);
            c.commit();
            return Boolean.TRUE;
        } catch (Exception e) {
            rollbackQuietly(c);
            throw e;
        } finally {
            writerFinished.countDown();
        }
    }

    /** A complete transfer (balances, transfers row, DEBIT and CREDIT ledger lines) through plain JDBC. */
    private void plainTransfer(Connection c, String from, String to, long amount) throws SQLException {
        OffsetDateTime now = OffsetDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
        // Row locks are taken in account-id order, like every normal transfer (LockOrder.ID), so the probe can never deadlock
        // with a concurrent transfer; the ledger lines below are still written DEBIT then CREDIT.
        long fromBalance;
        long toBalance;
        if (from.compareTo(to) <= 0) {
            fromBalance = debitAccount(c, from, amount, now);
            toBalance = creditAccount(c, to, amount, now);
        } else {
            toBalance = creditAccount(c, to, amount, now);
            fromBalance = debitAccount(c, from, amount, now);
        }
        UUID transferId = UUID.randomUUID();
        try (PreparedStatement insert = c.prepareStatement(
                "INSERT INTO transfers (id, idempotency_key, from_account, to_account, amount_minor, created_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?)")) {
            insert.setObject(1, transferId);
            insert.setString(2, "probe-" + transferId);
            insert.setString(3, from);
            insert.setString(4, to);
            insert.setLong(5, amount);
            insert.setObject(6, now);
            insert.executeUpdate();
        }
        insertLedger(c, transferId, from, "DEBIT", amount, fromBalance, now);
        insertLedger(c, transferId, to, "CREDIT", amount, toBalance, now);
    }

    /** Conditional debit; returns the new balance. */
    private static long debitAccount(Connection c, String account, long amount, OffsetDateTime now) throws SQLException {
        try (PreparedStatement debit = c.prepareStatement(
                "UPDATE accounts SET balance_minor = balance_minor - ?, version = version + 1, updated_at = ? "
                        + "WHERE id = ? AND balance_minor >= ? RETURNING balance_minor")) {
            debit.setLong(1, amount);
            debit.setObject(2, now);
            debit.setString(3, account);
            debit.setLong(4, amount);
            try (ResultSet rs = debit.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalStateException("the probe transfer cannot be funded from " + account);
                }
                return rs.getLong(1);
            }
        }
    }

    /** Credit; returns the new balance. */
    private static long creditAccount(Connection c, String account, long amount, OffsetDateTime now) throws SQLException {
        try (PreparedStatement credit = c.prepareStatement(
                "UPDATE accounts SET balance_minor = balance_minor + ?, version = version + 1, updated_at = ? "
                        + "WHERE id = ? RETURNING balance_minor")) {
            credit.setLong(1, amount);
            credit.setObject(2, now);
            credit.setString(3, account);
            try (ResultSet rs = credit.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalStateException("the probe transfer target " + account + " does not exist");
                }
                return rs.getLong(1);
            }
        }
    }

    private static void insertLedger(
            Connection c, UUID transferId, String account, String direction, long amount, long balanceAfter,
            OffsetDateTime now) throws SQLException {
        try (PreparedStatement insert = c.prepareStatement(
                "INSERT INTO ledger_entries (transfer_id, account_id, direction, amount_minor, balance_after_minor, created_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?)")) {
            insert.setObject(1, transferId);
            insert.setString(2, account);
            insert.setString(3, direction);
            insert.setLong(4, amount);
            insert.setLong(5, balanceAfter);
            insert.setObject(6, now);
            insert.executeUpdate();
        }
    }

    private static long readBalance(Connection c, String account) throws SQLException {
        try (PreparedStatement select = c.prepareStatement("SELECT balance_minor FROM accounts WHERE id = ?")) {
            select.setString(1, account);
            try (ResultSet rs = select.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalStateException("account " + account + " does not exist");
                }
                return rs.getLong(1);
            }
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // write skew
    // ---------------------------------------------------------------------------------------------------------------

    /** What one write-skew transaction saw and how it ended. */
    private record Outcome(long readSum, boolean committed, boolean abortedWith40001) {
    }

    private Result writeSkew(Isolation isolation) {
        CyclicBarrier readsDone = new CyclicBarrier(2);
        CyclicBarrier updatesDone = new CyclicBarrier(2);
        ExecutorService exec = Executors.newFixedThreadPool(2, daemonFactory());
        try (Connection c1 = dataSource.getConnection(); Connection c2 = dataSource.getConnection();
                WorkerStop stop = new WorkerStop(exec)) {
            resetJoint(c1);
            Future<Outcome> first = exec.submit(() -> skewWorker(c1, isolation, "J1", readsDone, updatesDone));
            Future<Outcome> second = exec.submit(() -> skewWorker(c2, isolation, "J2", readsDone, updatesDone));
            Outcome o1 = first.get(TOTAL_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            Outcome o2 = second.get(TOTAL_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            restore(c1);
            restore(c2);
            long j1 = readJoint(c1, "J1");
            long j2 = readJoint(c1, "J2");
            long finalSum = j1 + j2;
            Map<String, Object> observations = new LinkedHashMap<>();
            observations.put("t1ReadSum", o1.readSum());
            observations.put("t2ReadSum", o2.readSum());
            observations.put("t1", describe(o1));
            observations.put("t2", describe(o2));
            observations.put("j1Final", j1);
            observations.put("j2Final", j2);
            observations.put("finalSum", finalSum);
            String secondTransaction = o1.abortedWith40001() || o2.abortedWith40001() ? "aborted_40001" : "committed";
            return new Result("write-skew", isolation.name(), observations, finalSum < 0L, secondTransaction);
        } catch (ExecutionException e) {
            throw fail(e.getCause());
        } catch (TimeoutException e) {
            throw new ApiException(504, "deadline_exceeded", "the isolation probe timed out");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(503, "db_busy", "the isolation probe was interrupted");
        } catch (SQLException e) {
            throw fail(e);
        } finally {
            exec.shutdownNow();
        }
    }

    private Outcome skewWorker(
            Connection c, Isolation isolation, String target, CyclicBarrier readsDone, CyclicBarrier updatesDone)
            throws Exception {
        long sum = -1L;
        try {
            c.setTransactionIsolation(level(isolation));
            c.setAutoCommit(false);
            sum = readJointSum(c);
            awaitQuietly(readsDone); // both transactions hold a snapshot of the same data before either writes
            if (sum - SKEW_AMOUNT >= 0L) {
                try (PreparedStatement update = c.prepareStatement(
                        "UPDATE lab_joint SET balance_minor = balance_minor - ? WHERE id = ?")) {
                    update.setLong(1, SKEW_AMOUNT);
                    update.setString(2, target);
                    update.executeUpdate();
                }
            }
            awaitQuietly(updatesDone); // both have written before either commits
            c.commit();
            return new Outcome(sum, true, false);
        } catch (SQLException e) {
            rollbackQuietly(c);
            // Release the peer: it must not wait for a barrier this thread will never reach.
            readsDone.reset();
            updatesDone.reset();
            if ("40001".equals(e.getSQLState())) {
                return new Outcome(sum, false, true);
            }
            throw e;
        }
    }

    private static String describe(Outcome outcome) {
        if (outcome.abortedWith40001()) {
            return "aborted_40001";
        }
        return outcome.committed() ? "committed" : "not_committed";
    }

    private static void resetJoint(Connection c) throws SQLException {
        try (Statement statement = c.createStatement()) {
            statement.executeUpdate(
                    "INSERT INTO lab_joint (id, balance_minor) VALUES ('J1', 100), ('J2', 100) "
                            + "ON CONFLICT (id) DO UPDATE SET balance_minor = EXCLUDED.balance_minor");
        }
    }

    private static long readJointSum(Connection c) throws SQLException {
        try (Statement statement = c.createStatement();
                ResultSet rs = statement.executeQuery("SELECT COALESCE(SUM(balance_minor), 0) FROM lab_joint")) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private static long readJoint(Connection c, String id) throws SQLException {
        try (PreparedStatement select = c.prepareStatement("SELECT balance_minor FROM lab_joint WHERE id = ?")) {
            select.setString(1, id);
            try (ResultSet rs = select.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalStateException("lab_joint row " + id + " is missing");
                }
                return rs.getLong(1);
            }
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // helpers
    // ---------------------------------------------------------------------------------------------------------------

    /** Refuses when the pool cannot serve the probe's two connections plus ordinary traffic. */
    private void requirePool() {
        HikariDataSource hikari = hikari();
        if (hikari != null && hikari.getMaximumPoolSize() < 3) {
            throw new ApiException(400, "probe_needs_pool",
                    "the isolation probe holds two connections: the pool maximum must be at least 3");
        }
    }

    private HikariDataSource hikari() {
        if (dataSource instanceof HikariDataSource direct) {
            return direct;
        }
        try {
            if (dataSource.isWrapperFor(HikariDataSource.class)) {
                return dataSource.unwrap(HikariDataSource.class);
            }
        } catch (SQLException e) {
            LOG.warning("cannot unwrap the DataSource: " + e.getClass().getSimpleName());
        }
        return null;
    }

    private static int level(Isolation isolation) {
        return switch (isolation) {
            case READ_COMMITTED -> Connection.TRANSACTION_READ_COMMITTED;
            case REPEATABLE_READ -> Connection.TRANSACTION_REPEATABLE_READ;
            case SERIALIZABLE -> Connection.TRANSACTION_SERIALIZABLE;
        };
    }

    /** Waits for the peer; a broken barrier or a timeout means the peer failed, so this side simply carries on. */
    private static void awaitQuietly(CyclicBarrier barrier) {
        try {
            barrier.await(STEP_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (BrokenBarrierException | TimeoutException e) {
            LOG.fine("barrier released without the peer: " + e.getClass().getSimpleName());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted at a probe barrier", e);
        }
    }

    private static void rollbackQuietly(Connection c) {
        try {
            c.rollback();
        } catch (SQLException e) {
            LOG.log(Level.FINE, "rollback failed after a probe error: " + e.getClass().getSimpleName());
        }
    }

    /** Returns the connection to the default state before it goes back to the pool. */
    private static void restore(Connection c) {
        try {
            if (!c.getAutoCommit()) {
                c.rollback();
            }
            c.setAutoCommit(true);
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
        } catch (SQLException e) {
            LOG.log(Level.FINE, "connection restore failed: " + e.getClass().getSimpleName());
        }
    }

    /** Maps a failure inside a probe thread to an API error; details go to the server log only. */
    private static ApiException fail(Throwable cause) {
        LOG.log(Level.WARNING, "isolation probe failed", cause);
        if (SqlStates.isCancelled(cause)) {
            return new ApiException(504, "deadline_exceeded", "the isolation probe was cancelled by a timeout");
        }
        if (cause instanceof SQLTransientConnectionException) {
            return new ApiException(503, "db_busy", "no database connection available for the isolation probe", 1);
        }
        return new ApiException(500, "probe_failed", "the isolation probe failed; see the server log");
    }

    /**
     * Resource declared AFTER the two connections in the try-with-resources header, so it is closed BEFORE them: on a timeout or
     * an error the workers are interrupted and given a short moment to leave their statement before their connections go back to
     * the pool (otherwise a worker could still be mid-statement on a connection the pool has already handed to someone else).
     * Best effort: a thread blocked in a socket read ignores the interrupt, hence the bounded wait.
     */
    private static final class WorkerStop implements AutoCloseable {

        private static final long AWAIT_SECONDS = 2L;

        private final ExecutorService exec;

        WorkerStop(ExecutorService exec) {
            this.exec = exec;
        }

        @Override
        public void close() {
            exec.shutdownNow();
            try {
                if (!exec.awaitTermination(AWAIT_SECONDS, TimeUnit.SECONDS)) {
                    LOG.warning("isolation probe workers did not stop within " + AWAIT_SECONDS + " s");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private static ThreadFactory daemonFactory() {
        return runnable -> {
            Thread thread = new Thread(runnable, "isolation-probe-" + THREAD_COUNTER.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
    }
}
`````

## `src/main/java/com/senior/pocketbank/lab/LabController.java`

`````java
package com.senior.pocketbank.lab;

import java.util.Arrays;
import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.api.ApiException;
import com.senior.pocketbank.api.Ids;
import com.senior.pocketbank.config.PocketBankProperties;
import com.senior.pocketbank.domain.FailAt;
import com.senior.pocketbank.domain.Isolation;
import com.senior.pocketbank.domain.LockOrder;
import com.senior.pocketbank.domain.Strategy;
import com.senior.pocketbank.domain.TransferCommand;
import com.senior.pocketbank.domain.TransferOptions;
import com.senior.pocketbank.domain.TransferResult;
import com.senior.pocketbank.port.TransferEngine;
import com.senior.pocketbank.service.TransferService;

/**
 * LAB-ONLY endpoints: transfers with per-request strategy, isolation, lock order, gap and injected failure; the isolation probe;
 * the statement-plan query; the adapter capabilities. The whole controller exists only when {@code pocketbank.lab.enabled=true}
 * (otherwise these paths answer 404), the server is bound to 127.0.0.1, and there is no token (same posture as Week 02).
 */
@RestController
@ConditionalOnProperty(prefix = "pocketbank.lab", name = "enabled", havingValue = "true")
public class LabController {

    private static final int MAX_GAP_MS = 2000;
    private static final int MAX_STATEMENT_LIMIT = 1000;

    /**
     * Request body of {@code /lab/transfers}: the {@code /transfers} body plus optional lab fields (enum-like ones as strings).
     * {@code amountMinor} is an untyped {@code Object} so {@link Ids#transferCommand} accepts only a true JSON integer.
     */
    public record LabTransferRequest(
            String from, String to, Object amountMinor, String strategy, String isolation, String lockOrder, Integer gapMs,
            String failAt, Boolean transactional) {
    }

    /** Response of {@code /lab/transfers}: the {@code /transfers} response plus the options that were used. */
    public record LabTransferResponse(
            String transferId, String from, String to, long amountMinor, long fromBalanceMinor, long toBalanceMinor,
            boolean replayed, int attempts, String strategy, String isolation, String lockOrder) {
    }

    /** Response of {@code /lab/statement}. */
    public record StatementResponse(String variant, String account, int rows, long serverNanos) {
    }

    /** Response of {@code /lab/persistence}. */
    public record PersistenceResponse(String persistence, List<String> supportedStrategies, boolean supportsNonTransactional) {
    }

    private final TransferService transfers;
    private final IsolationProbe probe;
    private final JdbcClient jdbc;
    private final PocketBankProperties props;

    public LabController(TransferService transfers, IsolationProbe probe, JdbcClient jdbc, PocketBankProperties props) {
        this.transfers = transfers;
        this.probe = probe;
        this.jdbc = jdbc;
        this.props = props;
    }

    /** Same validation, retry and status mapping as {@code /transfers} (201 first commit, 200 replay) plus the lab options. */
    @PostMapping("/lab/transfers")
    public ResponseEntity<LabTransferResponse> transfer(
            @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestBody(required = false) LabTransferRequest body) {
        if (body == null) {
            throw new ApiException(400, "invalid_request", "a JSON body {from, to, amountMinor, ...} is required");
        }
        TransferCommand command = Ids.transferCommand(idempotencyKey, body.from(), body.to(), body.amountMinor());
        Strategy strategy = parse(Strategy.class, body.strategy(), Strategy.CONDITIONAL_UPDATE, "strategy");
        Isolation isolation = parse(Isolation.class, body.isolation(), Isolation.READ_COMMITTED, "isolation");
        LockOrder lockOrder = parse(LockOrder.class, body.lockOrder(), LockOrder.ID, "lockOrder");
        FailAt failAt = parse(FailAt.class, body.failAt(), FailAt.NONE, "failAt");
        int gapMs = body.gapMs() == null ? 0 : body.gapMs();
        if (gapMs < 0 || gapMs > MAX_GAP_MS) {
            throw new ApiException(400, "invalid_request", "gapMs must be 0.." + MAX_GAP_MS);
        }
        boolean transactional = body.transactional() == null || body.transactional();

        TransferEngine engine = transfers.engine();
        if (!engine.supportedStrategies().contains(strategy)) {
            throw new ApiException(400, "unsupported_option",
                    "strategy " + strategy + " is not supported by the " + engine.name() + " adapter");
        }
        if (!transactional && !engine.supportsNonTransactional()) {
            throw new ApiException(400, "unsupported_option",
                    "transactional=false is not supported by the " + engine.name() + " adapter");
        }

        TransferOptions options = new TransferOptions(strategy, isolation, lockOrder, gapMs, failAt, transactional);
        TransferResult result = transfers.transfer(command, options);
        // MongoDB ignores lockOrder (and reports isolation SNAPSHOT in result.isolation()); say so instead of echoing the request.
        String lockOrderReported = "mongo".equals(engine.name()) ? "IGNORED" : lockOrder.name();
        LabTransferResponse response = new LabTransferResponse(
                result.transferId(), result.from(), result.to(), result.amountMinor(), result.fromBalanceMinor(),
                result.toBalanceMinor(), result.replayed(), result.attempts(), strategy.name(), result.isolation(),
                lockOrderReported);
        return ResponseEntity.status(result.replayed() ? 200 : 201).body(response);
    }

    /** Two threads, two connections, barriers; JDBC and JPA modes only (both use PostgreSQL). */
    @GetMapping("/lab/isolation-probe")
    public IsolationProbe.Result isolationProbe(
            @RequestParam(name = "scenario") String scenario,
            @RequestParam(name = "isolation", required = false) String isolation) {
        if ("mongo".equals(transfers.engine().name())) {
            throw new ApiException(400, "unsupported_option", "the isolation probe needs the PostgreSQL adapters (jdbc or jpa)");
        }
        if (!"non-repeatable-read".equals(scenario) && !"write-skew".equals(scenario)) {
            throw new ApiException(400, "invalid_request", "scenario must be non-repeatable-read or write-skew");
        }
        Isolation level = parse(Isolation.class, isolation, Isolation.READ_COMMITTED, "isolation");
        return probe.run(scenario, level);
    }

    /**
     * Runs the statement-plan query against the indexed or the unindexed copy created by {@code scripts/seed-plan-lab.sh}.
     * {@code serverNanos} is measured by the application around the statement (JDBC round trip on loopback included); the
     * PostgreSQL execution time itself is what {@code EXPLAIN (ANALYZE, BUFFERS)} reports (scripts/db.sh plan).
     */
    @GetMapping("/lab/statement")
    public StatementResponse statement(
            @RequestParam(name = "account") String account,
            @RequestParam(name = "variant", required = false) String variantText,
            @RequestParam(name = "limit", required = false) String limitText) {
        // Parsed here (not by Spring defaultValue) so that an empty value is a 400 instead of silently meaning the default.
        String variant = variantText == null ? "indexed" : variantText;
        // The table name comes from this fixed whitelist, never from the client string.
        String table = switch (variant) {
            case "indexed" -> "plan_entries_idx";
            case "unindexed" -> "plan_entries_noidx";
            default -> throw new ApiException(400, "invalid_request", "variant must be indexed or unindexed");
        };
        String accountId = Ids.account(account, "account");
        int limit = Ids.optionalInt(limitText, 20, 1, MAX_STATEMENT_LIMIT, "limit");
        Boolean seeded = jdbc.sql("SELECT to_regclass(:name) IS NOT NULL").param("name", table).query(Boolean.class).single();
        if (seeded == null || !seeded) {
            throw new ApiException(404, "plan_lab_not_seeded", "the plan lab tables do not exist: run scripts/seed-plan-lab.sh");
        }
        long started = System.nanoTime();
        List<Long> ids = jdbc.sql("SELECT id FROM " + table + " WHERE account_id = :a ORDER BY id DESC LIMIT :limit")
                .param("a", accountId)
                .param("limit", Integer.valueOf(limit))
                .query(Long.class)
                .list();
        long elapsed = System.nanoTime() - started;
        return new StatementResponse(variant, accountId, ids.size(), elapsed);
    }

    @GetMapping("/lab/persistence")
    public PersistenceResponse persistence() {
        TransferEngine engine = transfers.engine();
        List<String> strategies = Arrays.stream(Strategy.values())
                .filter(engine.supportedStrategies()::contains)
                .map(Strategy::name)
                .toList();
        return new PersistenceResponse(props.persistence(), strategies, engine.supportsNonTransactional());
    }

    /** Strict, case-sensitive enum parsing; an unknown value is a 400 that does not echo the client's text. */
    private static <E extends Enum<E>> E parse(Class<E> type, String value, E fallback, String field) {
        if (value == null) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException e) {
            throw new ApiException(400, "invalid_request",
                    field + " must be one of " + Arrays.toString(type.getEnumConstants()));
        }
    }
}
`````

## `src/main/java/com/senior/pocketbank/lab/LoadGenerator.java`

`````java
package com.senior.pocketbank.lab;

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
 * Small, bounded HTTP load generator that only targets loopback addresses (Week 03 scenarios S03-02, S03-07, S03-10).
 * GENERATED / NOT EXECUTED: no number it prints exists until you run it.
 *
 * <p>Command line (all options take a value except where noted; {@code --help} prints this summary and exits 0):
 * <pre>
 *   --base URL            default http://127.0.0.1:20301, origin only (127.0.0.1, localhost or [::1]; http only)
 *   --path /accounts      required, must start with '/'; {n} is replaced by the request sequence number
 *   --method GET|POST|PUT        default GET
 *   --header Name=Value          repeatable; {n} allowed in the value (e.g. Idempotency-Key=load-run7-{n})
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
 * <p>PocketBank notes. A transfer needs {@code --method POST}, a JSON body and an {@code Idempotency-Key} header of
 * 8..64 characters of {@code [A-Za-z0-9_-]}; {@code {n}} restarts at 0 on every run, so put a run-unique token in the
 * key ({@code Idempotency-Key=load-<runid>-{n}}) or a second run replays the first run's transfers (HTTP 200) instead
 * of moving money. A key such as {@code load-{n}} is too short for the first ten requests (400). For transfers with a
 * chosen direction mix prefer {@link TransferClient}, which builds the keys and bodies itself.
 *
 * <p>Two arrival models, because they answer different questions:
 * <ul>
 *   <li><b>closed</b> ({@code --users N}): N virtual users each send the next request as soon as the previous one
 *       finishes. Offered load falls when the server slows down, so this model can hide overload
 *       ("coordinated omission" by construction). Latency is measured from the ACTUAL send of each request (there
 *       is no earlier "intended" time in this model); that is the model's definition, not something this tool can
 *       repair, so use {@code --rate} to see an overload shape.</li>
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
 *       completed responses (any status), from the send time (closed) or intended send time (open) to full response
 *       headers and body discard. Timeouts are NOT in these four keys, so under overload they are optimistic.</li>
 *   <li>{@code p95_incl_timeouts_ms}, {@code p99_incl_timeouts_ms}: the same nearest-rank percentiles with every
 *       measured TIMEOUT added as a sample whose latency is the time until the timeout fired (a lower bound of the
 *       real latency: the server never answered). Equal to {@code p95_ms}/{@code p99_ms} when {@code timeouts=0}.
 *       Connection errors stay excluded (they fail fast and say nothing about service latency; read
 *       {@code connection_errors}). Dropped arrivals have no sample either.</li>
 *   <li>{@code generator_max_lag_ms}: worst delay between a request's intended time and its dispatch (open model); a
 *       large value means the generator, not the server, was the bottleneck.</li>
 *   <li>{@code percentiles_optimistic=true}: printed ONLY when {@code dropped > 0}, or {@code timeouts +
 *       connection_errors > 0}, or latency samples had to be discarded ({@code latency_samples_discarded}), because
 *       those requests have no (or only a censored) latency sample and the percentiles therefore look better than
 *       reality.</li>
 * </ul>
 *
 * <p>Known limitations (documented, not fixed): the closed model understates overload (see above); the measured
 * window is decided by the intended or actual SEND time, so a request sent just before the window ends but
 * answered after it still counts; {@code measured_seconds} includes the drain tail; a single JDK
 * {@link HttpClient} is shared by all workers, so its own connection handling is part of what is measured.
 *
 * <p>Security: only loopback targets (the host is resolved and every address must be a loopback address), no
 * redirects, no proxy, admin token only from the environment, at most 200 closed-model workers, at most 1024
 * in-flight open-model requests, at most 120 s of load, at most 5,000,000 latency samples.
 */
public final class LoadGenerator {

    private static final String DEFAULT_BASE = "http://127.0.0.1:20301";
    private static final Set<String> LOOPBACK_HOSTS = Set.of("127.0.0.1", "localhost", "[::1]");
    private static final Set<String> RESTRICTED_HEADERS =
            Set.of("host", "content-length", "connection", "expect", "upgrade", "transfer-encoding");
    private static final Pattern HEADER_NAME = Pattern.compile("[A-Za-z0-9-]{1,64}");
    private static final Pattern ENV_NAME = Pattern.compile("[A-Za-z_][A-Za-z0-9_]{0,63}");
    private static final Pattern LABEL = Pattern.compile("[A-Za-z0-9 _.:/=+@-]{1,80}");
    private static final int MAX_SAMPLES = 5_000_000;

    private static final String[] USAGE = {
        "usage: LoadGenerator --path /p [--base URL] [--method GET|POST|PUT] [--header Name=Value]...",
        "       [--body TEXT] [--content-type TYPE] [--token-env ENV_NAME]",
        "       [--users 1..200 | --rate 1..2000 [--max-inflight 1..1024]]",
        "       [--duration 1..120] [--warmup 0..60] [--requests 1..1000000] [--timeout-ms 100..60000]",
        "       [--label TEXT] [--expect-statuses 200,503]",
        "       {n} in --path, --body and header values is the request sequence number (starts at 0 every run).",
        "       --base defaults to " + DEFAULT_BASE + " and must be http://127.0.0.1:PORT, http://localhost:PORT",
        "       or http://[::1]:PORT. A transfer key needs 8..64 chars of [A-Za-z0-9_-]: use Idempotency-Key=load-RUNID-{n}."
    };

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
    private final LatencyRecorder timeoutRecorder = new LatencyRecorder();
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
        if (Cli.wantsHelp(args)) {
            for (String line : USAGE) {
                System.out.println(line);
            }
            return;
        }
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
        for (String line : USAGE) {
            System.err.println(line);
        }
        System.exit(2);
    }

    // ------------------------------------------------------------------------------------------ configuration

    private static Config parseConfig(String[] args) {
        Cli cli = Cli.parse(args,
                Set.of("base", "path", "method", "body", "content-type", "token-env", "users", "rate",
                        "max-inflight", "duration", "warmup", "requests", "timeout-ms", "label", "expect-statuses"),
                Set.of(),
                Set.of("header"));
        String origin = requireLoopback(cli.string("base", DEFAULT_BASE));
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
     * Shared with {@link TransferClient}.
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
     * model startNanos is the intended send time). A timeout is recorded as a censored sample (time until the timeout
     * fired) in a separate recorder so the "incl_timeouts" percentiles can include it. Returns false when the thread
     * was interrupted.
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
                timeoutRecorder.add(System.nanoTime() - startNanos);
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
        long[] timeoutSamples = timeoutRecorder.sortedCopy();
        long[] withTimeouts = Arrays.copyOf(latencies, latencies.length + timeoutSamples.length);
        System.arraycopy(timeoutSamples, 0, withTimeouts, latencies.length, timeoutSamples.length);
        Arrays.sort(withTimeouts);
        long discarded = recorder.discarded() + timeoutRecorder.discarded();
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
        System.out.printf(Locale.ROOT, "p95_incl_timeouts_ms=%.3f%n", percentile(withTimeouts, 95));
        System.out.printf(Locale.ROOT, "p99_incl_timeouts_ms=%.3f%n", percentile(withTimeouts, 99));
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

## `src/main/java/com/senior/pocketbank/lab/TransferClient.java`

`````java
package com.senior.pocketbank.lab;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Concurrent transfer driver for the PocketBank scenarios S03-02 .. S03-07 and S03-10. It fires N transfers from C
 * worker threads that all start together, tallies the outcomes and then reads the total balance from
 * {@code GET /accounts}. It only REPORTS what happened; the scenario scripts assert on the output.
 * GENERATED / NOT EXECUTED: no number it prints exists until you run it. Plain JDK only (java.net.http,
 * java.util.concurrent); no endpoint it calls needs a token.
 *
 * <p>Command line ({@code --help} prints a summary on standard output and exits 0):
 * <pre>
 *   --base URL            default http://127.0.0.1:20301, origin only (127.0.0.1, localhost or [::1]; http only)
 *   --transfers N         1..2000, default 100
 *   --concurrency C       1..100, default 10 (worker threads; at most min(C, N) are started)
 *   --mode MODE           same-direction (default) | opposite | mixed | hot-account | random-pairs
 *   --accounts N          2..20, default 2: how many accounts EXIST (ACC-A, ACC-B, ACC-C, ...); seed them first
 *                         with the admin reset (accounts=N). Only random-pairs and hot-account use more than two.
 *   --amount MINOR        1..100000000, default 50000 (INR 500.00 in paise)
 *   --lab-json FIELDS     extra fields merged into the request body; the request then goes to /lab/transfers
 *                         instead of /transfers (the server must run with lab mode on). Either a JSON object
 *                         '{"strategy":"OPTIMISTIC","gapMs":200}' or just the fields '"strategy":"OPTIMISTIC"'.
 *   --seed N              any 64-bit integer, default 1
 *   --key-prefix TEXT     2..58 characters of [A-Za-z0-9_-]; default "tc-" + seed + "-" + hex(nanoTime), i.e.
 *                         different on every run so a repeated run does NOT replay the previous one
 *   --timeout-ms N        100..120000, default 15000 (per request)
 *   --expected-total MINOR  optional 0..1000000000000: adds total_expected_minor and total_ok
 * </pre>
 *
 * <p>Modes (A = ACC-A, B = ACC-B, ...):
 * <ul>
 *   <li>{@code same-direction}: every transfer is A to B.</li>
 *   <li>{@code opposite}: transfer i is A to B for even i and B to A for odd i (the deadlock pattern when the
 *       server uses lock order REQUEST with a gap).</li>
 *   <li>{@code mixed}: a random direction between A and B per transfer.</li>
 *   <li>{@code hot-account}: every transfer goes TO ACC-A, FROM a random other account (needs the other
 *       accounts to hold money; with a small balance expect {@code insufficient_funds}).</li>
 *   <li>{@code random-pairs}: a random DISTINCT pair among the N accounts.</li>
 * </ul>
 * The (from, to) plan is computed up front, before any thread starts, from {@code new Random(seed)} only. The plan
 * is therefore identical for the same seed, mode, accounts and transfers whatever the thread scheduling; the
 * OUTCOMES (which transfer meets which lock, which one retries) still depend on timing and are not reproducible.
 *
 * <p>Idempotency keys: {@code <prefix>-<index as 5 digits>}, always 8..64 characters of {@code [A-Za-z0-9_-]}, unique
 * inside a run. To replay a previous run on purpose pass the same {@code --key-prefix}, seed, mode and amount
 * (every response is then HTTP 200).
 *
 * <p>Start gate: every worker is created first, counts down a ready latch and then waits on a start latch; the main
 * thread opens the gate after all workers are ready, and wall time is measured from the gate opening to the
 * last worker finishing ({@code elapsed_ms}; it includes the slowest request).
 *
 * <p>Response parsing is plain regex extraction, NOT a JSON parser. Assumptions: flat JSON objects with
 * double-quoted keys; string values without escaped quotes (true for ids and codes); the error body is
 * {@code {"status":422,"error":"insufficient_funds","message":"..."}}; a committed body contains numeric
 * {@code "attempts":N}; each element of the {@code GET /accounts} array contains numeric {@code "balanceMinor":N}.
 * Only the first 8192 characters of a transfer response and the first 1 MiB of the account list are examined.
 *
 * <p>Output: one {@code key=value} line per key, keys sorted alphabetically, preceded by one {@code #} comment line
 * that labels the tool as generated and not executed. Keys:
 * <ul>
 *   <li>{@code transfers}, {@code concurrency}, {@code mode}, {@code accounts}, {@code amount_minor}, {@code seed},
 *       {@code key_prefix}, {@code endpoint}: the configuration echoed (concurrency is the requested value).</li>
 *   <li>{@code committed} (HTTP 201), {@code replayed} (HTTP 200), {@code insufficient} (422 with error
 *       insufficient_funds), {@code try_again} (503 with error try_again), {@code db_busy} (503 with error db_busy),
 *       {@code deadline} (any 504), {@code other} (everything else: any other status or error code, timeouts,
 *       connection errors). The seven keys partition the transfers.</li>
 *   <li>{@code errors_by_code}: every NON-success outcome by error code, sorted, e.g.
 *       {@code insufficient_funds=3,try_again=1}; a response without a parsable error code is counted as
 *       {@code http_<status>}, and no response as {@code timeout} or {@code connection_error}; {@code none} when
 *       there were no failures.</li>
 *   <li>{@code attempts_total}, {@code attempts_max}: sum and maximum of the response field {@code attempts} over
 *       COMMITTED (201) transfers only (replays and failures carry no attempt count); 0 when nothing committed.</li>
 *   <li>{@code elapsed_ms}: see start gate.</li>
 *   <li>{@code total_balance_minor}, {@code accounts_listed}: the sum of every {@code balanceMinor} and the number of
 *       accounts found in {@code GET /accounts} after the run ({@code unavailable} and 0 when that call failed or
 *       listed nothing).</li>
 *   <li>With {@code --expected-total}: {@code total_expected_minor} and {@code total_ok=true|false}
 *       ({@code false} when the total is unavailable).</li>
 * </ul>
 *
 * <p>Exit status: 0 when the run completed (even with business rejections or a failed total read), 2 on usage errors
 * (including a refused non-loopback target), 3 when {@code --expected-total} was given and {@code total_ok=false}.
 *
 * <p>Known limitations: a transfer that timed out client-side may still have committed on the server (the key is
 * unique per transfer, so this tool does not retry; the total read afterwards is the truth); the total is read once,
 * right after the last response, so late server-side work is not awaited; the tool does not itself prove the other
 * invariants (use {@code GET /audit/reconciliation}).
 */
public final class TransferClient {

    private static final String DEFAULT_BASE = "http://127.0.0.1:20301";
    private static final String BANNER = "# GENERATED / NOT EXECUTED tool; numbers appear only after you run it";
    // prefix + "-" + 5 digits must be 8..64 characters, so the prefix is 2..58 (the default prefix stays <= 40).
    private static final Pattern KEY_PREFIX = Pattern.compile("[A-Za-z0-9_-]{2,58}");
    private static final Pattern LAB_FIELD = Pattern.compile(
            "\"([A-Za-z][A-Za-z0-9]{0,31})\"\\s*:\\s*(?:\"[A-Za-z0-9_.-]{0,64}\"|-?\\d{1,9}|true|false)");
    private static final Set<String> RESERVED_FIELDS = Set.of("from", "to", "amountMinor");
    private static final Pattern BALANCE = Pattern.compile("\"balanceMinor\"\\s*:\\s*(-?\\d{1,15})");
    private static final int MAX_BODY_CHARS = 8_192;
    private static final int MAX_ACCOUNT_LIST_CHARS = 1 << 20;
    private static final int STATUS_TIMEOUT = -2;
    private static final int STATUS_CONNECTION_ERROR = -1;
    private static final int STATUS_INTERRUPTED = -3;

    private static final String[] USAGE = {
        "usage: TransferClient [--base URL] [--transfers 1..2000] [--concurrency 1..100]",
        "       [--mode same-direction|opposite|mixed|hot-account|random-pairs] [--accounts 2..20]",
        "       [--amount 1..100000000] [--lab-json '{\"strategy\":\"OPTIMISTIC\",\"gapMs\":200}']",
        "       [--seed N] [--key-prefix TEXT] [--timeout-ms 100..120000] [--expected-total MINOR]",
        "       --base defaults to " + DEFAULT_BASE + " and must be http://127.0.0.1:PORT, http://localhost:PORT",
        "       or http://[::1]:PORT. --lab-json sends to /lab/transfers (server needs lab mode).",
        "       exit status: 0 completed, 2 usage error, 3 --expected-total given and total_ok=false"
    };

    private record Config(String origin, int transfers, int concurrency, String mode, int accounts, long amount,
                          String labFields, long seed, String keyPrefix, long timeoutMs, boolean hasExpected,
                          long expectedTotal) {
    }

    /** One finished HTTP exchange; status is negative when no response arrived. */
    private record Outcome(int status, String body) {
    }

    private TransferClient() {
    }

    public static void main(String[] args) throws InterruptedException {
        if (Cli.wantsHelp(args)) {
            for (String line : USAGE) {
                System.out.println(line);
            }
            return;
        }
        Config config;
        try {
            config = parseConfig(args);
        } catch (IllegalArgumentException e) {
            System.err.println("error: " + e.getMessage());
            for (String line : USAGE) {
                System.err.println(line);
            }
            System.exit(2);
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

    // ------------------------------------------------------------------------------------------ configuration

    private static Config parseConfig(String[] args) {
        Cli cli = Cli.parse(args,
                Set.of("base", "transfers", "concurrency", "mode", "accounts", "amount", "lab-json", "seed",
                        "key-prefix", "timeout-ms", "expected-total"),
                Set.of());
        String origin = LoadGenerator.requireLoopback(cli.string("base", DEFAULT_BASE));
        int transfers = cli.integer("transfers", 100, 1, 2_000);
        int concurrency = cli.integer("concurrency", 10, 1, 100);
        String mode = cli.choice("mode", "same-direction",
                "same-direction", "opposite", "mixed", "hot-account", "random-pairs");
        int accounts = cli.integer("accounts", 2, 2, 20);
        long amount = cli.longValue("amount", 50_000L, 1L, 100_000_000L);
        String labFields = cli.has("lab-json") ? normaliseLabJson(cli.required("lab-json")) : null;
        long seed = cli.longValue("seed", 1L, Long.MIN_VALUE, Long.MAX_VALUE);
        String keyPrefix = cli.string("key-prefix", "tc-" + seed + "-" + Long.toHexString(System.nanoTime()));
        if (!KEY_PREFIX.matcher(keyPrefix).matches()) {
            throw new IllegalArgumentException("--key-prefix must be 2..58 characters of letters, digits, _ and -");
        }
        long timeoutMs = cli.integer("timeout-ms", 15_000, 100, 120_000);
        boolean hasExpected = cli.has("expected-total");
        long expectedTotal = cli.longValue("expected-total", 0L, 0L, 1_000_000_000_000L);
        return new Config(origin, transfers, concurrency, mode, accounts, amount, labFields, seed, keyPrefix,
                timeoutMs, hasExpected, expectedTotal);
    }

    /**
     * Validates {@code --lab-json} and returns the fields without surrounding braces. Deliberately strict because the
     * text is pasted into the request body without a JSON library: a flat list of {@code "name":value} pairs
     * (value = short string of {@code [A-Za-z0-9_.-]}, small integer, true or false), no nesting, no duplicate names, and
     * none of the names the tool sets itself ({@code from}, {@code to}, {@code amountMinor}). Rejected text is never echoed.
     */
    static String normaliseLabJson(String text) {
        String fields = text.strip();
        if (fields.startsWith("{") && fields.endsWith("}")) {
            fields = fields.substring(1, fields.length() - 1).strip();
        }
        if (fields.isEmpty()) {
            throw new IllegalArgumentException("--lab-json must contain at least one \"name\":value field");
        }
        Matcher matcher = LAB_FIELD.matcher(fields);
        Set<String> seen = new HashSet<>();
        int pos = 0;
        while (true) {
            matcher.region(pos, fields.length());
            if (!matcher.lookingAt()) {
                throw new IllegalArgumentException("--lab-json must be a flat list of \"name\":value fields"
                        + " (strings of letters, digits, _ . -, small integers, true or false)");
            }
            String name = matcher.group(1);
            if (RESERVED_FIELDS.contains(name)) {
                throw new IllegalArgumentException("--lab-json must not set from, to or amountMinor");
            }
            if (!seen.add(name)) {
                throw new IllegalArgumentException("--lab-json repeats a field name");
            }
            pos = matcher.end();
            while (pos < fields.length() && Character.isWhitespace(fields.charAt(pos))) {
                pos++;
            }
            if (pos == fields.length()) {
                break;
            }
            if (fields.charAt(pos) != ',') {
                throw new IllegalArgumentException("--lab-json fields must be separated by commas");
            }
            pos++;
            while (pos < fields.length() && Character.isWhitespace(fields.charAt(pos))) {
                pos++;
            }
            if (pos == fields.length()) {
                throw new IllegalArgumentException("--lab-json ends with a comma");
            }
        }
        return fields;
    }

    // ----------------------------------------------------------------------------------------------- the plan

    private static String accountId(int index) {
        return "ACC-" + (char) ('A' + index);
    }

    /** The (from, to) pair of every transfer, from {@code Random(seed)} only; computed before any thread starts. */
    private static String[][] plan(Config config) {
        Random random = new Random(config.seed());
        String[][] plan = new String[config.transfers()][2];
        for (int i = 0; i < plan.length; i++) {
            String from;
            String to;
            switch (config.mode()) {
                case "same-direction" -> {
                    from = accountId(0);
                    to = accountId(1);
                }
                case "opposite" -> {
                    boolean forward = i % 2 == 0;
                    from = accountId(forward ? 0 : 1);
                    to = accountId(forward ? 1 : 0);
                }
                case "mixed" -> {
                    boolean forward = random.nextBoolean();
                    from = accountId(forward ? 0 : 1);
                    to = accountId(forward ? 1 : 0);
                }
                case "hot-account" -> {
                    from = accountId(1 + random.nextInt(config.accounts() - 1));
                    to = accountId(0);
                }
                default -> {
                    // random-pairs: draw the target among the other accounts so the pair is always distinct.
                    int source = random.nextInt(config.accounts());
                    int target = random.nextInt(config.accounts() - 1);
                    if (target >= source) {
                        target++;
                    }
                    from = accountId(source);
                    to = accountId(target);
                }
            }
            plan[i][0] = from;
            plan[i][1] = to;
        }
        return plan;
    }

    // ------------------------------------------------------------------------------------------------ the run

    private static int run(Config config, HttpClient client) throws InterruptedException {
        String[][] plan = plan(config);
        int total = config.transfers();
        Outcome[] outcomes = new Outcome[total];
        int workers = Math.min(config.concurrency(), total);
        AtomicInteger next = new AtomicInteger();
        AtomicBoolean interrupted = new AtomicBoolean();
        CountDownLatch ready = new CountDownLatch(workers);
        CountDownLatch go = new CountDownLatch(1);
        Thread[] threads = new Thread[workers];
        long startNanos = 0L;
        try {
            for (int w = 0; w < workers; w++) {
                threads[w] = new Thread(() -> {
                    ready.countDown();
                    try {
                        go.await();
                        while (!interrupted.get()) {
                            int index = next.getAndIncrement();
                            if (index >= total) {
                                return;
                            }
                            // Each index is written by exactly one worker; Thread.join below makes the writes visible.
                            outcomes[index] = send(client,
                                    transferRequest(config, index, plan[index][0], plan[index][1]));
                        }
                    } catch (InterruptedException e) {
                        interrupted.set(true);
                        Thread.currentThread().interrupt();
                    }
                }, "transfer-worker-" + w);
                // Daemon: a worker stuck in a request can never keep the JVM alive after main has failed or finished.
                threads[w].setDaemon(true);
                threads[w].start();
            }
            if (!ready.await(30, TimeUnit.SECONDS)) {
                System.err.println("warning: not every worker reached the start gate within 30 s; releasing anyway");
            }
        } finally {
            // Always open the gate, even when a thread failed to start or the wait was interrupted: started workers wait on it.
            startNanos = System.nanoTime();
            go.countDown();
        }
        for (Thread thread : threads) {
            thread.join();
        }
        long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L;

        // Tally.
        int committed = 0;
        int replayed = 0;
        int insufficient = 0;
        int tryAgain = 0;
        int dbBusy = 0;
        int deadline = 0;
        int other = 0;
        long attemptsTotal = 0;
        long attemptsMax = 0;
        Map<String, Integer> errorsByCode = new TreeMap<>();
        for (Outcome outcome : outcomes) {
            if (outcome == null) {
                other++;
                errorsByCode.merge("not_sent", 1, Integer::sum);
                continue;
            }
            int status = outcome.status();
            if (status == 201) {
                committed++;
                String attempts = jsonNumber(outcome.body(), "attempts");
                if (attempts != null) {
                    long value = Long.parseLong(attempts);
                    attemptsTotal += value;
                    attemptsMax = Math.max(attemptsMax, value);
                }
                continue;
            }
            if (status == 200) {
                replayed++;
                continue;
            }
            String error = jsonString(outcome.body(), "error");
            String code;
            if (status == STATUS_TIMEOUT) {
                code = "timeout";
            } else if (status == STATUS_CONNECTION_ERROR) {
                code = "connection_error";
            } else if (status == STATUS_INTERRUPTED) {
                code = "interrupted";
            } else {
                code = error != null ? error : "http_" + status;
            }
            errorsByCode.merge(code, 1, Integer::sum);
            if (status == 422 && "insufficient_funds".equals(error)) {
                insufficient++;
            } else if (status == 503 && "try_again".equals(error)) {
                tryAgain++;
            } else if (status == 503 && "db_busy".equals(error)) {
                dbBusy++;
            } else if (status == 504) {
                deadline++;
            } else {
                other++;
            }
        }

        Long totalBalance = null;
        int accountsListed = 0;
        Outcome listing = send(client, accountsRequest(config));
        if (listing.status() == 200) {
            Matcher matcher = BALANCE.matcher(listing.body());
            long sum = 0;
            while (matcher.find()) {
                sum += Long.parseLong(matcher.group(1));
                accountsListed++;
            }
            if (accountsListed > 0) {
                totalBalance = sum;
            }
        }

        // Output: sorted keys, stable names.
        Map<String, String> out = new TreeMap<>();
        out.put("transfers", Integer.toString(total));
        out.put("concurrency", Integer.toString(config.concurrency()));
        out.put("mode", config.mode());
        out.put("accounts", Integer.toString(config.accounts()));
        out.put("amount_minor", Long.toString(config.amount()));
        out.put("seed", Long.toString(config.seed()));
        out.put("key_prefix", config.keyPrefix());
        out.put("endpoint", endpoint(config));
        out.put("committed", Integer.toString(committed));
        out.put("replayed", Integer.toString(replayed));
        out.put("insufficient", Integer.toString(insufficient));
        out.put("try_again", Integer.toString(tryAgain));
        out.put("db_busy", Integer.toString(dbBusy));
        out.put("deadline", Integer.toString(deadline));
        out.put("other", Integer.toString(other));
        out.put("errors_by_code", joinCodes(errorsByCode));
        out.put("attempts_total", Long.toString(attemptsTotal));
        out.put("attempts_max", Long.toString(attemptsMax));
        out.put("elapsed_ms", Long.toString(elapsedMs));
        out.put("total_balance_minor", totalBalance == null ? "unavailable" : Long.toString(totalBalance));
        out.put("accounts_listed", Integer.toString(accountsListed));
        boolean totalOk = true;
        if (config.hasExpected()) {
            totalOk = totalBalance != null && totalBalance == config.expectedTotal();
            out.put("total_expected_minor", Long.toString(config.expectedTotal()));
            out.put("total_ok", Boolean.toString(totalOk));
        }
        System.out.println(BANNER);
        for (Map.Entry<String, String> entry : out.entrySet()) {
            System.out.println(entry.getKey() + "=" + entry.getValue());
        }
        return totalOk ? 0 : 3;
    }

    private static String joinCodes(Map<String, Integer> errorsByCode) {
        if (errorsByCode.isEmpty()) {
            return "none";
        }
        List<String> parts = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : errorsByCode.entrySet()) {
            parts.add(entry.getKey() + "=" + entry.getValue());
        }
        return String.join(",", parts);
    }

    // ---------------------------------------------------------------------------------------------- requests

    private static String endpoint(Config config) {
        return config.labFields() == null ? "/transfers" : "/lab/transfers";
    }

    /** Key = prefix + "-" + 5-digit index: 8..64 characters of [A-Za-z0-9_-] for every legal prefix (2..58). */
    private static String keyFor(Config config, int index) {
        return config.keyPrefix() + "-" + String.format(Locale.ROOT, "%05d", index);
    }

    private static HttpRequest transferRequest(Config config, int index, String from, String to) {
        StringBuilder body = new StringBuilder(128)
                .append("{\"from\":\"").append(from)
                .append("\",\"to\":\"").append(to)
                .append("\",\"amountMinor\":").append(config.amount());
        if (config.labFields() != null) {
            body.append(',').append(config.labFields());
        }
        body.append('}');
        return HttpRequest.newBuilder(URI.create(config.origin() + endpoint(config)))
                .timeout(Duration.ofMillis(config.timeoutMs()))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .header("Idempotency-Key", keyFor(config, index))
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();
    }

    private static HttpRequest accountsRequest(Config config) {
        return HttpRequest.newBuilder(URI.create(config.origin() + "/accounts"))
                .timeout(Duration.ofMillis(config.timeoutMs()))
                .header("Accept", "application/json")
                .GET()
                .build();
    }

    /** Sends one request; throws only for interruption. No response means a negative status. */
    private static Outcome send(HttpClient client, HttpRequest request) throws InterruptedException {
        try {
            HttpResponse<String> response = client.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            String body = response.body();
            if (body == null) {
                body = "";
            } else if (body.length() > MAX_ACCOUNT_LIST_CHARS) {
                body = body.substring(0, MAX_ACCOUNT_LIST_CHARS);
            }
            // Transfer responses are tiny; keep the cap tight for them (the account list may be longer).
            if (!"GET".equals(request.method()) && body.length() > MAX_BODY_CHARS) {
                body = body.substring(0, MAX_BODY_CHARS);
            }
            return new Outcome(response.statusCode(), body);
        } catch (HttpTimeoutException e) {
            return new Outcome(STATUS_TIMEOUT, "");
        } catch (IOException | RuntimeException e) {
            return new Outcome(STATUS_CONNECTION_ERROR, "");
        }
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

    /** Digits of {@code "key":123} (optionally negative), or null. */
    private static String jsonNumber(String body, String key) {
        return extract(body, key, "(-?\\d{1,18})");
    }
}
`````

## `src/main/java/com/senior/pocketbank/port/AuditEngine.java`

`````java
package com.senior.pocketbank.port;

import java.util.List;
import java.util.Optional;

import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.LedgerEntry;
import com.senior.pocketbank.domain.Reconciliation;

/** Read side used by the account and audit endpoints. Reads never take row locks. */
public interface AuditEngine {

    /** All accounts ordered by id. */
    List<Account> accounts();

    Optional<Account> account(String id);

    /** Newest first; {@code limit} is already validated to 1..200. */
    List<LedgerEntry> ledger(String accountId, int limit);

    /** Checks INV-TOTAL, INV-LEDGER and INV-PAIRED from the stored data (a consistent read; see the brief). */
    Reconciliation reconcile();
}
`````

## `src/main/java/com/senior/pocketbank/port/FixtureEngine.java`

`````java
package com.senior.pocketbank.port;

/** Deterministic fixture used at startup (when empty) and by the guarded admin reset. */
public interface FixtureEngine {

    /** True when no account exists yet. */
    boolean isEmpty();

    /**
     * Truncates the ledger and transfers of THIS schema or database only, then upserts ACC-A, ACC-B, ACC-C, ... (up to
     * {@code accounts}) with {@code balanceMinor} as balance and opening balance, version 0, and removes any account beyond
     * that count. Holders are fixed fictional names ("Asha Rao", "Bala Iyer", then "Holder C", "Holder D", ...).
     */
    void reset(long balanceMinor, int accounts);
}
`````

## `src/main/java/com/senior/pocketbank/port/TransferEngine.java`

`````java
package com.senior.pocketbank.port;

import java.util.Set;

import com.senior.pocketbank.domain.Strategy;
import com.senior.pocketbank.domain.TransferCommand;
import com.senior.pocketbank.domain.TransferOptions;
import com.senior.pocketbank.domain.TransferResult;

/**
 * The write path of one persistence adapter. {@link #transfer} performs exactly ONE attempt in ONE transaction (or, for the
 * MongoDB non-transactional lab option, two plain writes) and never retries: the retry policy lives in the service so that it
 * is identical for every adapter.
 *
 * <p>Contract:
 * <ul>
 *   <li>An existing idempotency key with the same from/to/amount returns the stored result with {@code replayed=true}; with a
 *       different from/to/amount it throws {@code IdempotencyConflictException}. A concurrent insert of the same key must end
 *       the same way (re-read after the unique violation), never as an error.</li>
 *   <li>Unknown account: {@code UnknownAccountException}. Not enough money: {@code InsufficientFundsException}, nothing written.</li>
 *   <li>Failures that leave nothing committed and may succeed later are thrown as {@code RetryableTransferException}.</li>
 *   <li>{@code InjectedFailureException} is thrown at {@code options.failAt()} inside the transaction (rollback of every leg).</li>
 *   <li>An option the adapter cannot honour: {@code UnsupportedOptionException}, before anything is written.</li>
 * </ul>
 */
public interface TransferEngine {

    TransferResult transfer(TransferCommand command, TransferOptions options);

    /** Adapter name: jdbc, jpa or mongo. */
    String name();

    Set<Strategy> supportedStrategies();

    boolean supportsNonTransactional();
}
`````

## `src/main/java/com/senior/pocketbank/service/AuditService.java`

`````java
package com.senior.pocketbank.service;

import java.util.List;

import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;

import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.LedgerEntry;
import com.senior.pocketbank.domain.Reconciliation;
import com.senior.pocketbank.domain.UnknownAccountException;
import com.senior.pocketbank.port.AuditEngine;

/**
 * Read side for accounts, ledger and the auditor's reconciliation; turns "not found" into the domain exception.
 * {@code @DependsOn("engineConfig")} makes a bad {@code pocketbank.persistence} fail with EngineConfig's clear message first.
 */
@Service
@DependsOn("engineConfig")
public class AuditService {

    private final AuditEngine audit;

    public AuditService(AuditEngine audit) {
        this.audit = audit;
    }

    public List<Account> accounts() {
        return audit.accounts();
    }

    public Account account(String id) {
        return audit.account(id).orElseThrow(() -> new UnknownAccountException("unknown account: " + id));
    }

    /** Newest first; {@code limit} must already be validated to 1..200. Unknown account: {@link UnknownAccountException}. */
    public List<LedgerEntry> ledger(String accountId, int limit) {
        account(accountId);
        return audit.ledger(accountId, limit);
    }

    public Reconciliation reconcile() {
        return audit.reconcile();
    }
}
`````

## `src/main/java/com/senior/pocketbank/service/FixtureService.java`

`````java
package com.senior.pocketbank.service;

import java.util.logging.Logger;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.DependsOn;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import com.senior.pocketbank.config.PocketBankProperties;
import com.senior.pocketbank.port.FixtureEngine;

/**
 * The deterministic fixture. Startup seeding runs only when the accounts table is EMPTY, so a restart never resets balances.
 * {@link #reset} is the explicit, destructive reset of THIS schema or database; it is reachable only through the token-protected
 * admin endpoint, which also demands the exact confirmation value.
 * {@code @DependsOn("engineConfig")} makes a bad {@code pocketbank.persistence} fail with EngineConfig's clear message first.
 */
@Service
@DependsOn("engineConfig")
public class FixtureService {

    public static final long MAX_BALANCE_MINOR = 100_000_000L;
    public static final int MIN_ACCOUNTS = 2;
    public static final int MAX_ACCOUNTS = 20;

    private static final Logger LOG = Logger.getLogger(FixtureService.class.getName());

    private final FixtureEngine fixture;
    private final PocketBankProperties props;

    public FixtureService(FixtureEngine fixture, PocketBankProperties props) {
        this.fixture = fixture;
        this.props = props;
    }

    /** Seeds ACC-A and ACC-B (and more when configured) once the application is ready, if nothing exists yet. */
    @EventListener(ApplicationReadyEvent.class)
    public void seedIfEmpty() {
        if (fixture.isEmpty()) {
            fixture.reset(props.fixture().balanceMinor(), props.fixture().accounts());
            LOG.info("fixture seeded: accounts=" + props.fixture().accounts()
                    + " balanceMinor=" + props.fixture().balanceMinor());
        } else {
            LOG.info("fixture already present, left unchanged");
        }
    }

    /** Destructive reset; the caller has already validated the ranges (an out-of-range value is an IllegalArgumentException). */
    public void reset(long balanceMinor, int accounts) {
        if (balanceMinor < 0L || balanceMinor > MAX_BALANCE_MINOR || accounts < MIN_ACCOUNTS || accounts > MAX_ACCOUNTS) {
            throw new IllegalArgumentException("balanceMinor must be 0.." + MAX_BALANCE_MINOR + " and accounts "
                    + MIN_ACCOUNTS + ".." + MAX_ACCOUNTS);
        }
        fixture.reset(balanceMinor, accounts);
    }
}
`````

## `src/main/java/com/senior/pocketbank/service/RetryPolicy.java`

`````java
package com.senior.pocketbank.service;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Pure arithmetic of the retry policy: exponential backoff ceiling with full jitter. Static and free of Spring so tests can call
 * it directly.
 *
 * <p>Full jitter: the wait before the next attempt is a uniform random number in {@code [0, ceiling]} where
 * {@code ceiling = min(maxMs, baseMs * 2^(attempt-1))}. Randomising the whole interval (not just adding a little noise) spreads
 * competing transactions apart, which is what breaks a retry storm on a hot row.
 */
public final class RetryPolicy {

    private RetryPolicy() {
    }

    /**
     * {@code min(maxMs, baseMs * 2^(attempt-1))} without overflow.
     *
     * @param attempt the attempt that just failed, starting at 1
     * @throws IllegalArgumentException when {@code attempt < 1}
     */
    public static long backoffCeilingMs(int attempt, long baseMs, long maxMs) {
        if (attempt < 1) {
            throw new IllegalArgumentException("attempt must be >= 1, was " + attempt);
        }
        if (baseMs <= 0L || maxMs <= 0L) {
            return 0L;
        }
        long ceiling = Math.min(baseMs, maxMs);
        for (int i = 1; i < attempt && ceiling < maxMs; i++) {
            // doubling would reach or pass maxMs: stop at maxMs instead of risking overflow
            ceiling = ceiling > maxMs / 2L ? maxMs : ceiling * 2L;
        }
        return Math.min(ceiling, maxMs);
    }

    /** Uniform random number between 0 and {@code ceilingMs}, both inclusive. */
    public static long jitterMs(long ceilingMs) {
        if (ceilingMs <= 0L) {
            return 0L;
        }
        if (ceilingMs == Long.MAX_VALUE) {
            return ThreadLocalRandom.current().nextLong(Long.MAX_VALUE);
        }
        return ThreadLocalRandom.current().nextLong(0L, ceilingMs + 1L);
    }
}
`````

## `src/main/java/com/senior/pocketbank/service/TransferMetrics.java`

`````java
package com.senior.pocketbank.service;

import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Component;

import com.senior.pocketbank.domain.RetryableTransferException;

/**
 * Process-wide transfer counters (lock-free {@link AtomicLong}s). They are evidence for the scenarios, not a metrics system:
 * they reset on {@code POST /admin/stats/reset} and when the process restarts.
 *
 * <ul>
 *   <li>{@code attempts}: every call of the engine, including retries;</li>
 *   <li>{@code committed}: transfers that moved money; {@code replayed}: answered from a known idempotency key;</li>
 *   <li>{@code retries}: attempts that were scheduled again after a retryable failure;</li>
 *   <li>one counter per retryable kind; {@code exhausted}: retry budget used up (503 try_again);</li>
 *   <li>{@code insufficientFunds}, {@code injectedFailures}: terminal business and lab outcomes.</li>
 * </ul>
 */
@Component
public class TransferMetrics {

    /** Immutable view in the exact JSON field order of {@code GET /admin/stats}. */
    public record Snapshot(
            long attempts, long committed, long replayed, long retries, long insufficientFunds, long serializationFailures,
            long deadlocks, long versionConflicts, long lockTimeouts, long mongoTransient, long exhausted,
            long injectedFailures) {
    }

    private final AtomicLong attempts = new AtomicLong();
    private final AtomicLong committed = new AtomicLong();
    private final AtomicLong replayed = new AtomicLong();
    private final AtomicLong retries = new AtomicLong();
    private final AtomicLong insufficientFunds = new AtomicLong();
    private final AtomicLong serializationFailures = new AtomicLong();
    private final AtomicLong deadlocks = new AtomicLong();
    private final AtomicLong versionConflicts = new AtomicLong();
    private final AtomicLong lockTimeouts = new AtomicLong();
    private final AtomicLong mongoTransient = new AtomicLong();
    private final AtomicLong exhausted = new AtomicLong();
    private final AtomicLong injectedFailures = new AtomicLong();

    void attempt() {
        attempts.incrementAndGet();
    }

    void committed() {
        committed.incrementAndGet();
    }

    void replayed() {
        replayed.incrementAndGet();
    }

    void retry() {
        retries.incrementAndGet();
    }

    void insufficientFunds() {
        insufficientFunds.incrementAndGet();
    }

    void injectedFailure() {
        injectedFailures.incrementAndGet();
    }

    void exhausted() {
        exhausted.incrementAndGet();
    }

    /** Counts one retryable failure under its kind. */
    void retryable(RetryableTransferException.Kind kind) {
        switch (kind) {
            case SERIALIZATION -> serializationFailures.incrementAndGet();
            case DEADLOCK -> deadlocks.incrementAndGet();
            case VERSION_CONFLICT -> versionConflicts.incrementAndGet();
            case LOCK_TIMEOUT -> lockTimeouts.incrementAndGet();
            case MONGO_TRANSIENT -> mongoTransient.incrementAndGet();
        }
    }

    public Snapshot snapshot() {
        return new Snapshot(
                attempts.get(), committed.get(), replayed.get(), retries.get(), insufficientFunds.get(),
                serializationFailures.get(), deadlocks.get(), versionConflicts.get(), lockTimeouts.get(),
                mongoTransient.get(), exhausted.get(), injectedFailures.get());
    }

    /** Zeroes every counter. */
    public void reset() {
        attempts.set(0L);
        committed.set(0L);
        replayed.set(0L);
        retries.set(0L);
        insufficientFunds.set(0L);
        serializationFailures.set(0L);
        deadlocks.set(0L);
        versionConflicts.set(0L);
        lockTimeouts.set(0L);
        mongoTransient.set(0L);
        exhausted.set(0L);
        injectedFailures.set(0L);
    }
}
`````

## `src/main/java/com/senior/pocketbank/service/TransferService.java`

`````java
package com.senior.pocketbank.service;

import java.util.logging.Level;
import java.util.logging.Logger;

import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;

import com.senior.pocketbank.config.PocketBankProperties;
import com.senior.pocketbank.domain.InjectedFailureException;
import com.senior.pocketbank.domain.InsufficientFundsException;
import com.senior.pocketbank.domain.RetryableTransferException;
import com.senior.pocketbank.domain.TransferCommand;
import com.senior.pocketbank.domain.TransferOptions;
import com.senior.pocketbank.domain.TransferResult;
import com.senior.pocketbank.port.TransferEngine;

/**
 * Runs transfers through the active {@link TransferEngine} with the ONE retry policy shared by every adapter.
 *
 * <p>At most {@code pocketbank.retry.max-attempts} attempts. Only {@link RetryableTransferException} is retried; between attempts
 * the thread sleeps a full-jitter backoff ({@link RetryPolicy}). Business errors ({@code InsufficientFundsException},
 * {@code UnknownAccountException}, {@code IdempotencyConflictException}), {@link InjectedFailureException} and unknown exceptions
 * are not retried. When the attempts are used up, the last {@link RetryableTransferException} is rethrown (the exception handler
 * answers 503 {@code try_again}); money did NOT move, and the same Idempotency-Key may be retried safely.
 *
 * <p>The worst-case time of one request is about {@code maxAttempts * (transaction timeout + backoff ceiling)}: 5 attempts of at
 * most 5 s plus backoff waits of at most 10, 20, 40 and 80 ms after attempts 1 to 4 (150 ms in total; the 200 ms cap is only
 * reached from attempt 6 on) with the defaults, plus any connection waits, PREDICTED from the settings, not measured. This class maps nothing
 * to HTTP.
 *
 * <p>{@code @DependsOn("engineConfig")}: the startup validation must run (and refuse a bad configuration with a clear
 * IllegalStateException) BEFORE Spring tries to inject a {@link TransferEngine}; with an unknown persistence value no engine
 * bean exists and the injection failure would otherwise hide the real reason.
 */
@Service
@DependsOn("engineConfig")
public class TransferService {

    private static final Logger LOG = Logger.getLogger(TransferService.class.getName());

    private final TransferEngine engine;
    private final PocketBankProperties props;
    private final TransferMetrics metrics;

    public TransferService(TransferEngine engine, PocketBankProperties props, TransferMetrics metrics) {
        this.engine = engine;
        this.props = props;
        this.metrics = metrics;
        // Fail at startup, with the real reason, instead of answering 400 unsupported_option to every production transfer.
        if (!engine.supportedStrategies().contains(props.transfer().strategy())) {
            throw new IllegalStateException("pocketbank.transfer.strategy=" + props.transfer().strategy()
                    + " is not supported by the " + engine.name() + " adapter (supported: " + engine.supportedStrategies()
                    + "); choose a supported default strategy or another pocketbank.persistence");
        }
    }

    /** Runs the transfer with retry; the returned result carries the number of attempts that were needed. */
    public TransferResult transfer(TransferCommand command, TransferOptions options) {
        int maxAttempts = props.retry().maxAttempts();
        for (int attempt = 1; ; attempt++) {
            metrics.attempt();
            try {
                TransferResult result = engine.transfer(command, options);
                if (result.replayed()) {
                    metrics.replayed();
                } else {
                    metrics.committed();
                }
                return result.withAttempts(attempt);
            } catch (RetryableTransferException e) {
                metrics.retryable(e.kind());
                if (attempt >= maxAttempts) {
                    metrics.exhausted();
                    LOG.log(Level.WARNING, "transfer attempts exhausted after " + attempt + " attempts, last cause: " + e.kind());
                    throw e;
                }
                metrics.retry();
                backoff(attempt);
            } catch (InsufficientFundsException e) {
                metrics.insufficientFunds();
                throw e;
            } catch (InjectedFailureException e) {
                metrics.injectedFailure();
                throw e;
            }
        }
    }

    /** The options of the production endpoint, built from the application properties (never unsafe unless lab mode is on). */
    public TransferOptions defaultOptions() {
        PocketBankProperties.Transfer transfer = props.transfer();
        return TransferOptions.defaults(transfer.strategy(), transfer.isolation(), transfer.lockOrder());
    }

    public TransferEngine engine() {
        return engine;
    }

    public TransferMetrics metrics() {
        return metrics;
    }

    private void backoff(int attempt) {
        long ceiling = RetryPolicy.backoffCeilingMs(attempt, props.retry().baseBackoffMs(), props.retry().maxBackoffMs());
        long waitMs = RetryPolicy.jitterMs(ceiling);
        if (waitMs <= 0L) {
            return;
        }
        try {
            Thread.sleep(waitMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted while waiting to retry a transfer", e);
        }
    }
}
`````

## `src/main/resources/application.properties`

`````properties
# PocketBank (Week 03) defaults. GENERATED / NOT EXECUTED. Secure by default: loopback only, admin and lab endpoints off,
# tight actuator exposure, no secret in this file (passwords and tokens come only from the environment).
# Every value can be overridden by an environment variable through Spring relaxed binding, for example
# POCKETBANK_PERSISTENCE=jpa or SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE=2. "PB_" is NOT a Spring prefix: only the two
# placeholders below (PB_DB_PASSWORD, PB_ADMIN_TOKEN) and PB_DB_URL read PB_* variables explicitly.
spring.application.name=pocketbank

# --- HTTP server: loopback only (never exposed beyond this machine) -------------------------------------------------
server.address=127.0.0.1
server.port=20301
server.tomcat.threads.max=200
server.tomcat.accept-count=100
server.tomcat.max-connections=2000
server.tomcat.connection-timeout=10s
server.tomcat.max-http-form-post-size=16KB
server.max-http-request-header-size=16KB
# Platform threads on purpose: the lab compares pool arithmetic, not virtual-thread behaviour (that was Week 02).
spring.threads.virtual.enabled=false

# --- PostgreSQL: real database started by scripts/db-up.sh; the password only ever comes from the environment ------
# The JDBC DataSource also starts when pocketbank.persistence=mongo: PostgreSQL stays up in the Compose stack and the
# schema is initialised either way (the Mongo adapter simply does not use it).
spring.datasource.url=${PB_DB_URL:jdbc:postgresql://127.0.0.1:20302/pocketbank?currentSchema=pocketbank}
spring.datasource.username=pocketbank_app
spring.datasource.password=${PB_DB_PASSWORD:}
spring.datasource.hikari.pool-name=pocketbank
spring.datasource.hikari.maximum-pool-size=10
spring.datasource.hikari.minimum-idle=10
# No connection within 1 s -> 503 db_busy (a waiting request is cheaper to reject than to queue without bound).
# The tests run with this same 1 s value and tolerate 503 db_busy in the 40-60 thread tests (17 section 8 item 49).
spring.datasource.hikari.connection-timeout=1000
spring.datasource.hikari.initialization-fail-timeout=10000
# Applied to every new pooled connection. statement_timeout 5 s -> SQLSTATE 57014 -> 504 deadline_exceeded;
# lock_timeout 3 s -> SQLSTATE 55P03 -> retryable LOCK_TIMEOUT, then 503. Inside a Spring transaction the transaction
# timeout (pocketbank.transaction-timeout-seconds) additionally bounds each attempt. Check C-20.
spring.datasource.hikari.connection-init-sql=SET statement_timeout = 5000; SET lock_timeout = 3000

# --- Schema: idempotent script executed at every start (no Flyway: ADR-016) -------------------------------------------
spring.sql.init.mode=always
spring.sql.init.schema-locations=classpath:db/schema.sql

# --- JPA: comparison adapter only; the schema is owned by schema.sql, Hibernate never changes it ----------------------
spring.jpa.hibernate.ddl-auto=none
# No lazy loading in views: an HTTP request never keeps an EntityManager (and its connection) open after the controller.
spring.jpa.open-in-view=false

# --- Actuator: health and metrics only -------------------------------------------------------------------------------
management.endpoints.web.exposure.include=health,metrics
management.endpoint.health.show-details=never

# --- Logging: minimal (the application logs rejected or unexpected events itself) -------------------------------------
logging.level.root=INFO
logging.level.org.springframework=WARN
logging.level.org.hibernate=WARN
logging.level.com.zaxxer.hikari=WARN
logging.level.org.mongodb.driver=WARN
logging.level.com.senior.pocketbank=INFO

# --- Application ------------------------------------------------------------------------------------------------------
# Which adapter writes transfers: jdbc (default) | jpa | mongo. Chosen at start; one application instance at a time.
pocketbank.persistence=jdbc
# Default strategy / isolation / lock order of POST /transfers. UNSAFE_READ_MODIFY_WRITE and lock-order=REQUEST are refused at
# startup unless pocketbank.lab.enabled=true (EngineConfig).
pocketbank.transfer.strategy=CONDITIONAL_UPDATE
pocketbank.transfer.isolation=READ_COMMITTED
pocketbank.transfer.lock-order=ID
# Upper bound of one transfer ATTEMPT (Spring transaction timeout, seconds). It overrides the JDBC query timeout inside a transaction.
pocketbank.transaction-timeout-seconds=5
# Retry of RetryableTransferException only: at most max-attempts attempts, full-jitter backoff between them
# random(0, min(max-backoff-ms, base-backoff-ms * 2^(attempt-1))).
pocketbank.retry.max-attempts=5
pocketbank.retry.base-backoff-ms=10
pocketbank.retry.max-backoff-ms=200
# Fixture seeded at startup ONLY when the accounts table is empty: balance in minor units (paise), number of accounts (2..20).
pocketbank.fixture.balance-minor=1000000
pocketbank.fixture.accounts=2
# Lab endpoints (/lab/**) and unsafe defaults exist only when true. Loopback only, no token (see ADR-014).
pocketbank.lab.enabled=false
# Empty token = admin endpoints answer 503 admin_disabled. The scripts generate a random token into .run/ and pass it by environment.
pocketbank.admin.token=${PB_ADMIN_TOKEN:}
# MongoDB variant (UNVERIFIED, checks C-13/C-14). The root password is NOT part of the URI: it is read from PB_MONGO_ROOT_PASSWORD
# by the Mongo adapter and handed to the driver through a credential object.
pocketbank.mongo.uri=mongodb://pb_mongo_admin@127.0.0.1:20303/?authSource=admin&directConnection=true
pocketbank.mongo.database=pocketbank
# Authentication database of the Mongo root user (read by MongoConfig through @Value, not part of the URI that may be logged).
pocketbank.mongo.auth-source=admin
`````

## `src/main/resources/db/lab/plan-lab.sql`

`````sql
-- PocketBank query-plan lab. GENERATED / NOT EXECUTED. Run by scripts/seed-plan-lab.sh as pocketbank_app (never run automatically).
-- LAB-ONLY FILE: it DROPs and re-creates its two tables so that it can be run again; it never touches the application tables.
-- Deterministic: no random(); every value is arithmetic on the generate_series value, so two runs build identical data.
--
-- Both tables hold 100000 rows spread over 1000 account ids (PL-0001 .. PL-1000, 100 rows each, interleaved by id).
-- plan_entries_noidx has no index (the planner can only Seq Scan); plan_entries_idx has the btree index below, which matches
-- the statement  SELECT ... WHERE account_id = :a ORDER BY id DESC LIMIT :limit.

DROP TABLE IF EXISTS plan_entries_noidx;
DROP TABLE IF EXISTS plan_entries_idx;

CREATE TABLE plan_entries_noidx (
    id           bigint,
    account_id   text,
    amount_minor bigint,
    created_at   timestamptz
);

CREATE TABLE plan_entries_idx (
    id           bigint,
    account_id   text,
    amount_minor bigint,
    created_at   timestamptz
);

INSERT INTO plan_entries_noidx (id, account_id, amount_minor, created_at)
SELECT g,
       'PL-' || lpad((((g - 1) % 1000) + 1)::text, 4, '0'),
       100 + (g % 9973),
       timestamptz '2025-01-01 00:00:00+00' + (g * interval '1 second')
  FROM generate_series(1, 100000) AS g;

INSERT INTO plan_entries_idx (id, account_id, amount_minor, created_at)
SELECT id, account_id, amount_minor, created_at FROM plan_entries_noidx;

CREATE INDEX plan_entries_idx_account ON plan_entries_idx (account_id, id DESC);

ANALYZE plan_entries_noidx;
ANALYZE plan_entries_idx;
`````

## `src/main/resources/db/schema.sql`

`````sql
-- PocketBank schema. GENERATED / NOT EXECUTED. Executed at every start by spring.sql.init.mode=always, so every statement is idempotent.
-- The target schema is chosen by the JDBC URL (currentSchema=pocketbank, or pocketbank_test for the tests); the schemas and the
-- pocketbank_app role are created by db/init/10-roles-and-schemas.sh when the Compose database is first initialised.
-- All money is simulated: bigint minor units (paise) of INR, never floating point.
--
-- Script-splitting note: Spring splits this file at the semicolon and does not understand dollar quoting, so the trigger
-- function body below is written as an ordinary single-quoted string (quotes doubled) instead of a dollar-quoted block.
-- Keep this file free of backslashes for the same reason.

-- Accounts hold the balance PROJECTION; the ledger is the source of truth (INV-LEDGER checks the two agree).
CREATE TABLE IF NOT EXISTS accounts (
    id            text        PRIMARY KEY CHECK (id ~ '^[A-Za-z0-9-]{1,32}$'),
    holder        text        NOT NULL,
    currency      text        NOT NULL DEFAULT 'INR' CHECK (currency = 'INR'),
    balance_minor bigint      NOT NULL CHECK (balance_minor >= 0),
    opening_minor bigint      NOT NULL CHECK (opening_minor >= 0),
    version       bigint      NOT NULL DEFAULT 0,
    updated_at    timestamptz NOT NULL
);

-- The unique constraint is named explicitly: the engine recognises an idempotency race by this exact name (INV-ONCE).
CREATE TABLE IF NOT EXISTS transfers (
    id              uuid        PRIMARY KEY,
    idempotency_key text        NOT NULL,
    from_account    text        NOT NULL REFERENCES accounts (id),
    to_account      text        NOT NULL REFERENCES accounts (id),
    amount_minor    bigint      NOT NULL CHECK (amount_minor > 0),
    created_at      timestamptz NOT NULL,
    CONSTRAINT transfers_idempotency_key_key UNIQUE (idempotency_key),
    CHECK (from_account <> to_account)
);

CREATE TABLE IF NOT EXISTS ledger_entries (
    id                  bigserial   PRIMARY KEY,
    transfer_id         uuid        NOT NULL REFERENCES transfers (id),
    account_id          text        NOT NULL REFERENCES accounts (id),
    direction           text        NOT NULL CHECK (direction IN ('DEBIT', 'CREDIT')),
    amount_minor        bigint      NOT NULL CHECK (amount_minor > 0),
    balance_after_minor bigint      NOT NULL CHECK (balance_after_minor >= 0),
    created_at          timestamptz NOT NULL,
    UNIQUE (transfer_id, direction)
);

-- Statement history of one account, newest first (GET /accounts/{id}/ledger).
CREATE INDEX IF NOT EXISTS ledger_entries_account ON ledger_entries (account_id, id DESC);

-- INV-IMMUTABLE guard: ledger_entries and transfers are append-only for UPDATE and DELETE (SQLSTATE P0001).
-- TRUNCATE is NOT blocked by a row trigger: only the owner role can truncate, and only the fixture reset does. This is a guard,
-- not an audit-grade control (it cannot stop the superuser or the schema owner).
CREATE OR REPLACE FUNCTION pb_ledger_immutable() RETURNS trigger LANGUAGE plpgsql AS '
BEGIN
    RAISE EXCEPTION ''% is append-only'', TG_TABLE_NAME USING ERRCODE = ''P0001'';
END;
';

CREATE OR REPLACE TRIGGER ledger_entries_append_only
    BEFORE UPDATE OR DELETE ON ledger_entries
    FOR EACH ROW EXECUTE FUNCTION pb_ledger_immutable();

CREATE OR REPLACE TRIGGER transfers_append_only
    BEFORE UPDATE OR DELETE ON transfers
    FOR EACH ROW EXECUTE FUNCTION pb_ledger_immutable();

-- Lab only: used by the write-skew probe (/lab/isolation-probe). Deliberately NO per-row check: the rule "the sum must stay
-- >= 0" is enforced by the two competing transactions, which is exactly what write skew breaks.
CREATE TABLE IF NOT EXISTS lab_joint (
    id            text   PRIMARY KEY,
    balance_minor bigint NOT NULL
);
`````

