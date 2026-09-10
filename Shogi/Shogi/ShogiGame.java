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

    public ShogiGame() {
        initializeGame();
    }

    private void initializeGame() {
        board = new Board();
        sente = new Player("Sente", Color.BLACK);
        gote = new Player("Gote", Color.WHITE);
        currentPlayer = sente;
        gameOver = false;
        board.setupInitialPosition();
    }

    public void start() {
        Scanner scanner = new Scanner(System.in);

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
            String input = scanner.nextLine().trim();

            if (input.equalsIgnoreCase("quit")) {
                System.out.println("Game ended.");
                break;
            }

            if (input.equalsIgnoreCase("resign")) {
                System.out.println(currentPlayer.getName() + " resigns!");
                System.out.println(getOpponent(currentPlayer).getName() + " wins!");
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

                    if (dropPiece(pieceCode, dropPos)) {
                        switchPlayer();
                    }
                } else {
                    // Handle normal move
                    String[] parts = input.split("\\s+");
                    if (parts.length != 2) {
                        System.out.println("Invalid move format. Use: a7 a6");
                        continue;
                    }

                    Position from = new Position(parts[0]);
                    Position to = new Position(parts[1]);

                    if (makeMove(from, to)) {
                        // Check for checkmate
                        if (isCheckmate(getOpponent(currentPlayer).getColor())) {
                            displayGameState();
                            System.out.println("CHECKMATE! " + currentPlayer.getName() + " wins!");
                            gameOver = true;
                        } else {
                            switchPlayer();
                        }
                    }
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }

        scanner.close();
    }

    private void displayGameState() {
        System.out.println("\n" + board.display());
        System.out.println("\n" + currentPlayer.getName() + " (" + currentPlayer.getColor() + ")");
        System.out.println("Captured pieces: " + currentPlayer.getCapturedPiecesDisplay());
        System.out.println("In hand: " + currentPlayer.getHandDisplay());
    }

    private boolean makeMove(Position from, Position to) {
        ShogiPiece piece = board.getPiece(from);

        if (piece == null) {
            System.out.println("No piece at " + from);
            return false;
        }

        if (piece.getColor() != currentPlayer.getColor()) {
            System.out.println("That's not your piece!");
            return false;
        }

        // Check if move is valid
        if (!piece.isValidMove(from, to, board)) {
            System.out.println("Invalid move for " + piece.getSymbol());
            return false;
        }

        // Check destination is not occupied by own piece
        ShogiPiece targetPiece = board.getPiece(to);
        if (targetPiece != null) {
            if (targetPiece.getColor() == currentPlayer.getColor()) {
                System.out.println("Cannot capture your own piece!");
                return false;
            }

            // Capture the piece and add to hand
            ShogiPiece captured = board.capturePiece(to);
            captured.setPromoted(false); // Reset promotion status
            currentPlayer.addToHand(captured);
        }

        // Move the piece
        board.movePiece(from, to);

        // Check for promotion - only if piece can promote and is/enters promotion zone
        if (piece.canPromote(from, to) && board.isInPromotionZone(to, piece.getColor())) {
            if (shouldPromote(piece, from, to)) {
                piece.promote();
            }
        }

        return true;
    }

    private boolean dropPiece(String pieceCode, Position pos) {
        // Get piece from hand
        ShogiPiece piece = currentPlayer.getFromHand(pieceCode);
        if (piece == null) {
            System.out.println("Don't have that piece in hand!");
            return false;
        }

        // Check if square is empty
        if (!board.isEmpty(pos)) {
            System.out.println("Square " + pos + " is occupied!");
            return false;
        }

        // Check drop restrictions
        if (!isValidDrop(piece, pos)) {
            System.out.println("Invalid drop!");
            return false;
        }

        // Drop the piece
        piece.setColor(currentPlayer.getColor());
        board.placePiece(pos, piece);
        currentPlayer.removeFromHand(pieceCode);

        return true;
    }

    private boolean isValidDrop(ShogiPiece piece, Position pos) {
        // Pawn drop restrictions
        if (piece instanceof Pawn) {
            // Cannot drop pawn on last rank
            if ((currentPlayer.getColor() == Color.BLACK && pos.getRow() == 0) ||
                    (currentPlayer.getColor() == Color.WHITE && pos.getRow() == 8)) {
                return false;
            }

            // Cannot drop pawn in a file where you already have an unpromoted pawn
            for (int row = 0; row < 9; row++) {
                ShogiPiece p = board.getPiece(new Position(row, pos.getCol()));
                if (p instanceof Pawn && p.getColor() == currentPlayer.getColor() && !p.isPromoted()) {
                    return false;
                }
            }

            // Cannot drop pawn to give immediate checkmate (simplified)
            // In a full implementation, we'd check for this
        }

        // Cannot drop piece where it cannot move
        if (piece instanceof Lance || piece instanceof Knight) {
            if ((currentPlayer.getColor() == Color.BLACK && pos.getRow() == 0) ||
                    (currentPlayer.getColor() == Color.WHITE && pos.getRow() == 8)) {
                return false;
            }
        }

        if (piece instanceof Knight) {
            if ((currentPlayer.getColor() == Color.BLACK && pos.getRow() <= 1) ||
                    (currentPlayer.getColor() == Color.WHITE && pos.getRow() >= 7)) {
                return false;
            }
        }

        return true;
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
        Scanner scanner = new Scanner(System.in);
        try {
            String response = scanner.nextLine().toLowerCase();
            return response.equals("y") || response.equals("yes");
        } finally {
            // Don't close System.in scanner as it will be reused
        }
    }

    private boolean isCheckmate(Color color) {
        // Simplified checkmate detection
        // In a full implementation, we'd check all possible moves
        return false;
    }

    private void switchPlayer() {
        currentPlayer = (currentPlayer == sente) ? gote : sente;
    }

    private Player getOpponent(Player player) {
        return (player == sente) ? gote : sente;
    }

    public static void main(String[] args) {
        ShogiGame game = new ShogiGame();
        game.start();
    }
}