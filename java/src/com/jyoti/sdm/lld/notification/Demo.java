package com.jyoti.sdm.lld.notification;

import java.util.List;
import java.util.Map;
import java.util.Set;

public class Demo {
    public static void main(String[] args) {
        TemplateEngine t = new TemplateEngine();
        t.register("ORDER_SHIPPED", ChannelType.EMAIL, "Your order {{orderId}} has shipped", "Hi {{name}}, it arrives on {{eta}}.");
        t.register("ORDER_SHIPPED", ChannelType.SMS, "", "Order {{orderId}} shipped, ETA {{eta}}");
        t.register("ORDER_SHIPPED", ChannelType.PUSH, "Order {{orderId}} is on the way", "");
        t.register("OTP", ChannelType.SMS, "", "Your OTP is {{otp}}");

        Map<String, UserProfile> users = Map.of(
            "u1", new UserProfile("u1", "asha@example.com", "+91-90000-00001", "dev-tok-1", Set.of(ChannelType.EMAIL, ChannelType.SMS, ChannelType.PUSH), false),
            "u2", new UserProfile("u2", "ravi@example.com", "+91-90000-00002", null, Set.of(ChannelType.SMS, ChannelType.PUSH), true));
        NotificationService svc = new NotificationService(List.of(new EmailChannel(), new SmsChannel(), new PushChannel()), users, t, 3);

        System.out.println("1. Order shipped to Asha (all channels, SMS fails once then succeeds):");
        svc.handle(new NotificationRequest("ORDER_SHIPPED", "u1", Map.of("orderId", "O-77", "name", "Asha", "eta", "Friday"), Priority.NORMAL, "evt-1"));
        System.out.println("2. Same event delivered twice by the queue:");
        svc.handle(new NotificationRequest("ORDER_SHIPPED", "u1", Map.of("orderId", "O-77", "name", "Asha", "eta", "Friday"), Priority.NORMAL, "evt-1"));
        System.out.println("3. Ravi in quiet hours, normal priority:");
        svc.handle(new NotificationRequest("ORDER_SHIPPED", "u2", Map.of("orderId", "O-78", "name", "Ravi", "eta", "Monday"), Priority.NORMAL, "evt-2"));
        System.out.println("4. Critical OTP bypasses quiet hours:");
        svc.handle(new NotificationRequest("OTP", "u2", Map.of("otp", "482911"), Priority.CRITICAL, "evt-3"));
        System.out.println("dead letters: " + svc.deadLetters);
    }
}
