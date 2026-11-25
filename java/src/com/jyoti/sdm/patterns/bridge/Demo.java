package com.jyoti.sdm.patterns.bridge;

/* Two dimensions vary independently: WHAT notification (alert, report) x HOW it is sent (email, sms, slack).
   Inheritance would need AlertEmail, AlertSms, AlertSlack, ReportEmail, ... (M x N classes).
   Bridge: M + N classes, connected by composition. */

/** Implementor: the "how" side. */
interface Channel { void deliver(String to, String text); }
class EmailChannel implements Channel { public void deliver(String to, String t) { System.out.println("  [email -> " + to + "] " + t); } }
class SmsChannel implements Channel { public void deliver(String to, String t) { System.out.println("  [sms -> " + to + "] " + (t.length() > 40 ? t.substring(0, 40) + "..." : t)); } }
class SlackChannel implements Channel { public void deliver(String to, String t) { System.out.println("  [slack #" + to + "] " + t); } }

/** Abstraction: the "what" side, holding a reference (the bridge) to an implementor. */
abstract class Notification {
    protected final Channel channel;
    protected Notification(Channel c) { this.channel = c; }
    abstract void send(String to);
}
class Alert extends Notification {
    private final String problem;
    Alert(Channel c, String problem) { super(c); this.problem = problem; }
    void send(String to) { channel.deliver(to, "ALERT: " + problem.toUpperCase()); }
}
class WeeklyReport extends Notification {
    private final int orders; private final long revenue;
    WeeklyReport(Channel c, int orders, long revenue) { super(c); this.orders = orders; this.revenue = revenue; }
    void send(String to) { channel.deliver(to, "Weekly report: " + orders + " orders, revenue Rs " + revenue / 100 + ". Have a great week ahead!"); }
}

public class Demo {
    public static void main(String[] args) {
        new Alert(new SlackChannel(), "payment service p99 above 2s").send("oncall");
        new Alert(new SmsChannel(), "database CPU at 95 percent").send("+91-90000-00000");
        new WeeklyReport(new EmailChannel(), 1240, 98_76_500).send("ceo@example.com");
        new WeeklyReport(new SmsChannel(), 1240, 98_76_500).send("+91-90000-00000");
    }
}
