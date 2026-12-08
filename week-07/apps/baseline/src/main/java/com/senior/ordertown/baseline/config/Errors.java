package com.senior.ordertown.baseline.config;

/**
 * Web plumbing (area {@code other}): the one place where each contract error code owns its status and message text.
 * Every factory returns a new {@link ApiException}; nothing here is a secret or echoes request data.
 */
public final class Errors {

    private Errors() {
    }

    /** 400 invalid_request. */
    public static ApiException invalidRequest() {
        return new ApiException(400, "invalid_request", "the request is invalid");
    }

    /** 415 unsupported_media_type. */
    public static ApiException unsupportedMediaType() {
        return new ApiException(415, "unsupported_media_type", "the request must be application/json in UTF-8");
    }

    /** 422 invalid_lines. */
    public static ApiException invalidLines() {
        return new ApiException(422, "invalid_lines", "an order needs 1 to 5 lines with distinct products");
    }

    /** 422 invalid_quantity. */
    public static ApiException invalidQuantity() {
        return new ApiException(422, "invalid_quantity", "quantity must be between 1 and 100");
    }

    /** 404 product_not_found. */
    public static ApiException productNotFound() {
        return new ApiException(404, "product_not_found", "the product does not exist");
    }

    /** 422 insufficient_stock. */
    public static ApiException insufficientStock() {
        return new ApiException(422, "insufficient_stock", "not enough stock for a line");
    }

    /** 404 order_not_found. */
    public static ApiException orderNotFound() {
        return new ApiException(404, "order_not_found", "the order does not exist");
    }

    /** 404 invoice_not_found. */
    public static ApiException invoiceNotFound() {
        return new ApiException(404, "invoice_not_found", "the invoice does not exist");
    }

    /** 404 shipment_not_found. */
    public static ApiException shipmentNotFound() {
        return new ApiException(404, "shipment_not_found", "the shipment does not exist");
    }

    /** 409 invalid_transition. */
    public static ApiException invalidTransition() {
        return new ApiException(409, "invalid_transition", "only a CONFIRMED order can be cancelled");
    }

    /** 500 order_failed: the baseline answer to an injected failure in the middle of the call chain. */
    public static ApiException orderFailed() {
        return new ApiException(500, "order_failed",
                "the order was stored but the call chain failed; earlier steps are NOT undone");
    }

    /** 404 not_found (unknown path, lab flag off). */
    public static ApiException notFound() {
        return new ApiException(404, "not_found", "no such resource");
    }

    /** 405 method_not_allowed. */
    public static ApiException methodNotAllowed() {
        return new ApiException(405, "method_not_allowed", "the method is not allowed for this resource");
    }

    /** 500 internal_error: never reveals a cause. */
    public static ApiException internalError() {
        return new ApiException(500, "internal_error", "an unexpected error occurred");
    }

    /** 403 forbidden_host (lab guard). */
    public static ApiException forbiddenHost() {
        return new ApiException(403, "forbidden_host", "the Host header must be 127.0.0.1 or localhost with the server port");
    }

    /** 400 lab_header_required (lab guard). */
    public static ApiException labHeaderRequired() {
        return new ApiException(400, "lab_header_required", "POST to /lab needs the header X-OrderTown-Lab: 1");
    }

    /**
     * Maps a framework-level client or server status to the contract error.
     *
     * @param status the status chosen by Spring
     * @return the contract error for that status
     */
    public static ApiException forFrameworkStatus(int status) {
        if (status >= 500) {
            return internalError();
        }
        return switch (status) {
            case 400 -> invalidRequest();
            case 404 -> notFound();
            case 405 -> methodNotAllowed();
            case 415 -> unsupportedMediaType();
            default -> new ApiException(status, "request_error", "the request could not be processed");
        };
    }
}
