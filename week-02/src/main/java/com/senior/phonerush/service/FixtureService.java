package com.senior.phonerush.service;

import java.time.Clock;
import java.util.logging.Logger;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.phonerush.api.ApiException;
import com.senior.phonerush.config.PhoneRushProperties;
import com.senior.phonerush.repo.FixtureRepository;
import com.senior.phonerush.repo.ReservationRepository;
import com.senior.phonerush.repo.StockEventRepository;

/**
 * The deterministic fixture: one product and its stock. Startup seeding only inserts what is missing, so a restart never
 * resets stock. {@link #reset} is the explicit, destructive reset of THIS schema (carts, reservations, stock events), used
 * by scenarios to start from a known state; it is reachable only through the token-protected admin endpoint.
 */
@Service
public class FixtureService {

    public static final String PRODUCT_NAME = "PhoneRush X1";
    public static final long PRICE_MINOR = 4_999_900L;
    public static final String CURRENCY = "INR";
    public static final int MAX_STOCK = 1000;
    public static final int SHOPPERS = 10;

    private static final Logger LOG = Logger.getLogger(FixtureService.class.getName());

    private final FixtureRepository fixture;
    private final ReservationRepository reservations;
    private final StockEventRepository events;
    private final PhoneRushProperties props;
    private final TransactionTemplate tx;
    private final Clock clock;

    public FixtureService(
            FixtureRepository fixture, ReservationRepository reservations, StockEventRepository events,
            PhoneRushProperties props, PlatformTransactionManager txManager, Clock clock) {
        this.fixture = fixture;
        this.reservations = reservations;
        this.events = events;
        this.props = props;
        this.tx = new TransactionTemplate(txManager);
        this.clock = clock;
    }

    /** Inserts the product and inventory rows when absent. Runs once the application is ready. */
    @EventListener(ApplicationReadyEvent.class)
    public void ensureFixture() {
        String sku = props.fixture().sku();
        tx.executeWithoutResult(status -> {
            fixture.ensureProduct(sku, PRODUCT_NAME, PRICE_MINOR, CURRENCY);
            fixture.ensureInventory(sku, props.fixture().stock());
        });
        LOG.info("fixture ensured for " + sku);
    }

    /** Empties this schema's carts, reservations and events and sets stock to {@code stock}. */
    public int reset(int stock) {
        if (stock < 0 || stock > MAX_STOCK) {
            throw new ApiException(400, "invalid_request", "stock must be 0.." + MAX_STOCK);
        }
        String sku = props.fixture().sku();
        tx.executeWithoutResult(status -> {
            fixture.ensureProduct(sku, PRODUCT_NAME, PRICE_MINOR, CURRENCY);
            fixture.ensureInventory(sku, stock);
            events.deleteAll();
            reservations.deleteAll();
            fixture.deleteCarts();
            fixture.setStock(sku, stock);
            events.append(sku, 0, "RESET", null, clock.instant());
        });
        LOG.info("fixture reset: sku=" + sku + " stock=" + stock);
        return stock;
    }

    public String sku() {
        return props.fixture().sku();
    }
}
