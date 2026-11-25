package com.jyoti.sdm.oop.interfaces;

/** Interface = a capability / contract. A class can implement MANY. */
interface Payable {
    long amountDuePaise();
    default boolean isFree() { return amountDuePaise() == 0; }      // default method (Java 8+)
    static Payable free() { return () -> 0; }                        // static factory on an interface
}
interface Refundable { void refund(); }
interface Trackable { String trackingId(); }

/** Abstract class = a partial implementation with shared STATE. A class can extend only ONE. */
abstract class Order implements Payable {
    protected final String id;
    private boolean refunded;

    protected Order(String id) { this.id = id; }

    // shared, concrete behaviour
    public final String summary() { return getClass().getSimpleName() + " " + id + " due=" + amountDuePaise() + (refunded ? " (refunded)" : ""); }
    protected void markRefunded() { refunded = true; }
}

class OnlineOrder extends Order implements Refundable, Trackable {
    private final long price;
    OnlineOrder(String id, long price) { super(id); this.price = price; }
    public long amountDuePaise() { return price + 4_000; }   // + delivery fee
    public void refund() { markRefunded(); System.out.println("  refunded " + id); }
    public String trackingId() { return "TRK-" + id; }
}

class StoreOrder extends Order {
    private final long price;
    StoreOrder(String id, long price) { super(id); this.price = price; }
    public long amountDuePaise() { return price; }
}

public class Demo {
    public static void main(String[] args) {
        OnlineOrder o = new OnlineOrder("A1", 100_000);
        StoreOrder s = new StoreOrder("B2", 50_000);
        System.out.println(o.summary());
        System.out.println(s.summary());

        // Code against capabilities, not classes:
        Refundable r = o;
        r.refund();
        System.out.println(o.summary());
        Trackable t = o;
        System.out.println("tracking: " + t.trackingId());
        System.out.println("free order is free? " + Payable.free().isFree());
    }
}
