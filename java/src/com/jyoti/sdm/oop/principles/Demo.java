package com.jyoti.sdm.oop.principles;

import java.util.List;
import java.util.regex.Pattern;

/* ============================ DRY: Don't Repeat Yourself ============================ */
class SignupBad {
    void registerUser(String email) {
        if (email == null || !email.contains("@") || email.length() > 254) throw new IllegalArgumentException("bad email");
        System.out.println("  user " + email);
    }
    void inviteFriend(String email) {
        if (email == null || !email.contains("@") || email.length() > 254) throw new IllegalArgumentException("bad email");  // copy-paste
        System.out.println("  invite " + email);
    }
    // Later someone fixes the rule in ONE place and forgets the other -> bug.
}

final class Email {                                     // the KNOWLEDGE "what is a valid email" lives once
    private static final Pattern P = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private final String value;
    private Email(String v) { value = v; }
    static Email of(String raw) {
        if (raw == null || raw.length() > 254 || !P.matcher(raw).matches()) throw new IllegalArgumentException("invalid email: " + raw);
        return new Email(raw.toLowerCase());
    }
    @Override public String toString() { return value; }
}
class SignupGood {
    void registerUser(String raw) { System.out.println("  user " + Email.of(raw)); }
    void inviteFriend(String raw) { System.out.println("  invite " + Email.of(raw)); }
}

/* ============================ KISS: Keep It Simple ============================ */
class KissExample {
    // Over-engineered: a stream pipeline + custom comparator + Optional chain to find the max.
    static int maxClever(List<Integer> xs) {
        return xs.stream().reduce((a, b) -> Integer.compare(a, b) >= 0 ? a : b).orElseThrow(() -> new IllegalArgumentException("empty"));
    }
    // Simple and obvious:
    static int maxSimple(List<Integer> xs) {
        if (xs.isEmpty()) throw new IllegalArgumentException("empty");
        int best = xs.get(0);
        for (int x : xs) if (x > best) best = x;
        return best;
    }
}

/* ============================ YAGNI: You Aren't Gonna Need It ============================ */
// Requirement: "export the report as CSV".
// YAGNI violation: building a plugin system for XML, PDF, Excel, Parquet "just in case".
interface ReportExporterPluginRegistryFactory { /* nobody asked for this */ }

// Enough for today, and easy to extend tomorrow because it is small and clean:
class CsvExporter {
    String export(List<String[]> rows) {
        StringBuilder sb = new StringBuilder();
        for (String[] r : rows) sb.append(String.join(",", r)).append('\n');
        return sb.toString();
    }
}

public class Demo {
    public static void main(String[] args) {
        System.out.println("DRY:");
        SignupGood g = new SignupGood();
        g.registerUser("Asha@Example.com");
        g.inviteFriend("ravi@example.in");
        try { g.inviteFriend("not-an-email"); } catch (IllegalArgumentException e) { System.out.println("  " + e.getMessage()); }

        System.out.println("KISS: max = " + KissExample.maxSimple(List.of(3, 9, 2)) + " (clever version also " + KissExample.maxClever(List.of(3, 9, 2)) + ")");

        System.out.println("YAGNI:");
        System.out.print(new CsvExporter().export(List.of(new String[]{"name", "score"}, new String[]{"asha", "91"})));
    }
}
