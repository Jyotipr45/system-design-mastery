package com.jyoti.sdm.lld.payment;

import java.util.ArrayList;
import java.util.List;

/** Entity with a guarded state machine. Every transition is validated and recorded. */
class Payment {
    final String id;
    final PaymentRequest request;
    private PaymentStatus status = PaymentStatus.CREATED;
    private String providerRef, provider, failureReason;
    final List<String> history = new ArrayList<>();

    Payment(String id, PaymentRequest r) { this.id = id; this.request = r; history.add("CREATED"); }

    synchronized void transition(PaymentStatus next, String note) {
        if (!status.canMoveTo(next)) throw new IllegalStateException("illegal transition " + status + " -> " + next + " for " + id);
        status = next;
        history.add(next + (note == null ? "" : " (" + note + ")"));
    }
    synchronized PaymentStatus status() { return status; }
    void setProvider(String p, String ref) { provider = p; providerRef = ref; }
    void setFailure(String f) { failureReason = f; }
    String provider() { return provider; }
    @Override public String toString() { return id + " " + status + (provider != null ? " via " + provider + " ref=" + providerRef : "") + (failureReason != null ? " reason=" + failureReason : ""); }
}
