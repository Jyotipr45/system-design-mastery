package com.jyoti.sdm.lld.vendingmachine;

import com.jyoti.sdm.lld.vendingmachine.state.IdleState;
import com.jyoti.sdm.lld.vendingmachine.state.State;
import java.util.ArrayList;
import java.util.List;

/** Context for the State pattern. Public methods are synchronized: one customer at a time per machine. */
public class VendingMachine {
    private final Inventory inventory = new Inventory();
    private final CoinBank bank = new CoinBank();
    private final List<Coin> inserted = new ArrayList<>();
    private final List<String> screen = new ArrayList<>();
    private State state = new IdleState();
    private Product selected;

    // ------- user operations (delegated to the current state) -------
    public synchronized void selectProduct(String code) { state.selectProduct(this, code); }
    public synchronized void insertCoin(Coin c) { state.insertCoin(this, c); }
    public synchronized void cancel() { state.cancel(this); }
    public synchronized void dispense() { state.dispense(this); }

    // ------- admin operations (ISP: in a bigger design, a separate AdminPanel interface) -------
    public synchronized void restock(Product p, int qty) { inventory.add(p, qty); }
    public synchronized void loadCoins(Coin c, int n) { bank.add(c, n); }

    // ------- used by states -------
    public void setState(State s) { state = s; }
    public String stateName() { return state.name(); }
    public Inventory inventory() { return inventory; }
    public CoinBank bank() { return bank; }
    public Product selected() { return selected; }
    public void setSelected(Product p) { selected = p; }
    public void addInserted(Coin c) { inserted.add(c); }
    public List<Coin> insertedCoins() { return List.copyOf(inserted); }
    public int insertedTotal() { return inserted.stream().mapToInt(c -> c.value).sum(); }
    public List<Coin> refundInserted() { List<Coin> r = List.copyOf(inserted); inserted.clear(); return r; }
    public List<Coin> refundFromBank() { List<Coin> r = bank.makeChange(insertedTotal()); inserted.clear(); return r; }
    public void reset() { inserted.clear(); selected = null; state = new IdleState(); }
    public void display(String msg) { screen.add(msg); System.out.println("  [screen] " + msg); }
}
