package com.senior.fulfilment.api;

/**
 * API layer: the ONE place that holds the status, code and message text of every error the service can answer. Nothing else
 * in the service writes a code or a message literal.
 */
public final class ApiErrors {

    /** 400: malformed or ill-typed body, bad id, bad parameter. */
    public static final ApiError INVALID_REQUEST =
            new ApiError(400, "invalid_request", "the request is invalid");
    /** 415: the body is not application/json in UTF-8. */
    public static final ApiError UNSUPPORTED_MEDIA_TYPE =
            new ApiError(415, "unsupported_media_type", "the request must be application/json in UTF-8");
    /** 422: the lines of a shipment request are not acceptable. */
    public static final ApiError INVALID_LINES =
            new ApiError(422, "invalid_lines",
                    "lines must hold 1 to 5 entries with distinct productIds and quantities from 1 to 100");
    /** 409: the order already has a shipment for different lines. */
    public static final ApiError SHIPMENT_CONFLICT =
            new ApiError(409, "shipment_conflict", "a shipment for this orderId already exists with different lines");
    /** 404: no shipment for the order (also for an id that is not an order id). */
    public static final ApiError SHIPMENT_NOT_FOUND =
            new ApiError(404, "shipment_not_found", "the shipment does not exist");
    /** 503: lab mode FAIL. */
    public static final ApiError SERVICE_UNAVAILABLE =
            new ApiError(503, "service_unavailable", "the fulfilment service is not available");
    /** 404: unknown path, and every /lab path while the lab is off. */
    public static final ApiError NOT_FOUND =
            new ApiError(404, "not_found", "no such resource");
    /** 405: known path, wrong method. */
    public static final ApiError METHOD_NOT_ALLOWED =
            new ApiError(405, "method_not_allowed", "the method is not allowed for this resource");
    /** 500: anything unexpected; never reveals a cause. */
    public static final ApiError INTERNAL_ERROR =
            new ApiError(500, "internal_error", "an unexpected error occurred");
    /** 403: the Host header of a lab request is not loopback with the service port. */
    public static final ApiError FORBIDDEN_HOST =
            new ApiError(403, "forbidden_host", "the Host header must be 127.0.0.1 or localhost with the service port");
    /** 400: a lab POST without the X-OrderTown-Lab header. */
    public static final ApiError LAB_HEADER_REQUIRED =
            new ApiError(400, "lab_header_required", "lab POST requests need the header X-OrderTown-Lab: 1");

    private ApiErrors() {
    }

    /**
     * Any other framework-level client error (for example 406 or 413) keeps its status in the contract body.
     *
     * @param status the HTTP status chosen by the framework
     * @return an error with the generic code {@code request_error}
     */
    public static ApiError requestError(int status) {
        return new ApiError(status, "request_error", "the request could not be processed");
    }
}
