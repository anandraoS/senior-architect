package lab.events;

import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.*;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/** Extract only approved business fields after the operation returns successfully. */
@ControllerAdvice
public final class BusinessEventAdvice implements ResponseBodyAdvice<Object> {
    private final BusinessEvents events;

    public BusinessEventAdvice(BusinessEvents events) { this.events = events; }

    @Override public boolean supports(MethodParameter method, Class<? extends HttpMessageConverter<?>> converter) {
        return events.enabled() && method.getMethod() != null;
    }

    @Override public Object beforeBodyWrite(Object body, MethodParameter method, MediaType mediaType,
            Class<? extends HttpMessageConverter<?>> converter, ServerHttpRequest request, ServerHttpResponse response) {
        if (!(response instanceof ServletServerHttpResponse servlet) || body == null) return body;
        int status = servlet.getServletResponse().getStatus();
        if (status != 200 && status != 201) return body;
        String action = method.getDeclaringClass().getSimpleName() + "." + method.getMethod().getName();
        switch (action) {
            case "BookController.search" -> events.publish("BookSearched", null, body, "total", "engine", "catalogVersion");
            case "ReservationController.confirm" -> events.publish("OrderCreated", "reservationId", body,
                    "reservationId", "sku", "qty", "status");
            case "TrackingController.tracking" -> events.publish("ParcelTracked", "parcelId", body,
                    "parcelId", "status", "eventCount");
            default -> {
                if (status != 201) return body; // Replayed writes return 200.
                switch (action) {
                    case "TransferController.transfer" -> events.publish("MoneyTransferred", "transferId", body,
                            "transferId", "amountMinor");
                    case "TransferController.create" -> events.publish("TransferPosted", "transferId", body,
                            "transferId", "amountMinor", "status");
                    case "PaymentController.pay" -> events.publish("PaymentCompleted", "paymentId", body,
                            "paymentId", "orderId", "amount", "currency", "status");
                    case "OrderController.place" -> events.publish("OrderConfirmed", "orderId", body,
                            "orderId", "status", "totalMinor", "currency");
                    case "CommandController.earn", "LedgerController.earn", "CommandController.redeem", "LedgerController.redeem" ->
                            events.publish(action.endsWith(".earn") ? "PointsEarned" : "PointsRedeemed",
                                    "memberId", body, "eventId", "memberId", "version", "points", "balance");
                }
            }
        }
        return body;
    }
}
