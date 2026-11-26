package com.jyoti.sdm.lld.splitwise;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

record User(String id, String name) {}

/** Strategy: how is an expense divided? Returns owed amount (paise) per user, must sum to the total. */
interface SplitStrategy {
    Map<String, Long> split(long total, List<String> users, List<Double> params);
}
class EqualSplit implements SplitStrategy {
    public Map<String, Long> split(long total, List<String> users, List<Double> p) {
        Map<String, Long> m = new LinkedHashMap<>();
        long share = total / users.size(), remainder = total % users.size();
        for (int i = 0; i < users.size(); i++) m.put(users.get(i), share + (i < remainder ? 1 : 0));   // spread leftover paise
        return m;
    }
}
class ExactSplit implements SplitStrategy {
    public Map<String, Long> split(long total, List<String> users, List<Double> amounts) {
        long sum = amounts.stream().mapToLong(Double::longValue).sum();
        if (sum != total) throw new IllegalArgumentException("exact amounts " + sum + " do not add up to " + total);
        Map<String, Long> m = new LinkedHashMap<>();
        for (int i = 0; i < users.size(); i++) m.put(users.get(i), amounts.get(i).longValue());
        return m;
    }
}
class PercentSplit implements SplitStrategy {
    public Map<String, Long> split(long total, List<String> users, List<Double> pct) {
        double s = pct.stream().mapToDouble(Double::doubleValue).sum();
        if (Math.abs(s - 100.0) > 1e-9) throw new IllegalArgumentException("percentages must add to 100, got " + s);
        Map<String, Long> m = new LinkedHashMap<>();
        long assigned = 0;
        for (int i = 0; i < users.size(); i++) {
            long v = i == users.size() - 1 ? total - assigned : Math.round(total * pct.get(i) / 100.0);  // last absorbs rounding
            m.put(users.get(i), v); assigned += v;
        }
        return m;
    }
}

record Expense(String id, String description, String paidBy, long total, Map<String, Long> shares) {}
record Transfer(String from, String to, long amount) {
    @Override public String toString() { return from + " pays " + to + " " + String.format("Rs. %,d.%02d", (amount) / 100, Math.abs((amount) % 100)); }
}

/** Balance sheet: net balance per user. Positive = others owe them; negative = they owe. */
public class Splitwise {
    private final Map<String, User> users = new LinkedHashMap<>();
    private final List<Expense> expenses = new ArrayList<>();
    private final Map<String, Long> net = new HashMap<>();
    private final Map<String, SplitStrategy> strategies = Map.of("EQUAL", new EqualSplit(), "EXACT", new ExactSplit(), "PERCENT", new PercentSplit());

    public void addUser(String id, String name) { users.put(id, new User(id, name)); net.put(id, 0L); }

    public synchronized Expense addExpense(String desc, String paidBy, long total, String type, List<String> among, List<Double> params) {
        if (!users.containsKey(paidBy) || !users.keySet().containsAll(among)) throw new IllegalArgumentException("unknown user");
        SplitStrategy s = strategies.get(type);
        if (s == null) throw new IllegalArgumentException("unknown split type " + type);
        Map<String, Long> shares = s.split(total, among, params);
        Expense e = new Expense("E" + (expenses.size() + 1), desc, paidBy, total, shares);
        expenses.add(e);
        net.merge(paidBy, total, Long::sum);
        shares.forEach((u, amt) -> net.merge(u, -amt, Long::sum));
        return e;
    }

    public Map<String, Long> balances() { return Map.copyOf(net); }

    /**
     * Simplify debts: repeatedly match the biggest creditor with the biggest debtor.
     * Produces at most (n - 1) transfers. (Finding the true minimum is NP-hard; greedy is the standard answer.)
     */
    public synchronized List<Transfer> settleUp() {
        PriorityQueue<long[]> creditors = new PriorityQueue<>((a, b) -> Long.compare(b[1], a[1]));
        PriorityQueue<long[]> debtors = new PriorityQueue<>((a, b) -> Long.compare(b[1], a[1]));
        List<String> ids = new ArrayList<>(net.keySet());
        for (int i = 0; i < ids.size(); i++) {
            long v = net.get(ids.get(i));
            if (v > 0) creditors.add(new long[]{i, v}); else if (v < 0) debtors.add(new long[]{i, -v});
        }
        List<Transfer> out = new ArrayList<>();
        while (!creditors.isEmpty() && !debtors.isEmpty()) {
            long[] c = creditors.poll(), d = debtors.poll();
            long amt = Math.min(c[1], d[1]);
            out.add(new Transfer(users.get(ids.get((int) d[0])).name(), users.get(ids.get((int) c[0])).name(), amt));
            if (c[1] > amt) creditors.add(new long[]{c[0], c[1] - amt});
            if (d[1] > amt) debtors.add(new long[]{d[0], d[1] - amt});
        }
        return out;
    }
}
