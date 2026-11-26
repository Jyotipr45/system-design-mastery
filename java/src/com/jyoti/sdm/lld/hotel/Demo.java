package com.jyoti.sdm.lld.hotel;

import java.time.LocalDate;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class Demo {
    static Stay stay(String in, String out) { return new Stay(LocalDate.parse(in), LocalDate.parse(out)); }

    public static void main(String[] args) throws Exception {
        Hotel h = new Hotel();
        h.addRoom("101", RoomType.DOUBLE); h.addRoom("102", RoomType.DOUBLE); h.addRoom("201", RoomType.SUITE);

        Booking a = h.book("Asha", RoomType.DOUBLE, stay("2026-12-20", "2026-12-24"));
        System.out.println("Asha -> room " + a.room().number + " for " + a.stay().nights() + " nights, Rs. " + String.format("%,d", a.amount()) + " (whole rupees)");
        Booking b = h.book("Ravi", RoomType.DOUBLE, stay("2026-12-22", "2026-12-26"));
        System.out.println("Ravi (overlapping dates) -> room " + b.room().number);
        Booking c = h.book("Meera", RoomType.DOUBLE, stay("2026-12-24", "2026-12-25"));
        System.out.println("Meera checks in the day Asha checks out -> room " + c.room().number + " (half-open ranges)");
        System.out.println("free doubles 23-25 Dec: " + h.search(RoomType.DOUBLE, stay("2026-12-23", "2026-12-25")));
        h.cancel(b.id());
        System.out.println("after Ravi cancels: " + h.search(RoomType.DOUBLE, stay("2026-12-23", "2026-12-25")));

        // 30 guests race for 1 suite on the same night
        ExecutorService pool = Executors.newFixedThreadPool(10);
        AtomicInteger ok = new AtomicInteger();
        for (int i = 0; i < 30; i++) { int g = i; pool.submit(() -> { try { h.book("g" + g, RoomType.SUITE, stay("2026-12-31", "2027-01-01")); ok.incrementAndGet(); } catch (IllegalStateException ignored) { } }); }
        pool.shutdown(); pool.awaitTermination(5, TimeUnit.SECONDS);
        System.out.println("30 guests raced for 1 suite on NYE -> bookings made = " + ok.get());
        if (ok.get() != 1) throw new AssertionError("double booking");
    }
}
