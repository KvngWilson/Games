package common;

/**
 * Application boundary: state snapshots must not expose the mutable live game.
 */
public interface GameSession<S, M, R> {

    S snapshot();

    R submit(M move);

    boolean isFinished();
}
