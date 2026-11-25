package com.jyoti.sdm.lld.chess;

import java.util.ArrayList;
import java.util.List;

class Board {
    private final Piece[][] grid = new Piece[8][8];

    static Board standard() {
        Board b = new Board();
        for (Color c : Color.values()) {
            int back = c == Color.WHITE ? 0 : 7, pawns = c == Color.WHITE ? 1 : 6;
            Piece[] row = {new Rook(c), new Knight(c), new Bishop(c), new Queen(c), new King(c), new Bishop(c), new Knight(c), new Rook(c)};
            for (int f = 0; f < 8; f++) { b.grid[f][back] = row[f]; b.grid[f][pawns] = new Pawn(c); }
        }
        return b;
    }

    Piece at(Pos p) { return grid[p.file()][p.rank()]; }
    void set(Pos p, Piece x) { grid[p.file()][p.rank()] = x; }

    /** Moves and returns the captured piece (for undo). */
    Piece move(Pos from, Pos to) { Piece cap = at(to); set(to, at(from)); set(from, null); return cap; }
    void undo(Pos from, Pos to, Piece captured) { set(from, at(to)); set(to, captured); }

    Pos kingOf(Color c) {
        for (int f = 0; f < 8; f++) for (int r = 0; r < 8; r++) { Piece p = grid[f][r]; if (p instanceof King && p.color == c) return new Pos(f, r); }
        throw new IllegalStateException("no king");
    }

    boolean attacked(Pos target, Color by) {
        for (int f = 0; f < 8; f++) for (int r = 0; r < 8; r++) {
            Piece p = grid[f][r];
            if (p != null && p.color == by && p.targets(this, new Pos(f, r)).contains(target)) return true;
        }
        return false;
    }

    /** Fully legal moves: pseudo-legal moves that don't leave your own king in check (try, test, undo). */
    List<Pos[]> legalMoves(Color c) {
        List<Pos[]> out = new ArrayList<>();
        for (int f = 0; f < 8; f++) for (int r = 0; r < 8; r++) {
            Piece p = grid[f][r];
            if (p == null || p.color != c) continue;
            Pos from = new Pos(f, r);
            for (Pos to : p.targets(this, from)) {
                Piece cap = move(from, to);
                if (!attacked(kingOf(c), c.opposite())) out.add(new Pos[]{from, to});
                undo(from, to, cap);
            }
        }
        return out;
    }

    @Override public String toString() {
        StringBuilder sb = new StringBuilder();
        for (int r = 7; r >= 0; r--) {
            sb.append("  ").append(r + 1).append(' ');
            for (int f = 0; f < 8; f++) sb.append(grid[f][r] == null ? '.' : grid[f][r].display()).append(' ');
            sb.append('\n');
        }
        return sb.append("    a b c d e f g h\n").toString();
    }
}
