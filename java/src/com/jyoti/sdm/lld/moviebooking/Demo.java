package com.jyoti.sdm.lld.moviebooking;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class Demo {
    static class TestClock extends Clock {
        Instant now = Instant.parse("2026-11-27T18:00:00Z");
        public ZoneId getZone() { return ZoneId.of("UTC"); }
        public Clock withZone(ZoneId z) { return this; }
        public Instant instant() { return now; }
    }

    public static void main(String[] args) throws Exception {
        TestClock clock = new TestClock();
        BookingService svc = new BookingService((u, amt, key) -> true, clock, Duration.ofMinutes(5));
        List<Seat> seats = new ArrayList<>();
        for (char row = 'A'; row <= 'C'; row++) for (int n = 1; n <= 4; n++)
            seats.add(new Seat("" + row + n, row == 'C' ? SeatCategory.PREMIUM : SeatCategory.REGULAR));
        svc.addShow(new Show("S1", new Movie("M1", "Interstellar", 169), new Screen("Audi-1", seats), clock.now.plusSeconds(3600)));

        SeatHold h = svc.holdSeats("S1", "asha", Set.of("C1", "C2"));
        System.out.println("asha holds " + h.seatIds() + " until " + h.expiresAt());
        try { svc.holdSeats("S1", "ravi", Set.of("C2", "C3")); }
        catch (SeatUnavailableException e) { System.out.println("ravi rejected: " + e.getMessage() + " (all-or-nothing, C3 not held either)"); }
        Booking b = svc.confirm(h.id());
        System.out.println("booked " + b);

        SeatHold slow = svc.holdSeats("S1", "meera", Set.of("A1"));
        clock.now = clock.now.plus(Duration.ofMinutes(6));                     // she took too long to pay
        try { svc.confirm(slow.id()); } catch (IllegalStateException e) { System.out.println("meera: " + e.getMessage()); }
        System.out.println("A1 is free again, available seats = " + svc.available("S1"));

        // 50 users race for the same 2 seats
        ExecutorService pool = Executors.newFixedThreadPool(16);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger won = new AtomicInteger();
        for (int i = 0; i < 50; i++) {
            String user = "u" + i;
            pool.submit(() -> {
                try { go.await(); SeatHold x = svc.holdSeats("S1", user, Set.of("B1", "B2")); svc.confirm(x.id()); won.incrementAndGet(); }
                catch (SeatUnavailableException ignored) { }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            });
        }
        go.countDown(); pool.shutdown(); pool.awaitTermination(5, TimeUnit.SECONDS);
        System.out.println("50 users raced for B1+B2 -> winners = " + won.get());
        if (won.get() != 1) throw new AssertionError("double booking!");
    }
}
