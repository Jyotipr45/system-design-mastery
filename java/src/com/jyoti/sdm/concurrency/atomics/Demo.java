package com.jyoti.sdm.concurrency.atomics;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.LongAdder;

public class Demo {
    record Inventory(int available, int reserved) {}

    public static void main(String[] args) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(8);

        // 1. AtomicInteger: lock-free counter using CAS (compare-and-swap) in hardware
        AtomicInteger ids = new AtomicInteger();
        // 2. LongAdder: even faster under heavy contention (striped counters, summed on read)
        LongAdder hits = new LongAdder();
        // 3. ConcurrentHashMap: thread-safe map with atomic compound operations
        Map<String, Integer> wordCount = new ConcurrentHashMap<>();

        List<String> words = List.of("kafka", "redis", "kafka", "java", "kafka", "redis");
        for (int t = 0; t < 8; t++) {
            pool.submit(() -> {
                for (int i = 0; i < 1000; i++) {
                    ids.incrementAndGet();
                    hits.increment();
                    String w = words.get(i % words.size());
                    wordCount.merge(w, 1, Integer::sum);        // atomic read-modify-write per key
                    // WRONG: if (!map.containsKey(w)) map.put(w, 1); else map.put(w, map.get(w)+1);  -> race
                }
            });
        }
        pool.shutdown();
        pool.awaitTermination(5, TimeUnit.SECONDS);
        System.out.println("ids issued = " + ids.get() + ", hits = " + hits.sum() + ", counts = " + new java.util.TreeMap<>(wordCount));

        // 4. Manual CAS loop: update two fields together atomically using an immutable snapshot
        AtomicReference<Inventory> inv = new AtomicReference<>(new Inventory(10, 0));
        ExecutorService buyers = Executors.newFixedThreadPool(8);
        AtomicInteger success = new AtomicInteger();
        for (int i = 0; i < 25; i++) {
            buyers.submit(() -> {
                while (true) {
                    Inventory cur = inv.get();
                    if (cur.available() == 0) return;                                   // sold out
                    Inventory next = new Inventory(cur.available() - 1, cur.reserved() + 1);
                    if (inv.compareAndSet(cur, next)) { success.incrementAndGet(); return; } // retry if someone beat us
                }
            });
        }
        buyers.shutdown();
        buyers.awaitTermination(5, TimeUnit.SECONDS);
        System.out.println("25 buyers, 10 items -> reserved " + success.get() + ", final " + inv.get());

        // 5. CopyOnWriteArrayList: perfect for listener lists (rare writes, frequent iteration)
        List<Runnable> listeners = new CopyOnWriteArrayList<>();
        listeners.add(() -> System.out.println("  listener A"));
        listeners.add(() -> System.out.println("  listener B"));
        for (Runnable r : listeners) { r.run(); listeners.add(() -> {}); }   // no ConcurrentModificationException
        System.out.println("listeners after iteration = " + listeners.size() + " (loop saw a snapshot of 2, the 2 added during it are kept)");
    }
}
