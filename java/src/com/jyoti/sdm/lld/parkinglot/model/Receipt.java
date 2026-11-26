package com.jyoti.sdm.lld.parkinglot.model;

import java.time.Duration;

public record Receipt(String ticketId, String plate, String spotId, Duration parked, long feePaise) {
    @Override public String toString() {
        return "Receipt[" + ticketId + " " + plate + " spot " + spotId + " parked " + parked.toMinutes() + " min, fee " + String.format("Rs. %,d.%02d", (feePaise) / 100, Math.abs((feePaise) % 100)) + "]";
    }
}
