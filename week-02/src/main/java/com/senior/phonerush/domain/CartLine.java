package com.senior.phonerush.domain;

/** One line of a shopper's cart. Adding a line never touches stock. */
public record CartLine(String sku, int qty) {
}
