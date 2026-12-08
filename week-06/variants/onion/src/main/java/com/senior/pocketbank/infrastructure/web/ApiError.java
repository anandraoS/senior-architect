package com.senior.pocketbank.infrastructure.web;

import tools.jackson.databind.json.JsonMapper;

/**
 * Infrastructure (web adapter): the one error body of the whole HTTP surface,
 * {@code {"status":422,"error":"insufficient_funds","message":"..."}}. The component order is the field order of the
 * contract. The message never contains a stack trace, a class name or SQL.
 *
 * <p>The codes that originate in the web adapter itself (protocol problems) are built here, once; the codes of the
 * application ring come from {@code ApplicationException}.
 *
 * @param status  HTTP status, repeated in the body
 * @param error   stable machine-readable code
 * @param message human-readable, safe text
 */
public record ApiError(int status, String error, String message) {

    /** Code of an unknown path. */
    public static final String NOT_FOUND = "not_found";
    /** Code of a path that exists with another method. */
    public static final String METHOD_NOT_ALLOWED = "method_not_allowed";
    /** Code of a body that is not UTF-8 application/json. */
    public static final String UNSUPPORTED_MEDIA_TYPE = "unsupported_media_type";
    /** Code of a request the server cannot answer in a supported representation. */
    public static final String NOT_ACCEPTABLE = "not_acceptable";
    /** Code of any unexpected failure outside the transfer. */
    public static final String INTERNAL_ERROR = "internal_error";
    /** Code of a client error without a more specific code. */
    public static final String REQUEST_ERROR = "request_error";

    /** Unknown path. */
    public static ApiError notFound() {
        return new ApiError(404, NOT_FOUND, "no such resource");
    }

    /** Known path, other method. */
    public static ApiError methodNotAllowed() {
        return new ApiError(405, METHOD_NOT_ALLOWED, "the method is not allowed for this resource");
    }

    /** Body is not UTF-8 application/json. */
    public static ApiError unsupportedMediaType() {
        return new ApiError(415, UNSUPPORTED_MEDIA_TYPE, "the request body must be application/json in UTF-8");
    }

    /** Cannot produce an acceptable representation. */
    public static ApiError notAcceptable() {
        return new ApiError(406, NOT_ACCEPTABLE, "the server only produces application/json");
    }

    /** Any unexpected failure; the details go to the server log only. */
    public static ApiError internal() {
        return new ApiError(500, INTERNAL_ERROR, "an unexpected error occurred");
    }

    /** Any other client error status of the framework. */
    public static ApiError requestError(int status) {
        return new ApiError(status, REQUEST_ERROR, "the request could not be processed");
    }

    /**
     * Renders this body with the shared strict mapper (property order is the component order).
     *
     * @param mapper the single web-layer mapper
     * @return the JSON text
     */
    public String toJson(JsonMapper mapper) {
        return mapper.writeValueAsString(this);
    }
}
