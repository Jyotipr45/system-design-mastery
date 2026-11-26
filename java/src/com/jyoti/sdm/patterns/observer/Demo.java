package com.jyoti.sdm.patterns.observer;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/* ---------- Classic GoF observer ---------- */
interface StockObserver { void onPriceChange(String symbol, double price); }

class StockTicker {                                        // Subject
    private final List<StockObserver> observers = new CopyOnWriteArrayList<>();
    private final Map<String, Double> prices = new ConcurrentHashMap<>();
    void subscribe(StockObserver o) { observers.add(o); }
    void unsubscribe(StockObserver o) { observers.remove(o); }   // forgetting this = memory leak
    void update(String symbol, double price) {
        prices.put(symbol, price);
        for (StockObserver o : observers) {
            try { o.onPriceChange(symbol, price); }
            catch (RuntimeException e) { System.out.println("  observer failed, others still notified: " + e.getMessage()); }
        }
    }
}
class MobileApp implements StockObserver { public void onPriceChange(String s, double p) { System.out.println("  app push: " + s + " is now " + p); } }
class PriceAlert implements StockObserver {
    private final String sym; private final double limit;
    PriceAlert(String sym, double limit) { this.sym = sym; this.limit = limit; }
    public void onPriceChange(String s, double p) { if (s.equals(sym) && p < limit) System.out.println("  ALERT: " + s + " dropped below " + limit); }
}
class BrokenObserver implements StockObserver { public void onPriceChange(String s, double p) { throw new RuntimeException("bug in observer"); } }

/* ---------- Typed event bus (how modern apps use observer) ---------- */
interface Event {}
record OrderPlaced(String orderId, long amount) implements Event {}
record OrderCancelled(String orderId) implements Event {}

class EventBus {
    private final Map<Class<?>, List<Consumer<Object>>> handlers = new ConcurrentHashMap<>();
    <E extends Event> void on(Class<E> type, Consumer<E> handler) {
        handlers.computeIfAbsent(type, k -> new CopyOnWriteArrayList<>()).add(e -> handler.accept(type.cast(e)));
    }
    void publish(Event e) { handlers.getOrDefault(e.getClass(), List.of()).forEach(h -> h.accept(e)); }
}

public class Demo {
    public static void main(String[] args) {
        StockTicker ticker = new StockTicker();
        MobileApp app = new MobileApp();
        ticker.subscribe(app);
        ticker.subscribe(new PriceAlert("INFY", 1500));
        ticker.subscribe(new BrokenObserver());
        ticker.update("INFY", 1550);
        ticker.update("INFY", 1480);
        ticker.unsubscribe(app);
        System.out.println("after unsubscribe:");
        ticker.update("INFY", 1470);

        EventBus bus = new EventBus();
        bus.on(OrderPlaced.class, e -> System.out.println("  email: order " + e.orderId() + " confirmed"));
        bus.on(OrderPlaced.class, e -> System.out.println("  analytics: revenue +" + String.format("Rs. %,d.%02d", e.amount() / 100, e.amount() % 100)));   // amount is in paise
        bus.on(OrderCancelled.class, e -> System.out.println("  refund started for " + e.orderId()));
        bus.publish(new OrderPlaced("O-1", 49_900));   // Rs. 499.00 in paise
        bus.publish(new OrderCancelled("O-1"));
    }
}
