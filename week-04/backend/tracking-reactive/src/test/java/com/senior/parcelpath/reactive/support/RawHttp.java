package com.senior.parcelpath.reactive.support;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Raw socket helpers for the cases the JDK HttpClient cannot produce (a chunked request without Content-Length) or must not
 * hide (closing a connection while the server is still working). Loopback only; every read has a timeout.
 */
public final class RawHttp {

    private static final Pattern CONTENT_LENGTH = Pattern.compile("(?im)^content-length:\\s*(\\d+)\\s*$");

    private RawHttp() {
    }

    /** Opens a connection to 127.0.0.1:port with a read timeout. */
    public static Socket connect(int port, int readTimeoutMs) throws IOException {
        Socket socket = new Socket();
        socket.connect(new InetSocketAddress("127.0.0.1", port), 3_000);
        socket.setSoTimeout(readTimeoutMs);
        return socket;
    }

    /** Writes the text (ISO-8859-1) and flushes. */
    public static void send(Socket socket, String text) throws IOException {
        OutputStream out = socket.getOutputStream();
        out.write(text.getBytes(StandardCharsets.ISO_8859_1));
        out.flush();
    }

    /**
     * Sends one request and reads one response: until the header block is complete and Content-Length bytes of body arrived
     * (the error and JSON bodies of this API always carry a Content-Length), or until EOF or the read timeout.
     */
    public static String roundTrip(int port, String request, int readTimeoutMs) throws IOException {
        try (Socket socket = connect(port, readTimeoutMs)) {
            send(socket, request);
            InputStream in = socket.getInputStream();
            ByteArrayOutputStream collected = new ByteArrayOutputStream();
            byte[] chunk = new byte[2048];
            try {
                while (true) {
                    int read = in.read(chunk);
                    if (read < 0) {
                        break;
                    }
                    collected.write(chunk, 0, read);
                    if (complete(collected.toString(StandardCharsets.ISO_8859_1))) {
                        break;
                    }
                }
            } catch (SocketTimeoutException e) {
                // return whatever arrived
            }
            return collected.toString(StandardCharsets.ISO_8859_1);
        }
    }

    private static boolean complete(String text) {
        int headerEnd = text.indexOf("\r\n\r\n");
        if (headerEnd < 0) {
            return false;
        }
        Matcher matcher = CONTENT_LENGTH.matcher(text.substring(0, headerEnd + 2));
        if (!matcher.find()) {
            return false;
        }
        return text.length() - (headerEnd + 4) >= Integer.parseInt(matcher.group(1));
    }

    /** The status code of the first line of a raw response, or -1 when there is none. */
    public static int statusOf(String response) {
        if (response == null || !response.startsWith("HTTP/")) {
            return -1;
        }
        String[] parts = response.split(" ", 3);
        if (parts.length < 2) {
            return -1;
        }
        try {
            return Integer.parseInt(parts[1].trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
