# Source listing A - build, configuration and main code

Status: GENERATED / NOT EXECUTED. Produced by `00-foundation/shared/tools/gen-source-listing.sh` from the files on disk; do not hand-edit.
Regenerate after any source change: `bash 00-foundation/shared/tools/gen-source-listing.sh week-06` (run from the repository root).

Build file, environment template, ignore rules, container and database initialisation files (when present), configuration and every main source file.

Every file is shown completely. The sha256 lets you check that a copy of the file is identical to the one listed.

## Index

| # | File | Lines | sha256 |
|---|---|---|---|
| 1 | `env.example` | 16 | `a5ef31e292ba62a1a203db9c52bee1e7ebd8f5e23880842c7e881390f72865d8` |
| 2 | `.gitignore` | 10 | `303a580a1e3260b9aa05f7d56b12680a3cbf3b927f8d0a24d488c2b913632d3b` |
| 3 | `compose.yaml` | 58 | `9531a8df564dd0d5955e60d4e511a68c5d44f3667a63ddde47153fc6b03938cd` |
| 4 | `db/init/10-roles-and-schemas.sh` | 52 | `3c81f5b45737e3ba18f4218d201392686910fae657e91815511593dfedf6fac5` |
| 5 | `variants/clean/pom.xml` | 113 | `80d024c1ea302a3eaaa363855aa2a0b1d4ba5617b070fcba657c56f5ad5fc9d8` |
| 6 | `variants/hexagonal/pom.xml` | 113 | `6ae7d6744630f4762f18c973a133b4d0c07116138c8407d0aa59926074fa0de2` |
| 7 | `variants/layered/pom.xml` | 113 | `99cbd59ddf0332601fa71e6cb95480237399c22d3177e7f848b0b1f8a7fd8e24` |
| 8 | `variants/onion/pom.xml` | 113 | `0560ccd12793a58b1752f16959e611b2e3c47ee48fcd3341fe39558807a9f23a` |
| 9 | `variants/clean/src/main/java/com/senior/pocketbank/PocketBankApplication.java` | 26 | `635d5b8ede3cff65ff5a557ac6117dccc50335eb71281cfea57f066f1c2a1ae8` |
| 10 | `variants/clean/src/main/java/com/senior/pocketbank/adapter/persistence/jdbc/JdbcAccountGateway.java` | 68 | `3620104943d19855a63bb21daf97fa154385b55f3204fbc7276e185cac506dbc` |
| 11 | `variants/clean/src/main/java/com/senior/pocketbank/adapter/persistence/jdbc/JdbcFixtureGateway.java` | 44 | `6000ebc1c6dc037aabc1a246b6668d4f145fe2161aa578b24f4789b34d135acd` |
| 12 | `variants/clean/src/main/java/com/senior/pocketbank/adapter/persistence/jdbc/JdbcLedgerGateway.java` | 60 | `c3eec041248c0516b75c410cea87b0ee4d33206b0deb37beaedea573dcba2d34` |
| 13 | `variants/clean/src/main/java/com/senior/pocketbank/adapter/persistence/jdbc/JdbcTransferGateway.java` | 115 | `2223e46842787875cea22798902b127a64d24002a7e807f1ce2d5f73c31b320b` |
| 14 | `variants/clean/src/main/java/com/senior/pocketbank/adapter/persistence/jdbc/SchemaInitializer.java` | 79 | `494ee8ba2922d069fe704de91d42217bcd00b0a447273fe965c8c6885b5de9fb` |
| 15 | `variants/clean/src/main/java/com/senior/pocketbank/adapter/persistence/memory/MemoryAccountGateway.java` | 63 | `6e5bbd9cdaa430515882613a7b2e94151b5b924a275ef1852766e76c1348eb9d` |
| 16 | `variants/clean/src/main/java/com/senior/pocketbank/adapter/persistence/memory/MemoryFixtureGateway.java` | 23 | `1111a5543f7d21767826934c68b2f67e79894f6f76180d7aa1633d8d4da2806a` |
| 17 | `variants/clean/src/main/java/com/senior/pocketbank/adapter/persistence/memory/MemoryLedgerGateway.java` | 36 | `d247de9d23195771c3a7e0e80e484f33aef790a1cd8d19dd4580375b8b1ae826` |
| 18 | `variants/clean/src/main/java/com/senior/pocketbank/adapter/persistence/memory/MemoryState.java` | 59 | `e1cb1352094cf86495032e091389d1b91cfb6125f11d119e8f7da8b5e8c16ca8` |
| 19 | `variants/clean/src/main/java/com/senior/pocketbank/adapter/persistence/memory/MemoryStore.java` | 72 | `e70432219d0b116a853051d7622511a679fe6abe6fc3c41da10b8d4eb95393d3` |
| 20 | `variants/clean/src/main/java/com/senior/pocketbank/adapter/persistence/memory/MemoryTransactionBoundary.java` | 28 | `ed25baafc407c3625e4ae6c0c41ea7a8dcd10353b8613af5e914036899131887` |
| 21 | `variants/clean/src/main/java/com/senior/pocketbank/adapter/persistence/memory/MemoryTransferGateway.java` | 61 | `512afa94c1a26a061753ae3a54be71940618f6e09c814d5c45f9169ec3f036eb` |
| 22 | `variants/clean/src/main/java/com/senior/pocketbank/adapter/web/AccountController.java` | 74 | `80782b8e602103c5f191f2a80e23b5a124dc2bc3e3f45660fb08720ccecccc5e` |
| 23 | `variants/clean/src/main/java/com/senior/pocketbank/adapter/web/ApiError.java` | 24 | `379f27a16f92f86b9caf0af5c64d3fe1edd60544e77a93d312f0a4ba196c08e0` |
| 24 | `variants/clean/src/main/java/com/senior/pocketbank/adapter/web/ApiErrors.java` | 92 | `2cefa242ba0259613f5a9aa086303c0b9ba4714d7f98bfde5d2c323ebe5c8f8e` |
| 25 | `variants/clean/src/main/java/com/senior/pocketbank/adapter/web/ApiException.java` | 31 | `875d0e33b622fcf67ca9f9ffdcb885060f8f2da282e20aa90e48afaa3a4eb017` |
| 26 | `variants/clean/src/main/java/com/senior/pocketbank/adapter/web/ApiExceptionHandler.java` | 95 | `315b138458ac0b775450413a29004029ae97c9e33c2d90980f2ca3c32dcf9ecb` |
| 27 | `variants/clean/src/main/java/com/senior/pocketbank/adapter/web/AuditController.java` | 40 | `e0bcafa95b2319ecae85c88d2ff60cbe92322d058aae97bce187c04c7a1c0bde` |
| 28 | `variants/clean/src/main/java/com/senior/pocketbank/adapter/web/RequestBodies.java` | 150 | `c6ec1e77d777151694b5e4526c9c56bca0ac4238873c95e3a682ce993211c7ea` |
| 29 | `variants/clean/src/main/java/com/senior/pocketbank/adapter/web/Responses.java` | 53 | `42d01feb18a8e8f79bb31c8e5ada706e561cc5494c70da4e9abab2873ffea8ae` |
| 30 | `variants/clean/src/main/java/com/senior/pocketbank/adapter/web/TransferController.java` | 78 | `df563c20a199e97ec46952881120c007e9666b583c0d1f6a80a6059c0036cbb5` |
| 31 | `variants/clean/src/main/java/com/senior/pocketbank/adapter/web/TransferPresenter.java` | 68 | `a9a9972db72074106fc00ea4758aded566977c155de7eca347106dc7900e3665` |
| 32 | `variants/clean/src/main/java/com/senior/pocketbank/adapter/web/Views.java` | 161 | `53f91061301d13c6a091e8105adc3cdb511bae5cf4fb238ab6b120e913df1b1d` |
| 33 | `variants/clean/src/main/java/com/senior/pocketbank/adapter/web/WebJson.java` | 35 | `691a4d7f7cc2bf92d6038f50d8690a0d68af1f5fe7d801b6670724b1f9798b69` |
| 34 | `variants/clean/src/main/java/com/senior/pocketbank/adapter/web/WebReply.java` | 13 | `3b36c4336e4690129e9dab75cfa8a3fba8fb3fdab498f87619a666c6bf468e89` |
| 35 | `variants/clean/src/main/java/com/senior/pocketbank/entity/Account.java` | 59 | `ff051a00dec85c081c7f0df505d894f8fbdeb1457796526f0f8c5b42c5012f88` |
| 36 | `variants/clean/src/main/java/com/senior/pocketbank/entity/AccountNotFoundException.java` | 12 | `3af655ee8059c0be534a3fb7d51d3e2fb31618121c7bc978f76c21f59bf4c32e` |
| 37 | `variants/clean/src/main/java/com/senior/pocketbank/entity/Direction.java` | 9 | `516ddc3883174a31fc63eaff4d10952ed45faff894c365df6ed93229948c75a6` |
| 38 | `variants/clean/src/main/java/com/senior/pocketbank/entity/DomainException.java` | 19 | `db52ff82fdc006bc1a5fb2a83f5897b38bb268fe7fe5bff9a89d7f8631fa430d` |
| 39 | `variants/clean/src/main/java/com/senior/pocketbank/entity/Fixture.java` | 33 | `124fe691908d3aa5094a7a0a8b69d128fd9d24dfd7f048aa692eddfdfe35ce0c` |
| 40 | `variants/clean/src/main/java/com/senior/pocketbank/entity/IdempotencyKeyReusedException.java` | 12 | `70d2ad68ca230025f203bb0cc56382cc92e21dbfc76fb5bf38e5418c154c5b8a` |
| 41 | `variants/clean/src/main/java/com/senior/pocketbank/entity/Identifiers.java` | 47 | `8fbbbc208be775b5a8f7b52899c7a85fb7c5510e27de47fd74ee703d61eb51a6` |
| 42 | `variants/clean/src/main/java/com/senior/pocketbank/entity/InsufficientFundsException.java` | 12 | `92974c0a870b39b45d2fc6d96c4296f345f615ea4fee12a3d6fa370af2843734` |
| 43 | `variants/clean/src/main/java/com/senior/pocketbank/entity/InvalidAccountIdException.java` | 12 | `6e6fc9aad85f824851314ae8d9cce0bcff7642db21060b162bd341b2626e9496` |
| 44 | `variants/clean/src/main/java/com/senior/pocketbank/entity/InvalidAmountException.java` | 12 | `390e22e62d1f4b670ee325717f08aef7aaae8af84e325cdfa79a1be259c69078` |
| 45 | `variants/clean/src/main/java/com/senior/pocketbank/entity/InvalidIdempotencyKeyException.java` | 12 | `25e07506ed2e37588211a47fb2c351a398e9816dfd2c6edfa065a86d703231bc` |
| 46 | `variants/clean/src/main/java/com/senior/pocketbank/entity/LedgerEntry.java` | 54 | `2739781ee9f7f6586e39d6d2c65b7fbd4648c607cabfb476621303cf1c2d02cf` |
| 47 | `variants/clean/src/main/java/com/senior/pocketbank/entity/RequestFingerprint.java` | 35 | `d3417a0fa81aaa63b64068aaeede73944f904d5b13bdf55da8fadddd40b10b58` |
| 48 | `variants/clean/src/main/java/com/senior/pocketbank/entity/SameAccountException.java` | 12 | `c7bc0dc2d1da38cfd2026cf94b763f71a440e6a28e4b5f1dd632614c078afcb5` |
| 49 | `variants/clean/src/main/java/com/senior/pocketbank/entity/TransferNotFoundException.java` | 12 | `3a90463fa2c7979f702611a835de0cc89b058190dc4d83c8e86b23794f3b5d7c` |
| 50 | `variants/clean/src/main/java/com/senior/pocketbank/entity/TransferRecord.java` | 42 | `10c0833f48092540409cf34f927b3cd215da9e73ea6705ae03827a023fb124ad` |
| 51 | `variants/clean/src/main/java/com/senior/pocketbank/entity/TransferRules.java` | 81 | `ae539ca9bbb23d4be40c05ae3c2fa2476261348788e9bd577ea1ec831334c037` |
| 52 | `variants/clean/src/main/java/com/senior/pocketbank/framework/config/InjectedFailureException.java` | 22 | `8fb2ae96e851429ef39ba4a1abcb8e01a3a6f0b56693cf2d4bca56879b3e4acb` |
| 53 | `variants/clean/src/main/java/com/senior/pocketbank/framework/config/LabController.java` | 137 | `8c5539ffe5987edb3c97235182c24271f8583859f9fcfdd33798cf18a8be243a` |
| 54 | `variants/clean/src/main/java/com/senior/pocketbank/framework/config/LabFaultPoint.java` | 41 | `589bf0c34618f7e5e819b864ef31b924cf3c41965d0fc2d3c0cec3f838382e15` |
| 55 | `variants/clean/src/main/java/com/senior/pocketbank/framework/config/PocketBankProperties.java` | 33 | `fe244c742cb2b2317a8d94983d0f73d3c0bf05d4073fde872f8c5cca40e1569b` |
| 56 | `variants/clean/src/main/java/com/senior/pocketbank/framework/config/SpringTransactionBoundary.java` | 35 | `07856c3e2c1fe75f0b4d2952d248086f59fb31bba45da4b2860100a73e9214c7` |
| 57 | `variants/clean/src/main/java/com/senior/pocketbank/framework/config/StartupChecks.java` | 83 | `90cb7420b6b9c6d1847318e57f4ad8d608fb5862fd9ca8e8c9f46183c0243b34` |
| 58 | `variants/clean/src/main/java/com/senior/pocketbank/framework/config/WiringConfig.java` | 196 | `58aeb3fffeaec22ba2853ef3574d25927b9e7fc443f9c1aa861de1200719dfe5` |
| 59 | `variants/clean/src/main/java/com/senior/pocketbank/usecase/AccountGateway.java` | 46 | `ab4b16bd0954ed33bad719bbed2862a5b7a24c7c701047392984df596394528f` |
| 60 | `variants/clean/src/main/java/com/senior/pocketbank/usecase/AccountResponse.java` | 23 | `ac4b1f416e95a0f80ae9603e07c689c6d7a4ed64b0b5f084edddcd94414caf4c` |
| 61 | `variants/clean/src/main/java/com/senior/pocketbank/usecase/AuditResponse.java` | 15 | `f18209b033ca05de6e8a6abc57aecd1cca79da58c4821a9d2cf5bd9f89232ac5` |
| 62 | `variants/clean/src/main/java/com/senior/pocketbank/usecase/DuplicateIdempotencyKeyException.java` | 20 | `edfe9a48b08d5ccde967d2ebcac50f86a62b14b5dc0deac96760ac4ebb13a217` |
| 63 | `variants/clean/src/main/java/com/senior/pocketbank/usecase/FailureKind.java` | 56 | `f64ff568bac9209d630c113fe7bc977cbc6f07f7f336339bd60c8c269d1ae67a` |
| 64 | `variants/clean/src/main/java/com/senior/pocketbank/usecase/FailurePoint.java` | 14 | `459f08b4a27332d7a4fc473b3ee0a628d3d1abcfb28c00f5b26c638f7203d77e` |
| 65 | `variants/clean/src/main/java/com/senior/pocketbank/usecase/FaultPoint.java` | 17 | `e31fe385659b383858690558a3c72c161782edb13010689045ea0a894c1110af` |
| 66 | `variants/clean/src/main/java/com/senior/pocketbank/usecase/FixtureGateway.java` | 14 | `1dd218a263335865664637842020a729aac39cb24218d02582972b8b12fdddf8` |
| 67 | `variants/clean/src/main/java/com/senior/pocketbank/usecase/GetAccount.java` | 35 | `ac833d194e380d41ae745343efe66a3d74b3484bda5c28b3dd4c27ded60eb87d` |
| 68 | `variants/clean/src/main/java/com/senior/pocketbank/usecase/GetAccounts.java` | 30 | `144c4b0c6475154e95359b90f466837b06637eda71b5d8d6627559298c6c0826` |
| 69 | `variants/clean/src/main/java/com/senior/pocketbank/usecase/GetAuditSummary.java` | 75 | `16c06affe9654533518a9275a13b4767f7bb7bd9fb31d09b334c37b510ff5d7f` |
| 70 | `variants/clean/src/main/java/com/senior/pocketbank/usecase/GetLedger.java` | 41 | `7b000a1af88a2c0f993d0c57b14a02a88420c2c151230dd3d79e2e9878d92850` |
| 71 | `variants/clean/src/main/java/com/senior/pocketbank/usecase/GetTransfer.java` | 33 | `23dae3cee84e1f98c3140d6e24db9782a3942f27eeffa9bdc950c21a0d14cd86` |
| 72 | `variants/clean/src/main/java/com/senior/pocketbank/usecase/LedgerGateway.java` | 31 | `a54d0ffd1a6685855f9ac2ad80d0f5f78a4126cacce3ae4703bf01f505c0d276` |
| 73 | `variants/clean/src/main/java/com/senior/pocketbank/usecase/LedgerResponse.java` | 14 | `19cb0e1bf1158038c8ad0eb190bafd330c7cf29c3c52819d94972e1b938c9ba4` |
| 74 | `variants/clean/src/main/java/com/senior/pocketbank/usecase/TransactionBoundary.java` | 20 | `cb353dba46fc6e260aa2c9e671b96cfaef3d7bd2327c6e15bf26bb56a32d5e3e` |
| 75 | `variants/clean/src/main/java/com/senior/pocketbank/usecase/TransferFailure.java` | 18 | `2d4ae47400e55c0bc0fc37c7fdb776494fc808766d2051b07c269a72640ea507` |
| 76 | `variants/clean/src/main/java/com/senior/pocketbank/usecase/TransferGateway.java` | 50 | `de57f6225a81f0f6ce06ff1c90909e54283670e6509ebb51f3dd929f7f008e75` |
| 77 | `variants/clean/src/main/java/com/senior/pocketbank/usecase/TransferMoney.java` | 21 | `e42c42662d015afa95dbf965ad68b577d5739d0bb3ce4107827c33ffa53e8014` |
| 78 | `variants/clean/src/main/java/com/senior/pocketbank/usecase/TransferMoneyInteractor.java` | 133 | `5c2bbc8fa9d71d83b8ae394650541453fe60e03ed56fafdc9f4dba97b38368b8` |
| 79 | `variants/clean/src/main/java/com/senior/pocketbank/usecase/TransferOutputBoundary.java` | 30 | `35f6a2c18fda99bf884fef358709823c5c9236ccfd69ad1bed44fa79e4948312` |
| 80 | `variants/clean/src/main/java/com/senior/pocketbank/usecase/TransferRequest.java` | 22 | `84fdf3890b5297dc180136c07c10901252f2b2d64d915a84b031c41caf098cc9` |
| 81 | `variants/clean/src/main/java/com/senior/pocketbank/usecase/TransferResponse.java` | 32 | `3f9e88fc3d8bf689998fc3577d91ddac9972da467f4c06c8efa2af2ce6843137` |
| 82 | `variants/clean/src/main/resources/application.properties` | 29 | `f5aea7726d562ffd9a949def29abb83bd2f2fa1c7c91e47330846ee10f7b8e01` |
| 83 | `variants/clean/src/main/resources/db/schema.sql` | 49 | `7c7d20ee27bb933eeed28756932965d1e36d8788c67095b3fb95034426b47a51` |
| 84 | `variants/hexagonal/src/main/java/com/senior/pocketbank/PocketBankApplication.java` | 22 | `9428ffb79d41e184e788780b86dc1943f86da44076251a09e310e6c4e94d4cf1` |
| 85 | `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/in/web/AccountController.java` | 77 | `7145f4be928681e59cecf850bcada492bb7b3dce3c6fb9076421eb140391f167` |
| 86 | `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/in/web/ApiError.java` | 24 | `01c64378a03d23f7db2a311cd75e11cf2a0e4c12be10b106d58f086eddcabd4d` |
| 87 | `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/in/web/ApiException.java` | 84 | `837719d78766954ca8a00704e53ebb04f8c138180a9e2133c3d49894ef1564d7` |
| 88 | `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/in/web/ApiExceptionHandler.java` | 134 | `fe5bda037028545edca624951a30c76d02e9a377063c92e68c7d927409066c57` |
| 89 | `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/in/web/AuditController.java` | 40 | `c14dce497579b81a705cf6ccf9c3fd950d6cc36424b98e0ecbc829fbe1075fd2` |
| 90 | `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/in/web/JsonResponses.java` | 39 | `762c59b8c3b075493fe0b38e63794e8971c23fc68b98a19c9adfd1bf37199181` |
| 91 | `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/in/web/StrictJsonMapper.java` | 35 | `cc01a8ea267b38f105a499e2408c7490eb9fb2ad9efc1096ee29a02473217317` |
| 92 | `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/in/web/TransferController.java` | 96 | `d108a91c55d27f59ba47b7363cf28202e2b544ae8dab14505bb2d6422685984a` |
| 93 | `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/in/web/TransferRequestParser.java` | 121 | `892959ecf37fb87f335b0a9d66d46e29ce4ee5e5faadd23def575ec6ec93e4f2` |
| 94 | `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/out/fault/LabFaultAdapter.java` | 42 | `325d65079988fb39098877a0478082cfaa0ee85963f912aa19a3fef833863533` |
| 95 | `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/out/persistence/jdbc/JdbcAccountAdapter.java` | 76 | `972b0010d79abdb145326fe8c2c6ec8e78ac4a15850625e0d30c58eb16aeb10d` |
| 96 | `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/out/persistence/jdbc/JdbcFixtureAdapter.java` | 61 | `86ea3fce87c4efceb679a6e9e2b464d574e7df780f24556a7ba40db3b8aa00b1` |
| 97 | `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/out/persistence/jdbc/JdbcLedgerAdapter.java` | 56 | `427154651161d38f8c987083d9303f9b2c32b4fb109caeba28a4f1d0128c3fa0` |
| 98 | `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/out/persistence/jdbc/JdbcTransferStoreAdapter.java` | 92 | `39b07d9ea58b2459a428a4dbbc93bc2e8d8be3f8271810fe6b7d45677ef75690` |
| 99 | `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/out/persistence/jdbc/SchemaInitializer.java` | 79 | `f9bc2ad28bed0dba5f2aca3b766347d2531be5b6d0e2916baff3106179fb824b` |
| 100 | `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/out/persistence/memory/MemoryAccountAdapter.java` | 67 | `68d95fca0c3d6443d7f1234452f5eec537e4000446d0e15ada7c3aa768a87c08` |
| 101 | `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/out/persistence/memory/MemoryFixtureAdapter.java` | 23 | `291d02c20f4a432b22e22b03761434e47cf8d5bf179887eae97fb4945814d7aa` |
| 102 | `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/out/persistence/memory/MemoryLedgerAdapter.java` | 39 | `fd9a002594c4f1d0e92daff3950a28ae9214ca07544c606f304d9ca764b5a744` |
| 103 | `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/out/persistence/memory/MemoryState.java` | 52 | `38f7405c4f627a4618c6b3c74a71006f46c0e404a3b1c64826118c6baae8fd90` |
| 104 | `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/out/persistence/memory/MemoryStore.java` | 89 | `582b5c5427278c8963f3e78c36b8402a34ef0a6bacd43f2748bd16c7259bcb4a` |
| 105 | `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/out/persistence/memory/MemoryTransferStoreAdapter.java` | 64 | `a61dd7a6233625d9686d85559e3847cd4e33385b3022fde77e3fdd6912d0061e` |
| 106 | `variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/in/AuditUseCase.java` | 28 | `408e9f3c011b56bfa96d9d174a057e1ba94600a376557484ca0becaf93e73d6a` |
| 107 | `variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/in/QueryAccountsUseCase.java` | 65 | `5e21c2013f1ceda90c044288f7ee83320766c44eb7ee4f28df0551c541a98bd6` |
| 108 | `variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/in/QueryTransferUseCase.java` | 14 | `b651162994ebf754c8c901dc498c89c7f9592717e2bd815623ad94d59d06e1b5` |
| 109 | `variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/in/TransferMoneyUseCase.java` | 37 | `12d8b1f3e2c19f17c3b616884c417b33c5aa85ecc58061f56e6a639a9edcb37c` |
| 110 | `variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/in/TransferView.java` | 18 | `797121f359c6375b87ae2209389dcdd3cd42a19e50f331373c050dabd1d8763c` |
| 111 | `variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/out/FailurePoint.java` | 11 | `3970bc7370536cf80e859cd71d7a0c9eb4b135631c0e83d452ae8f535e0a6325` |
| 112 | `variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/out/FaultPort.java` | 15 | `fa2a21863fad41279f153a47636527f8cf40216ac994ba1157b10031c2f7a5f1` |
| 113 | `variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/out/FixturePort.java` | 14 | `432b9c745fed6e90423ec06beed9bdc36ed9dcb3e5ef49c31691467ae44e10dc` |
| 114 | `variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/out/IdempotencyRaceException.java` | 21 | `a03069b1470c69a346cd0d1e37c37a7596f3acff31dd0e596c65d90e79f2c223` |
| 115 | `variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/out/LedgerPort.java` | 31 | `7a2a81797466e3b54a3d7734cafbca62096618aa77af6dabc2677dc65006302f` |
| 116 | `variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/out/LoadAccountsPort.java` | 37 | `410396c0eb4ce36b09b95669f54397e6eebc169ae3c458fd5fb868289cfc402b` |
| 117 | `variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/out/SaveAccountsPort.java` | 14 | `f28476de5ebe86001125fea129b675cfa1b5a816eef37dc86bd7c83e9d09eead` |
| 118 | `variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/out/TransferStorePort.java` | 47 | `210465d1b72d8d4094e22fd2e1c1c8120d57f50ecfdfcde72ae3ec3257709592` |
| 119 | `variants/hexagonal/src/main/java/com/senior/pocketbank/application/service/AuditService.java` | 62 | `82eecc53823ac2b240783a013a524c264642a7dfd12dcf5bcbbed3d28dc54e3a` |
| 120 | `variants/hexagonal/src/main/java/com/senior/pocketbank/application/service/QueryAccountsService.java` | 50 | `6177c3f96e60d52d07edd5af9a79f7b7d91d94a59e40cd6904c0698d1a885646` |
| 121 | `variants/hexagonal/src/main/java/com/senior/pocketbank/application/service/QueryTransferService.java` | 26 | `2a84fa6da5bd2754e2a193b0962df8c46a8ce111c1b8f7f81a725b16abbe4d31` |
| 122 | `variants/hexagonal/src/main/java/com/senior/pocketbank/application/service/TransferMoneyService.java` | 124 | `459f092a7d79f4a002d9ae8d80568bb1e3c597674f6483a6c9602b5486ef019d` |
| 123 | `variants/hexagonal/src/main/java/com/senior/pocketbank/application/service/Views.java` | 34 | `0beb1c1407104e71e91e6dd837f2cf70308be0e6a803be69d304c44f6b70a432` |
| 124 | `variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/LabController.java` | 130 | `438923a4310d51d8234c3941077e79e9addd9d5da6254438a6a0b55f3f386744` |
| 125 | `variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/LabDisabledController.java` | 24 | `ae1f9842bd306bee668822e89e4b46b7919249a72181355d99f5e5f57c227c35` |
| 126 | `variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/MemoryTransactionExecutor.java` | 34 | `3e0487d555196a9761bd40f5c13064519b5d896e4b63e3a9d60959f9e627b1d8` |
| 127 | `variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/PersistenceConfig.java` | 110 | `344e42230ddeda58788c4eaf0de612934d4610911a57999153a713e1e00950a6` |
| 128 | `variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/PocketBankProperties.java` | 32 | `1076762f4415aaf46c263d064c8ec697898df071b83f0a81d4c888d4cbfd94cf` |
| 129 | `variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/SpringTransactionExecutor.java` | 48 | `d7342f3017f89a67f24ee815171b371ed6aea03aa77041266776af3ac6818729` |
| 130 | `variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/StartupChecks.java` | 76 | `ed0cc6b1ef312f8d6580a9a5484386586c87349e2c7e60a5a27f4e8631efb786` |
| 131 | `variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/TransactionExecutor.java` | 33 | `c74f73c1e0ce149e13fbfa92a02922455c0dd07aeef2923092dc89b1d4245291` |
| 132 | `variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/TransactionalAuditUseCase.java` | 30 | `a61e4dc29ee26701f0114732cfb75caed69b8725199cc643190732b3561c9594` |
| 133 | `variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/TransactionalTransferUseCase.java` | 41 | `9988b4a6c8f20c48d3db98955d3474c88a039816e13d74016003c9a74fdffdc1` |
| 134 | `variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/UseCaseConfig.java` | 117 | `7378dfbf2b1d728e0dcfb6ccd223b6d1a2212c116cb8fb281890f013a7e3f73b` |
| 135 | `variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/WebConfig.java` | 27 | `578f01a885244ff34cef4e27a83731c4abc1a63a80335f01c7a9dcbab7e6be8c` |
| 136 | `variants/hexagonal/src/main/java/com/senior/pocketbank/domain/Account.java` | 24 | `54e9989d9ef1b94a7ec2a7a517ad3b8e4c2d8c36264770943fa145a6a5c089c1` |
| 137 | `variants/hexagonal/src/main/java/com/senior/pocketbank/domain/DomainException.java` | 85 | `c9ceead99380474910fa7689219bdfe415e3b4737a07a8b04013224cca286ee0` |
| 138 | `variants/hexagonal/src/main/java/com/senior/pocketbank/domain/Fixture.java` | 27 | `c994b88fa63c555a6b7e94c6d085051e22ae1f5e09bd549a9eb36d28fde20cc7` |
| 139 | `variants/hexagonal/src/main/java/com/senior/pocketbank/domain/InjectedFailureException.java` | 20 | `028f2aa10467334685f037bb0be8b7a724afb189b3b54d645b62a3575d5a6e32` |
| 140 | `variants/hexagonal/src/main/java/com/senior/pocketbank/domain/LedgerEntry.java` | 46 | `d59eded36fa0cb59eec1c5dbb602a377ac697f21f3efea7d239bd3846f37bbe0` |
| 141 | `variants/hexagonal/src/main/java/com/senior/pocketbank/domain/Transfer.java` | 22 | `5dcaa8af3e031064f530aa1c537f9a2dab57c4b8574d07d1f12de4d212ecd157` |
| 142 | `variants/hexagonal/src/main/java/com/senior/pocketbank/domain/TransferPolicy.java` | 167 | `1e9c117d53c0cfc0fe80eb57b957699b66e3db434591e22769303ed4b522e731` |
| 143 | `variants/hexagonal/src/main/resources/application.properties` | 32 | `e543db0e08f9f3aec1005ff537dca9765ee7b4ff0af0a8149d5f3f060718016a` |
| 144 | `variants/hexagonal/src/main/resources/db/schema.sql` | 39 | `20472579b7320a760558151fe819feae94b14d0d26a1c38b7593ab1dfbe0a605` |
| 145 | `variants/layered/src/main/java/com/senior/pocketbank/PocketBankApplication.java` | 27 | `c66c78d2dce8cdc7742f29a2ee0bece6678fbc64dcdeb5aac987ea9b38f5b7fa` |
| 146 | `variants/layered/src/main/java/com/senior/pocketbank/config/AppConfig.java` | 56 | `f9b5b21d22d520dcd4e4150bdf4ea5bf0b6e16dea3a0a6f394e419f761d1d720` |
| 147 | `variants/layered/src/main/java/com/senior/pocketbank/config/LabFaultPoint.java` | 40 | `fb8bc55892b0886fb5e2b3ee992421fab8e6a8783be871657deda6c6ab5c8aad` |
| 148 | `variants/layered/src/main/java/com/senior/pocketbank/config/PocketBankProperties.java` | 38 | `87d9b1c8eacb13d6d7872e6b4c7027ca20c6ae7a8dcf4dfa576fd70f7ff472d8` |
| 149 | `variants/layered/src/main/java/com/senior/pocketbank/model/Account.java` | 12 | `dec9762328ded19b812d63d8d7a167a1e43e01b1314668865eb2741a04a75f1a` |
| 150 | `variants/layered/src/main/java/com/senior/pocketbank/model/AccountNotFoundException.java` | 12 | `af7dd9056bc8b387d579342d3e064317356ed6efe39d5a149cc5ac8e403f7649` |
| 151 | `variants/layered/src/main/java/com/senior/pocketbank/model/AuditSummary.java` | 16 | `df17df36c4acd3593f5c4faf935b4038ed2dd00cad2c16ce5eeccad71dd6a8f2` |
| 152 | `variants/layered/src/main/java/com/senior/pocketbank/model/Direction.java` | 9 | `afc6ecff8f7d37df11f9fd6f8a91b38952007101798d3ca1d36b36a9a526a40b` |
| 153 | `variants/layered/src/main/java/com/senior/pocketbank/model/IdempotencyKeyReusedException.java` | 12 | `fe1eda2dd6066512bb7903b9149a815786e333be2b215dc17906c381300ffcd8` |
| 154 | `variants/layered/src/main/java/com/senior/pocketbank/model/IdempotencyRaceException.java` | 21 | `a87851113abed6985a2d751b911cb107546228adabc4f01a58ba1f0323a08912` |
| 155 | `variants/layered/src/main/java/com/senior/pocketbank/model/Ids.java` | 33 | `2c7b75a161710a8952e238e6c903dcfecae7992818dff241a9b8069cf09a2ab2` |
| 156 | `variants/layered/src/main/java/com/senior/pocketbank/model/InjectedFailureException.java` | 28 | `a37d846c7a2ae3893b56eb47cb3e2a2e1e35f04a43aa23fa1c19840360879ead` |
| 157 | `variants/layered/src/main/java/com/senior/pocketbank/model/InsufficientFundsException.java` | 12 | `b24c0e30d8fd62be6bc57951203e45f596d834ad855e25a07056154107561d7d` |
| 158 | `variants/layered/src/main/java/com/senior/pocketbank/model/InvalidAmountException.java` | 17 | `c07cacc062214d2f74dbdb76047233df7be4da2cc5809646e380c9ae2758362f` |
| 159 | `variants/layered/src/main/java/com/senior/pocketbank/model/LedgerEntry.java` | 12 | `c05d87b51a31e8339f224987f3fa74abb25f6cf6ea99b16e4e032576fe8fc15d` |
| 160 | `variants/layered/src/main/java/com/senior/pocketbank/model/LedgerTotals.java` | 11 | `63ec14d7fc85c3e07a0fa655cb1962a43ab1ad472b7c12ba1b09355e47d0904a` |
| 161 | `variants/layered/src/main/java/com/senior/pocketbank/model/PocketBankException.java` | 30 | `83eb08b65f9a95f7b5100f978031ab198c63189747ca70f34380a94a715886f3` |
| 162 | `variants/layered/src/main/java/com/senior/pocketbank/model/SameAccountException.java` | 12 | `8e763d8b05c924c3cdd41be3bbfc6f886dc3540e931fcc3836370ad59ee1466f` |
| 163 | `variants/layered/src/main/java/com/senior/pocketbank/model/TransferCommand.java` | 12 | `06bb60c32d839006fd6befdadbd5375eac4aa1203f631664662f62f3b1a87745` |
| 164 | `variants/layered/src/main/java/com/senior/pocketbank/model/TransferFailedException.java` | 27 | `ce92f22b0d19ba44ae4ea032e197a46738b68913f38a6f3cdcf566a6330ac518` |
| 165 | `variants/layered/src/main/java/com/senior/pocketbank/model/TransferNotFoundException.java` | 12 | `d64f9ec4dbac697454cc8168efd0da1cc873d5b45199b830dc54a1a8d4e5e711` |
| 166 | `variants/layered/src/main/java/com/senior/pocketbank/model/TransferRecord.java` | 22 | `08a601aacd263263ea6081b2167530a0a5291a6940598d786a1c02e6c370174d` |
| 167 | `variants/layered/src/main/java/com/senior/pocketbank/model/TransferResult.java` | 10 | `32d7bc5df8e270bf5e0fe52fee78eaad9dabbac97a241286e3005c47a8027380` |
| 168 | `variants/layered/src/main/java/com/senior/pocketbank/repository/AccountRepository.java` | 147 | `90b3db829bd24716f63b7f73ce797db26039f165174ba704ad12e87dc2c2335e` |
| 169 | `variants/layered/src/main/java/com/senior/pocketbank/repository/LedgerRepository.java` | 99 | `361147a588efbd68a95c6eb7e4bf0cef173c9f69281617c9104b37c7d810e760` |
| 170 | `variants/layered/src/main/java/com/senior/pocketbank/repository/SchemaInitializer.java` | 83 | `22fb42ee32f5e5ece1d8d16a8bfa7dd51cb6c84c71a9fe46b324f915c8c35055` |
| 171 | `variants/layered/src/main/java/com/senior/pocketbank/repository/TransferRepository.java` | 132 | `e16ac757e33d9044b68ecb8e17a5812f8de1d5f4bf6bb9b8b19aa1eea4d556ee` |
| 172 | `variants/layered/src/main/java/com/senior/pocketbank/repository/UniqueViolations.java` | 46 | `1787941b13b37b9d35500d9722558b58e2c93f566b0389c9196d655526c37a27` |
| 173 | `variants/layered/src/main/java/com/senior/pocketbank/service/AccountService.java` | 84 | `c265fe49f80fd6199598875ad31bbfe01c7f059280febc19e0218c4e4744f8a4` |
| 174 | `variants/layered/src/main/java/com/senior/pocketbank/service/AuditService.java` | 77 | `fc87d75b68f3cfa590ab8a1a02ee790a5e9a56431e242083deda5fa02031384f` |
| 175 | `variants/layered/src/main/java/com/senior/pocketbank/service/FailurePoint.java` | 14 | `64b8f669c9bfc465b0f15d6699b837db4d838c8c929e4099ad17979b94c39ed9` |
| 176 | `variants/layered/src/main/java/com/senior/pocketbank/service/FaultPoint.java` | 17 | `5b89d6d8da8e47e581347bf4f970c185694e2d924118afc814f3eef4ecd4e9df` |
| 177 | `variants/layered/src/main/java/com/senior/pocketbank/service/IdempotencyHasher.java` | 46 | `25acf6a0d6f9f5af9c11f1a2d6c8331449d30a63a377434265426807023372ef` |
| 178 | `variants/layered/src/main/java/com/senior/pocketbank/service/StartupChecks.java` | 86 | `26c654e9afcb5d4bc38cdb60e431bcf4d329f177f646a26e2de6b0bab79c8186` |
| 179 | `variants/layered/src/main/java/com/senior/pocketbank/service/TransferService.java` | 193 | `993e2654d9932d87e7e3306035ca333a6d357cbc0faeb1ae8ce99a215d940223` |
| 180 | `variants/layered/src/main/java/com/senior/pocketbank/web/AccountController.java` | 65 | `9e98a7e993004538de76362517411eb3c15b20364b01bd9ad60aa84c4cd511b7` |
| 181 | `variants/layered/src/main/java/com/senior/pocketbank/web/ApiError.java` | 50 | `23f9326a8adf6abe38a70d49f01682b7d0e80aa311294015cd1df1f2fc1ca0fd` |
| 182 | `variants/layered/src/main/java/com/senior/pocketbank/web/ApiException.java` | 61 | `74bffc24ff9af8e06059b398bc846d75576e9a40acb84fad7ad3bb3f083f1c39` |
| 183 | `variants/layered/src/main/java/com/senior/pocketbank/web/ApiExceptionHandler.java` | 139 | `1a3c395ddabf3c80a2405f12cc6e3cdfcbf6e9bcb9d012e13ce94da9fd270331` |
| 184 | `variants/layered/src/main/java/com/senior/pocketbank/web/AuditController.java` | 36 | `f39c1e09f1ad5b2e7284639ac44c86489819ef774310172032ff9c40194326e1` |
| 185 | `variants/layered/src/main/java/com/senior/pocketbank/web/LabController.java` | 90 | `1df413243e8009c4a31441df85c8c122ba628d1d1fafaf97cd6c15269c3ad977` |
| 186 | `variants/layered/src/main/java/com/senior/pocketbank/web/LabDisabledController.java` | 22 | `4826599b6658a5ed2f9605bfb00e26852b8f1c221e104590a707dd4d25767055` |
| 187 | `variants/layered/src/main/java/com/senior/pocketbank/web/Responses.java` | 162 | `40ef57dd68e822eeb44c3a9e2f351c3d14a0db406483001ec25b863e25e008f9` |
| 188 | `variants/layered/src/main/java/com/senior/pocketbank/web/StrictBodyReader.java` | 171 | `b01a0bd1cd4b928934818a335f5db42909f80c9946a727169e70661bd87eae16` |
| 189 | `variants/layered/src/main/java/com/senior/pocketbank/web/TransferController.java` | 116 | `b26133b3adaa5a2744875fae86b823792d6e95a184825aa54392ab26c6b11ce6` |
| 190 | `variants/layered/src/main/java/com/senior/pocketbank/web/TransferRequest.java` | 12 | `2035c7242f008ffa4a1d64ecf7e7e7beb8bc451dc2ed372b80b11a58242ffa03` |
| 191 | `variants/layered/src/main/resources/application.properties` | 35 | `8637f1d2af62375c463fc2ae3ca1ea5d7700a7de2dc9d8e728f4ff2413a5f86e` |
| 192 | `variants/layered/src/main/resources/db/schema.sql` | 40 | `167d4e3ff0d08725e13eb13cbd4f6e6f6731fe69dc8b927bd1f01b1d5627632d` |
| 193 | `variants/onion/src/main/java/com/senior/pocketbank/PocketBankApplication.java` | 26 | `de89405aaf1c0e72fc9125c70f1af851ab247472c12a942f23a7fc89570eae5a` |
| 194 | `variants/onion/src/main/java/com/senior/pocketbank/application/AccountApplicationService.java` | 94 | `a06db31ecff2c611e5e9d9b40318caeea832cda0dec6e1b45b00de5f4bdd6bab` |
| 195 | `variants/onion/src/main/java/com/senior/pocketbank/application/AccountView.java` | 12 | `0a9cff61f4bea30253ff2e6d3a33a907092cc99eaf144551fa89a9d03e46194b` |
| 196 | `variants/onion/src/main/java/com/senior/pocketbank/application/ApplicationException.java` | 46 | `4cdc90792d3431bfff3741756da8ae283ef913fc2ab66c64dfc8e4c793e542ac` |
| 197 | `variants/onion/src/main/java/com/senior/pocketbank/application/AuditApplicationService.java` | 73 | `72eaafb630d1a58b873f38babd01bb4bca82414b1fd36e64dd80f6a6ef74a0b1` |
| 198 | `variants/onion/src/main/java/com/senior/pocketbank/application/AuditSummary.java` | 16 | `e3b29402718e4402f44fed966da5cb6381f4600d77b4d18308787539b15cb68e` |
| 199 | `variants/onion/src/main/java/com/senior/pocketbank/application/FailureView.java` | 9 | `401894aef5e76556f844033373264c512aa490d5d4d6512f248f9893005e73d7` |
| 200 | `variants/onion/src/main/java/com/senior/pocketbank/application/FaultSwitch.java` | 25 | `0de1d3119c647565f13110496139dad0e5c532887ac6deb29aff3c44a9be280a` |
| 201 | `variants/onion/src/main/java/com/senior/pocketbank/application/InvalidInputException.java` | 33 | `22d91d8115cd7084ed503de32258c83f4fb67c2cddbe555eed1893198a009343` |
| 202 | `variants/onion/src/main/java/com/senior/pocketbank/application/LabApplicationService.java` | 86 | `01c7d998b5bb52edca35160d6fa9227d112a1d4c49bd38556de600b84a476bf7` |
| 203 | `variants/onion/src/main/java/com/senior/pocketbank/application/LabInfo.java` | 14 | `4e69d46b3f27d31955f97d1009bd9dfbbc91142c449589cf641225888a068afa` |
| 204 | `variants/onion/src/main/java/com/senior/pocketbank/application/LedgerEntryView.java` | 12 | `f1ff731cfbf7733b6579b09ac5d0b79be05409a04380b317d96d43b311dd47d9` |
| 205 | `variants/onion/src/main/java/com/senior/pocketbank/application/LedgerView.java` | 12 | `a175f07b1a32bf3da8b356e6fcdf4a8fc7e7f29421e6a0b0099a7fab9aaefed7` |
| 206 | `variants/onion/src/main/java/com/senior/pocketbank/application/NotFoundException.java` | 21 | `e7ee954433e197e01297659f070942340b8bea503ae04237925f79716c2645e7` |
| 207 | `variants/onion/src/main/java/com/senior/pocketbank/application/ResetResult.java` | 10 | `568946e38c8c5ec286db1cf00d900c0bb68fac528949f0fe1de714b704b5b615` |
| 208 | `variants/onion/src/main/java/com/senior/pocketbank/application/RuleViolationException.java` | 32 | `e929091cc40ce90d206e723c3f13b4c80be8c9ec245eb8f4046fec31e0f3aad7` |
| 209 | `variants/onion/src/main/java/com/senior/pocketbank/application/TransferApplicationService.java` | 205 | `8a32fc0c3f65ae234f04ca2568d97031201c6f521cccadad5194879f66fd7457` |
| 210 | `variants/onion/src/main/java/com/senior/pocketbank/application/TransferCommand.java` | 20 | `973d874fce780999185e1bf3a0454db50c6d5dd4e2e04c5bac1c9a110e9aebfa` |
| 211 | `variants/onion/src/main/java/com/senior/pocketbank/application/TransferFailedException.java` | 19 | `010298cd81c891de6f460fab328ed23940878672517280111a630339336fdb13` |
| 212 | `variants/onion/src/main/java/com/senior/pocketbank/application/TransferResult.java` | 10 | `d61699275dfe43d91a7e4400fae2812acf1be30b827af3900a51fa4d9e310132` |
| 213 | `variants/onion/src/main/java/com/senior/pocketbank/application/TransferView.java` | 18 | `601da285eb2c331452c059c55c52750fa94059404ef6a2754021f8ee2af455b2` |
| 214 | `variants/onion/src/main/java/com/senior/pocketbank/core/model/Account.java` | 59 | `bf83f1614afc44880bab74ac09a70ec684579c358db1a30d6d9cf8ab31d2bbb9` |
| 215 | `variants/onion/src/main/java/com/senior/pocketbank/core/model/DemoAccounts.java` | 27 | `28796e0d67a943c6962a751c257161e4770856b6acf43710c463914b36b3f092` |
| 216 | `variants/onion/src/main/java/com/senior/pocketbank/core/model/DomainException.java` | 20 | `8a18d1289e90a7642784cdaf3e1a4a493acd8157e54c5accf5499614eb2e2ac5` |
| 217 | `variants/onion/src/main/java/com/senior/pocketbank/core/model/InsufficientFundsException.java` | 18 | `cea55185b73be06d4d3bad9d4e959dc6729a2156aa89776ee018a0186ece5e76` |
| 218 | `variants/onion/src/main/java/com/senior/pocketbank/core/model/InvalidAmountException.java` | 16 | `af3107d600cc41d83023c7608e77e9ae648986b1d578ac44acae713b22e678e1` |
| 219 | `variants/onion/src/main/java/com/senior/pocketbank/core/model/LedgerEntry.java` | 23 | `182c2fd756f7c8b3c364962a933a6254e45cd7b3f5fb8bb37d44d077a66c19c1` |
| 220 | `variants/onion/src/main/java/com/senior/pocketbank/core/model/SameAccountException.java` | 16 | `80dfa21314f0b1ef2570cf7afc98538e66e02cb63d5bf2c8bde686e99484ab99` |
| 221 | `variants/onion/src/main/java/com/senior/pocketbank/core/model/Transfer.java` | 46 | `da1afe99fde86e6ca7b3ed23e8b6eb60abd3befc71426b696684468b452a00f2` |
| 222 | `variants/onion/src/main/java/com/senior/pocketbank/core/repository/AccountRepository.java` | 45 | `a9e15a35c29a9ca6d33db58af57651f103938d878cdbe4787cf375b499fbfb26` |
| 223 | `variants/onion/src/main/java/com/senior/pocketbank/core/repository/DuplicateIdempotencyKeyException.java` | 16 | `e563c118d247c1490c3d2c84c2b6b37b1af77778394828e3fca1a11be70c1ae4` |
| 224 | `variants/onion/src/main/java/com/senior/pocketbank/core/repository/FailurePoint.java` | 11 | `089d46a4dd0c8adb7accbaef460d51a114c7fdb1bc6130946c4a1e257e07d859` |
| 225 | `variants/onion/src/main/java/com/senior/pocketbank/core/repository/FaultPoint.java` | 16 | `6266e228525458aa3d7f5939a075517ffa4f444bb96226adf9782257e13edd40` |
| 226 | `variants/onion/src/main/java/com/senior/pocketbank/core/repository/FixtureRepository.java` | 16 | `c25560612349f1f671635278a4a3f096d3db8893e0b86a7f7bd4ecb2f31b71a7` |
| 227 | `variants/onion/src/main/java/com/senior/pocketbank/core/repository/LedgerRepository.java` | 31 | `3bcc876a27ee7d4f392b88417e3bbd3f0f7ca6d09c0c9a4d8d3bffc9d7109284` |
| 228 | `variants/onion/src/main/java/com/senior/pocketbank/core/repository/TransferRepository.java` | 51 | `c0d9d734669dd1dfb5f6b455283d45fe64caefc07d484c41438d6260ea12d253` |
| 229 | `variants/onion/src/main/java/com/senior/pocketbank/core/repository/UnitOfWork.java` | 34 | `4d297c952a9475a899202bbb840394b15b8b7442679abf4f976ffc1bb2eef8bd` |
| 230 | `variants/onion/src/main/java/com/senior/pocketbank/core/service/IdempotencyHasher.java` | 35 | `62e4fb50759123d8abf611881ed8511073470e36f1826ea5c204aab481a7af54` |
| 231 | `variants/onion/src/main/java/com/senior/pocketbank/core/service/TransferDomainService.java` | 106 | `60db3e275bf48de311a7e3f80886440baa580758878f27c91116da0d29d4c9b8` |
| 232 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/config/AppConfig.java` | 102 | `98826942014e83343ec24648c43774fe466401d202e0ecc15408f46b06b3a7f2` |
| 233 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/config/InjectedFailureException.java` | 22 | `283f4cf89d5a6c27a49eb8b9c4f6be86a94b38912da6566273ca51b19927a67c` |
| 234 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/config/LabFaultPoint.java` | 34 | `538cf41601db9098223c4eef212c1103fe6caaa2affa234b080b921954012f7a` |
| 235 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/config/PocketBankProperties.java` | 32 | `5441d9f6db95be1fc2563acd443f37f586e68cef542af2cb98305e9ca8237c83` |
| 236 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/config/SpringUnitOfWork.java` | 45 | `036bafe932c927c7ff3c949a087c479bb8ee5fc1630d45c7bc0b61dfb49af5cb` |
| 237 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/config/StartupChecks.java` | 73 | `164fc2cd410d9eb25c19faaa9a26c3449520fbc4ad09b333933aa3bed35ed23b` |
| 238 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/persistence/jdbc/JdbcAccountRepository.java` | 68 | `9eb7ed3920d8cc1a49e52db3cf396b970e7de6b29985b189d43dfb83bd10912e` |
| 239 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/persistence/jdbc/JdbcFixtureRepository.java` | 49 | `2353a5060b2e516cf489b11bd837a62d9b7a39ed4c1ba8916bd13a2f17aceec1` |
| 240 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/persistence/jdbc/JdbcLedgerRepository.java` | 60 | `da3c72db0c1daf0299dc9945d5b3f7a581999890d03231639946fe64fa231816` |
| 241 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/persistence/jdbc/JdbcSql.java` | 97 | `bb69d2b1368c0d192c896f95ced143fff81de746192322df6dc3e655b2f81547` |
| 242 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/persistence/jdbc/JdbcTransferRepository.java` | 92 | `3a0f42fa6102239d950d75445801f1cf971eec5feb0e733703eee5dde46b9e0d` |
| 243 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/persistence/jdbc/SchemaInitializer.java` | 90 | `7adea735763cdcd71f35c92090be5f02592a367314b76869866b08ea3627010f` |
| 244 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/persistence/memory/MemoryAccountRepository.java` | 68 | `d092673abff1e129a896562004e34ba423a966dba7b1f34ab6edb1ae7a7640c9` |
| 245 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/persistence/memory/MemoryFixtureRepository.java` | 33 | `6afe82d1113040ece118225cd483f72c9f93aba8ffa112ba63de03035e00c38d` |
| 246 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/persistence/memory/MemoryLedgerRepository.java` | 46 | `bae12124052f403c736da1d5f23a5d372c328e624182a2741ad63ae1813ec8e9` |
| 247 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/persistence/memory/MemoryState.java` | 49 | `9c3cb7dd7c22efc626eb165c9a585554f9b7975ea966f5bda26c734cb491b651` |
| 248 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/persistence/memory/MemoryStore.java` | 82 | `ab37758cb9d9c79c39643b31b35fcd79ea9f66de3ab2310bf6257ae940374c3d` |
| 249 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/persistence/memory/MemoryTransferRepository.java` | 64 | `707da06b48d67ceb08e01b6aa79c0afa2b301cdf127c3e453fa8c958e452f744` |
| 250 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/persistence/memory/MemoryUnitOfWork.java` | 55 | `b038e48f23b895143f5e1ef7dd2a86a716affbfb0f7d9a2fbc1fd55d3a2d5a13` |
| 251 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/web/AccountController.java` | 52 | `91f232aa638f7eead5f4be4785215287058672ac9841d517ab9b0d0aa30fb20f` |
| 252 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/web/ApiError.java` | 71 | `51a06c124e46b7e6babf17ab4a039fcb9b229ab299214b9275f3bafc3fe6ef92` |
| 253 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/web/ApiException.java` | 31 | `7392196a787f9744c66b65cc01bc506909d1c607553f3b26d105e841684ccc07` |
| 254 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/web/ApiExceptionHandler.java` | 120 | `3c588a8f412a5ad239b24cdcdce0771c9356eb3ce839395f1d9adcb8e777c6ac` |
| 255 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/web/AuditController.java` | 36 | `83e771646045e2f3d430c5c9c5d31b0843d75c4f0e4c5645741d01fd778b07ba` |
| 256 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/web/BodyReader.java` | 163 | `7482ceee0710f5a2f57484ac6dfdaa2d606251ef47c13ebb934024f5073f7e85` |
| 257 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/web/LabController.java` | 56 | `2398eb3710cadeabd6b95cc2485319545d2dbb3404fcac44415f782073b15552` |
| 258 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/web/LabDisabledController.java` | 21 | `50ad64ed519a58c276794e4c2ae65eec88933f66d5503cc87c00f4cbb57e7b10` |
| 259 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/web/Responses.java` | 52 | `c3151fa71f6c1519cc3d61a25c3716b21b5980c0d67353ad60cfe7aeb3626ca0` |
| 260 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/web/TransferController.java` | 89 | `1f80b71aac3a45891f4fc056e9f96d69a24cd7f2bea5740f0394263d59fa7ccc` |
| 261 | `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/web/WebMapperConfig.java` | 48 | `1751f47e84df463575909171dcd0b21633a9e6a362361c5f572b7394e8508ad7` |
| 262 | `variants/onion/src/main/resources/application.properties` | 29 | `9490d47a20864cc960e58a2dc0c21bae167d73ad7a788ac118a0a4fe12b039e7` |
| 263 | `variants/onion/src/main/resources/db/schema.sql` | 36 | `3eaa906ce49ca9e9a859d0df804f27bbb2cac5d67f3ef45a1a62c622f303ee20` |
| 264 | `tools/Compare.java` | 458 | `4c8f0ec4acfa62d11b01422c75f7b2d51071aa6473c0ac3b29db954cd4ef516b` |

## `env.example`

`````bash
# PocketBank Architecture Lab (Week 06) environment template. Non-secret defaults only.
#
# The spec names this file ".env.example"; the generation tool refuses to write paths starting with ".env", so the template is stored
# as "env.example". On the Mac, if you want the dotted name:  cp env.example .env
# scripts/lib.sh reads KEY=VALUE lines from ".env" for the key below ONLY (it never sources the file as shell code, and an exported
# variable always wins over the file). ".env" is git-ignored.
#
# NO SECRETS ARE STORED HERE. The database passwords are generated randomly by scripts/db-up.sh into .run/ (mode 600, git-ignored)
# and travel only through environment variables (PB_DB_PASSWORD, PB_DB_ADMIN_PASSWORD), never through a command line, a URL or a
# log. Do not add a password to this file: the scripts ignore PB_DB_PASSWORD and PB_DB_ADMIN_PASSWORD from here.
#
# The ports are fixed (rule 20000 + week*100 + n, all 127.0.0.1): layered 20601, clean 20602, hexagonal 20603, onion 20604,
# PostgreSQL 20605 (fixed in compose.yaml).

# Heap (-Xmx) for each application JVM started by scripts/start.sh; the flag --heap wins over this value.
PB_HEAP=256m
`````

## `.gitignore`

`````text
.run/
target/
*.log
.env
*.hprof
*.jfr
.idea/
*.iml
.vscode/
.DS_Store
`````

## `compose.yaml`

`````yaml
# PocketBank Architecture Lab (Week 06) - PostgreSQL 16 for the four jdbc adapters (one database, four schemas).
# GENERATED / NOT EXECUTED: nothing here has been started or tested (checks C-10, C-11 in docs/17-VERIFICATION.md).
#
# Start it through the scripts, never with a bare 'docker compose up':
#   bash scripts/db-up.sh            start (generates the passwords on the first run)
#   bash scripts/db-down.sh          stop and remove the container, keep the data volume
#   bash scripts/db-down.sh --volumes   also remove the data volume (all lab data is lost)
# The scripts generate every secret (48 hex characters each, kept in .run/, mode 600) and export them as PB_DB_ADMIN_PASSWORD and
# PB_DB_PASSWORD. This file refuses to start without them (the ':?' form), so a secret can never be defaulted to a literal in a
# committed file.
#
# Security notes
#  - Loopback only: the database port is published on 127.0.0.1 and nowhere else (20605, rule 20000 + week*100 + n).
#  - Secrets are generated per lab and are only handed to the container through environment variables. Anyone who can run
#    'docker inspect pocketbank-w06-db' on this machine can read them (container environment is not secret storage). That is
#    acceptable for a local laboratory and wrong for production (use a secret store, see docs/adr/ADR-014).
#  - The container superuser pocketbank_admin is used by the image and the init script only; no application ever uses it.
#    The applications connect as pocketbank_app (not a superuser), which owns the four schemas.
#  - Every script in scripts/ addresses this stack with '-p pocketbank-w06' or the container name pocketbank-w06-db only. Nothing
#    here prunes, removes or stops any other container, image, network or volume.
name: pocketbank-w06

services:
  db:
    # postgres:16 is a multi-architecture image (it has an ARM64 variant for Apple Silicon). Verify with
    # 'docker manifest inspect postgres:16'. On the Mac, pin it by digest once you have verified it:
    #   image: postgres:16@sha256:<digest printed by 'docker buildx imagetools inspect postgres:16'>
    image: postgres:16
    container_name: pocketbank-w06-db
    restart: "no"
    ports:
      - "127.0.0.1:20605:5432"
    environment:
      POSTGRES_DB: pocketbank
      POSTGRES_USER: pocketbank_admin
      POSTGRES_PASSWORD: "${PB_DB_ADMIN_PASSWORD:?run scripts/db-up.sh}"
      # Read by db/init/10-roles-and-schemas.sh (first start with an empty volume) to set the application role's password, and by the
      # login check in scripts/db-up.sh, which runs 'sh -c' INSIDE this container and sets PGPASSWORD from this variable there, so
      # no password is put on a host command line.
      PB_DB_PASSWORD: "${PB_DB_PASSWORD:?run scripts/db-up.sh}"
    volumes:
      - pocketbank-w06-pgdata:/var/lib/postgresql/data
      # The init script is mounted read-only: it runs once, on the first start with an empty volume.
      - ./db/init/10-roles-and-schemas.sh:/docker-entrypoint-initdb.d/10-roles-and-schemas.sh:ro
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

volumes:
  pocketbank-w06-pgdata:
    name: pocketbank-w06-pgdata
`````

## `db/init/10-roles-and-schemas.sh`

`````bash
#!/usr/bin/env bash
# 10-roles-and-schemas.sh - runs INSIDE the postgres container, once, on the first start with an empty data volume
# (mounted read-only into /docker-entrypoint-initdb.d by compose.yaml). GENERATED / NOT EXECUTED (check C-10).
#
# It creates the application role and the four schemas, one per architecture variant:
#   role   pocketbank_app   LOGIN, NOSUPERUSER, NOCREATEDB, NOCREATEROLE, password from the environment variable PB_DB_PASSWORD
#   schema pb_layered, pb_clean, pb_hexagonal, pb_onion     each owned by pocketbank_app
# The superuser role pocketbank_admin and the database pocketbank are created by the image itself (POSTGRES_USER, POSTGRES_DB).
# The variants create their TABLES themselves at startup (db/schema.sql through their own SchemaInitializer), inside the schema
# selected by the JDBC URL parameter currentSchema; this script only makes the schemas and the role.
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
-- superuser (POSTGRES_USER), so it is allowed to change these settings; they only affect this one psql session.
SET log_statement = 'none';
SET log_min_duration_statement = -1;
SET log_min_error_statement = 'panic';

-- Not a superuser, cannot create databases or roles: the application can only work inside what it owns.
CREATE ROLE pocketbank_app LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE PASSWORD :'app_password';

-- One schema per variant, owned by the application role (the owner may create the variant's tables in it).
CREATE SCHEMA pb_layered AUTHORIZATION pocketbank_app;
CREATE SCHEMA pb_clean AUTHORIZATION pocketbank_app;
CREATE SCHEMA pb_hexagonal AUTHORIZATION pocketbank_app;
CREATE SCHEMA pb_onion AUTHORIZATION pocketbank_app;

-- Nobody but the application role (and the superuser) may even connect to the database.
REVOKE ALL ON DATABASE pocketbank FROM PUBLIC;
GRANT CONNECT ON DATABASE pocketbank TO pocketbank_app;
EOSQL
)
`````

## `variants/clean/pom.xml`

`````xml
<?xml version="1.0" encoding="UTF-8"?>
<!--
  PocketBank Architecture Lab, variant CLEAN (Week 06) - independent Maven build, no shared parent.
  GENERATED / NOT EXECUTED: nothing here was resolved, compiled or run on the generation machine.
  UNVERIFIED (check C-01): Spring Boot 4.0.0 and the starter names below.
  UNVERIFIED (check C-02): ArchUnit core library 1.4.1 (the core library only: rules are called from plain JUnit tests).
  UNVERIFIED (check C-03): build-helper-maven-plugin adds the SHARED contract test sources of ../../contract to this build.
  Run from week-06: mvn -f variants/clean/pom.xml test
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

    <groupId>com.senior.pocketbank</groupId>
    <artifactId>pocketbank-clean</artifactId>
    <version>1.0.0</version>
    <name>pocketbank-clean</name>
    <description>Week 06 - PocketBank architecture lab: clean architecture variant (port 20602)</description>

    <properties>
        <java.version>21</java.version>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
        <archunit.version>1.4.1</archunit.version>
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
        <dependency>
            <groupId>com.tngtech.archunit</groupId>
            <artifactId>archunit</artifactId>
            <version>${archunit.version}</version>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <finalName>pocketbank-clean</finalName>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <configuration>
                    <mainClass>com.senior.pocketbank.PocketBankApplication</mainClass>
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
                                <!-- Shared black-box contract suite, compiled into every variant (ADR-001, ADR-010). -->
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

## `variants/hexagonal/pom.xml`

`````xml
<?xml version="1.0" encoding="UTF-8"?>
<!--
  PocketBank Architecture Lab, variant HEXAGONAL (Week 06) - independent Maven build, no shared parent.
  GENERATED / NOT EXECUTED: nothing here was resolved, compiled or run on the generation machine.
  UNVERIFIED (check C-01): Spring Boot 4.0.0 and the starter names below.
  UNVERIFIED (check C-02): ArchUnit core library 1.4.1 (the core library only: rules are called from plain JUnit tests).
  UNVERIFIED (check C-03): build-helper-maven-plugin adds the SHARED contract test sources of ../../contract to this build.
  Run from week-06: mvn -f variants/hexagonal/pom.xml test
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

    <groupId>com.senior.pocketbank</groupId>
    <artifactId>pocketbank-hexagonal</artifactId>
    <version>1.0.0</version>
    <name>pocketbank-hexagonal</name>
    <description>Week 06 - PocketBank architecture lab: hexagonal (ports and adapters) variant (port 20603)</description>

    <properties>
        <java.version>21</java.version>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
        <archunit.version>1.4.1</archunit.version>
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
        <dependency>
            <groupId>com.tngtech.archunit</groupId>
            <artifactId>archunit</artifactId>
            <version>${archunit.version}</version>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <finalName>pocketbank-hexagonal</finalName>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <configuration>
                    <mainClass>com.senior.pocketbank.PocketBankApplication</mainClass>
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
                                <!-- Shared black-box contract suite, compiled into every variant (ADR-001, ADR-010). -->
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

## `variants/layered/pom.xml`

`````xml
<?xml version="1.0" encoding="UTF-8"?>
<!--
  PocketBank Architecture Lab, variant LAYERED (Week 06) - independent Maven build, no shared parent.
  GENERATED / NOT EXECUTED: nothing here was resolved, compiled or run on the generation machine.
  UNVERIFIED (check C-01): Spring Boot 4.0.0 and the starter names below.
  UNVERIFIED (check C-02): ArchUnit core library 1.4.1 (the core library only: rules are called from plain JUnit tests).
  UNVERIFIED (check C-03): build-helper-maven-plugin adds the SHARED contract test sources of ../../contract to this build.
  Run from week-06: mvn -f variants/layered/pom.xml test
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

    <groupId>com.senior.pocketbank</groupId>
    <artifactId>pocketbank-layered</artifactId>
    <version>1.0.0</version>
    <name>pocketbank-layered</name>
    <description>Week 06 - PocketBank architecture lab: layered variant (port 20601)</description>

    <properties>
        <java.version>21</java.version>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
        <archunit.version>1.4.1</archunit.version>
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
        <dependency>
            <groupId>com.tngtech.archunit</groupId>
            <artifactId>archunit</artifactId>
            <version>${archunit.version}</version>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <finalName>pocketbank-layered</finalName>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <configuration>
                    <mainClass>com.senior.pocketbank.PocketBankApplication</mainClass>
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
                                <!-- Shared black-box contract suite, compiled into every variant (ADR-001, ADR-010). -->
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

## `variants/onion/pom.xml`

`````xml
<?xml version="1.0" encoding="UTF-8"?>
<!--
  PocketBank Architecture Lab, variant ONION (Week 06) - independent Maven build, no shared parent.
  GENERATED / NOT EXECUTED: nothing here was resolved, compiled or run on the generation machine.
  UNVERIFIED (check C-01): Spring Boot 4.0.0 and the starter names below.
  UNVERIFIED (check C-02): ArchUnit core library 1.4.1 (the core library only: rules are called from plain JUnit tests).
  UNVERIFIED (check C-03): build-helper-maven-plugin adds the SHARED contract test sources of ../../contract to this build.
  Run from week-06: mvn -f variants/onion/pom.xml test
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

    <groupId>com.senior.pocketbank</groupId>
    <artifactId>pocketbank-onion</artifactId>
    <version>1.0.0</version>
    <name>pocketbank-onion</name>
    <description>Week 06 - PocketBank architecture lab: onion architecture variant (port 20604)</description>

    <properties>
        <java.version>21</java.version>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
        <archunit.version>1.4.1</archunit.version>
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
        <dependency>
            <groupId>com.tngtech.archunit</groupId>
            <artifactId>archunit</artifactId>
            <version>${archunit.version}</version>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <finalName>pocketbank-onion</finalName>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <configuration>
                    <mainClass>com.senior.pocketbank.PocketBankApplication</mainClass>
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
                                <!-- Shared black-box contract suite, compiled into every variant (ADR-001, ADR-010). -->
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

## `variants/clean/src/main/java/com/senior/pocketbank/PocketBankApplication.java`

`````java
package com.senior.pocketbank;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * PocketBank Architecture Lab, variant CLEAN (Week 06): the account transfer built as concentric circles (entity, use case,
 * interface adapters, frameworks). HTTP on 127.0.0.1:20602. Role: application entry point, the only class in the root package.
 *
 * <p>This class only starts the container. Every collaborator is wired in {@code framework.config.WiringConfig}, so the two
 * inner rings never learn which web stack or which persistence runs around them. GENERATED / NOT EXECUTED.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class PocketBankApplication {

    /**
     * Starts the application.
     *
     * @param args command line arguments (for example {@code --pocketbank.persistence=jdbc})
     */
    public static void main(String[] args) {
        SpringApplication.run(PocketBankApplication.class, args);
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/adapter/persistence/jdbc/JdbcAccountGateway.java`

`````java
package com.senior.pocketbank.adapter.persistence.jdbc;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;

import com.senior.pocketbank.entity.Account;
import com.senior.pocketbank.usecase.AccountGateway;

/**
 * Interface adapter (jdbc persistence): implements the use-case ring's {@link AccountGateway} with plain SQL through
 * {@link JdbcClient}. The transaction is not opened here: it belongs to the surrounding {@code TransactionBoundary}, and
 * {@link JdbcClient} joins it through the shared connection.
 *
 * <p>Locking (ADR-008): {@link #lockForUpdate} issues ONE statement {@code WHERE id IN (?, ?) ORDER BY id FOR UPDATE}, so
 * the two rows are locked in ascending id order whichever way the transfer goes. {@code COLLATE "C"} fixes the order to
 * byte order, independent of the database locale.
 */
public final class JdbcAccountGateway implements AccountGateway {

    private static final String COLUMNS = "id, holder, balance_minor, opening_minor";

    private static final RowMapper<Account> MAPPER = (rs, rowNum) -> new Account(
            rs.getString("id"), rs.getString("holder"), rs.getLong("balance_minor"), rs.getLong("opening_minor"));

    private final JdbcClient jdbc;

    /**
     * Creates the gateway.
     *
     * @param jdbc the JDBC client of the variant's data source
     */
    public JdbcAccountGateway(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Account> findAll() {
        return jdbc.sql("SELECT " + COLUMNS + " FROM accounts ORDER BY id COLLATE \"C\"").query(MAPPER).list();
    }

    @Override
    public Optional<Account> findById(String id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM accounts WHERE id = :id").param("id", id).query(MAPPER).optional();
    }

    @Override
    public List<Account> lockForUpdate(String firstId, String secondId) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM accounts WHERE id IN (:a, :b) ORDER BY id COLLATE \"C\" FOR UPDATE")
                .param("a", firstId)
                .param("b", secondId)
                .query(MAPPER)
                .list();
    }

    @Override
    public void save(Account account) {
        int rows = jdbc.sql("UPDATE accounts SET balance_minor = :balance WHERE id = :id")
                .param("balance", account.balanceMinor())
                .param("id", account.id())
                .update();
        if (rows != 1) {
            throw new IllegalStateException("account row to update was not found");
        }
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/adapter/persistence/jdbc/JdbcFixtureGateway.java`

`````java
package com.senior.pocketbank.adapter.persistence.jdbc;

import org.springframework.jdbc.core.simple.JdbcClient;

import com.senior.pocketbank.entity.Account;
import com.senior.pocketbank.entity.Fixture;
import com.senior.pocketbank.usecase.FixtureGateway;

/**
 * Interface adapter (jdbc persistence): implements the lab's {@link FixtureGateway}. Runs inside the caller's transaction:
 * ledger first (it references transfers), then transfers, then the accounts are upserted back to the fixture, then the
 * sequence restarts at 1.
 */
public final class JdbcFixtureGateway implements FixtureGateway {

    private final JdbcClient jdbc;

    /**
     * Creates the gateway.
     *
     * @param jdbc the JDBC client of the variant's data source
     */
    public JdbcFixtureGateway(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void reset() {
        jdbc.sql("DELETE FROM ledger_entries").update();
        jdbc.sql("DELETE FROM transfers").update();
        for (Account account : Fixture.accounts()) {
            jdbc.sql("INSERT INTO accounts (id, holder, balance_minor, opening_minor) VALUES (:id, :holder, :balance, :opening) "
                            + "ON CONFLICT (id) DO UPDATE SET holder = EXCLUDED.holder, "
                            + "balance_minor = EXCLUDED.balance_minor, opening_minor = EXCLUDED.opening_minor")
                    .param("id", account.id())
                    .param("holder", account.holder())
                    .param("balance", account.balanceMinor())
                    .param("opening", account.openingMinor())
                    .update();
        }
        // setval(seq, 1, false): the NEXT nextval() returns 1.
        jdbc.sql("SELECT setval('transfer_seq', 1, false)").query(Long.class).single();
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/adapter/persistence/jdbc/JdbcLedgerGateway.java`

`````java
package com.senior.pocketbank.adapter.persistence.jdbc;

import java.util.List;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;

import com.senior.pocketbank.entity.Direction;
import com.senior.pocketbank.entity.LedgerEntry;
import com.senior.pocketbank.usecase.LedgerGateway;

/** Interface adapter (jdbc persistence): implements {@link LedgerGateway} over the append-only {@code ledger_entries} table. */
public final class JdbcLedgerGateway implements LedgerGateway {

    private static final RowMapper<LedgerEntry> MAPPER = (rs, rowNum) -> new LedgerEntry(
            rs.getString("transfer_id"),
            rs.getString("account_id"),
            Direction.valueOf(rs.getString("direction")),
            rs.getLong("amount_minor"),
            rs.getLong("balance_after_minor"));

    private final JdbcClient jdbc;

    /**
     * Creates the gateway.
     *
     * @param jdbc the JDBC client of the variant's data source
     */
    public JdbcLedgerGateway(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void append(LedgerEntry entry) {
        jdbc.sql("INSERT INTO ledger_entries (transfer_id, account_id, direction, amount_minor, balance_after_minor) "
                        + "VALUES (:transferId, :accountId, :direction, :amount, :balanceAfter)")
                .param("transferId", entry.transferId())
                .param("accountId", entry.accountId())
                .param("direction", entry.direction().name())
                .param("amount", entry.amountMinor())
                .param("balanceAfter", entry.balanceAfterMinor())
                .update();
    }

    @Override
    public List<LedgerEntry> findByAccount(String accountId) {
        // The bigserial id grows with every insert, so ordering by it is the order the lines were written in.
        return jdbc.sql("SELECT transfer_id, account_id, direction, amount_minor, balance_after_minor "
                        + "FROM ledger_entries WHERE account_id = :accountId ORDER BY id")
                .param("accountId", accountId)
                .query(MAPPER)
                .list();
    }

    @Override
    public long countEntries() {
        Long count = jdbc.sql("SELECT count(*) FROM ledger_entries").query(Long.class).single();
        return count;
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/adapter/persistence/jdbc/JdbcTransferGateway.java`

`````java
package com.senior.pocketbank.adapter.persistence.jdbc;

import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.Optional;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;

import com.senior.pocketbank.entity.TransferRecord;
import com.senior.pocketbank.usecase.DuplicateIdempotencyKeyException;
import com.senior.pocketbank.usecase.TransferGateway;

/**
 * Interface adapter (jdbc persistence): implements {@link TransferGateway} over PostgreSQL.
 *
 * <p>The idempotency race: two concurrent requests with one key can both pass the lookup. The loser fails on the unique
 * constraint of {@code transfers.idempotency_key} when it inserts. This adapter translates that technology error (SQLSTATE
 * 23505) into the use-case ring's {@link DuplicateIdempotencyKeyException}; the use case, which owns the transaction scope,
 * then re-runs the unit in a NEW transaction (PostgreSQL has already aborted the old one) and answers a replay.
 */
public final class JdbcTransferGateway implements TransferGateway {

    private static final String COLUMNS = "id, idempotency_key, request_hash, from_account, to_account, amount_minor, "
            + "from_balance_minor, to_balance_minor, created_at";

    private static final String UNIQUE_VIOLATION = "23505";

    private static final int MAX_CAUSE_DEPTH = 32;

    private static final RowMapper<TransferRecord> MAPPER = (rs, rowNum) -> new TransferRecord(
            rs.getString("id"),
            rs.getString("idempotency_key"),
            rs.getString("request_hash"),
            rs.getString("from_account"),
            rs.getString("to_account"),
            rs.getLong("amount_minor"),
            rs.getLong("from_balance_minor"),
            rs.getLong("to_balance_minor"),
            rs.getObject("created_at", OffsetDateTime.class).toInstant());

    private final JdbcClient jdbc;

    /**
     * Creates the gateway.
     *
     * @param jdbc the JDBC client of the variant's data source
     */
    public JdbcTransferGateway(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<TransferRecord> findByIdempotencyKey(String idempotencyKey) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM transfers WHERE idempotency_key = :key")
                .param("key", idempotencyKey)
                .query(MAPPER)
                .optional();
    }

    @Override
    public Optional<TransferRecord> findById(String id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM transfers WHERE id = :id").param("id", id).query(MAPPER).optional();
    }

    @Override
    public String nextId() {
        // A sequence is not rolled back: a failed transfer leaves a gap in the numbers, never a duplicate.
        Long next = jdbc.sql("SELECT nextval('transfer_seq')").query(Long.class).single();
        return String.format(Locale.ROOT, "TRF-%06d", next);
    }

    @Override
    public void insert(TransferRecord transfer) {
        try {
            jdbc.sql("INSERT INTO transfers (" + COLUMNS + ") VALUES (:id, :key, :hash, :from, :to, :amount, :fromBalance, "
                            + ":toBalance, :createdAt)")
                    .param("id", transfer.id())
                    .param("key", transfer.idempotencyKey())
                    .param("hash", transfer.requestHash())
                    .param("from", transfer.fromAccount())
                    .param("to", transfer.toAccount())
                    .param("amount", transfer.amountMinor())
                    .param("fromBalance", transfer.fromBalanceMinor())
                    .param("toBalance", transfer.toBalanceMinor())
                    .param("createdAt", OffsetDateTime.ofInstant(transfer.createdAt(), ZoneOffset.UTC))
                    .update();
        } catch (DataAccessException e) {
            if (isUniqueViolation(e)) {
                throw new DuplicateIdempotencyKeyException(e);
            }
            throw e;
        }
    }

    @Override
    public long countTransfers() {
        Long count = jdbc.sql("SELECT count(*) FROM transfers").query(Long.class).single();
        return count;
    }

    /** True when an SQLSTATE 23505 (unique_violation) is anywhere in the cause chain. */
    static boolean isUniqueViolation(Throwable error) {
        int depth = 0;
        for (Throwable cause = error; cause != null && depth < MAX_CAUSE_DEPTH; cause = cause.getCause(), depth++) {
            if (cause instanceof SQLException sql && UNIQUE_VIOLATION.equals(sql.getSQLState())) {
                return true;
            }
        }
        return false;
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/adapter/persistence/jdbc/SchemaInitializer.java`

`````java
package com.senior.pocketbank.adapter.persistence.jdbc;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Interface adapter (jdbc persistence): applies {@code db/schema.sql} once at startup, statement by statement through
 * {@link JdbcClient} (Boot's {@code spring.sql.init} is deliberately not used). Every statement is idempotent, so a restart
 * keeps the data. It is only created when {@code pocketbank.persistence=jdbc}, so the memory mode never connects.
 */
public final class SchemaInitializer implements InitializingBean {

    private static final String RESOURCE = "/db/schema.sql";

    private final JdbcClient jdbc;

    /**
     * Creates the initializer.
     *
     * @param jdbc the JDBC client of the variant's data source
     */
    public SchemaInitializer(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void afterPropertiesSet() {
        for (String statement : statements(loadScript())) {
            jdbc.sql(statement).update();
        }
    }

    /**
     * Reads the schema script from the class path.
     *
     * @return the script text
     */
    public static String loadScript() {
        try (InputStream in = SchemaInitializer.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("db/schema.sql is missing from the class path");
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

## `variants/clean/src/main/java/com/senior/pocketbank/adapter/persistence/memory/MemoryAccountGateway.java`

`````java
package com.senior.pocketbank.adapter.persistence.memory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.senior.pocketbank.entity.Account;
import com.senior.pocketbank.usecase.AccountGateway;

/**
 * Interface adapter (memory persistence): implements the use-case ring's {@link AccountGateway} over the in-memory state.
 * The "lock" of {@link #lockForUpdate} is the store's one global lock, already held by the surrounding unit of work, so
 * this method only has to return the rows in ascending id order, the same order the jdbc adapter locks them in.
 */
public final class MemoryAccountGateway implements AccountGateway {

    private final MemoryStore store;

    /**
     * Creates the gateway.
     *
     * @param store the shared in-memory store
     */
    public MemoryAccountGateway(MemoryStore store) {
        this.store = store;
    }

    @Override
    public List<Account> findAll() {
        return store.locked(state -> List.copyOf(state.accounts.values()));
    }

    @Override
    public Optional<Account> findById(String id) {
        return store.locked(state -> Optional.ofNullable(state.accounts.get(id)));
    }

    @Override
    public List<Account> lockForUpdate(String firstId, String secondId) {
        return store.locked(state -> {
            List<Account> found = new ArrayList<>(2);
            // Ascending id order, whatever the argument order (the contract of AccountGateway).
            String low = firstId.compareTo(secondId) <= 0 ? firstId : secondId;
            String high = low.equals(firstId) ? secondId : firstId;
            Account lowAccount = state.accounts.get(low);
            if (lowAccount != null) {
                found.add(lowAccount);
            }
            if (!high.equals(low)) {
                Account highAccount = state.accounts.get(high);
                if (highAccount != null) {
                    found.add(highAccount);
                }
            }
            return found;
        });
    }

    @Override
    public void save(Account account) {
        store.locked(state -> state.accounts.put(account.id(), account));
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/adapter/persistence/memory/MemoryFixtureGateway.java`

`````java
package com.senior.pocketbank.adapter.persistence.memory;

import com.senior.pocketbank.usecase.FixtureGateway;

/** Interface adapter (memory persistence): implements the lab's {@link FixtureGateway} by rebuilding the fixture state. */
public final class MemoryFixtureGateway implements FixtureGateway {

    private final MemoryStore store;

    /**
     * Creates the gateway.
     *
     * @param store the shared in-memory store
     */
    public MemoryFixtureGateway(MemoryStore store) {
        this.store = store;
    }

    @Override
    public void reset() {
        store.reset();
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/adapter/persistence/memory/MemoryLedgerGateway.java`

`````java
package com.senior.pocketbank.adapter.persistence.memory;

import java.util.List;

import com.senior.pocketbank.entity.LedgerEntry;
import com.senior.pocketbank.usecase.LedgerGateway;

/** Interface adapter (memory persistence): implements {@link LedgerGateway}; lines keep the order they were written in. */
public final class MemoryLedgerGateway implements LedgerGateway {

    private final MemoryStore store;

    /**
     * Creates the gateway.
     *
     * @param store the shared in-memory store
     */
    public MemoryLedgerGateway(MemoryStore store) {
        this.store = store;
    }

    @Override
    public void append(LedgerEntry entry) {
        store.locked(state -> state.ledger.add(entry));
    }

    @Override
    public List<LedgerEntry> findByAccount(String accountId) {
        return store.locked(state -> state.ledger.stream().filter(entry -> entry.accountId().equals(accountId)).toList());
    }

    @Override
    public long countEntries() {
        return store.locked(state -> (long) state.ledger.size());
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/adapter/persistence/memory/MemoryState.java`

`````java
package com.senior.pocketbank.adapter.persistence.memory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

import com.senior.pocketbank.entity.Account;
import com.senior.pocketbank.entity.Fixture;
import com.senior.pocketbank.entity.LedgerEntry;
import com.senior.pocketbank.entity.TransferRecord;

/**
 * Interface adapter (memory persistence): ALL mutable state of the in-memory bank in one object, so that a snapshot is one
 * call and a rollback is one reference swap. Not thread safe by itself: {@link MemoryStore} only hands it out under its
 * global lock.
 *
 * <p>The entities inside are immutable records, so copying the containers is a deep copy of everything mutable.
 */
final class MemoryState {

    /** Accounts by id; the natural String order is the ascending id order the contract needs. */
    final TreeMap<String, Account> accounts = new TreeMap<>();

    /** Transfers by id, in the order they were stored. */
    final LinkedHashMap<String, TransferRecord> transfersById = new LinkedHashMap<>();

    /** The same transfers by idempotency key. */
    final HashMap<String, TransferRecord> transfersByKey = new HashMap<>();

    /** All ledger lines in the order they were written. */
    final ArrayList<LedgerEntry> ledger = new ArrayList<>();

    /** The last transfer sequence number issued; part of the snapshot, so a rolled-back id is issued again. */
    long sequence;

    /** The opening state: the fixture accounts, nothing else, sequence at 0 (the next id is TRF-000001). */
    static MemoryState fixture() {
        MemoryState state = new MemoryState();
        for (Account account : Fixture.accounts()) {
            state.accounts.put(account.id(), account);
        }
        return state;
    }

    /** A deep copy: new containers holding the same immutable entities. */
    MemoryState copy() {
        MemoryState copy = new MemoryState();
        copy.accounts.putAll(accounts);
        for (Map.Entry<String, TransferRecord> entry : transfersById.entrySet()) {
            copy.transfersById.put(entry.getKey(), entry.getValue());
        }
        copy.transfersByKey.putAll(transfersByKey);
        copy.ledger.addAll(ledger);
        copy.sequence = sequence;
        return copy;
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/adapter/persistence/memory/MemoryStore.java`

`````java
package com.senior.pocketbank.adapter.persistence.memory;

import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Interface adapter (memory persistence): the in-memory "database" with its ONE global lock (brief 4.5).
 *
 * <p>A unit of work ({@link #inUnit}) takes the lock, snapshots the whole state, runs, and on any failure swaps the snapshot
 * back in before rethrowing. Because every unit holds the global lock for its whole duration, units never interleave: that
 * is the memory equivalent of ordered row locks, and two opposite transfers cannot deadlock. Reads outside a unit take the
 * same lock briefly, so they never see a half-applied transfer. Nested units are not supported.
 *
 * <p>Cost, stated honestly (known defect 2): a snapshot copies all state, O(state) per unit. Fine for a lab.
 */
public final class MemoryStore {

    private final ReentrantLock lock = new ReentrantLock();
    private MemoryState state = MemoryState.fixture();

    /**
     * Runs the work as one all-or-nothing unit under the global lock.
     *
     * @param work the work
     * @param <T>  result type
     * @return what the work returned
     * @throws IllegalStateException when the calling thread is already inside a unit (nesting is not supported)
     */
    public <T> T inUnit(Supplier<T> work) {
        if (lock.isHeldByCurrentThread()) {
            throw new IllegalStateException("nested units of work are not supported");
        }
        lock.lock();
        try {
            MemoryState snapshot = state.copy();
            try {
                return work.get();
            } catch (RuntimeException | Error failure) {
                state = snapshot; // restore by replacing the reference; the half-changed state is dropped
                throw failure;
            }
        } finally {
            lock.unlock();
        }
    }

    /** Restores the fixture: the two opening accounts, no transfers, no ledger lines, sequence at 0. */
    public void reset() {
        lock.lock();
        try {
            state = MemoryState.fixture();
        } finally {
            lock.unlock();
        }
    }

    /** Runs a read or a single change against the current state under the lock (re-entrant inside a unit). */
    <T> T locked(Function<MemoryState, T> action) {
        lock.lock();
        try {
            return action.apply(state);
        } finally {
            lock.unlock();
        }
    }

    /** True while some thread holds the global lock (used by the tests to prove the lock is released). */
    boolean isLockHeld() {
        return lock.isLocked();
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/adapter/persistence/memory/MemoryTransactionBoundary.java`

`````java
package com.senior.pocketbank.adapter.persistence.memory;

import java.util.function.Supplier;

import com.senior.pocketbank.usecase.TransactionBoundary;

/**
 * Interface adapter (memory persistence): implements the use-case ring's {@link TransactionBoundary} with the store's
 * snapshot-and-restore unit of work. The use case that calls it is the same class that runs over JDBC.
 */
public final class MemoryTransactionBoundary implements TransactionBoundary {

    private final MemoryStore store;

    /**
     * Creates the boundary.
     *
     * @param store the shared in-memory store
     */
    public MemoryTransactionBoundary(MemoryStore store) {
        this.store = store;
    }

    @Override
    public <T> T execute(Supplier<T> work) {
        return store.inUnit(work);
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/adapter/persistence/memory/MemoryTransferGateway.java`

`````java
package com.senior.pocketbank.adapter.persistence.memory;

import java.util.Locale;
import java.util.Optional;

import com.senior.pocketbank.entity.TransferRecord;
import com.senior.pocketbank.usecase.DuplicateIdempotencyKeyException;
import com.senior.pocketbank.usecase.TransferGateway;

/**
 * Interface adapter (memory persistence): implements {@link TransferGateway}. Transfers are kept by id and by idempotency
 * key; the id sequence lives in the snapshot, so a rolled-back transfer gives its number back.
 */
public final class MemoryTransferGateway implements TransferGateway {

    private final MemoryStore store;

    /**
     * Creates the gateway.
     *
     * @param store the shared in-memory store
     */
    public MemoryTransferGateway(MemoryStore store) {
        this.store = store;
    }

    @Override
    public Optional<TransferRecord> findByIdempotencyKey(String idempotencyKey) {
        return store.locked(state -> Optional.ofNullable(state.transfersByKey.get(idempotencyKey)));
    }

    @Override
    public Optional<TransferRecord> findById(String id) {
        return store.locked(state -> Optional.ofNullable(state.transfersById.get(id)));
    }

    @Override
    public String nextId() {
        return store.locked(state -> {
            state.sequence++;
            return String.format(Locale.ROOT, "TRF-%06d", state.sequence);
        });
    }

    @Override
    public void insert(TransferRecord transfer) {
        store.locked(state -> {
            if (state.transfersByKey.containsKey(transfer.idempotencyKey())) {
                throw new DuplicateIdempotencyKeyException(new IllegalStateException("key already in the in-memory index"));
            }
            state.transfersById.put(transfer.id(), transfer);
            state.transfersByKey.put(transfer.idempotencyKey(), transfer);
            return null;
        });
    }

    @Override
    public long countTransfers() {
        return store.locked(state -> (long) state.transfersById.size());
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/adapter/web/AccountController.java`

`````java
package com.senior.pocketbank.adapter.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.usecase.GetAccount;
import com.senior.pocketbank.usecase.GetAccounts;
import com.senior.pocketbank.usecase.GetLedger;

import tools.jackson.databind.json.JsonMapper;

/**
 * Interface adapter (web), controller of {@code /api/v1/accounts}. Thin: each endpoint calls one query use case and maps its
 * response model to a view. Refusals arrive as domain exceptions and are translated by the {@link ApiExceptionHandler}.
 */
@RestController
@RequestMapping("/api/v1")
public class AccountController {

    private final GetAccounts getAccounts;
    private final GetAccount getAccount;
    private final GetLedger getLedger;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param getAccounts list use case
     * @param getAccount  single account use case
     * @param getLedger   ledger use case
     * @param mapper      the single web-layer mapper
     */
    public AccountController(GetAccounts getAccounts, GetAccount getAccount, GetLedger getLedger, JsonMapper mapper) {
        this.getAccounts = getAccounts;
        this.getAccount = getAccount;
        this.getLedger = getLedger;
        this.mapper = mapper;
    }

    /**
     * All accounts.
     *
     * @return 200 with the account list
     */
    @GetMapping("/accounts")
    public ResponseEntity<String> list() {
        return Responses.ok(mapper, Views.accounts(getAccounts.execute()));
    }

    /**
     * One account.
     *
     * @param id the account id
     * @return 200 with the account, 400 invalid_account_id or 404 account_not_found
     */
    @GetMapping("/accounts/{id}")
    public ResponseEntity<String> get(@PathVariable("id") String id) {
        return Responses.ok(mapper, Views.account(getAccount.execute(id)));
    }

    /**
     * The ledger of one account, oldest line first.
     *
     * @param id the account id
     * @return 200 with the ledger, 400 invalid_account_id or 404 account_not_found
     */
    @GetMapping("/accounts/{id}/ledger")
    public ResponseEntity<String> ledger(@PathVariable("id") String id) {
        return Responses.ok(mapper, Views.ledger(getLedger.execute(id)));
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/adapter/web/ApiError.java`

`````java
package com.senior.pocketbank.adapter.web;

import tools.jackson.databind.json.JsonMapper;

/**
 * Interface adapter (web): the one error body of the whole HTTP surface, {@code {"status":422,"error":"insufficient_funds",
 * "message":"..."}}, exactly these three fields in this order. The message never contains a stack trace, a class name or SQL.
 *
 * @param status  HTTP status, repeated in the body
 * @param error   stable machine-readable code
 * @param message human-readable, safe text
 */
public record ApiError(int status, String error, String message) {

    /**
     * Renders this error with the shared mapper (the property order is the record component order).
     *
     * @param mapper the single web-layer mapper
     * @return the JSON text
     */
    public String toJson(JsonMapper mapper) {
        return mapper.writeValueAsString(this);
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/adapter/web/ApiErrors.java`

`````java
package com.senior.pocketbank.adapter.web;

import com.senior.pocketbank.usecase.FailureKind;

/**
 * Interface adapter (web): the ONE place that knows which status, code and message text belongs to which failure. The
 * use-case ring speaks in {@link FailureKind}; here it becomes HTTP. Every code and every message appears exactly once.
 */
public final class ApiErrors {

    /** Code of a malformed or ill-typed request body or parameter. */
    public static final String INVALID_REQUEST = "invalid_request";
    /** Code of a missing {@code Idempotency-Key} header. */
    public static final String IDEMPOTENCY_KEY_REQUIRED = "idempotency_key_required";
    /** Code of a media type other than JSON in UTF-8. */
    public static final String UNSUPPORTED_MEDIA_TYPE = "unsupported_media_type";
    /** Code of an unknown path. */
    public static final String NOT_FOUND = "not_found";
    /** Code of a known path with the wrong method. */
    public static final String METHOD_NOT_ALLOWED = "method_not_allowed";
    /** Code of an unexpected failure outside a transfer. */
    public static final String INTERNAL_ERROR = "internal_error";
    /** Code of any other framework-level client error. */
    public static final String REQUEST_ERROR = "request_error";

    private ApiErrors() {
    }

    /**
     * Translates a use-case failure into the HTTP error.
     *
     * @param kind the classified failure
     * @return status, code and message
     */
    public static ApiError forKind(FailureKind kind) {
        return switch (kind) {
            case INVALID_IDEMPOTENCY_KEY -> new ApiError(400, "invalid_idempotency_key",
                    "the Idempotency-Key must be 8 to 64 characters of letters, digits, dot, dash or underscore");
            case INVALID_AMOUNT -> new ApiError(422, "invalid_amount", "amountMinor must be between 1 and 100000000");
            case SAME_ACCOUNT -> new ApiError(422, "same_account", "fromAccount and toAccount must be different accounts");
            case ACCOUNT_NOT_FOUND -> new ApiError(404, "account_not_found", "the account does not exist");
            case INSUFFICIENT_FUNDS -> new ApiError(422, "insufficient_funds", "the balance is below the amount");
            case IDEMPOTENCY_KEY_REUSED -> new ApiError(422, "idempotency_key_reused",
                    "the Idempotency-Key was already used for a different request");
            case INVALID_ACCOUNT_ID -> new ApiError(400, "invalid_account_id",
                    "the account id must be 1 to 32 characters of letters, digits or dash");
            case TRANSFER_NOT_FOUND -> new ApiError(404, "transfer_not_found", "the transfer does not exist");
            case TRANSFER_FAILED -> new ApiError(500, "transfer_failed",
                    "the transfer could not be completed; nothing was changed");
        };
    }

    /** The request body is not what the contract accepts. */
    static ApiException invalidRequest() {
        return new ApiException(new ApiError(400, INVALID_REQUEST, "the request is invalid"));
    }

    /** The {@code Idempotency-Key} header is missing. */
    static ApiException idempotencyKeyRequired() {
        return new ApiException(new ApiError(400, IDEMPOTENCY_KEY_REQUIRED, "the Idempotency-Key header is required"));
    }

    /** The media type is not {@code application/json} in UTF-8. */
    static ApiException unsupportedMediaType() {
        return new ApiException(new ApiError(415, UNSUPPORTED_MEDIA_TYPE, "the request must be application/json in UTF-8"));
    }

    /** Public variant of {@link #invalidRequest()} for the framework layer's lab endpoint. */
    public static ApiException invalidRequestParameter() {
        return invalidRequest();
    }

    /** Message of the 404 for an unknown path. */
    static ApiError notFound() {
        return new ApiError(404, NOT_FOUND, "no such resource");
    }

    /** Message of the 405 for a known path with an unsupported method. */
    static ApiError methodNotAllowed() {
        return new ApiError(405, METHOD_NOT_ALLOWED, "the method is not allowed for this resource");
    }

    /** The last-resort 500 outside a transfer; never reveals a cause. */
    static ApiError internalError() {
        return new ApiError(500, INTERNAL_ERROR, "an unexpected error occurred");
    }

    /** Any other client error produced by the framework (for example 406 or 413). */
    static ApiError requestError(int status) {
        return new ApiError(status, REQUEST_ERROR, "the request could not be processed");
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/adapter/web/ApiException.java`

`````java
package com.senior.pocketbank.adapter.web;

/**
 * Interface adapter (web): an HTTP-level failure detected by the web adapter itself (media type, JSON shape, missing header,
 * a bad lab parameter). Business failures are NOT this type: they are domain exceptions classified by the use-case ring.
 */
public final class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final transient ApiError error;

    /**
     * Creates the exception.
     *
     * @param error the error body to send
     */
    public ApiException(ApiError error) {
        super(error.message());
        this.error = error;
    }

    /**
     * The error body to send.
     *
     * @return the error
     */
    public ApiError error() {
        return error;
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/adapter/web/ApiExceptionHandler.java`

`````java
package com.senior.pocketbank.adapter.web;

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

import com.senior.pocketbank.entity.DomainException;
import com.senior.pocketbank.usecase.FailureKind;

import tools.jackson.databind.json.JsonMapper;

/**
 * Interface adapter (web): turns every failure that escapes a controller into the contract error body.
 * <ul>
 *   <li>{@link ApiException}: an HTTP-level problem found by this adapter, with its own status and code;</li>
 *   <li>{@link DomainException} (a read use case refused): classified by the use-case ring's {@link FailureKind} and
 *       translated by {@link ApiErrors}, so this class repeats no status table;</li>
 *   <li>framework problems (through {@link ResponseEntityExceptionHandler}): 404 not_found, 405 method_not_allowed, 415
 *       unsupported_media_type, any other 400 invalid_request;</li>
 *   <li>everything else: 500 internal_error with a generic message; the details go to the server log only.</li>
 * </ul>
 * The body is written as a JSON string through the shared mapper, so it does not depend on message converter selection.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private final JsonMapper mapper;

    /**
     * Creates the handler.
     *
     * @param mapper the single web-layer mapper
     */
    public ApiExceptionHandler(JsonMapper mapper) {
        this.mapper = mapper;
    }

    /** HTTP-level failures detected by the controllers. */
    @ExceptionHandler(ApiException.class)
    ResponseEntity<String> handleApi(ApiException e) {
        return body(e.error());
    }

    /** Business failures of the read use cases. */
    @ExceptionHandler(DomainException.class)
    ResponseEntity<String> handleDomain(DomainException e) {
        return body(ApiErrors.forKind(FailureKind.of(e)));
    }

    /** Last resort: no stack trace, class name or message reaches the client. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<String> handleUnexpected(Exception e) {
        LOG.error("unexpected error", e);
        return body(ApiErrors.internalError());
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        int status = statusCode.value();
        ApiError error;
        if (status >= 500) {
            LOG.error("framework error {}", status, ex);
            error = ApiErrors.internalError();
        } else {
            error = switch (status) {
                case 400 -> ApiErrors.invalidRequestParameter().error();
                case 404 -> ApiErrors.notFound();
                case 405 -> ApiErrors.methodNotAllowed();
                case 415 -> ApiErrors.unsupportedMediaType().error();
                default -> ApiErrors.requestError(status);
            };
        }
        // keep protocol headers such as Allow on a 405; the body is always our JSON
        HttpHeaders copy = new HttpHeaders();
        if (headers != null) {
            copy.putAll(headers);
        }
        copy.setContentType(MediaType.APPLICATION_JSON);
        return new ResponseEntity<>(error.toJson(mapper), copy, HttpStatusCode.valueOf(error.status()));
    }

    private ResponseEntity<String> body(ApiError error) {
        return Responses.json(error.status(), error.toJson(mapper));
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/adapter/web/AuditController.java`

`````java
package com.senior.pocketbank.adapter.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.usecase.GetAuditSummary;

import tools.jackson.databind.json.JsonMapper;

/** Interface adapter (web), controller of {@code /api/v1/audit}: one query use case, one view. */
@RestController
@RequestMapping("/api/v1")
public class AuditController {

    private final GetAuditSummary getAuditSummary;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param getAuditSummary the audit use case
     * @param mapper          the single web-layer mapper
     */
    public AuditController(GetAuditSummary getAuditSummary, JsonMapper mapper) {
        this.getAuditSummary = getAuditSummary;
        this.mapper = mapper;
    }

    /**
     * The audit summary.
     *
     * @return 200 with the summary
     */
    @GetMapping("/audit/summary")
    public ResponseEntity<String> summary() {
        return Responses.ok(mapper, Views.audit(getAuditSummary.execute()));
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/adapter/web/RequestBodies.java`

`````java
package com.senior.pocketbank.adapter.web;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Interface adapter (web): reads and judges the SHAPE of a transfer request, with no servlet and no Spring type, so every
 * rule can be tested with plain JUnit. The body is read and parsed here, not by Spring's message converter, so the
 * strictness does not depend on a framework default.
 *
 * <p>Shape means: media type JSON in UTF-8; valid UTF-8; syntactically valid JSON without duplicate names or trailing
 * tokens; an object with exactly the three known properties; strings for the accounts; for {@code amountMinor} an INTEGRAL
 * number that fits a long (a fraction, an exponent, a string or a huge value is rejected). The VALUES (key format, range,
 * existence) are the use case's business. Parser messages are never returned (they may quote the body).
 */
public final class RequestBodies {

    /** Largest accepted body; a transfer request is under 200 bytes. */
    public static final int MAX_BODY_BYTES = 16 * 1024;

    private static final Set<String> TRANSFER_FIELDS = Set.of("fromAccount", "toAccount", "amountMinor");

    private RequestBodies() {
    }

    /**
     * The shape-checked fields of a transfer request.
     *
     * @param fromAccount source id as sent
     * @param toAccount   destination id as sent
     * @param amountMinor amount as sent
     */
    public record TransferBody(String fromAccount, String toAccount, long amountMinor) {
    }

    /**
     * Requires {@code application/json}; a charset parameter is allowed only if it is UTF-8.
     *
     * @param contentType the raw Content-Type header, may be null
     * @throws ApiException 415 unsupported_media_type
     */
    public static void requireJsonContentType(String contentType) {
        if (contentType == null) {
            throw ApiErrors.unsupportedMediaType();
        }
        String[] parts = contentType.split(";", -1);
        if (!"application/json".equalsIgnoreCase(parts[0].strip())) {
            throw ApiErrors.unsupportedMediaType();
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
                    throw ApiErrors.unsupportedMediaType();
                }
            }
        }
    }

    /**
     * Reads the body, at most {@link #MAX_BODY_BYTES}.
     *
     * @param in the request stream
     * @return the bytes
     * @throws IOException  when the stream fails
     * @throws ApiException 400 invalid_request when the body is larger than the limit
     */
    public static byte[] readLimited(InputStream in) throws IOException {
        byte[] bytes = in.readNBytes(MAX_BODY_BYTES + 1);
        if (bytes.length > MAX_BODY_BYTES) {
            throw ApiErrors.invalidRequest();
        }
        return bytes;
    }

    /**
     * Parses and shape-checks a transfer request body.
     *
     * @param mapper the strict web-layer mapper
     * @param bytes  the raw body
     * @return the three fields
     * @throws ApiException 400 invalid_request for every shape violation
     */
    public static TransferBody parseTransfer(JsonMapper mapper, byte[] bytes) {
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException e) {
            throw ApiErrors.invalidRequest();
        }
        if (text.isBlank()) {
            throw ApiErrors.invalidRequest(); // an empty body
        }
        JsonNode root;
        try {
            root = mapper.readTree(text);
        } catch (JacksonException e) {
            throw ApiErrors.invalidRequest();
        }
        if (root == null || !root.isObject()) {
            throw ApiErrors.invalidRequest();
        }
        for (String name : root.propertyNames()) {
            if (!TRANSFER_FIELDS.contains(name)) {
                throw ApiErrors.invalidRequest();
            }
        }
        return new TransferBody(requiredString(root, "fromAccount"), requiredString(root, "toAccount"),
                requiredInteger(root, "amountMinor"));
    }

    private static String requiredString(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isString()) {
            throw ApiErrors.invalidRequest();
        }
        return node.stringValue();
    }

    private static long requiredInteger(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isIntegralNumber() || !node.canConvertToLong()) {
            throw ApiErrors.invalidRequest();
        }
        return node.longValue();
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/adapter/web/Responses.java`

`````java
package com.senior.pocketbank.adapter.web;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import tools.jackson.databind.json.JsonMapper;

/**
 * Interface adapter (web): turns values and presenter replies into {@code ResponseEntity<String>} bodies. Bodies are
 * written as text from the shared mapper, so the field order and the exact status do not depend on message converter
 * selection.
 */
public final class Responses {

    private Responses() {
    }

    /**
     * A JSON response from a prepared body.
     *
     * @param status HTTP status
     * @param body   JSON text
     * @return the response
     */
    public static ResponseEntity<String> json(int status, String body) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(body);
    }

    /**
     * A 200 JSON response from a value.
     *
     * @param mapper the single web-layer mapper
     * @param value  a record or map
     * @return the response
     */
    public static ResponseEntity<String> ok(JsonMapper mapper, Object value) {
        return json(200, mapper.writeValueAsString(value));
    }

    /**
     * The HTTP form of a transfer presenter reply; a replay carries {@code Idempotent-Replay: true}.
     *
     * @param reply what the presenter collected
     * @return the response
     */
    public static ResponseEntity<String> of(WebReply reply) {
        ResponseEntity.BodyBuilder builder = ResponseEntity.status(reply.status()).contentType(MediaType.APPLICATION_JSON);
        if (reply.replay()) {
            builder.header("Idempotent-Replay", "true");
        }
        return builder.body(reply.body());
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/adapter/web/TransferController.java`

`````java
package com.senior.pocketbank.adapter.web;

import java.io.IOException;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.usecase.GetTransfer;
import com.senior.pocketbank.usecase.TransferMoney;
import com.senior.pocketbank.usecase.TransferRequest;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.databind.json.JsonMapper;

/**
 * Interface adapter (web), controller of {@code /api/v1/transfers}. Thin: it checks the HTTP shape (media type, JSON,
 * header presence), builds a {@link TransferRequest}, hands it to the {@link TransferMoney} input boundary together with a
 * fresh {@link TransferPresenter}, and returns what the presenter collected. It knows no rule of the transfer.
 *
 * <p>Check order (the contract): media type, JSON shape, header presence; the key FORMAT, the amount range and everything
 * after are the use case's. A malformed body is therefore judged before the key.
 */
@RestController
@RequestMapping("/api/v1")
public class TransferController {

    private final TransferMoney transferMoney;
    private final GetTransfer getTransfer;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param transferMoney the input boundary of the transfer use case
     * @param getTransfer   the read use case
     * @param mapper        the single web-layer mapper
     */
    public TransferController(TransferMoney transferMoney, GetTransfer getTransfer, JsonMapper mapper) {
        this.transferMoney = transferMoney;
        this.getTransfer = getTransfer;
        this.mapper = mapper;
    }

    /**
     * Executes a transfer: 201 with the new transfer, or 200 with {@code Idempotent-Replay: true} for a replay.
     *
     * @param request the servlet request (the body is read here, strictly)
     * @return the reply built by the presenter
     * @throws IOException when the body cannot be read
     */
    @PostMapping("/transfers")
    public ResponseEntity<String> create(HttpServletRequest request) throws IOException {
        RequestBodies.requireJsonContentType(request.getContentType());
        RequestBodies.TransferBody body = RequestBodies.parseTransfer(mapper, RequestBodies.readLimited(request.getInputStream()));
        String key = request.getHeader("Idempotency-Key");
        if (key == null) {
            throw ApiErrors.idempotencyKeyRequired();
        }
        TransferPresenter presenter = new TransferPresenter(mapper);
        transferMoney.execute(new TransferRequest(key, body.fromAccount(), body.toAccount(), body.amountMinor()), presenter);
        return Responses.of(presenter.reply());
    }

    /**
     * One stored transfer.
     *
     * @param id the transfer id
     * @return 200 with the transfer, or 404 transfer_not_found
     */
    @GetMapping("/transfers/{id}")
    public ResponseEntity<String> get(@PathVariable("id") String id) {
        return Responses.ok(mapper, Views.transfer(getTransfer.execute(id)));
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/adapter/web/TransferPresenter.java`

`````java
package com.senior.pocketbank.adapter.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.senior.pocketbank.usecase.FailureKind;
import com.senior.pocketbank.usecase.TransferFailure;
import com.senior.pocketbank.usecase.TransferOutputBoundary;
import com.senior.pocketbank.usecase.TransferResponse;

import tools.jackson.databind.json.JsonMapper;

/**
 * Interface adapter (web), PRESENTER: implements the use-case ring's {@link TransferOutputBoundary}. The interactor calls
 * one of its three methods; the presenter turns that into the HTTP reply (status, JSON text, replay flag) and keeps it for
 * the controller. One instance serves ONE request, so it can hold state without any thread-safety concern.
 *
 * <p>The direction of the dependency is the point: this class depends on the use-case ring's interface, never the other way.
 */
public final class TransferPresenter implements TransferOutputBoundary {

    private static final Logger LOG = LoggerFactory.getLogger(TransferPresenter.class);

    private final JsonMapper mapper;
    private WebReply reply;

    /**
     * Creates a presenter for one request.
     *
     * @param mapper the single web-layer mapper
     */
    public TransferPresenter(JsonMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void presentSuccess(TransferResponse response) {
        reply = new WebReply(201, mapper.writeValueAsString(Views.transfer(response)), false);
    }

    @Override
    public void presentReplay(TransferResponse response) {
        reply = new WebReply(200, mapper.writeValueAsString(Views.transfer(response)), true);
    }

    @Override
    public void presentFailure(TransferFailure failure) {
        if (failure.kind() == FailureKind.TRANSFER_FAILED) {
            // The client only learns "transfer_failed"; the cause (an injected fault, a storage error) stays in the log.
            LOG.error("transfer failed after rollback", failure.cause());
        }
        ApiError error = ApiErrors.forKind(failure.kind());
        reply = new WebReply(error.status(), error.toJson(mapper), false);
    }

    /**
     * The collected reply.
     *
     * @return the reply
     * @throws IllegalStateException when the interactor delivered nothing (a contract violation of the use case)
     */
    public WebReply reply() {
        if (reply == null) {
            throw new IllegalStateException("the use case delivered no result");
        }
        return reply;
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/adapter/web/Views.java`

`````java
package com.senior.pocketbank.adapter.web;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

import com.senior.pocketbank.entity.LedgerEntry;
import com.senior.pocketbank.usecase.AccountResponse;
import com.senior.pocketbank.usecase.AuditResponse;
import com.senior.pocketbank.usecase.LedgerResponse;
import com.senior.pocketbank.usecase.TransferResponse;

/**
 * Interface adapter (web): the view models, the exact JSON shapes of the contract. Record component order IS the JSON field
 * order. The use-case response models carry plain values; the currency constant, the status text and the time format are
 * decided here, in the presentation.
 */
public final class Views {

    /** Currency of every account, a constant of the presentation. */
    public static final String CURRENCY = "INR";

    /** Status text of a stored transfer. */
    public static final String COMPLETED = "COMPLETED";

    private Views() {
    }

    /**
     * One account.
     *
     * @param id           account id
     * @param holder       holder
     * @param currency     always INR
     * @param balanceMinor balance
     */
    public record AccountView(String id, String holder, String currency, long balanceMinor) {
    }

    /**
     * The account list.
     *
     * @param accounts accounts ascending by id
     */
    public record AccountsView(List<AccountView> accounts) {
    }

    /**
     * One ledger line.
     *
     * @param transferId        the transfer
     * @param direction         DEBIT or CREDIT
     * @param amountMinor       amount
     * @param balanceAfterMinor balance after the line
     */
    public record LedgerEntryView(String transferId, String direction, long amountMinor, long balanceAfterMinor) {
    }

    /**
     * The ledger of an account.
     *
     * @param accountId the account
     * @param entries   lines, oldest first
     */
    public record LedgerView(String accountId, List<LedgerEntryView> entries) {
    }

    /**
     * A transfer.
     *
     * @param transferId       id
     * @param fromAccount      source
     * @param toAccount        destination
     * @param amountMinor      amount
     * @param status           always COMPLETED
     * @param fromBalanceMinor source balance after
     * @param toBalanceMinor   destination balance after
     * @param createdAt        UTC ISO-8601 with seconds and Z
     */
    public record TransferView(String transferId, String fromAccount, String toAccount, long amountMinor, String status,
                               long fromBalanceMinor, long toBalanceMinor, String createdAt) {
    }

    /**
     * The audit summary.
     *
     * @param accounts          number of accounts
     * @param totalMinor        sum of balances
     * @param openingTotalMinor sum of opening balances
     * @param balanced          conservation and ledger check
     * @param transfers         number of transfers
     * @param ledgerEntries     number of ledger lines
     */
    public record AuditView(int accounts, long totalMinor, long openingTotalMinor, boolean balanced, long transfers,
                            long ledgerEntries) {
    }

    /**
     * Maps one account response.
     *
     * @param response the use-case response
     * @return the view
     */
    public static AccountView account(AccountResponse response) {
        return new AccountView(response.id(), response.holder(), CURRENCY, response.balanceMinor());
    }

    /**
     * Maps the account list.
     *
     * @param responses the use-case responses
     * @return the view
     */
    public static AccountsView accounts(List<AccountResponse> responses) {
        return new AccountsView(responses.stream().map(Views::account).toList());
    }

    /**
     * Maps a ledger response.
     *
     * @param response the use-case response
     * @return the view
     */
    public static LedgerView ledger(LedgerResponse response) {
        List<LedgerEntryView> lines = response.entries().stream().map(Views::entry).toList();
        return new LedgerView(response.accountId(), lines);
    }

    /**
     * Maps a transfer response.
     *
     * @param response the use-case response
     * @return the view
     */
    public static TransferView transfer(TransferResponse response) {
        return new TransferView(response.transferId(), response.fromAccount(), response.toAccount(), response.amountMinor(),
                COMPLETED, response.fromBalanceMinor(), response.toBalanceMinor(), time(response.createdAt()));
    }

    /**
     * Maps an audit response.
     *
     * @param response the use-case response
     * @return the view
     */
    public static AuditView audit(AuditResponse response) {
        return new AuditView(response.accounts(), response.totalMinor(), response.openingTotalMinor(), response.balanced(),
                response.transfers(), response.ledgerEntries());
    }

    private static LedgerEntryView entry(LedgerEntry entry) {
        return new LedgerEntryView(entry.transferId(), entry.direction().name(), entry.amountMinor(),
                entry.balanceAfterMinor());
    }

    /** UTC ISO-8601 with seconds and a trailing Z, for example {@code 2026-01-01T00:00:00Z}. */
    static String time(Instant instant) {
        return DateTimeFormatter.ISO_INSTANT.format(instant.truncatedTo(ChronoUnit.SECONDS));
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/adapter/web/WebJson.java`

`````java
package com.senior.pocketbank.adapter.web;

import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Interface adapter (web): the single factory of the web layer's strict JSON mapper (Jackson 3, immutable and thread safe).
 * <ul>
 *   <li>Property order is the record component order: Jackson 3 sorts alphabetically by default, so that is switched off
 *       explicitly; the contract fixes the field order.</li>
 *   <li>Duplicate property names and trailing tokens are syntax errors when a request body is read.</li>
 *   <li>Every timestamp in a view is a String, so no time module is needed.</li>
 * </ul>
 * The wiring in the framework ring registers the result as a bean; the tests call this factory directly.
 */
public final class WebJson {

    private WebJson() {
    }

    /**
     * Builds the mapper.
     *
     * @return a new strict mapper
     */
    public static JsonMapper newMapper() {
        return JsonMapper.builder()
                .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
                .build();
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/adapter/web/WebReply.java`

`````java
package com.senior.pocketbank.adapter.web;

/**
 * Interface adapter (web): the framework-free result of a presenter, a status, a JSON text and the replay flag. The
 * controller turns it into a {@code ResponseEntity}; keeping Spring out of this type lets the presenter be tested with
 * plain JUnit.
 *
 * @param status HTTP status
 * @param body   JSON text
 * @param replay true when the reply answers a replayed idempotency key
 */
public record WebReply(int status, String body, boolean replay) {
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/entity/Account.java`

`````java
package com.senior.pocketbank.entity;

import java.util.Objects;

/**
 * Entity ring: a bank account. Immutable: {@link #debit} and {@link #credit} return the new state, so a rule can be
 * evaluated without touching storage. The balance can never be negative; that invariant is enforced here, not by a caller.
 *
 * @param id           account id (see {@link Identifiers#isAccountId})
 * @param holder       account holder, fictional
 * @param balanceMinor current balance in minor units (1 INR = 100), never negative
 * @param openingMinor opening balance in minor units, the starting point of the audit
 */
public record Account(String id, String holder, long balanceMinor, long openingMinor) {

    /** Validates the invariants. */
    public Account {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(holder, "holder");
        if (balanceMinor < 0) {
            throw new IllegalArgumentException("balance must not be negative");
        }
        if (openingMinor < 0) {
            throw new IllegalArgumentException("opening balance must not be negative");
        }
    }

    /**
     * Removes money.
     *
     * @param amountMinor positive amount in minor units
     * @return the account with the lower balance
     * @throws InsufficientFundsException when the balance is below the amount (an amount equal to the balance is allowed)
     */
    public Account debit(long amountMinor) {
        requirePositive(amountMinor);
        if (amountMinor > balanceMinor) {
            throw new InsufficientFundsException();
        }
        return new Account(id, holder, balanceMinor - amountMinor, openingMinor);
    }

    /**
     * Adds money.
     *
     * @param amountMinor positive amount in minor units
     * @return the account with the higher balance
     */
    public Account credit(long amountMinor) {
        requirePositive(amountMinor);
        return new Account(id, holder, Math.addExact(balanceMinor, amountMinor), openingMinor);
    }

    private static void requirePositive(long amountMinor) {
        if (amountMinor <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/entity/AccountNotFoundException.java`

`````java
package com.senior.pocketbank.entity;

/** Entity ring: the account does not exist (also raised for ids that cannot exist). */
public final class AccountNotFoundException extends DomainException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception. */
    public AccountNotFoundException() {
        super("account not found");
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/entity/Direction.java`

`````java
package com.senior.pocketbank.entity;

/** Entity ring: the side of a ledger entry. A transfer writes one DEBIT (source) and one CREDIT (destination). */
public enum Direction {
    /** Money leaves the account. */
    DEBIT,
    /** Money enters the account. */
    CREDIT
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/entity/DomainException.java`

`````java
package com.senior.pocketbank.entity;

/**
 * Entity ring: base class of every business-rule violation. The text is a constant diagnostic for logs and tests; the HTTP
 * message a client sees is chosen by the web adapter (one place), never taken from here.
 */
public abstract class DomainException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message constant diagnostic text without user data
     */
    protected DomainException(String message) {
        super(message);
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/entity/Fixture.java`

`````java
package com.senior.pocketbank.entity;

import java.util.List;

/**
 * Entity ring: the opening state of the lab bank, two fictional accounts with INR 1,000.00 each. Both persistence adapters
 * build their starting state from here, so memory and jdbc can never disagree about the fixture.
 */
public final class Fixture {

    /** Id of the first fixture account. */
    public static final String ACCOUNT_A = "ACC-A";

    /** Id of the second fixture account. */
    public static final String ACCOUNT_B = "ACC-B";

    /** Opening balance of each account in minor units. */
    public static final long OPENING_MINOR = 100_000L;

    private Fixture() {
    }

    /**
     * The fixture accounts, ascending by id.
     *
     * @return a fresh immutable list
     */
    public static List<Account> accounts() {
        return List.of(
                new Account(ACCOUNT_A, "Asha Rao", OPENING_MINOR, OPENING_MINOR),
                new Account(ACCOUNT_B, "Bala Iyer", OPENING_MINOR, OPENING_MINOR));
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/entity/IdempotencyKeyReusedException.java`

`````java
package com.senior.pocketbank.entity;

/** Entity ring: the idempotency key was already used for a DIFFERENT request (another from, to or amount). */
public final class IdempotencyKeyReusedException extends DomainException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception. */
    public IdempotencyKeyReusedException() {
        super("idempotency key was already used for a different request");
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/entity/Identifiers.java`

`````java
package com.senior.pocketbank.entity;

import java.util.regex.Pattern;

/**
 * Entity ring: the formats of the identifiers the business talks about (account id, transfer id, idempotency key). They are
 * business rules, so they live in the innermost ring and every outer ring asks here instead of keeping its own regex.
 */
public final class Identifiers {

    private static final Pattern ACCOUNT_ID = Pattern.compile("^[A-Za-z0-9-]{1,32}$");
    private static final Pattern TRANSFER_ID = Pattern.compile("^TRF-[0-9]{6}$");
    private static final Pattern IDEMPOTENCY_KEY = Pattern.compile("^[A-Za-z0-9._-]{8,64}$");

    private Identifiers() {
    }

    /**
     * Tells whether the text is a well-formed account id.
     *
     * @param value the candidate, may be null
     * @return true for 1 to 32 characters of letters, digits and dash
     */
    public static boolean isAccountId(String value) {
        return value != null && ACCOUNT_ID.matcher(value).matches();
    }

    /**
     * Tells whether the text is a well-formed transfer id.
     *
     * @param value the candidate, may be null
     * @return true for {@code TRF-} followed by six digits
     */
    public static boolean isTransferId(String value) {
        return value != null && TRANSFER_ID.matcher(value).matches();
    }

    /**
     * Tells whether the text is a well-formed idempotency key.
     *
     * @param value the candidate, may be null
     * @return true for 8 to 64 characters of letters, digits, dot, underscore and dash
     */
    public static boolean isIdempotencyKey(String value) {
        return value != null && IDEMPOTENCY_KEY.matcher(value).matches();
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/entity/InsufficientFundsException.java`

`````java
package com.senior.pocketbank.entity;

/** Entity ring: the balance of the source account is below the amount to debit. */
public final class InsufficientFundsException extends DomainException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception. */
    public InsufficientFundsException() {
        super("balance is below the amount");
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/entity/InvalidAccountIdException.java`

`````java
package com.senior.pocketbank.entity;

/** Entity ring: an account id does not match the account id format (a read request judged it malformed). */
public final class InvalidAccountIdException extends DomainException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception. */
    public InvalidAccountIdException() {
        super("account id has an invalid format");
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/entity/InvalidAmountException.java`

`````java
package com.senior.pocketbank.entity;

/** Entity ring: the transfer amount is outside the allowed range of 1 to 100000000 minor units. */
public final class InvalidAmountException extends DomainException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception. */
    public InvalidAmountException() {
        super("amount is outside the allowed range");
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/entity/InvalidIdempotencyKeyException.java`

`````java
package com.senior.pocketbank.entity;

/** Entity ring: the idempotency key does not match the allowed format (8 to 64 characters of letters, digits, dot, dash, underscore). */
public final class InvalidIdempotencyKeyException extends DomainException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception. */
    public InvalidIdempotencyKeyException() {
        super("idempotency key has an invalid format");
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/entity/LedgerEntry.java`

`````java
package com.senior.pocketbank.entity;

import java.util.Objects;

/**
 * Entity ring: one line of the append-only ledger of an account.
 *
 * @param transferId        the transfer that wrote the line
 * @param accountId         the account the line belongs to
 * @param direction         DEBIT or CREDIT
 * @param amountMinor       positive amount in minor units
 * @param balanceAfterMinor the account balance right after the line, never negative
 */
public record LedgerEntry(String transferId, String accountId, Direction direction, long amountMinor, long balanceAfterMinor) {

    /** Validates the invariants. */
    public LedgerEntry {
        Objects.requireNonNull(transferId, "transferId");
        Objects.requireNonNull(accountId, "accountId");
        Objects.requireNonNull(direction, "direction");
        if (amountMinor <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
        if (balanceAfterMinor < 0) {
            throw new IllegalArgumentException("balance after must not be negative");
        }
    }

    /**
     * Builds the debit line of a transfer.
     *
     * @param transferId        the transfer
     * @param accountId         the source account
     * @param amountMinor       the amount
     * @param balanceAfterMinor the source balance after the debit
     * @return the line
     */
    public static LedgerEntry debit(String transferId, String accountId, long amountMinor, long balanceAfterMinor) {
        return new LedgerEntry(transferId, accountId, Direction.DEBIT, amountMinor, balanceAfterMinor);
    }

    /**
     * Builds the credit line of a transfer.
     *
     * @param transferId        the transfer
     * @param accountId         the destination account
     * @param amountMinor       the amount
     * @param balanceAfterMinor the destination balance after the credit
     * @return the line
     */
    public static LedgerEntry credit(String transferId, String accountId, long amountMinor, long balanceAfterMinor) {
        return new LedgerEntry(transferId, accountId, Direction.CREDIT, amountMinor, balanceAfterMinor);
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/entity/RequestFingerprint.java`

`````java
package com.senior.pocketbank.entity;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Entity ring: the meaning of a transfer request as a SHA-256 fingerprint of {@code from|to|amount}. The idempotency rule
 * compares fingerprints, not request text, so reordered JSON fields or extra whitespace still count as the same request.
 */
public final class RequestFingerprint {

    private RequestFingerprint() {
    }

    /**
     * Computes the fingerprint.
     *
     * @param fromAccount source id
     * @param toAccount   destination id
     * @param amountMinor amount in minor units
     * @return 64 lower-case hexadecimal characters
     */
    public static String of(String fromAccount, String toAccount, long amountMinor) {
        String text = fromAccount + "|" + toAccount + "|" + amountMinor;
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is mandatory in every Java runtime; reaching this line means a broken installation.
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/entity/SameAccountException.java`

`````java
package com.senior.pocketbank.entity;

/** Entity ring: source and destination of a transfer are the same account. */
public final class SameAccountException extends DomainException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception. */
    public SameAccountException() {
        super("source and destination account are the same");
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/entity/TransferNotFoundException.java`

`````java
package com.senior.pocketbank.entity;

/** Entity ring: no transfer is stored under the requested id (also raised for ids that cannot exist). */
public final class TransferNotFoundException extends DomainException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception. */
    public TransferNotFoundException() {
        super("transfer not found");
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/entity/TransferRecord.java`

`````java
package com.senior.pocketbank.entity;

import java.time.Instant;
import java.util.Objects;

/**
 * Entity ring: a completed transfer as it is stored. It carries the balances after the transfer, so a replay of the same
 * idempotency key can answer with the SAME body without recomputing anything from later state.
 *
 * @param id               transfer id ({@code TRF-000001})
 * @param idempotencyKey   the key the client sent
 * @param requestHash      SHA-256 fingerprint of the request meaning, see {@link RequestFingerprint}
 * @param fromAccount      source account id
 * @param toAccount        destination account id
 * @param amountMinor      amount in minor units
 * @param fromBalanceMinor source balance after the transfer
 * @param toBalanceMinor   destination balance after the transfer
 * @param createdAt        creation time, truncated to seconds
 */
public record TransferRecord(String id, String idempotencyKey, String requestHash, String fromAccount, String toAccount,
                             long amountMinor, long fromBalanceMinor, long toBalanceMinor, Instant createdAt) {

    /** Validates the invariants. */
    public TransferRecord {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        Objects.requireNonNull(requestHash, "requestHash");
        Objects.requireNonNull(fromAccount, "fromAccount");
        Objects.requireNonNull(toAccount, "toAccount");
        Objects.requireNonNull(createdAt, "createdAt");
    }

    /**
     * Tells whether a new request has the same meaning as the one that created this transfer.
     *
     * @param otherRequestHash fingerprint of the new request
     * @return true for a replay, false for a key that is reused for something else
     */
    public boolean isSameRequest(String otherRequestHash) {
        return requestHash.equals(otherRequestHash);
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/entity/TransferRules.java`

`````java
package com.senior.pocketbank.entity;

/**
 * Entity ring: the business rules of one transfer, as pure functions. No storage, no clock, no framework: a rule can be
 * tested with plain JUnit by building two {@link Account} values.
 *
 * <p>The ORDER in which an outer ring applies them is the use case's decision (key, amount, distinct accounts, then
 * funds); this class only owns what each rule means.
 */
public final class TransferRules {

    /** Smallest transferable amount in minor units. */
    public static final long MIN_AMOUNT_MINOR = 1L;

    /** Largest transferable amount in minor units (INR 1,000,000.00). */
    public static final long MAX_AMOUNT_MINOR = 100_000_000L;

    private TransferRules() {
    }

    /**
     * The two accounts after a transfer.
     *
     * @param from the source after the debit
     * @param to   the destination after the credit
     */
    public record Plan(Account from, Account to) {
    }

    /**
     * Rule: the idempotency key has the allowed format.
     *
     * @param key the key from the request
     * @throws InvalidIdempotencyKeyException when the format is wrong
     */
    public static void checkIdempotencyKey(String key) {
        if (!Identifiers.isIdempotencyKey(key)) {
            throw new InvalidIdempotencyKeyException();
        }
    }

    /**
     * Rule: the amount is between {@link #MIN_AMOUNT_MINOR} and {@link #MAX_AMOUNT_MINOR}, both inclusive.
     *
     * @param amountMinor the amount from the request
     * @throws InvalidAmountException when outside the range
     */
    public static void checkAmount(long amountMinor) {
        if (amountMinor < MIN_AMOUNT_MINOR || amountMinor > MAX_AMOUNT_MINOR) {
            throw new InvalidAmountException();
        }
    }

    /**
     * Rule: a transfer needs two different accounts.
     *
     * @param fromAccount source id
     * @param toAccount   destination id
     * @throws SameAccountException when both ids are equal
     */
    public static void checkDistinct(String fromAccount, String toAccount) {
        if (fromAccount.equals(toAccount)) {
            throw new SameAccountException();
        }
    }

    /**
     * Rule: the source must hold at least the amount (an amount equal to the balance is allowed); computes both new states.
     *
     * @param from        the source as loaded
     * @param to          the destination as loaded
     * @param amountMinor a valid amount
     * @return the two accounts after the transfer; the inputs are not changed
     * @throws InsufficientFundsException when the source balance is below the amount
     */
    public static Plan plan(Account from, Account to, long amountMinor) {
        Account debited = from.debit(amountMinor);
        Account credited = to.credit(amountMinor);
        return new Plan(debited, credited);
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/framework/config/InjectedFailureException.java`

`````java
package com.senior.pocketbank.framework.config;

import com.senior.pocketbank.usecase.FailurePoint;

/**
 * Framework ring: the failure the lab throws when an armed {@link FailurePoint} is reached. It is a plain
 * {@link RuntimeException} owned by this ring, so the inner rings treat it like any unexpected error: roll back, report
 * {@code transfer_failed}.
 */
public final class InjectedFailureException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param point the point that was armed and reached
     */
    public InjectedFailureException(FailurePoint point) {
        super("injected failure at " + point);
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/framework/config/LabController.java`

`````java
package com.senior.pocketbank.framework.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.adapter.web.ApiErrors;
import com.senior.pocketbank.adapter.web.Responses;
import com.senior.pocketbank.entity.Fixture;
import com.senior.pocketbank.usecase.FailurePoint;
import com.senior.pocketbank.usecase.FixtureGateway;
import com.senior.pocketbank.usecase.TransactionBoundary;

import tools.jackson.databind.json.JsonMapper;

/**
 * Framework ring: the lab endpoints {@code /lab/**} (reset, failure injection, info). The class exists only when
 * {@code pocketbank.lab.enabled=true}; otherwise nothing is mapped under {@code /lab} and every request answers 404
 * {@code not_found}. It lives in the outermost ring because it is tooling for the lab, not a use case: it drives the
 * {@link FixtureGateway} and the {@link LabFaultPoint} directly. Loopback binding is enforced by {@link StartupChecks}.
 */
@RestController
@RequestMapping("/lab")
@ConditionalOnProperty(name = "pocketbank.lab.enabled", havingValue = "true")
public class LabController {

    /** The variant name reported by {@code /lab/info}. */
    static final String VARIANT = "clean";

    /** Where this variant puts the transaction scope; exact text shared with the contract suite. */
    static final String TRANSACTION_PLACEMENT = "use case calls the TransactionBoundary port (owned by the use-case ring)";

    private final PocketBankProperties props;
    private final FixtureGateway fixtures;
    private final TransactionBoundary transactions;
    private final LabFaultPoint faults;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param props        the bound properties
     * @param fixtures     the lab reset gateway of the active persistence
     * @param transactions the transaction scope of the active persistence
     * @param faults       the failure-injection bean
     * @param mapper       the single web-layer mapper
     */
    public LabController(PocketBankProperties props, FixtureGateway fixtures, TransactionBoundary transactions,
                         LabFaultPoint faults, JsonMapper mapper) {
        this.props = props;
        this.fixtures = fixtures;
        this.transactions = transactions;
        this.faults = faults;
        this.mapper = mapper;
    }

    /**
     * Body of {@code POST /lab/reset}.
     *
     * @param status   always {@code reset}
     * @param accounts number of fixture accounts restored
     */
    public record ResetBody(String status, int accounts) {
    }

    /**
     * Body of {@code POST /lab/failure}.
     *
     * @param failureAt the armed point after the call
     */
    public record FailureBody(String failureAt) {
    }

    /**
     * Body of {@code GET /lab/info}.
     *
     * @param variant              always {@code clean}
     * @param persistence          {@code memory} or {@code jdbc}
     * @param transactionPlacement where this variant puts the transaction scope
     * @param failureAt            the armed point
     * @param labEnabled           always true here (the controller exists only in lab mode)
     */
    public record InfoBody(String variant, String persistence, String transactionPlacement, String failureAt,
                           boolean labEnabled) {
    }

    /**
     * Restores the fixture and disarms the failure point.
     *
     * @return 200 {@code {"status":"reset","accounts":2}}
     */
    @PostMapping("/reset")
    public ResponseEntity<String> reset() {
        transactions.execute(() -> {
            fixtures.reset();
            return Boolean.TRUE;
        });
        faults.arm(FailurePoint.NONE);
        return Responses.ok(mapper, new ResetBody("reset", Fixture.accounts().size()));
    }

    /**
     * Arms or disarms the failure point.
     *
     * @param at NONE, AFTER_DEBIT or AFTER_CREDIT (exact spelling)
     * @return 200 {@code {"failureAt":"..."}}; 400 invalid_request for any other value, the point is then unchanged
     */
    @PostMapping("/failure")
    public ResponseEntity<String> failure(@RequestParam(value = "at", required = false) String at) {
        FailurePoint requested = null;
        for (FailurePoint candidate : FailurePoint.values()) {
            if (candidate.name().equals(at)) {
                requested = candidate;
            }
        }
        if (requested == null) {
            throw ApiErrors.invalidRequestParameter();
        }
        faults.arm(requested);
        return Responses.ok(mapper, new FailureBody(requested.name()));
    }

    /**
     * Describes the running variant.
     *
     * @return 200 with variant, persistence, transaction placement, armed failure point and lab flag
     */
    @GetMapping("/info")
    public ResponseEntity<String> info() {
        return Responses.ok(mapper, new InfoBody(VARIANT, props.persistence(), TRANSACTION_PLACEMENT,
                faults.current().name(), props.labEnabled()));
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/framework/config/LabFaultPoint.java`

`````java
package com.senior.pocketbank.framework.config;

import java.util.concurrent.atomic.AtomicReference;

import com.senior.pocketbank.usecase.FailurePoint;
import com.senior.pocketbank.usecase.FaultPoint;

/**
 * Framework ring: implements the use-case ring's {@link FaultPoint} seam (ADR-011). Holds the armed failure point; while it
 * is armed, EVERY transfer that reaches that point throws an {@link InjectedFailureException}. The bean always exists (the
 * interactor needs a FaultPoint) but only the lab controller can arm it, so without lab mode it stays at NONE.
 */
public final class LabFaultPoint implements FaultPoint {

    private final AtomicReference<FailurePoint> armed = new AtomicReference<>(FailurePoint.NONE);

    @Override
    public void reach(FailurePoint point) {
        if (point != FailurePoint.NONE && armed.get() == point) {
            throw new InjectedFailureException(point);
        }
    }

    /**
     * The currently armed point.
     *
     * @return the point, NONE when disarmed
     */
    public FailurePoint current() {
        return armed.get();
    }

    /**
     * Arms or disarms a point.
     *
     * @param point the new point, NONE disarms
     */
    public void arm(FailurePoint point) {
        armed.set(point);
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/framework/config/PocketBankProperties.java`

`````java
package com.senior.pocketbank.framework.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Framework ring: typed view of the {@code pocketbank.*} properties. Defaults live in {@code application.properties}; the
 * nested record only describes the shape. Cross-field rules are enforced by {@link StartupChecks}. Registered by
 * {@code @ConfigurationPropertiesScan} on the application class. The properties {@code pocketbank.db.url} and
 * {@code pocketbank.db.user} are only placeholders for the datasource properties and are not bound here.
 *
 * @param persistence {@code memory} or {@code jdbc}: which gateway set the wiring creates
 * @param lab         lab switch
 */
@ConfigurationProperties("pocketbank")
public record PocketBankProperties(String persistence, Lab lab) {

    /**
     * Lab switch.
     *
     * @param enabled true exposes {@code /lab/**} (loopback only, no token)
     */
    public record Lab(boolean enabled) {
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

## `variants/clean/src/main/java/com/senior/pocketbank/framework/config/SpringTransactionBoundary.java`

`````java
package com.senior.pocketbank.framework.config;

import java.util.function.Supplier;

import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.pocketbank.usecase.TransactionBoundary;

/**
 * Framework ring: implements the use-case ring's {@link TransactionBoundary} with Spring's {@link TransactionTemplate}. This
 * class, and the same type of class in the memory adapter, are the ONLY places where a transaction mechanism appears; the
 * interactor that decides the scope never imports one.
 *
 * <p>Default propagation and the database's default isolation (READ COMMITTED). A {@link RuntimeException} thrown by the work
 * rolls the transaction back and propagates unchanged, so the interactor sees the original exception.
 */
public final class SpringTransactionBoundary implements TransactionBoundary {

    private final TransactionTemplate template;

    /**
     * Creates the boundary.
     *
     * @param transactionManager the JDBC transaction manager of the variant's data source
     */
    public SpringTransactionBoundary(PlatformTransactionManager transactionManager) {
        this.template = new TransactionTemplate(transactionManager);
    }

    @Override
    public <T> T execute(Supplier<T> work) {
        return template.execute(status -> work.get());
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/framework/config/StartupChecks.java`

`````java
package com.senior.pocketbank.framework.config;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Framework ring: refuses to start with an unsafe or inconsistent configuration (ADR-014). Messages name the PROPERTY, never
 * a value that could be a secret.
 * <ul>
 *   <li>{@code pocketbank.persistence} must be {@code memory} or {@code jdbc};</li>
 *   <li>{@code jdbc} needs the database password (the environment variable {@code PB_DB_PASSWORD}, bound to
 *       {@code spring.datasource.password});</li>
 *   <li>{@code server.address} must be a loopback address: a local lab, nothing here is meant for the network.</li>
 * </ul>
 * The beans that consume the settings are {@code @DependsOn("startupChecks")} in {@link WiringConfig}, so a bad value is
 * reported here, with a clear message, before any of them fails with a lower-level exception. The rules themselves are the
 * static {@link #check} method, which needs no Spring and is tested with plain JUnit.
 */
@Component
public class StartupChecks implements InitializingBean {

    private static final Set<String> PERSISTENCE_VALUES = Set.of("memory", "jdbc");
    private static final Pattern IPV4_LOOPBACK = Pattern.compile("^127\\.[0-9]{1,3}\\.[0-9]{1,3}\\.[0-9]{1,3}$");
    private static final Set<String> NAMED_LOOPBACK = Set.of("localhost", "::1", "[::1]", "0:0:0:0:0:0:0:1");

    private final PocketBankProperties props;
    private final Environment environment;

    /**
     * Creates the check.
     *
     * @param props       the bound {@code pocketbank.*} properties
     * @param environment used to read the datasource password and {@code server.address}
     */
    public StartupChecks(PocketBankProperties props, Environment environment) {
        this.props = props;
        this.environment = environment;
    }

    @Override
    public void afterPropertiesSet() {
        check(props.persistence(), environment.getProperty("spring.datasource.password"),
                environment.getProperty("server.address"));
    }

    /**
     * Runs every rule; the first violation throws.
     *
     * @param persistence        the value of {@code pocketbank.persistence}
     * @param datasourcePassword the value of {@code spring.datasource.password} (only its presence is examined)
     * @param serverAddress      the value of {@code server.address}
     * @throws IllegalStateException with a message that names the property and never a value
     */
    public static void check(String persistence, String datasourcePassword, String serverAddress) {
        require(persistence != null && PERSISTENCE_VALUES.contains(persistence),
                "pocketbank.persistence must be memory or jdbc");
        if ("jdbc".equals(persistence)) {
            require(datasourcePassword != null && !datasourcePassword.isBlank(),
                    "pocketbank.persistence=jdbc needs the database password in the environment variable PB_DB_PASSWORD");
        }
        require(isLoopback(serverAddress), "server.address must be a loopback address (127.0.0.1): PocketBank is a local lab");
    }

    /** True for 127.x.x.x, localhost and the IPv6 loopback; a missing address (bind to all interfaces) is refused. */
    static boolean isLoopback(String address) {
        if (address == null) {
            return false;
        }
        String value = address.strip().toLowerCase(Locale.ROOT);
        return NAMED_LOOPBACK.contains(value) || IPV4_LOOPBACK.matcher(value).matches();
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/framework/config/WiringConfig.java`

`````java
package com.senior.pocketbank.framework.config;

import java.time.Clock;

import javax.sql.DataSource;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;

import com.senior.pocketbank.adapter.persistence.jdbc.JdbcAccountGateway;
import com.senior.pocketbank.adapter.persistence.jdbc.JdbcFixtureGateway;
import com.senior.pocketbank.adapter.persistence.jdbc.JdbcLedgerGateway;
import com.senior.pocketbank.adapter.persistence.jdbc.JdbcTransferGateway;
import com.senior.pocketbank.adapter.persistence.jdbc.SchemaInitializer;
import com.senior.pocketbank.adapter.persistence.memory.MemoryAccountGateway;
import com.senior.pocketbank.adapter.persistence.memory.MemoryFixtureGateway;
import com.senior.pocketbank.adapter.persistence.memory.MemoryLedgerGateway;
import com.senior.pocketbank.adapter.persistence.memory.MemoryStore;
import com.senior.pocketbank.adapter.persistence.memory.MemoryTransactionBoundary;
import com.senior.pocketbank.adapter.persistence.memory.MemoryTransferGateway;
import com.senior.pocketbank.adapter.web.WebJson;
import com.senior.pocketbank.usecase.AccountGateway;
import com.senior.pocketbank.usecase.FaultPoint;
import com.senior.pocketbank.usecase.FixtureGateway;
import com.senior.pocketbank.usecase.GetAccount;
import com.senior.pocketbank.usecase.GetAccounts;
import com.senior.pocketbank.usecase.GetAuditSummary;
import com.senior.pocketbank.usecase.GetLedger;
import com.senior.pocketbank.usecase.GetTransfer;
import com.senior.pocketbank.usecase.LedgerGateway;
import com.senior.pocketbank.usecase.TransactionBoundary;
import com.senior.pocketbank.usecase.TransferGateway;
import com.senior.pocketbank.usecase.TransferMoney;
import com.senior.pocketbank.usecase.TransferMoneyInteractor;

import tools.jackson.databind.json.JsonMapper;

/**
 * Framework ring, the COMPOSITION ROOT: the only place that knows both the use cases and the adapters. It creates the
 * interactors as beans and picks the gateway set by {@code pocketbank.persistence} ({@code memory} or {@code jdbc}); swapping
 * the property changes nothing in {@code entity} or {@code usecase} (C-15).
 *
 * <p>The interactor beans are {@code @DependsOn("startupChecks")}, so an unknown persistence value or a missing database
 * password is refused with a clear message before a missing gateway bean would fail with a lower-level error.
 */
@Configuration(proxyBeanMethods = false)
public class WiringConfig {

    /** UTC system clock handed to the transfer interactor. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /** The strict web-layer mapper; because this bean exists, Boot's own mapper auto-configuration backs off. */
    @Bean
    public JsonMapper pocketBankJsonMapper() {
        return WebJson.newMapper();
    }

    /** The failure-injection seam of the use-case ring, answered by the lab bean. */
    @Bean
    public LabFaultPoint labFaultPoint() {
        return new LabFaultPoint();
    }

    /** The transfer use case, behind its input boundary. */
    @Bean
    @DependsOn("startupChecks")
    public TransferMoney transferMoney(AccountGateway accounts, TransferGateway transfers, LedgerGateway ledger,
                                       TransactionBoundary transactions, FaultPoint faults, Clock clock) {
        return new TransferMoneyInteractor(accounts, transfers, ledger, transactions, faults, clock);
    }

    /** The account list use case. */
    @Bean
    @DependsOn("startupChecks")
    public GetAccounts getAccounts(AccountGateway accounts) {
        return new GetAccounts(accounts);
    }

    /** The single account use case. */
    @Bean
    @DependsOn("startupChecks")
    public GetAccount getAccount(AccountGateway accounts) {
        return new GetAccount(accounts);
    }

    /** The ledger use case. */
    @Bean
    @DependsOn("startupChecks")
    public GetLedger getLedger(AccountGateway accounts, LedgerGateway ledger) {
        return new GetLedger(accounts, ledger);
    }

    /** The transfer read use case. */
    @Bean
    @DependsOn("startupChecks")
    public GetTransfer getTransfer(TransferGateway transfers) {
        return new GetTransfer(transfers);
    }

    /** The audit use case. */
    @Bean
    @DependsOn("startupChecks")
    public GetAuditSummary getAuditSummary(AccountGateway accounts, TransferGateway transfers, LedgerGateway ledger,
                                           TransactionBoundary transactions) {
        return new GetAuditSummary(accounts, transfers, ledger, transactions);
    }

    /** The in-memory gateway set (the default): maps, one global lock, snapshot rollback. */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "memory", matchIfMissing = true)
    static class MemoryPersistence {

        @Bean
        MemoryStore memoryStore() {
            return new MemoryStore();
        }

        @Bean
        AccountGateway accountGateway(MemoryStore store) {
            return new MemoryAccountGateway(store);
        }

        @Bean
        TransferGateway transferGateway(MemoryStore store) {
            return new MemoryTransferGateway(store);
        }

        @Bean
        LedgerGateway ledgerGateway(MemoryStore store) {
            return new MemoryLedgerGateway(store);
        }

        @Bean
        FixtureGateway fixtureGateway(MemoryStore store) {
            return new MemoryFixtureGateway(store);
        }

        @Bean
        TransactionBoundary transactionBoundary(MemoryStore store) {
            return new MemoryTransactionBoundary(store);
        }
    }

    /** The PostgreSQL gateway set: plain SQL, ordered row locks, a Spring transaction around each unit. */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "jdbc")
    static class JdbcPersistence {

        @Bean
        JdbcClient pocketBankJdbcClient(DataSource dataSource) {
            return JdbcClient.create(dataSource);
        }

        @Bean
        @DependsOn("startupChecks")
        SchemaInitializer schemaInitializer(JdbcClient pocketBankJdbcClient) {
            return new SchemaInitializer(pocketBankJdbcClient);
        }

        @Bean
        @DependsOn("schemaInitializer")
        AccountGateway accountGateway(JdbcClient pocketBankJdbcClient) {
            return new JdbcAccountGateway(pocketBankJdbcClient);
        }

        @Bean
        @DependsOn("schemaInitializer")
        TransferGateway transferGateway(JdbcClient pocketBankJdbcClient) {
            return new JdbcTransferGateway(pocketBankJdbcClient);
        }

        @Bean
        @DependsOn("schemaInitializer")
        LedgerGateway ledgerGateway(JdbcClient pocketBankJdbcClient) {
            return new JdbcLedgerGateway(pocketBankJdbcClient);
        }

        @Bean
        @DependsOn("schemaInitializer")
        FixtureGateway fixtureGateway(JdbcClient pocketBankJdbcClient) {
            return new JdbcFixtureGateway(pocketBankJdbcClient);
        }

        @Bean
        TransactionBoundary transactionBoundary(PlatformTransactionManager transactionManager) {
            return new SpringTransactionBoundary(transactionManager);
        }
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/usecase/AccountGateway.java`

`````java
package com.senior.pocketbank.usecase;

import java.util.List;
import java.util.Optional;

import com.senior.pocketbank.entity.Account;

/**
 * Use-case ring, gateway port: how the use cases read and change accounts. Implemented by a persistence adapter (jdbc or
 * memory) in an outer ring; the use cases only see this interface and the {@link Account} entity.
 */
public interface AccountGateway {

    /**
     * All accounts.
     *
     * @return the accounts ascending by id
     */
    List<Account> findAll();

    /**
     * One account.
     *
     * @param id the account id
     * @return the account, empty when it does not exist
     */
    Optional<Account> findById(String id);

    /**
     * Loads the named accounts and holds them against concurrent transfers until the surrounding {@link TransactionBoundary}
     * ends. Implementations MUST acquire the locks in ASCENDING account id order, whatever the argument order, so that two
     * opposite transfers can never deadlock (ADR-008).
     *
     * @param firstId  one account id
     * @param secondId the other account id
     * @return the accounts that exist among the two, ascending by id
     */
    List<Account> lockForUpdate(String firstId, String secondId);

    /**
     * Stores the new balance of an account that was loaded by {@link #lockForUpdate}.
     *
     * @param account the account with its new balance
     */
    void save(Account account);
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/usecase/AccountResponse.java`

`````java
package com.senior.pocketbank.usecase;

import com.senior.pocketbank.entity.Account;

/**
 * Use-case ring, response model of an account read. The currency is not part of it: it is a constant of the presentation.
 *
 * @param id           account id
 * @param holder       account holder
 * @param balanceMinor balance in minor units
 */
public record AccountResponse(String id, String holder, long balanceMinor) {

    /**
     * Maps an entity to its response model.
     *
     * @param account the entity
     * @return the response model
     */
    public static AccountResponse from(Account account) {
        return new AccountResponse(account.id(), account.holder(), account.balanceMinor());
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/usecase/AuditResponse.java`

`````java
package com.senior.pocketbank.usecase;

/**
 * Use-case ring, response model of {@link GetAuditSummary}.
 *
 * @param accounts          number of accounts
 * @param totalMinor        sum of all balances
 * @param openingTotalMinor sum of all opening balances
 * @param balanced          true when money is conserved, the ledger has two lines per transfer and every account reconciles
 * @param transfers         number of stored transfers
 * @param ledgerEntries     number of ledger lines
 */
public record AuditResponse(int accounts, long totalMinor, long openingTotalMinor, boolean balanced, long transfers,
                            long ledgerEntries) {
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/usecase/DuplicateIdempotencyKeyException.java`

`````java
package com.senior.pocketbank.usecase;

/**
 * Use-case ring, part of the {@link TransferGateway} contract: a transfer with this idempotency key was stored by a
 * concurrent request between our lookup and our insert. The gateway translates its own technology error (a unique-key
 * violation) into this type, so the interactor can answer the request as a replay without ever seeing SQL.
 */
public final class DuplicateIdempotencyKeyException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param cause the technology error, kept for diagnostics only
     */
    public DuplicateIdempotencyKeyException(Throwable cause) {
        super("idempotency key already stored", cause);
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/usecase/FailureKind.java`

`````java
package com.senior.pocketbank.usecase;

import com.senior.pocketbank.entity.AccountNotFoundException;
import com.senior.pocketbank.entity.IdempotencyKeyReusedException;
import com.senior.pocketbank.entity.InsufficientFundsException;
import com.senior.pocketbank.entity.InvalidAccountIdException;
import com.senior.pocketbank.entity.InvalidAmountException;
import com.senior.pocketbank.entity.InvalidIdempotencyKeyException;
import com.senior.pocketbank.entity.SameAccountException;
import com.senior.pocketbank.entity.TransferNotFoundException;

/**
 * Use-case ring: the business failures a client can be told about, as a closed list. This is the use case's vocabulary; the
 * web adapter translates each kind to a status, a code and a message in ONE place, so no HTTP status leaks inward.
 */
public enum FailureKind {
    /** The idempotency key has a wrong format. */
    INVALID_IDEMPOTENCY_KEY,
    /** The amount is outside 1 to 100000000. */
    INVALID_AMOUNT,
    /** Source and destination are the same account. */
    SAME_ACCOUNT,
    /** An account does not exist. */
    ACCOUNT_NOT_FOUND,
    /** The source balance is below the amount. */
    INSUFFICIENT_FUNDS,
    /** The key was used before for a different request. */
    IDEMPOTENCY_KEY_REUSED,
    /** An account id on a read request has a wrong format. */
    INVALID_ACCOUNT_ID,
    /** A transfer does not exist. */
    TRANSFER_NOT_FOUND,
    /** Anything else went wrong; everything was rolled back. */
    TRANSFER_FAILED;

    /**
     * Classifies an error. Domain exceptions map to their kind; every other throwable (an injected fault, a storage error, a
     * bug) is a {@link #TRANSFER_FAILED}.
     *
     * @param error what went wrong
     * @return the kind
     */
    public static FailureKind of(Throwable error) {
        return switch (error) {
            case InvalidIdempotencyKeyException e -> INVALID_IDEMPOTENCY_KEY;
            case InvalidAmountException e -> INVALID_AMOUNT;
            case SameAccountException e -> SAME_ACCOUNT;
            case AccountNotFoundException e -> ACCOUNT_NOT_FOUND;
            case InsufficientFundsException e -> INSUFFICIENT_FUNDS;
            case IdempotencyKeyReusedException e -> IDEMPOTENCY_KEY_REUSED;
            case InvalidAccountIdException e -> INVALID_ACCOUNT_ID;
            case TransferNotFoundException e -> TRANSFER_NOT_FOUND;
            default -> TRANSFER_FAILED;
        };
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/usecase/FailurePoint.java`

`````java
package com.senior.pocketbank.usecase;

/**
 * Use-case ring: the two places in a transfer where a lab can inject a failure. The use case announces them through the
 * {@link FaultPoint} seam; it neither knows nor cares who answers.
 */
public enum FailurePoint {
    /** No failure is armed. */
    NONE,
    /** After the debit was applied and before the credit. */
    AFTER_DEBIT,
    /** After both sides and both ledger entries were applied, before the transaction would commit. */
    AFTER_CREDIT
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/usecase/FaultPoint.java`

`````java
package com.senior.pocketbank.usecase;

/**
 * Use-case ring, port: the framework-free seam for failure injection (ADR-011). The transfer interactor calls
 * {@link #reach} at the two injection points; an implementation in the outermost ring (the lab bean) decides whether to
 * throw. In production nothing arms it, so the call is a no-op.
 */
public interface FaultPoint {

    /**
     * Announces that the transfer reached a point.
     *
     * @param point the point reached
     * @throws RuntimeException when the lab armed exactly this point (the use case then rolls back and reports a failure)
     */
    void reach(FailurePoint point);
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/usecase/FixtureGateway.java`

`````java
package com.senior.pocketbank.usecase;

/**
 * Use-case ring, gateway port used by the LAB only (no use case calls it): restores the opening state. It sits in this ring
 * because both persistence adapters implement it and the outermost ring may not be a dependency of an adapter.
 */
public interface FixtureGateway {

    /**
     * Restores the fixture accounts, deletes all transfers, ledger lines and stored idempotency keys, and restarts the
     * transfer id sequence at 1. Meant to run inside a {@link TransactionBoundary}.
     */
    void reset();
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/usecase/GetAccount.java`

`````java
package com.senior.pocketbank.usecase;

import com.senior.pocketbank.entity.AccountNotFoundException;
import com.senior.pocketbank.entity.Identifiers;
import com.senior.pocketbank.entity.InvalidAccountIdException;

/** Use-case ring, interactor: read one account. */
public final class GetAccount {

    private final AccountGateway accounts;

    /**
     * Creates the interactor.
     *
     * @param accounts account gateway
     */
    public GetAccount(AccountGateway accounts) {
        this.accounts = accounts;
    }

    /**
     * Reads one account.
     *
     * @param id the account id as sent by the client
     * @return the account
     * @throws InvalidAccountIdException when the id has a wrong format
     * @throws AccountNotFoundException  when no such account exists
     */
    public AccountResponse execute(String id) {
        if (!Identifiers.isAccountId(id)) {
            throw new InvalidAccountIdException();
        }
        return accounts.findById(id).map(AccountResponse::from).orElseThrow(AccountNotFoundException::new);
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/usecase/GetAccounts.java`

`````java
package com.senior.pocketbank.usecase;

import java.util.List;

/**
 * Use-case ring, interactor: list all accounts. Query use cases return a response model (or throw a domain exception); only
 * the transfer, which has three possible outcomes, goes through an output boundary and a presenter.
 */
public final class GetAccounts {

    private final AccountGateway accounts;

    /**
     * Creates the interactor.
     *
     * @param accounts account gateway
     */
    public GetAccounts(AccountGateway accounts) {
        this.accounts = accounts;
    }

    /**
     * Lists the accounts.
     *
     * @return all accounts, ascending by id
     */
    public List<AccountResponse> execute() {
        return accounts.findAll().stream().map(AccountResponse::from).toList();
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/usecase/GetAuditSummary.java`

`````java
package com.senior.pocketbank.usecase;

import java.util.List;

import com.senior.pocketbank.entity.Account;
import com.senior.pocketbank.entity.Direction;
import com.senior.pocketbank.entity.LedgerEntry;

/**
 * Use-case ring, interactor: the audit summary. {@code balanced} is true when (1) the balances add up to the opening total,
 * (2) the ledger has exactly two lines per transfer and (3) for every account opening + credits - debits equals its balance.
 *
 * <p>The reads run inside one {@link TransactionBoundary} unit. In memory that is one consistent view under the global
 * lock; with PostgreSQL's default READ COMMITTED level each statement still sees the latest commit, so the summary is
 * exact only while no transfer is running (the lab reads it between runs).
 */
public final class GetAuditSummary {

    private final AccountGateway accounts;
    private final TransferGateway transfers;
    private final LedgerGateway ledger;
    private final TransactionBoundary transactions;

    /**
     * Creates the interactor.
     *
     * @param accounts     account gateway
     * @param transfers    transfer gateway
     * @param ledger       ledger gateway
     * @param transactions the transaction scope
     */
    public GetAuditSummary(AccountGateway accounts, TransferGateway transfers, LedgerGateway ledger,
                           TransactionBoundary transactions) {
        this.accounts = accounts;
        this.transfers = transfers;
        this.ledger = ledger;
        this.transactions = transactions;
    }

    /**
     * Computes the summary.
     *
     * @return the summary
     */
    public AuditResponse execute() {
        return transactions.execute(this::summarise);
    }

    private AuditResponse summarise() {
        List<Account> all = accounts.findAll();
        long total = 0L;
        long opening = 0L;
        boolean everyAccountReconciles = true;
        for (Account account : all) {
            total += account.balanceMinor();
            opening += account.openingMinor();
            long credits = 0L;
            long debits = 0L;
            for (LedgerEntry entry : ledger.findByAccount(account.id())) {
                if (entry.direction() == Direction.CREDIT) {
                    credits += entry.amountMinor();
                } else {
                    debits += entry.amountMinor();
                }
            }
            if (account.openingMinor() + credits - debits != account.balanceMinor()) {
                everyAccountReconciles = false;
            }
        }
        long transferCount = transfers.countTransfers();
        long entryCount = ledger.countEntries();
        boolean balanced = total == opening && entryCount == 2 * transferCount && everyAccountReconciles;
        return new AuditResponse(all.size(), total, opening, balanced, transferCount, entryCount);
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/usecase/GetLedger.java`

`````java
package com.senior.pocketbank.usecase;

import com.senior.pocketbank.entity.AccountNotFoundException;
import com.senior.pocketbank.entity.Identifiers;
import com.senior.pocketbank.entity.InvalidAccountIdException;

/** Use-case ring, interactor: read the ledger of one account. */
public final class GetLedger {

    private final AccountGateway accounts;
    private final LedgerGateway ledger;

    /**
     * Creates the interactor.
     *
     * @param accounts account gateway (to tell an unknown account from an empty ledger)
     * @param ledger   ledger gateway
     */
    public GetLedger(AccountGateway accounts, LedgerGateway ledger) {
        this.accounts = accounts;
        this.ledger = ledger;
    }

    /**
     * Reads the ledger.
     *
     * @param accountId the account id as sent by the client
     * @return the lines, oldest first
     * @throws InvalidAccountIdException when the id has a wrong format
     * @throws AccountNotFoundException  when no such account exists
     */
    public LedgerResponse execute(String accountId) {
        if (!Identifiers.isAccountId(accountId)) {
            throw new InvalidAccountIdException();
        }
        if (accounts.findById(accountId).isEmpty()) {
            throw new AccountNotFoundException();
        }
        return new LedgerResponse(accountId, ledger.findByAccount(accountId));
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/usecase/GetTransfer.java`

`````java
package com.senior.pocketbank.usecase;

import com.senior.pocketbank.entity.Identifiers;
import com.senior.pocketbank.entity.TransferNotFoundException;

/** Use-case ring, interactor: read one stored transfer. */
public final class GetTransfer {

    private final TransferGateway transfers;

    /**
     * Creates the interactor.
     *
     * @param transfers transfer gateway
     */
    public GetTransfer(TransferGateway transfers) {
        this.transfers = transfers;
    }

    /**
     * Reads one transfer.
     *
     * @param id the transfer id as sent by the client
     * @return the transfer
     * @throws TransferNotFoundException when the id is ill-formed or no such transfer exists (the same answer for both)
     */
    public TransferResponse execute(String id) {
        if (!Identifiers.isTransferId(id)) {
            throw new TransferNotFoundException();
        }
        return transfers.findById(id).map(TransferResponse::from).orElseThrow(TransferNotFoundException::new);
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/usecase/LedgerGateway.java`

`````java
package com.senior.pocketbank.usecase;

import java.util.List;

import com.senior.pocketbank.entity.LedgerEntry;

/** Use-case ring, gateway port: the append-only ledger. */
public interface LedgerGateway {

    /**
     * Appends one line.
     *
     * @param entry the line
     */
    void append(LedgerEntry entry);

    /**
     * The lines of one account.
     *
     * @param accountId the account id
     * @return the lines in the order they were written, oldest first
     */
    List<LedgerEntry> findByAccount(String accountId);

    /**
     * Counts all lines of all accounts.
     *
     * @return the number of ledger entries
     */
    long countEntries();
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/usecase/LedgerResponse.java`

`````java
package com.senior.pocketbank.usecase;

import java.util.List;

import com.senior.pocketbank.entity.LedgerEntry;

/**
 * Use-case ring, response model of {@link GetLedger}.
 *
 * @param accountId the account
 * @param entries   its ledger lines, oldest first (the entity is reused as the line model: it is plain, immutable data)
 */
public record LedgerResponse(String accountId, List<LedgerEntry> entries) {
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/usecase/TransactionBoundary.java`

`````java
package com.senior.pocketbank.usecase;

import java.util.function.Supplier;

/**
 * Use-case ring, port: the transaction scope. The interactor decides WHAT belongs in one all-or-nothing unit and wraps it
 * with {@link #execute}; the outermost ring decides HOW (a JDBC transaction, or a snapshot with rollback in memory). The
 * interface is owned by this ring, so the use case never imports a transaction API.
 */
public interface TransactionBoundary {

    /**
     * Runs the work as one unit: if it throws, every change it made is undone and the exception propagates unchanged.
     *
     * @param work the unit of work
     * @param <T>  result type
     * @return what the work returned
     */
    <T> T execute(Supplier<T> work);
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/usecase/TransferFailure.java`

`````java
package com.senior.pocketbank.usecase;

import java.util.Objects;

/**
 * Use-case ring: what the interactor hands to {@link TransferOutputBoundary#presentFailure}.
 *
 * @param kind  the classified failure
 * @param cause the original error; for diagnostics (the presenter may log it), never to be shown to a client
 */
public record TransferFailure(FailureKind kind, Throwable cause) {

    /** Requires both parts. */
    public TransferFailure {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(cause, "cause");
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/usecase/TransferGateway.java`

`````java
package com.senior.pocketbank.usecase;

import java.util.Optional;

import com.senior.pocketbank.entity.TransferRecord;

/**
 * Use-case ring, gateway port: how the use cases store and find transfers (including the idempotency key and the request
 * fingerprint that travel with each transfer).
 */
public interface TransferGateway {

    /**
     * Finds the transfer that was stored under an idempotency key.
     *
     * @param idempotencyKey the key
     * @return the transfer, empty when the key is unknown
     */
    Optional<TransferRecord> findByIdempotencyKey(String idempotencyKey);

    /**
     * Finds a transfer by id.
     *
     * @param id the transfer id
     * @return the transfer, empty when unknown
     */
    Optional<TransferRecord> findById(String id);

    /**
     * Issues the next transfer id ({@code TRF-000001}, {@code TRF-000002}, ...).
     *
     * @return a fresh id
     */
    String nextId();

    /**
     * Stores a transfer.
     *
     * @param transfer the transfer
     * @throws DuplicateIdempotencyKeyException when another transfer already holds the same idempotency key
     */
    void insert(TransferRecord transfer);

    /**
     * Counts the stored transfers.
     *
     * @return the number of transfers
     */
    long countTransfers();
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/usecase/TransferMoney.java`

`````java
package com.senior.pocketbank.usecase;

/**
 * Use-case ring, INPUT boundary: the way the outside asks for a money transfer. The controller (outer ring) depends on this
 * interface and on {@link TransferOutputBoundary}; it does not know the interactor class.
 *
 * <p>Deviation from the brief's sketch {@code TransferResponse execute(TransferRequest)}: the result is DELIVERED through
 * the output boundary passed per call, because the web presenter is a per-request object that collects the HTTP reply. The
 * return type is therefore void.
 */
public interface TransferMoney {

    /**
     * Executes one transfer request and reports the outcome to {@code output}. Never throws for a business or storage
     * failure: those arrive at {@link TransferOutputBoundary#presentFailure}.
     *
     * @param request the request
     * @param output  where exactly one result is delivered
     */
    void execute(TransferRequest request, TransferOutputBoundary output);
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/usecase/TransferMoneyInteractor.java`

`````java
package com.senior.pocketbank.usecase;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import com.senior.pocketbank.entity.Account;
import com.senior.pocketbank.entity.AccountNotFoundException;
import com.senior.pocketbank.entity.IdempotencyKeyReusedException;
import com.senior.pocketbank.entity.LedgerEntry;
import com.senior.pocketbank.entity.RequestFingerprint;
import com.senior.pocketbank.entity.TransferRecord;
import com.senior.pocketbank.entity.TransferRules;

/**
 * Use-case ring, interactor of {@link TransferMoney}: the application-specific rules of one transfer.
 *
 * <p>Order of checks (the contract): key format, amount range, distinct accounts; then, INSIDE the transaction, the
 * idempotency lookup (replay or reuse), the existence of the source and then of the destination, the funds, and finally the
 * apply steps. The interactor owns the transaction scope: it wraps the lookup/apply steps in
 * {@link TransactionBoundary#execute} and never learns whether that is JDBC or a memory snapshot.
 *
 * <p>Locks are taken FIRST in the unit ({@link AccountGateway#lockForUpdate}, ascending id order inside the adapter). That
 * makes two concurrent requests with the same key line up: the second one waits for the lock, then finds the stored
 * transfer and answers a replay. If a gateway still reports a duplicate key (another account pair, another process), the
 * whole unit is run once more and then finds the stored transfer.
 *
 * <p>Collaborators arrive through the constructor as ports and values: there is no Spring, no JDBC, no HTTP here.
 */
public final class TransferMoneyInteractor implements TransferMoney {

    private final AccountGateway accounts;
    private final TransferGateway transfers;
    private final LedgerGateway ledger;
    private final TransactionBoundary transactions;
    private final FaultPoint faults;
    private final Clock clock;

    /**
     * Creates the interactor.
     *
     * @param accounts     account gateway
     * @param transfers    transfer gateway
     * @param ledger       ledger gateway
     * @param transactions the transaction scope
     * @param faults       the failure-injection seam
     * @param clock        time source (creation time is truncated to seconds)
     */
    public TransferMoneyInteractor(AccountGateway accounts, TransferGateway transfers, LedgerGateway ledger,
                                   TransactionBoundary transactions, FaultPoint faults, Clock clock) {
        this.accounts = accounts;
        this.transfers = transfers;
        this.ledger = ledger;
        this.transactions = transactions;
        this.faults = faults;
        this.clock = clock;
    }

    @Override
    public void execute(TransferRequest request, TransferOutputBoundary output) {
        Outcome outcome;
        try {
            outcome = attempt(request);
        } catch (RuntimeException e) {
            // Domain rule violations get their own kind; anything else (an injected fault, a storage error) is a
            // transfer_failed. The transaction boundary has already undone every change when we get here.
            output.presentFailure(new TransferFailure(FailureKind.of(e), e));
            return;
        }
        TransferResponse response = TransferResponse.from(outcome.transfer());
        if (outcome.replay()) {
            output.presentReplay(response);
        } else {
            output.presentSuccess(response);
        }
    }

    private Outcome attempt(TransferRequest request) {
        TransferRules.checkIdempotencyKey(request.idempotencyKey());
        TransferRules.checkAmount(request.amountMinor());
        TransferRules.checkDistinct(request.fromAccount(), request.toAccount());
        try {
            return transactions.execute(() -> applyOnce(request));
        } catch (DuplicateIdempotencyKeyException race) {
            // The competing request committed first. Its row is visible now, so the second run ends as a replay (or a reuse).
            return transactions.execute(() -> applyOnce(request));
        }
    }

    private Outcome applyOnce(TransferRequest request) {
        List<Account> locked = accounts.lockForUpdate(request.fromAccount(), request.toAccount());

        String fingerprint = RequestFingerprint.of(request.fromAccount(), request.toAccount(), request.amountMinor());
        Optional<TransferRecord> known = transfers.findByIdempotencyKey(request.idempotencyKey());
        if (known.isPresent()) {
            if (!known.get().isSameRequest(fingerprint)) {
                throw new IdempotencyKeyReusedException();
            }
            return new Outcome(known.get(), true);
        }

        Account from = pick(locked, request.fromAccount());
        Account to = pick(locked, request.toAccount());
        TransferRules.Plan plan = TransferRules.plan(from, to, request.amountMinor());

        accounts.save(plan.from());
        faults.reach(FailurePoint.AFTER_DEBIT);
        accounts.save(plan.to());

        String transferId = transfers.nextId();
        TransferRecord record = new TransferRecord(transferId, request.idempotencyKey(), fingerprint, from.id(), to.id(),
                request.amountMinor(), plan.from().balanceMinor(), plan.to().balanceMinor(),
                clock.instant().truncatedTo(ChronoUnit.SECONDS));
        transfers.insert(record);
        ledger.append(LedgerEntry.debit(transferId, from.id(), request.amountMinor(), plan.from().balanceMinor()));
        ledger.append(LedgerEntry.credit(transferId, to.id(), request.amountMinor(), plan.to().balanceMinor()));
        faults.reach(FailurePoint.AFTER_CREDIT);
        return new Outcome(record, false);
    }

    private static Account pick(List<Account> locked, String id) {
        for (Account account : locked) {
            if (account.id().equals(id)) {
                return account;
            }
        }
        throw new AccountNotFoundException();
    }

    private record Outcome(TransferRecord transfer, boolean replay) {
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/usecase/TransferOutputBoundary.java`

`````java
package com.senior.pocketbank.usecase;

/**
 * Use-case ring, OUTPUT boundary: the interface the interactor calls to deliver its result. The use case owns it (that is
 * the dependency inversion of Clean Architecture): the interactor depends on this interface, the web adapter's presenter
 * implements it. The interactor calls exactly ONE of the three methods, exactly once, per request.
 */
public interface TransferOutputBoundary {

    /**
     * A new transfer was applied and committed.
     *
     * @param response the transfer
     */
    void presentSuccess(TransferResponse response);

    /**
     * The same request had already been applied; nothing moved this time.
     *
     * @param response the stored transfer
     */
    void presentReplay(TransferResponse response);

    /**
     * The transfer did not happen and nothing was changed.
     *
     * @param failure the classified failure
     */
    void presentFailure(TransferFailure failure);
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/usecase/TransferRequest.java`

`````java
package com.senior.pocketbank.usecase;

import java.util.Objects;

/**
 * Use-case ring, request model of {@link TransferMoney}: plain data, no HTTP types. The web adapter has already checked the
 * SHAPE (types, required fields); the use case judges the VALUES.
 *
 * @param idempotencyKey the client's key (format not yet checked)
 * @param fromAccount    source account id (format not yet checked)
 * @param toAccount      destination account id (format not yet checked)
 * @param amountMinor    amount in minor units (range not yet checked)
 */
public record TransferRequest(String idempotencyKey, String fromAccount, String toAccount, long amountMinor) {

    /** Rejects missing parts early; an adapter must never hand over a null. */
    public TransferRequest {
        Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        Objects.requireNonNull(fromAccount, "fromAccount");
        Objects.requireNonNull(toAccount, "toAccount");
    }
}
`````

## `variants/clean/src/main/java/com/senior/pocketbank/usecase/TransferResponse.java`

`````java
package com.senior.pocketbank.usecase;

import java.time.Instant;

import com.senior.pocketbank.entity.TransferRecord;

/**
 * Use-case ring, response model of a completed transfer (used by {@link TransferMoney} and {@link GetTransfer}). Plain
 * data: the presenter in the web adapter decides how the time is written and which status text is shown.
 *
 * @param transferId       transfer id
 * @param fromAccount      source account id
 * @param toAccount        destination account id
 * @param amountMinor      amount in minor units
 * @param fromBalanceMinor source balance after the transfer
 * @param toBalanceMinor   destination balance after the transfer
 * @param createdAt        creation time, truncated to seconds
 */
public record TransferResponse(String transferId, String fromAccount, String toAccount, long amountMinor,
                               long fromBalanceMinor, long toBalanceMinor, Instant createdAt) {

    /**
     * Maps a stored transfer to its response model.
     *
     * @param record the stored transfer
     * @return the response model
     */
    public static TransferResponse from(TransferRecord record) {
        return new TransferResponse(record.id(), record.fromAccount(), record.toAccount(), record.amountMinor(),
                record.fromBalanceMinor(), record.toBalanceMinor(), record.createdAt());
    }
}
`````

## `variants/clean/src/main/resources/application.properties`

`````properties
# PocketBank Architecture Lab, variant CLEAN (Week 06). GENERATED / NOT EXECUTED: no value here was verified by running the service.
# Every ${...} placeholder only reads the environment or a property and has an empty or fixed default;
# no secret is stored in this file. scripts/start.sh passes the per-run database password through PB_DB_PASSWORD.

# ---- HTTP server ----
# Loopback only: a local lab (ADR-014). StartupChecks refuse any other address.
server.address=127.0.0.1
server.port=20602

spring.main.banner-mode=off
# The web adapter answers every error in the contract body; Boot's problem details and static resources stay off.
spring.mvc.problemdetails.enabled=false
spring.web.resources.add-mappings=false

# ---- Actuator: health only, and health never depends on the database ----
management.endpoints.web.exposure.include=health
management.endpoint.health.show-details=never
management.health.db.enabled=false

# ---- Database (used only when pocketbank.persistence=jdbc; Hikari connects lazily, so memory mode never connects) ----
spring.datasource.url=${pocketbank.db.url:jdbc:postgresql://127.0.0.1:20605/pocketbank?currentSchema=pb_clean}
spring.datasource.username=${pocketbank.db.user:pocketbank_app}
spring.datasource.password=${PB_DB_PASSWORD:}

# ---- PocketBank ----
# memory | jdbc. clean supports both; swapping changes nothing in the entity and use-case rings. The default is memory.
pocketbank.persistence=memory
# true exposes /lab/** (loopback only, no token). false: every /lab/** request answers 404 not_found.
pocketbank.lab.enabled=false
`````

## `variants/clean/src/main/resources/db/schema.sql`

`````sql
-- PocketBank Architecture Lab, variant CLEAN: PostgreSQL schema. GENERATED / NOT EXECUTED.
-- Applied statement by statement by this variant's own SchemaInitializer at every start with pocketbank.persistence=jdbc,
-- so every statement is idempotent. The schema is chosen by the JDBC URL parameter currentSchema (pb_clean); the schema and
-- the pocketbank_app role are created by db/init/10-roles-and-schemas.sh.
-- All money is simulated: bigint minor units of INR, never floating point.
--
-- Script-splitting note: SchemaInitializer splits at the semicolon and drops lines that start with two dashes, so this file
-- must not contain a semicolon inside a string literal or a dollar-quoted block.

CREATE TABLE IF NOT EXISTS accounts (
    id            text   PRIMARY KEY CHECK (id ~ '^[A-Za-z0-9-]{1,32}$'),
    holder        text   NOT NULL,
    balance_minor bigint NOT NULL CHECK (balance_minor >= 0),
    opening_minor bigint NOT NULL CHECK (opening_minor >= 0)
);

-- The unique constraint is named: a violation of it is how two concurrent requests with one key are told apart from a bug.
CREATE TABLE IF NOT EXISTS transfers (
    id                 text        PRIMARY KEY,
    idempotency_key    text        NOT NULL,
    request_hash       text        NOT NULL,
    from_account       text        NOT NULL REFERENCES accounts (id),
    to_account         text        NOT NULL REFERENCES accounts (id),
    amount_minor       bigint      NOT NULL CHECK (amount_minor > 0),
    from_balance_minor bigint      NOT NULL,
    to_balance_minor   bigint      NOT NULL,
    created_at         timestamptz NOT NULL,
    CONSTRAINT transfers_idempotency_key_key UNIQUE (idempotency_key),
    CHECK (from_account <> to_account)
);

CREATE TABLE IF NOT EXISTS ledger_entries (
    id                  bigserial PRIMARY KEY,
    transfer_id         text      NOT NULL REFERENCES transfers (id),
    account_id          text      NOT NULL REFERENCES accounts (id),
    direction           text      NOT NULL CHECK (direction IN ('DEBIT', 'CREDIT')),
    amount_minor        bigint    NOT NULL CHECK (amount_minor > 0),
    balance_after_minor bigint    NOT NULL CHECK (balance_after_minor >= 0),
    UNIQUE (transfer_id, direction)
);

CREATE INDEX IF NOT EXISTS ledger_entries_account ON ledger_entries (account_id, id);

CREATE SEQUENCE IF NOT EXISTS transfer_seq;

-- Fixture: INR 1,000.00 each. Inserted only when missing, so a restart keeps the data.
INSERT INTO accounts (id, holder, balance_minor, opening_minor) VALUES ('ACC-A', 'Asha Rao', 100000, 100000) ON CONFLICT (id) DO NOTHING;

INSERT INTO accounts (id, holder, balance_minor, opening_minor) VALUES ('ACC-B', 'Bala Iyer', 100000, 100000) ON CONFLICT (id) DO NOTHING;
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/PocketBankApplication.java`

`````java
package com.senior.pocketbank;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the HEXAGONAL variant (ports and adapters) of the PocketBank Architecture Lab. It only starts the
 * container: every collaborator is wired in the {@code bootstrap} package (the composition root), so the application core
 * never learns which adapter or which transaction mechanism it runs with. GENERATED / NOT EXECUTED.
 */
@SpringBootApplication
public class PocketBankApplication {

    /**
     * Starts the application.
     *
     * @param args command line arguments (for example {@code --pocketbank.lab.enabled=true})
     */
    public static void main(String[] args) {
        SpringApplication.run(PocketBankApplication.class, args);
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/in/web/AccountController.java`

`````java
package com.senior.pocketbank.adapter.in.web;

import com.senior.pocketbank.application.port.in.QueryAccountsUseCase;
import com.senior.pocketbank.application.port.in.QueryAccountsUseCase.AccountView;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import tools.jackson.databind.json.JsonMapper;

/**
 * Driving adapter for the account read endpoints. It calls ONLY the {@link QueryAccountsUseCase} input port: it does not
 * know the application service, the output ports or any persistence adapter (an ArchUnit rule proves it).
 */
@RestController
@RequestMapping("/api/v1")
public class AccountController {

    private final QueryAccountsUseCase accounts;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param accounts the input port
     * @param mapper   the single strict web mapper
     */
    public AccountController(QueryAccountsUseCase accounts, JsonMapper mapper) {
        this.accounts = accounts;
        this.mapper = mapper;
    }

    /**
     * Body of {@code GET /accounts}.
     *
     * @param accounts the accounts ordered by id
     */
    public record AccountList(List<AccountView> accounts) {
    }

    /**
     * {@code GET /api/v1/accounts}.
     *
     * @return all accounts
     */
    @GetMapping("/accounts")
    public ResponseEntity<String> list() {
        return JsonResponses.ok(mapper, new AccountList(accounts.listAccounts()));
    }

    /**
     * {@code GET /api/v1/accounts/{id}}.
     *
     * @param id the account id
     * @return the account
     */
    @GetMapping("/accounts/{id}")
    public ResponseEntity<String> get(@PathVariable("id") String id) {
        return JsonResponses.ok(mapper, accounts.getAccount(id));
    }

    /**
     * {@code GET /api/v1/accounts/{id}/ledger}.
     *
     * @param id the account id
     * @return the ledger, oldest line first
     */
    @GetMapping("/accounts/{id}/ledger")
    public ResponseEntity<String> ledger(@PathVariable("id") String id) {
        return JsonResponses.ok(mapper, accounts.getLedger(id));
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/in/web/ApiError.java`

`````java
package com.senior.pocketbank.adapter.in.web;

import tools.jackson.databind.json.JsonMapper;

/**
 * The one error body of the HTTP contract: {@code {"status":422,"error":"insufficient_funds","message":"..."}}, exactly
 * these three fields in this order. Driving-adapter model: the core never sees it.
 *
 * @param status  HTTP status, repeated in the body
 * @param error   stable machine-readable code
 * @param message safe human-readable text (no class name, stack trace or request content)
 */
public record ApiError(int status, String error, String message) {

    /**
     * Renders the body with the single web mapper (property order is the component order).
     *
     * @param mapper the strict web mapper
     * @return the JSON text
     */
    public String toJson(JsonMapper mapper) {
        return mapper.writeValueAsString(this);
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/in/web/ApiException.java`

`````java
package com.senior.pocketbank.adapter.in.web;

/**
 * Failure that belongs to the HTTP surface itself (wrong media type, malformed JSON shape, unknown path, bad lab
 * parameter) as opposed to a business rule of the domain. The status, the code and the text are defined here once, in the
 * factory methods and constants; {@link ApiExceptionHandler} turns the exception into the contract error body.
 */
public final class ApiException extends RuntimeException {

    /** Code of a request whose shape or content is invalid. */
    public static final String INVALID_REQUEST = "invalid_request";
    /** Code of an unknown path. */
    public static final String NOT_FOUND = "not_found";
    /** Code of a path that does not support the method. */
    public static final String METHOD_NOT_ALLOWED = "method_not_allowed";
    /** Code of a request with another media type than UTF-8 JSON. */
    public static final String UNSUPPORTED_MEDIA_TYPE = "unsupported_media_type";

    /** Text of {@link #INVALID_REQUEST} when no specific text applies. */
    public static final String MSG_INVALID_REQUEST = "the request is invalid";
    /** Text of {@link #NOT_FOUND}. */
    public static final String MSG_NOT_FOUND = "no such resource";
    /** Text of {@link #METHOD_NOT_ALLOWED}. */
    public static final String MSG_METHOD_NOT_ALLOWED = "the method is not supported for this resource";
    /** Text of {@link #UNSUPPORTED_MEDIA_TYPE}. */
    public static final String MSG_UNSUPPORTED_MEDIA_TYPE = "the request body must be application/json in UTF-8";

    private static final long serialVersionUID = 1L;

    private final int status;
    private final String code;

    private ApiException(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    /**
     * 400 invalid_request with a specific text.
     *
     * @param message what is wrong (must not echo request content)
     * @return the exception
     */
    public static ApiException invalidRequest(String message) {
        return new ApiException(400, INVALID_REQUEST, message);
    }

    /**
     * 415 unsupported_media_type.
     *
     * @return the exception
     */
    public static ApiException unsupportedMediaType() {
        return new ApiException(415, UNSUPPORTED_MEDIA_TYPE, MSG_UNSUPPORTED_MEDIA_TYPE);
    }

    /**
     * 404 not_found.
     *
     * @return the exception
     */
    public static ApiException notFound() {
        return new ApiException(404, NOT_FOUND, MSG_NOT_FOUND);
    }

    /**
     * The HTTP status.
     *
     * @return the status
     */
    public int status() {
        return status;
    }

    /**
     * The contract error code.
     *
     * @return the code
     */
    public String code() {
        return code;
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/in/web/ApiExceptionHandler.java`

`````java
package com.senior.pocketbank.adapter.in.web;

import com.senior.pocketbank.domain.DomainException;
import com.senior.pocketbank.domain.InjectedFailureException;

import jakarta.servlet.http.HttpServletRequest;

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

import tools.jackson.databind.json.JsonMapper;

/**
 * Driving-adapter translation of every failure into the contract error body. The mapping from the domain's sealed
 * {@link DomainException} hierarchy to status and code is the ONLY place where HTTP meets the business rules: the domain
 * knows no status code.
 * <ul>
 *   <li>{@link ApiException}: its own status and code;</li>
 *   <li>{@link DomainException}: the exhaustive switch in {@link #map};</li>
 *   <li>{@link InjectedFailureException} and any unexpected exception on {@code POST /api/v1/transfers}: 500
 *       {@code transfer_failed} after the transaction rolled back (nothing about the exception reaches the client);</li>
 *   <li>any other unexpected exception: 500 {@code internal_error};</li>
 *   <li>framework problems (routed through {@link #handleExceptionInternal}): 404 not_found, 405 method_not_allowed,
 *       415 unsupported_media_type, 400 invalid_request.</li>
 * </ul>
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private static final String TRANSFER_FAILED = "transfer_failed";
    private static final String MSG_TRANSFER_FAILED = "the transfer could not be completed; nothing was changed";
    private static final String INTERNAL_ERROR = "internal_error";
    private static final String MSG_INTERNAL_ERROR = "an unexpected error occurred";
    private static final String TRANSFERS_PATH = "/api/v1/transfers";

    private final JsonMapper mapper;

    /**
     * Creates the handler.
     *
     * @param mapper the single strict web mapper
     */
    public ApiExceptionHandler(JsonMapper mapper) {
        this.mapper = mapper;
    }

    /** HTTP-surface failures. */
    @ExceptionHandler(ApiException.class)
    ResponseEntity<String> handleApi(ApiException e) {
        return respond(new ApiError(e.status(), e.code(), e.getMessage()));
    }

    /** Business-rule failures of the domain. */
    @ExceptionHandler(DomainException.class)
    ResponseEntity<String> handleDomain(DomainException e) {
        return respond(map(e));
    }

    /** The lab's simulated crash: a normal 500 transfer_failed, logged without a stack trace. */
    @ExceptionHandler(InjectedFailureException.class)
    ResponseEntity<String> handleInjected(InjectedFailureException e) {
        LOG.warn("transfer failed by an injected failure: {}", e.getMessage());
        return respond(new ApiError(500, TRANSFER_FAILED, MSG_TRANSFER_FAILED));
    }

    /** Last resort: details go to the server log only. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<String> handleUnexpected(Exception e, HttpServletRequest request) {
        LOG.error("unexpected error on {} {}", request.getMethod(), request.getRequestURI(), e);
        boolean transferRequest = "POST".equals(request.getMethod()) && TRANSFERS_PATH.equals(request.getRequestURI());
        return transferRequest
                ? respond(new ApiError(500, TRANSFER_FAILED, MSG_TRANSFER_FAILED))
                : respond(new ApiError(500, INTERNAL_ERROR, MSG_INTERNAL_ERROR));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        int status = statusCode.value();
        if (status >= 500) {
            LOG.error("framework error {}", status, ex);
            return asObject(new ApiError(500, INTERNAL_ERROR, MSG_INTERNAL_ERROR), headers);
        }
        ApiError error = switch (status) {
            case 400 -> new ApiError(400, ApiException.INVALID_REQUEST, ApiException.MSG_INVALID_REQUEST);
            case 404 -> new ApiError(404, ApiException.NOT_FOUND, ApiException.MSG_NOT_FOUND);
            case 405 -> new ApiError(405, ApiException.METHOD_NOT_ALLOWED, ApiException.MSG_METHOD_NOT_ALLOWED);
            case 415 -> new ApiError(415, ApiException.UNSUPPORTED_MEDIA_TYPE, ApiException.MSG_UNSUPPORTED_MEDIA_TYPE);
            default -> new ApiError(status, ApiException.INVALID_REQUEST, ApiException.MSG_INVALID_REQUEST);
        };
        // protocol headers such as Allow on a 405 are kept; the body is always the contract JSON
        return asObject(error, headers);
    }

    /** Exhaustive mapping of the sealed domain hierarchy to status and error code. */
    private static ApiError map(DomainException e) {
        String message = e.getMessage();
        return switch (e) {
            case DomainException.IdempotencyKeyRequired x -> new ApiError(400, "idempotency_key_required", message);
            case DomainException.InvalidIdempotencyKey x -> new ApiError(400, "invalid_idempotency_key", message);
            case DomainException.InvalidAccountId x -> new ApiError(400, "invalid_account_id", message);
            case DomainException.InvalidAmount x -> new ApiError(422, "invalid_amount", message);
            case DomainException.SameAccount x -> new ApiError(422, "same_account", message);
            case DomainException.InsufficientFunds x -> new ApiError(422, "insufficient_funds", message);
            case DomainException.IdempotencyKeyReused x -> new ApiError(422, "idempotency_key_reused", message);
            case DomainException.AccountNotFound x -> new ApiError(404, "account_not_found", message);
            case DomainException.TransferNotFound x -> new ApiError(404, "transfer_not_found", message);
        };
    }

    private ResponseEntity<String> respond(ApiError error) {
        return ResponseEntity.status(error.status()).contentType(MediaType.APPLICATION_JSON).body(error.toJson(mapper));
    }

    private ResponseEntity<Object> asObject(ApiError error, HttpHeaders headers) {
        HttpHeaders copy = new HttpHeaders();
        if (headers != null) {
            copy.putAll(headers);
        }
        copy.setContentType(MediaType.APPLICATION_JSON);
        Object text = error.toJson(mapper);
        return new ResponseEntity<>(text, copy, HttpStatusCode.valueOf(error.status()));
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/in/web/AuditController.java`

`````java
package com.senior.pocketbank.adapter.in.web;

import com.senior.pocketbank.application.port.in.AuditUseCase;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import tools.jackson.databind.json.JsonMapper;

/** Driving adapter for {@code GET /api/v1/audit/summary}; calls only the {@link AuditUseCase} input port. */
@RestController
@RequestMapping("/api/v1")
public class AuditController {

    private final AuditUseCase audit;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param audit  the input port (decorated with a read-only transaction by the composition root)
     * @param mapper the single strict web mapper
     */
    public AuditController(AuditUseCase audit, JsonMapper mapper) {
        this.audit = audit;
        this.mapper = mapper;
    }

    /**
     * The audit summary.
     *
     * @return the summary
     */
    @GetMapping("/audit/summary")
    public ResponseEntity<String> summary() {
        return JsonResponses.ok(mapper, audit.summary());
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/in/web/JsonResponses.java`

`````java
package com.senior.pocketbank.adapter.in.web;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import tools.jackson.databind.json.JsonMapper;

/**
 * Builds JSON responses from the single mapper. Bodies are written as strings, so field order and the exact status are
 * decided here and not by message converter selection.
 */
public final class JsonResponses {

    private JsonResponses() {
    }

    /**
     * A JSON response.
     *
     * @param mapper the strict web mapper
     * @param status the HTTP status
     * @param value  the object to serialise
     * @return the response
     */
    public static ResponseEntity<String> json(JsonMapper mapper, int status, Object value) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(mapper.writeValueAsString(value));
    }

    /**
     * A 200 JSON response.
     *
     * @param mapper the strict web mapper
     * @param value  the object to serialise
     * @return the response
     */
    public static ResponseEntity<String> ok(JsonMapper mapper, Object value) {
        return json(mapper, 200, value);
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/in/web/StrictJsonMapper.java`

`````java
package com.senior.pocketbank.adapter.in.web;

import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Factory of the single strict mapper of the web adapter (Jackson 3 mappers are immutable and thread safe).
 * <ul>
 *   <li>duplicate property names are a syntax error and trailing tokens are rejected when reading;</li>
 *   <li>alphabetical property sorting is switched off explicitly (Jackson 3 sorts by default), so records keep their
 *       component order, which is the field order of the contract;</li>
 *   <li>timestamps are Strings in every model, so no time module is needed.</li>
 * </ul>
 */
public final class StrictJsonMapper {

    private StrictJsonMapper() {
    }

    /**
     * Builds the mapper.
     *
     * @return a new strict mapper
     */
    public static JsonMapper create() {
        return JsonMapper.builder()
                .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
                .build();
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/in/web/TransferController.java`

`````java
package com.senior.pocketbank.adapter.in.web;

import com.senior.pocketbank.application.port.in.QueryTransferUseCase;
import com.senior.pocketbank.application.port.in.TransferMoneyUseCase;

import jakarta.servlet.http.HttpServletRequest;

import java.io.IOException;
import java.io.InputStream;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import tools.jackson.databind.json.JsonMapper;

/**
 * Driving adapter for the transfer endpoints. It calls ONLY the input ports {@link TransferMoneyUseCase} and
 * {@link QueryTransferUseCase}; the transaction around the first one is added by the composition root, invisible here.
 *
 * <p>Order of the HTTP-level checks: media type, then the strict JSON shape (a malformed body is judged BEFORE the header);
 * the key header and the business rules are judged by the use case.
 */
@RestController
@RequestMapping("/api/v1")
public class TransferController {

    private static final int MAX_BODY_BYTES = 4096;

    private final TransferMoneyUseCase transferMoney;
    private final QueryTransferUseCase queryTransfer;
    private final TransferRequestParser parser;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param transferMoney the input port that moves money
     * @param queryTransfer the input port that reads a transfer
     * @param mapper        the single strict web mapper
     */
    public TransferController(TransferMoneyUseCase transferMoney, QueryTransferUseCase queryTransfer, JsonMapper mapper) {
        this.transferMoney = transferMoney;
        this.queryTransfer = queryTransfer;
        this.parser = new TransferRequestParser(mapper);
        this.mapper = mapper;
    }

    /**
     * {@code POST /api/v1/transfers}: 201 for a new transfer, 200 with {@code Idempotent-Replay: true} for a replay.
     *
     * @param key     the Idempotency-Key header, null when missing
     * @param request the servlet request (the body is read here, strictly)
     * @return the transfer
     * @throws IOException when the body cannot be read
     */
    @PostMapping("/transfers")
    public ResponseEntity<String> create(
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            HttpServletRequest request) throws IOException {
        TransferRequestParser.requireJsonContentType(request.getContentType());
        TransferMoneyUseCase.Command command = parser.parse(readBody(request), key);
        TransferMoneyUseCase.Result result = transferMoney.transfer(command);
        String body = mapper.writeValueAsString(result.transfer());
        if (result.replayed()) {
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).header("Idempotent-Replay", "true").body(body);
        }
        return ResponseEntity.status(201).contentType(MediaType.APPLICATION_JSON).body(body);
    }

    /**
     * {@code GET /api/v1/transfers/{id}}.
     *
     * @param id the transfer id
     * @return the transfer
     */
    @GetMapping("/transfers/{id}")
    public ResponseEntity<String> get(@PathVariable("id") String id) {
        return JsonResponses.ok(mapper, queryTransfer.getTransfer(id));
    }

    private static byte[] readBody(HttpServletRequest request) throws IOException {
        try (InputStream in = request.getInputStream()) {
            byte[] bytes = in.readNBytes(MAX_BODY_BYTES + 1);
            if (bytes.length > MAX_BODY_BYTES) {
                throw ApiException.invalidRequest("the request body is too large");
            }
            return bytes;
        }
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/in/web/TransferRequestParser.java`

`````java
package com.senior.pocketbank.adapter.in.web;

import com.senior.pocketbank.application.port.in.TransferMoneyUseCase;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Driving-adapter helper: checks the media type and reads the POST /transfers body strictly into the input port's command.
 * It has no Spring dependency, so a plain test can cover every malformed shape. The body is read here, not by Spring's
 * message converter, so the strictness never depends on a framework default. A decoding error, a syntax error (also
 * duplicate names and trailing tokens), an unknown or missing property, or a value of the wrong JSON type is a 400
 * {@code invalid_request}; the idempotency key is NOT judged here (the use case does that, after the body).
 */
public final class TransferRequestParser {

    private static final Set<String> FIELDS = Set.of("fromAccount", "toAccount", "amountMinor");

    private final JsonMapper mapper;

    /**
     * Creates the parser.
     *
     * @param mapper the strict web mapper
     */
    public TransferRequestParser(JsonMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * Requires {@code application/json}; a charset parameter is allowed but only UTF-8.
     *
     * @param contentType the Content-Type header value, may be null
     * @throws ApiException 415 unsupported_media_type
     */
    public static void requireJsonContentType(String contentType) {
        if (contentType == null) {
            throw ApiException.unsupportedMediaType();
        }
        String[] parts = contentType.split(";");
        if (!"application/json".equals(parts[0].trim().toLowerCase(Locale.ROOT))) {
            throw ApiException.unsupportedMediaType();
        }
        for (int i = 1; i < parts.length; i++) {
            String parameter = parts[i].trim();
            int equals = parameter.indexOf('=');
            if (equals < 0) {
                continue;
            }
            String name = parameter.substring(0, equals).trim().toLowerCase(Locale.ROOT);
            if ("charset".equals(name)) {
                String value = parameter.substring(equals + 1).trim().toLowerCase(Locale.ROOT);
                if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
                    value = value.substring(1, value.length() - 1);
                }
                if (!"utf-8".equals(value)) {
                    throw ApiException.unsupportedMediaType();
                }
            }
        }
    }

    /**
     * Parses the body into a command.
     *
     * @param body           the raw request body
     * @param idempotencyKey the Idempotency-Key header value, null when missing (passed through unjudged)
     * @return the command
     * @throws ApiException 400 invalid_request
     */
    public TransferMoneyUseCase.Command parse(byte[] body, String idempotencyKey) {
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(body))
                    .toString();
        } catch (CharacterCodingException e) {
            throw ApiException.invalidRequest("the request body is not valid UTF-8");
        }
        JsonNode root;
        try {
            root = mapper.readTree(text);
        } catch (JacksonException e) {
            // the parser message may quote the body: it is neither returned nor logged
            throw ApiException.invalidRequest("the request body is not valid JSON");
        }
        if (root == null || root.isMissingNode() || !root.isObject()) {
            throw ApiException.invalidRequest("the request body must be a JSON object");
        }
        for (String name : root.propertyNames()) {
            if (!FIELDS.contains(name)) {
                throw ApiException.invalidRequest("the request body contains an unknown property");
            }
        }
        String from = requiredString(root, "fromAccount");
        String to = requiredString(root, "toAccount");
        JsonNode amount = root.get("amountMinor");
        if (amount == null || !amount.isIntegralNumber() || !amount.canConvertToLong()) {
            throw ApiException.invalidRequest("amountMinor is required and must be an integer that fits a long");
        }
        return new TransferMoneyUseCase.Command(idempotencyKey, from, to, amount.longValue());
    }

    private static String requiredString(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isString()) {
            throw ApiException.invalidRequest(field + " is required and must be a string");
        }
        return node.stringValue();
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/out/fault/LabFaultAdapter.java`

`````java
package com.senior.pocketbank.adapter.out.fault;

import com.senior.pocketbank.application.port.out.FailurePoint;
import com.senior.pocketbank.application.port.out.FaultPort;
import com.senior.pocketbank.domain.InjectedFailureException;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Driven adapter implementing {@link FaultPort}: holds the armed failure point and throws an
 * {@link InjectedFailureException} when a transfer reaches exactly that point. It starts disarmed and only the lab
 * controller (present only in lab mode) ever arms it. Thread-safe: the armed point is one atomic reference.
 */
public final class LabFaultAdapter implements FaultPort {

    private final AtomicReference<FailurePoint> armed = new AtomicReference<>(FailurePoint.NONE);

    @Override
    public void reach(FailurePoint point) {
        if (point != FailurePoint.NONE && armed.get() == point) {
            throw new InjectedFailureException(point.name());
        }
    }

    /**
     * Arms a failure point (or disarms with {@link FailurePoint#NONE}).
     *
     * @param point the point to arm
     */
    public void arm(FailurePoint point) {
        armed.set(point);
    }

    /**
     * The currently armed point.
     *
     * @return the point, NONE when disarmed
     */
    public FailurePoint armed() {
        return armed.get();
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/out/persistence/jdbc/JdbcAccountAdapter.java`

`````java
package com.senior.pocketbank.adapter.out.persistence.jdbc;

import com.senior.pocketbank.application.port.out.LoadAccountsPort;
import com.senior.pocketbank.application.port.out.SaveAccountsPort;
import com.senior.pocketbank.domain.Account;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Driven adapter (PostgreSQL through {@link JdbcClient}) implementing {@link LoadAccountsPort} and
 * {@link SaveAccountsPort}. It has no transaction code: the statements join the transaction that the composition root's
 * decorator opened around the whole use case (the JDBC connection is bound to the thread by the transaction manager).
 *
 * <p>Locking: {@link #loadPairForUpdate} issues ONE statement {@code WHERE id IN (?, ?) ORDER BY id COLLATE "C" FOR UPDATE}, so the two
 * rows are locked in ascending id order whatever the direction of the transfer; opposite concurrent transfers therefore
 * queue instead of deadlocking.
 */
public final class JdbcAccountAdapter implements LoadAccountsPort, SaveAccountsPort {

    private static final String COLUMNS = "SELECT id, holder, balance_minor, opening_minor FROM accounts";

    private static final RowMapper<Account> ACCOUNT = (rs, rowNumber) -> new Account(
            rs.getString("id"), rs.getString("holder"), rs.getLong("balance_minor"), rs.getLong("opening_minor"));

    private final JdbcClient jdbc;

    /**
     * Creates the adapter.
     *
     * @param jdbc the JDBC client over the application data source
     */
    public JdbcAccountAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Account> findAccount(String id) {
        return jdbc.sql(COLUMNS + " WHERE id = :id").param("id", id).query(ACCOUNT).optional();
    }

    @Override
    public List<Account> findAllAccounts() {
        return jdbc.sql(COLUMNS + " ORDER BY id").query(ACCOUNT).list();
    }

    @Override
    public Map<String, Account> loadPairForUpdate(String firstId, String secondId) {
        List<Account> rows = jdbc.sql(COLUMNS + " WHERE id IN (:first, :second) ORDER BY id COLLATE \"C\" FOR UPDATE")
                .param("first", firstId)
                .param("second", secondId)
                .query(ACCOUNT)
                .list();
        Map<String, Account> pair = new LinkedHashMap<>();
        for (Account row : rows) {
            pair.put(row.id(), row);
        }
        return pair;
    }

    @Override
    public void saveAccount(Account account) {
        int rows = jdbc.sql("UPDATE accounts SET balance_minor = :balance WHERE id = :id")
                .param("balance", account.balanceMinor())
                .param("id", account.id())
                .update();
        if (rows != 1) {
            throw new IllegalStateException("cannot save an account that does not exist");
        }
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/out/persistence/jdbc/JdbcFixtureAdapter.java`

`````java
package com.senior.pocketbank.adapter.out.persistence.jdbc;

import com.senior.pocketbank.application.port.out.FixturePort;
import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.Fixture;

import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Driven adapter (PostgreSQL) implementing {@link FixturePort}. {@link #ensureFixture()} (called once at startup by the
 * {@link SchemaInitializer}) inserts the fixture accounts only when they are missing; {@link #resetToFixture()} (called in
 * a transaction by the lab) restores them and empties everything else. The statements act on the schema selected by the
 * JDBC URL ({@code currentSchema=pb_hexagonal}), nowhere else.
 */
public final class JdbcFixtureAdapter implements FixturePort {

    private static final String INSERT = "INSERT INTO accounts (id, holder, balance_minor, opening_minor)"
            + " VALUES (:id, :holder, :balance, :opening)";

    private final JdbcClient jdbc;

    /**
     * Creates the adapter.
     *
     * @param jdbc the JDBC client over the application data source
     */
    public JdbcFixtureAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Inserts the fixture accounts that do not exist yet; existing rows are left untouched. */
    public void ensureFixture() {
        for (Account account : Fixture.accounts()) {
            insert(account, " ON CONFLICT (id) DO NOTHING");
        }
    }

    @Override
    public void resetToFixture() {
        jdbc.sql("DELETE FROM ledger_entries").update();
        jdbc.sql("DELETE FROM transfers").update();
        List<String> ids = Fixture.accounts().stream().map(Account::id).toList();
        jdbc.sql("DELETE FROM accounts WHERE id NOT IN (:ids)").param("ids", ids).update();
        for (Account account : Fixture.accounts()) {
            insert(account, " ON CONFLICT (id) DO UPDATE SET holder = EXCLUDED.holder,"
                    + " balance_minor = EXCLUDED.balance_minor, opening_minor = EXCLUDED.opening_minor");
        }
        jdbc.sql("SELECT setval('transfer_seq', 1, false)").query(Long.class).single();
    }

    private void insert(Account account, String conflictClause) {
        jdbc.sql(INSERT + conflictClause)
                .param("id", account.id())
                .param("holder", account.holder())
                .param("balance", account.balanceMinor())
                .param("opening", account.openingMinor())
                .update();
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/out/persistence/jdbc/JdbcLedgerAdapter.java`

`````java
package com.senior.pocketbank.adapter.out.persistence.jdbc;

import com.senior.pocketbank.application.port.out.LedgerPort;
import com.senior.pocketbank.domain.LedgerEntry;

import java.util.List;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Driven adapter (PostgreSQL) implementing {@link LedgerPort}; lines are read back in id (= write) order. */
public final class JdbcLedgerAdapter implements LedgerPort {

    private static final RowMapper<LedgerEntry> ENTRY = (rs, rowNumber) -> new LedgerEntry(
            rs.getString("transfer_id"), rs.getString("account_id"),
            LedgerEntry.Direction.valueOf(rs.getString("direction")),
            rs.getLong("amount_minor"), rs.getLong("balance_after_minor"));

    private final JdbcClient jdbc;

    /**
     * Creates the adapter.
     *
     * @param jdbc the JDBC client over the application data source
     */
    public JdbcLedgerAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void append(LedgerEntry entry) {
        jdbc.sql("INSERT INTO ledger_entries (transfer_id, account_id, direction, amount_minor, balance_after_minor)"
                        + " VALUES (:transferId, :accountId, :direction, :amount, :balanceAfter)")
                .param("transferId", entry.transferId())
                .param("accountId", entry.accountId())
                .param("direction", entry.direction().name())
                .param("amount", entry.amountMinor())
                .param("balanceAfter", entry.balanceAfterMinor())
                .update();
    }

    @Override
    public List<LedgerEntry> findByAccount(String accountId) {
        return jdbc.sql("SELECT transfer_id, account_id, direction, amount_minor, balance_after_minor"
                        + " FROM ledger_entries WHERE account_id = :accountId ORDER BY id")
                .param("accountId", accountId)
                .query(ENTRY)
                .list();
    }

    @Override
    public long countEntries() {
        Long count = jdbc.sql("SELECT count(*) FROM ledger_entries").query(Long.class).single();
        return count;
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/out/persistence/jdbc/JdbcTransferStoreAdapter.java`

`````java
package com.senior.pocketbank.adapter.out.persistence.jdbc;

import com.senior.pocketbank.application.port.out.IdempotencyRaceException;
import com.senior.pocketbank.application.port.out.TransferStorePort;
import com.senior.pocketbank.domain.Transfer;
import com.senior.pocketbank.domain.TransferPolicy;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Driven adapter (PostgreSQL) implementing {@link TransferStorePort}. The transfers table carries the idempotency key
 * with a UNIQUE constraint, which is the final arbiter of two concurrent requests with the same key: the loser's insert
 * fails with a unique violation, which this adapter translates into the technology-free
 * {@link IdempotencyRaceException}. It is thrown straight out of the transaction (PostgreSQL has aborted it anyway); the
 * decorator in the composition root re-runs the use case after the rollback, and the second run answers a replay.
 * Transfer ids come from the database sequence {@code transfer_seq} (a rolled-back transfer leaves a gap, a lab reset
 * restarts the sequence).
 */
public final class JdbcTransferStoreAdapter implements TransferStorePort {

    private static final String SELECT = "SELECT id, idempotency_key, request_hash, from_account, to_account, amount_minor,"
            + " from_balance_minor, to_balance_minor, created_at FROM transfers";

    private static final RowMapper<Transfer> TRANSFER = (rs, rowNumber) -> new Transfer(
            rs.getString("id"), rs.getString("idempotency_key"), rs.getString("request_hash"),
            rs.getString("from_account"), rs.getString("to_account"), rs.getLong("amount_minor"),
            rs.getLong("from_balance_minor"), rs.getLong("to_balance_minor"),
            rs.getObject("created_at", OffsetDateTime.class).toInstant());

    private final JdbcClient jdbc;

    /**
     * Creates the adapter.
     *
     * @param jdbc the JDBC client over the application data source
     */
    public JdbcTransferStoreAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Transfer> findTransfer(String id) {
        return jdbc.sql(SELECT + " WHERE id = :id").param("id", id).query(TRANSFER).optional();
    }

    @Override
    public Optional<Transfer> findByIdempotencyKey(String key) {
        return jdbc.sql(SELECT + " WHERE idempotency_key = :key").param("key", key).query(TRANSFER).optional();
    }

    @Override
    public String nextTransferId() {
        Long next = jdbc.sql("SELECT nextval('transfer_seq')").query(Long.class).single();
        return TransferPolicy.formatTransferId(next);
    }

    @Override
    public void saveTransfer(Transfer transfer) {
        try {
            jdbc.sql("INSERT INTO transfers (id, idempotency_key, request_hash, from_account, to_account, amount_minor,"
                            + " from_balance_minor, to_balance_minor, created_at)"
                            + " VALUES (:id, :key, :hash, :from, :to, :amount, :fromBalance, :toBalance, :createdAt)")
                    .param("id", transfer.id())
                    .param("key", transfer.idempotencyKey())
                    .param("hash", transfer.requestHash())
                    .param("from", transfer.fromAccount())
                    .param("to", transfer.toAccount())
                    .param("amount", transfer.amountMinor())
                    .param("fromBalance", transfer.fromBalanceMinor())
                    .param("toBalance", transfer.toBalanceMinor())
                    .param("createdAt", OffsetDateTime.ofInstant(transfer.createdAt(), ZoneOffset.UTC))
                    .update();
        } catch (DuplicateKeyException e) {
            if (String.valueOf(e.getMostSpecificCause().getMessage()).contains("idempotency_key")) {
                throw new IdempotencyRaceException(e);
            }
            throw e;
        }
    }

    @Override
    public long countTransfers() {
        Long count = jdbc.sql("SELECT count(*) FROM transfers").query(Long.class).single();
        return count;
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/out/persistence/jdbc/SchemaInitializer.java`

`````java
package com.senior.pocketbank.adapter.out.persistence.jdbc;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Applies {@code db/schema.sql} statement by statement through {@link JdbcClient} and then makes sure the fixture accounts
 * exist. Created by the composition root only when {@code pocketbank.persistence=jdbc} (Boot's own {@code spring.sql.init}
 * is deliberately not used). Every statement is idempotent ({@code IF NOT EXISTS}), so a restart keeps the data.
 *
 * <p>Splitting: the script has no dollar quoting and no semicolon inside a string; full-line {@code --} comments are
 * dropped first and the rest is cut at each semicolon.
 */
public final class SchemaInitializer {

    private static final String RESOURCE = "/db/schema.sql";

    private final JdbcClient jdbc;
    private final JdbcFixtureAdapter fixture;

    /**
     * Creates the initializer.
     *
     * @param jdbc    the JDBC client over the application data source
     * @param fixture the adapter that seeds the fixture accounts
     */
    public SchemaInitializer(JdbcClient jdbc, JdbcFixtureAdapter fixture) {
        this.jdbc = jdbc;
        this.fixture = fixture;
    }

    /** Runs the schema script and seeds the fixture; invoked once at startup as the bean's init method. */
    public void initialize() {
        for (String statement : splitStatements(readScript())) {
            jdbc.sql(statement).update();
        }
        fixture.ensureFixture();
    }

    /**
     * Cuts a script into single statements.
     *
     * @param script the script text
     * @return the non-empty statements without comments and without the terminating semicolon
     */
    public static List<String> splitStatements(String script) {
        StringBuilder withoutComments = new StringBuilder();
        for (String line : script.split("\\R")) {
            if (!line.trim().startsWith("--")) {
                withoutComments.append(line).append('\n');
            }
        }
        List<String> statements = new ArrayList<>();
        for (String part : withoutComments.toString().split(";")) {
            String statement = part.trim();
            if (!statement.isEmpty()) {
                statements.add(statement);
            }
        }
        return statements;
    }

    private static String readScript() {
        try (InputStream in = SchemaInitializer.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("classpath resource " + RESOURCE + " is missing");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/out/persistence/memory/MemoryAccountAdapter.java`

`````java
package com.senior.pocketbank.adapter.out.persistence.memory;

import com.senior.pocketbank.application.port.out.LoadAccountsPort;
import com.senior.pocketbank.application.port.out.SaveAccountsPort;
import com.senior.pocketbank.domain.Account;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Driven adapter (memory) implementing {@link LoadAccountsPort} and {@link SaveAccountsPort} over the shared
 * {@link MemoryStore}. The pair is returned in ascending id order, the same contract as the database adapter's ordered
 * {@code FOR UPDATE}; the "lock" is the store's global lock held by the surrounding unit of work.
 */
public final class MemoryAccountAdapter implements LoadAccountsPort, SaveAccountsPort {

    private final MemoryStore store;

    /**
     * Creates the adapter.
     *
     * @param store the shared store
     */
    public MemoryAccountAdapter(MemoryStore store) {
        this.store = store;
    }

    @Override
    public Optional<Account> findAccount(String id) {
        return store.locked(() -> Optional.ofNullable(store.state().accounts.get(id)));
    }

    @Override
    public List<Account> findAllAccounts() {
        return store.locked(() -> new ArrayList<>(store.state().accounts.values()));
    }

    @Override
    public Map<String, Account> loadPairForUpdate(String firstId, String secondId) {
        store.requireUnitOfWork();
        String low = firstId.compareTo(secondId) <= 0 ? firstId : secondId;
        String high = firstId.compareTo(secondId) <= 0 ? secondId : firstId;
        Map<String, Account> pair = new LinkedHashMap<>();
        Account lowAccount = store.state().accounts.get(low);
        if (lowAccount != null) {
            pair.put(low, lowAccount);
        }
        Account highAccount = store.state().accounts.get(high);
        if (highAccount != null) {
            pair.put(high, highAccount);
        }
        return pair;
    }

    @Override
    public void saveAccount(Account account) {
        store.requireUnitOfWork();
        MemoryState state = store.state();
        if (!state.accounts.containsKey(account.id())) {
            throw new IllegalStateException("cannot save an account that does not exist");
        }
        state.accounts.put(account.id(), account);
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/out/persistence/memory/MemoryFixtureAdapter.java`

`````java
package com.senior.pocketbank.adapter.out.persistence.memory;

import com.senior.pocketbank.application.port.out.FixturePort;

/** Driven adapter (memory) implementing {@link FixturePort}: replaces the whole state with a fresh fixture. */
public final class MemoryFixtureAdapter implements FixturePort {

    private final MemoryStore store;

    /**
     * Creates the adapter.
     *
     * @param store the shared store
     */
    public MemoryFixtureAdapter(MemoryStore store) {
        this.store = store;
    }

    @Override
    public void resetToFixture() {
        store.replaceState(MemoryState.fixture());
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/out/persistence/memory/MemoryLedgerAdapter.java`

`````java
package com.senior.pocketbank.adapter.out.persistence.memory;

import com.senior.pocketbank.application.port.out.LedgerPort;
import com.senior.pocketbank.domain.LedgerEntry;

import java.util.List;

/** Driven adapter (memory) implementing {@link LedgerPort}: one append-only list inside the shared state. */
public final class MemoryLedgerAdapter implements LedgerPort {

    private final MemoryStore store;

    /**
     * Creates the adapter.
     *
     * @param store the shared store
     */
    public MemoryLedgerAdapter(MemoryStore store) {
        this.store = store;
    }

    @Override
    public void append(LedgerEntry entry) {
        store.requireUnitOfWork();
        store.state().ledger.add(entry);
    }

    @Override
    public List<LedgerEntry> findByAccount(String accountId) {
        return store.locked(() -> store.state().ledger.stream()
                .filter(entry -> entry.accountId().equals(accountId))
                .toList());
    }

    @Override
    public long countEntries() {
        return store.locked(() -> (long) store.state().ledger.size());
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/out/persistence/memory/MemoryState.java`

`````java
package com.senior.pocketbank.adapter.out.persistence.memory;

import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.Fixture;
import com.senior.pocketbank.domain.LedgerEntry;
import com.senior.pocketbank.domain.Transfer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The whole mutable state of the memory adapters in one object, so that a snapshot is one deep copy and a rollback is one
 * reference swap. Package-private: only the memory adapters and their {@link MemoryStore} touch it. The entities are
 * immutable records, so copying the maps and the list IS a deep copy.
 */
final class MemoryState {

    /** Accounts ordered by id. */
    final Map<String, Account> accounts = new TreeMap<>();
    /** Transfers in creation order. */
    final Map<String, Transfer> transfersById = new LinkedHashMap<>();
    /** Transfer id by idempotency key. */
    final Map<String, String> transferIdByKey = new HashMap<>();
    /** Ledger lines in the order they were written. */
    final List<LedgerEntry> ledger = new ArrayList<>();
    /** Last transfer sequence number handed out. */
    long sequence;

    /** A state holding only the fixture accounts. */
    static MemoryState fixture() {
        MemoryState state = new MemoryState();
        for (Account account : Fixture.accounts()) {
            state.accounts.put(account.id(), account);
        }
        return state;
    }

    /** A deep copy (maps, list and the sequence counter). */
    MemoryState copy() {
        MemoryState copy = new MemoryState();
        copy.accounts.putAll(accounts);
        copy.transfersById.putAll(transfersById);
        copy.transferIdByKey.putAll(transferIdByKey);
        copy.ledger.addAll(ledger);
        copy.sequence = sequence;
        return copy;
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/out/persistence/memory/MemoryStore.java`

`````java
package com.senior.pocketbank.adapter.out.persistence.memory;

import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * The shared store object of the memory adapters AND of the memory transaction executor (they cooperate through it):
 * it owns the one global {@link ReentrantLock} and the current {@link MemoryState}.
 *
 * <ul>
 *   <li>{@link #atomically} is the memory "transaction": take the lock, snapshot all state, run the work, and on ANY
 *       exception put the snapshot back (replacing the reference under the lock) and rethrow. Nested units of work are
 *       refused.</li>
 *   <li>{@link #consistently} is the read-only variant: lock, run, unlock, no snapshot.</li>
 *   <li>Writing adapters call {@link #requireUnitOfWork} first: a write outside {@code atomically} would escape the
 *       rollback, so it is refused instead of silently working.</li>
 * </ul>
 * The internals (state accessors) are package-private; only the two public methods are visible to the composition root.
 */
public final class MemoryStore {

    private final ReentrantLock lock = new ReentrantLock();
    private MemoryState state = MemoryState.fixture();

    /**
     * Runs a unit of work with all-or-nothing semantics.
     *
     * @param work the work
     * @param <T>  its result type
     * @return the result of the work
     * @throws IllegalStateException when called inside another unit of work of the same thread
     */
    public <T> T atomically(Supplier<T> work) {
        if (lock.isHeldByCurrentThread()) {
            throw new IllegalStateException("nested units of work are not supported");
        }
        lock.lock();
        try {
            MemoryState snapshot = state.copy();
            try {
                return work.get();
            } catch (RuntimeException | Error failure) {
                state = snapshot;
                throw failure;
            }
        } finally {
            lock.unlock();
        }
    }

    /**
     * Runs a read-only piece of work under the global lock, so that it sees a state between two transfers.
     *
     * @param work the work
     * @param <T>  its result type
     * @return the result of the work
     */
    public <T> T consistently(Supplier<T> work) {
        lock.lock();
        try {
            return work.get();
        } finally {
            lock.unlock();
        }
    }

    /** The current state; callers must hold the lock (through {@code atomically} or {@code locked}). */
    MemoryState state() {
        return state;
    }

    /** Replaces the whole state (reset); only valid inside a unit of work. */
    void replaceState(MemoryState replacement) {
        requireUnitOfWork();
        state = replacement;
    }

    /** Runs a read under the lock (re-entrant, so it also works inside a unit of work). */
    <T> T locked(Supplier<T> read) {
        return consistently(read);
    }

    /** Refuses a write that happens outside a unit of work. */
    void requireUnitOfWork() {
        if (!lock.isHeldByCurrentThread()) {
            throw new IllegalStateException("a write needs an open unit of work");
        }
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/out/persistence/memory/MemoryTransferStoreAdapter.java`

`````java
package com.senior.pocketbank.adapter.out.persistence.memory;

import com.senior.pocketbank.application.port.out.TransferStorePort;
import com.senior.pocketbank.domain.Transfer;
import com.senior.pocketbank.domain.TransferPolicy;

import java.util.Optional;

/**
 * Driven adapter (memory) implementing {@link TransferStorePort}: transfers by id and by idempotency key and the id
 * sequence, all inside the shared {@link MemoryStore} state so that the snapshot rollback covers them (the sequence too:
 * after a rollback the next id is the one that was never used).
 */
public final class MemoryTransferStoreAdapter implements TransferStorePort {

    private final MemoryStore store;

    /**
     * Creates the adapter.
     *
     * @param store the shared store
     */
    public MemoryTransferStoreAdapter(MemoryStore store) {
        this.store = store;
    }

    @Override
    public Optional<Transfer> findTransfer(String id) {
        return store.locked(() -> Optional.ofNullable(store.state().transfersById.get(id)));
    }

    @Override
    public Optional<Transfer> findByIdempotencyKey(String key) {
        return store.locked(() -> {
            MemoryState state = store.state();
            String id = state.transferIdByKey.get(key);
            return id == null ? Optional.<Transfer>empty() : Optional.ofNullable(state.transfersById.get(id));
        });
    }

    @Override
    public String nextTransferId() {
        store.requireUnitOfWork();
        MemoryState state = store.state();
        state.sequence++;
        return TransferPolicy.formatTransferId(state.sequence);
    }

    @Override
    public void saveTransfer(Transfer transfer) {
        store.requireUnitOfWork();
        MemoryState state = store.state();
        if (state.transferIdByKey.containsKey(transfer.idempotencyKey())) {
            throw new IllegalStateException("the idempotency key is already stored");
        }
        state.transfersById.put(transfer.id(), transfer);
        state.transferIdByKey.put(transfer.idempotencyKey(), transfer.id());
    }

    @Override
    public long countTransfers() {
        return store.locked(() -> (long) store.state().transfersById.size());
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/in/AuditUseCase.java`

`````java
package com.senior.pocketbank.application.port.in;

/** Input port (driving side): the consistency report of the whole ledger. */
public interface AuditUseCase {

    /**
     * Computes the audit summary. The composition root runs it inside a read-only transaction so that all numbers come
     * from one consistent state.
     *
     * @return the summary
     */
    Summary summary();

    /**
     * Audit summary.
     *
     * @param accounts         number of accounts
     * @param totalMinor       sum of all balances
     * @param openingTotalMinor sum of all opening balances
     * @param balanced         total equals opening total, ledger entries are twice the transfers, and every account
     *                         satisfies {@code opening + credits - debits == balance}
     * @param transfers        number of transfers
     * @param ledgerEntries    number of ledger lines
     */
    record Summary(long accounts, long totalMinor, long openingTotalMinor, boolean balanced, long transfers,
                   long ledgerEntries) {
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/in/QueryAccountsUseCase.java`

`````java
package com.senior.pocketbank.application.port.in;

import java.util.List;

/** Input port (driving side): read accounts and their ledgers. */
public interface QueryAccountsUseCase {

    /**
     * All accounts ordered by id.
     *
     * @return the accounts
     */
    List<AccountView> listAccounts();

    /**
     * One account.
     *
     * @param id the account id as sent by the client
     * @return the account
     * @throws com.senior.pocketbank.domain.DomainException.InvalidAccountId when the id has the wrong format
     * @throws com.senior.pocketbank.domain.DomainException.AccountNotFound  when no such account exists
     */
    AccountView getAccount(String id);

    /**
     * The ledger of one account, oldest line first.
     *
     * @param id the account id as sent by the client
     * @return the ledger
     * @throws com.senior.pocketbank.domain.DomainException.InvalidAccountId when the id has the wrong format
     * @throws com.senior.pocketbank.domain.DomainException.AccountNotFound  when no such account exists
     */
    LedgerView getLedger(String id);

    /**
     * An account as the outside world sees it.
     *
     * @param id           account id
     * @param holder       holder name
     * @param currency     always {@code INR}
     * @param balanceMinor balance in minor units
     */
    record AccountView(String id, String holder, String currency, long balanceMinor) {
    }

    /**
     * One ledger line.
     *
     * @param transferId        causing transfer
     * @param direction         {@code DEBIT} or {@code CREDIT}
     * @param amountMinor       amount in minor units
     * @param balanceAfterMinor balance right after the line
     */
    record LedgerEntryView(String transferId, String direction, long amountMinor, long balanceAfterMinor) {
    }

    /**
     * The ledger of one account.
     *
     * @param accountId the account
     * @param entries   its lines, oldest first
     */
    record LedgerView(String accountId, List<LedgerEntryView> entries) {
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/in/QueryTransferUseCase.java`

`````java
package com.senior.pocketbank.application.port.in;

/** Input port (driving side): read one stored transfer. */
public interface QueryTransferUseCase {

    /**
     * One transfer.
     *
     * @param id the transfer id as sent by the client (an id of the wrong format is simply not found)
     * @return the transfer
     * @throws com.senior.pocketbank.domain.DomainException.TransferNotFound when no such transfer exists
     */
    TransferView getTransfer(String id);
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/in/TransferMoneyUseCase.java`

`````java
package com.senior.pocketbank.application.port.in;

/**
 * Input port (driving side): the use case "move money between two accounts". The web adapter calls it and nothing else of
 * the application core. The implementation in {@code application.service} is a plain class; the transaction around it is
 * added by a decorator in the composition root, not here and not in the service.
 */
public interface TransferMoneyUseCase {

    /**
     * Executes or replays a transfer.
     *
     * @param command the request; {@code idempotencyKey} is null when the header was missing (the use case rejects it)
     * @return the transfer and whether it is a replay of an earlier identical request
     */
    Result transfer(Command command);

    /**
     * Command model.
     *
     * @param idempotencyKey the client key, null when missing
     * @param fromAccount    source account id
     * @param toAccount      target account id
     * @param amountMinor    amount in minor units
     */
    record Command(String idempotencyKey, String fromAccount, String toAccount, long amountMinor) {
    }

    /**
     * Result model.
     *
     * @param transfer the stored transfer
     * @param replayed true when an earlier identical request had already created it (no money moved now)
     */
    record Result(TransferView transfer, boolean replayed) {
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/in/TransferView.java`

`````java
package com.senior.pocketbank.application.port.in;

/**
 * Result model of the input ports: a transfer as the outside world sees it (the stored idempotency key and request
 * fingerprint are internal and not part of it). The component order is the field order of the HTTP contract.
 *
 * @param transferId       transfer id
 * @param fromAccount      debited account
 * @param toAccount        credited account
 * @param amountMinor      amount in minor units
 * @param status           always {@code COMPLETED} (a failed transfer leaves no trace)
 * @param fromBalanceMinor balance of the debited account after the transfer
 * @param toBalanceMinor   balance of the credited account after the transfer
 * @param createdAt        UTC ISO-8601 timestamp with seconds
 */
public record TransferView(String transferId, String fromAccount, String toAccount, long amountMinor, String status,
                           long fromBalanceMinor, long toBalanceMinor, String createdAt) {
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/out/FailurePoint.java`

`````java
package com.senior.pocketbank.application.port.out;

/** The places of a transfer where the lab can inject a failure (see {@link FaultPort}). */
public enum FailurePoint {
    /** No failure. */
    NONE,
    /** After the debit side was applied and before the credit side. */
    AFTER_DEBIT,
    /** After both sides and both ledger lines were applied, before the transaction commits. */
    AFTER_CREDIT
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/out/FaultPort.java`

`````java
package com.senior.pocketbank.application.port.out;

/**
 * Output port (driven side): the failure-injection seam. The transfer service calls {@link #reach} at the two injection
 * points; the lab adapter decides whether the call throws. Without lab mode the adapter never throws.
 */
public interface FaultPort {

    /**
     * Declares that the transfer reached a point; throws a RuntimeException when this point is armed.
     *
     * @param point the point reached
     */
    void reach(FailurePoint point);
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/out/FixturePort.java`

`````java
package com.senior.pocketbank.application.port.out;

/**
 * Output port (driven side): restoring the starting position (lab reset). It is a port of its own because a reset touches
 * accounts, transfers, ledger and the id sequence at once and must not be spread over the other ports.
 */
public interface FixturePort {

    /**
     * Restores ACC-A and ACC-B to their opening balances, deletes every transfer, ledger line and stored idempotency
     * key, and restarts the transfer id sequence at 1. Must be called inside the unit of work.
     */
    void resetToFixture();
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/out/IdempotencyRaceException.java`

`````java
package com.senior.pocketbank.application.port.out;

/**
 * Failure declared by {@link TransferStorePort#saveTransfer}: a concurrent request with the same idempotency key committed
 * first (a unique-key violation in a database adapter). The core never catches it: the transaction must end first, so the
 * decorator in the composition root catches it AFTER the failed transaction and runs the use case once more, which then
 * finds the stored transfer and answers a replay (or a key reuse).
 */
public final class IdempotencyRaceException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the failure.
     *
     * @param cause the technical cause (kept for the server log, never shown to a client)
     */
    public IdempotencyRaceException(Throwable cause) {
        super("the idempotency key was stored by a concurrent request", cause);
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/out/LedgerPort.java`

`````java
package com.senior.pocketbank.application.port.out;

import com.senior.pocketbank.domain.LedgerEntry;

import java.util.List;

/** Output port (driven side): the append-only ledger. */
public interface LedgerPort {

    /**
     * Appends one line. Must be called inside the unit of work.
     *
     * @param entry the line
     */
    void append(LedgerEntry entry);

    /**
     * The lines of one account in the order they were written (oldest first).
     *
     * @param accountId the account
     * @return the lines
     */
    List<LedgerEntry> findByAccount(String accountId);

    /**
     * Number of ledger lines.
     *
     * @return the count
     */
    long countEntries();
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/out/LoadAccountsPort.java`

`````java
package com.senior.pocketbank.application.port.out;

import com.senior.pocketbank.domain.Account;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Output port (driven side): reading accounts. Implemented by the persistence adapters. */
public interface LoadAccountsPort {

    /**
     * One account by id; an id of any format is allowed (a malformed id is just not found).
     *
     * @param id the id
     * @return the account, empty when absent
     */
    Optional<Account> findAccount(String id);

    /**
     * All accounts ordered by id.
     *
     * @return the accounts
     */
    List<Account> findAllAccounts();

    /**
     * Loads the two accounts of a transfer and LOCKS them until the surrounding unit of work ends. The adapter locks in
     * ASCENDING id order whatever the argument order (so opposite concurrent transfers cannot deadlock) and returns the
     * accounts in that order. An account that does not exist is simply missing from the map.
     *
     * @param firstId  one account id
     * @param secondId the other account id
     * @return the existing accounts by id, ascending
     */
    Map<String, Account> loadPairForUpdate(String firstId, String secondId);
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/out/SaveAccountsPort.java`

`````java
package com.senior.pocketbank.application.port.out;

import com.senior.pocketbank.domain.Account;

/** Output port (driven side): writing account balances. Implemented by the persistence adapters. */
public interface SaveAccountsPort {

    /**
     * Stores the new balance of an existing account.
     *
     * @param account the account with its new balance
     */
    void saveAccount(Account account);
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/out/TransferStorePort.java`

`````java
package com.senior.pocketbank.application.port.out;

import com.senior.pocketbank.domain.Transfer;

import java.util.Optional;

/** Output port (driven side): the store of completed transfers and their idempotency keys. */
public interface TransferStorePort {

    /**
     * One transfer by id; an id of any format is allowed (a malformed id is just not found).
     *
     * @param id the id
     * @return the transfer, empty when absent
     */
    Optional<Transfer> findTransfer(String id);

    /**
     * The transfer created with an idempotency key.
     *
     * @param key the key
     * @return the transfer, empty when the key was never used successfully
     */
    Optional<Transfer> findByIdempotencyKey(String key);

    /**
     * Reserves the next transfer id ({@code TRF-000001}, ...). Must be called inside the unit of work.
     *
     * @return the id
     */
    String nextTransferId();

    /**
     * Stores a new transfer together with its idempotency key.
     *
     * @param transfer the transfer
     * @throws IdempotencyRaceException when a concurrent request stored the same key first (database adapters)
     */
    void saveTransfer(Transfer transfer);

    /**
     * Number of stored transfers.
     *
     * @return the count
     */
    long countTransfers();
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/application/service/AuditService.java`

`````java
package com.senior.pocketbank.application.service;

import com.senior.pocketbank.application.port.in.AuditUseCase;
import com.senior.pocketbank.application.port.out.LedgerPort;
import com.senior.pocketbank.application.port.out.LoadAccountsPort;
import com.senior.pocketbank.application.port.out.TransferStorePort;
import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.LedgerEntry;

import java.util.List;

/**
 * Application service implementing {@link AuditUseCase}. It only reads; the consistent snapshot comes from the read-only
 * transaction that the composition root puts around the input port ({@code TransactionalAuditUseCase}).
 */
public class AuditService implements AuditUseCase {

    private final LoadAccountsPort accounts;
    private final TransferStorePort transfers;
    private final LedgerPort ledger;

    /**
     * Creates the service.
     *
     * @param accounts  account reading port
     * @param transfers transfer store port
     * @param ledger    ledger port
     */
    public AuditService(LoadAccountsPort accounts, TransferStorePort transfers, LedgerPort ledger) {
        this.accounts = accounts;
        this.transfers = transfers;
        this.ledger = ledger;
    }

    @Override
    public Summary summary() {
        List<Account> all = accounts.findAllAccounts();
        long total = 0;
        long opening = 0;
        boolean everyAccountAgrees = true;
        for (Account account : all) {
            total += account.balanceMinor();
            opening += account.openingMinor();
            long credits = 0;
            long debits = 0;
            for (LedgerEntry entry : ledger.findByAccount(account.id())) {
                if (entry.direction() == LedgerEntry.Direction.CREDIT) {
                    credits += entry.amountMinor();
                } else {
                    debits += entry.amountMinor();
                }
            }
            if (account.openingMinor() + credits - debits != account.balanceMinor()) {
                everyAccountAgrees = false;
            }
        }
        long transferCount = transfers.countTransfers();
        long entryCount = ledger.countEntries();
        boolean balanced = total == opening && entryCount == 2 * transferCount && everyAccountAgrees;
        return new Summary(all.size(), total, opening, balanced, transferCount, entryCount);
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/application/service/QueryAccountsService.java`

`````java
package com.senior.pocketbank.application.service;

import com.senior.pocketbank.application.port.in.QueryAccountsUseCase;
import com.senior.pocketbank.application.port.out.LedgerPort;
import com.senior.pocketbank.application.port.out.LoadAccountsPort;
import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.DomainException;
import com.senior.pocketbank.domain.TransferPolicy;

import java.util.List;

/** Application service implementing {@link QueryAccountsUseCase}. Plain class; reads through output ports only. */
public class QueryAccountsService implements QueryAccountsUseCase {

    private final LoadAccountsPort accounts;
    private final LedgerPort ledger;

    /**
     * Creates the service.
     *
     * @param accounts account reading port
     * @param ledger   ledger port
     */
    public QueryAccountsService(LoadAccountsPort accounts, LedgerPort ledger) {
        this.accounts = accounts;
        this.ledger = ledger;
    }

    @Override
    public List<AccountView> listAccounts() {
        return accounts.findAllAccounts().stream().map(Views::account).toList();
    }

    @Override
    public AccountView getAccount(String id) {
        return Views.account(require(id));
    }

    @Override
    public LedgerView getLedger(String id) {
        Account account = require(id);
        List<LedgerEntryView> entries = ledger.findByAccount(account.id()).stream().map(Views::entry).toList();
        return new LedgerView(account.id(), entries);
    }

    private Account require(String id) {
        TransferPolicy.requireValidAccountId(id);
        return accounts.findAccount(id).orElseThrow(DomainException.AccountNotFound::new);
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/application/service/QueryTransferService.java`

`````java
package com.senior.pocketbank.application.service;

import com.senior.pocketbank.application.port.in.QueryTransferUseCase;
import com.senior.pocketbank.application.port.in.TransferView;
import com.senior.pocketbank.application.port.out.TransferStorePort;
import com.senior.pocketbank.domain.DomainException;

/** Application service implementing {@link QueryTransferUseCase}. Plain class. */
public class QueryTransferService implements QueryTransferUseCase {

    private final TransferStorePort transfers;

    /**
     * Creates the service.
     *
     * @param transfers transfer store port
     */
    public QueryTransferService(TransferStorePort transfers) {
        this.transfers = transfers;
    }

    @Override
    public TransferView getTransfer(String id) {
        return transfers.findTransfer(id).map(Views::transfer).orElseThrow(DomainException.TransferNotFound::new);
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/application/service/TransferMoneyService.java`

`````java
package com.senior.pocketbank.application.service;

import com.senior.pocketbank.application.port.in.TransferMoneyUseCase;
import com.senior.pocketbank.application.port.out.FailurePoint;
import com.senior.pocketbank.application.port.out.FaultPort;
import com.senior.pocketbank.application.port.out.LedgerPort;
import com.senior.pocketbank.application.port.out.LoadAccountsPort;
import com.senior.pocketbank.application.port.out.SaveAccountsPort;
import com.senior.pocketbank.application.port.out.TransferStorePort;
import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.DomainException;
import com.senior.pocketbank.domain.LedgerEntry;
import com.senior.pocketbank.domain.Transfer;
import com.senior.pocketbank.domain.TransferPolicy;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Optional;

/**
 * Application service implementing the {@link TransferMoneyUseCase} input port. A PLAIN class: no annotation, no
 * framework import, no transaction code. It orchestrates the domain rules and the output ports in the order fixed by the
 * HTTP contract. Atomicity is NOT its business: the composition root wraps the whole call in a transaction (decorator
 * {@code TransactionalTransferUseCase}), which is exactly why this class can be tested with plain in-memory port fakes.
 *
 * <p>Order: key present then valid, amount range, distinct accounts; then idempotency lookup (replay or reuse), source
 * account, target account, funds; then the writes. A request that is rejected before the writes stores nothing.
 */
public class TransferMoneyService implements TransferMoneyUseCase {

    private final LoadAccountsPort loadAccounts;
    private final SaveAccountsPort saveAccounts;
    private final TransferStorePort transfers;
    private final LedgerPort ledger;
    private final FaultPort faults;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param loadAccounts reading and locking accounts
     * @param saveAccounts writing balances
     * @param transfers    transfer store and id sequence
     * @param ledger       ledger
     * @param faults       failure-injection seam
     * @param clock        time source
     */
    public TransferMoneyService(LoadAccountsPort loadAccounts, SaveAccountsPort saveAccounts,
                                TransferStorePort transfers, LedgerPort ledger, FaultPort faults, Clock clock) {
        this.loadAccounts = loadAccounts;
        this.saveAccounts = saveAccounts;
        this.transfers = transfers;
        this.ledger = ledger;
        this.faults = faults;
        this.clock = clock;
    }

    @Override
    public Result transfer(Command command) {
        TransferPolicy.requireIdempotencyKey(command.idempotencyKey());
        TransferPolicy.requireAmountInRange(command.amountMinor());
        TransferPolicy.requireDistinctAccounts(command.fromAccount(), command.toAccount());

        String from = command.fromAccount();
        String to = command.toAccount();
        long amount = command.amountMinor();
        String hash = TransferPolicy.requestHash(from, to, amount);

        // Idempotency first: a replay must win even if the balances changed since (and before any account lookup).
        Optional<Result> earlier = earlierResult(command.idempotencyKey(), hash);
        if (earlier.isPresent()) {
            return earlier.get();
        }

        Map<String, Account> locked = loadAccounts.loadPairForUpdate(from, to);
        // Look again now that the account rows are locked. A concurrent request with the same key may have committed
        // while this one waited for the lock; it may even have spent the whole balance, and the answer must then still
        // be the replay, not insufficient_funds. (The unique key on the transfer row remains the last arbiter.)
        earlier = earlierResult(command.idempotencyKey(), hash);
        if (earlier.isPresent()) {
            return earlier.get();
        }
        Account source = locked.get(from);
        if (source == null) {
            throw new DomainException.AccountNotFound();
        }
        Account target = locked.get(to);
        if (target == null) {
            throw new DomainException.AccountNotFound();
        }
        TransferPolicy.requireFunds(source, amount);

        Account debited = TransferPolicy.debit(source, amount);
        Account credited = TransferPolicy.credit(target, amount);
        String id = transfers.nextTransferId();
        Transfer transfer = new Transfer(id, command.idempotencyKey(), hash, from, to, amount,
                debited.balanceMinor(), credited.balanceMinor(), Instant.now(clock).truncatedTo(ChronoUnit.SECONDS));

        // The transfer row goes first: a concurrent duplicate key fails here, before any balance was touched, and the
        // ledger lines (which reference the transfer) can follow.
        transfers.saveTransfer(transfer);
        saveAccounts.saveAccount(debited);
        faults.reach(FailurePoint.AFTER_DEBIT);
        saveAccounts.saveAccount(credited);
        ledger.append(LedgerEntry.debit(id, debited, amount));
        ledger.append(LedgerEntry.credit(id, credited, amount));
        faults.reach(FailurePoint.AFTER_CREDIT);
        return new Result(Views.transfer(transfer), false);
    }

    /** The replay of an earlier identical request, or a key reuse failure, or empty when the key is new. */
    private Optional<Result> earlierResult(String key, String hash) {
        Optional<Transfer> existing = transfers.findByIdempotencyKey(key);
        if (existing.isEmpty()) {
            return Optional.empty();
        }
        if (!existing.get().requestHash().equals(hash)) {
            throw new DomainException.IdempotencyKeyReused();
        }
        return Optional.of(new Result(Views.transfer(existing.get()), true));
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/application/service/Views.java`

`````java
package com.senior.pocketbank.application.service;

import com.senior.pocketbank.application.port.in.QueryAccountsUseCase.AccountView;
import com.senior.pocketbank.application.port.in.QueryAccountsUseCase.LedgerEntryView;
import com.senior.pocketbank.application.port.in.TransferView;
import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.LedgerEntry;
import com.senior.pocketbank.domain.Transfer;
import com.senior.pocketbank.domain.TransferPolicy;

import java.time.format.DateTimeFormatter;

/**
 * Mapping from domain entities to the result models of the input ports (the single place where the contract's status text
 * and timestamp format are produced).
 */
final class Views {

    private Views() {
    }

    static TransferView transfer(Transfer t) {
        return new TransferView(t.id(), t.fromAccount(), t.toAccount(), t.amountMinor(), "COMPLETED",
                t.fromBalanceMinor(), t.toBalanceMinor(), DateTimeFormatter.ISO_INSTANT.format(t.createdAt()));
    }

    static AccountView account(Account a) {
        return new AccountView(a.id(), a.holder(), TransferPolicy.CURRENCY, a.balanceMinor());
    }

    static LedgerEntryView entry(LedgerEntry e) {
        return new LedgerEntryView(e.transferId(), e.direction().name(), e.amountMinor(), e.balanceAfterMinor());
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/LabController.java`

`````java
package com.senior.pocketbank.bootstrap;

import com.senior.pocketbank.adapter.in.web.ApiException;
import com.senior.pocketbank.adapter.in.web.JsonResponses;
import com.senior.pocketbank.adapter.out.fault.LabFaultAdapter;
import com.senior.pocketbank.application.port.out.FailurePoint;
import com.senior.pocketbank.application.port.out.FixturePort;
import com.senior.pocketbank.domain.Fixture;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import tools.jackson.databind.json.JsonMapper;

/**
 * Driving adapter for the lab endpoints, present only with {@code pocketbank.lab.enabled=true} (loopback only, no token:
 * never enable it outside a lab). It lives in the composition root because it needs the lab-only collaborators (the fault
 * adapter, the fixture port, the transaction mechanism and the effective settings) that no input port exposes.
 */
@RestController
@RequestMapping("/lab")
@ConditionalOnProperty(name = "pocketbank.lab.enabled", havingValue = "true")
public class LabController {

    /** The placement statement of this variant, exactly as the shared names of the week fix it. */
    static final String TRANSACTION_PLACEMENT = "decorator on the input port, applied in the composition root";

    private final LabFaultAdapter faults;
    private final FixturePort fixture;
    private final TransactionExecutor executor;
    private final PocketBankProperties props;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param faults   the failure-injection adapter
     * @param fixture  the fixture reset port
     * @param executor the transaction mechanism (the reset runs in one transaction)
     * @param props    effective settings
     * @param mapper   the single strict web mapper
     */
    public LabController(LabFaultAdapter faults, FixturePort fixture, TransactionExecutor executor,
                         PocketBankProperties props, JsonMapper mapper) {
        this.faults = faults;
        this.fixture = fixture;
        this.executor = executor;
        this.props = props;
        this.mapper = mapper;
    }

    /**
     * Body of {@code POST /lab/reset}.
     *
     * @param status   always {@code reset}
     * @param accounts number of fixture accounts
     */
    public record ResetResult(String status, int accounts) {
    }

    /**
     * Body of {@code POST /lab/failure}.
     *
     * @param failureAt the armed failure point
     */
    public record FailureResult(String failureAt) {
    }

    /**
     * Body of {@code GET /lab/info}.
     *
     * @param variant              always {@code hexagonal}
     * @param persistence          {@code jdbc} or {@code memory}
     * @param transactionPlacement where the transaction is placed
     * @param failureAt            the armed failure point
     * @param labEnabled           always true here
     */
    public record InfoResult(String variant, String persistence, String transactionPlacement, String failureAt,
                             boolean labEnabled) {
    }

    /**
     * {@code POST /lab/reset}: restores the fixture in one transaction and disarms the failure point.
     *
     * @return the reset result
     */
    @PostMapping("/reset")
    public ResponseEntity<String> reset() {
        executor.inTransaction(() -> {
            fixture.resetToFixture();
            return Boolean.TRUE;
        });
        faults.arm(FailurePoint.NONE);
        return JsonResponses.ok(mapper, new ResetResult("reset", Fixture.accounts().size()));
    }

    /**
     * {@code POST /lab/failure?at=NONE|AFTER_DEBIT|AFTER_CREDIT}.
     *
     * @param at the failure point name
     * @return the armed point
     */
    @PostMapping("/failure")
    public ResponseEntity<String> failure(@RequestParam(value = "at", required = false) String at) {
        FailurePoint point;
        try {
            point = FailurePoint.valueOf(at == null ? "" : at);
        } catch (IllegalArgumentException e) {
            throw ApiException.invalidRequest("at must be NONE, AFTER_DEBIT or AFTER_CREDIT");
        }
        faults.arm(point);
        return JsonResponses.ok(mapper, new FailureResult(point.name()));
    }

    /**
     * {@code GET /lab/info}.
     *
     * @return what this variant is and how it is configured
     */
    @GetMapping("/info")
    public ResponseEntity<String> info() {
        return JsonResponses.ok(mapper, new InfoResult("hexagonal", props.persistence(), TRANSACTION_PLACEMENT,
                faults.armed().name(), props.lab().enabled()));
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/LabDisabledController.java`

`````java
package com.senior.pocketbank.bootstrap;

import com.senior.pocketbank.adapter.in.web.ApiException;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Answers every {@code /lab/**} request, any method, with 404 {@code not_found} while lab mode is off. Without it an
 * unmapped method on a path family that exists only in lab mode could answer 405 instead of 404 and reveal that the family
 * is special. Present only when {@code pocketbank.lab.enabled} is false or absent, so it never competes with the real
 * {@link LabController}.
 */
@RestController
@ConditionalOnProperty(name = "pocketbank.lab.enabled", havingValue = "false", matchIfMissing = true)
public class LabDisabledController {

    /** Handles all HTTP methods (no {@code method} restriction on the mapping). */
    @RequestMapping("/lab/**")
    public void notFound() {
        throw ApiException.notFound();
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/MemoryTransactionExecutor.java`

`````java
package com.senior.pocketbank.bootstrap;

import com.senior.pocketbank.adapter.out.persistence.memory.MemoryStore;

import java.util.function.Supplier;

/**
 * {@link TransactionExecutor} for the memory adapters. It cooperates with them through the shared {@link MemoryStore}:
 * a write transaction is {@link MemoryStore#atomically} (global lock, snapshot, restore on any exception), a read-only
 * transaction is {@link MemoryStore#consistently} (global lock, no snapshot). No framework class is involved.
 */
public final class MemoryTransactionExecutor implements TransactionExecutor {

    private final MemoryStore store;

    /**
     * Creates the executor.
     *
     * @param store the store shared with the memory adapters
     */
    public MemoryTransactionExecutor(MemoryStore store) {
        this.store = store;
    }

    @Override
    public <T> T inTransaction(Supplier<T> work) {
        return store.atomically(work);
    }

    @Override
    public <T> T inReadOnlyTransaction(Supplier<T> work) {
        return store.consistently(work);
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/PersistenceConfig.java`

`````java
package com.senior.pocketbank.bootstrap;

import com.senior.pocketbank.adapter.out.persistence.jdbc.JdbcAccountAdapter;
import com.senior.pocketbank.adapter.out.persistence.jdbc.JdbcFixtureAdapter;
import com.senior.pocketbank.adapter.out.persistence.jdbc.JdbcLedgerAdapter;
import com.senior.pocketbank.adapter.out.persistence.jdbc.JdbcTransferStoreAdapter;
import com.senior.pocketbank.adapter.out.persistence.jdbc.SchemaInitializer;
import com.senior.pocketbank.adapter.out.persistence.memory.MemoryAccountAdapter;
import com.senior.pocketbank.adapter.out.persistence.memory.MemoryFixtureAdapter;
import com.senior.pocketbank.adapter.out.persistence.memory.MemoryLedgerAdapter;
import com.senior.pocketbank.adapter.out.persistence.memory.MemoryStore;
import com.senior.pocketbank.adapter.out.persistence.memory.MemoryTransferStoreAdapter;

import javax.sql.DataSource;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * Chooses the persistence adapters by the property {@code pocketbank.persistence}: swapping {@code memory} and
 * {@code jdbc} changes ONLY which of the two nested configurations is active here, never a line of the application core
 * or of the web adapter. The adapters are plain classes (no annotations); each configuration also provides the matching
 * {@link TransactionExecutor}, because the transaction mechanism must fit the adapters (a JDBC transaction manager for
 * JDBC, the shared store's lock and snapshot for memory).
 *
 * <p>The memory configuration is chosen for every value except {@code jdbc}, so an unknown value still builds the
 * context far enough for {@link StartupChecks} to refuse it with its clear message.
 */
@Configuration(proxyBeanMethods = false)
public class PersistenceConfig {

    /** The PostgreSQL adapters (active for {@code pocketbank.persistence=jdbc}). */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "jdbc")
    static class JdbcPersistence {

        @Bean
        JdbcAccountAdapter jdbcAccountAdapter(DataSource dataSource) {
            return new JdbcAccountAdapter(JdbcClient.create(dataSource));
        }

        @Bean
        JdbcTransferStoreAdapter jdbcTransferStoreAdapter(DataSource dataSource) {
            return new JdbcTransferStoreAdapter(JdbcClient.create(dataSource));
        }

        @Bean
        JdbcLedgerAdapter jdbcLedgerAdapter(DataSource dataSource) {
            return new JdbcLedgerAdapter(JdbcClient.create(dataSource));
        }

        @Bean
        JdbcFixtureAdapter jdbcFixtureAdapter(DataSource dataSource) {
            return new JdbcFixtureAdapter(JdbcClient.create(dataSource));
        }

        @Bean
        TransactionExecutor springTransactionExecutor(PlatformTransactionManager transactionManager) {
            return new SpringTransactionExecutor(transactionManager);
        }

        /** Applies db/schema.sql and seeds the fixture once at startup (after the startup checks passed). */
        @Bean(initMethod = "initialize")
        @DependsOn("startupChecks")
        SchemaInitializer schemaInitializer(DataSource dataSource, JdbcFixtureAdapter fixture) {
            return new SchemaInitializer(JdbcClient.create(dataSource), fixture);
        }
    }

    /** The in-process adapters (active unless {@code pocketbank.persistence=jdbc}). */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnExpression("!'${pocketbank.persistence:memory}'.equalsIgnoreCase('jdbc')")
    static class MemoryPersistence {

        @Bean
        MemoryStore memoryStore() {
            return new MemoryStore();
        }

        @Bean
        MemoryAccountAdapter memoryAccountAdapter(MemoryStore store) {
            return new MemoryAccountAdapter(store);
        }

        @Bean
        MemoryTransferStoreAdapter memoryTransferStoreAdapter(MemoryStore store) {
            return new MemoryTransferStoreAdapter(store);
        }

        @Bean
        MemoryLedgerAdapter memoryLedgerAdapter(MemoryStore store) {
            return new MemoryLedgerAdapter(store);
        }

        @Bean
        MemoryFixtureAdapter memoryFixtureAdapter(MemoryStore store) {
            return new MemoryFixtureAdapter(store);
        }

        @Bean
        TransactionExecutor memoryTransactionExecutor(MemoryStore store) {
            return new MemoryTransactionExecutor(store);
        }
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/PocketBankProperties.java`

`````java
package com.senior.pocketbank.bootstrap;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed view of the {@code pocketbank.*} properties (composition-root concern: the application core never sees
 * configuration). Defaults live in {@code application.properties}; cross-field rules are enforced by {@link StartupChecks}.
 *
 * @param persistence {@code memory} or {@code jdbc} (anything else is refused at startup)
 * @param lab         lab switch
 */
@ConfigurationProperties("pocketbank")
public record PocketBankProperties(String persistence, Lab lab) {

    /** Fills absent values with the safe defaults (memory, lab off). */
    public PocketBankProperties {
        if (persistence == null || persistence.isBlank()) {
            persistence = "memory";
        }
        if (lab == null) {
            lab = new Lab(false);
        }
    }

    /**
     * Lab switch.
     *
     * @param enabled true exposes {@code /lab/**}
     */
    public record Lab(boolean enabled) {
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/SpringTransactionExecutor.java`

`````java
package com.senior.pocketbank.bootstrap;

import java.util.function.Supplier;

import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * {@link TransactionExecutor} for the JDBC adapters, built on Spring's {@link TransactionTemplate}. This class (and
 * nothing in the application core) is where the framework's transaction API is used. The template rolls back on any
 * RuntimeException or Error and rethrows it unchanged, so an injected failure or a unique violation reaches the caller
 * after the rollback and is never swallowed inside the transaction.
 *
 * <p>The read-only template uses REPEATABLE READ, which in PostgreSQL is a snapshot for the whole transaction (a
 * read-only snapshot transaction never fails with a serialization error).
 */
public final class SpringTransactionExecutor implements TransactionExecutor {

    private static final int TIMEOUT_SECONDS = 10;

    private final TransactionTemplate write;
    private final TransactionTemplate read;

    /**
     * Creates the executor.
     *
     * @param transactionManager the JDBC transaction manager bound to the application data source
     */
    public SpringTransactionExecutor(PlatformTransactionManager transactionManager) {
        this.write = new TransactionTemplate(transactionManager);
        this.write.setTimeout(TIMEOUT_SECONDS);
        this.read = new TransactionTemplate(transactionManager);
        this.read.setReadOnly(true);
        this.read.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
        this.read.setTimeout(TIMEOUT_SECONDS);
    }

    @Override
    public <T> T inTransaction(Supplier<T> work) {
        return write.execute(status -> work.get());
    }

    @Override
    public <T> T inReadOnlyTransaction(Supplier<T> work) {
        return read.execute(status -> work.get());
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/StartupChecks.java`

`````java
package com.senior.pocketbank.bootstrap;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Refuses to start with an unsafe or inconsistent configuration: an unknown {@code pocketbank.persistence} value,
 * {@code jdbc} without a configured database password, a non-loopback bind address. Messages name the property and never
 * contain a value that could be a secret. The beans of the composition root are {@code @DependsOn("startupChecks")}, so a
 * bad value is reported here, with a clear message, before a lower-level failure can hide it. The rules are in the static
 * {@link #check} so a plain test can run them without Spring.
 */
@Component
public class StartupChecks implements InitializingBean {

    private static final Set<String> PERSISTENCE_VALUES = Set.of("jdbc", "memory");
    private static final Pattern IPV4_LOOPBACK = Pattern.compile("^127\\.[0-9]{1,3}\\.[0-9]{1,3}\\.[0-9]{1,3}$");
    private static final Set<String> NAMED_LOOPBACK = Set.of("localhost", "::1", "[::1]", "0:0:0:0:0:0:0:1");

    private final PocketBankProperties props;
    private final Environment environment;

    /**
     * Creates the check.
     *
     * @param props       bound {@code pocketbank.*} properties
     * @param environment source of {@code server.address} and the datasource password
     */
    public StartupChecks(PocketBankProperties props, Environment environment) {
        this.props = props;
        this.environment = environment;
    }

    @Override
    public void afterPropertiesSet() {
        check(props.persistence(), environment.getProperty("server.address"),
                environment.getProperty("spring.datasource.password"));
    }

    /**
     * Runs every rule; the first violation throws an {@link IllegalStateException}.
     *
     * @param persistence    the {@code pocketbank.persistence} value
     * @param serverAddress  the {@code server.address} value, null when absent
     * @param dbPassword     the datasource password, null or blank when not configured (never echoed)
     */
    static void check(String persistence, String serverAddress, String dbPassword) {
        require(persistence != null && PERSISTENCE_VALUES.contains(persistence),
                "pocketbank.persistence must be jdbc or memory");
        if ("jdbc".equals(persistence)) {
            require(dbPassword != null && !dbPassword.isBlank(),
                    "pocketbank.persistence=jdbc needs the database password in the environment variable PB_DB_PASSWORD");
        }
        require(isLoopback(serverAddress), "server.address must be a loopback address (127.0.0.1): PocketBank is a local lab");
    }

    /** True for 127.x.x.x, localhost and the IPv6 loopback; a missing address (bind to all interfaces) is refused. */
    static boolean isLoopback(String address) {
        if (address == null) {
            return false;
        }
        String value = address.strip().toLowerCase(Locale.ROOT);
        return NAMED_LOOPBACK.contains(value) || IPV4_LOOPBACK.matcher(value).matches();
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/TransactionExecutor.java`

`````java
package com.senior.pocketbank.bootstrap;

import java.util.function.Supplier;

/**
 * The transaction mechanism, as the composition root sees it. It is NOT a port of the application core (there is no
 * transaction port in {@code application.port.out}): the core is not aware that a transaction exists. The decorators
 * {@link TransactionalTransferUseCase} and {@link TransactionalAuditUseCase} use it to wrap calls on the input ports.
 *
 * <p>Two methods with different names because a transfer must not see other transfers half done and an audit must see a
 * consistent snapshot; the implementations are {@link SpringTransactionExecutor} (JDBC) and
 * {@link MemoryTransactionExecutor} (global lock plus snapshot rollback).
 */
public interface TransactionExecutor {

    /**
     * Runs the work in one read-write transaction: commit when it returns, roll back when it throws.
     *
     * @param work the work
     * @param <T>  its result type
     * @return the result of the work
     */
    <T> T inTransaction(Supplier<T> work);

    /**
     * Runs the work in one read-only transaction that sees a consistent snapshot.
     *
     * @param work the work
     * @param <T>  its result type
     * @return the result of the work
     */
    <T> T inReadOnlyTransaction(Supplier<T> work);
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/TransactionalAuditUseCase.java`

`````java
package com.senior.pocketbank.bootstrap;

import com.senior.pocketbank.application.port.in.AuditUseCase;

/**
 * Decorator on the input port {@link AuditUseCase}: the audit reads several things (accounts, ledger, counts) and must
 * see them from ONE consistent state, so the composition root runs it inside a read-only transaction. Same placement
 * idea as {@link TransactionalTransferUseCase}: the application service itself knows nothing about it.
 */
public final class TransactionalAuditUseCase implements AuditUseCase {

    private final AuditUseCase delegate;
    private final TransactionExecutor executor;

    /**
     * Creates the decorator.
     *
     * @param delegate the plain use case
     * @param executor the transaction mechanism
     */
    public TransactionalAuditUseCase(AuditUseCase delegate, TransactionExecutor executor) {
        this.delegate = delegate;
        this.executor = executor;
    }

    @Override
    public Summary summary() {
        return executor.inReadOnlyTransaction(delegate::summary);
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/TransactionalTransferUseCase.java`

`````java
package com.senior.pocketbank.bootstrap;

import com.senior.pocketbank.application.port.in.TransferMoneyUseCase;
import com.senior.pocketbank.application.port.out.IdempotencyRaceException;

/**
 * Decorator on the input port {@link TransferMoneyUseCase}: runs {@code delegate.transfer(command)} inside one
 * transaction of the {@link TransactionExecutor}. THIS is where the hexagonal variant places the transaction: outside the
 * application core, applied in the composition root ({@link UseCaseConfig}); the web adapter calls the decorated port and
 * cannot tell, and the plain service stays free of transaction code.
 *
 * <p>Idempotency race: when a database adapter reports that a concurrent request stored the same key first
 * ({@link IdempotencyRaceException}), the failed transaction has already been rolled back by the executor; the decorator
 * then runs the use case ONCE more in a new transaction, which finds the stored transfer and answers a replay (or a key
 * reuse). A second race is not retried and propagates.
 */
public final class TransactionalTransferUseCase implements TransferMoneyUseCase {

    private final TransferMoneyUseCase delegate;
    private final TransactionExecutor executor;

    /**
     * Creates the decorator.
     *
     * @param delegate the plain use case
     * @param executor the transaction mechanism
     */
    public TransactionalTransferUseCase(TransferMoneyUseCase delegate, TransactionExecutor executor) {
        this.delegate = delegate;
        this.executor = executor;
    }

    @Override
    public Result transfer(Command command) {
        try {
            return executor.inTransaction(() -> delegate.transfer(command));
        } catch (IdempotencyRaceException race) {
            return executor.inTransaction(() -> delegate.transfer(command));
        }
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/UseCaseConfig.java`

`````java
package com.senior.pocketbank.bootstrap;

import com.senior.pocketbank.adapter.out.fault.LabFaultAdapter;
import com.senior.pocketbank.application.port.in.AuditUseCase;
import com.senior.pocketbank.application.port.in.QueryAccountsUseCase;
import com.senior.pocketbank.application.port.in.QueryTransferUseCase;
import com.senior.pocketbank.application.port.in.TransferMoneyUseCase;
import com.senior.pocketbank.application.port.out.FaultPort;
import com.senior.pocketbank.application.port.out.LedgerPort;
import com.senior.pocketbank.application.port.out.LoadAccountsPort;
import com.senior.pocketbank.application.port.out.SaveAccountsPort;
import com.senior.pocketbank.application.port.out.TransferStorePort;
import com.senior.pocketbank.application.service.AuditService;
import com.senior.pocketbank.application.service.QueryAccountsService;
import com.senior.pocketbank.application.service.QueryTransferService;
import com.senior.pocketbank.application.service.TransferMoneyService;

import java.time.Clock;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;

/**
 * The composition root for the application core: it creates the plain application services (they carry no annotation, so
 * Spring cannot find them by scanning; this class is the only place that knows which class implements which input port)
 * and decides about the transaction. The transfer use case and the audit use case are exposed to the driving adapters
 * only as DECORATED ports: {@code TransactionalTransferUseCase} and {@code TransactionalAuditUseCase} wrap the plain
 * services in a transaction of the {@link TransactionExecutor} chosen by {@link PersistenceConfig}.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(PocketBankProperties.class)
public class UseCaseConfig {

    /**
     * UTC system clock handed to the transfer service.
     *
     * @return the clock
     */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /**
     * The failure-injection adapter (always present, disarmed until the lab arms it).
     *
     * @return the adapter, which implements the {@link FaultPort}
     */
    @Bean
    public LabFaultAdapter labFaultAdapter() {
        return new LabFaultAdapter();
    }

    /**
     * The transfer input port: the plain service inside the transaction decorator.
     *
     * @param accountsIn  account reading port
     * @param accountsOut account writing port
     * @param transfers   transfer store port
     * @param ledger      ledger port
     * @param faults      failure-injection port
     * @param clock       time source
     * @param executor    the transaction mechanism
     * @return the decorated input port
     */
    @Bean
    @DependsOn("startupChecks")
    public TransferMoneyUseCase transferMoneyUseCase(LoadAccountsPort accountsIn, SaveAccountsPort accountsOut,
                                                     TransferStorePort transfers, LedgerPort ledger, FaultPort faults,
                                                     Clock clock, TransactionExecutor executor) {
        TransferMoneyUseCase plain = new TransferMoneyService(accountsIn, accountsOut, transfers, ledger, faults, clock);
        return new TransactionalTransferUseCase(plain, executor);
    }

    /**
     * The account query input port (single statements, no decorator needed).
     *
     * @param accounts account reading port
     * @param ledger   ledger port
     * @return the input port
     */
    @Bean
    @DependsOn("startupChecks")
    public QueryAccountsUseCase queryAccountsUseCase(LoadAccountsPort accounts, LedgerPort ledger) {
        return new QueryAccountsService(accounts, ledger);
    }

    /**
     * The transfer query input port.
     *
     * @param transfers transfer store port
     * @return the input port
     */
    @Bean
    @DependsOn("startupChecks")
    public QueryTransferUseCase queryTransferUseCase(TransferStorePort transfers) {
        return new QueryTransferService(transfers);
    }

    /**
     * The audit input port: the plain service inside the read-only transaction decorator.
     *
     * @param accounts  account reading port
     * @param transfers transfer store port
     * @param ledger    ledger port
     * @param executor  the transaction mechanism
     * @return the decorated input port
     */
    @Bean
    @DependsOn("startupChecks")
    public AuditUseCase auditUseCase(LoadAccountsPort accounts, TransferStorePort transfers, LedgerPort ledger,
                                     TransactionExecutor executor) {
        return new TransactionalAuditUseCase(new AuditService(accounts, transfers, ledger), executor);
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/WebConfig.java`

`````java
package com.senior.pocketbank.bootstrap;

import com.senior.pocketbank.adapter.in.web.StrictJsonMapper;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import tools.jackson.databind.json.JsonMapper;

/**
 * Composition-root wiring for the driving web adapter: the single strict mapper. Because this bean exists, Boot's own
 * mapper auto-configuration backs off, so the response field order and the strict reading do not depend on a framework
 * default.
 */
@Configuration(proxyBeanMethods = false)
public class WebConfig {

    /**
     * The strict web mapper.
     *
     * @return the mapper built by {@link StrictJsonMapper}
     */
    @Bean
    public JsonMapper pocketBankJsonMapper() {
        return StrictJsonMapper.create();
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/domain/Account.java`

`````java
package com.senior.pocketbank.domain;

/**
 * Domain entity: one bank account. Money is a bare {@code long} of minor units (1 INR = 100 units), never a double.
 * The record is immutable; a balance change produces a new value through {@link #withBalance(long)}, and the rules that
 * decide whether a change is allowed live in {@link TransferPolicy}.
 *
 * @param id           account id, matches {@code ^[A-Za-z0-9-]{1,32}$}
 * @param holder       holder name (fictional)
 * @param balanceMinor current balance in minor units, never negative
 * @param openingMinor balance at the start; the audit checks {@code opening + credits - debits == balance}
 */
public record Account(String id, String holder, long balanceMinor, long openingMinor) {

    /**
     * Returns a copy with another balance.
     *
     * @param newBalanceMinor the new balance in minor units
     * @return the changed copy
     */
    public Account withBalance(long newBalanceMinor) {
        return new Account(id, holder, newBalanceMinor, openingMinor);
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/domain/DomainException.java`

`````java
package com.senior.pocketbank.domain;

/**
 * Root of the business-rule failures of the domain. The hierarchy is sealed and lives in one file so that the driving
 * adapter can map it exhaustively; the domain itself knows nothing about HTTP: status codes and error codes belong to
 * {@code adapter.in.web.ApiExceptionHandler}. Each message is defined here once (no user input is echoed back).
 */
public abstract sealed class DomainException extends RuntimeException {

    private DomainException(String message) {
        super(message);
    }

    /** The Idempotency-Key header was not sent. */
    public static final class IdempotencyKeyRequired extends DomainException {
        /** Creates the failure. */
        public IdempotencyKeyRequired() {
            super("the Idempotency-Key header is required");
        }
    }

    /** The Idempotency-Key does not match {@code ^[A-Za-z0-9._-]{8,64}$}. */
    public static final class InvalidIdempotencyKey extends DomainException {
        /** Creates the failure. */
        public InvalidIdempotencyKey() {
            super("the Idempotency-Key must be 8 to 64 characters of letters, digits, dot, underscore or hyphen");
        }
    }

    /** The amount is outside 1..100000000 minor units. */
    public static final class InvalidAmount extends DomainException {
        /** Creates the failure. */
        public InvalidAmount() {
            super("amountMinor must be between 1 and 100000000");
        }
    }

    /** Source and target account are the same. */
    public static final class SameAccount extends DomainException {
        /** Creates the failure. */
        public SameAccount() {
            super("fromAccount and toAccount must differ");
        }
    }

    /** An account id does not match {@code ^[A-Za-z0-9-]{1,32}$} (read endpoints only). */
    public static final class InvalidAccountId extends DomainException {
        /** Creates the failure. */
        public InvalidAccountId() {
            super("the account id must be 1 to 32 letters, digits or hyphens");
        }
    }

    /** No account with the requested id. */
    public static final class AccountNotFound extends DomainException {
        /** Creates the failure. */
        public AccountNotFound() {
            super("account not found");
        }
    }

    /** No transfer with the requested id. */
    public static final class TransferNotFound extends DomainException {
        /** Creates the failure. */
        public TransferNotFound() {
            super("transfer not found");
        }
    }

    /** The source account balance is below the amount. */
    public static final class InsufficientFunds extends DomainException {
        /** Creates the failure. */
        public InsufficientFunds() {
            super("the source account balance is below the amount");
        }
    }

    /** The idempotency key was already used for a different request. */
    public static final class IdempotencyKeyReused extends DomainException {
        /** Creates the failure. */
        public IdempotencyKeyReused() {
            super("the Idempotency-Key was already used for a different request");
        }
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/domain/Fixture.java`

`````java
package com.senior.pocketbank.domain;

import java.util.List;

/**
 * Domain knowledge of the fictional starting position: Asha Rao (ACC-A) and Bala Iyer (ACC-B) hold INR 1,000.00 each.
 * Both persistence adapters build their fixture from this one list, so a swap of the adapter cannot change the data.
 */
public final class Fixture {

    /** Opening balance of every fixture account: INR 1,000.00 in minor units. */
    public static final long OPENING_MINOR = 100_000L;

    private Fixture() {
    }

    /**
     * The fixture accounts, ordered by id.
     *
     * @return a new immutable list of the two accounts
     */
    public static List<Account> accounts() {
        return List.of(
                new Account("ACC-A", "Asha Rao", OPENING_MINOR, OPENING_MINOR),
                new Account("ACC-B", "Bala Iyer", OPENING_MINOR, OPENING_MINOR));
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/domain/InjectedFailureException.java`

`````java
package com.senior.pocketbank.domain;

/**
 * The failure thrown at an injected failure point (lab mode). It is deliberately NOT a {@link DomainException}: it is not
 * a business rule but a simulated crash in the middle of a transfer, and the whole unit of work must roll back when it
 * propagates. The web adapter answers it with 500 {@code transfer_failed} and never shows its text.
 */
public final class InjectedFailureException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the failure.
     *
     * @param pointName name of the failure point that fired
     */
    public InjectedFailureException(String pointName) {
        super("injected failure at " + pointName);
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/domain/LedgerEntry.java`

`````java
package com.senior.pocketbank.domain;

/**
 * Domain entity: one line of the ledger (double entry: every transfer writes one DEBIT and one CREDIT).
 *
 * @param transferId        the transfer that caused the line
 * @param accountId         the account the line belongs to
 * @param direction         DEBIT (money left the account) or CREDIT (money arrived)
 * @param amountMinor       amount in minor units, always positive
 * @param balanceAfterMinor the account balance right after the line
 */
public record LedgerEntry(String transferId, String accountId, Direction direction, long amountMinor,
                          long balanceAfterMinor) {

    /** Side of a ledger line. */
    public enum Direction {
        /** Money left the account. */
        DEBIT,
        /** Money arrived in the account. */
        CREDIT
    }

    /**
     * The DEBIT line for an account that has just been debited.
     *
     * @param transferId  the transfer id
     * @param debited     the account AFTER the debit
     * @param amountMinor the debited amount
     * @return the ledger line
     */
    public static LedgerEntry debit(String transferId, Account debited, long amountMinor) {
        return new LedgerEntry(transferId, debited.id(), Direction.DEBIT, amountMinor, debited.balanceMinor());
    }

    /**
     * The CREDIT line for an account that has just been credited.
     *
     * @param transferId  the transfer id
     * @param credited    the account AFTER the credit
     * @param amountMinor the credited amount
     * @return the ledger line
     */
    public static LedgerEntry credit(String transferId, Account credited, long amountMinor) {
        return new LedgerEntry(transferId, credited.id(), Direction.CREDIT, amountMinor, credited.balanceMinor());
    }
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/domain/Transfer.java`

`````java
package com.senior.pocketbank.domain;

import java.time.Instant;

/**
 * Domain entity: a completed transfer. It also remembers the idempotency key and the fingerprint of the request that
 * created it, so a repeated request can be recognised as a replay (same fingerprint) or as a reuse of the key (another
 * fingerprint).
 *
 * @param id               transfer id, {@code TRF-} plus six digits
 * @param idempotencyKey   the client key that created the transfer
 * @param requestHash      SHA-256 of {@code from|to|amount} (see {@link TransferPolicy#requestHash})
 * @param fromAccount      debited account id
 * @param toAccount        credited account id
 * @param amountMinor      amount in minor units
 * @param fromBalanceMinor balance of the debited account after the transfer
 * @param toBalanceMinor   balance of the credited account after the transfer
 * @param createdAt        creation time, truncated to seconds
 */
public record Transfer(String id, String idempotencyKey, String requestHash, String fromAccount, String toAccount,
                       long amountMinor, long fromBalanceMinor, long toBalanceMinor, Instant createdAt) {
}
`````

## `variants/hexagonal/src/main/java/com/senior/pocketbank/domain/TransferPolicy.java`

`````java
package com.senior.pocketbank.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.regex.Pattern;

/**
 * Domain policy: the static, side-effect-free rules of a transfer (amount range, distinct accounts, funds, the debit and
 * the credit, identifier formats and the request fingerprint). Static methods on purpose: the rules need no state and no
 * collaborator, so the plain tests call them directly. The application service decides WHEN a rule runs (the order of
 * checks of the HTTP contract); this class decides WHAT the rule is.
 */
public final class TransferPolicy {

    /** Smallest valid amount in minor units. */
    public static final long MIN_AMOUNT_MINOR = 1L;
    /** Largest valid amount in minor units (INR 1,000,000.00). */
    public static final long MAX_AMOUNT_MINOR = 100_000_000L;
    /** The only currency. */
    public static final String CURRENCY = "INR";

    private static final Pattern ACCOUNT_ID = Pattern.compile("[A-Za-z0-9-]{1,32}");
    private static final Pattern TRANSFER_ID = Pattern.compile("TRF-[0-9]{6}");
    private static final Pattern IDEMPOTENCY_KEY = Pattern.compile("[A-Za-z0-9._-]{8,64}");

    private TransferPolicy() {
    }

    /**
     * Tells whether an account id has the valid format.
     *
     * @param id the candidate, may be null
     * @return true for {@code ^[A-Za-z0-9-]{1,32}$}
     */
    public static boolean isValidAccountId(String id) {
        return id != null && ACCOUNT_ID.matcher(id).matches();
    }

    /**
     * Tells whether a transfer id has the valid format.
     *
     * @param id the candidate, may be null
     * @return true for {@code ^TRF-[0-9]{6}$}
     */
    public static boolean isValidTransferId(String id) {
        return id != null && TRANSFER_ID.matcher(id).matches();
    }

    /**
     * Formats the n-th transfer id.
     *
     * @param sequence the sequence number, from 1
     * @return {@code TRF-} plus the number padded to six digits
     */
    public static String formatTransferId(long sequence) {
        return String.format("TRF-%06d", sequence);
    }

    /**
     * Requires an account id of valid format.
     *
     * @param id the candidate
     * @throws DomainException.InvalidAccountId when the format is wrong
     */
    public static void requireValidAccountId(String id) {
        if (!isValidAccountId(id)) {
            throw new DomainException.InvalidAccountId();
        }
    }

    /**
     * Requires a present and well-formed idempotency key.
     *
     * @param key the header value, null when the header is missing
     * @throws DomainException.IdempotencyKeyRequired  when the key is null
     * @throws DomainException.InvalidIdempotencyKey   when the key is malformed
     */
    public static void requireIdempotencyKey(String key) {
        if (key == null) {
            throw new DomainException.IdempotencyKeyRequired();
        }
        if (!IDEMPOTENCY_KEY.matcher(key).matches()) {
            throw new DomainException.InvalidIdempotencyKey();
        }
    }

    /**
     * Requires an amount in the valid range.
     *
     * @param amountMinor the amount
     * @throws DomainException.InvalidAmount when it is below 1 or above 100000000
     */
    public static void requireAmountInRange(long amountMinor) {
        if (amountMinor < MIN_AMOUNT_MINOR || amountMinor > MAX_AMOUNT_MINOR) {
            throw new DomainException.InvalidAmount();
        }
    }

    /**
     * Requires two different accounts.
     *
     * @param from source account id
     * @param to   target account id
     * @throws DomainException.SameAccount when both ids are equal
     */
    public static void requireDistinctAccounts(String from, String to) {
        if (from.equals(to)) {
            throw new DomainException.SameAccount();
        }
    }

    /**
     * Requires that the source account can pay; a transfer of EXACTLY the balance is allowed.
     *
     * @param from        the source account
     * @param amountMinor the amount
     * @throws DomainException.InsufficientFunds when the balance is below the amount
     */
    public static void requireFunds(Account from, long amountMinor) {
        if (from.balanceMinor() < amountMinor) {
            throw new DomainException.InsufficientFunds();
        }
    }

    /**
     * Produces the source account after the debit.
     *
     * @param from        the source account (funds already checked)
     * @param amountMinor the amount
     * @return the debited copy
     */
    public static Account debit(Account from, long amountMinor) {
        return from.withBalance(Math.subtractExact(from.balanceMinor(), amountMinor));
    }

    /**
     * Produces the target account after the credit.
     *
     * @param to          the target account
     * @param amountMinor the amount
     * @return the credited copy
     */
    public static Account credit(Account to, long amountMinor) {
        return to.withBalance(Math.addExact(to.balanceMinor(), amountMinor));
    }

    /**
     * The fingerprint of a request: lower-case hex SHA-256 of {@code from|to|amount}. Two requests with the same meaning
     * have the same fingerprint whatever the JSON text looked like.
     *
     * @param from        source account id
     * @param to          target account id
     * @param amountMinor amount
     * @return 64 hex characters
     */
    public static String requestHash(String from, String to, long amountMinor) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest((from + "|" + to + "|" + amountMinor).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is required by the Java platform", e);
        }
    }
}
`````

## `variants/hexagonal/src/main/resources/application.properties`

`````properties
# PocketBank Architecture Lab, variant HEXAGONAL (Week 06). GENERATED / NOT EXECUTED: no value here was verified by running it.
# Every ${...} placeholder only reads the environment or a property and has a harmless default; no secret is stored in this file.
# The database password is generated per run (.run/db-password) and passed ONLY through the environment variable PB_DB_PASSWORD.

# ---- HTTP server ----
# Loopback only: a local lab (StartupChecks refuse any other address).
server.address=127.0.0.1
server.port=20603

spring.main.banner-mode=off
# The web adapter answers every error in the contract body; Boot's problem details and static resources stay off.
spring.mvc.problemdetails.enabled=false
spring.web.resources.add-mappings=false

# ---- Actuator: health only, independent of the database ----
management.endpoints.web.exposure.include=health
management.endpoint.health.show-details=never
management.health.db.enabled=false

# ---- PocketBank ----
# persistence: memory | jdbc (anything else is refused at startup). Swapping changes only the adapters wired in the
# composition root (bootstrap.PersistenceConfig), never the application core.
pocketbank.persistence=memory
# true exposes /lab/** (loopback only, no token). false: every method on /lab/** answers 404 not_found.
pocketbank.lab.enabled=false

# ---- DataSource (used only when pocketbank.persistence=jdbc; Hikari connects lazily, so memory mode never connects) ----
spring.datasource.url=${pocketbank.db.url:jdbc:postgresql://127.0.0.1:20605/pocketbank?currentSchema=pb_hexagonal}
spring.datasource.username=${pocketbank.db.user:pocketbank_app}
spring.datasource.password=${PB_DB_PASSWORD:}
# The schema is applied by the variant's own SchemaInitializer, not by Boot.
spring.sql.init.mode=never
`````

## `variants/hexagonal/src/main/resources/db/schema.sql`

`````sql
-- PocketBank hexagonal variant: schema. GENERATED / NOT EXECUTED.
-- Applied at every start by SchemaInitializer (only when pocketbank.persistence=jdbc), statement by statement, so every
-- statement is idempotent. The target schema (pb_hexagonal) is chosen by the JDBC URL parameter currentSchema; the schema
-- and the pocketbank_app role are created by db/init/10-roles-and-schemas.sh of the week.
-- Money is simulated: bigint minor units of INR, never floating point.
-- Keep this file free of dollar quoting and of semicolons inside strings: the initializer cuts at every semicolon.

CREATE TABLE IF NOT EXISTS accounts (
    id            text   PRIMARY KEY CHECK (id ~ '^[A-Za-z0-9-]{1,32}$'),
    holder        text   NOT NULL,
    balance_minor bigint NOT NULL CHECK (balance_minor >= 0),
    opening_minor bigint NOT NULL CHECK (opening_minor >= 0)
);

-- The UNIQUE constraint on idempotency_key is the final arbiter of two concurrent requests with the same key.
CREATE TABLE IF NOT EXISTS transfers (
    id                 text        PRIMARY KEY,
    idempotency_key    text        NOT NULL UNIQUE,
    request_hash       text        NOT NULL,
    from_account       text        NOT NULL REFERENCES accounts (id),
    to_account         text        NOT NULL REFERENCES accounts (id),
    amount_minor       bigint      NOT NULL CHECK (amount_minor > 0),
    from_balance_minor bigint      NOT NULL,
    to_balance_minor   bigint      NOT NULL,
    created_at         timestamptz NOT NULL,
    CHECK (from_account <> to_account)
);

CREATE TABLE IF NOT EXISTS ledger_entries (
    id                  bigserial PRIMARY KEY,
    transfer_id         text      NOT NULL REFERENCES transfers (id),
    account_id          text      NOT NULL REFERENCES accounts (id),
    direction           text      NOT NULL CHECK (direction IN ('DEBIT', 'CREDIT')),
    amount_minor        bigint    NOT NULL CHECK (amount_minor > 0),
    balance_after_minor bigint    NOT NULL CHECK (balance_after_minor >= 0),
    UNIQUE (transfer_id, direction)
);

CREATE SEQUENCE IF NOT EXISTS transfer_seq;
`````

## `variants/layered/src/main/java/com/senior/pocketbank/PocketBankApplication.java`

`````java
package com.senior.pocketbank;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * PocketBank Architecture Lab, variant LAYERED (Week 06): classic n-tier, web calls service calls repository, the
 * transaction is declarative ({@code @Transactional} on the service layer). HTTP on 127.0.0.1:20601, PostgreSQL only.
 *
 * <p>Architectural role: application entry point and the only class in the root package. Component scanning from here
 * finds the four layer packages {@code web}, {@code service}, {@code repository} and {@code config}; {@code model}
 * holds passive data and exceptions. GENERATED / NOT EXECUTED.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class PocketBankApplication {

    /**
     * Starts the application.
     *
     * @param args command line arguments (properties such as {@code --pocketbank.lab.enabled=true})
     */
    public static void main(String[] args) {
        SpringApplication.run(PocketBankApplication.class, args);
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/config/AppConfig.java`

`````java
package com.senior.pocketbank.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Shared infrastructure beans (architectural role: wiring in the config package). The layers are wired by component
 * scanning; only the clock and the single strict JSON mapper need an explicit definition.
 */
@Configuration(proxyBeanMethods = false)
public class AppConfig {

    /** UTC system clock handed to the transfer service. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /**
     * The single web-layer mapper. Because this bean exists, Boot's own mapper auto-configuration backs off.
     *
     * @return the strict mapper, see {@link #newStrictMapper()}
     */
    @Bean
    public JsonMapper pocketBankJsonMapper() {
        return newStrictMapper();
    }

    /**
     * Builds the strict mapper (Jackson 3 mappers are immutable and thread safe):
     * <ul>
     *   <li>duplicate properties are a syntax error and trailing tokens are refused (strict request reading);</li>
     *   <li>unknown properties are refused when binding;</li>
     *   <li>alphabetical property sorting is OFF, so response fields keep the record component order that the contract
     *       fixes (Jackson 3 sorts alphabetically by default);</li>
     *   <li>timestamps are Strings in every response record, so no time module is needed.</li>
     * </ul>
     *
     * @return a new mapper (a static factory so that plain tests can build the same mapper without Spring)
     */
    public static JsonMapper newStrictMapper() {
        return JsonMapper.builder()
                .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
                .build();
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/config/LabFaultPoint.java`

`````java
package com.senior.pocketbank.config;

import org.springframework.stereotype.Component;

import com.senior.pocketbank.model.InjectedFailureException;
import com.senior.pocketbank.service.FailurePoint;
import com.senior.pocketbank.service.FaultPoint;

/**
 * The lab implementation of the failure seam (architectural role: outer-layer bean implementing the service layer's
 * {@link FaultPoint}; ADR-011). It always exists, so the transfer service has a collaborator in every run; while the lab
 * is disabled nobody can arm it and {@link #reach} never throws. The armed point is one volatile field: it is set by the
 * lab controller and read by transfer threads.
 */
@Component
public class LabFaultPoint implements FaultPoint {

    private volatile FailurePoint failureAt = FailurePoint.NONE;

    /**
     * Arms a failure point ({@link FailurePoint#NONE} disarms).
     *
     * @param point the point where every following transfer fails
     */
    public void setFailureAt(FailurePoint point) {
        this.failureAt = point;
    }

    /** The armed point, {@link FailurePoint#NONE} when none is armed. */
    public FailurePoint failureAt() {
        return failureAt;
    }

    @Override
    public void reach(FailurePoint point) {
        if (point != FailurePoint.NONE && point == failureAt) {
            throw new InjectedFailureException(point.name());
        }
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/config/PocketBankProperties.java`

`````java
package com.senior.pocketbank.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed view of the {@code pocketbank.*} properties (architectural role: configuration of the config package). Defaults
 * live here for the case that a property is absent (the compact constructor), and in {@code application.properties}.
 * The cross-field rules (the layered variant supports only jdbc, the password must not be blank, loopback only) are
 * enforced by the service layer's {@code StartupChecks}, which reads the raw properties. Registered by
 * {@code @ConfigurationPropertiesScan} on the application class.
 *
 * @param persistence {@code jdbc} (the only value the layered variant accepts) or {@code memory} (refused at startup)
 * @param lab         lab switch
 */
@ConfigurationProperties("pocketbank")
public record PocketBankProperties(String persistence, Lab lab) {

    /** Default persistence of this variant. */
    public static final String DEFAULT_PERSISTENCE = "jdbc";

    /** Applies the defaults for absent properties. */
    public PocketBankProperties {
        if (persistence == null) {
            persistence = DEFAULT_PERSISTENCE;
        }
        if (lab == null) {
            lab = new Lab(false);
        }
    }

    /**
     * Lab switch.
     *
     * @param enabled true exposes {@code /lab/**} (default false)
     */
    public record Lab(boolean enabled) {
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/model/Account.java`

`````java
package com.senior.pocketbank.model;

/**
 * Anemic account entity (architectural role: passive data of the model package; the rules live in the service layer).
 *
 * @param id           account id, matches {@link Ids#isAccountId(String)}
 * @param holder       account holder name (fictional)
 * @param balanceMinor current balance in minor units (1 INR = 100 minor units), never negative
 * @param openingMinor opening balance in minor units, used by the audit
 */
public record Account(String id, String holder, long balanceMinor, long openingMinor) {
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/model/AccountNotFoundException.java`

`````java
package com.senior.pocketbank.model;

/** The account does not exist (or its id is ill-formed); maps to 404 {@code account_not_found}. */
public class AccountNotFoundException extends PocketBankException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception; the id is deliberately not echoed. */
    public AccountNotFoundException() {
        super("the account does not exist");
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/model/AuditSummary.java`

`````java
package com.senior.pocketbank.model;

/**
 * Result of the audit (architectural role: passive read model).
 *
 * @param accounts          number of accounts
 * @param totalMinor        sum of all balances
 * @param openingTotalMinor sum of all opening balances
 * @param balanced          total equals opening total, the ledger holds exactly two lines per transfer, and for every
 *                          account opening + credits - debits equals its balance
 * @param transfers         number of stored transfers
 * @param ledgerEntries     number of ledger lines
 */
public record AuditSummary(int accounts, long totalMinor, long openingTotalMinor, boolean balanced, long transfers,
                           long ledgerEntries) {
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/model/Direction.java`

`````java
package com.senior.pocketbank.model;

/** Side of a ledger entry (architectural role: passive value of the model package). */
public enum Direction {
    /** Money leaves the account. */
    DEBIT,
    /** Money arrives in the account. */
    CREDIT
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/model/IdempotencyKeyReusedException.java`

`````java
package com.senior.pocketbank.model;

/** The idempotency key was already used for a DIFFERENT request; maps to 422 {@code idempotency_key_reused}. */
public class IdempotencyKeyReusedException extends PocketBankException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception. */
    public IdempotencyKeyReusedException() {
        super("the Idempotency-Key was already used for a different request");
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/model/IdempotencyRaceException.java`

`````java
package com.senior.pocketbank.model;

/**
 * Raised by the repository when the unique constraint on {@code transfers.idempotency_key} rejects an insert: another
 * request with the same key committed first. The failed transaction is aborted, so the answer (a replay or a reuse
 * error) must be produced AFTER it, by a new transaction started from outside the {@code @Transactional} proxy: the
 * web layer's TransferController does that. It is never shown to a client.
 */
public class IdempotencyRaceException extends PocketBankException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param cause the translated unique violation
     */
    public IdempotencyRaceException(Throwable cause) {
        super("a concurrent request used the same Idempotency-Key", cause);
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/model/Ids.java`

`````java
package com.senior.pocketbank.model;

import java.util.regex.Pattern;

/**
 * The id formats of the contract (architectural role: passive helper of the model package, free of any framework).
 * Every check uses {@code matches()}, so the anchors in the patterns are belt and braces and a trailing newline can
 * never slip through.
 */
public final class Ids {

    private static final Pattern ACCOUNT = Pattern.compile("^[A-Za-z0-9-]{1,32}$");
    private static final Pattern TRANSFER = Pattern.compile("^TRF-[0-9]{6}$");
    private static final Pattern IDEMPOTENCY_KEY = Pattern.compile("^[A-Za-z0-9._-]{8,64}$");

    private Ids() {
    }

    /** True when the text is a well-formed account id. */
    public static boolean isAccountId(String text) {
        return text != null && ACCOUNT.matcher(text).matches();
    }

    /** True when the text is a well-formed transfer id. */
    public static boolean isTransferId(String text) {
        return text != null && TRANSFER.matcher(text).matches();
    }

    /** True when the text is a well-formed idempotency key. */
    public static boolean isIdempotencyKey(String text) {
        return text != null && IDEMPOTENCY_KEY.matcher(text).matches();
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/model/InjectedFailureException.java`

`````java
package com.senior.pocketbank.model;

/**
 * The failure thrown by the lab's fault point (the layered variant's own RuntimeException subclass for injected
 * failures). It leaves the {@code @Transactional} service method, so the JDBC transaction rolls back; the web layer maps
 * it to 500 {@code transfer_failed} without showing the class or the point.
 */
public class InjectedFailureException extends TransferFailedException {

    private static final long serialVersionUID = 1L;

    private final String point;

    /**
     * Creates the exception.
     *
     * @param point the name of the failure point that fired (for logs only)
     */
    public InjectedFailureException(String point) {
        super();
        this.point = point;
    }

    /** The name of the failure point that fired, for logs only. */
    public String point() {
        return point;
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/model/InsufficientFundsException.java`

`````java
package com.senior.pocketbank.model;

/** The source account holds less than the amount; maps to 422 {@code insufficient_funds}. */
public class InsufficientFundsException extends PocketBankException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception. */
    public InsufficientFundsException() {
        super("the source account has insufficient funds");
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/model/InvalidAmountException.java`

`````java
package com.senior.pocketbank.model;

/** The amount is outside the allowed range; maps to 422 {@code invalid_amount}. */
public class InvalidAmountException extends PocketBankException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param minMinor smallest allowed amount in minor units
     * @param maxMinor largest allowed amount in minor units
     */
    public InvalidAmountException(long minMinor, long maxMinor) {
        super("amountMinor must be between " + minMinor + " and " + maxMinor);
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/model/LedgerEntry.java`

`````java
package com.senior.pocketbank.model;

/**
 * One line of an account's ledger (architectural role: anemic entity).
 *
 * @param transferId        the transfer that wrote the line
 * @param direction         DEBIT or CREDIT
 * @param amountMinor       amount in minor units, always positive
 * @param balanceAfterMinor the account balance right after the line
 */
public record LedgerEntry(String transferId, Direction direction, long amountMinor, long balanceAfterMinor) {
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/model/LedgerTotals.java`

`````java
package com.senior.pocketbank.model;

/**
 * Sum of the credits and debits of one account, read by the audit (architectural role: passive read model).
 *
 * @param accountId    the account
 * @param creditsMinor sum of its CREDIT lines
 * @param debitsMinor  sum of its DEBIT lines
 */
public record LedgerTotals(String accountId, long creditsMinor, long debitsMinor) {
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/model/PocketBankException.java`

`````java
package com.senior.pocketbank.model;

/**
 * Base of the business exceptions (architectural role: passive exception type of the model package; it knows nothing
 * about HTTP, the web layer's ApiExceptionHandler decides statuses and codes). All are unchecked, so a
 * {@code @Transactional} service method rolls back when one of them leaves it.
 */
public abstract class PocketBankException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message the client-safe text (never an exception class, a stack, an SQL text or a secret)
     */
    protected PocketBankException(String message) {
        super(message);
    }

    /**
     * Creates the exception with an internal cause that is logged but never shown to a client.
     *
     * @param message the client-safe text
     * @param cause   the internal cause
     */
    protected PocketBankException(String message, Throwable cause) {
        super(message, cause);
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/model/SameAccountException.java`

`````java
package com.senior.pocketbank.model;

/** Source and destination are the same account; maps to 422 {@code same_account}. */
public class SameAccountException extends PocketBankException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception. */
    public SameAccountException() {
        super("fromAccount and toAccount must be different accounts");
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/model/TransferCommand.java`

`````java
package com.senior.pocketbank.model;

/**
 * The validated-by-shape input of a transfer (architectural role: data carried from the web layer to the service layer).
 *
 * @param idempotencyKey a key that already matches {@link Ids#isIdempotencyKey(String)}
 * @param fromAccount    debited account id (any text; the service answers 404 for an unknown or ill-formed id)
 * @param toAccount      credited account id
 * @param amountMinor    amount in minor units (the service checks the range)
 */
public record TransferCommand(String idempotencyKey, String fromAccount, String toAccount, long amountMinor) {
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/model/TransferFailedException.java`

`````java
package com.senior.pocketbank.model;

/**
 * A transfer failed unexpectedly after a full rollback; maps to 500 {@code transfer_failed}. The internal cause (if any)
 * is logged by the web layer and never shown to a client.
 */
public class TransferFailedException extends PocketBankException {

    private static final long serialVersionUID = 1L;

    /** The only client-visible text of every transfer failure (one place for the message). */
    public static final String MESSAGE = "the transfer could not be completed; nothing was changed";

    /** Creates the exception without a cause. */
    public TransferFailedException() {
        super(MESSAGE);
    }

    /**
     * Creates the exception around an unexpected internal failure.
     *
     * @param cause the internal cause
     */
    public TransferFailedException(Throwable cause) {
        super(MESSAGE, cause);
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/model/TransferNotFoundException.java`

`````java
package com.senior.pocketbank.model;

/** The transfer does not exist (or its id is ill-formed); maps to 404 {@code transfer_not_found}. */
public class TransferNotFoundException extends PocketBankException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception; the id is deliberately not echoed. */
    public TransferNotFoundException() {
        super("the transfer does not exist");
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/model/TransferRecord.java`

`````java
package com.senior.pocketbank.model;

import java.time.Instant;

/**
 * A stored, completed transfer (architectural role: anemic entity). It carries the idempotency key and the request
 * hash so that a replay can be answered from this one row, and the two balances after the transfer so that the stored
 * body can be rebuilt exactly.
 *
 * @param id                 transfer id, {@code TRF-} plus six digits
 * @param idempotencyKey     the client's key
 * @param requestHash        SHA-256 of {@code from|to|amount} (see the service's IdempotencyHasher)
 * @param fromAccount        debited account
 * @param toAccount          credited account
 * @param amountMinor        amount in minor units
 * @param fromBalanceMinor   balance of the debited account after the transfer
 * @param toBalanceMinor     balance of the credited account after the transfer
 * @param createdAt          creation time, truncated to seconds
 */
public record TransferRecord(String id, String idempotencyKey, String requestHash, String fromAccount, String toAccount,
                             long amountMinor, long fromBalanceMinor, long toBalanceMinor, Instant createdAt) {
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/model/TransferResult.java`

`````java
package com.senior.pocketbank.model;

/**
 * Outcome of a transfer request (architectural role: data returned from the service layer to the web layer).
 *
 * @param transfer the stored transfer
 * @param replayed true when the key was already used for the same request and nothing was executed this time
 */
public record TransferResult(TransferRecord transfer, boolean replayed) {
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/repository/AccountRepository.java`

`````java
package com.senior.pocketbank.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.senior.pocketbank.model.Account;

/**
 * Accounts table access (architectural role: CONCRETE repository class of the data layer, no interface: the service
 * layer depends on this class directly, which is the layered style's honest cost). Plain SQL through {@link JdbcClient};
 * it joins whatever transaction the service layer opened (declarative {@code @Transactional}) and starts none itself.
 *
 * <p>Account ids are ordered with {@code COLLATE "C"} wherever the database sorts them, so the order is the byte order
 * of the ASCII ids, the same for every session: two transactions must agree on which row comes first, otherwise the
 * ascending-id lock rule would not prevent a deadlock.
 */
@Repository
public class AccountRepository {

    /** Opening and starting balance of both fixture accounts: INR 1,000.00. */
    public static final long FIXTURE_BALANCE_MINOR = 100_000L;

    private static final String SELECT_ALL = """
            SELECT id, holder, balance_minor, opening_minor
              FROM accounts
             ORDER BY id COLLATE "C"
            """;

    private static final String SELECT_BY_ID = """
            SELECT id, holder, balance_minor, opening_minor
              FROM accounts
             WHERE id = :id
            """;

    /** Both rows in ONE ordered statement: the row locks are taken in ascending id order whatever the argument order. */
    private static final String LOCK_BOTH = """
            SELECT id, holder, balance_minor, opening_minor
              FROM accounts
             WHERE id IN (:a, :b)
             ORDER BY id COLLATE "C"
               FOR UPDATE
            """;

    private static final String UPDATE_BALANCE = "UPDATE accounts SET balance_minor = :balance WHERE id = :id";

    private static final String SEED = """
            INSERT INTO accounts (id, holder, balance_minor, opening_minor)
            VALUES (:id, :holder, :balance, :balance)
            ON CONFLICT (id) DO NOTHING
            """;

    private static final String RESET = """
            INSERT INTO accounts (id, holder, balance_minor, opening_minor)
            VALUES (:id, :holder, :balance, :balance)
            ON CONFLICT (id) DO UPDATE
               SET holder = EXCLUDED.holder, balance_minor = EXCLUDED.balance_minor,
                   opening_minor = EXCLUDED.opening_minor
            """;

    private static final String COUNT = "SELECT count(*) FROM accounts";

    /** The two fixture accounts (fictional data). */
    private static final List<String[]> FIXTURE = List.of(
            new String[] {"ACC-A", "Asha Rao"},
            new String[] {"ACC-B", "Bala Iyer"});

    private final JdbcClient jdbc;

    /**
     * Creates the repository.
     *
     * @param jdbc the JDBC client over the application's data source
     */
    public AccountRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** All accounts ordered by id. */
    public List<Account> findAll() {
        return jdbc.sql(SELECT_ALL).query((rs, n) -> new Account(
                rs.getString("id"), rs.getString("holder"), rs.getLong("balance_minor"), rs.getLong("opening_minor")))
                .list();
    }

    /** One account without locking it. */
    public Optional<Account> findById(String id) {
        return jdbc.sql(SELECT_BY_ID).param("id", id).query((rs, n) -> new Account(
                rs.getString("id"), rs.getString("holder"), rs.getLong("balance_minor"), rs.getLong("opening_minor")))
                .optional();
    }

    /**
     * Locks the two accounts with {@code SELECT ... FOR UPDATE} in ASCENDING id order and returns the rows in that order.
     * Missing accounts are simply absent from the result. Must run inside the service layer's transaction, otherwise the
     * locks end with the statement.
     *
     * @param a one account id
     * @param b the other account id
     * @return the existing accounts of the two ids, ascending by id
     */
    public List<Account> lockForUpdate(String a, String b) {
        return jdbc.sql(LOCK_BOTH).param("a", a).param("b", b).query((rs, n) -> new Account(
                rs.getString("id"), rs.getString("holder"), rs.getLong("balance_minor"), rs.getLong("opening_minor")))
                .list();
    }

    /**
     * Writes the new balance of a locked account.
     *
     * @param id      the account
     * @param balance the new balance in minor units (the table refuses a negative value)
     */
    public void updateBalance(String id, long balance) {
        int rows = jdbc.sql(UPDATE_BALANCE).param("balance", balance).param("id", id).update();
        if (rows != 1) {
            throw new IllegalStateException("balance update touched " + rows + " rows");
        }
    }

    /** Number of accounts. */
    public long count() {
        Long count = jdbc.sql(COUNT).query(Long.class).single();
        return count == null ? 0L : count;
    }

    /** Inserts the two fixture accounts when they are missing (startup); existing rows and their balances are kept. */
    public void seedFixtureIfAbsent() {
        for (String[] account : FIXTURE) {
            jdbc.sql(SEED).param("id", account[0]).param("holder", account[1]).param("balance", FIXTURE_BALANCE_MINOR).update();
        }
    }

    /**
     * Restores both fixture accounts to their opening state (lab reset).
     *
     * @return the number of accounts after the reset
     */
    public int resetFixture() {
        for (String[] account : FIXTURE) {
            jdbc.sql(RESET).param("id", account[0]).param("holder", account[1]).param("balance", FIXTURE_BALANCE_MINOR).update();
        }
        return (int) count();
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/repository/LedgerRepository.java`

`````java
package com.senior.pocketbank.repository;

import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.senior.pocketbank.model.Direction;
import com.senior.pocketbank.model.LedgerEntry;
import com.senior.pocketbank.model.LedgerTotals;

/**
 * Ledger table access (architectural role: CONCRETE repository class of the data layer). Joins the service layer's
 * transaction. Lines are read in the order they were written (the bigserial id).
 */
@Repository
public class LedgerRepository {

    private static final String INSERT = """
            INSERT INTO ledger_entries (transfer_id, account_id, direction, amount_minor, balance_after_minor)
            VALUES (:transferId, :accountId, :direction, :amount, :balanceAfter)
            """;

    private static final String SELECT_BY_ACCOUNT = """
            SELECT transfer_id, direction, amount_minor, balance_after_minor
              FROM ledger_entries
             WHERE account_id = :accountId
             ORDER BY id
            """;

    private static final String COUNT = "SELECT count(*) FROM ledger_entries";

    /** One row per account that has lines; sums are cast so the driver returns bigint. */
    private static final String TOTALS = """
            SELECT account_id,
                   CAST(COALESCE(SUM(CASE WHEN direction = 'CREDIT' THEN amount_minor END), 0) AS bigint) AS credits,
                   CAST(COALESCE(SUM(CASE WHEN direction = 'DEBIT' THEN amount_minor END), 0) AS bigint) AS debits
              FROM ledger_entries
             GROUP BY account_id
            """;

    private static final String DELETE_ALL = "DELETE FROM ledger_entries";

    private final JdbcClient jdbc;

    /**
     * Creates the repository.
     *
     * @param jdbc the JDBC client over the application's data source
     */
    public LedgerRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Writes one ledger line.
     *
     * @param transferId   the owning transfer (the transfers row must exist already)
     * @param accountId    the account
     * @param direction    DEBIT or CREDIT
     * @param amountMinor  amount in minor units
     * @param balanceAfter account balance right after the line
     */
    public void insert(String transferId, String accountId, Direction direction, long amountMinor, long balanceAfter) {
        jdbc.sql(INSERT)
                .param("transferId", transferId)
                .param("accountId", accountId)
                .param("direction", direction.name())
                .param("amount", amountMinor)
                .param("balanceAfter", balanceAfter)
                .update();
    }

    /** The lines of one account, oldest first. */
    public List<LedgerEntry> findByAccount(String accountId) {
        return jdbc.sql(SELECT_BY_ACCOUNT).param("accountId", accountId).query((rs, n) -> new LedgerEntry(
                rs.getString("transfer_id"),
                Direction.valueOf(rs.getString("direction")),
                rs.getLong("amount_minor"),
                rs.getLong("balance_after_minor"))).list();
    }

    /** Number of ledger lines. */
    public long count() {
        Long count = jdbc.sql(COUNT).query(Long.class).single();
        return count == null ? 0L : count;
    }

    /** Credits and debits per account (accounts without lines are absent). */
    public List<LedgerTotals> totalsByAccount() {
        return jdbc.sql(TOTALS).query((rs, n) -> new LedgerTotals(
                rs.getString("account_id"), rs.getLong("credits"), rs.getLong("debits"))).list();
    }

    /** Deletes every line (lab reset). */
    public void deleteAll() {
        jdbc.sql(DELETE_ALL).update();
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/repository/SchemaInitializer.java`

`````java
package com.senior.pocketbank.repository;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.DependsOn;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Applies {@code db/schema.sql} statement by statement at startup and seeds the two fixture accounts when they are
 * missing (architectural role: infrastructure bean of the data layer; the layered variant needs it in every run because
 * it only supports jdbc). Not Boot's {@code spring.sql.init}: the project keeps the schema step visible and testable.
 *
 * <p>{@code @DependsOn("startupChecks")} makes a refused configuration (blank password, memory persistence) report its
 * clear message BEFORE this bean tries to open a connection. The dependency is by bean NAME, so the repository package
 * keeps no compile-time dependency on the service package.
 */
@Component
@DependsOn("startupChecks")
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "jdbc", matchIfMissing = true)
public class SchemaInitializer implements InitializingBean {

    private static final String SCHEMA_RESOURCE = "db/schema.sql";

    private final JdbcClient jdbc;
    private final AccountRepository accounts;

    /**
     * Creates the initializer.
     *
     * @param jdbc     the JDBC client over the application's data source
     * @param accounts used to seed the fixture accounts
     */
    public SchemaInitializer(JdbcClient jdbc, AccountRepository accounts) {
        this.jdbc = jdbc;
        this.accounts = accounts;
    }

    @Override
    public void afterPropertiesSet() {
        String script;
        try (InputStream in = new ClassPathResource(SCHEMA_RESOURCE).getInputStream()) {
            script = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + SCHEMA_RESOURCE + " from the classpath", e);
        }
        for (String statement : splitStatements(script)) {
            jdbc.sql(statement).update();
        }
        accounts.seedFixtureIfAbsent();
    }

    /**
     * Splits a SQL script into statements: full-line {@code --} comments are dropped, the rest is cut at each
     * semicolon, blank pieces are skipped. The schema file follows the matching rule (no semicolon inside a literal).
     *
     * @param script the script text
     * @return the statements in file order, without the terminating semicolon
     */
    public static List<String> splitStatements(String script) {
        StringBuilder withoutComments = new StringBuilder();
        for (String line : script.split("\\R", -1)) {
            if (!line.strip().startsWith("--")) {
                withoutComments.append(line).append('\n');
            }
        }
        List<String> statements = new ArrayList<>();
        for (String piece : withoutComments.toString().split(";")) {
            String statement = piece.strip();
            if (!statement.isEmpty()) {
                statements.add(statement);
            }
        }
        return statements;
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/repository/TransferRepository.java`

`````java
package com.senior.pocketbank.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.senior.pocketbank.model.IdempotencyRaceException;
import com.senior.pocketbank.model.TransferRecord;

/**
 * Transfers table and the transfer sequence (architectural role: CONCRETE repository class of the data layer). Joins the
 * service layer's transaction; the only exception it translates is the idempotency unique violation, which becomes the
 * model's {@link IdempotencyRaceException} so that the layers above need no knowledge of SQL states.
 *
 * <p>A database sequence is not transactional: a value taken by a transfer that is rolled back afterwards is not given
 * back, so ids can have gaps after a failure. The memory-based variants restore their counter instead.
 */
@Repository
public class TransferRepository {

    private static final String COLUMNS = """
            id, idempotency_key, request_hash, from_account, to_account, amount_minor,
            from_balance_minor, to_balance_minor, created_at
            """;

    private static final String SELECT_BY_KEY = "SELECT " + COLUMNS + " FROM transfers WHERE idempotency_key = :key";

    private static final String SELECT_BY_ID = "SELECT " + COLUMNS + " FROM transfers WHERE id = :id";

    private static final String INSERT = """
            INSERT INTO transfers (id, idempotency_key, request_hash, from_account, to_account, amount_minor,
                                   from_balance_minor, to_balance_minor, created_at)
            VALUES (:id, :key, :hash, :from, :to, :amount, :fromBalance, :toBalance, :createdAt)
            """;

    private static final String NEXT_VALUE = "SELECT nextval('transfer_seq')";

    private static final String RESTART_SEQUENCE = "SELECT setval('transfer_seq', 1, false)";

    private static final String COUNT = "SELECT count(*) FROM transfers";

    private static final String DELETE_ALL = "DELETE FROM transfers";

    private final JdbcClient jdbc;

    /**
     * Creates the repository.
     *
     * @param jdbc the JDBC client over the application's data source
     */
    public TransferRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** The transfer stored for this idempotency key, if any. */
    public Optional<TransferRecord> findByKey(String idempotencyKey) {
        return jdbc.sql(SELECT_BY_KEY).param("key", idempotencyKey).query((rs, n) -> map(rs)).optional();
    }

    /** The transfer with this id, if any. */
    public Optional<TransferRecord> findById(String id) {
        return jdbc.sql(SELECT_BY_ID).param("id", id).query((rs, n) -> map(rs)).optional();
    }

    /** Takes the next transfer id from the sequence: {@code TRF-} plus six digits. */
    public String nextId() {
        Long value = jdbc.sql(NEXT_VALUE).query(Long.class).single();
        return String.format("TRF-%06d", value == null ? 0L : value);
    }

    /**
     * Stores a transfer. A violation of the idempotency unique constraint (a concurrent request with the same key
     * committed first) is raised as {@link IdempotencyRaceException}; anything else propagates unchanged.
     *
     * @param transfer the transfer to store
     */
    public void insert(TransferRecord transfer) {
        try {
            jdbc.sql(INSERT)
                    .param("id", transfer.id())
                    .param("key", transfer.idempotencyKey())
                    .param("hash", transfer.requestHash())
                    .param("from", transfer.fromAccount())
                    .param("to", transfer.toAccount())
                    .param("amount", transfer.amountMinor())
                    .param("fromBalance", transfer.fromBalanceMinor())
                    .param("toBalance", transfer.toBalanceMinor())
                    .param("createdAt", OffsetDateTime.ofInstant(transfer.createdAt(), ZoneOffset.UTC))
                    .update();
        } catch (RuntimeException e) {
            if (UniqueViolations.isIdempotencyKey(e)) {
                throw new IdempotencyRaceException(e);
            }
            throw e;
        }
    }

    /** Number of stored transfers. */
    public long count() {
        Long count = jdbc.sql(COUNT).query(Long.class).single();
        return count == null ? 0L : count;
    }

    /** Deletes every transfer (lab reset; the ledger lines must be deleted first). */
    public void deleteAll() {
        jdbc.sql(DELETE_ALL).update();
    }

    /** Makes the next {@link #nextId()} return {@code TRF-000001} again (lab reset). */
    public void restartSequence() {
        jdbc.sql(RESTART_SEQUENCE).query(Long.class).single();
    }

    private static TransferRecord map(ResultSet rs) throws SQLException {
        OffsetDateTime created = rs.getObject("created_at", OffsetDateTime.class);
        return new TransferRecord(
                rs.getString("id"),
                rs.getString("idempotency_key"),
                rs.getString("request_hash"),
                rs.getString("from_account"),
                rs.getString("to_account"),
                rs.getLong("amount_minor"),
                rs.getLong("from_balance_minor"),
                rs.getLong("to_balance_minor"),
                created.toInstant());
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/repository/UniqueViolations.java`

`````java
package com.senior.pocketbank.repository;

import java.sql.SQLException;

/**
 * Recognises a violation of the unique constraint on {@code transfers.idempotency_key} in an exception's cause chain
 * (architectural role: static helper of the repository layer, plain enough to be tested with hand-made
 * {@link SQLException} objects and without a database).
 *
 * <p>The decision reads the driver's own {@link SQLException}: SQLSTATE 23505 AND the driver's message naming the
 * idempotency constraint or column. It deliberately does NOT look at the message of Spring's translated exception: that
 * text quotes the whole SQL statement, which names {@code idempotency_key} in every INSERT into {@code transfers}, so a
 * duplicate transfer id would be mistaken for an idempotency race. Only the idempotency constraint counts; any other
 * unique violation is a defect and must stay an error.
 */
public final class UniqueViolations {

    /** SQLSTATE unique_violation. */
    static final String UNIQUE_VIOLATION = "23505";

    /** Part of the constraint name (transfers_idempotency_key_key) and of the column name in the server message. */
    static final String IDEMPOTENCY_FRAGMENT = "idempotency_key";

    /** Guard against cyclic cause chains. */
    private static final int MAX_DEPTH = 32;

    private UniqueViolations() {
    }

    /**
     * True when the throwable, or a cause of it, is a unique violation of the idempotency key.
     *
     * @param t the exception to inspect, may be null
     * @return whether the idempotency constraint was violated
     */
    public static boolean isIdempotencyKey(Throwable t) {
        int depth = 0;
        for (Throwable c = t; c != null && depth < MAX_DEPTH; c = c.getCause(), depth++) {
            if (c instanceof SQLException sql && UNIQUE_VIOLATION.equals(sql.getSQLState())
                    && sql.getMessage() != null && sql.getMessage().contains(IDEMPOTENCY_FRAGMENT)) {
                return true;
            }
        }
        return false;
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/service/AccountService.java`

`````java
package com.senior.pocketbank.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.senior.pocketbank.model.Account;
import com.senior.pocketbank.model.AccountNotFoundException;
import com.senior.pocketbank.model.LedgerEntry;
import com.senior.pocketbank.repository.AccountRepository;
import com.senior.pocketbank.repository.LedgerRepository;
import com.senior.pocketbank.repository.TransferRepository;

/**
 * Account reads and the lab fixture reset (architectural role: service layer; thin on purpose, it mostly forwards to the
 * concrete repositories, which is typical of layered code). Each public method is one declarative transaction.
 */
@Service
public class AccountService {

    private final AccountRepository accounts;
    private final LedgerRepository ledger;
    private final TransferRepository transfers;

    /**
     * Creates the service.
     *
     * @param accounts  account rows
     * @param ledger    ledger lines
     * @param transfers transfer rows and the id sequence (the reset clears them)
     */
    public AccountService(AccountRepository accounts, LedgerRepository ledger, TransferRepository transfers) {
        this.accounts = accounts;
        this.ledger = ledger;
        this.transfers = transfers;
    }

    /** All accounts ordered by id. */
    @Transactional(readOnly = true)
    public List<Account> list() {
        return accounts.findAll();
    }

    /**
     * One account.
     *
     * @param id a well-formed account id
     * @return the account
     * @throws AccountNotFoundException when it does not exist
     */
    @Transactional(readOnly = true)
    public Account get(String id) {
        return accounts.findById(id).orElseThrow(AccountNotFoundException::new);
    }

    /**
     * The ledger of one account, oldest line first.
     *
     * @param id a well-formed account id
     * @return the lines
     * @throws AccountNotFoundException when the account does not exist
     */
    @Transactional(readOnly = true)
    public List<LedgerEntry> ledger(String id) {
        accounts.findById(id).orElseThrow(AccountNotFoundException::new);
        return ledger.findByAccount(id);
    }

    /**
     * Lab reset: deletes every ledger line and transfer (which also deletes the stored idempotency keys), restores both
     * fixture accounts to INR 1,000.00 and restarts the transfer sequence at 1.
     *
     * @return the number of accounts after the reset
     */
    @Transactional
    public int resetFixture() {
        ledger.deleteAll();
        transfers.deleteAll();
        int count = accounts.resetFixture();
        transfers.restartSequence();
        return count;
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/service/AuditService.java`

`````java
package com.senior.pocketbank.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.senior.pocketbank.model.Account;
import com.senior.pocketbank.model.AuditSummary;
import com.senior.pocketbank.model.LedgerTotals;
import com.senior.pocketbank.repository.AccountRepository;
import com.senior.pocketbank.repository.LedgerRepository;
import com.senior.pocketbank.repository.TransferRepository;

/**
 * The audit (architectural role: service layer). It reads several tables, so it runs in ONE read-only transaction at
 * REPEATABLE READ: all its statements see the same snapshot, and a transfer committing in the middle can never make a
 * correct database look unbalanced.
 */
@Service
public class AuditService {

    private final AccountRepository accounts;
    private final TransferRepository transfers;
    private final LedgerRepository ledger;

    /**
     * Creates the service.
     *
     * @param accounts  account rows
     * @param transfers transfer rows
     * @param ledger    ledger lines
     */
    public AuditService(AccountRepository accounts, TransferRepository transfers, LedgerRepository ledger) {
        this.accounts = accounts;
        this.transfers = transfers;
        this.ledger = ledger;
    }

    /**
     * Computes the audit summary: the total equals the opening total, the ledger holds two lines per transfer, and for
     * every account opening + credits - debits equals its balance.
     *
     * @return the summary
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public AuditSummary summary() {
        List<Account> all = accounts.findAll();
        long total = 0L;
        long opening = 0L;
        for (Account account : all) {
            total += account.balanceMinor();
            opening += account.openingMinor();
        }
        long transferCount = transfers.count();
        long ledgerCount = ledger.count();

        Map<String, LedgerTotals> totals = new HashMap<>();
        for (LedgerTotals line : ledger.totalsByAccount()) {
            totals.put(line.accountId(), line);
        }
        boolean perAccount = true;
        for (Account account : all) {
            LedgerTotals t = totals.get(account.id());
            long credits = t == null ? 0L : t.creditsMinor();
            long debits = t == null ? 0L : t.debitsMinor();
            if (account.openingMinor() + credits - debits != account.balanceMinor()) {
                perAccount = false;
            }
        }
        boolean balanced = total == opening && ledgerCount == 2 * transferCount && perAccount;
        return new AuditSummary(all.size(), total, opening, balanced, transferCount, ledgerCount);
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/service/FailurePoint.java`

`````java
package com.senior.pocketbank.service;

/**
 * Where the lab can make a transfer fail (architectural role: value type of the service layer, shared by the fault seam
 * and the lab endpoint). {@code NONE} never fails.
 */
public enum FailurePoint {
    /** No injected failure. */
    NONE,
    /** After the debit side was applied and before the credit side. */
    AFTER_DEBIT,
    /** After both sides and both ledger lines were applied, before the transaction commits. */
    AFTER_CREDIT
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/service/FaultPoint.java`

`````java
package com.senior.pocketbank.service;

/**
 * The failure-injection seam (architectural role: interface of the service layer, implemented by a lab bean in the
 * {@code config} package; ADR-011). The transfer code calls {@link #reach(FailurePoint)} at the two injection points;
 * an implementation either returns or throws an unchecked exception that rolls the transaction back. In the layered
 * variant this is the ONE interface a business class depends on for its own sake: everything else is concrete.
 */
public interface FaultPoint {

    /**
     * Called by the transfer code when it reaches an injection point.
     *
     * @param point the point that was reached ({@link FailurePoint#AFTER_DEBIT} or {@link FailurePoint#AFTER_CREDIT})
     */
    void reach(FailurePoint point);
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/service/IdempotencyHasher.java`

`````java
package com.senior.pocketbank.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Fingerprint of a transfer request (architectural role: plain static helper of the service layer, no framework, no
 * database: the one business piece here that is trivially unit-testable). Two requests are "the same" for the
 * idempotency check when the SHA-256 of {@code from|to|amount} is equal, so the key's meaning does not depend on the
 * JSON text (field order, whitespace).
 */
public final class IdempotencyHasher {

    private IdempotencyHasher() {
    }

    /**
     * The request fingerprint.
     *
     * @param fromAccount debited account id
     * @param toAccount   credited account id
     * @param amountMinor amount in minor units
     * @return 64 lower-case hexadecimal characters
     */
    public static String hash(String fromAccount, String toAccount, long amountMinor) {
        return sha256Hex(fromAccount + "|" + toAccount + "|" + amountMinor);
    }

    /**
     * SHA-256 of the UTF-8 bytes of a text, as lower-case hexadecimal.
     *
     * @param text the text
     * @return 64 hexadecimal characters
     */
    public static String sha256Hex(String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is mandatory in every Java platform implementation.
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/service/StartupChecks.java`

`````java
package com.senior.pocketbank.service;

import java.util.Locale;
import java.util.Set;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Refuses to start with an unsafe or unsupported configuration (architectural role: startup guard in the service layer;
 * ADR-014). Messages name the property or the environment variable, never a value that could be a secret.
 * <ul>
 *   <li>{@code pocketbank.persistence} must be a known value, and the layered variant supports only {@code jdbc}
 *       (its declarative {@code @Transactional} service layer is tied to the JDBC transaction manager, ADR-003);</li>
 *   <li>{@code spring.datasource.password} must not be blank (it comes only from {@code PB_DB_PASSWORD});</li>
 *   <li>{@code server.address} must be a loopback address (a local lab).</li>
 * </ul>
 * The rules are a static function over a property lookup, so tests can run them with a hand-written environment; the
 * bean named {@code startupChecks} runs them once, before the schema initializer ({@code @DependsOn}).
 */
@Component
public class StartupChecks implements InitializingBean {

    private static final Set<String> KNOWN_PERSISTENCE = Set.of("jdbc", "memory");
    private static final Pattern IPV4_LOOPBACK = Pattern.compile("^127\\.[0-9]{1,3}\\.[0-9]{1,3}\\.[0-9]{1,3}$");
    private static final Set<String> NAMED_LOOPBACK = Set.of("localhost", "::1", "[::1]", "0:0:0:0:0:0:0:1");

    private final Environment environment;

    /**
     * Creates the guard.
     *
     * @param environment the Spring environment (properties are resolved, so {@code ${PB_DB_PASSWORD:}} is expanded)
     */
    public StartupChecks(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void afterPropertiesSet() {
        check(key -> environment.getProperty(key));
    }

    /**
     * Runs every rule against a property lookup; the first violation throws.
     *
     * @param property returns the value of a property, or null when it is not set
     * @throws IllegalStateException with a clear message when the configuration is refused
     */
    public static void check(UnaryOperator<String> property) {
        String persistence = property.apply("pocketbank.persistence");
        require(persistence != null && !persistence.isBlank(),
                "pocketbank.persistence must be set; the layered variant supports only the value jdbc");
        require(KNOWN_PERSISTENCE.contains(persistence),
                "pocketbank.persistence has an unknown value; the known values are jdbc and memory, and the layered variant"
                        + " supports only jdbc");
        require(!"memory".equals(persistence),
                "the layered variant does not support pocketbank.persistence=memory: its @Transactional service layer is"
                        + " tied to the JDBC transaction manager (ADR-003); use pocketbank.persistence=jdbc or run the"
                        + " clean, hexagonal or onion variant");
        String password = property.apply("spring.datasource.password");
        require(password != null && !password.isBlank(),
                "the datasource password is blank: set the environment variable PB_DB_PASSWORD (bash scripts/db-up.sh"
                        + " generates it into .run/db-password)");
        require(isLoopback(property.apply("server.address")),
                "server.address must be a loopback address (127.0.0.1): PocketBank is a local lab");
    }

    /** True for 127.x.x.x, localhost and the IPv6 loopback; a missing address (bind to all interfaces) is refused. */
    static boolean isLoopback(String address) {
        if (address == null) {
            return false;
        }
        String value = address.strip().toLowerCase(Locale.ROOT);
        return NAMED_LOOPBACK.contains(value) || IPV4_LOOPBACK.matcher(value).matches();
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/service/TransferService.java`

`````java
package com.senior.pocketbank.service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.senior.pocketbank.model.Account;
import com.senior.pocketbank.model.AccountNotFoundException;
import com.senior.pocketbank.model.Direction;
import com.senior.pocketbank.model.IdempotencyKeyReusedException;
import com.senior.pocketbank.model.Ids;
import com.senior.pocketbank.model.InsufficientFundsException;
import com.senior.pocketbank.model.InvalidAmountException;
import com.senior.pocketbank.model.SameAccountException;
import com.senior.pocketbank.model.TransferCommand;
import com.senior.pocketbank.model.TransferNotFoundException;
import com.senior.pocketbank.model.TransferRecord;
import com.senior.pocketbank.model.TransferResult;
import com.senior.pocketbank.repository.AccountRepository;
import com.senior.pocketbank.repository.LedgerRepository;
import com.senior.pocketbank.repository.TransferRepository;

/**
 * The transfer use case (architectural role: business logic of the SERVICE layer in a classic n-tier design).
 *
 * <p>What this class shows, honestly: the business rules sit next to the data layer's CONCRETE classes
 * ({@link AccountRepository}, {@link TransferRepository}, {@link LedgerRepository}), and the transaction is declared with
 * the framework annotation {@link Transactional} right here. There is no inner circle: this class cannot be created
 * without a {@code JdbcClient} behind its repositories, so its rules are exercised through the contract suite and through
 * tests against a real database; only the static pieces ({@link #validate}, {@link IdempotencyHasher}) are plain.
 *
 * <p>Order of the checks (identical in every variant): amount range, same account, then inside the transaction the
 * idempotency lookup (replay or reuse), account existence (source first, then destination), funds, apply.
 *
 * <p>Locking: both account rows are locked with one {@code SELECT ... ORDER BY id FOR UPDATE}, so opposite transfers take
 * the locks in the same order and cannot deadlock. The idempotency lookup is repeated right after the locks: a concurrent
 * request with the same key that held the locks has committed by then, so the second lookup sees it and this request
 * becomes a replay instead of failing on funds or on the unique constraint. The unique constraint stays as the last
 * line of defence (different accounts, same key): the repository raises an exception that leaves this method, the
 * transaction rolls back, and the web layer re-reads the key through {@link #replayAfterRace}.
 */
@Service
public class TransferService {

    /** Smallest allowed amount: 1 minor unit. */
    public static final long MIN_AMOUNT_MINOR = 1L;

    /** Largest allowed amount: INR 1,000,000.00. */
    public static final long MAX_AMOUNT_MINOR = 100_000_000L;

    private final AccountRepository accounts;
    private final TransferRepository transfers;
    private final LedgerRepository ledger;
    private final FaultPoint faultPoint;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param accounts   account rows
     * @param transfers  transfer rows and the id sequence
     * @param ledger     ledger lines
     * @param faultPoint the lab's failure seam (a no-op while no failure is armed)
     * @param clock      time source
     */
    public TransferService(AccountRepository accounts, TransferRepository transfers, LedgerRepository ledger,
                           FaultPoint faultPoint, Clock clock) {
        this.accounts = accounts;
        this.transfers = transfers;
        this.ledger = ledger;
        this.faultPoint = faultPoint;
        this.clock = clock;
    }

    /**
     * Moves money between two accounts, or answers a replay of an earlier identical request. One database transaction:
     * any exception that leaves this method (a business error, an injected failure, a unique violation) rolls everything
     * back, declaratively.
     *
     * @param command the request (its key already has the right format)
     * @return the stored transfer and whether it was a replay
     */
    @Transactional
    public TransferResult transfer(TransferCommand command) {
        validate(command.fromAccount(), command.toAccount(), command.amountMinor());
        String hash = IdempotencyHasher.hash(command.fromAccount(), command.toAccount(), command.amountMinor());

        Optional<TransferRecord> known = transfers.findByKey(command.idempotencyKey());
        if (known.isPresent()) {
            return resolveKnown(known.get(), hash);
        }

        if (!Ids.isAccountId(command.fromAccount()) || !Ids.isAccountId(command.toAccount())) {
            throw new AccountNotFoundException();
        }
        List<Account> locked = accounts.lockForUpdate(command.fromAccount(), command.toAccount());
        Account source = pick(locked, command.fromAccount());
        Account target = pick(locked, command.toAccount());

        // Second lookup under the locks (see the class comment): a duplicate that held the locks has committed.
        known = transfers.findByKey(command.idempotencyKey());
        if (known.isPresent()) {
            return resolveKnown(known.get(), hash);
        }

        if (source.balanceMinor() < command.amountMinor()) {
            throw new InsufficientFundsException();
        }
        long newSource = source.balanceMinor() - command.amountMinor();
        long newTarget = target.balanceMinor() + command.amountMinor();

        accounts.updateBalance(source.id(), newSource);
        faultPoint.reach(FailurePoint.AFTER_DEBIT);
        accounts.updateBalance(target.id(), newTarget);

        Instant now = Instant.now(clock).truncatedTo(ChronoUnit.SECONDS);
        TransferRecord record = new TransferRecord(transfers.nextId(), command.idempotencyKey(), hash,
                source.id(), target.id(), command.amountMinor(), newSource, newTarget, now);
        transfers.insert(record);
        ledger.insert(record.id(), source.id(), Direction.DEBIT, command.amountMinor(), newSource);
        ledger.insert(record.id(), target.id(), Direction.CREDIT, command.amountMinor(), newTarget);
        faultPoint.reach(FailurePoint.AFTER_CREDIT);
        return new TransferResult(record, false);
    }

    /**
     * Answers a request whose first attempt lost the idempotency race: re-reads the key in a NEW transaction (the failed
     * one was aborted). Must be called from outside this class, through the proxy, after
     * {@link #transfer(TransferCommand)} threw the repository's race exception.
     *
     * @param command the same request
     * @return the replay of the winner's transfer
     */
    @Transactional(readOnly = true)
    public TransferResult replayAfterRace(TransferCommand command) {
        String hash = IdempotencyHasher.hash(command.fromAccount(), command.toAccount(), command.amountMinor());
        TransferRecord stored = transfers.findByKey(command.idempotencyKey()).orElseThrow(
                () -> new IllegalStateException("unique violation on the idempotency key but no stored transfer was found"));
        return resolveKnown(stored, hash);
    }

    /**
     * One stored transfer.
     *
     * @param id a transfer id; an ill-formed id is simply "not found"
     * @return the transfer
     */
    @Transactional(readOnly = true)
    public TransferRecord find(String id) {
        if (!Ids.isTransferId(id)) {
            throw new TransferNotFoundException();
        }
        return transfers.findById(id).orElseThrow(TransferNotFoundException::new);
    }

    /**
     * The static request rules: the amount range first, then source and destination must differ. Plain Java, so tests can
     * call it without a database or a Spring context.
     *
     * @param fromAccount debited account id
     * @param toAccount   credited account id
     * @param amountMinor amount in minor units
     */
    public static void validate(String fromAccount, String toAccount, long amountMinor) {
        if (amountMinor < MIN_AMOUNT_MINOR || amountMinor > MAX_AMOUNT_MINOR) {
            throw new InvalidAmountException(MIN_AMOUNT_MINOR, MAX_AMOUNT_MINOR);
        }
        if (fromAccount.equals(toAccount)) {
            throw new SameAccountException();
        }
    }

    private static TransferResult resolveKnown(TransferRecord stored, String requestHash) {
        if (!stored.requestHash().equals(requestHash)) {
            throw new IdempotencyKeyReusedException();
        }
        return new TransferResult(stored, true);
    }

    private static Account pick(List<Account> rows, String id) {
        for (Account row : rows) {
            if (row.id().equals(id)) {
                return row;
            }
        }
        throw new AccountNotFoundException();
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/web/AccountController.java`

`````java
package com.senior.pocketbank.web;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.model.Ids;
import com.senior.pocketbank.service.AccountService;

import tools.jackson.databind.json.JsonMapper;

/**
 * Account reads ({@code /api/v1/accounts}); architectural role: thin controller of the WEB layer. It checks the id format
 * of the path (400 {@code invalid_account_id}) and calls the service layer.
 */
@RestController
@RequestMapping("/api/v1")
public class AccountController {

    private final AccountService accounts;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param accounts the service layer's account service
     * @param mapper   the single web-layer mapper
     */
    public AccountController(AccountService accounts, JsonMapper mapper) {
        this.accounts = accounts;
        this.mapper = mapper;
    }

    /** All accounts ordered by id. */
    @GetMapping("/accounts")
    public ResponseEntity<String> list() {
        List<Responses.AccountView> views = accounts.list().stream().map(Responses.AccountView::from).toList();
        return Responses.ok(mapper, new Responses.AccountList(views));
    }

    /** One account. */
    @GetMapping("/accounts/{id}")
    public ResponseEntity<String> get(@PathVariable("id") String id) {
        requireAccountId(id);
        return Responses.ok(mapper, Responses.AccountView.from(accounts.get(id)));
    }

    /** The ledger of one account, oldest line first. */
    @GetMapping("/accounts/{id}/ledger")
    public ResponseEntity<String> ledger(@PathVariable("id") String id) {
        requireAccountId(id);
        List<Responses.LedgerEntryView> entries = accounts.ledger(id).stream().map(Responses.LedgerEntryView::from).toList();
        return Responses.ok(mapper, new Responses.LedgerView(id, entries));
    }

    private static void requireAccountId(String id) {
        if (!Ids.isAccountId(id)) {
            throw ApiException.invalidAccountId();
        }
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/web/ApiError.java`

`````java
package com.senior.pocketbank.web;

import tools.jackson.databind.json.JsonMapper;

/**
 * The error body of the contract: exactly {@code {"status":422,"error":"insufficient_funds","message":"..."}}, in this
 * field order (architectural role: response record of the web layer). The codes and the framework message texts are
 * constants here, the one place where a code and its text are defined; the business exceptions carry their own text.
 *
 * @param status  HTTP status, repeated in the body
 * @param error   machine-readable code
 * @param message human-readable text, never an exception class, a stack, an SQL text or a secret
 */
public record ApiError(int status, String error, String message) {

    public static final String INVALID_REQUEST = "invalid_request";
    public static final String IDEMPOTENCY_KEY_REQUIRED = "idempotency_key_required";
    public static final String INVALID_IDEMPOTENCY_KEY = "invalid_idempotency_key";
    public static final String INVALID_ACCOUNT_ID = "invalid_account_id";
    public static final String UNSUPPORTED_MEDIA_TYPE = "unsupported_media_type";
    public static final String NOT_FOUND = "not_found";
    public static final String METHOD_NOT_ALLOWED = "method_not_allowed";
    public static final String NOT_ACCEPTABLE = "not_acceptable";
    public static final String REQUEST_ERROR = "request_error";
    public static final String INTERNAL_ERROR = "internal_error";
    public static final String ACCOUNT_NOT_FOUND = "account_not_found";
    public static final String TRANSFER_NOT_FOUND = "transfer_not_found";
    public static final String INSUFFICIENT_FUNDS = "insufficient_funds";
    public static final String IDEMPOTENCY_KEY_REUSED = "idempotency_key_reused";
    public static final String SAME_ACCOUNT = "same_account";
    public static final String INVALID_AMOUNT = "invalid_amount";
    public static final String TRANSFER_FAILED = "transfer_failed";

    public static final String MSG_NOT_FOUND = "no such resource";
    public static final String MSG_METHOD_NOT_ALLOWED = "the method is not allowed for this resource";
    public static final String MSG_NOT_ACCEPTABLE = "the requested representation is not available";
    public static final String MSG_UNSUPPORTED_MEDIA_TYPE = "the body must be application/json in UTF-8";
    public static final String MSG_REQUEST_ERROR = "the request cannot be processed";
    public static final String MSG_INTERNAL_ERROR = "an internal error occurred";

    /**
     * The body text, written by the single web-layer mapper (field order = record component order).
     *
     * @param mapper the strict mapper
     * @return the JSON text
     */
    public String toJson(JsonMapper mapper) {
        return mapper.writeValueAsString(this);
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/web/ApiException.java`

`````java
package com.senior.pocketbank.web;

/**
 * A failure decided by the web layer itself (media type, body shape, header and path format, lab input), carrying the
 * {@link ApiError} to answer with (architectural role: exception type of the web layer). Business failures are model
 * exceptions instead; {@link ApiExceptionHandler} maps both kinds to the same body.
 */
public class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final transient ApiError error;

    /**
     * Creates the exception.
     *
     * @param error the error body to answer with
     */
    public ApiException(ApiError error) {
        super(error.message());
        this.error = error;
    }

    /** The error body to answer with. */
    public ApiError error() {
        return error;
    }

    /** 400 {@code invalid_request}. */
    public static ApiException invalidRequest(String message) {
        return new ApiException(new ApiError(400, ApiError.INVALID_REQUEST, message));
    }

    /** 400 {@code idempotency_key_required}. */
    public static ApiException idempotencyKeyRequired() {
        return new ApiException(new ApiError(400, ApiError.IDEMPOTENCY_KEY_REQUIRED,
                "the Idempotency-Key header is required"));
    }

    /** 400 {@code invalid_idempotency_key}. */
    public static ApiException invalidIdempotencyKey() {
        return new ApiException(new ApiError(400, ApiError.INVALID_IDEMPOTENCY_KEY,
                "the Idempotency-Key must be 8 to 64 characters of letters, digits, dot, underscore or hyphen"));
    }

    /** 400 {@code invalid_account_id}. */
    public static ApiException invalidAccountId() {
        return new ApiException(new ApiError(400, ApiError.INVALID_ACCOUNT_ID,
                "an account id is 1 to 32 characters of letters, digits or hyphen"));
    }

    /** 415 {@code unsupported_media_type}. */
    public static ApiException unsupportedMediaType() {
        return new ApiException(new ApiError(415, ApiError.UNSUPPORTED_MEDIA_TYPE, ApiError.MSG_UNSUPPORTED_MEDIA_TYPE));
    }

    /** 404 {@code not_found}. */
    public static ApiException notFound() {
        return new ApiException(new ApiError(404, ApiError.NOT_FOUND, ApiError.MSG_NOT_FOUND));
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/web/ApiExceptionHandler.java`

`````java
package com.senior.pocketbank.web;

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

import com.senior.pocketbank.model.AccountNotFoundException;
import com.senior.pocketbank.model.IdempotencyKeyReusedException;
import com.senior.pocketbank.model.InjectedFailureException;
import com.senior.pocketbank.model.InsufficientFundsException;
import com.senior.pocketbank.model.InvalidAmountException;
import com.senior.pocketbank.model.PocketBankException;
import com.senior.pocketbank.model.SameAccountException;
import com.senior.pocketbank.model.TransferFailedException;
import com.senior.pocketbank.model.TransferNotFoundException;

import tools.jackson.databind.json.JsonMapper;

/**
 * Turns every failure into the contract error body (architectural role: exception translation of the web layer).
 * <ul>
 *   <li>{@link ApiException}: its own status and code (the web layer's decisions);</li>
 *   <li>{@link PocketBankException} subclasses of the model: the status and code of the business failure; the text
 *       is the exception's own;</li>
 *   <li>framework problems (extending {@link ResponseEntityExceptionHandler} routes them through
 *       {@link #handleExceptionInternal}): unknown path 404 {@code not_found}, wrong method 405
 *       {@code method_not_allowed}, unsupported media type 415, every other 400 {@code invalid_request};</li>
 *   <li>everything else: 500 {@code internal_error} with a generic message; details go to the server log only.</li>
 * </ul>
 * The body is written as a JSON string through the single mapper, so it does not depend on converter selection.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private final JsonMapper mapper;

    /**
     * Creates the handler.
     *
     * @param mapper the single web-layer mapper
     */
    public ApiExceptionHandler(JsonMapper mapper) {
        this.mapper = mapper;
    }

    /** Failures decided by the web layer. */
    @ExceptionHandler(ApiException.class)
    ResponseEntity<String> handleApi(ApiException e) {
        return body(e.error());
    }

    /** Business failures of the model. */
    @ExceptionHandler(PocketBankException.class)
    ResponseEntity<String> handleDomain(PocketBankException e) {
        if (e instanceof TransferFailedException && !(e instanceof InjectedFailureException)) {
            // an unexpected failure wrapped by the controller: the cause goes to the log, never to the client
            LOG.error("transfer failed unexpectedly", e);
        } else if (e instanceof InjectedFailureException injected) {
            LOG.warn("injected failure at {}", injected.point());
        }
        return body(describe(e));
    }

    /** Last resort: no stack trace, class name or message reaches the client. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<String> handleUnexpected(Exception e) {
        LOG.error("unexpected error", e);
        return body(new ApiError(500, ApiError.INTERNAL_ERROR, ApiError.MSG_INTERNAL_ERROR));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        int status = statusCode.value();
        if (status >= 500) {
            LOG.error("framework error {}", status, ex);
            return asObject(new ApiError(500, ApiError.INTERNAL_ERROR, ApiError.MSG_INTERNAL_ERROR), headers);
        }
        ApiError error = switch (status) {
            case 400 -> new ApiError(400, ApiError.INVALID_REQUEST, "the request is invalid");
            case 404 -> new ApiError(404, ApiError.NOT_FOUND, ApiError.MSG_NOT_FOUND);
            case 405 -> new ApiError(405, ApiError.METHOD_NOT_ALLOWED, ApiError.MSG_METHOD_NOT_ALLOWED);
            case 406 -> new ApiError(406, ApiError.NOT_ACCEPTABLE, ApiError.MSG_NOT_ACCEPTABLE);
            case 415 -> new ApiError(415, ApiError.UNSUPPORTED_MEDIA_TYPE, ApiError.MSG_UNSUPPORTED_MEDIA_TYPE);
            default -> new ApiError(status, ApiError.REQUEST_ERROR, ApiError.MSG_REQUEST_ERROR);
        };
        // keep protocol headers such as Allow on a 405; the body is always our JSON
        return asObject(error, headers);
    }

    /** The one mapping from a business exception to status, code and text. */
    private static ApiError describe(PocketBankException e) {
        if (e instanceof AccountNotFoundException) {
            return new ApiError(404, ApiError.ACCOUNT_NOT_FOUND, e.getMessage());
        }
        if (e instanceof TransferNotFoundException) {
            return new ApiError(404, ApiError.TRANSFER_NOT_FOUND, e.getMessage());
        }
        if (e instanceof InsufficientFundsException) {
            return new ApiError(422, ApiError.INSUFFICIENT_FUNDS, e.getMessage());
        }
        if (e instanceof IdempotencyKeyReusedException) {
            return new ApiError(422, ApiError.IDEMPOTENCY_KEY_REUSED, e.getMessage());
        }
        if (e instanceof SameAccountException) {
            return new ApiError(422, ApiError.SAME_ACCOUNT, e.getMessage());
        }
        if (e instanceof InvalidAmountException) {
            return new ApiError(422, ApiError.INVALID_AMOUNT, e.getMessage());
        }
        if (e instanceof TransferFailedException) {
            return new ApiError(500, ApiError.TRANSFER_FAILED, TransferFailedException.MESSAGE);
        }
        return new ApiError(500, ApiError.INTERNAL_ERROR, ApiError.MSG_INTERNAL_ERROR);
    }

    private ResponseEntity<String> body(ApiError error) {
        return ResponseEntity.status(error.status()).contentType(MediaType.APPLICATION_JSON).body(error.toJson(mapper));
    }

    private ResponseEntity<Object> asObject(ApiError error, HttpHeaders headers) {
        HttpHeaders copy = new HttpHeaders();
        if (headers != null) {
            copy.putAll(headers);
        }
        copy.setContentType(MediaType.APPLICATION_JSON);
        Object text = error.toJson(mapper);
        return new ResponseEntity<>(text, copy, HttpStatusCode.valueOf(error.status()));
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/web/AuditController.java`

`````java
package com.senior.pocketbank.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.service.AuditService;

import tools.jackson.databind.json.JsonMapper;

/** Audit summary ({@code GET /api/v1/audit/summary}); architectural role: thin controller of the WEB layer. */
@RestController
@RequestMapping("/api/v1")
public class AuditController {

    private final AuditService audit;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param audit  the service layer's audit service
     * @param mapper the single web-layer mapper
     */
    public AuditController(AuditService audit, JsonMapper mapper) {
        this.audit = audit;
        this.mapper = mapper;
    }

    /** The audit summary. */
    @GetMapping("/audit/summary")
    public ResponseEntity<String> summary() {
        return Responses.ok(mapper, Responses.AuditView.from(audit.summary()));
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/web/LabController.java`

`````java
package com.senior.pocketbank.web;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.config.LabFaultPoint;
import com.senior.pocketbank.config.PocketBankProperties;
import com.senior.pocketbank.service.AccountService;
import com.senior.pocketbank.service.FailurePoint;

import tools.jackson.databind.json.JsonMapper;

/**
 * Lab endpoints, present only with {@code pocketbank.lab.enabled=true} (architectural role: lab controller of the WEB
 * layer): reset, failure injection and the variant description. Loopback only and without a token (ADR-014, known
 * defect 5); never enable them outside a lab. With lab mode off this class does not exist and
 * {@link LabDisabledController} answers 404 for the whole {@code /lab} family.
 */
@RestController
@RequestMapping("/lab")
@ConditionalOnProperty(name = "pocketbank.lab.enabled", havingValue = "true")
public class LabController {

    /** The variant name reported by {@code /lab/info}. */
    static final String VARIANT = "layered";

    /** Where the transaction boundary is in this variant (the exact text of the shared names). */
    static final String TRANSACTION_PLACEMENT = "declarative @Transactional on the service layer";

    private final AccountService accounts;
    private final LabFaultPoint faultPoint;
    private final PocketBankProperties properties;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param accounts   the service layer's account service (the reset)
     * @param faultPoint the lab fault point (armed here, read by the transfer service)
     * @param properties the bound {@code pocketbank.*} settings
     * @param mapper     the single web-layer mapper
     */
    public LabController(AccountService accounts, LabFaultPoint faultPoint, PocketBankProperties properties,
                         JsonMapper mapper) {
        this.accounts = accounts;
        this.faultPoint = faultPoint;
        this.properties = properties;
        this.mapper = mapper;
    }

    /** Restores the fixture, deletes transfers, ledger and keys, restarts the sequence and disarms the failure point. */
    @PostMapping("/reset")
    public ResponseEntity<String> reset() {
        int count = accounts.resetFixture();
        faultPoint.setFailureAt(FailurePoint.NONE);
        return Responses.ok(mapper, new Responses.LabReset("reset", count));
    }

    /** Arms (or disarms with NONE) the failure point; any other value is 400 and leaves the point unchanged. */
    @PostMapping("/failure")
    public ResponseEntity<String> failure(@RequestParam(value = "at", required = false) String at) {
        FailurePoint point = parse(at);
        faultPoint.setFailureAt(point);
        return Responses.ok(mapper, new Responses.LabFailure(point.name()));
    }

    /** Describes this variant, its persistence, its transaction placement and the armed failure point. */
    @GetMapping("/info")
    public ResponseEntity<String> info() {
        Responses.LabInfo info = new Responses.LabInfo(VARIANT, properties.persistence(), TRANSACTION_PLACEMENT,
                faultPoint.failureAt().name(), properties.lab().enabled());
        return Responses.ok(mapper, info);
    }

    private static FailurePoint parse(String at) {
        if (at != null) {
            for (FailurePoint point : FailurePoint.values()) {
                if (point.name().equals(at)) {
                    return point;
                }
            }
        }
        throw ApiException.invalidRequest("at must be one of NONE, AFTER_DEBIT, AFTER_CREDIT");
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/web/LabDisabledController.java`

`````java
package com.senior.pocketbank.web;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Answers every {@code /lab/**} request, any method, with 404 {@code not_found} while lab mode is off (architectural role:
 * guard controller of the WEB layer). It exists only when {@code pocketbank.lab.enabled} is false or absent, so it never
 * competes with the real {@link LabController}, and it makes the answer independent of how Spring resolves an unmapped
 * method on a path family (404 and not 405, so the family does not reveal that it is special).
 */
@RestController
@ConditionalOnProperty(name = "pocketbank.lab.enabled", havingValue = "false", matchIfMissing = true)
public class LabDisabledController {

    /** Handles all HTTP methods (no {@code method} restriction on the mapping). */
    @RequestMapping("/lab/**")
    public void notFound() {
        throw ApiException.notFound();
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/web/Responses.java`

`````java
package com.senior.pocketbank.web;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import com.senior.pocketbank.model.Account;
import com.senior.pocketbank.model.AuditSummary;
import com.senior.pocketbank.model.LedgerEntry;
import com.senior.pocketbank.model.TransferRecord;

import tools.jackson.databind.json.JsonMapper;

/**
 * The response records of the contract and the helper that writes them (architectural role: response records of the web
 * layer). Property order is the record component order, which is the order the contract fixes; every body is written to
 * a String by the single mapper, so the shape does not depend on message converter selection. Timestamps are Strings.
 */
public final class Responses {

    /** The only currency. */
    public static final String CURRENCY = "INR";

    private Responses() {
    }

    /**
     * One account.
     *
     * @param id           account id
     * @param holder       holder name
     * @param currency     always INR
     * @param balanceMinor balance in minor units
     */
    public record AccountView(String id, String holder, String currency, long balanceMinor) {

        /** Maps the model object to the response record. */
        public static AccountView from(Account account) {
            return new AccountView(account.id(), account.holder(), CURRENCY, account.balanceMinor());
        }
    }

    /**
     * The account list.
     *
     * @param accounts the accounts ordered by id
     */
    public record AccountList(List<AccountView> accounts) {
    }

    /**
     * One ledger line.
     *
     * @param transferId        the owning transfer
     * @param direction         DEBIT or CREDIT
     * @param amountMinor       amount in minor units
     * @param balanceAfterMinor balance right after the line
     */
    public record LedgerEntryView(String transferId, String direction, long amountMinor, long balanceAfterMinor) {

        /** Maps the model object to the response record. */
        public static LedgerEntryView from(LedgerEntry entry) {
            return new LedgerEntryView(entry.transferId(), entry.direction().name(), entry.amountMinor(),
                    entry.balanceAfterMinor());
        }
    }

    /**
     * The ledger of one account.
     *
     * @param accountId the account
     * @param entries   its lines, oldest first
     */
    public record LedgerView(String accountId, List<LedgerEntryView> entries) {
    }

    /**
     * A transfer, as returned by POST (201 or replay 200) and by GET.
     *
     * @param transferId       transfer id
     * @param fromAccount      debited account
     * @param toAccount        credited account
     * @param amountMinor      amount in minor units
     * @param status           always COMPLETED
     * @param fromBalanceMinor balance of the debited account after the transfer
     * @param toBalanceMinor   balance of the credited account after the transfer
     * @param createdAt        UTC ISO-8601 with seconds and Z
     */
    public record TransferView(String transferId, String fromAccount, String toAccount, long amountMinor, String status,
                               long fromBalanceMinor, long toBalanceMinor, String createdAt) {

        /** The status of every stored transfer: a transfer is only stored when it completed. */
        public static final String COMPLETED = "COMPLETED";

        /** Maps the model object to the response record ({@code Instant.toString()} is ISO-8601 UTC with a Z). */
        public static TransferView from(TransferRecord transfer) {
            return new TransferView(transfer.id(), transfer.fromAccount(), transfer.toAccount(), transfer.amountMinor(),
                    COMPLETED, transfer.fromBalanceMinor(), transfer.toBalanceMinor(), transfer.createdAt().toString());
        }
    }

    /**
     * The audit summary.
     *
     * @param accounts          number of accounts
     * @param totalMinor        sum of the balances
     * @param openingTotalMinor sum of the opening balances
     * @param balanced          the audit verdict
     * @param transfers         number of transfers
     * @param ledgerEntries     number of ledger lines
     */
    public record AuditView(int accounts, long totalMinor, long openingTotalMinor, boolean balanced, long transfers,
                            long ledgerEntries) {

        /** Maps the model object to the response record. */
        public static AuditView from(AuditSummary summary) {
            return new AuditView(summary.accounts(), summary.totalMinor(), summary.openingTotalMinor(),
                    summary.balanced(), summary.transfers(), summary.ledgerEntries());
        }
    }

    /**
     * Answer of {@code POST /lab/reset}.
     *
     * @param status   always "reset"
     * @param accounts number of accounts after the reset
     */
    public record LabReset(String status, int accounts) {
    }

    /**
     * Answer of {@code POST /lab/failure}.
     *
     * @param failureAt the armed failure point
     */
    public record LabFailure(String failureAt) {
    }

    /**
     * Answer of {@code GET /lab/info}.
     *
     * @param variant              layered
     * @param persistence          jdbc
     * @param transactionPlacement where the transaction boundary is
     * @param failureAt            the armed failure point
     * @param labEnabled           always true while the endpoint exists
     */
    public record LabInfo(String variant, String persistence, String transactionPlacement, String failureAt,
                          boolean labEnabled) {
    }

    /** A JSON response with the given status, written by the single mapper. */
    static ResponseEntity<String> json(JsonMapper mapper, int status, Object value) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(mapper.writeValueAsString(value));
    }

    /** A 200 JSON response. */
    static ResponseEntity<String> ok(JsonMapper mapper, Object value) {
        return json(mapper, 200, value);
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/web/StrictBodyReader.java`

`````java
package com.senior.pocketbank.web;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Set;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reads and strictly parses the POST body (architectural role: web-layer helper). The body is read and parsed here, not
 * by Spring's message converter, so the strictness is ours: a wrong media type is 415; malformed JSON, trailing tokens,
 * duplicate properties, unknown properties, a missing field, a wrongly typed value, or an {@code amountMinor} that is not
 * an integer fitting a long are all 400 {@code invalid_request}; an empty body is 400 too. Parser messages are never
 * returned (they may quote the body).
 *
 * <p>Order inside one request (see {@link TransferController}): media type, then JSON shape, then the header.
 */
@Component
public class StrictBodyReader {

    /** Largest accepted body: a transfer request is tiny, anything bigger is not one. */
    public static final int MAX_BODY_BYTES = 16 * 1024;

    private static final Set<String> TRANSFER_FIELDS = Set.of("fromAccount", "toAccount", "amountMinor");

    private final JsonMapper mapper;

    /**
     * Creates the reader.
     *
     * @param mapper the single strict web-layer mapper
     */
    public StrictBodyReader(JsonMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * Checks the media type, reads the body and parses a transfer request.
     *
     * @param request the HTTP request
     * @return the parsed request
     * @throws IOException when the body cannot be read from the connection
     */
    public TransferRequest readTransferRequest(HttpServletRequest request) throws IOException {
        requireJsonContentType(request.getContentType());
        byte[] bytes;
        try (InputStream in = request.getInputStream()) {
            bytes = readBytes(in);
        }
        return parseTransferRequest(bytes);
    }

    /**
     * The Content-Type must be {@code application/json}; a charset parameter is allowed but only UTF-8 (415 otherwise).
     *
     * @param contentType the raw header value, may be null
     */
    public static void requireJsonContentType(String contentType) {
        if (contentType == null) {
            throw ApiException.unsupportedMediaType();
        }
        boolean acceptable;
        try {
            MediaType type = MediaType.parseMediaType(contentType);
            acceptable = MediaType.APPLICATION_JSON.equalsTypeAndSubtype(type)
                    && (type.getCharset() == null || StandardCharsets.UTF_8.equals(type.getCharset()));
        } catch (IllegalArgumentException e) {
            // InvalidMediaTypeException, an unknown or illegal charset name: all of them are an unsupported media type
            acceptable = false;
        }
        if (!acceptable) {
            throw ApiException.unsupportedMediaType();
        }
    }

    /**
     * Reads at most {@link #MAX_BODY_BYTES} (one more byte is read to detect an oversized body).
     *
     * @param in the request body stream
     * @return the bytes
     * @throws IOException when reading fails
     */
    public static byte[] readBytes(InputStream in) throws IOException {
        byte[] bytes = in.readNBytes(MAX_BODY_BYTES + 1);
        if (bytes.length > MAX_BODY_BYTES) {
            throw ApiException.invalidRequest("the request body is too large");
        }
        return bytes;
    }

    /**
     * Parses a transfer request body: a JSON object with exactly the three known properties.
     *
     * @param bytes the raw body
     * @return the request
     */
    public TransferRequest parseTransferRequest(byte[] bytes) {
        JsonNode root = readObject(bytes, TRANSFER_FIELDS);
        return new TransferRequest(
                requiredString(root, "fromAccount"),
                requiredString(root, "toAccount"),
                requiredInteger(root, "amountMinor"));
    }

    /**
     * Parses a body that must be a JSON object whose property names are all in {@code allowed}.
     *
     * @param bytes   the raw body
     * @param allowed the known property names
     * @return the object node
     */
    public JsonNode readObject(byte[] bytes, Set<String> allowed) {
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException e) {
            throw ApiException.invalidRequest("the request body is not valid UTF-8 JSON");
        }
        JsonNode root;
        try {
            root = mapper.readTree(text);
        } catch (JacksonException e) {
            // duplicate property, trailing token, syntax error: the parser's text is not returned
            throw ApiException.invalidRequest("the request body is not valid JSON");
        }
        if (root == null || root.isMissingNode()) {
            throw ApiException.invalidRequest("the request body is empty");
        }
        if (!root.isObject()) {
            throw ApiException.invalidRequest("the request body must be a JSON object");
        }
        for (String name : root.propertyNames()) {
            if (!allowed.contains(name)) {
                throw ApiException.invalidRequest("the request body contains an unknown property");
            }
        }
        return root;
    }

    /** A required property that must be a JSON string. */
    static String requiredString(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isString()) {
            throw ApiException.invalidRequest(field + " is required and must be a string");
        }
        return node.stringValue();
    }

    /** A required property that must be a JSON integer that fits a long (a string, a fraction, an exponent is invalid). */
    static long requiredInteger(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isIntegralNumber() || !node.canConvertToLong()) {
            throw ApiException.invalidRequest(field + " is required and must be an integer that fits a long");
        }
        return node.longValue();
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/web/TransferController.java`

`````java
package com.senior.pocketbank.web;

import java.io.IOException;
import java.util.function.Supplier;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.model.IdempotencyRaceException;
import com.senior.pocketbank.model.Ids;
import com.senior.pocketbank.model.PocketBankException;
import com.senior.pocketbank.model.TransferCommand;
import com.senior.pocketbank.model.TransferFailedException;
import com.senior.pocketbank.model.TransferResult;
import com.senior.pocketbank.service.TransferService;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.databind.json.JsonMapper;

/**
 * Transfers ({@code /api/v1/transfers}); architectural role: thin controller of the WEB layer. It parses the HTTP shape
 * (media type, strict JSON, header) and calls the service layer, nothing else.
 *
 * <p>Check order: media type, JSON shape, header {@code Idempotency-Key} present then valid, then the service (amount
 * range, same account, and inside its transaction the idempotency lookup, accounts, funds).
 *
 * <p>Why a catch lives here: {@code TransferService.transfer} is a declarative transaction, so after the idempotency race
 * exception left that proxy the transaction is rolled back and finished. Re-reading the key needs a NEW transaction, which
 * can only be started from outside the proxy. In this variant that "outer" caller is the controller; the other variants
 * own the same step inside their use case, because their transaction is an explicit call.
 *
 * <p>Any unexpected exception from the service is wrapped into the model's TransferFailedException, so the client sees
 * 500 {@code transfer_failed} and never an exception class or a stack.
 */
@RestController
@RequestMapping("/api/v1")
public class TransferController {

    private final TransferService transfers;
    private final StrictBodyReader reader;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param transfers the service layer's transfer service
     * @param reader    strict body reader
     * @param mapper    the single web-layer mapper
     */
    public TransferController(TransferService transfers, StrictBodyReader reader, JsonMapper mapper) {
        this.transfers = transfers;
        this.reader = reader;
        this.mapper = mapper;
    }

    /** Creates a transfer (201) or answers a replay (200 with {@code Idempotent-Replay: true}). */
    @PostMapping("/transfers")
    public ResponseEntity<String> create(
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            HttpServletRequest request) throws IOException {
        TransferRequest body = reader.readTransferRequest(request);
        String idempotencyKey = checkKey(key);
        TransferCommand command = new TransferCommand(idempotencyKey, body.fromAccount(), body.toAccount(), body.amountMinor());

        TransferResult result = guarded(() -> executeWithRaceRecovery(command));
        Responses.TransferView view = Responses.TransferView.from(result.transfer());
        if (result.replayed()) {
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).header("Idempotent-Replay", "true")
                    .body(mapper.writeValueAsString(view));
        }
        return ResponseEntity.status(201).contentType(MediaType.APPLICATION_JSON)
                .header("Location", "/api/v1/transfers/" + view.transferId())
                .body(mapper.writeValueAsString(view));
    }

    /** One stored transfer. */
    @GetMapping("/transfers/{id}")
    public ResponseEntity<String> get(@PathVariable("id") String id) {
        return Responses.ok(mapper, Responses.TransferView.from(transfers.find(id)));
    }

    private TransferResult executeWithRaceRecovery(TransferCommand command) {
        try {
            return transfers.transfer(command);
        } catch (IdempotencyRaceException race) {
            return transfers.replayAfterRace(command);
        }
    }

    /** Lets web and business failures through unchanged and wraps everything else as a transfer failure. */
    private static TransferResult guarded(Supplier<TransferResult> work) {
        try {
            return work.get();
        } catch (PocketBankException | ApiException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new TransferFailedException(e);
        }
    }

    private static String checkKey(String key) {
        if (key == null) {
            throw ApiException.idempotencyKeyRequired();
        }
        if (!Ids.isIdempotencyKey(key)) {
            throw ApiException.invalidIdempotencyKey();
        }
        return key;
    }
}
`````

## `variants/layered/src/main/java/com/senior/pocketbank/web/TransferRequest.java`

`````java
package com.senior.pocketbank.web;

/**
 * The parsed body of {@code POST /api/v1/transfers} (architectural role: request record of the web layer). It is built by
 * {@link StrictBodyReader}, never by Spring's message converter, so its strictness does not depend on a framework default.
 *
 * @param fromAccount debited account id (any text; the service answers 404 for an unknown or ill-formed id)
 * @param toAccount   credited account id
 * @param amountMinor amount in minor units (a JSON integer that fits a long)
 */
public record TransferRequest(String fromAccount, String toAccount, long amountMinor) {
}
`````

## `variants/layered/src/main/resources/application.properties`

`````properties
# PocketBank Architecture Lab, variant LAYERED (Week 06). GENERATED / NOT EXECUTED: no value here was verified by running the service.
# Every ${...} placeholder only reads the environment and has an empty or fixed default; no secret is stored in this file.
# scripts/start.sh passes the per-run database password through the environment variable PB_DB_PASSWORD only.

# ---- HTTP server ----
# Loopback only: a local lab. StartupChecks refuse any other address (ADR-014).
server.address=127.0.0.1
server.port=20601

spring.main.banner-mode=off
# The web layer answers every error in the contract body; Boot's problem details and static resources stay off.
spring.mvc.problemdetails.enabled=false
spring.web.resources.add-mappings=false
# An unmapped path reaches ApiExceptionHandler (404 not_found in the contract body): Spring 7 always raises NoHandlerFoundException.

# ---- Actuator: health only, and it must not depend on the database ----
management.endpoints.web.exposure.include=health
management.endpoint.health.show-details=never
management.health.db.enabled=false

# ---- Persistence ----
# The layered variant supports ONLY jdbc: its @Transactional service layer is tied to the JDBC transaction manager
# (ADR-003, ADR-007). StartupChecks refuse memory and unknown values.
pocketbank.persistence=jdbc

# ---- Lab mode (start.sh --lab) ----
# true exposes /lab/** (loopback only, no token). false: every method on /lab/** answers 404 not_found.
pocketbank.lab.enabled=false

# ---- Datasource (the schema of this variant is pb_layered) ----
# Boot creates the pool but Hikari connects lazily; nothing connects before the first query.
# The password comes ONLY from the environment; a blank password is refused at startup.
spring.datasource.url=${pocketbank.db.url:jdbc:postgresql://127.0.0.1:20605/pocketbank?currentSchema=pb_layered}
spring.datasource.username=${pocketbank.db.user:pocketbank_app}
spring.datasource.password=${PB_DB_PASSWORD:}
`````

## `variants/layered/src/main/resources/db/schema.sql`

`````sql
-- PocketBank Architecture Lab, layered variant: schema (idempotent). GENERATED / NOT EXECUTED.
-- Executed statement by statement by repository.SchemaInitializer when pocketbank.persistence=jdbc.
-- Tables are created in the schema selected by the JDBC URL parameter currentSchema (pb_layered).
-- Rules for this file: only full-line comments, one statement per terminating semicolon, no semicolon inside a comment or a literal.

CREATE TABLE IF NOT EXISTS accounts (
    id            text PRIMARY KEY CHECK (id ~ '^[A-Za-z0-9-]{1,32}$'),
    holder        text   NOT NULL,
    balance_minor bigint NOT NULL CHECK (balance_minor >= 0),
    opening_minor bigint NOT NULL CHECK (opening_minor >= 0)
);

-- idempotency_key carries the unique constraint transfers_idempotency_key_key (the default name PostgreSQL gives it).
-- repository.UniqueViolations recognises a violation of exactly this constraint.
CREATE TABLE IF NOT EXISTS transfers (
    id                 text PRIMARY KEY,
    idempotency_key    text   NOT NULL UNIQUE,
    request_hash       text   NOT NULL,
    from_account       text   NOT NULL REFERENCES accounts (id),
    to_account         text   NOT NULL REFERENCES accounts (id),
    amount_minor       bigint NOT NULL CHECK (amount_minor > 0),
    from_balance_minor bigint NOT NULL,
    to_balance_minor   bigint NOT NULL,
    created_at         timestamptz NOT NULL,
    CHECK (from_account <> to_account)
);

CREATE TABLE IF NOT EXISTS ledger_entries (
    id                  bigserial PRIMARY KEY,
    transfer_id         text   NOT NULL REFERENCES transfers (id),
    account_id          text   NOT NULL REFERENCES accounts (id),
    direction           text   NOT NULL CHECK (direction IN ('DEBIT', 'CREDIT')),
    amount_minor        bigint NOT NULL CHECK (amount_minor > 0),
    balance_after_minor bigint NOT NULL CHECK (balance_after_minor >= 0),
    UNIQUE (transfer_id, direction)
);

-- Transfer ids are TRF- plus the six-digit sequence value. A sequence is NOT transactional: a rolled-back transfer
-- that already took a value leaves a gap (the memory variants restore their counter, this one cannot).
CREATE SEQUENCE IF NOT EXISTS transfer_seq;
`````

## `variants/onion/src/main/java/com/senior/pocketbank/PocketBankApplication.java`

`````java
package com.senior.pocketbank;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * PocketBank Architecture Lab, ONION variant (port 20604). GENERATED / NOT EXECUTED.
 *
 * <p>This class is the only class in the root package and belongs to no ring: it only starts the container. Component
 * scanning below it finds the outer rings (infrastructure); the inner rings ({@code core}, {@code application}) carry no
 * framework annotation at all and are created by {@code infrastructure.config.AppConfig}.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class PocketBankApplication {

    /**
     * Starts the application.
     *
     * @param args command line arguments (for example {@code --pocketbank.lab.enabled=true})
     */
    public static void main(String[] args) {
        SpringApplication.run(PocketBankApplication.class, args);
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/application/AccountApplicationService.java`

`````java
package com.senior.pocketbank.application;

import java.util.List;

import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.LedgerEntry;
import com.senior.pocketbank.core.repository.AccountRepository;
import com.senior.pocketbank.core.repository.LedgerRepository;
import com.senior.pocketbank.core.repository.UnitOfWork;

/**
 * Application service (second ring): the read use cases for accounts and their ledgers. Reads run in a read-only unit of
 * work so one request sees one consistent state; they use the same repository interfaces as the transfer.
 */
public final class AccountApplicationService {

    private final UnitOfWork unitOfWork;
    private final AccountRepository accounts;
    private final LedgerRepository ledger;

    /**
     * Creates the service.
     *
     * @param unitOfWork transaction boundary, an interface of the domain ring
     * @param accounts   account persistence interface
     * @param ledger     ledger persistence interface
     */
    public AccountApplicationService(UnitOfWork unitOfWork, AccountRepository accounts, LedgerRepository ledger) {
        this.unitOfWork = unitOfWork;
        this.accounts = accounts;
        this.ledger = ledger;
    }

    /**
     * Lists all accounts.
     *
     * @return the accounts ordered by id
     */
    public List<AccountView> list() {
        return unitOfWork.inReadOnlyTransaction(
                () -> accounts.findAll().stream().map(AccountApplicationService::toAccountView).toList());
    }

    /**
     * Reads one account.
     *
     * @param id the account id, any text
     * @return the account
     * @throws InvalidInputException when the id is malformed
     * @throws NotFoundException     when no such account exists
     */
    public AccountView get(String id) {
        requireValidId(id);
        return unitOfWork.inReadOnlyTransaction(() -> accounts.findById(id)
                .map(AccountApplicationService::toAccountView)
                .orElseThrow(NotFoundException::account));
    }

    /**
     * Reads the ledger of one account.
     *
     * @param id the account id, any text
     * @return the ledger lines, oldest first
     * @throws InvalidInputException when the id is malformed
     * @throws NotFoundException     when no such account exists
     */
    public LedgerView ledger(String id) {
        requireValidId(id);
        return unitOfWork.inReadOnlyTransaction(() -> {
            if (accounts.findById(id).isEmpty()) {
                throw NotFoundException.account();
            }
            List<LedgerEntryView> entries = ledger.findByAccount(id).stream()
                    .map(AccountApplicationService::toEntryView)
                    .toList();
            return new LedgerView(id, entries);
        });
    }

    private static void requireValidId(String id) {
        if (!Account.isValidId(id)) {
            throw InvalidInputException.invalidAccountId();
        }
    }

    private static AccountView toAccountView(Account account) {
        return new AccountView(account.id(), account.holder(), Account.CURRENCY, account.balanceMinor());
    }

    private static LedgerEntryView toEntryView(LedgerEntry entry) {
        return new LedgerEntryView(entry.transferId(), entry.direction().name(), entry.amountMinor(),
                entry.balanceAfterMinor());
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/application/AccountView.java`

`````java
package com.senior.pocketbank.application;

/**
 * Application ring DTO: an account as the outside world sees it (component order = contract field order).
 *
 * @param id           account id
 * @param holder       holder name
 * @param currency     always {@code INR}
 * @param balanceMinor balance in minor units
 */
public record AccountView(String id, String holder, String currency, long balanceMinor) {
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/application/ApplicationException.java`

`````java
package com.senior.pocketbank.application;

/**
 * Application ring: base of every failure the application services report to their callers. It carries the stable error
 * {@code code} of the HTTP contract and a client-safe message; it does NOT carry an HTTP status (that is the web adapter's
 * decision, made by one mapping over the four subclasses). The hierarchy is sealed so the mapping is exhaustive.
 */
public abstract sealed class ApplicationException extends RuntimeException
        permits InvalidInputException, NotFoundException, RuleViolationException, TransferFailedException {

    private static final long serialVersionUID = 1L;

    private final String code;

    /**
     * Creates the exception.
     *
     * @param code    stable machine-readable error code
     * @param message client-safe text
     */
    protected ApplicationException(String code, String message) {
        super(message);
        this.code = code;
    }

    /**
     * Creates the exception with a cause (kept for the server log, never shown to clients).
     *
     * @param code    stable machine-readable error code
     * @param message client-safe text
     * @param cause   the underlying failure
     */
    protected ApplicationException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    /**
     * The error code of the contract.
     *
     * @return for example {@code insufficient_funds}
     */
    public String code() {
        return code;
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/application/AuditApplicationService.java`

`````java
package com.senior.pocketbank.application;

import java.util.List;

import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.LedgerEntry;
import com.senior.pocketbank.core.repository.AccountRepository;
import com.senior.pocketbank.core.repository.LedgerRepository;
import com.senior.pocketbank.core.repository.TransferRepository;
import com.senior.pocketbank.core.repository.UnitOfWork;

/**
 * Application service (second ring): the books check. It reads inside one read-only unit of work, so a transfer that is
 * half applied in another thread can never make the books look unbalanced.
 */
public final class AuditApplicationService {

    private final UnitOfWork unitOfWork;
    private final AccountRepository accounts;
    private final TransferRepository transfers;
    private final LedgerRepository ledger;

    /**
     * Creates the service.
     *
     * @param unitOfWork transaction boundary, an interface of the domain ring
     * @param accounts   account persistence interface
     * @param transfers  transfer persistence interface
     * @param ledger     ledger persistence interface
     */
    public AuditApplicationService(UnitOfWork unitOfWork, AccountRepository accounts, TransferRepository transfers,
                                   LedgerRepository ledger) {
        this.unitOfWork = unitOfWork;
        this.accounts = accounts;
        this.transfers = transfers;
        this.ledger = ledger;
    }

    /**
     * Computes the audit summary. {@code balanced} is true when the balances add up to the opening total, the ledger has
     * exactly two lines per transfer, and every account satisfies {@code opening + credits - debits == balance}.
     *
     * @return the summary
     */
    public AuditSummary summary() {
        return unitOfWork.inReadOnlyTransaction(() -> {
            List<Account> all = accounts.findAll();
            long total = 0;
            long opening = 0;
            boolean everyAccountAddsUp = true;
            for (Account account : all) {
                long credits = 0;
                long debits = 0;
                for (LedgerEntry entry : ledger.findByAccount(account.id())) {
                    if (entry.direction() == LedgerEntry.Direction.CREDIT) {
                        credits += entry.amountMinor();
                    } else {
                        debits += entry.amountMinor();
                    }
                }
                if (account.openingMinor() + credits - debits != account.balanceMinor()) {
                    everyAccountAddsUp = false;
                }
                total += account.balanceMinor();
                opening += account.openingMinor();
            }
            long transferCount = transfers.count();
            long entryCount = ledger.count();
            boolean balanced = total == opening && entryCount == 2 * transferCount && everyAccountAddsUp;
            return new AuditSummary(all.size(), total, opening, balanced, transferCount, entryCount);
        });
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/application/AuditSummary.java`

`````java
package com.senior.pocketbank.application;

/**
 * Application ring DTO: the result of the books check (component order = contract field order).
 *
 * @param accounts          number of accounts
 * @param totalMinor        sum of all balances
 * @param openingTotalMinor sum of all opening balances
 * @param balanced          true when the totals match, the ledger has two lines per transfer, and for every account
 *                          {@code opening + credits - debits == balance}
 * @param transfers         number of stored transfers
 * @param ledgerEntries     number of ledger lines
 */
public record AuditSummary(int accounts, long totalMinor, long openingTotalMinor, boolean balanced, long transfers,
                           long ledgerEntries) {
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/application/FailureView.java`

`````java
package com.senior.pocketbank.application;

/**
 * Application ring DTO: the answer of arming a failure point.
 *
 * @param failureAt the failure point now armed ({@code NONE}, {@code AFTER_DEBIT} or {@code AFTER_CREDIT})
 */
public record FailureView(String failureAt) {
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/application/FaultSwitch.java`

`````java
package com.senior.pocketbank.application;

import com.senior.pocketbank.core.repository.FailurePoint;

/**
 * Application ring port: the lab's remote control of the failure-injection seam. The application ring owns this small
 * interface so the web adapter can arm a failure through the application service without ever touching the lab bean that
 * implements both this switch and the domain ring's {@code FaultPoint}.
 */
public interface FaultSwitch {

    /**
     * The armed point.
     *
     * @return the current failure point, {@code NONE} when nothing is armed
     */
    FailurePoint current();

    /**
     * Arms a point.
     *
     * @param point the point to arm, {@code NONE} disarms
     */
    void arm(FailurePoint point);
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/application/InvalidInputException.java`

`````java
package com.senior.pocketbank.application;

/** Application ring: the caller's input is malformed (answered 400 by the web adapter). */
public final class InvalidInputException extends ApplicationException {

    private static final long serialVersionUID = 1L;

    private InvalidInputException(String code, String message) {
        super(code, message);
    }

    /** The Idempotency-Key header is missing. */
    public static InvalidInputException idempotencyKeyRequired() {
        return new InvalidInputException("idempotency_key_required", "the Idempotency-Key header is required");
    }

    /** The Idempotency-Key does not match {@code ^[A-Za-z0-9._-]{8,64}$}. */
    public static InvalidInputException invalidIdempotencyKey() {
        return new InvalidInputException("invalid_idempotency_key",
                "the Idempotency-Key must be 8 to 64 characters of letters, digits, dot, underscore or hyphen");
    }

    /** An account id does not match {@code ^[A-Za-z0-9-]{1,32}$}. */
    public static InvalidInputException invalidAccountId() {
        return new InvalidInputException("invalid_account_id",
                "the account id must be 1 to 32 characters of letters, digits or hyphen");
    }

    /** The request is malformed in any other way (body shape, lab parameter). */
    public static InvalidInputException invalidRequest() {
        return new InvalidInputException("invalid_request", "the request is invalid");
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/application/LabApplicationService.java`

`````java
package com.senior.pocketbank.application;

import com.senior.pocketbank.core.repository.FailurePoint;
import com.senior.pocketbank.core.repository.FixtureRepository;
import com.senior.pocketbank.core.repository.UnitOfWork;

/**
 * Application service (second ring): the lab use cases (reset, arm a failure point, describe the running variant). The web
 * adapter exposes them only when lab mode is on. It also states, in one constant, where this variant places its
 * transaction boundary (the lesson of the week).
 */
public final class LabApplicationService {

    /** The variant name reported by {@code /lab/info}. */
    public static final String VARIANT = "onion";

    /** Where the transaction boundary lives in this variant. */
    public static final String TRANSACTION_PLACEMENT =
            "application service uses the UnitOfWork interface owned by the domain ring";

    private final UnitOfWork unitOfWork;
    private final FixtureRepository fixture;
    private final FaultSwitch faults;
    private final String persistence;
    private final boolean labEnabled;

    /**
     * Creates the service.
     *
     * @param unitOfWork  transaction boundary, an interface of the domain ring
     * @param fixture     the demo-state reset of the active persistence adapter
     * @param faults      remote control of the failure-injection seam
     * @param persistence the active persistence adapter name, {@code jdbc} or {@code memory}
     * @param labEnabled  whether lab mode is on
     */
    public LabApplicationService(UnitOfWork unitOfWork, FixtureRepository fixture, FaultSwitch faults,
                                 String persistence, boolean labEnabled) {
        this.unitOfWork = unitOfWork;
        this.fixture = fixture;
        this.faults = faults;
        this.persistence = persistence;
        this.labEnabled = labEnabled;
    }

    /**
     * Restores the demo state and disarms the failure point.
     *
     * @return the reset result
     */
    public ResetResult reset() {
        int accounts = unitOfWork.inTransaction(fixture::reset);
        faults.arm(FailurePoint.NONE);
        return new ResetResult("reset", accounts);
    }

    /**
     * Arms a failure point by name.
     *
     * @param at {@code NONE}, {@code AFTER_DEBIT} or {@code AFTER_CREDIT}; anything else (or null) is refused and leaves
     *           the armed point unchanged
     * @return the point now armed
     * @throws InvalidInputException for an unknown name
     */
    public FailureView armFailure(String at) {
        if (at == null) {
            throw InvalidInputException.invalidRequest();
        }
        FailurePoint point;
        try {
            point = FailurePoint.valueOf(at);
        } catch (IllegalArgumentException e) {
            throw InvalidInputException.invalidRequest();
        }
        faults.arm(point);
        return new FailureView(point.name());
    }

    /**
     * Describes the running variant.
     *
     * @return the lab info
     */
    public LabInfo info() {
        return new LabInfo(VARIANT, persistence, TRANSACTION_PLACEMENT, faults.current().name(), labEnabled);
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/application/LabInfo.java`

`````java
package com.senior.pocketbank.application;

/**
 * Application ring DTO: what {@code GET /lab/info} reports (component order = contract field order).
 *
 * @param variant              always {@code onion}
 * @param persistence          {@code jdbc} or {@code memory}
 * @param transactionPlacement where the transaction boundary lives in this variant
 * @param failureAt            the armed failure point name, {@code NONE} when nothing is armed
 * @param labEnabled           whether lab mode is on
 */
public record LabInfo(String variant, String persistence, String transactionPlacement, String failureAt,
                      boolean labEnabled) {
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/application/LedgerEntryView.java`

`````java
package com.senior.pocketbank.application;

/**
 * Application ring DTO: one ledger line (component order = contract field order).
 *
 * @param transferId        the transfer that wrote the line
 * @param direction         {@code DEBIT} or {@code CREDIT}
 * @param amountMinor       amount in minor units
 * @param balanceAfterMinor account balance after the line
 */
public record LedgerEntryView(String transferId, String direction, long amountMinor, long balanceAfterMinor) {
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/application/LedgerView.java`

`````java
package com.senior.pocketbank.application;

import java.util.List;

/**
 * Application ring DTO: the ledger of one account, oldest line first.
 *
 * @param accountId the account
 * @param entries   its ledger lines in the order they were written
 */
public record LedgerView(String accountId, List<LedgerEntryView> entries) {
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/application/NotFoundException.java`

`````java
package com.senior.pocketbank.application;

/** Application ring: a named resource does not exist (answered 404 by the web adapter). */
public final class NotFoundException extends ApplicationException {

    private static final long serialVersionUID = 1L;

    private NotFoundException(String code, String message) {
        super(code, message);
    }

    /** No account with the given id. */
    public static NotFoundException account() {
        return new NotFoundException("account_not_found", "no such account");
    }

    /** No transfer with the given id. */
    public static NotFoundException transfer() {
        return new NotFoundException("transfer_not_found", "no such transfer");
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/application/ResetResult.java`

`````java
package com.senior.pocketbank.application;

/**
 * Application ring DTO: the answer of a lab reset (component order = contract field order).
 *
 * @param status   always {@code reset}
 * @param accounts number of demo accounts restored
 */
public record ResetResult(String status, int accounts) {
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/application/RuleViolationException.java`

`````java
package com.senior.pocketbank.application;

/** Application ring: a well-formed request breaks a business rule (answered 422 by the web adapter). */
public final class RuleViolationException extends ApplicationException {

    private static final long serialVersionUID = 1L;

    private RuleViolationException(String code, String message) {
        super(code, message);
    }

    /** Amount outside 1..100000000 minor units. */
    public static RuleViolationException invalidAmount() {
        return new RuleViolationException("invalid_amount", "the amount must be between 1 and 100000000 minor units");
    }

    /** Source and target are the same account. */
    public static RuleViolationException sameAccount() {
        return new RuleViolationException("same_account", "the source and target accounts must differ");
    }

    /** The source balance is below the amount. */
    public static RuleViolationException insufficientFunds() {
        return new RuleViolationException("insufficient_funds", "the source account balance is below the amount");
    }

    /** The idempotency key was already used for a different request. */
    public static RuleViolationException idempotencyKeyReused() {
        return new RuleViolationException("idempotency_key_reused",
                "the Idempotency-Key was already used for a different request");
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/application/TransferApplicationService.java`

`````java
package com.senior.pocketbank.application;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.DomainException;
import com.senior.pocketbank.core.model.InsufficientFundsException;
import com.senior.pocketbank.core.model.InvalidAmountException;
import com.senior.pocketbank.core.model.SameAccountException;
import com.senior.pocketbank.core.model.Transfer;
import com.senior.pocketbank.core.repository.AccountRepository;
import com.senior.pocketbank.core.repository.DuplicateIdempotencyKeyException;
import com.senior.pocketbank.core.repository.FailurePoint;
import com.senior.pocketbank.core.repository.FaultPoint;
import com.senior.pocketbank.core.repository.LedgerRepository;
import com.senior.pocketbank.core.repository.TransferRepository;
import com.senior.pocketbank.core.repository.UnitOfWork;
import com.senior.pocketbank.core.service.IdempotencyHasher;
import com.senior.pocketbank.core.service.TransferDomainService;

/**
 * Application service (second ring): orchestrates the transfer use case. TRANSACTION PLACEMENT: this class opens the unit
 * of work around the whole use case through the {@link UnitOfWork} interface that the domain ring owns; it has no
 * annotation and no transaction manager. The business rules themselves live in {@link TransferDomainService}.
 *
 * <p>Order of checks (identical in all variants): key present, key valid, amount range, same account (all before the
 * transaction), then INSIDE it: idempotency lookup, source account, target account, funds, apply. A rejected request stores
 * nothing, so its key stays free.
 */
public final class TransferApplicationService {

    private static final Pattern KEY_PATTERN = Pattern.compile("^[A-Za-z0-9._-]{8,64}$");
    private static final String STATUS_COMPLETED = "COMPLETED";

    private final TransferDomainService domain;
    private final UnitOfWork unitOfWork;
    private final AccountRepository accounts;
    private final TransferRepository transfers;
    private final LedgerRepository ledger;
    private final FaultPoint faults;
    private final Clock clock;

    /**
     * Creates the service (the composition root of the outer ring supplies every collaborator).
     *
     * @param domain     the transfer rules
     * @param unitOfWork the transaction boundary, an interface of the domain ring
     * @param accounts   account persistence interface
     * @param transfers  transfer persistence interface
     * @param ledger     ledger persistence interface
     * @param faults     failure-injection seam
     * @param clock      time source
     */
    public TransferApplicationService(TransferDomainService domain, UnitOfWork unitOfWork, AccountRepository accounts,
                                      TransferRepository transfers, LedgerRepository ledger, FaultPoint faults,
                                      Clock clock) {
        this.domain = domain;
        this.unitOfWork = unitOfWork;
        this.accounts = accounts;
        this.transfers = transfers;
        this.ledger = ledger;
        this.faults = faults;
        this.clock = clock;
    }

    /**
     * Executes a transfer, or answers a replay of an earlier identical request.
     *
     * @param command the request
     * @return the transfer and whether it was a replay
     * @throws ApplicationException for every expected failure; any unexpected failure arrives as
     *                              {@link TransferFailedException} after the unit of work rolled back
     */
    public TransferResult transfer(TransferCommand command) {
        try {
            return execute(command);
        } catch (ApplicationException e) {
            throw e;
        } catch (DomainException e) {
            throw translate(e);
        } catch (RuntimeException e) {
            throw new TransferFailedException(e);
        }
    }

    /**
     * Reads one stored transfer.
     *
     * @param transferId the transfer id, any text
     * @return the transfer
     * @throws NotFoundException when the id is ill-formed or unknown
     */
    public TransferView get(String transferId) {
        if (!Transfer.isValidId(transferId)) {
            throw NotFoundException.transfer();
        }
        return unitOfWork.inReadOnlyTransaction(() -> transfers.findById(transferId)
                .map(TransferApplicationService::toView)
                .orElseThrow(NotFoundException::transfer));
    }

    private TransferResult execute(TransferCommand command) {
        String key = requireValidKey(command.idempotencyKey());
        domain.validateRequest(command.fromAccount(), command.toAccount(), command.amountMinor());
        String hash = IdempotencyHasher.fingerprint(command.fromAccount(), command.toAccount(), command.amountMinor());
        try {
            return unitOfWork.inTransaction(() -> applyOrReplay(command, key, hash));
        } catch (DuplicateIdempotencyKeyException raced) {
            // Two requests with the same key ran at once; the other one committed first and this unit of work was rolled
            // back. Read the winner in a fresh unit of work and answer as a replay (or a reuse), never as a 500.
            return unitOfWork.inTransaction(() -> replayAfterRace(key, hash));
        }
    }

    private TransferResult applyOrReplay(TransferCommand command, String key, String hash) {
        Optional<Transfer> existing = transfers.findByIdempotencyKey(key);
        if (existing.isPresent()) {
            return outcomeOfExistingKey(existing.get(), hash);
        }
        List<Account> locked = accounts.lockForTransfer(command.fromAccount(), command.toAccount());
        // A request with the same key may have committed while this one waited for the account locks (read committed:
        // the lookup above could not see it, the locked rows already reflect it). Look again, so that a replay still wins
        // over "insufficient funds" of the later state, exactly as it does without concurrency.
        Optional<Transfer> committedMeanwhile = transfers.findByIdempotencyKey(key);
        if (committedMeanwhile.isPresent()) {
            return outcomeOfExistingKey(committedMeanwhile.get(), hash);
        }
        Account source = pick(locked, command.fromAccount());
        Account target = pick(locked, command.toAccount());

        TransferDomainService.Plan plan = domain.plan(source, target, command.amountMinor());
        String transferId = transfers.nextTransferId();
        Transfer transfer = domain.transferOf(transferId, key, hash, plan, now());

        transfers.save(transfer);
        accounts.save(plan.source());
        ledger.append(domain.debitEntry(transfer));
        faults.reach(FailurePoint.AFTER_DEBIT);
        accounts.save(plan.target());
        ledger.append(domain.creditEntry(transfer));
        faults.reach(FailurePoint.AFTER_CREDIT);
        return new TransferResult(toView(transfer), false);
    }

    private TransferResult replayAfterRace(String key, String hash) {
        Transfer winner = transfers.findByIdempotencyKey(key)
                .orElseThrow(() -> new IllegalStateException("a duplicate key was reported but no transfer holds it"));
        return outcomeOfExistingKey(winner, hash);
    }

    /** The same request replays the stored transfer; a different request must not reuse the key. */
    private static TransferResult outcomeOfExistingKey(Transfer stored, String hash) {
        if (!stored.requestHash().equals(hash)) {
            throw RuleViolationException.idempotencyKeyReused();
        }
        return new TransferResult(toView(stored), true);
    }

    private static Account pick(List<Account> locked, String id) {
        for (Account account : locked) {
            if (account.id().equals(id)) {
                return account;
            }
        }
        throw NotFoundException.account();
    }

    private static String requireValidKey(String key) {
        if (key == null) {
            throw InvalidInputException.idempotencyKeyRequired();
        }
        if (!KEY_PATTERN.matcher(key).matches()) {
            throw InvalidInputException.invalidIdempotencyKey();
        }
        return key;
    }

    /** The one place where a domain rule violation becomes an application error. */
    private static ApplicationException translate(DomainException e) {
        if (e instanceof InvalidAmountException) {
            return RuleViolationException.invalidAmount();
        }
        if (e instanceof SameAccountException) {
            return RuleViolationException.sameAccount();
        }
        if (e instanceof InsufficientFundsException) {
            return RuleViolationException.insufficientFunds();
        }
        return new TransferFailedException(e);
    }

    private String now() {
        return Instant.now(clock).truncatedTo(ChronoUnit.SECONDS).toString();
    }

    private static TransferView toView(Transfer t) {
        return new TransferView(t.id(), t.fromAccount(), t.toAccount(), t.amountMinor(), STATUS_COMPLETED,
                t.fromBalanceMinor(), t.toBalanceMinor(), t.createdAt());
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/application/TransferCommand.java`

`````java
package com.senior.pocketbank.application;

import java.util.Objects;

/**
 * Application ring DTO: the request to move money. The web adapter fills it from HTTP; nothing here is HTTP-specific.
 *
 * @param idempotencyKey the raw Idempotency-Key header value, or null when the header was absent
 * @param fromAccount    debited account id
 * @param toAccount      credited account id
 * @param amountMinor    amount in minor units
 */
public record TransferCommand(String idempotencyKey, String fromAccount, String toAccount, long amountMinor) {

    /** Both account ids are required (the key may be null: its absence is a business answer, not a programming error). */
    public TransferCommand {
        Objects.requireNonNull(fromAccount, "fromAccount");
        Objects.requireNonNull(toAccount, "toAccount");
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/application/TransferFailedException.java`

`````java
package com.senior.pocketbank.application;

/**
 * Application ring: the transfer failed unexpectedly (an injected failure, a database error, a bug) AFTER the unit of work
 * rolled everything back. Answered 500 {@code transfer_failed}; the cause is for the server log only.
 */
public final class TransferFailedException extends ApplicationException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param cause the underlying failure, never shown to clients
     */
    public TransferFailedException(Throwable cause) {
        super("transfer_failed", "the transfer could not be completed and was rolled back", cause);
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/application/TransferResult.java`

`````java
package com.senior.pocketbank.application;

/**
 * Application ring DTO: what a transfer request produced.
 *
 * @param transfer the transfer (new or the stored one of a replay)
 * @param replayed true when the key was already used for the same request and no money moved this time
 */
public record TransferResult(TransferView transfer, boolean replayed) {
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/application/TransferView.java`

`````java
package com.senior.pocketbank.application;

/**
 * Application ring DTO: a transfer as the outside world sees it. The component ORDER is the field order of the HTTP
 * contract (the web adapter serialises records in declaration order).
 *
 * @param transferId       {@code TRF-} plus six digits
 * @param fromAccount      debited account id
 * @param toAccount        credited account id
 * @param amountMinor      amount in minor units
 * @param status           always {@code COMPLETED}
 * @param fromBalanceMinor balance of the debited account after the transfer
 * @param toBalanceMinor   balance of the credited account after the transfer
 * @param createdAt        UTC ISO-8601 instant with seconds
 */
public record TransferView(String transferId, String fromAccount, String toAccount, long amountMinor, String status,
                           long fromBalanceMinor, long toBalanceMinor, String createdAt) {
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/core/model/Account.java`

`````java
package com.senior.pocketbank.core.model;

import java.util.regex.Pattern;

/**
 * Domain model (centre ring): a bank account with its balance in minor units (1 INR = 100 minor units).
 *
 * <p>The record is immutable: "changing" a balance produces a new {@code Account}. It refuses to exist in an invalid state
 * (negative balance, malformed id), so a rule violation can never be persisted by accident. It knows nothing about
 * persistence, transactions or HTTP.
 *
 * @param id           account id, {@code ^[A-Za-z0-9-]{1,32}$}
 * @param holder       account holder name (fictional)
 * @param balanceMinor current balance in minor units, never negative
 * @param openingMinor opening balance in minor units, the baseline of the audit
 */
public record Account(String id, String holder, long balanceMinor, long openingMinor) {

    /** The only currency of the lab. */
    public static final String CURRENCY = "INR";

    private static final Pattern ID_PATTERN = Pattern.compile("^[A-Za-z0-9-]{1,32}$");

    /** Validates the invariants. */
    public Account {
        if (!isValidId(id)) {
            throw new IllegalArgumentException("account id does not match the account id pattern");
        }
        if (holder == null || holder.isBlank()) {
            throw new IllegalArgumentException("holder must not be blank");
        }
        if (balanceMinor < 0) {
            throw new IllegalArgumentException("balance must not be negative");
        }
        if (openingMinor < 0) {
            throw new IllegalArgumentException("opening balance must not be negative");
        }
    }

    /**
     * Tells whether a text is a well-formed account id.
     *
     * @param candidate any text, may be null
     * @return true when it matches {@code ^[A-Za-z0-9-]{1,32}$}
     */
    public static boolean isValidId(String candidate) {
        return candidate != null && ID_PATTERN.matcher(candidate).matches();
    }

    /**
     * Returns a copy with another balance.
     *
     * @param newBalanceMinor the new balance, not negative
     * @return the new account value
     */
    public Account withBalance(long newBalanceMinor) {
        return new Account(id, holder, newBalanceMinor, openingMinor);
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/core/model/DemoAccounts.java`

`````java
package com.senior.pocketbank.core.model;

import java.util.List;

/**
 * Domain model (centre ring): the fixed demo accounts of the lab (fictional holders, invented money). Both persistence
 * adapters seed and reset to exactly this fixture, so the business story "Asha pays Bala INR 100.00" works on either.
 */
public final class DemoAccounts {

    /** Opening balance of every demo account: INR 1,000.00. */
    public static final long OPENING_MINOR = 100_000L;

    private DemoAccounts() {
    }

    /**
     * The demo accounts ordered by id.
     *
     * @return {@code ACC-A} (Asha Rao) and {@code ACC-B} (Bala Iyer), each with 100000 minor units
     */
    public static List<Account> fixture() {
        return List.of(
                new Account("ACC-A", "Asha Rao", OPENING_MINOR, OPENING_MINOR),
                new Account("ACC-B", "Bala Iyer", OPENING_MINOR, OPENING_MINOR));
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/core/model/DomainException.java`

`````java
package com.senior.pocketbank.core.model;

/**
 * Domain model (centre ring): base of the business-rule violations raised by the domain service. The domain says WHAT rule
 * failed; the application ring translates it into an application exception, and the outer ring into an HTTP status. The
 * message is for logs and tests, never for clients.
 */
public abstract class DomainException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message diagnostic text without any client data
     */
    protected DomainException(String message) {
        super(message);
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/core/model/InsufficientFundsException.java`

`````java
package com.senior.pocketbank.core.model;

/** Domain model (centre ring): the source balance is below the amount (a transfer of exactly the balance is allowed). */
public final class InsufficientFundsException extends DomainException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param accountId    the account that cannot cover the amount
     * @param balanceMinor its balance
     * @param amountMinor the requested amount
     */
    public InsufficientFundsException(String accountId, long balanceMinor, long amountMinor) {
        super("account " + accountId + " holds " + balanceMinor + " and cannot cover " + amountMinor);
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/core/model/InvalidAmountException.java`

`````java
package com.senior.pocketbank.core.model;

/** Domain model (centre ring): the amount is outside 1..100000000 minor units. */
public final class InvalidAmountException extends DomainException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param amountMinor the rejected amount
     */
    public InvalidAmountException(long amountMinor) {
        super("amount " + amountMinor + " is outside the allowed range");
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/core/model/LedgerEntry.java`

`````java
package com.senior.pocketbank.core.model;

/**
 * Domain model (centre ring): one line of the double-entry ledger. A transfer writes exactly two lines, one DEBIT on the
 * source account and one CREDIT on the target account.
 *
 * @param transferId        the transfer that wrote the line
 * @param accountId         the account the line belongs to
 * @param direction         DEBIT or CREDIT
 * @param amountMinor       the amount in minor units, positive
 * @param balanceAfterMinor the account balance right after the line was applied
 */
public record LedgerEntry(String transferId, String accountId, Direction direction, long amountMinor,
                          long balanceAfterMinor) {

    /** Side of a ledger line. */
    public enum Direction {
        /** Money leaves the account. */
        DEBIT,
        /** Money enters the account. */
        CREDIT
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/core/model/SameAccountException.java`

`````java
package com.senior.pocketbank.core.model;

/** Domain model (centre ring): source and target of a transfer are the same account. */
public final class SameAccountException extends DomainException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param accountId the account that was named twice
     */
    public SameAccountException(String accountId) {
        super("source and target are both " + accountId);
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/core/model/Transfer.java`

`````java
package com.senior.pocketbank.core.model;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Domain model (centre ring): a completed money transfer between two accounts, as it is stored and replayed.
 *
 * <p>{@code idempotencyKey} and {@code requestHash} live with the transfer: the key makes a retry find the stored
 * transfer, the hash tells a true replay from a reuse of the key for a different request.
 *
 * @param id                transfer id {@code TRF-} plus six digits
 * @param idempotencyKey    the client's key, unique over all transfers
 * @param requestHash       SHA-256 fingerprint of {@code from|to|amount}
 * @param fromAccount       debited account id
 * @param toAccount         credited account id
 * @param amountMinor       moved amount in minor units, positive
 * @param fromBalanceMinor  balance of the debited account after the transfer
 * @param toBalanceMinor    balance of the credited account after the transfer
 * @param createdAt         UTC ISO-8601 instant with seconds, for example {@code 2026-01-01T10:00:00Z}
 */
public record Transfer(String id, String idempotencyKey, String requestHash, String fromAccount, String toAccount,
                       long amountMinor, long fromBalanceMinor, long toBalanceMinor, String createdAt) {

    private static final Pattern ID_PATTERN = Pattern.compile("^TRF-[0-9]{6}$");

    /**
     * Formats a sequence number as a transfer id.
     *
     * @param sequence the number, from 1
     * @return {@code TRF-000001} for 1
     */
    public static String idFor(long sequence) {
        return String.format(Locale.ROOT, "TRF-%06d", sequence);
    }

    /**
     * Tells whether a text is a well-formed transfer id.
     *
     * @param candidate any text, may be null
     * @return true when it matches {@code ^TRF-[0-9]{6}$}
     */
    public static boolean isValidId(String candidate) {
        return candidate != null && ID_PATTERN.matcher(candidate).matches();
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/core/repository/AccountRepository.java`

`````java
package com.senior.pocketbank.core.repository;

import java.util.List;
import java.util.Optional;

import com.senior.pocketbank.core.model.Account;

/**
 * Domain-services ring: the persistence interface for accounts. The INTERFACE belongs to the inner ring, the
 * implementations (JDBC, memory) belong to the outer ring: that is the inversion at the heart of the onion.
 */
public interface AccountRepository {

    /**
     * All accounts.
     *
     * @return the accounts ordered by id
     */
    List<Account> findAll();

    /**
     * One account.
     *
     * @param id the account id, any text (an id that matches no account is simply absent)
     * @return the account, or empty
     */
    Optional<Account> findById(String id);

    /**
     * Reads and locks the two accounts of a transfer for the rest of the unit of work. Implementations lock in ASCENDING
     * id order whatever the argument order, so two opposite transfers can never wait for each other (no deadlock).
     *
     * @param firstId  one account id
     * @param secondId the other account id (different from the first)
     * @return the accounts that exist among the two, ordered by id (zero, one or two elements)
     */
    List<Account> lockForTransfer(String firstId, String secondId);

    /**
     * Stores the new state of an existing account (its balance).
     *
     * @param account the account to store
     */
    void save(Account account);
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/core/repository/DuplicateIdempotencyKeyException.java`

`````java
package com.senior.pocketbank.core.repository;

/**
 * Domain-services ring: raised by {@link TransferRepository#save} when the idempotency key is already stored. It is part of
 * the repository contract (not a JDBC exception): the JDBC adapter translates its unique-key violation into this type, the
 * memory adapter raises it on a duplicate, and the application service answers the loser of a race as a replay.
 */
public final class DuplicateIdempotencyKeyException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception (the key is deliberately not part of the message). */
    public DuplicateIdempotencyKeyException() {
        super("an idempotency key is already stored");
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/core/repository/FailurePoint.java`

`````java
package com.senior.pocketbank.core.repository;

/** Domain-services ring: where an injected failure may strike (see {@link FaultPoint}). */
public enum FailurePoint {
    /** Nothing is armed. */
    NONE,
    /** After the debit side was applied and before the credit side. */
    AFTER_DEBIT,
    /** After both sides and both ledger lines were applied, before the transaction commits. */
    AFTER_CREDIT
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/core/repository/FaultPoint.java`

`````java
package com.senior.pocketbank.core.repository;

/**
 * Domain-services ring: the failure-injection seam (ADR-011). The transfer code calls {@link #reach} at the two injection
 * points; the lab bean of the outer ring throws when that point is armed. In production wiring nothing is ever armed.
 */
@FunctionalInterface
public interface FaultPoint {

    /**
     * Called by the transfer code when it reaches a point. May throw a {@link RuntimeException} to simulate a crash.
     *
     * @param point the point reached
     */
    void reach(FailurePoint point);
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/core/repository/FixtureRepository.java`

`````java
package com.senior.pocketbank.core.repository;

/**
 * Domain-services ring: the lab's way to return to the demo state. Only the lab application service calls it. The seam is
 * here (and not a concrete class of an adapter) so the application ring can reset whichever adapter is active.
 */
public interface FixtureRepository {

    /**
     * Restores the demo accounts to their opening balances and deletes all transfers, ledger lines and stored idempotency
     * keys; the transfer sequence restarts at 1. Call it inside a unit of work.
     *
     * @return the number of demo accounts
     */
    int reset();
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/core/repository/LedgerRepository.java`

`````java
package com.senior.pocketbank.core.repository;

import java.util.List;

import com.senior.pocketbank.core.model.LedgerEntry;

/** Domain-services ring: the persistence interface for the append-only ledger. */
public interface LedgerRepository {

    /**
     * Appends one line.
     *
     * @param entry the line; its transfer must already be stored in the same unit of work
     */
    void append(LedgerEntry entry);

    /**
     * The lines of one account.
     *
     * @param accountId the account id
     * @return the lines in the order they were written (oldest first)
     */
    List<LedgerEntry> findByAccount(String accountId);

    /**
     * Counts all lines.
     *
     * @return the number of ledger lines of all accounts
     */
    long count();
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/core/repository/TransferRepository.java`

`````java
package com.senior.pocketbank.core.repository;

import java.util.Optional;

import com.senior.pocketbank.core.model.Transfer;

/**
 * Domain-services ring: the persistence interface for transfers, including the idempotency lookup (the stored transfer IS
 * the idempotency record).
 */
public interface TransferRepository {

    /**
     * Finds the transfer stored for an idempotency key.
     *
     * @param idempotencyKey the client's key
     * @return the transfer, or empty when the key was never used successfully
     */
    Optional<Transfer> findByIdempotencyKey(String idempotencyKey);

    /**
     * Finds a transfer by id.
     *
     * @param transferId the transfer id, any text
     * @return the transfer, or empty
     */
    Optional<Transfer> findById(String transferId);

    /**
     * Takes the next transfer id of the sequence ({@code TRF-000001}, ...). Only call it inside a unit of work.
     *
     * @return the new id
     */
    String nextTransferId();

    /**
     * Stores a new transfer.
     *
     * @param transfer the transfer
     * @throws DuplicateIdempotencyKeyException when another transfer already holds the same idempotency key (two
     *                                          concurrent requests with the same key: the loser must be answered as a replay)
     */
    void save(Transfer transfer);

    /**
     * Counts the stored transfers.
     *
     * @return the number of transfers
     */
    long count();
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/core/repository/UnitOfWork.java`

`````java
package com.senior.pocketbank.core.repository;

import java.util.function.Supplier;

/**
 * Domain-services ring: the transaction boundary as an interface OWNED BY THE DOMAIN RING. The application service opens a
 * unit of work around a whole use case; the outer ring decides how (a Spring transaction for JDBC, a lock plus snapshot for
 * the memory adapter). The inner rings never see a transaction manager, an annotation or a connection.
 *
 * <p>Contract of both methods: the work runs once; if it throws, everything the work wrote through the repositories is
 * undone and the SAME exception is rethrown unchanged. Units of work are not nested.
 */
public interface UnitOfWork {

    /**
     * Runs a read-write unit of work.
     *
     * @param work the work, free to use the repositories
     * @param <T>  the result type
     * @return what the work returned
     */
    <T> T inTransaction(Supplier<T> work);

    /**
     * Runs a read-only unit of work that sees one consistent state (used by the audit, so a concurrent transfer can never
     * make the books look unbalanced). It has a different name than {@link #inTransaction} on purpose: two overloads taking
     * lambdas of the same shape would be ambiguous.
     *
     * @param work the work, must not write
     * @param <T>  the result type
     * @return what the work returned
     */
    <T> T inReadOnlyTransaction(Supplier<T> work);
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/core/service/IdempotencyHasher.java`

`````java
package com.senior.pocketbank.core.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Domain service: the fingerprint of a transfer request. Two requests are "the same request" when their fingerprints are
 * equal, whatever their JSON text looked like (field order, whitespace). Used to tell a replay from a reuse of a key.
 */
public final class IdempotencyHasher {

    private IdempotencyHasher() {
    }

    /**
     * Fingerprints a request.
     *
     * @param fromAccount debited account id
     * @param toAccount   credited account id
     * @param amountMinor amount in minor units
     * @return lowercase hex SHA-256 of {@code from|to|amount} in UTF-8 (64 characters)
     */
    public static String fingerprint(String fromAccount, String toAccount, long amountMinor) {
        String canonical = fromAccount + "|" + toAccount + "|" + amountMinor;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(canonical.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is required of every Java platform; this cannot happen on a conforming JDK.
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/core/service/TransferDomainService.java`

`````java
package com.senior.pocketbank.core.service;

import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.InsufficientFundsException;
import com.senior.pocketbank.core.model.InvalidAmountException;
import com.senior.pocketbank.core.model.LedgerEntry;
import com.senior.pocketbank.core.model.SameAccountException;
import com.senior.pocketbank.core.model.Transfer;

/**
 * Domain service: the business rules of a transfer, with no storage, no transaction and no framework. It validates the
 * request, decides the new balances and produces the transfer record and its two ledger lines. WHEN to load, store and
 * commit is the application ring's concern; WHAT is allowed is decided here.
 */
public final class TransferDomainService {

    /** Smallest transferable amount in minor units. */
    public static final long MIN_AMOUNT_MINOR = 1L;

    /** Largest transferable amount in minor units (INR 1,000,000.00). */
    public static final long MAX_AMOUNT_MINOR = 100_000_000L;

    /**
     * The outcome of applying the rules: both accounts as they will be stored.
     *
     * @param source      the debited account with its new balance
     * @param target      the credited account with its new balance
     * @param amountMinor the moved amount
     */
    public record Plan(Account source, Account target, long amountMinor) {
    }

    /**
     * Checks the rules that need no stored state: the amount range first, then distinct accounts.
     *
     * @param fromAccount debited account id
     * @param toAccount   credited account id
     * @param amountMinor amount in minor units
     * @throws InvalidAmountException when the amount is outside 1..100000000
     * @throws SameAccountException   when both ids are equal
     */
    public void validateRequest(String fromAccount, String toAccount, long amountMinor) {
        if (amountMinor < MIN_AMOUNT_MINOR || amountMinor > MAX_AMOUNT_MINOR) {
            throw new InvalidAmountException(amountMinor);
        }
        if (fromAccount.equals(toAccount)) {
            throw new SameAccountException(fromAccount);
        }
    }

    /**
     * Applies the funds rule and computes the new balances. A transfer of exactly the balance is allowed. The arguments
     * are not modified (accounts are immutable values).
     *
     * @param source      the account to debit, as loaded
     * @param target      the account to credit, as loaded
     * @param amountMinor the validated amount
     * @return the new state of both accounts
     * @throws InsufficientFundsException when the source balance is below the amount
     */
    public Plan plan(Account source, Account target, long amountMinor) {
        if (source.balanceMinor() < amountMinor) {
            throw new InsufficientFundsException(source.id(), source.balanceMinor(), amountMinor);
        }
        Account debited = source.withBalance(source.balanceMinor() - amountMinor);
        Account credited = target.withBalance(Math.addExact(target.balanceMinor(), amountMinor));
        return new Plan(debited, credited, amountMinor);
    }

    /**
     * Builds the transfer record of an applied plan.
     *
     * @param transferId     the new transfer id
     * @param idempotencyKey the client's key
     * @param requestHash    the request fingerprint
     * @param plan           the applied plan
     * @param createdAt      creation instant as UTC ISO-8601 text with seconds
     * @return the transfer
     */
    public Transfer transferOf(String transferId, String idempotencyKey, String requestHash, Plan plan, String createdAt) {
        return new Transfer(transferId, idempotencyKey, requestHash, plan.source().id(), plan.target().id(),
                plan.amountMinor(), plan.source().balanceMinor(), plan.target().balanceMinor(), createdAt);
    }

    /**
     * The DEBIT ledger line of a transfer.
     *
     * @param transfer the transfer
     * @return the line on the source account
     */
    public LedgerEntry debitEntry(Transfer transfer) {
        return new LedgerEntry(transfer.id(), transfer.fromAccount(), LedgerEntry.Direction.DEBIT, transfer.amountMinor(),
                transfer.fromBalanceMinor());
    }

    /**
     * The CREDIT ledger line of a transfer.
     *
     * @param transfer the transfer
     * @return the line on the target account
     */
    public LedgerEntry creditEntry(Transfer transfer) {
        return new LedgerEntry(transfer.id(), transfer.toAccount(), LedgerEntry.Direction.CREDIT, transfer.amountMinor(),
                transfer.toBalanceMinor());
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/config/AppConfig.java`

`````java
package com.senior.pocketbank.infrastructure.config;

import java.time.Clock;

import javax.sql.DataSource;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;

import com.senior.pocketbank.application.AccountApplicationService;
import com.senior.pocketbank.application.AuditApplicationService;
import com.senior.pocketbank.application.LabApplicationService;
import com.senior.pocketbank.application.TransferApplicationService;
import com.senior.pocketbank.core.repository.AccountRepository;
import com.senior.pocketbank.core.repository.FixtureRepository;
import com.senior.pocketbank.core.repository.LedgerRepository;
import com.senior.pocketbank.core.repository.TransferRepository;
import com.senior.pocketbank.core.repository.UnitOfWork;
import com.senior.pocketbank.core.service.TransferDomainService;

/**
 * Infrastructure (configuration adapter): the composition root of the onion. It creates the inner-ring objects (the domain
 * service and the application services, which carry no annotation) and hands them whichever persistence adapter is active.
 *
 * <p>Choosing the adapter: each persistence adapter registers itself under
 * {@code @ConditionalOnProperty(pocketbank.persistence=...)}, so this class depends only on the repository INTERFACES of
 * the domain ring and never names a JDBC or memory class (adapters must not depend on each other, which the onion rule
 * checks, and the configuration ring is an adapter too). The one adapter piece that lives here is the transaction boundary
 * for JDBC: {@link SpringUnitOfWork}, conditional on {@code jdbc}.
 */
@Configuration(proxyBeanMethods = false)
public class AppConfig {

    /** UTC system clock handed to the transfer use case. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /** The transfer rules (pure Java). */
    @Bean
    public TransferDomainService transferDomainService() {
        return new TransferDomainService();
    }

    /** The lab bean behind the failure-injection seam; also the switch the lab application service arms. */
    @Bean
    public LabFaultPoint labFaultPoint() {
        return new LabFaultPoint();
    }

    /**
     * The transfer use case. The services that need a unit of work depend on {@code startupChecks}, so a refused setting
     * (an unknown {@code pocketbank.persistence} value leaves no persistence adapter to inject) is always reported by the
     * startup checks with their message, never as a missing-bean error.
     */
    @Bean
    @DependsOn("startupChecks")
    public TransferApplicationService transferApplicationService(TransferDomainService domain, UnitOfWork unitOfWork,
                                                                 AccountRepository accounts, TransferRepository transfers,
                                                                 LedgerRepository ledger, LabFaultPoint faults, Clock clock) {
        return new TransferApplicationService(domain, unitOfWork, accounts, transfers, ledger, faults, clock);
    }

    /** The account read use cases. */
    @Bean
    @DependsOn("startupChecks")
    public AccountApplicationService accountApplicationService(UnitOfWork unitOfWork, AccountRepository accounts,
                                                               LedgerRepository ledger) {
        return new AccountApplicationService(unitOfWork, accounts, ledger);
    }

    /** The audit use case. */
    @Bean
    @DependsOn("startupChecks")
    public AuditApplicationService auditApplicationService(UnitOfWork unitOfWork, AccountRepository accounts,
                                                           TransferRepository transfers, LedgerRepository ledger) {
        return new AuditApplicationService(unitOfWork, accounts, transfers, ledger);
    }

    /** The lab use cases; reads the validated settings, so it runs after the startup checks. */
    @Bean
    @DependsOn("startupChecks")
    public LabApplicationService labApplicationService(UnitOfWork unitOfWork, FixtureRepository fixture,
                                                       LabFaultPoint faults, PocketBankProperties props) {
        return new LabApplicationService(unitOfWork, fixture, faults, props.persistence(), props.labEnabled());
    }

    /** The JDBC transaction boundary; present only with {@code pocketbank.persistence=jdbc}. */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "jdbc")
    static class JdbcTransactionConfig {

        @Bean
        UnitOfWork springUnitOfWork(DataSource dataSource) {
            return new SpringUnitOfWork(new DataSourceTransactionManager(dataSource));
        }
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/config/InjectedFailureException.java`

`````java
package com.senior.pocketbank.infrastructure.config;

import com.senior.pocketbank.core.repository.FailurePoint;

/**
 * Infrastructure (configuration adapter): the deliberate failure thrown by {@link LabFaultPoint}. It is this variant's own
 * {@link RuntimeException}; the application service wraps it into {@code TransferFailedException}, the unit of work rolls
 * back, and the web adapter answers 500 {@code transfer_failed} without ever naming this class.
 */
public final class InjectedFailureException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param point the failure point that was armed and reached
     */
    public InjectedFailureException(FailurePoint point) {
        super("injected failure at " + point);
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/config/LabFaultPoint.java`

`````java
package com.senior.pocketbank.infrastructure.config;

import com.senior.pocketbank.application.FaultSwitch;
import com.senior.pocketbank.core.repository.FailurePoint;
import com.senior.pocketbank.core.repository.FaultPoint;

/**
 * Infrastructure (configuration adapter): the lab bean behind the failure-injection seam (ADR-011). It implements the
 * domain ring's {@link FaultPoint} (called by the transfer code) and the application ring's {@link FaultSwitch} (used by the
 * lab application service to arm it). While a point is armed every transfer that reaches it fails; nothing is armed at
 * start, and without lab mode nothing can arm it.
 */
public final class LabFaultPoint implements FaultPoint, FaultSwitch {

    private volatile FailurePoint armed = FailurePoint.NONE;

    @Override
    public void reach(FailurePoint point) {
        FailurePoint current = armed;
        if (current != FailurePoint.NONE && current == point) {
            throw new InjectedFailureException(point);
        }
    }

    @Override
    public FailurePoint current() {
        return armed;
    }

    @Override
    public void arm(FailurePoint point) {
        this.armed = point;
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/config/PocketBankProperties.java`

`````java
package com.senior.pocketbank.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Infrastructure (configuration adapter): typed view of the {@code pocketbank.*} properties. Defaults live in
 * {@code application.properties}; cross-field rules are enforced by {@link StartupChecks}. Registered by
 * {@code @ConfigurationPropertiesScan} on the application class.
 *
 * @param persistence {@code jdbc} or {@code memory}
 * @param lab         lab switch
 */
@ConfigurationProperties("pocketbank")
public record PocketBankProperties(String persistence, Lab lab) {

    /**
     * Lab switch.
     *
     * @param enabled true exposes {@code /lab/**}
     */
    public record Lab(boolean enabled) {
    }

    /**
     * Whether lab mode is on (a missing {@code lab} block means off).
     *
     * @return true when {@code pocketbank.lab.enabled=true}
     */
    public boolean labEnabled() {
        return lab != null && lab.enabled();
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/config/SpringUnitOfWork.java`

`````java
package com.senior.pocketbank.infrastructure.config;

import java.util.function.Supplier;

import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.pocketbank.core.repository.UnitOfWork;

/**
 * Infrastructure (configuration adapter): the {@link UnitOfWork} for the JDBC adapter, built on Spring's
 * {@link TransactionTemplate}. This is the ONLY place of the variant that touches a transaction manager. The template
 * rolls back on any {@link RuntimeException} or {@link Error} thrown by the work and rethrows it unchanged, so the
 * application service's exception handling sees exactly what the work threw.
 *
 * <p>The read-only unit of work uses REPEATABLE READ so that several statements (the audit) see one snapshot.
 */
public final class SpringUnitOfWork implements UnitOfWork {

    private final TransactionTemplate writeTemplate;
    private final TransactionTemplate readTemplate;

    /**
     * Creates the unit of work.
     *
     * @param transactionManager the JDBC transaction manager of the single data source
     */
    public SpringUnitOfWork(PlatformTransactionManager transactionManager) {
        this.writeTemplate = new TransactionTemplate(transactionManager);
        this.readTemplate = new TransactionTemplate(transactionManager);
        this.readTemplate.setReadOnly(true);
        this.readTemplate.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
    }

    @Override
    public <T> T inTransaction(Supplier<T> work) {
        return writeTemplate.execute(status -> work.get());
    }

    @Override
    public <T> T inReadOnlyTransaction(Supplier<T> work) {
        return readTemplate.execute(status -> work.get());
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/config/StartupChecks.java`

`````java
package com.senior.pocketbank.infrastructure.config;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Infrastructure (configuration adapter): refuses to start with unsafe or inconsistent settings (ADR-014). An unknown
 * {@code pocketbank.persistence} value, {@code jdbc} without a configured database password, and a bind address that is not
 * loopback all stop the start with a message that names the property and never a value that could be a secret.
 *
 * <p>The JDBC adapter beans are {@code @DependsOn("startupChecks")}, so a bad value is reported here before any lower-level
 * exception from a connection attempt.
 */
@Component
public class StartupChecks implements InitializingBean {

    private static final Set<String> PERSISTENCE_VALUES = Set.of("jdbc", "memory");
    private static final Pattern IPV4_LOOPBACK = Pattern.compile("^127\\.[0-9]{1,3}\\.[0-9]{1,3}\\.[0-9]{1,3}$");
    private static final Set<String> NAMED_LOOPBACK = Set.of("localhost", "::1", "[::1]", "0:0:0:0:0:0:0:1");

    private final PocketBankProperties props;
    private final Environment environment;

    /**
     * Creates the check.
     *
     * @param props       bound {@code pocketbank.*} properties
     * @param environment used to read {@code spring.datasource.password} and {@code server.address}
     */
    public StartupChecks(PocketBankProperties props, Environment environment) {
        this.props = props;
        this.environment = environment;
    }

    @Override
    public void afterPropertiesSet() {
        validate();
    }

    /** Runs every rule; the first violation throws an {@link IllegalStateException}. */
    public void validate() {
        String persistence = props.persistence();
        require(persistence != null && PERSISTENCE_VALUES.contains(persistence),
                "pocketbank.persistence must be jdbc or memory");
        if ("jdbc".equals(persistence)) {
            String password = environment.getProperty("spring.datasource.password");
            require(password != null && !password.isBlank(),
                    "pocketbank.persistence=jdbc needs a database password: set the environment variable PB_DB_PASSWORD");
        }
        require(isLoopback(environment.getProperty("server.address")),
                "server.address must be a loopback address (127.0.0.1): PocketBank is a local lab");
    }

    /** True for 127.x.x.x, localhost and the IPv6 loopback; a missing address (bind to all interfaces) is refused. */
    static boolean isLoopback(String address) {
        if (address == null) {
            return false;
        }
        String value = address.strip().toLowerCase(Locale.ROOT);
        return NAMED_LOOPBACK.contains(value) || IPV4_LOOPBACK.matcher(value).matches();
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/persistence/jdbc/JdbcAccountRepository.java`

`````java
package com.senior.pocketbank.infrastructure.persistence.jdbc;

import java.util.List;
import java.util.Optional;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.repository.AccountRepository;

/**
 * Infrastructure (JDBC adapter): implements the domain ring's {@link AccountRepository} with {@link JdbcClient}. The
 * statements run on the connection of the surrounding unit of work (a Spring transaction opened by {@code SpringUnitOfWork}),
 * so {@link #lockForTransfer} holds its row locks until that transaction ends. Registered only when
 * {@code pocketbank.persistence=jdbc}.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "jdbc")
public class JdbcAccountRepository implements AccountRepository {

    private static final RowMapper<Account> ACCOUNT = (rs, rowNumber) -> new Account(
            rs.getString("id"), rs.getString("holder"), rs.getLong("balance_minor"), rs.getLong("opening_minor"));

    private final JdbcClient jdbc;

    /**
     * Creates the repository.
     *
     * @param jdbc the JDBC client of the single data source
     */
    public JdbcAccountRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Account> findAll() {
        return jdbc.sql(JdbcSql.ACCOUNTS_ALL).query(ACCOUNT).list();
    }

    @Override
    public Optional<Account> findById(String id) {
        return jdbc.sql(JdbcSql.ACCOUNT_BY_ID).param("id", id).query(ACCOUNT).optional();
    }

    /** One statement, ascending id order, {@code FOR UPDATE}: whatever the argument order, the lock order is the same. */
    @Override
    public List<Account> lockForTransfer(String firstId, String secondId) {
        return jdbc.sql(JdbcSql.ACCOUNTS_LOCK_ORDERED)
                .param("first", firstId)
                .param("second", secondId)
                .query(ACCOUNT)
                .list();
    }

    @Override
    public void save(Account account) {
        int rows = jdbc.sql(JdbcSql.ACCOUNT_SET_BALANCE)
                .param("balance", account.balanceMinor())
                .param("id", account.id())
                .update();
        if (rows != 1) {
            throw new IllegalStateException("expected to update exactly one account row but updated " + rows);
        }
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/persistence/jdbc/JdbcFixtureRepository.java`

`````java
package com.senior.pocketbank.infrastructure.persistence.jdbc;

import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.DemoAccounts;
import com.senior.pocketbank.core.repository.FixtureRepository;

/**
 * Infrastructure (JDBC adapter): resets the schema's data to the demo fixture (ledger first, then transfers because of the
 * foreign keys, then the accounts, then the sequence). Runs inside the lab application service's unit of work. Registered
 * only when {@code pocketbank.persistence=jdbc}.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "jdbc")
public class JdbcFixtureRepository implements FixtureRepository {

    private final JdbcClient jdbc;

    /**
     * Creates the repository.
     *
     * @param jdbc the JDBC client of the single data source
     */
    public JdbcFixtureRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public int reset() {
        jdbc.sql(JdbcSql.LEDGER_DELETE_ALL).update();
        jdbc.sql(JdbcSql.TRANSFERS_DELETE_ALL).update();
        List<Account> fixture = DemoAccounts.fixture();
        for (Account account : fixture) {
            jdbc.sql(JdbcSql.ACCOUNT_UPSERT)
                    .param("id", account.id())
                    .param("holder", account.holder())
                    .param("balance", account.balanceMinor())
                    .param("opening", account.openingMinor())
                    .update();
        }
        jdbc.sql(JdbcSql.SEQUENCE_RESTART).query(Long.class).single();
        return fixture.size();
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/persistence/jdbc/JdbcLedgerRepository.java`

`````java
package com.senior.pocketbank.infrastructure.persistence.jdbc;

import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import com.senior.pocketbank.core.model.LedgerEntry;
import com.senior.pocketbank.core.repository.LedgerRepository;

/**
 * Infrastructure (JDBC adapter): implements the domain ring's {@link LedgerRepository}. Lines are read back in insertion
 * order ({@code bigserial id}). Registered only when {@code pocketbank.persistence=jdbc}.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "jdbc")
public class JdbcLedgerRepository implements LedgerRepository {

    private static final RowMapper<LedgerEntry> ENTRY = (rs, rowNumber) -> new LedgerEntry(
            rs.getString("transfer_id"),
            rs.getString("account_id"),
            LedgerEntry.Direction.valueOf(rs.getString("direction")),
            rs.getLong("amount_minor"),
            rs.getLong("balance_after_minor"));

    private final JdbcClient jdbc;

    /**
     * Creates the repository.
     *
     * @param jdbc the JDBC client of the single data source
     */
    public JdbcLedgerRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void append(LedgerEntry entry) {
        jdbc.sql(JdbcSql.LEDGER_INSERT)
                .param("transferId", entry.transferId())
                .param("accountId", entry.accountId())
                .param("direction", entry.direction().name())
                .param("amount", entry.amountMinor())
                .param("balanceAfter", entry.balanceAfterMinor())
                .update();
    }

    @Override
    public List<LedgerEntry> findByAccount(String accountId) {
        return jdbc.sql(JdbcSql.LEDGER_BY_ACCOUNT).param("accountId", accountId).query(ENTRY).list();
    }

    @Override
    public long count() {
        Long count = jdbc.sql(JdbcSql.LEDGER_COUNT).query(Long.class).single();
        return count;
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/persistence/jdbc/JdbcSql.java`

`````java
package com.senior.pocketbank.infrastructure.persistence.jdbc;

/**
 * Infrastructure (JDBC adapter): every SQL statement of the adapter in one place (named parameters, no concatenation of
 * client values). Tables live in the schema chosen by the JDBC URL parameter {@code currentSchema}, so no statement names a
 * schema. Account ids are sorted {@code COLLATE "C"} so SQL order equals Java's {@code String.compareTo} for the ASCII ids
 * the pattern allows: the lock order and the memory adapter's order agree.
 */
final class JdbcSql {

    private JdbcSql() {
    }

    // ---- accounts -----------------------------------------------------------------------------------------------

    static final String ACCOUNTS_ALL = """
            SELECT id, holder, balance_minor, opening_minor
              FROM accounts
             ORDER BY id COLLATE "C"
            """;

    static final String ACCOUNT_BY_ID = """
            SELECT id, holder, balance_minor, opening_minor
              FROM accounts
             WHERE id = :id
            """;

    /** Both rows in one ordered statement: the rows are locked in ascending id order (no deadlock between opposite transfers). */
    static final String ACCOUNTS_LOCK_ORDERED = """
            SELECT id, holder, balance_minor, opening_minor
              FROM accounts
             WHERE id IN (:first, :second)
             ORDER BY id COLLATE "C"
               FOR UPDATE
            """;

    static final String ACCOUNT_SET_BALANCE = "UPDATE accounts SET balance_minor = :balance WHERE id = :id";

    // ---- transfers ----------------------------------------------------------------------------------------------

    private static final String TRANSFER_COLUMNS = """
            id, idempotency_key, request_hash, from_account, to_account, amount_minor,
                   from_balance_minor, to_balance_minor, created_at""";

    static final String TRANSFER_BY_KEY = "SELECT " + TRANSFER_COLUMNS + " FROM transfers WHERE idempotency_key = :key";

    static final String TRANSFER_BY_ID = "SELECT " + TRANSFER_COLUMNS + " FROM transfers WHERE id = :id";

    static final String TRANSFER_NEXT_SEQUENCE = "SELECT nextval('transfer_seq')";

    static final String TRANSFER_INSERT = """
            INSERT INTO transfers (id, idempotency_key, request_hash, from_account, to_account, amount_minor,
                                   from_balance_minor, to_balance_minor, created_at)
            VALUES (:id, :key, :hash, :from, :to, :amount, :fromBalance, :toBalance, :createdAt)
            """;

    static final String TRANSFER_COUNT = "SELECT count(*) FROM transfers";

    // ---- ledger -------------------------------------------------------------------------------------------------

    static final String LEDGER_INSERT = """
            INSERT INTO ledger_entries (transfer_id, account_id, direction, amount_minor, balance_after_minor)
            VALUES (:transferId, :accountId, :direction, :amount, :balanceAfter)
            """;

    static final String LEDGER_BY_ACCOUNT = """
            SELECT transfer_id, account_id, direction, amount_minor, balance_after_minor
              FROM ledger_entries
             WHERE account_id = :accountId
             ORDER BY id
            """;

    static final String LEDGER_COUNT = "SELECT count(*) FROM ledger_entries";

    // ---- fixture ------------------------------------------------------------------------------------------------

    static final String LEDGER_DELETE_ALL = "DELETE FROM ledger_entries";

    static final String TRANSFERS_DELETE_ALL = "DELETE FROM transfers";

    static final String ACCOUNT_UPSERT = """
            INSERT INTO accounts (id, holder, balance_minor, opening_minor)
            VALUES (:id, :holder, :balance, :opening)
            ON CONFLICT (id) DO UPDATE
               SET holder = EXCLUDED.holder, balance_minor = EXCLUDED.balance_minor,
                   opening_minor = EXCLUDED.opening_minor
            """;

    static final String ACCOUNT_SEED_IF_ABSENT = """
            INSERT INTO accounts (id, holder, balance_minor, opening_minor)
            VALUES (:id, :holder, :balance, :opening)
            ON CONFLICT (id) DO NOTHING
            """;

    /** Restarts the sequence so that the next {@code nextval} returns 1. */
    static final String SEQUENCE_RESTART = "SELECT setval('transfer_seq', 1, false)";
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/persistence/jdbc/JdbcTransferRepository.java`

`````java
package com.senior.pocketbank.infrastructure.persistence.jdbc;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import com.senior.pocketbank.core.model.Transfer;
import com.senior.pocketbank.core.repository.DuplicateIdempotencyKeyException;
import com.senior.pocketbank.core.repository.TransferRepository;

/**
 * Infrastructure (JDBC adapter): implements the domain ring's {@link TransferRepository}. The unique constraint on
 * {@code transfers.idempotency_key} is the last line of defence against two concurrent requests with the same key: its
 * violation is translated into the repository contract's {@link DuplicateIdempotencyKeyException}, so the application ring
 * never sees a Spring or JDBC exception type. Registered only when {@code pocketbank.persistence=jdbc}.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "jdbc")
public class JdbcTransferRepository implements TransferRepository {

    private static final RowMapper<Transfer> TRANSFER = (rs, rowNumber) -> new Transfer(
            rs.getString("id"),
            rs.getString("idempotency_key"),
            rs.getString("request_hash"),
            rs.getString("from_account"),
            rs.getString("to_account"),
            rs.getLong("amount_minor"),
            rs.getLong("from_balance_minor"),
            rs.getLong("to_balance_minor"),
            rs.getObject("created_at", OffsetDateTime.class).toInstant().truncatedTo(ChronoUnit.SECONDS).toString());

    private final JdbcClient jdbc;

    /**
     * Creates the repository.
     *
     * @param jdbc the JDBC client of the single data source
     */
    public JdbcTransferRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Transfer> findByIdempotencyKey(String idempotencyKey) {
        return jdbc.sql(JdbcSql.TRANSFER_BY_KEY).param("key", idempotencyKey).query(TRANSFER).optional();
    }

    @Override
    public Optional<Transfer> findById(String transferId) {
        return jdbc.sql(JdbcSql.TRANSFER_BY_ID).param("id", transferId).query(TRANSFER).optional();
    }

    /** Takes the next database sequence value; the sequence is not rolled back, so a failed transfer leaves a gap. */
    @Override
    public String nextTransferId() {
        Long next = jdbc.sql(JdbcSql.TRANSFER_NEXT_SEQUENCE).query(Long.class).single();
        return Transfer.idFor(next);
    }

    @Override
    public void save(Transfer transfer) {
        try {
            jdbc.sql(JdbcSql.TRANSFER_INSERT)
                    .param("id", transfer.id())
                    .param("key", transfer.idempotencyKey())
                    .param("hash", transfer.requestHash())
                    .param("from", transfer.fromAccount())
                    .param("to", transfer.toAccount())
                    .param("amount", transfer.amountMinor())
                    .param("fromBalance", transfer.fromBalanceMinor())
                    .param("toBalance", transfer.toBalanceMinor())
                    .param("createdAt", OffsetDateTime.ofInstant(Instant.parse(transfer.createdAt()), ZoneOffset.UTC))
                    .update();
        } catch (DuplicateKeyException e) {
            throw new DuplicateIdempotencyKeyException();
        }
    }

    @Override
    public long count() {
        Long count = jdbc.sql(JdbcSql.TRANSFER_COUNT).query(Long.class).single();
        return count;
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/persistence/jdbc/SchemaInitializer.java`

`````java
package com.senior.pocketbank.infrastructure.persistence.jdbc;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.DependsOn;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.DemoAccounts;

/**
 * Infrastructure (JDBC adapter): creates the tables of this variant's schema and seeds the two demo accounts at startup.
 * It runs {@code db/schema.sql} statement by statement through {@link JdbcClient} (not Boot's {@code spring.sql.init}); the
 * script is idempotent ({@code CREATE ... IF NOT EXISTS}) and the seed never overwrites an existing account, so a restart
 * keeps the data. Registered only when {@code pocketbank.persistence=jdbc}; it depends on {@code startupChecks} so a missing
 * password is reported clearly before any connection attempt.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "jdbc")
@DependsOn("startupChecks")
public class SchemaInitializer implements InitializingBean {

    private static final String SCHEMA_RESOURCE = "db/schema.sql";

    private final JdbcClient jdbc;

    /**
     * Creates the initializer.
     *
     * @param jdbc the JDBC client of the single data source
     */
    public SchemaInitializer(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void afterPropertiesSet() {
        initialize();
    }

    /** Applies the schema script and seeds the fixture accounts that are absent. Safe to call repeatedly. */
    public void initialize() {
        for (String statement : readStatements()) {
            jdbc.sql(statement).update();
        }
        for (Account account : DemoAccounts.fixture()) {
            jdbc.sql(JdbcSql.ACCOUNT_SEED_IF_ABSENT)
                    .param("id", account.id())
                    .param("holder", account.holder())
                    .param("balance", account.balanceMinor())
                    .param("opening", account.openingMinor())
                    .update();
        }
    }

    /** Reads the script, drops {@code --} comment lines and splits at semicolons (the script has none inside a statement). */
    static List<String> readStatements() {
        String script;
        try (InputStream in = SchemaInitializer.class.getClassLoader().getResourceAsStream(SCHEMA_RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("classpath resource " + SCHEMA_RESOURCE + " is missing");
            }
            script = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("cannot read " + SCHEMA_RESOURCE, e);
        }
        StringBuilder withoutComments = new StringBuilder();
        for (String line : script.split("\\R")) {
            if (!line.strip().startsWith("--")) {
                withoutComments.append(line).append('\n');
            }
        }
        List<String> statements = new ArrayList<>();
        for (String part : withoutComments.toString().split(";")) {
            String statement = part.strip();
            if (!statement.isEmpty()) {
                statements.add(statement);
            }
        }
        return statements;
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/persistence/memory/MemoryAccountRepository.java`

`````java
package com.senior.pocketbank.infrastructure.persistence.memory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.repository.AccountRepository;

/**
 * Infrastructure (memory adapter): implements the domain ring's {@link AccountRepository} over a map. Registered only when
 * {@code pocketbank.persistence=memory}.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "memory", matchIfMissing = true)
public class MemoryAccountRepository implements AccountRepository {

    private final MemoryStore store;

    /**
     * Creates the repository.
     *
     * @param store the shared state and lock
     */
    public MemoryAccountRepository(MemoryStore store) {
        this.store = store;
    }

    @Override
    public List<Account> findAll() {
        return store.locked(() -> List.copyOf(store.state().accounts.values()));
    }

    @Override
    public Optional<Account> findById(String id) {
        return store.locked(() -> Optional.ofNullable(store.state().accounts.get(id)));
    }

    /**
     * Returns the existing accounts among the two ids, lowest id first. No row locks exist here: the unit of work already
     * holds the one global lock, which is stronger than any ordered row locking.
     */
    @Override
    public List<Account> lockForTransfer(String firstId, String secondId) {
        String low = firstId.compareTo(secondId) <= 0 ? firstId : secondId;
        String high = low.equals(firstId) ? secondId : firstId;
        return store.locked(() -> {
            List<Account> found = new ArrayList<>(2);
            Account lowAccount = store.state().accounts.get(low);
            if (lowAccount != null) {
                found.add(lowAccount);
            }
            Account highAccount = store.state().accounts.get(high);
            if (highAccount != null && !high.equals(low)) {
                found.add(highAccount);
            }
            return found;
        });
    }

    @Override
    public void save(Account account) {
        store.locked(() -> store.state().accounts.put(account.id(), account));
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/persistence/memory/MemoryFixtureRepository.java`

`````java
package com.senior.pocketbank.infrastructure.persistence.memory;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.senior.pocketbank.core.model.DemoAccounts;
import com.senior.pocketbank.core.repository.FixtureRepository;

/**
 * Infrastructure (memory adapter): resets the in-memory state to the demo fixture. Registered only when
 * {@code pocketbank.persistence=memory}.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "memory", matchIfMissing = true)
public class MemoryFixtureRepository implements FixtureRepository {

    private final MemoryStore store;

    /**
     * Creates the repository.
     *
     * @param store the shared state and lock
     */
    public MemoryFixtureRepository(MemoryStore store) {
        this.store = store;
    }

    @Override
    public int reset() {
        store.reset();
        return DemoAccounts.fixture().size();
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/persistence/memory/MemoryLedgerRepository.java`

`````java
package com.senior.pocketbank.infrastructure.persistence.memory;

import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.senior.pocketbank.core.model.LedgerEntry;
import com.senior.pocketbank.core.repository.LedgerRepository;

/**
 * Infrastructure (memory adapter): implements the domain ring's {@link LedgerRepository} over one append-only list.
 * Registered only when {@code pocketbank.persistence=memory}.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "memory", matchIfMissing = true)
public class MemoryLedgerRepository implements LedgerRepository {

    private final MemoryStore store;

    /**
     * Creates the repository.
     *
     * @param store the shared state and lock
     */
    public MemoryLedgerRepository(MemoryStore store) {
        this.store = store;
    }

    @Override
    public void append(LedgerEntry entry) {
        store.locked(() -> store.state().ledger.add(entry));
    }

    @Override
    public List<LedgerEntry> findByAccount(String accountId) {
        return store.locked(() -> store.state().ledger.stream()
                .filter(entry -> entry.accountId().equals(accountId))
                .toList());
    }

    @Override
    public long count() {
        return store.locked(() -> (long) store.state().ledger.size());
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/persistence/memory/MemoryState.java`

`````java
package com.senior.pocketbank.infrastructure.persistence.memory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.TreeMap;

import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.DemoAccounts;
import com.senior.pocketbank.core.model.LedgerEntry;
import com.senior.pocketbank.core.model.Transfer;

/**
 * Infrastructure (memory adapter): the whole mutable state of the in-memory persistence in one object, so a snapshot is
 * one {@link #copy()} and a rollback is one reference replacement. The stored values are immutable records, so copying the
 * containers is a deep copy of everything that can change. Package-private; guarded by {@link MemoryStore}'s lock.
 */
final class MemoryState {

    /** Accounts by id, iterated in id order. */
    final TreeMap<String, Account> accounts = new TreeMap<>();
    /** Transfers by transfer id. */
    final HashMap<String, Transfer> transfersById = new HashMap<>();
    /** Transfers by idempotency key. */
    final HashMap<String, Transfer> transfersByKey = new HashMap<>();
    /** The ledger of all accounts in the order the lines were written. */
    final ArrayList<LedgerEntry> ledger = new ArrayList<>();
    /** The last transfer number issued (part of the snapshot, so a rollback gives the number back). */
    long sequence;

    /** The demo state: the fixture accounts, nothing else, sequence at 0 (the first id issued is 1). */
    static MemoryState fixture() {
        MemoryState state = new MemoryState();
        for (Account account : DemoAccounts.fixture()) {
            state.accounts.put(account.id(), account);
        }
        return state;
    }

    /** An independent copy of every container and of the sequence. */
    MemoryState copy() {
        MemoryState copy = new MemoryState();
        copy.accounts.putAll(accounts);
        copy.transfersById.putAll(transfersById);
        copy.transfersByKey.putAll(transfersByKey);
        copy.ledger.addAll(ledger);
        copy.sequence = sequence;
        return copy;
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/persistence/memory/MemoryStore.java`

`````java
package com.senior.pocketbank.infrastructure.persistence.memory;

import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Infrastructure (memory adapter): the shared holder of the in-memory state and its ONE global lock. Every repository read
 * and every unit of work takes the lock (it is reentrant), so a reader can never observe a half-applied transfer and the
 * lock order problem of the JDBC adapter cannot exist here. Registered only when {@code pocketbank.persistence=memory}
 * (the default); the adapter registers itself, so the configuration ring never names an adapter class.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "memory", matchIfMissing = true)
public class MemoryStore {

    private final ReentrantLock lock = new ReentrantLock();
    private MemoryState state = MemoryState.fixture();

    /**
     * Runs a read or write under the lock.
     *
     * @param work the work, free to use {@link #state()}
     * @param <T>  the result type
     * @return what the work returned
     */
    <T> T locked(Supplier<T> work) {
        lock.lock();
        try {
            return work.get();
        } finally {
            lock.unlock();
        }
    }

    /** The live state; callers must hold the lock (every repository method goes through {@link #locked}). */
    MemoryState state() {
        return state;
    }

    /** Takes the lock for a unit of work; nested units of work are refused. */
    void enterUnitOfWork() {
        if (lock.isHeldByCurrentThread()) {
            throw new IllegalStateException("nested units of work are not supported");
        }
        lock.lock();
    }

    /** Releases the lock taken by {@link #enterUnitOfWork()}. */
    void leaveUnitOfWork() {
        lock.unlock();
    }

    /** An independent copy of the current state (call with the lock held). */
    MemoryState snapshot() {
        return state.copy();
    }

    /** Replaces the state by a snapshot (call with the lock held): the rollback. */
    void restore(MemoryState snapshot) {
        this.state = snapshot;
    }

    /** Replaces the state by the demo fixture and restarts the sequence (takes the lock itself). */
    void reset() {
        locked(() -> {
            this.state = MemoryState.fixture();
            return null;
        });
    }

    /**
     * Tells whether any thread holds the lock (used by tests to prove the lock is released after a failure).
     *
     * @return true while some thread is inside a unit of work or a repository call
     */
    public boolean isLocked() {
        return lock.isLocked();
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/persistence/memory/MemoryTransferRepository.java`

`````java
package com.senior.pocketbank.infrastructure.persistence.memory;

import java.util.Optional;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.senior.pocketbank.core.model.Transfer;
import com.senior.pocketbank.core.repository.DuplicateIdempotencyKeyException;
import com.senior.pocketbank.core.repository.TransferRepository;

/**
 * Infrastructure (memory adapter): implements the domain ring's {@link TransferRepository} over two maps (by id and by
 * idempotency key). The sequence counter lives in the snapshotted state, so a rolled-back transfer gives its number back.
 * Registered only when {@code pocketbank.persistence=memory}.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "memory", matchIfMissing = true)
public class MemoryTransferRepository implements TransferRepository {

    private final MemoryStore store;

    /**
     * Creates the repository.
     *
     * @param store the shared state and lock
     */
    public MemoryTransferRepository(MemoryStore store) {
        this.store = store;
    }

    @Override
    public Optional<Transfer> findByIdempotencyKey(String idempotencyKey) {
        return store.locked(() -> Optional.ofNullable(store.state().transfersByKey.get(idempotencyKey)));
    }

    @Override
    public Optional<Transfer> findById(String transferId) {
        return store.locked(() -> Optional.ofNullable(store.state().transfersById.get(transferId)));
    }

    @Override
    public String nextTransferId() {
        return store.locked(() -> Transfer.idFor(++store.state().sequence));
    }

    @Override
    public void save(Transfer transfer) {
        store.locked(() -> {
            MemoryState state = store.state();
            if (state.transfersByKey.containsKey(transfer.idempotencyKey())) {
                throw new DuplicateIdempotencyKeyException();
            }
            state.transfersById.put(transfer.id(), transfer);
            state.transfersByKey.put(transfer.idempotencyKey(), transfer);
            return null;
        });
    }

    @Override
    public long count() {
        return store.locked(() -> (long) store.state().transfersById.size());
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/persistence/memory/MemoryUnitOfWork.java`

`````java
package com.senior.pocketbank.infrastructure.persistence.memory;

import java.util.function.Supplier;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.senior.pocketbank.core.repository.UnitOfWork;

/**
 * Infrastructure (memory adapter): the {@link UnitOfWork} of the in-memory persistence. It takes the global lock,
 * snapshots ALL state, runs the work and, on any exception, restores the snapshot before rethrowing the same exception.
 * That is the memory equivalent of a database rollback; nothing in the inner rings knows which of the two is active.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "memory", matchIfMissing = true)
public class MemoryUnitOfWork implements UnitOfWork {

    private final MemoryStore store;

    /**
     * Creates the unit of work.
     *
     * @param store the shared state and lock
     */
    public MemoryUnitOfWork(MemoryStore store) {
        this.store = store;
    }

    @Override
    public <T> T inTransaction(Supplier<T> work) {
        store.enterUnitOfWork();
        try {
            MemoryState snapshot = store.snapshot();
            try {
                return work.get();
            } catch (RuntimeException | Error failure) {
                store.restore(snapshot);
                throw failure;
            }
        } finally {
            store.leaveUnitOfWork();
        }
    }

    @Override
    public <T> T inReadOnlyTransaction(Supplier<T> work) {
        store.enterUnitOfWork();
        try {
            return work.get();
        } finally {
            store.leaveUnitOfWork();
        }
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/web/AccountController.java`

`````java
package com.senior.pocketbank.infrastructure.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.application.AccountApplicationService;

import tools.jackson.databind.json.JsonMapper;

/**
 * Infrastructure (web adapter): {@code GET /api/v1/accounts}, {@code /accounts/{id}} and {@code /accounts/{id}/ledger}.
 * A thin controller: it calls the application service and renders the answer; every decision is made inward.
 */
@RestController
@RequestMapping("/api/v1")
public class AccountController {

    private final AccountApplicationService accounts;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param accounts the account read use cases
     * @param mapper   the single web-layer mapper
     */
    public AccountController(AccountApplicationService accounts, JsonMapper mapper) {
        this.accounts = accounts;
        this.mapper = mapper;
    }

    /** All accounts ordered by id. */
    @GetMapping("/accounts")
    public ResponseEntity<String> list() {
        return Responses.ok(mapper, new Responses.AccountsBody(accounts.list()));
    }

    /** One account (400 for a malformed id, 404 for an unknown one). */
    @GetMapping("/accounts/{id}")
    public ResponseEntity<String> get(@PathVariable("id") String id) {
        return Responses.ok(mapper, accounts.get(id));
    }

    /** The ledger of one account, oldest line first. */
    @GetMapping("/accounts/{id}/ledger")
    public ResponseEntity<String> ledger(@PathVariable("id") String id) {
        return Responses.ok(mapper, accounts.ledger(id));
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/web/ApiError.java`

`````java
package com.senior.pocketbank.infrastructure.web;

import tools.jackson.databind.json.JsonMapper;

/**
 * Infrastructure (web adapter): the one error body of the whole HTTP surface,
 * {@code {"status":422,"error":"insufficient_funds","message":"..."}}. The component order is the field order of the
 * contract. The message never contains a stack trace, a class name or SQL.
 *
 * <p>The codes that originate in the web adapter itself (protocol problems) are built here, once; the codes of the
 * application ring come from {@code ApplicationException}.
 *
 * @param status  HTTP status, repeated in the body
 * @param error   stable machine-readable code
 * @param message human-readable, safe text
 */
public record ApiError(int status, String error, String message) {

    /** Code of an unknown path. */
    public static final String NOT_FOUND = "not_found";
    /** Code of a path that exists with another method. */
    public static final String METHOD_NOT_ALLOWED = "method_not_allowed";
    /** Code of a body that is not UTF-8 application/json. */
    public static final String UNSUPPORTED_MEDIA_TYPE = "unsupported_media_type";
    /** Code of a request the server cannot answer in a supported representation. */
    public static final String NOT_ACCEPTABLE = "not_acceptable";
    /** Code of any unexpected failure outside the transfer. */
    public static final String INTERNAL_ERROR = "internal_error";
    /** Code of a client error without a more specific code. */
    public static final String REQUEST_ERROR = "request_error";

    /** Unknown path. */
    public static ApiError notFound() {
        return new ApiError(404, NOT_FOUND, "no such resource");
    }

    /** Known path, other method. */
    public static ApiError methodNotAllowed() {
        return new ApiError(405, METHOD_NOT_ALLOWED, "the method is not allowed for this resource");
    }

    /** Body is not UTF-8 application/json. */
    public static ApiError unsupportedMediaType() {
        return new ApiError(415, UNSUPPORTED_MEDIA_TYPE, "the request body must be application/json in UTF-8");
    }

    /** Cannot produce an acceptable representation. */
    public static ApiError notAcceptable() {
        return new ApiError(406, NOT_ACCEPTABLE, "the server only produces application/json");
    }

    /** Any unexpected failure; the details go to the server log only. */
    public static ApiError internal() {
        return new ApiError(500, INTERNAL_ERROR, "an unexpected error occurred");
    }

    /** Any other client error status of the framework. */
    public static ApiError requestError(int status) {
        return new ApiError(status, REQUEST_ERROR, "the request could not be processed");
    }

    /**
     * Renders this body with the shared strict mapper (property order is the component order).
     *
     * @param mapper the single web-layer mapper
     * @return the JSON text
     */
    public String toJson(JsonMapper mapper) {
        return mapper.writeValueAsString(this);
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/web/ApiException.java`

`````java
package com.senior.pocketbank.infrastructure.web;

/**
 * Infrastructure (web adapter): thrown by controllers and the body reader for protocol-level problems that never reach
 * the application ring (for example an unsupported media type). Carries the finished {@link ApiError}.
 */
public final class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final transient ApiError error;

    /**
     * Creates the exception.
     *
     * @param error the error body to answer
     */
    public ApiException(ApiError error) {
        super(error.error());
        this.error = error;
    }

    /**
     * The error to answer.
     *
     * @return the body, status included
     */
    public ApiError error() {
        return error;
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/web/ApiExceptionHandler.java`

`````java
package com.senior.pocketbank.infrastructure.web;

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

import com.senior.pocketbank.application.ApplicationException;
import com.senior.pocketbank.application.InvalidInputException;
import com.senior.pocketbank.application.NotFoundException;
import com.senior.pocketbank.application.RuleViolationException;
import com.senior.pocketbank.application.TransferFailedException;

import tools.jackson.databind.json.JsonMapper;

/**
 * Infrastructure (web adapter): turns every failure into the contract error body. The HTTP STATUS of an application error
 * is decided here, in one exhaustive mapping over the sealed {@link ApplicationException} hierarchy; the application ring
 * knows codes, not statuses.
 * <ul>
 *   <li>{@link ApplicationException}: its code, the status of {@link #statusOf};</li>
 *   <li>{@link ApiException}: protocol problems raised by this adapter;</li>
 *   <li>framework problems (through {@link #handleExceptionInternal}): 404 not_found, 405 method_not_allowed, 415
 *       unsupported_media_type, 400 invalid_request, ...;</li>
 *   <li>everything else: 500 internal_error with a generic message; details go to the server log only.</li>
 * </ul>
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private final JsonMapper mapper;

    /**
     * Creates the handler.
     *
     * @param mapper the single web-layer mapper
     */
    public ApiExceptionHandler(JsonMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * The HTTP status of an application error: the single place where the application ring's failure kinds meet HTTP.
     *
     * @param e the application error
     * @return 400, 404, 422 or 500
     */
    static int statusOf(ApplicationException e) {
        return switch (e) {
            case InvalidInputException invalid -> 400;
            case NotFoundException missing -> 404;
            case RuleViolationException violation -> 422;
            case TransferFailedException failed -> 500;
        };
    }

    /** Expected failures of the use cases, and the rolled-back transfer failure. */
    @ExceptionHandler(ApplicationException.class)
    ResponseEntity<String> handleApplication(ApplicationException e) {
        if (e instanceof TransferFailedException) {
            // the cause (injected failure, database error) is for the operator only
            LOG.error("transfer failed and was rolled back", e.getCause());
        }
        return body(new ApiError(statusOf(e), e.code(), e.getMessage()));
    }

    /** Protocol problems raised by the controllers. */
    @ExceptionHandler(ApiException.class)
    ResponseEntity<String> handleApi(ApiException e) {
        return body(e.error());
    }

    /** Last resort: no stack trace, class name or message reaches the client. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<String> handleUnexpected(Exception e) {
        LOG.error("unexpected error", e);
        return body(ApiError.internal());
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        int status = statusCode.value();
        ApiError error;
        if (status >= 500) {
            LOG.error("framework error {}", status, ex);
            error = ApiError.internal();
        } else {
            error = switch (status) {
                case 400 -> new ApiError(400, InvalidInputException.invalidRequest().code(),
                        InvalidInputException.invalidRequest().getMessage());
                case 404 -> ApiError.notFound();
                case 405 -> ApiError.methodNotAllowed();
                case 406 -> ApiError.notAcceptable();
                case 415 -> ApiError.unsupportedMediaType();
                default -> ApiError.requestError(status);
            };
        }
        // keep protocol headers such as Allow on a 405; the body is always our JSON
        HttpHeaders copy = new HttpHeaders();
        if (headers != null) {
            copy.putAll(headers);
        }
        copy.setContentType(MediaType.APPLICATION_JSON);
        Object text = error.toJson(mapper);
        return new ResponseEntity<>(text, copy, HttpStatusCode.valueOf(error.status()));
    }

    private ResponseEntity<String> body(ApiError error) {
        return ResponseEntity.status(error.status()).contentType(MediaType.APPLICATION_JSON).body(error.toJson(mapper));
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/web/AuditController.java`

`````java
package com.senior.pocketbank.infrastructure.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.application.AuditApplicationService;

import tools.jackson.databind.json.JsonMapper;

/** Infrastructure (web adapter): {@code GET /api/v1/audit/summary}, the books check. A thin controller. */
@RestController
@RequestMapping("/api/v1")
public class AuditController {

    private final AuditApplicationService audit;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param audit  the audit use case
     * @param mapper the single web-layer mapper
     */
    public AuditController(AuditApplicationService audit, JsonMapper mapper) {
        this.audit = audit;
        this.mapper = mapper;
    }

    /** The audit summary. */
    @GetMapping("/audit/summary")
    public ResponseEntity<String> summary() {
        return Responses.ok(mapper, audit.summary());
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/web/BodyReader.java`

`````java
package com.senior.pocketbank.infrastructure.web;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Set;

import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;

import com.senior.pocketbank.application.InvalidInputException;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Infrastructure (web adapter): reads and strictly parses POST bodies. The body is read and parsed here, not by Spring's
 * message converter, so the strictness does not depend on a framework default: malformed JSON, trailing tokens, duplicate
 * properties, unknown properties, missing properties and values of the wrong JSON type are all {@code invalid_request},
 * and a number can never be coerced into a string. Parser messages are never returned (they may quote the body).
 */
public final class BodyReader {

    /** Largest accepted body: a transfer request is far smaller. */
    static final int MAX_BODY_BYTES = 4096;

    private final JsonMapper mapper;

    /**
     * Creates the reader.
     *
     * @param mapper the single strict web-layer mapper
     */
    public BodyReader(JsonMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * Content-Type must be application/json; a charset parameter is allowed but only UTF-8 (415 otherwise).
     *
     * @param request the request
     */
    public void requireJson(HttpServletRequest request) {
        checkContentType(request.getContentType());
    }

    /**
     * The content type rule on its own (testable without a servlet request).
     *
     * @param contentType the raw Content-Type header value, may be null
     * @throws ApiException 415 when it is not application/json in UTF-8
     */
    static void checkContentType(String contentType) {
        if (contentType == null) {
            throw new ApiException(ApiError.unsupportedMediaType());
        }
        MediaType type;
        try {
            type = MediaType.parseMediaType(contentType);
        } catch (InvalidMediaTypeException e) {
            throw new ApiException(ApiError.unsupportedMediaType());
        }
        if (!MediaType.APPLICATION_JSON.equalsTypeAndSubtype(type)) {
            throw new ApiException(ApiError.unsupportedMediaType());
        }
        if (type.getCharset() != null && !StandardCharsets.UTF_8.equals(type.getCharset())) {
            throw new ApiException(ApiError.unsupportedMediaType());
        }
    }

    /**
     * Reads the request body (at most {@link #MAX_BODY_BYTES}).
     *
     * @param request the request
     * @return the raw bytes
     * @throws IOException when the stream fails
     */
    public byte[] readBytes(HttpServletRequest request) throws IOException {
        byte[] bytes;
        try (InputStream in = request.getInputStream()) {
            bytes = in.readNBytes(MAX_BODY_BYTES + 1);
        }
        if (bytes.length > MAX_BODY_BYTES) {
            throw InvalidInputException.invalidRequest();
        }
        return bytes;
    }

    /**
     * Parses a body that must be a JSON object whose property names are all in {@code allowed}.
     *
     * @param bytes   the raw body
     * @param allowed the known property names
     * @return the object node
     * @throws InvalidInputException for every shape problem
     */
    public JsonNode readObject(byte[] bytes, Set<String> allowed) {
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException e) {
            throw InvalidInputException.invalidRequest();
        }
        if (text.isBlank()) {
            throw InvalidInputException.invalidRequest(); // an empty body
        }
        JsonNode root;
        try {
            root = mapper.readTree(text);
        } catch (JacksonException e) {
            throw InvalidInputException.invalidRequest();
        }
        if (root == null || !root.isObject()) {
            throw InvalidInputException.invalidRequest();
        }
        for (String name : root.propertyNames()) {
            if (!allowed.contains(name)) {
                throw InvalidInputException.invalidRequest();
            }
        }
        return root;
    }

    /**
     * A required property that must be a JSON string.
     *
     * @param root  the object
     * @param field the property name
     * @return the string value
     */
    public static String requiredString(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isString()) {
            throw InvalidInputException.invalidRequest();
        }
        return node.stringValue();
    }

    /**
     * A required property that must be a JSON integer that fits a long (a string, a fraction, an exponent form and a value
     * beyond the long range are all invalid).
     *
     * @param root  the object
     * @param field the property name
     * @return the value
     */
    public static long requiredInteger(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isIntegralNumber() || !node.canConvertToLong()) {
            throw InvalidInputException.invalidRequest();
        }
        return node.longValue();
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/web/LabController.java`

`````java
package com.senior.pocketbank.infrastructure.web;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.application.LabApplicationService;

import tools.jackson.databind.json.JsonMapper;

/**
 * Infrastructure (web adapter): the lab endpoints {@code POST /lab/reset}, {@code POST /lab/failure?at=...} and
 * {@code GET /lab/info}, present only with {@code pocketbank.lab.enabled=true}. Loopback only and without a token (ADR-014,
 * known defect 5): never enable lab mode outside a lab. POST bodies are ignored (they are empty).
 */
@RestController
@RequestMapping("/lab")
@ConditionalOnProperty(name = "pocketbank.lab.enabled", havingValue = "true")
public class LabController {

    private final LabApplicationService lab;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param lab    the lab use cases
     * @param mapper the single web-layer mapper
     */
    public LabController(LabApplicationService lab, JsonMapper mapper) {
        this.lab = lab;
        this.mapper = mapper;
    }

    /** Restores the demo state and disarms the failure point. */
    @PostMapping("/reset")
    public ResponseEntity<String> reset() {
        return Responses.ok(mapper, lab.reset());
    }

    /** Arms a failure point (400 invalid_request for any other value, the armed point is left alone). */
    @PostMapping("/failure")
    public ResponseEntity<String> failure(@RequestParam(value = "at", required = false) String at) {
        return Responses.ok(mapper, lab.armFailure(at));
    }

    /** Describes the running variant. */
    @GetMapping("/info")
    public ResponseEntity<String> info() {
        return Responses.ok(mapper, lab.info());
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/web/LabDisabledController.java`

`````java
package com.senior.pocketbank.infrastructure.web;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Infrastructure (web adapter): answers every {@code /lab/**} request, any method, with 404 {@code not_found} while lab mode
 * is off, so the lab path family never reveals itself through a 405. Exists only when {@code pocketbank.lab.enabled} is
 * false or absent, so it never competes with {@link LabController}.
 */
@RestController
@ConditionalOnProperty(name = "pocketbank.lab.enabled", havingValue = "false", matchIfMissing = true)
public class LabDisabledController {

    /** Handles all HTTP methods (no {@code method} restriction on the mapping). */
    @RequestMapping("/lab/**")
    public void notFound() {
        throw new ApiException(ApiError.notFound());
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/web/Responses.java`

`````java
package com.senior.pocketbank.infrastructure.web;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import com.senior.pocketbank.application.AccountView;

import tools.jackson.databind.json.JsonMapper;

/**
 * Infrastructure (web adapter): builds success responses as JSON text from the single mapper, so the exact status, the
 * field order and the content type are under this adapter's control (no dependence on message converter selection).
 */
public final class Responses {

    private Responses() {
    }

    /**
     * Wrapper of the account list: {@code {"accounts":[...]}}.
     *
     * @param accounts the accounts ordered by id
     */
    public record AccountsBody(List<AccountView> accounts) {
    }

    /**
     * A JSON response with a status.
     *
     * @param mapper the single mapper
     * @param status the HTTP status
     * @param body   the object to serialise
     * @return the response entity holding the JSON text
     */
    static ResponseEntity<String> json(JsonMapper mapper, int status, Object body) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON)
                .body(mapper.writeValueAsString(body));
    }

    /**
     * A 200 JSON response.
     *
     * @param mapper the single mapper
     * @param body   the object to serialise
     * @return the response entity holding the JSON text
     */
    static ResponseEntity<String> ok(JsonMapper mapper, Object body) {
        return json(mapper, 200, body);
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/web/TransferController.java`

`````java
package com.senior.pocketbank.infrastructure.web;

import java.io.IOException;
import java.util.Set;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.application.TransferApplicationService;
import com.senior.pocketbank.application.TransferCommand;
import com.senior.pocketbank.application.TransferResult;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Infrastructure (web adapter): {@code POST /api/v1/transfers} and {@code GET /api/v1/transfers/{id}}. A thin controller:
 * it checks the HTTP shape (media type, strict JSON), builds one command for the application service and maps the result to
 * a status and headers (201 created, 200 with {@code Idempotent-Replay: true} for a replay).
 *
 * <p>Order of checks in the controller: media type, then the JSON shape, then the Idempotency-Key header (judged inside the
 * application service), so a malformed body is reported before a bad key.
 */
@RestController
@RequestMapping("/api/v1")
public class TransferController {

    private static final Set<String> FIELDS = Set.of("fromAccount", "toAccount", "amountMinor");

    private final TransferApplicationService transfers;
    private final BodyReader reader;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param transfers the transfer use case
     * @param mapper    the single web-layer mapper
     */
    public TransferController(TransferApplicationService transfers, JsonMapper mapper) {
        this.transfers = transfers;
        this.reader = new BodyReader(mapper);
        this.mapper = mapper;
    }

    /**
     * Creates a transfer, or replays an earlier identical request.
     *
     * @param key     the Idempotency-Key header, null when absent
     * @param request the request (the body is read here, strictly)
     * @return 201 with the transfer, or 200 with the stored transfer and {@code Idempotent-Replay: true}
     * @throws IOException when the body stream fails
     */
    @PostMapping("/transfers")
    public ResponseEntity<String> create(
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            HttpServletRequest request) throws IOException {
        reader.requireJson(request);
        JsonNode root = reader.readObject(reader.readBytes(request), FIELDS);
        String from = BodyReader.requiredString(root, "fromAccount");
        String to = BodyReader.requiredString(root, "toAccount");
        long amount = BodyReader.requiredInteger(root, "amountMinor");

        TransferResult result = transfers.transfer(new TransferCommand(key, from, to, amount));
        if (result.replayed()) {
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).header("Idempotent-Replay", "true")
                    .body(mapper.writeValueAsString(result.transfer()));
        }
        return Responses.json(mapper, 201, result.transfer());
    }

    /**
     * One stored transfer.
     *
     * @param id the transfer id (404 when ill-formed or unknown)
     * @return 200 with the transfer
     */
    @GetMapping("/transfers/{id}")
    public ResponseEntity<String> get(@PathVariable("id") String id) {
        return Responses.ok(mapper, transfers.get(id));
    }
}
`````

## `variants/onion/src/main/java/com/senior/pocketbank/infrastructure/web/WebMapperConfig.java`

`````java
package com.senior.pocketbank.infrastructure.web;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Infrastructure (web adapter): the strict JSON mapper shared by the controllers, the error handler and the body reader.
 * It lives in the web adapter (not in the configuration adapter) because only the web adapter uses it, and adapters must not
 * depend on each other. Because this bean exists, Boot's own mapper auto-configuration backs off.
 */
@Configuration(proxyBeanMethods = false)
public class WebMapperConfig {

    /**
     * The mapper bean.
     *
     * @return the strict mapper
     */
    @Bean
    public JsonMapper pocketBankJsonMapper() {
        return create();
    }

    /**
     * Builds the strict mapper (Jackson 3 mappers are immutable and thread safe):
     * <ul>
     *   <li>duplicate property names and trailing tokens are errors, unknown properties are errors;</li>
     *   <li>property order is the record component order: alphabetical sorting is switched off explicitly, so the JSON
     *       shape of the contract does not depend on a Jackson default;</li>
     *   <li>timestamps are Strings in every DTO, so no time module is needed.</li>
     * </ul>
     *
     * @return a new mapper
     */
    public static JsonMapper create() {
        return JsonMapper.builder()
                .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
                .build();
    }
}
`````

## `variants/onion/src/main/resources/application.properties`

`````properties
# PocketBank Architecture Lab, ONION variant (Week 06). GENERATED / NOT EXECUTED: no value here was verified by running.
# Every ${...} placeholder only reads the environment and has an empty or fixed default; no secret is stored in this file.

# ---- HTTP server ----
# Loopback only: a local lab (ADR-014). StartupChecks refuse any other address.
server.address=127.0.0.1
server.port=20604

spring.main.banner-mode=off
# The web adapter answers every error in the contract body; Boot's problem details and static resources stay off.
spring.mvc.problemdetails.enabled=false
spring.web.resources.add-mappings=false

# ---- Actuator: health only, and health must not depend on the database ----
management.endpoints.web.exposure.include=health
management.endpoint.health.show-details=never
management.health.db.enabled=false

# ---- Data source (used only when pocketbank.persistence=jdbc; Hikari connects lazily) ----
# One schema per variant; the password is read from the environment variable PB_DB_PASSWORD only.
spring.datasource.url=${pocketbank.db.url:jdbc:postgresql://127.0.0.1:20605/pocketbank?currentSchema=pb_onion}
spring.datasource.username=${pocketbank.db.user:pocketbank_app}
spring.datasource.password=${PB_DB_PASSWORD:}

# ---- PocketBank ----
# persistence: memory (default of this variant) or jdbc. Swapping needs no change in core or application.
pocketbank.persistence=memory
# true exposes /lab/** (loopback only, no token). false: every method on /lab/** answers 404 not_found.
pocketbank.lab.enabled=false
`````

## `variants/onion/src/main/resources/db/schema.sql`

`````sql
-- PocketBank Architecture Lab, ONION variant: schema of the jdbc persistence adapter. GENERATED / NOT EXECUTED.
-- Applied by SchemaInitializer at startup (statement by statement, split at semicolons: keep a semicolon out of every
-- statement and out of every comment). Idempotent. The tables are created in the schema selected by the JDBC URL parameter
-- currentSchema (pb_onion); no statement names a schema.

CREATE SEQUENCE IF NOT EXISTS transfer_seq START 1;

CREATE TABLE IF NOT EXISTS accounts (
    id            text   PRIMARY KEY CHECK (id ~ '^[A-Za-z0-9-]{1,32}$'),
    holder        text   NOT NULL,
    balance_minor bigint NOT NULL CHECK (balance_minor >= 0),
    opening_minor bigint NOT NULL CHECK (opening_minor >= 0)
);

CREATE TABLE IF NOT EXISTS transfers (
    id                 text        PRIMARY KEY,
    idempotency_key    text        NOT NULL UNIQUE,
    request_hash       text        NOT NULL,
    from_account       text        NOT NULL REFERENCES accounts (id),
    to_account         text        NOT NULL REFERENCES accounts (id),
    amount_minor       bigint      NOT NULL CHECK (amount_minor > 0),
    from_balance_minor bigint      NOT NULL,
    to_balance_minor   bigint      NOT NULL,
    created_at         timestamptz NOT NULL,
    CHECK (from_account <> to_account)
);

CREATE TABLE IF NOT EXISTS ledger_entries (
    id                  bigserial PRIMARY KEY,
    transfer_id         text      NOT NULL REFERENCES transfers (id),
    account_id          text      NOT NULL REFERENCES accounts (id),
    direction           text      NOT NULL CHECK (direction IN ('DEBIT', 'CREDIT')),
    amount_minor        bigint    NOT NULL CHECK (amount_minor > 0),
    balance_after_minor bigint    NOT NULL CHECK (balance_after_minor >= 0),
    UNIQUE (transfer_id, direction)
);
`````

## `tools/Compare.java`

`````java
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Compare: counts coupling and testability metrics of the PocketBank variants (Week 06 comparison tool).
 *
 * <p>Single-file source program, JDK only, nothing is written and no verdict is given. Run it from week-06:
 * <pre>java tools/Compare.java --variants variants [--format flat|table]</pre>
 *
 * <p>It walks {@code <variants>/<name>/src/main/java} and {@code src/test/java} and counts by TEXT (lines that start
 * with {@code import}, {@code interface}, {@code @Test}) after removing comments, string literals and text blocks with a
 * simple scanner; a construct that scanner does not know can still distort a number, so the figures are indicative
 * (brief defect 14).
 */
public final class Compare {

    private static final String USAGE = String.join("\n",
            "Usage: java tools/Compare.java --variants DIR [--format flat|table]",
            "",
            "  --variants DIR   directory that holds one sub-directory per variant (each with src/main/java",
            "                   and src/test/java), for example 'variants' when run from week-06",
            "  --format F       flat (default): one line 'variant.<name>.<key>=<value>' per metric",
            "                   table: one aligned text table, one row per variant",
            "  --help           print this text and exit 0",
            "",
            "Metrics (keys, in this order):",
            "  main_files               .java files under src/main/java",
            "  main_lines               lines in those files",
            "  main_packages            distinct package declarations in main",
            "  inner_files              main files in the inner rings of the variant",
            "                           (layered: service, model; clean: entity, usecase;",
            "                            hexagonal: domain, application; onion: core, application)",
            "  inner_spring_imports     'org.springframework' import lines in inner files",
            "  inner_jdbc_imports       java.sql, javax.sql, jakarta, org.springframework.jdbc import lines in inner files",
            "  framework_imports_total  org.springframework, jakarta, tools.jackson and com.fasterxml.jackson import",
            "                           lines in all main files",
            "  transactional_sites      '<n>:<files>': n = code lines that mention @Transactional or TransactionTemplate",
            "                           (comments and string literals ignored), files = the main files that contain",
            "                           them as relative paths separated by ';' ('none' when n is 0); no blanks",
            "  ports_or_interfaces      interface declarations in main",
            "  test_files               .java files under src/test/java",
            "  test_methods             lines that start with @Test (not @TestConfiguration and the like)",
            "  tests_with_spring        test files that import org.springframework",
            "  tests_plain              test files that do not",
            "",
            "Exit status: 0 the comparison ran, 1 a source file could not be read, 2 usage error.");

    /** Output keys after the variant name, in output order. */
    private static final List<String> KEYS = List.of("main_files", "main_lines", "main_packages", "inner_files",
            "inner_spring_imports", "inner_jdbc_imports", "framework_imports_total", "transactional_sites",
            "ports_or_interfaces", "test_files", "test_methods", "tests_with_spring", "tests_plain");

    /** The variants in the order of the curriculum; unknown directories follow in alphabetical order. */
    private static final List<String> KNOWN_ORDER = List.of("layered", "clean", "hexagonal", "onion");

    /** Inner rings per variant: the sub-packages of com.senior.pocketbank that count as the inside. */
    private static final Map<String, List<String>> INNER_RINGS = Map.of(
            "layered", List.of("service", "model"),
            "clean", List.of("entity", "usecase"),
            "hexagonal", List.of("domain", "application"),
            "onion", List.of("core", "application"));

    private static final String ROOT_PACKAGE = "com.senior.pocketbank";
    private static final List<String> SPRING_PREFIXES = List.of("org.springframework.");
    private static final List<String> JDBC_PREFIXES =
            List.of("java.sql.", "javax.sql.", "jakarta.", "org.springframework.jdbc.");
    private static final List<String> FRAMEWORK_PREFIXES =
            List.of("org.springframework.", "jakarta.", "tools.jackson.", "com.fasterxml.jackson.");

    private static final Pattern INTERFACE_DECLARATION = Pattern.compile(
            "^(?:(?:public|protected|private|static|abstract|sealed|non-sealed|strictfp)\\s+)*interface\\s+[A-Za-z_].*");
    private static final Pattern TEST_ANNOTATION = Pattern.compile("^@Test(?![A-Za-z0-9_$]).*");

    /**
     * One parsed source file: the raw lines (for the line count) and the same lines with comments, string literals,
     * character literals and text blocks removed (for every other metric, so that a word inside a comment or a string
     * is never counted as code).
     */
    private record Source(String path, List<String> lines, List<String> code, String pkg, List<String> imports) {
    }

    private Compare() {
    }

    /** Entry point: parses the arguments, prints the comparison, exits with 0, 1 or 2. */
    public static void main(String[] args) {
        int status = run(args);
        System.out.flush();
        System.exit(status);
    }

    private static int run(String[] args) {
        String variantsArg = null;
        String format = "flat";
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (arg.equals("--help") || arg.equals("-h")) {
                emit(USAGE);
                return 0;
            } else if (arg.equals("--variants")) {
                if (i + 1 >= args.length) {
                    return usageError("--variants needs a directory");
                }
                i++;
                variantsArg = args[i];
            } else if (arg.equals("--format")) {
                if (i + 1 >= args.length) {
                    return usageError("--format needs flat or table");
                }
                i++;
                format = args[i];
            } else {
                return usageError("unknown argument: " + arg);
            }
        }
        if (variantsArg == null) {
            return usageError("--variants is required");
        }
        if (!format.equals("flat") && !format.equals("table")) {
            return usageError("--format must be flat or table, not " + format);
        }
        Path variantsDir;
        try {
            variantsDir = Path.of(variantsArg);
        } catch (InvalidPathException e) {
            return usageError("not a valid path: " + variantsArg);
        }
        if (!Files.isDirectory(variantsDir)) {
            return usageError("not a directory: " + variantsArg);
        }
        try {
            List<String> names = variantNames(variantsDir);
            if (names.isEmpty()) {
                return usageError("no variant (a sub-directory with a src directory) found under " + variantsArg);
            }
            Map<String, Map<String, String>> rows = new LinkedHashMap<>();
            for (String name : names) {
                rows.put(name, measure(variantsDir.resolve(name), name));
            }
            if (format.equals("flat")) {
                printFlat(rows);
            } else {
                printTable(rows);
            }
            return 0;
        } catch (IOException e) {
            System.err.println("compare: cannot read the sources: " + e.getMessage());
            return 1;
        }
    }

    private static int usageError(String message) {
        System.err.println("compare: " + message);
        System.err.println();
        System.err.println(USAGE);
        return 2;
    }

    // ------------------------------------------------------------------------------------------ discovery

    private static List<String> variantNames(Path variantsDir) throws IOException {
        List<String> names = new ArrayList<>();
        try (Stream<Path> children = Files.list(variantsDir)) {
            for (Path child : children.toList()) {
                if (Files.isDirectory(child) && Files.isDirectory(child.resolve("src"))) {
                    names.add(child.getFileName().toString());
                }
            }
        }
        names.sort(Comparator.<String>comparingInt(Compare::rank).thenComparing(Comparator.<String>naturalOrder()));
        return names;
    }

    private static int rank(String name) {
        int index = KNOWN_ORDER.indexOf(name);
        return index < 0 ? KNOWN_ORDER.size() : index;
    }

    // ------------------------------------------------------------------------------------------ reading

    private static List<Source> readAll(Path root) throws IOException {
        List<Source> sources = new ArrayList<>();
        if (!Files.isDirectory(root)) {
            return sources;
        }
        List<Path> files;
        try (Stream<Path> walk = Files.walk(root)) {
            files = walk.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith(".java"))
                    .sorted()
                    .toList();
        }
        for (Path file : files) {
            sources.add(read(root, file));
        }
        return sources;
    }

    private static Source read(Path root, Path file) throws IOException {
        String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        List<String> lines = text.lines().toList();
        List<String> code = stripNonCode(lines);
        String pkg = "";
        List<String> imports = new ArrayList<>();
        for (String line : code) {
            if (pkg.isEmpty() && line.startsWith("package ") && line.contains(";")) {
                pkg = line.substring("package ".length(), line.indexOf(';')).trim();
            } else if (line.startsWith("import ")) {
                imports.add(importedName(line));
            }
        }
        String relative = root.relativize(file).toString().replace('\\', '/');
        return new Source(relative, lines, code, pkg, imports);
    }

    /**
     * Removes comments (line and block, also across lines), string literals, character literals and text blocks from
     * Java source lines and trims each result. A string or character literal is replaced by nothing, so a line that
     * is only a literal (a continued string) becomes empty. The result has one entry per input line.
     */
    private static List<String> stripNonCode(List<String> lines) {
        List<String> result = new ArrayList<>(lines.size());
        boolean inBlockComment = false;
        boolean inTextBlock = false;
        for (String line : lines) {
            StringBuilder out = new StringBuilder();
            int i = 0;
            int n = line.length();
            while (i < n) {
                char c = line.charAt(i);
                if (inBlockComment) {
                    if (line.startsWith("*/", i)) {
                        inBlockComment = false;
                        i += 2;
                    } else {
                        i++;
                    }
                } else if (inTextBlock) {
                    if (c == '\\') {
                        i += 2;
                    } else if (line.startsWith("\"\"\"", i)) {
                        inTextBlock = false;
                        i += 3;
                    } else {
                        i++;
                    }
                } else if (line.startsWith("//", i)) {
                    break;
                } else if (line.startsWith("/*", i)) {
                    inBlockComment = true;
                    i += 2;
                } else if (line.startsWith("\"\"\"", i)) {
                    inTextBlock = true;
                    i += 3;
                } else if (c == '"' || c == '\'') {
                    i++;
                    while (i < n && line.charAt(i) != c) {
                        i += line.charAt(i) == '\\' ? 2 : 1;
                    }
                    i++;
                } else {
                    out.append(c);
                    i++;
                }
            }
            result.add(out.toString().trim());
        }
        return result;
    }

    /** The imported name of an import line: without 'import', without 'static', without the semicolon. */
    private static String importedName(String line) {
        String name = line.substring("import ".length());
        int semicolon = name.indexOf(';');
        if (semicolon >= 0) {
            name = name.substring(0, semicolon);
        }
        name = name.trim();
        if (name.startsWith("static ")) {
            name = name.substring("static ".length()).trim();
        }
        return name;
    }

    // ------------------------------------------------------------------------------------------ metrics

    private static Map<String, String> measure(Path variantDir, String name) throws IOException {
        List<Source> main = readAll(variantDir.resolve("src").resolve("main").resolve("java"));
        List<Source> tests = readAll(variantDir.resolve("src").resolve("test").resolve("java"));
        List<String> rings = INNER_RINGS.getOrDefault(name, List.of());

        long mainLines = 0;
        Set<String> packages = new TreeSet<>();
        int innerFiles = 0;
        int innerSpring = 0;
        int innerJdbc = 0;
        int frameworkTotal = 0;
        int interfaces = 0;
        int transactionalUses = 0;
        List<String> transactionalSites = new ArrayList<>();
        for (Source source : main) {
            mainLines += source.lines().size();
            if (!source.pkg().isEmpty()) {
                packages.add(source.pkg());
            }
            frameworkTotal += countImports(source, FRAMEWORK_PREFIXES);
            if (isInner(source, rings)) {
                innerFiles++;
                innerSpring += countImports(source, SPRING_PREFIXES);
                innerJdbc += countImports(source, JDBC_PREFIXES);
            }
            boolean transactional = false;
            for (String line : source.code()) {
                if (line.isEmpty() || line.startsWith("import ")) {
                    continue;
                }
                if (INTERFACE_DECLARATION.matcher(line).matches()) {
                    interfaces++;
                }
                if (line.contains("@Transactional") || line.contains("TransactionTemplate")) {
                    transactional = true;
                    transactionalUses++;
                }
            }
            if (transactional) {
                transactionalSites.add(source.path());
            }
        }

        int testMethods = 0;
        int testsWithSpring = 0;
        for (Source source : tests) {
            if (countImports(source, SPRING_PREFIXES) > 0) {
                testsWithSpring++;
            }
            for (String line : source.code()) {
                if (TEST_ANNOTATION.matcher(line).matches()) {
                    testMethods++;
                }
            }
        }

        Map<String, String> values = new LinkedHashMap<>();
        values.put("main_files", String.valueOf(main.size()));
        values.put("main_lines", String.valueOf(mainLines));
        values.put("main_packages", String.valueOf(packages.size()));
        values.put("inner_files", String.valueOf(innerFiles));
        values.put("inner_spring_imports", String.valueOf(innerSpring));
        values.put("inner_jdbc_imports", String.valueOf(innerJdbc));
        values.put("framework_imports_total", String.valueOf(frameworkTotal));
        // Format "<uses>:<file>;<file>" (one token without blanks, so that scripts can read it as one field).
        values.put("transactional_sites", transactionalUses + ":"
                + (transactionalSites.isEmpty() ? "none" : String.join(";", transactionalSites)));
        values.put("ports_or_interfaces", String.valueOf(interfaces));
        values.put("test_files", String.valueOf(tests.size()));
        values.put("test_methods", String.valueOf(testMethods));
        values.put("tests_with_spring", String.valueOf(testsWithSpring));
        values.put("tests_plain", String.valueOf(tests.size() - testsWithSpring));
        return values;
    }

    /** True when the file's package is one of the inner rings (or below it) of the variant. */
    private static boolean isInner(Source source, List<String> rings) {
        for (String ring : rings) {
            String base = ROOT_PACKAGE + "." + ring;
            if (source.pkg().equals(base) || source.pkg().startsWith(base + ".")) {
                return true;
            }
        }
        return false;
    }

    private static int countImports(Source source, List<String> prefixes) {
        int count = 0;
        for (String imported : source.imports()) {
            for (String prefix : prefixes) {
                if (imported.startsWith(prefix)) {
                    count++;
                    break;
                }
            }
        }
        return count;
    }

    // ------------------------------------------------------------------------------------------ output

    private static void printFlat(Map<String, Map<String, String>> rows) {
        for (Map.Entry<String, Map<String, String>> row : rows.entrySet()) {
            for (String key : KEYS) {
                emit("variant." + row.getKey() + "." + key + "=" + row.getValue().get(key));
            }
        }
    }

    /** Prints one line with a plain LF (not the platform separator) so that shell scripts never see a stray CR. */
    private static void emit(String text) {
        System.out.print(text + "\n");
    }

    private static void printTable(Map<String, Map<String, String>> rows) {
        List<String> header = new ArrayList<>();
        header.add("variant");
        header.addAll(KEYS);
        List<List<String>> cells = new ArrayList<>();
        for (Map.Entry<String, Map<String, String>> row : rows.entrySet()) {
            List<String> line = new ArrayList<>();
            line.add(row.getKey());
            for (String key : KEYS) {
                line.add(row.getValue().get(key));
            }
            cells.add(line);
        }
        int[] widths = new int[header.size()];
        for (int c = 0; c < header.size(); c++) {
            widths[c] = header.get(c).length();
            for (List<String> line : cells) {
                widths[c] = Math.max(widths[c], line.get(c).length());
            }
        }
        emit(formatRow(header, widths));
        StringBuilder rule = new StringBuilder();
        for (int c = 0; c < widths.length; c++) {
            if (c > 0) {
                rule.append("-+-");
            }
            rule.append("-".repeat(widths[c]));
        }
        emit(rule.toString());
        for (List<String> line : cells) {
            emit(formatRow(line, widths));
        }
    }

    private static String formatRow(List<String> cells, int[] widths) {
        StringBuilder out = new StringBuilder();
        for (int c = 0; c < cells.size(); c++) {
            if (c > 0) {
                out.append(" | ");
            }
            String cell = cells.get(c);
            out.append(cell).append(" ".repeat(widths[c] - cell.length()));
        }
        return out.toString().stripTrailing();
    }
}
`````

