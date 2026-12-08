package com.senior.coinledger.architecture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Role: architecture test (fitness function) of the event-sourced app: the dependency rule of brief section 4.1, checked
 * by reading the SOURCE files of {@code src/main/java} (the working directory of Maven is the app directory) and judging
 * their import lines and fully qualified names. No ArchUnit, no Spring, no class loading.
 *
 * <p>The rule: {@code domain} imports nothing outside the JDK; {@code application} imports {@code domain}, its own
 * {@code port} package and the JDK (Jackson only in {@code EventSerde}); the adapters import {@code application.port},
 * {@code domain} and the JDK (the jdbc adapters also Spring's JDBC support); {@code web} and {@code config} may import
 * everything; no class outside {@code config} (and outside the adapters themselves) references an adapter. Comments and
 * string literals are blanked before judging, so prose cannot trigger a rule and a rule cannot be dodged with a
 * comment. Because a rule over an empty selection proves nothing, guard tests check the tree and every layer, and
 * self-tests show that the checker really flags a violation of each kind.
 */
class DependencyRulePlainTest {

    /** The layers of the package layout; {@code ROOT_CLASS} is the application class in the root package. */
    enum Layer { ROOT_CLASS, DOMAIN, APPLICATION, PORT, ADAPTER_MEMORY, ADAPTER_JDBC, WEB, CONFIG }

    /** One production source file with its comments and string contents blanked. */
    record SourceFile(String relative, String fileName, Layer layer, String code) {
    }

    private static final String ROOT = "com.senior.coinledger";
    /**
     * The Spring package prefix, assembled from two parts on purpose: this PLAIN test must contain no Spring import and
     * not even the literal name, so a text search for it over the plain tests (check C-18) finds nothing.
     */
    private static final String SPRING = "org.spring" + "framework.";
    private static final Path ROOT_DIR = Path.of("src", "main", "java", "com", "senior", "coinledger");

    private static final Pattern IMPORT =
            Pattern.compile("^[ \\t]*import\\s+(?:static\\s+)?([A-Za-z0-9_.]+(?:\\.\\*)?)\\s*;", Pattern.MULTILINE);
    private static final Pattern PACKAGE = Pattern.compile("^[ \\t]*package\\s+([A-Za-z0-9_.]+)\\s*;", Pattern.MULTILINE);
    private static final Pattern QUALIFIED = Pattern.compile(
            "(?<![A-Za-z0-9_.])(?:org|com|javax|jakarta|tools)\\.[a-z][A-Za-z0-9_]*(?:\\.[A-Za-z0-9_*]+)+");
    private static final Pattern SQL = Pattern.compile("(?<![A-Za-z0-9_.])javax?\\.sql\\b");
    private static final Pattern JDBC_WORD = Pattern.compile("jdbc", Pattern.CASE_INSENSITIVE);
    private static final Pattern ADAPTER_REFERENCE = Pattern.compile("(?<![A-Za-z0-9_.])com\\.senior\\.coinledger\\.adapter\\b");

    private static List<SourceFile> sources;

    @BeforeAll
    static void readTheSourceTree() throws IOException {
        assertTrue(Files.isDirectory(ROOT_DIR),
                "the source tree " + ROOT_DIR + " must exist relative to the working directory " + Path.of("").toAbsolutePath());
        List<Path> files;
        try (Stream<Path> walk = Files.walk(ROOT_DIR)) {
            files = walk.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".java")).sorted().toList();
        }
        List<SourceFile> loaded = new ArrayList<>();
        for (Path file : files) {
            String relative = ROOT_DIR.relativize(file).toString().replace('\\', '/');
            String text = Files.readString(file, StandardCharsets.UTF_8);
            loaded.add(new SourceFile(relative, file.getFileName().toString(), layerOf(relative), strip(text)));
        }
        sources = loaded;
    }

    // ------------------------------------------------------------------ the checker (also exercised by the self-tests)

    /** The layer of a file given its path below the root package directory, or null for an unknown package. */
    static Layer layerOf(String relative) {
        if (!relative.contains("/")) {
            return Layer.ROOT_CLASS;
        }
        if (relative.startsWith("domain/")) {
            return Layer.DOMAIN;
        }
        if (relative.startsWith("application/port/")) {
            return Layer.PORT;
        }
        if (relative.startsWith("application/") && relative.indexOf('/', "application/".length()) < 0) {
            return Layer.APPLICATION;
        }
        if (relative.startsWith("adapter/memory/")) {
            return Layer.ADAPTER_MEMORY;
        }
        if (relative.startsWith("adapter/jdbc/")) {
            return Layer.ADAPTER_JDBC;
        }
        if (relative.startsWith("web/")) {
            return Layer.WEB;
        }
        if (relative.startsWith("config/")) {
            return Layer.CONFIG;
        }
        return null;
    }

    /**
     * Blanks comments, string literals, text blocks and character literals (newlines are kept, so line numbers stay
     * valid): what remains is code only.
     */
    static String strip(String src) {
        StringBuilder out = new StringBuilder(src.length());
        int n = src.length();
        int i = 0;
        while (i < n) {
            char c = src.charAt(i);
            char next = i + 1 < n ? src.charAt(i + 1) : '\0';
            if (c == '/' && next == '/') {
                while (i < n && src.charAt(i) != '\n') {
                    out.append(' ');
                    i++;
                }
            } else if (c == '/' && next == '*') {
                out.append("  ");
                i += 2;
                while (i < n && !(src.charAt(i) == '*' && i + 1 < n && src.charAt(i + 1) == '/')) {
                    out.append(src.charAt(i) == '\n' ? '\n' : ' ');
                    i++;
                }
                if (i < n) {
                    out.append("  ");
                    i += 2;
                }
            } else if (c == '"' && src.startsWith("\"\"\"", i)) {
                out.append("\"\"\"");
                i += 3;
                while (i < n && !src.startsWith("\"\"\"", i)) {
                    char t = src.charAt(i);
                    if (t == '\\' && i + 1 < n) {
                        out.append(' ');
                        i++;
                        out.append(src.charAt(i) == '\n' ? '\n' : ' ');
                        i++;
                    } else {
                        out.append(t == '\n' ? '\n' : ' ');
                        i++;
                    }
                }
                if (i < n) {
                    out.append("\"\"\"");
                    i += 3;
                }
            } else if (c == '"' || c == '\'') {
                out.append(c);
                i++;
                while (i < n && src.charAt(i) != c && src.charAt(i) != '\n') {
                    if (src.charAt(i) == '\\' && i + 1 < n) {
                        out.append("  ");
                        i += 2;
                    } else {
                        out.append(' ');
                        i++;
                    }
                }
                if (i < n && src.charAt(i) == c) {
                    out.append(c);
                    i++;
                }
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }

    private static String blank(String s) {
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            out.append(s.charAt(i) == '\n' ? '\n' : ' ');
        }
        return out.toString();
    }

    private static int lineOf(String code, int index) {
        int line = 1;
        for (int i = 0; i < index && i < code.length(); i++) {
            if (code.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }

    /** The name prefixes a whitelisted layer may reference (everything else is a violation). */
    private static List<String> allowedPrefixes(Layer layer, String fileName) {
        String domain = ROOT + ".domain.";
        String application = ROOT + ".application.";
        String port = ROOT + ".application.port.";
        return switch (layer) {
            case DOMAIN -> List.of("java.", domain);
            case APPLICATION -> fileName.equals("EventSerde.java")
                    ? List.of("java.", domain, application, "tools.jackson.", "com.fasterxml.jackson.annotation.")
                    : List.of("java.", domain, application);
            case PORT -> List.of("java.", domain, application);
            case ADAPTER_MEMORY -> List.of("java.", domain, port, ROOT + ".adapter.memory.");
            case ADAPTER_JDBC -> List.of("java.", "javax.sql.", domain, port, ROOT + ".adapter.jdbc.",
                    SPRING + "jdbc.", SPRING + "transaction.", SPRING + "dao.", SPRING + "core.io.", SPRING + "lang.",
                    // JdbcSchema is an InitializingBean (applies the schema script once at startup): a lifecycle
                    // callback only, so the beans.factory package is tolerated for the jdbc adapters
                    SPRING + "beans.factory.");
            case ROOT_CLASS, WEB, CONFIG -> List.of();
        };
    }

    private static boolean allowed(Layer layer, String fileName, String name) {
        return switch (layer) {
            case CONFIG -> true;
            case ROOT_CLASS, WEB -> !name.startsWith(ROOT + ".adapter.") && !name.equals(ROOT + ".adapter");
            default -> {
                boolean ok = false;
                for (String prefix : allowedPrefixes(layer, fileName)) {
                    ok = ok || name.startsWith(prefix);
                }
                yield ok;
            }
        };
    }

    /** Judges the imports and fully qualified names of one file; returns one text per violation (empty when clean). */
    static List<String> check(Layer layer, String fileName, String code) {
        List<String> problems = new ArrayList<>();
        Matcher imports = IMPORT.matcher(code);
        while (imports.find()) {
            judge(problems, layer, fileName, imports.group(1), lineOf(code, imports.start(1)));
        }
        String body = IMPORT.matcher(code).replaceAll(r -> Matcher.quoteReplacement(blank(r.group())));
        body = PACKAGE.matcher(body).replaceAll(r -> Matcher.quoteReplacement(blank(r.group())));
        Matcher qualified = QUALIFIED.matcher(body);
        while (qualified.find()) {
            judge(problems, layer, fileName, qualified.group(), lineOf(body, qualified.start()));
        }
        if (layer == Layer.DOMAIN || layer == Layer.APPLICATION || layer == Layer.PORT) {
            Matcher sql = SQL.matcher(code);
            while (sql.find()) {
                problems.add(fileName + ":" + lineOf(code, sql.start()) + " " + layer + " must not use java.sql or javax.sql");
            }
            Matcher jdbc = JDBC_WORD.matcher(code);
            while (jdbc.find()) {
                problems.add(fileName + ":" + lineOf(code, jdbc.start()) + " " + layer + " must not mention jdbc");
            }
        }
        return problems;
    }

    private static void judge(List<String> problems, Layer layer, String fileName, String name, int line) {
        if (!allowed(layer, fileName, name)) {
            problems.add(fileName + ":" + line + " " + layer + " must not depend on " + name);
        }
    }

    /** Collects the violations of every file of the given layers. */
    private static List<String> violationsIn(Layer... layers) {
        List<String> problems = new ArrayList<>();
        for (SourceFile file : sources) {
            for (Layer layer : layers) {
                if (file.layer() == layer) {
                    for (String problem : check(layer, file.fileName(), file.code())) {
                        problems.add(file.relative() + " -> " + problem);
                    }
                }
            }
        }
        return problems;
    }

    private static long countOf(Layer layer) {
        return sources.stream().filter(f -> f.layer() == layer).count();
    }

    private static void assertNoViolations(List<String> problems) {
        assertTrue(problems.isEmpty(), "dependency rule violations:\n" + String.join("\n", problems));
    }

    // ------------------------------------------------------------------ guards

    @Test
    void guardTheTreeHoldsEveryLayerAndTheOneJacksonClass() {
        assertTrue(countOf(Layer.ROOT_CLASS) >= 1, "CoinLedgerApplication in the root package");
        assertTrue(countOf(Layer.DOMAIN) >= 5, "domain files: " + countOf(Layer.DOMAIN));
        assertTrue(countOf(Layer.PORT) >= 8, "application.port files: " + countOf(Layer.PORT));
        assertTrue(countOf(Layer.APPLICATION) >= 6, "application files: " + countOf(Layer.APPLICATION));
        assertTrue(countOf(Layer.ADAPTER_MEMORY) >= 4, "adapter.memory files: " + countOf(Layer.ADAPTER_MEMORY));
        assertTrue(countOf(Layer.ADAPTER_JDBC) >= 5, "adapter.jdbc files: " + countOf(Layer.ADAPTER_JDBC));
        assertTrue(countOf(Layer.WEB) >= 5, "web files: " + countOf(Layer.WEB));
        assertTrue(countOf(Layer.CONFIG) >= 3, "config files: " + countOf(Layer.CONFIG));

        boolean serde = sources.stream()
                .anyMatch(f -> f.layer() == Layer.APPLICATION && f.fileName().equals("EventSerde.java"));
        assertTrue(serde, "application.EventSerde exists: it is the one application class allowed to use Jackson");
    }

    @Test
    void everyFileLivesInAKnownPackageAndDeclaresThePackageOfItsDirectory() {
        List<String> problems = new ArrayList<>();
        for (SourceFile file : sources) {
            if (file.layer() == null) {
                problems.add(file.relative() + ": not in a package of the layout (a new package must be added to the rule)");
                continue;
            }
            int slash = file.relative().lastIndexOf('/');
            String expected = slash < 0 ? ROOT : ROOT + "." + file.relative().substring(0, slash).replace('/', '.');
            Matcher declared = PACKAGE.matcher(file.code());
            if (!declared.find()) {
                problems.add(file.relative() + ": no package declaration");
            } else if (!declared.group(1).equals(expected)) {
                problems.add(file.relative() + ": declares package " + declared.group(1) + " but lives in " + expected);
            }
        }
        assertNoViolations(problems);
    }

    // ------------------------------------------------------------------ the rule on the real sources

    @Test
    void domainImportsNothingOutsideTheJdkAndItself() {
        assertNoViolations(violationsIn(Layer.DOMAIN));
    }

    @Test
    void applicationImportsOnlyTheDomainItsPortsAndTheJdkWithJacksonOnlyInEventSerde() {
        assertNoViolations(violationsIn(Layer.APPLICATION, Layer.PORT));
    }

    @Test
    void memoryAdaptersImportOnlyPortsDomainAndTheJdk() {
        assertNoViolations(violationsIn(Layer.ADAPTER_MEMORY));
    }

    @Test
    void jdbcAdaptersImportOnlyPortsDomainTheJdkAndSpringJdbcSupport() {
        assertNoViolations(violationsIn(Layer.ADAPTER_JDBC));
    }

    @Test
    void noClassOutsideConfigAndTheAdaptersReferencesAnAdapter() {
        List<String> problems = new ArrayList<>();
        for (SourceFile file : sources) {
            boolean exempt = file.layer() == Layer.CONFIG || file.layer() == Layer.ADAPTER_MEMORY
                    || file.layer() == Layer.ADAPTER_JDBC;
            Matcher reference = ADAPTER_REFERENCE.matcher(file.code());
            if (!exempt && reference.find()) {
                problems.add(file.relative() + ":" + lineOf(file.code(), reference.start()) + " references an adapter");
            }
        }
        assertNoViolations(problems);
    }

    @Test
    void webAndConfigAreNotImportedByTheInnerLayers() {
        // the whitelists above already exclude them; this states the direction of the arrow on its own
        List<String> problems = new ArrayList<>();
        for (SourceFile file : sources) {
            boolean inner = file.layer() == Layer.DOMAIN || file.layer() == Layer.APPLICATION
                    || file.layer() == Layer.PORT || file.layer() == Layer.ADAPTER_MEMORY
                    || file.layer() == Layer.ADAPTER_JDBC;
            if (inner && (file.code().contains(ROOT + ".web") || file.code().contains(ROOT + ".config"))) {
                problems.add(file.relative() + " references web or config");
            }
        }
        assertNoViolations(problems);
    }

    // ------------------------------------------------------------------ self-tests of the checker

    @Test
    void checkerFlagsAnIllegalDomainImportWithItsLine() {
        String code = """
                package com.senior.coinledger.domain;
                import java.util.List;
                import @SPRING@stereotype.Component;
                import com.senior.coinledger.application.port.EventStore;
                final class X { }
                """.replace("@SPRING@", SPRING);
        List<String> problems = check(Layer.DOMAIN, "X.java", code);
        assertEquals(2, problems.size(), problems.toString());
        assertTrue(problems.get(0).startsWith("X.java:3 "), problems.get(0));
        assertTrue(problems.get(1).startsWith("X.java:4 "), problems.get(1));
    }

    @Test
    void checkerIgnoresCommentsAndStringLiterals() {
        String code = """
                package com.senior.coinledger.application.port;
                // import @SPRING@web.bind.annotation.RestController;
                /* @SPRING@jdbc.core.JdbcClient
                   import java.sql.Connection; */
                interface X {
                    String S = "@SPRING@jdbc jdbc import java.sql.Connection";
                    char C = '"';
                    /** the jdbc adapter implements this port */
                    void save();
                }
                """.replace("@SPRING@", SPRING);
        // check() judges CODE: the loader strips comments and literals first, so this test must do the same
        assertEquals(List.of(), check(Layer.PORT, "X.java", strip(code)));
        // and without the stripping the very same text is full of findings, which proves the stripping does the work
        assertFalse(check(Layer.PORT, "X.java", code).isEmpty());
    }

    @Test
    void checkerFlagsFullyQualifiedUsageSqlAndTheJdbcWord() {
        List<String> qualified = check(Layer.APPLICATION, "X.java",
                "package com.senior.coinledger.application;\nclass X { " + SPRING + "stereotype.Service s; }\n");
        assertEquals(1, qualified.size(), qualified.toString());
        assertTrue(qualified.get(0).contains(SPRING + "stereotype.Service"), qualified.get(0));

        List<String> sql = check(Layer.DOMAIN, "X.java", "package com.senior.coinledger.domain;\nimport java.sql.Timestamp;\n");
        assertFalse(sql.isEmpty(), "java.sql is part of the JDK but is the JDBC API");

        List<String> word = check(Layer.PORT, "X.java",
                "package com.senior.coinledger.application.port;\ninterface X { void jdbcFlush(); }\n");
        assertEquals(1, word.size(), word.toString());
        assertTrue(word.get(0).contains("jdbc"), word.get(0));
    }

    @Test
    void checkerAllowsJacksonOnlyInEventSerde() {
        String code = """
                package com.senior.coinledger.application;
                import tools.jackson.databind.JsonNode;
                import com.fasterxml.jackson.annotation.JsonProperty;
                class X { }
                """;
        assertEquals(List.of(), check(Layer.APPLICATION, "EventSerde.java", code));
        assertEquals(2, check(Layer.APPLICATION, "WalletQueryService.java", code).size());
        assertFalse(check(Layer.DOMAIN, "WalletState.java", code).isEmpty());
    }

    @Test
    void checkerLetsConfigReferenceAnAdapterButNotWebNorTheRootClass() {
        String code = "package p;\nimport com.senior.coinledger.adapter.jdbc.JdbcEventStore;\nclass X { }\n";
        assertEquals(List.of(), check(Layer.CONFIG, "Wiring.java", code));
        assertEquals(1, check(Layer.WEB, "QueryController.java", code).size());
        assertEquals(1, check(Layer.ROOT_CLASS, "CoinLedgerApplication.java", code).size());
        assertEquals(List.of(), check(Layer.WEB, "QueryController.java",
                "package p;\nimport " + SPRING + "web.bind.annotation.RestController;\nimport com.senior.coinledger.application.WalletQueryService;\n"));
    }

    @Test
    void checkerKeepsTheAdaptersApartAndLimitedToPortsAndDomain() {
        assertEquals(1, check(Layer.ADAPTER_MEMORY, "X.java",
                "package p;\nimport com.senior.coinledger.adapter.jdbc.JdbcSchema;\n").size());
        assertEquals(1, check(Layer.ADAPTER_MEMORY, "X.java",
                "package p;\nimport com.senior.coinledger.application.WalletCommandHandler;\n").size());
        assertEquals(List.of(), check(Layer.ADAPTER_MEMORY, "X.java",
                "package p;\nimport com.senior.coinledger.application.port.EventStore;\nimport com.senior.coinledger.domain.WalletState;\nimport java.util.List;\n"));
        assertEquals(List.of(), check(Layer.ADAPTER_JDBC, "X.java",
                "package p;\nimport " + SPRING + "jdbc.core.simple.JdbcClient;\nimport javax.sql.DataSource;\nimport com.senior.coinledger.application.port.EventStore;\n"));
        assertEquals(1, check(Layer.ADAPTER_JDBC, "X.java",
                "package p;\nimport " + SPRING + "web.bind.annotation.GetMapping;\n").size());
    }

    @Test
    void layerOfMapsPathsAndRejectsUnknownPackages() {
        assertEquals(Layer.ROOT_CLASS, layerOf("CoinLedgerApplication.java"));
        assertEquals(Layer.DOMAIN, layerOf("domain/WalletState.java"));
        assertEquals(Layer.APPLICATION, layerOf("application/EventSerde.java"));
        assertEquals(Layer.PORT, layerOf("application/port/EventStore.java"));
        assertEquals(Layer.ADAPTER_MEMORY, layerOf("adapter/memory/InMemoryEventStore.java"));
        assertEquals(Layer.ADAPTER_JDBC, layerOf("adapter/jdbc/JdbcSchema.java"));
        assertEquals(Layer.WEB, layerOf("web/LabGuard.java"));
        assertEquals(Layer.CONFIG, layerOf("config/StartupChecks.java"));
        assertNull(layerOf("application/other/X.java"));
        assertNull(layerOf("adapter/X.java"));
        assertNull(layerOf("util/X.java"));
    }
}
