package com.jyoti.sdm.oop.classobject;

public class Demo {
    public static void main(String[] args) {
        // Two OBJECTS from ONE CLASS. Each has its own state.
        BankAccount a = new BankAccount("Asha", 10_000);
        BankAccount b = new BankAccount("Ravi");

        a.deposit(5_000);
        b.deposit(2_500);
        a.withdraw(3_000);

        System.out.println(a);
        System.out.println(b);
        System.out.println("Accounts opened at " + BankAccount.bankName() + ": " + BankAccount.accountsOpened());

        // Reference semantics: "c" points to the SAME object as "a"
        BankAccount c = a;
        c.deposit(100);
        System.out.println("a after depositing via c: " + a.balance() + " (same object, so a changed too)");
        System.out.println("a == c ? " + (a == c) + ", a == b ? " + (a == b));

        try {
            b.withdraw(1_000_000);
        } catch (IllegalStateException e) {
            System.out.println("Rejected: " + e.getMessage());
        }
    }
}
