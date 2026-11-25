package com.jyoti.sdm.lld.parkinglot;

import com.jyoti.sdm.lld.parkinglot.model.ParkingFloor;
import com.jyoti.sdm.lld.parkinglot.model.SpotType;
import com.jyoti.sdm.lld.parkinglot.model.Ticket;
import com.jyoti.sdm.lld.parkinglot.model.Vehicle;
import com.jyoti.sdm.lld.parkinglot.model.VehicleType;
import com.jyoti.sdm.lld.parkinglot.service.ParkingFullException;
import com.jyoti.sdm.lld.parkinglot.service.ParkingLot;
import com.jyoti.sdm.lld.parkinglot.strategy.FlatDailyCapPricing;
import com.jyoti.sdm.lld.parkinglot.strategy.HourlyPricing;
import com.jyoti.sdm.lld.parkinglot.strategy.NearestFirstAllocation;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class Demo {
    /** A clock we can move forward in the demo, instead of sleeping for hours. */
    static class TestClock extends Clock {
        private Instant now = Instant.parse("2026-11-27T09:00:00Z");
        void advance(Duration d) { now = now.plus(d); }
        public ZoneId getZone() { return ZoneId.of("UTC"); }
        public Clock withZone(ZoneId z) { return this; }
        public Instant instant() { return now; }
    }

    public static void main(String[] args) throws Exception {
        TestClock clock = new TestClock();
        List<ParkingFloor> floors = List.of(
            new ParkingFloor(0, Map.of(SpotType.SMALL, 2, SpotType.MEDIUM, 3, SpotType.LARGE, 1, SpotType.EV, 1)),
            new ParkingFloor(1, Map.of(SpotType.SMALL, 2, SpotType.MEDIUM, 3, SpotType.LARGE, 1)));
        ParkingLot lot = new ParkingLot(floors, new NearestFirstAllocation(), new HourlyPricing(), clock);

        System.out.println("availability: " + lot.availability());
        Ticket car = lot.park(new Vehicle("ka01ab1234", VehicleType.CAR));
        Ticket bike = lot.park(new Vehicle("KA02CD5678", VehicleType.BIKE));
        Ticket ev = lot.park(new Vehicle("KA03EV0001", VehicleType.EV));
        Ticket truck = lot.park(new Vehicle("MH12TR9999", VehicleType.TRUCK));
        for (Ticket t : List.of(car, bike, ev, truck)) System.out.println("parked " + t.vehicle().plate() + " at " + t.spot());

        try { lot.park(new Vehicle("KA01AB1234", VehicleType.CAR)); }
        catch (IllegalStateException e) { System.out.println("rejected: " + e.getMessage()); }

        clock.advance(Duration.ofMinutes(10));
        System.out.println(lot.unpark(bike.id()) + "  (grace period)");
        clock.advance(Duration.ofMinutes(140));
        System.out.println(lot.unpark(car.id()));
        try { lot.unpark(car.id()); } catch (IllegalArgumentException e) { System.out.println("rejected: " + e.getMessage()); }

        lot.setPricing(new FlatDailyCapPricing(new HourlyPricing(), 20_000));   // runtime strategy swap
        clock.advance(Duration.ofHours(30));
        System.out.println(lot.unpark(truck.id()) + "  (daily cap applied)");
        System.out.println(lot.unpark(ev.id()));

        // Concurrency check: 40 cars race through 8 gates for the 9 car-capable spots.
        ExecutorService gates = Executors.newFixedThreadPool(8);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger parked = new AtomicInteger(), full = new AtomicInteger();
        Map<String, String> spotOwners = new ConcurrentHashMap<>();
        List<Runnable> tasks = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            String plate = "RACE" + i;
            tasks.add(() -> {
                try {
                    start.await();
                    Ticket t = lot.park(new Vehicle(plate, VehicleType.CAR));
                    if (spotOwners.putIfAbsent(t.spot().id(), plate) != null) throw new AssertionError("DOUBLE ALLOCATION of " + t.spot());
                    parked.incrementAndGet();
                } catch (ParkingFullException e) { full.incrementAndGet(); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            });
        }
        tasks.forEach(gates::submit);
        start.countDown();
        gates.shutdown();
        gates.awaitTermination(5, TimeUnit.SECONDS);
        System.out.println("race: parked=" + parked.get() + " turnedAway=" + full.get() + " distinctSpots=" + spotOwners.size());
        if (parked.get() != spotOwners.size() || parked.get() != 8) throw new AssertionError("expected 8 medium+large spots to fill exactly");
        System.out.println("availability now: " + lot.availability());
    }
}
