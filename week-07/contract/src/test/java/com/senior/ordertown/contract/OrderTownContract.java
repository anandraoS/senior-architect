package com.senior.ordertown.contract;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.ordertown.contract.ContractClient.Response;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * Shared black-box contract suite of OrderTown (role: the one executable definition of the HTTP contract of brief
 * section 3.1, run once against the modular app and once against the tightly coupled baseline).
 *
 * <p>The suite talks to a running server only through HTTP ({@link ContractClient}); it never starts Spring and has no
 * Spring import. A variant provides the server through two methods: {@link #baseUrl()} and
 * {@link #expectedApplication()}. Every test starts from the fixture (P1 stock 5, P2 stock 1, no orders) because
 * {@code @BeforeEach} calls {@code POST /lab/reset}; the lab endpoints therefore must be enabled
 * ({@code ordertown.lab.enabled=true}). {@code @BeforeEach} and {@code @AfterEach} also disarm the injected failure.
 *
 * <p>Deliberately NOT tested here, because the two apps differ by design: domain events, redelivery, listener failure
 * behaviour (modular: 201 with a stuck order; baseline: 500 {@code order_failed}) and the modular-only lab endpoints.
 * Those live in {@code ModularBehaviourTest} and {@code BaselineFlawTest}. Only status and the {@code error} code are
 * compared for failures; message texts are free (brief section 3). Field ORDER is asserted on the raw text where the
 * contract fixes it. GENERATED / NOT EXECUTED.
 */
public abstract class OrderTownContract {

    private static final String API = "/api/v1";
    private static final String ORDERS = API + "/orders";
    /** The header every lab POST must carry (brief section 3.1, lab guard). */
    private static final Map<String, String> LAB = Map.of("X-OrderTown-Lab", "1");

    private static final Pattern ORDER_ID = Pattern.compile("^ORD-[0-9]{6}$");
    private static final Pattern INVOICE_ID = Pattern.compile("^INV-[0-9]{6}$");
    private static final Pattern SHIPMENT_ID = Pattern.compile("^SHP-[0-9]{6}$");
    private static final Pattern TRACKING = Pattern.compile("^TRK-[0-9]{6}$");
    private static final Pattern TIMESTAMP =
            Pattern.compile("^[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}Z$");

    private static final List<String> ERROR_FIELDS = List.of("status", "error", "message");
    private static final List<String> PRODUCT_FIELDS = List.of("id", "name", "priceMinor", "currency");
    private static final List<String> STOCK_FIELDS = List.of("productId", "onHand", "reserved", "available");
    private static final List<String> ORDER_FIELDS = List.of("orderId", "customerId", "status", "lines", "totalMinor",
            "currency", "createdAt");
    private static final List<String> LINE_FIELDS = List.of("productId", "quantity", "unitPriceMinor", "lineTotalMinor");
    private static final List<String> INVOICE_FIELDS = List.of("invoiceId", "orderId", "subtotalMinor", "taxMinor",
            "totalMinor", "currency", "issuedAt");
    private static final List<String> SHIPMENT_FIELDS = List.of("shipmentId", "orderId", "carrier", "trackingCode",
            "status", "shippedAt");
    private static final List<String> CONSISTENCY_FIELDS = List.of("consistent", "violations", "products", "orders",
            "invoices", "shipments", "stuckOrders", "duplicateEventsIgnored");
    private static final List<String> DUPLICATE_FIELDS = List.of("billing", "fulfilment", "inventory", "ordering");
    private static final List<String> LAB_INFO_FIELDS = List.of("application", "fulfilmentMode", "failingListener",
            "labEnabled");

    /** A customer id value (already JSON quoted) used by the raw body builders. */
    private static final String CUSTOMER_JSON = "\"C-100\"";

    private ContractClient http;

    /** Base URL of the server under test, for example {@code http://127.0.0.1:20701}. */
    protected abstract String baseUrl();

    /** The application name the server must report in {@code /lab/info}: {@code modular} or {@code baseline}. */
    protected abstract String expectedApplication();

    @BeforeEach
    protected void resetToFixture() {
        http = new ContractClient(baseUrl());
        Response reset = labPost("/lab/reset");
        assertEquals(200, reset.status(), "POST /lab/reset must answer 200 (is lab mode enabled?): " + reset.body());
        Response none = labPost("/lab/fail?listener=none");
        assertEquals(200, none.status(), "POST /lab/fail?listener=none: " + none.body());
    }

    @AfterEach
    protected void disarmFailure() {
        if (http != null) {
            http.post("/lab/fail?listener=none", null, LAB);
        }
    }

    // ------------------------------------------------------------------------------------ products and stock

    @Test
    void productsAreListedInIdOrderWithThePinnedFields() {
        Response r = http.get(API + "/products");
        assertEquals(200, r.status(), r.body());
        JsonNode root = Json.tree(r.body());
        assertEquals(List.of("products"), Json.names(root), "products list body fields");
        JsonNode products = root.path("products");
        assertTrue(products.isArray(), "products must be an array");
        assertEquals(2, products.size(), "the fixture has exactly two products");
        assertProduct(products.path(0), "P1", "Notebook", 25000L);
        assertProduct(products.path(1), "P2", "Desk Lamp", 120000L);
        assertRawOrder(r.body(), List.of("id", "name", "priceMinor", "currency"), "product fields in the raw text");

        // GET /products/{id} returns the single object with the same fields.
        Response p1 = http.get(API + "/products/P1");
        assertEquals(200, p1.status(), p1.body());
        assertProduct(Json.tree(p1.body()), "P1", "Notebook", 25000L);
        assertRawOrder(p1.body(), PRODUCT_FIELDS, "single product fields in the raw text");
        Response p2 = http.get(API + "/products/P2");
        assertEquals(200, p2.status(), p2.body());
        assertProduct(Json.tree(p2.body()), "P2", "Desk Lamp", 120000L);
    }

    @Test
    void unknownOrIllFormedProductIdAnswers404ProductNotFound() {
        String tooLong = "A".repeat(33);
        for (String id : List.of("P9", "p1", "bad_id", "P1-x", tooLong)) {
            assertError(http.get(API + "/products/" + id), 404, "product_not_found", "GET product " + id);
            assertError(http.get(API + "/stock/" + id), 404, "product_not_found", "GET stock " + id);
        }
    }

    @Test
    void stockIsListedInProductIdOrderWithThePinnedFields() {
        Response r = http.get(API + "/stock");
        assertEquals(200, r.status(), r.body());
        JsonNode root = Json.tree(r.body());
        assertEquals(List.of("stock"), Json.names(root), "stock list body fields");
        JsonNode stock = root.path("stock");
        assertTrue(stock.isArray(), "stock must be an array");
        assertEquals(2, stock.size(), "the fixture has exactly two stock rows");
        assertStockNode(stock.path(0), "P1", 5, 0, 5);
        assertStockNode(stock.path(1), "P2", 1, 0, 1);
        assertRawOrder(r.body(), List.of("productId", "onHand", "reserved", "available"), "stock fields in the raw text");

        // GET /stock/{productId} returns the single object with the same fields.
        Response p1 = http.get(API + "/stock/P1");
        assertEquals(200, p1.status(), p1.body());
        assertStockNode(Json.tree(p1.body()), "P1", 5, 0, 5);
        assertRawOrder(p1.body(), STOCK_FIELDS, "single stock fields in the raw text");
        Response p2 = http.get(API + "/stock/P2");
        assertEquals(200, p2.status(), p2.body());
        assertStockNode(Json.tree(p2.body()), "P2", 1, 0, 1);
    }

    @Test
    void healthAnswersUpAndBodiesAreJson() {
        Response health = http.get("/actuator/health");
        assertEquals(200, health.status(), health.body());
        assertEquals("UP", Json.str(Json.tree(health.body()), "status"), "health status");

        List<Response> responses = List.of(http.get(API + "/products"), http.get(API + "/products/P9"),
                standardOrder(), http.get(API + "/orders/ORD-999999"));
        for (Response r : responses) {
            String type = r.header("Content-Type");
            assertNotNull(type, "Content-Type present for status " + r.status());
            assertTrue(type.toLowerCase().startsWith("application/json"),
                    "Content-Type must be application/json but was " + type + " for status " + r.status());
        }
    }

    // ------------------------------------------------------------------------------------- the standard order

    @Test
    void standardOrderCreatesWithTheExactBodyInContractOrder() {
        Response r = standardOrder();
        assertEquals(201, r.status(), r.body());
        JsonNode order = Json.tree(r.body());
        assertEquals(ORDER_FIELDS, Json.names(order), "order body fields and their order");
        assertRawOrder(r.body(), List.of("orderId", "customerId", "status", "lines", "productId", "quantity",
                "unitPriceMinor", "lineTotalMinor", "totalMinor", "currency", "createdAt"),
                "order fields in the raw text");
        assertEquals("ORD-000001", Json.str(order, "orderId"), "the first order after a reset");
        assertEquals("C-100", Json.str(order, "customerId"));
        assertEquals("SHIPPED", Json.str(order, "status"), "taken after all synchronous delivery finished");
        assertEquals(1, order.path("lines").size(), "one line");
        JsonNode line = order.path("lines").path(0);
        assertEquals("P1", Json.str(line, "productId"));
        assertEquals(2L, Json.num(line, "quantity"));
        assertEquals(25000L, Json.num(line, "unitPriceMinor"));
        assertEquals(50000L, Json.num(line, "lineTotalMinor"));
        assertEquals(50000L, Json.num(order, "totalMinor"), "order total is the sum of the line totals, without tax");
        assertEquals("INR", Json.str(order, "currency"));
        String createdAt = Json.str(order, "createdAt");
        assertNotNull(createdAt, "createdAt present");
        assertTrue(TIMESTAMP.matcher(createdAt).matches(), "createdAt must be UTC ISO-8601 with seconds: " + createdAt);
    }

    @Test
    void orderLinesCarryTheirFieldsInContractOrderAndKeepRequestOrder() {
        Response r = placeOrder("C-100", line("P2", 1), line("P1", 2));
        assertEquals(201, r.status(), r.body());
        JsonNode order = Json.tree(r.body());
        JsonNode lines = order.path("lines");
        assertEquals(2, lines.size(), "two lines");
        for (int i = 0; i < 2; i++) {
            assertEquals(LINE_FIELDS, Json.names(lines.path(i)), "line fields and their order");
        }
        assertEquals("P2", Json.str(lines.path(0), "productId"), "lines keep the request order");
        assertEquals(120000L, Json.num(lines.path(0), "lineTotalMinor"));
        assertEquals("P1", Json.str(lines.path(1), "productId"));
        assertEquals(50000L, Json.num(lines.path(1), "lineTotalMinor"));
        assertEquals(170000L, Json.num(order, "totalMinor"), "total of both lines");
    }

    @Test
    void standardOrderIssuesInvoiceWithTheTaxRule() {
        assertEquals(201, standardOrder().status());
        Response r = http.get(API + "/invoices/ORD-000001");
        assertEquals(200, r.status(), r.body());
        JsonNode invoice = Json.tree(r.body());
        assertEquals(INVOICE_FIELDS, Json.names(invoice), "invoice body fields and their order");
        assertRawOrder(r.body(), INVOICE_FIELDS, "invoice fields in the raw text");
        assertEquals("INV-000001", Json.str(invoice, "invoiceId"));
        assertEquals("ORD-000001", Json.str(invoice, "orderId"));
        assertEquals(50000L, Json.num(invoice, "subtotalMinor"));
        assertEquals(9000L, Json.num(invoice, "taxMinor"));
        assertEquals(59000L, Json.num(invoice, "totalMinor"));
        assertEquals("INR", Json.str(invoice, "currency"));
        assertTrue(TIMESTAMP.matcher(String.valueOf(Json.str(invoice, "issuedAt"))).matches(),
                "issuedAt must be UTC ISO-8601 with seconds: " + Json.str(invoice, "issuedAt"));
    }

    @Test
    void standardOrderCreatesTheShipment() {
        assertEquals(201, standardOrder().status());
        Response r = http.get(API + "/shipments/ORD-000001");
        assertEquals(200, r.status(), r.body());
        JsonNode shipment = Json.tree(r.body());
        assertEquals(SHIPMENT_FIELDS, Json.names(shipment), "shipment body fields and their order");
        assertRawOrder(r.body(), SHIPMENT_FIELDS, "shipment fields in the raw text");
        assertEquals("SHP-000001", Json.str(shipment, "shipmentId"));
        assertEquals("ORD-000001", Json.str(shipment, "orderId"));
        assertEquals("SIMPOST", Json.str(shipment, "carrier"));
        assertEquals("TRK-000001", Json.str(shipment, "trackingCode"));
        assertEquals("SHIPPED", Json.str(shipment, "status"));
        assertTrue(TIMESTAMP.matcher(String.valueOf(Json.str(shipment, "shippedAt"))).matches(),
                "shippedAt must be UTC ISO-8601 with seconds: " + Json.str(shipment, "shippedAt"));
    }

    @Test
    void standardOrderLeavesStockOnHandThreeAndNothingReserved() {
        assertEquals(201, standardOrder().status());
        assertStock("P1", 3, 0, 3, "after the standard order");
        assertStock("P2", 1, 0, 1, "the other product is untouched");
    }

    @Test
    void orderCanBeReadBackByIdAndEqualsTheCreatedObject() {
        Response created = standardOrder();
        assertEquals(201, created.status(), created.body());
        Response r = http.get(ORDERS + "/ORD-000001");
        assertEquals(200, r.status(), r.body());
        assertEquals(Json.tree(created.body()), Json.tree(r.body()), "GET /orders/{id} returns the 201 object");
        assertRawOrder(r.body(), List.of("orderId", "customerId", "status", "lines", "totalMinor", "currency",
                "createdAt"), "stored order fields in the raw text");
    }

    @Test
    void listsAreEmptyBeforeAnyOrder() {
        assertEquals(0, listOf(ORDERS, "orders").size(), "orders");
        assertEquals(0, listOf(API + "/invoices", "invoices").size(), "invoices");
        assertEquals(0, listOf(API + "/shipments", "shipments").size(), "shipments");
    }

    @Test
    void ordersInvoicesAndShipmentsAreListedInIdOrder() {
        assertEquals(201, placeOrder("C-100", line("P1", 1)).status());
        assertEquals(201, placeOrder("C-200", line("P1", 1)).status());

        Response orders = http.get(ORDERS);
        assertEquals(200, orders.status(), orders.body());
        assertEquals(List.of("orders"), Json.names(Json.tree(orders.body())), "orders list body fields");
        JsonNode orderList = Json.tree(orders.body()).path("orders");
        assertEquals(2, orderList.size(), "two orders");
        assertEquals("ORD-000001", Json.str(orderList.path(0), "orderId"));
        assertEquals("ORD-000002", Json.str(orderList.path(1), "orderId"));
        assertEquals("C-200", Json.str(orderList.path(1), "customerId"));
        assertEquals(ORDER_FIELDS, Json.names(orderList.path(0)), "listed order fields");

        JsonNode invoices = listOf(API + "/invoices", "invoices");
        assertEquals(2, invoices.size(), "two invoices");
        assertEquals("INV-000001", Json.str(invoices.path(0), "invoiceId"));
        assertEquals("INV-000002", Json.str(invoices.path(1), "invoiceId"));
        assertEquals("ORD-000002", Json.str(invoices.path(1), "orderId"));
        assertEquals(INVOICE_FIELDS, Json.names(invoices.path(0)), "listed invoice fields");

        JsonNode shipments = listOf(API + "/shipments", "shipments");
        assertEquals(2, shipments.size(), "two shipments");
        assertEquals("SHP-000001", Json.str(shipments.path(0), "shipmentId"));
        assertEquals("SHP-000002", Json.str(shipments.path(1), "shipmentId"));
        assertEquals("TRK-000002", Json.str(shipments.path(1), "trackingCode"));
        assertEquals(SHIPMENT_FIELDS, Json.names(shipments.path(0)), "listed shipment fields");
    }

    @Test
    void idsFollowTheDocumentedFormats() {
        JsonNode order = Json.tree(standardOrder().body());
        String orderId = Json.str(order, "orderId");
        assertNotNull(orderId);
        assertTrue(ORDER_ID.matcher(orderId).matches(), "orderId must match ^ORD-[0-9]{6}$ but was " + orderId);
        JsonNode invoice = Json.tree(http.get(API + "/invoices/" + orderId).body());
        String invoiceId = Json.str(invoice, "invoiceId");
        assertNotNull(invoiceId);
        assertTrue(INVOICE_ID.matcher(invoiceId).matches(), "invoiceId must match ^INV-[0-9]{6}$ but was " + invoiceId);
        JsonNode shipment = Json.tree(http.get(API + "/shipments/" + orderId).body());
        String shipmentId = Json.str(shipment, "shipmentId");
        String tracking = Json.str(shipment, "trackingCode");
        assertNotNull(shipmentId);
        assertNotNull(tracking);
        assertTrue(SHIPMENT_ID.matcher(shipmentId).matches(), "shipmentId must match ^SHP-[0-9]{6}$ but was " + shipmentId);
        assertTrue(TRACKING.matcher(tracking).matches(), "trackingCode must match ^TRK-[0-9]{6}$ but was " + tracking);
        assertEquals(shipmentId.substring(4), tracking.substring(4), "tracking code carries the shipment id digits");
    }

    @Test
    void customerIdsOfAllowedShapesAreAccepted() {
        for (String customer : List.of("X", "A".repeat(32), "abc-DEF-123")) {
            Response r = placeOrder(customer, line("P1", 1));
            assertEquals(201, r.status(), "customer '" + customer + "': " + r.body());
            assertEquals(customer, Json.str(Json.tree(r.body()), "customerId"), "customerId is echoed");
        }
    }

    @Test
    void jsonContentTypeWithUtf8CharsetIsAccepted() {
        Response r = http.post(ORDERS, orderBody("C-100", line("P1", 1)),
                Map.of("Content-Type", "application/json; charset=UTF-8"));
        assertEquals(201, r.status(), r.body());
    }

    // ------------------------------------------------------------------------------------------ tax rounding

    @Test
    void taxOfOneNotebookIsFourThousandFiveHundred() {
        assertEquals(201, placeOrder("C-100", line("P1", 1)).status());
        JsonNode invoice = Json.tree(http.get(API + "/invoices/ORD-000001").body());
        assertEquals(25000L, Json.num(invoice, "subtotalMinor"));
        assertEquals(4500L, Json.num(invoice, "taxMinor"));
        assertEquals(29500L, Json.num(invoice, "totalMinor"));
    }

    @Test
    void taxFollowsTheHalfUpFormulaForEveryFixtureQuantity() {
        // Quantities 1, 3 and 1 of P1 stay within the stock of 5; the formula is the contract's integer arithmetic.
        int[] quantities = {1, 3, 1};
        for (int i = 0; i < quantities.length; i++) {
            int quantity = quantities[i];
            Response order = placeOrder("C-100", line("P1", quantity));
            assertEquals(201, order.status(), order.body());
            String orderId = Json.str(Json.tree(order.body()), "orderId");
            JsonNode invoice = Json.tree(http.get(API + "/invoices/" + orderId).body());
            long subtotal = 25000L * quantity;
            long expectedTax = (subtotal * 18 + 50) / 100;
            assertEquals(subtotal, Json.num(invoice, "subtotalMinor"), "subtotal for quantity " + quantity);
            assertEquals(expectedTax, Json.num(invoice, "taxMinor"), "tax for quantity " + quantity);
            assertEquals(subtotal + expectedTax, Json.num(invoice, "totalMinor"), "total for quantity " + quantity);
        }
    }

    @Test
    void invoiceOfAMixedOrderTaxesTheSumOfAllLines() {
        Response order = placeOrder("C-100", line("P1", 1), line("P2", 1));
        assertEquals(201, order.status(), order.body());
        assertEquals(145000L, Json.num(Json.tree(order.body()), "totalMinor"), "order total");
        JsonNode invoice = Json.tree(http.get(API + "/invoices/ORD-000001").body());
        assertEquals(145000L, Json.num(invoice, "subtotalMinor"));
        assertEquals(26100L, Json.num(invoice, "taxMinor"), "(145000 * 18 + 50) / 100");
        assertEquals(171100L, Json.num(invoice, "totalMinor"));
        assertStock("P1", 4, 0, 4, "after the mixed order");
        assertStock("P2", 0, 0, 0, "after the mixed order");
    }

    // ------------------------------------------------------------------------ validation: JSON level (400, 415)

    @Test
    void nonJsonMediaTypeAnswers415() {
        String body = orderBody("C-100", line("P1", 1));
        assertError(http.post(ORDERS, body, Map.of("Content-Type", "text/plain")), 415, "unsupported_media_type",
                "text/plain");
        assertError(http.post(ORDERS, body, Map.of("Content-Type", "application/xml")), 415, "unsupported_media_type",
                "application/xml");
        assertError(http.post(ORDERS, body, Map.of("Content-Type", "application/json; charset=ISO-8859-1")), 415,
                "unsupported_media_type", "charset other than UTF-8");
        assertNothingHappened("unsupported media type");

        // The media type is judged before the body is read.
        assertError(http.post(ORDERS, "{bad", Map.of("Content-Type", "text/plain")), 415, "unsupported_media_type",
                "malformed body with the wrong media type");
        assertError(http.post(ORDERS, "", Map.of("Content-Type", "text/plain")), 415, "unsupported_media_type",
                "empty body with the wrong media type");
    }

    @Test
    void malformedJsonAnswers400InvalidRequest() {
        assertInvalidRequest("truncated object", "{\"customerId\":\"C-100\",\"lines\":[{\"productId\":\"P1\"");
        assertInvalidRequest("unquoted names", "{customerId:\"C-100\"}");
        assertInvalidRequest("not json", "not json");
        assertInvalidRequest("trailing comma",
                "{\"customerId\":\"C-100\",\"lines\":[{\"productId\":\"P1\",\"quantity\":1}],}");
        assertInvalidRequest("single quotes", "{'customerId':'C-100','lines':[]}");
        assertNothingHappened("malformed JSON");
    }

    @Test
    void trailingTokenAnswers400InvalidRequest() {
        String valid = orderBody("C-100", line("P1", 1));
        assertInvalidRequest("second object after the first", valid + " {}");
        assertInvalidRequest("garbage after the object", valid + " x");
        assertInvalidRequest("object written twice", valid + valid);
        assertNothingHappened("trailing token");
    }

    @Test
    void duplicatePropertyAnswers400InvalidRequest() {
        assertInvalidRequest("duplicate customerId",
                "{\"customerId\":\"C-100\",\"customerId\":\"C-200\",\"lines\":[" + line("P1", 1) + "]}");
        assertInvalidRequest("duplicate lines",
                "{\"customerId\":\"C-100\",\"lines\":[" + line("P1", 1) + "],\"lines\":[" + line("P1", 1) + "]}");
        assertInvalidRequest("duplicate quantity inside a line",
                "{\"customerId\":\"C-100\",\"lines\":[{\"productId\":\"P1\",\"quantity\":1,\"quantity\":1}]}");
        assertNothingHappened("duplicate property");
    }

    @Test
    void unknownFieldAnswers400InvalidRequest() {
        assertInvalidRequest("extra top-level property",
                "{\"customerId\":\"C-100\",\"lines\":[" + line("P1", 1) + "],\"note\":\"hi\"}");
        assertInvalidRequest("extra property inside a line",
                "{\"customerId\":\"C-100\",\"lines\":[{\"productId\":\"P1\",\"quantity\":1,\"price\":1}]}");
        assertInvalidRequest("misspelled property",
                "{\"customerID\":\"C-100\",\"lines\":[" + line("P1", 1) + "]}");
        assertNothingHappened("unknown field");
    }

    @Test
    void stringQuantityAnswers400InvalidRequest() {
        assertInvalidRequest("string quantity", rawOrder(CUSTOMER_JSON, "[" + rawLine("\"P1\"", "\"2\"") + "]"));
        assertInvalidRequest("empty string quantity", rawOrder(CUSTOMER_JSON, "[" + rawLine("\"P1\"", "\"\"") + "]"));
        assertNothingHappened("string quantity");
    }

    @Test
    void quantityBeyondIntRangeAnswers400InvalidRequest() {
        for (String huge : List.of("2147483648", "99999999999999999999", "-2147483649", "9223372036854775807")) {
            assertInvalidRequest("quantity " + huge, rawOrder(CUSTOMER_JSON, "[" + rawLine("\"P1\"", huge) + "]"));
        }
        assertNothingHappened("quantity beyond int");
    }

    @Test
    void otherWronglyTypedValuesAnswer400InvalidRequest() {
        assertInvalidRequest("fractional quantity", rawOrder(CUSTOMER_JSON, "[" + rawLine("\"P1\"", "2.5") + "]"));
        assertInvalidRequest("boolean quantity", rawOrder(CUSTOMER_JSON, "[" + rawLine("\"P1\"", "true") + "]"));
        assertInvalidRequest("null quantity", rawOrder(CUSTOMER_JSON, "[" + rawLine("\"P1\"", "null") + "]"));
        assertInvalidRequest("array quantity", rawOrder(CUSTOMER_JSON, "[" + rawLine("\"P1\"", "[2]") + "]"));
        assertInvalidRequest("object quantity", rawOrder(CUSTOMER_JSON, "[" + rawLine("\"P1\"", "{}") + "]"));
        assertInvalidRequest("numeric productId", rawOrder(CUSTOMER_JSON, "[" + rawLine("5", "1") + "]"));
        assertInvalidRequest("null productId", rawOrder(CUSTOMER_JSON, "[" + rawLine("null", "1") + "]"));
        assertInvalidRequest("numeric customerId", rawOrder("5", "[" + line("P1", 1) + "]"));
        assertInvalidRequest("null customerId", rawOrder("null", "[" + line("P1", 1) + "]"));
        assertInvalidRequest("array customerId", rawOrder("[]", "[" + line("P1", 1) + "]"));
        assertInvalidRequest("object customerId", rawOrder("{}", "[" + line("P1", 1) + "]"));
        assertNothingHappened("wrongly typed values");
    }

    @Test
    void linesThatAreNotAnArrayOfObjectsAnswer400InvalidRequest() {
        assertInvalidRequest("lines is an object", rawOrder(CUSTOMER_JSON, "{}"));
        assertInvalidRequest("lines is a string", rawOrder(CUSTOMER_JSON, "\"P1\""));
        assertInvalidRequest("lines is null", rawOrder(CUSTOMER_JSON, "null"));
        assertInvalidRequest("lines is a number", rawOrder(CUSTOMER_JSON, "5"));
        assertInvalidRequest("a line is a number", rawOrder(CUSTOMER_JSON, "[5]"));
        assertInvalidRequest("a line is a string", rawOrder(CUSTOMER_JSON, "[\"P1\"]"));
        assertInvalidRequest("a line is null", rawOrder(CUSTOMER_JSON, "[null]"));
        assertInvalidRequest("a line is an array", rawOrder(CUSTOMER_JSON, "[[]]"));
        assertNothingHappened("lines of the wrong shape");
    }

    @Test
    void missingFieldAnswers400InvalidRequest() {
        assertInvalidRequest("no customerId", "{\"lines\":[" + line("P1", 1) + "]}");
        assertInvalidRequest("no lines", "{\"customerId\":\"C-100\"}");
        assertInvalidRequest("no productId", "{\"customerId\":\"C-100\",\"lines\":[{\"quantity\":1}]}");
        assertInvalidRequest("no quantity", "{\"customerId\":\"C-100\",\"lines\":[{\"productId\":\"P1\"}]}");
        assertInvalidRequest("empty object", "{}");
        assertNothingHappened("missing field");
    }

    @Test
    void emptyAndNonObjectBodiesAnswer400InvalidRequest() {
        assertInvalidRequest("empty body", "");
        assertInvalidRequest("whitespace only body", "   ");
        assertInvalidRequest("array body", "[]");
        assertInvalidRequest("number body", "12");
        assertInvalidRequest("null body", "null");
        assertInvalidRequest("string body", "\"text\"");
        assertNothingHappened("empty or non-object body");
    }

    @Test
    void idsThatDoNotMatchTheirRegexAnswer400InvalidRequest() {
        String[] badCustomers = {"", "bad id", "C_100", "C-100;", "A".repeat(33), "C-100\\n"};
        for (String customer : badCustomers) {
            assertInvalidRequest("customerId '" + customer + "'",
                    rawOrder("\"" + customer + "\"", "[" + line("P1", 1) + "]"));
        }
        String[] badProducts = {"", "bad_id", "P 1", "P1;", "A".repeat(33), "P1\\n"};
        for (String product : badProducts) {
            assertInvalidRequest("productId '" + product + "'",
                    rawOrder(CUSTOMER_JSON, "[" + rawLine("\"" + product + "\"", "1") + "]"));
        }
        assertNothingHappened("invalid ids");
    }

    @Test
    void idPatternsAreJudgedBeforeTheLineRules() {
        assertInvalidRequest("bad id twice would be invalid_lines if ids were not checked first",
                orderBody("C-100", line("bad_id", 1), line("bad_id", 1)));
        assertInvalidRequest("six lines with one bad id",
                orderBody("C-100", line("P1", 1), line("P2", 1), line("P3", 1), line("P4", 1), line("P5", 1),
                        line("bad_id", 1)));
        assertInvalidRequest("bad customerId with no lines", rawOrder("\"bad id\"", "[]"));
        assertNothingHappened("id patterns first");
    }

    // ---------------------------------------------------------------------- validation: business rules (422, 404)

    @Test
    void noLinesOrMoreThanFiveLinesAnswer422InvalidLinesBeforeProductExistence() {
        assertError(placeOrder("C-100"), 422, "invalid_lines", "empty lines array");
        // Only two products exist, so lines 3..6 name products that do not exist: invalid_lines must win over
        // product_not_found (order of checks, brief section 3.1).
        Response six = placeOrder("C-100", line("P1", 1), line("P2", 1), line("P3", 1), line("P4", 1), line("P5", 1),
                line("P6", 1));
        assertError(six, 422, "invalid_lines", "six lines");
        Response sixBadQuantity = placeOrder("C-100", line("P1", 0), line("P2", 0), line("P3", 0), line("P4", 0),
                line("P5", 0), line("P6", 0));
        assertError(sixBadQuantity, 422, "invalid_lines", "six lines with bad quantities: invalid_lines first");
        assertNothingHappened("six lines");
    }

    @Test
    void exactlyFiveLinesPassTheLineCountRule() {
        // Five distinct unknown products: the line count is fine, so the first failure is the product lookup.
        Response five = placeOrder("C-100", line("P3", 1), line("P4", 1), line("P5", 1), line("P6", 1), line("P7", 1));
        assertError(five, 404, "product_not_found", "five lines are allowed");
        assertNothingHappened("five lines");
    }

    @Test
    void duplicateProductAnswers422InvalidLines() {
        assertError(placeOrder("C-100", line("P1", 1), line("P1", 1)), 422, "invalid_lines", "P1 twice");
        assertError(placeOrder("C-100", line("P1", 1), line("P2", 1), line("P1", 1)), 422, "invalid_lines",
                "P1 twice with P2 between");
        assertError(placeOrder("C-100", line("P1", 0), line("P1", 1)), 422, "invalid_lines",
                "duplicate judged before quantity");
        assertError(placeOrder("C-100", line("P9", 1), line("P9", 1)), 422, "invalid_lines",
                "duplicate judged before product existence");
        assertNothingHappened("duplicate product");
    }

    @Test
    void quantityBelowOneOrAboveHundredAnswers422InvalidQuantity() {
        for (int quantity : new int[] {0, -1, 101, Integer.MAX_VALUE, Integer.MIN_VALUE}) {
            assertError(placeOrder("C-100", line("P1", quantity)), 422, "invalid_quantity", "quantity " + quantity);
        }
        assertNothingHappened("invalid quantities");
    }

    @Test
    void firstBadQuantityDecidesAndComesBeforeProductExistence() {
        assertError(placeOrder("C-100", line("P9", 0)), 422, "invalid_quantity",
                "quantity before product existence");
        assertError(placeOrder("C-100", line("P1", 1), line("P2", 101)), 422, "invalid_quantity",
                "a bad second line");
        assertError(placeOrder("C-100", line("P1", 101), line("P9", 1)), 422, "invalid_quantity",
                "a bad first line before an unknown second product");
        assertNothingHappened("first bad quantity");
    }

    @Test
    void quantityBoundariesOneAndHundredPassTheRangeCheck() {
        assertEquals(201, placeOrder("C-100", line("P1", 1)).status(), "quantity 1 is valid");
        assertError(placeOrder("C-100", line("P1", 100)), 422, "insufficient_stock",
                "quantity 100 passes the range check and fails on stock");
        assertStock("P1", 4, 0, 4, "only the quantity 1 order took stock");
    }

    @Test
    void unknownProductAnswers404ProductNotFound() {
        assertError(placeOrder("C-100", line("P9", 1)), 404, "product_not_found", "unknown product");
        assertError(placeOrder("C-100", line("P1", 1), line("P9", 1)), 404, "product_not_found",
                "unknown product on the second line");
        assertNothingHappened("unknown product");
    }

    @Test
    void productExistenceIsJudgedBeforeStock() {
        assertError(placeOrder("C-100", line("P1", 100), line("P9", 1)), 404, "product_not_found",
                "an unknown later product beats insufficient stock on an earlier line");
        assertNothingHappened("existence before stock");
    }

    @Test
    void insufficientStockForNotebookQuantitySixOrDeskLampQuantityTwoAnswers422() {
        assertError(placeOrder("C-100", line("P1", 6)), 422, "insufficient_stock", "P1 quantity 6");
        assertNothingHappened("insufficient P1 stock");
        assertError(placeOrder("C-100", line("P2", 2)), 422, "insufficient_stock", "P2 quantity 2");
        assertNothingHappened("insufficient P2 stock");
    }

    @Test
    void orderOfExactlyTheStockSucceedsAndThenNothingIsLeft() {
        Response all = placeOrder("C-100", line("P1", 5));
        assertEquals(201, all.status(), all.body());
        assertStock("P1", 0, 0, 0, "after buying all five notebooks");
        assertError(placeOrder("C-100", line("P1", 1)), 422, "insufficient_stock", "nothing left");
        Response lamp = placeOrder("C-100", line("P2", 1));
        assertEquals(201, lamp.status(), lamp.body());
        assertStock("P2", 0, 0, 0, "after buying the only lamp");
        assertError(placeOrder("C-100", line("P2", 1)), 422, "insufficient_stock", "no lamp left");
    }

    @Test
    void allOrNothingWhenAnyLineFails() {
        assertError(placeOrder("C-100", line("P1", 2), line("P2", 2)), 422, "insufficient_stock",
                "P1 can be reserved, P2 cannot");
        assertNothingHappened("second line failed");
        assertStock("P1", 5, 0, 5, "the first line must not stay reserved");
        assertError(placeOrder("C-100", line("P1", 6), line("P2", 1)), 422, "insufficient_stock", "first line fails");
        assertNothingHappened("first line failed");
        assertError(placeOrder("C-100", line("P2", 1), line("P1", 6)), 422, "insufficient_stock",
                "second line fails after the lamp was reservable");
        assertNothingHappened("lamp must not stay reserved");
        assertStock("P2", 1, 0, 1, "the lamp is still available");
    }

    @Test
    void rejectedOrderLeaksNoReservationSoALaterOrderStillSucceeds() {
        assertError(placeOrder("C-100", line("P1", 6)), 422, "insufficient_stock", "rejected");
        Response all = placeOrder("C-100", line("P1", 5));
        assertEquals(201, all.status(), "all five notebooks must still be available: " + all.body());
        assertStock("P1", 0, 0, 0, "after the later order");
        assertEquals(1, listOf(ORDERS, "orders").size(), "only the successful order is stored");
    }

    // ------------------------------------------------------------------------------------- lookups that fail

    @Test
    void unknownOrIllFormedOrderIdAnswers404OrderNotFound() {
        assertEquals(201, standardOrder().status());
        assertError(http.get(ORDERS + "/ORD-999999"), 404, "order_not_found", "unknown order id");
        for (String id : List.of("abc", "ORD-12345", "ORD-1234567", "ord-000001", "ORD-00000a")) {
            assertError(http.get(ORDERS + "/" + id), 404, "order_not_found", "ill-formed order id " + id);
        }
    }

    @Test
    void invoiceOrShipmentOfAnUnknownOrderAnswers404() {
        assertError(http.get(API + "/invoices/ORD-999999"), 404, "invoice_not_found", "no invoice for the order");
        assertError(http.get(API + "/shipments/ORD-999999"), 404, "shipment_not_found", "no shipment for the order");
    }

    // -------------------------------------------------------------------------------------- cancel transitions

    @Test
    void cancelOfAShippedOrderAnswers409InvalidTransition() {
        assertEquals(201, standardOrder().status());
        assertError(cancel("ORD-000001"), 409, "invalid_transition", "cancel of a SHIPPED order");
        JsonNode order = Json.tree(http.get(ORDERS + "/ORD-000001").body());
        assertEquals("SHIPPED", Json.str(order, "status"), "a rejected cancel changes nothing");
        assertStock("P1", 3, 0, 3, "stock after the rejected cancel");
        assertEquals(200, http.get(API + "/invoices/ORD-000001").status(), "the invoice is kept");
        assertEquals(200, http.get(API + "/shipments/ORD-000001").status(), "the shipment is kept");
    }

    @Test
    void cancelTwiceAnswers409BothTimes() {
        assertEquals(201, standardOrder().status());
        assertError(cancel("ORD-000001"), 409, "invalid_transition", "first cancel");
        assertError(cancel("ORD-000001"), 409, "invalid_transition", "second cancel");
        assertStock("P1", 3, 0, 3, "stock unchanged after two rejected cancels");
    }

    @Test
    void cancelOfAnUnknownOrMalformedOrderIdAnswers404() {
        assertEquals(201, standardOrder().status());
        assertError(cancel("ORD-999999"), 404, "order_not_found", "unknown order");
        for (String id : List.of("abc", "ORD-12345", "ord-000001", "ORD-00000a")) {
            assertError(cancel(id), 404, "order_not_found", "malformed id " + id);
        }
    }

    // --------------------------------------------------------------------------------- http level and error shape

    @Test
    void everyErrorBodyHasExactlyStatusErrorMessageInOrder() {
        assertEquals(201, standardOrder().status());
        String valid = orderBody("C-100", line("P1", 1));
        List<Response> errors = new ArrayList<>();
        errors.add(http.get(API + "/products/P9"));
        errors.add(http.get(API + "/stock/P9"));
        errors.add(http.get(ORDERS + "/ORD-999999"));
        errors.add(http.get(API + "/invoices/ORD-999999"));
        errors.add(http.get(API + "/shipments/ORD-999999"));
        errors.add(http.post(ORDERS, "{bad", Map.of()));
        errors.add(http.post(ORDERS, valid, Map.of("Content-Type", "text/plain")));
        errors.add(placeOrder("C-100"));
        errors.add(placeOrder("C-100", line("P1", 0)));
        errors.add(placeOrder("C-100", line("P9", 1)));
        errors.add(placeOrder("C-100", line("P1", 6)));
        errors.add(cancel("ORD-000001"));
        errors.add(cancel("ORD-999999"));
        errors.add(http.get(API + "/no-such-path"));
        errors.add(http.send("DELETE", API + "/products", null, Map.of()));
        errors.add(http.post("/lab/reset", null, Map.of()));
        for (Response r : errors) {
            assertTrue(r.status() >= 400, "expected an error status but got " + r.status() + " " + r.body());
            JsonNode body = Json.tree(r.body());
            assertEquals(ERROR_FIELDS, Json.names(body), "error body fields for status " + r.status() + ": " + r.body());
            assertRawOrder(r.body(), ERROR_FIELDS, "error fields in the raw text for status " + r.status());
            assertEquals((long) r.status(), Json.num(body, "status"), "body status equals the HTTP status: " + r.body());
            String message = Json.str(body, "message");
            assertNotNull(message, "message present: " + r.body());
            assertFalse(message.isBlank(), "message not blank: " + r.body());
            assertFalse(r.body().contains("Exception"), "no exception class in the body: " + r.body());
            assertFalse(r.body().contains("at com."), "no stack trace in the body: " + r.body());
        }
    }

    @Test
    void unknownPathAnswers404NotFound() {
        assertError(http.get(API + "/no-such-path"), 404, "not_found", "unknown path under the API");
        assertError(http.get("/no-such-root"), 404, "not_found", "unknown root path");
        assertError(http.get(ORDERS + "/ORD-000001/extra"), 404, "not_found", "unknown deeper order path");
        assertError(http.get(API + "/products/P1/extra"), 404, "not_found", "unknown deeper product path");
        assertError(http.get("/lab/no-such-endpoint"), 404, "not_found", "unknown lab path (lab is enabled)");
    }

    @Test
    void wrongMethodAnswers405MethodNotAllowed() {
        assertError(http.send("DELETE", API + "/products", null, Map.of()), 405, "method_not_allowed",
                "DELETE products");
        assertError(http.send("PUT", ORDERS, "{}", Map.of()), 405, "method_not_allowed", "PUT orders");
        assertError(http.post(API + "/products/P1", "{}", Map.of()), 405, "method_not_allowed", "POST one product");
        assertError(http.post(API + "/stock", "{}", Map.of()), 405, "method_not_allowed", "POST stock");
        assertError(http.post(API + "/invoices", "{}", Map.of()), 405, "method_not_allowed", "POST invoices");
        assertError(http.post(API + "/shipments", "{}", Map.of()), 405, "method_not_allowed", "POST shipments");
        assertError(http.send("DELETE", ORDERS + "/ORD-000001", null, Map.of()), 405, "method_not_allowed",
                "DELETE one order");
        assertError(http.get(ORDERS + "/ORD-000001/cancel"), 405, "method_not_allowed", "GET cancel");
    }

    // ------------------------------------------------------------------------------------------- concurrency

    @Test
    @Timeout(90)
    void tenParallelOrdersForTheOnlyLampYieldExactlyOneSuccess() throws Exception {
        List<Response> responses = parallelOrders(10, "P2");
        int created = 0;
        int rejected = 0;
        for (Response r : responses) {
            if (r.status() == 201) {
                created++;
            } else {
                assertError(r, 422, "insufficient_stock", "a losing parallel order");
                rejected++;
            }
        }
        assertEquals(1, created, "exactly one order wins the single lamp");
        assertEquals(9, rejected, "nine orders are rejected for insufficient stock");
        assertStock("P2", 0, 0, 0, "the lamp was sold exactly once and never oversold");
        assertEquals(1, listOf(ORDERS, "orders").size(), "only the winning order is stored");
        assertTrue(Json.bool(consistency(), "consistent"), "consistency after the race");
    }

    @Test
    @Timeout(90)
    void eightParallelOrdersForFiveNotebooksYieldExactlyFiveSuccesses() throws Exception {
        List<Response> responses = parallelOrders(8, "P1");
        int created = 0;
        int rejected = 0;
        for (Response r : responses) {
            if (r.status() == 201) {
                created++;
            } else {
                assertError(r, 422, "insufficient_stock", "a losing parallel order");
                rejected++;
            }
        }
        assertEquals(5, created, "exactly the five notebooks in stock are sold");
        assertEquals(3, rejected, "the other three orders are rejected");
        assertStock("P1", 0, 0, 0, "never oversold, nothing left reserved");
        assertEquals(5, listOf(ORDERS, "orders").size(), "five orders are stored");
        assertTrue(Json.bool(consistency(), "consistent"), "consistency after the race");
    }

    // ----------------------------------------------------------------------------------------- lab endpoints

    @Test
    void labResetRestoresTheFixtureAndClearsEverything() {
        assertEquals(201, standardOrder().status());
        assertEquals(201, placeOrder("C-200", line("P2", 1)).status());

        Response reset = labPost("/lab/reset");
        assertEquals(200, reset.status(), reset.body());
        JsonNode body = Json.tree(reset.body());
        assertEquals(List.of("status"), Json.names(body), "reset body fields");
        assertEquals("reset", Json.str(body, "status"));
        assertStock("P1", 5, 0, 5, "fixture after reset");
        assertStock("P2", 1, 0, 1, "fixture after reset");
        assertNothingHappened("after reset");
        assertError(http.get(ORDERS + "/ORD-000001"), 404, "order_not_found", "reset deletes the orders");

        Response again = standardOrder();
        assertEquals(201, again.status(), again.body());
        assertEquals("ORD-000001", Json.str(Json.tree(again.body()), "orderId"), "the order sequence restarts");
        assertEquals("INV-000001", Json.str(Json.tree(http.get(API + "/invoices/ORD-000001").body()), "invoiceId"),
                "the invoice sequence restarts");
        assertEquals("SHP-000001", Json.str(Json.tree(http.get(API + "/shipments/ORD-000001").body()), "shipmentId"),
                "the shipment sequence restarts");
    }

    @Test
    void labInfoNamesTheApplicationAndHasThePinnedShape() {
        Response r = http.get("/lab/info");
        assertEquals(200, r.status(), r.body());
        JsonNode info = Json.tree(r.body());
        assertEquals(LAB_INFO_FIELDS, Json.names(info), "lab info fields and their order");
        assertEquals(expectedApplication(), Json.str(info, "application"), "application");
        String mode = Json.str(info, "fulfilmentMode");
        assertTrue("in-process".equals(mode) || "remote".equals(mode), "fulfilmentMode is in-process or remote: " + mode);
        assertEquals("none", Json.str(info, "failingListener"), "failingListener after reset");
        assertTrue(Json.bool(info, "labEnabled"), "labEnabled");
        // Lab GETs need no X-OrderTown-Lab header (the helper sends none); only POSTs do.
        assertEquals(200, http.get("/lab/consistency").status(), "GET /lab/consistency without the header");
    }

    @Test
    void labPostWithoutTheLabHeaderAnswers400AndChangesNothing() {
        assertEquals(201, standardOrder().status());
        assertError(http.post("/lab/reset", null, Map.of()), 400, "lab_header_required", "reset without the header");
        assertError(http.post("/lab/reset", null, Map.of("X-OrderTown-Lab", "0")), 400, "lab_header_required",
                "reset with the wrong header value");
        assertError(http.post("/lab/fail?listener=billing", null, Map.of()), 400, "lab_header_required",
                "fail without the header");
        assertEquals(200, http.get(ORDERS + "/ORD-000001").status(), "the order survives a refused reset");
        assertEquals("none", Json.str(labInfo(), "failingListener"), "a refused fail request arms nothing");
    }

    @Test
    void labFailAcceptsTheSharedListenerNamesAndShowsThemInInfo() {
        for (String listener : List.of("billing", "fulfilment", "none")) {
            Response r = labPost("/lab/fail?listener=" + listener);
            assertEquals(200, r.status(), r.body());
            JsonNode body = Json.tree(r.body());
            assertEquals(List.of("failingListener"), Json.names(body), "fail body fields");
            assertEquals(listener, Json.str(body, "failingListener"));
            assertEquals(listener, Json.str(labInfo(), "failingListener"), "info reflects " + listener);
        }
    }

    @Test
    void labFailRejectsAnUnknownListenerAndKeepsTheSetting() {
        assertEquals(200, labPost("/lab/fail?listener=billing").status());
        assertError(labPost("/lab/fail?listener=bogus"), 400, "invalid_request", "listener=bogus");
        assertError(labPost("/lab/fail?listener=BILLING"), 400, "invalid_request", "listener names are case sensitive");
        assertEquals("billing", Json.str(labInfo(), "failingListener"), "an invalid value leaves the setting alone");
        // A lab reset disarms the (sticky) failing listener.
        assertEquals(200, labPost("/lab/reset").status());
        assertEquals("none", Json.str(labInfo(), "failingListener"), "reset disarms the failure");
    }

    @Test
    void labConsistencyHasThePinnedShapeAndIsConsistentAfterTheStandardOrder() {
        assertEquals(201, standardOrder().status());
        Response r = http.get("/lab/consistency");
        assertEquals(200, r.status(), r.body());
        JsonNode report = Json.tree(r.body());
        assertEquals(CONSISTENCY_FIELDS, Json.names(report), "consistency fields and their order");
        assertRawOrder(r.body(), CONSISTENCY_FIELDS, "consistency fields in the raw text");
        assertTrue(Json.bool(report, "consistent"), "consistent after the standard order: " + r.body());
        assertTrue(report.path("violations").isArray(), "violations is an array");
        assertEquals(0, report.path("violations").size(), "no violations: " + r.body());
        JsonNode products = report.path("products");
        assertEquals(2, products.size(), "two products");
        assertEquals(STOCK_FIELDS, Json.names(products.path(0)), "consistency product fields");
        assertStockNode(products.path(0), "P1", 3, 0, 3);
        assertStockNode(products.path(1), "P2", 1, 0, 1);
        assertEquals(1L, Json.num(report, "orders"));
        assertEquals(1L, Json.num(report, "invoices"));
        assertEquals(1L, Json.num(report, "shipments"));
        assertEquals(0L, Json.num(report, "stuckOrders"));
        JsonNode duplicates = report.path("duplicateEventsIgnored");
        assertEquals(DUPLICATE_FIELDS, Json.names(duplicates), "duplicateEventsIgnored fields and their order");
        for (String name : DUPLICATE_FIELDS) {
            assertTrue(duplicates.path(name).isIntegralNumber(), name + " counter is a number: " + r.body());
            assertTrue(Json.num(duplicates, name) >= 0L, name + " counter is not negative");
        }
    }

    @Test
    void consistencyStaysTrueAfterAMixOfAcceptedAndRejectedOrders() {
        assertEquals(201, placeOrder("C-100", line("P1", 2)).status());
        assertError(placeOrder("C-100", line("P1", 4)), 422, "insufficient_stock", "rejected");
        assertEquals(201, placeOrder("C-200", line("P1", 1), line("P2", 1)).status());
        assertError(placeOrder("C-300", line("P2", 1)), 422, "insufficient_stock", "lamp is gone");
        assertError(cancel("ORD-000001"), 409, "invalid_transition", "shipped orders cannot be cancelled");
        JsonNode report = consistency();
        assertTrue(Json.bool(report, "consistent"), "consistent after the mix: " + report);
        assertEquals(2L, Json.num(report, "orders"));
        assertEquals(2L, Json.num(report, "invoices"));
        assertEquals(2L, Json.num(report, "shipments"));
        assertStockNode(report.path("products").path(0), "P1", 2, 0, 2);
        assertStockNode(report.path("products").path(1), "P2", 0, 0, 0);
    }

    // --------------------------------------------------------------------------------------------- helpers

    private Response labPost(String path) {
        return http.post(path, null, LAB);
    }

    /** One order line as JSON text. */
    private static String line(String productId, int quantity) {
        return "{\"productId\":\"" + productId + "\",\"quantity\":" + quantity + "}";
    }

    /** An order body from a customer id and ready-made line objects. */
    private static String orderBody(String customerId, String... lines) {
        return "{\"customerId\":\"" + customerId + "\",\"lines\":[" + String.join(",", lines) + "]}";
    }

    /** A line with raw JSON values (the caller quotes strings), used to build wrongly typed requests. */
    private static String rawLine(String productJson, String quantityJson) {
        return "{\"productId\":" + productJson + ",\"quantity\":" + quantityJson + "}";
    }

    /** A body with raw JSON values for the customer id and the whole lines value. */
    private static String rawOrder(String customerJson, String linesJson) {
        return "{\"customerId\":" + customerJson + ",\"lines\":" + linesJson + "}";
    }

    private Response placeOrder(String customerId, String... lines) {
        return http.post(ORDERS, orderBody(customerId, lines), Map.of());
    }

    /** The business story: customer C-100 orders 2 x P1. */
    private Response standardOrder() {
        return placeOrder("C-100", line("P1", 2));
    }

    private Response cancel(String orderId) {
        return http.post(ORDERS + "/" + orderId + "/cancel", null, Map.of());
    }

    private JsonNode labInfo() {
        Response r = http.get("/lab/info");
        assertEquals(200, r.status(), r.body());
        return Json.tree(r.body());
    }

    private JsonNode consistency() {
        Response r = http.get("/lab/consistency");
        assertEquals(200, r.status(), r.body());
        return Json.tree(r.body());
    }

    /** GET a list endpoint and return the array under the given field. */
    private JsonNode listOf(String path, String field) {
        Response r = http.get(path);
        assertEquals(200, r.status(), path + ": " + r.body());
        JsonNode array = Json.tree(r.body()).path(field);
        assertTrue(array.isArray(), path + ": '" + field + "' must be an array: " + r.body());
        return array;
    }

    /** Places the same one-unit order {@code tasks} times at the same instant (start barrier, bounded waits). */
    private List<Response> parallelOrders(int tasks, String productId) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(tasks);
        CountDownLatch ready = new CountDownLatch(tasks);
        CountDownLatch go = new CountDownLatch(1);
        List<Response> responses = new ArrayList<>();
        try {
            List<Future<Response>> futures = new ArrayList<>();
            for (int i = 0; i < tasks; i++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    return placeOrder("C-100", line(productId, 1));
                }));
            }
            assertTrue(ready.await(20, TimeUnit.SECONDS), "all workers must be ready");
            go.countDown();
            for (Future<Response> future : futures) {
                responses.add(future.get(60, TimeUnit.SECONDS));
            }
        } finally {
            pool.shutdownNow();
        }
        return responses;
    }

    private void assertStock(String productId, int onHand, int reserved, int available, String context) {
        Response r = http.get(API + "/stock/" + productId);
        assertEquals(200, r.status(), context + ": " + r.body());
        assertStockNode(Json.tree(r.body()), productId, onHand, reserved, available, context);
    }

    private static void assertStockNode(JsonNode stock, String productId, int onHand, int reserved, int available) {
        assertStockNode(stock, productId, onHand, reserved, available, "stock of " + productId);
    }

    private static void assertStockNode(JsonNode stock, String productId, int onHand, int reserved, int available,
            String context) {
        assertEquals(STOCK_FIELDS, Json.names(stock), context + ": stock fields and their order");
        assertEquals(productId, Json.str(stock, "productId"), context + ": productId");
        assertEquals((long) onHand, Json.num(stock, "onHand"), context + ": " + productId + " onHand");
        assertEquals((long) reserved, Json.num(stock, "reserved"), context + ": " + productId + " reserved");
        assertEquals((long) available, Json.num(stock, "available"), context + ": " + productId + " available");
    }

    private static void assertProduct(JsonNode product, String id, String name, long priceMinor) {
        assertEquals(PRODUCT_FIELDS, Json.names(product), "product fields and their order");
        assertEquals(id, Json.str(product, "id"));
        assertEquals(name, Json.str(product, "name"), "name of " + id);
        assertEquals(priceMinor, Json.num(product, "priceMinor"), "price of " + id);
        assertEquals("INR", Json.str(product, "currency"), "currency of " + id);
    }

    /** Nothing happened: fixture stock, no order, no invoice, no shipment, consistent. */
    private void assertNothingHappened(String context) {
        assertEquals(0, listOf(ORDERS, "orders").size(), context + ": no order stored");
        assertEquals(0, listOf(API + "/invoices", "invoices").size(), context + ": no invoice");
        assertEquals(0, listOf(API + "/shipments", "shipments").size(), context + ": no shipment");
        assertStock("P1", 5, 0, 5, context);
        assertStock("P2", 1, 0, 1, context);
        assertTrue(Json.bool(consistency(), "consistent"), context + ": consistency report");
    }

    /** POST /orders with a valid media type must answer 400 invalid_request. */
    private void assertInvalidRequest(String label, String body) {
        assertError(http.post(ORDERS, body, Map.of()), 400, "invalid_request", label);
    }

    /** Asserts HTTP status and error code, and that the body has exactly status, error, message in that order. */
    private static void assertError(Response r, int status, String code, String context) {
        assertEquals(status, r.status(), context + ": HTTP status (body " + r.body() + ")");
        JsonNode body = Json.tree(r.body());
        assertEquals(ERROR_FIELDS, Json.names(body), context + ": error body fields (body " + r.body() + ")");
        assertEquals((long) status, Json.num(body, "status"), context + ": status field equals the HTTP status");
        assertEquals(code, Json.str(body, "error"), context + ": error code (body " + r.body() + ")");
        String message = Json.str(body, "message");
        assertNotNull(message, context + ": message present");
        assertFalse(message.isBlank(), context + ": message not blank");
    }

    /** The keys must appear in the raw text in the given order (the contract fixes the field order). */
    private static void assertRawOrder(String raw, List<String> keys, String context) {
        int last = -1;
        for (String key : keys) {
            int index = raw.indexOf("\"" + key + "\"", last + 1);
            assertTrue(index > last, context + ": key '" + key + "' missing or out of order in " + raw);
            last = index;
        }
    }
}
