package com.senior.ordertown.fulfilment;

/**
 * Module API of {@code fulfilment} and architectural PORT: the explicit interface behind which the shipping mechanism
 * hides. Two adapters exist inside the module: an in-process one and an HTTP client for the extracted
 * {@code fulfilment-service}; the configuration property {@code ordertown.fulfilment.mode} picks one. The subscriber that
 * drives the port never knows which one it holds, which is the whole point of the extraction exercise.
 *
 * <p>Contract: {@link #ship} is idempotent per order id (asking twice for the same order returns the same receipt and
 * creates no second shipment) and throws {@link FulfilmentUnavailableException} when the shipment cannot be created
 * (the remote service is down, slow, or answered something unusable).
 */
public interface FulfilmentPort {

    /**
     * Creates the shipment of an order, or returns the one that already exists for it.
     *
     * @param request the order and its lines
     * @return the receipt of the shipment
     * @throws FulfilmentUnavailableException when the shipment cannot be created
     */
    ShipmentReceipt ship(ShipmentRequest request);
}
