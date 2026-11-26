package com.jyoti.sdm.oop.classobject;

import static com.jyoti.sdm.oop.classobject.BankAccount.rupees;

public class Demo {
    public static void main(String[] args) {
        // Two OBJECTS from ONE CLASS. Each has its own state.
        // rupees(10_000) converts Rs. 10,000 into 10,00,000 paise. 10_000 is just 10000 written readably.
        BankAccount a = new BankAccount("Asha", rupees(10_000));
        BankAccount b = new BankAccount("Ravi");                  // opening balance 0

        a.deposit(rupees(5_000));   // Asha: 10,000 + 5,000 = 15,000
        b.deposit(rupees(2_500));   // Ravi: 0 + 2,500      =  2,500
        a.withdraw(rupees(3_000));  // Asha: 15,000 - 3,000 = 12,000
        a.deposit(50);              // 50 PAISE (no rupees() call): Asha = 12,000.50

        System.out.println(a);      // ACC-1 [Asha] balance = Rs. 12,000.50
        System.out.println(b);      // ACC-2 [Ravi] balance = Rs. 2,500.00
        System.out.println("Accounts opened at " + BankAccount.bankName() + ": " + BankAccount.accountsOpened());

        // Reference semantics: "c" points to the SAME object as "a"
        BankAccount c = a;
        c.deposit(rupees(100));
        System.out.println("a after depositing Rs. 100 via c: " + a.formattedBalance()
                + " (same object, so a changed too)");
        System.out.println("raw value stored inside a: " + a.balanceInPaise() + " paise");
        System.out.println("a == c ? " + (a == c) + ", a == b ? " + (a == b));

        try {
            b.withdraw(rupees(1_000_000));
        } catch (IllegalStateException e) {
            System.out.println("Rejected: " + e.getMessage());
        }
    }
}
