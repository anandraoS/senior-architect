package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.fee.FlatFee;
import com.senior.payplay.provider.fee.PercentFee;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProviderRegistryTest {

    private final FakeProvider cardco = new FakeProvider("cardco", Set.of(PaymentMethod.CARD), new PercentFee(200));
    private final FakeProvider upinet = new FakeProvider("upinet", Set.of(PaymentMethod.UPI), new FlatFee(0));
    private final FakeProvider zenpay = new FakeProvider("zenpay", Set.of(PaymentMethod.CARD), new FlatFee(1000));

    private static List<String> names(List<PaymentProvider> providers) {
        return providers.stream().map(PaymentProvider::name).toList();
    }

    @Test
    void allIsAscendingByNameWhateverTheInputOrder() {
        ProviderRegistry registry = new ProviderRegistry(List.of(zenpay, upinet, cardco));
        assertEquals(List.of("cardco", "upinet", "zenpay"), names(registry.all()));
    }

    @Test
    void findAnswersByExactNameOrEmpty() {
        ProviderRegistry registry = new ProviderRegistry(List.of(cardco, upinet));
        assertEquals("cardco", registry.find("cardco").orElseThrow().name());
        assertTrue(registry.find("zenpay").isEmpty());
        assertTrue(registry.find("CARDCO").isEmpty());
        assertTrue(registry.find(null).isEmpty());
    }

    @Test
    void supportingListsTheCapableProvidersAscendingByName() {
        ProviderRegistry registry = new ProviderRegistry(List.of(zenpay, upinet, cardco));
        assertEquals(List.of("cardco", "zenpay"), names(registry.supporting(PaymentMethod.CARD)));
        assertEquals(List.of("upinet"), names(registry.supporting(PaymentMethod.UPI)));
        assertTrue(registry.supporting(PaymentMethod.WALLET).isEmpty());
    }

    @Test
    void duplicateProviderNamesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ProviderRegistry(List.of(cardco, cardco)));
    }

    @Test
    void theListsAreUnmodifiable() {
        ProviderRegistry registry = new ProviderRegistry(List.of(cardco));
        assertThrows(UnsupportedOperationException.class, () -> registry.all().add(upinet));
    }
}
