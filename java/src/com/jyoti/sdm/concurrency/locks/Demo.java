package com.jyoti.sdm.concurrency.locks;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/** 1. synchronized method: the lock is "this". */
class Counter {
    private int value;
    public synchronized void increment() { value++; }
    public synchronized int get() { return value; }
}

/** 2. ReentrantLock with tryLock and timeout: avoid waiting forever. */
class SeatBooking {
    private final ReentrantLock lock = new ReentrantLock(true);   // fair: longest waiter goes first
    private String bookedBy;

    boolean tryBook(String user) throws InterruptedException {
        if (!lock.tryLock(100, TimeUnit.MILLISECONDS)) return false;   // give up instead of blocking forever
        try {
            if (bookedBy != null) return false;
            bookedBy = user;
            return true;
        } finally {
            lock.unlock();                                            // ALWAYS unlock in finally
        }
    }
    String bookedBy() { return bookedBy; }
}

/** 3. ReadWriteLock: many readers OR one writer. Great for read-heavy config/caches. */
class PriceTable {
    private final Map<String, Long> prices = new HashMap<>();
    private final ReadWriteLock rw = new ReentrantReadWriteLock();
    long get(String sku) {
        rw.readLock().lock();
        try { return prices.getOrDefault(sku, 0L); } finally { rw.readLock().unlock(); }
    }
    void put(String sku, long p) {
        rw.writeLock().lock();
        try { prices.put(sku, p); } finally { rw.writeLock().unlock(); }
    }
}

/** 4. Per-key locking: lock one spot/seat/account, not the whole system. */
class KeyedLocks {
    private final ConcurrentHashMap<String, ReentrantLock> locks = new ConcurrentHashMap<>();
    <T> T withLock(String key, java.util.function.Supplier<T> action) {
        ReentrantLock l = locks.computeIfAbsent(key, k -> new ReentrantLock());
        l.lock();
        try { return action.get(); } finally { l.unlock(); }
    }
}

/** 5. Condition: wait until something becomes true (here: a gate opens). */
class Gate {
    private final ReentrantLock lock = new ReentrantLock();
    private final Condition opened = lock.newCondition();
    private boolean open;
    void await() throws InterruptedException {
        lock.lock();
        try { while (!open) opened.await(); }   // ALWAYS wait in a loop (spurious wakeups)
        finally { lock.unlock(); }
    }
    void open() {
        lock.lock();
        try { open = true; opened.signalAll(); } finally { lock.unlock(); }
    }
}

public class Demo {
    public static void main(String[] args) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(8);

        Counter c = new Counter();
        CountDownLatch done = new CountDownLatch(8);
        for (int i = 0; i < 8; i++) pool.submit(() -> { for (int k = 0; k < 10_000; k++) c.increment(); done.countDown(); });
        done.await();
        System.out.println("synchronized counter = " + c.get() + " (expected 80000)");

        SeatBooking seat = new SeatBooking();
        AtomicInteger winners = new AtomicInteger();
        CountDownLatch start = new CountDownLatch(1), finished = new CountDownLatch(20);
        for (int i = 0; i < 20; i++) {
            String user = "user-" + i;
            pool.submit(() -> {
                try { start.await(); if (seat.tryBook(user)) winners.incrementAndGet(); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                finally { finished.countDown(); }
            });
        }
        start.countDown();          // release all 20 threads at the same moment
        finished.await();
        System.out.println("20 users raced for one seat -> winners = " + winners.get() + ", seat owner = " + seat.bookedBy());

        PriceTable pt = new PriceTable();
        pt.put("BOOK", 49_900);
        System.out.println("read lock get BOOK = " + pt.get("BOOK") + " paise (Rs. 499.00)");

        KeyedLocks kl = new KeyedLocks();
        System.out.println("keyed lock result = " + kl.withLock("spot-F1-07", () -> "parked in F1-07"));

        Gate g = new Gate();
        CountDownLatch passed = new CountDownLatch(3);
        for (int i = 0; i < 3; i++) pool.submit(() -> { try { g.await(); passed.countDown(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } });
        Thread.sleep(50);
        g.open();
        System.out.println("gate opened, all waiters passed = " + passed.await(1, TimeUnit.SECONDS));

        pool.shutdown();
        pool.awaitTermination(2, TimeUnit.SECONDS);
    }
}
