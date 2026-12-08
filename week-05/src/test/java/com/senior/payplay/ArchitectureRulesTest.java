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
