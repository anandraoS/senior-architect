package com.senior.ordertown.ordering.probe;

import java.net.http.HttpClient;

/**
 * PROBE (test-only, never instantiated, never a Spring bean, no Spring annotation). A class of the ordering module that
 * creates a JDK HTTP client: a second, unplanned network dependency next to the one adapter that is allowed to have one.
 *
 * <p>Violates MR6 ({@code java.net.http} is used only in {@code fulfilment.internal.remote}, rule
 * {@code ArchitectureRules.mr6HttpClientOnlyInTheRemoteAdapter}). Used only by {@code ModuleBoundaryViolationProbeTest}.
 * Nothing here is ever executed, so no connection is ever opened.
 */
public final class OrderingUsesHttpClient {

    private OrderingUsesHttpClient() {
    }

    /** Builds a client, so that the dependency on {@code java.net.http.HttpClient} is a real call in the class file. */
    public static HttpClient newClient() {
        return HttpClient.newHttpClient();
    }
}
