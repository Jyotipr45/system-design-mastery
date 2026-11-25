package com.jyoti.sdm.lld.meetingroom;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

record Slot(LocalDateTime start, LocalDateTime end) {
    Slot { if (!end.isAfter(start)) throw new IllegalArgumentException("end must be after start"); }
    boolean overlaps(Slot o) { return start.isBefore(o.end) && o.start.isBefore(end); }
}
record Room(String id, int capacity, Set<String> features) {}
record Meeting(String id, String title, String organizer, List<String> attendees, Room room, Slot slot) {}

/** Strategy: among free rooms that fit, which one? Default: smallest room that fits (keeps big rooms free). */
interface RoomSelection { Optional<Room> pick(List<Room> candidates, int people); }

class Calendar {
    private final TreeMap<LocalDateTime, Meeting> byStart = new TreeMap<>();
    synchronized boolean isFree(Slot s) {
        var before = byStart.floorEntry(s.start());
        if (before != null && before.getValue().slot().overlaps(s)) return false;
        var after = byStart.ceilingEntry(s.start());
        return after == null || !after.getValue().slot().overlaps(s);
    }
    synchronized boolean tryAdd(Meeting m) { if (!isFree(m.slot())) return false; byStart.put(m.slot().start(), m); return true; }
    synchronized void remove(Meeting m) { byStart.remove(m.slot().start(), m); }
}

public class Scheduler {
    private final Map<String, Room> rooms = new ConcurrentHashMap<>();
    private final Map<String, Calendar> calendars = new ConcurrentHashMap<>();
    private final Map<String, Meeting> meetings = new ConcurrentHashMap<>();
    private final RoomSelection selection;
    private final List<Consumer<String>> notifiers = new CopyOnWriteArrayList<>();
    private int seq;

    public Scheduler(RoomSelection s) { this.selection = s; }
    public void onNotify(Consumer<String> n) { notifiers.add(n); }
    public void addRoom(Room r) { rooms.put(r.id(), r); calendars.put(r.id(), new Calendar()); }

    public Meeting book(String title, String organizer, List<String> attendees, Slot slot, Set<String> needs) {
        int people = attendees.size() + 1;
        List<Room> candidates = rooms.values().stream()
            .filter(r -> r.capacity() >= people && r.features().containsAll(needs) && calendars.get(r.id()).isFree(slot))
            .sorted(Comparator.comparing(Room::id)).toList();
        List<Room> ordered = new ArrayList<>(candidates);
        while (!ordered.isEmpty()) {
            Room r = selection.pick(ordered, people).orElseThrow();
            Meeting m = new Meeting("MTG-" + next(), title, organizer, attendees, r, slot);
            if (calendars.get(r.id()).tryAdd(m)) {               // atomic re-check + insert
                meetings.put(m.id(), m);
                notifiers.forEach(n -> n.accept("invite " + attendees + " to '" + title + "' in " + r.id()));
                return m;
            }
            ordered.remove(r);                                   // lost a race, try the next best
        }
        throw new IllegalStateException("no room with capacity " + people + " and " + needs + " free at " + slot);
    }

    public void cancel(String meetingId) {
        Meeting m = meetings.remove(meetingId);
        if (m == null) throw new IllegalArgumentException("no meeting " + meetingId);
        calendars.get(m.room().id()).remove(m);
        notifiers.forEach(n -> n.accept("cancelled '" + m.title() + "'"));
    }

    /** Classic interview question: minimum rooms needed for a list of meetings (min-heap of end times). */
    public static int minRoomsNeeded(List<Slot> slots) {
        List<Slot> sorted = new ArrayList<>(slots);
        sorted.sort(Comparator.comparing(Slot::start));
        PriorityQueue<LocalDateTime> ends = new PriorityQueue<>();
        for (Slot s : sorted) {
            if (!ends.isEmpty() && !ends.peek().isAfter(s.start())) ends.poll();   // reuse a room that's free
            ends.add(s.end());
        }
        return ends.size();
    }
    private synchronized int next() { return ++seq; }
}
