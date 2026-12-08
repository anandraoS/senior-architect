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
