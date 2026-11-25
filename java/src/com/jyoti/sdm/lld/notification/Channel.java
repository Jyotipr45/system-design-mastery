package com.jyoti.sdm.lld.notification;

/** Strategy for delivery. Each implementation would wrap a provider SDK (Adapter): SES, Twilio, FCM. */
interface Channel {
    ChannelType type();
    String addressOf(UserProfile u);
    DeliveryResult send(Message m);
}

class EmailChannel implements Channel {
    public ChannelType type() { return ChannelType.EMAIL; }
    public String addressOf(UserProfile u) { return u.email(); }
    public DeliveryResult send(Message m) { System.out.println("    EMAIL to " + m.to() + " | " + m.subject() + " | " + m.body()); return DeliveryResult.ok("ses-id-1"); }
}

class SmsChannel implements Channel {
    private int calls = 0;
    public ChannelType type() { return ChannelType.SMS; }
    public String addressOf(UserProfile u) { return u.phone(); }
    public DeliveryResult send(Message m) {
        if (++calls == 1) return DeliveryResult.retry("provider timeout");     // simulate a transient failure once
        System.out.println("    SMS to " + m.to() + " | " + m.body());
        return DeliveryResult.ok("twilio-sid-9");
    }
}

class PushChannel implements Channel {
    public ChannelType type() { return ChannelType.PUSH; }
    public String addressOf(UserProfile u) { return u.deviceToken(); }
    public DeliveryResult send(Message m) {
        if (m.to() == null) return DeliveryResult.fail("no device token");
        System.out.println("    PUSH to " + m.to() + " | " + m.subject());
        return DeliveryResult.ok("fcm-ok");
    }
}
