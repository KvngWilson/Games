// GoGame.java - Main game class
package Go;

import java.util.Scanner;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.ArrayList;

public class GoGame {
    private Board board;
    private Player blackPlayer;
    private Player whitePlayer;
    private Player currentPlayer;
    private boolean gameOver;
    private Position lastMove;
    private Position koPoint; // For ko rule
    private int consecutivePasses;
    
    public GoGame(int boardSize) {
        initializeGame(boardSize);
    }
    
    private void initializeGame(int boardSize) {
        board = new Board(boardSize);
        blackPlayer = new Player("Black", Stone.BLACK);
        whitePlayer = new Player("White", Stone.WHITE);
        currentPlayer = blackPlayer; // Black moves first in Go
        gameOver = false;
        lastMove = null;
        koPoint = null;
        consecutivePasses = 0;
    }
    
    public void start() {
        Scanner scanner = new Scanner(System.in);
        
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
            String input = scanner.nextLine().trim().toUpperCase();
            
            if (input.equals("QUIT")) {
                System.out.println("Game ended.");
                break;
            }
            
            if (input.equals("RESIGN")) {
                System.out.println(currentPlayer.getName() + " resigns!");
                Player winner = (currentPlayer == blackPlayer) ? whitePlayer : blackPlayer;
                System.out.println(winner.getName() + " wins by resignation!");
                gameOver = true;
                break;
            }
            
            if (input.equals("PASS")) {
                System.out.println(currentPlayer.getName() + " passes.");
                consecutivePasses++;
                
                if (consecutivePasses >= 2) {
                    endGame();
                    gameOver = true;
                } else {
                    switchPlayer();
                }
                continue;
            }
            
            try {
                // Parse move input (e.g., "D4" or "4,4")
                Position movePos;
                if (input.matches("[A-T][1-9][0-9]?")) {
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
                    consecutivePasses = 0; // Reset passes on valid move
                    switchPlayer();
                }
                
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
        
        scanner.close();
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
        // Check if position is valid
        if (!board.isValidPosition(pos)) {
            System.out.println("Position " + pos + " is out of bounds!");
            return false;
        }
        
        // Check if position is empty
        if (!board.isEmpty(pos)) {
            System.out.println("Position " + pos + " is already occupied!");
            return false;
        }
        
        // Check for ko violation
        if (koPoint != null && pos.equals(koPoint)) {
            System.out.println("Ko violation! Cannot play at " + pos + " immediately after capture.");
            return false;
        }
        
        // Create a test board to check if move is legal
        Board testBoard = board.copy();
        testBoard.placeStone(pos, currentPlayer.getStoneColor());
        
        // Check for suicide (stone with no liberties)
        if (testBoard.getLiberties(pos).isEmpty()) {
            // Only legal if it captures opponent stones
            boolean captures = false;
            for (Position neighbor : board.getNeighbors(pos)) {
                if (board.getStoneAt(neighbor) == currentPlayer.getStoneColor().opposite()) {
                    Set<Position> group = testBoard.findGroup(neighbor);
                    if (testBoard.getGroupLiberties(group).isEmpty()) {
                        captures = true;
                        break;
                    }
                }
            }
            
            if (!captures) {
                System.out.println("Suicide move! Stone would have no liberties.");
                return false;
            }
        }
        
        // Apply the move to the real board
        board.placeStone(pos, currentPlayer.getStoneColor());
        
        // Check for and remove captured stones
        int capturesBefore = board.getCaptures(currentPlayer.getStoneColor());
        removeCapturedStones(currentPlayer.getStoneColor().opposite());
        int capturesAfter = board.getCaptures(currentPlayer.getStoneColor());
        
        // Set ko point if exactly one stone was captured and it's a ko situation
        if (capturesAfter - capturesBefore == 1) {
            // Check if this creates a ko position
            Set<Position> capturedGroup = findSingleCapturedStone(pos, currentPlayer.getStoneColor().opposite());
            if (capturedGroup != null && capturedGroup.size() == 1) {
                // This might be a ko, store the captured position
                koPoint = capturedGroup.iterator().next();
            } else {
                koPoint = null;
            }
        } else {
            koPoint = null;
        }
        
        System.out.println("Move played at " + pos);
        return true;
    }
    
    private void removeCapturedStones(Stone color) {
        Set<Position> allPositions = new HashSet<>();
        for (int i = 0; i < board.getSize(); i++) {
            for (int j = 0; j < board.getSize(); j++) {
                Position pos = new Position(i, j);
                if (board.getStoneAt(pos) == color) {
                    allPositions.add(pos);
                }
            }
        }
        
        while (!allPositions.isEmpty()) {
            Position start = allPositions.iterator().next();
            Set<Position> group = board.findGroup(start);
            Set<Position> liberties = board.getGroupLiberties(group);
            
            if (liberties.isEmpty()) {
                // Remove the group
                for (Position pos : group) {
                    board.removeStone(pos);
                    board.incrementCaptures(color.opposite());
                }
            }
            
            allPositions.removeAll(group);
        }
    }
    
    private Set<Position> findSingleCapturedStone(Position movePos, Stone color) {
        // Find if exactly one stone was captured by this move
        for (Position neighbor : board.getNeighbors(movePos)) {
            if (board.getStoneAt(neighbor) == color) {
                Set<Position> group = board.findGroup(neighbor);
                Set<Position> liberties = board.getGroupLiberties(group);
                if (liberties.isEmpty() && group.size() == 1) {
                    return group;
                }
            }
        }
        return null;
    }
    
    private void switchPlayer() {
        currentPlayer = (currentPlayer == blackPlayer) ? whitePlayer : blackPlayer;
    }
    
    private void endGame() {
        System.out.println("\nBoth players passed. Game over!");
        
        // Calculate territory (simplified)
        int blackTerritory = countTerritory(Stone.BLACK);
        int whiteTerritory = countTerritory(Stone.WHITE);
        
        double blackScore = blackTerritory + board.getCaptures(Stone.WHITE);
        double whiteScore = whiteTerritory + board.getCaptures(Stone.BLACK) + 6.5; // Komi
        
        System.out.println("\nFinal Score:");
        System.out.println("Black: " + blackScore + " (territory: " + blackTerritory + 
                          ", captures: " + board.getCaptures(Stone.WHITE) + ")");
        System.out.println("White: " + whiteScore + " (territory: " + whiteTerritory + 
                          ", captures: " + board.getCaptures(Stone.BLACK) + 
                          ", komi: 6.5)");
        
        if (blackScore > whiteScore) {
            System.out.println("\nBlack wins by " + (blackScore - whiteScore) + " points!");
        } else if (whiteScore > blackScore) {
            System.out.println("\nWhite wins by " + (whiteScore - blackScore) + " points!");
        } else {
            System.out.println("\nThe game is a tie!");
        }
    }
    
    private int countTerritory(Stone color) {
        // Simplified territory counting
        // In a real Go game, this is more complex (need to determine dead stones)
        int territory = 0;
        
        for (int i = 0; i < board.getSize(); i++) {
            for (int j = 0; j < board.getSize(); j++) {
                Position pos = new Position(i, j);
                if (board.isEmpty(pos)) {
                    // Check if the point is surrounded by stones of one color
                    boolean surroundedByBlack = true;
                    boolean surroundedByWhite = true;
                    
                    for (Position neighbor : board.getNeighbors(pos)) {
                        Stone neighborStone = board.getStoneAt(neighbor);
                        if (neighborStone != Stone.BLACK) surroundedByBlack = false;
                        if (neighborStone != Stone.WHITE) surroundedByWhite = false;
                    }
                    
                    if (surroundedByBlack && color == Stone.BLACK) territory++;
                    if (surroundedByWhite && color == Stone.WHITE) territory++;
                }
            }
        }
        
        return territory;
    }
    
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        
        try {
            System.out.print("Enter board size (9, 13, or 19): ");
            int size = scanner.nextInt();
            
            if (size != 9 && size != 13 && size != 19) {
                System.out.println("Invalid size! Using 9x9 board.");
                size = 9;
            }
            
            GoGame game = new GoGame(size);
            game.start();
        } finally {
            scanner.close();
        }
    }
}
