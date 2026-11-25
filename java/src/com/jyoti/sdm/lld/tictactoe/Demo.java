package com.jyoti.sdm.lld.tictactoe;

import java.util.List;
import java.util.Map;

public class Demo {
    /** Simple bot: win if possible, else block, else centre, else first free. */
    static MoveStrategy smartBot() {
        return (b, me) -> {
            Mark other = me == Mark.X ? Mark.O : Mark.X;
            for (Mark target : new Mark[]{me, other})
                for (int r = 0; r < b.n; r++) for (int c = 0; c < b.n; c++)
                    if (b.isFree(r, c) && wouldWin(b, r, c, target)) return new int[]{r, c};
            if (b.isFree(b.n / 2, b.n / 2)) return new int[]{b.n / 2, b.n / 2};
            for (int r = 0; r < b.n; r++) for (int c = 0; c < b.n; c++) if (b.isFree(r, c)) return new int[]{r, c};
            throw new IllegalStateException("no moves");
        };
    }
    static boolean wouldWin(Board b, int r, int c, Mark m) {
        boolean row = true, col = true, d = r == c, a = r + c == b.n - 1;
        for (int i = 0; i < b.n; i++) {
            if (i != c && b.at(r, i) != m) row = false;
            if (i != r && b.at(i, c) != m) col = false;
            if (d && i != r && b.at(i, i) != m) d = false;
            if (a && i != r && b.at(i, b.n - 1 - i) != m) a = false;
        }
        return row || col || d || a;
    }

    public static void main(String[] args) {
        List<Player> ps = List.of(new Player("Asha", Mark.X), new Player("Ravi", Mark.O));
        TicTacToe g = new TicTacToe(3, ps, Map.of());
        int[][] moves = {{0, 0}, {1, 1}, {0, 1}, {2, 2}, {0, 2}};
        for (int[] m : moves) System.out.println("move " + m[0] + "," + m[1] + " -> " + g.move(m[0], m[1]));
        System.out.print(g.board());
        try { g.move(2, 0); } catch (IllegalStateException e) { System.out.println("rejected: " + e.getMessage()); }

        TicTacToe bots = new TicTacToe(3, ps, Map.of(Mark.X, smartBot(), Mark.O, smartBot()));
        System.out.println("simple bot vs simple bot: " + bots.playOut());
        System.out.print(bots.board());

        TicTacToe big = new TicTacToe(5, ps, Map.of(Mark.X, smartBot(), Mark.O, smartBot()));
        System.out.println("5x5 bot game: " + big.playOut());
    }
}
