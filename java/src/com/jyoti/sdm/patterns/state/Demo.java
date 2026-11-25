package com.jyoti.sdm.patterns.state;

/** Order lifecycle. Each state decides which actions are legal and what the next state is. */
interface OrderState {
    default OrderState pay(Order o) { throw illegal("pay"); }
    default OrderState ship(Order o) { throw illegal("ship"); }
    default OrderState deliver(Order o) { throw illegal("deliver"); }
    default OrderState cancel(Order o) { throw illegal("cancel"); }
    String name();
    private IllegalStateException illegal(String action) { return new IllegalStateException("cannot " + action + " when " + name()); }
}

class Created implements OrderState {
    public String name() { return "CREATED"; }
    public OrderState pay(Order o) { o.log("payment captured"); return new Paid(); }
    public OrderState cancel(Order o) { o.log("cancelled before payment"); return new Cancelled(); }
}
class Paid implements OrderState {
    public String name() { return "PAID"; }
    public OrderState ship(Order o) { o.log("handed to courier"); return new Shipped(); }
    public OrderState cancel(Order o) { o.log("refund issued"); return new Cancelled(); }
}
class Shipped implements OrderState {
    public String name() { return "SHIPPED"; }
    public OrderState deliver(Order o) { o.log("delivered"); return new Delivered(); }
}
class Delivered implements OrderState { public String name() { return "DELIVERED"; } }
class Cancelled implements OrderState { public String name() { return "CANCELLED"; } }

/** Context: delegates to the current state object, no switch statements anywhere. */
class Order {
    private final String id;
    private OrderState state = new Created();
    Order(String id) { this.id = id; }
    void pay() { state = state.pay(this); }
    void ship() { state = state.ship(this); }
    void deliver() { state = state.deliver(this); }
    void cancel() { state = state.cancel(this); }
    String state() { return state.name(); }
    void log(String m) { System.out.println("  " + id + ": " + m); }
}

public class Demo {
    public static void main(String[] args) {
        Order o = new Order("ORD-1");
        o.pay(); o.ship();
        System.out.println("state = " + o.state());
        try { o.cancel(); } catch (IllegalStateException e) { System.out.println("  rejected: " + e.getMessage()); }
        o.deliver();
        System.out.println("state = " + o.state());

        Order o2 = new Order("ORD-2");
        o2.pay(); o2.cancel();
        System.out.println("ORD-2 state = " + o2.state());
        try { o2.ship(); } catch (IllegalStateException e) { System.out.println("  rejected: " + e.getMessage()); }
    }
}
