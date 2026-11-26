package com.jyoti.sdm.oop.srp;

import java.util.ArrayList;
import java.util.List;

/* ======================= BAD: one class, many reasons to change ======================= */
class InvoiceGodClass {
    private final List<long[]> lines = new ArrayList<>(); // {qty, unitPricePaise}
    void addLine(long qty, long price) { lines.add(new long[]{qty, price}); }

    long total() {                                   // reason 1: pricing / tax rules change
        long sum = lines.stream().mapToLong(l -> l[0] * l[1]).sum();
        return sum + sum * 18 / 100;
    }
    String toPdf() { return "%PDF invoice total=" + Demo.rs(total()); }     // reason 2: document format changes
    void saveToDb() { System.out.println("  INSERT INTO invoices ..."); }   // reason 3: storage changes
    void email(String to) { System.out.println("  SMTP to " + to); }        // reason 4: delivery changes
}

/* ======================= GOOD: one responsibility per class ======================= */
record LineItem(long qty, long unitPricePaise) { long amount() { return qty * unitPricePaise; } }

class Invoice {                                       // only knows invoice data
    private final String id;
    private final List<LineItem> items = new ArrayList<>();
    Invoice(String id) { this.id = id; }
    void add(LineItem li) { items.add(li); }
    List<LineItem> items() { return List.copyOf(items); }
    String id() { return id; }
}

class TaxCalculator {                                 // changes only when tax rules change
    private final int gstPercent;
    TaxCalculator(int gstPercent) { this.gstPercent = gstPercent; }
    long totalWithTax(Invoice inv) {
        long sub = inv.items().stream().mapToLong(LineItem::amount).sum();
        return sub + sub * gstPercent / 100;
    }
}

interface InvoiceFormatter { String format(Invoice inv, long total); }   // changes only when the format changes
class PlainTextFormatter implements InvoiceFormatter {
    public String format(Invoice inv, long total) { return "Invoice " + inv.id() + " total=" + Demo.rs(total); }
}

interface InvoiceRepository { void save(Invoice inv); }                  // changes only when storage changes
class InMemoryInvoiceRepository implements InvoiceRepository {
    final List<Invoice> saved = new ArrayList<>();
    public void save(Invoice inv) { saved.add(inv); System.out.println("  saved " + inv.id()); }
}

interface InvoiceSender { void send(String to, String body); }           // changes only when delivery changes
class ConsoleEmailSender implements InvoiceSender {
    public void send(String to, String body) { System.out.println("  email to " + to + ": " + body); }
}

/** Orchestrates the use case; contains no business rules of its own. */
class BillingService {
    private final TaxCalculator tax; private final InvoiceFormatter fmt;
    private final InvoiceRepository repo; private final InvoiceSender sender;
    BillingService(TaxCalculator t, InvoiceFormatter f, InvoiceRepository r, InvoiceSender s) { tax = t; fmt = f; repo = r; sender = s; }

    void bill(Invoice inv, String customerEmail) {
        long total = tax.totalWithTax(inv);
        repo.save(inv);
        sender.send(customerEmail, fmt.format(inv, total));
    }
}

// All amounts are in PAISE: 50_000 paise = Rs. 500. Both versions bill the SAME items so the totals match.
public class Demo {
    static String rs(long paise) { return String.format("Rs. %,d.%02d", paise / 100, paise % 100); }

    public static void main(String[] args) {
        System.out.println("BAD god class:");
        InvoiceGodClass bad = new InvoiceGodClass();
        bad.addLine(2, 50_000);   // 2 x Rs. 500
        bad.addLine(1, 20_000);   // 1 x Rs. 200  -> subtotal Rs. 1,200, +18% GST = Rs. 1,416
        System.out.println("  " + bad.toPdf());
        bad.saveToDb(); bad.email("a@b.com");

        System.out.println("GOOD separated responsibilities:");
        Invoice inv = new Invoice("INV-7");
        inv.add(new LineItem(2, 50_000));
        inv.add(new LineItem(1, 20_000));
        new BillingService(new TaxCalculator(18), new PlainTextFormatter(), new InMemoryInvoiceRepository(), new ConsoleEmailSender())
            .bill(inv, "asha@example.com");
    }
}
