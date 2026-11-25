package com.jyoti.sdm.lld.parkinglot.strategy;

import com.jyoti.sdm.lld.parkinglot.model.ParkingFloor;
import com.jyoti.sdm.lld.parkinglot.model.ParkingSpot;
import com.jyoti.sdm.lld.parkinglot.model.Vehicle;
import java.util.List;
import java.util.Optional;

/** Strategy: WHICH spot does a vehicle get? */
public interface SpotAllocationStrategy {
    Optional<ParkingSpot> allocate(List<ParkingFloor> floors, Vehicle vehicle);
}
