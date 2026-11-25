package com.jyoti.sdm.lld.carrental;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

enum VehicleCategory { HATCHBACK, SEDAN, SUV }
record Vehicle(String id, String model, VehicleCategory category, String branch) {}
record Period(Instant from, Instant to) {
    Period { if (!to.isAfter(from)) throw new IllegalArgumentException("end must be after start"); }
    boolean overlaps(Period o) { return from.isBefore(o.to) && o.from.isBefore(to); }
    long hours() { return Math.max(1, (Duration.between(from, to).toMinutes() + 59) / 60); }
}
enum ReservationStatus { BOOKED, PICKED_UP, RETURNED, CANCELLED }
record Reservation(String id, String customer, Vehicle vehicle, Period period, long quotedPaise, ReservationStatus status) {}

/** Strategy: pricing can be hourly, daily-capped, weekend surge... */
interface PricingStrategy { long price(VehicleCategory c, Period p); }
class DailyCappedPricing implements PricingStrategy {
    private final Map<VehicleCategory, long[]> rates = Map.of(          // {per hour, per day cap} in paise
        VehicleCategory.HATCHBACK, new long[]{15_000, 1_50_000}, VehicleCategory.SEDAN, new long[]{25_000, 2_50_000}, VehicleCategory.SUV, new long[]{40_000, 4_00_000});
    public long price(VehicleCategory c, Period p) {
        long h = p.hours(), days = h / 24, rem = h % 24;
        long[] r = rates.get(c);
        return days * r[1] + Math.min(rem * r[0], r[1]);
    }
}

public class CarRental {
    private final Map<String, Vehicle> fleet = new HashMap<>();
    private final Map<String, List<Reservation>> byVehicle = new ConcurrentHashMap<>();
    private final Map<String, ReentrantLock> locks = new ConcurrentHashMap<>();
    private final Map<String, Reservation> reservations = new ConcurrentHashMap<>();
    private final PricingStrategy pricing;
    private int seq;

    public CarRental(PricingStrategy p) { this.pricing = p; }

    public void addVehicle(Vehicle v) { fleet.put(v.id(), v); byVehicle.put(v.id(), new ArrayList<>()); locks.put(v.id(), new ReentrantLock()); }

    public List<Vehicle> available(String branch, VehicleCategory c, Period p) {
        return fleet.values().stream().filter(v -> v.branch().equals(branch) && v.category() == c && isFree(v.id(), p)).sorted((a, b) -> a.id().compareTo(b.id())).toList();
    }

    public Reservation reserve(String customer, String branch, VehicleCategory c, Period p) {
        for (Vehicle v : available(branch, c, p)) {
            ReentrantLock l = locks.get(v.id());
            l.lock();                                         // per-vehicle lock: other cars are booked in parallel
            try {
                if (!isFree(v.id(), p)) continue;
                Reservation r = new Reservation("R" + next(), customer, v, p, pricing.price(c, p), ReservationStatus.BOOKED);
                byVehicle.get(v.id()).add(r);
                reservations.put(r.id(), r);
                return r;
            } finally { l.unlock(); }
        }
        throw new IllegalStateException("no " + c + " available at " + branch);
    }

    public Reservation transition(String id, ReservationStatus to) {
        Reservation r = reservations.get(id);
        boolean ok = switch (r.status()) {
            case BOOKED -> to == ReservationStatus.PICKED_UP || to == ReservationStatus.CANCELLED;
            case PICKED_UP -> to == ReservationStatus.RETURNED;
            default -> false;
        };
        if (!ok) throw new IllegalStateException(r.status() + " -> " + to + " not allowed");
        Reservation n = new Reservation(r.id(), r.customer(), r.vehicle(), r.period(), r.quotedPaise(), to);
        locks.get(r.vehicle().id()).lock();
        try {
            List<Reservation> list = byVehicle.get(r.vehicle().id());
            list.remove(r);
            if (to != ReservationStatus.CANCELLED && to != ReservationStatus.RETURNED) list.add(n);
        } finally { locks.get(r.vehicle().id()).unlock(); }
        reservations.put(id, n);
        return n;
    }

    private boolean isFree(String vehicleId, Period p) {
        ReentrantLock l = locks.get(vehicleId);
        l.lock();
        try { return byVehicle.get(vehicleId).stream().noneMatch(r -> r.period().overlaps(p)); } finally { l.unlock(); }
    }
    private synchronized int next() { return ++seq; }
}
