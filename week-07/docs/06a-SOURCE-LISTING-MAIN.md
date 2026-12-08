# Source listing A - build, configuration and main code

Status: GENERATED / NOT EXECUTED. Produced by `00-foundation/shared/tools/gen-source-listing.sh` from the files on disk; do not hand-edit.
Regenerate after any source change: `bash 00-foundation/shared/tools/gen-source-listing.sh week-07` (run from the repository root).

Build file, environment template, ignore rules, container and database initialisation files (when present), configuration and every main source file.

Every file is shown completely. The sha256 lets you check that a copy of the file is identical to the one listed.

## Index

| # | File | Lines | sha256 |
|---|---|---|---|
| 1 | `env.example` | 14 | `6ff2c73871697a315de20d071fa9e203657bd89246e89ab1870e12dcee8cabbc` |
| 2 | `.gitignore` | 12 | `96a788932da77024285d3d1fb2695c0bf4e3a551c1c0dc6e01ccfb096416a23b` |
| 3 | `apps/baseline/pom.xml` | 104 | `aedca51126f4fe9266508e5684cbf26ca93343bc3eaed24231e84af0a9962f79` |
| 4 | `apps/fulfilment-service/pom.xml` | 97 | `3453663e6fe5ff29026f9fd21897f2816103724da4c4559fa2a090ea92cd7fbb` |
| 5 | `apps/modular/pom.xml` | 105 | `4abf0974ef9e22911a0291aef087eb1e88cd8addf0939334907b8f98b62e5686` |
| 6 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/BaselineApplication.java` | 26 | `11e2cd86d132320d787f1e7c5738761339c4ddab62b64661efc6a4ce208adde4` |
| 7 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/config/ApiException.java` | 39 | `7ba637372ae6df990620c4e90405d147c2e0d22a7dbb4dabcee94c4c56f7abb8` |
| 8 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/config/ApiExceptionHandler.java` | 59 | `d18baeb95aa5e14ec628205e54cb9c79117a6921a256c6abcdbd7c4de2f931cb` |
| 9 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/config/ApiResponses.java` | 44 | `044ed021c715233d6f6472750d7925ee44801260c9683c59190bb1e059672538` |
| 10 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/config/ClockConfig.java` | 19 | `9cca4ef15190dda3e7713e9fb25a90a69b2727e63268e3e9eb4fb90e3efb90b5` |
| 11 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/config/ConsistencyReport.java` | 161 | `7e8c47eae11f9f834cb2d995d1f26b4e17ab8edb001f87bb6c7fd9b9d96c16cc` |
| 12 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/config/Errors.java` | 111 | `cc5da8780838963d495945092dbb6cddbd79cadf9438a2598aaea86f29c95ee5` |
| 13 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/config/FailureSwitch.java` | 67 | `be76fa4a5ed1fff7b98e71568c94052801fdf3f039a67488499d44282c8d0816` |
| 14 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/config/Fixture.java` | 48 | `a7ba5cfd1e15d8cae0ab72627a65b13a0ecab27360cc5d0a85f73e7f3b251a86` |
| 15 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/config/InjectedFailureException.java` | 19 | `503d0196a5db4f5c94a0e5324c69d13b2412e99f92d18a7ce034bf4e1746dd39` |
| 16 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/config/JsonSupport.java` | 210 | `fb7a4ed4ed18e182011ad3ebf00b7f50a0f0f7ef61e95ca4545e3677801ef080` |
| 17 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/config/LabGuardFilter.java` | 126 | `a071ce2c6f58f8401dbddc2f80c93417264b4e0ccb6e8e92d64d31c3e0554e4b` |
| 18 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/config/StartupChecks.java` | 43 | `e9d688496fa22cd3af553810b68b6bcc1e2d10ce17d089821eefcaaf7e094dd4` |
| 19 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/config/Timestamps.java` | 25 | `6111da8f96e50185ec0110da5699e379e66edc20d51d0add40062de663e46df7` |
| 20 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/controller/CatalogController.java` | 57 | `67342b3334338a0fbeead30eb0ce46657a73891affb07781045f41dc6122c085` |
| 21 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/controller/InventoryController.java` | 58 | `225d14744663fca5c4279f8624dc1f25aa26ea5811b38d0c48c4f1ebe04f3031` |
| 22 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/controller/InvoiceController.java` | 57 | `7d1aa6463f782b6ce94a33e255c04003e5df06091f5ba7f601694079b2b2959e` |
| 23 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/controller/LabController.java` | 127 | `f82f7c2a8369235ce17b6dd680335b6e7971409e1d8a1ec725f88f51baef2825` |
| 24 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/controller/OrderController.java` | 142 | `875a6793d728e9435f30797dae673eb5caf4c41f222b8af2d812059ad4d7a880` |
| 25 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/controller/ShipmentController.java` | 58 | `a71a51c2581448e85d58c094cbdf0407eafe1298c8df09ebd66f8fbaf0297f78` |
| 26 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/model/InventoryRecord.java` | 72 | `c704133f9d1d90ee70ed75fa6587f9d2738923af0464471381dfd54bcf83ff7c` |
| 27 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/model/InvoiceRecord.java` | 107 | `b2cfc0a02de8e6757e585dce148862d011265a2c8f8028aeda15d37656af7b84` |
| 28 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/model/OrderLineRecord.java` | 76 | `603fea70f3e7b45e1db624d7e91b0fc0b3e18899881495b4dccbe78f75e32ba7` |
| 29 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/model/OrderRecord.java` | 100 | `02c40a171601f3905801c4a0dcf890cac2b42d9765f26001603d3396f4a2a14b` |
| 30 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/model/OrderStatus.java` | 19 | `2baea2fcbf3f0d0ae2d8104cb4300976eb1b0cbf32cc35cde98f6355b2f27ddb` |
| 31 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/model/ProductRecord.java` | 75 | `4742ebd57745f70fed079be90373f03aa9cf320e1edd56176415841eac5d7686` |
| 32 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/model/ShipmentRecord.java` | 89 | `b96b30552de33cd39eaa8a3f2df7e6a745da9756677e962ad3ca81e18db42cc6` |
| 33 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/repository/InventoryRepository.java` | 105 | `469a621f444439f6ba9ce2c8c747bb68ef2aedcf328b082fa2dca9cfc421802f` |
| 34 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/repository/InvoiceRepository.java` | 56 | `68e04189c8c1ab43b240e4bbe4f61dc0dedd1b2e617cb3c591893b877b2486d8` |
| 35 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/repository/OrderRepository.java` | 52 | `fedde8fbd9404e4fb69f4ed49d7cd5e3264fa223181a1df0eb9ad070d58b5816` |
| 36 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/repository/ProductRepository.java` | 47 | `d8aee95031c762a785da4c5bd5a705ee4a8cfe418504195076718607be2a8ecf` |
| 37 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/repository/ShipmentRepository.java` | 57 | `86966cc0c50e864f863a5c1c26a22187d4ca826f3e43180d25613c30d942db27` |
| 38 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/service/BillingService.java` | 110 | `5ce68847208e3e74c8203c6d8d9a252327abf6904a66b8cb5d8a9976fe4c6e59` |
| 39 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/service/CatalogService.java` | 51 | `194f859f9628763b53b14c9c722218d8943ee2e68399d6c3fda51a7b3af27b28` |
| 40 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/service/InventoryService.java` | 96 | `4baca3fadad7f36ad372dde10ba64a9378fe50f41e014db404270658e15d2212` |
| 41 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/service/OrderService.java` | 196 | `28b9c70c57be8fe32e0c2d1e8731c21dfd9fcebae9bc976fb36fbd05da99e27c` |
| 42 | `apps/baseline/src/main/java/com/senior/ordertown/baseline/service/ShipmentService.java` | 100 | `99200ae8602d3525ff063da5c8a35c170b7eff5265dce48069b434ca4cc4f0f4` |
| 43 | `apps/baseline/src/main/resources/application.properties` | 20 | `bd232470d786967346f269c86db7753e64ce1f558519015738f95c52cf1d2405` |
| 44 | `apps/fulfilment-service/src/main/java/com/senior/fulfilment/FulfilmentServiceApplication.java` | 24 | `5e5b52a8b908b46d6f2896ec1228b27228e83e1eca3cc65d60b7268a9fc07257` |
| 45 | `apps/fulfilment-service/src/main/java/com/senior/fulfilment/api/ApiError.java` | 22 | `17b076a30218566d3007713eb6304d69a408334de145a28102f1531292ca54d1` |
| 46 | `apps/fulfilment-service/src/main/java/com/senior/fulfilment/api/ApiErrors.java` | 56 | `2ca5842ff6cd1a0fa1a04018630bb64ecd433eba0d2fadef16737eabd6905337` |
| 47 | `apps/fulfilment-service/src/main/java/com/senior/fulfilment/api/ApiException.java` | 32 | `98420fda32c8a211b129709cdd93c004a76cdf55335d4043b62d6cad5c34f2d4` |
| 48 | `apps/fulfilment-service/src/main/java/com/senior/fulfilment/api/ApiExceptionHandler.java` | 68 | `fdc1a97cdb4924527544f58cccacb5a86dcab6e78dedb80e5f9856ba4fc311e6` |
| 49 | `apps/fulfilment-service/src/main/java/com/senior/fulfilment/api/ApiJson.java` | 67 | `abb289a947fb5fa4a11540386a2c4d7d8af196525717a42d926c813e9662a3b6` |
| 50 | `apps/fulfilment-service/src/main/java/com/senior/fulfilment/api/LabController.java` | 87 | `3b402d5e2ea1f24708766964bcb0d37269cc843fc3ddfaeb65ad1ea269dad787` |
| 51 | `apps/fulfilment-service/src/main/java/com/senior/fulfilment/api/LabGuard.java` | 66 | `c1351d4ff304259c1990a5993439fb8337523afe37f33c879d3d3197252290e5` |
| 52 | `apps/fulfilment-service/src/main/java/com/senior/fulfilment/api/LabGuardFilter.java` | 73 | `cb39edb38a34dba4edf90dc5bbc82bcec5950c6da3a104a8e97eeaf0159362a4` |
| 53 | `apps/fulfilment-service/src/main/java/com/senior/fulfilment/api/Responses.java` | 35 | `2547d2b260151df4f4ca8795c45069099a51b1c79367cd2310543d87460e5dae` |
| 54 | `apps/fulfilment-service/src/main/java/com/senior/fulfilment/api/ShipmentController.java` | 140 | `cf8766d92c1f5a868c3d5626b72d082197ca74543cb71a06552291bf285cf20b` |
| 55 | `apps/fulfilment-service/src/main/java/com/senior/fulfilment/api/StrictBodyReader.java` | 176 | `a4255bd55fe1377d81dba676a73c6684ad41f6028879342465c68b3dc0a9adaa` |
| 56 | `apps/fulfilment-service/src/main/java/com/senior/fulfilment/config/FulfilmentProperties.java` | 44 | `47f399bfbc578bf4c533b36994c6e371743a18f5bc498d9d664bc718853984fd` |
| 57 | `apps/fulfilment-service/src/main/java/com/senior/fulfilment/config/LabMode.java` | 65 | `dcb3d4a82497eb53f444660f0ff796668d4578dd1c2e41fc00136d9614e351b7` |
| 58 | `apps/fulfilment-service/src/main/java/com/senior/fulfilment/config/StartupChecks.java` | 62 | `b7803801494f2f5662b9466a786c5c59df9d29e73bfc89220214591293856d6b` |
| 59 | `apps/fulfilment-service/src/main/java/com/senior/fulfilment/domain/Shipment.java` | 44 | `eb8abc405bb52de555238879dc3dae4515a4eb927d73f5c032949f57777cbfcd` |
| 60 | `apps/fulfilment-service/src/main/java/com/senior/fulfilment/domain/ShipmentRules.java` | 181 | `f6f05409da93dc60a34fd460b80549f6b0162908fc3c1b5c3a8b4d46d7d5fa7d` |
| 61 | `apps/fulfilment-service/src/main/java/com/senior/fulfilment/store/InMemoryShipmentStore.java` | 89 | `89d92ab02d011810c7de28bdd7c16ae654d2a6e558ca21c8cc417aeb872be8da` |
| 62 | `apps/fulfilment-service/src/main/resources/application.properties` | 22 | `618bcc85b012952801a7dfa5cf23f8e06a20381a6ebbb5bba8341e36b127580d` |
| 63 | `apps/modular/src/main/java/com/senior/ordertown/OrderTownApplication.java` | 28 | `bb9e73490e55c0398031b43f17c944bc79fb90b069537b635338f564d6c72d28` |
| 64 | `apps/modular/src/main/java/com/senior/ordertown/billing/BillingApi.java` | 34 | `300d022af815ae36f69a4a1400dc950680fc85186eaf732b25b2579b2697a0ae` |
| 65 | `apps/modular/src/main/java/com/senior/ordertown/billing/InvoiceView.java` | 26 | `03d18b9edea6e671276ba457bb31f287a3e7db071d3c6400ea22feb2bb74526f` |
| 66 | `apps/modular/src/main/java/com/senior/ordertown/billing/internal/BillingSubscriber.java` | 55 | `8c9bb31a4dd027ec15aea10b405c9d629f3623976eed9b1ca924ea7c144acf78` |
| 67 | `apps/modular/src/main/java/com/senior/ordertown/billing/internal/InMemoryInvoiceStore.java` | 125 | `2220eddff56fc2a5aedf1cacfda7d5087d0ac6f8e10aefce1f3a520475e75f64` |
| 68 | `apps/modular/src/main/java/com/senior/ordertown/billing/internal/InvoiceService.java` | 117 | `c485771b7152c428db07b9b9e41b1b5fdb56e3af84c90ceb3fd48471e21db515` |
| 69 | `apps/modular/src/main/java/com/senior/ordertown/billing/internal/web/BillingController.java` | 67 | `b7ac59d92a9ee69fb05a3a479a94439ddb0c4bd9c895a4398adb612e0a9bbf27` |
| 70 | `apps/modular/src/main/java/com/senior/ordertown/catalog/CatalogApi.java` | 29 | `cd6241252fcc3cb8cc66d0cc64bb536af59427d98062aa2d786bc96a8f2a0189` |
| 71 | `apps/modular/src/main/java/com/senior/ordertown/catalog/ProductView.java` | 14 | `f7736966b555456966a949114622f21c69bccb5ec5870b51b5da511adf9ab167` |
| 72 | `apps/modular/src/main/java/com/senior/ordertown/catalog/internal/InMemoryCatalog.java` | 54 | `7acda930fed76604b85601bfb38d01046dafe83eb7176055dd76f4126d5a34c1` |
| 73 | `apps/modular/src/main/java/com/senior/ordertown/catalog/internal/web/CatalogController.java` | 86 | `ea434fc3dfc40b7fc183ca7e84c38058df080f6043d5035a4977282a34282a8a` |
| 74 | `apps/modular/src/main/java/com/senior/ordertown/fulfilment/FulfilmentApi.java` | 33 | `ecaba2d288c89fb9edaaf931bc6baf9a5c7d6e0e11cb8330b26a5899eebfc716` |
| 75 | `apps/modular/src/main/java/com/senior/ordertown/fulfilment/FulfilmentPort.java` | 23 | `dc4539eb5361048274a9d8211cf256d0bf63482bf6b1f41d041e4db09df32fbb` |
| 76 | `apps/modular/src/main/java/com/senior/ordertown/fulfilment/FulfilmentUnavailableException.java` | 32 | `ef0ff2f825290ca7b25e5a683b95e8327813247de80c57dfa3ed3bf2d3093d86` |
| 77 | `apps/modular/src/main/java/com/senior/ordertown/fulfilment/ShipmentReceipt.java` | 14 | `af4cfd7e3b88ca15d3fcffe95453fdf69133492427786a82b84304c7ff7eaf7d` |
| 78 | `apps/modular/src/main/java/com/senior/ordertown/fulfilment/ShipmentRequest.java` | 16 | `514ff61e8d88545d576a169144bb52c83150efaddd24efd7d56cbb8203ec7a71` |
| 79 | `apps/modular/src/main/java/com/senior/ordertown/fulfilment/ShipmentView.java` | 24 | `ceb68c71af32999e1a32ff3ce147265582a7169834e223db4cb58be89b730509` |
| 80 | `apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/FulfilmentSubscriber.java` | 110 | `21d3245f2c89966d7035aa97a6e89928bd4e7468f13ab08f60d110e1119f0ee5` |
| 81 | `apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/InMemoryShipmentStore.java` | 156 | `8cf0b7d12215343d652505b0886ce3c167aa5d2a895cab6622ff8dd5ac53f586` |
| 82 | `apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/PortSelection.java` | 83 | `eb816b263870e9ac5f318d032a1b621a1433df12fc3f148ea46b848950280ded` |
| 83 | `apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/ShipmentService.java` | 70 | `bc7b6f459545c51057d7730fb65446407b3c300a42ae6aacf3dee35922ae2874` |
| 84 | `apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/local/LocalFulfilmentPort.java` | 35 | `a68d18336ad686a6d0c75df181936a4af284d484ebe9beef128fac83fd2e9a75` |
| 85 | `apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/local/LocalShipmentLedger.java` | 59 | `6c3304fbaccf9957bf2d3a8fcb98bfcbe68223c25850f47b29892b44d8964332` |
| 86 | `apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/remote/HttpFulfilmentPort.java` | 168 | `1578a5bbf209f48de8868be2453c4b35ba02b7e37c121f4cbd5af0a213d25cd9` |
| 87 | `apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/web/ShipmentController.java` | 67 | `113254b609eb65b96d1155fa324a36ac43f18bcca998e789e7acfe86b4f40208` |
| 88 | `apps/modular/src/main/java/com/senior/ordertown/inventory/InventoryApi.java` | 50 | `0cc21811f346a0a16a52f0e4b1f3884038edcdcb6a6cc3b89f7d222452a5436c` |
| 89 | `apps/modular/src/main/java/com/senior/ordertown/inventory/StockView.java` | 15 | `7680e3a9498c6029edc5cf438be3d1b282fcaf391594bc3805c08f6970889f57` |
| 90 | `apps/modular/src/main/java/com/senior/ordertown/inventory/internal/InMemoryInventory.java` | 203 | `faf131673db56c0823523724ca279661883bd4d61a646a12a1bb789fcd4e0632` |
| 91 | `apps/modular/src/main/java/com/senior/ordertown/inventory/internal/InventoryErrors.java` | 58 | `64f713cd398c55ed80c9e3d0e4b06f26361ffa485eac30cc3ab81e9996c00651` |
| 92 | `apps/modular/src/main/java/com/senior/ordertown/inventory/internal/InventorySubscriber.java` | 79 | `e7631ed387f551651b06c17f4a610985ebaba07856e0e6ed07797e9a7a3502bd` |
| 93 | `apps/modular/src/main/java/com/senior/ordertown/inventory/internal/web/InventoryController.java` | 82 | `5bf6340992e8ce3a12ce61370de5532086cd71e9d26fede0296455d9273e2cfe` |
| 94 | `apps/modular/src/main/java/com/senior/ordertown/ordering/OrderLineView.java` | 14 | `f74b743bd0a7d1e9554c1e6bc8b2621311188adc3988aa53194095e1a4e4b47e` |
| 95 | `apps/modular/src/main/java/com/senior/ordertown/ordering/OrderView.java` | 20 | `139e49ae77d772fa0338992b723fe2fa87d87c539d6857b5175c09a5793db5ed` |
| 96 | `apps/modular/src/main/java/com/senior/ordertown/ordering/OrderingApi.java` | 58 | `865110c0b3d86bfe1ced1479a900785b4f031a24485a887c1c410fb1485d0666` |
| 97 | `apps/modular/src/main/java/com/senior/ordertown/ordering/PlaceOrderCommand.java` | 17 | `e88379ddd227199559cc5ed6fa491f1c847258ad1ea0957c8f80c985abfdd8b4` |
| 98 | `apps/modular/src/main/java/com/senior/ordertown/ordering/internal/InMemoryOrderStore.java` | 139 | `b5131ca75ae540283291e67cfbd90e639c691f46c080673028b193cec8302db5` |
| 99 | `apps/modular/src/main/java/com/senior/ordertown/ordering/internal/Order.java` | 125 | `2ca7ca542b3821c9f61ddd16a9d23eadd5fb84e91951edf901e2bff361a1db5a` |
| 100 | `apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderErrors.java` | 69 | `54d4f9d1001cac8b955e46f27997eacdaec80854257c7a743254254dcbb58ec8` |
| 101 | `apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderIdSequence.java` | 43 | `0e217fcdbfcbac3e357208ff7702b177589db281084d98ee5b64fba3da01f5b0` |
| 102 | `apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderService.java` | 164 | `6b1afa7d37c4f176f08ba9194a2b20f2730f96389ad788d5389db8eb49b80e20` |
| 103 | `apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderStatus.java` | 49 | `240f1a777022e7c5ab0cecfab3239cfcb2933a4047567574c346113a6b83cc38` |
| 104 | `apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderSubscriber.java` | 75 | `0f37aeff306fbca073821c7feb6430cb95198709dbe9775f3d97d6297426174f` |
| 105 | `apps/modular/src/main/java/com/senior/ordertown/ordering/internal/web/OrderController.java` | 134 | `b5c4625b3b82e0e482b5d131fe55c946ccdfbdaad51bf49592b3a16d876928bf` |
| 106 | `apps/modular/src/main/java/com/senior/ordertown/ordering/internal/web/OrderRequestParser.java` | 106 | `2854e9d5ea2e85b9dfe1df3ae535c8057190e8c9638244692e6c04e80fd429e6` |
| 107 | `apps/modular/src/main/java/com/senior/ordertown/platform/bus/Delivery.java` | 50 | `aa281756ed22d09f315857c7ba9c12ca7fee6dbeda1703e6f86c42d6e891934f` |
| 108 | `apps/modular/src/main/java/com/senior/ordertown/platform/bus/EventLog.java` | 116 | `cc380d8603b8820790f2707bd98aa4d57a897e63b4e543dc7bde6f1ab9ef1084` |
| 109 | `apps/modular/src/main/java/com/senior/ordertown/platform/bus/FailureSwitch.java` | 103 | `99c5231a3120eed4ebfea904294496d624b72996d2b3103a7a0849300f6ab3a9` |
| 110 | `apps/modular/src/main/java/com/senior/ordertown/platform/bus/InProcessEventBus.java` | 282 | `71c0aea3c6f6f343c0a6ea1bdb02e62cc88aa99511137cd17eff8d4616716452` |
| 111 | `apps/modular/src/main/java/com/senior/ordertown/platform/config/ClockConfig.java` | 25 | `fd600612760bc7a866bb8705f08bf93bd6520b4a2ce86d24ee320f3c67a63789` |
| 112 | `apps/modular/src/main/java/com/senior/ordertown/platform/config/OrderTownProperties.java` | 54 | `fd90621e19a90076b043ae20ca05450f846e2cbd8960396041f06273b2ee6e47` |
| 113 | `apps/modular/src/main/java/com/senior/ordertown/platform/config/StartupChecks.java` | 129 | `27cc3bdfaf602c128d01d40d3299c2a52728a51962e60ed880c17cb12e2cb4c9` |
| 114 | `apps/modular/src/main/java/com/senior/ordertown/platform/consistency/ConsistencyReport.java` | 203 | `3e20a16db2c59c5255495c77cddbe4733ebb58201256c13a21310614403ecb24` |
| 115 | `apps/modular/src/main/java/com/senior/ordertown/platform/web/ApiExceptionHandler.java` | 136 | `b02b597e0ff3c398e1d32e37b36b721f08e9f492d60950cca3af56d0c242db0a` |
| 116 | `apps/modular/src/main/java/com/senior/ordertown/platform/web/LabController.java` | 195 | `5c4872f0a6cb09a236168333531051727857a592a7dd25d9e71e4f8219f06ddb` |
| 117 | `apps/modular/src/main/java/com/senior/ordertown/platform/web/LabGuardFilter.java` | 66 | `29dfe3c9d4317411d537121ad70c8941dcbe78a0061d9dd8798b217c0b763519` |
| 118 | `apps/modular/src/main/java/com/senior/ordertown/shared/DomainEvent.java` | 16 | `a1a57935b2b1060ce53fa0aae53f70a6c6d3e25adfd61e2c1ea3e11fe544a073` |
| 119 | `apps/modular/src/main/java/com/senior/ordertown/shared/DomainException.java` | 47 | `f9e1a97d1b0d1b6eaa768a45d4b8f96b740dbfdf5dc0ec4dc97cdab738b7ad61` |
| 120 | `apps/modular/src/main/java/com/senior/ordertown/shared/ErrorKind.java` | 17 | `5fec85b285eeb89f169d321f748615cd1c5ce67ce526b98a5a9bf7026eee300c` |
| 121 | `apps/modular/src/main/java/com/senior/ordertown/shared/EventEnvelope.java` | 31 | `f16bbfaa9bb6a8c0af88be81a5551d5fb698b30a923d4c4815e5d55b6f5d9031` |
| 122 | `apps/modular/src/main/java/com/senior/ordertown/shared/EventPublisher.java` | 17 | `3d92cd718d4aa9cfa7d1c0b60acdede742080a36d1c5e30d080d4fba55fa6f8a` |
| 123 | `apps/modular/src/main/java/com/senior/ordertown/shared/EventSubscriber.java` | 24 | `afe9c23c6692a2bc64329940699b092722068ba6cc303687058bb039870e8ce8` |
| 124 | `apps/modular/src/main/java/com/senior/ordertown/shared/Fixture.java` | 29 | `a359f053d0ec0da8f324dd7e1292497e0e81577bff6bd09914d41e4ea0a929ba` |
| 125 | `apps/modular/src/main/java/com/senior/ordertown/shared/InvoiceIssued.java` | 12 | `95478ef613cf25c038b2497cd63640dba2f6142cb1001fd614ea7e77694513d5` |
| 126 | `apps/modular/src/main/java/com/senior/ordertown/shared/OrderCancelled.java` | 18 | `b8adca6a207bb6023cebd9fd7172484827d020bc4a0483a23b59277089f33021` |
| 127 | `apps/modular/src/main/java/com/senior/ordertown/shared/OrderConfirmed.java` | 21 | `99853bacead3bdc40d2e81e547f0e8a61217a5f844ebed7182c502904a3fe78a` |
| 128 | `apps/modular/src/main/java/com/senior/ordertown/shared/OrderShipped.java` | 21 | `8d12d7c7693d0c71719aba25e66490ec52e55ee04f3fe0f5c779858d12f5eb04` |
| 129 | `apps/modular/src/main/java/com/senior/ordertown/shared/Resettable.java` | 12 | `ffc23eadb2606a35bf10b7662bf41ba7e8ddc232a7cfeb7fd709dbb4c48bb640` |
| 130 | `apps/modular/src/main/java/com/senior/ordertown/shared/StockLine.java` | 11 | `4a62b3b9a21f02764725a3f425ad1243f14149edf742e3f8599c49e788a9a032` |
| 131 | `apps/modular/src/main/java/com/senior/ordertown/shared/web/ApiJson.java` | 276 | `dff9158ebe85b2c3a253d220fd6a5fefeaee5eda5a50b2868a45a1feef0bbf96` |
| 132 | `apps/modular/src/main/java/com/senior/ordertown/shared/web/LabGuard.java` | 151 | `083aefe73d257ec913630283485b69dc551d3c744568e2c835cbcb70d159c7d3` |
| 133 | `apps/modular/src/main/resources/application.properties` | 27 | `5197edd491762f8b1d55b9514533a3b3e6ecfc8ade5d549d14a96aa5ea00b7ac` |
| 134 | `tools/Coupling.java` | 683 | `cf281028380fea0575c9cf4c1e0b67fe8a47ade08a87656e1c0c2c7dbba4e0f4` |

## `env.example`

`````bash
# OrderTown Modular Shop Lab (Week 07) environment template. Non-secret defaults only.
#
# The spec names this file ".env.example"; the generation tool refuses to write paths starting with ".env", so the template is stored
# as "env.example". On the Mac, if you want the dotted name:  cp env.example .env
# scripts/lib.sh reads KEY=VALUE lines from ".env" for the key below ONLY (it never sources the file as shell code, and an exported
# variable always wins over the file). ".env" is git-ignored.
#
# THERE ARE NO SECRETS IN THIS WEEK: no database, no password, no token, no API key. Do not add any to this file; the scripts ignore
# every key except the one below.
#
# The ports are fixed (rule 20000 + week*100 + n, all 127.0.0.1): modular 20701, baseline 20702, fulfilment service 20703.

# Heap (-Xmx) for each application JVM started by scripts/start.sh; the flag --heap wins over this value.
OT_HEAP=256m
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
*.bak
*.orig
`````

## `apps/baseline/pom.xml`

`````xml
<?xml version="1.0" encoding="UTF-8"?>
<!--
  OrderTown (Week 07), app BASELINE (deliberately tightly coupled) - independent Maven build, no shared parent.
  GENERATED / NOT EXECUTED: nothing here was resolved, compiled or run on the generation machine.
  UNVERIFIED (check C-01): Spring Boot 4.0.0 and the starter names below.
  UNVERIFIED (check C-02): ArchUnit core library 1.4.1 (used only by BaselineShapeTest, which documents the tangle).
  UNVERIFIED (check C-03): build-helper-maven-plugin adds the SHARED contract test sources of ../../contract to this build.
  Run from week-07: mvn -f apps/baseline/pom.xml test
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

    <groupId>com.senior.ordertown</groupId>
    <artifactId>ordertown-baseline</artifactId>
    <version>1.0.0</version>
    <name>ordertown-baseline</name>
    <description>Week 07 - OrderTown tightly coupled baseline (port 20702)</description>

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
            <artifactId>spring-boot-starter-actuator</artifactId>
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
        <finalName>ordertown-baseline</finalName>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <configuration>
                    <mainClass>com.senior.ordertown.baseline.BaselineApplication</mainClass>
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
                                <!-- Shared black-box contract suites, compiled into every app (ADR-001). -->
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

## `apps/fulfilment-service/pom.xml`

`````xml
<?xml version="1.0" encoding="UTF-8"?>
<!--
  OrderTown (Week 07), app FULFILMENT-SERVICE (the extracted module) - independent Maven build, no shared parent.
  GENERATED / NOT EXECUTED: nothing here was resolved, compiled or run on the generation machine.
  UNVERIFIED (check C-01): Spring Boot 4.0.0 and the starter names below.
  UNVERIFIED (check C-03): build-helper-maven-plugin adds the SHARED contract test sources of ../../contract to this build.
  No ArchUnit here: the service is small and has no module structure of its own.
  Run from week-07: mvn -f apps/fulfilment-service/pom.xml test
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

    <groupId>com.senior.ordertown</groupId>
    <artifactId>fulfilment-service</artifactId>
    <version>1.0.0</version>
    <name>fulfilment-service</name>
    <description>Week 07 - OrderTown fulfilment service, the extracted module (port 20703)</description>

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
        <finalName>fulfilment-service</finalName>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <configuration>
                    <mainClass>com.senior.fulfilment.FulfilmentServiceApplication</mainClass>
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
                                <!-- Shared black-box contract suites; this service runs ShipmentContract (ADR-001, ADR-011). -->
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

## `apps/modular/pom.xml`

`````xml
<?xml version="1.0" encoding="UTF-8"?>
<!--
  OrderTown (Week 07), app MODULAR - independent Maven build, no shared parent.
  GENERATED / NOT EXECUTED: nothing here was resolved, compiled or run on the generation machine.
  UNVERIFIED (check C-01): Spring Boot 4.0.0 and the starter names below.
  UNVERIFIED (check C-02): ArchUnit core library 1.4.1 (the core library only: rules are called from plain JUnit tests).
  UNVERIFIED (check C-03): build-helper-maven-plugin adds the SHARED contract test sources of ../../contract to this build.
  No database driver, no Spring Modulith dependency (ADR-002).
  Run from week-07: mvn -f apps/modular/pom.xml test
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

    <groupId>com.senior.ordertown</groupId>
    <artifactId>ordertown-modular</artifactId>
    <version>1.0.0</version>
    <name>ordertown-modular</name>
    <description>Week 07 - OrderTown modular monolith (port 20701)</description>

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
            <artifactId>spring-boot-starter-actuator</artifactId>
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
        <finalName>ordertown-modular</finalName>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <configuration>
                    <mainClass>com.senior.ordertown.OrderTownApplication</mainClass>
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
                                <!-- Shared black-box contract suites, compiled into every app (ADR-001). -->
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

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/BaselineApplication.java`

`````java
package com.senior.ordertown.baseline;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * OrderTown BASELINE (Week 07), port 20702: the same HTTP contract as the modular app, written the way a growing codebase
 * drifts. Role: application entry point (area {@code other}).
 *
 * <p>BASELINE FLAW: there are no modules. Packages are technical layers ({@code controller}, {@code service},
 * {@code repository}, {@code model}, {@code config}), every class may call every other, and component scanning wires the
 * whole tree. The modular app instead has five modules with a public API package and a private {@code internal} package per
 * module, and a rule-checked list of allowed dependencies. GENERATED / NOT EXECUTED.
 */
@SpringBootApplication
public class BaselineApplication {

    /**
     * Starts the application.
     *
     * @param args command line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(BaselineApplication.class, args);
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/config/ApiException.java`

`````java
package com.senior.ordertown.baseline.config;

/**
 * Web plumbing (area {@code other}): a failure that carries its own HTTP status and contract error code.
 *
 * <p>BASELINE FLAW: services and repositories throw this web-level exception directly, so every layer knows about HTTP
 * status codes. The modular app throws a framework-free {@code DomainException} with an {@code ErrorKind} from the shared
 * kernel and lets the platform web layer map the kind to a status.
 */
public class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int status;
    private final String code;

    /**
     * Creates the exception.
     *
     * @param status  HTTP status
     * @param code    contract error code such as {@code insufficient_stock}
     * @param message free text for the body
     */
    public ApiException(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    /** The HTTP status. */
    public int status() {
        return status;
    }

    /** The contract error code. */
    public String code() {
        return code;
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/config/ApiExceptionHandler.java`

`````java
package com.senior.ordertown.baseline.config;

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

/**
 * Web plumbing (area {@code other}): turns every failure that escapes a controller into the contract error body.
 * <ul>
 *   <li>{@link ApiException}: the status and code it carries (also {@code order_failed}, the baseline's answer to an
 *       injected failure);</li>
 *   <li>framework problems (through {@link ResponseEntityExceptionHandler}): 400 invalid_request, 404 not_found,
 *       405 method_not_allowed, 415 unsupported_media_type, including unmapped paths;</li>
 *   <li>everything else: 500 internal_error with a generic message; details go to the server log only.</li>
 * </ul>
 * The same mapping exists in the modular app; only the exception that carries the failure differs.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /** Failures raised by the layers below (BASELINE FLAW: they carry HTTP statuses). */
    @ExceptionHandler(ApiException.class)
    ResponseEntity<String> handleApi(ApiException e) {
        return ApiResponses.error(e);
    }

    /** Last resort: no stack trace, class name or message reaches the client. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<String> handleUnexpected(Exception e) {
        LOG.error("unexpected error", e);
        return ApiResponses.error(Errors.internalError());
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        if (statusCode.value() >= 500) {
            LOG.error("framework error {}", statusCode.value(), ex);
        }
        ApiException error = Errors.forFrameworkStatus(statusCode.value());
        // keep protocol headers such as Allow on a 405; the body is always our JSON
        HttpHeaders copy = new HttpHeaders();
        if (headers != null) {
            copy.putAll(headers);
        }
        copy.setContentType(MediaType.APPLICATION_JSON);
        return new ResponseEntity<>(JsonSupport.error(error.status(), error.code(), error.getMessage()), copy,
                HttpStatusCode.valueOf(error.status()));
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/config/ApiResponses.java`

`````java
package com.senior.ordertown.baseline.config;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/**
 * Web plumbing (area {@code other}): builds {@code ResponseEntity<String>} answers from the JSON text of
 * {@link JsonSupport}, so field order and status do not depend on message converter selection.
 */
public final class ApiResponses {

    private ApiResponses() {
    }

    /** A JSON answer with a prepared body. */
    public static ResponseEntity<String> json(int status, String body) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(body);
    }

    /** A 200 answer from a map, list or record. */
    public static ResponseEntity<String> ok(Object value) {
        return json(200, JsonSupport.write(value));
    }

    /** A 201 answer from a map or record. */
    public static ResponseEntity<String> created(Object value) {
        return json(201, JsonSupport.write(value));
    }

    /** The contract error answer of an {@link ApiException}. */
    public static ResponseEntity<String> error(ApiException e) {
        return json(e.status(), JsonSupport.error(e.status(), e.code(), e.getMessage()));
    }

    /** A one-property wrapper object such as {@code {"orders":[...]}}. */
    public static Map<String, Object> field(String key, Object value) {
        Map<String, Object> wrapper = new LinkedHashMap<>();
        wrapper.put(key, value);
        return wrapper;
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/config/ClockConfig.java`

`````java
package com.senior.ordertown.baseline.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Composition helper (area {@code other}): provides the injected UTC {@link Clock} that every timestamp comes from.
 */
@Configuration(proxyBeanMethods = false)
public class ClockConfig {

    /** The system clock in UTC. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/config/ConsistencyReport.java`

`````java
package com.senior.ordertown.baseline.config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.senior.ordertown.baseline.model.InventoryRecord;
import com.senior.ordertown.baseline.model.InvoiceRecord;
import com.senior.ordertown.baseline.model.OrderRecord;
import com.senior.ordertown.baseline.model.OrderStatus;
import com.senior.ordertown.baseline.model.ShipmentRecord;
import com.senior.ordertown.baseline.repository.InventoryRepository;
import com.senior.ordertown.baseline.repository.InvoiceRepository;
import com.senior.ordertown.baseline.repository.OrderRepository;
import com.senior.ordertown.baseline.repository.ShipmentRepository;
import com.senior.ordertown.baseline.service.InventoryService;

/**
 * Lab tooling (area {@code other}): builds the body of {@code GET /lab/consistency} with the same invariants and the same
 * shape as the modular app.
 *
 * <p>Invariants (each violation adds one text and sets {@code consistent} false): per product {@code onHand >= 0},
 * {@code reserved >= 0}, {@code reserved <= onHand}, {@code available = onHand - reserved}; {@code reserved} equals the
 * quantity in CONFIRMED or INVOICED orders; {@code onHand} equals the initial stock minus the quantity in SHIPPED orders; no
 * order has two invoices; every INVOICED or SHIPPED order has exactly one invoice; every SHIPPED order has exactly one
 * shipment; no CANCELLED order has an invoice or a shipment (the invariant that detects an out-of-order redelivery in the
 * modular app; the baseline has no redelivery, so it cannot trip here except through a corrupted shared record).
 * {@code stuckOrders} counts CONFIRMED and INVOICED orders (informational, not a violation).
 *
 * <p>BASELINE FLAW: the checker reads the repositories of four areas directly, and {@code duplicateEventsIgnored} is always
 * zero because the baseline has no events to deduplicate. The modular app asks each module's API for its own numbers and
 * counts the duplicate events its idempotent subscribers ignored.
 */
@Component
public class ConsistencyReport {

    private final InventoryRepository inventoryRepository;
    private final OrderRepository orderRepository;
    private final InvoiceRepository invoiceRepository;
    private final ShipmentRepository shipmentRepository;
    private final InventoryService inventoryService;

    /**
     * Creates the report builder.
     *
     * @param inventoryRepository the stock store
     * @param orderRepository     the order store
     * @param invoiceRepository   the invoice store
     * @param shipmentRepository  the shipment store
     * @param inventoryService    recomputes reserved and shipped quantities from the orders
     */
    public ConsistencyReport(InventoryRepository inventoryRepository, OrderRepository orderRepository,
                             InvoiceRepository invoiceRepository, ShipmentRepository shipmentRepository,
                             InventoryService inventoryService) {
        this.inventoryRepository = inventoryRepository;
        this.orderRepository = orderRepository;
        this.invoiceRepository = invoiceRepository;
        this.shipmentRepository = shipmentRepository;
        this.inventoryService = inventoryService;
    }

    /**
     * Checks the invariants now.
     *
     * @return the response body as an ordered map (consistent, violations, products, orders, invoices, shipments,
     *         stuckOrders, duplicateEventsIgnored)
     */
    public Map<String, Object> build() {
        List<String> violations = new ArrayList<>();
        List<InventoryRecord> stock = inventoryRepository.findAll();
        List<OrderRecord> orders = orderRepository.findAll();
        List<InvoiceRecord> invoices = invoiceRepository.findAll();
        List<ShipmentRecord> shipments = shipmentRepository.findAll();

        List<Object> products = new ArrayList<>();
        for (InventoryRecord record : stock) {
            String id = record.getProductId();
            int onHand = record.getOnHand();
            int reserved = record.getReserved();
            if (onHand < 0) {
                violations.add(id + ": onHand is negative");
            }
            if (reserved < 0) {
                violations.add(id + ": reserved is negative");
            }
            if (reserved > onHand) {
                violations.add(id + ": reserved is above onHand");
            }
            if (record.available() != onHand - reserved) {
                violations.add(id + ": available differs from onHand minus reserved");
            }
            int expectedReserved = inventoryService.reservedAccordingToOrders(id);
            if (reserved != expectedReserved) {
                violations.add(id + ": reserved " + reserved + " differs from the CONFIRMED and INVOICED orders "
                        + expectedReserved);
            }
            int expectedOnHand = Fixture.INITIAL_STOCK.getOrDefault(id, 0) - inventoryService.shippedAccordingToOrders(id);
            if (onHand != expectedOnHand) {
                violations.add(id + ": onHand " + onHand + " differs from initial stock minus SHIPPED orders "
                        + expectedOnHand);
            }
            products.add(record.toView());
        }

        Map<String, Integer> invoicesPerOrder = new HashMap<>();
        for (InvoiceRecord invoice : invoices) {
            invoicesPerOrder.merge(invoice.getOrderId(), 1, Integer::sum);
        }
        Map<String, Integer> shipmentsPerOrder = new HashMap<>();
        for (ShipmentRecord shipment : shipments) {
            shipmentsPerOrder.merge(shipment.getOrderId(), 1, Integer::sum);
        }
        for (Map.Entry<String, Integer> entry : invoicesPerOrder.entrySet()) {
            if (entry.getValue() > 1) {
                violations.add(entry.getKey() + ": has " + entry.getValue() + " invoices");
            }
        }
        int stuck = 0;
        for (OrderRecord order : orders) {
            OrderStatus status = order.getStatus();
            String id = order.getOrderId();
            if (status == OrderStatus.CONFIRMED || status == OrderStatus.INVOICED) {
                stuck++;
            }
            if ((status == OrderStatus.INVOICED || status == OrderStatus.SHIPPED)
                    && invoicesPerOrder.getOrDefault(id, 0) != 1) {
                violations.add(id + ": " + status + " but not exactly one invoice");
            }
            if (status == OrderStatus.SHIPPED && shipmentsPerOrder.getOrDefault(id, 0) != 1) {
                violations.add(id + ": SHIPPED but not exactly one shipment");
            }
            if (status == OrderStatus.CANCELLED && invoicesPerOrder.getOrDefault(id, 0) > 0) {
                violations.add(id + ": CANCELLED but has an invoice");
            }
            if (status == OrderStatus.CANCELLED && shipmentsPerOrder.getOrDefault(id, 0) > 0) {
                violations.add(id + ": CANCELLED but has a shipment");
            }
        }

        Map<String, Object> duplicates = new LinkedHashMap<>();
        duplicates.put("billing", 0);
        duplicates.put("fulfilment", 0);
        duplicates.put("inventory", 0);
        duplicates.put("ordering", 0);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("consistent", violations.isEmpty());
        body.put("violations", violations);
        body.put("products", products);
        body.put("orders", orders.size());
        body.put("invoices", invoices.size());
        body.put("shipments", shipments.size());
        body.put("stuckOrders", stuck);
        body.put("duplicateEventsIgnored", duplicates);
        return body;
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/config/Errors.java`

`````java
package com.senior.ordertown.baseline.config;

/**
 * Web plumbing (area {@code other}): the one place where each contract error code owns its status and message text.
 * Every factory returns a new {@link ApiException}; nothing here is a secret or echoes request data.
 */
public final class Errors {

    private Errors() {
    }

    /** 400 invalid_request. */
    public static ApiException invalidRequest() {
        return new ApiException(400, "invalid_request", "the request is invalid");
    }

    /** 415 unsupported_media_type. */
    public static ApiException unsupportedMediaType() {
        return new ApiException(415, "unsupported_media_type", "the request must be application/json in UTF-8");
    }

    /** 422 invalid_lines. */
    public static ApiException invalidLines() {
        return new ApiException(422, "invalid_lines", "an order needs 1 to 5 lines with distinct products");
    }

    /** 422 invalid_quantity. */
    public static ApiException invalidQuantity() {
        return new ApiException(422, "invalid_quantity", "quantity must be between 1 and 100");
    }

    /** 404 product_not_found. */
    public static ApiException productNotFound() {
        return new ApiException(404, "product_not_found", "the product does not exist");
    }

    /** 422 insufficient_stock. */
    public static ApiException insufficientStock() {
        return new ApiException(422, "insufficient_stock", "not enough stock for a line");
    }

    /** 404 order_not_found. */
    public static ApiException orderNotFound() {
        return new ApiException(404, "order_not_found", "the order does not exist");
    }

    /** 404 invoice_not_found. */
    public static ApiException invoiceNotFound() {
        return new ApiException(404, "invoice_not_found", "the invoice does not exist");
    }

    /** 404 shipment_not_found. */
    public static ApiException shipmentNotFound() {
        return new ApiException(404, "shipment_not_found", "the shipment does not exist");
    }

    /** 409 invalid_transition. */
    public static ApiException invalidTransition() {
        return new ApiException(409, "invalid_transition", "only a CONFIRMED order can be cancelled");
    }

    /** 500 order_failed: the baseline answer to an injected failure in the middle of the call chain. */
    public static ApiException orderFailed() {
        return new ApiException(500, "order_failed",
                "the order was stored but the call chain failed; earlier steps are NOT undone");
    }

    /** 404 not_found (unknown path, lab flag off). */
    public static ApiException notFound() {
        return new ApiException(404, "not_found", "no such resource");
    }

    /** 405 method_not_allowed. */
    public static ApiException methodNotAllowed() {
        return new ApiException(405, "method_not_allowed", "the method is not allowed for this resource");
    }

    /** 500 internal_error: never reveals a cause. */
    public static ApiException internalError() {
        return new ApiException(500, "internal_error", "an unexpected error occurred");
    }

    /** 403 forbidden_host (lab guard). */
    public static ApiException forbiddenHost() {
        return new ApiException(403, "forbidden_host", "the Host header must be 127.0.0.1 or localhost with the server port");
    }

    /** 400 lab_header_required (lab guard). */
    public static ApiException labHeaderRequired() {
        return new ApiException(400, "lab_header_required", "POST to /lab needs the header X-OrderTown-Lab: 1");
    }

    /**
     * Maps a framework-level client or server status to the contract error.
     *
     * @param status the status chosen by Spring
     * @return the contract error for that status
     */
    public static ApiException forFrameworkStatus(int status) {
        if (status >= 500) {
            return internalError();
        }
        return switch (status) {
            case 400 -> invalidRequest();
            case 404 -> notFound();
            case 405 -> methodNotAllowed();
            case 415 -> unsupportedMediaType();
            default -> new ApiException(status, "request_error", "the request could not be processed");
        };
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/config/FailureSwitch.java`

`````java
package com.senior.ordertown.baseline.config;

import java.util.Set;

import org.springframework.stereotype.Component;

/**
 * Lab tooling (area {@code other}): the sticky failure switch of {@code POST /lab/fail?listener=billing|fulfilment|none}.
 *
 * <p>BASELINE FLAW (what it injects): the baseline has no event subscribers, so "failing a listener" can only mean that the
 * named SERVICE CALL in the middle of the synchronous chain throws. The modular app arms a subscriber and its bus records
 * a {@code FAILED} delivery that the lab can redeliver; here nothing is recorded and nothing can be redelivered.
 */
@Component
public class FailureSwitch {

    /** Switch value: nothing fails. */
    public static final String NONE = "none";
    /** Switch value: {@code BillingService.issueInvoice} throws. */
    public static final String BILLING = "billing";
    /** Switch value: {@code ShipmentService.ship} throws. */
    public static final String FULFILMENT = "fulfilment";

    private static final Set<String> ACCEPTED = Set.of(NONE, BILLING, FULFILMENT);

    private volatile String armed = NONE;

    /** True for the three values the baseline accepts ({@code inventory} and {@code ordering} are NOT accepted here). */
    public static boolean isAccepted(String value) {
        return value != null && ACCEPTED.contains(value);
    }

    /**
     * Arms a call (or disarms with {@code none}).
     *
     * @param value one of the accepted values
     * @throws IllegalArgumentException for any other value
     */
    public void arm(String value) {
        if (!isAccepted(value)) {
            throw new IllegalArgumentException("unsupported failure target");
        }
        this.armed = value;
    }

    /** The armed value, {@code none} by default. */
    public String current() {
        return armed;
    }

    /** Disarms (lab reset). */
    public void clear() {
        this.armed = NONE;
    }

    /**
     * Called at the top of the guarded service call.
     *
     * @param call {@code billing} or {@code fulfilment}
     * @throws InjectedFailureException while that call is armed
     */
    public void failIfArmed(String call) {
        if (armed.equals(call)) {
            throw new InjectedFailureException(call);
        }
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/config/Fixture.java`

`````java
package com.senior.ordertown.baseline.config;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Shared constants (area {@code other}): the OrderTown fixture, products P1 and P2 and their initial stock, plus the
 * currency. Money is {@code long} minor units.
 *
 * <p>BASELINE FLAW: the catalog repository, the inventory repository and the consistency check all read this one class, so
 * a change of the fixture touches three areas at once. In the modular app the catalog owns the products, the inventory
 * owns its initial stock, and the shared kernel keeps only the constants both modules must agree on.
 */
public final class Fixture {

    /** The only currency. */
    public static final String CURRENCY = "INR";

    /**
     * One fixture product.
     *
     * @param id         product id
     * @param name       display name
     * @param priceMinor unit price in minor units
     */
    public record Item(String id, String name, long priceMinor) {
    }

    /** The fixture products, ordered by id. */
    public static final List<Item> PRODUCTS = List.of(
            new Item("P1", "Notebook", 25000L),
            new Item("P2", "Desk Lamp", 120000L));

    /** Initial stock per product id, in id order: P1 5, P2 1. */
    public static final Map<String, Integer> INITIAL_STOCK;

    static {
        Map<String, Integer> stock = new LinkedHashMap<>();
        stock.put("P1", 5);
        stock.put("P2", 1);
        INITIAL_STOCK = Collections.unmodifiableMap(stock);
    }

    private Fixture() {
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/config/InjectedFailureException.java`

`````java
package com.senior.ordertown.baseline.config;

/**
 * Lab tooling (area {@code other}): the unchecked failure thrown by {@link FailureSwitch} when a service call is armed to
 * fail through {@code POST /lab/fail}. Its message names only the armed call, never request data.
 */
public class InjectedFailureException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the failure.
     *
     * @param call {@code billing} or {@code fulfilment}
     */
    public InjectedFailureException(String call) {
        super("injected failure in " + call);
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/config/JsonSupport.java`

`````java
package com.senior.ordertown.baseline.config;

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
import java.util.regex.Pattern;

import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Web plumbing (area {@code other}): strict JSON reading and writing for the whole baseline (Jackson 3, no Spring type).
 * <ul>
 *   <li>Property order is insertion or declaration order: Jackson 3 sorts alphabetically by default, which is switched off
 *       because the contract fixes the field order.</li>
 *   <li>Reading rejects duplicate property names and trailing tokens; the body is parsed here, not by Spring's converter.</li>
 *   <li>Timestamps are Strings, so no time module is needed.</li>
 * </ul>
 * BASELINE FLAW: this static helper is reached from controllers, models and the exception handler alike (a grab-bag
 * utility). The modular app has the same helper ({@code ApiJson}) but only in its shared web package, and its domain code
 * never uses it.
 */
public final class JsonSupport {

    /** Largest accepted body; an order request is far below this. */
    public static final int MAX_BODY_BYTES = 16 * 1024;

    private static final JsonMapper MAPPER = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
            .build();

    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z0-9-]{1,32}");

    private JsonSupport() {
    }

    /**
     * Writes a map, list or record as JSON text, keeping insertion order.
     *
     * @param value the value
     * @return JSON text
     */
    public static String write(Object value) {
        return MAPPER.writeValueAsString(value);
    }

    /**
     * The contract error body: exactly {@code status}, {@code error}, {@code message}, in this order.
     *
     * @param status  HTTP status
     * @param code    error code
     * @param message free text
     * @return JSON text
     */
    public static String error(int status, String code, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", status);
        body.put("error", code);
        body.put("message", message);
        return write(body);
    }

    /** True when the text matches the id pattern {@code [A-Za-z0-9-]{1,32}} completely. */
    public static boolean isIdentifier(String text) {
        return text != null && IDENTIFIER.matcher(text).matches();
    }

    /**
     * Requires {@code application/json}; a charset parameter is allowed only if it is UTF-8.
     *
     * @param contentType the raw Content-Type header, may be null
     * @throws ApiException 415 unsupported_media_type
     */
    public static void requireJsonContentType(String contentType) {
        if (contentType == null) {
            throw Errors.unsupportedMediaType();
        }
        String[] parts = contentType.split(";", -1);
        if (!"application/json".equalsIgnoreCase(parts[0].strip())) {
            throw Errors.unsupportedMediaType();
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
                    throw Errors.unsupportedMediaType();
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
            throw Errors.invalidRequest();
        }
        return bytes;
    }

    /**
     * Parses a body into a JSON object tree, strictly.
     *
     * @param bytes the raw body
     * @return the root object
     * @throws ApiException 400 invalid_request: invalid UTF-8, empty, malformed, duplicate property, trailing token, or a
     *                      root that is not an object (parser messages are never returned: they may quote the body)
     */
    public static JsonNode parseObject(byte[] bytes) {
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException e) {
            throw Errors.invalidRequest();
        }
        if (text.isBlank()) {
            throw Errors.invalidRequest();
        }
        JsonNode root;
        try {
            root = MAPPER.readTree(text);
        } catch (JacksonException e) {
            throw Errors.invalidRequest();
        }
        if (root == null || !root.isObject()) {
            throw Errors.invalidRequest();
        }
        return root;
    }

    /**
     * Rejects an object that has a property outside the allowed set.
     *
     * @param node    an object node
     * @param allowed the known property names
     * @throws ApiException 400 invalid_request
     */
    public static void requireOnly(JsonNode node, Set<String> allowed) {
        for (String name : node.propertyNames()) {
            if (!allowed.contains(name)) {
                throw Errors.invalidRequest();
            }
        }
    }

    /**
     * A required string property.
     *
     * @param node  an object node
     * @param field the property name
     * @return the text
     * @throws ApiException 400 invalid_request when missing or not a string
     */
    public static String requiredText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isString()) {
            throw Errors.invalidRequest();
        }
        return value.stringValue();
    }

    /**
     * A required integral property that fits an int.
     *
     * @param node  an object node
     * @param field the property name
     * @return the value
     * @throws ApiException 400 invalid_request when missing, not integral, or out of int range
     */
    public static int requiredInt(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isIntegralNumber() || !value.canConvertToInt()) {
            throw Errors.invalidRequest();
        }
        return value.intValue();
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/config/LabGuardFilter.java`

`````java
package com.senior.ordertown.baseline.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Web plumbing (area {@code other}): the lab guard of every {@code /lab/**} request, the same rule as in the modular app.
 * <ol>
 *   <li>flag {@code ordertown.lab.enabled} off: every method answers 404 {@code not_found} (checked BEFORE the guard);</li>
 *   <li>the {@code Host} header must be {@code 127.0.0.1:<port>} or {@code localhost:<port>} (the port the request really
 *       arrived on), else 403 {@code forbidden_host}: this stops DNS rebinding;</li>
 *   <li>every POST needs the header {@code X-OrderTown-Lab: 1}, else 400 {@code lab_header_required}: a custom header forces
 *       a CORS preflight that no endpoint answers, so a simple cross-origin form POST cannot reach the lab.</li>
 * </ol>
 * The decision itself is the static {@link #decide} method, which needs no servlet and is tested with plain JUnit. No CORS
 * configuration exists anywhere. This is NOT authentication.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class LabGuardFilter extends OncePerRequestFilter {

    /** Name of the required custom header. */
    public static final String LAB_HEADER = "X-OrderTown-Lab";

    /** Outcome of the guard. */
    public enum Decision {
        /** The request may continue to the lab controller. */
        PASS,
        /** The lab flag is off. */
        NOT_FOUND,
        /** The Host header is not a loopback host with the server port. */
        FORBIDDEN_HOST,
        /** A POST without the lab header. */
        HEADER_REQUIRED
    }

    private final boolean labEnabled;

    /**
     * Creates the filter.
     *
     * @param environment source of {@code ordertown.lab.enabled} (default false)
     */
    public LabGuardFilter(Environment environment) {
        this.labEnabled = environment.getProperty("ordertown.lab.enabled", Boolean.class, Boolean.FALSE);
    }

    /**
     * The pure guard decision.
     *
     * @param labEnabled the lab flag
     * @param method     the HTTP method
     * @param hostHeader the raw Host header, may be null
     * @param localPort  the port the request arrived on
     * @param labHeader  the raw {@code X-OrderTown-Lab} header, may be null
     * @return what the filter must do
     */
    public static Decision decide(boolean labEnabled, String method, String hostHeader, int localPort, String labHeader) {
        if (!labEnabled) {
            return Decision.NOT_FOUND;
        }
        String host = hostHeader == null ? "" : hostHeader.strip().toLowerCase(Locale.ROOT);
        if (!host.equals("127.0.0.1:" + localPort) && !host.equals("localhost:" + localPort)) {
            return Decision.FORBIDDEN_HOST;
        }
        if ("POST".equals(method) && !"1".equals(labHeader == null ? null : labHeader.strip())) {
            return Decision.HEADER_REQUIRED;
        }
        return Decision.PASS;
    }

    /**
     * True when a path belongs to the lab. Path parameters ({@code ;x=1}) are removed first, because Spring ignores them
     * when it matches the path and the guard must not be bypassable with {@code /lab;x=1/reset}.
     *
     * @param path a request URI or servlet path, may be null
     * @return true for {@code /lab} and everything below it
     */
    public static boolean isLabPath(String path) {
        if (path == null) {
            return false;
        }
        String clean = path.replaceAll(";[^/]*", "");
        return clean.equals("/lab") || clean.startsWith("/lab/");
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !isLabPath(request.getRequestURI()) && !isLabPath(request.getServletPath());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Decision decision = decide(labEnabled, request.getMethod(), request.getHeader("Host"), request.getLocalPort(),
                request.getHeader(LAB_HEADER));
        switch (decision) {
            case PASS -> chain.doFilter(request, response);
            case NOT_FOUND -> reject(response, Errors.notFound());
            case FORBIDDEN_HOST -> reject(response, Errors.forbiddenHost());
            case HEADER_REQUIRED -> reject(response, Errors.labHeaderRequired());
        }
    }

    private void reject(HttpServletResponse response, ApiException error) throws IOException {
        byte[] body = JsonSupport.error(error.status(), error.code(), error.getMessage()).getBytes(StandardCharsets.UTF_8);
        response.setStatus(error.status());
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setContentLength(body.length);
        response.getOutputStream().write(body);
        response.getOutputStream().flush();
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/config/StartupChecks.java`

`````java
package com.senior.ordertown.baseline.config;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Configuration safety (area {@code other}): refuses to start with an unsafe address. The only rule of the baseline:
 * {@code server.address} must be exactly {@code 127.0.0.1} (a local lab, nothing here is meant for the network). The message
 * names the PROPERTY, never a value. The rule is the static {@link #check} method, which needs no Spring and is tested with
 * plain JUnit.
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
        if (serverAddress == null || !"127.0.0.1".equals(serverAddress.strip())) {
            throw new IllegalStateException("server.address must be 127.0.0.1: OrderTown is a local lab");
        }
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/config/Timestamps.java`

`````java
package com.senior.ordertown.baseline.config;

import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * Shared helper (area {@code other}): the contract timestamp format, a UTC ISO-8601 string with {@code Z} and whole seconds,
 * taken from an injected {@link Clock}.
 */
public final class Timestamps {

    private Timestamps() {
    }

    /**
     * The current time of the clock as a contract timestamp.
     *
     * @param clock the injected clock
     * @return for example {@code 2026-01-15T10:00:00Z}
     */
    public static String now(Clock clock) {
        return DateTimeFormatter.ISO_INSTANT.format(clock.instant().truncatedTo(ChronoUnit.SECONDS));
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/controller/CatalogController.java`

`````java
package com.senior.ordertown.baseline.controller;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.ordertown.baseline.config.ApiResponses;
import com.senior.ordertown.baseline.model.ProductRecord;
import com.senior.ordertown.baseline.service.CatalogService;

/**
 * Controller (area catalog): {@code GET /api/v1/products} and {@code GET /api/v1/products/{id}}.
 *
 * <p>BASELINE FLAW: the controller serializes the shared mutable {@link ProductRecord} (through its own {@code toView()})
 * instead of an immutable view type owned by the catalog's public API.
 */
@RestController
@RequestMapping("/api/v1")
public class CatalogController {

    private final CatalogService catalogService;

    /**
     * Creates the controller.
     *
     * @param catalogService the catalog service
     */
    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    /** All products ordered by id. */
    @GetMapping("/products")
    public ResponseEntity<String> list() {
        List<Object> views = new ArrayList<>();
        for (ProductRecord product : catalogService.list()) {
            views.add(product.toView());
        }
        return ApiResponses.ok(ApiResponses.field("products", views));
    }

    /**
     * One product.
     *
     * @param id the product id
     * @return 200 with the product, or 404 product_not_found
     */
    @GetMapping("/products/{id}")
    public ResponseEntity<String> get(@PathVariable("id") String id) {
        return ApiResponses.ok(catalogService.get(id).toView());
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/controller/InventoryController.java`

`````java
package com.senior.ordertown.baseline.controller;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.ordertown.baseline.config.ApiResponses;
import com.senior.ordertown.baseline.model.InventoryRecord;
import com.senior.ordertown.baseline.service.InventoryService;

/**
 * Controller (area inventory): {@code GET /api/v1/stock} and {@code GET /api/v1/stock/{productId}}.
 *
 * <p>BASELINE FLAW: it serializes the live {@link InventoryRecord} that the order and shipment services change, so a client
 * can read a value in the middle of a half-finished call chain; the modular app serves immutable {@code StockView}
 * snapshots taken under the inventory lock.
 */
@RestController
@RequestMapping("/api/v1")
public class InventoryController {

    private final InventoryService inventoryService;

    /**
     * Creates the controller.
     *
     * @param inventoryService the inventory service
     */
    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    /** Stock of every product ordered by product id. */
    @GetMapping("/stock")
    public ResponseEntity<String> list() {
        List<Object> views = new ArrayList<>();
        for (InventoryRecord record : inventoryService.listStock()) {
            views.add(record.toView());
        }
        return ApiResponses.ok(ApiResponses.field("stock", views));
    }

    /**
     * Stock of one product.
     *
     * @param productId the product id
     * @return 200 with the stock, or 404 product_not_found
     */
    @GetMapping("/stock/{productId}")
    public ResponseEntity<String> get(@PathVariable("productId") String productId) {
        return ApiResponses.ok(inventoryService.getStock(productId).toView());
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/controller/InvoiceController.java`

`````java
package com.senior.ordertown.baseline.controller;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.ordertown.baseline.config.ApiResponses;
import com.senior.ordertown.baseline.model.InvoiceRecord;
import com.senior.ordertown.baseline.service.BillingService;

/**
 * Controller (area billing): {@code GET /api/v1/invoices} and {@code GET /api/v1/invoices/{orderId}}.
 *
 * <p>BASELINE FLAW: the web layer holds the mutable {@link InvoiceRecord} of the billing area; in the modular app the
 * billing controller is private to {@code billing.internal.web} and shows an immutable {@code InvoiceView}.
 */
@RestController
@RequestMapping("/api/v1")
public class InvoiceController {

    private final BillingService billingService;

    /**
     * Creates the controller.
     *
     * @param billingService the billing service
     */
    public InvoiceController(BillingService billingService) {
        this.billingService = billingService;
    }

    /** All invoices ordered by invoice id. */
    @GetMapping("/invoices")
    public ResponseEntity<String> list() {
        List<Object> views = new ArrayList<>();
        for (InvoiceRecord invoice : billingService.list()) {
            views.add(invoice.toView());
        }
        return ApiResponses.ok(ApiResponses.field("invoices", views));
    }

    /**
     * The invoice of an order.
     *
     * @param orderId the order id
     * @return 200 with the invoice, or 404 invoice_not_found
     */
    @GetMapping("/invoices/{orderId}")
    public ResponseEntity<String> getByOrder(@PathVariable("orderId") String orderId) {
        return ApiResponses.ok(billingService.getByOrder(orderId).toView());
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/controller/LabController.java`

`````java
package com.senior.ordertown.baseline.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.ordertown.baseline.config.ApiResponses;
import com.senior.ordertown.baseline.config.ConsistencyReport;
import com.senior.ordertown.baseline.config.Errors;
import com.senior.ordertown.baseline.config.FailureSwitch;
import com.senior.ordertown.baseline.repository.InventoryRepository;
import com.senior.ordertown.baseline.repository.InvoiceRepository;
import com.senior.ordertown.baseline.repository.OrderRepository;
import com.senior.ordertown.baseline.repository.ProductRepository;
import com.senior.ordertown.baseline.repository.ShipmentRepository;

/**
 * Lab tooling (area {@code other}): the {@code /lab/**} endpoints of the baseline: {@code POST /lab/reset},
 * {@code POST /lab/fail}, {@code GET /lab/info}, {@code GET /lab/consistency}. Every request has already passed
 * {@code LabGuardFilter}, which also answers 404 for the whole {@code /lab/**} tree while the flag is off.
 *
 * <p>There is deliberately NO {@code /lab/redeliver}, {@code /lab/redeliver-failed} or {@code /lab/events}: the baseline
 * has no events, so those paths are unmapped and answer 404 {@code not_found}. A half-applied order cannot be healed by the
 * lab; only {@code POST /orders/{id}/cancel} can clean a CONFIRMED one.
 *
 * <p>BASELINE FLAW: the reset reaches into the five repositories directly. The modular app resets every
 * {@code Resettable} store through one shared-kernel interface.
 */
@RestController
@RequestMapping("/lab")
public class LabController {

    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final OrderRepository orderRepository;
    private final InvoiceRepository invoiceRepository;
    private final ShipmentRepository shipmentRepository;
    private final FailureSwitch failureSwitch;
    private final ConsistencyReport consistencyReport;

    /**
     * Creates the controller.
     *
     * @param productRepository   product store
     * @param inventoryRepository stock store
     * @param orderRepository     order store
     * @param invoiceRepository   invoice store
     * @param shipmentRepository  shipment store
     * @param failureSwitch       the failure switch
     * @param consistencyReport   the consistency check
     */
    public LabController(ProductRepository productRepository, InventoryRepository inventoryRepository,
                         OrderRepository orderRepository, InvoiceRepository invoiceRepository,
                         ShipmentRepository shipmentRepository, FailureSwitch failureSwitch,
                         ConsistencyReport consistencyReport) {
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
        this.orderRepository = orderRepository;
        this.invoiceRepository = invoiceRepository;
        this.shipmentRepository = shipmentRepository;
        this.failureSwitch = failureSwitch;
        this.consistencyReport = consistencyReport;
    }

    /**
     * Restores the fixture, deletes orders, invoices and shipments, restarts every sequence, disarms the failure.
     *
     * @return 200 {@code {"status":"reset"}}
     */
    @PostMapping("/reset")
    public ResponseEntity<String> reset() {
        productRepository.reset();
        inventoryRepository.reset();
        orderRepository.reset();
        invoiceRepository.reset();
        shipmentRepository.reset();
        failureSwitch.clear();
        return ApiResponses.ok(ApiResponses.field("status", "reset"));
    }

    /**
     * Arms or disarms a failing service call (sticky until {@code none} or a reset).
     *
     * @param listener {@code billing}, {@code fulfilment} or {@code none}
     * @return 200 {@code {"failingListener":"..."}}; 400 invalid_request for any other value (also {@code inventory} and
     *         {@code ordering}, which the baseline does not have)
     */
    @PostMapping("/fail")
    public ResponseEntity<String> fail(@RequestParam(name = "listener", required = false) String listener) {
        if (!FailureSwitch.isAccepted(listener)) {
            throw Errors.invalidRequest();
        }
        failureSwitch.arm(listener);
        return ApiResponses.ok(ApiResponses.field("failingListener", failureSwitch.current()));
    }

    /**
     * Describes the running application.
     *
     * @return 200 with application {@code baseline}, fulfilmentMode {@code in-process}, the armed call and the lab flag
     */
    @GetMapping("/info")
    public ResponseEntity<String> info() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("application", "baseline");
        body.put("fulfilmentMode", "in-process");
        body.put("failingListener", failureSwitch.current());
        body.put("labEnabled", true);
        return ApiResponses.ok(body);
    }

    /**
     * The consistency report.
     *
     * @return 200 with the report of {@link ConsistencyReport}
     */
    @GetMapping("/consistency")
    public ResponseEntity<String> consistency() {
        return ApiResponses.ok(consistencyReport.build());
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/controller/OrderController.java`

`````java
package com.senior.ordertown.baseline.controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.ordertown.baseline.config.ApiResponses;
import com.senior.ordertown.baseline.config.Errors;
import com.senior.ordertown.baseline.config.JsonSupport;
import com.senior.ordertown.baseline.model.OrderLineRecord;
import com.senior.ordertown.baseline.model.OrderRecord;
import com.senior.ordertown.baseline.service.OrderService;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.databind.JsonNode;

/**
 * Controller (area order): the order endpoints under {@code /api/v1/orders}. It checks the HTTP shape (media type, strict
 * JSON, id patterns, integral quantity), then hands over to {@link OrderService}. Check order of {@code POST /orders}:
 * media type, JSON shape and id patterns ({@code invalid_request}), then the service's {@code invalid_lines},
 * {@code invalid_quantity}, product existence and stock.
 *
 * <p>BASELINE FLAW: the controller builds {@link OrderLineRecord}s (the shared mutable model class) straight from the
 * request and the service fills in their prices and keeps the very same objects as the stored order. The modular app turns
 * the request into an immutable {@code PlaceOrderCommand} of shared-kernel {@code StockLine}s.
 */
@RestController
@RequestMapping("/api/v1")
public class OrderController {

    private static final Set<String> BODY_FIELDS = Set.of("customerId", "lines");
    private static final Set<String> LINE_FIELDS = Set.of("productId", "quantity");

    private final OrderService orderService;

    /**
     * Creates the controller.
     *
     * @param orderService the order service
     */
    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /**
     * The shape-checked fields of a place-order request.
     *
     * @param customerId customer id matching the id pattern
     * @param lines      unpriced lines (productId and quantity set), at most as many as the body had
     */
    public record PlaceRequest(String customerId, List<OrderLineRecord> lines) {
    }

    /**
     * Parses and shape-checks a request body. The VALUES (number of lines, quantity range, existence) are the service's.
     *
     * @param body the raw body
     * @return the shape-checked request
     * @throws com.senior.ordertown.baseline.config.ApiException 400 invalid_request for every shape violation
     */
    public static PlaceRequest parse(byte[] body) {
        JsonNode root = JsonSupport.parseObject(body);
        JsonSupport.requireOnly(root, BODY_FIELDS);
        String customerId = JsonSupport.requiredText(root, "customerId");
        if (!JsonSupport.isIdentifier(customerId)) {
            throw Errors.invalidRequest();
        }
        JsonNode linesNode = root.get("lines");
        if (linesNode == null || !linesNode.isArray()) {
            throw Errors.invalidRequest();
        }
        List<OrderLineRecord> lines = new ArrayList<>();
        for (int i = 0; i < linesNode.size(); i++) {
            JsonNode line = linesNode.get(i);
            if (!line.isObject()) {
                throw Errors.invalidRequest();
            }
            JsonSupport.requireOnly(line, LINE_FIELDS);
            String productId = JsonSupport.requiredText(line, "productId");
            if (!JsonSupport.isIdentifier(productId)) {
                throw Errors.invalidRequest();
            }
            lines.add(OrderLineRecord.requested(productId, JsonSupport.requiredInt(line, "quantity")));
        }
        return new PlaceRequest(customerId, lines);
    }

    /**
     * Places an order: 201 with the order in the state the synchronous chain reached.
     *
     * @param request the servlet request (the body is read here, strictly)
     * @return 201 with the order view
     * @throws IOException when the body cannot be read
     */
    @PostMapping("/orders")
    public ResponseEntity<String> place(HttpServletRequest request) throws IOException {
        JsonSupport.requireJsonContentType(request.getContentType());
        PlaceRequest placeRequest = parse(JsonSupport.readLimited(request.getInputStream()));
        OrderRecord order = orderService.place(placeRequest.customerId(), placeRequest.lines());
        return ApiResponses.created(order.toView());
    }

    /**
     * One order.
     *
     * @param id the order id
     * @return 200 with the order, or 404 order_not_found
     */
    @GetMapping("/orders/{id}")
    public ResponseEntity<String> get(@PathVariable("id") String id) {
        return ApiResponses.ok(orderService.get(id).toView());
    }

    /** All orders ordered by order id. */
    @GetMapping("/orders")
    public ResponseEntity<String> list() {
        List<Object> views = new ArrayList<>();
        for (OrderRecord order : orderService.list()) {
            views.add(order.toView());
        }
        return ApiResponses.ok(ApiResponses.field("orders", views));
    }

    /**
     * Cancels a CONFIRMED order (no body).
     *
     * @param id the order id
     * @return 200 with the cancelled order; 404 order_not_found; 409 invalid_transition
     */
    @PostMapping("/orders/{id}/cancel")
    public ResponseEntity<String> cancel(@PathVariable("id") String id) {
        return ApiResponses.ok(orderService.cancel(id).toView());
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/controller/ShipmentController.java`

`````java
package com.senior.ordertown.baseline.controller;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.ordertown.baseline.config.ApiResponses;
import com.senior.ordertown.baseline.model.ShipmentRecord;
import com.senior.ordertown.baseline.service.ShipmentService;

/**
 * Controller (area shipment): {@code GET /api/v1/shipments} and {@code GET /api/v1/shipments/{orderId}}.
 *
 * <p>BASELINE FLAW: the web layer holds the mutable {@link ShipmentRecord} of the shipment area. The baseline has no
 * {@code FulfilmentPort}: there is no interface that a remote service could implement, which is why this area cannot be
 * extracted the way the modular app's fulfilment module can.
 */
@RestController
@RequestMapping("/api/v1")
public class ShipmentController {

    private final ShipmentService shipmentService;

    /**
     * Creates the controller.
     *
     * @param shipmentService the shipment service
     */
    public ShipmentController(ShipmentService shipmentService) {
        this.shipmentService = shipmentService;
    }

    /** All shipments ordered by shipment id. */
    @GetMapping("/shipments")
    public ResponseEntity<String> list() {
        List<Object> views = new ArrayList<>();
        for (ShipmentRecord shipment : shipmentService.list()) {
            views.add(shipment.toView());
        }
        return ApiResponses.ok(ApiResponses.field("shipments", views));
    }

    /**
     * The shipment of an order.
     *
     * @param orderId the order id
     * @return 200 with the shipment, or 404 shipment_not_found
     */
    @GetMapping("/shipments/{orderId}")
    public ResponseEntity<String> getByOrder(@PathVariable("orderId") String orderId) {
        return ApiResponses.ok(shipmentService.getByOrder(orderId).toView());
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/model/InventoryRecord.java`

`````java
package com.senior.ordertown.baseline.model;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Model (area inventory): the stock of one product, a SHARED MUTABLE class.
 *
 * <p>BASELINE FLAW: the inventory repository returns the live object, and the order service, the shipment service and the
 * consistency check all read or change {@code onHand} and {@code reserved} on it. The accessors are synchronized only so
 * that a reader sees the last write; the invariants (reserved never above on hand) are enforced by whoever remembers to,
 * not by this class. The modular app keeps the quantities private to the inventory module and publishes immutable
 * {@code StockView} snapshots.
 */
public class InventoryRecord {

    private final String productId;
    private int onHand;
    private int reserved;

    /**
     * Creates a stock record.
     *
     * @param productId product id
     * @param onHand    physical units
     */
    public InventoryRecord(String productId, int onHand) {
        this.productId = productId;
        this.onHand = onHand;
        this.reserved = 0;
    }

    /** Product id. */
    public String getProductId() {
        return productId;
    }

    /** Physical units. */
    public synchronized int getOnHand() {
        return onHand;
    }

    /** Replaces the physical units (BASELINE FLAW: any caller may). */
    public synchronized void setOnHand(int onHand) {
        this.onHand = onHand;
    }

    /** Units promised to orders that are not yet shipped. */
    public synchronized int getReserved() {
        return reserved;
    }

    /** Replaces the reserved units (BASELINE FLAW: any caller may). */
    public synchronized void setReserved(int reserved) {
        this.reserved = reserved;
    }

    /** Units that can still be reserved: on hand minus reserved. */
    public synchronized int available() {
        return onHand - reserved;
    }

    /** The contract JSON shape: productId, onHand, reserved, available. */
    public synchronized Map<String, Object> toView() {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("productId", productId);
        view.put("onHand", onHand);
        view.put("reserved", reserved);
        view.put("available", onHand - reserved);
        return view;
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/model/InvoiceRecord.java`

`````java
package com.senior.ordertown.baseline.model;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Model (area billing): a simulated invoice, a SHARED MUTABLE class.
 *
 * <p>BASELINE FLAW: the order service looks invoices up through the invoice repository to decide whether to bill, and the
 * consistency check counts them per order; the fields have setters so any holder may rewrite a stored invoice. The modular
 * app keeps invoices private to the billing module and shows other modules an immutable {@code InvoiceView}.
 */
public class InvoiceRecord {

    private final String invoiceId;
    private final String orderId;
    private long subtotalMinor;
    private long taxMinor;
    private long totalMinor;
    private final String currency;
    private final String issuedAt;

    /**
     * Creates an invoice.
     *
     * @param invoiceId     {@code INV-} plus six digits
     * @param orderId       the billed order
     * @param subtotalMinor sum of the order's line totals
     * @param taxMinor      18 percent of the subtotal, rounded half up
     * @param totalMinor    subtotal plus tax
     * @param currency      currency code
     * @param issuedAt      contract timestamp
     */
    public InvoiceRecord(String invoiceId, String orderId, long subtotalMinor, long taxMinor, long totalMinor,
                         String currency, String issuedAt) {
        this.invoiceId = invoiceId;
        this.orderId = orderId;
        this.subtotalMinor = subtotalMinor;
        this.taxMinor = taxMinor;
        this.totalMinor = totalMinor;
        this.currency = currency;
        this.issuedAt = issuedAt;
    }

    /** Invoice id. */
    public String getInvoiceId() {
        return invoiceId;
    }

    /** Billed order id. */
    public String getOrderId() {
        return orderId;
    }

    /** Subtotal in minor units. */
    public long getSubtotalMinor() {
        return subtotalMinor;
    }

    /** Replaces the subtotal (BASELINE FLAW). */
    public void setSubtotalMinor(long subtotalMinor) {
        this.subtotalMinor = subtotalMinor;
    }

    /** Tax in minor units. */
    public long getTaxMinor() {
        return taxMinor;
    }

    /** Replaces the tax (BASELINE FLAW). */
    public void setTaxMinor(long taxMinor) {
        this.taxMinor = taxMinor;
    }

    /** Total in minor units. */
    public long getTotalMinor() {
        return totalMinor;
    }

    /** Replaces the total (BASELINE FLAW). */
    public void setTotalMinor(long totalMinor) {
        this.totalMinor = totalMinor;
    }

    /** Currency code. */
    public String getCurrency() {
        return currency;
    }

    /** Issue timestamp. */
    public String getIssuedAt() {
        return issuedAt;
    }

    /** The contract JSON shape: invoiceId, orderId, subtotalMinor, taxMinor, totalMinor, currency, issuedAt. */
    public Map<String, Object> toView() {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("invoiceId", invoiceId);
        view.put("orderId", orderId);
        view.put("subtotalMinor", subtotalMinor);
        view.put("taxMinor", taxMinor);
        view.put("totalMinor", totalMinor);
        view.put("currency", currency);
        view.put("issuedAt", issuedAt);
        return view;
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/model/OrderLineRecord.java`

`````java
package com.senior.ordertown.baseline.model;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Model (area order): one order line, a SHARED MUTABLE class used by every area.
 *
 * <p>BASELINE FLAW: the same object is the request line (price still zero), the line that the inventory repository reserves
 * and releases, the line that the shipment service commits, and the line that is stored and serialized. It is filled in
 * step by step as it travels through the call chain. The modular app uses three different immutable types for these roles
 * ({@code StockLine} of the shared kernel, {@code PlaceOrderCommand}, {@code OrderLineView}).
 */
public class OrderLineRecord {

    private final String productId;
    private final int quantity;
    private long unitPriceMinor;
    private long lineTotalMinor;

    private OrderLineRecord(String productId, int quantity) {
        this.productId = productId;
        this.quantity = quantity;
    }

    /**
     * A requested line, not yet priced.
     *
     * @param productId product id
     * @param quantity  requested quantity
     * @return a line with price and total zero
     */
    public static OrderLineRecord requested(String productId, int quantity) {
        return new OrderLineRecord(productId, quantity);
    }

    /** Product id. */
    public String getProductId() {
        return productId;
    }

    /** Quantity. */
    public int getQuantity() {
        return quantity;
    }

    /** Unit price in minor units (zero until the order service prices the line). */
    public long getUnitPriceMinor() {
        return unitPriceMinor;
    }

    /** Sets the unit price. */
    public void setUnitPriceMinor(long unitPriceMinor) {
        this.unitPriceMinor = unitPriceMinor;
    }

    /** Line total in minor units (zero until priced). */
    public long getLineTotalMinor() {
        return lineTotalMinor;
    }

    /** Sets the line total. */
    public void setLineTotalMinor(long lineTotalMinor) {
        this.lineTotalMinor = lineTotalMinor;
    }

    /** The contract JSON shape: productId, quantity, unitPriceMinor, lineTotalMinor. */
    public Map<String, Object> toView() {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("productId", productId);
        view.put("quantity", quantity);
        view.put("unitPriceMinor", unitPriceMinor);
        view.put("lineTotalMinor", lineTotalMinor);
        return view;
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/model/OrderRecord.java`

`````java
package com.senior.ordertown.baseline.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.senior.ordertown.baseline.config.Fixture;

/**
 * Model (area order): the order, a SHARED MUTABLE class that the order, inventory, billing and shipment areas all hold and
 * change.
 *
 * <p>BASELINE FLAW: {@code BillingService} and {@code ShipmentService} move the order forward by calling
 * {@link #setStatus} on the very object that {@code OrderService} stored, and {@code InventoryService} reads it to compute
 * reservations. There is no aggregate that owns the state machine, so nothing stops a caller from jumping from CONFIRMED to
 * SHIPPED. The modular app keeps {@code Order} private to the ordering module and changes it only through its own
 * subscriber, which ignores (and counts) an event whose transition is invalid.
 */
public class OrderRecord {

    private final String orderId;
    private final String customerId;
    private volatile OrderStatus status;
    private final List<OrderLineRecord> lines;
    private final long totalMinor;
    private final String createdAt;

    /**
     * Creates an order.
     *
     * @param orderId    {@code ORD-} plus six digits
     * @param customerId customer id
     * @param status     initial status
     * @param lines      priced lines (the list is kept, not copied: BASELINE FLAW)
     * @param totalMinor sum of the line totals, no tax
     * @param createdAt  contract timestamp
     */
    public OrderRecord(String orderId, String customerId, OrderStatus status, List<OrderLineRecord> lines,
                       long totalMinor, String createdAt) {
        this.orderId = orderId;
        this.customerId = customerId;
        this.status = status;
        this.lines = lines;
        this.totalMinor = totalMinor;
        this.createdAt = createdAt;
    }

    /** Order id. */
    public String getOrderId() {
        return orderId;
    }

    /** Customer id. */
    public String getCustomerId() {
        return customerId;
    }

    /** Current lifecycle status. */
    public OrderStatus getStatus() {
        return status;
    }

    /** Sets the status with no transition check (BASELINE FLAW). */
    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    /** The live line list (BASELINE FLAW: not a copy). */
    public List<OrderLineRecord> getLines() {
        return lines;
    }

    /** Sum of the line totals. */
    public long getTotalMinor() {
        return totalMinor;
    }

    /** Creation timestamp. */
    public String getCreatedAt() {
        return createdAt;
    }

    /** The contract JSON shape: orderId, customerId, status, lines, totalMinor, currency, createdAt. */
    public Map<String, Object> toView() {
        List<Object> lineViews = new ArrayList<>();
        for (OrderLineRecord line : lines) {
            lineViews.add(line.toView());
        }
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("orderId", orderId);
        view.put("customerId", customerId);
        view.put("status", status.name());
        view.put("lines", lineViews);
        view.put("totalMinor", totalMinor);
        view.put("currency", Fixture.CURRENCY);
        view.put("createdAt", createdAt);
        return view;
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/model/OrderStatus.java`

`````java
package com.senior.ordertown.baseline.model;

/**
 * Model (area order): the order lifecycle {@code CONFIRMED -> INVOICED -> SHIPPED} and {@code CONFIRMED -> CANCELLED}.
 *
 * <p>BASELINE FLAW: this enum carries no transition rule. The legal moves are scattered over {@code OrderService} (cancel,
 * mark invoiced), {@code BillingService} and {@code ShipmentService} (which set the status directly through the shared
 * {@link OrderRecord}). The modular app has {@code OrderStatus.canMoveTo} and a single aggregate that applies it.
 */
public enum OrderStatus {
    /** Stock reserved, the order stored. */
    CONFIRMED,
    /** The invoice was issued. */
    INVOICED,
    /** The shipment was created and the stock committed. */
    SHIPPED,
    /** Cancelled while CONFIRMED; the stock was released. */
    CANCELLED
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/model/ProductRecord.java`

`````java
package com.senior.ordertown.baseline.model;

import java.util.LinkedHashMap;
import java.util.Map;

import com.senior.ordertown.baseline.config.Fixture;

/**
 * Model (area catalog): a product, as a SHARED MUTABLE class that the catalog, the order placement and the web layer all
 * touch.
 *
 * <p>BASELINE FLAW: public setters on a class that every area holds a reference to (the repository hands out the live
 * object), so any caller can change a price behind the catalog's back; and the class knows its own JSON shape
 * ({@link #toView()}). The modular app has an immutable {@code ProductView} record that the catalog module hands out, and a
 * separate controller that shapes the JSON.
 */
public class ProductRecord {

    private String id;
    private String name;
    private long priceMinor;

    /**
     * Creates a product.
     *
     * @param id         product id
     * @param name       display name
     * @param priceMinor unit price in minor units
     */
    public ProductRecord(String id, String name, long priceMinor) {
        this.id = id;
        this.name = name;
        this.priceMinor = priceMinor;
    }

    /** Product id. */
    public String getId() {
        return id;
    }

    /** Replaces the id (BASELINE FLAW: ids are not meant to change). */
    public void setId(String id) {
        this.id = id;
    }

    /** Display name. */
    public String getName() {
        return name;
    }

    /** Replaces the name. */
    public void setName(String name) {
        this.name = name;
    }

    /** Unit price in minor units. */
    public long getPriceMinor() {
        return priceMinor;
    }

    /** Replaces the price. */
    public void setPriceMinor(long priceMinor) {
        this.priceMinor = priceMinor;
    }

    /** The contract JSON shape in contract field order: id, name, priceMinor, currency. */
    public Map<String, Object> toView() {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", id);
        view.put("name", name);
        view.put("priceMinor", priceMinor);
        view.put("currency", Fixture.CURRENCY);
        return view;
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/model/ShipmentRecord.java`

`````java
package com.senior.ordertown.baseline.model;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Model (area shipment): a simulated shipment, a SHARED MUTABLE class.
 *
 * <p>BASELINE FLAW: the order service checks the shipment repository directly before shipping, the shipment service stores
 * the record and then also changes stock and order state, and the consistency check counts shipments per order. The modular
 * app keeps shipments inside the fulfilment module behind the {@code FulfilmentPort} interface, which is what makes the
 * module extractable into its own service; this class cannot be extracted because three other areas hold it.
 */
public class ShipmentRecord {

    private final String shipmentId;
    private final String orderId;
    private final String carrier;
    private final String trackingCode;
    private String status;
    private final String shippedAt;

    /**
     * Creates a shipment.
     *
     * @param shipmentId   {@code SHP-} plus six digits
     * @param orderId      the shipped order
     * @param carrier      carrier name
     * @param trackingCode {@code TRK-} plus the six digits of the shipment id
     * @param status       shipment status
     * @param shippedAt    contract timestamp
     */
    public ShipmentRecord(String shipmentId, String orderId, String carrier, String trackingCode, String status,
                          String shippedAt) {
        this.shipmentId = shipmentId;
        this.orderId = orderId;
        this.carrier = carrier;
        this.trackingCode = trackingCode;
        this.status = status;
        this.shippedAt = shippedAt;
    }

    /** Shipment id. */
    public String getShipmentId() {
        return shipmentId;
    }

    /** Shipped order id. */
    public String getOrderId() {
        return orderId;
    }

    /** Carrier name. */
    public String getCarrier() {
        return carrier;
    }

    /** Tracking code. */
    public String getTrackingCode() {
        return trackingCode;
    }

    /** Shipment status. */
    public String getStatus() {
        return status;
    }

    /** Replaces the status (BASELINE FLAW). */
    public void setStatus(String status) {
        this.status = status;
    }

    /** Ship timestamp. */
    public String getShippedAt() {
        return shippedAt;
    }

    /** The contract JSON shape: shipmentId, orderId, carrier, trackingCode, status, shippedAt. */
    public Map<String, Object> toView() {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("shipmentId", shipmentId);
        view.put("orderId", orderId);
        view.put("carrier", carrier);
        view.put("trackingCode", trackingCode);
        view.put("status", status);
        view.put("shippedAt", shippedAt);
        return view;
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/repository/InventoryRepository.java`

`````java
package com.senior.ordertown.baseline.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Component;

import com.senior.ordertown.baseline.config.Errors;
import com.senior.ordertown.baseline.config.Fixture;
import com.senior.ordertown.baseline.model.InventoryRecord;
import com.senior.ordertown.baseline.model.OrderLineRecord;

/**
 * Repository (area inventory): the in-memory stock per product, ordered by product id, with ONE lock (the instance) so that
 * {@link #reserveAll} is atomic: all lines are checked, then all are applied, or nothing changes.
 *
 * <p>BASELINE FLAW 1: this repository is called directly by {@code OrderService} (reserve, release) and by
 * {@code ShipmentService} (commit), so the stock rules are spread over three services. The modular app reaches stock only
 * through {@code InventoryApi.reserve} and the {@code InventorySubscriber}.
 *
 * <p>BASELINE FLAW 2: the methods take {@link OrderLineRecord}, a model class of the ORDER area, so the inventory area
 * depends on the order area's model; and {@link #findAll()} hands out the live {@link InventoryRecord}s.
 */
@Component
public class InventoryRepository {

    private final Map<String, InventoryRecord> stock = new TreeMap<>();

    /** Creates the repository with the fixture stock. */
    public InventoryRepository() {
        reset();
    }

    /** Restores the fixture stock (P1 5, P2 1) with nothing reserved (lab reset). */
    public synchronized void reset() {
        stock.clear();
        for (Map.Entry<String, Integer> entry : Fixture.INITIAL_STOCK.entrySet()) {
            stock.put(entry.getKey(), new InventoryRecord(entry.getKey(), entry.getValue()));
        }
    }

    /** All stock records ordered by product id; the records are the live objects. */
    public synchronized List<InventoryRecord> findAll() {
        return new ArrayList<>(stock.values());
    }

    /** One stock record or null; the record is the live object. */
    public synchronized InventoryRecord find(String productId) {
        return stock.get(productId);
    }

    /**
     * Reserves every line, all or nothing. Lines are checked in order and the FIRST line that cannot be reserved decides.
     *
     * @param lines the lines (distinct products, validated by the caller)
     * @throws com.senior.ordertown.baseline.config.ApiException 404 product_not_found or 422 insufficient_stock; nothing
     *                                                           is reserved then
     */
    public synchronized void reserveAll(List<OrderLineRecord> lines) {
        for (OrderLineRecord line : lines) {
            InventoryRecord record = stock.get(line.getProductId());
            if (record == null) {
                throw Errors.productNotFound();
            }
            if (record.available() < line.getQuantity()) {
                throw Errors.insufficientStock();
            }
        }
        for (OrderLineRecord line : lines) {
            InventoryRecord record = stock.get(line.getProductId());
            record.setReserved(record.getReserved() + line.getQuantity());
        }
    }

    /**
     * Releases the reservation of a cancelled order: {@code reserved -= quantity}.
     *
     * @param lines the lines of the order
     */
    public synchronized void release(List<OrderLineRecord> lines) {
        for (OrderLineRecord line : lines) {
            InventoryRecord record = stock.get(line.getProductId());
            if (record != null) {
                record.setReserved(record.getReserved() - line.getQuantity());
            }
        }
    }

    /**
     * Commits the reservation of a shipped order: {@code onHand -= quantity} and {@code reserved -= quantity}.
     *
     * @param lines the lines of the order
     */
    public synchronized void commit(List<OrderLineRecord> lines) {
        for (OrderLineRecord line : lines) {
            InventoryRecord record = stock.get(line.getProductId());
            if (record != null) {
                record.setOnHand(record.getOnHand() - line.getQuantity());
                record.setReserved(record.getReserved() - line.getQuantity());
            }
        }
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/repository/InvoiceRepository.java`

`````java
package com.senior.ordertown.baseline.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Component;

import com.senior.ordertown.baseline.model.InvoiceRecord;

/**
 * Repository (area billing): the in-memory invoices ordered by invoice id, and the {@code INV-} id sequence.
 *
 * <p>BASELINE FLAW: {@code OrderService.place} calls this repository directly to ask "was this order already billed?" and
 * {@code BillingService} writes to it, so the idempotency rule lives in the wrong area. The modular app keeps the
 * processed-event set and the one-invoice-per-order rule inside {@code billing.internal}.
 */
@Component
public class InvoiceRepository {

    private final Map<String, InvoiceRecord> invoices = new TreeMap<>();
    private int sequence;

    /** Restores the empty state and restarts the id sequence (lab reset). */
    public synchronized void reset() {
        invoices.clear();
        sequence = 0;
    }

    /** The next invoice id, {@code INV-000001} and so on. */
    public synchronized String nextId() {
        sequence++;
        return String.format("INV-%06d", sequence);
    }

    /** Stores an invoice. */
    public synchronized void save(InvoiceRecord invoice) {
        invoices.put(invoice.getInvoiceId(), invoice);
    }

    /** The first invoice of an order or null. */
    public synchronized InvoiceRecord findByOrder(String orderId) {
        for (InvoiceRecord invoice : invoices.values()) {
            if (invoice.getOrderId().equals(orderId)) {
                return invoice;
            }
        }
        return null;
    }

    /** All invoices ordered by invoice id; the records are the live objects. */
    public synchronized List<InvoiceRecord> findAll() {
        return new ArrayList<>(invoices.values());
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/repository/OrderRepository.java`

`````java
package com.senior.ordertown.baseline.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Component;

import com.senior.ordertown.baseline.model.OrderRecord;

/**
 * Repository (area order): the in-memory orders ordered by order id, and the {@code ORD-} id sequence.
 *
 * <p>BASELINE FLAW: every other area uses this repository: {@code BillingService} and {@code ShipmentService} look the
 * order up and change its status here (the call-back cycles), and {@code InventoryService} reads it to compute what is
 * reserved. The repository hands out the live {@link OrderRecord}. In the modular app only the ordering module can see its
 * store; the others learn about an order through events.
 */
@Component
public class OrderRepository {

    private final Map<String, OrderRecord> orders = new TreeMap<>();
    private int sequence;

    /** Restores the empty state and restarts the id sequence (lab reset). */
    public synchronized void reset() {
        orders.clear();
        sequence = 0;
    }

    /** The next order id, {@code ORD-000001} and so on. */
    public synchronized String nextId() {
        sequence++;
        return String.format("ORD-%06d", sequence);
    }

    /** Stores (or replaces) an order. */
    public synchronized void save(OrderRecord order) {
        orders.put(order.getOrderId(), order);
    }

    /** One order or null; the record is the live object. */
    public synchronized OrderRecord find(String orderId) {
        return orders.get(orderId);
    }

    /** All orders ordered by order id; the records are the live objects. */
    public synchronized List<OrderRecord> findAll() {
        return new ArrayList<>(orders.values());
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/repository/ProductRepository.java`

`````java
package com.senior.ordertown.baseline.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Component;

import com.senior.ordertown.baseline.config.Fixture;
import com.senior.ordertown.baseline.model.ProductRecord;

/**
 * Repository (area catalog): the in-memory products, ordered by id.
 *
 * <p>BASELINE FLAW: this repository is called directly by {@code OrderService} to price the lines (and by
 * {@code CatalogService} for the product endpoints), and it hands out the live {@link ProductRecord}. The modular app
 * lets {@code ordering} reach the catalog only through the {@code CatalogApi} interface that returns immutable views.
 */
@Component
public class ProductRepository {

    private final Map<String, ProductRecord> products = new TreeMap<>();

    /** Creates the repository with the fixture products. */
    public ProductRepository() {
        reset();
    }

    /** Restores the fixture products (lab reset). */
    public synchronized void reset() {
        products.clear();
        for (Fixture.Item item : Fixture.PRODUCTS) {
            products.put(item.id(), new ProductRecord(item.id(), item.name(), item.priceMinor()));
        }
    }

    /** All products ordered by id; the records are the live objects. */
    public synchronized List<ProductRecord> findAll() {
        return new ArrayList<>(products.values());
    }

    /** One product or null; the record is the live object. */
    public synchronized ProductRecord find(String id) {
        return products.get(id);
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/repository/ShipmentRepository.java`

`````java
package com.senior.ordertown.baseline.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Component;

import com.senior.ordertown.baseline.model.ShipmentRecord;

/**
 * Repository (area shipment): the in-memory shipments ordered by shipment id, and the {@code SHP-} id sequence.
 *
 * <p>BASELINE FLAW: {@code OrderService.place} calls this repository directly to ask "was this order already shipped?",
 * and {@code ShipmentService} writes to it. Because the order service reaches the shipment STORE, the shipment area cannot
 * be moved behind an interface or into another process. The modular app puts {@code FulfilmentPort} between the two, so
 * the fulfilment module could be extracted into {@code fulfilment-service} without touching the order code.
 */
@Component
public class ShipmentRepository {

    private final Map<String, ShipmentRecord> shipments = new TreeMap<>();
    private int sequence;

    /** Restores the empty state and restarts the id sequence (lab reset). */
    public synchronized void reset() {
        shipments.clear();
        sequence = 0;
    }

    /** The next shipment id, {@code SHP-000001} and so on. */
    public synchronized String nextId() {
        sequence++;
        return String.format("SHP-%06d", sequence);
    }

    /** Stores a shipment. */
    public synchronized void save(ShipmentRecord shipment) {
        shipments.put(shipment.getShipmentId(), shipment);
    }

    /** The first shipment of an order or null. */
    public synchronized ShipmentRecord findByOrder(String orderId) {
        for (ShipmentRecord shipment : shipments.values()) {
            if (shipment.getOrderId().equals(orderId)) {
                return shipment;
            }
        }
        return null;
    }

    /** All shipments ordered by shipment id; the records are the live objects. */
    public synchronized List<ShipmentRecord> findAll() {
        return new ArrayList<>(shipments.values());
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/service/BillingService.java`

`````java
package com.senior.ordertown.baseline.service;

import java.time.Clock;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import com.senior.ordertown.baseline.config.Errors;
import com.senior.ordertown.baseline.config.FailureSwitch;
import com.senior.ordertown.baseline.config.Fixture;
import com.senior.ordertown.baseline.config.Timestamps;
import com.senior.ordertown.baseline.model.InvoiceRecord;
import com.senior.ordertown.baseline.model.OrderRecord;
import com.senior.ordertown.baseline.repository.InvoiceRepository;

/**
 * Service (area billing): issues the simulated invoice and reads invoices for the web layer.
 *
 * <p>BASELINE FLAW 1 (cycle): {@link #issueInvoice} is called by {@code OrderService.place} and calls BACK into
 * {@code OrderService.markInvoiced} to move the order to {@code INVOICED}. {@code OrderService -> BillingService ->
 * OrderService} cannot even be built with constructor injection, so the back reference is a setter with {@code @Lazy}.
 * The modular app has no such edge: billing publishes {@code InvoiceIssued} and the ordering module's own subscriber moves
 * the order.
 *
 * <p>BASELINE FLAW 2 (no isolation, no compensation): while {@code billing} is armed in the lab ({@code POST /lab/fail}), this method
 * throws, the exception travels up through {@code OrderService.place} to the client, and the order stays {@code CONFIRMED}
 * with its stock reserved, because nobody undoes the earlier steps and nobody can retry later.
 */
@Service
public class BillingService {

    private final InvoiceRepository invoiceRepository;
    private final FailureSwitch failureSwitch;
    private final Clock clock;
    private OrderService orderService;

    /**
     * Creates the service (the order service is attached by {@link #setOrderService}).
     *
     * @param invoiceRepository the invoice store
     * @param failureSwitch     the lab failure switch
     * @param clock             the injected clock
     */
    public BillingService(InvoiceRepository invoiceRepository, FailureSwitch failureSwitch, Clock clock) {
        this.invoiceRepository = invoiceRepository;
        this.failureSwitch = failureSwitch;
        this.clock = clock;
    }

    /**
     * Attaches the order service: the setter and the lazy proxy are the price of the {@code OrderService <->
     * BillingService} cycle (BASELINE FLAW).
     *
     * @param orderService the order service (a lazy proxy under Spring)
     */
    @Autowired
    public void setOrderService(@Lazy OrderService orderService) {
        this.orderService = orderService;
    }

    /**
     * The tax rule: 18 percent of the subtotal, rounded half up with integer arithmetic.
     *
     * @param subtotalMinor the subtotal in minor units
     * @return the tax in minor units
     */
    public static long taxFor(long subtotalMinor) {
        return (subtotalMinor * 18 + 50) / 100;
    }

    /**
     * Issues the invoice of an order and moves the order to INVOICED.
     *
     * @param order the stored order (the same shared object the order service holds)
     * @return the new invoice
     * @throws com.senior.ordertown.baseline.config.InjectedFailureException while {@code billing} is armed
     */
    public InvoiceRecord issueInvoice(OrderRecord order) {
        failureSwitch.failIfArmed(FailureSwitch.BILLING);
        long subtotal = order.getTotalMinor();
        long tax = taxFor(subtotal);
        InvoiceRecord invoice = new InvoiceRecord(invoiceRepository.nextId(), order.getOrderId(), subtotal, tax,
                subtotal + tax, Fixture.CURRENCY, Timestamps.now(clock));
        invoiceRepository.save(invoice);
        orderService.markInvoiced(order.getOrderId()); // BASELINE FLAW: call back into the order area
        return invoice;
    }

    /** All invoices ordered by invoice id. */
    public List<InvoiceRecord> list() {
        return invoiceRepository.findAll();
    }

    /**
     * The invoice of an order.
     *
     * @param orderId the order id as given in the path
     * @return the invoice
     * @throws com.senior.ordertown.baseline.config.ApiException 404 invoice_not_found
     */
    public InvoiceRecord getByOrder(String orderId) {
        InvoiceRecord invoice = invoiceRepository.findByOrder(orderId);
        if (invoice == null) {
            throw Errors.invoiceNotFound();
        }
        return invoice;
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/service/CatalogService.java`

`````java
package com.senior.ordertown.baseline.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.senior.ordertown.baseline.config.Errors;
import com.senior.ordertown.baseline.model.ProductRecord;
import com.senior.ordertown.baseline.repository.ProductRepository;

/**
 * Service (area catalog): reads the product list and single products for the web layer.
 *
 * <p>BASELINE FLAW: it is a thin pass-through in front of {@link ProductRepository}, and {@code OrderService} does not even
 * use it: it goes to the repository directly. A service layer that is sometimes bypassed protects nothing. In the modular app
 * the {@code CatalogApi} interface is the only way in, and {@code ordering} uses it.
 */
@Service
public class CatalogService {

    private final ProductRepository productRepository;

    /**
     * Creates the service.
     *
     * @param productRepository the product store
     */
    public CatalogService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    /** All products ordered by id. */
    public List<ProductRecord> list() {
        return productRepository.findAll();
    }

    /**
     * One product.
     *
     * @param id the product id as given in the path
     * @return the product
     * @throws com.senior.ordertown.baseline.config.ApiException 404 product_not_found (also for a malformed id)
     */
    public ProductRecord get(String id) {
        ProductRecord product = productRepository.find(id);
        if (product == null) {
            throw Errors.productNotFound();
        }
        return product;
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/service/InventoryService.java`

`````java
package com.senior.ordertown.baseline.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.senior.ordertown.baseline.config.Errors;
import com.senior.ordertown.baseline.model.InventoryRecord;
import com.senior.ordertown.baseline.model.OrderLineRecord;
import com.senior.ordertown.baseline.model.OrderRecord;
import com.senior.ordertown.baseline.model.OrderStatus;
import com.senior.ordertown.baseline.repository.InventoryRepository;
import com.senior.ordertown.baseline.repository.OrderRepository;

/**
 * Service (area inventory): reads stock for the web layer and can recompute what SHOULD be reserved or shipped from the
 * orders.
 *
 * <p>BASELINE FLAW: {@code InventoryService} reads the {@link OrderRepository} (the inventory area depends on the order
 * area), while {@code OrderService} writes to the {@link InventoryRepository} (the order area depends on the inventory
 * area): a dependency cycle between two areas. The modular app breaks it: {@code ordering} may call {@code InventoryApi};
 * {@code inventory} never looks at orders and instead reacts to {@code OrderShipped} and {@code OrderCancelled} events.
 */
@Service
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final OrderRepository orderRepository;

    /**
     * Creates the service.
     *
     * @param inventoryRepository the stock store
     * @param orderRepository     the order store (BASELINE FLAW: another area's repository)
     */
    public InventoryService(InventoryRepository inventoryRepository, OrderRepository orderRepository) {
        this.inventoryRepository = inventoryRepository;
        this.orderRepository = orderRepository;
    }

    /** All stock records ordered by product id. */
    public List<InventoryRecord> listStock() {
        return inventoryRepository.findAll();
    }

    /**
     * Stock of one product.
     *
     * @param productId the product id as given in the path
     * @return the stock record
     * @throws com.senior.ordertown.baseline.config.ApiException 404 product_not_found
     */
    public InventoryRecord getStock(String productId) {
        InventoryRecord record = inventoryRepository.find(productId);
        if (record == null) {
            throw Errors.productNotFound();
        }
        return record;
    }

    /**
     * The quantity of a product in orders that are {@code CONFIRMED} or {@code INVOICED}: what {@code reserved} must equal.
     *
     * @param productId the product id
     * @return the quantity
     */
    public int reservedAccordingToOrders(String productId) {
        return sumQuantity(productId, OrderStatus.CONFIRMED, OrderStatus.INVOICED);
    }

    /**
     * The quantity of a product in orders that are {@code SHIPPED}: what has left the warehouse.
     *
     * @param productId the product id
     * @return the quantity
     */
    public int shippedAccordingToOrders(String productId) {
        return sumQuantity(productId, OrderStatus.SHIPPED, OrderStatus.SHIPPED);
    }

    private int sumQuantity(String productId, OrderStatus first, OrderStatus second) {
        int sum = 0;
        for (OrderRecord order : orderRepository.findAll()) {
            OrderStatus status = order.getStatus();
            if (status != first && status != second) {
                continue;
            }
            for (OrderLineRecord line : order.getLines()) {
                if (line.getProductId().equals(productId)) {
                    sum += line.getQuantity();
                }
            }
        }
        return sum;
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/service/OrderService.java`

`````java
package com.senior.ordertown.baseline.service;

import java.time.Clock;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.senior.ordertown.baseline.config.Errors;
import com.senior.ordertown.baseline.config.InjectedFailureException;
import com.senior.ordertown.baseline.config.Timestamps;
import com.senior.ordertown.baseline.model.OrderLineRecord;
import com.senior.ordertown.baseline.model.OrderRecord;
import com.senior.ordertown.baseline.model.OrderStatus;
import com.senior.ordertown.baseline.model.ProductRecord;
import com.senior.ordertown.baseline.repository.InventoryRepository;
import com.senior.ordertown.baseline.repository.InvoiceRepository;
import com.senior.ordertown.baseline.repository.OrderRepository;
import com.senior.ordertown.baseline.repository.ProductRepository;
import com.senior.ordertown.baseline.repository.ShipmentRepository;

/**
 * Service (area order): places, reads and cancels orders. This is the centre of the tangle.
 *
 * <p>BASELINE FLAW 1 (reach-through): {@link #place} uses the {@link ProductRepository} (catalog area), the
 * {@link InventoryRepository} (inventory area), the {@link InvoiceRepository} (billing area) and the
 * {@link ShipmentRepository} (shipment area) DIRECTLY. Five areas' data are touched by one method of the order area. In the
 * modular app {@code ordering} may call only {@code CatalogApi} and {@code InventoryApi}, and the rule-checked boundary
 * forbids everything else.
 *
 * <p>BASELINE FLAW 2 (one synchronous chain, no events, no compensation): after the order is stored {@code CONFIRMED},
 * {@link BillingService#issueInvoice} and then {@link ShipmentService#ship} run inside the request, one after the other. If
 * either throws, the earlier steps are NOT undone and nothing is retried: the client sees 500 {@code order_failed} and the
 * order stays half applied. The modular app publishes {@code OrderConfirmed} and lets isolated subscribers react, so a failing
 * subscriber leaves a recorded FAILED delivery that can be redelivered, and the client still gets 201.
 *
 * <p>BASELINE FLAW 3 (cycles): {@link BillingService} calls back into {@link #markInvoiced}; {@link ShipmentService} calls
 * back into the {@link OrderRepository}; {@link InventoryService} reads the {@link OrderRepository}.
 */
@Service
public class OrderService {

    private static final int MAX_LINES = 5;
    private static final int MIN_QUANTITY = 1;
    private static final int MAX_QUANTITY = 100;

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final InvoiceRepository invoiceRepository;
    private final ShipmentRepository shipmentRepository;
    private final BillingService billingService;
    private final ShipmentService shipmentService;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param orderRepository     the order store
     * @param productRepository   the product store (BASELINE FLAW: another area's repository)
     * @param inventoryRepository the stock store (BASELINE FLAW: another area's repository)
     * @param invoiceRepository   the invoice store (BASELINE FLAW: another area's repository)
     * @param shipmentRepository  the shipment store (BASELINE FLAW: another area's repository)
     * @param billingService      the billing step of the chain
     * @param shipmentService     the shipment step of the chain
     * @param clock               the injected clock
     */
    public OrderService(OrderRepository orderRepository, ProductRepository productRepository,
                        InventoryRepository inventoryRepository, InvoiceRepository invoiceRepository,
                        ShipmentRepository shipmentRepository, BillingService billingService,
                        ShipmentService shipmentService, Clock clock) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
        this.invoiceRepository = invoiceRepository;
        this.shipmentRepository = shipmentRepository;
        this.billingService = billingService;
        this.shipmentService = shipmentService;
        this.clock = clock;
    }

    /**
     * Places an order and runs the whole chain before returning. Check order: lines, quantities, product existence (line
     * order), stock (all or nothing).
     *
     * @param customerId a customer id that already matches the id pattern
     * @param lines      the requested lines (productId and quantity set; prices are filled in here, BASELINE FLAW: the
     *                   request objects are mutated and kept)
     * @return the stored order in the state the chain reached (normally SHIPPED)
     * @throws com.senior.ordertown.baseline.config.ApiException invalid_lines, invalid_quantity, product_not_found,
     *                                                           insufficient_stock, or 500 order_failed when the chain failed
     */
    public OrderRecord place(String customerId, List<OrderLineRecord> lines) {
        validateLines(lines);
        long total = 0;
        for (OrderLineRecord line : lines) {
            ProductRecord product = productRepository.find(line.getProductId()); // BASELINE FLAW: catalog repository
            if (product == null) {
                throw Errors.productNotFound();
            }
            line.setUnitPriceMinor(product.getPriceMinor());
            line.setLineTotalMinor(product.getPriceMinor() * line.getQuantity());
            total += line.getLineTotalMinor();
        }
        inventoryRepository.reserveAll(lines); // BASELINE FLAW: inventory repository, all or nothing
        OrderRecord order = new OrderRecord(orderRepository.nextId(), customerId, OrderStatus.CONFIRMED, lines, total,
                Timestamps.now(clock));
        orderRepository.save(order);
        try {
            if (invoiceRepository.findByOrder(order.getOrderId()) == null) { // BASELINE FLAW: billing repository
                billingService.issueInvoice(order);
            }
            if (shipmentRepository.findByOrder(order.getOrderId()) == null) { // BASELINE FLAW: shipment repository
                shipmentService.ship(order);
            }
        } catch (InjectedFailureException e) {
            // BASELINE FLAW: no compensation. The order is stored, the stock is reserved, and a later step failed.
            throw Errors.orderFailed();
        }
        return order;
    }

    /**
     * One order.
     *
     * @param orderId the order id as given in the path
     * @return the order
     * @throws com.senior.ordertown.baseline.config.ApiException 404 order_not_found (also for a malformed id)
     */
    public OrderRecord get(String orderId) {
        OrderRecord order = orderRepository.find(orderId);
        if (order == null) {
            throw Errors.orderNotFound();
        }
        return order;
    }

    /** All orders ordered by order id. */
    public List<OrderRecord> list() {
        return orderRepository.findAll();
    }

    /**
     * Cancels a CONFIRMED order and releases its stock.
     *
     * @param orderId the order id as given in the path
     * @return the cancelled order
     * @throws com.senior.ordertown.baseline.config.ApiException 404 order_not_found, 409 invalid_transition when the order
     *                                                           is not CONFIRMED
     */
    public OrderRecord cancel(String orderId) {
        OrderRecord order = get(orderId);
        synchronized (order) {
            if (order.getStatus() != OrderStatus.CONFIRMED) {
                throw Errors.invalidTransition();
            }
            inventoryRepository.release(order.getLines()); // BASELINE FLAW: inventory repository again
            order.setStatus(OrderStatus.CANCELLED);
        }
        return order;
    }

    /**
     * Moves an order from CONFIRMED to INVOICED. Called BACK by {@link BillingService} (BASELINE FLAW: the cycle).
     *
     * @param orderId the order id
     * @throws com.senior.ordertown.baseline.config.ApiException 404 order_not_found, 409 invalid_transition
     */
    public void markInvoiced(String orderId) {
        OrderRecord order = get(orderId);
        synchronized (order) {
            if (order.getStatus() != OrderStatus.CONFIRMED) {
                throw Errors.invalidTransition();
            }
            order.setStatus(OrderStatus.INVOICED);
        }
    }

    private static void validateLines(List<OrderLineRecord> lines) {
        if (lines.isEmpty() || lines.size() > MAX_LINES) {
            throw Errors.invalidLines();
        }
        Set<String> seen = new HashSet<>();
        for (OrderLineRecord line : lines) {
            if (!seen.add(line.getProductId())) {
                throw Errors.invalidLines();
            }
        }
        for (OrderLineRecord line : lines) {
            if (line.getQuantity() < MIN_QUANTITY || line.getQuantity() > MAX_QUANTITY) {
                throw Errors.invalidQuantity();
            }
        }
    }
}
`````

## `apps/baseline/src/main/java/com/senior/ordertown/baseline/service/ShipmentService.java`

`````java
package com.senior.ordertown.baseline.service;

import java.time.Clock;
import java.util.List;

import org.springframework.stereotype.Service;

import com.senior.ordertown.baseline.config.Errors;
import com.senior.ordertown.baseline.config.FailureSwitch;
import com.senior.ordertown.baseline.config.Timestamps;
import com.senior.ordertown.baseline.model.OrderRecord;
import com.senior.ordertown.baseline.model.OrderStatus;
import com.senior.ordertown.baseline.model.ShipmentRecord;
import com.senior.ordertown.baseline.repository.InventoryRepository;
import com.senior.ordertown.baseline.repository.OrderRepository;
import com.senior.ordertown.baseline.repository.ShipmentRepository;

/**
 * Service (area shipment): creates the simulated shipment and reads shipments for the web layer.
 *
 * <p>BASELINE FLAW 1 (cycle and reach-through): {@link #ship} is called by {@code OrderService.place}, and then it reaches
 * into two other areas' repositories itself: the {@link InventoryRepository} to commit the stock, and the
 * {@link OrderRepository} to set the order to {@code SHIPPED}. One method changes three areas' data. In the modular app the
 * fulfilment module only ships (behind {@code FulfilmentPort}) and publishes {@code OrderShipped}; the inventory and ordering
 * modules apply their own part.
 *
 * <p>BASELINE FLAW 2 (no isolation, no compensation): while {@code fulfilment} is armed in the lab this method throws after
 * the invoice exists. The client gets 500 {@code order_failed}; the order stays {@code INVOICED}, stock stays reserved, and
 * cancel is rejected because only a CONFIRMED order can be cancelled. The modular app leaves the same order {@code INVOICED}
 * but with a recorded FAILED delivery that the lab redelivers later.
 */
@Service
public class ShipmentService {

    private static final String CARRIER = "SIMPOST";

    private final ShipmentRepository shipmentRepository;
    private final InventoryRepository inventoryRepository;
    private final OrderRepository orderRepository;
    private final FailureSwitch failureSwitch;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param shipmentRepository  the shipment store
     * @param inventoryRepository the stock store (BASELINE FLAW: another area's repository)
     * @param orderRepository     the order store (BASELINE FLAW: another area's repository)
     * @param failureSwitch       the lab failure switch
     * @param clock               the injected clock
     */
    public ShipmentService(ShipmentRepository shipmentRepository, InventoryRepository inventoryRepository,
                           OrderRepository orderRepository, FailureSwitch failureSwitch, Clock clock) {
        this.shipmentRepository = shipmentRepository;
        this.inventoryRepository = inventoryRepository;
        this.orderRepository = orderRepository;
        this.failureSwitch = failureSwitch;
        this.clock = clock;
    }

    /**
     * Ships an order: stores the shipment, commits the stock, sets the order to SHIPPED.
     *
     * @param order the stored order (the same shared object the order service holds)
     * @return the new shipment
     * @throws com.senior.ordertown.baseline.config.InjectedFailureException while {@code fulfilment} is armed
     */
    public ShipmentRecord ship(OrderRecord order) {
        failureSwitch.failIfArmed(FailureSwitch.FULFILMENT);
        String shipmentId = shipmentRepository.nextId();
        String trackingCode = "TRK-" + shipmentId.substring("SHP-".length());
        ShipmentRecord shipment = new ShipmentRecord(shipmentId, order.getOrderId(), CARRIER, trackingCode, "SHIPPED",
                Timestamps.now(clock));
        shipmentRepository.save(shipment);
        inventoryRepository.commit(order.getLines()); // BASELINE FLAW: stock changed from the shipment area
        OrderRecord stored = orderRepository.find(order.getOrderId());
        stored.setStatus(OrderStatus.SHIPPED); // BASELINE FLAW: order state changed from the shipment area, no check
        return shipment;
    }

    /** All shipments ordered by shipment id. */
    public List<ShipmentRecord> list() {
        return shipmentRepository.findAll();
    }

    /**
     * The shipment of an order.
     *
     * @param orderId the order id as given in the path
     * @return the shipment
     * @throws com.senior.ordertown.baseline.config.ApiException 404 shipment_not_found
     */
    public ShipmentRecord getByOrder(String orderId) {
        ShipmentRecord shipment = shipmentRepository.findByOrder(orderId);
        if (shipment == null) {
            throw Errors.shipmentNotFound();
        }
        return shipment;
    }
}
`````

## `apps/baseline/src/main/resources/application.properties`

`````properties
# OrderTown (Week 07), app BASELINE (deliberately tightly coupled). GENERATED / NOT EXECUTED: no value here was verified by running the service.
# No secret exists in this file or anywhere in this application (no database, no tokens).

# ---- HTTP server ----
# Loopback only: a local lab. StartupChecks refuses any other address.
server.address=127.0.0.1
server.port=20702

spring.main.banner-mode=off
# Every error is answered in the contract body by ApiExceptionHandler; problem details and static resources stay off.
spring.mvc.problemdetails.enabled=false
spring.web.resources.add-mappings=false

# ---- Actuator: health only ----
management.endpoints.web.exposure.include=health
management.endpoint.health.show-details=never

# ---- OrderTown ----
# true exposes /lab/** behind the lab guard (Host header, X-OrderTown-Lab header). false: every /lab/** request answers 404 not_found.
ordertown.lab.enabled=false
`````

## `apps/fulfilment-service/src/main/java/com/senior/fulfilment/FulfilmentServiceApplication.java`

`````java
package com.senior.fulfilment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * OrderTown fulfilment service (Week 07), the EXTRACTED module: composition root and entry point. HTTP on 127.0.0.1:20703.
 * Role: application class, the only class in the root package. The service shares no code with the monolith (own shipment
 * rules, own strict JSON reader); the shared contract tests are what keeps the two copies honest. GENERATED / NOT EXECUTED.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class FulfilmentServiceApplication {

    /**
     * Starts the service.
     *
     * @param args command line arguments (for example {@code --fulfilment.lab.enabled=true})
     */
    public static void main(String[] args) {
        SpringApplication.run(FulfilmentServiceApplication.class, args);
    }
}
`````

## `apps/fulfilment-service/src/main/java/com/senior/fulfilment/api/ApiError.java`

`````java
package com.senior.fulfilment.api;

/**
 * API layer: one contract error, the three fields of every error body in this order: status, error code, message. The
 * message texts are free (the contract compares status and code only) but each code has its text in exactly one place,
 * {@link ApiErrors}.
 *
 * @param status  HTTP status
 * @param code    the machine-readable {@code error} field
 * @param message the human-readable text; never an exception class or a stack
 */
public record ApiError(int status, String code, String message) {

    /**
     * The JSON body.
     *
     * @return {@code {"status":..,"error":"..","message":".."}}
     */
    public String toJson() {
        return ApiJson.error(status, code, message);
    }
}
`````

## `apps/fulfilment-service/src/main/java/com/senior/fulfilment/api/ApiErrors.java`

`````java
package com.senior.fulfilment.api;

/**
 * API layer: the ONE place that holds the status, code and message text of every error the service can answer. Nothing else
 * in the service writes a code or a message literal.
 */
public final class ApiErrors {

    /** 400: malformed or ill-typed body, bad id, bad parameter. */
    public static final ApiError INVALID_REQUEST =
            new ApiError(400, "invalid_request", "the request is invalid");
    /** 415: the body is not application/json in UTF-8. */
    public static final ApiError UNSUPPORTED_MEDIA_TYPE =
            new ApiError(415, "unsupported_media_type", "the request must be application/json in UTF-8");
    /** 422: the lines of a shipment request are not acceptable. */
    public static final ApiError INVALID_LINES =
            new ApiError(422, "invalid_lines",
                    "lines must hold 1 to 5 entries with distinct productIds and quantities from 1 to 100");
    /** 409: the order already has a shipment for different lines. */
    public static final ApiError SHIPMENT_CONFLICT =
            new ApiError(409, "shipment_conflict", "a shipment for this orderId already exists with different lines");
    /** 404: no shipment for the order (also for an id that is not an order id). */
    public static final ApiError SHIPMENT_NOT_FOUND =
            new ApiError(404, "shipment_not_found", "the shipment does not exist");
    /** 503: lab mode FAIL. */
    public static final ApiError SERVICE_UNAVAILABLE =
            new ApiError(503, "service_unavailable", "the fulfilment service is not available");
    /** 404: unknown path, and every /lab path while the lab is off. */
    public static final ApiError NOT_FOUND =
            new ApiError(404, "not_found", "no such resource");
    /** 405: known path, wrong method. */
    public static final ApiError METHOD_NOT_ALLOWED =
            new ApiError(405, "method_not_allowed", "the method is not allowed for this resource");
    /** 500: anything unexpected; never reveals a cause. */
    public static final ApiError INTERNAL_ERROR =
            new ApiError(500, "internal_error", "an unexpected error occurred");
    /** 403: the Host header of a lab request is not loopback with the service port. */
    public static final ApiError FORBIDDEN_HOST =
            new ApiError(403, "forbidden_host", "the Host header must be 127.0.0.1 or localhost with the service port");
    /** 400: a lab POST without the X-OrderTown-Lab header. */
    public static final ApiError LAB_HEADER_REQUIRED =
            new ApiError(400, "lab_header_required", "lab POST requests need the header X-OrderTown-Lab: 1");

    private ApiErrors() {
    }

    /**
     * Any other framework-level client error (for example 406 or 413) keeps its status in the contract body.
     *
     * @param status the HTTP status chosen by the framework
     * @return an error with the generic code {@code request_error}
     */
    public static ApiError requestError(int status) {
        return new ApiError(status, "request_error", "the request could not be processed");
    }
}
`````

## `apps/fulfilment-service/src/main/java/com/senior/fulfilment/api/ApiException.java`

`````java
package com.senior.fulfilment.api;

/**
 * API layer: an HTTP-level failure found while handling a request, carrying the contract error to answer. Thrown by the
 * controllers and the body reader, translated by {@link ApiExceptionHandler}. It has no stack trace on purpose: it is an
 * expected outcome, not a defect.
 */
public final class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final transient ApiError error;

    /**
     * Creates the exception.
     *
     * @param error the error to answer
     */
    public ApiException(ApiError error) {
        super(error.message(), null, false, false);
        this.error = error;
    }

    /**
     * The error to answer.
     *
     * @return never null
     */
    public ApiError error() {
        return error;
    }
}
`````

## `apps/fulfilment-service/src/main/java/com/senior/fulfilment/api/ApiExceptionHandler.java`

`````java
package com.senior.fulfilment.api;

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

/**
 * API layer: turns every failure that escapes a controller into the contract error body.
 * <ul>
 *   <li>{@link ApiException}: an HTTP-level problem found by this layer, with its own status and code;</li>
 *   <li>framework problems (through {@link ResponseEntityExceptionHandler}, which also receives unmapped paths because
 *       resources are off): 404 not_found, 405 method_not_allowed, 400 invalid_request (for example a missing query
 *       parameter), 415 unsupported_media_type, any other 4xx request_error;</li>
 *   <li>everything else: 500 internal_error with a generic message; the details go to the server log only.</li>
 * </ul>
 * The body is written as a JSON string, so it does not depend on message converter selection.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /** HTTP-level failures detected by the controllers and the body reader. */
    @ExceptionHandler(ApiException.class)
    ResponseEntity<String> handleApi(ApiException e) {
        return Responses.error(e.error());
    }

    /** Last resort: no stack trace, class name or message reaches the client. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<String> handleUnexpected(Exception e) {
        LOG.error("unexpected error", e);
        return Responses.error(ApiErrors.INTERNAL_ERROR);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        int status = statusCode.value();
        ApiError error;
        if (status >= 500) {
            LOG.error("framework error {}", status, ex);
            error = ApiErrors.INTERNAL_ERROR;
        } else {
            error = switch (status) {
                case 400 -> ApiErrors.INVALID_REQUEST;
                case 404 -> ApiErrors.NOT_FOUND;
                case 405 -> ApiErrors.METHOD_NOT_ALLOWED;
                case 415 -> ApiErrors.UNSUPPORTED_MEDIA_TYPE;
                default -> ApiErrors.requestError(status);
            };
        }
        // keep protocol headers such as Allow on a 405; the body is always our JSON
        HttpHeaders copy = new HttpHeaders();
        if (headers != null) {
            copy.putAll(headers);
        }
        copy.setContentType(MediaType.APPLICATION_JSON);
        return new ResponseEntity<>(error.toJson(), copy, HttpStatusCode.valueOf(error.status()));
    }
}
`````

## `apps/fulfilment-service/src/main/java/com/senior/fulfilment/api/ApiJson.java`

`````java
package com.senior.fulfilment.api;

import java.util.LinkedHashMap;
import java.util.Map;

import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * API layer: the single strict Jackson 3 mapper of the service (immutable and thread safe) and the error body writer.
 * <ul>
 *   <li>Property order is insertion order: Jackson 3 sorts alphabetically by default, so that is switched off; the
 *       contract fixes the field order. Responses are written from {@link LinkedHashMap}s.</li>
 *   <li>Duplicate property names and trailing tokens are errors when a request body is read.</li>
 *   <li>Every timestamp-like value would be a String, so no time module is needed (the service has none).</li>
 * </ul>
 * This is the service's OWN copy of the helper; it shares no code with the monolith.
 */
public final class ApiJson {

    /** The one mapper. */
    public static final JsonMapper MAPPER = newMapper();

    private ApiJson() {
    }

    /**
     * Builds a strict mapper.
     *
     * @return a new mapper
     */
    public static JsonMapper newMapper() {
        return JsonMapper.builder()
                .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
                .build();
    }

    /**
     * Writes a value (a map, a list, a record) as compact JSON text.
     *
     * @param value the value
     * @return JSON text
     */
    public static String write(Object value) {
        return MAPPER.writeValueAsString(value);
    }

    /**
     * The contract error body: exactly {@code status}, {@code error}, {@code message}, in this order.
     *
     * @param status  HTTP status
     * @param code    error code
     * @param message text
     * @return JSON text
     */
    public static String error(int status, String code, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", status);
        body.put("error", code);
        body.put("message", message);
        return write(body);
    }
}
`````

## `apps/fulfilment-service/src/main/java/com/senior/fulfilment/api/LabController.java`

`````java
package com.senior.fulfilment.api;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.fulfilment.config.LabMode;
import com.senior.fulfilment.store.InMemoryShipmentStore;

/**
 * API layer: the lab endpoints {@code /lab/**} (reset, mode, info). The class exists only when
 * {@code fulfilment.lab.enabled=true}; the {@link LabGuardFilter} additionally answers 404 for every {@code /lab} request
 * when the flag is off and applies the Host and header guard when it is on, before any method here runs. Loopback binding
 * is enforced by {@code StartupChecks}.
 */
@RestController
@RequestMapping("/lab")
@ConditionalOnProperty(name = "fulfilment.lab.enabled", havingValue = "true")
public class LabController {

    private final InMemoryShipmentStore store;
    private final LabMode labMode;

    /**
     * Creates the controller.
     *
     * @param store   the shipment store (cleared by reset)
     * @param labMode the lab mode holder
     */
    public LabController(InMemoryShipmentStore store, LabMode labMode) {
        this.store = store;
        this.labMode = labMode;
    }

    /**
     * Clears the shipments and the sequence and returns to mode NORMAL.
     *
     * @return 200 {@code {"status":"reset"}}
     */
    @PostMapping("/reset")
    public ResponseEntity<String> reset() {
        store.reset();
        labMode.reset();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "reset");
        return Responses.json(200, ApiJson.write(body));
    }

    /**
     * Sets the sticky mode.
     *
     * @param name NORMAL, FAIL, SLOW or EVOLVED (exact spelling)
     * @return 200 {@code {"mode":"..."}}; 400 invalid_request for any other value, the mode is then unchanged
     */
    @PostMapping("/mode")
    public ResponseEntity<String> mode(@RequestParam(value = "name", required = false) String name) {
        LabMode.Mode requested = LabMode.Mode.parse(name);
        if (requested == null) {
            throw new ApiException(ApiErrors.INVALID_REQUEST);
        }
        labMode.set(requested);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("mode", requested.name());
        return Responses.json(200, ApiJson.write(body));
    }

    /**
     * Describes the running service.
     *
     * @return 200 {@code {"service":"fulfilment","mode":"...","labEnabled":true}}
     */
    @GetMapping("/info")
    public ResponseEntity<String> info() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("service", "fulfilment");
        body.put("mode", labMode.current().name());
        body.put("labEnabled", Boolean.TRUE);
        return Responses.json(200, ApiJson.write(body));
    }
}
`````

## `apps/fulfilment-service/src/main/java/com/senior/fulfilment/api/LabGuard.java`

`````java
package com.senior.fulfilment.api;

import java.util.Optional;

/**
 * API layer: the pure decision of the lab guard, with no servlet and no Spring type, so it is tested with plain JUnit. The
 * {@link LabGuardFilter} only feeds it the facts of a request.
 *
 * <p>Order of the checks (the contract): (1) lab flag off: 404 not_found for every method, BEFORE the guard, so a disabled
 * lab does not even reveal that a guard exists; (2) the Host header must be {@code 127.0.0.1:<port>} or
 * {@code localhost:<port>} with the port the request arrived on, else 403 forbidden_host (blocks DNS rebinding: a rebound
 * name carries another Host); (3) a POST must carry {@code X-OrderTown-Lab: 1}, else 400 lab_header_required (a custom header
 * forces a CORS preflight, which no endpoint answers, so a browser page cannot send a simple cross-origin POST).
 */
public final class LabGuard {

    /** Name of the header a lab POST must carry. */
    public static final String LAB_HEADER = "X-OrderTown-Lab";
    /** Value of the header a lab POST must carry. */
    public static final String LAB_HEADER_VALUE = "1";

    private LabGuard() {
    }

    /**
     * Tells whether a request path belongs to the lab.
     *
     * @param path the decoded request path, may be null
     * @return true for {@code /lab} and everything under {@code /lab/}
     */
    public static boolean isLabPath(String path) {
        return path != null && (path.equals("/lab") || path.startsWith("/lab/"));
    }

    /**
     * Judges a lab request.
     *
     * @param labEnabled the value of {@code fulfilment.lab.enabled}
     * @param method     the HTTP method
     * @param hostHeader the Host header, may be null
     * @param labHeader  the value of the {@code X-OrderTown-Lab} header, may be null
     * @param localPort  the port the request arrived on
     * @return empty when the request may proceed, otherwise the error to answer
     */
    public static Optional<ApiError> check(boolean labEnabled, String method, String hostHeader, String labHeader,
                                           int localPort) {
        if (!labEnabled) {
            return Optional.of(ApiErrors.NOT_FOUND);
        }
        if (!hostAllowed(hostHeader, localPort)) {
            return Optional.of(ApiErrors.FORBIDDEN_HOST);
        }
        if ("POST".equals(method) && !LAB_HEADER_VALUE.equals(labHeader)) {
            return Optional.of(ApiErrors.LAB_HEADER_REQUIRED);
        }
        return Optional.empty();
    }

    private static boolean hostAllowed(String hostHeader, int localPort) {
        if (hostHeader == null) {
            return false;
        }
        return hostHeader.equalsIgnoreCase("127.0.0.1:" + localPort)
                || hostHeader.equalsIgnoreCase("localhost:" + localPort);
    }
}
`````

## `apps/fulfilment-service/src/main/java/com/senior/fulfilment/api/LabGuardFilter.java`

`````java
package com.senior.fulfilment.api;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.senior.fulfilment.config.FulfilmentProperties;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * API layer: servlet filter in front of every {@code /lab/**} request. It applies {@link LabGuard} (flag, Host header, lab
 * header) and answers a refusal itself, so the guard runs before any controller, parameter binding or exception handler and
 * also covers paths that no controller maps. The request path is taken from the servlet path (decoded and normalised by the
 * container), never from the raw URI, so an encoded spelling such as {@code /%6Cab/reset} cannot slip past the prefix test
 * while still being routed to the lab controller.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class LabGuardFilter extends OncePerRequestFilter {

    private final FulfilmentProperties props;

    /**
     * Creates the filter.
     *
     * @param props the bound properties (the lab flag)
     */
    public LabGuardFilter(FulfilmentProperties props) {
        this.props = props;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !LabGuard.isLabPath(pathOf(request));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Optional<ApiError> refusal = LabGuard.check(props.labEnabled(), request.getMethod(), request.getHeader("Host"),
                request.getHeader(LabGuard.LAB_HEADER), request.getLocalPort());
        if (refusal.isPresent()) {
            write(response, refusal.get());
            return;
        }
        chain.doFilter(request, response);
    }

    private static String pathOf(HttpServletRequest request) {
        String servletPath = request.getServletPath();
        String pathInfo = request.getPathInfo();
        return pathInfo == null ? servletPath : servletPath + pathInfo;
    }

    private static void write(HttpServletResponse response, ApiError error) throws IOException {
        byte[] body = error.toJson().getBytes(StandardCharsets.UTF_8);
        response.setStatus(error.status());
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setContentLength(body.length);
        response.getOutputStream().write(body);
        response.getOutputStream().flush();
    }
}
`````

## `apps/fulfilment-service/src/main/java/com/senior/fulfilment/api/Responses.java`

`````java
package com.senior.fulfilment.api;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/**
 * API layer: builds {@code ResponseEntity<String>} answers from prepared JSON text, so the status and the field order do not
 * depend on message converter selection.
 */
public final class Responses {

    private Responses() {
    }

    /**
     * A JSON answer.
     *
     * @param status HTTP status
     * @param body   JSON text
     * @return the response
     */
    public static ResponseEntity<String> json(int status, String body) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(body);
    }

    /**
     * The contract error answer.
     *
     * @param error the error
     * @return the response
     */
    public static ResponseEntity<String> error(ApiError error) {
        return json(error.status(), error.toJson());
    }
}
`````

## `apps/fulfilment-service/src/main/java/com/senior/fulfilment/api/ShipmentController.java`

`````java
package com.senior.fulfilment.api;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.fulfilment.config.FulfilmentProperties;
import com.senior.fulfilment.config.LabMode;
import com.senior.fulfilment.domain.Shipment;
import com.senior.fulfilment.domain.ShipmentRules;
import com.senior.fulfilment.store.InMemoryShipmentStore;

import jakarta.servlet.http.HttpServletRequest;

/**
 * API layer: controller of {@code /api/v1/shipments}. Thin: it applies the lab mode, checks the HTTP shape (media type,
 * strict JSON), asks {@link ShipmentRules} to validate, asks the store to decide and create atomically, and writes the answer
 * as text so the field order and the status are under its control.
 *
 * <p>Check order (the contract): lab mode (FAIL 503, SLOW delay), media type 415, JSON shape 400 invalid_request, id formats
 * 400 invalid_request, lines 422 invalid_lines, then the idempotency decision: 201 created, 200 replay with
 * {@code Idempotent-Replay: true}, 409 shipment_conflict. The lab mode applies to the two mapped routes below; a request
 * the framework rejects before dispatch (405 for another method on the collection path) is not affected.
 */
@RestController
@RequestMapping("/api/v1")
public class ShipmentController {

    /** Replay marker header. */
    static final String REPLAY_HEADER = "Idempotent-Replay";
    /** Value of the extra field in lab mode EVOLVED. */
    static final int ESTIMATED_DELIVERY_DAYS = 2;

    private final InMemoryShipmentStore store;
    private final LabMode labMode;
    private final FulfilmentProperties props;

    /**
     * Creates the controller.
     *
     * @param store   the shipment store
     * @param labMode the current lab mode holder
     * @param props   the bound properties (SLOW delay)
     */
    public ShipmentController(InMemoryShipmentStore store, LabMode labMode, FulfilmentProperties props) {
        this.store = store;
        this.labMode = labMode;
        this.props = props;
    }

    /**
     * Creates a shipment, or replays the one that exists for the same order and lines.
     *
     * @param request the servlet request (the body is read here, strictly)
     * @return 201 with the shipment, or 200 with {@code Idempotent-Replay: true} for a replay
     * @throws IOException when the body cannot be read
     */
    @PostMapping("/shipments")
    public ResponseEntity<String> create(HttpServletRequest request) throws IOException {
        LabMode.Mode mode = applyLabMode();
        StrictBodyReader.requireJsonContentType(request.getContentType());
        StrictBodyReader.ShipmentBody body = StrictBodyReader.parseShipment(ApiJson.MAPPER,
                StrictBodyReader.readLimited(request.getInputStream()));
        ShipmentRules.Verdict verdict = ShipmentRules.validate(body.orderId(), body.lines());
        if (verdict == ShipmentRules.Verdict.INVALID_REQUEST) {
            throw new ApiException(ApiErrors.INVALID_REQUEST);
        }
        if (verdict == ShipmentRules.Verdict.INVALID_LINES) {
            throw new ApiException(ApiErrors.INVALID_LINES);
        }
        InMemoryShipmentStore.Outcome outcome = store.createOrReplay(body.orderId(), body.lines());
        String json = toJson(outcome.shipment(), mode == LabMode.Mode.EVOLVED);
        return switch (outcome.decision()) {
            case CREATE -> Responses.json(201, json);
            case REPLAY -> ResponseEntity.status(200).contentType(MediaType.APPLICATION_JSON)
                    .header(REPLAY_HEADER, "true").body(json);
            case CONFLICT -> throw new ApiException(ApiErrors.SHIPMENT_CONFLICT);
        };
    }

    /**
     * The shipment of an order.
     *
     * @param orderId the order id
     * @return 200 with the shipment, or 404 shipment_not_found (also for an id that is not an order id)
     */
    @GetMapping("/shipments/{orderId}")
    public ResponseEntity<String> get(@PathVariable("orderId") String orderId) {
        LabMode.Mode mode = applyLabMode();
        Optional<Shipment> found = ShipmentRules.isOrderId(orderId) ? store.find(orderId) : Optional.empty();
        Shipment shipment = found.orElseThrow(() -> new ApiException(ApiErrors.SHIPMENT_NOT_FOUND));
        return Responses.json(200, toJson(shipment, mode == LabMode.Mode.EVOLVED));
    }

    /**
     * Applies the sticky lab mode before anything else.
     *
     * @return the mode that was read once for this request
     */
    private LabMode.Mode applyLabMode() {
        LabMode.Mode mode = labMode.current();
        if (mode == LabMode.Mode.FAIL) {
            throw new ApiException(ApiErrors.SERVICE_UNAVAILABLE);
        }
        if (mode == LabMode.Mode.SLOW) {
            try {
                Thread.sleep(props.slowMs());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        return mode;
    }

    /**
     * Writes a shipment object. Field order is fixed: shipmentId, orderId, carrier, trackingCode, status, and in mode EVOLVED
     * the extra field estimatedDeliveryDays after status (an addition: old readers keep working).
     */
    private static String toJson(Shipment shipment, boolean evolved) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("shipmentId", shipment.shipmentId());
        body.put("orderId", shipment.orderId());
        body.put("carrier", shipment.carrier());
        body.put("trackingCode", shipment.trackingCode());
        body.put("status", shipment.status());
        if (evolved) {
            body.put("estimatedDeliveryDays", ESTIMATED_DELIVERY_DAYS);
        }
        return ApiJson.write(body);
    }
}
`````

## `apps/fulfilment-service/src/main/java/com/senior/fulfilment/api/StrictBodyReader.java`

`````java
package com.senior.fulfilment.api;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.senior.fulfilment.domain.Shipment;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * API layer: reads and judges the SHAPE of a shipment request, with no servlet and no Spring type, so every rule can be
 * tested with plain JUnit. The body is read and parsed here, not by Spring's message converter, so the strictness does not
 * depend on a framework default. This is the service's OWN copy of the strict reader (no code shared with the monolith).
 *
 * <p>Shape means: media type JSON in UTF-8; valid UTF-8; syntactically valid JSON without duplicate names or trailing
 * tokens; an object with exactly the properties {@code orderId} and {@code lines}; {@code orderId} a string; {@code lines}
 * an array of objects with exactly {@code productId} (a string) and {@code quantity} (an INTEGRAL number that fits an int:
 * a fraction, an exponent, a string or a huge value is rejected). The VALUES (id formats, line count, quantity range) are
 * the domain's business ({@code ShipmentRules}). Parser messages are never returned (they may quote the body).
 */
public final class StrictBodyReader {

    /** Largest accepted body; a shipment request is under 1 KB. */
    public static final int MAX_BODY_BYTES = 16 * 1024;

    private static final Set<String> BODY_FIELDS = Set.of("orderId", "lines");
    private static final Set<String> LINE_FIELDS = Set.of("productId", "quantity");

    private StrictBodyReader() {
    }

    /**
     * The shape-checked content of a shipment request.
     *
     * @param orderId the order id as sent
     * @param lines   the lines as sent, in order
     */
    public record ShipmentBody(String orderId, List<Shipment.Line> lines) {
    }

    /**
     * Requires {@code application/json}; a charset parameter is allowed only if it is UTF-8.
     *
     * @param contentType the raw Content-Type header, may be null
     * @throws ApiException 415 unsupported_media_type
     */
    public static void requireJsonContentType(String contentType) {
        if (contentType == null) {
            throw new ApiException(ApiErrors.UNSUPPORTED_MEDIA_TYPE);
        }
        String[] parts = contentType.split(";", -1);
        if (!"application/json".equalsIgnoreCase(parts[0].strip())) {
            throw new ApiException(ApiErrors.UNSUPPORTED_MEDIA_TYPE);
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
                    throw new ApiException(ApiErrors.UNSUPPORTED_MEDIA_TYPE);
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
            throw new ApiException(ApiErrors.INVALID_REQUEST);
        }
        return bytes;
    }

    /**
     * Parses and shape-checks a shipment request body.
     *
     * @param mapper the strict mapper ({@link ApiJson#newMapper()})
     * @param bytes  the raw body
     * @return the order id and the lines
     * @throws ApiException 400 invalid_request for every shape violation
     */
    public static ShipmentBody parseShipment(JsonMapper mapper, byte[] bytes) {
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException e) {
            throw invalid();
        }
        if (text.isBlank()) {
            throw invalid(); // an empty body
        }
        JsonNode root;
        try {
            root = mapper.readTree(text);
        } catch (JacksonException e) {
            throw invalid();
        }
        if (root == null || !root.isObject()) {
            throw invalid();
        }
        requireOnly(root, BODY_FIELDS);
        String orderId = requiredString(root, "orderId");
        JsonNode linesNode = root.get("lines");
        if (linesNode == null || !linesNode.isArray()) {
            throw invalid();
        }
        List<Shipment.Line> lines = new ArrayList<>();
        for (int i = 0; i < linesNode.size(); i++) {
            JsonNode lineNode = linesNode.get(i);
            if (lineNode == null || !lineNode.isObject()) {
                throw invalid();
            }
            requireOnly(lineNode, LINE_FIELDS);
            lines.add(new Shipment.Line(requiredString(lineNode, "productId"), requiredInt(lineNode, "quantity")));
        }
        return new ShipmentBody(orderId, lines);
    }

    private static void requireOnly(JsonNode object, Set<String> allowed) {
        for (String name : object.propertyNames()) {
            if (!allowed.contains(name)) {
                throw invalid(); // an unknown property
            }
        }
    }

    private static String requiredString(JsonNode object, String field) {
        JsonNode node = object.get(field);
        if (node == null || !node.isString()) {
            throw invalid();
        }
        return node.stringValue();
    }

    private static int requiredInt(JsonNode object, String field) {
        JsonNode node = object.get(field);
        if (node == null || !node.isIntegralNumber() || !node.canConvertToInt()) {
            throw invalid();
        }
        return node.intValue();
    }

    private static ApiException invalid() {
        return new ApiException(ApiErrors.INVALID_REQUEST);
    }
}
`````

## `apps/fulfilment-service/src/main/java/com/senior/fulfilment/config/FulfilmentProperties.java`

`````java
package com.senior.fulfilment.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration: typed view of the {@code fulfilment.*} properties. Defaults live in {@code application.properties}; the
 * nested record only describes the shape. Range rules are enforced by {@link StartupChecks}. Registered by
 * {@code @ConfigurationPropertiesScan} on the application class.
 *
 * @param lab the lab block ({@code fulfilment.lab.*})
 */
@ConfigurationProperties("fulfilment")
public record FulfilmentProperties(Lab lab) {

    /** Fallback of {@link #slowMs()} when the property block is absent (the properties file always sets it). */
    public static final int DEFAULT_SLOW_MS = 4000;

    /**
     * Lab settings.
     *
     * @param enabled true exposes {@code /lab/**} (loopback Host and the {@code X-OrderTown-Lab} header required)
     * @param slowMs  delay of the lab mode SLOW in milliseconds ({@code fulfilment.lab.slow-ms})
     */
    public record Lab(boolean enabled, int slowMs) {
    }

    /**
     * Tells whether the lab endpoints are on.
     *
     * @return false when the lab block is absent
     */
    public boolean labEnabled() {
        return lab != null && lab.enabled();
    }

    /**
     * The delay of the SLOW mode.
     *
     * @return milliseconds
     */
    public int slowMs() {
        return lab == null ? DEFAULT_SLOW_MS : lab.slowMs();
    }
}
`````

## `apps/fulfilment-service/src/main/java/com/senior/fulfilment/config/LabMode.java`

`````java
package com.senior.fulfilment.config;

import org.springframework.stereotype.Component;

/**
 * Configuration: the holder of the current lab mode, shared by the lab controller (writer) and the shipment controller
 * (reader). The mode is sticky: it stays until it is set again or reset. The field is volatile, so a change made by one
 * request thread is seen by the next request on any thread. It only ever changes through {@code /lab/**}, so with the lab
 * flag off it stays {@link Mode#NORMAL}.
 */
@Component
public class LabMode {

    /** The behaviours the lab can switch between. */
    public enum Mode {
        /** Answer as specified. */
        NORMAL,
        /** Answer every shipment request 503 service_unavailable. */
        FAIL,
        /** Delay every shipment answer by {@code fulfilment.lab.slow-ms}, then answer normally. */
        SLOW,
        /** Answer normally and add {@code "estimatedDeliveryDays":2} to every shipment object (contract evolution). */
        EVOLVED;

        /**
         * Parses a mode name; exact upper-case spelling only.
         *
         * @param name text from the query string, may be null
         * @return the mode, or null when the name is not one of the four
         */
        public static Mode parse(String name) {
            for (Mode mode : values()) {
                if (mode.name().equals(name)) {
                    return mode;
                }
            }
            return null;
        }
    }

    private volatile Mode current = Mode.NORMAL;

    /**
     * The current mode.
     *
     * @return never null
     */
    public Mode current() {
        return current;
    }

    /**
     * Sets the mode.
     *
     * @param mode the new mode, not null
     */
    public void set(Mode mode) {
        this.current = java.util.Objects.requireNonNull(mode, "mode");
    }

    /** Back to {@link Mode#NORMAL}. */
    public void reset() {
        this.current = Mode.NORMAL;
    }
}
`````

## `apps/fulfilment-service/src/main/java/com/senior/fulfilment/config/StartupChecks.java`

`````java
package com.senior.fulfilment.config;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Configuration: refuses to start with an unsafe or inconsistent setting. Messages name the PROPERTY, never its value.
 * <ul>
 *   <li>{@code server.address} must be exactly {@code 127.0.0.1}: a local lab, the unauthenticated service is never meant
 *       for a network (a missing address would bind every interface and is refused too);</li>
 *   <li>{@code fulfilment.lab.slow-ms} must be within 100..30000: a smaller value is not a measurable delay, a larger one
 *       would park request threads for minutes.</li>
 * </ul>
 * The rules are the static {@link #check} method, which needs no Spring and is tested with plain JUnit. The refusal is an
 * {@link IllegalStateException}; Spring Boot then exits non-zero.
 */
@Component
public class StartupChecks implements InitializingBean {

    /** The only accepted bind address. */
    public static final String REQUIRED_ADDRESS = "127.0.0.1";
    /** Smallest accepted SLOW delay in milliseconds. */
    public static final int MIN_SLOW_MS = 100;
    /** Largest accepted SLOW delay in milliseconds. */
    public static final int MAX_SLOW_MS = 30_000;

    private final FulfilmentProperties props;
    private final Environment environment;

    /**
     * Creates the check.
     *
     * @param props       the bound {@code fulfilment.*} properties
     * @param environment used to read {@code server.address}
     */
    public StartupChecks(FulfilmentProperties props, Environment environment) {
        this.props = props;
        this.environment = environment;
    }

    @Override
    public void afterPropertiesSet() {
        check(environment.getProperty("server.address"), props.slowMs());
    }

    /**
     * Runs every rule; the first violation throws.
     *
     * @param serverAddress the value of {@code server.address}, may be null
     * @param slowMs        the value of {@code fulfilment.lab.slow-ms}
     * @throws IllegalStateException with a message that names the property and never a value
     */
    public static void check(String serverAddress, int slowMs) {
        if (serverAddress == null || !REQUIRED_ADDRESS.equals(serverAddress.strip())) {
            throw new IllegalStateException("server.address must be 127.0.0.1: the fulfilment service is a local lab");
        }
        if (slowMs < MIN_SLOW_MS || slowMs > MAX_SLOW_MS) {
            throw new IllegalStateException("fulfilment.lab.slow-ms must be between " + MIN_SLOW_MS + " and " + MAX_SLOW_MS);
        }
    }
}
`````

## `apps/fulfilment-service/src/main/java/com/senior/fulfilment/domain/Shipment.java`

`````java
package com.senior.fulfilment.domain;

import java.util.List;
import java.util.Objects;

/**
 * Domain entity: one created shipment. Framework-free and immutable. The lines are kept only so that a repeated request for
 * the same order can be recognised as a replay or as a conflict (see {@link ShipmentRules#decide}); they are not part of the
 * HTTP answer.
 *
 * @param shipmentId   {@code SHP-} plus six digits
 * @param orderId      the order this shipment belongs to ({@code ORD-} plus six digits)
 * @param carrier      always {@link ShipmentRules#CARRIER}
 * @param trackingCode {@code TRK-} plus the six digits of the shipment id
 * @param status       always {@link ShipmentRules#STATUS}
 * @param lines        the shipped lines as requested (defensively copied)
 */
public record Shipment(String shipmentId, String orderId, String carrier, String trackingCode, String status,
                       List<Line> lines) {

    /** Validates presence and copies the line list so the record is deeply immutable. */
    public Shipment {
        Objects.requireNonNull(shipmentId, "shipmentId");
        Objects.requireNonNull(orderId, "orderId");
        Objects.requireNonNull(carrier, "carrier");
        Objects.requireNonNull(trackingCode, "trackingCode");
        Objects.requireNonNull(status, "status");
        lines = List.copyOf(lines);
    }

    /**
     * One requested line.
     *
     * @param productId the product id as sent
     * @param quantity  the quantity as sent (the rules decide whether it is in range)
     */
    public record Line(String productId, int quantity) {

        /** Requires a product id. */
        public Line {
            Objects.requireNonNull(productId, "productId");
        }
    }
}
`````

## `apps/fulfilment-service/src/main/java/com/senior/fulfilment/domain/ShipmentRules.java`

`````java
package com.senior.fulfilment.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Domain rules of the service, pure static functions with no framework type: request validation, the id and tracking code
 * formats, and the idempotency decision. This is the service's OWN copy of the shipment logic (ADR-010): the monolith has a
 * similar one in its fulfilment module, and nothing is shared between them; the shared contract tests catch drift.
 *
 * <p>Check order of {@link #validate}: the shape of the ids first ({@link Verdict#INVALID_REQUEST}), then the content of the
 * lines ({@link Verdict#INVALID_LINES}). Why one code for a bad quantity: the service contract has exactly one 422, and a
 * quantity outside 1..100 is a defect of the lines.
 */
public final class ShipmentRules {

    /** The only carrier of the lab. */
    public static final String CARRIER = "SIMPOST";
    /** The only status: a shipment is created already shipped. */
    public static final String STATUS = "SHIPPED";
    /** Most lines in one request. */
    public static final int MAX_LINES = 5;
    /** Smallest quantity of a line. */
    public static final int MIN_QUANTITY = 1;
    /** Largest quantity of a line. */
    public static final int MAX_QUANTITY = 100;
    /** Largest shipment sequence number (six digits). */
    public static final long MAX_SEQUENCE = 999_999L;

    private static final Pattern ORDER_ID = Pattern.compile("^ORD-[0-9]{6}$");
    private static final Pattern PRODUCT_ID = Pattern.compile("^[A-Za-z0-9-]{1,32}$");
    private static final Pattern SHIPMENT_ID = Pattern.compile("^SHP-[0-9]{6}$");
    private static final Comparator<Shipment.Line> LINE_ORDER =
            Comparator.comparing(Shipment.Line::productId).thenComparingInt(Shipment.Line::quantity);

    private ShipmentRules() {
    }

    /** Result of {@link #validate}. */
    public enum Verdict {
        /** The request may be processed. */
        OK,
        /** An id does not match its format: HTTP 400 invalid_request. */
        INVALID_REQUEST,
        /** The lines are not acceptable: HTTP 422 invalid_lines. */
        INVALID_LINES
    }

    /** What to do with a request for an order, given what the store already holds. */
    public enum Decision {
        /** No shipment exists for the order: create one (HTTP 201). */
        CREATE,
        /** A shipment exists for the same lines: answer it again (HTTP 200, Idempotent-Replay). */
        REPLAY,
        /** A shipment exists for different lines (HTTP 409 shipment_conflict). */
        CONFLICT
    }

    /**
     * Tells whether the text is an order id ({@code ORD-} plus six digits).
     *
     * @param value any text, may be null
     * @return true for a well-formed order id
     */
    public static boolean isOrderId(String value) {
        return value != null && ORDER_ID.matcher(value).matches();
    }

    /**
     * Tells whether the text is a product id (1 to 32 letters, digits or dashes).
     *
     * @param value any text, may be null
     * @return true for a well-formed product id
     */
    public static boolean isProductId(String value) {
        return value != null && PRODUCT_ID.matcher(value).matches();
    }

    /**
     * Judges a request whose JSON shape is already known to be right.
     *
     * @param orderId the order id as sent
     * @param lines   the lines as sent
     * @return OK, INVALID_REQUEST (a malformed id, or a missing order id or line list) or INVALID_LINES (no line, more than
     *         five, a repeated product, a quantity outside 1..100)
     */
    public static Verdict validate(String orderId, List<Shipment.Line> lines) {
        if (!isOrderId(orderId) || lines == null) {
            return Verdict.INVALID_REQUEST;
        }
        for (Shipment.Line line : lines) {
            if (!isProductId(line.productId())) {
                return Verdict.INVALID_REQUEST;
            }
        }
        if (lines.isEmpty() || lines.size() > MAX_LINES) {
            return Verdict.INVALID_LINES;
        }
        List<String> seen = new ArrayList<>();
        for (Shipment.Line line : lines) {
            if (line.quantity() < MIN_QUANTITY || line.quantity() > MAX_QUANTITY || seen.contains(line.productId())) {
                return Verdict.INVALID_LINES;
            }
            seen.add(line.productId());
        }
        return Verdict.OK;
    }

    /**
     * Formats a shipment id.
     *
     * @param sequence 1 to {@link #MAX_SEQUENCE}
     * @return {@code SHP-} plus six digits
     * @throws IllegalArgumentException when the sequence is outside the range
     */
    public static String shipmentId(long sequence) {
        if (sequence < 1 || sequence > MAX_SEQUENCE) {
            throw new IllegalArgumentException("shipment sequence out of range");
        }
        return String.format(Locale.ROOT, "SHP-%06d", sequence);
    }

    /**
     * Derives the tracking code of a shipment.
     *
     * @param shipmentId a well-formed shipment id
     * @return {@code TRK-} plus the six digits of the shipment id
     * @throws IllegalArgumentException when the id is not a shipment id
     */
    public static String trackingCode(String shipmentId) {
        if (shipmentId == null || !SHIPMENT_ID.matcher(shipmentId).matches()) {
            throw new IllegalArgumentException("not a shipment id");
        }
        return "TRK-" + shipmentId.substring(4);
    }

    /**
     * Builds the shipment for a new order.
     *
     * @param sequence the next sequence number
     * @param orderId  a validated order id
     * @param lines    the validated lines
     * @return the shipment, status {@code SHIPPED}, carrier {@code SIMPOST}
     */
    public static Shipment newShipment(long sequence, String orderId, List<Shipment.Line> lines) {
        String id = shipmentId(sequence);
        return new Shipment(id, orderId, CARRIER, trackingCode(id), STATUS, lines);
    }

    /**
     * The idempotency decision.
     *
     * @param existing  the shipment already stored for the order, or null
     * @param requested the lines of the new request
     * @return CREATE without a shipment, REPLAY when the lines are the same, otherwise CONFLICT
     */
    public static Decision decide(Shipment existing, List<Shipment.Line> requested) {
        if (existing == null) {
            return Decision.CREATE;
        }
        return sameLines(existing.lines(), requested) ? Decision.REPLAY : Decision.CONFLICT;
    }

    /**
     * Compares two line lists as multisets: the order of the lines does not matter, the products and quantities do.
     *
     * @param a first list
     * @param b second list
     * @return true when both hold exactly the same lines
     */
    public static boolean sameLines(List<Shipment.Line> a, List<Shipment.Line> b) {
        List<Shipment.Line> left = new ArrayList<>(a);
        List<Shipment.Line> right = new ArrayList<>(b);
        left.sort(LINE_ORDER);
        right.sort(LINE_ORDER);
        return left.equals(right);
    }
}
`````

## `apps/fulfilment-service/src/main/java/com/senior/fulfilment/store/InMemoryShipmentStore.java`

`````java
package com.senior.fulfilment.store;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.senior.fulfilment.domain.Shipment;
import com.senior.fulfilment.domain.ShipmentRules;

/**
 * Store: the in-memory, thread-safe home of the shipments, keyed by order id. State is private to this class and volatile
 * (a restart or a lab reset empties it).
 *
 * <p>The idempotency decision (create, replay, conflict) and the creation happen under ONE lock in
 * {@link #createOrReplay}. Why: two concurrent requests for the same order must not both see "no shipment yet"; exactly one
 * creates, the others replay or conflict. A conflict or a replay never consumes a sequence number.
 */
@Component
public class InMemoryShipmentStore {

    /**
     * Result of {@link #createOrReplay}.
     *
     * @param decision CREATE (the shipment is new), REPLAY (the stored one, same lines) or CONFLICT (the stored one, other lines)
     * @param shipment the shipment created, or the one already stored
     */
    public record Outcome(ShipmentRules.Decision decision, Shipment shipment) {
    }

    private final Object lock = new Object();
    private final Map<String, Shipment> byOrder = new LinkedHashMap<>();
    private long sequence;

    /**
     * Decides and, when the order is new, creates the shipment, atomically.
     *
     * @param orderId a validated order id
     * @param lines   the validated lines
     * @return what happened and the shipment concerned
     * @throws IllegalStateException when the six-digit sequence is exhausted (answered as 500 by the web layer)
     */
    public Outcome createOrReplay(String orderId, List<Shipment.Line> lines) {
        synchronized (lock) {
            Shipment existing = byOrder.get(orderId);
            ShipmentRules.Decision decision = ShipmentRules.decide(existing, lines);
            if (decision != ShipmentRules.Decision.CREATE) {
                return new Outcome(decision, existing);
            }
            Shipment created = ShipmentRules.newShipment(sequence + 1, orderId, lines);
            sequence++;
            byOrder.put(orderId, created);
            return new Outcome(ShipmentRules.Decision.CREATE, created);
        }
    }

    /**
     * Looks a shipment up by its order.
     *
     * @param orderId the order id
     * @return the shipment, or empty
     */
    public Optional<Shipment> find(String orderId) {
        synchronized (lock) {
            return Optional.ofNullable(byOrder.get(orderId));
        }
    }

    /**
     * Number of shipments held.
     *
     * @return the count
     */
    public int count() {
        synchronized (lock) {
            return byOrder.size();
        }
    }

    /** Deletes every shipment and restarts the sequence (lab reset). */
    public void reset() {
        synchronized (lock) {
            byOrder.clear();
            sequence = 0;
        }
    }
}
`````

## `apps/fulfilment-service/src/main/resources/application.properties`

`````properties
# OrderTown (Week 07), fulfilment service (the extracted module). GENERATED / NOT EXECUTED: no value here was verified by running the service.
# No secret exists in this file (this week has no database and no tokens).

# ---- HTTP server ----
# Loopback only: a local lab. StartupChecks refuse any other address.
server.address=127.0.0.1
server.port=20703

spring.main.banner-mode=off
# Every error is answered in the contract body; Boot's problem details and static resources stay off.
spring.mvc.problemdetails.enabled=false
spring.web.resources.add-mappings=false

# ---- Actuator: health only, no details ----
management.endpoints.web.exposure.include=health
management.endpoint.health.show-details=never

# ---- Fulfilment service ----
# true exposes /lab/** (loopback Host header and X-OrderTown-Lab header required). false: every /lab/** request answers 404 not_found.
fulfilment.lab.enabled=false
# Delay of the lab mode SLOW in milliseconds; StartupChecks accept 100..30000.
fulfilment.lab.slow-ms=4000
`````

## `apps/modular/src/main/java/com/senior/ordertown/OrderTownApplication.java`

`````java
package com.senior.ordertown;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * OrderTown, the MODULAR MONOLITH (Week 07). Role: application entry point, the only class in the root package
 * (module rule of the brief, section 4.1).
 *
 * <p>The component scan covers the whole {@code com.senior.ordertown} tree: the five modules (catalog, inventory, ordering,
 * billing, fulfilment), the shared kernel and the composition root ({@code platform}). Nothing is wired by hand here: every
 * module contributes its own {@code @Component} classes and the platform collects what it needs through the shared-kernel
 * ports ({@code EventSubscriber}, {@code Resettable}). HTTP listens on 127.0.0.1:20701. GENERATED / NOT EXECUTED.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class OrderTownApplication {

    /**
     * Starts the application.
     *
     * @param args command line arguments (for example {@code --ordertown.lab.enabled=true})
     */
    public static void main(String[] args) {
        SpringApplication.run(OrderTownApplication.class, args);
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/billing/BillingApi.java`

`````java
package com.senior.ordertown.billing;

import java.util.List;
import java.util.Optional;

/**
 * Module API of {@code billing}: the queries other code (the platform's lab and consistency report, and the module's own
 * controller) may ask. There is deliberately no command here: invoices are created only as the reaction to the
 * {@code OrderConfirmed} domain event, never by a direct call from another module.
 */
public interface BillingApi {

    /**
     * Finds the invoice of one order.
     *
     * @param orderId the order id
     * @return the invoice, or empty when none was issued
     */
    Optional<InvoiceView> findByOrder(String orderId);

    /**
     * All invoices ordered by invoice id.
     *
     * @return an immutable snapshot
     */
    List<InvoiceView> list();

    /**
     * How many deliveries billing ignored: a repeated event id, an order that already has an invoice, or a cancelled order.
     *
     * @return the counter since the last reset
     */
    long duplicateEventsIgnored();
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/billing/InvoiceView.java`

`````java
package com.senior.ordertown.billing;

/**
 * Module API of {@code billing}: the read-only view of one simulated invoice. All money is in minor units (never
 * {@code double}); {@code issuedAt} is a UTC ISO-8601 string with seconds, for example {@code 2026-01-15T10:00:00Z}.
 *
 * <p>Component order is the JSON field order of the contract: invoiceId, orderId, subtotalMinor, taxMinor, totalMinor,
 * currency, issuedAt.
 *
 * @param invoiceId     {@code INV-} plus six digits
 * @param orderId       the order this invoice belongs to (an order has at most one invoice)
 * @param subtotalMinor sum of the order line totals
 * @param taxMinor      18 percent of the subtotal, rounded half up with integer arithmetic
 * @param totalMinor    subtotal plus tax
 * @param currency      always {@code INR}
 * @param issuedAt      the instant of issue, truncated to seconds
 */
public record InvoiceView(
        String invoiceId,
        String orderId,
        long subtotalMinor,
        long taxMinor,
        long totalMinor,
        String currency,
        String issuedAt) {
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/billing/internal/BillingSubscriber.java`

`````java
package com.senior.ordertown.billing.internal;

import org.springframework.stereotype.Component;

import com.senior.ordertown.shared.EventEnvelope;
import com.senior.ordertown.shared.EventPublisher;
import com.senior.ordertown.shared.EventSubscriber;
import com.senior.ordertown.shared.InvoiceIssued;
import com.senior.ordertown.shared.OrderCancelled;
import com.senior.ordertown.shared.OrderConfirmed;

/**
 * Module internal (billing): the event subscriber, the ONLY way anything reaches this module. It receives every envelope
 * from the bus and handles two types: {@code OrderConfirmed} (issue the invoice, then publish {@code InvoiceIssued}) and
 * {@code OrderCancelled} (remember the order). It depends on the shared kernel's {@link EventPublisher} port, never on
 * the platform's bus class or on another module.
 */
@Component
public class BillingSubscriber implements EventSubscriber {

    /** The subscriber name used by the bus (delivery order, the event log and the lab failure switch). */
    public static final String NAME = "billing";

    private final InvoiceService service;
    private final EventPublisher publisher;

    /**
     * Creates the subscriber.
     *
     * @param service   the billing rule
     * @param publisher the shared-kernel publisher port
     */
    public BillingSubscriber(InvoiceService service, EventPublisher publisher) {
        this.service = service;
        this.publisher = publisher;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void on(EventEnvelope envelope) {
        switch (envelope.payload()) {
            case OrderConfirmed confirmed -> service.issueFor(envelope.eventId(), confirmed)
                    .ifPresent(invoice -> publisher.publish(
                            new InvoiceIssued(confirmed.orderId(), invoice.invoiceId(), invoice.totalMinor())));
            case OrderCancelled cancelled -> service.orderCancelled(envelope.eventId(), cancelled.orderId());
            default -> {
                // the other event types are not billing's business
            }
        }
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/billing/internal/InMemoryInvoiceStore.java`

`````java
package com.senior.ordertown.billing.internal;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.senior.ordertown.billing.InvoiceView;
import com.senior.ordertown.shared.Resettable;

/**
 * Module internal (billing): the private in-memory state of the module. Data ownership is shown by exactly this: no other
 * module can reach these maps, and a lab reset clears everything a test could observe: the invoices, the invoice
 * sequence, the processed event ids (idempotent consumer), the cancelled orders and the ignored-event counter.
 *
 * <p>Every method is synchronized on the store, so the compound reads and writes of the service stay consistent even if
 * the bus lock were ever removed.
 */
@Component
public class InMemoryInvoiceStore implements Resettable {

    private final Map<String, InvoiceView> invoicesByOrder = new LinkedHashMap<>();
    private final Set<String> processedEvents = new HashSet<>();
    private final Set<String> cancelledOrders = new HashSet<>();
    private long sequence;
    private long ignored;

    /**
     * Allocates the next invoice id.
     *
     * @return {@code INV-} plus six digits, starting at {@code INV-000001}
     */
    public synchronized String nextInvoiceId() {
        sequence++;
        return String.format(java.util.Locale.ROOT, "INV-%06d", sequence);
    }

    /**
     * Records an event id as processed.
     *
     * @param eventId the envelope event id
     * @return true when the id was new, false when it had been processed before
     */
    public synchronized boolean markProcessed(String eventId) {
        return processedEvents.add(eventId);
    }

    /**
     * Stores an invoice, keyed by its order.
     *
     * @param invoice the invoice
     */
    public synchronized void save(InvoiceView invoice) {
        invoicesByOrder.put(invoice.orderId(), invoice);
    }

    /**
     * Finds the invoice of an order.
     *
     * @param orderId the order id
     * @return the invoice or empty
     */
    public synchronized Optional<InvoiceView> findByOrder(String orderId) {
        return Optional.ofNullable(invoicesByOrder.get(orderId));
    }

    /**
     * All invoices ordered by invoice id.
     *
     * @return an immutable snapshot
     */
    public synchronized List<InvoiceView> list() {
        List<InvoiceView> all = new ArrayList<>(invoicesByOrder.values());
        all.sort(Comparator.comparing(InvoiceView::invoiceId));
        return List.copyOf(all);
    }

    /**
     * Remembers that an order was cancelled, so a late {@code OrderConfirmed} will not produce an invoice.
     *
     * @param orderId the cancelled order
     */
    public synchronized void markCancelled(String orderId) {
        cancelledOrders.add(orderId);
    }

    /**
     * Tells whether the order was cancelled.
     *
     * @param orderId the order id
     * @return true when a cancellation was seen
     */
    public synchronized boolean isCancelled(String orderId) {
        return cancelledOrders.contains(orderId);
    }

    /** Counts one ignored delivery (duplicate, existing invoice or cancelled order). */
    public synchronized void countIgnored() {
        ignored++;
    }

    /**
     * The ignored-delivery counter.
     *
     * @return the number of ignored deliveries since the last reset
     */
    public synchronized long ignoredCount() {
        return ignored;
    }

    @Override
    public synchronized void reset() {
        invoicesByOrder.clear();
        processedEvents.clear();
        cancelledOrders.clear();
        sequence = 0;
        ignored = 0;
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/billing/internal/InvoiceService.java`

`````java
package com.senior.ordertown.billing.internal;

import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.senior.ordertown.billing.BillingApi;
import com.senior.ordertown.billing.InvoiceView;
import com.senior.ordertown.shared.OrderConfirmed;

/**
 * Module internal (billing): the business rule of the module and the implementation of its public {@link BillingApi}.
 * The rule: one {@code OrderConfirmed} event produces at most one invoice, whatever is delivered, however often.
 *
 * <p>Money is {@code long} minor units; the tax is 18 percent of the subtotal, rounded half up with integer arithmetic
 * ({@code (subtotal * 18 + 50) / 100}). The issue time comes from the injected {@link Clock} so tests can pin it.
 */
@Service
public class InvoiceService implements BillingApi {

    /** Currency of every invoice (the shop sells in rupees only). */
    static final String CURRENCY = "INR";

    private final InMemoryInvoiceStore store;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param store the module-private state
     * @param clock the injected clock (never {@code Instant.now()} directly)
     */
    public InvoiceService(InMemoryInvoiceStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    /**
     * Tax of a subtotal: 18 percent, rounded half up, integer arithmetic only.
     *
     * @param subtotalMinor the subtotal in minor units, not negative
     * @return the tax in minor units
     * @throws IllegalArgumentException when the subtotal is negative
     */
    public static long taxOf(long subtotalMinor) {
        if (subtotalMinor < 0) {
            throw new IllegalArgumentException("subtotal must not be negative");
        }
        return Math.addExact(Math.multiplyExact(subtotalMinor, 18L), 50L) / 100L;
    }

    /**
     * Reacts to one {@code OrderConfirmed} delivery. The invoice is issued unless the event id was already processed, the
     * order already has an invoice, or the order was cancelled; every one of those three cases is counted as an ignored
     * delivery and returns empty.
     *
     * @param eventId   the envelope event id (the idempotency key)
     * @param confirmed the event payload
     * @return the new invoice, or empty when nothing was issued
     */
    public synchronized Optional<InvoiceView> issueFor(String eventId, OrderConfirmed confirmed) {
        if (!store.markProcessed(eventId)) {
            store.countIgnored();
            return Optional.empty();
        }
        String orderId = confirmed.orderId();
        if (store.isCancelled(orderId) || store.findByOrder(orderId).isPresent()) {
            store.countIgnored();
            return Optional.empty();
        }
        long subtotal = confirmed.subtotalMinor();
        long tax = taxOf(subtotal);
        InvoiceView invoice = new InvoiceView(
                store.nextInvoiceId(),
                orderId,
                subtotal,
                tax,
                Math.addExact(subtotal, tax),
                CURRENCY,
                DateTimeFormatter.ISO_INSTANT.format(clock.instant().truncatedTo(ChronoUnit.SECONDS)));
        store.save(invoice);
        return Optional.of(invoice);
    }

    /**
     * Reacts to one {@code OrderCancelled} delivery: remembers the order so a late confirmation is ignored.
     *
     * @param eventId the envelope event id
     * @param orderId the cancelled order
     */
    public synchronized void orderCancelled(String eventId, String orderId) {
        if (!store.markProcessed(eventId)) {
            store.countIgnored();
            return;
        }
        store.markCancelled(orderId);
    }

    @Override
    public Optional<InvoiceView> findByOrder(String orderId) {
        return store.findByOrder(orderId);
    }

    @Override
    public List<InvoiceView> list() {
        return store.list();
    }

    @Override
    public long duplicateEventsIgnored() {
        return store.ignoredCount();
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/billing/internal/web/BillingController.java`

`````java
package com.senior.ordertown.billing.internal.web;

import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.ordertown.billing.BillingApi;
import com.senior.ordertown.billing.InvoiceView;
import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;
import com.senior.ordertown.shared.web.ApiJson;

/**
 * Module internal (billing, web adapter): the read-only HTTP endpoints of the module, {@code GET /api/v1/invoices} and
 * {@code GET /api/v1/invoices/{orderId}}. It talks to the module through the public {@link BillingApi} and builds the JSON
 * text itself with {@link ApiJson}, so the field order and the status are under the module's control. Failures are
 * {@link DomainException}s; the platform's exception handler turns them into the contract error body.
 */
@RestController
@RequestMapping("/api/v1")
public class BillingController {

    private final BillingApi billing;

    /**
     * Creates the controller.
     *
     * @param billing the module API
     */
    public BillingController(BillingApi billing) {
        this.billing = billing;
    }

    /**
     * All invoices ordered by invoice id.
     *
     * @return 200 with {@code {"invoices":[...]}}
     */
    @GetMapping("/invoices")
    public ResponseEntity<String> list() {
        return json(ApiJson.write(Map.of("invoices", billing.list())));
    }

    /**
     * The invoice of one order.
     *
     * @param orderId the order id from the path (any text: an unknown value is simply not found)
     * @return 200 with the invoice
     * @throws DomainException 404 {@code invoice_not_found} when the order has no invoice
     */
    @GetMapping("/invoices/{orderId}")
    public ResponseEntity<String> get(@PathVariable("orderId") String orderId) {
        InvoiceView invoice = billing.findByOrder(orderId)
                .orElseThrow(() -> new DomainException(ErrorKind.NOT_FOUND, "invoice_not_found",
                        "no invoice exists for this order"));
        return json(ApiJson.write(invoice));
    }

    private static ResponseEntity<String> json(String body) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(body);
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/catalog/CatalogApi.java`

`````java
package com.senior.ordertown.catalog;

import java.util.List;
import java.util.Optional;

/**
 * Module API (catalog): the only way other modules read the product catalog.
 *
 * <p>Role: published interface of the {@code catalog} module. The {@code ordering} module calls it synchronously to
 * resolve a product and its price (one of the two allowed synchronous module edges). No Spring annotation sits on this
 * type: the implementation in {@code catalog.internal} is a Spring bean, the contract is not.
 */
public interface CatalogApi {

    /**
     * All products.
     *
     * @return the products ordered by id (never null, immutable)
     */
    List<ProductView> list();

    /**
     * One product.
     *
     * @param productId the product id (any text; an unknown or malformed id is simply absent)
     * @return the product, or empty when there is none with that id
     */
    Optional<ProductView> find(String productId);
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/catalog/ProductView.java`

`````java
package com.senior.ordertown.catalog;

/**
 * Module API (catalog): the read model of one product that other modules are allowed to see.
 *
 * <p>Role: published type of the {@code catalog} module. It is an immutable record without framework annotations; the
 * currency is not part of it because the whole shop sells in one currency (the shared kernel's {@code Fixture.CURRENCY}).
 *
 * @param id         the product id, matching {@code ^[A-Za-z0-9-]{1,32}$}
 * @param name       the display name
 * @param priceMinor the unit price in minor units (never a {@code double})
 */
public record ProductView(String id, String name, long priceMinor) {
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/catalog/internal/InMemoryCatalog.java`

`````java
package com.senior.ordertown.catalog.internal;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import org.springframework.stereotype.Component;

import com.senior.ordertown.catalog.CatalogApi;
import com.senior.ordertown.catalog.ProductView;
import com.senior.ordertown.shared.Resettable;

/**
 * Module internal (catalog): the module-private, immutable product store.
 *
 * <p>Role: implementation of {@link CatalogApi}. The two fixture products live ONLY here: no other module reads this
 * map, they ask through the API (the data-ownership rule of the lab, shown without a database). Because the catalog
 * never changes at run time, {@link #reset()} has nothing to restore; it exists so that every module store can be
 * reset uniformly by the platform.
 */
@Component
public class InMemoryCatalog implements CatalogApi, Resettable {

    private final Map<String, ProductView> products;

    /** Creates the catalog with the fixture products P1 "Notebook" (25000) and P2 "Desk Lamp" (120000). */
    public InMemoryCatalog() {
        Map<String, ProductView> fixture = new TreeMap<>();
        fixture.put("P1", new ProductView("P1", "Notebook", 25_000L));
        fixture.put("P2", new ProductView("P2", "Desk Lamp", 120_000L));
        this.products = Collections.unmodifiableMap(fixture);
    }

    @Override
    public List<ProductView> list() {
        return List.copyOf(products.values());
    }

    @Override
    public Optional<ProductView> find(String productId) {
        if (productId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(products.get(productId));
    }

    /** The catalog is immutable: nothing to reset. */
    @Override
    public void reset() {
        // intentionally empty: the fixture products are constants
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/catalog/internal/web/CatalogController.java`

`````java
package com.senior.ordertown.catalog.internal.web;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.ordertown.catalog.CatalogApi;
import com.senior.ordertown.catalog.ProductView;
import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;
import com.senior.ordertown.shared.Fixture;
import com.senior.ordertown.shared.web.ApiJson;

/**
 * Module internal (catalog web): {@code GET /api/v1/products} and {@code GET /api/v1/products/{id}}.
 *
 * <p>Role: HTTP adapter of the catalog module. It talks to the module through {@link CatalogApi} only and builds the
 * response text itself (maps in contract field order), so property order does not depend on converter selection.
 * An id that does not match the id pattern is simply unknown: 404 {@code product_not_found}.
 */
@RestController
@RequestMapping("/api/v1")
public class CatalogController {

    private final CatalogApi catalog;

    /**
     * Creates the controller.
     *
     * @param catalog the catalog module API
     */
    public CatalogController(CatalogApi catalog) {
        this.catalog = catalog;
    }

    /**
     * All products.
     *
     * @return 200 {@code {"products":[...]}} ordered by id
     */
    @GetMapping("/products")
    public ResponseEntity<String> list() {
        List<Map<String, Object>> items = new ArrayList<>();
        for (ProductView product : catalog.list()) {
            items.add(productJson(product));
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("products", items);
        return ok(ApiJson.write(body));
    }

    /**
     * One product.
     *
     * @param id the product id from the path
     * @return 200 with the product, or (through the exception handler) 404 {@code product_not_found}
     */
    @GetMapping("/products/{id}")
    public ResponseEntity<String> get(@PathVariable("id") String id) {
        ProductView product = catalog.find(id)
                .orElseThrow(() -> new DomainException(ErrorKind.NOT_FOUND, "product_not_found", "product not found"));
        return ok(ApiJson.write(productJson(product)));
    }

    /** The contract shape of one product: {@code id, name, priceMinor, currency}. */
    static Map<String, Object> productJson(ProductView product) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id", product.id());
        json.put("name", product.name());
        json.put("priceMinor", product.priceMinor());
        json.put("currency", Fixture.CURRENCY);
        return json;
    }

    private static ResponseEntity<String> ok(String json) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(json);
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/fulfilment/FulfilmentApi.java`

`````java
package com.senior.ordertown.fulfilment;

import java.util.List;
import java.util.Optional;

/**
 * Module API of {@code fulfilment}: the read-only queries of the module. Shipments are created only as the reaction to the
 * {@code InvoiceIssued} domain event (see the module's subscriber), never by a direct call from another module.
 */
public interface FulfilmentApi {

    /**
     * Finds the shipment of one order.
     *
     * @param orderId the order id
     * @return the shipment, or empty when the order was not shipped
     */
    Optional<ShipmentView> findByOrder(String orderId);

    /**
     * All shipments ordered by shipment id.
     *
     * @return an immutable snapshot
     */
    List<ShipmentView> list();

    /**
     * How many deliveries fulfilment ignored: a repeated event id, a cancelled order, or an order already shipped.
     *
     * @return the counter since the last reset
     */
    long duplicateEventsIgnored();
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/fulfilment/FulfilmentPort.java`

`````java
package com.senior.ordertown.fulfilment;

/**
 * Module API of {@code fulfilment} and architectural PORT: the explicit interface behind which the shipping mechanism
 * hides. Two adapters exist inside the module: an in-process one and an HTTP client for the extracted
 * {@code fulfilment-service}; the configuration property {@code ordertown.fulfilment.mode} picks one. The subscriber that
 * drives the port never knows which one it holds, which is the whole point of the extraction exercise.
 *
 * <p>Contract: {@link #ship} is idempotent per order id (asking twice for the same order returns the same receipt and
 * creates no second shipment) and throws {@link FulfilmentUnavailableException} when the shipment cannot be created
 * (the remote service is down, slow, or answered something unusable).
 */
public interface FulfilmentPort {

    /**
     * Creates the shipment of an order, or returns the one that already exists for it.
     *
     * @param request the order and its lines
     * @return the receipt of the shipment
     * @throws FulfilmentUnavailableException when the shipment cannot be created
     */
    ShipmentReceipt ship(ShipmentRequest request);
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/fulfilment/FulfilmentUnavailableException.java`

`````java
package com.senior.ordertown.fulfilment;

/**
 * Module API of {@code fulfilment}: thrown by a {@link FulfilmentPort} when the shipment cannot be created. It is
 * unchecked on purpose: the subscriber lets it propagate, the event bus records the delivery as {@code FAILED}, and the
 * lab redelivery heals the order later (eventual consistency instead of a half-failed request).
 *
 * <p>The message must never carry a secret or a response body; it names what went wrong in general words.
 */
public class FulfilmentUnavailableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message what went wrong, in general words
     */
    public FulfilmentUnavailableException(String message) {
        super(message);
    }

    /**
     * Creates the exception with the underlying cause.
     *
     * @param message what went wrong, in general words
     * @param cause   the underlying failure
     */
    public FulfilmentUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/fulfilment/ShipmentReceipt.java`

`````java
package com.senior.ordertown.fulfilment;

/**
 * Module API of {@code fulfilment}: what a {@link FulfilmentPort} answers when a shipment exists (created now, or created
 * earlier for the same order: shipping is idempotent per order).
 *
 * @param shipmentId   {@code SHP-} plus six digits
 * @param orderId      the shipped order
 * @param carrier      the carrier name ({@code SIMPOST})
 * @param trackingCode {@code TRK-} plus the six digits of the shipment id
 * @param status       the shipment status ({@code SHIPPED})
 */
public record ShipmentReceipt(String shipmentId, String orderId, String carrier, String trackingCode, String status) {
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/fulfilment/ShipmentRequest.java`

`````java
package com.senior.ordertown.fulfilment;

import java.util.List;

import com.senior.ordertown.shared.StockLine;

/**
 * Module API of {@code fulfilment}: the command handed to the {@link FulfilmentPort}. It uses the shared kernel's
 * {@link StockLine} so that the same words describe a line in events, in the port and on the wire to the extracted
 * fulfilment service.
 *
 * @param orderId the order to ship ({@code ORD-} plus six digits)
 * @param lines   what to ship (1 to 5 lines)
 */
public record ShipmentRequest(String orderId, List<StockLine> lines) {
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/fulfilment/ShipmentView.java`

`````java
package com.senior.ordertown.fulfilment;

/**
 * Module API of {@code fulfilment}: the read-only view of one shipment as the monolith recorded it. Fields the remote
 * service may add later (for example an estimated delivery) are deliberately NOT here: the tolerant reader drops them.
 *
 * <p>Component order is the JSON field order of the contract: shipmentId, orderId, carrier, trackingCode, status,
 * shippedAt.
 *
 * @param shipmentId   {@code SHP-} plus six digits
 * @param orderId      the shipped order
 * @param carrier      {@code SIMPOST}
 * @param trackingCode {@code TRK-} plus the six digits of the shipment id
 * @param status       {@code SHIPPED}
 * @param shippedAt    UTC ISO-8601 with seconds, taken from the injected clock when the receipt was recorded
 */
public record ShipmentView(
        String shipmentId,
        String orderId,
        String carrier,
        String trackingCode,
        String status,
        String shippedAt) {
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/FulfilmentSubscriber.java`

`````java
package com.senior.ordertown.fulfilment.internal;

import java.util.List;

import org.springframework.stereotype.Component;

import com.senior.ordertown.fulfilment.FulfilmentPort;
import com.senior.ordertown.fulfilment.ShipmentReceipt;
import com.senior.ordertown.fulfilment.ShipmentRequest;
import com.senior.ordertown.shared.EventEnvelope;
import com.senior.ordertown.shared.EventPublisher;
import com.senior.ordertown.shared.EventSubscriber;
import com.senior.ordertown.shared.InvoiceIssued;
import com.senior.ordertown.shared.OrderCancelled;
import com.senior.ordertown.shared.OrderConfirmed;
import com.senior.ordertown.shared.OrderShipped;
import com.senior.ordertown.shared.StockLine;

/**
 * Module internal (fulfilment): the event subscriber and the only class that drives the {@link FulfilmentPort}. It
 * handles three types: {@code OrderConfirmed} (remember the lines, because {@code InvoiceIssued} does not carry them),
 * {@code InvoiceIssued} (ship, record, publish {@code OrderShipped}) and {@code OrderCancelled} (remember).
 *
 * <p>Failure rule: when the port throws {@code FulfilmentUnavailableException} the exception is NOT caught here. It
 * propagates to the bus, which records the delivery as FAILED; the event id is deliberately not marked processed, so a
 * later redelivery tries again. Success marks the id processed only after the shipment is recorded.
 *
 * <p>The subscriber depends on the port interface, never on an adapter: switching between the in-process and the remote
 * adapter changes nothing here.
 */
@Component
public class FulfilmentSubscriber implements EventSubscriber {

    /** The subscriber name used by the bus (delivery order, the event log and the lab failure switch). */
    public static final String NAME = "fulfilment";

    private final InMemoryShipmentStore store;
    private final ShipmentService shipments;
    private final FulfilmentPort port;
    private final EventPublisher publisher;

    /**
     * Creates the subscriber.
     *
     * @param store     the module-private state
     * @param shipments the shipment records
     * @param port      the shipping port (in-process or remote adapter)
     * @param publisher the shared-kernel publisher port
     */
    public FulfilmentSubscriber(InMemoryShipmentStore store, ShipmentService shipments, FulfilmentPort port,
            EventPublisher publisher) {
        this.store = store;
        this.shipments = shipments;
        this.port = port;
        this.publisher = publisher;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void on(EventEnvelope envelope) {
        switch (envelope.payload()) {
            case OrderConfirmed confirmed -> remember(envelope.eventId(), confirmed);
            case InvoiceIssued invoiced -> ship(envelope.eventId(), invoiced);
            case OrderCancelled cancelled -> cancel(envelope.eventId(), cancelled);
            default -> {
                // OrderShipped is fulfilment's own output; nothing to do when it comes back
            }
        }
    }

    private void remember(String eventId, OrderConfirmed confirmed) {
        if (!store.markProcessed(eventId)) {
            store.countIgnored();
            return;
        }
        store.rememberLines(confirmed.orderId(), confirmed.lines());
    }

    private void cancel(String eventId, OrderCancelled cancelled) {
        if (!store.markProcessed(eventId)) {
            store.countIgnored();
            return;
        }
        store.markCancelled(cancelled.orderId());
    }

    private void ship(String eventId, InvoiceIssued invoiced) {
        String orderId = invoiced.orderId();
        if (store.isProcessed(eventId)) {
            store.countIgnored();
            return;
        }
        if (store.isCancelled(orderId) || store.isShipped(orderId)) {
            store.markProcessed(eventId);
            store.countIgnored();
            return;
        }
        List<StockLine> lines = store.linesOf(orderId).orElseThrow(
                () -> new IllegalStateException("fulfilment has not seen the confirmation of this order"));
        // may throw FulfilmentUnavailableException: deliberately propagated, the bus records FAILED
        ShipmentReceipt receipt = port.ship(new ShipmentRequest(orderId, lines));
        shipments.record(receipt);
        store.markProcessed(eventId);
        publisher.publish(new OrderShipped(orderId, receipt.shipmentId(), receipt.trackingCode(), lines));
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/InMemoryShipmentStore.java`

`````java
package com.senior.ordertown.fulfilment.internal;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.senior.ordertown.fulfilment.ShipmentView;
import com.senior.ordertown.shared.Resettable;
import com.senior.ordertown.shared.StockLine;

/**
 * Module internal (fulfilment): the private in-memory state of the module: the recorded shipments, the lines remembered
 * from {@code OrderConfirmed} (an {@code InvoiceIssued} event does not carry them), the processed event ids (idempotent
 * consumer), the cancelled orders and the ignored-delivery counter. A lab reset clears all of it.
 *
 * <p>This store is the module's own copy of the shipments; the shipment sequence of the in-process adapter is a separate
 * piece of state (see the local adapter) because in remote mode the sequence belongs to the other process.
 */
@Component
public class InMemoryShipmentStore implements Resettable {

    private final Map<String, ShipmentView> shipmentsByOrder = new LinkedHashMap<>();
    private final Map<String, List<StockLine>> linesByOrder = new LinkedHashMap<>();
    private final Set<String> processedEvents = new HashSet<>();
    private final Set<String> cancelledOrders = new HashSet<>();
    private long ignored;

    /**
     * Records an event id as processed.
     *
     * @param eventId the envelope event id
     * @return true when the id was new, false when it had been processed before
     */
    public synchronized boolean markProcessed(String eventId) {
        return processedEvents.add(eventId);
    }

    /**
     * Tells whether an event id was processed.
     *
     * @param eventId the envelope event id
     * @return true when it was processed before
     */
    public synchronized boolean isProcessed(String eventId) {
        return processedEvents.contains(eventId);
    }

    /**
     * Remembers the lines of a confirmed order (an immutable copy).
     *
     * @param orderId the order id
     * @param lines   the lines from {@code OrderConfirmed}
     */
    public synchronized void rememberLines(String orderId, List<StockLine> lines) {
        linesByOrder.put(orderId, List.copyOf(lines));
    }

    /**
     * The remembered lines of an order.
     *
     * @param orderId the order id
     * @return the lines, or empty when no {@code OrderConfirmed} was seen
     */
    public synchronized Optional<List<StockLine>> linesOf(String orderId) {
        return Optional.ofNullable(linesByOrder.get(orderId));
    }

    /**
     * Remembers that an order was cancelled.
     *
     * @param orderId the cancelled order
     */
    public synchronized void markCancelled(String orderId) {
        cancelledOrders.add(orderId);
    }

    /**
     * Tells whether the order was cancelled.
     *
     * @param orderId the order id
     * @return true when a cancellation was seen
     */
    public synchronized boolean isCancelled(String orderId) {
        return cancelledOrders.contains(orderId);
    }

    /**
     * Stores a shipment view, keyed by its order.
     *
     * @param view the shipment
     */
    public synchronized void save(ShipmentView view) {
        shipmentsByOrder.put(view.orderId(), view);
    }

    /**
     * Tells whether a shipment is recorded for the order.
     *
     * @param orderId the order id
     * @return true when the order was shipped
     */
    public synchronized boolean isShipped(String orderId) {
        return shipmentsByOrder.containsKey(orderId);
    }

    /**
     * Finds the shipment of an order.
     *
     * @param orderId the order id
     * @return the shipment or empty
     */
    public synchronized Optional<ShipmentView> findByOrder(String orderId) {
        return Optional.ofNullable(shipmentsByOrder.get(orderId));
    }

    /**
     * All shipments ordered by shipment id.
     *
     * @return an immutable snapshot
     */
    public synchronized List<ShipmentView> list() {
        List<ShipmentView> all = new ArrayList<>(shipmentsByOrder.values());
        all.sort(Comparator.comparing(ShipmentView::shipmentId));
        return List.copyOf(all);
    }

    /** Counts one ignored delivery (duplicate, cancelled order or order already shipped). */
    public synchronized void countIgnored() {
        ignored++;
    }

    /**
     * The ignored-delivery counter.
     *
     * @return the number of ignored deliveries since the last reset
     */
    public synchronized long ignoredCount() {
        return ignored;
    }

    @Override
    public synchronized void reset() {
        shipmentsByOrder.clear();
        linesByOrder.clear();
        processedEvents.clear();
        cancelledOrders.clear();
        ignored = 0;
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/PortSelection.java`

`````java
package com.senior.ordertown.fulfilment.internal;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.senior.ordertown.fulfilment.FulfilmentPort;
import com.senior.ordertown.fulfilment.internal.local.LocalFulfilmentPort;
import com.senior.ordertown.fulfilment.internal.local.LocalShipmentLedger;
import com.senior.ordertown.fulfilment.internal.remote.HttpFulfilmentPort;

/**
 * Module internal (fulfilment, configuration): chooses the {@code FulfilmentPort} adapter by the property
 * {@code ordertown.fulfilment.mode}. {@code in-process} (also when the property is absent) gives the
 * {@link LocalFulfilmentPort} together with its resettable {@link LocalShipmentLedger}; {@code remote} gives the
 * {@link HttpFulfilmentPort}. Exactly one port bean exists in either mode, so the subscriber is wired identically; the
 * extraction exercise changes this class and nothing else.
 *
 * <p>The module reads its own settings with {@code @Value} and defaults (500 ms connect, 2000 ms read,
 * {@code http://127.0.0.1:20703}); it does not use any platform class. Validation of the values (loopback URL, ranges)
 * is the platform's startup check, so that a bad value stops the application before the first request.
 */
@Configuration(proxyBeanMethods = false)
public class PortSelection {

    /**
     * The state of the in-process adapter (a {@code Resettable}, so the lab reset restarts the shipment sequence).
     *
     * @return a new ledger
     */
    @Bean
    @ConditionalOnProperty(name = "ordertown.fulfilment.mode", havingValue = "in-process", matchIfMissing = true)
    public LocalShipmentLedger localShipmentLedger() {
        return new LocalShipmentLedger();
    }

    /**
     * The in-process adapter.
     *
     * @param ledger the sequence and receipts of this process
     * @return the port used in {@code in-process} mode
     */
    @Bean
    @ConditionalOnProperty(name = "ordertown.fulfilment.mode", havingValue = "in-process", matchIfMissing = true)
    public LocalFulfilmentPort localFulfilmentPort(LocalShipmentLedger ledger) {
        return new LocalFulfilmentPort(ledger);
    }

    /**
     * The HTTP adapter for the extracted service.
     *
     * @param url              the service root
     * @param connectTimeoutMs connect timeout in milliseconds
     * @param readTimeoutMs    request timeout in milliseconds
     * @return the port used in {@code remote} mode
     */
    @Bean
    @ConditionalOnProperty(name = "ordertown.fulfilment.mode", havingValue = "remote")
    public HttpFulfilmentPort httpFulfilmentPort(
            @Value("${ordertown.fulfilment.url:http://127.0.0.1:20703}") String url,
            @Value("${ordertown.fulfilment.connect-timeout-ms:500}") int connectTimeoutMs,
            @Value("${ordertown.fulfilment.read-timeout-ms:2000}") int readTimeoutMs) {
        return new HttpFulfilmentPort(url, connectTimeoutMs, readTimeoutMs);
    }

    /**
     * Fails fast, with a message that names the property, for any mode other than {@code in-process} and
     * {@code remote}. Without this bean an unknown mode would leave the context without a {@code FulfilmentPort}, and the
     * startup would stop with an anonymous missing-bean error instead of a clear refusal (secure default: refuse, and say why).
     *
     * @param mode the configured mode
     * @return never returns normally
     * @throws IllegalStateException always, naming {@code ordertown.fulfilment.mode}
     */
    @Bean
    @ConditionalOnExpression("!'${ordertown.fulfilment.mode:in-process}'.equals('in-process')"
            + " and !'${ordertown.fulfilment.mode:in-process}'.equals('remote')")
    public FulfilmentPort unsupportedFulfilmentMode(@Value("${ordertown.fulfilment.mode:in-process}") String mode) {
        throw new IllegalStateException("ordertown.fulfilment.mode must be in-process or remote");
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/ShipmentService.java`

`````java
package com.senior.ordertown.fulfilment.internal;

import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.senior.ordertown.fulfilment.FulfilmentApi;
import com.senior.ordertown.fulfilment.ShipmentReceipt;
import com.senior.ordertown.fulfilment.ShipmentView;

/**
 * Module internal (fulfilment): implements the public {@link FulfilmentApi} and keeps the module's own
 * {@link ShipmentView} records. {@link #record} is where a port receipt becomes the monolith's view: only the known
 * fields are copied and {@code shippedAt} comes from the injected {@link Clock}, so a field the remote service adds in a
 * later contract version never leaks into this module's view.
 */
@Service
public class ShipmentService implements FulfilmentApi {

    private final InMemoryShipmentStore store;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param store the module-private state
     * @param clock the injected clock
     */
    public ShipmentService(InMemoryShipmentStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    /**
     * Records the shipment described by a port receipt.
     *
     * @param receipt the receipt returned by the {@code FulfilmentPort}
     * @return the stored view
     */
    public ShipmentView record(ShipmentReceipt receipt) {
        ShipmentView view = new ShipmentView(
                receipt.shipmentId(),
                receipt.orderId(),
                receipt.carrier(),
                receipt.trackingCode(),
                receipt.status(),
                DateTimeFormatter.ISO_INSTANT.format(clock.instant().truncatedTo(ChronoUnit.SECONDS)));
        store.save(view);
        return view;
    }

    @Override
    public Optional<ShipmentView> findByOrder(String orderId) {
        return store.findByOrder(orderId);
    }

    @Override
    public List<ShipmentView> list() {
        return store.list();
    }

    @Override
    public long duplicateEventsIgnored() {
        return store.ignoredCount();
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/local/LocalFulfilmentPort.java`

`````java
package com.senior.ordertown.fulfilment.internal.local;

import java.util.Objects;

import com.senior.ordertown.fulfilment.FulfilmentPort;
import com.senior.ordertown.fulfilment.ShipmentReceipt;
import com.senior.ordertown.fulfilment.ShipmentRequest;

/**
 * Module internal (fulfilment, adapter): the in-process implementation of {@link FulfilmentPort}. It "ships" by asking
 * its {@link LocalShipmentLedger} for the receipt of the order: ids {@code SHP-} and {@code TRK-} plus six digits,
 * carrier {@code SIMPOST}, status {@code SHIPPED}, idempotent per order id. It never fails.
 *
 * <p>Deliberate difference to the extracted service: this adapter does not compare the lines of a repeated request (the
 * service answers 409 {@code shipment_conflict} for different lines). The subscriber always sends the lines it
 * remembered, so the case cannot occur in the monolith; the difference is listed as a known parity gap.
 */
public final class LocalFulfilmentPort implements FulfilmentPort {

    private final LocalShipmentLedger ledger;

    /**
     * Creates the adapter.
     *
     * @param ledger the sequence and the receipts of this process
     */
    public LocalFulfilmentPort(LocalShipmentLedger ledger) {
        this.ledger = Objects.requireNonNull(ledger, "ledger");
    }

    @Override
    public ShipmentReceipt ship(ShipmentRequest request) {
        return ledger.shipmentFor(request.orderId());
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/local/LocalShipmentLedger.java`

`````java
package com.senior.ordertown.fulfilment.internal.local;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import com.senior.ordertown.fulfilment.ShipmentReceipt;
import com.senior.ordertown.shared.Resettable;

/**
 * Module internal (fulfilment, in-process adapter): the state of the local shipping mechanism: the shipment sequence and
 * the receipt already created per order. It is a separate class that implements {@link Resettable} so that the platform's
 * lab reset (which resets every {@code Resettable} bean) restarts the sequence at {@code SHP-000001}, exactly like the
 * extracted service does on its own reset. It exists as a bean only in in-process mode (see {@code PortSelection}).
 */
public final class LocalShipmentLedger implements Resettable {

    /** Carrier of every simulated shipment. */
    static final String CARRIER = "SIMPOST";

    /** Status of a created shipment. */
    static final String STATUS = "SHIPPED";

    private final Map<String, ShipmentReceipt> receiptsByOrder = new LinkedHashMap<>();
    private int sequence;

    /**
     * Returns the receipt of the order, creating the shipment the first time (idempotent per order id).
     *
     * @param orderId the order to ship
     * @return the existing or the new receipt
     */
    public synchronized ShipmentReceipt shipmentFor(String orderId) {
        ShipmentReceipt existing = receiptsByOrder.get(orderId);
        if (existing != null) {
            return existing;
        }
        sequence++;
        String digits = String.format(Locale.ROOT, "%06d", sequence);
        ShipmentReceipt created = new ShipmentReceipt("SHP-" + digits, orderId, CARRIER, "TRK-" + digits, STATUS);
        receiptsByOrder.put(orderId, created);
        return created;
    }

    /**
     * The number of shipments created since the last reset.
     *
     * @return the count
     */
    public synchronized int size() {
        return receiptsByOrder.size();
    }

    @Override
    public synchronized void reset() {
        receiptsByOrder.clear();
        sequence = 0;
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/remote/HttpFulfilmentPort.java`

`````java
package com.senior.ordertown.fulfilment.internal.remote;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.senior.ordertown.fulfilment.FulfilmentPort;
import com.senior.ordertown.fulfilment.FulfilmentUnavailableException;
import com.senior.ordertown.fulfilment.ShipmentReceipt;
import com.senior.ordertown.fulfilment.ShipmentRequest;
import com.senior.ordertown.shared.StockLine;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Module internal (fulfilment, adapter): the remote implementation of {@link FulfilmentPort}, an HTTP client of the
 * extracted fulfilment service. It is the ONLY class of the whole application that uses {@code java.net.http} (rule MR6),
 * and it is the place where the cost of the extraction becomes visible: latency, timeouts and a failure mode that did not
 * exist in process.
 *
 * <ul>
 *   <li>Request: {@code POST {url}/api/v1/shipments}, {@code Content-Type: application/json}, body
 *       {@code {"orderId":...,"lines":[{"productId":...,"quantity":...}]}}. The service is idempotent per order id, so a
 *       redelivery after a failure cannot create a second shipment.</li>
 *   <li>Timeouts: a connect timeout and a request timeout, both bounded and configured. There is no retry and no circuit
 *       breaker; a retry happens only through the lab redelivery (known limitation).</li>
 *   <li>Tolerant reader: status 200 and 201 are accepted; unknown JSON fields are ignored (the service may add fields in a
 *       backward-compatible evolution); the fields shipmentId, orderId, carrier, trackingCode and status are required.</li>
 *   <li>Every other outcome (I/O error, timeout, interruption, other status, oversized or malformed body, a missing
 *       field, a receipt for another order) becomes a {@link FulfilmentUnavailableException}. Its message names the
 *       general cause only: it never contains a response body, and the class holds no secret (none exists this week).</li>
 * </ul>
 *
 * <p>Known limitation: the request timeout bounds the wait for the response; a server that sends the headers quickly and
 * then dribbles the body is not bounded separately.
 */
public final class HttpFulfilmentPort implements FulfilmentPort {

    /** Path of the shipment-creation endpoint on the service. */
    static final String PATH = "/api/v1/shipments";

    /** Largest accepted response body in characters: a receipt is tiny, anything larger is not one. */
    static final int MAX_BODY_CHARS = 64 * 1024;

    private static final JsonMapper MAPPER = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    private final HttpClient client;
    private final URI endpoint;
    private final Duration requestTimeout;

    /**
     * Creates the adapter.
     *
     * @param baseUrl          the service root, for example {@code http://127.0.0.1:20703} (validated at startup by the
     *                         platform: loopback only)
     * @param connectTimeoutMs maximum time to establish the connection, in milliseconds (positive)
     * @param readTimeoutMs    maximum time to wait for the response, in milliseconds (positive)
     * @throws IllegalArgumentException when the URL is not a valid URI or a timeout is not positive
     */
    public HttpFulfilmentPort(String baseUrl, int connectTimeoutMs, int readTimeoutMs) {
        Objects.requireNonNull(baseUrl, "baseUrl");
        if (connectTimeoutMs <= 0 || readTimeoutMs <= 0) {
            throw new IllegalArgumentException("timeouts must be positive");
        }
        String root = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.endpoint = URI.create(root + PATH);
        this.requestTimeout = Duration.ofMillis(readTimeoutMs);
        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(connectTimeoutMs))
                .version(HttpClient.Version.HTTP_1_1)
                .followRedirects(HttpClient.Redirect.NEVER)
                .proxy(HttpClient.Builder.NO_PROXY)
                .build();
    }

    @Override
    public ShipmentReceipt ship(ShipmentRequest request) {
        HttpRequest httpRequest = HttpRequest.newBuilder(endpoint)
                .timeout(requestTimeout)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(toJson(request), StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> response;
        try {
            response = client.send(httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (HttpTimeoutException e) {
            throw new FulfilmentUnavailableException("the fulfilment service did not answer in time", e);
        } catch (IOException e) {
            throw new FulfilmentUnavailableException("the fulfilment service is not reachable", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FulfilmentUnavailableException("the call to the fulfilment service was interrupted", e);
        }
        int status = response.statusCode();
        if (status != 200 && status != 201) {
            throw new FulfilmentUnavailableException("the fulfilment service answered status " + status);
        }
        return parse(response.body(), request.orderId());
    }

    private static String toJson(ShipmentRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("orderId", request.orderId());
        List<Map<String, Object>> lines = new ArrayList<>();
        for (StockLine line : request.lines()) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("productId", line.productId());
            entry.put("quantity", line.quantity());
            lines.add(entry);
        }
        body.put("lines", lines);
        try {
            return MAPPER.writeValueAsString(body);
        } catch (JacksonException e) {
            throw new FulfilmentUnavailableException("the shipment request could not be written", e);
        }
    }

    private static ShipmentReceipt parse(String body, String expectedOrderId) {
        if (body == null || body.length() > MAX_BODY_CHARS) {
            throw new FulfilmentUnavailableException("the fulfilment service answered with an unusable body");
        }
        JsonNode root;
        try {
            root = MAPPER.readTree(body);
        } catch (JacksonException e) {
            // the parser text may quote the body: it is not attached
            throw new FulfilmentUnavailableException("the fulfilment service answered with malformed JSON");
        }
        if (root == null || !root.isObject()) {
            throw new FulfilmentUnavailableException("the fulfilment service answered with an unexpected JSON shape");
        }
        ShipmentReceipt receipt = new ShipmentReceipt(
                required(root, "shipmentId"),
                required(root, "orderId"),
                required(root, "carrier"),
                required(root, "trackingCode"),
                required(root, "status"));
        if (!receipt.orderId().equals(expectedOrderId)) {
            throw new FulfilmentUnavailableException("the fulfilment service answered for a different order");
        }
        return receipt;
    }

    private static String required(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isString() || node.stringValue().isBlank()) {
            throw new FulfilmentUnavailableException("the fulfilment answer lacks the field " + field);
        }
        return node.stringValue();
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/web/ShipmentController.java`

`````java
package com.senior.ordertown.fulfilment.internal.web;

import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.ordertown.fulfilment.FulfilmentApi;
import com.senior.ordertown.fulfilment.ShipmentView;
import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;
import com.senior.ordertown.shared.web.ApiJson;

/**
 * Module internal (fulfilment, web adapter): the read-only HTTP endpoints {@code GET /api/v1/shipments} and
 * {@code GET /api/v1/shipments/{orderId}} of the monolith. Do not confuse them with the POST endpoint of the extracted
 * fulfilment service: this controller only shows what the monolith recorded. Failures are {@link DomainException}s that
 * the platform's exception handler maps to the contract error body.
 */
@RestController
@RequestMapping("/api/v1")
public class ShipmentController {

    private final FulfilmentApi fulfilment;

    /**
     * Creates the controller.
     *
     * @param fulfilment the module API
     */
    public ShipmentController(FulfilmentApi fulfilment) {
        this.fulfilment = fulfilment;
    }

    /**
     * All shipments ordered by shipment id.
     *
     * @return 200 with {@code {"shipments":[...]}}
     */
    @GetMapping("/shipments")
    public ResponseEntity<String> list() {
        return json(ApiJson.write(Map.of("shipments", fulfilment.list())));
    }

    /**
     * The shipment of one order.
     *
     * @param orderId the order id from the path (any text: an unknown value is simply not found)
     * @return 200 with the shipment
     * @throws DomainException 404 {@code shipment_not_found} when the order has no shipment
     */
    @GetMapping("/shipments/{orderId}")
    public ResponseEntity<String> get(@PathVariable("orderId") String orderId) {
        ShipmentView shipment = fulfilment.findByOrder(orderId)
                .orElseThrow(() -> new DomainException(ErrorKind.NOT_FOUND, "shipment_not_found",
                        "no shipment exists for this order"));
        return json(ApiJson.write(shipment));
    }

    private static ResponseEntity<String> json(String body) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(body);
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/inventory/InventoryApi.java`

`````java
package com.senior.ordertown.inventory;

import java.util.List;
import java.util.Optional;

import com.senior.ordertown.shared.StockLine;

/**
 * Module API (inventory): stock queries and the reservation call.
 *
 * <p>Role: published interface of the {@code inventory} module. The {@code ordering} module calls {@link #reserve}
 * synchronously (the second allowed synchronous module edge, because an order must be refused when stock is missing).
 * Committing a reservation on shipment and releasing it on cancellation are NOT part of this API: they happen when the
 * module's own subscriber consumes the domain events {@code OrderShipped} and {@code OrderCancelled}.
 */
public interface InventoryApi {

    /**
     * Stock of every product.
     *
     * @return the stock ordered by product id
     */
    List<StockView> stockAll();

    /**
     * Stock of one product.
     *
     * @param productId the product id
     * @return the stock, or empty for an unknown product
     */
    Optional<StockView> stock(String productId);

    /**
     * Reserves the lines for an order: ALL OR NOTHING, atomic, and idempotent per order id (a second call for the same
     * order id changes nothing).
     *
     * @param orderId the order the reservation belongs to
     * @param lines   the lines to reserve
     * @throws com.senior.ordertown.shared.DomainException {@code NOT_FOUND product_not_found} for the first unknown
     *         product, or {@code UNPROCESSABLE insufficient_stock} naming the first line that cannot be reserved
     */
    void reserve(String orderId, List<StockLine> lines);

    /**
     * Number of events this module ignored because they were duplicates or no longer applicable.
     *
     * @return the counter (reset by a lab reset)
     */
    long duplicateEventsIgnored();
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/inventory/StockView.java`

`````java
package com.senior.ordertown.inventory;

/**
 * Module API (inventory): the read model of the stock of one product.
 *
 * <p>Role: published type of the {@code inventory} module. Invariants kept by the implementation:
 * {@code onHand >= 0}, {@code reserved >= 0}, {@code reserved <= onHand} and {@code available = onHand - reserved}.
 *
 * @param productId the product id
 * @param onHand    units physically in stock (reduced when a shipment commits a reservation)
 * @param reserved  units held for orders that are not shipped or cancelled yet
 * @param available units that a new order may still reserve
 */
public record StockView(String productId, int onHand, int reserved, int available) {
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/inventory/internal/InMemoryInventory.java`

`````java
package com.senior.ordertown.inventory.internal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

import org.springframework.stereotype.Component;

import com.senior.ordertown.inventory.InventoryApi;
import com.senior.ordertown.inventory.StockView;
import com.senior.ordertown.shared.Fixture;
import com.senior.ordertown.shared.Resettable;
import com.senior.ordertown.shared.StockLine;

/**
 * Module internal (inventory): the module-private stock store and reservation book.
 *
 * <p>Role: implementation of {@link InventoryApi}. ONE lock guards every read and write, so a reservation is atomic:
 * {@link #reserve} first checks every line against the stock (also counting a product that appears twice in the same
 * call) and only then applies all of them, or throws and changes nothing. That is the inventory invariant the lab races
 * 10 parallel orders against: {@code 0 <= reserved <= onHand} at every moment.
 *
 * <p>Reservations are stored by order id with a state ({@code ACTIVE}, {@code COMMITTED}, {@code RELEASED}). The state
 * makes {@link #reserve} idempotent per order id and makes {@link #commit} and {@link #release} idempotent too: the
 * second call of either finds the reservation no longer {@code ACTIVE} and changes nothing (returns {@code false}).
 * Commit and release are NOT on {@link InventoryApi}: only this module's {@link InventorySubscriber} calls them, in
 * reaction to domain events.
 */
@Component
public class InMemoryInventory implements InventoryApi, Resettable {

    private enum State { ACTIVE, COMMITTED, RELEASED }

    private static final class Level {
        private int onHand;
        private int reserved;

        private Level(int onHand) {
            this.onHand = onHand;
        }

        private int available() {
            return onHand - reserved;
        }

        private StockView view(String productId) {
            return new StockView(productId, onHand, reserved, available());
        }
    }

    private static final class Reservation {
        private final List<StockLine> lines;
        private State state = State.ACTIVE;

        private Reservation(List<StockLine> lines) {
            this.lines = lines;
        }
    }

    private final Object lock = new Object();
    private final Map<String, Level> levels = new TreeMap<>();
    private final Map<String, Reservation> reservations = new HashMap<>();
    private long duplicatesIgnored;

    /** Creates the inventory with the fixture stock (P1 5, P2 1). */
    public InMemoryInventory() {
        loadFixture();
    }

    @Override
    public List<StockView> stockAll() {
        synchronized (lock) {
            List<StockView> result = new ArrayList<>();
            for (Map.Entry<String, Level> entry : levels.entrySet()) {
                result.add(entry.getValue().view(entry.getKey()));
            }
            return List.copyOf(result);
        }
    }

    @Override
    public Optional<StockView> stock(String productId) {
        synchronized (lock) {
            Level level = productId == null ? null : levels.get(productId);
            return level == null ? Optional.empty() : Optional.of(level.view(productId));
        }
    }

    @Override
    public void reserve(String orderId, List<StockLine> lines) {
        Objects.requireNonNull(orderId, "orderId");
        List<StockLine> copy = List.copyOf(Objects.requireNonNull(lines, "lines"));
        synchronized (lock) {
            if (reservations.containsKey(orderId)) {
                return; // idempotent: a reservation for this order already exists (in any state)
            }
            if (copy.isEmpty()) {
                throw InventoryErrors.noLines();
            }
            // Phase 1: check every line, in line order, against the stock minus what this call already claims.
            Map<String, Long> claimed = new HashMap<>();
            for (StockLine line : copy) {
                if (line.quantity() < 1) {
                    throw InventoryErrors.badQuantity(line.productId());
                }
                Level level = levels.get(line.productId());
                if (level == null) {
                    throw InventoryErrors.productNotFound();
                }
                long total = claimed.merge(line.productId(), (long) line.quantity(), Long::sum);
                if (total > level.available()) {
                    throw InventoryErrors.insufficientStock(line.productId(), total, level.available());
                }
            }
            // Phase 2: nothing failed, apply everything (still under the same lock).
            for (StockLine line : copy) {
                levels.get(line.productId()).reserved += line.quantity();
            }
            reservations.put(orderId, new Reservation(copy));
        }
    }

    /**
     * Commits the reservation of a shipped order: {@code onHand -= q} and {@code reserved -= q} for each line.
     *
     * @param orderId the shipped order
     * @return {@code true} when an ACTIVE reservation was committed; {@code false} when there is none or it is
     *         already committed or released (nothing changes)
     */
    public boolean commit(String orderId) {
        synchronized (lock) {
            Reservation reservation = reservations.get(orderId);
            if (reservation == null || reservation.state != State.ACTIVE) {
                return false;
            }
            for (StockLine line : reservation.lines) {
                Level level = levels.get(line.productId());
                level.onHand -= line.quantity();
                level.reserved -= line.quantity();
            }
            reservation.state = State.COMMITTED;
            return true;
        }
    }

    /**
     * Releases the reservation of a cancelled order: {@code reserved -= q} for each line, {@code onHand} unchanged.
     *
     * @param orderId the cancelled order
     * @return {@code true} when an ACTIVE reservation was released; {@code false} when there is none or it is already
     *         committed or released (nothing changes)
     */
    public boolean release(String orderId) {
        synchronized (lock) {
            Reservation reservation = reservations.get(orderId);
            if (reservation == null || reservation.state != State.ACTIVE) {
                return false;
            }
            for (StockLine line : reservation.lines) {
                levels.get(line.productId()).reserved -= line.quantity();
            }
            reservation.state = State.RELEASED;
            return true;
        }
    }

    /** Counts one event that this module ignored (duplicate event id, or a reservation no longer applicable). */
    public void recordDuplicateIgnored() {
        synchronized (lock) {
            duplicatesIgnored++;
        }
    }

    @Override
    public long duplicateEventsIgnored() {
        synchronized (lock) {
            return duplicatesIgnored;
        }
    }

    /** Restores the fixture stock, forgets every reservation and zeroes the counter (lab reset). */
    @Override
    public void reset() {
        synchronized (lock) {
            reservations.clear();
            duplicatesIgnored = 0;
            loadFixture();
        }
    }

    private void loadFixture() {
        synchronized (lock) {
            levels.clear();
            for (Map.Entry<String, Integer> entry : Fixture.INITIAL_STOCK.entrySet()) {
                levels.put(entry.getKey(), new Level(entry.getValue()));
            }
        }
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/inventory/internal/InventoryErrors.java`

`````java
package com.senior.ordertown.inventory.internal;

import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;

/**
 * Module internal (inventory): the single place where the inventory module words its business errors.
 *
 * <p>Role: factory of {@link DomainException}s, so that one error code carries one message text inside the module
 * (the store and the controller both use it).
 */
public final class InventoryErrors {

    private InventoryErrors() {
    }

    /**
     * An unknown product.
     *
     * @return 404 kind, code {@code product_not_found}
     */
    public static DomainException productNotFound() {
        return new DomainException(ErrorKind.NOT_FOUND, "product_not_found", "product not found");
    }

    /**
     * A line that cannot be reserved.
     *
     * @param productId the product of the failing line
     * @param requested the quantity requested for that product (cumulative within the call)
     * @param available the units still available
     * @return 422 kind, code {@code insufficient_stock}
     */
    public static DomainException insufficientStock(String productId, long requested, int available) {
        return new DomainException(ErrorKind.UNPROCESSABLE, "insufficient_stock",
                "insufficient stock for " + productId + ": requested " + requested + ", available " + available);
    }

    /**
     * A reservation without lines (defensive: ordering never sends one).
     *
     * @return 422 kind, code {@code invalid_lines}
     */
    public static DomainException noLines() {
        return new DomainException(ErrorKind.UNPROCESSABLE, "invalid_lines", "a reservation needs at least one line");
    }

    /**
     * A line with a quantity below one (defensive: ordering validates the range before it reserves).
     *
     * @param productId the product of the failing line
     * @return 422 kind, code {@code invalid_quantity}
     */
    public static DomainException badQuantity(String productId) {
        return new DomainException(ErrorKind.UNPROCESSABLE, "invalid_quantity",
                "quantity of " + productId + " must be at least 1");
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/inventory/internal/InventorySubscriber.java`

`````java
package com.senior.ordertown.inventory.internal;

import java.util.HashSet;
import java.util.Set;
import java.util.function.BooleanSupplier;

import org.springframework.stereotype.Component;

import com.senior.ordertown.shared.EventEnvelope;
import com.senior.ordertown.shared.EventSubscriber;
import com.senior.ordertown.shared.OrderCancelled;
import com.senior.ordertown.shared.OrderShipped;
import com.senior.ordertown.shared.Resettable;

/**
 * Module internal (inventory): the idempotent consumer that keeps stock in step with the order lifecycle.
 *
 * <p>Role: {@link EventSubscriber} named {@code inventory}. It receives every envelope and handles two types:
 * {@code OrderShipped} commits the reservation of that order, {@code OrderCancelled} releases it.
 *
 * <p>Idempotence has TWO keys, because the bus may deliver the same event twice (lab redelivery) and because two
 * different events can concern the same order:
 * <ol>
 *   <li>the event id: an envelope already applied is ignored and counted;</li>
 *   <li>the reservation state: commit and release only act on an ACTIVE reservation, so a shipped order that is
 *       "cancelled" late, or the reverse, changes nothing and is counted.</li>
 * </ol>
 * An event id is remembered only AFTER it was applied, so a delivery that failed before this code ran (the injected
 * failure is thrown by the bus) can still be redelivered and applied later. Lab reset clears the remembered ids.
 */
@Component
public class InventorySubscriber implements EventSubscriber, Resettable {

    private final InMemoryInventory inventory;
    private final Set<String> processed = new HashSet<>();

    /**
     * Creates the subscriber.
     *
     * @param inventory the module's own store (same module, so the concrete class is allowed)
     */
    public InventorySubscriber(InMemoryInventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public String name() {
        return "inventory";
    }

    @Override
    public synchronized void on(EventEnvelope envelope) {
        switch (envelope.payload()) {
            case OrderShipped shipped -> apply(envelope.eventId(), () -> inventory.commit(shipped.orderId()));
            case OrderCancelled cancelled -> apply(envelope.eventId(), () -> inventory.release(cancelled.orderId()));
            default -> {
                // every other event type is not this module's business
            }
        }
    }

    /** Forgets the processed event ids (lab reset); the counter lives in the store and is reset there. */
    @Override
    public synchronized void reset() {
        processed.clear();
    }

    private void apply(String eventId, BooleanSupplier action) {
        if (processed.contains(eventId)) {
            inventory.recordDuplicateIgnored();
            return;
        }
        if (action.getAsBoolean()) {
            processed.add(eventId);
        } else {
            inventory.recordDuplicateIgnored();
        }
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/inventory/internal/web/InventoryController.java`

`````java
package com.senior.ordertown.inventory.internal.web;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.ordertown.inventory.InventoryApi;
import com.senior.ordertown.inventory.StockView;
import com.senior.ordertown.inventory.internal.InventoryErrors;
import com.senior.ordertown.shared.web.ApiJson;

/**
 * Module internal (inventory web): {@code GET /api/v1/stock} and {@code GET /api/v1/stock/{productId}}.
 *
 * <p>Role: HTTP adapter of the inventory module; it uses {@link InventoryApi} only. An unknown or malformed product id
 * is 404 {@code product_not_found}.
 */
@RestController
@RequestMapping("/api/v1")
public class InventoryController {

    private final InventoryApi inventory;

    /**
     * Creates the controller.
     *
     * @param inventory the inventory module API
     */
    public InventoryController(InventoryApi inventory) {
        this.inventory = inventory;
    }

    /**
     * Stock of every product.
     *
     * @return 200 {@code {"stock":[...]}} ordered by product id
     */
    @GetMapping("/stock")
    public ResponseEntity<String> list() {
        List<Map<String, Object>> items = new ArrayList<>();
        for (StockView stock : inventory.stockAll()) {
            items.add(stockJson(stock));
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("stock", items);
        return ok(ApiJson.write(body));
    }

    /**
     * Stock of one product.
     *
     * @param productId the product id from the path
     * @return 200 with the stock object, or (through the exception handler) 404 {@code product_not_found}
     */
    @GetMapping("/stock/{productId}")
    public ResponseEntity<String> get(@PathVariable("productId") String productId) {
        StockView stock = inventory.stock(productId).orElseThrow(InventoryErrors::productNotFound);
        return ok(ApiJson.write(stockJson(stock)));
    }

    /** The contract shape of one stock entry: {@code productId, onHand, reserved, available}. */
    static Map<String, Object> stockJson(StockView stock) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("productId", stock.productId());
        json.put("onHand", stock.onHand());
        json.put("reserved", stock.reserved());
        json.put("available", stock.available());
        return json;
    }

    private static ResponseEntity<String> ok(String json) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(json);
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/ordering/OrderLineView.java`

`````java
package com.senior.ordertown.ordering;

/**
 * Module API (ordering): one priced line of an order.
 *
 * <p>Role: published type of the {@code ordering} module.
 *
 * @param productId      the product id
 * @param quantity       the ordered quantity, 1..100
 * @param unitPriceMinor the unit price at the time of ordering, minor units
 * @param lineTotalMinor {@code quantity * unitPriceMinor}
 */
public record OrderLineView(String productId, int quantity, long unitPriceMinor, long lineTotalMinor) {
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/ordering/OrderView.java`

`````java
package com.senior.ordertown.ordering;

import java.util.List;

/**
 * Module API (ordering): an immutable snapshot of an order.
 *
 * <p>Role: published type of the {@code ordering} module. The status is a plain string (one of {@code CONFIRMED},
 * {@code INVOICED}, {@code SHIPPED}, {@code CANCELLED}) so that no other module needs the internal status enum.
 *
 * @param orderId    the id, {@code ORD-} plus six digits
 * @param customerId the customer id
 * @param status     the lifecycle state at the time the snapshot was taken
 * @param lines      the priced lines in the order they were placed
 * @param totalMinor the sum of the line totals (no tax)
 * @param createdAt  UTC ISO-8601 timestamp with seconds
 */
public record OrderView(String orderId, String customerId, String status, List<OrderLineView> lines,
                        long totalMinor, String createdAt) {
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/ordering/OrderingApi.java`

`````java
package com.senior.ordertown.ordering;

import java.util.List;
import java.util.Optional;

/**
 * Module API (ordering): placing, reading and cancelling orders.
 *
 * <p>Role: published interface of the {@code ordering} module. The platform (lab and consistency report) and the web
 * layer use it; other business modules never call it, they learn about orders through domain events only.
 */
public interface OrderingApi {

    /**
     * Places an order: validates the lines ({@code invalid_lines}, then {@code invalid_quantity}), prices them through
     * the catalog API, reserves stock through the inventory API, stores the order as {@code CONFIRMED} and publishes
     * {@code OrderConfirmed}.
     *
     * @param command the order to place
     * @return the CURRENT view of the order, read after the synchronous event delivery finished (so normally
     *         {@code SHIPPED}, or an earlier state when a downstream subscriber failed)
     * @throws com.senior.ordertown.shared.DomainException for {@code invalid_lines}, {@code invalid_quantity},
     *         {@code product_not_found} and {@code insufficient_stock}
     */
    OrderView place(PlaceOrderCommand command);

    /**
     * One order.
     *
     * @param orderId the order id
     * @return the order, or empty when unknown
     */
    Optional<OrderView> find(String orderId);

    /**
     * All orders.
     *
     * @return the orders ordered by order id
     */
    List<OrderView> list();

    /**
     * Cancels a {@code CONFIRMED} order and publishes {@code OrderCancelled} (with the lines, so inventory can release).
     *
     * @param orderId the order id
     * @return the CURRENT view after delivery ({@code CANCELLED})
     * @throws com.senior.ordertown.shared.DomainException {@code NOT_FOUND order_not_found}, or
     *         {@code CONFLICT invalid_transition} when the order is not {@code CONFIRMED}
     */
    OrderView cancel(String orderId);

    /**
     * Number of events the ordering module ignored (duplicates and events that would be an invalid transition).
     *
     * @return the counter (reset by a lab reset)
     */
    long duplicateEventsIgnored();
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/ordering/PlaceOrderCommand.java`

`````java
package com.senior.ordertown.ordering;

import java.util.List;

import com.senior.ordertown.shared.StockLine;

/**
 * Module API (ordering): the command to place an order.
 *
 * <p>Role: published type of the {@code ordering} module. It carries already shape-checked input (the web layer parsed
 * and pattern-checked the ids); the business validation (line count, quantity range) belongs to {@code place}.
 *
 * @param customerId the customer id
 * @param lines      the requested lines, as shared-kernel stock lines
 */
public record PlaceOrderCommand(String customerId, List<StockLine> lines) {
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/ordering/internal/InMemoryOrderStore.java`

`````java
package com.senior.ordertown.ordering.internal;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

import org.springframework.stereotype.Component;

import com.senior.ordertown.ordering.OrderView;
import com.senior.ordertown.shared.Resettable;
import com.senior.ordertown.shared.StockLine;

/**
 * Module internal (ordering): the module-private, thread-safe order store.
 *
 * <p>Role: owner of all order state. ONE lock guards the map, every {@link Order} inside it and the ignored-events
 * counter. Mutable {@link Order} objects never leave the store: callers get immutable {@link OrderView} snapshots, and
 * a state change goes through {@link #moveTo(String, OrderStatus)}, which decides and applies atomically, so two
 * concurrent cancels (or a cancel racing a late event) have exactly one winner.
 */
@Component
public class InMemoryOrderStore implements Resettable {

    /** The result of a requested transition. */
    public enum Outcome {
        /** The state machine allowed the move and it was applied. */
        APPLIED,
        /** The order exists but the move is not allowed from its current state; nothing changed. */
        REJECTED,
        /** There is no such order; nothing changed. */
        UNKNOWN_ORDER
    }

    /**
     * Outcome of {@link #moveTo(String, OrderStatus)}.
     *
     * @param outcome what happened
     * @param view    the snapshot AFTER the attempt (the current state also for REJECTED), or {@code null} for
     *                {@link Outcome#UNKNOWN_ORDER}
     * @param stockLines the order's lines as stock lines (empty for UNKNOWN_ORDER), what an event about it carries
     */
    public record Move(Outcome outcome, OrderView view, List<StockLine> stockLines) {
    }

    private final Object lock = new Object();
    private final Map<String, Order> orders = new TreeMap<>();
    private long duplicatesIgnored;

    /**
     * Stores a new order.
     *
     * @param order the order (its id must be new)
     * @throws IllegalStateException when an order with that id exists
     */
    public void add(Order order) {
        Objects.requireNonNull(order, "order");
        synchronized (lock) {
            if (orders.putIfAbsent(order.orderId(), order) != null) {
                throw new IllegalStateException("duplicate order id " + order.orderId());
            }
        }
    }

    /**
     * Reads one order.
     *
     * @param orderId the id (any text)
     * @return a snapshot, or empty
     */
    public Optional<OrderView> find(String orderId) {
        synchronized (lock) {
            Order order = orderId == null ? null : orders.get(orderId);
            return order == null ? Optional.empty() : Optional.of(order.toView());
        }
    }

    /**
     * Reads all orders.
     *
     * @return snapshots ordered by order id
     */
    public List<OrderView> list() {
        synchronized (lock) {
            List<OrderView> result = new ArrayList<>();
            for (Order order : orders.values()) {
                result.add(order.toView());
            }
            return List.copyOf(result);
        }
    }

    /**
     * Asks the order's state machine to move to {@code target}, atomically.
     *
     * @param orderId the order id
     * @param target  the wanted state
     * @return what happened, with the snapshot after the attempt
     */
    public Move moveTo(String orderId, OrderStatus target) {
        synchronized (lock) {
            Order order = orderId == null ? null : orders.get(orderId);
            if (order == null) {
                return new Move(Outcome.UNKNOWN_ORDER, null, List.of());
            }
            boolean moved = order.moveTo(target);
            return new Move(moved ? Outcome.APPLIED : Outcome.REJECTED, order.toView(), order.stockLines());
        }
    }

    /** Counts one event the ordering module ignored (duplicate id or invalid transition). */
    public void recordDuplicateIgnored() {
        synchronized (lock) {
            duplicatesIgnored++;
        }
    }

    /**
     * The ignored-events counter.
     *
     * @return the number of ignored events since the last reset
     */
    public long duplicateEventsIgnored() {
        synchronized (lock) {
            return duplicatesIgnored;
        }
    }

    /** Deletes every order and zeroes the counter (lab reset). */
    @Override
    public void reset() {
        synchronized (lock) {
            orders.clear();
            duplicatesIgnored = 0;
        }
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/ordering/internal/Order.java`

`````java
package com.senior.ordertown.ordering.internal;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.senior.ordertown.ordering.OrderLineView;
import com.senior.ordertown.ordering.OrderView;
import com.senior.ordertown.shared.StockLine;

/**
 * Module internal (ordering): the order aggregate, owner of the state machine and of the invariants.
 *
 * <p>Role: domain object. Invariants enforced at creation: customer id, id and timestamp present, at least one line,
 * every quantity at least 1, every line total equal to {@code quantity * unitPrice}, and the order total computed here
 * as the sum of the line totals (so nobody can hand in an inconsistent total). The status only changes through
 * {@link #moveTo(OrderStatus)}, which consults {@link OrderStatus#canMoveTo(OrderStatus)}.
 *
 * <p>NOT thread-safe on its own: it is only ever touched inside {@link InMemoryOrderStore}, whose lock guards it;
 * outside the store only immutable {@link OrderView} snapshots travel.
 */
public final class Order {

    private final String orderId;
    private final String customerId;
    private final List<OrderLineView> lines;
    private final long totalMinor;
    private final String createdAt;
    private OrderStatus status = OrderStatus.CONFIRMED;

    private Order(String orderId, String customerId, List<OrderLineView> lines, long totalMinor, String createdAt) {
        this.orderId = orderId;
        this.customerId = customerId;
        this.lines = lines;
        this.totalMinor = totalMinor;
        this.createdAt = createdAt;
    }

    /**
     * Prices one line with exact arithmetic.
     *
     * @param productId      the product
     * @param quantity       the quantity
     * @param unitPriceMinor the unit price in minor units
     * @return the line with {@code lineTotalMinor = quantity * unitPriceMinor}
     * @throws ArithmeticException when the product overflows a long
     */
    public static OrderLineView line(String productId, int quantity, long unitPriceMinor) {
        return new OrderLineView(productId, quantity, unitPriceMinor, Math.multiplyExact((long) quantity, unitPriceMinor));
    }

    /**
     * Creates a new order in state {@code CONFIRMED}.
     *
     * @param orderId    the order id
     * @param customerId the customer id
     * @param lines      the priced lines (at least one)
     * @param createdAt  the creation timestamp text
     * @return the aggregate
     * @throws IllegalArgumentException when an invariant is violated
     */
    public static Order confirmed(String orderId, String customerId, List<OrderLineView> lines, String createdAt) {
        Objects.requireNonNull(orderId, "orderId");
        Objects.requireNonNull(customerId, "customerId");
        Objects.requireNonNull(createdAt, "createdAt");
        List<OrderLineView> copy = List.copyOf(Objects.requireNonNull(lines, "lines"));
        if (copy.isEmpty()) {
            throw new IllegalArgumentException("an order needs at least one line");
        }
        long total = 0;
        for (OrderLineView line : copy) {
            if (line.quantity() < 1) {
                throw new IllegalArgumentException("quantity must be at least 1 for " + line.productId());
            }
            if (line.lineTotalMinor() != Math.multiplyExact((long) line.quantity(), line.unitPriceMinor())) {
                throw new IllegalArgumentException("line total does not match quantity * unit price for " + line.productId());
            }
            total = Math.addExact(total, line.lineTotalMinor());
        }
        return new Order(orderId, customerId, copy, total, createdAt);
    }

    /**
     * Moves the order to {@code target} if the state machine allows it; otherwise leaves it untouched.
     *
     * @param target the wanted state
     * @return {@code true} when the status changed, {@code false} when the transition is invalid
     */
    public boolean moveTo(OrderStatus target) {
        if (!status.canMoveTo(target)) {
            return false;
        }
        status = target;
        return true;
    }

    /** @return the order id */
    public String orderId() {
        return orderId;
    }

    /** @return the current state */
    public OrderStatus status() {
        return status;
    }

    /** @return the sum of the line totals (no tax) */
    public long totalMinor() {
        return totalMinor;
    }

    /** @return the lines as shared-kernel stock lines (what an event or a reservation carries) */
    public List<StockLine> stockLines() {
        List<StockLine> result = new ArrayList<>();
        for (OrderLineView line : lines) {
            result.add(new StockLine(line.productId(), line.quantity()));
        }
        return List.copyOf(result);
    }

    /** @return an immutable snapshot of the current state */
    public OrderView toView() {
        return new OrderView(orderId, customerId, status.name(), lines, totalMinor, createdAt);
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderErrors.java`

`````java
package com.senior.ordertown.ordering.internal;

import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;

/**
 * Module internal (ordering): the single place where the ordering module words its business errors.
 *
 * <p>Role: factory of {@link DomainException}s, so one error code carries one message text inside the module (the
 * service and the controller both use it).
 */
public final class OrderErrors {

    private OrderErrors() {
    }

    /**
     * Unknown order id (also an id that does not match the id pattern).
     *
     * @return 404 kind, code {@code order_not_found}
     */
    public static DomainException orderNotFound() {
        return new DomainException(ErrorKind.NOT_FOUND, "order_not_found", "order not found");
    }

    /**
     * A cancel of an order that is not CONFIRMED.
     *
     * @param orderId the order
     * @param status  its current state
     * @return 409 kind, code {@code invalid_transition}
     */
    public static DomainException cannotCancel(String orderId, String status) {
        return new DomainException(ErrorKind.CONFLICT, "invalid_transition",
                "order " + orderId + " is " + status + ", only a CONFIRMED order can be cancelled");
    }

    /**
     * No lines, too many lines, a null line, or the same product twice.
     *
     * @param reason what is wrong
     * @return 422 kind, code {@code invalid_lines}
     */
    public static DomainException invalidLines(String reason) {
        return new DomainException(ErrorKind.UNPROCESSABLE, "invalid_lines", reason);
    }

    /**
     * A quantity outside 1..100.
     *
     * @param productId the product of the first bad line
     * @param quantity  the offending quantity
     * @return 422 kind, code {@code invalid_quantity}
     */
    public static DomainException invalidQuantity(String productId, int quantity) {
        return new DomainException(ErrorKind.UNPROCESSABLE, "invalid_quantity",
                "quantity of " + productId + " must be between 1 and 100, got " + quantity);
    }

    /**
     * A product the catalog does not know.
     *
     * @param productId the first unknown product, in line order
     * @return 404 kind, code {@code product_not_found}
     */
    public static DomainException unknownProduct(String productId) {
        return new DomainException(ErrorKind.NOT_FOUND, "product_not_found", "unknown product " + productId);
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderIdSequence.java`

`````java
package com.senior.ordertown.ordering.internal;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.stereotype.Component;

import com.senior.ordertown.shared.Resettable;

/**
 * Module internal (ordering): the order id generator, {@code ORD-} plus six digits starting at 000001.
 *
 * <p>Role: sequence owned by the ordering module. A lab reset restarts it, so it is {@link Resettable}. An id is
 * burned when an order is rejected after the id was drawn (documented limitation 16 of the brief); the sequence never
 * hands out the same id twice, also under concurrency.
 */
@Component
public class OrderIdSequence implements Resettable {

    private static final int MAX = 999_999;

    private final AtomicInteger counter = new AtomicInteger();

    /**
     * Draws the next id.
     *
     * @return {@code ORD-000001}, {@code ORD-000002}, ...
     * @throws IllegalStateException when the six-digit range is exhausted
     */
    public String next() {
        int value = counter.incrementAndGet();
        if (value > MAX) {
            throw new IllegalStateException("order id range exhausted");
        }
        return String.format(Locale.ROOT, "ORD-%06d", value);
    }

    /** Restarts the sequence at 000001 (lab reset). */
    @Override
    public void reset() {
        counter.set(0);
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderService.java`

`````java
package com.senior.ordertown.ordering.internal;

import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.senior.ordertown.catalog.CatalogApi;
import com.senior.ordertown.catalog.ProductView;
import com.senior.ordertown.inventory.InventoryApi;
import com.senior.ordertown.ordering.OrderLineView;
import com.senior.ordertown.ordering.OrderView;
import com.senior.ordertown.ordering.OrderingApi;
import com.senior.ordertown.ordering.PlaceOrderCommand;
import com.senior.ordertown.shared.EventPublisher;
import com.senior.ordertown.shared.OrderCancelled;
import com.senior.ordertown.shared.OrderConfirmed;
import com.senior.ordertown.shared.StockLine;

/**
 * Module internal (ordering): the application service behind {@link OrderingApi}.
 *
 * <p>Role: orchestrates an order. It is the only class that may call other modules, and only through the two allowed
 * synchronous edges: {@link CatalogApi} (product and price) and {@link InventoryApi} (reservation). Everything that
 * happens after the order is confirmed (invoice, shipment, stock commit) is reached through
 * {@link EventPublisher}, never by a call.
 *
 * <p>{@code place} order of work, which is also the order of the contract's error checks after the JSON shape:
 * <ol>
 *   <li>{@code invalid_lines} (none, more than 5, a null line, the same product twice);</li>
 *   <li>{@code invalid_quantity} (the first line outside 1..100 decides);</li>
 *   <li>{@code product_not_found} (the first unknown product in line order);</li>
 *   <li>draw the order id, then reserve stock (all or nothing; {@code insufficient_stock} names the first failing
 *       line; a failed reservation stores and publishes nothing, but the id is burned);</li>
 *   <li>store the order as CONFIRMED and publish {@code OrderConfirmed};</li>
 *   <li>re-read the order and return THAT view: the bus delivers synchronously, so by now the order may already be
 *       INVOICED or SHIPPED (or still CONFIRMED when a subscriber failed).</li>
 * </ol>
 */
@Service
public class OrderService implements OrderingApi {

    static final int MAX_LINES = 5;
    static final int MIN_QUANTITY = 1;
    static final int MAX_QUANTITY = 100;

    private final CatalogApi catalog;
    private final InventoryApi inventory;
    private final EventPublisher publisher;
    private final OrderIdSequence ids;
    private final InMemoryOrderStore store;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param catalog   the catalog module API
     * @param inventory the inventory module API
     * @param publisher the event publisher port of the shared kernel
     * @param ids       the order id sequence
     * @param store     the module's order store
     * @param clock     the injected clock (UTC timestamps, seconds)
     */
    public OrderService(CatalogApi catalog, InventoryApi inventory, EventPublisher publisher,
                        OrderIdSequence ids, InMemoryOrderStore store, Clock clock) {
        this.catalog = catalog;
        this.inventory = inventory;
        this.publisher = publisher;
        this.ids = ids;
        this.store = store;
        this.clock = clock;
    }

    @Override
    public OrderView place(PlaceOrderCommand command) {
        Objects.requireNonNull(command, "command");
        List<StockLine> lines = validateLines(command.lines());
        List<OrderLineView> priced = priceLines(lines);

        String orderId = ids.next();
        // Build (and thereby validate) the aggregate BEFORE reserving, so that no failure after the reservation can
        // leave stock held for an order that was never stored.
        Order order = Order.confirmed(orderId, command.customerId(), priced, createdAt());
        inventory.reserve(orderId, lines);
        store.add(order);
        publisher.publish(new OrderConfirmed(orderId, command.customerId(), lines, order.totalMinor()));

        // Read again: synchronous delivery may have moved the order on (INVOICED, SHIPPED) before publish returned.
        return store.find(orderId)
                .orElseThrow(() -> new IllegalStateException("order vanished after publish: " + orderId));
    }

    @Override
    public Optional<OrderView> find(String orderId) {
        return store.find(orderId);
    }

    @Override
    public List<OrderView> list() {
        return store.list();
    }

    @Override
    public OrderView cancel(String orderId) {
        InMemoryOrderStore.Move move = store.moveTo(orderId, OrderStatus.CANCELLED);
        switch (move.outcome()) {
            case UNKNOWN_ORDER -> throw OrderErrors.orderNotFound();
            case REJECTED -> throw OrderErrors.cannotCancel(orderId, move.view().status());
            case APPLIED -> publisher.publish(new OrderCancelled(orderId, move.stockLines()));
        }
        return store.find(orderId)
                .orElseThrow(() -> new IllegalStateException("order vanished after publish: " + orderId));
    }

    @Override
    public long duplicateEventsIgnored() {
        return store.duplicateEventsIgnored();
    }

    private static List<StockLine> validateLines(List<StockLine> lines) {
        if (lines == null || lines.isEmpty()) {
            throw OrderErrors.invalidLines("an order needs at least one line");
        }
        if (lines.size() > MAX_LINES) {
            throw OrderErrors.invalidLines("an order has at most " + MAX_LINES + " lines");
        }
        Set<String> seen = new HashSet<>();
        for (StockLine line : lines) {
            if (line == null || line.productId() == null) {
                throw OrderErrors.invalidLines("a line needs a product id");
            }
            if (!seen.add(line.productId())) {
                throw OrderErrors.invalidLines("product " + line.productId() + " appears more than once");
            }
        }
        for (StockLine line : lines) {
            if (line.quantity() < MIN_QUANTITY || line.quantity() > MAX_QUANTITY) {
                throw OrderErrors.invalidQuantity(line.productId(), line.quantity());
            }
        }
        return List.copyOf(lines);
    }

    private List<OrderLineView> priceLines(List<StockLine> lines) {
        List<OrderLineView> priced = new ArrayList<>();
        for (StockLine line : lines) {
            ProductView product = catalog.find(line.productId())
                    .orElseThrow(() -> OrderErrors.unknownProduct(line.productId()));
            priced.add(Order.line(line.productId(), line.quantity(), product.priceMinor()));
        }
        return priced;
    }

    private String createdAt() {
        return DateTimeFormatter.ISO_INSTANT.format(clock.instant().truncatedTo(ChronoUnit.SECONDS));
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderStatus.java`

`````java
package com.senior.ordertown.ordering.internal;

/**
 * Module internal (ordering): the lifecycle states of an order and the ONE table of allowed transitions.
 *
 * <pre>
 *   CONFIRMED --> INVOICED --> SHIPPED
 *       |
 *       +-----> CANCELLED
 * </pre>
 *
 * <p>Role: the state machine's rule table. Everything else (the cancel endpoint, the event subscriber) asks
 * {@link #canMoveTo(OrderStatus)} instead of repeating the rules, so a late or duplicate event can never move an order
 * backwards or out of {@code CANCELLED}. {@code SHIPPED} and {@code CANCELLED} are terminal.
 */
public enum OrderStatus {

    /** Stock is reserved and {@code OrderConfirmed} was published. */
    CONFIRMED,
    /** The invoice was issued. */
    INVOICED,
    /** The shipment was created (terminal). */
    SHIPPED,
    /** The order was cancelled while CONFIRMED (terminal). */
    CANCELLED;

    /**
     * Whether the order may move from this state to {@code next}.
     *
     * @param next the target state
     * @return {@code true} only for CONFIRMED to INVOICED, CONFIRMED to CANCELLED and INVOICED to SHIPPED
     */
    public boolean canMoveTo(OrderStatus next) {
        return switch (this) {
            case CONFIRMED -> next == INVOICED || next == CANCELLED;
            case INVOICED -> next == SHIPPED;
            case SHIPPED, CANCELLED -> false;
        };
    }

    /**
     * Whether no transition leaves this state.
     *
     * @return {@code true} for SHIPPED and CANCELLED
     */
    public boolean isTerminal() {
        return this == SHIPPED || this == CANCELLED;
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderSubscriber.java`

`````java
package com.senior.ordertown.ordering.internal;

import java.util.HashSet;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.senior.ordertown.shared.EventEnvelope;
import com.senior.ordertown.shared.EventSubscriber;
import com.senior.ordertown.shared.InvoiceIssued;
import com.senior.ordertown.shared.OrderShipped;
import com.senior.ordertown.shared.Resettable;

/**
 * Module internal (ordering): the idempotent consumer that moves an order forward when billing and fulfilment report.
 *
 * <p>Role: {@link EventSubscriber} named {@code ordering}. {@code InvoiceIssued} asks for INVOICED, {@code OrderShipped}
 * asks for SHIPPED. The state machine decides ({@link InMemoryOrderStore#moveTo}); an event whose transition is
 * invalid (a duplicate, a late event after CANCELLED, an event that would move the order backwards, an unknown order)
 * is IGNORED and counted in {@code duplicateEventsIgnored}, never applied.
 *
 * <p>Two keys make it idempotent: the event id (an envelope already applied is ignored and counted) and the order
 * state (above). An event id is remembered only after the transition was APPLIED, so an event that arrived too early
 * can still take effect when it is redelivered after the missing predecessor. Lab reset clears the remembered ids.
 */
@Component
public class OrderSubscriber implements EventSubscriber, Resettable {

    private final InMemoryOrderStore store;
    private final Set<String> processed = new HashSet<>();

    /**
     * Creates the subscriber.
     *
     * @param store the module's own store (same module, so the concrete class is allowed)
     */
    public OrderSubscriber(InMemoryOrderStore store) {
        this.store = store;
    }

    @Override
    public String name() {
        return "ordering";
    }

    @Override
    public synchronized void on(EventEnvelope envelope) {
        switch (envelope.payload()) {
            case InvoiceIssued invoiced -> apply(envelope.eventId(), invoiced.orderId(), OrderStatus.INVOICED);
            case OrderShipped shipped -> apply(envelope.eventId(), shipped.orderId(), OrderStatus.SHIPPED);
            default -> {
                // other event types do not concern the order state
            }
        }
    }

    /** Forgets the processed event ids (lab reset); the counter lives in the store and is reset there. */
    @Override
    public synchronized void reset() {
        processed.clear();
    }

    private void apply(String eventId, String orderId, OrderStatus target) {
        if (processed.contains(eventId)) {
            store.recordDuplicateIgnored();
            return;
        }
        InMemoryOrderStore.Move move = store.moveTo(orderId, target);
        if (move.outcome() == InMemoryOrderStore.Outcome.APPLIED) {
            processed.add(eventId);
        } else {
            store.recordDuplicateIgnored();
        }
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/ordering/internal/web/OrderController.java`

`````java
package com.senior.ordertown.ordering.internal.web;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.ordertown.ordering.OrderLineView;
import com.senior.ordertown.ordering.OrderView;
import com.senior.ordertown.ordering.OrderingApi;
import com.senior.ordertown.ordering.PlaceOrderCommand;
import com.senior.ordertown.ordering.internal.OrderErrors;
import com.senior.ordertown.shared.Fixture;
import com.senior.ordertown.shared.web.ApiJson;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Module internal (ordering web): the order endpoints under {@code /api/v1}.
 *
 * <p>Role: HTTP adapter of the ordering module. It talks to the module through {@link OrderingApi} only. Check order of
 * {@code POST /orders}: media type (415 {@code unsupported_media_type}), then body shape (400 {@code invalid_request},
 * see {@link OrderRequestParser}), then the business checks inside {@code OrderingApi.place}. The body is read by hand
 * and parsed with the strict {@link ApiJson} reader, never by Spring's converter, so duplicate properties, trailing
 * tokens and wrong types cannot slip through. Responses are {@code ResponseEntity<String>} built from maps in contract
 * field order. Business failures are thrown as {@code DomainException} and mapped by the platform's exception handler.
 */
@RestController
@RequestMapping("/api/v1")
public class OrderController {

    private final OrderingApi ordering;

    /**
     * Creates the controller.
     *
     * @param ordering the ordering module API
     */
    public OrderController(OrderingApi ordering) {
        this.ordering = ordering;
    }

    /**
     * Places an order.
     *
     * @param request the servlet request (media type and body are read here, strictly)
     * @return 201 with the order as it is AFTER synchronous event delivery, or 415
     * @throws IOException                       when the body stream cannot be read
     * @throws HttpMediaTypeNotSupportedException for a media type other than JSON in UTF-8 (the platform handler answers
     *                                            415 {@code unsupported_media_type})
     */
    @PostMapping("/orders")
    public ResponseEntity<String> place(HttpServletRequest request) throws IOException, HttpMediaTypeNotSupportedException {
        ApiJson.requireJsonUtf8(request.getContentType());
        PlaceOrderCommand command = OrderRequestParser.parse(OrderRequestParser.readBody(request.getInputStream()));
        return json(HttpStatus.CREATED, ApiJson.write(orderJson(ordering.place(command))));
    }

    /**
     * One order.
     *
     * @param id the order id from the path
     * @return 200 with the order, or (through the exception handler) 404 {@code order_not_found}
     */
    @GetMapping("/orders/{id}")
    public ResponseEntity<String> get(@PathVariable("id") String id) {
        OrderView order = ordering.find(id).orElseThrow(OrderErrors::orderNotFound);
        return json(HttpStatus.OK, ApiJson.write(orderJson(order)));
    }

    /**
     * All orders.
     *
     * @return 200 {@code {"orders":[...]}} ordered by order id
     */
    @GetMapping("/orders")
    public ResponseEntity<String> list() {
        List<Map<String, Object>> items = new ArrayList<>();
        for (OrderView order : ordering.list()) {
            items.add(orderJson(order));
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("orders", items);
        return json(HttpStatus.OK, ApiJson.write(body));
    }

    /**
     * Cancels a CONFIRMED order (no request body is read).
     *
     * @param id the order id from the path
     * @return 200 with the order (CANCELLED), or 404 {@code order_not_found} / 409 {@code invalid_transition}
     */
    @PostMapping("/orders/{id}/cancel")
    public ResponseEntity<String> cancel(@PathVariable("id") String id) {
        return json(HttpStatus.OK, ApiJson.write(orderJson(ordering.cancel(id))));
    }

    /** The contract shape of one order: {@code orderId, customerId, status, lines, totalMinor, currency, createdAt}. */
    static Map<String, Object> orderJson(OrderView order) {
        List<Map<String, Object>> lines = new ArrayList<>();
        for (OrderLineView line : order.lines()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("productId", line.productId());
            item.put("quantity", line.quantity());
            item.put("unitPriceMinor", line.unitPriceMinor());
            item.put("lineTotalMinor", line.lineTotalMinor());
            lines.add(item);
        }
        Map<String, Object> node = new LinkedHashMap<>();
        node.put("orderId", order.orderId());
        node.put("customerId", order.customerId());
        node.put("status", order.status());
        node.put("lines", lines);
        node.put("totalMinor", order.totalMinor());
        node.put("currency", Fixture.CURRENCY);
        node.put("createdAt", order.createdAt());
        return node;
    }

    private static ResponseEntity<String> json(HttpStatus status, String body) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(body);
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/ordering/internal/web/OrderRequestParser.java`

`````java
package com.senior.ordertown.ordering.internal.web;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import com.senior.ordertown.ordering.PlaceOrderCommand;
import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;
import com.senior.ordertown.shared.StockLine;
import com.senior.ordertown.shared.web.ApiJson;

import tools.jackson.databind.JsonNode;

/**
 * Module internal (ordering web): strict reading of the {@code POST /api/v1/orders} request, as plain static methods
 * (no Spring types, so it is unit-tested without a context).
 *
 * <p>Check order: the media type is judged by the controller first ({@code ApiJson.requireJsonUtf8}); then the body is
 * read with a size limit ({@link #readBody}), decoded as strict UTF-8 and parsed by {@code ApiJson.parseObject}
 * (empty body, malformed JSON, trailing tokens, duplicate properties, non-object root); then the shape is checked
 * here: exactly the properties {@code customerId} and {@code lines}, each line exactly {@code productId} and
 * {@code quantity}, ids matching the id pattern, quantity an integral number that fits an int. Every violation is
 * 400 {@code invalid_request}. The business rules ({@code invalid_lines}, {@code invalid_quantity}) are NOT judged
 * here: they belong to {@code OrderService}, so the contract's check order is kept.
 */
final class OrderRequestParser {

    private static final Pattern ID = Pattern.compile("[A-Za-z0-9-]{1,32}");
    private static final Set<String> ORDER_FIELDS = Set.of("customerId", "lines");
    private static final Set<String> LINE_FIELDS = Set.of("productId", "quantity");

    private OrderRequestParser() {
    }

    /**
     * Reads the whole body, refusing more than {@link ApiJson#MAX_BODY_BYTES}.
     *
     * @param in the request stream
     * @return the bytes
     * @throws IOException     when the stream cannot be read
     * @throws DomainException 400 {@code invalid_request} when the body is too large
     */
    static byte[] readBody(InputStream in) throws IOException {
        byte[] bytes = in.readNBytes(ApiJson.MAX_BODY_BYTES + 1);
        if (bytes.length > ApiJson.MAX_BODY_BYTES) {
            throw invalidRequest("request body is too large");
        }
        return bytes;
    }

    /**
     * Parses and shape-checks an order request given as bytes (strict UTF-8, size limit and emptiness are checked by
     * {@code ApiJson}).
     *
     * @param body the raw body
     * @return the command (lines possibly empty or too many: the service judges that)
     * @throws DomainException 400 {@code invalid_request} for any violation
     */
    static PlaceOrderCommand parse(byte[] body) {
        return shape(ApiJson.parseObject(body));
    }

    /**
     * Parses and shape-checks an order request given as text.
     *
     * @param body the decoded body
     * @return the command
     * @throws DomainException 400 {@code invalid_request} for any violation
     */
    static PlaceOrderCommand parse(String body) {
        return shape(ApiJson.parseObject(body));
    }

    private static PlaceOrderCommand shape(JsonNode root) {
        ApiJson.requireOnlyFields(root, ORDER_FIELDS);
        String customerId = id(ApiJson.requiredText(root, "customerId"), "customerId");
        JsonNode lines = ApiJson.requiredArray(root, "lines");
        List<StockLine> parsed = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            JsonNode line = lines.get(i);
            if (!line.isObject()) {
                throw invalidRequest("every line must be an object");
            }
            ApiJson.requireOnlyFields(line, LINE_FIELDS);
            String productId = id(ApiJson.requiredText(line, "productId"), "productId");
            int quantity = ApiJson.requiredInt(line, "quantity");
            parsed.add(new StockLine(productId, quantity));
        }
        return new PlaceOrderCommand(customerId, List.copyOf(parsed));
    }

    private static String id(String value, String field) {
        if (!ID.matcher(value).matches()) {
            throw invalidRequest(field + " does not match the id pattern");
        }
        return value;
    }

    private static DomainException invalidRequest(String message) {
        return new DomainException(ErrorKind.INVALID, ApiJson.INVALID_REQUEST, message);
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/platform/bus/Delivery.java`

`````java
package com.senior.ordertown.platform.bus;

/**
 * Composition root (bus): the recorded outcome of delivering one event to one subscriber. The failure text is the
 * exception CLASS NAME only (never a message, which could quote data, and never a stack).
 *
 * @param subscriber the subscriber name
 * @param status     the outcome
 * @param error      the exception class name for a failure, otherwise null
 */
public record Delivery(String subscriber, Status status, String error) {

    /** The outcome of one delivery. */
    public enum Status {
        /** The subscriber handled (or deliberately ignored) the event without an exception. */
        DELIVERED,
        /** The subscriber, or the injected failure, threw. */
        FAILED
    }

    /**
     * Creates a successful record.
     *
     * @param subscriber the subscriber name
     * @return a {@code DELIVERED} record
     */
    public static Delivery delivered(String subscriber) {
        return new Delivery(subscriber, Status.DELIVERED, null);
    }

    /**
     * Creates a failure record.
     *
     * @param subscriber the subscriber name
     * @param error      the exception class name
     * @return a {@code FAILED} record
     */
    public static Delivery failed(String subscriber, String error) {
        return new Delivery(subscriber, Status.FAILED, error);
    }

    /**
     * Tells whether the delivery failed.
     *
     * @return true for {@code FAILED}
     */
    public boolean isFailed() {
        return status == Status.FAILED;
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/platform/bus/EventLog.java`

`````java
package com.senior.ordertown.platform.bus;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.senior.ordertown.shared.EventEnvelope;

/**
 * Composition root (bus): the bounded log of published envelopes with the latest delivery record per subscriber. It is what
 * makes lab redelivery possible and what {@code GET /lab/events} shows. At most {@value #MAX_EVENTS} envelopes are kept
 * (the oldest is dropped first), so a long running lab cannot grow without bound. In-memory only (known limitation 3: no
 * outbox, nothing survives a restart). Only the bus appends and records; the web layer reads snapshots.
 */
@Component
public class EventLog {

    /** The most envelopes kept. */
    public static final int MAX_EVENTS = 1000;

    /**
     * An immutable view of one logged event.
     *
     * @param envelope   the envelope as published
     * @param deliveries the latest delivery per subscriber, in delivery order (copied)
     */
    public record Entry(EventEnvelope envelope, List<Delivery> deliveries) {

        /** Copies the deliveries so the view cannot change under a reader. */
        public Entry {
            deliveries = List.copyOf(deliveries);
        }
    }

    private final Map<String, Slot> slots = new LinkedHashMap<>();

    /** Mutable holder, only touched under the log's own monitor. */
    private static final class Slot {
        private final EventEnvelope envelope;
        private final Map<String, Delivery> deliveries = new LinkedHashMap<>();

        private Slot(EventEnvelope envelope) {
            this.envelope = envelope;
        }
    }

    /**
     * Appends a freshly published envelope; drops the oldest one beyond the cap.
     *
     * @param envelope the envelope
     */
    synchronized void append(EventEnvelope envelope) {
        slots.put(envelope.eventId(), new Slot(envelope));
        while (slots.size() > MAX_EVENTS) {
            Iterator<String> oldest = slots.keySet().iterator();
            oldest.next();
            oldest.remove();
        }
    }

    /**
     * Records (or replaces) the delivery of one event to one subscriber; ignored when the event was dropped.
     *
     * @param eventId  the event id
     * @param delivery the outcome
     */
    synchronized void record(String eventId, Delivery delivery) {
        Slot slot = slots.get(eventId);
        if (slot != null) {
            slot.deliveries.put(delivery.subscriber(), delivery);
        }
    }

    /**
     * Finds a logged envelope.
     *
     * @param eventId the event id
     * @return the envelope, empty when unknown or dropped
     */
    public synchronized Optional<EventEnvelope> findEnvelope(String eventId) {
        Slot slot = slots.get(eventId);
        return slot == null ? Optional.empty() : Optional.of(slot.envelope);
    }

    /**
     * Returns the log, oldest first.
     *
     * @return immutable entries (at most {@value #MAX_EVENTS})
     */
    public synchronized List<Entry> snapshot() {
        List<Entry> entries = new ArrayList<>(slots.size());
        for (Slot slot : slots.values()) {
            entries.add(new Entry(slot.envelope, new ArrayList<>(slot.deliveries.values())));
        }
        return List.copyOf(entries);
    }

    /**
     * Returns the number of logged events.
     *
     * @return the size
     */
    public synchronized int size() {
        return slots.size();
    }

    /** Forgets every event (lab reset). */
    public synchronized void clear() {
        slots.clear();
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/platform/bus/FailureSwitch.java`

`````java
package com.senior.ordertown.platform.bus;

import java.util.List;

import org.springframework.stereotype.Component;

import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;

/**
 * Composition root (bus): the lab failure switch. It holds the name of the ONE subscriber whose deliveries are made to fail
 * ({@code none} by default). The failure is STICKY (every delivery to that subscriber throws until the switch is set to
 * {@code none} or the lab is reset) and it is thrown by the BUS before the subscriber's own code runs, so the subscriber
 * needs no test hook at all: the module code under test is the production code.
 */
@Component
public class FailureSwitch {

    /** The disarmed value. */
    public static final String NONE = "none";

    /** Every accepted value of {@code /lab/fail?listener=}. */
    public static final List<String> VALID = List.of("billing", "fulfilment", "inventory", "ordering", NONE);

    private volatile String armed = NONE;

    /**
     * The failure the bus injects. A runtime exception, so it travels like any subscriber bug and is recorded by class name.
     */
    public static final class InjectedFailureException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        /**
         * Creates the failure.
         *
         * @param subscriber the subscriber whose delivery fails
         */
        public InjectedFailureException(String subscriber) {
            super("injected failure for subscriber " + subscriber);
        }
    }

    /**
     * Tells whether a value may be armed.
     *
     * @param listener a candidate value, may be null
     * @return true for billing, fulfilment, inventory, ordering or none (exact spelling)
     */
    public static boolean isValid(String listener) {
        return listener != null && VALID.contains(listener);
    }

    /**
     * Arms a subscriber (or disarms with {@code none}).
     *
     * @param listener one of {@link #VALID}
     * @throws DomainException {@code INVALID invalid_request} for another value; the switch is then unchanged
     */
    public void arm(String listener) {
        if (!isValid(listener)) {
            throw new DomainException(ErrorKind.INVALID, "invalid_request",
                    "listener must be one of billing, fulfilment, inventory, ordering, none");
        }
        this.armed = listener;
    }

    /**
     * Returns the armed listener.
     *
     * @return the name, {@code none} when disarmed
     */
    public String current() {
        return armed;
    }

    /**
     * Tells whether deliveries to a subscriber must fail now.
     *
     * @param subscriberName the subscriber name
     * @return true when this subscriber is armed
     */
    public boolean isArmedFor(String subscriberName) {
        return armed.equals(subscriberName);
    }

    /**
     * Throws the injected failure when the subscriber is armed; called by the bus before the subscriber runs.
     *
     * @param subscriberName the subscriber name
     * @throws InjectedFailureException when armed for that name
     */
    void failIfArmed(String subscriberName) {
        if (isArmedFor(subscriberName)) {
            throw new InjectedFailureException(subscriberName);
        }
    }

    /** Disarms the switch (lab reset). */
    public void reset() {
        this.armed = NONE;
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/platform/bus/InProcessEventBus.java`

`````java
package com.senior.ordertown.platform.bus;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.senior.ordertown.shared.DomainEvent;
import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;
import com.senior.ordertown.shared.EventEnvelope;
import com.senior.ordertown.shared.EventPublisher;
import com.senior.ordertown.shared.EventSubscriber;
import com.senior.ordertown.shared.Resettable;

/**
 * Composition root (bus): the in-process, synchronous event bus behind the shared-kernel port {@link EventPublisher}.
 *
 * <ul>
 *   <li><b>Envelope.</b> {@link #publish} assigns {@code EVT-000001}.. and the clock time (seconds), appends the envelope to
 *       the {@link EventLog} and ENQUEUES it.</li>
 *   <li><b>FIFO, one loop.</b> If no dispatch loop is running, the calling thread drains the queue; an event published by a
 *       handler during the loop is only enqueued and is delivered after the current event finished, in order. All of it runs
 *       under one bus-wide {@link ReentrantLock}: two requests never interleave deliveries, and a re-entrant publish by the
 *       thread that holds the lock cannot deadlock.</li>
 *   <li><b>Isolation.</b> Every delivery is wrapped: an exception from a subscriber, or the failure injected by the
 *       {@link FailureSwitch} (thrown BEFORE the subscriber runs), is caught and recorded {@code FAILED} with the exception
 *       class name only. It never reaches the publisher or the HTTP client; the other subscribers still receive the event.</li>
 *   <li><b>Redelivery</b> ({@link #redeliver}, {@link #redeliverFailed}) is for the lab: at-least-once delivery is simulated by
 *       hand, which is why every subscriber must be an idempotent consumer. The processed-event sets live in the
 *       subscribers, not here.</li>
 *   <li><b>No constructor cycle.</b> Subscribers depend on {@link EventPublisher} (this bus), so the bus cannot depend on
 *       them in its constructor. It receives a {@link Supplier} of the subscriber list, which the Spring constructor fills
 *       with {@link ObjectProvider#orderedStream()}, and calls it on the FIRST publish. The list is sorted by
 *       {@code name()} (billing, fulfilment, inventory, ordering). The plain constructor makes the bus testable without
 *       Spring.</li>
 * </ul>
 * Known limitations: no outbox, no persistence of undelivered events, every order is serialised by the lock (brief section 11,
 * items 3 and 17).
 */
@Component
public class InProcessEventBus implements EventPublisher, Resettable {

    private final Supplier<List<EventSubscriber>> subscriberSource;
    private final Clock clock;
    private final EventLog log;
    private final FailureSwitch failures;

    private final ReentrantLock lock = new ReentrantLock();
    private final Deque<EventEnvelope> queue = new ArrayDeque<>();
    private List<EventSubscriber> subscribers;
    private boolean draining;
    private long sequence;

    /**
     * Creates the bus for tests and for plain wiring.
     *
     * @param subscriberSource supplies the subscribers; called once, on the first delivery
     * @param clock            the time source
     * @param log              the event log
     * @param failures         the lab failure switch
     */
    public InProcessEventBus(Supplier<List<EventSubscriber>> subscriberSource, Clock clock, EventLog log,
                             FailureSwitch failures) {
        this.subscriberSource = Objects.requireNonNull(subscriberSource, "subscriberSource");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.log = Objects.requireNonNull(log, "log");
        this.failures = Objects.requireNonNull(failures, "failures");
    }

    /**
     * Creates the bus for Spring. The provider is not asked for subscribers here (that would be a constructor cycle).
     *
     * @param provider the lazy lookup of every {@link EventSubscriber} bean
     * @param clock    the time source
     * @param log      the event log
     * @param failures the lab failure switch
     */
    @Autowired
    public InProcessEventBus(ObjectProvider<EventSubscriber> provider, Clock clock, EventLog log, FailureSwitch failures) {
        this(() -> provider.orderedStream().toList(), clock, log, failures);
    }

    /**
     * The outcome of {@link #redeliverFailed()}.
     *
     * @param redelivered number of (event, subscriber) deliveries retried
     * @param stillFailing how many of them failed again
     */
    public record RedeliveryResult(int redelivered, int stillFailing) {
    }

    @Override
    public void publish(DomainEvent event) {
        Objects.requireNonNull(event, "event");
        lock.lock();
        boolean outer = enterLoop();
        try {
            EventEnvelope envelope = new EventEnvelope(nextEventId(), clock.instant().truncatedTo(ChronoUnit.SECONDS), event);
            log.append(envelope);
            queue.addLast(envelope);
            if (outer) {
                drain();
            }
        } finally {
            leaveLoop(outer);
            lock.unlock();
        }
    }

    /**
     * Delivers a logged event again to EVERY subscriber (also to those that processed it: they must ignore it).
     *
     * @param eventId the event id
     * @return the number of subscribers the event was delivered to (successfully or not)
     * @throws DomainException {@code NOT_FOUND event_not_found} when the event is unknown or no longer in the log
     */
    public int redeliver(String eventId) {
        lock.lock();
        boolean outer = enterLoop();
        try {
            EventEnvelope envelope = log.findEnvelope(eventId).orElseThrow(
                    () -> new DomainException(ErrorKind.NOT_FOUND, "event_not_found", "no such event in the log"));
            int count = 0;
            for (EventSubscriber subscriber : subscribers()) {
                deliver(subscriber, envelope);
                count++;
            }
            if (outer) {
                drain();
            }
            return count;
        } finally {
            leaveLoop(outer);
            lock.unlock();
        }
    }

    /**
     * Retries every delivery recorded {@code FAILED}, only to the subscriber that failed, in event order (oldest event
     * first). A delivery that now succeeds is recorded {@code DELIVERED}. Events published by the retried handlers are
     * delivered right after each retry.
     *
     * @return how many deliveries were retried and how many failed again
     */
    public RedeliveryResult redeliverFailed() {
        lock.lock();
        boolean outer = enterLoop();
        try {
            Map<String, EventSubscriber> byName = new HashMap<>();
            for (EventSubscriber subscriber : subscribers()) {
                byName.put(subscriber.name(), subscriber);
            }
            int redelivered = 0;
            int stillFailing = 0;
            for (EventLog.Entry entry : log.snapshot()) {
                for (Delivery previous : entry.deliveries()) {
                    EventSubscriber subscriber = byName.get(previous.subscriber());
                    if (!previous.isFailed() || subscriber == null) {
                        continue;
                    }
                    Delivery now = deliver(subscriber, entry.envelope());
                    redelivered++;
                    if (now.isFailed()) {
                        stillFailing++;
                    }
                    if (outer) {
                        drain();
                    }
                }
            }
            return new RedeliveryResult(redelivered, stillFailing);
        } finally {
            leaveLoop(outer);
            lock.unlock();
        }
    }

    /**
     * Runs a computation while holding the bus lock, so no delivery runs meanwhile (used by the lab to read or reset a
     * consistent state). Re-entrant.
     *
     * @param action the computation
     * @param <T>    its result type
     * @return the result
     */
    public <T> T callExclusively(Supplier<T> action) {
        lock.lock();
        try {
            return action.get();
        } finally {
            lock.unlock();
        }
    }

    /**
     * Forgets the log, the queue and the failure switch and restarts the id sequence (lab reset). The processed-event sets
     * of the subscribers are reset by the subscribers themselves.
     */
    @Override
    public void reset() {
        lock.lock();
        try {
            queue.clear();
            log.clear();
            failures.reset();
            sequence = 0;
        } finally {
            lock.unlock();
        }
    }

    // ---- internals; every method below runs with the bus lock held by the calling thread ----

    private boolean enterLoop() {
        if (draining) {
            return false;
        }
        draining = true;
        return true;
    }

    private void leaveLoop(boolean outer) {
        if (outer) {
            draining = false;
            queue.clear(); // normally empty; only non-empty when the loop was abandoned by an unexpected Error
        }
    }

    private void drain() {
        EventEnvelope next;
        while ((next = queue.pollFirst()) != null) {
            for (EventSubscriber subscriber : subscribers()) {
                deliver(subscriber, next);
            }
        }
    }

    private Delivery deliver(EventSubscriber subscriber, EventEnvelope envelope) {
        Delivery outcome;
        try {
            failures.failIfArmed(subscriber.name());
            subscriber.on(envelope);
            outcome = Delivery.delivered(subscriber.name());
        } catch (RuntimeException e) {
            outcome = Delivery.failed(subscriber.name(), className(e));
        }
        log.record(envelope.eventId(), outcome);
        return outcome;
    }

    private List<EventSubscriber> subscribers() {
        if (subscribers == null) {
            subscribers = subscriberSource.get().stream()
                    .sorted(Comparator.comparing(EventSubscriber::name))
                    .toList();
        }
        return subscribers;
    }

    private String nextEventId() {
        sequence++;
        return String.format(Locale.ROOT, "EVT-%06d", sequence);
    }

    private static String className(Throwable e) {
        String simple = e.getClass().getSimpleName();
        return simple.isEmpty() ? e.getClass().getName() : simple;
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/platform/config/ClockConfig.java`

`````java
package com.senior.ordertown.platform.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Composition root (config): the single time source of the app. Every module that needs "now" injects this {@link Clock}
 * (UTC), so tests can substitute a fixed one and no class calls {@code Instant.now()} directly. Timestamps in JSON are
 * produced from it as UTC ISO-8601 Strings truncated to seconds.
 */
@Configuration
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

## `apps/modular/src/main/java/com/senior/ordertown/platform/config/OrderTownProperties.java`

`````java
package com.senior.ordertown.platform.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Composition root (config): typed view of the {@code ordertown.*} properties that the PLATFORM needs (the lab switch and the
 * fulfilment settings it reports and validates). Defaults live in {@code application.properties}; the records only describe
 * the shape, and every cross-field rule is enforced by {@link StartupChecks}. Registered by
 * {@code @ConfigurationPropertiesScan} on the application class. Modules never read this class (a module must not depend on the
 * platform); the fulfilment module reads its own settings from the same property names.
 *
 * @param lab        the lab switch
 * @param fulfilment the fulfilment settings
 */
@ConfigurationProperties("ordertown")
public record OrderTownProperties(Lab lab, Fulfilment fulfilment) {

    /**
     * The lab switch.
     *
     * @param enabled true exposes {@code /lab/**} (guarded, loopback only)
     */
    public record Lab(boolean enabled) {
    }

    /**
     * The fulfilment settings; the timeouts are boxed so that a missing value can be refused instead of read as 0.
     *
     * @param mode             {@code in-process} or {@code remote}
     * @param url              the base URL of the fulfilment service (used in remote mode)
     * @param connectTimeoutMs the connect timeout in milliseconds
     * @param readTimeoutMs    the request timeout in milliseconds
     */
    public record Fulfilment(String mode, String url, Integer connectTimeoutMs, Integer readTimeoutMs) {
    }

    /**
     * Tells whether the lab endpoints are on.
     *
     * @return false when the lab block is absent
     */
    public boolean labEnabled() {
        return lab != null && lab.enabled();
    }

    /**
     * Returns the fulfilment mode for reporting.
     *
     * @return the configured mode, {@code in-process} when absent (StartupChecks refuses an absent value before this matters)
     */
    public String fulfilmentMode() {
        return fulfilment == null || fulfilment.mode() == null ? "in-process" : fulfilment.mode();
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/platform/config/StartupChecks.java`

`````java
package com.senior.ordertown.platform.config;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Set;

import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.context.EnvironmentAware;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Composition root (config): refuses to start with an unsafe or inconsistent configuration. Spring Boot then exits non-zero.
 * Messages name the PROPERTY and never a value. The refusals (brief section 4.4):
 * <ul>
 *   <li>{@code ordertown.fulfilment.mode} other than {@code in-process} or {@code remote};</li>
 *   <li>mode {@code remote} without {@code ordertown.fulfilment.url}, or a URL that is not {@code http://127.0.0.1:<port>} or
 *       {@code http://localhost:<port>} (no user info, no path beyond {@code /}, no query or fragment, port 1..65535): the
 *       monolith never calls out to a non-loopback address;</li>
 *   <li>a connect or read timeout outside 100..10000 ms (or missing);</li>
 *   <li>{@code server.address} other than {@code 127.0.0.1} (a missing value would bind every interface and is refused too).</li>
 * </ul>
 * The rules are the static {@link #check} method, which needs no Spring and is tested with plain JUnit.
 *
 * <p>WHY a {@link BeanFactoryPostProcessor}: it runs after the bean definitions are loaded and BEFORE the first singleton is
 * created. A plain bean (for example an {@code InitializingBean}) would be created in registration order, i.e. after the
 * {@code billing} and {@code fulfilment} beans: with {@code ordertown.fulfilment.mode=bogus} no {@code FulfilmentPort} bean
 * exists, the wiring of the fulfilment subscriber would fail first with a generic "no qualifying bean" error, and the
 * refusal that names the property would never be reached. The values are read from the
 * {@link Environment} (the same property sources and relaxed names that the binder and {@code @ConditionalOnProperty} use),
 * so no other bean is needed yet.
 */
@Component
public class StartupChecks implements BeanFactoryPostProcessor, EnvironmentAware {

    private static final Set<String> MODES = Set.of("in-process", "remote");
    private static final int MIN_TIMEOUT_MS = 100;
    private static final int MAX_TIMEOUT_MS = 10_000;

    private Environment environment;

    @Override
    public void setEnvironment(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) {
        check(environment.getProperty("ordertown.fulfilment.mode"), environment.getProperty("ordertown.fulfilment.url"),
                timeout("ordertown.fulfilment.connect-timeout-ms"), timeout("ordertown.fulfilment.read-timeout-ms"),
                environment.getProperty("server.address"));
    }

    /** Reads a timeout; a missing value stays null, a non-numeric one becomes -1 (refused by {@link #check}). */
    private Integer timeout(String key) {
        String raw = environment.getProperty(key);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(raw.strip());
        } catch (NumberFormatException e) {
            return Integer.valueOf(-1);
        }
    }

    /**
     * Runs every rule; the first violation throws.
     *
     * @param mode             the value of {@code ordertown.fulfilment.mode}
     * @param url              the value of {@code ordertown.fulfilment.url}
     * @param connectTimeoutMs the value of {@code ordertown.fulfilment.connect-timeout-ms}
     * @param readTimeoutMs    the value of {@code ordertown.fulfilment.read-timeout-ms}
     * @param serverAddress    the value of {@code server.address}
     * @throws IllegalStateException with a message that names the property and never a value
     */
    public static void check(String mode, String url, Integer connectTimeoutMs, Integer readTimeoutMs, String serverAddress) {
        require(mode != null && MODES.contains(mode), "ordertown.fulfilment.mode must be in-process or remote");
        if ("remote".equals(mode)) {
            require(url != null && !url.isBlank(), "ordertown.fulfilment.url is required when ordertown.fulfilment.mode=remote");
            require(isLoopbackHttpUrl(url),
                    "ordertown.fulfilment.url must be http://127.0.0.1:<port> or http://localhost:<port> "
                            + "(loopback only, no user info, no path)");
        }
        require(inRange(connectTimeoutMs), "ordertown.fulfilment.connect-timeout-ms must be between 100 and 10000");
        require(inRange(readTimeoutMs), "ordertown.fulfilment.read-timeout-ms must be between 100 and 10000");
        require("127.0.0.1".equals(serverAddress), "server.address must be 127.0.0.1: OrderTown is a local lab");
    }

    /**
     * Tells whether a URL is exactly a loopback HTTP base URL: scheme {@code http}, host {@code 127.0.0.1} or
     * {@code localhost}, an explicit port 1..65535, no user info, path empty or {@code /}, no query, no fragment.
     *
     * @param url the candidate, may be null
     * @return true when acceptable
     */
    static boolean isLoopbackHttpUrl(String url) {
        if (url == null) {
            return false;
        }
        URI uri;
        try {
            uri = new URI(url);
        } catch (URISyntaxException e) {
            return false;
        }
        String host = uri.getHost();
        String path = uri.getRawPath();
        return "http".equalsIgnoreCase(uri.getScheme())
                && host != null
                && ("127.0.0.1".equals(host) || "localhost".equalsIgnoreCase(host))
                && uri.getRawUserInfo() == null
                && uri.getPort() >= 1 && uri.getPort() <= 65_535
                && (path == null || path.isEmpty() || "/".equals(path))
                && uri.getRawQuery() == null
                && uri.getRawFragment() == null;
    }

    private static boolean inRange(Integer timeout) {
        return timeout != null && timeout >= MIN_TIMEOUT_MS && timeout <= MAX_TIMEOUT_MS;
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/platform/consistency/ConsistencyReport.java`

`````java
package com.senior.ordertown.platform.consistency;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.senior.ordertown.billing.BillingApi;
import com.senior.ordertown.billing.InvoiceView;
import com.senior.ordertown.fulfilment.FulfilmentApi;
import com.senior.ordertown.fulfilment.ShipmentView;
import com.senior.ordertown.inventory.InventoryApi;
import com.senior.ordertown.inventory.StockView;
import com.senior.ordertown.ordering.OrderLineView;
import com.senior.ordertown.ordering.OrderView;
import com.senior.ordertown.ordering.OrderingApi;
import com.senior.ordertown.shared.Fixture;

/**
 * Composition root (consistency): the cross-module invariant checker behind {@code GET /lab/consistency}. It is the only
 * place that looks at all four state-owning modules at once, and it does so through their PUBLIC APIs only (never an
 * {@code internal} package): that is exactly what a module boundary allows a composition root to do.
 *
 * <p>Invariants (brief section 3.1); each violation adds one text to {@code violations}:
 * <ol>
 *   <li>per product: {@code onHand >= 0}, {@code reserved >= 0}, {@code reserved <= onHand},
 *       {@code available = onHand - reserved};</li>
 *   <li>{@code reserved(product)} equals the quantity of that product in orders {@code CONFIRMED} or {@code INVOICED};</li>
 *   <li>{@code onHand(product)} equals the initial stock minus the quantity in orders {@code SHIPPED};</li>
 *   <li>no order has two invoices; every {@code INVOICED} or {@code SHIPPED} order has exactly one invoice;</li>
 *   <li>every {@code SHIPPED} order has exactly one shipment;</li>
 *   <li>no {@code CANCELLED} order has an invoice or a shipment (it detects a late event applied to a cancelled order,
 *       for example billing issuing an invoice after it missed both {@code OrderConfirmed} and {@code OrderCancelled}
 *       while its listener was armed; known defect 18).</li>
 * </ol>
 * {@code stuckOrders} (orders in {@code CONFIRMED} or {@code INVOICED}) is informational: an order waiting for a failed
 * listener is eventually consistent, not a violation. The report is a snapshot read module by module, so it is only
 * meaningful when no order is being placed at that moment (the lab reads it while holding the bus lock, which excludes
 * deliveries but not a request that is still before its first publish).
 */
@Component
public class ConsistencyReport {

    private final InventoryApi inventory;
    private final OrderingApi ordering;
    private final BillingApi billing;
    private final FulfilmentApi fulfilment;

    /**
     * Creates the report.
     *
     * @param inventory  the inventory module API
     * @param ordering   the ordering module API
     * @param billing    the billing module API
     * @param fulfilment the fulfilment module API
     */
    public ConsistencyReport(InventoryApi inventory, OrderingApi ordering, BillingApi billing, FulfilmentApi fulfilment) {
        this.inventory = inventory;
        this.ordering = ordering;
        this.billing = billing;
        this.fulfilment = fulfilment;
    }

    /**
     * The result, in the field order of the contract body.
     *
     * @param consistent             true when {@code violations} is empty
     * @param violations             one text per broken invariant
     * @param products               the stock of every product, as inventory reports it
     * @param orders                 number of orders
     * @param invoices               number of invoices
     * @param shipments              number of shipments
     * @param stuckOrders            orders in {@code CONFIRMED} or {@code INVOICED}
     * @param duplicateEventsIgnored per module (billing, fulfilment, inventory, ordering) count of ignored duplicate events
     */
    public record Report(boolean consistent, List<String> violations, List<StockView> products, int orders, int invoices,
                         int shipments, int stuckOrders, Map<String, Long> duplicateEventsIgnored) {
    }

    /**
     * Reads the four modules and checks the invariants.
     *
     * @return the report
     */
    public Report build() {
        List<StockView> stock = inventory.stockAll();
        List<OrderView> orders = ordering.list();
        List<InvoiceView> invoices = billing.list();
        List<ShipmentView> shipments = fulfilment.list();

        Map<String, Integer> held = new HashMap<>();      // quantity per product in CONFIRMED or INVOICED orders
        Map<String, Integer> shipped = new HashMap<>();   // quantity per product in SHIPPED orders
        int stuck = 0;
        for (OrderView order : orders) {
            boolean isHeld = "CONFIRMED".equals(order.status()) || "INVOICED".equals(order.status());
            boolean isShipped = "SHIPPED".equals(order.status());
            if (isHeld) {
                stuck++;
            }
            for (OrderLineView line : order.lines()) {
                if (isHeld) {
                    held.merge(line.productId(), line.quantity(), Integer::sum);
                }
                if (isShipped) {
                    shipped.merge(line.productId(), line.quantity(), Integer::sum);
                }
            }
        }

        List<String> violations = new ArrayList<>();
        checkStock(stock, held, shipped, violations);
        checkDocuments(orders, invoices, shipments, violations);

        Map<String, Long> duplicates = new LinkedHashMap<>();
        duplicates.put("billing", billing.duplicateEventsIgnored());
        duplicates.put("fulfilment", fulfilment.duplicateEventsIgnored());
        duplicates.put("inventory", inventory.duplicateEventsIgnored());
        duplicates.put("ordering", ordering.duplicateEventsIgnored());

        return new Report(violations.isEmpty(), List.copyOf(violations), List.copyOf(stock), orders.size(), invoices.size(),
                shipments.size(), stuck, duplicates);
    }

    private static void checkStock(List<StockView> stock, Map<String, Integer> held, Map<String, Integer> shipped,
                                   List<String> violations) {
        Map<String, StockView> byProduct = new HashMap<>();
        for (StockView view : stock) {
            byProduct.put(view.productId(), view);
            String p = "product " + view.productId() + ": ";
            if (view.onHand() < 0) {
                violations.add(p + "onHand is negative (" + view.onHand() + ")");
            }
            if (view.reserved() < 0) {
                violations.add(p + "reserved is negative (" + view.reserved() + ")");
            }
            if (view.reserved() > view.onHand()) {
                violations.add(p + "reserved " + view.reserved() + " exceeds onHand " + view.onHand());
            }
            if (view.available() != view.onHand() - view.reserved()) {
                violations.add(p + "available " + view.available() + " differs from onHand - reserved ("
                        + (view.onHand() - view.reserved()) + ")");
            }
            int expectedReserved = held.getOrDefault(view.productId(), 0);
            if (view.reserved() != expectedReserved) {
                violations.add(p + "reserved " + view.reserved() + " but orders CONFIRMED or INVOICED hold "
                        + expectedReserved);
            }
            int initial = Fixture.INITIAL_STOCK.getOrDefault(view.productId(), 0);
            int expectedOnHand = initial - shipped.getOrDefault(view.productId(), 0);
            if (view.onHand() != expectedOnHand) {
                violations.add(p + "onHand " + view.onHand() + " but initial stock " + initial
                        + " minus shipped quantity gives " + expectedOnHand);
            }
        }
        for (String productId : Fixture.INITIAL_STOCK.keySet()) {
            if (!byProduct.containsKey(productId)) {
                violations.add("product " + productId + ": missing from the stock list");
            }
        }
    }

    private static void checkDocuments(List<OrderView> orders, List<InvoiceView> invoices, List<ShipmentView> shipments,
                                       List<String> violations) {
        Map<String, Integer> invoiceCount = new HashMap<>();
        for (InvoiceView invoice : invoices) {
            invoiceCount.merge(invoice.orderId(), 1, Integer::sum);
        }
        Map<String, Integer> shipmentCount = new HashMap<>();
        for (ShipmentView shipment : shipments) {
            shipmentCount.merge(shipment.orderId(), 1, Integer::sum);
        }
        for (OrderView order : orders) {
            String o = "order " + order.orderId() + ": ";
            int invoicesOfOrder = invoiceCount.getOrDefault(order.orderId(), 0);
            if (invoicesOfOrder > 1) {
                violations.add(o + "has " + invoicesOfOrder + " invoices");
            }
            boolean needsInvoice = "INVOICED".equals(order.status()) || "SHIPPED".equals(order.status());
            if (needsInvoice && invoicesOfOrder == 0) {
                violations.add(o + "status " + order.status() + " but it has no invoice");
            }
            if ("SHIPPED".equals(order.status())) {
                int shipmentsOfOrder = shipmentCount.getOrDefault(order.orderId(), 0);
                if (shipmentsOfOrder != 1) {
                    violations.add(o + "status SHIPPED but it has " + shipmentsOfOrder + " shipments");
                }
            }
            if ("CANCELLED".equals(order.status())) {
                // known defect 18: a cancelled order must never get an invoice or a shipment from a late or replayed event
                if (invoicesOfOrder > 0) {
                    violations.add(o + "status CANCELLED but it has " + invoicesOfOrder + " invoice(s)");
                }
                int shipmentsOfCancelled = shipmentCount.getOrDefault(order.orderId(), 0);
                if (shipmentsOfCancelled > 0) {
                    violations.add(o + "status CANCELLED but it has " + shipmentsOfCancelled + " shipment(s)");
                }
            }
        }
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/platform/web/ApiExceptionHandler.java`

`````java
package com.senior.ordertown.platform.web;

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

import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;
import com.senior.ordertown.shared.web.ApiJson;

/**
 * Composition root (web): the ONE place that turns every failure into the contract error body
 * {@code {"status":..,"error":"..","message":".."}}. Module controllers do not catch anything: they throw
 * {@link DomainException} and rely on this advice.
 * <ul>
 *   <li>{@link DomainException}: the {@link ErrorKind} decides the status (INVALID 400, NOT_FOUND 404, CONFLICT 409,
 *       UNPROCESSABLE 422), the exception carries the code and the message;</li>
 *   <li>framework problems (through {@link ResponseEntityExceptionHandler}): 400 {@code invalid_request}, 404
 *       {@code not_found} (also every unmapped path: Spring 7 raises {@code NoHandlerFoundException} /
 *       {@code NoResourceFoundException}, which are handled here, so no separate fallback controller is needed), 405
 *       {@code method_not_allowed}, 415 {@code unsupported_media_type}, any 5xx {@code internal_error};</li>
 *   <li>everything else: 500 {@code internal_error} with a generic message; the details go to the server log only, never an
 *       exception class or a stack to the client.</li>
 * </ul>
 * The body is written as a JSON String, so it does not depend on message converter selection.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /**
     * Maps a business failure to its HTTP status.
     *
     * @param kind the kind
     * @return 400, 404, 409 or 422
     */
    static int statusFor(ErrorKind kind) {
        return switch (kind) {
            case INVALID -> 400;
            case NOT_FOUND -> 404;
            case CONFLICT -> 409;
            case UNPROCESSABLE -> 422;
        };
    }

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
     * Business failures of every module.
     *
     * @param e the exception
     * @return the response
     */
    @ExceptionHandler(DomainException.class)
    ResponseEntity<String> handleDomain(DomainException e) {
        int status = statusFor(e.kind());
        return json(status, ApiJson.error(status, e.code(), e.getMessage()));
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

## `apps/modular/src/main/java/com/senior/ordertown/platform/web/LabController.java`

`````java
package com.senior.ordertown.platform.web;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.ordertown.platform.bus.Delivery;
import com.senior.ordertown.platform.bus.EventLog;
import com.senior.ordertown.platform.bus.FailureSwitch;
import com.senior.ordertown.platform.bus.InProcessEventBus;
import com.senior.ordertown.platform.config.OrderTownProperties;
import com.senior.ordertown.platform.consistency.ConsistencyReport;
import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;
import com.senior.ordertown.shared.EventEnvelope;
import com.senior.ordertown.shared.Resettable;
import com.senior.ordertown.shared.web.ApiJson;

/**
 * Composition root (web): the lab endpoints {@code /lab/**} of brief section 3.1 (reset, failure injection, redelivery, event
 * log, info, consistency). The class exists only when {@code ordertown.lab.enabled=true}; the {@link LabGuardFilter} answers
 * 404 for every lab path when the flag is off and enforces the Host and header guard BEFORE any method here runs. It drives
 * the modules only through their shared-kernel port ({@link Resettable}), the bus and the {@link ConsistencyReport}, never
 * through an internal package.
 */
@RestController
@RequestMapping("/lab")
@ConditionalOnProperty(name = "ordertown.lab.enabled", havingValue = "true")
public class LabController {

    private static final Pattern EVENT_ID = Pattern.compile("^EVT-[0-9]{6}$");

    private final List<Resettable> resettables;
    private final InProcessEventBus bus;
    private final EventLog eventLog;
    private final FailureSwitch failures;
    private final ConsistencyReport consistency;
    private final OrderTownProperties props;

    /**
     * Creates the controller.
     *
     * @param resettables every {@link Resettable} bean (module stores, stateful subscribers, the bus itself)
     * @param bus         the event bus
     * @param eventLog    the event log
     * @param failures    the failure switch
     * @param consistency the consistency report
     * @param props       the bound properties
     */
    public LabController(List<Resettable> resettables, InProcessEventBus bus, EventLog eventLog, FailureSwitch failures,
                         ConsistencyReport consistency, OrderTownProperties props) {
        this.resettables = List.copyOf(resettables);
        this.bus = bus;
        this.eventLog = eventLog;
        this.failures = failures;
        this.consistency = consistency;
        this.props = props;
    }

    /**
     * Restores the fixture: resets every {@link Resettable} (stores, processed-event sets, sequences, the event log, the
     * failure switch) while holding the bus lock, so no delivery runs in the middle of it.
     *
     * @return 200 {@code {"status":"reset"}}
     */
    @PostMapping("/reset")
    public ResponseEntity<String> reset() {
        bus.callExclusively(() -> {
            for (Resettable resettable : resettables) {
                resettable.reset();
            }
            return Boolean.TRUE;
        });
        return json(ApiJson.write(map("status", "reset")));
    }

    /**
     * Arms or disarms the sticky listener failure.
     *
     * @param listener billing, fulfilment, inventory, ordering or none
     * @return 200 {@code {"failingListener":"..."}}; 400 invalid_request for another value (the switch is unchanged)
     */
    @PostMapping("/fail")
    public ResponseEntity<String> fail(@RequestParam(value = "listener", required = false) String listener) {
        failures.arm(listener); // throws DomainException INVALID for a null or unknown value
        return json(ApiJson.write(map("failingListener", failures.current())));
    }

    /**
     * Delivers a logged event again to every subscriber.
     *
     * @param eventId an {@code EVT-} id
     * @return 200 {@code {"eventId":"..","deliveries":N}}; 400 invalid_request for a malformed id; 404 event_not_found
     */
    @PostMapping("/redeliver")
    public ResponseEntity<String> redeliver(@RequestParam(value = "eventId", required = false) String eventId) {
        if (eventId == null || !EVENT_ID.matcher(eventId).matches()) {
            throw new DomainException(ErrorKind.INVALID, ApiJson.INVALID_REQUEST, "eventId must look like EVT-000001");
        }
        int deliveries = bus.redeliver(eventId);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("eventId", eventId);
        body.put("deliveries", deliveries);
        return json(ApiJson.write(body));
    }

    /**
     * Retries every failed delivery, only to the subscriber that failed.
     *
     * @return 200 {@code {"redelivered":N,"stillFailing":M}}
     */
    @PostMapping("/redeliver-failed")
    public ResponseEntity<String> redeliverFailed() {
        InProcessEventBus.RedeliveryResult result = bus.redeliverFailed();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("redelivered", result.redelivered());
        body.put("stillFailing", result.stillFailing());
        return json(ApiJson.write(body));
    }

    /**
     * Shows the event log, oldest first, at most the last 1000.
     *
     * @return 200 {@code {"events":[...]}}
     */
    @GetMapping("/events")
    public ResponseEntity<String> events() {
        List<Object> events = new ArrayList<>();
        for (EventLog.Entry entry : eventLog.snapshot()) {
            EventEnvelope envelope = entry.envelope();
            List<Object> deliveries = new ArrayList<>();
            for (Delivery delivery : entry.deliveries()) {
                Map<String, Object> d = new LinkedHashMap<>();
                d.put("subscriber", delivery.subscriber());
                d.put("status", delivery.status().name());
                deliveries.add(d);
            }
            Map<String, Object> e = new LinkedHashMap<>();
            e.put("eventId", envelope.eventId());
            e.put("type", envelope.type());
            e.put("orderId", envelope.payload().orderId());
            e.put("occurredAt", ApiJson.timestamp(envelope.occurredAt()));
            e.put("deliveries", deliveries);
            events.add(e);
        }
        return json(ApiJson.write(map("events", events)));
    }

    /**
     * Describes the running app.
     *
     * @return 200 with application, fulfilment mode, failing listener and lab flag
     */
    @GetMapping("/info")
    public ResponseEntity<String> info() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("application", "modular");
        body.put("fulfilmentMode", props.fulfilmentMode());
        body.put("failingListener", failures.current());
        body.put("labEnabled", props.labEnabled());
        return json(ApiJson.write(body));
    }

    /**
     * Checks the cross-module invariants.
     *
     * @return 200 with the consistency report
     */
    @GetMapping("/consistency")
    public ResponseEntity<String> consistency() {
        ConsistencyReport.Report report = bus.callExclusively(consistency::build);
        return json(ApiJson.write(report));
    }

    private static Map<String, Object> map(String key, Object value) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put(key, value);
        return body;
    }

    private static ResponseEntity<String> json(String body) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(body);
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/platform/web/LabGuardFilter.java`

`````java
package com.senior.ordertown.platform.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.senior.ordertown.platform.config.OrderTownProperties;
import com.senior.ordertown.shared.web.LabGuard;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Composition root (web): the servlet filter in front of every {@code /lab/**} request. It only reads the request and
 * applies {@link LabGuard#check}: flag off gives 404 {@code not_found} for EVERY method (before the guard, so a probe cannot
 * tell whether a lab exists), then the Host check (403 {@code forbidden_host}), then the header check for POST (400
 * {@code lab_header_required}). Rejections are written here, in the contract body, before any controller or other lab logic
 * runs. The port compared with the Host header is the port of the connection ({@code getLocalPort}), never a value taken from
 * a header. No CORS configuration exists anywhere (ADR-013).
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class LabGuardFilter extends OncePerRequestFilter {

    private final OrderTownProperties props;

    /**
     * Creates the filter.
     *
     * @param props the bound properties (the lab flag)
     */
    public LabGuardFilter(OrderTownProperties props) {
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

## `apps/modular/src/main/java/com/senior/ordertown/shared/DomainEvent.java`

`````java
package com.senior.ordertown.shared;

/**
 * Shared kernel (published language): the closed set of domain events of OrderTown. The interface is sealed so that a
 * {@code switch} over it is exhaustive for the compiler; a subscriber that handles only some types ends its switch with
 * {@code default -> {}}. Adding a fifth event is a deliberate change to the kernel, visible to every module.
 */
public sealed interface DomainEvent permits OrderConfirmed, OrderCancelled, InvoiceIssued, OrderShipped {

    /**
     * Returns the order the event is about.
     *
     * @return the order id
     */
    String orderId();
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/shared/DomainException.java`

`````java
package com.senior.ordertown.shared;

import java.util.Objects;

/**
 * Shared kernel: the one business exception every module throws. It carries a {@link ErrorKind} (which becomes the HTTP
 * status in the composition root), a stable machine readable {@code code} (the {@code error} field of the contract body)
 * and a human readable message. The kernel stays framework-free: this class knows nothing about HTTP.
 */
public class DomainException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final ErrorKind kind;
    private final String code;

    /**
     * Creates the exception.
     *
     * @param kind    the class of failure (mapped to a status by the platform)
     * @param code    the stable error code, for example {@code insufficient_stock}
     * @param message the human readable message (free text, never a stack or class name)
     */
    public DomainException(ErrorKind kind, String code, String message) {
        super(message);
        this.kind = Objects.requireNonNull(kind, "kind");
        this.code = Objects.requireNonNull(code, "code");
    }

    /**
     * Returns the class of failure.
     *
     * @return the kind
     */
    public ErrorKind kind() {
        return kind;
    }

    /**
     * Returns the stable error code.
     *
     * @return the code
     */
    public String code() {
        return code;
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/shared/ErrorKind.java`

`````java
package com.senior.ordertown.shared;

/**
 * Shared kernel: the four classes of business failure a module may report. The composition root maps them to HTTP
 * ({@code INVALID} 400, {@code NOT_FOUND} 404, {@code CONFLICT} 409, {@code UNPROCESSABLE} 422), so a module never needs a
 * web type to say "this request is wrong".
 */
public enum ErrorKind {
    /** The request is malformed (HTTP 400). */
    INVALID,
    /** The addressed thing does not exist (HTTP 404). */
    NOT_FOUND,
    /** The request conflicts with the current state (HTTP 409). */
    CONFLICT,
    /** The request is well formed but breaks a business rule (HTTP 422). */
    UNPROCESSABLE
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/shared/EventEnvelope.java`

`````java
package com.senior.ordertown.shared;

import java.time.Instant;
import java.util.Objects;

/**
 * Shared kernel: a domain event as the bus delivers it, with the id and the time the bus assigned. Subscribers receive the
 * envelope (never the bare event) so that idempotent consumers can remember the {@code eventId}.
 *
 * @param eventId    the bus-assigned id, {@code EVT-} plus six digits
 * @param occurredAt the publication time, truncated to seconds by the bus
 * @param payload    the event
 */
public record EventEnvelope(String eventId, Instant occurredAt, DomainEvent payload) {

    /** Rejects null parts: an envelope without id, time or payload is a programming error. */
    public EventEnvelope {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(payload, "payload");
    }

    /**
     * Returns the event type name.
     *
     * @return the simple class name of the payload, for example {@code OrderConfirmed}
     */
    public String type() {
        return payload.getClass().getSimpleName();
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/shared/EventPublisher.java`

`````java
package com.senior.ordertown.shared;

/**
 * Shared kernel port (outbound): how a module announces a fact. The module neither knows nor cares who listens; the
 * in-process bus of the composition root implements this port. Publishing never throws because of a subscriber: delivery
 * is isolated by the bus.
 */
public interface EventPublisher {

    /**
     * Publishes an event. The bus assigns the envelope; events published while a delivery is running are delivered after
     * the current one, in order.
     *
     * @param event the event
     */
    void publish(DomainEvent event);
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/shared/EventSubscriber.java`

`````java
package com.senior.ordertown.shared;

/**
 * Shared kernel port (inbound): how a module listens. A subscriber receives EVERY envelope and ignores the types it does
 * not handle (a {@code switch} with {@code default -> {}}). It must be an idempotent consumer: the same envelope may be
 * delivered again (lab redelivery) and must then change nothing.
 */
public interface EventSubscriber {

    /**
     * Returns the stable subscriber name ({@code billing}, {@code fulfilment}, {@code inventory}, {@code ordering}); the
     * bus sorts by it, records deliveries under it and the lab failure switch is armed by it.
     *
     * @return the name
     */
    String name();

    /**
     * Handles one envelope.
     *
     * @param envelope the delivered event
     */
    void on(EventEnvelope envelope);
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/shared/Fixture.java`

`````java
package com.senior.ordertown.shared;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Shared kernel: the constants of the fixture every module agrees on. Product names and prices belong to the catalog
 * module; only the currency and the initial stock (needed by inventory to reset itself and by the consistency report to
 * check the invariants) are published here.
 */
public final class Fixture {

    /** The only currency. Money is always a {@code long} number of minor units. */
    public static final String CURRENCY = "INR";

    /** Initial stock per product id: P1 5, P2 1, in this (insertion) order; unmodifiable. */
    public static final Map<String, Integer> INITIAL_STOCK = initialStock();

    private Fixture() {
    }

    private static Map<String, Integer> initialStock() {
        Map<String, Integer> stock = new LinkedHashMap<>();
        stock.put("P1", 5);
        stock.put("P2", 1);
        return Collections.unmodifiableMap(stock);
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/shared/InvoiceIssued.java`

`````java
package com.senior.ordertown.shared;

/**
 * Shared kernel event: billing issued the invoice of an order. Ordering moves the order to {@code INVOICED};
 * fulfilment ships.
 *
 * @param orderId    the order id
 * @param invoiceId  the invoice id
 * @param totalMinor the invoice total in minor units, including tax
 */
public record InvoiceIssued(String orderId, String invoiceId, long totalMinor) implements DomainEvent {
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/shared/OrderCancelled.java`

`````java
package com.senior.ordertown.shared;

import java.util.List;

/**
 * Shared kernel event: a {@code CONFIRMED} order was cancelled. Inventory releases the reservation; billing and
 * fulfilment remember the order as cancelled so that late events for it are ignored.
 *
 * @param orderId the order id
 * @param lines   the lines whose reservation is released (copied, immutable)
 */
public record OrderCancelled(String orderId, List<StockLine> lines) implements DomainEvent {

    /** Copies the lines so an event that sits in the event log can never change. */
    public OrderCancelled {
        lines = List.copyOf(lines);
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/shared/OrderConfirmed.java`

`````java
package com.senior.ordertown.shared;

import java.util.List;

/**
 * Shared kernel event: stock is reserved and the order is stored as {@code CONFIRMED}. Billing reacts by issuing the
 * invoice; fulfilment remembers the lines for the later shipment.
 *
 * @param orderId       the order id
 * @param customerId    the customer id
 * @param lines         the ordered lines (copied, immutable)
 * @param subtotalMinor the order total in minor units, before tax
 */
public record OrderConfirmed(String orderId, String customerId, List<StockLine> lines, long subtotalMinor)
        implements DomainEvent {

    /** Copies the lines so an event that sits in the event log can never change. */
    public OrderConfirmed {
        lines = List.copyOf(lines);
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/shared/OrderShipped.java`

`````java
package com.senior.ordertown.shared;

import java.util.List;

/**
 * Shared kernel event: fulfilment created the shipment of an order. Ordering moves the order to {@code SHIPPED};
 * inventory commits the reservation (on hand and reserved both go down).
 *
 * @param orderId      the order id
 * @param shipmentId   the shipment id
 * @param trackingCode the tracking code
 * @param lines        the shipped lines (copied, immutable)
 */
public record OrderShipped(String orderId, String shipmentId, String trackingCode, List<StockLine> lines)
        implements DomainEvent {

    /** Copies the lines so an event that sits in the event log can never change. */
    public OrderShipped {
        lines = List.copyOf(lines);
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/shared/Resettable.java`

`````java
package com.senior.ordertown.shared;

/**
 * Shared kernel port: implemented by every module store (and every subscriber that keeps state such as its processed-event
 * set). The lab reset in the composition root calls {@link #reset()} on every bean of this type, so a module can be reset
 * without the platform knowing its internals.
 */
public interface Resettable {

    /** Restores the fixture state: forget everything a test could observe and restart every sequence. */
    void reset();
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/shared/StockLine.java`

`````java
package com.senior.ordertown.shared;

/**
 * Shared kernel (published language): a product and a quantity. Used by the ordering command, by the reservation call to
 * inventory and inside the domain events, so every module speaks about "a line of stock" the same way.
 *
 * @param productId the product id
 * @param quantity  the quantity (validated by the ordering module, 1..100)
 */
public record StockLine(String productId, int quantity) {
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/shared/web/ApiJson.java`

`````java
package com.senior.ordertown.shared.web;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.http.MediaType;
import org.springframework.web.HttpMediaTypeNotSupportedException;

import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;

import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Shared kernel web support: the ONE strict JSON helper of the modular app, used by the platform and by every module
 * controller (so no module owns a private mapper and the contract rules live in one place).
 * <ul>
 *   <li>Writing: records and {@link LinkedHashMap} keep declaration or insertion order (Jackson 3 sorts alphabetically by
 *       default, which is switched off). Controllers answer with {@code ResponseEntity<String>} built from {@link #write}.</li>
 *   <li>Reading: the body is parsed into a tree by a strict mapper (duplicate property names and trailing tokens are
 *       errors) and every type is checked from the tree, never by Spring's message converter. Every shape violation is a
 *       {@link DomainException} {@code INVALID} {@code invalid_request}; parser messages are never returned.</li>
 *   <li>Timestamps are Strings: {@link #timestamp(Instant)}; no Jackson time module is needed.</li>
 * </ul>
 * May use Spring and Jackson (this is {@code shared.web}, the web part of the kernel); the rest of the kernel may not.
 */
public final class ApiJson {

    /** Largest accepted request body in bytes (a whole order is well below 1 KiB). */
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
     * @param value a record, a map, a list or a scalar
     * @return the JSON text
     */
    public static String write(Object value) {
        return MAPPER.writeValueAsString(value);
    }

    /**
     * Parses a request body that must be exactly one JSON object.
     *
     * @param body the body text
     * @return the root object node
     * @throws DomainException {@code INVALID invalid_request} for an empty body, malformed JSON, a duplicate property,
     *                         trailing tokens or a root that is not an object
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
     * Parses raw request bytes: strict UTF-8 decoding, at most {@link #MAX_BODY_BYTES}, then {@link #parseObject(String)}.
     *
     * @param body the raw body
     * @return the root object node
     * @throws DomainException {@code INVALID invalid_request} as above, also for malformed UTF-8 or an oversize body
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
     * @throws DomainException {@code INVALID invalid_request} when the property is missing or not a JSON string
     */
    public static String requiredText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isString()) {
            throw invalid("property '" + field + "' must be a string");
        }
        return value.stringValue();
    }

    /**
     * Requires an integral number that fits an {@code int} (a string, a fraction, an exponent or a huge value is refused).
     *
     * @param node  the object node
     * @param field the property name
     * @return the value
     * @throws DomainException {@code INVALID invalid_request} otherwise
     */
    public static int requiredInt(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isIntegralNumber() || !value.canConvertToInt()) {
            throw invalid("property '" + field + "' must be an integer");
        }
        return value.intValue();
    }

    /**
     * Requires an array property.
     *
     * @param node  the object node
     * @param field the property name
     * @return the array node (iterate it for the elements)
     * @throws DomainException {@code INVALID invalid_request} when missing or not an array
     */
    public static JsonNode requiredArray(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isArray()) {
            throw invalid("property '" + field + "' must be an array");
        }
        return value;
    }

    /**
     * Refuses unknown properties.
     *
     * @param node    the object node
     * @param allowed the only property names that may appear
     * @throws DomainException {@code INVALID invalid_request} for the first property not in the set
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
     * The one place that owns the message text of the generic error codes (the same code carries the same text
     * everywhere in the app).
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
            case "lab_header_required" -> "POST to /lab needs the header X-OrderTown-Lab: 1";
            default -> "the request failed";
        };
    }

    /**
     * Formats an instant as the contract timestamp: UTC ISO-8601 with {@code Z}, truncated to seconds.
     *
     * @param instant the instant
     * @return for example {@code 2026-01-01T00:00:05Z}
     */
    public static String timestamp(Instant instant) {
        return DateTimeFormatter.ISO_INSTANT.format(instant.truncatedTo(ChronoUnit.SECONDS));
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
     * Requires a JSON UTF-8 {@code Content-Type}; a controller calls this when {@code consumes} alone is not enough (Spring
     * ignores the charset parameter when matching {@code consumes}).
     *
     * @param contentType the raw header, may be null
     * @throws HttpMediaTypeNotSupportedException answered as 415 {@code unsupported_media_type} by the platform handler
     */
    public static void requireJsonUtf8(String contentType) throws HttpMediaTypeNotSupportedException {
        if (!isJsonUtf8(contentType)) {
            throw new HttpMediaTypeNotSupportedException((MediaType) null, List.of(MediaType.APPLICATION_JSON));
        }
    }

    private static DomainException invalid(String message) {
        return new DomainException(ErrorKind.INVALID, INVALID_REQUEST, message);
    }
}
`````

## `apps/modular/src/main/java/com/senior/ordertown/shared/web/LabGuard.java`

`````java
package com.senior.ordertown.shared.web;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

/**
 * Shared kernel web support: the decision logic of the LAB GUARD as plain static methods (no servlet type), so every rule
 * is tested with plain JUnit; the servlet filter in the composition root only reads the request and calls {@link #check}.
 *
 * <p>Why it exists (brief section 3.1, ADR-013): a token-less loopback lab can still be reached by a browser through a
 * simple cross-origin POST or a DNS-rebinding page. Two cheap checks raise the bar: the {@code Host} header must be
 * {@code 127.0.0.1:<port>} or {@code localhost:<port>} (a rebound name carries another host), and every POST must carry
 * {@code X-OrderTown-Lab: 1} (a custom header forces a CORS preflight, which no endpoint answers). It is not
 * authentication. The order of the checks is part of the contract: flag off (404) first, then host (403), then header (400).
 */
public final class LabGuard {

    /** The custom header every lab POST must carry. */
    public static final String HEADER = "X-OrderTown-Lab";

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
     * @param labEnabled the value of {@code ordertown.lab.enabled}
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

## `apps/modular/src/main/resources/application.properties`

`````properties
# OrderTown (Week 07), app MODULAR. GENERATED / NOT EXECUTED: no value here was verified by running the service.
# No secret exists in this week (no database, no tokens) and none must ever be added to this file.

# ---- HTTP server ----
# Loopback only: a local lab (ADR-013). StartupChecks refuses any other address.
server.address=127.0.0.1
server.port=20701

spring.main.banner-mode=off
# The platform answers every error in the contract body; Boot's problem details and static resources stay off.
spring.mvc.problemdetails.enabled=false
spring.web.resources.add-mappings=false

# ---- Actuator: health only ----
management.endpoints.web.exposure.include=health
management.endpoint.health.show-details=never

# ---- OrderTown ----
# true exposes /lab/** (guarded by Host and X-OrderTown-Lab, loopback only). false: every /lab/** request answers 404 not_found.
ordertown.lab.enabled=false
# in-process | remote. remote replaces LocalFulfilmentPort by HttpFulfilmentPort (ADR-010); StartupChecks validate the rest.
ordertown.fulfilment.mode=in-process
# Loopback URL of the extracted fulfilment service; read only in remote mode.
ordertown.fulfilment.url=http://127.0.0.1:20703
# Bounded timeouts of the remote client, 100..10000 ms.
ordertown.fulfilment.connect-timeout-ms=500
ordertown.fulfilment.read-timeout-ms=2000
`````

## `tools/Coupling.java`

`````java
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Coupling: measures how tangled the areas (business modules) of an OrderTown app are (Week 07 comparison tool).
 *
 * <p>Single-file source program, JDK only, no network, nothing is written and no verdict is given. Run it from week-07:
 * <pre>java tools/Coupling.java --app modular=apps/modular:package --app baseline=apps/baseline:name [--format flat|table]</pre>
 *
 * <p>It reads {@code PATH/src/main/java} and {@code PATH/src/test/java}, removes comments, string literals, character
 * literals and text blocks with a simple scanner, and then works on TEXT: import lines, simple class names used as
 * words, and {@code @Test} annotations. Nothing is compiled, so reflection, Spring wiring by name and fully qualified
 * names written inline are invisible to it; the figures are indicative (brief defect 14).
 *
 * <p>Reference metrics are computed on the MAIN sources only (a test class that touches every area would blur the
 * production coupling); the test metrics use the test sources. A class refers to another project class by an import
 * of a project class (the primary signal) or by a same-package use of its simple name (word match).
 */
public final class Coupling {

    private static final String USAGE = String.join("\n",
            "Usage: java tools/Coupling.java --app NAME=PATH:STYLE [--app ...] [--format flat|table]",
            "",
            "  --app NAME=PATH:STYLE  one application; repeat for several. PATH is an app directory (the tool scans",
            "                         PATH/src/main/java and PATH/src/test/java). STYLE decides the area of a class:",
            "                           package  area = the package segment right after 'com.senior.ordertown.' when it",
            "                                    is one of catalog, ordering, inventory, billing, fulfilment; every",
            "                                    other class is area 'other'",
            "                           name     area = keywords in the simple class name, first match wins:",
            "                                    Catalog/Product -> catalog, Inventory/Stock -> inventory,",
            "                                    Invoice/Billing -> billing, Shipment/Fulfil -> fulfilment,",
            "                                    Order -> ordering; names containing Json, Api, Lab or Startup and",
            "                                    Baseline*Application are area 'other'",
            "  --format F             flat (default): one line 'app.<name>.<key>=<value>' per metric",
            "                         table: one aligned text table, one row per app",
            "  --help                 print this text and exit 0",
            "",
            "Metrics (keys, in this order; 'business areas' are the five areas, 'other' is excluded from them):",
            "  classes                  top-level classes (one per .java file) under src/main/java",
            "  areas_with_classes       business areas that own at least one class",
            "  area_edges               distinct directed pairs of different business areas A -> B with at least one",
            "                           class reference from a class of A to a class of B",
            "  bidirectional_area_pairs unordered pairs {A,B} with an edge A -> B and an edge B -> A",
            "  area_cycles              strongly connected components of the area graph with more than one area",
            "  fan_out_max              maximum, over classes of business areas, of the number of distinct project",
            "                           classes of OTHER business areas referenced by one class",
            "  fan_out_avg_x100         the average of that number over the same classes, times 100 (integer division)",
            "  cross_area_internal_refs package style: references from a class outside module m to a class in",
            "                           m.internal; name style: references from a class of one area to a class of",
            "                           another business area whose simple name ends in Repository or Record",
            "  main_files               .java files under src/main/java",
            "  main_lines               lines in those files",
            "  test_files               .java files under src/test/java",
            "  test_methods             @Test annotations in the test files (@TestConfiguration and the like are not)",
            "  tests_plain              test files without an org.springframework import",
            "  tests_with_spring        test files with an org.springframework import",
            "",
            "Exit status: 0 the measurement ran, 1 a source file could not be read, 2 usage error.");

    /** Output keys after the app name, in output order. */
    private static final List<String> KEYS = List.of("classes", "areas_with_classes", "area_edges",
            "bidirectional_area_pairs", "area_cycles", "fan_out_max", "fan_out_avg_x100", "cross_area_internal_refs",
            "main_files", "main_lines", "test_files", "test_methods", "tests_plain", "tests_with_spring");

    private static final String ROOT_PACKAGE = "com.senior.ordertown";
    private static final String OTHER = "other";

    /** The five business areas; also the module names of the package style. */
    private static final List<String> BUSINESS_AREAS = List.of("catalog", "ordering", "inventory", "billing",
            "fulfilment");

    /** Keywords of the name style in the order of brief section 5 (first match wins). */
    private static final Map<String, List<String>> NAME_KEYWORDS = new LinkedHashMap<>();
    /** Class names (substrings) that are area 'other' in the name style. */
    private static final List<String> NAME_OTHER_MARKERS = List.of("Json", "Api", "Lab", "Startup");
    private static final Pattern BASELINE_APPLICATION = Pattern.compile("^Baseline.*Application$");

    static {
        NAME_KEYWORDS.put("catalog", List.of("Catalog", "Product"));
        NAME_KEYWORDS.put("inventory", List.of("Inventory", "Stock"));
        NAME_KEYWORDS.put("billing", List.of("Invoice", "Billing"));
        NAME_KEYWORDS.put("fulfilment", List.of("Shipment", "Fulfil"));
        NAME_KEYWORDS.put("ordering", List.of("Order"));
    }

    private static final Pattern APP_NAME = Pattern.compile("^[A-Za-z0-9_-]+$");
    private static final Pattern IMPORT_LINE =
            Pattern.compile("^import\\s+(static\\s+)?([A-Za-z0-9_$.]+(?:\\.\\*)?)\\s*;.*$");
    private static final Pattern PACKAGE_LINE = Pattern.compile("^package\\s+([A-Za-z0-9_$.]+)\\s*;.*$");
    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_$][A-Za-z0-9_$]*");
    private static final Pattern TEST_ANNOTATION = Pattern.compile("(?<![A-Za-z0-9_$.])@Test(?![A-Za-z0-9_$])");

    /** One import of a source file. */
    private record Import(String name, boolean isStatic) {
    }

    /**
     * One parsed source file: the raw line count and the code with comments and literals removed (one entry per
     * input line, trimmed), the package, the import list and the set of identifiers used in the body.
     */
    private record Source(String path, int lineCount, List<String> code, String pkg, String className, String fqn,
            List<Import> imports, Set<String> words) {
    }

    /** One requested application. */
    private record App(String name, Path dir, String style) {
    }

    private Coupling() {
    }

    /** Entry point: parses the arguments, prints the measurement, exits with 0, 1 or 2. */
    public static void main(String[] args) {
        int status = run(args);
        System.out.flush();
        System.exit(status);
    }

    private static int run(String[] args) {
        List<App> apps = new ArrayList<>();
        Set<String> names = new TreeSet<>();
        String format = "flat";
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (arg.equals("--help") || arg.equals("-h")) {
                emit(USAGE);
                return 0;
            } else if (arg.equals("--app")) {
                if (i + 1 >= args.length) {
                    return usageError("--app needs NAME=PATH:STYLE");
                }
                i++;
                App app;
                try {
                    app = parseApp(args[i]);
                } catch (IllegalArgumentException e) {
                    return usageError(e.getMessage());
                }
                if (!names.add(app.name())) {
                    return usageError("duplicate app name: " + app.name());
                }
                apps.add(app);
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
        if (apps.isEmpty()) {
            return usageError("at least one --app is required");
        }
        if (!format.equals("flat") && !format.equals("table")) {
            return usageError("--format must be flat or table, not " + format);
        }
        for (App app : apps) {
            if (!Files.isDirectory(app.dir().resolve("src").resolve("main").resolve("java"))
                    && !Files.isDirectory(app.dir().resolve("src").resolve("test").resolve("java"))) {
                return usageError("not an app directory (no src/main/java or src/test/java): " + app.dir());
            }
        }
        try {
            Map<String, Map<String, String>> rows = new LinkedHashMap<>();
            for (App app : apps) {
                rows.put(app.name(), measure(app));
            }
            if (format.equals("flat")) {
                printFlat(rows);
            } else {
                printTable(rows);
            }
            return 0;
        } catch (IOException | UncheckedIOException e) {
            System.err.println("coupling: cannot read the sources: " + e.getMessage());
            return 1;
        }
    }

    private static int usageError(String message) {
        System.err.println("coupling: " + message);
        System.err.println();
        System.err.println(USAGE);
        return 2;
    }

    /** Parses NAME=PATH:STYLE; the style is after the LAST colon, so a Windows drive letter in PATH is fine. */
    private static App parseApp(String spec) {
        int equals = spec.indexOf('=');
        int colon = spec.lastIndexOf(':');
        if (equals <= 0 || colon <= equals + 1 || colon >= spec.length() - 1) {
            throw new IllegalArgumentException("--app must look like NAME=PATH:STYLE, not " + spec);
        }
        String name = spec.substring(0, equals);
        String path = spec.substring(equals + 1, colon);
        String style = spec.substring(colon + 1);
        if (!APP_NAME.matcher(name).matches()) {
            throw new IllegalArgumentException("app name must match [A-Za-z0-9_-]+: " + name);
        }
        if (!style.equals("package") && !style.equals("name")) {
            throw new IllegalArgumentException("STYLE must be package or name, not " + style);
        }
        Path dir;
        try {
            dir = Path.of(path);
        } catch (InvalidPathException e) {
            throw new IllegalArgumentException("not a valid path: " + path);
        }
        if (!Files.isDirectory(dir)) {
            throw new IllegalArgumentException("not a directory: " + path);
        }
        return new App(name, dir, style);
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
        List<Import> imports = new ArrayList<>();
        StringBuilder body = new StringBuilder();
        for (String line : code) {
            Matcher importMatch = IMPORT_LINE.matcher(line);
            Matcher packageMatch = PACKAGE_LINE.matcher(line);
            if (importMatch.matches()) {
                imports.add(new Import(importMatch.group(2), importMatch.group(1) != null));
            } else if (packageMatch.matches()) {
                if (pkg.isEmpty()) {
                    pkg = packageMatch.group(1);
                }
            } else {
                body.append(line).append('\n');
            }
        }
        Set<String> words = new LinkedHashSet<>();
        Matcher wordMatch = IDENTIFIER.matcher(body);
        while (wordMatch.find()) {
            words.add(wordMatch.group());
        }
        String fileName = file.getFileName().toString();
        String className = fileName.substring(0, fileName.length() - ".java".length());
        String fqn = pkg.isEmpty() ? className : pkg + "." + className;
        String relative = root.relativize(file).toString().replace('\\', '/');
        return new Source(relative, lines.size(), code, pkg, className, fqn, imports, words);
    }

    /**
     * Removes comments (line and block, also across lines), string literals, character literals and text blocks from
     * Java source lines and trims each result. A literal is replaced by nothing, so a line that is only a literal
     * (a continued string or a text block line) becomes empty. The result has one entry per input line.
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

    // ------------------------------------------------------------------------------------------ areas

    /** The area of a class under the given style. */
    private static String areaOf(Source source, String style) {
        if (style.equals("package")) {
            String prefix = ROOT_PACKAGE + ".";
            if (source.pkg().startsWith(prefix)) {
                String rest = source.pkg().substring(prefix.length());
                int dot = rest.indexOf('.');
                String segment = dot < 0 ? rest : rest.substring(0, dot);
                if (BUSINESS_AREAS.contains(segment)) {
                    return segment;
                }
            }
            return OTHER;
        }
        String name = source.className();
        for (String marker : NAME_OTHER_MARKERS) {
            if (name.contains(marker)) {
                return OTHER;
            }
        }
        if (BASELINE_APPLICATION.matcher(name).matches()) {
            return OTHER;
        }
        for (Map.Entry<String, List<String>> entry : NAME_KEYWORDS.entrySet()) {
            for (String keyword : entry.getValue()) {
                if (name.contains(keyword)) {
                    return entry.getKey();
                }
            }
        }
        return OTHER;
    }

    // ------------------------------------------------------------------------------------------ references

    /**
     * The longest prefix of a dotted name that is a project class (so that an import of a nested type or a static
     * member resolves to its top-level class), or null.
     */
    private static String resolveClass(String dotted, Map<String, Source> byFqn) {
        String name = dotted;
        while (true) {
            if (byFqn.containsKey(name)) {
                return name;
            }
            int dot = name.lastIndexOf('.');
            if (dot < 0) {
                return null;
            }
            name = name.substring(0, dot);
        }
    }

    /** For every main class the distinct project classes it refers to (imports first, same-package words second). */
    private static Map<String, Set<String>> referencesOf(List<Source> main) {
        Map<String, Source> byFqn = new LinkedHashMap<>();
        Map<String, List<Source>> byPackage = new LinkedHashMap<>();
        for (Source source : main) {
            byFqn.putIfAbsent(source.fqn(), source);
            byPackage.computeIfAbsent(source.pkg(), k -> new ArrayList<>()).add(source);
        }
        Map<String, Set<String>> references = new LinkedHashMap<>();
        for (Source source : main) {
            Set<String> targets = new TreeSet<>();
            for (Import imported : source.imports()) {
                String name = imported.name();
                if (name.endsWith(".*")) {
                    String base = name.substring(0, name.length() - 2);
                    String owner = resolveClass(base, byFqn);
                    if (owner != null) {
                        targets.add(owner);
                    } else if (!imported.isStatic()) {
                        for (Source other : byPackage.getOrDefault(base, List.of())) {
                            if (source.words().contains(other.className())) {
                                targets.add(other.fqn());
                            }
                        }
                    }
                } else {
                    String owner = resolveClass(name, byFqn);
                    if (owner != null) {
                        targets.add(owner);
                    }
                }
            }
            for (Source other : byPackage.getOrDefault(source.pkg(), List.of())) {
                if (source.words().contains(other.className())) {
                    targets.add(other.fqn());
                }
            }
            targets.remove(source.fqn());
            references.put(source.fqn(), targets);
        }
        return references;
    }

    // ------------------------------------------------------------------------------------------ metrics

    private static Map<String, String> measure(App app) throws IOException {
        List<Source> main = readAll(app.dir().resolve("src").resolve("main").resolve("java"));
        List<Source> tests = readAll(app.dir().resolve("src").resolve("test").resolve("java"));
        String style = app.style();

        Map<String, Source> byFqn = new LinkedHashMap<>();
        Map<String, String> areas = new LinkedHashMap<>();
        for (Source source : main) {
            byFqn.putIfAbsent(source.fqn(), source);
            areas.put(source.fqn(), areaOf(source, style));
        }
        Map<String, Set<String>> references = referencesOf(main);

        Set<String> areasWithClasses = new TreeSet<>();
        for (String area : areas.values()) {
            if (!area.equals(OTHER)) {
                areasWithClasses.add(area);
            }
        }

        // Area graph between business areas.
        Map<String, Set<String>> edges = new LinkedHashMap<>();
        for (Map.Entry<String, Set<String>> entry : references.entrySet()) {
            String from = areas.get(entry.getKey());
            for (String target : entry.getValue()) {
                String to = areas.get(target);
                if (!from.equals(OTHER) && !to.equals(OTHER) && !from.equals(to)) {
                    edges.computeIfAbsent(from, k -> new TreeSet<>()).add(to);
                }
            }
        }
        int edgeCount = 0;
        for (Set<String> targets : edges.values()) {
            edgeCount += targets.size();
        }
        int bidirectional = 0;
        for (Map.Entry<String, Set<String>> entry : edges.entrySet()) {
            for (String to : entry.getValue()) {
                if (entry.getKey().compareTo(to) < 0 && edges.getOrDefault(to, Set.of()).contains(entry.getKey())) {
                    bidirectional++;
                }
            }
        }
        int cycles = countCycles(edges);

        // Fan-out of the classes of business areas towards classes of OTHER business areas.
        int fanMax = 0;
        long fanSum = 0;
        int fanClasses = 0;
        for (Map.Entry<String, Set<String>> entry : references.entrySet()) {
            String from = areas.get(entry.getKey());
            if (from.equals(OTHER)) {
                continue;
            }
            int fan = 0;
            for (String target : entry.getValue()) {
                String to = areas.get(target);
                if (!to.equals(OTHER) && !to.equals(from)) {
                    fan++;
                }
            }
            fanClasses++;
            fanSum += fan;
            fanMax = Math.max(fanMax, fan);
        }
        long fanAvgX100 = fanClasses == 0 ? 0 : fanSum * 100 / fanClasses;

        // Cross-area use of internals (package style) or of repositories and records (name style).
        int crossRefs = 0;
        for (Map.Entry<String, Set<String>> entry : references.entrySet()) {
            String fromArea = areas.get(entry.getKey());
            for (String targetFqn : entry.getValue()) {
                Source target = byFqn.get(targetFqn);
                String targetArea = areas.get(targetFqn);
                if (style.equals("package")) {
                    if (!targetArea.equals(OTHER) && !fromArea.equals(targetArea) && isInternal(target, targetArea)) {
                        crossRefs++;
                    }
                } else {
                    String simple = target.className();
                    if (!targetArea.equals(OTHER) && !fromArea.equals(targetArea)
                            && (simple.endsWith("Repository") || simple.endsWith("Record"))) {
                        crossRefs++;
                    }
                }
            }
        }

        long mainLines = 0;
        for (Source source : main) {
            mainLines += source.lineCount();
        }
        int testMethods = 0;
        int testsWithSpring = 0;
        for (Source source : tests) {
            boolean spring = false;
            for (Import imported : source.imports()) {
                if (imported.name().startsWith("org.springframework.")) {
                    spring = true;
                    break;
                }
            }
            if (spring) {
                testsWithSpring++;
            }
            for (String line : source.code()) {
                Matcher matcher = TEST_ANNOTATION.matcher(line);
                while (matcher.find()) {
                    testMethods++;
                }
            }
        }

        Map<String, String> values = new LinkedHashMap<>();
        values.put("classes", String.valueOf(main.size()));
        values.put("areas_with_classes", String.valueOf(areasWithClasses.size()));
        values.put("area_edges", String.valueOf(edgeCount));
        values.put("bidirectional_area_pairs", String.valueOf(bidirectional));
        values.put("area_cycles", String.valueOf(cycles));
        values.put("fan_out_max", String.valueOf(fanMax));
        values.put("fan_out_avg_x100", String.valueOf(fanAvgX100));
        values.put("cross_area_internal_refs", String.valueOf(crossRefs));
        values.put("main_files", String.valueOf(main.size()));
        values.put("main_lines", String.valueOf(mainLines));
        values.put("test_files", String.valueOf(tests.size()));
        values.put("test_methods", String.valueOf(testMethods));
        values.put("tests_plain", String.valueOf(tests.size() - testsWithSpring));
        values.put("tests_with_spring", String.valueOf(testsWithSpring));
        return values;
    }

    /** True when the class sits in {@code com.senior.ordertown.<module>.internal} or below it. */
    private static boolean isInternal(Source target, String module) {
        String base = ROOT_PACKAGE + "." + module + ".internal";
        return target.pkg().equals(base) || target.pkg().startsWith(base + ".");
    }

    /**
     * Number of strongly connected components with more than one area, found with a transitive closure (the graph
     * has at most five nodes): two areas are in one component when each can reach the other.
     */
    private static int countCycles(Map<String, Set<String>> edges) {
        Set<String> nodeSet = new TreeSet<>();
        for (Map.Entry<String, Set<String>> entry : edges.entrySet()) {
            nodeSet.add(entry.getKey());
            nodeSet.addAll(entry.getValue());
        }
        List<String> nodes = new ArrayList<>(nodeSet);
        int n = nodes.size();
        boolean[][] reach = new boolean[n][n];
        for (int i = 0; i < n; i++) {
            reach[i][i] = true;
            for (String to : edges.getOrDefault(nodes.get(i), Set.of())) {
                reach[i][nodes.indexOf(to)] = true;
            }
        }
        for (int k = 0; k < n; k++) {
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < n; j++) {
                    if (reach[i][k] && reach[k][j]) {
                        reach[i][j] = true;
                    }
                }
            }
        }
        boolean[] assigned = new boolean[n];
        int components = 0;
        for (int i = 0; i < n; i++) {
            if (assigned[i]) {
                continue;
            }
            int size = 0;
            for (int j = 0; j < n; j++) {
                if (!assigned[j] && reach[i][j] && reach[j][i]) {
                    assigned[j] = true;
                    size++;
                }
            }
            if (size > 1) {
                components++;
            }
        }
        return components;
    }

    // ------------------------------------------------------------------------------------------ output

    private static void printFlat(Map<String, Map<String, String>> rows) {
        for (Map.Entry<String, Map<String, String>> row : rows.entrySet()) {
            for (String key : KEYS) {
                emit("app." + row.getKey() + "." + key + "=" + row.getValue().get(key));
            }
        }
    }

    /** Prints one line with a plain LF (not the platform separator) so that shell scripts never see a stray CR. */
    private static void emit(String text) {
        System.out.print(text + "\n");
    }

    private static void printTable(Map<String, Map<String, String>> rows) {
        List<String> header = new ArrayList<>();
        header.add("app");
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

