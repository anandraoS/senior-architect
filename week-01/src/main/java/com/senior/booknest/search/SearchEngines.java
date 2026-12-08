package com.senior.booknest.search;

import org.springframework.stereotype.Component;

/** The two search engines. Production traffic always uses {@link #indexed()}; the linear engine is lab-only. */
@Component
public class SearchEngines {

    private final BookSearch indexed = new IndexedBookSearch();
    private final BookSearch linear = new LinearBookSearch();

    public BookSearch indexed() {
        return indexed;
    }

    public BookSearch linear() {
        return linear;
    }

    /** The engine with this name, or null when unknown. */
    public BookSearch byName(String name) {
        return switch (name) {
            case "indexed" -> indexed;
            case "linear" -> linear;
            default -> null;
        };
    }
}
