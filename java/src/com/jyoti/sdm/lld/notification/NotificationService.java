package com.jyoti.sdm.lld.notification;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Orchestrates: dedupe -> resolve user preferences -> render template -> send with retry.
 * In production the "send" step runs on workers that consume a queue (see the HLD lesson).
 */
class NotificationService {
    private final Map<ChannelType, Channel> channels = new EnumMap<>(ChannelType.class);
    private final Map<String, UserProfile> users;
    private final TemplateEngine templates;
    private final Set<String> processedKeys = ConcurrentHashMap.newKeySet();
    private final int maxAttempts;
    final List<String> deadLetters = new ArrayList<>();

    NotificationService(List<Channel> chs, Map<String, UserProfile> users, TemplateEngine t, int maxAttempts) {
        chs.forEach(c -> channels.put(c.type(), c));
        this.users = users; this.templates = t; this.maxAttempts = maxAttempts;
    }

    void handle(NotificationRequest r) {
        if (!processedKeys.add(r.idempotencyKey())) { System.out.println("  duplicate " + r.idempotencyKey() + " ignored"); return; }
        UserProfile u = users.get(r.userId());
        if (u == null) { deadLetters.add(r.idempotencyKey() + ": unknown user"); return; }
        for (ChannelType ct : u.optedIn()) {
            if (u.quietHours() && r.priority() != Priority.CRITICAL && ct != ChannelType.EMAIL) {
                System.out.println("  quiet hours: skipping " + ct + " for " + u.id()); continue;
            }
            Channel ch = channels.get(ct);
            if (ch == null || !templates.has(r.eventType(), ct)) continue;
            Message m = templates.render(r.eventType(), ct, ch.addressOf(u), r.data());
            deliverWithRetry(ch, m, r.idempotencyKey());
        }
    }

    private void deliverWithRetry(Channel ch, Message m, String key) {
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            DeliveryResult res = ch.send(m);
            if (res.success()) return;
            long backoffMs = (long) (100 * Math.pow(2, attempt - 1));   // exponential backoff (sleep skipped in the demo)
            System.out.println("  " + ch.type() + " attempt " + attempt + " failed (" + res.info() + ")" + (res.retryable() ? ", retry in " + backoffMs + "ms" : ", not retryable"));
            if (!res.retryable()) break;
        }
        deadLetters.add(key + ":" + ch.type());
    }
}
