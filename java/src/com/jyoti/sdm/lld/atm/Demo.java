package com.jyoti.sdm.lld.atm;

public class Demo {
    public static void main(String[] args) {
        InMemoryBank bank = new InMemoryBank();
        bank.open("CARD-1", "1234", 50_000);
        NoteDispenser chain = new Note2000(2);
        chain.then(new Note500(4)).then(new Note200(10)).then(new Note100(5));
        Atm atm = new Atm(bank, chain);

        try { atm.withdraw(500); } catch (IllegalStateException e) { System.out.println("rejected: " + e.getMessage()); }
        atm.insertCard("CARD-1");
        System.out.println("wrong pin ok? " + atm.enterPin("0000"));
        System.out.println("right pin ok? " + atm.enterPin("1234"));
        System.out.println("balance = Rs. " + atm.balance());
        System.out.println("withdraw Rs. 6700 -> notes {denomination=count} " + atm.withdraw(6700));
        System.out.println("withdraw Rs. 900  -> notes " + atm.withdraw(900) + "  (2000s and 500s ran low, chain falls through)");
        try { atm.withdraw(150); } catch (IllegalArgumentException e) { System.out.println("rejected: " + e.getMessage()); }
        System.out.println("balance = Rs. " + atm.balance());
        atm.eject();

        atm.insertCard("CARD-1");
        atm.enterPin("1"); atm.enterPin("2"); atm.enterPin("3");
        System.out.println("state after 3 wrong PINs = " + atm.state());
    }
}
