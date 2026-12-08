package com.senior.payplay.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.senior.payplay.PayPlayApplication;
import com.senior.payplay.core.PaymentFacade;
import com.senior.payplay.core.PaymentService;
import com.senior.payplay.legacy.LegacyPaymentProcessor;
import com.senior.payplay.support.AbstractPayPlayTest;
import com.senior.payplay.support.StandaloneApp;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * The startup checks (brief 3.8): an unsafe or inconsistent configuration refuses to start with an
 * {@link IllegalStateException} whose message names the property and never contains the offending value. Each case starts an
 * additional context without a web server (the checks run before any web bean matters) through {@link StandaloneApp}, whose
 * overrides are command-line arguments and therefore beat {@code application.properties}.
 */
@Timeout(180)
class StartupChecksTest {

    /** Starts a context that must be refused and returns the message of the IllegalStateException in the cause chain. */
    private static String refusal(String... overrides) {
        try (ConfigurableApplicationContext started = StandaloneApp.start(WebApplicationType.NONE, overrides)) {
            fail("the context must not start with " + List.of(overrides) + ", but " + started.getId() + " did");
            return "";
        } catch (RuntimeException e) {
            for (Throwable t = e; t != null; t = t.getCause() == t ? null : t.getCause()) {
                if (t instanceof IllegalStateException && isCheckMessage(t.getMessage())) {
                    return t.getMessage();
                }
            }
            throw new AssertionError("no startup check message in the cause chain of " + e, e);
        }
    }

    /** The checks name the property they refuse: every message mentions a payplay.* or server.* key. */
    private static boolean isCheckMessage(String message) {
        return message != null && (message.contains("payplay.") || message.contains("server."));
    }

    @Test
    void aBlankOrShortWebhookSecretIsRefusedWithoutEchoingIt() {
        String blank = refusal("payplay.webhook-secret=");
        assertTrue(blank.contains("payplay.webhook-secret"), blank);

        String shortSecret = UUID.randomUUID().toString().substring(0, 8);
        String message = refusal("payplay.webhook-secret=" + shortSecret);
        assertTrue(message.contains("payplay.webhook-secret"), message);
        assertTrue(message.contains("16"), message);
        assertFalse(message.contains(shortSecret), "the secret must never be part of the message");
    }

    @Test
    void aShortAdminTokenIsRefusedButABlankOneIsAllowed() {
        String shortToken = UUID.randomUUID().toString().substring(0, 8);
        String message = refusal("payplay.admin-token=" + shortToken);
        assertTrue(message.contains("payplay.admin-token"), message);
        assertFalse(message.contains(shortToken), "the token must never be part of the message");

        try (ConfigurableApplicationContext started = StandaloneApp.start(WebApplicationType.NONE, "payplay.admin-token=")) {
            assertTrue(started.isActive());
        }
    }

    @Test
    void theLegacyEngineNeedsLabModeAndUnknownEnginesAreRefused() {
        assertTrue(refusal("payplay.engine=legacy").contains("payplay.lab.enabled=true"));
        assertTrue(refusal("payplay.engine=legacy", "payplay.lab.enabled=false").contains("lab"));
        assertTrue(refusal("payplay.engine=turbo").contains("payplay.engine"));
    }

    @Test
    void anUnknownRoutingValueIsRefused() {
        assertTrue(refusal("payplay.routing=ROUND_ROBIN").contains("payplay.routing"));
        assertTrue(refusal("payplay.routing=by_method").contains("payplay.routing"));
        assertTrue(refusal("payplay.routing=").contains("payplay.routing"));
    }

    @Test
    void aNonLoopbackServerAddressIsRefused() {
        for (String address : List.of("0.0.0.0", "192.168.1.10", "10.0.0.5", "example.org", "::")) {
            String message = refusal("server.address=" + address);
            assertTrue(message.contains("loopback"), message);
        }
    }

    @Test
    void unknownEmptyOrRepeatedProvidersAreRefused() {
        String unknown = refusal("payplay.providers.enabled=cardco,nosuchpay");
        assertTrue(unknown.contains("payplay.providers.enabled"), unknown);
        assertTrue(unknown.contains("cardco"), "the message lists the available providers: " + unknown);
        assertTrue(refusal("payplay.providers.enabled=").contains("payplay."));
        assertTrue(refusal("payplay.providers.enabled=cardco,cardco").contains("twice"));
    }

    @Test
    void valuesOutOfRangeAreRefused() {
        assertTrue(refusal("payplay.provider.timeout-ms=0").contains("payplay.provider.timeout-ms"));
        assertTrue(refusal("payplay.provider.timeout-ms=10001").contains("payplay.provider.timeout-ms"));
        assertTrue(refusal("payplay.idempotency.wait-ms=99").contains("payplay.idempotency.wait-ms"));
        assertTrue(refusal("payplay.idempotency.wait-ms=30001").contains("payplay.idempotency.wait-ms"));
        assertTrue(refusal("payplay.reconcile.min-age-ms=-1").contains("payplay.reconcile.min-age-ms"));
        assertTrue(refusal("payplay.reconcile.min-age-ms=3600001").contains("payplay.reconcile.min-age-ms"));
    }

    @Test
    void validConfigurationsStartAndTheEngineSwitchPicksTheRightFacade() {
        try (ConfigurableApplicationContext refactored = StandaloneApp.start(WebApplicationType.NONE)) {
            assertEquals(PaymentService.class, refactored.getBean("paymentFacade", PaymentFacade.class).getClass());
        }
        try (ConfigurableApplicationContext legacy = StandaloneApp.start(WebApplicationType.NONE,
                "payplay.engine=legacy", "payplay.lab.enabled=true")) {
            assertEquals(LegacyPaymentProcessor.class, legacy.getBean("paymentFacade", PaymentFacade.class).getClass());
        }
        try (ConfigurableApplicationContext withZenPay = StandaloneApp.start(WebApplicationType.NONE,
                "payplay.providers.enabled=cardco,upinet,walletly,zenpay", "payplay.routing=FAILOVER")) {
            assertEquals(4, withZenPay.getBean("providerRegistry", com.senior.payplay.provider.ProviderRegistry.class).all().size());
            assertEquals(com.senior.payplay.provider.routing.RoutingMode.FAILOVER,
                    withZenPay.getBean("switchableRouting", com.senior.payplay.provider.routing.SwitchableRouting.class).mode());
        }
    }

    @Test
    void thePackagedDefaultsAreLoopbackSingleInstanceAndLabOff() {
        // Proves: application.properties itself is safe: a context that only supplies the (required) secret sees the defaults.
        String[] args = {"--spring.main.banner-mode=off", "--payplay.webhook-secret=" + AbstractPayPlayTest.WEBHOOK_SECRET};
        try (ConfigurableApplicationContext started = new SpringApplicationBuilder(PayPlayApplication.class)
                .web(WebApplicationType.NONE).run(args)) {
            var env = started.getEnvironment();
            assertEquals("127.0.0.1", env.getProperty("server.address"));
            assertEquals("20501", env.getProperty("server.port"));
            assertEquals("false", env.getProperty("payplay.lab.enabled"));
            assertEquals("refactored", env.getProperty("payplay.engine"));
            assertEquals("BY_METHOD", env.getProperty("payplay.routing"));
            assertEquals("cardco,upinet,walletly", env.getProperty("payplay.providers.enabled"));
            assertEquals("health", env.getProperty("management.endpoints.web.exposure.include"));
            assertNotNull(started.getBean(PayPlayProperties.class));
            assertFalse(started.getBean(PayPlayProperties.class).toString().contains(AbstractPayPlayTest.WEBHOOK_SECRET),
                    "the properties' toString must mask the secret");
        }
    }
}
