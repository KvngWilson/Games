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
    private final RepetitionTracker repetitions = new RepetitionTracker();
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
        board.setupInitialPosition();
        repetitions.record(board, sente, gote, Color.BLACK);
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
                        if (!board.hasLegalMoves(getOpponent(currentPlayer))) {
                            System.out.println(currentPlayer.getName() + " wins! Opponent has no legal move.");
                            gameOver = true;
                        } else switchPlayer();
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
                        if (!board.hasLegalMoves(getOpponent(currentPlayer))) {
                            displayGameState();
                            System.out.println(currentPlayer.getName() + " wins! Opponent has no legal move.");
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
        if (!board.isLegalMove(from, to, currentPlayer.getColor())) {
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
        if (!piece.isPromoted() && piece.canPromote(from, to)
                && (board.isInPromotionZone(from, piece.getColor()) || board.isInPromotionZone(to, piece.getColor()))) {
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
        String response = scanner.nextLine().toLowerCase();
        return response.equals("y") || response.equals("yes");
    }

    private boolean isCheckmate(Color color) {
        return board.isInCheck(color) && !board.hasLegalMoves(color == Color.BLACK ? sente : gote);
    }

    private void switchPlayer() {
        currentPlayer = (currentPlayer == sente) ? gote : sente;
        RepetitionTracker.Outcome repetition = repetitions.record(board, sente, gote, currentPlayer.getColor());
        if (repetition != RepetitionTracker.Outcome.ONGOING) {
            gameOver = true;
            String message = switch (repetition) {
                case DRAW -> "Draw by fourfold repetition";
                case BLACK_LOSES -> "Black loses by perpetual check";
                case WHITE_LOSES -> "White loses by perpetual check";
                default -> throw new IllegalStateException();
            };
            System.out.println(message);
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