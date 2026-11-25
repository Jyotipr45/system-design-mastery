package com.jyoti.sdm.oop.overloading;

class Calculator {
    // OVERLOADING: same name, different parameter lists. Resolved at COMPILE time.
    int add(int a, int b) { return a + b; }
    int add(int a, int b, int c) { return a + b + c; }
    double add(double a, double b) { return a + b; }
    String add(String a, String b) { return a + b; }
    // int add(int x, int y) { ... }   <- illegal: same signature
    // long add(int a, int b) { ... }  <- illegal: return type alone does not overload
}

class Parent {
    Number value() { return 1; }
    void greet() { System.out.println("  Parent.greet"); }
    static void util() { System.out.println("  Parent.util (static)"); }
    private void secret() { }
}

class Child extends Parent {
    // OVERRIDING: same signature in a subclass. Resolved at RUNTIME.
    @Override Integer value() { return 2; }              // covariant return type is allowed
    @Override void greet() { System.out.println("  Child.greet"); }
    static void util() { System.out.println("  Child.util (static, HIDES not overrides)"); }
    // private methods are not inherited, so secret() here would be a brand new method
}

class Overload {
    static void call(Object o) { System.out.println("  call(Object)"); }
    static void call(String s) { System.out.println("  call(String)"); }
    static void box(long x) { System.out.println("  box(long) widening wins"); }
    static void box(Integer x) { System.out.println("  box(Integer)"); }
}

public class Demo {
    public static void main(String[] args) {
        Calculator c = new Calculator();
        System.out.println("add ints = " + c.add(1, 2) + ", 3 ints = " + c.add(1, 2, 3) + ", doubles = " + c.add(1.5, 2.5) + ", strings = " + c.add("a", "b"));

        Parent p = new Child();
        p.greet();                       // Child.greet : runtime type decides
        p.util();                        // Parent.util : static methods use the DECLARED type
        System.out.println("  value() = " + p.value());

        Object o = "hello";
        Overload.call(o);                // call(Object)! overload choice uses the declared type
        Overload.call("hello");          // call(String)
        Overload.box(5);                 // int -> long widening beats boxing to Integer
    }
}
