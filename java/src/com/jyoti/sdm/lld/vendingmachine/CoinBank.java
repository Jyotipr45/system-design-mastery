package com.jyoti.sdm.lld.vendingmachine;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Holds the machine's coins and computes change greedily (largest coin first), all-or-nothing. */
public class CoinBank {
    private final Map<Coin, Integer> coins = new EnumMap<>(Coin.class);

    public void add(Coin c, int n) { coins.merge(c, n, Integer::sum); }
    public void addAll(List<Coin> cs) { cs.forEach(c -> add(c, 1)); }

    /** Returns the change or throws WITHOUT removing anything if exact change is impossible. */
    public List<Coin> makeChange(int amount) {
        List<Coin> out = new ArrayList<>();
        Map<Coin, Integer> tmp = new EnumMap<>(coins);
        Coin[] desc = Coin.values();
        for (int i = desc.length - 1; i >= 0 && amount > 0; i--) {
            Coin c = desc[i];
            while (amount >= c.value && tmp.getOrDefault(c, 0) > 0) { amount -= c.value; tmp.merge(c, -1, Integer::sum); out.add(c); }
        }
        if (amount != 0) throw new IllegalStateException("cannot make exact change");
        coins.clear(); coins.putAll(tmp);                       // commit only on success
        return out;
    }
}
