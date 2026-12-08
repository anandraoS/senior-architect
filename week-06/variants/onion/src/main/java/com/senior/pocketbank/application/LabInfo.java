package com.senior.pocketbank.application;

/**
 * Application ring DTO: what {@code GET /lab/info} reports (component order = contract field order).
 *
 * @param variant              always {@code onion}
 * @param persistence          {@code jdbc} or {@code memory}
 * @param transactionPlacement where the transaction boundary lives in this variant
 * @param failureAt            the armed failure point name, {@code NONE} when nothing is armed
 * @param labEnabled           whether lab mode is on
 */
public record LabInfo(String variant, String persistence, String transactionPlacement, String failureAt,
                      boolean labEnabled) {
}
