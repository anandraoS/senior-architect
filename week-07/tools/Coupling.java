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
