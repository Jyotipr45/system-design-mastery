package com.jyoti.sdm.lld.kvstore;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Redis-like in-memory store with TTL.
 *  - LAZY expiry: a get() of an expired key deletes it and returns empty.
 *  - ACTIVE expiry: sweep() pops expired keys from a min-heap of deadlines (bounded work per call).
 *  - Transactions-lite: compareAndSet for optimistic updates.
 *  - Snapshot: a consistent copy under the read lock (like Redis RDB, conceptually).
 */
public class KVStore {
    private record Entry(String value, Instant expiresAt) { boolean expired(Instant now) { return expiresAt != null && !now.isBefore(expiresAt); } }
    private record Deadline(Instant at, String key) {}

    private final Map<String, Entry> data = new HashMap<>();
    private final PriorityQueue<Deadline> deadlines = new PriorityQueue<>((a, b) -> a.at().compareTo(b.at()));
    private final ReentrantReadWriteLock rw = new ReentrantReadWriteLock();
    private final Clock clock;
    long lazyExpired, activeExpired;

    public KVStore(Clock clock) { this.clock = clock; }

    public void set(String key, String value) { put(key, value, null); }
    public void set(String key, String value, Duration ttl) { put(key, value, clock.instant().plus(ttl)); }

    private void put(String key, String value, Instant exp) {
        rw.writeLock().lock();
        try {
            data.put(key, new Entry(value, exp));
            if (exp != null) deadlines.add(new Deadline(exp, key));   // stale heap entries are skipped in sweep
        } finally { rw.writeLock().unlock(); }
    }

    public Optional<String> get(String key) {
        Instant now = clock.instant();
        rw.readLock().lock();
        try {
            Entry e = data.get(key);
            if (e == null) return Optional.empty();
            if (!e.expired(now)) return Optional.of(e.value());
        } finally { rw.readLock().unlock(); }
        rw.writeLock().lock();                                  // upgrade path: re-check, then delete
        try {
            Entry e = data.get(key);
            if (e != null && e.expired(now)) { data.remove(key); lazyExpired++; return Optional.empty(); }
            return e == null ? Optional.empty() : Optional.of(e.value());
        } finally { rw.writeLock().unlock(); }
    }

    public boolean compareAndSet(String key, String expected, String next) {
        rw.writeLock().lock();
        try {
            Entry e = data.get(key);
            String cur = (e == null || e.expired(clock.instant())) ? null : e.value();
            if (cur == null ? expected != null : !cur.equals(expected)) return false;
            data.put(key, new Entry(next, e == null ? null : e.expiresAt()));
            return true;
        } finally { rw.writeLock().unlock(); }
    }

    public Optional<Duration> ttl(String key) {
        rw.readLock().lock();
        try {
            Entry e = data.get(key);
            if (e == null || e.expiresAt() == null) return Optional.empty();
            return Optional.of(Duration.between(clock.instant(), e.expiresAt()));
        } finally { rw.readLock().unlock(); }
    }

    /** Active expiry, bounded so it never stalls the store (Redis samples 20 keys per cycle). */
    public int sweep(int maxWork) {
        Instant now = clock.instant();
        int removed = 0;
        rw.writeLock().lock();
        try {
            while (maxWork-- > 0 && !deadlines.isEmpty() && !deadlines.peek().at().isAfter(now)) {
                Deadline d = deadlines.poll();
                Entry e = data.get(d.key());
                if (e != null && d.at().equals(e.expiresAt())) { data.remove(d.key()); removed++; }   // skip if key was re-set
            }
        } finally { rw.writeLock().unlock(); }
        activeExpired += removed;
        return removed;
    }

    public Map<String, String> snapshot() {
        rw.readLock().lock();
        try {
            Instant now = clock.instant();
            Map<String, String> m = new HashMap<>();
            data.forEach((k, e) -> { if (!e.expired(now)) m.put(k, e.value()); });
            return m;
        } finally { rw.readLock().unlock(); }
    }
    public int rawSize() { rw.readLock().lock(); try { return data.size(); } finally { rw.readLock().unlock(); } }
}
