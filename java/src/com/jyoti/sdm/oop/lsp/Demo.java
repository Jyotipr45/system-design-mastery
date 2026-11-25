package com.jyoti.sdm.oop.lsp;

import java.util.List;

/* ---------- Classic violation: Square extends Rectangle ---------- */
class Rectangle {
    protected int w, h;
    void setWidth(int w) { this.w = w; }
    void setHeight(int h) { this.h = h; }
    int area() { return w * h; }
}
class Square extends Rectangle {
    @Override void setWidth(int w) { this.w = w; this.h = w; }   // silently changes height too
    @Override void setHeight(int h) { this.w = h; this.h = h; }
}

/* ---------- Violation 2: a subclass that throws where the parent promised to work ---------- */
class Bird { void fly() { System.out.println("  flying"); } }
class Penguin extends Bird { @Override void fly() { throw new UnsupportedOperationException("penguins can't fly"); } }

/* ---------- Fix: model capabilities honestly ---------- */
interface Shape { int area(); }
record Rect(int w, int h) implements Shape { public int area() { return w * h; } }
record Sq(int side) implements Shape { public int area() { return side * side; } }

interface Animal { String name(); }
interface Flyer extends Animal { default String fly() { return name() + " is flying"; } }
record Sparrow(String name) implements Flyer {}
record PenguinFixed(String name) implements Animal {}

public class Demo {
    /** Written against the Rectangle contract: setting width must not change height. */
    static void resizeAndCheck(Rectangle r) {
        r.setWidth(5);
        r.setHeight(4);
        System.out.println("  expected area 20, got " + r.area() + (r.area() == 20 ? " OK" : "  <- LSP VIOLATED"));
    }

    public static void main(String[] args) {
        System.out.println("Rectangle:"); resizeAndCheck(new Rectangle());
        System.out.println("Square passed as Rectangle:"); resizeAndCheck(new Square());

        System.out.println("Birds:");
        for (Bird b : List.of(new Bird(), new Penguin())) {
            try { b.fly(); } catch (UnsupportedOperationException e) { System.out.println("  crash: " + e.getMessage() + "  <- LSP VIOLATED"); }
        }

        System.out.println("Fixed design:");
        List<Shape> shapes = List.of(new Rect(5, 4), new Sq(4));
        shapes.forEach(s -> System.out.println("  " + s + " area " + s.area()));
        List<Flyer> flyers = List.of(new Sparrow("sparrow"));   // a penguin cannot even be put here
        flyers.forEach(f -> System.out.println("  " + f.fly()));
        System.out.println("  " + new PenguinFixed("penguin").name() + " is an Animal but not a Flyer, so nobody asks it to fly");
    }
}
