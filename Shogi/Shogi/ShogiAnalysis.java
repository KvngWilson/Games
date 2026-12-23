package Shogi;

import java.io.IOException;

/**
 * Provides engine-based analysis for Shogi positions and moves using USI
 * engines (e.g., Apery).
 */
public class ShogiAnalysis {

    private final ShogiEngine engine;

    public ShogiAnalysis(ShogiEngine engine) {
        this.engine = engine;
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

    public static class PositionAnalysis {

        public ShogiEngine.AnalysisResult engineAnalysis;
        public String bestMove;
        public int scoreCP;
        public String positionType;
    }
}
