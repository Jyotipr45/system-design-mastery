package com.jyoti.sdm.patterns.visitor;

import java.util.List;

/* Element hierarchy is STABLE. Operations on it keep growing (tax, shipping, export...). */
interface CartItem { <R> R accept(CartVisitor<R> v); }
record Book(String title, long price) implements CartItem { public <R> R accept(CartVisitor<R> v) { return v.visit(this); } }
record Electronics(String name, long price, double weightKg) implements CartItem { public <R> R accept(CartVisitor<R> v) { return v.visit(this); } }
record Grocery(String name, long price, boolean perishable) implements CartItem { public <R> R accept(CartVisitor<R> v) { return v.visit(this); } }

/** Visitor: one method per element type. Adding an operation = one new visitor class. */
interface CartVisitor<R> {
    R visit(Book b);
    R visit(Electronics e);
    R visit(Grocery g);
}

class TaxVisitor implements CartVisitor<Long> {
    public Long visit(Book b) { return 0L; }                          // books are exempt
    public Long visit(Electronics e) { return e.price() * 18 / 100; }
    public Long visit(Grocery g) { return g.price() * 5 / 100; }
}
class ShippingVisitor implements CartVisitor<Long> {
    public Long visit(Book b) { return 40L; }
    public Long visit(Electronics e) { return Math.round(e.weightKg() * 60); }
    public Long visit(Grocery g) { return g.perishable() ? 80L : 30L; }
}
class LabelVisitor implements CartVisitor<String> {
    public String visit(Book b) { return "BOOK " + b.title(); }
    public String visit(Electronics e) { return "FRAGILE " + e.name(); }
    public String visit(Grocery g) { return (g.perishable() ? "KEEP COLD " : "") + g.name(); }
}

public class Demo {
    public static void main(String[] args) {
        List<CartItem> cart = List.of(new Book("DDIA", 2_999), new Electronics("Headphones", 5_000, 0.4), new Grocery("Milk", 60, true));
        TaxVisitor tax = new TaxVisitor(); ShippingVisitor ship = new ShippingVisitor(); LabelVisitor label = new LabelVisitor();
        long totalTax = 0, totalShip = 0;
        for (CartItem i : cart) {
            totalTax += i.accept(tax);                        // double dispatch: item type + visitor type
            totalShip += i.accept(ship);
            System.out.println("  label: " + i.accept(label));
        }
        System.out.println("tax = Rs. " + totalTax + ", shipping = Rs. " + totalShip + "  (prices in whole rupees)");

        // Java 17+ alternative for closed hierarchies: sealed interface + switch with patterns (Java 21 for full pattern switch).
    }
}
