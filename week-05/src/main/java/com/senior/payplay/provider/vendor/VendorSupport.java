package com.senior.payplay.provider.vendor;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Shared timing constants and tiny helpers of the vendor simulators (package private). */
final class VendorSupport {

    /** CardCo and ZenPay keyword {@code slow}: approve after this delay. */
    static final long SLOW_APPROVAL_MS = 300;
    /** Keyword {@code timeout}: the vendor sleeps this long and never records a charge. */
    static final long TIMEOUT_SLEEP_MS = 5000;
    /** Keyword {@code late}: the charge is recorded at once, the answer comes after this delay. */
    static final long LATE_ANSWER_MS = 1500;
    /** UpiNet keywords {@code ok} and {@code fail}: confirmation delay. */
    static final long UPI_FAST_CONFIRM_MS = 200;
    /** UpiNet keyword {@code slow}: confirmation delay. */
    static final long UPI_SLOW_CONFIRM_MS = 1500;

    private VendorSupport() {
    }

    /**
     * Sleeps. On interruption the interrupt flag is restored (never swallowed) and false is returned.
     */
    static boolean sleep(long millis) {
        try {
            Thread.sleep(millis);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /** The first capture group when {@code value} matches the whole pattern, else null. */
    static String keyword(Pattern pattern, String value) {
        if (value == null) {
            return null;
        }
        Matcher m = pattern.matcher(value);
        return m.matches() ? m.group(1) : null;
    }

    /** Minimal JSON string escaping for the few values the simulators embed in a webhook body. */
    static String jsonEscape(String value) {
        StringBuilder sb = new StringBuilder(value.length() + 8);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '"' || c == '\\') {
                sb.append('\\').append(c);
            } else if (c < 0x20) {
                sb.append(String.format("\\u%04x", (int) c));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
