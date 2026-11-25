package com.jyoti.sdm.lld.hotel;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.concurrent.locks.ReentrantLock;

enum RoomType { SINGLE(3000), DOUBLE(5000), SUITE(12000); final long perNight; RoomType(long p) { perNight = p; } }
enum BookingStatus { CONFIRMED, CANCELLED, CHECKED_IN, CHECKED_OUT }

/** Half-open date range [checkIn, checkOut): a guest leaving on the 5th frees the room for someone arriving on the 5th. */
record Stay(LocalDate checkIn, LocalDate checkOut) {
    Stay {
        if (!checkOut.isAfter(checkIn)) throw new IllegalArgumentException("check-out must be after check-in");
    }
    boolean overlaps(Stay o) { return checkIn.isBefore(o.checkOut) && o.checkIn.isBefore(checkOut); }
    long nights() { return checkOut.toEpochDay() - checkIn.toEpochDay(); }
}

class Room {
    final String number; final RoomType type;
    /** Bookings by check-in date: overlap check only looks at neighbours, O(log n). */
    final NavigableMap<LocalDate, Booking> calendar = new TreeMap<>();
    final ReentrantLock lock = new ReentrantLock();
    Room(String n, RoomType t) { number = n; type = t; }

    boolean isFree(Stay s) {
        Map.Entry<LocalDate, Booking> before = calendar.floorEntry(s.checkIn());     // last booking starting on/before our check-in
        if (before != null && before.getValue().stay().overlaps(s)) return false;
        Map.Entry<LocalDate, Booking> after = calendar.ceilingEntry(s.checkIn());    // first booking starting on/after our check-in
        return after == null || !after.getValue().stay().overlaps(s);
    }
}

record Booking(String id, String guest, Room room, Stay stay, long amount, BookingStatus status) {
    Booking with(BookingStatus s) { return new Booking(id, guest, room, stay, amount, s); }
}

public class Hotel {
    private final Map<String, Room> rooms = new HashMap<>();
    private final Map<String, Booking> bookings = new HashMap<>();
    private int seq;

    public void addRoom(String number, RoomType type) { rooms.put(number, new Room(number, type)); }

    public List<String> search(RoomType type, Stay stay) {
        List<String> out = new ArrayList<>();
        for (Room r : rooms.values()) {
            if (r.type != type) continue;
            r.lock.lock();
            try { if (r.isFree(stay)) out.add(r.number); } finally { r.lock.unlock(); }
        }
        out.sort(String::compareTo);
        return out;
    }

    /** Books the first free room of the type. Per-room lock: check + insert is atomic. */
    public Booking book(String guest, RoomType type, Stay stay) {
        for (String number : search(type, stay)) {
            Room r = rooms.get(number);
            r.lock.lock();
            try {
                if (!r.isFree(stay)) continue;                         // someone took it between search and lock
                Booking b = new Booking("BK" + nextSeq(), guest, r, stay, stay.nights() * type.perNight, BookingStatus.CONFIRMED);
                r.calendar.put(stay.checkIn(), b);
                synchronized (bookings) { bookings.put(b.id(), b); }
                return b;
            } finally { r.lock.unlock(); }
        }
        throw new IllegalStateException("no " + type + " room free for " + stay);
    }

    public Booking cancel(String bookingId) {
        Booking b;
        synchronized (bookings) { b = bookings.get(bookingId); }
        if (b == null || b.status() != BookingStatus.CONFIRMED) throw new IllegalStateException("cannot cancel " + bookingId);
        b.room().lock.lock();
        try { b.room().calendar.remove(b.stay().checkIn()); } finally { b.room().lock.unlock(); }
        Booking c = b.with(BookingStatus.CANCELLED);
        synchronized (bookings) { bookings.put(c.id(), c); }
        return c;
    }
    private synchronized int nextSeq() { return ++seq; }
}
