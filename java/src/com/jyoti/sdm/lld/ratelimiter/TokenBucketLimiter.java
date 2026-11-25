package com.jyoti.sdm.lld.ratelimiter;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Token bucket: a bucket holds up to `capacity` tokens and refills at `ratePerSec`.
 * Each request takes one token. Allows bursts up to capacity, then a steady rate.
 * Used by AWS API Gateway, Stripe, Guava RateLimiter (variant).
 */
public class TokenBucketLimiter implements RateLimiter {
    private final long capacity;
    private final double refillPerNano;
    private final TimeSource time;
    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();

    private static final class Bucket { double tokens; long last; Bucket(double t, long l) { tokens = t; last = l; } }

    public TokenBucketLimiter(long capacity, double ratePerSec, TimeSource time) {
        this.capacity = capacity; this.refillPerNano = ratePerSec / 1e9; this.time = time;
    }

    @Override public boolean allow(String key) {
        Bucket b = buckets.computeIfAbsent(key, k -> new Bucket(capacity, time.nanos()));
        synchronized (b) {                                     // lock only this key's bucket
            long now = time.nanos();
            b.tokens = Math.min(capacity, b.tokens + (now - b.last) * refillPerNano);   // lazy refill: no timer threads
            b.last = now;
            if (b.tokens >= 1) { b.tokens -= 1; return true; }
            return false;
        }
    }
    @Override public String name() { return "TokenBucket"; }
}
