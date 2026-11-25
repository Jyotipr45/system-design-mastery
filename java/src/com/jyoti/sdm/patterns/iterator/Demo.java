package com.jyoti.sdm.patterns.iterator;

import java.util.Iterator;
import java.util.NoSuchElementException;

/** A playlist stored in a circular buffer. Callers iterate without knowing the layout. */
class Playlist implements Iterable<String> {
    private final String[] songs;
    private int start = 0, size = 0;
    Playlist(int capacity) { songs = new String[capacity]; }
    void add(String s) {                                  // overwrites the oldest when full
        if (size < songs.length) { songs[(start + size) % songs.length] = s; size++; }
        else { songs[start] = s; start = (start + 1) % songs.length; }
    }
    @Override public Iterator<String> iterator() {
        return new Iterator<>() {
            private int i = 0;
            public boolean hasNext() { return i < size; }
            public String next() {
                if (!hasNext()) throw new NoSuchElementException();
                return songs[(start + i++) % songs.length];
            }
        };
    }
    /** A second traversal strategy over the same data. */
    Iterator<String> reverse() {
        return new Iterator<>() {
            private int i = size - 1;
            public boolean hasNext() { return i >= 0; }
            public String next() { if (!hasNext()) throw new NoSuchElementException(); return songs[(start + i--) % songs.length]; }
        };
    }
}

/** Lazy iterator: generates values on demand, can even be infinite. */
class Fibonacci implements Iterable<Long> {
    public Iterator<Long> iterator() {
        return new Iterator<>() {
            long a = 0, b = 1;
            public boolean hasNext() { return true; }
            public Long next() { long r = a; a = b; b = r + b; return r; }
        };
    }
}

public class Demo {
    public static void main(String[] args) {
        Playlist p = new Playlist(3);
        for (String s : new String[]{"song1", "song2", "song3", "song4"}) p.add(s);
        System.out.print("forward: ");
        for (String s : p) System.out.print(s + " ");         // for-each works because Playlist is Iterable
        System.out.print("\nreverse: ");
        Iterator<String> r = p.reverse();
        while (r.hasNext()) System.out.print(r.next() + " ");
        System.out.print("\nfirst 10 fibonacci: ");
        int n = 0;
        for (long f : new Fibonacci()) { if (n++ == 10) break; System.out.print(f + " "); }
        System.out.println();
    }
}
