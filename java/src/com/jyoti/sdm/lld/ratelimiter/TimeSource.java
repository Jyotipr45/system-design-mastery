package com.jyoti.sdm.lld.ratelimiter;

/** Injected time in nanoseconds so tests can control it. */
public interface TimeSource {
    long nanos();
    static TimeSource system() { return System::nanoTime; }
}
