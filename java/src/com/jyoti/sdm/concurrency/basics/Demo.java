package com.jyoti.sdm.concurrency.basics;

import java.util.ArrayList;
import java.util.List;

public class Demo {
    static int unsafeCounter = 0;          // shared, unprotected
    static int safeCounter = 0;
    static final Object LOCK = new Object();
    static volatile boolean running = true; // volatile: writes are visible to other threads

    public static void main(String[] args) throws Exception {
        // ---------- 1. Creating threads ----------
        Thread t1 = new Thread(() -> System.out.println("  hello from " + Thread.currentThread().getName()), "worker-1");
        t1.start();          // start() creates a new thread. run() would just call the method on THIS thread.
        t1.join();           // wait for it to finish

        // ---------- 2. Race condition: count++ is read-modify-write, NOT atomic ----------
        int threads = 4, perThread = 100_000;
        List<Thread> ts = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            ts.add(new Thread(() -> {
                for (int k = 0; k < perThread; k++) {
                    unsafeCounter++;                       // lost updates happen here
                    synchronized (LOCK) { safeCounter++; } // mutual exclusion
                }
            }));
        }
        ts.forEach(Thread::start);
        for (Thread t : ts) t.join();
        System.out.println("  expected " + threads * perThread + ", unsafe got " + unsafeCounter + ", synchronized got " + safeCounter);

        // ---------- 3. Visibility: without volatile the loop might never see running=false ----------
        Thread spinner = new Thread(() -> {
            long spins = 0;
            while (running) spins++;
            System.out.println("  spinner saw running=false and stopped");
        });
        spinner.start();
        Thread.sleep(50);
        running = false;     // volatile write happens-before the spinner's next read
        spinner.join(2000);

        // ---------- 4. Thread states ----------
        Thread sleeper = new Thread(() -> { try { Thread.sleep(100); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } });
        System.out.println("  state before start: " + sleeper.getState());
        sleeper.start();
        Thread.sleep(20);
        System.out.println("  state while sleeping: " + sleeper.getState());
        sleeper.join();
        System.out.println("  state after finish: " + sleeper.getState());

        // ---------- 5. Interruption: the cooperative way to stop a thread ----------
        Thread worker = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                try { Thread.sleep(10); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); }   // restore the flag
            }
            System.out.println("  worker noticed interrupt and exited cleanly");
        });
        worker.start();
        Thread.sleep(30);
        worker.interrupt();
        worker.join();
    }
}
