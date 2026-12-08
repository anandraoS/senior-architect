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
