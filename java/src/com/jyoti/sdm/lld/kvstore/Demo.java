package com.jyoti.sdm.lld.kvstore;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

public class Demo {
    static class TestClock extends Clock {
        Instant now = Instant.parse("2026-11-27T10:00:00Z");
        public ZoneId getZone() { return ZoneId.of("UTC"); }
        public Clock withZone(ZoneId z) { return this; }
        public Instant instant() { return now; }
    }
    public static void main(String[] args) {
        TestClock clock = new TestClock();
        KVStore kv = new KVStore(clock);
        kv.set("config:theme", "dark");
        kv.set("session:abc", "user-1", Duration.ofMinutes(30));
        kv.set("otp:asha", "482911", Duration.ofSeconds(60));
        for (int i = 0; i < 1000; i++) kv.set("cache:item" + i, "v" + i, Duration.ofSeconds(10));
        System.out.println("otp now = " + kv.get("otp:asha").orElse("<expired>") + ", ttl = " + kv.ttl("otp:asha").orElseThrow().toSeconds() + "s");

        clock.now = clock.now.plusSeconds(61);
        System.out.println("after 61s otp = " + kv.get("otp:asha").orElse("<expired>") + " (lazy expiry on read)");
        System.out.println("raw size before sweep = " + kv.rawSize() + " (1000 expired cache keys still occupy memory)");
        int r1 = kv.sweep(500), r2 = kv.sweep(500);
        System.out.println("active sweep removed " + r1 + " + " + r2 + ", raw size now = " + kv.rawSize());

        kv.set("stock:sku1", "5");
        System.out.println("CAS 5->4 = " + kv.compareAndSet("stock:sku1", "5", "4") + ", CAS 5->3 (stale) = " + kv.compareAndSet("stock:sku1", "5", "3"));
        kv.set("session:abc", "user-1", Duration.ofHours(1));   // re-set extends TTL; the old heap entry must not delete it
        clock.now = clock.now.plus(Duration.ofMinutes(40));
        kv.sweep(100);
        System.out.println("session after 40 more minutes = " + kv.get("session:abc").orElse("<expired>"));
        System.out.println("snapshot = " + kv.snapshot());
    }
}
