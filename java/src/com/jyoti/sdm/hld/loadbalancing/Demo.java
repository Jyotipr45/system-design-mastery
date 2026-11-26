package com.jyoti.sdm.hld.loadbalancing;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

/** Simulates load balancing algorithms against servers with different speeds. */
public class Demo {
    static class Server {
        final String name; final int weight; final double speed; int active; long served; long totalLatency;
        Server(String n, int w, double s) { name = n; weight = w; speed = s; }
    }
    interface Algorithm { Server pick(List<Server> s, String clientIp); String name(); }

    static Algorithm roundRobin() {
        AtomicInteger i = new AtomicInteger();
        return new Algorithm() {
            public Server pick(List<Server> s, String ip) { return s.get(Math.floorMod(i.getAndIncrement(), s.size())); }
            public String name() { return "RoundRobin"; }
        };
    }
    static Algorithm weightedRoundRobin() {
        return new Algorithm() {   // smooth weighted round robin (used by nginx)
            final java.util.Map<Server, Integer> current = new java.util.HashMap<>();
            public Server pick(List<Server> s, String ip) {
                int total = 0; Server best = null;
                for (Server x : s) { current.merge(x, x.weight, Integer::sum); total += x.weight; if (best == null || current.get(x) > current.get(best)) best = x; }
                current.merge(best, -total, Integer::sum);
                return best;
            }
            public String name() { return "WeightedRR"; }
        };
    }
    static Algorithm leastConnections() {
        return new Algorithm() {
            public Server pick(List<Server> s, String ip) { Server b = s.get(0); for (Server x : s) if (x.active < b.active) b = x; return b; }
            public String name() { return "LeastConnections"; }
        };
    }
    static Algorithm powerOfTwoChoices() {
        Random r = new Random(7);
        return new Algorithm() {
            public Server pick(List<Server> s, String ip) { Server a = s.get(r.nextInt(s.size())), b = s.get(r.nextInt(s.size())); return a.active <= b.active ? a : b; }
            public String name() { return "PowerOfTwoChoices"; }
        };
    }
    static Algorithm ipHash() {
        return new Algorithm() {
            public Server pick(List<Server> s, String ip) { return s.get(Math.floorMod(ip.hashCode(), s.size())); }
            public String name() { return "IpHash (sticky)"; }
        };
    }

    public static void main(String[] args) {
        for (Algorithm alg : List.of(roundRobin(), weightedRoundRobin(), leastConnections(), powerOfTwoChoices(), ipHash())) {
            List<Server> servers = List.of(new Server("big", 3, 3.0), new Server("medium", 2, 2.0), new Server("small", 1, 1.0));
            Random rnd = new Random(42);
            List<long[]> inFlight = new ArrayList<>();     // {finishTime, serverIndex}
            for (int t = 0; t < 20_000; t++) {
                inFlight.removeIf(f -> { if (f[0] <= 0) { servers.get((int) f[1]).active--; return true; } f[0]--; return false; });
                for (int k = 0; k < 2; k++) {                 // 2 requests per tick
                    Server s = alg.pick(servers, "10.0.0." + rnd.nextInt(50));
                    // service time = (own work + a share of the queue already in flight) / server speed.
                    // A 3x faster server finishes BOTH its own work and its backlog 3x faster.
                    long work = Math.round((10 + rnd.nextInt(20) + 1.0 * s.active) / s.speed);
                    s.active++; s.served++; s.totalLatency += work;
                    inFlight.add(new long[]{work, servers.indexOf(s)});
                }
            }
            StringBuilder sb = new StringBuilder();
            long lat = 0, n = 0;
            for (Server s : servers) { sb.append(String.format("%s=%d ", s.name, s.served)); lat += s.totalLatency; n += s.served; }
            System.out.printf("%-18s served: %s avg latency %.1f ticks%n", alg.name(), sb, (double) lat / n);
        }
    }
}
