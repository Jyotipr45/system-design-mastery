package com.jyoti.sdm.lld.vendingmachine;

public enum Coin {
    ONE(1), TWO(2), FIVE(5), TEN(10), TWENTY(20);
    public final int value;
    Coin(int v) { value = v; }
}
