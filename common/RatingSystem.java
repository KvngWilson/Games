package common;

import java.io.*;
import java.util.*;

/**
 * Generic ELO rating system for any board game
 * Maintains player ratings and handles game results
 */
public class RatingSystem implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final int DEFAULT_RATING = 1600;
    private static final int DEFAULT_K_FACTOR = 32;
    
    private final Map<String, Integer> playerRatings;
    private final Map<String, Integer> gamesPlayed;
    private final String ratingsFile;
    private int kFactor;

    public enum GameResult {
        PLAYER1_WIN,
        PLAYER2_WIN,
        DRAW
    }

    /**
     * Create a rating system
     * @param ratingsFile File path for persistent storage
     */
    public RatingSystem(String ratingsFile) {
        this.ratingsFile = ratingsFile;
        this.playerRatings = new HashMap<>();
        this.gamesPlayed = new HashMap<>();
        this.kFactor = DEFAULT_K_FACTOR;
        loadRatings();
    }

    /**
     * Create a rating system with default file
     */
    public RatingSystem() {
        this("ratings.dat");
    }

    /**
     * Register a new player with optional initial rating
     */
    public void registerPlayer(String playerName, int initialRating) {
        if (!playerRatings.containsKey(playerName)) {
            playerRatings.put(playerName, initialRating);
            gamesPlayed.put(playerName, 0);
        }
    }

    /**
     * Register a new player with default rating
     */
    public void registerPlayer(String playerName) {
        registerPlayer(playerName, DEFAULT_RATING);
    }

    /**
     * Get player's current rating
     */
    public int getPlayerRating(String playerName) {
        return playerRatings.getOrDefault(playerName, DEFAULT_RATING);
    }

    /**
     * Get number of games played by player
     */
    public int getGamesPlayed(String playerName) {
        return gamesPlayed.getOrDefault(playerName, 0);
    }

    /**
     * Record a game result and update ratings
     */
    public void recordGameResult(String player1, String player2, GameResult result) {
        registerPlayer(player1);
        registerPlayer(player2);
        
        int rating1 = getPlayerRating(player1);
        int rating2 = getPlayerRating(player2);
        
        double score1, score2;
        switch (result) {
            case PLAYER1_WIN:
                score1 = 1.0;
                score2 = 0.0;
                break;
            case PLAYER2_WIN:
                score1 = 0.0;
                score2 = 1.0;
                break;
            case DRAW:
            default:
                score1 = 0.5;
                score2 = 0.5;
                break;
        }
        
        int newRating1 = calculateNewRating(rating1, rating2, score1);
        int newRating2 = calculateNewRating(rating2, rating1, score2);
        
        playerRatings.put(player1, newRating1);
        playerRatings.put(player2, newRating2);
        
        gamesPlayed.put(player1, gamesPlayed.get(player1) + 1);
        gamesPlayed.put(player2, gamesPlayed.get(player2) + 1);
        
        saveRatings();
    }

    /**
     * Calculate new rating using ELO formula
     */
    private int calculateNewRating(int currentRating, int opponentRating, double score) {
        double expectedScore = 1.0 / (1.0 + Math.pow(10.0, (opponentRating - currentRating) / 400.0));
        int ratingChange = (int) (kFactor * (score - expectedScore));
        return currentRating + ratingChange;
    }

    /**
     * Set K-factor (controls rating volatility)
     */
    public void setKFactor(int kFactor) {
        this.kFactor = kFactor;
    }

    /**
     * Get leaderboard as formatted string
     */
    public String getLeaderboard() {
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(playerRatings.entrySet());
        entries.sort((a, b) -> b.getValue() - a.getValue());
        
        StringBuilder sb = new StringBuilder();
        sb.append("=== Rating Leaderboard ===\n");
        sb.append(String.format("%-20s %10s %10s\n", "Player", "Rating", "Games"));
        sb.append("─".repeat(42)).append("\n");
        
        for (Map.Entry<String, Integer> entry : entries) {
            String name = entry.getKey();
            int rating = entry.getValue();
            int games = getGamesPlayed(name);
            sb.append(String.format("%-20s %10d %10d\n", name, rating, games));
        }
        
        return sb.toString();
    }

    /**
     * Save ratings to file
     */
    private void saveRatings() {
        StringBuilder out=new StringBuilder("GAMES-SIMPLE-RATINGS/1\n");
        for(var e:playerRatings.entrySet()) {
            String name=Base64.getUrlEncoder().withoutPadding().encodeToString(e.getKey().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            out.append(name).append(' ').append(e.getValue()).append(' ').append(gamesPlayed.getOrDefault(e.getKey(),0)).append('\n');
        }
        try {GameFiles.write(java.nio.file.Path.of(ratingsFile),out.toString());}
        catch(IOException e){System.err.println("Failed to save ratings: "+e.getMessage());}
    }

    private void loadRatings() {
        var path=java.nio.file.Path.of(ratingsFile);
        if(!java.nio.file.Files.exists(path))return;
        try {
            String[] rows=GameFiles.read(path).strip().split("\\R");
            if(!rows[0].equals("GAMES-SIMPLE-RATINGS/1"))throw new IllegalArgumentException("Unsupported rating format");
            Map<String,Integer> rs=new HashMap<>(), gs=new HashMap<>();
            for(int i=1;i<rows.length;i++){
                String[] a=rows[i].split(" ",-1);if(a.length!=3)throw new IllegalArgumentException("Invalid rating row");
                String name=new String(Base64.getUrlDecoder().decode(a[0]),java.nio.charset.StandardCharsets.UTF_8);
                int rating=Integer.parseInt(a[1]), games=Integer.parseInt(a[2]);
                if(name.isBlank()||games<0||rs.putIfAbsent(name,rating)!=null)throw new IllegalArgumentException("Invalid rating row");
                gs.put(name,games);
            }
            playerRatings.putAll(rs);gamesPlayed.putAll(gs);
        }catch(IOException|IllegalArgumentException e){System.err.println("Failed to load ratings: "+e.getMessage());}
    }

    /**
     * Clear all ratings
     */
    public void reset() {
        playerRatings.clear();
        gamesPlayed.clear();
        saveRatings();
    }
}
