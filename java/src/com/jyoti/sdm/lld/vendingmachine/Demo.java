package com.jyoti.sdm.lld.vendingmachine;

public class Demo {
    public static void main(String[] args) {
        VendingMachine vm = new VendingMachine();
        vm.restock(new Product("A1", "Cola", 35), 2);
        vm.restock(new Product("B2", "Chips", 20), 1);
        vm.loadCoins(Coin.FIVE, 4); vm.loadCoins(Coin.ONE, 5); vm.loadCoins(Coin.TWO, 3);

        System.out.println("1. Exact flow with change:");
        vm.selectProduct("A1");
        vm.insertCoin(Coin.TWENTY); vm.insertCoin(Coin.TWENTY);        // 40 for a 35 item -> 5 change

        System.out.println("2. Cancel and refund:");
        vm.selectProduct("B2"); vm.insertCoin(Coin.TEN); vm.cancel();

        System.out.println("3. Illegal action in IDLE:");
        try { vm.insertCoin(Coin.TEN); } catch (IllegalStateException e) { System.out.println("  rejected: " + e.getMessage()); }

        System.out.println("4. Sold out:");
        vm.selectProduct("B2"); vm.insertCoin(Coin.TWENTY);
        vm.selectProduct("B2");
        System.out.println("final state = " + vm.stateName() + ", cola left = " + vm.inventory().count("A1"));
    }
}
