package Shogi;

import java.io.Serializable;
import java.util.*;

/**
 * Represents a chess player with profile, stats, and preferences
 */
public class PlayerProfile implements Serializable {
    private String playerName;
    private int eloRating;
    private int totalGamesPlayed;
    private int wins;
    private int losses;
    private int draws;
    private List<String> favoriteOpenings;
    private int preferredTimeControl; // Milliseconds
    private int skillLevel; // For computer opponent (0-20)
    private Date createdDate;
    private Date lastActiveDate;
    private Map<String, Object> preferences;
    
    /**
     * Create new player profile
     */
    public PlayerProfile(String playerName) {
        this.playerName = playerName;
        this.eloRating = 1600; // Standard starting rating
        this.totalGamesPlayed = 0;
        this.wins = 0;
        this.losses = 0;
        this.draws = 0;
        this.favoriteOpenings = new ArrayList<>();
        this.preferredTimeControl = 5 * 60 * 1000; // 5 minutes default
        this.skillLevel = 15; // Medium-strong computer
        this.createdDate = new Date();
        this.lastActiveDate = new Date();
        this.preferences = new HashMap<>();
    }
    
    /**
     * Get player name
     */
    public String getPlayerName() {
        return playerName;
    }
    
    /**
     * Get current Elo rating
     */
    public int getEloRating() {
        return eloRating;
    }
    
    /**
     * Update Elo rating
     */
    public void setEloRating(int rating) {
        this.eloRating = rating;
        this.lastActiveDate = new Date();
    }
    
    /**
     * Record a game result
     */
    public void recordGameResult(GameOutcome outcome) {
        totalGamesPlayed++;
        switch (outcome) {
            case WIN:
                wins++;
                eloRating += 20; // Simplified rating increase
                break;
            case LOSS:
                losses++;
                eloRating -= 20; // Simplified rating decrease
                break;
            case DRAW:
                draws++;
                break;
        }
        this.lastActiveDate = new Date();
    }
    
    /**
     * Get win percentage
     */
    public double getWinPercentage() {
        return totalGamesPlayed > 0 ? (100.0 * wins / totalGamesPlayed) : 0;
    }
    
    /**
     * Get loss percentage
     */
    public double getLossPercentage() {
        return totalGamesPlayed > 0 ? (100.0 * losses / totalGamesPlayed) : 0;
    }
    
    /**
     * Get draw percentage
     */
    public double getDrawPercentage() {
        return totalGamesPlayed > 0 ? (100.0 * draws / totalGamesPlayed) : 0;
    }
    
    /**
     * Get total games played
     */
    public int getTotalGamesPlayed() {
        return totalGamesPlayed;
    }
    
    /**
     * Get wins
     */
    public int getWins() {
        return wins;
    }
    
    /**
     * Get losses
     */
    public int getLosses() {
        return losses;
    }
    
    /**
     * Get draws
     */
    public int getDraws() {
        return draws;
    }
    
    /**
     * Add favorite opening
     */
    public void addFavoriteOpening(String opening) {
        if (!favoriteOpenings.contains(opening)) {
            favoriteOpenings.add(opening);
        }
    }
    
    /**
     * Get favorite openings
     */
    public List<String> getFavoriteOpenings() {
        return new ArrayList<>(favoriteOpenings);
    }
    
    /**
     * Set preferred time control
     */
    public void setPreferredTimeControl(int milliseconds) {
        this.preferredTimeControl = milliseconds;
    }
    
    /**
     * Get preferred time control
     */
    public int getPreferredTimeControl() {
        return preferredTimeControl;
    }
    
    /**
     * Set computer skill level (0-20)
     */
    public void setComputerSkillLevel(int level) {
        if (level < 0 || level > 20) {
            throw new IllegalArgumentException("Skill level must be 0-20");
        }
        this.skillLevel = level;
    }
    
    /**
     * Get computer skill level
     */
    public int getComputerSkillLevel() {
        return skillLevel;
    }
    
    /**
     * Get player rating category
     */
    public String getRatingCategory() {
        if (eloRating < 1200) {
            return "Beginner";
        } else if (eloRating < 1400) {
            return "Novice";
        } else if (eloRating < 1600) {
            return "Intermediate";
        } else if (eloRating < 1800) {
            return "Advanced";
        } else if (eloRating < 2000) {
            return "Expert";
        } else if (eloRating < 2200) {
            return "Master";
        } else {
            return "Grand Master";
        }
    }
    
    /**
     * Set preference
     */
    public void setPreference(String key, Object value) {
        preferences.put(key, value);
    }
    
    /**
     * Get preference
     */
    public Object getPreference(String key) {
        return preferences.get(key);
    }
    
    /**
     * Get last active date
     */
    public Date getLastActiveDate() {
        return lastActiveDate;
    }
    
    /**
     * Get created date
     */
    public Date getCreatedDate() {
        return createdDate;
    }
    
    /**
     * Get player summary
     */
    public String getSummary() {
        return String.format(
            "%s (%s, Rating: %d, Games: %d, W: %d D: %d L: %d, %.1f%% win)",
            playerName, getRatingCategory(), eloRating, totalGamesPlayed,
            wins, draws, losses, getWinPercentage());
    }
    
    /**
     * Get detailed profile
     */
    public String getDetailedProfile() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== Player Profile ===\n");
        sb.append("Name: ").append(playerName).append("\n");
        sb.append("Category: ").append(getRatingCategory()).append("\n");
        sb.append("Elo Rating: ").append(eloRating).append("\n");
        sb.append("Total Games: ").append(totalGamesPlayed).append("\n");
        sb.append("Record: ").append(wins).append("W - ").append(draws).append("D - ")
            .append(losses).append("L\n");
        sb.append("Win Rate: ").append(String.format("%.1f%%", getWinPercentage())).append("\n");
        sb.append("Draw Rate: ").append(String.format("%.1f%%", getDrawPercentage())).append("\n");
        sb.append("Loss Rate: ").append(String.format("%.1f%%", getLossPercentage())).append("\n");
        
        if (!favoriteOpenings.isEmpty()) {
            sb.append("Favorite Openings: ").append(String.join(", ", favoriteOpenings)).append("\n");
        }
        
        sb.append("Preferred Time Control: ")
            .append(preferredTimeControl / 60000).append(" min\n");
        sb.append("Computer Skill Level: ").append(skillLevel).append("/20\n");
        sb.append("Member Since: ").append(createdDate).append("\n");
        sb.append("Last Active: ").append(lastActiveDate);
        
        return sb.toString();
    }
    
    /**
     * Game outcome enumeration
     */
    public enum GameOutcome {
        WIN,
        LOSS,
        DRAW
    }
    
    @Override
    public String toString() {
        return getSummary();
    }
}
