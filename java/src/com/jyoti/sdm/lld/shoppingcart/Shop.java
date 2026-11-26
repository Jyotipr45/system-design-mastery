package com.jyoti.sdm.lld.shoppingcart;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

record Product(String sku, String name, long pricePaise, String category) {}

/** Inventory with reservations: stock is RESERVED at checkout and COMMITTED after payment, or released. */
class Inventory {
    private final Map<String, Integer> onHand = new ConcurrentHashMap<>();
    private final Map<String, Integer> reserved = new ConcurrentHashMap<>();
    void add(String sku, int qty) { onHand.merge(sku, qty, Integer::sum); }
    synchronized int available(String sku) { return onHand.getOrDefault(sku, 0) - reserved.getOrDefault(sku, 0); }

    /** All-or-nothing reservation for a whole cart. */
    synchronized void reserve(Map<String, Integer> lines) {
        for (var e : lines.entrySet())
            if (available(e.getKey()) < e.getValue()) throw new IllegalStateException("only " + available(e.getKey()) + " left of " + e.getKey());
        lines.forEach((sku, q) -> reserved.merge(sku, q, Integer::sum));
    }
    synchronized void commit(Map<String, Integer> lines) {
        lines.forEach((sku, q) -> { reserved.merge(sku, -q, Integer::sum); onHand.merge(sku, -q, Integer::sum); });
    }
    synchronized void release(Map<String, Integer> lines) { lines.forEach((sku, q) -> reserved.merge(sku, -q, Integer::sum)); }
}

class Cart {
    final String userId;
    private final Map<String, Integer> lines = new LinkedHashMap<>();
    Cart(String userId) { this.userId = userId; }
    void add(String sku, int qty) { if (qty <= 0) throw new IllegalArgumentException("qty must be positive"); lines.merge(sku, qty, Integer::sum); }
    void setQty(String sku, int qty) { if (qty <= 0) lines.remove(sku); else lines.put(sku, qty); }
    Map<String, Integer> lines() { return Map.copyOf(lines); }
    void clear() { lines.clear(); }
}

/* ===================== Pricing: a pipeline of rules (Strategy + Decorator/Chain) ===================== */
record PriceLine(String label, long amount) {}
record PriceBreakdown(long subtotal, List<PriceLine> adjustments, long total) {
    @Override public String toString() {
        StringBuilder sb = new StringBuilder("subtotal " + String.format("Rs. %,d.%02d", (subtotal) / 100, Math.abs((subtotal) % 100)));
        adjustments.forEach(a -> sb.append(", ").append(a.label()).append(" ").append(String.format("Rs. %,d.%02d", (a.amount()) / 100, Math.abs((a.amount()) % 100))));
        return sb.append(" => total ").append(String.format("Rs. %,d.%02d", (total) / 100, Math.abs((total) % 100))).toString();
    }
}

/** A rule looks at the cart and the running total and may add an adjustment (negative = discount). */
interface PricingRule { PriceLine apply(Map<Product, Integer> items, long runningTotal); }

class PercentOffCategory implements PricingRule {
    private final String category; private final int pct;
    PercentOffCategory(String c, int p) { category = c; pct = p; }
    public PriceLine apply(Map<Product, Integer> items, long running) {
        long base = items.entrySet().stream().filter(e -> e.getKey().category().equals(category)).mapToLong(e -> e.getKey().pricePaise() * e.getValue()).sum();
        return base == 0 ? null : new PriceLine(pct + "% off " + category, -base * pct / 100);
    }
}
class BuyXGetYFree implements PricingRule {
    private final String sku; private final int x, y;
    BuyXGetYFree(String sku, int x, int y) { this.sku = sku; this.x = x; this.y = y; }
    public PriceLine apply(Map<Product, Integer> items, long running) {
        for (var e : items.entrySet()) if (e.getKey().sku().equals(sku)) {
            int free = (e.getValue() / (x + y)) * y;
            if (free > 0) return new PriceLine("buy " + x + " get " + y + " " + sku, -free * e.getKey().pricePaise());
        }
        return null;
    }
}
class FlatCouponAboveMin implements PricingRule {
    private final String code; private final long off, min;
    FlatCouponAboveMin(String code, long off, long min) { this.code = code; this.off = off; this.min = min; }
    public PriceLine apply(Map<Product, Integer> items, long running) { return running >= min ? new PriceLine("coupon " + code, -Math.min(off, running)) : null; }
}
class ShippingFee implements PricingRule {
    public PriceLine apply(Map<Product, Integer> items, long running) { return running >= 50_000 ? new PriceLine("free shipping", 0) : new PriceLine("shipping", 4_000); }
}

class PricingEngine {
    private final List<PricingRule> rules;                   // ORDER MATTERS: item discounts, then coupons, then shipping
    PricingEngine(List<PricingRule> rules) { this.rules = rules; }
    PriceBreakdown price(Map<Product, Integer> items) {
        long subtotal = items.entrySet().stream().mapToLong(e -> e.getKey().pricePaise() * e.getValue()).sum(), running = subtotal;
        List<PriceLine> adj = new ArrayList<>();
        for (PricingRule r : rules) { PriceLine l = r.apply(items, running); if (l != null) { adj.add(l); running += l.amount(); } }
        return new PriceBreakdown(subtotal, adj, Math.max(0, running));
    }
}

record Order(String id, String userId, Map<String, Integer> lines, PriceBreakdown price) {}

class CheckoutService {
    private final Map<String, Product> catalog; private final Inventory inventory; private final PricingEngine pricing;
    private final Map<String, Order> orders = new HashMap<>();
    private int seq;
    CheckoutService(Map<String, Product> c, Inventory i, PricingEngine p) { catalog = c; inventory = i; pricing = p; }

    PriceBreakdown quote(Cart cart) {
        Map<Product, Integer> items = new LinkedHashMap<>();
        cart.lines().forEach((sku, q) -> items.put(catalog.get(sku), q));
        return pricing.price(items);
    }

    /** reserve stock -> charge -> commit stock; on payment failure release the reservation. */
    synchronized Order checkout(Cart cart, java.util.function.LongPredicate charge) {
        Map<String, Integer> lines = cart.lines();
        if (lines.isEmpty()) throw new IllegalStateException("cart is empty");
        PriceBreakdown price = quote(cart);
        inventory.reserve(lines);
        if (!charge.test(price.total())) { inventory.release(lines); throw new IllegalStateException("payment failed, stock released"); }
        inventory.commit(lines);
        Order o = new Order("ORD-" + (++seq), cart.userId, lines, price);
        orders.put(o.id(), o);
        cart.clear();
        return o;
    }
}
