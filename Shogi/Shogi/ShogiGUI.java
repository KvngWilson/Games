package Shogi;

import Shogi.pieces.*;
import javax.swing.*;
import javax.swing.border.LineBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.geom.*;
import java.util.HashMap;
import java.util.Map;

public class ShogiGUI extends JFrame {
    private Board board;
    private Player sente;
    private Player gote;
    private Player currentPlayer;
    private boolean gameOver;
    private final RepetitionTracker repetitions = new RepetitionTracker();

    private BoardPanel boardPanel;
    private Position selected;
    private String selectedDrop;
    private JLabel statusLabel;
    private JLabel capturedLabel;
    
    // v2.0 Features
    private JLabel senteRatingLabel;
    private JLabel goteRatingLabel;
    private JLabel senteTimerLabel;
    private JLabel goteTimerLabel;
    private JTextArea moveHistoryArea;
    private JTextArea statsArea;
    private JTextArea engineArea;
    private JLabel engineStatusLabel;
    private JLabel engineEvalLabel;
    private JLabel engineBestMoveLabel;
    
    private MoveHistory moveHistory;
    private GameTimer gameTimer;
    private RatingSystem ratingSystem;
    private PlayerProfile senteProfile;
    private PlayerProfile goteProfile;
    private Timer timerUpdateThread;
    private ShogiEngine engine;
    private ShogiAnalysis analysis;
    private boolean engineAvailable;
    private boolean closing;
    private SwingWorker<ShogiAnalysis.PositionAnalysis,Void> evaluationWorker;
    private String pendingSfen;
    
    private static final int CELL_SIZE = 50;
    private static final int MARGIN = 20;

    public ShogiGUI() {
        this(null, null);
    }
    
    public ShogiGUI(String senteName, String goteName) {
        this.board = new Board();
        this.sente = new Player(senteName != null ? senteName : "Sente", Color.BLACK);
        this.gote = new Player(goteName != null ? goteName : "Gote", Color.WHITE);
        this.currentPlayer = sente;
        this.gameOver = false;
        this.selected = null;
        
        // Initialize v2.0 features
        moveHistory = new MoveHistory();
        gameTimer = new GameTimer(10 * 60 * 1000, 10 * 60 * 1000, 30 * 1000); // 10 min + 30s byoyomi
        ratingSystem = new RatingSystem();
        
        senteProfile = new PlayerProfile(sente.getName());
        goteProfile = new PlayerProfile(gote.getName());

        board.setupInitialPosition();
        repetitions.record(board, sente, gote, Color.BLACK);

        setTitle("Shogi v2.0");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        // Create top panel with status and ratings
        JPanel topPanel = createTopPanel();
        add(topPanel, BorderLayout.NORTH);

        // Create main game area (board + info panels)
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        
        // Left side: board and move history
        JPanel leftPanel = new JPanel(new BorderLayout(5, 5));
        boardPanel = new BoardPanel();
        leftPanel.add(boardPanel, BorderLayout.CENTER);
        
        // Move history panel
        moveHistoryArea = new JTextArea(6, 25);
        moveHistoryArea.setEditable(false);
        moveHistoryArea.setFont(new Font("Courier", Font.PLAIN, 11));
        moveHistoryArea.setLineWrap(true);
        moveHistoryArea.setWrapStyleWord(true);
        JScrollPane historyScroll = new JScrollPane(moveHistoryArea);
        historyScroll.setBorder(new TitledBorder("Move History (KIFU)"));
        leftPanel.add(historyScroll, BorderLayout.SOUTH);
        
        mainPanel.add(leftPanel, BorderLayout.CENTER);
        
        // Right side: game statistics + engine analysis
        JPanel rightPanel = new JPanel(new BorderLayout(5, 5));
        rightPanel.setPreferredSize(new Dimension(280, 500));
        
        statsArea = new JTextArea(20, 30);
        statsArea.setEditable(false);
        statsArea.setFont(new Font("Courier", Font.PLAIN, 11));
        statsArea.setLineWrap(true);
        statsArea.setWrapStyleWord(true);
        JScrollPane statsScroll = new JScrollPane(statsArea);
        statsScroll.setBorder(new TitledBorder("Game Statistics"));
        rightPanel.add(statsScroll, BorderLayout.CENTER);

        JPanel enginePanel = new JPanel(new BorderLayout(5, 5));
        enginePanel.setBorder(new TitledBorder("Engine Analysis"));

        JPanel engineHeader = new JPanel(new GridLayout(3, 1));
        engineStatusLabel = new JLabel(engineAvailable ? "Engine: Ready" : "Engine: Disabled", SwingConstants.LEFT);
        engineEvalLabel = new JLabel("Eval: --", SwingConstants.LEFT);
        engineBestMoveLabel = new JLabel("Best: --", SwingConstants.LEFT);
        engineHeader.add(engineStatusLabel);
        engineHeader.add(engineEvalLabel);
        engineHeader.add(engineBestMoveLabel);

        engineArea = new JTextArea(6, 25);
        engineArea.setEditable(false);
        engineArea.setFont(new Font("Courier", Font.PLAIN, 11));
        engineArea.setLineWrap(true);
        engineArea.setWrapStyleWord(true);
        JScrollPane engineScroll = new JScrollPane(engineArea);

        enginePanel.add(engineHeader, BorderLayout.NORTH);
        enginePanel.add(engineScroll, BorderLayout.CENTER);

        rightPanel.add(enginePanel, BorderLayout.SOUTH);
        
        mainPanel.add(rightPanel, BorderLayout.EAST);
        add(mainPanel, BorderLayout.CENTER);
        
        // Bottom panel with game control buttons
        JPanel controlPanel = new JPanel(new GridLayout(1, 3, 20, 0));
        controlPanel.setBorder(new javax.swing.border.EmptyBorder(10, 10, 10, 10));
        
        JButton resignButton = new JButton("Resign");
        resignButton.setFont(new Font("SansSerif", Font.BOLD, 14));
        resignButton.addActionListener(e -> handleResign());
        controlPanel.add(resignButton);
        
        JButton drawButton = new JButton("Offer Draw");
        drawButton.setFont(new Font("SansSerif", Font.BOLD, 14));
        drawButton.addActionListener(e -> handleOfferDraw());
        controlPanel.add(drawButton);
        
        JButton dropButton = new JButton("Drop Piece");
        dropButton.addActionListener(e -> selectDrop());
        controlPanel.add(dropButton);
        add(controlPanel, BorderLayout.SOUTH);

        setSize(1000, 750);
        setResizable(true);
        setLocationRelativeTo(null);

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                closing = true;
                if (timerUpdateThread != null) timerUpdateThread.stop();
                if (evaluationWorker != null) evaluationWorker.cancel(true);
                if (engine != null) java.util.concurrent.CompletableFuture.runAsync(engine::shutdown);
            }
        });
        
        // Start timer update thread
        startTimerThread();
        
        // Update initial display
        refreshDisplay();
        initializeEngineAsync();
    }

    private void initializeEngineAsync() {
        engineStatusLabel.setText("Engine: starting...");
        new SwingWorker<ShogiEngine,Void>() {
            @Override protected ShogiEngine doInBackground() throws Exception { return new ShogiEngine(); }
            @Override protected void done() {
                try {
                    ShogiEngine ready = get();
                    if (closing) { java.util.concurrent.CompletableFuture.runAsync(ready::shutdown); return; }
                    engine = ready;
                    engineAvailable = engine.isInitialized();
                    analysis = new ShogiAnalysis(engine, moveHistory);
                    refreshDisplay();
                    engineStatusLabel.setText(engineAvailable ? "Engine: Ready" : "Engine: Disabled");
                } catch (Exception ex) { engineStatusLabel.setText("Engine: Disabled"); }
            }
        }.execute();
    }
    
    private JPanel createTopPanel() {
        JPanel topPanel = new JPanel(new BorderLayout(20, 0));
        
        // Status label
        statusLabel = new JLabel("Sente (☗黒) - Black's turn", SwingConstants.CENTER);
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
        topPanel.add(statusLabel, BorderLayout.CENTER);
        
        // Player info panel
        JPanel playerPanel = new JPanel(new GridLayout(1, 4, 20, 0));
        
        senteRatingLabel = new JLabel("Sente: 1600", SwingConstants.CENTER);
        senteRatingLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        playerPanel.add(senteRatingLabel);
        
        senteTimerLabel = new JLabel("10:00", SwingConstants.CENTER);
        senteTimerLabel.setFont(new Font("Courier", Font.BOLD, 14));
        playerPanel.add(senteTimerLabel);
        
        goteTimerLabel = new JLabel("10:00", SwingConstants.CENTER);
        goteTimerLabel.setFont(new Font("Courier", Font.BOLD, 14));
        playerPanel.add(goteTimerLabel);
        
        goteRatingLabel = new JLabel("Gote: 1600", SwingConstants.CENTER);
        goteRatingLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        playerPanel.add(goteRatingLabel);
        
        topPanel.add(playerPanel, BorderLayout.EAST);
        
        return topPanel;
    }
    
    private void startTimerThread() {
        // Start timer for sente (black) player
        gameTimer.start(Color.BLACK);
        
        // Create timer update thread
        timerUpdateThread = new Timer(100, e -> {
            if (!gameOver) {
                updateTimerDisplay();
                
                // Check for timeout
                long senteTime = gameTimer.getRemainingTime(Color.BLACK);
                long goteTime = gameTimer.getRemainingTime(Color.WHITE);
                
                if (senteTime <= 0) {
                    gameOver = true;
                    gameTimer.stop();
                    setStatus("Sente ran out of time! Gote wins!");
                    timerUpdateThread.stop();
                } else if (goteTime <= 0) {
                    gameOver = true;
                    gameTimer.stop();
                    setStatus("Gote ran out of time! Sente wins!");
                    timerUpdateThread.stop();
                }
            }
        });
        timerUpdateThread.start();
    }
    
    private void updateTimerDisplay() {
        long senteTime = gameTimer.getRemainingTime(Color.BLACK);
        long goteTime = gameTimer.getRemainingTime(Color.WHITE);
        
        senteTimerLabel.setText(formatTime(senteTime));
        goteTimerLabel.setText(formatTime(goteTime));
        
        // Highlight active player's timer
        if (!gameOver) {
            if (currentPlayer.getColor() == Color.BLACK) {
                senteTimerLabel.setForeground(java.awt.Color.RED);
                goteTimerLabel.setForeground(java.awt.Color.BLACK);
            } else {
                senteTimerLabel.setForeground(java.awt.Color.BLACK);
                goteTimerLabel.setForeground(java.awt.Color.RED);
            }
        }
    }
    
    private String formatTime(long milliseconds) {
        long seconds = milliseconds / 1000;
        long minutes = seconds / 60;
        seconds = seconds % 60;
        return String.format("%d:%02d", minutes, seconds);
    }
    
    private void setStatus(String message) {
        statusLabel.setText(message);
    }
    
    private void handleResign() {
        if (gameOver) {
            JOptionPane.showMessageDialog(this, "Game is already over.", "Game Over", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        
        int confirm = JOptionPane.showConfirmDialog(
            this,
            currentPlayer.getName() + " - Are you sure you want to resign?",
            "Resign Game",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );
        
        if (confirm == JOptionPane.YES_OPTION) {
            Player winner = (currentPlayer == sente) ? gote : sente;
            setStatus(currentPlayer.getName() + " resigned. " + winner.getName() + " wins!");
            gameOver = true;
            timerUpdateThread.stop();
            
            // Update ratings
            RatingSystem.GameResult result = (currentPlayer == sente) 
                ? RatingSystem.GameResult.BLACK_WIN 
                : RatingSystem.GameResult.WHITE_WIN;
            ratingSystem.recordGameResult(
                senteProfile.getPlayerName(), 
                goteProfile.getPlayerName(), 
                result
            );
            
            // Update profiles
            senteProfile.setEloRating(ratingSystem.getPlayerRating(senteProfile.getPlayerName()));
            goteProfile.setEloRating(ratingSystem.getPlayerRating(goteProfile.getPlayerName()));
            
            if (result == RatingSystem.GameResult.WHITE_WIN) {
                senteProfile.recordGameResult(PlayerProfile.GameOutcome.LOSS);
                goteProfile.recordGameResult(PlayerProfile.GameOutcome.WIN);
            } else {
                senteProfile.recordGameResult(PlayerProfile.GameOutcome.WIN);
                goteProfile.recordGameResult(PlayerProfile.GameOutcome.LOSS);
            }
            
            refreshDisplay();
        }
    }
    
    private void handleOfferDraw() {
        if (gameOver) {
            JOptionPane.showMessageDialog(this, "Game is already over.", "Game Over", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        
        Player opponent = (currentPlayer == sente) ? gote : sente;
        
        int response = JOptionPane.showConfirmDialog(
            this,
            currentPlayer.getName() + " offers a draw. Does " + opponent.getName() + " accept?",
            "Draw Offer",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.QUESTION_MESSAGE
        );
        
        if (response == JOptionPane.YES_OPTION) {
            setStatus("Draw agreed by both players.");
            gameOver = true;
            timerUpdateThread.stop();
            
            ratingSystem.recordGameResult(
                senteProfile.getPlayerName(), 
                goteProfile.getPlayerName(), 
                RatingSystem.GameResult.DRAW
            );
            
            senteProfile.setEloRating(ratingSystem.getPlayerRating(senteProfile.getPlayerName()));
            goteProfile.setEloRating(ratingSystem.getPlayerRating(goteProfile.getPlayerName()));
            senteProfile.recordGameResult(PlayerProfile.GameOutcome.DRAW);
            goteProfile.recordGameResult(PlayerProfile.GameOutcome.DRAW);
            
            refreshDisplay();
        } else {
            JOptionPane.showMessageDialog(
                this, 
                opponent.getName() + " declined the draw offer.", 
                "Draw Declined", 
                JOptionPane.INFORMATION_MESSAGE
            );
        }
    }
    
    private void refreshDisplay() {
        // Update ratings
        senteRatingLabel.setText(senteProfile.getPlayerName() + ": " + senteProfile.getEloRating());
        goteRatingLabel.setText(goteProfile.getPlayerName() + ": " + goteProfile.getEloRating());
        
        // Update move history
        String kifu = moveHistory.getKIFUNotation();
        moveHistoryArea.setText(kifu.isEmpty() ? "[Game started]" : kifu);
        moveHistoryArea.setCaretPosition(Math.max(0, moveHistoryArea.getText().length() - 1));
        
        // Update game statistics
        String stats = moveHistory.getStatistics();
        if (gameOver) {
            stats += "\n\n[GAME ENDED]\nFinal Result Recorded";
        }
        statsArea.setText(stats);

        // Update engine analysis
        if (engineAvailable) {
            requestEvaluation(buildCurrentSfen());
        } else {
            engineStatusLabel.setText("Engine: Disabled");
            engineEvalLabel.setText("Eval: --");
            engineBestMoveLabel.setText("Best: --");
            engineArea.setText("Install a USI engine (e.g., Apery) to enable analysis.");
        }
    }

    private void requestEvaluation(String sfen) {
        if (closing || !engineAvailable) return;
        pendingSfen = sfen;
        if (evaluationWorker != null) return;
        final String requested = pendingSfen;
        pendingSfen = null;
        engineEvalLabel.setText("Eval: analyzing...");
        evaluationWorker = new SwingWorker<>() {
            @Override protected ShogiAnalysis.PositionAnalysis doInBackground() { return analysis.analyzePosition(requested); }
            @Override protected void done() {
                try { if (requested.equals(buildCurrentSfen())) renderEvaluation(get()); }
                catch (Exception ex) { engineEvalLabel.setText("Eval: error"); }
                finally {
                    evaluationWorker = null;
                    if (!closing && pendingSfen != null && engine.isInitialized()) requestEvaluation(pendingSfen);
                }
            }
        };
        evaluationWorker.execute();
    }

    private void renderEvaluation(ShogiAnalysis.PositionAnalysis positionAnalysis) {
            if (positionAnalysis != null) {
                engineEvalLabel.setText("Eval: " + formatEval(positionAnalysis.scoreCP));
                engineBestMoveLabel.setText("Best: " + safeMove(positionAnalysis.bestMove));

                StringBuilder details = new StringBuilder();
                details.append("Status: ").append(positionAnalysis.positionType).append("\n");
                if (positionAnalysis.engineAnalysis != null) {
                    ShogiEngine.AnalysisResult ar = positionAnalysis.engineAnalysis;
                    if (ar.mateIn != 0) {
                        details.append("Mate in ").append(ar.mateIn).append("\n");
                    }
                    details.append("Depth: ").append(ar.depth).append("  Nodes: ").append(ar.nodes).append("\n");
                    if (ar.principalVariation != null && !ar.principalVariation.isEmpty()) {
                        details.append("PV: ").append(ar.principalVariation).append("\n");
                    }
                }
                engineArea.setText(details.toString());
                engineArea.setCaretPosition(0);
            } else {
                engineEvalLabel.setText("Eval: --");
                engineBestMoveLabel.setText("Best: --");
                engineArea.setText("Engine unavailable");
            }
    }

    private String buildCurrentSfen() {
        return SfenCodec.encode(board,sente,gote,currentPlayer.getColor(),moveHistory.getTotalMoves()+1);
    }

    private String formatEval(int cp) {
        if (cp >= 100000) return "#";
        if (cp <= -100000) return "-#";
        return (cp >= 0 ? "+" : "") + (cp / 100.0);
    }

    private String safeMove(String move) {
        return (move == null || move.isEmpty()) ? "--" : move;
    }

    private class BoardPanel extends JPanel {
        public BoardPanel() {
            int size = 9 * CELL_SIZE + 2 * MARGIN;
            setPreferredSize(new Dimension(size, size));
            
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    if (gameOver) return;
                    
                    int x = e.getX() - MARGIN;
                    int y = e.getY() - MARGIN;
                    
                    int col = x / CELL_SIZE;
                    int row = y / CELL_SIZE;
                    
                    if (row >= 0 && row < 9 && col >= 0 && col < 9) {
                        handleSquareClick(row, col);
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
            g2d.setColor(new java.awt.Color(220, 179, 92));
            g2d.fillRect(0, 0, getWidth(), getHeight());
            
            // Draw grid lines
            g2d.setColor(java.awt.Color.BLACK);
            g2d.setStroke(new BasicStroke(1.5f));
            
            for (int i = 0; i <= 9; i++) {
                // Horizontal lines
                int y = MARGIN + i * CELL_SIZE;
                g2d.drawLine(MARGIN, y, MARGIN + 9 * CELL_SIZE, y);
                
                // Vertical lines
                int x = MARGIN + i * CELL_SIZE;
                g2d.drawLine(x, MARGIN, x, MARGIN + 9 * CELL_SIZE);
            }
            
            // Draw selected square highlight
            if (selected != null) {
                int x = MARGIN + selected.getCol() * CELL_SIZE;
                int y = MARGIN + selected.getRow() * CELL_SIZE;
                g2d.setColor(new java.awt.Color(255, 255, 0, 100));
                g2d.fillRect(x + 1, y + 1, CELL_SIZE - 2, CELL_SIZE - 2);
            }
            
            // Draw pieces
            for (int row = 0; row < 9; row++) {
                for (int col = 0; col < 9; col++) {
                    Position pos = new Position(row, col);
                    ShogiPiece piece = board.getPiece(pos);
                    
                    if (piece != null) {
                        int x = MARGIN + col * CELL_SIZE + CELL_SIZE / 2;
                        int y = MARGIN + row * CELL_SIZE + CELL_SIZE / 2;
                        drawPiece(g2d, x, y, piece);
                    }
                }
            }
        }
        
        private void drawPiece(Graphics2D g2d, int centerX, int centerY, ShogiPiece piece) {
            // Create pentagonal piece shape (traditional Shogi piece shape)
            int width = 32;
            int height = 38;
            
            Polygon pentagon = new Polygon();
            pentagon.addPoint(centerX, centerY - height/2); // Top point
            pentagon.addPoint(centerX + width/2, centerY - height/4); // Upper right
            pentagon.addPoint(centerX + width/2, centerY + height/2); // Lower right
            pentagon.addPoint(centerX - width/2, centerY + height/2); // Lower left
            pentagon.addPoint(centerX - width/2, centerY - height/4); // Upper left
            
            // Rotate piece for white (gote) player
            if (piece.getColor() == Color.WHITE) {
                AffineTransform transform = g2d.getTransform();
                g2d.rotate(Math.PI, centerX, centerY);
                
                // Draw piece background
                g2d.setColor(new java.awt.Color(245, 230, 200));
                g2d.fillPolygon(pentagon);
                
                // Draw piece border
                g2d.setColor(java.awt.Color.BLACK);
                g2d.setStroke(new BasicStroke(1.5f));
                g2d.drawPolygon(pentagon);
                
                // Draw kanji symbol
                String symbol = piece.getSymbol();
                g2d.setFont(new Font("Noto Sans CJK JP", Font.BOLD, 16));
                FontMetrics fm = g2d.getFontMetrics();
                int textWidth = fm.stringWidth(symbol);
                int textHeight = fm.getAscent();
                
                if (piece.isPromoted()) {
                    g2d.setColor(java.awt.Color.RED);
                } else {
                    g2d.setColor(java.awt.Color.BLACK);
                }
                g2d.drawString(symbol, centerX - textWidth/2, centerY + textHeight/2 - 2);
                
                g2d.setTransform(transform);
            } else {
                // Draw piece background
                g2d.setColor(new java.awt.Color(245, 230, 200));
                g2d.fillPolygon(pentagon);
                
                // Draw piece border
                g2d.setColor(java.awt.Color.BLACK);
                g2d.setStroke(new BasicStroke(1.5f));
                g2d.drawPolygon(pentagon);
                
                // Draw kanji symbol
                String symbol = piece.getSymbol();
                g2d.setFont(new Font("Noto Sans CJK JP", Font.BOLD, 16));
                FontMetrics fm = g2d.getFontMetrics();
                int textWidth = fm.stringWidth(symbol);
                int textHeight = fm.getAscent();
                
                if (piece.isPromoted()) {
                    g2d.setColor(java.awt.Color.RED);
                } else {
                    g2d.setColor(java.awt.Color.BLACK);
                }
                g2d.drawString(symbol, centerX - textWidth/2, centerY + textHeight/2 - 2);
            }
        }
    }

    private void handleSquareClick(int row, int col) {
        if (gameOver) {
            return;
        }

        Position pos = new Position(row, col);
        if (selectedDrop != null) {
            String code = selectedDrop;
            selectedDrop = null;
            if (!board.isLegalDrop(currentPlayer.getFromHand(code), pos, currentPlayer.getColor())) {
                setStatus("Invalid drop."); return;
            }
            if (!completeTimedMove()) return;
            Move drop = board.drop(currentPlayer,code,pos);
            if (drop != null) {
                moveHistory.addMove(drop);
                finishTurn();
            } else setStatus("Invalid drop.");
            boardPanel.repaint();
            return;
        }
        ShogiPiece piece = board.getPiece(pos);

        if (selected == null) {
            if (piece == null) {
                setStatus("Select a piece to move.");
                return;
            }
            if (piece.getColor() != currentPlayer.getColor()) {
                setStatus("That's not your piece!");
                return;
            }
            selected = pos;
            boardPanel.repaint();
            setStatus("Selected " + pos + ". Choose destination.");
            return;
        }

        if (selected.equals(pos)) {
            selected = null;
            boardPanel.repaint();
            setStatus(currentPlayer.getColor() + "'s turn");
            return;
        }

        Position from = selected;
        selected = null;

        if (makeMove(from, pos)) finishTurn();
        else if (!gameOver) setStatus("Invalid move.");

        boardPanel.repaint();
    }

    private void selectDrop() {
        if (gameOver) return;
        String[] choices = currentPlayer.getHandCounts().keySet().stream().sorted().toArray(String[]::new);
        if (choices.length == 0) { setStatus("No pieces in hand."); return; }
        selectedDrop = (String) JOptionPane.showInputDialog(this, "Select a piece to drop", "Drop Piece",
                JOptionPane.QUESTION_MESSAGE, null, choices, choices[0]);
        selected = null;
        if (selectedDrop != null) setStatus("Choose the drop square.");
        boardPanel.repaint();
    }

    private void finishTurn() {
        Color opponent = currentPlayer.getColor() == Color.BLACK ? Color.WHITE : Color.BLACK;
        if (!board.hasLegalMoves(opponent == Color.BLACK ? sente : gote)) {
            setStatus(currentPlayer.getColor() + " wins! Opponent has no legal move.");
            gameOver = true;
            currentPlayer = opponent == Color.BLACK ? sente : gote;
            timerUpdateThread.stop();
        } else {
            switchPlayer();
            if (gameOver) { refreshDisplay(); return; }
            gameTimer.start(currentPlayer.getColor());
            setStatus(currentPlayer.getColor() + "'s turn");
        }
        refreshDisplay();
    }

    private boolean makeMove(Position from, Position to) {
        if (!board.isLegalMove(from,to,currentPlayer.getColor())) return false;
        ShogiPiece piece = board.getPiece(from);
        boolean promote = board.canPromoteMove(from,to) && shouldPromote(piece,from,to);
        if (!completeTimedMove()) return false;
        Move move = board.play(currentPlayer,from,to,promote);
        if (move == null) return false;
        moveHistory.addMove(move);
        return true;
    }

    private boolean completeTimedMove() {
        if (gameOver) return false;
        if (gameTimer.completeMove(currentPlayer.getColor())) return true;
        gameOver = true;
        timerUpdateThread.stop();
        setStatus(currentPlayer.getColor() + " ran out of time!");
        return false;
    }

    private boolean shouldPromote(ShogiPiece piece, Position from, Position to) {
        // Auto-promote pieces that must promote
        if (piece instanceof Pawn || piece instanceof Lance) {
            if ((piece.getColor() == Color.BLACK && to.getRow() == 0) ||
                    (piece.getColor() == Color.WHITE && to.getRow() == 8)) {
                return true;
            }
        }

        if (piece instanceof Knight) {
            if ((piece.getColor() == Color.BLACK && to.getRow() <= 1) ||
                    (piece.getColor() == Color.WHITE && to.getRow() >= 7)) {
                return true;
            }
        }

        // For optional promotion
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Promote " + piece.getSymbol() + "?",
                "Pawn Promotion",
                JOptionPane.YES_NO_OPTION
        );
        return choice == JOptionPane.YES_OPTION;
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
            setStatus(message);
            timerUpdateThread.stop();
        }
    }

    private boolean isCheckmate(Color color) {
        return board.isInCheck(color) && !board.hasLegalMoves(color == Color.BLACK ? sente : gote);
    }





    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            ShogiGUI gui = new ShogiGUI();
            gui.setVisible(true);
        });
    }
}
