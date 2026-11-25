package com.jyoti.sdm.lld.meetingroom;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

public class Demo {
    static Slot at(int h1, int m1, int h2, int m2) { return new Slot(LocalDateTime.of(2026, 12, 1, h1, m1), LocalDateTime.of(2026, 12, 1, h2, m2)); }

    public static void main(String[] args) {
        RoomSelection smallestFit = (c, people) -> c.stream().min(Comparator.comparingInt(Room::capacity));
        Scheduler s = new Scheduler(smallestFit);
        s.onNotify(msg -> System.out.println("  [notify] " + msg));
        s.addRoom(new Room("Huddle", 4, Set.of("TV")));
        s.addRoom(new Room("Board", 12, Set.of("TV", "VC")));
        s.addRoom(new Room("Focus", 2, Set.of()));

        Meeting a = s.book("1:1", "asha", List.of("ravi"), at(10, 0, 10, 30), Set.of());
        System.out.println("1:1 -> " + a.room().id() + " (smallest room that fits)");
        Meeting b = s.book("Design review", "asha", List.of("ravi", "meera"), at(10, 0, 11, 0), Set.of("TV"));
        System.out.println("Design review -> " + b.room().id());
        Meeting c = s.book("Client call", "meera", List.of("k1"), at(10, 15, 10, 45), Set.of("VC"));
        System.out.println("Client call needs VC -> " + c.room().id());
        try { s.book("Standup", "x", List.of("a", "b", "c"), at(10, 30, 10, 45), Set.of("VC")); }
        catch (IllegalStateException e) { System.out.println("rejected: " + e.getMessage()); }
        s.cancel(c.id());
        System.out.println("after cancel, Standup -> " + s.book("Standup", "x", List.of("a", "b", "c"), at(10, 30, 10, 45), Set.of("VC")).room().id());

        List<Slot> day = List.of(at(9, 0, 10, 0), at(9, 30, 11, 0), at(10, 0, 10, 30), at(10, 15, 11, 30), at(11, 0, 12, 0));
        System.out.println("min rooms for the day's 5 meetings = " + Scheduler.minRoomsNeeded(day));
    }
}
