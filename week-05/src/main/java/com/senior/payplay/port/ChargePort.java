package com.senior.payplay.port;

/**
 * Interface Segregation: a client that only charges depends on only this method. May block up to the provider's own
 * timeout (the decorator chain bounds it).
 */
public interface ChargePort {

    ProviderResult charge(ProviderCharge charge);
}
