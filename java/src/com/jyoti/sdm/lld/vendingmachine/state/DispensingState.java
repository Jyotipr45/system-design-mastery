package com.jyoti.sdm.lld.vendingmachine.state;

import com.jyoti.sdm.lld.vendingmachine.Coin;
import com.jyoti.sdm.lld.vendingmachine.VendingMachine;
import java.util.List;

public class DispensingState implements State {
    @Override public void dispense(VendingMachine m) {
        int change = m.insertedTotal() - m.selected().price();
        m.bank().addAll(m.insertedCoins());                // coins go into the bank first so they can be used as change
        List<Coin> changeCoins;
        try {
            changeCoins = m.bank().makeChange(change);
        } catch (IllegalStateException e) {
            m.display("No exact change available, refunding " + m.refundFromBank());
            m.reset();
            return;
        }
        m.inventory().take(m.selected().code());
        m.display("Dispensed " + m.selected().name() + (change > 0 ? ", change " + changeCoins : ""));
        m.reset();
    }
    @Override public String name() { return "DISPENSING"; }
}
