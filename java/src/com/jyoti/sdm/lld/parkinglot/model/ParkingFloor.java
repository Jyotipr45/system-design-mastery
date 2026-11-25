package com.jyoti.sdm.lld.parkinglot.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** A floor OWNS its spots (composition). Spots are grouped by type for fast lookup. */
public class ParkingFloor {
    private final int number;
    private final Map<SpotType, List<ParkingSpot>> spotsByType = new EnumMap<>(SpotType.class);

    public ParkingFloor(int number, Map<SpotType, Integer> layout) {
        this.number = number;
        layout.forEach((type, count) -> {
            List<ParkingSpot> list = new ArrayList<>();
            for (int i = 1; i <= count; i++) list.add(new ParkingSpot("F" + number + "-" + type.name().charAt(0) + i, number, type));
            spotsByType.put(type, list);
        });
    }

    public int number() { return number; }
    public List<ParkingSpot> spots(SpotType type) { return Collections.unmodifiableList(spotsByType.getOrDefault(type, List.of())); }

    public long freeCount(SpotType type) { return spots(type).stream().filter(ParkingSpot::isFree).count(); }
}
