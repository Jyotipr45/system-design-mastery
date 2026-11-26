package com.jyoti.sdm.lld.library;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

public class Demo {
    static class TestClock extends Clock {
        Instant now = Instant.parse("2026-11-01T10:00:00Z");
        public ZoneId getZone() { return ZoneId.of("UTC"); }
        public Clock withZone(ZoneId z) { return this; }
        public Instant instant() { return now; }
    }
    public static void main(String[] args) {
        TestClock clock = new TestClock();
        FinePolicy perDay = (overdue, type) -> Math.max(1, overdue.toDays()) * (type == MemberType.STUDENT ? 500 : 1000);
        Library lib = new Library(perDay, clock);
        lib.onEvent(e -> System.out.println("  [event] " + e));
        lib.addBook(new Book("978-1449373320", "Designing Data-Intensive Applications", "Kleppmann"), 1);
        lib.addBook(new Book("978-0134685991", "Effective Java", "Bloch"), 5);
        lib.addMember(new Member("m1", "Asha", MemberType.STUDENT));
        lib.addMember(new Member("m2", "Ravi", MemberType.FACULTY));

        System.out.println("search 'data': " + lib.searchByTitle("data"));
        Loan l1 = lib.checkout("m1", "978-1449373320");
        System.out.println("Asha borrowed " + l1.copy().barcode + " due " + l1.dueAt());
        try { lib.checkout("m2", "978-1449373320"); } catch (IllegalStateException e) { System.out.println("Ravi: " + e.getMessage()); }
        lib.reserve("m2", "978-1449373320");

        clock.now = clock.now.plus(Duration.ofDays(17));                    // 3 days late
        long finePaise = lib.returnCopy(l1.copy().barcode);   // call ONCE: returning has side effects
        System.out.println("Asha returns late, fine = " + String.format("Rs. %,d.%02d", finePaise / 100, finePaise % 100));
        Loan l2 = lib.checkout("m2", "978-1449373320");
        System.out.println("Ravi got the reserved copy " + l2.copy().barcode);

        lib.checkout("m1", "978-0134685991"); lib.checkout("m1", "978-0134685991"); lib.checkout("m1", "978-0134685991");
        try { lib.checkout("m1", "978-0134685991"); } catch (IllegalStateException e) { System.out.println("Asha: " + e.getMessage()); }
    }
}
