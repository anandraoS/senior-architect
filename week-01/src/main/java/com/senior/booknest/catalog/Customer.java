package com.senior.booknest.catalog;

/** A synthetic customer. The favourite genre drives the recommendation score. */
public record Customer(long id, String name, Genre favoriteGenre) {
}
