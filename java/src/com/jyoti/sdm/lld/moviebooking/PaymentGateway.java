package com.jyoti.sdm.lld.moviebooking;

public interface PaymentGateway {
    boolean charge(String user, long amount, String idempotencyKey);
}
