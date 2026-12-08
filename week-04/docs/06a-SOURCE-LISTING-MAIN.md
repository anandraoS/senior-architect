# Source listing A - build, configuration and main code

Status: GENERATED / NOT EXECUTED. Produced by `00-foundation/shared/tools/gen-source-listing.sh` from the files on disk; do not hand-edit.
Regenerate after any source change: `bash 00-foundation/shared/tools/gen-source-listing.sh week-04` (run from the repository root).

Build file, environment template, ignore rules, container and database initialisation files (when present), configuration and every main source file.

Every file is shown completely. The sha256 lets you check that a copy of the file is identical to the one listed.

## Index

| # | File | Lines | sha256 |
|---|---|---|---|
| 1 | `pom.xml` | 98 | `62ef7be9e3c18698f1e41f4b6d80c761a3b217dd7c84c2754d2cf18281a33166` |
| 2 | `env.example` | 18 | `baa1a0a6d89795c08f248e9b3c1d5b2bae8c9609e3fb90254faba46a6e05ec05` |
| 3 | `.gitignore` | 13 | `64691379c7ef5bcb82c948de50cecf5c518607ac8021b44631243dda1d863088` |
| 4 | `contracts/README.md` | 61 | `a27db469ed273fce6c91959ba6c43c6e59e018dc793fa82463bfc796ed847e86` |
| 5 | `contracts/consumer-v1-history.json` | 13 | `de8256f7db06b30c2c19859559dffdd7d86e057235ea926a3edc5ade960268d8` |
| 6 | `contracts/consumer-v1-tracking.json` | 16 | `53936a3d9271236b70e1300cda540dfbc18789599d7d998d00260ea95455b483` |
| 7 | `contracts/openapi-v1.yaml` | 760 | `cbc5625868263f4e6f7d5a0b880c7aa98b1e1621b9fd7de8703ebc64a9eee494` |
| 8 | `backend/core/pom.xml` | 34 | `aa2f64ff65db3922ab99ed154cdcd15e57c28dddc6d40c163dc5cb58157c12d7` |
| 9 | `backend/courier-sim/pom.xml` | 30 | `bf1d6dfacadc87b6176f0729a66260c4a6c14aaad792aed17b3da6c6a01a3feb` |
| 10 | `backend/grpc-contract/pom.xml` | 73 | `925201f054a6cf27ad9f33979fab28328b27322a3f94a4f26372dd6a980294b2` |
| 11 | `backend/lab-tools/pom.xml` | 79 | `f95dcd6039f39c3301b0f6d438a70074a9b05290e8346da76bd79f3114e1375c` |
| 12 | `backend/tracking-mvc/pom.xml` | 80 | `50b8839f8625f4e87e93fe92b3d98638e6981f07d75d446132d6801198916bcb` |
| 13 | `backend/tracking-reactive/pom.xml` | 63 | `69a967d16beecebdd40d7dad85fef025e5dc3e19b09eba9f9fa1c9943498b68a` |
| 14 | `backend/core/src/main/java/com/senior/parcelpath/core/api/AddEventResult.java` | 12 | `ce918d60d08c0355f58a18451b1226a8c488e8e5521c891599c2364478d889e3` |
| 15 | `backend/core/src/main/java/com/senior/parcelpath/core/api/ErrorBody.java` | 11 | `b42da84f67ae0d99776d4b414ee37328a070f933538b67f4a9ccb823ea21e806` |
| 16 | `backend/core/src/main/java/com/senior/parcelpath/core/api/EtaView.java` | 12 | `a7f3ce79b241410d596f3813a34e5c75a952bda35e490d3b75efb8bc6442ec9a` |
| 17 | `backend/core/src/main/java/com/senior/parcelpath/core/api/EventCommand.java` | 13 | `5b54268826982452b95b12be3a9cd58f2b74573180294093cb281aac76d74ddf` |
| 18 | `backend/core/src/main/java/com/senior/parcelpath/core/api/EventView.java` | 13 | `c384a6626ec1262ce65b0560209aea859cf90dd0b5c24e4ee1bcbaafd4b5f925` |
| 19 | `backend/core/src/main/java/com/senior/parcelpath/core/api/HistoryPage.java` | 14 | `d63c4ed429c41fd8db0699a422425f3f74d50399ae8c19f2040e73304e8f0aea` |
| 20 | `backend/core/src/main/java/com/senior/parcelpath/core/api/Limits.java` | 22 | `3d7647b95b053708dfe991abf01c66ab1b93d684c48b9fe4f041c0665636fa80` |
| 21 | `backend/core/src/main/java/com/senior/parcelpath/core/api/ParcelPage.java` | 13 | `ddf277c9959f4c10d04c734e38b712c025639abfc017bd84e1135ba10ad8f2cd` |
| 22 | `backend/core/src/main/java/com/senior/parcelpath/core/api/ParcelPathException.java` | 38 | `e30d3d511e342d8a9cd8a425ef8aa20ff208d0c2e50962f2d1128f8acfcfe5a4` |
| 23 | `backend/core/src/main/java/com/senior/parcelpath/core/api/ParcelSummary.java` | 12 | `5030fd49f0bb2d497f8d1cd545802d80f7c08c1e186405355dbce6108188ab09` |
| 24 | `backend/core/src/main/java/com/senior/parcelpath/core/api/RequestValidation.java` | 108 | `30351d27821993fc5408f499a7de473f70311be9b06669b9d0e69b5daf5e4c91` |
| 25 | `backend/core/src/main/java/com/senior/parcelpath/core/api/TrackingView.java` | 21 | `8fe6527077b7f689ef88275db2fe55ef4fe5595ebd87313c85bc5fdae69c11a7` |
| 26 | `backend/core/src/main/java/com/senior/parcelpath/core/contract/ContractChecker.java` | 241 | `77d6da24e0461f31943d74131128fcbd85211bd517cd0d7501479ae8b3f88bca` |
| 27 | `backend/core/src/main/java/com/senior/parcelpath/core/contract/HttpContractSuite.java` | 589 | `becb21018720744a375b3aa66685a83694e2747f2edd0e628a0099fabe682c11` |
| 28 | `backend/core/src/main/java/com/senior/parcelpath/core/deadline/DeadlineBudget.java` | 68 | `ef7841a6a42426e0c4f651782700ff8e325985f55627ee4703d0d546328fa0e5` |
| 29 | `backend/core/src/main/java/com/senior/parcelpath/core/domain/Cursor.java` | 122 | `2a442f675c225fe970871bd8476631e080deab043c232632bd1010b9684e5e09` |
| 30 | `backend/core/src/main/java/com/senior/parcelpath/core/domain/Parcel.java` | 19 | `f7a6d761475f7d6018daa11983d3ef07d0b04fa78cd4ec2eba5382102145a1cb` |
| 31 | `backend/core/src/main/java/com/senior/parcelpath/core/domain/ParcelId.java` | 54 | `08c0fceb9723000c206350173429caa5766c29154433e7f29e49af5ec25bd5e6` |
| 32 | `backend/core/src/main/java/com/senior/parcelpath/core/domain/ParcelStatus.java` | 45 | `b1dd10df5a7e366f80515613a04f9ebe2d036b3611be1aba6edae851b4f8af63` |
| 33 | `backend/core/src/main/java/com/senior/parcelpath/core/domain/TrackingEvent.java` | 17 | `0b82f2c155fc343b76d4219469f97a2206b873176b99207387fd873fbbeccb44` |
| 34 | `backend/core/src/main/java/com/senior/parcelpath/core/service/Fixture.java` | 82 | `00acf19729fbef1b89d5684ffe8d3f22b06aefc05096a9fcfe8e632b2d9e75f0` |
| 35 | `backend/core/src/main/java/com/senior/parcelpath/core/service/TrackingService.java` | 358 | `fdc7705a0898d4a4c1624c7dcb7daa948ae933ac82a7c8de1be7bebba6a63a92` |
| 36 | `backend/courier-sim/src/main/java/com/senior/parcelpath/courier/CourierHandlers.java` | 280 | `08e477b6a153d86da4e663555fcb0b507ca2a90ce8d6a3a7c4d0fbc5999d82d3` |
| 37 | `backend/courier-sim/src/main/java/com/senior/parcelpath/courier/CourierSimMain.java` | 159 | `9f1b0e503f8e8443a0d77df2356bb2e71bb96d90ea449889d04b63bf65eb734b` |
| 38 | `backend/courier-sim/src/main/java/com/senior/parcelpath/courier/CourierStats.java` | 87 | `ac7414d83555799ff5f48a8a4f89a16fc8caf1d20d0e9027869e96c99a1f1bdd` |
| 39 | `backend/grpc-contract/src/main/proto/parcelpath/v1/parcel_tracking.proto` | 85 | `548625322068ee8f0e8fe15f1ac00e5f7b31adfa4d4cc2cbd6068d378add58b6` |
| 40 | `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/AbortCommand.java` | 77 | `2ee44def03b976775d43a05f58b652a0f36980989824114eeea53b6d9017466c` |
| 41 | `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/Args.java` | 176 | `06e7f9ca8d05ad1c460f0d6f857e261fbdb20fbb50ed993770862083b0a8aad0` |
| 42 | `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/Cli.java` | 132 | `683267bf55755bbb451b52040a191ca7909a3d661774d6340fb9f70ab90295a5` |
| 43 | `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/ConnBenchCommand.java` | 286 | `c2639d13525d3dbc0a428a6de20fc6a041553438350902fac16e50849fe70be7` |
| 44 | `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/ContractCommand.java` | 166 | `a8c6d87a2d9e4780dd797bd7f94ccb31c4b573269af6e9fae3dd45fd90bd24b3` |
| 45 | `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/GrpcBenchCommand.java` | 102 | `d867bfbb69c85e3101458c6ceb179d07df851207b501cfb41f1ea6c44ba4c866` |
| 46 | `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/GrpcCallCommand.java` | 163 | `e758a6dd08019d4b12c7104bf7139c3bfec4016337285088adeeba91cd593e4c` |
| 47 | `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/GrpcSupport.java` | 136 | `3730bd028a017e06e98fb680bb2df79a4eced7ae0e51c7fe43ab4d7ab5e3a163` |
| 48 | `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/Json.java` | 56 | `23c240bda4bfc2ac2d4ecf544bd233fb29f711707005e67d02128334fe294532` |
| 49 | `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/Loopback.java` | 101 | `c6881c4da9a3369bd7dc3c9076c4dc871e4e94661a6eaf2799ef4b1e890bea5c` |
| 50 | `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/ParityCommand.java` | 190 | `43616a40322409c2433c76978bd434ebd107a8056a8c8a5ea19e91a91d78cef5` |
| 51 | `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/PemTrust.java` | 51 | `5af2d388ef85dc59256c347475eee51ee8a23d2599a0ed2b50ecc6bfaf11de0f` |
| 52 | `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/Percentiles.java` | 80 | `fe45e1b4fe55de7d7232a3116b44ba4e8ee7b0c06f4e1c43aca4c4844e99091d` |
| 53 | `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/SerBenchCommand.java` | 126 | `d90d976cd8fdf03a49af200ac24eb0da1b186d44b5e1ce2e83cd28329d80030f` |
| 54 | `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/SlowLoadCommand.java` | 160 | `d824a3c5f5099333e5a7fcc2c32695fffdd5da0778e55c7ba5de6cd65d385803` |
| 55 | `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/ParcelPathMvcApplication.java` | 25 | `ff88643956af883a60a6d44f375059ea5e777991c99cc32267ec123a5ab3315d` |
| 56 | `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/ApiExceptionHandler.java` | 106 | `428c56d31979f33ececc52d4a37fa6607fcbb3d9ebd2fdd07974886e8ab08312` |
| 57 | `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/BodyLimitFilter.java` | 81 | `e18f6364cc263a26c21918443ad1b7a480c29fc2c00afb5a9a8b3add856805c3` |
| 58 | `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/CourierEventController.java` | 189 | `a4171ce6c16902572d9c0aea39cd9b7f4e5fa8a55987dc76e72c4f54773dd459` |
| 59 | `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/EtaController.java` | 73 | `01d979a86dba1635c44467eb946343f4689f18981be32e9ab1fe41b847fac799` |
| 60 | `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/LabController.java` | 117 | `4d6e407063b6b11ec47ca3076ce25d898f6b1a18543e66432a8e73d1179b108d` |
| 61 | `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/LabDisabledController.java` | 23 | `4c106e0e3f1e726992886869942f042d21447e48b36cdadd0ecb817c66eb2ed9` |
| 62 | `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/RequestIdFilter.java` | 54 | `a8452e9dd95b058776f064cd9facccb4c695630bca83916fc35f7782bc521eee` |
| 63 | `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/RequestStatsFilter.java` | 55 | `7dc9535dd402e352d92d4a5fa16324e46bbdd1053e9d5054b4b22d5383738334` |
| 64 | `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/TrackingController.java` | 75 | `0924343c6ef5895cc1ca3a0a2c6db1864d2bd390527cdeaf427cb626c0febf37` |
| 65 | `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/config/GrpcServerLifecycle.java` | 124 | `5b55e50e90721ce5d8735e88e0066098c6749b0c01d160fcfb2ab3363c0c1f8f` |
| 66 | `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/config/ParcelPathProperties.java` | 83 | `7a46a053572f47a418c1688d2b0e9f3ee528d5cd6dc80975fff31a4a10da9017` |
| 67 | `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/config/RuntimeInfo.java` | 79 | `6a0a86fdf9136d649cf11e0decea081076b680a297a15ef81b81989efa8ad965` |
| 68 | `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/config/ServiceBeans.java` | 53 | `34caec51007e704e7c13089ccb4f33616ee40801c5fae6545852693a869ffb20` |
| 69 | `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/config/StartupChecks.java` | 105 | `859e59a7540519b5f9017c6692e3d29c8707c3b6dfa1ccdb87eebc862d859f27` |
| 70 | `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/config/TlsConnectorConfig.java` | 85 | `f4983018a27f62c42768a173ae31b00ccddc5fa53c747873ee0263d60f6676f6` |
| 71 | `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/courier/CourierClient.java` | 263 | `fbbcab996a1ac132e03d3d75a47cdb098721b42068fc4eb6644a50359c3744f5` |
| 72 | `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/grpc/GrpcErrors.java` | 82 | `66f9dada9931e80a76392be06ea6565732461bbed7dce17e6ca42ad6a172aa02` |
| 73 | `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/grpc/GrpcMapper.java` | 85 | `7639f8546a0f552dfedcddfa408e0d0c4d58e3bae759682e43780cb93c8eeae1` |
| 74 | `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/grpc/ParcelTrackingGrpcService.java` | 159 | `87578bb39f8adbc54632c6150545d837937dae93f2e332f8ca1a522e15cfa2dc` |
| 75 | `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/stats/ServiceStats.java` | 274 | `b324a8e0307eb609713e4b0bd077465610d5fabb7ed38189aa9c60a89186c00a` |
| 76 | `backend/tracking-mvc/src/main/resources/application.properties` | 74 | `6117bc89760ec039025d9a0c2551daa708a8bcf27a0f4ed0f7cff3f2c89fbf5d` |
| 77 | `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/ParcelPathReactiveApplication.java` | 59 | `ecaea79d7bdc6c9ea3d9158cf9978c920d25a33eee584e43b1598a7fea45e65b` |
| 78 | `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/api/ApiExceptionHandler.java` | 115 | `52ae82744d63cfe34cd0beabc497ffe636882118a9916c60c062ff4a1b688e95` |
| 79 | `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/api/CourierEventController.java` | 179 | `e8468960da03b235806aac1cc3d903f8f024ae2af898ca871390bc4544ad6d56` |
| 80 | `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/api/EtaController.java` | 59 | `0c77778f51ee98a7d1c49f2b2e86e73f36388070467e0f5f475346ad51c07ca9` |
| 81 | `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/api/GlobalErrorWebExceptionHandler.java` | 45 | `5924d8c49bb0fd72a6970c9e47200a68985ec9c7e2b4269d5f6c3bae571e23dd` |
| 82 | `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/api/JsonResponses.java` | 56 | `ebe40ff32496adfb6e22c5ad858dccf8bbc02b37ec52b1664a8a9b32fe9dfacf` |
| 83 | `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/api/LabController.java` | 112 | `ac76ffcad6223613f3de4b1cbb6a3f32a4bff477cde1e865f1deb7a7bbbd38e0` |
| 84 | `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/api/LabDisabledController.java` | 25 | `446d78bf8ee5bc1dc2f3dd755727b23604f7ca09100786884c62b6f3be5caa5d` |
| 85 | `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/api/RequestFilters.java` | 139 | `2fb39e896dc3f7083403556f2b3215fa54efb0baeb5df05806c1405c8c0f449c` |
| 86 | `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/api/TrackingController.java` | 70 | `19f8613c86bb34fa9559fb22d3555b99bfa0e8f7741677f11cd47f740bf7d60d` |
| 87 | `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/config/ReactiveProperties.java` | 56 | `447c50b39600b1c8af106476c2a785f6322ee9f638ca450a88bc80a96ec737f5` |
| 88 | `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/config/StartupChecks.java` | 72 | `19204ef83bdac605942229a322cf1380a63e086c4791f90fbbf28a171fb9a1e9` |
| 89 | `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/courier/CourierWebClient.java` | 185 | `80e02fe6c9ab0ce2cc3a9f69aba4292540b580b8c2c4f838f6e32a508b8815f6` |
| 90 | `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/stats/ReactiveStats.java` | 206 | `992e077998f239358aef0248635d90ea921decb7a99de31201a5144d0106c35e` |
| 91 | `backend/tracking-reactive/src/main/resources/application.properties` | 35 | `a92ce31fbb7a948d173da753b5addd6122f591beb647c00e358dabef162c46a2` |

## `pom.xml`

`````xml
<?xml version="1.0" encoding="UTF-8"?>
<!--
  ParcelPath (Week 04) - Maven multi-module parent (aggregator).
  GENERATED / NOT EXECUTED: nothing here was resolved, compiled or run on the generation machine.
  Spring Boot 4.0.0 is the pinned release for this curriculum; the Boot 4.0.0 starter names used by the modules
  (spring-boot-starter-webmvc, spring-boot-starter-webflux, spring-boot-starter-actuator) are UNVERIFIED: check C-01
  in docs/17-VERIFICATION.md first. No Maven Wrapper is committed.
  gRPC: grpc-java 1.71.0 with protobuf-java 3.25.5 and the io.github.ascopes protobuf-maven-plugin (the plugin version
  and its protoc / protoc-gen-grpc-java resolution for macOS arm64 are UNVERIFIED: check C-02). If that plugin cannot be
  resolved, the documented fallback is the org.xolstice.maven.plugins:protobuf-maven-plugin with os-maven-plugin (see
  docs/17-VERIFICATION.md check C-02); the proto file does not change.
  No database, no container: every module builds and tests with JDK 21 and Maven only.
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
    <artifactId>parcelpath</artifactId>
    <version>1.0.0</version>
    <packaging>pom</packaging>
    <name>parcelpath</name>
    <description>Week 04 - ParcelPath parcel tracking API laboratory (fictional courier company): REST, gRPC, TLS, deadlines, contracts</description>

    <modules>
        <module>backend/core</module>
        <module>backend/grpc-contract</module>
        <module>backend/tracking-mvc</module>
        <module>backend/tracking-reactive</module>
        <module>backend/courier-sim</module>
        <module>backend/lab-tools</module>
    </modules>

    <properties>
        <java.version>21</java.version>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
        <!-- UNVERIFIED versions (check C-02): grpc-java and protobuf must match (grpc-java 1.71.0 builds against protobuf-java 3.25.5). -->
        <grpc.version>1.71.0</grpc.version>
        <protobuf.version>3.25.5</protobuf.version>
        <protobuf.maven.plugin.version>3.3.0</protobuf.maven.plugin.version>
    </properties>

    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>io.grpc</groupId>
                <artifactId>grpc-bom</artifactId>
                <version>${grpc.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
            <dependency>
                <groupId>com.google.protobuf</groupId>
                <artifactId>protobuf-java</artifactId>
                <version>${protobuf.version}</version>
            </dependency>
            <dependency>
                <groupId>com.senior</groupId>
                <artifactId>parcelpath-core</artifactId>
                <version>${project.version}</version>
            </dependency>
            <dependency>
                <groupId>com.senior</groupId>
                <artifactId>parcelpath-grpc-contract</artifactId>
                <version>${project.version}</version>
            </dependency>
        </dependencies>
    </dependencyManagement>

    <build>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-surefire-plugin</artifactId>
                <configuration>
                    <!--
                      One forked JVM per module, test classes one after another: the Spring tests of a module share fixed
                      in-memory state per context, and the scenarios never run tests in parallel.
                    -->
                    <forkCount>1</forkCount>
                    <reuseForks>true</reuseForks>
                    <systemPropertyVariables>
                        <!-- week-04/contracts, relative to backend/<module>: consumer contract files and the OpenAPI document. -->
                        <parcelpath.contracts.dir>${project.basedir}/../../contracts</parcelpath.contracts.dir>
                    </systemPropertyVariables>
                </configuration>
            </plugin>
        </plugins>
    </build>
</project>
`````

## `env.example`

`````bash
# ParcelPath (Week 04) environment template.
#
# The spec names this file ".env.example"; the generation tool refuses to write paths starting with ".env", so the template is stored
# as "env.example". On the Mac, if you want the dotted name:  cp env.example .env
# scripts/lib.sh reads KEY=VALUE lines from ".env" for the two keys below ONLY (it never sources the file as shell code, and an exported
# variable always wins over the file). ".env" is git-ignored. A command-line flag of scripts/start.sh always wins over both.
#
# NO SECRETS ARE STORED HERE. The courier token and the TLS keystore password are generated randomly (the token at every start, the
# password by scripts/tls-setup.sh) into .run/ (mode 600, git-ignored) and travel only through the environment of the JVM, keytool's
# -storepass:file and curl's stdin configuration, never through a command line. Do not add a password or token to this file: the scripts
# ignore PB_COURIER_TOKEN and PB_TLS_KEYSTORE_PASSWORD from here.

# Heap (-Xmx) of the tracking JVM started by scripts/start.sh (flag: --heap)
PARCELPATH_HEAP=512m

# Tomcat worker threads of the tracking-mvc runtimes, 1..500 (flag: --tomcat-threads). Equals the default in application.properties.
# The reactive runtime ignores it.
PARCELPATH_TOMCAT_THREADS=200
`````

## `.gitignore`

`````text
.run/
target/
.env
*.hprof
*.jfr
*.log
*.p12
*.pem
*.pass
.idea/
*.iml
.vscode/
.DS_Store
`````

## `contracts/README.md`

`````text
# contracts/

Status: GENERATED / NOT EXECUTED. These files were written by hand from the design brief; nothing in this folder has been validated by a tool or run against a server yet.

This folder holds the machine-readable contracts of ParcelPath (a fictional parcel tracking API). Everything here is synthetic.

| File | What it is | Who reads it |
|---|---|---|
| `openapi-v1.yaml` | The complete REST contract (OpenAPI 3.0.3): paths, parameters, schemas, every error code, the `X-Courier-Token` and `X-Deadline-Ms` headers, examples for `PP-000050` | Humans, API tooling, the docs |
| `consumer-v1-tracking.json` | What the v1 partner system reads from `GET /api/v1/parcels/{id}/tracking` | `ContractChecker`, the unit tests, the lab tool `contract` |
| `consumer-v1-history.json` | What the v1 partner system reads from `GET /api/v1/parcels/{id}/history` | the same |

The gRPC contract is not in this folder: it is `backend/grpc-contract/src/main/proto/parcelpath/v1/parcel_tracking.proto`.

## Consumer contract format

A consumer contract lists only the fields that consumer depends on, with a type. It is not a full schema.

```json
{
  "name": "partner-v1-tracking",
  "description": "free text",
  "required": {
    "parcelId": "string",
    "lastEvent": "object",
    "lastEvent.seq": "integer",
    "items[].seq": "integer",
    "nextCursor": "nullable-string"
  }
}
```

- Types: `string`, `integer`, `object`, `array`, `nullable-string` (a string or JSON `null`; the property must still be present).
- A dotted key (`lastEvent.seq`) descends into objects. `items[].seq` checks `seq` in every element of the array `items`; an empty array passes.
- `1.0` is not an `integer`, a JSON string `"45"` is not an `integer`.
- Properties of the actual response that the contract does not mention are ignored (tolerant reader). That is what allows the provider to add fields.
- `ContractChecker.check(contractJson, actualJson)` returns one readable failure per missing or wrongly typed field. Invalid JSON in either argument gives one failure and never throws.

## Evolution rules (additive only, ADR-012)

1. Adding a response property is allowed and must not require any consumer change. Example: v1.1 added `courierId`, `estimatedDelivery` and `weightGrams` to the tracking resource; the v1 consumer contracts do not list them and still pass.
2. Never rename, retype or remove a property that a consumer contract lists. A rename (`status` to `state`) is a breaking change and the checker reports it; the lab tool `contract --mutate` and scenario S04-11 demonstrate exactly that.
3. Never change the meaning of an existing value or the format of an existing string (timestamps stay UTC ISO-8601 with seconds and `Z`).
4. A breaking change needs a new version (`/api/v2/...`) next to the old one, not an edit of v1.
5. Request bodies are strict (unknown properties are rejected with `invalid_request`), so clients must only send documented properties. This is a known trade-off (known limitation 12).
6. The proto file follows the same rule with field numbers: never reuse or change a number, only add new numbers; unknown fields and unknown enum numbers are preserved by protobuf (proved by `ProtoCompatibilityTest`).

### How to add a response field

1. Add the property to the record in `core/api` (a new component at the end keeps the JSON order stable) and fill it in `TrackingService`.
2. Add it to the schema in `openapi-v1.yaml`, with a "Added in vX.Y" note, and raise `info.version`.
3. Add it to the proto (new number) and to the gRPC mapper if the same-result rule applies.
4. Do not add it to an existing `consumer-v1-*.json`. When a new consumer needs it, create `consumer-v2-*.json` for that consumer.
5. Run `bash scripts/test.sh --module core` (the contract checker tests must still pass against the old contract files) and scenario S04-11.

## How the files are used

- Unit tests: `ContractCheckerTest` (module `core`) reads the two consumer files through the system property `parcelpath.contracts.dir`, which surefire sets to this folder (`${project.basedir}/../../contracts`). It checks a hand-built current response (with the v1.1 additions) passes and that a removed field, a renamed field, a wrong type and a missing `nextCursor` are detected.
- HTTP behaviour: `HttpContractSuite` (module `core`) checks the REST behaviour of the OpenAPI document against a running runtime; both runtimes run it in their tests.
- Lab tool: `bash scripts/run-scenario.sh S04-11` runs `Cli contract --base URL --contracts contracts` against the MVC and the WebFlux runtime (contracts must hold on both) and then with `--mutate` (a renamed field must be detected).
- `openapi-v1.yaml` is documentation and the reference for client generators; the examples use `PP-000050` and contain no token.
`````

## `contracts/consumer-v1-history.json`

`````json
{
  "name": "partner-v1-history",
  "description": "Fields the v1 partner system reads from GET /api/v1/parcels/{id}/history. items[].field is checked in every element (an empty page passes). nextCursor is a string, or JSON null on the last page, but the property must be present. Extra properties are tolerated.",
  "required": {
    "parcelId": "string",
    "items": "array",
    "items[].seq": "integer",
    "items[].status": "string",
    "items[].occurredAt": "string",
    "nextCursor": "nullable-string",
    "limit": "integer"
  }
}
`````

## `contracts/consumer-v1-tracking.json`

`````json
{
  "name": "partner-v1-tracking",
  "description": "Fields the v1 partner system reads from GET /api/v1/parcels/{id}/tracking. Tolerant reader: properties not listed here (the v1.1 additions and anything added later) are ignored. Never rename, retype or remove a listed field.",
  "required": {
    "parcelId": "string",
    "status": "string",
    "origin": "string",
    "destination": "string",
    "eventCount": "integer",
    "lastEvent": "object",
    "lastEvent.seq": "integer",
    "lastEvent.status": "string",
    "lastEvent.location": "string",
    "lastEvent.occurredAt": "string"
  }
}
`````

## `contracts/openapi-v1.yaml`

`````yaml
openapi: 3.0.3
info:
  title: ParcelPath tracking API
  version: "1.1.0"
  description: |
    REST contract of the ParcelPath parcel tracking API (fictional courier company, all data synthetic).
    GENERATED / NOT EXECUTED: this document was written by hand from the design brief and has not been validated
    against a running server or an OpenAPI linter.

    Served identically by the Spring MVC runtime (port 20401, TLS on 20403 with --tls) and the Spring WebFlux runtime
    (port 20404). Evolution rule (additive only): a v1 consumer never breaks when the provider adds response
    properties, so every response schema below accepts unknown properties (`additionalProperties: true`, "tolerant
    reader"). Request bodies are the opposite: unknown request properties are rejected with `invalid_request`
    (strict reader, known limitation 12).

    Timestamps are UTC ISO-8601 strings with seconds and a trailing Z, for example `2026-01-01T00:00:00Z`.
    Every response carries an `X-Request-Id` header. Tracking and history responses carry `Cache-Control: no-store`.
    JSON property order follows the schemas; nulls are written as `null` (the property is kept).

    Version 1.1 added the response properties `courierId`, `estimatedDelivery` and `weightGrams` of the tracking
    resource. The consumer contracts consumer-v1-tracking.json and consumer-v1-history.json (same folder) do not
    depend on them.
servers:
  - url: http://127.0.0.1:20401
    description: Spring MVC runtime, cleartext HTTP/1.1 (h2c enabled)
  - url: https://localhost:20403
    description: Spring MVC runtime with local TLS (start.sh --tls, self-signed certificate)
  - url: http://127.0.0.1:20404
    description: Spring WebFlux runtime (same REST contract, no gRPC, no TLS)
tags:
  - name: tracking
    description: Read-only resources, unauthenticated (lab only, known limitation 2)
  - name: courier
    description: Courier event updates (shared secret header) and the ETA that is fetched from the courier service
  - name: operations
    description: Health
paths:
  /api/v1/parcels/{id}/tracking:
    get:
      tags: [tracking]
      operationId: getTracking
      summary: Current tracking state of one parcel
      parameters:
        - $ref: "#/components/parameters/ParcelId"
        - $ref: "#/components/parameters/RequestId"
      responses:
        "200":
          description: The tracking resource.
          headers:
            X-Request-Id:
              $ref: "#/components/headers/XRequestId"
            Cache-Control:
              description: Always `no-store`.
              schema:
                type: string
                example: no-store
          content:
            application/json:
              schema:
                $ref: "#/components/schemas/TrackingView"
              examples:
                inTransit:
                  summary: PP-000050, in transit, 45 events
                  value:
                    parcelId: PP-000050
                    status: IN_TRANSIT
                    origin: Southgate
                    destination: Lakeside
                    weightGrams: 2050
                    eventCount: 45
                    lastEvent:
                      seq: 45
                      status: IN_TRANSIT
                      location: Kestrel Hub
                      note: Scanned at hub
                      occurredAt: "2026-01-03T23:00:00Z"
                    courierId: CR-01
                    estimatedDelivery: "2026-01-06T01:00:00Z"
        "400":
          $ref: "#/components/responses/InvalidParcelId"
        "404":
          $ref: "#/components/responses/ParcelNotFound"
        "405":
          $ref: "#/components/responses/MethodNotAllowed"
        "500":
          $ref: "#/components/responses/InternalError"
  /api/v1/parcels/{id}/history:
    get:
      tags: [tracking]
      operationId: getHistory
      summary: Event history of one parcel, oldest first, keyset pagination
      description: |
        `cursor` is the opaque `nextCursor` of the previous page (the text is the base64url encoding of the last
        delivered position; clients must not build or interpret it). `nextCursor` is `null` on the last page. An event
        appended while a client pages is neither duplicated nor skipped.
      parameters:
        - $ref: "#/components/parameters/ParcelId"
        - $ref: "#/components/parameters/Limit"
        - $ref: "#/components/parameters/Cursor"
        - $ref: "#/components/parameters/RequestId"
      responses:
        "200":
          description: One page of events.
          headers:
            X-Request-Id:
              $ref: "#/components/headers/XRequestId"
            Cache-Control:
              description: Always `no-store`.
              schema:
                type: string
                example: no-store
          content:
            application/json:
              schema:
                $ref: "#/components/schemas/HistoryPage"
              examples:
                firstPage:
                  summary: First page of PP-000050 with limit 20 (items shortened)
                  value:
                    parcelId: PP-000050
                    items:
                      - seq: 1
                        status: CREATED
                        location: Southgate
                        note: Label created
                        occurredAt: "2026-01-03T01:00:00Z"
                      - seq: 2
                        status: IN_TRANSIT
                        location: Dune Depot
                        note: Scanned at hub
                        occurredAt: "2026-01-03T01:30:00Z"
                    nextCursor: aDE6MjA
                    limit: 20
                lastPage:
                  summary: Last page of PP-000050 (events 41..45, items shortened)
                  value:
                    parcelId: PP-000050
                    items:
                      - seq: 45
                        status: IN_TRANSIT
                        location: Kestrel Hub
                        note: Scanned at hub
                        occurredAt: "2026-01-03T23:00:00Z"
                    nextCursor: null
                    limit: 20
        "400":
          description: Invalid parcel id, limit or cursor.
          headers:
            X-Request-Id:
              $ref: "#/components/headers/XRequestId"
          content:
            application/json:
              schema:
                $ref: "#/components/schemas/ErrorBody"
              examples:
                invalidLimit:
                  value: {status: 400, error: invalid_limit, message: "limit must be an integer between 1 and 100."}
                invalidCursor:
                  value: {status: 400, error: invalid_cursor, message: "The cursor is not valid."}
                invalidParcelId:
                  value: {status: 400, error: invalid_parcel_id, message: "The parcel id must look like PP-000001."}
        "404":
          $ref: "#/components/responses/ParcelNotFound"
        "405":
          $ref: "#/components/responses/MethodNotAllowed"
        "500":
          $ref: "#/components/responses/InternalError"
  /api/v1/parcels:
    get:
      tags: [tracking]
      operationId: listParcels
      summary: List parcels in ascending id order, optional status filter, keyset pagination
      description: The fixture has 100 parcels (30 CREATED, 40 IN_TRANSIT, 30 DELIVERED). `limit=100` returns all of them in one page.
      parameters:
        - name: status
          in: query
          required: false
          description: Exact upper-case status name; absent or empty means no filter.
          schema:
            $ref: "#/components/schemas/ParcelStatus"
        - $ref: "#/components/parameters/Limit"
        - $ref: "#/components/parameters/Cursor"
        - $ref: "#/components/parameters/RequestId"
      responses:
        "200":
          description: One page of parcel summaries.
          headers:
            X-Request-Id:
              $ref: "#/components/headers/XRequestId"
          content:
            application/json:
              schema:
                $ref: "#/components/schemas/ParcelPage"
              examples:
                inTransitPage:
                  value:
                    items:
                      - parcelId: PP-000031
                        status: IN_TRANSIT
                        origin: Riverton
                        destination: Southgate
                    nextCursor: bDE6UFAtMDAwMDMx
                    limit: 1
        "400":
          description: Invalid status, limit or cursor.
          headers:
            X-Request-Id:
              $ref: "#/components/headers/XRequestId"
          content:
            application/json:
              schema:
                $ref: "#/components/schemas/ErrorBody"
              examples:
                invalidStatus:
                  value: {status: 400, error: invalid_status, message: "status must be one of CREATED, IN_TRANSIT, DELIVERED."}
        "405":
          $ref: "#/components/responses/MethodNotAllowed"
        "500":
          $ref: "#/components/responses/InternalError"
  /api/v1/parcels/{id}/events:
    post:
      tags: [courier]
      operationId: addEvent
      summary: Courier posts a status event (idempotent by eventId)
      description: |
        Checks run in this order: request size (411 or 413, decided from the Content-Length header by a filter before
        anything else), authorisation (401, or 503 when no token is configured on the server), parcel id, media type,
        body parsing, field rules, unknown parcel (404), idempotency, transition rule. Example messages are those of
        the MVC runtime; clients must rely on the status and the `error` code only.
        The same `eventId` with the same content is a replay: 200 with `replayed: true`, nothing is appended. The same
        `eventId` with different content is 409 `event_id_reused`. CREATED can never be posted (409
        `invalid_transition`); legal moves are CREATED to IN_TRANSIT, IN_TRANSIT to IN_TRANSIT or DELIVERED.
        The request needs a `Content-Length` (chunked bodies are refused with 411) of at most 16384 bytes.
      security:
        - CourierToken: []
      parameters:
        - $ref: "#/components/parameters/ParcelId"
        - $ref: "#/components/parameters/RequestId"
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: "#/components/schemas/EventCommand"
            example:
              eventId: evt-20260101-0001
              status: IN_TRANSIT
              location: Aster Hub
              note: Scanned at hub
      responses:
        "201":
          description: The event was appended.
          headers:
            X-Request-Id:
              $ref: "#/components/headers/XRequestId"
          content:
            application/json:
              schema:
                $ref: "#/components/schemas/AddEventResult"
              example:
                eventId: evt-20260101-0001
                event:
                  seq: 46
                  status: IN_TRANSIT
                  location: Aster Hub
                  note: Scanned at hub
                  occurredAt: "2026-01-04T08:00:00Z"
                replayed: false
        "200":
          description: Replay, the same eventId with the same content was already applied; nothing was appended.
          headers:
            X-Request-Id:
              $ref: "#/components/headers/XRequestId"
          content:
            application/json:
              schema:
                $ref: "#/components/schemas/AddEventResult"
              example:
                eventId: evt-20260101-0001
                event:
                  seq: 46
                  status: IN_TRANSIT
                  location: Aster Hub
                  note: Scanned at hub
                  occurredAt: "2026-01-04T08:00:00Z"
                replayed: true
        "400":
          description: Invalid parcel id, malformed JSON, unknown or missing property, a field rule violated, or an unknown status name.
          headers:
            X-Request-Id:
              $ref: "#/components/headers/XRequestId"
          content:
            application/json:
              schema:
                $ref: "#/components/schemas/ErrorBody"
              examples:
                invalidRequest:
                  value: {status: 400, error: invalid_request, message: "eventId must be 8 to 64 characters of letters, digits, '.', '_' or '-'."}
                malformedJson:
                  value: {status: 400, error: malformed_json, message: "the request body is not valid JSON"}
                invalidStatus:
                  value: {status: 400, error: invalid_status, message: "status must be one of CREATED, IN_TRANSIT, DELIVERED."}
                invalidParcelId:
                  value: {status: 400, error: invalid_parcel_id, message: "The parcel id must look like PP-000001."}
        "401":
          description: Missing or wrong `X-Courier-Token`.
          headers:
            X-Request-Id:
              $ref: "#/components/headers/XRequestId"
          content:
            application/json:
              schema:
                $ref: "#/components/schemas/ErrorBody"
              example: {status: 401, error: unauthorized, message: "a valid X-Courier-Token header is required"}
        "404":
          $ref: "#/components/responses/ParcelNotFound"
        "405":
          $ref: "#/components/responses/MethodNotAllowed"
        "409":
          description: The transition is not allowed, or the eventId was already used with different content.
          headers:
            X-Request-Id:
              $ref: "#/components/headers/XRequestId"
          content:
            application/json:
              schema:
                $ref: "#/components/schemas/ErrorBody"
              examples:
                invalidTransition:
                  value: {status: 409, error: invalid_transition, message: "Status CREATED cannot follow IN_TRANSIT."}
                eventIdReused:
                  value: {status: 409, error: event_id_reused, message: "This eventId was already used with different content."}
        "411":
          description: The request has no Content-Length.
          headers:
            X-Request-Id:
              $ref: "#/components/headers/XRequestId"
          content:
            application/json:
              schema:
                $ref: "#/components/schemas/ErrorBody"
              example: {status: 411, error: length_required, message: "a Content-Length header is required"}
        "413":
          description: The body is larger than 16384 bytes.
          headers:
            X-Request-Id:
              $ref: "#/components/headers/XRequestId"
          content:
            application/json:
              schema:
                $ref: "#/components/schemas/ErrorBody"
              example: {status: 413, error: payload_too_large, message: "the request body must not exceed 16384 bytes"}
        "415":
          description: The Content-Type is not application/json.
          headers:
            X-Request-Id:
              $ref: "#/components/headers/XRequestId"
          content:
            application/json:
              schema:
                $ref: "#/components/schemas/ErrorBody"
              example: {status: 415, error: unsupported_media_type, message: "Content-Type must be application/json"}
        "500":
          $ref: "#/components/responses/InternalError"
        "503":
          description: No courier token is configured on the server, so courier updates are disabled.
          headers:
            X-Request-Id:
              $ref: "#/components/headers/XRequestId"
          content:
            application/json:
              schema:
                $ref: "#/components/schemas/ErrorBody"
              example: {status: 503, error: courier_updates_disabled, message: "courier updates are not enabled on this server"}
  /api/v1/parcels/{id}/eta:
    get:
      tags: [courier]
      operationId: getEta
      summary: Estimated minutes until delivery, answered by the (slow) courier service
      description: |
        The call to the courier service is bounded by the deadline `X-Deadline-Ms` (1..5000, default 1000). The
        budget starts when the handler starts; the courier call gets what is left minus a 50 ms reserve. A courier
        that is too slow gives 504, a courier that is down or answers nonsense gives 502. A delivered parcel gives 409
        without calling the courier. Tracking and history never call the courier.
      parameters:
        - $ref: "#/components/parameters/ParcelId"
        - $ref: "#/components/parameters/DeadlineMs"
        - $ref: "#/components/parameters/RequestId"
      responses:
        "200":
          description: The ETA.
          headers:
            X-Request-Id:
              $ref: "#/components/headers/XRequestId"
          content:
            application/json:
              schema:
                $ref: "#/components/schemas/EtaView"
              example:
                parcelId: PP-000050
                courierId: CR-01
                etaMinutes: 35
                source: courier
        "400":
          description: Invalid parcel id or invalid deadline.
          headers:
            X-Request-Id:
              $ref: "#/components/headers/XRequestId"
          content:
            application/json:
              schema:
                $ref: "#/components/schemas/ErrorBody"
              examples:
                invalidDeadline:
                  value: {status: 400, error: invalid_deadline, message: "X-Deadline-Ms must be an integer between 1 and 5000."}
                invalidParcelId:
                  value: {status: 400, error: invalid_parcel_id, message: "The parcel id must look like PP-000001."}
        "404":
          $ref: "#/components/responses/ParcelNotFound"
        "405":
          $ref: "#/components/responses/MethodNotAllowed"
        "409":
          description: The parcel was already delivered.
          headers:
            X-Request-Id:
              $ref: "#/components/headers/XRequestId"
          content:
            application/json:
              schema:
                $ref: "#/components/schemas/ErrorBody"
              example: {status: 409, error: already_delivered, message: "The parcel has already been delivered."}
        "500":
          $ref: "#/components/responses/InternalError"
        "502":
          description: The courier service is unreachable, answered with an error status, or answered with an unusable body.
          headers:
            X-Request-Id:
              $ref: "#/components/headers/XRequestId"
          content:
            application/json:
              schema:
                $ref: "#/components/schemas/ErrorBody"
              example: {status: 502, error: courier_unavailable, message: "the courier service is unavailable"}
        "504":
          description: The deadline passed before the courier answered.
          headers:
            X-Request-Id:
              $ref: "#/components/headers/XRequestId"
          content:
            application/json:
              schema:
                $ref: "#/components/schemas/ErrorBody"
              example: {status: 504, error: deadline_exceeded, message: "the courier did not answer within the deadline"}
  /actuator/health:
    get:
      tags: [operations]
      operationId: health
      summary: Liveness of the runtime
      responses:
        "200":
          description: The runtime is up.
          content:
            application/json:
              schema:
                type: object
                additionalProperties: true
                required: [status]
                properties:
                  status:
                    type: string
                    example: UP
components:
  securitySchemes:
    CourierToken:
      type: apiKey
      in: header
      name: X-Courier-Token
      description: |
        Shared secret of the courier integration. It is generated per start by scripts/start.sh into .run/courier-token
        (mode 600). Never commit a token; all examples here deliberately contain none.
  headers:
    XRequestId:
      description: |
        The incoming `X-Request-Id` when it is 1 to 64 characters of `[A-Za-z0-9_-]`, otherwise a generated UUID.
      schema:
        type: string
        example: 7d1c3b0e-5a9e-4c52-9f3a-0d6f1b2a8c11
  parameters:
    ParcelId:
      name: id
      in: path
      required: true
      description: Tracking number, `PP-` followed by six digits.
      schema:
        type: string
        pattern: "^PP-[0-9]{6}$"
        example: PP-000050
    Limit:
      name: limit
      in: query
      required: false
      description: Page size 1..100; absent or empty means 20. Anything else is 400 `invalid_limit`.
      schema:
        type: integer
        minimum: 1
        maximum: 100
        default: 20
    Cursor:
      name: cursor
      in: query
      required: false
      description: Opaque cursor copied from the `nextCursor` of the previous page. Anything else is 400 `invalid_cursor`.
      schema:
        type: string
        maxLength: 128
    RequestId:
      name: X-Request-Id
      in: header
      required: false
      description: Correlation id, 1 to 64 characters of `[A-Za-z0-9_-]`; echoed in the response, otherwise replaced by a UUID.
      schema:
        type: string
        pattern: "^[A-Za-z0-9_-]{1,64}$"
    DeadlineMs:
      name: X-Deadline-Ms
      in: header
      required: false
      description: Time budget of the request in milliseconds, 1..5000; absent means 1000. Anything else is 400 `invalid_deadline`.
      schema:
        type: integer
        minimum: 1
        maximum: 5000
        default: 1000
  responses:
    InvalidParcelId:
      description: The parcel id does not match `^PP-[0-9]{6}$`.
      headers:
        X-Request-Id:
          $ref: "#/components/headers/XRequestId"
      content:
        application/json:
          schema:
            $ref: "#/components/schemas/ErrorBody"
          example: {status: 400, error: invalid_parcel_id, message: "The parcel id must look like PP-000001."}
    ParcelNotFound:
      description: No parcel with this id exists.
      headers:
        X-Request-Id:
          $ref: "#/components/headers/XRequestId"
      content:
        application/json:
          schema:
            $ref: "#/components/schemas/ErrorBody"
          example: {status: 404, error: parcel_not_found, message: "No parcel with this id exists."}
    MethodNotAllowed:
      description: The path exists but not for this HTTP method. (An unknown path answers 404 `not_found`.)
      headers:
        X-Request-Id:
          $ref: "#/components/headers/XRequestId"
      content:
        application/json:
          schema:
            $ref: "#/components/schemas/ErrorBody"
          example: {status: 405, error: method_not_allowed, message: "the method is not allowed for this resource"}
    InternalError:
      description: Unexpected failure. The body never contains internals such as class names or stack traces.
      headers:
        X-Request-Id:
          $ref: "#/components/headers/XRequestId"
      content:
        application/json:
          schema:
            $ref: "#/components/schemas/ErrorBody"
          example: {status: 500, error: internal_error, message: "unexpected server error"}
  schemas:
    ParcelStatus:
      type: string
      enum: [CREATED, IN_TRANSIT, DELIVERED]
      description: Legal moves are CREATED to IN_TRANSIT, IN_TRANSIT to IN_TRANSIT or DELIVERED; DELIVERED is final.
    ErrorBody:
      type: object
      description: The uniform error body of every failed request. New error codes may be added later; clients must treat unknown codes by their HTTP status.
      additionalProperties: true
      required: [status, error, message]
      properties:
        status:
          type: integer
          description: The HTTP status repeated in the body.
          example: 404
        error:
          type: string
          description: Stable machine-readable code.
          enum:
            - invalid_parcel_id
            - invalid_limit
            - invalid_cursor
            - invalid_status
            - invalid_request
            - malformed_json
            - invalid_deadline
            - unauthorized
            - parcel_not_found
            - not_found
            - method_not_allowed
            - invalid_transition
            - event_id_reused
            - already_delivered
            - length_required
            - payload_too_large
            - unsupported_media_type
            - courier_updates_disabled
            - courier_unavailable
            - deadline_exceeded
            - internal_error
        message:
          type: string
          description: Short fixed English text, safe to show.
    EventView:
      type: object
      additionalProperties: true
      required: [seq, status, location, note, occurredAt]
      properties:
        seq:
          type: integer
          minimum: 1
          description: 1-based sequence number within the parcel history, contiguous.
        status:
          $ref: "#/components/schemas/ParcelStatus"
        location:
          type: string
        note:
          type: string
          description: Empty string when there is no note.
        occurredAt:
          type: string
          format: date-time
          description: UTC with seconds, for example 2026-01-01T00:00:00Z.
    TrackingView:
      type: object
      additionalProperties: true
      required: [parcelId, status, origin, destination, weightGrams, eventCount, lastEvent, courierId, estimatedDelivery]
      properties:
        parcelId:
          type: string
          pattern: "^PP-[0-9]{6}$"
        status:
          $ref: "#/components/schemas/ParcelStatus"
        origin:
          type: string
        destination:
          type: string
        weightGrams:
          type: integer
          description: Added in v1.1 (additive).
        eventCount:
          type: integer
          minimum: 1
        lastEvent:
          $ref: "#/components/schemas/EventView"
        courierId:
          type: string
          pattern: "^CR-[0-9]{2}$"
          description: Added in v1.1 (additive).
        estimatedDelivery:
          type: string
          format: date-time
          nullable: true
          description: Added in v1.1 (additive). The property is present and null when the parcel is DELIVERED.
    HistoryPage:
      type: object
      additionalProperties: true
      required: [parcelId, items, nextCursor, limit]
      properties:
        parcelId:
          type: string
        items:
          type: array
          items:
            $ref: "#/components/schemas/EventView"
        nextCursor:
          type: string
          nullable: true
          description: Cursor of the next page; null (property kept) on the last page.
        limit:
          type: integer
          description: The effective page size.
    ParcelSummary:
      type: object
      additionalProperties: true
      required: [parcelId, status, origin, destination]
      properties:
        parcelId:
          type: string
        status:
          $ref: "#/components/schemas/ParcelStatus"
        origin:
          type: string
        destination:
          type: string
    ParcelPage:
      type: object
      additionalProperties: true
      required: [items, nextCursor, limit]
      properties:
        items:
          type: array
          items:
            $ref: "#/components/schemas/ParcelSummary"
        nextCursor:
          type: string
          nullable: true
        limit:
          type: integer
    EtaView:
      type: object
      additionalProperties: true
      required: [parcelId, courierId, etaMinutes, source]
      properties:
        parcelId:
          type: string
        courierId:
          type: string
        etaMinutes:
          type: integer
        source:
          type: string
          enum: [courier]
    EventCommand:
      type: object
      description: Request body. Strict reader, so unknown properties are rejected with 400 `invalid_request`.
      additionalProperties: false
      required: [eventId, status, location]
      properties:
        eventId:
          type: string
          pattern: "^[A-Za-z0-9._-]{8,64}$"
          description: Idempotency key, unique per parcel.
        status:
          type: string
          description: IN_TRANSIT or DELIVERED. CREATED is a valid name but is always 409 `invalid_transition`; any other value is 400 `invalid_status`.
          example: IN_TRANSIT
        location:
          type: string
          pattern: "^[A-Za-z0-9 .,'-]{1,60}$"
        note:
          type: string
          maxLength: 200
          description: Optional, no control characters; a missing note is stored as an empty string.
    AddEventResult:
      type: object
      additionalProperties: true
      required: [eventId, event, replayed]
      properties:
        eventId:
          type: string
        event:
          $ref: "#/components/schemas/EventView"
        replayed:
          type: boolean
          description: True (HTTP 200) when the same eventId with the same content had already been applied.
`````

## `backend/core/pom.xml`

`````xml
<?xml version="1.0" encoding="UTF-8"?>
<!--
  parcelpath-core: domain, in-memory tracking service, validation, cursor, deadline budget, DTOs, error model,
  consumer-contract checker and the shared HTTP contract suite. No Spring. Jackson 3 (tools.jackson) only, version
  managed by the Boot BOM (UNVERIFIED, check C-01 and C-03). GENERATED / NOT EXECUTED.
-->
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.senior</groupId>
        <artifactId>parcelpath</artifactId>
        <version>1.0.0</version>
        <relativePath>../../pom.xml</relativePath>
    </parent>

    <artifactId>parcelpath-core</artifactId>
    <name>parcelpath-core</name>
    <description>ParcelPath domain, tracking service, validation and contract checks (no Spring)</description>

    <dependencies>
        <dependency>
            <groupId>tools.jackson.core</groupId>
            <artifactId>jackson-databind</artifactId>
        </dependency>
        <dependency>
            <groupId>org.junit.jupiter</groupId>
            <artifactId>junit-jupiter</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
</project>
`````

## `backend/courier-sim/pom.xml`

`````xml
<?xml version="1.0" encoding="UTF-8"?>
<!--
  courier-sim: the slow downstream (port 20405) as a plain JDK com.sun.net.httpserver.HttpServer on a virtual-thread executor.
  No Spring, no third-party dependency: started with  java -cp backend/courier-sim/target/classes com.senior.parcelpath.courier.CourierSimMain
  GENERATED / NOT EXECUTED.
-->
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.senior</groupId>
        <artifactId>parcelpath</artifactId>
        <version>1.0.0</version>
        <relativePath>../../pom.xml</relativePath>
    </parent>

    <artifactId>courier-sim</artifactId>
    <name>courier-sim</name>
    <description>ParcelPath courier ETA simulator with a configurable delay (lab tool, loopback only)</description>

    <dependencies>
        <dependency>
            <groupId>org.junit.jupiter</groupId>
            <artifactId>junit-jupiter</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
</project>
`````

## `backend/grpc-contract/pom.xml`

`````xml
<?xml version="1.0" encoding="UTF-8"?>
<!--
  parcelpath-grpc-contract: src/main/proto/parcelpath/v1/parcel_tracking.proto and the generated messages and stubs
  (package com.senior.parcelpath.grpc.v1). GENERATED / NOT EXECUTED.
  Code generation uses io.github.ascopes:protobuf-maven-plugin, which downloads protoc and protoc-gen-grpc-java from
  Maven Central for the build machine's OS and CPU. Plugin version, option syntax and the osx-aarch_64 binaries are
  UNVERIFIED (check C-02). "@generated=omit" stops the gRPC plugin from emitting @javax.annotation.Generated, so no
  javax.annotation dependency is needed.
-->
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.senior</groupId>
        <artifactId>parcelpath</artifactId>
        <version>1.0.0</version>
        <relativePath>../../pom.xml</relativePath>
    </parent>

    <artifactId>parcelpath-grpc-contract</artifactId>
    <name>parcelpath-grpc-contract</name>
    <description>ParcelPath gRPC contract: proto file and generated stubs</description>

    <dependencies>
        <dependency>
            <groupId>io.grpc</groupId>
            <artifactId>grpc-stub</artifactId>
        </dependency>
        <dependency>
            <groupId>io.grpc</groupId>
            <artifactId>grpc-protobuf</artifactId>
        </dependency>
        <dependency>
            <groupId>com.google.protobuf</groupId>
            <artifactId>protobuf-java</artifactId>
        </dependency>
        <dependency>
            <groupId>org.junit.jupiter</groupId>
            <artifactId>junit-jupiter</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>io.github.ascopes</groupId>
                <artifactId>protobuf-maven-plugin</artifactId>
                <version>${protobuf.maven.plugin.version}</version>
                <configuration>
                    <protocVersion>${protobuf.version}</protocVersion>
                    <binaryMavenPlugins>
                        <binaryMavenPlugin>
                            <groupId>io.grpc</groupId>
                            <artifactId>protoc-gen-grpc-java</artifactId>
                            <version>${grpc.version}</version>
                            <options>@generated=omit</options>
                        </binaryMavenPlugin>
                    </binaryMavenPlugins>
                </configuration>
                <executions>
                    <execution>
                        <goals>
                            <goal>generate</goal>
                        </goals>
                    </execution>
                </executions>
            </plugin>
        </plugins>
    </build>
</project>
`````

## `backend/lab-tools/pom.xml`

`````xml
<?xml version="1.0" encoding="UTF-8"?>
<!--
  lab-tools: command line tools (com.senior.parcelpath.lab.Cli): parity, connbench, grpcbench, serbench, slowload, abort,
  contract, grpc-call. GENERATED / NOT EXECUTED.
  Run with the classes plus the copied dependencies (no fat jar, so service-loader files of grpc stay intact):
    java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*" com.senior.parcelpath.lab.Cli <command> ...
  maven-dependency-plugin copy-dependencies runs in the package phase and writes target/lib (version managed by the Boot
  parent; behaviour UNVERIFIED, check C-01).
-->
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.senior</groupId>
        <artifactId>parcelpath</artifactId>
        <version>1.0.0</version>
        <relativePath>../../pom.xml</relativePath>
    </parent>

    <artifactId>lab-tools</artifactId>
    <name>lab-tools</name>
    <description>ParcelPath laboratory command line tools</description>

    <dependencies>
        <dependency>
            <groupId>com.senior</groupId>
            <artifactId>parcelpath-core</artifactId>
        </dependency>
        <dependency>
            <groupId>com.senior</groupId>
            <artifactId>parcelpath-grpc-contract</artifactId>
        </dependency>
        <dependency>
            <groupId>io.grpc</groupId>
            <artifactId>grpc-netty-shaded</artifactId>
        </dependency>
        <dependency>
            <groupId>io.grpc</groupId>
            <artifactId>grpc-stub</artifactId>
        </dependency>
        <dependency>
            <groupId>io.grpc</groupId>
            <artifactId>grpc-protobuf</artifactId>
        </dependency>
        <dependency>
            <groupId>tools.jackson.core</groupId>
            <artifactId>jackson-databind</artifactId>
        </dependency>
        <dependency>
            <groupId>org.junit.jupiter</groupId>
            <artifactId>junit-jupiter</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-dependency-plugin</artifactId>
                <executions>
                    <execution>
                        <id>copy-runtime-dependencies</id>
                        <phase>package</phase>
                        <goals>
                            <goal>copy-dependencies</goal>
                        </goals>
                        <configuration>
                            <outputDirectory>${project.build.directory}/lib</outputDirectory>
                            <includeScope>runtime</includeScope>
                        </configuration>
                    </execution>
                </executions>
            </plugin>
        </plugins>
    </build>
</project>
`````

## `backend/tracking-mvc/pom.xml`

`````xml
<?xml version="1.0" encoding="UTF-8"?>
<!--
  tracking-mvc: Spring MVC REST (20401), gRPC server (20402), optional TLS connector (20403), JDK HttpClient courier client.
  GENERATED / NOT EXECUTED. Boot 4.0.0 starter names UNVERIFIED (check C-01). grpc-netty-shaded carries its own shaded Netty,
  so it cannot clash with Tomcat or with other Netty versions on the class path.
-->
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.senior</groupId>
        <artifactId>parcelpath</artifactId>
        <version>1.0.0</version>
        <relativePath>../../pom.xml</relativePath>
    </parent>

    <artifactId>tracking-mvc</artifactId>
    <name>tracking-mvc</name>
    <description>ParcelPath tracking service on Spring MVC (platform or virtual threads), with gRPC and local TLS</description>

    <dependencies>
        <dependency>
            <groupId>com.senior</groupId>
            <artifactId>parcelpath-core</artifactId>
        </dependency>
        <dependency>
            <groupId>com.senior</groupId>
            <artifactId>parcelpath-grpc-contract</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-webmvc</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-actuator</artifactId>
        </dependency>
        <dependency>
            <groupId>io.grpc</groupId>
            <artifactId>grpc-netty-shaded</artifactId>
        </dependency>
        <dependency>
            <groupId>io.grpc</groupId>
            <artifactId>grpc-stub</artifactId>
        </dependency>
        <dependency>
            <groupId>io.grpc</groupId>
            <artifactId>grpc-protobuf</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <finalName>tracking-mvc-${project.version}</finalName>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <configuration>
                    <mainClass>com.senior.parcelpath.mvc.ParcelPathMvcApplication</mainClass>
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
        </plugins>
    </build>
</project>
`````

## `backend/tracking-reactive/pom.xml`

`````xml
<?xml version="1.0" encoding="UTF-8"?>
<!--
  tracking-reactive: Spring WebFlux REST (20404) with a WebClient courier call (a genuinely nonblocking HTTP dependency).
  Same REST contract as tracking-mvc; no gRPC, no TLS (known defect 4). GENERATED / NOT EXECUTED.
  Boot 4.0.0 starter names UNVERIFIED (check C-01).
-->
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.senior</groupId>
        <artifactId>parcelpath</artifactId>
        <version>1.0.0</version>
        <relativePath>../../pom.xml</relativePath>
    </parent>

    <artifactId>tracking-reactive</artifactId>
    <name>tracking-reactive</name>
    <description>ParcelPath tracking service on Spring WebFlux (comparison runtime)</description>

    <dependencies>
        <dependency>
            <groupId>com.senior</groupId>
            <artifactId>parcelpath-core</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-webflux</artifactId>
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
        <finalName>tracking-reactive-${project.version}</finalName>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <configuration>
                    <mainClass>com.senior.parcelpath.reactive.ParcelPathReactiveApplication</mainClass>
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
        </plugins>
    </build>
</project>
`````

## `backend/core/src/main/java/com/senior/parcelpath/core/api/AddEventResult.java`

`````java
package com.senior.parcelpath.core.api;

/**
 * Result of posting a courier event: 201 when {@code replayed} is false, 200 when the same event id with the same
 * content was already stored (nothing is appended).
 *
 * @param eventId  the client supplied idempotency key
 * @param event    the stored event
 * @param replayed true when the event had already been applied
 */
public record AddEventResult(String eventId, EventView event, boolean replayed) {
}
`````

## `backend/core/src/main/java/com/senior/parcelpath/core/api/ErrorBody.java`

`````java
package com.senior.parcelpath.core.api;

/**
 * The uniform error body of every REST answer: {@code {"status":N,"error":"code","message":"text"}}.
 *
 * @param status  the HTTP status repeated in the body
 * @param error   the stable error code
 * @param message a short fixed English text without internals
 */
public record ErrorBody(int status, String error, String message) {
}
`````

## `backend/core/src/main/java/com/senior/parcelpath/core/api/EtaView.java`

`````java
package com.senior.parcelpath.core.api;

/**
 * Wire view of the ETA resource {@code GET /api/v1/parcels/{id}/eta}, answered with data from the courier service.
 *
 * @param parcelId   the tracking number
 * @param courierId  the courier that answered
 * @param etaMinutes estimated minutes until delivery
 * @param source     always {@code "courier"}
 */
public record EtaView(String parcelId, String courierId, int etaMinutes, String source) {
}
`````

## `backend/core/src/main/java/com/senior/parcelpath/core/api/EventCommand.java`

`````java
package com.senior.parcelpath.core.api;

/**
 * Request body of {@code POST /api/v1/parcels/{id}/events}. Fields are validated by
 * {@code TrackingService.addEvent}; a {@code null} component means the property was missing.
 *
 * @param eventId  idempotency key, regex {@code ^[A-Za-z0-9._-]{8,64}$}
 * @param status   target status name ({@code IN_TRANSIT} or {@code DELIVERED})
 * @param location regex {@code ^[A-Za-z0-9 .,'-]{1,60}$}
 * @param note     optional, at most 200 characters without control characters; {@code null} is stored as empty
 */
public record EventCommand(String eventId, String status, String location, String note) {
}
`````

## `backend/core/src/main/java/com/senior/parcelpath/core/api/EventView.java`

`````java
package com.senior.parcelpath.core.api;

/**
 * Wire view of one tracking event.
 *
 * @param seq        1-based sequence number within the parcel history
 * @param status     {@code CREATED}, {@code IN_TRANSIT} or {@code DELIVERED}
 * @param location   city or hub where the event happened
 * @param note       free text, empty string when none
 * @param occurredAt UTC ISO-8601 instant with seconds and {@code Z}, for example {@code 2026-01-01T00:00:00Z}
 */
public record EventView(int seq, String status, String location, String note, String occurredAt) {
}
`````

## `backend/core/src/main/java/com/senior/parcelpath/core/api/HistoryPage.java`

`````java
package com.senior.parcelpath.core.api;

import java.util.List;

/**
 * One page of the history of a parcel (oldest event first, keyset pagination).
 *
 * @param parcelId   the tracking number
 * @param items      the events of this page in ascending sequence order
 * @param nextCursor opaque cursor of the next page, {@code null} on the last page
 * @param limit      the effective page size
 */
public record HistoryPage(String parcelId, List<EventView> items, String nextCursor, int limit) {
}
`````

## `backend/core/src/main/java/com/senior/parcelpath/core/api/Limits.java`

`````java
package com.senior.parcelpath.core.api;

/** Shared numeric limits of the ParcelPath contract (brief sections 3.1 and 3.4). */
public final class Limits {

    /** Page size used when the client sends no limit. */
    public static final int DEFAULT_LIMIT = 20;
    /** Largest accepted page size. */
    public static final int MAX_LIMIT = 100;
    /** Largest accepted request body in bytes (413 above). */
    public static final int MAX_BODY_BYTES = 16384;

    /** Deadline budget used when the client sends no {@code X-Deadline-Ms}. */
    public static final long DEFAULT_DEADLINE_MS = 1000;
    /** Largest accepted {@code X-Deadline-Ms}. */
    public static final long MAX_DEADLINE_MS = 5000;
    /** Time kept back from the budget for the work around the courier call. */
    public static final long RESERVE_MS = 50;

    private Limits() {
    }
}
`````

## `backend/core/src/main/java/com/senior/parcelpath/core/api/ParcelPage.java`

`````java
package com.senior.parcelpath.core.api;

import java.util.List;

/**
 * One page of the parcel list (ascending id, keyset pagination).
 *
 * @param items      the parcels of this page
 * @param nextCursor opaque cursor of the next page, {@code null} on the last page
 * @param limit      the effective page size
 */
public record ParcelPage(List<ParcelSummary> items, String nextCursor, int limit) {
}
`````

## `backend/core/src/main/java/com/senior/parcelpath/core/api/ParcelPathException.java`

`````java
package com.senior.parcelpath.core.api;

/**
 * Business or validation failure of ParcelPath that maps one-to-one to an HTTP status and a stable error code.
 *
 * <p>The runtimes turn it into the uniform error body {@link ErrorBody}; the gRPC server maps {@link #code()} to a gRPC
 * status. Messages are fixed English texts and never contain internals (class names, stack traces, file paths).</p>
 */
public class ParcelPathException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int httpStatus;
    private final String code;

    /**
     * Creates the exception.
     *
     * @param httpStatus the HTTP status of the REST answer (for example 400, 404, 409)
     * @param code       the stable error code (for example {@code invalid_cursor})
     * @param message    a short fixed English text safe to show to a client
     */
    public ParcelPathException(int httpStatus, String code, String message) {
        super(message);
        this.httpStatus = httpStatus;
        this.code = code;
    }

    /** Returns the HTTP status of the REST answer. */
    public int httpStatus() {
        return httpStatus;
    }

    /** Returns the stable error code. */
    public String code() {
        return code;
    }
}
`````

## `backend/core/src/main/java/com/senior/parcelpath/core/api/ParcelSummary.java`

`````java
package com.senior.parcelpath.core.api;

/**
 * One row of the parcel list.
 *
 * @param parcelId    the tracking number
 * @param status      current status
 * @param origin      origin city
 * @param destination destination city
 */
public record ParcelSummary(String parcelId, String status, String origin, String destination) {
}
`````

## `backend/core/src/main/java/com/senior/parcelpath/core/api/RequestValidation.java`

`````java
package com.senior.parcelpath.core.api;

import com.senior.parcelpath.core.domain.ParcelId;
import com.senior.parcelpath.core.domain.ParcelStatus;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Parsing and validation of the raw request parameters shared by the REST runtimes and the gRPC server.
 * Every failure is a {@link ParcelPathException} with HTTP status 400.
 */
public final class RequestValidation {

    /** Only plain decimal digits (at most 18, so the value always fits a long); no sign, no spaces. */
    private static final Pattern DIGITS = Pattern.compile("[0-9]{1,18}");

    private RequestValidation() {
    }

    /**
     * Parses the {@code limit} query parameter.
     *
     * @param raw the raw text or {@code null}
     * @return 20 when {@code raw} is null or blank, otherwise the integer in 1..100
     * @throws ParcelPathException 400 {@code invalid_limit} for a non-integer or a value outside 1..100
     */
    public static int limit(String raw) {
        if (raw == null || raw.isBlank()) {
            return Limits.DEFAULT_LIMIT;
        }
        if (!DIGITS.matcher(raw).matches()) {
            throw invalidLimit();
        }
        long value = Long.parseLong(raw);
        if (value < 1 || value > Limits.MAX_LIMIT) {
            throw invalidLimit();
        }
        return (int) value;
    }

    /**
     * Parses the {@code status} filter of the parcel list.
     *
     * @param raw the raw text or {@code null}
     * @return empty when {@code raw} is null or blank, otherwise the parsed status
     * @throws ParcelPathException 400 {@code invalid_status} for an unknown name
     */
    public static Optional<ParcelStatus> statusFilter(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        Optional<ParcelStatus> parsed = ParcelStatus.parse(raw);
        if (parsed.isEmpty()) {
            throw new ParcelPathException(400, "invalid_status",
                    "status must be one of CREATED, IN_TRANSIT, DELIVERED.");
        }
        return parsed;
    }

    /**
     * Parses the {@code X-Deadline-Ms} header.
     *
     * @param headerValue the raw header value or {@code null} when the header is absent
     * @param defaultMs   the budget used when the header is absent
     * @param maxMs       the largest accepted budget
     * @return the budget in milliseconds
     * @throws ParcelPathException 400 {@code invalid_deadline} for a non-integer, a value below 1 or above {@code maxMs}
     */
    public static long deadlineMs(String headerValue, long defaultMs, long maxMs) {
        if (headerValue == null) {
            return defaultMs;
        }
        if (!DIGITS.matcher(headerValue).matches()) {
            throw invalidDeadline(maxMs);
        }
        long value = Long.parseLong(headerValue);
        if (value < 1 || value > maxMs) {
            throw invalidDeadline(maxMs);
        }
        return value;
    }

    /**
     * Validates a tracking number.
     *
     * @param raw the raw path segment
     * @return {@code raw} unchanged when it matches {@code ^PP-[0-9]{6}$}
     * @throws ParcelPathException 400 {@code invalid_parcel_id} otherwise
     */
    public static String parcelId(String raw) {
        if (!ParcelId.isValid(raw)) {
            throw new ParcelPathException(400, "invalid_parcel_id",
                    "The parcel id must look like PP-000001.");
        }
        return raw;
    }

    private static ParcelPathException invalidLimit() {
        return new ParcelPathException(400, "invalid_limit",
                "limit must be an integer between 1 and " + Limits.MAX_LIMIT + ".");
    }

    private static ParcelPathException invalidDeadline(long maxMs) {
        return new ParcelPathException(400, "invalid_deadline",
                "X-Deadline-Ms must be an integer between 1 and " + maxMs + ".");
    }
}
`````

## `backend/core/src/main/java/com/senior/parcelpath/core/api/TrackingView.java`

`````java
package com.senior.parcelpath.core.api;

/**
 * Wire view of the tracking resource {@code GET /api/v1/parcels/{id}/tracking}.
 *
 * <p>{@code courierId}, {@code estimatedDelivery} and {@code weightGrams} are the additive v1.1 fields; the v1 consumer
 * contract does not depend on them. {@code estimatedDelivery} is {@code null} (property kept) for a delivered parcel.</p>
 *
 * @param parcelId          the tracking number
 * @param status            current status
 * @param origin            origin city
 * @param destination       destination city
 * @param weightGrams       parcel weight in grams
 * @param eventCount        number of events in the history
 * @param lastEvent         the most recent event
 * @param courierId         id of the courier assigned to the parcel
 * @param estimatedDelivery UTC ISO-8601 instant or {@code null} when delivered
 */
public record TrackingView(String parcelId, String status, String origin, String destination, int weightGrams,
                           int eventCount, EventView lastEvent, String courierId, String estimatedDelivery) {
}
`````

## `backend/core/src/main/java/com/senior/parcelpath/core/contract/ContractChecker.java`

`````java
package com.senior.parcelpath.core.contract;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Consumer-driven contract check with a tolerant reader (brief section 3.9).
 *
 * <p>A contract file lists only the fields a consumer depends on:
 * {@code {"name":"partner-v1-tracking","required":{"parcelId":"string","lastEvent":"object","lastEvent.seq":"integer",
 * "items[].seq":"integer","nextCursor":"nullable-string"}}}. A dotted key descends into objects, {@code name[].field}
 * checks that field in every element of the array (an empty array passes). Types: {@code string}, {@code integer},
 * {@code object}, {@code array}, {@code nullable-string} (a string or JSON null; the property must still be present).
 * Properties of the actual document that the contract does not mention are ignored: that is what lets a provider add
 * fields without breaking old consumers, while renaming, retyping or removing a required field is reported.</p>
 *
 * <p>JSON is parsed into plain Java values (maps, lists, strings, numbers, null), so a JSON number such as 1.0 is
 * not an {@code integer}.</p>
 */
public final class ContractChecker {

    private static final JsonMapper MAPPER = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    private ContractChecker() {
    }

    /**
     * Checks an actual JSON document against a consumer contract.
     *
     * @param contractJson the contract file content
     * @param actualJson   the response body to check
     * @return one human-readable failure text per missing or wrongly typed field; empty when the contract holds.
     *         Invalid JSON in either argument gives a single failure text; this method never throws.
     */
    public static List<String> check(String contractJson, String actualJson) {
        List<String> failures = new ArrayList<>();
        Object contract;
        Object actual;
        try {
            contract = parse(contractJson);
        } catch (IllegalArgumentException e) {
            failures.add("contract is not valid JSON");
            return failures;
        }
        try {
            actual = parse(actualJson);
        } catch (IllegalArgumentException e) {
            failures.add("actual response is not valid JSON");
            return failures;
        }
        if (!(contract instanceof Map<?, ?> contractMap) || !(contractMap.get("required") instanceof Map<?, ?> required)) {
            failures.add("contract has no \"required\" object");
            return failures;
        }
        String name = contractMap.get("name") instanceof String s && !s.isBlank() ? s : "contract";
        Set<String> declared = new HashSet<>();
        for (Object key : required.keySet()) {
            declared.add(String.valueOf(key));
        }
        for (Map.Entry<?, ?> entry : required.entrySet()) {
            String key = String.valueOf(entry.getKey());
            if (!(entry.getValue() instanceof String type)) {
                failures.add("[" + name + "] " + key + ": contract type must be a string");
                continue;
            }
            if (!isKnownType(type)) {
                failures.add("[" + name + "] " + key + ": unknown contract type '" + type + "'");
                continue;
            }
            String[] segments = key.split("\\.", -1);
            walk(name, actual, segments, 0, key, "", type, declared, failures);
        }
        return failures;
    }

    /**
     * Parses JSON into plain Java values (shared with {@link HttpContractSuite}).
     *
     * @param json the JSON text
     * @return a Map, List, String, Number, Boolean or {@code null} (for the JSON literal null)
     * @throws IllegalArgumentException when the text is {@code null} or not valid JSON
     */
    static Object parse(String json) {
        if (json == null) {
            throw new IllegalArgumentException("json is null");
        }
        try {
            return MAPPER.readValue(json, Object.class);
        } catch (JacksonException e) {
            throw new IllegalArgumentException("invalid JSON (" + e.getClass().getSimpleName() + ")", e);
        }
    }

    /**
     * Follows a path of property names through nested maps.
     *
     * @return the value, or {@code null} when a step is missing or not an object (also for a JSON null)
     */
    static Object at(Object node, String... path) {
        Object current = node;
        for (String step : path) {
            if (current instanceof Map<?, ?> map) {
                current = map.get(step);
            } else {
                return null;
            }
        }
        return current;
    }

    /** Tells whether {@code node} is an object that contains the property, even when its value is JSON null. */
    static boolean has(Object node, String key) {
        return node instanceof Map<?, ?> map && map.containsKey(key);
    }

    private static boolean isKnownType(String type) {
        return switch (type) {
            case "string", "integer", "object", "array", "nullable-string" -> true;
            default -> false;
        };
    }

    /**
     * Resolves segment {@code index} of the key against {@code current}. {@code shown} is the path printed in failures.
     * When an intermediate property is missing and that intermediate path is itself a declared key, the failure is
     * reported by that key and skipped here, so a removed object is not reported twice.
     */
    private static void walk(String name, Object current, String[] segments, int index, String key, String shown,
                             String type, Set<String> declared, List<String> failures) {
        String segment = segments[index];
        boolean array = segment.endsWith("[]");
        String property = array ? segment.substring(0, segment.length() - 2) : segment;
        String path = shown.isEmpty() ? property : shown + "." + property;
        boolean last = index == segments.length - 1;

        if (!(current instanceof Map<?, ?> map)) {
            failures.add("[" + name + "] " + (shown.isEmpty() ? "(root)" : shown) + ": expected object but got "
                    + typeName(current));
            return;
        }
        if (property.isEmpty()) {
            failures.add("[" + name + "] " + key + ": contract key has an empty segment");
            return;
        }
        boolean reportHere = last || !declared.contains(declaredPrefix(segments, index));
        if (!map.containsKey(property)) {
            if (reportHere) {
                failures.add("[" + name + "] " + path + ": missing field (expected " + (last ? type : "object") + ")");
            }
            return;
        }
        Object value = map.get(property);
        if (array) {
            if (!(value instanceof List<?> list)) {
                if (reportHere) {
                    failures.add("[" + name + "] " + path + ": expected array but got " + typeName(value));
                }
                return;
            }
            for (int i = 0; i < list.size(); i++) {
                String elementPath = path + "[" + i + "]";
                if (last) {
                    checkType(name, elementPath, list.get(i), type, failures);
                } else {
                    walk(name, list.get(i), segments, index + 1, key, elementPath, type, declared, failures);
                }
            }
            return;
        }
        if (last) {
            checkType(name, path, value, type, failures);
        } else {
            walk(name, value, segments, index + 1, key, path, type, declared, failures);
        }
    }

    /** The contract key that describes the property at {@code index} itself (segments up to it, without "[]"). */
    private static String declaredPrefix(String[] segments, int index) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i <= index; i++) {
            if (i > 0) {
                sb.append('.');
            }
            String segment = segments[i];
            if (i == index && segment.endsWith("[]")) {
                segment = segment.substring(0, segment.length() - 2);
            }
            sb.append(segment);
        }
        return sb.toString();
    }

    private static void checkType(String name, String path, Object value, String type, List<String> failures) {
        boolean ok = switch (type) {
            case "string" -> value instanceof String;
            case "integer" -> value instanceof Integer || value instanceof Long || value instanceof BigInteger;
            case "object" -> value instanceof Map<?, ?>;
            case "array" -> value instanceof List<?>;
            case "nullable-string" -> value == null || value instanceof String;
            default -> false;
        };
        if (!ok) {
            failures.add("[" + name + "] " + path + ": expected " + type + " but got " + typeName(value));
        }
    }

    private static String typeName(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof String) {
            return "string";
        }
        if (value instanceof Integer || value instanceof Long || value instanceof BigInteger) {
            return "integer";
        }
        if (value instanceof Number) {
            return "number";
        }
        if (value instanceof Boolean) {
            return "boolean";
        }
        if (value instanceof Map<?, ?>) {
            return "object";
        }
        if (value instanceof List<?>) {
            return "array";
        }
        return value.getClass().getSimpleName();
    }
}
`````

## `backend/core/src/main/java/com/senior/parcelpath/core/contract/HttpContractSuite.java`

`````java
package com.senior.parcelpath.core.contract;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * The REST behaviour contract of brief section 3.1 as an executable check against a running runtime (MVC or WebFlux).
 * It is used by the contract tests of both runtimes and by the lab tool {@code contract}.
 *
 * <p>The suite never throws for a failed check: every deviation becomes one text of the form
 * {@code "check name: expected X got Y"}, transport problems included. An empty list means the contract holds. Error
 * bodies are checked by exact HTTP status and by the {@code error} code (and for the uniform error shape and for the
 * absence of stack traces).</p>
 *
 * <p>Expected state: a freshly started or reset runtime. The read-only checks come first. With a courier token the
 * suite also posts events, but only to PP-000030 (CREATED in the fixture), using event ids derived from
 * {@link System#nanoTime()} so a rerun never collides; after a first run PP-000030 is IN_TRANSIT, which the
 * IN_TRANSIT list count tolerates (40 or 41). PP-000050 and PP-000100 are never modified. The ETA checks never call
 * the courier simulator (every ETA request used here fails before that point).</p>
 */
public final class HttpContractSuite {

    private static final String JSON = "application/json";
    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private static final String ERROR_CONTRACT =
            "{\"name\":\"error-body\",\"required\":{\"status\":\"integer\",\"error\":\"string\",\"message\":\"string\"}}";
    private static final String TRACKING_CONTRACT = "{\"name\":\"tracking\",\"required\":{"
            + "\"parcelId\":\"string\",\"status\":\"string\",\"origin\":\"string\",\"destination\":\"string\","
            + "\"weightGrams\":\"integer\",\"eventCount\":\"integer\",\"lastEvent\":\"object\","
            + "\"lastEvent.seq\":\"integer\",\"lastEvent.status\":\"string\",\"lastEvent.location\":\"string\","
            + "\"lastEvent.note\":\"string\",\"lastEvent.occurredAt\":\"string\","
            + "\"courierId\":\"string\",\"estimatedDelivery\":\"nullable-string\"}}";
    private static final String HISTORY_CONTRACT = "{\"name\":\"history\",\"required\":{"
            + "\"parcelId\":\"string\",\"items\":\"array\",\"items[].seq\":\"integer\",\"items[].status\":\"string\","
            + "\"items[].location\":\"string\",\"items[].note\":\"string\",\"items[].occurredAt\":\"string\","
            + "\"nextCursor\":\"nullable-string\",\"limit\":\"integer\"}}";
    private static final String LIST_CONTRACT = "{\"name\":\"list\",\"required\":{"
            + "\"items\":\"array\",\"items[].parcelId\":\"string\",\"items[].status\":\"string\","
            + "\"items[].origin\":\"string\",\"items[].destination\":\"string\","
            + "\"nextCursor\":\"nullable-string\",\"limit\":\"integer\"}}";
    private static final String ADD_EVENT_CONTRACT = "{\"name\":\"add-event\",\"required\":{"
            + "\"eventId\":\"string\",\"event\":\"object\",\"event.seq\":\"integer\",\"event.status\":\"string\","
            + "\"event.location\":\"string\",\"event.occurredAt\":\"string\"}}";

    private HttpContractSuite() {
    }

    /**
     * Runs every check.
     *
     * @param baseUrl          for example {@code http://127.0.0.1:20401} (no trailing path)
     * @param courierTokenOrNull the courier token; when {@code null} the courier event checks are skipped. The token is
     *                         only sent as a request header and never appears in a failure text
     * @return the failure texts, empty when everything passed
     */
    public static List<String> run(String baseUrl, String courierTokenOrNull) {
        Objects.requireNonNull(baseUrl, "baseUrl");
        String base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        HttpClient client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(TIMEOUT)
                .build();
        Ctx ctx = new Ctx(client, base, courierTokenOrNull);
        try {
            section(ctx, "health", () -> health(ctx));
            section(ctx, "tracking", () -> tracking(ctx));
            section(ctx, "invalid-ids", () -> invalidIds(ctx));
            section(ctx, "history", () -> history(ctx));
            section(ctx, "history-errors", () -> historyErrors(ctx));
            section(ctx, "list", () -> list(ctx));
            section(ctx, "list-errors", () -> listErrors(ctx));
            section(ctx, "routing", () -> routing(ctx));
            section(ctx, "request-id", () -> requestId(ctx));
            section(ctx, "eta", () -> eta(ctx));
            if (courierTokenOrNull != null) {
                section(ctx, "courier-events", () -> courierEvents(ctx));
            }
        } finally {
            client.close();
        }
        return ctx.failures;
    }

    /** Runs one group of checks; an unexpected exception becomes a failure instead of aborting the suite. */
    private static void section(Ctx ctx, String name, Runnable body) {
        try {
            body.run();
        } catch (RuntimeException e) {
            ctx.fail(name, "the checks to run", "unexpected " + e.getClass().getSimpleName());
        }
    }

    // ------------------------------------------------------------------------------------------------ sections

    private static void health(Ctx c) {
        Resp r = c.get("/actuator/health");
        c.status("health", r, 200);
        c.equalsText("health.status", "UP", asText(ContractChecker.at(parseOrNull(r.body()), "status")));
    }

    private static void tracking(Ctx c) {
        Resp r = c.get("/api/v1/parcels/PP-000050/tracking");
        c.status("tracking PP-000050", r, 200);
        c.contract("tracking PP-000050", TRACKING_CONTRACT, r);
        Object j = parseOrNull(r.body());
        c.equalsText("tracking PP-000050 parcelId", "PP-000050", asText(ContractChecker.at(j, "parcelId")));
        c.equalsText("tracking PP-000050 status", "IN_TRANSIT", asText(ContractChecker.at(j, "status")));
        c.equalsNumber("tracking PP-000050 eventCount", 45, ContractChecker.at(j, "eventCount"));
        c.equalsNumber("tracking PP-000050 lastEvent.seq", 45, ContractChecker.at(j, "lastEvent", "seq"));
        c.equalsText("tracking PP-000050 lastEvent.status", "IN_TRANSIT", asText(ContractChecker.at(j, "lastEvent", "status")));
        c.headerContains("tracking PP-000050", r, "Cache-Control", "no-store");
        c.headerPresent("tracking PP-000050", r, "X-Request-Id");

        Resp created = c.get("/api/v1/parcels/PP-000001/tracking");
        c.status("tracking PP-000001", created, 200);
        Object cj = parseOrNull(created.body());
        c.equalsText("tracking PP-000001 status", "CREATED", asText(ContractChecker.at(cj, "status")));
        c.equalsNumber("tracking PP-000001 eventCount", 1, ContractChecker.at(cj, "eventCount"));
        c.check("tracking PP-000001 estimatedDelivery is a string", ContractChecker.at(cj, "estimatedDelivery") instanceof String,
                "a timestamp string", String.valueOf(ContractChecker.at(cj, "estimatedDelivery")));

        Resp delivered = c.get("/api/v1/parcels/PP-000100/tracking");
        c.status("tracking PP-000100", delivered, 200);
        Object dj = parseOrNull(delivered.body());
        c.equalsText("tracking PP-000100 status", "DELIVERED", asText(ContractChecker.at(dj, "status")));
        c.check("tracking PP-000100 estimatedDelivery is present and null",
                ContractChecker.has(dj, "estimatedDelivery") && ContractChecker.at(dj, "estimatedDelivery") == null,
                "\"estimatedDelivery\":null", abbreviate(delivered.body()));

        c.error("tracking unknown PP-000999", c.get("/api/v1/parcels/PP-000999/tracking"), 404, "parcel_not_found");
    }

    private static void invalidIds(Ctx c) {
        String[] bad = {"PP-12", "pp-000001", "PP-0000011", "PP-00000A", "%20"};
        for (String id : bad) {
            c.error("tracking invalid id " + id, c.get("/api/v1/parcels/" + id + "/tracking"), 400, "invalid_parcel_id");
        }
        c.error("history invalid id PP-12", c.get("/api/v1/parcels/PP-12/history"), 400, "invalid_parcel_id");
        c.error("eta invalid id PP-12", c.get("/api/v1/parcels/PP-12/eta"), 400, "invalid_parcel_id");
    }

    private static void history(Ctx c) {
        String cursor = null;
        int expectedSeq = 1;
        int[] pageSizes = {20, 20, 5};
        for (int page = 0; page < pageSizes.length; page++) {
            String label = "history PP-000050 page " + (page + 1);
            String path = "/api/v1/parcels/PP-000050/history?limit=20" + (cursor == null ? "" : "&cursor=" + cursor);
            Resp r = c.get(path);
            c.status(label, r, 200);
            c.contract(label, HISTORY_CONTRACT, r);
            Object j = parseOrNull(r.body());
            Object items = ContractChecker.at(j, "items");
            if (!(items instanceof List<?> list)) {
                return;
            }
            c.equalsNumber(label + " size", pageSizes[page], list.size());
            c.equalsNumber(label + " limit", 20, ContractChecker.at(j, "limit"));
            for (Object item : list) {
                Object seq = ContractChecker.at(item, "seq");
                c.equalsNumber(label + " seq continuity", expectedSeq, seq);
                expectedSeq++;
            }
            Object next = ContractChecker.at(j, "nextCursor");
            if (page < pageSizes.length - 1) {
                c.check(label + " nextCursor is a string", next instanceof String s && !s.isEmpty(),
                        "a non-empty cursor", String.valueOf(next));
                if (!(next instanceof String)) {
                    return;
                }
                cursor = (String) next;
            } else {
                c.check(label + " nextCursor is null", ContractChecker.has(j, "nextCursor") && next == null,
                        "\"nextCursor\":null", String.valueOf(next));
            }
        }
        c.equalsNumber("history PP-000050 total events walked", 45, expectedSeq - 1);

        Resp all = c.get("/api/v1/parcels/PP-000050/history?limit=100");
        c.status("history limit=100", all, 200);
        Object aj = parseOrNull(all.body());
        c.equalsNumber("history limit=100 size", 45, sizeOf(ContractChecker.at(aj, "items")));
        c.equalsNumber("history limit=100 limit", 100, ContractChecker.at(aj, "limit"));
        c.check("history limit=100 nextCursor is null", ContractChecker.has(aj, "nextCursor")
                && ContractChecker.at(aj, "nextCursor") == null, "\"nextCursor\":null", abbreviate(all.body()));

        Resp dflt = c.get("/api/v1/parcels/PP-000050/history");
        c.status("history default limit", dflt, 200);
        Object dj = parseOrNull(dflt.body());
        c.equalsNumber("history default limit value", 20, ContractChecker.at(dj, "limit"));
        c.equalsNumber("history default limit size", 20, sizeOf(ContractChecker.at(dj, "items")));
        c.headerContains("history", dflt, "Cache-Control", "no-store");

        c.error("history unknown PP-000999", c.get("/api/v1/parcels/PP-000999/history"), 404, "parcel_not_found");
    }

    private static void historyErrors(Ctx c) {
        String[] badLimits = {"0", "101", "abc", "-1"};
        for (String limit : badLimits) {
            c.error("history limit=" + limit, c.get("/api/v1/parcels/PP-000050/history?limit=" + limit), 400, "invalid_limit");
        }
        c.error("history cursor garbage", c.get("/api/v1/parcels/PP-000050/history?cursor=not-a-cursor"), 400, "invalid_cursor");
        String listCursor = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("l1:PP-000001".getBytes(StandardCharsets.UTF_8));
        c.error("history cursor of the list kind", c.get("/api/v1/parcels/PP-000050/history?cursor=" + listCursor),
                400, "invalid_cursor");
    }

    private static void list(Ctx c) {
        Resp all = c.get("/api/v1/parcels?limit=100");
        c.status("list limit=100", all, 200);
        c.contract("list limit=100", LIST_CONTRACT, all);
        Object aj = parseOrNull(all.body());
        c.equalsNumber("list limit=100 size", 100, sizeOf(ContractChecker.at(aj, "items")));
        c.equalsNumber("list limit=100 limit", 100, ContractChecker.at(aj, "limit"));
        c.check("list limit=100 nextCursor is null", ContractChecker.has(aj, "nextCursor")
                && ContractChecker.at(aj, "nextCursor") == null, "\"nextCursor\":null", abbreviate(all.body()));
        if (ContractChecker.at(aj, "items") instanceof List<?> items && items.size() == 100) {
            c.equalsText("list first id", "PP-000001", asText(ContractChecker.at(items.get(0), "parcelId")));
            c.equalsText("list last id", "PP-000100", asText(ContractChecker.at(items.get(99), "parcelId")));
        }

        Resp dflt = c.get("/api/v1/parcels");
        c.status("list default limit", dflt, 200);
        Object dj = parseOrNull(dflt.body());
        c.equalsNumber("list default limit value", 20, ContractChecker.at(dj, "limit"));
        c.equalsNumber("list default size", 20, sizeOf(ContractChecker.at(dj, "items")));
        c.check("list default nextCursor is a string", ContractChecker.at(dj, "nextCursor") instanceof String,
                "a cursor", String.valueOf(ContractChecker.at(dj, "nextCursor")));

        // PP-000030 is CREATED in the fixture; a previous run of the courier checks moves it to IN_TRANSIT.
        Resp p30 = c.get("/api/v1/parcels/PP-000030/tracking");
        boolean drifted = "IN_TRANSIT".equals(asText(ContractChecker.at(parseOrNull(p30.body()), "status")));
        int expectedInTransit = drifted ? 41 : 40;
        walkStatus(c, "IN_TRANSIT", 15, expectedInTransit);
        walkStatus(c, "DELIVERED", 100, 30);
    }

    /** Follows the cursors of a status-filtered list until nextCursor is null and checks count, order and status. */
    private static void walkStatus(Ctx c, String status, int pageLimit, int expectedCount) {
        String label = "list status=" + status;
        String cursor = null;
        int count = 0;
        String previousId = "";
        Set<String> seen = new HashSet<>();
        for (int guard = 0; guard < 20; guard++) {
            String path = "/api/v1/parcels?status=" + status + "&limit=" + pageLimit
                    + (cursor == null ? "" : "&cursor=" + cursor);
            Resp r = c.get(path);
            c.status(label + " page " + (guard + 1), r, 200);
            Object j = parseOrNull(r.body());
            if (!(ContractChecker.at(j, "items") instanceof List<?> items)) {
                return;
            }
            for (Object item : items) {
                String id = asText(ContractChecker.at(item, "parcelId"));
                c.equalsText(label + " item status", status, asText(ContractChecker.at(item, "status")));
                c.check(label + " ids ascending and unique", id != null && id.compareTo(previousId) > 0 && seen.add(id),
                        "an id greater than " + previousId, String.valueOf(id));
                previousId = id == null ? previousId : id;
                count++;
            }
            Object next = ContractChecker.at(j, "nextCursor");
            if (next == null) {
                c.equalsNumber(label + " total count", expectedCount, count);
                return;
            }
            if (!(next instanceof String)) {
                c.fail(label + " nextCursor", "a string or null", String.valueOf(next));
                return;
            }
            cursor = (String) next;
        }
        c.fail(label, "the cursor chain to end within 20 pages", "no end");
    }

    private static void listErrors(Ctx c) {
        c.error("list status=lost", c.get("/api/v1/parcels?status=lost"), 400, "invalid_status");
        c.error("list status=in_transit (lower case)", c.get("/api/v1/parcels?status=in_transit"), 400, "invalid_status");
        String[] badLimits = {"0", "101", "abc"};
        for (String limit : badLimits) {
            c.error("list limit=" + limit, c.get("/api/v1/parcels?limit=" + limit), 400, "invalid_limit");
        }
        c.error("list cursor garbage", c.get("/api/v1/parcels?cursor=not-a-cursor"), 400, "invalid_cursor");
        String historyCursor = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("h1:5".getBytes(StandardCharsets.UTF_8));
        c.error("list cursor of the history kind", c.get("/api/v1/parcels?cursor=" + historyCursor), 400, "invalid_cursor");
    }

    private static void routing(Ctx c) {
        c.error("unknown path /api/v1/nothing", c.get("/api/v1/nothing"), 404, "not_found");
        c.error("unknown path /nothing", c.get("/nothing"), 404, "not_found");
        // A small body with an explicit Content-Length, so the 411 body-size filter of both runtimes cannot answer first.
        c.error("POST on tracking", c.send("POST", "/api/v1/parcels/PP-000050/tracking", JSON, "{}"), 405, "method_not_allowed");
        c.error("DELETE on tracking", c.send("DELETE", "/api/v1/parcels/PP-000050/tracking", null, null), 405, "method_not_allowed");
    }

    private static void requestId(Ctx c) {
        Resp ok = c.get("/api/v1/parcels/PP-000050/tracking", "X-Request-Id", "contract-Req_01");
        c.equalsText("X-Request-Id echo", "contract-Req_01", ok.header("X-Request-Id"));
        Resp bad = c.get("/api/v1/parcels/PP-000050/tracking", "X-Request-Id", "bad id!");
        String replaced = bad.header("X-Request-Id");
        c.check("X-Request-Id invalid is replaced", replaced != null && !replaced.equals("bad id!") && replaced.length() >= 8,
                "a generated id", String.valueOf(replaced));
        Resp tooLong = c.get("/api/v1/parcels/PP-000050/tracking", "X-Request-Id", "a".repeat(65));
        String replacedLong = tooLong.header("X-Request-Id");
        c.check("X-Request-Id of 65 characters is replaced", replacedLong != null && replacedLong.length() != 65,
                "a generated id", String.valueOf(replacedLong));
        Resp err = c.get("/api/v1/parcels/PP-12/tracking", "X-Request-Id", "contract-Req_02");
        c.equalsText("X-Request-Id echo on an error response", "contract-Req_02", err.header("X-Request-Id"));
    }

    private static void eta(Ctx c) {
        // PP-000001 is CREATED and never modified: a valid deadline would call the courier, an invalid one must not.
        String[] badDeadlines = {"0", "5001", "abc", "-5"};
        for (String deadline : badDeadlines) {
            c.error("eta X-Deadline-Ms=" + deadline,
                    c.get("/api/v1/parcels/PP-000001/eta", "X-Deadline-Ms", deadline), 400, "invalid_deadline");
        }
        c.error("eta unknown PP-000999", c.get("/api/v1/parcels/PP-000999/eta"), 404, "parcel_not_found");
        c.error("eta on a delivered parcel PP-000100", c.get("/api/v1/parcels/PP-000100/eta"), 409, "already_delivered");
    }

    private static void courierEvents(Ctx c) {
        final String target = "/api/v1/parcels/PP-000030/events";
        final String run = Long.toString(System.nanoTime());
        final String token = c.token;
        final String[] auth = {"X-Courier-Token", token};
        final String valid = eventJson("ct-" + run + "-v", "IN_TRANSIT", "Aster Hub", "contract suite");

        c.error("events without token", c.send("POST", target, JSON, valid), 401, "unauthorized");
        c.error("events with a wrong token", c.send("POST", target, JSON, valid, "X-Courier-Token", "wrong-token-for-suite"),
                401, "unauthorized");
        c.error("events with an unknown parcel", c.send("POST", "/api/v1/parcels/PP-000999/events", JSON, valid, auth),
                404, "parcel_not_found");
        c.error("events with an invalid parcel id", c.send("POST", "/api/v1/parcels/PP-12/events", JSON, valid, auth),
                400, "invalid_parcel_id");
        c.error("events with a wrong media type", c.send("POST", target, "text/plain", valid, auth),
                415, "unsupported_media_type");
        c.error("events with malformed JSON",
                c.send("POST", target, JSON, "{\"eventId\": \"ct-" + run + "-m\", \"status\":", auth), 400, "malformed_json");
        c.error("events with an unknown property",
                c.send("POST", target, JSON, "{\"eventId\":\"ct-" + run + "-u\",\"status\":\"IN_TRANSIT\","
                        + "\"location\":\"Aster Hub\",\"color\":\"red\"}", auth), 400, "invalid_request");
        c.error("events with a missing property",
                c.send("POST", target, JSON, "{\"eventId\":\"ct-" + run + "-p\",\"status\":\"IN_TRANSIT\"}", auth),
                400, "invalid_request");
        c.error("events with a short eventId",
                c.send("POST", target, JSON, eventJson("short", "IN_TRANSIT", "Aster Hub", null), auth), 400, "invalid_request");
        c.error("events with an invalid location",
                c.send("POST", target, JSON, eventJson("ct-" + run + "-l", "IN_TRANSIT", "<script>", null), auth),
                400, "invalid_request");
        c.error("events with a note of 201 characters",
                c.send("POST", target, JSON, eventJson("ct-" + run + "-n", "IN_TRANSIT", "Aster Hub", "n".repeat(201)), auth),
                400, "invalid_request");
        c.error("events with an invalid status",
                c.send("POST", target, JSON, eventJson("ct-" + run + "-s", "LOST", "Aster Hub", null), auth), 400, "invalid_status");
        c.error("events posting CREATED",
                c.send("POST", target, JSON, eventJson("ct-" + run + "-c", "CREATED", "Aster Hub", null), auth),
                409, "invalid_transition");

        // Oversize body: 16384 bytes is the limit, this body is about 17 KB (Content-Length is set by the client).
        c.error("events with an oversize body",
                c.send("POST", target, JSON, eventJson("ct-" + run + "-o", "IN_TRANSIT", "Aster Hub", "n".repeat(17000)), auth),
                413, "payload_too_large");

        long before = eventCountOf(c, "PP-000030");
        Resp created = c.send("POST", target, JSON, valid, auth);
        c.status("events valid IN_TRANSIT", created, 201);
        c.contract("events valid IN_TRANSIT", ADD_EVENT_CONTRACT, created);
        Object cj = parseOrNull(created.body());
        c.check("events valid IN_TRANSIT replayed is false", Boolean.FALSE.equals(ContractChecker.at(cj, "replayed")),
                "\"replayed\":false", abbreviate(created.body()));
        c.equalsText("events valid IN_TRANSIT eventId", "ct-" + run + "-v", asText(ContractChecker.at(cj, "eventId")));
        c.equalsNumber("events valid IN_TRANSIT seq", before + 1, ContractChecker.at(cj, "event", "seq"));

        Resp replay = c.send("POST", target, JSON, valid, auth);
        c.status("events same body again", replay, 200);
        Object rj = parseOrNull(replay.body());
        c.check("events same body again replayed is true", Boolean.TRUE.equals(ContractChecker.at(rj, "replayed")),
                "\"replayed\":true", abbreviate(replay.body()));
        c.equalsNumber("events same body again seq", before + 1, ContractChecker.at(rj, "event", "seq"));
        c.equalsNumber("events count after the replay", before + 1, eventCountOf(c, "PP-000030"));

        c.error("events same eventId with another location",
                c.send("POST", target, JSON, eventJson("ct-" + run + "-v", "IN_TRANSIT", "Birch Depot", "contract suite"), auth),
                409, "event_id_reused");
        c.equalsNumber("events count after event_id_reused", before + 1, eventCountOf(c, "PP-000030"));

        long deliveredBefore = eventCountOf(c, "PP-000100");
        c.error("events IN_TRANSIT after DELIVERED",
                c.send("POST", "/api/v1/parcels/PP-000100/events", JSON,
                        eventJson("ct-" + run + "-d", "IN_TRANSIT", "Aster Hub", null), auth),
                409, "invalid_transition");
        c.equalsNumber("events count of PP-000100 unchanged", deliveredBefore, eventCountOf(c, "PP-000100"));
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private static long eventCountOf(Ctx c, String parcelId) {
        Resp r = c.get("/api/v1/parcels/" + parcelId + "/tracking");
        Object count = ContractChecker.at(parseOrNull(r.body()), "eventCount");
        return count instanceof Number n ? n.longValue() : -1L;
    }

    /** Builds a request body from plain ASCII values that need no escaping; a null note is left out. */
    private static String eventJson(String eventId, String status, String location, String note) {
        StringBuilder sb = new StringBuilder("{\"eventId\":\"").append(eventId)
                .append("\",\"status\":\"").append(status)
                .append("\",\"location\":\"").append(location).append('"');
        if (note != null) {
            sb.append(",\"note\":\"").append(note).append('"');
        }
        return sb.append('}').toString();
    }

    private static Object parseOrNull(String body) {
        try {
            return ContractChecker.parse(body);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String asText(Object value) {
        return value instanceof String s ? s : null;
    }

    private static int sizeOf(Object value) {
        return value instanceof List<?> list ? list.size() : -1;
    }

    private static String abbreviate(String body) {
        if (body == null) {
            return "null";
        }
        String flat = body.replace('\n', ' ').replace('\r', ' ');
        return flat.length() <= 200 ? flat : flat.substring(0, 200) + "...";
    }

    /** One HTTP answer; status -1 means the exchange failed before an answer arrived (the body holds the reason). */
    private record Resp(int status, String body, HttpHeaders headers) {
        String header(String name) {
            return headers.firstValue(name).orElse(null);
        }
    }

    /** Shared state of one run: the client, the base URL, the optional token and the collected failures. */
    private static final class Ctx {
        private final HttpClient client;
        private final String base;
        private final String token;
        private final List<String> failures = new ArrayList<>();

        Ctx(HttpClient client, String base, String token) {
            this.client = client;
            this.base = base;
            this.token = token;
        }

        void fail(String name, String expected, String got) {
            failures.add(name + ": expected " + expected + " got " + got);
        }

        void check(String name, boolean ok, String expected, String got) {
            if (!ok) {
                fail(name, expected, got);
            }
        }

        void equalsText(String name, String expected, String actual) {
            if (!Objects.equals(expected, actual)) {
                fail(name, String.valueOf(expected), String.valueOf(actual));
            }
        }

        void equalsNumber(String name, long expected, Object actual) {
            if (!(actual instanceof Number n) || n.longValue() != expected) {
                fail(name, Long.toString(expected), String.valueOf(actual));
            }
        }

        void status(String name, Resp r, int expected) {
            if (r.status() != expected) {
                fail(name, "status " + expected, describe(r));
            }
        }

        void headerContains(String name, Resp r, String header, String fragment) {
            String value = r.header(header);
            if (value == null || !value.contains(fragment)) {
                fail(name + " header " + header, "a value containing " + fragment, String.valueOf(value));
            }
        }

        void headerPresent(String name, Resp r, String header) {
            if (r.header(header) == null) {
                fail(name + " header " + header, "a value", "no header");
            }
        }

        void contract(String name, String contractJson, Resp r) {
            if (r.status() < 0) {
                return;
            }
            for (String failure : ContractChecker.check(contractJson, r.body())) {
                failures.add(name + ": expected the contract to hold got " + failure);
            }
        }

        /** Exact status, exact error code, uniform error body shape, and no internals in the body. */
        void error(String name, Resp r, int expectedStatus, String expectedCode) {
            if (r.status() != expectedStatus) {
                fail(name, "status " + expectedStatus + " " + expectedCode, describe(r));
                return;
            }
            Object json = parseOrNull(r.body());
            String code = asText(ContractChecker.at(json, "error"));
            if (!expectedCode.equals(code)) {
                fail(name, "error " + expectedCode, "error " + code);
            }
            Object bodyStatus = ContractChecker.at(json, "status");
            if (!(bodyStatus instanceof Number n) || n.intValue() != expectedStatus) {
                fail(name, "body status " + expectedStatus, String.valueOf(bodyStatus));
            }
            for (String failure : ContractChecker.check(ERROR_CONTRACT, r.body())) {
                failures.add(name + ": expected the error body shape got " + failure);
            }
            String body = r.body() == null ? "" : r.body();
            if (body.contains("Exception") || body.contains("\tat ") || body.contains("com.senior.")) {
                fail(name, "an error body without internals", abbreviate(body));
            }
        }

        Resp get(String path, String... headers) {
            return send("GET", path, null, null, headers);
        }

        /**
         * Sends one request. {@code headers} are name/value pairs. A transport problem (refused, reset, timeout)
         * is returned as status -1 so the caller records a normal failure.
         */
        Resp send(String method, String path, String contentType, String body, String... headers) {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base + path)).timeout(TIMEOUT);
            for (int i = 0; i + 1 < headers.length; i += 2) {
                builder.header(headers[i], headers[i + 1]);
            }
            if (contentType != null) {
                builder.header("Content-Type", contentType);
            }
            HttpRequest.BodyPublisher publisher = body == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8);
            HttpRequest request = builder.method(method, publisher).build();
            try {
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
                return new Resp(response.statusCode(), response.body(), response.headers());
            } catch (IOException e) {
                return transportFailure(e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return transportFailure(e);
            }
        }

        private static Resp transportFailure(Exception e) {
            return new Resp(-1, "transport error " + e.getClass().getSimpleName(),
                    HttpHeaders.of(Map.of(), (name, value) -> true));
        }

        private String describe(Resp r) {
            return "status " + r.status() + " body " + abbreviate(r.body());
        }
    }
}
`````

## `backend/core/src/main/java/com/senior/parcelpath/core/deadline/DeadlineBudget.java`

`````java
package com.senior.parcelpath.core.deadline;

/**
 * A time budget that starts running when it is created and is measured with the monotonic clock
 * ({@link System#nanoTime()}), so wall-clock jumps cannot stretch or shrink it.
 *
 * <p>The budget is spent from the outside inwards: a handler creates it with the client's deadline, and every
 * downstream call receives only what is left ({@link #courierTimeoutMs(long)}), which is how a deadline propagates.</p>
 */
public final class DeadlineBudget {

    private static final long NANOS_PER_MILLI = 1_000_000L;

    private final long totalMs;
    private final long startNanos;

    private DeadlineBudget(long totalMs, long startNanos) {
        this.totalMs = totalMs;
        this.startNanos = startNanos;
    }

    /**
     * Starts a budget now.
     *
     * @param totalMs the total budget in milliseconds, not negative
     * @return the running budget
     */
    public static DeadlineBudget ofMillis(long totalMs) {
        if (totalMs < 0) {
            throw new IllegalArgumentException("totalMs must not be negative");
        }
        return new DeadlineBudget(totalMs, System.nanoTime());
    }

    /** Returns the total budget in milliseconds. */
    public long totalMs() {
        return totalMs;
    }

    /**
     * Returns the milliseconds left, rounded up so that a budget that has not yet expired reports at least 1.
     *
     * @return the remaining milliseconds, never negative
     */
    public long remainingMs() {
        long remainingNanos = totalMs * NANOS_PER_MILLI - (System.nanoTime() - startNanos);
        if (remainingNanos <= 0) {
            return 0;
        }
        return (remainingNanos + NANOS_PER_MILLI - 1) / NANOS_PER_MILLI;
    }

    /** Tells whether the whole budget has been spent. */
    public boolean expired() {
        return remainingMs() == 0;
    }

    /**
     * Returns the timeout to give the courier call: what is left minus a reserve for the work around the call, but
     * never less than one millisecond (a zero timeout would mean "no timeout" for some clients).
     *
     * @param reserveMs milliseconds kept back, for example {@code Limits.RESERVE_MS}
     * @return {@code max(1, remainingMs - reserveMs)}
     */
    public long courierTimeoutMs(long reserveMs) {
        return Math.max(1L, remainingMs() - reserveMs);
    }
}
`````

## `backend/core/src/main/java/com/senior/parcelpath/core/domain/Cursor.java`

`````java
package com.senior.parcelpath.core.domain;

import com.senior.parcelpath.core.api.ParcelPathException;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.regex.Pattern;

/**
 * Opaque keyset cursors. A cursor is the base64url text (no padding) of {@code h1:<seq>} (history, the last sequence
 * number already delivered) or {@code l1:<parcelId>} (list, the last id already delivered). Anything that does not
 * decode to exactly this canonical form is rejected with 400 {@code invalid_cursor}. The cursor is not secret and not
 * signed: it is only opaque by convention (clients must not build it).
 */
public final class Cursor {

    private static final String HISTORY_PREFIX = "h1:";
    private static final String LIST_PREFIX = "l1:";
    /** At most nine digits so the value always fits an int. */
    private static final Pattern DIGITS = Pattern.compile("[0-9]{1,9}");
    private static final int MAX_CURSOR_LENGTH = 128;

    private Cursor() {
    }

    /**
     * Encodes a history cursor.
     *
     * @param lastSeq the last sequence number of the page just delivered, at least 1
     * @return the opaque cursor text
     */
    public static String encodeSeq(int lastSeq) {
        if (lastSeq < 1) {
            throw new IllegalArgumentException("lastSeq must be positive");
        }
        return encode(HISTORY_PREFIX + lastSeq);
    }

    /**
     * Decodes a history cursor.
     *
     * @param cursor the cursor text
     * @return the last sequence number already delivered (at least 1)
     * @throws ParcelPathException 400 {@code invalid_cursor} for anything that is not a canonical history cursor
     */
    public static int decodeSeq(String cursor) {
        String plain = decode(cursor);
        if (plain == null || !plain.startsWith(HISTORY_PREFIX)) {
            throw invalid();
        }
        String digits = plain.substring(HISTORY_PREFIX.length());
        if (!DIGITS.matcher(digits).matches()) {
            throw invalid();
        }
        int seq = Integer.parseInt(digits);
        if (seq < 1 || !digits.equals(Integer.toString(seq))) {
            throw invalid();
        }
        return seq;
    }

    /**
     * Encodes a list cursor.
     *
     * @param lastId the last parcel id of the page just delivered
     * @return the opaque cursor text
     */
    public static String encodeId(String lastId) {
        if (!ParcelId.isValid(lastId)) {
            throw new IllegalArgumentException("lastId must be a valid parcel id");
        }
        return encode(LIST_PREFIX + lastId);
    }

    /**
     * Decodes a list cursor.
     *
     * @param cursor the cursor text
     * @return the last parcel id already delivered
     * @throws ParcelPathException 400 {@code invalid_cursor} for anything that is not a canonical list cursor
     */
    public static String decodeId(String cursor) {
        String plain = decode(cursor);
        if (plain == null || !plain.startsWith(LIST_PREFIX)) {
            throw invalid();
        }
        String id = plain.substring(LIST_PREFIX.length());
        if (!ParcelId.isValid(id)) {
            throw invalid();
        }
        return id;
    }

    private static String encode(String plain) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(plain.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Decodes strictly: the text must be the canonical (unpadded, url-safe) encoding of the decoded string, which
     * rejects padding, stray characters, non-zero trailing bits and bytes that are not valid UTF-8.
     */
    private static String decode(String cursor) {
        if (cursor == null || cursor.isEmpty() || cursor.length() > MAX_CURSOR_LENGTH) {
            return null;
        }
        byte[] bytes;
        try {
            bytes = Base64.getUrlDecoder().decode(cursor);
        } catch (IllegalArgumentException e) {
            return null;
        }
        String plain = new String(bytes, StandardCharsets.UTF_8);
        if (!encode(plain).equals(cursor)) {
            return null;
        }
        return plain;
    }

    private static ParcelPathException invalid() {
        return new ParcelPathException(400, "invalid_cursor", "The cursor is not valid.");
    }
}
`````

## `backend/core/src/main/java/com/senior/parcelpath/core/domain/Parcel.java`

`````java
package com.senior.parcelpath.core.domain;

import java.time.Instant;

/**
 * Immutable snapshot of a parcel. A status change creates a new instance.
 *
 * @param id                the tracking number {@code PP-nnnnnn}
 * @param status            current status
 * @param origin            origin city
 * @param destination       destination city
 * @param weightGrams       weight in grams
 * @param courierId         assigned courier {@code CR-nn}
 * @param createdAt         creation instant
 * @param estimatedDelivery estimated delivery instant, {@code null} when the parcel is DELIVERED
 */
public record Parcel(String id, ParcelStatus status, String origin, String destination, int weightGrams,
                     String courierId, Instant createdAt, Instant estimatedDelivery) {
}
`````

## `backend/core/src/main/java/com/senior/parcelpath/core/domain/ParcelId.java`

`````java
package com.senior.parcelpath.core.domain;

import com.senior.parcelpath.core.api.ParcelPathException;

import java.util.Locale;
import java.util.regex.Pattern;

/** Tracking number format: {@code PP-} followed by six digits (regex {@code ^PP-[0-9]{6}$}). */
public final class ParcelId {

    /** Used with {@code matches()}, which requires the whole text to match (a trailing newline does not). */
    private static final Pattern PATTERN = Pattern.compile("PP-[0-9]{6}");

    private ParcelId() {
    }

    /**
     * Tells whether {@code id} is a well-formed tracking number.
     *
     * @param id the text, may be {@code null}
     * @return true for {@code PP-} plus exactly six digits
     */
    public static boolean isValid(String id) {
        return id != null && PATTERN.matcher(id).matches();
    }

    /**
     * Builds the tracking number of a numeric index.
     *
     * @param index a number in 1..999999
     * @return for example {@code PP-000050} for 50
     * @throws IllegalArgumentException when {@code index} is outside 1..999999
     */
    public static String format(int index) {
        if (index < 1 || index > 999_999) {
            throw new IllegalArgumentException("index must be in 1..999999");
        }
        return String.format(Locale.ROOT, "PP-%06d", index);
    }

    /**
     * Extracts the numeric index of a tracking number.
     *
     * @param id a well-formed tracking number
     * @return the number encoded in the six digits
     * @throws ParcelPathException 400 {@code invalid_parcel_id} when {@code id} is not well-formed
     */
    public static int index(String id) {
        if (!isValid(id)) {
            throw new ParcelPathException(400, "invalid_parcel_id", "The parcel id must look like PP-000001.");
        }
        return Integer.parseInt(id.substring(3));
    }
}
`````

## `backend/core/src/main/java/com/senior/parcelpath/core/domain/ParcelStatus.java`

`````java
package com.senior.parcelpath.core.domain;

import java.util.Optional;

/**
 * Lifecycle status of a parcel. The only legal moves are CREATED to IN_TRANSIT, IN_TRANSIT to IN_TRANSIT (another
 * scan) or DELIVERED; DELIVERED is final. Nothing can ever move back to CREATED.
 */
public enum ParcelStatus {
    CREATED,
    IN_TRANSIT,
    DELIVERED;

    /**
     * Tells whether an event with status {@code next} may follow the current status.
     *
     * @param next the status of the proposed event
     * @return true when the transition is legal
     */
    public boolean canBeFollowedBy(ParcelStatus next) {
        return switch (this) {
            case CREATED -> next == IN_TRANSIT;
            case IN_TRANSIT -> next == IN_TRANSIT || next == DELIVERED;
            case DELIVERED -> false;
        };
    }

    /**
     * Parses a status name. Only the exact upper-case enum name is accepted (no trimming, no case folding).
     *
     * @param s the text, may be {@code null}
     * @return the status, or empty when {@code s} is null or not an exact name
     */
    public static Optional<ParcelStatus> parse(String s) {
        if (s == null) {
            return Optional.empty();
        }
        for (ParcelStatus status : values()) {
            if (status.name().equals(s)) {
                return Optional.of(status);
            }
        }
        return Optional.empty();
    }
}
`````

## `backend/core/src/main/java/com/senior/parcelpath/core/domain/TrackingEvent.java`

`````java
package com.senior.parcelpath.core.domain;

import java.time.Instant;

/**
 * One immutable event of a parcel history.
 *
 * @param seq        1-based sequence number, contiguous within the parcel
 * @param status     status reported by the event
 * @param location   city or hub
 * @param note       free text, never null (empty string when none)
 * @param occurredAt instant of the event, whole seconds
 * @param eventId    client idempotency key; {@code null} for fixture events
 */
public record TrackingEvent(int seq, ParcelStatus status, String location, String note, Instant occurredAt,
                            String eventId) {
}
`````

## `backend/core/src/main/java/com/senior/parcelpath/core/service/Fixture.java`

`````java
package com.senior.parcelpath.core.service;

import com.senior.parcelpath.core.domain.Parcel;
import com.senior.parcelpath.core.domain.ParcelId;
import com.senior.parcelpath.core.domain.ParcelStatus;
import com.senior.parcelpath.core.domain.TrackingEvent;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Deterministic synthetic data (brief section 4): 100 parcels PP-000001..PP-000100 with 383 events. Parcels 1..30 are
 * CREATED, 31..70 IN_TRANSIT, 71..100 DELIVERED; PP-000050 has 45 events so that limit=20 gives pages of 20, 20 and 5.
 * Everything is fictional. Event k (0-based) happens at {@code createdAt + k * 30 minutes}; seq is k + 1.
 */
final class Fixture {

    /** One parcel with its initial events. */
    record Entry(Parcel parcel, List<TrackingEvent> events) {
    }

    static final int PARCEL_COUNT = 100;
    static final int SPECIAL_PARCEL = 50;
    static final int SPECIAL_TRANSIT_EVENTS = 44;

    private static final Instant BASE = Instant.parse("2026-01-01T00:00:00Z");
    private static final String[] CITIES = {
            "Northvale", "Eastmere", "Southgate", "Westbrook", "Highfield", "Lakeside", "Stonebridge", "Riverton"
    };
    private static final String[] HUBS = {
            "Aster Hub", "Birch Depot", "Cedar Hub", "Dune Depot", "Elm Hub", "Fern Depot",
            "Gale Hub", "Heath Depot", "Iris Hub", "Juniper Depot", "Kestrel Hub", "Linden Depot"
    };

    private Fixture() {
    }

    /** Builds a fresh copy of the whole fixture, parcel 1 first. */
    static List<Entry> build() {
        List<Entry> entries = new ArrayList<>(PARCEL_COUNT);
        for (int i = 1; i <= PARCEL_COUNT; i++) {
            entries.add(entry(i));
        }
        return entries;
    }

    private static Entry entry(int i) {
        ParcelStatus status = i <= 30 ? ParcelStatus.CREATED : (i <= 70 ? ParcelStatus.IN_TRANSIT : ParcelStatus.DELIVERED);
        String origin = CITIES[i % 8];
        String destination = CITIES[(i + 3) % 8];
        Instant createdAt = BASE.plus(Duration.ofHours(i - 1L));
        Instant estimatedDelivery = status == ParcelStatus.DELIVERED ? null : createdAt.plus(Duration.ofHours(72));
        Parcel parcel = new Parcel(
                ParcelId.format(i),
                status,
                origin,
                destination,
                200 + (i * 37) % 4800,
                String.format(Locale.ROOT, "CR-%02d", (i % 5) + 1),
                createdAt,
                estimatedDelivery);

        List<TrackingEvent> events = new ArrayList<>();
        events.add(new TrackingEvent(1, ParcelStatus.CREATED, origin, "Label created", createdAt, null));
        if (status != ParcelStatus.CREATED) {
            int transit = i == SPECIAL_PARCEL ? SPECIAL_TRANSIT_EVENTS : 1 + (i % 5);
            for (int k = 1; k <= transit; k++) {
                events.add(new TrackingEvent(k + 1, ParcelStatus.IN_TRANSIT, HUBS[(i + k) % 12], "Scanned at hub",
                        createdAt.plus(Duration.ofMinutes(30L * k)), null));
            }
            if (status == ParcelStatus.DELIVERED) {
                int k = transit + 1;
                events.add(new TrackingEvent(k + 1, ParcelStatus.DELIVERED, destination, "Delivered to recipient",
                        createdAt.plus(Duration.ofMinutes(30L * k)), null));
            }
        }
        return new Entry(parcel, events);
    }
}
`````

## `backend/core/src/main/java/com/senior/parcelpath/core/service/TrackingService.java`

`````java
package com.senior.parcelpath.core.service;

import com.senior.parcelpath.core.api.AddEventResult;
import com.senior.parcelpath.core.api.EventCommand;
import com.senior.parcelpath.core.api.EventView;
import com.senior.parcelpath.core.api.HistoryPage;
import com.senior.parcelpath.core.api.Limits;
import com.senior.parcelpath.core.api.ParcelPage;
import com.senior.parcelpath.core.api.ParcelPathException;
import com.senior.parcelpath.core.api.ParcelSummary;
import com.senior.parcelpath.core.api.TrackingView;
import com.senior.parcelpath.core.domain.Cursor;
import com.senior.parcelpath.core.domain.Parcel;
import com.senior.parcelpath.core.domain.ParcelId;
import com.senior.parcelpath.core.domain.ParcelStatus;
import com.senior.parcelpath.core.domain.TrackingEvent;

import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;
import java.util.regex.Pattern;

/**
 * The in-memory tracking service shared by the REST runtimes and the gRPC server. All business rules live here.
 *
 * <p>Concurrency: every parcel owns one {@link ReentrantLock}. An append ({@link #addEvent}) and every read of that
 * parcel take the same lock, so a reader always sees a status, an event count and a last event that belong together,
 * and two appends can never produce the same {@code seq}. Different parcels never contend. {@link #reset()} builds a
 * new array of parcel states and publishes it through a volatile field; calls already running keep working on the old
 * states.</p>
 *
 * <p>Pagination is keyset based (the cursor names the last item already delivered), so an event appended while a
 * client walks the history is never duplicated or skipped.</p>
 */
public final class TrackingService {

    private static final Pattern EVENT_ID = Pattern.compile("[A-Za-z0-9._-]{8,64}");
    private static final Pattern LOCATION = Pattern.compile("[A-Za-z0-9 .,'-]{1,60}");
    private static final int MAX_NOTE_LENGTH = 200;

    private final Clock clock;
    /** Index i holds parcel i + 1 (PP-000001 is at 0). Replaced as a whole by {@link #reset()}. */
    private volatile ParcelState[] states;

    /**
     * Creates the service and seeds the fixture of brief section 4.
     *
     * @param clock the clock used for the {@code occurredAt} of new events (truncated to seconds)
     */
    public TrackingService(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
        reset();
    }

    /** Re-creates the fixture (100 parcels, 383 events) and forgets every courier event. */
    public void reset() {
        List<Fixture.Entry> entries = Fixture.build();
        ParcelState[] fresh = new ParcelState[entries.size()];
        for (int i = 0; i < fresh.length; i++) {
            fresh[i] = new ParcelState(entries.get(i));
        }
        this.states = fresh;
    }

    /**
     * Returns the tracking resource of a parcel.
     *
     * @param parcelId the tracking number
     * @return a consistent snapshot
     * @throws ParcelPathException 400 {@code invalid_parcel_id}, 404 {@code parcel_not_found}
     */
    public TrackingView tracking(String parcelId) {
        Snapshot snapshot = find(parcelId).snapshot();
        Parcel p = snapshot.parcel();
        return new TrackingView(
                p.id(),
                p.status().name(),
                p.origin(),
                p.destination(),
                p.weightGrams(),
                snapshot.eventCount(),
                toView(snapshot.last()),
                p.courierId(),
                p.estimatedDelivery() == null ? null : formatInstant(p.estimatedDelivery()));
    }

    /**
     * Returns one page of the history, oldest event first.
     *
     * @param parcelId     the tracking number
     * @param limit        page size 1..100
     * @param cursorOrNull cursor of the previous page; {@code null} or empty for the first page
     * @return the page; {@code nextCursor} is non-null only when more events remain
     * @throws ParcelPathException 400 {@code invalid_parcel_id}, {@code invalid_limit}, {@code invalid_cursor};
     *                             404 {@code parcel_not_found}
     */
    public HistoryPage history(String parcelId, int limit, String cursorOrNull) {
        requireValidId(parcelId);
        requireLimit(limit);
        int from = hasCursor(cursorOrNull) ? Cursor.decodeSeq(cursorOrNull) : 0;
        ParcelState state = find(parcelId);
        Slice slice = state.slice(from, limit);
        List<EventView> items = new ArrayList<>(slice.items().size());
        for (TrackingEvent event : slice.items()) {
            items.add(toView(event));
        }
        String next = null;
        if (slice.more()) {
            next = Cursor.encodeSeq(slice.items().get(slice.items().size() - 1).seq());
        }
        return new HistoryPage(parcelId, items, next, limit);
    }

    /**
     * Returns one page of the parcel list in ascending id order.
     *
     * @param status       optional status filter, {@code null} is the same as empty
     * @param limit        page size 1..100
     * @param cursorOrNull cursor of the previous page; {@code null} or empty for the first page
     * @return the page; {@code nextCursor} is non-null only when more matching parcels remain
     * @throws ParcelPathException 400 {@code invalid_limit}, {@code invalid_cursor}
     */
    public ParcelPage list(Optional<ParcelStatus> status, int limit, String cursorOrNull) {
        requireLimit(limit);
        Optional<ParcelStatus> filter = status == null ? Optional.empty() : status;
        // Array position of parcel n is n - 1, so "strictly after the cursor id n" starts at position n.
        int start = hasCursor(cursorOrNull) ? ParcelId.index(Cursor.decodeId(cursorOrNull)) : 0;
        ParcelState[] snapshot = this.states;
        List<ParcelSummary> items = new ArrayList<>();
        boolean more = false;
        for (int pos = start; pos < snapshot.length; pos++) {
            Parcel p = snapshot[pos].snapshot().parcel();
            if (filter.isPresent() && p.status() != filter.get()) {
                continue;
            }
            if (items.size() == limit) {
                more = true;
                break;
            }
            items.add(new ParcelSummary(p.id(), p.status().name(), p.origin(), p.destination()));
        }
        String next = more ? Cursor.encodeId(items.get(items.size() - 1).parcelId()) : null;
        return new ParcelPage(items, next, limit);
    }

    /**
     * Appends a courier event, idempotently by event id.
     *
     * <p>Order of checks: parcel id, parcel exists, eventId rule, status parse, location rule, note rule,
     * idempotency (same eventId and same content is a replay, different content is {@code event_id_reused}),
     * transition rule, append.</p>
     *
     * @param parcelId the tracking number
     * @param command  the event body, any component may be {@code null} (missing)
     * @return the stored event; {@code replayed} is true when nothing was appended
     * @throws ParcelPathException 400 {@code invalid_parcel_id}, {@code invalid_request}, {@code invalid_status};
     *                             404 {@code parcel_not_found}; 409 {@code event_id_reused}, {@code invalid_transition}
     */
    public AddEventResult addEvent(String parcelId, EventCommand command) {
        ParcelState state = find(parcelId);
        if (command == null) {
            throw invalidRequest("The request body is missing.");
        }
        String eventId = command.eventId();
        if (eventId == null || !EVENT_ID.matcher(eventId).matches()) {
            throw invalidRequest("eventId must be 8 to 64 characters of letters, digits, '.', '_' or '-'.");
        }
        if (command.status() == null) {
            throw invalidRequest("status is required.");
        }
        Optional<ParcelStatus> parsed = ParcelStatus.parse(command.status());
        if (parsed.isEmpty()) {
            throw new ParcelPathException(400, "invalid_status",
                    "status must be one of CREATED, IN_TRANSIT, DELIVERED.");
        }
        String location = command.location();
        if (location == null || !LOCATION.matcher(location).matches()) {
            throw invalidRequest("location must be 1 to 60 characters of letters, digits, space and . , ' -");
        }
        String note = command.note() == null ? "" : command.note();
        if (note.length() > MAX_NOTE_LENGTH || containsControlCharacter(note)) {
            throw invalidRequest("note must be at most 200 characters without control characters.");
        }
        Appended appended = state.append(eventId, parsed.get(), location, note, clock);
        return new AddEventResult(eventId, toView(appended.event()), appended.replayed());
    }

    /**
     * Returns the courier id to ask for an ETA.
     *
     * @param parcelId the tracking number
     * @return the courier id, for example {@code CR-03}
     * @throws ParcelPathException 400 {@code invalid_parcel_id}, 404 {@code parcel_not_found},
     *                             409 {@code already_delivered}
     */
    public String courierFor(String parcelId) {
        Parcel parcel = find(parcelId).snapshot().parcel();
        if (parcel.status() == ParcelStatus.DELIVERED) {
            throw new ParcelPathException(409, "already_delivered", "The parcel has already been delivered.");
        }
        return parcel.courierId();
    }

    /** Returns the number of parcels (100 for the fixture). */
    public int parcelCount() {
        return states.length;
    }

    /** Returns the total number of events over all parcels (383 for the fixture). */
    public int eventCount() {
        int total = 0;
        for (ParcelState state : this.states) {
            total += state.snapshot().eventCount();
        }
        return total;
    }

    // ---------------------------------------------------------------------------------------------- helpers

    private static void requireValidId(String parcelId) {
        if (!ParcelId.isValid(parcelId)) {
            throw new ParcelPathException(400, "invalid_parcel_id", "The parcel id must look like PP-000001.");
        }
    }

    private static void requireLimit(int limit) {
        if (limit < 1 || limit > Limits.MAX_LIMIT) {
            throw new ParcelPathException(400, "invalid_limit",
                    "limit must be an integer between 1 and " + Limits.MAX_LIMIT + ".");
        }
    }

    private static boolean hasCursor(String cursor) {
        return cursor != null && !cursor.isEmpty();
    }

    private static boolean containsControlCharacter(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (Character.isISOControl(text.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    private static ParcelPathException invalidRequest(String message) {
        return new ParcelPathException(400, "invalid_request", message);
    }

    private ParcelState find(String parcelId) {
        requireValidId(parcelId);
        int index = ParcelId.index(parcelId);
        ParcelState[] current = this.states;
        if (index < 1 || index > current.length) {
            throw new ParcelPathException(404, "parcel_not_found", "No parcel with this id exists.");
        }
        return current[index - 1];
    }

    static String formatInstant(Instant instant) {
        return DateTimeFormatter.ISO_INSTANT.format(instant.truncatedTo(ChronoUnit.SECONDS));
    }

    static EventView toView(TrackingEvent event) {
        return new EventView(event.seq(), event.status().name(), event.location(), event.note(),
                formatInstant(event.occurredAt()));
    }

    // ---------------------------------------------------------------------------------------------- state

    private record Snapshot(Parcel parcel, int eventCount, TrackingEvent last) {
    }

    private record Slice(List<TrackingEvent> items, boolean more) {
    }

    private record Appended(TrackingEvent event, boolean replayed) {
    }

    /** The mutable state of one parcel; every field is guarded by {@link #lock}. */
    private static final class ParcelState {

        private final ReentrantLock lock = new ReentrantLock();
        private final List<TrackingEvent> events;
        /** Idempotency map of this parcel: eventId to seq. */
        private final Map<String, Integer> eventIds = new HashMap<>();
        private Parcel parcel;

        ParcelState(Fixture.Entry entry) {
            this.parcel = entry.parcel();
            this.events = new ArrayList<>(entry.events());
        }

        Snapshot snapshot() {
            lock.lock();
            try {
                return new Snapshot(parcel, events.size(), events.get(events.size() - 1));
            } finally {
                lock.unlock();
            }
        }

        /** Copies up to {@code limit} events whose seq is greater than {@code afterSeq}. */
        Slice slice(int afterSeq, int limit) {
            lock.lock();
            try {
                int size = events.size();
                if (afterSeq >= size) {
                    return new Slice(List.of(), false);
                }
                int to = Math.min(size, afterSeq + limit);
                return new Slice(new ArrayList<>(events.subList(afterSeq, to)), to < size);
            } finally {
                lock.unlock();
            }
        }

        /** Idempotency check, transition rule and append as one atomic step. */
        Appended append(String eventId, ParcelStatus status, String location, String note, Clock clock) {
            lock.lock();
            try {
                Integer existing = eventIds.get(eventId);
                if (existing != null) {
                    TrackingEvent previous = events.get(existing - 1);
                    if (previous.status() == status && previous.location().equals(location)
                            && previous.note().equals(note)) {
                        return new Appended(previous, true);
                    }
                    throw new ParcelPathException(409, "event_id_reused",
                            "This eventId was already used with different content.");
                }
                if (!parcel.status().canBeFollowedBy(status)) {
                    throw new ParcelPathException(409, "invalid_transition",
                            "Status " + status.name() + " cannot follow " + parcel.status().name() + ".");
                }
                // The timestamp is taken under the lock so that seq order and time order always agree.
                Instant at = clock.instant().truncatedTo(ChronoUnit.SECONDS);
                TrackingEvent event = new TrackingEvent(events.size() + 1, status, location, note, at, eventId);
                events.add(event);
                eventIds.put(eventId, event.seq());
                parcel = new Parcel(parcel.id(), status, parcel.origin(), parcel.destination(), parcel.weightGrams(),
                        parcel.courierId(), parcel.createdAt(),
                        status == ParcelStatus.DELIVERED ? null : parcel.estimatedDelivery());
                return new Appended(event, false);
            } finally {
                lock.unlock();
            }
        }
    }
}
`````

## `backend/courier-sim/src/main/java/com/senior/parcelpath/courier/CourierHandlers.java`

`````java
package com.senior.parcelpath.courier;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * HTTP handlers of the courier simulator (brief 3.3). GENERATED / NOT EXECUTED.
 *
 * <p>Routes: {@code GET /courier/health}, {@code GET /courier/stats}, {@code POST /courier/config?delayMs=N},
 * {@code POST /courier/stats/reset} and the catch-all {@code /courier/} for {@code GET /courier/{id}/eta?parcel=..}.
 * The JDK server matches a context by path PREFIX (longest wins), so every handler also checks the exact path and
 * answers a JSON 404 otherwise. Errors use the contract body {@code {"status":N,"error":"code","message":"text"}}.
 *
 * <p>Threading: the server runs on a virtual-thread-per-task executor (see {@link CourierSimMain}), so the
 * {@link Thread#sleep(long)} that models the slow downstream parks a virtual thread and a long delay never exhausts the
 * simulator. The response is written AFTER the delay: when the client has gone by then the write (or the close) raises
 * an {@link IOException} and the request is counted as {@code aborted}, never as {@code completed}.
 */
final class CourierHandlers {

    /** Upper bound of every delay in milliseconds (query parameter and configuration). */
    static final long MAX_DELAY_MS = 10_000;

    private static final Pattern COURIER_ID = Pattern.compile("^CR-[0-9]{2}$");
    private static final Pattern PARCEL_ID = Pattern.compile("^PP-[0-9]{6}$");
    private static final Pattern DELAY = Pattern.compile("^[0-9]{1,5}$");
    private static final String PREFIX = "/courier/";

    private final CourierStats stats;

    CourierHandlers(CourierStats stats) {
        this.stats = stats;
    }

    /** Registers all contexts on the server (the caller sets the executor and starts it). */
    void register(HttpServer server) {
        server.createContext("/courier/health", this::health);
        server.createContext("/courier/stats", this::statsHandler);
        server.createContext("/courier/stats/reset", this::reset);
        server.createContext("/courier/config", this::config);
        server.createContext(PREFIX, this::eta);
    }

    // ---------------------------------------------------------------- simple endpoints

    private void health(HttpExchange exchange) throws IOException {
        try {
            if (!exactPath(exchange, "/courier/health")) {
                return;
            }
            if (!requireMethod(exchange, "GET")) {
                return;
            }
            sendJson(exchange, 200, "{\"status\":\"UP\"}");
        } finally {
            exchange.close();
        }
    }

    private void statsHandler(HttpExchange exchange) throws IOException {
        try {
            if (!exactPath(exchange, "/courier/stats")) {
                return;
            }
            if (!requireMethod(exchange, "GET")) {
                return; // a "?format=" query is accepted and ignored
            }
            sendJson(exchange, 200, stats.toJson());
        } finally {
            exchange.close();
        }
    }

    private void reset(HttpExchange exchange) throws IOException {
        try {
            if (!exactPath(exchange, "/courier/stats/reset")) {
                return;
            }
            if (!requireMethod(exchange, "POST")) {
                return;
            }
            stats.reset();
            sendJson(exchange, 200, "{\"status\":\"reset\"}");
        } finally {
            exchange.close();
        }
    }

    private void config(HttpExchange exchange) throws IOException {
        try {
            if (!exactPath(exchange, "/courier/config")) {
                return;
            }
            if (!requireMethod(exchange, "POST")) {
                return;
            }
            Map<String, String> query;
            try {
                query = query(exchange.getRequestURI());
            } catch (IllegalArgumentException e) {
                sendError(exchange, 400, "invalid_request", "malformed query string");
                return;
            }
            long delay = parseDelay(query.get("delayMs"));
            if (delay < 0) {
                sendError(exchange, 400, "invalid_request", "delayMs must be an integer between 0 and 10000");
                return;
            }
            stats.setDefaultDelayMs(delay);
            sendJson(exchange, 200, "{\"defaultDelayMs\":" + delay + "}");
        } finally {
            exchange.close();
        }
    }

    // ---------------------------------------------------------------- the ETA endpoint

    private void eta(HttpExchange exchange) throws IOException {
        try {
            String path = exchange.getRequestURI().getPath();
            // The context prefix guarantees the path starts with "/courier/"; the shape must be exactly {id}/eta.
            String[] parts = path.substring(PREFIX.length()).split("/", -1);
            if (parts.length != 2 || !parts[1].equals("eta")) {
                sendError(exchange, 404, "not_found", "no such resource");
                return;
            }
            if (!requireMethod(exchange, "GET")) {
                return;
            }
            String courierId = parts[0];
            if (!COURIER_ID.matcher(courierId).matches()) {
                sendError(exchange, 400, "invalid_request", "courier id must look like CR-01");
                return;
            }
            Map<String, String> query;
            try {
                query = query(exchange.getRequestURI());
            } catch (IllegalArgumentException e) {
                sendError(exchange, 400, "invalid_request", "malformed query string");
                return;
            }
            String parcel = query.get("parcel");
            if (parcel == null || !PARCEL_ID.matcher(parcel).matches()) {
                sendError(exchange, 400, "invalid_request", "parcel must look like PP-000050");
                return;
            }
            long delay = stats.defaultDelayMs();
            if (query.containsKey("delayMs")) {
                delay = parseDelay(query.get("delayMs"));
                if (delay < 0) {
                    sendError(exchange, 400, "invalid_request", "delayMs must be an integer between 0 and 10000");
                    return;
                }
            }
            answerAfterDelay(exchange, courierId, parcel, delay);
        } finally {
            exchange.close();
        }
    }

    /**
     * Sleeps, then answers. Counters: requests/inFlight/maxInFlight around the whole handler; completed only after a
     * successful write and close; aborted when either raised an IOException.
     */
    private void answerAfterDelay(HttpExchange exchange, String courierId, String parcel, long delayMs) {
        stats.requestStarted(parseDeadlineHeader(exchange.getRequestHeaders().getFirst("X-Deadline-Ms")));
        try {
            if (delayMs > 0) {
                Thread.sleep(delayMs); // the delay IS the simulated slow downstream; virtual thread, so cheap
            }
            int parcelIndex = Integer.parseInt(parcel.substring(3));
            long etaMinutes = 15 + ((long) parcelIndex * 7) % 165;
            byte[] body = ("{\"courierId\":\"" + courierId + "\",\"parcelId\":\"" + parcel
                    + "\",\"etaMinutes\":" + etaMinutes + "}").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            OutputStream out = exchange.getResponseBody();
            // Write the body in two parts with a 2 ms pause. When the client closed its socket during the delay, the
            // first write is accepted by the local TCP stack and only provokes the peer's reset; the second write then
            // fails reliably with an IOException (without the pause the reset can arrive after the last write and the
            // abort would go unnoticed, check C-11).
            int half = body.length / 2;
            out.write(body, 0, half);
            out.flush();
            Thread.sleep(2);
            out.write(body, half, body.length - half);
            out.close();
            stats.completed();
        } catch (IOException e) {
            stats.aborted();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); // simulator is stopping: the request is simply dropped
        } finally {
            stats.requestFinished();
        }
    }

    // ---------------------------------------------------------------- helpers

    /** The delay in ms, or -1 when {@code raw} is null, not plain digits or above {@link #MAX_DELAY_MS}. */
    static long parseDelay(String raw) {
        if (raw == null || !DELAY.matcher(raw).matches()) {
            return -1;
        }
        long value = Long.parseLong(raw);
        return value <= MAX_DELAY_MS ? value : -1;
    }

    /** The X-Deadline-Ms header as a non-negative number, otherwise -1 (absent or not a number). */
    static long parseDeadlineHeader(String raw) {
        if (raw == null) {
            return -1;
        }
        try {
            long value = Long.parseLong(raw.trim());
            return value >= 0 ? value : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** Parses the raw query string into a map (first occurrence wins); throws IllegalArgumentException on bad escapes. */
    static Map<String, String> query(URI uri) {
        Map<String, String> result = new HashMap<>();
        String raw = uri.getRawQuery();
        if (raw == null || raw.isEmpty()) {
            return result;
        }
        for (String pair : raw.split("&")) {
            if (pair.isEmpty()) {
                continue;
            }
            int eq = pair.indexOf('=');
            String key = URLDecoder.decode(eq < 0 ? pair : pair.substring(0, eq), StandardCharsets.UTF_8);
            String value = eq < 0 ? "" : URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
            result.putIfAbsent(key, value);
        }
        return result;
    }

    private static boolean exactPath(HttpExchange exchange, String expected) throws IOException {
        if (expected.equals(exchange.getRequestURI().getPath())) {
            return true;
        }
        sendError(exchange, 404, "not_found", "no such resource");
        return false;
    }

    private static boolean requireMethod(HttpExchange exchange, String method) throws IOException {
        if (method.equals(exchange.getRequestMethod())) {
            return true;
        }
        exchange.getResponseHeaders().set("Allow", method);
        sendError(exchange, 405, "method_not_allowed", "use " + method + " for this resource");
        return false;
    }

    private static void sendError(HttpExchange exchange, int status, String code, String message) throws IOException {
        sendJson(exchange, status,
                "{\"status\":" + status + ",\"error\":\"" + code + "\",\"message\":\"" + message + "\"}");
    }

    private static void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}
`````

## `backend/courier-sim/src/main/java/com/senior/parcelpath/courier/CourierSimMain.java`

`````java
package com.senior.parcelpath.courier;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Entry point of the courier simulator, the slow downstream of the ParcelPath lab (brief 3.3).
 * GENERATED / NOT EXECUTED.
 *
 * <p>Command line: {@code --port N} (default 20405, 0 = ephemeral) and {@code --delay-ms N} (default 0, 0..10000). An
 * invalid option prints a message on standard error and exits with status 2. After start it prints exactly one line on
 * standard output, {@code courier-sim listening on 127.0.0.1:<port>}, and runs until it is stopped (a shutdown hook
 * stops the server). It binds the loopback address only and has no authentication: it is a lab tool, not a product
 * component.
 *
 * <p>Tests use {@link #start(int, long)} directly and stop the returned {@link Handle}.
 */
public final class CourierSimMain {

    /** Default listening port. */
    public static final int DEFAULT_PORT = 20405;

    private static final String USAGE = "usage: CourierSimMain [--port 0..65535] [--delay-ms 0..10000]";

    private CourierSimMain() {
    }

    /** A running simulator: its bound port and a way to stop it. */
    public static final class Handle {
        private final HttpServer server;
        private final ExecutorService executor;
        private final CourierStats stats;

        private Handle(HttpServer server, ExecutorService executor, CourierStats stats) {
            this.server = server;
            this.executor = executor;
            this.stats = stats;
        }

        /** The port that was really bound (useful when started with port 0). */
        public int port() {
            return server.getAddress().getPort();
        }

        /** Stops the server immediately and interrupts handlers that are still inside their delay. Idempotent. */
        public void stop() {
            server.stop(0);
            executor.shutdownNow();
        }

        /** The live counters, for tests that want to look inside. */
        CourierStats stats() {
            return stats;
        }
    }

    /**
     * Starts a simulator on the loopback interface.
     *
     * @param port    TCP port, 0 for an ephemeral one
     * @param delayMs default delay of an ETA answer in milliseconds, 0..10000
     * @throws IOException              when the port cannot be bound
     * @throws IllegalArgumentException when an argument is out of range
     */
    public static Handle start(int port, long delayMs) throws IOException {
        if (port < 0 || port > 65535) {
            throw new IllegalArgumentException("port must be 0..65535");
        }
        if (delayMs < 0 || delayMs > CourierHandlers.MAX_DELAY_MS) {
            throw new IllegalArgumentException("delay-ms must be 0.." + CourierHandlers.MAX_DELAY_MS);
        }
        CourierStats stats = new CourierStats(delayMs);
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        // Virtual thread per request: a handler that sleeps for seconds parks cheaply and never exhausts the simulator.
        ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
        new CourierHandlers(stats).register(server);
        server.setExecutor(executor);
        server.start();
        return new Handle(server, executor, stats);
    }

    /** Parsed command line. */
    record Config(int port, long delayMs) {
    }

    /** Parses the command line; throws IllegalArgumentException with a short message for anything invalid. */
    static Config parse(String[] args) {
        int port = DEFAULT_PORT;
        long delayMs = 0;
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (arg.equals("--port") || arg.equals("--delay-ms")) {
                if (i + 1 >= args.length) {
                    throw new IllegalArgumentException(arg + " needs a value");
                }
                String value = args[++i];
                long number;
                try {
                    number = Long.parseLong(value.trim());
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(arg + " must be an integer");
                }
                if (arg.equals("--port")) {
                    if (number < 0 || number > 65535) {
                        throw new IllegalArgumentException("--port must be 0..65535");
                    }
                    port = (int) number;
                } else {
                    if (number < 0 || number > CourierHandlers.MAX_DELAY_MS) {
                        throw new IllegalArgumentException("--delay-ms must be 0.." + CourierHandlers.MAX_DELAY_MS);
                    }
                    delayMs = number;
                }
            } else {
                throw new IllegalArgumentException("unknown option: " + arg);
            }
        }
        return new Config(port, delayMs);
    }

    /** Process entry point. */
    public static void main(String[] args) {
        Config config;
        try {
            config = parse(args);
        } catch (IllegalArgumentException e) {
            System.err.println("courier-sim: " + e.getMessage());
            System.err.println(USAGE);
            System.exit(2);
            return;
        }
        Handle handle;
        try {
            handle = start(config.port(), config.delayMs());
        } catch (IOException e) {
            System.err.println("courier-sim: cannot start: " + e.getMessage());
            System.exit(1);
            return;
        }
        CountDownLatch stopped = new CountDownLatch(1);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            handle.stop();
            stopped.countDown();
        }, "courier-sim-shutdown"));
        System.out.println("courier-sim listening on 127.0.0.1:" + handle.port());
        System.out.flush();
        try {
            stopped.await(); // keep the main thread alive until the shutdown hook runs
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
`````

## `backend/courier-sim/src/main/java/com/senior/parcelpath/courier/CourierStats.java`

`````java
package com.senior.parcelpath.courier;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Counters of the courier simulator, all lock free ({@link AtomicLong}). GENERATED / NOT EXECUTED.
 *
 * <p>Only ETA requests that passed validation are counted: {@code requests} is incremented when the handler starts
 * (before the artificial delay), {@code completed} when the response was written and the exchange closed without an
 * {@link java.io.IOException}, {@code aborted} when the write or the close raised one (the client had gone), and
 * {@code inFlight} is the number of handlers currently inside the delay or the write. {@code maxInFlight} is the
 * high-water mark of {@code inFlight} since the last reset: it is the number the thread-model scenarios read to see how
 * many courier calls the tracking runtime really issued at the same time.
 *
 * <p>{@code lastDeadlineHeaderMs} records the {@code X-Deadline-Ms} request header of the most recent ETA request
 * ({@code -1} when it was absent or not a non-negative number). The simulator only records it, it never obeys it
 * (known limitation 15).
 */
final class CourierStats {

    private final AtomicLong requests = new AtomicLong();
    private final AtomicLong completed = new AtomicLong();
    private final AtomicLong aborted = new AtomicLong();
    private final AtomicLong inFlight = new AtomicLong();
    private final AtomicLong maxInFlight = new AtomicLong();
    private final AtomicLong defaultDelayMs;
    private final AtomicLong lastDeadlineHeaderMs = new AtomicLong(-1);

    CourierStats(long defaultDelayMs) {
        this.defaultDelayMs = new AtomicLong(defaultDelayMs);
    }

    /** Called when an ETA handler starts: counts the request, records the deadline header and raises inFlight. */
    void requestStarted(long deadlineHeaderMs) {
        requests.incrementAndGet();
        lastDeadlineHeaderMs.set(deadlineHeaderMs);
        long now = inFlight.incrementAndGet();
        maxInFlight.accumulateAndGet(now, Math::max);
    }

    /** Called when the response was written and the exchange closed successfully. */
    void completed() {
        completed.incrementAndGet();
    }

    /** Called when writing or closing raised an IOException (the client disconnected before the answer). */
    void aborted() {
        aborted.incrementAndGet();
    }

    /** Called in a finally block of every handler that called {@link #requestStarted(long)}. */
    void requestFinished() {
        inFlight.decrementAndGet();
    }

    long defaultDelayMs() {
        return defaultDelayMs.get();
    }

    void setDefaultDelayMs(long value) {
        defaultDelayMs.set(value);
    }

    /**
     * Clears the counters. The default delay is configuration, not a counter, and stays. {@code maxInFlight} restarts
     * at the number of handlers that are in flight right now so that it never drops below {@code inFlight}.
     */
    void reset() {
        requests.set(0);
        completed.set(0);
        aborted.set(0);
        lastDeadlineHeaderMs.set(-1);
        maxInFlight.set(inFlight.get());
    }

    /** Single-level JSON object exactly as in brief 3.3. */
    String toJson() {
        return "{\"requests\":" + requests.get()
                + ",\"completed\":" + completed.get()
                + ",\"aborted\":" + aborted.get()
                + ",\"inFlight\":" + inFlight.get()
                + ",\"maxInFlight\":" + maxInFlight.get()
                + ",\"defaultDelayMs\":" + defaultDelayMs.get()
                + ",\"lastDeadlineHeaderMs\":" + lastDeadlineHeaderMs.get()
                + "}";
    }
}
`````

## `backend/grpc-contract/src/main/proto/parcelpath/v1/parcel_tracking.proto`

`````protobuf
// ParcelPath (Week 04) gRPC contract, version 1.1. GENERATED / NOT EXECUTED.
//
// Evolution rules (ADR-012, additive only):
//   - never change the number or the type of an existing field, never reuse a number;
//   - add new fields with new numbers only (an old client ignores them, a new client sees the default for old servers);
//   - removed fields get "reserved" for number and name;
//   - enum values are only added, never renumbered; value 0 is always the UNSPECIFIED default.
// v1.0 messages carried fields 1..7 of TrackingReply; v1.1 added courier_id = 8 and estimated_delivery = 9 (additive).
//
// Same-result rule (docs): GetTracking and ListHistory return the same values as the REST resources of the same names;
// timestamps are UTC ISO-8601 strings with seconds ("2026-01-01T00:00:00Z"); an absent REST null becomes an empty string.
syntax = "proto3";

package parcelpath.v1;

option java_package = "com.senior.parcelpath.grpc.v1";
option java_multiple_files = true;
option java_outer_classname = "ParcelTrackingProto";

enum ParcelStatus {
  PARCEL_STATUS_UNSPECIFIED = 0;
  PARCEL_STATUS_CREATED = 1;
  PARCEL_STATUS_IN_TRANSIT = 2;
  PARCEL_STATUS_DELIVERED = 3;
}

message TrackingEvent {
  int32 seq = 1;
  ParcelStatus status = 2;
  string location = 3;
  string note = 4;
  string occurred_at = 5;
}

message TrackingRequest {
  string parcel_id = 1;
}

message TrackingReply {
  string parcel_id = 1;
  ParcelStatus status = 2;
  string origin = 3;
  string destination = 4;
  int32 weight_grams = 5;
  int32 event_count = 6;
  TrackingEvent last_event = 7;
  // v1.1 additions (additive, ADR-012)
  string courier_id = 8;
  string estimated_delivery = 9;
}

message HistoryRequest {
  string parcel_id = 1;
  // 0 means "use the default of 20"; the server accepts 1..100 and answers INVALID_ARGUMENT otherwise.
  int32 limit = 2;
  // opaque cursor from a previous reply; empty for the first page
  string cursor = 3;
}

message HistoryReply {
  string parcel_id = 1;
  repeated TrackingEvent items = 2;
  // empty on the last page
  string next_cursor = 3;
  // effective limit
  int32 limit = 4;
}

message EtaRequest {
  string parcel_id = 1;
}

message EtaReply {
  string parcel_id = 1;
  string courier_id = 2;
  int32 eta_minutes = 3;
  string source = 4;
}

service ParcelTracking {
  rpc GetTracking(TrackingRequest) returns (TrackingReply);
  rpc ListHistory(HistoryRequest) returns (HistoryReply);
  // Calls the (slow) courier simulator; honours the client deadline and cancellation (brief 3.4, 3.5).
  rpc GetEta(EtaRequest) returns (EtaReply);
}
`````

## `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/AbortCommand.java`

`````java
package com.senior.parcelpath.lab;

import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * {@code abort}: clients that give up. GENERATED / NOT EXECUTED.
 *
 * <p>Starts {@code --requests} concurrent clients (virtual threads). Each opens a raw TCP connection to the base host
 * and port, writes {@code GET /api/v1/parcels/<parcel>/eta HTTP/1.1} with {@code Host}, an optional
 * {@code X-Deadline-Ms} and {@code Connection: close}, waits {@code --abort-after-ms}, then closes the socket without
 * reading anything. That is exactly the client disconnect whose propagation (or not) to the courier call the lab
 * observes: WebFlux and gRPC cancel the courier call, Spring MVC does not (known defect 7).
 *
 * <p>Output: {@code requests} (clients started) and {@code aborted} (clients whose socket this tool closed after
 * having sent the request; a client that could not connect is not counted and is reported on standard error). The wait
 * is a plain {@link Thread#sleep(long)} because the delay before the abort IS the thing under test.
 */
final class AbortCommand {

    private static final int CONNECT_TIMEOUT_MS = 2000;

    private AbortCommand() {
    }

    static int run(String[] argv, PrintStream out, PrintStream err) throws Exception {
        Args args = Args.parse(argv, Set.of("base", "requests", "abort-after-ms", "deadline-ms", "parcel"), Set.of());
        Loopback.Base base = Loopback.base("--base", args.required("base"));
        int requests = args.integer("requests", 1, 1, 2000);
        long abortAfterMs = args.longValue("abort-after-ms", 200, 0, 60_000);
        String parcel = args.parcel("parcel", "PP-000050");
        boolean sendDeadline = args.has("deadline-ms");
        long deadlineMs = args.longValue("deadline-ms", -1, 1, 3_600_000);

        StringBuilder text = new StringBuilder()
                .append("GET /api/v1/parcels/").append(parcel).append("/eta HTTP/1.1\r\n")
                .append("Host: ").append(base.host()).append(':').append(base.port()).append("\r\n");
        if (sendDeadline) {
            text.append("X-Deadline-Ms: ").append(deadlineMs).append("\r\n");
        }
        text.append("Connection: close\r\n\r\n");
        byte[] request = text.toString().getBytes(StandardCharsets.US_ASCII);

        AtomicInteger aborted = new AtomicInteger();
        // close() of the executor waits for all tasks; each task is bounded by connect timeout + abortAfterMs
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < requests; i++) {
                executor.execute(() -> {
                    try (Socket socket = new Socket()) {
                        socket.connect(new InetSocketAddress(base.host(), base.port()), CONNECT_TIMEOUT_MS);
                        OutputStream output = socket.getOutputStream();
                        output.write(request);
                        output.flush();
                        Thread.sleep(abortAfterMs); // the delay before giving up is the thing under test
                        aborted.incrementAndGet();
                        // leaving the try block closes the socket: the abort
                    } catch (IOException e) {
                        err.println("abort client failed: " + e.getClass().getSimpleName());
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                });
            }
        }
        out.println("requests=" + requests);
        out.println("aborted=" + aborted.get());
        return 0;
    }
}
`````

## `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/Args.java`

`````java
package com.senior.parcelpath.lab;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Tiny strict argument parser of the ParcelPath lab tools. GENERATED / NOT EXECUTED.
 *
 * <p>Two kinds of options, both declared up front (anything else is a usage error): value options {@code --key value}
 * and bare flags {@code --flag}. Each may occur once. A value must exist and must not itself start with {@code --}, so
 * a forgotten value is reported instead of swallowing the next option. {@code --key=value} is not supported.
 *
 * <p>Typed getters apply a default when the option is absent and check ranges when it is present. Every failure is an
 * {@link UsageException} (the {@link Cli} maps it to exit status 2); messages name the option and never echo a rejected
 * text value.
 */
public final class Args {

    private static final Pattern PARCEL_ID = Pattern.compile("^PP-[0-9]{6}$");
    private static final Pattern IDENTIFIER = Pattern.compile("^[A-Za-z0-9._-]{1,64}$");

    /** A command line mistake: the caller prints it with the usage hint and exits with status 2. */
    public static final class UsageException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        /** Creates a usage error with a short message. */
        public UsageException(String message) {
            super(message);
        }
    }

    private final Map<String, String> values = new HashMap<>();
    private final Set<String> flags = new HashSet<>();

    private Args() {
    }

    /**
     * Parses {@code argv} against the declared option names (given without the leading dashes).
     *
     * @throws UsageException for an unknown option, a duplicate option, a missing value or a stray argument
     */
    public static Args parse(String[] argv, Set<String> valueKeys, Set<String> flagKeys) {
        Args args = new Args();
        for (int i = 0; i < argv.length; i++) {
            String arg = argv[i];
            if (!arg.startsWith("--") || arg.length() == 2) {
                throw new UsageException("unexpected argument (options start with --)");
            }
            String key = arg.substring(2);
            if (flagKeys.contains(key)) {
                if (!args.flags.add(key)) {
                    throw new UsageException("--" + key + " given twice");
                }
            } else if (valueKeys.contains(key)) {
                if (i + 1 >= argv.length || argv[i + 1].startsWith("--")) {
                    throw new UsageException("--" + key + " needs a value");
                }
                if (args.values.putIfAbsent(key, argv[++i]) != null) {
                    throw new UsageException("--" + key + " given twice");
                }
            } else {
                int equals = key.indexOf('=');
                // never echo anything after '=': it might be a secret typed in the wrong form
                throw new UsageException("unknown option: --" + (equals >= 0 ? key.substring(0, equals) : key));
            }
        }
        return args;
    }

    /** True when the value option {@code key} was given. */
    public boolean has(String key) {
        return values.containsKey(key);
    }

    /** True when the flag {@code key} was given. */
    public boolean flag(String key) {
        return flags.contains(key);
    }

    /** The value of {@code key} or {@code defaultValue} (which may be null). */
    public String string(String key, String defaultValue) {
        return values.getOrDefault(key, defaultValue);
    }

    /** The value of {@code key}; a usage error when it was not given. */
    public String required(String key) {
        String value = values.get(key);
        if (value == null) {
            throw new UsageException("--" + key + " is required");
        }
        return value;
    }

    /** The value of {@code key}, which must be one of {@code allowed}, or {@code defaultValue} when absent. */
    public String choice(String key, String defaultValue, String... allowed) {
        String text = values.get(key);
        if (text == null) {
            return defaultValue;
        }
        for (String candidate : allowed) {
            if (candidate.equals(text)) {
                return text;
            }
        }
        throw new UsageException("--" + key + " must be one of " + String.join("|", allowed));
    }

    /** Like {@link #choice} but the option is mandatory. */
    public String requiredChoice(String key, String... allowed) {
        required(key);
        return choice(key, null, allowed);
    }

    /** Integer value of {@code key} restricted to {@code min..max}; the default is returned unchecked when absent. */
    public int integer(String key, int defaultValue, int min, int max) {
        String text = values.get(key);
        if (text == null) {
            return defaultValue;
        }
        long value = parseLong(key, text);
        if (value < min || value > max) {
            throw new UsageException("--" + key + " must be " + min + ".." + max + ", was " + value);
        }
        return (int) value;
    }

    /** 64-bit variant of {@link #integer}. */
    public long longValue(String key, long defaultValue, long min, long max) {
        String text = values.get(key);
        if (text == null) {
            return defaultValue;
        }
        long value = parseLong(key, text);
        if (value < min || value > max) {
            throw new UsageException("--" + key + " must be " + min + ".." + max + ", was " + value);
        }
        return value;
    }

    /** A parcel id ({@code PP-} plus six digits) or {@code defaultValue} when absent. */
    public String parcel(String key, String defaultValue) {
        String text = values.get(key);
        if (text == null) {
            return defaultValue;
        }
        if (!PARCEL_ID.matcher(text).matches()) {
            throw new UsageException("--" + key + " must look like PP-000050");
        }
        return text;
    }

    /**
     * A mandatory identifier-like value ({@code 1..64} characters of {@code A-Za-z0-9._-}). Unlike {@link #parcel} it does not
     * insist on the {@code PP-000000} shape, so that a tool can send a deliberately malformed id (for example {@code PP-12}) to the
     * server and report how the server rejects it.
     */
    public String identifier(String key) {
        String text = required(key);
        if (!IDENTIFIER.matcher(text).matches()) {
            throw new UsageException("--" + key + " must be 1..64 characters of letters, digits, '.', '_' or '-'");
        }
        return text;
    }

    private static long parseLong(String key, String text) {
        try {
            return Long.parseLong(text.trim());
        } catch (NumberFormatException e) {
            throw new UsageException("--" + key + " must be an integer");
        }
    }
}
`````

## `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/Cli.java`

`````java
package com.senior.parcelpath.lab;

import java.io.PrintStream;

/**
 * Command line entry point and dispatcher of the ParcelPath lab tools. GENERATED / NOT EXECUTED.
 *
 * <p>Usage: {@code java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*"
 * com.senior.parcelpath.lab.Cli <command> [options]} with the commands {@code parity}, {@code connbench},
 * {@code grpcbench}, {@code serbench}, {@code slowload}, {@code abort}, {@code contract} and {@code grpc-call}.
 *
 * <p>Output convention: standard output carries only {@code key=value} lines and, when the tool run succeeded, a final
 * {@code result=done}; diagnostics go to standard error. Exit status: 0 when the tool ran to completion (even when it
 * reports {@code parity_ok=false} or {@code contract_ok=false}: the scenario decides), 2 for a usage error (unknown
 * command or option, value out of range, a target that is not 127.0.0.1 or localhost), 3 for an unexpected exception.
 * {@code --help} prints the usage text on standard output and exits with 0 (no {@code result=done}).
 *
 * <p>Safety rule: the tools only target the local machine; see {@link Loopback}. {@link #run} is also what the tests
 * call, with their own streams.
 */
public final class Cli {

    private static final String USAGE = String.join(System.lineSeparator(),
            "usage: Cli <command> [options]",
            "commands:",
            "  parity     --rest URL --grpc HOST:PORT [--parcels 100]",
            "  connbench  --mode h1-new|h1-keepalive|h2c|tls-h1-new|tls-h1|tls-h2 --base URL [--requests 200]",
            "             [--cacert PEM] [--parcel PP-000001]",
            "  grpcbench  --target HOST:PORT --mode reuse|new-channel [--requests 200]",
            "  serbench   [--events 20] [--iterations 20000]",
            "  slowload   --base URL --requests N --concurrency C [--deadline-ms D] [--parcel PP-000050]",
            "             [--client-timeout-ms 8000]",
            "  abort      --base URL --requests K --abort-after-ms X [--deadline-ms D] [--parcel PP-000050]",
            "  contract   --base URL --contracts DIR [--mutate]",
            "  grpc-call  --target HOST:PORT --method GetTracking|ListHistory|GetEta --parcel ID [--limit N]",
            "             [--cursor C] [--deadline-ms D] [--cancel-after-ms X]",
            "output: key=value lines on stdout, final line result=done; diagnostics on stderr",
            "exit status: 0 ok, 2 usage error, 3 unexpected error",
            "hosts for --base/--rest/--target/--grpc must be 127.0.0.1 or localhost");

    private Cli() {
    }

    /** Process entry point: runs the command and exits with its status. */
    public static void main(String[] args) {
        int status = run(args, System.out, System.err);
        System.out.flush();
        System.err.flush();
        System.exit(status);
    }

    /**
     * Runs one command line.
     *
     * @param args the command followed by its options
     * @param out  receives the {@code key=value} lines
     * @param err  receives usage text on errors and all diagnostics
     * @return the exit status: 0, 2 or 3
     */
    public static int run(String[] args, PrintStream out, PrintStream err) {
        if (args.length == 0) {
            err.println("error: missing command");
            err.println(USAGE);
            return 2;
        }
        String command = args[0];
        for (String arg : args) {
            if (arg.equals("--help") || arg.equals("-h")) {
                out.println(USAGE);
                out.flush();
                return 0;
            }
        }
        String[] rest = new String[args.length - 1];
        System.arraycopy(args, 1, rest, 0, rest.length);
        try {
            int status;
            switch (command) {
                case "parity":
                    status = ParityCommand.run(rest, out, err);
                    break;
                case "connbench":
                    status = ConnBenchCommand.run(rest, out, err);
                    break;
                case "grpcbench":
                    status = GrpcBenchCommand.run(rest, out, err);
                    break;
                case "serbench":
                    status = SerBenchCommand.run(rest, out, err);
                    break;
                case "slowload":
                    status = SlowLoadCommand.run(rest, out, err);
                    break;
                case "abort":
                    status = AbortCommand.run(rest, out, err);
                    break;
                case "contract":
                    status = ContractCommand.run(rest, out, err);
                    break;
                case "grpc-call":
                    status = GrpcCallCommand.run(rest, out, err);
                    break;
                default:
                    err.println("error: unknown command: " + printable(command));
                    err.println(USAGE);
                    return 2;
            }
            if (status == 0) {
                out.println("result=done");
            }
            out.flush();
            return status;
        } catch (Args.UsageException e) {
            err.println("error: " + e.getMessage());
            err.println("run with --help for the usage");
            return 2;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            err.println("error: interrupted");
            return 3;
        } catch (Exception e) {
            err.println("error: unexpected " + e.getClass().getSimpleName() + ": " + e.getMessage());
            return 3;
        }
    }

    /** Keeps a user-supplied word harmless in a diagnostic: printable ASCII only, at most 40 characters. */
    private static String printable(String text) {
        String cleaned = text.replaceAll("[^\\x20-\\x7E]", "?");
        return cleaned.length() <= 40 ? cleaned : cleaned.substring(0, 40);
    }
}
`````

## `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/ConnBenchCommand.java`

`````java
package com.senior.parcelpath.lab;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.Set;
import java.util.TreeSet;

/**
 * {@code connbench}: sequential GET requests under different connection strategies. GENERATED / NOT EXECUTED.
 *
 * <p>Modes: {@code h1-new} (a fresh TCP connection per request: raw HTTP/1.1 with {@code Connection: close}, only the
 * status line is parsed), {@code h1-keepalive} (one shared JDK HttpClient, HTTP/1.1), {@code h2c} (one shared client
 * asking for HTTP/2 over cleartext through the upgrade), {@code tls-h1-new} (fresh TLS socket per request, ALPN
 * http/1.1, endpoint identification HTTPS), {@code tls-h1} and {@code tls-h2} (shared client with the PEM-trusting
 * {@link SSLContext}). The request is {@code GET /api/v1/parcels/<parcel>/tracking}. Ten warm-up requests are sent
 * first and not measured. {@code ok} counts HTTP 200 answers; every other outcome, including an exception, is an
 * error. Latencies of requests that got an answer feed the percentiles.
 *
 * <p>This is a simple timed loop, not JMH (known limitation 9): numbers are indicative only. The TLS modes require the
 * certificate through {@code --cacert}; nothing else is trusted.
 */
final class ConnBenchCommand {

    private static final int WARMUP = 10;
    private static final int CONNECT_TIMEOUT_MS = 2000;
    private static final int READ_TIMEOUT_MS = 5000;
    private static final String[] MODES = {"h1-new", "h1-keepalive", "h2c", "tls-h1-new", "tls-h1", "tls-h2"};

    private ConnBenchCommand() {
    }

    /** Status code and the HTTP version actually used. */
    private record Outcome(int status, String version) {
    }

    /** One request strategy; closing releases connections. */
    private interface Requester extends AutoCloseable {
        Outcome request() throws Exception;

        @Override
        void close();
    }

    static int run(String[] argv, PrintStream out, PrintStream err) throws Exception {
        Args args = Args.parse(argv, Set.of("mode", "base", "requests", "cacert", "parcel"), Set.of());
        String mode = args.requiredChoice("mode", MODES);
        Loopback.Base base = Loopback.base("--base", args.required("base"));
        int requests = args.integer("requests", 200, 1, 100_000);
        String parcel = args.parcel("parcel", "PP-000001");
        boolean tls = mode.startsWith("tls-");
        if (tls && !base.scheme().equals("https")) {
            throw new Args.UsageException("--base must be https:// for mode " + mode);
        }
        if (!tls && !base.scheme().equals("http")) {
            throw new Args.UsageException("--base must be http:// for mode " + mode);
        }
        SSLContext sslContext = null;
        if (tls) {
            sslContext = trustContext(args.required("cacert"));
        }
        String path = "/api/v1/parcels/" + parcel + "/tracking";

        try (Requester requester = create(mode, base, path, sslContext)) {
            for (int i = 0; i < WARMUP; i++) {
                try {
                    requester.request();
                } catch (IOException | RuntimeException e) {
                    // warm-up failures are not measured; a persistent failure shows up as errors below
                }
            }
            long[] latencies = new long[requests];
            int measured = 0;
            int ok = 0;
            int errors = 0;
            Set<String> versions = new TreeSet<>();
            boolean reportedFailure = false;
            long wallStart = System.nanoTime();
            for (int i = 0; i < requests; i++) {
                long start = System.nanoTime();
                try {
                    Outcome outcome = requester.request();
                    latencies[measured++] = System.nanoTime() - start;
                    versions.add(outcome.version());
                    if (outcome.status() == 200) {
                        ok++;
                    } else {
                        errors++;
                    }
                } catch (IOException | RuntimeException e) {
                    errors++;
                    if (!reportedFailure) {
                        reportedFailure = true;
                        err.println("first failure: " + e.getClass().getSimpleName() + ": " + e.getMessage());
                    }
                }
            }
            long wallNanos = System.nanoTime() - wallStart;

            out.println("mode=" + mode);
            out.println("requests=" + requests);
            out.println("ok=" + ok);
            out.println("errors=" + errors);
            out.println("http_version_seen=" + (versions.isEmpty() ? "none" : String.join(",", versions)));
            out.println("elapsed_ms=" + wallNanos / 1_000_000);
            Percentiles.print(out, Arrays.copyOf(latencies, measured));
            out.println("throughput_per_s=" + Percentiles.throughputPerSecond(requests, wallNanos));
        }
        return 0;
    }

    private static SSLContext trustContext(String cacert) throws Exception {
        Path pem;
        try {
            pem = Path.of(cacert);
        } catch (InvalidPathException e) {
            throw new Args.UsageException("--cacert is not a valid path");
        }
        if (!Files.isRegularFile(pem) || !Files.isReadable(pem)) {
            throw new Args.UsageException("--cacert must be a readable certificate file");
        }
        return PemTrust.contextFor(pem);
    }

    private static Requester create(String mode, Loopback.Base base, String path, SSLContext sslContext) {
        switch (mode) {
            case "h1-new":
                return socketRequester(base, path, null);
            case "tls-h1-new":
                return socketRequester(base, path, sslContext);
            case "h1-keepalive":
                return clientRequester(base, path, HttpClient.Version.HTTP_1_1, null);
            case "h2c":
                return clientRequester(base, path, HttpClient.Version.HTTP_2, null);
            case "tls-h1":
                return clientRequester(base, path, HttpClient.Version.HTTP_1_1, sslContext);
            case "tls-h2":
                return clientRequester(base, path, HttpClient.Version.HTTP_2, sslContext);
            default:
                throw new IllegalStateException("unhandled mode " + mode);
        }
    }

    // ---------------------------------------------------------------- shared JDK HttpClient modes

    private static Requester clientRequester(Loopback.Base base, String path, HttpClient.Version version,
                                             SSLContext sslContext) {
        HttpClient.Builder builder = HttpClient.newBuilder()
                .version(version)
                .connectTimeout(Duration.ofMillis(CONNECT_TIMEOUT_MS));
        if (sslContext != null) {
            builder.sslContext(sslContext); // host name verification (HTTPS) stays on: the JDK client does it by default
        }
        HttpClient client = builder.build();
        URI uri = URI.create(base.url() + path);
        return new Requester() {
            @Override
            public Outcome request() throws Exception {
                HttpRequest request = HttpRequest.newBuilder(uri)
                        .version(version)
                        .timeout(Duration.ofMillis(READ_TIMEOUT_MS))
                        .header("Accept", "application/json")
                        .GET().build();
                HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
                return new Outcome(response.statusCode(), versionName(response.version()));
            }

            @Override
            public void close() {
                client.close();
            }
        };
    }

    private static String versionName(HttpClient.Version version) {
        return version == HttpClient.Version.HTTP_2 ? "HTTP/2" : "HTTP/1.1";
    }

    // ---------------------------------------------------------------- raw socket modes (new connection per request)

    private static Requester socketRequester(Loopback.Base base, String path, SSLContext sslContext) {
        byte[] request = ("GET " + path + " HTTP/1.1\r\n"
                + "Host: " + base.host() + ":" + base.port() + "\r\n"
                + "Accept: application/json\r\n"
                + "Connection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII);
        return new Requester() {
            @Override
            public Outcome request() throws Exception {
                return freshConnection(base, request, sslContext);
            }

            @Override
            public void close() {
                // nothing is kept between requests
            }
        };
    }

    /** One TCP (and optionally TLS) connection, one request, status line parsed, connection closed. */
    private static Outcome freshConnection(Loopback.Base base, byte[] request, SSLContext sslContext)
            throws IOException {
        try (Socket plain = new Socket()) {
            plain.connect(new InetSocketAddress(base.host(), base.port()), CONNECT_TIMEOUT_MS);
            plain.setSoTimeout(READ_TIMEOUT_MS);
            if (sslContext == null) {
                return exchange(plain, request);
            }
            try (SSLSocket ssl = (SSLSocket) sslContext.getSocketFactory()
                    .createSocket(plain, base.host(), base.port(), true)) {
                SSLParameters parameters = ssl.getSSLParameters();
                parameters.setEndpointIdentificationAlgorithm("HTTPS"); // verify the host name against the certificate
                parameters.setApplicationProtocols(new String[] {"http/1.1"});
                ssl.setSSLParameters(parameters);
                ssl.setSoTimeout(READ_TIMEOUT_MS);
                ssl.startHandshake();
                return exchange(ssl, request);
            }
        }
    }

    private static Outcome exchange(Socket socket, byte[] request) throws IOException {
        OutputStream output = socket.getOutputStream();
        output.write(request);
        output.flush();
        InputStream input = new BufferedInputStream(socket.getInputStream());
        int status = parseStatus(readLine(input));
        // Drain the rest (the server closes after the answer because of Connection: close). Closing a socket with
        // unread data would turn the close into a reset and distort the measurement; errors here do not matter.
        try {
            byte[] sink = new byte[4096];
            while (input.read(sink) != -1) {
                // discard
            }
        } catch (IOException ignored) {
            // the status line was already read
        }
        return new Outcome(status, "HTTP/1.1");
    }

    /** Reads one line (up to the line feed, at most 512 bytes) as ASCII without the trailing CR. */
    private static String readLine(InputStream input) throws IOException {
        ByteArrayOutputStream line = new ByteArrayOutputStream(64);
        int b;
        while ((b = input.read()) != -1 && b != '\n') {
            if (line.size() >= 512) {
                throw new IOException("status line too long");
            }
            line.write(b);
        }
        if (b == -1 && line.size() == 0) {
            throw new IOException("connection closed before the status line");
        }
        return line.toString(StandardCharsets.US_ASCII).trim();
    }

    /** Parses {@code HTTP/1.1 200 OK} and returns 200. */
    private static int parseStatus(String statusLine) throws IOException {
        String[] parts = statusLine.split(" ", 3);
        if (parts.length < 2 || !parts[0].startsWith("HTTP/")) {
            throw new IOException("not an HTTP status line");
        }
        try {
            return Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            throw new IOException("not an HTTP status line");
        }
    }
}
`````

## `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/ContractCommand.java`

`````java
package com.senior.parcelpath.lab;

import com.senior.parcelpath.core.contract.ContractChecker;
import com.senior.parcelpath.core.contract.HttpContractSuite;

import java.io.IOException;
import java.io.PrintStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * {@code contract}: runs the REST contract against a running runtime and checks the consumer contracts.
 * GENERATED / NOT EXECUTED.
 *
 * <p>Three kinds of check are executed and counted in {@code checks}: the core {@code HttpContractSuite} (one check
 * unit: it returns only the list of failures, so its internal number of assertions is not visible here), then the
 * consumer contract {@code consumer-v1-tracking.json} against {@code GET tracking PP-000050} and
 * {@code consumer-v1-history.json} against {@code GET history PP-000050}, both read from {@code --contracts}. Every
 * failure text is printed as one {@code failure=...} line and counted in {@code failures}; {@code contract_ok} is true
 * when there is none.
 *
 * <p>With {@code --mutate} one more check runs: the live tracking JSON is parsed, the top-level property
 * {@code status} is renamed to {@code state} (a breaking change for the v1 consumer) and the consumer checker must
 * report at least one failure: {@code mutation_detected=true}. The failures of that mutated check are expected and do
 * not count in {@code failures}.
 */
final class ContractCommand {

    private static final String PARCEL = "PP-000050";
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private ContractCommand() {
    }

    static int run(String[] argv, PrintStream out, PrintStream err) throws Exception {
        Args args = Args.parse(argv, Set.of("base", "contracts"), Set.of("mutate"));
        Loopback.Base base = Loopback.base("--base", args.required("base"));
        Path contractsDir = contractsDirectory(args.required("contracts"));
        boolean mutate = args.flag("mutate");

        String trackingContract = readContract(contractsDir, "consumer-v1-tracking.json");
        String historyContract = readContract(contractsDir, "consumer-v1-history.json");

        List<String> failures = new ArrayList<>();
        int checks = 0;
        HttpClient client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(2))
                .build();
        String liveTracking = null;
        try {
            // 1. the full REST behaviour suite of the core module; no courier token is passed (null), the lab tool
            //    never handles the token
            checks++;
            failures.addAll(HttpContractSuite.run(base.url(), null));

            // 2. consumer contract for tracking
            checks++;
            liveTracking = fetch(client, base, "/api/v1/parcels/" + PARCEL + "/tracking", failures, "tracking");
            if (liveTracking != null) {
                failures.addAll(ContractChecker.check(trackingContract, liveTracking));
            }

            // 3. consumer contract for the first history page
            checks++;
            String liveHistory = fetch(client, base, "/api/v1/parcels/" + PARCEL + "/history", failures, "history");
            if (liveHistory != null) {
                failures.addAll(ContractChecker.check(historyContract, liveHistory));
            }
        } finally {
            client.close();
        }

        boolean mutationDetected = false;
        if (mutate) {
            checks++;
            if (liveTracking == null) {
                err.println("contract: no live tracking JSON, the mutation check cannot run");
            } else {
                String mutated = mutateRenameStatus(liveTracking);
                mutationDetected = !ContractChecker.check(trackingContract, mutated).isEmpty();
            }
        }

        out.println("checks=" + checks);
        out.println("failures=" + failures.size());
        out.println("contract_ok=" + failures.isEmpty());
        if (mutate) {
            out.println("mutation_detected=" + mutationDetected);
        }
        for (String failure : failures) {
            out.println("failure=" + Json.oneToken(failure, 300));
        }
        return 0;
    }

    /**
     * Renames the top-level property {@code status} to {@code state}, keeping every other property and the order. The
     * text is parsed and written again (a textual replace of {@code "status":} would also hit the nested
     * {@code lastEvent.status}).
     *
     * @throws IllegalStateException when the JSON object has no top-level {@code status}
     */
    static String mutateRenameStatus(String json) {
        Map<String, Object> original = Json.parseObject(json);
        if (!original.containsKey("status")) {
            throw new IllegalStateException("no top-level status property to rename");
        }
        Map<String, Object> mutated = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : original.entrySet()) {
            mutated.put(entry.getKey().equals("status") ? "state" : entry.getKey(), entry.getValue());
        }
        return Json.write(mutated);
    }

    private static Path contractsDirectory(String text) {
        Path dir;
        try {
            dir = Path.of(text);
        } catch (InvalidPathException e) {
            throw new Args.UsageException("--contracts is not a valid path");
        }
        if (!Files.isDirectory(dir)) {
            throw new Args.UsageException("--contracts must be an existing directory");
        }
        return dir;
    }

    private static String readContract(Path dir, String fileName) throws IOException {
        Path file = dir.resolve(fileName);
        if (!Files.isRegularFile(file)) {
            throw new Args.UsageException("contract file missing: " + fileName);
        }
        return Files.readString(file, StandardCharsets.UTF_8);
    }

    /** GET on the base; returns the body for a 200, otherwise adds a failure text and returns null. */
    private static String fetch(HttpClient client, Loopback.Base base, String path, List<String> failures,
                                String label) throws InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(base.url() + path))
                .timeout(TIMEOUT).header("Accept", "application/json").GET().build();
        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                failures.add(label + ": HTTP " + response.statusCode() + " instead of 200");
                return null;
            }
            return response.body();
        } catch (IOException e) {
            failures.add(label + ": request failed (" + e.getClass().getSimpleName() + ")");
            return null;
        }
    }
}
`````

## `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/GrpcBenchCommand.java`

`````java
package com.senior.parcelpath.lab;

import com.senior.parcelpath.grpc.v1.ParcelTrackingGrpc;
import com.senior.parcelpath.grpc.v1.TrackingRequest;
import io.grpc.ManagedChannel;
import io.grpc.StatusRuntimeException;

import java.io.PrintStream;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * {@code grpcbench}: sequential {@code GetTracking} calls with one reused channel ({@code reuse}) or a brand-new channel
 * per call ({@code new-channel}: build, call, shutdown and await termination, at most 2 s). GENERATED / NOT EXECUTED.
 *
 * <p>Parcels cycle through {@code PP-000001..PP-000100}. Ten warm-up calls come first and are not measured. A call that
 * returns a reply counts as {@code ok}; a {@link StatusRuntimeException} counts as an error. Every call has a 5 s
 * deadline so the tool cannot hang. Simple timed loop, not JMH (known limitation 9).
 */
final class GrpcBenchCommand {

    private static final int WARMUP = 10;
    private static final long CALL_DEADLINE_SECONDS = 5;

    private GrpcBenchCommand() {
    }

    static int run(String[] argv, PrintStream out, PrintStream err) throws Exception {
        Args args = Args.parse(argv, Set.of("target", "mode", "requests"), Set.of());
        Loopback.Target target = Loopback.target("--target", args.required("target"));
        String mode = args.requiredChoice("mode", "reuse", "new-channel");
        int requests = args.integer("requests", 200, 1, 100_000);
        boolean reuse = mode.equals("reuse");

        ManagedChannel shared = reuse ? GrpcSupport.open(target) : null;
        try {
            for (int i = 0; i < WARMUP; i++) {
                try {
                    callOnce(target, shared, i);
                } catch (StatusRuntimeException e) {
                    // warm-up failures are not measured
                }
            }
            long[] latencies = new long[requests];
            int measured = 0;
            int ok = 0;
            int errors = 0;
            boolean reportedFailure = false;
            long wallStart = System.nanoTime();
            for (int i = 0; i < requests; i++) {
                long start = System.nanoTime();
                try {
                    callOnce(target, shared, i);
                    latencies[measured++] = System.nanoTime() - start;
                    ok++;
                } catch (StatusRuntimeException e) {
                    errors++;
                    if (!reportedFailure) {
                        reportedFailure = true;
                        err.println("first failure: " + e.getStatus().getCode());
                    }
                }
            }
            long wallNanos = System.nanoTime() - wallStart;

            out.println("mode=" + mode);
            out.println("requests=" + requests);
            out.println("ok=" + ok);
            out.println("errors=" + errors);
            out.println("elapsed_ms=" + wallNanos / 1_000_000);
            Percentiles.print(out, Arrays.copyOf(latencies, measured));
            out.println("throughput_per_s=" + Percentiles.throughputPerSecond(requests, wallNanos));
        } finally {
            if (shared != null) {
                GrpcSupport.close(shared);
            }
        }
        return 0;
    }

    /** One GetTracking call; with {@code shared == null} the channel is created and torn down around the call. */
    private static void callOnce(Loopback.Target target, ManagedChannel shared, int index) {
        String parcel = String.format(Locale.ROOT, "PP-%06d", (index % 100) + 1);
        TrackingRequest request = TrackingRequest.newBuilder().setParcelId(parcel).build();
        if (shared != null) {
            ParcelTrackingGrpc.newBlockingStub(shared)
                    .withDeadlineAfter(CALL_DEADLINE_SECONDS, TimeUnit.SECONDS)
                    .getTracking(request);
            return;
        }
        ManagedChannel channel = GrpcSupport.open(target);
        try {
            ParcelTrackingGrpc.newBlockingStub(channel)
                    .withDeadlineAfter(CALL_DEADLINE_SECONDS, TimeUnit.SECONDS)
                    .getTracking(request);
        } finally {
            GrpcSupport.close(channel); // shutdown + awaitTermination (max 2 s) is part of the measured cost
        }
    }
}
`````

## `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/GrpcCallCommand.java`

`````java
package com.senior.parcelpath.lab;

import com.senior.parcelpath.grpc.v1.EtaRequest;
import com.senior.parcelpath.grpc.v1.HistoryRequest;
import com.senior.parcelpath.grpc.v1.ParcelTrackingGrpc;
import com.senior.parcelpath.grpc.v1.TrackingRequest;
import io.grpc.CallOptions;
import io.grpc.ClientCall;
import io.grpc.ManagedChannel;
import io.grpc.Metadata;
import io.grpc.MethodDescriptor;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.ClientCalls;
import io.grpc.stub.StreamObserver;

import java.io.PrintStream;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

/**
 * {@code grpc-call}: one gRPC call on a plaintext loopback channel, reported as key=value lines. GENERATED / NOT
 * EXECUTED.
 *
 * <p>Options: {@code --target HOST:PORT --method GetTracking|ListHistory|GetEta --parcel ID [--limit N] [--cursor C]
 * [--deadline-ms D] [--cancel-after-ms X]}. Output: {@code grpc_status} (the {@link Status.Code} name),
 * {@code error_code} (the {@code error-code} trailer or empty) and {@code body} (one-line JSON in the REST shape for an
 * OK reply, see {@link GrpcSupport}; empty otherwise). The exit status is 0 for every completed call: the status of the
 * call is data, the scenario decides.
 *
 * <p>Deadline: {@code --deadline-ms} becomes the call deadline. Without it a 30 s safety deadline applies so the tool
 * cannot hang (the server side bounds an ETA call by 5 s anyway). Cancellation: with {@code --cancel-after-ms} the call
 * is made through the asynchronous API ({@code ClientCalls.asyncUnaryCall} on {@code channel.newCall}) and a scheduler
 * calls {@code ClientCall.cancel} after that delay; the tool then waits at most 10 s for the call to finish. A call
 * cancelled by the client ends with {@code CANCELLED}.
 */
final class GrpcCallCommand {

    private static final long SAFETY_DEADLINE_MS = 30_000;
    private static final long WAIT_SECONDS = 10;

    private GrpcCallCommand() {
    }

    static int run(String[] argv, PrintStream out, PrintStream err) throws Exception {
        Args args = Args.parse(argv,
                Set.of("target", "method", "parcel", "limit", "cursor", "deadline-ms", "cancel-after-ms"), Set.of());
        Loopback.Target target = Loopback.target("--target", args.required("target"));
        String method = args.requiredChoice("method", "GetTracking", "ListHistory", "GetEta");
        // not Args.parcel: scenario S04-02 sends the malformed id PP-12 on purpose and expects the SERVER to reject it
        String parcel = args.identifier("parcel");
        int limit = args.integer("limit", 0, 0, 1000);
        String cursor = args.string("cursor", "");
        long deadlineMs = args.longValue("deadline-ms", SAFETY_DEADLINE_MS, 1, 3_600_000);
        int cancelAfterMs = args.integer("cancel-after-ms", 0, 1, 600_000);

        ManagedChannel channel = GrpcSupport.open(target);
        try {
            // connect first: the deadline and the cancel timer of the call must not be spent on JVM, Netty and TCP start-up
            GrpcSupport.connect(channel, 3_000);
            switch (method) {
                case "GetTracking":
                    execute(out, channel, ParcelTrackingGrpc.getGetTrackingMethod(),
                            TrackingRequest.newBuilder().setParcelId(parcel).build(),
                            GrpcSupport::trackingBody, deadlineMs, cancelAfterMs);
                    break;
                case "ListHistory":
                    execute(out, channel, ParcelTrackingGrpc.getListHistoryMethod(),
                            HistoryRequest.newBuilder().setParcelId(parcel).setLimit(limit).setCursor(cursor).build(),
                            GrpcSupport::historyBody, deadlineMs, cancelAfterMs);
                    break;
                case "GetEta":
                    execute(out, channel, ParcelTrackingGrpc.getGetEtaMethod(),
                            EtaRequest.newBuilder().setParcelId(parcel).build(),
                            GrpcSupport::etaBody, deadlineMs, cancelAfterMs);
                    break;
                default:
                    throw new IllegalStateException("unhandled method " + method);
            }
        } finally {
            GrpcSupport.close(channel);
        }
        return 0;
    }

    /** Runs one call (blocking, or asynchronous with a scheduled cancel) and prints the three result lines. */
    private static <Q, R> void execute(PrintStream out, ManagedChannel channel, MethodDescriptor<Q, R> method,
                                       Q request, Function<R, Map<String, Object>> toBody, long deadlineMs,
                                       int cancelAfterMs) throws InterruptedException {
        CallOptions options = CallOptions.DEFAULT.withDeadlineAfter(deadlineMs, TimeUnit.MILLISECONDS);
        if (cancelAfterMs <= 0) {
            try {
                R reply = ClientCalls.blockingUnaryCall(channel, method, options, request);
                printOk(out, toBody.apply(reply));
            } catch (StatusRuntimeException e) {
                printFailure(out, e.getStatus(), e.getTrailers());
            }
            return;
        }

        ClientCall<Q, R> call = channel.newCall(method, options);
        CountDownLatch finished = new CountDownLatch(1);
        AtomicReference<R> reply = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        StreamObserver<R> observer = new StreamObserver<R>() {
            @Override
            public void onNext(R value) {
                reply.set(value);
            }

            @Override
            public void onError(Throwable error) {
                failure.set(error);
                finished.countDown();
            }

            @Override
            public void onCompleted() {
                finished.countDown();
            }
        };
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
        try {
            ClientCalls.asyncUnaryCall(call, request, observer);
            scheduler.schedule(() -> call.cancel("cancelled by the lab tool", null), cancelAfterMs,
                    TimeUnit.MILLISECONDS);
            if (!finished.await(WAIT_SECONDS, TimeUnit.SECONDS)) {
                // never hang: force the end of the call and give it a moment to report
                call.cancel("lab tool wait limit", null);
                finished.await(2, TimeUnit.SECONDS);
            }
        } finally {
            scheduler.shutdownNow();
        }
        Throwable error = failure.get();
        if (error != null) {
            printFailure(out, Status.fromThrowable(error), Status.trailersFromThrowable(error));
        } else if (reply.get() != null) {
            printOk(out, toBody.apply(reply.get()));
        } else {
            printFailure(out, Status.CANCELLED, null);
        }
    }

    private static void printOk(PrintStream out, Map<String, Object> body) {
        out.println("grpc_status=" + Status.Code.OK.name());
        out.println("error_code=");
        out.println("body=" + Json.write(body));
    }

    private static void printFailure(PrintStream out, Status status, Metadata trailers) {
        String errorCode = trailers == null ? null : trailers.get(GrpcSupport.ERROR_CODE);
        out.println("grpc_status=" + status.getCode().name());
        out.println("error_code=" + (errorCode == null ? "" : Json.oneToken(errorCode, 64)));
        out.println("body=");
    }
}
`````

## `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/GrpcSupport.java`

`````java
package com.senior.parcelpath.lab;

import com.senior.parcelpath.grpc.v1.EtaReply;
import com.senior.parcelpath.grpc.v1.HistoryReply;
import com.senior.parcelpath.grpc.v1.ParcelStatus;
import com.senior.parcelpath.grpc.v1.TrackingEvent;
import com.senior.parcelpath.grpc.v1.TrackingReply;
import io.grpc.ConnectivityState;
import io.grpc.Grpc;
import io.grpc.InsecureChannelCredentials;
import io.grpc.ManagedChannel;
import io.grpc.Metadata;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * gRPC helpers shared by the lab tools: plaintext channels, orderly shutdown and the conversion of proto replies into
 * the REST shape. GENERATED / NOT EXECUTED.
 *
 * <p>The proto enum {@code parcelpath.v1.ParcelStatus} (generated as
 * {@code com.senior.parcelpath.grpc.v1.ParcelStatus}) is the only {@code ParcelStatus} used in this package; the core
 * enum of the same simple name is never imported by the lab tools.
 *
 * <p>The REST shape rules (brief 3.2, same-result rule): the status is the enum name without the
 * {@code PARCEL_STATUS_} prefix, an empty string for {@code estimated_delivery} or {@code next_cursor} becomes
 * {@code null}, snake_case field names become the camelCase names of the REST DTOs, and the property order is the
 * record component order of the REST DTOs.
 */
final class GrpcSupport {

    /** Trailer key that carries the REST error code (brief 3.2). */
    static final Metadata.Key<String> ERROR_CODE =
            Metadata.Key.of("error-code", Metadata.ASCII_STRING_MARSHALLER);

    private static final String STATUS_PREFIX = "PARCEL_STATUS_";

    private GrpcSupport() {
    }

    /** Opens a plaintext channel to a validated loopback target. The caller must {@link #close} it. */
    static ManagedChannel open(Loopback.Target target) {
        return Grpc.newChannelBuilder(target.text(), InsecureChannelCredentials.create()).build();
    }

    /**
     * Starts the connection and waits until the channel is READY, fails (TRANSIENT_FAILURE) or {@code maxMs} have passed. It never
     * throws for a server that is down: the call that follows reports UNAVAILABLE itself.
     */
    static void connect(ManagedChannel channel, long maxMs) throws InterruptedException {
        long end = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(maxMs);
        ConnectivityState state = channel.getState(true);
        while (state != ConnectivityState.READY && state != ConnectivityState.TRANSIENT_FAILURE
                && System.nanoTime() < end) {
            Thread.sleep(10);
            state = channel.getState(true);
        }
    }

    /** Shuts a channel down and waits at most 2 s (then forces it), so the JVM never hangs on a channel. */
    static void close(ManagedChannel channel) {
        channel.shutdown();
        try {
            if (!channel.awaitTermination(2, TimeUnit.SECONDS)) {
                channel.shutdownNow();
                channel.awaitTermination(1, TimeUnit.SECONDS);
            }
        } catch (InterruptedException e) {
            channel.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    /** The REST status string of a proto status: the enum name without the {@code PARCEL_STATUS_} prefix. */
    static String statusName(ParcelStatus status) {
        String name = status.name();
        return name.startsWith(STATUS_PREFIX) ? name.substring(STATUS_PREFIX.length()) : name;
    }

    private static String emptyToNull(String text) {
        return text.isEmpty() ? null : text;
    }

    /** One event in the REST {@code EventView} shape. */
    static Map<String, Object> eventBody(TrackingEvent event) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("seq", event.getSeq());
        body.put("status", statusName(event.getStatus()));
        body.put("location", event.getLocation());
        body.put("note", event.getNote());
        body.put("occurredAt", event.getOccurredAt());
        return body;
    }

    /** A tracking reply in the REST {@code TrackingView} shape. */
    static Map<String, Object> trackingBody(TrackingReply reply) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("parcelId", reply.getParcelId());
        body.put("status", statusName(reply.getStatus()));
        body.put("origin", reply.getOrigin());
        body.put("destination", reply.getDestination());
        body.put("weightGrams", reply.getWeightGrams());
        body.put("eventCount", reply.getEventCount());
        body.put("lastEvent", reply.hasLastEvent() ? eventBody(reply.getLastEvent()) : null);
        body.put("courierId", reply.getCourierId());
        body.put("estimatedDelivery", emptyToNull(reply.getEstimatedDelivery()));
        return body;
    }

    /** A history reply in the REST {@code HistoryPage} shape. */
    static Map<String, Object> historyBody(HistoryReply reply) {
        List<Object> items = new ArrayList<>();
        for (TrackingEvent event : reply.getItemsList()) {
            items.add(eventBody(event));
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("parcelId", reply.getParcelId());
        body.put("items", items);
        body.put("nextCursor", emptyToNull(reply.getNextCursor()));
        body.put("limit", reply.getLimit());
        return body;
    }

    /** An ETA reply in the REST {@code EtaView} shape. */
    static Map<String, Object> etaBody(EtaReply reply) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("parcelId", reply.getParcelId());
        body.put("courierId", reply.getCourierId());
        body.put("etaMinutes", reply.getEtaMinutes());
        body.put("source", reply.getSource());
        return body;
    }
}
`````

## `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/Json.java`

`````java
package com.senior.parcelpath.lab;

import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

/**
 * JSON helpers of the lab tools on the Jackson 3 {@link JsonMapper}. GENERATED / NOT EXECUTED.
 *
 * <p>Parsing goes to plain {@code Map}/{@code List}/{@code String}/{@code Number}/{@code Boolean}/null trees instead of
 * {@code JsonNode}: the property order of an object is kept ({@code LinkedHashMap}), and the code does not depend on
 * the Jackson 3 accessor names of {@code JsonNode} (which changed between Jackson 2 and 3 and could not be checked
 * here). Jackson 3 exceptions ({@code tools.jackson.core.JacksonException}) are unchecked; callers catch
 * {@link RuntimeException}.
 */
final class Json {

    /** Shared immutable mapper with default settings. */
    static final JsonMapper MAPPER = JsonMapper.builder().build();

    private Json() {
    }

    /**
     * Parses a JSON object into an insertion-ordered map.
     *
     * @throws IllegalArgumentException when the text is not a JSON object
     */
    @SuppressWarnings("unchecked")
    static Map<String, Object> parseObject(String text) {
        Object parsed = MAPPER.readValue(text, Map.class);
        if (!(parsed instanceof Map)) {
            throw new IllegalArgumentException("not a JSON object");
        }
        return (Map<String, Object>) parsed;
    }

    /** Serialises a value (map, list, record, string) to compact one-line JSON. */
    static String write(Object value) {
        return MAPPER.writeValueAsString(value);
    }

    /** Serialises a value to UTF-8 JSON bytes. */
    static byte[] bytes(Object value) {
        return MAPPER.writeValueAsBytes(value);
    }

    /** Replaces every whitespace run by an underscore and cuts the text, so one value never breaks a key=value line. */
    static String oneToken(String text, int maxLength) {
        if (text == null) {
            return "null";
        }
        String flat = text.replaceAll("\\s+", "_");
        return flat.length() <= maxLength ? flat : flat.substring(0, maxLength);
    }
}
`````

## `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/Loopback.java`

`````java
package com.senior.parcelpath.lab;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/**
 * Safety rule of the lab tools: they only ever target the local machine. GENERATED / NOT EXECUTED.
 *
 * <p>Every {@code --base}, {@code --rest} and {@code --target}/{@code --grpc} value is parsed here, before any socket is
 * opened, and rejected with a {@link Args.UsageException} (exit status 2) unless its host is exactly {@code 127.0.0.1}
 * or {@code localhost}. The host is taken from the parsed URI, never from a substring, so
 * {@code http://127.0.0.1@example.com} (host example.com) and {@code http://127.0.0.1.example.com} are refused.
 */
final class Loopback {

    private Loopback() {
    }

    /** A validated HTTP(S) origin: scheme, host and explicit port, without path. */
    record Base(String scheme, String host, int port) {
        /** The origin as text, for example {@code http://127.0.0.1:20401}; append a path starting with '/'. */
        String url() {
            return scheme + "://" + host + ":" + port;
        }
    }

    /** A validated {@code host:port} gRPC target. */
    record Target(String host, int port) {
        /** The target as text, for example {@code 127.0.0.1:20402}. */
        String text() {
            return host + ":" + port;
        }
    }

    /** True for the only two accepted host names. */
    static boolean isLoopbackHost(String host) {
        if (host == null) {
            return false;
        }
        String lower = host.toLowerCase(Locale.ROOT);
        return lower.equals("127.0.0.1") || lower.equals("localhost");
    }

    /**
     * Parses an http(s) base URL such as {@code http://127.0.0.1:20401}. No user info, path (other than "/"), query or
     * fragment is accepted.
     *
     * @param option the option name for messages, for example {@code --base}
     */
    static Base base(String option, String text) {
        URI uri;
        try {
            uri = new URI(text.trim());
        } catch (URISyntaxException e) {
            throw new Args.UsageException(option + " is not a valid URL");
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!scheme.equals("http") && !scheme.equals("https")) {
            throw new Args.UsageException(option + " must start with http:// or https://");
        }
        if (!isLoopbackHost(uri.getHost()) || uri.getUserInfo() != null) {
            throw new Args.UsageException(option + " must target 127.0.0.1 or localhost "
                    + "(lab tools only target the local machine)");
        }
        String path = uri.getRawPath();
        if ((path != null && !path.isEmpty() && !path.equals("/")) || uri.getRawQuery() != null
                || uri.getRawFragment() != null) {
            throw new Args.UsageException(option + " must be an origin without path or query");
        }
        int port = uri.getPort();
        if (port == -1) {
            port = scheme.equals("https") ? 443 : 80;
        }
        return new Base(scheme, uri.getHost().toLowerCase(Locale.ROOT), port);
    }

    /** Parses a gRPC target {@code host:port} with the same host rule. */
    static Target target(String option, String text) {
        String trimmed = text.trim();
        int colon = trimmed.lastIndexOf(':');
        if (colon <= 0 || colon == trimmed.length() - 1) {
            throw new Args.UsageException(option + " must look like 127.0.0.1:20402");
        }
        String host = trimmed.substring(0, colon);
        if (!isLoopbackHost(host)) {
            throw new Args.UsageException(option + " must target 127.0.0.1 or localhost "
                    + "(lab tools only target the local machine)");
        }
        int port;
        try {
            port = Integer.parseInt(trimmed.substring(colon + 1));
        } catch (NumberFormatException e) {
            throw new Args.UsageException(option + " has an invalid port");
        }
        if (port < 1 || port > 65535) {
            throw new Args.UsageException(option + " port must be 1..65535");
        }
        return new Target(host.toLowerCase(Locale.ROOT), port);
    }
}
`````

## `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/ParityCommand.java`

`````java
package com.senior.parcelpath.lab;

import com.senior.parcelpath.grpc.v1.HistoryRequest;
import com.senior.parcelpath.grpc.v1.ParcelTrackingGrpc;
import com.senior.parcelpath.grpc.v1.TrackingRequest;
import io.grpc.ManagedChannel;
import io.grpc.StatusRuntimeException;

import java.io.IOException;
import java.io.PrintStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * {@code parity}: proves that REST and gRPC return the same values (brief 3.2 same-result rule). GENERATED / NOT
 * EXECUTED.
 *
 * <p>For {@code PP-000001..PP-0000NN} the REST {@code tracking} body and the gRPC {@code GetTracking} reply are compared
 * field by field, and so are the first history page (limit 20) of REST and gRPC {@code ListHistory}. The gRPC reply is
 * first converted to the REST shape ({@link GrpcSupport}: status without prefix, empty string to null), then both
 * trees are compared recursively over the union of their property names, so a property that exists on one side only is
 * reported as well. Calls that fail are counted in {@code rest_errors} / {@code grpc_errors} and that parcel part is
 * skipped (an error is not a mismatch). Every call has its own timeout.
 *
 * <p>Output: {@code parcels_checked, tracking_mismatches, history_mismatches, rest_errors, grpc_errors, parity_ok}
 * then up to 100 lines {@code mismatch=<parcel>:<field>:<rest>:<grpc>} (whitespace in values becomes an underscore).
 * The exit status is 0 even when {@code parity_ok=false}: the scenario decides.
 */
final class ParityCommand {

    private static final int HISTORY_LIMIT = 20;
    private static final int MAX_MISMATCH_LINES = 100;
    private static final Duration REST_TIMEOUT = Duration.ofSeconds(5);
    private static final long GRPC_TIMEOUT_SECONDS = 5;

    private ParityCommand() {
    }

    /** Mutable counters of one run (single thread). */
    private static final class Tally {
        int trackingMismatches;
        int historyMismatches;
        int restErrors;
        int grpcErrors;
        final List<String> lines = new ArrayList<>();
    }

    static int run(String[] argv, PrintStream out, PrintStream err) throws Exception {
        Args args = Args.parse(argv, Set.of("rest", "grpc", "parcels"), Set.of());
        Loopback.Base rest = Loopback.base("--rest", args.required("rest"));
        Loopback.Target grpc = Loopback.target("--grpc", args.required("grpc"));
        int parcels = args.integer("parcels", 100, 1, 100);

        Tally tally = new Tally();
        HttpClient http = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(2))
                .build();
        ManagedChannel channel = GrpcSupport.open(grpc);
        try {
            ParcelTrackingGrpc.ParcelTrackingBlockingStub stub = ParcelTrackingGrpc.newBlockingStub(channel);
            for (int i = 1; i <= parcels; i++) {
                String id = String.format(Locale.ROOT, "PP-%06d", i);
                compareTracking(id, http, rest, stub, tally, err);
                compareHistory(id, http, rest, stub, tally, err);
            }
        } finally {
            GrpcSupport.close(channel);
            http.close();
        }

        boolean ok = tally.trackingMismatches == 0 && tally.historyMismatches == 0
                && tally.restErrors == 0 && tally.grpcErrors == 0;
        out.println("parcels_checked=" + parcels);
        out.println("tracking_mismatches=" + tally.trackingMismatches);
        out.println("history_mismatches=" + tally.historyMismatches);
        out.println("rest_errors=" + tally.restErrors);
        out.println("grpc_errors=" + tally.grpcErrors);
        out.println("parity_ok=" + ok);
        int printed = Math.min(tally.lines.size(), MAX_MISMATCH_LINES);
        for (int i = 0; i < printed; i++) {
            out.println(tally.lines.get(i));
        }
        return 0;
    }

    private static void compareTracking(String id, HttpClient http, Loopback.Base rest,
                                        ParcelTrackingGrpc.ParcelTrackingBlockingStub stub, Tally tally,
                                        PrintStream err) throws InterruptedException {
        Map<String, Object> restBody = fetchRest(http, rest, "/api/v1/parcels/" + id + "/tracking", tally, err);
        Map<String, Object> grpcBody = null;
        try {
            // withDeadlineAfter is evaluated per call: the deadline starts now, not at stub creation
            grpcBody = GrpcSupport.trackingBody(stub.withDeadlineAfter(GRPC_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    .getTracking(TrackingRequest.newBuilder().setParcelId(id).build()));
        } catch (StatusRuntimeException e) {
            tally.grpcErrors++;
            err.println("grpc GetTracking " + id + " failed: " + e.getStatus().getCode());
        }
        if (restBody != null && grpcBody != null) {
            tally.trackingMismatches += diffInto(id, restBody, grpcBody, tally.lines);
        }
    }

    private static void compareHistory(String id, HttpClient http, Loopback.Base rest,
                                       ParcelTrackingGrpc.ParcelTrackingBlockingStub stub, Tally tally,
                                       PrintStream err) throws InterruptedException {
        Map<String, Object> restBody = fetchRest(http, rest,
                "/api/v1/parcels/" + id + "/history?limit=" + HISTORY_LIMIT, tally, err);
        Map<String, Object> grpcBody = null;
        try {
            grpcBody = GrpcSupport.historyBody(stub.withDeadlineAfter(GRPC_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    .listHistory(HistoryRequest.newBuilder().setParcelId(id).setLimit(HISTORY_LIMIT).build()));
        } catch (StatusRuntimeException e) {
            tally.grpcErrors++;
            err.println("grpc ListHistory " + id + " failed: " + e.getStatus().getCode());
        }
        if (restBody != null && grpcBody != null) {
            tally.historyMismatches += diffInto(id, restBody, grpcBody, tally.lines);
        }
    }

    /** GET on the REST base; returns the parsed object, or null (and counts a REST error) on any failure. */
    private static Map<String, Object> fetchRest(HttpClient http, Loopback.Base base, String path, Tally tally,
                                                 PrintStream err) throws InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(base.url() + path))
                .timeout(REST_TIMEOUT).header("Accept", "application/json").GET().build();
        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                tally.restErrors++;
                err.println("rest " + path + " answered " + response.statusCode());
                return null;
            }
            return Json.parseObject(response.body());
        } catch (IOException | RuntimeException e) {
            tally.restErrors++;
            err.println("rest " + path + " failed: " + e.getClass().getSimpleName());
            return null;
        }
    }

    /** Compares both trees, appends one {@code mismatch=} line per difference and returns the number of differences. */
    private static int diffInto(String parcel, Map<String, Object> rest, Map<String, Object> grpc, List<String> lines) {
        List<String[]> differences = new ArrayList<>();
        diff("", rest, grpc, differences);
        for (String[] d : differences) {
            lines.add("mismatch=" + parcel + ":" + d[0] + ":" + Json.oneToken(d[1], 80) + ":" + Json.oneToken(d[2], 80));
        }
        return differences.size();
    }

    /** Recursive comparison of two parsed JSON trees; each difference is {@code {path, restText, grpcText}}. */
    static void diff(String path, Object rest, Object grpc, List<String[]> out) {
        if (rest instanceof Map<?, ?> restMap && grpc instanceof Map<?, ?> grpcMap) {
            Set<Object> keys = new LinkedHashSet<>(restMap.keySet());
            keys.addAll(grpcMap.keySet());
            for (Object key : keys) {
                String name = String.valueOf(key);
                diff(path.isEmpty() ? name : path + "." + name, restMap.get(key), grpcMap.get(key), out);
            }
        } else if (rest instanceof List<?> restList && grpc instanceof List<?> grpcList) {
            if (restList.size() != grpcList.size()) {
                out.add(new String[] {path + ".size", String.valueOf(restList.size()), String.valueOf(grpcList.size())});
            }
            int common = Math.min(restList.size(), grpcList.size());
            for (int i = 0; i < common; i++) {
                diff(path + "[" + i + "]", restList.get(i), grpcList.get(i), out);
            }
        } else if (!Objects.equals(leaf(rest), leaf(grpc))) {
            out.add(new String[] {path, leaf(rest), leaf(grpc)});
        }
    }

    /** Text form of a leaf for comparison and output: null stays null, numbers and strings by their text. */
    private static String leaf(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
`````

## `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/PemTrust.java`

`````java
package com.senior.parcelpath.lab;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;

/**
 * Builds an {@link SSLContext} that trusts exactly one X.509 certificate read from a PEM file (the self-signed local
 * certificate of the lab, brief 3.6). GENERATED / NOT EXECUTED.
 *
 * <p>The default JDK trust store is deliberately NOT consulted: the context trusts that one certificate and nothing
 * else, so a connection to any other server fails verification. Hostname verification is not done here; callers turn it
 * on through the endpoint identification algorithm {@code HTTPS} (the JDK HttpClient does it by default, the raw TLS
 * sockets of {@code connbench} set it explicitly).
 */
public final class PemTrust {

    private PemTrust() {
    }

    /**
     * Reads the certificate from {@code pemFile} and returns a TLS context that trusts only it.
     *
     * @throws IOException              when the file cannot be read
     * @throws GeneralSecurityException when the file does not hold a valid X.509 certificate
     */
    public static SSLContext contextFor(Path pemFile) throws IOException, GeneralSecurityException {
        Certificate certificate;
        try (InputStream in = Files.newInputStream(pemFile)) {
            // The JDK X.509 factory accepts both DER and PEM ("-----BEGIN CERTIFICATE-----") input.
            certificate = CertificateFactory.getInstance("X.509").generateCertificate(in);
        }
        KeyStore trustStore = KeyStore.getInstance(KeyStore.getDefaultType());
        trustStore.load(null, null); // empty in-memory store
        trustStore.setCertificateEntry("parcelpath-localhost", certificate);

        TrustManagerFactory factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        factory.init(trustStore);

        SSLContext context = SSLContext.getInstance("TLS");
        context.init(null, factory.getTrustManagers(), null);
        return context;
    }
}
`````

## `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/Percentiles.java`

`````java
package com.senior.parcelpath.lab;

import java.io.PrintStream;
import java.util.Arrays;
import java.util.Locale;

/**
 * Nearest-rank percentiles of latency samples. GENERATED / NOT EXECUTED.
 *
 * <p>Input is a {@code long[]} of nanoseconds (not modified, not required to be sorted); results are milliseconds. The
 * nearest-rank method returns an actual sample: for {@code n} samples the p-th percentile is the sample at 1-based rank
 * {@code ceil(p * n / 100)}. An empty input yields {@code 0.000}. Text output always uses three decimals and a dot,
 * independent of the default locale.
 */
public final class Percentiles {

    private Percentiles() {
    }

    /** The p-th percentile (0 &lt; p &lt;= 100) in milliseconds; 0 for empty input. */
    public static double percentileMs(long[] nanos, double percent) {
        if (nanos == null || nanos.length == 0) {
            return 0.0;
        }
        long[] sorted = nanos.clone();
        Arrays.sort(sorted);
        // (p * n) / 100.0: for whole-number percentiles both operations are exact in double arithmetic, so a rank such
        // as 95 of 100 is never pushed to 96 by rounding noise.
        int rank = (int) Math.ceil((percent * sorted.length) / 100.0);
        rank = Math.max(1, Math.min(sorted.length, rank));
        return sorted[rank - 1] / 1_000_000.0;
    }

    /** The largest sample in milliseconds; 0 for empty input. */
    public static double maxMs(long[] nanos) {
        if (nanos == null || nanos.length == 0) {
            return 0.0;
        }
        long max = Long.MIN_VALUE;
        for (long value : nanos) {
            max = Math.max(max, value);
        }
        return max / 1_000_000.0;
    }

    /** Formats milliseconds with exactly three decimals, for example {@code 1.500}. */
    public static String format(double ms) {
        return String.format(Locale.ROOT, "%.3f", ms);
    }

    /** Nearest-rank p50 as text. */
    public static String p50(long[] nanos) {
        return format(percentileMs(nanos, 50));
    }

    /** Nearest-rank p95 as text. */
    public static String p95(long[] nanos) {
        return format(percentileMs(nanos, 95));
    }

    /** Nearest-rank p99 as text. */
    public static String p99(long[] nanos) {
        return format(percentileMs(nanos, 99));
    }

    /** Requests per second with one decimal; 0.0 when no time elapsed. */
    public static String throughputPerSecond(long requests, long elapsedNanos) {
        if (elapsedNanos <= 0) {
            return "0.0";
        }
        return String.format(Locale.ROOT, "%.1f", requests * 1_000_000_000.0 / elapsedNanos);
    }

    /** Prints the three lines {@code p50_ms}, {@code p95_ms}, {@code p99_ms}. */
    public static void print(PrintStream out, long[] nanos) {
        out.println("p50_ms=" + p50(nanos));
        out.println("p95_ms=" + p95(nanos));
        out.println("p99_ms=" + p99(nanos));
    }
}
`````

## `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/SerBenchCommand.java`

`````java
package com.senior.parcelpath.lab;

import com.senior.parcelpath.core.api.EventView;
import com.senior.parcelpath.core.api.HistoryPage;
import com.senior.parcelpath.core.domain.Cursor;
import com.senior.parcelpath.grpc.v1.HistoryReply;
import com.senior.parcelpath.grpc.v1.ParcelStatus;
import com.senior.parcelpath.grpc.v1.TrackingEvent;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.zip.GZIPOutputStream;

/**
 * {@code serbench}: payload size and serialisation cost of one history page as JSON (Jackson 3) and as protobuf.
 * GENERATED / NOT EXECUTED.
 *
 * <p>The same page is built twice, once as the core {@link HistoryPage} record (parcel {@code PP-000050}, EventView
 * items) and once as the proto {@code HistoryReply}. Sizes are the byte lengths of the serialised forms, plain and
 * gzip-compressed. Cost is {@code iterations} serialisations timed after a warm-up of the same size; the lengths are
 * summed into a value that is reported on standard error so the JIT cannot drop the work. This is a simple timed loop,
 * NOT JMH (known limitation 9): the numbers are indicative only.
 *
 * <p>Only the proto {@code ParcelStatus} is imported here; the core enum of the same simple name is not needed because
 * {@link EventView} carries the status as a string.
 */
final class SerBenchCommand {

    private static final String[] HUBS = {"Aster Hub", "Birch Depot", "Cedar Hub", "Dune Depot", "Elm Hub", "Fern Depot"};
    private static final Instant BASE = Instant.parse("2026-01-01T00:00:00Z");

    private SerBenchCommand() {
    }

    static int run(String[] argv, PrintStream out, PrintStream err) throws Exception {
        Args args = Args.parse(argv, Set.of("events", "iterations"), Set.of());
        int events = args.integer("events", 20, 1, 1000);
        int iterations = args.integer("iterations", 20_000, 1, 5_000_000);

        HistoryPage page = buildPage(events);
        HistoryReply reply = buildReply(events);

        byte[] jsonBytes = Json.bytes(page);
        byte[] protoBytes = reply.toByteArray();
        int jsonGzip = gzipLength(jsonBytes);
        int protoGzip = gzipLength(protoBytes);

        long sink = 0;
        // warm-up of the same size, then the timed loops; results are consumed (summed) so they cannot be eliminated
        for (int i = 0; i < iterations; i++) {
            sink += Json.bytes(page).length;
            sink += reply.toByteArray().length;
        }
        long jsonStart = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            sink += Json.bytes(page).length;
        }
        long jsonNanos = System.nanoTime() - jsonStart;
        long protoStart = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            sink += reply.toByteArray().length;
        }
        long protoNanos = System.nanoTime() - protoStart;
        err.println("serbench checksum " + sink);

        out.println("events=" + events);
        out.println("json_bytes=" + jsonBytes.length);
        out.println("protobuf_bytes=" + protoBytes.length);
        out.println("json_gzip_bytes=" + jsonGzip);
        out.println("protobuf_gzip_bytes=" + protoGzip);
        out.println("json_ns_per_op=" + jsonNanos / iterations);
        out.println("protobuf_ns_per_op=" + protoNanos / iterations);
        out.println("iterations=" + iterations);
        out.println("note=microbenchmark_not_JMH_indicative_only");
        return 0;
    }

    private static String stamp(int index) {
        return DateTimeFormatter.ISO_INSTANT.format(BASE.plus(30L * (index - 1), ChronoUnit.MINUTES));
    }

    /** The core record: event 1 CREATED, the others IN_TRANSIT, 30 minutes apart; the cursor points after the last one. */
    static HistoryPage buildPage(int events) {
        List<EventView> items = new ArrayList<>(events);
        for (int seq = 1; seq <= events; seq++) {
            items.add(seq == 1
                    ? new EventView(seq, "CREATED", "Northvale", "Label created", stamp(seq))
                    : new EventView(seq, "IN_TRANSIT", HUBS[seq % HUBS.length], "Scanned at hub", stamp(seq)));
        }
        return new HistoryPage("PP-000050", items, Cursor.encodeSeq(events), events);
    }

    /** The equivalent proto message with exactly the same values. */
    static HistoryReply buildReply(int events) {
        HistoryReply.Builder builder = HistoryReply.newBuilder()
                .setParcelId("PP-000050")
                .setNextCursor(Cursor.encodeSeq(events))
                .setLimit(events);
        for (int seq = 1; seq <= events; seq++) {
            TrackingEvent.Builder event = TrackingEvent.newBuilder().setSeq(seq).setOccurredAt(stamp(seq));
            if (seq == 1) {
                event.setStatus(ParcelStatus.PARCEL_STATUS_CREATED).setLocation("Northvale").setNote("Label created");
            } else {
                event.setStatus(ParcelStatus.PARCEL_STATUS_IN_TRANSIT)
                        .setLocation(HUBS[seq % HUBS.length]).setNote("Scanned at hub");
            }
            builder.addItems(event);
        }
        return builder.build();
    }

    private static int gzipLength(byte[] payload) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(buffer)) {
            gzip.write(payload);
        }
        return buffer.size();
    }
}
`````

## `backend/lab-tools/src/main/java/com/senior/parcelpath/lab/SlowLoadCommand.java`

`````java
package com.senior.parcelpath.lab;

import java.io.IOException;
import java.io.PrintStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * {@code slowload}: closed-model load against the ETA endpoint, which depends on the slow courier. GENERATED / NOT
 * EXECUTED.
 *
 * <p>Closed model: {@code concurrency} worker threads share an {@link AtomicInteger} holding the number of requests
 * still to send; each worker sends the next request only after the previous one finished, so at most
 * {@code concurrency} requests are in flight. All workers wait on a start latch so that they begin together. Each
 * request is {@code GET /api/v1/parcels/<parcel>/eta}, with {@code X-Deadline-Ms} when {@code --deadline-ms} is given,
 * through one shared JDK HttpClient with a per-request timeout ({@code --client-timeout-ms}).
 *
 * <p>Classification: 200 {@code ok_200}, 504 {@code deadline_504}, 502 {@code unavailable_502}, 503 {@code busy_503},
 * any other status {@code other}; an exception counts in {@code errors} (and in {@code client_timeouts} when it is a
 * {@link HttpTimeoutException}). Latencies of every request that got an answer feed the percentiles; {@code elapsed_ms}
 * is the wall time of the whole run. Workers are joined with a bound derived from the client timeout, then
 * interrupted, so the tool cannot hang.
 */
final class SlowLoadCommand {

    private SlowLoadCommand() {
    }

    static int run(String[] argv, PrintStream out, PrintStream err) throws Exception {
        Args args = Args.parse(argv,
                Set.of("base", "requests", "concurrency", "deadline-ms", "parcel", "client-timeout-ms"), Set.of());
        Loopback.Base base = Loopback.base("--base", args.required("base"));
        int requests = args.integer("requests", 100, 1, 100_000);
        int concurrency = args.integer("concurrency", 10, 1, 2000);
        long deadlineMs = args.longValue("deadline-ms", -1, 0, 3_600_000);
        String parcel = args.parcel("parcel", "PP-000050");
        long clientTimeoutMs = args.longValue("client-timeout-ms", 8000, 1, 600_000);
        boolean sendDeadline = args.has("deadline-ms");

        HttpClient client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(2))
                .build();
        URI uri = URI.create(base.url() + "/api/v1/parcels/" + parcel + "/eta");

        AtomicInteger remaining = new AtomicInteger(requests);
        AtomicInteger recorded = new AtomicInteger();
        AtomicInteger ok200 = new AtomicInteger();
        AtomicInteger deadline504 = new AtomicInteger();
        AtomicInteger unavailable502 = new AtomicInteger();
        AtomicInteger busy503 = new AtomicInteger();
        AtomicInteger other = new AtomicInteger();
        AtomicInteger errors = new AtomicInteger();
        AtomicInteger clientTimeouts = new AtomicInteger();
        long[] latencies = new long[requests];
        CountDownLatch start = new CountDownLatch(1);

        Runnable worker = () -> {
            try {
                start.await();
                while (remaining.getAndDecrement() > 0) {
                    HttpRequest.Builder builder = HttpRequest.newBuilder(uri)
                            .timeout(Duration.ofMillis(clientTimeoutMs))
                            .header("Accept", "application/json")
                            .GET();
                    if (sendDeadline) {
                        builder.header("X-Deadline-Ms", Long.toString(deadlineMs));
                    }
                    long begin = System.nanoTime();
                    try {
                        HttpResponse<Void> response = client.send(builder.build(), HttpResponse.BodyHandlers.discarding());
                        latencies[recorded.getAndIncrement()] = System.nanoTime() - begin;
                        switch (response.statusCode()) {
                            case 200 -> ok200.incrementAndGet();
                            case 504 -> deadline504.incrementAndGet();
                            case 502 -> unavailable502.incrementAndGet();
                            case 503 -> busy503.incrementAndGet();
                            default -> other.incrementAndGet();
                        }
                    } catch (IOException | RuntimeException e) {
                        errors.incrementAndGet();
                        if (isTimeout(e)) {
                            clientTimeouts.incrementAndGet();
                        }
                    }
                }
            } catch (InterruptedException e) {
                errors.incrementAndGet();
                Thread.currentThread().interrupt();
            }
        };

        Thread[] threads = new Thread[concurrency];
        for (int i = 0; i < concurrency; i++) {
            threads[i] = new Thread(worker, "slowload-" + i);
            threads[i].start();
        }
        // Upper bound for the whole run: every worker needs at most ceil(requests/concurrency) requests of at most one
        // client timeout each, plus slack.
        long waves = (requests + concurrency - 1L) / concurrency + 1;
        long budgetMs = waves * (clientTimeoutMs + 100) + 10_000;
        long wallStart = System.nanoTime();
        start.countDown();
        long limit = wallStart + budgetMs * 1_000_000L;
        try {
            for (Thread thread : threads) {
                long leftMs = Math.max(1, (limit - System.nanoTime()) / 1_000_000L);
                thread.join(leftMs);
            }
        } finally {
            boolean interrupted = false;
            for (Thread thread : threads) {
                if (thread.isAlive()) {
                    interrupted = true;
                    thread.interrupt();
                    thread.join(2000);
                }
            }
            if (interrupted) {
                err.println("slowload: workers were interrupted after the time budget");
            }
            client.close();
        }
        long wallNanos = System.nanoTime() - wallStart;

        long[] completed = Arrays.copyOf(latencies, Math.min(recorded.get(), requests));
        out.println("requests=" + requests);
        out.println("ok_200=" + ok200.get());
        out.println("deadline_504=" + deadline504.get());
        out.println("unavailable_502=" + unavailable502.get());
        out.println("busy_503=" + busy503.get());
        out.println("other=" + other.get());
        out.println("errors=" + errors.get());
        out.println("client_timeouts=" + clientTimeouts.get());
        Percentiles.print(out, completed);
        out.println("max_ms=" + Percentiles.format(Percentiles.maxMs(completed)));
        out.println("elapsed_ms=" + wallNanos / 1_000_000);
        return 0;
    }

    /** True when the exception or one of its causes is a request or connect timeout. */
    static boolean isTimeout(Throwable error) {
        Throwable current = error;
        for (int depth = 0; current != null && depth < 10; depth++) {
            if (current instanceof HttpTimeoutException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
`````

## `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/ParcelPathMvcApplication.java`

`````java
package com.senior.parcelpath.mvc;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * ParcelPath tracking service on Spring MVC: REST on 20401, gRPC on 20402 and an optional local TLS connector on 20403, all
 * bound to 127.0.0.1. Whether Tomcat uses platform or virtual threads is decided by
 * {@code spring.threads.virtual.enabled} (the runtime modes {@code mvc-platform} and {@code mvc-virtual}). Every parcel, courier
 * and city is fictional. GENERATED / NOT EXECUTED.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class ParcelPathMvcApplication {

    /**
     * Starts the application.
     *
     * @param args command line arguments (properties such as {@code --parcelpath.lab.enabled=true})
     */
    public static void main(String[] args) {
        SpringApplication.run(ParcelPathMvcApplication.class, args);
    }
}
`````

## `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/ApiExceptionHandler.java`

`````java
package com.senior.parcelpath.mvc.api;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.senior.parcelpath.core.api.ErrorBody;
import com.senior.parcelpath.core.api.ParcelPathException;

/**
 * Turns every failure into the contract error body {@code {"status":N,"error":"code","message":"text"}} (ADR-007).
 * <ul>
 *   <li>{@link ParcelPathException}: its own status and code;</li>
 *   <li>framework problems (extending {@link ResponseEntityExceptionHandler} routes them through
 *       {@link #handleExceptionInternal}): unknown path 404 {@code not_found}, wrong method 405 {@code method_not_allowed},
 *       unsupported media type 415 {@code unsupported_media_type}, every other 400 (type mismatch, missing parameter, ...)
 *       {@code invalid_request};</li>
 *   <li>everything else: 500 {@code internal_error} with a generic message; the details go to the server log together with
 *       the request id, never the request body.</li>
 * </ul>
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /** Domain and validation failures thrown by the core, the controllers and the courier client. */
    @ExceptionHandler(ParcelPathException.class)
    ResponseEntity<ErrorBody> handleParcelPath(ParcelPathException e) {
        return body(e.httpStatus(), e.code(), e.getMessage());
    }

    /** Last resort: no stack trace, class name or message reaches the client. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorBody> handleUnexpected(Exception e, WebRequest request) {
        LOG.error("unexpected error, request {}", requestId(request), e);
        return internal();
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        int status = statusCode.value();
        if (status >= 500) {
            LOG.error("framework error {}, request {}", status, requestId(request), ex);
            return internalObject();
        }
        String code;
        String message;
        switch (status) {
            case 400 -> {
                code = "invalid_request";
                message = "the request is invalid";
            }
            case 404 -> {
                code = "not_found";
                message = "not found";
            }
            case 405 -> {
                code = "method_not_allowed";
                message = "the method is not allowed for this resource";
            }
            case 406 -> {
                code = "not_acceptable";
                message = "the requested representation is not available";
            }
            case 415 -> {
                code = "unsupported_media_type";
                message = "the media type is not supported";
            }
            default -> {
                code = "request_error";
                message = "the request could not be processed";
            }
        }
        // keep protocol headers such as Allow on a 405; the body is always our JSON
        return ResponseEntity.status(statusCode).headers(headers).contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorBody(status, code, message));
    }

    private static String requestId(WebRequest request) {
        Object id = request.getAttribute(RequestIdFilter.ATTRIBUTE, RequestAttributes.SCOPE_REQUEST);
        return id instanceof String s ? s : "-";
    }

    private static ResponseEntity<ErrorBody> body(int status, String code, String message) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(new ErrorBody(status, code, message));
    }

    private static ResponseEntity<ErrorBody> internal() {
        return body(500, "internal_error", "unexpected server error");
    }

    private static ResponseEntity<Object> internalObject() {
        return ResponseEntity.status(500).contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorBody(500, "internal_error", "unexpected server error"));
    }
}
`````

## `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/BodyLimitFilter.java`

`````java
package com.senior.parcelpath.mvc.api;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.senior.parcelpath.core.api.ErrorBody;
import com.senior.parcelpath.core.api.Limits;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

/**
 * Rejects oversize or length-less POST bodies before anything reads them (C-15). Only {@code POST} under {@code /api/v1/} is
 * checked: no {@code Content-Length} header (chunked or unknown length) gives 411 {@code length_required}; a declared length
 * above {@value Limits#MAX_BODY_BYTES} bytes gives 413 {@code payload_too_large}. The decision uses the header alone, so a client
 * cannot make the server buffer or parse a large body first. The error is written directly in the contract error JSON.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 30)
public class BodyLimitFilter extends OncePerRequestFilter {

    private final JsonMapper mapper;

    /**
     * Creates the filter.
     *
     * @param mapper shared mapper used to write the error body
     */
    public BodyLimitFilter(JsonMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !("POST".equals(request.getMethod()) && request.getRequestURI().startsWith("/api/v1/"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Content-Length");
        if (header == null) {
            reject(response, 411, "length_required", "a Content-Length header is required");
            return;
        }
        long length;
        try {
            length = Long.parseLong(header.strip());
        } catch (NumberFormatException e) {
            reject(response, 400, "invalid_request", "the Content-Length header is not a number");
            return;
        }
        if (length < 0) {
            reject(response, 400, "invalid_request", "the Content-Length header is not a number");
            return;
        }
        if (length > Limits.MAX_BODY_BYTES) {
            reject(response, 413, "payload_too_large", "the request body must not exceed " + Limits.MAX_BODY_BYTES + " bytes");
            return;
        }
        chain.doFilter(request, response);
    }

    private void reject(HttpServletResponse response, int status, String code, String message) throws IOException {
        byte[] body = mapper.writeValueAsString(new ErrorBody(status, code, message)).getBytes(StandardCharsets.UTF_8);
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setContentLength(body.length);
        response.getOutputStream().write(body);
        response.getOutputStream().flush();
    }
}
`````

## `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/CourierEventController.java`

`````java
package com.senior.parcelpath.mvc.api;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Set;

import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.parcelpath.core.api.AddEventResult;
import com.senior.parcelpath.core.api.EventCommand;
import com.senior.parcelpath.core.api.Limits;
import com.senior.parcelpath.core.api.ParcelPathException;
import com.senior.parcelpath.core.api.RequestValidation;
import com.senior.parcelpath.core.service.TrackingService;
import com.senior.parcelpath.mvc.config.ParcelPathProperties;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * {@code POST /api/v1/parcels/{id}/events}: couriers post status events.
 *
 * <p>The order of checks is part of the contract: courier token (503 when courier updates are not configured, 401 when the
 * token is missing or wrong), then the parcel id, then the media type, then the body syntax, then the field types, then the
 * rules and the transition inside {@link TrackingService#addEvent}. The 411 and 413 body-size checks happen earlier, in
 * {@link BodyLimitFilter}, before this method runs.
 *
 * <p>The body is read and parsed here (not by Spring's message converter) so that the strictness does not depend on a framework
 * default: duplicate keys, trailing tokens and unknown properties are rejected, and fields are read by JSON type so that a
 * number can never be coerced into a string (and the other way round).
 */
@RestController
@RequestMapping("/api/v1")
public class CourierEventController {

    private static final Set<String> KNOWN_FIELDS = Set.of("eventId", "status", "location", "note");

    private final TrackingService trackingService;
    private final ParcelPathProperties props;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param trackingService the in-memory tracking service
     * @param props           properties (the courier token)
     * @param mapper          shared strict mapper
     */
    public CourierEventController(TrackingService trackingService, ParcelPathProperties props, JsonMapper mapper) {
        this.trackingService = trackingService;
        this.props = props;
        this.mapper = mapper;
    }

    /** Appends an event; answers 201 for a new event and 200 for an idempotent replay. */
    @PostMapping("/parcels/{id}/events")
    public ResponseEntity<AddEventResult> addEvent(
            @PathVariable("id") String id,
            @RequestHeader(value = "X-Courier-Token", required = false) String token,
            HttpServletRequest request) throws IOException {
        authorize(token);
        RequestValidation.parcelId(id);
        requireJson(request.getContentType());
        EventCommand command = parse(readBody(request));
        AddEventResult result = trackingService.addEvent(id, command);
        return ResponseEntity.status(result.replayed() ? 200 : 201)
                .contentType(MediaType.APPLICATION_JSON)
                .body(result);
    }

    /** 503 when no token is configured, 401 when missing or different; the comparison takes the same time for any content. */
    private void authorize(String presented) {
        String expected = props.courierToken();
        if (expected == null || expected.isEmpty()) {
            throw new ParcelPathException(503, "courier_updates_disabled", "courier updates are not enabled on this server");
        }
        boolean ok = presented != null
                && MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), presented.getBytes(StandardCharsets.UTF_8));
        if (!ok) {
            throw new ParcelPathException(401, "unauthorized", "a valid X-Courier-Token header is required");
        }
    }

    /** Content-Type must be application/json; a charset parameter is allowed but only UTF-8. */
    private static void requireJson(String contentType) {
        if (contentType == null) {
            throw unsupportedMedia();
        }
        MediaType type;
        try {
            type = MediaType.parseMediaType(contentType);
        } catch (InvalidMediaTypeException e) {
            throw unsupportedMedia();
        }
        if (!MediaType.APPLICATION_JSON.equalsTypeAndSubtype(type)) {
            throw unsupportedMedia();
        }
        if (type.getCharset() != null && !StandardCharsets.UTF_8.equals(type.getCharset())) {
            throw unsupportedMedia();
        }
    }

    private static ParcelPathException unsupportedMedia() {
        return new ParcelPathException(415, "unsupported_media_type", "Content-Type must be application/json");
    }

    /** Reads at most the contract limit (+1 byte to detect a lying Content-Length) and decodes strict UTF-8. */
    private static String readBody(HttpServletRequest request) throws IOException {
        byte[] bytes;
        try (InputStream in = request.getInputStream()) {
            bytes = in.readNBytes(Limits.MAX_BODY_BYTES + 1);
        }
        if (bytes.length > Limits.MAX_BODY_BYTES) {
            throw new ParcelPathException(413, "payload_too_large", "the request body must not exceed " + Limits.MAX_BODY_BYTES + " bytes");
        }
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException e) {
            throw malformed();
        }
    }

    /** Syntax errors are malformed_json; a wrong shape or type is invalid_request. */
    private EventCommand parse(String text) {
        JsonNode root;
        try {
            root = mapper.readTree(text);
        } catch (JacksonException e) {
            throw malformed(); // the parser message may quote the body, so it is never returned or logged
        }
        if (root == null || root.isMissingNode()) {
            throw malformed();
        }
        if (!root.isObject()) {
            throw invalid("the request body must be a JSON object");
        }
        for (String name : root.propertyNames()) {
            if (!KNOWN_FIELDS.contains(name)) {
                throw invalid("the request body contains an unknown property");
            }
        }
        String eventId = requiredString(root, "eventId");
        String status = requiredString(root, "status");
        String location = requiredString(root, "location");
        String note = null;
        JsonNode noteNode = root.get("note");
        if (noteNode != null && !noteNode.isNull()) {
            if (!noteNode.isString()) {
                throw invalid("note must be a string or null");
            }
            note = noteNode.stringValue();
        }
        return new EventCommand(eventId, status, location, note);
    }

    private static String requiredString(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isString()) {
            throw invalid(field + " is required and must be a string");
        }
        return node.stringValue();
    }

    private static ParcelPathException malformed() {
        return new ParcelPathException(400, "malformed_json", "the request body is not valid JSON");
    }

    private static ParcelPathException invalid(String message) {
        return new ParcelPathException(400, "invalid_request", message);
    }
}
`````

## `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/EtaController.java`

`````java
package com.senior.parcelpath.mvc.api;

import java.util.concurrent.CompletableFuture;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.parcelpath.core.api.EtaView;
import com.senior.parcelpath.core.api.RequestValidation;
import com.senior.parcelpath.core.deadline.DeadlineBudget;
import com.senior.parcelpath.core.service.TrackingService;
import com.senior.parcelpath.mvc.config.ParcelPathProperties;
import com.senior.parcelpath.mvc.courier.CourierClient;

import jakarta.servlet.http.HttpServletRequest;

/**
 * {@code GET /api/v1/parcels/{id}/eta}: the one endpoint that depends on a slow downstream (the courier planner).
 *
 * <p>Budget (brief 3.4): the client's {@code X-Deadline-Ms} (default and maximum from the properties) starts counting when this
 * handler starts. The courier call gets {@code max(1, remaining - reserve)} ms and the handler thread waits only slightly
 * longer, so the answer is 504 {@code deadline_exceeded} shortly after the budget, never after the courier's own latency. The
 * handler thread blocks while it waits: on platform threads that occupies a Tomcat worker, on virtual threads it does not
 * (that is the comparison of scenario S04-10). A client disconnect is NOT propagated to the courier call here (known defect 7,
 * intentionally shown): the thread waits until the courier answers or the budget ends.
 *
 * <p>Lab baseline: with {@code parcelpath.lab.unbounded-courier=true} the courier call has no timeout and the wait has no limit.
 */
@RestController
@RequestMapping("/api/v1")
public class EtaController {

    private final TrackingService trackingService;
    private final CourierClient courier;
    private final ParcelPathProperties props;

    /**
     * Creates the controller.
     *
     * @param trackingService the in-memory tracking service
     * @param courier         the courier client
     * @param props           deadline defaults
     */
    public EtaController(TrackingService trackingService, CourierClient courier, ParcelPathProperties props) {
        this.trackingService = trackingService;
        this.courier = courier;
        this.props = props;
    }

    /** Answers the estimated minutes until delivery, as planned by the courier. */
    @GetMapping("/parcels/{id}/eta")
    public ResponseEntity<EtaView> eta(
            @PathVariable("id") String id,
            @RequestHeader(value = "X-Deadline-Ms", required = false) String deadlineHeader,
            HttpServletRequest request) {
        RequestValidation.parcelId(id);
        long ms = RequestValidation.deadlineMs(deadlineHeader, props.deadline().defaultMs(), props.deadline().maxMs());
        DeadlineBudget budget = DeadlineBudget.ofMillis(ms);
        String courierId = trackingService.courierFor(id); // 404 and 409 before any courier traffic
        CompletableFuture<EtaView> future = courier.etaAsync(courierId, id, budget, RequestIdFilter.of(request));
        EtaView view = courier.awaitEta(future, budget.courierTimeoutMs(courier.reserveMs()));
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.APPLICATION_JSON)
                .body(view);
    }
}
`````

## `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/LabController.java`

`````java
package com.senior.parcelpath.mvc.api;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.parcelpath.core.api.ParcelPathException;
import com.senior.parcelpath.core.service.TrackingService;
import com.senior.parcelpath.mvc.config.ParcelPathProperties;
import com.senior.parcelpath.mvc.config.RuntimeInfo;
import com.senior.parcelpath.mvc.stats.ServiceStats;

import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Lab endpoints, present only with {@code parcelpath.lab.enabled=true}: counters, reset and effective settings. Loopback only
 * and without a token (ADR-013, known defect 13); never enable them outside a lab. The requests are not counted by the stats
 * filter (it only watches {@code /api/v1/**}), so reading the stats does not change them. The effective settings never include
 * the courier token or the keystore password.
 */
@RestController
@RequestMapping("/lab")
@ConditionalOnProperty(name = "parcelpath.lab.enabled", havingValue = "true")
public class LabController {

    private final ServiceStats stats;
    private final TrackingService trackingService;
    private final RuntimeInfo runtime;
    private final ParcelPathProperties props;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param stats           the counters
     * @param trackingService the in-memory service whose fixture {@code POST /lab/reset} re-creates
     * @param runtime         mode and bound ports
     * @param props           effective settings
     * @param mapper          shared mapper
     */
    public LabController(ServiceStats stats, TrackingService trackingService, RuntimeInfo runtime,
                         ParcelPathProperties props, JsonMapper mapper) {
        this.stats = stats;
        this.trackingService = trackingService;
        this.runtime = runtime;
        this.props = props;
        this.mapper = mapper;
    }

    /** {@code GET /lab/stats} as JSON, or {@code ?format=flat} as {@code path=value} lines. */
    @GetMapping("/stats")
    public ResponseEntity<String> stats(@RequestParam(value = "format", required = false) String format) {
        if (format == null || "json".equals(format)) {
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(stats.toJson(mapper));
        }
        if ("flat".equals(format)) {
            return ResponseEntity.ok().contentType(new MediaType("text", "plain", java.nio.charset.StandardCharsets.UTF_8))
                    .body(stats.toFlat());
        }
        throw new ParcelPathException(400, "invalid_request", "format must be flat or json");
    }

    /** {@code POST /lab/stats/reset}: clears counters, remote ports and thread sets. */
    @PostMapping("/stats/reset")
    public ResponseEntity<String> resetStats() {
        stats.reset();
        return json("{\"status\":\"reset\"}");
    }

    /** {@code POST /lab/reset}: re-creates the fixture (forgets courier events). */
    @PostMapping("/reset")
    public ResponseEntity<String> resetFixture() {
        trackingService.reset();
        return json("{\"status\":\"reset\",\"parcels\":" + trackingService.parcelCount() + ",\"events\":"
                + trackingService.eventCount() + "}");
    }

    /** {@code GET /lab/config}: the effective runtime settings (no secrets). */
    @GetMapping("/config")
    public ResponseEntity<String> config() {
        ObjectNode root = mapper.createObjectNode();
        ObjectNode rt = root.putObject("runtime");
        rt.put("mode", runtime.mode());
        rt.put("virtualThreads", runtime.virtualThreads());
        rt.put("tomcatMaxThreads", runtime.tomcatMaxThreads());
        ObjectNode ports = root.putObject("ports");
        ports.put("rest", runtime.restPort());
        ports.put("grpc", runtime.grpcPort());
        ports.put("tls", runtime.tlsPort());
        ObjectNode deadline = root.putObject("deadline");
        deadline.put("defaultMs", props.deadline().defaultMs());
        deadline.put("maxMs", props.deadline().maxMs());
        deadline.put("reserveMs", props.deadline().reserveMs());
        ObjectNode courier = root.putObject("courier");
        courier.put("baseUrl", props.courier().baseUrl());
        courier.put("connectTimeoutMs", props.courier().connectTimeoutMs());
        courier.put("unbounded", props.lab().unboundedCourier());
        courier.put("updatesEnabled", props.courierToken() != null && !props.courierToken().isEmpty());
        ObjectNode grpc = root.putObject("grpc");
        grpc.put("enabled", props.grpc().enabled());
        grpc.put("maxInboundMessageBytes", props.grpc().maxInboundMessageBytes());
        ObjectNode tls = root.putObject("tls");
        tls.put("enabled", props.tls().enabled());
        root.put("labEnabled", props.lab().enabled());
        return json(mapper.writeValueAsString(root));
    }

    private static ResponseEntity<String> json(String body) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(body);
    }
}
`````

## `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/LabDisabledController.java`

`````java
package com.senior.parcelpath.mvc.api;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.parcelpath.core.api.ParcelPathException;

/**
 * Answers every {@code /lab/**} request with 404 {@code not_found} while lab mode is off. Without it the static resource
 * handler (mapped to {@code /**}) would answer a POST with 405 instead of 404, revealing that the path family is special.
 * Exists only when {@code parcelpath.lab.enabled} is false or absent, so it never competes with the real {@code LabController}.
 */
@RestController
@ConditionalOnProperty(name = "parcelpath.lab.enabled", havingValue = "false", matchIfMissing = true)
public class LabDisabledController {

    /** Handles all HTTP methods (no {@code method} restriction on the mapping). */
    @RequestMapping("/lab/**")
    public void notFound() {
        throw new ParcelPathException(404, "not_found", "not found");
    }
}
`````

## `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/RequestIdFilter.java`

`````java
package com.senior.parcelpath.mvc.api;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * First filter of the chain: gives every response an {@code X-Request-Id}. An incoming id of 1-64 characters from
 * {@code [A-Za-z0-9_-]} is echoed; anything else (too long, odd characters that could forge log lines) is replaced by a fresh
 * UUID. The id is also stored as a request attribute so controllers and the exception handler can log and forward it.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RequestIdFilter extends OncePerRequestFilter {

    /** Request attribute holding the effective request id. */
    public static final String ATTRIBUTE = "parcelpath.requestId";

    /** Name of the request and response header. */
    public static final String HEADER = "X-Request-Id";

    private static final Pattern ID = Pattern.compile("[A-Za-z0-9_-]{1,64}");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String presented = request.getHeader(HEADER);
        String requestId = presented != null && ID.matcher(presented).matches() ? presented : UUID.randomUUID().toString();
        request.setAttribute(ATTRIBUTE, requestId);
        response.setHeader(HEADER, requestId);
        chain.doFilter(request, response);
    }

    /**
     * Reads the effective request id of a request, or a fresh UUID when the filter did not run.
     *
     * @param request the current request
     * @return a header-safe request id
     */
    public static String of(HttpServletRequest request) {
        Object value = request.getAttribute(ATTRIBUTE);
        return value instanceof String s ? s : UUID.randomUUID().toString();
    }
}
`````

## `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/RequestStatsFilter.java`

`````java
package com.senior.parcelpath.mvc.api;

import java.io.IOException;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.senior.parcelpath.mvc.stats.ServiceStats;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Feeds {@link ServiceStats} with the tracking traffic: only {@code /api/v1/**} is counted ({@code /lab/**} and
 * {@code /actuator/**} are not, so observing the service does not disturb the numbers). It runs after the request-id filter and
 * before the body-limit filter, so 411 and 413 rejections are counted too. It records the in-flight gauge, the status after the
 * response, the client's remote port (a proxy for the number of connections, known defect 8) and the handler thread.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class RequestStatsFilter extends OncePerRequestFilter {

    private final ServiceStats stats;

    /**
     * Creates the filter.
     *
     * @param stats the shared counters
     */
    public RequestStatsFilter(ServiceStats stats) {
        this.stats = stats;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/v1/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        stats.requestStarted(request.getRemotePort());
        int status = 500; // stays 500 when the chain throws
        try {
            chain.doFilter(request, response);
            status = response.getStatus();
        } finally {
            stats.requestFinished(status);
        }
    }
}
`````

## `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/TrackingController.java`

`````java
package com.senior.parcelpath.mvc.api;

import java.util.Optional;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.parcelpath.core.api.HistoryPage;
import com.senior.parcelpath.core.api.ParcelPage;
import com.senior.parcelpath.core.api.RequestValidation;
import com.senior.parcelpath.core.api.TrackingView;
import com.senior.parcelpath.core.domain.ParcelStatus;
import com.senior.parcelpath.core.service.TrackingService;

/**
 * Read endpoints: tracking, history (keyset pagination by cursor) and the parcel list. All validation rules live in the core
 * ({@link RequestValidation}, {@link TrackingService}); this class only maps HTTP to them. Query parameters are taken as raw
 * strings on purpose, so a bad value is reported by the core with the contract error code instead of by a framework type
 * mismatch. Responses carry {@code Cache-Control: no-store} because tracking data changes.
 */
@RestController
@RequestMapping("/api/v1")
public class TrackingController {

    private final TrackingService trackingService;

    /**
     * Creates the controller.
     *
     * @param trackingService the in-memory tracking service
     */
    public TrackingController(TrackingService trackingService) {
        this.trackingService = trackingService;
    }

    /** {@code GET /api/v1/parcels/{id}/tracking}. */
    @GetMapping("/parcels/{id}/tracking")
    public ResponseEntity<TrackingView> tracking(@PathVariable("id") String id) {
        RequestValidation.parcelId(id);
        return json(trackingService.tracking(id));
    }

    /** {@code GET /api/v1/parcels/{id}/history?limit=&cursor=}. */
    @GetMapping("/parcels/{id}/history")
    public ResponseEntity<HistoryPage> history(@PathVariable("id") String id,
                                               @RequestParam(value = "limit", required = false) String limit,
                                               @RequestParam(value = "cursor", required = false) String cursor) {
        RequestValidation.parcelId(id);
        int effectiveLimit = RequestValidation.limit(limit);
        return json(trackingService.history(id, effectiveLimit, cursor));
    }

    /** {@code GET /api/v1/parcels?status=&limit=&cursor=}. */
    @GetMapping("/parcels")
    public ResponseEntity<ParcelPage> list(@RequestParam(value = "status", required = false) String status,
                                           @RequestParam(value = "limit", required = false) String limit,
                                           @RequestParam(value = "cursor", required = false) String cursor) {
        Optional<ParcelStatus> filter = RequestValidation.statusFilter(status);
        int effectiveLimit = RequestValidation.limit(limit);
        return json(trackingService.list(filter, effectiveLimit, cursor));
    }

    private static <T> ResponseEntity<T> json(T body) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body);
    }
}
`````

## `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/config/GrpcServerLifecycle.java`

`````java
package com.senior.parcelpath.mvc.config;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import com.senior.parcelpath.mvc.grpc.ParcelTrackingGrpcService;

import io.grpc.Server;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;

/**
 * Starts and stops the grpc-java server (plaintext, 127.0.0.1) together with the Spring context.
 *
 * <p>Threading decision (brief 3.5): when the runtime mode is {@code mvc-virtual} the handlers run on a
 * virtual-thread-per-task executor owned by this class, so a blocking {@code GetEta} costs no platform thread; in
 * {@code mvc-platform} mode grpc's own default executor (an unbounded cached pool of platform threads) is used, which keeps the
 * comparison honest: a fixed pool would add a capacity limit that Tomcat's pool does not have in the same shape.
 *
 * <p>The phase is just below the embedded web server's, so gRPC starts shortly before Tomcat accepts requests and stops after
 * Tomcat has stopped. Shutdown is graceful for two seconds, then forced.
 */
@Component
public class GrpcServerLifecycle implements SmartLifecycle {

    private static final Logger LOG = LoggerFactory.getLogger(GrpcServerLifecycle.class);
    private static final long GRACE_SECONDS = 2;

    private final ParcelPathProperties props;
    private final RuntimeInfo runtimeInfo;
    private final ParcelTrackingGrpcService service;
    private Server server;
    private ExecutorService virtualExecutor;
    private volatile boolean running;

    /**
     * Creates the lifecycle.
     *
     * @param props       gRPC settings
     * @param runtimeInfo receives the bound port and tells the thread mode
     * @param service     the one gRPC service implementation
     */
    public GrpcServerLifecycle(ParcelPathProperties props, RuntimeInfo runtimeInfo, ParcelTrackingGrpcService service) {
        this.props = props;
        this.runtimeInfo = runtimeInfo;
        this.service = service;
    }

    @Override
    public synchronized void start() {
        if (running) {
            return;
        }
        if (!props.grpc().enabled()) {
            LOG.info("gRPC server disabled (parcelpath.grpc.enabled=false)");
            runtimeInfo.setGrpcPort(-1);
            return;
        }
        // 127.0.0.1 only: the plaintext lab endpoint must not be reachable from the network.
        NettyServerBuilder builder = NettyServerBuilder.forAddress(new InetSocketAddress("127.0.0.1", props.grpc().port()))
                .maxInboundMessageSize(props.grpc().maxInboundMessageBytes())
                .addService(service);
        if (runtimeInfo.virtualThreads()) {
            virtualExecutor = Executors.newVirtualThreadPerTaskExecutor();
            builder.executor(virtualExecutor);
        }
        try {
            server = builder.build().start();
        } catch (IOException e) {
            closeExecutor();
            throw new IllegalStateException("gRPC server could not bind 127.0.0.1:" + props.grpc().port() + ": "
                    + e.getMessage(), e);
        }
        runtimeInfo.setGrpcPort(server.getPort());
        running = true;
        LOG.info("gRPC server listening on 127.0.0.1:{} (handlers on {})", server.getPort(),
                runtimeInfo.virtualThreads() ? "virtual threads" : "grpc default executor");
    }

    @Override
    public synchronized void stop() {
        if (server == null) {
            running = false;
            return;
        }
        server.shutdown();
        try {
            if (!server.awaitTermination(GRACE_SECONDS, TimeUnit.SECONDS)) {
                server.shutdownNow();
                server.awaitTermination(GRACE_SECONDS, TimeUnit.SECONDS);
            }
        } catch (InterruptedException e) {
            server.shutdownNow();
            Thread.currentThread().interrupt();
        }
        closeExecutor();
        server = null;
        running = false;
    }

    private void closeExecutor() {
        if (virtualExecutor != null) {
            virtualExecutor.shutdownNow();
            virtualExecutor = null;
        }
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public int getPhase() {
        return Integer.MAX_VALUE - 10;
    }
}
`````

## `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/config/ParcelPathProperties.java`

`````java
package com.senior.parcelpath.mvc.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed view of the {@code parcelpath.*} properties (brief 3.8). Defaults live in {@code application.properties}; the nested
 * records only describe the shape. Cross-field rules (lab-only options, TLS keystore, deadline ordering, port ranges) are
 * enforced by {@link StartupChecks}. Registered by {@code @ConfigurationPropertiesScan} on the application class.
 *
 * @param grpc         gRPC server settings
 * @param tls          optional TLS connector settings
 * @param courier      courier simulator client settings
 * @param deadline     request deadline budget settings
 * @param lab          lab switch and lab-only options
 * @param courierToken shared secret for courier event posts (empty means courier updates are disabled); never logged
 */
@ConfigurationProperties("parcelpath")
public record ParcelPathProperties(Grpc grpc, Tls tls, Courier courier, Deadline deadline, Lab lab, String courierToken) {

    /**
     * gRPC server settings.
     *
     * @param enabled               false skips the gRPC server entirely
     * @param port                  listen port on 127.0.0.1 (0 picks a free port, used by tests)
     * @param maxInboundMessageBytes largest accepted inbound message; bigger ones fail with RESOURCE_EXHAUSTED
     */
    public record Grpc(boolean enabled, int port, int maxInboundMessageBytes) {
    }

    /**
     * Local TLS connector settings. The keystore password only comes from the environment.
     *
     * @param enabled          true adds the extra TLS connector
     * @param port             listen port on 127.0.0.1 (0 picks a free port)
     * @param keystorePath     PKCS12 keystore file
     * @param keystorePassword keystore password (never printed)
     * @param keyAlias         alias of the key entry inside the keystore
     */
    public record Tls(boolean enabled, int port, String keystorePath, String keystorePassword, String keyAlias) {

        /** Masks the password so that logging the whole properties object can never leak it. */
        @Override
        public String toString() {
            return "Tls[enabled=" + enabled + ", port=" + port + ", keystorePath=" + keystorePath
                    + ", keystorePassword=***, keyAlias=" + keyAlias + "]";
        }
    }

    /**
     * Courier client settings.
     *
     * @param baseUrl          base URL of the courier simulator, for example {@code http://127.0.0.1:20405}
     * @param connectTimeoutMs TCP connect timeout of the shared HTTP client
     */
    public record Courier(String baseUrl, int connectTimeoutMs) {
    }

    /**
     * Deadline budget (brief 3.4).
     *
     * @param defaultMs budget when the client sends no {@code X-Deadline-Ms}
     * @param maxMs     largest accepted budget
     * @param reserveMs time kept back for answering after the courier call ends
     */
    public record Deadline(long defaultMs, long maxMs, long reserveMs) {
    }

    /**
     * Lab-only switches.
     *
     * @param enabled          true exposes {@code /lab/**} and allows the lab-only options
     * @param unboundedCourier true makes the ETA call wait without any timeout (flawed baseline, needs {@code enabled})
     */
    public record Lab(boolean enabled, boolean unboundedCourier) {
    }

    /** Masks the courier token so that logging the whole properties object can never leak it. */
    @Override
    public String toString() {
        return "ParcelPathProperties[grpc=" + grpc + ", tls=" + tls + ", courier=" + courier + ", deadline=" + deadline
                + ", lab=" + lab + ", courierToken=***]";
    }
}
`````

## `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/config/RuntimeInfo.java`

`````java
package com.senior.parcelpath.mvc.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.server.context.WebServerInitializedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Facts about the running tracking-mvc process: the runtime mode and the ports that were actually bound. The REST port is filled
 * by a listener on the web server start; the gRPC and TLS ports are filled by {@code GrpcServerLifecycle} and
 * {@code TlsConnectorConfig}. Tests autowire this bean to find the ephemeral ports (property value 0).
 */
@Component
public class RuntimeInfo {

    private final boolean virtualThreads;
    private final int tomcatMaxThreads;
    private volatile int restPort = -1;
    private volatile int grpcPort = -1;
    private volatile int tlsPort = -1;

    /**
     * Creates the bean.
     *
     * @param virtualThreads   value of {@code spring.threads.virtual.enabled}
     * @param tomcatMaxThreads value of {@code server.tomcat.threads.max} (only used by platform threads, still reported)
     */
    public RuntimeInfo(@Value("${spring.threads.virtual.enabled:false}") boolean virtualThreads,
                       @Value("${server.tomcat.threads.max:200}") int tomcatMaxThreads) {
        this.virtualThreads = virtualThreads;
        this.tomcatMaxThreads = tomcatMaxThreads;
    }

    /** Runtime mode name: {@code mvc-virtual} or {@code mvc-platform}. */
    public String mode() {
        return virtualThreads ? "mvc-virtual" : "mvc-platform";
    }

    /** True when Tomcat (and the gRPC executor) use virtual threads. */
    public boolean virtualThreads() {
        return virtualThreads;
    }

    /** Configured Tomcat maximum worker threads (never null in the MVC runtime). */
    public Integer tomcatMaxThreads() {
        return tomcatMaxThreads;
    }

    /** Bound REST port, or -1 before the web server started. */
    public int restPort() {
        return restPort;
    }

    /** Bound gRPC port, or -1 when gRPC is disabled (or not started yet). */
    public int grpcPort() {
        return grpcPort;
    }

    /** Bound port of the TLS connector, or -1 when TLS is disabled (or not started yet). */
    public int tlsPort() {
        return tlsPort;
    }

    /** Records the bound gRPC port. */
    public void setGrpcPort(int port) {
        this.grpcPort = port;
    }

    /** Records the bound TLS connector port. */
    public void setTlsPort(int port) {
        this.tlsPort = port;
    }

    /** Records the bound REST port once the embedded web server is up (the first connector is the REST one). */
    @EventListener
    public void onWebServerInitialized(WebServerInitializedEvent event) {
        this.restPort = event.getWebServer().getPort();
    }
}
`````

## `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/config/ServiceBeans.java`

`````java
package com.senior.parcelpath.mvc.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.senior.parcelpath.core.service.TrackingService;

import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Shared beans: the clock, the in-memory tracking service (bean name {@code trackingService}, tests call {@code reset()} on it)
 * and the one JSON mapper used for every JSON text this runtime writes or parses.
 */
@Configuration(proxyBeanMethods = false)
public class ServiceBeans {

    /** UTC system clock handed to the tracking service. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /** The in-memory tracking service; constructing it seeds the 100-parcel fixture. */
    @Bean(name = "trackingService")
    public TrackingService trackingService(Clock clock) {
        return new TrackingService(clock);
    }

    /**
     * Strict, shared mapper (Jackson 3 mappers are immutable and thread safe).
     * <ul>
     *   <li>unknown properties and trailing tokens are rejected, duplicate keys are a syntax error (strict request reader, ADR-012);</li>
     *   <li>property order is the record component order (alphabetical sorting is switched off explicitly, so the JSON
     *       shape of the contract does not depend on a Jackson default);</li>
     *   <li>timestamps are Strings in every DTO, so no time module is needed.</li>
     * </ul>
     * Because this bean exists, Boot's own mapper auto-configuration backs off and this mapper also writes the REST responses.
     */
    @Bean
    public JsonMapper parcelPathJsonMapper() {
        return JsonMapper.builder()
                .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
                .build();
    }
}
`````

## `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/config/StartupChecks.java`

`````java
package com.senior.parcelpath.mvc.config;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Refuses to start with unsafe or inconsistent settings. Lab-only options never work by accident: the flawed unbounded courier
 * wait needs {@code parcelpath.lab.enabled=true}. Messages name the property, never a secret value.
 */
@Component
public class StartupChecks implements InitializingBean {

    private final ParcelPathProperties props;
    private final Environment environment;

    /**
     * Creates the check.
     *
     * @param props       bound {@code parcelpath.*} properties
     * @param environment used to read {@code server.port}
     */
    public StartupChecks(ParcelPathProperties props, Environment environment) {
        this.props = props;
        this.environment = environment;
    }

    @Override
    public void afterPropertiesSet() {
        validate();
    }

    /** Runs every rule; the first violation throws an {@link IllegalStateException}. */
    void validate() {
        require(props.grpc() != null && props.tls() != null && props.courier() != null && props.deadline() != null
                && props.lab() != null, "the parcelpath.* settings are incomplete (see application.properties)");

        // Lab-only options need lab mode.
        if (props.lab().unboundedCourier() && !props.lab().enabled()) {
            throw new IllegalStateException("parcelpath.lab.unbounded-courier=true is a lab-only option and requires parcelpath.lab.enabled=true");
        }

        // Ports.
        Integer serverPort = environment.getProperty("server.port", Integer.class);
        if (serverPort != null) {
            requirePort("server.port", serverPort);
        }
        requirePort("parcelpath.grpc.port", props.grpc().port());
        requirePort("parcelpath.tls.port", props.tls().port());
        require(props.grpc().maxInboundMessageBytes() > 0, "parcelpath.grpc.max-inbound-message-bytes must be positive");

        // TLS.
        if (props.tls().enabled()) {
            String path = props.tls().keystorePath();
            require(path != null && !path.isBlank(), "parcelpath.tls.enabled=true requires parcelpath.tls.keystore-path");
            String password = props.tls().keystorePassword();
            require(password != null && !password.isEmpty(),
                    "parcelpath.tls.enabled=true requires parcelpath.tls.keystore-password (environment PB_TLS_KEYSTORE_PASSWORD)");
            boolean exists;
            try {
                exists = Files.isRegularFile(Path.of(path));
            } catch (InvalidPathException e) {
                exists = false;
            }
            require(exists, "parcelpath.tls.keystore-path does not point to an existing file (run scripts/tls-setup.sh)");
            String alias = props.tls().keyAlias();
            require(alias != null && !alias.isBlank(), "parcelpath.tls.key-alias must not be empty");
        }

        // Courier client.
        String baseUrl = props.courier().baseUrl();
        require(baseUrl != null && !baseUrl.isBlank(), "parcelpath.courier.base-url must not be empty");
        try {
            URI uri = URI.create(baseUrl.strip());
            require(uri.getHost() != null && ("http".equals(uri.getScheme()) || "https".equals(uri.getScheme())),
                    "parcelpath.courier.base-url must be an http or https URL with a host");
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("parcelpath.courier.base-url is not a valid URL");
        }
        require(props.courier().connectTimeoutMs() > 0, "parcelpath.courier.connect-timeout-ms must be positive");

        // Deadlines: 1 <= reserve < default <= max.
        long def = props.deadline().defaultMs();
        long max = props.deadline().maxMs();
        long reserve = props.deadline().reserveMs();
        require(def >= 1, "parcelpath.deadline.default-ms must be at least 1");
        require(def <= max, "parcelpath.deadline.default-ms must not exceed parcelpath.deadline.max-ms");
        require(reserve >= 0 && reserve < def, "parcelpath.deadline.reserve-ms must be at least 0 and below parcelpath.deadline.default-ms");
    }

    private static void requirePort(String name, int port) {
        require(port >= 0 && port <= 65535, name + " must be in 0..65535");
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
`````

## `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/config/TlsConnectorConfig.java`

`````java
package com.senior.parcelpath.mvc.config;

import java.nio.file.Path;

import org.apache.catalina.connector.Connector;
import org.apache.coyote.http2.Http2Protocol;
import org.apache.tomcat.util.net.SSLHostConfig;
import org.apache.tomcat.util.net.SSLHostConfigCertificate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.boot.web.server.context.WebServerInitializedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Adds a second Tomcat connector for local TLS (brief 3.6) next to the cleartext connector: TLS 1.3 and 1.2 only, ALPN offering
 * {@code h2} and {@code http/1.1}, a PKCS12 keystore created by {@code scripts/tls-setup.sh}. It listens on 127.0.0.1 only and
 * serves exactly the same routes as the cleartext connector. Exists only when {@code parcelpath.tls.enabled=true}.
 *
 * <p>UNVERIFIED (check C-05): the programmatic additional connector, the Tomcat 11 {@code SSLHostConfig} /
 * {@code SSLHostConfigCertificate} calls and ALPN negotiation of {@code h2} through {@code Http2Protocol} were written against
 * the Tomcat 11 API but never executed. The keystore password only arrives through the environment and is never logged.
 */
@Component
@ConditionalOnProperty(prefix = "parcelpath.tls", name = "enabled", havingValue = "true")
public class TlsConnectorConfig implements WebServerFactoryCustomizer<TomcatServletWebServerFactory> {

    private final ParcelPathProperties props;
    private final RuntimeInfo runtimeInfo;
    private volatile Connector connector;

    /**
     * Creates the customizer.
     *
     * @param props       bound properties (the TLS block is validated by {@link StartupChecks})
     * @param runtimeInfo receives the bound TLS port after the start
     */
    public TlsConnectorConfig(ParcelPathProperties props, RuntimeInfo runtimeInfo) {
        this.props = props;
        this.runtimeInfo = runtimeInfo;
    }

    @Override
    public void customize(TomcatServletWebServerFactory factory) {
        ParcelPathProperties.Tls tls = props.tls();

        Connector tlsConnector = new Connector("org.apache.coyote.http11.Http11NioProtocol");
        tlsConnector.setPort(tls.port());
        // Loopback only: the self-signed lab certificate must never be reachable from the network.
        tlsConnector.setProperty("address", "127.0.0.1");
        tlsConnector.setScheme("https");
        tlsConnector.setSecure(true);
        tlsConnector.setProperty("SSLEnabled", "true");

        SSLHostConfig hostConfig = new SSLHostConfig();
        hostConfig.setHostName("_default_");
        // TLS 1.3 and 1.2 only: TLS 1.1 and older are refused during the handshake.
        hostConfig.setProtocols("TLSv1.3+TLSv1.2");

        SSLHostConfigCertificate certificate = new SSLHostConfigCertificate(hostConfig, SSLHostConfigCertificate.Type.RSA);
        // Absolute path: a relative path would be resolved against Tomcat's base directory, not the working directory.
        certificate.setCertificateKeystoreFile(Path.of(tls.keystorePath()).toAbsolutePath().toString());
        certificate.setCertificateKeystorePassword(tls.keystorePassword());
        certificate.setCertificateKeystoreType("PKCS12");
        certificate.setCertificateKeyAlias(tls.keyAlias());
        hostConfig.addCertificate(certificate);
        tlsConnector.addSslHostConfig(hostConfig);

        // UNVERIFIED (C-05): with the HTTP/2 upgrade protocol registered on a TLS connector, ALPN offers h2 before http/1.1.
        tlsConnector.addUpgradeProtocol(new Http2Protocol());

        this.connector = tlsConnector;
        factory.addAdditionalConnectors(tlsConnector);
    }

    /** After the web server started, publishes the port that was really bound (matters when the configured port is 0). */
    @EventListener
    public void onWebServerInitialized(WebServerInitializedEvent event) {
        Connector started = this.connector;
        if (started != null) {
            runtimeInfo.setTlsPort(started.getLocalPort());
        }
    }
}
`````

## `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/courier/CourierClient.java`

`````java
package com.senior.parcelpath.mvc.courier;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.springframework.beans.factory.DisposableBean;
import org.springframework.stereotype.Component;

import com.senior.parcelpath.core.api.EtaView;
import com.senior.parcelpath.core.api.ParcelPathException;
import com.senior.parcelpath.core.deadline.DeadlineBudget;
import com.senior.parcelpath.mvc.config.ParcelPathProperties;
import com.senior.parcelpath.mvc.stats.ServiceStats;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Calls the (slow) courier simulator with the JDK {@link HttpClient}: one shared instance, HTTP/1.1, a connect timeout from the
 * properties and a per-request timeout derived from the deadline budget.
 *
 * <p>Cancellation (C-09): {@link #etaAsync} returns a future of its own. Cancelling that future cancels the underlying
 * {@code sendAsync} future, which closes the exchange, so the courier simulator sees an aborted request. (A derived future
 * made with {@code thenApply} would NOT propagate a cancel upstream, which is why the result future is wired by hand.)
 *
 * <p>Counters: {@code courier.calls} when a call starts; {@code ok}, {@code timeouts} and {@code unavailable} by whichever side
 * completes the result first (so nothing is counted twice); {@code cancelled} by whoever cancels on purpose.
 */
@Component
public class CourierClient implements DisposableBean {

    /** Extra wait of the caller beyond the HTTP request timeout, so the client's own timeout normally fires first. */
    static final long SAFETY_MS = 25;

    private final HttpClient client;
    private final String baseUrl;
    private final boolean unbounded;
    private final long reserveMs;
    private final JsonMapper mapper;
    private final ServiceStats stats;

    /**
     * Creates the client.
     *
     * @param props  courier base URL, connect timeout, reserve and the unbounded lab flag
     * @param mapper shared mapper for parsing the courier answer
     * @param stats  counters
     */
    public CourierClient(ParcelPathProperties props, JsonMapper mapper, ServiceStats stats) {
        String url = props.courier().baseUrl().strip();
        this.baseUrl = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
        this.unbounded = props.lab().unboundedCourier();
        this.reserveMs = props.deadline().reserveMs();
        this.mapper = mapper;
        this.stats = stats;
        this.client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofMillis(props.courier().connectTimeoutMs()))
                .build();
    }

    /** True when the flawed lab baseline is on: no timeout, no deadline on the courier call. */
    public boolean unbounded() {
        return unbounded;
    }

    /** Reserve (ms) kept back from the budget for answering after the courier call. */
    public long reserveMs() {
        return reserveMs;
    }

    /** Same as {@link #etaAsync(String, String, DeadlineBudget, String)} with a freshly generated request id. */
    public CompletableFuture<EtaView> etaAsync(String courierId, String parcelId, DeadlineBudget budget) {
        return etaAsync(courierId, parcelId, budget, UUID.randomUUID().toString());
    }

    /**
     * Starts {@code GET {base}/courier/{courierId}/eta?parcel={parcelId}} and returns immediately.
     *
     * @param courierId courier id from the tracking service (validated there)
     * @param parcelId  validated parcel id
     * @param budget    deadline budget; the courier sees {@code X-Deadline-Ms: <remaining>} and the request times out after
     *                  {@code max(1, remaining - reserve)} ms (no timeout at all in the unbounded lab mode)
     * @param requestId request id forwarded as {@code X-Request-Id}
     * @return a future that completes with the ETA, or exceptionally with a {@link ParcelPathException} (504
     *         {@code deadline_exceeded} for a timeout, 502 {@code courier_unavailable} for everything else); cancelling it
     *         cancels the courier call
     */
    public CompletableFuture<EtaView> etaAsync(String courierId, String parcelId, DeadlineBudget budget, String requestId) {
        CompletableFuture<EtaView> result = new CompletableFuture<>();
        stats.courierCall();

        HttpRequest request;
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + "/courier/" + encode(courierId)
                            + "/eta?parcel=" + encode(parcelId)))
                    .GET()
                    .header("Accept", "application/json")
                    .header("X-Request-Id", requestId)
                    .header("X-Deadline-Ms", Long.toString(Math.max(1, budget.remainingMs())));
            if (!unbounded) {
                builder.timeout(Duration.ofMillis(budget.courierTimeoutMs(reserveMs)));
            }
            request = builder.build();
        } catch (RuntimeException e) {
            failUnavailable(result);
            return result;
        }

        CompletableFuture<HttpResponse<String>> exchange;
        try {
            exchange = client.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (RuntimeException e) {
            failUnavailable(result);
            return result;
        }

        // Cancel propagation: cancelling the result cancels the exchange (closes the connection to the courier).
        result.whenComplete((value, error) -> {
            if (result.isCancelled()) {
                exchange.cancel(true);
            }
        });

        exchange.whenComplete((response, error) -> {
            if (error != null) {
                Throwable cause = unwrap(error);
                if (cause instanceof CancellationException) {
                    result.cancel(false); // no counter: whoever cancelled has counted it
                } else if (cause instanceof HttpTimeoutException) {
                    if (result.completeExceptionally(timeoutException())) {
                        stats.courierTimeout();
                    }
                } else {
                    failUnavailable(result);
                }
                return;
            }
            if (response.statusCode() != 200) {
                failUnavailable(result);
                return;
            }
            try {
                EtaView view = parse(response.body(), courierId, parcelId);
                if (result.complete(view)) {
                    stats.courierOk();
                }
            } catch (RuntimeException e) { // JacksonException is unchecked; a bad shape is reported the same way
                failUnavailable(result);
            }
        });
        return result;
    }

    /**
     * Waits for an ETA future on the calling (blocking) thread and maps every outcome to a {@link ParcelPathException}.
     * The wait is bounded by {@code courierTimeoutMs + 25 ms} (the client's own request timeout normally fires first), or
     * unbounded in the flawed lab baseline.
     *
     * @param future           the future from {@link #etaAsync}
     * @param courierTimeoutMs the courier timeout of the budget ({@code budget.courierTimeoutMs(reserve)})
     * @return the ETA
     * @throws ParcelPathException  504 {@code deadline_exceeded} or 502 {@code courier_unavailable}
     * @throws CancellationException when the future was cancelled by somebody else (the gRPC call context)
     */
    public EtaView awaitEta(CompletableFuture<EtaView> future, long courierTimeoutMs) {
        try {
            return unbounded ? future.get() : future.get(courierTimeoutMs + SAFETY_MS, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            stats.courierTimeout();
            throw timeoutException();
        } catch (ExecutionException e) {
            throw toApiException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); // restore the flag; the caller is shutting down or was interrupted
            future.cancel(true);
            throw timeoutException();
        }
    }

    /**
     * Maps a failure from the courier future (possibly wrapped in {@link ExecutionException} or {@link CompletionException})
     * to the API exception: a {@link ParcelPathException} is kept, {@link HttpTimeoutException} is 504, everything else
     * (refused or reset connection, bad status, bad JSON) is 502.
     *
     * @param error the failure
     * @return the exception to throw
     */
    public static ParcelPathException toApiException(Throwable error) {
        Throwable cause = unwrap(error);
        if (cause instanceof ParcelPathException p) {
            return p;
        }
        if (cause instanceof HttpTimeoutException) {
            return timeoutException();
        }
        return unavailableException();
    }

    @Override
    public void destroy() {
        client.shutdownNow();
    }

    private void failUnavailable(CompletableFuture<EtaView> result) {
        if (result.completeExceptionally(unavailableException())) {
            stats.courierUnavailable();
        }
    }

    /** Strict shape check: courierId and parcelId strings that match the request, etaMinutes a non-negative int. */
    private EtaView parse(String body, String courierId, String parcelId) {
        JsonNode root = mapper.readTree(body);
        if (root == null || !root.isObject()) {
            throw new IllegalArgumentException("not an object");
        }
        JsonNode eta = root.get("etaMinutes");
        JsonNode courier = root.get("courierId");
        JsonNode parcel = root.get("parcelId");
        if (eta == null || !eta.isIntegralNumber() || !eta.canConvertToInt() || eta.intValue() < 0
                || courier == null || !courier.isString() || !courierId.equals(courier.stringValue())
                || parcel == null || !parcel.isString() || !parcelId.equals(parcel.stringValue())) {
            throw new IllegalArgumentException("unexpected shape");
        }
        return new EtaView(parcelId, courierId, eta.intValue(), "courier");
    }

    private static Throwable unwrap(Throwable t) {
        Throwable cur = t;
        int depth = 0;
        while ((cur instanceof CompletionException || cur instanceof ExecutionException) && cur.getCause() != null
                && depth++ < 16) {
            cur = cur.getCause();
        }
        return cur;
    }

    private static ParcelPathException timeoutException() {
        return new ParcelPathException(504, "deadline_exceeded", "the courier did not answer within the deadline");
    }

    private static ParcelPathException unavailableException() {
        return new ParcelPathException(502, "courier_unavailable", "the courier service is unavailable");
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
`````

## `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/grpc/GrpcErrors.java`

`````java
package com.senior.parcelpath.mvc.grpc;

import com.senior.parcelpath.core.api.ParcelPathException;

import io.grpc.Metadata;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;

/**
 * Maps the REST error model to gRPC (brief 3.2): the REST code decides the status ({@code invalid_*} is INVALID_ARGUMENT,
 * {@code parcel_not_found} NOT_FOUND, {@code already_delivered} FAILED_PRECONDITION, {@code deadline_exceeded}
 * DEADLINE_EXCEEDED, {@code courier_unavailable} UNAVAILABLE, {@code internal_error} INTERNAL) and the REST code string
 * itself travels in the trailer {@code error-code}, so a client can tell {@code invalid_cursor} from {@code invalid_limit}.
 */
public final class GrpcErrors {

    /** Trailer key carrying the REST error code. */
    public static final Metadata.Key<String> ERROR_CODE =
            Metadata.Key.of("error-code", Metadata.ASCII_STRING_MARSHALLER);

    private GrpcErrors() {
    }

    /**
     * Status code for a REST error: by code first, by HTTP status as fallback for codes this class does not know.
     *
     * @param e the REST-level error
     * @return the gRPC status code
     */
    public static Status.Code codeOf(ParcelPathException e) {
        String code = e.code();
        if (code.startsWith("invalid_")) {
            return Status.Code.INVALID_ARGUMENT;
        }
        switch (code) {
            case "parcel_not_found", "not_found":
                return Status.Code.NOT_FOUND;
            case "already_delivered":
                return Status.Code.FAILED_PRECONDITION;
            case "deadline_exceeded":
                return Status.Code.DEADLINE_EXCEEDED;
            case "courier_unavailable":
                return Status.Code.UNAVAILABLE;
            case "internal_error":
                return Status.Code.INTERNAL;
            default:
                break;
        }
        return switch (e.httpStatus()) {
            case 400 -> Status.Code.INVALID_ARGUMENT;
            case 401 -> Status.Code.UNAUTHENTICATED;
            case 404 -> Status.Code.NOT_FOUND;
            case 409 -> Status.Code.FAILED_PRECONDITION;
            case 502, 503 -> Status.Code.UNAVAILABLE;
            case 504 -> Status.Code.DEADLINE_EXCEEDED;
            default -> Status.Code.INTERNAL;
        };
    }

    /**
     * Converts a REST-level error into the exception to hand to {@code StreamObserver.onError}.
     *
     * @param e the REST-level error
     * @return a status exception with the description and the {@code error-code} trailer
     */
    public static StatusRuntimeException toException(ParcelPathException e) {
        Metadata trailers = new Metadata();
        trailers.put(ERROR_CODE, e.code());
        return codeOf(e).toStatus().withDescription(e.getMessage()).asRuntimeException(trailers);
    }

    /**
     * The generic answer for an unexpected failure: no internals in the description.
     *
     * @return an INTERNAL status exception with {@code error-code=internal_error}
     */
    public static StatusRuntimeException internal() {
        Metadata trailers = new Metadata();
        trailers.put(ERROR_CODE, "internal_error");
        return Status.INTERNAL.withDescription("unexpected server error").asRuntimeException(trailers);
    }
}
`````

## `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/grpc/GrpcMapper.java`

`````java
package com.senior.parcelpath.mvc.grpc;

import com.senior.parcelpath.core.api.EtaView;
import com.senior.parcelpath.core.api.EventView;
import com.senior.parcelpath.core.api.HistoryPage;
import com.senior.parcelpath.core.api.TrackingView;
import com.senior.parcelpath.grpc.v1.EtaReply;
import com.senior.parcelpath.grpc.v1.HistoryReply;
import com.senior.parcelpath.grpc.v1.ParcelStatus;
import com.senior.parcelpath.grpc.v1.TrackingEvent;
import com.senior.parcelpath.grpc.v1.TrackingReply;

/**
 * Converts the core DTOs (the REST view) to protobuf messages, following the same-result rule of brief 3.2: the status string
 * becomes the enum, an absent value (null) becomes the empty string, and every value is otherwise copied unchanged.
 * Protobuf builders reject null, so every string goes through {@link #nz(String)}.
 */
final class GrpcMapper {

    private GrpcMapper() {
    }

    static TrackingReply toProto(TrackingView v) {
        TrackingReply.Builder b = TrackingReply.newBuilder()
                .setParcelId(nz(v.parcelId()))
                .setStatus(toStatus(v.status()))
                .setOrigin(nz(v.origin()))
                .setDestination(nz(v.destination()))
                .setWeightGrams(v.weightGrams())
                .setEventCount(v.eventCount())
                .setCourierId(nz(v.courierId()))
                .setEstimatedDelivery(nz(v.estimatedDelivery()));
        if (v.lastEvent() != null) {
            b.setLastEvent(toProto(v.lastEvent()));
        }
        return b.build();
    }

    static HistoryReply toProto(HistoryPage page) {
        HistoryReply.Builder b = HistoryReply.newBuilder()
                .setParcelId(nz(page.parcelId()))
                .setNextCursor(nz(page.nextCursor()))
                .setLimit(page.limit());
        for (EventView e : page.items()) {
            b.addItems(toProto(e));
        }
        return b.build();
    }

    static EtaReply toProto(EtaView v) {
        return EtaReply.newBuilder()
                .setParcelId(nz(v.parcelId()))
                .setCourierId(nz(v.courierId()))
                .setEtaMinutes(v.etaMinutes())
                .setSource(nz(v.source()))
                .build();
    }

    static TrackingEvent toProto(EventView e) {
        return TrackingEvent.newBuilder()
                .setSeq(e.seq())
                .setStatus(toStatus(e.status()))
                .setLocation(nz(e.location()))
                .setNote(nz(e.note()))
                .setOccurredAt(nz(e.occurredAt()))
                .build();
    }

    /** REST status string to the proto enum; an unknown or null string is UNSPECIFIED (never happens for core data). */
    static ParcelStatus toStatus(String status) {
        if (status == null) {
            return ParcelStatus.PARCEL_STATUS_UNSPECIFIED;
        }
        return switch (status) {
            case "CREATED" -> ParcelStatus.PARCEL_STATUS_CREATED;
            case "IN_TRANSIT" -> ParcelStatus.PARCEL_STATUS_IN_TRANSIT;
            case "DELIVERED" -> ParcelStatus.PARCEL_STATUS_DELIVERED;
            default -> ParcelStatus.PARCEL_STATUS_UNSPECIFIED;
        };
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
`````

## `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/grpc/ParcelTrackingGrpcService.java`

`````java
package com.senior.parcelpath.mvc.grpc;

import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.senior.parcelpath.core.api.EtaView;
import com.senior.parcelpath.core.api.Limits;
import com.senior.parcelpath.core.api.ParcelPathException;
import com.senior.parcelpath.core.api.RequestValidation;
import com.senior.parcelpath.core.deadline.DeadlineBudget;
import com.senior.parcelpath.core.service.TrackingService;
import com.senior.parcelpath.grpc.v1.EtaReply;
import com.senior.parcelpath.grpc.v1.EtaRequest;
import com.senior.parcelpath.grpc.v1.HistoryReply;
import com.senior.parcelpath.grpc.v1.HistoryRequest;
import com.senior.parcelpath.grpc.v1.ParcelTrackingGrpc;
import com.senior.parcelpath.grpc.v1.TrackingReply;
import com.senior.parcelpath.grpc.v1.TrackingRequest;
import com.senior.parcelpath.mvc.config.ParcelPathProperties;
import com.senior.parcelpath.mvc.courier.CourierClient;
import com.senior.parcelpath.mvc.stats.ServiceStats;

import io.grpc.Context;
import io.grpc.Deadline;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;

/**
 * The gRPC face of the tracking service (brief 3.2). It reuses the same core rules, so {@code GetTracking} and
 * {@code ListHistory} return the same values as REST (see {@link GrpcMapper}) and errors map through {@link GrpcErrors}.
 *
 * <p>{@code GetEta} honours the client's deadline and cancellation (brief 3.4 and 3.5, C-10): the budget is the remaining
 * time of the call's {@link Context} deadline (at least 1 ms, at most the configured maximum), or the configured default when
 * the client set none. A listener on the call context cancels the in-flight courier future when the client cancels or the
 * deadline passes; the courier simulator then sees an aborted request. The handler thread blocks while it waits, like the REST
 * handler (platform thread in {@code mvc-platform}, virtual thread in {@code mvc-virtual}).
 */
@Component
public class ParcelTrackingGrpcService extends ParcelTrackingGrpc.ParcelTrackingImplBase {

    private static final Logger LOG = LoggerFactory.getLogger(ParcelTrackingGrpcService.class);

    /** Runs the cancellation listener on the thread that cancels the context; it only flips a future, never blocks. */
    private static final Executor DIRECT = Runnable::run;

    private final TrackingService trackingService;
    private final CourierClient courier;
    private final ServiceStats stats;
    private final ParcelPathProperties props;

    /**
     * Creates the service.
     *
     * @param trackingService the in-memory tracking service
     * @param courier         the courier client
     * @param stats           counters
     * @param props           deadline settings
     */
    public ParcelTrackingGrpcService(TrackingService trackingService, CourierClient courier, ServiceStats stats,
                                     ParcelPathProperties props) {
        this.trackingService = trackingService;
        this.courier = courier;
        this.stats = stats;
        this.props = props;
    }

    @Override
    public void getTracking(TrackingRequest request, StreamObserver<TrackingReply> observer) {
        serve(observer, () -> GrpcMapper.toProto(trackingService.tracking(request.getParcelId())));
    }

    @Override
    public void listHistory(HistoryRequest request, StreamObserver<HistoryReply> observer) {
        serve(observer, () -> {
            // 0 means "default"; a negative or too large value is invalid_limit (INVALID_ARGUMENT)
            int limit = request.getLimit() == 0 ? Limits.DEFAULT_LIMIT : RequestValidation.limit(Integer.toString(request.getLimit()));
            String cursor = request.getCursor().isEmpty() ? null : request.getCursor();
            return GrpcMapper.toProto(trackingService.history(request.getParcelId(), limit, cursor));
        });
    }

    @Override
    public void getEta(EtaRequest request, StreamObserver<EtaReply> observer) {
        serve(observer, () -> eta(request));
    }

    private EtaReply eta(EtaRequest request) {
        String id = RequestValidation.parcelId(request.getParcelId());
        Context context = Context.current();
        Deadline deadline = context.getDeadline();
        long budgetMs = deadline == null
                ? props.deadline().defaultMs()
                : Math.max(1, Math.min(props.deadline().maxMs(), deadline.timeRemaining(TimeUnit.MILLISECONDS)));
        DeadlineBudget budget = DeadlineBudget.ofMillis(budgetMs);
        String courierId = trackingService.courierFor(id); // 404 and 409 before any courier traffic

        CompletableFuture<EtaView> future = courier.etaAsync(courierId, id, budget, UUID.randomUUID().toString());
        // Client cancelled or deadline passed: cancel the courier call. Counted only if this cancel really stopped it.
        Context.CancellationListener listener = ctx -> {
            // cancel(true) also answers true for a future that is ALREADY cancelled, so a finished or cancelled future is
            // skipped first (no double count when the budget timeout and the context cancellation meet).
            if (!future.isDone() && future.cancel(true)) {
                stats.courierCancelled();
            }
        };
        context.addListener(listener, DIRECT);
        try {
            return GrpcMapper.toProto(courier.awaitEta(future, budget.courierTimeoutMs(courier.reserveMs())));
        } finally {
            // The context is also cancelled after a normal completion; removing the listener keeps that a no-op.
            context.removeListener(listener);
        }
    }

    /**
     * Runs one call: gauges and thread sets in, outcome counted by status code name out. A cancelled call (the client went
     * away, or its deadline passed and grpc closed the call) gets no reply: the stream is already closed.
     */
    private <T> void serve(StreamObserver<T> observer, Supplier<T> body) {
        stats.grpcStarted();
        String code = "OK";
        try {
            T reply = body.get();
            observer.onNext(reply);
            observer.onCompleted();
        } catch (CancellationException e) {
            Deadline deadline = Context.current().getDeadline();
            code = deadline != null && deadline.isExpired() ? "DEADLINE_EXCEEDED" : "CANCELLED";
        } catch (ParcelPathException e) {
            code = GrpcErrors.codeOf(e).name();
            safeError(observer, GrpcErrors.toException(e));
        } catch (StatusRuntimeException e) {
            // thrown by onNext/onCompleted when the call was cancelled meanwhile: nothing to send
            code = e.getStatus().getCode().name();
        } catch (RuntimeException e) {
            LOG.error("unexpected gRPC handler error", e);
            code = "INTERNAL";
            safeError(observer, GrpcErrors.internal());
        } finally {
            stats.grpcFinished(code);
        }
    }

    private static void safeError(StreamObserver<?> observer, StatusRuntimeException error) {
        try {
            observer.onError(error);
        } catch (RuntimeException ignored) {
            // the call was cancelled while we prepared the error; the client is gone
        }
    }
}
`````

## `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/stats/ServiceStats.java`

`````java
package com.senior.parcelpath.mvc.stats;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.LongAdder;

import org.springframework.stereotype.Component;

import com.senior.parcelpath.mvc.config.ParcelPathProperties;
import com.senior.parcelpath.mvc.config.RuntimeInfo;

import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Thread-safe counters behind {@code GET /lab/stats} (brief 3.7). Written by the request filter (REST), the gRPC service and the
 * courier client; read by the lab controller. Counters use {@link LongAdder} and concurrent collections, so recording never
 * blocks a request.
 *
 * <p>What is counted: REST requests under {@code /api/v1/} and gRPC calls share the in-flight gauge and the handler-thread sets;
 * {@code requests.total} and {@code requests.byStatus} are REST only, {@code grpc.calls} and {@code grpc.byCode} are gRPC only.
 * The sets of remote ports and thread names are capped, so a long virtual-thread run (one new thread per request) cannot grow
 * memory without bound.
 */
@Component
public class ServiceStats {

    /** Upper bound of each distinct-value set (ports are bounded by 65535 anyway). */
    private static final int SET_CAP = 100_000;

    private final RuntimeInfo runtime;
    private final ParcelPathProperties props;

    private final LongAdder requestsTotal = new LongAdder();
    private final AtomicInteger inFlight = new AtomicInteger();
    private final AtomicInteger maxInFlight = new AtomicInteger();
    private final ConcurrentHashMap<Integer, LongAdder> byStatus = new ConcurrentHashMap<>();
    private final Set<Integer> remotePorts = ConcurrentHashMap.newKeySet();
    private final Set<String> handlerThreads = ConcurrentHashMap.newKeySet();
    private final Set<String> virtualHandlerThreads = ConcurrentHashMap.newKeySet();

    private final LongAdder courierCalls = new LongAdder();
    private final LongAdder courierOk = new LongAdder();
    private final LongAdder courierTimeouts = new LongAdder();
    private final LongAdder courierUnavailable = new LongAdder();
    private final LongAdder courierCancelled = new LongAdder();

    private final LongAdder grpcCalls = new LongAdder();
    private final ConcurrentHashMap<String, LongAdder> grpcByCode = new ConcurrentHashMap<>();

    /**
     * Creates the counters.
     *
     * @param runtime mode, thread flag and Tomcat size for the {@code runtime} block
     * @param props   deadline default and the unbounded-courier flag for the {@code runtime} block
     */
    public ServiceStats(RuntimeInfo runtime, ParcelPathProperties props) {
        this.runtime = runtime;
        this.props = props;
    }

    // ---- REST (RequestStatsFilter) ----

    /** A REST request under /api/v1 entered the handler chain on the current thread. */
    public void requestStarted(int remotePort) {
        enter();
        if (remotePort > 0 && remotePorts.size() < SET_CAP) {
            remotePorts.add(remotePort);
        }
    }

    /** The REST request finished with this HTTP status (after the response was produced). */
    public void requestFinished(int status) {
        // Order matters for readers that poll "requests.total" and then read the rest: the total is published LAST, so a
        // reader that sees the new total also sees the status counter and the in-flight gauge of the same request.
        byStatus.computeIfAbsent(status, k -> new LongAdder()).increment();
        inFlight.decrementAndGet();
        requestsTotal.increment();
    }

    // ---- gRPC (ParcelTrackingGrpcService) ----

    /** A gRPC call entered its handler on the current thread. */
    public void grpcStarted() {
        enter();
    }

    /** The gRPC call ended with this status code name (for example OK, NOT_FOUND, CANCELLED). */
    public void grpcFinished(String codeName) {
        // Same rule as requestFinished: the call total is published last.
        grpcByCode.computeIfAbsent(codeName, k -> new LongAdder()).increment();
        inFlight.decrementAndGet();
        grpcCalls.increment();
    }

    // ---- courier client ----

    /** A courier call was started. */
    public void courierCall() {
        courierCalls.increment();
    }

    /** The courier answered with a valid ETA. */
    public void courierOk() {
        courierOk.increment();
    }

    /** The courier call ran out of time. */
    public void courierTimeout() {
        courierTimeouts.increment();
    }

    /** The courier was unreachable, answered with a bad status or sent an unusable body. */
    public void courierUnavailable() {
        courierUnavailable.increment();
    }

    /** The courier call was cancelled on purpose because the caller went away (counted by whoever cancels). */
    public void courierCancelled() {
        courierCancelled.increment();
    }

    // ---- lab ----

    /** Clears counters, remote ports and thread sets; the live in-flight gauge is kept and becomes the new maximum. */
    public void reset() {
        requestsTotal.reset();
        byStatus.clear();
        remotePorts.clear();
        handlerThreads.clear();
        virtualHandlerThreads.clear();
        courierCalls.reset();
        courierOk.reset();
        courierTimeouts.reset();
        courierUnavailable.reset();
        courierCancelled.reset();
        grpcCalls.reset();
        grpcByCode.clear();
        maxInFlight.set(inFlight.get());
    }

    /**
     * Renders the stats as JSON in exactly the shape of brief 3.7 (property order as documented, nulls kept).
     *
     * @param mapper the shared mapper
     * @return the JSON text
     */
    public String toJson(JsonMapper mapper) {
        return mapper.writeValueAsString(toNode(mapper, snapshot()));
    }

    /**
     * Renders the stats as {@code path=value} lines, sorted by key, one per number or string; a null value is the empty string.
     * Maps are flattened with the key appended ({@code requests.byStatus.200=3}).
     *
     * @return the lines, each ended by a line feed
     */
    public String toFlat() {
        TreeMap<String, String> lines = new TreeMap<>();
        flatten("", snapshot(), lines);
        StringBuilder out = new StringBuilder();
        lines.forEach((k, v) -> out.append(k).append('=').append(v).append('\n'));
        return out.toString();
    }

    // ---- internals ----

    private void enter() {
        int now = inFlight.incrementAndGet();
        maxInFlight.accumulateAndGet(now, Math::max);
        Thread t = Thread.currentThread();
        String name = t.getName().isEmpty() ? "virtual-" + t.threadId() : t.getName();
        if (handlerThreads.size() < SET_CAP) {
            handlerThreads.add(name);
        }
        if (t.isVirtual() && virtualHandlerThreads.size() < SET_CAP) {
            virtualHandlerThreads.add(name);
        }
    }

    /** Consistent-enough view: every group is read once; the shape is a nested map in document order. */
    private Map<String, Object> snapshot() {
        Map<String, Object> root = new LinkedHashMap<>();

        Map<String, Object> rt = new LinkedHashMap<>();
        rt.put("mode", runtime.mode());
        rt.put("virtualThreads", runtime.virtualThreads());
        rt.put("tomcatMaxThreads", runtime.tomcatMaxThreads());
        rt.put("deadlineDefaultMs", props.deadline().defaultMs());
        rt.put("unboundedCourier", props.lab().unboundedCourier());
        root.put("runtime", rt);

        Map<String, Object> requests = new LinkedHashMap<>();
        requests.put("total", requestsTotal.sum());
        requests.put("inFlight", (long) inFlight.get());
        requests.put("maxInFlight", (long) maxInFlight.get());
        TreeMap<Integer, Long> statuses = new TreeMap<>();
        byStatus.forEach((k, v) -> statuses.put(k, v.sum()));
        statuses.putIfAbsent(200, 0L);
        Map<String, Object> statusMap = new LinkedHashMap<>();
        statuses.forEach((k, v) -> statusMap.put(Integer.toString(k), v));
        requests.put("byStatus", statusMap);
        root.put("requests", requests);

        Map<String, Object> connections = new LinkedHashMap<>();
        connections.put("distinctRemotePorts", (long) remotePorts.size());
        root.put("connections", connections);

        Map<String, Object> threads = new LinkedHashMap<>();
        threads.put("distinctHandlerThreads", (long) handlerThreads.size());
        threads.put("virtualHandlerThreads", (long) virtualHandlerThreads.size());
        root.put("threads", threads);

        Map<String, Object> courier = new LinkedHashMap<>();
        courier.put("calls", courierCalls.sum());
        courier.put("ok", courierOk.sum());
        courier.put("timeouts", courierTimeouts.sum());
        courier.put("unavailable", courierUnavailable.sum());
        courier.put("cancelled", courierCancelled.sum());
        root.put("courier", courier);

        Map<String, Object> grpc = new LinkedHashMap<>();
        grpc.put("calls", grpcCalls.sum());
        TreeMap<String, Long> codes = new TreeMap<>();
        grpcByCode.forEach((k, v) -> codes.put(k, v.sum()));
        codes.putIfAbsent("OK", 0L);
        Map<String, Object> codeMap = new LinkedHashMap<>();
        codes.forEach(codeMap::put);
        grpc.put("byCode", codeMap);
        root.put("grpc", grpc);

        return root;
    }

    @SuppressWarnings("unchecked")
    private static ObjectNode toNode(JsonMapper mapper, Map<String, Object> map) {
        ObjectNode node = mapper.createObjectNode(); // ObjectNode keeps insertion order
        for (Map.Entry<String, Object> e : map.entrySet()) {
            String key = e.getKey();
            Object value = e.getValue();
            if (value == null) {
                node.putNull(key);
            } else if (value instanceof Map<?, ?> nested) {
                node.set(key, toNode(mapper, (Map<String, Object>) nested));
            } else if (value instanceof Long l) {
                node.put(key, l.longValue());
            } else if (value instanceof Integer i) {
                node.put(key, i.intValue());
            } else if (value instanceof Boolean b) {
                node.put(key, b.booleanValue());
            } else {
                node.put(key, value.toString());
            }
        }
        return node;
    }

    @SuppressWarnings("unchecked")
    private static void flatten(String prefix, Map<String, Object> map, Map<String, String> out) {
        for (Map.Entry<String, Object> e : map.entrySet()) {
            String path = prefix.isEmpty() ? e.getKey() : prefix + "." + e.getKey();
            Object value = e.getValue();
            if (value instanceof Map<?, ?> nested) {
                flatten(path, (Map<String, Object>) nested, out);
            } else {
                out.put(path, value == null ? "" : value.toString());
            }
        }
    }
}
`````

## `backend/tracking-mvc/src/main/resources/application.properties`

`````properties
# ParcelPath tracking-mvc (Week 04). GENERATED / NOT EXECUTED: no value here was verified by running the service.
# Every ${...} placeholder only reads the environment and has an empty default; no secret is stored in this file.
# scripts/start.sh passes the per-run courier token and keystore password through the environment variables below.

# ---- HTTP server (REST) ----
# Loopback only: this is a local lab, nothing here is meant to be reachable from the network (ADR-013, known defect 13).
server.address=127.0.0.1
server.port=20401
# Cleartext HTTP/2 (h2c upgrade) next to HTTP/1.1 on the same port (check C-04).
server.http2.enabled=true

# Tomcat sizing. threads.max is the worker pool of the mvc-platform mode (S04-10 lowers it with --tomcat-threads);
# accept-count is the backlog of the listening socket once max-connections is reached; max-connections caps open sockets (Tomcat NIO behaviour, UNVERIFIED C-14).
server.tomcat.threads.max=200
server.tomcat.accept-count=100
server.tomcat.max-connections=2000
# Keep-alive: a connection idles for at most 5 s and serves at most 100 requests, so the connection reuse scenario
# (S04-07) shows reuse yet an idle client cannot hold a socket forever. connection-timeout bounds slow request starts.
# Property names for Boot 4 are UNVERIFIED (check C-14).
server.tomcat.keep-alive-timeout=5s
server.tomcat.max-keep-alive-requests=100
server.tomcat.connection-timeout=10s

# false: Tomcat uses platform threads (mvc-platform). start.sh --runtime mvc-virtual turns this on (check C-08);
# the gRPC executor follows the same switch.
spring.threads.virtual.enabled=false

# Strict request reader: reject unknown JSON properties (typo detection, ADR-012). The courier event controller parses the
# body itself with a strict mapper, so this property is a second line of defence for framework-converted bodies (check C-03).
spring.jackson.deserialization.fail-on-unknown-properties=true

# ---- Actuator: health only is needed by the scripts; no details so no internals leak ----
management.endpoints.web.exposure.include=health,metrics
management.endpoint.health.show-details=never

# ---- gRPC server (grpc-java, plaintext, 127.0.0.1) ----
# false skips the server entirely (start.sh --grpc-off). Port 0 binds a free port (tests); RuntimeInfo reports the real one.
parcelpath.grpc.enabled=true
parcelpath.grpc.port=20402
# Largest accepted inbound message (64 KiB); bigger ones fail with RESOURCE_EXHAUSTED from grpc-java.
parcelpath.grpc.max-inbound-message-bytes=65536

# ---- Local TLS connector (extra Tomcat connector, only when enabled; start.sh --tls after scripts/tls-setup.sh) ----
parcelpath.tls.enabled=false
parcelpath.tls.port=20403
# PKCS12 keystore created by scripts/tls-setup.sh under .run/tls/ (start.sh passes the path).
parcelpath.tls.keystore-path=
# Password only from the environment (random per keystore, file mode 600 under .run/tls/); empty here on purpose.
parcelpath.tls.keystore-password=${PB_TLS_KEYSTORE_PASSWORD:}
parcelpath.tls.key-alias=parcelpath

# ---- Courier simulator (the slow downstream, port 20405) ----
parcelpath.courier.base-url=http://127.0.0.1:20405
# Connect timeout of the shared JDK HttpClient; a loopback connect that takes longer than this is already a failure.
parcelpath.courier.connect-timeout-ms=200

# ---- Deadline budget (brief 3.4) ----
# Budget = X-Deadline-Ms (1..max, default when absent). The courier call gets remaining - reserve ms; the reserve is the time
# kept back to write the answer. Startup refuses values where reserve >= default or default > max.
parcelpath.deadline.default-ms=1000
parcelpath.deadline.max-ms=5000
parcelpath.deadline.reserve-ms=50

# Shared secret of the courier event endpoint (X-Courier-Token). Empty means courier updates are disabled (503).
# Random per start, generated by start.sh into .run/courier-token and handed over as PB_COURIER_TOKEN.
parcelpath.courier-token=${PB_COURIER_TOKEN:}

# ---- Lab mode (start.sh --lab) ----
# true exposes /lab/stats, /lab/stats/reset, /lab/reset and /lab/config (loopback only, no token) and allows the lab-only
# option below. false: every method on /lab/** answers 404 not_found.
parcelpath.lab.enabled=false
# Flawed baseline for scenario S04-05: the ETA call waits without any timeout or deadline (only the courier's own cap
# applies). Refused at startup unless parcelpath.lab.enabled=true. Never use outside the lab.
parcelpath.lab.unbounded-courier=false
`````

## `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/ParcelPathReactiveApplication.java`

`````java
package com.senior.parcelpath.reactive;

import java.time.Clock;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Bean;

import com.senior.parcelpath.core.service.TrackingService;

import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * ParcelPath on Spring WebFlux (port 20404): the comparison runtime of Week 04. Same REST contract as tracking-mvc, no gRPC and
 * no TLS (known defect 4). The courier ETA call is a genuinely nonblocking dependency (WebClient), so a slow courier holds a
 * subscription, not a thread. GENERATED / NOT EXECUTED.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class ParcelPathReactiveApplication {

    public static void main(String[] args) {
        SpringApplication.run(ParcelPathReactiveApplication.class, args);
    }

    /** UTC clock of the in-memory tracking service. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    /**
     * The shared core service, bean name {@code trackingService} (tests call {@code reset()} on it). It is CPU-only and in
     * memory, so the handlers call it directly on the event loop.
     */
    @Bean
    TrackingService trackingService(Clock clock) {
        return new TrackingService(clock);
    }

    /**
     * The one JSON mapper: writes every response body and parses request bodies and courier answers strictly (unknown
     * properties, trailing tokens and duplicate keys fail), independent of Spring's codec configuration (check C-03). The
     * settings are the same as in tracking-mvc: Jackson 3 sorts properties alphabetically by default, which is switched
     * off so that the JSON property order stays the record component order of the contract.
     */
    @Bean
    JsonMapper jsonMapper() {
        return JsonMapper.builder()
                .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
                .build();
    }
}
`````

## `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/api/ApiExceptionHandler.java`

`````java
package com.senior.parcelpath.reactive.api;

import java.util.logging.Level;
import java.util.logging.Logger;

import org.springframework.core.io.buffer.DataBufferLimitException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import com.senior.parcelpath.core.api.ErrorBody;
import com.senior.parcelpath.core.api.ParcelPathException;

/**
 * Turns every failure into the contract error body {@code {"status":N,"error":"code","message":"text"}} (brief 3.1):
 * {@link ParcelPathException} keeps its own status and code, framework errors are mapped to the contract codes
 * (400 {@code invalid_request}, 404 {@code not_found}, 405 {@code method_not_allowed}, 415 {@code unsupported_media_type}),
 * anything else is a 500 {@code internal_error} with a generic message (class names, stack traces and messages of the
 * exception are logged server side only).
 *
 * <p>This {@code @RestControllerAdvice} only sees exceptions raised while a controller method runs. Failures raised by the
 * handler mapping or the resource handler (unknown path, wrong method, unsupported media type found at mapping time) never
 * reach it in WebFlux; {@link GlobalErrorWebExceptionHandler} covers those with the same {@link #map(Throwable)} rules.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger LOG = Logger.getLogger(ApiExceptionHandler.class.getName());

    /** A failure translated to the contract: status, body and extra response headers. */
    public record Mapped(int status, ErrorBody body, HttpHeaders headers) {
    }

    private final JsonResponses responses;

    public ApiExceptionHandler(JsonResponses responses) {
        this.responses = responses;
    }

    @ExceptionHandler(ParcelPathException.class)
    ResponseEntity<String> handleParcelPath(ParcelPathException e) {
        return responses.error(map(e));
    }

    @ExceptionHandler({ResponseStatusException.class, ErrorResponseException.class})
    ResponseEntity<String> handleFramework(Exception e) {
        return responses.error(map(e));
    }

    @ExceptionHandler(DataBufferLimitException.class)
    ResponseEntity<String> handleTooLarge(DataBufferLimitException e) {
        return responses.error(map(e));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<String> handleUnexpected(Exception e) {
        return responses.error(map(e));
    }

    /**
     * The single place that decides which status and code a failure gets. Unexpected failures are logged here (once) and
     * answered with a generic body.
     */
    public static Mapped map(Throwable error) {
        if (error instanceof ParcelPathException p) {
            return new Mapped(p.httpStatus(), new ErrorBody(p.httpStatus(), p.code(), p.getMessage()), new HttpHeaders());
        }
        if (error instanceof DataBufferLimitException) {
            return mapped(413, "payload_too_large", "request body is larger than 16384 bytes");
        }
        if (error instanceof ErrorResponse framework) {
            int status = framework.getStatusCode().value();
            HttpHeaders headers = new HttpHeaders();
            String allow = framework.getHeaders().getFirst(HttpHeaders.ALLOW);
            if (allow != null) {
                headers.set(HttpHeaders.ALLOW, allow);
            }
            if (status >= 500) {
                LOG.log(Level.WARNING, "framework error " + status + ": " + error.getClass().getSimpleName());
                return mapped(500, "internal_error", "unexpected server error");
            }
            String code;
            String message;
            switch (status) {
                case 404 -> {
                    code = "not_found";
                    message = "not found";
                }
                case 405 -> {
                    code = "method_not_allowed";
                    message = "method not allowed for this path";
                }
                case 415 -> {
                    code = "unsupported_media_type";
                    message = "unsupported media type, use application/json";
                }
                default -> {
                    code = "invalid_request";
                    message = "the request is not valid";
                }
            }
            return new Mapped(status, new ErrorBody(status, code, message), headers);
        }
        LOG.log(Level.SEVERE, "unexpected error", error);
        return mapped(500, "internal_error", "unexpected server error");
    }

    private static Mapped mapped(int status, String code, String message) {
        return new Mapped(status, new ErrorBody(status, code, message), new HttpHeaders());
    }
}
`````

## `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/api/CourierEventController.java`

`````java
package com.senior.parcelpath.reactive.api;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import java.util.Set;

import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;

import com.senior.parcelpath.core.api.AddEventResult;
import com.senior.parcelpath.core.api.EventCommand;
import com.senior.parcelpath.core.api.Limits;
import com.senior.parcelpath.core.api.ParcelPathException;
import com.senior.parcelpath.core.api.RequestValidation;
import com.senior.parcelpath.core.service.TrackingService;
import com.senior.parcelpath.reactive.config.ReactiveProperties;

import reactor.core.publisher.Mono;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * {@code POST /api/v1/parcels/{id}/events}: couriers post status events (brief 3.1).
 *
 * <p>Order of checks, as in the MVC runtime: courier token (constant-time; no token configured gives 503
 * {@code courier_updates_disabled}, a missing or wrong one 401 {@code unauthorized}), parcel id (400), media type (415, only
 * {@code application/json}), body parsing ({@code malformed_json}, {@code invalid_request}), then the field rules, transition and
 * idempotency inside {@link TrackingService#addEvent}. The 411 and 413 body-size checks run earlier, in
 * {@link RequestFilters}.
 *
 * <p>The body is read from the request stream (never more than {@link Limits#MAX_BODY_BYTES} bytes) and parsed here, not by
 * Spring's decoder: the strict reader (unknown properties rejected, trailing tokens rejected, every field must be a JSON
 * string, {@code note} may be absent or null) therefore does not depend on a framework property (check C-03).
 */
@RestController
@RequestMapping("/api/v1/parcels")
public class CourierEventController {

    private static final Set<String> KNOWN_PROPERTIES = Set.of("eventId", "status", "location", "note");

    private final TrackingService trackingService;
    private final JsonResponses responses;
    private final JsonMapper mapper;
    private final byte[] token;

    public CourierEventController(TrackingService trackingService, JsonResponses responses, JsonMapper mapper,
            ReactiveProperties props) {
        this.trackingService = trackingService;
        this.responses = responses;
        this.mapper = mapper;
        this.token = props.courierToken() == null ? new byte[0] : props.courierToken().getBytes(StandardCharsets.UTF_8);
    }

    @PostMapping("/{id}/events")
    public Mono<ResponseEntity<String>> addEvent(
            @PathVariable("id") String id,
            @RequestHeader(name = "X-Courier-Token", required = false) String presentedToken,
            ServerWebExchange exchange) {
        return Mono.defer(() -> {
            requireToken(presentedToken);
            String parcelId = RequestValidation.parcelId(id);
            requireJson(exchange);
            return readBody(exchange).map(raw -> {
                EventCommand command = parse(raw);
                AddEventResult result = trackingService.addEvent(parcelId, command);
                return responses.status(result.replayed() ? 200 : 201, result);
            });
        });
    }

    /** Constant-time token check; an unconfigured token disables the endpoint for everyone. */
    private void requireToken(String presented) {
        if (token.length == 0) {
            throw new ParcelPathException(503, "courier_updates_disabled",
                    "courier updates are disabled: no courier token is configured");
        }
        if (presented == null || !MessageDigest.isEqual(token, presented.getBytes(StandardCharsets.UTF_8))) {
            throw new ParcelPathException(401, "unauthorized", "missing or invalid courier token");
        }
    }

    private static void requireJson(ServerWebExchange exchange) {
        MediaType contentType;
        try {
            contentType = exchange.getRequest().getHeaders().getContentType();
        } catch (RuntimeException e) {
            // InvalidMediaTypeException: a garbled Content-Type is not application/json either.
            contentType = null;
        }
        // Same rule as the MVC runtime: a charset parameter is allowed but only UTF-8.
        if (contentType == null || !MediaType.APPLICATION_JSON.equalsTypeAndSubtype(contentType)
                || (contentType.getCharset() != null && !StandardCharsets.UTF_8.equals(contentType.getCharset()))) {
            throw new ParcelPathException(415, "unsupported_media_type", "Content-Type must be application/json");
        }
    }

    /** The whole body as bytes, at most the contract limit (a larger stream fails with a DataBufferLimitException -> 413). */
    private static Mono<byte[]> readBody(ServerWebExchange exchange) {
        return DataBufferUtils.join(exchange.getRequest().getBody(), Limits.MAX_BODY_BYTES)
                .map(buffer -> {
                    try {
                        byte[] bytes = new byte[buffer.readableByteCount()];
                        buffer.read(bytes);
                        return bytes;
                    } finally {
                        DataBufferUtils.release(buffer);
                    }
                })
                .defaultIfEmpty(new byte[0]);
    }

    /** Strict reader: see the class comment. */
    private EventCommand parse(byte[] raw) {
        JsonNode root;
        try {
            root = mapper.readTree(raw);
        } catch (JacksonException e) {
            throw new ParcelPathException(400, "malformed_json", "the request body is not valid JSON");
        }
        if (root == null || root.isMissingNode()) {
            throw new ParcelPathException(400, "malformed_json", "the request body is empty");
        }
        if (!root.isObject()) {
            throw new ParcelPathException(400, "invalid_request", "the request body must be a JSON object");
        }
        for (Map.Entry<String, JsonNode> property : root.properties()) {
            if (!KNOWN_PROPERTIES.contains(property.getKey())) {
                throw new ParcelPathException(400, "invalid_request", "unknown property: " + safeName(property.getKey()));
            }
        }
        return new EventCommand(
                requiredString(root, "eventId"),
                requiredString(root, "status"),
                requiredString(root, "location"),
                optionalString(root, "note"));
    }

    private static String requiredString(JsonNode root, String name) {
        JsonNode value = root.get(name);
        if (value == null || value.isNull()) {
            throw new ParcelPathException(400, "invalid_request", "missing property: " + name);
        }
        if (!value.isString()) {
            throw new ParcelPathException(400, "invalid_request", "property " + name + " must be a string");
        }
        return value.asString();
    }

    private static String optionalString(JsonNode root, String name) {
        JsonNode value = root.get(name);
        if (value == null || value.isNull()) {
            return null;
        }
        if (!value.isString()) {
            throw new ParcelPathException(400, "invalid_request", "property " + name + " must be a string");
        }
        return value.asString();
    }

    /** Echoes at most a short, printable property name (the message must not carry arbitrary client bytes). */
    private static String safeName(String name) {
        String shortName = name.length() > 40 ? name.substring(0, 40) : name;
        StringBuilder out = new StringBuilder(shortName.length());
        for (int i = 0; i < shortName.length(); i++) {
            char c = shortName.charAt(i);
            out.append(c >= 0x20 && c < 0x7f && c != '"' && c != '\\' ? c : '?');
        }
        return out.toString();
    }
}
`````

## `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/api/EtaController.java`

`````java
package com.senior.parcelpath.reactive.api;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;

import com.senior.parcelpath.core.api.RequestValidation;
import com.senior.parcelpath.core.deadline.DeadlineBudget;
import com.senior.parcelpath.core.service.TrackingService;
import com.senior.parcelpath.reactive.config.ReactiveProperties;
import com.senior.parcelpath.reactive.courier.CourierWebClient;

import reactor.core.publisher.Mono;

/**
 * {@code GET /api/v1/parcels/{id}/eta}: the only endpoint that calls the slow courier.
 *
 * <p>Order of checks: parcel id (400), {@code X-Deadline-Ms} (400), then {@code TrackingService.courierFor} (404 unknown
 * parcel, 409 already delivered), then the courier call. The {@link DeadlineBudget} starts when the handler starts; the
 * courier gets {@code remaining - reserve} ms. The service call is CPU-only and in memory and runs directly on the event loop;
 * the courier call is a nonblocking {@code WebClient} exchange, so while the courier is slow no thread waits (the whole point of
 * the comparison with the MVC runtime). When the client disconnects the returned Mono is cancelled and so is the courier call.
 */
@RestController
@RequestMapping("/api/v1/parcels")
public class EtaController {

    private final TrackingService trackingService;
    private final CourierWebClient courier;
    private final JsonResponses responses;
    private final ReactiveProperties props;

    public EtaController(TrackingService trackingService, CourierWebClient courier, JsonResponses responses,
            ReactiveProperties props) {
        this.trackingService = trackingService;
        this.courier = courier;
        this.responses = responses;
        this.props = props;
    }

    @GetMapping("/{id}/eta")
    public Mono<ResponseEntity<String>> eta(
            @PathVariable("id") String id,
            @RequestHeader(name = "X-Deadline-Ms", required = false) String deadlineHeader,
            ServerWebExchange exchange) {
        return Mono.defer(() -> {
            String parcelId = RequestValidation.parcelId(id);
            long totalMs = RequestValidation.deadlineMs(deadlineHeader, props.deadline().defaultMs(), props.deadline().maxMs());
            DeadlineBudget budget = DeadlineBudget.ofMillis(totalMs);
            String courierId = trackingService.courierFor(parcelId);
            String requestId = exchange.getAttributeOrDefault(RequestFilters.REQUEST_ID_ATTRIBUTE, "unknown");
            return courier.eta(courierId, parcelId, requestId, budget).map(responses::noStore);
        });
    }
}
`````

## `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/api/GlobalErrorWebExceptionHandler.java`

`````java
package com.senior.parcelpath.reactive.api;

import org.springframework.boot.webflux.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

/**
 * Last line of defence of the WebFlux pipeline: writes the contract error body for failures that happen outside a controller
 * method (unknown path, wrong HTTP method, unsupported media type detected while mapping, a failing filter). Implementing
 * Spring Boot's {@link ErrorWebExceptionHandler} also makes Boot's default error handler (which renders its own JSON with a
 * timestamp and path) back off, so no response of this runtime has a shape other than
 * {@code {"status":N,"error":"code","message":"text"}}. The mapping rules live in {@link ApiExceptionHandler#map(Throwable)}.
 */
@Component
@Order(-2)
public class GlobalErrorWebExceptionHandler implements ErrorWebExceptionHandler {

    private final JsonResponses responses;

    public GlobalErrorWebExceptionHandler(JsonResponses responses) {
        this.responses = responses;
    }

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable error) {
        ServerHttpResponse response = exchange.getResponse();
        if (response.isCommitted()) {
            // Too late to change anything (the client probably went away); let the framework log and close.
            return Mono.error(error);
        }
        ApiExceptionHandler.Mapped mapped = ApiExceptionHandler.map(error);
        byte[] bytes = responses.bytes(mapped.body());
        response.setStatusCode(HttpStatusCode.valueOf(mapped.status()));
        mapped.headers().forEach((name, values) -> response.getHeaders().put(name, values));
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        response.getHeaders().setContentLength(bytes.length);
        return response.writeWith(Mono.just(response.bufferFactory().wrap(bytes)));
    }
}
`````

## `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/api/JsonResponses.java`

`````java
package com.senior.parcelpath.reactive.api;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

/**
 * Builds every response body of the REST API. Bodies are serialized here with the one application {@link JsonMapper} and
 * returned as a ready {@code String} with an explicit {@code application/json} content type. That makes the wire format
 * (record component order, nulls kept as {@code null}) independent of Spring's codec negotiation and of the client's
 * {@code Accept} header, exactly the same bytes as the MVC runtime writes.
 */
@Component
public class JsonResponses {

    private final JsonMapper mapper;

    public JsonResponses(JsonMapper mapper) {
        this.mapper = mapper;
    }

    /** 200 with the object as JSON. */
    public ResponseEntity<String> ok(Object body) {
        return status(200, body);
    }

    /** The given status with the object as JSON. */
    public ResponseEntity<String> status(int status, Object body) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(mapper.writeValueAsString(body));
    }

    /** 200 with {@code Cache-Control: no-store} (tracking and history, brief 3.1). */
    public ResponseEntity<String> noStore(Object body) {
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "no-store").contentType(MediaType.APPLICATION_JSON)
                .body(mapper.writeValueAsString(body));
    }

    /** 200 {@code text/plain} (the flat lab statistics). */
    public ResponseEntity<String> plain(String text) {
        return ResponseEntity.ok().contentType(MediaType.TEXT_PLAIN).body(text);
    }

    /** The contract error body for a mapped failure, with the headers (for example {@code Allow}) it carries. */
    public ResponseEntity<String> error(ApiExceptionHandler.Mapped mapped) {
        return ResponseEntity.status(mapped.status()).headers(mapped.headers()).contentType(MediaType.APPLICATION_JSON)
                .body(mapper.writeValueAsString(mapped.body()));
    }

    /** The serialized bytes of an object (used by the filters and the global handler that write the response directly). */
    public byte[] bytes(Object body) {
        return mapper.writeValueAsBytes(body);
    }
}
`````

## `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/api/LabController.java`

`````java
package com.senior.parcelpath.reactive.api;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.parcelpath.core.api.ParcelPathException;
import com.senior.parcelpath.core.service.TrackingService;
import com.senior.parcelpath.reactive.config.ReactiveProperties;
import com.senior.parcelpath.reactive.stats.ReactiveStats;

import reactor.core.publisher.Mono;

/**
 * Lab endpoints (brief 3.7), present only with {@code parcelpath.lab.enabled=true}: statistics (JSON or the flat
 * {@code path=value} text for shell scripts), a statistics reset, a fixture reset and the effective settings. Loopback only and
 * without a token (ADR-013); the courier token is never part of any answer. With the lab off, {@link LabDisabledController}
 * answers 404 for the whole {@code /lab/**} family instead.
 */
@RestController
@RequestMapping("/lab")
@ConditionalOnProperty(prefix = "parcelpath.lab", name = "enabled", havingValue = "true")
public class LabController {

    private final ReactiveStats stats;
    private final TrackingService trackingService;
    private final ReactiveProperties props;
    private final Environment environment;
    private final JsonResponses responses;

    public LabController(ReactiveStats stats, TrackingService trackingService, ReactiveProperties props,
            Environment environment, JsonResponses responses) {
        this.stats = stats;
        this.trackingService = trackingService;
        this.props = props;
        this.environment = environment;
        this.responses = responses;
    }

    /** {@code GET /lab/stats} (JSON) and {@code GET /lab/stats?format=flat} (text/plain, one {@code path=value} per line). */
    @GetMapping("/stats")
    public Mono<ResponseEntity<String>> stats(@RequestParam(name = "format", required = false) String format) {
        return Mono.fromSupplier(() -> {
            // Same rule as tracking-mvc: absent or json gives JSON, flat gives text, anything else (also empty) is a 400.
            if (format == null || format.equals("json")) {
                return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(stats.json());
            }
            if (format.equals("flat")) {
                return responses.plain(stats.flat());
            }
            throw new ParcelPathException(400, "invalid_request", "format must be flat or json");
        });
    }

    /** {@code POST /lab/stats/reset}: clears counters, remote ports and thread names. */
    @PostMapping("/stats/reset")
    public Mono<ResponseEntity<String>> resetStats() {
        return Mono.fromSupplier(() -> {
            stats.reset();
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("status", "reset");
            return responses.ok(body);
        });
    }

    /** {@code POST /lab/reset}: re-creates the fixture (forgets courier events). */
    @PostMapping("/reset")
    public Mono<ResponseEntity<String>> resetFixture() {
        return Mono.fromSupplier(() -> {
            trackingService.reset();
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("status", "reset");
            body.put("parcels", trackingService.parcelCount());
            body.put("events", trackingService.eventCount());
            return responses.ok(body);
        });
    }

    /** {@code GET /lab/config}: the effective runtime settings (no secret). */
    @GetMapping("/config")
    public Mono<ResponseEntity<String>> config() {
        return Mono.fromSupplier(() -> {
            Map<String, Object> courier = new LinkedHashMap<>();
            courier.put("baseUrl", props.courier().baseUrl());
            courier.put("connectTimeoutMs", props.courier().connectTimeoutMs());
            Map<String, Object> deadline = new LinkedHashMap<>();
            deadline.put("defaultMs", props.deadline().defaultMs());
            deadline.put("maxMs", props.deadline().maxMs());
            deadline.put("reserveMs", props.deadline().reserveMs());
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("mode", ReactiveStats.MODE);
            body.put("serverAddress", environment.getProperty("server.address", ""));
            body.put("serverPort", environment.getProperty("server.port", ""));
            body.put("http2Enabled", environment.getProperty("server.http2.enabled", "false"));
            body.put("labEnabled", props.lab().enabled());
            body.put("unboundedCourier", props.lab().unboundedCourier());
            body.put("courierTokenConfigured", props.tokenConfigured());
            body.put("courier", courier);
            body.put("deadline", deadline);
            return responses.ok(body);
        });
    }
}
`````

## `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/api/LabDisabledController.java`

`````java
package com.senior.parcelpath.reactive.api;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.parcelpath.core.api.ParcelPathException;

import reactor.core.publisher.Mono;

/**
 * Answers every {@code /lab/**} request with 404 {@code not_found} while lab mode is off, for every HTTP method, so that the
 * lab path family looks exactly like any other unknown path. Exists only when {@code parcelpath.lab.enabled} is false or
 * absent, so it never competes with the real {@link LabController}.
 */
@RestController
@ConditionalOnProperty(prefix = "parcelpath.lab", name = "enabled", havingValue = "false", matchIfMissing = true)
public class LabDisabledController {

    /** Handles all HTTP methods (no {@code method} restriction on the mapping). */
    @RequestMapping("/lab/**")
    public Mono<Void> notFound() {
        return Mono.error(new ParcelPathException(404, "not_found", "not found"));
    }
}
`````

## `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/api/RequestFilters.java`

`````java
package com.senior.parcelpath.reactive.api;

import java.net.InetSocketAddress;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import com.senior.parcelpath.core.api.ErrorBody;
import com.senior.parcelpath.core.api.Limits;
import com.senior.parcelpath.reactive.stats.ReactiveStats;

import reactor.core.publisher.Mono;
import reactor.core.publisher.SignalType;

/**
 * The cross-cutting {@link WebFilter} of the WebFlux runtime, one pass in a fixed order (it replaces the three servlet
 * filters of tracking-mvc):
 *
 * <ol>
 *   <li><b>request id</b>: an incoming {@code X-Request-Id} of 1-64 characters {@code [A-Za-z0-9_-]} is echoed, anything
 *       else is replaced by a UUID; the id is also stored as exchange attribute {@link #REQUEST_ID_ATTRIBUTE};</li>
 *   <li><b>stats</b>: in-flight gauge and maximum, status histogram, distinct client ports, distinct
 *       {@code reactor-http*} thread names; only {@code /api/v1/**} is counted ({@code /lab/**}, {@code /actuator/**} and
 *       every other path are not, as in tracking-mvc);</li>
 *   <li><b>body limit</b> for {@code POST} under {@code /api/v1/}: no {@code Content-Length} gives 411
 *       {@code length_required} (a chunked body is refused before any byte is read), a declared length above
 *       {@link Limits#MAX_BODY_BYTES} gives 413 {@code payload_too_large}. The error JSON is written straight to the
 *       response, so the check costs no controller call.</li>
 * </ol>
 * The status is recorded just before the response is committed, so statuses written by the error handlers are counted too;
 * a request cancelled before that (the client disconnected) is counted as 499.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestFilters implements WebFilter {

    /** Exchange attribute that carries the request id. */
    public static final String REQUEST_ID_ATTRIBUTE = RequestFilters.class.getName() + ".requestId";

    private static final Pattern REQUEST_ID = Pattern.compile("[A-Za-z0-9_-]{1,64}");

    private final ReactiveStats stats;
    private final JsonResponses responses;

    public RequestFilters(ReactiveStats stats, JsonResponses responses) {
        this.stats = stats;
        this.responses = responses;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        ServerHttpResponse response = exchange.getResponse();

        String presented = request.getHeaders().getFirst("X-Request-Id");
        String requestId = presented != null && REQUEST_ID.matcher(presented).matches() ? presented : UUID.randomUUID().toString();
        exchange.getAttributes().put(REQUEST_ID_ATTRIBUTE, requestId);
        response.getHeaders().set("X-Request-Id", requestId);

        String path = request.getPath().value();
        if (!isCounted(path)) {
            return guarded(exchange, chain, path);
        }

        stats.requestStarted();
        // The filter runs on the event loop thread that accepted the request: that is the "handler thread" of this runtime.
        stats.handlerThread(Thread.currentThread().getName());
        InetSocketAddress remote = request.getRemoteAddress();
        if (remote != null) {
            stats.remotePort(remote.getPort());
        }
        AtomicBoolean statusRecorded = new AtomicBoolean();
        response.beforeCommit(() -> {
            if (statusRecorded.compareAndSet(false, true)) {
                HttpStatusCode status = response.getStatusCode();
                stats.statusRecorded(status == null ? 200 : status.value());
            }
            return Mono.empty();
        });
        return guarded(exchange, chain, path).doFinally(signal -> {
            stats.requestFinished();
            // Cancelled before any response was committed: the client disconnected (check C-12).
            if (signal == SignalType.CANCEL && statusRecorded.compareAndSet(false, true)) {
                stats.statusRecorded(499);
            }
        });
    }

    /** Same rule as the MVC runtime: only the tracking API under {@code /api/v1/} is counted ({@code /lab}, actuator, probes not). */
    private static boolean isCounted(String path) {
        return path.startsWith("/api/v1/");
    }

    private Mono<Void> guarded(ServerWebExchange exchange, WebFilterChain chain, String path) {
        ServerHttpRequest request = exchange.getRequest();
        if (HttpMethod.POST.equals(request.getMethod()) && path.startsWith("/api/v1/")) {
            String declared = request.getHeaders().getFirst(HttpHeaders.CONTENT_LENGTH);
            if (declared == null) {
                return reject(exchange, 411, "length_required", "a Content-Length header is required");
            }
            long length;
            try {
                length = Long.parseLong(declared.trim());
            } catch (NumberFormatException e) {
                return reject(exchange, 400, "invalid_request", "the Content-Length header is not a number");
            }
            if (length < 0) {
                return reject(exchange, 400, "invalid_request", "the Content-Length header is negative");
            }
            if (length > Limits.MAX_BODY_BYTES) {
                return reject(exchange, 413, "payload_too_large",
                        "request body is larger than " + Limits.MAX_BODY_BYTES + " bytes");
            }
        }
        return chain.filter(exchange);
    }

    private Mono<Void> reject(ServerWebExchange exchange, int status, String code, String message) {
        ServerHttpResponse response = exchange.getResponse();
        byte[] bytes = responses.bytes(new ErrorBody(status, code, message));
        response.setStatusCode(HttpStatusCode.valueOf(status));
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        response.getHeaders().setContentLength(bytes.length);
        return response.writeWith(Mono.just(response.bufferFactory().wrap(bytes)));
    }
}
`````

## `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/api/TrackingController.java`

`````java
package com.senior.parcelpath.reactive.api;

import java.util.Optional;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.parcelpath.core.api.RequestValidation;
import com.senior.parcelpath.core.domain.ParcelStatus;
import com.senior.parcelpath.core.service.TrackingService;

import reactor.core.publisher.Mono;

/**
 * Read endpoints: tracking, history and the parcel list (brief 3.1). They never call the courier.
 *
 * <p>Threading: {@link TrackingService} is CPU-only and in memory (no I/O, no lock held across a call), so it is called
 * directly on the event loop thread; offloading it to another scheduler would only add a thread hop. Any failure thrown by
 * the service or by {@link RequestValidation} becomes an error signal and is rendered by {@link ApiExceptionHandler}.
 * Query parameters are taken as raw strings and validated by the shared core rules so that every invalid value gives the
 * contract code ({@code invalid_limit}, {@code invalid_status}, {@code invalid_cursor}) and not a framework conversion error.
 */
@RestController
@RequestMapping("/api/v1/parcels")
public class TrackingController {

    private final TrackingService trackingService;
    private final JsonResponses responses;

    public TrackingController(TrackingService trackingService, JsonResponses responses) {
        this.trackingService = trackingService;
        this.responses = responses;
    }

    /** {@code GET /api/v1/parcels/{id}/tracking}. */
    @GetMapping("/{id}/tracking")
    public Mono<ResponseEntity<String>> tracking(@PathVariable("id") String id) {
        return Mono.fromSupplier(() -> responses.noStore(trackingService.tracking(RequestValidation.parcelId(id))));
    }

    /** {@code GET /api/v1/parcels/{id}/history?limit=&cursor=}. */
    @GetMapping("/{id}/history")
    public Mono<ResponseEntity<String>> history(
            @PathVariable("id") String id,
            @RequestParam(name = "limit", required = false) String limit,
            @RequestParam(name = "cursor", required = false) String cursor) {
        return Mono.fromSupplier(() -> {
            String parcelId = RequestValidation.parcelId(id);
            int effectiveLimit = RequestValidation.limit(limit);
            return responses.noStore(trackingService.history(parcelId, effectiveLimit, cursor));
        });
    }

    /** {@code GET /api/v1/parcels?status=&limit=&cursor=}. */
    @GetMapping
    public Mono<ResponseEntity<String>> list(
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "limit", required = false) String limit,
            @RequestParam(name = "cursor", required = false) String cursor) {
        return Mono.fromSupplier(() -> {
            Optional<ParcelStatus> statusFilter = RequestValidation.statusFilter(status);
            int effectiveLimit = RequestValidation.limit(limit);
            return responses.noStore(trackingService.list(statusFilter, effectiveLimit, cursor));
        });
    }
}
`````

## `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/config/ReactiveProperties.java`

`````java
package com.senior.parcelpath.reactive.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed view of the {@code parcelpath.*} properties of the WebFlux runtime (the same keys as tracking-mvc minus grpc and tls).
 * Defaults live in {@code application.properties}; ranges are validated by {@link StartupChecks}. Registered through
 * {@code @ConfigurationPropertiesScan} on the application class.
 *
 * @param courier      base URL and connect timeout of the courier simulator
 * @param deadline     default, maximum and reserve of the ETA timeout budget
 * @param courierToken shared secret of {@code POST .../events}; empty means the endpoint is disabled (503)
 * @param lab          lab endpoints and the flawed unbounded-courier baseline
 */
@ConfigurationProperties(prefix = "parcelpath")
public record ReactiveProperties(Courier courier, Deadline deadline, String courierToken, Lab lab) {

    /**
     * Courier dependency.
     *
     * @param baseUrl          base URL, for example {@code http://127.0.0.1:20405}
     * @param connectTimeoutMs Netty connect timeout of the WebClient connector
     */
    public record Courier(String baseUrl, int connectTimeoutMs) {
    }

    /**
     * Timeout budget settings (brief 3.4).
     *
     * @param defaultMs budget when {@code X-Deadline-Ms} is absent
     * @param maxMs     largest accepted {@code X-Deadline-Ms}
     * @param reserveMs milliseconds kept back for the answer after the courier call
     */
    public record Deadline(long defaultMs, long maxMs, long reserveMs) {
    }

    /**
     * Lab switches.
     *
     * @param enabled          lab endpoints exist only when true
     * @param unboundedCourier flawed baseline: the courier call has no timeout (needs lab mode)
     */
    public record Lab(boolean enabled, boolean unboundedCourier) {
    }

    /** Token configured (non-blank)? Never exposes the value. */
    public boolean tokenConfigured() {
        return courierToken != null && !courierToken.isEmpty();
    }

    /** Masks the token so that logging the whole record can never leak it. */
    @Override
    public String toString() {
        return "ReactiveProperties[courier=" + courier + ", deadline=" + deadline + ", courierToken=***, lab=" + lab + "]";
    }
}
`````

## `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/config/StartupChecks.java`

`````java
package com.senior.parcelpath.reactive.config;

import java.net.URI;
import java.util.logging.Logger;

import org.springframework.context.annotation.Configuration;

/**
 * Startup validation: a flawed or unbounded choice cannot be selected by accident, the application refuses to start
 * ({@link IllegalStateException}, thrown while this bean is constructed so that it happens before the web server starts).
 *
 * <ul>
 *   <li>{@code parcelpath.lab.unbounded-courier=true} (the flawed baseline without any courier timeout) needs
 *       {@code parcelpath.lab.enabled=true};</li>
 *   <li>the courier base URL must be an absolute http or https URL, the connect timeout 1..10000 ms;</li>
 *   <li>deadline: {@code 1 <= default <= max <= 60000} and {@code 0 <= reserve < max}.</li>
 * </ul>
 * The token value is never logged.
 */
@Configuration(proxyBeanMethods = false)
public class StartupChecks {

    private static final Logger LOG = Logger.getLogger(StartupChecks.class.getName());

    /** Validates the settings; the constructor throws, so a bad configuration stops the context. */
    public StartupChecks(ReactiveProperties props) {
        validate(props);
    }

    static void validate(ReactiveProperties props) {
        if (props.courier() == null || props.deadline() == null || props.lab() == null) {
            throw new IllegalStateException("parcelpath.courier.*, parcelpath.deadline.* and parcelpath.lab.* must be set "
                    + "(see application.properties)");
        }
        boolean lab = props.lab().enabled();
        if (props.lab().unboundedCourier() && !lab) {
            throw new IllegalStateException("parcelpath.lab.unbounded-courier=true is a flawed lab baseline (no courier "
                    + "timeout) and requires parcelpath.lab.enabled=true");
        }
        String baseUrl = props.courier().baseUrl();
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalStateException("parcelpath.courier.base-url must be set");
        }
        try {
            URI uri = URI.create(baseUrl);
            String scheme = uri.getScheme();
            if (uri.getHost() == null || scheme == null || !(scheme.equals("http") || scheme.equals("https"))) {
                throw new IllegalStateException("parcelpath.courier.base-url must be an absolute http or https URL");
            }
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("parcelpath.courier.base-url is not a valid URL");
        }
        int connect = props.courier().connectTimeoutMs();
        if (connect < 1 || connect > 10_000) {
            throw new IllegalStateException("parcelpath.courier.connect-timeout-ms must be 1..10000, was: " + connect);
        }
        ReactiveProperties.Deadline d = props.deadline();
        if (d.maxMs() < 1 || d.maxMs() > 60_000) {
            throw new IllegalStateException("parcelpath.deadline.max-ms must be 1..60000, was: " + d.maxMs());
        }
        if (d.defaultMs() < 1 || d.defaultMs() > d.maxMs()) {
            throw new IllegalStateException("parcelpath.deadline.default-ms must be 1..max-ms, was: " + d.defaultMs());
        }
        if (d.reserveMs() < 0 || d.reserveMs() >= d.maxMs()) {
            throw new IllegalStateException("parcelpath.deadline.reserve-ms must be 0..max-ms-1, was: " + d.reserveMs());
        }
        LOG.info("effective settings: runtime=reactive lab=" + lab + " unboundedCourier=" + props.lab().unboundedCourier()
                + " courierBaseUrl=" + baseUrl + " connectTimeoutMs=" + connect + " deadlineDefaultMs=" + d.defaultMs()
                + " deadlineMaxMs=" + d.maxMs() + " reserveMs=" + d.reserveMs() + " courierTokenConfigured="
                + props.tokenConfigured());
    }
}
`````

## `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/courier/CourierWebClient.java`

`````java
package com.senior.parcelpath.reactive.courier;

import java.time.Duration;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.springframework.beans.factory.DisposableBean;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import com.senior.parcelpath.core.api.EtaView;
import com.senior.parcelpath.core.api.ParcelPathException;
import com.senior.parcelpath.core.deadline.DeadlineBudget;
import com.senior.parcelpath.reactive.config.ReactiveProperties;
import com.senior.parcelpath.reactive.stats.ReactiveStats;

import io.netty.channel.ChannelOption;
import io.netty.channel.ConnectTimeoutException;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionProvider;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * The courier-planning dependency of the ETA endpoint, called through Spring's nonblocking {@link WebClient} on Reactor Netty.
 *
 * <p>Deadline and cancellation (brief 3.4, 3.5):
 * <ul>
 *   <li>the connect timeout is a Netty channel option; the total timeout of one call is
 *       {@code budget.courierTimeoutMs(reserve)} = {@code max(1, remaining - reserve)}, applied with {@code Mono.timeout};
 *       a {@link TimeoutException} becomes 504 {@code deadline_exceeded}. The timeout is omitted when the lab flag
 *       {@code parcelpath.lab.unbounded-courier} is on (the flawed baseline);</li>
 *   <li>the courier request carries {@code X-Request-Id} and {@code X-Deadline-Ms} (the remaining budget);</li>
 *   <li>refused or reset connections, a non-2xx status and an answer that is not JSON of the expected shape become
 *       502 {@code courier_unavailable};</li>
 *   <li>when the REST client disconnects, Reactor Netty cancels the subscription and the cancel signal travels up through
 *       this chain to the WebClient exchange, which closes the connection to the courier (check C-12). It is counted by
 *       {@code doOnCancel}, placed downstream of {@code timeout}: the cancel that the timeout operator itself sends upstream
 *       never passes it, so a 504 is not counted as a cancellation.</li>
 * </ul>
 * Nothing here blocks: a slow courier holds a subscription, not a thread.
 */
@Component
public class CourierWebClient implements DisposableBean {

    private static final Logger LOG = Logger.getLogger(CourierWebClient.class.getName());

    /**
     * Connection pool limit towards the courier. Reactor Netty's default pool is only {@code max(cores, 8) * 2} connections
     * with {@code 2 * that} waiting acquirers: 60 concurrent ETA calls (scenario S04-10) would queue on a small machine, lose
     * their timeout budget while waiting and the surplus would be refused. The pool must not be the bottleneck of a
     * comparison that is about threads; it is still bounded.
     */
    private static final int POOL_MAX_CONNECTIONS = 512;

    private final ConnectionProvider pool;
    private final WebClient client;
    private final ReactiveStats stats;
    private final JsonMapper mapper;
    private final long reserveMs;
    private final boolean unbounded;

    public CourierWebClient(ReactiveProperties props, ReactiveStats stats, JsonMapper mapper) {
        this.pool = ConnectionProvider.builder("courier")
                .maxConnections(POOL_MAX_CONNECTIONS)
                .pendingAcquireMaxCount(POOL_MAX_CONNECTIONS * 2)
                .pendingAcquireTimeout(Duration.ofSeconds(10))
                // Shorter than the idle timeout of the JDK HttpServer behind the courier simulator (about 30 s), so a pooled
                // connection is retired by us before the server closes it under a request.
                .maxIdleTime(Duration.ofSeconds(10))
                .build();
        HttpClient httpClient = HttpClient.create(pool)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, props.courier().connectTimeoutMs());
        this.client = WebClient.builder()
                .baseUrl(props.courier().baseUrl())
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .build();
        this.stats = stats;
        this.mapper = mapper;
        this.reserveMs = props.deadline().reserveMs();
        this.unbounded = props.lab().unboundedCourier();
    }

    /**
     * Asks the courier for the ETA of a parcel. The returned Mono is cold: nothing is sent before it is subscribed, and the
     * remaining budget is read at that moment.
     *
     * @param courierId courier of the parcel (from {@code TrackingService.courierFor})
     * @param parcelId  validated parcel id
     * @param requestId request id to forward as {@code X-Request-Id}
     * @param budget    the deadline budget that started when the REST handler started
     * @return the ETA, or an error signal carrying a {@link ParcelPathException} (504 or 502)
     */
    public Mono<EtaView> eta(String courierId, String parcelId, String requestId, DeadlineBudget budget) {
        return Mono.defer(() -> {
            stats.courierCall();
            Mono<String> answer = client.get()
                    .uri(uriBuilder -> uriBuilder.path("/courier/{courierId}/eta").queryParam("parcel", "{parcel}")
                            .build(courierId, parcelId))
                    .header("X-Request-Id", requestId)
                    .header("X-Deadline-Ms", Long.toString(Math.max(1, budget.remainingMs())))
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .bodyToMono(String.class)
                    .defaultIfEmpty("");
            if (!unbounded) {
                answer = answer.timeout(Duration.ofMillis(budget.courierTimeoutMs(reserveMs)));
            }
            return answer
                    .map(body -> parse(body, courierId, parcelId))
                    .doOnNext(view -> stats.courierOk())
                    .onErrorMap(this::classify)
                    .doOnCancel(stats::courierCancelled);
        });
    }

    /** Own parse of the courier body so that every shape problem is one exception type (-> 502). */
    private EtaView parse(String body, String courierId, String parcelId) {
        JsonNode root;
        try {
            root = mapper.readTree(body);
        } catch (JacksonException e) {
            throw new CourierShapeException("courier answer is not valid JSON");
        }
        if (root == null || !root.isObject()) {
            throw new CourierShapeException("courier answer is not a JSON object");
        }
        JsonNode courier = root.get("courierId");
        JsonNode parcel = root.get("parcelId");
        JsonNode eta = root.get("etaMinutes");
        // Same strict shape check as the MVC client: the ids must be the ones asked for, etaMinutes a non-negative int.
        if (courier == null || !courier.isString() || !courierId.equals(courier.stringValue())
                || parcel == null || !parcel.isString() || !parcelId.equals(parcel.stringValue())
                || eta == null || !eta.isInt() || eta.intValue() < 0) {
            throw new CourierShapeException("courier answer lacks courierId, parcelId or etaMinutes of the expected value");
        }
        return new EtaView(parcelId, courierId, eta.intValue(), "courier");
    }

    /** Releases the connection pool at shutdown. */
    @Override
    public void destroy() {
        pool.dispose();
    }

    /** Maps any failure of the call to the contract exception and counts it; the cause is logged, never sent. */
    private ParcelPathException classify(Throwable failure) {
        if (failure instanceof ParcelPathException already) {
            return already;
        }
        if (isTimeout(failure)) {
            stats.courierTimeout();
            return new ParcelPathException(504, "deadline_exceeded", "the courier did not answer within the deadline");
        }
        stats.courierUnavailable();
        LOG.log(Level.WARNING, "courier call failed: " + failure.getClass().getSimpleName());
        return new ParcelPathException(502, "courier_unavailable", "the courier service is unavailable");
    }

    private static boolean isTimeout(Throwable failure) {
        int depth = 0;
        for (Throwable t = failure; t != null && depth < 16; t = t.getCause(), depth++) {
            // A connect timeout is a timeout too (the JDK client of tracking-mvc reports it as HttpTimeoutException).
            if (t instanceof TimeoutException || t instanceof ConnectTimeoutException) {
                return true;
            }
        }
        return false;
    }

    /** The courier answered 2xx but not with the expected JSON shape. */
    private static final class CourierShapeException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        CourierShapeException(String message) {
            super(message);
        }
    }
}
`````

## `backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/stats/ReactiveStats.java`

`````java
package com.senior.parcelpath.reactive.stats;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.LongAdder;

import org.springframework.stereotype.Component;

import com.senior.parcelpath.reactive.config.ReactiveProperties;

import tools.jackson.databind.json.JsonMapper;

/**
 * Counters behind {@code GET /lab/stats} (brief 3.7): request totals, the in-flight gauge and its maximum, a status histogram,
 * the distinct client TCP ports (a proxy for connections, known defect 8), the distinct {@code reactor-http-*} handler thread
 * names, and the courier call outcomes. Everything is lock free; {@link #reset()} clears the counters but never the in-flight
 * gauge (requests that are running now still finish). The reactive runtime has no gRPC and no virtual threads, so those
 * sections are constants (grpc.calls 0, grpc.byCode {"OK":0} as in tracking-mvc, virtualHandlerThreads 0, tomcatMaxThreads null).
 *
 * <p>A request that ends without a response (the client disconnected, the subscription was cancelled) is counted under the
 * pseudo status 499 so that the histogram always adds up to the total once nothing is in flight.
 */
@Component
public class ReactiveStats {

    /** Mode string of this runtime in {@code runtime.mode}. */
    public static final String MODE = "reactive";

    private final ReactiveProperties props;
    private final JsonMapper mapper;

    private final LongAdder total = new LongAdder();
    private final AtomicInteger inFlight = new AtomicInteger();
    private final AtomicInteger maxInFlight = new AtomicInteger();
    private final ConcurrentHashMap<Integer, LongAdder> byStatus = new ConcurrentHashMap<>();
    private final Set<Integer> remotePorts = ConcurrentHashMap.newKeySet();
    private final Set<String> handlerThreads = ConcurrentHashMap.newKeySet();
    private final LongAdder courierCalls = new LongAdder();
    private final LongAdder courierOk = new LongAdder();
    private final LongAdder courierTimeouts = new LongAdder();
    private final LongAdder courierUnavailable = new LongAdder();
    private final LongAdder courierCancelled = new LongAdder();

    public ReactiveStats(ReactiveProperties props, JsonMapper mapper) {
        this.props = props;
        this.mapper = mapper;
    }

    /** A counted request started: total and gauge go up, the maximum follows. */
    public void requestStarted() {
        total.increment();
        int now = inFlight.incrementAndGet();
        maxInFlight.accumulateAndGet(now, Math::max);
    }

    /** The request left the system (any outcome): the gauge goes down. */
    public void requestFinished() {
        inFlight.decrementAndGet();
    }

    /** Status of one request (the real response status, or 499 when the client went away first). */
    public void statusRecorded(int status) {
        byStatus.computeIfAbsent(status, key -> new LongAdder()).increment();
    }

    /** Client TCP port of a request (distinct values approximate the number of client connections). */
    public void remotePort(int port) {
        remotePorts.add(port);
    }

    /** Name of the thread that ran the handler; only {@code reactor-http*} names are kept. */
    public void handlerThread(String name) {
        if (name != null && name.startsWith("reactor-http")) {
            handlerThreads.add(name);
        }
    }

    /** One courier call was started. */
    public void courierCall() {
        courierCalls.increment();
    }

    /** The courier answered with a valid body. */
    public void courierOk() {
        courierOk.increment();
    }

    /** The courier call hit its timeout (504). */
    public void courierTimeout() {
        courierTimeouts.increment();
    }

    /** The courier call failed: refused, reset, non-2xx or an unusable body (502). */
    public void courierUnavailable() {
        courierUnavailable.increment();
    }

    /** The courier call was cancelled because the client of the REST request disconnected (check C-12). */
    public void courierCancelled() {
        courierCancelled.increment();
    }

    /** Clears counters, ports and thread names (POST /lab/stats/reset); the in-flight gauge keeps its live value. */
    public void reset() {
        total.reset();
        maxInFlight.set(inFlight.get());
        byStatus.clear();
        remotePorts.clear();
        handlerThreads.clear();
        courierCalls.reset();
        courierOk.reset();
        courierTimeouts.reset();
        courierUnavailable.reset();
        courierCancelled.reset();
    }

    /** Value of the distinct handler thread names (tests and scripts read it through the flat format). */
    public int distinctHandlerThreads() {
        return handlerThreads.size();
    }

    /** The document of brief 3.7 as an ordered tree (null values stay null). */
    public Map<String, Object> snapshot() {
        Map<String, Object> runtime = new LinkedHashMap<>();
        runtime.put("mode", MODE);
        runtime.put("virtualThreads", false);
        runtime.put("tomcatMaxThreads", null);
        runtime.put("deadlineDefaultMs", props.deadline().defaultMs());
        runtime.put("unboundedCourier", props.lab().unboundedCourier());

        TreeMap<Integer, Long> statuses = new TreeMap<>();
        byStatus.forEach((status, count) -> statuses.put(status, count.sum()));
        statuses.putIfAbsent(200, 0L);
        Map<String, Object> statusTree = new LinkedHashMap<>();
        statuses.forEach((status, count) -> statusTree.put(Integer.toString(status), count));
        Map<String, Object> requests = new LinkedHashMap<>();
        requests.put("total", total.sum());
        requests.put("inFlight", inFlight.get());
        requests.put("maxInFlight", maxInFlight.get());
        requests.put("byStatus", statusTree);

        Map<String, Object> connections = new LinkedHashMap<>();
        connections.put("distinctRemotePorts", remotePorts.size());

        Map<String, Object> threads = new LinkedHashMap<>();
        threads.put("distinctHandlerThreads", handlerThreads.size());
        threads.put("virtualHandlerThreads", 0);

        Map<String, Object> courier = new LinkedHashMap<>();
        courier.put("calls", courierCalls.sum());
        courier.put("ok", courierOk.sum());
        courier.put("timeouts", courierTimeouts.sum());
        courier.put("unavailable", courierUnavailable.sum());
        courier.put("cancelled", courierCancelled.sum());

        // No gRPC here: the same keys as tracking-mvc with zero values (grpc.byCode.OK=0), so scripts can read them.
        Map<String, Object> grpcCodes = new LinkedHashMap<>();
        grpcCodes.put("OK", 0L);
        Map<String, Object> grpc = new LinkedHashMap<>();
        grpc.put("calls", 0L);
        grpc.put("byCode", grpcCodes);

        Map<String, Object> root = new LinkedHashMap<>();
        root.put("runtime", runtime);
        root.put("requests", requests);
        root.put("connections", connections);
        root.put("threads", threads);
        root.put("courier", courier);
        root.put("grpc", grpc);
        return root;
    }

    /** {@code /lab/stats} as JSON. */
    public String json() {
        return mapper.writeValueAsString(snapshot());
    }

    /**
     * {@code /lab/stats?format=flat}: one {@code path=value} line per number or string (for example
     * {@code requests.byStatus.200=7}), sorted by path exactly like tracking-mvc; a null value is written as the empty string.
     */
    public String flat() {
        TreeMap<String, String> lines = new TreeMap<>();
        flatten("", snapshot(), lines);
        StringBuilder out = new StringBuilder();
        lines.forEach((path, value) -> out.append(path).append('=').append(value).append('\n'));
        return out.toString();
    }

    @SuppressWarnings("unchecked")
    private static void flatten(String prefix, Map<String, Object> tree, Map<String, String> out) {
        for (Map.Entry<String, Object> entry : tree.entrySet()) {
            String path = prefix.isEmpty() ? entry.getKey() : prefix + "." + entry.getKey();
            Object value = entry.getValue();
            if (value instanceof Map<?, ?> nested) {
                flatten(path, (Map<String, Object>) nested, out);
            } else {
                out.put(path, value == null ? "" : value.toString());
            }
        }
    }
}
`````

## `backend/tracking-reactive/src/main/resources/application.properties`

`````properties
# ParcelPath tracking-reactive (Spring WebFlux, REST on 20404). GENERATED / NOT EXECUTED.
# Same parcelpath.* keys as tracking-mvc minus grpc and tls. Placeholders ${...} only read the environment.
# The courier token is never written here: start.sh passes it as the environment variable PB_COURIER_TOKEN.

spring.application.name=parcelpath-reactive
spring.main.web-application-type=reactive

# Loopback only, h2c (cleartext HTTP/2) next to HTTP/1.1.
server.address=127.0.0.1
server.port=20404
server.http2.enabled=true

# No static resource handler: every unknown path (any method) is a plain 404 not_found, never a 405 from a resource handler.
spring.web.resources.add-mappings=false

# Strict request reader (the controller also parses strictly itself, see CourierEventController; check C-03).
spring.jackson.deserialization.fail-on-unknown-properties=true

# Actuator: health and metrics only, no details.
management.endpoints.web.exposure.include=health,metrics
management.endpoint.health.show-details=never

# Courier dependency and the timeout budget (brief 3.4).
parcelpath.courier.base-url=http://127.0.0.1:20405
parcelpath.courier.connect-timeout-ms=200
parcelpath.deadline.default-ms=1000
parcelpath.deadline.max-ms=5000
parcelpath.deadline.reserve-ms=50

# Empty token = POST .../events answers 503 courier_updates_disabled (secure default).
parcelpath.courier-token=${PB_COURIER_TOKEN:}

# Lab mode (lab endpoints, flawed baselines); unbounded-courier is refused at startup unless lab is enabled.
parcelpath.lab.enabled=false
parcelpath.lab.unbounded-courier=false
`````

