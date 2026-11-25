package com.jyoti.sdm.hld.idgen;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class Demo {
    /** Twitter Snowflake: 1 sign bit | 41 bits ms since epoch | 10 bits machine | 12 bits sequence. Time-sortable 64-bit IDs. */
    static class Snowflake {
        static final long EPOCH = 1_700_000_000_000L;      // custom epoch extends the 69-year range
        private final long machineId; private long lastMs = -1, seq = 0;
        Snowflake(long machineId) { if (machineId < 0 || machineId > 1023) throw new IllegalArgumentException("machine id 0..1023"); this.machineId = machineId; }
        synchronized long next() {
            long now = System.currentTimeMillis();
            if (now < lastMs) throw new IllegalStateException("clock moved backwards by " + (lastMs - now) + "ms: refuse to generate");
            if (now == lastMs) {
                seq = (seq + 1) & 4095;                          // 4096 ids per ms per machine
                if (seq == 0) { while ((now = System.currentTimeMillis()) <= lastMs) { } }   // sequence exhausted: wait for next ms
            } else seq = 0;
            lastMs = now;
            return ((now - EPOCH) << 22) | (machineId << 12) | seq;
        }
        static String explain(long id) { return "ts=" + ((id >> 22) + EPOCH) + " machine=" + ((id >> 12) & 1023) + " seq=" + (id & 4095); }
    }

    /** Base62 for short URLs: 62^7 = 3.5 trillion codes in 7 characters. */
    static final String ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    static String base62(long n) { StringBuilder sb = new StringBuilder(); do { sb.append(ALPHABET.charAt((int) (n % 62))); n /= 62; } while (n > 0); return sb.reverse().toString(); }
    static long fromBase62(String s) { long n = 0; for (char c : s.toCharArray()) n = n * 62 + ALPHABET.indexOf(c); return n; }

    public static void main(String[] args) throws Exception {
        Snowflake gen = new Snowflake(37);
        long id = gen.next();
        System.out.println("snowflake id " + id + " -> " + Snowflake.explain(id));

        Set<Long> ids = ConcurrentHashMap.newKeySet();
        ExecutorService pool = Executors.newFixedThreadPool(8);
        for (int t = 0; t < 8; t++) pool.submit(() -> { for (int i = 0; i < 50_000; i++) ids.add(gen.next()); });
        pool.shutdown(); pool.awaitTermination(30, TimeUnit.SECONDS);
        System.out.println("400,000 ids from 8 threads, all unique: " + (ids.size() == 400_000));

        Snowflake a = new Snowflake(1), b = new Snowflake(2);
        long x = a.next(), y = b.next();
        System.out.println("different machines never collide (machine bits differ): " + (x != y));

        System.out.println("UUIDv4 (random, 128-bit, not sortable): " + UUID.randomUUID());
        Set<String> codes = new HashSet<>();
        for (long n : new long[]{1, 61, 62, 125_000_000_000L, 3_521_614_606_207L}) codes.add(n + " -> " + base62(n));
        codes.stream().sorted().forEach(c -> System.out.println("base62 " + c));
        System.out.println("round trip: " + fromBase62(base62(987_654_321L)));
    }
}
