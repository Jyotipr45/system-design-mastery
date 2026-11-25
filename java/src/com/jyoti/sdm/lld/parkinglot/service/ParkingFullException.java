package com.jyoti.sdm.lld.parkinglot.service;

public class ParkingFullException extends RuntimeException {
    public ParkingFullException(String plate) { super("no spot available for " + plate); }
}
