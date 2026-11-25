package com.jyoti.sdm.hld.caching;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Cache-aside with stampede protection (request coalescing / "single flight"). */
public class Demo {
    static final AtomicInteger dbCalls = new AtomicInteger();
    static String slowDbRead(String key) { dbCalls.incrementAndGet(); sleep(200); return "value-of-" + key; }

    static class NaiveCacheAside {
        final Map<String, String> cache = new ConcurrentHashMap<>();
        String get(String k) {
            String v = cache.get(k);
            if (v != null) return v;           // hit
            v = slowDbRead(k);                 // miss: EVERY concurrent caller goes to the DB
            cache.put(k, v);
            return v;
        }
    }

    static class CoalescingCache {
        final Map<String, String> cache = new ConcurrentHashMap<>();
        final Map<String, CompletableFuture<String>> inFlight = new ConcurrentHashMap<>();
        String get(String k) {
            String v = cache.get(k);
            if (v != null) return v;
            CompletableFuture<String> mine = new CompletableFuture<>();
            CompletableFuture<String> existing = inFlight.putIfAbsent(k, mine);
            if (existing != null) return existing.join();            // someone is already loading: wait for them
            try { String loaded = slowDbRead(k); cache.put(k, loaded); mine.complete(loaded); return loaded; }
            catch (RuntimeException e) { mine.completeExceptionally(e); throw e; }
            finally { inFlight.remove(k); }
        }
        void write(String k, String v) { /* write DB first, then */ cache.remove(k); }   // invalidate, don't update
    }

    static int stampede(java.util.function.Function<String, String> getter) throws InterruptedException {
        dbCalls.set(0);
        ExecutorService pool = Executors.newFixedThreadPool(50);
        CountDownLatch go = new CountDownLatch(1);
        for (int i = 0; i < 500; i++) pool.submit(() -> { try { go.await(); getter.apply("home-page"); } catch (InterruptedException ignored) { } });
        go.countDown(); pool.shutdown(); pool.awaitTermination(30, TimeUnit.SECONDS);
        return dbCalls.get();
    }

    public static void main(String[] args) throws Exception {
        NaiveCacheAside naive = new NaiveCacheAside();
        System.out.println("500 concurrent requests for a cold key, naive cache-aside -> DB calls: " + stampede(naive::get));
        CoalescingCache smart = new CoalescingCache();
        System.out.println("same with request coalescing                         -> DB calls: " + stampede(smart::get));
        dbCalls.set(0);
        for (int i = 0; i < 1000; i++) smart.get("home-page");
        System.out.println("1000 warm reads -> DB calls: " + dbCalls.get() + " (all cache hits)");
    }
    static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } }
}
