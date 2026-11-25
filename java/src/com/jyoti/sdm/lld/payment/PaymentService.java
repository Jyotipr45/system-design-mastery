package com.jyoti.sdm.lld.payment;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Idempotent payment orchestration:
 *  - same (merchant, idempotencyKey) returns the SAME payment, never charges twice
 *  - provider chosen by a routing strategy (ordered list per method), with failover on failure
 *  - every status change goes through the state machine
 */
class PaymentService {
    private final Map<String, Payment> byIdemKey = new ConcurrentHashMap<>();
    private final Map<String, Payment> byId = new ConcurrentHashMap<>();
    private final List<PaymentProvider> providers;
    private final AtomicLong seq = new AtomicLong();

    PaymentService(List<PaymentProvider> providers) { this.providers = providers; }

    Payment pay(PaymentRequest r) {
        validate(r);
        String key = r.merchantId() + ":" + r.idempotencyKey();
        // computeIfAbsent is atomic: two concurrent retries get the same Payment object
        Payment p = byIdemKey.computeIfAbsent(key, k -> { Payment np = new Payment("P-" + seq.incrementAndGet(), r); byId.put(np.id, np); return np; });
        synchronized (p) {
            if (!p.request.equals(r)) throw new IllegalArgumentException("idempotency key reused with a different request");
            if (p.status() != PaymentStatus.CREATED) return p;          // already processed: return the stored result
            p.transition(PaymentStatus.PROCESSING, null);
            for (PaymentProvider pr : route(r.method())) {
                ProviderResponse res = pr.charge(r.amountPaise(), r.currency(), r.instrument(), key);
                if (res.success()) { p.setProvider(pr.name(), res.providerRef()); p.transition(PaymentStatus.SUCCEEDED, pr.name()); return p; }
                p.history.add("attempt via " + pr.name() + " failed: " + res.error());
                if (res.error().contains("declined")) break;               // hard decline: don't try other providers
            }
            p.setFailure("all providers failed");
            p.transition(PaymentStatus.FAILED, null);
            return p;
        }
    }

    Payment refund(String paymentId) {
        Payment p = byId.get(paymentId);
        if (p == null) throw new IllegalArgumentException("unknown payment");
        synchronized (p) {
            PaymentProvider pr = providers.stream().filter(x -> x.name().equals(p.provider())).findFirst().orElseThrow();
            ProviderResponse res = pr.refund(p.id, p.request.amountPaise());
            if (!res.success()) throw new IllegalStateException("refund failed: " + res.error());
            p.transition(PaymentStatus.REFUNDED, res.providerRef());   // throws if not SUCCEEDED
            return p;
        }
    }

    /** Routing strategy: providers that support the method, in priority order (could be cost or success-rate based). */
    private List<PaymentProvider> route(PaymentMethod m) {
        List<PaymentProvider> l = providers.stream().filter(p -> p.supports().contains(m)).toList();
        if (l.isEmpty()) throw new IllegalArgumentException("no provider for " + m);
        return l;
    }
    private void validate(PaymentRequest r) {
        if (r.amountPaise() <= 0) throw new IllegalArgumentException("amount must be positive");
        if (!r.currency().equals("INR")) throw new IllegalArgumentException("only INR supported");
        if (r.idempotencyKey() == null || r.idempotencyKey().isBlank()) throw new IllegalArgumentException("idempotency key required");
    }
}
