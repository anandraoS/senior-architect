package com.senior.phonerush.service;

import java.time.Clock;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.senior.phonerush.config.PhoneRushProperties;

/**
 * Background sweep. It runs even when no request arrives, so unpaid stock returns on its own. Scenarios start the
 * application with the worker disabled and call {@code POST /admin/expire} instead, so timing never decides a result.
 * The worker takes database connections directly (it is not behind an admission lane); at a pool size of 1 or 2 that is
 * visible, which is why its batch is small.
 */
@Component
public class ExpiryWorker {

    private static final Logger LOG = Logger.getLogger(ExpiryWorker.class.getName());

    private final ExpiryService service;
    private final PhoneRushProperties props;
    private final Clock clock;

    public ExpiryWorker(ExpiryService service, PhoneRushProperties props, Clock clock) {
        this.service = service;
        this.props = props;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${phonerush.expiry.interval-ms:1000}", initialDelayString = "${phonerush.expiry.interval-ms:1000}")
    public void sweep() {
        if (!props.expiry().workerEnabled()) {
            return;
        }
        try {
            int released = service.expireDue(clock.instant(), props.expiry().batch());
            if (released > 0) {
                LOG.info("expiry sweep released " + released + " reservation(s)");
            }
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "expiry sweep failed, will retry: " + e.getClass().getSimpleName());
        }
    }
}
