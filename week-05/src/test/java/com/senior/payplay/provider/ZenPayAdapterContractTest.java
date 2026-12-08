package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The contract for ZenPay, the "new provider": same card grammar as CardCo, but a flat fee and its own vendor types. */
class ZenPayAdapterContractTest extends ProviderContractTest {

    @Override
    protected String providerName() {
        return "zenpay";
    }

    @Override
    protected PaymentMethod method() {
        return PaymentMethod.CARD;
    }

    @Override
    protected String okInstrument() {
        return "tok_card_ok_001";
    }

    @Override
    protected String declineInstrument() {
        return "tok_card_decline_001";
    }

    @Override
    protected boolean asynchronous() {
        return false;
    }

    @Override
    protected boolean idempotentByMerchantRef() {
        return true;
    }

    @Override
    protected Optional<String> timeoutInstrument() {
        return Optional.of("tok_card_timeout_001");
    }

    @Override
    protected Optional<String> lateInstrument() {
        return Optional.of("tok_card_late_001");
    }

    @Test
    void theFeeIsAFlatThousandMinorUnitsWhateverTheAmount() {
        assertEquals(1000, provider.capabilities().fee().feeFor(99900));
        assertEquals(1000, provider.capabilities().fee().feeFor(4950));
    }
}
