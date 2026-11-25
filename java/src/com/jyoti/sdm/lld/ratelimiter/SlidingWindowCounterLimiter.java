package com.jyoti.sdm.lld.ratelimiter;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Sliding window counter: keep counts for the current and previous fixed windows and
 * estimate the rolling count as  current + previous * (overlap fraction).
 * O(1) memory per key and close to exact. Used by Cloudflare.
 */
public class SlidingWindowCounterLimiter implements RateLimiter {
    private final long limit, windowNanos;
    private final TimeSource time;
    private final ConcurrentHashMap<String, long[]> state = new ConcurrentHashMap<>(); // {windowId, current, previous}

    public SlidingWindowCounterLimiter(long limit, long windowMillis, TimeSource time) { this.limit = limit; this.windowNanos = windowMillis * 1_000_000; this.time = time; }

    @Override public boolean allow(String key) {
        long[] s = state.computeIfAbsent(key, k -> new long[]{-1, 0, 0});
        synchronized (s) {
            long now = time.nanos(), w = now / windowNanos;
            if (w != s[0]) { s[2] = (w == s[0] + 1) ? s[1] : 0; s[1] = 0; s[0] = w; }
            double elapsed = (double) (now % windowNanos) / windowNanos;
            double estimated = s[1] + s[2] * (1 - elapsed);
            if (estimated + 1 <= limit) { s[1]++; return true; }
            return false;
        }
    }
    @Override public String name() { return "SlidingWindowCounter"; }
}
