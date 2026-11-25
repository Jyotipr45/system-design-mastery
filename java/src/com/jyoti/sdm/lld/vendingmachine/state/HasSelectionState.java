package com.jyoti.sdm.lld.vendingmachine.state;

import com.jyoti.sdm.lld.vendingmachine.Coin;
import com.jyoti.sdm.lld.vendingmachine.VendingMachine;

public class HasSelectionState implements State {
    @Override public void insertCoin(VendingMachine m, Coin c) {
        m.addInserted(c);
        int paid = m.insertedTotal(), price = m.selected().price();
        if (paid >= price) { m.display("Paid Rs " + paid); m.setState(new DispensingState()); m.dispense(); }
        else m.display("Paid Rs " + paid + ", Rs " + (price - paid) + " more");
    }
    @Override public void cancel(VendingMachine m) {
        m.display("Cancelled, refunding " + m.refundInserted());
        m.reset();
    }
    @Override public String name() { return "HAS_SELECTION"; }
}
