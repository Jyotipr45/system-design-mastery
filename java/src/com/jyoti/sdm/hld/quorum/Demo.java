package com.jyoti.sdm.hld.quorum;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Leaderless replication (Dynamo/Cassandra): N replicas, write to W, read from R. R + W > N => reads see the latest write. */
public class Demo {
    record Versioned(long version, String value) {}

    static class Cluster {
        final List<Versioned> replicas = new ArrayList<>(); final Random rnd;
        Cluster(int n, long seed) { for (int i = 0; i < n; i++) replicas.add(new Versioned(0, "v0")); rnd = new Random(seed); }
        void write(long version, String value, int w) {
            List<Integer> idx = shuffled();
            for (int i = 0; i < w; i++) replicas.set(idx.get(i), new Versioned(version, value));   // others miss it (slow/down)
        }
        Versioned read(int r) {
            List<Integer> idx = shuffled(); Versioned best = null;
            for (int i = 0; i < r; i++) { Versioned v = replicas.get(idx.get(i)); if (best == null || v.version() > best.version()) best = v; }
            for (int i = 0; i < r; i++) replicas.set(idx.get(i), best);   // read repair: fix stale replicas we touched
            return best;
        }
        List<Integer> shuffled() { List<Integer> l = new ArrayList<>(); for (int i = 0; i < replicas.size(); i++) l.add(i); Collections.shuffle(l, rnd); return l; }
    }

    public static void main(String[] args) {
        int n = 5;
        for (int[] rw : new int[][]{{1, 1}, {2, 2}, {3, 3}, {1, 5}, {5, 1}}) {
            int r = rw[0], w = rw[1], stale = 0, trials = 10_000;
            for (int t = 0; t < trials; t++) {
                Cluster c = new Cluster(n, t);
                c.write(1, "new", w);
                if (c.read(r).version() != 1) stale++;
            }
            System.out.printf("N=%d R=%d W=%d  R+W>N=%-5s stale reads: %5.1f%%%n", n, r, w, r + w > n, 100.0 * stale / trials);
        }
        System.out.println("R=3,W=3 tolerates 2 slow/down replicas for both reads and writes; R=1,W=5 gives fast reads but any down replica blocks writes.");
    }
}
