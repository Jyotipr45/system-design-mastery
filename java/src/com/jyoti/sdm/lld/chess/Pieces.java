package com.jyoti.sdm.lld.chess;

import java.util.ArrayList;
import java.util.List;

enum Color { WHITE, BLACK; Color opposite() { return this == WHITE ? BLACK : WHITE; } }

record Pos(int file, int rank) {   // file 0..7 = a..h, rank 0..7 = 1..8
    boolean onBoard() { return file >= 0 && file < 8 && rank >= 0 && rank < 8; }
    Pos plus(int df, int dr) { return new Pos(file + df, rank + dr); }
    static Pos of(String s) { return new Pos(s.charAt(0) - 'a', s.charAt(1) - '1'); }
    @Override public String toString() { return "" + (char) ('a' + file) + (rank + 1); }
}

/** Each piece knows how IT moves (polymorphism). The board answers "what is on this square?". */
abstract class Piece {
    final Color color;
    Piece(Color c) { color = c; }
    abstract char symbol();
    /** Pseudo-legal targets: obeys movement rules and blocking, ignores "my king would be in check". */
    abstract List<Pos> targets(Board b, Pos from);

    /** Shared helper for sliding pieces (rook, bishop, queen). Template-ish reuse without deep hierarchies. */
    protected List<Pos> slide(Board b, Pos from, int[][] dirs) {
        List<Pos> out = new ArrayList<>();
        for (int[] d : dirs) {
            Pos p = from.plus(d[0], d[1]);
            while (p.onBoard()) {
                Piece q = b.at(p);
                if (q == null) out.add(p);
                else { if (q.color != color) out.add(p); break; }   // capture, then blocked
                p = p.plus(d[0], d[1]);
            }
        }
        return out;
    }
    protected List<Pos> jumps(Board b, Pos from, int[][] deltas) {
        List<Pos> out = new ArrayList<>();
        for (int[] d : deltas) {
            Pos p = from.plus(d[0], d[1]);
            if (p.onBoard() && (b.at(p) == null || b.at(p).color != color)) out.add(p);
        }
        return out;
    }
    char display() { return color == Color.WHITE ? Character.toUpperCase(symbol()) : symbol(); }
}

class King extends Piece {
    King(Color c) { super(c); }
    char symbol() { return 'k'; }
    List<Pos> targets(Board b, Pos f) { return jumps(b, f, new int[][]{{1,0},{-1,0},{0,1},{0,-1},{1,1},{1,-1},{-1,1},{-1,-1}}); }
}
class Queen extends Piece {
    Queen(Color c) { super(c); }
    char symbol() { return 'q'; }
    List<Pos> targets(Board b, Pos f) { return slide(b, f, new int[][]{{1,0},{-1,0},{0,1},{0,-1},{1,1},{1,-1},{-1,1},{-1,-1}}); }
}
class Rook extends Piece {
    Rook(Color c) { super(c); }
    char symbol() { return 'r'; }
    List<Pos> targets(Board b, Pos f) { return slide(b, f, new int[][]{{1,0},{-1,0},{0,1},{0,-1}}); }
}
class Bishop extends Piece {
    Bishop(Color c) { super(c); }
    char symbol() { return 'b'; }
    List<Pos> targets(Board b, Pos f) { return slide(b, f, new int[][]{{1,1},{1,-1},{-1,1},{-1,-1}}); }
}
class Knight extends Piece {
    Knight(Color c) { super(c); }
    char symbol() { return 'n'; }
    List<Pos> targets(Board b, Pos f) { return jumps(b, f, new int[][]{{1,2},{2,1},{2,-1},{1,-2},{-1,-2},{-2,-1},{-2,1},{-1,2}}); }
}
class Pawn extends Piece {
    Pawn(Color c) { super(c); }
    char symbol() { return 'p'; }
    List<Pos> targets(Board b, Pos f) {
        List<Pos> out = new ArrayList<>();
        int dir = color == Color.WHITE ? 1 : -1, startRank = color == Color.WHITE ? 1 : 6;
        Pos one = f.plus(0, dir);
        if (one.onBoard() && b.at(one) == null) {
            out.add(one);
            Pos two = f.plus(0, 2 * dir);
            if (f.rank() == startRank && b.at(two) == null) out.add(two);
        }
        for (int df : new int[]{-1, 1}) {
            Pos c = f.plus(df, dir);
            if (c.onBoard() && b.at(c) != null && b.at(c).color != color) out.add(c);
        }
        return out;
    }
}
