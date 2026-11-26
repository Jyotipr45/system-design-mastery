package com.jyoti.sdm.patterns.mediator;

import java.util.ArrayList;
import java.util.List;

/** Mediator: aircraft never talk to each other, only to the control tower. */
interface ControlTower {
    void register(Aircraft a);
    void requestLanding(Aircraft a);
    void runwayCleared(Aircraft a);
}

class Aircraft {
    private final String id; private final ControlTower tower;
    Aircraft(String id, ControlTower tower) { this.id = id; this.tower = tower; tower.register(this); }
    void requestLanding() { System.out.println("  " + id + " requests landing"); tower.requestLanding(this); }
    void clearRunway() { System.out.println("  " + id + " has landed and left the runway"); tower.runwayCleared(this); }
    void notify(String msg) { System.out.println("    -> " + id + " hears: " + msg); }
    String id() { return id; }
}

/** All coordination rules live HERE. Aircraft do not know each other exist. */
class AirportTower implements ControlTower {
    private final List<Aircraft> aircraft = new ArrayList<>();
    private final java.util.ArrayDeque<Aircraft> waiting = new java.util.ArrayDeque<>();
    private Aircraft onRunway;

    public void register(Aircraft a) { aircraft.add(a); }

    public void requestLanding(Aircraft a) {
        if (onRunway != null) { waiting.add(a); a.notify("runway busy with " + onRunway.id() + ", enter holding pattern"); return; }
        grant(a);
    }

    public void runwayCleared(Aircraft a) {
        onRunway = null;
        Aircraft next = waiting.poll();
        if (next != null) grant(next);
    }

    private void grant(Aircraft a) {
        onRunway = a;
        a.notify("cleared to land");
        aircraft.stream().filter(x -> x != a).forEach(x -> x.notify("FYI runway now in use by " + a.id()));
    }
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
        Aircraft c = new Aircraft("UK-303", tower);
        a.requestLanding();     // granted
        b.requestLanding();     // runway busy -> holding
        c.requestLanding();     // runway busy -> holding, queued behind 6E-202
        a.clearRunway();        // tower hands the runway to the next waiting aircraft
        b.clearRunway();
        c.clearRunway();
        System.out.println("Chat room:");

        ChatRoom room = new ChatRoom();
        User asha = new User("asha", room), ravi = new User("ravi", room);
        new User("meera", room);
        asha.say("standup in 5 mins");
        ravi.say("joining");
    }
}
