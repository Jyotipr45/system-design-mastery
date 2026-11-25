# System Design Mastery

An interactive, self-paced course for **Low Level Design (LLD)** and **High Level Design (HLD)**: from classes and SOLID to designing YouTube, WhatsApp and Uber. Every lesson teaches **how to think** when you get the question, explains the concept from beginner to senior level, shows it with **animated, interactive visuals**, and includes **runnable Java 17 code**.

## What's inside

| Module | Lessons | Highlights |
|---|---|---|
| Start Here | 3 | The thinking framework for any LLD/HLD question, 8 week roadmap |
| OOP and Design Principles | 19 | Four pillars, relationships, SOLID, DRY/KISS/YAGNI, composition, immutability, generics, exceptions, UML |
| Concurrency for LLD | 5 | Threads and the memory model, locks, atomics, executors, producer-consumer, deadlocks |
| Design Patterns | 24 | All 14 core patterns + Prototype, Bridge, Flyweight, Template Method, Iterator, Mediator, Memento, Visitor, DI/Repository/Null Object |
| LLD Problems | 24 | Parking lot, vending machine, elevator, BookMyShow, Splitwise, rate limiter, LRU, notifications, payments, scheduler, games, library, ATM, hotel, car rental, logger, mini Kafka, KV store, meeting rooms, cart, wallet, Stack Overflow |
| HLD Concepts | 35 | Networking, estimation, scalability, CAP, consistency, load balancing, caching, CDN, databases, indexing, transactions, replication, sharding, consistent hashing, Kafka, rate limiting, API design, auth, discovery, leader election, locks, WebSockets, observability, resilience, sagas/outbox, microservices, probabilistic structures, geo, search, streaming, idempotency |
| HLD Problems | 28 | URL shortener, ID generator, rate limiter, notifications, KV store, cache, message queue, crawler, autocomplete, WhatsApp, Twitter, Instagram, YouTube, Netflix, Drive, Maps, Uber, food delivery, ticket booking, payments, leaderboard, logging, metrics, Airbnb, Yelp, stock exchange, ad clicks, email |
| Deep-Dive Questions | 23 | Cache down, stampede, cache/DB consistency, Kafka down, duplicates, idempotency, exactly-once, failover, replication lag, hot partitions/keys, retries, ordering, partial failures, live migration, millions of WebSockets, 10x traffic, slow dependencies, zero-downtime deploys, multi-region, p99 debugging, clock skew, backups |

**161 lessons**, **80 runnable Java demos**, interactive simulators (race conditions, parking lot, token bucket, LRU cache, consistent hashing ring, Bloom filter, availability and estimation calculators, CAP), animated architecture flows, sequence diagrams, state machines and UML class diagrams.

## Run it locally

Requirements: **Node.js 18+** and, for the Java demos, **JDK 17+** on your PATH.

```bash
npm install          # install website dependencies
npm run dev          # open http://localhost:5173
```

Build a static version:

```bash
npm run build && npm run preview
```

## Run the Java code

All code shown in the lessons is loaded directly from `java/src`, so what you read is exactly what compiles.

```bash
npm run java                     # list every demo
npm run java lld/parkinglot      # run one demo
npm run java hld/caching         # e.g. cache stampede with and without request coalescing
npm run java:all                 # compile and run every demo, prints PASS/FAIL
```

You can also open the `java/` folder in IntelliJ IDEA or VS Code and run any `Demo.java` with a debugger.

## How each lesson is structured

1. **TL;DR**: the 30 second answer
2. **Real life analogy**: the beginner-friendly picture
3. **How to think**: the questions to ask yourself when you get the problem
4. **Core explanation + visuals**: press play on the diagrams
5. **Code**: bad version first, then the good one, all runnable
6. **Go deeper** (expandable): internals, edge cases, senior-level nuance
7. **Interview Q&A and key takeaways**

Use **Ctrl K** to search, **Expand all** to open every deep-dive section, and **Mark complete** to track progress (saved in your browser).

## Project structure

```
src/
  content/<module>/<lesson>.mdx   lesson content (MDX)
  components/visuals/             interactive diagrams and simulators
  components/mdx/                 callouts, expandable sections, code viewers
  data/curriculum.ts              modules and lesson metadata
java/src/com/jyoti/sdm/
  oop/ concurrency/ patterns/     fundamentals
  lld/                            24 machine coding problems
  hld/                            distributed-systems building blocks
scripts/run-java.mjs              compile and run demos
```

## Tech stack

React 18, TypeScript, Vite, Tailwind CSS, Framer Motion, MDX, highlight.js, Java 17 (no external dependencies).
