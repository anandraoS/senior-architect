# Source listing B - tests

Status: GENERATED / NOT EXECUTED. Produced by `00-foundation/shared/tools/gen-source-listing.sh` from the files on disk; do not hand-edit.
Regenerate after any source change: `bash 00-foundation/shared/tools/gen-source-listing.sh week-06` (run from the repository root).

Every test source file.

Every file is shown completely. The sha256 lets you check that a copy of the file is identical to the one listed.

## Index

| # | File | Lines | sha256 |
|---|---|---|---|
| 1 | `variants/clean/src/test/java/com/senior/pocketbank/ArchitectureRules.java` | 96 | `e9a15bb9136106ce359727233a1de0c83c447f1ff03a65a001929a985b388d7b` |
| 2 | `variants/clean/src/test/java/com/senior/pocketbank/ArchitectureTest.java` | 78 | `ab9528158d1f51dbddcdcc2aaa9e52dd038e373d3076b19d3755f02b9f4f04f1` |
| 3 | `variants/clean/src/test/java/com/senior/pocketbank/ArchitectureViolationProbeTest.java` | 111 | `3166fcbfdef3db2e68fe0a1fd9095f1a2f9fb3dfbe0accfaf061819524494eda` |
| 4 | `variants/clean/src/test/java/com/senior/pocketbank/VariantContractTest.java` | 29 | `c830ebdc0d0dc9214a46e4c67a8c15d7d19b241d0937fb0124c1325d862979bc` |
| 5 | `variants/clean/src/test/java/com/senior/pocketbank/adapter/persistence/jdbc/JdbcAdapterTest.java` | 212 | `667207417848d43272160618c6d95815bcc28dcca61fb8077e32377aa9a6e3f1` |
| 6 | `variants/clean/src/test/java/com/senior/pocketbank/adapter/persistence/jdbc/SchemaScriptAdapterTest.java` | 70 | `e29df4e8a53d4cbca81b2816779e9ddab542333c409b0316007f25d06135bfdd` |
| 7 | `variants/clean/src/test/java/com/senior/pocketbank/adapter/persistence/jdbc/probe/memorydep/JdbcDependsOnMemoryProbe.java` | 13 | `783e8cc8e447ddcf94144c6ab49f91799e1124423f12a5d9138ed5b88117dbf9` |
| 8 | `variants/clean/src/test/java/com/senior/pocketbank/adapter/persistence/memory/MemoryLockAdapterTest.java` | 206 | `b4e013dabb471591bea6d9ed5555293e84270ccd5d807e7bb08685e5ae0a8450` |
| 9 | `variants/clean/src/test/java/com/senior/pocketbank/adapter/persistence/memory/MemoryOrderingAdapterTest.java` | 100 | `a1053672b9db46d80bf0b06175729fa19ec1fe74feb2e468dce9097997ea21ec` |
| 10 | `variants/clean/src/test/java/com/senior/pocketbank/adapter/persistence/memory/MemoryRollbackAdapterTest.java` | 149 | `3ec6cd642f3c1993c352f805840b102209197e3ab0375797ef40fe62ed977bf1` |
| 11 | `variants/clean/src/test/java/com/senior/pocketbank/adapter/persistence/memory/MemoryWorld.java` | 41 | `bf3250050c12bed18ad53f4004525aca81837186f885fe03caaac0ed3f44fc71` |
| 12 | `variants/clean/src/test/java/com/senior/pocketbank/adapter/persistence/memory/probe/jdbcdep/MemoryDependsOnJdbcProbe.java` | 13 | `816cd9af47bf72e111b77652aef71d82eab40f95b3d23f755a34041d3b6b22ee` |
| 13 | `variants/clean/src/test/java/com/senior/pocketbank/adapter/persistence/memory/probe/webdep/PersistenceDependsOnWebProbe.java` | 13 | `c5bbc680227a9ef4a81925437aeb0d82bffd419eafe814dfe8fa197af127ef0d` |
| 14 | `variants/clean/src/test/java/com/senior/pocketbank/adapter/web/RequestBodiesPlainTest.java` | 165 | `2b4edb7e74a14a8980ba902dd10510cce1db2657cd18dc92a2848c9dd91ab171` |
| 15 | `variants/clean/src/test/java/com/senior/pocketbank/adapter/web/TransferPresenterPlainTest.java` | 127 | `c9c4ba665e9c3695c560deb5cba219a01c0b6cd12951d07e9009564886c19102` |
| 16 | `variants/clean/src/test/java/com/senior/pocketbank/adapter/web/probe/applicationdep/WebDependsOnApplicationProbe.java` | 13 | `819428ebe6ebeb07587ba8780f4bead304591790e2c4077e11151891aa10370d` |
| 17 | `variants/clean/src/test/java/com/senior/pocketbank/adapter/web/probe/frameworkdep/WebUsesFrameworkProbe.java` | 13 | `ff8de6b176bde0fa92c772a8b20324c4e62f78ee28b90ddc97dc723c34c2b97a` |
| 18 | `variants/clean/src/test/java/com/senior/pocketbank/adapter/web/probe/persistencedep/WebDependsOnPersistenceProbe.java` | 13 | `6c3a86885c877514182a12b8842e8dcfbb08130b04d72782c2dc9266aa21a09e` |
| 19 | `variants/clean/src/test/java/com/senior/pocketbank/entity/AccountPlainTest.java` | 86 | `db00ab358b42604fac5fb7bfbbfa81c3795b6da9224b15f7c00c993387470497` |
| 20 | `variants/clean/src/test/java/com/senior/pocketbank/entity/RequestFingerprintPlainTest.java` | 41 | `e409824adf8edb52cb36d54a7c5b86851c52b6b3c376bf9ce9fde42c89d6b3aa` |
| 21 | `variants/clean/src/test/java/com/senior/pocketbank/entity/TransferRulesPlainTest.java` | 82 | `0a6bd68ce4a50d2a4e8f9ea5278f2a29a8f42a3284b847f079bd212b807882bd` |
| 22 | `variants/clean/src/test/java/com/senior/pocketbank/entity/probe/jakartause/EntityUsesJakartaProbe.java` | 13 | `a45a26f714fe01278e3edc3a4f3ba9c3b09fd7ccaec271850c770791c2344bda` |
| 23 | `variants/clean/src/test/java/com/senior/pocketbank/entity/probe/usecasedep/EntityDependsOnUsecaseProbe.java` | 13 | `86e308a114712a2524b06b736204366cba6e62f67a6b0686d149c802388aa6a7` |
| 24 | `variants/clean/src/test/java/com/senior/pocketbank/framework/config/StartupChecksPlainTest.java` | 79 | `3ea8580f6736d68655310cc57296823984caeeb0570e3f23430eed8f4af70b64` |
| 25 | `variants/clean/src/test/java/com/senior/pocketbank/usecase/FailureKindPlainTest.java` | 37 | `1d0bb7c5d1e9b79699bcc51412c45e3eac916d8c746b555dfef199fe71aa2d94` |
| 26 | `variants/clean/src/test/java/com/senior/pocketbank/usecase/FakeBank.java` | 204 | `7e6b6597fb7f424b8034c9795a68c4f970eb9a427217c15a14f579a64873b66c` |
| 27 | `variants/clean/src/test/java/com/senior/pocketbank/usecase/QueryInteractorsPlainTest.java` | 151 | `83f4d6d9b5358520cb780b7c78db9135bcafa88bc123c46a95a210698f948be2` |
| 28 | `variants/clean/src/test/java/com/senior/pocketbank/usecase/RecordingTransferOutput.java` | 53 | `befcea18ec9a1d7836b9097f0c598e2184eddb7193a85c41e9c6e6d17c266563` |
| 29 | `variants/clean/src/test/java/com/senior/pocketbank/usecase/ScriptedFaultPoint.java` | 31 | `6bc0b2c151ca5818bce5280b08baff9380dbb04aabc0efc0836496368cc6154d` |
| 30 | `variants/clean/src/test/java/com/senior/pocketbank/usecase/TransferMoneyInteractorPlainTest.java` | 328 | `8094c4f8efb95b1eacd6c0adc67eda36bf8779590a3c6c6196f2cea7061f239b` |
| 31 | `variants/clean/src/test/java/com/senior/pocketbank/usecase/probe/adapterdep/UsecaseDependsOnAdapterProbe.java` | 13 | `1523c37c54928882c3d93935ac90bb2c7c106cf9eb9cf671d595669ee453b24c` |
| 32 | `variants/clean/src/test/java/com/senior/pocketbank/usecase/probe/springuse/UsecaseUsesSpringProbe.java` | 13 | `e02a7e03becfe4d06afb982a842bb1440e2a16fb97148476e65876f5f3dea58e` |
| 33 | `variants/clean/src/test/java/com/senior/pocketbank/usecase/probe/sqluse/UsecaseUsesJavaSqlProbe.java` | 13 | `1da4708cf7dac7c5c03b10c46b3ab961705f73fdff8b5a03f851a08d7df9340e` |
| 34 | `variants/hexagonal/src/test/java/com/senior/pocketbank/VariantContractTest.java` | 30 | `99115004ebf80edee7d77553d4afa8298be9ec1b481d9d912cb4f41e4721a924` |
| 35 | `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/in/web/TransferRequestParserPlainTest.java` | 157 | `261e74b76864c9dd65b4b7d0642048c065c60e24b296f82f04ce7715f10df04d` |
| 36 | `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/in/web/probe/WebUsesBootstrap.java` | 13 | `4923b8a4d36ff70a9774701bfa6493a33c15d62b151d2f121e151294d1650527` |
| 37 | `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/in/web/probe/WebUsesOutputPort.java` | 13 | `573831e1af041d460df60e65526873f1fa3931df498629231df6c3cb2c701927` |
| 38 | `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/in/web/probe/WebUsesPersistenceAdapter.java` | 13 | `7b6f8894414ec7abf8b2c7c8e1eab228f39c6c8fe13f6741c4f2235be6a3ee90` |
| 39 | `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/in/web/probe/WebUsesService.java` | 13 | `ba4bafc2459f70fa35b55014dbdd7515d5db8210d127453e23c1e8f56c0054b0` |
| 40 | `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/out/fault/FaultAdapterPlainTest.java` | 51 | `c2fbffc1b318f52f2c4c8d37ce10c684dd58d31b3341590e7d1181f540a0a217` |
| 41 | `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/out/fault/probe/FaultUsesBootstrap.java` | 13 | `835c1bf8bb75bed6066c70554eb385642ca3f3072125dea436b7fe5eae4e69ac` |
| 42 | `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/out/fault/probe/FaultUsesPersistence.java` | 13 | `4e377179acbdbef88c12508f680bb1e9c062912c632a76209c51dc8fea3b8811` |
| 43 | `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/out/persistence/jdbc/JdbcAdapterTest.java` | 291 | `5c8a70d209211bda4d6a1f7df9dbea81ce453d5735cdc3284e8693783f881555` |
| 44 | `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/out/persistence/jdbc/SchemaStatementsPlainTest.java` | 65 | `5295e4d008c8f7561819e0d5d597fa334ba5b85b4db12bdc438330e5247f3d70` |
| 45 | `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/out/persistence/jdbc/probe/JdbcUsesMemory.java` | 13 | `3267db64b6a477ad4193bde1f84b84bc8f355476d71c0f8c711de5706423a7bf` |
| 46 | `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/out/persistence/jdbc/probe/JdbcUsesService.java` | 14 | `1156105bbd90c565c513fb6a4a5377be553cfae8a4d108f633258fbb8cbb3d88` |
| 47 | `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/out/persistence/memory/MemoryAdapterTest.java` | 367 | `1ad3e13b6a6267e08d6a86d08a5e62a30c3111982ef1db26ded8cc52867f0061` |
| 48 | `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/out/persistence/memory/probe/MemoryUsesJdbc.java` | 13 | `4375e226d94d1a975b1aad254d6904120883bce99c7fa2648dea8c45f1cf5a50` |
| 49 | `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/out/persistence/memory/probe/PersistenceUsesFault.java` | 13 | `232d509cf1017096355b5d8ccad9fc78965e6fff659768e337a8c649070176e1` |
| 50 | `variants/hexagonal/src/test/java/com/senior/pocketbank/application/FakePorts.java` | 142 | `044411c5f5b940072438a0a7dc9d0c3668cf422e6b61fc8a30d2a4d6cbedfb7b` |
| 51 | `variants/hexagonal/src/test/java/com/senior/pocketbank/application/QueryServicesPlainTest.java` | 162 | `0bc3bfe616ba2429de222007b0599dfe66f72069cc662b9817611bfad355a76d` |
| 52 | `variants/hexagonal/src/test/java/com/senior/pocketbank/application/TransferMoneyServicePlainTest.java` | 204 | `6d3c47fd248dcffcc6762c985c564ec9ace91545cb55b913ffb2ab482e348f5a` |
| 53 | `variants/hexagonal/src/test/java/com/senior/pocketbank/application/probe/ApplicationUsesAdapter.java` | 13 | `38e004e811e65b356b57daf5ac463ac92f1905558be146865f76b96a9e444e92` |
| 54 | `variants/hexagonal/src/test/java/com/senior/pocketbank/application/probe/ApplicationUsesSpring.java` | 13 | `d7b04cdcda5548b1662777591a98223a7ecceb9d0468c12c24762630986d745b` |
| 55 | `variants/hexagonal/src/test/java/com/senior/pocketbank/application/probe/CycleApplicationSide.java` | 13 | `9bd888fcfb804621f6f94f88f4acbef32a9fc407facb84e8389a253da6923284` |
| 56 | `variants/hexagonal/src/test/java/com/senior/pocketbank/architecture/ArchitectureRules.java` | 128 | `fcb2d6f7beb71d46d978f29654f908f638212051aee472b854ab3f001af0cd08` |
| 57 | `variants/hexagonal/src/test/java/com/senior/pocketbank/architecture/ArchitectureTest.java` | 81 | `db8c6ed60b81942696e08064a749b1e6e6b1da3fe806419067306293f1ae1a75` |
| 58 | `variants/hexagonal/src/test/java/com/senior/pocketbank/architecture/ArchitectureViolationProbeTest.java` | 125 | `fa629a2645ee611232cc6d8eb5a31453beee959fede70709bc632212d3960bc4` |
| 59 | `variants/hexagonal/src/test/java/com/senior/pocketbank/bootstrap/StartupChecksPlainTest.java` | 72 | `d9eb3223601dd185e1f6707b7def52855ea61ca425ed9569a2185237fd5567a3` |
| 60 | `variants/hexagonal/src/test/java/com/senior/pocketbank/bootstrap/TransactionalDecoratorPlainTest.java` | 188 | `a00281acfa8d15f4eccc312894ff17869ae9595192279bbd5df9c9283c72e635` |
| 61 | `variants/hexagonal/src/test/java/com/senior/pocketbank/domain/TransferPolicyPlainTest.java` | 126 | `e3c98eefa86d4d0cec9b1398895ec0bd18fd962cf09492b60ea0a46e007da421` |
| 62 | `variants/hexagonal/src/test/java/com/senior/pocketbank/domain/probe/CycleDomainSide.java` | 13 | `8b5c3ff9b5b8856ca394039436e657a62b1f20efb47096a1c8d2ffd4bb51d2ff` |
| 63 | `variants/hexagonal/src/test/java/com/senior/pocketbank/domain/probe/DomainUsesApplication.java` | 13 | `37c20ed24c74d1809e4f3c00203e537b3790c1312dc9709407f7f2c2d2e25cc4` |
| 64 | `variants/hexagonal/src/test/java/com/senior/pocketbank/domain/probe/DomainUsesSql.java` | 14 | `f94b535c72cc79dbde63f815d88bc010768e946bf959cc39a2c5c1284b87d8d6` |
| 65 | `variants/layered/src/test/java/com/senior/pocketbank/ArchitectureRules.java` | 98 | `1f26c6a06adc125d929f5a348627b360dfa21821c609faa2210738936cdcf8e2` |
| 66 | `variants/layered/src/test/java/com/senior/pocketbank/ArchitectureTest.java` | 68 | `9c0c8b17c4c9dce6aa506175ce6510c6bfc708c8c0006451dd5814f2d3afdc9d` |
| 67 | `variants/layered/src/test/java/com/senior/pocketbank/ArchitectureViolationProbeTest.java` | 71 | `a1ba7e056d2114391c1db37fafd0ee586b1414158d6004e96bba6ef4d2ee4e27` |
| 68 | `variants/layered/src/test/java/com/senior/pocketbank/VariantContractTest.java` | 36 | `17f46fb6b46713adbef11fa5791f3003d2d887e541dd6207a617afc6dbcca3e3` |
| 69 | `variants/layered/src/test/java/com/senior/pocketbank/config/PocketBankPropertiesPlainTest.java` | 34 | `f82640616129a5e9fd0f5d65e6f710b53a57cd65cc2ac85809b327ca43c5c630` |
| 70 | `variants/layered/src/test/java/com/senior/pocketbank/model/probe/ModelUsesSpringProbe.java` | 18 | `70fa6e0a0e0efbb26ff46f764281c73bc3d12371f62da71836f6d887dcf3c769` |
| 71 | `variants/layered/src/test/java/com/senior/pocketbank/repository/JdbcAdapterTest.java` | 182 | `e107a17ceea3c68c4639a75359f4ca3fe6d02f6c1095db47c8816100701f84f8` |
| 72 | `variants/layered/src/test/java/com/senior/pocketbank/repository/SchemaScriptPlainTest.java` | 47 | `e4acb002c7b0c675ad8cf4050a423a802d038c6a31ea70a09d416d3839cbceb2` |
| 73 | `variants/layered/src/test/java/com/senior/pocketbank/repository/UniqueViolationsPlainTest.java` | 70 | `1044e3a555d100b511b408c1445f73baa537216845ae81bca4daf1096e691c54` |
| 74 | `variants/layered/src/test/java/com/senior/pocketbank/repository/probe/CycleRepositoryProbe.java` | 18 | `aa0366b6e9f4d8b57af6b19b229cf3274f5626b404ae0d7792950a0bd71c6c83` |
| 75 | `variants/layered/src/test/java/com/senior/pocketbank/repository/probe/RepositoryUsesWebProbe.java` | 18 | `e6ebf98ad2da3044104c865efef9a4815d16821f7be55d5b618e227f001a04f8` |
| 76 | `variants/layered/src/test/java/com/senior/pocketbank/service/IdempotencyHasherPlainTest.java` | 57 | `e09cab97e97d3ace26d8cfd1047e17d53b91dc87ff4e025fe45ee98309027bfa` |
| 77 | `variants/layered/src/test/java/com/senior/pocketbank/service/StartupChecksPlainTest.java` | 121 | `3844f356b197aa2c8f9ae56d1c2e60ef6311dcf925d46375ee47ad9c8cd428ff` |
| 78 | `variants/layered/src/test/java/com/senior/pocketbank/service/TransferServiceJdbcAdapterTest.java` | 312 | `1af69117da6291d8955f0766736e627ddea7ba7787cabe7cb7ae36dd2b89e5a8` |
| 79 | `variants/layered/src/test/java/com/senior/pocketbank/service/TransferValidationPlainTest.java` | 85 | `d031c82e8dc83e9181a0b559264faa0d12f245cad08635e26023bef4be317ed4` |
| 80 | `variants/layered/src/test/java/com/senior/pocketbank/service/probe/CycleServiceProbe.java` | 19 | `7201d724ca7ae1af3b2334ee582249f2d9fe1ce5175490111ba3d032b632c669` |
| 81 | `variants/layered/src/test/java/com/senior/pocketbank/service/probe/ServiceUsesWebProbe.java` | 18 | `58de7fa4d61c67d4ebfd680f3e2fe42512894cb27f3f0137d119ff6ea31089fa` |
| 82 | `variants/layered/src/test/java/com/senior/pocketbank/web/ApiErrorPlainTest.java` | 94 | `a6c3dfa403a08b2f97aad6496ccb6f255e9e4ffb0138ce8d6cb8c43edf297565` |
| 83 | `variants/layered/src/test/java/com/senior/pocketbank/web/StrictBodyReaderPlainTest.java` | 161 | `7759943e7134f96104ff40e92560dcc656dd6f6c5e3d5e53b5a31d394839a185` |
| 84 | `variants/layered/src/test/java/com/senior/pocketbank/web/probe/WebUsesRepositoryProbe.java` | 18 | `ccfa0d0ba0e119bfdb2af7507f12032f9cc4b50c4f12ed9b90aaf00f8f45bb55` |
| 85 | `variants/onion/src/test/java/com/senior/pocketbank/ArchitectureRules.java` | 90 | `ae292abb1950d69753e9b4777a022423e025621f4a4fe877305da1d92e0da287` |
| 86 | `variants/onion/src/test/java/com/senior/pocketbank/ArchitectureTest.java` | 73 | `9c96c2b264036dac7562bc63fb8158e841e2d1e5abe36001cccbc174c2d5b346` |
| 87 | `variants/onion/src/test/java/com/senior/pocketbank/ArchitectureViolationProbeTest.java` | 71 | `63296cc7e5c0bd24d0e1e9b251083692a9caa5368550a4d2f339c4f8833bf251` |
| 88 | `variants/onion/src/test/java/com/senior/pocketbank/VariantContractTest.java` | 29 | `4ea9ac5d3d53ce0357c2a1b59ebec3f37ed861135daea425b619ea78fb205595` |
| 89 | `variants/onion/src/test/java/com/senior/pocketbank/application/QueryApplicationServicesPlainTest.java` | 177 | `09b934e129d91d27356b326829756f2404d5896ae01cc25bcce000961c641f38` |
| 90 | `variants/onion/src/test/java/com/senior/pocketbank/application/TransferApplicationServicePlainTest.java` | 317 | `b8fba8494c3780945e8c11ec7f7b46d36239559068403d98384d2f04f0cd7fb1` |
| 91 | `variants/onion/src/test/java/com/senior/pocketbank/application/probe/ApplicationUsesInfrastructureProbe.java` | 18 | `4e25124ce885119e1428b7d2042d1c4bc3cac3f3b48f670710d510cea1c89bea` |
| 92 | `variants/onion/src/test/java/com/senior/pocketbank/application/probe/ApplicationUsesJdbcApiProbe.java` | 17 | `3872abd34ec16ce2d68b3a9da9416e7e5ebf6032f23cc1800499b6095a924097` |
| 93 | `variants/onion/src/test/java/com/senior/pocketbank/core/model/AccountModelPlainTest.java` | 87 | `3d83fd1a20870ce583863f1f0657c715bccc0ba4e5ba073f0ea499f6a63f3e5f` |
| 94 | `variants/onion/src/test/java/com/senior/pocketbank/core/model/probe/ModelUsesServiceProbe.java` | 18 | `fe62042db311393a263c53e42575be58ec3959b3f06b994992ba66b83aebb71a` |
| 95 | `variants/onion/src/test/java/com/senior/pocketbank/core/repository/probe/RepositoryUsesSpringProbe.java` | 18 | `1b089dbce7fe87a376327fb75ae2fed3d34a74164a848cbe2f0aa18ba16d74e0` |
| 96 | `variants/onion/src/test/java/com/senior/pocketbank/core/service/IdempotencyHasherPlainTest.java` | 43 | `7c87fd5797fc075a97ae67139f5a67c5fffcdaf850b92097718cd6ce5ca38f9f` |
| 97 | `variants/onion/src/test/java/com/senior/pocketbank/core/service/TransferDomainServicePlainTest.java` | 107 | `923a9b2597c9fcdeb826248384dcf97e32256284cfacf8c07a2e873eff99fafd` |
| 98 | `variants/onion/src/test/java/com/senior/pocketbank/core/service/probe/ServiceUsesApplicationProbe.java` | 18 | `895f93b614d1e01722a9c3962f64a491acc5843f314f4da7d6fa38c1cf0ed6cd` |
| 99 | `variants/onion/src/test/java/com/senior/pocketbank/infrastructure/config/StartupChecksTest.java` | 81 | `728b8066d4642059aa7ecb7abdb6884457f27004a69def0230bc03fd63a40322` |
| 100 | `variants/onion/src/test/java/com/senior/pocketbank/infrastructure/persistence/jdbc/JdbcAdapterTest.java` | 253 | `135a1f3dbd9a9799ea966e43b48569174531738734a994f785b4db916f242a02` |
| 101 | `variants/onion/src/test/java/com/senior/pocketbank/infrastructure/persistence/memory/MemoryConcurrencyAdapterTest.java` | 131 | `18a58e1f76ad92a1aba18e052678aaf1133560b695ccd2e8189348ead567427b` |
| 102 | `variants/onion/src/test/java/com/senior/pocketbank/infrastructure/persistence/memory/MemoryRepositoriesAdapterTest.java` | 105 | `9b799e8ba6bd7c3930e819b9d92e3628fe502cafb2b85b4c8d5e53eb447d5c9d` |
| 103 | `variants/onion/src/test/java/com/senior/pocketbank/infrastructure/persistence/memory/MemoryUnitOfWorkAdapterTest.java` | 136 | `644abab23e82bb693435856e9d2ebbf02c69a97b99abce2786da96a7f9a027e8` |
| 104 | `variants/onion/src/test/java/com/senior/pocketbank/infrastructure/persistence/memory/MemoryWorld.java` | 47 | `c1436862e351b782137d624af8c310a329b06ee7d55f91b0768eaf9474ca47e6` |
| 105 | `variants/onion/src/test/java/com/senior/pocketbank/infrastructure/web/WebJsonPlainTest.java` | 172 | `620a4d081955be9eeab6992fa5d626a03c7530311d0c1d65fe5c778d67577c0a` |
| 106 | `variants/onion/src/test/java/com/senior/pocketbank/support/FakeWorld.java` | 322 | `ecd9ead03fce9324028099e693285673fffab9fbd88b9e3eab92c04881134b97` |
| 107 | `contract/src/test/java/com/senior/pocketbank/contract/ContractClient.java` | 97 | `3c46d5327d119a6b574c435ffa7b2cd8d6b4db32589e8996c95627df71e71e40` |
| 108 | `contract/src/test/java/com/senior/pocketbank/contract/ContractSuite.java` | 800 | `b8d08476c75463110431dc9444c26b3defe62de9bd6dd457f0c069e37aa19463` |
| 109 | `contract/src/test/java/com/senior/pocketbank/contract/Json.java` | 60 | `7cd411ef5390752ad4d42e4f254e0963ef1e32fa5d2aba43c9d86d9122060ed8` |

## `variants/clean/src/test/java/com/senior/pocketbank/ArchitectureRules.java`

`````java
package com.senior.pocketbank;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.lang.ArchRule;

/**
 * Test helper (not a test): the architecture rules of the CLEAN variant as static factories (brief 4.2). The same rule
 * object runs against the production classes in {@code ArchitectureTest} and against the deliberately violating probe
 * classes in {@code ArchitectureViolationProbeTest}, which is the proof that each rule can fail.
 *
 * <p>Honest limit (known defect 7): ArchUnit checks static class-file dependencies only. Reflection, wiring by name and SQL
 * text are invisible to it.
 */
public final class ArchitectureRules {

    private static final String ROOT = "com.senior.pocketbank";

    private ArchitectureRules() {
    }

    /** R1: the entity ring depends only on itself and on the JDK. */
    public static ArchRule entityDependsOnlyOnJava() {
        return noClasses().that().resideInAPackage("..entity..")
                .should().dependOnClassesThat().resideOutsideOfPackages(ROOT + ".entity..", "java..")
                .as("R1: entity depends only on java.. and itself")
                .because("the entities are the innermost circle: pure Java, no knowledge of any outer ring");
    }

    /** R2: the use-case ring depends only on the entity ring, itself and the JDK. */
    public static ArchRule usecaseDependsOnlyOnEntityAndJava() {
        return noClasses().that().resideInAPackage("..usecase..")
                .should().dependOnClassesThat().resideOutsideOfPackages(ROOT + ".usecase..", ROOT + ".entity..", "java..")
                .as("R2: usecase depends only on entity, usecase and java..")
                .because("source code dependencies point inward only: a use case may know the entities, never an adapter");
    }

    /** R3: the adapters depend inward (use case, entity) or on libraries, never on the framework ring or the root. */
    public static ArchRule adaptersDependInwardOrOnLibraries() {
        return noClasses().that().resideInAPackage("..adapter..")
                .should().dependOnClassesThat().resideOutsideOfPackages(
                        ROOT + ".adapter..", ROOT + ".usecase..", ROOT + ".entity..",
                        "java..", "javax..", "jakarta..", "org.springframework..", "org.slf4j..", "tools.jackson..",
                        "com.fasterxml.jackson..")
                .as("R3: adapter depends on usecase, entity, java.. and framework libraries only")
                .because("an adapter may use its own library, but it may not reach outward to the composition root");
    }

    /** R4a: the web adapter does not depend on the persistence adapters. */
    public static ArchRule webDoesNotDependOnPersistence() {
        return noClasses().that().resideInAPackage("..adapter.web..")
                .should().dependOnClassesThat().resideInAPackage("..adapter.persistence..")
                .as("R4a: adapter.web does not depend on adapter.persistence")
                .because("adapters talk to the use cases through the boundaries, never to each other");
    }

    /** R4b: the persistence adapters do not depend on the web adapter. */
    public static ArchRule persistenceDoesNotDependOnWeb() {
        return noClasses().that().resideInAPackage("..adapter.persistence..")
                .should().dependOnClassesThat().resideInAPackage("..adapter.web..")
                .as("R4b: adapter.persistence does not depend on adapter.web")
                .because("storage must not know how results are presented");
    }

    /** R4c: the jdbc adapter does not depend on the memory adapter. */
    public static ArchRule jdbcDoesNotDependOnMemory() {
        return noClasses().that().resideInAPackage("..adapter.persistence.jdbc..")
                .should().dependOnClassesThat().resideInAPackage("..adapter.persistence.memory..")
                .as("R4c: adapter.persistence.jdbc does not depend on adapter.persistence.memory")
                .because("the two persistence adapters are interchangeable alternatives behind the same gateways");
    }

    /** R4d: the memory adapter does not depend on the jdbc adapter. */
    public static ArchRule memoryDoesNotDependOnJdbc() {
        return noClasses().that().resideInAPackage("..adapter.persistence.memory..")
                .should().dependOnClassesThat().resideInAPackage("..adapter.persistence.jdbc..")
                .as("R4d: adapter.persistence.memory does not depend on adapter.persistence.jdbc")
                .because("swapping the property must never need a change in the other adapter");
    }

    /** R5: nothing outside the framework ring and the root application class depends on the framework ring. */
    public static ArchRule frameworkIsReferencedOnlyFromFrameworkAndRoot() {
        return noClasses().that().resideOutsideOfPackages("..framework..", ROOT)
                .should().dependOnClassesThat().resideInAPackage("..framework..")
                .as("R5: nothing outside framework and the root application depends on framework")
                .because("the framework ring is the outermost circle and the composition root: it knows everyone, nobody knows it");
    }

    /** R6: the two inner rings contain no Spring, Jakarta or java.sql dependency. */
    public static ArchRule innerRingsHaveNoFrameworkImports() {
        return noClasses().that().resideInAnyPackage("..entity..", "..usecase..")
                .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta..", "java.sql..", "javax.sql..")
                .as("R6: no org.springframework, jakarta or java.sql in entity and usecase")
                .because("business rules must run, and be tested, without a web stack, a container or a database driver");
    }
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/ArchitectureTest.java`

`````java
package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.core.domain.JavaClasses;

/**
 * Runs every rule of {@link ArchitectureRules} against the PRODUCTION classes of the clean variant (test classes, and with
 * them the violating probes, are excluded by {@link ImportOption.DoNotIncludeTests}). Each rule is its own test, so a failure
 * names the rule. No Spring context is started. UNVERIFIED (C-02): the ArchUnit 1.4.1 API names used here.
 */
class ArchitectureTest {

    private static JavaClasses production;

    @BeforeAll
    static void importProductionClasses() {
        production = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages("com.senior.pocketbank");
    }

    @Test
    void somethingWasImported() {
        // a rule that checks an empty class set proves nothing, so guard against a wrong package or a wrong build layout
        assertTrue(production.size() > 50, "production classes imported: " + production.size());
    }

    @Test
    void entityDependsOnlyOnJava() {
        ArchitectureRules.entityDependsOnlyOnJava().check(production);
    }

    @Test
    void usecaseDependsOnlyOnEntityAndJava() {
        ArchitectureRules.usecaseDependsOnlyOnEntityAndJava().check(production);
    }

    @Test
    void adaptersDependInwardOrOnLibraries() {
        ArchitectureRules.adaptersDependInwardOrOnLibraries().check(production);
    }

    @Test
    void webDoesNotDependOnPersistence() {
        ArchitectureRules.webDoesNotDependOnPersistence().check(production);
    }

    @Test
    void persistenceDoesNotDependOnWeb() {
        ArchitectureRules.persistenceDoesNotDependOnWeb().check(production);
    }

    @Test
    void jdbcDoesNotDependOnMemory() {
        ArchitectureRules.jdbcDoesNotDependOnMemory().check(production);
    }

    @Test
    void memoryDoesNotDependOnJdbc() {
        ArchitectureRules.memoryDoesNotDependOnJdbc().check(production);
    }

    @Test
    void frameworkIsReferencedOnlyFromFrameworkAndRoot() {
        ArchitectureRules.frameworkIsReferencedOnlyFromFrameworkAndRoot().check(production);
    }

    @Test
    void innerRingsHaveNoFrameworkImports() {
        ArchitectureRules.innerRingsHaveNoFrameworkImports().check(production);
    }
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/ArchitectureViolationProbeTest.java`

`````java
package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Proves that every rule of {@link ArchitectureRules} CAN fail: each test imports ONLY a probe package (a test-only class
 * that deliberately violates the rule, see the header of each probe) and expects ArchUnit to throw an
 * {@link AssertionError}. A rule that never fails would give false confidence; this is the guard against that.
 * UNVERIFIED (C-02): the ArchUnit 1.4.1 API names used here.
 */
class ArchitectureViolationProbeTest {

    private static final String ROOT = "com.senior.pocketbank.";

    private static JavaClasses probe(String subpackage) {
        return new ClassFileImporter().importPackages(ROOT + subpackage);
    }

    private static void assertRuleFails(ArchRule rule, String probePackage) {
        assertThrows(AssertionError.class, () -> rule.check(probe(probePackage)),
                "the rule must reject the probe in " + probePackage);
    }

    @Test
    void probesAreTestOnlyAndAbsentFromTheProductionImport() {
        JavaClasses production = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages(ROOT + "entity.probe", ROOT + "usecase.probe", ROOT + "adapter.web.probe",
                        ROOT + "adapter.persistence.memory.probe", ROOT + "adapter.persistence.jdbc.probe");
        assertEquals(0, production.size(), "probe classes must never be part of the production class set");
    }

    @Test
    void r1FailsForAnEntityThatDependsOnAUseCase() {
        assertRuleFails(ArchitectureRules.entityDependsOnlyOnJava(), "entity.probe.usecasedep");
    }

    @Test
    void r1FailsForAnEntityThatUsesTheServletApi() {
        assertRuleFails(ArchitectureRules.entityDependsOnlyOnJava(), "entity.probe.jakartause");
    }

    @Test
    void r2FailsForAUseCaseThatDependsOnAnAdapter() {
        assertRuleFails(ArchitectureRules.usecaseDependsOnlyOnEntityAndJava(), "usecase.probe.adapterdep");
    }

    @Test
    void r2FailsForAUseCaseThatUsesSpring() {
        assertRuleFails(ArchitectureRules.usecaseDependsOnlyOnEntityAndJava(), "usecase.probe.springuse");
    }

    @Test
    void r3FailsForAnAdapterThatNamesTheRootApplication() {
        assertRuleFails(ArchitectureRules.adaptersDependInwardOrOnLibraries(), "adapter.web.probe.applicationdep");
    }

    @Test
    void r4aFailsForTheWebAdapterThatUsesAPersistenceAdapter() {
        assertRuleFails(ArchitectureRules.webDoesNotDependOnPersistence(), "adapter.web.probe.persistencedep");
    }

    @Test
    void r4bFailsForAPersistenceAdapterThatUsesTheWebAdapter() {
        assertRuleFails(ArchitectureRules.persistenceDoesNotDependOnWeb(), "adapter.persistence.memory.probe.webdep");
    }

    @Test
    void r4cFailsForTheJdbcAdapterThatUsesTheMemoryAdapter() {
        assertRuleFails(ArchitectureRules.jdbcDoesNotDependOnMemory(), "adapter.persistence.jdbc.probe.memorydep");
    }

    @Test
    void r4dFailsForTheMemoryAdapterThatUsesTheJdbcAdapter() {
        assertRuleFails(ArchitectureRules.memoryDoesNotDependOnJdbc(), "adapter.persistence.memory.probe.jdbcdep");
    }

    @Test
    void r5FailsForAnAdapterThatDependsOnTheFrameworkRing() {
        assertRuleFails(ArchitectureRules.frameworkIsReferencedOnlyFromFrameworkAndRoot(), "adapter.web.probe.frameworkdep");
    }

    @Test
    void r6FailsForSpringInTheUseCaseRing() {
        assertRuleFails(ArchitectureRules.innerRingsHaveNoFrameworkImports(), "usecase.probe.springuse");
    }

    @Test
    void r6FailsForJavaSqlInTheUseCaseRing() {
        assertRuleFails(ArchitectureRules.innerRingsHaveNoFrameworkImports(), "usecase.probe.sqluse");
    }

    @Test
    void r6FailsForJakartaInTheEntityRing() {
        assertRuleFails(ArchitectureRules.innerRingsHaveNoFrameworkImports(), "entity.probe.jakartause");
    }

    @Test
    void r2AcceptsTheJavaSqlProbeBecauseOnlyR6CatchesIt() {
        // documents why R6 exists next to R2: java.sql is under java.., so the dependency-only rule lets it through
        ArchitectureRules.usecaseDependsOnlyOnEntityAndJava().check(probe("usecase.probe.sqluse"));
    }
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/VariantContractTest.java`

`````java
package com.senior.pocketbank;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.senior.pocketbank.contract.ContractSuite;

/**
 * Runs the shared black-box contract suite against the clean variant started on a random port with the MEMORY persistence
 * and the lab endpoints on. This is the only test of the variant that starts a Spring context; every other test is plain.
 * UNVERIFIED (C-01): the Boot 4 package of {@code LocalServerPort}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"pocketbank.persistence=memory", "pocketbank.lab.enabled=true"})
class VariantContractTest extends ContractSuite {

    @LocalServerPort
    int port;

    @Override
    protected String baseUrl() {
        return "http://127.0.0.1:" + port;
    }

    @Override
    protected String expectedVariant() {
        return "clean";
    }
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/adapter/persistence/jdbc/JdbcAdapterTest.java`

`````java
package com.senior.pocketbank.adapter.persistence.jdbc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import com.senior.pocketbank.framework.config.SpringTransactionBoundary;
import com.senior.pocketbank.usecase.FailurePoint;
import com.senior.pocketbank.usecase.GetAuditSummary;
import com.senior.pocketbank.usecase.RecordingTransferOutput;
import com.senior.pocketbank.usecase.ScriptedFaultPoint;
import com.senior.pocketbank.usecase.TransferMoneyInteractor;
import com.senior.pocketbank.usecase.TransferRequest;

/**
 * Adapter test of the jdbc persistence against a REAL PostgreSQL (real transaction rollback, real row locks, real unique
 * constraint). SKIPPED unless the environment variable {@code PB_DB_PASSWORD} is set and the database of
 * {@code scripts/db-up.sh} answers on 127.0.0.1:20605. The password is read from the environment only, never written here.
 * It uses the schema {@code pb_clean}, so do not run it while a clean variant serves traffic you care about (it resets the
 * fixture).
 */
@EnabledIfEnvironmentVariable(named = "PB_DB_PASSWORD", matches = ".+")
class JdbcAdapterTest {

    private static final String URL = "jdbc:postgresql://127.0.0.1:20605/pocketbank?currentSchema=pb_clean";
    private static final String USER = "pocketbank_app";

    private static JdbcClient jdbc;
    private static TransferMoneyInteractor interactor;
    private static ScriptedFaultPoint faults;
    private static JdbcFixtureGateway fixtures;
    private static JdbcAccountGateway accounts;
    private static JdbcTransferGateway transfers;
    private static JdbcLedgerGateway ledger;
    private static GetAuditSummary audit;
    private static SpringTransactionBoundary transactions;

    @BeforeAll
    static void connect() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(URL, USER, System.getenv("PB_DB_PASSWORD"));
        try (Connection connection = dataSource.getConnection()) {
            Assumptions.assumeTrue(connection.isValid(5), "the database does not answer");
        } catch (SQLException e) {
            Assumptions.assumeTrue(false, "the database on 127.0.0.1:20605 is not reachable: " + e.getSQLState());
        }
        jdbc = JdbcClient.create(dataSource);
        new SchemaInitializer(jdbc).afterPropertiesSet();
        transactions = new SpringTransactionBoundary(new DataSourceTransactionManager(dataSource));
        accounts = new JdbcAccountGateway(jdbc);
        transfers = new JdbcTransferGateway(jdbc);
        ledger = new JdbcLedgerGateway(jdbc);
        fixtures = new JdbcFixtureGateway(jdbc);
        faults = new ScriptedFaultPoint();
        interactor = new TransferMoneyInteractor(accounts, transfers, ledger, transactions, faults,
                Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));
        audit = new GetAuditSummary(accounts, transfers, ledger, transactions);
    }

    @BeforeEach
    void resetFixture() {
        faults.arm(FailurePoint.NONE);
        transactions.execute(() -> {
            fixtures.reset();
            return Boolean.TRUE;
        });
    }

    private static RecordingTransferOutput transfer(String key, String from, String to, long amount) {
        RecordingTransferOutput output = new RecordingTransferOutput();
        interactor.execute(new TransferRequest(key, from, to, amount), output);
        return output;
    }

    private static long balance(String id) {
        return accounts.findById(id).orElseThrow().balanceMinor();
    }

    @Test
    void schemaScriptCanBeAppliedTwiceAndTheFixtureSurvives() {
        new SchemaInitializer(jdbc).afterPropertiesSet();
        new SchemaInitializer(jdbc).afterPropertiesSet();
        assertEquals(100_000L, balance("ACC-A"));
        assertEquals(2, accounts.findAll().size());
    }

    @Test
    void standardTransferCommitsInARealTransaction() {
        RecordingTransferOutput output = transfer("key-0001-ok", "ACC-A", "ACC-B", 10_000);
        assertEquals(List.of("success"), output.calls());
        assertEquals("TRF-000001", output.response().transferId());
        assertEquals(90_000L, balance("ACC-A"));
        assertEquals(110_000L, balance("ACC-B"));
        assertEquals(2L, ledger.countEntries());
        assertTrue(audit.execute().balanced());
    }

    @Test
    void failureAfterDebitIsRolledBackByTheDatabase() {
        assertDatabaseRollback(FailurePoint.AFTER_DEBIT);
    }

    @Test
    void failureAfterCreditIsRolledBackByTheDatabaseIncludingTheLedgerRows() {
        assertDatabaseRollback(FailurePoint.AFTER_CREDIT);
    }

    private void assertDatabaseRollback(FailurePoint point) {
        faults.arm(point);
        RecordingTransferOutput failed = transfer("key-0001-ok", "ACC-A", "ACC-B", 10_000);
        assertEquals(List.of("failure"), failed.calls());
        assertEquals(100_000L, balance("ACC-A"), point + ": source");
        assertEquals(100_000L, balance("ACC-B"), point + ": destination");
        assertEquals(0L, transfers.countTransfers(), point + ": transfer rows");
        assertEquals(0L, ledger.countEntries(), point + ": ledger rows");
        assertTrue(transfers.findByIdempotencyKey("key-0001-ok").isEmpty(), point + ": the key was not stored");
        faults.arm(FailurePoint.NONE);
        assertEquals(List.of("success"), transfer("key-0001-ok", "ACC-A", "ACC-B", 10_000).calls(), "the same key now succeeds");
    }

    @Test
    @Timeout(60)
    void concurrentRequestsWithOneKeyEndAsOneSuccessAndOneReplayNeverAsAnError() throws Exception {
        int threads = 4;
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        int successes = 0;
        int replays = 0;
        try {
            List<Future<RecordingTransferOutput>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                Callable<RecordingTransferOutput> task = () -> {
                    go.await();
                    return transfer("same-key-0001", "ACC-A", "ACC-B", 10_000);
                };
                futures.add(pool.submit(task));
            }
            go.countDown();
            for (Future<RecordingTransferOutput> future : futures) {
                List<String> calls = future.get(30, TimeUnit.SECONDS).calls();
                if (calls.equals(List.of("success"))) {
                    successes++;
                } else if (calls.equals(List.of("replay"))) {
                    replays++;
                }
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, successes, "exactly one request applies the transfer");
        assertEquals(threads - 1, replays, "every other request is answered as a replay");
        assertEquals(90_000L, balance("ACC-A"));
        assertEquals(1L, transfers.countTransfers());
    }

    @Test
    @Timeout(60)
    void oppositeTransfersInParallelDoNotDeadlockBecauseRowsAreLockedInIdOrder() throws Exception {
        int perDirection = 10;
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2 * perDirection);
        try {
            List<Future<RecordingTransferOutput>> futures = new ArrayList<>();
            for (int i = 0; i < perDirection; i++) {
                final String forwardKey = "fwd-key-" + i;
                final String backwardKey = "bwd-key-" + i;
                Callable<RecordingTransferOutput> forward = () -> {
                    go.await();
                    return transfer(forwardKey, "ACC-A", "ACC-B", 1_000);
                };
                Callable<RecordingTransferOutput> backward = () -> {
                    go.await();
                    return transfer(backwardKey, "ACC-B", "ACC-A", 1_000);
                };
                futures.add(pool.submit(forward));
                futures.add(pool.submit(backward));
            }
            go.countDown();
            for (Future<RecordingTransferOutput> future : futures) {
                assertEquals(List.of("success"), future.get(40, TimeUnit.SECONDS).calls());
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(100_000L, balance("ACC-A"));
        assertEquals(100_000L, balance("ACC-B"));
        assertTrue(audit.execute().balanced());
        assertEquals(2L * perDirection, transfers.countTransfers());
    }
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/adapter/persistence/jdbc/SchemaScriptAdapterTest.java`

`````java
package com.senior.pocketbank.adapter.persistence.jdbc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Adapter test of the jdbc adapter's pure parts (no database, no Spring context): the statement splitter of the
 * {@link SchemaInitializer}, the shipped {@code db/schema.sql}, and the unique-violation detection that turns a database
 * error into the use-case ring's duplicate-key signal. Runs everywhere, unlike {@link JdbcAdapterTest}.
 */
class SchemaScriptAdapterTest {

    @Test
    void splitterDropsCommentLinesAndCutsAtSemicolons() {
        String script = "-- a comment; with a semicolon\nCREATE TABLE a (x int);\n\n  -- another\nINSERT INTO a VALUES (1);\n";
        assertEquals(List.of("CREATE TABLE a (x int)", "INSERT INTO a VALUES (1)"), SchemaInitializer.statements(script));
    }

    @Test
    void splitterIgnoresEmptyStatementsAndAScriptWithoutTrailingSemicolon() {
        assertEquals(List.of("SELECT 1", "SELECT 2"), SchemaInitializer.statements(";;SELECT 1;;\nSELECT 2"));
        assertTrue(SchemaInitializer.statements("-- only a comment\n").isEmpty());
    }

    @Test
    void shippedScriptCreatesTheThreeTablesTheSequenceAndTheFixture() {
        List<String> statements = SchemaInitializer.statements(SchemaInitializer.loadScript());
        assertTrue(statements.stream().anyMatch(s -> s.startsWith("CREATE TABLE IF NOT EXISTS accounts")));
        assertTrue(statements.stream().anyMatch(s -> s.startsWith("CREATE TABLE IF NOT EXISTS transfers")));
        assertTrue(statements.stream().anyMatch(s -> s.startsWith("CREATE TABLE IF NOT EXISTS ledger_entries")));
        assertTrue(statements.stream().anyMatch(s -> s.startsWith("CREATE SEQUENCE IF NOT EXISTS transfer_seq")));
        assertEquals(2, statements.stream().filter(s -> s.startsWith("INSERT INTO accounts")).count());
    }

    @Test
    void everyShippedStatementIsIdempotent() {
        for (String statement : SchemaInitializer.statements(SchemaInitializer.loadScript())) {
            boolean idempotent = statement.contains("IF NOT EXISTS") || statement.contains("ON CONFLICT");
            assertTrue(idempotent, "a restart must be harmless, but this statement is not idempotent: " + statement);
        }
    }

    @Test
    void shippedScriptNamesTheIdempotencyConstraintAndSplitsIntoSevenStatements() {
        String script = SchemaInitializer.loadScript();
        assertTrue(script.contains("transfers_idempotency_key_key"));
        // three tables, one index, one sequence, two fixture rows: a literal semicolon would change this count
        assertEquals(7, SchemaInitializer.statements(script).size());
    }

    @Test
    void uniqueViolationIsRecognisedAnywhereInTheCauseChain() {
        SQLException unique = new SQLException("duplicate key value violates unique constraint", "23505");
        assertTrue(JdbcTransferGateway.isUniqueViolation(unique));
        assertTrue(JdbcTransferGateway.isUniqueViolation(new IllegalStateException("wrapped", new RuntimeException(unique))));
    }

    @Test
    void otherDatabaseErrorsAreNotUniqueViolations() {
        assertFalse(JdbcTransferGateway.isUniqueViolation(new SQLException("deadlock detected", "40P01")));
        assertFalse(JdbcTransferGateway.isUniqueViolation(new SQLException("no state")));
        assertFalse(JdbcTransferGateway.isUniqueViolation(new IllegalStateException("not sql")));
    }
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/adapter/persistence/jdbc/probe/memorydep/JdbcDependsOnMemoryProbe.java`

`````java
package com.senior.pocketbank.adapter.persistence.jdbc.probe.memorydep;

import com.senior.pocketbank.adapter.persistence.memory.MemoryStore;

/**
 * PROBE, never instantiated, test-only. Violates rule R4c ("adapter.persistence.jdbc does not depend on
 * adapter.persistence.memory"): one persistence adapter leaning on its alternative.
 */
@SuppressWarnings("unused")
public final class JdbcDependsOnMemoryProbe {

    private MemoryStore store;
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/adapter/persistence/memory/MemoryLockAdapterTest.java`

`````java
package com.senior.pocketbank.adapter.persistence.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.pocketbank.usecase.AuditResponse;
import com.senior.pocketbank.usecase.RecordingTransferOutput;

/**
 * Adapter test of the global lock of the memory persistence (no Spring): units of work never interleave, opposite
 * transfers cannot deadlock, concurrent requests with one key produce one transfer. Barriers and latches start the threads
 * together; every wait is bounded and every test has a timeout.
 */
class MemoryLockAdapterTest {

    private final MemoryWorld world = new MemoryWorld();

    private ExecutorService pool(int threads) {
        return Executors.newFixedThreadPool(threads);
    }

    @Test
    @Timeout(30)
    void unitsOfWorkAreMutuallyExclusive() throws Exception {
        int threads = 8;
        int rounds = 200;
        int[] counter = {0};
        AtomicInteger inside = new AtomicInteger();
        AtomicInteger maxInside = new AtomicInteger();
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = pool(threads);
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                futures.add(pool.submit(() -> {
                    go.await();
                    for (int r = 0; r < rounds; r++) {
                        world.transactions.execute(() -> {
                            int now = inside.incrementAndGet();
                            maxInside.accumulateAndGet(now, Math::max);
                            int read = counter[0];
                            Thread.yield(); // widen the race window: without the lock the lost updates show up here
                            counter[0] = read + 1;
                            inside.decrementAndGet();
                            return null;
                        });
                    }
                    return null;
                }));
            }
            go.countDown();
            for (Future<?> future : futures) {
                future.get(20, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, maxInside.get(), "never two units inside at the same time");
        assertEquals(threads * rounds, counter[0], "no lost update");
        assertFalse(world.store.isLockHeld());
    }

    @Test
    @Timeout(30)
    void oppositeTransfersCannotDeadlockAndKeepTheMoney() throws Exception {
        int perDirection = 10;
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = pool(2 * perDirection);
        try {
            List<Future<RecordingTransferOutput>> futures = new ArrayList<>();
            for (int i = 0; i < perDirection; i++) {
                final String forwardKey = "fwd-key-" + i;
                final String backwardKey = "bwd-key-" + i;
                futures.add(pool.submit(() -> {
                    go.await();
                    return world.transfer(forwardKey, "ACC-A", "ACC-B", 1_000);
                }));
                futures.add(pool.submit(() -> {
                    go.await();
                    return world.transfer(backwardKey, "ACC-B", "ACC-A", 1_000);
                }));
            }
            go.countDown();
            for (Future<RecordingTransferOutput> future : futures) {
                assertEquals(List.of("success"), future.get(20, TimeUnit.SECONDS).calls());
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(100_000L, world.balance("ACC-A"));
        assertEquals(100_000L, world.balance("ACC-B"));
        AuditResponse audit = world.audit.execute();
        assertTrue(audit.balanced());
        assertEquals(2L * perDirection, audit.transfers());
    }

    @Test
    @Timeout(30)
    void concurrentRequestsWithOneKeyProduceOneTransferAndTheRestAreReplays() throws Exception {
        int threads = 8;
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = pool(threads);
        int successes = 0;
        int replays = 0;
        try {
            List<Future<RecordingTransferOutput>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    go.await();
                    return world.transfer("same-key-0001", "ACC-A", "ACC-B", 10_000);
                }));
            }
            go.countDown();
            for (Future<RecordingTransferOutput> future : futures) {
                List<String> calls = future.get(20, TimeUnit.SECONDS).calls();
                if (calls.equals(List.of("success"))) {
                    successes++;
                } else if (calls.equals(List.of("replay"))) {
                    replays++;
                }
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, successes);
        assertEquals(threads - 1, replays);
        assertEquals(90_000L, world.balance("ACC-A"));
        assertEquals(1L, world.transfers.countTransfers());
    }

    @Test
    @Timeout(30)
    void theLockIsFreeAgainAfterAFailedUnitSoAnotherThreadCanRun() throws Exception {
        try {
            world.transactions.execute(() -> {
                throw new IllegalStateException("boom");
            });
        } catch (IllegalStateException expected) {
            // the unit failed on purpose
        }
        ExecutorService pool = pool(1);
        try {
            Callable<String> task = () -> world.transactions.execute(() -> "ran");
            Future<String> other = pool.submit(task);
            assertEquals("ran", other.get(10, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
        assertFalse(world.store.isLockHeld());
    }

    @Test
    @Timeout(30)
    void aReaderWaitsWhileAUnitIsRunningSoItNeverSeesAHalfAppliedTransfer() throws Exception {
        CountDownLatch insideUnit = new CountDownLatch(1);
        CountDownLatch releaseUnit = new CountDownLatch(1);
        ExecutorService pool = pool(2);
        try {
            Callable<Object> writeTask = () -> world.transactions.execute(() -> {
                world.accounts.save(world.accounts.findById("ACC-A").orElseThrow().debit(500));
                insideUnit.countDown();
                try {
                    if (!releaseUnit.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("the test did not release the unit");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(e);
                }
                world.accounts.save(world.accounts.findById("ACC-B").orElseThrow().credit(500));
                return null;
            });
            Future<Object> writer = pool.submit(writeTask);
            assertTrue(insideUnit.await(10, TimeUnit.SECONDS));
            Callable<AuditResponse> readTask = world.audit::execute;
            Future<AuditResponse> reader = pool.submit(readTask);
            // the reader needs the global lock, so it cannot finish while the writer is between debit and credit
            try {
                reader.get(300, TimeUnit.MILLISECONDS);
                throw new AssertionError("the audit must wait for the running unit");
            } catch (java.util.concurrent.TimeoutException expected) {
                // still blocked: exactly what the lock promises
            }
            releaseUnit.countDown();
            writer.get(10, TimeUnit.SECONDS);
            AuditResponse audit = reader.get(10, TimeUnit.SECONDS);
            assertEquals(200_000L, audit.totalMinor(), "after the unit the total is whole again");
        } finally {
            pool.shutdownNow();
        }
    }
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/adapter/persistence/memory/MemoryOrderingAdapterTest.java`

`````java
package com.senior.pocketbank.adapter.persistence.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.senior.pocketbank.entity.Account;
import com.senior.pocketbank.entity.LedgerEntry;
import com.senior.pocketbank.entity.TransferRecord;
import com.senior.pocketbank.usecase.DuplicateIdempotencyKeyException;

/** Adapter test of the memory gateways (no Spring): the ordering promises the use-case ports make. */
class MemoryOrderingAdapterTest {

    private final MemoryWorld world = new MemoryWorld();

    private static TransferRecord transfer(String id, String key) {
        return new TransferRecord(id, key, "hash", "ACC-A", "ACC-B", 100L, 99_900L, 100_100L,
                Instant.parse("2026-01-01T00:00:00Z"));
    }

    private void addAccounts(String... ids) {
        for (String id : ids) {
            world.accounts.save(new Account(id, "Holder " + id, 10L, 10L));
        }
    }

    private static List<String> ids(List<Account> accounts) {
        return accounts.stream().map(Account::id).toList();
    }

    @Test
    void accountListIsAscendingByIdWhateverTheInsertionOrder() {
        addAccounts("ACC-C", "ACC-0", "ACC-AA");
        assertEquals(List.of("ACC-0", "ACC-A", "ACC-AA", "ACC-B", "ACC-C"), ids(world.accounts.findAll()));
    }

    @Test
    void lockForUpdateReturnsTheLowerIdFirstWhateverTheArgumentOrder() {
        assertEquals(List.of("ACC-A", "ACC-B"), ids(world.accounts.lockForUpdate("ACC-B", "ACC-A")));
        assertEquals(List.of("ACC-A", "ACC-B"), ids(world.accounts.lockForUpdate("ACC-A", "ACC-B")));
    }

    @Test
    void lockForUpdateSkipsAccountsThatDoNotExist() {
        assertEquals(List.of("ACC-B"), ids(world.accounts.lockForUpdate("ACC-Z", "ACC-B")));
        assertEquals(List.of("ACC-A"), ids(world.accounts.lockForUpdate("ACC-A", "ACC-Z")));
        assertTrue(world.accounts.lockForUpdate("ACC-Y", "ACC-Z").isEmpty());
    }

    @Test
    void findByIdAnswersEmptyForAnUnknownAccount() {
        assertEquals(Optional.empty(), world.accounts.findById("ACC-Z"));
        assertEquals("Asha Rao", world.accounts.findById("ACC-A").orElseThrow().holder());
    }

    @Test
    void ledgerLinesComeBackOldestFirstAndPerAccount() {
        world.ledger.append(LedgerEntry.debit("TRF-000001", "ACC-A", 100L, 99_900L));
        world.ledger.append(LedgerEntry.credit("TRF-000001", "ACC-B", 100L, 100_100L));
        world.ledger.append(LedgerEntry.credit("TRF-000002", "ACC-A", 50L, 99_950L));
        world.ledger.append(LedgerEntry.debit("TRF-000002", "ACC-B", 50L, 100_050L));
        List<LedgerEntry> forA = world.ledger.findByAccount("ACC-A");
        assertEquals(List.of("TRF-000001", "TRF-000002"), forA.stream().map(LedgerEntry::transferId).toList());
        assertEquals(List.of(99_900L, 99_950L), forA.stream().map(LedgerEntry::balanceAfterMinor).toList());
        assertEquals(2, world.ledger.findByAccount("ACC-B").size());
        assertEquals(4L, world.ledger.countEntries());
    }

    @Test
    void transferNumbersFollowTheSixDigitSequence() {
        assertEquals("TRF-000001", world.transfers.nextId());
        assertEquals("TRF-000002", world.transfers.nextId());
        assertEquals("TRF-000003", world.transfers.nextId());
    }

    @Test
    void transfersAreFoundByIdAndByKeyAndCounted() {
        TransferRecord record = transfer("TRF-000001", "key-0001-ok");
        world.transfers.insert(record);
        assertEquals(Optional.of(record), world.transfers.findById("TRF-000001"));
        assertEquals(Optional.of(record), world.transfers.findByIdempotencyKey("key-0001-ok"));
        assertEquals(1L, world.transfers.countTransfers());
        assertTrue(world.transfers.findById("TRF-000002").isEmpty());
    }

    @Test
    void insertingASecondTransferWithTheSameKeyIsReportedAsADuplicate() {
        world.transfers.insert(transfer("TRF-000001", "key-0001-ok"));
        assertThrows(DuplicateIdempotencyKeyException.class,
                () -> world.transfers.insert(transfer("TRF-000002", "key-0001-ok")));
        assertEquals(1L, world.transfers.countTransfers());
    }
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/adapter/persistence/memory/MemoryRollbackAdapterTest.java`

`````java
package com.senior.pocketbank.adapter.persistence.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.senior.pocketbank.entity.Account;
import com.senior.pocketbank.entity.LedgerEntry;
import com.senior.pocketbank.entity.TransferRecord;
import com.senior.pocketbank.usecase.FailureKind;
import com.senior.pocketbank.usecase.FailurePoint;
import com.senior.pocketbank.usecase.RecordingTransferOutput;

/**
 * Adapter test of the memory persistence (no Spring): the snapshot rollback of {@link MemoryStore}, first through the unit of
 * work directly (what exactly is restored), then through the real transfer interactor with an injected failure.
 */
class MemoryRollbackAdapterTest {

    private final MemoryWorld world = new MemoryWorld();

    private static TransferRecord sampleTransfer(String id, String key) {
        return new TransferRecord(id, key, "hash", "ACC-A", "ACC-B", 100L, 99_900L, 100_100L,
                java.time.Instant.parse("2026-01-01T00:00:00Z"));
    }

    @Test
    void failedUnitRestoresTheAccountsAndRethrowsTheSameException() {
        IllegalStateException boom = new IllegalStateException("boom");
        IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> world.transactions.execute(() -> {
            world.accounts.save(new Account("ACC-A", "Asha Rao", 1L, 100_000L));
            throw boom;
        }));
        assertSame(boom, thrown);
        assertEquals(100_000L, world.balance("ACC-A"));
    }

    @Test
    void failedUnitRestoresTheTransferAndTheKeyIndex() {
        assertThrows(IllegalStateException.class, () -> world.transactions.execute(() -> {
            world.transfers.insert(sampleTransfer("TRF-000001", "key-0001-ok"));
            throw new IllegalStateException("boom");
        }));
        assertTrue(world.transfers.findById("TRF-000001").isEmpty());
        assertTrue(world.transfers.findByIdempotencyKey("key-0001-ok").isEmpty());
        assertEquals(0L, world.transfers.countTransfers());
    }

    @Test
    void failedUnitRestoresTheLedger() {
        assertThrows(IllegalStateException.class, () -> world.transactions.execute(() -> {
            world.ledger.append(LedgerEntry.debit("TRF-000001", "ACC-A", 100L, 99_900L));
            throw new IllegalStateException("boom");
        }));
        assertEquals(0L, world.ledger.countEntries());
        assertTrue(world.ledger.findByAccount("ACC-A").isEmpty());
    }

    @Test
    void failedUnitGivesTheSequenceNumberBack() {
        assertThrows(IllegalStateException.class, () -> world.transactions.execute(() -> {
            assertEquals("TRF-000001", world.transfers.nextId());
            throw new IllegalStateException("boom");
        }));
        assertEquals("TRF-000001", world.transfers.nextId(), "the number of the rolled-back unit is issued again");
    }

    @Test
    void successfulUnitKeepsEverything() {
        String id = world.transactions.execute(() -> {
            world.accounts.save(new Account("ACC-A", "Asha Rao", 99_900L, 100_000L));
            String next = world.transfers.nextId();
            world.transfers.insert(sampleTransfer(next, "key-0001-ok"));
            world.ledger.append(LedgerEntry.debit(next, "ACC-A", 100L, 99_900L));
            return next;
        });
        assertEquals("TRF-000001", id);
        assertEquals(99_900L, world.balance("ACC-A"));
        assertEquals(1L, world.transfers.countTransfers());
        assertEquals(1L, world.ledger.countEntries());
        assertEquals("TRF-000002", world.transfers.nextId());
    }

    @Test
    void errorsAreRolledBackToo() {
        assertThrows(AssertionError.class, () -> world.transactions.execute(() -> {
            world.accounts.save(new Account("ACC-A", "Asha Rao", 1L, 100_000L));
            throw new AssertionError("an Error, not an Exception");
        }));
        assertEquals(100_000L, world.balance("ACC-A"));
    }

    @Test
    void nestedUnitOfWorkIsRejectedAndTheOuterOneRollsBack() {
        assertThrows(IllegalStateException.class, () -> world.transactions.execute(() -> {
            world.accounts.save(new Account("ACC-A", "Asha Rao", 1L, 100_000L));
            return world.transactions.execute(() -> "inner");
        }));
        assertEquals(100_000L, world.balance("ACC-A"));
        assertFalse(world.store.isLockHeld(), "the lock is released after the failure");
    }

    @Test
    void resetRestoresTheFixtureAfterRealTransfers() {
        world.transfer("key-0001-ok", "ACC-A", "ACC-B", 10_000);
        world.transfers.nextId();
        world.fixtures.reset();
        assertEquals(100_000L, world.balance("ACC-A"));
        assertEquals(100_000L, world.balance("ACC-B"));
        assertEquals(0L, world.transfers.countTransfers());
        assertEquals(0L, world.ledger.countEntries());
        assertEquals("TRF-000001", world.transfers.nextId(), "the sequence restarts at 1");
        assertTrue(world.transfers.findByIdempotencyKey("key-0001-ok").isEmpty(), "stored keys are deleted");
    }

    @Test
    void injectedFailureAfterDebitLeavesNothingBehind() {
        assertRolledBackAt(FailurePoint.AFTER_DEBIT);
    }

    @Test
    void injectedFailureAfterCreditLeavesNothingBehindNotEvenTheLedger() {
        assertRolledBackAt(FailurePoint.AFTER_CREDIT);
    }

    private void assertRolledBackAt(FailurePoint point) {
        world.faults.arm(point);
        RecordingTransferOutput failed = world.transfer("key-0001-ok", "ACC-A", "ACC-B", 10_000);
        assertEquals(List.of("failure"), failed.calls());
        assertEquals(FailureKind.TRANSFER_FAILED, failed.failureKind());
        assertEquals(100_000L, world.balance("ACC-A"), point + ": source balance");
        assertEquals(100_000L, world.balance("ACC-B"), point + ": destination balance");
        assertEquals(0L, world.transfers.countTransfers(), point + ": transfers");
        assertEquals(0L, world.ledger.countEntries(), point + ": ledger");
        assertTrue(world.transfers.findByIdempotencyKey("key-0001-ok").isEmpty(), point + ": key");

        world.faults.arm(FailurePoint.NONE);
        RecordingTransferOutput retry = world.transfer("key-0001-ok", "ACC-A", "ACC-B", 10_000);
        assertEquals(List.of("success"), retry.calls(), "the same key succeeds after the rollback");
        assertEquals("TRF-000001", retry.response().transferId(), point + ": the sequence is part of the snapshot");
        assertTrue(world.audit.execute().balanced());
    }
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/adapter/persistence/memory/MemoryWorld.java`

`````java
package com.senior.pocketbank.adapter.persistence.memory;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import com.senior.pocketbank.usecase.GetAuditSummary;
import com.senior.pocketbank.usecase.RecordingTransferOutput;
import com.senior.pocketbank.usecase.ScriptedFaultPoint;
import com.senior.pocketbank.usecase.TransferMoneyInteractor;
import com.senior.pocketbank.usecase.TransferRequest;

/**
 * Test helper: the production memory adapter wired by hand (no Spring) under the REAL interactors, with a scripted fault
 * point. The adapter tests use it to prove rollback, ordering and locking against the actual adapter code.
 */
final class MemoryWorld {

    final MemoryStore store = new MemoryStore();
    final MemoryAccountGateway accounts = new MemoryAccountGateway(store);
    final MemoryTransferGateway transfers = new MemoryTransferGateway(store);
    final MemoryLedgerGateway ledger = new MemoryLedgerGateway(store);
    final MemoryFixtureGateway fixtures = new MemoryFixtureGateway(store);
    final MemoryTransactionBoundary transactions = new MemoryTransactionBoundary(store);
    final ScriptedFaultPoint faults = new ScriptedFaultPoint();
    final TransferMoneyInteractor interactor = new TransferMoneyInteractor(accounts, transfers, ledger, transactions, faults,
            Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));
    final GetAuditSummary audit = new GetAuditSummary(accounts, transfers, ledger, transactions);

    /** Runs one transfer through the real interactor and returns what it reported. */
    RecordingTransferOutput transfer(String key, String from, String to, long amountMinor) {
        RecordingTransferOutput output = new RecordingTransferOutput();
        interactor.execute(new TransferRequest(key, from, to, amountMinor), output);
        return output;
    }

    /** Balance of one account. */
    long balance(String accountId) {
        return accounts.findById(accountId).orElseThrow().balanceMinor();
    }
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/adapter/persistence/memory/probe/jdbcdep/MemoryDependsOnJdbcProbe.java`

`````java
package com.senior.pocketbank.adapter.persistence.memory.probe.jdbcdep;

import com.senior.pocketbank.adapter.persistence.jdbc.JdbcAccountGateway;

/**
 * PROBE, never instantiated, test-only. Violates rule R4d ("adapter.persistence.memory does not depend on
 * adapter.persistence.jdbc"): the in-memory adapter leaning on the SQL one.
 */
@SuppressWarnings("unused")
public final class MemoryDependsOnJdbcProbe {

    private JdbcAccountGateway gateway;
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/adapter/persistence/memory/probe/webdep/PersistenceDependsOnWebProbe.java`

`````java
package com.senior.pocketbank.adapter.persistence.memory.probe.webdep;

import com.senior.pocketbank.adapter.web.ApiError;

/**
 * PROBE, never instantiated, test-only. Violates rule R4b ("adapter.persistence does not depend on adapter.web"): a storage
 * class that knows the HTTP error body.
 */
@SuppressWarnings("unused")
public final class PersistenceDependsOnWebProbe {

    private ApiError error;
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/adapter/web/RequestBodiesPlainTest.java`

`````java
package com.senior.pocketbank.adapter.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.json.JsonMapper;

/**
 * Plain test (no Spring, no servlet) of the web adapter's request-shape rules: media type, strict JSON, field types. These
 * are the rules of the contract that the shared black-box suite also checks over HTTP; here they run in milliseconds.
 */
class RequestBodiesPlainTest {

    private final JsonMapper mapper = WebJson.newMapper();

    private static final String VALID =
            "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000}";

    private RequestBodies.TransferBody parse(String json) {
        return RequestBodies.parseTransfer(mapper, json.getBytes(StandardCharsets.UTF_8));
    }

    private void assertInvalidRequest(String label, String json) {
        ApiException e = assertThrows(ApiException.class, () -> parse(json), label);
        assertEquals(400, e.error().status(), label);
        assertEquals("invalid_request", e.error().error(), label);
    }

    private static void assertUnsupportedMediaType(String contentType) {
        ApiException e = assertThrows(ApiException.class, () -> RequestBodies.requireJsonContentType(contentType),
                "content type " + contentType);
        assertEquals(415, e.error().status());
        assertEquals("unsupported_media_type", e.error().error());
    }

    @Test
    void validBodyYieldsTheThreeFields() {
        RequestBodies.TransferBody body = parse(VALID);
        assertEquals("ACC-A", body.fromAccount());
        assertEquals("ACC-B", body.toAccount());
        assertEquals(10_000L, body.amountMinor());
    }

    @Test
    void fieldOrderAndWhitespaceDoNotMatter() {
        RequestBodies.TransferBody body = parse("{ \"amountMinor\" : 10000, \"toAccount\":\"ACC-B\",\n \"fromAccount\":\"ACC-A\" }");
        assertEquals(new RequestBodies.TransferBody("ACC-A", "ACC-B", 10_000L), body);
    }

    @Test
    void valuesOfTheWrongKindOfNumberAreNotJudgedHere() {
        assertEquals(-5L, parse("{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":-5}").amountMinor());
        assertEquals(Long.MIN_VALUE,
                parse("{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":-9223372036854775808}").amountMinor());
    }

    @Test
    void emptyAndBlankBodiesAreInvalid() {
        assertInvalidRequest("empty", "");
        assertInvalidRequest("blank", "   ");
    }

    @Test
    void malformedJsonIsInvalid() {
        assertInvalidRequest("truncated", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000");
        assertInvalidRequest("unquoted names", "{fromAccount:\"ACC-A\"}");
        assertInvalidRequest("not json", "not json");
        assertInvalidRequest("trailing comma", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,}");
    }

    @Test
    void trailingTokensAreInvalid() {
        assertInvalidRequest("second object", VALID + " {}");
        assertInvalidRequest("garbage", VALID + " x");
        assertInvalidRequest("written twice", VALID + VALID);
    }

    @Test
    void duplicatePropertiesAreInvalid() {
        assertInvalidRequest("duplicate fromAccount",
                "{\"fromAccount\":\"ACC-A\",\"fromAccount\":\"ACC-B\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000}");
        assertInvalidRequest("duplicate amountMinor",
                "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,\"amountMinor\":10000}");
    }

    @Test
    void unknownPropertiesAreInvalid() {
        assertInvalidRequest("extra", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,\"note\":\"hi\"}");
        assertInvalidRequest("misspelled", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amount\":1}");
    }

    @Test
    void missingFieldsAreInvalid() {
        assertInvalidRequest("no from", "{\"toAccount\":\"ACC-B\",\"amountMinor\":10000}");
        assertInvalidRequest("no to", "{\"fromAccount\":\"ACC-A\",\"amountMinor\":10000}");
        assertInvalidRequest("no amount", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\"}");
        assertInvalidRequest("empty object", "{}");
    }

    @Test
    void amountMustBeAnIntegralNumberThatFitsALong() {
        String[] bad = {"\"10000\"", "100.5", "100.0", "1e3", "99999999999999999999", "9223372036854775808", "true", "null", "[10000]"};
        for (String amount : bad) {
            assertInvalidRequest("amount " + amount,
                    "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":" + amount + "}");
        }
    }

    @Test
    void accountsMustBeStrings() {
        for (String value : new String[] {"5", "null", "{}", "true", "[\"ACC-A\"]"}) {
            assertInvalidRequest("fromAccount " + value,
                    "{\"fromAccount\":" + value + ",\"toAccount\":\"ACC-B\",\"amountMinor\":10000}");
            assertInvalidRequest("toAccount " + value,
                    "{\"fromAccount\":\"ACC-A\",\"toAccount\":" + value + ",\"amountMinor\":10000}");
        }
    }

    @Test
    void nonObjectBodiesAreInvalid() {
        for (String body : new String[] {"[]", "12", "null", "\"text\"", "true"}) {
            assertInvalidRequest("body " + body, body);
        }
    }

    @Test
    void bytesThatAreNotUtf8AreInvalid() {
        byte[] broken = {'{', (byte) 0xC3, 0x28, '}'};
        ApiException e = assertThrows(ApiException.class, () -> RequestBodies.parseTransfer(mapper, broken));
        assertEquals("invalid_request", e.error().error());
    }

    @Test
    void jsonMediaTypeIsAcceptedWithOrWithoutUtf8Charset() {
        RequestBodies.requireJsonContentType("application/json");
        RequestBodies.requireJsonContentType("application/json; charset=UTF-8");
        RequestBodies.requireJsonContentType("Application/JSON;charset=utf-8");
        RequestBodies.requireJsonContentType("application/json; charset=\"utf-8\"");
    }

    @Test
    void otherMediaTypesAndCharsetsAreUnsupported() {
        assertUnsupportedMediaType(null);
        assertUnsupportedMediaType("text/plain");
        assertUnsupportedMediaType("application/xml");
        assertUnsupportedMediaType("application/jsonx");
        assertUnsupportedMediaType("application/json; charset=ISO-8859-1");
        assertUnsupportedMediaType("");
    }

    @Test
    void bodyOverTheLimitIsInvalidAndAtTheLimitIsRead() throws IOException {
        byte[] atLimit = new byte[RequestBodies.MAX_BODY_BYTES];
        assertEquals(RequestBodies.MAX_BODY_BYTES, RequestBodies.readLimited(new ByteArrayInputStream(atLimit)).length);
        byte[] tooLarge = new byte[RequestBodies.MAX_BODY_BYTES + 1];
        ApiException e = assertThrows(ApiException.class, () -> RequestBodies.readLimited(new ByteArrayInputStream(tooLarge)));
        assertEquals("invalid_request", e.error().error());
    }
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/adapter/web/TransferPresenterPlainTest.java`

`````java
package com.senior.pocketbank.adapter.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.senior.pocketbank.usecase.FailureKind;
import com.senior.pocketbank.usecase.TransferFailure;
import com.senior.pocketbank.usecase.TransferResponse;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Plain test (no Spring) of the web presenter, the implementation of the use-case ring's output boundary: what the client
 * sees for success, replay and every failure kind, including the exact field order of the contract.
 */
class TransferPresenterPlainTest {

    private static final TransferResponse RESPONSE = new TransferResponse("TRF-000001", "ACC-A", "ACC-B", 10_000L,
            90_000L, 110_000L, Instant.parse("2026-01-01T00:00:00Z"));

    private final JsonMapper mapper = WebJson.newMapper();

    @Test
    void successIs201WithTheExactContractBody() {
        TransferPresenter presenter = new TransferPresenter(mapper);
        presenter.presentSuccess(RESPONSE);
        WebReply reply = presenter.reply();
        assertEquals(201, reply.status());
        assertFalse(reply.replay());
        assertEquals("{\"transferId\":\"TRF-000001\",\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,"
                + "\"status\":\"COMPLETED\",\"fromBalanceMinor\":90000,\"toBalanceMinor\":110000,"
                + "\"createdAt\":\"2026-01-01T00:00:00Z\"}", reply.body());
    }

    @Test
    void replayIs200WithTheSameBodyAndTheReplayFlag() {
        TransferPresenter success = new TransferPresenter(mapper);
        success.presentSuccess(RESPONSE);
        TransferPresenter replay = new TransferPresenter(mapper);
        replay.presentReplay(RESPONSE);
        assertEquals(200, replay.reply().status());
        assertTrue(replay.reply().replay());
        assertEquals(success.reply().body(), replay.reply().body());
    }

    @Test
    void everyFailureKindIsTranslatedToTheContractStatusAndCode() {
        Object[][] table = {
            {FailureKind.INVALID_IDEMPOTENCY_KEY, 400, "invalid_idempotency_key"},
            {FailureKind.INVALID_AMOUNT, 422, "invalid_amount"},
            {FailureKind.SAME_ACCOUNT, 422, "same_account"},
            {FailureKind.ACCOUNT_NOT_FOUND, 404, "account_not_found"},
            {FailureKind.INSUFFICIENT_FUNDS, 422, "insufficient_funds"},
            {FailureKind.IDEMPOTENCY_KEY_REUSED, 422, "idempotency_key_reused"},
            {FailureKind.INVALID_ACCOUNT_ID, 400, "invalid_account_id"},
            {FailureKind.TRANSFER_NOT_FOUND, 404, "transfer_not_found"},
            {FailureKind.TRANSFER_FAILED, 500, "transfer_failed"},
        };
        assertEquals(FailureKind.values().length, table.length, "the table must cover every kind");
        for (Object[] row : table) {
            TransferPresenter presenter = new TransferPresenter(mapper);
            presenter.presentFailure(new TransferFailure((FailureKind) row[0], new IllegalStateException("cause")));
            WebReply reply = presenter.reply();
            assertEquals((int) (Integer) row[1], reply.status(), "status of " + row[0]);
            assertFalse(reply.replay());
            JsonNode body = mapper.readTree(reply.body());
            assertEquals(row[2], body.get("error").stringValue(), "code of " + row[0]);
            assertEquals((int) (Integer) row[1], body.get("status").intValue(), "status field of " + row[0]);
        }
    }

    @Test
    void errorBodyHasExactlyStatusErrorMessageInThatOrder() {
        for (FailureKind kind : FailureKind.values()) {
            TransferPresenter presenter = new TransferPresenter(mapper);
            presenter.presentFailure(new TransferFailure(kind, new IllegalStateException("cause")));
            JsonNode body = mapper.readTree(presenter.reply().body());
            List<String> names = new ArrayList<>(body.propertyNames());
            assertEquals(List.of("status", "error", "message"), names, "fields of " + kind);
            assertFalse(body.get("message").stringValue().isBlank(), "message of " + kind);
        }
    }

    @Test
    void transferFailedNeverRevealsTheCause() {
        TransferPresenter presenter = new TransferPresenter(mapper);
        presenter.presentFailure(new TransferFailure(FailureKind.TRANSFER_FAILED,
                new IllegalStateException("secret-sql-detail at com.senior.pocketbank.Internal")));
        String body = presenter.reply().body();
        assertFalse(body.contains("secret-sql-detail"));
        assertFalse(body.contains("IllegalStateException"));
        assertFalse(body.contains("Exception"));
        assertFalse(body.contains("at com."));
    }

    @Test
    void everyKindHasAMappingWithAnErrorStatus() {
        for (FailureKind kind : FailureKind.values()) {
            ApiError error = ApiErrors.forKind(kind);
            assertNotNull(error, kind.name());
            assertTrue(error.status() >= 400, kind.name());
            assertFalse(error.error().isBlank(), kind.name());
        }
    }

    @Test
    void askingForTheReplyBeforeTheUseCaseDeliveredIsAnError() {
        TransferPresenter presenter = new TransferPresenter(mapper);
        assertThrows(IllegalStateException.class, presenter::reply);
    }

    @Test
    void timeIsWrittenAsUtcSecondsWithZ() {
        assertEquals("2026-01-01T00:00:00Z", Views.time(Instant.parse("2026-01-01T00:00:00.999Z")));
        assertEquals("2026-12-31T23:59:59Z", Views.time(Instant.parse("2026-12-31T23:59:59Z")));
    }
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/adapter/web/probe/applicationdep/WebDependsOnApplicationProbe.java`

`````java
package com.senior.pocketbank.adapter.web.probe.applicationdep;

import com.senior.pocketbank.PocketBankApplication;

/**
 * PROBE, never instantiated, test-only. Violates rule R3 ("adapter depends on usecase, entity, java.. and framework
 * libraries only"): an adapter that names the root application class, which lies outside every allowed package.
 */
@SuppressWarnings("unused")
public final class WebDependsOnApplicationProbe {

    private PocketBankApplication application;
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/adapter/web/probe/frameworkdep/WebUsesFrameworkProbe.java`

`````java
package com.senior.pocketbank.adapter.web.probe.frameworkdep;

import com.senior.pocketbank.framework.config.PocketBankProperties;

/**
 * PROBE, never instantiated, test-only. Violates rule R5 ("nothing outside framework and the root application depends on
 * framework"): an adapter that reaches OUTWARD to the configuration of the composition root.
 */
@SuppressWarnings("unused")
public final class WebUsesFrameworkProbe {

    private PocketBankProperties properties;
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/adapter/web/probe/persistencedep/WebDependsOnPersistenceProbe.java`

`````java
package com.senior.pocketbank.adapter.web.probe.persistencedep;

import com.senior.pocketbank.adapter.persistence.memory.MemoryAccountGateway;

/**
 * PROBE, never instantiated, test-only. Violates rule R4a ("adapter.web does not depend on adapter.persistence"): a
 * controller-side class that grabs a concrete gateway and bypasses the use case.
 */
@SuppressWarnings("unused")
public final class WebDependsOnPersistenceProbe {

    private MemoryAccountGateway gateway;
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/entity/AccountPlainTest.java`

`````java
package com.senior.pocketbank.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/** Plain test of the {@link Account} entity, the {@link Identifiers} formats and the {@link Fixture}. No Spring. */
class AccountPlainTest {

    private static Account account(long balance) {
        return new Account("ACC-A", "Asha Rao", balance, 1_000L);
    }

    @Test
    void debitLowersTheBalanceAndKeepsEverythingElse() {
        Account after = account(500).debit(200);
        assertEquals(300L, after.balanceMinor());
        assertEquals("ACC-A", after.id());
        assertEquals("Asha Rao", after.holder());
        assertEquals(1_000L, after.openingMinor());
    }

    @Test
    void creditRaisesTheBalance() {
        assertEquals(700L, account(500).credit(200).balanceMinor());
    }

    @Test
    void entityIsImmutableSoTheOriginalKeepsItsBalance() {
        Account original = account(500);
        original.debit(100);
        original.credit(100);
        assertEquals(500L, original.balanceMinor());
    }

    @Test
    void debitOfExactlyTheBalanceIsAllowedAndOneMoreIsRefused() {
        assertEquals(0L, account(500).debit(500).balanceMinor());
        assertThrows(InsufficientFundsException.class, () -> account(500).debit(501));
    }

    @Test
    void nonPositiveAmountsAreProgrammingErrors() {
        assertThrows(IllegalArgumentException.class, () -> account(500).debit(0));
        assertThrows(IllegalArgumentException.class, () -> account(500).credit(-1));
    }

    @Test
    void anAccountCanNeverBeBuiltWithANegativeBalance() {
        assertThrows(IllegalArgumentException.class, () -> account(-1));
        assertThrows(IllegalArgumentException.class, () -> new Account("ACC-A", "Asha Rao", 0, -1));
    }

    @Test
    void accountIdFormat() {
        for (String valid : List.of("ACC-A", "a", "A-1-b-2", "0".repeat(32))) {
            assertTrue(Identifiers.isAccountId(valid), valid);
        }
        for (String invalid : List.of("", "bad_id", "has space", "A".repeat(33), "ACC-A\n", "ACC/A")) {
            assertFalse(Identifiers.isAccountId(invalid), "'" + invalid + "'");
        }
        assertFalse(Identifiers.isAccountId(null));
    }

    @Test
    void transferIdFormat() {
        assertTrue(Identifiers.isTransferId("TRF-000001"));
        for (String invalid : List.of("TRF-12345", "TRF-1234567", "trf-000001", "TRF-00000a", "TRF-000001 ", "")) {
            assertFalse(Identifiers.isTransferId(invalid), "'" + invalid + "'");
        }
        assertFalse(Identifiers.isTransferId(null));
    }

    @Test
    void fixtureHoldsTwoAccountsWorthTwoHundredThousandInTotal() {
        List<Account> accounts = Fixture.accounts();
        assertEquals(List.of("ACC-A", "ACC-B"), accounts.stream().map(Account::id).toList());
        assertEquals(200_000L, accounts.stream().mapToLong(Account::balanceMinor).sum());
        assertTrue(accounts.stream().allMatch(a -> a.balanceMinor() == a.openingMinor()));
    }
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/entity/RequestFingerprintPlainTest.java`

`````java
package com.senior.pocketbank.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Plain test of {@link RequestFingerprint} and of {@link TransferRecord#isSameRequest}. No Spring. */
class RequestFingerprintPlainTest {

    @Test
    void fingerprintIsSixtyFourLowerCaseHexCharacters() {
        String hash = RequestFingerprint.of("ACC-A", "ACC-B", 10_000L);
        assertEquals(64, hash.length());
        assertTrue(hash.matches("^[0-9a-f]{64}$"), hash);
    }

    @Test
    void sameMeaningGivesTheSameFingerprint() {
        assertEquals(RequestFingerprint.of("ACC-A", "ACC-B", 10_000L), RequestFingerprint.of("ACC-A", "ACC-B", 10_000L));
    }

    @Test
    void anyDifferenceInSourceDestinationOrAmountChangesTheFingerprint() {
        String base = RequestFingerprint.of("ACC-A", "ACC-B", 10_000L);
        assertNotEquals(base, RequestFingerprint.of("ACC-B", "ACC-A", 10_000L));
        assertNotEquals(base, RequestFingerprint.of("ACC-A", "ACC-C", 10_000L));
        assertNotEquals(base, RequestFingerprint.of("ACC-A", "ACC-B", 10_001L));
    }

    @Test
    void storedTransferTellsReplayFromReuse() {
        String hash = RequestFingerprint.of("ACC-A", "ACC-B", 10_000L);
        TransferRecord record = new TransferRecord("TRF-000001", "key-0001-ok", hash, "ACC-A", "ACC-B", 10_000L, 90_000L,
                110_000L, java.time.Instant.parse("2026-01-01T00:00:00Z"));
        assertTrue(record.isSameRequest(RequestFingerprint.of("ACC-A", "ACC-B", 10_000L)));
        assertFalse(record.isSameRequest(RequestFingerprint.of("ACC-A", "ACC-B", 5_000L)));
    }
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/entity/TransferRulesPlainTest.java`

`````java
package com.senior.pocketbank.entity;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** Plain test of the transfer rules in the entity ring: amount range, distinct accounts, key format, funds. No Spring. */
class TransferRulesPlainTest {

    private static final Account ASHA = new Account("ACC-A", "Asha Rao", 100_000L, 100_000L);
    private static final Account BALA = new Account("ACC-B", "Bala Iyer", 100_000L, 100_000L);

    @Test
    void amountBoundsAreInclusive() {
        assertDoesNotThrow(() -> TransferRules.checkAmount(1L));
        assertDoesNotThrow(() -> TransferRules.checkAmount(100_000_000L));
    }

    @Test
    void amountBelowTheMinimumIsInvalid() {
        for (long amount : new long[] {0L, -1L, Long.MIN_VALUE}) {
            assertThrows(InvalidAmountException.class, () -> TransferRules.checkAmount(amount), "amount " + amount);
        }
    }

    @Test
    void amountAboveTheMaximumIsInvalid() {
        assertThrows(InvalidAmountException.class, () -> TransferRules.checkAmount(100_000_001L));
        assertThrows(InvalidAmountException.class, () -> TransferRules.checkAmount(Long.MAX_VALUE));
    }

    @Test
    void sameAccountIsRefusedAndDifferentAccountsPass() {
        assertThrows(SameAccountException.class, () -> TransferRules.checkDistinct("ACC-A", "ACC-A"));
        assertDoesNotThrow(() -> TransferRules.checkDistinct("ACC-A", "ACC-B"));
    }

    @Test
    void idempotencyKeyOfEightToSixtyFourAllowedCharactersIsValid() {
        for (String key : new String[] {"exactly8", "k".repeat(64), "A.b_c-1x", "contract-key-0001"}) {
            assertDoesNotThrow(() -> TransferRules.checkIdempotencyKey(key), key);
        }
    }

    @Test
    void idempotencyKeyOfTheWrongLengthOrWithIllegalCharactersIsInvalid() {
        for (String key : new String[] {"short77", "k".repeat(65), "has space key", "bad/slash/key1", "semi;colon;key1", "", "ünïcode-key-1"}) {
            assertThrows(InvalidIdempotencyKeyException.class, () -> TransferRules.checkIdempotencyKey(key), "key '" + key + "'");
        }
        assertThrows(InvalidIdempotencyKeyException.class, () -> TransferRules.checkIdempotencyKey(null));
    }

    @Test
    void planMovesTheAmountFromSourceToDestination() {
        TransferRules.Plan plan = TransferRules.plan(ASHA, BALA, 10_000L);
        assertEquals(90_000L, plan.from().balanceMinor());
        assertEquals(110_000L, plan.to().balanceMinor());
    }

    @Test
    void planConservesTheTotal() {
        TransferRules.Plan plan = TransferRules.plan(ASHA, BALA, 12_345L);
        assertEquals(ASHA.balanceMinor() + BALA.balanceMinor(), plan.from().balanceMinor() + plan.to().balanceMinor());
    }

    @Test
    void planAllowsExactlyTheBalanceAndRefusesOneMore() {
        TransferRules.Plan all = TransferRules.plan(ASHA, BALA, 100_000L);
        assertEquals(0L, all.from().balanceMinor());
        assertEquals(200_000L, all.to().balanceMinor());
        assertThrows(InsufficientFundsException.class, () -> TransferRules.plan(ASHA, BALA, 100_001L));
    }

    @Test
    void planDoesNotChangeItsInputs() {
        TransferRules.plan(ASHA, BALA, 10_000L);
        assertEquals(100_000L, ASHA.balanceMinor());
        assertEquals(100_000L, BALA.balanceMinor());
    }
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/entity/probe/jakartause/EntityUsesJakartaProbe.java`

`````java
package com.senior.pocketbank.entity.probe.jakartause;

import jakarta.servlet.http.HttpServletRequest;

/**
 * PROBE, never instantiated, test-only. Violates rule R6 ("no org.springframework, jakarta or java.sql in entity and
 * usecase") and R1: an entity that knows the servlet API.
 */
@SuppressWarnings("unused")
public final class EntityUsesJakartaProbe {

    private HttpServletRequest request;
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/entity/probe/usecasedep/EntityDependsOnUsecaseProbe.java`

`````java
package com.senior.pocketbank.entity.probe.usecasedep;

import com.senior.pocketbank.usecase.TransferRequest;

/**
 * PROBE, never instantiated, test-only. Violates rule R1 ("entity depends only on java.. and itself"): an entity reaching
 * OUTWARD to a use-case type. The violation probe test must see ArchUnit reject this class.
 */
@SuppressWarnings("unused")
public final class EntityDependsOnUsecaseProbe {

    private TransferRequest request;
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/framework/config/StartupChecksPlainTest.java`

`````java
package com.senior.pocketbank.framework.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.senior.pocketbank.usecase.FailurePoint;

/**
 * Plain test (no Spring context) of the startup rules and of the lab failure switch, which live in the outermost ring but
 * are pure Java: the rules are static methods, the fault point is a small class.
 */
class StartupChecksPlainTest {

    @Test
    void memoryPersistenceNeedsNoPassword() {
        assertDoesNotThrow(() -> StartupChecks.check("memory", "", "127.0.0.1"));
        assertDoesNotThrow(() -> StartupChecks.check("memory", null, "127.0.0.1"));
    }

    @Test
    void jdbcPersistenceWithAPasswordIsAccepted() {
        assertDoesNotThrow(() -> StartupChecks.check("jdbc", "present", "127.0.0.1"));
    }

    @Test
    void jdbcPersistenceWithoutAPasswordIsRefusedAndTheMessageNamesTheVariableNotAValue() {
        for (String missing : new String[] {null, "", "   "}) {
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> StartupChecks.check("jdbc", missing, "127.0.0.1"));
            assertTrue(e.getMessage().contains("PB_DB_PASSWORD"), e.getMessage());
        }
    }

    @Test
    void unknownOrMissingPersistenceIsRefused() {
        for (String value : new String[] {"mongo", "JDBC", "", null, "memory,jdbc"}) {
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> StartupChecks.check(value, "present", "127.0.0.1"));
            assertTrue(e.getMessage().contains("pocketbank.persistence"), e.getMessage());
        }
    }

    @Test
    void onlyLoopbackAddressesAreAccepted() {
        for (String ok : new String[] {"127.0.0.1", "127.1.2.3", "localhost", "::1", "[::1]"}) {
            assertDoesNotThrow(() -> StartupChecks.check("memory", "", ok), ok);
        }
        for (String bad : new String[] {"0.0.0.0", "192.168.1.5", "10.0.0.1", "example.org", "", null}) {
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> StartupChecks.check("memory", "", bad), String.valueOf(bad));
            assertTrue(e.getMessage().contains("server.address"), e.getMessage());
        }
    }

    @Test
    void faultPointIsDisarmedAtFirstAndNeverThrowsForNone() {
        LabFaultPoint faults = new LabFaultPoint();
        assertTrue(faults.current() == FailurePoint.NONE);
        assertDoesNotThrow(() -> faults.reach(FailurePoint.AFTER_DEBIT));
        assertDoesNotThrow(() -> faults.reach(FailurePoint.AFTER_CREDIT));
        assertDoesNotThrow(() -> faults.reach(FailurePoint.NONE));
    }

    @Test
    void armedFaultPointThrowsOnlyAtItsOwnPointAndEveryTime() {
        LabFaultPoint faults = new LabFaultPoint();
        faults.arm(FailurePoint.AFTER_DEBIT);
        assertDoesNotThrow(() -> faults.reach(FailurePoint.AFTER_CREDIT));
        assertThrows(InjectedFailureException.class, () -> faults.reach(FailurePoint.AFTER_DEBIT));
        assertThrows(InjectedFailureException.class, () -> faults.reach(FailurePoint.AFTER_DEBIT));
        faults.arm(FailurePoint.NONE);
        assertDoesNotThrow(() -> faults.reach(FailurePoint.AFTER_DEBIT));
        assertFalse(faults.current() != FailurePoint.NONE);
    }
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/usecase/FailureKindPlainTest.java`

`````java
package com.senior.pocketbank.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.senior.pocketbank.entity.AccountNotFoundException;
import com.senior.pocketbank.entity.IdempotencyKeyReusedException;
import com.senior.pocketbank.entity.InsufficientFundsException;
import com.senior.pocketbank.entity.InvalidAccountIdException;
import com.senior.pocketbank.entity.InvalidAmountException;
import com.senior.pocketbank.entity.InvalidIdempotencyKeyException;
import com.senior.pocketbank.entity.SameAccountException;
import com.senior.pocketbank.entity.TransferNotFoundException;

/** Plain test of the classification of errors into the use-case ring's {@link FailureKind}. */
class FailureKindPlainTest {

    @Test
    void everyDomainExceptionMapsToItsOwnKind() {
        assertEquals(FailureKind.INVALID_IDEMPOTENCY_KEY, FailureKind.of(new InvalidIdempotencyKeyException()));
        assertEquals(FailureKind.INVALID_AMOUNT, FailureKind.of(new InvalidAmountException()));
        assertEquals(FailureKind.SAME_ACCOUNT, FailureKind.of(new SameAccountException()));
        assertEquals(FailureKind.ACCOUNT_NOT_FOUND, FailureKind.of(new AccountNotFoundException()));
        assertEquals(FailureKind.INSUFFICIENT_FUNDS, FailureKind.of(new InsufficientFundsException()));
        assertEquals(FailureKind.IDEMPOTENCY_KEY_REUSED, FailureKind.of(new IdempotencyKeyReusedException()));
        assertEquals(FailureKind.INVALID_ACCOUNT_ID, FailureKind.of(new InvalidAccountIdException()));
        assertEquals(FailureKind.TRANSFER_NOT_FOUND, FailureKind.of(new TransferNotFoundException()));
    }

    @Test
    void anythingElseIsATransferFailure() {
        assertEquals(FailureKind.TRANSFER_FAILED, FailureKind.of(new IllegalStateException("injected")));
        assertEquals(FailureKind.TRANSFER_FAILED, FailureKind.of(new DuplicateIdempotencyKeyException(new RuntimeException())));
        assertEquals(FailureKind.TRANSFER_FAILED, FailureKind.of(new OutOfMemoryError()));
    }
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/usecase/FakeBank.java`

`````java
package com.senior.pocketbank.usecase;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Supplier;

import com.senior.pocketbank.entity.Account;
import com.senior.pocketbank.entity.Fixture;
import com.senior.pocketbank.entity.LedgerEntry;
import com.senior.pocketbank.entity.TransferRecord;

/**
 * Test helper (hand-written fake, no mock library): a complete in-memory bank for the use-case tests. It implements the
 * four gateway ports and the {@link TransactionBoundary} over ONE state object, and its transaction boundary snapshots that
 * state and restores it when the work throws, so a fault-injecting {@link FaultPoint} can prove the rollback rule of the
 * interactor without any adapter, any Spring class or any database.
 *
 * <p>Written independently of the production memory adapter on purpose: the use-case tests must not depend on an adapter.
 */
public final class FakeBank {

    private static final class State {
        final TreeMap<String, Account> accounts = new TreeMap<>();
        final LinkedHashMap<String, TransferRecord> byId = new LinkedHashMap<>();
        final HashMap<String, TransferRecord> byKey = new HashMap<>();
        final ArrayList<LedgerEntry> ledger = new ArrayList<>();
        long sequence;

        State copy() {
            State copy = new State();
            copy.accounts.putAll(accounts);
            copy.byId.putAll(byId);
            copy.byKey.putAll(byKey);
            copy.ledger.addAll(ledger);
            copy.sequence = sequence;
            return copy;
        }
    }

    private State state = freshState();
    private boolean staleLookupOnce;
    private int unitsStarted;
    private int unitsRolledBack;

    private static State freshState() {
        State fresh = new State();
        for (Account account : Fixture.accounts()) {
            fresh.accounts.put(account.id(), account);
        }
        return fresh;
    }

    /** The account port over this bank. */
    public AccountGateway accounts() {
        return new AccountGateway() {
            @Override
            public List<Account> findAll() {
                return List.copyOf(state.accounts.values());
            }

            @Override
            public Optional<Account> findById(String id) {
                return Optional.ofNullable(state.accounts.get(id));
            }

            @Override
            public List<Account> lockForUpdate(String firstId, String secondId) {
                List<Account> found = new ArrayList<>();
                String low = firstId.compareTo(secondId) <= 0 ? firstId : secondId;
                String high = firstId.compareTo(secondId) <= 0 ? secondId : firstId;
                if (state.accounts.containsKey(low)) {
                    found.add(state.accounts.get(low));
                }
                if (!high.equals(low) && state.accounts.containsKey(high)) {
                    found.add(state.accounts.get(high));
                }
                return found;
            }

            @Override
            public void save(Account account) {
                state.accounts.put(account.id(), account);
            }
        };
    }

    /** The transfer port over this bank. */
    public TransferGateway transfers() {
        return new TransferGateway() {
            @Override
            public Optional<TransferRecord> findByIdempotencyKey(String key) {
                if (staleLookupOnce) {
                    staleLookupOnce = false;
                    return Optional.empty();
                }
                return Optional.ofNullable(state.byKey.get(key));
            }

            @Override
            public Optional<TransferRecord> findById(String id) {
                return Optional.ofNullable(state.byId.get(id));
            }

            @Override
            public String nextId() {
                state.sequence++;
                return String.format(Locale.ROOT, "TRF-%06d", state.sequence);
            }

            @Override
            public void insert(TransferRecord transfer) {
                if (state.byKey.containsKey(transfer.idempotencyKey())) {
                    throw new DuplicateIdempotencyKeyException(new IllegalStateException("fake unique violation"));
                }
                state.byId.put(transfer.id(), transfer);
                state.byKey.put(transfer.idempotencyKey(), transfer);
            }

            @Override
            public long countTransfers() {
                return state.byId.size();
            }
        };
    }

    /** The ledger port over this bank. */
    public LedgerGateway ledger() {
        return new LedgerGateway() {
            @Override
            public void append(LedgerEntry entry) {
                state.ledger.add(entry);
            }

            @Override
            public List<LedgerEntry> findByAccount(String accountId) {
                return state.ledger.stream().filter(entry -> entry.accountId().equals(accountId)).toList();
            }

            @Override
            public long countEntries() {
                return state.ledger.size();
            }
        };
    }

    /** The transaction port: snapshot, run, restore on any RuntimeException, rethrow. */
    public TransactionBoundary transactions() {
        return new TransactionBoundary() {
            @Override
            public <T> T execute(Supplier<T> work) {
                unitsStarted++;
                State snapshot = state.copy();
                try {
                    return work.get();
                } catch (RuntimeException e) {
                    state = snapshot;
                    unitsRolledBack++;
                    throw e;
                }
            }
        };
    }

    /** The next idempotency lookup answers "unknown" although the key is stored (a concurrent request committed meanwhile). */
    public void staleIdempotencyLookupOnce() {
        staleLookupOnce = true;
    }

    /** Overwrites a balance without a ledger line, to build a corrupted bank for the audit test. */
    public void tamperBalance(String accountId, long balanceMinor) {
        Account old = state.accounts.get(accountId);
        state.accounts.put(accountId, new Account(old.id(), old.holder(), balanceMinor, old.openingMinor()));
    }

    /** Current balance of an account. */
    public long balanceOf(String accountId) {
        return state.accounts.get(accountId).balanceMinor();
    }

    /** Number of stored transfers. */
    public int transferCount() {
        return state.byId.size();
    }

    /** Number of stored ledger lines. */
    public int ledgerCount() {
        return state.ledger.size();
    }

    /** How many units of work were started. */
    public int unitsStarted() {
        return unitsStarted;
    }

    /** How many units of work were rolled back. */
    public int unitsRolledBack() {
        return unitsRolledBack;
    }
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/usecase/QueryInteractorsPlainTest.java`

`````java
package com.senior.pocketbank.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.senior.pocketbank.entity.AccountNotFoundException;
import com.senior.pocketbank.entity.Direction;
import com.senior.pocketbank.entity.InvalidAccountIdException;
import com.senior.pocketbank.entity.LedgerEntry;
import com.senior.pocketbank.entity.TransferNotFoundException;

/**
 * Plain test of the query interactors ({@code GetAccounts}, {@code GetAccount}, {@code GetLedger}, {@code GetTransfer},
 * {@code GetAuditSummary}) against the hand-written {@link FakeBank}. No Spring, no database.
 */
class QueryInteractorsPlainTest {

    private final FakeBank bank = new FakeBank();
    private final GetAccounts getAccounts = new GetAccounts(bank.accounts());
    private final GetAccount getAccount = new GetAccount(bank.accounts());
    private final GetLedger getLedger = new GetLedger(bank.accounts(), bank.ledger());
    private final GetTransfer getTransfer = new GetTransfer(bank.transfers());
    private final GetAuditSummary getAudit = new GetAuditSummary(bank.accounts(), bank.transfers(), bank.ledger(),
            bank.transactions());
    private final TransferMoneyInteractor transfer = new TransferMoneyInteractor(bank.accounts(), bank.transfers(),
            bank.ledger(), bank.transactions(), new ScriptedFaultPoint(),
            Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));

    private TransferResponse transfer(String key, String from, String to, long amount) {
        RecordingTransferOutput output = new RecordingTransferOutput();
        transfer.execute(new TransferRequest(key, from, to, amount), output);
        return output.response();
    }

    @Test
    void accountListHoldsTheFixtureAscendingById() {
        List<AccountResponse> accounts = getAccounts.execute();
        assertEquals(2, accounts.size());
        assertEquals(new AccountResponse("ACC-A", "Asha Rao", 100_000L), accounts.get(0));
        assertEquals(new AccountResponse("ACC-B", "Bala Iyer", 100_000L), accounts.get(1));
    }

    @Test
    void oneAccountIsReturnedWithItsCurrentBalance() {
        transfer("key-0001-ok", "ACC-A", "ACC-B", 10_000);
        assertEquals(90_000L, getAccount.execute("ACC-A").balanceMinor());
        assertEquals("Bala Iyer", getAccount.execute("ACC-B").holder());
    }

    @Test
    void malformedAccountIdIsRefusedBeforeAnyLookup() {
        for (String id : new String[] {"bad_id", "A".repeat(33), ""}) {
            assertThrows(InvalidAccountIdException.class, () -> getAccount.execute(id), "id '" + id + "'");
        }
    }

    @Test
    void unknownAccountIsNotFound() {
        assertThrows(AccountNotFoundException.class, () -> getAccount.execute("ACC-Z"));
    }

    @Test
    void ledgerOfAFreshAccountIsEmpty() {
        LedgerResponse ledger = getLedger.execute("ACC-A");
        assertEquals("ACC-A", ledger.accountId());
        assertTrue(ledger.entries().isEmpty());
    }

    @Test
    void ledgerListsTheLinesOldestFirst() {
        TransferResponse first = transfer("key-0001-ok", "ACC-A", "ACC-B", 10_000);
        TransferResponse second = transfer("key-0002-ok", "ACC-B", "ACC-A", 2_500);
        List<LedgerEntry> entries = getLedger.execute("ACC-A").entries();
        assertEquals(2, entries.size());
        assertEquals(new LedgerEntry(first.transferId(), "ACC-A", Direction.DEBIT, 10_000L, 90_000L), entries.get(0));
        assertEquals(new LedgerEntry(second.transferId(), "ACC-A", Direction.CREDIT, 2_500L, 92_500L), entries.get(1));
    }

    @Test
    void ledgerRefusesAMalformedAccountId() {
        assertThrows(InvalidAccountIdException.class, () -> getLedger.execute("bad_id"));
    }

    @Test
    void ledgerOfAnUnknownAccountIsNotFoundAndNotEmpty() {
        assertThrows(AccountNotFoundException.class, () -> getLedger.execute("ACC-Z"));
    }

    @Test
    void storedTransferIsReturnedWithTheCreatedFields() {
        TransferResponse created = transfer("key-0001-ok", "ACC-A", "ACC-B", 10_000);
        assertEquals(created, getTransfer.execute(created.transferId()));
    }

    @Test
    void illFormedTransferIdIsNotFound() {
        transfer("key-0001-ok", "ACC-A", "ACC-B", 100);
        for (String id : new String[] {"abc", "TRF-12345", "TRF-1234567", "trf-000001", "TRF-00000a"}) {
            assertThrows(TransferNotFoundException.class, () -> getTransfer.execute(id), "id " + id);
        }
    }

    @Test
    void unknownTransferIdIsNotFound() {
        assertThrows(TransferNotFoundException.class, () -> getTransfer.execute("TRF-999999"));
    }

    @Test
    void auditOfAFreshBankIsBalancedAndEmpty() {
        AuditResponse audit = getAudit.execute();
        assertEquals(new AuditResponse(2, 200_000L, 200_000L, true, 0L, 0L), audit);
    }

    @Test
    void auditStaysBalancedAfterSeveralTransfers() {
        transfer("key-0001-ok", "ACC-A", "ACC-B", 10_000);
        transfer("key-0002-ok", "ACC-B", "ACC-A", 2_500);
        transfer("key-0003-ok", "ACC-A", "ACC-B", 99);
        AuditResponse audit = getAudit.execute();
        assertTrue(audit.balanced());
        assertEquals(3L, audit.transfers());
        assertEquals(6L, audit.ledgerEntries());
        assertEquals(200_000L, audit.totalMinor());
    }

    @Test
    void auditDetectsABalanceThatDoesNotMatchTheLedger() {
        transfer("key-0001-ok", "ACC-A", "ACC-B", 10_000);
        // money created out of thin air: the total grows and the account no longer reconciles with its ledger
        bank.tamperBalance("ACC-A", 95_000L);
        AuditResponse audit = getAudit.execute();
        assertFalse(audit.balanced());
        assertEquals(205_000L, audit.totalMinor());
        assertEquals(200_000L, audit.openingTotalMinor());
    }

    @Test
    void auditReadsEverythingInsideOneUnitOfWork() {
        getAudit.execute();
        assertEquals(1, bank.unitsStarted());
    }
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/usecase/RecordingTransferOutput.java`

`````java
package com.senior.pocketbank.usecase;

import java.util.ArrayList;
import java.util.List;

/**
 * Test helper (hand-written fake): a {@link TransferOutputBoundary} that records every call, so a test can assert that the
 * interactor delivered exactly ONE result of the right kind. This is how the output boundary is tested without a presenter.
 */
public final class RecordingTransferOutput implements TransferOutputBoundary {

    private final List<String> calls = new ArrayList<>();
    private TransferResponse response;
    private TransferFailure failure;

    @Override
    public void presentSuccess(TransferResponse response) {
        calls.add("success");
        this.response = response;
    }

    @Override
    public void presentReplay(TransferResponse response) {
        calls.add("replay");
        this.response = response;
    }

    @Override
    public void presentFailure(TransferFailure failure) {
        calls.add("failure");
        this.failure = failure;
    }

    /** The names of the calls in order: success, replay or failure. */
    public List<String> calls() {
        return calls;
    }

    /** The response of a success or replay call, null if there was none. */
    public TransferResponse response() {
        return response;
    }

    /** The failure of a failure call, null if there was none. */
    public TransferFailure failure() {
        return failure;
    }

    /** The kind of the failure; fails with a NullPointerException when no failure was presented. */
    public FailureKind failureKind() {
        return failure.kind();
    }
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/usecase/ScriptedFaultPoint.java`

`````java
package com.senior.pocketbank.usecase;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Test helper (hand-written fake): a {@link FaultPoint} that throws when the armed point is reached. It is the fault
 * injection of the use-case tests, the same role the lab bean plays in the running application, without any framework.
 */
public final class ScriptedFaultPoint implements FaultPoint {

    private volatile FailurePoint armed = FailurePoint.NONE;
    private final AtomicInteger reached = new AtomicInteger();

    /** Arms a point; NONE disarms. */
    public void arm(FailurePoint point) {
        armed = point;
    }

    /** How many times any point was announced. */
    public int reachedCount() {
        return reached.get();
    }

    @Override
    public void reach(FailurePoint point) {
        reached.incrementAndGet();
        if (point != FailurePoint.NONE && point == armed) {
            throw new IllegalStateException("scripted failure at " + point);
        }
    }
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/usecase/TransferMoneyInteractorPlainTest.java`

`````java
package com.senior.pocketbank.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.senior.pocketbank.entity.Direction;
import com.senior.pocketbank.entity.LedgerEntry;
import com.senior.pocketbank.entity.TransferRecord;

/**
 * Plain test of the transfer interactor (no Spring, no database, no adapter): the real {@link TransferMoneyInteractor}
 * runs against the hand-written {@link FakeBank} and reports to a {@link RecordingTransferOutput}. This is what Clean
 * Architecture buys: the whole transfer rule set, including rollback, is checked in milliseconds with plain JUnit.
 */
class TransferMoneyInteractorPlainTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00.789Z");
    private static final String KEY = "key-0001-ok";

    private final FakeBank bank = new FakeBank();
    private final ScriptedFaultPoint faults = new ScriptedFaultPoint();
    private final TransferMoneyInteractor interactor = new TransferMoneyInteractor(
            bank.accounts(), bank.transfers(), bank.ledger(), bank.transactions(), faults, Clock.fixed(NOW, ZoneOffset.UTC));

    private RecordingTransferOutput run(String key, String from, String to, long amount) {
        RecordingTransferOutput output = new RecordingTransferOutput();
        interactor.execute(new TransferRequest(key, from, to, amount), output);
        return output;
    }

    private static void assertSingleCall(String expected, RecordingTransferOutput output) {
        assertEquals(List.of(expected), output.calls(), "the interactor must deliver exactly one result");
    }

    private void assertUntouched() {
        assertEquals(100_000L, bank.balanceOf("ACC-A"));
        assertEquals(100_000L, bank.balanceOf("ACC-B"));
        assertEquals(0, bank.transferCount());
        assertEquals(0, bank.ledgerCount());
    }

    @Test
    void standardTransferMovesMoneyAndPresentsSuccess() {
        RecordingTransferOutput output = run(KEY, "ACC-A", "ACC-B", 10_000);
        assertSingleCall("success", output);
        assertEquals(90_000L, bank.balanceOf("ACC-A"));
        assertEquals(110_000L, bank.balanceOf("ACC-B"));
        assertEquals(1, bank.transferCount());
    }

    @Test
    void successResponseCarriesTheStoredFields() {
        TransferResponse response = run(KEY, "ACC-A", "ACC-B", 10_000).response();
        assertEquals("TRF-000001", response.transferId());
        assertEquals("ACC-A", response.fromAccount());
        assertEquals("ACC-B", response.toAccount());
        assertEquals(10_000L, response.amountMinor());
        assertEquals(90_000L, response.fromBalanceMinor());
        assertEquals(110_000L, response.toBalanceMinor());
        assertEquals(Instant.parse("2026-01-01T00:00:00Z"), response.createdAt(), "the time is truncated to seconds");
    }

    @Test
    void ledgerGetsOneDebitAndOneCreditWithBalancesAfter() {
        run(KEY, "ACC-A", "ACC-B", 10_000);
        List<LedgerEntry> debit = bank.ledger().findByAccount("ACC-A");
        List<LedgerEntry> credit = bank.ledger().findByAccount("ACC-B");
        assertEquals(1, debit.size());
        assertEquals(1, credit.size());
        assertEquals(Direction.DEBIT, debit.get(0).direction());
        assertEquals(90_000L, debit.get(0).balanceAfterMinor());
        assertEquals(Direction.CREDIT, credit.get(0).direction());
        assertEquals(110_000L, credit.get(0).balanceAfterMinor());
        assertEquals("TRF-000001", debit.get(0).transferId());
    }

    @Test
    void transferOfExactlyTheBalanceSucceeds() {
        RecordingTransferOutput output = run(KEY, "ACC-A", "ACC-B", 100_000);
        assertSingleCall("success", output);
        assertEquals(0L, bank.balanceOf("ACC-A"));
        assertEquals(200_000L, bank.balanceOf("ACC-B"));
    }

    @Test
    void replayPresentsReplayAndMovesNoMoney() {
        run(KEY, "ACC-A", "ACC-B", 10_000);
        RecordingTransferOutput replay = run(KEY, "ACC-A", "ACC-B", 10_000);
        assertSingleCall("replay", replay);
        assertEquals(90_000L, bank.balanceOf("ACC-A"));
        assertEquals(110_000L, bank.balanceOf("ACC-B"));
        assertEquals(1, bank.transferCount());
        assertEquals(2, bank.ledgerCount());
    }

    @Test
    void replayAnswersWithTheStoredResponse() {
        TransferResponse first = run(KEY, "ACC-A", "ACC-B", 10_000).response();
        TransferResponse replay = run(KEY, "ACC-A", "ACC-B", 10_000).response();
        assertEquals(first, replay);
    }

    @Test
    void replayWinsOverInsufficientFundsOfTheLaterState() {
        run(KEY, "ACC-A", "ACC-B", 100_000);
        RecordingTransferOutput replay = run(KEY, "ACC-A", "ACC-B", 100_000);
        assertSingleCall("replay", replay);
        assertEquals(0L, bank.balanceOf("ACC-A"));
    }

    @Test
    void keyReusedWithAnotherAmountIsRefused() {
        run(KEY, "ACC-A", "ACC-B", 10_000);
        RecordingTransferOutput output = run(KEY, "ACC-A", "ACC-B", 5_000);
        assertSingleCall("failure", output);
        assertEquals(FailureKind.IDEMPOTENCY_KEY_REUSED, output.failureKind());
        assertEquals(90_000L, bank.balanceOf("ACC-A"));
    }

    @Test
    void keyReusedInTheOtherDirectionIsRefused() {
        run(KEY, "ACC-A", "ACC-B", 10_000);
        RecordingTransferOutput output = run(KEY, "ACC-B", "ACC-A", 10_000);
        assertEquals(FailureKind.IDEMPOTENCY_KEY_REUSED, output.failureKind());
    }

    @Test
    void keyReuseIsJudgedBeforeAccountExistence() {
        run(KEY, "ACC-A", "ACC-B", 10_000);
        RecordingTransferOutput output = run(KEY, "ACC-A", "ACC-Z", 10_000);
        assertEquals(FailureKind.IDEMPOTENCY_KEY_REUSED, output.failureKind());
    }

    @Test
    void insufficientFundsLeavesNothingBehindAndStoresNoKey() {
        RecordingTransferOutput output = run(KEY, "ACC-A", "ACC-B", 100_001);
        assertSingleCall("failure", output);
        assertEquals(FailureKind.INSUFFICIENT_FUNDS, output.failureKind());
        assertUntouched();
        assertSingleCall("success", run(KEY, "ACC-A", "ACC-B", 100), "a rejected request stores no key");
    }

    private static void assertSingleCall(String expected, RecordingTransferOutput output, String message) {
        assertEquals(List.of(expected), output.calls(), message);
    }

    @Test
    void unknownSourceAccountIsRefused() {
        RecordingTransferOutput output = run(KEY, "ACC-Z", "ACC-B", 100);
        assertEquals(FailureKind.ACCOUNT_NOT_FOUND, output.failureKind());
        assertUntouched();
    }

    @Test
    void unknownDestinationAccountIsRefused() {
        RecordingTransferOutput output = run(KEY, "ACC-A", "ACC-Z", 100);
        assertEquals(FailureKind.ACCOUNT_NOT_FOUND, output.failureKind());
        assertUntouched();
    }

    @Test
    void idsThatCannotExistAreSimplyNotFound() {
        assertEquals(FailureKind.ACCOUNT_NOT_FOUND, run(KEY, "bad_id", "ACC-B", 100).failureKind());
        assertEquals(FailureKind.ACCOUNT_NOT_FOUND, run("key-0002-ok", "ACC-A", "bad id", 100).failureKind());
    }

    @Test
    void existenceIsJudgedBeforeFunds() {
        RecordingTransferOutput output = run(KEY, "ACC-A", "ACC-Z", 100_000_000);
        assertEquals(FailureKind.ACCOUNT_NOT_FOUND, output.failureKind());
    }

    @Test
    void amountBelowOneIsInvalid() {
        for (long amount : new long[] {0L, -1L, Long.MIN_VALUE}) {
            assertEquals(FailureKind.INVALID_AMOUNT, run(KEY, "ACC-A", "ACC-B", amount).failureKind(), "amount " + amount);
        }
        assertUntouched();
    }

    @Test
    void amountAboveTheMaximumIsInvalidAndTheMaximumPassesTheRangeCheck() {
        assertEquals(FailureKind.INVALID_AMOUNT, run(KEY, "ACC-A", "ACC-B", 100_000_001L).failureKind());
        assertEquals(FailureKind.INSUFFICIENT_FUNDS, run(KEY, "ACC-A", "ACC-B", 100_000_000L).failureKind());
    }

    @Test
    void sameAccountIsRefused() {
        assertEquals(FailureKind.SAME_ACCOUNT, run(KEY, "ACC-A", "ACC-A", 100).failureKind());
        assertUntouched();
    }

    @Test
    void invalidIdempotencyKeyIsRefused() {
        for (String key : new String[] {"short77", "k".repeat(65), "has space key", "bad/slash/key1", "semi;colon;key1", ""}) {
            assertEquals(FailureKind.INVALID_IDEMPOTENCY_KEY, run(key, "ACC-A", "ACC-B", 100).failureKind(), "key '" + key + "'");
        }
        assertUntouched();
    }

    @Test
    void keyLengthsEightAndSixtyFourAreAccepted() {
        assertSingleCall("success", run("exactly8", "ACC-A", "ACC-B", 100));
        assertSingleCall("success", run("k".repeat(64), "ACC-A", "ACC-B", 100));
    }

    @Test
    void checksRunInTheContractOrder() {
        assertEquals(FailureKind.INVALID_IDEMPOTENCY_KEY, run("x", "ACC-A", "ACC-B", 0).failureKind(), "key before amount");
        assertEquals(FailureKind.INVALID_AMOUNT, run(KEY, "ACC-A", "ACC-A", 0).failureKind(), "amount before same account");
        assertEquals(FailureKind.INVALID_AMOUNT, run(KEY, "ACC-Z", "ACC-B", 0).failureKind(), "amount before existence");
        assertEquals(FailureKind.SAME_ACCOUNT, run(KEY, "ACC-Z", "ACC-Z", 100).failureKind(), "same account before existence");
    }

    @Test
    void validationFailuresDoNotEvenStartAUnitOfWork() {
        run("x", "ACC-A", "ACC-B", 100);
        run(KEY, "ACC-A", "ACC-B", 0);
        run(KEY, "ACC-A", "ACC-A", 100);
        assertEquals(0, bank.unitsStarted());
    }

    @Test
    void faultAfterDebitRollsEverythingBack() {
        faults.arm(FailurePoint.AFTER_DEBIT);
        RecordingTransferOutput output = run(KEY, "ACC-A", "ACC-B", 10_000);
        assertSingleCall("failure", output);
        assertEquals(FailureKind.TRANSFER_FAILED, output.failureKind());
        assertUntouched();
        assertEquals(1, bank.unitsRolledBack());
    }

    @Test
    void faultAfterCreditRollsEverythingBackIncludingTheLedger() {
        faults.arm(FailurePoint.AFTER_CREDIT);
        RecordingTransferOutput output = run(KEY, "ACC-A", "ACC-B", 10_000);
        assertEquals(FailureKind.TRANSFER_FAILED, output.failureKind());
        assertUntouched();
        assertEquals(1, bank.unitsRolledBack());
    }

    @Test
    void failureCarriesTheOriginalCauseForTheLog() {
        faults.arm(FailurePoint.AFTER_DEBIT);
        TransferFailure failure = run(KEY, "ACC-A", "ACC-B", 10_000).failure();
        assertInstanceOf(IllegalStateException.class, failure.cause());
        assertTrue(failure.cause().getMessage().contains("AFTER_DEBIT"));
    }

    @Test
    void retryOfTheSameKeyAfterTheRollbackSucceedsAndNumbersFromOne() {
        faults.arm(FailurePoint.AFTER_CREDIT);
        run(KEY, "ACC-A", "ACC-B", 10_000);
        faults.arm(FailurePoint.NONE);
        RecordingTransferOutput retry = run(KEY, "ACC-A", "ACC-B", 10_000);
        assertSingleCall("success", retry);
        assertEquals("TRF-000001", retry.response().transferId(), "the rolled-back number is issued again by the fake");
        assertEquals(90_000L, bank.balanceOf("ACC-A"));
    }

    @Test
    void armedFaultDoesNotMaskBusinessFailures() {
        faults.arm(FailurePoint.AFTER_DEBIT);
        assertEquals(FailureKind.INSUFFICIENT_FUNDS, run(KEY, "ACC-A", "ACC-B", 100_001).failureKind());
        assertEquals(FailureKind.ACCOUNT_NOT_FOUND, run(KEY, "ACC-Z", "ACC-B", 100).failureKind());
        assertEquals(FailureKind.INVALID_AMOUNT, run(KEY, "ACC-A", "ACC-B", 0).failureKind());
        assertEquals(0, faults.reachedCount(), "no point is reached before the rules passed");
    }

    @Test
    void unexpectedStorageErrorBecomesTransferFailedAfterRollback() {
        TransferGateway real = bank.transfers();
        TransferGateway broken = new TransferGateway() {
            @Override
            public Optional<TransferRecord> findByIdempotencyKey(String key) {
                return real.findByIdempotencyKey(key);
            }

            @Override
            public Optional<TransferRecord> findById(String id) {
                return real.findById(id);
            }

            @Override
            public String nextId() {
                return real.nextId();
            }

            @Override
            public void insert(TransferRecord transfer) {
                throw new IllegalStateException("storage exploded");
            }

            @Override
            public long countTransfers() {
                return real.countTransfers();
            }
        };
        TransferMoneyInteractor failing = new TransferMoneyInteractor(
                bank.accounts(), broken, bank.ledger(), bank.transactions(), faults, Clock.fixed(NOW, ZoneOffset.UTC));
        RecordingTransferOutput output = new RecordingTransferOutput();
        failing.execute(new TransferRequest(KEY, "ACC-A", "ACC-B", 10_000), output);
        assertEquals(FailureKind.TRANSFER_FAILED, output.failureKind());
        assertUntouched();
    }

    @Test
    void duplicateKeyRaceIsAnsweredAsAReplayNotAnError() {
        TransferResponse first = run(KEY, "ACC-A", "ACC-B", 10_000).response();
        // The next lookup does not see the stored key (a concurrent request committed in between), so the insert collides.
        bank.staleIdempotencyLookupOnce();
        RecordingTransferOutput second = run(KEY, "ACC-A", "ACC-B", 10_000);
        assertSingleCall("replay", second);
        assertEquals(first, second.response());
        assertEquals(90_000L, bank.balanceOf("ACC-A"), "the colliding attempt was rolled back, money moved once");
        assertEquals(1, bank.transferCount());
        assertEquals(1, bank.unitsRolledBack());
    }
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/usecase/probe/adapterdep/UsecaseDependsOnAdapterProbe.java`

`````java
package com.senior.pocketbank.usecase.probe.adapterdep;

import com.senior.pocketbank.adapter.persistence.memory.MemoryStore;

/**
 * PROBE, never instantiated, test-only. Violates rule R2 ("usecase depends only on entity, usecase and java.."): a use case
 * that names a concrete persistence adapter instead of a gateway interface.
 */
@SuppressWarnings("unused")
public final class UsecaseDependsOnAdapterProbe {

    private MemoryStore store;
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/usecase/probe/springuse/UsecaseUsesSpringProbe.java`

`````java
package com.senior.pocketbank.usecase.probe.springuse;

import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * PROBE, never instantiated, test-only. Violates rule R6 ("no org.springframework, jakarta or java.sql in entity and
 * usecase") and R2: a use case that holds a Spring JDBC client.
 */
@SuppressWarnings("unused")
public final class UsecaseUsesSpringProbe {

    private JdbcClient jdbc;
}
`````

## `variants/clean/src/test/java/com/senior/pocketbank/usecase/probe/sqluse/UsecaseUsesJavaSqlProbe.java`

`````java
package com.senior.pocketbank.usecase.probe.sqluse;

import java.sql.Connection;

/**
 * PROBE, never instantiated, test-only. Violates rule R6 ("no org.springframework, jakarta or java.sql in entity and
 * usecase"). It passes R2 on purpose, because java.sql lives under java..: only R6 catches a JDBC type in the use-case ring.
 */
@SuppressWarnings("unused")
public final class UsecaseUsesJavaSqlProbe {

    private Connection connection;
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/VariantContractTest.java`

`````java
package com.senior.pocketbank;

import com.senior.pocketbank.contract.ContractSuite;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * Runs the shared black-box contract suite against the HEXAGONAL variant started on a random port with the memory
 * adapters and lab mode on (the same {@code SpringBootTest} configuration as every Spring test of this variant, so the
 * context is cached). The suite itself never starts Spring; it only talks HTTP to {@link #baseUrl()}. Needs no secret and
 * no database. GENERATED / NOT EXECUTED; the {@code LocalServerPort} import is UNVERIFIED for Boot 4 (check C-01).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "pocketbank.persistence=memory", "pocketbank.lab.enabled=true"})
class VariantContractTest extends ContractSuite {

    @LocalServerPort
    int port;

    @Override
    protected String baseUrl() {
        return "http://127.0.0.1:" + port;
    }

    @Override
    protected String expectedVariant() {
        return "hexagonal";
    }
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/in/web/TransferRequestParserPlainTest.java`

`````java
package com.senior.pocketbank.adapter.in.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.senior.pocketbank.application.port.in.TransferMoneyUseCase;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

/**
 * Plain JUnit test of the strict request reading and the media-type check of the web adapter (no Spring, no HTTP). Every
 * malformed shape of the contract table must end as 400 invalid_request; a wrong media type as 415. GENERATED /
 * NOT EXECUTED.
 */
class TransferRequestParserPlainTest {

    private final TransferRequestParser parser = new TransferRequestParser(StrictJsonMapper.create());

    private TransferMoneyUseCase.Command parse(String json) {
        return parser.parse(json.getBytes(StandardCharsets.UTF_8), "key-parser-0001");
    }

    private void assertInvalid(String label, String json) {
        ApiException e = assertThrows(ApiException.class, () -> parse(json), label);
        assertEquals(400, e.status(), label);
        assertEquals("invalid_request", e.code(), label);
    }

    private static String body(String from, String to, String amount) {
        return "{\"fromAccount\":" + from + ",\"toAccount\":" + to + ",\"amountMinor\":" + amount + "}";
    }

    @Test
    void aValidBodyBecomesACommand() {
        TransferMoneyUseCase.Command command = parse(body("\"ACC-A\"", "\"ACC-B\"", "10000"));
        assertEquals("key-parser-0001", command.idempotencyKey());
        assertEquals("ACC-A", command.fromAccount());
        assertEquals("ACC-B", command.toAccount());
        assertEquals(10_000L, command.amountMinor());
    }

    @Test
    void fieldOrderAndWhitespaceDoNotMatter() {
        TransferMoneyUseCase.Command command =
                parse("{ \"amountMinor\" : 10000, \"toAccount\":\"ACC-B\",\n \"fromAccount\":\"ACC-A\" }");
        assertEquals("ACC-A", command.fromAccount());
        assertEquals(10_000L, command.amountMinor());
    }

    @Test
    void aMissingKeyIsPassedThroughUnjudged() {
        TransferMoneyUseCase.Command command = parser.parse(
                body("\"ACC-A\"", "\"ACC-B\"", "5").getBytes(StandardCharsets.UTF_8), null);
        assertNull(command.idempotencyKey(), "the use case, not the parser, rejects a missing key");
    }

    @Test
    void amountsThatAreNotIntegersFittingALongAreRejected() {
        assertInvalid("string", body("\"ACC-A\"", "\"ACC-B\"", "\"10000\""));
        assertInvalid("fraction", body("\"ACC-A\"", "\"ACC-B\"", "100.5"));
        assertInvalid("exponent", body("\"ACC-A\"", "\"ACC-B\"", "1e3"));
        assertInvalid("20 digits", body("\"ACC-A\"", "\"ACC-B\"", "99999999999999999999"));
        assertInvalid("just beyond long", body("\"ACC-A\"", "\"ACC-B\"", "9223372036854775808"));
        assertInvalid("boolean", body("\"ACC-A\"", "\"ACC-B\"", "true"));
        assertInvalid("null", body("\"ACC-A\"", "\"ACC-B\"", "null"));
        assertInvalid("array", body("\"ACC-A\"", "\"ACC-B\"", "[10000]"));
    }

    @Test
    void longMinValueIsParsedSoThatTheDomainCanRejectItAsInvalidAmount() {
        assertEquals(Long.MIN_VALUE, parse(body("\"ACC-A\"", "\"ACC-B\"", "-9223372036854775808")).amountMinor());
    }

    @Test
    void wrongTypedAccountsAreRejected() {
        assertInvalid("numeric from", body("5", "\"ACC-B\"", "10000"));
        assertInvalid("null to", body("\"ACC-A\"", "null", "10000"));
        assertInvalid("object from", body("{}", "\"ACC-B\"", "10000"));
    }

    @Test
    void unknownPropertiesAreRejected() {
        assertInvalid("extra", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,\"note\":\"hi\"}");
        assertInvalid("misspelled", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":1,\"amount\":1}");
    }

    @Test
    void missingPropertiesAreRejected() {
        assertInvalid("no from", "{\"toAccount\":\"ACC-B\",\"amountMinor\":10000}");
        assertInvalid("no to", "{\"fromAccount\":\"ACC-A\",\"amountMinor\":10000}");
        assertInvalid("no amount", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\"}");
        assertInvalid("empty object", "{}");
    }

    @Test
    void duplicatePropertiesAreRejected() {
        assertInvalid("duplicate from",
                "{\"fromAccount\":\"ACC-A\",\"fromAccount\":\"ACC-B\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000}");
        assertInvalid("duplicate amount",
                "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,\"amountMinor\":10000}");
    }

    @Test
    void trailingTokensAreRejected() {
        String valid = body("\"ACC-A\"", "\"ACC-B\"", "10000");
        assertInvalid("second object", valid + " {}");
        assertInvalid("garbage", valid + " x");
        assertInvalid("written twice", valid + valid);
    }

    @Test
    void malformedJsonIsRejected() {
        assertInvalid("truncated", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000");
        assertInvalid("unquoted names", "{fromAccount:\"ACC-A\"}");
        assertInvalid("not json", "not json");
        assertInvalid("trailing comma", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,}");
    }

    @Test
    void emptyAndNonObjectBodiesAreRejected() {
        assertInvalid("empty", "");
        assertInvalid("blank", "   ");
        assertInvalid("array", "[]");
        assertInvalid("number", "12");
        assertInvalid("null", "null");
        assertInvalid("string", "\"text\"");
    }

    @Test
    void invalidUtf8IsRejected() {
        byte[] bad = {'{', (byte) 0xC3, (byte) 0x28, '}'};
        ApiException e = assertThrows(ApiException.class, () -> parser.parse(bad, "key-parser-0001"));
        assertEquals("invalid_request", e.code());
    }

    @Test
    void jsonMediaTypesAreAccepted() {
        TransferRequestParser.requireJsonContentType("application/json");
        TransferRequestParser.requireJsonContentType("application/json; charset=UTF-8");
        TransferRequestParser.requireJsonContentType("Application/JSON;charset=utf-8");
        TransferRequestParser.requireJsonContentType("application/json; charset=\"utf-8\"");
    }

    @Test
    void otherMediaTypesAndCharsetsAreRefusedWith415() {
        for (String bad : new String[] {null, "text/plain", "application/xml", "application/json; charset=ISO-8859-1",
                "application/jsonx", "", "multipart/form-data"}) {
            ApiException e = assertThrows(ApiException.class, () -> TransferRequestParser.requireJsonContentType(bad),
                    "content type " + bad);
            assertEquals(415, e.status());
            assertEquals("unsupported_media_type", e.code());
        }
    }
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/in/web/probe/WebUsesBootstrap.java`

`````java
package com.senior.pocketbank.adapter.in.web.probe;

import com.senior.pocketbank.bootstrap.TransactionExecutor;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R9 "nothing outside bootstrap depends on
 * bootstrap" (and R4): a driving adapter that opens a transaction itself through the composition root's executor.
 */
final class WebUsesBootstrap {

    @SuppressWarnings("unused")
    private TransactionExecutor executor;
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/in/web/probe/WebUsesOutputPort.java`

`````java
package com.senior.pocketbank.adapter.in.web.probe;

import com.senior.pocketbank.application.port.out.LoadAccountsPort;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R4 "adapter.in depends on
 * application.port.in only": a driving adapter that talks to an output port, bypassing the use case.
 */
final class WebUsesOutputPort {

    @SuppressWarnings("unused")
    private LoadAccountsPort accounts;
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/in/web/probe/WebUsesPersistenceAdapter.java`

`````java
package com.senior.pocketbank.adapter.in.web.probe;

import com.senior.pocketbank.adapter.out.persistence.jdbc.JdbcAccountAdapter;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R4 "adapter.in depends on
 * application.port.in only": a driving adapter that reaches a driven adapter directly (the classic layered shortcut).
 */
final class WebUsesPersistenceAdapter {

    @SuppressWarnings("unused")
    private JdbcAccountAdapter repository;
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/in/web/probe/WebUsesService.java`

`````java
package com.senior.pocketbank.adapter.in.web.probe;

import com.senior.pocketbank.application.service.TransferMoneyService;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R4 "adapter.in depends on
 * application.port.in only": a driving adapter that holds the concrete application service instead of the input port.
 */
final class WebUsesService {

    @SuppressWarnings("unused")
    private TransferMoneyService service;
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/out/fault/FaultAdapterPlainTest.java`

`````java
package com.senior.pocketbank.adapter.out.fault;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.senior.pocketbank.application.port.out.FailurePoint;
import com.senior.pocketbank.domain.InjectedFailureException;

import org.junit.jupiter.api.Test;

/** Plain JUnit test of the lab fault adapter (a driven adapter that needs no framework). GENERATED / NOT EXECUTED. */
class FaultAdapterPlainTest {

    @Test
    void aFreshAdapterNeverThrows() {
        LabFaultAdapter adapter = new LabFaultAdapter();
        assertEquals(FailurePoint.NONE, adapter.armed());
        adapter.reach(FailurePoint.AFTER_DEBIT);
        adapter.reach(FailurePoint.AFTER_CREDIT);
        adapter.reach(FailurePoint.NONE);
    }

    @Test
    void onlyTheArmedPointThrows() {
        LabFaultAdapter adapter = new LabFaultAdapter();
        adapter.arm(FailurePoint.AFTER_DEBIT);
        adapter.reach(FailurePoint.AFTER_CREDIT);
        InjectedFailureException e = assertThrows(InjectedFailureException.class, () -> adapter.reach(FailurePoint.AFTER_DEBIT));
        assertEquals("injected failure at AFTER_DEBIT", e.getMessage());
        adapter.arm(FailurePoint.AFTER_CREDIT);
        adapter.reach(FailurePoint.AFTER_DEBIT);
        assertThrows(InjectedFailureException.class, () -> adapter.reach(FailurePoint.AFTER_CREDIT));
    }

    @Test
    void armingNoneDisarms() {
        LabFaultAdapter adapter = new LabFaultAdapter();
        adapter.arm(FailurePoint.AFTER_CREDIT);
        adapter.arm(FailurePoint.NONE);
        adapter.reach(FailurePoint.AFTER_CREDIT);
        assertEquals(FailurePoint.NONE, adapter.armed());
    }

    @Test
    void theArmedPointStaysUntilItIsChanged() {
        LabFaultAdapter adapter = new LabFaultAdapter();
        adapter.arm(FailurePoint.AFTER_DEBIT);
        assertThrows(InjectedFailureException.class, () -> adapter.reach(FailurePoint.AFTER_DEBIT));
        assertThrows(InjectedFailureException.class, () -> adapter.reach(FailurePoint.AFTER_DEBIT));
    }
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/out/fault/probe/FaultUsesBootstrap.java`

`````java
package com.senior.pocketbank.adapter.out.fault.probe;

import com.senior.pocketbank.bootstrap.UseCaseConfig;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R9 "nothing outside bootstrap depends on
 * bootstrap" (and R7): an adapter that depends on the composition root.
 */
final class FaultUsesBootstrap {

    @SuppressWarnings("unused")
    private UseCaseConfig config;
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/out/fault/probe/FaultUsesPersistence.java`

`````java
package com.senior.pocketbank.adapter.out.fault.probe;

import com.senior.pocketbank.adapter.out.persistence.memory.MemoryStore;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R7 "adapter.out.fault depends on no
 * persistence adapter, no driving adapter and not on bootstrap": the fault adapter that reads the memory store.
 */
final class FaultUsesPersistence {

    @SuppressWarnings("unused")
    private MemoryStore store;
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/out/persistence/jdbc/JdbcAdapterTest.java`

`````java
package com.senior.pocketbank.adapter.out.persistence.jdbc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.pocketbank.adapter.out.fault.LabFaultAdapter;
import com.senior.pocketbank.application.port.in.AuditUseCase;
import com.senior.pocketbank.application.port.in.QueryAccountsUseCase;
import com.senior.pocketbank.application.port.in.TransferMoneyUseCase;
import com.senior.pocketbank.application.port.in.TransferMoneyUseCase.Command;
import com.senior.pocketbank.application.port.out.FailurePoint;
import com.senior.pocketbank.application.port.out.IdempotencyRaceException;
import com.senior.pocketbank.application.service.AuditService;
import com.senior.pocketbank.application.service.QueryAccountsService;
import com.senior.pocketbank.application.service.TransferMoneyService;
import com.senior.pocketbank.bootstrap.SpringTransactionExecutor;
import com.senior.pocketbank.bootstrap.TransactionalAuditUseCase;
import com.senior.pocketbank.bootstrap.TransactionalTransferUseCase;
import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.DomainException;
import com.senior.pocketbank.domain.InjectedFailureException;
import com.senior.pocketbank.domain.Transfer;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import javax.sql.DataSource;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * Adapter test of the JDBC persistence adapters against a REAL PostgreSQL, wired like the composition root wires them
 * (the real services, the real {@code SpringTransactionExecutor}, both decorators). It is SKIPPED unless the environment
 * variable {@code PB_DB_PASSWORD} is set (the password is read from the environment only and never written anywhere) AND
 * the database on 127.0.0.1:20605 answers. It works on the schema {@code pb_hexagonal} and RESETS it: do not run it while
 * a hexagonal instance is in use against the same schema. GENERATED / NOT EXECUTED.
 */
@EnabledIfEnvironmentVariable(named = "PB_DB_PASSWORD", matches = ".+")
class JdbcAdapterTest {

    private static final String URL = "jdbc:postgresql://127.0.0.1:20605/pocketbank?currentSchema=pb_hexagonal";
    private static final String USER = "pocketbank_app";

    private static DataSource dataSource;

    private JdbcAccountAdapter accountAdapter;
    private JdbcTransferStoreAdapter transferAdapter;
    private JdbcLedgerAdapter ledgerAdapter;
    private JdbcFixtureAdapter fixtureAdapter;
    private SpringTransactionExecutor executor;
    private LabFaultAdapter faults;
    private TransferMoneyUseCase transfers;
    private QueryAccountsUseCase accounts;
    private AuditUseCase audit;

    @BeforeAll
    static void connectOrSkip() {
        DriverManagerDataSource ds = new DriverManagerDataSource(URL, USER, System.getenv("PB_DB_PASSWORD"));
        boolean answers;
        try (Connection connection = ds.getConnection()) {
            answers = connection.isValid(3);
        } catch (SQLException e) {
            answers = false;
        }
        Assumptions.assumeTrue(answers, "no PostgreSQL answers on 127.0.0.1:20605 with the configured password");
        dataSource = ds;
    }

    @BeforeEach
    void setUp() {
        JdbcClient jdbc = JdbcClient.create(dataSource);
        accountAdapter = new JdbcAccountAdapter(jdbc);
        transferAdapter = new JdbcTransferStoreAdapter(jdbc);
        ledgerAdapter = new JdbcLedgerAdapter(jdbc);
        fixtureAdapter = new JdbcFixtureAdapter(jdbc);
        new SchemaInitializer(jdbc, fixtureAdapter).initialize();
        executor = new SpringTransactionExecutor(new DataSourceTransactionManager(dataSource));
        faults = new LabFaultAdapter();
        transfers = new TransactionalTransferUseCase(new TransferMoneyService(accountAdapter, accountAdapter,
                transferAdapter, ledgerAdapter, faults, Clock.systemUTC()), executor);
        accounts = new QueryAccountsService(accountAdapter, ledgerAdapter);
        audit = new TransactionalAuditUseCase(new AuditService(accountAdapter, transferAdapter, ledgerAdapter), executor);
        executor.inTransaction(() -> {
            fixtureAdapter.resetToFixture();
            return Boolean.TRUE;
        });
    }

    private TransferMoneyUseCase.Result move(String key, String from, String to, long amount) {
        return transfers.transfer(new Command(key, from, to, amount));
    }

    private long balance(String id) {
        return accounts.getAccount(id).balanceMinor();
    }

    private void assertUntouched(String context) {
        assertEquals(100_000L, balance("ACC-A"), context + ": ACC-A");
        assertEquals(100_000L, balance("ACC-B"), context + ": ACC-B");
        assertEquals(0L, transferAdapter.countTransfers(), context + ": transfers");
        assertEquals(0L, ledgerAdapter.countEntries(), context + ": ledger");
        assertTrue(audit.summary().balanced(), context + ": audit");
    }

    @Test
    void initializingTwiceKeepsTheSchemaAndTheFixture() {
        JdbcClient jdbc = JdbcClient.create(dataSource);
        new SchemaInitializer(jdbc, fixtureAdapter).initialize();
        assertEquals(2, accounts.listAccounts().size());
        assertEquals("ACC-A", accounts.listAccounts().get(0).id());
        assertUntouched("after a second initialisation");
    }

    @Test
    void theStandardTransferMovesTheMoneyAndTheAuditIsBalanced() {
        TransferMoneyUseCase.Result result = move("key-jdbc-0001", "ACC-A", "ACC-B", 10_000);
        assertEquals("TRF-000001", result.transfer().transferId());
        assertEquals(90_000L, balance("ACC-A"));
        assertEquals(110_000L, balance("ACC-B"));
        AuditUseCase.Summary summary = audit.summary();
        assertTrue(summary.balanced());
        assertEquals(1L, summary.transfers());
        assertEquals(2L, summary.ledgerEntries());
        assertEquals(2, accounts.getLedger("ACC-A").entries().size() + accounts.getLedger("ACC-B").entries().size());
    }

    @Test
    void aFailureAfterTheDebitIsRolledBackByTheRealTransaction() {
        faults.arm(FailurePoint.AFTER_DEBIT);
        assertThrows(InjectedFailureException.class, () -> move("key-jdbc-0002", "ACC-A", "ACC-B", 10_000));
        assertUntouched("after AFTER_DEBIT");
        assertTrue(transferAdapter.findByIdempotencyKey("key-jdbc-0002").isEmpty());
    }

    @Test
    void aFailureAfterTheCreditIsRolledBackEvenWithTheLedgerWritten() {
        faults.arm(FailurePoint.AFTER_CREDIT);
        assertThrows(InjectedFailureException.class, () -> move("key-jdbc-0003", "ACC-A", "ACC-B", 10_000));
        assertUntouched("after AFTER_CREDIT");
        faults.arm(FailurePoint.NONE);
        assertFalse(move("key-jdbc-0003", "ACC-A", "ACC-B", 10_000).replayed(), "the retry is a first execution");
        assertEquals(90_000L, balance("ACC-A"));
    }

    @Test
    void aReplayReturnsTheStoredTransferAndAReuseIsRefused() {
        TransferMoneyUseCase.Result first = move("key-jdbc-0004", "ACC-A", "ACC-B", 10_000);
        TransferMoneyUseCase.Result replay = move("key-jdbc-0004", "ACC-A", "ACC-B", 10_000);
        assertTrue(replay.replayed());
        assertEquals(first.transfer(), replay.transfer());
        assertThrows(DomainException.IdempotencyKeyReused.class, () -> move("key-jdbc-0004", "ACC-A", "ACC-B", 5_000));
        assertEquals(90_000L, balance("ACC-A"));
        assertEquals(1L, transferAdapter.countTransfers());
    }

    @Test
    void insufficientFundsStoresNothing() {
        assertThrows(DomainException.InsufficientFunds.class, () -> move("key-jdbc-0005", "ACC-A", "ACC-B", 100_001));
        assertUntouched("after insufficient funds");
        assertEquals(200_000L, move("key-jdbc-0006", "ACC-A", "ACC-B", 100_000).transfer().toBalanceMinor(),
                "a transfer of exactly the balance succeeds");
    }

    @Test
    void thePairIsLockedAndReturnedInAscendingIdOrderWhateverTheArgumentOrder() {
        Map<String, Account> forward = executor.inTransaction(() -> accountAdapter.loadPairForUpdate("ACC-A", "ACC-B"));
        Map<String, Account> backward = executor.inTransaction(() -> accountAdapter.loadPairForUpdate("ACC-B", "ACC-A"));
        assertEquals(List.of("ACC-A", "ACC-B"), new ArrayList<>(forward.keySet()));
        assertEquals(List.of("ACC-A", "ACC-B"), new ArrayList<>(backward.keySet()));
    }

    @Test
    void aUniqueViolationOnTheKeyBecomesAnIdempotencyRaceAndNothingIsKept() {
        Instant now = Instant.parse("2026-03-01T10:15:30Z");
        Transfer first = new Transfer("TRF-000001", "key-jdbc-race1", "h1", "ACC-A", "ACC-B", 1L, 99_999L, 100_001L, now);
        Transfer second = new Transfer("TRF-000002", "key-jdbc-race1", "h1", "ACC-A", "ACC-B", 1L, 99_999L, 100_001L, now);
        assertThrows(IdempotencyRaceException.class, () -> executor.inTransaction(() -> {
            transferAdapter.saveTransfer(first);
            transferAdapter.saveTransfer(second);
            return Boolean.TRUE;
        }));
        assertEquals(0L, transferAdapter.countTransfers(), "the whole transaction rolled back");
    }

    @Test
    void theDatabaseItselfRefusesANegativeBalance() {
        JdbcClient jdbc = JdbcClient.create(dataSource);
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbc.sql("UPDATE accounts SET balance_minor = -1 WHERE id = 'ACC-A'").update());
        assertEquals(100_000L, balance("ACC-A"));
    }

    @Test
    void theResetRestoresTheFixtureAndRestartsTheSequence() {
        move("key-jdbc-0007", "ACC-A", "ACC-B", 10_000);
        move("key-jdbc-0008", "ACC-A", "ACC-B", 10_000);
        executor.inTransaction(() -> {
            fixtureAdapter.resetToFixture();
            return Boolean.TRUE;
        });
        assertUntouched("after reset");
        assertEquals("TRF-000001", move("key-jdbc-0007", "ACC-A", "ACC-B", 10_000).transfer().transferId());
    }

    @Test
    @Timeout(90)
    void twentyParallelOppositeTransfersLoseNoMoneyAndNeverDeadlock() throws Exception {
        int tasks = 20;
        ExecutorService pool = Executors.newFixedThreadPool(tasks);
        CountDownLatch ready = new CountDownLatch(tasks);
        CountDownLatch go = new CountDownLatch(1);
        try {
            List<Future<TransferMoneyUseCase.Result>> futures = new ArrayList<>();
            for (int i = 0; i < tasks; i++) {
                boolean forward = i < tasks / 2;
                String key = String.format("par-%s-%02d", forward ? "ab" : "ba", i);
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    return forward ? move(key, "ACC-A", "ACC-B", 1_000) : move(key, "ACC-B", "ACC-A", 1_000);
                }));
            }
            assertTrue(ready.await(20, TimeUnit.SECONDS));
            go.countDown();
            for (Future<TransferMoneyUseCase.Result> future : futures) {
                assertFalse(future.get(60, TimeUnit.SECONDS).replayed());
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(100_000L, balance("ACC-A"));
        assertEquals(100_000L, balance("ACC-B"));
        AuditUseCase.Summary summary = audit.summary();
        assertTrue(summary.balanced());
        assertEquals(20L, summary.transfers());
    }

    @Test
    @Timeout(90)
    void parallelRequestsWithTheSameKeyCreateExactlyOneTransferAndTheLosersReplay() throws Exception {
        int tasks = 8;
        ExecutorService pool = Executors.newFixedThreadPool(tasks);
        CountDownLatch ready = new CountDownLatch(tasks);
        CountDownLatch go = new CountDownLatch(1);
        try {
            List<Future<TransferMoneyUseCase.Result>> futures = new ArrayList<>();
            for (int i = 0; i < tasks; i++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    return move("key-jdbc-same1", "ACC-A", "ACC-B", 10_000);
                }));
            }
            assertTrue(ready.await(20, TimeUnit.SECONDS));
            go.countDown();
            int replays = 0;
            for (Future<TransferMoneyUseCase.Result> future : futures) {
                if (future.get(60, TimeUnit.SECONDS).replayed()) {
                    replays++;
                }
            }
            assertEquals(tasks - 1, replays, "one execution; the unique-key losers were answered as replays, never as errors");
        } finally {
            pool.shutdownNow();
        }
        assertEquals(90_000L, balance("ACC-A"));
        assertEquals(1L, transferAdapter.countTransfers());
        assertEquals(2L, ledgerAdapter.countEntries());
    }
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/out/persistence/jdbc/SchemaStatementsPlainTest.java`

`````java
package com.senior.pocketbank.adapter.out.persistence.jdbc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Plain JUnit test (no database, no Spring) of how the schema script is cut into statements and of the shipped
 * {@code db/schema.sql}. Needs no secret and no connection. GENERATED / NOT EXECUTED.
 */
class SchemaStatementsPlainTest {

    private static String shippedSchema() throws IOException {
        try (InputStream in = SchemaStatementsPlainTest.class.getResourceAsStream("/db/schema.sql")) {
            assertNotNull(in, "db/schema.sql must be on the classpath");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void commentLinesAreDroppedAndStatementsAreCutAtSemicolons() {
        List<String> statements = SchemaInitializer.splitStatements(
                "-- a comment; with a semicolon\nCREATE TABLE a (x int);\n\n-- another\nCREATE TABLE b (y int);\n");
        assertEquals(List.of("CREATE TABLE a (x int)", "CREATE TABLE b (y int)"), statements);
    }

    @Test
    void emptyPartsAreIgnored() {
        assertTrue(SchemaInitializer.splitStatements("  \n-- only a comment\n ;; \n").isEmpty());
    }

    @Test
    void theShippedSchemaHasFourIdempotentStatements() throws IOException {
        List<String> statements = SchemaInitializer.splitStatements(shippedSchema());
        assertEquals(4, statements.size(), "three tables and one sequence: " + statements);
        for (String statement : statements) {
            assertTrue(statement.contains("IF NOT EXISTS"), "every statement must be idempotent: " + statement);
        }
        assertTrue(statements.get(0).startsWith("CREATE TABLE IF NOT EXISTS accounts"));
        assertTrue(statements.get(1).startsWith("CREATE TABLE IF NOT EXISTS transfers"));
        assertTrue(statements.get(2).startsWith("CREATE TABLE IF NOT EXISTS ledger_entries"));
        assertTrue(statements.get(3).startsWith("CREATE SEQUENCE IF NOT EXISTS transfer_seq"));
    }

    @Test
    void theShippedSchemaKeepsTheContractColumnsAndConstraints() throws IOException {
        String schema = shippedSchema();
        for (String fragment : new String[] {"balance_minor bigint", "opening_minor bigint", "idempotency_key    text        NOT NULL UNIQUE",
                "request_hash", "from_balance_minor", "to_balance_minor", "UNIQUE (transfer_id, direction)",
                "balance_after_minor", "created_at         timestamptz"}) {
            assertTrue(schema.contains(fragment) || schema.replaceAll("\\s+", " ").contains(fragment.replaceAll("\\s+", " ")),
                    "missing in schema.sql: " + fragment);
        }
        assertFalse(schema.contains("double"), "money must never be a floating point column");
        assertFalse(schema.contains("$$"), "the splitter does not understand dollar quoting");
    }
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/out/persistence/jdbc/probe/JdbcUsesMemory.java`

`````java
package com.senior.pocketbank.adapter.out.persistence.jdbc.probe;

import com.senior.pocketbank.adapter.out.persistence.memory.MemoryStore;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R6a "persistence.jdbc does not depend on
 * persistence.memory": a JDBC adapter that borrows the memory store (two interchangeable technologies coupled).
 */
final class JdbcUsesMemory {

    @SuppressWarnings("unused")
    private MemoryStore store;
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/out/persistence/jdbc/probe/JdbcUsesService.java`

`````java
package com.senior.pocketbank.adapter.out.persistence.jdbc.probe;

import com.senior.pocketbank.application.service.AuditService;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R5 "adapter.out depends on
 * application.port.out, domain, java.. and the Spring JDBC libraries only": a driven adapter that calls an application
 * service (the arrow of the hexagon pointing the wrong way).
 */
final class JdbcUsesService {

    @SuppressWarnings("unused")
    private AuditService audit;
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/out/persistence/memory/MemoryAdapterTest.java`

`````java
package com.senior.pocketbank.adapter.out.persistence.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.pocketbank.adapter.out.fault.LabFaultAdapter;
import com.senior.pocketbank.application.port.in.AuditUseCase;
import com.senior.pocketbank.application.port.in.QueryAccountsUseCase;
import com.senior.pocketbank.application.port.in.QueryTransferUseCase;
import com.senior.pocketbank.application.port.in.TransferMoneyUseCase;
import com.senior.pocketbank.application.port.in.TransferMoneyUseCase.Command;
import com.senior.pocketbank.application.port.out.FailurePoint;
import com.senior.pocketbank.application.service.AuditService;
import com.senior.pocketbank.application.service.QueryAccountsService;
import com.senior.pocketbank.application.service.QueryTransferService;
import com.senior.pocketbank.application.service.TransferMoneyService;
import com.senior.pocketbank.bootstrap.MemoryTransactionExecutor;
import com.senior.pocketbank.bootstrap.TransactionalAuditUseCase;
import com.senior.pocketbank.bootstrap.TransactionalTransferUseCase;
import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.DomainException;
import com.senior.pocketbank.domain.InjectedFailureException;
import com.senior.pocketbank.domain.LedgerEntry;
import com.senior.pocketbank.domain.Transfer;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Adapter test of the MEMORY persistence adapters wired exactly as the composition root wires them: the shared
 * {@link MemoryStore}, the {@code MemoryTransactionExecutor}, the real application services and the two decorators. No
 * Spring, no database, no secret. It covers the snapshot rollback (including the id sequence), the ordering contracts
 * (accounts by id, pair in ascending id order, ledger oldest first), the refusal of writes outside a unit of work, and the
 * concurrency contract (no lost money, no deadlock, one transfer per key). GENERATED / NOT EXECUTED.
 */
class MemoryAdapterTest {

    private MemoryStore store;
    private LabFaultAdapter faults;
    private MemoryAccountAdapter accountAdapter;
    private MemoryTransferStoreAdapter transferAdapter;
    private MemoryLedgerAdapter ledgerAdapter;
    private MemoryTransactionExecutor executor;
    private MemoryFixtureAdapter fixture;
    private TransferMoneyUseCase transfers;
    private QueryAccountsUseCase accounts;
    private QueryTransferUseCase queryTransfer;
    private AuditUseCase audit;

    @BeforeEach
    void setUp() {
        store = new MemoryStore();
        faults = new LabFaultAdapter();
        accountAdapter = new MemoryAccountAdapter(store);
        transferAdapter = new MemoryTransferStoreAdapter(store);
        ledgerAdapter = new MemoryLedgerAdapter(store);
        fixture = new MemoryFixtureAdapter(store);
        executor = new MemoryTransactionExecutor(store);
        transfers = new TransactionalTransferUseCase(new TransferMoneyService(accountAdapter, accountAdapter,
                transferAdapter, ledgerAdapter, faults, Clock.systemUTC()), executor);
        accounts = new QueryAccountsService(accountAdapter, ledgerAdapter);
        queryTransfer = new QueryTransferService(transferAdapter);
        audit = new TransactionalAuditUseCase(new AuditService(accountAdapter, transferAdapter, ledgerAdapter), executor);
    }

    private TransferMoneyUseCase.Result move(String key, String from, String to, long amount) {
        return transfers.transfer(new Command(key, from, to, amount));
    }

    private long balance(String id) {
        return accounts.getAccount(id).balanceMinor();
    }

    private void assertUntouched(String context) {
        assertEquals(100_000L, balance("ACC-A"), context + ": ACC-A");
        assertEquals(100_000L, balance("ACC-B"), context + ": ACC-B");
        assertEquals(0L, transferAdapter.countTransfers(), context + ": transfers");
        assertEquals(0L, ledgerAdapter.countEntries(), context + ": ledger");
        assertTrue(audit.summary().balanced(), context + ": audit");
    }

    // ------------------------------------------------------------------------------------------ fixture and order

    @Test
    void theStoreStartsWithTheFixture() {
        assertEquals(2, accounts.listAccounts().size());
        assertUntouched("fresh store");
    }

    @Test
    void accountsAreListedInAscendingIdOrder() {
        List<QueryAccountsUseCase.AccountView> list = accounts.listAccounts();
        assertEquals("ACC-A", list.get(0).id());
        assertEquals("ACC-B", list.get(1).id());
    }

    @Test
    void thePairIsReturnedInAscendingIdOrderWhateverTheArgumentOrder() {
        Map<String, Account> forward = store.atomically(() -> accountAdapter.loadPairForUpdate("ACC-A", "ACC-B"));
        Map<String, Account> backward = store.atomically(() -> accountAdapter.loadPairForUpdate("ACC-B", "ACC-A"));
        assertEquals(List.of("ACC-A", "ACC-B"), new ArrayList<>(forward.keySet()));
        assertEquals(List.of("ACC-A", "ACC-B"), new ArrayList<>(backward.keySet()));
    }

    @Test
    void aMissingAccountIsLeftOutOfThePair() {
        Map<String, Account> pair = store.atomically(() -> accountAdapter.loadPairForUpdate("ACC-Z", "ACC-A"));
        assertEquals(List.of("ACC-A"), new ArrayList<>(pair.keySet()));
    }

    @Test
    void theLedgerIsReadOldestFirstAndPerAccount() {
        move("key-ledger-001", "ACC-A", "ACC-B", 10_000);
        move("key-ledger-002", "ACC-B", "ACC-A", 2_500);
        List<LedgerEntry> forA = ledgerAdapter.findByAccount("ACC-A");
        assertEquals(2, forA.size());
        assertEquals("TRF-000001", forA.get(0).transferId());
        assertEquals(LedgerEntry.Direction.DEBIT, forA.get(0).direction());
        assertEquals("TRF-000002", forA.get(1).transferId());
        assertEquals(LedgerEntry.Direction.CREDIT, forA.get(1).direction());
        assertEquals(4L, ledgerAdapter.countEntries());
    }

    // ---------------------------------------------------------------------------------------------- rollback

    @Test
    void aFailureAfterTheDebitRollsBackBalancesTransferLedgerAndKey() {
        faults.arm(FailurePoint.AFTER_DEBIT);
        assertThrows(InjectedFailureException.class, () -> move("key-rollback-01", "ACC-A", "ACC-B", 10_000));
        assertUntouched("after AFTER_DEBIT");
        assertTrue(transferAdapter.findByIdempotencyKey("key-rollback-01").isEmpty(), "the key was rolled back too");
    }

    @Test
    void aFailureAfterTheCreditRollsBackEvenWithBothLedgerLinesWritten() {
        faults.arm(FailurePoint.AFTER_CREDIT);
        assertThrows(InjectedFailureException.class, () -> move("key-rollback-02", "ACC-A", "ACC-B", 10_000));
        assertUntouched("after AFTER_CREDIT");
        assertTrue(transferAdapter.findTransfer("TRF-000001").isEmpty());
    }

    @Test
    void theSequenceIsPartOfTheSnapshotSoTheNextIdIsTheOneNeverUsed() {
        faults.arm(FailurePoint.AFTER_CREDIT);
        assertThrows(InjectedFailureException.class, () -> move("key-sequence-01", "ACC-A", "ACC-B", 100));
        faults.arm(FailurePoint.NONE);
        TransferMoneyUseCase.Result result = move("key-sequence-01", "ACC-A", "ACC-B", 100);
        assertFalse(result.replayed(), "the failed attempt stored no key");
        assertEquals("TRF-000001", result.transfer().transferId());
    }

    @Test
    void aRetryWithTheSameKeyAfterTheFailureSucceeds() {
        faults.arm(FailurePoint.AFTER_DEBIT);
        assertThrows(InjectedFailureException.class, () -> move("key-retry-0001", "ACC-A", "ACC-B", 10_000));
        faults.arm(FailurePoint.NONE);
        move("key-retry-0001", "ACC-A", "ACC-B", 10_000);
        assertEquals(90_000L, balance("ACC-A"));
        assertEquals(110_000L, balance("ACC-B"));
        assertTrue(audit.summary().balanced());
    }

    @Test
    void anyExceptionInsideAUnitOfWorkRestoresTheSnapshot() {
        assertThrows(IllegalArgumentException.class, () -> store.atomically(() -> {
            accountAdapter.saveAccount(new Account("ACC-A", "Asha Rao", 1L, 100_000L));
            ledgerAdapter.append(LedgerEntry.debit("TRF-000009", new Account("ACC-A", "Asha Rao", 1L, 100_000L), 99_999L));
            transferAdapter.nextTransferId();
            throw new IllegalArgumentException("any failure");
        }));
        assertUntouched("after a generic failure");
        String next = store.atomically(transferAdapter::nextTransferId);
        assertEquals("TRF-000001", next, "the sequence was restored too");
    }

    @Test
    void aSuccessfulUnitOfWorkIsKept() {
        store.atomically(() -> {
            accountAdapter.saveAccount(new Account("ACC-A", "Asha Rao", 5L, 100_000L));
            return Boolean.TRUE;
        });
        assertEquals(5L, balance("ACC-A"));
    }

    @Test
    void aValidationFailureStoresNothing() {
        assertThrows(DomainException.InsufficientFunds.class, () -> move("key-funds-00001", "ACC-A", "ACC-B", 100_001));
        assertThrows(DomainException.InvalidAmount.class, () -> move("key-amount-0001", "ACC-A", "ACC-B", 0));
        assertUntouched("after rejected requests");
        assertEquals("TRF-000001", move("key-funds-00001", "ACC-A", "ACC-B", 100).transfer().transferId());
    }

    // --------------------------------------------------------------------------------- unit-of-work discipline

    @Test
    void writesOutsideAUnitOfWorkAreRefused() {
        Account account = new Account("ACC-A", "Asha Rao", 1L, 100_000L);
        assertThrows(IllegalStateException.class, () -> accountAdapter.saveAccount(account));
        assertThrows(IllegalStateException.class, () -> ledgerAdapter.append(LedgerEntry.debit("TRF-000001", account, 1L)));
        assertThrows(IllegalStateException.class, () -> transferAdapter.nextTransferId());
        assertThrows(IllegalStateException.class, () -> accountAdapter.loadPairForUpdate("ACC-A", "ACC-B"));
        assertThrows(IllegalStateException.class, () -> fixture.resetToFixture());
        assertUntouched("after refused writes");
    }

    @Test
    void nestedUnitsOfWorkAreRefused() {
        assertThrows(IllegalStateException.class, () -> store.atomically(() -> store.atomically(() -> 1)));
        // the lock is released again: a new unit of work works
        assertEquals(7, (int) store.atomically(() -> 7));
    }

    @Test
    void theResetRestoresTheFixtureAndRestartsTheSequence() {
        move("key-reset-00001", "ACC-A", "ACC-B", 10_000);
        move("key-reset-00002", "ACC-A", "ACC-B", 10_000);
        executor.inTransaction(() -> {
            fixture.resetToFixture();
            return Boolean.TRUE;
        });
        assertUntouched("after reset");
        assertEquals("TRF-000001", move("key-reset-00001", "ACC-A", "ACC-B", 10_000).transfer().transferId());
    }

    @Test
    void aTransferCanBeReadBackWithItsStoredFields() {
        TransferMoneyUseCase.Result created = move("key-readback-01", "ACC-A", "ACC-B", 10_000);
        assertEquals(created.transfer(), queryTransfer.getTransfer("TRF-000001"));
        Transfer stored = transferAdapter.findByIdempotencyKey("key-readback-01").orElseThrow();
        assertEquals("TRF-000001", stored.id());
        assertEquals(64, stored.requestHash().length());
    }

    // ------------------------------------------------------------------------------------------ concurrency

    @Test
    @Timeout(60)
    void twentyParallelOppositeTransfersLoseNoMoneyAndNeverDeadlock() throws Exception {
        int tasks = 20;
        ExecutorService pool = Executors.newFixedThreadPool(tasks);
        CountDownLatch ready = new CountDownLatch(tasks);
        CountDownLatch go = new CountDownLatch(1);
        try {
            List<Future<TransferMoneyUseCase.Result>> futures = new ArrayList<>();
            for (int i = 0; i < tasks; i++) {
                boolean forward = i < tasks / 2;
                String key = String.format("par-%s-%02d", forward ? "ab" : "ba", i);
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    return forward ? move(key, "ACC-A", "ACC-B", 1_000) : move(key, "ACC-B", "ACC-A", 1_000);
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            go.countDown();
            for (Future<TransferMoneyUseCase.Result> future : futures) {
                assertFalse(future.get(30, TimeUnit.SECONDS).replayed());
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(100_000L, balance("ACC-A"));
        assertEquals(100_000L, balance("ACC-B"));
        AuditUseCase.Summary summary = audit.summary();
        assertTrue(summary.balanced());
        assertEquals(20L, summary.transfers());
        assertEquals(40L, summary.ledgerEntries());
    }

    @Test
    @Timeout(60)
    void parallelRequestsWithTheSameKeyCreateExactlyOneTransfer() throws Exception {
        int tasks = 12;
        ExecutorService pool = Executors.newFixedThreadPool(tasks);
        CountDownLatch ready = new CountDownLatch(tasks);
        CountDownLatch go = new CountDownLatch(1);
        try {
            List<Future<TransferMoneyUseCase.Result>> futures = new ArrayList<>();
            for (int i = 0; i < tasks; i++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    return move("key-same-0001", "ACC-A", "ACC-B", 10_000);
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            go.countDown();
            int replays = 0;
            for (Future<TransferMoneyUseCase.Result> future : futures) {
                if (future.get(30, TimeUnit.SECONDS).replayed()) {
                    replays++;
                }
            }
            assertEquals(tasks - 1, replays, "one execution and the others replays");
        } finally {
            pool.shutdownNow();
        }
        assertEquals(90_000L, balance("ACC-A"));
        assertEquals(1L, transferAdapter.countTransfers());
        assertEquals(2L, ledgerAdapter.countEntries());
    }

    @Test
    @Timeout(60)
    void theAuditSeesOnlyStatesBetweenTransfersWhileTransfersRun() throws Exception {
        int writers = 2;
        int perWriter = 150;
        ExecutorService pool = Executors.newFixedThreadPool(writers + 1);
        CountDownLatch go = new CountDownLatch(1);
        AtomicBoolean writersFinished = new AtomicBoolean(false);
        try {
            List<Future<Integer>> writerFutures = new ArrayList<>();
            for (int w = 0; w < writers; w++) {
                int writer = w;
                writerFutures.add(pool.submit(() -> {
                    go.await();
                    for (int i = 0; i < perWriter; i++) {
                        String key = String.format("w%d-%05d", writer, i);
                        if (writer == 0) {
                            move(key, "ACC-A", "ACC-B", 1);
                        } else {
                            move(key, "ACC-B", "ACC-A", 1);
                        }
                    }
                    return perWriter;
                }));
            }
            Future<Integer> reader = pool.submit(() -> {
                go.await();
                int audits = 0;
                while (!writersFinished.get()) {
                    assertTrue(audit.summary().balanced(), "the audit must never see a half-applied transfer");
                    audits++;
                    // The global lock is not fair: without a yield this tight loop could keep barging in front of the writers.
                    Thread.yield();
                }
                return audits;
            });
            go.countDown();
            for (Future<Integer> future : writerFutures) {
                assertEquals(perWriter, future.get(40, TimeUnit.SECONDS));
            }
            writersFinished.set(true);
            assertTrue(reader.get(20, TimeUnit.SECONDS) >= 0);
        } finally {
            writersFinished.set(true);
            pool.shutdownNow();
        }
        AuditUseCase.Summary summary = audit.summary();
        assertTrue(summary.balanced());
        assertEquals((long) writers * perWriter, summary.transfers());
    }
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/out/persistence/memory/probe/MemoryUsesJdbc.java`

`````java
package com.senior.pocketbank.adapter.out.persistence.memory.probe;

import com.senior.pocketbank.adapter.out.persistence.jdbc.JdbcAccountAdapter;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R6b "persistence.memory does not depend
 * on persistence.jdbc": a memory adapter that delegates to a JDBC adapter (two interchangeable technologies coupled).
 */
final class MemoryUsesJdbc {

    @SuppressWarnings("unused")
    private JdbcAccountAdapter jdbcAdapter;
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/adapter/out/persistence/memory/probe/PersistenceUsesFault.java`

`````java
package com.senior.pocketbank.adapter.out.persistence.memory.probe;

import com.senior.pocketbank.adapter.out.fault.LabFaultAdapter;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R8 "adapter.out.persistence depends on no
 * fault adapter, no driving adapter and not on bootstrap": a persistence adapter that holds the lab fault adapter.
 */
final class PersistenceUsesFault {

    @SuppressWarnings("unused")
    private LabFaultAdapter faults;
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/application/FakePorts.java`

`````java
package com.senior.pocketbank.application;

import com.senior.pocketbank.application.port.out.FailurePoint;
import com.senior.pocketbank.application.port.out.FaultPort;
import com.senior.pocketbank.application.port.out.LedgerPort;
import com.senior.pocketbank.application.port.out.LoadAccountsPort;
import com.senior.pocketbank.application.port.out.SaveAccountsPort;
import com.senior.pocketbank.application.port.out.TransferStorePort;
import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.Fixture;
import com.senior.pocketbank.domain.InjectedFailureException;
import com.senior.pocketbank.domain.LedgerEntry;
import com.senior.pocketbank.domain.Transfer;
import com.senior.pocketbank.domain.TransferPolicy;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Hand-written in-memory fake of ALL output ports of the application core (no mocking library). One class implements the
 * five ports (their method names are distinct on purpose), keeps a call log so a test can assert the ORDER of the port
 * calls, and can be told to fail at a failure point. It has no rollback: it is the plain stand-in the services are
 * tested against; atomicity is the decorator's and the adapters' business and is tested there.
 */
final class FakePorts implements LoadAccountsPort, SaveAccountsPort, TransferStorePort, LedgerPort, FaultPort {

    final Map<String, Account> accounts = new TreeMap<>();
    final Map<String, Transfer> transfersById = new LinkedHashMap<>();
    final Map<String, String> idByKey = new LinkedHashMap<>();
    final List<LedgerEntry> ledger = new ArrayList<>();
    final List<String> calls = new ArrayList<>();
    long sequence;
    FailurePoint failAt = FailurePoint.NONE;
    /** Runs at the start of loadPairForUpdate: lets a test play "another request committed while this one waited". */
    Runnable onLoadPair;

    FakePorts() {
        for (Account account : Fixture.accounts()) {
            accounts.put(account.id(), account);
        }
    }

    long balance(String id) {
        return accounts.get(id).balanceMinor();
    }

    @Override
    public Optional<Account> findAccount(String id) {
        calls.add("findAccount");
        return Optional.ofNullable(accounts.get(id));
    }

    @Override
    public List<Account> findAllAccounts() {
        calls.add("findAllAccounts");
        return new ArrayList<>(accounts.values());
    }

    @Override
    public Map<String, Account> loadPairForUpdate(String firstId, String secondId) {
        calls.add("loadPair");
        if (onLoadPair != null) {
            onLoadPair.run();
        }
        Map<String, Account> pair = new TreeMap<>();
        for (String id : new String[] {firstId, secondId}) {
            if (accounts.containsKey(id)) {
                pair.put(id, accounts.get(id));
            }
        }
        return pair;
    }

    @Override
    public void saveAccount(Account account) {
        calls.add("saveAccount:" + account.id());
        accounts.put(account.id(), account);
    }

    @Override
    public Optional<Transfer> findTransfer(String id) {
        calls.add("findTransfer");
        return Optional.ofNullable(transfersById.get(id));
    }

    @Override
    public Optional<Transfer> findByIdempotencyKey(String key) {
        calls.add("findByKey");
        String id = idByKey.get(key);
        return id == null ? Optional.empty() : Optional.of(transfersById.get(id));
    }

    @Override
    public String nextTransferId() {
        calls.add("nextId");
        sequence++;
        return TransferPolicy.formatTransferId(sequence);
    }

    @Override
    public void saveTransfer(Transfer transfer) {
        calls.add("saveTransfer");
        transfersById.put(transfer.id(), transfer);
        idByKey.put(transfer.idempotencyKey(), transfer.id());
    }

    @Override
    public long countTransfers() {
        calls.add("countTransfers");
        return transfersById.size();
    }

    @Override
    public void append(LedgerEntry entry) {
        calls.add("append:" + entry.direction());
        ledger.add(entry);
    }

    @Override
    public List<LedgerEntry> findByAccount(String accountId) {
        calls.add("findLedger");
        return ledger.stream().filter(e -> e.accountId().equals(accountId)).toList();
    }

    @Override
    public long countEntries() {
        calls.add("countEntries");
        return ledger.size();
    }

    @Override
    public void reach(FailurePoint point) {
        calls.add("reach:" + point);
        if (point != FailurePoint.NONE && point == failAt) {
            throw new InjectedFailureException(point.name());
        }
    }
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/application/QueryServicesPlainTest.java`

`````java
package com.senior.pocketbank.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.pocketbank.application.port.in.AuditUseCase;
import com.senior.pocketbank.application.port.in.QueryAccountsUseCase;
import com.senior.pocketbank.application.port.in.QueryTransferUseCase;
import com.senior.pocketbank.application.port.in.TransferMoneyUseCase.Command;
import com.senior.pocketbank.application.port.in.TransferView;
import com.senior.pocketbank.application.service.AuditService;
import com.senior.pocketbank.application.service.QueryAccountsService;
import com.senior.pocketbank.application.service.QueryTransferService;
import com.senior.pocketbank.application.service.TransferMoneyService;
import com.senior.pocketbank.domain.DomainException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Plain JUnit test of the three read-side application services (accounts, transfer, audit) against the in-memory port
 * fake. The audit tests tamper with the fake's data on purpose, to show that the summary notices it. NO Spring.
 * GENERATED / NOT EXECUTED.
 */
class QueryServicesPlainTest {

    private FakePorts ports;
    private TransferMoneyService mover;
    private QueryAccountsUseCase accounts;
    private QueryTransferUseCase transfers;
    private AuditUseCase audit;

    @BeforeEach
    void setUp() {
        ports = new FakePorts();
        mover = new TransferMoneyService(ports, ports, ports, ports, ports,
                Clock.fixed(Instant.parse("2026-03-01T10:15:30Z"), ZoneOffset.UTC));
        accounts = new QueryAccountsService(ports, ports);
        transfers = new QueryTransferService(ports);
        audit = new AuditService(ports, ports, ports);
    }

    @Test
    void accountsAreListedInIdOrderWithCurrency() {
        List<QueryAccountsUseCase.AccountView> list = accounts.listAccounts();
        assertEquals(2, list.size());
        assertEquals("ACC-A", list.get(0).id());
        assertEquals("INR", list.get(0).currency());
        assertEquals(100_000L, list.get(0).balanceMinor());
        assertEquals("ACC-B", list.get(1).id());
        assertEquals("Bala Iyer", list.get(1).holder());
    }

    @Test
    void oneAccountIsReturned() {
        QueryAccountsUseCase.AccountView view = accounts.getAccount("ACC-B");
        assertEquals("Bala Iyer", view.holder());
        assertEquals(100_000L, view.balanceMinor());
    }

    @Test
    void anIdOfTheWrongFormatIsInvalidNotMissing() {
        assertThrows(DomainException.InvalidAccountId.class, () -> accounts.getAccount("bad_id"));
        assertThrows(DomainException.InvalidAccountId.class, () -> accounts.getLedger("A".repeat(33)));
        assertTrue(ports.calls.isEmpty(), "format errors are decided before any port call");
    }

    @Test
    void anUnknownAccountIsNotFound() {
        assertThrows(DomainException.AccountNotFound.class, () -> accounts.getAccount("ACC-Z"));
        assertThrows(DomainException.AccountNotFound.class, () -> accounts.getLedger("ACC-Z"));
    }

    @Test
    void ledgerIsEmptyThenHoldsTheLinesOldestFirst() {
        assertTrue(accounts.getLedger("ACC-A").entries().isEmpty());
        mover.transfer(new Command("key-ledger-001", "ACC-A", "ACC-B", 10_000));
        mover.transfer(new Command("key-ledger-002", "ACC-B", "ACC-A", 2_500));
        QueryAccountsUseCase.LedgerView ledger = accounts.getLedger("ACC-A");
        assertEquals("ACC-A", ledger.accountId());
        assertEquals(2, ledger.entries().size());
        assertEquals("DEBIT", ledger.entries().get(0).direction());
        assertEquals(10_000L, ledger.entries().get(0).amountMinor());
        assertEquals(90_000L, ledger.entries().get(0).balanceAfterMinor());
        assertEquals("CREDIT", ledger.entries().get(1).direction());
        assertEquals(92_500L, ledger.entries().get(1).balanceAfterMinor());
        assertEquals("TRF-000001", ledger.entries().get(0).transferId());
    }

    @Test
    void aTransferIsReadBackAsTheCreatedView() {
        TransferView created = mover.transfer(new Command("key-read-00001", "ACC-A", "ACC-B", 10_000)).transfer();
        assertEquals(created, transfers.getTransfer("TRF-000001"));
    }

    @Test
    void unknownAndIllFormedTransferIdsAreNotFound() {
        assertThrows(DomainException.TransferNotFound.class, () -> transfers.getTransfer("TRF-999999"));
        assertThrows(DomainException.TransferNotFound.class, () -> transfers.getTransfer("abc"));
        assertThrows(DomainException.TransferNotFound.class, () -> transfers.getTransfer("trf-000001"));
    }

    @Test
    void freshFixtureIsBalanced() {
        AuditUseCase.Summary summary = audit.summary();
        assertEquals(2L, summary.accounts());
        assertEquals(200_000L, summary.totalMinor());
        assertEquals(200_000L, summary.openingTotalMinor());
        assertTrue(summary.balanced());
        assertEquals(0L, summary.transfers());
        assertEquals(0L, summary.ledgerEntries());
    }

    @Test
    void auditStaysBalancedAfterTransfersAndRejections() {
        mover.transfer(new Command("key-audit-0001", "ACC-A", "ACC-B", 10_000));
        mover.transfer(new Command("key-audit-0002", "ACC-B", "ACC-A", 2_500));
        assertThrows(DomainException.InsufficientFunds.class,
                () -> mover.transfer(new Command("key-audit-0003", "ACC-A", "ACC-B", 100_000_000L)));
        mover.transfer(new Command("key-audit-0001", "ACC-A", "ACC-B", 10_000));
        AuditUseCase.Summary summary = audit.summary();
        assertTrue(summary.balanced());
        assertEquals(2L, summary.transfers());
        assertEquals(4L, summary.ledgerEntries());
        assertEquals(200_000L, summary.totalMinor());
    }

    @Test
    void auditNoticesABalanceThatDoesNotMatchTheLedger() {
        mover.transfer(new Command("key-tamper-001", "ACC-A", "ACC-B", 10_000));
        // Tamper: move money between the balances without a ledger line. The total is still 200000.
        ports.accounts.put("ACC-A", ports.accounts.get("ACC-A").withBalance(80_000L));
        ports.accounts.put("ACC-B", ports.accounts.get("ACC-B").withBalance(120_000L));
        AuditUseCase.Summary summary = audit.summary();
        assertEquals(200_000L, summary.totalMinor());
        assertFalse(summary.balanced(), "per-account opening + credits - debits no longer equals the balance");
    }

    @Test
    void auditNoticesAMissingLedgerLine() {
        mover.transfer(new Command("key-tamper-002", "ACC-A", "ACC-B", 10_000));
        ports.ledger.remove(ports.ledger.size() - 1);
        AuditUseCase.Summary summary = audit.summary();
        assertEquals(1L, summary.ledgerEntries());
        assertFalse(summary.balanced(), "ledger entries must be twice the transfers");
    }

    @Test
    void auditNoticesCreatedMoney() {
        ports.accounts.put("ACC-A", ports.accounts.get("ACC-A").withBalance(100_001L));
        AuditUseCase.Summary summary = audit.summary();
        assertEquals(200_001L, summary.totalMinor());
        assertFalse(summary.balanced());
    }
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/application/TransferMoneyServicePlainTest.java`

`````java
package com.senior.pocketbank.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.pocketbank.application.port.in.TransferMoneyUseCase.Command;
import com.senior.pocketbank.application.port.in.TransferMoneyUseCase.Result;
import com.senior.pocketbank.application.port.out.FailurePoint;
import com.senior.pocketbank.application.service.TransferMoneyService;
import com.senior.pocketbank.domain.DomainException;
import com.senior.pocketbank.domain.InjectedFailureException;
import com.senior.pocketbank.domain.LedgerEntry;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Plain JUnit test of {@code TransferMoneyService} against the in-memory port fake: NO Spring, NO transaction, NO database.
 * That the service can be built with six constructor arguments and tested like this is the testability claim of the
 * hexagonal variant. GENERATED / NOT EXECUTED.
 */
class TransferMoneyServicePlainTest {

    private static final Instant NOW = Instant.parse("2026-03-01T10:15:30.987654Z");

    private FakePorts ports;
    private TransferMoneyService service;

    @BeforeEach
    void setUp() {
        ports = new FakePorts();
        service = new TransferMoneyService(ports, ports, ports, ports, ports, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private Command cmd(String key, String from, String to, long amount) {
        return new Command(key, from, to, amount);
    }

    @Test
    void standardTransferMovesMoneyAndWritesTheRecords() {
        Result result = service.transfer(cmd("key-standard-1", "ACC-A", "ACC-B", 10_000));
        assertFalse(result.replayed());
        assertEquals("TRF-000001", result.transfer().transferId());
        assertEquals("COMPLETED", result.transfer().status());
        assertEquals(90_000L, result.transfer().fromBalanceMinor());
        assertEquals(110_000L, result.transfer().toBalanceMinor());
        assertEquals(90_000L, ports.balance("ACC-A"));
        assertEquals(110_000L, ports.balance("ACC-B"));
        assertEquals(1, ports.transfersById.size());
        assertEquals(2, ports.ledger.size());
        assertEquals(LedgerEntry.Direction.DEBIT, ports.ledger.get(0).direction());
        assertEquals(LedgerEntry.Direction.CREDIT, ports.ledger.get(1).direction());
    }

    @Test
    void createdAtIsUtcTruncatedToSeconds() {
        Result result = service.transfer(cmd("key-time-0001", "ACC-A", "ACC-B", 100));
        assertEquals("2026-03-01T10:15:30Z", result.transfer().createdAt());
    }

    @Test
    void stepsRunInTheDocumentedOrder() {
        service.transfer(cmd("key-order-001", "ACC-A", "ACC-B", 100));
        assertEquals(List.of(
                "findByKey", "loadPair", "findByKey", "nextId", "saveTransfer",
                "saveAccount:ACC-A", "reach:AFTER_DEBIT",
                "saveAccount:ACC-B", "append:DEBIT", "append:CREDIT", "reach:AFTER_CREDIT"), ports.calls);
    }

    @Test
    void replayReturnsTheStoredTransferAndMovesNoMoney() {
        Result first = service.transfer(cmd("key-replay-001", "ACC-A", "ACC-B", 10_000));
        ports.calls.clear();
        Result replay = service.transfer(cmd("key-replay-001", "ACC-A", "ACC-B", 10_000));
        assertTrue(replay.replayed());
        assertEquals(first.transfer(), replay.transfer());
        assertEquals(90_000L, ports.balance("ACC-A"));
        assertEquals(1, ports.transfersById.size());
        assertEquals(2, ports.ledger.size());
        assertEquals(List.of("findByKey"), ports.calls, "a replay touches nothing but the key lookup");
    }

    @Test
    void replayWinsEvenWhenTheAccountIsEmptiedAfterwards() {
        Result first = service.transfer(cmd("key-empty-0001", "ACC-A", "ACC-B", 100_000));
        assertEquals(0L, ports.balance("ACC-A"));
        Result replay = service.transfer(cmd("key-empty-0001", "ACC-A", "ACC-B", 100_000));
        assertTrue(replay.replayed(), "the idempotency lookup comes before the funds check");
        assertEquals(first.transfer(), replay.transfer());
    }

    @Test
    void sameKeyRaceWithADrainedBalanceIsAReplayNotInsufficientFunds() {
        Command command = cmd("key-race-00001", "ACC-A", "ACC-B", 100_000);
        // A concurrent request with the same key commits (and empties ACC-A) while this one waits for the account lock.
        ports.onLoadPair = () -> {
            ports.onLoadPair = null;
            service.transfer(command);
        };
        Result result = service.transfer(command);
        assertTrue(result.replayed(), "the key is looked up again after the lock: a replay, not insufficient_funds");
        assertEquals(0L, ports.balance("ACC-A"));
        assertEquals(1, ports.transfersById.size());
        assertEquals(2, ports.ledger.size());
    }

    @Test
    void sameKeyWithAnotherRequestIsAReuse() {
        service.transfer(cmd("key-reuse-0001", "ACC-A", "ACC-B", 10_000));
        assertThrows(DomainException.IdempotencyKeyReused.class,
                () -> service.transfer(cmd("key-reuse-0001", "ACC-A", "ACC-B", 5_000)));
        assertThrows(DomainException.IdempotencyKeyReused.class,
                () -> service.transfer(cmd("key-reuse-0001", "ACC-B", "ACC-A", 10_000)));
        assertEquals(90_000L, ports.balance("ACC-A"));
    }

    @Test
    void insufficientFundsWritesNothingAndStoresNoKey() {
        assertThrows(DomainException.InsufficientFunds.class,
                () -> service.transfer(cmd("key-funds-0001", "ACC-A", "ACC-B", 100_001)));
        assertEquals(100_000L, ports.balance("ACC-A"));
        assertTrue(ports.transfersById.isEmpty());
        assertTrue(ports.ledger.isEmpty());
        assertEquals(0L, ports.sequence, "no id was reserved before the funds check");
        Result later = service.transfer(cmd("key-funds-0001", "ACC-A", "ACC-B", 100));
        assertFalse(later.replayed(), "the rejected request stored no key");
    }

    @Test
    void transferOfExactlyTheBalanceSucceeds() {
        Result result = service.transfer(cmd("key-exact-0001", "ACC-A", "ACC-B", 100_000));
        assertEquals(0L, result.transfer().fromBalanceMinor());
        assertEquals(200_000L, result.transfer().toBalanceMinor());
    }

    @Test
    void unknownSourceOrTargetAccountIsNotFound() {
        assertThrows(DomainException.AccountNotFound.class,
                () -> service.transfer(cmd("key-from-00001", "ACC-Z", "ACC-B", 100)));
        assertThrows(DomainException.AccountNotFound.class,
                () -> service.transfer(cmd("key-to-0000001", "ACC-A", "ACC-Z", 100)));
        assertThrows(DomainException.AccountNotFound.class,
                () -> service.transfer(cmd("key-bad-id-001", "bad_id", "ACC-B", 100)));
        assertTrue(ports.transfersById.isEmpty());
        assertEquals(100_000L, ports.balance("ACC-A"));
    }

    @Test
    void validationHappensBeforeAnyPortCall() {
        assertThrows(DomainException.InvalidAmount.class, () -> service.transfer(cmd("key-valid-0001", "ACC-A", "ACC-B", 0)));
        assertThrows(DomainException.SameAccount.class, () -> service.transfer(cmd("key-valid-0002", "ACC-A", "ACC-A", 5)));
        assertThrows(DomainException.IdempotencyKeyRequired.class, () -> service.transfer(cmd(null, "ACC-A", "ACC-B", 5)));
        assertThrows(DomainException.InvalidIdempotencyKey.class, () -> service.transfer(cmd("x", "ACC-A", "ACC-B", 5)));
        assertTrue(ports.calls.isEmpty(), "rejected before the first port call: " + ports.calls);
    }

    @Test
    void checksRunInTheContractOrder() {
        assertThrows(DomainException.IdempotencyKeyRequired.class, () -> service.transfer(cmd(null, "ACC-A", "ACC-B", 0)));
        assertThrows(DomainException.InvalidIdempotencyKey.class, () -> service.transfer(cmd("x", "ACC-A", "ACC-B", 0)));
        assertThrows(DomainException.InvalidAmount.class, () -> service.transfer(cmd("key-order-0001", "ACC-A", "ACC-A", 0)));
        assertThrows(DomainException.InvalidAmount.class, () -> service.transfer(cmd("key-order-0002", "ACC-Z", "ACC-B", 0)));
        assertThrows(DomainException.SameAccount.class, () -> service.transfer(cmd("key-order-0003", "ACC-Z", "ACC-Z", 100)));
        assertThrows(DomainException.AccountNotFound.class,
                () -> service.transfer(cmd("key-order-0004", "ACC-A", "ACC-Z", 100_000_000L)));
    }

    @Test
    void failureAfterDebitPropagatesAfterTheDebitWasApplied() {
        ports.failAt = FailurePoint.AFTER_DEBIT;
        assertThrows(InjectedFailureException.class, () -> service.transfer(cmd("key-fault-0001", "ACC-A", "ACC-B", 10_000)));
        // The plain fake has no rollback: this shows WHERE the failure fires; the rollback is the decorator's job.
        assertEquals(90_000L, ports.balance("ACC-A"), "the debit side was applied");
        assertEquals(100_000L, ports.balance("ACC-B"), "the credit side was not");
        assertTrue(ports.ledger.isEmpty(), "no ledger line yet");
    }

    @Test
    void failureAfterCreditPropagatesAfterBothSidesAndBothLedgerLines() {
        ports.failAt = FailurePoint.AFTER_CREDIT;
        assertThrows(InjectedFailureException.class, () -> service.transfer(cmd("key-fault-0002", "ACC-A", "ACC-B", 10_000)));
        assertEquals(90_000L, ports.balance("ACC-A"));
        assertEquals(110_000L, ports.balance("ACC-B"));
        assertEquals(2, ports.ledger.size());
        assertEquals(1, ports.transfersById.size());
    }

    @Test
    void anArmedFailureDoesNotMaskValidationErrors() {
        ports.failAt = FailurePoint.AFTER_DEBIT;
        assertThrows(DomainException.InvalidAmount.class, () -> service.transfer(cmd("key-armed-0001", "ACC-A", "ACC-B", 0)));
        assertThrows(DomainException.InsufficientFunds.class,
                () -> service.transfer(cmd("key-armed-0002", "ACC-A", "ACC-B", 100_001)));
        assertThrows(DomainException.AccountNotFound.class,
                () -> service.transfer(cmd("key-armed-0003", "ACC-Z", "ACC-B", 100)));
    }
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/application/probe/ApplicationUsesAdapter.java`

`````java
package com.senior.pocketbank.application.probe;

import com.senior.pocketbank.adapter.out.persistence.memory.MemoryStore;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R2 "application depends only on domain,
 * itself and java..": an application class that reaches into a persistence adapter instead of going through a port.
 */
final class ApplicationUsesAdapter {

    @SuppressWarnings("unused")
    private MemoryStore store;
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/application/probe/ApplicationUsesSpring.java`

`````java
package com.senior.pocketbank.application.probe;

import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R3 "domain and application have no
 * org.springframework, jakarta or java.sql dependency" (and R2): an application class that holds a Spring JdbcClient.
 */
final class ApplicationUsesSpring {

    @SuppressWarnings("unused")
    private JdbcClient jdbc;
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/application/probe/CycleApplicationSide.java`

`````java
package com.senior.pocketbank.application.probe;

import com.senior.pocketbank.domain.probe.CycleDomainSide;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Together with {@code CycleDomainSide} violates rule R10
 * "no cycles between the top-level packages": the application slice points at the domain slice and back.
 */
public final class CycleApplicationSide {

    @SuppressWarnings("unused")
    private CycleDomainSide other;
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/architecture/ArchitectureRules.java`

`````java
package com.senior.pocketbank.architecture;

import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;
import com.tngtech.archunit.library.dependencies.SlicesRuleDefinition;

/**
 * The architecture rules of the HEXAGONAL variant (brief 4.3), written once as static factories so that the very same
 * rule object runs against the production classes ({@link ArchitectureTest}) and against the deliberately violating probe
 * classes ({@link ArchitectureViolationProbeTest}). Not a test class itself (the name does not end in Test).
 *
 * <p>Reading guide: the hexagon is {@code domain} plus {@code application} (the core); {@code adapter.in} drives it
 * through the input ports; {@code adapter.out} implements the output ports; {@code bootstrap} is the composition root and
 * the only place that sees everything. ArchUnit checks static class-file dependencies only: reflection, Spring wiring by
 * name and SQL text are invisible to it (known defect 7 of the brief). The ArchUnit API names used here are UNVERIFIED
 * (check C-02).
 */
public final class ArchitectureRules {

    private ArchitectureRules() {
    }

    /** domain depends only on java.. and itself. */
    public static ArchRule domainDependsOnlyOnJava() {
        return ArchRuleDefinition.classes()
                .that().resideInAPackage("..domain..")
                .should().onlyDependOnClassesThat().resideInAnyPackage("java..", "..domain..")
                .as("R1 domain depends only on java.. and the domain itself")
                .because("the domain is the innermost ring: no application class, no adapter, no framework");
    }

    /** application depends only on domain and java.. . */
    public static ArchRule applicationDependsOnlyOnDomainAndJava() {
        return ArchRuleDefinition.classes()
                .that().resideInAPackage("..application..")
                .should().onlyDependOnClassesThat().resideInAnyPackage("java..", "..domain..", "..application..")
                .as("R2 application depends only on domain, itself and java..")
                .because("the application core must not know any adapter or framework; it only declares ports");
    }

    /** No Spring, jakarta or JDBC types in domain and application. */
    public static ArchRule coreHasNoFrameworkJakartaOrSqlImports() {
        return ArchRuleDefinition.noClasses()
                .that().resideInAnyPackage("..domain..", "..application..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "org.springframework..", "jakarta..", "java.sql..", "javax.sql..")
                .as("R3 domain and application have no org.springframework, jakarta or java.sql dependency")
                .because("the core is tested with plain JUnit and must not be tied to a framework or to JDBC");
    }

    /** Driving adapters see only the input ports (and the domain exceptions). */
    public static ArchRule inputAdaptersUseOnlyInputPorts() {
        return ArchRuleDefinition.noClasses()
                .that().resideInAPackage("..adapter.in..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..application.port.out..", "..application.service..", "..adapter.out..", "..bootstrap..")
                .as("R4 adapter.in depends on application.port.in only (never port.out, service, adapter.out, bootstrap)")
                .because("a driving adapter calls the core through an input port and cannot tell which service or "
                        + "persistence is behind it");
    }

    /** Driven adapters depend only on the output ports, the domain and technology libraries. */
    public static ArchRule outputAdaptersDependOnlyOnOutputPortsAndDomain() {
        return ArchRuleDefinition.classes()
                .that().resideInAPackage("..adapter.out..")
                .should().onlyDependOnClassesThat().resideInAnyPackage(
                        "java..", "javax..", "org.springframework..", "..domain..", "..application.port.out..",
                        "..adapter.out..")
                .as("R5 adapter.out depends on application.port.out, domain, java.. and the Spring JDBC libraries only")
                .because("a driven adapter implements an output port; it must not call a service or an input port");
    }

    /** The JDBC adapters do not use the memory adapters. */
    public static ArchRule jdbcAdaptersDoNotUseMemoryAdapters() {
        return ArchRuleDefinition.noClasses()
                .that().resideInAPackage("..persistence.jdbc..")
                .should().dependOnClassesThat().resideInAPackage("..persistence.memory..")
                .as("R6a persistence.jdbc does not depend on persistence.memory")
                .because("the two persistence technologies are interchangeable by property and must stay independent");
    }

    /** The memory adapters do not use the JDBC adapters. */
    public static ArchRule memoryAdaptersDoNotUseJdbcAdapters() {
        return ArchRuleDefinition.noClasses()
                .that().resideInAPackage("..persistence.memory..")
                .should().dependOnClassesThat().resideInAPackage("..persistence.jdbc..")
                .as("R6b persistence.memory does not depend on persistence.jdbc")
                .because("the two persistence technologies are interchangeable by property and must stay independent");
    }

    /** The fault adapter is independent of the persistence adapters, the web adapter and the composition root. */
    public static ArchRule faultAdapterIsIndependent() {
        return ArchRuleDefinition.noClasses()
                .that().resideInAPackage("..adapter.out.fault..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..adapter.out.persistence..", "..adapter.in..", "..bootstrap..")
                .as("R7 adapter.out.fault depends on no persistence adapter, no driving adapter and not on bootstrap")
                .because("adapters of different technologies and directions do not know each other");
    }

    /** The persistence adapters are independent of the fault adapter, the web adapter and the composition root. */
    public static ArchRule persistenceAdaptersDoNotUseOtherAdapters() {
        return ArchRuleDefinition.noClasses()
                .that().resideInAPackage("..adapter.out.persistence..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..adapter.out.fault..", "..adapter.in..", "..bootstrap..")
                .as("R8 adapter.out.persistence depends on no fault adapter, no driving adapter and not on bootstrap")
                .because("adapters of different technologies and directions do not know each other");
    }

    /** Only the composition root (and the application class in the root package) may depend on bootstrap. */
    public static ArchRule onlyBootstrapDependsOnBootstrap() {
        return ArchRuleDefinition.noClasses()
                .that().resideOutsideOfPackages("..bootstrap..", "com.senior.pocketbank")
                .should().dependOnClassesThat().resideInAPackage("..bootstrap..")
                .as("R9 nothing outside bootstrap and the root application depends on bootstrap")
                .because("the composition root knows everybody; nobody may know it");
    }

    /** No dependency cycles between the top-level packages (domain, application, adapter, bootstrap). */
    public static ArchRule noCyclesBetweenTopLevelPackages() {
        return SlicesRuleDefinition.slices()
                .matching("com.senior.pocketbank.(*)..")
                .should().beFreeOfCycles()
                .as("R10 no cycles between domain, application, adapter and bootstrap")
                .because("a cycle would make the hexagon's direction of dependencies meaningless");
    }
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/architecture/ArchitectureTest.java`

`````java
package com.senior.pocketbank.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Runs every rule of {@link ArchitectureRules} against the PRODUCTION classes of the hexagonal variant (test classes,
 * including the violation probes, are excluded by {@code ImportOption.DoNotIncludeTests}). One test method per rule, so
 * the count of rules equals the count of tests. The ArchUnit core library is called from plain JUnit (no archunit-junit5).
 * GENERATED / NOT EXECUTED; ArchUnit 1.4.1 API names are UNVERIFIED (check C-02).
 */
class ArchitectureTest {

    private static JavaClasses production;

    @BeforeAll
    static void importProductionClasses() {
        production = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages("com.senior.pocketbank");
    }

    @Test
    void r1DomainDependsOnlyOnJava() {
        ArchitectureRules.domainDependsOnlyOnJava().check(production);
    }

    @Test
    void r2ApplicationDependsOnlyOnDomainAndJava() {
        ArchitectureRules.applicationDependsOnlyOnDomainAndJava().check(production);
    }

    @Test
    void r3CoreHasNoFrameworkJakartaOrSqlImports() {
        ArchitectureRules.coreHasNoFrameworkJakartaOrSqlImports().check(production);
    }

    @Test
    void r4InputAdaptersUseOnlyInputPorts() {
        ArchitectureRules.inputAdaptersUseOnlyInputPorts().check(production);
    }

    @Test
    void r5OutputAdaptersDependOnlyOnOutputPortsAndDomain() {
        ArchitectureRules.outputAdaptersDependOnlyOnOutputPortsAndDomain().check(production);
    }

    @Test
    void r6aJdbcAdaptersDoNotUseMemoryAdapters() {
        ArchitectureRules.jdbcAdaptersDoNotUseMemoryAdapters().check(production);
    }

    @Test
    void r6bMemoryAdaptersDoNotUseJdbcAdapters() {
        ArchitectureRules.memoryAdaptersDoNotUseJdbcAdapters().check(production);
    }

    @Test
    void r7FaultAdapterIsIndependent() {
        ArchitectureRules.faultAdapterIsIndependent().check(production);
    }

    @Test
    void r8PersistenceAdaptersDoNotUseOtherAdapters() {
        ArchitectureRules.persistenceAdaptersDoNotUseOtherAdapters().check(production);
    }

    @Test
    void r9OnlyBootstrapDependsOnBootstrap() {
        ArchitectureRules.onlyBootstrapDependsOnBootstrap().check(production);
    }

    @Test
    void r10NoCyclesBetweenTopLevelPackages() {
        ArchitectureRules.noCyclesBetweenTopLevelPackages().check(production);
    }
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/architecture/ArchitectureViolationProbeTest.java`

`````java
package com.senior.pocketbank.architecture;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;

import org.junit.jupiter.api.Test;

/**
 * Proves that every rule of {@link ArchitectureRules} can FAIL: each probe is a deliberately violating, test-only class
 * (under a {@code probe} subpackage of the layer it pretends to violate; never instantiated, no annotation). The test
 * imports ONLY the probe packages, so the production rules in {@link ArchitectureTest} never see them. The targets of a
 * probe's dependencies are not imported: ArchUnit matches them by class name. A passing probe test therefore means "the
 * rule reports this violation, and the report names the probe class", which also rules out a rule that fails for an
 * unrelated reason (for example an empty selection). The cycle probe is the exception: slices need both ends imported, so
 * both probe packages are. GENERATED / NOT EXECUTED; ArchUnit 1.4.1 API names are UNVERIFIED (check C-02).
 */
class ArchitectureViolationProbeTest {

    private static final String ROOT = "com.senior.pocketbank.";
    private static final String DOMAIN_PROBES = ROOT + "domain.probe";
    private static final String APPLICATION_PROBES = ROOT + "application.probe";
    private static final String WEB_PROBES = ROOT + "adapter.in.web.probe";
    private static final String JDBC_PROBES = ROOT + "adapter.out.persistence.jdbc.probe";
    private static final String MEMORY_PROBES = ROOT + "adapter.out.persistence.memory.probe";
    private static final String FAULT_PROBES = ROOT + "adapter.out.fault.probe";

    private static JavaClasses probes(String... packages) {
        return new ClassFileImporter().importPackages(packages);
    }

    /** The rule must throw, and its report must name the probe class that is meant to trigger it. */
    private static void assertViolates(ArchRule rule, JavaClasses classes, String probeSimpleName) {
        AssertionError error = assertThrows(AssertionError.class, () -> rule.check(classes),
                "the rule must fail for probe " + probeSimpleName);
        assertTrue(error.getMessage().contains(probeSimpleName),
                "the report must name " + probeSimpleName + " but was: " + error.getMessage());
    }

    @Test
    void r1DomainToApplicationIsReported() {
        assertViolates(ArchitectureRules.domainDependsOnlyOnJava(), probes(DOMAIN_PROBES), "DomainUsesApplication");
    }

    @Test
    void r2ApplicationToAdapterIsReported() {
        assertViolates(ArchitectureRules.applicationDependsOnlyOnDomainAndJava(), probes(APPLICATION_PROBES),
                "ApplicationUsesAdapter");
    }

    @Test
    void r3DomainToSqlIsReported() {
        assertViolates(ArchitectureRules.coreHasNoFrameworkJakartaOrSqlImports(), probes(DOMAIN_PROBES), "DomainUsesSql");
    }

    @Test
    void r3ApplicationToSpringIsReported() {
        assertViolates(ArchitectureRules.coreHasNoFrameworkJakartaOrSqlImports(), probes(APPLICATION_PROBES),
                "ApplicationUsesSpring");
    }

    @Test
    void r4WebToOutputPortIsReported() {
        assertViolates(ArchitectureRules.inputAdaptersUseOnlyInputPorts(), probes(WEB_PROBES), "WebUsesOutputPort");
    }

    @Test
    void r4WebToServiceIsReported() {
        assertViolates(ArchitectureRules.inputAdaptersUseOnlyInputPorts(), probes(WEB_PROBES), "WebUsesService");
    }

    @Test
    void r4WebToPersistenceAdapterIsReported() {
        assertViolates(ArchitectureRules.inputAdaptersUseOnlyInputPorts(), probes(WEB_PROBES), "WebUsesPersistenceAdapter");
    }

    @Test
    void r4WebToBootstrapIsReported() {
        assertViolates(ArchitectureRules.inputAdaptersUseOnlyInputPorts(), probes(WEB_PROBES), "WebUsesBootstrap");
    }

    @Test
    void r5PersistenceAdapterToServiceIsReported() {
        assertViolates(ArchitectureRules.outputAdaptersDependOnlyOnOutputPortsAndDomain(), probes(JDBC_PROBES),
                "JdbcUsesService");
    }

    @Test
    void r6aJdbcToMemoryIsReported() {
        assertViolates(ArchitectureRules.jdbcAdaptersDoNotUseMemoryAdapters(), probes(JDBC_PROBES), "JdbcUsesMemory");
    }

    @Test
    void r6bMemoryToJdbcIsReported() {
        assertViolates(ArchitectureRules.memoryAdaptersDoNotUseJdbcAdapters(), probes(MEMORY_PROBES), "MemoryUsesJdbc");
    }

    @Test
    void r7FaultToPersistenceIsReported() {
        assertViolates(ArchitectureRules.faultAdapterIsIndependent(), probes(FAULT_PROBES), "FaultUsesPersistence");
    }

    @Test
    void r8PersistenceToFaultIsReported() {
        assertViolates(ArchitectureRules.persistenceAdaptersDoNotUseOtherAdapters(), probes(MEMORY_PROBES),
                "PersistenceUsesFault");
    }

    @Test
    void r9AdapterToBootstrapIsReported() {
        assertViolates(ArchitectureRules.onlyBootstrapDependsOnBootstrap(), probes(FAULT_PROBES), "FaultUsesBootstrap");
    }

    @Test
    void r10CycleBetweenDomainAndApplicationIsReported() {
        // Slices are built from imported classes only, so both ends of the cycle are imported; the report is not
        // checked for a class name here, only that the rule fails.
        ArchRule rule = ArchitectureRules.noCyclesBetweenTopLevelPackages();
        JavaClasses cycle = probes(DOMAIN_PROBES, APPLICATION_PROBES);
        assertThrows(AssertionError.class, () -> rule.check(cycle), "the cycle probe must be reported");
    }
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/bootstrap/StartupChecksPlainTest.java`

`````java
package com.senior.pocketbank.bootstrap;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Plain JUnit test of the startup rules (the static {@code StartupChecks.check}); no Spring context, no environment.
 * The configured-value strings below are inert placeholders (the check only tests whether a value is present). GENERATED /
 * NOT EXECUTED.
 */
class StartupChecksPlainTest {

    @Test
    void memoryWithALoopbackAddressIsAccepted() {
        StartupChecks.check("memory", "127.0.0.1", null);
        StartupChecks.check("memory", "127.0.0.1", "");
    }

    @Test
    void jdbcWithAPasswordIsAccepted() {
        StartupChecks.check("jdbc", "127.0.0.1", "placeholder-value");
    }

    @Test
    void jdbcWithoutAPasswordIsRefusedAndTheMessageNamesTheVariable() {
        IllegalStateException missing = assertThrows(IllegalStateException.class,
                () -> StartupChecks.check("jdbc", "127.0.0.1", null));
        assertTrue(missing.getMessage().contains("PB_DB_PASSWORD"), missing.getMessage());
        assertThrows(IllegalStateException.class, () -> StartupChecks.check("jdbc", "127.0.0.1", ""));
        assertThrows(IllegalStateException.class, () -> StartupChecks.check("jdbc", "127.0.0.1", "   "));
    }

    @Test
    void anUnknownPersistenceValueIsRefused() {
        for (String bad : new String[] {"mongo", "JDBC", "Memory", "", "h2", null}) {
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> StartupChecks.check(bad, "127.0.0.1", "placeholder-value"), "value " + bad);
            assertTrue(e.getMessage().contains("pocketbank.persistence"), e.getMessage());
        }
    }

    @Test
    void aNonLoopbackOrMissingBindAddressIsRefused() {
        for (String bad : new String[] {"0.0.0.0", "192.168.1.10", "10.0.0.1", "example.org", "", null}) {
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> StartupChecks.check("memory", bad, null), "address " + bad);
            assertTrue(e.getMessage().contains("server.address"), e.getMessage());
        }
    }

    @Test
    void allLoopbackSpellingsAreAccepted() {
        for (String good : new String[] {"127.0.0.1", "127.1.2.3", "localhost", "LOCALHOST", "::1", "[::1]", " 127.0.0.1 "}) {
            assertTrue(StartupChecks.isLoopback(good), "address " + good);
        }
        assertFalse(StartupChecks.isLoopback("127.0.0.1.evil.example"));
    }

    @Test
    void theRefusalMessageNeverContainsThePassword() {
        String password = "placeholder-value";
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> StartupChecks.check("mongo", "127.0.0.1", password));
        assertFalse(e.getMessage().contains(password));
        IllegalStateException f = assertThrows(IllegalStateException.class,
                () -> StartupChecks.check("jdbc", "0.0.0.0", password));
        assertFalse(f.getMessage().contains(password));
    }
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/bootstrap/TransactionalDecoratorPlainTest.java`

`````java
package com.senior.pocketbank.bootstrap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.pocketbank.application.port.in.AuditUseCase;
import com.senior.pocketbank.application.port.in.TransferMoneyUseCase;
import com.senior.pocketbank.application.port.in.TransferView;
import com.senior.pocketbank.application.port.out.IdempotencyRaceException;
import com.senior.pocketbank.domain.DomainException;

import java.util.function.Supplier;

import org.junit.jupiter.api.Test;

/**
 * Plain JUnit test of the two transaction decorators with a COUNTING executor and a FAILING executor (hand-written, no
 * mocking library, NO Spring). It proves the placement claim of the hexagonal variant from the outside: the transaction is
 * opened by the decorator around the delegate, the delegate knows nothing about it, and the executor's failure reaches the
 * caller. GENERATED / NOT EXECUTED.
 */
class TransactionalDecoratorPlainTest {

    private static final TransferMoneyUseCase.Command COMMAND =
            new TransferMoneyUseCase.Command("key-decorator-1", "ACC-A", "ACC-B", 100L);
    private static final TransferView VIEW =
            new TransferView("TRF-000001", "ACC-A", "ACC-B", 100L, "COMPLETED", 99_900L, 100_100L, "2026-03-01T10:15:30Z");

    /** Counts transactions and tells the delegate whether it runs inside one. */
    private static final class CountingExecutor implements TransactionExecutor {
        int writes;
        int reads;
        boolean active;

        @Override
        public <T> T inTransaction(Supplier<T> work) {
            writes++;
            return run(work);
        }

        @Override
        public <T> T inReadOnlyTransaction(Supplier<T> work) {
            reads++;
            return run(work);
        }

        private <T> T run(Supplier<T> work) {
            active = true;
            try {
                return work.get();
            } finally {
                active = false;
            }
        }
    }

    /** Fails at "begin": the work never runs. */
    private static final class FailingExecutor implements TransactionExecutor {
        @Override
        public <T> T inTransaction(Supplier<T> work) {
            throw new IllegalStateException("cannot begin a transaction");
        }

        @Override
        public <T> T inReadOnlyTransaction(Supplier<T> work) {
            throw new IllegalStateException("cannot begin a read-only transaction");
        }
    }

    /** A delegate that records whether it ran inside a transaction and can be scripted to throw. */
    private static final class ScriptedUseCase implements TransferMoneyUseCase {
        final CountingExecutor executor;
        final RuntimeException[] failures;
        int calls;
        boolean ranInsideTransaction;

        ScriptedUseCase(CountingExecutor executor, RuntimeException... failures) {
            this.executor = executor;
            this.failures = failures;
        }

        @Override
        public Result transfer(Command command) {
            ranInsideTransaction = executor != null && executor.active;
            int index = calls++;
            if (index < failures.length && failures[index] != null) {
                throw failures[index];
            }
            return new Result(VIEW, false);
        }
    }

    @Test
    void theDelegateRunsInsideExactlyOneWriteTransaction() {
        CountingExecutor executor = new CountingExecutor();
        ScriptedUseCase delegate = new ScriptedUseCase(executor);
        TransferMoneyUseCase.Result result = new TransactionalTransferUseCase(delegate, executor).transfer(COMMAND);
        assertEquals(1, executor.writes);
        assertEquals(0, executor.reads);
        assertEquals(1, delegate.calls);
        assertTrue(delegate.ranInsideTransaction, "the delegate must run while the transaction is active");
        assertFalse(executor.active, "the transaction ends when the call returns");
        assertSame(VIEW, result.transfer());
        assertFalse(result.replayed());
    }

    @Test
    void aDelegateFailureIsRethrownAndNotRetried() {
        CountingExecutor executor = new CountingExecutor();
        IllegalArgumentException failure = new IllegalArgumentException("boom");
        ScriptedUseCase delegate = new ScriptedUseCase(executor, failure);
        TransactionalTransferUseCase decorator = new TransactionalTransferUseCase(delegate, executor);
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class, () -> decorator.transfer(COMMAND));
        assertSame(failure, thrown);
        assertEquals(1, executor.writes);
        assertEquals(1, delegate.calls);
    }

    @Test
    void aBusinessFailureIsNotRetried() {
        CountingExecutor executor = new CountingExecutor();
        ScriptedUseCase delegate = new ScriptedUseCase(executor, new DomainException.InsufficientFunds());
        TransactionalTransferUseCase decorator = new TransactionalTransferUseCase(delegate, executor);
        assertThrows(DomainException.InsufficientFunds.class, () -> decorator.transfer(COMMAND));
        assertEquals(1, executor.writes);
        assertEquals(1, delegate.calls);
    }

    @Test
    void anExecutorFailureReachesTheCallerAndTheDelegateNeverRuns() {
        ScriptedUseCase delegate = new ScriptedUseCase(null);
        TransactionalTransferUseCase decorator = new TransactionalTransferUseCase(delegate, new FailingExecutor());
        IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> decorator.transfer(COMMAND));
        assertEquals("cannot begin a transaction", thrown.getMessage());
        assertEquals(0, delegate.calls);
    }

    @Test
    void anIdempotencyRaceIsRetriedOnceInANewTransaction() {
        CountingExecutor executor = new CountingExecutor();
        ScriptedUseCase delegate = new ScriptedUseCase(executor, new IdempotencyRaceException(new RuntimeException("unique")));
        TransferMoneyUseCase.Result result = new TransactionalTransferUseCase(delegate, executor).transfer(COMMAND);
        assertEquals(2, executor.writes, "the failed transaction ended before the second one began");
        assertEquals(2, delegate.calls);
        assertTrue(delegate.ranInsideTransaction, "the retry also runs inside a transaction");
        assertSame(VIEW, result.transfer());
    }

    @Test
    void aSecondRaceIsNotRetriedAgain() {
        CountingExecutor executor = new CountingExecutor();
        ScriptedUseCase delegate = new ScriptedUseCase(executor,
                new IdempotencyRaceException(new RuntimeException("first")),
                new IdempotencyRaceException(new RuntimeException("second")));
        TransactionalTransferUseCase decorator = new TransactionalTransferUseCase(delegate, executor);
        assertThrows(IdempotencyRaceException.class, () -> decorator.transfer(COMMAND));
        assertEquals(2, executor.writes);
        assertEquals(2, delegate.calls);
    }

    @Test
    void theAuditRunsInsideOneReadOnlyTransaction() {
        CountingExecutor executor = new CountingExecutor();
        AuditUseCase.Summary expected = new AuditUseCase.Summary(2, 200_000, 200_000, true, 0, 0);
        boolean[] inside = new boolean[1];
        AuditUseCase delegate = () -> {
            inside[0] = executor.active;
            return expected;
        };
        AuditUseCase.Summary summary = new TransactionalAuditUseCase(delegate, executor).summary();
        assertSame(expected, summary);
        assertTrue(inside[0], "the audit must read inside the transaction");
        assertEquals(1, executor.reads);
        assertEquals(0, executor.writes);
    }

    @Test
    void anAuditFailureOfTheExecutorReachesTheCaller() {
        AuditUseCase delegate = () -> {
            throw new AssertionError("must not run");
        };
        TransactionalAuditUseCase decorator = new TransactionalAuditUseCase(delegate, new FailingExecutor());
        assertThrows(IllegalStateException.class, decorator::summary);
    }
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/domain/TransferPolicyPlainTest.java`

`````java
package com.senior.pocketbank.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Plain JUnit test of the domain policy (no Spring, no fakes needed: the rules are static and pure). It is the cheapest
 * kind of test of the hexagonal variant, and the reason the domain has no framework import. GENERATED / NOT EXECUTED.
 */
class TransferPolicyPlainTest {

    @Test
    void amountBoundsAreInclusive() {
        TransferPolicy.requireAmountInRange(1L);
        TransferPolicy.requireAmountInRange(100_000_000L);
        for (long bad : new long[] {0L, -1L, 100_000_001L, Long.MIN_VALUE, Long.MAX_VALUE}) {
            assertThrows(DomainException.InvalidAmount.class, () -> TransferPolicy.requireAmountInRange(bad), "amount " + bad);
        }
    }

    @Test
    void sameAccountIsRefused() {
        TransferPolicy.requireDistinctAccounts("ACC-A", "ACC-B");
        assertThrows(DomainException.SameAccount.class, () -> TransferPolicy.requireDistinctAccounts("ACC-A", "ACC-A"));
    }

    @Test
    void accountIdFormat() {
        assertTrue(TransferPolicy.isValidAccountId("ACC-A"));
        assertTrue(TransferPolicy.isValidAccountId("a"));
        assertTrue(TransferPolicy.isValidAccountId("A".repeat(32)));
        assertFalse(TransferPolicy.isValidAccountId("A".repeat(33)));
        assertFalse(TransferPolicy.isValidAccountId(""));
        assertFalse(TransferPolicy.isValidAccountId("bad_id"));
        assertFalse(TransferPolicy.isValidAccountId("ACC A"));
        assertFalse(TransferPolicy.isValidAccountId("ACC-A\n"));
        assertFalse(TransferPolicy.isValidAccountId(null));
        assertThrows(DomainException.InvalidAccountId.class, () -> TransferPolicy.requireValidAccountId("bad_id"));
    }

    @Test
    void transferIdFormat() {
        assertEquals("TRF-000001", TransferPolicy.formatTransferId(1));
        assertEquals("TRF-000042", TransferPolicy.formatTransferId(42));
        assertEquals("TRF-999999", TransferPolicy.formatTransferId(999_999));
        assertTrue(TransferPolicy.isValidTransferId("TRF-000001"));
        for (String bad : new String[] {"abc", "TRF-12345", "TRF-1234567", "trf-000001", "TRF-00000a", "", null}) {
            assertFalse(TransferPolicy.isValidTransferId(bad), "id " + bad);
        }
    }

    @Test
    void idempotencyKeyIsRequiredThenValidated() {
        assertThrows(DomainException.IdempotencyKeyRequired.class, () -> TransferPolicy.requireIdempotencyKey(null));
        TransferPolicy.requireIdempotencyKey("exactly8");
        TransferPolicy.requireIdempotencyKey("k".repeat(64));
        TransferPolicy.requireIdempotencyKey("A.b_c-1234");
        for (String bad : new String[] {"short77", "k".repeat(65), "has space key", "bad/slash/key1", "semi;colon;key1", ""}) {
            assertThrows(DomainException.InvalidIdempotencyKey.class, () -> TransferPolicy.requireIdempotencyKey(bad),
                    "key '" + bad + "'");
        }
    }

    @Test
    void transferOfExactlyTheBalanceIsAllowedOneMoreIsNot() {
        Account account = new Account("ACC-A", "Asha Rao", 5_000L, 5_000L);
        TransferPolicy.requireFunds(account, 5_000L);
        assertThrows(DomainException.InsufficientFunds.class, () -> TransferPolicy.requireFunds(account, 5_001L));
    }

    @Test
    void debitAndCreditProduceNewValuesAndLeaveTheInputsAlone() {
        Account from = new Account("ACC-A", "Asha Rao", 100_000L, 100_000L);
        Account to = new Account("ACC-B", "Bala Iyer", 100_000L, 100_000L);
        Account debited = TransferPolicy.debit(from, 10_000L);
        Account credited = TransferPolicy.credit(to, 10_000L);
        assertEquals(90_000L, debited.balanceMinor());
        assertEquals(110_000L, credited.balanceMinor());
        assertEquals(100_000L, from.balanceMinor(), "records are immutable");
        assertEquals(100_000L, debited.openingMinor(), "the opening balance never changes");
        assertEquals("Asha Rao", debited.holder());
    }

    @Test
    void requestHashIsStableHexAndSensitiveToEveryPart() {
        String hash = TransferPolicy.requestHash("ACC-A", "ACC-B", 10_000L);
        assertEquals(64, hash.length());
        assertTrue(hash.matches("[0-9a-f]{64}"), "lower-case hex: " + hash);
        assertEquals(hash, TransferPolicy.requestHash("ACC-A", "ACC-B", 10_000L));
        assertNotEquals(hash, TransferPolicy.requestHash("ACC-A", "ACC-B", 10_001L));
        assertNotEquals(hash, TransferPolicy.requestHash("ACC-B", "ACC-A", 10_000L));
        assertNotEquals(hash, TransferPolicy.requestHash("ACC-A", "ACC-C", 10_000L));
    }

    @Test
    void fixtureHasTwoAccountsWithAConstantTotal() {
        var accounts = Fixture.accounts();
        assertEquals(2, accounts.size());
        assertEquals("ACC-A", accounts.get(0).id());
        assertEquals("Asha Rao", accounts.get(0).holder());
        assertEquals("ACC-B", accounts.get(1).id());
        assertEquals("Bala Iyer", accounts.get(1).holder());
        assertEquals(200_000L, accounts.stream().mapToLong(Account::balanceMinor).sum());
        assertEquals(200_000L, accounts.stream().mapToLong(Account::openingMinor).sum());
    }

    @Test
    void ledgerEntryFactoriesUseTheBalanceAfterTheChange() {
        Account debited = new Account("ACC-A", "Asha Rao", 90_000L, 100_000L);
        Account credited = new Account("ACC-B", "Bala Iyer", 110_000L, 100_000L);
        LedgerEntry debit = LedgerEntry.debit("TRF-000001", debited, 10_000L);
        LedgerEntry credit = LedgerEntry.credit("TRF-000001", credited, 10_000L);
        assertEquals(LedgerEntry.Direction.DEBIT, debit.direction());
        assertEquals("ACC-A", debit.accountId());
        assertEquals(90_000L, debit.balanceAfterMinor());
        assertEquals(LedgerEntry.Direction.CREDIT, credit.direction());
        assertEquals("ACC-B", credit.accountId());
        assertEquals(110_000L, credit.balanceAfterMinor());
        assertEquals(10_000L, credit.amountMinor());
    }
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/domain/probe/CycleDomainSide.java`

`````java
package com.senior.pocketbank.domain.probe;

import com.senior.pocketbank.application.probe.CycleApplicationSide;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Together with {@link CycleApplicationSide} violates rule
 * R10 "no cycles between the top-level packages": the domain slice points at the application slice and back.
 */
public final class CycleDomainSide {

    @SuppressWarnings("unused")
    private CycleApplicationSide other;
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/domain/probe/DomainUsesApplication.java`

`````java
package com.senior.pocketbank.domain.probe;

import com.senior.pocketbank.application.service.TransferMoneyService;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R1 "domain depends only on java.. and the
 * domain itself": a domain class that holds an application service.
 */
final class DomainUsesApplication {

    @SuppressWarnings("unused")
    private TransferMoneyService service;
}
`````

## `variants/hexagonal/src/test/java/com/senior/pocketbank/domain/probe/DomainUsesSql.java`

`````java
package com.senior.pocketbank.domain.probe;

import java.sql.Connection;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R3 "domain and application have no
 * org.springframework, jakarta or java.sql dependency": a domain class that holds a JDBC connection. R1 does NOT report
 * it (java.sql is inside {@code java..}), which is exactly why R3 exists as a rule of its own.
 */
final class DomainUsesSql {

    @SuppressWarnings("unused")
    private Connection connection;
}
`````

## `variants/layered/src/test/java/com/senior/pocketbank/ArchitectureRules.java`

`````java
package com.senior.pocketbank;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;
import com.tngtech.archunit.library.Architectures;
import com.tngtech.archunit.library.dependencies.SlicesRuleDefinition;

/**
 * The architecture rules of the LAYERED variant as static factories (role: shared helper, not a test). The same rule
 * object runs against the production classes in {@code ArchitectureTest} and against a deliberately violating probe class
 * in {@code ArchitectureViolationProbeTest}, which proves that the rule can fail.
 *
 * <p>Package patterns are fully qualified on purpose: {@code ..web..} would also match {@code org.springframework.web},
 * and ArchUnit matches dependency TARGETS by name too.
 *
 * <p>What the rules say about layered code: the dependencies point downward (web, service, repository), the model is
 * passive and free of Spring, and NOTHING forbids the service layer from importing Spring or the repository's concrete
 * classes. That absence is the finding of the week, visible in {@code tools/Compare.java} as framework imports inside the
 * service layer.
 *
 * <p>ArchUnit checks static class-file dependencies only (known defect 7): reflection, bean wiring by name, SQL text and
 * runtime proxies are invisible to it. UNVERIFIED (C-02): the ArchUnit 1.4.1 API names used here.
 */
public final class ArchitectureRules {

    /** The base package of the production code. */
    public static final String ROOT = "com.senior.pocketbank";

    private static final String WEB = ROOT + ".web..";
    private static final String SERVICE = ROOT + ".service..";
    private static final String REPOSITORY = ROOT + ".repository..";
    private static final String MODEL = ROOT + ".model..";
    private static final String CONFIG = ROOT + ".config..";

    private ArchitectureRules() {
    }

    /** The production classes only: the probe classes and every test class are excluded. */
    public static JavaClasses productionClasses() {
        return new ClassFileImporter().withImportOption(new ImportOption.DoNotIncludeTests()).importPackages(ROOT);
    }

    /**
     * Rule 1: the layers and who may access whom. Web is accessed by nobody; service by web (and the config beans that
     * implement its fault seam); repository only by service; model by everybody. Layers are optional so that a probe run,
     * which imports only a few classes, does not fail because a layer is empty.
     */
    public static ArchRule layeredDependenciesPointDownward() {
        return Architectures.layeredArchitecture().consideringAllDependencies()
                .optionalLayer("Web").definedBy(WEB)
                .optionalLayer("Service").definedBy(SERVICE)
                .optionalLayer("Repository").definedBy(REPOSITORY)
                .optionalLayer("Model").definedBy(MODEL)
                .optionalLayer("Config").definedBy(CONFIG)
                .whereLayer("Web").mayNotBeAccessedByAnyLayer()
                .whereLayer("Config").mayOnlyBeAccessedByLayers("Web")
                .whereLayer("Service").mayOnlyBeAccessedByLayers("Web", "Config")
                .whereLayer("Repository").mayOnlyBeAccessedByLayers("Service")
                .whereLayer("Model").mayOnlyBeAccessedByLayers("Web", "Service", "Repository", "Config")
                .as("Layered architecture: web -> service -> repository, model and config at the edges")
                .because("classic n-tier code depends downward only, a lower layer must not know the layer above it");
    }

    /** Rule 2: the web layer talks to the service layer, never to the repositories directly. */
    public static ArchRule webMustNotDependOnRepository() {
        return ArchRuleDefinition.noClasses().that().resideInAPackage(WEB)
                .should().dependOnClassesThat().resideInAPackage(REPOSITORY)
                .as("Web classes must not depend on repository classes")
                .because("a controller that reads tables skips the business rules and the transaction of the service layer");
    }

    /** Rule 3: nothing below the web layer knows the web layer. */
    public static ArchRule repositoryAndModelMustNotDependOnWeb() {
        return ArchRuleDefinition.noClasses().that().resideInAnyPackage(REPOSITORY, MODEL)
                .should().dependOnClassesThat().resideInAPackage(WEB)
                .as("Repository and model classes must not depend on web classes")
                .because("data access and passive data must be usable without HTTP types");
    }

    /** Rule 4: no cycles between the layer packages (web, service, repository, model, config). */
    public static ArchRule layerPackagesAreFreeOfCycles() {
        return SlicesRuleDefinition.slices().matching(ROOT + ".(*)..")
                .should().beFreeOfCycles()
                .as("The layer packages are free of cycles")
                .because("a cycle between layers means neither can be understood, changed or tested without the other");
    }

    /** Rule 5: the model stays passive, it does not import Spring. */
    public static ArchRule modelMustNotDependOnSpring() {
        return ArchRuleDefinition.noClasses().that().resideInAPackage(MODEL)
                .should().dependOnClassesThat().resideInAPackage("org.springframework..")
                .as("Model classes must not depend on org.springframework")
                .because("the layered variant keeps its model passive; the service and repository layers DO depend on Spring");
    }
}
`````

## `variants/layered/src/test/java/com/senior/pocketbank/ArchitectureTest.java`

`````java
package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClasses;

/**
 * Runs the layered variant's architecture rules against the PRODUCTION classes (role: architecture test; no Spring
 * context, no database, so it runs offline). Each rule has its own test method so that the count is visible. The rules
 * themselves live in {@link ArchitectureRules}; {@link ArchitectureViolationProbeTest} proves that each of them can fail.
 *
 * <p>The two guard tests make sure the rules are not vacuous: the import really contains the production classes and does
 * not contain the test-only probe classes. UNVERIFIED (C-02): the ArchUnit API names.
 */
class ArchitectureTest {

    private static JavaClasses production;

    @BeforeAll
    static void importProduction() {
        production = ArchitectureRules.productionClasses();
    }

    @Test
    void guardProductionClassesAreImported() {
        assertTrue(production.contain("com.senior.pocketbank.service.TransferService"), "TransferService imported");
        assertTrue(production.contain("com.senior.pocketbank.web.TransferController"), "TransferController imported");
        assertTrue(production.contain("com.senior.pocketbank.repository.AccountRepository"), "AccountRepository imported");
        assertTrue(production.contain("com.senior.pocketbank.model.Account"), "Account imported");
        assertTrue(production.contain("com.senior.pocketbank.config.LabFaultPoint"), "LabFaultPoint imported");
    }

    @Test
    void guardProbeClassesAreNotInTheProductionImport() {
        assertFalse(production.contain("com.senior.pocketbank.web.probe.WebUsesRepositoryProbe"), "web probe excluded");
        assertFalse(production.contain("com.senior.pocketbank.service.probe.ServiceUsesWebProbe"), "service probe excluded");
        assertFalse(production.contain("com.senior.pocketbank.model.probe.ModelUsesSpringProbe"), "model probe excluded");
    }

    @Test
    void layersDependDownwardOnly() {
        ArchitectureRules.layeredDependenciesPointDownward().check(production);
    }

    @Test
    void webDoesNotDependOnRepository() {
        ArchitectureRules.webMustNotDependOnRepository().check(production);
    }

    @Test
    void repositoryAndModelDoNotDependOnWeb() {
        ArchitectureRules.repositoryAndModelMustNotDependOnWeb().check(production);
    }

    @Test
    void layerPackagesHaveNoCycles() {
        ArchitectureRules.layerPackagesAreFreeOfCycles().check(production);
    }

    @Test
    void modelDoesNotDependOnSpring() {
        ArchitectureRules.modelMustNotDependOnSpring().check(production);
    }
}
`````

## `variants/layered/src/test/java/com/senior/pocketbank/ArchitectureViolationProbeTest.java`

`````java
package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.senior.pocketbank.model.probe.ModelUsesSpringProbe;
import com.senior.pocketbank.repository.probe.CycleRepositoryProbe;
import com.senior.pocketbank.repository.probe.RepositoryUsesWebProbe;
import com.senior.pocketbank.service.probe.CycleServiceProbe;
import com.senior.pocketbank.service.probe.ServiceUsesWebProbe;
import com.senior.pocketbank.web.ApiError;
import com.senior.pocketbank.web.probe.WebUsesRepositoryProbe;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Proves that every architecture rule can FAIL (role: probe test; no Spring context, no database). Each test runs ONE rule
 * of {@link ArchitectureRules} against ONE deliberately violating test-only class from a {@code probe} package and expects
 * an {@link AssertionError} that names the probe. A rule that never fails on a violation would be decoration.
 *
 * <p>The probes are imported class by class, not by package, because a layered-architecture rule evaluates the classes
 * that are ACCESSED (the layer's members), so the accessed production class {@link ApiError} must be part of the import
 * for the layered probe; for the {@code noClasses()} rules the target needs no import, ArchUnit matches it by name.
 * The production rules never see the probes ({@code ImportOption.DoNotIncludeTests}).
 * UNVERIFIED (C-02): the ArchUnit API names and the exact text of violation messages (the tests only look for "Probe").
 */
class ArchitectureViolationProbeTest {

    private static JavaClasses classes(Class<?>... classes) {
        return new ClassFileImporter().importClasses(classes);
    }

    private static void assertViolated(ArchRule rule, JavaClasses probe, String reason) {
        AssertionError error = assertThrows(AssertionError.class, () -> rule.check(probe), reason);
        assertTrue(error.getMessage().contains("Probe"),
                reason + ": the violation message must name a probe class but was: " + error.getMessage());
    }

    @Test
    void layeredRuleFailsWhenServiceUsesWeb() {
        assertViolated(ArchitectureRules.layeredDependenciesPointDownward(),
                classes(ServiceUsesWebProbe.class, ApiError.class), "service -> web");
    }

    @Test
    void webToRepositoryRuleFailsWhenWebUsesARepository() {
        assertViolated(ArchitectureRules.webMustNotDependOnRepository(),
                classes(WebUsesRepositoryProbe.class), "web -> repository");
    }

    @Test
    void repositoryAndModelToWebRuleFailsWhenRepositoryUsesWeb() {
        assertViolated(ArchitectureRules.repositoryAndModelMustNotDependOnWeb(),
                classes(RepositoryUsesWebProbe.class), "repository -> web");
    }

    @Test
    void cycleRuleFailsWhenServiceAndRepositoryDependOnEachOther() {
        assertViolated(ArchitectureRules.layerPackagesAreFreeOfCycles(),
                classes(CycleServiceProbe.class, CycleRepositoryProbe.class), "service <-> repository");
    }

    @Test
    void modelSpringRuleFailsWhenModelUsesSpring() {
        assertViolated(ArchitectureRules.modelMustNotDependOnSpring(),
                classes(ModelUsesSpringProbe.class), "model -> org.springframework");
    }
}
`````

## `variants/layered/src/test/java/com/senior/pocketbank/VariantContractTest.java`

`````java
package com.senior.pocketbank;

import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.senior.pocketbank.contract.ContractSuite;

/**
 * Runs the shared black-box contract suite against the LAYERED variant (role: variant contract run). The server is the
 * real application on a random port with {@code pocketbank.persistence=jdbc} and lab mode on.
 *
 * <p>Unlike the other variants this class cannot run offline: the layered variant has no memory adapter, so the suite
 * needs the real PostgreSQL of {@code scripts/db-up.sh} on 127.0.0.1:20605. It is skipped unless the environment variable
 * {@code PB_DB_PASSWORD} is set (the password is read by the application from the environment only; no secret is in this
 * file). The Spring context uses the same properties as the other database tests of this variant, so it is cached.
 * GENERATED / NOT EXECUTED.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"pocketbank.persistence=jdbc", "pocketbank.lab.enabled=true"})
@EnabledIfEnvironmentVariable(named = "PB_DB_PASSWORD", matches = ".+")
class VariantContractTest extends ContractSuite {

    @LocalServerPort
    int port;

    @Override
    protected String baseUrl() {
        return "http://127.0.0.1:" + port;
    }

    @Override
    protected String expectedVariant() {
        return "layered";
    }
}
`````

## `variants/layered/src/test/java/com/senior/pocketbank/config/PocketBankPropertiesPlainTest.java`

`````java
package com.senior.pocketbank.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Plain tests of the defaults of {@link PocketBankProperties} (no Spring context, no framework import in this file). The
 * binding itself is Spring's; what is tested is what this variant adds: the defaults for absent properties.
 */
class PocketBankPropertiesPlainTest {

    @Test
    void absentPropertiesGetTheDefaults() {
        PocketBankProperties properties = new PocketBankProperties(null, null);
        assertEquals("jdbc", properties.persistence());
        assertFalse(properties.lab().enabled(), "the lab is off by default");
    }

    @Test
    void explicitValuesAreKept() {
        PocketBankProperties properties = new PocketBankProperties("memory", new PocketBankProperties.Lab(true));
        assertEquals("memory", properties.persistence(), "refusing memory is the job of StartupChecks, not of the record");
        assertTrue(properties.lab().enabled());
    }

    @Test
    void aBlankPersistenceIsNotSilentlyReplaced() {
        PocketBankProperties properties = new PocketBankProperties(" ", null);
        assertEquals(" ", properties.persistence(), "StartupChecks must see the blank value and refuse it");
    }
}
`````

## `variants/layered/src/test/java/com/senior/pocketbank/model/probe/ModelUsesSpringProbe.java`

`````java
package com.senior.pocketbank.model.probe;

import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * PROBE, never instantiated and never a Spring bean. Violates the rule "model classes must not depend on
 * org.springframework" ({@code ArchitectureRules.modelMustNotDependOnSpring}): a passive model class that holds a
 * {@code JdbcClient} is no longer passive. Used only by {@code ArchitectureViolationProbeTest}.
 */
public final class ModelUsesSpringProbe {

    private JdbcClient client;

    /** Returns the Spring type, so that the field is used. */
    public JdbcClient client() {
        return client;
    }
}
`````

## `variants/layered/src/test/java/com/senior/pocketbank/repository/JdbcAdapterTest.java`

`````java
package com.senior.pocketbank.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.pocketbank.config.LabFaultPoint;
import com.senior.pocketbank.model.Account;
import com.senior.pocketbank.model.Direction;
import com.senior.pocketbank.model.IdempotencyRaceException;
import com.senior.pocketbank.model.LedgerEntry;
import com.senior.pocketbank.model.LedgerTotals;
import com.senior.pocketbank.model.TransferRecord;
import com.senior.pocketbank.service.AccountService;
import com.senior.pocketbank.service.FailurePoint;

/**
 * Tests of the three concrete repositories and the schema against the REAL PostgreSQL database (role: JDBC adapter
 * test of the data layer). Skipped unless the environment variable {@code PB_DB_PASSWORD} is set; it needs the database
 * of {@code scripts/db-up.sh} on 127.0.0.1:20605 and the schema {@code pb_layered}.
 *
 * <p>Why a database is needed in this variant: the repositories are concrete classes over a {@code JdbcClient}, there
 * is no interface and no in-memory implementation, so the only honest test is the real one. The Spring context is the
 * same as in {@code VariantContractTest} (same properties), so it is created once and cached.
 * GENERATED / NOT EXECUTED.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"pocketbank.persistence=jdbc", "pocketbank.lab.enabled=true"})
@EnabledIfEnvironmentVariable(named = "PB_DB_PASSWORD", matches = ".+")
class JdbcAdapterTest {

    private static final Instant WHEN = Instant.parse("2026-01-01T00:00:00Z");

    @Autowired
    private AccountRepository accounts;
    @Autowired
    private TransferRepository transfers;
    @Autowired
    private LedgerRepository ledger;
    @Autowired
    private AccountService accountService;
    @Autowired
    private LabFaultPoint faultPoint;
    @Autowired
    private PlatformTransactionManager transactionManager;

    @BeforeEach
    void resetFixture() {
        accountService.resetFixture();
        faultPoint.setFailureAt(FailurePoint.NONE);
    }

    @AfterEach
    void disarm() {
        faultPoint.setFailureAt(FailurePoint.NONE);
    }

    private TransferRecord sample(String id, String key) {
        return new TransferRecord(id, key, "hash-" + key, "ACC-A", "ACC-B", 10000L, 90000L, 110000L, WHEN);
    }

    @Test
    void theSchemaIsAppliedAndTheFixtureIsSeeded() {
        List<Account> all = accounts.findAll();
        assertEquals(2, all.size());
        assertEquals(new Account("ACC-A", "Asha Rao", 100000L, 100000L), all.get(0));
        assertEquals(new Account("ACC-B", "Bala Iyer", 100000L, 100000L), all.get(1));
        assertEquals(0L, transfers.count());
        assertEquals(0L, ledger.count());
    }

    @Test
    void lockForUpdateReturnsTheRowsInAscendingIdOrderWhicheverWayTheArgumentsAreGiven() {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        List<String> forward = tx.execute(status ->
                accounts.lockForUpdate("ACC-A", "ACC-B").stream().map(Account::id).toList());
        List<String> backward = tx.execute(status ->
                accounts.lockForUpdate("ACC-B", "ACC-A").stream().map(Account::id).toList());
        assertEquals(List.of("ACC-A", "ACC-B"), forward);
        assertEquals(List.of("ACC-A", "ACC-B"), backward, "the statement orders the rows, so the locks are taken ascending");
    }

    @Test
    void lockForUpdateOmitsAccountsThatDoNotExist() {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        List<String> ids = tx.execute(status ->
                accounts.lockForUpdate("ACC-A", "ACC-Z").stream().map(Account::id).toList());
        assertEquals(List.of("ACC-A"), ids);
    }

    @Test
    void aTransferRowIsStoredAndReadBackByKeyAndById() {
        String id = transfers.nextId();
        assertEquals("TRF-000001", id, "the sequence restarts at 1 after the reset");
        TransferRecord record = sample(id, "adapter-key-0001");
        transfers.insert(record);
        assertEquals(Optional.of(record), transfers.findByKey("adapter-key-0001"));
        assertEquals(Optional.of(record), transfers.findById(id));
        assertEquals(Optional.empty(), transfers.findByKey("adapter-key-9999"));
        assertEquals(1L, transfers.count());
    }

    @Test
    void theSecondInsertWithTheSameIdempotencyKeyRaisesTheRaceException() {
        transfers.insert(sample(transfers.nextId(), "adapter-key-0002"));
        TransferRecord duplicate = sample(transfers.nextId(), "adapter-key-0002");
        assertThrows(IdempotencyRaceException.class, () -> transfers.insert(duplicate));
        assertEquals(1L, transfers.count(), "the losing insert stored nothing");
    }

    @Test
    void aDuplicateTransferIdIsNotMistakenForAnIdempotencyRace() {
        String id = transfers.nextId();
        transfers.insert(sample(id, "adapter-key-0003"));
        RuntimeException e = assertThrows(RuntimeException.class, () -> transfers.insert(sample(id, "adapter-key-0004")));
        assertFalse(e instanceof IdempotencyRaceException, "a primary key violation must stay an error");
        assertTrue(e instanceof DuplicateKeyException, "but it is still reported as a duplicate key: " + e.getClass());
    }

    @Test
    void ledgerLinesAreReadOldestFirstAndTotalledPerAccount() {
        String id = transfers.nextId();
        transfers.insert(sample(id, "adapter-key-0005"));
        ledger.insert(id, "ACC-A", Direction.DEBIT, 10000L, 90000L);
        ledger.insert(id, "ACC-B", Direction.CREDIT, 10000L, 110000L);

        List<LedgerEntry> a = ledger.findByAccount("ACC-A");
        assertEquals(List.of(new LedgerEntry(id, Direction.DEBIT, 10000L, 90000L)), a);
        assertEquals(List.of(new LedgerEntry(id, Direction.CREDIT, 10000L, 110000L)), ledger.findByAccount("ACC-B"));
        assertEquals(2L, ledger.count());

        List<LedgerTotals> totals = ledger.totalsByAccount();
        assertEquals(2, totals.size());
        for (LedgerTotals t : totals) {
            if (t.accountId().equals("ACC-A")) {
                assertEquals(new LedgerTotals("ACC-A", 0L, 10000L), t);
            } else {
                assertEquals(new LedgerTotals("ACC-B", 10000L, 0L), t);
            }
        }
    }

    @Test
    void theResetClearsTheTablesRestoresTheBalancesAndRestartsTheSequence() {
        String id = transfers.nextId();
        transfers.insert(sample(id, "adapter-key-0006"));
        ledger.insert(id, "ACC-A", Direction.DEBIT, 10000L, 90000L);
        accounts.updateBalance("ACC-A", 90000L);

        int count = accountService.resetFixture();

        assertEquals(2, count);
        assertEquals(0L, transfers.count());
        assertEquals(0L, ledger.count());
        assertEquals(100000L, accounts.findById("ACC-A").orElseThrow().balanceMinor());
        assertEquals("TRF-000001", transfers.nextId());
    }

    @Test
    void theTableRefusesANegativeBalance() {
        assertThrows(DataIntegrityViolationException.class, () -> accounts.updateBalance("ACC-A", -1L));
        assertEquals(100000L, accounts.findById("ACC-A").orElseThrow().balanceMinor());
        assertNotNull(accounts.findById("ACC-B").orElse(null));
    }
}
`````

## `variants/layered/src/test/java/com/senior/pocketbank/repository/SchemaScriptPlainTest.java`

`````java
package com.senior.pocketbank.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Plain tests of the statement splitter that applies {@code db/schema.sql} and of the shipped schema file itself (no
 * database, no Spring context, no framework import in this file).
 */
class SchemaScriptPlainTest {

    @Test
    void fullLineCommentsAreDroppedAndStatementsAreSplitAtSemicolons() {
        String script = "-- header; with a semicolon\nCREATE TABLE a (x int);\n\n-- between\nCREATE TABLE b (y int);\n";
        assertEquals(List.of("CREATE TABLE a (x int)", "CREATE TABLE b (y int)"), SchemaInitializer.splitStatements(script));
    }

    @Test
    void blankPiecesAndAMissingFinalSemicolonAreHandled() {
        assertEquals(List.of("SELECT 1", "SELECT 2"), SchemaInitializer.splitStatements(";;\nSELECT 1;\n;\nSELECT 2"));
        assertEquals(List.of(), SchemaInitializer.splitStatements("-- only a comment\n\n"));
    }

    @Test
    void theShippedSchemaHasThreeTablesAndTheSequenceInDependencyOrder() throws Exception {
        String script;
        try (InputStream in = SchemaScriptPlainTest.class.getClassLoader().getResourceAsStream("db/schema.sql")) {
            assertNotNull(in, "db/schema.sql must be on the classpath");
            script = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        List<String> statements = SchemaInitializer.splitStatements(script);
        assertEquals(4, statements.size(), "accounts, transfers, ledger_entries, transfer_seq");
        assertTrue(statements.get(0).startsWith("CREATE TABLE IF NOT EXISTS accounts"), statements.get(0));
        assertTrue(statements.get(1).startsWith("CREATE TABLE IF NOT EXISTS transfers"), statements.get(1));
        assertTrue(statements.get(2).startsWith("CREATE TABLE IF NOT EXISTS ledger_entries"), statements.get(2));
        assertTrue(statements.get(3).startsWith("CREATE SEQUENCE IF NOT EXISTS transfer_seq"), statements.get(3));
        assertTrue(statements.get(1).contains("idempotency_key"), "the idempotency key column");
        assertTrue(statements.get(1).contains("UNIQUE"), "the unique constraint behind the idempotency key");
    }
}
`````

## `variants/layered/src/test/java/com/senior/pocketbank/repository/UniqueViolationsPlainTest.java`

`````java
package com.senior.pocketbank.repository;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;

import org.junit.jupiter.api.Test;

/**
 * Plain tests of the unique-violation recognition with hand-made {@link SQLException} objects (no database, no Spring
 * context, no framework import in this file). The decision matters: only a violation of the idempotency key may become a
 * replay; every other failure must stay an error.
 */
class UniqueViolationsPlainTest {

    private static final String IDEMPOTENCY_MESSAGE =
            "ERROR: duplicate key value violates unique constraint \"transfers_idempotency_key_key\"";

    @Test
    void aUniqueViolationOfTheIdempotencyKeyIsRecognised() {
        assertTrue(UniqueViolations.isIdempotencyKey(new SQLException(IDEMPOTENCY_MESSAGE, "23505")));
    }

    @Test
    void itIsFoundInsideAWrappedCauseChain() {
        Throwable wrapped = new RuntimeException("PreparedStatementCallback",
                new IllegalStateException("outer", new SQLException(IDEMPOTENCY_MESSAGE, "23505")));
        assertTrue(UniqueViolations.isIdempotencyKey(wrapped));
    }

    @Test
    void aUniqueViolationOfAnotherConstraintIsNotAnIdempotencyRace() {
        SQLException duplicateId = new SQLException(
                "ERROR: duplicate key value violates unique constraint \"transfers_pkey\"", "23505");
        assertFalse(UniqueViolations.isIdempotencyKey(duplicateId));
    }

    @Test
    void aTranslatedMessageThatQuotesTheInsertSqlDoesNotCountWhenTheDriverNamesAnotherConstraint() {
        // Spring's translated message quotes the whole INSERT, which names idempotency_key in its column list.
        SQLException duplicateId = new SQLException(
                "ERROR: duplicate key value violates unique constraint \"transfers_pkey\"", "23505");
        RuntimeException translated = new RuntimeException(
                "PreparedStatementCallback; SQL [INSERT INTO transfers (id, idempotency_key) VALUES (?, ?)]; "
                        + duplicateId.getMessage(), duplicateId);
        assertFalse(UniqueViolations.isIdempotencyKey(translated));
    }

    @Test
    void anotherSqlStateIsNotAnIdempotencyRace() {
        assertFalse(UniqueViolations.isIdempotencyKey(new SQLException(IDEMPOTENCY_MESSAGE, "23503")));
        assertFalse(UniqueViolations.isIdempotencyKey(new SQLException(IDEMPOTENCY_MESSAGE)));
    }

    @Test
    void nullAndUnrelatedExceptionsAreNotRaces() {
        assertFalse(UniqueViolations.isIdempotencyKey(null));
        assertFalse(UniqueViolations.isIdempotencyKey(new IllegalStateException("idempotency_key")));
    }

    @Test
    void aCyclicCauseChainTerminates() {
        RuntimeException first = new RuntimeException("first");
        RuntimeException second = new RuntimeException("second");
        first.initCause(second);
        second.initCause(first);
        assertFalse(UniqueViolations.isIdempotencyKey(first));
    }
}
`````

## `variants/layered/src/test/java/com/senior/pocketbank/repository/probe/CycleRepositoryProbe.java`

`````java
package com.senior.pocketbank.repository.probe;

import com.senior.pocketbank.service.probe.CycleServiceProbe;

/**
 * PROBE, never instantiated and never a Spring bean. The other half of the package cycle with {@link CycleServiceProbe}:
 * a repository-layer class that depends UPWARD on the service package. Violates
 * {@code ArchitectureRules.layerPackagesAreFreeOfCycles}. Used only by {@code ArchitectureViolationProbeTest}.
 */
public final class CycleRepositoryProbe {

    private CycleServiceProbe serviceSide;

    /** Returns the other half of the cycle, so that the field is used. */
    public CycleServiceProbe serviceSide() {
        return serviceSide;
    }
}
`````

## `variants/layered/src/test/java/com/senior/pocketbank/repository/probe/RepositoryUsesWebProbe.java`

`````java
package com.senior.pocketbank.repository.probe;

import com.senior.pocketbank.web.ApiError;

/**
 * PROBE, never instantiated and never a Spring bean. Violates the rule "repository and model classes must not depend on
 * web classes" ({@code ArchitectureRules.repositoryAndModelMustNotDependOnWeb}): data access that knows an HTTP error
 * type cannot be used without the web layer. Used only by {@code ArchitectureViolationProbeTest}.
 */
public final class RepositoryUsesWebProbe {

    private ApiError error;

    /** Returns the web type, so that the field is used. */
    public ApiError error() {
        return error;
    }
}
`````

## `variants/layered/src/test/java/com/senior/pocketbank/service/IdempotencyHasherPlainTest.java`

`````java
package com.senior.pocketbank.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

import org.junit.jupiter.api.Test;

/**
 * Plain tests of {@link IdempotencyHasher}: no Spring context, no database, no framework import in this file.
 *
 * <p>Honest scope for the layered variant: this is one of the few business pieces that can be tested this way. The
 * transfer rules live in {@code TransferService}, which cannot be created without a {@code JdbcClient}; they are tested
 * against a real database in {@code TransferServiceJdbcAdapterTest} (skipped without {@code PB_DB_PASSWORD}) and by the
 * shared contract suite.
 */
class IdempotencyHasherPlainTest {

    @Test
    void sha256OfAbcMatchesTheKnownVector() {
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                IdempotencyHasher.sha256Hex("abc"));
    }

    @Test
    void sha256OfTheEmptyTextMatchesTheKnownVector() {
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                IdempotencyHasher.sha256Hex(""));
    }

    @Test
    void requestHashIsTheSha256OfFromToAmountJoinedByPipes() throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        String expected = HexFormat.of().formatHex(digest.digest("ACC-A|ACC-B|10000".getBytes(StandardCharsets.UTF_8)));
        assertEquals(expected, IdempotencyHasher.hash("ACC-A", "ACC-B", 10000L));
    }

    @Test
    void requestHashIs64LowerCaseHexCharactersAndStable() {
        String first = IdempotencyHasher.hash("ACC-A", "ACC-B", 10000L);
        assertTrue(first.matches("[0-9a-f]{64}"), "64 lower-case hex characters but was " + first);
        assertEquals(first, IdempotencyHasher.hash("ACC-A", "ACC-B", 10000L), "the same request gives the same hash");
    }

    @Test
    void anyDifferenceInTheRequestChangesTheHash() {
        String base = IdempotencyHasher.hash("ACC-A", "ACC-B", 10000L);
        assertNotEquals(base, IdempotencyHasher.hash("ACC-A", "ACC-B", 10001L), "amount");
        assertNotEquals(base, IdempotencyHasher.hash("ACC-B", "ACC-A", 10000L), "direction");
        assertNotEquals(base, IdempotencyHasher.hash("ACC-A", "ACC-C", 10000L), "destination");
        assertNotEquals(base, IdempotencyHasher.hash("ACC-C", "ACC-B", 10000L), "source");
    }
}
`````

## `variants/layered/src/test/java/com/senior/pocketbank/service/StartupChecksPlainTest.java`

`````java
package com.senior.pocketbank.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.UnaryOperator;

import org.junit.jupiter.api.Test;

/**
 * Plain tests of the startup refusal rules with a hand-written environment (a map behind a lookup function: no Spring
 * context, no framework import in this file). The password used here is a random value made at test time, so no secret
 * literal exists in the source.
 */
class StartupChecksPlainTest {

    private final String password = UUID.randomUUID().toString();

    /** An environment built from key/value pairs; a missing key answers null, like an unset property. */
    private static UnaryOperator<String> env(String... keyValues) {
        Map<String, String> map = new HashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            map.put(keyValues[i], keyValues[i + 1]);
        }
        return map::get;
    }

    private UnaryOperator<String> valid() {
        return env("pocketbank.persistence", "jdbc", "spring.datasource.password", password,
                "server.address", "127.0.0.1");
    }

    private static IllegalStateException refused(UnaryOperator<String> environment) {
        return assertThrows(IllegalStateException.class, () -> StartupChecks.check(environment));
    }

    @Test
    void jdbcWithAPasswordOnLoopbackIsAccepted() {
        assertDoesNotThrow(() -> StartupChecks.check(valid()));
    }

    @Test
    void memoryPersistenceIsRefusedWithAClearMessage() {
        IllegalStateException e = refused(env("pocketbank.persistence", "memory", "spring.datasource.password", password,
                "server.address", "127.0.0.1"));
        assertTrue(e.getMessage().contains("pocketbank.persistence=memory"), e.getMessage());
        assertTrue(e.getMessage().contains("jdbc"), e.getMessage());
    }

    @Test
    void anUnknownPersistenceValueIsRefused() {
        IllegalStateException e = refused(env("pocketbank.persistence", "cassandra", "spring.datasource.password", password,
                "server.address", "127.0.0.1"));
        assertTrue(e.getMessage().contains("unknown"), e.getMessage());
    }

    @Test
    void aMissingOrBlankPersistenceIsRefused() {
        refused(env("spring.datasource.password", password, "server.address", "127.0.0.1"));
        refused(env("pocketbank.persistence", "  ", "spring.datasource.password", password, "server.address", "127.0.0.1"));
    }

    @Test
    void persistenceValuesAreMatchedExactly() {
        refused(env("pocketbank.persistence", "JDBC", "spring.datasource.password", password, "server.address", "127.0.0.1"));
        refused(env("pocketbank.persistence", "jdbc ", "spring.datasource.password", password, "server.address", "127.0.0.1"));
    }

    @Test
    void aBlankOrMissingPasswordIsRefusedAndTheMessageNamesTheEnvironmentVariable() {
        IllegalStateException empty = refused(env("pocketbank.persistence", "jdbc", "spring.datasource.password", "",
                "server.address", "127.0.0.1"));
        assertTrue(empty.getMessage().contains("PB_DB_PASSWORD"), empty.getMessage());
        refused(env("pocketbank.persistence", "jdbc", "spring.datasource.password", "   ", "server.address", "127.0.0.1"));
        refused(env("pocketbank.persistence", "jdbc", "server.address", "127.0.0.1"));
    }

    @Test
    void aRefusalMessageNeverContainsTheConfiguredPassword() {
        IllegalStateException unknown = refused(env("pocketbank.persistence", "cassandra",
                "spring.datasource.password", password, "server.address", "127.0.0.1"));
        IllegalStateException memory = refused(env("pocketbank.persistence", "memory",
                "spring.datasource.password", password, "server.address", "127.0.0.1"));
        IllegalStateException address = refused(env("pocketbank.persistence", "jdbc",
                "spring.datasource.password", password, "server.address", "0.0.0.0"));
        assertFalse(unknown.getMessage().contains(password));
        assertFalse(memory.getMessage().contains(password));
        assertFalse(address.getMessage().contains(password));
    }

    @Test
    void loopbackAddressesAreAccepted() {
        for (String address : new String[] {"127.0.0.1", "127.1.2.3", "localhost", "LOCALHOST", "::1", "[::1]"}) {
            assertDoesNotThrow(() -> StartupChecks.check(env("pocketbank.persistence", "jdbc",
                    "spring.datasource.password", password, "server.address", address)), address);
        }
    }

    @Test
    void nonLoopbackOrMissingAddressesAreRefused() {
        for (String address : new String[] {"0.0.0.0", "192.168.1.5", "10.0.0.1", "example.org", "128.0.0.1", ""}) {
            IllegalStateException e = refused(env("pocketbank.persistence", "jdbc",
                    "spring.datasource.password", password, "server.address", address));
            assertTrue(e.getMessage().contains("loopback"), address + ": " + e.getMessage());
        }
        refused(env("pocketbank.persistence", "jdbc", "spring.datasource.password", password));
    }

    @Test
    void isLoopbackHelper() {
        assertTrue(StartupChecks.isLoopback("127.0.0.1"));
        assertTrue(StartupChecks.isLoopback(" 127.0.0.1 "));
        assertFalse(StartupChecks.isLoopback("1270.0.0.1"));
        assertFalse(StartupChecks.isLoopback(null));
    }
}
`````

## `variants/layered/src/test/java/com/senior/pocketbank/service/TransferServiceJdbcAdapterTest.java`

`````java
package com.senior.pocketbank.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.senior.pocketbank.config.LabFaultPoint;
import com.senior.pocketbank.model.AccountNotFoundException;
import com.senior.pocketbank.model.AuditSummary;
import com.senior.pocketbank.model.Direction;
import com.senior.pocketbank.model.IdempotencyKeyReusedException;
import com.senior.pocketbank.model.IdempotencyRaceException;
import com.senior.pocketbank.model.InjectedFailureException;
import com.senior.pocketbank.model.InsufficientFundsException;
import com.senior.pocketbank.model.LedgerEntry;
import com.senior.pocketbank.model.TransferCommand;
import com.senior.pocketbank.model.TransferNotFoundException;
import com.senior.pocketbank.model.TransferRecord;
import com.senior.pocketbank.model.TransferResult;
import com.senior.pocketbank.repository.TransferRepository;

/**
 * Tests of {@link TransferService} against the REAL PostgreSQL database (role: service test; skipped unless the
 * environment variable {@code PB_DB_PASSWORD} is set and the database of {@code scripts/db-up.sh} answers).
 *
 * <p>Why a database is needed in this variant, honestly: {@code TransferService} depends on three concrete repository
 * classes that need a {@code JdbcClient}, and its rollback is the JDBC transaction behind a declarative
 * {@code @Transactional} proxy. There is no port to fake and no memory adapter, so the rules (lock order, funds,
 * idempotency, rollback) can only be exercised end to end. The inner-ring variants test the same rules in milliseconds
 * with hand-written fakes. The Spring context is shared with {@code VariantContractTest} and {@code JdbcAdapterTest}.
 * GENERATED / NOT EXECUTED.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"pocketbank.persistence=jdbc", "pocketbank.lab.enabled=true"})
@EnabledIfEnvironmentVariable(named = "PB_DB_PASSWORD", matches = ".+")
class TransferServiceJdbcAdapterTest {

    @Autowired
    private TransferService service;
    @Autowired
    private AccountService accountService;
    @Autowired
    private AuditService auditService;
    @Autowired
    private TransferRepository transfers;
    @Autowired
    private LabFaultPoint faultPoint;

    @BeforeEach
    void resetFixture() {
        accountService.resetFixture();
        faultPoint.setFailureAt(FailurePoint.NONE);
    }

    @AfterEach
    void disarm() {
        faultPoint.setFailureAt(FailurePoint.NONE);
    }

    private static TransferCommand command(String key, String from, String to, long amount) {
        return new TransferCommand(key, from, to, amount);
    }

    private long balance(String id) {
        return accountService.get(id).balanceMinor();
    }

    private void assertUntouched(String context) {
        assertEquals(100000L, balance("ACC-A"), context + ": ACC-A");
        assertEquals(100000L, balance("ACC-B"), context + ": ACC-B");
        assertEquals(0L, transfers.count(), context + ": no transfer row");
        assertTrue(accountService.ledger("ACC-A").isEmpty(), context + ": ACC-A ledger empty");
        assertTrue(accountService.ledger("ACC-B").isEmpty(), context + ": ACC-B ledger empty");
        AuditSummary audit = auditService.summary();
        assertTrue(audit.balanced(), context + ": audit balanced");
        assertEquals(0L, audit.transfers(), context + ": audit transfers");
    }

    @Test
    void transferServiceIsADeclarativeTransactionProxy() {
        assertTrue(AopUtils.isAopProxy(service), "@Transactional is applied through a proxy around TransferService");
    }

    @Test
    void theStandardTransferMovesMoneyAndWritesTheStoredRecordAndTwoLedgerLines() {
        TransferResult result = service.transfer(command("service-key-0001", "ACC-A", "ACC-B", 10000L));

        assertFalse(result.replayed());
        TransferRecord record = result.transfer();
        assertEquals("TRF-000001", record.id());
        assertEquals(90000L, record.fromBalanceMinor());
        assertEquals(110000L, record.toBalanceMinor());
        assertEquals(90000L, balance("ACC-A"));
        assertEquals(110000L, balance("ACC-B"));
        assertEquals(List.of(new LedgerEntry("TRF-000001", Direction.DEBIT, 10000L, 90000L)), accountService.ledger("ACC-A"));
        assertEquals(List.of(new LedgerEntry("TRF-000001", Direction.CREDIT, 10000L, 110000L)), accountService.ledger("ACC-B"));
        AuditSummary audit = auditService.summary();
        assertTrue(audit.balanced());
        assertEquals(200000L, audit.totalMinor());
        assertEquals(1L, audit.transfers());
        assertEquals(2L, audit.ledgerEntries());
        assertEquals(record, service.find("TRF-000001"));
    }

    @Test
    void aTransferOfExactlyTheBalanceSucceedsAndOneUnitMoreIsRefused() {
        assertThrows(InsufficientFundsException.class,
                () -> service.transfer(command("service-key-0002", "ACC-A", "ACC-B", 100001L)));
        assertUntouched("insufficient funds");
        service.transfer(command("service-key-0002", "ACC-A", "ACC-B", 100000L));
        assertEquals(0L, balance("ACC-A"));
        assertEquals(200000L, balance("ACC-B"));
    }

    @Test
    void unknownAndIllFormedAccountsAreNotFoundAndNothingChanges() {
        assertThrows(AccountNotFoundException.class, () -> service.transfer(command("service-key-0003", "ACC-Z", "ACC-B", 100L)));
        assertThrows(AccountNotFoundException.class, () -> service.transfer(command("service-key-0003", "ACC-A", "ACC-Z", 100L)));
        assertThrows(AccountNotFoundException.class, () -> service.transfer(command("service-key-0003", "bad_id", "ACC-B", 100L)));
        assertUntouched("unknown accounts");
    }

    @Test
    void aFailureAfterTheDebitRollsEverythingBackAndTheSameKeyWorksAfterwards() {
        faultPoint.setFailureAt(FailurePoint.AFTER_DEBIT);
        assertThrows(InjectedFailureException.class,
                () -> service.transfer(command("service-key-0004", "ACC-A", "ACC-B", 10000L)));
        assertUntouched("after AFTER_DEBIT");

        faultPoint.setFailureAt(FailurePoint.NONE);
        TransferResult retry = service.transfer(command("service-key-0004", "ACC-A", "ACC-B", 10000L));
        assertFalse(retry.replayed(), "no key was stored by the failed attempt");
        assertEquals(90000L, balance("ACC-A"));
    }

    @Test
    void aFailureAfterTheCreditRollsEverythingBackIncludingTheTransferRowAndTheLedger() {
        faultPoint.setFailureAt(FailurePoint.AFTER_CREDIT);
        assertThrows(InjectedFailureException.class,
                () -> service.transfer(command("service-key-0005", "ACC-A", "ACC-B", 10000L)));
        assertUntouched("after AFTER_CREDIT");

        faultPoint.setFailureAt(FailurePoint.NONE);
        TransferResult retry = service.transfer(command("service-key-0005", "ACC-A", "ACC-B", 10000L));
        assertFalse(retry.replayed());
        assertEquals(110000L, balance("ACC-B"));
        assertEquals(1L, transfers.count());
    }

    @Test
    void validationErrorsStillWinOverAnArmedFailure() {
        faultPoint.setFailureAt(FailurePoint.AFTER_DEBIT);
        assertThrows(InsufficientFundsException.class,
                () -> service.transfer(command("service-key-0006", "ACC-A", "ACC-B", 100001L)));
        assertThrows(AccountNotFoundException.class,
                () -> service.transfer(command("service-key-0006", "ACC-Z", "ACC-B", 100L)));
        faultPoint.setFailureAt(FailurePoint.NONE);
        assertUntouched("armed failure and validation errors");
    }

    @Test
    void theSameKeyWithTheSameRequestIsAReplayThatMovesNoMoney() {
        TransferResult first = service.transfer(command("service-key-0007", "ACC-A", "ACC-B", 10000L));
        TransferResult replay = service.transfer(command("service-key-0007", "ACC-A", "ACC-B", 10000L));

        assertFalse(first.replayed());
        assertTrue(replay.replayed());
        assertEquals(first.transfer(), replay.transfer(), "the replay returns the stored record");
        assertEquals(90000L, balance("ACC-A"));
        assertEquals(1L, transfers.count());
        assertEquals(2L, auditService.summary().ledgerEntries());
    }

    @Test
    void aReplayStillAnswersAfterTheAccountWasEmptied() {
        TransferResult first = service.transfer(command("service-key-0008", "ACC-A", "ACC-B", 100000L));
        TransferResult replay = service.transfer(command("service-key-0008", "ACC-A", "ACC-B", 100000L));
        assertTrue(replay.replayed(), "the idempotency lookup comes before the funds check");
        assertEquals(first.transfer(), replay.transfer());
        assertEquals(0L, balance("ACC-A"));
    }

    @Test
    void theSameKeyWithAnotherRequestIsRefusedAndMovesNoMoney() {
        service.transfer(command("service-key-0009", "ACC-A", "ACC-B", 10000L));
        assertThrows(IdempotencyKeyReusedException.class,
                () -> service.transfer(command("service-key-0009", "ACC-A", "ACC-B", 5000L)));
        assertThrows(IdempotencyKeyReusedException.class,
                () -> service.transfer(command("service-key-0009", "ACC-B", "ACC-A", 10000L)));
        assertEquals(90000L, balance("ACC-A"));
        assertEquals(1L, transfers.count());
    }

    @Test
    void findAnswersNotFoundForUnknownAndIllFormedIds() {
        assertThrows(TransferNotFoundException.class, () -> service.find("TRF-999999"));
        assertThrows(TransferNotFoundException.class, () -> service.find("abc"));
    }

    @Test
    void replayAfterRaceReturnsTheWinnersTransferAndRefusesAnotherRequest() {
        TransferResult winner = service.transfer(command("service-key-0010", "ACC-A", "ACC-B", 10000L));

        TransferResult replay = service.replayAfterRace(command("service-key-0010", "ACC-A", "ACC-B", 10000L));
        assertTrue(replay.replayed());
        assertEquals(winner.transfer(), replay.transfer());
        assertThrows(IdempotencyKeyReusedException.class,
                () -> service.replayAfterRace(command("service-key-0010", "ACC-A", "ACC-B", 1L)));
        assertThrows(IllegalStateException.class,
                () -> service.replayAfterRace(command("service-key-0011", "ACC-A", "ACC-B", 1L)),
                "a race without a stored winner is a defect, not a replay");
    }

    @Test
    @Timeout(value = 90, unit = TimeUnit.SECONDS)
    void twoThreadsTransferringInOppositeDirectionsLockInTheSameOrderAndNeverDeadlock() throws Exception {
        int rounds = 25;
        CyclicBarrier together = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<?> forward = pool.submit(() -> runRounds(together, "ACC-A", "ACC-B", "ab", rounds));
            Future<?> backward = pool.submit(() -> runRounds(together, "ACC-B", "ACC-A", "ba", rounds));
            forward.get(60, TimeUnit.SECONDS);
            backward.get(60, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }
        assertEquals(100000L, balance("ACC-A"), "equal opposite transfers cancel out");
        assertEquals(100000L, balance("ACC-B"));
        AuditSummary audit = auditService.summary();
        assertTrue(audit.balanced());
        assertEquals(2L * rounds, audit.transfers());
    }

    @Test
    @Timeout(value = 90, unit = TimeUnit.SECONDS)
    void parallelRequestsWithTheSameKeyExecuteExactlyOnceAndTheRestAreReplays() throws Exception {
        int threads = 4;
        CyclicBarrier together = new CyclicBarrier(threads);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        List<TransferResult> results = new ArrayList<>();
        try {
            List<Future<TransferResult>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                Callable<TransferResult> task = () -> {
                    awaitBarrier(together);
                    TransferCommand command = command("service-key-race1", "ACC-A", "ACC-B", 10000L);
                    try {
                        return service.transfer(command);
                    } catch (IdempotencyRaceException race) {
                        return service.replayAfterRace(command);
                    }
                };
                futures.add(pool.submit(task));
            }
            for (Future<TransferResult> future : futures) {
                results.add(future.get(60, TimeUnit.SECONDS));
            }
        } finally {
            pool.shutdownNow();
        }
        long executed = results.stream().filter(r -> !r.replayed()).count();
        assertEquals(1L, executed, "exactly one request executes the transfer");
        assertEquals(threads, results.size());
        for (TransferResult r : results) {
            assertEquals(results.get(0).transfer(), r.transfer(), "everybody sees the winner's record");
        }
        assertEquals(90000L, balance("ACC-A"), "the money moved once");
        assertEquals(110000L, balance("ACC-B"));
        assertEquals(1L, transfers.count());
        assertTrue(auditService.summary().balanced());
    }

    /** One worker: both workers meet at the barrier before every round, so the two directions really overlap. */
    private void runRounds(CyclicBarrier together, String from, String to, String tag, int rounds) {
        for (int i = 0; i < rounds; i++) {
            awaitBarrier(together);
            service.transfer(command("order-" + tag + "-" + i, from, to, 100L));
        }
    }

    private static void awaitBarrier(CyclicBarrier barrier) {
        try {
            barrier.await(30, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted at the barrier", e);
        } catch (java.util.concurrent.BrokenBarrierException | TimeoutException e) {
            throw new IllegalStateException("the other worker did not arrive: it probably failed", e);
        }
    }
}
`````

## `variants/layered/src/test/java/com/senior/pocketbank/service/TransferValidationPlainTest.java`

`````java
package com.senior.pocketbank.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.senior.pocketbank.model.Ids;
import com.senior.pocketbank.model.InvalidAmountException;
import com.senior.pocketbank.model.SameAccountException;

/**
 * Plain tests of the static request rules {@link TransferService#validate} and of the id formats in {@link Ids}: no Spring
 * context, no database, no framework import in this file.
 *
 * <p>Honest scope for the layered variant: only the STATIC part of {@code TransferService} is plain. The class itself
 * needs a {@code JdbcClient} behind its repositories (no interfaces, no in-memory fake is possible without changing the
 * architecture), so the lock order, funds check, idempotency lookup and rollback are tested in
 * {@code TransferServiceJdbcAdapterTest} against a real database and by the shared contract suite.
 */
class TransferValidationPlainTest {

    @Test
    void amountBoundariesAreInclusive() {
        assertDoesNotThrow(() -> TransferService.validate("ACC-A", "ACC-B", 1L));
        assertDoesNotThrow(() -> TransferService.validate("ACC-A", "ACC-B", 100_000_000L));
    }

    @Test
    void amountOutsideTheRangeIsInvalid() {
        for (long amount : new long[] {0L, -1L, 100_000_001L, Long.MIN_VALUE, Long.MAX_VALUE}) {
            assertThrows(InvalidAmountException.class, () -> TransferService.validate("ACC-A", "ACC-B", amount),
                    "amount " + amount);
        }
    }

    @Test
    void sameAccountIsRejected() {
        assertThrows(SameAccountException.class, () -> TransferService.validate("ACC-A", "ACC-A", 100L));
    }

    @Test
    void theAmountIsJudgedBeforeTheSameAccountRule() {
        assertThrows(InvalidAmountException.class, () -> TransferService.validate("ACC-A", "ACC-A", 0L));
    }

    @Test
    void accountIdFormat() {
        assertTrue(Ids.isAccountId("ACC-A"));
        assertTrue(Ids.isAccountId("a"));
        assertTrue(Ids.isAccountId("A".repeat(32)));
        assertFalse(Ids.isAccountId("A".repeat(33)));
        assertFalse(Ids.isAccountId(""));
        assertFalse(Ids.isAccountId("bad_id"));
        assertFalse(Ids.isAccountId("ACC A"));
        assertFalse(Ids.isAccountId("ACC-A\n"));
        assertFalse(Ids.isAccountId(null));
    }

    @Test
    void transferIdFormat() {
        assertTrue(Ids.isTransferId("TRF-000001"));
        assertTrue(Ids.isTransferId("TRF-999999"));
        assertFalse(Ids.isTransferId("TRF-12345"));
        assertFalse(Ids.isTransferId("TRF-1234567"));
        assertFalse(Ids.isTransferId("trf-000001"));
        assertFalse(Ids.isTransferId("TRF-00000a"));
        assertFalse(Ids.isTransferId(null));
    }

    @Test
    void idempotencyKeyFormat() {
        assertTrue(Ids.isIdempotencyKey("exactly8"));
        assertTrue(Ids.isIdempotencyKey("k".repeat(64)));
        assertTrue(Ids.isIdempotencyKey("A.b_c-1d"));
        assertFalse(Ids.isIdempotencyKey("short77"));
        assertFalse(Ids.isIdempotencyKey("k".repeat(65)));
        assertFalse(Ids.isIdempotencyKey("has space key"));
        assertFalse(Ids.isIdempotencyKey("bad/slash/key1"));
        assertFalse(Ids.isIdempotencyKey("semi;colon;key1"));
        assertFalse(Ids.isIdempotencyKey(null));
    }
}
`````

## `variants/layered/src/test/java/com/senior/pocketbank/service/probe/CycleServiceProbe.java`

`````java
package com.senior.pocketbank.service.probe;

import com.senior.pocketbank.repository.probe.CycleRepositoryProbe;

/**
 * PROBE, never instantiated and never a Spring bean. One half of a package cycle with {@link CycleRepositoryProbe}:
 * the service package depends on the repository package (allowed) and the probe in the repository package depends back
 * on the service package. Violates {@code ArchitectureRules.layerPackagesAreFreeOfCycles}. Used only by
 * {@code ArchitectureViolationProbeTest}.
 */
public final class CycleServiceProbe {

    private CycleRepositoryProbe repositorySide;

    /** Returns the other half of the cycle, so that the field is used. */
    public CycleRepositoryProbe repositorySide() {
        return repositorySide;
    }
}
`````

## `variants/layered/src/test/java/com/senior/pocketbank/service/probe/ServiceUsesWebProbe.java`

`````java
package com.senior.pocketbank.service.probe;

import com.senior.pocketbank.web.ApiError;

/**
 * PROBE, never instantiated and never a Spring bean. Violates the layered rule "web is accessed by nobody"
 * ({@code ArchitectureRules.layeredDependenciesPointDownward}): a service-layer class that knows an HTTP error type points
 * UPWARD in the layer stack. Used only by {@code ArchitectureViolationProbeTest}.
 */
public final class ServiceUsesWebProbe {

    private ApiError error;

    /** Returns the web type, so that the field is used. */
    public ApiError error() {
        return error;
    }
}
`````

## `variants/layered/src/test/java/com/senior/pocketbank/web/ApiErrorPlainTest.java`

`````java
package com.senior.pocketbank.web;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.senior.pocketbank.config.AppConfig;
import com.senior.pocketbank.model.Account;
import com.senior.pocketbank.model.AuditSummary;
import com.senior.pocketbank.model.Direction;
import com.senior.pocketbank.model.LedgerEntry;
import com.senior.pocketbank.model.TransferRecord;

import tools.jackson.databind.json.JsonMapper;

/**
 * Plain tests of the response shapes (no Spring context, no HTTP server, no framework import in this file). Jackson 3
 * sorts properties alphabetically by default; the application's mapper switches that off, so these tests pin the
 * contract's field order on the raw text.
 */
class ApiErrorPlainTest {

    private final JsonMapper mapper = AppConfig.newStrictMapper();

    @Test
    void errorBodyHasExactlyStatusErrorMessageInThatOrder() {
        String json = new ApiError(422, "insufficient_funds", "not enough money").toJson(mapper);
        assertEquals("{\"status\":422,\"error\":\"insufficient_funds\",\"message\":\"not enough money\"}", json);
    }

    @Test
    void errorMessageIsEscapedAsJson() {
        String json = new ApiError(400, "invalid_request", "say \"hi\"").toJson(mapper);
        assertEquals("{\"status\":400,\"error\":\"invalid_request\",\"message\":\"say \\\"hi\\\"\"}", json);
    }

    @Test
    void webExceptionsCarryTheContractStatusAndCode() {
        assertEquals(400, ApiException.invalidRequest("x").error().status());
        assertEquals("invalid_request", ApiException.invalidRequest("x").error().error());
        assertEquals("idempotency_key_required", ApiException.idempotencyKeyRequired().error().error());
        assertEquals(400, ApiException.idempotencyKeyRequired().error().status());
        assertEquals("invalid_idempotency_key", ApiException.invalidIdempotencyKey().error().error());
        assertEquals("invalid_account_id", ApiException.invalidAccountId().error().error());
        assertEquals(415, ApiException.unsupportedMediaType().error().status());
        assertEquals("unsupported_media_type", ApiException.unsupportedMediaType().error().error());
        assertEquals(404, ApiException.notFound().error().status());
        assertEquals("not_found", ApiException.notFound().error().error());
    }

    @Test
    void accountListFieldOrder() {
        Responses.AccountList list = new Responses.AccountList(List.of(
                Responses.AccountView.from(new Account("ACC-A", "Asha Rao", 100000L, 100000L))));
        assertEquals("{\"accounts\":[{\"id\":\"ACC-A\",\"holder\":\"Asha Rao\",\"currency\":\"INR\",\"balanceMinor\":100000}]}",
                mapper.writeValueAsString(list));
    }

    @Test
    void ledgerFieldOrder() {
        Responses.LedgerView view = new Responses.LedgerView("ACC-A", List.of(
                Responses.LedgerEntryView.from(new LedgerEntry("TRF-000001", Direction.DEBIT, 10000L, 90000L))));
        assertEquals("{\"accountId\":\"ACC-A\",\"entries\":[{\"transferId\":\"TRF-000001\",\"direction\":\"DEBIT\","
                + "\"amountMinor\":10000,\"balanceAfterMinor\":90000}]}", mapper.writeValueAsString(view));
    }

    @Test
    void transferFieldOrderAndTimestampFormat() {
        TransferRecord record = new TransferRecord("TRF-000001", "key-00000001", "hash", "ACC-A", "ACC-B", 10000L,
                90000L, 110000L, Instant.parse("2026-01-02T03:04:05Z"));
        assertEquals("{\"transferId\":\"TRF-000001\",\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\","
                + "\"amountMinor\":10000,\"status\":\"COMPLETED\",\"fromBalanceMinor\":90000,\"toBalanceMinor\":110000,"
                + "\"createdAt\":\"2026-01-02T03:04:05Z\"}", mapper.writeValueAsString(Responses.TransferView.from(record)));
    }

    @Test
    void auditFieldOrder() {
        AuditSummary summary = new AuditSummary(2, 200000L, 200000L, true, 1L, 2L);
        assertEquals("{\"accounts\":2,\"totalMinor\":200000,\"openingTotalMinor\":200000,\"balanced\":true,"
                + "\"transfers\":1,\"ledgerEntries\":2}", mapper.writeValueAsString(Responses.AuditView.from(summary)));
    }

    @Test
    void labBodiesFieldOrder() {
        assertEquals("{\"status\":\"reset\",\"accounts\":2}", mapper.writeValueAsString(new Responses.LabReset("reset", 2)));
        assertEquals("{\"failureAt\":\"NONE\"}", mapper.writeValueAsString(new Responses.LabFailure("NONE")));
        assertEquals("{\"variant\":\"layered\",\"persistence\":\"jdbc\",\"transactionPlacement\":\"p\","
                + "\"failureAt\":\"NONE\",\"labEnabled\":true}",
                mapper.writeValueAsString(new Responses.LabInfo("layered", "jdbc", "p", "NONE", true)));
    }
}
`````

## `variants/layered/src/test/java/com/senior/pocketbank/web/StrictBodyReaderPlainTest.java`

`````java
package com.senior.pocketbank.web;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import com.senior.pocketbank.config.AppConfig;

/**
 * Plain tests of the strict body reader (no Spring context, no HTTP server, no framework import in this file; the
 * reader is built with the same strict mapper the application uses). They pin the contract rules that the web layer owns:
 * a wrong media type is 415, and every body problem is 400 {@code invalid_request}.
 */
class StrictBodyReaderPlainTest {

    private final StrictBodyReader reader = new StrictBodyReader(AppConfig.newStrictMapper());

    private static byte[] utf8(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private static String body(String from, String to, String amount) {
        return "{\"fromAccount\":" + from + ",\"toAccount\":" + to + ",\"amountMinor\":" + amount + "}";
    }

    private void assertInvalidRequest(String label, String json) {
        ApiException e = assertThrows(ApiException.class, () -> reader.parseTransferRequest(utf8(json)), label);
        assertEquals(400, e.error().status(), label);
        assertEquals("invalid_request", e.error().error(), label);
    }

    private static void assertUnsupportedMediaType(String contentType) {
        ApiException e = assertThrows(ApiException.class, () -> StrictBodyReader.requireJsonContentType(contentType),
                String.valueOf(contentType));
        assertEquals(415, e.error().status(), String.valueOf(contentType));
        assertEquals("unsupported_media_type", e.error().error(), String.valueOf(contentType));
    }

    @Test
    void aValidBodyIsParsed() {
        TransferRequest request = reader.parseTransferRequest(utf8(body("\"ACC-A\"", "\"ACC-B\"", "10000")));
        assertEquals("ACC-A", request.fromAccount());
        assertEquals("ACC-B", request.toAccount());
        assertEquals(10000L, request.amountMinor());
    }

    @Test
    void fieldOrderAndWhitespaceDoNotMatter() {
        String json = "{ \"amountMinor\" : 10000, \"toAccount\":\"ACC-B\",\n \"fromAccount\":\"ACC-A\" }";
        TransferRequest request = reader.parseTransferRequest(utf8(json));
        assertEquals(new TransferRequest("ACC-A", "ACC-B", 10000L), request);
    }

    @Test
    void amountsThatAreNotIntegersFittingALongAreInvalid() {
        assertInvalidRequest("string amount", body("\"ACC-A\"", "\"ACC-B\"", "\"10000\""));
        assertInvalidRequest("fractional amount", body("\"ACC-A\"", "\"ACC-B\"", "100.5"));
        assertInvalidRequest("exponent amount", body("\"ACC-A\"", "\"ACC-B\"", "1e3"));
        assertInvalidRequest("20 digit amount", body("\"ACC-A\"", "\"ACC-B\"", "99999999999999999999"));
        assertInvalidRequest("just beyond long", body("\"ACC-A\"", "\"ACC-B\"", "9223372036854775808"));
        assertInvalidRequest("boolean amount", body("\"ACC-A\"", "\"ACC-B\"", "true"));
        assertInvalidRequest("null amount", body("\"ACC-A\"", "\"ACC-B\"", "null"));
        assertInvalidRequest("array amount", body("\"ACC-A\"", "\"ACC-B\"", "[10000]"));
    }

    @Test
    void longBoundariesAreParsedSoTheRangeRuleCanAnswerInvalidAmount() {
        assertEquals(Long.MIN_VALUE,
                reader.parseTransferRequest(utf8(body("\"ACC-A\"", "\"ACC-B\"", "-9223372036854775808"))).amountMinor());
        assertEquals(Long.MAX_VALUE,
                reader.parseTransferRequest(utf8(body("\"ACC-A\"", "\"ACC-B\"", "9223372036854775807"))).amountMinor());
    }

    @Test
    void accountIdsThatAreNotStringsAreInvalid() {
        assertInvalidRequest("numeric fromAccount", body("5", "\"ACC-B\"", "10000"));
        assertInvalidRequest("null toAccount", body("\"ACC-A\"", "null", "10000"));
        assertInvalidRequest("object fromAccount", body("{}", "\"ACC-B\"", "10000"));
    }

    @Test
    void anIdThatDoesNotMatchTheAccountPatternIsStillParsed() {
        // The service answers 404 account_not_found for it, after the amount and same-account checks.
        TransferRequest request = reader.parseTransferRequest(utf8(body("\"bad_id\"", "\"ACC-B\"", "100")));
        assertEquals("bad_id", request.fromAccount());
    }

    @Test
    void malformedJsonIsInvalid() {
        assertInvalidRequest("truncated", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000");
        assertInvalidRequest("unquoted names", "{fromAccount:\"ACC-A\"}");
        assertInvalidRequest("not json", "not json");
        assertInvalidRequest("trailing comma", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,}");
    }

    @Test
    void trailingTokensAreInvalid() {
        String valid = body("\"ACC-A\"", "\"ACC-B\"", "10000");
        assertInvalidRequest("second object", valid + " {}");
        assertInvalidRequest("garbage", valid + " x");
        assertInvalidRequest("twice", valid + valid);
    }

    @Test
    void unknownPropertiesAreInvalid() {
        assertInvalidRequest("extra", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,\"note\":\"hi\"}");
        assertInvalidRequest("misspelled", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amount\":1}");
    }

    @Test
    void duplicatePropertiesAreInvalid() {
        assertInvalidRequest("duplicate from",
                "{\"fromAccount\":\"ACC-A\",\"fromAccount\":\"ACC-B\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000}");
        assertInvalidRequest("duplicate amount",
                "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,\"amountMinor\":10000}");
    }

    @Test
    void missingFieldsAreInvalid() {
        assertInvalidRequest("no from", "{\"toAccount\":\"ACC-B\",\"amountMinor\":10000}");
        assertInvalidRequest("no to", "{\"fromAccount\":\"ACC-A\",\"amountMinor\":10000}");
        assertInvalidRequest("no amount", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\"}");
        assertInvalidRequest("empty object", "{}");
    }

    @Test
    void emptyAndNonObjectBodiesAreInvalid() {
        assertInvalidRequest("empty", "");
        assertInvalidRequest("whitespace", "   ");
        assertInvalidRequest("array", "[]");
        assertInvalidRequest("number", "12");
        assertInvalidRequest("null", "null");
        assertInvalidRequest("string", "\"text\"");
    }

    @Test
    void bytesThatAreNotUtf8AreInvalid() {
        byte[] bad = new byte[] {'{', (byte) 0xC3, (byte) 0x28, '}'};
        ApiException e = assertThrows(ApiException.class, () -> reader.parseTransferRequest(bad));
        assertEquals("invalid_request", e.error().error());
    }

    @Test
    void onlyApplicationJsonInUtf8IsAccepted() {
        assertDoesNotThrow(() -> StrictBodyReader.requireJsonContentType("application/json"));
        assertDoesNotThrow(() -> StrictBodyReader.requireJsonContentType("application/json;charset=UTF-8"));
        assertDoesNotThrow(() -> StrictBodyReader.requireJsonContentType("Application/JSON; charset=utf-8"));
        assertUnsupportedMediaType(null);
        assertUnsupportedMediaType("text/plain");
        assertUnsupportedMediaType("application/xml");
        assertUnsupportedMediaType("application/jsonx");
        assertUnsupportedMediaType("application/json; charset=ISO-8859-1");
        assertUnsupportedMediaType("application/json; charset=UTF-16");
        assertUnsupportedMediaType("application/json; charset=no-such-charset");
        assertUnsupportedMediaType("###");
    }
}
`````

## `variants/layered/src/test/java/com/senior/pocketbank/web/probe/WebUsesRepositoryProbe.java`

`````java
package com.senior.pocketbank.web.probe;

import com.senior.pocketbank.repository.AccountRepository;

/**
 * PROBE, never instantiated and never a Spring bean (no stereotype annotation). Violates the rule "web classes must not
 * depend on repository classes" ({@code ArchitectureRules.webMustNotDependOnRepository}): a controller that holds a
 * repository skips the service layer's rules and transaction. Used only by {@code ArchitectureViolationProbeTest}.
 */
public final class WebUsesRepositoryProbe {

    private AccountRepository accounts;

    /** Returns the repository, so that the field is used. */
    public AccountRepository accounts() {
        return accounts;
    }
}
`````

## `variants/onion/src/test/java/com/senior/pocketbank/ArchitectureRules.java`

`````java
package com.senior.pocketbank;

import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;
import com.tngtech.archunit.library.Architectures;
import com.tngtech.archunit.library.dependencies.SlicesRuleDefinition;

/**
 * Shared helper (NOT a test): the architecture rules of the ONION variant as static factories. The same rule object is
 * checked against the production classes ({@code ArchitectureTest}) and against deliberately violating probe classes
 * ({@code ArchitectureViolationProbeTest}), so a rule that silently stopped checking anything would be noticed.
 *
 * <p>ArchUnit 1.4.1 is UNVERIFIED (check C-02). Doubts are listed in the report of the author and in the Javadoc below.
 */
public final class ArchitectureRules {

    private static final String ROOT = "com.senior.pocketbank";

    private ArchitectureRules() {
    }

    /**
     * The onion ring rule: domain model in the centre, then domain services (repository interfaces and domain services),
     * then application services, then the adapters (web, jdbc, memory, config) which may use every inner ring but not each
     * other. Layers are optional so that the same rule can run against a probe that contains only some rings; a separate
     * test proves that every ring of the production code is populated.
     *
     * <p>Note on {@code config}: in ArchUnit's onion rule an adapter may not be accessed by any other layer, which also
     * means the configuration adapter must not reference the JDBC or memory adapter classes. That is why the persistence
     * adapters register themselves with {@code @ConditionalOnProperty} and {@code AppConfig} only sees the interfaces.
     *
     * @return the rule
     */
    public static ArchRule onionRings() {
        ArchRule onion = Architectures.onionArchitecture()
                .domainModels("..core.model..")
                .domainServices("..core.repository..", "..core.service..")
                .applicationServices("..application..")
                .adapter("web", "..infrastructure.web..")
                .adapter("jdbc", "..infrastructure.persistence.jdbc..")
                .adapter("memory", "..infrastructure.persistence.memory..")
                .adapter("config", "..infrastructure.config..")
                .withOptionalLayers(true);
        return onion
                .as("Onion architecture: domain model, domain services, application services, then the adapters")
                .because("dependencies point inward only: the centre knows nothing of the rings around it, and adapters "
                        + "never depend on one another");
    }

    /**
     * No framework or database API in the two inner groups of rings.
     *
     * @return the rule
     */
    public static ArchRule innerRingsAreFrameworkFree() {
        return ArchRuleDefinition.noClasses()
                .that().resideInAnyPackage("..core..", "..application..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("org.springframework..", "jakarta..", "java.sql..", "javax.sql..")
                .as("core and application use no org.springframework, jakarta, java.sql or javax.sql class")
                .because("the business logic must compile and run without a container, a servlet API or a JDBC driver");
    }

    /**
     * The centre ring depends on the JDK and on itself only.
     *
     * @return the rule
     */
    public static ArchRule modelIsSelfContained() {
        return ArchRuleDefinition.classes()
                .that().resideInAPackage("..core.model..")
                .should().onlyDependOnClassesThat().resideInAnyPackage("java..", "..core.model..")
                .as("core.model depends on java.* and on core.model only")
                .because("the domain model is the centre: it may not know domain services, the application or the outside");
    }

    /**
     * No package cycle between the three top-level rings.
     *
     * @return the rule
     */
    public static ArchRule noRingCycles() {
        ArchRule slices = SlicesRuleDefinition.slices()
                .matching(ROOT + ".(*)..")
                .should().beFreeOfCycles();
        return slices
                .as("core, application and infrastructure form no package cycle")
                .because("a cycle between rings would make the inward-only dependency rule meaningless");
    }
}
`````

## `variants/onion/src/test/java/com/senior/pocketbank/ArchitectureTest.java`

`````java
package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.StreamSupport;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

/**
 * Architecture test of the ONION variant: every rule of {@link ArchitectureRules} must hold for the PRODUCTION classes
 * (test classes, and with them the probes, are excluded by {@code ImportOption.DoNotIncludeTests}). Each rule has its own
 * test method. ArchUnit sees static class-file dependencies only (known defect 7): reflection, Spring wiring by name and SQL
 * text are invisible to it.
 */
class ArchitectureTest {

    private static JavaClasses production;

    @BeforeAll
    static void importProductionClasses() {
        production = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages("com.senior.pocketbank");
    }

    @Test
    void onionRingsHold() {
        ArchitectureRules.onionRings().check(production);
    }

    @Test
    void innerRingsAreFrameworkFree() {
        ArchitectureRules.innerRingsAreFrameworkFree().check(production);
    }

    @Test
    void modelIsSelfContained() {
        ArchitectureRules.modelIsSelfContained().check(production);
    }

    @Test
    void ringsFormNoCycle() {
        ArchitectureRules.noRingCycles().check(production);
    }

    /**
     * The onion rule runs with optional layers (so it can also run against probes); this test closes the gap by proving
     * that every ring of the production code really contains classes, so the rules above are not vacuous.
     */
    @Test
    void everyRingOfTheProductionCodeIsPopulated() {
        List<String> rings = List.of(
                "com.senior.pocketbank.core.model",
                "com.senior.pocketbank.core.repository",
                "com.senior.pocketbank.core.service",
                "com.senior.pocketbank.application",
                "com.senior.pocketbank.infrastructure.web",
                "com.senior.pocketbank.infrastructure.persistence.jdbc",
                "com.senior.pocketbank.infrastructure.persistence.memory",
                "com.senior.pocketbank.infrastructure.config");
        for (String ring : rings) {
            boolean populated = StreamSupport.stream(production.spliterator(), false)
                    .anyMatch(javaClass -> javaClass.getPackageName().equals(ring));
            assertTrue(populated, "no production class in " + ring);
        }
    }
}
`````

## `variants/onion/src/test/java/com/senior/pocketbank/ArchitectureViolationProbeTest.java`

`````java
package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Violation probes of the ONION rules (ADR-009): each probe is a test-only class that breaks exactly one rule on purpose,
 * and the matching rule must REPORT it (an AssertionError that names the probe). A rule that never fails proves nothing;
 * this test shows each rule is able to fail.
 *
 * <p>What is imported: ALL production classes plus the one probe package under test (every other test class, and with it
 * every other probe, is left out). The production classes must be part of the import because the onion rule is a layered
 * rule: it is evaluated from the side of the class that is ACCESSED ("this layer may only be accessed by these layers"), so
 * the target of a probe's illegal dependency has to be among the imported classes or the rule has nothing to check. The
 * production code itself satisfies every rule ({@code ArchitectureTest}), so any violation found here comes from the probe,
 * which the assertion on the message confirms. The probes live under {@code src/test/java} in a package named
 * {@code probe} of the ring they pretend to violate.
 */
class ArchitectureViolationProbeTest {

    private static JavaClasses productionPlusProbes(String probePackage) {
        String probeFolder = "/" + probePackage.replace('.', '/') + "/";
        return new ClassFileImporter()
                .withImportOption(location -> !location.contains("/test-classes/") || location.contains(probeFolder))
                .importPackages("com.senior.pocketbank");
    }

    private static void assertViolated(ArchRule rule, String probePackage) {
        JavaClasses classes = productionPlusProbes(probePackage);
        AssertionError violation = assertThrows(AssertionError.class, () -> rule.check(classes),
                "the rule must report the probe in " + probePackage);
        assertTrue(violation.getMessage().contains(probePackage),
                "the violation must come from the probe, but the report was: " + violation.getMessage());
    }

    @Test
    void onionRuleReportsTheModelUsingADomainService() {
        assertViolated(ArchitectureRules.onionRings(), "com.senior.pocketbank.core.model.probe");
    }

    @Test
    void onionRuleReportsADomainServiceUsingTheApplicationRing() {
        assertViolated(ArchitectureRules.onionRings(), "com.senior.pocketbank.core.service.probe");
    }

    @Test
    void onionRuleReportsTheApplicationUsingAnAdapter() {
        assertViolated(ArchitectureRules.onionRings(), "com.senior.pocketbank.application.probe");
    }

    @Test
    void selfContainedModelRuleReportsTheModelUsingADomainService() {
        assertViolated(ArchitectureRules.modelIsSelfContained(), "com.senior.pocketbank.core.model.probe");
    }

    @Test
    void frameworkFreeRuleReportsSpringInTheDomainServiceRing() {
        assertViolated(ArchitectureRules.innerRingsAreFrameworkFree(), "com.senior.pocketbank.core.repository.probe");
    }

    @Test
    void frameworkFreeRuleReportsJavaSqlInTheApplicationRing() {
        assertViolated(ArchitectureRules.innerRingsAreFrameworkFree(), "com.senior.pocketbank.application.probe");
    }
}
`````

## `variants/onion/src/test/java/com/senior/pocketbank/VariantContractTest.java`

`````java
package com.senior.pocketbank;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.senior.pocketbank.contract.ContractSuite;

/**
 * The shared black-box contract suite run against the ONION variant over the memory adapter (no database, no secret). One
 * Spring context on a random loopback port; the suite itself talks plain HTTP and has no Spring import. The class name does
 * not end with PlainTest because it starts a Spring context.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"pocketbank.persistence=memory", "pocketbank.lab.enabled=true"})
class VariantContractTest extends ContractSuite {

    @LocalServerPort
    int port;

    @Override
    protected String baseUrl() {
        return "http://127.0.0.1:" + port;
    }

    @Override
    protected String expectedVariant() {
        return "onion";
    }
}
`````

## `variants/onion/src/test/java/com/senior/pocketbank/application/QueryApplicationServicesPlainTest.java`

`````java
package com.senior.pocketbank.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.LedgerEntry;
import com.senior.pocketbank.core.repository.FailurePoint;
import com.senior.pocketbank.support.FakeWorld;

/**
 * Plain test (no Spring, no database) of the read and lab application services: account queries, the audit and the lab
 * use cases, all over the in-memory fakes of the domain ring's interfaces.
 */
class QueryApplicationServicesPlainTest {

    private FakeWorld world;
    private TransferApplicationService transfers;

    @BeforeEach
    void setUp() {
        world = FakeWorld.seeded();
        transfers = world.transferService();
    }

    private static void assertCode(Class<? extends ApplicationException> type, String code, Executable call) {
        ApplicationException failure = assertThrows(type, call);
        assertEquals(code, failure.code());
    }

    private void transfer(String key, String from, String to, long amount) {
        transfers.transfer(new TransferCommand(key, from, to, amount));
    }

    // ---- accounts and ledger ----------------------------------------------------------------------------------------

    @Test
    void accountListIsOrderedByIdAndCarriesTheCurrency() {
        List<AccountView> list = world.accountService().list();
        assertEquals(2, list.size());
        assertEquals(new AccountView("ACC-A", "Asha Rao", "INR", 100_000), list.get(0));
        assertEquals(new AccountView("ACC-B", "Bala Iyer", "INR", 100_000), list.get(1));
        assertEquals(1, world.readOnlyCalls, "reads run in a read-only unit of work");
    }

    @Test
    void oneAccountIsReadById() {
        assertEquals("Bala Iyer", world.accountService().get("ACC-B").holder());
    }

    @Test
    void malformedAccountIdIsInvalidAndUnknownIsNotFound() {
        AccountApplicationService accounts = world.accountService();
        assertCode(InvalidInputException.class, "invalid_account_id", () -> accounts.get("bad_id"));
        assertCode(InvalidInputException.class, "invalid_account_id", () -> accounts.get("A".repeat(33)));
        assertCode(InvalidInputException.class, "invalid_account_id", () -> accounts.ledger("bad_id"));
        assertCode(NotFoundException.class, "account_not_found", () -> accounts.get("ACC-Z"));
        assertCode(NotFoundException.class, "account_not_found", () -> accounts.ledger("ACC-Z"));
    }

    @Test
    void ledgerIsOldestFirstWithBalanceAfter() {
        transfer("plain-key-0001", "ACC-A", "ACC-B", 10_000);
        transfer("plain-key-0002", "ACC-B", "ACC-A", 2_500);
        LedgerView ledger = world.accountService().ledger("ACC-A");
        assertEquals("ACC-A", ledger.accountId());
        assertEquals(List.of(
                new LedgerEntryView("TRF-000001", "DEBIT", 10_000, 90_000),
                new LedgerEntryView("TRF-000002", "CREDIT", 2_500, 92_500)), ledger.entries());
    }

    @Test
    void ledgerOfAFreshAccountIsEmpty() {
        assertTrue(world.accountService().ledger("ACC-B").entries().isEmpty());
    }

    // ---- audit ---------------------------------------------------------------------------------------------------

    @Test
    void freshBooksAreBalanced() {
        AuditSummary audit = world.auditService().summary();
        assertEquals(new AuditSummary(2, 200_000, 200_000, true, 0, 0), audit);
    }

    @Test
    void booksStayBalancedAfterTransfers() {
        transfer("plain-key-0001", "ACC-A", "ACC-B", 10_000);
        transfer("plain-key-0002", "ACC-B", "ACC-A", 99);
        AuditSummary audit = world.auditService().summary();
        assertTrue(audit.balanced());
        assertEquals(2, audit.transfers());
        assertEquals(4, audit.ledgerEntries());
        assertEquals(200_000, audit.totalMinor());
    }

    @Test
    void auditRunsInOneReadOnlyUnitOfWork() {
        world.auditService().summary();
        assertEquals(1, world.readOnlyCalls);
        assertEquals(0, world.begun);
    }

    @Test
    void auditDetectsABalanceThatTheLedgerDoesNotExplain() {
        transfer("plain-key-0001", "ACC-A", "ACC-B", 10_000);
        world.tamperAccount(new Account("ACC-A", "Asha Rao", 91_000, 100_000));
        world.tamperAccount(new Account("ACC-B", "Bala Iyer", 109_000, 100_000));
        AuditSummary audit = world.auditService().summary();
        assertEquals(200_000, audit.totalMinor(), "the total still adds up");
        assertFalse(audit.balanced(), "but the per-account check catches the tampering");
    }

    @Test
    void auditDetectsAnExtraLedgerLine() {
        transfer("plain-key-0001", "ACC-A", "ACC-B", 10_000);
        world.tamperLedger(new LedgerEntry("TRF-000001", "ACC-A", LedgerEntry.Direction.DEBIT, 1, 1));
        assertFalse(world.auditService().summary().balanced(), "three lines for one transfer is not two per transfer");
    }

    @Test
    void auditDetectsMoneyCreatedFromNothing() {
        world.tamperAccount(new Account("ACC-A", "Asha Rao", 150_000, 100_000));
        AuditSummary audit = world.auditService().summary();
        assertEquals(250_000, audit.totalMinor());
        assertFalse(audit.balanced());
    }

    // ---- lab ---------------------------------------------------------------------------------------------------

    @Test
    void labInfoNamesTheVariantAndTheTransactionPlacement() {
        LabInfo info = world.labService().info();
        assertEquals("onion", info.variant());
        assertEquals("memory", info.persistence());
        assertEquals("application service uses the UnitOfWork interface owned by the domain ring",
                info.transactionPlacement());
        assertEquals("NONE", info.failureAt());
        assertTrue(info.labEnabled());
    }

    @Test
    void armFailureAcceptsTheThreeNamesAndRefusesTheRest() {
        LabApplicationService lab = world.labService();
        assertEquals("AFTER_DEBIT", lab.armFailure("AFTER_DEBIT").failureAt());
        assertEquals(FailurePoint.AFTER_DEBIT, world.fault.current());
        assertEquals("AFTER_CREDIT", lab.armFailure("AFTER_CREDIT").failureAt());
        assertEquals("NONE", lab.armFailure("NONE").failureAt());
        lab.armFailure("AFTER_DEBIT");
        assertCode(InvalidInputException.class, "invalid_request", () -> lab.armFailure("BOGUS"));
        assertCode(InvalidInputException.class, "invalid_request", () -> lab.armFailure("AFTER_"));
        assertCode(InvalidInputException.class, "invalid_request", () -> lab.armFailure(null));
        assertEquals(FailurePoint.AFTER_DEBIT, world.fault.current(), "a refused value leaves the armed point alone");
    }

    @Test
    void resetRestoresTheFixtureAndDisarmsTheFailure() {
        transfer("plain-key-0001", "ACC-A", "ACC-B", 10_000);
        world.fault.arm(FailurePoint.AFTER_CREDIT);
        ResetResult result = world.labService().reset();
        assertEquals(new ResetResult("reset", 2), result);
        assertEquals(100_000, world.balanceOf("ACC-A"));
        assertEquals(0, world.transferCount());
        assertTrue(world.ledgerEntries().isEmpty());
        assertEquals(FailurePoint.NONE, world.fault.current());
        transfer("plain-key-0001", "ACC-A", "ACC-B", 10_000);
        assertEquals("TRF-000001", world.transfers.findById("TRF-000001").orElseThrow().id(),
                "the sequence restarted at 1 and the key is free again");
    }
}
`````

## `variants/onion/src/test/java/com/senior/pocketbank/application/TransferApplicationServicePlainTest.java`

`````java
package com.senior.pocketbank.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.LedgerEntry;
import com.senior.pocketbank.core.model.Transfer;
import com.senior.pocketbank.core.repository.AccountRepository;
import com.senior.pocketbank.core.repository.FailurePoint;
import com.senior.pocketbank.core.service.IdempotencyHasher;
import com.senior.pocketbank.support.FakeWorld;

/**
 * Plain test (no Spring, no database, no mocking library) of the application service. The service runs against hand-written
 * in-memory fakes of the domain ring's repository interfaces and a fake unit of work: the testability claim of the onion
 * variant. The order of checks, idempotency, rollback and the single unit of work are all proven here, without a server.
 */
class TransferApplicationServicePlainTest {

    private static final String KEY = "plain-key-0001";

    private FakeWorld world;
    private TransferApplicationService service;

    @BeforeEach
    void setUp() {
        world = FakeWorld.seeded();
        service = world.transferService();
    }

    private static TransferCommand cmd(String key, String from, String to, long amount) {
        return new TransferCommand(key, from, to, amount);
    }

    private static void assertCode(Class<? extends ApplicationException> type, String code, Executable call) {
        ApplicationException failure = assertThrows(type, call);
        assertEquals(code, failure.code());
    }

    @Test
    void standardTransferMovesMoneyAndWritesOneDebitAndOneCredit() {
        TransferResult result = service.transfer(cmd(KEY, "ACC-A", "ACC-B", 10_000));
        assertFalse(result.replayed());
        TransferView view = result.transfer();
        assertEquals("COMPLETED", view.status());
        assertEquals("ACC-A", view.fromAccount());
        assertEquals("ACC-B", view.toAccount());
        assertEquals(10_000, view.amountMinor());
        assertEquals(90_000, view.fromBalanceMinor());
        assertEquals(110_000, view.toBalanceMinor());
        assertEquals(90_000, world.balanceOf("ACC-A"));
        assertEquals(110_000, world.balanceOf("ACC-B"));
        List<LedgerEntry> lines = world.ledgerEntries();
        assertEquals(2, lines.size());
        assertEquals(LedgerEntry.Direction.DEBIT, lines.get(0).direction());
        assertEquals(LedgerEntry.Direction.CREDIT, lines.get(1).direction());
    }

    @Test
    void firstTransferGetsIdOneAndTheClockInstant() {
        TransferView view = service.transfer(cmd(KEY, "ACC-A", "ACC-B", 100)).transfer();
        assertEquals("TRF-000001", view.transferId());
        assertEquals("2026-01-02T03:04:05Z", view.createdAt());
        assertEquals("TRF-000002", service.transfer(cmd("plain-key-0002", "ACC-A", "ACC-B", 100)).transfer().transferId());
    }

    @Test
    void replayReturnsTheStoredTransferAndMovesNoMoney() {
        TransferResult first = service.transfer(cmd(KEY, "ACC-A", "ACC-B", 10_000));
        TransferResult replay = service.transfer(cmd(KEY, "ACC-A", "ACC-B", 10_000));
        assertTrue(replay.replayed());
        assertEquals(first.transfer(), replay.transfer());
        assertEquals(90_000, world.balanceOf("ACC-A"));
        assertEquals(2, world.ledgerEntries().size(), "a replay writes no second pair of lines");
        assertEquals(1, world.transferCount());
    }

    @Test
    void replayStillAnswersAfterTheSourceWasEmptied() {
        service.transfer(cmd(KEY, "ACC-A", "ACC-B", 100_000));
        assertEquals(0, world.balanceOf("ACC-A"));
        TransferResult replay = service.transfer(cmd(KEY, "ACC-A", "ACC-B", 100_000));
        assertTrue(replay.replayed(), "the idempotency lookup comes before the funds check");
    }

    @Test
    void sameKeyForAnotherRequestIsRefused() {
        service.transfer(cmd(KEY, "ACC-A", "ACC-B", 10_000));
        assertCode(RuleViolationException.class, "idempotency_key_reused",
                () -> service.transfer(cmd(KEY, "ACC-A", "ACC-B", 5_000)));
        assertCode(RuleViolationException.class, "idempotency_key_reused",
                () -> service.transfer(cmd(KEY, "ACC-B", "ACC-A", 10_000)));
        assertEquals(90_000, world.balanceOf("ACC-A"));
    }

    @Test
    void missingKeyIsReportedAsRequired() {
        assertCode(InvalidInputException.class, "idempotency_key_required",
                () -> service.transfer(cmd(null, "ACC-A", "ACC-B", 100)));
    }

    @Test
    void malformedKeysAreRejected() {
        for (String bad : List.of("short77", "k".repeat(65), "has space key", "bad/slash/key1", "semi;colon;key1", "")) {
            assertCode(InvalidInputException.class, "invalid_idempotency_key",
                    () -> service.transfer(cmd(bad, "ACC-A", "ACC-B", 100)));
        }
        assertEquals(0, world.begun, "key problems are reported before any unit of work");
    }

    @Test
    void keyLengthBoundariesAreEightAndSixtyFour() {
        assertFalse(service.transfer(cmd("exactly8", "ACC-A", "ACC-B", 100)).replayed());
        assertFalse(service.transfer(cmd("A.b_c-1".repeat(9) + "x", "ACC-A", "ACC-B", 100)).replayed());
        assertCode(InvalidInputException.class, "invalid_idempotency_key",
                () -> service.transfer(cmd("1234567", "ACC-A", "ACC-B", 100)));
        assertCode(InvalidInputException.class, "invalid_idempotency_key",
                () -> service.transfer(cmd("k".repeat(65), "ACC-A", "ACC-B", 100)));
    }

    @Test
    void amountRangeIsCheckedBeforeAnyAccountLookup() {
        for (long amount : new long[] {0, -1, 100_000_001L, Long.MIN_VALUE}) {
            assertCode(RuleViolationException.class, "invalid_amount",
                    () -> service.transfer(cmd(KEY, "ACC-Z", "ACC-Y", amount)));
        }
        assertEquals(0, world.begun, "no unit of work was opened");
    }

    @Test
    void sameAccountIsCheckedBeforeExistence() {
        assertCode(RuleViolationException.class, "same_account", () -> service.transfer(cmd(KEY, "ACC-Z", "ACC-Z", 100)));
        assertEquals(0, world.begun);
    }

    @Test
    void unknownOrIllFormedAccountsAreNotFound() {
        assertCode(NotFoundException.class, "account_not_found", () -> service.transfer(cmd(KEY, "ACC-Z", "ACC-B", 100)));
        assertCode(NotFoundException.class, "account_not_found", () -> service.transfer(cmd(KEY, "ACC-A", "ACC-Z", 100)));
        assertCode(NotFoundException.class, "account_not_found", () -> service.transfer(cmd(KEY, "bad_id", "ACC-B", 100)));
        assertCode(NotFoundException.class, "account_not_found", () -> service.transfer(cmd(KEY, "ACC-A", "bad_id", 100)));
        assertEquals(0, world.transferCount());
        assertEquals(100_000, world.balanceOf("ACC-A"));
    }

    @Test
    void insufficientFundsLeavesNothingBehindAndStoresNoKey() {
        assertCode(RuleViolationException.class, "insufficient_funds",
                () -> service.transfer(cmd(KEY, "ACC-A", "ACC-B", 100_001)));
        assertEquals(100_000, world.balanceOf("ACC-A"));
        assertEquals(0, world.transferCount());
        assertTrue(world.ledgerEntries().isEmpty());
        assertFalse(service.transfer(cmd(KEY, "ACC-A", "ACC-B", 100)).replayed(),
                "the rejected request stored no key, so it can be used for another request");
    }

    @Test
    void transferOfExactlyTheBalanceSucceeds() {
        service.transfer(cmd(KEY, "ACC-A", "ACC-B", 100_000));
        service.transfer(cmd("plain-key-0002", "ACC-B", "ACC-A", 200_000));
        assertEquals(200_000, world.balanceOf("ACC-A"));
        assertEquals(0, world.balanceOf("ACC-B"));
    }

    @Test
    void failureAfterDebitRollsBackEverythingAndTheRetrySucceeds() {
        world.fault.arm(FailurePoint.AFTER_DEBIT);
        TransferFailedException failure = assertThrows(TransferFailedException.class,
                () -> service.transfer(cmd(KEY, "ACC-A", "ACC-B", 10_000)));
        assertEquals("transfer_failed", failure.code());
        assertInstanceOf(IllegalStateException.class, failure.getCause(), "the cause is kept for the log");
        assertNothingPersisted();
        assertEquals(1, world.rolledBack, "the failure left the unit of work, which undid the writes");

        world.fault.arm(FailurePoint.NONE);
        TransferResult retry = service.transfer(cmd(KEY, "ACC-A", "ACC-B", 10_000));
        assertFalse(retry.replayed(), "no key was stored by the failed attempt");
        assertEquals(90_000, world.balanceOf("ACC-A"));
    }

    @Test
    void failureAfterCreditRollsBackEverythingAndTheRetrySucceeds() {
        world.fault.arm(FailurePoint.AFTER_CREDIT);
        assertCode(TransferFailedException.class, "transfer_failed",
                () -> service.transfer(cmd(KEY, "ACC-A", "ACC-B", 10_000)));
        assertNothingPersisted();

        world.fault.arm(FailurePoint.NONE);
        assertFalse(service.transfer(cmd(KEY, "ACC-A", "ACC-B", 10_000)).replayed());
        assertEquals(110_000, world.balanceOf("ACC-B"));
    }

    @Test
    void faultPointsAreReachedInOrderOnASuccessfulTransfer() {
        service.transfer(cmd(KEY, "ACC-A", "ACC-B", 100));
        assertEquals(List.of(FailurePoint.AFTER_DEBIT, FailurePoint.AFTER_CREDIT), world.fault.reached());
    }

    @Test
    void armedFailureDoesNotMaskValidationErrorsAndIsNotReachedByThem() {
        world.fault.arm(FailurePoint.AFTER_DEBIT);
        assertCode(RuleViolationException.class, "invalid_amount", () -> service.transfer(cmd(KEY, "ACC-A", "ACC-B", 0)));
        assertCode(RuleViolationException.class, "same_account", () -> service.transfer(cmd(KEY, "ACC-A", "ACC-A", 5)));
        assertCode(RuleViolationException.class, "insufficient_funds",
                () -> service.transfer(cmd(KEY, "ACC-A", "ACC-B", 100_001)));
        assertCode(NotFoundException.class, "account_not_found", () -> service.transfer(cmd(KEY, "ACC-Z", "ACC-B", 5)));
        assertCode(InvalidInputException.class, "idempotency_key_required",
                () -> service.transfer(cmd(null, "ACC-A", "ACC-B", 5)));
        assertTrue(world.fault.reached().isEmpty(), "no rejected request reached a failure point");
    }

    @Test
    void oneTransferOpensExactlyOneReadWriteUnitOfWork() {
        service.transfer(cmd(KEY, "ACC-A", "ACC-B", 100));
        assertEquals(1, world.begun);
        assertEquals(1, world.committed);
        assertEquals(0, world.rolledBack);
        assertEquals(0, world.readOnlyCalls);
    }

    @Test
    void anyUnexpectedFailureBecomesTransferFailedWithItsCause() {
        AccountRepository broken = new AccountRepository() {
            @Override
            public List<Account> findAll() {
                return List.of();
            }

            @Override
            public Optional<Account> findById(String id) {
                return Optional.empty();
            }

            @Override
            public List<Account> lockForTransfer(String firstId, String secondId) {
                throw new UnsupportedOperationException("the storage is down");
            }

            @Override
            public void save(Account account) {
                throw new UnsupportedOperationException("the storage is down");
            }
        };
        TransferApplicationService failing = new TransferApplicationService(world.domain, world.unitOfWork, broken,
                world.transfers, world.ledger, world.fault, world.clock);
        TransferFailedException failure = assertThrows(TransferFailedException.class,
                () -> failing.transfer(cmd(KEY, "ACC-A", "ACC-B", 100)));
        assertInstanceOf(UnsupportedOperationException.class, failure.getCause());
        assertEquals(1, world.rolledBack);
    }

    @Test
    void loserOfAConcurrentSameKeyRaceIsAnsweredAsAReplay() {
        Transfer winner = new Transfer("TRF-000009", KEY, IdempotencyHasher.fingerprint("ACC-A", "ACC-B", 10_000),
                "ACC-A", "ACC-B", 10_000, 90_000, 110_000, "2026-01-01T00:00:00Z");
        world.raceOnNextSave(winner);
        TransferResult result = service.transfer(cmd(KEY, "ACC-A", "ACC-B", 10_000));
        assertTrue(result.replayed(), "the unique-key violation is answered as a replay, never as a 500");
        assertEquals("TRF-000009", result.transfer().transferId());
        assertEquals(2, world.begun, "the failed unit of work, then a fresh one that re-reads the winner");
        assertEquals(1, world.rolledBack);
        assertEquals(100_000, world.balanceOf("ACC-A"), "the loser moved no money");
    }

    @Test
    void loserOfARaceWithAnotherRequestGetsKeyReused() {
        Transfer winner = new Transfer("TRF-000009", KEY, IdempotencyHasher.fingerprint("ACC-A", "ACC-B", 5_000),
                "ACC-A", "ACC-B", 5_000, 95_000, 105_000, "2026-01-01T00:00:00Z");
        world.raceOnNextSave(winner);
        assertCode(RuleViolationException.class, "idempotency_key_reused",
                () -> service.transfer(cmd(KEY, "ACC-A", "ACC-B", 10_000)));
    }

    @Test
    void aKeyCommittedWhileTheRequestWaitedForTheLocksIsStillAnsweredAsAReplay() {
        Transfer winner = new Transfer("TRF-000009", KEY, IdempotencyHasher.fingerprint("ACC-A", "ACC-B", 100_000),
                "ACC-A", "ACC-B", 100_000, 0, 200_000, "2026-01-01T00:00:00Z");
        world.duringNextLock(() -> {
            world.tamperAccount(new Account("ACC-A", "Asha Rao", 0, 100_000));
            world.tamperAccount(new Account("ACC-B", "Bala Iyer", 200_000, 100_000));
            world.tamperTransfer(winner);
        });
        TransferResult result = service.transfer(cmd(KEY, "ACC-A", "ACC-B", 100_000));
        assertTrue(result.replayed(), "the lookup after the locks wins over insufficient funds of the later state");
        assertEquals("TRF-000009", result.transfer().transferId());
        assertEquals(0, world.balanceOf("ACC-A"), "the second request moved no money");
        assertEquals(1, world.begun, "answered inside the first unit of work, no retry needed");
    }

    @Test
    void getTransferReadsBackTheStoredTransferInAReadOnlyUnitOfWork() {
        TransferView created = service.transfer(cmd(KEY, "ACC-A", "ACC-B", 100)).transfer();
        assertEquals(created, service.get("TRF-000001"));
        assertEquals(1, world.readOnlyCalls);
        assertCode(NotFoundException.class, "transfer_not_found", () -> service.get("TRF-000002"));
        assertCode(NotFoundException.class, "transfer_not_found", () -> service.get("abc"));
        assertCode(NotFoundException.class, "transfer_not_found", () -> service.get(null));
    }

    private void assertNothingPersisted() {
        assertEquals(100_000, world.balanceOf("ACC-A"));
        assertEquals(100_000, world.balanceOf("ACC-B"));
        assertEquals(0, world.transferCount());
        assertTrue(world.ledgerEntries().isEmpty());
    }
}
`````

## `variants/onion/src/test/java/com/senior/pocketbank/application/probe/ApplicationUsesInfrastructureProbe.java`

`````java
package com.senior.pocketbank.application.probe;

import com.senior.pocketbank.infrastructure.persistence.jdbc.JdbcAccountRepository;

/**
 * VIOLATION PROBE (never instantiated, test-only): a class in the application ring that depends on a concrete JDBC adapter
 * of the infrastructure ring. It violates {@code ArchitectureRules.onionRings()}: an adapter may not be accessed by any
 * other layer (the application must talk to the repository INTERFACE of the domain ring instead).
 */
public final class ApplicationUsesInfrastructureProbe {

    private JdbcAccountRepository repository;

    /** Returns the field so that the dependency is a real one in the class file. */
    public JdbcAccountRepository repository() {
        return repository;
    }
}
`````

## `variants/onion/src/test/java/com/senior/pocketbank/application/probe/ApplicationUsesJdbcApiProbe.java`

`````java
package com.senior.pocketbank.application.probe;

import java.sql.Connection;

/**
 * VIOLATION PROBE (never instantiated, test-only): a class in the application ring that uses a {@code java.sql} type. It
 * violates {@code ArchitectureRules.innerRingsAreFrameworkFree()}: the application ring may not touch a JDBC API.
 */
public final class ApplicationUsesJdbcApiProbe {

    private Connection connection;

    /** Returns the field so that the dependency is a real one in the class file. */
    public Connection connection() {
        return connection;
    }
}
`````

## `variants/onion/src/test/java/com/senior/pocketbank/core/model/AccountModelPlainTest.java`

`````java
package com.senior.pocketbank.core.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Plain test (no Spring, no container) of the centre ring: the model values and their invariants. Runs in milliseconds
 * because the model depends on nothing but the JDK, which is the point of the innermost ring.
 */
class AccountModelPlainTest {

    @Test
    void wellFormedAccountIdsAreAccepted() {
        assertTrue(Account.isValidId("ACC-A"));
        assertTrue(Account.isValidId("a"));
        assertTrue(Account.isValidId("A".repeat(32)));
        assertTrue(Account.isValidId("x-1-Y-2"));
    }

    @Test
    void malformedAccountIdsAreRejected() {
        assertFalse(Account.isValidId(null));
        assertFalse(Account.isValidId(""));
        assertFalse(Account.isValidId("A".repeat(33)));
        assertFalse(Account.isValidId("bad_id"));
        assertFalse(Account.isValidId("ACC A"));
        assertFalse(Account.isValidId("ACC-A\n"));
    }

    @Test
    void accountRefusesANegativeBalanceOrOpening() {
        assertThrows(IllegalArgumentException.class, () -> new Account("ACC-A", "Asha Rao", -1, 100));
        assertThrows(IllegalArgumentException.class, () -> new Account("ACC-A", "Asha Rao", 100, -1));
    }

    @Test
    void accountRefusesAMalformedIdOrBlankHolder() {
        assertThrows(IllegalArgumentException.class, () -> new Account("bad_id", "Asha Rao", 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new Account("ACC-A", " ", 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new Account("ACC-A", null, 1, 1));
    }

    @Test
    void withBalanceReturnsANewValueAndKeepsTheRest() {
        Account original = new Account("ACC-A", "Asha Rao", 1000, 1000);
        Account changed = original.withBalance(250);
        assertEquals(1000, original.balanceMinor(), "the original is immutable");
        assertEquals(250, changed.balanceMinor());
        assertEquals("ACC-A", changed.id());
        assertEquals("Asha Rao", changed.holder());
        assertEquals(1000, changed.openingMinor(), "the opening balance never changes");
    }

    @Test
    void transferIdsAreSixDigitsFromTheSequence() {
        assertEquals("TRF-000001", Transfer.idFor(1));
        assertEquals("TRF-000042", Transfer.idFor(42));
        assertEquals("TRF-123456", Transfer.idFor(123456));
        assertTrue(Transfer.isValidId("TRF-000001"));
        assertFalse(Transfer.isValidId("TRF-00001"));
        assertFalse(Transfer.isValidId("TRF-0000001"));
        assertFalse(Transfer.isValidId("trf-000001"));
        assertFalse(Transfer.isValidId("TRF-00000a"));
        assertFalse(Transfer.isValidId(null));
    }

    @Test
    void demoFixtureHasTwoAccountsWithOneThousandRupeesEach() {
        List<Account> fixture = DemoAccounts.fixture();
        assertEquals(2, fixture.size());
        assertEquals("ACC-A", fixture.get(0).id());
        assertEquals("Asha Rao", fixture.get(0).holder());
        assertEquals("ACC-B", fixture.get(1).id());
        assertEquals("Bala Iyer", fixture.get(1).holder());
        for (Account account : fixture) {
            assertEquals(100_000L, account.balanceMinor());
            assertEquals(100_000L, account.openingMinor());
        }
        assertEquals("INR", Account.CURRENCY);
    }
}
`````

## `variants/onion/src/test/java/com/senior/pocketbank/core/model/probe/ModelUsesServiceProbe.java`

`````java
package com.senior.pocketbank.core.model.probe;

import com.senior.pocketbank.core.service.TransferDomainService;

/**
 * VIOLATION PROBE (never instantiated, test-only): a class in the centre ring {@code core.model} that depends on the domain
 * service ring around it. It violates {@code ArchitectureRules.onionRings()} (the domain model may only be used by outer
 * rings, never use them) and {@code ArchitectureRules.modelIsSelfContained()}.
 */
public final class ModelUsesServiceProbe {

    private final TransferDomainService service = new TransferDomainService();

    /** Uses the service so that the dependency is a real one in the class file. */
    public long limit() {
        return service == null ? 0 : TransferDomainService.MIN_AMOUNT_MINOR;
    }
}
`````

## `variants/onion/src/test/java/com/senior/pocketbank/core/repository/probe/RepositoryUsesSpringProbe.java`

`````java
package com.senior.pocketbank.core.repository.probe;

import org.springframework.core.env.Environment;

/**
 * VIOLATION PROBE (never instantiated, test-only, deliberately NOT annotated so component scanning ignores it): a class in
 * the domain-service ring {@code core.repository} that depends on a Spring type. It violates
 * {@code ArchitectureRules.innerRingsAreFrameworkFree()}: the inner rings may not import {@code org.springframework}.
 */
public final class RepositoryUsesSpringProbe {

    private Environment environment;

    /** Returns the field so that the dependency is a real one in the class file. */
    public Environment environment() {
        return environment;
    }
}
`````

## `variants/onion/src/test/java/com/senior/pocketbank/core/service/IdempotencyHasherPlainTest.java`

`````java
package com.senior.pocketbank.core.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

import org.junit.jupiter.api.Test;

/** Plain test (no Spring) of the request fingerprint used for idempotency. */
class IdempotencyHasherPlainTest {

    @Test
    void fingerprintIsSha256OfFromBarToBarAmount() throws Exception {
        String expected = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest("ACC-A|ACC-B|10000".getBytes(StandardCharsets.UTF_8)));
        assertEquals(expected, IdempotencyHasher.fingerprint("ACC-A", "ACC-B", 10000));
    }

    @Test
    void fingerprintIsSixtyFourLowercaseHexCharacters() {
        String hash = IdempotencyHasher.fingerprint("ACC-A", "ACC-B", 1);
        assertEquals(64, hash.length());
        assertTrue(hash.matches("[0-9a-f]{64}"), hash);
    }

    @Test
    void sameRequestGivesTheSameFingerprint() {
        assertEquals(IdempotencyHasher.fingerprint("ACC-A", "ACC-B", 500),
                IdempotencyHasher.fingerprint("ACC-A", "ACC-B", 500));
    }

    @Test
    void anyChangeOfTheRequestChangesTheFingerprint() {
        String base = IdempotencyHasher.fingerprint("ACC-A", "ACC-B", 500);
        assertNotEquals(base, IdempotencyHasher.fingerprint("ACC-A", "ACC-B", 501));
        assertNotEquals(base, IdempotencyHasher.fingerprint("ACC-B", "ACC-A", 500), "direction matters");
        assertNotEquals(base, IdempotencyHasher.fingerprint("ACC-A", "ACC-C", 500));
    }
}
`````

## `variants/onion/src/test/java/com/senior/pocketbank/core/service/TransferDomainServicePlainTest.java`

`````java
package com.senior.pocketbank.core.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.InsufficientFundsException;
import com.senior.pocketbank.core.model.InvalidAmountException;
import com.senior.pocketbank.core.model.LedgerEntry;
import com.senior.pocketbank.core.model.SameAccountException;
import com.senior.pocketbank.core.model.Transfer;

/**
 * Plain test (no Spring, no database, no fakes needed) of the domain service: the business rules of a transfer run as
 * ordinary method calls on ordinary values.
 */
class TransferDomainServicePlainTest {

    private final TransferDomainService domain = new TransferDomainService();
    private final Account asha = new Account("ACC-A", "Asha Rao", 100_000, 100_000);
    private final Account bala = new Account("ACC-B", "Bala Iyer", 100_000, 100_000);

    @Test
    void amountBoundariesAreInclusive() {
        assertDoesNotThrow(() -> domain.validateRequest("ACC-A", "ACC-B", 1));
        assertDoesNotThrow(() -> domain.validateRequest("ACC-A", "ACC-B", 100_000_000L));
    }

    @Test
    void amountOutsideTheRangeIsRejected() {
        assertThrows(InvalidAmountException.class, () -> domain.validateRequest("ACC-A", "ACC-B", 0));
        assertThrows(InvalidAmountException.class, () -> domain.validateRequest("ACC-A", "ACC-B", -5));
        assertThrows(InvalidAmountException.class, () -> domain.validateRequest("ACC-A", "ACC-B", 100_000_001L));
        assertThrows(InvalidAmountException.class, () -> domain.validateRequest("ACC-A", "ACC-B", Long.MIN_VALUE));
    }

    @Test
    void sameAccountIsRejectedAfterTheAmountCheck() {
        assertThrows(SameAccountException.class, () -> domain.validateRequest("ACC-A", "ACC-A", 100));
        assertThrows(InvalidAmountException.class, () -> domain.validateRequest("ACC-A", "ACC-A", 0),
                "the amount is judged before the accounts");
    }

    @Test
    void planDebitsTheSourceAndCreditsTheTarget() {
        TransferDomainService.Plan plan = domain.plan(asha, bala, 10_000);
        assertEquals(90_000, plan.source().balanceMinor());
        assertEquals(110_000, plan.target().balanceMinor());
        assertEquals(10_000, plan.amountMinor());
        assertEquals(200_000, plan.source().balanceMinor() + plan.target().balanceMinor(), "no money is created");
    }

    @Test
    void planDoesNotChangeTheInputAccounts() {
        domain.plan(asha, bala, 10_000);
        assertEquals(100_000, asha.balanceMinor());
        assertEquals(100_000, bala.balanceMinor());
    }

    @Test
    void transferOfExactlyTheBalanceIsAllowed() {
        TransferDomainService.Plan plan = domain.plan(asha, bala, 100_000);
        assertEquals(0, plan.source().balanceMinor());
        assertEquals(200_000, plan.target().balanceMinor());
    }

    @Test
    void oneUnitMoreThanTheBalanceIsRefused() {
        assertThrows(InsufficientFundsException.class, () -> domain.plan(asha, bala, 100_001));
    }

    @Test
    void transferRecordCarriesTheNewBalancesAndTheFingerprint() {
        TransferDomainService.Plan plan = domain.plan(asha, bala, 10_000);
        Transfer transfer = domain.transferOf("TRF-000001", "key-0000001", "hash", plan, "2026-01-02T03:04:05Z");
        assertEquals("TRF-000001", transfer.id());
        assertEquals("key-0000001", transfer.idempotencyKey());
        assertEquals("hash", transfer.requestHash());
        assertEquals("ACC-A", transfer.fromAccount());
        assertEquals("ACC-B", transfer.toAccount());
        assertEquals(10_000, transfer.amountMinor());
        assertEquals(90_000, transfer.fromBalanceMinor());
        assertEquals(110_000, transfer.toBalanceMinor());
        assertEquals("2026-01-02T03:04:05Z", transfer.createdAt());
    }

    @Test
    void ledgerLinesAreOneDebitAndOneCreditWithTheBalanceAfter() {
        TransferDomainService.Plan plan = domain.plan(asha, bala, 10_000);
        Transfer transfer = domain.transferOf("TRF-000001", "key-0000001", "hash", plan, "2026-01-02T03:04:05Z");
        LedgerEntry debit = domain.debitEntry(transfer);
        LedgerEntry credit = domain.creditEntry(transfer);
        assertEquals(LedgerEntry.Direction.DEBIT, debit.direction());
        assertEquals("ACC-A", debit.accountId());
        assertEquals(90_000, debit.balanceAfterMinor());
        assertEquals(LedgerEntry.Direction.CREDIT, credit.direction());
        assertEquals("ACC-B", credit.accountId());
        assertEquals(110_000, credit.balanceAfterMinor());
        assertEquals("TRF-000001", debit.transferId());
        assertEquals("TRF-000001", credit.transferId());
        assertEquals(10_000, debit.amountMinor());
        assertEquals(10_000, credit.amountMinor());
    }
}
`````

## `variants/onion/src/test/java/com/senior/pocketbank/core/service/probe/ServiceUsesApplicationProbe.java`

`````java
package com.senior.pocketbank.core.service.probe;

import com.senior.pocketbank.application.TransferApplicationService;

/**
 * VIOLATION PROBE (never instantiated, test-only): a class in the domain-service ring {@code core.service} that depends on
 * the application ring, which sits OUTSIDE it. It violates {@code ArchitectureRules.onionRings()}: application services may
 * only be accessed by the adapters.
 */
public final class ServiceUsesApplicationProbe {

    private TransferApplicationService application;

    /** Returns the field so that the dependency is a real one in the class file. */
    public TransferApplicationService application() {
        return application;
    }
}
`````

## `variants/onion/src/test/java/com/senior/pocketbank/infrastructure/config/StartupChecksTest.java`

`````java
package com.senior.pocketbank.infrastructure.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.core.env.Environment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

/**
 * Unit test of the startup checks (ADR-014). No Spring context is started: the checks are built by hand over a plain
 * environment. The class imports Spring, so its name does not end with PlainTest. No secret is needed: the "password" is a
 * throw-away number computed in the test.
 */
class StartupChecksTest {

    private static Environment environment(String address, String password) {
        Map<String, Object> values = new HashMap<>();
        if (address != null) {
            values.put("server.address", address);
        }
        if (password != null) {
            values.put("spring.datasource.password", password);
        }
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().addFirst(new MapPropertySource("test", values));
        return environment;
    }

    private static StartupChecks checks(String persistence, String address, String password) {
        return new StartupChecks(new PocketBankProperties(persistence, new PocketBankProperties.Lab(false)),
                environment(address, password));
    }

    @Test
    void memoryOnLoopbackIsAccepted() {
        assertDoesNotThrow(() -> checks("memory", "127.0.0.1", "").validate());
    }

    @Test
    void jdbcWithAPasswordIsAccepted() {
        String throwAway = String.valueOf(System.nanoTime());
        assertDoesNotThrow(() -> checks("jdbc", "127.0.0.1", throwAway).validate());
    }

    @Test
    void jdbcWithoutAPasswordIsRefusedAndTheMessageNamesTheVariableNotAValue() {
        for (String password : new String[] {null, "", "   "}) {
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> checks("jdbc", "127.0.0.1", password).validate());
            assertTrue(e.getMessage().contains("PB_DB_PASSWORD"), e.getMessage());
        }
    }

    @Test
    void anUnknownPersistenceValueIsRefused() {
        for (String persistence : new String[] {"postgres", "", "JDBC", null}) {
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> checks(persistence, "127.0.0.1", "").validate());
            assertTrue(e.getMessage().contains("pocketbank.persistence"), e.getMessage());
        }
    }

    @Test
    void onlyLoopbackAddressesAreAccepted() {
        for (String ok : new String[] {"127.0.0.1", "127.5.5.5", "localhost", "::1"}) {
            assertTrue(StartupChecks.isLoopback(ok), ok);
        }
        for (String bad : new String[] {"0.0.0.0", "192.168.1.5", "example.org", "", null}) {
            assertFalse(StartupChecks.isLoopback(bad), String.valueOf(bad));
        }
        assertThrows(IllegalStateException.class, () -> checks("memory", "0.0.0.0", "").validate());
        assertThrows(IllegalStateException.class, () -> checks("memory", null, "").validate());
    }
}
`````

## `variants/onion/src/test/java/com/senior/pocketbank/infrastructure/persistence/jdbc/JdbcAdapterTest.java`

`````java
package com.senior.pocketbank.infrastructure.persistence.jdbc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import com.senior.pocketbank.application.AuditApplicationService;
import com.senior.pocketbank.application.TransferApplicationService;
import com.senior.pocketbank.application.TransferCommand;
import com.senior.pocketbank.application.TransferFailedException;
import com.senior.pocketbank.application.TransferResult;
import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.Transfer;
import com.senior.pocketbank.core.repository.AccountRepository;
import com.senior.pocketbank.core.repository.DuplicateIdempotencyKeyException;
import com.senior.pocketbank.core.repository.FailurePoint;
import com.senior.pocketbank.core.repository.FaultPoint;
import com.senior.pocketbank.core.repository.FixtureRepository;
import com.senior.pocketbank.core.repository.LedgerRepository;
import com.senior.pocketbank.core.repository.TransferRepository;
import com.senior.pocketbank.core.repository.UnitOfWork;
import com.senior.pocketbank.core.service.TransferDomainService;
import com.senior.pocketbank.infrastructure.config.SpringUnitOfWork;

/**
 * Adapter test of the JDBC persistence against a real PostgreSQL (schema {@code pb_onion}, role {@code pocketbank_app}).
 * Skipped unless the environment variable {@code PB_DB_PASSWORD} is set AND the database answers on 127.0.0.1:20605. The
 * password is read from the environment only. It proves what the memory adapter can only imitate: a REAL rollback, the
 * ascending row-lock order, and the translation of a unique-key violation into a replay under concurrency.
 */
@EnabledIfEnvironmentVariable(named = "PB_DB_PASSWORD", matches = ".+")
class JdbcAdapterTest {

    private static final String URL = "jdbc:postgresql://127.0.0.1:20605/pocketbank?currentSchema=pb_onion";
    private static final String USER = "pocketbank_app";
    private static final int THREADS = 20;

    private static DriverManagerDataSource dataSource;
    private static boolean reachable;

    private final AtomicReference<FailurePoint> armed = new AtomicReference<>(FailurePoint.NONE);

    private UnitOfWork unitOfWork;
    private AccountRepository accounts;
    private TransferRepository transfers;
    private LedgerRepository ledger;
    private FixtureRepository fixture;
    private TransferApplicationService transferService;
    private AuditApplicationService auditService;

    @BeforeAll
    static void connect() {
        dataSource = new DriverManagerDataSource(URL, USER, System.getenv("PB_DB_PASSWORD"));
        try (Connection connection = dataSource.getConnection()) {
            reachable = connection.isValid(5);
        } catch (SQLException e) {
            reachable = false;
        }
        assumeTrue(reachable, "no PostgreSQL answers on 127.0.0.1:20605 with the given password: JDBC adapter tests skipped");
    }

    @BeforeEach
    void setUp() {
        JdbcClient jdbc = JdbcClient.create(dataSource);
        new SchemaInitializer(jdbc).initialize();
        unitOfWork = new SpringUnitOfWork(new DataSourceTransactionManager(dataSource));
        accounts = new JdbcAccountRepository(jdbc);
        transfers = new JdbcTransferRepository(jdbc);
        ledger = new JdbcLedgerRepository(jdbc);
        fixture = new JdbcFixtureRepository(jdbc);
        armed.set(FailurePoint.NONE);
        FaultPoint faults = point -> {
            if (armed.get() != FailurePoint.NONE && armed.get() == point) {
                throw new IllegalStateException("test failure at " + point);
            }
        };
        transferService = new TransferApplicationService(new TransferDomainService(), unitOfWork, accounts, transfers,
                ledger, faults, Clock.systemUTC());
        auditService = new AuditApplicationService(unitOfWork, accounts, transfers, ledger);
        unitOfWork.inTransaction(fixture::reset);
    }

    private long balance(String id) {
        return accounts.findById(id).orElseThrow().balanceMinor();
    }

    private TransferResult transfer(String key, String from, String to, long amount) {
        return transferService.transfer(new TransferCommand(key, from, to, amount));
    }

    private static List<TransferResult> runAll(List<Callable<TransferResult>> tasks) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
        try {
            List<Future<TransferResult>> futures = new ArrayList<>();
            for (Callable<TransferResult> task : tasks) {
                futures.add(pool.submit(task));
            }
            List<TransferResult> results = new ArrayList<>();
            for (Future<TransferResult> future : futures) {
                results.add(future.get(60, TimeUnit.SECONDS));
            }
            return results;
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void schemaInitializationIsIdempotentAndKeepsExistingData() {
        transfer("jdbc-key-00001", "ACC-A", "ACC-B", 10_000);
        new SchemaInitializer(JdbcClient.create(dataSource)).initialize();
        assertEquals(90_000, balance("ACC-A"), "a second initialisation must not overwrite the accounts");
        assertEquals(2, accounts.findAll().size());
    }

    @Test
    void standardTransferIsPersistedWithItsLedgerAndABalancedAudit() {
        TransferResult result = transfer("jdbc-key-00001", "ACC-A", "ACC-B", 10_000);
        assertFalse(result.replayed());
        assertEquals("TRF-000001", result.transfer().transferId(), "reset restarts the database sequence");
        assertEquals(90_000, balance("ACC-A"));
        assertEquals(110_000, balance("ACC-B"));
        assertEquals(2, ledger.count());
        assertEquals(1, transfers.count());
        assertTrue(auditService.summary().balanced());
        TransferResult replay = transfer("jdbc-key-00001", "ACC-A", "ACC-B", 10_000);
        assertTrue(replay.replayed());
        assertEquals(result.transfer(), replay.transfer(), "the stored row reproduces the same body, createdAt included");
    }

    @Test
    void failureAfterDebitIsRolledBackByTheDatabase() {
        assertRealRollbackAt(FailurePoint.AFTER_DEBIT);
    }

    @Test
    void failureAfterCreditIsRolledBackByTheDatabase() {
        assertRealRollbackAt(FailurePoint.AFTER_CREDIT);
    }

    private void assertRealRollbackAt(FailurePoint point) {
        armed.set(point);
        assertThrows(TransferFailedException.class, () -> transfer("jdbc-key-00001", "ACC-A", "ACC-B", 10_000));
        assertEquals(100_000, balance("ACC-A"));
        assertEquals(100_000, balance("ACC-B"));
        assertEquals(0, ledger.count());
        assertEquals(0, transfers.count());
        assertTrue(transfers.findByIdempotencyKey("jdbc-key-00001").isEmpty(), "the key was rolled back too");
        armed.set(FailurePoint.NONE);
        assertFalse(transfer("jdbc-key-00001", "ACC-A", "ACC-B", 10_000).replayed(), "the same key succeeds afterwards");
        assertTrue(auditService.summary().balanced());
    }

    @Test
    void lockForTransferReturnsAscendingIdOrderWhateverTheArgumentOrder() {
        List<String> forward = unitOfWork.inTransaction(
                () -> accounts.lockForTransfer("ACC-A", "ACC-B").stream().map(Account::id).toList());
        List<String> backward = unitOfWork.inTransaction(
                () -> accounts.lockForTransfer("ACC-B", "ACC-A").stream().map(Account::id).toList());
        assertEquals(List.of("ACC-A", "ACC-B"), forward);
        assertEquals(List.of("ACC-A", "ACC-B"), backward);
    }

    @Test
    void theRepositoryTranslatesAUniqueKeyViolationIntoItsOwnException() {
        Transfer first = new Transfer("TRF-000001", "jdbc-key-00001", "hash", "ACC-A", "ACC-B", 100, 99_900, 100_100,
                "2026-01-02T03:04:05Z");
        Transfer second = new Transfer("TRF-000002", "jdbc-key-00001", "hash", "ACC-A", "ACC-B", 100, 99_900, 100_100,
                "2026-01-02T03:04:05Z");
        assertThrows(DuplicateIdempotencyKeyException.class, () -> unitOfWork.inTransaction(() -> {
            transfers.save(first);
            transfers.save(second);
            return null;
        }));
        assertEquals(0, transfers.count(), "the unit of work rolled the first insert back too");
    }

    @Test
    @Timeout(120)
    void parallelRequestsWithTheSameKeyAreAnsweredAsReplaysNeverAsFailures() throws Exception {
        int callers = 8;
        CyclicBarrier start = new CyclicBarrier(callers);
        List<Callable<TransferResult>> tasks = new ArrayList<>();
        for (int i = 0; i < callers; i++) {
            tasks.add(() -> {
                start.await(30, TimeUnit.SECONDS);
                return transfer("jdbc-same-key-1", "ACC-A", "ACC-B", 10_000);
            });
        }
        List<TransferResult> results = runAll(tasks);
        assertEquals(1, results.stream().filter(r -> !r.replayed()).count(), "exactly one request executed the transfer");
        assertEquals(callers - 1L, results.stream().filter(TransferResult::replayed).count());
        assertEquals(90_000, balance("ACC-A"));
        assertEquals(110_000, balance("ACC-B"));
        assertEquals(1, transfers.count());
    }

    @Test
    @Timeout(120)
    void twentyParallelOppositeTransfersNeitherDeadlockNorUnbalanceTheBooks() throws Exception {
        CyclicBarrier start = new CyclicBarrier(THREADS);
        List<Callable<TransferResult>> tasks = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            boolean forward = i < THREADS / 2;
            String key = String.format("jdbc-par-%s-%02d", forward ? "ab" : "ba", i);
            tasks.add(() -> {
                start.await(30, TimeUnit.SECONDS);
                return transfer(key, forward ? "ACC-A" : "ACC-B", forward ? "ACC-B" : "ACC-A", 1_000);
            });
        }
        List<TransferResult> results = runAll(tasks);
        assertEquals(THREADS, results.size());
        assertEquals(100_000, balance("ACC-A"));
        assertEquals(100_000, balance("ACC-B"));
        assertTrue(auditService.summary().balanced());
        assertEquals(THREADS, transfers.count());
    }

    @Test
    void resetRestoresTheFixtureAndRestartsTheSequence() {
        transfer("jdbc-key-00001", "ACC-A", "ACC-B", 10_000);
        int restored = unitOfWork.inTransaction(fixture::reset);
        assertEquals(2, restored);
        assertEquals(100_000, balance("ACC-A"));
        assertEquals(0, transfers.count());
        assertEquals(0, ledger.count());
        assertEquals("TRF-000001", transfer("jdbc-key-00001", "ACC-A", "ACC-B", 10_000).transfer().transferId());
    }
}
`````

## `variants/onion/src/test/java/com/senior/pocketbank/infrastructure/persistence/memory/MemoryConcurrencyAdapterTest.java`

`````java
package com.senior.pocketbank.infrastructure.persistence.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.pocketbank.application.AuditSummary;
import com.senior.pocketbank.application.TransferCommand;
import com.senior.pocketbank.application.TransferResult;

/**
 * Adapter test of the memory persistence under concurrency: one global lock serialises the units of work, so parallel
 * transfers in both directions neither deadlock nor create or destroy money. Threads start together through a barrier; every
 * wait is bounded.
 */
class MemoryConcurrencyAdapterTest {

    private static final int THREADS = 20;

    private static List<TransferResult> runAll(List<Callable<TransferResult>> tasks) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
        try {
            List<Future<TransferResult>> futures = new ArrayList<>();
            for (Callable<TransferResult> task : tasks) {
                futures.add(pool.submit(task));
            }
            List<TransferResult> results = new ArrayList<>();
            for (Future<TransferResult> future : futures) {
                results.add(future.get(30, TimeUnit.SECONDS));
            }
            return results;
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    @Timeout(60)
    void twentyParallelOppositeTransfersAllSucceedAndKeepTheBooksBalanced() throws Exception {
        MemoryWorld world = new MemoryWorld();
        CyclicBarrier start = new CyclicBarrier(THREADS);
        List<Callable<TransferResult>> tasks = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            boolean forward = i < THREADS / 2;
            String key = String.format("par-%s-%02d", forward ? "ab" : "ba", i);
            tasks.add(() -> {
                start.await(20, TimeUnit.SECONDS);
                return world.transferService.transfer(
                        new TransferCommand(key, forward ? "ACC-A" : "ACC-B", forward ? "ACC-B" : "ACC-A", 1_000));
            });
        }
        List<TransferResult> results = runAll(tasks);
        assertEquals(THREADS, results.size());
        for (TransferResult result : results) {
            assertFalse(result.replayed());
        }
        assertEquals(100_000, world.accounts.findById("ACC-A").orElseThrow().balanceMinor());
        assertEquals(100_000, world.accounts.findById("ACC-B").orElseThrow().balanceMinor());
        AuditSummary audit = world.auditService.summary();
        assertTrue(audit.balanced());
        assertEquals(THREADS, audit.transfers());
        assertEquals(2L * THREADS, audit.ledgerEntries());
    }

    @Test
    @Timeout(60)
    void parallelRequestsWithTheSameKeyMoveMoneyExactlyOnce() throws Exception {
        MemoryWorld world = new MemoryWorld();
        int callers = 8;
        CyclicBarrier start = new CyclicBarrier(callers);
        List<Callable<TransferResult>> tasks = new ArrayList<>();
        for (int i = 0; i < callers; i++) {
            tasks.add(() -> {
                start.await(20, TimeUnit.SECONDS);
                return world.transferService.transfer(new TransferCommand("same-key-0001", "ACC-A", "ACC-B", 10_000));
            });
        }
        List<TransferResult> results = runAll(tasks);
        long created = results.stream().filter(r -> !r.replayed()).count();
        long replays = results.stream().filter(TransferResult::replayed).count();
        assertEquals(1, created, "exactly one request executed the transfer");
        assertEquals(callers - 1, replays, "all others were answered as replays");
        assertEquals(90_000, world.accounts.findById("ACC-A").orElseThrow().balanceMinor());
        assertEquals(110_000, world.accounts.findById("ACC-B").orElseThrow().balanceMinor());
        assertEquals(1, world.auditService.summary().transfers());
    }

    @Test
    @Timeout(60)
    void anAuditRunningDuringTransfersAlwaysSeesBalancedBooks() throws Exception {
        MemoryWorld world = new MemoryWorld();
        CyclicBarrier start = new CyclicBarrier(THREADS + 1);
        List<Callable<TransferResult>> tasks = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            boolean forward = i % 2 == 0;
            String key = String.format("aud-%02d-key", i);
            tasks.add(() -> {
                start.await(20, TimeUnit.SECONDS);
                return world.transferService.transfer(
                        new TransferCommand(key, forward ? "ACC-A" : "ACC-B", forward ? "ACC-B" : "ACC-A", 500));
            });
        }
        ExecutorService auditor = Executors.newSingleThreadExecutor();
        try {
            Future<Boolean> allBalanced = auditor.submit(() -> {
                start.await(20, TimeUnit.SECONDS);
                boolean balanced = true;
                for (int i = 0; i < 50; i++) {
                    balanced &= world.auditService.summary().balanced();
                }
                return balanced;
            });
            runAll(tasks);
            assertTrue(allBalanced.get(30, TimeUnit.SECONDS), "a read-only unit of work never sees a half-applied transfer");
        } finally {
            auditor.shutdownNow();
        }
    }
}
`````

## `variants/onion/src/test/java/com/senior/pocketbank/infrastructure/persistence/memory/MemoryRepositoriesAdapterTest.java`

`````java
package com.senior.pocketbank.infrastructure.persistence.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.LedgerEntry;
import com.senior.pocketbank.core.model.Transfer;
import com.senior.pocketbank.core.repository.DuplicateIdempotencyKeyException;

/**
 * Adapter test of the memory repositories: ordering guarantees (accounts by id, ascending lock order whatever the argument
 * order, ledger oldest first), the sequence, the idempotency lookup and the duplicate-key contract.
 */
class MemoryRepositoriesAdapterTest {

    private MemoryWorld world;

    @BeforeEach
    void setUp() {
        world = new MemoryWorld();
    }

    private static Transfer transfer(String id, String key) {
        return new Transfer(id, key, "hash", "ACC-A", "ACC-B", 100, 99_900, 100_100, "2026-01-02T03:04:05Z");
    }

    @Test
    void findAllReturnsTheFixtureOrderedById() {
        List<Account> all = world.accounts.findAll();
        assertEquals(List.of("ACC-A", "ACC-B"), all.stream().map(Account::id).toList());
        world.accounts.save(new Account("ACC-0", "Zero Holder", 1, 1));
        assertEquals(List.of("ACC-0", "ACC-A", "ACC-B"), world.accounts.findAll().stream().map(Account::id).toList());
    }

    @Test
    void lockForTransferReturnsAscendingIdOrderWhateverTheArgumentOrder() {
        assertEquals(List.of("ACC-A", "ACC-B"),
                world.accounts.lockForTransfer("ACC-A", "ACC-B").stream().map(Account::id).toList());
        assertEquals(List.of("ACC-A", "ACC-B"),
                world.accounts.lockForTransfer("ACC-B", "ACC-A").stream().map(Account::id).toList());
    }

    @Test
    void lockForTransferOmitsAccountsThatDoNotExist() {
        assertEquals(List.of("ACC-B"), world.accounts.lockForTransfer("ACC-Z", "ACC-B").stream().map(Account::id).toList());
        assertEquals(List.of("ACC-A"), world.accounts.lockForTransfer("ACC-A", "bad_id").stream().map(Account::id).toList());
        assertTrue(world.accounts.lockForTransfer("ACC-Y", "ACC-Z").isEmpty());
    }

    @Test
    void transferIdsFollowTheSequenceFromOne() {
        assertEquals("TRF-000001", world.transfers.nextTransferId());
        assertEquals("TRF-000002", world.transfers.nextTransferId());
        assertEquals("TRF-000003", world.transfers.nextTransferId());
    }

    @Test
    void aStoredTransferIsFoundByIdAndByKey() {
        Transfer stored = transfer("TRF-000001", "key-0000001");
        world.transfers.save(stored);
        assertEquals(stored, world.transfers.findById("TRF-000001").orElseThrow());
        assertEquals(stored, world.transfers.findByIdempotencyKey("key-0000001").orElseThrow());
        assertTrue(world.transfers.findById("TRF-000002").isEmpty());
        assertTrue(world.transfers.findByIdempotencyKey("other-key-01").isEmpty());
        assertEquals(1, world.transfers.count());
    }

    @Test
    void aDuplicateIdempotencyKeyIsRefusedAndStoresNothing() {
        world.transfers.save(transfer("TRF-000001", "key-0000001"));
        assertThrows(DuplicateIdempotencyKeyException.class,
                () -> world.transfers.save(transfer("TRF-000002", "key-0000001")));
        assertEquals(1, world.transfers.count());
        assertTrue(world.transfers.findById("TRF-000002").isEmpty());
    }

    @Test
    void ledgerLinesComeBackOldestFirstPerAccount() {
        world.ledger.append(new LedgerEntry("TRF-000001", "ACC-A", LedgerEntry.Direction.DEBIT, 100, 99_900));
        world.ledger.append(new LedgerEntry("TRF-000001", "ACC-B", LedgerEntry.Direction.CREDIT, 100, 100_100));
        world.ledger.append(new LedgerEntry("TRF-000002", "ACC-A", LedgerEntry.Direction.CREDIT, 50, 99_950));
        List<LedgerEntry> forA = world.ledger.findByAccount("ACC-A");
        assertEquals(List.of("TRF-000001", "TRF-000002"), forA.stream().map(LedgerEntry::transferId).toList());
        assertEquals(1, world.ledger.findByAccount("ACC-B").size());
        assertEquals(3, world.ledger.count());
        assertTrue(world.ledger.findByAccount("ACC-Z").isEmpty());
    }

    @Test
    void transfersAcrossTheRealServiceWriteLedgerLinesInApplicationOrder() {
        world.transferService.transfer(new com.senior.pocketbank.application.TransferCommand("memory-key-0001", "ACC-B",
                "ACC-A", 700));
        List<LedgerEntry> all = world.ledger.findByAccount("ACC-B");
        assertEquals(LedgerEntry.Direction.DEBIT, all.get(0).direction(), "the sender's DEBIT line is written first");
        assertEquals(99_300, all.get(0).balanceAfterMinor());
        assertEquals(LedgerEntry.Direction.CREDIT, world.ledger.findByAccount("ACC-A").get(0).direction());
    }
}
`````

## `variants/onion/src/test/java/com/senior/pocketbank/infrastructure/persistence/memory/MemoryUnitOfWorkAdapterTest.java`

`````java
package com.senior.pocketbank.infrastructure.persistence.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.pocketbank.application.TransferCommand;
import com.senior.pocketbank.application.TransferFailedException;
import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.LedgerEntry;
import com.senior.pocketbank.core.repository.FailurePoint;

/**
 * Adapter test of the memory persistence: the unit of work takes the global lock, snapshots ALL state and restores it on
 * any exception (the memory counterpart of a database rollback). No Spring context; the adapter is built by hand.
 */
class MemoryUnitOfWorkAdapterTest {

    private MemoryWorld world;

    @BeforeEach
    void setUp() {
        world = new MemoryWorld();
    }

    private long balance(String id) {
        return world.accounts.findById(id).orElseThrow().balanceMinor();
    }

    @Test
    void aSuccessfulUnitOfWorkKeepsItsWrites() {
        world.unitOfWork.inTransaction(() -> {
            world.accounts.save(new Account("ACC-A", "Asha Rao", 5, 100_000));
            return null;
        });
        assertEquals(5, balance("ACC-A"));
    }

    @Test
    void anExceptionRestoresAccountsTransfersLedgerAndSequence() {
        IllegalStateException boom = new IllegalStateException("boom");
        IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> world.unitOfWork.inTransaction(() -> {
            world.accounts.save(new Account("ACC-A", "Asha Rao", 1, 100_000));
            String id = world.transfers.nextTransferId();
            world.ledger.append(new LedgerEntry(id, "ACC-A", LedgerEntry.Direction.DEBIT, 99_999, 1));
            throw boom;
        }));
        assertSame(boom, thrown, "the same exception is rethrown unchanged");
        assertEquals(100_000, balance("ACC-A"), "accounts restored");
        assertEquals(0, world.ledger.count(), "ledger restored");
        assertEquals(0, world.transfers.count(), "transfers restored");
        assertEquals("TRF-000001", world.transfers.nextTransferId(), "the sequence is part of the snapshot");
    }

    @Test
    void anErrorAlsoRestoresTheSnapshot() {
        assertThrows(AssertionError.class, () -> world.unitOfWork.inTransaction(() -> {
            world.accounts.save(new Account("ACC-A", "Asha Rao", 1, 100_000));
            throw new AssertionError("fatal");
        }));
        assertEquals(100_000, balance("ACC-A"));
    }

    @Test
    void theLockIsReleasedAfterAFailure() throws Exception {
        assertThrows(IllegalStateException.class, () -> world.unitOfWork.inTransaction(() -> {
            throw new IllegalStateException("boom");
        }));
        assertFalse(world.store.isLocked(), "the failed unit of work released the global lock");
        // another thread can enter at once
        CompletableFuture<Long> other = CompletableFuture.supplyAsync(
                () -> world.unitOfWork.inTransaction(() -> world.accounts.findById("ACC-B").orElseThrow().balanceMinor()));
        assertEquals(100_000L, other.get(10, TimeUnit.SECONDS));
    }

    @Test
    void nestedUnitsOfWorkAreRefusedAndLeaveTheStateConsistent() {
        assertThrows(IllegalStateException.class, () -> world.unitOfWork.inTransaction(
                () -> world.unitOfWork.inTransaction(() -> "inner")));
        assertFalse(world.store.isLocked());
        assertEquals(100_000, balance("ACC-A"));
        assertEquals("ok", world.unitOfWork.inTransaction(() -> "ok"), "the store is usable afterwards");
    }

    @Test
    void aReadOnlyUnitOfWorkHoldsTheLockAndReleasesIt() {
        assertTrue(world.unitOfWork.inReadOnlyTransaction(() -> world.store.isLocked()));
        assertFalse(world.store.isLocked());
        assertThrows(IllegalStateException.class, () -> world.unitOfWork.inReadOnlyTransaction(() -> {
            throw new IllegalStateException("boom");
        }));
        assertFalse(world.store.isLocked());
    }

    @Test
    void resetRestoresTheFixtureAndRestartsTheSequence() {
        world.unitOfWork.inTransaction(() -> {
            world.accounts.save(new Account("ACC-A", "Asha Rao", 1, 100_000));
            world.transfers.nextTransferId();
            world.transfers.nextTransferId();
            return null;
        });
        int accounts = world.unitOfWork.inTransaction(world.fixture::reset);
        assertEquals(2, accounts);
        assertEquals(100_000, balance("ACC-A"));
        assertEquals("TRF-000001", world.transfers.nextTransferId());
    }

    @Test
    @Timeout(30)
    void aRolledBackTransferThroughTheRealServiceLeavesNothingAndGivesTheNumberBack() {
        world.arm(FailurePoint.AFTER_CREDIT);
        assertThrows(TransferFailedException.class,
                () -> world.transferService.transfer(new TransferCommand("memory-key-0001", "ACC-A", "ACC-B", 10_000)));
        assertEquals(100_000, balance("ACC-A"));
        assertEquals(100_000, balance("ACC-B"));
        assertEquals(0, world.ledger.count());
        assertEquals(0, world.transfers.count());
        assertTrue(world.transfers.findByIdempotencyKey("memory-key-0001").isEmpty(), "no key was stored");

        world.arm(FailurePoint.NONE);
        String id = world.transferService.transfer(new TransferCommand("memory-key-0001", "ACC-A", "ACC-B", 10_000))
                .transfer().transferId();
        assertEquals("TRF-000001", id, "the memory sequence is rolled back with everything else");
        assertTrue(world.auditService.summary().balanced());
    }
}
`````

## `variants/onion/src/test/java/com/senior/pocketbank/infrastructure/persistence/memory/MemoryWorld.java`

`````java
package com.senior.pocketbank.infrastructure.persistence.memory;

import java.time.Clock;

import com.senior.pocketbank.application.AccountApplicationService;
import com.senior.pocketbank.application.AuditApplicationService;
import com.senior.pocketbank.application.TransferApplicationService;
import com.senior.pocketbank.core.repository.AccountRepository;
import com.senior.pocketbank.core.repository.FailurePoint;
import com.senior.pocketbank.core.repository.FaultPoint;
import com.senior.pocketbank.core.repository.FixtureRepository;
import com.senior.pocketbank.core.repository.LedgerRepository;
import com.senior.pocketbank.core.repository.TransferRepository;
import com.senior.pocketbank.core.repository.UnitOfWork;
import com.senior.pocketbank.core.service.TransferDomainService;

/**
 * Test support (NOT a test): the real memory adapter and the real application services wired by hand, without a Spring
 * context. The fault point is armable from the test, so rollback can be proven against the real snapshot restore.
 */
final class MemoryWorld {

    final MemoryStore store = new MemoryStore();
    final UnitOfWork unitOfWork = new MemoryUnitOfWork(store);
    final AccountRepository accounts = new MemoryAccountRepository(store);
    final TransferRepository transfers = new MemoryTransferRepository(store);
    final LedgerRepository ledger = new MemoryLedgerRepository(store);
    final FixtureRepository fixture = new MemoryFixtureRepository(store);

    private volatile FailurePoint armed = FailurePoint.NONE;

    final FaultPoint faults = point -> {
        if (armed != FailurePoint.NONE && armed == point) {
            throw new IllegalStateException("test failure at " + point);
        }
    };

    final TransferApplicationService transferService = new TransferApplicationService(new TransferDomainService(),
            unitOfWork, accounts, transfers, ledger, faults, Clock.systemUTC());
    final AccountApplicationService accountService = new AccountApplicationService(unitOfWork, accounts, ledger);
    final AuditApplicationService auditService = new AuditApplicationService(unitOfWork, accounts, transfers, ledger);

    /** Arms (or with NONE disarms) the failure point. */
    void arm(FailurePoint point) {
        this.armed = point;
    }
}
`````

## `variants/onion/src/test/java/com/senior/pocketbank/infrastructure/web/WebJsonPlainTest.java`

`````java
package com.senior.pocketbank.infrastructure.web;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.senior.pocketbank.application.AccountView;
import com.senior.pocketbank.application.AuditSummary;
import com.senior.pocketbank.application.InvalidInputException;
import com.senior.pocketbank.application.LabInfo;
import com.senior.pocketbank.application.LedgerEntryView;
import com.senior.pocketbank.application.LedgerView;
import com.senior.pocketbank.application.NotFoundException;
import com.senior.pocketbank.application.ResetResult;
import com.senior.pocketbank.application.RuleViolationException;
import com.senior.pocketbank.application.TransferFailedException;
import com.senior.pocketbank.application.TransferView;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Plain test (no Spring context) of the web adapter's mapping helpers: the exact JSON text of every response shape (field
 * order is part of the contract), the status mapping of the application errors and the strict request reading.
 */
class WebJsonPlainTest {

    private static final Set<String> FIELDS = Set.of("fromAccount", "toAccount", "amountMinor");

    private final JsonMapper mapper = WebMapperConfig.create();
    private final BodyReader reader = new BodyReader(mapper);

    private JsonNode parse(String json) {
        return reader.readObject(json.getBytes(StandardCharsets.UTF_8), FIELDS);
    }

    private static String body(String amountJson) {
        return "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":" + amountJson + "}";
    }

    @Test
    void errorBodyListsStatusErrorMessageInThatOrder() {
        String json = ApiError.notFound().toJson(mapper);
        assertEquals("{\"status\":404,\"error\":\"not_found\",\"message\":\"no such resource\"}", json);
    }

    @Test
    void transferViewKeepsTheContractFieldOrder() {
        String json = mapper.writeValueAsString(new TransferView("TRF-000001", "ACC-A", "ACC-B", 10_000, "COMPLETED",
                90_000, 110_000, "2026-01-02T03:04:05Z"));
        assertEquals("{\"transferId\":\"TRF-000001\",\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\","
                + "\"amountMinor\":10000,\"status\":\"COMPLETED\",\"fromBalanceMinor\":90000,"
                + "\"toBalanceMinor\":110000,\"createdAt\":\"2026-01-02T03:04:05Z\"}", json);
    }

    @Test
    void accountListAndLedgerKeepTheContractFieldOrder() {
        String accounts = mapper.writeValueAsString(
                new Responses.AccountsBody(List.of(new AccountView("ACC-A", "Asha Rao", "INR", 100_000))));
        assertEquals("{\"accounts\":[{\"id\":\"ACC-A\",\"holder\":\"Asha Rao\",\"currency\":\"INR\","
                + "\"balanceMinor\":100000}]}", accounts);
        String ledger = mapper.writeValueAsString(new LedgerView("ACC-A",
                List.of(new LedgerEntryView("TRF-000001", "DEBIT", 10_000, 90_000))));
        assertEquals("{\"accountId\":\"ACC-A\",\"entries\":[{\"transferId\":\"TRF-000001\",\"direction\":\"DEBIT\","
                + "\"amountMinor\":10000,\"balanceAfterMinor\":90000}]}", ledger);
    }

    @Test
    void auditResetAndLabInfoKeepTheContractFieldOrder() {
        assertEquals("{\"accounts\":2,\"totalMinor\":200000,\"openingTotalMinor\":200000,\"balanced\":true,"
                + "\"transfers\":0,\"ledgerEntries\":0}",
                mapper.writeValueAsString(new AuditSummary(2, 200_000, 200_000, true, 0, 0)));
        assertEquals("{\"status\":\"reset\",\"accounts\":2}", mapper.writeValueAsString(new ResetResult("reset", 2)));
        assertEquals("{\"variant\":\"onion\",\"persistence\":\"memory\",\"transactionPlacement\":\"x\","
                + "\"failureAt\":\"NONE\",\"labEnabled\":true}",
                mapper.writeValueAsString(new LabInfo("onion", "memory", "x", "NONE", true)));
    }

    @Test
    void applicationErrorsMapToTheContractStatuses() {
        assertEquals(400, ApiExceptionHandler.statusOf(InvalidInputException.invalidRequest()));
        assertEquals(400, ApiExceptionHandler.statusOf(InvalidInputException.idempotencyKeyRequired()));
        assertEquals(404, ApiExceptionHandler.statusOf(NotFoundException.account()));
        assertEquals(404, ApiExceptionHandler.statusOf(NotFoundException.transfer()));
        assertEquals(422, ApiExceptionHandler.statusOf(RuleViolationException.insufficientFunds()));
        assertEquals(422, ApiExceptionHandler.statusOf(RuleViolationException.idempotencyKeyReused()));
        assertEquals(500, ApiExceptionHandler.statusOf(new TransferFailedException(new RuntimeException("x"))));
    }

    @Test
    void aWellFormedBodyIsReadAsATree() {
        JsonNode root = parse(" { \"amountMinor\" : 10000, \"toAccount\":\"ACC-B\",\n \"fromAccount\":\"ACC-A\" } ");
        assertEquals("ACC-A", BodyReader.requiredString(root, "fromAccount"));
        assertEquals("ACC-B", BodyReader.requiredString(root, "toAccount"));
        assertEquals(10_000L, BodyReader.requiredInteger(root, "amountMinor"));
    }

    @Test
    void everyMalformedBodyIsInvalidRequest() {
        List<String> bad = List.of(
                "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000",
                "{fromAccount:\"ACC-A\"}",
                "not json",
                "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,}",
                body("10000") + " {}",
                body("10000") + " x",
                body("10000") + body("10000"),
                "{\"fromAccount\":\"ACC-A\",\"fromAccount\":\"ACC-B\",\"toAccount\":\"ACC-B\",\"amountMinor\":1}",
                "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":1,\"note\":\"hi\"}",
                "[]",
                "12",
                "null",
                "\"text\"",
                "",
                "   ");
        for (String text : bad) {
            InvalidInputException e = assertThrows(InvalidInputException.class, () -> parse(text), text);
            assertEquals("invalid_request", e.code(), text);
        }
    }

    @Test
    void invalidUtf8IsInvalidRequest() {
        byte[] bytes = new byte[] {'{', (byte) 0xC3, (byte) 0x28, '}'};
        assertThrows(InvalidInputException.class, () -> reader.readObject(bytes, FIELDS));
    }

    @Test
    void amountMustBeAnIntegralNumberThatFitsALong() {
        assertEquals(1L, BodyReader.requiredInteger(parse(body("1")), "amountMinor"));
        assertEquals(Long.MIN_VALUE, BodyReader.requiredInteger(parse(body("-9223372036854775808")), "amountMinor"));
        assertEquals(Long.MAX_VALUE, BodyReader.requiredInteger(parse(body("9223372036854775807")), "amountMinor"));
        for (String amount : List.of("\"10000\"", "100.5", "1e3", "100.0", "99999999999999999999",
                "9223372036854775808", "true", "null", "[10000]", "{}")) {
            assertThrows(InvalidInputException.class,
                    () -> BodyReader.requiredInteger(parse(body(amount)), "amountMinor"), amount);
        }
        JsonNode withoutAmount = parse("{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\"}");
        assertThrows(InvalidInputException.class, () -> BodyReader.requiredInteger(withoutAmount, "amountMinor"));
    }

    @Test
    void accountFieldsMustBeJsonStrings() {
        for (String value : List.of("5", "null", "{}", "[\"ACC-A\"]", "true")) {
            JsonNode root = parse("{\"fromAccount\":" + value + ",\"toAccount\":\"ACC-B\",\"amountMinor\":1}");
            assertThrows(InvalidInputException.class, () -> BodyReader.requiredString(root, "fromAccount"), value);
        }
        JsonNode missing = parse("{\"toAccount\":\"ACC-B\",\"amountMinor\":1}");
        assertThrows(InvalidInputException.class, () -> BodyReader.requiredString(missing, "fromAccount"));
    }

    @Test
    void onlyApplicationJsonInUtf8IsAccepted() {
        assertDoesNotThrow(() -> BodyReader.checkContentType("application/json"));
        assertDoesNotThrow(() -> BodyReader.checkContentType("application/json; charset=UTF-8"));
        assertDoesNotThrow(() -> BodyReader.checkContentType("application/json;charset=utf-8"));
        for (String bad : new String[] {null, "text/plain", "application/xml", "application/json; charset=ISO-8859-1",
                "garbage", ""}) {
            ApiException e = assertThrows(ApiException.class, () -> BodyReader.checkContentType(bad), String.valueOf(bad));
            assertEquals(415, e.error().status());
            assertEquals("unsupported_media_type", e.error().error());
        }
        assertTrue(ApiError.unsupportedMediaType().message().length() > 0);
    }
}
`````

## `variants/onion/src/test/java/com/senior/pocketbank/support/FakeWorld.java`

`````java
package com.senior.pocketbank.support;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Supplier;

import com.senior.pocketbank.application.AccountApplicationService;
import com.senior.pocketbank.application.AuditApplicationService;
import com.senior.pocketbank.application.FaultSwitch;
import com.senior.pocketbank.application.LabApplicationService;
import com.senior.pocketbank.application.TransferApplicationService;
import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.DemoAccounts;
import com.senior.pocketbank.core.model.LedgerEntry;
import com.senior.pocketbank.core.model.Transfer;
import com.senior.pocketbank.core.repository.AccountRepository;
import com.senior.pocketbank.core.repository.DuplicateIdempotencyKeyException;
import com.senior.pocketbank.core.repository.FailurePoint;
import com.senior.pocketbank.core.repository.FaultPoint;
import com.senior.pocketbank.core.repository.FixtureRepository;
import com.senior.pocketbank.core.repository.LedgerRepository;
import com.senior.pocketbank.core.repository.TransferRepository;
import com.senior.pocketbank.core.repository.UnitOfWork;
import com.senior.pocketbank.core.service.TransferDomainService;

/**
 * Test support (NOT a test; no Spring): hand-written in-memory fakes of every repository interface of the domain ring plus
 * a recording unit of work and fault point, and the services wired over them. Plain tests of the inner rings use it, which
 * is the testability claim of the onion variant: no container, no database, no mocking library.
 *
 * <p>The fake unit of work restores a snapshot when the work throws, like a real transaction, and counts what happened so
 * tests can prove that the application service opened exactly one unit of work and let the failure leave it.
 */
public final class FakeWorld {

    private TreeMap<String, Account> accountMap = new TreeMap<>();
    private LinkedHashMap<String, Transfer> transferMap = new LinkedHashMap<>();
    private ArrayList<LedgerEntry> ledgerList = new ArrayList<>();
    private long sequence;

    private Transfer raceWinner;
    private boolean raceFired;
    private Runnable duringNextLock;

    /** Number of read-write units of work entered. */
    public int begun;
    /** Number of read-write units of work that completed normally. */
    public int committed;
    /** Number of read-write units of work that ended with an exception (state restored). */
    public int rolledBack;
    /** Number of read-only units of work entered. */
    public int readOnlyCalls;

    /** The account repository fake. */
    public final AccountRepository accounts = new FakeAccounts();
    /** The transfer repository fake. */
    public final TransferRepository transfers = new FakeTransfers();
    /** The ledger repository fake. */
    public final LedgerRepository ledger = new FakeLedger();
    /** The fixture repository fake. */
    public final FixtureRepository fixture = new FakeFixture();
    /** The unit of work fake. */
    public final UnitOfWork unitOfWork = new FakeUnit();
    /** The recording fault point that is also the lab switch. */
    public final FakeFault fault = new FakeFault();

    /** The transfer rules (real, pure Java). */
    public final TransferDomainService domain = new TransferDomainService();

    /** A fixed clock: 2026-01-02T03:04:05Z. */
    public final Clock clock = Clock.fixed(Instant.parse("2026-01-02T03:04:05Z"), ZoneOffset.UTC);

    private FakeWorld() {
        reset();
    }

    /** A world holding the two demo accounts and nothing else. */
    public static FakeWorld seeded() {
        return new FakeWorld();
    }

    /** The transfer service wired over the fakes. */
    public TransferApplicationService transferService() {
        return new TransferApplicationService(domain, unitOfWork, accounts, transfers, ledger, fault, clock);
    }

    /** The account service wired over the fakes. */
    public AccountApplicationService accountService() {
        return new AccountApplicationService(unitOfWork, accounts, ledger);
    }

    /** The audit service wired over the fakes. */
    public AuditApplicationService auditService() {
        return new AuditApplicationService(unitOfWork, accounts, transfers, ledger);
    }

    /** The lab service wired over the fakes (persistence reported as {@code memory}, lab on). */
    public LabApplicationService labService() {
        return new LabApplicationService(unitOfWork, fixture, fault, "memory", true);
    }

    // ---- inspection and tampering for tests ----------------------------------------------------------------------

    /** Balance of an account, failing the test with an exception when it is absent. */
    public long balanceOf(String id) {
        return accountMap.get(id).balanceMinor();
    }

    /** Number of stored transfers. */
    public int transferCount() {
        return transferMap.size();
    }

    /** A copy of the ledger in write order. */
    public List<LedgerEntry> ledgerEntries() {
        return List.copyOf(ledgerList);
    }

    /** Overwrites an account without going through any rule (to build a state the rules would never produce). */
    public void tamperAccount(Account account) {
        accountMap.put(account.id(), account);
    }

    /** Appends a ledger line without going through any rule. */
    public void tamperLedger(LedgerEntry entry) {
        ledgerList.add(entry);
    }

    /**
     * Simulates two concurrent requests with the same key: the next {@code save} of a transfer throws the duplicate-key
     * exception, and afterwards the given winner is "committed" and visible to lookups by its key.
     */
    public void raceOnNextSave(Transfer winner) {
        this.raceWinner = winner;
        this.raceFired = false;
    }

    /** Stores a transfer without going through any rule (a request that "committed" in another transaction). */
    public void tamperTransfer(Transfer transfer) {
        transferMap.put(transfer.id(), transfer);
    }

    /**
     * Simulates another request committing while this one waits for the account row locks: the action runs once, inside
     * the next {@code lockForTransfer}, before that call reads the rows (a locked read under read committed sees the
     * rows as the other transaction left them).
     */
    public void duringNextLock(Runnable action) {
        this.duringNextLock = action;
    }

    private void reset() {
        accountMap = new TreeMap<>();
        for (Account account : DemoAccounts.fixture()) {
            accountMap.put(account.id(), account);
        }
        transferMap = new LinkedHashMap<>();
        ledgerList = new ArrayList<>();
        sequence = 0;
    }

    // ---- fakes ---------------------------------------------------------------------------------------------------

    private final class FakeAccounts implements AccountRepository {
        @Override
        public List<Account> findAll() {
            return List.copyOf(accountMap.values());
        }

        @Override
        public Optional<Account> findById(String id) {
            return Optional.ofNullable(accountMap.get(id));
        }

        @Override
        public List<Account> lockForTransfer(String firstId, String secondId) {
            if (duringNextLock != null) {
                Runnable action = duringNextLock;
                duringNextLock = null;
                action.run();
            }
            String low = firstId.compareTo(secondId) <= 0 ? firstId : secondId;
            String high = low.equals(firstId) ? secondId : firstId;
            List<Account> found = new ArrayList<>();
            if (accountMap.containsKey(low)) {
                found.add(accountMap.get(low));
            }
            if (accountMap.containsKey(high)) {
                found.add(accountMap.get(high));
            }
            return found;
        }

        @Override
        public void save(Account account) {
            accountMap.put(account.id(), account);
        }
    }

    private final class FakeTransfers implements TransferRepository {
        @Override
        public Optional<Transfer> findByIdempotencyKey(String key) {
            if (raceFired && raceWinner.idempotencyKey().equals(key)) {
                return Optional.of(raceWinner);
            }
            return transferMap.values().stream().filter(t -> t.idempotencyKey().equals(key)).findFirst();
        }

        @Override
        public Optional<Transfer> findById(String transferId) {
            return Optional.ofNullable(transferMap.get(transferId));
        }

        @Override
        public String nextTransferId() {
            return Transfer.idFor(++sequence);
        }

        @Override
        public void save(Transfer transfer) {
            if (raceWinner != null && !raceFired) {
                raceFired = true;
                throw new DuplicateIdempotencyKeyException();
            }
            transferMap.put(transfer.id(), transfer);
        }

        @Override
        public long count() {
            return transferMap.size();
        }
    }

    private final class FakeLedger implements LedgerRepository {
        @Override
        public void append(LedgerEntry entry) {
            ledgerList.add(entry);
        }

        @Override
        public List<LedgerEntry> findByAccount(String accountId) {
            return ledgerList.stream().filter(e -> e.accountId().equals(accountId)).toList();
        }

        @Override
        public long count() {
            return ledgerList.size();
        }
    }

    private final class FakeFixture implements FixtureRepository {
        @Override
        public int reset() {
            FakeWorld.this.reset();
            return DemoAccounts.fixture().size();
        }
    }

    private final class FakeUnit implements UnitOfWork {
        @Override
        public <T> T inTransaction(Supplier<T> work) {
            begun++;
            TreeMap<String, Account> accountsBefore = new TreeMap<>(accountMap);
            LinkedHashMap<String, Transfer> transfersBefore = new LinkedHashMap<>(transferMap);
            ArrayList<LedgerEntry> ledgerBefore = new ArrayList<>(ledgerList);
            long sequenceBefore = sequence;
            try {
                T result = work.get();
                committed++;
                return result;
            } catch (RuntimeException failure) {
                accountMap = accountsBefore;
                transferMap = transfersBefore;
                ledgerList = ledgerBefore;
                sequence = sequenceBefore;
                rolledBack++;
                throw failure;
            }
        }

        @Override
        public <T> T inReadOnlyTransaction(Supplier<T> work) {
            readOnlyCalls++;
            return work.get();
        }
    }

    /** Recording fault point and lab switch in one (like the real lab bean, but it throws a plain IllegalStateException). */
    public static final class FakeFault implements FaultPoint, FaultSwitch {
        private FailurePoint armed = FailurePoint.NONE;
        private final List<FailurePoint> reached = new ArrayList<>();

        @Override
        public void reach(FailurePoint point) {
            reached.add(point);
            if (armed != FailurePoint.NONE && armed == point) {
                throw new IllegalStateException("test failure at " + point);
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

        /** The points reached so far, in order. */
        public List<FailurePoint> reached() {
            return List.copyOf(reached);
        }
    }
}
`````

## `contract/src/test/java/com/senior/pocketbank/contract/ContractClient.java`

`````java
package com.senior.pocketbank.contract;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Minimal blocking HTTP client of the shared black-box contract suite (role: test fixture, not production code).
 *
 * <p>It uses only the JDK ({@code java.net.http}) and has no Spring import, so the same suite can run against every
 * variant without sharing a single class with the code under test. The checked exceptions of {@link HttpClient} are
 * converted to unchecked ones so that the helper can be used inside lambdas and executor tasks. The instance is
 * thread safe (the JDK client is), which the parallel-transfer test relies on.
 */
public final class ContractClient {

    /**
     * Status, body and headers of one response.
     *
     * @param status  HTTP status code
     * @param body    response body as text (empty string when the response has no body)
     * @param headers response headers as delivered by the JDK client
     */
    public record Response(int status, String body, Map<String, List<String>> headers) {

        /** First value of a header (name compared case-insensitively) or null when the header is absent. */
        public String header(String name) {
            for (Map.Entry<String, List<String>> entry : headers.entrySet()) {
                if (entry.getKey().equalsIgnoreCase(name) && !entry.getValue().isEmpty()) {
                    return entry.getValue().get(0);
                }
            }
            return null;
        }
    }

    /** Per-request timeout: every call is bounded so that a hung server fails a test instead of blocking the build. */
    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    private final HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private final String base;

    /**
     * Creates a client for one server.
     *
     * @param baseUrl scheme, host and port such as {@code http://127.0.0.1:20602}; a trailing slash is removed
     */
    public ContractClient(String baseUrl) {
        this.base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    /** GET without extra headers. */
    public Response get(String path) {
        return send("GET", path, null, Map.of());
    }

    /** POST; a non-null body is sent as {@code application/json} unless the headers carry their own Content-Type. */
    public Response post(String path, String body, Map<String, String> headers) {
        return send("POST", path, body, headers);
    }

    /**
     * Sends any method. A null body means no request body; a non-null body (also the empty string) is sent as UTF-8 with
     * Content-Type {@code application/json}, which a caller header of the same name replaces.
     */
    public Response send(String method, String path, String body, Map<String, String> headers) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base + path)).timeout(TIMEOUT);
        if (body == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.method(method, HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
            builder.setHeader("Content-Type", "application/json");
        }
        for (Map.Entry<String, String> header : headers.entrySet()) {
            builder.setHeader(header.getKey(), header.getValue());
        }
        try {
            HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            return new Response(response.statusCode(), response.body(), response.headers().map());
        } catch (IOException e) {
            throw new UncheckedIOException(method + " " + path + " failed: " + e, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(method + " " + path + " was interrupted", e);
        }
    }
}
`````

## `contract/src/test/java/com/senior/pocketbank/contract/ContractSuite.java`

`````java
package com.senior.pocketbank.contract;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.pocketbank.contract.ContractClient.Response;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * Shared black-box contract suite of the PocketBank Architecture Lab (role: the one executable definition of the HTTP
 * contract of brief section 3, run once per variant).
 *
 * <p>The suite talks to a running server only through HTTP ({@link ContractClient}); it never starts Spring and has no
 * Spring import. A variant provides the server through two methods: {@link #baseUrl()} and {@link #expectedVariant()}.
 * Every test starts from the fixture (two accounts with 100000 minor units each, no transfers) because
 * {@code @BeforeEach} calls {@code POST /lab/reset}; the lab endpoints therefore must be enabled
 * ({@code pocketbank.lab.enabled=true}). {@code @AfterEach} disarms the injected failure.
 *
 * <p>Only status and the {@code error} code are compared for failures; message texts are variant-specific by design
 * (brief section 3). Field ORDER is asserted on the raw text because the contract fixes it. GENERATED / NOT EXECUTED.
 */
public abstract class ContractSuite {

    private static final String API = "/api/v1";
    private static final String TRANSFERS = API + "/transfers";
    private static final String ACC_A = "ACC-A";
    private static final String ACC_B = "ACC-B";
    /** An account id of valid format that is not in the fixture. */
    private static final String ACC_Z = "ACC-Z";
    private static final long FIXTURE_BALANCE = 100000L;
    private static final long FIXTURE_TOTAL = 200000L;
    private static final String VALID_KEY = "contract-key-0001";

    private static final Pattern TRANSFER_ID = Pattern.compile("^TRF-[0-9]{6}$");
    private static final Pattern TIMESTAMP =
            Pattern.compile("^[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}Z$");

    private static final List<String> ERROR_FIELDS = List.of("status", "error", "message");
    private static final List<String> ACCOUNT_FIELDS = List.of("id", "holder", "currency", "balanceMinor");
    private static final List<String> ENTRY_FIELDS = List.of("transferId", "direction", "amountMinor", "balanceAfterMinor");
    private static final List<String> TRANSFER_FIELDS = List.of("transferId", "fromAccount", "toAccount", "amountMinor",
            "status", "fromBalanceMinor", "toBalanceMinor", "createdAt");
    private static final List<String> AUDIT_FIELDS = List.of("accounts", "totalMinor", "openingTotalMinor", "balanced",
            "transfers", "ledgerEntries");
    private static final List<String> LAB_INFO_FIELDS = List.of("variant", "persistence", "transactionPlacement",
            "failureAt", "labEnabled");

    /** The transactionPlacement texts fixed by the shared names of the project. */
    private static final Map<String, String> PLACEMENT = Map.of(
            "layered", "declarative @Transactional on the service layer",
            "clean", "use case calls the TransactionBoundary port (owned by the use-case ring)",
            "hexagonal", "decorator on the input port, applied in the composition root",
            "onion", "application service uses the UnitOfWork interface owned by the domain ring");

    private ContractClient http;

    /** Base URL of the server under test, for example {@code http://127.0.0.1:20602}. */
    protected abstract String baseUrl();

    /** The variant name the server must report in {@code /lab/info}: layered, clean, hexagonal or onion. */
    protected abstract String expectedVariant();

    @BeforeEach
    protected void resetToFixture() {
        http = new ContractClient(baseUrl());
        Response reset = http.post("/lab/reset", null, Map.of());
        assertEquals(200, reset.status(), "POST /lab/reset must answer 200 (is lab mode enabled?): " + reset.body());
        assertEquals("NONE", setFailure("NONE"), "the failure point must be NONE at the start of a test");
    }

    @AfterEach
    protected void disarmFailure() {
        if (http != null) {
            http.post("/lab/failure?at=NONE", null, Map.of());
        }
    }

    // ------------------------------------------------------------------------------------------------ reads

    @Test
    void initialFixtureHasTwoAccountsInIdOrder() {
        Response r = http.get(API + "/accounts");
        assertEquals(200, r.status(), r.body());
        JsonNode root = Json.tree(r.body());
        assertEquals(List.of("accounts"), Json.names(root), "accounts list body fields");
        JsonNode accounts = root.path("accounts");
        assertTrue(accounts.isArray(), "accounts must be an array");
        assertEquals(2, accounts.size(), "the fixture has exactly two accounts");
        assertAccount(accounts.path(0), ACC_A, "Asha Rao", FIXTURE_BALANCE);
        assertAccount(accounts.path(1), ACC_B, "Bala Iyer", FIXTURE_BALANCE);
        assertRawOrder(r.body(), List.of("id", "holder", "currency", "balanceMinor"), "account fields in the raw text");
    }

    @Test
    void accountByIdReturnsOneAccountObject() {
        Response a = http.get(API + "/accounts/ACC-A");
        assertEquals(200, a.status(), a.body());
        assertAccount(Json.tree(a.body()), ACC_A, "Asha Rao", FIXTURE_BALANCE);
        assertRawOrder(a.body(), ACCOUNT_FIELDS, "single account fields in the raw text");
        Response b = http.get(API + "/accounts/ACC-B");
        assertEquals(200, b.status(), b.body());
        assertAccount(Json.tree(b.body()), ACC_B, "Bala Iyer", FIXTURE_BALANCE);
    }

    @Test
    void invalidAccountIdAnswers400() {
        String tooLong = "A".repeat(33);
        for (String id : List.of("bad_id", tooLong)) {
            assertError(http.get(API + "/accounts/" + id), 400, "invalid_account_id", "GET account " + id);
            assertError(http.get(API + "/accounts/" + id + "/ledger"), 400, "invalid_account_id", "GET ledger " + id);
        }
    }

    @Test
    void unknownAccountAnswers404() {
        assertError(http.get(API + "/accounts/ACC-Z"), 404, "account_not_found", "GET unknown account");
        assertError(http.get(API + "/accounts/ACC-Z/ledger"), 404, "account_not_found", "GET unknown ledger");
    }

    @Test
    void ledgerIsEmptyBeforeAnyTransfer() {
        for (String id : List.of(ACC_A, ACC_B)) {
            Response r = http.get(API + "/accounts/" + id + "/ledger");
            assertEquals(200, r.status(), r.body());
            JsonNode root = Json.tree(r.body());
            assertEquals(List.of("accountId", "entries"), Json.names(root), "ledger body fields");
            assertEquals(id, Json.str(root, "accountId"), "ledger accountId");
            assertTrue(root.path("entries").isArray(), "entries must be an array");
            assertEquals(0, root.path("entries").size(), "no entries before a transfer for " + id);
        }
    }

    @Test
    void ledgerHoldsDebitAndCreditWithBalanceAfterOldestFirst() {
        String firstId = Json.str(Json.tree(transfer(key("ledger1"), ACC_A, ACC_B, 10000).body()), "transferId");
        String secondId = Json.str(Json.tree(transfer(key("ledger2"), ACC_B, ACC_A, 2500).body()), "transferId");

        Response ra = http.get(API + "/accounts/ACC-A/ledger");
        assertEquals(200, ra.status(), ra.body());
        assertRawOrder(ra.body(), List.of("accountId", "entries", "transferId", "direction", "amountMinor",
                "balanceAfterMinor"), "ledger fields in the raw text");
        JsonNode entriesA = Json.tree(ra.body()).path("entries");
        assertEquals(2, entriesA.size(), "ACC-A has two entries");
        assertEntry(entriesA.path(0), firstId, "DEBIT", 10000L, 90000L);
        assertEntry(entriesA.path(1), secondId, "CREDIT", 2500L, 92500L);

        JsonNode entriesB = Json.tree(http.get(API + "/accounts/ACC-B/ledger").body()).path("entries");
        assertEquals(2, entriesB.size(), "ACC-B has two entries");
        assertEntry(entriesB.path(0), firstId, "CREDIT", 10000L, 110000L);
        assertEntry(entriesB.path(1), secondId, "DEBIT", 2500L, 107500L);
    }

    // ------------------------------------------------------------------------------------------ transfers

    @Test
    void standardTransferCreatesWithExactBodyAndMovesMoney() {
        Response r = transfer(key("standard"), ACC_A, ACC_B, 10000);
        assertEquals(201, r.status(), r.body());
        assertNotEquals("true", r.header("Idempotent-Replay"), "a first execution is not a replay");
        JsonNode body = Json.tree(r.body());
        assertEquals(TRANSFER_FIELDS, Json.names(body), "transfer body fields and their order");
        assertRawOrder(r.body(), TRANSFER_FIELDS, "transfer fields in the raw text");
        assertEquals(ACC_A, Json.str(body, "fromAccount"));
        assertEquals(ACC_B, Json.str(body, "toAccount"));
        assertEquals(10000L, Json.num(body, "amountMinor"));
        assertEquals("COMPLETED", Json.str(body, "status"));
        assertEquals(90000L, Json.num(body, "fromBalanceMinor"));
        assertEquals(110000L, Json.num(body, "toBalanceMinor"));
        assertBalances(90000L, 110000L, "after the standard transfer");
    }

    @Test
    void transferIdsFollowTheSequenceAndCreatedAtIsUtcSeconds() {
        JsonNode first = Json.tree(transfer(key("seq1"), ACC_A, ACC_B, 100).body());
        JsonNode second = Json.tree(transfer(key("seq2"), ACC_A, ACC_B, 100).body());
        String firstId = Json.str(first, "transferId");
        assertNotNull(firstId, "transferId present");
        assertTrue(TRANSFER_ID.matcher(firstId).matches(), "transferId must match ^TRF-[0-9]{6}$ but was " + firstId);
        assertEquals("TRF-000001", firstId, "the first transfer after a reset is TRF-000001");
        assertEquals("TRF-000002", Json.str(second, "transferId"), "the second transfer is TRF-000002");
        String createdAt = Json.str(first, "createdAt");
        assertNotNull(createdAt, "createdAt present");
        assertTrue(TIMESTAMP.matcher(createdAt).matches(),
                "createdAt must be UTC ISO-8601 with seconds and Z but was " + createdAt);
    }

    @Test
    void transferCanBeReadBackById() {
        Response created = transfer(key("readback"), ACC_A, ACC_B, 10000);
        String id = Json.str(Json.tree(created.body()), "transferId");
        Response r = http.get(TRANSFERS + "/" + id);
        assertEquals(200, r.status(), r.body());
        assertEquals(Json.tree(created.body()), Json.tree(r.body()), "GET /transfers/{id} returns the 201 object");
        assertRawOrder(r.body(), TRANSFER_FIELDS, "stored transfer fields in the raw text");
    }

    @Test
    void unknownTransferIdAnswers404() {
        assertError(http.get(TRANSFERS + "/TRF-999999"), 404, "transfer_not_found", "unknown transfer id");
    }

    @Test
    void illFormedTransferIdAnswers404() {
        transfer(key("illformed"), ACC_A, ACC_B, 100);
        for (String id : List.of("abc", "TRF-12345", "TRF-1234567", "trf-000001", "TRF-00000a")) {
            assertError(http.get(TRANSFERS + "/" + id), 404, "transfer_not_found", "ill-formed transfer id " + id);
        }
    }

    // ---------------------------------------------------------------------------------------- idempotency

    @Test
    void replayAnswers200WithTheStoredBodyAndMovesNoMoney() {
        String key = key("replay");
        Response first = transfer(key, ACC_A, ACC_B, 10000);
        assertEquals(201, first.status(), first.body());
        Response replay = transfer(key, ACC_A, ACC_B, 10000);
        assertEquals(200, replay.status(), replay.body());
        assertEquals("true", replay.header("Idempotent-Replay"), "replay header");
        assertEquals(first.body(), replay.body(), "a replay returns the SAME stored body");
        assertBalances(90000L, 110000L, "a replay moves no money");
        assertAudit(1, "after one transfer and one replay");
        assertEquals(1, ledgerSize(ACC_A), "a replay writes no second ledger entry");
    }

    @Test
    void replayIsDecidedByTheRequestNotByItsText() {
        String key = key("fingerprint");
        Response first = transfer(key, ACC_A, ACC_B, 10000);
        assertEquals(201, first.status(), first.body());
        String reordered = "{ \"amountMinor\" : 10000, \"toAccount\":\"ACC-B\",\n \"fromAccount\":\"ACC-A\" }";
        Response replay = http.post(TRANSFERS, reordered, Map.of("Idempotency-Key", key));
        assertEquals(200, replay.status(), replay.body());
        assertEquals("true", replay.header("Idempotent-Replay"), "replay header");
        assertEquals(first.body(), replay.body(), "same request, different text: still the stored body");
        assertBalances(90000L, 110000L, "reordered replay moves no money");
    }

    @Test
    void replayWinsOverInsufficientFundsOfTheLaterState() {
        String key = key("replayfunds");
        Response first = transfer(key, ACC_A, ACC_B, 100000);
        assertEquals(201, first.status(), first.body());
        assertBalances(0L, 200000L, "ACC-A emptied");
        Response replay = transfer(key, ACC_A, ACC_B, 100000);
        assertEquals(200, replay.status(), "the idempotency lookup comes before the funds check: " + replay.body());
        assertEquals(first.body(), replay.body(), "stored body returned");
        assertBalances(0L, 200000L, "replay moves no money");
    }

    @Test
    void keyReusedWithAnotherRequestAnswers422() {
        String key = key("reuse");
        assertEquals(201, transfer(key, ACC_A, ACC_B, 10000).status(), "first use of the key");
        assertError(transfer(key, ACC_A, ACC_B, 5000), 422, "idempotency_key_reused", "other amount");
        assertError(transfer(key, ACC_B, ACC_A, 10000), 422, "idempotency_key_reused", "other direction");
        assertBalances(90000L, 110000L, "reuse moves no money");
        assertAudit(1, "after rejected key reuse");
    }

    @Test
    void missingIdempotencyKeyAnswers400() {
        Response r = http.post(TRANSFERS, transferBody(ACC_A, ACC_B, 10000), Map.of());
        assertError(r, 400, "idempotency_key_required", "no Idempotency-Key header");
        assertBalances(FIXTURE_BALANCE, FIXTURE_BALANCE, "a request without a key moves no money");
    }

    @Test
    void invalidIdempotencyKeyAnswers400() {
        List<String> badKeys = List.of("short77", "k".repeat(65), "has space key", "bad/slash/key1", "semi;colon;key1");
        for (String badKey : badKeys) {
            Response r = http.post(TRANSFERS, transferBody(ACC_A, ACC_B, 10000), Map.of("Idempotency-Key", badKey));
            assertError(r, 400, "invalid_idempotency_key", "key '" + badKey + "'");
        }
        assertBalances(FIXTURE_BALANCE, FIXTURE_BALANCE, "invalid keys move no money");
    }

    @Test
    void idempotencyKeyOfEightAndSixtyFourCharactersIsValid() {
        assertEquals(201, transfer("exactly8", ACC_A, ACC_B, 1000).status(), "8-character key");
        assertEquals(201, transfer("A.b_c-1".repeat(9) + "x", ACC_A, ACC_B, 1000).status(), "64-character key");
        assertBalances(98000L, 102000L, "two small transfers");
    }

    // ---------------------------------------------------------------------------------- request validation

    @Test
    void malformedJsonAnswers400InvalidRequest() {
        assertInvalidRequest("truncated object", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000");
        assertInvalidRequest("unquoted names", "{fromAccount:\"ACC-A\"}");
        assertInvalidRequest("not json", "not json");
        assertInvalidRequest("trailing comma", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,}");
        assertUntouched("malformed JSON");
    }

    @Test
    void trailingTokenAnswers400InvalidRequest() {
        String valid = transferBody(ACC_A, ACC_B, 10000);
        assertInvalidRequest("second object after the first", valid + " {}");
        assertInvalidRequest("garbage after the object", valid + " x");
        assertInvalidRequest("object written twice", valid + valid);
        assertUntouched("trailing token");
    }

    @Test
    void unknownPropertyAnswers400InvalidRequest() {
        assertInvalidRequest("extra string property",
                "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,\"note\":\"hi\"}");
        assertInvalidRequest("misspelled property",
                "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,\"amount\":1}");
        assertUntouched("unknown property");
    }

    @Test
    void duplicatePropertyAnswers400InvalidRequest() {
        assertInvalidRequest("duplicate fromAccount",
                "{\"fromAccount\":\"ACC-A\",\"fromAccount\":\"ACC-B\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000}");
        assertInvalidRequest("duplicate amountMinor",
                "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,\"amountMinor\":10000}");
        assertUntouched("duplicate property");
    }

    @Test
    void wrongTypedValuesAnswer400InvalidRequest() {
        assertInvalidRequest("string amount", rawBody("\"ACC-A\"", "\"ACC-B\"", "\"10000\""));
        assertInvalidRequest("fractional amount", rawBody("\"ACC-A\"", "\"ACC-B\"", "100.5"));
        assertInvalidRequest("exponent amount", rawBody("\"ACC-A\"", "\"ACC-B\"", "1e3"));
        assertInvalidRequest("amount beyond long (20 digits)", rawBody("\"ACC-A\"", "\"ACC-B\"", "99999999999999999999"));
        assertInvalidRequest("amount just beyond long", rawBody("\"ACC-A\"", "\"ACC-B\"", "9223372036854775808"));
        assertInvalidRequest("boolean amount", rawBody("\"ACC-A\"", "\"ACC-B\"", "true"));
        assertInvalidRequest("null amount", rawBody("\"ACC-A\"", "\"ACC-B\"", "null"));
        assertInvalidRequest("array amount", rawBody("\"ACC-A\"", "\"ACC-B\"", "[10000]"));
        assertInvalidRequest("numeric fromAccount", rawBody("5", "\"ACC-B\"", "10000"));
        assertInvalidRequest("null toAccount", rawBody("\"ACC-A\"", "null", "10000"));
        assertInvalidRequest("object fromAccount", rawBody("{}", "\"ACC-B\"", "10000"));
        assertUntouched("wrong typed values");
    }

    @Test
    void missingFieldAnswers400InvalidRequest() {
        assertInvalidRequest("no fromAccount", "{\"toAccount\":\"ACC-B\",\"amountMinor\":10000}");
        assertInvalidRequest("no toAccount", "{\"fromAccount\":\"ACC-A\",\"amountMinor\":10000}");
        assertInvalidRequest("no amountMinor", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\"}");
        assertInvalidRequest("empty object", "{}");
        assertUntouched("missing field");
    }

    @Test
    void emptyAndNonObjectBodiesAnswer400InvalidRequest() {
        assertInvalidRequest("empty body", "");
        assertInvalidRequest("whitespace only body", "   ");
        assertInvalidRequest("array body", "[]");
        assertInvalidRequest("number body", "12");
        assertInvalidRequest("null body", "null");
        assertInvalidRequest("string body", "\"text\"");
        assertUntouched("empty or non-object body");
    }

    @Test
    void malformedBodyIsJudgedBeforeTheIdempotencyKey() {
        Response badKey = http.post(TRANSFERS, "{bad", Map.of("Idempotency-Key", "x"));
        assertError(badKey, 400, "invalid_request", "bad body and invalid key");
        Response noKey = http.post(TRANSFERS, "{bad", Map.of());
        assertError(noKey, 400, "invalid_request", "bad body and missing key");
    }

    @Test
    void amountOutsideOneToHundredMillionAnswers422InvalidAmount() {
        for (long amount : new long[] {0L, -1L, 100000001L, Long.MIN_VALUE}) {
            assertError(transfer(key("amount"), ACC_A, ACC_B, amount), 422, "invalid_amount", "amount " + amount);
        }
        assertUntouched("invalid amounts");
    }

    @Test
    void amountBoundariesAreInclusive() {
        assertEquals(201, transfer(key("minimum"), ACC_A, ACC_B, 1).status(), "amount 1 is valid");
        Response max = transfer(key("maximum"), ACC_A, ACC_B, 100000000L);
        assertError(max, 422, "insufficient_funds", "amount 100000000 passes the range check and fails on funds");
        assertBalances(99999L, 100001L, "only the minimum transfer happened");
    }

    @Test
    void sameAccountAnswers422() {
        assertError(transfer(key("same1"), ACC_A, ACC_A, 100), 422, "same_account", "ACC-A to ACC-A");
        assertError(transfer(key("same2"), ACC_B, ACC_B, 100), 422, "same_account", "ACC-B to ACC-B");
        assertUntouched("same account");
    }

    @Test
    void checksRunInTheDocumentedOrder() {
        assertError(http.post(TRANSFERS, transferBody(ACC_A, ACC_B, 0), Map.of("Idempotency-Key", "x")),
                400, "invalid_idempotency_key", "key is judged before the amount");
        assertError(http.post(TRANSFERS, transferBody(ACC_A, ACC_B, 0), Map.of()),
                400, "idempotency_key_required", "a missing key is judged before the amount");
        assertError(transfer(key("order1"), ACC_A, ACC_A, 0), 422, "invalid_amount", "amount before same account");
        assertError(transfer(key("order2"), ACC_Z, ACC_B, 0), 422, "invalid_amount", "amount before existence");
        assertError(transfer(key("order3"), ACC_Z, ACC_Z, 100), 422, "same_account", "same account before existence");
        assertError(transfer(key("order4"), ACC_A, ACC_Z, 100000000L), 404, "account_not_found",
                "existence before funds");
        assertUntouched("order of checks");
    }

    // -------------------------------------------------------------------------------- business failures

    @Test
    void unknownFromAccountAnswers404() {
        assertError(transfer(key("from1"), ACC_Z, ACC_B, 100), 404, "account_not_found", "unknown from");
        assertError(transfer(key("from2"), "bad_id", ACC_B, 100), 404, "account_not_found",
                "from id that does not match the account regex");
        assertUntouched("unknown from account");
    }

    @Test
    void unknownToAccountAnswers404() {
        assertError(transfer(key("to1"), ACC_A, ACC_Z, 100), 404, "account_not_found", "unknown to");
        assertError(transfer(key("to2"), ACC_A, "bad_id", 100), 404, "account_not_found",
                "to id that does not match the account regex");
        assertUntouched("unknown to account");
    }

    @Test
    void insufficientFundsAnswers422AndLeavesEverythingUntouched() {
        String key = key("funds");
        assertError(transfer(key, ACC_A, ACC_B, 100001), 422, "insufficient_funds", "one unit too much");
        assertUntouched("insufficient funds");
        assertEquals(201, transfer(key, ACC_A, ACC_B, 100).status(),
                "a failed transfer stores no key: the same key may be used for another request");
    }

    @Test
    void transferOfExactlyTheBalanceSucceeds() {
        Response all = transfer(key("exact1"), ACC_A, ACC_B, 100000);
        assertEquals(201, all.status(), all.body());
        assertBalances(0L, 200000L, "ACC-A emptied");
        Response back = transfer(key("exact2"), ACC_B, ACC_A, 200000);
        assertEquals(201, back.status(), back.body());
        assertBalances(200000L, 0L, "ACC-B emptied");
        assertAudit(2, "after two exact-balance transfers");
    }

    // ------------------------------------------------------------------------ http level and error shape

    @Test
    void everyErrorBodyHasExactlyStatusErrorMessageInOrder() {
        List<Response> errors = new ArrayList<>();
        errors.add(http.get(API + "/accounts/bad_id"));
        errors.add(http.get(API + "/accounts/ACC-Z"));
        errors.add(http.get(TRANSFERS + "/TRF-999999"));
        errors.add(transfer(key("shape1"), ACC_A, ACC_B, 100001));
        errors.add(http.post(TRANSFERS, transferBody(ACC_A, ACC_B, 1), Map.of()));
        errors.add(http.post(TRANSFERS, "{bad", Map.of("Idempotency-Key", VALID_KEY)));
        errors.add(http.get(API + "/no-such-path"));
        errors.add(http.send("DELETE", API + "/accounts", null, Map.of()));
        errors.add(http.post(TRANSFERS, transferBody(ACC_A, ACC_B, 1),
                Map.of("Idempotency-Key", VALID_KEY, "Content-Type", "text/plain")));
        setFailure("AFTER_DEBIT");
        errors.add(transfer(key("shape2"), ACC_A, ACC_B, 100));
        for (Response r : errors) {
            assertTrue(r.status() >= 400, "expected an error status but got " + r.status() + " " + r.body());
            JsonNode body = Json.tree(r.body());
            assertEquals(ERROR_FIELDS, Json.names(body), "error body fields for status " + r.status() + ": " + r.body());
            assertRawOrder(r.body(), ERROR_FIELDS, "error fields in the raw text for status " + r.status());
            assertEquals((long) r.status(), Json.num(body, "status"), "body status equals the HTTP status: " + r.body());
            String message = Json.str(body, "message");
            assertNotNull(message, "message present: " + r.body());
            assertFalse(message.isBlank(), "message not blank: " + r.body());
        }
    }

    @Test
    void nonJsonMediaTypeAnswers415() {
        String body = transferBody(ACC_A, ACC_B, 100);
        assertError(http.post(TRANSFERS, body, Map.of("Idempotency-Key", VALID_KEY, "Content-Type", "text/plain")),
                415, "unsupported_media_type", "text/plain");
        assertError(http.post(TRANSFERS, body, Map.of("Idempotency-Key", VALID_KEY, "Content-Type", "application/xml")),
                415, "unsupported_media_type", "application/xml");
        assertError(http.post(TRANSFERS, body,
                        Map.of("Idempotency-Key", VALID_KEY, "Content-Type", "application/json; charset=ISO-8859-1")),
                415, "unsupported_media_type", "charset other than UTF-8");
        assertError(http.post(TRANSFERS, body, Map.of("Content-Type", "text/plain")),
                415, "unsupported_media_type", "the media type is judged before the header");
        assertUntouched("unsupported media type");
    }

    @Test
    void unknownPathAnswers404NotFound() {
        assertError(http.get(API + "/no-such-path"), 404, "not_found", "unknown path under the API");
        assertError(http.get("/no-such-root"), 404, "not_found", "unknown root path");
        assertError(http.get(API + "/accounts/ACC-A/ledger/extra"), 404, "not_found", "unknown deeper path");
    }

    @Test
    void wrongMethodAnswers405MethodNotAllowed() {
        assertError(http.send("DELETE", API + "/accounts", null, Map.of()), 405, "method_not_allowed", "DELETE accounts");
        assertError(http.send("PUT", TRANSFERS, "{}", Map.of()), 405, "method_not_allowed", "PUT transfers");
        assertError(http.post(API + "/accounts/ACC-A", "{}", Map.of()), 405, "method_not_allowed", "POST one account");
        assertError(http.post(API + "/audit/summary", "{}", Map.of()), 405, "method_not_allowed", "POST audit");
    }

    @Test
    void healthAnswersUp() {
        Response r = http.get("/actuator/health");
        assertEquals(200, r.status(), r.body());
        assertEquals("UP", Json.str(Json.tree(r.body()), "status"), "health status");
    }

    // ------------------------------------------------------------------------------------------- audit

    @Test
    void initialAuditSummaryIsBalancedAndEmpty() {
        Response r = http.get(API + "/audit/summary");
        assertEquals(200, r.status(), r.body());
        JsonNode audit = Json.tree(r.body());
        assertEquals(AUDIT_FIELDS, Json.names(audit), "audit body fields and their order");
        assertRawOrder(r.body(), AUDIT_FIELDS, "audit fields in the raw text");
        assertEquals(2L, Json.num(audit, "accounts"));
        assertEquals(FIXTURE_TOTAL, Json.num(audit, "totalMinor"));
        assertEquals(FIXTURE_TOTAL, Json.num(audit, "openingTotalMinor"));
        assertTrue(Json.bool(audit, "balanced"), "balanced");
        assertEquals(0L, Json.num(audit, "transfers"));
        assertEquals(0L, Json.num(audit, "ledgerEntries"));
    }

    @Test
    void auditSummaryStaysBalancedAfterSeveralTransfers() {
        assertEquals(201, transfer(key("audit1"), ACC_A, ACC_B, 10000).status());
        assertEquals(201, transfer(key("audit2"), ACC_B, ACC_A, 2500).status());
        assertEquals(201, transfer(key("audit3"), ACC_A, ACC_B, 99).status());
        assertError(transfer(key("audit4"), ACC_A, ACC_B, 100000000L), 422, "insufficient_funds", "rejected transfer");
        assertEquals(200, transfer(key("audit1"), ACC_A, ACC_B, 10000).status(), "replay");
        assertAudit(3, "three transfers, one rejection and one replay");
    }

    // ----------------------------------------------------------------------------- rollback (lab only)

    @Test
    void failureAfterDebitRollsEverythingBack() {
        assertRollbackAt("AFTER_DEBIT");
    }

    @Test
    void failureAfterCreditRollsEverythingBack() {
        assertRollbackAt("AFTER_CREDIT");
    }

    @Test
    void armedFailureDoesNotMaskValidationErrors() {
        setFailure("AFTER_DEBIT");
        assertError(transfer(key("armed1"), ACC_A, ACC_B, 0), 422, "invalid_amount", "invalid amount while armed");
        assertError(transfer(key("armed2"), ACC_A, ACC_A, 100), 422, "same_account", "same account while armed");
        assertError(transfer(key("armed3"), ACC_A, ACC_B, 100001), 422, "insufficient_funds", "funds while armed");
        assertError(transfer(key("armed4"), ACC_Z, ACC_B, 100), 404, "account_not_found", "unknown account while armed");
        assertError(http.post(TRANSFERS, transferBody(ACC_A, ACC_B, 100), Map.of()), 400, "idempotency_key_required",
                "missing key while armed");
        setFailure("NONE");
        assertUntouched("validation errors while armed");
    }

    @Test
    void failureEndpointRejectsAnUnknownValue() {
        assertError(http.post("/lab/failure?at=BOGUS", null, Map.of()), 400, "invalid_request", "at=BOGUS");
        assertError(http.post("/lab/failure?at=AFTER_", null, Map.of()), 400, "invalid_request", "at=AFTER_");
        assertEquals("NONE", Json.str(labInfo(), "failureAt"), "an invalid value leaves the failure point alone");
    }

    // ------------------------------------------------------------------------------------- lab endpoints

    @Test
    void labInfoDescribesTheVariantAndFollowsTheFailureSetting() {
        Response r = http.get("/lab/info");
        assertEquals(200, r.status(), r.body());
        JsonNode info = Json.tree(r.body());
        assertEquals(LAB_INFO_FIELDS, Json.names(info), "lab info fields and their order");
        assertEquals(expectedVariant(), Json.str(info, "variant"), "variant");
        String persistence = Json.str(info, "persistence");
        assertTrue("jdbc".equals(persistence) || "memory".equals(persistence), "persistence is jdbc or memory: " + persistence);
        assertTrue(info.has("persistence"), "persistence field present");
        String placement = Json.str(info, "transactionPlacement");
        assertNotNull(placement, "transactionPlacement present");
        assertFalse(placement.isBlank(), "transactionPlacement not empty");
        assertEquals(PLACEMENT.get(expectedVariant()), placement, "transactionPlacement text of " + expectedVariant());
        assertEquals("NONE", Json.str(info, "failureAt"), "failureAt after reset");
        assertTrue(Json.bool(info, "labEnabled"), "labEnabled");

        assertEquals("AFTER_DEBIT", setFailure("AFTER_DEBIT"));
        assertEquals("AFTER_DEBIT", Json.str(labInfo(), "failureAt"), "info reflects AFTER_DEBIT");
        assertEquals("AFTER_CREDIT", setFailure("AFTER_CREDIT"));
        assertEquals("AFTER_CREDIT", Json.str(labInfo(), "failureAt"), "info reflects AFTER_CREDIT");
        assertEquals("NONE", setFailure("NONE"));
        assertEquals("NONE", Json.str(labInfo(), "failureAt"), "info reflects NONE");
    }

    @Test
    void labResetRestoresFixtureAndRestartsTheSequence() {
        String key = key("reset");
        Response first = transfer(key, ACC_A, ACC_B, 10000);
        assertEquals("TRF-000001", Json.str(Json.tree(first.body()), "transferId"));
        setFailure("AFTER_CREDIT");

        Response reset = http.post("/lab/reset", null, Map.of());
        assertEquals(200, reset.status(), reset.body());
        JsonNode body = Json.tree(reset.body());
        assertEquals(List.of("status", "accounts"), Json.names(body), "reset body fields");
        assertEquals("reset", Json.str(body, "status"));
        assertEquals(2L, Json.num(body, "accounts"));
        assertBalances(FIXTURE_BALANCE, FIXTURE_BALANCE, "after reset");
        assertAudit(0, "after reset");
        assertEquals(0, ledgerSize(ACC_A), "ledger emptied");
        assertEquals("NONE", Json.str(labInfo(), "failureAt"), "reset disarms the failure");
        assertError(http.get(TRANSFERS + "/TRF-000001"), 404, "transfer_not_found", "reset deletes the transfers");

        Response again = transfer(key, ACC_A, ACC_B, 10000);
        assertEquals(201, again.status(), "reset deletes stored keys, so the key is new again: " + again.body());
        assertEquals("TRF-000001", Json.str(Json.tree(again.body()), "transferId"), "the sequence restarts at 1");
    }

    // ------------------------------------------------------------------------------------ concurrency

    @Test
    @Timeout(90)
    void twentyParallelOppositeTransfersKeepTheTotalAndBalance() throws Exception {
        int tasks = 20;
        ExecutorService pool = Executors.newFixedThreadPool(tasks);
        CountDownLatch ready = new CountDownLatch(tasks);
        CountDownLatch go = new CountDownLatch(1);
        try {
            List<Future<Response>> futures = new ArrayList<>();
            for (int i = 0; i < tasks; i++) {
                final boolean forward = i < tasks / 2;
                final String key = String.format("par-%s-%02d", forward ? "ab" : "ba", i);
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    return forward ? transfer(key, ACC_A, ACC_B, 1000) : transfer(key, ACC_B, ACC_A, 1000);
                }));
            }
            assertTrue(ready.await(20, TimeUnit.SECONDS), "all workers must be ready");
            go.countDown();
            for (Future<Response> future : futures) {
                Response r = future.get(60, TimeUnit.SECONDS);
                assertEquals(201, r.status(), "every parallel transfer succeeds: " + r.body());
            }
        } finally {
            pool.shutdownNow();
        }
        assertBalances(FIXTURE_BALANCE, FIXTURE_BALANCE, "ten opposite pairs of equal amounts cancel out");
        assertAudit(tasks, "after 20 parallel transfers");
    }

    // ------------------------------------------------------------------------------------------ helpers

    /** A key of 8..64 allowed characters, unique per name within one test (the reset deletes keys between tests). */
    private static String key(String name) {
        return "k-" + name + "-0001";
    }

    private static String transferBody(String from, String to, long amount) {
        return "{\"fromAccount\":\"" + from + "\",\"toAccount\":\"" + to + "\",\"amountMinor\":" + amount + "}";
    }

    /** A body with raw JSON values (the caller quotes strings), used to build wrongly typed requests. */
    private static String rawBody(String fromJson, String toJson, String amountJson) {
        return "{\"fromAccount\":" + fromJson + ",\"toAccount\":" + toJson + ",\"amountMinor\":" + amountJson + "}";
    }

    private Response transfer(String key, String from, String to, long amount) {
        return http.post(TRANSFERS, transferBody(from, to, amount), Map.of("Idempotency-Key", key));
    }

    private String setFailure(String at) {
        Response r = http.post("/lab/failure?at=" + at, null, Map.of());
        assertEquals(200, r.status(), "POST /lab/failure?at=" + at + ": " + r.body());
        JsonNode body = Json.tree(r.body());
        assertEquals(List.of("failureAt"), Json.names(body), "failure body fields");
        return Json.str(body, "failureAt");
    }

    private JsonNode labInfo() {
        Response r = http.get("/lab/info");
        assertEquals(200, r.status(), r.body());
        return Json.tree(r.body());
    }

    private long balance(String id) {
        Response r = http.get(API + "/accounts/" + id);
        assertEquals(200, r.status(), r.body());
        return Json.num(Json.tree(r.body()), "balanceMinor");
    }

    private int ledgerSize(String id) {
        Response r = http.get(API + "/accounts/" + id + "/ledger");
        assertEquals(200, r.status(), r.body());
        return Json.tree(r.body()).path("entries").size();
    }

    private void assertBalances(long a, long b, String context) {
        assertEquals(a, balance(ACC_A), context + ": ACC-A balance");
        assertEquals(b, balance(ACC_B), context + ": ACC-B balance");
    }

    private void assertAudit(long transfers, String context) {
        Response r = http.get(API + "/audit/summary");
        assertEquals(200, r.status(), r.body());
        JsonNode audit = Json.tree(r.body());
        assertTrue(Json.bool(audit, "balanced"), context + ": audit must be balanced: " + r.body());
        assertEquals(2L, Json.num(audit, "accounts"), context + ": accounts");
        assertEquals(FIXTURE_TOTAL, Json.num(audit, "totalMinor"), context + ": totalMinor");
        assertEquals(FIXTURE_TOTAL, Json.num(audit, "openingTotalMinor"), context + ": openingTotalMinor");
        assertEquals(transfers, Json.num(audit, "transfers"), context + ": transfers");
        assertEquals(2 * transfers, Json.num(audit, "ledgerEntries"), context + ": ledgerEntries");
    }

    /** Nothing happened: fixture balances, no transfer, no ledger entry, balanced audit. */
    private void assertUntouched(String context) {
        assertBalances(FIXTURE_BALANCE, FIXTURE_BALANCE, context);
        assertAudit(0, context);
    }

    private void assertInvalidRequest(String label, String body) {
        Response r = http.post(TRANSFERS, body, Map.of("Idempotency-Key", VALID_KEY));
        assertError(r, 400, "invalid_request", label);
    }

    private static void assertAccount(JsonNode account, String id, String holder, long balance) {
        assertEquals(ACCOUNT_FIELDS, Json.names(account), "account fields and their order");
        assertEquals(id, Json.str(account, "id"));
        assertEquals(holder, Json.str(account, "holder"), "holder of " + id);
        assertEquals("INR", Json.str(account, "currency"), "currency of " + id);
        assertEquals(balance, Json.num(account, "balanceMinor"), "balance of " + id);
    }

    private static void assertEntry(JsonNode entry, String transferId, String direction, long amount, long balanceAfter) {
        assertEquals(ENTRY_FIELDS, Json.names(entry), "ledger entry fields and their order");
        assertEquals(transferId, Json.str(entry, "transferId"), "entry transferId");
        assertEquals(direction, Json.str(entry, "direction"), "entry direction");
        assertEquals(amount, Json.num(entry, "amountMinor"), "entry amount");
        assertEquals(balanceAfter, Json.num(entry, "balanceAfterMinor"), "entry balanceAfter");
    }

    /** Asserts HTTP status and error code, and that the body has exactly status, error, message in that order. */
    private static void assertError(Response r, int status, String code, String context) {
        assertEquals(status, r.status(), context + ": HTTP status (body " + r.body() + ")");
        JsonNode body = Json.tree(r.body());
        assertEquals(ERROR_FIELDS, Json.names(body), context + ": error body fields (body " + r.body() + ")");
        assertEquals((long) status, Json.num(body, "status"), context + ": status field equals the HTTP status");
        assertEquals(code, Json.str(body, "error"), context + ": error code (body " + r.body() + ")");
        String message = Json.str(body, "message");
        assertNotNull(message, context + ": message present");
        assertFalse(message.isBlank(), context + ": message not blank");
    }

    /** The keys must appear in the raw text in the given order (the contract fixes the field order). */
    private static void assertRawOrder(String raw, List<String> keys, String context) {
        int last = -1;
        for (String key : keys) {
            int index = raw.indexOf("\"" + key + "\"", last + 1);
            assertTrue(index > last, context + ": key '" + key + "' missing or out of order in " + raw);
            last = index;
        }
    }

    private void assertRollbackAt(String failurePoint) {
        String key = key("rollback");
        assertEquals(failurePoint, setFailure(failurePoint), "failure armed");
        Response failed = transfer(key, ACC_A, ACC_B, 10000);
        assertError(failed, 500, "transfer_failed", failurePoint + " transfer");
        assertFalse(failed.body().contains("Exception"), "the body must not show an exception class: " + failed.body());
        assertFalse(failed.body().contains("at com."), "the body must not show a stack trace: " + failed.body());
        assertBalances(FIXTURE_BALANCE, FIXTURE_BALANCE, failurePoint + " rollback");
        assertEquals(0, ledgerSize(ACC_A), failurePoint + ": ACC-A ledger stays empty");
        assertEquals(0, ledgerSize(ACC_B), failurePoint + ": ACC-B ledger stays empty");
        assertError(http.get(TRANSFERS + "/TRF-000001"), 404, "transfer_not_found", failurePoint + ": no transfer 1");
        assertError(http.get(TRANSFERS + "/TRF-000002"), 404, "transfer_not_found", failurePoint + ": no transfer 2");
        assertAudit(0, failurePoint + " rollback");

        assertEquals("NONE", setFailure("NONE"), "failure disarmed");
        Response retry = transfer(key, ACC_A, ACC_B, 10000);
        assertEquals(201, retry.status(), "the same key succeeds after the rollback (no key was stored): " + retry.body());
        assertNotEquals("true", retry.header("Idempotent-Replay"), "the retry is a first execution");
        assertBalances(90000L, 110000L, "retry after " + failurePoint);
        assertAudit(1, "retry after " + failurePoint);
    }
}
`````

## `contract/src/test/java/com/senior/pocketbank/contract/Json.java`

`````java
package com.senior.pocketbank.contract;

import java.util.ArrayList;
import java.util.List;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Tiny Jackson 3 reading helper of the contract suite ({@code tools.jackson.*}; no Spring import).
 *
 * <p>The suite asserts the order of fields on the RAW response text where the contract fixes it; this helper only
 * reads values. Text is read through {@code convertValue(node, String.class)} so the suite does not depend on accessor
 * names that changed between Jackson 2 and 3. A parse failure is an unchecked {@code JacksonException}, which fails the
 * test with the offending text visible in the stack trace message.
 */
final class Json {

    /** A plain, immutable, thread-safe mapper used only for reading responses. */
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private Json() {
    }

    /** Parses a JSON document into a tree. */
    static JsonNode tree(String json) {
        return MAPPER.readTree(json);
    }

    /** The string value of a node, or null for a JSON null or a missing node. */
    static String text(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return null;
        }
        return MAPPER.convertValue(node, String.class);
    }

    /** The string value of a property of an object node, or null. */
    static String str(JsonNode node, String property) {
        return text(node.path(property));
    }

    /**
     * The long value of a property of an object node, or {@link Long#MIN_VALUE} when it is absent or not a number
     * (Jackson 3's no-argument {@code longValue()} throws for a non-numeric node; a sentinel lets the assertion print
     * its own message and can never equal a contract value).
     */
    static long num(JsonNode node, String property) {
        return node.path(property).longValue(Long.MIN_VALUE);
    }

    /** The boolean value of a property of an object node (false when absent or not boolean). */
    static boolean bool(JsonNode node, String property) {
        return node.path(property).booleanValue(false);
    }

    /** The property names of an object node in document order. */
    static List<String> names(JsonNode node) {
        return new ArrayList<>(node.propertyNames());
    }
}
`````

