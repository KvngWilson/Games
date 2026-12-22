// GoGame.java - Main game class
package Go;

import java.util.Scanner;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.ArrayList;

public class GoGame {
    private Board board; // read-only presentation snapshot
    private GoSession session;
    private Player blackPlayer;
    private Player whitePlayer;
    private Player currentPlayer;
    private boolean gameOver;
    private Position lastMove;
    
    public GoGame(int boardSize) {
        initializeGame(boardSize);
    }
    
    private void initializeGame(int boardSize) {
        session = new GoSession(boardSize, Board.KoRule.valueOf(System.getProperty("games.go.ko","SIMPLE")),
            Board.ScoringRule.valueOf(System.getProperty("games.go.scoring","TERRITORY")), Double.parseDouble(System.getProperty("games.go.komi","6.5")));
        board = session.snapshot();
        blackPlayer = new Player("Black", Stone.BLACK);
        whitePlayer = new Player("White", Stone.WHITE);
        currentPlayer = blackPlayer; // Black moves first in Go
        gameOver = false;
        lastMove = null;
    }
    
    public void start() {
        start(new Scanner(System.in));
    }

    private void start(Scanner scanner) {
        System.out.println("====================");
        System.out.println("    JAVA GO GAME");
        System.out.println("====================");
        System.out.println("Commands:");
        System.out.println("  move: D4  (coordinates)");
        System.out.println("  pass: pass");
        System.out.println("  resign: resign");
        System.out.println("  quit: quit");
        System.out.println("====================\n");
        
        while (!gameOver) {
            displayGameState();
            
            System.out.print(currentPlayer.getName() + "'s turn: ");
            if (!scanner.hasNextLine()) break;
            String input = scanner.nextLine().trim().toUpperCase();
            
            if (input.equals("QUIT")) {
                System.out.println("Game ended.");
                break;
            }
            
            if (input.equals("RESIGN")) {
                System.out.println(currentPlayer.getName() + " resigns!");
                Player winner = (currentPlayer == blackPlayer) ? whitePlayer : blackPlayer;
                System.out.println(winner.getName() + " wins by resignation!");
                session.submit(new GoSession.Resign());
                gameOver = true;
                break;
            }
            
            if (session.phase() == GoSession.Phase.SCORING) {
                if (input.equals("ACCEPT")) session.submit(new GoSession.AcceptScore());
                else if (input.equals("RESUME")) session.submit(new GoSession.Resume());
                else if (input.startsWith("DEAD ")) {
                    try {
                        String square=input.substring(5).trim();
                        int col=square.charAt(0)-'A'; if (square.charAt(0)>'I') col--;
                        if (session.submit(new GoSession.MarkDead(new Position(Integer.parseInt(square.substring(1))-1,col))) != Board.MoveResult.OK)
                            System.out.println("Select an occupied intersection.");
                    } catch (RuntimeException ex) { System.out.println("Use DEAD D4."); }
                } else { System.out.println("Use DEAD D4, ACCEPT or RESUME."); continue; }
                switchPlayer();
                if (session.isFinished()) { endGame(); gameOver=true; }
                else if (session.phase()==GoSession.Phase.SCORING) System.out.println("Proposed score: "+session.score()+" Dead: "+session.deadStones());
                continue;
            }
            if (input.equals("PASS")) {
                System.out.println(currentPlayer.getName() + " passes.");
                session.submit(new GoSession.Pass());
                board = session.snapshot();
                
                if (session.isFinished()) {
                    endGame();
                    gameOver = true;
                } else {
                    switchPlayer();
                    if (session.phase()==GoSession.Phase.SCORING) System.out.println("Scoring: DEAD D4, ACCEPT or RESUME. Both players must accept.");
                }
                continue;
            }
            
            try {
                // Parse move input (e.g., "D4" or "4,4")
                Position movePos;
                if (input.matches("[A-HJ-T][1-9][0-9]?")) {
                    // Letter-number format (e.g., D4)
                    char colChar = input.charAt(0);
                    int col = colChar - 'A';
                    if (colChar > 'I') col--; // Skip I in Go coordinates
                    int row = Integer.parseInt(input.substring(1)) - 1;
                    movePos = new Position(row, col);
                } else if (input.matches("[0-9]+,[0-9]+")) {
                    // Row,col format
                    String[] parts = input.split(",");
                    int row = Integer.parseInt(parts[0]);
                    int col = Integer.parseInt(parts[1]);
                    movePos = new Position(row, col);
                } else {
                    System.out.println("Invalid format! Use: D4 or 3,3");
                    continue;
                }
                
                if (makeMove(movePos)) {
                    lastMove = movePos;
                    switchPlayer();
                }
                
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
        
        scanner.close();
        String recordPath=System.getProperty("games.record.path");
        if(recordPath!=null) try { GoRecord.save(java.nio.file.Path.of(recordPath),session); }
        catch(java.io.IOException ex) { System.err.println("Cannot save game: "+ex.getMessage()); }

    }
    
    private void displayGameState() {
        System.out.println("\n" + board.display());
        System.out.println("\n" + currentPlayer.getName() + "'s turn (" + 
                          currentPlayer.getStoneColor().getSymbol() + ")");
        System.out.println("Captures: Black " + board.getCaptures(Stone.BLACK) + 
                          " - White " + board.getCaptures(Stone.WHITE));
        System.out.println("Board size: " + board.getSize() + "x" + board.getSize());
        if (lastMove != null) {
            System.out.println("Last move: " + lastMove);
        }
    }
    
    private boolean makeMove(Position pos) {
        Board.MoveResult result = session.submit(new GoSession.Place(pos));
        if (result != Board.MoveResult.OK) {
            System.out.println("Illegal move: " + result);
            return false;
        }
        board = session.snapshot();
        System.out.println("Move played at " + pos);
        return true;
    }
    

    

    
    private void switchPlayer() {
        currentPlayer = session.nextPlayer() == Stone.BLACK ? blackPlayer : whitePlayer;
    }
    
    private void endGame() {
        System.out.println("\nBoth players passed. Game over!");
        
        Board.Score score = session.score();
        double blackScore=score.black(), whiteScore=score.white();
        System.out.println("Final score ("+session.scoringRule()+", komi "+session.komi()+"): "+score);
        if (blackScore > whiteScore) {
            System.out.println("\nBlack wins by " + (blackScore - whiteScore) + " points!");
        } else if (whiteScore > blackScore) {
            System.out.println("\nWhite wins by " + (whiteScore - blackScore) + " points!");
        } else {
            System.out.println("\nThe game is a tie!");
        }
    }
    
    private int countTerritory(Stone color) {
        return board.countTerritory(color);
    }
    
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        
        try {
            System.out.print("Enter board size (9, 13, or 19): ");
            if (!scanner.hasNextLine()) return;
            int size;
            try { size = Integer.parseInt(scanner.nextLine().trim()); } catch (NumberFormatException ex) { size = 9; }
            
            if (size != 9 && size != 13 && size != 19) {
                System.out.println("Invalid size! Using 9x9 board.");
                size = 9;
            }
            
            GoGame game = new GoGame(size);
            game.start(scanner);
        } finally {
            scanner.close();
        }
    }
}
