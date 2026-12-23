package common;

/**
 * One terminal result for either a win or a draw; null winner denotes draw.
 */
public record SessionOutcome<C>(C winner, Reason reason) {

    public enum Reason {
        NO_LEGAL_MOVE, STALEMATE, REPETITION, MOVE_LIMIT, TIMEOUT, RESIGNATION, AGREEMENT, CLAIM, PERPETUAL_CHECK
    }
}
