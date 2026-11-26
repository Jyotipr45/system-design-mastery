package com.jyoti.sdm.patterns.enterprise;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

/* ================= Repository: a collection-like interface over storage ================= */
record Customer(long id, String name, String tier) {}

interface CustomerRepository {
    Customer save(Customer c);
    Optional<Customer> findById(long id);
}
class InMemoryCustomerRepository implements CustomerRepository {
    private final Map<Long, Customer> rows = new HashMap<>();
    public Customer save(Customer c) { rows.put(c.id(), c); return c; }
    public Optional<Customer> findById(long id) { return Optional.ofNullable(rows.get(id)); }
}

/* ================= Null Object: a do-nothing implementation instead of null checks ================= */
interface DiscountPolicy { long discount(long amount); }
class GoldDiscount implements DiscountPolicy { public long discount(long a) { return a / 10; } }
final class NoDiscount implements DiscountPolicy {          // the null object
    static final NoDiscount INSTANCE = new NoDiscount();
    private NoDiscount() { }
    public long discount(long a) { return 0; }
}

/* ================= Service using DI (constructor injection) ================= */
class PricingService {
    private final CustomerRepository customers;
    private final Map<String, DiscountPolicy> policies;
    PricingService(CustomerRepository customers, Map<String, DiscountPolicy> policies) { this.customers = customers; this.policies = policies; }
    long finalPrice(long customerId, long amount) {
        Customer c = customers.findById(customerId).orElseThrow(() -> new IllegalArgumentException("no customer " + customerId));
        DiscountPolicy p = policies.getOrDefault(c.tier(), NoDiscount.INSTANCE);   // never null, no if-check needed
        return amount - p.discount(amount);
    }
}

/* ================= A tiny DI container, to see what Spring does under the hood ================= */
class MiniContainer {
    private final Map<Class<?>, Supplier<?>> providers = new HashMap<>();
    private final Map<Class<?>, Object> singletons = new HashMap<>();
    <T> void bind(Class<T> type, Supplier<? extends T> provider) { providers.put(type, provider); }
    @SuppressWarnings("unchecked")
    <T> T get(Class<T> type) {                              // singleton scope: create once, reuse
        return (T) singletons.computeIfAbsent(type, t -> {
            Supplier<?> p = providers.get(t);
            if (p == null) throw new IllegalStateException("no binding for " + t.getSimpleName());
            return p.get();
        });
    }
}

public class Demo {
    public static void main(String[] args) {
        MiniContainer ctx = new MiniContainer();
        AtomicLong created = new AtomicLong();
        ctx.bind(CustomerRepository.class, () -> { created.incrementAndGet(); return new InMemoryCustomerRepository(); });
        ctx.bind(PricingService.class, () -> new PricingService(ctx.get(CustomerRepository.class), Map.of("GOLD", new GoldDiscount())));

        CustomerRepository repo = ctx.get(CustomerRepository.class);
        repo.save(new Customer(1, "Asha", "GOLD"));
        repo.save(new Customer(2, "Ravi", "SILVER"));                 // no SILVER policy -> Null Object

        PricingService pricing = ctx.get(PricingService.class);
        // Amounts here are whole rupees: 10_000 = Rs. 10,000 (underscore = digit separator)
        System.out.println("Asha (GOLD) pays Rs. " + String.format("%,d", pricing.finalPrice(1, 10_000)) + " for a Rs. 10,000 cart");
        System.out.println("Ravi (SILVER, no policy) pays Rs. " + String.format("%,d", pricing.finalPrice(2, 10_000)) + " for a Rs. 10,000 cart");
        System.out.println("repository instances created = " + created.get() + " (singleton scope)");
    }
}
