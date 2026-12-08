package com.senior.pocketbank.domain;

/** Transaction isolation requested for one transfer attempt. PostgreSQL has no real READ UNCOMMITTED, so it is not offered. */
public enum Isolation {
    READ_COMMITTED,
    REPEATABLE_READ,
    SERIALIZABLE
}
