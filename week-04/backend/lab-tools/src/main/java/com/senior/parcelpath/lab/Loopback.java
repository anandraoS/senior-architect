package com.senior.parcelpath.lab;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/**
 * Safety rule of the lab tools: they only ever target the local machine. GENERATED / NOT EXECUTED.
 *
 * <p>Every {@code --base}, {@code --rest} and {@code --target}/{@code --grpc} value is parsed here, before any socket is
 * opened, and rejected with a {@link Args.UsageException} (exit status 2) unless its host is exactly {@code 127.0.0.1}
 * or {@code localhost}. The host is taken from the parsed URI, never from a substring, so
 * {@code http://127.0.0.1@example.com} (host example.com) and {@code http://127.0.0.1.example.com} are refused.
 */
final class Loopback {

    private Loopback() {
    }

    /** A validated HTTP(S) origin: scheme, host and explicit port, without path. */
    record Base(String scheme, String host, int port) {
        /** The origin as text, for example {@code http://127.0.0.1:20401}; append a path starting with '/'. */
        String url() {
            return scheme + "://" + host + ":" + port;
        }
    }

    /** A validated {@code host:port} gRPC target. */
    record Target(String host, int port) {
        /** The target as text, for example {@code 127.0.0.1:20402}. */
        String text() {
            return host + ":" + port;
        }
    }

    /** True for the only two accepted host names. */
    static boolean isLoopbackHost(String host) {
        if (host == null) {
            return false;
        }
        String lower = host.toLowerCase(Locale.ROOT);
        return lower.equals("127.0.0.1") || lower.equals("localhost");
    }

    /**
     * Parses an http(s) base URL such as {@code http://127.0.0.1:20401}. No user info, path (other than "/"), query or
     * fragment is accepted.
     *
     * @param option the option name for messages, for example {@code --base}
     */
    static Base base(String option, String text) {
        URI uri;
        try {
            uri = new URI(text.trim());
        } catch (URISyntaxException e) {
            throw new Args.UsageException(option + " is not a valid URL");
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!scheme.equals("http") && !scheme.equals("https")) {
            throw new Args.UsageException(option + " must start with http:// or https://");
        }
        if (!isLoopbackHost(uri.getHost()) || uri.getUserInfo() != null) {
            throw new Args.UsageException(option + " must target 127.0.0.1 or localhost "
                    + "(lab tools only target the local machine)");
        }
        String path = uri.getRawPath();
        if ((path != null && !path.isEmpty() && !path.equals("/")) || uri.getRawQuery() != null
                || uri.getRawFragment() != null) {
            throw new Args.UsageException(option + " must be an origin without path or query");
        }
        int port = uri.getPort();
        if (port == -1) {
            port = scheme.equals("https") ? 443 : 80;
        }
        return new Base(scheme, uri.getHost().toLowerCase(Locale.ROOT), port);
    }

    /** Parses a gRPC target {@code host:port} with the same host rule. */
    static Target target(String option, String text) {
        String trimmed = text.trim();
        int colon = trimmed.lastIndexOf(':');
        if (colon <= 0 || colon == trimmed.length() - 1) {
            throw new Args.UsageException(option + " must look like 127.0.0.1:20402");
        }
        String host = trimmed.substring(0, colon);
        if (!isLoopbackHost(host)) {
            throw new Args.UsageException(option + " must target 127.0.0.1 or localhost "
                    + "(lab tools only target the local machine)");
        }
        int port;
        try {
            port = Integer.parseInt(trimmed.substring(colon + 1));
        } catch (NumberFormatException e) {
            throw new Args.UsageException(option + " has an invalid port");
        }
        if (port < 1 || port > 65535) {
            throw new Args.UsageException(option + " port must be 1..65535");
        }
        return new Target(host.toLowerCase(Locale.ROOT), port);
    }
}
