package com.jyoti.sdm.lld.parkinglot.strategy;

import com.jyoti.sdm.lld.parkinglot.model.SpotType;
import com.jyoti.sdm.lld.parkinglot.model.Ticket;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;

/** Per started hour, rate depends on spot size. First 15 minutes free (grace period). */
public class HourlyPricing implements PricingStrategy {
    private final Map<SpotType, Long> ratePerHourPaise = new EnumMap<>(SpotType.class);

    public HourlyPricing() {
        ratePerHourPaise.put(SpotType.SMALL, 1_000L);
        ratePerHourPaise.put(SpotType.EV, 3_000L);
        ratePerHourPaise.put(SpotType.MEDIUM, 2_000L);
        ratePerHourPaise.put(SpotType.LARGE, 5_000L);
    }

    @Override
    public long feePaise(Ticket t, Instant exit) {
        long minutes = Duration.between(t.entryTime(), exit).toMinutes();
        if (minutes <= 15) return 0;
        long hours = (minutes + 59) / 60;
        return hours * ratePerHourPaise.get(t.spot().type());
    }
}
