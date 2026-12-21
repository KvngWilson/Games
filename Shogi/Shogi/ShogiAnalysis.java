package Shogi;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Provides engine-based analysis for Shogi positions and moves using USI engines (e.g., Apery).
 */
public class ShogiAnalysis {
    private final ShogiEngine engine;
    private final MoveHistory moveHistory;
    private final List<MoveAnalysis> moveAnalyses;

    public ShogiAnalysis(ShogiEngine engine, MoveHistory moveHistory) {
        this.engine = engine;
        this.moveHistory = moveHistory;
        this.moveAnalyses = new ArrayList<>();
    }

    /**
     * Analyze a single move using SFEN strings for before/after positions.
     */
    public MoveAnalysis analyzeMove(String sfenBefore, String sfenAfter, Move move, Color mover) {
        try {
            int scoreBefore = scoreForSente(engine.evaluatePosition(sfenBefore), sideToMoveFromSfen(sfenBefore));
            int scoreAfter = scoreForSente(engine.evaluatePosition(sfenAfter), sideToMoveFromSfen(sfenAfter));

            int scoreChange = (mover == Color.BLACK)
                ? (scoreAfter - scoreBefore)
                : (scoreBefore - scoreAfter);

            String bestMove = engine.getBestMove(sfenBefore);
            ShogiEngine.AnalysisResult analysis = engine.analyzePosition(sfenBefore, 12);

            MoveAnalysis moveAnalysis = new MoveAnalysis();
            moveAnalysis.move = move;
            moveAnalysis.scoreBeforeCP = scoreBefore;
            moveAnalysis.scoreAfterCP = scoreAfter;
            moveAnalysis.scoreChangeCP = scoreChange;
            moveAnalysis.engineEvaluation = analysis;
            moveAnalysis.bestMoveAlternative = bestMove;
            moveAnalysis.isBestMove = false; // USI move matching requires coordinate conversion
            moveAnalysis.isBlunder = scoreChange < -200;
            moveAnalysis.isMistake = scoreChange < -100 && scoreChange >= -200;
            moveAnalysis.isGoodMove = scoreChange > 50;
            moveAnalysis.isExcellentMove = scoreChange > 200;

            moveAnalyses.add(moveAnalysis);
            return moveAnalysis;
        } catch (IOException e) {
            System.err.println("Error analyzing move: " + e.getMessage());
            return null;
        }
    }

    /**
     * Analyze current position and provide recommendations.
     */
    public PositionAnalysis analyzePosition(String sfen) {
        try {
            PositionAnalysis analysis = new PositionAnalysis();
            analysis.engineAnalysis = engine.analyzePosition(sfen, 12);
            analysis.bestMove = engine.getBestMoveWithTime(sfen);
            analysis.scoreCP = scoreForSente(engine.evaluatePosition(sfen), sideToMoveFromSfen(sfen));

            if (analysis.engineAnalysis != null && analysis.engineAnalysis.mateIn != 0) {
                analysis.positionType = analysis.engineAnalysis.mateIn > 0
                    ? "Sente Mating"
                    : "Gote Mating";
            } else if (Math.abs(analysis.scoreCP) > 600) {
                analysis.positionType = analysis.scoreCP > 0 ? "Sente Winning" : "Gote Winning";
            } else if (Math.abs(analysis.scoreCP) > 250) {
                analysis.positionType = analysis.scoreCP > 0 ? "Sente Better" : "Gote Better";
            } else if (Math.abs(analysis.scoreCP) > 60) {
                analysis.positionType = analysis.scoreCP > 0 ? "Sente Slightly Better" : "Gote Slightly Better";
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
     * Analyze entire game using a list of SFEN positions.
     */
    public GameAnalysisResult analyzeGame(List<String> sfenPositions, Color firstPlayer) {
        GameAnalysisResult result = new GameAnalysisResult();
        result.totalMoves = moveHistory.getTotalMoves();
        result.moveAnalyses = new ArrayList<>();

        if (sfenPositions == null || sfenPositions.size() < 2) {
            return result;
        }

        try {
            for (int i = 0; i < moveHistory.getAllMoves().size(); i++) {
                String before = sfenPositions.get(i);
                String after = sfenPositions.get(i + 1);
                Color mover = (i % 2 == 0) ? firstPlayer : opposite(firstPlayer);

                MoveAnalysis analysis = analyzeMove(before, after, moveHistory.getMove(i), mover);
                if (analysis != null) {
                    result.moveAnalyses.add(analysis);
                }
            }

            result.calculateStatistics();
        } catch (Exception e) {
            System.err.println("Error analyzing game: " + e.getMessage());
        }

        return result;
    }

    public List<MoveAnalysis> getMoveAnalyses() {
        return new ArrayList<>(moveAnalyses);
    }

    public MoveAnalysis getMoveAnalysis(int moveIndex) {
        if (moveIndex >= 0 && moveIndex < moveAnalyses.size()) {
            return moveAnalyses.get(moveIndex);
        }
        return null;
    }

    public List<MoveAnalysis> getBlunders() {
        List<MoveAnalysis> blunders = new ArrayList<>();
        for (MoveAnalysis analysis : moveAnalyses) {
            if (analysis.isBlunder) {
                blunders.add(analysis);
            }
        }
        return blunders;
    }

    public List<MoveAnalysis> getMistakes() {
        List<MoveAnalysis> mistakes = new ArrayList<>();
        for (MoveAnalysis analysis : moveAnalyses) {
            if (analysis.isMistake) {
                mistakes.add(analysis);
            }
        }
        return mistakes;
    }

    public List<MoveAnalysis> getBestMoves() {
        List<MoveAnalysis> bestMoves = new ArrayList<>();
        for (MoveAnalysis analysis : moveAnalyses) {
            if (analysis.isExcellentMove) {
                bestMoves.add(analysis);
            }
        }
        return bestMoves;
    }

    private String sideToMoveFromSfen(String sfen) {
        if (sfen == null) {
            return "b";
        }
        String[] parts = sfen.trim().split("\\s+");
        if (parts.length >= 2) {
            return parts[1];
        }
        return "b";
    }

    private int scoreForSente(int score, String sideToMove) {
        return "b".equals(sideToMove) ? score : -score;
    }

    private Color opposite(Color color) {
        return color == Color.BLACK ? Color.WHITE : Color.BLACK;
    }

    public static class MoveAnalysis {
        public Move move;
        public int scoreBeforeCP;
        public int scoreAfterCP;
        public int scoreChangeCP;
        public ShogiEngine.AnalysisResult engineEvaluation;
        public String bestMoveAlternative;
        public boolean isBestMove;
        public boolean isBlunder;
        public boolean isMistake;
        public boolean isGoodMove;
        public boolean isExcellentMove;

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
            } else {
                sb.append("Evaluation: OK\n");
            }

            return sb.toString();
        }
    }

    public static class GameAnalysisResult {
        public int totalMoves;
        public List<MoveAnalysis> moveAnalyses;
        public int blunderCount;
        public int mistakeCount;
        public int goodMoveCount;
        public int excellentMoveCount;
        public double averageScore;

        public void calculateStatistics() {
            if (moveAnalyses == null || moveAnalyses.isEmpty()) {
                return;
            }

            int totalScore = 0;
            for (MoveAnalysis analysis : moveAnalyses) {
                if (analysis.isBlunder) blunderCount++;
                if (analysis.isMistake) mistakeCount++;
                if (analysis.isGoodMove) goodMoveCount++;
                if (analysis.isExcellentMove) excellentMoveCount++;
                totalScore += analysis.scoreChangeCP;
            }

            averageScore = totalScore / (double) moveAnalyses.size();
        }
    }

    public static class PositionAnalysis {
        public ShogiEngine.AnalysisResult engineAnalysis;
        public String bestMove;
        public int scoreCP;
        public String positionType;
    }
}
