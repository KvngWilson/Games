package Shogi;

import Shogi.pieces.*;
import java.util.Scanner;
import java.util.ArrayList;
import java.util.List;

public class ShogiGame {
    private Board board;
    private Player sente; // First player (black pieces)
    private Player gote; // Second player (white pieces)
    private Player currentPlayer;
    private boolean gameOver;
    private ShogiSession session;
    private Scanner scanner;

    public ShogiGame() {
        initializeGame();
    }

    private void initializeGame() {
        board = new Board();
        sente = new Player("Sente", Color.BLACK);
        gote = new Player("Gote", Color.WHITE);
        currentPlayer = sente;
        gameOver = false;
        session = new ShogiSession(board,sente,gote,null);
    }

    public void start() {
        scanner = new Scanner(System.in);

        System.out.println("=======================");
        System.out.println("   JAVA SHOGI GAME");
        System.out.println("=======================");
        System.out.println("Commands:");
        System.out.println("  move: a7 a6  (from to)");
        System.out.println("  drop: P* a4  (piece*drop_square)");
        System.out.println("  resign");
        System.out.println("  quit");
        System.out.println("=======================\n");

        while (!gameOver) {
            displayGameState();

            System.out.print(currentPlayer.getName() + "'s turn: ");
            if (!scanner.hasNextLine()) break;
            String input = scanner.nextLine().trim();

            if (input.equalsIgnoreCase("quit")) {
                System.out.println("Game ended.");
                break;
            }

            if (input.equalsIgnoreCase("resign")) {
                System.out.println(currentPlayer.getName() + " resigns!");
                System.out.println(getOpponent(currentPlayer).getName() + " wins!");
                session.finish(getOpponent(currentPlayer).getColor(),common.SessionOutcome.Reason.RESIGNATION);
                break;
            }

            try {
                if (input.contains("*")) {
                    // Handle piece drop
                    String[] parts = input.split("\\s+");
                    if (parts.length != 2) {
                        System.out.println("Invalid drop format. Use: P* a4");
                        continue;
                    }

                    String pieceCode = parts[0].replace("*", "");
                    Position dropPos = new Position(parts[1]);

                    if (dropPiece(pieceCode, dropPos)) finishTurn();

                } else {
                    // Handle normal move
                    String[] parts = input.split("\\s+");
                    if (parts.length != 2) {
                        System.out.println("Invalid move format. Use: a7 a6");
                        continue;
                    }

                    Position from = new Position(parts[0]);
                    Position to = new Position(parts[1]);

                    if (makeMove(from,to)) finishTurn();

                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }

        scanner.close();
        String recordPath=System.getProperty("games.record.path");
        if(recordPath!=null) try { ShogiRecord.save(java.nio.file.Path.of(recordPath),session); }
        catch(java.io.IOException ex) { System.err.println("Cannot save game: "+ex.getMessage()); }

    }

    private void displayGameState() {
        System.out.println("\n" + board.display());
        System.out.println("\n" + currentPlayer.getName() + " (" + currentPlayer.getColor() + ")");
        System.out.println("Captured pieces: " + currentPlayer.getCapturedPiecesDisplay());
        System.out.println("In hand: " + currentPlayer.getHandDisplay());
    }

    private boolean makeMove(Position from, Position to) {
        if (!board.isLegalMove(from,to,currentPlayer.getColor())) return false;
        ShogiPiece piece = board.getPiece(from);
        boolean promote = board.canPromoteMove(from,to) && shouldPromote(piece,from,to);
        return session.submit(new ShogiSession.Play(currentPlayer.getColor(),from,to,promote))==ShogiSession.Result.ACCEPTED;
    }

    private boolean dropPiece(String pieceCode, Position pos) {
        return session.submit(new ShogiSession.Drop(currentPlayer.getColor(),pieceCode,pos))==ShogiSession.Result.ACCEPTED;
    }

    private boolean isValidDrop(ShogiPiece piece, Position pos) {
        return board.isLegalDrop(piece, pos, currentPlayer.getColor());
    }

    private boolean shouldPromote(ShogiPiece piece, Position from, Position to) {
        // Auto-promote pieces that must promote (would be unable to move)
        if (piece instanceof Pawn || piece instanceof Lance) {
            if ((piece.getColor() == Color.BLACK && to.getRow() == 0) ||
                    (piece.getColor() == Color.WHITE && to.getRow() == 8)) {
                System.out.println("Piece must promote!");
                return true;
            }
        }

        if (piece instanceof Knight) {
            if ((piece.getColor() == Color.BLACK && to.getRow() <= 1) ||
                    (piece.getColor() == Color.WHITE && to.getRow() >= 7)) {
                System.out.println("Piece must promote!");
                return true;
            }
        }

        // For optional promotion (entering or moving within promotion zone)
        System.out.print("Promote " + piece.getSymbol() + "? (y/n): ");
        String response = scanner.hasNextLine() ? scanner.nextLine().toLowerCase() : "n";
        return response.equals("y") || response.equals("yes");
    }

    private boolean isCheckmate(Color color) {
        return board.isInCheck(color) && !board.hasLegalMoves(color == Color.BLACK ? sente : gote);
    }

    private void finishTurn() {
        currentPlayer = session.nextPlayer()==Color.BLACK ? sente : gote;
        if (session.isFinished()) {
            gameOver=true;
            System.out.println("Game ended: "+session.outcome());
        }
    }

    private Player getOpponent(Player player) {
        return (player == sente) ? gote : sente;
    }

    public static void main(String[] args) {
        ShogiGame game = new ShogiGame();
        game.start();
    }
}