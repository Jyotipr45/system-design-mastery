package com.jyoti.sdm.lld.lrucache;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class Demo {
    public static void main(String[] args) throws Exception {
        LRUCache<Integer, String> c = new LRUCache<>(3);
        c.onEvict((k, v) -> System.out.println("  evicted " + k + "=" + v));
        c.put(1, "one"); c.put(2, "two"); c.put(3, "three");
        System.out.println("after puts:  " + c);
        c.get(1);
        System.out.println("after get 1: " + c + "  (1 is now most recent)");
        c.put(4, "four");                                     // evicts 2, the least recently used
        System.out.println("after put 4: " + c);
        c.put(3, "THREE");
        System.out.println("update 3:    " + c);
        System.out.println("get 2 -> " + c.get(2).orElse("miss"));

        LinkedHashMapLRU<String, Integer> jdk = new LinkedHashMapLRU<>(2);
        jdk.put("a", 1); jdk.put("b", 2); jdk.get("a"); jdk.put("c", 3);
        System.out.println("LinkedHashMap LRU keeps " + jdk.keySet());

        ConcurrentLRUCache<Integer, Integer> cc = new ConcurrentLRUCache<>(1000, 8);
        ExecutorService pool = Executors.newFixedThreadPool(8);
        for (int t = 0; t < 8; t++) { int base = t * 10_000; pool.submit(() -> { for (int i = 0; i < 10_000; i++) { cc.put(base + i, i); cc.get(base + i / 2); } }); }
        pool.shutdown(); pool.awaitTermination(10, TimeUnit.SECONDS);
        System.out.println("concurrent sharded cache size = " + cc.size() + " (never above capacity 1000)");
        if (cc.size() > 1000) throw new AssertionError("capacity exceeded");
    }
}
