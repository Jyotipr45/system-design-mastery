package com.jyoti.sdm.lld.vendingmachine.state;

import com.jyoti.sdm.lld.vendingmachine.Coin;
import com.jyoti.sdm.lld.vendingmachine.VendingMachine;

/** State pattern: every user action is a method; each state decides what it means. */
public interface State {
    default void selectProduct(VendingMachine m, String code) { throw new IllegalStateException("cannot select in " + name()); }
    default void insertCoin(VendingMachine m, Coin c) { throw new IllegalStateException("cannot insert coin in " + name()); }
    default void dispense(VendingMachine m) { throw new IllegalStateException("cannot dispense in " + name()); }
    default void cancel(VendingMachine m) { throw new IllegalStateException("nothing to cancel in " + name()); }
    String name();
}
