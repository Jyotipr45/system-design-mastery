package com.jyoti.sdm.lld.scheduler;

import java.time.Instant;

/** A scheduled entry in the priority queue. Ordered by run time, then priority, then sequence (FIFO tie-break). */
record Job(String id, String name, Runnable task, Schedule schedule, int priority, Instant runAt, long seq, int attempt, int maxRetries)
        implements Comparable<Job> {
    public int compareTo(Job o) {
        int c = runAt.compareTo(o.runAt);
        if (c != 0) return c;
        c = Integer.compare(o.priority, priority);    // higher priority first
        return c != 0 ? c : Long.compare(seq, o.seq);
    }
    Job at(Instant t, long newSeq, int newAttempt) { return new Job(id, name, task, schedule, priority, t, newSeq, newAttempt, maxRetries); }
}
