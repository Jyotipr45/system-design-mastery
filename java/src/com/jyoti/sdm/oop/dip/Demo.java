package com.jyoti.sdm.oop.dip;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/* BAD: high level policy (UserService) depends on a low level detail (MySQL class). */
class MySqlDatabase {
    void insert(String table, String value) { System.out.println("  MySQL INSERT INTO " + table + " " + value); }
}
class UserServiceBad {
    private final MySqlDatabase db = new MySqlDatabase();   // hard-wired, untestable, cannot swap
    void register(String email) { db.insert("users", email); }
}

/* GOOD: both depend on an abstraction OWNED by the high level module. */
record User(String id, String email) {}

interface UserRepository {                    // abstraction, written from the service's point of view
    void save(User u);
    Optional<User> findByEmail(String email);
}

class UserService {
    private final UserRepository repo;        // depends on the interface
    private final IdGenerator ids;
    UserService(UserRepository repo, IdGenerator ids) {   // dependencies are INJECTED (constructor injection)
        this.repo = repo; this.ids = ids;
    }
    User register(String email) {
        if (repo.findByEmail(email).isPresent()) throw new IllegalStateException("email already registered");
        User u = new User(ids.next(), email);
        repo.save(u);
        return u;
    }
}

interface IdGenerator { String next(); }
class SequentialIds implements IdGenerator { private int n; public String next() { return "U" + (++n); } }

/* Low level details implement the abstraction. */
class InMemoryUserRepository implements UserRepository {
    private final Map<String, User> byEmail = new HashMap<>();
    public void save(User u) { byEmail.put(u.email(), u); }
    public Optional<User> findByEmail(String e) { return Optional.ofNullable(byEmail.get(e)); }
}
class LoggingUserRepository implements UserRepository {     // a decorator, swapped in without touching UserService
    private final UserRepository inner;
    LoggingUserRepository(UserRepository inner) { this.inner = inner; }
    public void save(User u) { System.out.println("  saving " + u); inner.save(u); }
    public Optional<User> findByEmail(String e) { return inner.findByEmail(e); }
}

public class Demo {
    public static void main(String[] args) {
        new UserServiceBad().register("old@example.com");

        // "Composition root": the only place that knows concrete classes. Spring does this for you.
        UserService service = new UserService(new LoggingUserRepository(new InMemoryUserRepository()), new SequentialIds());
        service.register("asha@example.com");
        try { service.register("asha@example.com"); }
        catch (IllegalStateException e) { System.out.println("  rejected: " + e.getMessage()); }
    }
}
