package com.jyoti.sdm.patterns.singleton;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.Set;

/** 1. Eager: created when the class loads. Simple and thread-safe (class loading is synchronized). */
final class EagerConfig {
    private static final EagerConfig INSTANCE = new EagerConfig();
    private EagerConfig() { }
    static EagerConfig getInstance() { return INSTANCE; }
}

/** 2. Lazy + synchronized method: thread-safe but every call pays for the lock. */
final class LazySyncConfig {
    private static LazySyncConfig instance;
    private LazySyncConfig() { }
    static synchronized LazySyncConfig getInstance() {
        if (instance == null) instance = new LazySyncConfig();
        return instance;
    }
}

/** 3. Double-checked locking: lock only on first creation. volatile is MANDATORY. */
final class DclConfig {
    private static volatile DclConfig instance;
    private DclConfig() { }
    static DclConfig getInstance() {
        DclConfig local = instance;               // one volatile read on the fast path
        if (local == null) {
            synchronized (DclConfig.class) {
                local = instance;
                if (local == null) instance = local = new DclConfig();
            }
        }
        return local;
    }
}

/** 4. Initialization-on-demand holder: lazy, thread-safe, no locks. The JVM does the work. */
final class HolderConfig {
    private HolderConfig() { }
    private static class Holder { static final HolderConfig INSTANCE = new HolderConfig(); }
    static HolderConfig getInstance() { return Holder.INSTANCE; }   // Holder loads on first call
}

/** 5. Enum: Effective Java's recommendation. Safe against reflection and serialization attacks. */
enum IdGenerator {
    INSTANCE;
    private long next = 0;
    synchronized long nextId() { return ++next; }   // the singleton's STATE still needs thread safety
}

public class Demo {
    public static void main(String[] args) throws Exception {
        System.out.println("eager same? " + (EagerConfig.getInstance() == EagerConfig.getInstance()));

        // Hammer each lazy version from 16 threads and count distinct instances
        System.out.println("distinct DCL instances = " + distinct(DclConfig::getInstance));
        System.out.println("distinct holder instances = " + distinct(HolderConfig::getInstance));
        System.out.println("distinct synchronized instances = " + distinct(LazySyncConfig::getInstance));
        System.out.println("enum ids: " + IdGenerator.INSTANCE.nextId() + ", " + IdGenerator.INSTANCE.nextId());
    }

    static int distinct(java.util.function.Supplier<Object> s) throws InterruptedException {
        Set<Object> seen = ConcurrentHashMap.newKeySet();
        ExecutorService pool = Executors.newFixedThreadPool(16);
        CountDownLatch go = new CountDownLatch(1);
        for (int i = 0; i < 16; i++) pool.submit(() -> { try { go.await(); seen.add(s.get()); } catch (InterruptedException ignored) { } });
        go.countDown();
        pool.shutdown();
        pool.awaitTermination(2, java.util.concurrent.TimeUnit.SECONDS);
        return seen.size();
    }
}
