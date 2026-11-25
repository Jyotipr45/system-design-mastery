package com.jyoti.sdm.lld.scheduler;

import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

public class Demo {
    public static void main(String[] args) throws Exception {
        AtomicInteger flaky = new AtomicInteger();
        try (TaskScheduler s = new TaskScheduler(4, Clock.systemUTC())) {
            s.schedule("send-report", () -> { }, Schedule.once(Duration.ofMillis(150)), 5, 0);
            s.schedule("heartbeat", () -> { }, Schedule.fixedRate(Duration.ZERO, Duration.ofMillis(50), 5), 1, 0);
            s.schedule("cleanup", () -> sleep(30), Schedule.fixedDelay(Duration.ofMillis(10), Duration.ofMillis(40), 3), 1, 0);
            s.schedule("flaky-sync", () -> { if (flaky.incrementAndGet() < 3) throw new IllegalStateException("downstream 503"); }, Schedule.once(Duration.ofMillis(20)), 9, 3);
            String toCancel = s.schedule("cancelled-job", () -> { throw new AssertionError("should not run"); }, Schedule.once(Duration.ofMillis(200)), 1, 0);
            s.schedule("always-fails", () -> { throw new IllegalStateException("bad config"); }, Schedule.once(Duration.ofMillis(5)), 1, 1);
            s.cancel(toCancel);
            Thread.sleep(600);
            s.log().forEach(l -> System.out.println("  " + l));
            System.out.println("heartbeat ran " + s.runCount("heartbeat") + "x, cleanup ran " + s.runCount("cleanup") + "x, flaky-sync ran " + s.runCount("flaky-sync") + "x");
            if (s.runCount("heartbeat") != 5 || s.runCount("cleanup") != 3 || s.runCount("flaky-sync") != 1 || s.runCount("send-report") != 1)
                throw new AssertionError("unexpected run counts");
        }
    }
    static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } }
}
