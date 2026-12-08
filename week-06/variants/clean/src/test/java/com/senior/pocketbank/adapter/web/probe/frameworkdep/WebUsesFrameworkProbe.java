package com.senior.pocketbank.adapter.web.probe.frameworkdep;

import com.senior.pocketbank.framework.config.PocketBankProperties;

/**
 * PROBE, never instantiated, test-only. Violates rule R5 ("nothing outside framework and the root application depends on
 * framework"): an adapter that reaches OUTWARD to the configuration of the composition root.
 */
@SuppressWarnings("unused")
public final class WebUsesFrameworkProbe {

    private PocketBankProperties properties;
}
