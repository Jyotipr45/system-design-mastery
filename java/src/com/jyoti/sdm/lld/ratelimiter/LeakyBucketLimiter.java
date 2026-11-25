package com.jyoti.sdm.lld.ratelimiter;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Leaky bucket (as a meter): water level rises by 1 per request and leaks at a constant rate.
 * Requests that would overflow are rejected. Smooths traffic to a constant output rate, no bursts.
 */
public class LeakyBucketLimiter implements RateLimiter {
    private final long capacity;
    private final double leakPerNano;
    private final TimeSource time;
    private final ConcurrentHashMap<String, double[]> state = new ConcurrentHashMap<>(); // {level, lastNanos}

    public LeakyBucketLimiter(long capacity, double leakPerSec, TimeSource time) { this.capacity = capacity; this.leakPerNano = leakPerSec / 1e9; this.time = time; }

    @Override public boolean allow(String key) {
        double[] s = state.computeIfAbsent(key, k -> new double[]{0, time.nanos()});
        synchronized (s) {
            long now = time.nanos();
            s[0] = Math.max(0, s[0] - (now - (long) s[1]) * leakPerNano);
            s[1] = now;
            if (s[0] + 1 <= capacity) { s[0] += 1; return true; }
            return false;
        }
    }
    @Override public String name() { return "LeakyBucket"; }
}
