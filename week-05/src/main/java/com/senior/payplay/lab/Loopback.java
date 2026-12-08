package com.senior.payplay.lab;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/**
 * Safety rule of the lab tool: it only ever targets the local machine. GENERATED / NOT EXECUTED.
 *
 * <p>Every {@code --base} value is parsed here, before any socket is opened, and rejected with an
 * {@link Args.UsageException} (exit status 2) unless its host is exactly {@code 127.0.0.1} or {@code localhost}. The
 * host is taken from the parsed URI, never from a substring, so {@code http://127.0.0.1@example.com} (host
 * example.com) and {@code http://127.0.0.1.example.com} are refused. The webhook command signs a request with a
 * secret read from a file; refusing every non-local host guarantees that a typo cannot send a signed callback (or
 * anything else) to a foreign server.
 */
final class Loopback {

    private Loopback() {
    }

    /** A validated HTTP(S) origin: scheme, host and explicit port, without path. */
    record Base(String scheme, String host, int port) {
        /** The origin as text, for example {@code http://127.0.0.1:20501}; append a path starting with '/'. */
        String url() {
            return scheme + "://" + host + ":" + port;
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
     * Parses an http(s) base URL such as {@code http://127.0.0.1:20501}. No user info, path (other than "/"), query
     * or fragment is accepted.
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
}
