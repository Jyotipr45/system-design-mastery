package com.jyoti.sdm.lld.stackoverflow;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

class User {
    final String id, name; int reputation = 1;
    User(String id, String name) { this.id = id; this.name = name; }
    @Override public String toString() { return name + "(" + reputation + ")"; }
}

/** Questions and answers share voting and comments: a small abstract base is justified here. */
abstract class Post {
    final String id; final User author; final String body; final Instant createdAt = Instant.now();
    final Map<String, Integer> votes = new ConcurrentHashMap<>();       // voterId -> +1 / -1 (one vote per user)
    final List<String> comments = new CopyOnWriteArrayList<>();
    Post(String id, User author, String body) { this.id = id; this.author = author; this.body = body; }
    int score() { return votes.values().stream().mapToInt(Integer::intValue).sum(); }
}
class Question extends Post {
    final String title; final Set<String> tags; final List<Answer> answers = new CopyOnWriteArrayList<>();
    volatile Answer accepted;
    Question(String id, User a, String title, String body, Set<String> tags) { super(id, a, body); this.title = title; this.tags = tags; }
}
class Answer extends Post {
    final Question question;
    Answer(String id, User a, Question q, String body) { super(id, a, body); this.question = q; }
}

enum VoteType { UP, DOWN }
/** Reputation rules in one place (Strategy-friendly). */
final class ReputationPolicy {
    static int forVote(Post p, VoteType t) { return t == VoteType.UP ? (p instanceof Question ? 5 : 10) : -2; }
    static final int ACCEPTED = 15, DOWNVOTE_COST_TO_VOTER = -1, MIN_REP_TO_DOWNVOTE = 125;
    /** Like the real site, reputation never drops below 1. */
    static void adjust(User u, int delta) { u.reputation = Math.max(1, u.reputation + delta); }
}

record Event(String type, String userId, String text) {}

public class StackOverflow {
    private final Map<String, User> users = new ConcurrentHashMap<>();
    private final Map<String, Question> questions = new ConcurrentHashMap<>();
    private final Map<String, Post> posts = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> tagIndex = new ConcurrentHashMap<>();         // tag -> question ids
    private final List<Consumer<Event>> listeners = new CopyOnWriteArrayList<>();
    private int seq;

    public void subscribe(Consumer<Event> l) { listeners.add(l); }
    private void emit(Event e) { listeners.forEach(l -> l.accept(e)); }

    public User register(String name) { User u = new User("U" + next(), name); users.put(u.id, u); return u; }

    public Question ask(User u, String title, String body, Set<String> tags) {
        if (tags.isEmpty() || tags.size() > 5) throw new IllegalArgumentException("1 to 5 tags required");
        Question q = new Question("Q" + next(), u, title, body, Set.copyOf(tags));
        questions.put(q.id, q); posts.put(q.id, q);
        tags.forEach(t -> tagIndex.computeIfAbsent(t.toLowerCase(), k -> ConcurrentHashMap.newKeySet()).add(q.id));
        return q;
    }

    public Answer answer(User u, String questionId, String body) {
        Question q = questions.get(questionId);
        Answer a = new Answer("A" + next(), u, q, body);
        q.answers.add(a); posts.put(a.id, a);
        emit(new Event("NEW_ANSWER", q.author.id, u.name + " answered '" + q.title + "'"));
        return a;
    }

    /** One vote per user per post; changing a vote reverses the old reputation effect first. */
    public synchronized void vote(User voter, String postId, VoteType t) {
        Post p = posts.get(postId);
        if (p.author == voter) throw new IllegalArgumentException("cannot vote on your own post");
        if (t == VoteType.DOWN && voter.reputation < ReputationPolicy.MIN_REP_TO_DOWNVOTE) throw new IllegalStateException("need " + ReputationPolicy.MIN_REP_TO_DOWNVOTE + " reputation to downvote");
        Integer prev = p.votes.put(voter.id, t == VoteType.UP ? 1 : -1);
        if (prev != null) {
            VoteType old = prev == 1 ? VoteType.UP : VoteType.DOWN;
            if (old == t) return;                                        // same vote again: no-op
            ReputationPolicy.adjust(p.author, -(ReputationPolicy.forVote(p, old)));
        }
        ReputationPolicy.adjust(p.author, ReputationPolicy.forVote(p, t));
        if (t == VoteType.DOWN && p instanceof Answer) ReputationPolicy.adjust(voter, ReputationPolicy.DOWNVOTE_COST_TO_VOTER);
    }

    public synchronized void accept(User asker, String answerId) {
        Answer a = (Answer) posts.get(answerId);
        if (a.question.author != asker) throw new IllegalStateException("only the asker can accept");
        if (a.question.accepted != null) ReputationPolicy.adjust(a.question.accepted.author, -(ReputationPolicy.ACCEPTED));   // switching accepted answer
        a.question.accepted = a;
        ReputationPolicy.adjust(a.author, ReputationPolicy.ACCEPTED);
        emit(new Event("ACCEPTED", a.author.id, "your answer was accepted"));
    }

    public List<Question> byTag(String tag) {
        return tagIndex.getOrDefault(tag.toLowerCase(), Set.of()).stream().map(questions::get).sorted(Comparator.comparingInt(Question::score).reversed()).toList();
    }

    /** Naive keyword search; production would use an inverted index (Elasticsearch). */
    public List<Question> search(String text) {
        Set<String> words = new HashSet<>(List.of(text.toLowerCase().split("\\s+")));
        return questions.values().stream().filter(q -> words.stream().allMatch(w -> (q.title + " " + q.body).toLowerCase().contains(w))).toList();
    }

    public List<Answer> answersRanked(String questionId) {
        Question q = questions.get(questionId);
        List<Answer> l = new ArrayList<>(q.answers);
        l.sort(Comparator.comparing((Answer a) -> a != q.accepted).thenComparing(Comparator.comparingInt(Answer::score).reversed()));
        return l;
    }
    private synchronized int next() { return ++seq; }
}
