package com.jyoti.sdm.lld.snakeladder;

import java.util.List;

public class Demo {
    public static void main(String[] args) {
        Board b = new Board(30);
        b.addLadder(3, 22); b.addLadder(5, 8); b.addLadder(11, 26); b.addLadder(20, 29);
        b.addSnake(27, 1); b.addSnake(21, 9); b.addSnake(17, 4); b.addSnake(19, 7);

        SnakeAndLadder g = new SnakeAndLadder(b, List.of(new Player("Asha"), new Player("Ravi")), new FixedDice(List.of(3, 6, 2, 1, 6, 4, 5, 2, 3, 4, 6, 1, 1)));
        while (g.winner() == null) System.out.println("  " + g.playTurn());

        try { b.addSnake(10, 15); } catch (IllegalArgumentException e) { System.out.println("rejected: " + e.getMessage()); }

        SnakeAndLadder random = new SnakeAndLadder(b, List.of(new Player("P1"), new Player("P2"), new Player("P3")), new RandomDice(42, 1));
        int turns = 0;
        while (random.winner() == null && turns++ < 10_000) random.playTurn();
        System.out.println("random game with seed 42: " + random.winner().name() + " won after " + turns + " turns");
    }
}
