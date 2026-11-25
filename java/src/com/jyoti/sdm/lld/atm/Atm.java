package com.jyoti.sdm.lld.atm;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/* ===================== Bank side (behind an interface) ===================== */
interface BankService {
    boolean verifyPin(String card, String pin);
    long balance(String card);
    boolean debit(String card, long amount);
}
class InMemoryBank implements BankService {
    private final Map<String, String> pins = new HashMap<>();
    private final Map<String, Long> balances = new HashMap<>();
    void open(String card, String pin, long bal) { pins.put(card, pin); balances.put(card, bal); }
    public boolean verifyPin(String c, String p) { return p.equals(pins.get(c)); }
    public long balance(String c) { return balances.get(c); }
    public synchronized boolean debit(String c, long a) { if (balances.get(c) < a) return false; balances.merge(c, -a, Long::sum); return true; }
}

/* ===================== Cash dispensing: Chain of Responsibility ===================== */
abstract class NoteDispenser {
    protected final int denomination; protected int count; private NoteDispenser next;
    NoteDispenser(int denomination, int count) { this.denomination = denomination; this.count = count; }
    NoteDispenser then(NoteDispenser n) { next = n; return n; }

    /** Plan without touching counts, so we can reject amounts we cannot dispense exactly. */
    boolean plan(int amount, Map<Integer, Integer> out) {
        int use = Math.min(amount / denomination, count);
        if (use > 0) out.put(denomination, use);
        int rest = amount - use * denomination;
        if (rest == 0) return true;
        return next != null && next.plan(rest, out);
    }
    void commit(Map<Integer, Integer> plan) {
        count -= plan.getOrDefault(denomination, 0);
        if (next != null) next.commit(plan);
    }
    int total() { return denomination * count + (next == null ? 0 : next.total()); }
}
class Note2000 extends NoteDispenser { Note2000(int c) { super(2000, c); } }
class Note500 extends NoteDispenser { Note500(int c) { super(500, c); } }
class Note200 extends NoteDispenser { Note200(int c) { super(200, c); } }
class Note100 extends NoteDispenser { Note100(int c) { super(100, c); } }

/* ===================== ATM session: State pattern ===================== */
enum AtmState { IDLE, CARD_INSERTED, AUTHENTICATED, LOCKED }

public class Atm {
    private final BankService bank;
    private final NoteDispenser cash;
    private AtmState state = AtmState.IDLE;
    private String card;
    private int pinAttempts;

    Atm(BankService bank, NoteDispenser cash) { this.bank = bank; this.cash = cash; }

    public synchronized void insertCard(String c) {
        require(AtmState.IDLE, "insert card");
        card = c; pinAttempts = 0; state = AtmState.CARD_INSERTED;
    }
    public synchronized boolean enterPin(String pin) {
        require(AtmState.CARD_INSERTED, "enter PIN");
        if (bank.verifyPin(card, pin)) { state = AtmState.AUTHENTICATED; return true; }
        if (++pinAttempts >= 3) { state = AtmState.LOCKED; System.out.println("  card retained after 3 wrong PINs"); }
        return false;
    }
    public synchronized long balance() { require(AtmState.AUTHENTICATED, "check balance"); return bank.balance(card); }

    public synchronized Map<Integer, Integer> withdraw(int amount) {
        require(AtmState.AUTHENTICATED, "withdraw");
        if (amount <= 0 || amount % 100 != 0) throw new IllegalArgumentException("amount must be a positive multiple of 100");
        if (amount > cash.total()) throw new IllegalStateException("ATM has insufficient cash");
        Map<Integer, Integer> plan = new LinkedHashMap<>();
        if (!cash.plan(amount, plan)) throw new IllegalStateException("cannot dispense " + amount + " with available notes");
        if (!bank.debit(card, amount)) throw new IllegalStateException("insufficient balance");
        cash.commit(plan);                // only after the bank debit succeeded
        return plan;
    }
    public synchronized void eject() { card = null; state = AtmState.IDLE; }
    public AtmState state() { return state; }
    private void require(AtmState s, String action) { if (state != s) throw new IllegalStateException("cannot " + action + " in state " + state); }
}
