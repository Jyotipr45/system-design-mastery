package com.jyoti.sdm.lld.payment;

enum PaymentMethod { CARD, UPI, NETBANKING }

enum PaymentStatus {
    CREATED, PROCESSING, SUCCEEDED, FAILED, REFUNDED;
    boolean canMoveTo(PaymentStatus next) {
        return switch (this) {
            case CREATED -> next == PROCESSING;
            case PROCESSING -> next == SUCCEEDED || next == FAILED;
            case SUCCEEDED -> next == REFUNDED;
            case FAILED, REFUNDED -> false;
        };
    }
}

record PaymentRequest(String merchantId, String orderId, long amountPaise, String currency, PaymentMethod method, String instrument, String idempotencyKey) {}

record ProviderResponse(boolean success, String providerRef, String error) {}
