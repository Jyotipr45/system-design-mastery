package com.jyoti.sdm.lld.payment;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.Set;

public class Demo {
    public static void main(String[] args) throws Exception {
        PaymentService svc = new PaymentService(List.of(new FlakyCardProvider(), new RazorpayAdapter()));

        Payment p1 = svc.pay(new PaymentRequest("m1", "O-1", 49_900, "INR", PaymentMethod.CARD, "card-4242", "idem-1"));
        System.out.println("card payment: " + p1);
        System.out.println("  history: " + p1.history);

        // The client times out and retries with the SAME key from 10 threads at once
        ExecutorService pool = Executors.newFixedThreadPool(10);
        Set<String> ids = ConcurrentHashMap.newKeySet();
        PaymentRequest upi = new PaymentRequest("m1", "O-2", 1_00_000, "INR", PaymentMethod.UPI, "asha@upi", "idem-2");
        for (int i = 0; i < 10; i++) pool.submit(() -> ids.add(svc.pay(upi).id));
        pool.shutdown(); pool.awaitTermination(5, TimeUnit.SECONDS);
        System.out.println("10 concurrent retries produced payment ids " + ids + " (exactly one charge)");

        Payment declined = svc.pay(new PaymentRequest("m1", "O-3", 500, "INR", PaymentMethod.UPI, "fail@upi", "idem-3"));
        System.out.println("declined: " + declined + " history " + declined.history);

        System.out.println("refund: " + svc.refund(p1.id));
        try { svc.refund(p1.id); } catch (IllegalStateException e) { System.out.println("second refund rejected: " + e.getMessage()); }
        try { svc.pay(new PaymentRequest("m1", "O-9", 999, "INR", PaymentMethod.UPI, "x@upi", "idem-2")); }
        catch (IllegalArgumentException e) { System.out.println("rejected: " + e.getMessage()); }
    }
}
