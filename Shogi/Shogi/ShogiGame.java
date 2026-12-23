package Shogi;

import java.util.Scanner;

import Shogi.pieces.ShogiPiece;

public class ShogiGame {

    private final ShogiSession session = new ShogiSession();
    private Scanner scanner;

    private Player currentPlayer(SfenCodec.State state) {
        return state.next() == Color.BLACK ? state.sente() : state.gote();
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

        while (!session.isFinished()) {
            SfenCodec.State state = session.snapshot();
            Player currentPlayer = currentPlayer(state);
            displayGameState(state, currentPlayer);

            System.out.print(currentPlayer.getName() + "'s turn: ");
            if (!scanner.hasNextLine()) {
                break;
            }
            String input = scanner.nextLine().trim();

            if (input.equalsIgnoreCase("quit")) {
                System.out.println("Game ended.");
                break;
            }

            if (input.equalsIgnoreCase("resign")) {
                System.out.println(currentPlayer.getName() + " resigns!");
                Player opponent = state.next() == Color.BLACK ? state.gote() : state.sente();
                System.out.println(opponent.getName() + " wins!");
                session.finish(opponent.getColor(), common.SessionOutcome.Reason.RESIGNATION);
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
                        finishTurn();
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
                        finishTurn();
                    }

                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }

        scanner.close();
        String recordPath = System.getProperty("games.record.path");
        if (recordPath != null) try {
            ShogiRecord.save(java.nio.file.Path.of(recordPath), session);
        } catch (java.io.IOException ex) {
            System.err.println("Cannot save game: " + ex.getMessage());
        }

    }

    private void displayGameState(SfenCodec.State state, Player currentPlayer) {
        System.out.println("\n" + state.board().display());
        System.out.println("\n" + currentPlayer.getName() + " (" + currentPlayer.getColor() + ")");
        System.out.println("In hand: " + currentPlayer.getHandDisplay());
    }

    private boolean makeMove(Position from, Position to) {
        Board board = session.snapshot().board();
        if (!board.isLegalMove(from, to, session.nextPlayer())) {
            return false;
        }
        ShogiPiece piece = board.getPiece(from);
        boolean promote = board.canPromoteMove(from, to) && shouldPromote(board, piece, from, to);
        return session.submit(new ShogiSession.Play(session.nextPlayer(), from, to, promote)) == ShogiSession.Result.ACCEPTED;
    }

    private boolean dropPiece(String pieceCode, Position pos) {
        return session.submit(new ShogiSession.Drop(session.nextPlayer(), pieceCode, pos)) == ShogiSession.Result.ACCEPTED;
    }

    private boolean shouldPromote(Board board, ShogiPiece piece, Position from, Position to) {
        if (board.requiresPromotion(from, to)) {
            System.out.println("Piece must promote!");
            return true;
        }

        // For optional promotion (entering or moving within promotion zone)
        System.out.print("Promote " + piece.getSymbol() + "? (y/n): ");
        String response = scanner.hasNextLine() ? scanner.nextLine().toLowerCase() : "n";
        return response.equals("y") || response.equals("yes");
    }

    private void finishTurn() {
        if (session.isFinished()) {
            System.out.println("Game ended: " + session.outcome());
        }
    }

    public static void main(String[] args) {
        ShogiGame game = new ShogiGame();
        game.start();
    }
}
