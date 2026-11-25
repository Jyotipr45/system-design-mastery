package com.jyoti.sdm.lld.stackoverflow;

import java.util.Set;

public class Demo {
    public static void main(String[] args) {
        StackOverflow so = new StackOverflow();
        so.subscribe(e -> System.out.println("  [notify " + e.userId() + "] " + e.text()));
        User asha = so.register("asha"), ravi = so.register("ravi"), meera = so.register("meera"), mod = so.register("mod");
        mod.reputation = 500;

        Question q = so.ask(asha, "Why is my HashMap not thread-safe?", "Two threads put at the same time and entries vanish", Set.of("java", "concurrency"));
        Answer a1 = so.answer(ravi, q.id, "Use ConcurrentHashMap; HashMap has no synchronization.");
        Answer a2 = so.answer(meera, q.id, "Wrap it with Collections.synchronizedMap or use ConcurrentHashMap, and avoid check-then-act.");

        so.vote(asha, a2.id, VoteType.UP); so.vote(mod, a2.id, VoteType.UP); so.vote(mod, a1.id, VoteType.UP);
        so.vote(mod, q.id, VoteType.UP);
        so.vote(mod, a1.id, VoteType.DOWN);                               // vote change: reverses the earlier upvote
        try { so.vote(ravi, a2.id, VoteType.DOWN); } catch (IllegalStateException e) { System.out.println("rejected: " + e.getMessage()); }
        try { so.vote(asha, q.id, VoteType.UP); } catch (IllegalArgumentException e) { System.out.println("rejected: " + e.getMessage()); }
        so.accept(asha, a2.id);

        System.out.println("reputation: " + asha + " " + ravi + " " + meera + " " + mod);
        System.out.println("answers ranked: " + so.answersRanked(q.id).stream().map(a -> a.author.name + "[score " + a.score() + (a == q.accepted ? ", accepted" : "") + "]").toList());
        System.out.println("tag 'java': " + so.byTag("java").stream().map(x -> x.title).toList());
        System.out.println("search 'hashmap threads': " + so.search("hashmap threads").size() + " result(s)");
    }
}
