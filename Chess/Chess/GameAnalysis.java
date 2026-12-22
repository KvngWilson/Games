package Chess;

import java.io.IOException;
import java.util.*;

/**
 * Provides comprehensive game analysis using chess engine
 */
public class GameAnalysis {
    private ChessEngine engine;
    private List<MoveAnalysis> moveAnalyses;
    private final List<Move> cachedMoves = new ArrayList<>();
    private Board cachedBoard = new Board();
    private MoveHistory moveHistory;
    
    /**
     * Create game analysis with engine
     */
    public GameAnalysis(ChessEngine engine, MoveHistory moveHistory) {
        this.engine = engine;
        this.moveHistory = moveHistory;
        this.moveAnalyses = new ArrayList<>();
    }
    
    /**
     * Analyze a single move
     */
    public MoveAnalysis analyzeMove(Move move, Board boardBeforeMove, Board boardAfterMove) {
        try {
            String fenBefore = boardBeforeMove.getFEN();
            String fenAfter = boardAfterMove.getFEN();
            
            // Get engine evaluation before move
            int scoreBefore = scoreForWhite(engine.evaluatePosition(fenBefore), fenBefore);
            
            // Get engine evaluation after move
            int scoreAfter = scoreForWhite(engine.evaluatePosition(fenAfter), fenAfter);
            
            // Determine if move was good/bad
            boolean isForWhite = move.getMovedPiece().getColor() == Color.WHITE;
            int scoreChange = isForWhite ? (scoreAfter - scoreBefore) : (scoreBefore - scoreAfter);
            
            // Get best move according to engine
            String bestMove = engine.getBestMove(fenBefore);
            boolean isBestMove = bestMove != null && bestMove.equals(move.uci());
            
            // Get full analysis
            ChessEngine.AnalysisResult analysis = engine.analyzePosition(fenBefore, 20);
            
            MoveAnalysis moveAnalysis = new MoveAnalysis();
            moveAnalysis.move = move;
            moveAnalysis.scoreBeforeCP = scoreBefore;
            moveAnalysis.scoreAfterCP = scoreAfter;
            moveAnalysis.scoreChangeCP = scoreChange;
            moveAnalysis.engineEvaluation = analysis;
            moveAnalysis.isBestMove = isBestMove;
            moveAnalysis.isBlunder = scoreChange < -200; // Blunder if loses 2 pawns
            moveAnalysis.isMistake = scoreChange < -100 && scoreChange >= -200; // Mistake if loses 1 pawn
            moveAnalysis.isGoodMove = scoreChange > 50;
            moveAnalysis.isExcellentMove = scoreChange > 200;
            
            return moveAnalysis;
            
        } catch (IOException e) {
            System.err.println("Error analyzing move: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * Analyze entire game
     */
    public static int scoreForWhite(int score, String fen) {
        return fen.split("\\s+")[1].equals("b") ? -score : score;
    }

    public GameAnalysisResult analyzeGame(Board board) {
        return analyzeGame(moveHistory.getAllMoves());
    }

    /** Called by one worker; an unchanged history prefix is never searched again. */
    public synchronized GameAnalysisResult analyzeGame(List<Move> moves) {
        GameAnalysisResult result = new GameAnalysisResult();
        result.totalMoves = moves.size();
        if (moves.size() < cachedMoves.size() || !moves.subList(0,cachedMoves.size()).equals(cachedMoves)) {
            cachedMoves.clear(); moveAnalyses.clear(); cachedBoard = new Board();
        }
        for (int i=cachedMoves.size(); i<moves.size(); i++) {
            if (Thread.currentThread().isInterrupted()) break;
            Move move = moves.get(i);
            Board next = cachedBoard.clone();
            if (!next.movePiece(move.getFrom(), move.getTo(),move.getPromotion()==null?Board.Promotion.QUEEN:move.getPromotion())) break;
            MoveAnalysis analysis = analyzeMove(move, cachedBoard, next);
            if (analysis == null) break;
            cachedMoves.add(move);
            moveAnalyses.add(analysis);
            cachedBoard = next;
        }
        result.moveAnalyses = new ArrayList<>(moveAnalyses);
        result.calculateStatistics();
        return result;
    }
    
    /**
     * Get suggested best move for a position
     */
    public String getSuggestedMove(String fen) throws IOException {
        return engine.getBestMoveWithTime(fen);
    }
    
    /**
     * Analyze position and provide recommendations
     */
    public PositionAnalysis analyzePosition(String fen) {
        try {
            PositionAnalysis analysis = new PositionAnalysis();
            
            // Get engine analysis
            ChessEngine.AnalysisResult engineAnalysis = engine.analyzePosition(fen, 20);
            analysis.engineAnalysis = engineAnalysis;
            
            // Get best move
            analysis.bestMove = engine.getBestMove(fen);
            
            // Get score
            analysis.scoreCP = scoreForWhite(engine.evaluatePosition(fen), fen);
            
            // Determine position type
            if (Math.abs(analysis.scoreCP) > 500) {
                analysis.positionType = analysis.scoreCP > 0 ? "White Winning" : "Black Winning";
            } else if (Math.abs(analysis.scoreCP) > 200) {
                analysis.positionType = analysis.scoreCP > 0 ? "White Better" : "Black Better";
            } else if (Math.abs(analysis.scoreCP) > 50) {
                analysis.positionType = analysis.scoreCP > 0 ? "White Slightly Better" : "Black Slightly Better";
            } else {
                analysis.positionType = "Roughly Equal";
            }
            
            return analysis;
            
        } catch (IOException e) {
            System.err.println("Error analyzing position: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * Get all move analyses
     */
    public List<MoveAnalysis> getMoveAnalyses() {
        return new ArrayList<>(moveAnalyses);
    }
    
    /**
     * Get analysis of a specific move
     */
    public MoveAnalysis getMoveAnalysis(int moveIndex) {
        if (moveIndex >= 0 && moveIndex < moveAnalyses.size()) {
            return moveAnalyses.get(moveIndex);
        }
        return null;
    }
    
    /**
     * Get blunders in game
     */
    public List<MoveAnalysis> getBlunders() {
        List<MoveAnalysis> blunders = new ArrayList<>();
        for (MoveAnalysis analysis : moveAnalyses) {
            if (analysis.isBlunder) {
                blunders.add(analysis);
            }
        }
        return blunders;
    }
    
    /**
     * Get mistakes in game
     */
    public List<MoveAnalysis> getMistakes() {
        List<MoveAnalysis> mistakes = new ArrayList<>();
        for (MoveAnalysis analysis : moveAnalyses) {
            if (analysis.isMistake) {
                mistakes.add(analysis);
            }
        }
        return mistakes;
    }
    
    /**
     * Get best moves in game
     */
    public List<MoveAnalysis> getBestMoves() {
        List<MoveAnalysis> bestMoves = new ArrayList<>();
        for (MoveAnalysis analysis : moveAnalyses) {
            if (analysis.isExcellentMove) {
                bestMoves.add(analysis);
            }
        }
        return bestMoves;
    }
    
    /**
     * Analysis of a single move
     */
    public static class MoveAnalysis {
        public Move move;
        public int scoreBeforeCP; // Score before move (centipawns)
        public int scoreAfterCP; // Score after move (centipawns)
        public int scoreChangeCP; // Change in score
        public ChessEngine.AnalysisResult engineEvaluation;
        public String bestMoveAlternative; // What the engine would play instead
        public boolean isBestMove;
        public boolean isBlunder; // Huge mistake (-2+ pawns)
        public boolean isMistake; // Bad move (-1 pawn)
        public boolean isGoodMove; // Improves position (+0.5 pawn)
        public boolean isExcellentMove; // Great move (+2+ pawns)
        
        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append("Move: ").append(move.toString()).append("\n");
            sb.append("Score: ");
            if (scoreChangeCP > 0) {
                sb.append("+");
            }
            sb.append(scoreChangeCP / 100.0).append(" pawns\n");
            
            if (isBlunder) {
                sb.append("Evaluation: BLUNDER!\n");
            } else if (isMistake) {
                sb.append("Evaluation: Mistake\n");
            } else if (isExcellentMove) {
                sb.append("Evaluation: Excellent!\n");
            } else if (isGoodMove) {
                sb.append("Evaluation: Good\n");
            } else if (isBestMove) {
                sb.append("Evaluation: Best Move\n");
            } else {
                sb.append("Evaluation: OK\n");
            }
            
            return sb.toString();
        }
    }
    
    /**
     * Analysis of entire game
     */
    public static class GameAnalysisResult {
        public int totalMoves;
        public List<MoveAnalysis> moveAnalyses;
        public int blunderCount;
        public int mistakeCount;
        public int goodMoveCount;
        public int excellentMoveCount;
        public int bestMoveCount;
        public double averageScore;
        public int worstMove; // Index of worst move
        public int bestMove; // Index of best move
        
        public void calculateStatistics() {
            blunderCount = 0;
            mistakeCount = 0;
            goodMoveCount = 0;
            excellentMoveCount = 0;
            bestMoveCount = 0;
            double totalScore = 0;
            int worstScore = 0;
            int bestScore = 0;
            worstMove = -1;
            bestMove = -1;
            
            for (int i = 0; i < moveAnalyses.size(); i++) {
                MoveAnalysis analysis = moveAnalyses.get(i);
                
                if (analysis.isBlunder) blunderCount++;
                if (analysis.isMistake) mistakeCount++;
                if (analysis.isGoodMove) goodMoveCount++;
                if (analysis.isExcellentMove) excellentMoveCount++;
                if (analysis.isBestMove) bestMoveCount++;
                
                totalScore += Math.abs(analysis.scoreChangeCP);
                
                if (analysis.scoreChangeCP < worstScore) {
                    worstScore = analysis.scoreChangeCP;
                    worstMove = i;
                }
                if (analysis.scoreChangeCP > bestScore) {
                    bestScore = analysis.scoreChangeCP;
                    bestMove = i;
                }
            }
            
            averageScore = moveAnalyses.isEmpty() ? 0 : totalScore / moveAnalyses.size() / 100.0;
        }
        
        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append("=== Game Analysis Summary ===\n");
            sb.append("Total Moves: ").append(totalMoves).append("\n");
            sb.append("Blunders: ").append(blunderCount).append("\n");
            sb.append("Mistakes: ").append(mistakeCount).append("\n");
            sb.append("Good Moves: ").append(goodMoveCount).append("\n");
            sb.append("Excellent Moves: ").append(excellentMoveCount).append("\n");
            sb.append("Best Moves: ").append(bestMoveCount).append("\n");
            sb.append("Average Move Impact: ").append(String.format("%.2f", averageScore)).append(" pawns");
            return sb.toString();
        }
    }
    
    /**
     * Analysis of a position
     */
    public static class PositionAnalysis {
        public ChessEngine.AnalysisResult engineAnalysis;
        public String bestMove;
        public int scoreCP;
        public String positionType;
        
        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append("=== Position Analysis ===\n");
            sb.append("Position Type: ").append(positionType).append("\n");
            sb.append("Score: ").append(scoreCP / 100.0).append(" pawns\n");
            sb.append("Best Move: ").append(bestMove).append("\n");
            if (engineAnalysis != null) {
                sb.append(engineAnalysis.toString());
            }
            return sb.toString();
        }
    }
}
