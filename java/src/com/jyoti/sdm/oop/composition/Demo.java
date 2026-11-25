package com.jyoti.sdm.oop.composition;

import java.util.ArrayList;
import java.util.List;

/* ========== Inheritance gone wrong: the fragile base class problem ========== */
class CountingListBad extends ArrayList<String> {
    int added = 0;
    @Override public boolean add(String s) { added++; return super.add(s); }
    @Override public boolean addAll(java.util.Collection<? extends String> c) { added += c.size(); return super.addAll(c); }
    // ArrayList.addAll does not call add() today, but a future JDK could change that,
    // and then every element would be counted twice. We depend on the parent's internals.
}

/* ========== Composition: wrap and delegate, depend only on the public contract ========== */
class CountingList {
    private final List<String> inner;
    private int added = 0;
    CountingList(List<String> inner) { this.inner = inner; }
    void add(String s) { added++; inner.add(s); }
    void addAll(List<String> xs) { xs.forEach(this::add); }
    int added() { return added; }
    int size() { return inner.size(); }
}

/* ========== Class explosion vs composable behaviours ========== */
// Inheritance would need: FlyingDuck, QuackingDuck, FlyingQuackingDuck, RubberDuck, ... one class per combination.
interface FlyBehavior { String fly(); }
interface QuackBehavior { String quack(); }
class Wings implements FlyBehavior { public String fly() { return "flaps wings"; } }
class NoFly implements FlyBehavior { public String fly() { return "cannot fly"; } }
class Rocket implements FlyBehavior { public String fly() { return "rocket powered!"; } }
class LoudQuack implements QuackBehavior { public String quack() { return "QUACK"; } }
class Squeak implements QuackBehavior { public String quack() { return "squeak"; } }

class Duck {
    private final String name;
    private FlyBehavior fly;                 // HAS-A, swappable at runtime
    private final QuackBehavior quack;
    Duck(String name, FlyBehavior f, QuackBehavior q) { this.name = name; this.fly = f; this.quack = q; }
    void setFly(FlyBehavior f) { this.fly = f; }
    String show() { return name + ": " + fly.fly() + ", " + quack.quack(); }
}

public class Demo {
    public static void main(String[] args) {
        CountingList list = new CountingList(new ArrayList<>());
        list.addAll(List.of("a", "b", "c"));
        list.add("d");
        System.out.println("composition counted " + list.added() + " adds, size " + list.size());

        Duck mallard = new Duck("Mallard", new Wings(), new LoudQuack());
        Duck rubber = new Duck("Rubber", new NoFly(), new Squeak());
        System.out.println(mallard.show());
        System.out.println(rubber.show());
        rubber.setFly(new Rocket());               // behaviour changed at runtime, impossible with inheritance
        System.out.println(rubber.show());
    }
}
