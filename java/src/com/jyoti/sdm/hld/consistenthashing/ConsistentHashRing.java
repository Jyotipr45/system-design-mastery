package com.jyoti.sdm.hld.consistenthashing;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Consistent hashing with virtual nodes. Each physical node is placed on the ring
 * `vnodes` times; a key belongs to the first node clockwise from its hash.
 * Adding/removing a node moves only ~1/N of the keys instead of nearly all of them.
 */
public class ConsistentHashRing {
    private final TreeMap<Long, String> ring = new TreeMap<>();
    private final int vnodes;

    public ConsistentHashRing(int vnodes) { this.vnodes = vnodes; }

    public void addNode(String node) { for (int i = 0; i < vnodes; i++) ring.put(hash(node + "#" + i), node); }
    public void removeNode(String node) { for (int i = 0; i < vnodes; i++) ring.remove(hash(node + "#" + i)); }

    public String nodeFor(String key) {
        if (ring.isEmpty()) throw new IllegalStateException("no nodes");
        SortedMap<Long, String> tail = ring.tailMap(hash(key));          // first position >= hash(key)
        return tail.isEmpty() ? ring.firstEntry().getValue() : tail.get(tail.firstKey());   // wrap around
    }

    /** First n DISTINCT nodes clockwise: the replica set (Dynamo / Cassandra style). */
    public java.util.List<String> replicasFor(String key, int n) {
        java.util.LinkedHashSet<String> out = new java.util.LinkedHashSet<>();
        for (Map.Entry<Long, String> e : ring.tailMap(hash(key)).entrySet()) { out.add(e.getValue()); if (out.size() == n) return java.util.List.copyOf(out); }
        for (Map.Entry<Long, String> e : ring.entrySet()) { out.add(e.getValue()); if (out.size() == n) break; }
        return java.util.List.copyOf(out);
    }

    static long hash(String s) {
        try {
            byte[] d = MessageDigest.getInstance("MD5").digest(s.getBytes(StandardCharsets.UTF_8));
            long h = 0;
            for (int i = 0; i < 8; i++) h = (h << 8) | (d[i] & 0xff);
            return h;
        } catch (Exception e) { throw new IllegalStateException(e); }
    }
}
