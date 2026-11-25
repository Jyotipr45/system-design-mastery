package com.jyoti.sdm.lld.moviebooking;

import java.time.Instant;
import java.util.List;
import java.util.Set;

enum SeatCategory { REGULAR(200), PREMIUM(350), RECLINER(600); final long price; SeatCategory(long p) { price = p; } }

record Movie(String id, String title, int minutes) {}
record Seat(String id, SeatCategory category) {}
record Screen(String id, List<Seat> seats) {}
record Show(String id, Movie movie, Screen screen, Instant start) {}

enum BookingStatus { CONFIRMED, CANCELLED }
record Booking(String id, String showId, String user, Set<String> seatIds, long amount, BookingStatus status) {}

/** A temporary hold on seats while the user pays. Expires automatically. */
record SeatHold(String id, String showId, String user, Set<String> seatIds, Instant expiresAt) {
    boolean expired(Instant now) { return !now.isBefore(expiresAt); }
}
