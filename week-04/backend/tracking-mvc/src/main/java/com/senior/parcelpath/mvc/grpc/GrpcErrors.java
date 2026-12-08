package com.senior.parcelpath.mvc.grpc;

import com.senior.parcelpath.core.api.ParcelPathException;

import io.grpc.Metadata;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;

/**
 * Maps the REST error model to gRPC (brief 3.2): the REST code decides the status ({@code invalid_*} is INVALID_ARGUMENT,
 * {@code parcel_not_found} NOT_FOUND, {@code already_delivered} FAILED_PRECONDITION, {@code deadline_exceeded}
 * DEADLINE_EXCEEDED, {@code courier_unavailable} UNAVAILABLE, {@code internal_error} INTERNAL) and the REST code string
 * itself travels in the trailer {@code error-code}, so a client can tell {@code invalid_cursor} from {@code invalid_limit}.
 */
public final class GrpcErrors {

    /** Trailer key carrying the REST error code. */
    public static final Metadata.Key<String> ERROR_CODE =
            Metadata.Key.of("error-code", Metadata.ASCII_STRING_MARSHALLER);

    private GrpcErrors() {
    }

    /**
     * Status code for a REST error: by code first, by HTTP status as fallback for codes this class does not know.
     *
     * @param e the REST-level error
     * @return the gRPC status code
     */
    public static Status.Code codeOf(ParcelPathException e) {
        String code = e.code();
        if (code.startsWith("invalid_")) {
            return Status.Code.INVALID_ARGUMENT;
        }
        switch (code) {
            case "parcel_not_found", "not_found":
                return Status.Code.NOT_FOUND;
            case "already_delivered":
                return Status.Code.FAILED_PRECONDITION;
            case "deadline_exceeded":
                return Status.Code.DEADLINE_EXCEEDED;
            case "courier_unavailable":
                return Status.Code.UNAVAILABLE;
            case "internal_error":
                return Status.Code.INTERNAL;
            default:
                break;
        }
        return switch (e.httpStatus()) {
            case 400 -> Status.Code.INVALID_ARGUMENT;
            case 401 -> Status.Code.UNAUTHENTICATED;
            case 404 -> Status.Code.NOT_FOUND;
            case 409 -> Status.Code.FAILED_PRECONDITION;
            case 502, 503 -> Status.Code.UNAVAILABLE;
            case 504 -> Status.Code.DEADLINE_EXCEEDED;
            default -> Status.Code.INTERNAL;
        };
    }

    /**
     * Converts a REST-level error into the exception to hand to {@code StreamObserver.onError}.
     *
     * @param e the REST-level error
     * @return a status exception with the description and the {@code error-code} trailer
     */
    public static StatusRuntimeException toException(ParcelPathException e) {
        Metadata trailers = new Metadata();
        trailers.put(ERROR_CODE, e.code());
        return codeOf(e).toStatus().withDescription(e.getMessage()).asRuntimeException(trailers);
    }

    /**
     * The generic answer for an unexpected failure: no internals in the description.
     *
     * @return an INTERNAL status exception with {@code error-code=internal_error}
     */
    public static StatusRuntimeException internal() {
        Metadata trailers = new Metadata();
        trailers.put(ERROR_CODE, "internal_error");
        return Status.INTERNAL.withDescription("unexpected server error").asRuntimeException(trailers);
    }
}
