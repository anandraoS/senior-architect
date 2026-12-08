package com.senior.phonerush.config;

import java.time.Clock;
import java.time.Duration;
import java.util.Locale;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

import com.senior.phonerush.repo.CartRepository;
import com.senior.phonerush.repo.InventoryRepository;
import com.senior.phonerush.repo.ReservationRepository;
import com.senior.phonerush.repo.StockEventRepository;
import com.senior.phonerush.service.AtomicCheckoutStrategy;
import com.senior.phonerush.service.CheckoutStrategy;
import com.senior.phonerush.service.UnsafeCheckoutStrategy;

/**
 * Chooses the checkout implementation. The flawed baseline cannot be selected unless lab mode is on, so a production-like
 * start can never run it by accident (the application refuses to start instead).
 */
@Configuration
public class StrategyConfig {

    @Bean
    public CheckoutStrategy checkoutStrategy(
            PhoneRushProperties props, InventoryRepository inventory, CartRepository carts,
            ReservationRepository reservations, StockEventRepository events,
            PlatformTransactionManager txManager, Clock clock) {
        if (props.reservation().ttlSeconds() < 1) {
            throw new IllegalStateException("phonerush.reservation.ttl-seconds must be at least 1");
        }
        if (props.expiry().batch() < 1 || props.expiry().intervalMs() < 50) {
            throw new IllegalStateException("phonerush.expiry.batch must be >= 1 and phonerush.expiry.interval-ms >= 50");
        }
        Duration ttl = Duration.ofSeconds(props.reservation().ttlSeconds());
        return switch (props.reservation().mode().toLowerCase(Locale.ROOT)) {
            case "atomic" -> new AtomicCheckoutStrategy(inventory, carts, reservations, events, txManager, clock, ttl);
            case "unsafe" -> {
                if (!props.lab().enabled()) {
                    throw new IllegalStateException(
                            "phonerush.reservation.mode=unsafe is a flawed lab baseline and requires phonerush.lab.enabled=true");
                }
                yield new UnsafeCheckoutStrategy(
                        inventory, carts, reservations, events, clock, ttl, Math.max(0L, props.lab().unsafeGapMs()));
            }
            default -> throw new IllegalStateException(
                    "phonerush.reservation.mode must be atomic or unsafe, was: " + props.reservation().mode());
        };
    }
}
