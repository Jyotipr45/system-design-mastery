package com.jyoti.sdm.lld.parkinglot.strategy;

import com.jyoti.sdm.lld.parkinglot.model.ParkingFloor;
import com.jyoti.sdm.lld.parkinglot.model.ParkingSpot;
import com.jyoti.sdm.lld.parkinglot.model.SpotType;
import com.jyoti.sdm.lld.parkinglot.model.Vehicle;
import java.util.List;
import java.util.Optional;

/**
 * Lowest floor first, smallest suitable spot first (best fit).
 * Thread-safe without locks: tryOccupy is a CAS, so if another gate grabs a spot
 * between our isFree() check and our claim, we simply move on to the next one.
 */
public class NearestFirstAllocation implements SpotAllocationStrategy {
    @Override
    public Optional<ParkingSpot> allocate(List<ParkingFloor> floors, Vehicle v) {
        for (ParkingFloor floor : floors) {
            for (SpotType type : v.type().allowedSpots()) {
                for (ParkingSpot spot : floor.spots(type)) {
                    if (spot.isFree() && spot.tryOccupy(v)) return Optional.of(spot);
                }
            }
        }
        return Optional.empty();
    }
}
