package Shogi;

/** Compatibility facade for the shared local implementation. */
public class RatingSystem extends common.LocalRatingSystem {
    public RatingSystem() { super(System.getProperty("games.shogi.ratings.path","shogi-ratings.v1")); if(System.getProperty("games.shogi.ratings.path")!=null)enablePersistence(); }
    public RatingSystem(String file) { super(file); }
}
