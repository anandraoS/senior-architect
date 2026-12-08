package com.senior.parcelpath.mvc.support;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Raw {@link Socket} access for what {@code java.net.http} refuses to do: no Content-Length, chunked request bodies, the
 * restricted {@code Connection: close} header and closing a connection on purpose. Loopback only, every call is bounded.
 */
public final class RawHttp {

    private RawHttp() {
    }

    /** A GET request with {@code Connection: close} and the given extra header lines (each without CRLF). */
    public static String getRequest(int port, String path, String... extraHeaderLines) {
        StringBuilder request = new StringBuilder()
                .append("GET ").append(path).append(" HTTP/1.1\r\n")
                .append("Host: 127.0.0.1:").append(port).append("\r\n")
                .append("Connection: close\r\n");
        for (String line : extraHeaderLines) {
            request.append(line).append("\r\n");
        }
        return request.append("\r\n").toString();
    }

    /**
     * Sends {@code request} (ISO-8859-1) and reads until the server closes the connection or {@code readTimeout} passes
     * without data. A reset after some data was received returns the data that arrived.
     */
    public static String roundTrip(int port, String request, Duration readTimeout) throws IOException {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 3000);
            socket.setSoTimeout((int) readTimeout.toMillis());
            OutputStream out = socket.getOutputStream();
            out.write(request.getBytes(StandardCharsets.ISO_8859_1));
            out.flush();
            InputStream in = socket.getInputStream();
            ByteArrayOutputStream received = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            try {
                int n;
                while ((n = in.read(chunk)) != -1) {
                    received.write(chunk, 0, n);
                }
            } catch (IOException e) {
                if (received.size() == 0) {
                    throw e;
                }
            }
            return received.toString(StandardCharsets.UTF_8);
        }
    }

    /** The status code of the first line {@code HTTP/1.1 NNN ...}, or -1 when the text is not an HTTP response. */
    public static int status(String rawResponse) {
        if (!rawResponse.startsWith("HTTP/1.") || rawResponse.length() < 12) {
            return -1;
        }
        try {
            return Integer.parseInt(rawResponse.substring(9, 12));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** Everything after the first blank line (the body as sent, chunk framing included when the response is chunked). */
    public static String body(String rawResponse) {
        int split = rawResponse.indexOf("\r\n\r\n");
        return split < 0 ? "" : rawResponse.substring(split + 4);
    }
}
