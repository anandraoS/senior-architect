package com.senior.payplay.api;

import java.io.IOException;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.senior.payplay.config.ServiceStats;
import com.senior.payplay.core.PaymentFacade;
import com.senior.payplay.core.view.WebhookResult;
import com.senior.payplay.domain.PayPlayException;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.databind.json.JsonMapper;

/**
 * {@code POST /webhooks/{provider}}: the simulated provider callback. The controller does NOT parse the body: it passes the
 * raw bytes and the {@code X-Provider-Signature} header to {@link PaymentFacade#webhook}, because the HMAC must be computed
 * over the bytes exactly as they were sent (re-serialising parsed JSON would change them). Signature, schema, duplicate and
 * state rules are the engine's (brief 3.1, webhook processing).
 *
 * <p>The webhook counters of the lab statistics are fed here: {@code applied}, {@code duplicate} and {@code ignored} from the
 * {@link WebhookResult}, {@code rejected} from a 400, 401 or 404 answer.
 */
@RestController
public class WebhookController {

    private final PaymentFacade facade;
    private final BodyReader reader;
    private final ServiceStats stats;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param facade the single seam to the payment engine
     * @param reader body reader (media type and size)
     * @param stats  counters
     * @param mapper the single web-layer mapper
     */
    public WebhookController(PaymentFacade facade, BodyReader reader, ServiceStats stats, JsonMapper mapper) {
        this.facade = facade;
        this.reader = reader;
        this.stats = stats;
        this.mapper = mapper;
    }

    /** Applies a provider callback; 200 for applied, duplicate and ignored events (a provider must get 2xx to stop retrying). */
    @PostMapping("/webhooks/{provider}")
    public ResponseEntity<String> receive(
            @PathVariable("provider") String provider,
            @RequestHeader(value = "X-Provider-Signature", required = false) String signature,
            HttpServletRequest request) throws IOException {
        reader.requireJson(request);
        byte[] raw = reader.readBytes(request);
        WebhookResult result;
        try {
            result = facade.webhook(provider, signature, raw);
        } catch (PayPlayException e) {
            int status = e.httpStatus();
            if (status == 400 || status == 401 || status == 404) {
                stats.webhookRejected();
            }
            throw e;
        }
        stats.webhookResult(result);
        return Responses.ok(mapper, result);
    }
}
