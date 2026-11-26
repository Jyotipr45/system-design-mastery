package com.jyoti.sdm.lld.carrental;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class Demo {
    public static void main(String[] args) throws Exception {
        CarRental cr = new CarRental(new DailyCappedPricing());
        cr.addVehicle(new Vehicle("V1", "Swift", VehicleCategory.HATCHBACK, "BLR"));
        cr.addVehicle(new Vehicle("V2", "City", VehicleCategory.SEDAN, "BLR"));
        cr.addVehicle(new Vehicle("V3", "Creta", VehicleCategory.SUV, "BLR"));
        Instant t0 = Instant.parse("2026-12-01T09:00:00Z");
        Period twoDays = new Period(t0, t0.plus(Duration.ofHours(50)));

        Reservation r = cr.reserve("Asha", "BLR", VehicleCategory.SUV, twoDays);
        System.out.println("Asha: " + r.vehicle().model() + " for " + twoDays.hours() + "h, quote " + String.format("Rs. %,d.%02d", (r.quotedPaise()) / 100, Math.abs((r.quotedPaise()) % 100)));
        try { cr.reserve("Ravi", "BLR", VehicleCategory.SUV, new Period(t0.plus(Duration.ofHours(10)), t0.plus(Duration.ofHours(20)))); }
        catch (IllegalStateException e) { System.out.println("Ravi: " + e.getMessage()); }
        System.out.println("pickup -> " + cr.transition(r.id(), ReservationStatus.PICKED_UP).status());
        try { cr.transition(r.id(), ReservationStatus.CANCELLED); } catch (IllegalStateException e) { System.out.println("rejected: " + e.getMessage()); }
        System.out.println("return -> " + cr.transition(r.id(), ReservationStatus.RETURNED).status());

        ExecutorService pool = Executors.newFixedThreadPool(8);
        AtomicInteger won = new AtomicInteger();
        Period weekend = new Period(t0.plus(Duration.ofDays(5)), t0.plus(Duration.ofDays(7)));
        for (int i = 0; i < 20; i++) { int c = i; pool.submit(() -> { try { cr.reserve("c" + c, "BLR", VehicleCategory.SEDAN, weekend); won.incrementAndGet(); } catch (IllegalStateException ignored) { } }); }
        pool.shutdown(); pool.awaitTermination(5, TimeUnit.SECONDS);
        System.out.println("20 customers raced for 1 sedan -> reservations = " + won.get());
        if (won.get() != 1) throw new AssertionError("double booking");
    }
}
