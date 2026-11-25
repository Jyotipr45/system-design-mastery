package com.jyoti.sdm.patterns.factory;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

enum VehicleType { BIKE, CAR, TRUCK }

interface Vehicle { String plate(); int wheels(); }
record Bike(String plate) implements Vehicle { public int wheels() { return 2; } }
record Car(String plate) implements Vehicle { public int wheels() { return 4; } }
record Truck(String plate) implements Vehicle { public int wheels() { return 6; } }

/* ---------- 1. Simple factory (static): one place decides which class to create ---------- */
final class VehicleFactory {
    private VehicleFactory() { }
    static Vehicle create(VehicleType type, String plate) {
        return switch (type) {                         // exhaustive switch on an enum (Java 17)
            case BIKE -> new Bike(plate);
            case CAR -> new Car(plate);
            case TRUCK -> new Truck(plate);
        };
    }
}

/* ---------- 2. Registry-based factory: add types without editing the factory (OCP) ---------- */
final class VehicleRegistry {
    private final Map<VehicleType, Function<String, Vehicle>> creators = new EnumMap<>(VehicleType.class);
    void register(VehicleType t, Function<String, Vehicle> creator) { creators.put(t, creator); }
    Vehicle create(VehicleType t, String plate) {
        Function<String, Vehicle> c = creators.get(t);
        if (c == null) throw new IllegalArgumentException("no creator for " + t);
        return c.apply(plate);
    }
}

/* ---------- 3. Factory METHOD (GoF): subclasses decide which product to create ---------- */
interface Notification { String send(String msg); }
class EmailNotification implements Notification { public String send(String m) { return "email: " + m; } }
class SmsNotification implements Notification { public String send(String m) { return "sms: " + m; } }

abstract class NotificationService {
    /** The factory method. */
    protected abstract Notification createNotification();

    /** Business logic that USES the product without knowing its concrete class. */
    public final String notifyUser(String msg) {
        Notification n = createNotification();
        return "[" + getClass().getSimpleName() + "] " + n.send(msg);
    }
}
class EmailService extends NotificationService { protected Notification createNotification() { return new EmailNotification(); } }
class SmsService extends NotificationService { protected Notification createNotification() { return new SmsNotification(); } }

public class Demo {
    public static void main(String[] args) {
        System.out.println("simple factory: " + VehicleFactory.create(VehicleType.CAR, "KA-01-1234"));

        VehicleRegistry reg = new VehicleRegistry();
        reg.register(VehicleType.BIKE, Bike::new);
        reg.register(VehicleType.TRUCK, Truck::new);
        Vehicle t = reg.create(VehicleType.TRUCK, "MH-12-9999");
        System.out.println("registry factory: " + t + " wheels=" + t.wheels());

        for (NotificationService s : new NotificationService[]{new EmailService(), new SmsService()})
            System.out.println("factory method: " + s.notifyUser("Your OTP is 4821"));
    }
}
