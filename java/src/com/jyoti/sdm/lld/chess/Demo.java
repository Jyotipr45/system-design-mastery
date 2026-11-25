package com.jyoti.sdm.lld.chess;

public class Demo {
    public static void main(String[] args) {
        Game g = new Game();
        System.out.println("legal opening moves for white: " + g.board().legalMoves(Color.WHITE).size());
        try { g.move("e7", "e5"); } catch (IllegalArgumentException e) { System.out.println("rejected: " + e.getMessage()); }
        try { g.move("a1", "a5"); } catch (IllegalArgumentException e) { System.out.println("rejected: " + e.getMessage() + " (rook is blocked by its own pawn)"); }

        // Scholar's mate
        String[][] moves = {{"e2", "e4"}, {"e7", "e5"}, {"f1", "c4"}, {"b8", "c6"}, {"d1", "h5"}, {"g8", "f6"}, {"h5", "f7"}};
        GameStatus s = null;
        for (String[] m : moves) { s = g.move(m[0], m[1]); System.out.println("  " + m[0] + "-" + m[1] + " -> " + s); }
        System.out.print(g.board().toString());
        System.out.println("history: " + g.history());
        if (s != GameStatus.CHECKMATE) throw new AssertionError("expected checkmate");
    }
}
