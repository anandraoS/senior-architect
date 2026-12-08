package com.senior.coinledger.application;

import com.senior.coinledger.application.port.NewEvent;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.domain.PointsEarned;
import com.senior.coinledger.domain.PointsRedeemed;
import com.senior.coinledger.domain.WalletEvent;
import com.senior.coinledger.domain.WalletRules;

import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * Serialisation and UPCASTING of wallet events (the only application class that knows JSON).
 *
 * <p>Writing always produces the CURRENT schema (version {@value #CURRENT_SCHEMA}: {@code {"points":N,"reason":"..."}}, field
 * order fixed). Reading accepts every schema version up to the current one and converts older shapes on the fly: this is
 * the upcast chain. The stored row is never rewritten, so history written years ago stays byte-for-byte as it was and the
 * domain only ever sees the current shape.
 * <ul>
 *   <li>Schema 1 {@code PointsEarned {"points":N}} becomes {@code PointsEarned(N, "LEGACY")}.</li>
 *   <li>Schema 1 {@code PointsRedeemed {"amount":N}} becomes {@code PointsRedeemed(N, "LEGACY")} (a field rename).</li>
 *   <li>Schema 2 is read as it is.</li>
 * </ul>
 * Reading is strict: duplicate or unknown or missing fields, a non-integral number or an out-of-range value, an unknown
 * event type and a schema version above the current one are all refused with {@link UnknownEventException}, because
 * guessing at an unreadable fact would corrupt every balance computed from it.
 */
public final class EventSerde {

    /** The schema version this code writes and the highest it can read. */
    public static final int CURRENT_SCHEMA = 2;

    /** Event type name of {@link PointsEarned}. */
    public static final String TYPE_EARNED = "PointsEarned";

    /** Event type name of {@link PointsRedeemed}. */
    public static final String TYPE_REDEEMED = "PointsRedeemed";

    private static final String FIELD_POINTS = "points";
    private static final String FIELD_AMOUNT = "amount";
    private static final String FIELD_REASON = "reason";

    private final ObjectMapper mapper;

    /** Creates a serde with its own strict mapper. */
    public EventSerde() {
        this(JsonMapper.builder()
                .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
                .build());
    }

    /**
     * Creates a serde around a given mapper (it should be strict like the default one).
     *
     * @param mapper the Jackson 3 mapper
     */
    public EventSerde(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * The stored type name of a domain event.
     *
     * @param event the event
     * @return {@link #TYPE_EARNED} or {@link #TYPE_REDEEMED}
     */
    public static String typeName(WalletEvent event) {
        return switch (event) {
            case PointsEarned earned -> TYPE_EARNED;
            case PointsRedeemed redeemed -> TYPE_REDEEMED;
        };
    }

    /**
     * Converts a domain event into an event to append, in the current schema.
     *
     * @param event     the domain event
     * @param commandId the idempotency key of the command
     * @return the new event (schema version 2, payload {@code {"points":N,"reason":"..."}})
     */
    public NewEvent toNew(WalletEvent event, String commandId) {
        // The reason is escaped by the mapper; the field order is written by hand so it never depends on a mapper setting.
        String payload = "{\"" + FIELD_POINTS + "\":" + event.points()
                + ",\"" + FIELD_REASON + "\":" + mapper.writeValueAsString(event.reason()) + "}";
        return new NewEvent(typeName(event), CURRENT_SCHEMA, payload, commandId);
    }

    /**
     * Builds a LEGACY (schema 1) event, as an old version of the application would have written it. Only the lab uses
     * this, to show that old rows stay readable.
     *
     * @param type      {@link #TYPE_EARNED} ({@code {"points":N}}) or {@link #TYPE_REDEEMED} ({@code {"amount":N}})
     * @param amount    the points
     * @param commandId the command id
     * @return the new event with schema version 1
     * @throws IllegalArgumentException for another type
     */
    public NewEvent legacy(String type, long amount, String commandId) {
        String payload;
        if (TYPE_EARNED.equals(type)) {
            payload = "{\"" + FIELD_POINTS + "\":" + amount + "}";
        } else if (TYPE_REDEEMED.equals(type)) {
            payload = "{\"" + FIELD_AMOUNT + "\":" + amount + "}";
        } else {
            throw new IllegalArgumentException("unknown event type");
        }
        return new NewEvent(type, 1, payload, commandId);
    }

    /**
     * Reads a stored event as a current-schema domain event, applying the upcast chain.
     *
     * @param stored the stored event
     * @return the domain event
     * @throws UnknownEventException for an unknown type, a schema version below 1 or above {@link #CURRENT_SCHEMA}, or a
     *                               payload that does not match its schema
     */
    public WalletEvent toDomain(StoredEvent stored) {
        int schema = stored.schemaVersion();
        if (schema < 1 || schema > CURRENT_SCHEMA) {
            throw new UnknownEventException("unsupported event schema version " + schema);
        }
        boolean earned = TYPE_EARNED.equals(stored.type());
        if (!earned && !TYPE_REDEEMED.equals(stored.type())) {
            throw new UnknownEventException("unknown event type " + stored.type());
        }
        JsonNode tree = parse(stored.payload());
        // To add schema 3: add a step that turns the version-2 shape into the version-3 shape and chain it here.
        CurrentFields fields = schema == 1 ? upcastV1ToV2(earned, tree) : readV2(tree);
        if (fields.points() < WalletRules.MIN_POINTS || fields.points() > WalletRules.MAX_POINTS) {
            throw new UnknownEventException("event points are out of range");
        }
        return earned
                ? new PointsEarned(fields.points(), fields.reason())
                : new PointsRedeemed(fields.points(), fields.reason());
    }

    /** The fields of the current schema, as read from any version. */
    private record CurrentFields(long points, String reason) {
    }

    /** The upcast step 1 to 2: the legacy shape gets the reason LEGACY; a redeem's field {@code amount} is renamed to points. */
    private static CurrentFields upcastV1ToV2(boolean earned, JsonNode tree) {
        String field = earned ? FIELD_POINTS : FIELD_AMOUNT;
        requireExactFields(tree, field);
        return new CurrentFields(requireLong(tree, field), WalletRules.LEGACY_REASON);
    }

    private static CurrentFields readV2(JsonNode tree) {
        requireExactFields(tree, FIELD_POINTS, FIELD_REASON);
        JsonNode reason = tree.get(FIELD_REASON);
        if (!reason.isString() || !WalletRules.validReason(reason.stringValue())) {
            throw new UnknownEventException("event payload field " + FIELD_REASON + " is not valid");
        }
        return new CurrentFields(requireLong(tree, FIELD_POINTS), reason.stringValue());
    }

    private JsonNode parse(String payload) {
        if (payload == null) {
            throw new UnknownEventException("event payload is missing");
        }
        JsonNode tree;
        try {
            tree = mapper.readTree(payload);
        } catch (JacksonException e) {
            throw new UnknownEventException("event payload is not valid JSON");
        }
        if (tree == null || !tree.isObject()) {
            throw new UnknownEventException("event payload is not a JSON object");
        }
        return tree;
    }

    /** The object must have exactly these fields: no missing one and, by the size check, no unknown one. */
    private static void requireExactFields(JsonNode tree, String... names) {
        if (tree.size() != names.length) {
            throw new UnknownEventException("event payload has an unexpected set of fields");
        }
        for (String name : names) {
            if (tree.get(name) == null) {
                throw new UnknownEventException("event payload lacks the field " + name);
            }
        }
    }

    private static long requireLong(JsonNode tree, String field) {
        JsonNode value = tree.get(field);
        if (value == null || !value.isIntegralNumber() || !value.canConvertToLong()) {
            throw new UnknownEventException("event payload field " + field + " is not an integer");
        }
        return value.longValue();
    }
}
