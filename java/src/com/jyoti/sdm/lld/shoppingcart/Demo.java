package com.jyoti.sdm.lld.shoppingcart;

import java.util.List;
import java.util.Map;

public class Demo {
    public static void main(String[] args) {
        Map<String, Product> catalog = Map.of(
            "TEE", new Product("TEE", "T-shirt", 49_900, "apparel"),
            "MUG", new Product("MUG", "Coffee mug", 29_900, "home"),
            "BOOK", new Product("BOOK", "DDIA", 1_99_900, "books"));
        Inventory inv = new Inventory();
        inv.add("TEE", 10); inv.add("MUG", 3); inv.add("BOOK", 1);
        PricingEngine engine = new PricingEngine(List.of(new PercentOffCategory("apparel", 20), new BuyXGetYFree("MUG", 2, 1), new FlatCouponAboveMin("WELCOME100", 10_000, 1_00_000), new ShippingFee()));
        CheckoutService shop = new CheckoutService(catalog, inv, engine);

        Cart asha = new Cart("asha");
        asha.add("TEE", 2); asha.add("MUG", 3);
        System.out.println("quote: " + shop.quote(asha));
        Order o = shop.checkout(asha, amt -> true);
        System.out.println("order " + o.id() + " paid " + String.format("Rs. %,d.%02d", (o.price().total()) / 100, Math.abs((o.price().total()) % 100)) + ", mugs left " + inv.available("MUG"));

        Cart ravi = new Cart("ravi");
        ravi.add("MUG", 1);
        try { shop.checkout(ravi, amt -> true); } catch (IllegalStateException e) { System.out.println("ravi: " + e.getMessage()); }

        Cart meera = new Cart("meera");
        meera.add("BOOK", 1);
        try { shop.checkout(meera, amt -> false); } catch (IllegalStateException e) { System.out.println("meera: " + e.getMessage()); }
        System.out.println("book still available after failed payment: " + inv.available("BOOK"));
        System.out.println("small cart quote: " + shop.quote(meera));
    }
}
