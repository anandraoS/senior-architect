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
