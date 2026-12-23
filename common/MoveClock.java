package common;

/**
 * Clock boundary used by local game sessions. Implementations retain their own
 * time-control rules.
 */
public interface MoveClock<C> {

    void start(C player);

    boolean completeMove(C player);

    long getRemainingTime(C player);

    default boolean expired(C player) {
        return getRemainingTime(player) <= 0;
    }

    void endClock();
}
