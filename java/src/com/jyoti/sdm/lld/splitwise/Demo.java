package com.jyoti.sdm.lld.splitwise;

import java.util.List;

public class Demo {
    public static void main(String[] args) {
        Splitwise sw = new Splitwise();
        sw.addUser("a", "Asha"); sw.addUser("r", "Ravi"); sw.addUser("m", "Meera"); sw.addUser("k", "Kiran");

        sw.addExpense("Goa villa", "a", 12_000_00, "EQUAL", List.of("a", "r", "m", "k"), List.of());
        sw.addExpense("Dinner", "r", 3_000_00, "EXACT", List.of("a", "r", "m"), List.of(1_000_00.0, 500_00.0, 1_500_00.0));
        sw.addExpense("Scuba", "m", 10_000_01, "PERCENT", List.of("r", "m", "k"), List.of(40.0, 30.0, 30.0));
        sw.addExpense("Cab", "k", 100, "EQUAL", List.of("a", "r", "m"), List.of());   // 100 paise / 3: leftover paise handled

        long sum = sw.balances().values().stream().mapToLong(Long::longValue).sum();
        System.out.println("net balances (paise): " + sw.balances() + "  sum=" + sum);
        if (sum != 0) throw new AssertionError("balances must sum to zero");
        sw.settleUp().forEach(t -> System.out.println("  " + t));
        try { sw.addExpense("bad", "a", 100, "PERCENT", List.of("a", "r"), List.of(50.0, 40.0)); }
        catch (IllegalArgumentException e) { System.out.println("rejected: " + e.getMessage()); }
    }
}
