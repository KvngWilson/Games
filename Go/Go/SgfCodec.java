package Go;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * SGF FF[4] single-game mainline subset. No variations, setup stones or
 * arbitrary properties.
 */
public final class SgfCodec {

    private SgfCodec() {
    }
    private static final Pattern RECORD = Pattern.compile("\\(\\s*;FF\\[4\\]GM\\[1\\]SZ\\[(\\d{1,2})\\]KM\\[(-?\\d+(?:\\.\\d+)?)\\]RU\\[(SIMPLE|POSITIONAL_SUPERKO)\\](?:RE\\[([BW]\\+R)\\])?(.*?)\\s*\\)", Pattern.DOTALL);
    private static final Pattern TURN = Pattern.compile(";([BW])\\[([a-y]{0,2})\\]");

    public record Record(GoSession session, double komi) {}

    public static String encode(GoSession session, double komi) {
        if (!Double.isFinite(komi)) {
            throw new IllegalArgumentException("Invalid komi");
        }
        if (session.history().stream().anyMatch(t -> t.action() instanceof GoSession.Resume || t.action() instanceof GoSession.MarkDead)) {
            throw new IllegalArgumentException("Scoring edits/resumed games require the native record format");
        }
        StringBuilder out = new StringBuilder("(;FF[4]GM[1]SZ[").append(session.snapshot().getSize()).append("]KM[")
                .append(java.math.BigDecimal.valueOf(komi).toPlainString()).append("]RU[").append(session.koRule()).append(']');
        if (session.resignedPlayer() != null) {
            out.append("RE[").append(session.resignedPlayer() == Stone.BLACK ? "W+R" : "B+R").append(']');
        }
        for (GoSession.Turn turn : session.history()) {
            if (!(turn.action() instanceof GoSession.Place) && !(turn.action() instanceof GoSession.Pass)) {
                continue;
            }
            out.append(';').append(turn.color() == Stone.BLACK ? 'B' : 'W').append('[');
            if (turn.action() instanceof GoSession.Place place) {
                out.append((char) ('a' + place.position().getCol())).append((char) ('a' + place.position().getRow()));
            }
            out.append(']');
        }
        return out.append(')').toString();
    }

    public static Record decode(String sgf) {
        if (sgf == null || sgf.length() > 1_000_000) {
            throw new IllegalArgumentException("SGF too large or missing");
        }
        Matcher m = RECORD.matcher(sgf.trim());
        if (!m.matches()) {
            throw new IllegalArgumentException("Unsupported SGF: expected canonical single mainline");
        }
        double komi = Double.parseDouble(m.group(2));
        if (!Double.isFinite(komi)) {
            throw new IllegalArgumentException("Invalid komi");
        }
        GoSession session = new GoSession(Integer.parseInt(m.group(1)), Board.KoRule.valueOf(m.group(3)), Board.ScoringRule.TERRITORY, komi);
        Matcher turn = TURN.matcher(m.group(5));
        int offset = 0;
        while (turn.find()) {
            if (!m.group(5).substring(offset, turn.start()).isBlank()) {
                throw new IllegalArgumentException("Unsupported SGF node");
            }
            offset = turn.end();
            Stone color = turn.group(1).equals("B") ? Stone.BLACK : Stone.WHITE;
            if (color != session.nextPlayer()) {
                throw new IllegalArgumentException("Wrong side to move");
            }
            String coords = turn.group(2);
            if (coords.length() == 1) {
                throw new IllegalArgumentException("Invalid SGF coordinates");
            }
            GoSession.Action action = coords.isEmpty() ? new GoSession.Pass() : new GoSession.Place(new Position(coords.charAt(1) - 'a', coords.charAt(0) - 'a'));
            if (session.submit(action) != Board.MoveResult.OK) {
                throw new IllegalArgumentException("Illegal recorded move");
            }
        }
        if (!m.group(5).substring(offset).isBlank()) {
            throw new IllegalArgumentException("Unsupported SGF node");
        }
        if (m.group(4) != null) {
            Stone resigned = m.group(4).equals("B+R") ? Stone.WHITE : Stone.BLACK;
            if (session.nextPlayer() != resigned || session.submit(new GoSession.Resign()) != Board.MoveResult.OK) {
                throw new IllegalArgumentException("Invalid resignation");
            }
        }
        return new Record(session, komi);
    }
}
