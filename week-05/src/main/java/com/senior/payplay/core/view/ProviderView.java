package com.senior.payplay.core.view;

import java.util.List;

/** An enabled provider as the API lists it: the registry made visible. */
public record ProviderView(String name, List<String> methods, boolean asynchronous, String fee) {
}
