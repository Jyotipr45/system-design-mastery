package com.jyoti.sdm.lld.logger;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class Demo {
    public static void main(String[] args) throws Exception {
        LoggerFactory f = LoggerFactory.get();
        f.root().appenders.add(new ConsoleAppender(new PatternFormatter(), Level.INFO));
        MemoryAppender json = new MemoryAppender(new JsonFormatter(), Level.WARN);
        AsyncAppender async = new AsyncAppender(json);
        f.root().appenders.add(async);

        Logger payments = f.getLogger("com.shop.payments");
        Logger orders = f.getLogger("com.shop.orders");
        f.getLogger("com.shop").level = Level.DEBUG;               // parent level is inherited by both

        Mdc.put("requestId", "req-42"); Mdc.put("user", "asha");
        orders.debug("debug is visible because com.shop is at DEBUG... but the console appender filters below INFO");
        orders.info("order O-1 created");
        payments.warn("gateway latency 1800ms");
        payments.error("charge failed", new IllegalStateException("card declined"));
        Mdc.clear();
        payments.trace("never printed, below DEBUG, and never even built");

        ExecutorService pool = Executors.newFixedThreadPool(4);
        for (int i = 0; i < 4; i++) { int n = i; pool.submit(() -> { Mdc.put("worker", "w" + n); orders.warn("retrying job " + n); Mdc.clear(); }); }
        pool.shutdown(); pool.awaitTermination(2, TimeUnit.SECONDS);
        async.close();
        System.out.println("JSON sink received " + json.lines.size() + " WARN+ records asynchronously, dropped " + async.dropped.get());
        System.out.println("  e.g. " + json.lines.get(0));
        System.out.println("logger hierarchy: " + f.names());
    }
}
