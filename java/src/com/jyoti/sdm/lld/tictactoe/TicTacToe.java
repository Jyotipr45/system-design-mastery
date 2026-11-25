package com.jyoti.sdm.lld.tictactoe;

import java.util.List;

enum Mark { X, O }
enum GameStatus { IN_PROGRESS, X_WON, O_WON, DRAW }

record Player(String name, Mark mark) {}

/** Strategy for choosing a move: humans read input; bots compute. */
interface MoveStrategy { int[] nextMove(Board board, Mark me); }

class Board {
    final int n;
    private final Mark[][] cells;
    // O(1) win detection: +1 for X, -1 for O on each row, column and both diagonals.
    private final int[] rows, cols;
    private int diag, anti, filled;

    Board(int n) { this.n = n; cells = new Mark[n][n]; rows = new int[n]; cols = new int[n]; }

    boolean isFree(int r, int c) { return r >= 0 && c >= 0 && r < n && c < n && cells[r][c] == null; }

    /** Places a mark and returns true if this move wins. */
    boolean place(int r, int c, Mark m) {
        if (!isFree(r, c)) throw new IllegalArgumentException("cell " + r + "," + c + " is not available");
        cells[r][c] = m;
        filled++;
        int d = m == Mark.X ? 1 : -1;
        rows[r] += d; cols[c] += d;
        if (r == c) diag += d;
        if (r + c == n - 1) anti += d;
        return Math.abs(rows[r]) == n || Math.abs(cols[c]) == n || Math.abs(diag) == n || Math.abs(anti) == n;
    }
    boolean full() { return filled == n * n; }
    Mark at(int r, int c) { return cells[r][c]; }
    @Override public String toString() {
        StringBuilder sb = new StringBuilder();
        for (Mark[] row : cells) { for (Mark m : row) sb.append(m == null ? '.' : m.name().charAt(0)).append(' '); sb.append('\n'); }
        return sb.toString();
    }
}

public class TicTacToe {
    private final Board board;
    private final List<Player> players;
    private final java.util.Map<Mark, MoveStrategy> strategies;
    private int turn = 0;
    private GameStatus status = GameStatus.IN_PROGRESS;

    public TicTacToe(int n, List<Player> players, java.util.Map<Mark, MoveStrategy> strategies) {
        this.board = new Board(n); this.players = players; this.strategies = strategies;
    }

    public GameStatus move(int r, int c) {
        if (status != GameStatus.IN_PROGRESS) throw new IllegalStateException("game over: " + status);
        Player p = players.get(turn % players.size());
        boolean won = board.place(r, c, p.mark());
        if (won) status = p.mark() == Mark.X ? GameStatus.X_WON : GameStatus.O_WON;
        else if (board.full()) status = GameStatus.DRAW;
        turn++;
        return status;
    }

    public GameStatus playOut() {
        while (status == GameStatus.IN_PROGRESS) {
            Player p = players.get(turn % players.size());
            int[] mv = strategies.get(p.mark()).nextMove(board, p.mark());
            move(mv[0], mv[1]);
        }
        return status;
    }
    Board board() { return board; }
    GameStatus status() { return status; }
}
