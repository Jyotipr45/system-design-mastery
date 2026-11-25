package com.jyoti.sdm.patterns.strategy;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Strategy interface: one algorithm family, many interchangeable implementations. */
interface PricingStrategy {
    long fee(Duration parked);
}

class HourlyPricing implements PricingStrategy {
    private final long perHour;
    HourlyPricing(long perHour) { this.perHour = perHour; }
    public long fee(Duration d) { return Math.max(1, (d.toMinutes() + 59) / 60) * perHour; }
}
class FlatPricing implements PricingStrategy {
    private final long flat;
    FlatPricing(long flat) { this.flat = flat; }
    public long fee(Duration d) { return flat; }
}
class TieredPricing implements PricingStrategy {           // first 2 hours cheap, then expensive
    public long fee(Duration d) {
        long h = Math.max(1, (d.toMinutes() + 59) / 60);
        return Math.min(h, 2) * 20 + Math.max(0, h - 2) * 50;
    }
}

/** Context: holds a strategy and delegates. Can switch at runtime. */
class ParkingFeeCalculator {
    private PricingStrategy strategy;
    ParkingFeeCalculator(PricingStrategy s) { this.strategy = s; }
    void setStrategy(PricingStrategy s) { this.strategy = s; }
    long calculate(LocalDateTime in, LocalDateTime out) { return strategy.fee(Duration.between(in, out)); }
}

/** Choosing a strategy: a simple map lookup replaces if/else chains. */
class PricingSelector {
    private final Map<Boolean, PricingStrategy> byWeekend = Map.of(true, new FlatPricing(150), false, new TieredPricing());
    PricingStrategy forDay(DayOfWeek d) { return byWeekend.get(d == DayOfWeek.SATURDAY || d == DayOfWeek.SUNDAY); }
}

public class Demo {
    public static void main(String[] args) {
        LocalDateTime in = LocalDateTime.of(2026, 11, 27, 10, 0), out = in.plusHours(4).plusMinutes(10);
        ParkingFeeCalculator calc = new ParkingFeeCalculator(new HourlyPricing(40));
        System.out.println("hourly : " + calc.calculate(in, out));
        calc.setStrategy(new FlatPricing(150));
        System.out.println("flat   : " + calc.calculate(in, out));
        calc.setStrategy(new TieredPricing());
        System.out.println("tiered : " + calc.calculate(in, out));

        // Strategies are often just lambdas when the interface has one method:
        PricingStrategy freeFirst30 = d -> d.toMinutes() <= 30 ? 0 : 60;
        calc.setStrategy(freeFirst30);
        System.out.println("lambda : " + calc.calculate(in, in.plusMinutes(20)));

        PricingSelector sel = new PricingSelector();
        for (DayOfWeek d : List.of(DayOfWeek.FRIDAY, DayOfWeek.SUNDAY))
            System.out.println(d + " uses " + sel.forDay(d).getClass().getSimpleName());
    }
}
