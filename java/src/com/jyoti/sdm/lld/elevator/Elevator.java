package com.jyoti.sdm.lld.elevator;

import java.util.TreeSet;

/**
 * One car using the LOOK algorithm: keep moving in the current direction while there are
 * stops ahead, then reverse. Like SCAN (the disk scheduling algorithm) but it turns around
 * at the last request instead of the building's end.
 */
public class Elevator {
    private final int id;
    private int floor = 0;
    private Direction direction = Direction.IDLE;
    private final TreeSet<Integer> upStops = new TreeSet<>();
    private final TreeSet<Integer> downStops = new TreeSet<>();
    private final int capacity;
    private int load = 0;

    public Elevator(int id, int capacity) { this.id = id; this.capacity = capacity; }

    public synchronized void addStop(int target) {
        if (target > floor) upStops.add(target);
        else if (target < floor) downStops.add(target);
        else return;                                    // already here
        if (direction == Direction.IDLE) direction = target > floor ? Direction.UP : Direction.DOWN;
    }

    /** Advance one floor (called once per tick by the controller). Returns a log line or null. */
    public synchronized String step() {
        if (direction == Direction.IDLE) return null;
        if (direction == Direction.UP) {
            if (upStops.isEmpty()) { direction = downStops.isEmpty() ? Direction.IDLE : Direction.DOWN; return null; }
            floor++;
            if (upStops.remove(floor)) return "E" + id + " stops at " + floor + " (going up)";
        } else {
            if (downStops.isEmpty()) { direction = upStops.isEmpty() ? Direction.IDLE : Direction.UP; return null; }
            floor--;
            if (downStops.remove(floor)) return "E" + id + " stops at " + floor + " (going down)";
        }
        return null;
    }

    /** Cost estimate used by the dispatcher: distance, plus a penalty if we must turn around first. */
    public synchronized int costTo(int target, Direction wanted) {
        int d = Math.abs(floor - target);
        if (direction == Direction.IDLE) return d;
        boolean onTheWay = (direction == Direction.UP && target >= floor && wanted != Direction.DOWN)
                        || (direction == Direction.DOWN && target <= floor && wanted != Direction.UP);
        return onTheWay ? d : d + 2 * pendingSpan();
    }
    private int pendingSpan() {
        int hi = upStops.isEmpty() ? floor : upStops.last(), lo = downStops.isEmpty() ? floor : downStops.first();
        return hi - lo;
    }

    public synchronized boolean hasWork() { return direction != Direction.IDLE; }
    public synchronized int floor() { return floor; }
    public synchronized Direction direction() { return direction; }
    public int id() { return id; }
    public boolean canBoard(int people) { return load + people <= capacity; }
}
