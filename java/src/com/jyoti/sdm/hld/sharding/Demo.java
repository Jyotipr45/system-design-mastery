package com.jyoti.sdm.hld.sharding;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

public class Demo {
    interface Sharder { int shard(String key); String name(); }

    public static void main(String[] args) {
        int shards = 4;
        List<String> userIds = new ArrayList<>();
        Random r = new Random(5);
        for (int i = 0; i < 100_000; i++) userIds.add(String.format("u%07d", r.nextInt(10_000_000)));

        TreeMap<String, Integer> ranges = new TreeMap<>(Map.of("u0000000", 0, "u2500000", 1, "u5000000", 2, "u7500000", 3));
        Map<String, Integer> directory = new HashMap<>();
        List<Sharder> sharders = List.of(
            new Sharder() { public int shard(String k) { return ranges.floorEntry(k).getValue(); } public String name() { return "range (by user id)"; } },
            new Sharder() { public int shard(String k) { return Math.floorMod(k.hashCode(), shards); } public String name() { return "hash mod N"; } },
            new Sharder() { public int shard(String k) { return directory.computeIfAbsent(k, x -> directory.size() % shards); } public String name() { return "directory (lookup table)"; } });
        for (Sharder s : sharders) {
            int[] c = new int[shards];
            userIds.forEach(u -> c[s.shard(u)]++);
            System.out.printf("%-26s distribution %s%n", s.name(), java.util.Arrays.toString(c));
        }

        // Hot spot: range sharding by TIMESTAMP sends all new writes to the last shard
        TreeMap<Long, Integer> timeRanges = new TreeMap<>(Map.of(0L, 0, 1_000L, 1, 2_000L, 2, 3_000L, 3));
        int[] writes = new int[shards];
        for (long t = 3_500; t < 4_500; t++) writes[timeRanges.floorEntry(t).getValue()]++;
        System.out.println("range by created_at, today's 1000 writes per shard: " + java.util.Arrays.toString(writes) + "  <- hot shard");

        // Salting a hot key spreads it out
        int[] salted = new int[shards];
        for (int i = 0; i < 1000; i++) salted[Math.floorMod(("celebrity#" + (i % 8)).hashCode(), shards)]++;
        System.out.println("hot key 'celebrity' salted into 8 sub-keys: " + java.util.Arrays.toString(salted));
    }
}
