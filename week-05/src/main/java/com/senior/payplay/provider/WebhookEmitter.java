package com.senior.payplay.provider;

/**
 * The seam through which an asynchronous vendor simulation delivers its confirmation (Dependency Inversion: the
 * simulator knows only this interface, the web layer implements it by signing the body and calling the facade).
 * Called from the simulator's scheduler thread; an implementation must not block for long.
 */
public interface WebhookEmitter {

    /**
     * @param providerName the vendor's name, for example {@code upinet}
     * @param jsonBody     {@code {"eventId":"...","merchantRef":"...","event":"..."}}
     */
    void emit(String providerName, String jsonBody);
}
