package com.jyoti.sdm.lld.parkinglot.model;

import java.util.Objects;

/** Value object. A record is enough: plate + type fully describe it. */
public record Vehicle(String plate, VehicleType type) {
    public Vehicle {
        Objects.requireNonNull(type, "type");
        if (plate == null || plate.isBlank()) throw new IllegalArgumentException("plate is required");
        plate = plate.toUpperCase();
    }
}
