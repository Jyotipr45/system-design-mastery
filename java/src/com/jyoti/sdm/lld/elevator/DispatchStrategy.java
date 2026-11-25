package com.jyoti.sdm.lld.elevator;

import java.util.Comparator;
import java.util.List;

/** Strategy: which car answers a hall call? */
public interface DispatchStrategy {
    Elevator choose(List<Elevator> cars, int floor, Direction wanted);

    /** Lowest estimated cost (distance + turnaround penalty). */
    static DispatchStrategy nearestCar() {
        return (cars, floor, dir) -> cars.stream().min(Comparator.comparingInt((Elevator e) -> e.costTo(floor, dir)).thenComparingInt(Elevator::id)).orElseThrow();
    }
    /** Zoned: cars split the building into bands (used in tall buildings). */
    static DispatchStrategy zoned(int floorsPerZone) {
        return (cars, floor, dir) -> cars.get(Math.min(cars.size() - 1, floor / floorsPerZone));
    }
}
