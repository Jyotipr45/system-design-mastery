package com.jyoti.sdm.lld.lrucache;

import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Thread-safe wrapper (Decorator). Note: even get() MUTATES the list order, so a
 * read-write lock would NOT help; every operation needs the exclusive lock.
 * For high concurrency, shard into N independent LRUs by key hash (lock striping).
 */
public class ConcurrentLRUCache<K, V> implements Cache<K, V> {
    private final LRUCache<K, V>[] shards;
    private final ReentrantLock[] locks;

    @SuppressWarnings("unchecked")
    public ConcurrentLRUCache(int capacity, int shardCount) {
        shards = new LRUCache[shardCount];
        locks = new ReentrantLock[shardCount];
        for (int i = 0; i < shardCount; i++) { shards[i] = new LRUCache<>(Math.max(1, capacity / shardCount)); locks[i] = new ReentrantLock(); }
    }
    private int idx(K key) { return Math.floorMod(key.hashCode(), shards.length); }

    @Override public Optional<V> get(K key) {
        int i = idx(key); locks[i].lock();
        try { return shards[i].get(key); } finally { locks[i].unlock(); }
    }
    @Override public void put(K key, V value) {
        int i = idx(key); locks[i].lock();
        try { shards[i].put(key, value); } finally { locks[i].unlock(); }
    }
    @Override public int size() {
        int s = 0;
        for (int i = 0; i < shards.length; i++) { locks[i].lock(); try { s += shards[i].size(); } finally { locks[i].unlock(); } }
        return s;
    }
}
