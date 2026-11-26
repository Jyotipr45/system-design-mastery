package com.jyoti.sdm.oop.immutability;

import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Objects;

/** Classic immutable class, the 5 rules: final class, private final fields, no setters,
 *  defensive copies in and out, and "withers" that return new objects. */
final class Money {
    private final long minorUnits;
    private final Currency currency;

    Money(long minorUnits, Currency currency) {
        this.minorUnits = minorUnits;
        this.currency = Objects.requireNonNull(currency);
    }
    Money plus(Money other) {
        if (!currency.equals(other.currency)) throw new IllegalArgumentException("currency mismatch");
        return new Money(minorUnits + other.minorUnits, currency);     // new object, this one untouched
    }
    long minorUnits() { return minorUnits; }
    @Override public boolean equals(Object o) { return o instanceof Money m && m.minorUnits == minorUnits && m.currency.equals(currency); }
    @Override public int hashCode() { return Objects.hash(minorUnits, currency); }
    @Override public String toString() {          // format from the long, never via double
        return String.format("%s %,d.%02d", currency.getCurrencyCode(), minorUnits / 100, Math.abs(minorUnits % 100));
    }
}

/** Java 16+ record: immutable value object in one line. Add validation in the compact constructor. */
record Address(String city, String pincode) {
    Address {
        if (!pincode.matches("\\d{6}")) throw new IllegalArgumentException("pincode must be 6 digits");
    }
}

/** Defensive copy: a record holding a list is only shallowly immutable unless you copy it. */
record Team(String name, List<String> members) {
    Team { members = List.copyOf(members); }    // copy IN (and List.copyOf is itself unmodifiable)
}

public class Demo {
    public static void main(String[] args) {
        Currency inr = Currency.getInstance("INR");
        Money a = new Money(10_000, inr);            // 10_000 paise = INR 100.00 (underscore = digit separator)
        Money b = a.plus(new Money(2_550, inr));     // + INR 25.50 = INR 125.50, in a NEW object
        System.out.println("a = " + a + " (unchanged), b = " + b);
        System.out.println("value equality: " + new Money(5, inr).equals(new Money(5, inr)));

        System.out.println(new Address("Bengaluru", "560100"));
        try { new Address("X", "12"); } catch (IllegalArgumentException e) { System.out.println("rejected: " + e.getMessage()); }

        List<String> source = new ArrayList<>(List.of("asha", "ravi"));
        Team t = new Team("core", source);
        source.add("intruder");                   // does NOT leak into the team
        System.out.println(t + " (caller's later change did not leak in)");
        try { t.members().add("x"); } catch (UnsupportedOperationException e) { System.out.println("members list is read-only"); }
    }
}
