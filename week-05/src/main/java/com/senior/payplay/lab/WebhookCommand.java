package com.senior.payplay.lab;

import java.io.IOException;
import java.io.PrintStream;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.GeneralSecurityException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Set;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * {@code webhook}: sends one simulated provider callback to the gateway, signed or deliberately mis-signed.
 * GENERATED / NOT EXECUTED.
 *
 * <p>Options: {@code --base URL --merchant-ref PAY-000001 --event payment.succeeded|payment.declined|payment.failed
 * --event-id ID (--secret-file FILE | --bad-signature) [--provider upinet]}. Exactly one of {@code --secret-file} and
 * {@code --bad-signature} must be given.
 *
 * <p>Request: {@code POST /webhooks/<provider>} with the compact body
 * {@code {"eventId":..,"merchantRef":..,"event":..}} and the header {@code X-Provider-Signature} holding the lower-case
 * hex HMAC-SHA256 of the exact body bytes. The key is the FIRST LINE of the secret file, trimmed; the secret is never
 * printed, never put on a command line and never part of any message. With {@code --bad-signature} a wrong but
 * well-formed signature (64 hex characters, all zero) is sent instead, which the gateway must answer with 401.
 *
 * <p>Output: {@code http_status}; {@code result} (the {@code result} property of the answer, else its {@code error}
 * property, else {@code none}); {@code reason} (the {@code reason} property or {@code none}); {@code body} (the answer
 * with every run of white space replaced by one underscore so that it fits on one line without spaces, cut at 2000
 * characters). Note that {@code result=done} is printed as the last line by the dispatcher, after the webhook's own
 * {@code result} line: read the FIRST {@code result=} line for the webhook outcome. A non-2xx answer is a normal
 * outcome here (exit status 0): the scenario judges it.
 */
final class WebhookCommand {

    private static final Pattern IDENTIFIER = Pattern.compile("^[A-Za-z0-9._-]{1,64}$");
    private static final int MAX_SECRET_FILE_BYTES = 4096;
    private static final int MAX_BODY_OUTPUT = 2000;
    private static final String ZERO_SIGNATURE = "0".repeat(64);

    private WebhookCommand() {
    }

    static int run(String[] argv, PrintStream out, PrintStream err) throws Exception {
        Args args = Args.parse(argv,
                Set.of("base", "provider", "merchant-ref", "event", "event-id", "secret-file"), Set.of("bad-signature"));
        Loopback.Base base = Loopback.base("--base", args.required("base"));
        String provider = args.matching("provider", "upinet", IDENTIFIER, "a provider name (letters, digits, '.', '_', '-')");
        args.required("merchant-ref");
        String merchantRef = args.matching("merchant-ref", null, IDENTIFIER, "an identifier (letters, digits, '.', '_', '-')");
        String event = args.requiredChoice("event", "payment.succeeded", "payment.declined", "payment.failed");
        args.required("event-id");
        String eventId = args.matching("event-id", null, IDENTIFIER, "an identifier (letters, digits, '.', '_', '-')");
        boolean bad = args.flag("bad-signature");
        if (bad == args.has("secret-file")) {
            throw new Args.UsageException("give exactly one of --secret-file and --bad-signature");
        }

        String json = "{\"eventId\":" + Json.quote(eventId)
                + ",\"merchantRef\":" + Json.quote(merchantRef)
                + ",\"event\":" + Json.quote(event) + "}";
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        String signature = bad ? ZERO_SIGNATURE : sign(body, readSecret(args.required("secret-file")));

        HttpClient client = Http.newClient();
        Http.Reply reply;
        try {
            reply = Http.postJson(client, base.url() + "/webhooks/" + provider, body, "X-Provider-Signature",
                    signature, Duration.ofSeconds(15));
        } finally {
            client.close();
        }

        String result = Json.stringValue(reply.body(), "result");
        if (result == null) {
            result = Json.stringValue(reply.body(), "error");
        }
        String reason = Json.stringValue(reply.body(), "reason");
        out.println("http_status=" + reply.status());
        out.println("result=" + oneLine(result == null ? "none" : result));
        out.println("reason=" + oneLine(reason == null ? "none" : reason));
        String compact = oneLine(reply.body());
        out.println("body=" + (compact.length() > MAX_BODY_OUTPUT ? compact.substring(0, MAX_BODY_OUTPUT) : compact));
        return 0;
    }

    /** First line of the file, trimmed. A missing, unreadable, oversized or blank file is a usage error. */
    static String readSecret(String file) {
        try {
            Path path = Paths.get(file);
            if (!Files.isRegularFile(path) || Files.size(path) > MAX_SECRET_FILE_BYTES) {
                throw new Args.UsageException("--secret-file must name a readable file of at most "
                        + MAX_SECRET_FILE_BYTES + " bytes");
            }
            String text = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
            int end = 0;
            while (end < text.length() && text.charAt(end) != '\n' && text.charAt(end) != '\r') {
                end++;
            }
            String secret = text.substring(0, end).trim();
            if (secret.isEmpty()) {
                throw new Args.UsageException("--secret-file has an empty first line");
            }
            return secret;
        } catch (IOException | RuntimeException e) {
            if (e instanceof Args.UsageException usage) {
                throw usage;
            }
            // deliberately no detail: the message could contain a path or content
            throw new Args.UsageException("--secret-file could not be read");
        }
    }

    /** Lower-case hex HMAC-SHA256 of {@code body}, the same algorithm as the gateway's WebhookSigner. */
    static String sign(byte[] body, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(body));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 is not available");
        }
    }

    /** Collapses every run of white space into one underscore (one key=value line, no spaces in the value). */
    static String oneLine(String text) {
        StringBuilder sb = new StringBuilder(text.length());
        boolean inSpace = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.isWhitespace(c)) {
                if (!inSpace) {
                    sb.append('_');
                }
                inSpace = true;
            } else {
                sb.append(c);
                inSpace = false;
            }
        }
        return sb.toString();
    }
}
