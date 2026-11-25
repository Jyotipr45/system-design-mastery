package com.jyoti.sdm.patterns.builder;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** An immutable object with 2 required and many optional fields. */
final class HttpRequest {
    private final String method, url;                         // required
    private final Map<String, String> headers;                // optional
    private final String body;
    private final Duration timeout;
    private final int retries;

    private HttpRequest(Builder b) {                          // only the builder can construct
        this.method = b.method; this.url = b.url;
        this.headers = Collections.unmodifiableMap(new TreeMap<>(b.headers));
        this.body = b.body; this.timeout = b.timeout; this.retries = b.retries;
    }

    static Builder builder(String method, String url) { return new Builder(method, url); }

    @Override public String toString() {
        return method + " " + url + " headers=" + headers + " body=" + body + " timeout=" + timeout.toMillis() + "ms retries=" + retries;
    }

    static final class Builder {
        private final String method, url;
        private final Map<String, String> headers = new TreeMap<>();
        private String body;
        private Duration timeout = Duration.ofSeconds(5);    // sensible defaults
        private int retries = 0;

        private Builder(String method, String url) { this.method = method; this.url = url; }
        Builder header(String k, String v) { headers.put(k, v); return this; }   // fluent: return this
        Builder body(String b) { this.body = b; return this; }
        Builder timeout(Duration d) { this.timeout = d; return this; }
        Builder retries(int r) { this.retries = r; return this; }

        HttpRequest build() {                                 // validate the WHOLE object once
            if (!List.of("GET", "POST", "PUT", "DELETE").contains(method)) throw new IllegalArgumentException("bad method " + method);
            if (method.equals("GET") && body != null) throw new IllegalStateException("GET cannot have a body");
            if (retries < 0 || retries > 5) throw new IllegalArgumentException("retries must be 0..5");
            return new HttpRequest(this);
        }
    }
}

/** Director variant: encodes a common construction recipe. */
class Pizza {
    private final List<String> parts = new ArrayList<>();
    static class Builder {
        private final Pizza p = new Pizza();
        Builder base(String b) { p.parts.add("base:" + b); return this; }
        Builder sauce(String s) { p.parts.add("sauce:" + s); return this; }
        Builder topping(String t) { p.parts.add("topping:" + t); return this; }
        Pizza build() { return p; }
    }
    @Override public String toString() { return String.join(", ", parts); }
}
class PizzaDirector {
    static Pizza margherita() { return new Pizza.Builder().base("thin").sauce("tomato").topping("mozzarella").topping("basil").build(); }
}

public class Demo {
    public static void main(String[] args) {
        // Telescoping constructors would look like: new HttpRequest("POST", url, headers, body, null, 3)  <- unreadable
        HttpRequest req = HttpRequest.builder("POST", "https://api.example.com/orders")
            .header("Content-Type", "application/json")
            .header("Idempotency-Key", "ord-123")
            .body("{\"item\":\"book\"}")
            .timeout(Duration.ofSeconds(2))
            .retries(3)
            .build();
        System.out.println(req);

        try { HttpRequest.builder("GET", "/x").body("oops").build(); }
        catch (IllegalStateException e) { System.out.println("rejected: " + e.getMessage()); }

        System.out.println("director: " + PizzaDirector.margherita());
    }
}
