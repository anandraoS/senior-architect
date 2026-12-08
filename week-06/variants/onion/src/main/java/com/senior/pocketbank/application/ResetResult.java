package com.senior.pocketbank.application;

/**
 * Application ring DTO: the answer of a lab reset (component order = contract field order).
 *
 * @param status   always {@code reset}
 * @param accounts number of demo accounts restored
 */
public record ResetResult(String status, int accounts) {
}
