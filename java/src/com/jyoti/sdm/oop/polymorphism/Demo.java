package com.jyoti.sdm.oop.polymorphism;

import java.util.List;

interface Shape {
    double area();
    default String describe() { return getClass().getSimpleName() + " with area " + String.format("%.2f", area()); }
}

record Circle(double r) implements Shape { public double area() { return Math.PI * r * r; } }
record Rect(double w, double h) implements Shape { public double area() { return w * h; } }
record Triangle(double b, double h) implements Shape { public double area() { return 0.5 * b * h; } }

class Printer {
    // COMPILE TIME polymorphism (overloading): chosen by the compiler from the argument types
    void print(int x) { System.out.println("int: " + x); }
    void print(double x) { System.out.println("double: " + x); }
    void print(String x) { System.out.println("String: " + x); }
}

class Animal { String sound() { return "..."; } }
class Dog extends Animal { @Override String sound() { return "Woof"; } }
class Cat extends Animal { @Override String sound() { return "Meow"; } }

public class Demo {
    public static void main(String[] args) {
        // RUNTIME polymorphism: one call site, many behaviours. The JVM picks the method
        // from the ACTUAL object type at runtime (dynamic dispatch via the vtable).
        List<Shape> shapes = List.of(new Circle(1), new Rect(2, 3), new Triangle(4, 5));
        double total = 0;
        for (Shape s : shapes) {
            System.out.println(s.describe());
            total += s.area();          // no if/else on type anywhere
        }
        System.out.printf("Total area %.2f%n", total);

        Animal a = new Dog();           // declared type Animal, actual type Dog
        System.out.println("Animal a = new Dog(); a.sound() -> " + a.sound());
        a = new Cat();
        System.out.println("a = new Cat(); a.sound() -> " + a.sound());

        Printer p = new Printer();
        p.print(5); p.print(5.0); p.print("five");

        // Java 17 pattern matching: when you DO need the concrete type
        Shape s = shapes.get(1);
        if (s instanceof Rect r && r.w() != r.h()) System.out.println("It's a non-square rectangle " + r);
    }
}
