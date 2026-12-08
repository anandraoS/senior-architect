package com.senior.phonerush;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.transaction.PlatformTransactionManager;

import com.senior.phonerush.admission.Admission;
import com.senior.phonerush.config.PhoneRushProperties;
import com.senior.phonerush.config.StrategyConfig;
import com.senior.phonerush.lab.LabController;
import com.senior.phonerush.service.AtomicCheckoutStrategy;
import com.senior.phonerush.service.CheckoutStrategy;
import com.senior.phonerush.service.UnsafeCheckoutStrategy;
import com.senior.phonerush.support.AbstractPhoneRushTest;
import com.senior.phonerush.support.HttpSupport.Response;

/**
 * The secure defaults, on the shared default context (lab mode OFF): lab endpoints do not exist, only {@code health} and
 * {@code metrics} are exposed by the actuator, the server is bound to loopback, and the flawed lab choices (unsafe checkout,
 * unbounded admission) are refused unless lab mode is on. The configuration checks build the typed properties by hand and
 * call the production code directly. Shares the schema {@code phonerush_test}; no parallel execution.
 */
@Timeout(60)
class SecureDefaultsTest extends AbstractPhoneRushTest {

    @Value("${server.address}")
    private String serverAddress;

    @Autowired
    private ApplicationContext context;
    @Autowired
    private PlatformTransactionManager txManager;

    private static PhoneRushProperties props(String reservationMode, int ttlSeconds, String admissionMode, boolean lab) {
        return new PhoneRushProperties(
                new PhoneRushProperties.Fixture("PHONE-001", 3),
                new PhoneRushProperties.Reservation(ttlSeconds, reservationMode),
                new PhoneRushProperties.Expiry(false, 1000, 50),
                new PhoneRushProperties.Admission(admissionMode,
                        new PhoneRushProperties.Lane(4, 8, 500), new PhoneRushProperties.Lane(4, 8, 500)),
                new PhoneRushProperties.Admin(""),
                new PhoneRushProperties.Lab(lab, 0));
    }

    private CheckoutStrategy choose(PhoneRushProperties properties) {
        return new StrategyConfig().checkoutStrategy(
                properties, inventoryRepo, carts, reservationRepo, eventsRepo, txManager, clock);
    }

    @Test
    void labEndpointsDoNotExistWhenLabModeIsOff() {
        for (String path : new String[] {
            "/lab/hold?ms=10", "/lab/slow?ms=10", "/lab/pin?ms=10", "/lab/nopin?ms=10", "/lab/context"}) {
            Response response = http.get(path);
            assertEquals(404, response.status(), path + " -> " + response.body());
        }
        assertEquals(0, context.getBeanNamesForType(LabController.class).length);
    }

    @Test
    void healthIsExposedAndReportsUp() {
        Response health = http.get("/actuator/health");
        assertEquals(200, health.status(), health.body());
        assertTrue(health.bodyContains("\"status\":\"UP\""), health.body());
    }

    @Test
    void metricsAreExposed() {
        Response metrics = http.get("/actuator/metrics");
        assertEquals(200, metrics.status(), metrics.body());
        assertTrue(metrics.bodyContains("names"), metrics.body());
    }

    @Test
    void sensitiveActuatorEndpointsAreNotExposed() {
        for (String endpoint : new String[] {"env", "beans", "heapdump", "threaddump", "mappings", "configprops",
            "loggers", "shutdown"}) {
            Response response = http.get("/actuator/" + endpoint);
            assertEquals(404, response.status(), endpoint + " -> " + response.body());
        }
    }

    @Test
    void theServerIsBoundToTheLoopbackAddress() {
        assertEquals("127.0.0.1", serverAddress);
        assertEquals("127.0.0.1", context.getEnvironment().getProperty("server.address"));
    }

    @Test
    void unboundedAdmissionIsRefusedWithoutLabModeButAcceptedWithIt() {
        for (String mode : new String[] {"unbounded", "UNBOUNDED"}) {
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> new Admission(props("atomic", 120, mode, false)));
            assertTrue(e.getMessage().contains("phonerush.lab.enabled=true"), e.getMessage());
        }
        Admission unbounded = new Admission(props("atomic", 120, "unbounded", true));
        assertEquals("unbounded", unbounded.read().stats().mode());
        Admission bounded = new Admission(props("atomic", 120, "bounded", false));
        assertEquals("bounded", bounded.checkout().stats().mode());
        assertEquals(4, bounded.checkout().stats().maxConcurrent());
    }

    @Test
    void theUnsafeCheckoutIsRefusedWithoutLabModeButAcceptedWithIt() {
        for (String mode : new String[] {"unsafe", "UNSAFE"}) {
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> choose(props(mode, 120, "bounded", false)));
            assertTrue(e.getMessage().contains("phonerush.lab.enabled=true"), e.getMessage());
        }
        assertInstanceOf(UnsafeCheckoutStrategy.class, choose(props("unsafe", 120, "bounded", true)));
        assertInstanceOf(AtomicCheckoutStrategy.class, choose(props("atomic", 120, "bounded", false)));
    }

    @Test
    void unknownModesAndAnInvalidTtlAreRefused() {
        IllegalStateException reservation = assertThrows(IllegalStateException.class,
                () -> choose(props("bogus", 120, "bounded", true)));
        assertTrue(reservation.getMessage().contains("atomic or unsafe"), reservation.getMessage());
        IllegalStateException admission = assertThrows(IllegalStateException.class,
                () -> new Admission(props("atomic", 120, "bogus", true)));
        assertTrue(admission.getMessage().contains("bounded or unbounded"), admission.getMessage());
        IllegalStateException ttl = assertThrows(IllegalStateException.class,
                () -> choose(props("atomic", 0, "bounded", false)));
        assertTrue(ttl.getMessage().contains("ttl-seconds"), ttl.getMessage());
    }

    @Test
    void theRunningApplicationUsesTheAtomicStrategyByDefault() {
        assertInstanceOf(AtomicCheckoutStrategy.class, strategy);
    }
}
