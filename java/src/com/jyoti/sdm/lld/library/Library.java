package com.jyoti.sdm.lld.library;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/** Book = the TITLE (metadata). BookCopy = a physical item with a barcode. The most important modelling decision here. */
record Book(String isbn, String title, String author) {}

enum CopyStatus { AVAILABLE, LOANED, RESERVED, LOST }

class BookCopy {
    final String barcode; final Book book; CopyStatus status = CopyStatus.AVAILABLE; String reservedFor;
    BookCopy(String barcode, Book book) { this.barcode = barcode; this.book = book; }
}

enum MemberType {
    STUDENT(3, 14), FACULTY(10, 30);
    final int maxLoans, loanDays;
    MemberType(int maxLoans, int loanDays) { this.maxLoans = maxLoans; this.loanDays = loanDays; }
}
record Member(String id, String name, MemberType type) {}

record Loan(String id, BookCopy copy, Member member, Instant issuedAt, Instant dueAt) {}

/** Strategy for fines. */
interface FinePolicy { long fine(Duration overdue, MemberType type); }

public class Library {
    private final Map<String, Book> books = new HashMap<>();
    private final Map<String, List<BookCopy>> copiesByIsbn = new HashMap<>();
    private final Map<String, Member> members = new HashMap<>();
    private final Map<String, Loan> activeLoansByBarcode = new HashMap<>();
    private final Map<String, Queue<String>> reservations = new HashMap<>();   // isbn -> FIFO of member ids
    private final List<Consumer<String>> listeners = new CopyOnWriteArrayList<>(); // Observer: notifications
    private final FinePolicy finePolicy;
    private final Clock clock;
    private int seq;

    public Library(FinePolicy p, Clock clock) { this.finePolicy = p; this.clock = clock; }

    public void onEvent(Consumer<String> l) { listeners.add(l); }
    private void emit(String e) { listeners.forEach(l -> l.accept(e)); }

    public synchronized void addBook(Book b, int copies) {
        books.put(b.isbn(), b);
        List<BookCopy> list = copiesByIsbn.computeIfAbsent(b.isbn(), k -> new ArrayList<>());
        for (int i = 0; i < copies; i++) list.add(new BookCopy(b.isbn() + "-" + (list.size() + 1), b));
    }
    public synchronized void addMember(Member m) { members.put(m.id(), m); }

    public synchronized List<Book> searchByTitle(String q) {
        return books.values().stream().filter(b -> b.title().toLowerCase().contains(q.toLowerCase())).toList();
    }

    public synchronized Loan checkout(String memberId, String isbn) {
        Member m = member(memberId);
        long current = activeLoansByBarcode.values().stream().filter(l -> l.member().id().equals(memberId)).count();
        if (current >= m.type().maxLoans) throw new IllegalStateException(m.name() + " reached the loan limit of " + m.type().maxLoans);
        // A copy reserved FOR this member wins; otherwise any available copy.
        Optional<BookCopy> copy = copies(isbn).stream().filter(c -> c.status == CopyStatus.RESERVED && memberId.equals(c.reservedFor)).findFirst()
            .or(() -> copies(isbn).stream().filter(c -> c.status == CopyStatus.AVAILABLE).findFirst());
        BookCopy c = copy.orElseThrow(() -> new IllegalStateException("no copy available, please reserve"));
        c.status = CopyStatus.LOANED; c.reservedFor = null;
        Instant now = clock.instant();
        Loan loan = new Loan("L" + (++seq), c, m, now, now.plus(m.type().loanDays, ChronoUnit.DAYS));
        activeLoansByBarcode.put(c.barcode, loan);
        return loan;
    }

    /** Returns the fine (0 if on time). Hands the copy to the next reservation, if any. */
    public synchronized long returnCopy(String barcode) {
        Loan loan = activeLoansByBarcode.remove(barcode);
        if (loan == null) throw new IllegalArgumentException("copy " + barcode + " is not on loan");
        Instant now = clock.instant();
        long fine = now.isAfter(loan.dueAt()) ? finePolicy.fine(Duration.between(loan.dueAt(), now), loan.member().type()) : 0;
        BookCopy c = loan.copy();
        Queue<String> q = reservations.getOrDefault(c.book.isbn(), new ArrayDeque<>());
        String next = q.poll();
        if (next != null) { c.status = CopyStatus.RESERVED; c.reservedFor = next; emit("notify " + members.get(next).name() + ": '" + c.book.title() + "' is ready for pickup"); }
        else c.status = CopyStatus.AVAILABLE;
        return fine;
    }

    public synchronized void reserve(String memberId, String isbn) {
        member(memberId);
        if (copies(isbn).stream().anyMatch(c -> c.status == CopyStatus.AVAILABLE)) throw new IllegalStateException("a copy is available, just borrow it");
        Queue<String> q = reservations.computeIfAbsent(isbn, k -> new ArrayDeque<>());
        if (q.contains(memberId)) throw new IllegalStateException("already reserved");
        q.add(memberId);
    }

    private Member member(String id) { Member m = members.get(id); if (m == null) throw new IllegalArgumentException("no member " + id); return m; }
    private List<BookCopy> copies(String isbn) { List<BookCopy> l = copiesByIsbn.get(isbn); if (l == null) throw new IllegalArgumentException("no book " + isbn); return l; }
}
