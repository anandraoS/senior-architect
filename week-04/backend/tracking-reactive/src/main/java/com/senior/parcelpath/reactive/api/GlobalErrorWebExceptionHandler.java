package com.senior.parcelpath.reactive.api;

import org.springframework.boot.webflux.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

/**
 * Last line of defence of the WebFlux pipeline: writes the contract error body for failures that happen outside a controller
 * method (unknown path, wrong HTTP method, unsupported media type detected while mapping, a failing filter). Implementing
 * Spring Boot's {@link ErrorWebExceptionHandler} also makes Boot's default error handler (which renders its own JSON with a
 * timestamp and path) back off, so no response of this runtime has a shape other than
 * {@code {"status":N,"error":"code","message":"text"}}. The mapping rules live in {@link ApiExceptionHandler#map(Throwable)}.
 */
@Component
@Order(-2)
public class GlobalErrorWebExceptionHandler implements ErrorWebExceptionHandler {

    private final JsonResponses responses;

    public GlobalErrorWebExceptionHandler(JsonResponses responses) {
        this.responses = responses;
    }

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable error) {
        ServerHttpResponse response = exchange.getResponse();
        if (response.isCommitted()) {
            // Too late to change anything (the client probably went away); let the framework log and close.
            return Mono.error(error);
        }
        ApiExceptionHandler.Mapped mapped = ApiExceptionHandler.map(error);
        byte[] bytes = responses.bytes(mapped.body());
        response.setStatusCode(HttpStatusCode.valueOf(mapped.status()));
        mapped.headers().forEach((name, values) -> response.getHeaders().put(name, values));
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        response.getHeaders().setContentLength(bytes.length);
        return response.writeWith(Mono.just(response.bufferFactory().wrap(bytes)));
    }
}
