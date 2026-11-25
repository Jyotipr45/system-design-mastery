package com.jyoti.sdm.lld.vendingmachine.state;

import com.jyoti.sdm.lld.vendingmachine.VendingMachine;

public class IdleState implements State {
    @Override public void selectProduct(VendingMachine m, String code) {
        if (!m.inventory().inStock(code)) { m.display(code + " is sold out"); return; }
        m.setSelected(m.inventory().get(code));
        m.display("Selected " + m.selected().name() + ", insert Rs " + m.selected().price());
        m.setState(new HasSelectionState());
    }
    @Override public String name() { return "IDLE"; }
}
