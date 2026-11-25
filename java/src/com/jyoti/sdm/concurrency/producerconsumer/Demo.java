package com.jyoti.sdm.concurrency.producerconsumer;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

/** Version 1: wait/notify (the low level way, know it for interviews). */
class BoundedBufferWaitNotify<T> {
    private final Deque<T> q = new ArrayDeque<>();
    private final int cap;
    BoundedBufferWaitNotify(int cap) { this.cap = cap; }
    public synchronized void put(T x) throws InterruptedException {
        while (q.size() == cap) wait();        // while, not if: re-check after waking up
        q.addLast(x);
        notifyAll();                           // wake consumers
    }
    public synchronized T take() throws InterruptedException {
        while (q.isEmpty()) wait();
        T x = q.removeFirst();
        notifyAll();                           // wake producers
        return x;
    }
}

/** Version 2: semaphores counting free and filled slots. */
class BoundedBufferSemaphore<T> {
    private final Deque<T> q = new ArrayDeque<>();
    private final Semaphore free, filled = new Semaphore(0);
    private final ReentrantLock lock = new ReentrantLock();
    BoundedBufferSemaphore(int cap) { free = new Semaphore(cap); }
    void put(T x) throws InterruptedException {
        free.acquire();
        lock.lock(); try { q.addLast(x); } finally { lock.unlock(); }
        filled.release();
    }
    T take() throws InterruptedException {
        filled.acquire();
        T x;
        lock.lock(); try { x = q.removeFirst(); } finally { lock.unlock(); }
        free.release();
        return x;
    }
}

/** Deadlock demo: two threads take two locks in opposite order. Fixed by global lock ordering. */
class Account {
    final int id; long balance;
    final ReentrantLock lock = new ReentrantLock();
    Account(int id, long b) { this.id = id; this.balance = b; }
}
class Bank {
    /** Always lock the lower id first, so a cycle (A waits B, B waits A) is impossible. */
    static void transfer(Account from, Account to, long amt) {
        Account first = from.id < to.id ? from : to, second = first == from ? to : from;
        first.lock.lock();
        try {
            second.lock.lock();
            try { from.balance -= amt; to.balance += amt; }
            finally { second.lock.unlock(); }
        } finally { first.lock.unlock(); }
    }
}

public class Demo {
    static final String POISON = "__STOP__";   // poison pill to stop consumers cleanly

    public static void main(String[] args) throws Exception {
        // Version 3 (what you should use in real code): BlockingQueue
        BlockingQueue<String> q = new ArrayBlockingQueue<>(5);
        CountDownLatch consumed = new CountDownLatch(2);
        Runnable consumer = () -> {
            int count = 0;
            try {
                while (true) {
                    String job = q.take();             // blocks while empty
                    if (job.equals(POISON)) break;
                    count++;
                }
            } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            System.out.println("  " + Thread.currentThread().getName() + " processed " + count + " jobs");
            consumed.countDown();
        };
        new Thread(consumer, "consumer-1").start();
        new Thread(consumer, "consumer-2").start();
        for (int i = 0; i < 20; i++) q.put("order-" + i);   // blocks while full: natural backpressure
        q.put(POISON); q.put(POISON);                        // one pill per consumer
        consumed.await(2, TimeUnit.SECONDS);

        BoundedBufferWaitNotify<Integer> b1 = new BoundedBufferWaitNotify<>(2);
        Thread p = new Thread(() -> { try { for (int i = 1; i <= 5; i++) b1.put(i); } catch (InterruptedException ignored) { } });
        p.start();
        int sum = 0; for (int i = 0; i < 5; i++) sum += b1.take();
        System.out.println("wait/notify buffer sum = " + sum);

        BoundedBufferSemaphore<Integer> b2 = new BoundedBufferSemaphore<>(2);
        Thread p2 = new Thread(() -> { try { for (int i = 1; i <= 5; i++) b2.put(i * 10); } catch (InterruptedException ignored) { } });
        p2.start();
        int sum2 = 0; for (int i = 0; i < 5; i++) sum2 += b2.take();
        System.out.println("semaphore buffer sum = " + sum2);

        Account a = new Account(1, 1_000), c = new Account(2, 1_000);
        Thread x = new Thread(() -> { for (int i = 0; i < 10_000; i++) Bank.transfer(a, c, 1); });
        Thread y = new Thread(() -> { for (int i = 0; i < 10_000; i++) Bank.transfer(c, a, 1); });
        x.start(); y.start(); x.join(3000); y.join(3000);
        System.out.println("opposite transfers finished without deadlock: a=" + a.balance + ", c=" + c.balance + ", total=" + (a.balance + c.balance));
    }
}
