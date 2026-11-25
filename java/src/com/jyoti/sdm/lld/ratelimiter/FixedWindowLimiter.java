package com.jyoti.sdm.lld.ratelimiter;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Fixed window counter: count requests per key per window (e.g. per minute).
 * Simple and memory cheap, but allows 2x the limit around window boundaries.
 */
public class FixedWindowLimiter implements RateLimiter {
    private final long limit, windowNanos;
    private final TimeSource time;
    private final ConcurrentHashMap<String, AtomicLong> counters = new ConcurrentHashMap<>();

    public FixedWindowLimiter(long limit, long windowMillis, TimeSource time) { this.limit = limit; this.windowNanos = windowMillis * 1_000_000; this.time = time; }

    @Override public boolean allow(String key) {
        long window = time.nanos() / windowNanos;
        String k = key + ":" + window;                          // in Redis: INCR key:window + EXPIRE
        long c = counters.computeIfAbsent(k, x -> new AtomicLong()).incrementAndGet();
        counters.keySet().removeIf(x -> x.startsWith(key + ":") && !x.equals(k));   // drop old windows
        return c <= limit;
    }
    @Override public String name() { return "FixedWindow"; }
}
