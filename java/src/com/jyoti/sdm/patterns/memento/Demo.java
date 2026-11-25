package com.jyoti.sdm.patterns.memento;

import java.util.ArrayDeque;
import java.util.Deque;

/** Originator: owns the state and knows how to snapshot/restore it. */
class GameCharacter {
    private int level = 1, health = 100;
    private String position = "village";

    void play(String moveTo, int damage) { position = moveTo; health -= damage; if (health > 50) level++; }

    /** Memento: an immutable snapshot. Only the originator can read its fields (nested + private). */
    static final class Snapshot {
        private final int level, health; private final String position;
        private Snapshot(int l, int h, String p) { level = l; health = h; position = p; }
    }
    Snapshot save() { return new Snapshot(level, health, position); }
    void restore(Snapshot s) { level = s.level; health = s.health; position = s.position; }
    @Override public String toString() { return "level=" + level + " health=" + health + " at " + position; }
}

/** Caretaker: stores snapshots but cannot look inside them. */
class SaveSlots {
    private final Deque<GameCharacter.Snapshot> history = new ArrayDeque<>();
    void push(GameCharacter.Snapshot s) { history.push(s); }
    GameCharacter.Snapshot pop() { return history.pop(); }
}

public class Demo {
    public static void main(String[] args) {
        GameCharacter hero = new GameCharacter();
        SaveSlots slots = new SaveSlots();
        slots.push(hero.save());
        hero.play("forest", 20);
        slots.push(hero.save());
        System.out.println("after forest: " + hero);
        hero.play("dragon cave", 90);
        System.out.println("after dragon: " + hero + "  (bad move)");
        hero.restore(slots.pop());
        System.out.println("restored:     " + hero);
        hero.restore(slots.pop());
        System.out.println("restored:     " + hero);
    }
}
