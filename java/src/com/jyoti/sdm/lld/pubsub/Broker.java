package com.jyoti.sdm.lld.pubsub;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

record Message(String key, String value, long offset, int partition) {}

/** A partition is an append-only log. Offsets are positions in the log. */
class Partition {
    private final int id;
    private final List<Message> log = Collections.synchronizedList(new ArrayList<>());
    Partition(int id) { this.id = id; }
    synchronized long append(String key, String value) { long off = log.size(); log.add(new Message(key, value, off, id)); return off; }
    synchronized List<Message> read(long fromOffset, int max) {
        if (fromOffset >= log.size()) return List.of();
        return new ArrayList<>(log.subList((int) fromOffset, (int) Math.min(log.size(), fromOffset + max)));
    }
    synchronized long endOffset() { return log.size(); }
}

class Topic {
    final String name; final List<Partition> partitions = new ArrayList<>();
    Topic(String name, int n) { this.name = name; for (int i = 0; i < n; i++) partitions.add(new Partition(i)); }
    /** Same key -> same partition -> ordering per key is preserved. */
    int partitionFor(String key) { return key == null ? (int) (Math.random() * partitions.size()) : Math.floorMod(key.hashCode(), partitions.size()); }
}

/**
 * Mini Kafka: topics with partitions, consumer groups, committed offsets, rebalancing.
 * Within a group, each partition is owned by exactly one consumer; different groups each get every message.
 */
public class Broker {
    private final Map<String, Topic> topics = new ConcurrentHashMap<>();
    /** committed offset per (group, topic, partition) */
    private final Map<String, Long> committed = new ConcurrentHashMap<>();
    /** group -> topic -> members */
    private final Map<String, Map<String, List<String>>> groups = new HashMap<>();

    public void createTopic(String name, int partitions) { topics.put(name, new Topic(name, partitions)); }

    public String publish(String topic, String key, String value) {
        Topic t = topic(topic);
        int p = t.partitionFor(key);
        long off = t.partitions.get(p).append(key, value);
        return topic + "-" + p + "@" + off;
    }

    public synchronized void join(String group, String topic, String consumerId) {
        List<String> members = groups.computeIfAbsent(group, g -> new HashMap<>()).computeIfAbsent(topic, x -> new ArrayList<>());
        if (!members.contains(consumerId)) members.add(consumerId);
    }
    public synchronized void leave(String group, String topic, String consumerId) {
        groups.getOrDefault(group, Map.of()).getOrDefault(topic, new ArrayList<>()).remove(consumerId);
    }

    /** Range assignment, recomputed on every membership change (rebalance). */
    public synchronized List<Integer> assignment(String group, String topic, String consumerId) {
        List<String> members = new ArrayList<>(groups.getOrDefault(group, Map.of()).getOrDefault(topic, List.of()));
        Collections.sort(members);
        int idx = members.indexOf(consumerId), n = topic(topic).partitions.size();
        List<Integer> out = new ArrayList<>();
        if (idx < 0) return out;
        for (int p = 0; p < n; p++) if (p % members.size() == idx) out.add(p);
        return out;
    }

    /** Poll from the last committed offset. Does NOT commit: the consumer commits after processing (at-least-once). */
    public List<Message> poll(String group, String topic, String consumerId, int maxPerPartition) {
        List<Message> out = new ArrayList<>();
        for (int p : assignment(group, topic, consumerId)) {
            long from = committed.getOrDefault(key(group, topic, p), 0L);
            out.addAll(topic(topic).partitions.get(p).read(from, maxPerPartition));
        }
        return out;
    }
    public void commit(String group, String topic, Message m) { committed.merge(key(group, topic, m.partition()), m.offset() + 1, Math::max); }

    public long lag(String group, String topic) {
        Topic t = topic(topic); long lag = 0;
        for (int p = 0; p < t.partitions.size(); p++) lag += t.partitions.get(p).endOffset() - committed.getOrDefault(key(group, topic, p), 0L);
        return lag;
    }
    private static String key(String g, String t, int p) { return g + "|" + t + "|" + p; }
    private Topic topic(String name) { Topic t = topics.get(name); if (t == null) throw new IllegalArgumentException("no topic " + name); return t; }
}
