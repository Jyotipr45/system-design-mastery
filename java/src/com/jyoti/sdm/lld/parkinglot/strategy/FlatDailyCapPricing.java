package com.jyoti.sdm.lld.parkinglot.strategy;

import com.jyoti.sdm.lld.parkinglot.model.Ticket;
import java.time.Duration;
import java.time.Instant;

/** Decorator-style strategy: wraps any strategy and caps the fee per 24h block. */
public class FlatDailyCapPricing implements PricingStrategy {
    private final PricingStrategy inner;
    private final long dailyCapPaise;
    public FlatDailyCapPricing(PricingStrategy inner, long dailyCapPaise) { this.inner = inner; this.dailyCapPaise = dailyCapPaise; }

    @Override
    public long feePaise(Ticket t, Instant exit) {
        long days = Math.max(1, (Duration.between(t.entryTime(), exit).toHours() + 23) / 24);
        return Math.min(inner.feePaise(t, exit), days * dailyCapPaise);
    }
}
