package com.jyoti.sdm.lld.lrucache;

import java.util.LinkedHashMap;
import java.util.Map;

/** The 10-line version using the JDK. Mention it, but expect to be asked to build the real one. */
public class LinkedHashMapLRU<K, V> extends LinkedHashMap<K, V> {
    private final int capacity;
    public LinkedHashMapLRU(int capacity) { super(16, 0.75f, true); this.capacity = capacity; }   // accessOrder = true
    @Override protected boolean removeEldestEntry(Map.Entry<K, V> eldest) { return size() > capacity; }
}
