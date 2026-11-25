package com.jyoti.sdm.patterns.chain;

import java.util.Map;
import java.util.Set;

record Request(String user, String token, String ip, String body) {}

/** Handler with a link to the next one. Each handler handles, rejects, or passes on. */
abstract class Handler {
    private Handler next;
    Handler linkWith(Handler next) { this.next = next; return next; }   // fluent chaining
    final String handle(Request r) {
        String rejection = check(r);
        if (rejection != null) return "REJECTED by " + getClass().getSimpleName() + ": " + rejection;
        return next == null ? "OK -> controller handles " + r.body() : next.handle(r);
    }
    /** return null to pass the request on */
    protected abstract String check(Request r);
}

class AuthHandler extends Handler {
    private final Map<String, String> tokens;
    AuthHandler(Map<String, String> tokens) { this.tokens = tokens; }
    protected String check(Request r) { return r.user().equals(tokens.get(r.token())) ? null : "invalid token"; }
}
class RateLimitHandler extends Handler {
    private final java.util.Map<String, Integer> counts = new java.util.HashMap<>(); private final int limit;
    RateLimitHandler(int limit) { this.limit = limit; }
    protected String check(Request r) { int c = counts.merge(r.user(), 1, Integer::sum); return c > limit ? "too many requests" : null; }
}
class IpBlockHandler extends Handler {
    private final Set<String> blocked;
    IpBlockHandler(Set<String> blocked) { this.blocked = blocked; }
    protected String check(Request r) { return blocked.contains(r.ip()) ? "ip blocked" : null; }
}
class ValidationHandler extends Handler {
    protected String check(Request r) { return r.body() == null || r.body().isBlank() ? "empty body" : null; }
}

/* Classic variant: an expense approval chain where the FIRST capable handler handles it. */
abstract class Approver {
    private Approver next; private final long limit; private final String role;
    Approver(String role, long limit) { this.role = role; this.limit = limit; }
    Approver then(Approver n) { this.next = n; return n; }
    String approve(long amount) {
        if (amount <= limit) return role + " approved " + amount;
        if (next == null) return "nobody can approve " + amount;
        return next.approve(amount);
    }
}
class TeamLead extends Approver { TeamLead() { super("TeamLead", 10_000); } }
class Manager extends Approver { Manager() { super("Manager", 1_00_000); } }
class Director extends Approver { Director() { super("Director", 10_00_000); } }

public class Demo {
    public static void main(String[] args) {
        Handler chain = new IpBlockHandler(Set.of("6.6.6.6"));
        chain.linkWith(new AuthHandler(Map.of("t-1", "asha"))).linkWith(new RateLimitHandler(2)).linkWith(new ValidationHandler());

        System.out.println(chain.handle(new Request("asha", "t-1", "1.2.3.4", "create order")));
        System.out.println(chain.handle(new Request("asha", "bad", "1.2.3.4", "x")));
        System.out.println(chain.handle(new Request("asha", "t-1", "6.6.6.6", "x")));
        System.out.println(chain.handle(new Request("asha", "t-1", "1.2.3.4", " ")));
        System.out.println(chain.handle(new Request("asha", "t-1", "1.2.3.4", "third call")));

        Approver lead = new TeamLead();
        lead.then(new Manager()).then(new Director());
        for (long amt : new long[]{5_000, 50_000, 5_00_000, 50_00_000}) System.out.println(lead.approve(amt));
    }
}
