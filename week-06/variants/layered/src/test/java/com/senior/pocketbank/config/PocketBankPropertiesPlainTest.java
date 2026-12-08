package com.senior.pocketbank.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Plain tests of the defaults of {@link PocketBankProperties} (no Spring context, no framework import in this file). The
 * binding itself is Spring's; what is tested is what this variant adds: the defaults for absent properties.
 */
class PocketBankPropertiesPlainTest {

    @Test
    void absentPropertiesGetTheDefaults() {
        PocketBankProperties properties = new PocketBankProperties(null, null);
        assertEquals("jdbc", properties.persistence());
        assertFalse(properties.lab().enabled(), "the lab is off by default");
    }

    @Test
    void explicitValuesAreKept() {
        PocketBankProperties properties = new PocketBankProperties("memory", new PocketBankProperties.Lab(true));
        assertEquals("memory", properties.persistence(), "refusing memory is the job of StartupChecks, not of the record");
        assertTrue(properties.lab().enabled());
    }

    @Test
    void aBlankPersistenceIsNotSilentlyReplaced() {
        PocketBankProperties properties = new PocketBankProperties(" ", null);
        assertEquals(" ", properties.persistence(), "StartupChecks must see the blank value and refuse it");
    }
}
