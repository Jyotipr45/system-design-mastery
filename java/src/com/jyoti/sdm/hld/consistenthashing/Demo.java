package com.jyoti.sdm.hld.consistenthashing;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class Demo {
    public static void main(String[] args) {
        int keys = 100_000;
        List<String> nodes = List.of("cache-1", "cache-2", "cache-3", "cache-4");

        // Naive modulo hashing: hash(key) % N
        int movedModulo = 0;
        for (int i = 0; i < keys; i++) {
            long h = ConsistentHashRing.hash("user:" + i);
            if (Math.floorMod(h, 4) != Math.floorMod(h, 5)) movedModulo++;
        }

        for (int vnodes : new int[]{1, 10, 200}) {
            ConsistentHashRing ring = new ConsistentHashRing(vnodes);
            nodes.forEach(ring::addNode);
            Map<String, String> before = new HashMap<>();
            Map<String, Integer> load = new TreeMap<>();
            for (int i = 0; i < keys; i++) { String k = "user:" + i, n = ring.nodeFor(k); before.put(k, n); load.merge(n, 1, Integer::sum); }
            ring.addNode("cache-5");
            int moved = 0;
            for (int i = 0; i < keys; i++) { String k = "user:" + i; if (!ring.nodeFor(k).equals(before.get(k))) moved++; }
            int max = load.values().stream().mapToInt(Integer::intValue).max().orElse(0), min = load.values().stream().mapToInt(Integer::intValue).min().orElse(0);
            System.out.printf("vnodes=%-4d load per node %s (max/min = %.2f), adding a 5th node moved %.1f%% of keys%n", vnodes, load, (double) max / min, 100.0 * moved / keys);
        }
        System.out.printf("modulo hashing: going from 4 to 5 nodes moved %.1f%% of keys (ideal is 20%%)%n", 100.0 * movedModulo / keys);

        ConsistentHashRing ring = new ConsistentHashRing(100);
        nodes.forEach(ring::addNode);
        System.out.println("replicas for user:42 = " + ring.replicasFor("user:42", 3));
    }
}
