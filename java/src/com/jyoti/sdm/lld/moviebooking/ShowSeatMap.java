package com.jyoti.sdm.lld.moviebooking;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Seat state for ONE show, guarded by ONE lock. Different shows never contend.
 * Seat states: AVAILABLE -> HELD(holdId, expiry) -> BOOKED, or HELD -> AVAILABLE on expiry/cancel.
 */
class ShowSeatMap {
    private final ReentrantLock lock = new ReentrantLock();
    private final Map<String, String> heldBy = new HashMap<>();   // seatId -> holdId
    private final Map<String, Instant> holdExpiry = new HashMap<>(); // holdId -> expiry
    private final Map<String, String> bookedBy = new HashMap<>(); // seatId -> bookingId
    private final Set<String> allSeats;

    ShowSeatMap(Set<String> allSeats) { this.allSeats = allSeats; }

    /** All-or-nothing: either every requested seat is held, or none is. */
    void hold(String holdId, Set<String> seats, Instant now, Instant expiry) {
        lock.lock();
        try {
            purgeExpired(now);
            for (String s : seats) {
                if (!allSeats.contains(s)) throw new IllegalArgumentException("no seat " + s);
                if (bookedBy.containsKey(s) || heldBy.containsKey(s)) throw new SeatUnavailableException("seat " + s + " is not available");
            }
            for (String s : seats) heldBy.put(s, holdId);
            holdExpiry.put(holdId, expiry);
        } finally { lock.unlock(); }
    }

    /** Converts a hold into a booking if it is still valid. */
    void confirm(String holdId, Set<String> seats, String bookingId, Instant now) {
        lock.lock();
        try {
            purgeExpired(now);
            for (String s : seats) if (!holdId.equals(heldBy.get(s))) throw new IllegalStateException("hold " + holdId + " expired or invalid");
            for (String s : seats) { heldBy.remove(s); bookedBy.put(s, bookingId); }
            holdExpiry.remove(holdId);
        } finally { lock.unlock(); }
    }

    void release(String holdId) {
        lock.lock();
        try { heldBy.values().removeIf(holdId::equals); holdExpiry.remove(holdId); } finally { lock.unlock(); }
    }

    void cancelBooking(Set<String> seats) {
        lock.lock();
        try { seats.forEach(bookedBy::remove); } finally { lock.unlock(); }
    }

    long availableCount(Instant now) {
        lock.lock();
        try { purgeExpired(now); return allSeats.size() - heldBy.size() - bookedBy.size(); } finally { lock.unlock(); }
    }

    /** Lazy expiry: clean up holds whose time is up whenever we touch the map. */
    private void purgeExpired(Instant now) {
        holdExpiry.entrySet().removeIf(e -> {
            if (now.isBefore(e.getValue())) return false;
            heldBy.values().removeIf(e.getKey()::equals);
            return true;
        });
    }
}
