package Chess;

/** Compatibility facade for the shared local implementation. */
public class RatingSystem extends common.LocalRatingSystem {
    public RatingSystem() { super(System.getProperty("games.chess.ratings.path","chess-ratings.v1")); if(System.getProperty("games.chess.ratings.path")!=null)enablePersistence(); }
    public RatingSystem(String file) { super(file); }
}
