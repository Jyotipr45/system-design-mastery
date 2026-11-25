package com.jyoti.sdm.lld.ratelimiter;

/** Strategy interface: every algorithm answers one question for one key (user, IP, API key). */
public interface RateLimiter {
    boolean allow(String key);
    String name();
}
