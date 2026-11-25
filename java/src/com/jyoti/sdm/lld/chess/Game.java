package com.jyoti.sdm.lld.chess;

import java.util.ArrayList;
import java.util.List;

enum GameStatus { ACTIVE, CHECK, CHECKMATE, STALEMATE }

/** Game controls turns, validation and status. Pieces never know about turns. */
public class Game {
    private final Board board = Board.standard();
    private Color turn = Color.WHITE;
    private GameStatus status = GameStatus.ACTIVE;
    private final List<String> history = new ArrayList<>();

    public GameStatus move(String fromSq, String toSq) {
        if (status == GameStatus.CHECKMATE || status == GameStatus.STALEMATE) throw new IllegalStateException("game over: " + status);
        Pos from = Pos.of(fromSq), to = Pos.of(toSq);
        Piece p = board.at(from);
        if (p == null) throw new IllegalArgumentException("no piece on " + fromSq);
        if (p.color != turn) throw new IllegalArgumentException("it is " + turn + "'s turn");
        boolean legal = board.legalMoves(turn).stream().anyMatch(m -> m[0].equals(from) && m[1].equals(to));
        if (!legal) throw new IllegalArgumentException("illegal move " + fromSq + "-" + toSq);
        Piece captured = board.move(from, to);
        if (p instanceof Pawn && (to.rank() == 7 || to.rank() == 0)) board.set(to, new Queen(p.color));   // auto-promote
        history.add(p.display() + fromSq + (captured != null ? "x" : "-") + toSq);
        turn = turn.opposite();
        boolean inCheck = board.attacked(board.kingOf(turn), turn.opposite());
        boolean hasMoves = !board.legalMoves(turn).isEmpty();
        status = !hasMoves ? (inCheck ? GameStatus.CHECKMATE : GameStatus.STALEMATE) : (inCheck ? GameStatus.CHECK : GameStatus.ACTIVE);
        return status;
    }

    public Color turn() { return turn; }
    public List<String> history() { return List.copyOf(history); }
    Board board() { return board; }
}
