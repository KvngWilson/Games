package common;

/**
 * Publishes one terminal result per session to the authoritative rating store.
 */
public final class GameResultRecorder {

    private boolean recorded;

    public synchronized <C> boolean record(SessionOutcome<C> outcome, C white,
            RatingSystem ratings, String whiteName, String blackName) {
        if (recorded || outcome == null) {
            return false;
        }
        recorded = true;
        if (whiteName.equals(blackName)) {
            return false;
        }
        var result = outcome.winner() == null ? RatingSystem.GameResult.DRAW
                : outcome.winner().equals(white) ? RatingSystem.GameResult.WHITE_WIN
                : RatingSystem.GameResult.BLACK_WIN;
        ratings.recordGameResult(whiteName, blackName, result);
        return true;
    }
}
