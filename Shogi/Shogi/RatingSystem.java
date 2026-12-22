package Shogi;

/** Compatibility facade for the shared local implementation. */
public class RatingSystem extends common.LocalRatingSystem {
    public RatingSystem() { super("shogi-ratings.v1"); }
    public RatingSystem(String file) { super(file); }
}
