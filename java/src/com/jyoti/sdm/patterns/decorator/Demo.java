package com.jyoti.sdm.patterns.decorator;

import java.util.HashMap;
import java.util.Map;

/* ------------- Example 1: coffee pricing (the classic) ------------- */
interface Beverage { String description(); long cost(); }
class Espresso implements Beverage { public String description() { return "Espresso"; } public long cost() { return 120; } }
class Tea implements Beverage { public String description() { return "Tea"; } public long cost() { return 60; } }

/** Base decorator: IS-A Beverage and HAS-A Beverage. */
abstract class AddOn implements Beverage {
    protected final Beverage inner;
    AddOn(Beverage inner) { this.inner = inner; }
}
class Milk extends AddOn { Milk(Beverage b) { super(b); } public String description() { return inner.description() + " + milk"; } public long cost() { return inner.cost() + 30; } }
class Caramel extends AddOn { Caramel(Beverage b) { super(b); } public String description() { return inner.description() + " + caramel"; } public long cost() { return inner.cost() + 45; } }
class ExtraShot extends AddOn { ExtraShot(Beverage b) { super(b); } public String description() { return inner.description() + " + shot"; } public long cost() { return inner.cost() + 50; } }

/* ------------- Example 2: cross-cutting concerns around a service (real world use) ------------- */
interface PriceService { long priceOf(String sku); }
class DbPriceService implements PriceService {
    int dbCalls = 0;
    public long priceOf(String sku) { dbCalls++; return sku.length() * 1000L; }   // pretend this is a slow DB call
}
class CachingPriceService implements PriceService {
    private final PriceService inner; private final Map<String, Long> cache = new HashMap<>();
    CachingPriceService(PriceService inner) { this.inner = inner; }
    public long priceOf(String sku) { return cache.computeIfAbsent(sku, inner::priceOf); }
}
class LoggingPriceService implements PriceService {
    private final PriceService inner;
    LoggingPriceService(PriceService inner) { this.inner = inner; }
    public long priceOf(String sku) {
        long t = System.nanoTime();
        long p = inner.priceOf(sku);
        System.out.println("  priceOf(" + sku + ") = Rs. " + p + " in " + (System.nanoTime() - t) / 1000 + " us");
        return p;
    }
}

public class Demo {
    public static void main(String[] args) {
        Beverage order = new Caramel(new Milk(new ExtraShot(new Espresso())));   // wrap in any order, any number
        System.out.println(order.description() + " = Rs. " + order.cost());   // whole rupees
        Beverage chai = new Milk(new Milk(new Tea()));                         // double milk, no new class needed
        System.out.println(chai.description() + " = Rs. " + chai.cost());

        DbPriceService db = new DbPriceService();
        PriceService svc = new LoggingPriceService(new CachingPriceService(db));  // stack behaviours
        svc.priceOf("BOOK"); svc.priceOf("BOOK"); svc.priceOf("LAPTOP");
        System.out.println("DB calls made: " + db.dbCalls + " (cache decorator saved one)");
    }
}
