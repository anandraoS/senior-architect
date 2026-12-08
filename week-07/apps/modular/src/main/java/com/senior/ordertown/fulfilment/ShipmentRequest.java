package com.senior.ordertown.fulfilment;

import java.util.List;

import com.senior.ordertown.shared.StockLine;

/**
 * Module API of {@code fulfilment}: the command handed to the {@link FulfilmentPort}. It uses the shared kernel's
 * {@link StockLine} so that the same words describe a line in events, in the port and on the wire to the extracted
 * fulfilment service.
 *
 * @param orderId the order to ship ({@code ORD-} plus six digits)
 * @param lines   what to ship (1 to 5 lines)
 */
public record ShipmentRequest(String orderId, List<StockLine> lines) {
}
