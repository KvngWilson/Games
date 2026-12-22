package common;

/** One result per session, independently of terminal reason or UI callbacks. */
public final class GameResultRecorder {
    private boolean recorded;
    public synchronized <C> boolean record(SessionOutcome<C> outcome,C white,LocalRatingSystem ratings,
            LocalPlayerProfile whiteProfile,LocalPlayerProfile blackProfile) {
        if (recorded || outcome==null) return false;
        recorded=true;
        if (whiteProfile.getPlayerName().equals(blackProfile.getPlayerName())) return false;
        var result=outcome.winner()==null ? LocalRatingSystem.GameResult.DRAW :
            outcome.winner().equals(white) ? LocalRatingSystem.GameResult.WHITE_WIN : LocalRatingSystem.GameResult.BLACK_WIN;
        String w=whiteProfile.getPlayerName(), b=blackProfile.getPlayerName();
        ratings.registerPlayer(w,whiteProfile.getEloRating()); ratings.registerPlayer(b,blackProfile.getEloRating());
        ratings.recordGameResult(w,b,result);
        whiteProfile.recordGameResult(result==LocalRatingSystem.GameResult.DRAW ? LocalPlayerProfile.GameOutcome.DRAW :
                result==LocalRatingSystem.GameResult.WHITE_WIN ? LocalPlayerProfile.GameOutcome.WIN : LocalPlayerProfile.GameOutcome.LOSS);
        blackProfile.recordGameResult(result==LocalRatingSystem.GameResult.DRAW ? LocalPlayerProfile.GameOutcome.DRAW :
                result==LocalRatingSystem.GameResult.BLACK_WIN ? LocalPlayerProfile.GameOutcome.WIN : LocalPlayerProfile.GameOutcome.LOSS);
        whiteProfile.setEloRating(ratings.getPlayerRating(w)); blackProfile.setEloRating(ratings.getPlayerRating(b));
        return true;
    }
}
