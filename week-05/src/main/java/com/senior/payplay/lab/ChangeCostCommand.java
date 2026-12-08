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
