package com.jyoti.sdm.hld.resilience;

import java.time.Duration;
import java.util.Random;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

public class Demo {
    /* ---------------- Circuit breaker: CLOSED -> OPEN -> HALF_OPEN -> CLOSED ---------------- */
    enum State { CLOSED, OPEN, HALF_OPEN }
    static class CircuitBreaker {
        private State state = State.CLOSED;
        private int failures, halfOpenSuccesses;
        private long openedAt;
        private final int failureThreshold, successToClose; private final long openMillis;
        private final java.util.function.LongSupplier now;
        CircuitBreaker(int failureThreshold, Duration open, int successToClose, java.util.function.LongSupplier now) {
            this.failureThreshold = failureThreshold; this.openMillis = open.toMillis(); this.successToClose = successToClose; this.now = now;
        }
        synchronized <T> T call(Supplier<T> op, Supplier<T> fallback) {
            if (state == State.OPEN) {
                if (now.getAsLong() - openedAt < openMillis) return fallback.get();     // fail fast, protect the downstream
                state = State.HALF_OPEN; halfOpenSuccesses = 0;                        // let a trial request through
            }
            try {
                T r = op.get();
                if (state == State.HALF_OPEN && ++halfOpenSuccesses >= successToClose) { state = State.CLOSED; failures = 0; }
                else if (state == State.CLOSED) failures = 0;
                return r;
            } catch (RuntimeException e) {
                if (state == State.HALF_OPEN || ++failures >= failureThreshold) { state = State.OPEN; openedAt = now.getAsLong(); }
                return fallback.get();
            }
        }
        synchronized State state() { return state; }
    }

    /* ---------------- Retry with exponential backoff + full jitter ---------------- */
    static long[] backoffSchedule(int attempts, long baseMs, long capMs, Random r) {
        long[] out = new long[attempts];
        for (int i = 0; i < attempts; i++) out[i] = r.nextLong(Math.min(capMs, baseMs << i) + 1);   // sleep = random(0, min(cap, base*2^i))
        return out;
    }

    /* ---------------- Bulkhead: cap concurrent calls to one dependency ---------------- */
    static class Bulkhead {
        private final Semaphore permits;
        Bulkhead(int max) { permits = new Semaphore(max); }
        <T> T call(Supplier<T> op, Supplier<T> rejected) {
            if (!permits.tryAcquire()) return rejected.get();
            try { return op.get(); } finally { permits.release(); }
        }
    }

    public static void main(String[] args) throws Exception {
        long[] clock = {0};
        CircuitBreaker cb = new CircuitBreaker(3, Duration.ofSeconds(10), 2, () -> clock[0]);
        boolean[] downstreamUp = {true};
        AtomicInteger realCalls = new AtomicInteger();
        Supplier<String> callInventory = () -> { realCalls.incrementAndGet(); if (!downstreamUp[0]) throw new IllegalStateException("503"); return "stock=7"; };
        Supplier<String> fallback = () -> "stock=unknown (cached)";

        StringBuilder sb = new StringBuilder();
        downstreamUp[0] = false;
        for (int i = 0; i < 10; i++) { cb.call(callInventory, fallback); sb.append(cb.state().name().charAt(0)); clock[0] += 500; }
        System.out.println("downstream down, 10 calls -> states " + sb + " | real calls made: " + realCalls.get() + " (the rest failed fast)");
        clock[0] += 10_000; downstreamUp[0] = true;
        String r1 = cb.call(callInventory, fallback); State s1 = cb.state();
        String r2 = cb.call(callInventory, fallback);
        System.out.println("after cool-down: trial -> " + r1 + " [" + s1 + "], next -> " + r2 + " [" + cb.state() + "]");

        long[] sched = backoffSchedule(6, 100, 5_000, new Random(1));
        System.out.println("retry sleeps with exponential backoff + full jitter (ms): " + java.util.Arrays.toString(sched));

        Bulkhead bh = new Bulkhead(2);
        AtomicInteger ok = new AtomicInteger(), rejected = new AtomicInteger();
        Thread[] ts = new Thread[6];
        for (int i = 0; i < 6; i++) { ts[i] = new Thread(() -> bh.call(() -> { sleep(100); ok.incrementAndGet(); return null; }, () -> { rejected.incrementAndGet(); return null; })); ts[i].start(); }
        for (Thread t : ts) t.join();
        System.out.println("bulkhead of 2: " + ok.get() + " calls ran, " + rejected.get() + " rejected immediately (threads were not tied up)");
    }
    static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } }
}
