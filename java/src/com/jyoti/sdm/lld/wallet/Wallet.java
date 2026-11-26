package com.jyoti.sdm.lld.wallet;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;

class Account {
    final String id, owner;
    long balancePaise;                                      // derived from the ledger, kept for O(1) reads
    final ReentrantLock lock = new ReentrantLock();
    Account(String id, String owner) { this.id = id; this.owner = owner; }
}

enum EntryType { DEBIT, CREDIT }
/** Double-entry ledger line. Every transaction writes entries whose debits equal credits. Immutable, append-only. */
record LedgerEntry(String txnId, String accountId, EntryType type, long amount, Instant at) {}
record Transaction(String id, String kind, String from, String to, long amount, String idempotencyKey, Instant at) {}

class InsufficientFundsException extends RuntimeException { InsufficientFundsException(String m) { super(m); } }

public class Wallet {
    static final String BANK = "SYSTEM-BANK";               // external money enters/leaves through this account
    private final Map<String, Account> accounts = new ConcurrentHashMap<>();
    private final List<LedgerEntry> ledger = Collections.synchronizedList(new ArrayList<>());
    private final Map<String, Transaction> byIdemKey = new ConcurrentHashMap<>();
    private final AtomicLong seq = new AtomicLong();
    private final long dailyLimitPaise;

    public Wallet(long dailyLimitPaise) { this.dailyLimitPaise = dailyLimitPaise; accounts.put(BANK, new Account(BANK, "bank")); }

    public void open(String id, String owner) { if (accounts.putIfAbsent(id, new Account(id, owner)) != null) throw new IllegalStateException("exists"); }

    public Transaction topUp(String to, long amount, String key) { return move("TOPUP", BANK, to, amount, key, true); }
    public Transaction withdraw(String from, long amount, String key) { return move("WITHDRAW", from, BANK, amount, key, false); }
    public Transaction transfer(String from, String to, long amount, String key) { return move("P2P", from, to, amount, key, false); }

    private Transaction move(String kind, String fromId, String toId, long amount, String key, boolean fromIsExternal) {
        if (amount <= 0) throw new IllegalArgumentException("amount must be positive");
        if (fromId.equals(toId)) throw new IllegalArgumentException("cannot transfer to self");
        if (!kind.equals("TOPUP") && amount > dailyLimitPaise) throw new IllegalArgumentException("exceeds per-transaction limit");
        Transaction existing = byIdemKey.get(key);
        if (existing != null) return existing;                        // retried request: same result, no double move
        Account from = acc(fromId), to = acc(toId);
        // Lock ordering by id prevents deadlock when A->B and B->A run at the same time.
        Account first = from.id.compareTo(to.id) < 0 ? from : to, second = first == from ? to : from;
        first.lock.lock();
        try {
            second.lock.lock();
            try {
                Transaction again = byIdemKey.get(key);
                if (again != null) return again;
                if (!fromIsExternal && from.balancePaise < amount) throw new InsufficientFundsException(from.owner + " has only " + String.format("Rs. %,d.%02d", (from.balancePaise) / 100, Math.abs((from.balancePaise) % 100)));
                Instant now = Instant.now();
                Transaction t = new Transaction("T" + seq.incrementAndGet(), kind, fromId, toId, amount, key, now);
                ledger.add(new LedgerEntry(t.id(), fromId, EntryType.DEBIT, amount, now));
                ledger.add(new LedgerEntry(t.id(), toId, EntryType.CREDIT, amount, now));
                from.balancePaise -= amount;                              // the bank account may go negative: it represents money outside
                to.balancePaise += amount;
                byIdemKey.put(key, t);
                return t;
            } finally { second.lock.unlock(); }
        } finally { first.lock.unlock(); }
    }

    public long balance(String id) { Account a = acc(id); a.lock.lock(); try { return a.balancePaise; } finally { a.lock.unlock(); } }

    /** Rebuild every balance from the ledger and compare: the audit that proves nothing was lost or created. */
    public boolean reconcile() {
        Map<String, Long> computed = new ConcurrentHashMap<>();
        long debits = 0, credits = 0;
        synchronized (ledger) {
            for (LedgerEntry e : ledger) {
                computed.merge(e.accountId(), e.type() == EntryType.CREDIT ? e.amount() : -e.amount(), Long::sum);
                if (e.type() == EntryType.DEBIT) debits += e.amount(); else credits += e.amount();
            }
        }
        boolean ok = debits == credits;
        for (Account a : accounts.values()) ok &= computed.getOrDefault(a.id, 0L) == a.balancePaise;
        return ok;
    }

    public List<LedgerEntry> statement(String id) { synchronized (ledger) { return ledger.stream().filter(e -> e.accountId().equals(id)).toList(); } }
    private Account acc(String id) { Account a = accounts.get(id); if (a == null) throw new IllegalArgumentException("no account " + id); return a; }
}
