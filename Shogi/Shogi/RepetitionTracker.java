package Shogi;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

/**
 * Fourfold position repetition; a side checking on every move in the cycle
 * loses.
 */
public final class RepetitionTracker {

    public enum Outcome {
        ONGOING, DRAW, BLACK_LOSES, WHITE_LOSES
    }

    private record Entry(String key, Color mover, boolean check) {}
    private final List<Entry> history = new ArrayList<>();

    public Outcome record(Board board, Player sente, Player gote, Color next) {
        String key = board.toSFEN() + " " + next.name() + " " + new TreeMap<>(sente.getHandCounts()) + " " + new TreeMap<>(gote.getHandCounts());
        return record(key, history.isEmpty() ? null : (next == Color.BLACK ? Color.WHITE : Color.BLACK), board.isInCheck(next));
    }

    public Outcome record(String key, Color mover, boolean check) {
        history.add(new Entry(key, mover, check));
        List<Integer> occurrences = new ArrayList<>();
        for (int i = 0; i < history.size(); i++) {
            if (history.get(i).key.equals(key)) {
                occurrences.add(i);
            }
        }
        if (occurrences.size() < 4) {
            return Outcome.ONGOING;
        }
        int start = occurrences.get(occurrences.size() - 4) + 1;
        for (Color side : Color.values()) {
            boolean any = false, all = true;
            for (int i = start; i < history.size(); i++) {
                Entry e = history.get(i);
                if (e.mover == side) {
                    any = true;
                    all &= e.check;
                }
            }
            if (any && all) {
                return side == Color.BLACK ? Outcome.BLACK_LOSES : Outcome.WHITE_LOSES;
            }
        }
        return Outcome.DRAW;
    }
}
