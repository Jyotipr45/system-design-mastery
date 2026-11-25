package com.jyoti.sdm.lld.scheduler;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/** Strategy: when should a job run next? */
public interface Schedule {
    Instant first(Instant now);
    /** Next run after a run that was SCHEDULED for `scheduledAt` (not when it finished). Empty = done. */
    Optional<Instant> next(Instant scheduledAt, Instant finishedAt);

    static Schedule once(Duration delay) {
        return new Schedule() {
            public Instant first(Instant now) { return now.plus(delay); }
            public Optional<Instant> next(Instant s, Instant f) { return Optional.empty(); }
            public String toString() { return "once after " + delay.toMillis() + "ms"; }
        };
    }
    /** Fixed RATE: runs every period measured from the scheduled start (can catch up). */
    static Schedule fixedRate(Duration initial, Duration period, int maxRuns) {
        return new Schedule() {
            int runs = 0;
            public Instant first(Instant now) { return now.plus(initial); }
            public Optional<Instant> next(Instant s, Instant f) { return ++runs >= maxRuns ? Optional.empty() : Optional.of(s.plus(period)); }
            public String toString() { return "every " + period.toMillis() + "ms x" + maxRuns; }
        };
    }
    /** Fixed DELAY: waits `delay` after the previous run FINISHED. */
    static Schedule fixedDelay(Duration initial, Duration delay, int maxRuns) {
        return new Schedule() {
            int runs = 0;
            public Instant first(Instant now) { return now.plus(initial); }
            public Optional<Instant> next(Instant s, Instant f) { return ++runs >= maxRuns ? Optional.empty() : Optional.of(f.plus(delay)); }
            public String toString() { return "delay " + delay.toMillis() + "ms x" + maxRuns; }
        };
    }
}
