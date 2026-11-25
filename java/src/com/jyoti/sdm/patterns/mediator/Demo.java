package com.jyoti.sdm.patterns.mediator;

import java.util.ArrayList;
import java.util.List;

/** Mediator: aircraft never talk to each other, only to the control tower. */
interface ControlTower {
    void register(Aircraft a);
    boolean requestLanding(Aircraft a);
    void landed(Aircraft a);
}

class Aircraft {
    private final String id; private final ControlTower tower;
    Aircraft(String id, ControlTower tower) { this.id = id; this.tower = tower; tower.register(this); }
    void land() {
        if (tower.requestLanding(this)) { System.out.println("  " + id + " landing"); tower.landed(this); }
        else System.out.println("  " + id + " holding pattern");
    }
    void notify(String msg) { System.out.println("  " + id + " received: " + msg); }
    String id() { return id; }
}

class AirportTower implements ControlTower {
    private final List<Aircraft> aircraft = new ArrayList<>();
    private Aircraft onRunway;
    public void register(Aircraft a) { aircraft.add(a); }
    public boolean requestLanding(Aircraft a) {
        if (onRunway != null) return false;
        onRunway = a;
        aircraft.stream().filter(x -> x != a).forEach(x -> x.notify("runway busy, " + a.id() + " landing"));
        return true;
    }
    public void landed(Aircraft a) { onRunway = null; }
}

/* Chat room: the most common interview example. */
class ChatRoom {
    private final List<User> users = new ArrayList<>();
    void join(User u) { users.add(u); }
    void send(User from, String msg) { users.stream().filter(u -> u != from).forEach(u -> u.receive(from.name, msg)); }
}
class User {
    final String name; private final ChatRoom room;
    User(String name, ChatRoom room) { this.name = name; this.room = room; room.join(this); }
    void say(String m) { room.send(this, m); }
    void receive(String from, String m) { System.out.println("  [" + name + "] " + from + ": " + m); }
}

public class Demo {
    public static void main(String[] args) {
        AirportTower tower = new AirportTower();
        Aircraft a = new Aircraft("AI-101", tower), b = new Aircraft("6E-202", tower);
        new Aircraft("UK-303", tower);
        a.land(); b.land();

        ChatRoom room = new ChatRoom();
        User asha = new User("asha", room), ravi = new User("ravi", room);
        new User("meera", room);
        asha.say("standup in 5 mins");
        ravi.say("joining");
    }
}
