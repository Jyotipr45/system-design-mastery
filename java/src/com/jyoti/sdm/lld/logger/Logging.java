package com.jyoti.sdm.lld.logger;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

enum Level { TRACE, DEBUG, INFO, WARN, ERROR; boolean atLeast(Level l) { return ordinal() >= l.ordinal(); } }

record LogRecord(Instant time, Level level, String logger, String thread, String message, Throwable error, Map<String, String> context) {}

/** Strategy: how a record becomes text. */
interface Formatter { String format(LogRecord r); }
class PatternFormatter implements Formatter {
    public String format(LogRecord r) {
        return r.time() + " " + String.format("%-5s", r.level()) + " [" + r.thread() + "] " + r.logger() + (r.context().isEmpty() ? "" : " " + r.context()) + " - " + r.message()
            + (r.error() != null ? " | " + r.error().getClass().getSimpleName() + ": " + r.error().getMessage() : "");
    }
}
class JsonFormatter implements Formatter {
    public String format(LogRecord r) {
        return "{\"ts\":\"" + r.time() + "\",\"level\":\"" + r.level() + "\",\"logger\":\"" + r.logger() + "\",\"msg\":\"" + r.message().replace("\"", "\\\"") + "\",\"ctx\":\"" + r.context() + "\"}";
    }
}

/** Observer-style sinks. Each appender has its own threshold and formatter. */
interface Appender { void append(LogRecord r); }
class ConsoleAppender implements Appender {
    private final Formatter f; private final Level min;
    ConsoleAppender(Formatter f, Level min) { this.f = f; this.min = min; }
    public void append(LogRecord r) { if (r.level().atLeast(min)) System.out.println("  " + f.format(r)); }
}
class MemoryAppender implements Appender {                          // stands in for a file / network appender
    final List<String> lines = new CopyOnWriteArrayList<>(); private final Formatter f; private final Level min;
    MemoryAppender(Formatter f, Level min) { this.f = f; this.min = min; }
    public void append(LogRecord r) { if (r.level().atLeast(min)) lines.add(f.format(r)); }
}

/** Decorator: makes any appender asynchronous via a bounded queue. Never blocks the app; drops and counts when full. */
class AsyncAppender implements Appender, AutoCloseable {
    private final BlockingQueue<LogRecord> q = new ArrayBlockingQueue<>(1024);
    private final Appender inner; private final Thread worker; private volatile boolean open = true;
    final AtomicLong dropped = new AtomicLong();
    AsyncAppender(Appender inner) {
        this.inner = inner;
        worker = new Thread(() -> {
            while (open || !q.isEmpty()) {
                try { LogRecord r = q.poll(50, TimeUnit.MILLISECONDS); if (r != null) inner.append(r); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); return; }
            }
        }, "async-log-writer");
        worker.setDaemon(true); worker.start();
    }
    public void append(LogRecord r) { if (!q.offer(r)) dropped.incrementAndGet(); }
    public void close() throws InterruptedException { open = false; worker.join(2000); }
}

/** A named logger. Loggers form a hierarchy by dots; records go to the logger's appenders and then to its parent's (Chain of Responsibility). */
class Logger {
    final String name; final Logger parent; volatile Level level; final List<Appender> appenders = new CopyOnWriteArrayList<>();
    Logger(String name, Logger parent, Level level) { this.name = name; this.parent = parent; this.level = level; }

    void trace(String m) { log(Level.TRACE, m, null); }
    void debug(String m) { log(Level.DEBUG, m, null); }
    void info(String m) { log(Level.INFO, m, null); }
    void warn(String m) { log(Level.WARN, m, null); }
    void error(String m, Throwable t) { log(Level.ERROR, m, t); }

    void log(Level l, String msg, Throwable t) {
        if (!l.atLeast(effectiveLevel())) return;                 // cheap early exit: no record is even built
        LogRecord r = new LogRecord(Instant.now(), l, name, Thread.currentThread().getName(), msg, t, Mdc.copy());
        for (Logger lg = this; lg != null; lg = lg.parent) lg.appenders.forEach(a -> a.append(r));
    }
    Level effectiveLevel() { return level != null ? level : parent.effectiveLevel(); }
}

/** Mapped Diagnostic Context: per-thread key/values (request id, user id) added to every record. */
final class Mdc {
    private static final ThreadLocal<Map<String, String>> CTX = ThreadLocal.withInitial(java.util.TreeMap::new);
    static void put(String k, String v) { CTX.get().put(k, v); }
    static void clear() { CTX.remove(); }                         // ALWAYS clear in thread pools
    static Map<String, String> copy() { return Map.copyOf(CTX.get()); }
}

/** Factory + registry. One root per process: the classic place for a Singleton. */
final class LoggerFactory {
    private static final LoggerFactory INSTANCE = new LoggerFactory();
    private final Map<String, Logger> loggers = new ConcurrentHashMap<>();
    private final Logger root = new Logger("ROOT", null, Level.INFO);
    private LoggerFactory() { }
    static LoggerFactory get() { return INSTANCE; }
    Logger root() { return root; }
    Logger getLogger(String name) {
        return loggers.computeIfAbsent(name, n -> {
            int dot = n.lastIndexOf('.');
            Logger parent = dot < 0 ? root : getLogger(n.substring(0, dot));
            return new Logger(n, parent, null);                    // null level = inherit from parent
        });
    }
    List<String> names() { return new ArrayList<>(loggers.keySet()); }
}
