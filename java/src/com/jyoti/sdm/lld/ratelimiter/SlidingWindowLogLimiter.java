package com.jyoti.sdm.lld.ratelimiter;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sliding window log: remember the timestamp of every accepted request in the last window.
 * Exact, but memory grows with the limit (one timestamp per request).
 */
public class SlidingWindowLogLimiter implements RateLimiter {
    private final long limit, windowNanos;
    private final TimeSource time;
    private final ConcurrentHashMap<String, Deque<Long>> logs = new ConcurrentHashMap<>();

    public SlidingWindowLogLimiter(long limit, long windowMillis, TimeSource time) { this.limit = limit; this.windowNanos = windowMillis * 1_000_000; this.time = time; }

    @Override public boolean allow(String key) {
        Deque<Long> log = logs.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (log) {
            long now = time.nanos();
            while (!log.isEmpty() && now - log.peekFirst() >= windowNanos) log.pollFirst();
            if (log.size() < limit) { log.addLast(now); return true; }
            return false;
        }
    }
    @Override public String name() { return "SlidingWindowLog"; }
}
