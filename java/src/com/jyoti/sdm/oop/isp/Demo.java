package com.jyoti.sdm.oop.isp;

/* BAD: one fat interface forces every implementer to support everything. */
interface MultiFunctionDevice {
    void print(String doc);
    void scan(String doc);
    void fax(String doc);
}
class CheapPrinter implements MultiFunctionDevice {
    public void print(String doc) { System.out.println("  printing " + doc); }
    public void scan(String doc) { throw new UnsupportedOperationException("no scanner"); }   // forced junk
    public void fax(String doc) { throw new UnsupportedOperationException("no fax"); }
}

/* GOOD: small role interfaces. Clients depend only on what they use. */
interface Printer { void print(String doc); }
interface Scanner { String scan(String doc); }
interface Fax { void fax(String doc, String number); }

class BasicPrinter implements Printer {
    public void print(String doc) { System.out.println("  basic printing " + doc); }
}
class OfficeMachine implements Printer, Scanner, Fax {
    public void print(String doc) { System.out.println("  office printing " + doc); }
    public String scan(String doc) { return "scan(" + doc + ")"; }
    public void fax(String doc, String n) { System.out.println("  faxing " + doc + " to " + n); }
}

class PayslipService {                       // only needs printing
    private final Printer printer;
    PayslipService(Printer p) { printer = p; }
    void printPayslip(String emp) { printer.print("payslip-" + emp); }
}

public class Demo {
    public static void main(String[] args) {
        MultiFunctionDevice bad = new CheapPrinter();
        bad.print("report");
        try { bad.scan("report"); } catch (UnsupportedOperationException e) { System.out.println("  BAD: " + e.getMessage()); }

        new PayslipService(new BasicPrinter()).printPayslip("asha");
        OfficeMachine office = new OfficeMachine();
        new PayslipService(office).printPayslip("ravi");
        System.out.println("  " + office.scan("contract"));
        office.fax("contract", "+91-00000");
    }
}
