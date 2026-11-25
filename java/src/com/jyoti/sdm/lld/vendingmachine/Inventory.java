package com.jyoti.sdm.lld.vendingmachine;

import java.util.HashMap;
import java.util.Map;

public class Inventory {
    private final Map<String, Product> products = new HashMap<>();
    private final Map<String, Integer> stock = new HashMap<>();

    public void add(Product p, int qty) { products.put(p.code(), p); stock.merge(p.code(), qty, Integer::sum); }
    public Product get(String code) {
        Product p = products.get(code);
        if (p == null) throw new IllegalArgumentException("unknown product " + code);
        return p;
    }
    public boolean inStock(String code) { return stock.getOrDefault(code, 0) > 0; }
    public void take(String code) {
        if (!inStock(code)) throw new IllegalStateException(code + " sold out");
        stock.merge(code, -1, Integer::sum);
    }
    public int count(String code) { return stock.getOrDefault(code, 0); }
}
