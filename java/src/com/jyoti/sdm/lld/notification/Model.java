package com.jyoti.sdm.lld.notification;

import java.util.Map;
import java.util.Set;

enum ChannelType { EMAIL, SMS, PUSH }
enum Priority { LOW, NORMAL, CRITICAL }

record UserProfile(String id, String email, String phone, String deviceToken, Set<ChannelType> optedIn, boolean quietHours) {}

/** A domain event that may trigger notifications. */
record NotificationRequest(String eventType, String userId, Map<String, String> data, Priority priority, String idempotencyKey) {}

record Message(ChannelType channel, String to, String subject, String body) {}

record DeliveryResult(boolean success, boolean retryable, String info) {
    static DeliveryResult ok(String info) { return new DeliveryResult(true, false, info); }
    static DeliveryResult retry(String info) { return new DeliveryResult(false, true, info); }
    static DeliveryResult fail(String info) { return new DeliveryResult(false, false, info); }
}
