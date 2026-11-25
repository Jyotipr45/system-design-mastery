package com.jyoti.sdm.lld.parkinglot.strategy;

import com.jyoti.sdm.lld.parkinglot.model.Ticket;
import java.time.Instant;

/** Strategy: how much does a stay cost? New rules = new class, no edits elsewhere. */
public interface PricingStrategy {
    long feePaise(Ticket ticket, Instant exitTime);
}
