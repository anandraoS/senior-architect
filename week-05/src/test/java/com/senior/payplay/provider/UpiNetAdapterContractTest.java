package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.ProviderResult;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The contract for UpiNet: asynchronous (ACCEPTED_PENDING then a webhook), idempotent, no timeout keywords. */
class UpiNetAdapterContractTest extends ProviderContractTest {

    @Override
    protected String providerName() {
        return "upinet";
    }

    @Override
    protected PaymentMethod method() {
        return PaymentMethod.UPI;
    }

    @Override
    protected String okInstrument() {
        return "ok001@payplay";
    }

    @Override
    protected String declineInstrument() {
        return "fail001@payplay";
    }

    @Override
    protected boolean asynchronous() {
        return true;
    }

    @Override
    protected boolean idempotentByMerchantRef() {
        return true;
    }

    @Test
    void theConfirmationIsDeliveredToTheEmitterAfterTheChargeWasAccepted() {
        String ref = nextRef();
        ProviderResult r = chargeWith(ref, okInstrument());
        assertEquals(ProviderResult.Outcome.ACCEPTED_PENDING, r.outcome());

        ProviderTestSupport.awaitTrue("webhook emission", () -> emitter.size() == 1, 5000);
        assertTrue(emitter.bodies().get(0).contains("\"merchantRef\":\"" + ref + "\""));
        assertTrue(emitter.bodies().get(0).contains("payment.succeeded"));
    }

    @Test
    void aLostCallbackLeavesTheChargePendingButTheVendorLedgerHasTheMoney() {
        String ref = nextRef();
        ProviderResult r = chargeWith(ref, "never001@payplay");
        assertEquals(ProviderResult.Outcome.ACCEPTED_PENDING, r.outcome());
        // no webhook will ever come, but a status query (reconciliation) finds the approved charge at once
        assertEquals(ProviderResult.Outcome.APPROVED, provider.queryStatus(ref).outcome());
        assertEquals(0, emitter.size());
    }
}
