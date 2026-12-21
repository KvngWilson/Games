package common;

import java.io.Serializable;

/**
 * Player profile for tracking statistics and information
 */
public class PlayerProfile implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String playerName;
    private int wins;
    private int losses;
    private int draws;
    private int eloRating;
    private long totalGameTime; // milliseconds
    private int gamesPlayed;

    public PlayerProfile(String playerName) {
        this(playerName, 1600); // Default ELO rating
    }

    public PlayerProfile(String playerName, int initialRating) {
        this.playerName = playerName;
        this.eloRating = initialRating;
        this.wins = 0;
        this.losses = 0;
        this.draws = 0;
        this.totalGameTime = 0;
        this.gamesPlayed = 0;
    }

    public String getPlayerName() {
        return playerName;
    }

    public int getEloRating() {
        return eloRating;
    }

    public void setEloRating(int rating) {
        this.eloRating = rating;
    }

    public int getWins() {
        return wins;
    }

    public int getLosses() {
        return losses;
    }

    public int getDraws() {
        return draws;
    }

    public int getGamesPlayed() {
        return gamesPlayed;
    }

    public void recordWin(long gameTimeMs) {
        wins++;
        gamesPlayed++;
        totalGameTime += gameTimeMs;
    }

    public void recordLoss(long gameTimeMs) {
        losses++;
        gamesPlayed++;
        totalGameTime += gameTimeMs;
    }

    public void recordDraw(long gameTimeMs) {
        draws++;
        gamesPlayed++;
        totalGameTime += gameTimeMs;
    }

    public double getWinRate() {
        if (gamesPlayed == 0) return 0.0;
        return (double) wins / gamesPlayed;
    }

    public long getAverageGameTime() {
        if (gamesPlayed == 0) return 0;
        return totalGameTime / gamesPlayed;
    }

    @Override
    public String toString() {
        return String.format("%s (Rating: %d, W/L/D: %d/%d/%d)",
                playerName, eloRating, wins, losses, draws);
    }
}
