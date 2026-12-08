# Source listing B - tests

Status: GENERATED / NOT EXECUTED. Produced by `00-foundation/shared/tools/gen-source-listing.sh` from the files on disk; do not hand-edit.
Regenerate after any source change: `bash 00-foundation/shared/tools/gen-source-listing.sh week-05` (run from the repository root).

Every test source file.

Every file is shown completely. The sha256 lets you check that a copy of the file is identical to the one listed.

## Index

| # | File | Lines | sha256 |
|---|---|---|---|
| 1 | `src/test/java/com/senior/payplay/ArchitectureRulesTest.java` | 199 | `0170bdfe911665ffeb5758529645c3d637fd08fc438d27c861e171c0db5eab88` |
| 2 | `src/test/java/com/senior/payplay/api/AdminApiTest.java` | 118 | `75354231819f74ff6d4df5eccf09e04da6ee6597174ec37ec0ce00d907cf821e` |
| 3 | `src/test/java/com/senior/payplay/api/InputHardeningTest.java` | 200 | `ae60b9af0ef5fb27a083444ef4265d07174a160d8be22dc3279ff075332e4bad` |
| 4 | `src/test/java/com/senior/payplay/api/LabApiTest.java` | 268 | `7f08914923ff49cc6ecf69788678780e9a2f497d8ba9e91ea42112a479a48674` |
| 5 | `src/test/java/com/senior/payplay/api/LabDisabledTest.java` | 84 | `138b77ceb90b3a42b7f957cda189e40bfd56f8ded9e183a2c774a9ca1b8b0455` |
| 6 | `src/test/java/com/senior/payplay/api/LegacyEngineTest.java` | 124 | `27504ad6fdf9953217a55aa2ace8b2f8e86cce8cc5e85ba9b2aaff5108e43af8` |
| 7 | `src/test/java/com/senior/payplay/api/PaymentApiTest.java` | 246 | `6d872779a0f0cb825ca96d6e415a12739e07cadec64e4592272fbb0cc986646f` |
| 8 | `src/test/java/com/senior/payplay/api/RefundApiTest.java` | 117 | `813bab845d5976e812299008d77e34b4771e6e4024e21810ec7b072be039f9d1` |
| 9 | `src/test/java/com/senior/payplay/api/WebhookApiTest.java` | 150 | `42cb881877b9c55745c4f22c8764071f2d0d17455bdcc6d642f808d5416c8448` |
| 10 | `src/test/java/com/senior/payplay/config/PatternCatalogTest.java` | 64 | `f8646b469f292a9de916751a89f86fb64d8df6c08e051ff53568512379ae04c1` |
| 11 | `src/test/java/com/senior/payplay/config/ServiceStatsTest.java` | 135 | `dd845ca04f624c95f231c88ce71021553d559c4cc9206e1aba6eef1d2d34da39` |
| 12 | `src/test/java/com/senior/payplay/config/StartupChecksTest.java` | 153 | `e85a62582b8fcee8956ead79144191c9397360a7d43b44de0e5a840bc6d116f6` |
| 13 | `src/test/java/com/senior/payplay/core/AsyncConfirmationTest.java` | 109 | `35a7a4972103aabb1813d43c62e11e1a85ad157d22c224c7a18fd9631df78fd6` |
| 14 | `src/test/java/com/senior/payplay/core/FailoverTest.java` | 92 | `72453882c441687e9bfcd150d2781480b696bc736cf4edb31c0e457ecb8d73cb` |
| 15 | `src/test/java/com/senior/payplay/core/FakeProvider.java` | 198 | `b8b9a82ffdffdd3c8b5e62d5882d149b3389b71d37002039a6f95130afdf2f6d` |
| 16 | `src/test/java/com/senior/payplay/core/FakeRouting.java` | 50 | `858676a200575e7300198c69af70ea97624bddd57d9e3165b9d00df8f70e4b33` |
| 17 | `src/test/java/com/senior/payplay/core/IdempotencyTest.java` | 186 | `b059ef2932c83d394c18e3141cf20fa4b7e58f96f5a6a9dae7e026401b976e51` |
| 18 | `src/test/java/com/senior/payplay/core/MethodHandlersTest.java` | 96 | `50c1d1f16e4d80b733a7652aa3ded846023f70049897e96d492358e5ec3d1c6a` |
| 19 | `src/test/java/com/senior/payplay/core/MutableClock.java` | 32 | `65f5304148e025325eed1ec40260415bcae76ba22e65f4d7b92935d71cbc8466` |
| 20 | `src/test/java/com/senior/payplay/core/ObserverAndResetTest.java` | 101 | `9a403286ce3e59e5f736272baec2f686a3c1131bd54ce35c1267706b6cc79a06` |
| 21 | `src/test/java/com/senior/payplay/core/OrderGuardTest.java` | 137 | `6d1fb1397416cfeafbf0851347db52b7633cf444f9c0d4ab4f5fc470b4417d47` |
| 22 | `src/test/java/com/senior/payplay/core/PayFixture.java` | 130 | `e68ac94125bf3191fd1126bdf635c594ccbcc5b6ac8e112d627972aae5eed7d4` |
| 23 | `src/test/java/com/senior/payplay/core/PaymentHappyPathTest.java` | 116 | `10582685d7302bde768985d654777e46e85fc0b8177de0701fb56ccbeb48319f` |
| 24 | `src/test/java/com/senior/payplay/core/PaymentValidationTest.java` | 121 | `4e0a99686dfe511a3cb32d022d6fd6e76aa63122a1c94d42f9c6ff77bfcfee09` |
| 25 | `src/test/java/com/senior/payplay/core/ReconciliationTest.java` | 157 | `6c47595e61ee1f9487d7d61d169df71eb97b67ae4b8d519f73a915fea4b3ce88` |
| 26 | `src/test/java/com/senior/payplay/core/RefundTest.java` | 222 | `81eac92d61427a6e3e7042260e6efbe3b0a74b8fe4bc322abbf4b4b934e98d4c` |
| 27 | `src/test/java/com/senior/payplay/core/RequestValidationTest.java` | 71 | `65597728c08d5fa785995d00da85802333d5527a13f3a7716a00270c06642bc0` |
| 28 | `src/test/java/com/senior/payplay/core/StrictJsonTest.java` | 47 | `431e2d4797cc9724c3d3ecb186ebfea3d818d27506cfcc1e43bcc193fdf9ff9c` |
| 29 | `src/test/java/com/senior/payplay/core/Waits.java` | 27 | `12d6ffdb94300ba88ca26719cb450d547a0301d4ef5317ce7f97172956dbf8ab` |
| 30 | `src/test/java/com/senior/payplay/core/WebhookSignerTest.java` | 94 | `5e89f7be51e3cc9295b08ad3427dde9a5a710e357388bba00f841b3f27272f7b` |
| 31 | `src/test/java/com/senior/payplay/core/WebhookTest.java` | 208 | `ccd05eea5b0fa43dd261737a11a6ff79270ecb19927b857c40ebb2391ce2574b` |
| 32 | `src/test/java/com/senior/payplay/domain/DomainBasicsTest.java` | 106 | `fa5f0e531f173a12e2b39f203f00c5d03d4c5aa4c442690215ad272f5c046a1e` |
| 33 | `src/test/java/com/senior/payplay/domain/PaymentRefundTest.java` | 173 | `f8815b2e7727a0a9b8042e763ba64a919b936ef8e07435873c587e3223760398` |
| 34 | `src/test/java/com/senior/payplay/domain/PaymentRequestTest.java` | 82 | `128344dc5ed9f59d97d8a5c9ba54441b8857775f3b15f08a7e203b67ef7cfd76` |
| 35 | `src/test/java/com/senior/payplay/domain/PaymentTest.java` | 223 | `1bff003d1ef57a890759f6b9cfb4549371dc1976841d5c76eeec54e2fb760b19` |
| 36 | `src/test/java/com/senior/payplay/domain/state/PaymentStateTableTest.java` | 160 | `47eef2322aff91035712dce50e22c5f208b3c2d31b956b000c807b4a68b4e4db` |
| 37 | `src/test/java/com/senior/payplay/idempotency/IdempotencyRegistryTest.java` | 227 | `571cbcf96c759a8f53c0e94994f88e177ba33245a4b721da57b6324da2a541ec` |
| 38 | `src/test/java/com/senior/payplay/lab/ArgsTest.java` | 82 | `2eaf4cc5b02dd67343d0ac4a12ae0af1726d4e929ca899f6de81a5d2584dba00` |
| 39 | `src/test/java/com/senior/payplay/lab/ChangeCostCommandTest.java` | 113 | `2e48c980066774f069d077edd9caada0cf4274089370f1408b4dbeff200caa2d` |
| 40 | `src/test/java/com/senior/payplay/lab/CliDispatchTest.java` | 92 | `f4719f96dc69ea7bbb3e145f3ee97c80af38b37b8c8b92bf83ec6ea731c4f5c1` |
| 41 | `src/test/java/com/senior/payplay/lab/CliGatewayTest.java` | 316 | `1880cff80d88477b2665a1584b9bac8f55247d1a0c9bb2764fca4f7c1631108a` |
| 42 | `src/test/java/com/senior/payplay/lab/JsonTest.java` | 45 | `f22f49f9fb7b1ed5919cf80e697ac11de320f03dce0be1a837d255a5e4450aac` |
| 43 | `src/test/java/com/senior/payplay/lab/LabTestSupport.java` | 54 | `19832008585c012a57d536bd9cc4f9760a5da4e16f3a77ad00e35ada7ae965cc` |
| 44 | `src/test/java/com/senior/payplay/lab/StubGateway.java` | 81 | `09aac1ba091850f3444d9626bcfde435ae04173d7a4ee86de454a78cfb4d4055` |
| 45 | `src/test/java/com/senior/payplay/legacy/LegacyParityTest.java` | 201 | `5d30e1e6ea087ea2ee9aa605be2e3e1ccee9a45afca9404902703c19b1c23ac4` |
| 46 | `src/test/java/com/senior/payplay/legacy/LegacyPaymentProcessorTest.java` | 439 | `04235ce52ed1053a17a9a2690a7e63a4b99328a88cac88329d2dcd4d59fe120c` |
| 47 | `src/test/java/com/senior/payplay/observer/ListenersTest.java` | 219 | `c84f5cff52c8e78006f21d025acc38ea7ba82d3e00c5d1f8ef0ba77f6272ce32` |
| 48 | `src/test/java/com/senior/payplay/observer/PaymentDomainEventTest.java` | 52 | `07a0078334d613bfc4dfd8cb0ee2ca385f9527241ff49aff1f865b4753055ddc` |
| 49 | `src/test/java/com/senior/payplay/observer/PaymentEventBusTest.java` | 152 | `f26b51e90dc2ef4b05e4cd547db61cae21dd5b87527fbfa3944a9786b4a86f30` |
| 50 | `src/test/java/com/senior/payplay/port/ProviderChargeTest.java` | 50 | `7d5d4d087b5be29f39debfa52be67e5a0e4a2dfb6e8c35d7ec469a45a2c9fbe2` |
| 51 | `src/test/java/com/senior/payplay/port/ProviderResultTest.java` | 41 | `d243aa6b9c88c51b439bdb0af35b99ba2a46fc7a884485ba9a0c60a7a89902b1` |
| 52 | `src/test/java/com/senior/payplay/provider/CapturingEmitter.java` | 41 | `7eff956d7639524cc285161ea2a55fd8d3a518ca8f69c7676fdf174e4d5e80a2` |
| 53 | `src/test/java/com/senior/payplay/provider/CardCoAdapterContractTest.java` | 60 | `b01cff66b22f698509ef57874c9a426657e6daa763ab289e48f64080aeffa794` |
| 54 | `src/test/java/com/senior/payplay/provider/ExtensibilityTest.java` | 152 | `b77d7a011e279dee4ae8e991abaac17b218574ce83b8cc3d6dfb8d14665552f1` |
| 55 | `src/test/java/com/senior/payplay/provider/FakeProvider.java` | 55 | `7bf9f580cc90138f92c826992ecbf92c695a695dc5b2864d0b008fcb89dfa41f` |
| 56 | `src/test/java/com/senior/payplay/provider/ProviderContractTest.java` | 275 | `c9d8bf0fce5fb748919e11c157083a9ae39b6d9c01a72ca0c37d6a85693e3f6a` |
| 57 | `src/test/java/com/senior/payplay/provider/ProviderFactoryTest.java` | 147 | `f5de09a961db62ae81580a3163cdf05c74ac4167173000dc2cf96de50ee24f44` |
| 58 | `src/test/java/com/senior/payplay/provider/ProviderRegistryTest.java` | 59 | `64e6372d3d1c493d386be3d32bcb69d1a9e2b65780d3c936cdbde025ab88cf1a` |
| 59 | `src/test/java/com/senior/payplay/provider/ProviderTestSupport.java` | 109 | `aed24657461974f6b7fc3a6f19a43623f276425c02825d39cfc900675641eda2` |
| 60 | `src/test/java/com/senior/payplay/provider/UpiNetAdapterContractTest.java` | 63 | `a45fd592f8fdbe7fa313e4fc6abb82f72176724609ec4d559eda202fb77bbe3d` |
| 61 | `src/test/java/com/senior/payplay/provider/WalletlyAdapterContractTest.java` | 64 | `c135cc715376edee940f7f50737fd99de96cfd00906fc5c96c39c27eafbf6651` |
| 62 | `src/test/java/com/senior/payplay/provider/ZenPayAdapterContractTest.java` | 58 | `caf11987a59072df51b8d8ad19930e717c20796a1327ae839306085bc922cfe6` |
| 63 | `src/test/java/com/senior/payplay/provider/decorator/MeteredProviderTest.java` | 132 | `daed1e3a09f63e68ac070c955e6e419616fdac26e889a7096927591526664ef9` |
| 64 | `src/test/java/com/senior/payplay/provider/decorator/ProviderMetricsTest.java` | 130 | `5ff91bf76c498a4c1c4608ffef203839a89ec0134d4fd712fa134e5c7c2212ef` |
| 65 | `src/test/java/com/senior/payplay/provider/decorator/TimeoutGuardProviderTest.java` | 205 | `291de507aa328bab0aec1206e12d929fd9c6cb66acbb218f0e85a02353215a15` |
| 66 | `src/test/java/com/senior/payplay/provider/fee/FeePolicyTest.java` | 49 | `68e2ced6cef633b8e2a5554f70345cc8604a135164df5b00fb2ba75b01fa381e` |
| 67 | `src/test/java/com/senior/payplay/provider/routing/RoutingStrategiesTest.java` | 213 | `9d2b45f6a5f149fa503507924cf4d1d6ff385d550b781697d9264a8609c05050` |
| 68 | `src/test/java/com/senior/payplay/provider/vendor/CardCoClientTest.java` | 131 | `85c03d7d30ae5edc71216f18a4afa4ff06532e2e0ef73ef0f44972e78003db60` |
| 69 | `src/test/java/com/senior/payplay/provider/vendor/UpiNetGatewayTest.java` | 152 | `350df2d665a12dbe4b405271fca103c161081e2719bcb1dce3f31bdbebd23cad` |
| 70 | `src/test/java/com/senior/payplay/provider/vendor/VendorSimulatorsTest.java` | 117 | `735c015b3abf705aa1cd2a5cf247121ee2a2ed2188d55f999e382d2f189fe06a` |
| 71 | `src/test/java/com/senior/payplay/provider/vendor/WalletlyApiTest.java` | 108 | `171922a76d61a48a1dd4fde427b1720b69c86af327aff73be889753372e07e73` |
| 72 | `src/test/java/com/senior/payplay/provider/vendor/ZenPayClientTest.java` | 101 | `84cda0f5d716a65367417c634de1c6339acdb5b90990c120a6465f7a5d888ca9` |
| 73 | `src/test/java/com/senior/payplay/support/AbstractPayPlayTest.java` | 230 | `1bf25266b3531f719428d17178c724b9bf224b568b3c07ef66c00a5369207c1b` |
| 74 | `src/test/java/com/senior/payplay/support/Asserts.java` | 45 | `e8c72d8d0658dc0dace31d68def28529750fb16374e04ee15cf5df8edbedd756` |
| 75 | `src/test/java/com/senior/payplay/support/HttpSupport.java` | 97 | `06996be259d7b80dec84fbc0edfca662e21a69f20bfc60948e712a072c82f148` |
| 76 | `src/test/java/com/senior/payplay/support/Json.java` | 54 | `6145b937cbd62ad6b859f9f4c62d35f58ba06ab870483b44f24e16b34e630af0` |
| 77 | `src/test/java/com/senior/payplay/support/RawHttp.java` | 85 | `ddd277b2e33c6d390c1b988b248feb093b28b14f3076208526eefc7f20a29de2` |
| 78 | `src/test/java/com/senior/payplay/support/StandaloneApp.java` | 68 | `7c886af05d4fef71edbc39ffafa67fdf8664f095f76d339f1d58496d80879f1a` |
| 79 | `src/test/java/com/senior/payplay/support/Waits.java` | 41 | `8b661e416a3243fe5ac079ce717712560cd33d65170f7faa6c76e66881389df2` |

## `src/test/java/com/senior/payplay/ArchitectureRulesTest.java`

`````java
package com.senior.payplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * The architecture rules of brief 3.5 as a plain JUnit test (no ArchUnit): it reads the Java sources under
 * {@code src/main/java} with {@code java.nio} (the path is relative to the working directory, which Surefire sets to the module
 * folder) and checks which {@code com.senior.payplay} packages each package refers to.
 * <ul>
 *   <li>{@code domain} and {@code domain.state} import nothing from other project packages except each other;</li>
 *   <li>{@code core} (with its sub-packages) imports nothing from {@code provider.vendor}, {@code legacy}, {@code api},
 *       {@code config}, {@code lab};</li>
 *   <li>{@code port} imports only {@code domain} and {@code provider.fee};</li>
 *   <li>{@code provider.vendor} imports nothing from {@code core}, {@code api}, {@code legacy};</li>
 *   <li>{@code api} imports nothing from {@code provider.vendor} or {@code legacy}.</li>
 * </ul>
 * A reference counts whether it is an {@code import} line or a fully qualified name in code (comment lines are skipped), so a
 * rule cannot be bypassed by writing the qualified name instead of the import. The first test asserts that the source tree is
 * there and that every checked package has files, so none of the rules can pass vacuously.
 *
 * <p>Principle shown: Dependency Inversion made executable: the core depends on ports, never on a concrete vendor.
 */
class ArchitectureRulesTest {

    private static final Path ROOT = Path.of("src", "main", "java", "com", "senior", "payplay");

    /** A project package reference such as {@code com.senior.payplay.provider.vendor.CardCoClient} (group 1 = package part). */
    private static final Pattern REFERENCE =
            Pattern.compile("com\\.senior\\.payplay\\.((?:[a-z][a-z0-9]*\\.)*[a-z][a-z0-9]*)\\.(?:[A-Z*]|\\*)");

    /** One source file: its package relative to the base package ("" for the base package itself) and its references. */
    private record Source(String pkg, String file, List<Reference> references) {
    }

    /** A referenced package (relative to the base package) and where it was found. */
    private record Reference(String pkg, int line) {
    }

    private static List<Source> sources;

    private static synchronized List<Source> sources() {
        if (sources == null) {
            assertTrue(Files.isDirectory(ROOT), "the source tree must exist (working directory "
                    + Path.of("").toAbsolutePath() + "): " + ROOT);
            try (Stream<Path> walk = Files.walk(ROOT)) {
                List<Source> found = new ArrayList<>();
                for (Path file : walk.filter(p -> p.toString().endsWith(".java")).sorted().toList()) {
                    Path parent = ROOT.relativize(file).getParent();
                    String pkg = parent == null ? "" : parent.toString().replace('\\', '.').replace('/', '.');
                    String text = Files.readString(file, StandardCharsets.UTF_8);
                    found.add(new Source(pkg, ROOT.relativize(file).toString(), references(text)));
                }
                sources = found;
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return sources;
    }

    /** Extracts the referenced project packages from a source text, skipping comment lines. */
    static List<Reference> references(String text) {
        List<Reference> result = new ArrayList<>();
        String[] lines = text.split("\\R", -1);
        boolean inBlockComment = false;
        for (int i = 0; i < lines.length; i++) {
            String trimmed = lines[i].strip();
            if (inBlockComment) {
                if (trimmed.contains("*/")) {
                    inBlockComment = false;
                }
                continue;
            }
            if (trimmed.startsWith("/*")) {
                inBlockComment = !trimmed.contains("*/");
                continue;
            }
            if (trimmed.startsWith("//") || trimmed.startsWith("*")) {
                continue;
            }
            Matcher matcher = REFERENCE.matcher(trimmed);
            while (matcher.find()) {
                result.add(new Reference(matcher.group(1), i + 1));
            }
        }
        return result;
    }

    private static boolean inPackage(String pkg, String prefix) {
        return pkg.equals(prefix) || pkg.startsWith(prefix + ".");
    }

    /** Collects violations of "files in {@code from} must not refer to a package accepted by {@code forbidden}". */
    private static List<String> violations(java.util.function.Predicate<String> from, java.util.function.Predicate<String> forbidden) {
        List<String> violations = new ArrayList<>();
        for (Source source : sources()) {
            if (!from.test(source.pkg())) {
                continue;
            }
            for (Reference reference : source.references()) {
                if (forbidden.test(reference.pkg())) {
                    violations.add(source.file() + ":" + reference.line() + " refers to " + reference.pkg());
                }
            }
        }
        return violations;
    }

    private static long count(java.util.function.Predicate<String> from) {
        return sources().stream().filter(s -> from.test(s.pkg())).count();
    }

    @Test
    void theSourceTreeIsPresentAndEveryCheckedPackageHasFiles() {
        assertTrue(Files.isDirectory(ROOT), "src/main/java must be found from the working directory: " + ROOT.toAbsolutePath());
        assertTrue(sources().size() >= 30, "too few source files to be the project: " + sources().size());
        for (String pkg : List.of("domain", "domain.state", "core", "port", "provider.vendor", "api", "provider", "config")) {
            assertTrue(count(p -> p.equals(pkg)) >= 1, "no source file in package " + pkg + ": the rule would pass vacuously");
        }
        long references = sources().stream().mapToLong(s -> s.references().size()).sum();
        assertTrue(references > 0, "no cross-package reference was recognised at all: the extractor is broken");
    }

    @Test
    void domainAndDomainStateImportNothingFromOtherProjectPackages() {
        List<String> violations = violations(p -> p.equals("domain") || p.equals("domain.state"),
                target -> !(target.equals("domain") || target.equals("domain.state")));
        assertEquals(List.of(), violations, "domain must stay free of every other project package");
    }

    @Test
    void coreDoesNotKnowVendorsLegacyTheWebLayerConfigurationOrTheLab() {
        Set<String> forbidden = Set.of("provider.vendor", "legacy", "api", "config", "lab");
        List<String> violations = violations(p -> inPackage(p, "core"),
                target -> forbidden.stream().anyMatch(prefix -> inPackage(target, prefix)));
        assertEquals(List.of(), violations, "core may depend on ports, never on a concrete vendor or on the web layer");
    }

    @Test
    void portImportsOnlyDomainAndTheFeePolicies() {
        List<String> violations = violations(p -> p.equals("port"),
                target -> !(target.equals("port") || target.equals("domain") || target.equals("provider.fee")));
        assertEquals(List.of(), violations, "port may only know domain and provider.fee");
    }

    @Test
    void vendorSimulatorsKnowNeitherCoreNorTheWebLayerNorLegacy() {
        Set<String> forbidden = Set.of("core", "api", "legacy");
        List<String> violations = violations(p -> inPackage(p, "provider.vendor"),
                target -> forbidden.stream().anyMatch(prefix -> inPackage(target, prefix)));
        assertEquals(List.of(), violations, "the adaptees must not depend on the engine that uses them");
    }

    @Test
    void theWebLayerDoesNotReachIntoVendorsOrLegacy() {
        Set<String> forbidden = Set.of("provider.vendor", "legacy");
        List<String> violations = violations(p -> inPackage(p, "api"),
                target -> forbidden.stream().anyMatch(prefix -> inPackage(target, prefix)));
        assertEquals(List.of(), violations, "api talks to the PaymentFacade seam only");
    }

    @Test
    void theReferenceExtractorSeesImportsAndQualifiedNamesAndSkipsComments() {
        String text = String.join("\n",
                "package com.senior.payplay.core;",
                "import com.senior.payplay.provider.vendor.CardCoClient;",
                "import static com.senior.payplay.domain.PaymentStatus.SUCCEEDED;",
                "import com.senior.payplay.port.*;",
                "import java.util.List;",
                "/** Mentions com.senior.payplay.legacy.LegacyPaymentProcessor in Javadoc. */",
                "/*",
                " com.senior.payplay.api.PaymentController inside a block comment",
                "*/",
                "// com.senior.payplay.config.ServiceBeans in a line comment",
                "class X { Object o = new com.senior.payplay.lab.Cli(); }");
        List<Reference> found = references(text);
        List<String> packages = found.stream().map(Reference::pkg).toList();
        assertEquals(List.of("provider.vendor", "domain", "port", "lab"), packages);
        assertEquals(2, found.get(0).line());
        assertFalse(packages.contains("legacy"));
        assertFalse(packages.contains("api"));
        assertFalse(packages.contains("config"));
    }
}
`````

## `src/test/java/com/senior/payplay/api/AdminApiTest.java`

`````java
package com.senior.payplay.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.payplay.support.AbstractPayPlayTest;
import com.senior.payplay.support.Asserts;
import com.senior.payplay.support.HttpSupport.Response;
import com.senior.payplay.support.Json;
import com.senior.payplay.support.RawHttp;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * {@code POST /api/v1/admin/reconcile} over real HTTP: token handling (401 without or with a wrong token), the report shape,
 * and the two resolutions of the brief: a lost callback (PENDING) and a provider timeout (UNKNOWN) both end SUCCEEDED because the
 * vendor's own ledger says money moved. The admin token is the per-JVM random one of the test base class.
 */
@Timeout(120)
class AdminApiTest extends AbstractPayPlayTest {

    @Test
    void aMissingOrWrongTokenIs401() {
        Asserts.error(reconcile(null), 401, "unauthorized");
        Asserts.error(reconcile("wrong-token-value"), 401, "unauthorized");
        Asserts.error(reconcile(ADMIN_TOKEN + "x"), 401, "unauthorized");
        Asserts.error(reconcile(ADMIN_TOKEN.substring(1)), 401, "unauthorized");
        // the rejected calls changed nothing and the right token still works
        assertEquals(200, reconcile(ADMIN_TOKEN).status());
    }

    @Test
    void anEmptyQueueGivesAnEmptyReportWithTheContractShape() {
        Response response = reconcile(ADMIN_TOKEN);
        assertEquals(200, response.status(), response.body());
        JsonNode report = Json.tree(response.body());
        assertEquals(List.of("examined", "resolved", "stillUnknown", "items", "ledgerMismatches"), Json.names(report));
        assertEquals(0, Json.num(report, "examined"));
        assertEquals(0, Json.num(report, "resolved"));
        assertEquals(0, Json.num(report, "stillUnknown"));
        assertEquals(0, report.path("items").size());
        assertEquals(0, report.path("ledgerMismatches").size());
        assertFalse(response.bodyContains(ADMIN_TOKEN), "the token must never be echoed");
    }

    @Test
    void aLostCallbackIsResolvedByReconciliation() {
        // Proves: brief S05-07: never001@payplay stays PENDING (the provider never calls back) until reconcile asks the vendor.
        Response pending = pay(newKey(), payBody("O1", 99_900, "UPI", "never001@payplay"));
        assertEquals(202, pending.status(), pending.body());
        String id = paymentId(pending);
        assertEquals("PENDING", statusOf(id));

        JsonNode report = Json.tree(reconcile(ADMIN_TOKEN).body());
        assertEquals(1, Json.num(report, "examined"));
        assertEquals(1, Json.num(report, "resolved"));
        assertEquals(0, Json.num(report, "stillUnknown"));
        JsonNode item = report.path("items").get(0);
        assertEquals(List.of("paymentId", "provider", "before", "after", "reason"), Json.names(item));
        assertEquals(id, Json.str(item, "paymentId"));
        assertEquals("upinet", Json.str(item, "provider"));
        assertEquals("PENDING", Json.str(item, "before"));
        assertEquals("SUCCEEDED", Json.str(item, "after"));
        assertEquals("SUCCEEDED", statusOf(id));
        assertEquals(0, report.path("ledgerMismatches").size());

        // a second pass has nothing left to do
        assertEquals(0, Json.num(Json.tree(reconcile(ADMIN_TOKEN).body()), "examined"));
    }

    @Test
    void aProviderTimeoutIsResolvedByReconciliationAndTheLedgersAgree() {
        // Proves: brief S05-05: the late card is UNKNOWN at the gateway but charged at the vendor; reconcile finds out.
        Response unknown = pay(newKey(), cardBody("tok_card_late_001"));
        assertEquals(202, unknown.status(), unknown.body());
        String id = paymentId(unknown);
        assertEquals("UNKNOWN", statusOf(id));
        assertEquals(1, vendor("cardco").path("charges").intValue());

        JsonNode report = Json.tree(reconcile(ADMIN_TOKEN).body());
        assertEquals(1, Json.num(report, "resolved"), report.toString());
        assertEquals("SUCCEEDED", statusOf(id));
        assertEquals(0, report.path("ledgerMismatches").size());
        assertEquals(1, vendor("cardco").path("charges").intValue(), "reconciliation must never charge again");
    }

    @Test
    void aTimeoutWithoutAVendorChargeIsResolvedAsFailed() {
        // Proves: brief 3.1 reconciliation: NOT_PROCESSED at the vendor (no record) resolves to FAILED not_found_at_provider.
        Response unknown = pay(newKey(), payBody("O2", 250_000, "CARD", "tok_card_timeout_001"));
        assertEquals(202, unknown.status(), unknown.body());
        String id = paymentId(unknown);
        assertEquals("UNKNOWN", statusOf(id));
        assertEquals(0, vendor("cardco").path("charges").intValue());

        JsonNode report = Json.tree(reconcile(ADMIN_TOKEN).body());
        assertEquals(1, Json.num(report, "resolved"), report.toString());
        JsonNode view = payment(id);
        assertEquals("FAILED", Json.str(view, "status"));
        assertEquals("not_found_at_provider", Json.str(view, "failureCode"));
    }

    @Test
    void theBodyIsIgnoredAndAMissingContentLengthIsTolerated() throws IOException {
        // Proves: the reconcile controller does not parse a body; a body-less POST from a plain client (no Content-Length) works.
        String raw = RawHttp.roundTrip(port(),
                RawHttp.postRequest(port(), "/api/v1/admin/reconcile", null, "", "X-Admin-Token: " + ADMIN_TOKEN), Duration.ofSeconds(5));
        assertEquals(200, RawHttp.status(raw), raw);
        assertTrue(RawHttp.body(raw).contains("\"examined\":0"), raw);
        Response withGarbage = http.post("/api/v1/admin/reconcile", "this is not json", java.util.Map.of("X-Admin-Token", ADMIN_TOKEN));
        assertEquals(200, withGarbage.status(), withGarbage.body());
    }
}
`````

## `src/test/java/com/senior/payplay/api/InputHardeningTest.java`

`````java
package com.senior.payplay.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.payplay.support.AbstractPayPlayTest;
import com.senior.payplay.support.Asserts;
import com.senior.payplay.support.HttpSupport.Response;
import com.senior.payplay.support.Json;
import com.senior.payplay.support.RawHttp;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * The web layer's input hardening over real HTTP and raw sockets: idempotency key and waitMs grammar, the strict JSON reader
 * (syntax, duplicate key, trailing token, unknown property, wrong type, empty body), media types, the 411 and 413 body limits
 * (which answer before any token or JSON check), request id echo, no-store caching and the no-echo rule for instruments.
 */
@Timeout(120)
class InputHardeningTest extends AbstractPayPlayTest {

    private static final String VALID = cardBody("tok_card_ok_001");

    private Response payRaw(String body) {
        return pay(newKey(), body);
    }

    @Test
    void anInvalidIdempotencyKeyIs400() {
        Asserts.error(http.post("/api/v1/payments", VALID, Map.of()), 400, "invalid_idempotency_key");
        for (String key : List.of("short", "bad key with spaces", "bad/key/with/slashes", "k".repeat(65), "k".repeat(7))) {
            Asserts.error(pay(key, VALID), 400, "invalid_idempotency_key");
        }
        assertEquals(0, labStats().path("payments").path("total").intValue(), "a rejected key must not create a payment");
        // the boundaries 8 and 64 are valid
        assertEquals(201, pay("k".repeat(8), VALID).status());
        reset();
        assertEquals(201, pay("k".repeat(64), VALID).status());
    }

    @Test
    void anInvalidWaitMsIs400AndTheBoundariesAreAccepted() {
        for (String wait : List.of("abc", "-1", "5001", "", "1.5", "99999", "1e3")) {
            Asserts.error(pay(newKey(), VALID, "waitMs=" + wait), 400, "invalid_wait");
        }
        assertEquals(201, pay(newKey(), VALID, "waitMs=0").status());
    }

    @Test
    void syntaxErrorsEmptyBodyDuplicateKeysAndTrailingTokensAreMalformedJson() {
        Asserts.error(payRaw("{\"orderId\":"), 400, "malformed_json");
        Asserts.error(payRaw("not json at all"), 400, "malformed_json");
        Asserts.error(payRaw(""), 400, "malformed_json");
        Asserts.error(payRaw("   "), 400, "malformed_json");
        Asserts.error(payRaw(VALID + " {}"), 400, "malformed_json");
        Asserts.error(payRaw(VALID + "x"), 400, "malformed_json");
        // duplicate key: the second orderId must not silently win
        Asserts.error(payRaw(VALID.replace("{", "{\"orderId\":\"O2\",")), 400, "malformed_json");
        assertEquals(0, labStats().path("payments").path("total").intValue());
    }

    @Test
    void wrongShapesUnknownPropertiesAndWrongTypesAreInvalidRequest() {
        Asserts.error(payRaw("[]"), 400, "invalid_request");
        Asserts.error(payRaw("\"text\""), 400, "invalid_request");
        Asserts.error(payRaw("null"), 400, "invalid_request");
        Asserts.error(payRaw(VALID.replace("}", ",\"extra\":1}")), 400, "invalid_request");
        Asserts.error(payRaw(VALID.replace("\"amount\":99900", "\"amount\":\"99900\"")), 400, "invalid_request");
        Asserts.error(payRaw(VALID.replace("\"amount\":99900", "\"amount\":99900.5")), 400, "invalid_request");
        Asserts.error(payRaw(VALID.replace("\"amount\":99900", "\"amount\":99900000000000000000000")), 400, "invalid_request");
        Asserts.error(payRaw(VALID.replace("\"amount\":99900", "\"amount\":null")), 400, "invalid_request");
        Asserts.error(payRaw(VALID.replace(",\"instrument\":\"tok_card_ok_001\"", "")), 400, "invalid_request");
        Asserts.error(payRaw(VALID.replace("\"currency\":\"INR\"", "\"currency\":356")), 400, "invalid_request");
        Asserts.error(payRaw(VALID.replace("\"orderId\":\"O1\"", "\"orderId\":null")), 400, "invalid_request");
        Asserts.error(payRaw(VALID.replace("}", ",\"provider\":7}")), 400, "invalid_request");
        assertEquals(0, labStats().path("payments").path("total").intValue());
    }

    @Test
    void onlyApplicationJsonWithUtf8IsAccepted() {
        String key = newKey();
        Asserts.error(http.post("/api/v1/payments", VALID, Map.of("Idempotency-Key", key, "Content-Type", "text/plain")),
                415, "unsupported_media_type");
        Asserts.error(http.post("/api/v1/payments", VALID, Map.of("Idempotency-Key", key, "Content-Type", "application/xml")),
                415, "unsupported_media_type");
        Asserts.error(http.post("/api/v1/payments", VALID,
                Map.of("Idempotency-Key", key, "Content-Type", "application/json; charset=ISO-8859-1")), 415, "unsupported_media_type");
        Asserts.error(http.post("/api/v1/payments", VALID, Map.of("Idempotency-Key", key, "Content-Type", "garbage")),
                415, "unsupported_media_type");
        // the media type is checked before the key and the JSON
        Asserts.error(http.post("/api/v1/payments", "not json", Map.of("Content-Type", "text/plain")), 415, "unsupported_media_type");
        Response ok = http.post("/api/v1/payments", VALID,
                Map.of("Idempotency-Key", key, "Content-Type", "application/json;charset=UTF-8"));
        assertEquals(201, ok.status(), ok.body());
    }

    @Test
    void aMissingContentLengthIs411BeforeAnyOtherCheck() throws IOException {
        // Proves: brief 3.1: no Content-Length (what a chunked client sends) is 411 length_required, even without a key or JSON.
        String raw = RawHttp.roundTrip(port(), RawHttp.postRequest(port(), "/api/v1/payments", null, ""), Duration.ofSeconds(5));
        assertEquals(411, RawHttp.status(raw), raw);
        assertTrue(RawHttp.body(raw).contains("\"error\":\"length_required\""), raw);
        String refund = RawHttp.roundTrip(port(),
                RawHttp.postRequest(port(), "/api/v1/payments/PAY-000001/refunds", null, ""), Duration.ofSeconds(5));
        assertEquals(411, RawHttp.status(refund), refund);
        String webhook = RawHttp.roundTrip(port(), RawHttp.postRequest(port(), "/webhooks/upinet", null, ""), Duration.ofSeconds(5));
        assertEquals(411, RawHttp.status(webhook), webhook);
    }

    @Test
    void anOversizeBodyIs413BeforeAnyTokenOrJsonCheck() throws IOException {
        // Proves: brief 3.1: more than 4096 bytes is 413 payload_too_large and is decided from the header, before the admin
        // token (401) or the JSON (400) are looked at; exactly 4096 bytes is not rejected by the filter.
        String big = "a".repeat(5_000);
        String payments = RawHttp.roundTrip(port(), RawHttp.postRequest(port(), "/api/v1/payments", "5000", big), Duration.ofSeconds(5));
        assertEquals(413, RawHttp.status(payments), payments);
        assertTrue(RawHttp.body(payments).contains("\"error\":\"payload_too_large\""), payments);

        String admin = RawHttp.roundTrip(port(), RawHttp.postRequest(port(), "/api/v1/admin/reconcile", "5000", big), Duration.ofSeconds(5));
        assertEquals(413, RawHttp.status(admin), admin);

        String webhook = RawHttp.roundTrip(port(), RawHttp.postRequest(port(), "/webhooks/upinet", "5000", big), Duration.ofSeconds(5));
        assertEquals(413, RawHttp.status(webhook), webhook);

        String atLimit = RawHttp.roundTrip(port(), RawHttp.postRequest(port(), "/api/v1/payments", "4096", "a".repeat(4_096)),
                Duration.ofSeconds(5));
        assertNotEquals(413, RawHttp.status(atLimit), atLimit);
        assertEquals(400, RawHttp.status(atLimit), "the filter lets it through, the strict reader rejects the content: " + atLimit);
    }

    @Test
    void theRequestIdIsEchoedWhenValidAndReplacedWhenNot() {
        Response echoed = http.get("/api/v1/providers", Map.of("X-Request-Id", "my-req_01"));
        assertEquals("my-req_01", echoed.header("X-Request-Id"));
        Response onError = http.get("/api/v1/payments/PAY-000999", Map.of("X-Request-Id", "err-77"));
        assertEquals("err-77", onError.header("X-Request-Id"));

        String uuid = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";
        for (String bad : List.of("bad id with spaces", "x".repeat(65), "semi;colon")) {
            Response replaced = http.get("/api/v1/providers", Map.of("X-Request-Id", bad));
            assertNotEquals(bad, replaced.header("X-Request-Id"));
            assertTrue(replaced.header("X-Request-Id").matches(uuid), replaced.header("X-Request-Id"));
        }
        Response generated = http.get("/api/v1/providers");
        assertTrue(generated.header("X-Request-Id").matches(uuid), generated.header("X-Request-Id"));
    }

    @Test
    void everyApiAndWebhookResponseIsNoStore() {
        assertEquals("no-store", http.get("/api/v1/providers").header("Cache-Control"));
        assertEquals("no-store", http.get("/api/v1/payments/PAY-000999").header("Cache-Control"));
        assertEquals("no-store", pay(newKey(), "{").header("Cache-Control"));
        assertEquals("no-store", signedWebhook("upinet", webhookBody("evt-nostore-1", "PAY-000999", "payment.succeeded")).header("Cache-Control"));
        assertEquals("no-store", http.get("/api/v1/nothing-here").header("Cache-Control"));
    }

    @Test
    void aCardNumberLikeInstrumentIsRejectedAndNeverEchoed() {
        // Proves: brief S05-12: a 16-digit PAN-like instrument is invalid_instrument and appears in no body and no statistic.
        String pan = "4111111111111111";
        Response response = pay(newKey(), payBody("O1", 99_900, "CARD", pan));
        Asserts.error(response, 400, "invalid_instrument");
        assertFalse(response.body().contains(pan));
        assertFalse(response.body().contains("4111"));
        assertFalse(http.get("/lab/stats").body().contains(pan));
        assertFalse(http.get("/api/v1/payments?orderId=O1").body().contains(pan));
    }

    @Test
    void noErrorBodyLeaksInternals() {
        List<Response> errors = List.of(
                pay(newKey(), "{"),
                pay("bad", VALID),
                pay(newKey(), VALID, "waitMs=x"),
                http.get("/api/v1/payments/PAY-000999"),
                http.get("/api/v1/payments/zzz"),
                http.get("/api/v1/nothing-here"),
                http.send("PUT", "/api/v1/providers", "{}", Map.of()),
                reconcile(null),
                reconcile("wrong-token-value"),
                signedWebhook("upinet", "{}"));
        assertEquals(10, errors.size());
        for (Response response : errors) {
            assertTrue(response.status() >= 400 && response.status() < 500, response.status() + " " + response.body());
            Asserts.noInternals(response);
            assertNotNull(Json.str(Json.tree(response.body()), "error"));
        }
    }

    private void reset() {
        labReset.resetAll();
    }
}
`````

## `src/test/java/com/senior/payplay/api/LabApiTest.java`

`````java
package com.senior.payplay.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.payplay.support.AbstractPayPlayTest;
import com.senior.payplay.support.Asserts;
import com.senior.payplay.support.HttpSupport.Response;
import com.senior.payplay.support.Json;
import com.senior.payplay.support.Waits;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * The lab endpoints over real HTTP (lab mode on): statistics as JSON and as flat lines, the reset endpoints, the runtime
 * routing switch, vendor steering, the faulty-listener switch and the pattern catalog.
 */
@Timeout(120)
class LabApiTest extends AbstractPayPlayTest {

    private static final List<String> STATUSES = List.of("CREATED", "PENDING", "SUCCEEDED", "DECLINED", "FAILED", "UNKNOWN",
            "PARTIALLY_REFUNDED", "REFUNDED");

    /** The flat statistics as a path-to-value map (insertion order = response order). */
    private Map<String, String> flat() {
        Response response = http.get("/lab/stats?format=flat");
        assertEquals(200, response.status(), response.body());
        Map<String, String> map = new java.util.LinkedHashMap<>();
        for (String line : response.body().split("\\R")) {
            if (line.isBlank()) {
                continue;
            }
            int eq = line.indexOf('=');
            assertTrue(eq > 0, "a flat line must be path=value: '" + line + "'");
            map.put(line.substring(0, eq), line.substring(eq + 1));
        }
        return map;
    }

    @Test
    void statsJsonHasTheDocumentedShapeAndReflectsOnePayment() {
        // Proves: brief 3.6: block names and order, all eight statuses present, and numbers that follow one card payment.
        JsonNode empty = labStats();
        assertEquals(List.of("engine", "routing", "providersEnabled", "payments", "idempotency", "bus", "providers", "webhooks",
                "receipts", "requests"), Json.names(empty));
        assertEquals("refactored", Json.str(empty, "engine"));
        assertEquals("BY_METHOD", Json.str(empty, "routing"));
        assertEquals(List.of("total", "byStatus"), Json.names(empty.path("payments")));
        assertEquals(STATUSES.size(), empty.path("payments").path("byStatus").size());
        for (String status : STATUSES) {
            assertEquals(0, Json.num(empty.path("payments").path("byStatus"), status), status);
        }
        assertEquals(List.of("replays", "entries"), Json.names(empty.path("idempotency")));
        assertEquals(List.of("listeners", "listenerFailures", "byType"), Json.names(empty.path("bus")));
        assertEquals(4, Json.num(empty.path("bus"), "listeners"));
        assertEquals(List.of("issued"), Json.names(empty.path("receipts")));
        assertEquals(List.of("total", "inFlight", "maxInFlight", "byStatus"), Json.names(empty.path("requests")));

        assertEquals(201, payCard("tok_card_ok_001").status());
        JsonNode after = labStats();
        assertEquals(1, Json.num(after.path("payments"), "total"));
        assertEquals(1, Json.num(after.path("payments").path("byStatus"), "SUCCEEDED"));
        assertEquals(1, Json.num(after.path("idempotency"), "entries"));
        assertEquals(1, Json.num(after.path("receipts"), "issued"));
        assertEquals(0, Json.num(after.path("bus"), "listenerFailures"));
        assertTrue(after.path("bus").path("byType").has("payment.created"), after.path("bus").toString());
        assertTrue(after.path("bus").path("byType").has("payment.state_changed"), after.path("bus").toString());
        assertTrue(after.path("providers").path("cardco").path("calls").intValue() >= 1, after.path("providers").toString());
    }

    @Test
    void statsFlatIsSortedPathValueLinesAndTheFormatIsValidated() {
        Response response = http.get("/lab/stats?format=flat");
        assertEquals(200, response.status(), response.body());
        assertTrue(response.header("Content-Type").startsWith("text/plain"), response.header("Content-Type"));
        Map<String, String> flat = flat();
        List<String> keys = new ArrayList<>(flat.keySet());
        List<String> sorted = new ArrayList<>(keys);
        sorted.sort(String::compareTo);
        assertEquals(sorted, keys, "flat lines are sorted by path");
        assertEquals("refactored", flat.get("engine"));
        assertEquals("cardco,upinet,walletly", flat.get("providersEnabled"));
        assertEquals("0", flat.get("payments.byStatus.UNKNOWN"));
        assertEquals("0", flat.get("bus.listenerFailures"));
        assertEquals("0", flat.get("webhooks.rejected"));
        assertEquals("0", flat.get("requests.total"));

        assertEquals(200, http.get("/lab/stats?format=json").status());
        Asserts.error(http.get("/lab/stats?format=xml"), 400, "invalid_request");
        Asserts.error(http.get("/lab/stats?format="), 400, "invalid_request");
    }

    @Test
    void requestCountersCountApiTrafficOnlyAndPublishTheTotalLast() {
        // Proves: requests.total counts /api/v1 and /webhooks (not /lab); byStatus agrees; written by another thread: bounded poll.
        assertEquals(200, http.get("/api/v1/providers").status());
        assertEquals(200, http.get("/api/v1/providers").status());
        assertEquals(404, http.get("/api/v1/payments/PAY-000999").status());
        assertEquals(200, http.get("/lab/config").status());
        Waits.until(3_000, () -> "3".equals(flat().get("requests.total")), () -> flat().toString());
        Map<String, String> flat = flat();
        assertEquals("3", flat.get("requests.total"), "the /lab request must not be counted: " + flat);
        assertEquals("2", flat.get("requests.byStatus.200"));
        assertEquals("1", flat.get("requests.byStatus.404"));
        assertEquals("0", flat.get("requests.inFlight"));
        assertTrue(Integer.parseInt(flat.get("requests.maxInFlight")) >= 1, flat.toString());

        Response reset = http.post("/lab/stats/reset", null, Map.of());
        assertEquals(200, reset.status(), reset.body());
        assertEquals("{\"status\":\"reset\"}", reset.body());
        assertEquals("0", flat().get("requests.total"));
    }

    @Test
    void labResetForgetsPaymentsKeysAndVendorState() {
        assertEquals(201, payCard("tok_card_ok_001").status());
        assertEquals(1, vendor("cardco").path("charges").intValue());
        assertEquals(200, vendorMode("cardco", "mode=DOWN").status());
        assertEquals(200, http.post("/lab/config?routing=FAILOVER", null, Map.of()).status());

        Response reset = http.post("/lab/reset", null, Map.of());
        assertEquals(200, reset.status(), reset.body());
        assertEquals("{\"status\":\"reset\",\"orders\":3}", reset.body());

        Asserts.error(http.get("/api/v1/payments/PAY-000001"), 404, "payment_not_found");
        assertEquals(0, vendor("cardco").path("charges").intValue());
        assertEquals("UP", Json.str(vendor("cardco"), "mode").toUpperCase());
        assertEquals("BY_METHOD", Json.str(Json.tree(http.get("/lab/config").body()), "routing"));
        assertEquals(0, labStats().path("idempotency").path("entries").intValue());
        // ids restart at 1 and the same order can be paid again
        Response again = payCard("tok_card_ok_001");
        assertEquals("PAY-000001", paymentId(again));
    }

    @Test
    void configShowsTheEffectiveSettingsWithoutSecrets() {
        Response response = http.get("/lab/config");
        assertEquals(200, response.status(), response.body());
        JsonNode config = Json.tree(response.body());
        assertEquals(List.of("engine", "routing", "providersEnabled", "providersAvailable", "providerTimeoutMs",
                "idempotencyWaitMs", "minReconcileAgeMs", "faultyListener"), Json.names(config));
        assertEquals("refactored", Json.str(config, "engine"));
        assertEquals("BY_METHOD", Json.str(config, "routing"));
        assertEquals(3, config.path("providersEnabled").size());
        assertEquals(4, config.path("providersAvailable").size());
        assertEquals(800, Json.num(config, "providerTimeoutMs"));
        assertEquals(3_000, Json.num(config, "idempotencyWaitMs"));
        assertEquals(0, Json.num(config, "minReconcileAgeMs"));
        assertFalse(config.path("faultyListener").booleanValue());
        assertFalse(response.bodyContains(WEBHOOK_SECRET), "no secret in the config");
        assertFalse(response.bodyContains(ADMIN_TOKEN), "no secret in the config");
        assertFalse(http.get("/lab/stats").bodyContains(WEBHOOK_SECRET));
    }

    @Test
    void theRoutingModeSwitchesAtRuntimeAndBadRequestsAreRejected() {
        for (String mode : List.of("FAILOVER", "LOWEST_FEE", "BY_METHOD")) {
            Response response = http.post("/lab/config?routing=" + mode, null, Map.of());
            assertEquals(200, response.status(), response.body());
            assertEquals(mode, Json.str(Json.tree(response.body()), "routing"));
            assertEquals(mode, Json.str(Json.tree(http.get("/lab/config").body()), "routing"));
            assertEquals(mode, Json.str(labStats(), "routing"));
        }
        // with zenpay not enabled every mode still routes a card to cardco
        assertEquals(200, http.post("/lab/config?routing=LOWEST_FEE", null, Map.of()).status());
        assertEquals("cardco", Json.str(Json.tree(payCard("tok_card_ok_001").body()), "provider"));

        Asserts.error(http.post("/lab/config?routing=ROUND_ROBIN", null, Map.of()), 400, "invalid_request");
        Asserts.error(http.post("/lab/config?routing=failover", null, Map.of()), 400, "invalid_request");
        Asserts.error(http.post("/lab/config", null, Map.of()), 400, "invalid_request");
        Asserts.error(http.post("/lab/config?routing=FAILOVER&timeout=1", null, Map.of()), 400, "invalid_request");
        Asserts.error(http.post("/lab/config?other=1", null, Map.of()), 400, "invalid_request");
        assertEquals("LOWEST_FEE", Json.str(Json.tree(http.get("/lab/config").body()), "routing"), "rejected requests change nothing");
    }

    @Test
    void vendorsListLedgersAndModesCanBeSteered() {
        // Proves: brief 3.6: four snapshots ascending by name; DOWN makes the vendor refuse, so the payment FAILS with no charge.
        Response list = http.get("/lab/vendors");
        assertEquals(200, list.status(), list.body());
        JsonNode items = Json.tree(list.body()).path("items");
        assertEquals(4, items.size());
        assertEquals(List.of("cardco", "upinet", "walletly", "zenpay"),
                List.of(Json.str(items.get(0), "name"), Json.str(items.get(1), "name"),
                        Json.str(items.get(2), "name"), Json.str(items.get(3), "name")));
        assertEquals(List.of("name", "mode", "delayMs", "charges", "chargedTotal", "uniqueMerchantRefs", "refunds", "refundedTotal"),
                Json.names(items.get(0)));

        Response down = vendorMode("cardco", "mode=DOWN");
        assertEquals(200, down.status(), down.body());
        assertEquals("DOWN", Json.str(Json.tree(down.body()), "mode").toUpperCase());
        Response failed = pay(newKey(), cardBody("tok_card_ok_001"));
        assertEquals(201, failed.status(), failed.body());
        assertEquals("FAILED", Json.str(Json.tree(failed.body()), "status"));
        assertEquals(0, vendor("cardco").path("charges").intValue());

        Response slow = vendorMode("walletly", "mode=SLOW&delayMs=100");
        assertEquals(200, slow.status(), slow.body());
        assertEquals("SLOW", Json.str(Json.tree(slow.body()), "mode").toUpperCase());
        assertEquals(100, Json.num(Json.tree(slow.body()), "delayMs"));

        Response reset = http.post("/lab/vendors/reset", null, Map.of());
        assertEquals(200, reset.status(), reset.body());
        assertEquals("UP", Json.str(vendor("cardco"), "mode").toUpperCase());
        assertEquals("UP", Json.str(vendor("walletly"), "mode").toUpperCase());
        // the vendors reset does not forget payments
        assertEquals("FAILED", statusOf("PAY-000001"));
    }

    @Test
    void vendorModeRequestsAreValidated() {
        Asserts.error(vendorMode("cardco", "mode=FAST"), 400, "invalid_request");
        Asserts.error(vendorMode("cardco", "mode=down"), 400, "invalid_request");
        Asserts.error(vendorMode("cardco", ""), 400, "invalid_request");
        Asserts.error(vendorMode("cardco", "mode=UP&delayMs=10"), 400, "invalid_request");
        Asserts.error(vendorMode("cardco", "mode=SLOW&delayMs=5001"), 400, "invalid_request");
        Asserts.error(vendorMode("cardco", "mode=SLOW&delayMs=abc"), 400, "invalid_request");
        Asserts.error(vendorMode("nopay", "mode=DOWN"), 404, "unknown_provider");
        assertEquals("UP", Json.str(vendor("cardco"), "mode").toUpperCase(), "rejected requests change nothing");
    }

    @Test
    void theFaultyListenerIsCountedButNeverBreaksAPayment() {
        // Proves: brief 3.5: a failing listener is isolated; the other listeners still count every event.
        Response on = http.post("/lab/listeners/faulty?enabled=true", null, Map.of());
        assertEquals(200, on.status(), on.body());
        assertEquals("{\"faultyListener\":true}", on.body());
        assertTrue(Json.tree(http.get("/lab/config").body()).path("faultyListener").booleanValue());

        Response paid = payCard("tok_card_ok_001");
        assertEquals(201, paid.status(), paid.body());
        assertEquals("SUCCEEDED", Json.str(Json.tree(paid.body()), "status"));
        JsonNode bus = labStats().path("bus");
        assertTrue(bus.path("listenerFailures").intValue() > 0, bus.toString());
        assertTrue(bus.path("byType").path("payment.created").longValue() >= 1, bus.toString());
        assertEquals(1, Json.num(labStats().path("receipts"), "issued"), "the receipt listener runs before the faulty one");

        Response off = http.post("/lab/listeners/faulty?enabled=false", null, Map.of());
        assertEquals("{\"faultyListener\":false}", off.body());
        Asserts.error(http.post("/lab/listeners/faulty?enabled=maybe", null, Map.of()), 400, "invalid_request");
        Asserts.error(http.post("/lab/listeners/faulty", null, Map.of()), 400, "invalid_request");
    }

    @Test
    void thePatternCatalogListsElevenGroupsAndEveryClassExists() {
        // Proves: brief 3.5 / S05-11: each pattern group with its classes, "exists":true for each (Class.forName), none false.
        Response response = http.get("/lab/patterns");
        assertEquals(200, response.status(), response.body());
        JsonNode patterns = Json.tree(response.body()).path("patterns");
        List<String> names = new ArrayList<>();
        for (JsonNode pattern : patterns) {
            names.add(Json.str(pattern, "pattern"));
            assertTrue(pattern.path("classes").size() > 0, "no classes for " + Json.str(pattern, "pattern"));
            for (JsonNode entry : pattern.path("classes")) {
                assertTrue(Json.str(entry, "class").startsWith("com.senior.payplay."), Json.str(entry, "class"));
                assertTrue(entry.path("exists").booleanValue(), "missing class: " + Json.str(entry, "class"));
            }
        }
        assertEquals(List.of("Strategy", "Factory", "Adapter", "Decorator", "Observer", "Builder", "State", "Template Method",
                "Dependency Inversion", "SOLID", "GRASP"), names);
        assertFalse(response.bodyContains("\"exists\":false"));
    }
}
`````

## `src/test/java/com/senior/payplay/api/LabDisabledTest.java`

`````java
package com.senior.payplay.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.payplay.PayPlayApplication;
import com.senior.payplay.support.AbstractPayPlayTest;
import com.senior.payplay.support.Asserts;
import com.senior.payplay.support.HttpSupport;
import com.senior.payplay.support.HttpSupport.Response;
import com.senior.payplay.support.Json;
import com.senior.payplay.support.StandaloneApp;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.annotation.DirtiesContext;

/**
 * The secure defaults on a context with lab mode OFF: every method on {@code /lab/**} answers 404 {@code not_found}, only
 * {@code health} is exposed by the actuator, the API itself keeps working, and with no admin token configured the reconcile
 * endpoint answers 503 (a second, standalone context is started for that case). Own context, closed after the class.
 */
@SpringBootTest(
        classes = PayPlayApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            AbstractPayPlayTest.P_ADDRESS,
            AbstractPayPlayTest.P_LAB_OFF
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(120)
class LabDisabledTest extends AbstractPayPlayTest {

    @Test
    void everyMethodOnLabPathsIs404NotFoundWhenLabModeIsOff() {
        // Proves: brief 3.6: without payplay.lab.enabled=true no /lab/** request is served, whatever the method or the depth.
        List<String> paths = List.of("/lab", "/lab/", "/lab/stats", "/lab/stats?format=flat", "/lab/config", "/lab/reset",
                "/lab/patterns", "/lab/vendors", "/lab/vendors/cardco/mode?mode=DOWN", "/lab/listeners/faulty?enabled=true",
                "/lab/deep/unknown/path");
        for (String path : paths) {
            for (String method : List.of("GET", "POST", "PUT", "DELETE", "PATCH")) {
                Response response = http.send(method, path, null, Map.of());
                Asserts.error(response, 404, "not_found");
            }
        }
        // and the 404s did not change or reset anything
        assertEquals(201, pay(newKey(), cardBody("tok_card_ok_001")).status());
        assertEquals(404, http.post("/lab/reset", null, Map.of()).status());
        assertEquals("SUCCEEDED", statusOf("PAY-000001"));
    }

    @Test
    void theApiKeepsWorkingAndOnlyHealthIsExposed() {
        assertEquals(200, http.get("/api/v1/providers").status());
        Response health = http.get("/actuator/health");
        assertEquals(200, health.status(), health.body());
        assertEquals("UP", Json.str(Json.tree(health.body()), "status"));
        assertFalse(health.bodyContains("components"), health.body());
        for (String endpoint : List.of("env", "beans", "metrics", "mappings", "configprops", "heapdump", "loggers")) {
            assertEquals(404, http.get("/actuator/" + endpoint).status(), endpoint);
        }
    }

    @Test
    void withoutAnAdminTokenReconcileIs503AndNothingElseChanges() {
        // Proves: brief 3.1: a blank payplay.admin-token disables the endpoint (503 admin_disabled), with or without a header.
        try (ConfigurableApplicationContext other = StandaloneApp.start(WebApplicationType.SERVLET, "payplay.admin-token=")) {
            HttpSupport otherHttp = new HttpSupport(StandaloneApp.port(other));
            Asserts.error(otherHttp.post("/api/v1/admin/reconcile", "", Map.of()), 503, "admin_disabled");
            Asserts.error(otherHttp.post("/api/v1/admin/reconcile", "", Map.of("X-Admin-Token", "anything-at-all-123")), 503,
                    "admin_disabled");
            Asserts.error(otherHttp.post("/api/v1/admin/reconcile", "", Map.of("X-Admin-Token", ADMIN_TOKEN)), 503, "admin_disabled");
            // reading still works and lab mode is off here too
            assertEquals(200, otherHttp.get("/api/v1/providers").status());
            assertEquals(404, otherHttp.get("/lab/stats").status());
            assertTrue(otherHttp.get("/lab/stats").bodyContains("not_found"));
        }
    }
}
`````

## `src/test/java/com/senior/payplay/api/LegacyEngineTest.java`

`````java
package com.senior.payplay.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.senior.payplay.PayPlayApplication;
import com.senior.payplay.support.AbstractPayPlayTest;
import com.senior.payplay.support.Asserts;
import com.senior.payplay.support.HttpSupport.Response;
import com.senior.payplay.support.Json;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import tools.jackson.databind.JsonNode;

/**
 * The legacy engine (the coupled if/else baseline) behind the same web layer: a context with {@code payplay.engine=legacy} and
 * lab mode on answers the same JSON shapes as the refactored engine (it implements the same {@code PaymentFacade}), and
 * shows the defects that are the lesson (no idempotency, a timeout treated as FAILED, no webhooks, no events). Own context,
 * closed after the class.
 */
@SpringBootTest(
        classes = PayPlayApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            AbstractPayPlayTest.P_ADDRESS,
            AbstractPayPlayTest.P_LAB_ON,
            AbstractPayPlayTest.P_ENGINE_LEGACY
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(120)
class LegacyEngineTest extends AbstractPayPlayTest {

    private static final List<String> PAYMENT_VIEW_NAMES = List.of("paymentId", "orderId", "amount", "currency", "method",
            "instrumentMask", "provider", "fee", "status", "refundedAmount", "failureCode", "createdAt", "updatedAt");

    @Test
    void theLabReportsTheLegacyEngine() {
        assertEquals("legacy", Json.str(Json.tree(http.get("/lab/config").body()), "engine"));
        assertEquals("legacy", Json.str(labStats(), "engine"));
    }

    @Test
    void theHappyPathTableGivesTheSameShapesAndStatusClasses() {
        // Proves: brief 3.4/S05-06: same JSON shapes and the same status classes for ok, decline and invalid instrument.
        Response card = pay(newKey(), cardBody("tok_card_ok_001"));
        assertEquals(201, card.status(), card.body());
        JsonNode cardJson = Json.tree(card.body());
        assertEquals(PAYMENT_VIEW_NAMES, Json.names(cardJson));
        assertEquals("SUCCEEDED", Json.str(cardJson, "status"));
        assertEquals("CARD", Json.str(cardJson, "method"));
        assertEquals(99_900, Json.num(cardJson, "amount"));
        assertEquals("INR", Json.str(cardJson, "currency"));
        assertEquals("/api/v1/payments/" + Json.str(cardJson, "paymentId"), card.header("Location"));
        assertEquals("no-store", card.header("Cache-Control"));

        labReset.resetAll();
        Response declined = pay(newKey(), cardBody("tok_card_decline_001"));
        assertEquals(201, declined.status(), declined.body());
        assertEquals(PAYMENT_VIEW_NAMES, Json.names(Json.tree(declined.body())));
        assertEquals("DECLINED", Json.str(Json.tree(declined.body()), "status"));

        labReset.resetAll();
        Asserts.error(pay(newKey(), cardBody("not-an-instrument")), 400, "invalid_instrument");

        labReset.resetAll();
        Response wallet = pay(newKey(), payBody("O1", 99_900, "WALLET", "wal_ok_001"));
        assertEquals(201, wallet.status(), wallet.body());
        assertEquals(PAYMENT_VIEW_NAMES, Json.names(Json.tree(wallet.body())));
        assertEquals("SUCCEEDED", Json.str(Json.tree(wallet.body()), "status"));
        assertEquals("SUCCEEDED", Json.str(payment(paymentId(wallet)), "status"));
    }

    @Test
    void theBaselineHasNoIdempotencyAndTreatsATimeoutAsAFailure() {
        // Proves: brief 3.4 (the defects are the lesson): the same key charges twice; a timeout is FAILED and a customer retry
        // charges again (two distinct merchant references at the vendor).
        String key = newKey();
        Response first = pay(key, cardBody("tok_card_ok_001"));
        Response second = pay(key, cardBody("tok_card_ok_001"));
        assertEquals(201, first.status(), first.body());
        assertEquals(201, second.status(), second.body());
        assertNull(second.header("Idempotent-Replay"));
        assertNotEquals(paymentId(first), paymentId(second));
        assertEquals(2, vendor("cardco").path("charges").intValue());

        labReset.resetAll();
        Response timedOut = pay(newKey(), cardBody("tok_card_late_001"));
        assertEquals(201, timedOut.status(), timedOut.body());
        assertEquals("FAILED", Json.str(Json.tree(timedOut.body()), "status"));
        Response retry = pay(newKey(), cardBody("tok_card_late_001"));
        assertEquals(201, retry.status(), retry.body());
        assertEquals(2, vendor("cardco").path("charges").intValue());
        assertEquals(2, vendor("cardco").path("uniqueMerchantRefs").intValue());
    }

    @Test
    void whatTheBaselineLacksIsAnsweredInTheSameShapes() {
        String id = paymentId(pay(newKey(), cardBody("tok_card_ok_001")));

        // no webhook support
        Asserts.error(signedWebhook("upinet", webhookBody("evt-legacy-001", id, "payment.succeeded")), 404, "not_found");

        // no state machine, so no events: still the same wrapper shape
        Response events = http.get("/api/v1/payments/" + id + "/events");
        assertEquals(200, events.status(), events.body());
        assertEquals(id, Json.str(Json.tree(events.body()), "paymentId"));
        assertEquals(0, Json.tree(events.body()).path("items").size());

        // a fixed list of the three default providers
        JsonNode providers = Json.tree(http.get("/api/v1/providers").body()).path("items");
        assertEquals(3, providers.size());

        // reconciliation is an empty report
        Response report = reconcile(ADMIN_TOKEN);
        assertEquals(200, report.status(), report.body());
        assertEquals(0, Json.num(Json.tree(report.body()), "examined"));
        assertEquals(0, Json.tree(report.body()).path("items").size());
        assertEquals(0, Json.tree(report.body()).path("ledgerMismatches").size());
    }
}
`````

## `src/test/java/com/senior/payplay/api/PaymentApiTest.java`

`````java
package com.senior.payplay.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.payplay.support.AbstractPayPlayTest;
import com.senior.payplay.support.Asserts;
import com.senior.payplay.support.HttpSupport.Response;
import com.senior.payplay.support.Json;
import com.senior.payplay.support.Waits;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * {@code POST/GET /api/v1/payments} over real HTTP: the three payment methods, the status mapping 201/202/200, the replay and
 * location headers, the order guard, the explicit UNKNOWN state, the validation error codes the engine produces and the
 * read endpoints (payment, list, events, providers).
 */
@Timeout(120)
class PaymentApiTest extends AbstractPayPlayTest {

    private static final String ISO_SECONDS = "\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}Z";

    @Test
    void cardPaymentIs201WithTheContractShapeAndHeaders() {
        // Proves: brief 3.1: a synchronous card payment is 201 final (SUCCEEDED), Location, no-store, request id, exact property order.
        Response response = pay(newKey(), cardBody("tok_card_ok_001"));
        assertEquals(201, response.status(), response.body());
        assertEquals("/api/v1/payments/PAY-000001", response.header("Location"));
        assertEquals("no-store", response.header("Cache-Control"));
        assertNotNull(response.header("X-Request-Id"));
        assertNull(response.header("Idempotent-Replay"));
        assertTrue(response.header("Content-Type").startsWith("application/json"), response.header("Content-Type"));

        JsonNode body = Json.tree(response.body());
        assertEquals(List.of("paymentId", "orderId", "amount", "currency", "method", "instrumentMask", "provider", "fee",
                "status", "refundedAmount", "failureCode", "createdAt", "updatedAt"), Json.names(body));
        assertEquals("PAY-000001", Json.str(body, "paymentId"));
        assertEquals("O1", Json.str(body, "orderId"));
        assertEquals(99_900, Json.num(body, "amount"));
        assertEquals("INR", Json.str(body, "currency"));
        assertEquals("CARD", Json.str(body, "method"));
        assertEquals("***001", Json.str(body, "instrumentMask"));
        assertEquals("cardco", Json.str(body, "provider"));
        assertEquals(1_998, Json.num(body, "fee"));
        assertEquals("SUCCEEDED", Json.str(body, "status"));
        assertEquals(0, Json.num(body, "refundedAmount"));
        assertNull(Json.str(body, "failureCode"));
        assertTrue(Json.str(body, "createdAt").matches(ISO_SECONDS), Json.str(body, "createdAt"));
        assertFalse(response.bodyContains("tok_card_ok_001"), "the raw instrument must never be echoed");
    }

    @Test
    void declinedCardIsStill201WithTheOutcomeInTheStatus() {
        // Proves: a DECLINED payment is a created resource (201); the business outcome and the vendor code are in the body.
        Response response = pay(newKey(), cardBody("tok_card_decline_001"));
        assertEquals(201, response.status(), response.body());
        assertEquals("DECLINED", Json.str(Json.tree(response.body()), "status"));
        assertEquals("insufficient_funds", Json.str(Json.tree(response.body()), "failureCode"));
        // a declined attempt does not block a new attempt for the same order
        Response retry = pay(newKey(), cardBody("tok_card_ok_001"));
        assertEquals(201, retry.status(), retry.body());
        assertEquals("SUCCEEDED", Json.str(Json.tree(retry.body()), "status"));
    }

    @Test
    void upiPaymentIs202ThenConfirmedByTheAsynchronousWebhook() {
        // Proves: brief 3.3/3.1: UPI answers ACCEPTED_PENDING (202 PENDING), the in-process webhook confirms after ~200 ms.
        Response response = pay(newKey(), payBody("O1", 99_900, "UPI", "ok001@payplay"));
        assertEquals(202, response.status(), response.body());
        assertNotNull(response.header("Location"));
        JsonNode body = Json.tree(response.body());
        assertEquals("PENDING", Json.str(body, "status"));
        assertEquals("upinet", Json.str(body, "provider"));
        assertEquals(0, Json.num(body, "fee"));
        assertEquals("***001@payplay", Json.str(body, "instrumentMask"));

        String id = Json.str(body, "paymentId");
        awaitStatus(id, "SUCCEEDED", 5_000);
        // the confirmation went through the same webhook path: counted as applied (written by another thread: bounded poll)
        Waits.until(3_000, () -> Json.num(labStats().path("webhooks"), "applied") == 1, () -> labStats().path("webhooks").toString());
        assertEquals(0, Json.num(labStats().path("webhooks"), "rejected"));
    }

    @Test
    void upiWithWaitMsAnswers201WhenTheConfirmationArrivesInTime() {
        // Proves: waitMs turns the asynchronous provider into a synchronous answer (and shows what that costs a request thread).
        Response response = pay(newKey(), payBody("O1", 99_900, "UPI", "ok001@payplay"), "waitMs=3000");
        assertEquals(201, response.status(), response.body());
        assertEquals("SUCCEEDED", Json.str(Json.tree(response.body()), "status"));
    }

    @Test
    void walletPaymentIs201WithItsOwnProviderAndFee() {
        Response response = pay(newKey(), payBody("O1", 99_900, "WALLET", "wal_ok_001"));
        assertEquals(201, response.status(), response.body());
        JsonNode body = Json.tree(response.body());
        assertEquals("walletly", Json.str(body, "provider"));
        assertEquals(999, Json.num(body, "fee"));
        assertEquals("***001", Json.str(body, "instrumentMask"));
        assertEquals("SUCCEEDED", Json.str(body, "status"));
    }

    @Test
    void sameKeyAndBodyIsAReplayWithOneCharge() {
        // Proves: brief 3.1: 200 + Idempotent-Replay: true for the same key and fingerprint; the vendor charged exactly once.
        String key = newKey();
        Response first = pay(key, cardBody("tok_card_ok_001"));
        Response second = pay(key, cardBody("tok_card_ok_001"));
        assertEquals(201, first.status(), first.body());
        assertEquals(200, second.status(), second.body());
        assertEquals("true", second.header("Idempotent-Replay"));
        assertEquals(paymentId(first), paymentId(second));
        assertEquals(1, vendor("cardco").path("charges").intValue());
        assertEquals(1, labStats().path("idempotency").path("replays").intValue());
    }

    @Test
    void sameKeyWithAnotherBodyIs422AndASecondPaymentOfAPaidOrderIs409() {
        String key = newKey();
        assertEquals(201, pay(key, cardBody("tok_card_ok_001")).status());
        Asserts.error(pay(key, cardBody("tok_card_ok_002")), 422, "idempotency_key_reused");
        Asserts.error(pay(newKey(), cardBody("tok_card_ok_003")), 409, "order_already_paid");
        assertEquals(1, vendor("cardco").path("charges").intValue());
    }

    @Test
    void aProviderTimeoutIsTheExplicitUnknownState() {
        // Proves: brief 3.1/3.3: the late card answer (1500 ms) exceeds the 800 ms budget: 202 UNKNOWN, the vendor DID charge,
        // and a second attempt for the order is blocked while the outcome is unknown.
        long start = System.nanoTime();
        Response response = pay(newKey(), cardBody("tok_card_late_001"));
        assertEquals(202, response.status(), response.body());
        assertTrue(Waits.elapsedMs(start) < 2_500, "the gateway must answer before the vendor does: " + Waits.elapsedMs(start));
        assertEquals("UNKNOWN", Json.str(Json.tree(response.body()), "status"));
        assertEquals(1, vendor("cardco").path("charges").intValue());
        Asserts.error(pay(newKey(), cardBody("tok_card_ok_001")), 409, "payment_in_progress");
    }

    @Test
    void theEngineRejectsInvalidPaymentsWithTheContractCodes() {
        // Proves: brief 3.1 order of checks and codes: unknown order, currency, amount range, amount mismatch, method, instrument, provider.
        Asserts.error(pay(newKey(), payBody("O9", 99_900, "CARD", "tok_card_ok_001")), 404, "unknown_order");
        Asserts.error(pay(newKey(), payBody("O1", 100, "CARD", "tok_card_ok_001")), 422, "amount_mismatch");
        Asserts.error(pay(newKey(), payBody("O1", 0, "CARD", "tok_card_ok_001")), 400, "invalid_request");
        Asserts.error(pay(newKey(), payBody("O1", 99_900, "CARD", "tok_card_ok_001").replace("INR", "USD")), 400, "invalid_currency");
        Asserts.error(pay(newKey(), payBody("O1", 99_900, "CASH", "tok_card_ok_001")), 400, "unsupported_method");
        Asserts.error(pay(newKey(), payBody("O1", 99_900, "card", "tok_card_ok_001")), 400, "unsupported_method");
        Asserts.error(pay(newKey(), payBody("O1", 99_900, "CARD", "tok_card_nope_001")), 400, "invalid_instrument");
        Asserts.error(pay(newKey(), payBody("O1", 99_900, "UPI", "tok_card_ok_001")), 400, "invalid_instrument");
        Asserts.error(pay(newKey(), payBody("O1", 99_900, "CARD", "tok_card_ok_001", "nopay")), 400, "unsupported_provider");
        // zenpay exists as a blueprint but is not enabled in the default configuration
        Asserts.error(pay(newKey(), payBody("O1", 99_900, "CARD", "tok_card_ok_001", "zenpay")), 400, "unsupported_provider");
        Asserts.error(pay(newKey(), payBody("O1", 99_900, "CARD", "tok_card_ok_001", "upinet")), 422, "provider_not_capable");
        assertEquals(0, labStats().path("payments").path("total").intValue(), "no rejected request may create a payment");
    }

    @Test
    void aProviderHintRoutesToThatProvider() {
        Response response = pay(newKey(), payBody("O1", 99_900, "CARD", "tok_card_ok_001", "cardco"));
        assertEquals(201, response.status(), response.body());
        assertEquals("cardco", Json.str(Json.tree(response.body()), "provider"));
    }

    @Test
    void readEndpointsReturnPaymentsListAndEventsInOrder() {
        // Proves: GET payment, GET list ascending by id, GET events with seq from 1 and the exact wrapper shapes.
        String declined = paymentId(pay(newKey(), cardBody("tok_card_decline_001")));
        String paid = paymentId(pay(newKey(), cardBody("tok_card_ok_001")));
        assertEquals("PAY-000001", declined);
        assertEquals("PAY-000002", paid);

        assertEquals("SUCCEEDED", Json.str(payment(paid), "status"));

        Response list = http.get("/api/v1/payments?orderId=O1");
        assertEquals(200, list.status(), list.body());
        JsonNode listBody = Json.tree(list.body());
        assertEquals(List.of("items"), Json.names(listBody));
        assertEquals(2, listBody.path("items").size());
        assertEquals("PAY-000001", Json.str(listBody.path("items").get(0), "paymentId"));
        assertEquals("DECLINED", Json.str(listBody.path("items").get(0), "status"));
        assertEquals("PAY-000002", Json.str(listBody.path("items").get(1), "paymentId"));
        assertEquals(0, Json.tree(http.get("/api/v1/payments?orderId=O2").body()).path("items").size());

        Response events = http.get("/api/v1/payments/" + paid + "/events");
        assertEquals(200, events.status(), events.body());
        JsonNode eventBody = Json.tree(events.body());
        assertEquals(List.of("paymentId", "items"), Json.names(eventBody));
        assertEquals(paid, Json.str(eventBody, "paymentId"));
        JsonNode items = eventBody.path("items");
        assertEquals(2, items.size());
        assertEquals(List.of("seq", "from", "to", "trigger", "detail", "at"), Json.names(items.get(0)));
        assertEquals(1, Json.num(items.get(0), "seq"));
        assertEquals("CREATED", Json.str(items.get(0), "from"));
        assertEquals("PENDING", Json.str(items.get(0), "to"));
        assertEquals("SENT", Json.str(items.get(0), "trigger"));
        assertEquals(2, Json.num(items.get(1), "seq"));
        assertEquals("SUCCEEDED", Json.str(items.get(1), "to"));
        assertEquals("PROVIDER_SUCCESS", Json.str(items.get(1), "trigger"));
    }

    @Test
    void readEndpointsRejectBadIdsAndUnknownResources() {
        Asserts.error(http.get("/api/v1/payments/PAY-1"), 400, "invalid_payment_id");
        Asserts.error(http.get("/api/v1/payments/pay-000001"), 400, "invalid_payment_id");
        Asserts.error(http.get("/api/v1/payments/PAY-000999"), 404, "payment_not_found");
        Asserts.error(http.get("/api/v1/payments/PAY-000999/events"), 404, "payment_not_found");
        Asserts.error(http.get("/api/v1/payments/PAY-12/events"), 400, "invalid_payment_id");
        Asserts.error(http.get("/api/v1/payments"), 400, "invalid_order_id");
        Asserts.error(http.get("/api/v1/payments?orderId=o1"), 400, "invalid_order_id");
        Asserts.error(http.get("/api/v1/payments?orderId=O1%27%20OR%201"), 400, "invalid_order_id");
        Asserts.error(http.get("/api/v1/payments?orderId=O9"), 404, "unknown_order");
    }

    @Test
    void providersListsOnlyTheEnabledProvidersAscending() {
        // Proves: the Factory/registry made visible: three enabled providers, ascending, with methods, mode and fee text.
        Response response = http.get("/api/v1/providers");
        assertEquals(200, response.status(), response.body());
        JsonNode items = Json.tree(response.body()).path("items");
        assertEquals(3, items.size());
        assertEquals(List.of("cardco", "upinet", "walletly"),
                List.of(Json.str(items.get(0), "name"), Json.str(items.get(1), "name"), Json.str(items.get(2), "name")));
        assertEquals(List.of("name", "methods", "asynchronous", "fee"), Json.names(items.get(0)));
        assertEquals("CARD", Json.text(items.get(0).path("methods").get(0)));
        assertFalse(items.get(0).path("asynchronous").booleanValue());
        assertTrue(items.get(1).path("asynchronous").booleanValue());
        assertFalse(Json.str(items.get(2), "fee").isBlank());
    }

    @Test
    void anUnknownPathAndAWrongMethodUseTheContractBody() {
        Asserts.error(http.get("/api/v1/nothing-here"), 404, "not_found");
        Asserts.error(http.get("/nothing-here"), 404, "not_found");
        Response wrong = http.send("DELETE", "/api/v1/payments/PAY-000001", null, Map.of());
        Asserts.error(wrong, 405, "method_not_allowed");
        assertNotNull(wrong.header("Allow"), "a 405 keeps the Allow header");
        Asserts.error(http.post("/api/v1/providers", "{}", Map.of()), 405, "method_not_allowed");
    }
}
`````

## `src/test/java/com/senior/payplay/api/RefundApiTest.java`

`````java
package com.senior.payplay.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.senior.payplay.support.AbstractPayPlayTest;
import com.senior.payplay.support.Asserts;
import com.senior.payplay.support.HttpSupport.Response;
import com.senior.payplay.support.Json;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/** {@code POST /api/v1/payments/{id}/refunds} over real HTTP: partial then full refund, replay, and every rejection. */
@Timeout(120)
class RefundApiTest extends AbstractPayPlayTest {

    private String paidPayment() {
        Response response = pay(newKey(), cardBody("tok_card_ok_001"));
        assertEquals(201, response.status(), response.body());
        return paymentId(response);
    }

    @Test
    void partialThenFullRefundEndsInRefundedAndReplayChargesNothingTwice() {
        // Proves: brief 3.1 refund flow: 201 RefundView, 200 replay with the header, REFUNDED when the total reaches the amount.
        String id = paidPayment();

        String key = newKey();
        Response first = refund(id, key, 30_000, "damaged item");
        assertEquals(201, first.status(), first.body());
        JsonNode body = Json.tree(first.body());
        assertEquals(List.of("refundId", "paymentId", "amount", "reason", "paymentStatus", "refundedAmount", "createdAt"), Json.names(body));
        assertEquals("RFD-000001", Json.str(body, "refundId"));
        assertEquals(id, Json.str(body, "paymentId"));
        assertEquals("PARTIALLY_REFUNDED", Json.str(body, "paymentStatus"));
        assertEquals(30_000, Json.num(body, "refundedAmount"));

        Response replay = refund(id, key, 30_000, "damaged item");
        assertEquals(200, replay.status(), replay.body());
        assertEquals("true", replay.header("Idempotent-Replay"));
        assertEquals("RFD-000001", Json.str(Json.tree(replay.body()), "refundId"));
        assertEquals(1, vendor("cardco").path("refunds").intValue());
        assertEquals(30_000, vendor("cardco").path("refundedTotal").longValue());

        Response rest = refund(id, newKey(), 69_900, "damaged item");
        assertEquals(201, rest.status(), rest.body());
        assertEquals("REFUNDED", Json.str(Json.tree(rest.body()), "paymentStatus"));
        JsonNode view = payment(id);
        assertEquals("REFUNDED", Json.str(view, "status"));
        assertEquals(99_900, Json.num(view, "refundedAmount"));
        assertEquals(99_900, vendor("cardco").path("refundedTotal").longValue());

        Asserts.error(refund(id, newKey(), 100, "one more"), 409, "invalid_refund_state");
    }

    @Test
    void invalidRefundAmountsAndBodiesAreRejected() {
        String id = paidPayment();
        Asserts.error(refund(id, newKey(), 0, "zero"), 400, "invalid_refund_amount");
        Asserts.error(refund(id, newKey(), -5, "negative"), 400, "invalid_refund_amount");
        Asserts.error(refund(id, newKey(), 99_901, "too much"), 422, "refund_exceeds_captured");
        Asserts.error(refund(id, newKey(), 100, ""), 400, "invalid_request");
        Asserts.error(refund(id, newKey(), 100, "x".repeat(101)), 400, "invalid_request");
        Asserts.error(http.post("/api/v1/payments/" + id + "/refunds", "{\"amount\":\"100\",\"reason\":\"text\"}",
                Map.of("Idempotency-Key", newKey())), 400, "invalid_request");
        Asserts.error(http.post("/api/v1/payments/" + id + "/refunds", "{\"amount\":100,\"reason\":\"text\",\"extra\":1}",
                Map.of("Idempotency-Key", newKey())), 400, "invalid_request");
        Asserts.error(http.post("/api/v1/payments/" + id + "/refunds", "{\"amount\":100,\"reason\":\"text\"}", Map.of()),
                400, "invalid_idempotency_key");
        assertEquals(0, vendor("cardco").path("refunds").intValue(), "no rejected refund may reach the vendor");
        assertEquals(0, Json.num(payment(id), "refundedAmount"));
    }

    @Test
    void refundsOfUnknownOrBadPaymentsAndWrongStatesAreRejected() {
        Asserts.error(refund("PAY-000999", newKey(), 100, "unknown"), 404, "payment_not_found");
        Asserts.error(refund("PAY-9", newKey(), 100, "bad id"), 400, "invalid_payment_id");

        // a DECLINED payment cannot be refunded
        String declined = paymentId(pay(newKey(), cardBody("tok_card_decline_001")));
        Asserts.error(refund(declined, newKey(), 100, "declined"), 409, "invalid_refund_state");

        // a PENDING payment (UPI whose confirmation never arrives) cannot be refunded either
        Response pending = pay(newKey(), payBody("O2", 250_000, "UPI", "never001@payplay"));
        assertEquals(202, pending.status(), pending.body());
        Asserts.error(refund(paymentId(pending), newKey(), 100, "pending"), 409, "invalid_refund_state");
    }

    @Test
    void sameRefundKeyWithAnotherAmountIs422() {
        String id = paidPayment();
        String key = newKey();
        assertEquals(201, refund(id, key, 1_000, "first").status());
        Asserts.error(refund(id, key, 2_000, "first"), 422, "idempotency_key_reused");
        assertEquals(1_000, Json.num(payment(id), "refundedAmount"));
    }

    @Test
    void aVendorOutageIs502AndTheSameKeyMayBeRetriedAfterwards() {
        // Proves: brief 3.1: any non-approved, non-declined provider outcome is 502 provider_unavailable, nothing is recorded,
        // and the claim is abandoned so the client may retry with the same key.
        String id = paidPayment();
        assertEquals(200, vendorMode("cardco", "mode=DOWN").status());
        String key = newKey();
        Asserts.error(refund(id, key, 5_000, "retry me"), 502, "provider_unavailable");
        assertEquals(0, Json.num(payment(id), "refundedAmount"));
        assertNull(Json.str(payment(id), "failureCode"));

        assertEquals(200, vendorMode("cardco", "mode=UP").status());
        Response retry = refund(id, key, 5_000, "retry me");
        assertEquals(201, retry.status(), retry.body());
        assertEquals(5_000, Json.num(payment(id), "refundedAmount"));
    }
}
`````

## `src/test/java/com/senior/payplay/api/WebhookApiTest.java`

`````java
package com.senior.payplay.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.payplay.support.AbstractPayPlayTest;
import com.senior.payplay.support.Asserts;
import com.senior.payplay.support.HttpSupport.Response;
import com.senior.payplay.support.Json;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * {@code POST /webhooks/{provider}} over real HTTP with bodies signed in the test (HMAC-SHA256 with the per-JVM random
 * secret, computed with the JDK, not with the application's signer): applied, duplicate and ignored results, every rejection
 * and the webhook counters of the lab statistics. The payment under test is a UPI {@code never001@payplay} payment, whose
 * provider records the success but never calls back, so the test is the only sender.
 */
@Timeout(120)
class WebhookApiTest extends AbstractPayPlayTest {

    /** Creates a PENDING UPI payment whose callback is lost and returns its id. */
    private String pendingUpi() {
        Response response = pay(newKey(), payBody("O1", 99_900, "UPI", "never001@payplay"));
        assertEquals(202, response.status(), response.body());
        assertEquals("PENDING", Json.str(Json.tree(response.body()), "status"));
        return paymentId(response);
    }

    @Test
    void aSignedSuccessEventIsAppliedAndARepeatedEventIdIsADuplicate() {
        // Proves: brief 3.1 webhook processing: applied (200), then the same eventId again is duplicate (200, no second change).
        String id = pendingUpi();
        String body = webhookBody("evt-test-0001", id, "payment.succeeded");

        Response applied = signedWebhook("upinet", body);
        assertEquals(200, applied.status(), applied.body());
        JsonNode result = Json.tree(applied.body());
        assertEquals(List.of("result", "paymentId", "paymentStatus", "reason"), Json.names(result));
        assertEquals("applied", Json.str(result, "result"));
        assertEquals(id, Json.str(result, "paymentId"));
        assertEquals("SUCCEEDED", Json.str(result, "paymentStatus"));
        assertEquals("SUCCEEDED", statusOf(id));

        Response duplicate = signedWebhook("upinet", body);
        assertEquals(200, duplicate.status(), duplicate.body());
        assertEquals("duplicate", Json.str(Json.tree(duplicate.body()), "result"));

        // the audit history shows the webhook transition: CREATED->PENDING->SUCCEEDED, exactly once
        assertEquals(2, Json.tree(http.get("/api/v1/payments/" + id + "/events").body()).path("items").size());
    }

    @Test
    void aLateContradictingEventIsIgnoredAndTheStatusStays() {
        // Proves: a provider must get 2xx so it stops retrying; the engine ignores events its state machine does not accept.
        String id = pendingUpi();
        assertEquals("applied", Json.str(Json.tree(signedWebhook("upinet", webhookBody("evt-test-0010", id, "payment.succeeded")).body()), "result"));

        Response late = signedWebhook("upinet", webhookBody("evt-test-0011", id, "payment.failed"));
        assertEquals(200, late.status(), late.body());
        assertEquals("ignored", Json.str(Json.tree(late.body()), "result"));
        assertEquals("illegal_transition", Json.str(Json.tree(late.body()), "reason"));
        assertEquals("SUCCEEDED", statusOf(id));

        Response again = signedWebhook("upinet", webhookBody("evt-test-0012", id, "payment.succeeded"));
        assertEquals("ignored", Json.str(Json.tree(again.body()), "result"));
        assertEquals("already_applied", Json.str(Json.tree(again.body()), "reason"));
    }

    @Test
    void aWebhookForAnotherProviderIsIgnoredAsProviderMismatch() {
        String id = pendingUpi();
        Response response = signedWebhook("cardco", webhookBody("evt-test-0020", id, "payment.succeeded"));
        assertEquals(200, response.status(), response.body());
        assertEquals("ignored", Json.str(Json.tree(response.body()), "result"));
        assertEquals("provider_mismatch", Json.str(Json.tree(response.body()), "reason"));
        assertEquals("PENDING", statusOf(id));
    }

    @Test
    void aMissingOrWrongSignatureIs401AndChangesNothing() {
        String id = pendingUpi();
        String body = webhookBody("evt-test-0030", id, "payment.succeeded");
        Asserts.error(http.post("/webhooks/upinet", body, Map.of()), 401, "webhook_signature_invalid");
        Asserts.error(http.post("/webhooks/upinet", body, Map.of("X-Provider-Signature", "deadbeef")), 401, "webhook_signature_invalid");
        // a valid signature of a DIFFERENT body must not authorise this one
        Asserts.error(http.post("/webhooks/upinet", body, Map.of("X-Provider-Signature", sign(body + " "))), 401,
                "webhook_signature_invalid");
        assertEquals("PENDING", statusOf(id));
        // the event id of a rejected request is not remembered: the correctly signed body is applied afterwards
        assertEquals("applied", Json.str(Json.tree(signedWebhook("upinet", body).body()), "result"));
    }

    @Test
    void anUnknownProviderIs404AndAnInvalidBodyIs400() {
        String id = pendingUpi();
        Asserts.error(signedWebhook("nopay", webhookBody("evt-test-0040", id, "payment.succeeded")), 404, "unknown_provider");
        // zenpay is a known blueprint but not enabled in the default configuration
        Asserts.error(signedWebhook("zenpay", webhookBody("evt-test-0041", id, "payment.succeeded")), 404, "unknown_provider");

        List<String> invalid = List.of(
                "{}",
                "not json",
                "{\"eventId\":\"evt-test-0042\",\"merchantRef\":\"" + id + "\"}",
                "{\"eventId\":\"evt-test-0042\",\"merchantRef\":\"" + id + "\",\"event\":\"payment.refunded\"}",
                "{\"eventId\":\"x\",\"merchantRef\":\"" + id + "\",\"event\":\"payment.succeeded\"}",
                "{\"eventId\":\"evt-test-0042\",\"merchantRef\":\"nope\",\"event\":\"payment.succeeded\"}",
                "{\"eventId\":\"evt-test-0042\",\"merchantRef\":\"" + id + "\",\"event\":\"payment.succeeded\",\"extra\":\"1\"}",
                "{\"eventId\":42,\"merchantRef\":\"" + id + "\",\"event\":\"payment.succeeded\"}");
        for (String body : invalid) {
            Asserts.error(signedWebhook("upinet", body), 400, "invalid_webhook");
        }
        assertEquals("PENDING", statusOf(id));
    }

    @Test
    void aSignedEventForAnUnknownPaymentIs404() {
        Asserts.error(signedWebhook("upinet", webhookBody("evt-test-0050", "PAY-000999", "payment.succeeded")), 404, "payment_not_found");
    }

    @Test
    void theMediaTypeMustBeJson() {
        String body = webhookBody("evt-test-0060", "PAY-000001", "payment.succeeded");
        Asserts.error(http.post("/webhooks/upinet", body, Map.of("X-Provider-Signature", sign(body), "Content-Type", "text/plain")),
                415, "unsupported_media_type");
    }

    @Test
    void theLabStatisticsCountWebhookOutcomes() {
        // Proves: brief 3.6: webhooks.applied/duplicate/ignored come from the result, rejected from 400/401/404 answers.
        String id = pendingUpi();
        String body = webhookBody("evt-test-0070", id, "payment.succeeded");
        assertEquals(200, signedWebhook("upinet", body).status());                                          // applied
        assertEquals(200, signedWebhook("upinet", body).status());                                          // duplicate
        assertEquals(200, signedWebhook("upinet", webhookBody("evt-test-0071", id, "payment.failed")).status()); // ignored
        assertEquals(401, http.post("/webhooks/upinet", body, Map.of()).status());                          // rejected
        assertEquals(404, signedWebhook("nopay", body).status());                                           // rejected

        JsonNode webhooks = labStats().path("webhooks");
        assertEquals(List.of("applied", "duplicate", "ignored", "rejected"), Json.names(webhooks));
        assertEquals(1, Json.num(webhooks, "applied"));
        assertEquals(1, Json.num(webhooks, "duplicate"));
        assertEquals(1, Json.num(webhooks, "ignored"));
        assertEquals(2, Json.num(webhooks, "rejected"));
        assertTrue(labStats().path("bus").path("byType").has("webhook.applied"), labStats().path("bus").toString());
    }
}
`````

## `src/test/java/com/senior/payplay/config/PatternCatalogTest.java`

`````java
package com.senior.payplay.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Plain unit tests of the pattern catalog (no Spring): the eleven groups of the brief in order, well-formed names, the
 * {@code Class.forName} existence check and the JSON-ready document. Every listed class must exist in this build, so a rename
 * that is not reflected in the catalog fails here as well as in {@code GET /lab/patterns}.
 */
class PatternCatalogTest {

    private final PatternCatalog catalog = new PatternCatalog();

    @Test
    void theElevenGroupsAreListedInOrderWithWellFormedUniqueClassNames() {
        assertEquals(List.of("Strategy", "Factory", "Adapter", "Decorator", "Observer", "Builder", "State", "Template Method",
                "Dependency Inversion", "SOLID", "GRASP"), catalog.patternNames());
        for (String pattern : catalog.patternNames()) {
            List<String> classes = catalog.classesOf(pattern);
            assertFalse(classes.isEmpty(), pattern);
            Set<String> unique = new HashSet<>(classes);
            assertEquals(classes.size(), unique.size(), "duplicate class in " + pattern);
            for (String name : classes) {
                assertTrue(name.matches("com\\.senior\\.payplay\\.([a-z]+\\.)+[A-Z][A-Za-z0-9]*"), name);
            }
        }
        assertTrue(catalog.classesOf("No Such Pattern").isEmpty());
    }

    @Test
    void everyListedClassExistsAndTheExistenceCheckIsReal() {
        for (String pattern : catalog.patternNames()) {
            for (String name : catalog.classesOf(pattern)) {
                assertTrue(PatternCatalog.exists(name), "missing class in " + pattern + ": " + name);
            }
        }
        assertTrue(PatternCatalog.exists("java.lang.String"));
        assertFalse(PatternCatalog.exists("com.senior.payplay.core.DoesNotExist"));
        assertFalse(PatternCatalog.exists("not a class name"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void describeProducesTheJsonReadyDocument() {
        Map<String, Object> document = catalog.describe();
        assertEquals(List.of("patterns"), List.copyOf(document.keySet()));
        List<Object> patterns = (List<Object>) document.get("patterns");
        assertEquals(11, patterns.size());
        Map<String, Object> first = (Map<String, Object>) patterns.get(0);
        assertEquals(List.of("pattern", "classes"), List.copyOf(first.keySet()));
        assertEquals("Strategy", first.get("pattern"));
        Map<String, Object> firstClass = (Map<String, Object>) ((List<Object>) first.get("classes")).get(0);
        assertEquals(List.of("class", "exists"), List.copyOf(firstClass.keySet()));
        assertEquals(Boolean.TRUE, firstClass.get("exists"));
    }
}
`````

## `src/test/java/com/senior/payplay/config/ServiceStatsTest.java`

`````java
package com.senior.payplay.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.payplay.core.view.WebhookResult;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/** Plain unit tests of the HTTP-level counters (no Spring): publication order, webhook derivation and the flat format. */
class ServiceStatsTest {

    private static long number(Object value) {
        return ((Number) value).longValue();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object value) {
        return (Map<String, Object>) value;
    }

    @Test
    @Timeout(60)
    void theRequestTotalIsPublishedLastSoAReaderNeverSeesAHalfUpdatedRequest() throws InterruptedException {
        // Proves: a reader that sees total=N also sees at least N counted statuses (the total is incremented after the status).
        ServiceStats stats = new ServiceStats();
        int requests = 50_000;
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<String> violation = new AtomicReference<>();

        Thread writer = new Thread(() -> {
            try {
                start.await();
                for (int i = 0; i < requests; i++) {
                    stats.requestStarted();
                    stats.requestFinished(i % 2 == 0 ? 200 : 404);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                done.countDown();
            }
        }, "stats-writer");
        writer.start();
        start.countDown();

        while (done.getCount() > 0) {
            Map<String, Object> snapshot = stats.requests(); // total is read first, the statuses after it
            long total = number(snapshot.get("total"));
            long statuses = 0;
            for (Object count : map(snapshot.get("byStatus")).values()) {
                statuses += number(count);
            }
            if (statuses < total) {
                violation.set("total " + total + " published before the statuses " + statuses);
                break;
            }
        }
        assertTrue(done.await(30, TimeUnit.SECONDS));
        writer.join(10_000);
        assertNull(violation.get());
        Map<String, Object> last = stats.requests();
        assertEquals(requests, number(last.get("total")));
        assertEquals(0, number(last.get("inFlight")));
        assertEquals(1, number(last.get("maxInFlight")));
        assertEquals(requests / 2, number(map(last.get("byStatus")).get("200")));
        assertEquals(requests / 2, number(map(last.get("byStatus")).get("404")));
    }

    @Test
    void webhookCountersAreDerivedFromTheResultAndRejectionsAreCountedSeparately() {
        ServiceStats stats = new ServiceStats();
        stats.webhookResult(new WebhookResult("applied", "PAY-000001", "SUCCEEDED", null));
        stats.webhookResult(new WebhookResult("applied", "PAY-000002", "DECLINED", null));
        stats.webhookResult(new WebhookResult("duplicate", "PAY-000001", "SUCCEEDED", null));
        stats.webhookResult(new WebhookResult("ignored", "PAY-000001", "SUCCEEDED", "illegal_transition"));
        stats.webhookResult(new WebhookResult("something-else", null, null, null));
        stats.webhookResult(null);
        stats.webhookRejected();
        stats.webhookRejected();
        stats.webhookRejected();
        stats.replay();

        Map<String, Object> webhooks = stats.webhooks();
        assertEquals(List.of("applied", "duplicate", "ignored", "rejected"), List.copyOf(webhooks.keySet()));
        assertEquals(2, number(webhooks.get("applied")));
        assertEquals(1, number(webhooks.get("duplicate")));
        assertEquals(1, number(webhooks.get("ignored")));
        assertEquals(3, number(webhooks.get("rejected")));
        assertEquals(1, stats.replays());

        stats.resetDomainCounters();
        assertEquals(0, number(stats.webhooks().get("applied")));
        assertEquals(0, stats.replays());
    }

    @Test
    void resetClearsTheCountersAndKeepsTheLiveInFlightGauge() {
        ServiceStats stats = new ServiceStats();
        stats.requestStarted();
        stats.requestStarted();
        stats.requestFinished(200);
        stats.reset();
        Map<String, Object> after = stats.requests();
        assertEquals(0, number(after.get("total")));
        assertEquals(1, number(after.get("inFlight")), "one request is still running");
        assertEquals(1, number(after.get("maxInFlight")), "the live gauge becomes the new maximum");
        assertEquals(0, number(map(after.get("byStatus")).get("200")), "200 is always present");
        stats.requestFinished(500);
        assertEquals(0, number(stats.requests().get("inFlight")));
    }

    @Test
    void theFlatFormatIsSortedPathValueWithListsJoinedAndNullsEmpty() {
        Map<String, Object> inner = new LinkedHashMap<>();
        inner.put("b", 2L);
        inner.put("a", true);
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("zeta", "last");
        root.put("list", List.of("x", "y", "z"));
        root.put("nothing", null);
        root.put("group", inner);
        root.put("empty", List.of());

        assertEquals("empty=\ngroup.a=true\ngroup.b=2\nlist=x,y,z\nnothing=\nzeta=last\n", ServiceStats.flat(root));
    }
}
`````

## `src/test/java/com/senior/payplay/config/StartupChecksTest.java`

`````java
package com.senior.payplay.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.senior.payplay.PayPlayApplication;
import com.senior.payplay.core.PaymentFacade;
import com.senior.payplay.core.PaymentService;
import com.senior.payplay.legacy.LegacyPaymentProcessor;
import com.senior.payplay.support.AbstractPayPlayTest;
import com.senior.payplay.support.StandaloneApp;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * The startup checks (brief 3.8): an unsafe or inconsistent configuration refuses to start with an
 * {@link IllegalStateException} whose message names the property and never contains the offending value. Each case starts an
 * additional context without a web server (the checks run before any web bean matters) through {@link StandaloneApp}, whose
 * overrides are command-line arguments and therefore beat {@code application.properties}.
 */
@Timeout(180)
class StartupChecksTest {

    /** Starts a context that must be refused and returns the message of the IllegalStateException in the cause chain. */
    private static String refusal(String... overrides) {
        try (ConfigurableApplicationContext started = StandaloneApp.start(WebApplicationType.NONE, overrides)) {
            fail("the context must not start with " + List.of(overrides) + ", but " + started.getId() + " did");
            return "";
        } catch (RuntimeException e) {
            for (Throwable t = e; t != null; t = t.getCause() == t ? null : t.getCause()) {
                if (t instanceof IllegalStateException && isCheckMessage(t.getMessage())) {
                    return t.getMessage();
                }
            }
            throw new AssertionError("no startup check message in the cause chain of " + e, e);
        }
    }

    /** The checks name the property they refuse: every message mentions a payplay.* or server.* key. */
    private static boolean isCheckMessage(String message) {
        return message != null && (message.contains("payplay.") || message.contains("server."));
    }

    @Test
    void aBlankOrShortWebhookSecretIsRefusedWithoutEchoingIt() {
        String blank = refusal("payplay.webhook-secret=");
        assertTrue(blank.contains("payplay.webhook-secret"), blank);

        String shortSecret = UUID.randomUUID().toString().substring(0, 8);
        String message = refusal("payplay.webhook-secret=" + shortSecret);
        assertTrue(message.contains("payplay.webhook-secret"), message);
        assertTrue(message.contains("16"), message);
        assertFalse(message.contains(shortSecret), "the secret must never be part of the message");
    }

    @Test
    void aShortAdminTokenIsRefusedButABlankOneIsAllowed() {
        String shortToken = UUID.randomUUID().toString().substring(0, 8);
        String message = refusal("payplay.admin-token=" + shortToken);
        assertTrue(message.contains("payplay.admin-token"), message);
        assertFalse(message.contains(shortToken), "the token must never be part of the message");

        try (ConfigurableApplicationContext started = StandaloneApp.start(WebApplicationType.NONE, "payplay.admin-token=")) {
            assertTrue(started.isActive());
        }
    }

    @Test
    void theLegacyEngineNeedsLabModeAndUnknownEnginesAreRefused() {
        assertTrue(refusal("payplay.engine=legacy").contains("payplay.lab.enabled=true"));
        assertTrue(refusal("payplay.engine=legacy", "payplay.lab.enabled=false").contains("lab"));
        assertTrue(refusal("payplay.engine=turbo").contains("payplay.engine"));
    }

    @Test
    void anUnknownRoutingValueIsRefused() {
        assertTrue(refusal("payplay.routing=ROUND_ROBIN").contains("payplay.routing"));
        assertTrue(refusal("payplay.routing=by_method").contains("payplay.routing"));
        assertTrue(refusal("payplay.routing=").contains("payplay.routing"));
    }

    @Test
    void aNonLoopbackServerAddressIsRefused() {
        for (String address : List.of("0.0.0.0", "192.168.1.10", "10.0.0.5", "example.org", "::")) {
            String message = refusal("server.address=" + address);
            assertTrue(message.contains("loopback"), message);
        }
    }

    @Test
    void unknownEmptyOrRepeatedProvidersAreRefused() {
        String unknown = refusal("payplay.providers.enabled=cardco,nosuchpay");
        assertTrue(unknown.contains("payplay.providers.enabled"), unknown);
        assertTrue(unknown.contains("cardco"), "the message lists the available providers: " + unknown);
        assertTrue(refusal("payplay.providers.enabled=").contains("payplay."));
        assertTrue(refusal("payplay.providers.enabled=cardco,cardco").contains("twice"));
    }

    @Test
    void valuesOutOfRangeAreRefused() {
        assertTrue(refusal("payplay.provider.timeout-ms=0").contains("payplay.provider.timeout-ms"));
        assertTrue(refusal("payplay.provider.timeout-ms=10001").contains("payplay.provider.timeout-ms"));
        assertTrue(refusal("payplay.idempotency.wait-ms=99").contains("payplay.idempotency.wait-ms"));
        assertTrue(refusal("payplay.idempotency.wait-ms=30001").contains("payplay.idempotency.wait-ms"));
        assertTrue(refusal("payplay.reconcile.min-age-ms=-1").contains("payplay.reconcile.min-age-ms"));
        assertTrue(refusal("payplay.reconcile.min-age-ms=3600001").contains("payplay.reconcile.min-age-ms"));
    }

    @Test
    void validConfigurationsStartAndTheEngineSwitchPicksTheRightFacade() {
        try (ConfigurableApplicationContext refactored = StandaloneApp.start(WebApplicationType.NONE)) {
            assertEquals(PaymentService.class, refactored.getBean("paymentFacade", PaymentFacade.class).getClass());
        }
        try (ConfigurableApplicationContext legacy = StandaloneApp.start(WebApplicationType.NONE,
                "payplay.engine=legacy", "payplay.lab.enabled=true")) {
            assertEquals(LegacyPaymentProcessor.class, legacy.getBean("paymentFacade", PaymentFacade.class).getClass());
        }
        try (ConfigurableApplicationContext withZenPay = StandaloneApp.start(WebApplicationType.NONE,
                "payplay.providers.enabled=cardco,upinet,walletly,zenpay", "payplay.routing=FAILOVER")) {
            assertEquals(4, withZenPay.getBean("providerRegistry", com.senior.payplay.provider.ProviderRegistry.class).all().size());
            assertEquals(com.senior.payplay.provider.routing.RoutingMode.FAILOVER,
                    withZenPay.getBean("switchableRouting", com.senior.payplay.provider.routing.SwitchableRouting.class).mode());
        }
    }

    @Test
    void thePackagedDefaultsAreLoopbackSingleInstanceAndLabOff() {
        // Proves: application.properties itself is safe: a context that only supplies the (required) secret sees the defaults.
        String[] args = {"--spring.main.banner-mode=off", "--payplay.webhook-secret=" + AbstractPayPlayTest.WEBHOOK_SECRET};
        try (ConfigurableApplicationContext started = new SpringApplicationBuilder(PayPlayApplication.class)
                .web(WebApplicationType.NONE).run(args)) {
            var env = started.getEnvironment();
            assertEquals("127.0.0.1", env.getProperty("server.address"));
            assertEquals("20501", env.getProperty("server.port"));
            assertEquals("false", env.getProperty("payplay.lab.enabled"));
            assertEquals("refactored", env.getProperty("payplay.engine"));
            assertEquals("BY_METHOD", env.getProperty("payplay.routing"));
            assertEquals("cardco,upinet,walletly", env.getProperty("payplay.providers.enabled"));
            assertEquals("health", env.getProperty("management.endpoints.web.exposure.include"));
            assertNotNull(started.getBean(PayPlayProperties.class));
            assertFalse(started.getBean(PayPlayProperties.class).toString().contains(AbstractPayPlayTest.WEBHOOK_SECRET),
                    "the properties' toString must mask the secret");
        }
    }
}
`````

## `src/test/java/com/senior/payplay/core/AsyncConfirmationTest.java`

`````java
package com.senior.payplay.core;

import com.senior.payplay.core.view.PayResult;
import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.core.view.WebhookResult;
import com.senior.payplay.port.ProviderResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** ACCEPTED_PENDING, the webhook that decides it, and what waitMs does for a synchronous caller. */
class AsyncConfirmationTest {

    private static final String UPI_KEY = "key-upi-wait-01";

    private final PayFixture f = PayFixture.standard();

    /**
     * Starts a payment with the given waitMs while another thread plays the provider: it waits (bounded poll)
     * until the payment is PENDING, then delivers the signed webhook.
     */
    private PayResult payWhileProviderConfirms(String event, long waitMs) throws Exception {
        f.upi.thenCharge(ProviderResult.pending("up-1"));
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            Future<WebhookResult> confirmation = pool.submit(() -> {
                boolean pending = Waits.until(() -> {
                    List<PaymentView> payments = f.service.forOrder("O1");
                    return !payments.isEmpty() && payments.get(0).status().equals("PENDING");
                }, 5000);
                assertTrue(pending, "the payment never became PENDING");
                return f.webhook("upinet", "evt-wait-00001", "PAY-000001", event);
            });
            PayResult result = f.pay(UPI_KEY, "O1", "UPI", "ok001@payplay", null, waitMs);
            assertEquals("applied", confirmation.get(10, TimeUnit.SECONDS).result());
            return result;
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void anAcceptedPendingPaymentIsDecidedByTheWebhook() {
        f.upi.thenCharge(ProviderResult.pending("up-1"));
        PaymentView pending = f.pay(UPI_KEY, "O1", "UPI", "ok001@payplay").payment();
        assertEquals("PENDING", pending.status());

        WebhookResult applied = f.webhook("upinet", "evt-confirm-01", pending.paymentId(), "payment.succeeded");
        assertEquals("applied", applied.result());
        assertEquals("SUCCEEDED", applied.paymentStatus());
        assertEquals(pending.paymentId(), applied.paymentId());
        assertEquals("SUCCEEDED", f.service.get(pending.paymentId()).status());
        assertEquals(List.of("SENT", "PROVIDER_SUCCESS"),
                f.service.events(pending.paymentId()).stream().map(e -> e.trigger()).toList());
    }

    @Test
    @Timeout(60)
    void waitMsTurnsAnAsynchronousConfirmationIntoASettledAnswer() throws Exception {
        PayResult r = payWhileProviderConfirms("payment.succeeded", 5000);
        assertTrue(r.created());
        assertEquals("SUCCEEDED", r.payment().status());
    }

    @Test
    @Timeout(60)
    void waitMsAlsoReturnsADeclineThatArrivesInTime() throws Exception {
        PayResult r = payWhileProviderConfirms("payment.declined", 5000);
        assertEquals("DECLINED", r.payment().status());
        assertEquals("provider_declined", r.payment().failureCode());
    }

    @Test
    void waitMsGivesUpAndReturnsPendingWhenNoConfirmationArrives() {
        f.upi.thenCharge(ProviderResult.pending("up-1"));
        // 50 ms is a real wait here: the wait IS the behaviour under test, and it is short and bounded
        PayResult r = f.pay(UPI_KEY, "O1", "UPI", "ok001@payplay", null, 50);
        assertTrue(r.created());
        assertEquals("PENDING", r.payment().status());
    }

    @Test
    void waitMsIsIgnoredWhenTheProviderAnswersSynchronously() {
        PayResult r = f.pay("key-card-wait-01", "O1", "CARD", "tok_card_ok_001", null, 5000);
        assertEquals("SUCCEEDED", r.payment().status());
        assertFalse(r.replayed());
    }

    @Test
    void aReplayDoesNotWaitAgain() {
        f.upi.thenCharge(ProviderResult.pending("up-1"));
        f.pay(UPI_KEY, "O1", "UPI", "ok001@payplay");
        long started = System.nanoTime();
        PayResult replay = f.pay(UPI_KEY, "O1", "UPI", "ok001@payplay", null, 5000);
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);
        assertTrue(replay.replayed());
        assertEquals("PENDING", replay.payment().status());
        assertTrue(elapsedMs < 4000, "a replay must answer at once, took " + elapsedMs + " ms");
    }
}
`````

## `src/test/java/com/senior/payplay/core/FailoverTest.java`

`````java
package com.senior.payplay.core;

import com.senior.payplay.core.view.PaymentEventView;
import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.observer.PaymentDomainEvent;
import com.senior.payplay.port.ProviderResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Failover only on NOT_PROCESSED; never after UNKNOWN or DECLINED (a second provider could charge twice). */
class FailoverTest {

    private final PayFixture failover = new PayFixture(true, true, 3000, 0);
    private final PayFixture single = new PayFixture(true, false, 3000, 0);

    @Test
    void notProcessedFailsOverToTheNextCandidate() {
        failover.card.thenCharge(ProviderResult.notProcessed("card_down", "down"));
        PaymentView p = failover.paidCard("key-fo-0000001").payment();
        assertEquals("SUCCEEDED", p.status());
        assertEquals("zenpay", p.provider());
        assertEquals(1, failover.card.chargeCalls());
        assertEquals(1, failover.card2.chargeCalls());
        // documented simplification: the fee is the FIRST candidate's, not updated after the failover
        assertEquals(1998L, p.fee());
        assertEquals(1L, failover.eventsOfType(p.paymentId(), "payment.failover"));
        PaymentDomainEvent event = failover.audit.trail(p.paymentId()).stream()
                .filter(e -> e.type().equals("payment.failover")).findFirst().orElseThrow();
        assertTrue(event.detail().contains("cardco") && event.detail().contains("zenpay"), event.detail());
    }

    @Test
    void sentIsAppliedOnlyOnceEvenAfterAFailover() {
        failover.card.thenCharge(ProviderResult.notProcessed("card_down", "down"));
        PaymentView p = failover.paidCard("key-fo-0000002").payment();
        List<PaymentEventView> events = failover.service.events(p.paymentId());
        assertEquals(List.of("SENT", "PROVIDER_SUCCESS"), events.stream().map(PaymentEventView::trigger).toList());
        assertEquals(2L, failover.eventsOfType(p.paymentId(), "payment.state_changed"));
    }

    @Test
    void notProcessedOnTheLastCandidateFailsThePaymentWithThatCode() {
        failover.card.thenCharge(ProviderResult.notProcessed("card_down", "down"));
        failover.card2.thenCharge(ProviderResult.notProcessed("zen_down", "down"));
        PaymentView p = failover.paidCard("key-fo-0000003").payment();
        assertEquals("FAILED", p.status());
        assertEquals("zen_down", p.failureCode());
        assertEquals("zenpay", p.provider());
        assertEquals(1L, failover.eventsOfType(p.paymentId(), "payment.failover"));
    }

    @Test
    void anUnknownOutcomeNeverFailsOver() {
        failover.card.thenCharge(ProviderResult.unknown("provider_timeout", "timeout"));
        PaymentView p = failover.paidCard("key-fo-0000004").payment();
        assertEquals("UNKNOWN", p.status());
        assertEquals("cardco", p.provider());
        assertEquals(0, failover.card2.chargeCalls());
        assertEquals(0L, failover.eventsOfType(p.paymentId(), "payment.failover"));
    }

    @Test
    void aDeclineNeverFailsOver() {
        failover.card.thenCharge(ProviderResult.declined("insufficient_funds", "no"));
        PaymentView p = failover.paidCard("key-fo-0000005").payment();
        assertEquals("DECLINED", p.status());
        assertEquals("insufficient_funds", p.failureCode());
        assertEquals(0, failover.card2.chargeCalls());
    }

    @Test
    void withoutFailoverRoutingOnlyTheFirstProviderIsTried() {
        single.card.thenCharge(ProviderResult.notProcessed("card_down", "down"));
        PaymentView p = single.paidCard("key-fo-0000006").payment();
        assertEquals("FAILED", p.status());
        assertEquals("card_down", p.failureCode());
        assertEquals(0, single.card2.chargeCalls());
    }

    @Test
    void aProviderHintRoutesToThatProviderAloneEvenWhenItIsDown() {
        failover.card2.thenCharge(ProviderResult.notProcessed("zen_down", "down"));
        PaymentView p = failover.pay("key-fo-0000007", "O1", "CARD", "tok_card_ok_001", "zenpay", 0).payment();
        assertEquals("FAILED", p.status());
        assertEquals("zenpay", p.provider());
        assertEquals(0, failover.card.chargeCalls());
    }
}
`````

## `src/test/java/com/senior/payplay/core/FakeProvider.java`

`````java
package com.senior.payplay.core;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.port.ProviderCapabilities;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;
import com.senior.payplay.provider.fee.FeePolicy;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Hand-written configurable provider for the core tests (no mocking library): scripted outcomes (one queue
 * per operation, an approving default), call counters, an optional blocking latch and an optional delay.
 * Thread safe: the orchestration calls it from many threads.
 */
final class FakeProvider implements PaymentProvider {

    /** Fixed fee, the simplest FeePolicy. */
    record FlatTestFee(long minor) implements FeePolicy {
        @Override
        public long feeFor(long amount) {
            return minor;
        }

        @Override
        public String description() {
            return "test flat " + minor;
        }
    }

    private final String name;
    private final ProviderCapabilities capabilities;

    private final ConcurrentLinkedQueue<ProviderResult> chargeScript = new ConcurrentLinkedQueue<>();
    private final ConcurrentLinkedQueue<ProviderResult> refundScript = new ConcurrentLinkedQueue<>();
    private final Map<String, ProviderResult> statusAnswers = new ConcurrentHashMap<>();
    private final Map<String, ProviderResult> ledger = new ConcurrentHashMap<>();
    private final List<ProviderCharge> charges = new CopyOnWriteArrayList<>();
    private final List<ProviderRefund> refunds = new CopyOnWriteArrayList<>();
    private final AtomicInteger chargeCalls = new AtomicInteger();
    private final AtomicInteger refundCalls = new AtomicInteger();
    private final AtomicInteger queryCalls = new AtomicInteger();

    private volatile CountDownLatch entered;
    private volatile CountDownLatch gate;
    private volatile long delayMs;
    private volatile RuntimeException chargeFailure;

    FakeProvider(String name, Set<PaymentMethod> methods, boolean asynchronous, long fee) {
        this.name = name;
        this.capabilities = new ProviderCapabilities(methods, asynchronous, new FlatTestFee(fee));
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public ProviderCapabilities capabilities() {
        return capabilities;
    }

    // ------------------------------------------------------------ scripting

    /** The next charge answers with this result (FIFO); when the script is empty the charge is approved. */
    FakeProvider thenCharge(ProviderResult result) {
        chargeScript.add(result);
        return this;
    }

    FakeProvider thenRefund(ProviderResult result) {
        refundScript.add(result);
        return this;
    }

    /** What queryStatus answers for this merchant reference (overrides the automatic ledger). */
    FakeProvider answerStatus(String merchantRef, ProviderResult result) {
        statusAnswers.put(merchantRef, result);
        return this;
    }

    /** Every charge call counts this latch down on entry, then waits for {@link #gate(CountDownLatch)}. */
    FakeProvider notifyEntered(CountDownLatch latch) {
        this.entered = latch;
        return this;
    }

    /** Charges block (bounded, 10 s) until this latch is released. */
    FakeProvider gate(CountDownLatch latch) {
        this.gate = latch;
        return this;
    }

    /** A delay that IS the thing under test; keep it small. */
    FakeProvider delayMs(long ms) {
        this.delayMs = ms;
        return this;
    }

    FakeProvider failCharges(RuntimeException e) {
        this.chargeFailure = e;
        return this;
    }

    // ------------------------------------------------------------- counters

    int chargeCalls() {
        return chargeCalls.get();
    }

    int refundCalls() {
        return refundCalls.get();
    }

    int queryCalls() {
        return queryCalls.get();
    }

    List<ProviderCharge> charges() {
        return List.copyOf(charges);
    }

    List<ProviderRefund> refunds() {
        return List.copyOf(refunds);
    }

    // ------------------------------------------------------- PaymentProvider

    @Override
    public ProviderResult charge(ProviderCharge charge) {
        int n = chargeCalls.incrementAndGet();
        charges.add(charge);
        CountDownLatch e = entered;
        if (e != null) {
            e.countDown();
        }
        CountDownLatch g = gate;
        if (g != null) {
            try {
                if (!g.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("test gate was never released");
                }
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return ProviderResult.unknown("interrupted", "interrupted");
            }
        }
        long d = delayMs;
        if (d > 0) {
            try {
                Thread.sleep(d);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return ProviderResult.unknown("interrupted", "interrupted");
            }
        }
        RuntimeException failure = chargeFailure;
        if (failure != null) {
            throw failure;
        }
        ProviderResult scripted = chargeScript.poll();
        ProviderResult result = scripted != null ? scripted : ProviderResult.approved("ref-" + name + "-" + n);
        if (result.outcome() == ProviderResult.Outcome.APPROVED || result.outcome() == ProviderResult.Outcome.DECLINED) {
            ledger.put(charge.merchantRef(), result);
        }
        return result;
    }

    @Override
    public ProviderResult refund(ProviderRefund refund) {
        refundCalls.incrementAndGet();
        refunds.add(refund);
        ProviderResult scripted = refundScript.poll();
        return scripted != null ? scripted : ProviderResult.approved("rfd-" + refund.refundRef());
    }

    @Override
    public ProviderResult queryStatus(String merchantRef) {
        queryCalls.incrementAndGet();
        ProviderResult answer = statusAnswers.get(merchantRef);
        if (answer != null) {
            return answer;
        }
        ProviderResult recorded = ledger.get(merchantRef);
        return recorded != null ? recorded : ProviderResult.notProcessed("no_record", "no record");
    }
}
`````

## `src/test/java/com/senior/payplay/core/FakeRouting.java`

`````java
package com.senior.payplay.core;

import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.routing.RoutingRequest;
import com.senior.payplay.provider.routing.RoutingStrategy;

import java.util.ArrayList;
import java.util.List;

/**
 * Hand-written routing Strategy for the core tests: candidates are the capable providers in the order the
 * test gave them, either only the first (BY_METHOD-like) or all of them (FAILOVER-like). A hint always
 * routes to the hinted provider alone, as the contract demands.
 */
final class FakeRouting implements RoutingStrategy {

    private final List<PaymentProvider> providers;
    private volatile boolean failover;

    FakeRouting(List<PaymentProvider> providers, boolean failover) {
        this.providers = List.copyOf(providers);
        this.failover = failover;
    }

    void failover(boolean on) {
        this.failover = on;
    }

    @Override
    public List<PaymentProvider> route(RoutingRequest r) {
        List<PaymentProvider> out = new ArrayList<>();
        if (r.providerHint().isPresent()) {
            for (PaymentProvider p : providers) {
                if (p.name().equals(r.providerHint().get())) {
                    out.add(p);
                }
            }
            return out;
        }
        for (PaymentProvider p : providers) {
            if (p.capabilities().methods().contains(r.method())) {
                out.add(p);
                if (!failover) {
                    break;
                }
            }
        }
        return out;
    }
}
`````

## `src/test/java/com/senior/payplay/core/IdempotencyTest.java`

`````java
package com.senior.payplay.core;

import com.senior.payplay.core.view.PayResult;
import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.port.ProviderResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static com.senior.payplay.core.PayFixture.assertError;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Idempotent replay: sequential, concurrent, key reuse, abandoned claims and a duplicate waiting for the original. */
class IdempotencyTest {

    private static final String KEY = "key-idem-00001";

    private final PayFixture f = PayFixture.standard();

    @Test
    void sequentialReplayReturnsTheSamePaymentAndChargesOnce() {
        PayResult first = f.pay(KEY, "O1", "CARD", "tok_card_ok_001");
        PayResult second = f.pay(KEY, "O1", "CARD", "tok_card_ok_001");
        assertTrue(first.created());
        assertFalse(first.replayed());
        assertFalse(second.created());
        assertTrue(second.replayed());
        assertEquals(first.payment().paymentId(), second.payment().paymentId());
        assertEquals("SUCCEEDED", second.payment().status());
        assertEquals(1, f.card.chargeCalls());
        assertEquals(1, f.service.paymentCount());
    }

    @Test
    @Timeout(60)
    void thirtyTwoConcurrentRequestsWithTheSameKeyChargeOnce() throws Exception {
        int n = 32;
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<PayResult>> futures = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    return f.pay(KEY, "O1", "CARD", "tok_card_ok_001");
                }));
            }
            start.countDown();
            int created = 0;
            int replayed = 0;
            Set<String> ids = new HashSet<>();
            for (Future<PayResult> future : futures) {
                PayResult r = future.get(30, TimeUnit.SECONDS);
                if (r.created()) {
                    created++;
                }
                if (r.replayed()) {
                    replayed++;
                }
                ids.add(r.payment().paymentId());
            }
            assertEquals(1, created);
            assertEquals(n - 1, replayed);
            assertEquals(1, ids.size());
            assertEquals(1, f.card.chargeCalls());
            assertEquals(1, f.service.paymentCount());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void reusingAKeyWithAnotherRequestIsUnprocessableAndChargesNothingMore() {
        f.pay(KEY, "O1", "CARD", "tok_card_ok_001");
        assertError(422, "idempotency_key_reused", () -> f.pay(KEY, "O1", "CARD", "tok_card_ok_002"));
        assertError(422, "idempotency_key_reused", () -> f.pay(KEY, "O1", "UPI", "ok001@payplay"));
        assertError(422, "idempotency_key_reused", () -> f.pay(KEY, "O1", "CARD", "tok_card_ok_001", "cardco", 0));
        assertEquals(1, f.card.chargeCalls());
        assertEquals(0, f.upi.chargeCalls());
    }

    @Test
    void errorsAreNotStoredSoTheSameKeyCanBeRetried() {
        f.upi.thenCharge(ProviderResult.pending("up-1"));
        PaymentView blocker = f.pay("key-blocker-01", "O1", "UPI", "ok001@payplay").payment();
        assertEquals("PENDING", blocker.status());

        assertError(409, "payment_in_progress", () -> f.pay(KEY, "O1", "CARD", "tok_card_ok_001"));
        assertEquals(1, f.idempotency.size(), "only the blocker's key remains registered; the failed claim was abandoned");
        assertEquals("applied", f.webhook("upinet", "evt-decline-01", blocker.paymentId(), "payment.declined").result());

        PayResult retry = f.pay(KEY, "O1", "CARD", "tok_card_ok_001");
        assertTrue(retry.created());
        assertFalse(retry.replayed());
        assertEquals("SUCCEEDED", retry.payment().status());
        assertNotEquals(blocker.paymentId(), retry.payment().paymentId());
    }

    @Test
    void anInternalProviderErrorFailsThePaymentAnswers500AndFreesTheKey() {
        f.card.failCharges(new IllegalStateException("simulated bug"));
        assertError(500, "internal_error", () -> f.pay(KEY, "O1", "CARD", "tok_card_ok_001"));
        PaymentView broken = f.service.get("PAY-000001");
        assertEquals("FAILED", broken.status());
        assertEquals("internal_error", broken.failureCode());

        f.card.failCharges(null);
        PayResult retry = f.pay(KEY, "O1", "CARD", "tok_card_ok_001");
        assertTrue(retry.created());
        assertEquals("SUCCEEDED", retry.payment().status());
        assertEquals("PAY-000002", retry.payment().paymentId());
    }

    @Test
    @Timeout(60)
    void aDuplicateWaitsForTheOriginalAndAnswersAsReplay() throws Exception {
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch gate = new CountDownLatch(1);
        f.card.notifyEntered(entered).gate(gate);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<PayResult> original = pool.submit(() -> f.pay(KEY, "O1", "CARD", "tok_card_ok_001"));
            assertTrue(entered.await(10, TimeUnit.SECONDS));
            Future<PayResult> duplicate = pool.submit(() -> f.pay(KEY, "O1", "CARD", "tok_card_ok_001"));
            // A delay IS the thing under test: the duplicate must still be waiting while the provider is blocked.
            assertThrows(TimeoutException.class, () -> duplicate.get(200, TimeUnit.MILLISECONDS));
            gate.countDown();
            PayResult a = original.get(20, TimeUnit.SECONDS);
            PayResult b = duplicate.get(20, TimeUnit.SECONDS);
            assertTrue(a.created());
            assertTrue(b.replayed());
            assertEquals(a.payment().paymentId(), b.payment().paymentId());
            assertEquals(1, f.card.chargeCalls());
        } finally {
            gate.countDown();
            pool.shutdownNow();
        }
    }

    @Test
    @Timeout(60)
    void aDuplicateGivesUpWith503WhenTheOriginalTakesTooLong() throws Exception {
        PayFixture slow = new PayFixture(false, false, 150, 0);
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch gate = new CountDownLatch(1);
        slow.card.notifyEntered(entered).gate(gate);
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            Future<PayResult> original = pool.submit(() -> slow.pay(KEY, "O1", "CARD", "tok_card_ok_001"));
            assertTrue(entered.await(10, TimeUnit.SECONDS));
            assertError(503, "request_in_progress", () -> slow.pay(KEY, "O1", "CARD", "tok_card_ok_001"));
            gate.countDown();
            assertEquals("SUCCEEDED", original.get(20, TimeUnit.SECONDS).payment().status());
            // the original completed, so the same key now replays
            assertTrue(slow.pay(KEY, "O1", "CARD", "tok_card_ok_001").replayed());
        } finally {
            gate.countDown();
            pool.shutdownNow();
        }
    }

    @Test
    void aReplayShowsTheCurrentStateOfThePayment() {
        f.upi.thenCharge(ProviderResult.pending("up-1"));
        assertEquals("PENDING", f.pay(KEY, "O1", "UPI", "ok001@payplay").payment().status());
        f.webhook("upinet", "evt-confirm-01", "PAY-000001", "payment.succeeded");
        PayResult replay = f.pay(KEY, "O1", "UPI", "ok001@payplay");
        assertTrue(replay.replayed());
        assertEquals("SUCCEEDED", replay.payment().status());
        assertEquals(1, f.upi.chargeCalls());
    }
}
`````

## `src/test/java/com/senior/payplay/core/MethodHandlersTest.java`

`````java
package com.senior.payplay.core;

import com.senior.payplay.core.method.CardHandler;
import com.senior.payplay.core.method.MethodHandler;
import com.senior.payplay.core.method.MethodHandlers;
import com.senior.payplay.core.method.UpiHandler;
import com.senior.payplay.core.method.WalletHandler;
import com.senior.payplay.domain.PayPlayException;
import com.senior.payplay.domain.PaymentMethod;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The instrument grammars of brief 3.3, the masks, and the lookup. */
class MethodHandlersTest {

    private final MethodHandlers handlers = new MethodHandlers();

    private static void assertValid(MethodHandler h, List<String> instruments) {
        for (String i : instruments) {
            assertDoesNotThrow(() -> h.validate(i), i);
        }
    }

    private static void assertInvalid(MethodHandler h, List<String> instruments) {
        for (String i : instruments) {
            PayPlayException e = assertThrows(PayPlayException.class, () -> h.validate(i), String.valueOf(i));
            assertEquals(400, e.httpStatus());
            assertEquals("invalid_instrument", e.code());
            if (i != null && !i.isEmpty()) {
                assertFalse(e.getMessage().contains(i), "the message must not echo the instrument");
            }
        }
    }

    @Test
    void cardGrammarAcceptsTheSixKeywordsWithThreeDigits() {
        assertValid(new CardHandler(), List.of("tok_card_ok_001", "tok_card_decline_999", "tok_card_slow_000",
                "tok_card_timeout_123", "tok_card_late_007", "tok_card_error_500"));
        assertInvalid(new CardHandler(), java.util.Arrays.asList(null, "", " tok_card_ok_001", "tok_card_ok_001 ",
                "tok_card_ok_001\n", "tok_card_ok_01", "tok_card_ok_0001", "tok_card_OK_001", "tok_card_fail_001",
                "tok_cart_ok_001", "4111111111111111", "wal_ok_001", "ok001@payplay", "tok_card_ok_00a"));
    }

    @Test
    void walletGrammarAcceptsTheFiveKeywordsWithThreeDigits() {
        assertValid(new WalletHandler(), List.of("wal_ok_001", "wal_low_002", "wal_timeout_003", "wal_late_004", "wal_error_005"));
        assertInvalid(new WalletHandler(), java.util.Arrays.asList(null, "", "wal_decline_001", "wal_ok_01", "wal_ok_0001",
                "wal_OK_001", "tok_card_ok_001", "ok001@payplay", "wal_ok_001x"));
    }

    @Test
    void upiGrammarAcceptsTheFourKeywordsWithThreeDigitsAndTheHandle() {
        assertValid(new UpiHandler(), List.of("ok001@payplay", "slow002@payplay", "fail003@payplay", "never004@payplay"));
        assertInvalid(new UpiHandler(), java.util.Arrays.asList(null, "", "ok001@bank", "ok001@PAYPLAY", "ok01@payplay",
                "ok0001@payplay", "late001@payplay", "ok001", "ok001@payplay.com", "x@ok001@payplay", "wal_ok_001"));
    }

    @Test
    void masksKeepOnlyTheLastThreeCharactersOrDigits() {
        assertEquals("***001", new CardHandler().mask("tok_card_ok_001"));
        assertEquals("***789", new CardHandler().mask("tok_card_late_789"));
        assertEquals("***007", new WalletHandler().mask("wal_low_007"));
        assertEquals("***042@payplay", new UpiHandler().mask("slow042@payplay"));
        assertEquals("***001@payplay", new UpiHandler().mask("never001@payplay"));
    }

    @Test
    void maskingAnInvalidInstrumentIsRefusedInsteadOfLeakingIt() {
        assertThrows(PayPlayException.class, () -> new CardHandler().mask("4111111111111111"));
        assertThrows(PayPlayException.class, () -> new UpiHandler().mask("bad"));
        assertThrows(PayPlayException.class, () -> new WalletHandler().mask("tok_card_ok_001"));
    }

    @Test
    void theLookupReturnsTheHandlerOfEachMethodAndTheyDoNotAcceptEachOthersInstruments() {
        assertInstanceOf(CardHandler.class, handlers.of(PaymentMethod.CARD));
        assertInstanceOf(UpiHandler.class, handlers.of(PaymentMethod.UPI));
        assertInstanceOf(WalletHandler.class, handlers.of(PaymentMethod.WALLET));
        for (PaymentMethod m : PaymentMethod.values()) {
            assertEquals(m, handlers.of(m).method());
            assertSame(handlers.of(m), handlers.of(m));
        }
        assertThrows(PayPlayException.class, () -> handlers.of(PaymentMethod.CARD).validate("wal_ok_001"));
        assertThrows(PayPlayException.class, () -> handlers.of(PaymentMethod.WALLET).validate("ok001@payplay"));
        assertThrows(PayPlayException.class, () -> handlers.of(PaymentMethod.UPI).validate("tok_card_ok_001"));
        assertThrows(NullPointerException.class, () -> handlers.of(null));
    }
}
`````

## `src/test/java/com/senior/payplay/core/MutableClock.java`

`````java
package com.senior.payplay.core;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

/** A clock the test can move, so that reconciliation ages are deterministic (no sleeping). */
final class MutableClock extends Clock {

    private final AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-01-05T10:00:00Z"));

    @Override
    public ZoneId getZone() {
        return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return this;
    }

    @Override
    public Instant instant() {
        return now.get();
    }

    void advanceMillis(long ms) {
        now.updateAndGet(i -> i.plusMillis(ms));
    }
}
`````

## `src/test/java/com/senior/payplay/core/ObserverAndResetTest.java`

`````java
package com.senior.payplay.core;

import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.core.view.PayResult;
import com.senior.payplay.observer.FaultyListener;
import com.senior.payplay.observer.PaymentDomainEvent;
import com.senior.payplay.observer.Receipt;
import com.senior.payplay.port.ProviderResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.senior.payplay.core.PayFixture.assertError;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the orchestration publishes to listeners (and what listeners may not break), and reset(). */
class ObserverAndResetTest {

    private final PayFixture f = PayFixture.standard();

    @Test
    void aCardPaymentPublishesCreatedAndTwoStateChangesInOrder() {
        PaymentView p = f.paidCard("key-obs-0000001").payment();
        List<PaymentDomainEvent> trail = f.audit.trail(p.paymentId());
        assertEquals(List.of("payment.created", "payment.state_changed", "payment.state_changed"),
                trail.stream().map(PaymentDomainEvent::type).toList());
        assertEquals("CREATED->PENDING via SENT", trail.get(1).detail());
        assertEquals("PENDING->SUCCEEDED via PROVIDER_SUCCESS", trail.get(2).detail());
        assertEquals("O1", trail.get(0).orderId());
        assertEquals(p.paymentId(), trail.get(0).paymentId());
        assertEquals(2L, f.counter.counts().get("payment.state_changed"));
        assertEquals(1L, f.counter.counts().get("payment.created"));
    }

    @Test
    void exactlyOneReceiptIsIssuedEvenWhenDuplicateAndRepeatedConfirmationsArrive() {
        f.upi.thenCharge(ProviderResult.pending("up-1"));
        PaymentView p = f.pay("key-obs-0000002", "O1", "UPI", "ok001@payplay").payment();
        assertEquals(0, f.receipts.issued());
        f.webhook("upinet", "evt-rcpt-0000001", p.paymentId(), "payment.succeeded");
        f.webhook("upinet", "evt-rcpt-0000001", p.paymentId(), "payment.succeeded");
        f.webhook("upinet", "evt-rcpt-0000002", p.paymentId(), "payment.succeeded");
        assertEquals(1, f.receipts.issued());
        Receipt receipt = f.receipts.receipt(p.paymentId()).orElseThrow();
        assertEquals("RCT-000001", receipt.receiptNumber());
        assertEquals(99_900L, receipt.amount());
        assertEquals("upinet", receipt.provider());
        assertEquals("INR", receipt.currency());
    }

    @Test
    void webhookEventsAreCountedByKind() {
        f.upi.thenCharge(ProviderResult.pending("up-1"));
        PaymentView p = f.pay("key-obs-0000003", "O1", "UPI", "ok001@payplay").payment();
        f.webhook("cardco", "evt-kind-0000001", p.paymentId(), "payment.succeeded");   // ignored
        f.webhook("upinet", "evt-kind-0000002", p.paymentId(), "payment.succeeded");   // applied
        f.webhook("upinet", "evt-kind-0000002", p.paymentId(), "payment.succeeded");   // duplicate
        assertEquals(1L, f.bus.countsByType().get("webhook.ignored"));
        assertEquals(1L, f.bus.countsByType().get("webhook.applied"));
        assertEquals(1L, f.bus.countsByType().get("webhook.duplicate"));
    }

    @Test
    void aFailingListenerNeverBreaksThePaymentAndOthersStillObserve() {
        FaultyListener faulty = new FaultyListener();
        faulty.setEnabled(true);
        f.bus.subscribe(faulty);
        PayResult r = f.paidCard("key-obs-0000004");
        assertEquals("SUCCEEDED", r.payment().status());
        assertTrue(f.bus.listenerFailures() > 0);
        assertEquals(3, f.audit.trail(r.payment().paymentId()).size());
        assertEquals(1, f.receipts.issued());
    }

    @Test
    void resetForgetsPaymentsEventIdsSequencesRefundNumbersAndIdempotencyKeys() {
        f.upi.thenCharge(ProviderResult.pending("up-1"));
        f.pay("key-reset-000001", "O1", "UPI", "ok001@payplay");
        assertEquals("applied", f.webhook("upinet", "evt-reset-000001", "PAY-000001", "payment.succeeded").result());
        assertEquals("RFD-000001", f.service.refund(new RefundCommand("key-reset-rfd01", "PAY-000001", 100L, "x")).refund().refundId());
        assertTrue(f.idempotency.size() > 0);

        f.service.reset();

        assertEquals(0, f.idempotency.size());
        assertEquals(0, f.service.paymentCount());
        assertError(404, "payment_not_found", () -> f.service.get("PAY-000001"));
        assertEquals(List.of(), f.service.forOrder("O1"));

        // the same key is usable again, ids restart at 1, the event id is no longer a duplicate,
        // and the order is not considered paid any more
        f.upi.thenCharge(ProviderResult.pending("up-2"));
        PayResult again = f.pay("key-reset-000001", "O1", "UPI", "ok001@payplay");
        assertTrue(again.created());
        assertEquals("PAY-000001", again.payment().paymentId());
        assertEquals("applied", f.webhook("upinet", "evt-reset-000001", "PAY-000001", "payment.succeeded").result());
        assertEquals("RFD-000001", f.service.refund(new RefundCommand("key-reset-rfd01", "PAY-000001", 100L, "x")).refund().refundId());
        assertEquals(2, f.upi.chargeCalls());
    }
}
`````

## `src/test/java/com/senior/payplay/core/OrderGuardTest.java`

`````java
package com.senior.payplay.core;

import com.senior.payplay.core.view.PayResult;
import com.senior.payplay.domain.PayPlayException;
import com.senior.payplay.port.ProviderResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static com.senior.payplay.core.PayFixture.assertError;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The order-level duplicate guard: who blocks a new attempt, who does not, and that it holds under concurrency. */
class OrderGuardTest {

    private final PayFixture f = PayFixture.standard();

    @Test
    void aSucceededOrPartiallyOrFullyRefundedPaymentBlocksTheOrder() {
        f.paidCard("key-paid-00001");
        assertError(409, "order_already_paid", () -> f.paidCard("key-again-0001"));

        f.service.refund(new RefundCommand("key-rfd-000001", "PAY-000001", 100L, "partial"));
        assertEquals("PARTIALLY_REFUNDED", f.service.get("PAY-000001").status());
        assertError(409, "order_already_paid", () -> f.paidCard("key-again-0002"));

        f.service.refund(new RefundCommand("key-rfd-000002", "PAY-000001", 99_800L, "rest"));
        assertEquals("REFUNDED", f.service.get("PAY-000001").status());
        assertError(409, "order_already_paid", () -> f.paidCard("key-again-0003"));
        assertEquals(1, f.card.chargeCalls());
    }

    @Test
    void pendingUnknownAndCreatedPaymentsBlockWithPaymentInProgress() {
        f.card.thenCharge(ProviderResult.unknown("provider_timeout", "timeout"));
        assertEquals("UNKNOWN", f.paidCard("key-unknown-001").payment().status());
        assertError(409, "payment_in_progress", () -> f.paidCard("key-retry-00001"));

        f.upi.thenCharge(ProviderResult.pending("up-1"));
        assertEquals("PENDING", f.pay("key-pending-001", "O2", "UPI", "ok001@payplay").payment().status());
        assertError(409, "payment_in_progress", () -> f.pay("key-retry-00002", "O2", "UPI", "ok001@payplay"));
        assertEquals(1, f.card.chargeCalls());
        assertEquals(1, f.upi.chargeCalls());
    }

    @Test
    void declinedAndFailedPaymentsDoNotBlockANewAttempt() {
        f.card.thenCharge(ProviderResult.declined("insufficient_funds", "no"));
        assertEquals("DECLINED", f.paidCard("key-decl-000001").payment().status());

        f.card.thenCharge(ProviderResult.notProcessed("card_down", "down"));
        assertEquals("FAILED", f.paidCard("key-fail-000001").payment().status());

        PayResult third = f.paidCard("key-good-000001");
        assertEquals("SUCCEEDED", third.payment().status());
        assertEquals("PAY-000003", third.payment().paymentId());
    }

    @Test
    void ordersAreIndependentOfEachOther() {
        f.paidCard("key-o1-00000001");
        assertEquals("SUCCEEDED", f.pay("key-o2-00000001", "O2", "CARD", "tok_card_ok_001").payment().status());
        assertEquals("SUCCEEDED", f.pay("key-o3-00000001", "O3", "WALLET", "wal_ok_001").payment().status());
    }

    @Test
    @Timeout(60)
    void concurrentRequestsWithDifferentKeysLetExactlyOnePaymentProceed() throws Exception {
        int n = 16;
        f.card.delayMs(30); // widens the overlap window: the guard, not luck, must serialize them
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<PayResult>> futures = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                String key = "key-race-" + String.format("%04d", i);
                futures.add(pool.submit(() -> {
                    start.await();
                    return f.pay(key, "O1", "CARD", "tok_card_ok_001");
                }));
            }
            start.countDown();
            int proceeded = 0;
            int blocked = 0;
            for (Future<PayResult> future : futures) {
                try {
                    PayResult r = future.get(30, TimeUnit.SECONDS);
                    assertEquals("SUCCEEDED", r.payment().status());
                    proceeded++;
                } catch (ExecutionException e) {
                    PayPlayException pe = assertInstanceOf(PayPlayException.class, e.getCause());
                    assertEquals(409, pe.httpStatus());
                    assertTrue(pe.code().equals("payment_in_progress") || pe.code().equals("order_already_paid"), pe.code());
                    blocked++;
                }
            }
            assertEquals(1, proceeded);
            assertEquals(n - 1, blocked);
            assertEquals(1, f.card.chargeCalls());
            assertEquals(1, f.service.paymentCount());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    @Timeout(60)
    void theOrderLockIsNotHeldWhileTheProviderIsCalled() throws Exception {
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch gate = new CountDownLatch(1);
        f.card.notifyEntered(entered).gate(gate);
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            Future<PayResult> slow = pool.submit(() -> f.paidCard("key-slow-000001"));
            assertTrue(entered.await(10, TimeUnit.SECONDS));
            // The card provider is blocked inside charge(). If the order lock were held, this call would hang.
            assertError(409, "payment_in_progress", () -> f.paidCard("key-other-00001"));
            // A different order on a different provider is not slowed down either.
            assertEquals("SUCCEEDED", f.pay("key-wallet-0001", "O3", "WALLET", "wal_ok_001").payment().status());
            gate.countDown();
            assertEquals("SUCCEEDED", slow.get(20, TimeUnit.SECONDS).payment().status());
        } finally {
            gate.countDown();
            pool.shutdownNow();
        }
    }
}
`````

## `src/test/java/com/senior/payplay/core/PayFixture.java`

`````java
package com.senior.payplay.core;

import com.senior.payplay.core.view.PayResult;
import com.senior.payplay.core.view.WebhookResult;
import com.senior.payplay.domain.OrderCatalog;
import com.senior.payplay.domain.PayPlayException;
import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.idempotency.IdempotencyRegistry;
import com.senior.payplay.observer.AuditTrailListener;
import com.senior.payplay.observer.CounterListener;
import com.senior.payplay.observer.PaymentDomainEvent;
import com.senior.payplay.observer.PaymentEventBus;
import com.senior.payplay.observer.ReceiptListener;
import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.ProviderRegistry;
import org.junit.jupiter.api.function.Executable;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Wires a real {@link PaymentService}, real bus, real listeners and real idempotency registry around
 * hand-written fake providers. Every test class builds its own fixture, so tests share no state.
 */
final class PayFixture {

    /** Random per JVM: tests never contain a literal secret. */
    static final String SECRET = "test-" + UUID.randomUUID() + "-" + UUID.randomUUID();

    final MutableClock clock = new MutableClock();
    final FakeProvider card = new FakeProvider("cardco", Set.of(PaymentMethod.CARD), false, 1998);
    final FakeProvider card2 = new FakeProvider("zenpay", Set.of(PaymentMethod.CARD), false, 1000);
    final FakeProvider upi = new FakeProvider("upinet", Set.of(PaymentMethod.UPI), true, 0);
    final FakeProvider wallet = new FakeProvider("walletly", Set.of(PaymentMethod.WALLET), false, 999);

    final PaymentEventBus bus = new PaymentEventBus();
    final AuditTrailListener audit = new AuditTrailListener();
    final ReceiptListener receipts = new ReceiptListener();
    final CounterListener counter = new CounterListener();
    final IdempotencyRegistry idempotency = new IdempotencyRegistry();
    final WebhookSigner signer = new WebhookSigner(SECRET);
    final FakeRouting routing;
    final PaymentService service;

    /** Providers cardco, upinet, walletly; zenpay is only registered when {@code withZenPay} is true. */
    PayFixture(boolean withZenPay, boolean failover, long waitMs, long minAgeMs) {
        List<PaymentProvider> list = withZenPay
                ? List.of(card, card2, upi, wallet)
                : List.of(card, upi, wallet);
        this.routing = new FakeRouting(list, failover);
        bus.subscribe(audit);
        bus.subscribe(receipts);
        bus.subscribe(counter);
        this.service = new PaymentService(clock, new OrderCatalog(), new ProviderRegistry(list), routing,
                idempotency, bus, signer, waitMs, minAgeMs);
        receipts.setPaymentLookup(service::findPayment);
    }

    static PayFixture standard() {
        return new PayFixture(false, false, 3000, 0);
    }

    static long amountOf(String orderId) {
        return switch (orderId) {
            case "O1" -> 99_900L;
            case "O2" -> 250_000L;
            case "O3" -> 4_950L;
            default -> 1L;
        };
    }

    PayCommand cmd(String key, String order, String method, String instrument) {
        return new PayCommand(key, order, amountOf(order), "INR", method, instrument, null, 0);
    }

    PayResult pay(String key, String order, String method, String instrument) {
        return service.pay(cmd(key, order, method, instrument));
    }

    PayResult pay(String key, String order, String method, String instrument, String hint, long waitMs) {
        return service.pay(new PayCommand(key, order, amountOf(order), "INR", method, instrument, hint, waitMs));
    }

    /** A card payment of O1 with a fresh key: the shortest way to get a SUCCEEDED payment. */
    PayResult paidCard(String key) {
        return pay(key, "O1", "CARD", "tok_card_ok_001");
    }

    String freshKey() {
        return "key-" + UUID.randomUUID();
    }

    // ------------------------------------------------------------ webhooks

    static byte[] webhookBody(String eventId, String merchantRef, String event) {
        return ("{\"eventId\":\"" + eventId + "\",\"merchantRef\":\"" + merchantRef + "\",\"event\":\"" + event + "\"}")
                .getBytes(StandardCharsets.UTF_8);
    }

    WebhookResult webhook(String provider, String eventId, String merchantRef, String event) {
        byte[] body = webhookBody(eventId, merchantRef, event);
        return service.webhook(provider, signer.sign(body), body);
    }

    WebhookResult signedRaw(String provider, String rawJson) {
        byte[] body = rawJson.getBytes(StandardCharsets.UTF_8);
        return service.webhook(provider, signer.sign(body), body);
    }

    // ------------------------------------------------------------ asserts

    static void assertError(int status, String code, Executable call) {
        PayPlayException e = assertThrows(PayPlayException.class, call);
        assertEquals(code, e.code(), "error code, message was: " + e.getMessage());
        assertEquals(status, e.httpStatus(), "http status of " + code);
    }

    long eventsOfType(String paymentId, String type) {
        return audit.trail(paymentId).stream().filter(e -> e.type().equals(type)).count();
    }

    List<String> eventTypes(String paymentId) {
        return audit.trail(paymentId).stream().map(PaymentDomainEvent::type).toList();
    }
}
`````

## `src/test/java/com/senior/payplay/core/PaymentHappyPathTest.java`

`````java
package com.senior.payplay.core;

import com.senior.payplay.core.view.PayResult;
import com.senior.payplay.core.view.PaymentEventView;
import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.core.view.ProviderView;
import com.senior.payplay.port.ProviderResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.senior.payplay.core.PayFixture.assertError;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Happy paths of the three methods and the read side (get, forOrder, events, providers). */
class PaymentHappyPathTest {

    private final PayFixture f = PayFixture.standard();

    @Test
    void cardPaymentSucceedsWithFeeMaskAndTimestamps() {
        PayResult r = f.paidCard("key-card-0001");
        PaymentView p = r.payment();
        assertTrue(r.created());
        assertFalse(r.replayed());
        assertEquals("PAY-000001", p.paymentId());
        assertEquals("O1", p.orderId());
        assertEquals(99_900L, p.amount());
        assertEquals("INR", p.currency());
        assertEquals("CARD", p.method());
        assertEquals("***001", p.instrumentMask());
        assertEquals("cardco", p.provider());
        assertEquals(1998L, p.fee());
        assertEquals("SUCCEEDED", p.status());
        assertEquals(0L, p.refundedAmount());
        assertNull(p.failureCode());
        assertEquals("2026-01-05T10:00:00Z", p.createdAt());
        assertEquals("2026-01-05T10:00:00Z", p.updatedAt());
        assertEquals(1, f.card.chargeCalls());
        assertEquals("PAY-000001", f.card.charges().get(0).merchantRef());
    }

    @Test
    void upiPaymentStaysPendingBecauseTheProviderIsAsynchronous() {
        f.upi.thenCharge(ProviderResult.pending("up-1"));
        PaymentView p = f.pay("key-upi-0001", "O1", "UPI", "ok001@payplay").payment();
        assertEquals("PENDING", p.status());
        assertEquals("upinet", p.provider());
        assertEquals(0L, p.fee());
        assertEquals("***001@payplay", p.instrumentMask());
    }

    @Test
    void walletPaymentUsesTheWalletProviderAndItsFee() {
        PaymentView p = f.pay("key-wal-0001", "O3", "WALLET", "wal_ok_007").payment();
        assertEquals("SUCCEEDED", p.status());
        assertEquals("walletly", p.provider());
        assertEquals(4_950L, p.amount());
        assertEquals(999L, p.fee());
        assertEquals("***007", p.instrumentMask());
    }

    @Test
    void declinedPaymentIsAResourceWithAFailureCode() {
        f.card.thenCharge(ProviderResult.declined("insufficient_funds", "no"));
        PaymentView p = f.pay("key-dec-0001", "O1", "CARD", "tok_card_decline_001").payment();
        assertEquals("DECLINED", p.status());
        assertEquals("insufficient_funds", p.failureCode());
    }

    @Test
    void readSideListsPaymentsAndEventsInOrder() {
        f.card.thenCharge(ProviderResult.declined("insufficient_funds", "no"));
        f.pay("key-first-001", "O1", "CARD", "tok_card_decline_001");
        f.paidCard("key-second-01");

        List<PaymentView> forOrder = f.service.forOrder("O1");
        assertEquals(List.of("PAY-000001", "PAY-000002"), forOrder.stream().map(PaymentView::paymentId).toList());
        assertEquals(List.of(), f.service.forOrder("O2"));
        assertEquals("SUCCEEDED", f.service.get("PAY-000002").status());

        List<PaymentEventView> events = f.service.events("PAY-000002");
        assertEquals(2, events.size());
        assertEquals(1, events.get(0).seq());
        assertEquals("CREATED", events.get(0).from());
        assertEquals("PENDING", events.get(0).to());
        assertEquals("SENT", events.get(0).trigger());
        assertEquals(2, events.get(1).seq());
        assertEquals("PENDING", events.get(1).from());
        assertEquals("SUCCEEDED", events.get(1).to());
        assertEquals("PROVIDER_SUCCESS", events.get(1).trigger());
    }

    @Test
    void readSideRejectsBadAndUnknownIds() {
        assertError(400, "invalid_payment_id", () -> f.service.get("PAY-1"));
        assertError(400, "invalid_payment_id", () -> f.service.events("pay-000001"));
        assertError(404, "payment_not_found", () -> f.service.get("PAY-000042"));
        assertError(404, "payment_not_found", () -> f.service.events("PAY-000042"));
        assertError(400, "invalid_order_id", () -> f.service.forOrder("order-1"));
        assertError(404, "unknown_order", () -> f.service.forOrder("O9"));
    }

    @Test
    void providersViewIsAscendingAndDescribesTheRegistry() {
        List<ProviderView> views = f.service.providers();
        assertEquals(List.of("cardco", "upinet", "walletly"), views.stream().map(ProviderView::name).toList());
        assertEquals(List.of("CARD"), views.get(0).methods());
        assertFalse(views.get(0).asynchronous());
        assertTrue(views.get(1).asynchronous());
        assertEquals("test flat 1998", views.get(0).fee());
    }
}
`````

## `src/test/java/com/senior/payplay/core/PaymentValidationTest.java`

`````java
package com.senior.payplay.core;

import com.senior.payplay.domain.OrderCatalog;
import com.senior.payplay.domain.PayPlayException;
import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.idempotency.IdempotencyRegistry;
import com.senior.payplay.observer.PaymentEventBus;
import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.ProviderRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static com.senior.payplay.core.PayFixture.assertError;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every validation code of brief 3.1, in the documented order, and the proof that validation has no side effects. */
class PaymentValidationTest {

    private final PayFixture f = PayFixture.standard();

    private PayCommand c(String order, Long amount, String currency, String method, String instrument, String hint) {
        return new PayCommand("key-valid-0001", order, amount, currency, method, instrument, hint, 0);
    }

    @Test
    void idempotencyKeyAndWaitAreCheckedFirst() {
        PayCommand badKey = new PayCommand("short", "O9", 1L, "USD", "x", "x", null, 99999);
        assertError(400, "invalid_idempotency_key", () -> f.service.pay(badKey));
        assertError(400, "invalid_idempotency_key",
                () -> f.service.pay(new PayCommand(null, "O1", 99_900L, "INR", "CARD", "tok_card_ok_001", null, 0)));
        assertError(400, "invalid_idempotency_key",
                () -> f.service.pay(new PayCommand("bad key with spaces", "O1", 99_900L, "INR", "CARD", "tok_card_ok_001", null, 0)));
        assertError(400, "invalid_wait",
                () -> f.service.pay(new PayCommand("key-valid-0001", "O9", 1L, "USD", "x", "x", null, -1)));
        assertError(400, "invalid_wait",
                () -> f.service.pay(new PayCommand("key-valid-0001", "O1", 99_900L, "INR", "CARD", "tok_card_ok_001", null, 5001)));
    }

    @Test
    void eachValidationCodeIsRaisedWithItsStatus() {
        assertError(404, "unknown_order", () -> f.service.pay(c("O9", 1L, "INR", "CARD", "tok_card_ok_001", null)));
        assertError(404, "unknown_order", () -> f.service.pay(c("o1", 99_900L, "INR", "CARD", "tok_card_ok_001", null)));
        assertError(400, "invalid_currency", () -> f.service.pay(c("O1", 99_900L, "USD", "CARD", "tok_card_ok_001", null)));
        assertError(400, "invalid_request", () -> f.service.pay(c("O1", 0L, "INR", "CARD", "tok_card_ok_001", null)));
        assertError(400, "invalid_request", () -> f.service.pay(c("O1", 10_000_001L, "INR", "CARD", "tok_card_ok_001", null)));
        assertError(422, "amount_mismatch", () -> f.service.pay(c("O1", 99_899L, "INR", "CARD", "tok_card_ok_001", null)));
        assertError(400, "unsupported_method", () -> f.service.pay(c("O1", 99_900L, "INR", "card", "tok_card_ok_001", null)));
        assertError(400, "unsupported_method", () -> f.service.pay(c("O1", 99_900L, "INR", "CHEQUE", "x", null)));
        assertError(400, "invalid_instrument", () -> f.service.pay(c("O1", 99_900L, "INR", "CARD", "wal_ok_001", null)));
        assertError(400, "unsupported_provider", () -> f.service.pay(c("O1", 99_900L, "INR", "CARD", "tok_card_ok_001", "nopay")));
        assertError(422, "provider_not_capable", () -> f.service.pay(c("O1", 99_900L, "INR", "CARD", "tok_card_ok_001", "upinet")));
    }

    @Test
    void missingFieldsAreInvalidRequest() {
        assertError(400, "invalid_request", () -> f.service.pay(c(null, 99_900L, "INR", "CARD", "tok_card_ok_001", null)));
        assertError(400, "invalid_request", () -> f.service.pay(c("O1", null, "INR", "CARD", "tok_card_ok_001", null)));
        assertError(400, "invalid_request", () -> f.service.pay(c("O1", 99_900L, null, "CARD", "tok_card_ok_001", null)));
        assertError(400, "invalid_request", () -> f.service.pay(c("O1", 99_900L, "INR", null, "tok_card_ok_001", null)));
        assertError(400, "invalid_request", () -> f.service.pay(c("O1", 99_900L, "INR", "CARD", null, null)));
    }

    @Test
    void whenSeveralThingsAreWrongTheDocumentedOrderDecidesWhichCodeWins() {
        // unknown order beats a bad currency
        assertError(404, "unknown_order", () -> f.service.pay(c("O9", 5L, "USD", "NOPE", "x", "nopay")));
        // bad currency beats a bad amount
        assertError(400, "invalid_currency", () -> f.service.pay(c("O1", 0L, "USD", "NOPE", "x", "nopay")));
        // amount range beats the mismatch and the method
        assertError(400, "invalid_request", () -> f.service.pay(c("O1", -5L, "INR", "NOPE", "x", "nopay")));
        // mismatch beats a bad method
        assertError(422, "amount_mismatch", () -> f.service.pay(c("O1", 5L, "INR", "NOPE", "x", "nopay")));
        // bad method beats a bad instrument
        assertError(400, "unsupported_method", () -> f.service.pay(c("O1", 99_900L, "INR", "NOPE", "x", "nopay")));
        // bad instrument beats a bad hint
        assertError(400, "invalid_instrument", () -> f.service.pay(c("O1", 99_900L, "INR", "CARD", "x", "nopay")));
        // unknown hint beats "not capable" because it cannot even be looked up
        assertError(400, "unsupported_provider", () -> f.service.pay(c("O1", 99_900L, "INR", "CARD", "tok_card_ok_001", "nopay")));
    }

    @Test
    void aPanLikeInstrumentIsRejectedAndNeverEchoed() {
        String pan = "4111111111111111";
        PayPlayException e = assertThrows(PayPlayException.class,
                () -> f.service.pay(c("O1", 99_900L, "INR", "CARD", pan, null)));
        assertEquals("invalid_instrument", e.code());
        assertFalse(e.getMessage().contains(pan));
        assertFalse(e.getMessage().contains("4111"));
    }

    @Test
    void noRoutingCandidateIsUnprocessable() {
        List<PaymentProvider> onlyCards = List.of(f.card);
        PaymentService service = new PaymentService(f.clock, new OrderCatalog(), new ProviderRegistry(onlyCards),
                new FakeRouting(onlyCards, false), new IdempotencyRegistry(), new PaymentEventBus(), f.signer, 1000, 0);
        assertTrue(f.wallet.capabilities().methods().contains(PaymentMethod.WALLET));
        assertError(422, "no_provider_for_method",
                () -> service.pay(new PayCommand("key-valid-0001", "O1", 99_900L, "INR", "WALLET", "wal_ok_001", null, 0)));
        assertError(400, "unsupported_provider",
                () -> service.pay(new PayCommand("key-valid-0001", "O1", 99_900L, "INR", "WALLET", "wal_ok_001", "walletly", 0)));
    }

    @Test
    void validationFailuresHaveNoSideEffects() {
        assertError(404, "unknown_order", () -> f.service.pay(c("O9", 1L, "INR", "CARD", "tok_card_ok_001", null)));
        assertError(422, "amount_mismatch", () -> f.service.pay(c("O1", 1L, "INR", "CARD", "tok_card_ok_001", null)));
        assertError(400, "invalid_instrument", () -> f.service.pay(c("O1", 99_900L, "INR", "CARD", "bad", null)));
        assertEquals(0, f.card.chargeCalls());
        assertEquals(0, f.idempotency.size());
        assertEquals(0, f.service.paymentCount());
        assertTrue(f.bus.countsByType().isEmpty());
        // the same key is still unused: a valid request with it creates a payment
        assertTrue(f.service.pay(c("O1", 99_900L, "INR", "CARD", "tok_card_ok_001", null)).created());
        assertEquals(Set.of("payment.created", "payment.state_changed"), f.bus.countsByType().keySet());
    }
}
`````

## `src/test/java/com/senior/payplay/core/ReconciliationTest.java`

`````java
package com.senior.payplay.core;

import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.core.view.ReconcileItem;
import com.senior.payplay.core.view.ReconcileReport;
import com.senior.payplay.port.ProviderResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Timeout -> UNKNOWN, reconciliation resolving it, and the ledger comparison. */
class ReconciliationTest {

    private final PayFixture f = PayFixture.standard();

    private PaymentView timeoutPayment() {
        f.card.thenCharge(ProviderResult.unknown("provider_timeout", "timeout"));
        PaymentView p = f.paidCard("key-timeout-001").payment();
        assertEquals("UNKNOWN", p.status());
        return p;
    }

    @Test
    void aTimeoutLeavesTheExplicitUnknownStateWithoutAFailureCode() {
        PaymentView p = timeoutPayment();
        assertEquals("cardco", p.provider());
        assertNull(p.failureCode());
        assertEquals(1, f.service.events(p.paymentId()).stream().filter(e -> e.to().equals("UNKNOWN")).count());
    }

    @Test
    void reconciliationResolvesAnUnknownPaymentToSuccessWhenTheVendorCharged() {
        PaymentView p = timeoutPayment();
        f.card.answerStatus(p.paymentId(), ProviderResult.approved("v-1"));

        ReconcileReport report = f.service.reconcile();
        assertEquals(1, report.examined());
        assertEquals(1, report.resolved());
        assertEquals(0, report.stillUnknown());
        ReconcileItem item = report.items().get(0);
        assertEquals(p.paymentId(), item.paymentId());
        assertEquals("cardco", item.provider());
        assertEquals("UNKNOWN", item.before());
        assertEquals("SUCCEEDED", item.after());
        assertEquals(List.of(), report.ledgerMismatches());
        assertEquals("SUCCEEDED", f.service.get(p.paymentId()).status());
        assertEquals(1, f.receipts.issued());
        assertEquals(1L, f.eventsOfType(p.paymentId(), "reconcile.resolved"));
    }

    @Test
    void reconciliationResolvesToFailureWhenTheVendorHasNoRecord() {
        PaymentView p = timeoutPayment(); // the fake has no ledger entry: queryStatus answers NOT_PROCESSED
        ReconcileReport report = f.service.reconcile();
        assertEquals(1, report.resolved());
        PaymentView after = f.service.get(p.paymentId());
        assertEquals("FAILED", after.status());
        assertEquals("not_found_at_provider", after.failureCode());
        assertEquals(List.of(), report.ledgerMismatches());
        // the order is free again
        assertEquals("SUCCEEDED", f.paidCard("key-retry-00001").payment().status());
    }

    @Test
    void reconciliationResolvesToDeclineWhenTheVendorDeclined() {
        PaymentView p = timeoutPayment();
        f.card.answerStatus(p.paymentId(), ProviderResult.declined("insufficient_funds", "no"));
        f.service.reconcile();
        PaymentView after = f.service.get(p.paymentId());
        assertEquals("DECLINED", after.status());
        assertEquals("insufficient_funds", after.failureCode());
    }

    @Test
    void anAmbiguousVendorAnswerLeavesThePaymentUnchangedAndCountsItStillUnknown() {
        PaymentView p = timeoutPayment();
        f.card.answerStatus(p.paymentId(), ProviderResult.unknown("provider_timeout", "still slow"));
        ReconcileReport report = f.service.reconcile();
        assertEquals(1, report.examined());
        assertEquals(0, report.resolved());
        assertEquals(1, report.stillUnknown());
        assertEquals("UNKNOWN", f.service.get(p.paymentId()).status());

        f.upi.thenCharge(ProviderResult.pending("up-1"));
        PaymentView pending = f.pay("key-pending-001", "O2", "UPI", "ok001@payplay").payment();
        f.upi.answerStatus(pending.paymentId(), ProviderResult.pending("up-1"));
        ReconcileReport second = f.service.reconcile();
        assertEquals(2, second.examined());
        assertEquals(2, second.stillUnknown());
        assertEquals("PENDING", f.service.get(pending.paymentId()).status());
    }

    @Test
    void aLostCallbackIsResolvedByReconciliation() {
        f.upi.thenCharge(ProviderResult.pending("up-1"));
        PaymentView p = f.pay("key-never-00001", "O1", "UPI", "never001@payplay").payment();
        f.upi.answerStatus(p.paymentId(), ProviderResult.approved("up-1"));
        f.service.reconcile();
        assertEquals("SUCCEEDED", f.service.get(p.paymentId()).status());
        assertEquals(1, f.receipts.issued());
    }

    @Test
    void onlyPaymentsOldEnoughAreExamined() {
        PayFixture aged = new PayFixture(false, false, 3000, 1000);
        aged.card.thenCharge(ProviderResult.unknown("provider_timeout", "timeout"));
        aged.paidCard("key-aged-000001");
        assertEquals(0, aged.service.reconcile().examined());
        aged.clock.advanceMillis(999);
        assertEquals(0, aged.service.reconcile().examined());
        aged.clock.advanceMillis(1);
        ReconcileReport report = aged.service.reconcile();
        assertEquals(1, report.examined());
        assertEquals(1, report.resolved());
    }

    @Test
    void settledPaymentsAreNotExamined() {
        f.paidCard("key-settled-001");
        ReconcileReport report = f.service.reconcile();
        assertEquals(0, report.examined());
        assertEquals(0, report.resolved());
        assertEquals(List.of(), report.items());
    }

    @Test
    void ledgerMismatchIsReportedWhenTheGatewayFailedButTheVendorCharged() {
        // The gateway believes nothing happened (NOT_PROCESSED) while the vendor's ledger says APPROVED.
        f.card.thenCharge(ProviderResult.notProcessed("card_down", "down"));
        PaymentView p = f.paidCard("key-mismatch-01").payment();
        assertEquals("FAILED", p.status());
        f.card.answerStatus(p.paymentId(), ProviderResult.approved("v-1"));
        assertEquals(List.of("paymentId=PAY-000001 gateway=FAILED vendor=APPROVED"), f.service.reconcile().ledgerMismatches());
    }

    @Test
    void ledgerMismatchIsReportedWhenTheGatewaySucceededButTheVendorHasNoCharge() {
        PaymentView p = f.paidCard("key-mismatch-02").payment();
        f.card.answerStatus(p.paymentId(), ProviderResult.notProcessed("no_record", "none"));
        assertEquals(List.of("paymentId=PAY-000001 gateway=SUCCEEDED vendor=NOT_PROCESSED"),
                f.service.reconcile().ledgerMismatches());
    }

    @Test
    void agreeingLedgersGiveAnEmptyMismatchList() {
        f.card.thenCharge(ProviderResult.declined("insufficient_funds", "no"));
        f.paidCard("key-agree-000001"); // DECLINED, the vendor ledger records the decline
        f.paidCard("key-agree-000002"); // SUCCEEDED
        f.service.refund(new RefundCommand("key-agree-rfd01", "PAY-000002", 100L, "partial"));
        ReconcileReport report = f.service.reconcile();
        assertTrue(report.ledgerMismatches().isEmpty(), report.ledgerMismatches().toString());
    }
}
`````

## `src/test/java/com/senior/payplay/core/RefundTest.java`

`````java
package com.senior.payplay.core;

import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.core.view.RefundResult;
import com.senior.payplay.domain.PayPlayException;
import com.senior.payplay.observer.PaymentDomainEvent;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static com.senior.payplay.core.PayFixture.assertError;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Refunds: partial, full, over-refund, wrong state, replay, provider decline and an unavailable provider. */
class RefundTest {

    private static final String PAY = "PAY-000001";

    private final PayFixture f = PayFixture.standard();

    private RefundResult refund(String key, long amount) {
        return f.service.refund(new RefundCommand(key, PAY, amount, "customer request"));
    }

    private void paid() {
        assertEquals("SUCCEEDED", f.paidCard("key-pay-0000001").payment().status());
    }

    @Test
    void aPartialRefundMovesThePaymentToPartiallyRefunded() {
        paid();
        RefundResult r = refund("key-rfd-0000001", 30_000);
        assertFalse(r.replayed());
        assertEquals("RFD-000001", r.refund().refundId());
        assertEquals(PAY, r.refund().paymentId());
        assertEquals(30_000L, r.refund().amount());
        assertEquals("customer request", r.refund().reason());
        assertEquals("PARTIALLY_REFUNDED", r.refund().paymentStatus());
        assertEquals(30_000L, r.refund().refundedAmount());
        assertEquals("2026-01-05T10:00:00Z", r.refund().createdAt());
        ProviderRefund sent = f.card.refunds().get(0);
        assertEquals(PAY, sent.merchantRef());
        assertEquals("RFD-000001", sent.refundRef());
        assertEquals(30_000L, sent.amount());
    }

    @Test
    void partialThenRemainderEndsRefundedAndFurtherRefundsAreRejected() {
        paid();
        refund("key-rfd-0000001", 30_000);
        RefundResult rest = refund("key-rfd-0000002", 69_900);
        assertEquals("REFUNDED", rest.refund().paymentStatus());
        assertEquals(99_900L, rest.refund().refundedAmount());
        assertEquals("RFD-000002", rest.refund().refundId());
        assertError(409, "invalid_refund_state", () -> refund("key-rfd-0000003", 1));
        assertEquals(2, f.card.refundCalls());
    }

    @Test
    void aFullRefundInOneStepEndsRefunded() {
        paid();
        assertEquals("REFUNDED", refund("key-rfd-0000001", 99_900).refund().paymentStatus());
    }

    @Test
    void refundingMoreThanTheCapturedAmountIsRejectedWithoutCallingTheProvider() {
        paid();
        assertError(422, "refund_exceeds_captured", () -> refund("key-rfd-0000001", 99_901));
        refund("key-rfd-0000002", 30_000);
        assertError(422, "refund_exceeds_captured", () -> refund("key-rfd-0000003", 69_901));
        assertEquals(1, f.card.refundCalls());
        assertEquals(30_000L, f.service.get(PAY).refundedAmount());
    }

    @Test
    void onlyASucceededOrPartiallyRefundedPaymentCanBeRefunded() {
        f.card.thenCharge(ProviderResult.declined("insufficient_funds", "no"));
        f.paidCard("key-decl-0000001"); // PAY-000001 DECLINED
        assertError(409, "invalid_refund_state", () -> refund("key-rfd-0000001", 100));

        f.upi.thenCharge(ProviderResult.pending("up-1"));
        PaymentView pending = f.pay("key-upi-0000001", "O1", "UPI", "ok001@payplay").payment();
        assertError(409, "invalid_refund_state",
                () -> f.service.refund(new RefundCommand("key-rfd-0000002", pending.paymentId(), 100L, "x")));
        assertEquals(0, f.card.refundCalls());
        assertEquals(0, f.upi.refundCalls());
    }

    @Test
    void theRefundInputsAreValidatedInTheDocumentedOrder() {
        paid();
        assertError(400, "invalid_idempotency_key", () -> f.service.refund(new RefundCommand("bad", PAY, 100L, "x")));
        assertError(400, "invalid_payment_id", () -> f.service.refund(new RefundCommand("key-rfd-0000001", "PAY-1", 0L, "")));
        assertError(404, "payment_not_found", () -> f.service.refund(new RefundCommand("key-rfd-0000001", "PAY-000099", 0L, "")));
        for (Long bad : new Long[] {0L, -5L, null}) {
            assertError(400, "invalid_refund_amount", () -> f.service.refund(new RefundCommand("key-rfd-0000001", PAY, bad, "")));
        }
        assertError(400, "invalid_request", () -> f.service.refund(new RefundCommand("key-rfd-0000001", PAY, 100L, "")));
        assertError(400, "invalid_request", () -> f.service.refund(new RefundCommand("key-rfd-0000001", PAY, 100L, null)));
        assertError(400, "invalid_request", () -> f.service.refund(new RefundCommand("key-rfd-0000001", PAY, 100L, "x".repeat(101))));
        assertEquals("RFD-000001",
                f.service.refund(new RefundCommand("key-rfd-0000001", PAY, 100L, "x".repeat(100))).refund().refundId());
    }

    @Test
    void replayingARefundReturnsTheSameRefundAndRefundsOnce() {
        paid();
        RefundResult first = refund("key-rfd-0000001", 30_000);
        RefundResult replay = refund("key-rfd-0000001", 30_000);
        assertTrue(replay.replayed());
        assertEquals(first.refund().refundId(), replay.refund().refundId());
        assertEquals(30_000L, replay.refund().refundedAmount());
        assertEquals(1, f.card.refundCalls());
        assertEquals(30_000L, f.service.get(PAY).refundedAmount());
    }

    @Test
    void reusingARefundKeyForAnotherRequestIsUnprocessable() {
        paid();
        refund("key-rfd-0000001", 30_000);
        assertError(422, "idempotency_key_reused", () -> refund("key-rfd-0000001", 30_001));
        assertError(422, "idempotency_key_reused",
                () -> f.service.refund(new RefundCommand("key-rfd-0000001", PAY, 30_000L, "another reason")));
        assertEquals(1, f.card.refundCalls());
    }

    @Test
    void aProviderDeclineIs422RecordsNothingAndFreesTheKey() {
        paid();
        f.card.thenRefund(ProviderResult.declined("refund_denied", "no"));
        assertError(422, "refund_declined", () -> refund("key-rfd-0000001", 30_000));
        assertEquals(0L, f.service.get(PAY).refundedAmount());
        assertEquals("SUCCEEDED", f.service.get(PAY).status());

        RefundResult retry = refund("key-rfd-0000001", 30_000);
        assertFalse(retry.replayed());
        assertEquals(30_000L, retry.refund().refundedAmount());
    }

    @Test
    void anUnavailableProviderIs502AbandonsTheClaimAndTheRetryReusesTheRefundReference() {
        paid();
        f.card.thenRefund(ProviderResult.unknown("provider_timeout", "timeout"));
        assertError(502, "provider_unavailable", () -> refund("key-rfd-0000001", 30_000));
        f.card.thenRefund(ProviderResult.notProcessed("card_down", "down"));
        assertError(502, "provider_unavailable", () -> refund("key-rfd-0000001", 30_000));
        assertEquals(0L, f.service.get(PAY).refundedAmount());
        assertEquals("SUCCEEDED", f.service.get(PAY).status());

        RefundResult retry = refund("key-rfd-0000001", 30_000);
        assertFalse(retry.replayed());
        // A vendor that deduplicates by refundRef relies on the retry sending the SAME reference (defect 9).
        List<String> refs = f.card.refunds().stream().map(ProviderRefund::refundRef).toList();
        assertEquals(List.of("RFD-000001", "RFD-000001", "RFD-000001"), refs);
        assertEquals("RFD-000001", retry.refund().refundId());
    }

    @Test
    @Timeout(60)
    void refundsOfOnePaymentAreSerializedSoTheTotalNeverExceedsTheCapture() throws Exception {
        paid();
        int n = 8; // 8 x 20000 requested against 99900 captured: exactly 4 fit
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<RefundResult>> futures = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                String key = "key-rfd-race-" + i + "-xx";
                futures.add(pool.submit(() -> {
                    start.await();
                    return refund(key, 20_000);
                }));
            }
            start.countDown();
            int approved = 0;
            int rejected = 0;
            for (Future<RefundResult> future : futures) {
                try {
                    future.get(30, TimeUnit.SECONDS);
                    approved++;
                } catch (ExecutionException e) {
                    PayPlayException pe = assertInstanceOf(PayPlayException.class, e.getCause());
                    assertEquals("refund_exceeds_captured", pe.code());
                    rejected++;
                }
            }
            assertEquals(4, approved);
            assertEquals(4, rejected);
            assertEquals(80_000L, f.service.get(PAY).refundedAmount());
            // the provider was never asked for a refund that the gateway then had to refuse
            assertEquals(4, f.card.refundCalls());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void aRefundPublishesTheStateChangeAndTheCompletionEvent() {
        paid();
        refund("key-rfd-0000001", 30_000);
        refund("key-rfd-0000002", 69_900);
        List<PaymentDomainEvent> trail = f.audit.trail(PAY);
        List<String> details = trail.stream().filter(e -> e.type().equals("payment.state_changed")).map(PaymentDomainEvent::detail).toList();
        assertEquals(List.of("CREATED->PENDING via SENT", "PENDING->SUCCEEDED via PROVIDER_SUCCESS",
                "SUCCEEDED->PARTIALLY_REFUNDED via REFUND_PARTIAL", "PARTIALLY_REFUNDED->REFUNDED via REFUND_FULL"), details);
        assertEquals(2L, f.eventsOfType(PAY, "refund.completed"));
        assertEquals(1, f.receipts.issued());
    }
}
`````

## `src/test/java/com/senior/payplay/core/RequestValidationTest.java`

`````java
package com.senior.payplay.core;

import org.junit.jupiter.api.Test;

import static com.senior.payplay.core.PayFixture.assertError;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Boundaries of the raw-string checks and the fingerprint. */
class RequestValidationTest {

    @Test
    void idempotencyKeyAndIdFormatsAreExact() {
        assertDoesNotThrow(() -> RequestValidation.requireKey("a".repeat(8)));
        assertDoesNotThrow(() -> RequestValidation.requireKey("A.b_c-1x"));
        assertDoesNotThrow(() -> RequestValidation.requireKey("k".repeat(64)));
        assertError(400, "invalid_idempotency_key", () -> RequestValidation.requireKey("k".repeat(7)));
        assertError(400, "invalid_idempotency_key", () -> RequestValidation.requireKey("k".repeat(65)));
        assertError(400, "invalid_idempotency_key", () -> RequestValidation.requireKey("key with space"));
        assertError(400, "invalid_idempotency_key", () -> RequestValidation.requireKey("key-0001\n"));
        assertError(400, "invalid_idempotency_key", () -> RequestValidation.requireKey(null));

        assertDoesNotThrow(() -> RequestValidation.requirePaymentId("PAY-000001"));
        assertError(400, "invalid_payment_id", () -> RequestValidation.requirePaymentId("PAY-0000001"));
        assertError(400, "invalid_payment_id", () -> RequestValidation.requirePaymentId("PAY-00000a"));
        assertError(400, "invalid_payment_id", () -> RequestValidation.requirePaymentId(null));

        assertDoesNotThrow(() -> RequestValidation.requireOrderId("O1"));
        assertDoesNotThrow(() -> RequestValidation.requireOrderId("O123456"));
        assertError(400, "invalid_order_id", () -> RequestValidation.requireOrderId("O1234567"));
        assertError(400, "invalid_order_id", () -> RequestValidation.requireOrderId("o1"));
        assertError(400, "invalid_order_id", () -> RequestValidation.requireOrderId("O"));
    }

    @Test
    void limitsOfWaitAmountAndReason() {
        assertDoesNotThrow(() -> RequestValidation.requireWait(0));
        assertDoesNotThrow(() -> RequestValidation.requireWait(5000));
        assertError(400, "invalid_wait", () -> RequestValidation.requireWait(-1));
        assertError(400, "invalid_wait", () -> RequestValidation.requireWait(5001));

        assertDoesNotThrow(() -> RequestValidation.requireAmountInRange(1));
        assertDoesNotThrow(() -> RequestValidation.requireAmountInRange(10_000_000));
        assertError(400, "invalid_request", () -> RequestValidation.requireAmountInRange(0));
        assertError(400, "invalid_request", () -> RequestValidation.requireAmountInRange(10_000_001));

        assertDoesNotThrow(() -> RequestValidation.requireRefundAmount(1L));
        assertError(400, "invalid_refund_amount", () -> RequestValidation.requireRefundAmount(0L));
        assertError(400, "invalid_refund_amount", () -> RequestValidation.requireRefundAmount(null));

        assertDoesNotThrow(() -> RequestValidation.requireReason("x"));
        assertDoesNotThrow(() -> RequestValidation.requireReason("x".repeat(100)));
        assertError(400, "invalid_request", () -> RequestValidation.requireReason(""));
        assertError(400, "invalid_request", () -> RequestValidation.requireReason("x".repeat(101)));
    }

    @Test
    void fingerprintIsADeterministicSha256HexOfTheParts() {
        String a = RequestValidation.fingerprint("O1", "99900", "INR", "CARD", "tok_card_ok_001", null);
        assertEquals(a, RequestValidation.fingerprint("O1", "99900", "INR", "CARD", "tok_card_ok_001", null));
        assertEquals(a, RequestValidation.fingerprint("O1", "99900", "INR", "CARD", "tok_card_ok_001", ""),
                "null counts as empty");
        assertTrue(a.matches("[0-9a-f]{64}"), a);
        assertNotEquals(a, RequestValidation.fingerprint("O1", "99900", "INR", "CARD", "tok_card_ok_002", null));
        assertNotEquals(a, RequestValidation.fingerprint("O1", "99900", "INR", "CARD", "tok_card_ok_001", "cardco"));
        // the separator keeps field boundaries: "ab|c" is not "a|bc"
        assertNotEquals(RequestValidation.fingerprint("ab", "c"), RequestValidation.fingerprint("a", "bc"));
    }
}
`````

## `src/test/java/com/senior/payplay/core/StrictJsonTest.java`

`````java
package com.senior.payplay.core;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The strict flat-object parser used for webhook bodies: attacker-controlled input, so everything else is rejected. */
class StrictJsonTest {

    private static Map<String, String> parse(String json) {
        return StrictJson.parseStringObject(json.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void parsesAFlatObjectOfStringsWithWhitespaceAndEscapes() {
        Map<String, String> m = parse(" {\n \"a\" : \"x\" ,\t\"b\":\"q\\\"\\\\\\/\\n\\u0041\" , \"c\":\"\" }\r\n");
        assertEquals(3, m.size());
        assertEquals("x", m.get("a"));
        assertEquals("q\"\\/\nA", m.get("b"));
        assertEquals("", m.get("c"));
        assertEquals(Map.of(), parse("{}"));
    }

    @Test
    void rejectsEverythingThatIsNotExactlyThatShape() {
        List<String> bad = List.of("", " ", "null", "[]", "\"x\"", "{", "{\"a\"}", "{\"a\":}", "{\"a\":1}", "{\"a\":true}",
                "{\"a\":null}", "{\"a\":[\"x\"]}", "{\"a\":{\"b\":\"c\"}}", "{'a':'b'}", "{a:\"b\"}", "{\"a\":\"b\",}",
                "{\"a\":\"b\"}{\"c\":\"d\"}", "{\"a\":\"b\"} x", "{\"a\":\"b\",\"a\":\"c\"}", "{\"a\":\"b\" \"c\":\"d\"}",
                "{\"a\":\"\\x\"}", "{\"a\":\"\\u12G4\"}", "{\"a\":\"unterminated}", "{\"a\":\"tab\there\"}",
                "\uFEFF{\"a\":\"b\"}");
        for (String json : bad) {
            assertThrows(IllegalArgumentException.class, () -> parse(json), json);
        }
    }

    @Test
    void rejectsNullAndInvalidUtf8() {
        assertThrows(IllegalArgumentException.class, () -> StrictJson.parseStringObject(null));
        byte[] invalid = {'{', '"', 'a', '"', ':', '"', (byte) 0xC3, (byte) 0x28, '"', '}'};
        assertThrows(IllegalArgumentException.class, () -> StrictJson.parseStringObject(invalid));
    }
}
`````

## `src/test/java/com/senior/payplay/core/Waits.java`

`````java
package com.senior.payplay.core;

import java.util.function.BooleanSupplier;

/** Bounded polling for conditions that another thread makes true; never a fixed sleep. */
final class Waits {

    private Waits() {
    }

    /** Polls every 5 ms until the condition holds or the timeout is over; returns the last evaluation. */
    static boolean until(BooleanSupplier condition, long timeoutMs) {
        long deadline = System.nanoTime() + timeoutMs * 1_000_000L;
        while (System.nanoTime() < deadline) {
            if (condition.getAsBoolean()) {
                return true;
            }
            try {
                Thread.sleep(5); // poll interval, bounded by the deadline above
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return condition.getAsBoolean();
            }
        }
        return condition.getAsBoolean();
    }
}
`````

## `src/test/java/com/senior/payplay/core/WebhookSignerTest.java`

`````java
package com.senior.payplay.core;

import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** HMAC-SHA256 signing and constant-time verification; the expected value is computed with javax.crypto itself. */
class WebhookSignerTest {

    private static final String SECRET = "unit-" + UUID.randomUUID();
    private static final byte[] BODY =
            "{\"eventId\":\"evt-0000001\",\"merchantRef\":\"PAY-000001\",\"event\":\"payment.succeeded\"}"
                    .getBytes(StandardCharsets.UTF_8);

    private final WebhookSigner signer = new WebhookSigner(SECRET);

    /** Independent computation of the reference value. */
    private static String reference(String secret, byte[] body) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(body));
    }

    @Test
    void signMatchesTheReferenceHmacAndIsLowerCaseHex() throws Exception {
        String sig = signer.sign(BODY);
        assertEquals(reference(SECRET, BODY), sig);
        assertEquals(64, sig.length());
        assertTrue(sig.matches("[0-9a-f]{64}"), sig);
        assertEquals(sig, signer.sign(BODY), "deterministic");
    }

    @Test
    void verifyAcceptsTheRightSignatureAndRejectsATamperedBody() {
        String sig = signer.sign(BODY);
        assertTrue(signer.verify(BODY, sig));
        byte[] tampered = BODY.clone();
        tampered[10] ^= 1;
        assertFalse(signer.verify(tampered, sig));
        assertFalse(signer.verify(new byte[0], sig));
    }

    @Test
    void verifyRejectsATamperedSignature() {
        String sig = signer.sign(BODY);
        char first = sig.charAt(0);
        String flipped = (first == '0' ? '1' : '0') + sig.substring(1);
        assertFalse(signer.verify(BODY, flipped));
        char last = sig.charAt(63);
        String flippedLast = sig.substring(0, 63) + (last == '0' ? '1' : '0');
        assertFalse(signer.verify(BODY, flippedLast));
    }

    @Test
    void verifyHandlesSignaturesOfOtherLengthsWithoutThrowing() {
        String sig = signer.sign(BODY);
        assertFalse(signer.verify(BODY, null));
        assertFalse(signer.verify(BODY, ""));
        assertFalse(signer.verify(BODY, "abc"));
        assertFalse(signer.verify(BODY, sig.substring(0, 63)));
        assertFalse(signer.verify(BODY, sig + "0"));
        assertFalse(signer.verify(BODY, sig + sig));
    }

    @Test
    void theContractIsLowerCaseHexOnly() {
        String sig = signer.sign(BODY);
        // 64 hex characters without a single letter a-f is astronomically unlikely, so upper-casing changes the text
        assertNotEquals(sig, sig.toUpperCase());
        assertFalse(signer.verify(BODY, sig.toUpperCase()));
    }

    @Test
    void differentSecretsSignDifferentlyAndABlankSecretIsRefused() throws Exception {
        String other = "other-" + UUID.randomUUID();
        WebhookSigner otherSigner = new WebhookSigner(other);
        assertNotEquals(signer.sign(BODY), otherSigner.sign(BODY));
        assertEquals(reference(other, BODY), otherSigner.sign(BODY));
        assertFalse(otherSigner.verify(BODY, signer.sign(BODY)));
        assertThrows(IllegalArgumentException.class, () -> new WebhookSigner(""));
        assertThrows(IllegalArgumentException.class, () -> new WebhookSigner("   "));
        assertThrows(IllegalArgumentException.class, () -> new WebhookSigner(null));
    }
}
`````

## `src/test/java/com/senior/payplay/core/WebhookTest.java`

`````java
package com.senior.payplay.core;

import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.core.view.WebhookResult;
import com.senior.payplay.port.ProviderResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static com.senior.payplay.core.PayFixture.assertError;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Webhook processing: authentication, strict shape, idempotency by event id and every "ignored" reason. */
class WebhookTest {

    private static final String REF = "PAY-000001";

    private final PayFixture f = PayFixture.standard();

    /** A PENDING UPI payment of O1 (PAY-000001). */
    private PaymentView pendingUpi() {
        f.upi.thenCharge(ProviderResult.pending("up-1"));
        PaymentView p = f.pay("key-upi-0000001", "O1", "UPI", "ok001@payplay").payment();
        assertEquals("PENDING", p.status());
        return p;
    }

    @Test
    void aBadOrMissingSignatureIsRejectedAndChangesNothing() {
        pendingUpi();
        byte[] body = PayFixture.webhookBody("evt-sig-000001", REF, "payment.succeeded");
        String good = f.signer.sign(body);
        String tampered = (good.charAt(0) == '0' ? "1" : "0") + good.substring(1);
        assertError(401, "webhook_signature_invalid", () -> f.service.webhook("upinet", tampered, body));
        assertError(401, "webhook_signature_invalid", () -> f.service.webhook("upinet", null, body));
        assertError(401, "webhook_signature_invalid", () -> f.service.webhook("upinet", "", body));
        assertError(401, "webhook_signature_invalid", () -> f.service.webhook("upinet", good, "{}".getBytes(StandardCharsets.UTF_8)));
        assertEquals("PENDING", f.service.get(REF).status());
        // nothing was remembered: the properly signed delivery of the same event id still applies
        assertEquals("applied", f.service.webhook("upinet", good, body).result());
    }

    @Test
    void anUnknownProviderIsNotFoundBeforeAnySignatureCheck() {
        pendingUpi();
        byte[] body = PayFixture.webhookBody("evt-unknown-001", REF, "payment.succeeded");
        assertError(404, "unknown_provider", () -> f.service.webhook("nopay", "bad", body));
        assertError(404, "unknown_provider", () -> f.service.webhook(null, f.signer.sign(body), body));
        assertError(404, "unknown_provider", () -> f.webhook("zenpay", "evt-unknown-002", REF, "payment.succeeded"));
    }

    @Test
    void aDuplicateEventIdIsAnsweredAndNotAppliedTwice() {
        pendingUpi();
        assertEquals("applied", f.webhook("upinet", "evt-dup-0000001", REF, "payment.succeeded").result());
        WebhookResult duplicate = f.webhook("upinet", "evt-dup-0000001", REF, "payment.succeeded");
        assertEquals("duplicate", duplicate.result());
        assertEquals(REF, duplicate.paymentId());
        assertEquals("SUCCEEDED", duplicate.paymentStatus());
        assertEquals(1L, f.eventsOfType(REF, "webhook.applied"));
        assertEquals(1L, f.eventsOfType(REF, "webhook.duplicate"));
        assertEquals(1, f.receipts.issued());
    }

    @Test
    void eventIdsAreRememberedPerProvider() {
        pendingUpi();
        // delivered to the wrong provider first: ignored, but that provider's memory is separate
        assertEquals("provider_mismatch", f.webhook("walletly", "evt-shared-0001", REF, "payment.succeeded").reason());
        assertEquals("applied", f.webhook("upinet", "evt-shared-0001", REF, "payment.succeeded").result());
    }

    @Test
    void aWebhookFromAnotherProviderIsIgnoredWithProviderMismatch() {
        pendingUpi();
        WebhookResult r = f.webhook("cardco", "evt-mismatch-01", REF, "payment.succeeded");
        assertEquals("ignored", r.result());
        assertEquals("provider_mismatch", r.reason());
        assertEquals("PENDING", r.paymentStatus());
        assertEquals("PENDING", f.service.get(REF).status());
        assertEquals(1L, f.eventsOfType(REF, "webhook.ignored"));
    }

    @Test
    void aSecondConfirmationIsIgnoredAsAlreadyApplied() {
        pendingUpi();
        f.webhook("upinet", "evt-first-000001", REF, "payment.succeeded");
        WebhookResult r = f.webhook("upinet", "evt-second-00001", REF, "payment.succeeded");
        assertEquals("ignored", r.result());
        assertEquals("already_applied", r.reason());
        assertEquals(1, f.service.events(REF).stream().filter(e -> e.to().equals("SUCCEEDED")).count());
    }

    @Test
    void aLateFailureForASucceededPaymentIsIgnoredAsIllegalTransition() {
        f.paidCard("key-card-0000001");
        WebhookResult r = f.webhook("cardco", "evt-late-0000001", REF, "payment.failed");
        assertEquals("ignored", r.result());
        assertEquals("illegal_transition", r.reason());
        assertEquals("SUCCEEDED", f.service.get(REF).status());
        assertEquals("SUCCEEDED", r.paymentStatus());
    }

    @Test
    void declineAndFailureEventsSetTheStatusAndTheFailureCode() {
        pendingUpi();
        assertEquals("applied", f.webhook("upinet", "evt-decline-001", REF, "payment.declined").result());
        PaymentView declined = f.service.get(REF);
        assertEquals("DECLINED", declined.status());
        assertEquals("provider_declined", declined.failureCode());

        f.upi.thenCharge(ProviderResult.pending("up-2"));
        PaymentView second = f.pay("key-upi-0000002", "O1", "UPI", "ok001@payplay").payment();
        assertEquals("applied", f.webhook("upinet", "evt-failed-0001", second.paymentId(), "payment.failed").result());
        PaymentView failed = f.service.get(second.paymentId());
        assertEquals("FAILED", failed.status());
        assertEquals("provider_failed", failed.failureCode());
    }

    @Test
    void malformedOrUnexpectedBodiesAreInvalidWebhook() {
        pendingUpi();
        String ok = "\"eventId\":\"evt-shape-00001\",\"merchantRef\":\"PAY-000001\",\"event\":\"payment.succeeded\"";
        List<String> bodies = List.of(
                "",
                "not json",
                "[]",
                "{}",
                "{" + ok + ",\"extra\":\"x\"}",
                "{\"eventId\":\"evt-shape-00001\",\"merchantRef\":\"PAY-000001\"}",
                "{\"eventId\":12345678,\"merchantRef\":\"PAY-000001\",\"event\":\"payment.succeeded\"}",
                "{\"eventId\":\"evt-shape-00001\",\"eventId\":\"evt-shape-00002\",\"merchantRef\":\"PAY-000001\",\"event\":\"payment.succeeded\"}",
                "{" + ok + "} trailing",
                "{\"eventId\":\"evt-shape-00001\",\"merchantRef\":\"PAY-000001\",\"event\":\"payment.refunded\"}",
                "{\"eventId\":\"short\",\"merchantRef\":\"PAY-000001\",\"event\":\"payment.succeeded\"}",
                "{\"eventId\":\"evt shape 00001\",\"merchantRef\":\"PAY-000001\",\"event\":\"payment.succeeded\"}",
                "{\"eventId\":\"evt-shape-00001\",\"merchantRef\":\"PAY-1\",\"event\":\"payment.succeeded\"}",
                "{\"eventId\":\"evt-shape-00001\",\"merchantRef\":{\"a\":\"b\"},\"event\":\"payment.succeeded\"}");
        for (String body : bodies) {
            assertError(400, "invalid_webhook", () -> f.signedRaw("upinet", body));
        }
        assertEquals("PENDING", f.service.get(REF).status());
        // a well-formed one is fine (whitespace and key order do not matter)
        assertEquals("applied", f.signedRaw("upinet",
                " { \"event\" : \"payment.succeeded\" , \"merchantRef\":\"PAY-000001\", \"eventId\":\"evt-shape-00001\" } ").result());
    }

    @Test
    void anUnknownPaymentIsNotFoundAndItsEventIdIsNotRemembered() {
        assertError(404, "payment_not_found", () -> f.webhook("upinet", "evt-early-00001", REF, "payment.succeeded"));
        pendingUpi();
        WebhookResult r = f.webhook("upinet", "evt-early-00001", REF, "payment.succeeded");
        assertEquals("applied", r.result());
        assertNull(r.reason());
    }

    @Test
    void aWebhookAfterReconciliationIsIgnoredAsAlreadyApplied() {
        pendingUpi();
        f.upi.answerStatus(REF, ProviderResult.approved("up-1"));
        f.service.reconcile();
        WebhookResult r = f.webhook("upinet", "evt-after-000001", REF, "payment.succeeded");
        assertEquals("already_applied", r.reason());
    }

    @Test
    @Timeout(60)
    void concurrentDeliveriesOfOneEventApplyExactlyOnce() throws Exception {
        pendingUpi();
        int n = 16;
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<WebhookResult>> futures = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    return f.webhook("upinet", "evt-race-0000001", REF, "payment.succeeded");
                }));
            }
            start.countDown();
            int applied = 0;
            int duplicates = 0;
            for (Future<WebhookResult> future : futures) {
                String result = future.get(30, TimeUnit.SECONDS).result();
                if (result.equals("applied")) {
                    applied++;
                } else if (result.equals("duplicate")) {
                    duplicates++;
                }
            }
            assertEquals(1, applied);
            assertEquals(n - 1, duplicates);
            assertEquals(1, f.receipts.issued());
        } finally {
            pool.shutdownNow();
        }
    }
}
`````

## `src/test/java/com/senior/payplay/domain/DomainBasicsTest.java`

`````java
package com.senior.payplay.domain;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Enums, exceptions and the order catalog: the small value types of the domain. */
class DomainBasicsTest {

    @Test
    void terminalStatusesAreExactlyDeclinedFailedRefunded() {
        Set<PaymentStatus> terminal = EnumSet.noneOf(PaymentStatus.class);
        for (PaymentStatus s : PaymentStatus.values()) {
            if (s.terminal()) {
                terminal.add(s);
            }
        }
        assertEquals(EnumSet.of(PaymentStatus.DECLINED, PaymentStatus.FAILED, PaymentStatus.REFUNDED), terminal);
    }

    @Test
    void settledStatusesAreEverythingExceptCreatedPendingUnknown() {
        Set<PaymentStatus> settled = EnumSet.noneOf(PaymentStatus.class);
        for (PaymentStatus s : PaymentStatus.values()) {
            if (s.settled()) {
                settled.add(s);
            }
        }
        assertEquals(EnumSet.of(PaymentStatus.SUCCEEDED, PaymentStatus.DECLINED, PaymentStatus.FAILED,
                PaymentStatus.PARTIALLY_REFUNDED, PaymentStatus.REFUNDED), settled);
    }

    @Test
    void enumsHaveTheContractSizes() {
        assertEquals(3, PaymentMethod.values().length);
        assertEquals(8, PaymentStatus.values().length);
        assertEquals(10, PaymentTrigger.values().length);
    }

    @Test
    void paymentMethodParseAcceptsOnlyTheExactUpperCaseName() {
        assertEquals(Optional.of(PaymentMethod.CARD), PaymentMethod.parse("CARD"));
        assertEquals(Optional.of(PaymentMethod.UPI), PaymentMethod.parse("UPI"));
        assertEquals(Optional.of(PaymentMethod.WALLET), PaymentMethod.parse("WALLET"));
    }

    @Test
    void paymentMethodParseRejectsNullBlankLowerCaseAndPaddedValues() {
        assertTrue(PaymentMethod.parse(null).isEmpty());
        assertTrue(PaymentMethod.parse("").isEmpty());
        assertTrue(PaymentMethod.parse("card").isEmpty());
        assertTrue(PaymentMethod.parse(" CARD").isEmpty());
        assertTrue(PaymentMethod.parse("CRYPTO").isEmpty());
    }

    @Test
    void payPlayExceptionCarriesStatusAndCode() {
        PayPlayException ex = new PayPlayException(422, "amount_mismatch", "msg");
        assertEquals(422, ex.httpStatus());
        assertEquals("amount_mismatch", ex.code());
        assertEquals("msg", ex.getMessage());
        assertTrue(new IllegalTransitionException(PaymentStatus.CREATED, PaymentTrigger.REFUND_FULL)
                instanceof PayPlayException);
    }

    @Test
    void orderCatalogHoldsTheThreeFixtureOrders() {
        OrderCatalog catalog = new OrderCatalog();
        assertEquals(new Order("O1", 99_900L, "INR"), catalog.find("O1").orElseThrow());
        assertEquals(new Order("O2", 250_000L, "INR"), catalog.find("O2").orElseThrow());
        assertEquals(new Order("O3", 4_950L, "INR"), catalog.find("O3").orElseThrow());
    }

    @Test
    void orderCatalogAllIsAscendingAndAllInr() {
        List<Order> all = new OrderCatalog().all();
        assertEquals(List.of("O1", "O2", "O3"), all.stream().map(Order::orderId).toList());
        for (Order o : all) {
            assertEquals("INR", o.currency());
        }
    }

    @Test
    void orderCatalogFindRejectsUnknownNullAndWrongCase() {
        OrderCatalog catalog = new OrderCatalog();
        assertTrue(catalog.find("O4").isEmpty());
        assertTrue(catalog.find(null).isEmpty());
        assertTrue(catalog.find("o1").isEmpty());
        assertTrue(catalog.find("").isEmpty());
    }

    @Test
    void orderCatalogListIsUnmodifiable() {
        List<Order> all = new OrderCatalog().all();
        assertThrows(UnsupportedOperationException.class, () -> all.add(new Order("O9", 1, "INR")));
        assertFalse(all.isEmpty());
    }
}
`````

## `src/test/java/com/senior/payplay/domain/PaymentRefundTest.java`

`````java
package com.senior.payplay.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The refund rules of {@link Payment#addRefund}: status check, amount check, partial and full. */
class PaymentRefundTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:01:00Z");

    private static Payment succeeded() {
        Payment p = PaymentTest.newPayment();
        p.apply(PaymentTrigger.SENT, NOW, "sent");
        p.apply(PaymentTrigger.PROVIDER_SUCCESS, NOW, "ok");
        return p;
    }

    private static PayPlayException refundFails(Payment p, long amount) {
        return assertThrows(PayPlayException.class, () -> p.addRefund("RFD-000009", "rkey-000009", amount, "r", NOW));
    }

    @Test
    void refundableEqualsTheAmountWhileSucceeded() {
        Payment p = succeeded();
        assertEquals(99_900L, p.refundable());
        assertEquals(0L, p.refundedAmount());
    }

    @Test
    void partialRefundMovesToPartiallyRefundedAndRecordsTheRefund() {
        Payment p = succeeded();
        Refund r = p.addRefund("RFD-000001", "rkey-000001", 30_000L, "damaged", NOW);
        assertEquals(new Refund("RFD-000001", "rkey-000001", 30_000L, "damaged", NOW), r);
        assertEquals(PaymentStatus.PARTIALLY_REFUNDED, p.status());
        assertEquals(30_000L, p.refundedAmount());
        assertEquals(69_900L, p.refundable());
        assertEquals(1, p.refunds().size());
        PaymentEvent last = p.events().get(p.events().size() - 1);
        assertEquals(PaymentTrigger.REFUND_PARTIAL, last.trigger());
        assertEquals(3, last.seq());
    }

    @Test
    void partialThenRemainderEndsRefundedAndRefundableIsZero() {
        Payment p = succeeded();
        p.addRefund("RFD-000001", "rkey-000001", 30_000L, "a", NOW);
        p.addRefund("RFD-000002", "rkey-000002", 69_900L, "b", NOW);
        assertEquals(PaymentStatus.REFUNDED, p.status());
        assertEquals(99_900L, p.refundedAmount());
        assertEquals(0L, p.refundable());
        assertEquals(2, p.refunds().size());
        assertEquals(PaymentTrigger.REFUND_FULL, p.events().get(p.events().size() - 1).trigger());
    }

    @Test
    void fullRefundInOneStepEndsRefunded() {
        Payment p = succeeded();
        p.addRefund("RFD-000001", "rkey-000001", 99_900L, "cancelled", NOW);
        assertEquals(PaymentStatus.REFUNDED, p.status());
        assertEquals(0L, p.refundable());
    }

    @Test
    void severalPartialRefundsStayPartiallyRefunded() {
        Payment p = succeeded();
        p.addRefund("RFD-000001", "rkey-000001", 100L, "a", NOW);
        p.addRefund("RFD-000002", "rkey-000002", 200L, "b", NOW);
        assertEquals(PaymentStatus.PARTIALLY_REFUNDED, p.status());
        assertEquals(300L, p.refundedAmount());
    }

    @Test
    void overRefundIsRejectedWith422AndChangesNothing() {
        Payment p = succeeded();
        PayPlayException ex = refundFails(p, 99_901L);
        assertEquals(422, ex.httpStatus());
        assertEquals("refund_exceeds_captured", ex.code());
        assertEquals(PaymentStatus.SUCCEEDED, p.status());
        assertEquals(0L, p.refundedAmount());
        assertTrue(p.refunds().isEmpty());
        assertEquals(2, p.events().size());
    }

    @Test
    void cumulativeOverRefundIsRejected() {
        Payment p = succeeded();
        p.addRefund("RFD-000001", "rkey-000001", 90_000L, "a", NOW);
        PayPlayException ex = refundFails(p, 10_000L);
        assertEquals("refund_exceeds_captured", ex.code());
        assertEquals(90_000L, p.refundedAmount());
    }

    @Test
    void amountBelowOneIsRejectedWith400() {
        Payment p = succeeded();
        assertEquals("invalid_refund_amount", refundFails(p, 0L).code());
        PayPlayException negative = refundFails(p, -1L);
        assertEquals(400, negative.httpStatus());
        assertEquals("invalid_refund_amount", negative.code());
    }

    @Test
    void refundInAnyStatusExceptSucceededOrPartiallyRefundedIsRejectedWith409() {
        Payment created = PaymentTest.newPayment();
        assertEquals("invalid_refund_state", refundFails(created, 100L).code());

        Payment pending = PaymentTest.newPayment();
        pending.apply(PaymentTrigger.SENT, NOW, "sent");
        assertEquals("invalid_refund_state", refundFails(pending, 100L).code());

        Payment unknown = PaymentTest.newPayment();
        unknown.apply(PaymentTrigger.SENT, NOW, "sent");
        unknown.apply(PaymentTrigger.PROVIDER_TIMEOUT, NOW, "t");
        assertEquals("invalid_refund_state", refundFails(unknown, 100L).code());

        Payment declined = PaymentTest.newPayment();
        declined.apply(PaymentTrigger.SENT, NOW, "sent");
        declined.apply(PaymentTrigger.PROVIDER_DECLINE, NOW, "d");
        PayPlayException ex = refundFails(declined, 100L);
        assertEquals(409, ex.httpStatus());
        assertEquals("invalid_refund_state", ex.code());
    }

    @Test
    void refundOfAnAlreadyFullyRefundedPaymentIsRejectedAs409() {
        Payment p = succeeded();
        p.addRefund("RFD-000001", "rkey-000001", 99_900L, "all", NOW);
        PayPlayException ex = refundFails(p, 1L);
        assertEquals(409, ex.httpStatus());
        assertEquals("invalid_refund_state", ex.code());
    }

    @Test
    @Timeout(20)
    void concurrentRefundsNeverExceedTheCapturedAmount() throws Exception {
        Payment p = succeeded();
        int threads = 20; // 20 x 10 000 > 99 900: at most nine can succeed
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger ok = new AtomicInteger();
        for (int i = 0; i < threads; i++) {
            int n = i;
            Thread.ofPlatform().start(() -> {
                try {
                    start.await();
                    p.addRefund("RFD-" + n, "rkey-" + n, 10_000L, "r", NOW);
                    ok.incrementAndGet();
                } catch (PayPlayException e) {
                    // expected for the losers
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            });
        }
        start.countDown();
        assertTrue(done.await(10, TimeUnit.SECONDS));
        assertEquals(9, ok.get());
        assertEquals(90_000L, p.refundedAmount());
        assertEquals(9_900L, p.refundable());
        assertEquals(PaymentStatus.PARTIALLY_REFUNDED, p.status());
    }
}
`````

## `src/test/java/com/senior/payplay/domain/PaymentRequestTest.java`

`````java
package com.senior.payplay.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The validating Builder of {@link PaymentRequest}. */
class PaymentRequestTest {

    private static PaymentRequest.Builder valid() {
        return PaymentRequest.builder()
                .orderId("O1")
                .amount(99_900L)
                .currency("INR")
                .method(PaymentMethod.CARD)
                .instrument("tok_card_ok_001");
    }

    private static PayPlayException rejected(PaymentRequest.Builder b) {
        PayPlayException ex = assertThrows(PayPlayException.class, b::build);
        assertEquals(400, ex.httpStatus());
        assertEquals("invalid_request", ex.code());
        return ex;
    }

    @Test
    void buildsAnImmutableValueWithAllFields() {
        PaymentRequest r = valid().providerHint("cardco").build();
        assertEquals("O1", r.orderId());
        assertEquals(99_900L, r.amount());
        assertEquals("INR", r.currency());
        assertEquals(PaymentMethod.CARD, r.method());
        assertEquals("tok_card_ok_001", r.instrument());
        assertEquals("cardco", r.providerHint());
    }

    @Test
    void providerHintIsOptional() {
        assertNull(valid().build().providerHint());
    }

    @Test
    void missingRequiredFieldsAreRejected() {
        rejected(valid().orderId(null));
        rejected(valid().currency(null));
        rejected(valid().method(null));
        rejected(valid().instrument(null));
    }

    @Test
    void amountBelowOneIsRejected() {
        rejected(valid().amount(0));
        rejected(valid().amount(-5));
    }

    @Test
    void amountAboveTenMillionIsRejected() {
        rejected(valid().amount(10_000_001L));
    }

    @Test
    void amountBoundariesAreAccepted() {
        assertEquals(1L, valid().amount(1).build().amount());
        assertEquals(10_000_000L, valid().amount(10_000_000L).build().amount());
    }

    @Test
    void errorMessageNamesTheFieldButNeverTheInstrument() {
        PayPlayException ex = rejected(valid().amount(0).instrument("tok_card_ok_001"));
        assertFalse(ex.getMessage().contains("tok_card_ok_001"));
        PayPlayException missing = rejected(valid().orderId(null));
        assertEquals("orderId is required", missing.getMessage());
    }

    @Test
    void emptyBuilderIsRejected() {
        rejected(PaymentRequest.builder());
    }
}
`````

## `src/test/java/com/senior/payplay/domain/PaymentTest.java`

`````java
package com.senior.payplay.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Lifecycle, history and waiting of the {@link Payment} aggregate. Refund rules: PaymentRefundTest. */
class PaymentTest {

    static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");
    static final Instant T1 = Instant.parse("2026-01-01T00:00:05Z");
    static final Instant T2 = Instant.parse("2026-01-01T00:00:09Z");

    static Payment newPayment() {
        return new Payment("PAY-000001", "key-0000001", "fp", new Order("O1", 99_900L, "INR"),
                PaymentMethod.CARD, "***001", 1_998L, T0);
    }

    @Test
    void newPaymentIsCreatedWithTheRequestFactsAndNoHistory() {
        Payment p = newPayment();
        assertEquals("PAY-000001", p.id());
        assertEquals("key-0000001", p.idempotencyKey());
        assertEquals("fp", p.fingerprint());
        assertEquals("O1", p.orderId());
        assertEquals(99_900L, p.amount());
        assertEquals("INR", p.currency());
        assertEquals(PaymentMethod.CARD, p.method());
        assertEquals("***001", p.instrumentMask());
        assertEquals(1_998L, p.fee());
        assertEquals(PaymentStatus.CREATED, p.status());
        assertEquals(T0, p.createdAt());
        assertEquals(T0, p.updatedAt());
        assertTrue(p.events().isEmpty());
        assertTrue(p.refunds().isEmpty());
        assertEquals(0L, p.refundedAmount());
        assertEquals(0L, p.refundable());
    }

    @Test
    void providerAndFailureCodeAreNullUntilSet() {
        Payment p = newPayment();
        assertNull(p.provider());
        assertNull(p.failureCode());
        p.assignProvider("cardco");
        p.failureCode("insufficient_funds");
        assertEquals("cardco", p.provider());
        assertEquals("insufficient_funds", p.failureCode());
    }

    @Test
    void successfulLifecycleAppendsEventsWithSequenceNumbersFromOne() {
        Payment p = newPayment();
        assertEquals(PaymentStatus.PENDING, p.apply(PaymentTrigger.SENT, T1, "sent"));
        assertEquals(PaymentStatus.SUCCEEDED, p.apply(PaymentTrigger.PROVIDER_SUCCESS, T2, "ok"));
        List<PaymentEvent> events = p.events();
        assertEquals(2, events.size());
        assertEquals(new PaymentEvent(1, PaymentStatus.CREATED, PaymentStatus.PENDING, PaymentTrigger.SENT, "sent", T1),
                events.get(0));
        assertEquals(new PaymentEvent(2, PaymentStatus.PENDING, PaymentStatus.SUCCEEDED,
                PaymentTrigger.PROVIDER_SUCCESS, "ok", T2), events.get(1));
        assertEquals(PaymentStatus.SUCCEEDED, p.status());
        assertEquals(T2, p.updatedAt());
        assertEquals(T0, p.createdAt());
    }

    @Test
    void timeoutPathPassesThroughUnknownAndIsResolvedByReconciliation() {
        Payment p = newPayment();
        p.apply(PaymentTrigger.SENT, T1, "sent");
        p.apply(PaymentTrigger.PROVIDER_TIMEOUT, T1, "timeout");
        assertEquals(PaymentStatus.UNKNOWN, p.status());
        p.apply(PaymentTrigger.RECONCILED_SUCCESS, T2, "reconciled");
        assertEquals(PaymentStatus.SUCCEEDED, p.status());
        assertEquals(List.of(1, 2, 3), p.events().stream().map(PaymentEvent::seq).toList());
    }

    @Test
    void createdPaymentCanFailWhenNoProviderCouldBeTried() {
        Payment p = newPayment();
        assertEquals(PaymentStatus.FAILED, p.apply(PaymentTrigger.PROVIDER_FAILURE, T1, "no provider"));
        assertTrue(p.status().terminal());
    }

    @Test
    void illegalTransitionThrowsAndLeavesStatusAndHistoryUnchanged() {
        Payment p = newPayment();
        p.apply(PaymentTrigger.SENT, T1, "sent");
        p.apply(PaymentTrigger.PROVIDER_DECLINE, T1, "declined");
        IllegalTransitionException ex = assertThrows(IllegalTransitionException.class,
                () -> p.apply(PaymentTrigger.PROVIDER_SUCCESS, T2, "late"));
        assertEquals(409, ex.httpStatus());
        assertEquals(PaymentStatus.DECLINED, p.status());
        assertEquals(2, p.events().size());
        assertEquals(T1, p.updatedAt());
    }

    @Test
    void eventsAndRefundsAreSnapshotsThatCannotBeModified() {
        Payment p = newPayment();
        p.apply(PaymentTrigger.SENT, T1, "sent");
        List<PaymentEvent> snapshot = p.events();
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add(snapshot.get(0)));
        p.apply(PaymentTrigger.PROVIDER_SUCCESS, T2, "ok");
        assertEquals(1, snapshot.size(), "an earlier snapshot does not grow");
        assertThrows(UnsupportedOperationException.class, () -> p.refunds().clear());
    }

    @Test
    void awaitSettledReturnsTrueImmediatelyWhenAlreadySettled() throws InterruptedException {
        Payment p = newPayment();
        p.apply(PaymentTrigger.SENT, T1, "sent");
        p.apply(PaymentTrigger.PROVIDER_DECLINE, T1, "declined");
        assertTrue(p.awaitSettled(0));
    }

    @Test
    @Timeout(10)
    void awaitSettledTimesOutWhilePendingAndWhileUnknown() throws InterruptedException {
        Payment p = newPayment();
        assertFalse(p.awaitSettled(30), "CREATED is not settled");
        p.apply(PaymentTrigger.SENT, T1, "sent");
        assertFalse(p.awaitSettled(30), "PENDING is not settled");
        p.apply(PaymentTrigger.PROVIDER_TIMEOUT, T1, "timeout");
        assertFalse(p.awaitSettled(30), "UNKNOWN is not settled");
    }

    @Test
    @Timeout(10)
    void awaitSettledIsWokenByAnotherThreadApplyingTheOutcome() throws Exception {
        Payment p = newPayment();
        p.apply(PaymentTrigger.SENT, T1, "sent");
        AtomicBoolean result = new AtomicBoolean(false);
        CountDownLatch waiterRunning = new CountDownLatch(1);
        CountDownLatch waiterDone = new CountDownLatch(1);
        Thread waiter = new Thread(() -> {
            try {
                waiterRunning.countDown();
                result.set(p.awaitSettled(8_000)); // generous bound; the wake-up must come long before
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                waiterDone.countDown();
            }
        });
        waiter.start();
        assertTrue(waiterRunning.await(5, TimeUnit.SECONDS));
        // If the waiter has not reached wait() yet it sees the settled status at its first check:
        // both interleavings must end with true, so no sleep is needed for ordering.
        p.apply(PaymentTrigger.PROVIDER_SUCCESS, T2, "webhook");
        assertTrue(waiterDone.await(5, TimeUnit.SECONDS), "waiter must be released");
        assertTrue(result.get());
    }

    @Test
    @Timeout(10)
    void awaitSettledPropagatesInterruption() throws Exception {
        Payment p = newPayment();
        p.apply(PaymentTrigger.SENT, T1, "sent");
        AtomicBoolean interrupted = new AtomicBoolean(false);
        CountDownLatch waiterRunning = new CountDownLatch(1);
        Thread waiter = new Thread(() -> {
            try {
                waiterRunning.countDown();
                p.awaitSettled(8_000);
            } catch (InterruptedException e) {
                interrupted.set(true);
            }
        });
        waiter.start();
        assertTrue(waiterRunning.await(5, TimeUnit.SECONDS));
        waiter.interrupt(); // delivered even if the waiter is not in wait() yet: the flag stays set
        waiter.join(5_000);
        assertFalse(waiter.isAlive());
        assertTrue(interrupted.get());
    }

    @Test
    @Timeout(20)
    void concurrentConflictingTriggersLetExactlyOneWin() throws Exception {
        Payment p = newPayment();
        p.apply(PaymentTrigger.SENT, T1, "sent");
        int threads = 16;
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger accepted = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        for (int i = 0; i < threads; i++) {
            PaymentTrigger t = i % 2 == 0 ? PaymentTrigger.PROVIDER_SUCCESS : PaymentTrigger.PROVIDER_DECLINE;
            Thread.ofPlatform().start(() -> {
                try {
                    start.await();
                    p.apply(t, T2, "race");
                    accepted.incrementAndGet();
                } catch (IllegalTransitionException e) {
                    rejected.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            });
        }
        start.countDown();
        assertTrue(done.await(10, TimeUnit.SECONDS));
        assertEquals(1, accepted.get());
        assertEquals(threads - 1, rejected.get());
        assertEquals(2, p.events().size());
        assertTrue(p.status() == PaymentStatus.SUCCEEDED || p.status() == PaymentStatus.DECLINED);
    }
}
`````

## `src/test/java/com/senior/payplay/domain/state/PaymentStateTableTest.java`

`````java
package com.senior.payplay.domain.state;

import com.senior.payplay.domain.IllegalTransitionException;
import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Exhaustive state table test: 8 states x 10 triggers = 80 cells, checked against an EXPLICIT expected
 * matrix typed from the contract (GENERATION_BRIEF section 3.2), never derived from the implementation.
 */
class PaymentStateTableTest {

    /** from -> (trigger -> expected target). A missing trigger means "not accepted". */
    private static final Map<PaymentStatus, Map<PaymentTrigger, PaymentStatus>> EXPECTED = new EnumMap<>(PaymentStatus.class);

    static {
        for (PaymentStatus s : PaymentStatus.values()) {
            EXPECTED.put(s, new EnumMap<>(PaymentTrigger.class));
        }
        // CREATED
        allow(PaymentStatus.CREATED, PaymentTrigger.SENT, PaymentStatus.PENDING);
        allow(PaymentStatus.CREATED, PaymentTrigger.PROVIDER_FAILURE, PaymentStatus.FAILED);
        // PENDING
        allow(PaymentStatus.PENDING, PaymentTrigger.PROVIDER_SUCCESS, PaymentStatus.SUCCEEDED);
        allow(PaymentStatus.PENDING, PaymentTrigger.PROVIDER_DECLINE, PaymentStatus.DECLINED);
        allow(PaymentStatus.PENDING, PaymentTrigger.PROVIDER_FAILURE, PaymentStatus.FAILED);
        allow(PaymentStatus.PENDING, PaymentTrigger.PROVIDER_TIMEOUT, PaymentStatus.UNKNOWN);
        allow(PaymentStatus.PENDING, PaymentTrigger.RECONCILED_SUCCESS, PaymentStatus.SUCCEEDED);
        allow(PaymentStatus.PENDING, PaymentTrigger.RECONCILED_DECLINE, PaymentStatus.DECLINED);
        allow(PaymentStatus.PENDING, PaymentTrigger.RECONCILED_FAILURE, PaymentStatus.FAILED);
        // UNKNOWN (no second timeout)
        allow(PaymentStatus.UNKNOWN, PaymentTrigger.PROVIDER_SUCCESS, PaymentStatus.SUCCEEDED);
        allow(PaymentStatus.UNKNOWN, PaymentTrigger.PROVIDER_DECLINE, PaymentStatus.DECLINED);
        allow(PaymentStatus.UNKNOWN, PaymentTrigger.PROVIDER_FAILURE, PaymentStatus.FAILED);
        allow(PaymentStatus.UNKNOWN, PaymentTrigger.RECONCILED_SUCCESS, PaymentStatus.SUCCEEDED);
        allow(PaymentStatus.UNKNOWN, PaymentTrigger.RECONCILED_DECLINE, PaymentStatus.DECLINED);
        allow(PaymentStatus.UNKNOWN, PaymentTrigger.RECONCILED_FAILURE, PaymentStatus.FAILED);
        // SUCCEEDED
        allow(PaymentStatus.SUCCEEDED, PaymentTrigger.REFUND_PARTIAL, PaymentStatus.PARTIALLY_REFUNDED);
        allow(PaymentStatus.SUCCEEDED, PaymentTrigger.REFUND_FULL, PaymentStatus.REFUNDED);
        // PARTIALLY_REFUNDED
        allow(PaymentStatus.PARTIALLY_REFUNDED, PaymentTrigger.REFUND_PARTIAL, PaymentStatus.PARTIALLY_REFUNDED);
        allow(PaymentStatus.PARTIALLY_REFUNDED, PaymentTrigger.REFUND_FULL, PaymentStatus.REFUNDED);
        // DECLINED, FAILED, REFUNDED: nothing
    }

    private static void allow(PaymentStatus from, PaymentTrigger t, PaymentStatus to) {
        EXPECTED.get(from).put(t, to);
    }

    @Test
    void everyOneOfTheEightyCellsMatchesTheContractTable() {
        int cells = 0;
        for (PaymentStatus from : PaymentStatus.values()) {
            PaymentState state = PaymentStates.of(from);
            for (PaymentTrigger t : PaymentTrigger.values()) {
                cells++;
                PaymentStatus expected = EXPECTED.get(from).get(t);
                String cell = from + " + " + t;
                if (expected == null) {
                    assertFalse(state.accepts(t), cell + " must not be accepted");
                    IllegalTransitionException ex =
                            assertThrows(IllegalTransitionException.class, () -> state.next(t), cell);
                    assertEquals(from, ex.from(), cell);
                    assertEquals(t, ex.trigger(), cell);
                } else {
                    assertTrue(state.accepts(t), cell + " must be accepted");
                    assertEquals(expected, state.next(t).status(), cell);
                }
            }
        }
        assertEquals(80, cells);
    }

    @Test
    void theExpectedMatrixHasExactlyNineteenAcceptedCells() {
        int accepted = 0;
        for (Map<PaymentTrigger, PaymentStatus> row : EXPECTED.values()) {
            accepted += row.size();
        }
        // 2 (CREATED) + 7 (PENDING) + 6 (UNKNOWN) + 2 (SUCCEEDED) + 2 (PARTIALLY_REFUNDED)
        assertEquals(19, accepted);
    }

    @Test
    void terminalStatesRejectEveryTrigger() {
        for (PaymentStatus s : PaymentStatus.values()) {
            if (!s.terminal()) {
                continue;
            }
            PaymentState state = PaymentStates.of(s);
            for (PaymentTrigger t : PaymentTrigger.values()) {
                assertFalse(state.accepts(t), s + " + " + t);
                assertThrows(IllegalTransitionException.class, () -> state.next(t), s + " + " + t);
            }
        }
    }

    @Test
    void exactlyDeclinedFailedAndRefundedAreTerminalAndTheyAcceptNothing() {
        for (PaymentStatus s : PaymentStatus.values()) {
            boolean acceptsNothing = EXPECTED.get(s).isEmpty();
            assertEquals(acceptsNothing, s.terminal(), s.name());
        }
    }

    @Test
    void illegalTransitionCarriesHttp409AndStableCode() {
        IllegalTransitionException ex = assertThrows(IllegalTransitionException.class,
                () -> PaymentStates.of(PaymentStatus.SUCCEEDED).next(PaymentTrigger.PROVIDER_FAILURE));
        assertEquals(409, ex.httpStatus());
        assertEquals("illegal_transition", ex.code());
        assertNotNull(ex.getMessage());
        assertTrue(ex.getMessage().contains("PROVIDER_FAILURE"));
        assertTrue(ex.getMessage().contains("SUCCEEDED"));
    }

    @Test
    void initialStateIsCreatedAndStatesAreSingletons() {
        assertEquals(PaymentStatus.CREATED, PaymentStates.initial().status());
        assertSame(PaymentStates.initial(), PaymentStates.of(PaymentStatus.CREATED));
        for (PaymentStatus s : PaymentStatus.values()) {
            assertSame(PaymentStates.of(s), PaymentStates.of(s), s.name());
            assertEquals(s, PaymentStates.of(s).status());
        }
    }

    @Test
    void nextStateIsTheSingletonOfTheTargetStatus() {
        PaymentState pending = PaymentStates.initial().next(PaymentTrigger.SENT);
        assertSame(PaymentStates.of(PaymentStatus.PENDING), pending);
        assertSame(PaymentStates.of(PaymentStatus.UNKNOWN), pending.next(PaymentTrigger.PROVIDER_TIMEOUT));
    }

    @Test
    void nullTriggerIsNotAcceptedAndIsAnIllegalTransition() {
        PaymentState created = PaymentStates.initial();
        assertFalse(created.accepts(null));
        assertThrows(IllegalTransitionException.class, () -> created.next(null));
    }

    @Test
    void unknownIsNotSettledAndTimeoutTwiceIsRejected() {
        assertFalse(PaymentStatus.UNKNOWN.settled());
        PaymentState unknown = PaymentStates.of(PaymentStatus.UNKNOWN);
        assertFalse(unknown.accepts(PaymentTrigger.PROVIDER_TIMEOUT));
        assertFalse(unknown.accepts(PaymentTrigger.SENT));
    }
}
`````

## `src/test/java/com/senior/payplay/idempotency/IdempotencyRegistryTest.java`

`````java
package com.senior.payplay.idempotency;

import com.senior.payplay.domain.PayPlayException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IdempotencyRegistryTest {

    @Test
    void firstClaimIsFreshAndTheSecondIsADuplicateWithTheSameFingerprint() {
        IdempotencyRegistry registry = new IdempotencyRegistry();
        IdempotencyRegistry.Claim first = registry.claim("pay", "key-0000001", "fp-A");
        IdempotencyRegistry.Claim second = registry.claim("pay", "key-0000001", "fp-A");
        assertTrue(first.fresh());
        assertTrue(first.fingerprintMatches());
        assertFalse(second.fresh());
        assertTrue(second.fingerprintMatches());
        assertEquals(1, registry.size());
    }

    @Test
    void duplicateWithAnotherFingerprintIsFlaggedAndStillNotFresh() {
        IdempotencyRegistry registry = new IdempotencyRegistry();
        registry.claim("pay", "key-0000001", "fp-A");
        IdempotencyRegistry.Claim other = registry.claim("pay", "key-0000001", "fp-B");
        assertFalse(other.fresh());
        assertFalse(other.fingerprintMatches());
    }

    @Test
    void sameKeyInAnotherScopeIsAnIndependentClaim() {
        IdempotencyRegistry registry = new IdempotencyRegistry();
        assertTrue(registry.claim("pay", "key-0000001", "fp").fresh());
        assertTrue(registry.claim("refund", "key-0000001", "fp").fresh());
        assertEquals(2, registry.size());
    }

    @Test
    void awaitResourceIdReturnsImmediatelyAfterComplete() {
        IdempotencyRegistry registry = new IdempotencyRegistry();
        registry.claim("pay", "key-0000001", "fp");
        registry.complete("pay", "key-0000001", "PAY-000001");
        IdempotencyRegistry.Claim dup = registry.claim("pay", "key-0000001", "fp");
        assertEquals("PAY-000001", dup.awaitResourceId(0));
    }

    @Test
    @Timeout(10)
    void awaitResourceIdCompletesWhenAnotherThreadCompletes() throws Exception {
        IdempotencyRegistry registry = new IdempotencyRegistry();
        registry.claim("pay", "key-0000001", "fp");
        IdempotencyRegistry.Claim dup = registry.claim("pay", "key-0000001", "fp");
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            CountDownLatch waiting = new CountDownLatch(1);
            Future<String> result = pool.submit(() -> {
                waiting.countDown();
                return dup.awaitResourceId(8_000);
            });
            assertTrue(waiting.await(5, TimeUnit.SECONDS));
            registry.complete("pay", "key-0000001", "PAY-000007");
            assertEquals("PAY-000007", result.get(5, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void awaitResourceIdTimesOutWith503RequestInProgress() {
        IdempotencyRegistry registry = new IdempotencyRegistry();
        registry.claim("pay", "key-0000001", "fp");
        IdempotencyRegistry.Claim dup = registry.claim("pay", "key-0000001", "fp");
        PayPlayException ex = assertThrows(PayPlayException.class, () -> dup.awaitResourceId(20));
        assertEquals(503, ex.httpStatus());
        assertEquals("request_in_progress", ex.code());
        assertEquals(1, registry.size(), "a timeout of a waiter does not touch the entry");
    }

    @Test
    @Timeout(10)
    void abandonReleasesWaitersWith409AndFreesTheKey() throws Exception {
        IdempotencyRegistry registry = new IdempotencyRegistry();
        registry.claim("pay", "key-0000001", "fp");
        int waiters = 4;
        ExecutorService pool = Executors.newFixedThreadPool(waiters);
        try {
            CountDownLatch waiting = new CountDownLatch(waiters);
            List<Future<PayPlayException>> results = new ArrayList<>();
            for (int i = 0; i < waiters; i++) {
                IdempotencyRegistry.Claim dup = registry.claim("pay", "key-0000001", "fp");
                results.add(pool.submit(() -> {
                    waiting.countDown();
                    return assertThrows(PayPlayException.class, () -> dup.awaitResourceId(8_000));
                }));
            }
            assertTrue(waiting.await(5, TimeUnit.SECONDS));
            registry.abandon("pay", "key-0000001");
            for (Future<PayPlayException> f : results) {
                PayPlayException ex = f.get(5, TimeUnit.SECONDS);
                assertEquals(409, ex.httpStatus());
                assertEquals("idempotency_abandoned", ex.code());
            }
            assertEquals(0, registry.size());
            assertTrue(registry.claim("pay", "key-0000001", "fp").fresh(), "the same key may be retried");
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void abandonAfterCompleteKeepsTheEntry() {
        IdempotencyRegistry registry = new IdempotencyRegistry();
        registry.claim("pay", "key-0000001", "fp");
        registry.complete("pay", "key-0000001", "PAY-000001");
        registry.abandon("pay", "key-0000001");
        assertEquals(1, registry.size());
        assertEquals("PAY-000001", registry.claim("pay", "key-0000001", "fp").awaitResourceId(0));
    }

    @Test
    void completeAndAbandonOfUnknownKeysAreNoOps() {
        IdempotencyRegistry registry = new IdempotencyRegistry();
        registry.complete("pay", "never-claimed", "PAY-000001");
        registry.abandon("pay", "never-claimed");
        assertEquals(0, registry.size());
    }

    @Test
    void secondCompleteDoesNotOverwriteTheFirstResourceId() {
        IdempotencyRegistry registry = new IdempotencyRegistry();
        registry.claim("pay", "key-0000001", "fp");
        registry.complete("pay", "key-0000001", "PAY-000001");
        registry.complete("pay", "key-0000001", "PAY-000002");
        assertEquals("PAY-000001", registry.claim("pay", "key-0000001", "fp").awaitResourceId(0));
    }

    @Test
    void clearEmptiesTheRegistryAndReleasesPendingWaiters() {
        IdempotencyRegistry registry = new IdempotencyRegistry();
        registry.claim("pay", "key-0000001", "fp");
        IdempotencyRegistry.Claim dup = registry.claim("pay", "key-0000001", "fp");
        registry.clear();
        assertEquals(0, registry.size());
        PayPlayException ex = assertThrows(PayPlayException.class, () -> dup.awaitResourceId(1_000));
        assertEquals("idempotency_abandoned", ex.code());
        assertTrue(registry.claim("pay", "key-0000001", "fp").fresh());
    }

    @Test
    @Timeout(30)
    void thirtyTwoThreadClaimRaceGivesExactlyOneFreshClaim() throws Exception {
        IdempotencyRegistry registry = new IdempotencyRegistry();
        int threads = 32;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            CountDownLatch ready = new CountDownLatch(threads);
            CountDownLatch go = new CountDownLatch(1);
            AtomicInteger fresh = new AtomicInteger();
            AtomicInteger matching = new AtomicInteger();
            List<Future<String>> results = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                results.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    IdempotencyRegistry.Claim claim = registry.claim("pay", "race-key-001", "fp");
                    if (claim.fresh()) {
                        fresh.incrementAndGet();
                        registry.complete("pay", "race-key-001", "PAY-000042");
                    }
                    if (claim.fingerprintMatches()) {
                        matching.incrementAndGet();
                    }
                    return claim.awaitResourceId(10_000);
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            go.countDown();
            for (Future<String> f : results) {
                assertEquals("PAY-000042", f.get(15, TimeUnit.SECONDS));
            }
            assertEquals(1, fresh.get());
            assertEquals(threads, matching.get());
            assertEquals(1, registry.size());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void claimFutureIsCompletedByTheCreatorEvenWhenItFailsInAFinally() {
        // The documented creator discipline: complete or abandon in a finally, never leave waiters hanging.
        IdempotencyRegistry registry = new IdempotencyRegistry();
        IdempotencyRegistry.Claim mine = registry.claim("pay", "key-0000001", "fp");
        IdempotencyRegistry.Claim dup = registry.claim("pay", "key-0000001", "fp");
        assertTrue(mine.fresh());
        CompletableFuture<Void> creator = CompletableFuture.runAsync(() -> {
            boolean created = false;
            try {
                throw new IllegalStateException("creation failed");
            } finally {
                if (created) {
                    registry.complete("pay", "key-0000001", "PAY-000001");
                } else {
                    registry.abandon("pay", "key-0000001");
                }
            }
        });
        assertThrows(java.util.concurrent.CompletionException.class, creator::join);
        PayPlayException ex = assertThrows(PayPlayException.class, () -> dup.awaitResourceId(2_000));
        assertEquals("idempotency_abandoned", ex.code());
    }
}
`````

## `src/test/java/com/senior/payplay/lab/ArgsTest.java`

`````java
package com.senior.payplay.lab;

import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests of the strict argument parser. GENERATED / NOT EXECUTED. */
class ArgsTest {

    private static final Set<String> VALUES = Set.of("base", "requests", "mode", "big", "id");
    private static final Set<String> FLAGS = Set.of("bad-signature");
    private static final Pattern ID = Pattern.compile("^PAY-[0-9]{6}$");

    private static Args parse(String... argv) {
        return Args.parse(argv, VALUES, FLAGS);
    }

    @Test
    void defaultsApplyWhenAbsent() {
        Args args = parse();
        assertEquals(200, args.integer("requests", 200, 1, 1000));
        assertEquals("x", args.string("base", "x"));
        assertNull(args.string("base", null));
        assertEquals("same-key", args.choice("mode", "same-key", "same-key", "different-keys"));
        assertEquals(5L, args.longValue("big", 5L, 1L, 10L));
        assertEquals("PAY-000001", args.matching("id", "PAY-000001", ID, "a payment id"));
        assertFalse(args.flag("bad-signature"));
        assertFalse(args.has("base"));
    }

    @Test
    void valuesAndFlagsAreParsed() {
        Args args = parse("--base", "http://127.0.0.1:20501", "--requests", "50", "--bad-signature", "--mode",
                "different-keys", "--id", "PAY-000007", "--big", "9000000000");
        assertEquals("http://127.0.0.1:20501", args.required("base"));
        assertEquals(50, args.integer("requests", 200, 1, 1000));
        assertTrue(args.flag("bad-signature"));
        assertEquals("different-keys", args.requiredChoice("mode", "same-key", "different-keys"));
        assertEquals("PAY-000007", args.matching("id", null, ID, "a payment id"));
        assertEquals(9_000_000_000L, args.longValue("big", 0, 0, 10_000_000_000L));
    }

    @Test
    void outOfRangeNonNumericAndMisshapenValuesAreUsageErrors() {
        assertThrows(Args.UsageException.class, () -> parse("--requests", "0").integer("requests", 200, 1, 1000));
        assertThrows(Args.UsageException.class, () -> parse("--requests", "1001").integer("requests", 200, 1, 1000));
        assertThrows(Args.UsageException.class, () -> parse("--requests", "ten").integer("requests", 200, 1, 1000));
        assertThrows(Args.UsageException.class, () -> parse("--id", "PAY-12").matching("id", null, ID, "a payment id"));
        assertThrows(Args.UsageException.class, () -> parse("--mode", "bogus").choice("mode", null, "same-key"));
        assertThrows(Args.UsageException.class, () -> parse().required("base"));
        assertEquals(1000, parse("--requests", "1000").integer("requests", 200, 1, 1000));
        assertEquals(1, parse("--requests", "1").integer("requests", 200, 1, 1000));
    }

    @Test
    void unknownOptionIsAUsageErrorAndDoesNotEchoTheValue() {
        Args.UsageException unknown = assertThrows(Args.UsageException.class, () -> parse("--nope", "1"));
        assertTrue(unknown.getMessage().contains("--nope"));
        Args.UsageException equalsForm = assertThrows(Args.UsageException.class, () -> parse("--base=SECRETVALUE"));
        assertFalse(equalsForm.getMessage().contains("SECRETVALUE"), equalsForm.getMessage());
        Args.UsageException badValue = assertThrows(Args.UsageException.class,
                () -> parse("--id", "SECRETVALUE").matching("id", null, ID, "a payment id"));
        assertFalse(badValue.getMessage().contains("SECRETVALUE"), badValue.getMessage());
        assertThrows(Args.UsageException.class, () -> parse("stray"));
        assertThrows(Args.UsageException.class, () -> parse("--"));
    }

    @Test
    void missingValueAndDuplicateOptionsAreUsageErrors() {
        assertThrows(Args.UsageException.class, () -> parse("--base"));
        assertThrows(Args.UsageException.class, () -> parse("--base", "--bad-signature"));
        assertThrows(Args.UsageException.class, () -> parse("--base", "a", "--base", "b"));
        assertThrows(Args.UsageException.class, () -> parse("--bad-signature", "--bad-signature"));
    }
}
`````

## `src/test/java/com/senior/payplay/lab/ChangeCostCommandTest.java`

`````java
package com.senior.payplay.lab;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of the {@code changecost} scan on a temporary directory tree built by the test, so every count is exact and
 * known in advance. GENERATED / NOT EXECUTED.
 */
class ChangeCostCommandTest {

    private static void write(Path root, String relative, String content) throws IOException {
        Path file = root.resolve("src/main/java/com/senior/payplay").resolve(relative);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }

    /**
     * Builds the tree:
     * <pre>
     * core/A.java            6 lines; branches: "if (" 2 + "else if" 1 + "switch (" 1 + "case " 1 + "?" 1 = 6; mentions: CardCo, upinet = 2
     * core/sub/B.java        2 lines; vendor import 1; mentions: CardCoClient = 1
     * core/notes.txt         ignored (not a .java file)
     * legacy/L.java          2 lines; branches 2; mentions: Walletly, ZenPay, UpiNet, CardCo = 4
     * provider/P.java        1 line
     * provider/vendor/V.java 3 lines; branches ("?") 1; vendor imports 1; mentions: zenpay = 1
     * </pre>
     */
    private static void buildTree(Path root) throws IOException {
        write(root, "core/A.java", String.join("\n",
                "package com.senior.payplay.core;",
                "if (x) {",
                "} else if (y) {",
                "switch (z) { case 1: break; }",
                "int q = a ? b : c;",
                "// CardCo and upinet") + "\n");
        write(root, "core/sub/B.java", "import com.senior.payplay.provider.vendor.CardCoClient;\nclass B {}\n");
        write(root, "core/notes.txt", "if (a) { case ? } cardco upinet\n");
        write(root, "legacy/L.java", "if (a) { if (b) { } }\nWalletlyApi w; ZenPayClient z; UpiNetGateway u; CardCoClient c;");
        write(root, "provider/P.java", "class P {}\n");
        write(root, "provider/vendor/V.java", "// zenpay\n   import com.senior.payplay.provider.vendor.X;\nclass V { int x = a ? 1 : 2; }\n");
    }

    @Test
    void countsFilesLinesBranchesMentionsAndVendorImportsExactly(@TempDir Path root) throws IOException {
        buildTree(root);
        LabTestSupport.Result r = LabTestSupport.run("changecost", "--root", root.toString());
        assertEquals(0, r.status(), r.stderr());

        assertEquals("2", r.get("core_files"));
        assertEquals("8", r.get("core_lines"));
        assertEquals("6", r.get("core_branches"));
        assertEquals("3", r.get("core_provider_mentions"));
        assertEquals("1", r.get("core_vendor_imports"));

        assertEquals("1", r.get("legacy_files"));
        assertEquals("2", r.get("legacy_lines"));
        assertEquals("2", r.get("legacy_branches"));
        assertEquals("4", r.get("legacy_provider_mentions"));
        assertEquals("0", r.get("legacy_vendor_imports"));

        assertEquals("2", r.get("provider_files"));
        assertEquals("4", r.get("provider_lines"));
        assertEquals("1", r.get("provider_branches"));
        assertEquals("1", r.get("provider_provider_mentions"));
        assertEquals("1", r.get("provider_vendor_imports"));

        assertEquals("result=done", r.lastLine());
    }

    @Test
    void missingPackageDirectoriesCountAsZeroAndAMissingSourceRootIsAUsageError(@TempDir Path root) throws IOException {
        write(root, "core/Only.java", "class Only { boolean b = true ? false : true; }\n");
        LabTestSupport.Result r = LabTestSupport.run("changecost", "--root", root.toString());
        assertEquals(0, r.status(), r.stderr());
        assertEquals("1", r.get("core_files"));
        assertEquals("1", r.get("core_branches"));
        assertEquals("0", r.get("legacy_files"));
        assertEquals("0", r.get("legacy_lines"));
        assertEquals("0", r.get("provider_files"));
        assertEquals("0", r.get("provider_lines"));

        Path empty = root.resolve("elsewhere");
        Files.createDirectories(empty);
        LabTestSupport.Result bad = LabTestSupport.run("changecost", "--root", empty.toString());
        assertEquals(2, bad.status());
        assertEquals("", bad.stdout());
        assertTrue(bad.stderr().contains("src/main/java/com/senior/payplay"), bad.stderr());
    }

    @Test
    void theCountingHelpersFollowTheDocumentedRules() {
        assertEquals(0, ChangeCostCommand.countLines(""));
        assertEquals(2, ChangeCostCommand.countLines("a\nb"));
        assertEquals(2, ChangeCostCommand.countLines("a\nb\n"));
        // else if (x) counts twice: once as "else if", once as "if ("
        assertEquals(2, ChangeCostCommand.countBranches("} else if (x) {"));
        // substring based, comments and strings included
        assertEquals(1, ChangeCostCommand.countBranches("String s = \"uppercase \";"));
        assertEquals(3, ChangeCostCommand.countProviderMentions("CARDCO cardco CardCo"));
        assertEquals(1, ChangeCostCommand.countVendorImports("\t import com.senior.payplay.provider.vendor.A;"));
        assertEquals(0, ChangeCostCommand.countVendorImports("import com.senior.payplay.provider.routing.A;"));
        assertEquals(2, ChangeCostCommand.occurrences("aaaa", "aa"), "occurrences do not overlap");
    }
}
`````

## `src/test/java/com/senior/payplay/lab/CliDispatchTest.java`

`````java
package com.senior.payplay.lab;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of command dispatch, exit statuses and the loopback-only safety rule. No test opens a network connection:
 * every refused or invalid command line is rejected while the options are parsed. GENERATED / NOT EXECUTED.
 */
class CliDispatchTest {

    @Test
    void noArgumentsIsAUsageErrorWithUsageOnStderr() {
        LabTestSupport.Result result = LabTestSupport.run();
        assertEquals(2, result.status());
        assertTrue(result.stderr().contains("usage:"), result.stderr());
        assertEquals("", result.stdout(), "stdout must stay clean on a usage error");
    }

    @Test
    void unknownCommandIsAUsageErrorWithUsageOnStderr() {
        LabTestSupport.Result result = LabTestSupport.run("frobnicate");
        assertEquals(2, result.status());
        assertTrue(result.stderr().contains("unknown command"), result.stderr());
        assertTrue(result.stderr().contains("usage:"), result.stderr());
        assertEquals("", result.stdout());
    }

    @Test
    void helpPrintsUsageWithTheFourCommandsAndReturnsZero() {
        LabTestSupport.Result result = LabTestSupport.run("--help");
        assertEquals(0, result.status());
        for (String command : new String[] {"duplicates", "webhook", "timeline", "changecost"}) {
            assertTrue(result.stdout().contains(command), command);
        }
        // the usage text itself mentions "result=done" (it documents the output), so compare whole lines
        assertFalse(result.lines().contains("result=done"), "help runs no command and prints no result line");
    }

    @Test
    void outOfRangeAndMissingOptionsExitWithTwo() {
        String base = "http://127.0.0.1:9";
        assertEquals(2, LabTestSupport.run("duplicates", "--base", base, "--count", "0", "--mode", "same-key").status());
        assertEquals(2, LabTestSupport.run("duplicates", "--base", base, "--count", "201", "--mode", "same-key").status());
        assertEquals(2, LabTestSupport.run("duplicates", "--base", base, "--count", "5", "--mode", "same-key",
                "--concurrency", "65").status());
        assertEquals(2, LabTestSupport.run("duplicates", "--base", base, "--count", "5", "--mode", "sometimes").status());
        assertEquals(2, LabTestSupport.run("duplicates", "--base", base, "--mode", "same-key").status(), "--count missing");
        assertEquals(2, LabTestSupport.run("duplicates", "--base", base, "--count", "5", "--bogus", "1").status());
        assertEquals(2, LabTestSupport.run("timeline", "--base", base).status(), "--payment-id missing");
        assertEquals(2, LabTestSupport.run("timeline", "--base", base, "--payment-id", "PAY-000001", "--interval-ms",
                "0").status());
        assertEquals(2, LabTestSupport.run("changecost").status(), "--root missing");
    }

    @Test
    void nonLoopbackBaseIsRefusedByEveryNetworkCommand() {
        String[][] commands = {
                {"duplicates", "--base", "http://example.com:80", "--count", "1", "--mode", "same-key"},
                {"timeline", "--base", "http://10.0.0.5:20501", "--payment-id", "PAY-000001"},
                {"webhook", "--base", "http://192.168.1.10:20501", "--merchant-ref", "PAY-000001", "--event",
                        "payment.failed", "--event-id", "evt-disp-1", "--bad-signature"},
        };
        for (String[] command : commands) {
            LabTestSupport.Result result = LabTestSupport.run(command);
            assertEquals(2, result.status(), command[0] + ": " + result.stderr());
            assertTrue(result.stderr().contains("127.0.0.1 or localhost"), result.stderr());
            assertEquals("", result.stdout());
        }
    }

    @Test
    void loopbackParsingAcceptsOnlyTheTwoHostsAndRejectsTricks() {
        assertEquals("http://127.0.0.1:20501", Loopback.base("--base", "http://127.0.0.1:20501").url());
        assertEquals("https://localhost:20503", Loopback.base("--base", "https://localhost:20503/").url());
        assertEquals("http://localhost:80", Loopback.base("--base", "http://LOCALHOST").url());

        // the host is the parsed URI host, never a substring
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "http://127.0.0.1@example.com"));
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "http://127.0.0.1.example.com:80"));
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "http://localhost.example.com"));
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "ftp://127.0.0.1"));
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "http://127.0.0.1:20501/api"));
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "http://[::1]:20501"));
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "http://0.0.0.0:20501"));
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "not a url"));
    }
}
`````

## `src/test/java/com/senior/payplay/lab/CliGatewayTest.java`

`````java
package com.senior.payplay.lab;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Cli commands against a tiny JDK HttpServer on 127.0.0.1 that plays the gateway with scripted answers.
 * GENERATED / NOT EXECUTED.
 */
class CliGatewayTest {

    /** Random per JVM: tests never contain a literal secret. */
    private static final String SECRET;

    static {
        SECRET = "test-" + UUID.randomUUID();
    }

    private static final String HEX64 = "^[0-9a-f]{64}$";

    // ------------------------------------------------------------------------------------------------ duplicates

    @Test
    @Timeout(60)
    void duplicatesSameKeyIsClassifiedAndSendsOneKey() throws Exception {
        Set<String> keys = ConcurrentHashMap.newKeySet();
        try (StubGateway gateway = new StubGateway(seen -> keys.add(seen.idempotencyKey())
                ? new StubGateway.Answer(201, "{\"paymentId\":\"PAY-000001\",\"status\":\"SUCCEEDED\"}")
                : new StubGateway.Answer(200, "{\"paymentId\":\"PAY-000001\",\"status\":\"SUCCEEDED\"}"))) {
            LabTestSupport.Result r = LabTestSupport.run("duplicates", "--base", gateway.base(), "--order", "O1",
                    "--count", "20", "--mode", "same-key");
            assertEquals(0, r.status(), r.stderr());
            assertEquals("20", r.get("requests"));
            assertEquals("1", r.get("created_201"));
            assertEquals("19", r.get("replay_200"));
            assertEquals("0", r.get("accepted_202"));
            assertEquals("0", r.get("conflict_409"));
            assertEquals("0", r.get("unprocessable_422"));
            assertEquals("0", r.get("other"));
            assertEquals("1", r.get("distinct_payment_ids"));
            assertNotNull(r.get("elapsed_ms"));
            assertEquals("result=done", r.lastLine());
            assertEquals(20, gateway.seen().size());
            assertEquals(1, keys.size(), "same-key mode must send one Idempotency-Key");
            StubGateway.Seen first = gateway.seen().get(0);
            assertEquals("POST", first.method());
            assertEquals("/api/v1/payments", first.path());
            assertTrue(first.bodyText().contains("\"orderId\":\"O1\""), first.bodyText());
            assertTrue(first.bodyText().contains("\"amount\":99900"), first.bodyText());
            assertTrue(first.bodyText().contains("\"currency\":\"INR\""), first.bodyText());
            assertTrue(first.bodyText().contains("\"instrument\":\"tok_card_ok_001\""), first.bodyText());
        }
    }

    @Test
    @Timeout(60)
    void duplicatesDifferentKeysSendDistinctKeysAndCountConflicts() throws Exception {
        AtomicInteger firstWins = new AtomicInteger();
        try (StubGateway gateway = new StubGateway(seen -> firstWins.getAndIncrement() == 0
                ? new StubGateway.Answer(202, "{\"paymentId\":\"PAY-000001\",\"status\":\"PENDING\"}")
                : new StubGateway.Answer(409, "{\"status\":409,\"error\":\"payment_in_progress\",\"message\":\"x\"}"))) {
            LabTestSupport.Result r = LabTestSupport.run("duplicates", "--base", gateway.base(), "--order", "O2",
                    "--count", "10", "--mode", "different-keys", "--concurrency", "4");
            assertEquals(0, r.status(), r.stderr());
            assertEquals("10", r.get("requests"));
            assertEquals("1", r.get("accepted_202"));
            assertEquals("9", r.get("conflict_409"));
            assertEquals("0", r.get("created_201"));
            assertEquals("1", r.get("distinct_payment_ids"));
            Set<String> keys = new HashSet<>();
            for (StubGateway.Seen s : gateway.seen()) {
                keys.add(s.idempotencyKey());
                assertTrue(s.idempotencyKey().matches("^[A-Za-z0-9._-]{8,64}$"), s.idempotencyKey());
                assertTrue(s.bodyText().contains("\"amount\":250000"), "O2 defaults to its fixture total");
            }
            assertEquals(10, keys.size());
        }
    }

    @Test
    @Timeout(60)
    void duplicatesClassifiesEverySpecifiedStatusAndCountsDistinctIdsOnlyFrom2xx() throws Exception {
        int[] statuses = {201, 202, 200, 409, 422, 500};
        AtomicInteger arrival = new AtomicInteger();
        try (StubGateway gateway = new StubGateway(seen -> {
            int n = arrival.getAndIncrement();
            int status = statuses[n % statuses.length];
            // 2xx answers carry a unique id each; the error answers carry an id that must NOT be counted
            String id = status < 300 ? "PAY-" + String.format("%06d", n + 1) : "PAY-999999";
            return new StubGateway.Answer(status, "{\"paymentId\":\"" + id + "\"}");
        })) {
            LabTestSupport.Result r = LabTestSupport.run("duplicates", "--base", gateway.base(), "--count", "12",
                    "--mode", "different-keys", "--method", "UPI");
            assertEquals(0, r.status(), r.stderr());
            assertEquals("2", r.get("created_201"));
            assertEquals("2", r.get("accepted_202"));
            assertEquals("2", r.get("replay_200"));
            assertEquals("2", r.get("conflict_409"));
            assertEquals("2", r.get("unprocessable_422"));
            assertEquals("2", r.get("other"));
            assertEquals("6", r.get("distinct_payment_ids"));
            assertTrue(gateway.seen().get(0).bodyText().contains("\"instrument\":\"ok001@payplay\""),
                    "the UPI default instrument is used");
        }
    }

    @Test
    @Timeout(60)
    void duplicatesAgainstAClosedPortIsExitThreeWithCleanStdout() throws Exception {
        int closedPort;
        try (ServerSocket socket = new ServerSocket(0, 1, java.net.InetAddress.getByAddress(new byte[] {127, 0, 0, 1}))) {
            closedPort = socket.getLocalPort();
        }
        LabTestSupport.Result r = LabTestSupport.run("duplicates", "--base", "http://127.0.0.1:" + closedPort,
                "--count", "3", "--mode", "same-key");
        assertEquals(3, r.status(), r.stderr());
        assertEquals("", r.stdout(), "no partial result is printed when no request could be made");
        assertTrue(r.stderr().contains("error:"), r.stderr());
    }

    // ------------------------------------------------------------------------------------------------- timeline

    @Test
    @Timeout(60)
    void timelinePollsUntilTheStatusIsFinal() throws Exception {
        AtomicInteger polls = new AtomicInteger();
        try (StubGateway gateway = new StubGateway(seen -> polls.incrementAndGet() < 3
                ? new StubGateway.Answer(200, "{\"paymentId\":\"PAY-000001\",\"status\":\"PENDING\"}")
                : new StubGateway.Answer(200, "{\"paymentId\":\"PAY-000001\",\"status\":\"SUCCEEDED\"}"))) {
            LabTestSupport.Result r = LabTestSupport.run("timeline", "--base", gateway.base(), "--payment-id",
                    "PAY-000001", "--interval-ms", "10", "--timeout-ms", "5000");
            assertEquals(0, r.status(), r.stderr());
            assertEquals("PENDING", r.get("first_status"));
            assertEquals("SUCCEEDED", r.get("final_status"));
            assertEquals("3", r.get("polls"));
            assertNotNull(r.get("elapsed_ms"));
            assertEquals("result=done", r.lastLine());
            assertEquals("GET", gateway.seen().get(0).method());
            assertEquals("/api/v1/payments/PAY-000001", gateway.seen().get(0).path());
        }
    }

    @Test
    @Timeout(60)
    void timelineStopsAtOnceOnUnknownAndOnAnErrorStatus() throws Exception {
        try (StubGateway unknown = new StubGateway(seen ->
                new StubGateway.Answer(200, "{\"paymentId\":\"PAY-000002\",\"status\":\"UNKNOWN\"}"))) {
            LabTestSupport.Result r = LabTestSupport.run("timeline", "--base", unknown.base(), "--payment-id", "PAY-000002");
            assertEquals(0, r.status(), r.stderr());
            assertEquals("UNKNOWN", r.get("first_status"));
            assertEquals("UNKNOWN", r.get("final_status"));
            assertEquals("1", r.get("polls"));
        }
        try (StubGateway missing = new StubGateway(seen ->
                new StubGateway.Answer(404, "{\"status\":404,\"error\":\"payment_not_found\",\"message\":\"x\"}"))) {
            LabTestSupport.Result r = LabTestSupport.run("timeline", "--base", missing.base(), "--payment-id", "PAY-000009");
            assertEquals(0, r.status(), r.stderr());
            assertEquals("http_404", r.get("first_status"));
            assertEquals("http_404", r.get("final_status"));
            assertEquals("1", r.get("polls"));
        }
    }

    @Test
    @Timeout(60)
    void timelineGivesUpAtTheTimeoutWhileStillPending() throws Exception {
        try (StubGateway gateway = new StubGateway(seen ->
                new StubGateway.Answer(200, "{\"paymentId\":\"PAY-000001\",\"status\":\"PENDING\"}"))) {
            LabTestSupport.Result r = LabTestSupport.run("timeline", "--base", gateway.base(), "--payment-id",
                    "PAY-000001", "--timeout-ms", "800", "--interval-ms", "20");
            assertEquals(0, r.status(), r.stderr());
            assertEquals("PENDING", r.get("final_status"));
            // a cold HttpClient may need a while for its first request, so the limit is generous: the loop only
            // ends when the deadline has passed, hence the elapsed time cannot be much below the limit
            assertTrue(Integer.parseInt(r.get("polls")) >= 2, r.stdout());
            assertTrue(Long.parseLong(r.get("elapsed_ms")) >= 700, r.stdout());
        }
    }

    // ------------------------------------------------------------------------------------------------- webhook

    @Test
    @Timeout(60)
    void webhookIsSignedWithTheFirstLineOfTheSecretFile(@TempDir Path dir) throws Exception {
        Path secretFile = dir.resolve("webhook-secret");
        // first line (trimmed) is the key; a second line must be ignored
        Files.writeString(secretFile, "  " + SECRET + "  \r\nsecond-line-is-ignored\n", StandardCharsets.UTF_8);
        try (StubGateway gateway = new StubGateway(seen -> new StubGateway.Answer(200,
                "{\"result\":\"applied\",\"paymentId\":\"PAY-000001\",\"paymentStatus\":\"SUCCEEDED\",\"reason\":null}"))) {
            LabTestSupport.Result r = LabTestSupport.run("webhook", "--base", gateway.base(), "--provider", "upinet",
                    "--merchant-ref", "PAY-000001", "--event", "payment.succeeded", "--event-id", "evt-cli-1",
                    "--secret-file", secretFile.toString());
            assertEquals(0, r.status(), r.stderr());
            assertEquals("200", r.get("http_status"));
            assertEquals("applied", r.get("result"), "the first result= line is the webhook outcome");
            assertEquals("none", r.get("reason"));
            assertTrue(r.get("body").startsWith("{\"result\":\"applied\""), r.get("body"));
            assertEquals("result=done", r.lastLine());
            assertFalse(r.stdout().contains(SECRET), "the secret must never be printed");
            assertFalse(r.stderr().contains(SECRET));

            StubGateway.Seen seen = gateway.seen().get(0);
            assertEquals("POST", seen.method());
            assertEquals("/webhooks/upinet", seen.path());
            assertEquals("{\"eventId\":\"evt-cli-1\",\"merchantRef\":\"PAY-000001\",\"event\":\"payment.succeeded\"}",
                    seen.bodyText());
            assertNotNull(seen.signature(), "X-Provider-Signature header must be present");
            assertTrue(seen.signature().matches(HEX64), seen.signature());
            assertEquals(hmacHex(SECRET, seen.body()), seen.signature(), "HMAC-SHA256 over the exact body bytes");
        }
    }

    @Test
    @Timeout(60)
    void webhookBadSignatureSendsADifferentWellFormedSignatureAndReportsTheRejection(@TempDir Path dir) throws Exception {
        Path secretFile = dir.resolve("webhook-secret");
        Files.writeString(secretFile, SECRET + "\n", StandardCharsets.UTF_8);
        try (StubGateway gateway = new StubGateway(seen -> seen.signature() != null
                ? new StubGateway.Answer(401,
                "{\"status\":401,\"error\":\"webhook_signature_invalid\",\"message\":\"webhook signature is missing or does not verify\"}")
                : new StubGateway.Answer(400, "{\"status\":400,\"error\":\"x\",\"message\":\"y\"}"))) {
            String[] common = {"webhook", "--base", gateway.base(), "--merchant-ref", "PAY-000001", "--event",
                    "payment.declined", "--event-id", "evt-cli-2"};
            String[] bad = concat(common, "--bad-signature");
            String[] good = concat(common, "--secret-file", secretFile.toString());

            LabTestSupport.Result rejected = LabTestSupport.run(bad);
            assertEquals(0, rejected.status(), "a 401 from the gateway is a result, not a tool failure: " + rejected.stderr());
            assertEquals("401", rejected.get("http_status"));
            assertEquals("webhook_signature_invalid", rejected.get("result"));
            assertEquals("none", rejected.get("reason"));
            assertFalse(rejected.get("body").contains(" "), "the body value is a single line without spaces");
            assertTrue(rejected.get("body").contains("does_not_verify"), rejected.get("body"));

            LabTestSupport.run(good);
            assertEquals(2, gateway.seen().size());
            String badSignature = gateway.seen().get(0).signature();
            String goodSignature = gateway.seen().get(1).signature();
            assertTrue(badSignature.matches(HEX64), "the wrong signature is still 64 hex characters");
            assertNotEquals(goodSignature, badSignature);
            assertNotEquals(hmacHex(SECRET, gateway.seen().get(0).body()), badSignature);
            assertEquals(hmacHex(SECRET, gateway.seen().get(1).body()), goodSignature);
        }
    }

    @Test
    void webhookUsageErrorsExitTwoAndNeverEchoTheSecret(@TempDir Path dir) throws IOException {
        Path secretFile = dir.resolve("webhook-secret");
        Files.writeString(secretFile, SECRET + "\n", StandardCharsets.UTF_8);
        Path emptyFile = dir.resolve("empty");
        Files.writeString(emptyFile, "\n\n", StandardCharsets.UTF_8);
        String[] base = {"webhook", "--base", "http://127.0.0.1:9", "--merchant-ref", "PAY-000001", "--event",
                "payment.succeeded", "--event-id", "evt-cli-3"};

        assertEquals(2, LabTestSupport.run(base).status(), "neither --secret-file nor --bad-signature");
        LabTestSupport.Result both = LabTestSupport.run(concat(base, "--bad-signature", "--secret-file", secretFile.toString()));
        assertEquals(2, both.status(), both.stderr());
        assertFalse(both.stderr().contains(SECRET));
        assertEquals(2, LabTestSupport.run(concat(base, "--secret-file", emptyFile.toString())).status(), "blank first line");
        assertEquals(2, LabTestSupport.run(concat(base, "--secret-file", dir.resolve("missing").toString())).status());
        assertEquals(2, LabTestSupport.run("webhook", "--base", "http://127.0.0.1:9", "--merchant-ref", "PAY-000001",
                "--event", "payment.exploded", "--event-id", "evt-cli-3", "--bad-signature").status(), "unknown event");
        assertEquals(2, LabTestSupport.run("webhook", "--base", "http://127.0.0.1:9", "--merchant-ref", "PAY-000001",
                "--event", "payment.failed", "--bad-signature").status(), "--event-id is required");
        // the secret typed as an option value in the unsupported --key=value form must not be echoed
        LabTestSupport.Result typo = LabTestSupport.run("webhook", "--secret=" + SECRET);
        assertEquals(2, typo.status());
        assertFalse(typo.stderr().contains(SECRET), "a rejected option value is never echoed");
        assertEquals("", typo.stdout());
    }

    @Test
    void webhookToANonLoopbackHostIsRefusedBeforeAnySocketIsOpened() {
        LabTestSupport.Result r = LabTestSupport.run("webhook", "--base", "http://example.com:80", "--merchant-ref",
                "PAY-000001", "--event", "payment.succeeded", "--event-id", "evt-cli-4", "--bad-signature");
        assertEquals(2, r.status(), r.stderr());
        assertTrue(r.stderr().contains("127.0.0.1 or localhost"), r.stderr());
        assertEquals("", r.stdout());
    }

    // ---------------------------------------------------------------------------------------------------- helpers

    private static String hmacHex(String secret, byte[] body) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(body));
    }

    private static String[] concat(String[] head, String... tail) {
        String[] all = new String[head.length + tail.length];
        System.arraycopy(head, 0, all, 0, head.length);
        System.arraycopy(tail, 0, all, head.length, tail.length);
        return all;
    }
}
`````

## `src/test/java/com/senior/payplay/lab/JsonTest.java`

`````java
package com.senior.payplay.lab;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Tests of the hand-written JSON scanner and quoting. GENERATED / NOT EXECUTED. */
class JsonTest {

    @Test
    void readsOnlyTopLevelPropertiesAndIgnoresNestedAndArrayContent() {
        String json = "{ \"nested\": {\"paymentId\":\"PAY-999999\",\"n\":5}, \"list\":[{\"paymentId\":\"PAY-888888\"}],"
                + " \"paymentId\" : \"PAY-000001\", \"amount\":99900, \"neg\":-7, \"frac\":1.5, \"flag\":true }";
        assertEquals("PAY-000001", Json.stringValue(json, "paymentId"));
        assertEquals(99900L, Json.integerValue(json, "amount"));
        assertEquals(-7L, Json.integerValue(json, "neg"));
        assertNull(Json.integerValue(json, "n"), "n exists only inside the nested object");
        assertNull(Json.integerValue(json, "frac"), "a fraction is not an integer");
        assertNull(Json.stringValue(json, "flag"), "a boolean is not a string");
        assertNull(Json.stringValue(json, "missing"));
        assertNull(Json.stringValue(null, "x"));
        assertNull(Json.stringValue("not json", "x"));
        assertNull(Json.stringValue("{\"a\":\"unterminated", "a"));
    }

    @Test
    void decodesEscapesAndNeverMistakesAStringValueForAKey() {
        String json = "{\"message\":\"say \\\"hi\\\"\\n\\u0041\",\"decoy\":\"status\",\"status\":\"OK\"}";
        assertEquals("say \"hi\"\nA", Json.stringValue(json, "message"));
        assertEquals("OK", Json.stringValue(json, "status"), "the string value \"status\" is not a key");
    }

    @Test
    void quoteEscapesQuotesBackslashesAndControlCharacters() {
        assertEquals("\"plain\"", Json.quote("plain"));
        assertEquals("\"a\\\"b\\\\c\"", Json.quote("a\"b\\c"));
        assertEquals("\"line1\\nline2\\t\"", Json.quote("line1\nline2\t"));
        assertEquals("\"\\u0001\"", Json.quote("\u0001"));
        assertEquals("null", Json.quote(null));
        // a quoted value can be read back unchanged
        String text = "x\"y\\z\n";
        assertEquals(text, Json.stringValue("{\"k\":" + Json.quote(text) + "}", "k"));
    }
}
`````

## `src/test/java/com/senior/payplay/lab/LabTestSupport.java`

`````java
package com.senior.payplay.lab;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Test helper: runs {@link Cli#run} with captured streams and parses the {@code key=value} output. Not a test class.
 * GENERATED / NOT EXECUTED.
 *
 * <p>The parsed map keeps the FIRST value of a key, like the shell helper {@code kv} of the scenarios: the webhook
 * command prints its own {@code result=...} line before the dispatcher's final {@code result=done}.
 */
final class LabTestSupport {

    private LabTestSupport() {
    }

    /** Exit status, raw stdout, raw stderr, the output lines and the parsed key=value lines (first value wins). */
    record Result(int status, String stdout, String stderr, List<String> lines, Map<String, String> values) {
        String get(String key) {
            return values.get(key);
        }

        String lastLine() {
            return lines.isEmpty() ? "" : lines.get(lines.size() - 1);
        }
    }

    static Result run(String... args) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int status;
        try (PrintStream outStream = new PrintStream(out, true, StandardCharsets.UTF_8);
             PrintStream errStream = new PrintStream(err, true, StandardCharsets.UTF_8)) {
            status = Cli.run(args, outStream, errStream);
        }
        String stdout = out.toString(StandardCharsets.UTF_8);
        String stderr = err.toString(StandardCharsets.UTF_8);
        List<String> lines = stdout.isEmpty() ? List.of() : Arrays.asList(stdout.split("\\R"));
        Map<String, String> values = new LinkedHashMap<>();
        for (String line : lines) {
            int eq = line.indexOf('=');
            if (eq > 0) {
                values.putIfAbsent(line.substring(0, eq), line.substring(eq + 1));
            }
        }
        return new Result(status, stdout, stderr, lines, values);
    }
}
`````

## `src/test/java/com/senior/payplay/lab/StubGateway.java`

`````java
package com.senior.payplay.lab;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Test helper: a tiny JDK {@link HttpServer} on 127.0.0.1 (port 0, chosen by the system) that plays the gateway for the
 * Cli tests. Every request is recorded and answered by a rule written by the test. Not a test class.
 * GENERATED / NOT EXECUTED.
 */
final class StubGateway implements AutoCloseable {

    /** One received request. */
    record Seen(String method, String path, String signature, String idempotencyKey, byte[] body) {
        String bodyText() {
            return new String(body, StandardCharsets.UTF_8);
        }
    }

    /** One scripted answer; the body must not be empty. */
    record Answer(int status, String body) {
    }

    /** The scripted behaviour; called from several server threads at once, so it must be thread safe. */
    interface Rule {
        Answer answer(Seen seen);
    }

    private final HttpServer server;
    private final ExecutorService pool = Executors.newFixedThreadPool(16);
    private final List<Seen> seen = new CopyOnWriteArrayList<>();
    private final Rule rule;

    StubGateway(Rule rule) throws IOException {
        this.rule = rule;
        this.server = HttpServer.create(new InetSocketAddress(InetAddress.getByAddress(new byte[] {127, 0, 0, 1}), 0), 64);
        this.server.createContext("/", this::handle);
        this.server.setExecutor(pool);
        this.server.start();
    }

    /** The origin of the stub, for example {@code http://127.0.0.1:51234}. */
    String base() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    /** A snapshot of the requests received so far, in arrival order. */
    List<Seen> seen() {
        return List.copyOf(seen);
    }

    private void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            byte[] body = exchange.getRequestBody().readAllBytes();
            Seen request = new Seen(exchange.getRequestMethod(), exchange.getRequestURI().getPath(),
                    exchange.getRequestHeaders().getFirst("X-Provider-Signature"),
                    exchange.getRequestHeaders().getFirst("Idempotency-Key"), body);
            seen.add(request);
            Answer answer = rule.answer(request);
            byte[] out = answer.body().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(answer.status(), out.length);
            exchange.getResponseBody().write(out);
        }
    }

    @Override
    public void close() {
        server.stop(0);
        pool.shutdownNow();
    }
}
`````

## `src/test/java/com/senior/payplay/legacy/LegacyParityTest.java`

`````java
package com.senior.payplay.legacy;

import com.senior.payplay.core.PayCommand;
import com.senior.payplay.core.PaymentFacade;
import com.senior.payplay.core.RefundCommand;
import com.senior.payplay.core.view.PayResult;
import com.senior.payplay.core.view.PaymentEventView;
import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.core.view.ProviderView;
import com.senior.payplay.core.view.ReconcileReport;
import com.senior.payplay.core.view.RefundResult;
import com.senior.payplay.core.view.WebhookResult;
import com.senior.payplay.domain.PayPlayException;
import com.senior.payplay.provider.vendor.VendorSimulators;
import com.senior.payplay.provider.vendor.VendorSnapshot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Parity between the coupled baseline and a minimal hand-written fake that encodes the EXPECTATIONS of the nine
 * happy-path cases (3 methods x ok, decline, invalid instrument), both driven only through {@link PaymentFacade}. The
 * expectations are written in this test, not taken from {@code PaymentService}, so the test also runs while the
 * refactored engine is being changed. A second test shows where the two engines must differ: idempotency.
 * GENERATED / NOT EXECUTED.
 */
class LegacyParityTest {

    /** One case of the table: the request and the expected outcome ("status:X" or "error:code"). */
    private record Case(String name, String method, String instrument, String expected) {
    }

    private static final List<Case> NINE = List.of(
            new Case("card ok", "CARD", "tok_card_ok_001", "status:SUCCEEDED"),
            new Case("card decline", "CARD", "tok_card_decline_001", "status:DECLINED"),
            new Case("card invalid", "CARD", "4111111111111111", "error:invalid_instrument"),
            new Case("upi ok", "UPI", "ok001@payplay", "status:SUCCEEDED"),
            new Case("upi fail", "UPI", "fail001@payplay", "status:DECLINED"),
            new Case("upi invalid", "UPI", "ok001@bank", "error:invalid_instrument"),
            new Case("wallet ok", "WALLET", "wal_ok_001", "status:SUCCEEDED"),
            new Case("wallet low", "WALLET", "wal_low_001", "status:DECLINED"),
            new Case("wallet invalid", "WALLET", "wal_ok_1", "error:invalid_instrument"));

    private VendorSimulators vendors;
    private LegacyPaymentProcessor legacy;

    @BeforeEach
    void setUp() {
        vendors = new VendorSimulators((provider, body) -> { });
        legacy = new LegacyPaymentProcessor(Clock.systemUTC(), vendors, 2000);
    }

    @AfterEach
    void tearDown() {
        legacy.close();
        vendors.close();
    }

    /** Runs one case through the interface only and reduces the answer to its status class. */
    private static String outcome(PaymentFacade facade, Case c, String key) {
        try {
            PayResult r = facade.pay(new PayCommand(key, "O1", 99900L, "INR", c.method(), c.instrument(), null, 0L));
            return "status:" + r.payment().status();
        } catch (PayPlayException e) {
            return "error:" + e.code();
        }
    }

    @Test
    @Timeout(60)
    void legacyAndTheExpectationFakeAgreeOnAllNineHappyPathCases() {
        PaymentFacade fake = new ExpectationFacade();
        int n = 0;
        for (Case c : NINE) {
            // a fresh order state per case is not needed: the baseline has no order guard (itself a defect)
            String key = "parity-key-" + (++n);
            String fromLegacy = outcome(legacy, c, key);
            String fromFake = outcome(fake, c, key);
            assertEquals(c.expected(), fromFake, "the fake encodes the expectation: " + c.name());
            assertEquals(c.expected(), fromLegacy, "legacy: " + c.name());
            assertEquals(fromFake, fromLegacy, c.name());
        }
        assertEquals(9, n);
        // only the three ok cases moved money: declines and invalid instruments never charge
        long charges = vendors.snapshots().stream().mapToLong(VendorSnapshot::charges).sum();
        assertEquals(3L, charges);
    }

    @Test
    @Timeout(60)
    void theEnginesMustDifferOnIdempotencyAndLegacyShowsIt() {
        PaymentFacade fake = new ExpectationFacade();
        PayCommand same = new PayCommand("parity-same-key", "O1", 99900L, "INR", "CARD", "tok_card_ok_001", null, 0L);

        PayResult fakeFirst = fake.pay(same);
        PayResult fakeSecond = fake.pay(same);
        assertTrue(fakeFirst.created());
        assertTrue(fakeSecond.replayed(), "expectation: a duplicate is a replay of the first payment");
        assertEquals(fakeFirst.payment().paymentId(), fakeSecond.payment().paymentId());

        PayResult legacyFirst = legacy.pay(same);
        PayResult legacySecond = legacy.pay(same);
        assertTrue(legacySecond.created());
        assertFalse(legacySecond.replayed(), "the baseline has no replay");
        assertNotEquals(legacyFirst.payment().paymentId(), legacySecond.payment().paymentId());
        assertEquals("SUCCEEDED", legacyFirst.payment().status(), "same status class, different payment count");
        assertEquals("SUCCEEDED", legacySecond.payment().status());
        VendorSnapshot cardco = vendors.snapshots().stream().filter(s -> s.name().equals("cardco")).findFirst().orElseThrow();
        assertEquals(2, cardco.charges());
    }

    /**
     * Minimal fake of the expectations: no vendors, no state machine; it answers from the table of the grammar of each
     * method and replays by idempotency key. Everything else is not part of the nine cases.
     */
    private static final class ExpectationFacade implements PaymentFacade {
        private final Map<String, PayResult> byKey = new ConcurrentHashMap<>();
        private final AtomicInteger seq = new AtomicInteger();

        @Override
        public PayResult pay(PayCommand c) {
            PayResult known = byKey.get(c.idempotencyKey());
            if (known != null) {
                return new PayResult(known.payment(), false, true);
            }
            String status = statusFor(c.method(), c.instrument());
            PaymentView view = new PaymentView(String.format("PAY-%06d", seq.incrementAndGet()), c.orderId(), c.amount(),
                    c.currency(), c.method(), "***", "fake", 0L, status, 0L, null, "1970-01-01T00:00:00Z",
                    "1970-01-01T00:00:00Z");
            PayResult result = new PayResult(view, true, false);
            byKey.put(c.idempotencyKey(), result);
            return result;
        }

        private static String statusFor(String method, String instrument) {
            boolean valid = switch (method) {
                case "CARD" -> instrument.matches("^tok_card_(ok|decline)_[0-9]{3}$");
                case "UPI" -> instrument.matches("^(ok|fail)[0-9]{3}@payplay$");
                default -> instrument.matches("^wal_(ok|low)_[0-9]{3}$");
            };
            if (!valid) {
                throw new PayPlayException(400, "invalid_instrument", "the instrument is not valid for this payment method");
            }
            boolean approved = instrument.contains("_ok_") || instrument.startsWith("ok");
            return approved ? "SUCCEEDED" : "DECLINED";
        }

        @Override
        public PaymentView get(String paymentId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<PaymentView> forOrder(String orderId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<PaymentEventView> events(String paymentId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public RefundResult refund(RefundCommand c) {
            throw new UnsupportedOperationException();
        }

        @Override
        public WebhookResult webhook(String provider, String signature, byte[] rawBody) {
            throw new UnsupportedOperationException();
        }

        @Override
        public ReconcileReport reconcile() {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<ProviderView> providers() {
            throw new UnsupportedOperationException();
        }

        @Override
        public void reset() {
            byKey.clear();
            seq.set(0);
        }
    }
}
`````

## `src/test/java/com/senior/payplay/legacy/LegacyPaymentProcessorTest.java`

`````java
package com.senior.payplay.legacy;

import com.senior.payplay.core.PayCommand;
import com.senior.payplay.core.RefundCommand;
import com.senior.payplay.core.view.PayResult;
import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.core.view.ProviderView;
import com.senior.payplay.core.view.ReconcileReport;
import com.senior.payplay.core.view.RefundResult;
import com.senior.payplay.domain.PayPlayException;
import com.senior.payplay.provider.vendor.VendorMode;
import com.senior.payplay.provider.vendor.VendorSimulators;
import com.senior.payplay.provider.vendor.VendorSnapshot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Clock;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Behaviour of the coupled baseline against a REAL {@link VendorSimulators} (with a no-op webhook emitter, as the
 * baseline has no webhook support). Each test that shows a deliberate defect says which one. GENERATED / NOT EXECUTED.
 */
class LegacyPaymentProcessorTest {

    private static final String CARD_OK = "tok_card_ok_001";

    private VendorSimulators vendors;
    private LegacyPaymentProcessor legacy;

    @BeforeEach
    void setUp() {
        vendors = new VendorSimulators((provider, body) -> { });
        legacy = new LegacyPaymentProcessor(Clock.systemUTC(), vendors, 2000);
    }

    @AfterEach
    void tearDown() {
        legacy.close();
        vendors.close();
    }

    private static PayCommand pay(String key, String order, long amount, String method, String instrument) {
        return new PayCommand(key, order, amount, "INR", method, instrument, null, 0L);
    }

    private PayResult payCard(String key) {
        return legacy.pay(pay(key, "O1", 99900, "CARD", CARD_OK));
    }

    private VendorSnapshot snapshot(String name) {
        for (VendorSnapshot s : vendors.snapshots()) {
            if (s.name().equals(name)) {
                return s;
            }
        }
        throw new AssertionError("no vendor " + name);
    }

    private static PayPlayException failure(Runnable action) {
        return assertThrows(PayPlayException.class, action::run);
    }

    // ------------------------------------------------------------------------------------------ happy paths

    @Test
    void cardHappyPathSucceedsWithPlausibleView() {
        PayResult result = payCard("legacy-key-0001");
        assertTrue(result.created());
        assertFalse(result.replayed());
        PaymentView v = result.payment();
        assertEquals("PAY-000001", v.paymentId());
        assertEquals("O1", v.orderId());
        assertEquals(99900L, v.amount());
        assertEquals("INR", v.currency());
        assertEquals("CARD", v.method());
        assertEquals("***001", v.instrumentMask());
        assertEquals("cardco", v.provider());
        assertEquals(1998L, v.fee());
        assertEquals("SUCCEEDED", v.status());
        assertEquals(0L, v.refundedAmount());
        assertNull(v.failureCode());
        assertTrue(v.createdAt().matches("^[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}Z$"), v.createdAt());
        assertEquals(1, snapshot("cardco").charges());
        assertEquals(v, legacy.get("PAY-000001"));
    }

    @Test
    void walletHappyPathSucceedsWithOnePercentFee() {
        PaymentView v = legacy.pay(pay("legacy-key-0002", "O1", 99900, "WALLET", "wal_ok_001")).payment();
        assertEquals("SUCCEEDED", v.status());
        assertEquals("walletly", v.provider());
        assertEquals(999L, v.fee());
        assertEquals("***001", v.instrumentMask());
        assertEquals(1, snapshot("walletly").charges());
    }

    @Test
    @Timeout(20)
    void upiBlockingPollSucceedsWithinItsBoundForAFastConfirmation() {
        long begin = System.nanoTime();
        PaymentView v = legacy.pay(pay("legacy-key-0003", "O1", 99900, "UPI", "ok001@payplay")).payment();
        long elapsedMs = (System.nanoTime() - begin) / 1_000_000L;
        assertEquals("SUCCEEDED", v.status());
        assertEquals("upinet", v.provider());
        assertEquals(0L, v.fee());
        assertEquals("***001@payplay", v.instrumentMask());
        assertEquals(1, snapshot("upinet").charges());
        // the request thread was blocked until the vendor confirmed (about 200 ms), but never past the 2500 ms bound
        assertTrue(elapsedMs < 2900, "elapsed " + elapsedMs);
    }

    @Test
    @Timeout(20)
    void upiSlowConfirmationStillFitsTheBoundButBlocksForAboutASecondAndAHalf() {
        long begin = System.nanoTime();
        PaymentView v = legacy.pay(pay("legacy-key-0004", "O1", 99900, "UPI", "slow001@payplay")).payment();
        long elapsedMs = (System.nanoTime() - begin) / 1_000_000L;
        assertEquals("SUCCEEDED", v.status());
        // the vendor confirms after 1500 ms; the lower bound is generous (defect: the thread was held that long)
        assertTrue(elapsedMs >= 1000, "elapsed " + elapsedMs);
        assertTrue(elapsedMs < 2900, "elapsed " + elapsedMs);
    }

    // --------------------------------------------------------------------------------------- declines and errors

    @Test
    void cardAndWalletDeclinesAreDeclinedWithTheVendorReason() {
        PaymentView card = legacy.pay(pay("legacy-key-0005", "O1", 99900, "CARD", "tok_card_decline_001")).payment();
        assertEquals("DECLINED", card.status());
        assertEquals("insufficient_funds", card.failureCode());
        PaymentView wallet = legacy.pay(pay("legacy-key-0006", "O1", 99900, "WALLET", "wal_low_001")).payment();
        assertEquals("DECLINED", wallet.status());
        assertEquals("insufficient_balance", wallet.failureCode());
        assertEquals(0, snapshot("cardco").charges());
        assertEquals(0, snapshot("walletly").charges());
    }

    @Test
    @Timeout(20)
    void upiDeclineIsDeclinedAfterThePoll() {
        PaymentView v = legacy.pay(pay("legacy-key-0007", "O1", 99900, "UPI", "fail001@payplay")).payment();
        assertEquals("DECLINED", v.status());
        assertEquals(0, snapshot("upinet").charges());
    }

    @Test
    void invalidInstrumentIsRejectedWithTheSameCodeAndNeverReachesAVendor() {
        String[][] cases = {
                {"CARD", "4111111111111111"},
                {"CARD", "tok_card_nope_001"},
                {"CARD", null},
                {"UPI", "ok001@bank"},
                {"UPI", "tok_card_ok_001"},
                {"WALLET", "wal_ok_01"},
                {"WALLET", "tok_card_ok_001"},
        };
        for (String[] c : cases) {
            PayPlayException e = failure(() -> legacy.pay(pay("legacy-key-0008", "O1", 99900, c[0], c[1])));
            assertEquals(400, e.httpStatus(), c[0] + " " + c[1]);
            assertEquals("invalid_instrument", e.code());
            assertFalse(e.getMessage().contains("4111"), "the instrument is never echoed");
        }
        for (VendorSnapshot s : vendors.snapshots()) {
            assertEquals(0, s.charges(), s.name());
        }
    }

    @Test
    void unsupportedMethodAndInvalidRequestUseTheSameCodesAsTheRefactoredEngine() {
        assertEquals("unsupported_method",
                failure(() -> legacy.pay(pay("legacy-key-0009", "O1", 99900, "BITCOIN", CARD_OK))).code());
        assertEquals("unsupported_method",
                failure(() -> legacy.pay(pay("legacy-key-0009", "O1", 99900, null, CARD_OK))).code());
        assertEquals("invalid_request",
                failure(() -> legacy.pay(pay("legacy-key-0009", "O1", 0, "CARD", CARD_OK))).code());
        assertEquals("invalid_request",
                failure(() -> legacy.pay(pay("legacy-key-0009", "O1", 10000001, "CARD", CARD_OK))).code());
        assertEquals("invalid_request",
                failure(() -> legacy.pay(pay("legacy-key-0009", "ORDER-1", 99900, "CARD", CARD_OK))).code());
        assertEquals("invalid_request",
                failure(() -> legacy.pay(new PayCommand("legacy-key-0009", "O1", null, "INR", "CARD", CARD_OK, null, 0L)))
                        .code());
    }

    @Test
    void vendorOutageIsFailedWithoutAnyFailover() {
        vendors.setMode("cardco", VendorMode.DOWN, 0);
        PaymentView v = payCard("legacy-key-0010").payment();
        assertEquals("FAILED", v.status());
        assertEquals("provider_down", v.failureCode());
        assertEquals(0, snapshot("cardco").charges());
        assertEquals(0, snapshot("zenpay").charges(), "no routing choice, no failover");
    }

    // -------------------------------------------------------------------------------- defect 1: no idempotency

    @Test
    void twentyRequestsWithTheSameKeyChargeTwentyTimes() {
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < 20; i++) {
            PayResult r = payCard("same-key-for-all");
            assertTrue(r.created());
            assertFalse(r.replayed());
            ids.add(r.payment().paymentId());
        }
        assertEquals(20, ids.size());
        VendorSnapshot cardco = snapshot("cardco");
        assertEquals(20, cardco.charges(), "the vendor charged once per request: the defect");
        assertEquals(20, cardco.uniqueMerchantRefs(), "a fresh LEG-n reference per request defeats vendor-side dedupe");
        assertEquals(20 * 99900L, cardco.chargedTotal());
    }

    @Test
    @Timeout(60)
    void concurrentDuplicatesAreAllChargedAndGetDistinctIds() throws Exception {
        int n = 12;
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<PayResult>> futures = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    return payCard("concurrent-same-key");
                }));
            }
            start.countDown();
            Set<String> ids = new HashSet<>();
            for (Future<PayResult> f : futures) {
                ids.add(f.get(30, TimeUnit.SECONDS).payment().paymentId());
            }
            assertEquals(n, ids.size(), "the id sequence is thread safe even though nothing else is");
        } finally {
            start.countDown();
            pool.shutdownNow();
        }
        assertEquals(n, snapshot("cardco").charges());
    }

    // ----------------------------------------------------------------------- defect 3: timeout treated as FAILED

    @Test
    @Timeout(30)
    void timeoutIsFailedAndTheCustomersRetryChargesAgain() {
        LegacyPaymentProcessor fast = new LegacyPaymentProcessor(Clock.systemUTC(), vendors, 300);
        try {
            long begin = System.nanoTime();
            PaymentView first = fast.pay(pay("retry-key-0001", "O1", 99900, "CARD", "tok_card_late_001")).payment();
            long elapsedMs = (System.nanoTime() - begin) / 1_000_000L;
            assertEquals("FAILED", first.status(), "no UNKNOWN state: the timeout is a failure");
            assertEquals("provider_timeout", first.failureCode());
            assertTrue(elapsedMs < 1400, "the wait is bounded by its own timeout, elapsed " + elapsedMs);
            // 'late' records the charge BEFORE it sleeps: the vendor holds a real charge for a FAILED payment
            assertEquals(1, snapshot("cardco").charges());

            PaymentView retry = fast.pay(pay("retry-key-0002", "O1", 99900, "CARD", "tok_card_late_001")).payment();
            assertEquals("FAILED", retry.status());
            VendorSnapshot cardco = snapshot("cardco");
            assertEquals(2, cardco.charges(), "the retry charged again");
            assertEquals(2, cardco.uniqueMerchantRefs(), "two different LEG references for one order");
        } finally {
            fast.close();
        }
    }

    @Test
    @Timeout(30)
    void walletTimeoutIsFailedAndRecordsNoCharge() {
        LegacyPaymentProcessor fast = new LegacyPaymentProcessor(Clock.systemUTC(), vendors, 300);
        try {
            PaymentView v = fast.pay(pay("retry-key-0003", "O1", 99900, "WALLET", "wal_timeout_001")).payment();
            assertEquals("FAILED", v.status());
            assertEquals("provider_timeout", v.failureCode());
            assertEquals(0, snapshot("walletly").charges(), "the interrupted vendor call recorded nothing");
        } finally {
            fast.close();
        }
    }

    // ---------------------------------------------------------------------------- defect 2: no order guard

    @Test
    void noOrderGuardTwoPaymentsForTheSameOrderBothSucceed() {
        PaymentView a = payCard("order-key-0001").payment();
        PaymentView b = legacy.pay(pay("order-key-0002", "O1", 99900, "WALLET", "wal_ok_001")).payment();
        assertEquals("SUCCEEDED", a.status());
        assertEquals("SUCCEEDED", b.status());
        List<PaymentView> forOrder = legacy.forOrder("O1");
        assertEquals(2, forOrder.size());
        assertEquals("PAY-000001", forOrder.get(0).paymentId());
        assertEquals("PAY-000002", forOrder.get(1).paymentId());
    }

    @Test
    void noOrderAmountCheckAnyAmountInRangeIsCharged() {
        PaymentView v = legacy.pay(pay("order-key-0003", "O1", 5, "CARD", CARD_OK)).payment();
        assertEquals("SUCCEEDED", v.status());
        assertEquals(5L, v.amount());
        assertEquals(0L, v.fee(), "inline fee arithmetic rounds down: 5 * 200 / 10000");
        assertEquals(1, snapshot("cardco").charges());
    }

    // ---------------------------------------------------------------------------------- defect 6: over-refund

    @Test
    void overRefundAcrossCallsIsPossible() {
        PaymentView paid = payCard("refund-key-0001").payment();
        RefundResult first = legacy.refund(new RefundCommand("refund-key-0002", paid.paymentId(), 99900L, "first"));
        assertEquals("REFUNDED", first.refund().paymentStatus());
        assertEquals(99900L, first.refund().refundedAmount());
        assertFalse(first.replayed());

        // a second full refund is accepted: the check is per call, never cumulative
        RefundResult second = legacy.refund(new RefundCommand("refund-key-0003", paid.paymentId(), 99900L, "second"));
        assertEquals(199800L, second.refund().refundedAmount());
        assertEquals(199800L, legacy.get(paid.paymentId()).refundedAmount());
        assertTrue(second.refund().refundedAmount() > paid.amount());
        assertFalse(first.refund().refundId().equals(second.refund().refundId()));

        VendorSnapshot cardco = snapshot("cardco");
        assertEquals(2, cardco.refunds());
        assertEquals(199800L, cardco.refundedTotal(), "the vendor paid out twice the captured amount");
    }

    @Test
    void partialRefundsAccumulateWithOverwrittenStatusStrings() {
        PaymentView paid = payCard("refund-key-0004").payment();
        RefundResult part = legacy.refund(new RefundCommand("refund-key-0005", paid.paymentId(), 30000L, "partial"));
        assertEquals("PARTIALLY_REFUNDED", part.refund().paymentStatus());
        RefundResult rest = legacy.refund(new RefundCommand("refund-key-0006", paid.paymentId(), 69900L, "rest"));
        assertEquals("REFUNDED", rest.refund().paymentStatus());
        assertEquals("REFUNDED", legacy.get(paid.paymentId()).status());
    }

    @Test
    void refundValidationIsOnlyPerCall() {
        PaymentView paid = payCard("refund-key-0007").payment();
        String id = paid.paymentId();
        assertEquals("refund_exceeds_captured",
                failure(() -> legacy.refund(new RefundCommand("k", id, 99901L, "too much"))).code());
        assertEquals("invalid_refund_amount",
                failure(() -> legacy.refund(new RefundCommand("k", id, 0L, "zero"))).code());
        assertEquals("invalid_refund_amount",
                failure(() -> legacy.refund(new RefundCommand("k", id, null, "none"))).code());
        assertEquals("invalid_request",
                failure(() -> legacy.refund(new RefundCommand("k", id, 100L, ""))).code());
        assertEquals("payment_not_found",
                failure(() -> legacy.refund(new RefundCommand("k", "PAY-000099", 100L, "x"))).code());
        assertEquals("invalid_payment_id",
                failure(() -> legacy.refund(new RefundCommand("k", "PAY-9", 100L, "x"))).code());
        assertEquals(0, snapshot("cardco").refunds());
    }

    @Test
    void refundOfADeclinedPaymentIsOnlyStoppedByTheVendorNotByAStateCheck() {
        PaymentView declined = legacy.pay(pay("refund-key-0008", "O1", 99900, "CARD", "tok_card_decline_001")).payment();
        PayPlayException e = failure(() ->
                legacy.refund(new RefundCommand("refund-key-0009", declined.paymentId(), 100L, "why")));
        assertEquals(422, e.httpStatus());
        assertEquals("refund_declined", e.code());
    }

    // ------------------------------------------------------------------------------------------------- stubs

    @Test
    void webhookIsNotSupportedAndAnswersNotFound() {
        PayPlayException e = assertThrows(PayPlayException.class,
                () -> legacy.webhook("upinet", "0".repeat(64), "{}".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        assertEquals(404, e.httpStatus());
        assertEquals("not_found", e.code());
    }

    @Test
    void reconcileEventsAndProvidersAreStubs() {
        PaymentView v = payCard("stub-key-0001").payment();
        ReconcileReport report = legacy.reconcile();
        assertEquals(0, report.examined());
        assertEquals(0, report.resolved());
        assertEquals(0, report.stillUnknown());
        assertTrue(report.items().isEmpty());
        assertTrue(report.ledgerMismatches().isEmpty());

        assertTrue(legacy.events(v.paymentId()).isEmpty(), "no history is kept");
        assertEquals("payment_not_found", failure(() -> legacy.events("PAY-000099")).code());

        List<ProviderView> providers = legacy.providers();
        assertEquals(3, providers.size());
        assertEquals("cardco", providers.get(0).name());
        assertEquals(List.of("CARD"), providers.get(0).methods());
        assertFalse(providers.get(0).asynchronous());
        assertEquals("upinet", providers.get(1).name());
        assertTrue(providers.get(1).asynchronous());
        assertEquals("walletly", providers.get(2).name());
        assertEquals(List.of("WALLET"), providers.get(2).methods());
    }

    // --------------------------------------------------------------------------------------- ids, reset, lookups

    @Test
    void paymentIdsRestartAfterReset() {
        assertEquals("PAY-000001", payCard("reset-key-0001").payment().paymentId());
        assertEquals("PAY-000002", payCard("reset-key-0002").payment().paymentId());
        legacy.reset();
        assertEquals("payment_not_found", failure(() -> legacy.get("PAY-000001")).code());
        assertTrue(legacy.forOrder("O1").isEmpty());
        assertEquals("PAY-000001", payCard("reset-key-0003").payment().paymentId());
    }

    @Test
    void lookupsValidateIdsAndReportUnknownPayments() {
        assertEquals("invalid_payment_id", failure(() -> legacy.get("PAY-1")).code());
        assertEquals("invalid_payment_id", failure(() -> legacy.get(null)).code());
        assertEquals("payment_not_found", failure(() -> legacy.get("PAY-000001")).code());
        assertEquals("invalid_order_id", failure(() -> legacy.forOrder("order-1")).code());
        assertTrue(legacy.forOrder("O3").isEmpty());
    }

    @Test
    void constructorRejectsANonPositiveTimeout() {
        assertThrows(IllegalArgumentException.class, () -> new LegacyPaymentProcessor(Clock.systemUTC(), vendors, 0));
    }
}
`````

## `src/test/java/com/senior/payplay/observer/ListenersTest.java`

`````java
package com.senior.payplay.observer;

import com.senior.payplay.domain.Order;
import com.senior.payplay.domain.Payment;
import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** ReceiptListener, AuditTrailListener, CounterListener and FaultyListener, alone and on a bus. */
class ListenersTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    private static PaymentDomainEvent created(String id) {
        return new PaymentDomainEvent(PaymentDomainEvent.PAYMENT_CREATED, id, "O1", "created", NOW);
    }

    private static PaymentDomainEvent changed(String id, PaymentStatus from, PaymentStatus to, PaymentTrigger t) {
        return new PaymentDomainEvent(PaymentDomainEvent.PAYMENT_STATE_CHANGED, id, "O1",
                PaymentDomainEvent.stateChangeDetail(from, to, t), NOW);
    }

    // ---- ReceiptListener ----

    @Test
    void receiptIsIssuedOnTheFirstTransitionToSucceededOnly() {
        ReceiptListener listener = new ReceiptListener();
        listener.onEvent(created("PAY-000001"));
        listener.onEvent(changed("PAY-000001", PaymentStatus.CREATED, PaymentStatus.PENDING, PaymentTrigger.SENT));
        assertEquals(0, listener.issued());
        assertTrue(listener.receipt("PAY-000001").isEmpty());
        listener.onEvent(changed("PAY-000001", PaymentStatus.PENDING, PaymentStatus.SUCCEEDED,
                PaymentTrigger.PROVIDER_SUCCESS));
        assertEquals(1, listener.issued());
        Receipt r = listener.receipt("PAY-000001").orElseThrow();
        assertEquals("RCT-000001", r.receiptNumber());
        assertEquals("PAY-000001", r.paymentId());
        assertEquals("O1", r.orderId());
        assertEquals(NOW, r.issuedAt());
    }

    @Test
    void repeatedSucceededEventsIssueExactlyOneReceiptAndKeepTheFirst() {
        ReceiptListener listener = new ReceiptListener();
        listener.onEvent(changed("PAY-000002", PaymentStatus.PENDING, PaymentStatus.SUCCEEDED,
                PaymentTrigger.PROVIDER_SUCCESS));
        Receipt first = listener.receipt("PAY-000002").orElseThrow();
        listener.onEvent(new PaymentDomainEvent(PaymentDomainEvent.PAYMENT_STATE_CHANGED, "PAY-000002", "O1",
                "PENDING->SUCCEEDED via RECONCILED_SUCCESS", Instant.parse("2026-02-02T00:00:00Z")));
        listener.onEvent(new PaymentDomainEvent(PaymentDomainEvent.WEBHOOK_DUPLICATE, "PAY-000002", "O1", "dup", NOW));
        assertEquals(1, listener.issued());
        assertEquals(first, listener.receipt("PAY-000002").orElseThrow());
    }

    @Test
    void providerSuccessAndReconciledSuccessBothCountAndOtherTargetsDoNot() {
        ReceiptListener listener = new ReceiptListener();
        listener.onEvent(changed("PAY-000001", PaymentStatus.PENDING, PaymentStatus.SUCCEEDED,
                PaymentTrigger.PROVIDER_SUCCESS));
        listener.onEvent(changed("PAY-000002", PaymentStatus.UNKNOWN, PaymentStatus.SUCCEEDED,
                PaymentTrigger.RECONCILED_SUCCESS));
        listener.onEvent(changed("PAY-000003", PaymentStatus.PENDING, PaymentStatus.DECLINED,
                PaymentTrigger.PROVIDER_DECLINE));
        listener.onEvent(changed("PAY-000004", PaymentStatus.SUCCEEDED, PaymentStatus.REFUNDED,
                PaymentTrigger.REFUND_FULL));
        listener.onEvent(changed("PAY-000005", PaymentStatus.SUCCEEDED, PaymentStatus.PARTIALLY_REFUNDED,
                PaymentTrigger.REFUND_PARTIAL));
        assertEquals(2, listener.issued());
        assertTrue(listener.receipt("PAY-000001").isPresent());
        assertTrue(listener.receipt("PAY-000002").isPresent());
        assertTrue(listener.receipt("PAY-000003").isEmpty());
        assertTrue(listener.receipt("PAY-000004").isEmpty());
        assertTrue(listener.receipt("PAY-000005").isEmpty());
    }

    @Test
    void receiptTakesAmountCurrencyAndProviderFromTheLookupAndClearForgetsReceipts() {
        Payment p = new Payment("PAY-000007", "key-0000007", "fp", new Order("O2", 250_000L, "INR"),
                PaymentMethod.UPI, "***001@payplay", 0L, NOW);
        p.assignProvider("upinet");
        ReceiptListener listener = new ReceiptListener(id -> id.equals(p.id()) ? Optional.of(p) : Optional.empty());
        listener.onEvent(new PaymentDomainEvent(PaymentDomainEvent.PAYMENT_STATE_CHANGED, "PAY-000007", "O2",
                "PENDING->SUCCEEDED via PROVIDER_SUCCESS", NOW));
        Receipt r = listener.receipt("PAY-000007").orElseThrow();
        assertEquals("RCT-000007", r.receiptNumber());
        assertEquals(250_000L, r.amount());
        assertEquals("INR", r.currency());
        assertEquals("upinet", r.provider());
        listener.clear();
        assertEquals(0, listener.issued());
        assertTrue(listener.receipt("PAY-000007").isEmpty());
    }

    @Test
    void receiptListenerIgnoresEventsWithoutPaymentIdAndToleratesGarbageDetails() {
        ReceiptListener listener = new ReceiptListener();
        listener.onEvent(new PaymentDomainEvent(PaymentDomainEvent.PAYMENT_STATE_CHANGED, null, "O1",
                "PENDING->SUCCEEDED via PROVIDER_SUCCESS", NOW));
        listener.onEvent(new PaymentDomainEvent(PaymentDomainEvent.PAYMENT_STATE_CHANGED, "PAY-000001", "O1",
                null, NOW));
        listener.onEvent(new PaymentDomainEvent(PaymentDomainEvent.PAYMENT_STATE_CHANGED, "PAY-000001", "O1",
                "garbage", NOW));
        assertEquals(0, listener.issued());
        assertTrue(listener.receipt(null).isEmpty());
    }

    @Test
    void oneReceiptPerPaymentOnABusEvenWhenAnotherListenerFails() {
        PaymentEventBus bus = new PaymentEventBus();
        ReceiptListener receipts = new ReceiptListener();
        FaultyListener faulty = new FaultyListener();
        faulty.setEnabled(true);
        bus.subscribe(faulty); // fails first, the receipt listener behind it must still run
        bus.subscribe(receipts);
        bus.publish(changed("PAY-000001", PaymentStatus.PENDING, PaymentStatus.SUCCEEDED,
                PaymentTrigger.PROVIDER_SUCCESS));
        bus.publish(changed("PAY-000001", PaymentStatus.PENDING, PaymentStatus.SUCCEEDED,
                PaymentTrigger.RECONCILED_SUCCESS));
        assertEquals(1, receipts.issued());
        assertEquals(2, bus.listenerFailures());
    }

    // ---- AuditTrailListener ----

    @Test
    void auditTrailKeepsEventsPerPaymentInArrivalOrder() {
        AuditTrailListener audit = new AuditTrailListener();
        audit.onEvent(created("PAY-000001"));
        audit.onEvent(created("PAY-000002"));
        audit.onEvent(changed("PAY-000001", PaymentStatus.CREATED, PaymentStatus.PENDING, PaymentTrigger.SENT));
        audit.onEvent(changed("PAY-000001", PaymentStatus.PENDING, PaymentStatus.SUCCEEDED,
                PaymentTrigger.PROVIDER_SUCCESS));
        List<PaymentDomainEvent> trail = audit.trail("PAY-000001");
        assertEquals(List.of("payment.created", "payment.state_changed", "payment.state_changed"),
                trail.stream().map(PaymentDomainEvent::type).toList());
        assertEquals(1, audit.trail("PAY-000002").size());
        assertTrue(audit.trail("PAY-999999").isEmpty());
        assertTrue(audit.trail(null).isEmpty());
    }

    @Test
    void auditTrailReturnsACopyIgnoresEventsWithoutPaymentIdAndClears() {
        AuditTrailListener audit = new AuditTrailListener();
        audit.onEvent(created("PAY-000001"));
        audit.onEvent(new PaymentDomainEvent("webhook.ignored", null, "O1", "no payment", NOW));
        List<PaymentDomainEvent> trail = audit.trail("PAY-000001");
        assertThrows(UnsupportedOperationException.class, () -> trail.add(created("PAY-000001")));
        audit.onEvent(created("PAY-000001"));
        assertEquals(1, trail.size(), "an earlier copy does not grow");
        assertEquals(2, audit.trail("PAY-000001").size());
        audit.clear();
        assertTrue(audit.trail("PAY-000001").isEmpty());
    }

    // ---- CounterListener ----

    @Test
    void counterListenerCountsPerTypeSortedAndClears() {
        CounterListener counter = new CounterListener();
        counter.onEvent(created("PAY-000001"));
        counter.onEvent(changed("PAY-000001", PaymentStatus.CREATED, PaymentStatus.PENDING, PaymentTrigger.SENT));
        counter.onEvent(changed("PAY-000001", PaymentStatus.PENDING, PaymentStatus.FAILED,
                PaymentTrigger.PROVIDER_FAILURE));
        Map<String, Long> counts = counter.counts();
        assertEquals(List.of("payment.created", "payment.state_changed"), List.copyOf(counts.keySet()));
        assertEquals(1L, counts.get("payment.created"));
        assertEquals(2L, counts.get("payment.state_changed"));
        counter.clear();
        assertTrue(counter.counts().isEmpty());
    }

    // ---- FaultyListener ----

    @Test
    void faultyListenerIsDisabledByDefaultAndThrowsOnlyWhileEnabled() {
        FaultyListener faulty = new FaultyListener();
        assertFalse(faulty.enabled());
        faulty.onEvent(created("PAY-000001")); // no exception while disabled
        faulty.setEnabled(true);
        assertTrue(faulty.enabled());
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> faulty.onEvent(created("PAY-000001")));
        assertNotNull(ex.getMessage());
        faulty.setEnabled(false);
        faulty.onEvent(created("PAY-000001"));
    }

    @Test
    void faultyListenerNeverBreaksTheBusAndTheOtherListenersStillCountEveryEvent() {
        PaymentEventBus bus = new PaymentEventBus();
        FaultyListener faulty = new FaultyListener();
        CounterListener counter = new CounterListener();
        AuditTrailListener audit = new AuditTrailListener();
        bus.subscribe(counter);
        bus.subscribe(faulty);
        bus.subscribe(audit);
        faulty.setEnabled(true);
        bus.publish(created("PAY-000001"));
        bus.publish(changed("PAY-000001", PaymentStatus.CREATED, PaymentStatus.PENDING, PaymentTrigger.SENT));
        bus.publish(changed("PAY-000001", PaymentStatus.PENDING, PaymentStatus.SUCCEEDED,
                PaymentTrigger.PROVIDER_SUCCESS));
        assertEquals(3, bus.listenerFailures());
        assertEquals(1L, counter.counts().get("payment.created"));
        assertEquals(2L, counter.counts().get("payment.state_changed"));
        assertEquals(3, audit.trail("PAY-000001").size());
        assertEquals(2L, bus.countsByType().get("payment.state_changed"));
    }
}
`````

## `src/test/java/com/senior/payplay/observer/PaymentDomainEventTest.java`

`````java
package com.senior.payplay.observer;

import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The documented detail format {@code FROM->TO via TRIGGER} of payment.state_changed. */
class PaymentDomainEventTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    private static PaymentDomainEvent stateChanged(String detail) {
        return new PaymentDomainEvent("payment.state_changed", "PAY-000001", "O1", detail, NOW);
    }

    @Test
    void detailBuilderProducesTheExactFormat() {
        assertEquals("PENDING->SUCCEEDED via PROVIDER_SUCCESS",
                PaymentDomainEvent.stateChangeDetail(PaymentStatus.PENDING, PaymentStatus.SUCCEEDED,
                        PaymentTrigger.PROVIDER_SUCCESS));
    }

    @Test
    void builtDetailParsesBackToTheSameValues() {
        for (PaymentStatus from : PaymentStatus.values()) {
            for (PaymentStatus to : PaymentStatus.values()) {
                for (PaymentTrigger t : PaymentTrigger.values()) {
                    PaymentDomainEvent e = stateChanged(PaymentDomainEvent.stateChangeDetail(from, to, t));
                    assertEquals(new PaymentDomainEvent.StateChange(from, to, t), e.stateChange().orElseThrow());
                }
            }
        }
    }

    @Test
    void malformedOrForeignDetailsAndOtherTypesGiveEmpty() {
        assertTrue(stateChanged(null).stateChange().isEmpty());
        assertTrue(stateChanged("").stateChange().isEmpty());
        assertTrue(stateChanged("PENDING->SUCCEEDED").stateChange().isEmpty());
        assertTrue(stateChanged("PENDING->NOWHERE via PROVIDER_SUCCESS").stateChange().isEmpty());
        assertTrue(stateChanged("PENDING->SUCCEEDED via MAGIC").stateChange().isEmpty());
        assertTrue(stateChanged("pending->succeeded via provider_success").stateChange().isEmpty());
        PaymentDomainEvent other = new PaymentDomainEvent("payment.created", "PAY-000001", "O1",
                "PENDING->SUCCEEDED via PROVIDER_SUCCESS", NOW);
        assertTrue(other.stateChange().isEmpty(), "only payment.state_changed carries the format");
    }
}
`````

## `src/test/java/com/senior/payplay/observer/PaymentEventBusTest.java`

`````java
package com.senior.payplay.observer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaymentEventBusTest {

    static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    static PaymentDomainEvent event(String type, String paymentId) {
        return new PaymentDomainEvent(type, paymentId, "O1", "detail", NOW);
    }

    @Test
    void deliversToEveryListenerInSubscriptionOrder() {
        PaymentEventBus bus = new PaymentEventBus();
        List<String> calls = new ArrayList<>();
        bus.subscribe(e -> calls.add("first:" + e.type()));
        bus.subscribe(e -> calls.add("second:" + e.type()));
        bus.subscribe(e -> calls.add("third:" + e.type()));
        bus.publish(event("payment.created", "PAY-000001"));
        bus.publish(event("refund.completed", "PAY-000001"));
        assertEquals(List.of("first:payment.created", "second:payment.created", "third:payment.created",
                "first:refund.completed", "second:refund.completed", "third:refund.completed"), calls);
        assertEquals(3, bus.listenerCount());
    }

    @Test
    void aFailingListenerIsCountedAndNeverStopsTheOthersOrThePublisher() {
        PaymentEventBus bus = new PaymentEventBus();
        List<String> seen = new ArrayList<>();
        bus.subscribe(e -> seen.add("before"));
        bus.subscribe(e -> {
            throw new IllegalStateException("boom");
        });
        bus.subscribe(e -> seen.add("after"));
        assertDoesNotThrow(() -> bus.publish(event("payment.created", "PAY-000001")));
        assertEquals(List.of("before", "after"), seen);
        assertEquals(1, bus.listenerFailures());
        assertDoesNotThrow(() -> bus.publish(event("payment.created", "PAY-000002")));
        assertEquals(2, bus.listenerFailures());
    }

    @Test
    void countsByTypeAreSortedAndCountEveryPublishedEvent() {
        PaymentEventBus bus = new PaymentEventBus();
        bus.publish(event("payment.state_changed", "PAY-000001"));
        bus.publish(event("payment.created", "PAY-000001"));
        bus.publish(event("payment.state_changed", "PAY-000001"));
        Map<String, Long> counts = bus.countsByType();
        assertEquals(List.of("payment.created", "payment.state_changed"), new ArrayList<>(counts.keySet()));
        assertEquals(1L, counts.get("payment.created"));
        assertEquals(2L, counts.get("payment.state_changed"));
    }

    @Test
    void eventsAreCountedEvenWhenAListenerFailsOnThem() {
        PaymentEventBus bus = new PaymentEventBus();
        bus.subscribe(e -> {
            throw new IllegalStateException("boom");
        });
        bus.publish(event("payment.created", "PAY-000001"));
        assertEquals(1L, bus.countsByType().get("payment.created"));
        assertEquals(1, bus.listenerFailures());
    }

    @Test
    void countsByTypeReturnsACopy() {
        PaymentEventBus bus = new PaymentEventBus();
        bus.publish(event("payment.created", "PAY-000001"));
        Map<String, Long> copy = bus.countsByType();
        copy.put("tampered", 99L);
        assertEquals(List.of("payment.created"), new ArrayList<>(bus.countsByType().keySet()));
    }

    @Test
    void resetClearsCountersButKeepsSubscriptions() {
        PaymentEventBus bus = new PaymentEventBus();
        List<String> seen = new ArrayList<>();
        bus.subscribe(e -> seen.add(e.type()));
        bus.subscribe(e -> {
            throw new IllegalStateException("boom");
        });
        bus.publish(event("payment.created", "PAY-000001"));
        bus.reset();
        assertEquals(0, bus.listenerFailures());
        assertTrue(bus.countsByType().isEmpty());
        assertEquals(2, bus.listenerCount());
        bus.publish(event("payment.created", "PAY-000002"));
        assertEquals(2, seen.size());
        assertEquals(1, bus.listenerFailures());
    }

    @Test
    void nullListenerAndNullEventAreRejected() {
        PaymentEventBus bus = new PaymentEventBus();
        assertThrows(NullPointerException.class, () -> bus.subscribe(null));
        assertThrows(NullPointerException.class, () -> bus.publish(null));
        assertEquals(0, bus.listenerCount());
    }

    @Test
    @Timeout(30)
    void concurrentPublishersLoseNoCount() throws Exception {
        PaymentEventBus bus = new PaymentEventBus();
        CounterListener counter = new CounterListener();
        bus.subscribe(counter);
        int threads = 8;
        int perThread = 500;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            CountDownLatch go = new CountDownLatch(1);
            CountDownLatch done = new CountDownLatch(threads);
            for (int t = 0; t < threads; t++) {
                pool.execute(() -> {
                    try {
                        go.await();
                        for (int i = 0; i < perThread; i++) {
                            bus.publish(event("payment.created", "PAY-000001"));
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    } finally {
                        done.countDown();
                    }
                });
            }
            go.countDown();
            assertTrue(done.await(20, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
        long expected = (long) threads * perThread;
        assertEquals(expected, bus.countsByType().get("payment.created"));
        assertEquals(expected, counter.counts().get("payment.created"));
        assertEquals(0, bus.listenerFailures());
    }
}
`````

## `src/test/java/com/senior/payplay/port/ProviderChargeTest.java`

`````java
package com.senior.payplay.port;

import com.senior.payplay.domain.PaymentMethod;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProviderChargeTest {

    private static ProviderCharge.Builder valid() {
        return ProviderCharge.builder().merchantRef("PAY-000001").amount(99900).currency("INR")
                .method(PaymentMethod.CARD).instrument("tok_card_ok_001");
    }

    @Test
    void builderBuildsAValidCharge() {
        ProviderCharge charge = valid().build();
        assertEquals("PAY-000001", charge.merchantRef());
        assertEquals(99900, charge.amount());
        assertEquals("INR", charge.currency());
        assertEquals(PaymentMethod.CARD, charge.method());
        assertEquals("tok_card_ok_001", charge.instrument());
    }

    @Test
    void builderRejectsEveryMissingField() {
        assertThrows(IllegalArgumentException.class, () -> valid().merchantRef(null).build());
        assertThrows(IllegalArgumentException.class, () -> valid().merchantRef(" ").build());
        assertThrows(IllegalArgumentException.class, () -> valid().currency(null).build());
        assertThrows(IllegalArgumentException.class, () -> valid().method(null).build());
        assertThrows(IllegalArgumentException.class, () -> valid().instrument(null).build());
        assertThrows(IllegalArgumentException.class, () -> valid().instrument("").build());
    }

    @Test
    void builderRejectsANonPositiveAmount() {
        assertThrows(IllegalArgumentException.class, () -> valid().amount(0).build());
        assertThrows(IllegalArgumentException.class, () -> valid().amount(-5).build());
    }

    @Test
    void toStringNeverShowsTheInstrument() {
        String text = valid().build().toString();
        assertFalse(text.contains("tok_card_ok_001"));
        assertTrue(text.contains("PAY-000001"));
    }
}
`````

## `src/test/java/com/senior/payplay/port/ProviderResultTest.java`

`````java
package com.senior.payplay.port;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProviderResultTest {

    @Test
    void factoriesSetTheOutcomeAndTheirFields() {
        ProviderResult approved = ProviderResult.approved("AUTH-1");
        assertEquals(ProviderResult.Outcome.APPROVED, approved.outcome());
        assertEquals("AUTH-1", approved.vendorRef());

        ProviderResult declined = ProviderResult.declined("insufficient_funds", "no");
        assertEquals(ProviderResult.Outcome.DECLINED, declined.outcome());
        assertEquals("insufficient_funds", declined.code());
        assertEquals("no", declined.message());

        ProviderResult pending = ProviderResult.pending("PAY-000001");
        assertEquals(ProviderResult.Outcome.ACCEPTED_PENDING, pending.outcome());
        assertEquals("PAY-000001", pending.vendorRef());

        assertEquals(ProviderResult.Outcome.NOT_PROCESSED, ProviderResult.notProcessed("provider_down", "m").outcome());
        assertEquals(ProviderResult.Outcome.UNKNOWN, ProviderResult.unknown("provider_timeout", "m").outcome());
    }

    @Test
    void nullStringsBecomeEmptyStrings() {
        ProviderResult r = new ProviderResult(ProviderResult.Outcome.DECLINED, null, null, null);
        assertEquals("", r.vendorRef());
        assertEquals("", r.code());
        assertEquals("", r.message());
    }

    @Test
    void outcomeIsRequired() {
        assertThrows(NullPointerException.class, () -> new ProviderResult(null, "", "", ""));
    }
}
`````

## `src/test/java/com/senior/payplay/provider/CapturingEmitter.java`

`````java
package com.senior.payplay.provider;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Hand-written fake of {@link WebhookEmitter}: records every emission (provider name and body) and whether it was
 * called from a daemon thread. Thread safe (the simulator's scheduler thread writes, the test thread reads).
 */
public final class CapturingEmitter implements WebhookEmitter {

    private final List<String> bodies = new CopyOnWriteArrayList<>();
    private final List<String> providers = new CopyOnWriteArrayList<>();
    private final AtomicBoolean everNonDaemon = new AtomicBoolean();

    @Override
    public void emit(String providerName, String jsonBody) {
        if (!Thread.currentThread().isDaemon()) {
            everNonDaemon.set(true);
        }
        providers.add(providerName);
        bodies.add(jsonBody); // added last: size() > 0 implies providerName is already visible
    }

    public int size() {
        return bodies.size();
    }

    public List<String> bodies() {
        return List.copyOf(bodies);
    }

    public List<String> providers() {
        return List.copyOf(providers);
    }

    public boolean everCalledFromNonDaemonThread() {
        return everNonDaemon.get();
    }
}
`````

## `src/test/java/com/senior/payplay/provider/CardCoAdapterContractTest.java`

`````java
package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.ProviderResult;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The contract for CardCo: synchronous, idempotent by merchant reference, has timeout and late keywords. */
class CardCoAdapterContractTest extends ProviderContractTest {

    @Override
    protected String providerName() {
        return "cardco";
    }

    @Override
    protected PaymentMethod method() {
        return PaymentMethod.CARD;
    }

    @Override
    protected String okInstrument() {
        return "tok_card_ok_001";
    }

    @Override
    protected String declineInstrument() {
        return "tok_card_decline_001";
    }

    @Override
    protected boolean asynchronous() {
        return false;
    }

    @Override
    protected boolean idempotentByMerchantRef() {
        return true;
    }

    @Override
    protected Optional<String> timeoutInstrument() {
        return Optional.of("tok_card_timeout_001");
    }

    @Override
    protected Optional<String> lateInstrument() {
        return Optional.of("tok_card_late_001");
    }

    @Test
    void theDeclineCodeIsTheVendorsReasonAndTheFeeIsTwoPercent() {
        ProviderResult r = chargeWith(nextRef(), declineInstrument());
        assertEquals("insufficient_funds", r.code());
        assertEquals(1998, provider.capabilities().fee().feeFor(99900));
    }
}
`````

## `src/test/java/com/senior/payplay/provider/ExtensibilityTest.java`

`````java
package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.port.ProviderCapabilities;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;
import com.senior.payplay.provider.decorator.ProviderMetrics;
import com.senior.payplay.provider.fee.FlatFee;
import com.senior.payplay.provider.routing.RoutingMode;
import com.senior.payplay.provider.routing.RoutingRequest;
import com.senior.payplay.provider.routing.SwitchableRouting;
import com.senior.payplay.provider.vendor.VendorMode;
import com.senior.payplay.provider.vendor.VendorSimulators;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Open/Closed evidence. The provider "testpay" is defined entirely inside THIS test file (a provider class and a
 * blueprint) and is plugged in through {@link ProviderFactory}, {@link ProviderRegistry} and {@link SwitchableRouting}
 * exactly as a production provider would be. No production class is touched: adding a provider is adding code, not
 * changing code.
 */
@Timeout(30)
class ExtensibilityTest {

    /** A test-only provider: serves cards, flat fee of 5 minor units, approves everything. */
    private static final class TestPayProvider implements PaymentProvider {
        private final ProviderCapabilities capabilities =
                new ProviderCapabilities(Set.of(PaymentMethod.CARD), false, new FlatFee(5));

        @Override
        public String name() {
            return "testpay";
        }

        @Override
        public ProviderCapabilities capabilities() {
            return capabilities;
        }

        @Override
        public ProviderResult charge(ProviderCharge charge) {
            return ProviderResult.approved("testpay-" + charge.merchantRef());
        }

        @Override
        public ProviderResult refund(ProviderRefund refund) {
            return ProviderResult.approved("testpay-" + refund.refundRef());
        }

        @Override
        public ProviderResult queryStatus(String merchantRef) {
            return ProviderResult.notProcessed("no_record", "none");
        }
    }

    /** The test-only blueprint: the one thing a new provider has to ship besides its adapter. */
    private static final class TestPayBlueprint implements ProviderBlueprint {
        @Override
        public String name() {
            return "testpay";
        }

        @Override
        public PaymentProvider create(Clock clock) {
            return new TestPayProvider();
        }
    }

    private VendorSimulators sims;
    private ProviderMetrics metrics;
    private ProviderFactory factory;

    @BeforeEach
    void setUp() {
        sims = new VendorSimulators(new CapturingEmitter());
        metrics = new ProviderMetrics();
        List<ProviderBlueprint> blueprints = new ArrayList<>(List.of(new CardCoBlueprint(sims),
                new UpiNetBlueprint(sims), new WalletlyBlueprint(sims), new ZenPayBlueprint(sims)));
        blueprints.add(new TestPayBlueprint()); // the only line that "adds the provider"
        factory = new ProviderFactory(blueprints, metrics, Clock.systemUTC(), 1000); // generous: no call here is meant to time out
    }

    @AfterEach
    void tearDown() {
        factory.close();
        sims.close();
    }

    @Test
    void aTestOnlyBlueprintIsDiscoveredAndBuiltByTheUnchangedFactory() {
        assertTrue(factory.availableNames().contains("testpay"));

        ProviderRegistry registry = factory.build(List.of("cardco", "testpay"));

        assertEquals(List.of("cardco", "testpay"), registry.all().stream().map(PaymentProvider::name).toList());
        assertEquals(List.of("cardco", "testpay"),
                registry.supporting(PaymentMethod.CARD).stream().map(PaymentProvider::name).toList());
        assertTrue(registry.supporting(PaymentMethod.UPI).isEmpty()); // upinet was not enabled
    }

    @Test
    void aPaymentIsRoutedThroughSwitchableRoutingToTheNewProviderWithoutChangingTheCore() {
        ProviderRegistry registry = factory.build(List.of("cardco", "testpay"));
        SwitchableRouting routing = new SwitchableRouting(registry, RoutingMode.BY_METHOD);
        RoutingRequest card = new RoutingRequest(PaymentMethod.CARD, 99900, Optional.empty());

        // BY_METHOD: first capable by name, still cardco
        assertEquals("cardco", routing.route(card).get(0).name());
        // LOWEST_FEE: testpay (5) beats cardco (1998)
        routing.setMode(RoutingMode.LOWEST_FEE);
        assertEquals("testpay", routing.route(card).get(0).name());
        // a hint reaches it in any mode
        routing.setMode(RoutingMode.BY_METHOD);
        assertEquals(List.of("testpay"),
                routing.route(new RoutingRequest(PaymentMethod.CARD, 99900, Optional.of("testpay"))).stream()
                        .map(PaymentProvider::name).toList());

        // FAILOVER with cardco down: the loop the core runs (next candidate only after NOT_PROCESSED) lands on testpay
        sims.setMode("cardco", VendorMode.DOWN, 0);
        routing.setMode(RoutingMode.FAILOVER);
        ProviderCharge charge = ProviderTestSupport.charge("PAY-000001", PaymentMethod.CARD, "tok_card_ok_001");
        ProviderResult result = null;
        String served = null;
        for (PaymentProvider candidate : routing.route(card)) {
            result = candidate.charge(charge);
            served = candidate.name();
            if (result.outcome() != ProviderResult.Outcome.NOT_PROCESSED) {
                break;
            }
        }
        assertEquals("testpay", served);
        assertEquals(ProviderResult.Outcome.APPROVED, result.outcome());
        assertEquals("testpay-PAY-000001", result.vendorRef());
        // and the new provider is decorated like every other one: the metered decorator counted its call
        assertEquals(1L, metrics.snapshot().get("testpay").get("calls"));
        assertEquals(1L, metrics.snapshot().get("cardco").get("notProcessed"));
    }
}
`````

## `src/test/java/com/senior/payplay/provider/FakeProvider.java`

`````java
package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.port.ProviderCapabilities;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;
import com.senior.payplay.provider.fee.FeePolicy;

import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/** Hand-written fake provider for routing, registry and decorator tests: always approves, counts its calls. */
public final class FakeProvider implements PaymentProvider {

    private final String name;
    private final ProviderCapabilities capabilities;
    private final AtomicInteger charges = new AtomicInteger();

    public FakeProvider(String name, Set<PaymentMethod> methods, FeePolicy fee) {
        this.name = name;
        this.capabilities = new ProviderCapabilities(methods, false, fee);
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public ProviderCapabilities capabilities() {
        return capabilities;
    }

    @Override
    public ProviderResult charge(ProviderCharge charge) {
        charges.incrementAndGet();
        return ProviderResult.approved(name + "-" + charge.merchantRef());
    }

    @Override
    public ProviderResult refund(ProviderRefund refund) {
        return ProviderResult.approved(name + "-" + refund.refundRef());
    }

    @Override
    public ProviderResult queryStatus(String merchantRef) {
        return ProviderResult.notProcessed("no_record", "none");
    }

    public int charges() {
        return charges.get();
    }
}
`````

## `src/test/java/com/senior/payplay/provider/ProviderContractTest.java`

`````java
package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;
import com.senior.payplay.port.ProviderResult.Outcome;
import com.senior.payplay.provider.decorator.ProviderMetrics;
import com.senior.payplay.provider.vendor.VendorMode;
import com.senior.payplay.provider.vendor.VendorSimulators;
import com.senior.payplay.provider.vendor.VendorSnapshot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Liskov Substitution made executable: ONE behaviour contract, run once per adapter through a subclass. Whatever the
 * vendor's own API looks like, every adapter (here seen through the real {@code Metered(TimeoutGuard(adapter))} chain
 * that {@link ProviderFactory} builds) must answer the same questions the same way: approve, decline, not processed
 * when the vendor is down, unknown on timeout, a status from the vendor ledger, refunds, refund of an unknown reference.
 *
 * <p>What legitimately differs is declared by the subclass: the instruments, whether the vendor is asynchronous (the
 * charge then answers ACCEPTED_PENDING and the final answer is found by status queries) and whether the vendor
 * deduplicates by merchant reference (Walletly does not).</p>
 */
@Timeout(30)
abstract class ProviderContractTest {

    /**
     * The decorator chain's timeout: short, so the timeout cases finish quickly, yet well below the 1500 ms of the
     * {@code late} keyword and the 3000 ms SLOW delay, and well above a normal in-memory call.
     */
    private static final long GUARD_TIMEOUT_MS = 600;

    protected VendorSimulators sims;
    protected CapturingEmitter emitter;
    protected ProviderFactory factory;
    protected PaymentProvider provider;
    private int sequence;

    protected abstract String providerName();

    protected abstract PaymentMethod method();

    protected abstract String okInstrument();

    protected abstract String declineInstrument();

    /** Asynchronous vendors answer ACCEPTED_PENDING to a charge and decide later. */
    protected abstract boolean asynchronous();

    /** True when a second charge with the same merchant reference creates no second charge at the vendor. */
    protected abstract boolean idempotentByMerchantRef();

    protected Optional<String> timeoutInstrument() {
        return Optional.empty();
    }

    protected Optional<String> lateInstrument() {
        return Optional.empty();
    }

    @BeforeEach
    void setUpContract() {
        emitter = new CapturingEmitter();
        sims = new VendorSimulators(emitter);
        factory = new ProviderFactory(
                List.of(new CardCoBlueprint(sims), new UpiNetBlueprint(sims),
                        new WalletlyBlueprint(sims), new ZenPayBlueprint(sims)),
                new ProviderMetrics(), Clock.systemUTC(), GUARD_TIMEOUT_MS);
        provider = factory.build(List.of(providerName())).find(providerName()).orElseThrow();
        sequence = 0;
    }

    @AfterEach
    void tearDownContract() {
        factory.close();
        sims.close();
    }

    // ---- helpers -------------------------------------------------------------------------------------------

    protected String nextRef() {
        return String.format(java.util.Locale.ROOT, "PAY-%06d", ++sequence);
    }

    protected ProviderResult chargeWith(String ref, String instrument) {
        return provider.charge(ProviderTestSupport.charge(ref, method(), instrument));
    }

    protected VendorSnapshot vendor() {
        return ProviderTestSupport.snapshot(sims, providerName());
    }

    /** Asks for the status until the vendor stops answering ACCEPTED_PENDING (bounded poll). */
    protected ProviderResult awaitFinal(String ref) throws InterruptedException {
        ProviderResult last = provider.queryStatus(ref);
        long deadline = System.nanoTime() + 6_000_000_000L;
        while (last.outcome() == Outcome.ACCEPTED_PENDING && System.nanoTime() < deadline) {
            Thread.sleep(20); // polling interval of a bounded wait
            last = provider.queryStatus(ref);
        }
        return last;
    }

    // ---- the contract --------------------------------------------------------------------------------------

    @Test
    void capabilitiesDescribeTheProvider() {
        assertEquals(providerName(), provider.name());
        assertTrue(provider.capabilities().methods().contains(method()));
        assertEquals(asynchronous(), provider.capabilities().asynchronous());
        assertNotNull(provider.capabilities().fee());
    }

    @Test
    void anApprovedChargeIsApprovedOrAcceptedAndEndsApproved() throws InterruptedException {
        String ref = nextRef();
        ProviderResult r = chargeWith(ref, okInstrument());
        assertEquals(asynchronous() ? Outcome.ACCEPTED_PENDING : Outcome.APPROVED, r.outcome());
        assertFalse(r.vendorRef().isEmpty());

        assertEquals(Outcome.APPROVED, awaitFinal(ref).outcome());
        assertEquals(1, vendor().charges());
        assertEquals(99900, vendor().chargedTotal());
    }

    @Test
    void aDeclinedChargeEndsDeclinedAndMovesNoMoney() throws InterruptedException {
        String ref = nextRef();
        ProviderResult r = chargeWith(ref, declineInstrument());
        if (asynchronous()) {
            assertEquals(Outcome.ACCEPTED_PENDING, r.outcome());
        } else {
            assertEquals(Outcome.DECLINED, r.outcome());
            assertFalse(r.code().isEmpty(), "a decline carries the vendor's code");
        }
        assertEquals(Outcome.DECLINED, awaitFinal(ref).outcome());
        assertEquals(0, vendor().charges());
    }

    @Test
    void aDownVendorIsNotProcessedBecauseNothingHappened() {
        sims.setMode(providerName(), VendorMode.DOWN, 0);
        ProviderResult r = chargeWith(nextRef(), okInstrument());
        assertEquals(Outcome.NOT_PROCESSED, r.outcome());
        assertEquals("provider_down", r.code());
        assertEquals(0, vendor().charges());
    }

    @Test
    void aDownVendorCannotAnswerAStatusQueryAndThatIsUnknownNotNoRecord() {
        sims.setMode(providerName(), VendorMode.DOWN, 0);
        ProviderResult r = provider.queryStatus(nextRef());
        assertEquals(Outcome.UNKNOWN, r.outcome()); // NOT_PROCESSED would make reconciliation fail a real payment
        assertEquals("provider_down", r.code());
    }

    @Test
    void aVendorSlowerThanTheGuardIsUnknownWithinTheBoundAndNothingIsRecorded() {
        sims.setMode(providerName(), VendorMode.SLOW, 3000);
        long start = System.nanoTime();
        ProviderResult r = chargeWith(nextRef(), okInstrument());
        long elapsedMs = (System.nanoTime() - start) / 1_000_000L;

        assertEquals(Outcome.UNKNOWN, r.outcome());
        assertEquals("provider_timeout", r.code());
        assertTrue(elapsedMs < 2500, "the guard must answer near its bound, took " + elapsedMs + " ms");
        assertEquals(0, vendor().charges()); // the delay comes before the vendor records anything
    }

    @Test
    void theTimeoutKeywordIsUnknownAndRecordsNothing() {
        assumeTrue(timeoutInstrument().isPresent(), "this vendor has no timeout keyword");
        String ref = nextRef();
        ProviderResult r = chargeWith(ref, timeoutInstrument().get());
        assertEquals(Outcome.UNKNOWN, r.outcome());
        assertEquals("provider_timeout", r.code());
        assertEquals(0, vendor().charges());
        assertEquals(Outcome.NOT_PROCESSED, provider.queryStatus(ref).outcome());
    }

    @Test
    void theLateKeywordIsUnknownButTheVendorHoldsTheCharge() {
        assumeTrue(lateInstrument().isPresent(), "this vendor has no late keyword");
        String ref = nextRef();
        ProviderResult r = chargeWith(ref, lateInstrument().get());
        assertEquals(Outcome.UNKNOWN, r.outcome());
        assertEquals("provider_timeout", r.code());
        // the vendor recorded the charge before it slept, so the gateway can find it by reconciliation
        assertEquals(1, vendor().charges());
        assertEquals(Outcome.APPROVED, provider.queryStatus(ref).outcome());
    }

    @Test
    void aStatusQueryAnswersFromTheVendorLedger() throws InterruptedException {
        String ref = nextRef();
        chargeWith(ref, okInstrument());
        assertEquals(Outcome.APPROVED, awaitFinal(ref).outcome());

        ProviderResult unknownRef = provider.queryStatus("PAY-000999");
        assertEquals(Outcome.NOT_PROCESSED, unknownRef.outcome()); // the vendor has no record: nothing was charged
    }

    @Test
    void aChargedReferenceCanBeRefunded() throws InterruptedException {
        String ref = nextRef();
        chargeWith(ref, okInstrument());
        awaitFinal(ref);

        ProviderResult r = provider.refund(new ProviderRefund(ref, "RFD-000001", 30000));
        assertEquals(Outcome.APPROVED, r.outcome());
        assertEquals(1, vendor().refunds());
        assertEquals(30000, vendor().refundedTotal());
    }

    @Test
    void aRefundIsIdempotentByRefundRef() throws InterruptedException {
        String ref = nextRef();
        chargeWith(ref, okInstrument());
        awaitFinal(ref);

        ProviderRefund refund = new ProviderRefund(ref, "RFD-000001", 30000);
        assertEquals(Outcome.APPROVED, provider.refund(refund).outcome());
        assertEquals(Outcome.APPROVED, provider.refund(refund).outcome());
        assertEquals(1, vendor().refunds());
        assertEquals(30000, vendor().refundedTotal());
    }

    @Test
    void aRefundOfAnUnknownReferenceIsDeclinedUnknownCharge() {
        ProviderResult r = provider.refund(new ProviderRefund("PAY-000999", "RFD-000001", 100));
        assertEquals(Outcome.DECLINED, r.outcome());
        assertEquals("unknown_charge", r.code());
        assertEquals(0, vendor().refunds());
    }

    @Test
    void theSameMerchantReferenceChargedTwiceFollowsTheVendorsIdempotency() throws InterruptedException {
        String ref = nextRef();
        chargeWith(ref, okInstrument());
        chargeWith(ref, okInstrument());
        awaitFinal(ref);

        VendorSnapshot s = vendor();
        assertEquals(1, s.uniqueMerchantRefs());
        if (idempotentByMerchantRef()) {
            assertEquals(1, s.charges(), "an idempotent vendor charges once");
        } else {
            assertEquals(2, s.charges(), "a non-idempotent vendor charges twice: the gateway must prevent the second call");
        }
    }

    @Test
    void aPaymentMethodTheAdapterDoesNotServeIsNotProcessed() {
        PaymentMethod other = method() == PaymentMethod.CARD ? PaymentMethod.WALLET : PaymentMethod.CARD;
        ProviderCharge charge = ProviderTestSupport.charge(nextRef(), other, okInstrument());
        ProviderResult r = provider.charge(charge);
        assertEquals(Outcome.NOT_PROCESSED, r.outcome());
        assertEquals("unsupported_method", r.code());
        assertEquals(0, vendor().charges());
    }
}
`````

## `src/test/java/com/senior/payplay/provider/ProviderFactoryTest.java`

`````java
package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.port.ProviderResult;
import com.senior.payplay.provider.decorator.ProviderMetrics;
import com.senior.payplay.provider.fee.FlatFee;
import com.senior.payplay.provider.vendor.VendorMode;
import com.senior.payplay.provider.vendor.VendorSimulators;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(30)
class ProviderFactoryTest {

    /** A blueprint whose provider carries another name than the blueprint: a programming error the factory must catch. */
    private static final class LyingBlueprint implements ProviderBlueprint {
        @Override
        public String name() {
            return "liar";
        }

        @Override
        public PaymentProvider create(Clock clock) {
            return new FakeProvider("someone-else", Set.of(PaymentMethod.CARD), new FlatFee(0));
        }
    }

    private VendorSimulators sims;
    private ProviderMetrics metrics;
    private ProviderFactory factory;

    private static List<ProviderBlueprint> blueprints(VendorSimulators s) {
        return List.of(new ZenPayBlueprint(s), new CardCoBlueprint(s), new WalletlyBlueprint(s), new UpiNetBlueprint(s));
    }

    @BeforeEach
    void setUp() {
        sims = new VendorSimulators(new CapturingEmitter());
        metrics = new ProviderMetrics();
        // 1000 ms: far above a normal in-memory call (a loaded machine must not turn an "ok" into a timeout) and still
        // well below the 3000 ms SLOW delay and the 2500 ms bound of everyBuiltProviderIsGuardedByTheConfiguredTimeout
        factory = new ProviderFactory(blueprints(sims), metrics, Clock.systemUTC(), 1000);
    }

    @AfterEach
    void tearDown() {
        factory.close();
        sims.close();
    }

    @Test
    void buildCreatesOnlyTheEnabledProvidersAscendingByName() {
        ProviderRegistry registry = factory.build(List.of("walletly", "cardco"));
        assertEquals(List.of("cardco", "walletly"), registry.all().stream().map(PaymentProvider::name).toList());
        assertTrue(registry.find("zenpay").isEmpty());
    }

    @Test
    void availableNamesListsEveryBlueprintAscending() {
        assertEquals(List.of("cardco", "upinet", "walletly", "zenpay"), factory.availableNames());
    }

    @Test
    void anUnknownNameFailsAndTheMessageNamesTheAvailableOnes() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> factory.build(List.of("cardco", "nopay")));
        assertTrue(e.getMessage().contains("nopay"));
        assertTrue(e.getMessage().contains("cardco"));
    }

    @Test
    void aNameListedTwiceIsBuiltOnce() {
        ProviderRegistry registry = factory.build(List.of("cardco", "cardco"));
        assertEquals(1, registry.all().size());
    }

    @Test
    void everyBuiltProviderIsMetered() {
        PaymentProvider cardco = factory.build(List.of("cardco")).find("cardco").orElseThrow();
        ProviderResult r = cardco.charge(ProviderTestSupport.charge("PAY-000001", PaymentMethod.CARD, "tok_card_ok_001"));

        assertEquals(ProviderResult.Outcome.APPROVED, r.outcome());
        Map<String, Long> counters = metrics.snapshot().get("cardco");
        assertEquals(1L, counters.get("calls"));
        assertEquals(1L, counters.get("charges"));
        assertEquals(1L, counters.get("approved"));
    }

    @Test
    void everyBuiltProviderIsGuardedByTheConfiguredTimeout() {
        sims.setMode("cardco", VendorMode.SLOW, 3000);
        PaymentProvider cardco = factory.build(List.of("cardco")).find("cardco").orElseThrow();

        long start = System.nanoTime();
        ProviderResult r = cardco.charge(ProviderTestSupport.charge("PAY-000001", PaymentMethod.CARD, "tok_card_ok_001"));
        long elapsedMs = (System.nanoTime() - start) / 1_000_000L;

        assertEquals(ProviderResult.Outcome.UNKNOWN, r.outcome());
        assertEquals("provider_timeout", r.code());
        assertTrue(elapsedMs < 2500, "took " + elapsedMs + " ms");
        assertEquals(1L, metrics.snapshot().get("cardco").get("unknown")); // the metered decorator sees the guard's answer
    }

    @Test
    void duplicateBlueprintNamesAreRejected() {
        List<ProviderBlueprint> twice = List.of(new CardCoBlueprint(sims), new CardCoBlueprint(sims));
        assertThrows(IllegalArgumentException.class,
                () -> new ProviderFactory(twice, metrics, Clock.systemUTC(), 300));
    }

    @Test
    void aBlueprintWhoseProviderHasAnotherNameIsRejected() {
        ProviderFactory lying = new ProviderFactory(List.of(new LyingBlueprint()), metrics, Clock.systemUTC(), 300);
        try {
            assertThrows(IllegalArgumentException.class, () -> lying.build(List.of("liar")));
        } finally {
            lying.close();
        }
    }

    @Test
    void afterCloseACallIsNotProcessedBecauseTheGuardExecutorIsGone() {
        PaymentProvider cardco = factory.build(List.of("cardco")).find("cardco").orElseThrow();
        factory.close();
        ProviderResult r = cardco.charge(ProviderTestSupport.charge("PAY-000001", PaymentMethod.CARD, "tok_card_ok_001"));
        assertEquals(ProviderResult.Outcome.NOT_PROCESSED, r.outcome());
        assertEquals("provider_closed", r.code());
    }

    @Test
    void aTimeoutBelowOneMillisecondIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProviderFactory(blueprints(sims), metrics, Clock.systemUTC(), 0));
    }
}
`````

## `src/test/java/com/senior/payplay/provider/ProviderRegistryTest.java`

`````java
package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.fee.FlatFee;
import com.senior.payplay.provider.fee.PercentFee;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProviderRegistryTest {

    private final FakeProvider cardco = new FakeProvider("cardco", Set.of(PaymentMethod.CARD), new PercentFee(200));
    private final FakeProvider upinet = new FakeProvider("upinet", Set.of(PaymentMethod.UPI), new FlatFee(0));
    private final FakeProvider zenpay = new FakeProvider("zenpay", Set.of(PaymentMethod.CARD), new FlatFee(1000));

    private static List<String> names(List<PaymentProvider> providers) {
        return providers.stream().map(PaymentProvider::name).toList();
    }

    @Test
    void allIsAscendingByNameWhateverTheInputOrder() {
        ProviderRegistry registry = new ProviderRegistry(List.of(zenpay, upinet, cardco));
        assertEquals(List.of("cardco", "upinet", "zenpay"), names(registry.all()));
    }

    @Test
    void findAnswersByExactNameOrEmpty() {
        ProviderRegistry registry = new ProviderRegistry(List.of(cardco, upinet));
        assertEquals("cardco", registry.find("cardco").orElseThrow().name());
        assertTrue(registry.find("zenpay").isEmpty());
        assertTrue(registry.find("CARDCO").isEmpty());
        assertTrue(registry.find(null).isEmpty());
    }

    @Test
    void supportingListsTheCapableProvidersAscendingByName() {
        ProviderRegistry registry = new ProviderRegistry(List.of(zenpay, upinet, cardco));
        assertEquals(List.of("cardco", "zenpay"), names(registry.supporting(PaymentMethod.CARD)));
        assertEquals(List.of("upinet"), names(registry.supporting(PaymentMethod.UPI)));
        assertTrue(registry.supporting(PaymentMethod.WALLET).isEmpty());
    }

    @Test
    void duplicateProviderNamesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ProviderRegistry(List.of(cardco, cardco)));
    }

    @Test
    void theListsAreUnmodifiable() {
        ProviderRegistry registry = new ProviderRegistry(List.of(cardco));
        assertThrows(UnsupportedOperationException.class, () -> registry.all().add(upinet));
    }
}
`````

## `src/test/java/com/senior/payplay/provider/ProviderTestSupport.java`

`````java
package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.provider.vendor.VendorSimulators;
import com.senior.payplay.provider.vendor.VendorSnapshot;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Helpers shared by the provider tests: bounded polling (never a fixed sleep to wait for another thread), a charge
 * factory, a vendor snapshot lookup, and a tiny "run a blocking vendor call on its own thread" harness.
 */
public final class ProviderTestSupport {

    private ProviderTestSupport() {
    }

    /** Polls every 10 ms until the condition holds or the timeout passes. */
    public static boolean until(BooleanSupplier condition, long timeoutMs) {
        long deadline = System.nanoTime() + timeoutMs * 1_000_000L;
        while (true) {
            if (condition.getAsBoolean()) {
                return true;
            }
            if (System.nanoTime() >= deadline) {
                return false;
            }
            try {
                Thread.sleep(10); // polling interval, the wait is bounded by the deadline above
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return condition.getAsBoolean();
            }
        }
    }

    public static void awaitTrue(String what, BooleanSupplier condition, long timeoutMs) {
        assertTrue(until(condition, timeoutMs), "timed out waiting for: " + what);
    }

    public static VendorSnapshot snapshot(VendorSimulators simulators, String vendor) {
        return simulators.snapshots().stream().filter(s -> s.name().equals(vendor)).findFirst()
                .orElseGet(() -> fail("no snapshot for " + vendor));
    }

    public static ProviderCharge charge(String merchantRef, PaymentMethod method, String instrument) {
        return ProviderCharge.builder().merchantRef(merchantRef).amount(99900).currency("INR")
                .method(method).instrument(instrument).build();
    }

    /** A vendor call running on its own daemon thread, so a test can watch it sleep and interrupt it. */
    public static final class Call<T> {
        private final Thread thread;
        private volatile T result;
        private volatile Throwable error;
        private volatile boolean interruptedAtEnd;

        private Call(Supplier<T> body) {
            this.thread = new Thread(() -> {
                try {
                    result = body.get();
                } catch (Throwable t) {
                    error = t;
                } finally {
                    interruptedAtEnd = Thread.currentThread().isInterrupted();
                }
            }, "test-vendor-call");
            this.thread.setDaemon(true);
        }

        public static <T> Call<T> start(Supplier<T> body) {
            Call<T> call = new Call<>(body);
            call.thread.start();
            return call;
        }

        /** True once the thread sits in Thread.sleep (TIMED_WAITING) within the timeout. */
        public boolean awaitSleeping(long timeoutMs) {
            return until(() -> thread.getState() == Thread.State.TIMED_WAITING, timeoutMs);
        }

        public void interrupt() {
            thread.interrupt();
        }

        /** True when the thread ended within the timeout. */
        public boolean awaitDone(long timeoutMs) {
            return until(() -> !thread.isAlive(), timeoutMs);
        }

        public T result() {
            return result;
        }

        public Throwable error() {
            return error;
        }

        /** The interrupt flag of the call's thread when its body ended (true: the vendor restored it). */
        public boolean interruptedAtEnd() {
            return interruptedAtEnd;
        }
    }
}
`````

## `src/test/java/com/senior/payplay/provider/UpiNetAdapterContractTest.java`

`````java
package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.ProviderResult;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The contract for UpiNet: asynchronous (ACCEPTED_PENDING then a webhook), idempotent, no timeout keywords. */
class UpiNetAdapterContractTest extends ProviderContractTest {

    @Override
    protected String providerName() {
        return "upinet";
    }

    @Override
    protected PaymentMethod method() {
        return PaymentMethod.UPI;
    }

    @Override
    protected String okInstrument() {
        return "ok001@payplay";
    }

    @Override
    protected String declineInstrument() {
        return "fail001@payplay";
    }

    @Override
    protected boolean asynchronous() {
        return true;
    }

    @Override
    protected boolean idempotentByMerchantRef() {
        return true;
    }

    @Test
    void theConfirmationIsDeliveredToTheEmitterAfterTheChargeWasAccepted() {
        String ref = nextRef();
        ProviderResult r = chargeWith(ref, okInstrument());
        assertEquals(ProviderResult.Outcome.ACCEPTED_PENDING, r.outcome());

        ProviderTestSupport.awaitTrue("webhook emission", () -> emitter.size() == 1, 5000);
        assertTrue(emitter.bodies().get(0).contains("\"merchantRef\":\"" + ref + "\""));
        assertTrue(emitter.bodies().get(0).contains("payment.succeeded"));
    }

    @Test
    void aLostCallbackLeavesTheChargePendingButTheVendorLedgerHasTheMoney() {
        String ref = nextRef();
        ProviderResult r = chargeWith(ref, "never001@payplay");
        assertEquals(ProviderResult.Outcome.ACCEPTED_PENDING, r.outcome());
        // no webhook will ever come, but a status query (reconciliation) finds the approved charge at once
        assertEquals(ProviderResult.Outcome.APPROVED, provider.queryStatus(ref).outcome());
        assertEquals(0, emitter.size());
    }
}
`````

## `src/test/java/com/senior/payplay/provider/WalletlyAdapterContractTest.java`

`````java
package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.ProviderResult;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The contract for Walletly: synchronous and NOT idempotent. The only expectation that differs from the other adapters is
 * the idempotency one, and it is stated in {@link #idempotentByMerchantRef()}: Liskov holds because the difference is part
 * of the declared contract, not a surprise.
 */
class WalletlyAdapterContractTest extends ProviderContractTest {

    @Override
    protected String providerName() {
        return "walletly";
    }

    @Override
    protected PaymentMethod method() {
        return PaymentMethod.WALLET;
    }

    @Override
    protected String okInstrument() {
        return "wal_ok_001";
    }

    @Override
    protected String declineInstrument() {
        return "wal_low_001";
    }

    @Override
    protected boolean asynchronous() {
        return false;
    }

    @Override
    protected boolean idempotentByMerchantRef() {
        return false;
    }

    @Override
    protected Optional<String> timeoutInstrument() {
        return Optional.of("wal_timeout_001");
    }

    @Override
    protected Optional<String> lateInstrument() {
        return Optional.of("wal_late_001");
    }

    @Test
    void theDeclineCodeIsInsufficientBalanceAndTheFeeIsOnePercent() {
        ProviderResult r = chargeWith(nextRef(), declineInstrument());
        assertEquals("insufficient_balance", r.code());
        assertEquals(999, provider.capabilities().fee().feeFor(99900));
    }
}
`````

## `src/test/java/com/senior/payplay/provider/ZenPayAdapterContractTest.java`

`````java
package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The contract for ZenPay, the "new provider": same card grammar as CardCo, but a flat fee and its own vendor types. */
class ZenPayAdapterContractTest extends ProviderContractTest {

    @Override
    protected String providerName() {
        return "zenpay";
    }

    @Override
    protected PaymentMethod method() {
        return PaymentMethod.CARD;
    }

    @Override
    protected String okInstrument() {
        return "tok_card_ok_001";
    }

    @Override
    protected String declineInstrument() {
        return "tok_card_decline_001";
    }

    @Override
    protected boolean asynchronous() {
        return false;
    }

    @Override
    protected boolean idempotentByMerchantRef() {
        return true;
    }

    @Override
    protected Optional<String> timeoutInstrument() {
        return Optional.of("tok_card_timeout_001");
    }

    @Override
    protected Optional<String> lateInstrument() {
        return Optional.of("tok_card_late_001");
    }

    @Test
    void theFeeIsAFlatThousandMinorUnitsWhateverTheAmount() {
        assertEquals(1000, provider.capabilities().fee().feeFor(99900));
        assertEquals(1000, provider.capabilities().fee().feeFor(4950));
    }
}
`````

## `src/test/java/com/senior/payplay/provider/decorator/MeteredProviderTest.java`

`````java
package com.senior.payplay.provider.decorator;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.port.ProviderCapabilities;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;
import com.senior.payplay.provider.ProviderTestSupport;
import com.senior.payplay.provider.fee.FlatFee;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MeteredProviderTest {

    /** Hand-written fake: answers whatever the test put in {@code next}, or throws when {@code failure} is set. */
    private static final class ScriptedProvider implements PaymentProvider {
        private final String name;
        volatile ProviderResult next = ProviderResult.approved("ref");
        volatile RuntimeException failure;

        ScriptedProvider(String name) {
            this.name = name;
        }

        @Override
        public String name() {
            return name;
        }

        @Override
        public ProviderCapabilities capabilities() {
            return new ProviderCapabilities(Set.of(PaymentMethod.CARD), false, new FlatFee(0));
        }

        @Override
        public ProviderResult charge(ProviderCharge charge) {
            return answer();
        }

        @Override
        public ProviderResult refund(ProviderRefund refund) {
            return answer();
        }

        @Override
        public ProviderResult queryStatus(String merchantRef) {
            return answer();
        }

        private ProviderResult answer() {
            if (failure != null) {
                throw failure;
            }
            return next;
        }
    }

    private static final ProviderCharge CHARGE =
            ProviderTestSupport.charge("PAY-000001", PaymentMethod.CARD, "tok_card_ok_001");

    @Test
    void everyCallAndItsOutcomeAreCounted() {
        ProviderMetrics metrics = new ProviderMetrics();
        ScriptedProvider scripted = new ScriptedProvider("cardco");
        MeteredProvider metered = new MeteredProvider(scripted, metrics);

        scripted.next = ProviderResult.approved("a");
        metered.charge(CHARGE);
        scripted.next = ProviderResult.declined("insufficient_funds", "no");
        metered.charge(CHARGE);
        scripted.next = ProviderResult.pending("p");
        metered.charge(CHARGE);
        scripted.next = ProviderResult.notProcessed("provider_down", "down");
        metered.refund(new ProviderRefund("PAY-000001", "RFD-000001", 100));
        scripted.next = ProviderResult.unknown("provider_timeout", "slow");
        metered.queryStatus("PAY-000001");

        Map<String, Long> c = metrics.snapshot().get("cardco");
        assertEquals(5L, c.get("calls"));
        assertEquals(1L, c.get("approved"));
        assertEquals(1L, c.get("declined"));
        assertEquals(1L, c.get("pending"));
        assertEquals(1L, c.get("notProcessed"));
        assertEquals(1L, c.get("unknown"));
        assertEquals(3L, c.get("charges"));
        assertEquals(1L, c.get("refunds"));
        assertEquals(1L, c.get("queries"));
    }

    @Test
    void theResultAndTheNameAreDelegatedUnchanged() {
        ScriptedProvider scripted = new ScriptedProvider("cardco");
        MeteredProvider metered = new MeteredProvider(scripted, new ProviderMetrics());

        assertSame(scripted.next, metered.charge(CHARGE));
        assertEquals("cardco", metered.name());
        assertEquals(scripted.capabilities(), metered.capabilities());
    }

    @Test
    void anExceptionIsCountedAsUnknownAndRethrown() {
        ProviderMetrics metrics = new ProviderMetrics();
        ScriptedProvider scripted = new ScriptedProvider("cardco");
        scripted.failure = new IllegalStateException("boom");
        MeteredProvider metered = new MeteredProvider(scripted, metrics);

        assertThrows(IllegalStateException.class, () -> metered.charge(CHARGE));

        Map<String, Long> c = metrics.snapshot().get("cardco");
        assertEquals(1L, c.get("calls"));
        assertEquals(1L, c.get("unknown"));
        assertEquals(1L, c.get("charges"));
    }

    @Test
    void everyProviderHasItsOwnCounters() {
        ProviderMetrics metrics = new ProviderMetrics();
        new MeteredProvider(new ScriptedProvider("cardco"), metrics).charge(CHARGE);
        new MeteredProvider(new ScriptedProvider("walletly"), metrics).charge(CHARGE);
        new MeteredProvider(new ScriptedProvider("walletly"), metrics).charge(CHARGE);

        assertEquals(1L, metrics.snapshot().get("cardco").get("calls"));
        assertEquals(2L, metrics.snapshot().get("walletly").get("calls"));
    }
}
`````

## `src/test/java/com/senior/payplay/provider/decorator/ProviderMetricsTest.java`

`````java
package com.senior.payplay.provider.decorator;

import com.senior.payplay.port.ProviderResult.Outcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProviderMetricsTest {

    @Test
    void theSnapshotHasAllNineCountersInTheDocumentedOrderAndProvidersAscending() {
        ProviderMetrics metrics = new ProviderMetrics();
        metrics.record("walletly", ProviderMetrics.OP_CHARGE, Outcome.APPROVED, 10);
        metrics.record("cardco", ProviderMetrics.OP_CHARGE, Outcome.DECLINED, 10);

        Map<String, Map<String, Long>> snapshot = metrics.snapshot();

        assertEquals(List.of("cardco", "walletly"), List.copyOf(snapshot.keySet()));
        assertEquals(List.of("calls", "approved", "declined", "pending", "notProcessed", "unknown",
                "charges", "refunds", "queries"), List.copyOf(snapshot.get("cardco").keySet()));
    }

    @Test
    void anUnknownOperationCountsOnlyTheCallAndItsOutcome() {
        ProviderMetrics metrics = new ProviderMetrics();
        metrics.record("cardco", "other", Outcome.APPROVED, 1);

        Map<String, Long> c = metrics.snapshot().get("cardco");
        assertEquals(1L, c.get("calls"));
        assertEquals(1L, c.get("approved"));
        assertEquals(0L, c.get("charges"));
        assertEquals(0L, c.get("refunds"));
        assertEquals(0L, c.get("queries"));
    }

    @Test
    void resetClearsEveryCounter() {
        ProviderMetrics metrics = new ProviderMetrics();
        metrics.record("cardco", ProviderMetrics.OP_QUERY, Outcome.UNKNOWN, 1);
        metrics.reset();
        assertTrue(metrics.snapshot().isEmpty());
    }

    @Test
    @Timeout(30)
    void concurrentRecordsAreAllCounted() throws Exception {
        ProviderMetrics metrics = new ProviderMetrics();
        int threads = 8;
        int perThread = 5000;
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Future<Void>> futures = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    for (int i = 0; i < perThread; i++) {
                        metrics.record("cardco", ProviderMetrics.OP_CHARGE, Outcome.APPROVED, 1);
                    }
                    return null;
                }));
            }
            start.countDown();
            for (Future<Void> f : futures) {
                f.get(25, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }
        Map<String, Long> c = metrics.snapshot().get("cardco");
        assertEquals((long) threads * perThread, c.get("calls"));
        assertEquals((long) threads * perThread, c.get("approved"));
        assertEquals((long) threads * perThread, c.get("charges"));
    }

    @Test
    @Timeout(30)
    void aReaderNeverSeesMoreCallsThanOutcomes() throws Exception {
        ProviderMetrics metrics = new ProviderMetrics();
        AtomicBoolean stop = new AtomicBoolean();
        AtomicInteger violations = new AtomicInteger();
        CountDownLatch writing = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(3);
        try {
            List<Future<Void>> writers = new ArrayList<>();
            for (int t = 0; t < 2; t++) {
                writers.add(pool.submit(() -> {
                    writing.countDown();
                    while (!stop.get()) {
                        metrics.record("cardco", ProviderMetrics.OP_CHARGE, Outcome.APPROVED, 1);
                    }
                    return null;
                }));
            }
            Future<Void> reader = pool.submit(() -> {
                writing.await();
                for (int i = 0; i < 20_000; i++) {
                    Map<String, Long> c = metrics.snapshot().get("cardco");
                    // calls is incremented last and read first, so approved and charges can only be ahead of it
                    if (c != null && (c.get("calls") > c.get("approved") || c.get("calls") > c.get("charges"))) {
                        violations.incrementAndGet();
                    }
                }
                return null;
            });
            reader.get(25, TimeUnit.SECONDS);
            stop.set(true);
            for (Future<Void> w : writers) {
                w.get(5, TimeUnit.SECONDS);
            }
        } finally {
            stop.set(true);
            pool.shutdownNow();
        }
        assertEquals(0, violations.get());
    }
}
`````

## `src/test/java/com/senior/payplay/provider/decorator/TimeoutGuardProviderTest.java`

`````java
package com.senior.payplay.provider.decorator;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.port.ProviderCapabilities;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;
import com.senior.payplay.provider.FakeProvider;
import com.senior.payplay.provider.ProviderTestSupport;
import com.senior.payplay.provider.fee.FlatFee;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(30)
class TimeoutGuardProviderTest {

    /** Hand-written fake: every call blocks (like a hung vendor) and records that it was interrupted. */
    private static final class BlockingProvider implements PaymentProvider {
        final CountDownLatch entered = new CountDownLatch(1);
        final CountDownLatch interrupted = new CountDownLatch(1);

        @Override
        public String name() {
            return "blocking";
        }

        @Override
        public ProviderCapabilities capabilities() {
            return new ProviderCapabilities(Set.of(PaymentMethod.CARD), false, new FlatFee(0));
        }

        @Override
        public ProviderResult charge(ProviderCharge charge) {
            return block();
        }

        @Override
        public ProviderResult refund(ProviderRefund refund) {
            return block();
        }

        @Override
        public ProviderResult queryStatus(String merchantRef) {
            return block();
        }

        private ProviderResult block() {
            entered.countDown();
            try {
                Thread.sleep(10_000); // the delay IS the thing under test: it must be cut short by the interrupt
                return ProviderResult.approved("too-late");
            } catch (InterruptedException e) {
                interrupted.countDown();
                Thread.currentThread().interrupt();
                return ProviderResult.notProcessed("aborted", "aborted");
            }
        }
    }

    /** A provider with a bug: it throws instead of translating. */
    private static final class BuggyProvider implements PaymentProvider {
        @Override
        public String name() {
            return "buggy";
        }

        @Override
        public ProviderCapabilities capabilities() {
            return new ProviderCapabilities(Set.of(PaymentMethod.CARD), false, new FlatFee(0));
        }

        @Override
        public ProviderResult charge(ProviderCharge charge) {
            throw new IllegalStateException("boom");
        }

        @Override
        public ProviderResult refund(ProviderRefund refund) {
            throw new IllegalStateException("boom");
        }

        @Override
        public ProviderResult queryStatus(String merchantRef) {
            throw new IllegalStateException("boom");
        }
    }

    private static final ProviderCharge CHARGE =
            ProviderTestSupport.charge("PAY-000001", PaymentMethod.CARD, "tok_card_ok_001");

    private ExecutorService executor;

    @BeforeEach
    void setUp() {
        executor = Executors.newVirtualThreadPerTaskExecutor();
    }

    @AfterEach
    void tearDown() {
        executor.shutdownNow();
    }

    @Test
    void aFastCallPassesThroughUnchangedAndNameAndCapabilitiesAreDelegated() {
        FakeProvider fake = new FakeProvider("fake", Set.of(PaymentMethod.CARD), new FlatFee(7));
        TimeoutGuardProvider guard = new TimeoutGuardProvider(fake, executor, 2000);

        ProviderResult r = guard.charge(CHARGE);

        assertEquals(ProviderResult.Outcome.APPROVED, r.outcome());
        assertEquals("fake-PAY-000001", r.vendorRef());
        assertEquals("fake", guard.name());
        assertEquals(fake.capabilities(), guard.capabilities());
        assertEquals(1, fake.charges());
    }

    @Test
    void aHangingChargeIsUnknownProviderTimeoutNearTheBound() throws InterruptedException {
        BlockingProvider blocking = new BlockingProvider();
        TimeoutGuardProvider guard = new TimeoutGuardProvider(blocking, executor, 200);

        long start = System.nanoTime();
        ProviderResult r = guard.charge(CHARGE);
        long elapsedMs = (System.nanoTime() - start) / 1_000_000L;

        assertTrue(blocking.entered.await(2, TimeUnit.SECONDS), "the vendor call must have started");
        assertEquals(ProviderResult.Outcome.UNKNOWN, r.outcome());
        assertEquals("provider_timeout", r.code());
        assertTrue(elapsedMs >= 150, "must wait for the bound, took " + elapsedMs + " ms"); // lower bound
        assertTrue(elapsedMs < 3000, "must not wait for the vendor, took " + elapsedMs + " ms");
    }

    @Test
    void theTimeoutInterruptsTheVendorThread() throws InterruptedException {
        BlockingProvider blocking = new BlockingProvider();
        TimeoutGuardProvider guard = new TimeoutGuardProvider(blocking, executor, 200);

        guard.charge(CHARGE);

        assertTrue(blocking.interrupted.await(3, TimeUnit.SECONDS), "cancel(true) must interrupt the vendor's sleep");
    }

    @Test
    void refundAndStatusQueryAreGuardedToo() {
        TimeoutGuardProvider guard = new TimeoutGuardProvider(new BlockingProvider(), executor, 200);

        ProviderResult refund = guard.refund(new ProviderRefund("PAY-000001", "RFD-000001", 100));
        ProviderResult query = guard.queryStatus("PAY-000001");

        assertEquals(ProviderResult.Outcome.UNKNOWN, refund.outcome());
        assertEquals("provider_timeout", refund.code());
        assertEquals(ProviderResult.Outcome.UNKNOWN, query.outcome());
        assertEquals("provider_timeout", query.code());
    }

    @Test
    void aBugInTheDelegateIsRethrownNotTurnedIntoAResult() {
        TimeoutGuardProvider guard = new TimeoutGuardProvider(new BuggyProvider(), executor, 2000);
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> guard.charge(CHARGE));
        assertEquals("boom", e.getMessage());
    }

    @Test
    void aClosedExecutorGivesNotProcessed() {
        TimeoutGuardProvider guard = new TimeoutGuardProvider(
                new FakeProvider("fake", Set.of(PaymentMethod.CARD), new FlatFee(0)), executor, 2000);
        executor.shutdown();

        ProviderResult r = guard.charge(CHARGE);

        assertEquals(ProviderResult.Outcome.NOT_PROCESSED, r.outcome());
        assertEquals("provider_closed", r.code());
    }

    @Test
    void aCallersInterruptIsRestoredAndAnswersUnknownInterrupted() {
        TimeoutGuardProvider guard = new TimeoutGuardProvider(new BlockingProvider(), executor, 5000);

        Thread.currentThread().interrupt();
        ProviderResult r;
        boolean flagStillSet;
        try {
            r = guard.charge(CHARGE);
        } finally {
            flagStillSet = Thread.interrupted(); // reads and clears, so the test thread stays clean for later tests
        }

        assertEquals(ProviderResult.Outcome.UNKNOWN, r.outcome());
        assertEquals("provider_interrupted", r.code());
        assertTrue(flagStillSet, "the guard must restore the interrupt flag, not swallow it");
    }
}
`````

## `src/test/java/com/senior/payplay/provider/fee/FeePolicyTest.java`

`````java
package com.senior.payplay.provider.fee;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FeePolicyTest {

    @Test
    void twoPercentOfOrderO1IsNineteenNinetyEight() {
        assertEquals(1998, new PercentFee(200).feeFor(99900));
    }

    @Test
    void onePercentOfOrderO1IsNineNinetyNine() {
        assertEquals(999, new PercentFee(100).feeFor(99900));
    }

    @Test
    void percentFeeRoundsDown() {
        assertEquals(0, new PercentFee(200).feeFor(49));   // 0.98 -> 0
        assertEquals(1, new PercentFee(200).feeFor(50));   // exactly 1
        assertEquals(99, new PercentFee(200).feeFor(4950)); // order O3
        assertEquals(0, new PercentFee(0).feeFor(99900));
    }

    @Test
    void flatFeeIgnoresTheAmount() {
        assertEquals(1000, new FlatFee(1000).feeFor(99900));
        assertEquals(1000, new FlatFee(1000).feeFor(1));
        assertEquals(0, new FlatFee(0).feeFor(99900));
    }

    @Test
    void invalidParametersAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new FlatFee(-1));
        assertThrows(IllegalArgumentException.class, () -> new PercentFee(-1));
        assertThrows(IllegalArgumentException.class, () -> new PercentFee(10_001));
    }

    @Test
    void descriptionsAreHumanReadable() {
        assertEquals("2.00 percent of the amount", new PercentFee(200).description());
        assertEquals("1.00 percent of the amount", new PercentFee(100).description());
        assertEquals("0.05 percent of the amount", new PercentFee(5).description());
        assertEquals("flat 1000 minor units", new FlatFee(1000).description());
    }
}
`````

## `src/test/java/com/senior/payplay/provider/routing/RoutingStrategiesTest.java`

`````java
package com.senior.payplay.provider.routing;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.FakeProvider;
import com.senior.payplay.provider.ProviderRegistry;
import com.senior.payplay.provider.fee.FlatFee;
import com.senior.payplay.provider.fee.PercentFee;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoutingStrategiesTest {

    private final FakeProvider cardco = new FakeProvider("cardco", Set.of(PaymentMethod.CARD), new PercentFee(200));
    private final FakeProvider upinet = new FakeProvider("upinet", Set.of(PaymentMethod.UPI), new FlatFee(0));
    private final FakeProvider walletly = new FakeProvider("walletly", Set.of(PaymentMethod.WALLET), new PercentFee(100));
    private final FakeProvider zenpay = new FakeProvider("zenpay", Set.of(PaymentMethod.CARD), new FlatFee(1000));

    /** Deliberately handed over unordered: the registry sorts. */
    private ProviderRegistry withZenPay() {
        return new ProviderRegistry(List.of(zenpay, walletly, cardco, upinet));
    }

    private ProviderRegistry withoutZenPay() {
        return new ProviderRegistry(List.of(walletly, cardco, upinet));
    }

    private static RoutingRequest request(PaymentMethod method, long amount) {
        return new RoutingRequest(method, amount, Optional.empty());
    }

    private static RoutingRequest hinted(PaymentMethod method, long amount, String hint) {
        return new RoutingRequest(method, amount, Optional.of(hint));
    }

    private static List<String> names(List<PaymentProvider> providers) {
        return providers.stream().map(PaymentProvider::name).toList();
    }

    @Test
    void byMethodPicksTheFirstCapableProviderByNameEvenWhenAnotherIsCheaper() {
        RoutingStrategy routing = new ByMethodRouting(withZenPay());
        assertEquals(List.of("cardco"), names(routing.route(request(PaymentMethod.CARD, 99900))));
    }

    @Test
    void byMethodRoutesEveryMethodToItsProvider() {
        RoutingStrategy routing = new ByMethodRouting(withZenPay());
        assertEquals(List.of("upinet"), names(routing.route(request(PaymentMethod.UPI, 99900))));
        assertEquals(List.of("walletly"), names(routing.route(request(PaymentMethod.WALLET, 99900))));
    }

    @Test
    void failoverListsEveryCapableProviderAscendingByName() {
        RoutingStrategy routing = new FailoverRouting(withZenPay());
        assertEquals(List.of("cardco", "zenpay"), names(routing.route(request(PaymentMethod.CARD, 99900))));
        assertEquals(List.of("upinet"), names(routing.route(request(PaymentMethod.UPI, 99900))));
        assertEquals(List.of("cardco"), names(new FailoverRouting(withoutZenPay()).route(request(PaymentMethod.CARD, 99900))));
    }

    @Test
    void lowestFeePicksZenpayForOrderO1WhenItIsEnabled() {
        // cardco 2 percent of 99900 = 1998, zenpay flat 1000
        RoutingStrategy routing = new LowestFeeRouting(withZenPay());
        assertEquals(List.of("zenpay"), names(routing.route(request(PaymentMethod.CARD, 99900))));
    }

    @Test
    void lowestFeeStaysWithCardcoWhenZenpayIsNotEnabled() {
        RoutingStrategy routing = new LowestFeeRouting(withoutZenPay());
        assertEquals(List.of("cardco"), names(routing.route(request(PaymentMethod.CARD, 99900))));
    }

    @Test
    void lowestFeeDependsOnTheAmount() {
        // order O3: cardco 99, zenpay flat 1000 -> cardco is cheaper
        RoutingStrategy routing = new LowestFeeRouting(withZenPay());
        assertEquals(List.of("cardco"), names(routing.route(request(PaymentMethod.CARD, 4950))));
    }

    @Test
    void lowestFeeTiesGoToTheFirstNameAscending() {
        FakeProvider beta = new FakeProvider("beta", Set.of(PaymentMethod.CARD), new FlatFee(500));
        FakeProvider alpha = new FakeProvider("alpha", Set.of(PaymentMethod.CARD), new FlatFee(500));
        RoutingStrategy routing = new LowestFeeRouting(new ProviderRegistry(List.of(beta, alpha)));
        assertEquals(List.of("alpha"), names(routing.route(request(PaymentMethod.CARD, 99900))));
    }

    @Test
    void aProviderHintWinsInEveryModeAndIsAlone() {
        SwitchableRouting routing = new SwitchableRouting(withZenPay(), RoutingMode.BY_METHOD);
        for (RoutingMode mode : RoutingMode.values()) {
            routing.setMode(mode);
            assertEquals(List.of("zenpay"), names(routing.route(hinted(PaymentMethod.CARD, 99900, "zenpay"))), mode.name());
            assertEquals(List.of("cardco"), names(routing.route(hinted(PaymentMethod.CARD, 99900, "cardco"))), mode.name());
        }
    }

    @Test
    void anUnknownHintGivesNoCandidatesInEveryMode() {
        SwitchableRouting routing = new SwitchableRouting(withoutZenPay(), RoutingMode.BY_METHOD);
        for (RoutingMode mode : RoutingMode.values()) {
            routing.setMode(mode);
            assertTrue(routing.route(hinted(PaymentMethod.CARD, 99900, "zenpay")).isEmpty(), mode.name());
        }
    }

    @Test
    void aMethodNobodyServesGivesAnEmptyListInEveryMode() {
        ProviderRegistry noUpi = new ProviderRegistry(List.of(cardco, walletly));
        SwitchableRouting routing = new SwitchableRouting(noUpi, RoutingMode.BY_METHOD);
        for (RoutingMode mode : RoutingMode.values()) {
            routing.setMode(mode);
            assertTrue(routing.route(request(PaymentMethod.UPI, 99900)).isEmpty(), mode.name());
        }
    }

    @Test
    void switchableRoutingStartsInItsInitialModeAndSwitchesAtRuntime() {
        SwitchableRouting routing = new SwitchableRouting(withZenPay(), RoutingMode.BY_METHOD);
        assertEquals(RoutingMode.BY_METHOD, routing.mode());
        assertEquals(List.of("cardco"), names(routing.route(request(PaymentMethod.CARD, 99900))));

        routing.setMode(RoutingMode.FAILOVER);
        assertEquals(RoutingMode.FAILOVER, routing.mode());
        assertEquals(List.of("cardco", "zenpay"), names(routing.route(request(PaymentMethod.CARD, 99900))));

        routing.setMode(RoutingMode.LOWEST_FEE);
        assertEquals(List.of("zenpay"), names(routing.route(request(PaymentMethod.CARD, 99900))));
    }

    @Test
    void switchableRoutingRejectsNullArguments() {
        SwitchableRouting routing = new SwitchableRouting(withZenPay(), RoutingMode.BY_METHOD);
        assertThrows(NullPointerException.class, () -> routing.setMode(null));
        assertThrows(NullPointerException.class, () -> new SwitchableRouting(withZenPay(), null));
    }

    @Test
    void routingModeParsesExactUpperCaseNamesOnly() {
        assertEquals(Optional.of(RoutingMode.FAILOVER), RoutingMode.parse("FAILOVER"));
        assertEquals(Optional.of(RoutingMode.BY_METHOD), RoutingMode.parse("BY_METHOD"));
        assertEquals(Optional.of(RoutingMode.LOWEST_FEE), RoutingMode.parse("LOWEST_FEE"));
        assertTrue(RoutingMode.parse("failover").isEmpty());
        assertTrue(RoutingMode.parse("").isEmpty());
        assertTrue(RoutingMode.parse(null).isEmpty());
    }

    @Test
    @Timeout(30)
    void switchingModesWhileRoutingNeverYieldsAMixedOrFailingAnswer() throws Exception {
        SwitchableRouting routing = new SwitchableRouting(withZenPay(), RoutingMode.BY_METHOD);
        int routerThreads = 4;
        int iterations = 20_000;
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger bad = new AtomicInteger();
        AtomicBoolean stop = new AtomicBoolean();
        ExecutorService pool = Executors.newFixedThreadPool(routerThreads + 1);
        try {
            List<Future<Void>> routers = new ArrayList<>();
            Future<Void> switcher = pool.submit(() -> {
                start.await();
                RoutingMode[] modes = RoutingMode.values();
                int i = 0;
                while (!stop.get()) {
                    routing.setMode(modes[i++ % modes.length]);
                }
                return null;
            });
            for (int t = 0; t < routerThreads; t++) {
                routers.add(pool.submit(() -> {
                    start.await();
                    for (int i = 0; i < iterations; i++) {
                        List<String> answer = names(routing.route(request(PaymentMethod.CARD, 99900)));
                        boolean valid = answer.equals(List.of("cardco"))
                                || answer.equals(List.of("cardco", "zenpay"))
                                || answer.equals(List.of("zenpay"));
                        if (!valid) {
                            bad.incrementAndGet();
                        }
                    }
                    return null;
                }));
            }
            start.countDown();
            for (Future<Void> router : routers) {
                router.get(25, TimeUnit.SECONDS);
            }
            stop.set(true);
            switcher.get(5, TimeUnit.SECONDS);
        } finally {
            stop.set(true);
            pool.shutdownNow();
        }
        assertEquals(0, bad.get());
    }
}
`````

## `src/test/java/com/senior/payplay/provider/vendor/CardCoClientTest.java`

`````java
package com.senior.payplay.provider.vendor;

import com.senior.payplay.provider.CapturingEmitter;
import com.senior.payplay.provider.ProviderTestSupport;
import com.senior.payplay.provider.ProviderTestSupport.Call;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardCoClientTest {

    private VendorSimulators sims;
    private CardCoClient client;

    @BeforeEach
    void setUp() {
        sims = new VendorSimulators(new CapturingEmitter());
        client = sims.cardCo();
    }

    @AfterEach
    void tearDown() {
        sims.close();
    }

    private static CardCoRequest request(String ref, String keyword) {
        return new CardCoRequest(ref, 99900, "INR", "tok_card_" + keyword + "_001");
    }

    private VendorSnapshot snap() {
        return ProviderTestSupport.snapshot(sims, "cardco");
    }

    @Test
    void okApprovesAndRecordsTheCharge() {
        CardCoResponse r = client.authorizeAndCapture(request("PAY-000001", "ok"));
        assertEquals("00", r.code());
        assertFalse(r.authId().isEmpty());
        assertEquals(1, snap().charges());
        assertEquals(99900, snap().chargedTotal());
        assertEquals("00", client.lookup("PAY-000001").code());
    }

    @Test
    void declineAnswers51WithInsufficientFundsAndChargesNothing() {
        CardCoResponse r = client.authorizeAndCapture(request("PAY-000001", "decline"));
        assertEquals("51", r.code());
        assertEquals("insufficient_funds", r.reason());
        assertEquals(0, snap().charges());
        assertEquals("51", client.lookup("PAY-000001").code()); // CardCo records declines
    }

    @Test
    void errorThrowsItsOwnExceptionBeforeRecording() {
        assertThrows(CardCoUnavailableException.class, () -> client.authorizeAndCapture(request("PAY-000001", "error")));
        assertEquals(0, snap().charges());
        assertEquals("25", client.lookup("PAY-000001").code());
    }

    @Test
    void aSecondCallWithTheSameReferenceIsDeduplicated() {
        CardCoResponse first = client.authorizeAndCapture(request("PAY-000001", "ok"));
        CardCoResponse second = client.authorizeAndCapture(request("PAY-000001", "ok"));
        assertEquals(first, second);
        assertEquals(1, snap().charges());
        assertEquals(1, snap().uniqueMerchantRefs());
    }

    @Test
    @Timeout(20)
    void timeoutSleepsRecordsNothingAndAbortsOnInterrupt() {
        Call<CardCoResponse> call = Call.start(() -> client.authorizeAndCapture(request("PAY-000001", "timeout")));
        assertTrue(call.awaitSleeping(3000), "the vendor must be sleeping");
        call.interrupt();
        assertTrue(call.awaitDone(3000), "an interrupt must end the vendor call");
        assertTrue(call.error() instanceof CardCoUnavailableException, "an aborted call throws");
        assertTrue(call.interruptedAtEnd(), "the interrupt flag must be restored, not swallowed");
        assertEquals(0, snap().charges());
        assertEquals("25", client.lookup("PAY-000001").code());
    }

    @Test
    @Timeout(20)
    void lateRecordsTheChargeBeforeSleepingSoALaterQueryFindsIt() {
        Call<CardCoResponse> call = Call.start(() -> client.authorizeAndCapture(request("PAY-000001", "late")));
        assertTrue(call.awaitSleeping(3000), "the vendor must be sleeping");
        assertEquals(1, snap().charges()); // recorded although the answer has not been given yet
        assertEquals("00", client.lookup("PAY-000001").code());
        call.interrupt(); // the caller gave up
        assertTrue(call.awaitDone(3000));
        assertNull(call.error());
        assertNotNull(call.result());
        assertEquals("00", call.result().code());
        assertEquals(1, snap().charges()); // still exactly one
    }

    @Test
    void slowApprovesAfterAboutThreeHundredMilliseconds() {
        long start = System.nanoTime();
        CardCoResponse r = client.authorizeAndCapture(request("PAY-000001", "slow"));
        long elapsedMs = (System.nanoTime() - start) / 1_000_000L;
        assertEquals("00", r.code());
        assertTrue(elapsedMs >= 290, "slow must take about 300 ms, took " + elapsedMs); // lower bound only
    }

    @Test
    void refundIsIdempotentByRefundIdAndUnknownChargesAreDeclined() {
        assertEquals("25", client.refund(new CardCoRefundRequest("PAY-000009", "RFD-000001", 100)).code());

        client.authorizeAndCapture(request("PAY-000001", "ok"));
        assertEquals("00", client.refund(new CardCoRefundRequest("PAY-000001", "RFD-000001", 30000)).code());
        assertEquals("00", client.refund(new CardCoRefundRequest("PAY-000001", "RFD-000001", 30000)).code());
        assertEquals(1, snap().refunds());
        assertEquals(30000, snap().refundedTotal());
    }

    @Test
    void aMalformedTokenIsRefusedAsInvalidCardAndNotRecorded() {
        CardCoResponse r = client.authorizeAndCapture(new CardCoRequest("PAY-000001", 99900, "INR", "not-a-token"));
        assertEquals("14", r.code());
        assertEquals(0, snap().charges());
    }
}
`````

## `src/test/java/com/senior/payplay/provider/vendor/UpiNetGatewayTest.java`

`````java
package com.senior.payplay.provider.vendor;

import com.senior.payplay.provider.CapturingEmitter;
import com.senior.payplay.provider.ProviderTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UpiNet is asynchronous: confirmations arrive through the emitter after 200 ms (ok, fail) or 1500 ms (slow). Tests wait
 * with a bounded poll; the only fixed sleeps are the ones that assert an ABSENCE (nothing may arrive), each commented.
 */
@Timeout(30)
class UpiNetGatewayTest {

    private final CapturingEmitter emitter = new CapturingEmitter();
    private VendorSimulators sims;
    private UpiNetGateway gateway;

    @BeforeEach
    void setUp() {
        sims = new VendorSimulators(emitter);
        gateway = sims.upiNet();
    }

    @AfterEach
    void tearDown() {
        sims.close();
    }

    private static UpiCollectRequest request(String ref, String keyword) {
        return new UpiCollectRequest(ref, 99900, keyword + "001@payplay");
    }

    private VendorSnapshot snap() {
        return ProviderTestSupport.snapshot(sims, "upinet");
    }

    /** Absence assertions need a wait: nothing may arrive during it. Bounded and short. */
    private static void sleepToProveAbsence(long ms) throws InterruptedException {
        Thread.sleep(ms);
    }

    @Test
    void collectAnswersAcceptedAndStatusIsPendingUntilTheConfirmation() {
        assertEquals("ACCEPTED", gateway.collect(request("PAY-000001", "slow")));
        assertEquals("PENDING", gateway.status("PAY-000001"));
        assertEquals(0, snap().charges()); // not charged before it is confirmed
        assertEquals(0, emitter.size());
    }

    @Test
    void okConfirmationIsRecordedThenEmittedOnTheDaemonSchedulerThread() {
        gateway.collect(request("PAY-000001", "ok"));
        ProviderTestSupport.awaitTrue("ok confirmation", () -> emitter.size() == 1, 5000);

        assertEquals("{\"eventId\":\"evt-1-PAY-000001\",\"merchantRef\":\"PAY-000001\",\"event\":\"payment.succeeded\"}",
                emitter.bodies().get(0));
        assertEquals("upinet", emitter.providers().get(0));
        assertFalse(emitter.everCalledFromNonDaemonThread());
        assertEquals("SUCCESS", gateway.status("PAY-000001"));
        assertEquals(1, snap().charges());
        assertEquals("UNKNOWN_REF", gateway.status("PAY-000999"));
    }

    @Test
    void failConfirmsDeclinedAndChargesNothing() {
        gateway.collect(request("PAY-000001", "fail"));
        ProviderTestSupport.awaitTrue("fail confirmation", () -> emitter.size() == 1, 5000);

        assertTrue(emitter.bodies().get(0).contains("\"event\":\"payment.declined\""));
        assertEquals("FAILED", gateway.status("PAY-000001"));
        assertEquals(0, snap().charges());
    }

    @Test
    void slowConfirmsAfterAboutAnAndAHalfSeconds() {
        long start = System.nanoTime();
        gateway.collect(request("PAY-000001", "slow"));
        ProviderTestSupport.awaitTrue("slow confirmation", () -> emitter.size() == 1, 6000);
        long elapsedMs = (System.nanoTime() - start) / 1_000_000L;

        assertTrue(elapsedMs >= 1000, "slow must not confirm early, took " + elapsedMs + " ms"); // lower bound only
        assertTrue(emitter.bodies().get(0).contains("\"event\":\"payment.succeeded\""));
    }

    @Test
    void neverRecordsTheSuccessButNeverEmitsTheCallback() throws InterruptedException {
        assertEquals("ACCEPTED", gateway.collect(request("PAY-000001", "never")));
        assertEquals("SUCCESS", gateway.status("PAY-000001")); // a status query still finds the money
        assertEquals(1, snap().charges());

        sleepToProveAbsence(500); // far beyond the 200 ms of the fast confirmations
        assertEquals(0, emitter.size());
    }

    @Test
    void aDuplicateCollectIsAcceptedWithoutASecondConfirmationOrCharge() throws InterruptedException {
        gateway.collect(request("PAY-000001", "ok"));
        assertEquals("ACCEPTED", gateway.collect(request("PAY-000001", "ok"))); // while still pending
        ProviderTestSupport.awaitTrue("confirmation", () -> emitter.size() == 1, 5000);
        assertEquals("ACCEPTED", gateway.collect(request("PAY-000001", "ok"))); // after it was confirmed

        sleepToProveAbsence(400); // a second confirmation would be due after about 200 ms
        assertEquals(1, emitter.size());
        assertEquals(1, snap().charges());
        assertEquals(1, snap().uniqueMerchantRefs());
    }

    @Test
    void reversalIsIdempotentByRefundRefAndUnknownReferencesAreReported() {
        assertEquals("UNKNOWN_REF", gateway.reverse("PAY-000009", "RFD-000001", 100));

        gateway.collect(request("PAY-000001", "never")); // success recorded at once
        assertEquals("REVERSED", gateway.reverse("PAY-000001", "RFD-000001", 30000));
        assertEquals("REVERSED", gateway.reverse("PAY-000001", "RFD-000001", 30000));
        assertEquals(1, snap().refunds());
        assertEquals(30000, snap().refundedTotal());
    }

    @Test
    void resetCancelsConfirmationsScheduledBeforeIt() throws InterruptedException {
        gateway.collect(request("PAY-000001", "slow"));
        sims.resetAll();

        sleepToProveAbsence(1800); // the cancelled confirmation would have been due after 1500 ms
        assertEquals(0, emitter.size());
        assertEquals(0, snap().charges());
        assertEquals("UNKNOWN_REF", gateway.status("PAY-000001"));
    }

    @Test
    void aMalformedAddressIsRejectedAndNothingIsScheduled() {
        assertEquals("REJECTED", gateway.collect(new UpiCollectRequest("PAY-000001", 99900, "someone@bank")));
        assertEquals("UNKNOWN_REF", gateway.status("PAY-000001"));
    }

    @Test
    void eventIdsCountUpPerVendorInConfirmationOrder() {
        gateway.collect(request("PAY-000001", "ok"));
        gateway.collect(request("PAY-000002", "ok"));
        ProviderTestSupport.awaitTrue("two confirmations", () -> emitter.size() == 2, 5000);

        assertTrue(emitter.bodies().get(0).contains("\"eventId\":\"evt-1-PAY-000001\""));
        assertTrue(emitter.bodies().get(1).contains("\"eventId\":\"evt-2-PAY-000002\""));
    }
}
`````

## `src/test/java/com/senior/payplay/provider/vendor/VendorSimulatorsTest.java`

`````java
package com.senior.payplay.provider.vendor;

import com.senior.payplay.provider.CapturingEmitter;
import com.senior.payplay.provider.ProviderTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VendorSimulatorsTest {

    private final CapturingEmitter emitter = new CapturingEmitter();
    private VendorSimulators sims;

    @BeforeEach
    void setUp() {
        sims = new VendorSimulators(emitter);
    }

    @AfterEach
    void tearDown() {
        sims.close();
    }

    @Test
    void snapshotsAreAscendingByVendorNameAndStartIdle() {
        List<VendorSnapshot> snapshots = sims.snapshots();
        assertEquals(List.of("cardco", "upinet", "walletly", "zenpay"),
                snapshots.stream().map(VendorSnapshot::name).toList());
        for (VendorSnapshot s : snapshots) {
            assertEquals("UP", s.mode());
            assertEquals(0, s.delayMs());
            assertEquals(0, s.charges());
            assertEquals(0, s.uniqueMerchantRefs());
            assertEquals(0, s.refunds());
        }
    }

    @Test
    void downModeMakesEveryVendorThrowItsOwnExceptionType() {
        for (String vendor : List.of("cardco", "upinet", "walletly", "zenpay")) {
            sims.setMode(vendor, VendorMode.DOWN, 0);
            assertEquals("DOWN", ProviderTestSupport.snapshot(sims, vendor).mode());
        }
        assertThrows(CardCoUnavailableException.class,
                () -> sims.cardCo().authorizeAndCapture(new CardCoRequest("PAY-000001", 99900, "INR", "tok_card_ok_001")));
        assertThrows(CardCoUnavailableException.class, () -> sims.cardCo().lookup("PAY-000001"));
        assertThrows(UpiNetUnreachableException.class,
                () -> sims.upiNet().collect(new UpiCollectRequest("PAY-000001", 99900, "ok001@payplay")));
        assertThrows(UpiNetUnreachableException.class, () -> sims.upiNet().status("PAY-000001"));
        assertThrows(WalletlyDownException.class,
                () -> sims.walletly().debit(new WalletDebit("PAY-000001", 99900, "wal_ok_001")));
        assertThrows(ZenPayConnectionException.class,
                () -> sims.zenPay().pay(new ZenPayOrder("PAY-000001", 99900, "tok_card_ok_001")));
        // a DOWN vendor recorded nothing
        for (VendorSnapshot s : sims.snapshots()) {
            assertEquals(0, s.charges());
        }
    }

    @Test
    void slowModeDelaysEveryCallByTheConfiguredTime() {
        sims.setMode("cardco", VendorMode.SLOW, 250);
        VendorSnapshot slow = ProviderTestSupport.snapshot(sims, "cardco");
        assertEquals("SLOW", slow.mode());
        assertEquals(250, slow.delayMs());

        long start = System.nanoTime();
        CardCoResponse response = sims.cardCo()
                .authorizeAndCapture(new CardCoRequest("PAY-000001", 99900, "INR", "tok_card_ok_001"));
        long elapsedMs = (System.nanoTime() - start) / 1_000_000L;

        assertEquals(CardCoResponse.APPROVED, response.code());
        assertTrue(elapsedMs >= 240, "a SLOW call must take about the delay, took " + elapsedMs + " ms"); // lower bound only

        sims.setMode("cardco", VendorMode.UP, 250);
        assertEquals(0, ProviderTestSupport.snapshot(sims, "cardco").delayMs());
    }

    @Test
    void anUnknownVendorOrANegativeDelayIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> sims.setMode("nopay", VendorMode.DOWN, 0));
        assertThrows(IllegalArgumentException.class, () -> sims.setMode(null, VendorMode.DOWN, 0));
        assertThrows(IllegalArgumentException.class, () -> sims.setMode("cardco", VendorMode.SLOW, -1));
    }

    @Test
    void resetAllClearsLedgersAndModes() {
        sims.cardCo().authorizeAndCapture(new CardCoRequest("PAY-000001", 99900, "INR", "tok_card_ok_001"));
        sims.walletly().debit(new WalletDebit("PAY-000002", 99900, "wal_ok_001"));
        sims.setMode("zenpay", VendorMode.DOWN, 0);

        sims.resetAll();

        for (VendorSnapshot s : sims.snapshots()) {
            assertEquals("UP", s.mode());
            assertEquals(0, s.charges());
            assertEquals(0, s.chargedTotal());
        }
        assertEquals(CardCoResponse.UNKNOWN_TRANSACTION, sims.cardCo().lookup("PAY-000001").code());
    }

    @Test
    void closeStopsTheSchedulerAndIsIdempotent() {
        sims.close();
        sims.close();
        ProviderTestSupport.awaitTrue("scheduler terminated", sims::schedulerTerminated, 3000);
        assertThrows(UpiNetUnreachableException.class,
                () -> sims.upiNet().collect(new UpiCollectRequest("PAY-000001", 99900, "ok001@payplay")));
        assertEquals(0, ProviderTestSupport.snapshot(sims, "upinet").charges());
    }
}
`````

## `src/test/java/com/senior/payplay/provider/vendor/WalletlyApiTest.java`

`````java
package com.senior.payplay.provider.vendor;

import com.senior.payplay.provider.CapturingEmitter;
import com.senior.payplay.provider.ProviderTestSupport;
import com.senior.payplay.provider.ProviderTestSupport.Call;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WalletlyApiTest {

    private VendorSimulators sims;
    private WalletlyApi api;

    @BeforeEach
    void setUp() {
        sims = new VendorSimulators(new CapturingEmitter());
        api = sims.walletly();
    }

    @AfterEach
    void tearDown() {
        sims.close();
    }

    private static WalletDebit debit(String ref, String keyword) {
        return new WalletDebit(ref, 99900, "wal_" + keyword + "_001");
    }

    private VendorSnapshot snap() {
        return ProviderTestSupport.snapshot(sims, "walletly");
    }

    @Test
    void okDebitsAndLowIsRefusedWithInsufficientBalance() {
        WalletDebitResult ok = api.debit(debit("PAY-000001", "ok"));
        assertTrue(ok.ok());
        assertFalse(ok.txnId().isEmpty());
        assertEquals("DEBITED", api.txnState("PAY-000001"));

        WalletDebitResult low = api.debit(debit("PAY-000002", "low"));
        assertFalse(low.ok());
        assertEquals("insufficient_balance", low.errorCode());
        assertEquals("REFUSED", api.txnState("PAY-000002"));
        assertEquals("NONE", api.txnState("PAY-000003"));
        assertEquals(1, snap().charges());
    }

    @Test
    void errorThrowsItsOwnExceptionBeforeRecording() {
        assertThrows(WalletlyDownException.class, () -> api.debit(debit("PAY-000001", "error")));
        assertEquals(0, snap().charges());
        assertEquals("NONE", api.txnState("PAY-000001"));
    }

    @Test
    void walletlyIsNotIdempotentSoACallTwiceChargesTwice() {
        api.debit(debit("PAY-000001", "ok"));
        api.debit(debit("PAY-000001", "ok"));
        VendorSnapshot s = snap();
        assertEquals(2, s.charges());
        assertEquals(1, s.uniqueMerchantRefs()); // charges > uniqueMerchantRefs proves the double charge
        assertEquals(2 * 99900L, s.chargedTotal());
    }

    @Test
    @Timeout(20)
    void timeoutSleepsRecordsNothingAndAbortsOnInterrupt() {
        Call<WalletDebitResult> call = Call.start(() -> api.debit(debit("PAY-000001", "timeout")));
        assertTrue(call.awaitSleeping(3000), "the vendor must be sleeping");
        call.interrupt();
        assertTrue(call.awaitDone(3000));
        assertTrue(call.error() instanceof WalletlyDownException);
        assertTrue(call.interruptedAtEnd());
        assertEquals(0, snap().charges());
    }

    @Test
    @Timeout(20)
    void lateRecordsTheDebitBeforeSleeping() {
        Call<WalletDebitResult> call = Call.start(() -> api.debit(debit("PAY-000001", "late")));
        assertTrue(call.awaitSleeping(3000), "the vendor must be sleeping");
        assertEquals(1, snap().charges());
        assertEquals("DEBITED", api.txnState("PAY-000001"));
        call.interrupt();
        assertTrue(call.awaitDone(3000));
        assertNull(call.error());
        assertTrue(call.result().ok());
    }

    @Test
    void refundIsIdempotentByRefundRefAndUnknownChargesAreDeclined() {
        assertEquals("unknown_charge", api.refund("PAY-000009", "RFD-000001", 100).errorCode());

        api.debit(debit("PAY-000001", "ok"));
        assertTrue(api.refund("PAY-000001", "RFD-000001", 30000).done());
        assertTrue(api.refund("PAY-000001", "RFD-000001", 30000).done());
        assertEquals(1, snap().refunds());
        assertEquals(30000, snap().refundedTotal());
    }
}
`````

## `src/test/java/com/senior/payplay/provider/vendor/ZenPayClientTest.java`

`````java
package com.senior.payplay.provider.vendor;

import com.senior.payplay.provider.CapturingEmitter;
import com.senior.payplay.provider.ProviderTestSupport;
import com.senior.payplay.provider.ProviderTestSupport.Call;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ZenPayClientTest {

    private VendorSimulators sims;
    private ZenPayClient client;

    @BeforeEach
    void setUp() {
        sims = new VendorSimulators(new CapturingEmitter());
        client = sims.zenPay();
    }

    @AfterEach
    void tearDown() {
        sims.close();
    }

    private static ZenPayOrder order(String ref, String keyword) {
        return new ZenPayOrder(ref, 99900, "tok_card_" + keyword + "_001");
    }

    private VendorSnapshot snap() {
        return ProviderTestSupport.snapshot(sims, "zenpay");
    }

    @Test
    void okIsPaidAndDeclineIsRejectedWithInsufficientFunds() {
        ZenPayResult paid = client.pay(order("PAY-000001", "ok"));
        assertEquals("PAID", paid.status());
        assertFalse(paid.receiptId().isEmpty());

        ZenPayResult rejected = client.pay(order("PAY-000002", "decline"));
        assertEquals("REJECTED", rejected.status());
        assertEquals("insufficient_funds", rejected.reason());
        assertEquals("REJECTED", client.find("PAY-000002").status()); // ZenPay records declines
        assertEquals("NOT_FOUND", client.find("PAY-000003").status());
        assertEquals(1, snap().charges());
    }

    @Test
    void errorThrowsItsOwnExceptionBeforeRecording() {
        assertThrows(ZenPayConnectionException.class, () -> client.pay(order("PAY-000001", "error")));
        assertEquals(0, snap().charges());
    }

    @Test
    void aSecondCallWithTheSameOrderNumberIsDeduplicated() {
        ZenPayResult first = client.pay(order("PAY-000001", "ok"));
        ZenPayResult second = client.pay(order("PAY-000001", "ok"));
        assertEquals(first, second);
        assertEquals(1, snap().charges());
        assertEquals(1, snap().uniqueMerchantRefs());
    }

    @Test
    @Timeout(20)
    void timeoutRecordsNothingAndLateRecordsFirst() {
        Call<ZenPayResult> timeout = Call.start(() -> client.pay(order("PAY-000001", "timeout")));
        assertTrue(timeout.awaitSleeping(3000));
        timeout.interrupt();
        assertTrue(timeout.awaitDone(3000));
        assertTrue(timeout.error() instanceof ZenPayConnectionException);
        assertTrue(timeout.interruptedAtEnd());
        assertEquals(0, snap().charges());

        Call<ZenPayResult> late = Call.start(() -> client.pay(order("PAY-000002", "late")));
        assertTrue(late.awaitSleeping(3000));
        assertEquals(1, snap().charges()); // recorded before the vendor sleeps
        assertEquals("PAID", client.find("PAY-000002").status());
        late.interrupt();
        assertTrue(late.awaitDone(3000));
        assertNull(late.error());
        assertEquals(1, snap().charges());
    }

    @Test
    void refundIsIdempotentByRefundNumberAndUnknownOrdersAreRejected() {
        assertEquals("unknown_charge",
                client.refund(new ZenPayRefundOrder("PAY-000009", "RFD-000001", 100)).reason());

        client.pay(order("PAY-000001", "ok"));
        assertEquals("REFUNDED", client.refund(new ZenPayRefundOrder("PAY-000001", "RFD-000001", 30000)).status());
        assertEquals("REFUNDED", client.refund(new ZenPayRefundOrder("PAY-000001", "RFD-000001", 30000)).status());
        assertEquals(1, snap().refunds());
    }
}
`````

## `src/test/java/com/senior/payplay/support/AbstractPayPlayTest.java`

`````java
package com.senior.payplay.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.payplay.PayPlayApplication;
import com.senior.payplay.config.LabResetService;
import com.senior.payplay.config.ServiceStats;
import com.senior.payplay.support.HttpSupport.Response;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;

/**
 * Common base of every Spring test of PayPlay.
 *
 * <p>The {@code @SpringBootTest} here (refactored engine, lab mode on, loopback, random port, the three default providers) is
 * the shared default: subclasses that do not declare their own annotation reuse ONE cached application context. A class that
 * needs other properties declares its own {@code @SpringBootTest} using the {@code P_*} constants and is marked
 * {@code @DirtiesContext(AFTER_CLASS)}.
 *
 * <p>The webhook secret and the admin token are random per JVM ({@link UUID}, generated in a static initializer, never a
 * literal) and are published through {@code @DynamicPropertySource}, so every context of this JVM, shared or not, uses them.
 *
 * <p>Each test starts from a known state: {@link LabResetService#resetAll()} (payments, idempotency entries, vendor ledgers and
 * modes, metrics, bus counters, listener memory, routing) and the HTTP statistics. Test classes run one after another
 * (Surefire, one forked JVM), because they share one in-memory gateway.
 */
@SpringBootTest(
        classes = PayPlayApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            AbstractPayPlayTest.P_ADDRESS,
            AbstractPayPlayTest.P_LAB_ON
        })
public abstract class AbstractPayPlayTest {

    public static final String P_ADDRESS = "server.address=127.0.0.1";
    public static final String P_LAB_ON = "payplay.lab.enabled=true";
    public static final String P_LAB_OFF = "payplay.lab.enabled=false";
    public static final String P_ENGINE_LEGACY = "payplay.engine=legacy";

    /** Random per JVM, at least 16 characters, never written to a file or a log. */
    public static final String WEBHOOK_SECRET;

    /** Random per JVM, at least 16 characters, never written to a file or a log. */
    public static final String ADMIN_TOKEN;

    static {
        WEBHOOK_SECRET = "ws-" + UUID.randomUUID() + UUID.randomUUID();
        ADMIN_TOKEN = "at-" + UUID.randomUUID() + UUID.randomUUID();
    }

    @Autowired
    protected LabResetService labReset;

    @Autowired
    protected ServiceStats serviceStats;

    @Autowired
    private Environment environment;

    protected HttpSupport http;

    @DynamicPropertySource
    static void secrets(DynamicPropertyRegistry registry) {
        registry.add("payplay.webhook-secret", () -> WEBHOOK_SECRET);
        registry.add("payplay.admin-token", () -> ADMIN_TOKEN);
    }

    @BeforeEach
    protected void resetSharedState() {
        http = new HttpSupport(port());
        // The previous test's last request may still be inside the stats filter (it counts after the response is written):
        // wait (bounded) until nothing is in flight so that its count cannot land after the reset below.
        Waits.until(2_000, () -> Long.valueOf(0).equals(serviceStats.requests().get("inFlight")),
                () -> "requests still in flight: " + serviceStats.requests());
        labReset.resetAll();
        serviceStats.reset();
    }

    /** The random port of this context. */
    protected int port() {
        Integer port = environment.getProperty("local.server.port", Integer.class);
        if (port == null) {
            throw new IllegalStateException("local.server.port is not set: the web server did not start");
        }
        return port;
    }

    /** {@code http://127.0.0.1:port}. */
    protected String baseUrl() {
        return "http://127.0.0.1:" + port();
    }

    // ------------------------------------------------------------------ payment helpers

    /** A fresh valid idempotency key (38 characters). */
    protected static String newKey() {
        return "k-" + UUID.randomUUID();
    }

    /** The JSON body of a payment request without a provider hint. */
    protected static String payBody(String orderId, long amount, String method, String instrument) {
        return "{\"orderId\":\"" + orderId + "\",\"amount\":" + amount + ",\"currency\":\"INR\",\"method\":\"" + method
                + "\",\"instrument\":\"" + instrument + "\"}";
    }

    /** The JSON body of a payment request with a provider hint. */
    protected static String payBody(String orderId, long amount, String method, String instrument, String provider) {
        return "{\"orderId\":\"" + orderId + "\",\"amount\":" + amount + ",\"currency\":\"INR\",\"method\":\"" + method
                + "\",\"instrument\":\"" + instrument + "\",\"provider\":\"" + provider + "\"}";
    }

    /** O1 (INR 999.00) paid by card with the given instrument. */
    protected static String cardBody(String instrument) {
        return payBody("O1", 99_900, "CARD", instrument);
    }

    /** POST /api/v1/payments with the key. */
    protected final Response pay(String key, String body) {
        return http.post("/api/v1/payments", body, Map.of("Idempotency-Key", key));
    }

    /** POST /api/v1/payments?query with the key (the query without the question mark). */
    protected final Response pay(String key, String body, String query) {
        return http.post("/api/v1/payments?" + query, body, Map.of("Idempotency-Key", key));
    }

    /** Pays O1 by card with a fresh key and asserts that the payment was created (201 or 202). */
    protected final Response payCard(String instrument) {
        Response response = pay(newKey(), cardBody(instrument));
        assertTrue(response.status() == 201 || response.status() == 202, "create: " + response.status() + " " + response.body());
        return response;
    }

    /** The payment id of a response body. */
    protected static String paymentId(Response response) {
        return Json.str(Json.tree(response.body()), "paymentId");
    }

    /** GET /api/v1/payments/{id}, asserting 200, parsed. */
    protected final JsonNode payment(String paymentId) {
        Response response = http.get("/api/v1/payments/" + paymentId);
        assertEquals(200, response.status(), "GET payment -> " + response.body());
        return Json.tree(response.body());
    }

    /** The current status text of a payment. */
    protected final String statusOf(String paymentId) {
        return Json.str(payment(paymentId), "status");
    }

    /** Polls (bounded) until the payment has the status. */
    protected final void awaitStatus(String paymentId, String status, long limitMs) {
        Waits.until(limitMs, () -> status.equals(statusOf(paymentId)), () -> paymentId + " is " + statusOf(paymentId) + ", wanted " + status);
    }

    /** POST /api/v1/payments/{id}/refunds. */
    protected final Response refund(String paymentId, String key, long amount, String reason) {
        return http.post("/api/v1/payments/" + paymentId + "/refunds",
                "{\"amount\":" + amount + ",\"reason\":\"" + reason + "\"}", Map.of("Idempotency-Key", key));
    }

    // ------------------------------------------------------------------ webhook and admin helpers

    /** The JSON body of a provider callback. */
    protected static String webhookBody(String eventId, String merchantRef, String event) {
        return "{\"eventId\":\"" + eventId + "\",\"merchantRef\":\"" + merchantRef + "\",\"event\":\"" + event + "\"}";
    }

    /** Lower-case hex HMAC-SHA256 of the body, computed here with the JDK (not with the application's signer). */
    protected static String sign(String body) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(WEBHOOK_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 is not available", e);
        }
    }

    /** POST /webhooks/{provider} with a correct signature of the body. */
    protected final Response signedWebhook(String provider, String body) {
        return http.post("/webhooks/" + provider, body, Map.of("X-Provider-Signature", sign(body)));
    }

    /** POST /api/v1/admin/reconcile with the given token (null: no header). */
    protected final Response reconcile(String tokenOrNull) {
        Map<String, String> headers = tokenOrNull == null ? Map.of() : Map.of("X-Admin-Token", tokenOrNull);
        return http.post("/api/v1/admin/reconcile", "", headers);
    }

    // ------------------------------------------------------------------ lab helpers

    /** GET /lab/stats parsed. */
    protected final JsonNode labStats() {
        Response response = http.get("/lab/stats");
        assertEquals(200, response.status(), "GET /lab/stats -> " + response.body());
        return Json.tree(response.body());
    }

    /** The vendor snapshot of one vendor from GET /lab/vendors. */
    protected final JsonNode vendor(String name) {
        Response response = http.get("/lab/vendors");
        assertEquals(200, response.status(), "GET /lab/vendors -> " + response.body());
        for (JsonNode item : Json.tree(response.body()).path("items")) {
            if (name.equals(Json.str(item, "name"))) {
                return item;
            }
        }
        throw new AssertionError("vendor not listed: " + name);
    }

    /** POST /lab/vendors/{name}/mode?mode=... */
    protected final Response vendorMode(String name, String modeQuery) {
        return http.post("/lab/vendors/" + name + "/mode?" + modeQuery, null, Map.of());
    }
}
`````

## `src/test/java/com/senior/payplay/support/Asserts.java`

`````java
package com.senior.payplay.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.payplay.support.HttpSupport.Response;
import java.util.List;
import tools.jackson.databind.JsonNode;

/** Assertions shared by the test classes. */
public final class Asserts {

    /** Text fragments that must never appear in an error body (class names, stack traces, SQL). */
    public static final List<String> INTERNALS = List.of("org.", "java.", "Exception", "\tat ", "SQL", "stackTrace");

    private Asserts() {
    }

    /**
     * Asserts the uniform error body of brief 3.1: HTTP status, properties {@code status}, {@code error} and {@code message}
     * in this order, a request id header, no-store caching and no internals.
     */
    public static void error(Response response, int status, String code) {
        assertEquals(status, response.status(), "HTTP status, body: " + response.body());
        JsonNode body = Json.tree(response.body());
        assertEquals(status, Json.num(body, "status"), "body.status: " + response.body());
        assertEquals(code, Json.str(body, "error"), "body.error: " + response.body());
        String message = Json.str(body, "message");
        assertNotNull(message, "body.message missing: " + response.body());
        assertFalse(message.isBlank(), "body.message must not be blank: " + response.body());
        assertTrue(response.body().startsWith("{\"status\":" + status + ",\"error\":\"" + code + "\",\"message\":\""),
                "property order of the error body: " + response.body());
        assertNotNull(response.header("X-Request-Id"), "every response carries X-Request-Id");
        noInternals(response);
    }

    /** Asserts that none of {@link #INTERNALS} occurs in the body. */
    public static void noInternals(Response response) {
        for (String forbidden : INTERNALS) {
            assertFalse(response.body().contains(forbidden), "body leaks '" + forbidden + "': " + response.body());
        }
    }
}
`````

## `src/test/java/com/senior/payplay/support/HttpSupport.java`

`````java
package com.senior.payplay.support;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Minimal blocking HTTP client for the tests (java.net.http, loopback only, every call has a timeout). The checked exceptions
 * of {@link HttpClient} are converted to unchecked ones so the helper can be used inside lambdas.
 */
public final class HttpSupport {

    /**
     * Status, body and headers of one response.
     *
     * @param status  HTTP status
     * @param body    response body as text
     * @param headers response headers
     */
    public record Response(int status, String body, Map<String, List<String>> headers) {

        /** First value of a header (case-insensitive name) or null. */
        public String header(String name) {
            for (Map.Entry<String, List<String>> entry : headers.entrySet()) {
                if (entry.getKey().equalsIgnoreCase(name) && !entry.getValue().isEmpty()) {
                    return entry.getValue().get(0);
                }
            }
            return null;
        }

        /** True when the body contains the fragment. */
        public boolean bodyContains(String fragment) {
            return body.contains(fragment);
        }
    }

    /** Per-request timeout; longer than the slowest simulated provider call plus the largest waitMs. */
    public static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(30);

    private final HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private final String base;

    /**
     * Creates a client against {@code http://127.0.0.1:port}.
     *
     * @param port the server port
     */
    public HttpSupport(int port) {
        this.base = "http://127.0.0.1:" + port;
    }

    /** GET. */
    public Response get(String path) {
        return send("GET", path, null, Map.of());
    }

    /** GET with extra headers. */
    public Response get(String path, Map<String, String> headers) {
        return send("GET", path, null, headers);
    }

    /** POST; a non-null body is sent as application/json unless the headers carry their own Content-Type. */
    public Response post(String path, String body, Map<String, String> headers) {
        return send("POST", path, body, headers);
    }

    /** Any method; caller headers replace the defaults. */
    public Response send(String method, String path, String body, Map<String, String> headers) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base + path)).timeout(DEFAULT_TIMEOUT);
        if (body == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.method(method, HttpRequest.BodyPublishers.ofString(body));
            builder.setHeader("Content-Type", "application/json");
        }
        headers.forEach(builder::setHeader);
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

## `src/test/java/com/senior/payplay/support/Json.java`

`````java
package com.senior.payplay.support;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Jackson 3 helpers for the tests ({@code tools.jackson.*}; the mapper is immutable and thread safe). Text is read with
 * {@code convertValue(node, String.class)} so the tests do not depend on accessor names that changed between Jackson 2 and 3.
 */
public final class Json {

    /** A plain mapper for reading responses (the tests assert on the text where property order matters). */
    public static final JsonMapper MAPPER = JsonMapper.builder().build();

    private Json() {
    }

    /** Parses a JSON document; a parse failure is an unchecked JacksonException. */
    public static JsonNode tree(String json) {
        return MAPPER.readTree(json);
    }

    /** The string value of a node, or null for a JSON null or a missing node. */
    public static String text(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return null;
        }
        return MAPPER.convertValue(node, String.class);
    }

    /** The string value of a property of an object node, or null. */
    public static String str(JsonNode node, String property) {
        return text(node.path(property));
    }

    /** The long value of a property of an object node (0 when absent). */
    public static long num(JsonNode node, String property) {
        return node.path(property).longValue();
    }

    /** The string value at a dotted path such as {@code payment.status}, or null. */
    public static String at(String json, String dottedPath) {
        JsonNode node = tree(json);
        for (String part : dottedPath.split("\\.")) {
            node = node.path(part);
        }
        return text(node);
    }

    /** The property names of an object node, in document order. */
    public static java.util.List<String> names(JsonNode node) {
        return new java.util.ArrayList<>(node.propertyNames());
    }
}
`````

## `src/test/java/com/senior/payplay/support/RawHttp.java`

`````java
package com.senior.payplay.support;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Raw {@link Socket} access for what {@code java.net.http} refuses to do: no Content-Length, chunked request bodies and the
 * restricted {@code Connection: close} header. Loopback only, every call is bounded.
 */
public final class RawHttp {

    private RawHttp() {
    }

    /**
     * A POST request with {@code Connection: close}. {@code contentLengthOrNull} null leaves the header out; the body is sent
     * as given (it does not have to match the declared length for the cases that are answered before the body is read).
     */
    public static String postRequest(int port, String path, String contentLengthOrNull, String body, String... extraHeaderLines) {
        StringBuilder request = new StringBuilder()
                .append("POST ").append(path).append(" HTTP/1.1\r\n")
                .append("Host: 127.0.0.1:").append(port).append("\r\n")
                .append("Connection: close\r\n")
                .append("Content-Type: application/json\r\n");
        if (contentLengthOrNull != null) {
            request.append("Content-Length: ").append(contentLengthOrNull).append("\r\n");
        }
        for (String line : extraHeaderLines) {
            request.append(line).append("\r\n");
        }
        return request.append("\r\n").append(body).toString();
    }

    /**
     * Sends {@code request} (ISO-8859-1) and reads until the server closes the connection or {@code readTimeout} passes
     * without data. A reset after some data was received returns the data that arrived.
     */
    public static String roundTrip(int port, String request, Duration readTimeout) throws IOException {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 3000);
            socket.setSoTimeout((int) readTimeout.toMillis());
            OutputStream out = socket.getOutputStream();
            out.write(request.getBytes(StandardCharsets.ISO_8859_1));
            out.flush();
            InputStream in = socket.getInputStream();
            ByteArrayOutputStream received = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            try {
                int n;
                while ((n = in.read(chunk)) != -1) {
                    received.write(chunk, 0, n);
                }
            } catch (IOException e) {
                if (received.size() == 0) {
                    throw e;
                }
            }
            return received.toString(StandardCharsets.UTF_8);
        }
    }

    /** The status code of the first line {@code HTTP/1.1 NNN ...}, or -1 when the text is not an HTTP response. */
    public static int status(String rawResponse) {
        if (!rawResponse.startsWith("HTTP/1.") || rawResponse.length() < 12) {
            return -1;
        }
        try {
            return Integer.parseInt(rawResponse.substring(9, 12));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** Everything after the first blank line (the body as sent, chunk framing included when the response is chunked). */
    public static String body(String rawResponse) {
        int split = rawResponse.indexOf("\r\n\r\n");
        return split < 0 ? "" : rawResponse.substring(split + 4);
    }
}
`````

## `src/test/java/com/senior/payplay/support/StandaloneApp.java`

`````java
package com.senior.payplay.support;

import com.senior.payplay.PayPlayApplication;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * Starts an additional application context from a test, for the cases that need a different configuration than the shared
 * test context (refused startups, an empty admin token, the packaged defaults).
 *
 * <p>Every override is a {@code --key=value} command-line argument, which has the HIGHEST precedence:
 * {@code SpringApplicationBuilder.properties(...)} would only set DEFAULT properties (lowest precedence), so
 * {@code application.properties} would silently win and a flawed choice would never reach the check. Each key appears once
 * (two arguments with the same name are joined into one comma separated value), therefore the overrides are merged into a map
 * first. The caller must close the returned context.
 */
public final class StandaloneApp {

    private StandaloneApp() {
    }

    /**
     * Test defaults plus {@code overrides} ({@code "key=value"}): no banner, ephemeral port, loopback, lab mode off, and the
     * per-JVM random secrets of {@link AbstractPayPlayTest}.
     *
     * @param type      the web application type
     * @param overrides {@code key=value} overrides (a value may be empty)
     * @return the started context
     */
    public static ConfigurableApplicationContext start(WebApplicationType type, String... overrides) {
        Map<String, String> args = new LinkedHashMap<>();
        args.put("spring.main.banner-mode", "off");
        args.put("server.port", "0");
        args.put("server.address", "127.0.0.1");
        args.put("payplay.lab.enabled", "false");
        args.put("payplay.webhook-secret", AbstractPayPlayTest.WEBHOOK_SECRET);
        args.put("payplay.admin-token", AbstractPayPlayTest.ADMIN_TOKEN);
        return run(type, args, overrides);
    }

    /** The port the started web context is bound to. */
    public static int port(ConfigurableApplicationContext context) {
        Integer port = context.getEnvironment().getProperty("local.server.port", Integer.class);
        if (port == null) {
            throw new IllegalStateException("local.server.port is not set: the web server did not start");
        }
        return port;
    }

    private static ConfigurableApplicationContext run(WebApplicationType type, Map<String, String> args, String[] overrides) {
        for (String override : overrides) {
            int eq = override.indexOf('=');
            if (eq <= 0) {
                throw new IllegalArgumentException("override must be key=value: " + override);
            }
            args.put(override.substring(0, eq), override.substring(eq + 1));
        }
        String[] commandLine = new String[args.size()];
        int i = 0;
        for (Map.Entry<String, String> entry : args.entrySet()) {
            commandLine[i++] = "--" + entry.getKey() + "=" + entry.getValue();
        }
        return new SpringApplicationBuilder(PayPlayApplication.class).web(type).run(commandLine);
    }
}
`````

## `src/test/java/com/senior/payplay/support/Waits.java`

`````java
package com.senior.payplay.support;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Bounded polling for ASYNCHRONOUS effects (a webhook confirmation, a counter written by another thread). */
public final class Waits {

    private static final long POLL_MS = 25;

    private Waits() {
    }

    /**
     * Polls {@code condition} every 25 ms until it is true and fails with {@code failure} after {@code limitMs}. The sleep waits
     * for an asynchronous effect that has no completion signal the test could block on.
     *
     * @param limitMs   the bound in milliseconds
     * @param condition the condition to reach
     * @param failure   message supplier for the failure
     */
    public static void until(long limitMs, BooleanSupplier condition, Supplier<String> failure) {
        long deadline = System.nanoTime() + limitMs * 1_000_000L;
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() >= deadline) {
                throw new AssertionError("condition not reached within " + limitMs + " ms: " + failure.get());
            }
            try {
                Thread.sleep(POLL_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("interrupted while polling", e);
            }
        }
    }

    /** Milliseconds since {@code startNanos} (a {@link System#nanoTime()} reading). */
    public static long elapsedMs(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }
}
`````

