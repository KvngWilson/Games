// GoGUI.java - Graphical user interface for Go
package Go;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;

public class GoGUI extends JFrame {
    private Board board;
    private Player blackPlayer;
    private Player whitePlayer;
    private Player currentPlayer;
    private JLabel statusLabel;
    private BoardPanel boardPanel;
    private Position koPoint;
    private int consecutivePasses;
    private boolean gameOver;
    
    private static final int CELL_SIZE = 35;
    private static final int MARGIN = 30;
    private static final int STONE_RADIUS = 15;
    
    public GoGUI(int boardSize) {
        initializeGame(boardSize);
        setupGUI();
    }
    
    private void initializeGame(int boardSize) {
        board = new Board(boardSize);
        blackPlayer = new Player("Black", Stone.BLACK);
        whitePlayer = new Player("White", Stone.WHITE);
        currentPlayer = blackPlayer;
        koPoint = null;
        consecutivePasses = 0;
        gameOver = false;
    }
    
    private void setupGUI() {
        setTitle("Go Game - " + board.getSize() + "×" + board.getSize());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        
        // Create board panel
        boardPanel = new BoardPanel();
        add(boardPanel, BorderLayout.CENTER);
        
        // Create control panel
        JPanel controlPanel = new JPanel();
        controlPanel.setLayout(new FlowLayout());
        
        JButton passButton = new JButton("Pass");
        passButton.addActionListener(e -> handlePass());
        
        JButton resignButton = new JButton("Resign");
        resignButton.addActionListener(e -> handleResign());
        
        JButton newGameButton = new JButton("New Game");
        newGameButton.addActionListener(e -> handleNewGame());
        
        controlPanel.add(passButton);
        controlPanel.add(resignButton);
        controlPanel.add(newGameButton);
        
        add(controlPanel, BorderLayout.SOUTH);
        
        // Create status panel
        JPanel statusPanel = new JPanel();
        statusLabel = new JLabel(getStatusText());
        statusLabel.setFont(new Font("Arial", Font.BOLD, 14));
        statusPanel.add(statusLabel);
        add(statusPanel, BorderLayout.NORTH);
        
        pack();
        setLocationRelativeTo(null);
        setResizable(false);
    }
    
    private String getStatusText() {
        if (gameOver) {
            return "Game Over";
        }
        return currentPlayer.getName() + "'s turn - Captures: Black " + 
               board.getCaptures(Stone.BLACK) + ", White " + board.getCaptures(Stone.WHITE);
    }
    
    private void updateStatus() {
        statusLabel.setText(getStatusText());
    }
    
    private void handlePass() {
        if (gameOver) return;
        
        consecutivePasses++;
        JOptionPane.showMessageDialog(this, currentPlayer.getName() + " passes.");
        
        if (consecutivePasses >= 2) {
            endGame();
        } else {
            switchPlayer();
            updateStatus();
            boardPanel.repaint();
        }
    }
    
    private void handleResign() {
        if (gameOver) return;
        
        Player winner = (currentPlayer == blackPlayer) ? whitePlayer : blackPlayer;
        JOptionPane.showMessageDialog(this, 
            currentPlayer.getName() + " resigns!\n" + winner.getName() + " wins!");
        gameOver = true;
        updateStatus();
    }
    
    private void handleNewGame() {
        int result = JOptionPane.showConfirmDialog(this, 
            "Start a new game?", "New Game", JOptionPane.YES_NO_OPTION);
        if (result == JOptionPane.YES_OPTION) {
            initializeGame(board.getSize());
            updateStatus();
            boardPanel.repaint();
        }
    }
    
    private void endGame() {
        gameOver = true;
        
        // Calculate territory (simplified)
        int blackTerritory = countTerritory(Stone.BLACK);
        int whiteTerritory = countTerritory(Stone.WHITE);
        
        double blackScore = blackTerritory + board.getCaptures(Stone.WHITE);
        double whiteScore = whiteTerritory + board.getCaptures(Stone.BLACK) + 6.5;
        
        String message = "Both players passed. Game over!\n\n" +
                        "Final Score:\n" +
                        "Black: " + blackScore + " (territory: " + blackTerritory + 
                        ", captures: " + board.getCaptures(Stone.WHITE) + ")\n" +
                        "White: " + whiteScore + " (territory: " + whiteTerritory + 
                        ", captures: " + board.getCaptures(Stone.BLACK) + ", komi: 6.5)\n\n";
        
        if (blackScore > whiteScore) {
            message += "Black wins by " + (blackScore - whiteScore) + " points!";
        } else if (whiteScore > blackScore) {
            message += "White wins by " + (whiteScore - blackScore) + " points!";
        } else {
            message += "The game is a tie!";
        }
        
        JOptionPane.showMessageDialog(this, message, "Game Over", JOptionPane.INFORMATION_MESSAGE);
        updateStatus();
    }
    
    private int countTerritory(Stone color) {
        int territory = 0;
        
        for (int i = 0; i < board.getSize(); i++) {
            for (int j = 0; j < board.getSize(); j++) {
                Position pos = new Position(i, j);
                if (board.isEmpty(pos)) {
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
    
    private void switchPlayer() {
        currentPlayer = (currentPlayer == blackPlayer) ? whitePlayer : blackPlayer;
    }
    
    private boolean makeMove(Position pos) {
        if (gameOver) return false;
        
        if (!board.isValidPosition(pos)) {
            return false;
        }
        
        if (!board.isEmpty(pos)) {
            JOptionPane.showMessageDialog(this, "Position is already occupied!");
            return false;
        }
        
        if (koPoint != null && pos.equals(koPoint)) {
            JOptionPane.showMessageDialog(this, "Ko violation! Cannot play at this position immediately after capture.");
            return false;
        }
        
        // Create test board
        Board testBoard = board.copy();
        testBoard.placeStone(pos, currentPlayer.getStoneColor());
        
        // Check for suicide
        if (testBoard.getLiberties(pos).isEmpty()) {
            boolean captures = false;
            for (Position neighbor : board.getNeighbors(pos)) {
                if (board.getStoneAt(neighbor) == currentPlayer.getStoneColor().opposite()) {
                    java.util.Set<Position> group = testBoard.findGroup(neighbor);
                    if (testBoard.getGroupLiberties(group).isEmpty()) {
                        captures = true;
                        break;
                    }
                }
            }
            
            if (!captures) {
                JOptionPane.showMessageDialog(this, "Suicide move! Stone would have no liberties.");
                return false;
            }
        }
        
        // Apply move
        board.placeStone(pos, currentPlayer.getStoneColor());
        
        // Remove captured stones
        int capturesBefore = board.getCaptures(currentPlayer.getStoneColor());
        removeCapturedStones(currentPlayer.getStoneColor().opposite());
        int capturesAfter = board.getCaptures(currentPlayer.getStoneColor());
        
        // Handle ko
        if (capturesAfter - capturesBefore == 1) {
            java.util.Set<Position> capturedGroup = findSingleCapturedStone(pos, currentPlayer.getStoneColor().opposite());
            if (capturedGroup != null && capturedGroup.size() == 1) {
                koPoint = capturedGroup.iterator().next();
            } else {
                koPoint = null;
            }
        } else {
            koPoint = null;
        }
        
        consecutivePasses = 0;
        switchPlayer();
        updateStatus();
        return true;
    }
    
    private void removeCapturedStones(Stone color) {
        java.util.Set<Position> allPositions = new java.util.HashSet<>();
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
            java.util.Set<Position> group = board.findGroup(start);
            java.util.Set<Position> liberties = board.getGroupLiberties(group);
            
            if (liberties.isEmpty()) {
                for (Position pos : group) {
                    board.removeStone(pos);
                    board.incrementCaptures(color.opposite());
                }
            }
            
            allPositions.removeAll(group);
        }
    }
    
    private java.util.Set<Position> findSingleCapturedStone(Position movePos, Stone color) {
        for (Position neighbor : board.getNeighbors(movePos)) {
            if (board.getStoneAt(neighbor) == color) {
                java.util.Set<Position> group = board.findGroup(neighbor);
                java.util.Set<Position> liberties = board.getGroupLiberties(group);
                if (liberties.isEmpty() && group.size() == 1) {
                    return group;
                }
            }
        }
        return null;
    }
    
    private class BoardPanel extends JPanel {
        public BoardPanel() {
            int size = board.getSize() * CELL_SIZE + 2 * MARGIN;
            setPreferredSize(new Dimension(size, size));
            
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (gameOver) return;
                    
                    int x = e.getX() - MARGIN;
                    int y = e.getY() - MARGIN;
                    
                    // Find nearest intersection
                    int col = Math.round((float)x / CELL_SIZE);
                    int row = Math.round((float)y / CELL_SIZE);
                    
                    if (row >= 0 && row < board.getSize() && col >= 0 && col < board.getSize()) {
                        Position pos = new Position(row, col);
                        if (makeMove(pos)) {
                            repaint();
                        }
                    }
                }
            });
        }
        
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g;
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            
            // Draw board background - wooden color
            g2d.setColor(new Color(220, 179, 92));
            g2d.fillRect(0, 0, getWidth(), getHeight());
            
            // Draw grid lines
            g2d.setColor(Color.BLACK);
            g2d.setStroke(new BasicStroke(1));
            
            for (int i = 0; i < board.getSize(); i++) {
                // Horizontal lines
                int y = MARGIN + i * CELL_SIZE;
                g2d.drawLine(MARGIN, y, MARGIN + (board.getSize() - 1) * CELL_SIZE, y);
                
                // Vertical lines
                int x = MARGIN + i * CELL_SIZE;
                g2d.drawLine(x, MARGIN, x, MARGIN + (board.getSize() - 1) * CELL_SIZE);
            }
            
            // Draw star points
            drawStarPoints(g2d);
            
            // Draw stones
            for (int row = 0; row < board.getSize(); row++) {
                for (int col = 0; col < board.getSize(); col++) {
                    Position pos = new Position(row, col);
                    Stone stone = board.getStoneAt(pos);
                    
                    if (stone != Stone.EMPTY) {
                        int x = MARGIN + col * CELL_SIZE;
                        int y = MARGIN + row * CELL_SIZE;
                        drawStone(g2d, x, y, stone);
                    }
                }
            }
            
            // Draw ko point indicator
            if (koPoint != null && !gameOver) {
                int x = MARGIN + koPoint.getCol() * CELL_SIZE;
                int y = MARGIN + koPoint.getRow() * CELL_SIZE;
                g2d.setColor(Color.RED);
                g2d.setStroke(new BasicStroke(2));
                g2d.drawRect(x - STONE_RADIUS - 2, y - STONE_RADIUS - 2, 
                            (STONE_RADIUS + 2) * 2, (STONE_RADIUS + 2) * 2);
            }
        }
        
        private void drawStarPoints(Graphics2D g2d) {
            int size = board.getSize();
            int[][] starPoints;
            
            if (size == 19) {
                starPoints = new int[][]{{3,3}, {3,9}, {3,15}, {9,3}, {9,9}, {9,15}, {15,3}, {15,9}, {15,15}};
            } else if (size == 13) {
                starPoints = new int[][]{{3,3}, {3,9}, {6,6}, {9,3}, {9,9}};
            } else if (size == 9) {
                starPoints = new int[][]{{2,2}, {2,6}, {4,4}, {6,2}, {6,6}};
            } else {
                return;
            }
            
            g2d.setColor(Color.BLACK);
            for (int[] point : starPoints) {
                int x = MARGIN + point[1] * CELL_SIZE;
                int y = MARGIN + point[0] * CELL_SIZE;
                g2d.fillOval(x - 3, y - 3, 6, 6);
            }
        }
        
        private void drawStone(Graphics2D g2d, int x, int y, Stone stone) {
            if (stone == Stone.BLACK) {
                // Black stone with gradient
                RadialGradientPaint gradient = new RadialGradientPaint(
                    x - 5, y - 5, STONE_RADIUS,
                    new float[]{0f, 1f},
                    new Color[]{new Color(80, 80, 80), Color.BLACK}
                );
                g2d.setPaint(gradient);
                g2d.fillOval(x - STONE_RADIUS, y - STONE_RADIUS, STONE_RADIUS * 2, STONE_RADIUS * 2);
                
                // Border
                g2d.setColor(Color.BLACK);
                g2d.setStroke(new BasicStroke(1));
                g2d.drawOval(x - STONE_RADIUS, y - STONE_RADIUS, STONE_RADIUS * 2, STONE_RADIUS * 2);
            } else if (stone == Stone.WHITE) {
                // White stone with gradient
                RadialGradientPaint gradient = new RadialGradientPaint(
                    x - 5, y - 5, STONE_RADIUS,
                    new float[]{0f, 1f},
                    new Color[]{Color.WHITE, new Color(220, 220, 220)}
                );
                g2d.setPaint(gradient);
                g2d.fillOval(x - STONE_RADIUS, y - STONE_RADIUS, STONE_RADIUS * 2, STONE_RADIUS * 2);
                
                // Border
                g2d.setColor(new Color(100, 100, 100));
                g2d.setStroke(new BasicStroke(1));
                g2d.drawOval(x - STONE_RADIUS, y - STONE_RADIUS, STONE_RADIUS * 2, STONE_RADIUS * 2);
            }
        }
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            String[] options = {"9×9", "13×13", "19×19"};
            int choice = JOptionPane.showOptionDialog(null,
                "Select board size:",
                "Go Game",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                options[2]);
            
            int size;
            if (choice == 0) size = 9;
            else if (choice == 1) size = 13;
            else size = 19;
            
            GoGUI gui = new GoGUI(size);
            gui.setVisible(true);
        });
    }
}
