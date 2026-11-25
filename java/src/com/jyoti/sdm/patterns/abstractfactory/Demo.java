package com.jyoti.sdm.patterns.abstractfactory;

/* A FAMILY of products that must be used together: payment + invoice + tax for one country. */
interface PaymentProcessor { String pay(long amount); }
interface InvoiceFormatter { String format(long amount, long tax); }
interface TaxPolicy { long tax(long amount); }

/** The abstract factory: one method per product in the family. */
interface RegionFactory {
    PaymentProcessor payments();
    InvoiceFormatter invoices();
    TaxPolicy tax();
}

/* India family */
class UpiProcessor implements PaymentProcessor { public String pay(long a) { return "UPI collect for INR " + a / 100.0; } }
class GstInvoice implements InvoiceFormatter { public String format(long a, long t) { return "GST INVOICE: amount " + a / 100.0 + " + GST " + t / 100.0; } }
class GstPolicy implements TaxPolicy { public long tax(long a) { return a * 18 / 100; } }
class IndiaFactory implements RegionFactory {
    public PaymentProcessor payments() { return new UpiProcessor(); }
    public InvoiceFormatter invoices() { return new GstInvoice(); }
    public TaxPolicy tax() { return new GstPolicy(); }
}

/* Europe family */
class SepaProcessor implements PaymentProcessor { public String pay(long a) { return "SEPA debit for EUR " + a / 100.0; } }
class VatInvoice implements InvoiceFormatter { public String format(long a, long t) { return "VAT INVOICE: net " + a / 100.0 + " VAT " + t / 100.0; } }
class VatPolicy implements TaxPolicy { public long tax(long a) { return a * 20 / 100; } }
class EuropeFactory implements RegionFactory {
    public PaymentProcessor payments() { return new SepaProcessor(); }
    public InvoiceFormatter invoices() { return new VatInvoice(); }
    public TaxPolicy tax() { return new VatPolicy(); }
}

/** Client code works with ANY family and can never mix UPI with a VAT invoice by mistake. */
class Checkout {
    private final RegionFactory f;
    Checkout(RegionFactory f) { this.f = f; }
    void run(long amount) {
        long tax = f.tax().tax(amount);
        System.out.println("  " + f.payments().pay(amount + tax));
        System.out.println("  " + f.invoices().format(amount, tax));
    }
}

public class Demo {
    public static void main(String[] args) {
        for (String region : new String[]{"IN", "EU"}) {
            RegionFactory factory = region.equals("IN") ? new IndiaFactory() : new EuropeFactory();   // chosen once, at startup
            System.out.println("Region " + region + ":");
            new Checkout(factory).run(100_000);
        }
    }
}
