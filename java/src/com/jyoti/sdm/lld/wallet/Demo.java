package com.jyoti.sdm.lld.wallet;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class Demo {
    public static void main(String[] args) throws Exception {
        Wallet w = new Wallet(1_00_000_00);
        w.open("A", "Asha"); w.open("B", "Ravi");
        w.topUp("A", 10_000_00, "top-1");
        w.topUp("B", 5_000_00, "top-2");
        w.transfer("A", "B", 2_500_00, "p2p-1");
        w.transfer("A", "B", 2_500_00, "p2p-1");                 // retry: same key, no second transfer
        System.out.println("after transfer + retry: A=" + String.format("Rs. %,d.%02d", (w.balance("A")) / 100, Math.abs((w.balance("A")) % 100)) + " B=" + String.format("Rs. %,d.%02d", (w.balance("B")) / 100, Math.abs((w.balance("B")) % 100)));
        try { w.transfer("B", "A", 2_00_000_00, "p2p-big"); } catch (RuntimeException e) { System.out.println("rejected: " + e.getMessage()); }
        try { w.withdraw("B", 9_000_00, "wd-1"); } catch (InsufficientFundsException e) { System.out.println("rejected: " + e.getMessage()); }

        // 2000 concurrent transfers in BOTH directions: no deadlock, no lost money
        ExecutorService pool = Executors.newFixedThreadPool(16);
        for (int i = 0; i < 2000; i++) {
            int n = i;
            pool.submit(() -> {
                try { if (n % 2 == 0) w.transfer("A", "B", 100, "c-" + n); else w.transfer("B", "A", 100, "c-" + n); }
                catch (InsufficientFundsException ignored) { }
            });
        }
        pool.shutdown();
        if (!pool.awaitTermination(10, TimeUnit.SECONDS)) throw new AssertionError("deadlock?");
        long total = w.balance("A") + w.balance("B");
        System.out.println("after 2000 concurrent opposite transfers: A=" + String.format("Rs. %,d.%02d", (w.balance("A")) / 100, Math.abs((w.balance("A")) % 100)) + " B=" + String.format("Rs. %,d.%02d", (w.balance("B")) / 100, Math.abs((w.balance("B")) % 100)) + " total=" + String.format("Rs. %,d.%02d", (total) / 100, Math.abs((total) % 100)));
        if (total != 15_000_00) throw new AssertionError("money created or destroyed");
        System.out.println("ledger reconciles: " + w.reconcile() + ", entries for A: " + w.statement("A").size());
    }
}
