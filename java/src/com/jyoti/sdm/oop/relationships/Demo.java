package com.jyoti.sdm.oop.relationships;

import java.util.ArrayList;
import java.util.List;

// ---------- COMPOSITION: strong HAS-A. The part cannot exist without the whole. ----------
class Room {
    private final String name;
    Room(String name) { this.name = name; }      // package-private: only House creates rooms
    String name() { return name; }
}
class House {
    private final List<Room> rooms = new ArrayList<>();
    House(String... roomNames) {
        for (String n : roomNames) rooms.add(new Room(n));   // House CREATES and OWNS rooms
    }
    List<String> roomNames() { return rooms.stream().map(Room::name).toList(); }
    // When a House is garbage collected, its Rooms go too. Nobody else holds them.
}

// ---------- AGGREGATION: weak HAS-A. Parts are shared and live independently. ----------
class Player {
    private final String name;
    Player(String name) { this.name = name; }
    String name() { return name; }
}
class Team {
    private final String name;
    private final List<Player> players = new ArrayList<>();
    Team(String name) { this.name = name; }
    void add(Player p) { players.add(p); }        // players are passed IN, not created here
    String roster() { return name + ": " + players.stream().map(Player::name).toList(); }
}

// ---------- ASSOCIATION: a "uses / knows" link with no ownership. ----------
class Doctor {
    private final String name;
    Doctor(String name) { this.name = name; }
    void treat(Patient p) { System.out.println("  Dr " + name + " treats " + p.name()); }   // dependency (uses it in a method)
}
class Patient {
    private final String name;
    private Doctor familyDoctor;               // association (holds a reference)
    Patient(String name) { this.name = name; }
    void assign(Doctor d) { this.familyDoctor = d; }
    String name() { return name; }
    Doctor doctor() { return familyDoctor; }
}

public class Demo {
    public static void main(String[] args) {
        House h = new House("Kitchen", "Bedroom", "Hall");
        System.out.println("Composition  -> house rooms " + h.roomNames());

        Player virat = new Player("Virat");
        Player rohit = new Player("Rohit");
        Team india = new Team("India");
        Team rcb = new Team("RCB");
        india.add(virat); india.add(rohit);
        rcb.add(virat);                                 // same player in two teams
        System.out.println("Aggregation  -> " + india.roster() + " | " + rcb.roster());
        rcb = null;                                     // team gone, player still exists
        System.out.println("  after RCB is gone, Virat still exists: " + virat.name());

        Doctor d = new Doctor("Rao");
        Patient p = new Patient("Asha");
        p.assign(d);
        System.out.println("Association  -> " + p.name() + " has a family doctor");
        p.doctor().treat(p);
    }
}
