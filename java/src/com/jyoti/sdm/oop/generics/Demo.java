package com.jyoti.sdm.oop.generics;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Generic entity contract: every entity exposes its ID type. */
interface Entity<ID> { ID id(); }

/** A generic repository: write once, reuse for every entity type, with full type safety. */
interface Repository<T extends Entity<ID>, ID> {
    T save(T entity);
    Optional<T> findById(ID id);
    List<T> findAll();
}

class InMemoryRepository<T extends Entity<ID>, ID> implements Repository<T, ID> {
    private final Map<ID, T> store = new HashMap<>();
    public T save(T e) { store.put(e.id(), e); return e; }
    public Optional<T> findById(ID id) { return Optional.ofNullable(store.get(id)); }
    public List<T> findAll() { return new ArrayList<>(store.values()); }
}

record Product(Long id, String name, long pricePaise) implements Entity<Long> {}  // 99_900 paise = Rs. 999
record Customer(String id, String name) implements Entity<String> {}

class Utils {
    /** Bounded type: T must be Comparable to itself, so we can call compareTo. */
    static <T extends Comparable<T>> T max(List<T> xs) {
        T best = xs.get(0);
        for (T x : xs) if (x.compareTo(best) > 0) best = x;
        return best;
    }

    /** PECS: Producer Extends. We only READ numbers out of src, so accept any subtype list. */
    static double sum(Collection<? extends Number> src) {
        double s = 0;
        for (Number n : src) s += n.doubleValue();
        return s;
    }

    /** PECS: Consumer Super. We only WRITE Integers into dst, so accept List<Integer>, List<Number>, List<Object>. */
    static void fillWithOneToN(Collection<? super Integer> dst, int n) {
        for (int i = 1; i <= n; i++) dst.add(i);
    }
}

public class Demo {
    public static void main(String[] args) {
        Repository<Product, Long> products = new InMemoryRepository<>();
        products.save(new Product(1L, "Keyboard", 3_49_900));
        products.save(new Product(2L, "Mouse", 99_900));
        System.out.println("product 2 = " + products.findById(2L).orElseThrow());

        Repository<Customer, String> customers = new InMemoryRepository<>();
        customers.save(new Customer("C-1", "Asha"));
        System.out.println("customers = " + customers.findAll());
        // products.save(new Customer("C-2", "x"));   <- compile error: type safety for free

        System.out.println("max = " + Utils.max(List.of(4, 11, 7)) + ", max string = " + Utils.max(List.of("pear", "apple", "zebra")));
        System.out.println("sum of ints = " + Utils.sum(List.of(1, 2, 3)) + ", sum of doubles = " + Utils.sum(List.of(1.5, 2.5)));
        List<Number> nums = new ArrayList<>();
        Utils.fillWithOneToN(nums, 4);
        System.out.println("filled List<Number> = " + nums);
    }
}
