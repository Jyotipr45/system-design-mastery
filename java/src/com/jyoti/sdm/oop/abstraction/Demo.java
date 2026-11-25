package com.jyoti.sdm.oop.abstraction;

import java.util.List;

/** The abstraction: WHAT a notifier does. Callers never see HOW. */
interface Notifier {
    void send(String to, String message);
}

/** One implementation hides SMTP details. */
class EmailNotifier implements Notifier {
    @Override
    public void send(String to, String message) {
        connect();
        authenticate();
        System.out.println("  [email] to " + to + ": " + message);
        disconnect();
    }
    private void connect() { /* open socket to SMTP server */ }
    private void authenticate() { /* login with credentials */ }
    private void disconnect() { /* close socket */ }
}

/** Another hides an SMS gateway's HTTP API. */
class SmsNotifier implements Notifier {
    @Override
    public void send(String to, String message) {
        String trimmed = message.length() > 160 ? message.substring(0, 157) + "..." : message;
        System.out.println("  [sms] to " + to + ": " + trimmed);
    }
}

/** High level code depends only on the abstraction. */
class OrderService {
    private final List<Notifier> notifiers;
    OrderService(List<Notifier> notifiers) { this.notifiers = notifiers; }

    void placeOrder(String customer, String item) {
        System.out.println("Order placed: " + item);
        notifiers.forEach(n -> n.send(customer, "Your order for " + item + " is confirmed"));
    }
}

public class Demo {
    public static void main(String[] args) {
        OrderService service = new OrderService(List.of(new EmailNotifier(), new SmsNotifier()));
        service.placeOrder("asha@example.com", "Mechanical keyboard");
    }
}
