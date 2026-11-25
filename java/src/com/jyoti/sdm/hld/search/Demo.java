package com.jyoti.sdm.hld.search;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class Demo {
    /** Inverted index with TF-IDF ranking: the core idea of Lucene/Elasticsearch. */
    static class InvertedIndex {
        final Map<String, Map<Integer, Integer>> postings = new HashMap<>();   // term -> docId -> term frequency
        final List<String> docs = new ArrayList<>();
        static List<String> tokenize(String s) {
            List<String> out = new ArrayList<>();
            for (String t : s.toLowerCase().split("[^a-z0-9]+")) if (!t.isBlank() && !List.of("the", "a", "is", "of", "and", "to", "in").contains(t)) out.add(t.endsWith("s") && t.length() > 3 ? t.substring(0, t.length() - 1) : t);   // stop words + naive stemming
            return out;
        }
        void add(String doc) {
            int id = docs.size(); docs.add(doc);
            for (String t : tokenize(doc)) postings.computeIfAbsent(t, k -> new TreeMap<>()).merge(id, 1, Integer::sum);
        }
        List<String> search(String q, int k) {
            Map<Integer, Double> score = new HashMap<>();
            for (String t : tokenize(q)) {
                Map<Integer, Integer> p = postings.getOrDefault(t, Map.of());
                double idf = Math.log(1 + (double) docs.size() / (1 + p.size()));     // rare words matter more
                p.forEach((doc, tf) -> score.merge(doc, tf * idf, Double::sum));
            }
            return score.entrySet().stream().sorted(Map.Entry.<Integer, Double>comparingByValue().reversed()).limit(k)
                .map(e -> String.format("%.2f  %s", e.getValue(), docs.get(e.getKey()))).toList();
        }
    }

    /** Trie with top-k suggestions cached at every node: O(prefix length) autocomplete. */
    static class Trie {
        static class Node { Map<Character, Node> kids = new HashMap<>(); List<String> top = new ArrayList<>(); }
        final Node root = new Node(); final Map<String, Long> freq = new HashMap<>(); final int k;
        Trie(int k) { this.k = k; }
        void record(String query, long times) {
            long f = freq.merge(query, times, Long::sum);
            Node n = root;
            for (char c : query.toCharArray()) {
                n = n.kids.computeIfAbsent(c, x -> new Node());
                n.top.remove(query); n.top.add(query);
                n.top.sort(Comparator.comparingLong((String s) -> freq.get(s)).reversed().thenComparing(s -> s));
                if (n.top.size() > k) n.top.remove(n.top.size() - 1);
            }
        }
        List<String> suggest(String prefix) {
            Node n = root;
            for (char c : prefix.toCharArray()) { n = n.kids.get(c); if (n == null) return List.of(); }
            return n.top;
        }
    }

    public static void main(String[] args) {
        InvertedIndex idx = new InvertedIndex();
        idx.add("Kafka partitions and consumer groups explained");
        idx.add("Designing a URL shortener with base62 and caching");
        idx.add("Caching strategies: cache aside, write through and write back");
        idx.add("How consumer lag grows in Kafka and how to fix it");
        idx.add("Redis caching for session storage");
        System.out.println("index has " + idx.postings.size() + " terms; posting list for 'caching' = " + idx.postings.get("caching"));
        System.out.println("search 'kafka consumers':"); idx.search("kafka consumers", 3).forEach(s -> System.out.println("  " + s));
        System.out.println("search 'caching strategies':"); idx.search("caching strategies", 3).forEach(s -> System.out.println("  " + s));

        Trie t = new Trie(3);
        t.record("system design", 900); t.record("system design interview", 700); t.record("systemd", 300);
        t.record("syntax error", 500); t.record("system design primer", 650); t.record("sync vs async", 400);
        System.out.println("autocomplete 'sy'      -> " + t.suggest("sy"));
        System.out.println("autocomplete 'system ' -> " + t.suggest("system "));
        t.record("systemd", 2000);   // trending
        System.out.println("after 'systemd' trends, 'sys' -> " + t.suggest("sys"));
    }
}
