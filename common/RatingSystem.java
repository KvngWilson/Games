package common;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Local Elo ratings and game statistics.
 */
public final class RatingSystem {

    private static final double K_FACTOR = 32.0; // Standard K-factor
    private static final double K_FACTOR_EXPERT = 16.0; // Lower K-factor for 2400+ rated
    private static final double K_FACTOR_BEGINNER = 48.0; // Higher K-factor for < 1600 rated

    private Map<String, PlayerRating> playerRatings;
    private List<RatingChange> ratingHistory;
    private final String dataFile;
    private boolean persistOnResult;

    /**
     * Create a rating service, optionally backed by a text file.
     */
    public RatingSystem(String dataFile) {
        this.playerRatings = new HashMap<>();
        this.ratingHistory = new ArrayList<>();
        this.dataFile = dataFile;
    }

    /**
     * Each game has an independent, opt-in rating store.
     */
    public static RatingSystem forGame(String game) {
        if (!game.equals("chess") && !game.equals("shogi")) {
            throw new IllegalArgumentException("Unsupported rated game: " + game);
        }
        RatingSystem ratings = new RatingSystem(System.getProperty("games." + game + ".ratings.path"));
        if (ratings.dataFile != null) {
            ratings.enablePersistence();
        }
        return ratings;
    }

    /**
     * Register a new player
     */
    public void registerPlayer(String playerName) {
        registerPlayer(playerName, 1600); // Starting rating
    }

    /**
     * Register a new player with initial rating
     */
    public void registerPlayer(String playerName, int initialRating) {
        if (!playerRatings.containsKey(playerName)) {
            PlayerRating rating = new PlayerRating(playerName, initialRating);
            playerRatings.put(playerName, rating);
        }
    }

    /**
     * Get player rating
     */
    public int getPlayerRating(String playerName) {
        PlayerRating rating = playerRatings.get(playerName);
        return rating != null ? rating.currentRating : 1600; // Default if not found
    }

    /**
     * Record a game result and update ratings
     */
    public void recordGameResult(String whitePlayer, String blackPlayer, GameResult result) {
        if (Objects.equals(whitePlayer, blackPlayer)) {
            return;
        }
        registerPlayer(whitePlayer);
        registerPlayer(blackPlayer);

        PlayerRating white = playerRatings.get(whitePlayer);
        PlayerRating black = playerRatings.get(blackPlayer);

        // Calculate expected scores
        double expectedWhite = getExpectedScore(white.currentRating, black.currentRating);
        double expectedBlack = 1.0 - expectedWhite;

        // Determine actual scores
        double actualWhite, actualBlack;
        switch (result) {
            case WHITE_WIN:
                actualWhite = 1.0;
                actualBlack = 0.0;
                break;
            case BLACK_WIN:
                actualWhite = 0.0;
                actualBlack = 1.0;
                break;
            case DRAW:
                actualWhite = 0.5;
                actualBlack = 0.5;
                break;
            default:
                return;
        }

        // Calculate K-factor for each player
        double whiteK = getKFactor(white.currentRating);
        double blackK = getKFactor(black.currentRating);

        // Calculate rating changes
        int whiteRatingChange = (int) Math.round(whiteK * (actualWhite - expectedWhite));
        int blackRatingChange = (int) Math.round(blackK * (actualBlack - expectedBlack));

        // Update ratings
        int oldWhiteRating = white.currentRating;
        int oldBlackRating = black.currentRating;

        white.currentRating += whiteRatingChange;
        white.totalGames++;
        if (result == GameResult.WHITE_WIN) {
            white.wins++; 
        }else if (result == GameResult.DRAW) {
            white.draws++; 
        }else {
            white.losses++;
        }

        black.currentRating += blackRatingChange;
        black.totalGames++;
        if (result == GameResult.BLACK_WIN) {
            black.wins++; 
        }else if (result == GameResult.DRAW) {
            black.draws++; 
        }else {
            black.losses++;
        }

        // Record in history
        RatingChange change = new RatingChange();
        change.date = new Date();
        change.whitePlayer = whitePlayer;
        change.blackPlayer = blackPlayer;
        change.result = result;
        change.whiteOldRating = oldWhiteRating;
        change.whiteNewRating = white.currentRating;
        change.whiteChange = whiteRatingChange;
        change.blackOldRating = oldBlackRating;
        change.blackNewRating = black.currentRating;
        change.blackChange = blackRatingChange;

        ratingHistory.add(change);
        if (persistOnResult) {
            saveRatings();
        }
    }

    /**
     * Calculate expected score based on rating difference
     */
    private double getExpectedScore(int playerRating, int opponentRating) {
        double ratingDiff = opponentRating - playerRating;
        return 1.0 / (1.0 + Math.pow(10.0, ratingDiff / 400.0));
    }

    /**
     * Get K-factor based on player rating
     */
    private double getKFactor(int rating) {
        if (rating >= 2400) {
            return K_FACTOR_EXPERT;
        } else if (rating < 1600) {
            return K_FACTOR_BEGINNER;
        } else {
            return K_FACTOR;
        }
    }

    /**
     * Get all player ratings
     */
    private List<PlayerRating> getAllRatings() {
        List<PlayerRating> ratings = new ArrayList<>(playerRatings.values());
        ratings.sort(Comparator.comparingInt((PlayerRating p) -> p.currentRating).reversed().thenComparing(p -> p.playerName)); // Sort descending
        return ratings;
    }

    /**
     * Get leaderboard
     */
    public String getLeaderboard() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== Elo Rating Leaderboard ===\n");
        sb.append(String.format("%-30s %6s %6s %4s %4s %4s %5s\n",
                "Player", "Rating", "Games", "W", "D", "L", "Win%"));
        sb.append("─".repeat(70)).append("\n");

        int rank = 1;
        for (PlayerRating rating : getAllRatings()) {
            double winPercent = rating.totalGames > 0 ? (100.0 * rating.wins / rating.totalGames) : 0;
            sb.append(String.format("%2d. %-26s %6d %6d %4d %4d %4d %5.1f%%\n",
                    rank++,
                    rating.playerName,
                    rating.currentRating,
                    rating.totalGames,
                    rating.wins,
                    rating.draws,
                    rating.losses,
                    winPercent));
        }

        return sb.toString();
    }

    /**
     * Enable opt-in file persistence. Invalid existing files are left
     * untouched.
     */
    private void enablePersistence() {
        var path = java.nio.file.Path.of(dataFile);
        persistOnResult = !java.nio.file.Files.exists(path) || loadRatings();
    }

    private static String nameEncode(String value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private static String nameDecode(String value) {
        return new String(Base64.getUrlDecoder().decode(value), java.nio.charset.StandardCharsets.UTF_8);
    }

    /**
     * Versioned text format; never deserialize attacker-controlled Java
     * objects.
     */
    public synchronized boolean saveRatings() {
        if (dataFile == null) {
            return false;
        }
        StringBuilder out = new StringBuilder("GAMES-RATINGS/1\n");
        for (PlayerRating p : playerRatings.values()) {
            out.append("P ").append(nameEncode(p.playerName)).append(' ')
                    .append(p.currentRating).append(' ').append(p.totalGames).append(' ').append(p.wins).append(' ').append(p.draws).append(' ').append(p.losses).append('\n');
        }
        for (RatingChange c : ratingHistory) {
            out.append("R ").append(c.date.getTime()).append(' ')
                    .append(nameEncode(c.whitePlayer)).append(' ').append(nameEncode(c.blackPlayer)).append(' ').append(c.result).append(' ')
                    .append(c.whiteOldRating).append(' ').append(c.whiteNewRating).append(' ').append(c.whiteChange).append(' ')
                    .append(c.blackOldRating).append(' ').append(c.blackNewRating).append(' ').append(c.blackChange).append('\n');
        }
        try {
            GameFiles.write(java.nio.file.Path.of(dataFile), out.toString());
            return true;
        } catch (IOException ex) {
            System.err.println("Error saving ratings: " + ex.getMessage());
            return false;
        }
    }

    public synchronized boolean loadRatings() {
        if (dataFile == null || !java.nio.file.Files.exists(java.nio.file.Path.of(dataFile))) {
            return false;
        }
        try {
            String[] lines = GameFiles.read(java.nio.file.Path.of(dataFile)).strip().split("\\R");
            if (!lines[0].equals("GAMES-RATINGS/1")) {
                throw new IllegalArgumentException("Unsupported ratings format");
            }
            Map<String, PlayerRating> loaded = new HashMap<>();
            List<RatingChange> changes = new ArrayList<>();
            for (int i = 1; i < lines.length; i++) {
                String[] a = lines[i].split(" ", -1);
                if (a.length == 7 && a[0].equals("P")) {
                    PlayerRating p = new PlayerRating(nameDecode(a[1]), Integer.parseInt(a[2]));
                    p.totalGames = Integer.parseInt(a[3]);
                    p.wins = Integer.parseInt(a[4]);
                    p.draws = Integer.parseInt(a[5]);
                    p.losses = Integer.parseInt(a[6]);
                    if (p.playerName.isBlank() || p.totalGames < 0 || p.wins < 0 || p.draws < 0 || p.losses < 0 || (long) p.wins + p.draws + p.losses != p.totalGames || loaded.putIfAbsent(p.playerName, p) != null) {
                        throw new IllegalArgumentException("Invalid player statistics");
                    }
                } else if (a.length == 11 && a[0].equals("R")) {
                    RatingChange c = new RatingChange();
                    c.date = new Date(Long.parseLong(a[1]));
                    c.whitePlayer = nameDecode(a[2]);
                    c.blackPlayer = nameDecode(a[3]);
                    c.result = GameResult.valueOf(a[4]);
                    c.whiteOldRating = Integer.parseInt(a[5]);
                    c.whiteNewRating = Integer.parseInt(a[6]);
                    c.whiteChange = Integer.parseInt(a[7]);
                    c.blackOldRating = Integer.parseInt(a[8]);
                    c.blackNewRating = Integer.parseInt(a[9]);
                    c.blackChange = Integer.parseInt(a[10]);
                    if ((long) c.whiteNewRating - c.whiteOldRating != c.whiteChange || (long) c.blackNewRating - c.blackOldRating != c.blackChange) {
                        throw new IllegalArgumentException("Invalid rating history");
                    }
                    changes.add(c);
                } else {
                    throw new IllegalArgumentException("Invalid ratings row");
                }
            }
            for (var c : changes) {
                if (!loaded.containsKey(c.whitePlayer) || !loaded.containsKey(c.blackPlayer)) {
                    throw new IllegalArgumentException("Unknown player");
                }
            }
            playerRatings = loaded;
            ratingHistory = changes;
            return true;
        } catch (IOException | IllegalArgumentException ex) {
            System.err.println("Error loading ratings: " + ex.getMessage());
            return false;
        }
    }

    /**
     * Game result enumeration
     */
    public enum GameResult {
        WHITE_WIN,
        BLACK_WIN,
        DRAW
    }

    /**
     * Player rating information
     */
    private static final class PlayerRating {

        public String playerName;
        public int currentRating;
        public int totalGames;
        public int wins;
        public int draws;
        public int losses;

        public PlayerRating(String playerName, int currentRating) {
            this.playerName = playerName;
            this.currentRating = currentRating;
            this.totalGames = 0;
            this.wins = 0;
            this.draws = 0;
            this.losses = 0;
        }
    }

    /**
     * Record of a rating change from a game
     */
    private static final class RatingChange {

        public Date date;
        public String whitePlayer;
        public String blackPlayer;
        public GameResult result;
        public int whiteOldRating;
        public int whiteNewRating;
        public int whiteChange;
        public int blackOldRating;
        public int blackNewRating;
        public int blackChange;

        @Override
        public String toString() {
            return String.format("%s vs %s: %s (W: %d → %d, B: %d → %d)",
                    whitePlayer, blackPlayer, result,
                    whiteOldRating, whiteNewRating,
                    blackOldRating, blackNewRating);
        }
    }
}
