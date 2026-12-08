package com.senior.payplay.config;

import java.nio.charset.StandardCharsets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;

import com.senior.payplay.core.PaymentFacade;
import com.senior.payplay.core.WebhookSigner;
import com.senior.payplay.core.view.WebhookResult;
import com.senior.payplay.domain.PayPlayException;
import com.senior.payplay.provider.WebhookEmitter;

/**
 * The simulated providers' way of calling back: signs the body with the webhook secret and hands it to
 * {@link PaymentFacade#webhook}, exactly as an HTTP callback would arrive, only without the network hop. The asynchronous
 * simulator calls {@link #emit} from its scheduler thread.
 *
 * <p>Indirection / dependency inversion: the simulators depend on the {@link WebhookEmitter} interface, not on the engine.
 * Both the engine and the signer are resolved lazily through {@link ObjectProvider}: constructing the simulators then needs
 * neither of them, which breaks the cycle {@code VendorSimulators -> emitter -> facade -> registry -> blueprints ->
 * VendorSimulators} and keeps the startup checks ahead of every bean that reads the secret.
 */
public final class InProcessWebhookEmitter implements WebhookEmitter {

    private static final Logger LOG = LoggerFactory.getLogger(InProcessWebhookEmitter.class);

    private final ObjectProvider<PaymentFacade> facade;
    private final ObjectProvider<WebhookSigner> signer;
    private final ServiceStats stats;

    /**
     * Creates the emitter.
     *
     * @param facade lazily resolved engine
     * @param signer lazily resolved signer
     * @param stats  counters (webhooks applied, duplicate, ignored, rejected)
     */
    public InProcessWebhookEmitter(ObjectProvider<PaymentFacade> facade, ObjectProvider<WebhookSigner> signer, ServiceStats stats) {
        this.facade = facade;
        this.signer = signer;
        this.stats = stats;
    }

    @Override
    public void emit(String providerName, String jsonBody) {
        try {
            byte[] body = jsonBody.getBytes(StandardCharsets.UTF_8);
            WebhookResult result = facade.getObject().webhook(providerName, signer.getObject().sign(body), body);
            stats.webhookResult(result);
        } catch (PayPlayException e) {
            // for example 404 payment_not_found after a lab reset: the provider's callback has nowhere to land
            int status = e.httpStatus();
            if (status == 400 || status == 401 || status == 404) {
                stats.webhookRejected();
            }
            LOG.debug("in-process webhook of {} was not applied: {} {}", providerName, status, e.code());
        } catch (RuntimeException e) {
            // never let a callback failure kill the simulator's scheduler thread
            LOG.warn("in-process webhook of {} failed: {}", providerName, e.getClass().getSimpleName());
        }
    }
}
