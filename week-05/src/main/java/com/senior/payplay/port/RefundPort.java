package com.senior.payplay.port;

/** Interface Segregation: the refund capability on its own. */
public interface RefundPort {

    ProviderResult refund(ProviderRefund refund);
}
