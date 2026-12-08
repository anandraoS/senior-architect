package com.senior.pocketbank.adapter.web.probe.applicationdep;

import com.senior.pocketbank.PocketBankApplication;

/**
 * PROBE, never instantiated, test-only. Violates rule R3 ("adapter depends on usecase, entity, java.. and framework
 * libraries only"): an adapter that names the root application class, which lies outside every allowed package.
 */
@SuppressWarnings("unused")
public final class WebDependsOnApplicationProbe {

    private PocketBankApplication application;
}
