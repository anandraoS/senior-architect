package com.senior.payplay.core.view;

/** One entry of a payment's state history (the audit of the State pattern). */
public record PaymentEventView(int seq, String from, String to, String trigger, String detail, String at) {
}
