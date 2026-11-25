package com.jyoti.sdm.lld.snakeladder;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Strategy for the dice so games are testable (fixed sequence) and extensible (two dice). */
interface Dice { int roll(); }
class RandomDice implements Dice {
    private final Random r; private final int count;
    RandomDice(long seed, int count) { r = new Random(seed); this.count = count; }
    public int roll() { int s = 0; for (int i = 0; i < count; i++) s += 1 + r.nextInt(6); return s; }
}
class FixedDice implements Dice {
    private final Deque<Integer> seq;
    FixedDice(List<Integer> s) { seq = new ArrayDeque<>(s); }
    public int roll() { return seq.removeFirst(); }
}

record Player(String name) {}

/** Snakes and ladders are both just "jumps" from one cell to another. One map, no class hierarchy needed. */
class Board {
    final int size;
    private final Map<Integer, Integer> jumps = new HashMap<>();
    Board(int size) { this.size = size; }
    void addSnake(int head, int tail) { if (tail >= head) throw new IllegalArgumentException("snake must go down"); add(head, tail); }
    void addLadder(int bottom, int top) { if (top <= bottom) throw new IllegalArgumentException("ladder must go up"); add(bottom, top); }
    private void add(int from, int to) {
        if (from <= 1 || from >= size || to < 1 || to > size) throw new IllegalArgumentException("jump out of range");
        if (jumps.containsKey(from) || jumps.containsKey(to)) throw new IllegalArgumentException("jumps cannot start or end on another jump: " + from);
        jumps.put(from, to);
    }
    int resolve(int cell) { return jumps.getOrDefault(cell, cell); }
    String describe(int from, int to) { return to > from ? "ladder up to " + to : "bitten by snake down to " + to; }
}

public class SnakeAndLadder {
    private final Board board;
    private final Deque<Player> turns;
    private final Map<Player, Integer> position = new HashMap<>();
    private final Dice dice;
    private Player winner;

    SnakeAndLadder(Board b, List<Player> players, Dice dice) {
        this.board = b; this.dice = dice; this.turns = new ArrayDeque<>(players);
        players.forEach(p -> position.put(p, 0));
    }

    /** Plays one turn and returns a description. Rule: you must land exactly on the last cell. Rolling 6 gives another turn. */
    String playTurn() {
        if (winner != null) throw new IllegalStateException(winner.name() + " already won");
        Player p = turns.pollFirst();
        int roll = dice.roll(), from = position.get(p), to = from + roll;
        String msg;
        if (to > board.size) { msg = p.name() + " rolls " + roll + " but needs exactly " + (board.size - from) + ", stays at " + from; to = from; }
        else {
            int landed = board.resolve(to);
            msg = p.name() + " rolls " + roll + ": " + from + " -> " + to + (landed != to ? " (" + board.describe(to, landed) + ")" : "");
            to = landed;
        }
        position.put(p, to);
        if (to == board.size) { winner = p; return msg + "  WINS!"; }
        if (roll == 6) turns.addFirst(p); else turns.addLast(p);
        return msg;
    }
    Player winner() { return winner; }
}
