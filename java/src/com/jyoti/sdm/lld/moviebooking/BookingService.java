package com.jyoti.sdm.lld.moviebooking;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

public class BookingService {
    private final Map<String, Show> shows = new ConcurrentHashMap<>();
    private final Map<String, ShowSeatMap> seatMaps = new ConcurrentHashMap<>();
    private final Map<String, SeatHold> holds = new ConcurrentHashMap<>();
    private final Map<String, Booking> bookings = new ConcurrentHashMap<>();
    private final PaymentGateway payments;
    private final Clock clock;
    private final Duration holdTtl;
    private final AtomicLong seq = new AtomicLong();

    public BookingService(PaymentGateway payments, Clock clock, Duration holdTtl) { this.payments = payments; this.clock = clock; this.holdTtl = holdTtl; }

    public void addShow(Show s) {
        shows.put(s.id(), s);
        seatMaps.put(s.id(), new ShowSeatMap(s.screen().seats().stream().map(Seat::id).collect(Collectors.toSet())));
    }

    /** Step 1: user picks seats -> they are held for holdTtl (e.g. 5 minutes) while paying. */
    public SeatHold holdSeats(String showId, String user, Set<String> seatIds) {
        Instant now = clock.instant();
        SeatHold h = new SeatHold("H-" + seq.incrementAndGet(), showId, user, Set.copyOf(seatIds), now.plus(holdTtl));
        seatMap(showId).hold(h.id(), h.seatIds(), now, h.expiresAt());
        holds.put(h.id(), h);
        return h;
    }

    /** Step 2: pay, then confirm. Payment uses the hold id as idempotency key so retries never double charge. */
    public Booking confirm(String holdId) {
        SeatHold h = holds.get(holdId);
        if (h == null) throw new IllegalArgumentException("unknown hold");
        if (h.expired(clock.instant())) { release(holdId); throw new IllegalStateException("hold expired, please select seats again"); }
        long amount = price(h);
        if (!payments.charge(h.user(), amount, h.id())) { release(holdId); throw new IllegalStateException("payment failed"); }
        String bookingId = "B-" + seq.incrementAndGet();
        seatMap(h.showId()).confirm(h.id(), h.seatIds(), bookingId, clock.instant());
        holds.remove(holdId);
        Booking b = new Booking(bookingId, h.showId(), h.user(), h.seatIds(), amount, BookingStatus.CONFIRMED);
        bookings.put(b.id(), b);
        return b;
    }

    public void release(String holdId) {
        SeatHold h = holds.remove(holdId);
        if (h != null) seatMap(h.showId()).release(holdId);
    }

    public Booking cancel(String bookingId) {
        Booking b = bookings.computeIfPresent(bookingId, (k, old) -> old.status() == BookingStatus.CANCELLED ? old
            : new Booking(old.id(), old.showId(), old.user(), old.seatIds(), old.amount(), BookingStatus.CANCELLED));
        if (b == null) throw new IllegalArgumentException("unknown booking");
        seatMap(b.showId()).cancelBooking(b.seatIds());
        return b;
    }

    public long available(String showId) { return seatMap(showId).availableCount(clock.instant()); }

    private long price(SeatHold h) {
        Map<String, Seat> seats = shows.get(h.showId()).screen().seats().stream().collect(Collectors.toMap(Seat::id, s -> s));
        return h.seatIds().stream().mapToLong(id -> seats.get(id).category().price).sum();
    }
    private ShowSeatMap seatMap(String showId) {
        ShowSeatMap m = seatMaps.get(showId);
        if (m == null) throw new IllegalArgumentException("unknown show " + showId);
        return m;
    }
    static Set<String> seats(String... ids) { return new HashSet<>(Set.of(ids)); }
}
