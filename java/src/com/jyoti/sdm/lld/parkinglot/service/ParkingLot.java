package com.jyoti.sdm.lld.parkinglot.service;

import com.jyoti.sdm.lld.parkinglot.model.ParkingFloor;
import com.jyoti.sdm.lld.parkinglot.model.ParkingSpot;
import com.jyoti.sdm.lld.parkinglot.model.Receipt;
import com.jyoti.sdm.lld.parkinglot.model.SpotType;
import com.jyoti.sdm.lld.parkinglot.model.Ticket;
import com.jyoti.sdm.lld.parkinglot.model.Vehicle;
import com.jyoti.sdm.lld.parkinglot.strategy.PricingStrategy;
import com.jyoti.sdm.lld.parkinglot.strategy.SpotAllocationStrategy;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Facade for gates. Dependencies are injected (DIP), so pricing, allocation and even
 * the clock can be swapped. No GoF singleton: create one instance and share it.
 */
public class ParkingLot {
    private final List<ParkingFloor> floors;
    private final SpotAllocationStrategy allocation;
    private volatile PricingStrategy pricing;                       // can be changed at runtime
    private final Clock clock;
    private final Map<String, Ticket> activeTickets = new ConcurrentHashMap<>();
    private final Map<String, String> plateToTicket = new ConcurrentHashMap<>();
    private final AtomicLong ticketSeq = new AtomicLong();

    public ParkingLot(List<ParkingFloor> floors, SpotAllocationStrategy allocation, PricingStrategy pricing, Clock clock) {
        this.floors = List.copyOf(floors);
        this.allocation = allocation;
        this.pricing = pricing;
        this.clock = clock;
    }

    public Ticket park(Vehicle v) {
        // putIfAbsent makes "same car entering twice" impossible, even from two gates at once
        String placeholder = "PENDING-" + v.plate();
        if (plateToTicket.putIfAbsent(v.plate(), placeholder) != null)
            throw new IllegalStateException(v.plate() + " is already parked");
        try {
            ParkingSpot spot = allocation.allocate(floors, v).orElseThrow(() -> new ParkingFullException(v.plate()));
            Ticket t = new Ticket("T-" + ticketSeq.incrementAndGet(), v, spot, clock.instant());
            activeTickets.put(t.id(), t);
            plateToTicket.put(v.plate(), t.id());
            return t;
        } catch (RuntimeException e) {
            plateToTicket.remove(v.plate(), placeholder);   // roll back the reservation
            throw e;
        }
    }

    public Receipt unpark(String ticketId) {
        Ticket t = activeTickets.remove(ticketId);          // remove is atomic: a ticket can be used once
        if (t == null) throw new IllegalArgumentException("unknown or already used ticket " + ticketId);
        Instant exit = clock.instant();
        long fee = pricing.feePaise(t, exit);
        t.spot().release();
        plateToTicket.remove(t.vehicle().plate());
        return new Receipt(t.id(), t.vehicle().plate(), t.spot().id(), Duration.between(t.entryTime(), exit), fee);
    }

    public void setPricing(PricingStrategy p) { this.pricing = p; }

    public Map<SpotType, Long> availability() {
        Map<SpotType, Long> m = new EnumMap<>(SpotType.class);
        for (SpotType t : SpotType.values()) m.put(t, floors.stream().mapToLong(f -> f.freeCount(t)).sum());
        return m;
    }

    public int activeCount() { return activeTickets.size(); }
}
