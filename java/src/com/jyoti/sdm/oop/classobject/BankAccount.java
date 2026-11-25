package com.jyoti.sdm.oop.classobject;

/**
 * A class is a blueprint. It describes STATE (fields) and BEHAVIOUR (methods).
 * Every object created from it gets its own copy of the instance fields.
 */
public class BankAccount {

    // static = belongs to the CLASS, shared by every object (one copy in memory)
    private static int accountsOpened = 0;
    private static final String BANK_NAME = "Practice Bank";

    // instance fields = belong to each OBJECT (one copy per object)
    private final String accountNumber;
    private final String owner;
    private long balanceInPaise; // money as long paise, never double (rounding errors)

    // Constructor: runs once when "new" creates the object. Puts it in a valid state.
    public BankAccount(String owner, long openingBalanceInPaise) {
        if (owner == null || owner.isBlank()) throw new IllegalArgumentException("owner is required");
        if (openingBalanceInPaise < 0) throw new IllegalArgumentException("opening balance cannot be negative");
        accountsOpened++;
        this.accountNumber = "ACC-" + accountsOpened;   // "this" = the object being built
        this.owner = owner;
        this.balanceInPaise = openingBalanceInPaise;
    }

    // Constructor overloading + chaining: delegate to the main constructor with this(...)
    public BankAccount(String owner) {
        this(owner, 0);
    }

    // Behaviour: methods operate on THIS object's state
    public void deposit(long paise) {
        if (paise <= 0) throw new IllegalArgumentException("deposit must be positive");
        balanceInPaise += paise;
    }

    public void withdraw(long paise) {
        if (paise <= 0) throw new IllegalArgumentException("withdrawal must be positive");
        if (paise > balanceInPaise) throw new IllegalStateException("insufficient funds in " + accountNumber);
        balanceInPaise -= paise;
    }

    public long balance() { return balanceInPaise; }
    public String accountNumber() { return accountNumber; }
    public String owner() { return owner; }

    // static method: no "this", works without any object
    public static int accountsOpened() { return accountsOpened; }
    public static String bankName() { return BANK_NAME; }

    @Override
    public String toString() {
        return accountNumber + " [" + owner + "] balance=" + (balanceInPaise / 100.0);
    }
}
