package com.senior.phonerush.support;

import java.util.Locale;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.senior.phonerush.domain.StockView;
import com.senior.phonerush.repo.CartRepository;
import com.senior.phonerush.repo.InventoryRepository;
import com.senior.phonerush.repo.ReservationRepository;
import com.senior.phonerush.repo.StockEventRepository;
import com.senior.phonerush.service.CheckoutService;
import com.senior.phonerush.service.CheckoutStrategy;
import com.senior.phonerush.service.ConfirmService;
import com.senior.phonerush.service.ExpiryService;
import com.senior.phonerush.service.FixtureService;
import com.senior.phonerush.service.InventoryService;

/**
 * Common base of every Spring test of this project.
 *
 * <p>One real PostgreSQL, one schema ({@code phonerush_test}): all test classes share the same tables, so they MUST run
 * sequentially (the Surefire default; do not enable JUnit or Surefire parallel execution). Each test starts from a known
 * state: the clock is reset to {@link TestClockConfig#START} and {@code FixtureService.reset(3)} empties carts, reservations
 * and stock events and sets stock to 3.
 *
 * <p>The {@code @SpringBootTest} here (token set to an obviously fake value, expiry worker off, lab off) is the shared
 * default: subclasses that do not declare their own {@code @SpringBootTest} reuse ONE cached application context and
 * therefore ONE connection pool of 10. Classes that need different properties declare their own annotation and are marked
 * {@code @DirtiesContext(AFTER_CLASS)} so their pool is closed afterwards and the database never sees more than two pools at
 * once (PostgreSQL's default is 100 connections).
 *
 * <p>The database is checked before any context starts: an unreachable database or a missing password fails the class with a
 * clear message (never a skip). Spring Boot 4: no TestRestTemplate or MockMvc, tests use {@link HttpSupport}.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "phonerush.admin.token=test-token-not-a-secret",
            "phonerush.expiry.worker-enabled=false",
            "phonerush.lab.enabled=false",
            // A cold start can stall one holder for a while; a generous wait keeps the ten-request HTTP burst from being shed.
            "phonerush.admission.checkout.max-wait-ms=5000"
        })
@Import(TestClockConfig.class)
public abstract class AbstractPhoneRushTest {

    /** An obviously fake token, not a secret. */
    protected static final String TOKEN = "test-token-not-a-secret";
    protected static final String SKU = "PHONE-001";

    @Value("${local.server.port}")
    protected int port;

    @Autowired
    protected MutableClock clock;
    @Autowired
    protected JdbcClient jdbc;
    @Autowired
    protected FixtureService fixture;
    @Autowired
    protected CartRepository carts;
    @Autowired
    protected InventoryRepository inventoryRepo;
    @Autowired
    protected ReservationRepository reservationRepo;
    @Autowired
    protected StockEventRepository eventsRepo;
    @Autowired
    protected InventoryService inventoryService;
    @Autowired
    protected CheckoutService checkoutService;
    @Autowired
    protected CheckoutStrategy strategy;
    @Autowired
    protected ConfirmService confirmService;
    @Autowired
    protected ExpiryService expiry;

    protected HttpSupport http;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        DbTestSupport.springProperties().forEach((key, value) -> registry.add(key, () -> value));
    }

    @BeforeAll
    protected static void requireDatabase() {
        DbTestSupport.requireDatabase();
    }

    @BeforeEach
    protected void resetSharedState() {
        clock.setInstant(TestClockConfig.START);
        fixture.reset(3);
        http = new HttpSupport(port);
    }

    /** {@code S001}, {@code S002}, ... */
    protected static String shopper(int n) {
        return String.format(Locale.ROOT, "S%03d", n);
    }

    /** Puts one cart line (SKU {@link #SKU}) of {@code qty} for the shopper directly through the repository. */
    protected void putCart(String shopperId, int qty) {
        carts.upsert(shopperId, SKU, qty, clock.instant());
    }

    /** Cart lines of the given quantity for {@code S001}..{@code S0nn}. */
    protected void fillCarts(int shoppers, int qty) {
        for (int i = 1; i <= shoppers; i++) {
            putCart(shopper(i), qty);
        }
    }

    /** INV-STOCK view of the fixture SKU. */
    protected StockView stock() {
        return inventoryService.view(SKU);
    }

    protected long countEvents(String reason) {
        return jdbc.sql("SELECT count(*) FROM stock_events WHERE reason = :reason")
                .param("reason", reason)
                .query(Long.class)
                .single();
    }
}
