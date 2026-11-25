package com.jyoti.sdm.lld.notification;

import java.util.HashMap;
import java.util.Map;

/** Templates per (event, channel) with {{placeholders}}. Content lives in data, not code. */
class TemplateEngine {
    private final Map<String, String[]> templates = new HashMap<>();   // key -> {subject, body}

    void register(String event, ChannelType ch, String subject, String body) { templates.put(event + ":" + ch, new String[]{subject, body}); }
    boolean has(String event, ChannelType ch) { return templates.containsKey(event + ":" + ch); }

    Message render(String event, ChannelType ch, String to, Map<String, String> data) {
        String[] t = templates.get(event + ":" + ch);
        return new Message(ch, to, fill(t[0], data), fill(t[1], data));
    }
    private static String fill(String s, Map<String, String> data) {
        for (var e : data.entrySet()) s = s.replace("{{" + e.getKey() + "}}", e.getValue());
        return s;
    }
}
