// GoGUI.java - Graphical user interface for Go
package Go;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

public class GoGUI extends JFrame {

    private Board board; // read-only presentation snapshot
    private GoSession session;
    private JLabel statusLabel;
    private BoardPanel boardPanel;

    private static final int CELL_SIZE = 35;
    private static final int MARGIN = 30;
    private static final int STONE_RADIUS = 15;

    public GoGUI(int boardSize) {
        initializeGame(boardSize);
        setupGUI();
    }

    private static String playerName(Stone stone) {
        return stone == Stone.BLACK ? "Black" : "White";
    }

    private void initializeGame(int boardSize) {
        session = new GoSession(boardSize, Board.KoRule.valueOf(System.getProperty("games.go.ko", "SIMPLE")),
                Board.ScoringRule.valueOf(System.getProperty("games.go.scoring", "TERRITORY")), Double.parseDouble(System.getProperty("games.go.komi", "6.5")));
        board = session.snapshot();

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

        JButton accept = new JButton("Accept score");
        accept.addActionListener(e -> scoringAction(new GoSession.AcceptScore()));
        JButton resume = new JButton("Resume play");
        resume.addActionListener(e -> scoringAction(new GoSession.Resume()));
        controlPanel.add(accept);
        controlPanel.add(resume);
        controlPanel.add(passButton);
        controlPanel.add(resignButton);
        controlPanel.add(newGameButton);

        javax.swing.JButton saveRecord = new javax.swing.JButton("Save record");
        saveRecord.addActionListener(e -> {
            javax.swing.JFileChooser chooser = new javax.swing.JFileChooser();
            if (chooser.showSaveDialog(this) != javax.swing.JFileChooser.APPROVE_OPTION) {
                return;
            }
            var path = chooser.getSelectedFile().toPath();
            if (java.nio.file.Files.exists(path) && javax.swing.JOptionPane.showConfirmDialog(this, "Replace existing file?", "Save", javax.swing.JOptionPane.YES_NO_OPTION) != javax.swing.JOptionPane.YES_OPTION) {
                return;
            }
            String record = GoRecord.encode(session);
            new javax.swing.SwingWorker<Void, Void>() {
                @Override
                protected Void doInBackground() throws Exception {
                    common.GameFiles.write(path, record);
                    return null;
                }

                @Override
                protected void done() {
                    try {
                        get();
                    } catch (Exception ex) {
                        javax.swing.JOptionPane.showMessageDialog(GoGUI.this, "Save failed: " + ex.getMessage());
                    }
                }
            }.execute();
        });
        controlPanel.add(saveRecord);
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
        if (session.isFinished()) {
            return "Game Over";
        }
        if (session.phase() == GoSession.Phase.SCORING) {
            return playerName(session.nextPlayer()) + " scoring: click dead groups or accept. " + session.score();
        }
        return playerName(session.nextPlayer()) + "'s turn - Captures: Black "
                + board.getCaptures(Stone.BLACK) + ", White " + board.getCaptures(Stone.WHITE);
    }

    private void updateStatus() {
        statusLabel.setText(getStatusText());
    }

    private void handlePass() {
        if (session.isFinished()) {
            return;
        }

        if (session.phase() != GoSession.Phase.PLAY) {
            return;
        }
        session.submit(new GoSession.Pass());
        board = session.snapshot();
        updateStatus();
        boardPanel.repaint();
    }

    private void scoringAction(GoSession.Action action) {
        if (session.phase() != GoSession.Phase.SCORING) {
            return;
        }
        if (session.submit(action) != Board.MoveResult.OK) {
            return;
        }

        if (session.isFinished()) {
            endGame();
        }
        updateStatus();
        boardPanel.repaint();
    }

    private void handleResign() {
        if (session.isFinished()) {
            return;
        }

        String winner = playerName(session.nextPlayer().opposite());
        String message = playerName(session.nextPlayer()) + " resigns!\n" + winner + " wins!";
        session.submit(new GoSession.Resign());
        JOptionPane.showMessageDialog(this, message);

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

        Board.Score score = session.score();
        double blackScore = score.black(), whiteScore = score.white();
        String message = "Agreed final score (" + session.scoringRule() + ", komi " + session.komi() + "):\n" + score + "\n";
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

    private boolean makeMove(Position pos) {
        if (session.isFinished()) {
            return false;
        }
        if (session.phase() == GoSession.Phase.SCORING) {
            scoringAction(new GoSession.MarkDead(pos));
            return true;
        }
        Board.MoveResult result = session.submit(new GoSession.Place(pos));
        if (result != Board.MoveResult.OK) {
            JOptionPane.showMessageDialog(this, "Illegal move: " + result);
            return false;
        }
        board = session.snapshot();

        updateStatus();
        return true;
    }

    private class BoardPanel extends JPanel {

        public BoardPanel() {
            int size = board.getSize() * CELL_SIZE + 2 * MARGIN;
            setPreferredSize(new Dimension(size, size));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (session.isFinished()) {
                        return;
                    }

                    int x = e.getX() - MARGIN;
                    int y = e.getY() - MARGIN;

                    // Find nearest intersection
                    int col = Math.round((float) x / CELL_SIZE);
                    int row = Math.round((float) y / CELL_SIZE);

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
            var dead = session.deadStones();
            for (int row = 0; row < board.getSize(); row++) {
                for (int col = 0; col < board.getSize(); col++) {
                    Position pos = new Position(row, col);
                    Stone stone = board.getStoneAt(pos);

                    if (stone != Stone.EMPTY) {
                        int x = MARGIN + col * CELL_SIZE;
                        int y = MARGIN + row * CELL_SIZE;
                        drawStone(g2d, x, y, stone);
                        if (dead.contains(pos)) {
                            g2d.setColor(Color.RED);
                            g2d.drawLine(x - 8, y - 8, x + 8, y + 8);
                            g2d.drawLine(x - 8, y + 8, x + 8, y - 8);
                        }
                    }
                }
            }

            // Draw ko point indicator
            if (board.getKoPoint() != null && !session.isFinished()) {
                int x = MARGIN + board.getKoPoint().getCol() * CELL_SIZE;
                int y = MARGIN + board.getKoPoint().getRow() * CELL_SIZE;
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
                starPoints = new int[][]{{3, 3}, {3, 9}, {3, 15}, {9, 3}, {9, 9}, {9, 15}, {15, 3}, {15, 9}, {15, 15}};
            } else if (size == 13) {
                starPoints = new int[][]{{3, 3}, {3, 9}, {6, 6}, {9, 3}, {9, 9}};
            } else if (size == 9) {
                starPoints = new int[][]{{2, 2}, {2, 6}, {4, 4}, {6, 2}, {6, 6}};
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
            if (choice == 0) {
                size = 9; 
            }else if (choice == 1) {
                size = 13; 
            }else {
                size = 19;
            }

            GoGUI gui = new GoGUI(size);
            gui.setVisible(true);
        });
    }
}
