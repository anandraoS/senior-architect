package com.senior.fulfilment.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Domain rules of the service, pure static functions with no framework type: request validation, the id and tracking code
 * formats, and the idempotency decision. This is the service's OWN copy of the shipment logic (ADR-010): the monolith has a
 * similar one in its fulfilment module, and nothing is shared between them; the shared contract tests catch drift.
 *
 * <p>Check order of {@link #validate}: the shape of the ids first ({@link Verdict#INVALID_REQUEST}), then the content of the
 * lines ({@link Verdict#INVALID_LINES}). Why one code for a bad quantity: the service contract has exactly one 422, and a
 * quantity outside 1..100 is a defect of the lines.
 */
public final class ShipmentRules {

    /** The only carrier of the lab. */
    public static final String CARRIER = "SIMPOST";
    /** The only status: a shipment is created already shipped. */
    public static final String STATUS = "SHIPPED";
    /** Most lines in one request. */
    public static final int MAX_LINES = 5;
    /** Smallest quantity of a line. */
    public static final int MIN_QUANTITY = 1;
    /** Largest quantity of a line. */
    public static final int MAX_QUANTITY = 100;
    /** Largest shipment sequence number (six digits). */
    public static final long MAX_SEQUENCE = 999_999L;

    private static final Pattern ORDER_ID = Pattern.compile("^ORD-[0-9]{6}$");
    private static final Pattern PRODUCT_ID = Pattern.compile("^[A-Za-z0-9-]{1,32}$");
    private static final Pattern SHIPMENT_ID = Pattern.compile("^SHP-[0-9]{6}$");
    private static final Comparator<Shipment.Line> LINE_ORDER =
            Comparator.comparing(Shipment.Line::productId).thenComparingInt(Shipment.Line::quantity);

    private ShipmentRules() {
    }

    /** Result of {@link #validate}. */
    public enum Verdict {
        /** The request may be processed. */
        OK,
        /** An id does not match its format: HTTP 400 invalid_request. */
        INVALID_REQUEST,
        /** The lines are not acceptable: HTTP 422 invalid_lines. */
        INVALID_LINES
    }

    /** What to do with a request for an order, given what the store already holds. */
    public enum Decision {
        /** No shipment exists for the order: create one (HTTP 201). */
        CREATE,
        /** A shipment exists for the same lines: answer it again (HTTP 200, Idempotent-Replay). */
        REPLAY,
        /** A shipment exists for different lines (HTTP 409 shipment_conflict). */
        CONFLICT
    }

    /**
     * Tells whether the text is an order id ({@code ORD-} plus six digits).
     *
     * @param value any text, may be null
     * @return true for a well-formed order id
     */
    public static boolean isOrderId(String value) {
        return value != null && ORDER_ID.matcher(value).matches();
    }

    /**
     * Tells whether the text is a product id (1 to 32 letters, digits or dashes).
     *
     * @param value any text, may be null
     * @return true for a well-formed product id
     */
    public static boolean isProductId(String value) {
        return value != null && PRODUCT_ID.matcher(value).matches();
    }

    /**
     * Judges a request whose JSON shape is already known to be right.
     *
     * @param orderId the order id as sent
     * @param lines   the lines as sent
     * @return OK, INVALID_REQUEST (a malformed id, or a missing order id or line list) or INVALID_LINES (no line, more than
     *         five, a repeated product, a quantity outside 1..100)
     */
    public static Verdict validate(String orderId, List<Shipment.Line> lines) {
        if (!isOrderId(orderId) || lines == null) {
            return Verdict.INVALID_REQUEST;
        }
        for (Shipment.Line line : lines) {
            if (!isProductId(line.productId())) {
                return Verdict.INVALID_REQUEST;
            }
        }
        if (lines.isEmpty() || lines.size() > MAX_LINES) {
            return Verdict.INVALID_LINES;
        }
        List<String> seen = new ArrayList<>();
        for (Shipment.Line line : lines) {
            if (line.quantity() < MIN_QUANTITY || line.quantity() > MAX_QUANTITY || seen.contains(line.productId())) {
                return Verdict.INVALID_LINES;
            }
            seen.add(line.productId());
        }
        return Verdict.OK;
    }

    /**
     * Formats a shipment id.
     *
     * @param sequence 1 to {@link #MAX_SEQUENCE}
     * @return {@code SHP-} plus six digits
     * @throws IllegalArgumentException when the sequence is outside the range
     */
    public static String shipmentId(long sequence) {
        if (sequence < 1 || sequence > MAX_SEQUENCE) {
            throw new IllegalArgumentException("shipment sequence out of range");
        }
        return String.format(Locale.ROOT, "SHP-%06d", sequence);
    }

    /**
     * Derives the tracking code of a shipment.
     *
     * @param shipmentId a well-formed shipment id
     * @return {@code TRK-} plus the six digits of the shipment id
     * @throws IllegalArgumentException when the id is not a shipment id
     */
    public static String trackingCode(String shipmentId) {
        if (shipmentId == null || !SHIPMENT_ID.matcher(shipmentId).matches()) {
            throw new IllegalArgumentException("not a shipment id");
        }
        return "TRK-" + shipmentId.substring(4);
    }

    /**
     * Builds the shipment for a new order.
     *
     * @param sequence the next sequence number
     * @param orderId  a validated order id
     * @param lines    the validated lines
     * @return the shipment, status {@code SHIPPED}, carrier {@code SIMPOST}
     */
    public static Shipment newShipment(long sequence, String orderId, List<Shipment.Line> lines) {
        String id = shipmentId(sequence);
        return new Shipment(id, orderId, CARRIER, trackingCode(id), STATUS, lines);
    }

    /**
     * The idempotency decision.
     *
     * @param existing  the shipment already stored for the order, or null
     * @param requested the lines of the new request
     * @return CREATE without a shipment, REPLAY when the lines are the same, otherwise CONFLICT
     */
    public static Decision decide(Shipment existing, List<Shipment.Line> requested) {
        if (existing == null) {
            return Decision.CREATE;
        }
        return sameLines(existing.lines(), requested) ? Decision.REPLAY : Decision.CONFLICT;
    }

    /**
     * Compares two line lists as multisets: the order of the lines does not matter, the products and quantities do.
     *
     * @param a first list
     * @param b second list
     * @return true when both hold exactly the same lines
     */
    public static boolean sameLines(List<Shipment.Line> a, List<Shipment.Line> b) {
        List<Shipment.Line> left = new ArrayList<>(a);
        List<Shipment.Line> right = new ArrayList<>(b);
        left.sort(LINE_ORDER);
        right.sort(LINE_ORDER);
        return left.equals(right);
    }
}
