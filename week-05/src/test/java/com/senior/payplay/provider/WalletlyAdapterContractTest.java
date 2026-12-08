package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.ProviderResult;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The contract for Walletly: synchronous and NOT idempotent. The only expectation that differs from the other adapters is
 * the idempotency one, and it is stated in {@link #idempotentByMerchantRef()}: Liskov holds because the difference is part
 * of the declared contract, not a surprise.
 */
class WalletlyAdapterContractTest extends ProviderContractTest {

    @Override
    protected String providerName() {
        return "walletly";
    }

    @Override
    protected PaymentMethod method() {
        return PaymentMethod.WALLET;
    }

    @Override
    protected String okInstrument() {
        return "wal_ok_001";
    }

    @Override
    protected String declineInstrument() {
        return "wal_low_001";
    }

    @Override
    protected boolean asynchronous() {
        return false;
    }

    @Override
    protected boolean idempotentByMerchantRef() {
        return false;
    }

    @Override
    protected Optional<String> timeoutInstrument() {
        return Optional.of("wal_timeout_001");
    }

    @Override
    protected Optional<String> lateInstrument() {
        return Optional.of("wal_late_001");
    }

    @Test
    void theDeclineCodeIsInsufficientBalanceAndTheFeeIsOnePercent() {
        ProviderResult r = chargeWith(nextRef(), declineInstrument());
        assertEquals("insufficient_balance", r.code());
        assertEquals(999, provider.capabilities().fee().feeFor(99900));
    }
}
