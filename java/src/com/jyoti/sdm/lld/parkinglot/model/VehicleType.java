package com.jyoti.sdm.lld.parkinglot.model;

import java.util.EnumSet;
import java.util.Set;

public enum VehicleType {
    BIKE(EnumSet.of(SpotType.SMALL, SpotType.MEDIUM, SpotType.LARGE)),
    CAR(EnumSet.of(SpotType.MEDIUM, SpotType.LARGE)),
    EV(EnumSet.of(SpotType.EV, SpotType.MEDIUM, SpotType.LARGE)),   // prefers EV spots, falls back to regular
    TRUCK(EnumSet.of(SpotType.LARGE));

    private final Set<SpotType> allowed;
    VehicleType(Set<SpotType> allowed) { this.allowed = allowed; }
    /** Ordered from best fit to worst, so we don't waste large spots on bikes. */
    public Set<SpotType> allowedSpots() { return allowed; }
}
