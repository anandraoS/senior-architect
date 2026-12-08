# Source listing A - build, configuration and main code

Status: GENERATED / NOT EXECUTED. Produced by `00-foundation/shared/tools/gen-source-listing.sh` from the files on disk; do not hand-edit.
Regenerate after any source change: `bash 00-foundation/shared/tools/gen-source-listing.sh week-05` (run from the repository root).

Build file, environment template, ignore rules, container and database initialisation files (when present), configuration and every main source file.

Every file is shown completely. The sha256 lets you check that a copy of the file is identical to the one listed.

## Index

| # | File | Lines | sha256 |
|---|---|---|---|
| 1 | `pom.xml` | 84 | `a61f38a98a03b59c017df203c5f6b9a06344968abfb7cef7e64f43415728230d` |
| 2 | `env.example` | 14 | `a34aa8e7e3556f29e4b422751e4bfb86d434332e4385a6c62ddba1ba1b88831a` |
| 3 | `.gitignore` | 10 | `d903fb3863fd640fa65d3ca6de87da79b8bceb002894173b3601f8a6041b2e04` |
| 4 | `src/main/java/com/senior/payplay/PayPlayApplication.java` | 27 | `a41932fb70ddf9578a1fa88d9e29712f0434e2776b3dd4c54b8dc6c339b528e0` |
| 5 | `src/main/java/com/senior/payplay/api/AdminController.java` | 71 | `1d0321007bd6741695197eb36e8c7f0b2f057c0ad43e29ab13c8c76091e12875` |
| 6 | `src/main/java/com/senior/payplay/api/ApiErrors.java` | 95 | `eb7c8f790f6ccce66b9e1811c9cb202f90055012c08765bc14a623512ce4f34f` |
| 7 | `src/main/java/com/senior/payplay/api/ApiExceptionHandler.java` | 119 | `f0e563726ee1d2a26c76d2b0a49dd5c758b5b9b63cd78cf2da6ccfe9f5ccff4c` |
| 8 | `src/main/java/com/senior/payplay/api/BodyLimitFilter.java` | 92 | `49a29d6b30e566d542e00913826b24b4e61776bd9c607403a56e6120b6381666` |
| 9 | `src/main/java/com/senior/payplay/api/BodyReader.java` | 140 | `d3f155c9840e6062d30436317c81dfc5ba31fb7a2ba7af9edc70545388c0c9c1` |
| 10 | `src/main/java/com/senior/payplay/api/ErrorBody.java` | 27 | `3454e2b2fce8e162c46eb1d0916ea962dd8b54c2a69a6022e2873f3c1f91768e` |
| 11 | `src/main/java/com/senior/payplay/api/LabController.java` | 267 | `ec5489d06b6de4109f5337cadb6c54eba01e8063a369ed05d1cacad8d21da668` |
| 12 | `src/main/java/com/senior/payplay/api/LabDisabledController.java` | 22 | `34d12d9aa2b55ff3b79cd19f3ade90a2da2e0855107ffeec90ec7c15a71c91b5` |
| 13 | `src/main/java/com/senior/payplay/api/Limits.java` | 31 | `a5eb84c9d93b9e01832cbe2ecdf2f62f26d307cbf717653bd46b0e7b62542fde` |
| 14 | `src/main/java/com/senior/payplay/api/NoStoreFilter.java` | 36 | `4a9b2b652224982e9860da44ad0ced508cf384b60814edf289c20a54354c0500` |
| 15 | `src/main/java/com/senior/payplay/api/PaymentController.java` | 178 | `3647f7f918ccbb7da80920e5bc24d4ad4fda44c2b1fa996d68c94c7ac3caa0be` |
| 16 | `src/main/java/com/senior/payplay/api/ProviderController.java` | 46 | `16d382ea04f7a60cb5ea66214325eb9b47eec45bfd1b90edaf1b331b4b58c212` |
| 17 | `src/main/java/com/senior/payplay/api/RequestIdFilter.java` | 43 | `6cae4646465463bffdc33a2c82def197327ae1fef993c78a9b1ee505fc2ff401` |
| 18 | `src/main/java/com/senior/payplay/api/RequestStatsFilter.java` | 55 | `36dbf563406241381d5aaff4afe280a20ca552fb70bc5017651add6a30f46ab4` |
| 19 | `src/main/java/com/senior/payplay/api/Responses.java` | 48 | `7985913dd20ae6e81d44b6108228a7ed5516fb66de835377cdf02a08a238ee63` |
| 20 | `src/main/java/com/senior/payplay/api/WebhookController.java` | 72 | `bcdf4d3b034296935b3b8b6a149952c45b50afdd6c284cbab385a95c6f3697a6` |
| 21 | `src/main/java/com/senior/payplay/config/InProcessWebhookEmitter.java` | 64 | `6701bb3464d510489a38f8d75d8d8ab432c7bbf01cfb1f56a5df1a076b952789` |
| 22 | `src/main/java/com/senior/payplay/config/LabResetService.java` | 85 | `1cf0f8a7750d940e30b862cca8b57e80eb90315610806524d6289eed014b5f96` |
| 23 | `src/main/java/com/senior/payplay/config/LabVendors.java` | 91 | `0cf7ebd5a1ab352cf8f859725bc40e32c6ebb2e4df7e0b8aa7414e681a59e762` |
| 24 | `src/main/java/com/senior/payplay/config/PatternCatalog.java` | 126 | `1b5ea8116ce0bae40a9abe930166bc54f3e6ad6d408ca366897acd3b467a31d5` |
| 25 | `src/main/java/com/senior/payplay/config/PayPlayProperties.java` | 74 | `d7e09f803c17c2b486041d13dabfb94628a258c42ee6b1d45ca456646bacfe55` |
| 26 | `src/main/java/com/senior/payplay/config/ServiceBeans.java` | 185 | `c41ac786da77c6068a05a1d04212198a2a46b5bfaeed717d83418a7dde4e447e` |
| 27 | `src/main/java/com/senior/payplay/config/ServiceStats.java` | 159 | `3f9a404c401a32668a77322bb20bbe1aa68a7818617cd339a4045f1683c82621` |
| 28 | `src/main/java/com/senior/payplay/config/StartupChecks.java` | 127 | `1f19a5f293ac102f415b73477f9aface210dd328bdc6ad854005b35de8640110` |
| 29 | `src/main/java/com/senior/payplay/core/Errors.java` | 125 | `9052ba87d3a444627f12cf66bc4fc7abe65c4eb94a7fb6b92b98412e7e96e05d` |
| 30 | `src/main/java/com/senior/payplay/core/PayCommand.java` | 14 | `7be7309491679f88e5484b70b68030eacdf11d527e3f545475f11195fb356492` |
| 31 | `src/main/java/com/senior/payplay/core/PaymentFacade.java` | 39 | `3377cd4896469100b6a3dd1bcbbd2865bebf441e1176c6f7eefbdd4abffd92df` |
| 32 | `src/main/java/com/senior/payplay/core/PaymentService.java` | 435 | `c335aa51cd45d0192a4ca97ce21d6a5cc8b69a96c77b690aecc4ea5ef091b55a` |
| 33 | `src/main/java/com/senior/payplay/core/PaymentStore.java` | 97 | `c07178e1bf50ba32137b0115ae38b117b7798ea59b75c474a318e0c28b8c2ef6` |
| 34 | `src/main/java/com/senior/payplay/core/Reconciler.java` | 143 | `12964841ccd7f6b58e547a98bfa890eddffbf603ef951fd48ea524ed2a6ed785` |
| 35 | `src/main/java/com/senior/payplay/core/RefundCommand.java` | 9 | `b7d6ce1a5aefb2e5b3e19762d28fea5fc6bafbf13fad8a27f1ad7aee53e4c25a` |
| 36 | `src/main/java/com/senior/payplay/core/RequestValidation.java` | 95 | `2f5326206a05acb3770721c8651ac69abc09d73f3c87789861c84c3865bc2071` |
| 37 | `src/main/java/com/senior/payplay/core/StrictJson.java` | 154 | `295d5bfcfdec0ea84e0a5491921beb6f1041717f03e17e68bd56fb76d41078c3` |
| 38 | `src/main/java/com/senior/payplay/core/Transitions.java` | 72 | `51d20d69de9cb7f96537dadae5ea1aa8f5ec28515245bb646405fd55c242e155` |
| 39 | `src/main/java/com/senior/payplay/core/ViewMapper.java` | 48 | `ea723f8d77270f09941d2de366043447dcd975ac0058f541958b08f287a9d5f7` |
| 40 | `src/main/java/com/senior/payplay/core/WebhookProcessor.java` | 133 | `4bb4cc3b0ccdb34cc4b28c4285427e421787068cc6399a99596ba5a8f47cde81` |
| 41 | `src/main/java/com/senior/payplay/core/WebhookSigner.java` | 54 | `7c72db9ff2758e55617ea319634aa1c6e699ce7469670093fc3c42b036b97965` |
| 42 | `src/main/java/com/senior/payplay/core/method/CardHandler.java` | 24 | `97536b81993ac4c79c5d3de049910aae16b75dbf183d0bda856faef0a4189123` |
| 43 | `src/main/java/com/senior/payplay/core/method/MethodHandler.java` | 23 | `f9f8b5ea57de90d377f4b2a547116c485b2b0ed7bc8adce9fb0a2a377e30f17d` |
| 44 | `src/main/java/com/senior/payplay/core/method/MethodHandlers.java` | 37 | `fd86b68d3ab509af5e83ea8dda0a11401e1cb53bd71ac4464585d2da85d067ee` |
| 45 | `src/main/java/com/senior/payplay/core/method/RegexMethodHandler.java` | 48 | `7395b32c0ecd8c939f84c8a5a27cce3a1710c05639abb23d4c550f62eaccb2af` |
| 46 | `src/main/java/com/senior/payplay/core/method/UpiHandler.java` | 25 | `9e6b2a47ed99d6853bee84368c28d9a43dc9ffd8847b573df41125e15778e2bb` |
| 47 | `src/main/java/com/senior/payplay/core/method/WalletHandler.java` | 21 | `6f475cdfe57ef652467eb41d84ffe7c8cf61f155ad50470e57fd9864210c3368` |
| 48 | `src/main/java/com/senior/payplay/core/view/PayResult.java` | 8 | `e56301d6e5df4e6b42e7328bbd7016a8a06fec9bea2f8d770bc94649cb7cefe7` |
| 49 | `src/main/java/com/senior/payplay/core/view/PaymentEventView.java` | 5 | `f9db06030858659947500f451cb2a138fd5286174e4f9362450bf13362eb34da` |
| 50 | `src/main/java/com/senior/payplay/core/view/PaymentView.java` | 11 | `dd7eb2be5a92fd97a409ca286ad80e8b9e96e5e4333a4f05133e139ec44fc040` |
| 51 | `src/main/java/com/senior/payplay/core/view/ProviderView.java` | 7 | `90a4815e5f952d186f98563a27139bc1b986702e610bdf11545fec53c270a176` |
| 52 | `src/main/java/com/senior/payplay/core/view/ReconcileItem.java` | 5 | `b176ac63d8ec2ec470c721dfdf692b8ebcd36f33083678c9af344bbf72b4327f` |
| 53 | `src/main/java/com/senior/payplay/core/view/ReconcileReport.java` | 12 | `9018b5e8f44d81b54fbd3dc94ca81126c9af97de36eab651f4bbeca44b64ce4d` |
| 54 | `src/main/java/com/senior/payplay/core/view/RefundResult.java` | 5 | `5e9e371f069d953c6d19683b16abc4170b66113cae0f1d60ba930f3be3c48aa8` |
| 55 | `src/main/java/com/senior/payplay/core/view/RefundView.java` | 6 | `916b153d88fb037cc4dbb15c41918ceb507c63857df5cf790ee40717be6d4a56` |
| 56 | `src/main/java/com/senior/payplay/core/view/WebhookResult.java` | 8 | `8a70093cae620c6098ec5c2e4068c5157538690edb970482abc71296a174dac3` |
| 57 | `src/main/java/com/senior/payplay/domain/IllegalTransitionException.java` | 30 | `5e881da488dd7d59f5222369ff71b1f5910e0c329d872915d0e0822a656dd550` |
| 58 | `src/main/java/com/senior/payplay/domain/Order.java` | 7 | `e52fbdf719b9f1f9a053385bf92f8f21d2ab326e827578f619dfae44ada20c35` |
| 59 | `src/main/java/com/senior/payplay/domain/OrderCatalog.java` | 41 | `4e5bc19af6d940e75c80297db79377ef8de4039f5515e330ea1aa22ab715a526` |
| 60 | `src/main/java/com/senior/payplay/domain/PayPlayException.java` | 31 | `fdd2c6371ea42e87fe02fe8bf0ce5c6c839d529facfc6dde4ff6b0f3a4ebf83d` |
| 61 | `src/main/java/com/senior/payplay/domain/Payment.java` | 224 | `d08811bedb1e70a3182c2e5b2ec38c285201ce9001750c8b911f679435af6290` |
| 62 | `src/main/java/com/senior/payplay/domain/PaymentEvent.java` | 11 | `db8eae2e63cd59a7c447e4575c01ad59a10e58e8fb0b56e23f23345ee1b58626` |
| 63 | `src/main/java/com/senior/payplay/domain/PaymentMethod.java` | 27 | `8d5af3fb535e966f28c0cae2c6e24869872225895473f4b7b56b5662b5b4a6a5` |
| 64 | `src/main/java/com/senior/payplay/domain/PaymentRequest.java` | 83 | `63693050c06678334d8b1d0573d9a34bfddf52353c912eebcc9cc0c05c6fa981` |
| 65 | `src/main/java/com/senior/payplay/domain/PaymentStatus.java` | 23 | `3611491d532bc54deac2fae2888cad9c505f9e16bb26ba9ceff765b7c6bdb816` |
| 66 | `src/main/java/com/senior/payplay/domain/PaymentTrigger.java` | 29 | `3a7a7a5e8951e94584b77d59fae5895a7c5215a2ba4d783e4a1693bf72a30a34` |
| 67 | `src/main/java/com/senior/payplay/domain/Refund.java` | 9 | `fa73eb6fbed4dbfae216cd4f49746d139043842ea5c1a8500b01bcb6460a09cd` |
| 68 | `src/main/java/com/senior/payplay/domain/state/AbstractPaymentState.java` | 46 | `105126b6a76e94305090339da1d63d10ac00c0d37a40932eafabfd28f639b419` |
| 69 | `src/main/java/com/senior/payplay/domain/state/CreatedState.java` | 26 | `31738145bd5a2b441985198cb1ea0c98527ff0289324abb58d13ee22b943b9e1` |
| 70 | `src/main/java/com/senior/payplay/domain/state/DeclinedState.java` | 19 | `3733e2c751bf5abe2835ea2e0bc2c19aefd639a45fcc2bde6dd5714dccef2b1c` |
| 71 | `src/main/java/com/senior/payplay/domain/state/FailedState.java` | 19 | `21ffddcdef7b9bfd5221fe69241a5ea05fac47ea64aa4a3e5fcb893c73536f99` |
| 72 | `src/main/java/com/senior/payplay/domain/state/PartiallyRefundedState.java` | 27 | `4911059de3f29255792f21bed7c09c2fe7ef5cc3c1a0d0aad94ed7f087d03b67` |
| 73 | `src/main/java/com/senior/payplay/domain/state/PaymentState.java` | 28 | `5da8f3157474890a164f7d624b9ed26914be2d2464b29a1ea0e0f86cb5d1ff6c` |
| 74 | `src/main/java/com/senior/payplay/domain/state/PaymentStates.java` | 35 | `8fe86f6818ee969d2e1717fe99ee37af757ed7109fdb91168bdbe3d73d2fb006` |
| 75 | `src/main/java/com/senior/payplay/domain/state/PendingState.java` | 29 | `a777b7bb197a3040a0e43eefa5a18d8ff69b7b6bfcb319c8e6bd29106463bf27` |
| 76 | `src/main/java/com/senior/payplay/domain/state/RefundedState.java` | 19 | `b57e5c189263ea6349676fbd2b0169812c3780a1bb025d074b87fc4b3bbd4298` |
| 77 | `src/main/java/com/senior/payplay/domain/state/SucceededState.java` | 26 | `895f41301358fddb1b304969fc8dac9d6e2ac21a6dea34a8f9a17aa7ae9333aa` |
| 78 | `src/main/java/com/senior/payplay/domain/state/UnknownState.java` | 28 | `79ec73371ee44a8ca45023a6a0d17e2f85578743b7b49ab36e079df75c1d42f6` |
| 79 | `src/main/java/com/senior/payplay/idempotency/IdempotencyRegistry.java` | 157 | `1aa3af87c892469acc65a3d8617b57c18503f7fad8522916214e15f130d0ad10` |
| 80 | `src/main/java/com/senior/payplay/lab/Args.java` | 165 | `6805ceadaf43e2e2d0b1c6b898bbd3f6195ecac1109f1792f1d4f944432d9c0b` |
| 81 | `src/main/java/com/senior/payplay/lab/ChangeCostCommand.java` | 172 | `dffdecbfa3df110f313051cd723886e6164913ef231c553b7162472690ba9ac7` |
| 82 | `src/main/java/com/senior/payplay/lab/Cli.java` | 116 | `5172487fd36341e1bb70fb855e1e4c00cfb9c051b1b47c8ce62c16bf1024b4ba` |
| 83 | `src/main/java/com/senior/payplay/lab/DuplicatesCommand.java` | 157 | `b26842ff08ac618f45fb1d11a26eb714cdd0e039acac3757b115f95ec2fe51f5` |
| 84 | `src/main/java/com/senior/payplay/lab/Http.java` | 74 | `ef168968ae2485e9ca1c188d92d52260724e8052977bef64e42f15eaec18f0aa` |
| 85 | `src/main/java/com/senior/payplay/lab/Json.java` | 201 | `2952a30b55aeed612660d252d262d2b31809fa40b099cc96d1e6ecd1cf614540` |
| 86 | `src/main/java/com/senior/payplay/lab/Loopback.java` | 71 | `a6d3540030cc516949c2310bf408dea9690f8f6779801fde637331e1d49f9827` |
| 87 | `src/main/java/com/senior/payplay/lab/TimelineCommand.java` | 80 | `46205ffc03645864da720e4a34f83b1c48dedf31f7e8be4921135ffe1f22b734` |
| 88 | `src/main/java/com/senior/payplay/lab/WebhookCommand.java` | 148 | `2f3ec1d482f4cbe4408456541090c6dd80ce15f8d362ece512711e7e46ec9c37` |
| 89 | `src/main/java/com/senior/payplay/legacy/LegacyPaymentProcessor.java` | 414 | `a0b3975b781b91ad9f708006e214dce18887c50e02e6dbb6d084a4c53812097f` |
| 90 | `src/main/java/com/senior/payplay/observer/AuditTrailListener.java` | 36 | `5e690a6a267845a06d72a52aed8b1a5972ddc6d59e9614996ccc1bb2cad9a898` |
| 91 | `src/main/java/com/senior/payplay/observer/CounterListener.java` | 32 | `918bab44d448607de6bb563bd34ab48d2942ee7b7aee37478841d0a45dde4fb8` |
| 92 | `src/main/java/com/senior/payplay/observer/FaultyListener.java` | 30 | `679a3c81b21a7a0309c9632480b31b3daefb4ae6e9b6ae6003a826b40d5f9c05` |
| 93 | `src/main/java/com/senior/payplay/observer/PaymentDomainEvent.java` | 68 | `fdf559f7e0c9e89dbe278ac36eed9e76707fe4ce4d332f89ce4b401f6437e139` |
| 94 | `src/main/java/com/senior/payplay/observer/PaymentEventBus.java` | 68 | `4a69224615c00b7edb512b7ca646af08f4787ce8fd7f607fd2560f4c832b2823` |
| 95 | `src/main/java/com/senior/payplay/observer/PaymentListener.java` | 11 | `bf7b1c7811a92474b01cc89cbd5aa16243eaba0830b735862ecc70ed9f60e585` |
| 96 | `src/main/java/com/senior/payplay/observer/Receipt.java` | 11 | `8293b2f57edbd5b39ff0586e486a3db9263645d499ed79f6be7bcf7b206b4103` |
| 97 | `src/main/java/com/senior/payplay/observer/ReceiptListener.java` | 82 | `0ca703f15a2bd6d9775f200ccdbd919529d7dfbb3737b894bfa18e9ad8221e17` |
| 98 | `src/main/java/com/senior/payplay/port/ChargePort.java` | 10 | `8e650ac1b0183b7d84ca2df881ee19c07c730a500bd5cedb09b4ff3ed145504b` |
| 99 | `src/main/java/com/senior/payplay/port/PaymentProvider.java` | 13 | `0432753b1656b8c26c3c7fef1e4a27c31c0e8aa0aaf107662a02c9368ca72e6a` |
| 100 | `src/main/java/com/senior/payplay/port/ProviderCapabilities.java` | 21 | `39034288336cba7ac34b807ade41b34a94b0233b5f466ff6cc0021f67230edc6` |
| 101 | `src/main/java/com/senior/payplay/port/ProviderCharge.java` | 83 | `7c2ea96c8cb73b5ff50149a4f1f90c06be9a8d073028049a3c4a232ee0bd9861` |
| 102 | `src/main/java/com/senior/payplay/port/ProviderCodes.java` | 44 | `e3815e9340681dc342f1f582d58542d30dd58c7a54241d6df60b57ed949d8327` |
| 103 | `src/main/java/com/senior/payplay/port/ProviderRefund.java` | 8 | `2cb11da561a8096ebd851e2ad4fa6ba85f86264abfde173279f7a86352518d44` |
| 104 | `src/main/java/com/senior/payplay/port/ProviderResult.java` | 56 | `56b82b63cf29446706301c790cf3d7082262d853cf74a5e40cadb7a99994ab1c` |
| 105 | `src/main/java/com/senior/payplay/port/RefundPort.java` | 7 | `79cd6b81679ac67fcd5ca99b16c44e1136d820d461ab1ccfad1bc41e729fd552` |
| 106 | `src/main/java/com/senior/payplay/port/StatusPort.java` | 12 | `74a447b9398d197d93dcc5e0b8fedf3dbe39e2c0120b9a2821f266b796948977` |
| 107 | `src/main/java/com/senior/payplay/provider/AbstractProviderAdapter.java` | 132 | `4588f815b736eff09c78d5437d10e43971032437a0dbcd13da2c59d52387d3c3` |
| 108 | `src/main/java/com/senior/payplay/provider/CardCoAdapter.java` | 82 | `909f615dbab627724a69744758d2b09cb25675d41c95a1644057c75ebd265667` |
| 109 | `src/main/java/com/senior/payplay/provider/CardCoBlueprint.java` | 31 | `ceb6b2cddb1608d404add99d5275d22058141f72751762cb62671571a1e77203` |
| 110 | `src/main/java/com/senior/payplay/provider/ProviderBlueprint.java` | 19 | `59e4f51526dfd5a5243c068936e39cec9f93230dcc564a3c2bd4cd92c15775d1` |
| 111 | `src/main/java/com/senior/payplay/provider/ProviderFactory.java` | 90 | `e59bdcd04eb604065f4ef893ddda8776c8be1be9115b42a03d0649abbee1c38c` |
| 112 | `src/main/java/com/senior/payplay/provider/ProviderRegistry.java` | 51 | `5c6d177f90bc20c976386dfd05fe5952b8ca361a3f57d76533d9fc5fab470d79` |
| 113 | `src/main/java/com/senior/payplay/provider/UpiNetAdapter.java` | 81 | `9316512bd7b1d0e6942cacb3f88cd1e423d1a75ce39d251b5a6a72921e4c54ab` |
| 114 | `src/main/java/com/senior/payplay/provider/UpiNetBlueprint.java` | 31 | `a97c82a519c9a3379604cfd906a85a41b09b7e0ebb1151aed1bba429d25e94da` |
| 115 | `src/main/java/com/senior/payplay/provider/WalletlyAdapter.java` | 87 | `122587611e980839e6879b718f3fddc467d8527ea52534ec21709f5b2eb00520` |
| 116 | `src/main/java/com/senior/payplay/provider/WalletlyBlueprint.java` | 31 | `21d632d250af221c512ebe98cad4bb03d49e65615bc841caaa99bfe1a9883966` |
| 117 | `src/main/java/com/senior/payplay/provider/WebhookEmitter.java` | 15 | `d7b842c1509304a22fdc811b2df3664681f9f43cd6fe925fe09a74e56204fc75` |
| 118 | `src/main/java/com/senior/payplay/provider/ZenPayAdapter.java` | 85 | `ad6bd4f710555128d1a5f291df5445dcd6bac902d236aba1a3848d24bed370f8` |
| 119 | `src/main/java/com/senior/payplay/provider/ZenPayBlueprint.java` | 34 | `7ae42b03299cf53b9bf9f06430db6db593bb8ffc0786908a1094934d85716d2e` |
| 120 | `src/main/java/com/senior/payplay/provider/decorator/MeteredProvider.java` | 69 | `5fca53940fa981da88ce1c284cf0982f1bb942148d07da88ad67bed765232d16` |
| 121 | `src/main/java/com/senior/payplay/provider/decorator/ProviderMetrics.java` | 96 | `d5951938573d13eaead49b43e6b9098dd0d89f480eac021f4580d999f70c3b5e` |
| 122 | `src/main/java/com/senior/payplay/provider/decorator/TimeoutGuardProvider.java` | 101 | `546f30b0a4851cdcfeeccb5017979c8c66c3acd8a7c1afe49c26c850262df402` |
| 123 | `src/main/java/com/senior/payplay/provider/fee/FeePolicy.java` | 14 | `03362ac7ff0150f73c2fbf1400f045697be3baec635b8a0a11ff0bb17d68ed01` |
| 124 | `src/main/java/com/senior/payplay/provider/fee/FlatFee.java` | 21 | `e67356352959a57787c17d447ae04f149bd8521dbca7b1cfeca6508f36e90e27` |
| 125 | `src/main/java/com/senior/payplay/provider/fee/PercentFee.java` | 26 | `41e4bd86e9bcf6239cc82aa251b2cc9909dd3336a4d5d9c444469a7b72c84560` |
| 126 | `src/main/java/com/senior/payplay/provider/routing/ByMethodRouting.java` | 23 | `1f3b61df0c955a75be79e0da5115263db8f4ed350a6d801d61224db04d4fac6f` |
| 127 | `src/main/java/com/senior/payplay/provider/routing/FailoverRouting.java` | 25 | `0a5416f3c0ca9e5384d14d90467505152a1024521ae6b22c390a93b286efea04` |
| 128 | `src/main/java/com/senior/payplay/provider/routing/LowestFeeRouting.java` | 39 | `7f692a8a2996ca35e6ce638c79c34fb0584abd2af85000de6cc43bc72a55c7b9` |
| 129 | `src/main/java/com/senior/payplay/provider/routing/RoutingMode.java` | 26 | `2c7afb7ec2b872b8a5c2495cad26e11104eadc1b3a2bab2354a90b77b5a1efa6` |
| 130 | `src/main/java/com/senior/payplay/provider/routing/RoutingRequest.java` | 15 | `795f10ddbf8961b80de888b26ac9bd32c8e54ca0d4188dcbfa395c803684db0c` |
| 131 | `src/main/java/com/senior/payplay/provider/routing/RoutingStrategy.java` | 18 | `24f8d0b3f4f2322b1e74c67360e8a2ef542e05800b06f955f198f5f99dc5557b` |
| 132 | `src/main/java/com/senior/payplay/provider/routing/RoutingSupport.java` | 23 | `d4cefc52542207a04ad6030495b1438a504fddf69fcf4b02fd53243f02944924` |
| 133 | `src/main/java/com/senior/payplay/provider/routing/SwitchableRouting.java` | 42 | `55e51afb811da4635c2fb7d33249df22b4ff2aeee6d43cca72e1707c3dbee6dd` |
| 134 | `src/main/java/com/senior/payplay/provider/vendor/CardCoClient.java` | 117 | `147a7f483957af25c06365a35905c6dfaab521d0152d4690863a046fa0d8e582` |
| 135 | `src/main/java/com/senior/payplay/provider/vendor/CardCoRefundRequest.java` | 5 | `4e609a4f1429898c89a418efa878e804d71f236cc5de7c5bd375cc9491b54fbc` |
| 136 | `src/main/java/com/senior/payplay/provider/vendor/CardCoRequest.java` | 11 | `72b8bc75363fced7c1cd546bdc64f722e73eb3b94a2e15e517c717c294d5756f` |
| 137 | `src/main/java/com/senior/payplay/provider/vendor/CardCoResponse.java` | 15 | `9d8e7329857721cf8b2d0518aaf0eecff6f4f6b9c370fce2178de5c38dda3904` |
| 138 | `src/main/java/com/senior/payplay/provider/vendor/CardCoUnavailableException.java` | 11 | `f9617c59a5af2c0b1b75ce6d8a38981f16a4817f126fe87b2ad5b4d2e7e7f7bd` |
| 139 | `src/main/java/com/senior/payplay/provider/vendor/UpiCollectRequest.java` | 5 | `2d124babc5be794b1f7a28e6d686dc26c8b430e8a630f2194af837bc1e98fce8` |
| 140 | `src/main/java/com/senior/payplay/provider/vendor/UpiNetGateway.java` | 158 | `d6fea9c7390dba448533ee985b9b631f768bfa0d19f26035ac289b639db6696d` |
| 141 | `src/main/java/com/senior/payplay/provider/vendor/UpiNetUnreachableException.java` | 11 | `3deae5115181cbe68c7b008b36fc092d9606f9c956c3d3e30b9304a29e11c823` |
| 142 | `src/main/java/com/senior/payplay/provider/vendor/VendorControl.java` | 53 | `890eb77ad0736912769688e3be78b76c67d1bbebb96538df21023e27c828f2c2` |
| 143 | `src/main/java/com/senior/payplay/provider/vendor/VendorLedger.java` | 115 | `74772977d1530bad9a840856978f2a6bd4ae639b064f911dd949926b4d575956` |
| 144 | `src/main/java/com/senior/payplay/provider/vendor/VendorMode.java` | 9 | `a6ee7c9db8175f6cb445d6aa5d43f313771e4df4f14b06db7322ed49d8a9693d` |
| 145 | `src/main/java/com/senior/payplay/provider/vendor/VendorSimulators.java` | 110 | `f87f80909d99d79af679acb22caa9ecd3f958f748e1a06b77523a06935cc13d3` |
| 146 | `src/main/java/com/senior/payplay/provider/vendor/VendorSnapshot.java` | 16 | `6fd2b8cfa2250a75425f4e5afc2b73ebe007ae7fbac8ed20e7bb78e5a1b1ec34` |
| 147 | `src/main/java/com/senior/payplay/provider/vendor/VendorSupport.java` | 60 | `86e2c3031a652631fee496da25775721a66b5eea6dc4b411f293fd3536f77607` |
| 148 | `src/main/java/com/senior/payplay/provider/vendor/WalletDebit.java` | 10 | `a2f160655e90915be4621b15dd1b2585efc5729b07cf6c8c36dd647849465f52` |
| 149 | `src/main/java/com/senior/payplay/provider/vendor/WalletDebitResult.java` | 8 | `10ef308022a3a599987effded3a8f65ce7fdb9cb6462c1848ff3640682b5225b` |
| 150 | `src/main/java/com/senior/payplay/provider/vendor/WalletRefundResult.java` | 5 | `6262bf2a3ed9c55733cdbfc5510ba5246c8881e72e7fdade030f9a3d7ba8583c` |
| 151 | `src/main/java/com/senior/payplay/provider/vendor/WalletlyApi.java` | 102 | `e510f360fecfa6c119e4213dacdc48245c1eaf0ccb79b2545b1dbcdaec673682` |
| 152 | `src/main/java/com/senior/payplay/provider/vendor/WalletlyDownException.java` | 11 | `16ae86188baf25d9bcb20e577944f048d1a3dbdbfa3876b00ec2ef0ee6cd50a6` |
| 153 | `src/main/java/com/senior/payplay/provider/vendor/ZenPayClient.java` | 111 | `f40a789d83631219d54da939c731ea4f834ef935ca1bc2305c7d654d82f00942` |
| 154 | `src/main/java/com/senior/payplay/provider/vendor/ZenPayConnectionException.java` | 11 | `5829da126263ef499f6fad4a41f747d6eac819c610d52a75e9aaab47c52d0792` |
| 155 | `src/main/java/com/senior/payplay/provider/vendor/ZenPayOrder.java` | 10 | `bd70622e62ef220eed1710d609c2ae7b4889e51b4c56cdee80f170099eb10ac8` |
| 156 | `src/main/java/com/senior/payplay/provider/vendor/ZenPayRefundOrder.java` | 5 | `1f51028606740806a17358618a8f7bcc560ab79907fd721753b4b5ceb48e0fe0` |
| 157 | `src/main/java/com/senior/payplay/provider/vendor/ZenPayResult.java` | 14 | `a8ef93cb09a6fe44b92deb7ebe10436edf9dd325cab199d5e2841941740e1a20` |
| 158 | `src/main/resources/application.properties` | 41 | `6ed7c8d02b6594d2ab315a5de88696c70c9fd98945d3112da87b4086e7c87e44` |

## `pom.xml`

`````xml
<?xml version="1.0" encoding="UTF-8"?>
<!--
  PayPlay (Week 05) - single-module Maven build.
  GENERATED / NOT EXECUTED: nothing here was resolved, compiled or run on the generation machine.
  Spring Boot 4.0.0 is the pinned release for this curriculum. The Boot 4.0.0 starter names used below
  (spring-boot-starter-webmvc, spring-boot-starter-actuator, spring-boot-starter-test) are UNVERIFIED: check C-01 in
  docs/17-VERIFICATION.md first. No Maven Wrapper is committed. No database, no extra library: the payment providers
  are in-process simulators and the lab Cli uses JDK classes only.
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
    <artifactId>payplay</artifactId>
    <version>1.0.0</version>
    <name>payplay</name>
    <description>Week 05 - PayPlay simulated payment gateway: design patterns laboratory (fictional shop, simulated providers)</description>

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
            <artifactId>spring-boot-starter-actuator</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <finalName>payplay</finalName>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <configuration>
                    <!-- Explicit: com.senior.payplay.lab.Cli also has a main method. -->
                    <mainClass>com.senior.payplay.PayPlayApplication</mainClass>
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
                      One forked JVM, test classes strictly one after another: the Spring tests share one in-memory
                      gateway and reset it before each test, so parallel execution would corrupt them.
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
# PayPlay (Week 05) environment template.
#
# The spec names this file ".env.example"; the generation tool refuses to write paths starting with ".env", so the template is stored
# as "env.example". On the Mac, if you want the dotted name:  cp env.example .env
# scripts/lib.sh reads KEY=VALUE lines from ".env" for the ONE key below only (it never sources the file as shell code, and an exported
# variable always wins over the file). ".env" is git-ignored. A command-line flag of scripts/start.sh always wins over both.
#
# NO SECRETS ARE STORED HERE. The webhook secret and the admin token are generated randomly at every start by scripts/start.sh into
# .run/ (mode 600, git-ignored) and travel only through the environment of the JVM, the lab Cli option --secret-file and curl's stdin
# configuration, never through a command line. Do not add a secret or token to this file: the scripts ignore PAYPLAY_WEBHOOK_SECRET
# and PAYPLAY_ADMIN_TOKEN from here.

# Heap (-Xmx) of the PayPlay JVM started by scripts/start.sh (flag: --heap)
PAYPLAY_HEAP=512m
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

## `src/main/java/com/senior/payplay/PayPlayApplication.java`

`````java
package com.senior.payplay;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * PayPlay (Week 05): a simulated payment gateway used as a design-pattern laboratory. Fictional shop, fictional providers,
 * no real payment network, no persistence. HTTP on 127.0.0.1:20501.
 *
 * <p>Principle shown: Indirection. This class only starts the container; every collaborator is wired in
 * {@code config.ServiceBeans} so the core never learns which concrete provider or engine it runs with.
 * GENERATED / NOT EXECUTED.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class PayPlayApplication {

    /**
     * Starts the application.
     *
     * @param args command line arguments (properties such as {@code --payplay.lab.enabled=true})
     */
    public static void main(String[] args) {
        SpringApplication.run(PayPlayApplication.class, args);
    }
}
`````

## `src/main/java/com/senior/payplay/api/AdminController.java`

`````java
package com.senior.payplay.api;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.payplay.config.PayPlayProperties;
import com.senior.payplay.core.PaymentFacade;

import tools.jackson.databind.json.JsonMapper;

/**
 * {@code POST /api/v1/admin/reconcile}: resolves PENDING and UNKNOWN payments against the providers' own records.
 * 503 {@code admin_disabled} while no admin token is configured (secure default: no token, no operation), 401
 * {@code unauthorized} for a missing or wrong {@code X-Admin-Token}. The comparison takes the same time for any content and any
 * length: both sides are hashed with SHA-256 first and the digests are compared with {@link MessageDigest#isEqual}
 * (known defect 10: one shared token, no rotation, no rate limit).
 */
@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final PaymentFacade facade;
    private final PayPlayProperties props;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param facade the single seam to the payment engine
     * @param props  properties (the admin token, never logged)
     * @param mapper the single web-layer mapper
     */
    public AdminController(PaymentFacade facade, PayPlayProperties props, JsonMapper mapper) {
        this.facade = facade;
        this.props = props;
        this.mapper = mapper;
    }

    /** Runs one reconciliation pass; the request body, if any, is ignored. */
    @PostMapping("/reconcile")
    public ResponseEntity<String> reconcile(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        authorize(token);
        return Responses.ok(mapper, facade.reconcile());
    }

    private void authorize(String presented) {
        String expected = props.adminToken();
        if (expected == null || expected.isBlank()) {
            throw ApiErrors.adminDisabled();
        }
        boolean ok = presented != null && MessageDigest.isEqual(sha256(expected), sha256(presented));
        if (!ok) {
            throw ApiErrors.unauthorized();
        }
    }

    private static byte[] sha256(String text) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
`````

## `src/main/java/com/senior/payplay/api/ApiErrors.java`

`````java
package com.senior.payplay.api;

import com.senior.payplay.core.Errors;
import com.senior.payplay.domain.PayPlayException;

/**
 * The errors of the web layer, each code with its message text in exactly one place (brief 3.7). Codes that the core also
 * produces ({@code invalid_idempotency_key}, {@code invalid_request}, {@code invalid_wait}, {@code invalid_payment_id},
 * {@code invalid_order_id}, {@code unknown_order}, {@code unknown_provider}, {@code internal_error}) take their text from
 * {@link Errors}; the codes that only the filters, the strict reader and the framework mapping can produce are defined here.
 * Filters, controllers and the exception handler all go through this class.
 */
public final class ApiErrors {

    public static final String INVALID_REQUEST = "invalid_request";
    public static final String MALFORMED_JSON = "malformed_json";
    public static final String PAYLOAD_TOO_LARGE = "payload_too_large";
    public static final String LENGTH_REQUIRED = "length_required";
    public static final String UNSUPPORTED_MEDIA_TYPE = "unsupported_media_type";
    public static final String UNAUTHORIZED = "unauthorized";
    public static final String ADMIN_DISABLED = "admin_disabled";
    public static final String NOT_FOUND = "not_found";
    public static final String METHOD_NOT_ALLOWED = "method_not_allowed";
    public static final String NOT_ACCEPTABLE = "not_acceptable";
    public static final String REQUEST_ERROR = "request_error";
    public static final String INTERNAL_ERROR = "internal_error";

    public static final String MSG_MALFORMED_JSON = "the request body is not valid JSON";
    public static final String MSG_PAYLOAD_TOO_LARGE = "the request body must not exceed " + Limits.MAX_BODY_BYTES + " bytes";
    public static final String MSG_LENGTH_REQUIRED = "a Content-Length header is required";
    public static final String MSG_UNSUPPORTED_MEDIA_TYPE = "Content-Type must be application/json";
    public static final String MSG_UNAUTHORIZED = "a valid X-Admin-Token header is required";
    public static final String MSG_ADMIN_DISABLED = "the admin endpoint is not enabled on this server";
    public static final String MSG_NOT_FOUND = "not found";
    public static final String MSG_METHOD_NOT_ALLOWED = "the method is not allowed for this resource";
    public static final String MSG_NOT_ACCEPTABLE = "the requested representation is not available";
    public static final String MSG_REQUEST_ERROR = "the request could not be processed";

    private ApiErrors() {
    }

    public static PayPlayException invalidIdempotencyKey() {
        return Errors.invalidIdempotencyKey();
    }

    /** A wrong shape, unknown property, missing property or wrong type; the message says which, never the value. */
    public static PayPlayException invalidRequest(String message) {
        return Errors.invalidRequest(message);
    }

    public static PayPlayException malformedJson() {
        return new PayPlayException(400, MALFORMED_JSON, MSG_MALFORMED_JSON);
    }

    public static PayPlayException invalidWait() {
        return Errors.invalidWait();
    }

    public static PayPlayException invalidPaymentId() {
        return Errors.invalidPaymentId();
    }

    public static PayPlayException invalidOrderId() {
        return Errors.invalidOrderId();
    }

    public static PayPlayException payloadTooLarge() {
        return new PayPlayException(413, PAYLOAD_TOO_LARGE, MSG_PAYLOAD_TOO_LARGE);
    }

    public static PayPlayException unsupportedMediaType() {
        return new PayPlayException(415, UNSUPPORTED_MEDIA_TYPE, MSG_UNSUPPORTED_MEDIA_TYPE);
    }

    public static PayPlayException unauthorized() {
        return new PayPlayException(401, UNAUTHORIZED, MSG_UNAUTHORIZED);
    }

    public static PayPlayException adminDisabled() {
        return new PayPlayException(503, ADMIN_DISABLED, MSG_ADMIN_DISABLED);
    }

    public static PayPlayException unknownOrder() {
        return Errors.unknownOrder();
    }

    public static PayPlayException notFound() {
        return new PayPlayException(404, NOT_FOUND, MSG_NOT_FOUND);
    }

    /** The generic 500 (same text as the core's internal error). */
    public static PayPlayException internalError() {
        return Errors.internalError();
    }
}
`````

## `src/main/java/com/senior/payplay/api/ApiExceptionHandler.java`

`````java
package com.senior.payplay.api;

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

import com.senior.payplay.domain.PayPlayException;

import tools.jackson.databind.json.JsonMapper;

/**
 * Turns every failure into the contract error body {@code {"status":N,"error":"code","message":"text"}}.
 * <ul>
 *   <li>{@link PayPlayException} (and its subclass {@code IllegalTransitionException}): its own status and code;</li>
 *   <li>framework problems (extending {@link ResponseEntityExceptionHandler} routes them through
 *       {@link #handleExceptionInternal}): unknown path 404 {@code not_found}, wrong method 405 {@code method_not_allowed},
 *       unsupported media type 415 {@code unsupported_media_type}, every other 400 {@code invalid_request};</li>
 *   <li>everything else: 500 {@code internal_error} with a generic message; details go to the server log together with the
 *       request id, never the request body (it may hold an instrument).</li>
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

    /** Domain and validation failures thrown by the core and the controllers. */
    @ExceptionHandler(PayPlayException.class)
    ResponseEntity<String> handlePayPlay(PayPlayException e) {
        return body(e.httpStatus(), e.code(), e.getMessage());
    }

    /** Last resort: no stack trace, class name or message reaches the client. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<String> handleUnexpected(Exception e, WebRequest request) {
        LOG.error("unexpected error, request {}", requestId(request), e);
        return body(500, ApiErrors.INTERNAL_ERROR, ApiErrors.internalError().getMessage());
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        int status = statusCode.value();
        if (status >= 500) {
            LOG.error("framework error {}, request {}", status, requestId(request), ex);
            return asObject(500, ApiErrors.INTERNAL_ERROR, ApiErrors.internalError().getMessage(), headers);
        }
        String code;
        String message;
        switch (status) {
            case 400 -> {
                code = ApiErrors.INVALID_REQUEST;
                message = "the request is invalid";
            }
            case 404 -> {
                code = ApiErrors.NOT_FOUND;
                message = ApiErrors.MSG_NOT_FOUND;
            }
            case 405 -> {
                code = ApiErrors.METHOD_NOT_ALLOWED;
                message = ApiErrors.MSG_METHOD_NOT_ALLOWED;
            }
            case 406 -> {
                code = ApiErrors.NOT_ACCEPTABLE;
                message = ApiErrors.MSG_NOT_ACCEPTABLE;
            }
            case 415 -> {
                code = ApiErrors.UNSUPPORTED_MEDIA_TYPE;
                message = ApiErrors.MSG_UNSUPPORTED_MEDIA_TYPE;
            }
            default -> {
                code = ApiErrors.REQUEST_ERROR;
                message = ApiErrors.MSG_REQUEST_ERROR;
            }
        }
        // keep protocol headers such as Allow on a 405; the body is always our JSON
        return asObject(status, code, message, headers);
    }

    private static String requestId(WebRequest request) {
        Object id = request.getAttribute(RequestIdFilter.ATTRIBUTE, RequestAttributes.SCOPE_REQUEST);
        return id instanceof String s ? s : "-";
    }

    private ResponseEntity<String> body(int status, String code, String message) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorBody(status, code, message).toJson(mapper));
    }

    private ResponseEntity<Object> asObject(int status, String code, String message, HttpHeaders headers) {
        HttpHeaders copy = new HttpHeaders();
        if (headers != null) {
            copy.putAll(headers);
        }
        copy.setContentType(MediaType.APPLICATION_JSON);
        Object text = new ErrorBody(status, code, message).toJson(mapper);
        return new ResponseEntity<>(text, copy, HttpStatusCode.valueOf(status));
    }
}
`````

## `src/main/java/com/senior/payplay/api/BodyLimitFilter.java`

`````java
package com.senior.payplay.api;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

/**
 * Rejects oversize or length-less POST bodies before anything reads them (C-15). Only {@code POST} under {@code /api/v1/}
 * and {@code /webhooks/} is checked: no {@code Content-Length} header (chunked or unknown length) gives 411
 * {@code length_required}; a declared length above {@value Limits#MAX_BODY_BYTES} bytes gives 413 {@code payload_too_large}.
 * The decision uses the header alone, so a client cannot make the server buffer or parse a large body first, and it happens
 * before any token or JSON check.
 *
 * <p>One exception: {@code POST /api/v1/admin/reconcile} ignores its body, and plain command line clients send no
 * {@code Content-Length} for a body-less POST, so a missing header is tolerated there (a chunked request is still 411 and an
 * oversize declared length is still 413).
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 30)
public class BodyLimitFilter extends OncePerRequestFilter {

    private static final String RECONCILE_PATH = "/api/v1/admin/reconcile";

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
        String uri = request.getRequestURI();
        return !("POST".equals(request.getMethod()) && (uri.startsWith("/api/v1/") || uri.startsWith("/webhooks/")));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Content-Length");
        if (header == null) {
            boolean bodyLessReconcile = RECONCILE_PATH.equals(request.getRequestURI())
                    && request.getHeader("Transfer-Encoding") == null;
            if (bodyLessReconcile) {
                chain.doFilter(request, response);
            } else {
                reject(response, 411, ApiErrors.LENGTH_REQUIRED, ApiErrors.MSG_LENGTH_REQUIRED);
            }
            return;
        }
        long length;
        try {
            length = Long.parseLong(header.strip());
        } catch (NumberFormatException e) {
            reject(response, 400, ApiErrors.INVALID_REQUEST, "the Content-Length header is not a number");
            return;
        }
        if (length < 0) {
            reject(response, 400, ApiErrors.INVALID_REQUEST, "the Content-Length header is not a number");
            return;
        }
        if (length > Limits.MAX_BODY_BYTES) {
            reject(response, 413, ApiErrors.PAYLOAD_TOO_LARGE, ApiErrors.MSG_PAYLOAD_TOO_LARGE);
            return;
        }
        chain.doFilter(request, response);
    }

    private void reject(HttpServletResponse response, int status, String code, String message) throws IOException {
        byte[] body = new ErrorBody(status, code, message).toJson(mapper).getBytes(StandardCharsets.UTF_8);
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setContentLength(body.length);
        response.getOutputStream().write(body);
        response.getOutputStream().flush();
    }
}
`````

## `src/main/java/com/senior/payplay/api/BodyReader.java`

`````java
package com.senior.payplay.api;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Set;

import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reads and strictly parses POST bodies for the controllers. The body is read and parsed here, not by Spring's message
 * converter, so the strictness does not depend on a framework default: duplicate keys and trailing tokens are syntax errors
 * ({@code malformed_json}); unknown properties, missing properties and values of the wrong JSON type are
 * {@code invalid_request}, so a number can never be coerced into a string or the other way round. Syntax messages from the
 * parser are never returned or logged (they may quote the body, and the body may hold an instrument).
 */
@Component
public class BodyReader {

    private final JsonMapper mapper;

    /**
     * Creates the reader.
     *
     * @param mapper the single strict web-layer mapper
     */
    public BodyReader(JsonMapper mapper) {
        this.mapper = mapper;
    }

    /** Content-Type must be application/json; a charset parameter is allowed but only UTF-8 (415 otherwise). */
    public void requireJson(HttpServletRequest request) {
        String contentType = request.getContentType();
        if (contentType == null) {
            throw ApiErrors.unsupportedMediaType();
        }
        MediaType type;
        try {
            type = MediaType.parseMediaType(contentType);
        } catch (InvalidMediaTypeException e) {
            throw ApiErrors.unsupportedMediaType();
        }
        if (!MediaType.APPLICATION_JSON.equalsTypeAndSubtype(type)) {
            throw ApiErrors.unsupportedMediaType();
        }
        if (type.getCharset() != null && !StandardCharsets.UTF_8.equals(type.getCharset())) {
            throw ApiErrors.unsupportedMediaType();
        }
    }

    /** Reads at most the limit (+1 byte to detect a lying Content-Length); 413 above it. */
    public byte[] readBytes(HttpServletRequest request) throws IOException {
        byte[] bytes;
        try (InputStream in = request.getInputStream()) {
            bytes = in.readNBytes(Limits.MAX_BODY_BYTES + 1);
        }
        if (bytes.length > Limits.MAX_BODY_BYTES) {
            throw ApiErrors.payloadTooLarge();
        }
        return bytes;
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
            throw ApiErrors.malformedJson();
        }
        JsonNode root;
        try {
            root = mapper.readTree(text);
        } catch (JacksonException e) {
            throw ApiErrors.malformedJson();
        }
        if (root == null || root.isMissingNode()) {
            throw ApiErrors.malformedJson(); // an empty body
        }
        if (!root.isObject()) {
            throw ApiErrors.invalidRequest("the request body must be a JSON object");
        }
        for (String name : root.propertyNames()) {
            if (!allowed.contains(name)) {
                throw ApiErrors.invalidRequest("the request body contains an unknown property");
            }
        }
        return root;
    }

    /** A required property that must be a JSON string. */
    public static String requiredString(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isString()) {
            throw ApiErrors.invalidRequest(field + " is required and must be a string");
        }
        return node.stringValue();
    }

    /** A property that may be absent or null, otherwise must be a JSON string. */
    public static String optionalString(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || node.isNull()) {
            return null;
        }
        if (!node.isString()) {
            throw ApiErrors.invalidRequest(field + " must be a string");
        }
        return node.stringValue();
    }

    /** A required property that must be a JSON integer that fits a long (a string or a fraction is invalid). */
    public static long requiredInteger(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isIntegralNumber() || !node.canConvertToLong()) {
            throw ApiErrors.invalidRequest(field + " is required and must be an integer");
        }
        return node.longValue();
    }
}
`````

## `src/main/java/com/senior/payplay/api/ErrorBody.java`

`````java
package com.senior.payplay.api;

import tools.jackson.databind.json.JsonMapper;

/**
 * The one error body of the whole HTTP surface: {@code {"status":409,"error":"order_already_paid","message":"..."}}.
 * The message never contains a stack trace, a class name, SQL or an instrument.
 *
 * <p>Principle: Protected Variations. Clients depend on this shape and on the stable {@code error} codes, not on whatever
 * exception the framework or the core happened to throw.
 *
 * @param status  HTTP status, repeated in the body so a logged body is self-describing
 * @param error   stable machine-readable code (brief 3.7)
 * @param message human-readable, safe text
 */
public record ErrorBody(int status, String error, String message) {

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

## `src/main/java/com/senior/payplay/api/LabController.java`

`````java
package com.senior.payplay.api;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.payplay.config.LabResetService;
import com.senior.payplay.config.LabVendors;
import com.senior.payplay.config.PatternCatalog;
import com.senior.payplay.config.PayPlayProperties;
import com.senior.payplay.config.ServiceStats;
import com.senior.payplay.core.PaymentFacade;
import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.domain.Order;
import com.senior.payplay.domain.OrderCatalog;
import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.idempotency.IdempotencyRegistry;
import com.senior.payplay.observer.FaultyListener;
import com.senior.payplay.observer.PaymentEventBus;
import com.senior.payplay.observer.ReceiptListener;
import com.senior.payplay.provider.ProviderFactory;
import com.senior.payplay.provider.decorator.ProviderMetrics;
import com.senior.payplay.provider.routing.RoutingMode;
import com.senior.payplay.provider.routing.SwitchableRouting;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.databind.json.JsonMapper;

/**
 * Lab endpoints, present only with {@code payplay.lab.enabled=true}: statistics, reset, runtime configuration, vendor
 * steering, the faulty-listener switch and the pattern catalog. Loopback only and without a token (ADR-016, known defect 12);
 * never enable them outside a lab. The requests are not counted by the stats filter (it only watches {@code /api/v1/**} and
 * {@code /webhooks/**}), so reading the stats does not change them. No response contains a secret.
 *
 * <p>The vendors are reached only through {@link LabVendors}: the architecture rule "api imports nothing from
 * {@code provider.vendor} or {@code legacy}" holds for this class too.
 */
@RestController
@RequestMapping("/lab")
@ConditionalOnProperty(name = "payplay.lab.enabled", havingValue = "true")
public class LabController {

    private final ServiceStats stats;
    private final PaymentFacade facade;
    private final OrderCatalog orders;
    private final PayPlayProperties props;
    private final ProviderFactory providerFactory;
    private final SwitchableRouting routing;
    private final PaymentEventBus bus;
    private final ProviderMetrics metrics;
    private final ReceiptListener receipts;
    private final FaultyListener faulty;
    private final IdempotencyRegistry idempotency;
    private final LabResetService resetService;
    private final LabVendors vendors;
    private final PatternCatalog patterns;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param stats           HTTP-level counters
     * @param facade          the engine (payment counts)
     * @param orders          the order fixture
     * @param props           effective settings
     * @param providerFactory names of the available providers
     * @param routing         the switchable routing strategy
     * @param bus             the event bus
     * @param metrics         provider call metrics
     * @param receipts        receipt listener
     * @param faulty          the faulty listener
     * @param idempotency     idempotency registry
     * @param resetService    clears all lab-visible state
     * @param vendors         bridge to the vendor simulators
     * @param patterns        pattern catalog
     * @param mapper          the single web-layer mapper
     */
    public LabController(ServiceStats stats, PaymentFacade facade, OrderCatalog orders, PayPlayProperties props,
                         ProviderFactory providerFactory, SwitchableRouting routing, PaymentEventBus bus,
                         ProviderMetrics metrics, ReceiptListener receipts, FaultyListener faulty,
                         IdempotencyRegistry idempotency, LabResetService resetService, LabVendors vendors,
                         PatternCatalog patterns, JsonMapper mapper) {
        this.stats = stats;
        this.facade = facade;
        this.orders = orders;
        this.props = props;
        this.providerFactory = providerFactory;
        this.routing = routing;
        this.bus = bus;
        this.metrics = metrics;
        this.receipts = receipts;
        this.faulty = faulty;
        this.idempotency = idempotency;
        this.resetService = resetService;
        this.vendors = vendors;
        this.patterns = patterns;
        this.mapper = mapper;
    }

    /** {@code GET /lab/stats} as JSON, or {@code ?format=flat} as sorted {@code path=value} lines. */
    @GetMapping("/stats")
    public ResponseEntity<String> stats(@RequestParam(value = "format", required = false) String format) {
        if (format == null || "json".equals(format)) {
            return json(mapper.writeValueAsString(statsDocument()));
        }
        if ("flat".equals(format)) {
            return ResponseEntity.ok().contentType(new MediaType("text", "plain", java.nio.charset.StandardCharsets.UTF_8))
                    .body(ServiceStats.flat(statsDocument()));
        }
        throw ApiErrors.invalidRequest("format must be flat or json");
    }

    /** {@code POST /lab/stats/reset}: clears the HTTP counters. */
    @PostMapping("/stats/reset")
    public ResponseEntity<String> resetStats() {
        stats.reset();
        return json("{\"status\":\"reset\"}");
    }

    /** {@code POST /lab/reset}: forgets payments, idempotency entries, vendor state, metrics and listener memory. */
    @PostMapping("/reset")
    public ResponseEntity<String> reset() {
        resetService.resetAll();
        return json("{\"status\":\"reset\",\"orders\":" + orders.all().size() + "}");
    }

    /** {@code GET /lab/config}: the effective runtime settings (no secrets). */
    @GetMapping("/config")
    public ResponseEntity<String> config() {
        return json(mapper.writeValueAsString(configDocument()));
    }

    /** {@code POST /lab/config?routing=...}: switches the routing strategy at runtime; no other parameter is accepted. */
    @PostMapping("/config")
    public ResponseEntity<String> setConfig(HttpServletRequest request) {
        Map<String, String[]> params = request.getParameterMap();
        for (String name : params.keySet()) {
            if (!"routing".equals(name)) {
                throw ApiErrors.invalidRequest("only the routing parameter is accepted");
            }
        }
        String[] values = params.get("routing");
        if (values == null || values.length != 1) {
            throw ApiErrors.invalidRequest("routing must be BY_METHOD, FAILOVER or LOWEST_FEE");
        }
        RoutingMode mode = RoutingMode.parse(values[0])
                .orElseThrow(() -> ApiErrors.invalidRequest("routing must be BY_METHOD, FAILOVER or LOWEST_FEE"));
        routing.setMode(mode);
        return json(mapper.writeValueAsString(configDocument()));
    }

    /** {@code GET /lab/vendors}: the vendor ledgers and modes. */
    @GetMapping("/vendors")
    public ResponseEntity<String> vendors() {
        return json(mapper.writeValueAsString(new Responses.Items<>(vendors.snapshots())));
    }

    /** {@code POST /lab/vendors/{name}/mode?mode=UP|DOWN|SLOW[&delayMs=N]}. */
    @PostMapping("/vendors/{name}/mode")
    public ResponseEntity<String> vendorMode(
            @PathVariable("name") String name,
            @RequestParam(value = "mode", required = false) String mode,
            @RequestParam(value = "delayMs", required = false) String delayMs) {
        return json(mapper.writeValueAsString(vendors.setMode(name, mode, delayMs)));
    }

    /** {@code POST /lab/vendors/reset}: clears the vendor ledgers and sets every vendor UP. */
    @PostMapping("/vendors/reset")
    public ResponseEntity<String> resetVendors() {
        vendors.reset();
        return json("{\"status\":\"reset\"}");
    }

    /** {@code POST /lab/listeners/faulty?enabled=true|false}: switches the listener that throws on every event. */
    @PostMapping("/listeners/faulty")
    public ResponseEntity<String> faulty(@RequestParam(value = "enabled", required = false) String enabled) {
        if (!"true".equals(enabled) && !"false".equals(enabled)) {
            throw ApiErrors.invalidRequest("enabled must be true or false");
        }
        faulty.setEnabled("true".equals(enabled));
        return json("{\"faultyListener\":" + faulty.enabled() + "}");
    }

    /** {@code GET /lab/patterns}: each pattern with its classes and whether each class exists. */
    @GetMapping("/patterns")
    public ResponseEntity<String> patterns() {
        return json(mapper.writeValueAsString(patterns.describe()));
    }

    // ---- documents ----

    private Map<String, Object> statsDocument() {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("engine", props.engine());
        root.put("routing", routing.mode().name());
        root.put("providersEnabled", props.providers().enabled());

        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (PaymentStatus status : PaymentStatus.values()) {
            byStatus.put(status.name(), 0L);
        }
        long total = 0;
        for (Order order : orders.all()) {
            for (PaymentView payment : facade.forOrder(order.orderId())) {
                byStatus.merge(payment.status(), 1L, Long::sum);
                total++;
            }
        }
        Map<String, Object> payments = new LinkedHashMap<>();
        payments.put("total", total);
        payments.put("byStatus", new LinkedHashMap<String, Object>(byStatus));
        root.put("payments", payments);

        Map<String, Object> idem = new LinkedHashMap<>();
        idem.put("replays", stats.replays());
        idem.put("entries", (long) idempotency.size());
        root.put("idempotency", idem);

        Map<String, Object> busBlock = new LinkedHashMap<>();
        busBlock.put("listeners", (long) bus.listenerCount());
        busBlock.put("listenerFailures", (long) bus.listenerFailures());
        busBlock.put("byType", new LinkedHashMap<String, Object>(bus.countsByType()));
        root.put("bus", busBlock);

        Map<String, Object> providers = new LinkedHashMap<>();
        for (Map.Entry<String, Map<String, Long>> entry : new TreeMap<>(metrics.snapshot()).entrySet()) {
            providers.put(entry.getKey(), new LinkedHashMap<String, Object>(new TreeMap<>(entry.getValue())));
        }
        root.put("providers", providers);

        root.put("webhooks", stats.webhooks());

        Map<String, Object> receiptBlock = new LinkedHashMap<>();
        receiptBlock.put("issued", (long) receipts.issued());
        root.put("receipts", receiptBlock);

        root.put("requests", stats.requests());
        return root;
    }

    private Map<String, Object> configDocument() {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("engine", props.engine());
        root.put("routing", routing.mode().name());
        root.put("providersEnabled", props.providers().enabled());
        root.put("providersAvailable", providerFactory.availableNames());
        root.put("providerTimeoutMs", props.provider().timeoutMs());
        root.put("idempotencyWaitMs", props.idempotency().waitMs());
        root.put("minReconcileAgeMs", props.reconcile().minAgeMs());
        root.put("faultyListener", faulty.enabled());
        return root;
    }

    private static ResponseEntity<String> json(String body) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(body);
    }
}
`````

## `src/main/java/com/senior/payplay/api/LabDisabledController.java`

`````java
package com.senior.payplay.api;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Answers every {@code /lab/**} request, any method, with 404 {@code not_found} while lab mode is off. Without it an
 * unmapped method on a path family that exists only in lab mode could answer 405 instead of 404 and reveal that the family is
 * special. Exists only when {@code payplay.lab.enabled} is false or absent, so it never competes with the real
 * {@link LabController}.
 */
@RestController
@ConditionalOnProperty(name = "payplay.lab.enabled", havingValue = "false", matchIfMissing = true)
public class LabDisabledController {

    /** Handles all HTTP methods (no {@code method} restriction on the mapping). */
    @RequestMapping("/lab/**")
    public void notFound() {
        throw ApiErrors.notFound();
    }
}
`````

## `src/main/java/com/senior/payplay/api/Limits.java`

`````java
package com.senior.payplay.api;

import java.util.regex.Pattern;

/** Numeric limits and id grammars of the web layer (brief 1 and 3.1). One place, so filters and controllers cannot drift apart. */
public final class Limits {

    /** Largest accepted POST body in bytes. */
    public static final int MAX_BODY_BYTES = 4096;

    /** Largest accepted {@code waitMs} query value. */
    public static final long MAX_WAIT_MS = 5000;

    /** Largest accepted {@code delayMs} of a lab vendor mode. */
    public static final long MAX_DELAY_MS = 5000;

    /** Idempotency key grammar. */
    public static final Pattern IDEMPOTENCY_KEY = Pattern.compile("^[A-Za-z0-9._-]{8,64}$");

    /** Payment id grammar. */
    public static final Pattern PAYMENT_ID = Pattern.compile("^PAY-[0-9]{6}$");

    /** Order id grammar. */
    public static final Pattern ORDER_ID = Pattern.compile("^O[0-9]{1,6}$");

    /** Non-negative integer of at most five digits (query values such as waitMs and delayMs). */
    public static final Pattern SMALL_NUMBER = Pattern.compile("^[0-9]{1,5}$");

    private Limits() {
    }
}
`````

## `src/main/java/com/senior/payplay/api/NoStoreFilter.java`

`````java
package com.senior.payplay.api;

import java.io.IOException;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Adds {@code Cache-Control: no-store} to every {@code /api/v1} and {@code /webhooks} response, error responses included:
 * payment state is live data and must never be served from a proxy or browser cache. The header is set before the chain
 * runs, so the body-limit filter's early rejections and the exception handler's bodies carry it as well.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 15)
public class NoStoreFilter extends OncePerRequestFilter {

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return !(uri.startsWith("/api/v1/") || uri.startsWith("/webhooks/"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        response.setHeader("Cache-Control", "no-store");
        chain.doFilter(request, response);
    }
}
`````

## `src/main/java/com/senior/payplay/api/PaymentController.java`

`````java
package com.senior.payplay.api;

import java.io.IOException;
import java.util.List;
import java.util.Set;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.payplay.config.ServiceStats;
import com.senior.payplay.core.PayCommand;
import com.senior.payplay.core.PaymentFacade;
import com.senior.payplay.core.RefundCommand;
import com.senior.payplay.core.view.PayResult;
import com.senior.payplay.core.view.PaymentEventView;
import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.core.view.RefundResult;
import com.senior.payplay.domain.OrderCatalog;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Payments and refunds ({@code /api/v1/payments}). A thin Controller in the GRASP sense: it parses and validates the HTTP
 * shape (headers, query, strict JSON), hands one command to the {@link PaymentFacade} (Dependency Inversion: it does not
 * know whether the refactored or the legacy engine answers) and maps the result to a status code and headers.
 *
 * <p>Status mapping of {@code POST /payments}: 201 created and final (a DECLINED payment is still 201: the resource exists
 * and the business outcome is in {@code status}), 202 created and not final (PENDING, UNKNOWN), 200 replay of an earlier
 * request with the same key (header {@code Idempotent-Replay: true}, the current state of that payment).
 */
@RestController
@RequestMapping("/api/v1")
public class PaymentController {

    private static final Set<String> PAY_FIELDS = Set.of("orderId", "amount", "currency", "method", "instrument", "provider");
    private static final Set<String> REFUND_FIELDS = Set.of("amount", "reason");
    private static final Set<String> NOT_FINAL = Set.of("CREATED", "PENDING", "UNKNOWN");

    private final PaymentFacade facade;
    private final OrderCatalog orders;
    private final BodyReader reader;
    private final ServiceStats stats;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param facade the single seam to the payment engine
     * @param orders the order fixture (an unknown order on the list endpoint is a 404)
     * @param reader strict body reader
     * @param stats  counters (replays)
     * @param mapper the single web-layer mapper
     */
    public PaymentController(PaymentFacade facade, OrderCatalog orders, BodyReader reader, ServiceStats stats, JsonMapper mapper) {
        this.facade = facade;
        this.orders = orders;
        this.reader = reader;
        this.stats = stats;
        this.mapper = mapper;
    }

    /** Creates a payment (or answers a replay). Check order: media type, JSON, Idempotency-Key, waitMs, then the engine. */
    @PostMapping("/payments")
    public ResponseEntity<String> pay(
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            @RequestParam(value = "waitMs", required = false) String waitMs,
            HttpServletRequest request) throws IOException {
        reader.requireJson(request);
        JsonNode root = reader.readObject(reader.readBytes(request), PAY_FIELDS);
        String orderId = BodyReader.requiredString(root, "orderId");
        long amount = BodyReader.requiredInteger(root, "amount");
        String currency = BodyReader.requiredString(root, "currency");
        String method = BodyReader.requiredString(root, "method");
        String instrument = BodyReader.requiredString(root, "instrument");
        String provider = BodyReader.optionalString(root, "provider");
        String idempotencyKey = checkKey(key);
        long wait = parseWait(waitMs);

        PayResult result = facade.pay(new PayCommand(idempotencyKey, orderId, amount, currency, method, instrument, provider, wait));
        PaymentView payment = result.payment();
        if (result.replayed()) {
            stats.replay();
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).header("Idempotent-Replay", "true")
                    .body(mapper.writeValueAsString(payment));
        }
        int status = NOT_FINAL.contains(payment.status()) ? 202 : 201;
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON)
                .header("Location", "/api/v1/payments/" + payment.paymentId())
                .body(mapper.writeValueAsString(payment));
    }

    /** One payment. */
    @GetMapping("/payments/{id}")
    public ResponseEntity<String> get(@PathVariable("id") String id) {
        checkPaymentId(id);
        return Responses.ok(mapper, facade.get(id));
    }

    /** The payments of one order, ascending by id. */
    @GetMapping("/payments")
    public ResponseEntity<String> forOrder(@RequestParam(value = "orderId", required = false) String orderId) {
        if (orderId == null || !Limits.ORDER_ID.matcher(orderId).matches()) {
            throw ApiErrors.invalidOrderId();
        }
        if (orders.find(orderId).isEmpty()) {
            throw ApiErrors.unknownOrder();
        }
        List<PaymentView> items = facade.forOrder(orderId);
        return Responses.ok(mapper, new Responses.Items<>(items));
    }

    /** The state transitions of one payment, ascending {@code seq} from 1. */
    @GetMapping("/payments/{id}/events")
    public ResponseEntity<String> events(@PathVariable("id") String id) {
        checkPaymentId(id);
        List<PaymentEventView> items = facade.events(id);
        return Responses.ok(mapper, new Responses.PaymentEvents(id, items));
    }

    /** Refunds a payment fully or partly (201), or answers a replay (200 with {@code Idempotent-Replay: true}). */
    @PostMapping("/payments/{id}/refunds")
    public ResponseEntity<String> refund(
            @PathVariable("id") String id,
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            HttpServletRequest request) throws IOException {
        reader.requireJson(request);
        JsonNode root = reader.readObject(reader.readBytes(request), REFUND_FIELDS);
        long amount = BodyReader.requiredInteger(root, "amount");
        String reason = BodyReader.requiredString(root, "reason");
        String idempotencyKey = checkKey(key);
        checkPaymentId(id);

        RefundResult result = facade.refund(new RefundCommand(idempotencyKey, id, amount, reason));
        if (result.replayed()) {
            stats.replay();
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).header("Idempotent-Replay", "true")
                    .body(mapper.writeValueAsString(result.refund()));
        }
        return Responses.json(mapper, 201, result.refund());
    }

    private static String checkKey(String key) {
        if (key == null || !Limits.IDEMPOTENCY_KEY.matcher(key).matches()) {
            throw ApiErrors.invalidIdempotencyKey();
        }
        return key;
    }

    private static void checkPaymentId(String id) {
        if (id == null || !Limits.PAYMENT_ID.matcher(id).matches()) {
            throw ApiErrors.invalidPaymentId();
        }
    }

    /** {@code waitMs}: absent is 0; otherwise an integer 0..5000. */
    private static long parseWait(String waitMs) {
        if (waitMs == null) {
            return 0;
        }
        if (!Limits.SMALL_NUMBER.matcher(waitMs).matches()) {
            throw ApiErrors.invalidWait();
        }
        long value = Long.parseLong(waitMs);
        if (value > Limits.MAX_WAIT_MS) {
            throw ApiErrors.invalidWait();
        }
        return value;
    }
}
`````

## `src/main/java/com/senior/payplay/api/ProviderController.java`

`````java
package com.senior.payplay.api;

import java.util.Comparator;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.payplay.core.PaymentFacade;
import com.senior.payplay.core.view.ProviderView;

import tools.jackson.databind.json.JsonMapper;

/**
 * {@code GET /api/v1/providers}: the enabled providers, ascending by name. This is the Factory/registry made visible: the
 * list changes when {@code payplay.providers.enabled} changes, and no controller or core code changes with it.
 */
@RestController
@RequestMapping("/api/v1")
public class ProviderController {

    private final PaymentFacade facade;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param facade the single seam to the payment engine
     * @param mapper the single web-layer mapper
     */
    public ProviderController(PaymentFacade facade, JsonMapper mapper) {
        this.facade = facade;
        this.mapper = mapper;
    }

    /** The enabled providers. */
    @GetMapping("/providers")
    public ResponseEntity<String> providers() {
        List<ProviderView> items = facade.providers().stream()
                .sorted(Comparator.comparing(ProviderView::name))
                .toList();
        return Responses.ok(mapper, new Responses.Items<>(items));
    }
}
`````

## `src/main/java/com/senior/payplay/api/RequestIdFilter.java`

`````java
package com.senior.payplay.api;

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
 * UUID. The id is also stored as a request attribute so the exception handler can log it.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RequestIdFilter extends OncePerRequestFilter {

    /** Request attribute holding the effective request id. */
    public static final String ATTRIBUTE = "payplay.requestId";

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
}
`````

## `src/main/java/com/senior/payplay/api/RequestStatsFilter.java`

`````java
package com.senior.payplay.api;

import java.io.IOException;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.senior.payplay.config.ServiceStats;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Feeds {@link ServiceStats} with the payment traffic: only {@code /api/v1/**} and {@code /webhooks/**} are counted
 * ({@code /lab/**} and {@code /actuator/**} are not, so observing the service does not disturb the numbers). It runs after
 * the request-id filter and before the body-limit filter, so 411 and 413 rejections are counted too.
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
        String uri = request.getRequestURI();
        return !(uri.startsWith("/api/v1/") || uri.startsWith("/webhooks/"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        stats.requestStarted();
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

## `src/main/java/com/senior/payplay/api/Responses.java`

`````java
package com.senior.payplay.api;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import com.senior.payplay.core.view.PaymentEventView;

import tools.jackson.databind.json.JsonMapper;

/**
 * Small helpers that turn values into JSON responses with the shared mapper. Bodies are written as strings, so the shape of
 * every response (property order = record component order) is decided by one mapper and not by message converter selection.
 */
public final class Responses {

    private Responses() {
    }

    /**
     * List wrapper of the contract: {@code {"items":[...]}}.
     *
     * @param items the elements
     * @param <T>   element type
     */
    public record Items<T>(List<T> items) {
    }

    /**
     * Event list of one payment: {@code {"paymentId":"PAY-000001","items":[...]}}.
     *
     * @param paymentId the payment
     * @param items     its events, ascending seq
     */
    public record PaymentEvents(String paymentId, List<PaymentEventView> items) {
    }

    /** A JSON response with the given status. */
    static ResponseEntity<String> json(JsonMapper mapper, int status, Object value) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(mapper.writeValueAsString(value));
    }

    /** A 200 JSON response. */
    static ResponseEntity<String> ok(JsonMapper mapper, Object value) {
        return json(mapper, 200, value);
    }
}
`````

## `src/main/java/com/senior/payplay/api/WebhookController.java`

`````java
package com.senior.payplay.api;

import java.io.IOException;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.senior.payplay.config.ServiceStats;
import com.senior.payplay.core.PaymentFacade;
import com.senior.payplay.core.view.WebhookResult;
import com.senior.payplay.domain.PayPlayException;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.databind.json.JsonMapper;

/**
 * {@code POST /webhooks/{provider}}: the simulated provider callback. The controller does NOT parse the body: it passes the
 * raw bytes and the {@code X-Provider-Signature} header to {@link PaymentFacade#webhook}, because the HMAC must be computed
 * over the bytes exactly as they were sent (re-serialising parsed JSON would change them). Signature, schema, duplicate and
 * state rules are the engine's (brief 3.1, webhook processing).
 *
 * <p>The webhook counters of the lab statistics are fed here: {@code applied}, {@code duplicate} and {@code ignored} from the
 * {@link WebhookResult}, {@code rejected} from a 400, 401 or 404 answer.
 */
@RestController
public class WebhookController {

    private final PaymentFacade facade;
    private final BodyReader reader;
    private final ServiceStats stats;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param facade the single seam to the payment engine
     * @param reader body reader (media type and size)
     * @param stats  counters
     * @param mapper the single web-layer mapper
     */
    public WebhookController(PaymentFacade facade, BodyReader reader, ServiceStats stats, JsonMapper mapper) {
        this.facade = facade;
        this.reader = reader;
        this.stats = stats;
        this.mapper = mapper;
    }

    /** Applies a provider callback; 200 for applied, duplicate and ignored events (a provider must get 2xx to stop retrying). */
    @PostMapping("/webhooks/{provider}")
    public ResponseEntity<String> receive(
            @PathVariable("provider") String provider,
            @RequestHeader(value = "X-Provider-Signature", required = false) String signature,
            HttpServletRequest request) throws IOException {
        reader.requireJson(request);
        byte[] raw = reader.readBytes(request);
        WebhookResult result;
        try {
            result = facade.webhook(provider, signature, raw);
        } catch (PayPlayException e) {
            int status = e.httpStatus();
            if (status == 400 || status == 401 || status == 404) {
                stats.webhookRejected();
            }
            throw e;
        }
        stats.webhookResult(result);
        return Responses.ok(mapper, result);
    }
}
`````

## `src/main/java/com/senior/payplay/config/InProcessWebhookEmitter.java`

`````java
package com.senior.payplay.config;

import java.nio.charset.StandardCharsets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;

import com.senior.payplay.core.PaymentFacade;
import com.senior.payplay.core.WebhookSigner;
import com.senior.payplay.core.view.WebhookResult;
import com.senior.payplay.domain.PayPlayException;
import com.senior.payplay.provider.WebhookEmitter;

/**
 * The simulated providers' way of calling back: signs the body with the webhook secret and hands it to
 * {@link PaymentFacade#webhook}, exactly as an HTTP callback would arrive, only without the network hop. The asynchronous
 * simulator calls {@link #emit} from its scheduler thread.
 *
 * <p>Indirection / dependency inversion: the simulators depend on the {@link WebhookEmitter} interface, not on the engine.
 * Both the engine and the signer are resolved lazily through {@link ObjectProvider}: constructing the simulators then needs
 * neither of them, which breaks the cycle {@code VendorSimulators -> emitter -> facade -> registry -> blueprints ->
 * VendorSimulators} and keeps the startup checks ahead of every bean that reads the secret.
 */
public final class InProcessWebhookEmitter implements WebhookEmitter {

    private static final Logger LOG = LoggerFactory.getLogger(InProcessWebhookEmitter.class);

    private final ObjectProvider<PaymentFacade> facade;
    private final ObjectProvider<WebhookSigner> signer;
    private final ServiceStats stats;

    /**
     * Creates the emitter.
     *
     * @param facade lazily resolved engine
     * @param signer lazily resolved signer
     * @param stats  counters (webhooks applied, duplicate, ignored, rejected)
     */
    public InProcessWebhookEmitter(ObjectProvider<PaymentFacade> facade, ObjectProvider<WebhookSigner> signer, ServiceStats stats) {
        this.facade = facade;
        this.signer = signer;
        this.stats = stats;
    }

    @Override
    public void emit(String providerName, String jsonBody) {
        try {
            byte[] body = jsonBody.getBytes(StandardCharsets.UTF_8);
            WebhookResult result = facade.getObject().webhook(providerName, signer.getObject().sign(body), body);
            stats.webhookResult(result);
        } catch (PayPlayException e) {
            // for example 404 payment_not_found after a lab reset: the provider's callback has nowhere to land
            int status = e.httpStatus();
            if (status == 400 || status == 401 || status == 404) {
                stats.webhookRejected();
            }
            LOG.debug("in-process webhook of {} was not applied: {} {}", providerName, status, e.code());
        } catch (RuntimeException e) {
            // never let a callback failure kill the simulator's scheduler thread
            LOG.warn("in-process webhook of {} failed: {}", providerName, e.getClass().getSimpleName());
        }
    }
}
`````

## `src/main/java/com/senior/payplay/config/LabResetService.java`

`````java
package com.senior.payplay.config;

import org.springframework.stereotype.Component;

import com.senior.payplay.core.PaymentFacade;
import com.senior.payplay.idempotency.IdempotencyRegistry;
import com.senior.payplay.observer.AuditTrailListener;
import com.senior.payplay.observer.CounterListener;
import com.senior.payplay.observer.FaultyListener;
import com.senior.payplay.observer.PaymentEventBus;
import com.senior.payplay.observer.ReceiptListener;
import com.senior.payplay.provider.decorator.ProviderMetrics;
import com.senior.payplay.provider.routing.RoutingMode;
import com.senior.payplay.provider.routing.SwitchableRouting;
import com.senior.payplay.provider.vendor.VendorSimulators;

/**
 * The one place that knows everything a lab reset must clear: payments, idempotency entries, vendor ledgers and modes,
 * provider metrics, bus counters, the listeners' memory, the faulty flag, the replay and webhook counters and the routing mode
 * (back to {@code BY_METHOD}). The providers that are enabled do not change. Used by
 * {@code POST /lab/reset} and by the test base class.
 *
 * <p>Principle: Pure Fabrication / High Cohesion. Neither the engine nor the controllers have to know the full list.
 */
@Component
public class LabResetService {

    private final PaymentFacade facade;
    private final IdempotencyRegistry idempotency;
    private final VendorSimulators vendors;
    private final ProviderMetrics metrics;
    private final PaymentEventBus bus;
    private final AuditTrailListener audit;
    private final ReceiptListener receipts;
    private final CounterListener counters;
    private final FaultyListener faulty;
    private final SwitchableRouting routing;
    private final ServiceStats stats;

    /**
     * Creates the service.
     *
     * @param facade      the engine (its {@code reset()} forgets payments)
     * @param idempotency the idempotency registry
     * @param vendors     the vendor simulators
     * @param metrics     provider call metrics
     * @param bus         the event bus
     * @param audit       audit trail listener
     * @param receipts    receipt listener
     * @param counters    counter listener
     * @param faulty      the faulty listener
     * @param routing     the switchable routing strategy
     * @param stats       HTTP-level counters
     */
    public LabResetService(PaymentFacade facade, IdempotencyRegistry idempotency, VendorSimulators vendors,
                           ProviderMetrics metrics, PaymentEventBus bus, AuditTrailListener audit, ReceiptListener receipts,
                           CounterListener counters, FaultyListener faulty, SwitchableRouting routing, ServiceStats stats) {
        this.facade = facade;
        this.idempotency = idempotency;
        this.vendors = vendors;
        this.metrics = metrics;
        this.bus = bus;
        this.audit = audit;
        this.receipts = receipts;
        this.counters = counters;
        this.faulty = faulty;
        this.routing = routing;
        this.stats = stats;
    }

    /** Clears all lab-visible state; safe to call at any time (one reset at a time). */
    public synchronized void resetAll() {
        facade.reset();
        idempotency.clear();
        vendors.resetAll();
        metrics.reset();
        bus.reset();
        audit.clear();
        receipts.clear();
        counters.clear();
        faulty.setEnabled(false);
        routing.setMode(RoutingMode.BY_METHOD);
        stats.resetDomainCounters();
    }
}
`````

## `src/main/java/com/senior/payplay/config/LabVendors.java`

`````java
package com.senior.payplay.config;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import com.senior.payplay.core.Errors;
import com.senior.payplay.provider.vendor.VendorMode;
import com.senior.payplay.provider.vendor.VendorSimulators;
import com.senior.payplay.provider.vendor.VendorSnapshot;

/**
 * Lab-side view of the vendor simulators, so that the web layer (which must not import {@code provider.vendor}) can list and
 * steer them without knowing their types: snapshots are handed out as plain objects that the mapper serialises.
 *
 * <p>Principle: Protected Variations. The architecture rule "api imports nothing from provider.vendor" stays true because this
 * class is the single bridge, and it lives in {@code config}, where wiring knowledge belongs.
 */
@Component
public class LabVendors {

    private static final long DEFAULT_SLOW_DELAY_MS = 500;
    private static final long MAX_DELAY_MS = 5000;
    private static final Pattern NUMBER = Pattern.compile("^[0-9]{1,5}$");

    private final VendorSimulators vendors;

    /**
     * Creates the bridge.
     *
     * @param vendors the simulators
     */
    public LabVendors(VendorSimulators vendors) {
        this.vendors = vendors;
    }

    /** All vendor snapshots, ascending by name. */
    public List<Object> snapshots() {
        return new ArrayList<Object>(vendors.snapshots());
    }

    /** Clears every vendor ledger and sets every vendor back to UP. */
    public void reset() {
        vendors.resetAll();
    }

    /**
     * Sets a vendor's mode and returns its new snapshot.
     *
     * @param name    vendor name (404 {@code unknown_provider} when unknown)
     * @param mode    UP, DOWN or SLOW (400 {@code invalid_request} otherwise)
     * @param delayMs optional delay text, only valid with SLOW, 0..5000 (SLOW without it uses 500 ms)
     * @return the snapshot after the change
     */
    public Object setMode(String name, String mode, String delayMs) {
        if (find(name) == null) {
            throw Errors.unknownProvider();
        }
        VendorMode parsed;
        try {
            parsed = VendorMode.valueOf(mode == null ? "" : mode);
        } catch (IllegalArgumentException e) {
            throw Errors.invalidRequest("mode must be UP, DOWN or SLOW");
        }
        long delay = 0;
        if (delayMs != null) {
            if (parsed != VendorMode.SLOW) {
                throw Errors.invalidRequest("delayMs is only valid with mode SLOW");
            }
            if (!NUMBER.matcher(delayMs).matches() || Long.parseLong(delayMs) > MAX_DELAY_MS) {
                throw Errors.invalidRequest("delayMs must be an integer from 0 to " + MAX_DELAY_MS);
            }
            delay = Long.parseLong(delayMs);
        } else if (parsed == VendorMode.SLOW) {
            delay = DEFAULT_SLOW_DELAY_MS;
        }
        vendors.setMode(name, parsed, delay);
        return find(name);
    }

    private VendorSnapshot find(String name) {
        for (VendorSnapshot snapshot : vendors.snapshots()) {
            if (snapshot.name().equals(name)) {
                return snapshot;
            }
        }
        return null;
    }
}
`````

## `src/main/java/com/senior/payplay/config/PatternCatalog.java`

`````java
package com.senior.payplay.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

/**
 * The map from design pattern or principle to the classes of this project that implement it, behind {@code GET /lab/patterns}.
 * Every class is listed by its fully qualified name and checked with {@link Class#forName(String, boolean, ClassLoader)}
 * (no static initialisation), so a renamed or deleted class shows up as {@code "exists":false} instead of silently rotting
 * the documentation (check C-20: the lookup must also work inside the Spring Boot fat jar).
 *
 * <p>Pattern shown: none of its own; it keeps the claim "every pattern has code" honest.
 */
@Component
public class PatternCatalog {

    private static final String ROOT = "com.senior.payplay.";

    private final Map<String, List<String>> groups = new LinkedHashMap<>();

    /** Builds the catalog (the lists are fixed; only the existence check is dynamic). */
    public PatternCatalog() {
        add("Strategy",
                "core.method.MethodHandler", "core.method.CardHandler", "core.method.UpiHandler", "core.method.WalletHandler",
                "core.method.MethodHandlers", "provider.routing.RoutingStrategy", "provider.routing.ByMethodRouting",
                "provider.routing.FailoverRouting", "provider.routing.LowestFeeRouting", "provider.routing.SwitchableRouting",
                "provider.fee.FeePolicy", "provider.fee.FlatFee", "provider.fee.PercentFee");
        add("Factory",
                "provider.ProviderFactory", "provider.ProviderBlueprint", "provider.ProviderRegistry",
                "provider.CardCoBlueprint", "provider.UpiNetBlueprint", "provider.WalletlyBlueprint", "provider.ZenPayBlueprint",
                "domain.state.PaymentStates");
        add("Adapter",
                "port.PaymentProvider", "provider.AbstractProviderAdapter", "provider.CardCoAdapter", "provider.UpiNetAdapter",
                "provider.WalletlyAdapter", "provider.ZenPayAdapter", "provider.vendor.CardCoClient",
                "provider.vendor.UpiNetGateway", "provider.vendor.WalletlyApi", "provider.vendor.ZenPayClient");
        add("Decorator",
                "provider.decorator.TimeoutGuardProvider", "provider.decorator.MeteredProvider",
                "provider.decorator.ProviderMetrics");
        add("Observer",
                "observer.PaymentListener", "observer.PaymentDomainEvent", "observer.PaymentEventBus",
                "observer.AuditTrailListener", "observer.ReceiptListener", "observer.CounterListener",
                "observer.FaultyListener");
        add("Builder", "domain.PaymentRequest", "port.ProviderCharge");
        add("State",
                "domain.Payment", "domain.state.PaymentState", "domain.state.PaymentStates", "domain.state.CreatedState",
                "domain.state.PendingState", "domain.state.UnknownState", "domain.state.SucceededState",
                "domain.state.PartiallyRefundedState", "domain.state.DeclinedState", "domain.state.FailedState",
                "domain.state.RefundedState");
        add("Template Method",
                "provider.AbstractProviderAdapter", "provider.CardCoAdapter", "provider.UpiNetAdapter",
                "provider.WalletlyAdapter", "provider.ZenPayAdapter");
        add("Dependency Inversion",
                "port.ChargePort", "port.RefundPort", "port.StatusPort", "port.PaymentProvider", "core.PaymentFacade",
                "provider.WebhookEmitter");
        add("SOLID",
                "core.PaymentService", "core.WebhookSigner", "core.RequestValidation", "port.ChargePort", "port.RefundPort",
                "port.StatusPort", "provider.ProviderBlueprint", "provider.ZenPayBlueprint", "core.PaymentFacade",
                "legacy.LegacyPaymentProcessor");
        add("GRASP",
                "core.PaymentService", "domain.Payment", "domain.OrderCatalog", "idempotency.IdempotencyRegistry",
                "api.PaymentController", "config.ServiceBeans", "port.ProviderCapabilities");
    }

    private void add(String pattern, String... simpleNames) {
        List<String> names = new ArrayList<>();
        for (String name : simpleNames) {
            names.add(ROOT + name);
        }
        groups.put(pattern, List.copyOf(names));
    }

    /** The pattern group names in catalog order. */
    public List<String> patternNames() {
        return List.copyOf(groups.keySet());
    }

    /** The fully qualified class names of one group (empty list for an unknown group). */
    public List<String> classesOf(String pattern) {
        return groups.getOrDefault(pattern, List.of());
    }

    /**
     * True when the class can be loaded (without initialising it) by this class's loader.
     *
     * @param className fully qualified name
     * @return whether it exists
     */
    public static boolean exists(String className) {
        try {
            Class.forName(className, false, PatternCatalog.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    /**
     * The catalog as nested lists and maps ready for JSON: {@code {"patterns":[{"pattern":"Strategy","classes":
     * [{"class":"com...","exists":true}]}]}}.
     *
     * @return the document
     */
    public Map<String, Object> describe() {
        List<Object> patterns = new ArrayList<>();
        for (Map.Entry<String, List<String>> group : groups.entrySet()) {
            List<Object> classes = new ArrayList<>();
            for (String name : group.getValue()) {
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("class", name);
                entry.put("exists", exists(name));
                classes.add(entry);
            }
            Map<String, Object> pattern = new LinkedHashMap<>();
            pattern.put("pattern", group.getKey());
            pattern.put("classes", classes);
            patterns.add(pattern);
        }
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("patterns", patterns);
        return root;
    }
}
`````

## `src/main/java/com/senior/payplay/config/PayPlayProperties.java`

`````java
package com.senior.payplay.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed view of the {@code payplay.*} properties (brief 3.8). Defaults live in {@code application.properties}; the nested
 * records only describe the shape. Cross-field rules (engine needs lab mode, ranges, loopback, secret length) are enforced by
 * {@link StartupChecks}. Registered by {@code @ConfigurationPropertiesScan} on the application class.
 *
 * @param engine        {@code refactored} or {@code legacy}
 * @param routing       initial routing mode name
 * @param providers     enabled provider names
 * @param provider      per-provider-call settings
 * @param idempotency   idempotency settings
 * @param reconcile     reconciliation settings
 * @param webhookSecret HMAC key of the simulated provider callbacks; never logged
 * @param adminToken    token of the reconciliation endpoint (blank: endpoint disabled); never logged
 * @param lab           lab switch
 */
@ConfigurationProperties("payplay")
public record PayPlayProperties(String engine, String routing, Providers providers, Provider provider,
                                Idempotency idempotency, Reconcile reconcile, String webhookSecret, String adminToken,
                                Lab lab) {

    /**
     * Provider list.
     *
     * @param enabled names of the providers registered at start
     */
    public record Providers(List<String> enabled) {
    }

    /**
     * Provider call settings.
     *
     * @param timeoutMs budget of one provider call in milliseconds
     */
    public record Provider(long timeoutMs) {
    }

    /**
     * Idempotency settings.
     *
     * @param waitMs how long a duplicate request waits for the first one
     */
    public record Idempotency(long waitMs) {
    }

    /**
     * Reconciliation settings.
     *
     * @param minAgeMs minimum age of a PENDING or UNKNOWN payment before it is examined
     */
    public record Reconcile(long minAgeMs) {
    }

    /**
     * Lab switch.
     *
     * @param enabled true exposes {@code /lab/**} and allows the legacy engine
     */
    public record Lab(boolean enabled) {
    }

    /** Masks both secrets so that logging the whole properties object can never leak them. */
    @Override
    public String toString() {
        return "PayPlayProperties[engine=" + engine + ", routing=" + routing + ", providers=" + providers
                + ", provider=" + provider + ", idempotency=" + idempotency + ", reconcile=" + reconcile
                + ", webhookSecret=***, adminToken=***, lab=" + lab + "]";
    }
}
`````

## `src/main/java/com/senior/payplay/config/ServiceBeans.java`

`````java
package com.senior.payplay.config;

import java.time.Clock;
import java.util.List;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;

import com.senior.payplay.core.PaymentFacade;
import com.senior.payplay.core.PaymentService;
import com.senior.payplay.core.WebhookSigner;
import com.senior.payplay.domain.OrderCatalog;
import com.senior.payplay.idempotency.IdempotencyRegistry;
import com.senior.payplay.legacy.LegacyPaymentProcessor;
import com.senior.payplay.observer.AuditTrailListener;
import com.senior.payplay.observer.CounterListener;
import com.senior.payplay.observer.FaultyListener;
import com.senior.payplay.observer.PaymentEventBus;
import com.senior.payplay.observer.ReceiptListener;
import com.senior.payplay.provider.ProviderBlueprint;
import com.senior.payplay.provider.ProviderFactory;
import com.senior.payplay.provider.ProviderRegistry;
import com.senior.payplay.provider.WebhookEmitter;
import com.senior.payplay.provider.decorator.ProviderMetrics;
import com.senior.payplay.provider.routing.RoutingMode;
import com.senior.payplay.provider.routing.SwitchableRouting;
import com.senior.payplay.provider.vendor.VendorSimulators;

import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * The composition root: every collaborator is built here from the settings, so the core only ever sees interfaces and plain
 * values (Dependency Inversion, Indirection). Bean names are part of the contract ({@code paymentFacade},
 * {@code webhookSigner}, {@code switchableRouting}, ...): the tests and the lab controller look them up.
 *
 * <p>The beans that read validated settings are {@code @DependsOn("startupChecks")}, so an unsafe configuration is refused with
 * a clear message before they run.
 */
@Configuration(proxyBeanMethods = false)
public class ServiceBeans {

    /** UTC system clock handed to the engine and the providers. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /** The fixed order fixture (O1, O2, O3). */
    @Bean
    public OrderCatalog orderCatalog() {
        return new OrderCatalog();
    }

    /** Audit trail observer. */
    @Bean
    public AuditTrailListener auditTrailListener() {
        return new AuditTrailListener();
    }

    /** Receipt observer; its payment lookup is wired by {@link #paymentFacade} for the refactored engine. */
    @Bean
    public ReceiptListener receiptListener() {
        return new ReceiptListener();
    }

    /** Event counter observer. */
    @Bean
    public CounterListener counterListener() {
        return new CounterListener();
    }

    /** The lab's failure-injecting observer; disabled until {@code POST /lab/listeners/faulty?enabled=true}. */
    @Bean
    public FaultyListener faultyListener() {
        return new FaultyListener();
    }

    /** The synchronous event bus with its four listeners subscribed in the contract order. */
    @Bean
    public PaymentEventBus paymentEventBus(AuditTrailListener auditTrailListener, ReceiptListener receiptListener,
                                           CounterListener counterListener, FaultyListener faultyListener) {
        PaymentEventBus bus = new PaymentEventBus();
        bus.subscribe(auditTrailListener);
        bus.subscribe(receiptListener);
        bus.subscribe(counterListener);
        bus.subscribe(faultyListener);
        return bus;
    }

    /** Idempotency registry shared by pay and refund. */
    @Bean
    public IdempotencyRegistry idempotencyRegistry() {
        return new IdempotencyRegistry();
    }

    /** HMAC-SHA256 signer of the provider callbacks (the secret was length-checked by the startup checks). */
    @Bean
    @DependsOn("startupChecks")
    public WebhookSigner webhookSigner(PayPlayProperties props) {
        return new WebhookSigner(props.webhookSecret());
    }

    /** Per-provider call counters. */
    @Bean
    public ProviderMetrics providerMetrics() {
        return new ProviderMetrics();
    }

    /** Factory over every blueprint found by component scan; a new provider is a new blueprint class and nothing here. */
    @Bean
    @DependsOn("startupChecks")
    public ProviderFactory providerFactory(List<ProviderBlueprint> blueprints, ProviderMetrics providerMetrics, Clock clock,
                                           PayPlayProperties props) {
        return new ProviderFactory(blueprints, providerMetrics, clock, props.provider().timeoutMs());
    }

    /** The providers enabled by {@code payplay.providers.enabled}. */
    @Bean
    public ProviderRegistry providerRegistry(ProviderFactory providerFactory, PayPlayProperties props) {
        return providerFactory.build(props.providers().enabled());
    }

    /** The routing strategy that the lab can switch at runtime. */
    @Bean
    @DependsOn("startupChecks")
    public SwitchableRouting switchableRouting(ProviderRegistry providerRegistry, PayPlayProperties props) {
        RoutingMode initial = RoutingMode.parse(props.routing()).orElse(RoutingMode.BY_METHOD);
        return new SwitchableRouting(providerRegistry, initial);
    }

    /**
     * The engine switch (single seam {@link PaymentFacade}): the pattern-based {@link PaymentService}, or the coupled baseline
     * for {@code payplay.engine=legacy} (lab only, checked at startup). The legacy engine gets no receipt lookup: receipts
     * are an observer feature of the refactored engine.
     */
    @Bean
    @DependsOn("startupChecks")
    public PaymentFacade paymentFacade(PayPlayProperties props, Clock clock, OrderCatalog orderCatalog,
                                       ProviderRegistry providerRegistry, SwitchableRouting switchableRouting,
                                       IdempotencyRegistry idempotencyRegistry, PaymentEventBus paymentEventBus,
                                       WebhookSigner webhookSigner, ReceiptListener receiptListener,
                                       ObjectProvider<VendorSimulators> vendorSimulators) {
        if ("legacy".equals(props.engine())) {
            return new LegacyPaymentProcessor(clock, vendorSimulators.getObject(), props.provider().timeoutMs());
        }
        PaymentService service = new PaymentService(clock, orderCatalog, providerRegistry, switchableRouting,
                idempotencyRegistry, paymentEventBus, webhookSigner, props.idempotency().waitMs(),
                props.reconcile().minAgeMs());
        // The lookup runs on the publishing thread and only reads the in-memory store: it never blocks.
        receiptListener.setPaymentLookup(service::findPayment);
        return service;
    }

    /** The simulated providers' callback path; the engine and the signer are resolved lazily (see its Javadoc). */
    @Bean
    public WebhookEmitter webhookEmitter(ObjectProvider<PaymentFacade> paymentFacade, ObjectProvider<WebhookSigner> webhookSigner,
                                         ServiceStats stats) {
        return new InProcessWebhookEmitter(paymentFacade, webhookSigner, stats);
    }

    /**
     * Strict, shared mapper (Jackson 3 mappers are immutable and thread safe).
     * <ul>
     *   <li>unknown properties and trailing tokens are rejected, duplicate keys are a syntax error (strict request reader);</li>
     *   <li>property order is the record component order (alphabetical sorting is switched off explicitly, so the JSON
     *       shape of the contract does not depend on a Jackson default);</li>
     *   <li>timestamps are Strings in every DTO, so no time module is needed.</li>
     * </ul>
     * Because this bean exists, Boot's own mapper auto-configuration backs off.
     */
    @Bean
    public JsonMapper payPlayJsonMapper() {
        return JsonMapper.builder()
                .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
                .build();
    }
}
`````

## `src/main/java/com/senior/payplay/config/ServiceStats.java`

`````java
package com.senior.payplay.config;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.LongAdder;

import org.springframework.stereotype.Component;

import com.senior.payplay.core.view.WebhookResult;

/**
 * Thread-safe HTTP-level counters behind {@code GET /lab/stats}: the request counters (written by the stats filter) and the
 * webhook and replay counters (written by the controllers and the in-process webhook emitter). The payment, bus, provider and
 * receipt numbers come from their own owners; the lab controller assembles the whole document.
 *
 * <p>Counters use {@link LongAdder} and concurrent collections, so recording never blocks a request. The request total is
 * published LAST (after the status counter and the in-flight gauge), so a reader that polls {@code requests.total} and then
 * reads the rest never sees a half-updated request.
 */
@Component
public class ServiceStats {

    private final LongAdder requestsTotal = new LongAdder();
    private final AtomicInteger inFlight = new AtomicInteger();
    private final AtomicInteger maxInFlight = new AtomicInteger();
    private final ConcurrentHashMap<Integer, LongAdder> byStatus = new ConcurrentHashMap<>();

    private final LongAdder replays = new LongAdder();
    private final LongAdder webhooksApplied = new LongAdder();
    private final LongAdder webhooksDuplicate = new LongAdder();
    private final LongAdder webhooksIgnored = new LongAdder();
    private final LongAdder webhooksRejected = new LongAdder();

    /** A counted request entered the filter chain. */
    public void requestStarted() {
        int now = inFlight.incrementAndGet();
        maxInFlight.accumulateAndGet(now, Math::max);
    }

    /** The counted request finished with this HTTP status. */
    public void requestFinished(int status) {
        byStatus.computeIfAbsent(status, k -> new LongAdder()).increment();
        inFlight.decrementAndGet();
        requestsTotal.increment(); // last
    }

    /** A request was answered as an idempotent replay (payment or refund). */
    public void replay() {
        replays.increment();
    }

    /** Counts a webhook that the engine answered with 200: applied, duplicate or ignored (any other text is not counted). */
    public void webhookResult(WebhookResult result) {
        if (result == null || result.result() == null) {
            return;
        }
        switch (result.result()) {
            case "applied" -> webhooksApplied.increment();
            case "duplicate" -> webhooksDuplicate.increment();
            case "ignored" -> webhooksIgnored.increment();
            default -> {
                // an unknown result text is not a counter of the contract
            }
        }
    }

    /** Counts a webhook that was answered 400, 401 or 404. */
    public void webhookRejected() {
        webhooksRejected.increment();
    }

    /** Number of replays counted since the last reset. */
    public long replays() {
        return replays.sum();
    }

    /** Clears every counter; the live in-flight gauge is kept and becomes the new maximum. */
    public void reset() {
        requestsTotal.reset();
        byStatus.clear();
        maxInFlight.set(inFlight.get());
        resetDomainCounters();
    }

    /** Clears the replay and webhook counters only (they belong to the payment state that {@code /lab/reset} forgets). */
    public void resetDomainCounters() {
        replays.reset();
        webhooksApplied.reset();
        webhooksDuplicate.reset();
        webhooksIgnored.reset();
        webhooksRejected.reset();
    }

    /** The {@code requests} block: total, byStatus (200 always present), inFlight, maxInFlight. */
    public Map<String, Object> requests() {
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
        return requests;
    }

    /** The {@code webhooks} block: applied, duplicate, ignored, rejected. */
    public Map<String, Object> webhooks() {
        Map<String, Object> webhooks = new LinkedHashMap<>();
        webhooks.put("applied", webhooksApplied.sum());
        webhooks.put("duplicate", webhooksDuplicate.sum());
        webhooks.put("ignored", webhooksIgnored.sum());
        webhooks.put("rejected", webhooksRejected.sum());
        return webhooks;
    }

    /**
     * Renders a nested map as {@code path=value} lines sorted by path, one per number, boolean or string; a null value is the
     * empty string, a list is its elements joined by commas. Nested maps are flattened with the key appended
     * ({@code requests.byStatus.200=3}).
     *
     * @param root the nested document
     * @return the lines, each ended by a line feed
     */
    public static String flat(Map<String, Object> root) {
        TreeMap<String, String> lines = new TreeMap<>();
        flatten("", root, lines);
        StringBuilder out = new StringBuilder();
        lines.forEach((k, v) -> out.append(k).append('=').append(v).append('\n'));
        return out.toString();
    }

    @SuppressWarnings("unchecked")
    private static void flatten(String prefix, Map<String, Object> map, Map<String, String> out) {
        for (Map.Entry<String, Object> e : map.entrySet()) {
            String path = prefix.isEmpty() ? e.getKey() : prefix + "." + e.getKey();
            Object value = e.getValue();
            if (value instanceof Map<?, ?> nested) {
                flatten(path, (Map<String, Object>) nested, out);
            } else if (value instanceof Iterable<?> list) {
                StringBuilder joined = new StringBuilder();
                for (Object element : list) {
                    if (joined.length() > 0) {
                        joined.append(',');
                    }
                    joined.append(element);
                }
                out.put(path, joined.toString());
            } else {
                out.put(path, value == null ? "" : value.toString());
            }
        }
    }
}
`````

## `src/main/java/com/senior/payplay/config/StartupChecks.java`

`````java
package com.senior.payplay.config;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import com.senior.payplay.provider.ProviderBlueprint;
import com.senior.payplay.provider.routing.RoutingMode;

/**
 * Refuses to start with unsafe or inconsistent settings (brief 3.8). Lab-only options never work by accident: the legacy
 * engine needs {@code payplay.lab.enabled=true}. Messages name the property, never a value that could be a secret.
 *
 * <p>The beans that consume the settings are declared {@code @DependsOn("startupChecks")} in {@link ServiceBeans}, so a bad
 * value is reported here, with a clear message, before any of them fails with a lower-level exception.
 */
@Component
public class StartupChecks implements InitializingBean {

    private static final int MIN_SECRET_LENGTH = 16;
    private static final Set<String> ENGINES = Set.of("refactored", "legacy");
    private static final Pattern IPV4_LOOPBACK = Pattern.compile("^127\\.[0-9]{1,3}\\.[0-9]{1,3}\\.[0-9]{1,3}$");
    private static final Set<String> NAMED_LOOPBACK = Set.of("localhost", "::1", "[::1]", "0:0:0:0:0:0:0:1");

    private final PayPlayProperties props;
    private final Environment environment;
    private final Set<String> availableProviders;

    /**
     * Creates the check.
     *
     * @param props      bound {@code payplay.*} properties
     * @param environment used to read {@code server.address} and {@code server.port}
     * @param blueprints the provider blueprints found by component scan (the names a provider list may use)
     */
    public StartupChecks(PayPlayProperties props, Environment environment, List<ProviderBlueprint> blueprints) {
        this.props = props;
        this.environment = environment;
        Set<String> names = new TreeSet<>();
        for (ProviderBlueprint blueprint : blueprints) {
            names.add(blueprint.name());
        }
        this.availableProviders = names;
    }

    @Override
    public void afterPropertiesSet() {
        validate();
    }

    /** Runs every rule; the first violation throws an {@link IllegalStateException}. */
    void validate() {
        require(props.providers() != null && props.provider() != null && props.idempotency() != null
                && props.reconcile() != null && props.lab() != null, "the payplay.* settings are incomplete (see application.properties)");

        // Secrets: lengths only, values are never part of a message.
        String secret = props.webhookSecret();
        require(secret != null && !secret.isBlank(),
                "payplay.webhook-secret must be set (environment PAYPLAY_WEBHOOK_SECRET)");
        require(secret.length() >= MIN_SECRET_LENGTH,
                "payplay.webhook-secret must be at least " + MIN_SECRET_LENGTH + " characters");
        String admin = props.adminToken();
        if (admin != null && !admin.isBlank()) {
            require(admin.length() >= MIN_SECRET_LENGTH,
                    "payplay.admin-token must be at least " + MIN_SECRET_LENGTH + " characters when it is set");
        }

        // Engine and lab mode.
        String engine = props.engine();
        require(engine != null && ENGINES.contains(engine), "payplay.engine must be refactored or legacy");
        if ("legacy".equals(engine)) {
            require(props.lab().enabled(), "payplay.engine=legacy is a lab-only option and requires payplay.lab.enabled=true");
        }

        // Routing.
        require(props.routing() != null && RoutingMode.parse(props.routing()).isPresent(),
                "payplay.routing must be BY_METHOD, FAILOVER or LOWEST_FEE");

        // Providers.
        List<String> enabled = props.providers().enabled();
        require(enabled != null && !enabled.isEmpty(), "payplay.providers.enabled must list at least one provider");
        Set<String> seen = new HashSet<>();
        for (String name : enabled) {
            require(name != null && !name.isBlank(), "payplay.providers.enabled must not contain an empty name");
            require(availableProviders.contains(name),
                    "payplay.providers.enabled contains a provider that is not available; available: " + availableProviders);
            require(seen.add(name), "payplay.providers.enabled must not list a provider twice");
        }

        // Ranges.
        require(props.provider().timeoutMs() >= 1 && props.provider().timeoutMs() <= 10_000,
                "payplay.provider.timeout-ms must be in 1..10000");
        require(props.idempotency().waitMs() >= 100 && props.idempotency().waitMs() <= 30_000,
                "payplay.idempotency.wait-ms must be in 100..30000");
        require(props.reconcile().minAgeMs() >= 0 && props.reconcile().minAgeMs() <= 3_600_000,
                "payplay.reconcile.min-age-ms must be in 0..3600000");

        // Network exposure: loopback only.
        String address = environment.getProperty("server.address");
        require(isLoopback(address), "server.address must be a loopback address (127.0.0.1): PayPlay is a local lab");
        Integer port = environment.getProperty("server.port", Integer.class);
        if (port != null) {
            require(port >= 0 && port <= 65535, "server.port must be in 0..65535");
        }
    }

    /** True for 127.x.x.x, localhost and the IPv6 loopback; a missing address (bind to all interfaces) is refused. */
    static boolean isLoopback(String address) {
        if (address == null) {
            return false;
        }
        String value = address.strip().toLowerCase(java.util.Locale.ROOT);
        return NAMED_LOOPBACK.contains(value) || IPV4_LOOPBACK.matcher(value).matches();
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
`````

## `src/main/java/com/senior/payplay/core/Errors.java`

`````java
package com.senior.payplay.core;

import com.senior.payplay.domain.PayPlayException;

/**
 * The single place of the gateway's business error codes and their message texts (brief 3.1 and 3.7).
 *
 * <p>Principle: one code, one message, one place. Messages never contain the instrument, a secret, a
 * class name or a stack trace. Codes owned by other packages ({@code illegal_transition},
 * {@code idempotency_abandoned}, {@code request_in_progress}) are not repeated here.
 */
public final class Errors {

    private Errors() {
    }

    public static PayPlayException invalidIdempotencyKey() {
        return new PayPlayException(400, "invalid_idempotency_key",
                "Idempotency-Key must be 8 to 64 characters of letters, digits, dot, underscore or hyphen");
    }

    public static PayPlayException invalidRequest(String detail) {
        return new PayPlayException(400, "invalid_request", detail);
    }

    public static PayPlayException invalidWait() {
        return new PayPlayException(400, "invalid_wait", "waitMs must be an integer from 0 to 5000");
    }

    public static PayPlayException invalidPaymentId() {
        return new PayPlayException(400, "invalid_payment_id", "payment id must look like PAY-000001");
    }

    public static PayPlayException invalidOrderId() {
        return new PayPlayException(400, "invalid_order_id", "order id must look like O1");
    }

    public static PayPlayException invalidCurrency() {
        return new PayPlayException(400, "invalid_currency", "only the currency INR is supported");
    }

    public static PayPlayException unsupportedMethod() {
        return new PayPlayException(400, "unsupported_method", "method must be one of CARD, UPI, WALLET");
    }

    public static PayPlayException invalidInstrument() {
        return new PayPlayException(400, "invalid_instrument", "the instrument is not valid for this payment method");
    }

    public static PayPlayException unsupportedProvider() {
        return new PayPlayException(400, "unsupported_provider", "the requested provider is not enabled");
    }

    public static PayPlayException invalidRefundAmount() {
        // Same text as Payment.MSG_REFUND_AMOUNT (package-private there): one code, one text.
        return new PayPlayException(400, "invalid_refund_amount", "Refund amount must be at least 1");
    }

    public static PayPlayException invalidWebhook() {
        return new PayPlayException(400, "invalid_webhook",
                "webhook body must be a JSON object with exactly eventId, merchantRef and a known event");
    }

    public static PayPlayException webhookSignatureInvalid() {
        return new PayPlayException(401, "webhook_signature_invalid", "webhook signature is missing or does not verify");
    }

    public static PayPlayException unknownOrder() {
        return new PayPlayException(404, "unknown_order", "the order does not exist");
    }

    public static PayPlayException paymentNotFound() {
        return new PayPlayException(404, "payment_not_found", "the payment does not exist");
    }

    public static PayPlayException unknownProvider() {
        return new PayPlayException(404, "unknown_provider", "the provider is not enabled");
    }

    public static PayPlayException orderAlreadyPaid() {
        return new PayPlayException(409, "order_already_paid", "another payment of this order already succeeded");
    }

    public static PayPlayException paymentInProgress() {
        return new PayPlayException(409, "payment_in_progress", "another payment of this order is still in progress");
    }

    public static PayPlayException invalidRefundState() {
        // Same text as Payment.MSG_REFUND_STATE: the service pre-checks (to spare the provider call), Payment.addRefund re-checks.
        return new PayPlayException(409, "invalid_refund_state", "Only a succeeded or partially refunded payment can be refunded");
    }

    public static PayPlayException amountMismatch() {
        return new PayPlayException(422, "amount_mismatch", "the amount does not equal the order total");
    }

    public static PayPlayException providerNotCapable() {
        return new PayPlayException(422, "provider_not_capable", "the requested provider does not support this method");
    }

    public static PayPlayException noProviderForMethod() {
        return new PayPlayException(422, "no_provider_for_method", "no enabled provider can handle this method");
    }

    public static PayPlayException idempotencyKeyReused() {
        return new PayPlayException(422, "idempotency_key_reused", "this Idempotency-Key was used with a different request");
    }

    public static PayPlayException refundExceedsCaptured() {
        // Same text as Payment.MSG_REFUND_EXCEEDS.
        return new PayPlayException(422, "refund_exceeds_captured", "Refund amount exceeds the refundable amount of the payment");
    }

    public static PayPlayException refundDeclined() {
        return new PayPlayException(422, "refund_declined", "the provider declined the refund");
    }

    public static PayPlayException providerUnavailable() {
        return new PayPlayException(502, "provider_unavailable", "the provider could not process the refund, retry later");
    }

    public static PayPlayException internalError() {
        return new PayPlayException(500, "internal_error", "internal error");
    }
}
`````

## `src/main/java/com/senior/payplay/core/PayCommand.java`

`````java
package com.senior.payplay.core;

/**
 * The web layer's request to create a payment, as raw values: nothing is validated or parsed yet, so
 * the single place of validation is {@link PaymentService} (and the legacy baseline duplicates it on
 * purpose).
 *
 * <p>Pattern: Command object (a parameter object for the facade seam).
 *
 * @param waitMs how long the caller is willing to wait for an asynchronous confirmation (0 to 5000)
 */
public record PayCommand(String idempotencyKey, String orderId, Long amount, String currency, String method,
                         String instrument, String providerHint, long waitMs) {
}
`````

## `src/main/java/com/senior/payplay/core/PaymentFacade.java`

`````java
package com.senior.payplay.core;

import com.senior.payplay.core.view.PayResult;
import com.senior.payplay.core.view.PaymentEventView;
import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.core.view.ProviderView;
import com.senior.payplay.core.view.ReconcileReport;
import com.senior.payplay.core.view.RefundResult;
import com.senior.payplay.core.view.WebhookResult;

import java.util.List;

/**
 * The single seam used by the web layer.
 *
 * <p>Patterns and principles: Facade, GRASP Controller, Dependency Inversion. The controllers depend on
 * this interface only; {@link PaymentService} (the refactored engine) and the coupled legacy baseline
 * both implement it, so the same HTTP tests and scenarios drive both engines.
 */
public interface PaymentFacade {

    PayResult pay(PayCommand c);

    PaymentView get(String paymentId);

    List<PaymentView> forOrder(String orderId);

    List<PaymentEventView> events(String paymentId);

    RefundResult refund(RefundCommand c);

    WebhookResult webhook(String provider, String signature, byte[] rawBody);

    ReconcileReport reconcile();

    List<ProviderView> providers();

    void reset();
}
`````

## `src/main/java/com/senior/payplay/core/PaymentService.java`

`````java
package com.senior.payplay.core;

import com.senior.payplay.core.method.MethodHandler;
import com.senior.payplay.core.method.MethodHandlers;
import com.senior.payplay.core.view.PayResult;
import com.senior.payplay.core.view.PaymentEventView;
import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.core.view.ProviderView;
import com.senior.payplay.core.view.ReconcileReport;
import com.senior.payplay.core.view.RefundResult;
import com.senior.payplay.core.view.RefundView;
import com.senior.payplay.core.view.WebhookResult;
import com.senior.payplay.domain.Order;
import com.senior.payplay.domain.OrderCatalog;
import com.senior.payplay.domain.Payment;
import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;
import com.senior.payplay.domain.Refund;
import com.senior.payplay.idempotency.IdempotencyRegistry;
import com.senior.payplay.observer.PaymentEventBus;
import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;
import com.senior.payplay.provider.ProviderRegistry;
import com.senior.payplay.provider.routing.RoutingRequest;
import com.senior.payplay.provider.routing.RoutingStrategy;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;

/**
 * The orchestration of the refactored gateway: it knows the order of the steps, never a vendor.
 *
 * <p>Patterns and principles: Facade implementation and GRASP Controller (one use-case entry per
 * method), Dependency Inversion (only ports, the registry, a routing Strategy and the domain are
 * imported; an architecture test forbids {@code provider.vendor} and {@code legacy}), Open/Closed (a new
 * provider or method changes no line here), Single Responsibility (webhooks, reconciliation, state
 * announcements and storage live in their own collaborators).
 *
 * <p>Payment creation, in this order (brief 3.1): validation without side effects, idempotency claim, order
 * guard and creation under a per-order lock, charging OUTSIDE every lock, claim completion. A claim is
 * always completed or abandoned: errors are never stored, so the same key can be retried.
 */
public final class PaymentService implements PaymentFacade {

    private static final String SCOPE_PAY = "pay";
    private static final String SCOPE_REFUND = "refund";

    private final Clock clock;
    private final OrderCatalog orders;
    private final ProviderRegistry providers;
    private final RoutingStrategy routing;
    private final IdempotencyRegistry idempotency;
    private final PaymentEventBus bus;
    private final long idempotencyWaitMs;
    private final MethodHandlers methods = new MethodHandlers();
    private final PaymentStore store = new PaymentStore();
    private final Transitions transitions;
    private final WebhookProcessor webhooks;
    private final Reconciler reconciler;

    public PaymentService(Clock clock, OrderCatalog orders, ProviderRegistry providers, RoutingStrategy routing,
                          IdempotencyRegistry idempotency, PaymentEventBus bus, WebhookSigner signer,
                          long idempotencyWaitMs, long minReconcileAgeMs) {
        this.clock = Objects.requireNonNull(clock, "clock");
        this.orders = Objects.requireNonNull(orders, "orders");
        this.providers = Objects.requireNonNull(providers, "providers");
        this.routing = Objects.requireNonNull(routing, "routing");
        this.idempotency = Objects.requireNonNull(idempotency, "idempotency");
        this.bus = Objects.requireNonNull(bus, "bus");
        this.idempotencyWaitMs = idempotencyWaitMs;
        this.transitions = new Transitions(clock, bus);
        this.webhooks = new WebhookProcessor(providers, store, transitions, Objects.requireNonNull(signer, "signer"));
        this.reconciler = new Reconciler(clock, providers, store, transitions, minReconcileAgeMs);
    }

    /** Everything the validation step decided, so that routing is asked exactly once per request. */
    private record Validated(Order order, MethodHandler handler, PaymentMethod method, String instrument,
                             String providerHint, List<PaymentProvider> candidates, long fee, String fingerprint) {
    }

    // ------------------------------------------------------------------ pay

    @Override
    public PayResult pay(PayCommand c) {
        Objects.requireNonNull(c, "command");
        RequestValidation.requireKey(c.idempotencyKey());
        RequestValidation.requireWait(c.waitMs());
        Validated v = validate(c);

        String key = c.idempotencyKey();
        IdempotencyRegistry.Claim claim = idempotency.claim(SCOPE_PAY, key, v.fingerprint());
        if (!claim.fresh()) {
            return replayOfPayment(claim);
        }

        boolean settled = false; // true once the claim was completed
        try {
            Payment payment = createUnderOrderGuard(v, key);
            try {
                transitions.publish("payment.created", payment, "order " + payment.orderId() + " amount " + payment.amount());
                charge(payment, v);
            } catch (RuntimeException e) {
                failInternally(payment);
                throw Errors.internalError();
            }
            idempotency.complete(SCOPE_PAY, key, payment.id());
            settled = true;
            awaitConfirmation(payment, c.waitMs());
            return new PayResult(ViewMapper.payment(payment), true, false);
        } finally {
            if (!settled) {
                idempotency.abandon(SCOPE_PAY, key);
            }
        }
    }

    private PayResult replayOfPayment(IdempotencyRegistry.Claim claim) {
        if (!claim.fingerprintMatches()) {
            throw Errors.idempotencyKeyReused();
        }
        String paymentId = claim.awaitResourceId(idempotencyWaitMs);
        Payment payment = store.find(paymentId).orElseThrow(Errors::paymentNotFound);
        return new PayResult(ViewMapper.payment(payment), false, true);
    }

    /** Step 2: every check that has no side effect, in the documented order. */
    private Validated validate(PayCommand c) {
        if (c.orderId() == null || c.amount() == null || c.currency() == null || c.method() == null
                || c.instrument() == null) {
            throw Errors.invalidRequest("orderId, amount, currency, method and instrument are required");
        }
        Order order = orders.find(c.orderId()).orElseThrow(Errors::unknownOrder);
        if (!order.currency().equals(c.currency())) {
            throw Errors.invalidCurrency();
        }
        long amount = c.amount();
        RequestValidation.requireAmountInRange(amount);
        if (amount != order.amount()) {
            throw Errors.amountMismatch();
        }
        PaymentMethod method = PaymentMethod.parse(c.method()).orElseThrow(Errors::unsupportedMethod);
        MethodHandler handler = methods.of(method);
        handler.validate(c.instrument());
        String hint = c.providerHint();
        if (hint != null) {
            PaymentProvider hinted = providers.find(hint).orElseThrow(Errors::unsupportedProvider);
            if (!hinted.capabilities().methods().contains(method)) {
                throw Errors.providerNotCapable();
            }
        }
        List<PaymentProvider> candidates = List.copyOf(
                routing.route(new RoutingRequest(method, amount, Optional.ofNullable(hint))));
        if (candidates.isEmpty()) {
            throw Errors.noProviderForMethod();
        }
        // The fee is the first candidate's: a documented simplification, it is not updated after a failover.
        long fee = candidates.get(0).capabilities().fee().feeFor(amount);
        String fingerprint = RequestValidation.fingerprint(order.orderId(), Long.toString(amount), c.currency(),
                method.name(), c.instrument(), hint);
        return new Validated(order, handler, method, c.instrument(), hint, candidates, fee, fingerprint);
    }

    /**
     * Steps 4 and 5: the duplicate-payment guard and the creation of the payment form one critical section per
     * order, otherwise two requests with different keys could both pass the guard. Nothing slow happens in it.
     */
    private Payment createUnderOrderGuard(Validated v, String key) {
        String orderId = v.order().orderId();
        synchronized (store.orderLock(orderId)) {
            guardOrder(orderId);
            Payment payment = new Payment(store.nextPaymentId(), key, v.fingerprint(), v.order(), v.method(),
                    v.handler().mask(v.instrument()), v.fee(), clock.instant());
            store.add(payment);
            return payment;
        }
    }

    private void guardOrder(String orderId) {
        boolean inProgress = false;
        for (Payment other : store.forOrder(orderId)) {
            PaymentStatus s = other.status();
            if (s == PaymentStatus.SUCCEEDED || s == PaymentStatus.PARTIALLY_REFUNDED || s == PaymentStatus.REFUNDED) {
                throw Errors.orderAlreadyPaid();
            }
            if (s == PaymentStatus.PENDING || s == PaymentStatus.UNKNOWN || s == PaymentStatus.CREATED) {
                inProgress = true;
            }
        }
        if (inProgress) {
            throw Errors.paymentInProgress();
        }
    }

    /**
     * Step 6: the candidate loop, run without any lock. Failover happens only for NOT_PROCESSED (the provider
     * certainly did nothing); UNKNOWN never fails over because a second provider could charge twice.
     */
    private void charge(Payment p, Validated v) {
        List<PaymentProvider> candidates = v.candidates();
        ProviderCharge request = ProviderCharge.builder().merchantRef(p.id()).amount(p.amount())
                .currency(p.currency()).method(p.method()).instrument(v.instrument()).build();
        for (int i = 0; i < candidates.size(); i++) {
            PaymentProvider candidate = candidates.get(i);
            p.assignProvider(candidate.name());
            if (i == 0) {
                transitions.apply(p, PaymentTrigger.SENT, "sent to " + candidate.name(), null);
            }
            ProviderResult result = candidate.charge(request);
            if (result == null) {
                throw new IllegalStateException("provider returned no result");
            }
            boolean hasNext = i + 1 < candidates.size();
            if (result.outcome() == ProviderResult.Outcome.NOT_PROCESSED && hasNext) {
                transitions.publish("payment.failover", p, candidate.name() + "->" + candidates.get(i + 1).name()
                        + " after " + result.code());
                continue;
            }
            applyOutcome(p, result);
            return;
        }
    }

    /** Maps a final provider answer to a trigger; a payment decided meanwhile by a webhook is left alone. */
    private void applyOutcome(Payment p, ProviderResult result) {
        switch (result.outcome()) {
            case APPROVED ->
                    transitions.tryApply(p, PaymentTrigger.PROVIDER_SUCCESS, "approved by " + p.provider(), null);
            case DECLINED ->
                    transitions.tryApply(p, PaymentTrigger.PROVIDER_DECLINE, "declined by " + p.provider(), result.code());
            case NOT_PROCESSED ->
                    transitions.tryApply(p, PaymentTrigger.PROVIDER_FAILURE, "not processed by " + p.provider(), result.code());
            case UNKNOWN ->
                    transitions.tryApply(p, PaymentTrigger.PROVIDER_TIMEOUT, "no answer from " + p.provider(), null);
            case ACCEPTED_PENDING -> {
                // Stay PENDING: the webhook or reconciliation decides.
            }
        }
    }

    /** A bug escaped from a provider or a listener: the payment must not stay PENDING forever. */
    private void failInternally(Payment p) {
        try {
            transitions.tryApply(p, PaymentTrigger.PROVIDER_FAILURE, "internal error", "internal_error");
        } catch (RuntimeException ignored) {
            // The original problem is what the caller must see; the order guard still protects against a second charge.
        }
    }

    /** waitMs turns an asynchronous confirmation into a bounded synchronous answer (the cost: a held request thread). */
    private void awaitConfirmation(Payment p, long waitMs) {
        if (waitMs > 0 && p.status() == PaymentStatus.PENDING) {
            try {
                p.awaitSettled(waitMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    // ----------------------------------------------------------- queries

    @Override
    public PaymentView get(String paymentId) {
        return ViewMapper.payment(require(paymentId));
    }

    @Override
    public List<PaymentView> forOrder(String orderId) {
        RequestValidation.requireOrderId(orderId);
        if (orders.find(orderId).isEmpty()) {
            throw Errors.unknownOrder();
        }
        return store.forOrder(orderId).stream().map(ViewMapper::payment).toList();
    }

    @Override
    public List<PaymentEventView> events(String paymentId) {
        Payment p = require(paymentId);
        synchronized (p) {
            return p.events().stream().map(ViewMapper::event).toList();
        }
    }

    private Payment require(String paymentId) {
        RequestValidation.requirePaymentId(paymentId);
        return store.find(paymentId).orElseThrow(Errors::paymentNotFound);
    }

    @Override
    public List<ProviderView> providers() {
        return providers.all().stream()
                .map(p -> new ProviderView(p.name(),
                        p.capabilities().methods().stream().map(PaymentMethod::name).sorted().toList(),
                        p.capabilities().asynchronous(),
                        p.capabilities().fee().description()))
                .toList();
    }

    // ------------------------------------------------------------ refund

    @Override
    public RefundResult refund(RefundCommand c) {
        Objects.requireNonNull(c, "command");
        RequestValidation.requireKey(c.idempotencyKey());
        Payment payment = require(c.paymentId());
        RequestValidation.requireRefundAmount(c.amount());
        RequestValidation.requireReason(c.reason());
        long amount = c.amount();

        String key = c.idempotencyKey();
        String fingerprint = RequestValidation.fingerprint(payment.id(), Long.toString(amount), c.reason());
        IdempotencyRegistry.Claim claim = idempotency.claim(SCOPE_REFUND, key, fingerprint);
        if (!claim.fresh()) {
            return replayOfRefund(payment, claim);
        }

        boolean settled = false;
        ReentrantLock lock = store.refundLock(payment.id());
        lock.lock(); // serializes the refunds of THIS payment, held across the provider call on purpose
        try {
            RefundView view = refundLocked(payment, c, amount, fingerprint);
            idempotency.complete(SCOPE_REFUND, key, view.refundId());
            settled = true;
            return new RefundResult(view, false);
        } finally {
            lock.unlock();
            if (!settled) {
                idempotency.abandon(SCOPE_REFUND, key);
            }
        }
    }

    private RefundResult replayOfRefund(Payment payment, IdempotencyRegistry.Claim claim) {
        if (!claim.fingerprintMatches()) {
            throw Errors.idempotencyKeyReused();
        }
        String refundId = claim.awaitResourceId(idempotencyWaitMs);
        Refund refund = payment.refunds().stream()
                .filter(r -> r.refundId().equals(refundId))
                .findFirst()
                .orElseThrow(Errors::paymentNotFound);
        return new RefundResult(ViewMapper.refund(payment, refund), true);
    }

    /** Steps 3 and 4 of the refund, called with the payment's refund lock held. */
    private RefundView refundLocked(Payment payment, RefundCommand c, long amount, String fingerprint) {
        PaymentStatus status = payment.status();
        if (status != PaymentStatus.SUCCEEDED && status != PaymentStatus.PARTIALLY_REFUNDED) {
            throw Errors.invalidRefundState();
        }
        if (amount > payment.refundable()) {
            throw Errors.refundExceedsCaptured();
        }
        // Allocated only after the checks, so rejected requests do not burn refund numbers.
        String refundId = store.refundIdFor(c.idempotencyKey(), fingerprint);
        ProviderResult result = askProviderToRefund(payment, refundId, amount);
        if (result.outcome() == ProviderResult.Outcome.DECLINED) {
            throw Errors.refundDeclined();
        }
        if (result.outcome() != ProviderResult.Outcome.APPROVED) {
            // Nothing is recorded; the claim is abandoned so the client may retry with the same key and refundRef.
            throw Errors.providerUnavailable();
        }
        PaymentStatus from;
        PaymentStatus to;
        Refund refund;
        synchronized (payment) {
            from = payment.status();
            refund = payment.addRefund(refundId, c.idempotencyKey(), amount, c.reason(), clock.instant());
            to = payment.status();
        }
        PaymentTrigger trigger = to == PaymentStatus.REFUNDED ? PaymentTrigger.REFUND_FULL : PaymentTrigger.REFUND_PARTIAL;
        transitions.announce(payment, new Transitions.Change(from, to, trigger));
        transitions.publish("refund.completed", payment, refundId + " amount " + amount);
        return ViewMapper.refund(payment, refund);
    }

    private ProviderResult askProviderToRefund(Payment payment, String refundId, long amount) {
        Optional<PaymentProvider> provider = payment.provider() == null
                ? Optional.empty() : providers.find(payment.provider());
        if (provider.isEmpty()) {
            throw Errors.providerUnavailable();
        }
        ProviderResult result = provider.get().refund(new ProviderRefund(payment.id(), refundId, amount));
        if (result == null) {
            throw Errors.providerUnavailable();
        }
        return result;
    }

    // ------------------------------------------- webhook, reconcile, reset

    @Override
    public WebhookResult webhook(String provider, String signature, byte[] rawBody) {
        return webhooks.process(provider, signature, rawBody);
    }

    @Override
    public ReconcileReport reconcile() {
        return reconciler.run();
    }

    /** Lab reset: payments, event ids, both id sequences and the idempotency registry; not for use under load. */
    @Override
    public void reset() {
        store.clear();
        webhooks.clear();
        idempotency.clear();
    }

    /** For the lab statistics: number of payments held. */
    public int paymentCount() {
        return store.size();
    }

    /** For the lab statistics: every payment, ascending by id. */
    public List<PaymentView> allPayments() {
        return store.all().stream().map(ViewMapper::payment).toList();
    }

    /**
     * Lookup of the aggregate for observers that need amount, currency and provider (wire it into
     * {@code ReceiptListener.setPaymentLookup}). Not part of the facade: the aggregate never leaves the core
     * through the web layer.
     */
    public Optional<Payment> findPayment(String paymentId) {
        return store.find(paymentId);
    }
}
`````

## `src/main/java/com/senior/payplay/core/PaymentStore.java`

`````java
package com.senior.payplay.core;

import com.senior.payplay.domain.Payment;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

/**
 * In-memory home of the payments plus everything that must be per payment or per order: id sequences and
 * the lock objects.
 *
 * <p>Principle: Pure Fabrication (the persistence concern kept out of the orchestration; ADR-001 says
 * state lives in memory and a restart forgets it). Locks are per order and per payment, never global,
 * so that one slow provider call never blocks unrelated payments.
 */
final class PaymentStore {

    private final ConcurrentHashMap<String, Payment> byId = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, List<Payment>> byOrder = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Object> orderLocks = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, ReentrantLock> refundLocks = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> refundRefs = new ConcurrentHashMap<>();
    private final AtomicInteger paymentSequence = new AtomicInteger();
    private final AtomicInteger refundSequence = new AtomicInteger();

    String nextPaymentId() {
        return String.format(Locale.ROOT, "PAY-%06d", paymentSequence.incrementAndGet());
    }

    String nextRefundId() {
        return String.format(Locale.ROOT, "RFD-%06d", refundSequence.incrementAndGet());
    }

    void add(Payment p) {
        byId.put(p.id(), p);
        byOrder.computeIfAbsent(p.orderId(), k -> new CopyOnWriteArrayList<>()).add(p);
    }

    Optional<Payment> find(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(byId.get(id));
    }

    /** Payments of one order, ascending by id. */
    List<Payment> forOrder(String orderId) {
        List<Payment> list = byOrder.get(orderId);
        List<Payment> copy = list == null ? new ArrayList<>() : new ArrayList<>(list);
        copy.sort(Comparator.comparing(Payment::id));
        return copy;
    }

    /** Every payment, ascending by id. */
    List<Payment> all() {
        List<Payment> copy = new ArrayList<>(byId.values());
        copy.sort(Comparator.comparing(Payment::id));
        return copy;
    }

    /** Monitor object that serializes the duplicate guard and the creation of payments of one order. */
    Object orderLock(String orderId) {
        return orderLocks.computeIfAbsent(orderId, k -> new Object());
    }

    /** Lock that serializes the refunds of one payment (it is held across the provider call). */
    ReentrantLock refundLock(String paymentId) {
        return refundLocks.computeIfAbsent(paymentId, k -> new ReentrantLock());
    }

    /**
     * The refund id (also the provider's refundRef) for an idempotency key plus request fingerprint. A client
     * retry after a 502 reuses it, so a vendor that deduplicates by refundRef cannot refund twice.
     */
    String refundIdFor(String key, String fingerprint) {
        return refundRefs.computeIfAbsent(key + "|" + fingerprint, k -> nextRefundId());
    }

    int size() {
        return byId.size();
    }

    /** Forgets everything and restarts both sequences at 1 (lab reset; not safe while requests are in flight). */
    void clear() {
        byId.clear();
        byOrder.clear();
        orderLocks.clear();
        refundLocks.clear();
        refundRefs.clear();
        paymentSequence.set(0);
        refundSequence.set(0);
    }
}
`````

## `src/main/java/com/senior/payplay/core/Reconciler.java`

`````java
package com.senior.payplay.core;

import com.senior.payplay.core.view.ReconcileItem;
import com.senior.payplay.core.view.ReconcileReport;
import com.senior.payplay.domain.Payment;
import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;
import com.senior.payplay.port.ProviderResult;
import com.senior.payplay.provider.ProviderRegistry;
import com.senior.payplay.port.PaymentProvider;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Resolves payments whose outcome the gateway does not know (PENDING or UNKNOWN) by asking the provider's
 * own ledger, then compares the two ledgers.
 *
 * <p>Principle: when a call times out the honest answer is "unknown", never "failed" (a failure would let
 * the customer pay twice). The way out is to ask the provider afterwards with the same merchant reference.
 * Known defect 4: this runs only when called; there is no schedule, no backoff and no alert.
 */
final class Reconciler {

    private final Clock clock;
    private final ProviderRegistry providers;
    private final PaymentStore store;
    private final Transitions transitions;
    private final long minAgeMs;

    Reconciler(Clock clock, ProviderRegistry providers, PaymentStore store, Transitions transitions, long minAgeMs) {
        this.clock = clock;
        this.providers = providers;
        this.store = store;
        this.transitions = transitions;
        this.minAgeMs = minAgeMs;
    }

    ReconcileReport run() {
        Instant now = clock.instant();
        int examined = 0;
        int resolved = 0;
        int stillUnknown = 0;
        List<ReconcileItem> items = new ArrayList<>();
        for (Payment p : store.all()) {
            PaymentStatus status = p.status();
            if ((status != PaymentStatus.PENDING && status != PaymentStatus.UNKNOWN) || !oldEnough(p, now)) {
                continue;
            }
            examined++;
            ReconcileItem item = resolve(p, status);
            if (item == null) {
                stillUnknown++;
            } else {
                resolved++;
                items.add(item);
            }
        }
        return new ReconcileReport(examined, resolved, stillUnknown, List.copyOf(items), ledgerMismatches());
    }

    private boolean oldEnough(Payment p, Instant now) {
        return Duration.between(p.createdAt(), now).toMillis() >= minAgeMs;
    }

    /** The resolved item, or null when the provider could not tell (or the payment was decided meanwhile). */
    private ReconcileItem resolve(Payment p, PaymentStatus before) {
        ProviderResult answer = ask(p);
        PaymentTrigger trigger;
        String failureCode = null;
        String reason;
        switch (answer.outcome()) {
            case APPROVED -> {
                trigger = PaymentTrigger.RECONCILED_SUCCESS;
                reason = "vendor_approved";
            }
            case DECLINED -> {
                trigger = PaymentTrigger.RECONCILED_DECLINE;
                failureCode = answer.code();
                reason = "vendor_declined";
            }
            case NOT_PROCESSED -> {
                trigger = PaymentTrigger.RECONCILED_FAILURE;
                failureCode = "not_found_at_provider";
                reason = "not_found_at_provider";
            }
            default -> {
                return null;
            }
        }
        Transitions.Change change = transitions.tryApply(p, trigger, "reconciliation: " + reason, failureCode);
        if (change == null) {
            return null;
        }
        transitions.publish("reconcile.resolved", p, change.detail() + " reason=" + reason);
        return new ReconcileItem(p.id(), p.provider(), before.name(), change.to().name(), reason);
    }

    /** Provider answer for the payment's merchant reference; any problem is reported as UNKNOWN. */
    private ProviderResult ask(Payment p) {
        String name = p.provider();
        Optional<PaymentProvider> provider = name == null ? Optional.empty() : providers.find(name);
        if (provider.isEmpty()) {
            return ProviderResult.unknown("provider_missing", "provider is not enabled");
        }
        try {
            ProviderResult r = provider.get().queryStatus(p.id());
            return r == null ? ProviderResult.unknown("no_answer", "provider gave no answer") : r;
        } catch (RuntimeException e) {
            return ProviderResult.unknown("query_failed", "status query failed");
        }
    }

    /**
     * One line per payment where the gateway and the vendor disagree on whether money moved, e.g.
     * {@code paymentId=PAY-000001 gateway=FAILED vendor=APPROVED}. Empty means the ledgers agree.
     */
    private List<String> ledgerMismatches() {
        List<String> lines = new ArrayList<>();
        for (Payment p : store.all()) {
            if (p.provider() == null) {
                continue;
            }
            PaymentStatus gateway = p.status();
            boolean gatewayMoney = gateway == PaymentStatus.SUCCEEDED || gateway == PaymentStatus.PARTIALLY_REFUNDED
                    || gateway == PaymentStatus.REFUNDED;
            boolean gatewayNoMoney = gateway == PaymentStatus.DECLINED || gateway == PaymentStatus.FAILED;
            if (!gatewayMoney && !gatewayNoMoney) {
                continue;
            }
            ProviderResult.Outcome vendor = ask(p).outcome();
            boolean vendorMoney = vendor == ProviderResult.Outcome.APPROVED;
            if ((gatewayMoney && !vendorMoney) || (gatewayNoMoney && vendorMoney)) {
                lines.add("paymentId=" + p.id() + " gateway=" + gateway + " vendor=" + vendor);
            }
        }
        return List.copyOf(lines);
    }
}
`````

## `src/main/java/com/senior/payplay/core/RefundCommand.java`

`````java
package com.senior.payplay.core;

/**
 * The web layer's request to refund (part of) a payment, as raw values.
 *
 * <p>Pattern: Command object.
 */
public record RefundCommand(String idempotencyKey, String paymentId, Long amount, String reason) {
}
`````

## `src/main/java/com/senior/payplay/core/RequestValidation.java`

`````java
package com.senior.payplay.core;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.regex.Pattern;

/**
 * Side-effect-free checks of the raw string inputs of the facade: identifiers, keys and limits, plus the
 * request fingerprint.
 *
 * <p>Principle: validate at the boundary, before anything is claimed, created or sent to a provider;
 * every failure carries the stable code of brief 3.1 (texts live in {@link Errors}).
 */
public final class RequestValidation {

    public static final Pattern PAYMENT_ID = Pattern.compile("^PAY-[0-9]{6}$");
    public static final Pattern ORDER_ID = Pattern.compile("^O[0-9]{1,6}$");
    public static final Pattern IDEMPOTENCY_KEY = Pattern.compile("^[A-Za-z0-9._-]{8,64}$");
    public static final Pattern EVENT_ID = Pattern.compile("^[A-Za-z0-9._-]{8,64}$");

    public static final long MIN_AMOUNT = 1L;
    public static final long MAX_AMOUNT = 10_000_000L;
    public static final long MAX_WAIT_MS = 5000L;
    public static final int MAX_REASON_LENGTH = 100;

    private RequestValidation() {
    }

    public static boolean matches(Pattern p, String value) {
        return value != null && p.matcher(value).matches();
    }

    public static void requireKey(String key) {
        if (!matches(IDEMPOTENCY_KEY, key)) {
            throw Errors.invalidIdempotencyKey();
        }
    }

    public static void requirePaymentId(String id) {
        if (!matches(PAYMENT_ID, id)) {
            throw Errors.invalidPaymentId();
        }
    }

    public static void requireOrderId(String id) {
        if (!matches(ORDER_ID, id)) {
            throw Errors.invalidOrderId();
        }
    }

    public static void requireWait(long waitMs) {
        if (waitMs < 0 || waitMs > MAX_WAIT_MS) {
            throw Errors.invalidWait();
        }
    }

    /** Amount range of a payment request (400 invalid_request); equality with the order total is checked later. */
    public static void requireAmountInRange(long amount) {
        if (amount < MIN_AMOUNT || amount > MAX_AMOUNT) {
            // Same text as PaymentRequest.Builder.build(); the range check must come before the method check here.
            throw Errors.invalidRequest("amount must be between " + MIN_AMOUNT + " and " + MAX_AMOUNT);
        }
    }

    public static void requireRefundAmount(Long amount) {
        if (amount == null || amount < MIN_AMOUNT) {
            throw Errors.invalidRefundAmount();
        }
    }

    public static void requireReason(String reason) {
        if (reason == null || reason.isEmpty() || reason.length() > MAX_REASON_LENGTH) {
            throw Errors.invalidRequest("reason must be 1 to " + MAX_REASON_LENGTH + " characters");
        }
    }

    /** SHA-256 hex of the parts joined with '|': equal requests give equal fingerprints (null counts as empty). */
    public static String fingerprint(String... parts) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                sb.append('|');
            }
            sb.append(parts[i] == null ? "" : parts[i]);
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(sb.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
`````

## `src/main/java/com/senior/payplay/core/StrictJson.java`

`````java
package com.senior.payplay.core;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A deliberately tiny strict parser for one shape: a flat JSON object whose values are all strings.
 *
 * <p>Why not a JSON library here: the core stays free of web-layer dependencies, and the webhook body is
 * attacker-controlled input, so the parser rejects everything that is not exactly that shape: invalid
 * UTF-8, duplicate keys, non-string values, nesting, control characters in strings, trailing content.
 * Every rejection is an {@link IllegalArgumentException}; the caller maps it to 400 invalid_webhook.
 */
final class StrictJson {

    private StrictJson() {
    }

    static Map<String, String> parseStringObject(byte[] raw) {
        if (raw == null) {
            throw new IllegalArgumentException("empty body");
        }
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(raw)).toString();
        } catch (CharacterCodingException e) {
            throw new IllegalArgumentException("invalid UTF-8");
        }
        return new Parser(text).parse();
    }

    private static final class Parser {

        private final String s;
        private int i;

        Parser(String s) {
            this.s = s;
        }

        Map<String, String> parse() {
            Map<String, String> result = new LinkedHashMap<>();
            skipWhitespace();
            expect('{');
            skipWhitespace();
            if (peek() == '}') {
                i++;
            } else {
                while (true) {
                    skipWhitespace();
                    String key = readString();
                    skipWhitespace();
                    expect(':');
                    skipWhitespace();
                    String value = readString();
                    if (result.put(key, value) != null) {
                        throw new IllegalArgumentException("duplicate key");
                    }
                    skipWhitespace();
                    char c = next();
                    if (c == '}') {
                        break;
                    }
                    if (c != ',') {
                        throw new IllegalArgumentException("expected , or }");
                    }
                }
            }
            skipWhitespace();
            if (i != s.length()) {
                throw new IllegalArgumentException("trailing content");
            }
            return result;
        }

        private String readString() {
            expect('"');
            StringBuilder sb = new StringBuilder();
            while (true) {
                char c = next();
                if (c == '"') {
                    return sb.toString();
                }
                if (c < 0x20) {
                    throw new IllegalArgumentException("control character in string");
                }
                if (c != '\\') {
                    sb.append(c);
                    continue;
                }
                char e = next();
                switch (e) {
                    case '"', '\\', '/' -> sb.append(e);
                    case 'b' -> sb.append('\b');
                    case 'f' -> sb.append('\f');
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case 'u' -> sb.append(readUnicodeEscape());
                    default -> throw new IllegalArgumentException("bad escape");
                }
            }
        }

        private char readUnicodeEscape() {
            int value = 0;
            for (int k = 0; k < 4; k++) {
                int digit = Character.digit(next(), 16);
                if (digit < 0) {
                    throw new IllegalArgumentException("bad unicode escape");
                }
                value = value * 16 + digit;
            }
            return (char) value;
        }

        private void skipWhitespace() {
            while (i < s.length()) {
                char c = s.charAt(i);
                if (c == ' ' || c == '\t' || c == '\n' || c == '\r') {
                    i++;
                } else {
                    return;
                }
            }
        }

        private char peek() {
            if (i >= s.length()) {
                throw new IllegalArgumentException("unexpected end");
            }
            return s.charAt(i);
        }

        private char next() {
            char c = peek();
            i++;
            return c;
        }

        private void expect(char c) {
            if (next() != c) {
                throw new IllegalArgumentException("expected " + c);
            }
        }
    }
}
`````

## `src/main/java/com/senior/payplay/core/Transitions.java`

`````java
package com.senior.payplay.core;

import com.senior.payplay.domain.IllegalTransitionException;
import com.senior.payplay.domain.Payment;
import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;
import com.senior.payplay.observer.PaymentDomainEvent;
import com.senior.payplay.observer.PaymentEventBus;

import java.time.Clock;

/**
 * Applies triggers to payments and tells the observers.
 *
 * <p>Pattern: Observer publisher side. Principle: every state change is announced exactly once with the
 * detail {@code FROM->TO via TRIGGER} (the receipt listener and the audit trail rely on that format).
 * The from/to pair is read under the payment's monitor so a concurrent webhook cannot make the announced
 * pair wrong; the announcement itself happens after the monitor is released (a listener may be slow).
 */
final class Transitions {

    /** What one successful transition did. */
    record Change(PaymentStatus from, PaymentStatus to, PaymentTrigger trigger) {
        String detail() {
            return PaymentDomainEvent.stateChangeDetail(from, to, trigger);
        }
    }

    private final Clock clock;
    private final PaymentEventBus bus;

    Transitions(Clock clock, PaymentEventBus bus) {
        this.clock = clock;
        this.bus = bus;
    }

    void publish(String type, Payment p, String detail) {
        bus.publish(new PaymentDomainEvent(type, p.id(), p.orderId(), detail, clock.instant()));
    }

    /** Applies the trigger (and records the failure code when given) and announces it; throws IllegalTransitionException. */
    Change apply(Payment p, PaymentTrigger trigger, String detail, String failureCode) {
        Change change;
        synchronized (p) {
            PaymentStatus from = p.status();
            PaymentStatus to = p.apply(trigger, clock.instant(), detail);
            if (failureCode != null) {
                p.failureCode(failureCode);
            }
            change = new Change(from, to, trigger);
        }
        announce(p, change);
        return change;
    }

    /**
     * Like {@link #apply} but returns null instead of throwing when the state does not accept the trigger.
     * Used where another actor (a webhook, reconciliation) may legitimately have decided the payment first.
     */
    Change tryApply(Payment p, PaymentTrigger trigger, String detail, String failureCode) {
        try {
            return apply(p, trigger, detail, failureCode);
        } catch (IllegalTransitionException e) {
            return null;
        }
    }

    /** Announces a change that the payment made itself (a refund moves it inside the aggregate). */
    void announce(Payment p, Change change) {
        publish("payment.state_changed", p, change.detail());
    }
}
`````

## `src/main/java/com/senior/payplay/core/ViewMapper.java`

`````java
package com.senior.payplay.core;

import com.senior.payplay.core.view.PaymentEventView;
import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.core.view.RefundView;
import com.senior.payplay.domain.Payment;
import com.senior.payplay.domain.PaymentEvent;
import com.senior.payplay.domain.Refund;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * Maps the domain aggregate to the read models of {@code core.view}. Pattern: Data Transfer Object
 * assembler. A payment is read under its own monitor (the aggregate synchronizes its mutators on the
 * instance) so a view never shows a half-applied transition.
 */
final class ViewMapper {

    private ViewMapper() {
    }

    /** UTC ISO-8601 with seconds and a trailing Z, e.g. 2026-01-05T10:00:00Z. */
    static String timestamp(Instant at) {
        return DateTimeFormatter.ISO_INSTANT.format(at.truncatedTo(ChronoUnit.SECONDS));
    }

    static PaymentView payment(Payment p) {
        synchronized (p) {
            return new PaymentView(p.id(), p.orderId(), p.amount(), p.currency(), p.method().name(),
                    p.instrumentMask(), p.provider(), p.fee(), p.status().name(), p.refundedAmount(),
                    p.failureCode(), timestamp(p.createdAt()), timestamp(p.updatedAt()));
        }
    }

    static PaymentEventView event(PaymentEvent e) {
        return new PaymentEventView(e.seq(), e.from() == null ? null : e.from().name(), e.to().name(),
                e.trigger() == null ? null : e.trigger().name(), e.detail(), timestamp(e.at()));
    }

    static RefundView refund(Payment p, Refund r) {
        synchronized (p) {
            return new RefundView(r.refundId(), p.id(), r.amount(), r.reason(), p.status().name(),
                    p.refundedAmount(), timestamp(r.at()));
        }
    }
}
`````

## `src/main/java/com/senior/payplay/core/WebhookProcessor.java`

`````java
package com.senior.payplay.core;

import com.senior.payplay.core.view.WebhookResult;
import com.senior.payplay.domain.IllegalTransitionException;
import com.senior.payplay.domain.Payment;
import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;
import com.senior.payplay.provider.ProviderRegistry;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Processes the simulated provider callbacks (brief 3.1, "Webhook processing").
 *
 * <p>Principles: authenticate first (constant-time HMAC), validate the shape strictly, make the callback
 * idempotent by event id, and answer 2xx for everything that is authentic but not applicable so that a
 * provider stops retrying; the audit event {@code webhook.ignored} records why nothing happened.
 *
 * <p>Known defect 3: the remembered event ids are an unbounded in-memory set per provider, and a replayed
 * event with a fresh id is not detected at all (no timestamp or replay window).
 */
final class WebhookProcessor {

    private static final String PROPERTY_EVENT_ID = "eventId";
    private static final String PROPERTY_MERCHANT_REF = "merchantRef";
    private static final String PROPERTY_EVENT = "event";

    private final ProviderRegistry providers;
    private final PaymentStore store;
    private final Transitions transitions;
    private final WebhookSigner signer;
    /** provider name -> event ids already processed (the replay defence). */
    private final ConcurrentHashMap<String, Set<String>> seenEventIds = new ConcurrentHashMap<>();

    WebhookProcessor(ProviderRegistry providers, PaymentStore store, Transitions transitions, WebhookSigner signer) {
        this.providers = providers;
        this.store = store;
        this.transitions = transitions;
        this.signer = signer;
    }

    WebhookResult process(String providerName, String signature, byte[] rawBody) {
        if (providerName == null || providers.find(providerName).isEmpty()) {
            throw Errors.unknownProvider();
        }
        byte[] body = rawBody == null ? new byte[0] : rawBody;
        if (signature == null || signature.isEmpty() || !signer.verify(body, signature)) {
            throw Errors.webhookSignatureInvalid();
        }
        Map<String, String> fields = parse(body);
        String eventId = fields.get(PROPERTY_EVENT_ID);
        String merchantRef = fields.get(PROPERTY_MERCHANT_REF);
        String event = fields.get(PROPERTY_EVENT);
        PaymentTrigger trigger = triggerOf(event);
        PaymentStatus target = targetOf(event);
        if (!RequestValidation.matches(RequestValidation.EVENT_ID, eventId)
                || !RequestValidation.matches(RequestValidation.PAYMENT_ID, merchantRef)) {
            throw Errors.invalidWebhook();
        }

        Payment payment = store.find(merchantRef).orElseThrow(Errors::paymentNotFound);

        // Set.add is atomic: of two concurrent deliveries of one event id exactly one proceeds.
        Set<String> seen = seenEventIds.computeIfAbsent(providerName, k -> ConcurrentHashMap.newKeySet());
        if (!seen.add(eventId)) {
            transitions.publish("webhook.duplicate", payment, "eventId=" + eventId);
            return new WebhookResult("duplicate", payment.id(), payment.status().name(), null);
        }
        if (!providerName.equals(payment.provider())) {
            return ignored(payment, eventId, "provider_mismatch");
        }
        if (payment.status() == target) {
            return ignored(payment, eventId, "already_applied");
        }
        String failureCode = switch (trigger) {
            case PROVIDER_DECLINE -> "provider_declined";
            case PROVIDER_FAILURE -> "provider_failed";
            default -> null;
        };
        Transitions.Change change;
        try {
            change = transitions.apply(payment, trigger, "webhook " + eventId, failureCode);
        } catch (IllegalTransitionException e) {
            // Two different events may race; re-read before deciding which kind of "ignored" this is.
            return ignored(payment, eventId, payment.status() == target ? "already_applied" : "illegal_transition");
        }
        transitions.publish("webhook.applied", payment, "eventId=" + eventId + " " + change.detail());
        return new WebhookResult("applied", payment.id(), change.to().name(), null);
    }

    private WebhookResult ignored(Payment payment, String eventId, String reason) {
        transitions.publish("webhook.ignored", payment, "eventId=" + eventId + " reason=" + reason);
        return new WebhookResult("ignored", payment.id(), payment.status().name(), reason);
    }

    /** Strict parse: exactly the three string properties, nothing else. */
    private static Map<String, String> parse(byte[] body) {
        Map<String, String> fields;
        try {
            fields = StrictJson.parseStringObject(body);
        } catch (IllegalArgumentException e) {
            throw Errors.invalidWebhook();
        }
        if (fields.size() != 3 || !fields.containsKey(PROPERTY_EVENT_ID)
                || !fields.containsKey(PROPERTY_MERCHANT_REF) || !fields.containsKey(PROPERTY_EVENT)) {
            throw Errors.invalidWebhook();
        }
        return fields;
    }

    private static PaymentTrigger triggerOf(String event) {
        return switch (event) {
            case "payment.succeeded" -> PaymentTrigger.PROVIDER_SUCCESS;
            case "payment.declined" -> PaymentTrigger.PROVIDER_DECLINE;
            case "payment.failed" -> PaymentTrigger.PROVIDER_FAILURE;
            default -> throw Errors.invalidWebhook();
        };
    }

    private static PaymentStatus targetOf(String event) {
        return switch (event) {
            case "payment.succeeded" -> PaymentStatus.SUCCEEDED;
            case "payment.declined" -> PaymentStatus.DECLINED;
            default -> PaymentStatus.FAILED;
        };
    }

    void clear() {
        seenEventIds.clear();
    }
}
`````

## `src/main/java/com/senior/payplay/core/WebhookSigner.java`

`````java
package com.senior.payplay.core;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * Signs and verifies the simulated provider callbacks: HMAC-SHA256 of the raw body with the shared
 * webhook secret, written as lower-case hex.
 *
 * <p>Principles: never trust a callback you cannot authenticate; compare signatures in constant time
 * ({@link MessageDigest#isEqual}) so that the comparison leaks nothing about how many leading
 * characters matched. Known limitation (defect 3): one shared secret and no timestamp, so replay defence
 * rests on the remembered event ids only.
 */
public final class WebhookSigner {

    private static final String ALGORITHM = "HmacSHA256";

    private final byte[] key;

    public WebhookSigner(String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException("webhook secret must not be blank");
        }
        this.key = secret.getBytes(StandardCharsets.UTF_8);
    }

    /** Lower-case hex HMAC-SHA256 of the body. */
    public String sign(byte[] body) {
        try {
            // A Mac instance is not thread safe: create one per call (cheap).
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(key, ALGORITHM));
            return HexFormat.of().formatHex(mac.doFinal(body == null ? new byte[0] : body));
        } catch (GeneralSecurityException e) {
            // HmacSHA256 is mandatory in every JDK; reaching this is an environment defect.
            throw new IllegalStateException("HmacSHA256 is not available", e);
        }
    }

    /** True when the signature equals the HMAC of the body; false for null, wrong length or tampering. */
    public boolean verify(byte[] body, String signatureHex) {
        if (signatureHex == null) {
            return false;
        }
        byte[] expected = sign(body).getBytes(StandardCharsets.US_ASCII);
        byte[] given = signatureHex.getBytes(StandardCharsets.US_ASCII);
        return MessageDigest.isEqual(expected, given);
    }
}
`````

## `src/main/java/com/senior/payplay/core/method/CardHandler.java`

`````java
package com.senior.payplay.core.method;

import com.senior.payplay.domain.PaymentMethod;

import java.util.regex.Pattern;

/**
 * Card tokens: {@code tok_card_(ok|decline|slow|timeout|late|error)_NNN} (fictional test tokens, never a
 * real card number; a 16-digit PAN-like value is rejected and never echoed). Pattern: Strategy.
 */
public final class CardHandler extends RegexMethodHandler {

    static final Pattern GRAMMAR = Pattern.compile("^tok_card_(ok|decline|slow|timeout|late|error)_[0-9]{3}$");

    public CardHandler() {
        super(PaymentMethod.CARD, GRAMMAR);
    }

    @Override
    public String mask(String instrument) {
        matcherOf(instrument);
        return lastThree(instrument);
    }
}
`````

## `src/main/java/com/senior/payplay/core/method/MethodHandler.java`

`````java
package com.senior.payplay.core.method;

import com.senior.payplay.domain.PayPlayException;
import com.senior.payplay.domain.PaymentMethod;

/**
 * What the gateway itself knows about one payment method: which instruments are well formed and how an
 * instrument is shown after payment.
 *
 * <p>Pattern: Strategy (one handler per method, chosen through {@link MethodHandlers}); principles:
 * Open/Closed (a new method adds a handler, the orchestration does not change) and Information Expert
 * (the handler owns the grammar of its instrument).
 */
public interface MethodHandler {

    PaymentMethod method();

    /** @throws PayPlayException 400 {@code invalid_instrument}; the message never contains the instrument */
    void validate(String instrument);

    /** Masked form safe to store and return; only call it for an instrument that passed {@link #validate}. */
    String mask(String instrument);
}
`````

## `src/main/java/com/senior/payplay/core/method/MethodHandlers.java`

`````java
package com.senior.payplay.core.method;

import com.senior.payplay.domain.PaymentMethod;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Lookup of the handler of a payment method.
 *
 * <p>Pattern: Strategy registry. A new method is one handler class plus one line here; the
 * orchestration in {@code PaymentService} never switches on the method.
 */
public final class MethodHandlers {

    private final Map<PaymentMethod, MethodHandler> handlers = new EnumMap<>(PaymentMethod.class);

    public MethodHandlers() {
        register(new CardHandler());
        register(new UpiHandler());
        register(new WalletHandler());
    }

    private void register(MethodHandler h) {
        handlers.put(h.method(), h);
    }

    public MethodHandler of(PaymentMethod m) {
        Objects.requireNonNull(m, "method");
        MethodHandler h = handlers.get(m);
        if (h == null) {
            throw new IllegalArgumentException("no handler for " + m);
        }
        return h;
    }
}
`````

## `src/main/java/com/senior/payplay/core/method/RegexMethodHandler.java`

`````java
package com.senior.payplay.core.method;

import com.senior.payplay.core.Errors;
import com.senior.payplay.domain.PaymentMethod;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Shared part of the three handlers: a method plus a whole-string grammar. Pattern: Template Method in
 * miniature (validation is fixed, masking is the hook).
 */
abstract class RegexMethodHandler implements MethodHandler {

    private final PaymentMethod method;
    private final Pattern grammar;

    RegexMethodHandler(PaymentMethod method, Pattern grammar) {
        this.method = method;
        this.grammar = grammar;
    }

    @Override
    public final PaymentMethod method() {
        return method;
    }

    @Override
    public final void validate(String instrument) {
        if (instrument == null || !grammar.matcher(instrument).matches()) {
            throw Errors.invalidInstrument();
        }
    }

    /** Matcher of an instrument that is known to be valid (so find-free {@code matches()} succeeds). */
    final Matcher matcherOf(String instrument) {
        Matcher m = grammar.matcher(instrument);
        if (!m.matches()) {
            throw Errors.invalidInstrument();
        }
        return m;
    }

    /** "***" plus the last three characters. */
    static String lastThree(String instrument) {
        return "***" + instrument.substring(instrument.length() - 3);
    }
}
`````

## `src/main/java/com/senior/payplay/core/method/UpiHandler.java`

`````java
package com.senior.payplay.core.method;

import com.senior.payplay.domain.PaymentMethod;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * UPI addresses: {@code (ok|slow|fail|never)NNN@payplay} (fictional). The mask keeps the three digits
 * and the handle: {@code ***001@payplay}. Pattern: Strategy.
 */
public final class UpiHandler extends RegexMethodHandler {

    static final Pattern GRAMMAR = Pattern.compile("^(ok|slow|fail|never)([0-9]{3})@payplay$");

    public UpiHandler() {
        super(PaymentMethod.UPI, GRAMMAR);
    }

    @Override
    public String mask(String instrument) {
        Matcher m = matcherOf(instrument);
        return "***" + m.group(2) + "@payplay";
    }
}
`````

## `src/main/java/com/senior/payplay/core/method/WalletHandler.java`

`````java
package com.senior.payplay.core.method;

import com.senior.payplay.domain.PaymentMethod;

import java.util.regex.Pattern;

/** Wallet ids: {@code wal_(ok|low|timeout|late|error)_NNN} (fictional). Pattern: Strategy. */
public final class WalletHandler extends RegexMethodHandler {

    static final Pattern GRAMMAR = Pattern.compile("^wal_(ok|low|timeout|late|error)_[0-9]{3}$");

    public WalletHandler() {
        super(PaymentMethod.WALLET, GRAMMAR);
    }

    @Override
    public String mask(String instrument) {
        matcherOf(instrument);
        return lastThree(instrument);
    }
}
`````

## `src/main/java/com/senior/payplay/core/view/PayResult.java`

`````java
package com.senior.payplay.core.view;

/**
 * Answer of a payment request: the payment, whether this call created it, and whether it is the replay
 * of an earlier request with the same idempotency key. Pattern: Data Transfer Object.
 */
public record PayResult(PaymentView payment, boolean created, boolean replayed) {
}
`````

## `src/main/java/com/senior/payplay/core/view/PaymentEventView.java`

`````java
package com.senior.payplay.core.view;

/** One entry of a payment's state history (the audit of the State pattern). */
public record PaymentEventView(int seq, String from, String to, String trigger, String detail, String at) {
}
`````

## `src/main/java/com/senior/payplay/core/view/PaymentView.java`

`````java
package com.senior.payplay.core.view;

/**
 * Read model of a payment as the API shows it (strings for enums and timestamps, so the web layer
 * serializes the record as it is). Pattern: Data Transfer Object; the domain aggregate never leaves
 * the core.
 */
public record PaymentView(String paymentId, String orderId, long amount, String currency, String method,
                          String instrumentMask, String provider, long fee, String status, long refundedAmount,
                          String failureCode, String createdAt, String updatedAt) {
}
`````

## `src/main/java/com/senior/payplay/core/view/ProviderView.java`

`````java
package com.senior.payplay.core.view;

import java.util.List;

/** An enabled provider as the API lists it: the registry made visible. */
public record ProviderView(String name, List<String> methods, boolean asynchronous, String fee) {
}
`````

## `src/main/java/com/senior/payplay/core/view/ReconcileItem.java`

`````java
package com.senior.payplay.core.view;

/** One payment that reconciliation resolved: its status before and after and why. */
public record ReconcileItem(String paymentId, String provider, String before, String after, String reason) {
}
`````

## `src/main/java/com/senior/payplay/core/view/ReconcileReport.java`

`````java
package com.senior.payplay.core.view;

import java.util.List;

/**
 * Result of one reconciliation run: how many payments were examined and resolved, how many are still
 * unknown, and the ledger mismatches (gateway and vendor disagree on whether money moved; empty means
 * the ledgers agree).
 */
public record ReconcileReport(int examined, int resolved, int stillUnknown, List<ReconcileItem> items,
                              List<String> ledgerMismatches) {
}
`````

## `src/main/java/com/senior/payplay/core/view/RefundResult.java`

`````java
package com.senior.payplay.core.view;

/** Answer of a refund request: the refund and whether it is the replay of an earlier request. */
public record RefundResult(RefundView refund, boolean replayed) {
}
`````

## `src/main/java/com/senior/payplay/core/view/RefundView.java`

`````java
package com.senior.payplay.core.view;

/** Read model of one refund and the payment's state after it. Pattern: Data Transfer Object. */
public record RefundView(String refundId, String paymentId, long amount, String reason, String paymentStatus,
                         long refundedAmount, String createdAt) {
}
`````

## `src/main/java/com/senior/payplay/core/view/WebhookResult.java`

`````java
package com.senior.payplay.core.view;

/**
 * Answer of a webhook: {@code applied}, {@code duplicate} or {@code ignored} (with a reason). A provider
 * must get 2xx for all three so that it stops retrying.
 */
public record WebhookResult(String result, String paymentId, String paymentStatus, String reason) {
}
`````

## `src/main/java/com/senior/payplay/domain/IllegalTransitionException.java`

`````java
package com.senior.payplay.domain;

/**
 * A payment status does not accept a trigger (409 {@code illegal_transition}). Thrown by the State
 * classes; the webhook path turns it into an "ignored" answer so that a provider keeps getting 2xx.
 */
public class IllegalTransitionException extends PayPlayException {

    private static final long serialVersionUID = 1L;

    /** The single place of this error code and its message text. */
    public static final String CODE = "illegal_transition";

    private final PaymentStatus from;
    private final PaymentTrigger trigger;

    public IllegalTransitionException(PaymentStatus from, PaymentTrigger t) {
        super(409, CODE, "Trigger " + t + " is not allowed while the payment is " + from);
        this.from = from;
        this.trigger = t;
    }

    public PaymentStatus from() {
        return from;
    }

    public PaymentTrigger trigger() {
        return trigger;
    }
}
`````

## `src/main/java/com/senior/payplay/domain/Order.java`

`````java
package com.senior.payplay.domain;

/**
 * An order of the fictional shop: id, total in minor units (1 INR = 100) and currency. Immutable value.
 */
public record Order(String orderId, long amount, String currency) {
}
`````

## `src/main/java/com/senior/payplay/domain/OrderCatalog.java`

`````java
package com.senior.payplay.domain;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The fixed fixture of orders: O1 INR 999.00, O2 INR 2500.00, O3 INR 49.50 (amounts in minor units).
 * Immutable after construction, therefore safe to share between threads without locking.
 *
 * <p>Principle: Information Expert. The catalog is the only class that knows which orders exist.
 */
public final class OrderCatalog {

    private final List<Order> orders = List.of(
            new Order("O1", 99_900L, "INR"),
            new Order("O2", 250_000L, "INR"),
            new Order("O3", 4_950L, "INR"));

    private final Map<String, Order> byId = Map.of(
            "O1", orders.get(0),
            "O2", orders.get(1),
            "O3", orders.get(2));

    public OrderCatalog() {
        // fixture only: nothing to configure
    }

    /** The order with this exact id, empty for null or unknown ids. */
    public Optional<Order> find(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(byId.get(id));
    }

    /** All orders in ascending id order; the list is unmodifiable. */
    public List<Order> all() {
        return orders;
    }
}
`````

## `src/main/java/com/senior/payplay/domain/PayPlayException.java`

`````java
package com.senior.payplay.domain;

/**
 * The one business exception of the gateway: an HTTP status, a stable machine-readable code (the
 * {@code error} field of the error body) and a message that is safe to show (never an instrument, a
 * secret, a class name or a stack trace).
 *
 * <p>Principle: protected variations. The web layer translates this single type; domain code never
 * knows about HTTP beyond carrying the status number.
 */
public class PayPlayException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int httpStatus;
    private final String code;

    public PayPlayException(int httpStatus, String code, String message) {
        super(message);
        this.httpStatus = httpStatus;
        this.code = code;
    }

    public int httpStatus() {
        return httpStatus;
    }

    public String code() {
        return code;
    }
}
`````

## `src/main/java/com/senior/payplay/domain/Payment.java`

`````java
package com.senior.payplay.domain;

import com.senior.payplay.domain.state.PaymentState;
import com.senior.payplay.domain.state.PaymentStates;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * The payment aggregate: identity, immutable facts of the request, and the mutable lifecycle (status via
 * the State pattern, event history, refunds). Principles: Information Expert (the payment knows how much
 * is refundable), High Cohesion, and a single consistency boundary: every mutator and every multi-field
 * reader is {@code synchronized} on the instance, so a reader never sees a status without its event.
 *
 * <p>Locking rules: nothing in here calls a provider, a listener or any other foreign code while the
 * monitor is held, so holding it can never deadlock with the orchestration. {@link #awaitSettled(long)}
 * uses plain wait/notify on the same monitor: {@link #apply} calls {@code notifyAll()} on every change.
 */
public final class Payment {

    /** Error text of the refund rules; each code carries exactly one message, defined here. */
    static final String MSG_REFUND_STATE = "Only a succeeded or partially refunded payment can be refunded";
    static final String MSG_REFUND_EXCEEDS = "Refund amount exceeds the refundable amount of the payment";
    static final String MSG_REFUND_AMOUNT = "Refund amount must be at least 1";

    private final String id;
    private final String idempotencyKey;
    private final String fingerprint;
    private final String orderId;
    private final long amount;
    private final String currency;
    private final PaymentMethod method;
    private final String instrumentMask;
    private final long fee;
    private final Instant createdAt;

    // Guarded by "this":
    private PaymentState state = PaymentStates.initial();
    private String provider;
    private String failureCode;
    private long refundedAmount;
    private Instant updatedAt;
    private final List<PaymentEvent> events = new ArrayList<>();
    private final List<Refund> refunds = new ArrayList<>();

    public Payment(String id, String idempotencyKey, String fingerprint, Order order, PaymentMethod method,
                   String instrumentMask, long fee, Instant now) {
        this.id = id;
        this.idempotencyKey = idempotencyKey;
        this.fingerprint = fingerprint;
        this.orderId = order.orderId();
        this.amount = order.amount();
        this.currency = order.currency();
        this.method = method;
        this.instrumentMask = instrumentMask;
        this.fee = fee;
        this.createdAt = now;
        this.updatedAt = now;
    }

    // ---- immutable facts: no locking needed ----

    public String id() {
        return id;
    }

    public String idempotencyKey() {
        return idempotencyKey;
    }

    public String fingerprint() {
        return fingerprint;
    }

    public String orderId() {
        return orderId;
    }

    public long amount() {
        return amount;
    }

    public String currency() {
        return currency;
    }

    public PaymentMethod method() {
        return method;
    }

    public String instrumentMask() {
        return instrumentMask;
    }

    public long fee() {
        return fee;
    }

    public Instant createdAt() {
        return createdAt;
    }

    // ---- mutable state ----

    /** The provider the payment was routed to; null until routed. */
    public synchronized String provider() {
        return provider;
    }

    public synchronized void assignProvider(String name) {
        this.provider = name;
    }

    public synchronized String failureCode() {
        return failureCode;
    }

    public synchronized void failureCode(String code) {
        this.failureCode = code;
    }

    public synchronized PaymentStatus status() {
        return state.status();
    }

    public synchronized Instant updatedAt() {
        return updatedAt;
    }

    /**
     * Applies a trigger: the current State object decides whether it is accepted and which state follows
     * (State pattern). On success a {@link PaymentEvent} with the next sequence number (from 1) is
     * appended and every thread in {@link #awaitSettled(long)} is woken.
     *
     * @return the new status
     * @throws IllegalTransitionException when the current status does not accept the trigger; nothing
     *                                    is changed in that case
     */
    public synchronized PaymentStatus apply(PaymentTrigger t, Instant now, String detail) {
        PaymentState next = state.next(t); // throws before any mutation
        PaymentStatus from = state.status();
        state = next;
        updatedAt = now;
        events.add(new PaymentEvent(events.size() + 1, from, next.status(), t, detail, now));
        notifyAll();
        return next.status();
    }

    /** Total of the recorded refunds. */
    public synchronized long refundedAmount() {
        return refundedAmount;
    }

    /** Amount - refunded while SUCCEEDED or PARTIALLY_REFUNDED, otherwise 0. */
    public synchronized long refundable() {
        PaymentStatus s = state.status();
        if (s == PaymentStatus.SUCCEEDED || s == PaymentStatus.PARTIALLY_REFUNDED) {
            return amount - refundedAmount;
        }
        return 0L;
    }

    /**
     * Records a refund that the provider already approved. Checks, in this order: amount at least 1
     * (400 {@code invalid_refund_amount}), status SUCCEEDED or PARTIALLY_REFUNDED (409
     * {@code invalid_refund_state}), amount not above {@link #refundable()} (422
     * {@code refund_exceeds_captured}). Applies REFUND_FULL when the total reaches the captured amount,
     * otherwise REFUND_PARTIAL. Check and update happen under one monitor, so two concurrent refunds can
     * never exceed the captured amount together.
     */
    public synchronized Refund addRefund(String refundId, String key, long refundAmount, String reason, Instant now) {
        if (refundAmount < 1) {
            throw new PayPlayException(400, "invalid_refund_amount", MSG_REFUND_AMOUNT);
        }
        PaymentStatus s = state.status();
        if (s != PaymentStatus.SUCCEEDED && s != PaymentStatus.PARTIALLY_REFUNDED) {
            throw new PayPlayException(409, "invalid_refund_state", MSG_REFUND_STATE);
        }
        if (refundAmount > amount - refundedAmount) {
            throw new PayPlayException(422, "refund_exceeds_captured", MSG_REFUND_EXCEEDS);
        }
        long total = refundedAmount + refundAmount;
        PaymentTrigger trigger = total == amount ? PaymentTrigger.REFUND_FULL : PaymentTrigger.REFUND_PARTIAL;
        apply(trigger, now, "refund " + refundId);
        refundedAmount = total;
        Refund refund = new Refund(refundId, key, refundAmount, reason, now);
        refunds.add(refund);
        return refund;
    }

    /** Snapshot of the history, ascending by sequence number. */
    public synchronized List<PaymentEvent> events() {
        return List.copyOf(events);
    }

    /** Snapshot of the refunds in the order they were recorded. */
    public synchronized List<Refund> refunds() {
        return List.copyOf(refunds);
    }

    /**
     * Waits until the status is settled (see {@link PaymentStatus#settled()}) or the time is over.
     * Uses wait/notify on this instance in a guarded loop (spurious wake-ups are harmless); the monitor
     * is released while waiting, so {@link #apply} can proceed.
     *
     * @return true when the payment is settled, false on timeout
     * @throws InterruptedException when the waiting thread is interrupted
     */
    public synchronized boolean awaitSettled(long timeoutMs) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(Math.max(0L, timeoutMs));
        while (!state.status().settled()) {
            long remainingNanos = deadline - System.nanoTime();
            if (remainingNanos <= 0) {
                return false;
            }
            // wait(0) would mean "forever": round up to at least one millisecond.
            long waitMs = Math.max(1L, TimeUnit.NANOSECONDS.toMillis(remainingNanos));
            wait(waitMs);
        }
        return true;
    }
}
`````

## `src/main/java/com/senior/payplay/domain/PaymentEvent.java`

`````java
package com.senior.payplay.domain;

import java.time.Instant;

/**
 * One entry of a payment's history: sequence number (from 1), the status before and after, the trigger,
 * a free-text detail and the time. Immutable value, appended by {@link Payment#apply}.
 */
public record PaymentEvent(int seq, PaymentStatus from, PaymentStatus to, PaymentTrigger trigger,
                           String detail, Instant at) {
}
`````

## `src/main/java/com/senior/payplay/domain/PaymentMethod.java`

`````java
package com.senior.payplay.domain;

import java.util.Optional;

/**
 * How the shopper pays. The set is closed on purpose: every method has exactly one handler in the core
 * (Strategy, see {@code core.method}) and at least one provider that supports it.
 *
 * <p>Principle: parse, do not guess. {@link #parse(String)} accepts only the exact upper-case name, so a
 * request body with {@code "card"} or {@code " CARD"} is an input error, not a silently normalised value.
 */
public enum PaymentMethod {
    CARD, UPI, WALLET;

    /** Exact upper-case name only; null, blank, lower-case and padded values give an empty result. */
    public static Optional<PaymentMethod> parse(String s) {
        if (s == null) {
            return Optional.empty();
        }
        for (PaymentMethod m : values()) {
            if (m.name().equals(s)) {
                return Optional.of(m);
            }
        }
        return Optional.empty();
    }
}
`````

## `src/main/java/com/senior/payplay/domain/PaymentRequest.java`

`````java
package com.senior.payplay.domain;

/**
 * Immutable payment request with a validating Builder (the Builder pattern earns its place here because
 * six loosely typed fields would otherwise be passed positionally). {@code build()} checks the fields
 * that need no outside knowledge: required values are non-null and the amount is within 1..10000000
 * minor units. Everything that needs the order catalog or the providers is checked by the core.
 *
 * <p>Failure is a {@link PayPlayException} 400 {@code invalid_request}; messages name the field, never
 * its value (an instrument must not leak into an error text).
 */
public record PaymentRequest(String orderId, long amount, String currency, PaymentMethod method,
                             String instrument, String providerHint) {

    /** Smallest valid amount in minor units. */
    public static final long MIN_AMOUNT = 1L;
    /** Largest valid amount in minor units (INR 100000.00). */
    public static final long MAX_AMOUNT = 10_000_000L;

    public static Builder builder() {
        return new Builder();
    }

    /** Mutable collector, not thread safe; one builder per request. */
    public static final class Builder {
        private String orderId;
        private long amount;
        private String currency;
        private PaymentMethod method;
        private String instrument;
        private String providerHint;

        private Builder() {
        }

        public Builder orderId(String orderId) {
            this.orderId = orderId;
            return this;
        }

        public Builder amount(long amount) {
            this.amount = amount;
            return this;
        }

        public Builder currency(String currency) {
            this.currency = currency;
            return this;
        }

        public Builder method(PaymentMethod method) {
            this.method = method;
            return this;
        }

        public Builder instrument(String instrument) {
            this.instrument = instrument;
            return this;
        }

        /** Optional: the provider the caller wants; null means "let the routing decide". */
        public Builder providerHint(String providerHint) {
            this.providerHint = providerHint;
            return this;
        }

        public PaymentRequest build() {
            require(orderId != null, "orderId is required");
            require(currency != null, "currency is required");
            require(method != null, "method is required");
            require(instrument != null, "instrument is required");
            require(amount >= MIN_AMOUNT && amount <= MAX_AMOUNT,
                    "amount must be between " + MIN_AMOUNT + " and " + MAX_AMOUNT);
            return new PaymentRequest(orderId, amount, currency, method, instrument, providerHint);
        }

        private static void require(boolean ok, String message) {
            if (!ok) {
                throw new PayPlayException(400, "invalid_request", message);
            }
        }
    }
}
`````

## `src/main/java/com/senior/payplay/domain/PaymentStatus.java`

`````java
package com.senior.payplay.domain;

/**
 * Lifecycle status of a payment. The legal moves between statuses are NOT here: they live in the State
 * pattern ({@code domain.state}), one class per status. This enum only names the statuses and answers two
 * questions that do not depend on the trigger.
 */
public enum PaymentStatus {
    CREATED, PENDING, SUCCEEDED, DECLINED, FAILED, UNKNOWN, PARTIALLY_REFUNDED, REFUNDED;

    /** No trigger is accepted any more: DECLINED, FAILED, REFUNDED. */
    public boolean terminal() {
        return this == DECLINED || this == FAILED || this == REFUNDED;
    }

    /**
     * The outcome of the charge is known: everything except CREATED, PENDING and UNKNOWN. UNKNOWN is
     * deliberately NOT settled: money may or may not have moved, only reconciliation can tell.
     */
    public boolean settled() {
        return this != CREATED && this != PENDING && this != UNKNOWN;
    }
}
`````

## `src/main/java/com/senior/payplay/domain/PaymentTrigger.java`

`````java
package com.senior.payplay.domain;

/**
 * Something that happened to a payment and may change its status. Triggers are facts (the provider
 * answered, the reconciliation learned the truth, a refund was recorded), not commands: the State
 * pattern decides whether the current status accepts the fact.
 */
public enum PaymentTrigger {
    /** The payment was handed to a provider. */
    SENT,
    /** The provider approved the charge (synchronously or by webhook). */
    PROVIDER_SUCCESS,
    /** The provider definitively declined. */
    PROVIDER_DECLINE,
    /** The provider certainly did nothing, or no provider could be tried. */
    PROVIDER_FAILURE,
    /** The provider did not answer in time: the outcome is unknown. */
    PROVIDER_TIMEOUT,
    /** Reconciliation found an approved charge at the provider. */
    RECONCILED_SUCCESS,
    /** Reconciliation found a declined charge at the provider. */
    RECONCILED_DECLINE,
    /** Reconciliation found no charge at the provider. */
    RECONCILED_FAILURE,
    /** A refund smaller than the remaining refundable amount was recorded. */
    REFUND_PARTIAL,
    /** A refund that exhausts the captured amount was recorded. */
    REFUND_FULL
}
`````

## `src/main/java/com/senior/payplay/domain/Refund.java`

`````java
package com.senior.payplay.domain;

import java.time.Instant;

/**
 * A recorded refund (money already returned at the provider). Immutable value.
 */
public record Refund(String refundId, String idempotencyKey, long amount, String reason, Instant at) {
}
`````

## `src/main/java/com/senior/payplay/domain/state/AbstractPaymentState.java`

`````java
package com.senior.payplay.domain.state;

import com.senior.payplay.domain.IllegalTransitionException;
import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;

/**
 * Shared plumbing of the eight state classes: they only declare their own transition table in
 * {@link #targetOf(PaymentTrigger)}; acceptance and the exception are derived once, here, so a state can
 * never accept a trigger without a target (or the reverse).
 */
abstract class AbstractPaymentState implements PaymentState {

    private final PaymentStatus status;

    AbstractPaymentState(PaymentStatus status) {
        this.status = status;
    }

    /** The target status for the trigger, or null when this state does not accept it. */
    abstract PaymentStatus targetOf(PaymentTrigger t);

    @Override
    public final PaymentStatus status() {
        return status;
    }

    @Override
    public final boolean accepts(PaymentTrigger t) {
        return t != null && targetOf(t) != null;
    }

    @Override
    public final PaymentState next(PaymentTrigger t) {
        PaymentStatus target = t == null ? null : targetOf(t);
        if (target == null) {
            throw new IllegalTransitionException(status, t);
        }
        return PaymentStates.of(target);
    }

    @Override
    public final String toString() {
        return "PaymentState[" + status + "]";
    }
}
`````

## `src/main/java/com/senior/payplay/domain/state/CreatedState.java`

`````java
package com.senior.payplay.domain.state;

import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;

/**
 * CREATED: the payment exists, no provider was called yet. Accepts SENT (to PENDING) and
 * PROVIDER_FAILURE (to FAILED, when no provider could be tried).
 */
public final class CreatedState extends AbstractPaymentState {

    static final CreatedState INSTANCE = new CreatedState();

    private CreatedState() {
        super(PaymentStatus.CREATED);
    }

    @Override
    PaymentStatus targetOf(PaymentTrigger t) {
        return switch (t) {
            case SENT -> PaymentStatus.PENDING;
            case PROVIDER_FAILURE -> PaymentStatus.FAILED;
            default -> null;
        };
    }
}
`````

## `src/main/java/com/senior/payplay/domain/state/DeclinedState.java`

`````java
package com.senior.payplay.domain.state;

import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;

/** DECLINED: the provider definitively said no. Terminal: every trigger is an illegal transition. */
public final class DeclinedState extends AbstractPaymentState {

    static final DeclinedState INSTANCE = new DeclinedState();

    private DeclinedState() {
        super(PaymentStatus.DECLINED);
    }

    @Override
    PaymentStatus targetOf(PaymentTrigger t) {
        return null;
    }
}
`````

## `src/main/java/com/senior/payplay/domain/state/FailedState.java`

`````java
package com.senior.payplay.domain.state;

import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;

/** FAILED: nothing was charged (no provider reachable, or reconciliation found no charge). Terminal. */
public final class FailedState extends AbstractPaymentState {

    static final FailedState INSTANCE = new FailedState();

    private FailedState() {
        super(PaymentStatus.FAILED);
    }

    @Override
    PaymentStatus targetOf(PaymentTrigger t) {
        return null;
    }
}
`````

## `src/main/java/com/senior/payplay/domain/state/PartiallyRefundedState.java`

`````java
package com.senior.payplay.domain.state;

import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;

/**
 * PARTIALLY_REFUNDED: part of the captured amount was returned. Further partial refunds keep the state,
 * the refund that exhausts the amount moves to REFUNDED. The amount arithmetic lives in
 * {@code Payment.addRefund}; this class only owns the status graph.
 */
public final class PartiallyRefundedState extends AbstractPaymentState {

    static final PartiallyRefundedState INSTANCE = new PartiallyRefundedState();

    private PartiallyRefundedState() {
        super(PaymentStatus.PARTIALLY_REFUNDED);
    }

    @Override
    PaymentStatus targetOf(PaymentTrigger t) {
        return switch (t) {
            case REFUND_PARTIAL -> PaymentStatus.PARTIALLY_REFUNDED;
            case REFUND_FULL -> PaymentStatus.REFUNDED;
            default -> null;
        };
    }
}
`````

## `src/main/java/com/senior/payplay/domain/state/PaymentState.java`

`````java
package com.senior.payplay.domain.state;

import com.senior.payplay.domain.IllegalTransitionException;
import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;

/**
 * State pattern: one implementation per {@link PaymentStatus}. Each state knows which triggers it
 * accepts and which state follows; a payment holds the current state and delegates to it, so there is no
 * central switch over statuses (polymorphism instead of conditionals, Open/Closed for new statuses).
 *
 * <p>Implementations are stateless singletons, hence safe to share between all payments and threads.
 */
public interface PaymentState {

    /** The status this state represents. */
    PaymentStatus status();

    /** True when {@link #next(PaymentTrigger)} would succeed. */
    boolean accepts(PaymentTrigger t);

    /**
     * The state that follows after the trigger.
     *
     * @throws IllegalTransitionException (409 {@code illegal_transition}) when this state does not accept it
     */
    PaymentState next(PaymentTrigger t);
}
`````

## `src/main/java/com/senior/payplay/domain/state/PaymentStates.java`

`````java
package com.senior.payplay.domain.state;

import com.senior.payplay.domain.PaymentStatus;

import java.util.Objects;

/**
 * Lookup of the state singletons (Flyweight-like registry): the eight states hold no per-payment data,
 * so one instance each is shared by every payment.
 */
public final class PaymentStates {

    private PaymentStates() {
    }

    /** The state every new payment starts in (CREATED). */
    public static PaymentState initial() {
        return CreatedState.INSTANCE;
    }

    /** The singleton state for a status. A switch without default: a new enum constant fails to compile. */
    public static PaymentState of(PaymentStatus s) {
        Objects.requireNonNull(s, "status");
        return switch (s) {
            case CREATED -> CreatedState.INSTANCE;
            case PENDING -> PendingState.INSTANCE;
            case SUCCEEDED -> SucceededState.INSTANCE;
            case DECLINED -> DeclinedState.INSTANCE;
            case FAILED -> FailedState.INSTANCE;
            case UNKNOWN -> UnknownState.INSTANCE;
            case PARTIALLY_REFUNDED -> PartiallyRefundedState.INSTANCE;
            case REFUNDED -> RefundedState.INSTANCE;
        };
    }
}
`````

## `src/main/java/com/senior/payplay/domain/state/PendingState.java`

`````java
package com.senior.payplay.domain.state;

import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;

/**
 * PENDING: handed to a provider, the answer is not known yet (asynchronous confirmation, or the call is
 * still running). Every provider answer and every reconciliation result is accepted, including the
 * timeout that moves the payment to the explicit UNKNOWN state.
 */
public final class PendingState extends AbstractPaymentState {

    static final PendingState INSTANCE = new PendingState();

    private PendingState() {
        super(PaymentStatus.PENDING);
    }

    @Override
    PaymentStatus targetOf(PaymentTrigger t) {
        return switch (t) {
            case PROVIDER_SUCCESS, RECONCILED_SUCCESS -> PaymentStatus.SUCCEEDED;
            case PROVIDER_DECLINE, RECONCILED_DECLINE -> PaymentStatus.DECLINED;
            case PROVIDER_FAILURE, RECONCILED_FAILURE -> PaymentStatus.FAILED;
            case PROVIDER_TIMEOUT -> PaymentStatus.UNKNOWN;
            default -> null;
        };
    }
}
`````

## `src/main/java/com/senior/payplay/domain/state/RefundedState.java`

`````java
package com.senior.payplay.domain.state;

import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;

/** REFUNDED: the whole captured amount was returned. Terminal: a further refund is an illegal transition. */
public final class RefundedState extends AbstractPaymentState {

    static final RefundedState INSTANCE = new RefundedState();

    private RefundedState() {
        super(PaymentStatus.REFUNDED);
    }

    @Override
    PaymentStatus targetOf(PaymentTrigger t) {
        return null;
    }
}
`````

## `src/main/java/com/senior/payplay/domain/state/SucceededState.java`

`````java
package com.senior.payplay.domain.state;

import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;

/**
 * SUCCEEDED: money moved. Only refunds are accepted; a late provider answer (for example a duplicate
 * failure webhook) is an illegal transition and must not rewrite history.
 */
public final class SucceededState extends AbstractPaymentState {

    static final SucceededState INSTANCE = new SucceededState();

    private SucceededState() {
        super(PaymentStatus.SUCCEEDED);
    }

    @Override
    PaymentStatus targetOf(PaymentTrigger t) {
        return switch (t) {
            case REFUND_PARTIAL -> PaymentStatus.PARTIALLY_REFUNDED;
            case REFUND_FULL -> PaymentStatus.REFUNDED;
            default -> null;
        };
    }
}
`````

## `src/main/java/com/senior/payplay/domain/state/UnknownState.java`

`````java
package com.senior.payplay.domain.state;

import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;

/**
 * UNKNOWN: the provider did not answer in time, money may or may not have moved. Never retried or failed
 * over blindly; it waits for a late provider answer or for reconciliation. A second timeout is not
 * accepted (the state already says "we do not know").
 */
public final class UnknownState extends AbstractPaymentState {

    static final UnknownState INSTANCE = new UnknownState();

    private UnknownState() {
        super(PaymentStatus.UNKNOWN);
    }

    @Override
    PaymentStatus targetOf(PaymentTrigger t) {
        return switch (t) {
            case PROVIDER_SUCCESS, RECONCILED_SUCCESS -> PaymentStatus.SUCCEEDED;
            case PROVIDER_DECLINE, RECONCILED_DECLINE -> PaymentStatus.DECLINED;
            case PROVIDER_FAILURE, RECONCILED_FAILURE -> PaymentStatus.FAILED;
            default -> null;
        };
    }
}
`````

## `src/main/java/com/senior/payplay/idempotency/IdempotencyRegistry.java`

`````java
package com.senior.payplay.idempotency;

import com.senior.payplay.domain.PayPlayException;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Idempotency registry (GRASP Pure Fabrication: a class that exists for a technical need, not for a
 * business concept). A client key plus a scope ("pay" or "refund") is claimed atomically: exactly one
 * caller gets a {@code fresh} claim and creates the resource; every duplicate gets the same future and
 * waits for the resource id, so ten concurrent identical requests produce one payment and nine replays.
 *
 * <p>Failure handling: errors are never stored. When the creator fails before a resource exists it calls
 * {@link #abandon}, which removes the entry (the client may retry with the same key) and releases the
 * waiting duplicates with 409 {@code idempotency_abandoned}. The creator must complete or abandon the
 * claim in a {@code finally}, otherwise duplicates wait until their timeout (503).
 *
 * <p>Known limitation (defect 7): no expiry and no size bound.
 */
public final class IdempotencyRegistry {

    /** Texts of the two errors this class raises; each code has exactly one message. */
    public static final String MSG_IN_PROGRESS = "The original request with this idempotency key is still in progress";
    public static final String MSG_ABANDONED = "The original request with this idempotency key failed before a result existed";

    private record Key(String scope, String key) {
    }

    /** One claimed key. The monitor of the entry makes "complete or abandon, exactly once" atomic. */
    private static final class Entry {
        final String fingerprint;
        final CompletableFuture<String> future = new CompletableFuture<>();

        Entry(String fingerprint) {
            this.fingerprint = fingerprint;
        }
    }

    private final ConcurrentHashMap<Key, Entry> entries = new ConcurrentHashMap<>();

    public IdempotencyRegistry() {
        // empty registry
    }

    /**
     * Atomic claim. The first caller for (scope, key) is fresh; later callers are duplicates and carry
     * whether their fingerprint equals the first one's.
     */
    public Claim claim(String scope, String key, String fingerprint) {
        Entry mine = new Entry(fingerprint);
        Entry existing = entries.putIfAbsent(new Key(scope, key), mine);
        if (existing == null) {
            return new Claim(true, true, mine.future);
        }
        return new Claim(false, existing.fingerprint.equals(fingerprint), existing.future);
    }

    /** Publishes the resource id to all waiting duplicates. No effect when absent or already finished. */
    public void complete(String scope, String key, String resourceId) {
        Entry e = entries.get(new Key(scope, key));
        if (e == null) {
            return;
        }
        synchronized (e) {
            e.future.complete(resourceId);
        }
    }

    /**
     * The creation failed before a resource existed: the entry is removed so that the same key can be
     * retried, and the waiters are released with 409 {@code idempotency_abandoned}. No effect when the
     * claim was already completed (a resource exists, the entry must stay).
     */
    public void abandon(String scope, String key) {
        Key k = new Key(scope, key);
        Entry e = entries.get(k);
        if (e == null) {
            return;
        }
        synchronized (e) {
            if (e.future.isDone()) {
                return;
            }
            entries.remove(k, e); // remove first: a retry after the release must find the slot free
            e.future.completeExceptionally(new PayPlayException(409, "idempotency_abandoned", MSG_ABANDONED));
        }
    }

    /** Drops every entry; pending waiters are released as abandoned so that no thread hangs (lab reset). */
    public void clear() {
        List<Entry> pending = new ArrayList<>(entries.values());
        entries.clear();
        for (Entry e : pending) {
            synchronized (e) {
                e.future.completeExceptionally(new PayPlayException(409, "idempotency_abandoned", MSG_ABANDONED));
            }
        }
    }

    public int size() {
        return entries.size();
    }

    /** Result of {@link #claim}: who owns the key and how a duplicate gets the resource id. */
    public static final class Claim {
        private final boolean fresh;
        private final boolean fingerprintMatches;
        private final CompletableFuture<String> future;

        private Claim(boolean fresh, boolean fingerprintMatches, CompletableFuture<String> future) {
            this.fresh = fresh;
            this.fingerprintMatches = fingerprintMatches;
            this.future = future;
        }

        /** True for the caller that must create the resource. */
        public boolean fresh() {
            return fresh;
        }

        /** True when the request body of this call equals the one that created the entry. */
        public boolean fingerprintMatches() {
            return fingerprintMatches;
        }

        /**
         * Waits for the resource id published by {@link IdempotencyRegistry#complete}.
         *
         * @throws PayPlayException 503 {@code request_in_progress} on timeout or interruption (the
         *                          interrupt flag is restored); 409 {@code idempotency_abandoned} when the
         *                          creator gave up
         */
        public String awaitResourceId(long timeoutMs) {
            try {
                return future.get(Math.max(0L, timeoutMs), TimeUnit.MILLISECONDS);
            } catch (TimeoutException e) {
                throw new PayPlayException(503, "request_in_progress", MSG_IN_PROGRESS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new PayPlayException(503, "request_in_progress", MSG_IN_PROGRESS);
            } catch (ExecutionException e) {
                Throwable cause = e.getCause();
                if (cause instanceof PayPlayException p) {
                    // a fresh exception per waiter: the stored one would carry a foreign stack trace
                    throw new PayPlayException(p.httpStatus(), p.code(), p.getMessage());
                }
                throw new PayPlayException(409, "idempotency_abandoned", MSG_ABANDONED);
            }
        }
    }
}
`````

## `src/main/java/com/senior/payplay/lab/Args.java`

`````java
package com.senior.payplay.lab;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Tiny strict argument parser of the PayPlay lab tool (JDK only). GENERATED / NOT EXECUTED.
 *
 * <p>Two kinds of options, both declared up front (anything else is a usage error): value options {@code --key value}
 * and bare flags {@code --flag}. Each may occur once. A value must exist and must not itself start with {@code --}, so
 * a forgotten value is reported instead of swallowing the next option. {@code --key=value} is not supported.
 *
 * <p>Typed getters apply a default when the option is absent and check ranges or shapes when it is present. Every
 * failure is an {@link UsageException} (the {@link Cli} maps it to exit status 2); messages name the option and never
 * echo a rejected text value (it could be a secret typed in the wrong place).
 *
 * <p>Principle shown: fail fast at the system boundary (validate input before any socket is opened).
 */
public final class Args {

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

    /**
     * The value of {@code key} when it matches {@code shape} completely, {@code defaultValue} (unchecked, may be null)
     * when absent. The message names the option and the expected shape, never the rejected text.
     */
    public String matching(String key, String defaultValue, Pattern shape, String description) {
        String text = values.get(key);
        if (text == null) {
            return defaultValue;
        }
        if (!shape.matcher(text).matches()) {
            throw new UsageException("--" + key + " must be " + description);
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

## `src/main/java/com/senior/payplay/lab/ChangeCostCommand.java`

`````java
package com.senior.payplay.lab;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;

/**
 * {@code changecost}: a crude static text scan that makes the coupling of the baseline visible. GENERATED / NOT
 * EXECUTED.
 *
 * <p>Option: {@code --root DIR}, the week folder; the tool reads every {@code .java} file below
 * {@code DIR/src/main/java/com/senior/payplay/core}, {@code .../legacy} and {@code .../provider} (sub-packages
 * included; symbolic links are not followed). A missing package directory counts as zero files.
 *
 * <p>Per package group the output has {@code <group>_files}, {@code <group>_lines} (every line of every file),
 * and for {@code core} and {@code legacy} also the three measures below; the {@code provider} group additionally
 * reports them under the prefixes {@code provider_branches}, {@code provider_provider_mentions} and
 * {@code provider_vendor_imports} at the end (an extension of the brief, so that the three groups are comparable):
 * <ul>
 *   <li>{@code branches}: occurrences of the tokens {@code if (}, {@code else if}, {@code switch (}, {@code case }
 *       and {@code ?}, each token counted independently and the counts added (so {@code else if (x)} counts twice:
 *       once as {@code else if}, once as {@code if (});</li>
 *   <li>{@code provider_mentions}: occurrences of the words cardco, upinet, walletly and zenpay, compared case
 *       insensitively, substring based (so {@code CardCoClient} counts once);</li>
 *   <li>{@code vendor_imports}: lines that start (after trimming) with {@code import com.senior.payplay.provider.vendor}.</li>
 * </ul>
 *
 * <p>Limits, deliberately: the scan is text only. Comments and string literals are counted too (a {@code ?} in a
 * Javadoc sentence, the word CardCo in a comment, {@code case } inside the word "uppercase "), generic wildcards count
 * as {@code ?}, and a vendor import written inside a comment would be counted. The numbers are an indication of
 * coupling and branching, not a quality metric; comparing the same tool on two designs is what carries meaning.
 */
final class ChangeCostCommand {

    private static final String BASE_PATH = "src/main/java/com/senior/payplay";
    private static final List<String> BRANCH_TOKENS = List.of("if (", "else if", "switch (", "case ", "?");
    private static final List<String> PROVIDER_WORDS = List.of("cardco", "upinet", "walletly", "zenpay");
    private static final String VENDOR_IMPORT = "import com.senior.payplay.provider.vendor";

    private ChangeCostCommand() {
    }

    /** Totals of one package group. */
    record Totals(int files, int lines, int branches, int providerMentions, int vendorImports) {
    }

    static int run(String[] argv, PrintStream out, PrintStream err) throws Exception {
        Args args = Args.parse(argv, Set.of("root"), Set.of());
        Path root = Paths.get(args.required("root"));
        Path sources = root.resolve(BASE_PATH);
        if (!Files.isDirectory(sources)) {
            throw new Args.UsageException("--root must contain " + BASE_PATH);
        }
        Totals core = scan(sources.resolve("core"));
        Totals legacy = scan(sources.resolve("legacy"));
        Totals provider = scan(sources.resolve("provider"));

        out.println("core_files=" + core.files());
        out.println("core_lines=" + core.lines());
        out.println("core_branches=" + core.branches());
        out.println("core_provider_mentions=" + core.providerMentions());
        out.println("core_vendor_imports=" + core.vendorImports());
        out.println("legacy_files=" + legacy.files());
        out.println("legacy_lines=" + legacy.lines());
        out.println("legacy_branches=" + legacy.branches());
        out.println("legacy_provider_mentions=" + legacy.providerMentions());
        out.println("legacy_vendor_imports=" + legacy.vendorImports());
        out.println("provider_files=" + provider.files());
        out.println("provider_lines=" + provider.lines());
        out.println("provider_branches=" + provider.branches());
        out.println("provider_provider_mentions=" + provider.providerMentions());
        out.println("provider_vendor_imports=" + provider.vendorImports());
        return 0;
    }

    /** Scans every {@code .java} file below {@code dir}; a missing directory gives all zeros. */
    static Totals scan(Path dir) throws IOException {
        if (!Files.isDirectory(dir, LinkOption.NOFOLLOW_LINKS)) {
            return new Totals(0, 0, 0, 0, 0);
        }
        int files = 0;
        int lines = 0;
        int branches = 0;
        int mentions = 0;
        int imports = 0;
        List<Path> javaFiles;
        try (Stream<Path> walk = Files.walk(dir)) {
            javaFiles = walk
                    .filter(p -> p.getFileName().toString().endsWith(".java"))
                    .filter(p -> Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS))
                    .toList();
        }
        for (Path file : javaFiles) {
            String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            files++;
            lines += countLines(text);
            branches += countBranches(text);
            mentions += countProviderMentions(text);
            imports += countVendorImports(text);
        }
        return new Totals(files, lines, branches, mentions, imports);
    }

    /** Number of lines: line terminators plus one for a last line without terminator; an empty text has none. */
    static int countLines(String text) {
        if (text.isEmpty()) {
            return 0;
        }
        int n = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
                n++;
            }
        }
        return text.charAt(text.length() - 1) == '\n' ? n : n + 1;
    }

    static int countBranches(String text) {
        int n = 0;
        for (String token : BRANCH_TOKENS) {
            n += occurrences(text, token);
        }
        return n;
    }

    static int countProviderMentions(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        int n = 0;
        for (String word : PROVIDER_WORDS) {
            n += occurrences(lower, word);
        }
        return n;
    }

    static int countVendorImports(String text) {
        int n = 0;
        int from = 0;
        while (from <= text.length()) {
            int end = text.indexOf('\n', from);
            if (end < 0) {
                end = text.length();
            }
            if (text.substring(from, end).trim().startsWith(VENDOR_IMPORT)) {
                n++;
            }
            from = end + 1;
        }
        return n;
    }

    /** Non-overlapping occurrences of {@code token} in {@code text}. */
    static int occurrences(String text, String token) {
        int n = 0;
        int from = 0;
        while (true) {
            int at = text.indexOf(token, from);
            if (at < 0) {
                return n;
            }
            n++;
            from = at + token.length();
        }
    }
}
`````

## `src/main/java/com/senior/payplay/lab/Cli.java`

`````java
package com.senior.payplay.lab;

import java.io.IOException;
import java.io.PrintStream;

/**
 * Command line entry point and dispatcher of the PayPlay lab tool (JDK classes only: no Jackson, no Spring).
 * GENERATED / NOT EXECUTED.
 *
 * <p>Usage: {@code java -cp target/classes com.senior.payplay.lab.Cli <command> [options]} with the commands
 * {@code duplicates}, {@code webhook}, {@code timeline} and {@code changecost}.
 *
 * <p>Output convention: standard output carries only {@code key=value} lines, one per line, and, when the command ran
 * to completion, a final {@code result=done}; diagnostics go to standard error. Exit status: 0 when the command ran
 * (even when the gateway answered with an error status: the scenario judges it), 2 for a usage error (unknown command
 * or option, value out of range, a target that is not 127.0.0.1 or localhost, a bad secret file), 3 when a request
 * could not be made (connection refused, timeout) or another unexpected exception occurred. {@code --help} prints the
 * usage text on standard output and exits with 0 (no {@code result=done}).
 *
 * <p>Safety rules: the tool only targets the local machine ({@link Loopback}); the webhook secret is read from a file,
 * never from the command line, and is never printed.
 *
 * <p>Pattern: a plain Command dispatcher; {@link #run} is what the tests call, with their own streams.
 */
public final class Cli {

    private static final String USAGE = String.join(System.lineSeparator(),
            "usage: Cli <command> [options]",
            "commands:",
            "  duplicates --base URL --count N --mode same-key|different-keys [--order O1]",
            "             [--method CARD|UPI|WALLET] [--instrument TEXT] [--concurrency C] [--amount MINOR]",
            "  webhook    --base URL --merchant-ref PAY-000001 --event payment.succeeded|payment.declined|payment.failed",
            "             --event-id ID (--secret-file FILE | --bad-signature) [--provider upinet]",
            "  timeline   --base URL --payment-id PAY-000001 [--timeout-ms 5000] [--interval-ms 50]",
            "  changecost --root DIR",
            "output: key=value lines on stdout, final line result=done; diagnostics on stderr",
            "exit status: 0 ok, 2 usage error, 3 a request could not be made",
            "hosts for --base must be 127.0.0.1 or localhost");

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
        for (String arg : args) {
            if (arg.equals("--help") || arg.equals("-h")) {
                out.println(USAGE);
                out.flush();
                return 0;
            }
        }
        String command = args[0];
        String[] rest = new String[args.length - 1];
        System.arraycopy(args, 1, rest, 0, rest.length);
        try {
            int status;
            switch (command) {
                case "duplicates" -> status = DuplicatesCommand.run(rest, out, err);
                case "webhook" -> status = WebhookCommand.run(rest, out, err);
                case "timeline" -> status = TimelineCommand.run(rest, out, err);
                case "changecost" -> status = ChangeCostCommand.run(rest, out, err);
                default -> {
                    err.println("error: unknown command: " + printable(command));
                    err.println(USAGE);
                    return 2;
                }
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
        } catch (IOException e) {
            // connection refused, timeout, reset: the request could not be made
            err.println("error: request failed: " + e.getClass().getSimpleName());
            return 3;
        } catch (Exception e) {
            err.println("error: unexpected " + e.getClass().getSimpleName());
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

## `src/main/java/com/senior/payplay/lab/DuplicatesCommand.java`

`````java
package com.senior.payplay.lab;

import java.io.IOException;
import java.io.PrintStream;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

/**
 * {@code duplicates}: releases N payment requests for one order at the same instant and classifies the answers.
 * GENERATED / NOT EXECUTED.
 *
 * <p>Options: {@code --base URL --count N --mode same-key|different-keys [--order O1] [--method CARD|UPI|WALLET]
 * [--instrument TEXT] [--concurrency C] [--amount MINOR_UNITS]}. {@code N} is 1..200, {@code C} is 1..64 and defaults
 * to {@code min(N, 64)}. Order amounts default to the fixture totals (O1 99900, O2 250000, O3 4950; another order id
 * falls back to 99900, the server then answers 404 or 422, which is counted in {@code other} or
 * {@code unprocessable_422}).
 *
 * <p>Mechanism: a fixed pool of C threads; every task counts a {@code ready} latch down and then waits on a start
 * latch, which the main thread releases once, so the first C requests leave together (with C = N all of them). In
 * mode {@code same-key} every request carries the same {@code Idempotency-Key}, in mode {@code different-keys} each has
 * its own. The client never retries and never follows redirects.
 *
 * <p>Output (one {@code key=value} per line): {@code requests}, {@code created_201}, {@code accepted_202},
 * {@code replay_200}, {@code conflict_409}, {@code unprocessable_422}, {@code other} (any other status and every
 * request that failed on the way), {@code distinct_payment_ids} (distinct {@code paymentId} values found in the 2xx
 * bodies), {@code elapsed_ms}. When not a single request could be made the command ends with exit status 3.
 */
final class DuplicatesCommand {

    private static final Pattern ORDER_ID = Pattern.compile("^O[0-9]{1,6}$");
    private static final Pattern INSTRUMENT = Pattern.compile("^[A-Za-z0-9@._-]{1,64}$");
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);
    private static final Map<String, Long> ORDER_TOTALS = Map.of("O1", 99_900L, "O2", 250_000L, "O3", 4_950L);

    private DuplicatesCommand() {
    }

    static int run(String[] argv, PrintStream out, PrintStream err) throws Exception {
        Args args = Args.parse(argv,
                Set.of("base", "order", "count", "mode", "method", "instrument", "concurrency", "amount"), Set.of());
        Loopback.Base base = Loopback.base("--base", args.required("base"));
        String order = args.matching("order", "O1", ORDER_ID, "an order id such as O1");
        args.required("count");
        int count = args.integer("count", 0, 1, 200);
        String mode = args.requiredChoice("mode", "same-key", "different-keys");
        String method = args.choice("method", "CARD", "CARD", "UPI", "WALLET");
        String instrument = args.matching("instrument", defaultInstrument(method), INSTRUMENT,
                "1..64 characters of letters, digits, '@', '.', '_' or '-'");
        int concurrency = args.integer("concurrency", Math.min(count, 64), 1, 64);
        long amount = args.longValue("amount", ORDER_TOTALS.getOrDefault(order, 99_900L), 1, 10_000_000L);

        String body = "{\"orderId\":" + Json.quote(order)
                + ",\"amount\":" + amount
                + ",\"currency\":\"INR\""
                + ",\"method\":" + Json.quote(method)
                + ",\"instrument\":" + Json.quote(instrument) + "}";
        byte[] bodyBytes = body.getBytes(StandardCharsets.UTF_8);
        String url = base.url() + "/api/v1/payments";
        String tag = Long.toString(System.nanoTime(), 36);
        boolean sameKey = mode.equals("same-key");

        AtomicInteger created = new AtomicInteger();
        AtomicInteger accepted = new AtomicInteger();
        AtomicInteger replay = new AtomicInteger();
        AtomicInteger conflict = new AtomicInteger();
        AtomicInteger unprocessable = new AtomicInteger();
        AtomicInteger other = new AtomicInteger();
        AtomicInteger failed = new AtomicInteger();
        Set<String> paymentIds = ConcurrentHashMap.newKeySet();

        CountDownLatch ready = new CountDownLatch(Math.min(count, concurrency));
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(concurrency);
        HttpClient client = Http.newClient();
        long startNanos;
        try {
            for (int i = 0; i < count; i++) {
                final String key = "cli-" + tag + (sameKey ? "-same" : "-" + i);
                pool.execute(() -> {
                    ready.countDown();
                    try {
                        go.await();
                        Http.Reply reply = Http.postJson(client, url, bodyBytes, "Idempotency-Key", key, REQUEST_TIMEOUT);
                        switch (reply.status()) {
                            case 201 -> created.incrementAndGet();
                            case 202 -> accepted.incrementAndGet();
                            case 200 -> replay.incrementAndGet();
                            case 409 -> conflict.incrementAndGet();
                            case 422 -> unprocessable.incrementAndGet();
                            default -> other.incrementAndGet();
                        }
                        if (reply.status() >= 200 && reply.status() < 300) {
                            String id = Json.stringValue(reply.body(), "paymentId");
                            if (id != null) {
                                paymentIds.add(id);
                            }
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        failed.incrementAndGet();
                        other.incrementAndGet();
                    } catch (IOException | RuntimeException e) {
                        failed.incrementAndGet();
                        other.incrementAndGet();
                    }
                });
            }
            // Bounded wait for the first wave to be parked on the latch, then release everybody at once.
            ready.await(5, TimeUnit.SECONDS);
            startNanos = System.nanoTime();
            go.countDown();
            pool.shutdown();
            long waves = (count + concurrency - 1L) / concurrency;
            long budgetSeconds = waves * (REQUEST_TIMEOUT.toSeconds() + 1) + 5;
            if (!pool.awaitTermination(budgetSeconds, TimeUnit.SECONDS)) {
                err.println("duplicates: requests still running after the time budget were interrupted");
            }
        } finally {
            go.countDown();
            pool.shutdownNow();
            client.close();
        }
        long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L;

        if (failed.get() == count) {
            throw new IOException("no request could be made to the target");
        }
        out.println("requests=" + count);
        out.println("created_201=" + created.get());
        out.println("accepted_202=" + accepted.get());
        out.println("replay_200=" + replay.get());
        out.println("conflict_409=" + conflict.get());
        out.println("unprocessable_422=" + unprocessable.get());
        out.println("other=" + other.get());
        out.println("distinct_payment_ids=" + paymentIds.size());
        out.println("elapsed_ms=" + elapsedMs);
        return 0;
    }

    private static String defaultInstrument(String method) {
        return switch (method) {
            case "UPI" -> "ok001@payplay";
            case "WALLET" -> "wal_ok_001";
            default -> "tok_card_ok_001";
        };
    }
}
`````

## `src/main/java/com/senior/payplay/lab/Http.java`

`````java
package com.senior.payplay.lab;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Thin helper over the JDK {@link HttpClient} shared by the lab commands. GENERATED / NOT EXECUTED.
 *
 * <p>Choices that matter for a safe tool: HTTP/1.1 only, redirects are never followed (a 3xx answer is reported as it
 * is, so a server cannot steer the tool to another host), no system proxy is used (the target is always the local
 * machine), every request has a timeout, and a response body is read only up to {@link #MAX_BODY} bytes.
 */
final class Http {

    /** Upper bound of the response body that is kept (the API answers are far smaller). */
    static final int MAX_BODY = 65_536;

    private Http() {
    }

    /** Status code and (bounded) body text of one answer. */
    record Reply(int status, String body) {
    }

    /** A client for loopback targets; the caller closes it when done. */
    static HttpClient newClient() {
        return HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .followRedirects(HttpClient.Redirect.NEVER)
                .proxy(HttpClient.Builder.NO_PROXY)
                .connectTimeout(Duration.ofSeconds(3))
                .build();
    }

    /** GET {@code url}; {@code timeout} bounds the whole exchange until the headers arrive. */
    static Reply get(HttpClient client, String url, Duration timeout) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(timeout)
                .header("Accept", "application/json")
                .GET()
                .build();
        return send(client, request);
    }

    /**
     * POST a JSON body. {@code headerName} / {@code headerValue} add one extra header (idempotency key or signature);
     * the body publisher sets Content-Length.
     */
    static Reply postJson(HttpClient client, String url, byte[] body, String headerName, String headerValue,
                          Duration timeout) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(timeout)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .header(headerName, headerValue)
                .POST(HttpRequest.BodyPublishers.ofByteArray(body))
                .build();
        return send(client, request);
    }

    private static Reply send(HttpClient client, HttpRequest request) throws IOException, InterruptedException {
        HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
        try (InputStream in = response.body()) {
            byte[] bytes = in.readNBytes(MAX_BODY);
            return new Reply(response.statusCode(), new String(bytes, StandardCharsets.UTF_8));
        }
    }
}
`````

## `src/main/java/com/senior/payplay/lab/Json.java`

`````java
package com.senior.payplay.lab;

/**
 * Minimal JSON helpers of the lab tool, written by hand because the tool may use JDK classes only (no Jackson).
 * GENERATED / NOT EXECUTED.
 *
 * <p><b>Reading.</b> {@link #stringValue} and {@link #integerValue} look for a TOP-LEVEL property of one JSON object
 * with a small hand-written scanner (no regular expressions): it walks the text once, tracks string state (including
 * backslash escapes) and nesting depth of braces and brackets, and only compares keys found at depth 1. A key that
 * appears inside a nested object or an array is therefore never returned. Limits, on purpose: the text is not
 * validated (a malformed document may give a wrong answer or null, never an exception); when a key occurs twice the
 * first occurrence wins; {@code \}u escapes are decoded one UTF-16 unit at a time; numbers are only recognised when
 * they are integers that fit a {@code long} (a fraction or exponent gives null); a value of another type (object,
 * array, boolean, null) gives null for both getters.
 *
 * <p><b>Writing.</b> {@link #quote} escapes a Java string as a JSON string literal; the request bodies of the tool are
 * built by plain string concatenation around it. Because every inserted text goes through {@code quote}, a value can
 * never break out of its string.
 */
final class Json {

    private Json() {
    }

    /** The top-level string property {@code key} of {@code json}, or null when absent or not a string. */
    static String stringValue(String json, String key) {
        if (json == null) {
            return null;
        }
        int at = valueStart(json, key);
        if (at < 0 || at >= json.length() || json.charAt(at) != '"') {
            return null;
        }
        int end = stringEnd(json, at);
        if (end < 0) {
            return null;
        }
        return decode(json, at + 1, end);
    }

    /** The top-level integer property {@code key} of {@code json}, or null when absent or not an integer. */
    static Long integerValue(String json, String key) {
        if (json == null) {
            return null;
        }
        int at = valueStart(json, key);
        if (at < 0) {
            return null;
        }
        int end = at;
        while (end < json.length() && (json.charAt(end) == '-' || (json.charAt(end) >= '0' && json.charAt(end) <= '9'))) {
            end++;
        }
        if (end == at) {
            return null;
        }
        if (end < json.length()) {
            char next = json.charAt(end);
            if (next == '.' || next == 'e' || next == 'E') {
                return null;
            }
        }
        try {
            return Long.parseLong(json.substring(at, end));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** {@code text} as a quoted JSON string literal (null becomes the literal {@code null}). */
    static String quote(String text) {
        if (text == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder(text.length() + 2);
        sb.append('"');
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.append('"').toString();
    }

    /** Index of the first character of the value of the top-level {@code key}, or -1. */
    private static int valueStart(String json, String key) {
        int n = json.length();
        int i = skipWhitespace(json, 0);
        if (i >= n || json.charAt(i) != '{') {
            return -1;
        }
        i++;
        int depth = 1;
        while (i < n) {
            char c = json.charAt(i);
            if (c == '"') {
                int end = stringEnd(json, i);
                if (end < 0) {
                    return -1;
                }
                if (depth == 1) {
                    int after = skipWhitespace(json, end + 1);
                    if (after < n && json.charAt(after) == ':') {
                        if (decode(json, i + 1, end).equals(key)) {
                            return skipWhitespace(json, after + 1);
                        }
                        i = after + 1;
                        continue;
                    }
                }
                i = end + 1;
            } else if (c == '{' || c == '[') {
                depth++;
                i++;
            } else if (c == '}' || c == ']') {
                depth--;
                if (depth == 0) {
                    return -1;
                }
                i++;
            } else {
                i++;
            }
        }
        return -1;
    }

    private static int skipWhitespace(String json, int from) {
        int i = from;
        while (i < json.length() && Character.isWhitespace(json.charAt(i))) {
            i++;
        }
        return i;
    }

    /** Index of the closing quote of the string starting at {@code open}, or -1 when it never closes. */
    private static int stringEnd(String json, int open) {
        int i = open + 1;
        while (i < json.length()) {
            char c = json.charAt(i);
            if (c == '\\') {
                i += 2;
            } else if (c == '"') {
                return i;
            } else {
                i++;
            }
        }
        return -1;
    }

    private static String decode(String json, int from, int to) {
        StringBuilder sb = new StringBuilder(to - from);
        int i = from;
        while (i < to) {
            char c = json.charAt(i);
            if (c != '\\' || i + 1 >= to) {
                sb.append(c);
                i++;
                continue;
            }
            char e = json.charAt(i + 1);
            i += 2;
            switch (e) {
                case 'n' -> sb.append('\n');
                case 'r' -> sb.append('\r');
                case 't' -> sb.append('\t');
                case 'b' -> sb.append('\b');
                case 'f' -> sb.append('\f');
                case 'u' -> {
                    if (i + 4 <= to) {
                        try {
                            sb.append((char) Integer.parseInt(json.substring(i, i + 4), 16));
                            i += 4;
                        } catch (NumberFormatException ex) {
                            sb.append("\\u");
                        }
                    } else {
                        sb.append("\\u");
                    }
                }
                default -> sb.append(e);   // \" \\ \/ and any unknown escape: the escaped character itself
            }
        }
        return sb.toString();
    }
}
`````

## `src/main/java/com/senior/payplay/lab/Loopback.java`

`````java
package com.senior.payplay.lab;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/**
 * Safety rule of the lab tool: it only ever targets the local machine. GENERATED / NOT EXECUTED.
 *
 * <p>Every {@code --base} value is parsed here, before any socket is opened, and rejected with an
 * {@link Args.UsageException} (exit status 2) unless its host is exactly {@code 127.0.0.1} or {@code localhost}. The
 * host is taken from the parsed URI, never from a substring, so {@code http://127.0.0.1@example.com} (host
 * example.com) and {@code http://127.0.0.1.example.com} are refused. The webhook command signs a request with a
 * secret read from a file; refusing every non-local host guarantees that a typo cannot send a signed callback (or
 * anything else) to a foreign server.
 */
final class Loopback {

    private Loopback() {
    }

    /** A validated HTTP(S) origin: scheme, host and explicit port, without path. */
    record Base(String scheme, String host, int port) {
        /** The origin as text, for example {@code http://127.0.0.1:20501}; append a path starting with '/'. */
        String url() {
            return scheme + "://" + host + ":" + port;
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
     * Parses an http(s) base URL such as {@code http://127.0.0.1:20501}. No user info, path (other than "/"), query
     * or fragment is accepted.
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
}
`````

## `src/main/java/com/senior/payplay/lab/TimelineCommand.java`

`````java
package com.senior.payplay.lab;

import java.io.PrintStream;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * {@code timeline}: polls one payment until its status is final (or a time limit passes) and reports how the status
 * moved. GENERATED / NOT EXECUTED.
 *
 * <p>Options: {@code --base URL --payment-id PAY-000001 [--timeout-ms 5000] [--interval-ms 50]}. The tool sends
 * {@code GET /api/v1/payments/<id>} every {@code interval-ms} until the {@code status} is neither {@code CREATED} nor
 * {@code PENDING} (so {@code UNKNOWN}, {@code SUCCEEDED}, {@code DECLINED} and the others end the poll) or until
 * {@code timeout-ms} has passed. A non-200 answer ends the poll at once and is reported as {@code http_<code>} (for
 * example {@code http_404}).
 *
 * <p>Output: {@code first_status} (status of the first answer), {@code final_status} (the last status seen; still
 * {@code PENDING} when the time limit ended the poll), {@code polls} (number of requests), {@code elapsed_ms} (from the
 * first request until the last answer). If the first request cannot be made the command ends with status 3.
 */
final class TimelineCommand {

    private static final Pattern PAYMENT_ID = Pattern.compile("^[A-Za-z0-9._-]{1,64}$");

    private TimelineCommand() {
    }

    static int run(String[] argv, PrintStream out, PrintStream err) throws Exception {
        Args args = Args.parse(argv, Set.of("base", "payment-id", "timeout-ms", "interval-ms"), Set.of());
        Loopback.Base base = Loopback.base("--base", args.required("base"));
        args.required("payment-id");
        String paymentId = args.matching("payment-id", null, PAYMENT_ID,
                "an identifier such as PAY-000001 (letters, digits, '.', '_', '-')");
        long timeoutMs = args.longValue("timeout-ms", 5000, 1, 600_000);
        long intervalMs = args.longValue("interval-ms", 50, 1, 60_000);
        String url = base.url() + "/api/v1/payments/" + paymentId;

        HttpClient client = Http.newClient();
        String first = null;
        String last = null;
        int polls = 0;
        long begin = System.nanoTime();
        long deadline = begin + timeoutMs * 1_000_000L;
        try {
            while (true) {
                Http.Reply reply = Http.get(client, url, Duration.ofSeconds(10));
                polls++;
                String status;
                if (reply.status() == 200) {
                    status = Json.stringValue(reply.body(), "status");
                    if (status == null) {
                        status = "unreadable";
                    }
                } else {
                    status = "http_" + reply.status();
                }
                if (first == null) {
                    first = status;
                }
                last = status;
                boolean inFlight = status.equals("CREATED") || status.equals("PENDING");
                if (!inFlight || System.nanoTime() >= deadline) {
                    break;
                }
                long leftMs = Math.max(1, (deadline - System.nanoTime()) / 1_000_000L);
                Thread.sleep(Math.min(intervalMs, leftMs));
            }
        } finally {
            client.close();
        }
        long elapsedMs = (System.nanoTime() - begin) / 1_000_000L;
        out.println("first_status=" + first);
        out.println("final_status=" + last);
        out.println("polls=" + polls);
        out.println("elapsed_ms=" + elapsedMs);
        return 0;
    }
}
`````

## `src/main/java/com/senior/payplay/lab/WebhookCommand.java`

`````java
package com.senior.payplay.lab;

import java.io.IOException;
import java.io.PrintStream;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.GeneralSecurityException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Set;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * {@code webhook}: sends one simulated provider callback to the gateway, signed or deliberately mis-signed.
 * GENERATED / NOT EXECUTED.
 *
 * <p>Options: {@code --base URL --merchant-ref PAY-000001 --event payment.succeeded|payment.declined|payment.failed
 * --event-id ID (--secret-file FILE | --bad-signature) [--provider upinet]}. Exactly one of {@code --secret-file} and
 * {@code --bad-signature} must be given.
 *
 * <p>Request: {@code POST /webhooks/<provider>} with the compact body
 * {@code {"eventId":..,"merchantRef":..,"event":..}} and the header {@code X-Provider-Signature} holding the lower-case
 * hex HMAC-SHA256 of the exact body bytes. The key is the FIRST LINE of the secret file, trimmed; the secret is never
 * printed, never put on a command line and never part of any message. With {@code --bad-signature} a wrong but
 * well-formed signature (64 hex characters, all zero) is sent instead, which the gateway must answer with 401.
 *
 * <p>Output: {@code http_status}; {@code result} (the {@code result} property of the answer, else its {@code error}
 * property, else {@code none}); {@code reason} (the {@code reason} property or {@code none}); {@code body} (the answer
 * with every run of white space replaced by one underscore so that it fits on one line without spaces, cut at 2000
 * characters). Note that {@code result=done} is printed as the last line by the dispatcher, after the webhook's own
 * {@code result} line: read the FIRST {@code result=} line for the webhook outcome. A non-2xx answer is a normal
 * outcome here (exit status 0): the scenario judges it.
 */
final class WebhookCommand {

    private static final Pattern IDENTIFIER = Pattern.compile("^[A-Za-z0-9._-]{1,64}$");
    private static final int MAX_SECRET_FILE_BYTES = 4096;
    private static final int MAX_BODY_OUTPUT = 2000;
    private static final String ZERO_SIGNATURE = "0".repeat(64);

    private WebhookCommand() {
    }

    static int run(String[] argv, PrintStream out, PrintStream err) throws Exception {
        Args args = Args.parse(argv,
                Set.of("base", "provider", "merchant-ref", "event", "event-id", "secret-file"), Set.of("bad-signature"));
        Loopback.Base base = Loopback.base("--base", args.required("base"));
        String provider = args.matching("provider", "upinet", IDENTIFIER, "a provider name (letters, digits, '.', '_', '-')");
        args.required("merchant-ref");
        String merchantRef = args.matching("merchant-ref", null, IDENTIFIER, "an identifier (letters, digits, '.', '_', '-')");
        String event = args.requiredChoice("event", "payment.succeeded", "payment.declined", "payment.failed");
        args.required("event-id");
        String eventId = args.matching("event-id", null, IDENTIFIER, "an identifier (letters, digits, '.', '_', '-')");
        boolean bad = args.flag("bad-signature");
        if (bad == args.has("secret-file")) {
            throw new Args.UsageException("give exactly one of --secret-file and --bad-signature");
        }

        String json = "{\"eventId\":" + Json.quote(eventId)
                + ",\"merchantRef\":" + Json.quote(merchantRef)
                + ",\"event\":" + Json.quote(event) + "}";
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        String signature = bad ? ZERO_SIGNATURE : sign(body, readSecret(args.required("secret-file")));

        HttpClient client = Http.newClient();
        Http.Reply reply;
        try {
            reply = Http.postJson(client, base.url() + "/webhooks/" + provider, body, "X-Provider-Signature",
                    signature, Duration.ofSeconds(15));
        } finally {
            client.close();
        }

        String result = Json.stringValue(reply.body(), "result");
        if (result == null) {
            result = Json.stringValue(reply.body(), "error");
        }
        String reason = Json.stringValue(reply.body(), "reason");
        out.println("http_status=" + reply.status());
        out.println("result=" + oneLine(result == null ? "none" : result));
        out.println("reason=" + oneLine(reason == null ? "none" : reason));
        String compact = oneLine(reply.body());
        out.println("body=" + (compact.length() > MAX_BODY_OUTPUT ? compact.substring(0, MAX_BODY_OUTPUT) : compact));
        return 0;
    }

    /** First line of the file, trimmed. A missing, unreadable, oversized or blank file is a usage error. */
    static String readSecret(String file) {
        try {
            Path path = Paths.get(file);
            if (!Files.isRegularFile(path) || Files.size(path) > MAX_SECRET_FILE_BYTES) {
                throw new Args.UsageException("--secret-file must name a readable file of at most "
                        + MAX_SECRET_FILE_BYTES + " bytes");
            }
            String text = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
            int end = 0;
            while (end < text.length() && text.charAt(end) != '\n' && text.charAt(end) != '\r') {
                end++;
            }
            String secret = text.substring(0, end).trim();
            if (secret.isEmpty()) {
                throw new Args.UsageException("--secret-file has an empty first line");
            }
            return secret;
        } catch (IOException | RuntimeException e) {
            if (e instanceof Args.UsageException usage) {
                throw usage;
            }
            // deliberately no detail: the message could contain a path or content
            throw new Args.UsageException("--secret-file could not be read");
        }
    }

    /** Lower-case hex HMAC-SHA256 of {@code body}, the same algorithm as the gateway's WebhookSigner. */
    static String sign(byte[] body, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(body));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 is not available");
        }
    }

    /** Collapses every run of white space into one underscore (one key=value line, no spaces in the value). */
    static String oneLine(String text) {
        StringBuilder sb = new StringBuilder(text.length());
        boolean inSpace = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.isWhitespace(c)) {
                if (!inSpace) {
                    sb.append('_');
                }
                inSpace = true;
            } else {
                sb.append(c);
                inSpace = false;
            }
        }
        return sb.toString();
    }
}
`````

## `src/main/java/com/senior/payplay/legacy/LegacyPaymentProcessor.java`

`````java
package com.senior.payplay.legacy;

import com.senior.payplay.core.Errors;
import com.senior.payplay.core.PayCommand;
import com.senior.payplay.core.PaymentFacade;
import com.senior.payplay.core.RefundCommand;
import com.senior.payplay.core.view.PayResult;
import com.senior.payplay.core.view.PaymentEventView;
import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.core.view.ProviderView;
import com.senior.payplay.core.view.ReconcileReport;
import com.senior.payplay.core.view.RefundResult;
import com.senior.payplay.core.view.RefundView;
import com.senior.payplay.core.view.WebhookResult;
import com.senior.payplay.domain.PayPlayException;
import com.senior.payplay.provider.vendor.CardCoRefundRequest;
import com.senior.payplay.provider.vendor.CardCoRequest;
import com.senior.payplay.provider.vendor.CardCoResponse;
import com.senior.payplay.provider.vendor.CardCoUnavailableException;
import com.senior.payplay.provider.vendor.UpiCollectRequest;
import com.senior.payplay.provider.vendor.UpiNetUnreachableException;
import com.senior.payplay.provider.vendor.VendorSimulators;
import com.senior.payplay.provider.vendor.WalletDebit;
import com.senior.payplay.provider.vendor.WalletDebitResult;
import com.senior.payplay.provider.vendor.WalletlyDownException;

import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * THE ANTI-EXAMPLE OF THE WEEK: the coupled first version of the payment gateway, kept (lab only) so that the refactor
 * can be compared against it. It implements {@link PaymentFacade}, so the same HTTP tests and scenarios drive it and
 * the pattern-based {@code PaymentService}. Do not copy this style. Do not fix it: its defects are the lesson.
 *
 * <p>It is written the way a hurried first version looks: one class, one long {@code pay} method with a nested
 * {@code if / else if / else} per payment method, direct calls on the vendor clients (CardCo, Walletly, UpiNet),
 * inline fee arithmetic, inline status strings, inline regular expressions, no abstraction between the gateway and
 * any vendor. It is compilable and readable on purpose, only badly designed.
 *
 * <p>Deliberate defects (each one is demonstrated by a test or a scenario):
 * <ol>
 *   <li>No idempotency: the {@code Idempotency-Key} is ignored and every request gets a fresh merchant reference
 *       {@code LEG-<n>}, so N identical requests charge N times (vendors that dedupe by reference cannot help).</li>
 *   <li>No order guard and no order amount check: two payments of the same order can both succeed, the amount is
 *       whatever the caller sends (within 1..10000000).</li>
 *   <li>A provider timeout (a bounded wait of its own, {@code timeoutMs}, through a plain {@link Future}) is treated as
 *       FAILED. The vendor may have charged anyway ({@code late} keyword), so the customer's retry charges again.</li>
 *   <li>No UNKNOWN state and no reconciliation: {@code reconcile} reports nothing, whatever the vendors hold.</li>
 *   <li>No state machine: the status is a String that is simply overwritten; a refund of a payment in any state is
 *       attempted.</li>
 *   <li>Refunds only check {@code 0 < amount <= original amount} per call, so the cumulative refund can exceed the
 *       payment (over-refund).</li>
 *   <li>UPI is asynchronous at the vendor, but without webhook support this class blocks the request thread, polling
 *       the vendor status every 50 ms for at most 2500 ms; after that the payment stays PENDING for ever.</li>
 *   <li>Webhooks are not supported ({@code 404 not_found}), events are never recorded (empty list), the provider list is
 *       a fixed literal, there is no routing choice, no failover and no provider hint.</li>
 *   <li>Validation rules (ids, instrument grammars) are duplicated here as inline regular expressions instead of being
 *       shared with the refactored engine; a rule change must be made in two places.</li>
 *   <li>Check-then-act races in refund; the vendor call runs on a cached thread pool that is never bounded.</li>
 * </ol>
 *
 * <p>What it still does like the refactored engine, so that both can be compared: it returns the same view records
 * with plausible values (status strings are the {@code PaymentStatus} names SUCCEEDED, DECLINED, FAILED, PENDING and,
 * after refunds, PARTIALLY_REFUNDED and REFUNDED), payment ids are {@code PAY-} plus six digits (restarting after
 * {@link #reset()}), and the error codes {@code unsupported_method}, {@code invalid_instrument} and
 * {@code invalid_request} are the same.
 *
 * <p>Thread safety: the payment map and the counters are thread safe; a payment's mutable fields are read and written
 * under its own monitor. Nothing is locked while a vendor is called.
 */
public final class LegacyPaymentProcessor implements PaymentFacade {

    private static final long UPI_POLL_BOUND_MS = 2500;
    private static final long UPI_POLL_INTERVAL_MS = 50;
    /** Same text as the refactored engine's api.ApiErrors.MSG_NOT_FOUND (not imported: legacy must not depend on api). */
    private static final String NOT_FOUND_MESSAGE = "not found";

    /** One legacy payment: a bag of mutable fields, the status is a plain String. */
    private static final class LegacyPayment {
        String id;
        String orderId;
        long amount;
        String currency;
        String method;
        String mask;
        String provider;
        long fee;
        String status;
        long refunded;
        String failure;
        String merchantRef;
        Instant created;
        Instant updated;
    }

    private final Clock clock;
    private final VendorSimulators vendors;
    private final long timeoutMs;
    private final ExecutorService pool = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "legacy-vendor-call");
        t.setDaemon(true);
        return t;
    });
    private final Map<String, LegacyPayment> payments = new ConcurrentHashMap<>();
    private final AtomicInteger paymentSeq = new AtomicInteger();
    private final AtomicInteger refundSeq = new AtomicInteger();
    private final AtomicInteger merchantRefSeq = new AtomicInteger();

    public LegacyPaymentProcessor(Clock clock, VendorSimulators vendors, long timeoutMs) {
        this.clock = Objects.requireNonNull(clock, "clock");
        this.vendors = Objects.requireNonNull(vendors, "vendors");
        if (timeoutMs < 1) {
            throw new IllegalArgumentException("timeoutMs must be at least 1");
        }
        this.timeoutMs = timeoutMs;
    }

    /** Stops the vendor call threads (found by Spring as the bean's destroy method; tests may call it too). */
    public void close() {
        pool.shutdownNow();
    }

    @Override
    public PayResult pay(PayCommand c) {
        // ---- validation, copied inline from the refactored engine (and shortened)
        String orderId = c.orderId();
        if (orderId == null || !orderId.matches("^O[0-9]{1,6}$")) {
            throw Errors.invalidRequest("orderId is required and must look like O1");
        }
        if (c.amount() == null || c.amount() < 1 || c.amount() > 10000000L) {
            throw Errors.invalidRequest("amount must be an integer from 1 to 10000000");
        }
        long amount = c.amount();
        String currency = c.currency() == null ? "INR" : c.currency();
        String method = c.method();
        if (method == null || !(method.equals("CARD") || method.equals("UPI") || method.equals("WALLET"))) {
            throw Errors.unsupportedMethod();
        }
        String instrument = c.instrument();

        // ---- one merchant reference per REQUEST: this is what makes duplicates charge again
        String ref = "LEG-" + merchantRefSeq.incrementAndGet();

        String provider;
        long fee;
        String mask;
        String status = "FAILED";
        String failure = null;

        if (method.equals("CARD")) {
            if (instrument == null || !instrument.matches("^tok_card_(ok|decline|slow|timeout|late|error)_[0-9]{3}$")) {
                throw Errors.invalidInstrument();
            }
            provider = "cardco";
            fee = amount * 200 / 10000;
            mask = "***" + instrument.substring(instrument.length() - 3);
            CardCoRequest request = new CardCoRequest(ref, amount, currency, instrument);
            Future<CardCoResponse> call = pool.submit(() -> {
                return vendors.cardCo().authorizeAndCapture(request);
            });
            try {
                CardCoResponse response = call.get(timeoutMs, TimeUnit.MILLISECONDS);
                if (response.code().equals("00")) {
                    status = "SUCCEEDED";
                } else if (response.code().equals("51")) {
                    status = "DECLINED";
                    failure = response.reason();
                } else {
                    status = "FAILED";
                    failure = response.reason();
                }
            } catch (TimeoutException e) {
                call.cancel(true);
                status = "FAILED";            // the vendor may have charged: nobody will ever know
                failure = "provider_timeout";
            } catch (ExecutionException e) {
                status = "FAILED";
                failure = e.getCause() instanceof CardCoUnavailableException ? "provider_down" : "provider_error";
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                status = "FAILED";
                failure = "interrupted";
            }
        } else if (method.equals("WALLET")) {
            if (instrument == null || !instrument.matches("^wal_(ok|low|timeout|late|error)_[0-9]{3}$")) {
                throw Errors.invalidInstrument();
            }
            provider = "walletly";
            fee = amount * 100 / 10000;
            mask = "***" + instrument.substring(instrument.length() - 3);
            WalletDebit debit = new WalletDebit(ref, amount, instrument);
            Future<WalletDebitResult> call = pool.submit(() -> {
                return vendors.walletly().debit(debit);
            });
            try {
                WalletDebitResult result = call.get(timeoutMs, TimeUnit.MILLISECONDS);
                if (result.ok()) {
                    status = "SUCCEEDED";
                } else if (result.errorCode().equals("insufficient_balance")) {
                    status = "DECLINED";
                    failure = result.errorCode();
                } else {
                    status = "FAILED";
                    failure = result.errorCode();
                }
            } catch (TimeoutException e) {
                call.cancel(true);
                status = "FAILED";
                failure = "provider_timeout";
            } catch (ExecutionException e) {
                status = "FAILED";
                failure = e.getCause() instanceof WalletlyDownException ? "provider_down" : "provider_error";
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                status = "FAILED";
                failure = "interrupted";
            }
        } else {
            // UPI: the only method that is asynchronous at the vendor; blocks the request thread polling status
            if (instrument == null || !instrument.matches("^(ok|slow|fail|never)[0-9]{3}@payplay$")) {
                throw Errors.invalidInstrument();
            }
            provider = "upinet";
            fee = 0;
            mask = "***" + instrument.substring(instrument.length() - 11);
            try {
                String accepted = vendors.upiNet().collect(new UpiCollectRequest(ref, amount, instrument));
                if (!accepted.equals("ACCEPTED")) {
                    status = "FAILED";
                    failure = "rejected";
                } else {
                    long deadline = System.currentTimeMillis() + UPI_POLL_BOUND_MS;
                    String state = "PENDING";
                    while (state.equals("PENDING") && System.currentTimeMillis() < deadline) {
                        state = vendors.upiNet().status(ref);
                        if (state.equals("PENDING")) {
                            Thread.sleep(UPI_POLL_INTERVAL_MS);
                        }
                    }
                    if (state.equals("SUCCESS")) {
                        status = "SUCCEEDED";
                    } else if (state.equals("FAILED")) {
                        status = "DECLINED";
                        failure = "declined_by_payer";
                    } else if (state.equals("PENDING")) {
                        status = "PENDING";   // gave up polling; no webhook support, so it stays PENDING for ever
                    } else {
                        status = "FAILED";
                        failure = "unknown_reference";
                    }
                }
            } catch (UpiNetUnreachableException e) {
                status = "FAILED";
                failure = "provider_down";
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                status = "FAILED";
                failure = "interrupted";
            }
        }

        // the id is taken only now: a request rejected by the validation above must not burn a payment number
        String paymentId = String.format("PAY-%06d", paymentSeq.incrementAndGet());
        Instant now = clock.instant();
        LegacyPayment p = new LegacyPayment();
        p.id = paymentId;
        p.orderId = orderId;
        p.amount = amount;
        p.currency = currency;
        p.method = method;
        p.mask = mask;
        p.provider = provider;
        p.fee = fee;
        p.status = status;
        p.refunded = 0;
        p.failure = failure;
        p.merchantRef = ref;
        p.created = now;
        p.updated = now;
        payments.put(paymentId, p);
        return new PayResult(view(p), true, false);
    }

    @Override
    public PaymentView get(String paymentId) {
        return view(find(paymentId));
    }

    @Override
    public List<PaymentView> forOrder(String orderId) {
        if (orderId == null || !orderId.matches("^O[0-9]{1,6}$")) {
            throw Errors.invalidOrderId();
        }
        List<PaymentView> found = new ArrayList<>();
        for (LegacyPayment p : payments.values()) {
            if (p.orderId.equals(orderId)) {
                found.add(view(p));
            }
        }
        found.sort(Comparator.comparing(PaymentView::paymentId));
        return found;
    }

    @Override
    public List<PaymentEventView> events(String paymentId) {
        find(paymentId);          // 404 for an unknown payment, otherwise nothing: no history is kept
        return List.of();
    }

    @Override
    public RefundResult refund(RefundCommand c) {
        LegacyPayment p = find(c.paymentId());
        if (c.amount() == null || c.amount() < 1) {
            throw Errors.invalidRefundAmount();
        }
        if (c.reason() == null || c.reason().isEmpty()) {
            throw Errors.invalidRequest("reason must be 1 to 100 characters");
        }
        long amount = c.amount();
        // the only guard: per call, never cumulative (known defect)
        if (amount > p.amount) {
            throw Errors.refundExceedsCaptured();
        }
        String refundId = String.format("RFD-%06d", refundSeq.incrementAndGet());
        boolean done;
        try {
            if (p.method.equals("CARD")) {
                done = vendors.cardCo().refund(new CardCoRefundRequest(p.merchantRef, refundId, amount))
                        .code().equals("00");
            } else if (p.method.equals("WALLET")) {
                done = vendors.walletly().refund(p.merchantRef, refundId, amount).done();
            } else {
                done = vendors.upiNet().reverse(p.merchantRef, refundId, amount).equals("REVERSED");
            }
        } catch (CardCoUnavailableException | WalletlyDownException | UpiNetUnreachableException e) {
            throw Errors.providerUnavailable();
        }
        if (!done) {
            throw Errors.refundDeclined();
        }
        Instant now = clock.instant();
        synchronized (p) {
            p.refunded = p.refunded + amount;
            p.status = p.refunded >= p.amount ? "REFUNDED" : "PARTIALLY_REFUNDED";
            p.updated = now;
            return new RefundResult(new RefundView(refundId, p.id, amount, c.reason(), p.status, p.refunded,
                    timestamp(now)), false);
        }
    }

    @Override
    public WebhookResult webhook(String provider, String signature, byte[] rawBody) {
        throw new PayPlayException(404, "not_found", NOT_FOUND_MESSAGE);
    }

    @Override
    public ReconcileReport reconcile() {
        return new ReconcileReport(0, 0, 0, List.of(), List.of());
    }

    @Override
    public List<ProviderView> providers() {
        // a fixed literal: adding a provider means editing this class
        return List.of(
                new ProviderView("cardco", List.of("CARD"), false, "2.00 percent of the amount"),
                new ProviderView("upinet", List.of("UPI"), true, "flat 0 minor units"),
                new ProviderView("walletly", List.of("WALLET"), false, "1.00 percent of the amount"));
    }

    @Override
    public void reset() {
        payments.clear();
        paymentSeq.set(0);
        refundSeq.set(0);
        // merchantRefSeq keeps counting: a reference is never reused, even when the vendors were not reset
    }

    private LegacyPayment find(String paymentId) {
        if (paymentId == null || !paymentId.matches("^PAY-[0-9]{6}$")) {
            throw Errors.invalidPaymentId();
        }
        LegacyPayment p = payments.get(paymentId);
        if (p == null) {
            throw Errors.paymentNotFound();
        }
        return p;
    }

    private PaymentView view(LegacyPayment p) {
        synchronized (p) {
            return new PaymentView(p.id, p.orderId, p.amount, p.currency, p.method, p.mask, p.provider, p.fee,
                    p.status, p.refunded, p.failure, timestamp(p.created), timestamp(p.updated));
        }
    }

    private static String timestamp(Instant at) {
        return DateTimeFormatter.ISO_INSTANT.format(at.truncatedTo(ChronoUnit.SECONDS));
    }
}
`````

## `src/main/java/com/senior/payplay/observer/AuditTrailListener.java`

`````java
package com.senior.payplay.observer;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Keeps every event per payment in arrival order (an in-memory audit trail). Events without a payment id
 * are not kept. Memory is unbounded until {@link #clear()} (lab simplification).
 */
public final class AuditTrailListener implements PaymentListener {

    private final ConcurrentHashMap<String, CopyOnWriteArrayList<PaymentDomainEvent>> trails = new ConcurrentHashMap<>();

    public AuditTrailListener() {
        // empty trail
    }

    @Override
    public void onEvent(PaymentDomainEvent e) {
        if (e.paymentId() == null) {
            return;
        }
        trails.computeIfAbsent(e.paymentId(), id -> new CopyOnWriteArrayList<>()).add(e);
    }

    /** The events of one payment in arrival order; an empty list for an unknown payment; a copy. */
    public List<PaymentDomainEvent> trail(String paymentId) {
        CopyOnWriteArrayList<PaymentDomainEvent> trail = paymentId == null ? null : trails.get(paymentId);
        return trail == null ? List.of() : List.copyOf(trail);
    }

    public void clear() {
        trails.clear();
    }
}
`````

## `src/main/java/com/senior/payplay/observer/CounterListener.java`

`````java
package com.senior.payplay.observer;

import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** Counts the events it receives per type; independent of the bus's own counters (a second observer). */
public final class CounterListener implements PaymentListener {

    private final ConcurrentHashMap<String, AtomicLong> counts = new ConcurrentHashMap<>();

    public CounterListener() {
        // no counts yet
    }

    @Override
    public void onEvent(PaymentDomainEvent e) {
        counts.computeIfAbsent(e.type(), t -> new AtomicLong()).incrementAndGet();
    }

    /** Count per event type, sorted by type; a copy. */
    public Map<String, Long> counts() {
        Map<String, Long> copy = new TreeMap<>();
        counts.forEach((type, count) -> copy.put(type, count.get()));
        return copy;
    }

    public void clear() {
        counts.clear();
    }
}
`````

## `src/main/java/com/senior/payplay/observer/FaultyListener.java`

`````java
package com.senior.payplay.observer;

/**
 * Lab-only listener that throws on every event while enabled. It exists to demonstrate failure
 * isolation: a payment must still succeed, and {@link PaymentEventBus#listenerFailures()} must grow.
 * Disabled by default.
 */
public final class FaultyListener implements PaymentListener {

    private volatile boolean enabled;

    public FaultyListener() {
        // disabled until the lab switches it on
    }

    public void setEnabled(boolean on) {
        this.enabled = on;
    }

    public boolean enabled() {
        return enabled;
    }

    @Override
    public void onEvent(PaymentDomainEvent e) {
        if (enabled) {
            throw new IllegalStateException("faulty listener (lab): deliberate failure");
        }
    }
}
`````

## `src/main/java/com/senior/payplay/observer/PaymentDomainEvent.java`

`````java
package com.senior.payplay.observer;

import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;

import java.time.Instant;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A fact published on the {@link PaymentEventBus} (Observer pattern: the subject publishes, listeners
 * decide what to do; the publisher does not know them).
 *
 * <p>Event types: {@code payment.created}, {@code payment.state_changed}, {@code payment.failover},
 * {@code refund.completed}, {@code webhook.applied}, {@code webhook.duplicate}, {@code webhook.ignored},
 * {@code reconcile.resolved}.
 *
 * <p><b>Detail format of {@code payment.state_changed} (a contract between publisher and listeners):</b>
 * exactly {@code FROM->TO via TRIGGER}, where FROM and TO are {@link PaymentStatus} names and TRIGGER is a
 * {@link PaymentTrigger} name, for example {@code PENDING->SUCCEEDED via PROVIDER_SUCCESS}. The
 * {@code ReceiptListener} parses it (see {@link #stateChange()}); publishers should build it with
 * {@link #stateChangeDetail(PaymentStatus, PaymentStatus, PaymentTrigger)} so the format exists in one
 * place. The detail of the other types is free text for humans.
 */
public record PaymentDomainEvent(String type, String paymentId, String orderId, String detail, Instant at) {

    public static final String PAYMENT_CREATED = "payment.created";
    public static final String PAYMENT_STATE_CHANGED = "payment.state_changed";
    public static final String PAYMENT_FAILOVER = "payment.failover";
    public static final String REFUND_COMPLETED = "refund.completed";
    public static final String WEBHOOK_APPLIED = "webhook.applied";
    public static final String WEBHOOK_DUPLICATE = "webhook.duplicate";
    public static final String WEBHOOK_IGNORED = "webhook.ignored";
    public static final String RECONCILE_RESOLVED = "reconcile.resolved";

    private static final Pattern STATE_CHANGE = Pattern.compile("^([A-Z_]+)->([A-Z_]+) via ([A-Z_]+)$");

    /** The parsed detail of a {@code payment.state_changed} event. */
    public record StateChange(PaymentStatus from, PaymentStatus to, PaymentTrigger trigger) {
    }

    /** Builds the exact detail text {@code FROM->TO via TRIGGER}. */
    public static String stateChangeDetail(PaymentStatus from, PaymentStatus to, PaymentTrigger trigger) {
        return from + "->" + to + " via " + trigger;
    }

    /**
     * Parses the detail of a {@code payment.state_changed} event. Empty for any other type, for a null or
     * malformed detail and for names that are not statuses or triggers (a listener must never fail on a
     * detail it does not understand).
     */
    public Optional<StateChange> stateChange() {
        if (!PAYMENT_STATE_CHANGED.equals(type) || detail == null) {
            return Optional.empty();
        }
        Matcher m = STATE_CHANGE.matcher(detail);
        if (!m.matches()) {
            return Optional.empty();
        }
        try {
            return Optional.of(new StateChange(PaymentStatus.valueOf(m.group(1)),
                    PaymentStatus.valueOf(m.group(2)), PaymentTrigger.valueOf(m.group(3))));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
`````

## `src/main/java/com/senior/payplay/observer/PaymentEventBus.java`

`````java
package com.senior.payplay.observer;

import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * In-process event bus (Observer subject). Delivery is synchronous, in subscription order, on the
 * publisher's thread. Failure isolation: a listener that throws is caught, counted in
 * {@link #listenerFailures()} and skipped; the remaining listeners still get the event and the publisher
 * never sees the exception. Isolation covers exceptions only: a slow listener still slows the payment
 * (known defect 11).
 *
 * <p>Counter order: the per-type count is incremented AFTER all listeners ran, so a reader that sees a
 * type count also sees every listener failure that event caused (the "total last" rule).
 */
public final class PaymentEventBus {

    private final CopyOnWriteArrayList<PaymentListener> listeners = new CopyOnWriteArrayList<>();
    private final AtomicInteger failures = new AtomicInteger();
    private final ConcurrentHashMap<String, AtomicLong> byType = new ConcurrentHashMap<>();

    public PaymentEventBus() {
        // no listeners yet
    }

    public void subscribe(PaymentListener l) {
        listeners.add(Objects.requireNonNull(l, "listener"));
    }

    /** Delivers the event to every listener; never throws because of a listener. */
    public void publish(PaymentDomainEvent e) {
        Objects.requireNonNull(e, "event");
        for (PaymentListener l : listeners) { // snapshot iteration: subscribing meanwhile is safe
            try {
                l.onEvent(e);
            } catch (RuntimeException ex) {
                failures.incrementAndGet();
            }
        }
        byType.computeIfAbsent(e.type(), t -> new AtomicLong()).incrementAndGet();
    }

    public int listenerFailures() {
        return failures.get();
    }

    public int listenerCount() {
        return listeners.size();
    }

    /** Number of published events per type, sorted by type; a copy. */
    public Map<String, Long> countsByType() {
        Map<String, Long> copy = new TreeMap<>();
        byType.forEach((type, count) -> copy.put(type, count.get()));
        return copy;
    }

    /** Clears the counters (failures and per-type counts). Subscriptions are kept. */
    public void reset() {
        failures.set(0);
        byType.clear();
    }
}
`````

## `src/main/java/com/senior/payplay/observer/PaymentListener.java`

`````java
package com.senior.payplay.observer;

/**
 * Observer role: receives every {@link PaymentDomainEvent} published on the bus. Implementations are
 * called synchronously on the publishing thread, so they must be fast and thread safe; an exception is
 * caught by the bus and never reaches the payment flow.
 */
public interface PaymentListener {

    void onEvent(PaymentDomainEvent e);
}
`````

## `src/main/java/com/senior/payplay/observer/Receipt.java`

`````java
package com.senior.payplay.observer;

import java.time.Instant;

/**
 * Proof of a successful payment, issued once by the {@link ReceiptListener}. The receipt number is
 * {@code RCT-} plus the payment number (PAY-000001 gives RCT-000001).
 */
public record Receipt(String receiptNumber, String paymentId, String orderId, long amount, String currency,
                      String provider, Instant issuedAt) {
}
`````

## `src/main/java/com/senior/payplay/observer/ReceiptListener.java`

`````java
package com.senior.payplay.observer;

import com.senior.payplay.domain.Payment;
import com.senior.payplay.domain.PaymentStatus;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Issues exactly one {@link Receipt} per payment, on the first {@code payment.state_changed} event whose
 * detail ({@code FROM->TO via TRIGGER}) has TO = SUCCEEDED. Which trigger got the payment there does not
 * matter: a provider answer, a webhook and a reconciliation all count, and a repeated or duplicate event
 * for the same payment never issues a second receipt (the receipt map is the guard, written with
 * {@code putIfAbsent}).
 *
 * <p>Amount, currency and provider are not part of the event, so the listener asks an optional lookup
 * (payment id to {@link Payment}); without a lookup the receipt carries amount 0, currency INR and
 * provider "unknown". Wire it once with {@link #setPaymentLookup(Function)}. The lookup runs on the
 * publishing thread and must not block.
 */
public final class ReceiptListener implements PaymentListener {

    private final ConcurrentHashMap<String, Receipt> receipts = new ConcurrentHashMap<>();
    private volatile Function<String, Optional<Payment>> lookup = id -> Optional.empty();

    public ReceiptListener() {
        // lookup can be wired later
    }

    public ReceiptListener(Function<String, Optional<Payment>> paymentLookup) {
        setPaymentLookup(paymentLookup);
    }

    /** Wires the source of amount, currency and provider; null restores "no lookup". */
    public void setPaymentLookup(Function<String, Optional<Payment>> paymentLookup) {
        this.lookup = paymentLookup == null ? id -> Optional.empty() : paymentLookup;
    }

    @Override
    public void onEvent(PaymentDomainEvent e) {
        if (e.paymentId() == null || receipts.containsKey(e.paymentId())) {
            return;
        }
        // Strict parse first; the textual fallback keeps a publisher with a slightly different FROM or
        // TRIGGER spelling from silently losing receipts (the TO part is what matters).
        boolean succeeded = e.stateChange().map(c -> c.to() == PaymentStatus.SUCCEEDED)
                .orElseGet(() -> PaymentDomainEvent.PAYMENT_STATE_CHANGED.equals(e.type())
                        && e.detail() != null && e.detail().contains("->SUCCEEDED via "));
        if (!succeeded) {
            return;
        }
        Optional<Payment> payment = lookup.apply(e.paymentId());
        Receipt receipt = new Receipt(
                receiptNumber(e.paymentId()),
                e.paymentId(),
                e.orderId(),
                payment.map(Payment::amount).orElse(0L),
                payment.map(Payment::currency).orElse("INR"),
                payment.map(Payment::provider).orElse("unknown"),
                e.at());
        receipts.putIfAbsent(e.paymentId(), receipt);
    }

    public Optional<Receipt> receipt(String paymentId) {
        return paymentId == null ? Optional.empty() : Optional.ofNullable(receipts.get(paymentId));
    }

    /** Number of receipts issued so far. */
    public int issued() {
        return receipts.size();
    }

    public void clear() {
        receipts.clear();
    }

    private static String receiptNumber(String paymentId) {
        String prefix = "PAY-";
        return "RCT-" + (paymentId.startsWith(prefix) ? paymentId.substring(prefix.length()) : paymentId);
    }
}
`````

## `src/main/java/com/senior/payplay/port/ChargePort.java`

`````java
package com.senior.payplay.port;

/**
 * Interface Segregation: a client that only charges depends on only this method. May block up to the provider's own
 * timeout (the decorator chain bounds it).
 */
public interface ChargePort {

    ProviderResult charge(ProviderCharge charge);
}
`````

## `src/main/java/com/senior/payplay/port/PaymentProvider.java`

`````java
package com.senior.payplay.port;

/**
 * The single abstraction the core depends on (Dependency Inversion): a payment provider is charge + refund + status
 * plus a name and its declared capabilities. Every adapter and every decorator is substitutable for every other one
 * (Liskov; the contract test runs the same expectations against each adapter).
 */
public interface PaymentProvider extends ChargePort, RefundPort, StatusPort {

    String name();

    ProviderCapabilities capabilities();
}
`````

## `src/main/java/com/senior/payplay/port/ProviderCapabilities.java`

`````java
package com.senior.payplay.port;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.provider.fee.FeePolicy;

import java.util.Objects;
import java.util.Set;

/**
 * What a provider can do, declared by the provider itself (Information Expert): the methods it serves, whether its
 * confirmation is asynchronous, and the fee policy that prices a payment. Routing strategies read this, never a
 * provider's name.
 */
public record ProviderCapabilities(Set<PaymentMethod> methods, boolean asynchronous, FeePolicy fee) {

    public ProviderCapabilities {
        Objects.requireNonNull(methods, "methods");
        Objects.requireNonNull(fee, "fee");
        methods = Set.copyOf(methods);
    }
}
`````

## `src/main/java/com/senior/payplay/port/ProviderCharge.java`

`````java
package com.senior.payplay.port;

import com.senior.payplay.domain.PaymentMethod;

/**
 * The gateway's request to charge, independent of any vendor's request shape. Built with {@link #builder()}, whose
 * {@code build()} validates (Builder pattern: an invalid charge cannot exist).
 *
 * <p>{@code toString} masks the instrument so that a log line never carries it.</p>
 */
public record ProviderCharge(String merchantRef, long amount, String currency, PaymentMethod method, String instrument) {

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public String toString() {
        return "ProviderCharge[merchantRef=" + merchantRef + ", amount=" + amount + ", currency=" + currency
                + ", method=" + method + ", instrument=***]";
    }

    /** Fluent builder with a validating {@link #build()}. */
    public static final class Builder {
        private String merchantRef;
        private long amount;
        private String currency;
        private PaymentMethod method;
        private String instrument;

        private Builder() {
        }

        public Builder merchantRef(String merchantRef) {
            this.merchantRef = merchantRef;
            return this;
        }

        public Builder amount(long amount) {
            this.amount = amount;
            return this;
        }

        public Builder currency(String currency) {
            this.currency = currency;
            return this;
        }

        public Builder method(PaymentMethod method) {
            this.method = method;
            return this;
        }

        public Builder instrument(String instrument) {
            this.instrument = instrument;
            return this;
        }

        /**
         * Validates and builds.
         *
         * @throws IllegalArgumentException when a field is missing or the amount is not positive
         */
        public ProviderCharge build() {
            if (merchantRef == null || merchantRef.isBlank()) {
                throw new IllegalArgumentException("merchantRef is required");
            }
            if (amount <= 0) {
                throw new IllegalArgumentException("amount must be positive");
            }
            if (currency == null || currency.isBlank()) {
                throw new IllegalArgumentException("currency is required");
            }
            if (method == null) {
                throw new IllegalArgumentException("method is required");
            }
            if (instrument == null || instrument.isBlank()) {
                throw new IllegalArgumentException("instrument is required");
            }
            return new ProviderCharge(merchantRef, amount, currency, method, instrument);
        }
    }
}
`````

## `src/main/java/com/senior/payplay/port/ProviderCodes.java`

`````java
package com.senior.payplay.port;

/**
 * The result codes and message texts that the provider layer (adapters and decorators) hands to the core.
 *
 * <p>Principle: one place per code and per message text (a constant), so an adapter, a decorator and a test can never
 * disagree about the spelling of {@code provider_timeout}. The codes travel in {@link ProviderResult#code()} and end up
 * as the payment's {@code failureCode}; the texts never contain an instrument, a class name or a stack trace.</p>
 */
public final class ProviderCodes {

    /** The provider could not be reached at all: certainly nothing was processed (safe to fail over). */
    public static final String PROVIDER_DOWN = "provider_down";
    /** The provider did not answer in time: the charge may or may not exist (never fail over). */
    public static final String PROVIDER_TIMEOUT = "provider_timeout";
    /** The provider failed in an unexpected way: ambiguous, treated as unknown. */
    public static final String PROVIDER_ERROR = "provider_error";
    /** The calling thread was interrupted while it waited for the provider. */
    public static final String PROVIDER_INTERRUPTED = "provider_interrupted";
    /** The call could not even be submitted because the provider layer was already closed. */
    public static final String PROVIDER_CLOSED = "provider_closed";
    /** A refund referred to a merchant reference the vendor never charged. */
    public static final String UNKNOWN_CHARGE = "unknown_charge";
    /** A status query found no record at the vendor. */
    public static final String NO_RECORD = "no_record";
    /** The adapter does not serve this payment method. */
    public static final String UNSUPPORTED_METHOD = "unsupported_method";
    /** The vendor refused the instrument as malformed. */
    public static final String INVALID_INSTRUMENT = "invalid_instrument";

    public static final String MSG_DOWN = "The provider could not be reached; nothing was processed.";
    public static final String MSG_DOWN_QUERY = "The provider could not be reached; its answer is not known.";
    public static final String MSG_TIMEOUT = "The provider did not answer in time; the outcome is unknown.";
    public static final String MSG_ERROR = "The provider failed in an unexpected way; the outcome is unknown.";
    public static final String MSG_INTERRUPTED = "The wait for the provider was interrupted; the outcome is unknown.";
    public static final String MSG_CLOSED = "The provider layer is shut down; nothing was processed.";
    public static final String MSG_UNKNOWN_CHARGE = "The provider has no charge for this reference.";
    public static final String MSG_NO_RECORD = "The provider has no record for this reference.";
    public static final String MSG_UNSUPPORTED_METHOD = "The provider does not serve this payment method.";
    public static final String MSG_INVALID_INSTRUMENT = "The provider refused the instrument.";

    private ProviderCodes() {
    }
}
`````

## `src/main/java/com/senior/payplay/port/ProviderRefund.java`

`````java
package com.senior.payplay.port;

/**
 * The gateway's request to refund part or all of a charge. {@code merchantRef} is the payment id that was charged,
 * {@code refundRef} the refund id (vendors dedupe refunds by it), {@code amount} minor units.
 */
public record ProviderRefund(String merchantRef, String refundRef, long amount) {
}
`````

## `src/main/java/com/senior/payplay/port/ProviderResult.java`

`````java
package com.senior.payplay.port;

import java.util.Objects;

/**
 * What a provider answered, in the gateway's own vocabulary (Protected Variations: the core never sees a vendor's
 * response codes, status strings or exceptions).
 *
 * <p>The five outcomes carry the decision the core needs: money moved, a definitive no, accepted for asynchronous
 * confirmation, "certainly nothing happened" (safe to fail over) and "ambiguous" (never fail over: a second provider
 * could charge twice). Strings are never null: absent values are the empty string.</p>
 */
public record ProviderResult(Outcome outcome, String vendorRef, String code, String message) {

    /** The five things a provider call can end in. */
    public enum Outcome {
        /** Money moved. */
        APPROVED,
        /** A definitive business "no". */
        DECLINED,
        /** Accepted for asynchronous confirmation: the result arrives by webhook or is found by reconciliation. */
        ACCEPTED_PENDING,
        /** The provider certainly did nothing (safe to fail over). */
        NOT_PROCESSED,
        /** Ambiguous, for example a timeout: the charge may exist. */
        UNKNOWN
    }

    public ProviderResult {
        Objects.requireNonNull(outcome, "outcome");
        vendorRef = vendorRef == null ? "" : vendorRef;
        code = code == null ? "" : code;
        message = message == null ? "" : message;
    }

    public static ProviderResult approved(String vendorRef) {
        return new ProviderResult(Outcome.APPROVED, vendorRef, "approved", "Approved by the provider.");
    }

    public static ProviderResult declined(String code, String message) {
        return new ProviderResult(Outcome.DECLINED, "", code, message);
    }

    public static ProviderResult pending(String vendorRef) {
        return new ProviderResult(Outcome.ACCEPTED_PENDING, vendorRef, "accepted_pending",
                "Accepted by the provider; the confirmation is asynchronous.");
    }

    public static ProviderResult notProcessed(String code, String message) {
        return new ProviderResult(Outcome.NOT_PROCESSED, "", code, message);
    }

    public static ProviderResult unknown(String code, String message) {
        return new ProviderResult(Outcome.UNKNOWN, "", code, message);
    }
}
`````

## `src/main/java/com/senior/payplay/port/RefundPort.java`

`````java
package com.senior.payplay.port;

/** Interface Segregation: the refund capability on its own. */
public interface RefundPort {

    ProviderResult refund(ProviderRefund refund);
}
`````

## `src/main/java/com/senior/payplay/port/StatusPort.java`

`````java
package com.senior.payplay.port;

/**
 * Interface Segregation: the read-only status query that reconciliation uses.
 *
 * <p>Answers APPROVED, DECLINED, ACCEPTED_PENDING, NOT_PROCESSED (the vendor has no record) or UNKNOWN (the vendor
 * could not be asked, so nothing may be concluded).</p>
 */
public interface StatusPort {

    ProviderResult queryStatus(String merchantRef);
}
`````

## `src/main/java/com/senior/payplay/provider/AbstractProviderAdapter.java`

`````java
package com.senior.payplay.provider;

import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.port.ProviderCapabilities;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderCodes;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;

import java.util.Objects;
import java.util.Optional;

/**
 * Template Method plus Adapter. The skeleton of every provider call is fixed here and is {@code final}, so no adapter
 * can skip a step or translate failures differently from its siblings (Liskov: every adapter behaves the same way
 * towards the core):
 *
 * <pre>
 *   charge:       validate -> toVendorRequest -> callVendor -> translate -> afterTranslate
 *   refund:       executeRefund            (vendor call and translation, one hook)
 *   queryStatus:  executeQuery             (vendor call and translation, one hook)
 *   any RuntimeException: connection failure -> NOT_PROCESSED provider_down (charge, refund)
 *                                              -> UNKNOWN provider_down (query: nothing may be concluded)
 *                         anything else      -> UNKNOWN provider_error
 * </pre>
 *
 * <p>A concrete adapter implements only the vendor-specific hooks. {@code Q} is the vendor's request type and {@code R}
 * its response type of the charge call; the vendor's own shapes never leave the adapter.</p>
 */
public abstract class AbstractProviderAdapter<Q, R> implements PaymentProvider {

    private final String name;
    private final ProviderCapabilities capabilities;

    protected AbstractProviderAdapter(String name, ProviderCapabilities capabilities) {
        this.name = Objects.requireNonNull(name, "name");
        this.capabilities = Objects.requireNonNull(capabilities, "capabilities");
    }

    @Override
    public final String name() {
        return name;
    }

    @Override
    public final ProviderCapabilities capabilities() {
        return capabilities;
    }

    @Override
    public final ProviderResult charge(ProviderCharge charge) {
        Objects.requireNonNull(charge, "charge");
        Optional<ProviderResult> invalid = validate(charge);
        if (invalid.isPresent()) {
            return invalid.get();
        }
        try {
            Q request = toVendorRequest(charge);
            R response = callVendor(request);
            ProviderResult translated = translate(charge, response);
            return afterTranslate(charge, translated);
        } catch (RuntimeException e) {
            return failure(e, false);
        }
    }

    @Override
    public final ProviderResult refund(ProviderRefund refund) {
        Objects.requireNonNull(refund, "refund");
        try {
            return executeRefund(refund);
        } catch (RuntimeException e) {
            return failure(e, false);
        }
    }

    @Override
    public final ProviderResult queryStatus(String merchantRef) {
        Objects.requireNonNull(merchantRef, "merchantRef");
        try {
            return executeQuery(merchantRef);
        } catch (RuntimeException e) {
            return failure(e, true);
        }
    }

    /** Hook: reject a charge this adapter cannot serve. The default checks the declared payment methods. */
    protected Optional<ProviderResult> validate(ProviderCharge charge) {
        if (!capabilities.methods().contains(charge.method())) {
            return Optional.of(ProviderResult.notProcessed(ProviderCodes.UNSUPPORTED_METHOD,
                    ProviderCodes.MSG_UNSUPPORTED_METHOD));
        }
        return Optional.empty();
    }

    /** Hook: the gateway's charge as the vendor's own request. */
    protected abstract Q toVendorRequest(ProviderCharge charge);

    /** Hook: the one vendor call. May throw the vendor's own exceptions. */
    protected abstract R callVendor(Q request);

    /** Hook: the vendor's response as the gateway's result. */
    protected abstract ProviderResult translate(ProviderCharge charge, R response);

    /** Hook with a default: a last chance to enrich or log the translated result. */
    protected ProviderResult afterTranslate(ProviderCharge charge, ProviderResult translated) {
        return translated;
    }

    /** Hook: vendor refund call plus translation. */
    protected abstract ProviderResult executeRefund(ProviderRefund refund);

    /** Hook: vendor status call plus translation (APPROVED, DECLINED, ACCEPTED_PENDING, NOT_PROCESSED = no record). */
    protected abstract ProviderResult executeQuery(String merchantRef);

    /** Hook: true when the exception is the vendor's own "cannot connect" failure (nothing was processed). */
    protected abstract boolean isConnectionFailure(RuntimeException e);

    private ProviderResult failure(RuntimeException e, boolean readOnly) {
        if (isConnectionFailure(e)) {
            return readOnly
                    ? ProviderResult.unknown(ProviderCodes.PROVIDER_DOWN, ProviderCodes.MSG_DOWN_QUERY)
                    : ProviderResult.notProcessed(ProviderCodes.PROVIDER_DOWN, ProviderCodes.MSG_DOWN);
        }
        return ProviderResult.unknown(ProviderCodes.PROVIDER_ERROR, ProviderCodes.MSG_ERROR);
    }

    @Override
    public String toString() {
        return "ProviderAdapter[" + name + "]";
    }
}
`````

## `src/main/java/com/senior/payplay/provider/CardCoAdapter.java`

`````java
package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.ProviderCapabilities;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderCodes;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;
import com.senior.payplay.provider.fee.PercentFee;
import com.senior.payplay.provider.vendor.CardCoClient;
import com.senior.payplay.provider.vendor.CardCoRefundRequest;
import com.senior.payplay.provider.vendor.CardCoRequest;
import com.senior.payplay.provider.vendor.CardCoResponse;
import com.senior.payplay.provider.vendor.CardCoUnavailableException;

import java.util.Objects;
import java.util.Set;

/**
 * Adapter for CardCo: translates the gateway's charge into CardCo's request and CardCo's two character response codes
 * ({@code 00}, {@code 51}, {@code 25}, {@code 91}) into {@link ProviderResult}s. Synchronous, 2 percent fee.
 */
public final class CardCoAdapter extends AbstractProviderAdapter<CardCoRequest, CardCoResponse> {

    private final CardCoClient client;

    public CardCoAdapter(CardCoClient client) {
        super("cardco", new ProviderCapabilities(Set.of(PaymentMethod.CARD), false, new PercentFee(200)));
        this.client = Objects.requireNonNull(client, "client");
    }

    @Override
    protected CardCoRequest toVendorRequest(ProviderCharge charge) {
        return new CardCoRequest(charge.merchantRef(), charge.amount(), charge.currency(), charge.instrument());
    }

    @Override
    protected CardCoResponse callVendor(CardCoRequest request) {
        return client.authorizeAndCapture(request);
    }

    @Override
    protected ProviderResult translate(ProviderCharge charge, CardCoResponse response) {
        return switch (response.code()) {
            case CardCoResponse.APPROVED -> ProviderResult.approved(response.authId());
            case CardCoResponse.ISSUER_TIMEOUT ->
                    ProviderResult.unknown(ProviderCodes.PROVIDER_TIMEOUT, ProviderCodes.MSG_TIMEOUT);
            case CardCoResponse.INVALID_CARD ->
                    ProviderResult.declined(ProviderCodes.INVALID_INSTRUMENT, ProviderCodes.MSG_INVALID_INSTRUMENT);
            default -> ProviderResult.declined(response.reason(), "Declined by the card processor.");
        };
    }

    @Override
    protected ProviderResult executeRefund(ProviderRefund refund) {
        CardCoResponse response = client.refund(
                new CardCoRefundRequest(refund.merchantRef(), refund.refundRef(), refund.amount()));
        return switch (response.code()) {
            case CardCoResponse.APPROVED -> ProviderResult.approved(response.authId());
            case CardCoResponse.UNKNOWN_TRANSACTION ->
                    ProviderResult.declined(ProviderCodes.UNKNOWN_CHARGE, ProviderCodes.MSG_UNKNOWN_CHARGE);
            default -> ProviderResult.declined(response.reason(), "Refund declined by the card processor.");
        };
    }

    @Override
    protected ProviderResult executeQuery(String merchantRef) {
        CardCoResponse response = client.lookup(merchantRef);
        return switch (response.code()) {
            case CardCoResponse.APPROVED -> ProviderResult.approved(response.authId());
            case CardCoResponse.DECLINED -> ProviderResult.declined(response.reason(), "Declined by the card processor.");
            case CardCoResponse.UNKNOWN_TRANSACTION ->
                    ProviderResult.notProcessed(ProviderCodes.NO_RECORD, ProviderCodes.MSG_NO_RECORD);
            default -> ProviderResult.unknown(ProviderCodes.PROVIDER_ERROR, ProviderCodes.MSG_ERROR);
        };
    }

    @Override
    protected boolean isConnectionFailure(RuntimeException e) {
        return e instanceof CardCoUnavailableException;
    }
}
`````

## `src/main/java/com/senior/payplay/provider/CardCoBlueprint.java`

`````java
package com.senior.payplay.provider;

import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.vendor.VendorSimulators;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.Objects;

/** Factory recipe for the {@code cardco} provider; found by component scan (Open/Closed). */
@Component
public final class CardCoBlueprint implements ProviderBlueprint {

    public static final String NAME = "cardco";

    private final VendorSimulators vendors;

    public CardCoBlueprint(VendorSimulators vendors) {
        this.vendors = Objects.requireNonNull(vendors, "vendors");
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public PaymentProvider create(Clock clock) {
        return new CardCoAdapter(vendors.cardCo());
    }
}
`````

## `src/main/java/com/senior/payplay/provider/ProviderBlueprint.java`

`````java
package com.senior.payplay.provider;

import com.senior.payplay.port.PaymentProvider;

import java.time.Clock;

/**
 * Factory (Open/Closed): a recipe for one provider. Each provider ships its own blueprint as a Spring component, the
 * {@link ProviderFactory} discovers them all through the injected list and builds the enabled ones by name. Adding a
 * provider means adding a blueprint and an adapter; no existing production class changes.
 */
public interface ProviderBlueprint {

    /** The provider's unique name, for example {@code cardco}; it must equal {@code create(clock).name()}. */
    String name();

    /** Creates the bare provider (an adapter); the factory wraps it in the decorators. */
    PaymentProvider create(Clock clock);
}
`````

## `src/main/java/com/senior/payplay/provider/ProviderFactory.java`

`````java
package com.senior.payplay.provider;

import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.decorator.MeteredProvider;
import com.senior.payplay.provider.decorator.ProviderMetrics;
import com.senior.payplay.provider.decorator.TimeoutGuardProvider;

import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Factory plus Decorator assembly. Knows only {@link ProviderBlueprint}s (never a concrete adapter), so a new provider
 * needs no change here (Open/Closed). Every provider it builds is {@code Metered(TimeoutGuard(adapter))}.
 *
 * <p>The factory owns the virtual-thread executor that the timeout guards run on; {@link #close()} shuts it down
 * (Spring calls it as the bean's destroy method).</p>
 */
public final class ProviderFactory implements AutoCloseable {

    private final Map<String, ProviderBlueprint> blueprints = new TreeMap<>();
    private final ProviderMetrics metrics;
    private final Clock clock;
    private final long timeoutMs;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public ProviderFactory(List<ProviderBlueprint> blueprints, ProviderMetrics metrics, Clock clock, long timeoutMs) {
        Objects.requireNonNull(blueprints, "blueprints");
        this.metrics = Objects.requireNonNull(metrics, "metrics");
        this.clock = Objects.requireNonNull(clock, "clock");
        if (timeoutMs < 1) {
            throw new IllegalArgumentException("timeoutMs must be at least 1");
        }
        this.timeoutMs = timeoutMs;
        for (ProviderBlueprint blueprint : blueprints) {
            if (this.blueprints.put(blueprint.name(), blueprint) != null) {
                throw new IllegalArgumentException("duplicate provider blueprint: " + blueprint.name());
            }
        }
    }

    /**
     * Builds the enabled providers.
     *
     * @throws IllegalArgumentException for an unknown name, or when a blueprint creates a provider whose name differs
     *                                  from the blueprint's name
     */
    public ProviderRegistry build(List<String> enabledNames) {
        Objects.requireNonNull(enabledNames, "enabledNames");
        Set<String> names = new LinkedHashSet<>(enabledNames); // a name listed twice is built once
        List<PaymentProvider> built = new ArrayList<>();
        for (String name : names) {
            ProviderBlueprint blueprint = name == null ? null : blueprints.get(name);
            if (blueprint == null) {
                throw new IllegalArgumentException("unknown provider: " + name + "; available: " + availableNames());
            }
            PaymentProvider adapter = blueprint.create(clock);
            if (!blueprint.name().equals(adapter.name())) {
                throw new IllegalArgumentException("blueprint " + blueprint.name() + " created a provider named "
                        + adapter.name());
            }
            built.add(new MeteredProvider(new TimeoutGuardProvider(adapter, executor, timeoutMs), metrics));
        }
        return new ProviderRegistry(built);
    }

    /** The names of every known blueprint, ascending. */
    public List<String> availableNames() {
        return List.copyOf(blueprints.keySet());
    }

    /** Stops the guard executor: calls still running are interrupted. Idempotent. */
    @Override
    public void close() {
        executor.shutdownNow();
        try {
            executor.awaitTermination(2, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
`````

## `src/main/java/com/senior/payplay/provider/ProviderRegistry.java`

`````java
package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.PaymentProvider;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * The providers that are enabled in this run, looked up by name or by the payment method they serve. Immutable and
 * ordered ascending by name, so every routing decision that depends on order is reproducible.
 */
public final class ProviderRegistry {

    private final List<PaymentProvider> providers;

    public ProviderRegistry(List<PaymentProvider> providers) {
        Objects.requireNonNull(providers, "providers");
        List<PaymentProvider> sorted = new ArrayList<>(providers);
        sorted.sort(Comparator.comparing(PaymentProvider::name));
        Set<String> seen = new HashSet<>();
        for (PaymentProvider provider : sorted) {
            if (!seen.add(provider.name())) {
                throw new IllegalArgumentException("duplicate provider name: " + provider.name());
            }
        }
        this.providers = List.copyOf(sorted);
    }

    public Optional<PaymentProvider> find(String name) {
        if (name == null) {
            return Optional.empty();
        }
        return providers.stream().filter(p -> p.name().equals(name)).findFirst();
    }

    /** All providers, ascending by name. */
    public List<PaymentProvider> all() {
        return providers;
    }

    /** The providers that serve {@code method}, ascending by name. */
    public List<PaymentProvider> supporting(PaymentMethod method) {
        return providers.stream().filter(p -> p.capabilities().methods().contains(method)).toList();
    }
}
`````

## `src/main/java/com/senior/payplay/provider/UpiNetAdapter.java`

`````java
package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.ProviderCapabilities;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderCodes;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;
import com.senior.payplay.provider.fee.FlatFee;
import com.senior.payplay.provider.vendor.UpiCollectRequest;
import com.senior.payplay.provider.vendor.UpiNetGateway;
import com.senior.payplay.provider.vendor.UpiNetUnreachableException;

import java.util.Objects;
import java.util.Set;

/**
 * Adapter for UpiNet, the asynchronous provider: the vendor answers {@code ACCEPTED} to a collect request and
 * confirms later by webhook, so a charge translates to {@code ACCEPTED_PENDING}. Status strings (PENDING, SUCCESS,
 * FAILED, UNKNOWN_REF) translate to the matching outcomes. No fee.
 */
public final class UpiNetAdapter extends AbstractProviderAdapter<UpiCollectRequest, String> {

    private static final String DECLINED_BY_PAYER = "declined_by_payer";

    private final UpiNetGateway gateway;

    public UpiNetAdapter(UpiNetGateway gateway) {
        super("upinet", new ProviderCapabilities(Set.of(PaymentMethod.UPI), true, new FlatFee(0)));
        this.gateway = Objects.requireNonNull(gateway, "gateway");
    }

    @Override
    protected UpiCollectRequest toVendorRequest(ProviderCharge charge) {
        return new UpiCollectRequest(charge.merchantRef(), charge.amount(), charge.instrument());
    }

    @Override
    protected String callVendor(UpiCollectRequest request) {
        return gateway.collect(request);
    }

    @Override
    protected ProviderResult translate(ProviderCharge charge, String response) {
        return switch (response) {
            case UpiNetGateway.ACCEPTED -> ProviderResult.pending(charge.merchantRef());
            case UpiNetGateway.REJECTED ->
                    ProviderResult.declined(ProviderCodes.INVALID_INSTRUMENT, ProviderCodes.MSG_INVALID_INSTRUMENT);
            default -> ProviderResult.unknown(ProviderCodes.PROVIDER_ERROR, ProviderCodes.MSG_ERROR);
        };
    }

    @Override
    protected ProviderResult executeRefund(ProviderRefund refund) {
        String response = gateway.reverse(refund.merchantRef(), refund.refundRef(), refund.amount());
        return switch (response) {
            case UpiNetGateway.REVERSED -> ProviderResult.approved(refund.refundRef());
            case UpiNetGateway.UNKNOWN_REF ->
                    ProviderResult.declined(ProviderCodes.UNKNOWN_CHARGE, ProviderCodes.MSG_UNKNOWN_CHARGE);
            default -> ProviderResult.unknown(ProviderCodes.PROVIDER_ERROR, ProviderCodes.MSG_ERROR);
        };
    }

    @Override
    protected ProviderResult executeQuery(String merchantRef) {
        String response = gateway.status(merchantRef);
        return switch (response) {
            case UpiNetGateway.PENDING -> ProviderResult.pending(merchantRef);
            case UpiNetGateway.SUCCESS -> ProviderResult.approved(merchantRef);
            case UpiNetGateway.FAILED -> ProviderResult.declined(DECLINED_BY_PAYER, "The payer declined the request.");
            case UpiNetGateway.UNKNOWN_REF ->
                    ProviderResult.notProcessed(ProviderCodes.NO_RECORD, ProviderCodes.MSG_NO_RECORD);
            default -> ProviderResult.unknown(ProviderCodes.PROVIDER_ERROR, ProviderCodes.MSG_ERROR);
        };
    }

    @Override
    protected boolean isConnectionFailure(RuntimeException e) {
        return e instanceof UpiNetUnreachableException;
    }
}
`````

## `src/main/java/com/senior/payplay/provider/UpiNetBlueprint.java`

`````java
package com.senior.payplay.provider;

import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.vendor.VendorSimulators;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.Objects;

/** Factory recipe for the {@code upinet} provider; found by component scan (Open/Closed). */
@Component
public final class UpiNetBlueprint implements ProviderBlueprint {

    public static final String NAME = "upinet";

    private final VendorSimulators vendors;

    public UpiNetBlueprint(VendorSimulators vendors) {
        this.vendors = Objects.requireNonNull(vendors, "vendors");
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public PaymentProvider create(Clock clock) {
        return new UpiNetAdapter(vendors.upiNet());
    }
}
`````

## `src/main/java/com/senior/payplay/provider/WalletlyAdapter.java`

`````java
package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.ProviderCapabilities;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderCodes;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;
import com.senior.payplay.provider.fee.PercentFee;
import com.senior.payplay.provider.vendor.WalletDebit;
import com.senior.payplay.provider.vendor.WalletDebitResult;
import com.senior.payplay.provider.vendor.WalletRefundResult;
import com.senior.payplay.provider.vendor.WalletlyApi;
import com.senior.payplay.provider.vendor.WalletlyDownException;

import java.util.Objects;
import java.util.Set;

/**
 * Adapter for Walletly: a result object or a {@link WalletlyDownException} becomes a {@link ProviderResult}. Walletly
 * is NOT idempotent, so this adapter cannot (and must not pretend to) deduplicate: the gateway's own idempotency has to
 * guarantee one call per payment. Synchronous, 1 percent fee.
 */
public final class WalletlyAdapter extends AbstractProviderAdapter<WalletDebit, WalletDebitResult> {

    private static final String TIMEOUT_CODE = "timeout";

    private final WalletlyApi api;

    public WalletlyAdapter(WalletlyApi api) {
        super("walletly", new ProviderCapabilities(Set.of(PaymentMethod.WALLET), false, new PercentFee(100)));
        this.api = Objects.requireNonNull(api, "api");
    }

    @Override
    protected WalletDebit toVendorRequest(ProviderCharge charge) {
        return new WalletDebit(charge.merchantRef(), charge.amount(), charge.instrument());
    }

    @Override
    protected WalletDebitResult callVendor(WalletDebit request) {
        return api.debit(request);
    }

    @Override
    protected ProviderResult translate(ProviderCharge charge, WalletDebitResult response) {
        if (response.ok()) {
            return ProviderResult.approved(response.txnId());
        }
        if (TIMEOUT_CODE.equals(response.errorCode())) {
            return ProviderResult.unknown(ProviderCodes.PROVIDER_TIMEOUT, ProviderCodes.MSG_TIMEOUT);
        }
        if ("invalid_wallet".equals(response.errorCode())) {
            return ProviderResult.declined(ProviderCodes.INVALID_INSTRUMENT, ProviderCodes.MSG_INVALID_INSTRUMENT);
        }
        return ProviderResult.declined(response.errorCode(), "Declined by the wallet.");
    }

    @Override
    protected ProviderResult executeRefund(ProviderRefund refund) {
        WalletRefundResult result = api.refund(refund.merchantRef(), refund.refundRef(), refund.amount());
        if (result.done()) {
            return ProviderResult.approved(result.refundTxnId());
        }
        if ("unknown_charge".equals(result.errorCode())) {
            return ProviderResult.declined(ProviderCodes.UNKNOWN_CHARGE, ProviderCodes.MSG_UNKNOWN_CHARGE);
        }
        return ProviderResult.declined(result.errorCode(), "Refund declined by the wallet.");
    }

    @Override
    protected ProviderResult executeQuery(String merchantRef) {
        String state = api.txnState(merchantRef);
        return switch (state) {
            case WalletlyApi.STATE_DEBITED -> ProviderResult.approved(merchantRef);
            case WalletlyApi.STATE_REFUSED -> ProviderResult.declined("refused", "Declined by the wallet.");
            case WalletlyApi.STATE_NONE ->
                    ProviderResult.notProcessed(ProviderCodes.NO_RECORD, ProviderCodes.MSG_NO_RECORD);
            default -> ProviderResult.unknown(ProviderCodes.PROVIDER_ERROR, ProviderCodes.MSG_ERROR);
        };
    }

    @Override
    protected boolean isConnectionFailure(RuntimeException e) {
        return e instanceof WalletlyDownException;
    }
}
`````

## `src/main/java/com/senior/payplay/provider/WalletlyBlueprint.java`

`````java
package com.senior.payplay.provider;

import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.vendor.VendorSimulators;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.Objects;

/** Factory recipe for the {@code walletly} provider; found by component scan (Open/Closed). */
@Component
public final class WalletlyBlueprint implements ProviderBlueprint {

    public static final String NAME = "walletly";

    private final VendorSimulators vendors;

    public WalletlyBlueprint(VendorSimulators vendors) {
        this.vendors = Objects.requireNonNull(vendors, "vendors");
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public PaymentProvider create(Clock clock) {
        return new WalletlyAdapter(vendors.walletly());
    }
}
`````

## `src/main/java/com/senior/payplay/provider/WebhookEmitter.java`

`````java
package com.senior.payplay.provider;

/**
 * The seam through which an asynchronous vendor simulation delivers its confirmation (Dependency Inversion: the
 * simulator knows only this interface, the web layer implements it by signing the body and calling the facade).
 * Called from the simulator's scheduler thread; an implementation must not block for long.
 */
public interface WebhookEmitter {

    /**
     * @param providerName the vendor's name, for example {@code upinet}
     * @param jsonBody     {@code {"eventId":"...","merchantRef":"...","event":"..."}}
     */
    void emit(String providerName, String jsonBody);
}
`````

## `src/main/java/com/senior/payplay/provider/ZenPayAdapter.java`

`````java
package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.ProviderCapabilities;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderCodes;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;
import com.senior.payplay.provider.fee.FlatFee;
import com.senior.payplay.provider.vendor.ZenPayClient;
import com.senior.payplay.provider.vendor.ZenPayConnectionException;
import com.senior.payplay.provider.vendor.ZenPayOrder;
import com.senior.payplay.provider.vendor.ZenPayRefundOrder;
import com.senior.payplay.provider.vendor.ZenPayResult;

import java.util.Objects;
import java.util.Set;

/**
 * Adapter for ZenPay, the "new provider" of the add-a-provider scenario: result objects with status words
 * ({@code PAID}, {@code REJECTED}, {@code TIMEOUT}) become {@link ProviderResult}s. Cards, flat fee of 1000 minor
 * units, synchronous.
 */
public final class ZenPayAdapter extends AbstractProviderAdapter<ZenPayOrder, ZenPayResult> {

    private final ZenPayClient client;

    public ZenPayAdapter(ZenPayClient client) {
        super("zenpay", new ProviderCapabilities(Set.of(PaymentMethod.CARD), false, new FlatFee(1000)));
        this.client = Objects.requireNonNull(client, "client");
    }

    @Override
    protected ZenPayOrder toVendorRequest(ProviderCharge charge) {
        return new ZenPayOrder(charge.merchantRef(), charge.amount(), charge.instrument());
    }

    @Override
    protected ZenPayResult callVendor(ZenPayOrder request) {
        return client.pay(request);
    }

    @Override
    protected ProviderResult translate(ProviderCharge charge, ZenPayResult response) {
        return switch (response.status()) {
            case ZenPayResult.PAID -> ProviderResult.approved(response.receiptId());
            case ZenPayResult.TIMEOUT ->
                    ProviderResult.unknown(ProviderCodes.PROVIDER_TIMEOUT, ProviderCodes.MSG_TIMEOUT);
            case ZenPayResult.REJECTED -> "invalid_payer".equals(response.reason())
                    ? ProviderResult.declined(ProviderCodes.INVALID_INSTRUMENT, ProviderCodes.MSG_INVALID_INSTRUMENT)
                    : ProviderResult.declined(response.reason(), "Rejected by the payment processor.");
            default -> ProviderResult.unknown(ProviderCodes.PROVIDER_ERROR, ProviderCodes.MSG_ERROR);
        };
    }

    @Override
    protected ProviderResult executeRefund(ProviderRefund refund) {
        ZenPayResult result = client.refund(
                new ZenPayRefundOrder(refund.merchantRef(), refund.refundRef(), refund.amount()));
        return switch (result.status()) {
            case ZenPayResult.REFUNDED -> ProviderResult.approved(result.receiptId());
            case ZenPayResult.REJECTED -> "unknown_charge".equals(result.reason())
                    ? ProviderResult.declined(ProviderCodes.UNKNOWN_CHARGE, ProviderCodes.MSG_UNKNOWN_CHARGE)
                    : ProviderResult.declined(result.reason(), "Refund rejected by the payment processor.");
            default -> ProviderResult.unknown(ProviderCodes.PROVIDER_ERROR, ProviderCodes.MSG_ERROR);
        };
    }

    @Override
    protected ProviderResult executeQuery(String merchantRef) {
        ZenPayResult result = client.find(merchantRef);
        return switch (result.status()) {
            case ZenPayResult.PAID -> ProviderResult.approved(result.receiptId());
            case ZenPayResult.REJECTED -> ProviderResult.declined(result.reason(), "Rejected by the payment processor.");
            case ZenPayResult.NOT_FOUND ->
                    ProviderResult.notProcessed(ProviderCodes.NO_RECORD, ProviderCodes.MSG_NO_RECORD);
            default -> ProviderResult.unknown(ProviderCodes.PROVIDER_ERROR, ProviderCodes.MSG_ERROR);
        };
    }

    @Override
    protected boolean isConnectionFailure(RuntimeException e) {
        return e instanceof ZenPayConnectionException;
    }
}
`````

## `src/main/java/com/senior/payplay/provider/ZenPayBlueprint.java`

`````java
package com.senior.payplay.provider;

import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.vendor.VendorSimulators;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.Objects;

/**
 * Factory recipe for the {@code zenpay} provider. Always discovered, but only built when {@code zenpay} is listed in
 * {@code payplay.providers.enabled}: adding it to a running configuration changes no core class (Open/Closed).
 */
@Component
public final class ZenPayBlueprint implements ProviderBlueprint {

    public static final String NAME = "zenpay";

    private final VendorSimulators vendors;

    public ZenPayBlueprint(VendorSimulators vendors) {
        this.vendors = Objects.requireNonNull(vendors, "vendors");
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public PaymentProvider create(Clock clock) {
        return new ZenPayAdapter(vendors.zenPay());
    }
}
`````

## `src/main/java/com/senior/payplay/provider/decorator/MeteredProvider.java`

`````java
package com.senior.payplay.provider.decorator;

import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.port.ProviderCapabilities;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Decorator that counts every call and its outcome in {@link ProviderMetrics}. It changes no result. A call that ends in
 * an exception is counted as {@code UNKNOWN} (its outcome is not known) and the exception is rethrown.
 */
public final class MeteredProvider implements PaymentProvider {

    private final PaymentProvider delegate;
    private final ProviderMetrics metrics;

    public MeteredProvider(PaymentProvider delegate, ProviderMetrics metrics) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.metrics = Objects.requireNonNull(metrics, "metrics");
    }

    @Override
    public String name() {
        return delegate.name();
    }

    @Override
    public ProviderCapabilities capabilities() {
        return delegate.capabilities();
    }

    @Override
    public ProviderResult charge(ProviderCharge charge) {
        return measured(ProviderMetrics.OP_CHARGE, () -> delegate.charge(charge));
    }

    @Override
    public ProviderResult refund(ProviderRefund refund) {
        return measured(ProviderMetrics.OP_REFUND, () -> delegate.refund(refund));
    }

    @Override
    public ProviderResult queryStatus(String merchantRef) {
        return measured(ProviderMetrics.OP_QUERY, () -> delegate.queryStatus(merchantRef));
    }

    private ProviderResult measured(String operation, Supplier<ProviderResult> call) {
        long start = System.nanoTime();
        ProviderResult.Outcome outcome = ProviderResult.Outcome.UNKNOWN;
        try {
            ProviderResult result = call.get();
            if (result != null) {
                outcome = result.outcome();
            }
            return result;
        } finally {
            metrics.record(delegate.name(), operation, outcome, System.nanoTime() - start);
        }
    }

    @Override
    public String toString() {
        return "Metered[" + delegate + "]";
    }
}
`````

## `src/main/java/com/senior/payplay/provider/decorator/ProviderMetrics.java`

`````java
package com.senior.payplay.provider.decorator;

import com.senior.payplay.port.ProviderResult;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Thread-safe provider counters (what {@code /lab/stats} shows under {@code providers}).
 *
 * <p>Per provider: {@code calls}, {@code approved}, {@code declined}, {@code pending}, {@code notProcessed},
 * {@code unknown}, {@code charges}, {@code refunds}, {@code queries}. Consistency rule: {@code record} increments the
 * outcome and operation counters first and {@code calls} LAST, and {@code snapshot} reads {@code calls} FIRST, so a
 * reader never sees more calls than outcomes.</p>
 */
public final class ProviderMetrics {

    public static final String OP_CHARGE = "charge";
    public static final String OP_REFUND = "refund";
    public static final String OP_QUERY = "query";

    private static final class Counters {
        final AtomicLong calls = new AtomicLong();
        final AtomicLong approved = new AtomicLong();
        final AtomicLong declined = new AtomicLong();
        final AtomicLong pending = new AtomicLong();
        final AtomicLong notProcessed = new AtomicLong();
        final AtomicLong unknown = new AtomicLong();
        final AtomicLong charges = new AtomicLong();
        final AtomicLong refunds = new AtomicLong();
        final AtomicLong queries = new AtomicLong();
    }

    private final ConcurrentHashMap<String, Counters> byProvider = new ConcurrentHashMap<>();

    public ProviderMetrics() {
    }

    /**
     * Records one finished call.
     *
     * @param operation {@link #OP_CHARGE}, {@link #OP_REFUND} or {@link #OP_QUERY} (another value only counts the
     *                  call and its outcome)
     * @param nanos     the call's duration; accepted for the decorator contract, not aggregated (no latency
     *                  histogram is built in this project)
     */
    public void record(String provider, String operation, ProviderResult.Outcome outcome, long nanos) {
        Objects.requireNonNull(provider, "provider");
        Objects.requireNonNull(operation, "operation");
        Objects.requireNonNull(outcome, "outcome");
        Counters c = byProvider.computeIfAbsent(provider, key -> new Counters());
        switch (operation) {
            case OP_CHARGE -> c.charges.incrementAndGet();
            case OP_REFUND -> c.refunds.incrementAndGet();
            case OP_QUERY -> c.queries.incrementAndGet();
            default -> { }
        }
        switch (outcome) {
            case APPROVED -> c.approved.incrementAndGet();
            case DECLINED -> c.declined.incrementAndGet();
            case ACCEPTED_PENDING -> c.pending.incrementAndGet();
            case NOT_PROCESSED -> c.notProcessed.incrementAndGet();
            case UNKNOWN -> c.unknown.incrementAndGet();
        }
        c.calls.incrementAndGet(); // the total last
    }

    /** provider (ascending) -> counter name -> value. */
    public Map<String, Map<String, Long>> snapshot() {
        Map<String, Map<String, Long>> out = new TreeMap<>();
        for (Map.Entry<String, Counters> entry : byProvider.entrySet()) {
            Counters c = entry.getValue();
            Map<String, Long> values = new LinkedHashMap<>();
            values.put("calls", c.calls.get()); // read first
            values.put("approved", c.approved.get());
            values.put("declined", c.declined.get());
            values.put("pending", c.pending.get());
            values.put("notProcessed", c.notProcessed.get());
            values.put("unknown", c.unknown.get());
            values.put("charges", c.charges.get());
            values.put("refunds", c.refunds.get());
            values.put("queries", c.queries.get());
            out.put(entry.getKey(), Collections.unmodifiableMap(values));
        }
        return Collections.unmodifiableMap(out);
    }

    public void reset() {
        byProvider.clear();
    }
}
`````

## `src/main/java/com/senior/payplay/provider/decorator/TimeoutGuardProvider.java`

`````java
package com.senior.payplay.provider.decorator;

import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.port.ProviderCapabilities;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderCodes;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;

import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Decorator that bounds every provider call. The call runs on an executor thread; the caller waits at most
 * {@code timeoutMs}. On timeout the future is cancelled WITH interrupt (so the vendor's own sleep ends) and the result is
 * {@code UNKNOWN provider_timeout}: the charge may exist at the vendor, which is exactly the situation the explicit
 * UNKNOWN state and reconciliation exist for.
 *
 * <p>The executor is owned by the caller (the {@code ProviderFactory}), not by this decorator. A vendor's "down"
 * exception is translated by the adapter below this decorator, never here; a bug (an unexpected runtime exception that
 * escapes the adapter) is rethrown unchanged.</p>
 */
public final class TimeoutGuardProvider implements PaymentProvider {

    private final PaymentProvider delegate;
    private final ExecutorService executor;
    private final long timeoutMs;

    public TimeoutGuardProvider(PaymentProvider delegate, ExecutorService executor, long timeoutMs) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.executor = Objects.requireNonNull(executor, "executor");
        if (timeoutMs < 1) {
            throw new IllegalArgumentException("timeoutMs must be at least 1");
        }
        this.timeoutMs = timeoutMs;
    }

    @Override
    public String name() {
        return delegate.name();
    }

    @Override
    public ProviderCapabilities capabilities() {
        return delegate.capabilities();
    }

    @Override
    public ProviderResult charge(ProviderCharge charge) {
        return guarded(() -> delegate.charge(charge));
    }

    @Override
    public ProviderResult refund(ProviderRefund refund) {
        return guarded(() -> delegate.refund(refund));
    }

    @Override
    public ProviderResult queryStatus(String merchantRef) {
        return guarded(() -> delegate.queryStatus(merchantRef));
    }

    private ProviderResult guarded(Callable<ProviderResult> call) {
        Future<ProviderResult> future;
        try {
            future = executor.submit(call);
        } catch (RejectedExecutionException e) {
            return ProviderResult.notProcessed(ProviderCodes.PROVIDER_CLOSED, ProviderCodes.MSG_CLOSED);
        }
        try {
            return future.get(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            future.cancel(true); // interrupts the vendor's sleep
            return ProviderResult.unknown(ProviderCodes.PROVIDER_TIMEOUT, ProviderCodes.MSG_TIMEOUT);
        } catch (InterruptedException e) {
            future.cancel(true);
            Thread.currentThread().interrupt(); // never swallow the caller's interrupt
            return ProviderResult.unknown(ProviderCodes.PROVIDER_INTERRUPTED, ProviderCodes.MSG_INTERRUPTED);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException runtime) {
                throw runtime;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw new IllegalStateException("provider call failed", cause);
        }
    }

    @Override
    public String toString() {
        return "TimeoutGuard[" + delegate + "]";
    }
}
`````

## `src/main/java/com/senior/payplay/provider/fee/FeePolicy.java`

`````java
package com.senior.payplay.provider.fee;

/**
 * Strategy: how a provider prices a payment. Integer arithmetic on minor units, rounded down, so a fee is
 * reproducible to the paisa.
 */
public interface FeePolicy {

    /** The fee in minor units for a payment of {@code amount} minor units. */
    long feeFor(long amount);

    /** A short human-readable description, shown by {@code GET /api/v1/providers}. */
    String description();
}
`````

## `src/main/java/com/senior/payplay/provider/fee/FlatFee.java`

`````java
package com.senior.payplay.provider.fee;

/** Strategy: the same fee for every payment (minor units). */
public record FlatFee(long minor) implements FeePolicy {

    public FlatFee {
        if (minor < 0) {
            throw new IllegalArgumentException("a fee cannot be negative");
        }
    }

    @Override
    public long feeFor(long amount) {
        return minor;
    }

    @Override
    public String description() {
        return "flat " + minor + " minor units";
    }
}
`````

## `src/main/java/com/senior/payplay/provider/fee/PercentFee.java`

`````java
package com.senior.payplay.provider.fee;

/**
 * Strategy: a percentage of the amount expressed in basis points (200 = 2.00 percent), integer arithmetic, rounded
 * down. {@code amount * basisPoints} cannot overflow for the gateway's amounts (at most 10,000,000).
 */
public record PercentFee(int basisPoints) implements FeePolicy {

    public PercentFee {
        if (basisPoints < 0 || basisPoints > 10_000) {
            throw new IllegalArgumentException("basis points must be between 0 and 10000");
        }
    }

    @Override
    public long feeFor(long amount) {
        return Math.multiplyExact(amount, (long) basisPoints) / 10_000L;
    }

    @Override
    public String description() {
        // Locale.ROOT: ASCII digits whatever the machine's default locale is (the text is shown by the API and asserted)
        return (basisPoints / 100) + "." + String.format(java.util.Locale.ROOT, "%02d", basisPoints % 100)
                + " percent of the amount";
    }
}
`````

## `src/main/java/com/senior/payplay/provider/routing/ByMethodRouting.java`

`````java
package com.senior.payplay.provider.routing;

import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.ProviderRegistry;

import java.util.List;
import java.util.Objects;

/** Strategy BY_METHOD: one candidate, the first capable provider ascending by name. */
public final class ByMethodRouting implements RoutingStrategy {

    private final ProviderRegistry registry;

    public ByMethodRouting(ProviderRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    @Override
    public List<PaymentProvider> route(RoutingRequest request) {
        return RoutingSupport.hinted(registry, request).orElseGet(() -> registry.supporting(request.method())
                .stream().limit(1).toList());
    }
}
`````

## `src/main/java/com/senior/payplay/provider/routing/FailoverRouting.java`

`````java
package com.senior.payplay.provider.routing;

import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.ProviderRegistry;

import java.util.List;
import java.util.Objects;

/**
 * Strategy FAILOVER: every capable provider ascending by name. Whether the core really moves on to the next candidate
 * is the core's decision (only after NOT_PROCESSED, never after UNKNOWN); this strategy only supplies the order.
 */
public final class FailoverRouting implements RoutingStrategy {

    private final ProviderRegistry registry;

    public FailoverRouting(ProviderRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    @Override
    public List<PaymentProvider> route(RoutingRequest request) {
        return RoutingSupport.hinted(registry, request).orElseGet(() -> registry.supporting(request.method()));
    }
}
`````

## `src/main/java/com/senior/payplay/provider/routing/LowestFeeRouting.java`

`````java
package com.senior.payplay.provider.routing;

import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.ProviderRegistry;

import java.util.List;
import java.util.Objects;

/**
 * Strategy LOWEST_FEE: one candidate, the capable provider whose fee policy gives the lowest fee for the amount. The
 * registry lists providers ascending by name and only a strictly lower fee replaces the current choice, so ties go to the
 * first name.
 */
public final class LowestFeeRouting implements RoutingStrategy {

    private final ProviderRegistry registry;

    public LowestFeeRouting(ProviderRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    @Override
    public List<PaymentProvider> route(RoutingRequest request) {
        return RoutingSupport.hinted(registry, request).orElseGet(() -> cheapest(request));
    }

    private List<PaymentProvider> cheapest(RoutingRequest request) {
        PaymentProvider best = null;
        long bestFee = Long.MAX_VALUE;
        for (PaymentProvider candidate : registry.supporting(request.method())) {
            long fee = candidate.capabilities().fee().feeFor(request.amount());
            if (best == null || fee < bestFee) {
                best = candidate;
                bestFee = fee;
            }
        }
        return best == null ? List.of() : List.of(best);
    }
}
`````

## `src/main/java/com/senior/payplay/provider/routing/RoutingMode.java`

`````java
package com.senior.payplay.provider.routing;

import java.util.Optional;

/** The selectable routing strategies (switchable at runtime by the lab endpoint). */
public enum RoutingMode {
    /** One candidate: the first capable provider, ascending by name. */
    BY_METHOD,
    /** Every capable provider, ascending by name: the core tries them in order while nothing was processed. */
    FAILOVER,
    /** One candidate: the capable provider with the lowest fee for the amount (ties by name). */
    LOWEST_FEE;

    /** Exact upper-case name only; anything else is empty. */
    public static Optional<RoutingMode> parse(String s) {
        if (s == null) {
            return Optional.empty();
        }
        for (RoutingMode mode : values()) {
            if (mode.name().equals(s)) {
                return Optional.of(mode);
            }
        }
        return Optional.empty();
    }
}
`````

## `src/main/java/com/senior/payplay/provider/routing/RoutingRequest.java`

`````java
package com.senior.payplay.provider.routing;

import com.senior.payplay.domain.PaymentMethod;

import java.util.Objects;
import java.util.Optional;

/** What a routing strategy needs to know: the payment method, the amount (minor units) and an optional provider hint. */
public record RoutingRequest(PaymentMethod method, long amount, Optional<String> providerHint) {

    public RoutingRequest {
        Objects.requireNonNull(method, "method");
        Objects.requireNonNull(providerHint, "providerHint");
    }
}
`````

## `src/main/java/com/senior/payplay/provider/routing/RoutingStrategy.java`

`````java
package com.senior.payplay.provider.routing;

import com.senior.payplay.port.PaymentProvider;

import java.util.List;

/**
 * Strategy: decides which providers may serve a payment and in which order. The core iterates the answer and never
 * knows which rule produced it.
 */
public interface RoutingStrategy {

    /**
     * Ordered candidates, possibly empty. With a provider hint the answer is always the hinted provider alone (or empty
     * when no such provider is registered).
     */
    List<PaymentProvider> route(RoutingRequest request);
}
`````

## `src/main/java/com/senior/payplay/provider/routing/RoutingSupport.java`

`````java
package com.senior.payplay.provider.routing;

import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.ProviderRegistry;

import java.util.List;
import java.util.Optional;

/** The rule every strategy shares: a provider hint wins (package private, one place instead of three copies). */
final class RoutingSupport {

    private RoutingSupport() {
    }

    /** Present when the request carries a non-blank hint: the hinted provider alone, or an empty list when unknown. */
    static Optional<List<PaymentProvider>> hinted(ProviderRegistry registry, RoutingRequest request) {
        Optional<String> hint = request.providerHint().filter(h -> !h.isBlank());
        if (hint.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(registry.find(hint.get()).map(List::of).orElse(List.of()));
    }
}
`````

## `src/main/java/com/senior/payplay/provider/routing/SwitchableRouting.java`

`````java
package com.senior.payplay.provider.routing;

import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.ProviderRegistry;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Strategy of strategies: delegates to the strategy of the current {@link RoutingMode}, which can be changed while the
 * application runs (lab endpoint). The mode is one volatile reference read once per routing decision, so a concurrent
 * switch never yields a mixture of two strategies; all three strategies are immutable and created up front.
 */
public final class SwitchableRouting implements RoutingStrategy {

    private final Map<RoutingMode, RoutingStrategy> strategies = new EnumMap<>(RoutingMode.class);
    private volatile RoutingMode mode;

    public SwitchableRouting(ProviderRegistry registry, RoutingMode initial) {
        Objects.requireNonNull(registry, "registry");
        this.mode = Objects.requireNonNull(initial, "initial");
        strategies.put(RoutingMode.BY_METHOD, new ByMethodRouting(registry));
        strategies.put(RoutingMode.FAILOVER, new FailoverRouting(registry));
        strategies.put(RoutingMode.LOWEST_FEE, new LowestFeeRouting(registry));
    }

    public void setMode(RoutingMode mode) {
        this.mode = Objects.requireNonNull(mode, "mode");
    }

    public RoutingMode mode() {
        return mode;
    }

    @Override
    public List<PaymentProvider> route(RoutingRequest request) {
        RoutingMode current = mode; // read once
        return strategies.get(current).route(request);
    }
}
`````

## `src/main/java/com/senior/payplay/provider/vendor/CardCoClient.java`

`````java
package com.senior.payplay.provider.vendor;

import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Simulated CardCo card processor (an adaptee). Its vocabulary: {@code authorizeAndCapture} answering a two character
 * code, {@code lookup} by reference, {@code refund}; its failure style: {@link CardCoUnavailableException}.
 *
 * <p>Behaviour by token keyword ({@code tok_card_<keyword>_ddd}): {@code ok} approve; {@code decline} code 51 with
 * reason insufficient_funds; {@code slow} approve after 300 ms; {@code timeout} sleep 5000 ms and NEVER record a charge
 * (an interrupt aborts it); {@code late} RECORD the approved charge at once and answer after 1500 ms, so a gateway
 * timeout leaves a real charge at the vendor; {@code error} throw before recording. Idempotent by reference.</p>
 */
public final class CardCoClient {

    static final String NAME = "cardco";
    private static final Pattern TOKEN = Pattern.compile("^tok_card_(ok|decline|slow|timeout|late|error)_[0-9]{3}$");
    private static final String DECLINE_REASON = "insufficient_funds";

    private final VendorLedger ledger = new VendorLedger("CC");
    private final VendorControl control = new VendorControl();

    CardCoClient() {
    }

    public CardCoResponse authorizeAndCapture(CardCoRequest request) {
        Objects.requireNonNull(request, "request");
        enter();
        String keyword = VendorSupport.keyword(TOKEN, request.cardToken());
        if (keyword == null) {
            return new CardCoResponse(CardCoResponse.INVALID_CARD, "", "invalid_card");
        }
        Optional<VendorLedger.Entry> existing = ledger.find(request.reference());
        if (existing.isPresent()) {
            return toResponse(existing.get());
        }
        return switch (keyword) {
            case "ok" -> record(request, true);
            case "decline" -> record(request, false);
            case "slow" -> slow(request);
            case "timeout" -> timeout();
            case "late" -> late(request);
            default -> throw new CardCoUnavailableException("connection reset");
        };
    }

    public CardCoResponse refund(CardCoRefundRequest request) {
        Objects.requireNonNull(request, "request");
        enter();
        boolean done = ledger.recordRefund(request.reference(), request.refundId(), request.amountMinor());
        return done
                ? new CardCoResponse(CardCoResponse.APPROVED, request.refundId(), "refunded")
                : new CardCoResponse(CardCoResponse.UNKNOWN_TRANSACTION, "", "unknown_charge");
    }

    public CardCoResponse lookup(String reference) {
        enter();
        return ledger.find(reference).map(CardCoClient::toResponse)
                .orElseGet(() -> new CardCoResponse(CardCoResponse.UNKNOWN_TRANSACTION, "", "no_such_transaction"));
    }

    private CardCoResponse slow(CardCoRequest request) {
        if (!VendorSupport.sleep(VendorSupport.SLOW_APPROVAL_MS)) {
            throw new CardCoUnavailableException("call aborted");
        }
        return record(request, true);
    }

    private CardCoResponse timeout() {
        if (!VendorSupport.sleep(VendorSupport.TIMEOUT_SLEEP_MS)) {
            throw new CardCoUnavailableException("call aborted"); // nothing was recorded
        }
        return new CardCoResponse(CardCoResponse.ISSUER_TIMEOUT, "", "issuer_timeout");
    }

    private CardCoResponse late(CardCoRequest request) {
        // Record FIRST, sleep afterwards: if the caller gives up and interrupts us, the charge exists anyway.
        CardCoResponse response = record(request, true);
        VendorSupport.sleep(VendorSupport.LATE_ANSWER_MS); // interrupt flag restored by sleep; the answer is still returned
        return response;
    }

    private CardCoResponse record(CardCoRequest request, boolean approved) {
        VendorLedger.Entry entry = ledger.recordChargeOnce(request.reference(), request.amountMinor(), approved,
                approved ? "approved" : DECLINE_REASON);
        return toResponse(entry);
    }

    private static CardCoResponse toResponse(VendorLedger.Entry entry) {
        return entry.approved()
                ? new CardCoResponse(CardCoResponse.APPROVED, entry.vendorRef(), "approved")
                : new CardCoResponse(CardCoResponse.DECLINED, "", entry.code());
    }

    private void enter() {
        if (control.isDown()) {
            throw new CardCoUnavailableException("connection refused");
        }
        if (!control.pass()) {
            throw new CardCoUnavailableException("call aborted");
        }
    }

    VendorControl control() {
        return control;
    }

    VendorSnapshot snapshot() {
        return VendorSnapshot.of(NAME, control, ledger.totals());
    }

    void reset() {
        ledger.reset();
    }
}
`````

## `src/main/java/com/senior/payplay/provider/vendor/CardCoRefundRequest.java`

`````java
package com.senior.payplay.provider.vendor;

/** CardCo's own refund request shape. {@code refundId} makes the refund idempotent at the vendor. */
public record CardCoRefundRequest(String reference, String refundId, long amountMinor) {
}
`````

## `src/main/java/com/senior/payplay/provider/vendor/CardCoRequest.java`

`````java
package com.senior.payplay.provider.vendor;

/** CardCo's own request shape (an adaptee: deliberately unlike every other vendor's). */
public record CardCoRequest(String reference, long amountMinor, String currency, String cardToken) {

    @Override
    public String toString() {
        return "CardCoRequest[reference=" + reference + ", amountMinor=" + amountMinor + ", currency=" + currency
                + ", cardToken=***]";
    }
}
`````

## `src/main/java/com/senior/payplay/provider/vendor/CardCoResponse.java`

`````java
package com.senior.payplay.provider.vendor;

/**
 * CardCo's own response: an ISO-8583-style two character code. {@code 00} approved, {@code 51} declined (insufficient
 * funds), {@code 25} unable to locate the transaction, {@code 14} invalid card, {@code 91} issuer timeout.
 * {@code authId} is the vendor's authorisation id (empty unless approved); {@code reason} is a short vendor text.
 */
public record CardCoResponse(String code, String authId, String reason) {

    public static final String APPROVED = "00";
    public static final String DECLINED = "51";
    public static final String UNKNOWN_TRANSACTION = "25";
    public static final String INVALID_CARD = "14";
    public static final String ISSUER_TIMEOUT = "91";
}
`````

## `src/main/java/com/senior/payplay/provider/vendor/CardCoUnavailableException.java`

`````java
package com.senior.payplay.provider.vendor;

/** CardCo's own "cannot reach the network" failure (unchecked, a different type for every vendor on purpose). */
public class CardCoUnavailableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public CardCoUnavailableException(String message) {
        super(message);
    }
}
`````

## `src/main/java/com/senior/payplay/provider/vendor/UpiCollectRequest.java`

`````java
package com.senior.payplay.provider.vendor;

/** UpiNet's own "collect request" shape: the shopper is asked to approve a debit of {@code vpa}. */
public record UpiCollectRequest(String merchantRef, long amountMinor, String vpa) {
}
`````

## `src/main/java/com/senior/payplay/provider/vendor/UpiNetGateway.java`

`````java
package com.senior.payplay.provider.vendor;

import com.senior.payplay.provider.WebhookEmitter;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

/**
 * Simulated UpiNet collect gateway (an adaptee, the asynchronous one). Its vocabulary: {@code collect} answers the
 * string {@code ACCEPTED} at once and the real result arrives later as a webhook; {@code status} answers
 * PENDING / SUCCESS / FAILED / UNKNOWN_REF; {@code reverse} refunds.
 *
 * <p>Behaviour by address keyword ({@code <keyword>ddd@payplay}): {@code ok} and {@code fail} confirm after 200 ms,
 * {@code slow} after 1500 ms ({@code ok} and {@code slow} confirm {@code payment.succeeded}, {@code fail} confirms
 * {@code payment.declined}); {@code never} records the success but NEVER emits (a lost callback). While a confirmation
 * is scheduled {@code status} answers PENDING. Idempotent by merchant reference. The confirmation is recorded in the
 * ledger first and emitted second, so a receiver that reacts to the webhook already finds a consistent ledger.</p>
 *
 * <p>Bookkeeping (pending set, ledger writes, status reads) happens under one private lock; the emitter is always
 * called outside it. A reset bumps a generation counter so confirmations scheduled before the reset do nothing.</p>
 */
public final class UpiNetGateway {

    public static final String ACCEPTED = "ACCEPTED";
    public static final String REJECTED = "REJECTED";
    public static final String PENDING = "PENDING";
    public static final String SUCCESS = "SUCCESS";
    public static final String FAILED = "FAILED";
    public static final String UNKNOWN_REF = "UNKNOWN_REF";
    public static final String REVERSED = "REVERSED";

    static final String NAME = "upinet";
    private static final Pattern VPA = Pattern.compile("^(ok|slow|fail|never)[0-9]{3}@payplay$");

    private final VendorLedger ledger = new VendorLedger("UPI");
    private final VendorControl control = new VendorControl();
    private final ScheduledExecutorService scheduler;
    private final WebhookEmitter emitter;
    private final Object lock = new Object();
    private final Set<String> pending = new HashSet<>();
    private final AtomicInteger emitFailures = new AtomicInteger();
    private int generation;
    private int eventSeq;

    UpiNetGateway(ScheduledExecutorService scheduler, WebhookEmitter emitter) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.emitter = Objects.requireNonNull(emitter, "emitter");
    }

    public String collect(UpiCollectRequest request) {
        Objects.requireNonNull(request, "request");
        enter();
        String keyword = VendorSupport.keyword(VPA, request.vpa());
        if (keyword == null) {
            return REJECTED;
        }
        String ref = request.merchantRef();
        int gen;
        synchronized (lock) {
            gen = generation;
            if (pending.contains(ref) || ledger.find(ref).isPresent()) {
                return ACCEPTED; // idempotent by merchant reference: no second confirmation
            }
            if (keyword.equals("never")) {
                ledger.recordChargeOnce(ref, request.amountMinor(), true, "success");
                return ACCEPTED; // success recorded, callback deliberately lost
            }
            pending.add(ref);
        }
        long delay = keyword.equals("slow") ? VendorSupport.UPI_SLOW_CONFIRM_MS : VendorSupport.UPI_FAST_CONFIRM_MS;
        boolean approve = !keyword.equals("fail");
        long amount = request.amountMinor();
        try {
            scheduler.schedule(() -> confirm(gen, ref, amount, approve), delay, TimeUnit.MILLISECONDS);
        } catch (RejectedExecutionException e) {
            synchronized (lock) {
                pending.remove(ref);
            }
            throw new UpiNetUnreachableException("gateway is shut down");
        }
        return ACCEPTED;
    }

    public String status(String merchantRef) {
        enter();
        synchronized (lock) {
            if (pending.contains(merchantRef)) {
                return PENDING;
            }
            return ledger.find(merchantRef)
                    .map(entry -> entry.approved() ? SUCCESS : FAILED)
                    .orElse(UNKNOWN_REF);
        }
    }

    /** Refund (UpiNet calls it a reversal); idempotent by {@code refundRef}. */
    public String reverse(String merchantRef, String refundRef, long amountMinor) {
        enter();
        return ledger.recordRefund(merchantRef, refundRef, amountMinor) ? REVERSED : UNKNOWN_REF;
    }

    /** How many webhook emissions threw (the emitter is outside this vendor's control). */
    public int emitFailures() {
        return emitFailures.get();
    }

    private void confirm(int gen, String ref, long amount, boolean approve) {
        int n;
        synchronized (lock) {
            if (gen != generation) {
                return; // a reset happened after this confirmation was scheduled
            }
            ledger.recordChargeOnce(ref, amount, approve, approve ? "success" : "declined_by_payer");
            pending.remove(ref);
            n = ++eventSeq;
        }
        String event = approve ? "payment.succeeded" : "payment.declined";
        String body = "{\"eventId\":\"evt-" + n + "-" + VendorSupport.jsonEscape(ref) + "\",\"merchantRef\":\""
                + VendorSupport.jsonEscape(ref) + "\",\"event\":\"" + event + "\"}";
        try {
            emitter.emit(NAME, body);
        } catch (RuntimeException e) {
            emitFailures.incrementAndGet(); // never let the receiver's failure escape into the scheduler thread
        }
    }

    private void enter() {
        if (control.isDown()) {
            throw new UpiNetUnreachableException("connection refused");
        }
        if (!control.pass()) {
            throw new UpiNetUnreachableException("call aborted");
        }
    }

    VendorControl control() {
        return control;
    }

    VendorSnapshot snapshot() {
        return VendorSnapshot.of(NAME, control, ledger.totals());
    }

    void reset() {
        synchronized (lock) {
            generation++;
            pending.clear();
            eventSeq = 0;
            ledger.reset();
        }
    }
}
`````

## `src/main/java/com/senior/payplay/provider/vendor/UpiNetUnreachableException.java`

`````java
package com.senior.payplay.provider.vendor;

/** UpiNet's own "cannot reach the gateway" failure (unchecked, a different type for every vendor on purpose). */
public class UpiNetUnreachableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public UpiNetUnreachableException(String message) {
        super(message);
    }
}
`````

## `src/main/java/com/senior/payplay/provider/vendor/VendorControl.java`

`````java
package com.senior.payplay.provider.vendor;

import java.util.Objects;

/**
 * The mode switch of one simulated vendor (UP, DOWN, SLOW with a delay). Mode and delay are published together as one
 * immutable value so a concurrent call never sees a half-applied change.
 */
final class VendorControl {

    private record Setting(VendorMode mode, long delayMs) {
    }

    private volatile Setting setting = new Setting(VendorMode.UP, 0);

    void set(VendorMode mode, long delayMs) {
        Objects.requireNonNull(mode, "mode");
        if (delayMs < 0) {
            throw new IllegalArgumentException("delayMs cannot be negative");
        }
        setting = new Setting(mode, mode == VendorMode.SLOW ? delayMs : 0);
    }

    void reset() {
        setting = new Setting(VendorMode.UP, 0);
    }

    VendorMode mode() {
        return setting.mode();
    }

    long delayMs() {
        return setting.delayMs();
    }

    boolean isDown() {
        return setting.mode() == VendorMode.DOWN;
    }

    /**
     * Applies the SLOW delay (nothing in the other modes).
     *
     * @return false when the thread was interrupted during the delay (interrupt flag restored): the caller must abort
     *         before recording anything
     */
    boolean pass() {
        Setting s = setting;
        if (s.mode() == VendorMode.SLOW && s.delayMs() > 0) {
            return VendorSupport.sleep(s.delayMs());
        }
        return true;
    }
}
`````

## `src/main/java/com/senior/payplay/provider/vendor/VendorLedger.java`

`````java
package com.senior.payplay.provider.vendor;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The thread-safe book of one simulated vendor: charges (approved and declined), refunds, and the totals that feed a
 * {@link VendorSnapshot}. All state is guarded by one private lock; no vendor sleeps while holding it.
 */
final class VendorLedger {

    /** One recorded charge attempt. {@code vendorRef} is the vendor's own transaction id (empty for a decline). */
    record Entry(String ref, long amount, boolean approved, String code, String vendorRef) {
    }

    /** Consistent totals read under the lock. */
    record Totals(int charges, long chargedTotal, int uniqueRefs, int refunds, long refundedTotal) {
    }

    private final String idPrefix;
    private final Object lock = new Object();
    /** Best entry per merchant reference: the first one, except that an approval replaces an earlier decline. */
    private final Map<String, Entry> byRef = new HashMap<>();
    private final Set<String> chargedRefs = new HashSet<>();
    private final Set<String> refundRefs = new HashSet<>();
    private int charges;
    private long chargedTotal;
    private int refunds;
    private long refundedTotal;
    private long seq;

    VendorLedger(String idPrefix) {
        this.idPrefix = idPrefix;
    }

    /** Idempotent recording: when the reference is already known, the earlier entry is returned and nothing changes. */
    Entry recordChargeOnce(String ref, long amount, boolean approved, String code) {
        synchronized (lock) {
            Entry existing = byRef.get(ref);
            if (existing != null) {
                return existing;
            }
            return store(ref, amount, approved, code);
        }
    }

    /** Non-idempotent recording: every call creates an entry (and a charge when approved). */
    Entry recordCharge(String ref, long amount, boolean approved, String code) {
        synchronized (lock) {
            return store(ref, amount, approved, code);
        }
    }

    // the lock is held by the callers
    private Entry store(String ref, long amount, boolean approved, String code) {
        String vendorRef = approved ? idPrefix + "-" + String.format(java.util.Locale.ROOT, "%06d", ++seq) : "";
        Entry entry = new Entry(ref, amount, approved, code, vendorRef);
        Entry current = byRef.get(ref);
        if (current == null || (!current.approved() && approved)) {
            byRef.put(ref, entry);
        }
        if (approved) {
            charges++;
            chargedTotal += amount;
            chargedRefs.add(ref);
        }
        return entry;
    }

    Optional<Entry> find(String ref) {
        synchronized (lock) {
            return Optional.ofNullable(byRef.get(ref));
        }
    }

    /**
     * Records a refund against an approved charge; idempotent by {@code refundRef}.
     *
     * @return false when the vendor never approved a charge for {@code ref}
     */
    boolean recordRefund(String ref, String refundRef, long amount) {
        synchronized (lock) {
            if (!chargedRefs.contains(ref)) {
                return false;
            }
            if (refundRefs.add(refundRef)) {
                refunds++;
                refundedTotal += amount;
            }
            return true;
        }
    }

    Totals totals() {
        synchronized (lock) {
            return new Totals(charges, chargedTotal, chargedRefs.size(), refunds, refundedTotal);
        }
    }

    void reset() {
        synchronized (lock) {
            byRef.clear();
            chargedRefs.clear();
            refundRefs.clear();
            charges = 0;
            chargedTotal = 0;
            refunds = 0;
            refundedTotal = 0;
            seq = 0;
        }
    }
}
`````

## `src/main/java/com/senior/payplay/provider/vendor/VendorMode.java`

`````java
package com.senior.payplay.provider.vendor;

/**
 * Operating mode of one simulated vendor. {@code DOWN}: every call throws the vendor's own connection exception (the
 * adapter turns that into NOT_PROCESSED). {@code SLOW}: every call is delayed by the configured milliseconds first.
 */
public enum VendorMode {
    UP, DOWN, SLOW
}
`````

## `src/main/java/com/senior/payplay/provider/vendor/VendorSimulators.java`

`````java
package com.senior.payplay.provider.vendor;

import com.senior.payplay.provider.WebhookEmitter;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * The four in-process vendor simulations behind one object (the adaptees of the Adapter pattern), plus the single
 * daemon scheduler that UpiNet uses to deliver its asynchronous confirmations.
 *
 * <p>This package must not import {@code core}, {@code api} or {@code legacy}: the vendors know nothing of the
 * gateway. The only outward seam is {@link WebhookEmitter}.</p>
 */
@Component
public final class VendorSimulators {

    private final ScheduledThreadPoolExecutor scheduler;
    private final CardCoClient cardCo = new CardCoClient();
    private final WalletlyApi walletly = new WalletlyApi();
    private final ZenPayClient zenPay = new ZenPayClient();
    private final UpiNetGateway upiNet;

    public VendorSimulators(WebhookEmitter emitter) {
        Objects.requireNonNull(emitter, "emitter");
        // One daemon thread: confirmations are ordered by due time and the JVM can always exit.
        this.scheduler = new ScheduledThreadPoolExecutor(1, runnable -> {
            Thread thread = new Thread(runnable, "payplay-upinet-scheduler");
            thread.setDaemon(true);
            return thread;
        });
        this.scheduler.setRemoveOnCancelPolicy(true);
        this.upiNet = new UpiNetGateway(scheduler, emitter);
    }

    public CardCoClient cardCo() {
        return cardCo;
    }

    public UpiNetGateway upiNet() {
        return upiNet;
    }

    public WalletlyApi walletly() {
        return walletly;
    }

    public ZenPayClient zenPay() {
        return zenPay;
    }

    /** Snapshots ascending by vendor name: cardco, upinet, walletly, zenpay. */
    public List<VendorSnapshot> snapshots() {
        return List.of(cardCo.snapshot(), upiNet.snapshot(), walletly.snapshot(), zenPay.snapshot());
    }

    /**
     * Switches one vendor's mode.
     *
     * @throws IllegalArgumentException for an unknown vendor name or a negative delay
     */
    public void setMode(String vendor, VendorMode mode, long delayMs) {
        Objects.requireNonNull(mode, "mode");
        controlOf(vendor).set(mode, delayMs);
    }

    /** Clears every ledger, every mode and every scheduled confirmation. */
    public void resetAll() {
        cardCo.reset();
        upiNet.reset();
        walletly.reset();
        zenPay.reset();
        cardCo.control().reset();
        upiNet.control().reset();
        walletly.control().reset();
        zenPay.control().reset();
    }

    /** Stops the scheduler (pending confirmations are dropped). Idempotent. */
    @PreDestroy
    public void close() {
        scheduler.shutdownNow();
        try {
            scheduler.awaitTermination(2, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    boolean schedulerTerminated() {
        return scheduler.isTerminated();
    }

    private VendorControl controlOf(String vendor) {
        if (vendor == null) {
            throw new IllegalArgumentException("unknown vendor");
        }
        return switch (vendor) {
            case CardCoClient.NAME -> cardCo.control();
            case UpiNetGateway.NAME -> upiNet.control();
            case WalletlyApi.NAME -> walletly.control();
            case ZenPayClient.NAME -> zenPay.control();
            default -> throw new IllegalArgumentException("unknown vendor");
        };
    }
}
`````

## `src/main/java/com/senior/payplay/provider/vendor/VendorSnapshot.java`

`````java
package com.senior.payplay.provider.vendor;

/**
 * A point-in-time view of one vendor's own ledger and mode (what {@code GET /lab/vendors} shows).
 *
 * <p>{@code charges} counts every accepted charge call that created a charge, {@code uniqueMerchantRefs} the distinct
 * merchant references among them: {@code charges > uniqueMerchantRefs} proves a double charge.</p>
 */
public record VendorSnapshot(String name, String mode, long delayMs, int charges, long chargedTotal,
                             int uniqueMerchantRefs, int refunds, long refundedTotal) {

    static VendorSnapshot of(String name, VendorControl control, VendorLedger.Totals totals) {
        return new VendorSnapshot(name, control.mode().name(), control.delayMs(), totals.charges(),
                totals.chargedTotal(), totals.uniqueRefs(), totals.refunds(), totals.refundedTotal());
    }
}
`````

## `src/main/java/com/senior/payplay/provider/vendor/VendorSupport.java`

`````java
package com.senior.payplay.provider.vendor;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Shared timing constants and tiny helpers of the vendor simulators (package private). */
final class VendorSupport {

    /** CardCo and ZenPay keyword {@code slow}: approve after this delay. */
    static final long SLOW_APPROVAL_MS = 300;
    /** Keyword {@code timeout}: the vendor sleeps this long and never records a charge. */
    static final long TIMEOUT_SLEEP_MS = 5000;
    /** Keyword {@code late}: the charge is recorded at once, the answer comes after this delay. */
    static final long LATE_ANSWER_MS = 1500;
    /** UpiNet keywords {@code ok} and {@code fail}: confirmation delay. */
    static final long UPI_FAST_CONFIRM_MS = 200;
    /** UpiNet keyword {@code slow}: confirmation delay. */
    static final long UPI_SLOW_CONFIRM_MS = 1500;

    private VendorSupport() {
    }

    /**
     * Sleeps. On interruption the interrupt flag is restored (never swallowed) and false is returned.
     */
    static boolean sleep(long millis) {
        try {
            Thread.sleep(millis);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /** The first capture group when {@code value} matches the whole pattern, else null. */
    static String keyword(Pattern pattern, String value) {
        if (value == null) {
            return null;
        }
        Matcher m = pattern.matcher(value);
        return m.matches() ? m.group(1) : null;
    }

    /** Minimal JSON string escaping for the few values the simulators embed in a webhook body. */
    static String jsonEscape(String value) {
        StringBuilder sb = new StringBuilder(value.length() + 8);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '"' || c == '\\') {
                sb.append('\\').append(c);
            } else if (c < 0x20) {
                sb.append(String.format("\\u%04x", (int) c));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
`````

## `src/main/java/com/senior/payplay/provider/vendor/WalletDebit.java`

`````java
package com.senior.payplay.provider.vendor;

/** Walletly's own debit request shape. */
public record WalletDebit(String merchantRef, long amountMinor, String walletId) {

    @Override
    public String toString() {
        return "WalletDebit[merchantRef=" + merchantRef + ", amountMinor=" + amountMinor + ", walletId=***]";
    }
}
`````

## `src/main/java/com/senior/payplay/provider/vendor/WalletDebitResult.java`

`````java
package com.senior.payplay.provider.vendor;

/**
 * Walletly's own debit result: a boolean plus an error code ({@code insufficient_balance}, {@code timeout},
 * {@code invalid_wallet}); {@code txnId} is the vendor's transaction id (empty unless {@code ok}).
 */
public record WalletDebitResult(boolean ok, String txnId, String errorCode) {
}
`````

## `src/main/java/com/senior/payplay/provider/vendor/WalletRefundResult.java`

`````java
package com.senior.payplay.provider.vendor;

/** Walletly's own refund result ({@code errorCode} is {@code unknown_charge} when the vendor never debited). */
public record WalletRefundResult(boolean done, String refundTxnId, String errorCode) {
}
`````

## `src/main/java/com/senior/payplay/provider/vendor/WalletlyApi.java`

`````java
package com.senior.payplay.provider.vendor;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Simulated Walletly wallet API (an adaptee). Its vocabulary: {@code debit} returning a result object or throwing
 * {@link WalletlyDownException}, {@code refund}, {@code txnState}.
 *
 * <p>NOT idempotent, on purpose: calling {@code debit} twice with the same merchant reference debits twice (the
 * gateway's own idempotency has to prevent that; the vendor ledger then shows {@code charges > uniqueMerchantRefs}).
 * Keywords ({@code wal_<keyword>_ddd}): {@code ok} approve; {@code low} decline insufficient_balance; {@code timeout}
 * sleeps 5000 ms and never records (an interrupt aborts it); {@code late} records the debit first and answers after
 * 1500 ms; {@code error} throws before recording.</p>
 */
public final class WalletlyApi {

    public static final String STATE_DEBITED = "DEBITED";
    public static final String STATE_REFUSED = "REFUSED";
    public static final String STATE_NONE = "NONE";

    static final String NAME = "walletly";
    private static final Pattern WALLET = Pattern.compile("^wal_(ok|low|timeout|late|error)_[0-9]{3}$");

    private final VendorLedger ledger = new VendorLedger("WL");
    private final VendorControl control = new VendorControl();

    WalletlyApi() {
    }

    public WalletDebitResult debit(WalletDebit debit) {
        Objects.requireNonNull(debit, "debit");
        enter();
        String keyword = VendorSupport.keyword(WALLET, debit.walletId());
        if (keyword == null) {
            return new WalletDebitResult(false, "", "invalid_wallet");
        }
        return switch (keyword) {
            case "ok" -> record(debit, true, "approved");
            case "low" -> record(debit, false, "insufficient_balance");
            case "timeout" -> timeout();
            case "late" -> late(debit);
            default -> throw new WalletlyDownException("service unavailable");
        };
    }

    public WalletRefundResult refund(String merchantRef, String refundRef, long amountMinor) {
        enter();
        return ledger.recordRefund(merchantRef, refundRef, amountMinor)
                ? new WalletRefundResult(true, "WLR-" + refundRef, "")
                : new WalletRefundResult(false, "", "unknown_charge");
    }

    /** DEBITED when at least one debit succeeded for the reference, REFUSED when only refusals exist, else NONE. */
    public String txnState(String merchantRef) {
        enter();
        return ledger.find(merchantRef)
                .map(entry -> entry.approved() ? STATE_DEBITED : STATE_REFUSED)
                .orElse(STATE_NONE);
    }

    private WalletDebitResult timeout() {
        if (!VendorSupport.sleep(VendorSupport.TIMEOUT_SLEEP_MS)) {
            throw new WalletlyDownException("call aborted"); // nothing was recorded
        }
        return new WalletDebitResult(false, "", "timeout");
    }

    private WalletDebitResult late(WalletDebit debit) {
        WalletDebitResult result = record(debit, true, "approved"); // record FIRST, sleep afterwards
        VendorSupport.sleep(VendorSupport.LATE_ANSWER_MS);
        return result;
    }

    private WalletDebitResult record(WalletDebit debit, boolean approved, String code) {
        VendorLedger.Entry entry = ledger.recordCharge(debit.merchantRef(), debit.amountMinor(), approved, code);
        return approved
                ? new WalletDebitResult(true, entry.vendorRef(), "")
                : new WalletDebitResult(false, "", code);
    }

    private void enter() {
        if (control.isDown()) {
            throw new WalletlyDownException("connection refused");
        }
        if (!control.pass()) {
            throw new WalletlyDownException("call aborted");
        }
    }

    VendorControl control() {
        return control;
    }

    VendorSnapshot snapshot() {
        return VendorSnapshot.of(NAME, control, ledger.totals());
    }

    void reset() {
        ledger.reset();
    }
}
`````

## `src/main/java/com/senior/payplay/provider/vendor/WalletlyDownException.java`

`````java
package com.senior.payplay.provider.vendor;

/** Walletly's own "service is down" failure (unchecked, a different type for every vendor on purpose). */
public class WalletlyDownException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public WalletlyDownException(String message) {
        super(message);
    }
}
`````

## `src/main/java/com/senior/payplay/provider/vendor/ZenPayClient.java`

`````java
package com.senior.payplay.provider.vendor;

import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Simulated ZenPay card processor (an adaptee, the "new provider" of the add-a-provider scenario). Its vocabulary:
 * {@code pay} taking a {@link ZenPayOrder} and answering a {@link ZenPayResult}; its failure style:
 * {@link ZenPayConnectionException}. Same card grammar and behaviour as CardCo (keywords ok, decline, slow, timeout,
 * late, error) and idempotent by order number, but none of CardCo's types.
 */
public final class ZenPayClient {

    static final String NAME = "zenpay";
    private static final Pattern TOKEN = Pattern.compile("^tok_card_(ok|decline|slow|timeout|late|error)_[0-9]{3}$");
    private static final String DECLINE_REASON = "insufficient_funds";

    private final VendorLedger ledger = new VendorLedger("ZP");
    private final VendorControl control = new VendorControl();

    ZenPayClient() {
    }

    public ZenPayResult pay(ZenPayOrder order) {
        Objects.requireNonNull(order, "order");
        enter();
        String keyword = VendorSupport.keyword(TOKEN, order.payerToken());
        if (keyword == null) {
            return new ZenPayResult(ZenPayResult.REJECTED, "", "invalid_payer");
        }
        Optional<VendorLedger.Entry> existing = ledger.find(order.orderNumber());
        if (existing.isPresent()) {
            return toResult(existing.get());
        }
        return switch (keyword) {
            case "ok" -> record(order, true);
            case "decline" -> record(order, false);
            case "slow" -> slow(order);
            case "timeout" -> timeout();
            case "late" -> late(order);
            default -> throw new ZenPayConnectionException("connection reset");
        };
    }

    public ZenPayResult refund(ZenPayRefundOrder order) {
        Objects.requireNonNull(order, "order");
        enter();
        return ledger.recordRefund(order.orderNumber(), order.refundNumber(), order.amountInPaise())
                ? new ZenPayResult(ZenPayResult.REFUNDED, "ZPR-" + order.refundNumber(), "refunded")
                : new ZenPayResult(ZenPayResult.REJECTED, "", "unknown_charge");
    }

    public ZenPayResult find(String orderNumber) {
        enter();
        return ledger.find(orderNumber).map(ZenPayClient::toResult)
                .orElseGet(() -> new ZenPayResult(ZenPayResult.NOT_FOUND, "", "no_such_order"));
    }

    private ZenPayResult slow(ZenPayOrder order) {
        if (!VendorSupport.sleep(VendorSupport.SLOW_APPROVAL_MS)) {
            throw new ZenPayConnectionException("call aborted");
        }
        return record(order, true);
    }

    private ZenPayResult timeout() {
        if (!VendorSupport.sleep(VendorSupport.TIMEOUT_SLEEP_MS)) {
            throw new ZenPayConnectionException("call aborted"); // nothing was recorded
        }
        return new ZenPayResult(ZenPayResult.TIMEOUT, "", "gateway_timeout");
    }

    private ZenPayResult late(ZenPayOrder order) {
        ZenPayResult result = record(order, true); // record FIRST, sleep afterwards
        VendorSupport.sleep(VendorSupport.LATE_ANSWER_MS);
        return result;
    }

    private ZenPayResult record(ZenPayOrder order, boolean approved) {
        return toResult(ledger.recordChargeOnce(order.orderNumber(), order.amountInPaise(), approved,
                approved ? "approved" : DECLINE_REASON));
    }

    private static ZenPayResult toResult(VendorLedger.Entry entry) {
        return entry.approved()
                ? new ZenPayResult(ZenPayResult.PAID, entry.vendorRef(), "paid")
                : new ZenPayResult(ZenPayResult.REJECTED, "", entry.code());
    }

    private void enter() {
        if (control.isDown()) {
            throw new ZenPayConnectionException("connection refused");
        }
        if (!control.pass()) {
            throw new ZenPayConnectionException("call aborted");
        }
    }

    VendorControl control() {
        return control;
    }

    VendorSnapshot snapshot() {
        return VendorSnapshot.of(NAME, control, ledger.totals());
    }

    void reset() {
        ledger.reset();
    }
}
`````

## `src/main/java/com/senior/payplay/provider/vendor/ZenPayConnectionException.java`

`````java
package com.senior.payplay.provider.vendor;

/** ZenPay's own "connection failed" failure (unchecked, a different type for every vendor on purpose). */
public class ZenPayConnectionException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ZenPayConnectionException(String message) {
        super(message);
    }
}
`````

## `src/main/java/com/senior/payplay/provider/vendor/ZenPayOrder.java`

`````java
package com.senior.payplay.provider.vendor;

/** ZenPay's own payment order shape (amounts in paise, the payer is a token). */
public record ZenPayOrder(String orderNumber, long amountInPaise, String payerToken) {

    @Override
    public String toString() {
        return "ZenPayOrder[orderNumber=" + orderNumber + ", amountInPaise=" + amountInPaise + ", payerToken=***]";
    }
}
`````

## `src/main/java/com/senior/payplay/provider/vendor/ZenPayRefundOrder.java`

`````java
package com.senior.payplay.provider.vendor;

/** ZenPay's own refund order shape; {@code refundNumber} makes the refund idempotent at the vendor. */
public record ZenPayRefundOrder(String orderNumber, String refundNumber, long amountInPaise) {
}
`````

## `src/main/java/com/senior/payplay/provider/vendor/ZenPayResult.java`

`````java
package com.senior.payplay.provider.vendor;

/**
 * ZenPay's own result object: a status word ({@code PAID}, {@code REJECTED}, {@code REFUNDED}, {@code TIMEOUT},
 * {@code NOT_FOUND}), a receipt id (empty unless money moved) and a reason text.
 */
public record ZenPayResult(String status, String receiptId, String reason) {

    public static final String PAID = "PAID";
    public static final String REJECTED = "REJECTED";
    public static final String REFUNDED = "REFUNDED";
    public static final String TIMEOUT = "TIMEOUT";
    public static final String NOT_FOUND = "NOT_FOUND";
}
`````

## `src/main/resources/application.properties`

`````properties
# PayPlay (Week 05). GENERATED / NOT EXECUTED: no value here was verified by running the service.
# Every ${...} placeholder only reads the environment and has an empty default; no secret is stored in this file.
# scripts/start.sh passes the per-run webhook secret and admin token through the environment variables below.

# ---- HTTP server ----
# Loopback only: a local lab, nothing here is meant to be reachable from the network (ADR-016, known defect 12).
# StartupChecks refuse any other address.
server.address=127.0.0.1
server.port=20501

spring.main.banner-mode=off
# The web layer answers every error in the contract body; Boot's problem details and static resources stay off.
spring.mvc.problemdetails.enabled=false
spring.web.resources.add-mappings=false

# ---- Actuator: health only ----
management.endpoints.web.exposure.include=health
management.endpoint.health.show-details=never

# ---- Gateway (prefix payplay) ----
# engine: refactored (pattern-based gateway) or legacy (the coupled baseline; needs payplay.lab.enabled=true)
payplay.engine=refactored
# routing: BY_METHOD | FAILOVER | LOWEST_FEE (switchable at runtime through POST /lab/config in lab mode)
payplay.routing=BY_METHOD
# providers registered at start (names: cardco, upinet, walletly, zenpay)
payplay.providers.enabled=cardco,upinet,walletly
# per provider call budget in ms (1..10000); a slower provider call ends in the explicit UNKNOWN state
payplay.provider.timeout-ms=800
# how long a duplicate request waits for the first one (100..30000)
payplay.idempotency.wait-ms=3000
# minimum age of a PENDING or UNKNOWN payment before reconciliation examines it (0..3600000)
payplay.reconcile.min-age-ms=0

# HMAC-SHA256 key of the simulated provider callbacks (at least 16 characters, startup refuses otherwise).
payplay.webhook-secret=${PAYPLAY_WEBHOOK_SECRET:}
# Token of POST /api/v1/admin/reconcile (blank: the endpoint answers 503 admin_disabled; when set at least 16 characters).
payplay.admin-token=${PAYPLAY_ADMIN_TOKEN:}

# ---- Lab mode (start.sh --lab) ----
# true exposes /lab/** (loopback only, no token) and allows engine=legacy. false: every method on /lab/** answers 404 not_found.
payplay.lab.enabled=false
`````

