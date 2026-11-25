package com.jyoti.sdm.lld.scheduler;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

/**
 * One dispatcher thread waits on a min-heap ordered by run time and hands due jobs
 * to a worker pool. The dispatcher sleeps exactly until the earliest job (or until a
 * new, earlier job is submitted, which signals the condition). Same design as
 * java.util.concurrent.ScheduledThreadPoolExecutor's DelayedWorkQueue.
 */
public class TaskScheduler implements AutoCloseable {
    private final PriorityQueue<Job> queue = new PriorityQueue<>();
    private final ReentrantLock lock = new ReentrantLock();
    private final Condition changed = lock.newCondition();
    private final ExecutorService workers;
    private final Clock clock;
    private final AtomicLong seq = new AtomicLong();
    private final Set<String> cancelled = ConcurrentHashMap.newKeySet();
    private final Map<String, Integer> runs = new ConcurrentHashMap<>();
    final List<String> log = new CopyOnWriteArrayList<>();
    private final Thread dispatcher;
    private volatile boolean running = true;

    public TaskScheduler(int workerThreads, Clock clock) {
        this.workers = Executors.newFixedThreadPool(workerThreads);
        this.clock = clock;
        this.dispatcher = new Thread(this::dispatchLoop, "scheduler-dispatcher");
        dispatcher.start();
    }

    public String schedule(String name, Runnable task, Schedule s, int priority, int maxRetries) {
        String id = "J" + seq.incrementAndGet();
        enqueue(new Job(id, name, task, s, priority, s.first(clock.instant()), seq.incrementAndGet(), 0, maxRetries));
        return id;
    }

    public void cancel(String jobId) { cancelled.add(jobId); }

    private void enqueue(Job j) {
        lock.lock();
        try { queue.add(j); changed.signal(); } finally { lock.unlock(); }   // wake the dispatcher: maybe this is now the earliest
    }

    private void dispatchLoop() {
        while (running) {
            Job due;
            lock.lock();
            try {
                while (running && (queue.isEmpty() || queue.peek().runAt().isAfter(clock.instant()))) {
                    if (queue.isEmpty()) changed.await();
                    else changed.await(Math.max(1, Duration.between(clock.instant(), queue.peek().runAt()).toMillis()), TimeUnit.MILLISECONDS);
                }
                if (!running) return;
                due = queue.poll();
            } catch (InterruptedException e) { Thread.currentThread().interrupt(); return; }
            finally { lock.unlock(); }
            if (cancelled.contains(due.id())) { log.add("skip cancelled " + due.name()); continue; }
            Job job = due;
            workers.submit(() -> execute(job));
        }
    }

    private void execute(Job j) {
        Instant start = clock.instant();
        try {
            j.task().run();
            runs.merge(j.name(), 1, Integer::sum);
            log.add("ran " + j.name() + (j.attempt() > 0 ? " (retry " + j.attempt() + ")" : ""));
            j.schedule().next(j.runAt(), clock.instant()).ifPresent(t -> enqueue(j.at(t, seq.incrementAndGet(), 0)));
        } catch (RuntimeException e) {
            if (j.attempt() < j.maxRetries()) {
                Duration backoff = Duration.ofMillis(20L << j.attempt());
                log.add("failed " + j.name() + ": " + e.getMessage() + ", retry in " + backoff.toMillis() + "ms");
                enqueue(j.at(start.plus(backoff), seq.incrementAndGet(), j.attempt() + 1));
            } else {
                log.add("gave up on " + j.name() + " after " + (j.attempt() + 1) + " attempts");
            }
        }
    }

    public int runCount(String name) { return runs.getOrDefault(name, 0); }
    public List<String> log() { return Collections.unmodifiableList(log); }

    @Override public void close() throws InterruptedException {
        running = false;
        lock.lock(); try { changed.signalAll(); } finally { lock.unlock(); }
        dispatcher.join(1000);
        workers.shutdown();
        workers.awaitTermination(2, TimeUnit.SECONDS);
    }
}
