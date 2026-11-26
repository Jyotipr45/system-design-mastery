package com.jyoti.sdm.oop.encapsulation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** BAD: public fields. Anyone can put the object into an invalid state. */
class LeakyCart {
    public List<String> items = new ArrayList<>();
    public double total;            // can be set to -50 by anyone
}

/** GOOD: state is private, changes only through methods that protect the rules (invariants). */
class ShoppingCart {
    private static final int MAX_ITEMS = 10;
    private final List<CartItem> items = new ArrayList<>();

    record CartItem(String sku, int qty, long unitPricePaise) {
        CartItem {
            if (qty <= 0) throw new IllegalArgumentException("qty must be positive");
            if (unitPricePaise < 0) throw new IllegalArgumentException("price cannot be negative");
        }
        long subtotal() { return qty * unitPricePaise; }
    }

    public void add(String sku, int qty, long unitPricePaise) {
        if (items.size() >= MAX_ITEMS) throw new IllegalStateException("cart is full");
        items.add(new CartItem(sku, qty, unitPricePaise));
    }

    public void remove(String sku) {
        items.removeIf(i -> i.sku().equals(sku));
    }

    /** Derived value: computed, never stored, so it can never go out of sync. */
    public long totalPaise() {
        return items.stream().mapToLong(CartItem::subtotal).sum();
    }

    /** Return a read-only view so callers cannot bypass add()/remove(). */
    public List<CartItem> items() {
        return Collections.unmodifiableList(items);
    }
}

// Prices are in PAISE: 39_900 paise = Rs. 399.00 (underscores are only digit separators).
public class Demo {
    static String rs(long paise) { return String.format("Rs. %,d.%02d", paise / 100, paise % 100); }

    public static void main(String[] args) {
        LeakyCart leaky = new LeakyCart();
        leaky.total = -50;                  // nothing stops this
        leaky.items = null;                 // or this
        System.out.println("Leaky cart total = " + leaky.total + " (invalid state!)");

        ShoppingCart cart = new ShoppingCart();
        cart.add("BOOK-1", 2, 39_900);   // 2 x Rs. 399 = Rs. 798
        cart.add("PEN-7", 5, 1_000);     // 5 x Rs. 10  = Rs. 50
        System.out.println("Cart total = " + rs(cart.totalPaise()));   // Rs. 848.00

        try {
            cart.items().clear();           // read-only view
        } catch (UnsupportedOperationException e) {
            System.out.println("Cannot modify items directly: encapsulation protected the cart");
        }
        try {
            cart.add("X", 0, 100);
        } catch (IllegalArgumentException e) {
            System.out.println("Rejected: " + e.getMessage());
        }
    }
}
