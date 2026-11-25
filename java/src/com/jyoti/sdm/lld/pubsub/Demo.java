package com.jyoti.sdm.lld.pubsub;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Demo {
    public static void main(String[] args) {
        Broker b = new Broker();
        b.createTopic("orders", 3);
        for (int i = 1; i <= 9; i++) b.publish("orders", "user-" + (i % 3), "order-" + i);
        System.out.println("published 9 orders keyed by user (same user -> same partition)");

        b.join("billing", "orders", "billing-A"); b.join("billing", "orders", "billing-B");
        b.join("analytics", "orders", "analytics-1");
        System.out.println("billing-A owns partitions " + b.assignment("billing", "orders", "billing-A") + ", billing-B owns " + b.assignment("billing", "orders", "billing-B"));
        System.out.println("analytics-1 owns " + b.assignment("analytics", "orders", "analytics-1") + " (separate group gets everything)");

        // billing-A processes but crashes BEFORE committing one message
        List<Message> got = b.poll("billing", "orders", "billing-A", 10);
        for (int i = 0; i < got.size() - 1; i++) b.commit("billing", "orders", got.get(i));
        System.out.println("billing-A processed " + got.size() + ", committed " + (got.size() - 1) + " then crashed. lag = " + b.lag("billing", "orders"));

        b.leave("billing", "orders", "billing-A");          // rebalance: B takes over all partitions
        System.out.println("after rebalance billing-B owns " + b.assignment("billing", "orders", "billing-B"));
        List<Message> redo = b.poll("billing", "orders", "billing-B", 10);
        long redelivered = redo.stream().filter(m -> m.value().equals(got.get(got.size() - 1).value())).count();
        System.out.println("billing-B polled " + redo.size() + " messages; the uncommitted one was redelivered " + redelivered + "x (at-least-once => consumers must be idempotent)");
        redo.forEach(m -> b.commit("billing", "orders", m));
        System.out.println("billing lag = " + b.lag("billing", "orders") + ", analytics lag = " + b.lag("analytics", "orders"));

        Map<Integer, List<String>> perPartition = new HashMap<>();
        b.poll("analytics", "orders", "analytics-1", 10).forEach(m -> perPartition.computeIfAbsent(m.partition(), k -> new ArrayList<>()).add(m.key() + ":" + m.value()));
        System.out.println("order is preserved within each partition: " + perPartition);
    }
}
