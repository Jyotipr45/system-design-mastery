package com.jyoti.sdm.hld.probabilistic;

import java.util.BitSet;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

public class Demo {
    /** Bloom filter: "definitely not present" or "probably present". No false negatives. */
    static class BloomFilter {
        private final BitSet bits; private final int m, k;
        BloomFilter(int expected, double fpRate) {
            m = (int) Math.ceil(-expected * Math.log(fpRate) / (Math.log(2) * Math.log(2)));   // optimal bits
            k = Math.max(1, (int) Math.round((double) m / expected * Math.log(2)));         // optimal hash count
            bits = new BitSet(m);
        }
        private int idx(String s, int i) { int h1 = s.hashCode(), h2 = (h1 >>> 16) | 1; return Math.floorMod(h1 + i * h2 * 0x9E3779B1, m); } // double hashing
        void add(String s) { for (int i = 0; i < k; i++) bits.set(idx(s, i)); }
        boolean mightContain(String s) { for (int i = 0; i < k; i++) if (!bits.get(idx(s, i))) return false; return true; }
        String info() { return m + " bits (" + m / 8 / 1024 + " KB), " + k + " hashes"; }
    }

    /** Count-Min Sketch: approximate frequency counts, never underestimates. */
    static class CountMin {
        private final long[][] t; private final int w, d; private final int[] seeds;
        CountMin(int w, int d) { this.w = w; this.d = d; t = new long[d][w]; seeds = new Random(1).ints(d).toArray(); }
        private int col(String s, int row) { return Math.floorMod((s.hashCode() ^ seeds[row]) * 0x9E3779B1, w); }
        void add(String s) { for (int r = 0; r < d; r++) t[r][col(s, r)]++; }
        long estimate(String s) { long m = Long.MAX_VALUE; for (int r = 0; r < d; r++) m = Math.min(m, t[r][col(s, r)]); return m; }
    }

    /** HyperLogLog: count distinct items with ~1.6% error in a few KB. */
    static class HyperLogLog {
        private final int p = 12, m = 1 << p; private final byte[] reg = new byte[m];
        void add(String s) {
            long x = mix(s.hashCode() * 0x9E3779B97F4A7C15L);
            int i = (int) (x >>> (64 - p));
            int rank = Long.numberOfLeadingZeros((x << p) | (1L << (p - 1))) + 1;
            if (rank > reg[i]) reg[i] = (byte) rank;
        }
        long count() {
            double sum = 0; int zeros = 0;
            for (byte r : reg) { sum += Math.pow(2, -r); if (r == 0) zeros++; }
            double est = 0.7213 / (1 + 1.079 / m) * m * m / sum;
            if (est <= 2.5 * m && zeros > 0) est = m * Math.log((double) m / zeros);   // small-range correction
            return Math.round(est);
        }
        private static long mix(long z) { z = (z ^ (z >>> 33)) * 0xff51afd7ed558ccdL; z = (z ^ (z >>> 33)) * 0xc4ceb9fe1a85ec53L; return z ^ (z >>> 33); }
    }

    public static void main(String[] args) {
        BloomFilter bf = new BloomFilter(100_000, 0.01);
        for (int i = 0; i < 100_000; i++) bf.add("user" + i + "@mail.com");
        int fp = 0, fn = 0;
        for (int i = 0; i < 100_000; i++) if (!bf.mightContain("user" + i + "@mail.com")) fn++;
        for (int i = 0; i < 100_000; i++) if (bf.mightContain("other" + i + "@mail.com")) fp++;
        System.out.printf("Bloom: %s, false negatives=%d, false positive rate=%.2f%% (target 1%%)%n", bf.info(), fn, fp / 1000.0);

        CountMin cm = new CountMin(2000, 5);
        Random r = new Random(3);
        long realHot = 0;
        for (int i = 0; i < 200_000; i++) { String k = r.nextInt(10) == 0 ? "#worldcup" : "#tag" + r.nextInt(50_000); if (k.equals("#worldcup")) realHot++; cm.add(k); }
        System.out.println("Count-Min: #worldcup real=" + realHot + " estimate=" + cm.estimate("#worldcup") + " (never under), memory=" + 2000 * 5 * 8 / 1024 + " KB");

        HyperLogLog hll = new HyperLogLog();
        Set<Integer> exact = new HashSet<>();
        for (int i = 0; i < 1_000_000; i++) { int v = r.nextInt(300_000); hll.add("visitor-" + v); exact.add(v); }
        System.out.printf("HyperLogLog: exact distinct=%d estimate=%d (error %.2f%%) using 4 KB vs ~%d MB for a HashSet%n",
            exact.size(), hll.count(), 100.0 * Math.abs(hll.count() - exact.size()) / exact.size(), exact.size() * 48 / 1_000_000);
    }
}
