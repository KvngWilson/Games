package Chess;

import Chess.pieces.Bishop;
import Chess.pieces.Knight;
import Chess.pieces.Pawn;
import Chess.pieces.Piece;
import Chess.pieces.Queen;
import Chess.pieces.Rook;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.LineBorder;
import javax.swing.border.TitledBorder;
import javax.swing.ImageIcon;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Dimension;
import java.awt.Image;
import java.io.File;

public class ChessGUI extends JFrame {
    private final Board board;
    private final Player whitePlayer;
    private final Player blackPlayer;
    private Player currentPlayer;
    private boolean gameOver;

    private final JButton[][] squares;
    private Position selected;
    private JLabel statusLabel;
    
    // New GUI components for v3.0
    private JLabel whiteRatingLabel;
    private JLabel blackRatingLabel;
    private JLabel whiteTimerLabel;
    private JLabel blackTimerLabel;
    private JLabel openingLabel;
    private JLabel engineEvalLabel;
    private JTextArea moveHistoryArea;
    private JTextArea analysisArea;
    
    // Game features
    private MoveHistory moveHistory;
    private GameTimer gameTimer;
    private DrawChecker drawChecker;
    private ChessEngine engine;
    private javax.swing.SwingWorker<Evaluation,Void> evaluationWorker;
    private boolean closing;
    private record Evaluation(int score, GameAnalysis.GameAnalysisResult summary) {}
    private String pendingFen;
    private OpeningBook openingBook;
    private GameAnalysis gameAnalysis;
    private RatingSystem ratingSystem;
    
    private PlayerProfile whiteProfile;
    private PlayerProfile blackProfile;
    
    // Timer update thread
    private Timer timerUpdateThread;
    
    // Piece images cache
    private java.util.Map<String, ImageIcon> pieceImages;

    public ChessGUI() {
        this(null, null, false);
    }
    
    public ChessGUI(String whiteName, String blackName, boolean useEngine) {
        this.board = new Board();
        this.whitePlayer = new Player(Color.WHITE);
        this.blackPlayer = new Player(Color.BLACK);
        this.currentPlayer = whitePlayer;
        this.gameOver = false;
        this.squares = new JButton[8][8];
        this.selected = null;

        setTitle("Java Chess v3.0");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent event) {
                closing = true;
                if (timerUpdateThread != null) timerUpdateThread.stop();
                if (evaluationWorker != null) evaluationWorker.cancel(true);
                if (engine != null) java.util.concurrent.CompletableFuture.runAsync(engine::shutdown);
            }
        });
        setLayout(new BorderLayout(10, 10));

        // Initialize game features
        moveHistory = new MoveHistory();
        gameTimer = new GameTimer(5 * 60 * 1000, 0); // 5 minutes per player
        drawChecker = new DrawChecker(moveHistory);
        drawChecker.recordInitialPosition(board.getRepetitionKey());
        ratingSystem = new RatingSystem();
        
        // Set up player names and profiles
        String wName = (whiteName != null) ? whiteName : "White";
        String bName = (blackName != null) ? blackName : "Black";
        whiteProfile = new PlayerProfile(wName);
        blackProfile = new PlayerProfile(bName);
        
        // Load piece images
        loadPieceImages();
        
        // Start timer update thread
        startTimerThread();

        // Create top panel with status and ratings
        JPanel topPanel = createTopPanel();
        add(topPanel, BorderLayout.NORTH);

        // Create main game area (board + info panels)
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        
        // Left side: board and move history
        JPanel leftPanel = new JPanel(new BorderLayout(5, 5));
        JPanel boardPanel = new JPanel(new GridLayout(8, 8));
        initializeBoardUI(boardPanel);
        leftPanel.add(boardPanel, BorderLayout.CENTER);
        
        // Move history panel
        moveHistoryArea = new JTextArea(8, 20);
        moveHistoryArea.setEditable(false);
        moveHistoryArea.setFont(new Font("Courier", Font.PLAIN, 12));
        JScrollPane historyScroll = new JScrollPane(moveHistoryArea);
        historyScroll.setBorder(new TitledBorder("Move History"));
        leftPanel.add(historyScroll, BorderLayout.SOUTH);
        
        mainPanel.add(leftPanel, BorderLayout.CENTER);
        
        // Right side: analysis and opening info
        JPanel rightPanel = new JPanel(new BorderLayout(5, 5));
        rightPanel.setPreferredSize(new Dimension(300, 500));
        
        // Engine evaluation label
        engineEvalLabel = new JLabel("Engine: --", SwingConstants.CENTER);
        engineEvalLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        rightPanel.add(engineEvalLabel, BorderLayout.NORTH);
        
        // Opening label
        openingLabel = new JLabel("Opening: Starting Position", SwingConstants.CENTER);
        openingLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        rightPanel.add(openingLabel, BorderLayout.NORTH);
        
        // Analysis area
        analysisArea = new JTextArea(15, 25);
        analysisArea.setEditable(false);
        analysisArea.setFont(new Font("Courier", Font.PLAIN, 11));
        analysisArea.setLineWrap(true);
        analysisArea.setWrapStyleWord(true);
        JScrollPane analysisScroll = new JScrollPane(analysisArea);
        analysisScroll.setBorder(new TitledBorder("Game Analysis"));
        rightPanel.add(analysisScroll, BorderLayout.CENTER);
        
        mainPanel.add(rightPanel, BorderLayout.EAST);
        add(mainPanel, BorderLayout.CENTER);
        
        // Bottom panel with game control buttons
        JPanel controlPanel = new JPanel(new GridLayout(1, 2, 20, 0));
        controlPanel.setBorder(new javax.swing.border.EmptyBorder(10, 10, 10, 10));
        
        JButton resignButton = new JButton("Resign");
        resignButton.setFont(new Font("SansSerif", Font.BOLD, 14));
        resignButton.addActionListener(e -> handleResign());
        controlPanel.add(resignButton);
        
        JButton drawButton = new JButton("Offer Draw");
        drawButton.setFont(new Font("SansSerif", Font.BOLD, 14));
        drawButton.addActionListener(e -> handleOfferDraw());
        controlPanel.add(drawButton);
        
        add(controlPanel, BorderLayout.SOUTH);

        setSize(1200, 750);
        setResizable(true);
        setLocationRelativeTo(null);
        refreshBoard();
        refreshDisplay();
        if (useEngine) initializeEngineAsync();
    }

    private void initializeEngineAsync() {
        engineEvalLabel.setText("Engine: starting...");
        record Ready(ChessEngine engine, OpeningBook book) {}
        new javax.swing.SwingWorker<Ready, Void>() {
            @Override protected Ready doInBackground() throws Exception {
                ChessEngine e = new ChessEngine();
                try {
                    OpeningBook book = new OpeningBook("./database");
                    book.loadOpeningBook();
                    return new Ready(e, book);
                } catch (Exception ex) { e.shutdown(); throw ex; }
            }
            @Override protected void done() {
                try {
                    Ready ready = get();
                    if (closing) { java.util.concurrent.CompletableFuture.runAsync(ready.engine()::shutdown); return; }
                    engine = ready.engine(); openingBook = ready.book();
                    gameAnalysis = new GameAnalysis(engine, moveHistory);
                    refreshDisplay();
                } catch (Exception ex) { engineEvalLabel.setText("Engine unavailable"); }
            }
        }.execute();
    }

    private JPanel createTopPanel() {
        JPanel topPanel = new JPanel(new BorderLayout(20, 0));
        
        // Status label
        statusLabel = new JLabel("White's turn", SwingConstants.CENTER);
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
        topPanel.add(statusLabel, BorderLayout.CENTER);
        
        // Player info panel
        JPanel playerPanel = new JPanel(new GridLayout(1, 4, 20, 0));
        
        whiteRatingLabel = new JLabel("White: 1600", SwingConstants.CENTER);
        whiteRatingLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        playerPanel.add(whiteRatingLabel);
        
        whiteTimerLabel = new JLabel("5:00", SwingConstants.CENTER);
        whiteTimerLabel.setFont(new Font("Courier", Font.BOLD, 14));
        playerPanel.add(whiteTimerLabel);
        
        blackTimerLabel = new JLabel("5:00", SwingConstants.CENTER);
        blackTimerLabel.setFont(new Font("Courier", Font.BOLD, 14));
        playerPanel.add(blackTimerLabel);
        
        blackRatingLabel = new JLabel("Black: 1600", SwingConstants.CENTER);
        blackRatingLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        playerPanel.add(blackRatingLabel);
        
        topPanel.add(playerPanel, BorderLayout.EAST);
        
        return topPanel;
    }

    private void initializeBoardUI(JPanel boardPanel) {
        Font pieceFont = new Font("DejaVu Sans", Font.PLAIN, 42);

        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                JButton button = new JButton();
                button.setFont(pieceFont);
                button.setPreferredSize(new java.awt.Dimension(64, 64));
                button.setMargin(new Insets(0, 0, 0, 0));
                button.setFocusPainted(false);
                button.setOpaque(true);
                button.setBorderPainted(false);

                java.awt.Color baseColor = ((row + col) % 2 == 0)
                        ? new java.awt.Color(240, 217, 181)
                        : new java.awt.Color(181, 136, 99);
                button.setBackground(baseColor);

                final int r = row;
                final int c = col;
                button.addActionListener(e -> handleSquareClick(r, c));

                squares[row][col] = button;
                boardPanel.add(button);
            }
        }
    }

    private void handleSquareClick(int row, int col) {
        if (gameOver) {
            return;
        }

        Position pos = new Position(row, col);
        Piece piece = board.getPiece(pos);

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
            highlightSelection(row, col, true);
            setStatus("Selected " + pos + ". Choose destination.");
            return;
        }

        if (selected.equals(pos)) {
            clearSelection();
            return;
        }

        Position from = selected;
        clearSelection();

        Piece movedPiece = board.getPiece(from);
        Piece capturedPiece = board.getCapturedPiece(from, pos);
        if (makeMove(from, pos)) {
            
            // Record move in history
            Move move = new Move(from, pos, movedPiece, capturedPiece);
            moveHistory.addMove(move);
            drawChecker.updateAfterMove(move, board.getRepetitionKey());
            
            // Check for draws
            if (drawChecker.isThreefoldRepetition() || drawChecker.isFivefoldRepetition()) {
                setStatus("Draw by repetition!");
                gameOver = true;
                refreshDisplay();
                return;
            }
            if (drawChecker.isFiftyMoveRuleDraw()) {
                setStatus("Draw by 50-move rule!");
                gameOver = true;
                refreshDisplay();
                return;
            }
            
            Color opponent = (currentPlayer.getColor() == Color.WHITE) ? Color.BLACK : Color.WHITE;
            if (isCheckmate(opponent)) {
                setStatus("Checkmate! " + currentPlayer.getColor() + " wins!");
                gameOver = true;
            } else if (isStalemate(opponent)) {
                setStatus("Stalemate! Game drawn.");
                gameOver = true;
            } else {
                switchPlayer();
                setStatus(currentPlayer.getColor() + "'s turn");
                // Start next player's timer
                gameTimer.start(currentPlayer.getColor());
            }
        } else if (!gameOver) {
            setStatus("Invalid move.");
        }

        refreshBoard();
        refreshDisplay();
    }

    private void highlightSelection(int row, int col, boolean selected) {
        JButton button = squares[row][col];
        if (selected) {
            button.setBorder(new LineBorder(java.awt.Color.YELLOW, 3));
        } else {
            button.setBorder(null);
        }
    }

    private void clearSelection() {
        if (selected != null) {
            highlightSelection(selected.getRow(), selected.getCol(), false);
            selected = null;
            setStatus(currentPlayer.getColor() + "'s turn");
        }
    }

    private void refreshBoard() {
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Piece piece = board.getPiece(new Position(row, col));
                JButton button = squares[row][col];
                
                if (piece == null) {
                    button.setText("");
                    button.setIcon(null);
                } else {
                    String imageName = getPieceImageName(piece);
                    ImageIcon icon = pieceImages != null ? pieceImages.get(imageName) : null;
                    
                    if (icon != null) {
                        button.setIcon(icon);
                        button.setText("");
                    } else {
                        button.setText(String.valueOf(piece.getSymbol()));
                        button.setIcon(null);
                    }
                }
            }
        }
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
            currentPlayer.getColor() + " - Are you sure you want to resign?",
            "Resign Game",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );
        
        if (confirm == JOptionPane.YES_OPTION) {
            Color winner = (currentPlayer.getColor() == Color.WHITE) ? Color.BLACK : Color.WHITE;
            setStatus(currentPlayer.getColor() + " resigned. " + winner + " wins!");
            gameOver = true;
            
            // Update ratings if available
            if (ratingSystem != null) {
                RatingSystem.GameResult result = (currentPlayer.getColor() == Color.WHITE) 
                    ? RatingSystem.GameResult.BLACK_WIN 
                    : RatingSystem.GameResult.WHITE_WIN;
                ratingSystem.recordGameResult(
                    whiteProfile.getPlayerName(), 
                    blackProfile.getPlayerName(), 
                    result
                );
                
                // Update profiles
                whiteProfile.setEloRating(ratingSystem.getPlayerRating(whiteProfile.getPlayerName()));
                blackProfile.setEloRating(ratingSystem.getPlayerRating(blackProfile.getPlayerName()));
                
                if (result == RatingSystem.GameResult.WHITE_WIN) {
                    whiteProfile.recordGameResult(PlayerProfile.GameOutcome.WIN);
                    blackProfile.recordGameResult(PlayerProfile.GameOutcome.LOSS);
                } else {
                    whiteProfile.recordGameResult(PlayerProfile.GameOutcome.LOSS);
                    blackProfile.recordGameResult(PlayerProfile.GameOutcome.WIN);
                }
                
                refreshDisplay();
            }
        }
    }
    
    private void handleOfferDraw() {
        if (gameOver) {
            JOptionPane.showMessageDialog(this, "Game is already over.", "Game Over", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        
        Color opponent = (currentPlayer.getColor() == Color.WHITE) ? Color.BLACK : Color.WHITE;
        
        int response = JOptionPane.showConfirmDialog(
            this,
            currentPlayer.getColor() + " offers a draw. Does " + opponent + " accept?",
            "Draw Offer",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.QUESTION_MESSAGE
        );
        
        if (response == JOptionPane.YES_OPTION) {
            setStatus("Draw agreed by both players.");
            gameOver = true;
            
            // Update ratings if available
            if (ratingSystem != null) {
                ratingSystem.recordGameResult(
                    whiteProfile.getPlayerName(), 
                    blackProfile.getPlayerName(), 
                    RatingSystem.GameResult.DRAW
                );
                
                // Update profiles
                whiteProfile.setEloRating(ratingSystem.getPlayerRating(whiteProfile.getPlayerName()));
                blackProfile.setEloRating(ratingSystem.getPlayerRating(blackProfile.getPlayerName()));
                whiteProfile.recordGameResult(PlayerProfile.GameOutcome.DRAW);
                blackProfile.recordGameResult(PlayerProfile.GameOutcome.DRAW);
                
                refreshDisplay();
            }
        } else {
            JOptionPane.showMessageDialog(
                this, 
                opponent + " declined the draw offer.", 
                "Draw Declined", 
                JOptionPane.INFORMATION_MESSAGE
            );
        }
    }
    
    private void requestEvaluation(String fen) {
        if (closing || engine == null || !engine.isEngineReady()) return;
        pendingFen = fen;
        if (evaluationWorker != null) return;
        final String requested = pendingFen;
        final java.util.List<Move> moves = moveHistory.getAllMoves();
        pendingFen = null;
        engineEvalLabel.setText("Engine: analyzing...");
        evaluationWorker = new javax.swing.SwingWorker<>() {
            @Override protected Evaluation doInBackground() throws Exception {
                int score = GameAnalysis.scoreForWhite(engine.evaluatePosition(requested), requested);
                return new Evaluation(score, gameAnalysis.analyzeGame(moves));
            }
            @Override protected void done() {
                try {
                    Evaluation result = get();
                    if (!closing && requested.equals(board.getFEN())) {
                        int score = result.score();
                        engineEvalLabel.setText("Engine (White): " + (Math.abs(score) >= 100000 ? (score > 0 ? "Mate +" : "Mate -") : (score >= 0 ? "+" : "") + score / 100.0));
                        var summary = result.summary();
                        analysisArea.setText(summary.toString() + "\nAnalyzed: " + summary.moveAnalyses.size() + "/" + summary.totalMoves);
                    }
                } catch (Exception ex) { engineEvalLabel.setText("Engine: error"); }
                finally {
                    evaluationWorker = null;
                    if (!closing && pendingFen != null && engine.isEngineReady()) requestEvaluation(pendingFen);
                }
            }
        };
        evaluationWorker.execute();
    }

    private void refreshDisplay() {
        // Update ratings
        whiteRatingLabel.setText(whiteProfile.getPlayerName() + ": " + whiteProfile.getEloRating());
        blackRatingLabel.setText(blackProfile.getPlayerName() + ": " + blackProfile.getEloRating());
        
        // Update move history
        String pgn = moveHistory.getPGNNotation();
        moveHistoryArea.setText(pgn.isEmpty() ? "[Game started]" : pgn);
        moveHistoryArea.setCaretPosition(Math.max(0, moveHistoryArea.getText().length() - 1));
        
        // Update engine evaluation if available
        if (engine != null) {
            requestEvaluation(board.getFEN());

            // Update opening name if available
            if (openingBook != null && moveHistory.getTotalMoves() > 0) {
                try {
                    OpeningBook.Opening opening = openingBook.findClosestOpening(
                        moveHistory.getPGNNotation()
                    );
                    if (opening != null) {
                        openingLabel.setText("Opening: " + opening.name + " (" + opening.ecoCode + ")");
                    }
                } catch (Exception e) {
                    openingLabel.setText("Opening: Analysis mode");
                }
            }
        }
        
        // Update timers
        updateTimerDisplay();
        
        if (gameAnalysis == null) analysisArea.setText("Analysis requires an available engine.");
    }

    private boolean makeMove(Position from, Position to) {
        Piece piece = board.getPiece(from);
        if (piece == null) {
            return false;
        }

        if (piece.getColor() != currentPlayer.getColor()) {
            return false;
        }

        if (!board.isLegalMove(from, to)) return false;
        Board.Promotion promotion = piece instanceof Pawn pawn && pawn.shouldPromote(to) ? choosePromotion() : Board.Promotion.QUEEN;
        if (gameOver) return false; // modal promotion dialog can dispatch timer events
        if (!gameTimer.completeMove(currentPlayer.getColor())) {
            gameOver = true;
            timerUpdateThread.stop();
            setStatus(currentPlayer.getColor() + " ran out of time!");
            return false;
        }
        if (board.movePiece(from, to, promotion)) {
            return true;
        }

        return false;
    }

    private Board.Promotion choosePromotion() {
        String[] options = {"Q", "R", "B", "N"};
        int choice = JOptionPane.showOptionDialog(this, "Promote pawn to:", "Pawn Promotion",
            JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
        return switch (choice) { case 1 -> Board.Promotion.ROOK; case 2 -> Board.Promotion.BISHOP;
            case 3 -> Board.Promotion.KNIGHT; default -> Board.Promotion.QUEEN; };
    }

    private void switchPlayer() {
        currentPlayer = (currentPlayer == whitePlayer) ? blackPlayer : whitePlayer;
    }

    private boolean isCheckmate(Color color) {
        return board.isInCheck(color) && !hasLegalMoves(color);
    }

    private boolean isStalemate(Color color) {
        return !board.isInCheck(color) && !hasLegalMoves(color);
    }

    private boolean hasLegalMoves(Color color) {
        return board.hasLegalMoves(color);
    }

    private void startTimerThread() {
        // Start timer for white player
        gameTimer.start(Color.WHITE);
        
        // Create timer update thread (updates display every 100ms)
        timerUpdateThread = new Timer(100, e -> {
            if (!gameOver) {
                updateTimerDisplay();
                
                // Check for timeout
                long whiteTime = gameTimer.getRemainingTime(Color.WHITE);
                long blackTime = gameTimer.getRemainingTime(Color.BLACK);
                
                if (whiteTime <= 0) {
                    gameOver = true;
                    gameTimer.pause();
                    setStatus("White ran out of time! Black wins!");
                    timerUpdateThread.stop();
                } else if (blackTime <= 0) {
                    gameOver = true;
                    gameTimer.pause();
                    setStatus("Black ran out of time! White wins!");
                    timerUpdateThread.stop();
                }
            }
        });
        timerUpdateThread.start();
    }
    
    private void updateTimerDisplay() {
        long whiteTime = gameTimer.getRemainingTime(Color.WHITE);
        long blackTime = gameTimer.getRemainingTime(Color.BLACK);
        
        whiteTimerLabel.setText(formatTime(whiteTime));
        blackTimerLabel.setText(formatTime(blackTime));
        
        // Highlight active player's timer
        if (!gameOver) {
            if (currentPlayer.getColor() == Color.WHITE) {
                whiteTimerLabel.setForeground(java.awt.Color.RED);
                blackTimerLabel.setForeground(java.awt.Color.BLACK);
            } else {
                whiteTimerLabel.setForeground(java.awt.Color.BLACK);
                blackTimerLabel.setForeground(java.awt.Color.RED);
            }
        }
    }
    
    private String formatTime(long milliseconds) {
        long seconds = milliseconds / 1000;
        long minutes = seconds / 60;
        seconds = seconds % 60;
        return String.format("%d:%02d", minutes, seconds);
    }
    
    private void loadPieceImages() {
        pieceImages = new java.util.HashMap<>();
        String basePath = "./Staunton-Pieces/Renders/Basic/Scaled/180/";
        
        // Check if images exist
        File imageDir = new File(basePath);
        if (!imageDir.exists()) {
            System.err.println("Piece images not found at: " + basePath);
            return;
        }
        
        try {
            // Load all piece images
            String[] pieces = {"King", "Queen", "Rook", "Bishop", "Knight", "Pawn"};
            String[] colors = {"White", "Black"};
            
            for (String color : colors) {
                for (String piece : pieces) {
                    String filename = basePath + color + "-" + piece + ".png";
                    File imageFile = new File(filename);
                    
                    if (imageFile.exists()) {
                        ImageIcon icon = new ImageIcon(filename);
                        // Scale to fit button (60x60)
                        Image scaledImage = icon.getImage().getScaledInstance(60, 60, Image.SCALE_SMOOTH);
                        pieceImages.put(color + piece, new ImageIcon(scaledImage));
                    }
                }
            }
            
            System.out.println("Loaded " + pieceImages.size() + " piece images");
        } catch (Exception e) {
            System.err.println("Error loading piece images: " + e.getMessage());
        }
    }
    
    private String getPieceImageName(Piece piece) {
        String color = (piece.getColor() == Color.WHITE) ? "White" : "Black";
        String type = piece.getClass().getSimpleName(); // King, Queen, etc.
        return color + type;
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            String whiteName = "White Player";
            String blackName = "Black Player";
            boolean useEngine = false;
            
            if (args.length >= 2) {
                whiteName = args[0];
                blackName = args[1];
            }
            if (args.length >= 3) {
                useEngine = Boolean.parseBoolean(args[2]);
            }
            
            ChessGUI gui = new ChessGUI(whiteName, blackName, useEngine);
            gui.setVisible(true);
        });
    }
}
