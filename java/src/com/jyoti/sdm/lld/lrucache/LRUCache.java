package com.jyoti.sdm.lld.lrucache;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.StringJoiner;

/**
 * O(1) get and put: HashMap for lookup + doubly linked list for recency order.
 * Head side = most recently used, tail side = least recently used (evicted first).
 * Sentinel head/tail nodes remove all null checks.
 */
public class LRUCache<K, V> implements Cache<K, V> {
    private static final class Node<K, V> { K key; V val; Node<K, V> prev, next; Node(K k, V v) { key = k; val = v; } }

    private final int capacity;
    private final Map<K, Node<K, V>> map = new HashMap<>();
    private final Node<K, V> head = new Node<>(null, null), tail = new Node<>(null, null);
    private EvictionListener<K, V> listener = (k, v) -> { };

    public interface EvictionListener<K, V> { void onEvict(K key, V value); }

    public LRUCache(int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException("capacity must be positive");
        this.capacity = capacity;
        head.next = tail; tail.prev = head;
    }

    public void onEvict(EvictionListener<K, V> l) { this.listener = l; }

    @Override public Optional<V> get(K key) {
        Node<K, V> n = map.get(key);
        if (n == null) return Optional.empty();
        moveToFront(n);                                  // reading counts as "use"
        return Optional.of(n.val);
    }

    @Override public void put(K key, V value) {
        Node<K, V> n = map.get(key);
        if (n != null) { n.val = value; moveToFront(n); return; }
        if (map.size() == capacity) {
            Node<K, V> lru = tail.prev;                  // O(1): least recently used is right before tail
            unlink(lru);
            map.remove(lru.key);
            listener.onEvict(lru.key, lru.val);
        }
        n = new Node<>(key, value);
        map.put(key, n);
        addFirst(n);
    }

    @Override public int size() { return map.size(); }

    private void moveToFront(Node<K, V> n) { unlink(n); addFirst(n); }
    private void unlink(Node<K, V> n) { n.prev.next = n.next; n.next.prev = n.prev; }
    private void addFirst(Node<K, V> n) { n.next = head.next; n.prev = head; head.next.prev = n; head.next = n; }

    /** Most recent first, for debugging and the demo. */
    @Override public String toString() {
        StringJoiner sj = new StringJoiner(", ", "[", "]");
        for (Node<K, V> n = head.next; n != tail; n = n.next) sj.add(n.key + "=" + n.val);
        return sj.toString();
    }
}
