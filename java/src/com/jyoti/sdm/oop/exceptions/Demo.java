package com.jyoti.sdm.oop.exceptions;

import java.util.HashMap;
import java.util.Map;

/** A small, meaningful hierarchy. Callers can catch broadly (BookingException) or precisely. */
class BookingException extends RuntimeException {
    private final String code;
    BookingException(String code, String message) { super(message); this.code = code; }
    BookingException(String code, String message, Throwable cause) { super(message, cause); this.code = code; }
    String code() { return code; }
}
class SeatUnavailableException extends BookingException {
    SeatUnavailableException(String seat) { super("SEAT_TAKEN", "Seat " + seat + " is already booked"); }
}
class PaymentFailedException extends BookingException {
    PaymentFailedException(String reason, Throwable cause) { super("PAYMENT_FAILED", "Payment failed: " + reason, cause); }
}

/** Checked exception: the caller CAN and SHOULD recover (e.g. retry a flaky network call). */
class GatewayTimeoutException extends Exception {
    GatewayTimeoutException(String msg) { super(msg); }
}

class PaymentGateway {
    private int calls = 0;
    void charge(long amount) throws GatewayTimeoutException {
        if (++calls == 1) throw new GatewayTimeoutException("gateway timed out after 3s");
    }
}

class BookingService {
    private final Map<String, String> seats = new HashMap<>();
    private final PaymentGateway gateway = new PaymentGateway();

    String book(String seat, String user, long amount) {
        // 1. Validate early, fail fast with a precise exception
        if (seats.containsKey(seat)) throw new SeatUnavailableException(seat);
        // 2. Translate low level exceptions into domain exceptions at the boundary
        try {
            chargeWithRetry(amount, 2);
        } catch (GatewayTimeoutException e) {
            throw new PaymentFailedException("timeout", e);   // keep the cause for debugging
        }
        seats.put(seat, user);
        return "BKG-" + seat;
    }

    private void chargeWithRetry(long amount, int attempts) throws GatewayTimeoutException {
        for (int i = 1; ; i++) {
            try { gateway.charge(amount); return; }
            catch (GatewayTimeoutException e) {
                System.out.println("  attempt " + i + " failed: " + e.getMessage());
                if (i == attempts) throw e;
            }
        }
    }
}

public class Demo {
    public static void main(String[] args) {
        BookingService s = new BookingService();
        System.out.println("booked " + s.book("A1", "asha", 25_000));
        try {
            s.book("A1", "ravi", 25_000);
        } catch (SeatUnavailableException e) {
            System.out.println("[" + e.code() + "] " + e.getMessage());
        } catch (BookingException e) {
            System.out.println("generic booking failure " + e.code());
        }
        // try-with-resources closes things even when exceptions fly
        try (AutoCloseable r = () -> System.out.println("  resource closed")) {
            System.out.println("  using resource");
        } catch (Exception ignored) { }
    }
}
