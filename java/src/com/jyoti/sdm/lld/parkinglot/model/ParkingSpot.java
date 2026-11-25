package com.jyoti.sdm.lld.parkinglot.model;

import java.util.concurrent.atomic.AtomicReference;

/**
 * A spot knows its own occupancy. tryOccupy is ATOMIC (compare-and-set),
 * so two entry gates can never put two vehicles in the same spot.
 */
public class ParkingSpot {
    private final String id;
    private final int floor;
    private final SpotType type;
    private final AtomicReference<Vehicle> occupant = new AtomicReference<>();

    public ParkingSpot(String id, int floor, SpotType type) { this.id = id; this.floor = floor; this.type = type; }

    public boolean tryOccupy(Vehicle v) { return occupant.compareAndSet(null, v); }

    public void release() {
        if (occupant.getAndSet(null) == null) throw new IllegalStateException("spot " + id + " was already free");
    }

    public boolean isFree() { return occupant.get() == null; }
    public String id() { return id; }
    public int floor() { return floor; }
    public SpotType type() { return type; }
    @Override public String toString() { return id + "(" + type + ")"; }
}
