package com.jyoti.sdm.oop.ocp;

import java.util.List;

/* BAD: every new customer type means EDITING this method (and retesting everything). */
class DiscountCalculatorBad {
    long discount(String customerType, long amount) {
        if (customerType.equals("REGULAR")) return 0;
        else if (customerType.equals("PREMIUM")) return amount * 10 / 100;
        else if (customerType.equals("EMPLOYEE")) return amount * 30 / 100;
        // else if ("STUDENT") ... the class is never "closed"
        return 0;
    }
}

/* GOOD: open for extension (add a class), closed for modification (no edits). */
interface DiscountPolicy {
    boolean appliesTo(String customerType);
    long discount(long amount);
}
class RegularDiscount implements DiscountPolicy {
    public boolean appliesTo(String t) { return t.equals("REGULAR"); }
    public long discount(long a) { return 0; }
}
class PremiumDiscount implements DiscountPolicy {
    public boolean appliesTo(String t) { return t.equals("PREMIUM"); }
    public long discount(long a) { return a * 10 / 100; }
}
class EmployeeDiscount implements DiscountPolicy {
    public boolean appliesTo(String t) { return t.equals("EMPLOYEE"); }
    public long discount(long a) { return a * 30 / 100; }
}
// NEW requirement: students. We only ADD this class. Nothing existing changes.
class StudentDiscount implements DiscountPolicy {
    public boolean appliesTo(String t) { return t.equals("STUDENT"); }
    public long discount(long a) { return Math.min(a * 20 / 100, 50_000); } // 20%, capped at Rs. 500 (50_000 paise)
}

class DiscountCalculator {
    private final List<DiscountPolicy> policies;
    DiscountCalculator(List<DiscountPolicy> policies) { this.policies = policies; }
    long discount(String type, long amount) {
        return policies.stream().filter(p -> p.appliesTo(type)).findFirst()
            .map(p -> p.discount(amount)).orElse(0L);
    }
}

// All amounts in this file are in PAISE (Rs. 1 = 100 paise). 1_00_000 paise = Rs. 1,000.
public class Demo {
    static String rs(long paise) { return String.format("Rs. %,d.%02d", paise / 100, paise % 100); }

    public static void main(String[] args) {
        long amount = 1_00_000; // Rs. 1,000.00 in paise (the underscores are only digit separators)
        System.out.println("BAD  PREMIUM discount on " + rs(amount) + " = " + rs(new DiscountCalculatorBad().discount("PREMIUM", amount)));
        DiscountCalculator calc = new DiscountCalculator(List.of(
            new RegularDiscount(), new PremiumDiscount(), new EmployeeDiscount(), new StudentDiscount()));
        for (String t : List.of("REGULAR", "PREMIUM", "EMPLOYEE", "STUDENT"))
            System.out.println("GOOD " + t + " discount on " + rs(amount) + " = " + rs(calc.discount(t, amount)));
    }
}
