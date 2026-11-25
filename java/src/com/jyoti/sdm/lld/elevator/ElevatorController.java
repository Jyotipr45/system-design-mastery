package com.jyoti.sdm.lld.elevator;

import java.util.ArrayList;
import java.util.List;

/** Mediator between hall buttons, car buttons and cars. */
public class ElevatorController {
    private final List<Elevator> cars = new ArrayList<>();
    private final DispatchStrategy strategy;
    private final int floors;

    public ElevatorController(int carCount, int floors, DispatchStrategy strategy) {
        for (int i = 1; i <= carCount; i++) cars.add(new Elevator(i, 8));
        this.floors = floors; this.strategy = strategy;
    }

    /** Hall button pressed on a floor (outside the elevator). */
    public Elevator hallCall(int floor, Direction dir) {
        validate(floor);
        Elevator e = strategy.choose(cars, floor, dir);
        e.addStop(floor);
        System.out.println("  hall call at " + floor + " " + dir + " -> assigned E" + e.id() + " (at " + e.floor() + ")");
        return e;
    }

    /** Button pressed inside a car. */
    public void carCall(Elevator e, int floor) { validate(floor); e.addStop(floor); }

    public List<String> tick() {
        List<String> events = new ArrayList<>();
        for (Elevator e : cars) { String s = e.step(); if (s != null) events.add(s); }
        return events;
    }

    public boolean busy() { return cars.stream().anyMatch(Elevator::hasWork); }
    public List<Elevator> cars() { return cars; }
    private void validate(int f) { if (f < 0 || f >= floors) throw new IllegalArgumentException("no floor " + f); }
}
