package com.jyoti.sdm.patterns.facade;

/* A complex subsystem with many classes and an order of calls that must be right. */
class InventoryService { boolean reserve(String sku, int q) { System.out.println("  inventory: reserved " + q + " x " + sku); return true; } void release(String sku, int q) { System.out.println("  inventory: released " + sku); } }
class PaymentService { String charge(String user, long amt) { System.out.println("  payment: charged " + String.format("Rs. %,d.%02d", amt / 100, amt % 100) + " to " + user); return "PAY-1"; } }   // amt in paise
class ShippingService { String schedule(String user, String sku) { System.out.println("  shipping: scheduled " + sku); return "SHIP-1"; } }
class NotificationService { void email(String user, String msg) { System.out.println("  email to " + user + ": " + msg); } }
class LoyaltyService { void addPoints(String user, long amt) { System.out.println("  loyalty: +" + amt / 100 + " points (1 point per rupee)"); } }

/** Facade: one simple method for the common use case. The subsystem stays available for advanced use. */
class OrderFacade {
    private final InventoryService inventory = new InventoryService();
    private final PaymentService payment = new PaymentService();
    private final ShippingService shipping = new ShippingService();
    private final NotificationService notifications = new NotificationService();
    private final LoyaltyService loyalty = new LoyaltyService();

    String placeOrder(String user, String sku, int qty, long amount) {
        if (!inventory.reserve(sku, qty)) throw new IllegalStateException("out of stock");
        try {
            String pay = payment.charge(user, amount);
            String ship = shipping.schedule(user, sku);
            loyalty.addPoints(user, amount);
            notifications.email(user, "Order confirmed, shipment " + ship);
            return pay + "/" + ship;
        } catch (RuntimeException e) {
            inventory.release(sku, qty);           // the facade also owns the compensation logic
            throw e;
        }
    }
}

public class Demo {
    public static void main(String[] args) {
        String ref = new OrderFacade().placeOrder("asha", "BOOK-42", 1, 49_900);   // 49_900 paise = Rs. 499.00
        System.out.println("client made ONE call, got " + ref);
    }
}
