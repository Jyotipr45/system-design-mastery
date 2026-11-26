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
    public final String summary() {
        return getClass().getSimpleName() + " " + id + " total=" + Demo.rs(amountDuePaise())
                + (refunded ? " (REFUNDED, customer owes nothing)" : "");
    }
    protected void markRefunded() { refunded = true; }
}

class OnlineOrder extends Order implements Refundable, Trackable {
    private final long pricePaise;
    OnlineOrder(String id, long pricePaise) { super(id); this.pricePaise = pricePaise; }
    public long amountDuePaise() { return pricePaise + 4_000; }   // + Rs. 40 delivery fee
    public void refund() { markRefunded(); System.out.println("  refunded " + id); }
    public String trackingId() { return "TRK-" + id; }
}

class StoreOrder extends Order {
    private final long pricePaise;
    StoreOrder(String id, long pricePaise) { super(id); this.pricePaise = pricePaise; }
    public long amountDuePaise() { return pricePaise; }
}

// Amounts are in PAISE: 1_00_000 paise = Rs. 1,000.
public class Demo {
    static String rs(long paise) { return String.format("Rs. %,d.%02d", paise / 100, paise % 100); }

    public static void main(String[] args) {
        OnlineOrder o = new OnlineOrder("A1", 1_00_000);   // Rs. 1,000 + Rs. 40 delivery
        StoreOrder s = new StoreOrder("B2", 50_000);       // Rs. 500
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
