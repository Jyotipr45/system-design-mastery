package com.jyoti.sdm.oop.classobject;

/**
 * A class is a blueprint. It describes STATE (fields) and BEHAVIOUR (methods).
 * Every object created from it gets its own copy of the instance fields.
 *
 * MONEY RULE used everywhere in this class:
 *   - Internally the balance is a long number of PAISE (1 rupee = 100 paise).
 *   - Every method that takes or returns an amount says "Paise" in its name or parameter,
 *     so a caller can never confuse rupees with paise.
 *   - Use BankAccount.rupees(500) to convert a rupee amount into paise before passing it in.
 *   - For display, use formattedBalance(), which always prints rupees, e.g. "Rs. 12,000.00".
 *
 * NOTE on numbers like 10_000: the underscore is only a digit separator for humans
 * (Java 7+). 10_000 is exactly the same int as 10000. The compiler ignores the underscores.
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

    // Behaviour: methods operate on THIS object's state. Amounts are in PAISE.
    public void deposit(long amountInPaise) {
        if (amountInPaise <= 0) throw new IllegalArgumentException("deposit must be positive");
        balanceInPaise = Math.addExact(balanceInPaise, amountInPaise); // throws instead of silently overflowing
    }

    public void withdraw(long amountInPaise) {
        if (amountInPaise <= 0) throw new IllegalArgumentException("withdrawal must be positive");
        if (amountInPaise > balanceInPaise) {
            throw new IllegalStateException("insufficient funds in " + accountNumber
                    + ": balance " + format(balanceInPaise) + ", requested " + format(amountInPaise));
        }
        balanceInPaise -= amountInPaise;
    }

    public long balanceInPaise() { return balanceInPaise; }          // raw value, for calculations
    public String formattedBalance() { return format(balanceInPaise); } // for humans, always rupees
    public String accountNumber() { return accountNumber; }
    public String owner() { return owner; }

    // static methods: no "this", they work without any object
    public static int accountsOpened() { return accountsOpened; }
    public static String bankName() { return BANK_NAME; }

    /** Converts whole rupees to paise: rupees(150) == 15_000. */
    public static long rupees(long wholeRupees) {
        return Math.multiplyExact(wholeRupees, 100L);
    }

    /** Formats paise as rupees with exactly two decimals, without ever using double. */
    public static String format(long paise) {
        String sign = paise < 0 ? "-" : "";
        long abs = Math.abs(paise);
        return String.format("%sRs. %,d.%02d", sign, abs / 100, abs % 100);
    }

    @Override
    public String toString() {
        return accountNumber + " [" + owner + "] balance = " + formattedBalance();
    }
}
