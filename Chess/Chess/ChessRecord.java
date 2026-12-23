package Chess;

import common.GameFiles;
import common.SessionOutcome;
import java.nio.file.Path;
import java.io.IOException;

public final class ChessRecord {
    private ChessRecord() {
    }

    public static String encode(ChessSession session) {
        StringBuilder out = new StringBuilder("GAMES/1 CHESS\n").append(session.initialFen()).append('\n');
        for (Move m : session.history())
            out.append(m.uci()).append('\n');
        if (session.outcome() != null)
            out.append("END ").append(session.outcome().reason()).append(' ')
                    .append(session.outcome().winner() == null ? "DRAW" : session.outcome().winner().name())
                    .append('\n');
        return out.toString();
    }

    public static ChessSession decode(String text) {
        String[] lines = text.strip().split("\\R");
        if (lines.length < 2 || !lines[0].equals("GAMES/1 CHESS"))
            throw new IllegalArgumentException("Invalid chess record");
        ChessSession s = ChessSession.fromFen(lines[1]);
        for (int i = 2; i < lines.length; i++) {
            String m = lines[i];
            if (m.startsWith("END ")) {
                if (i != lines.length - 1)
                    throw new IllegalArgumentException("Trailing moves after result");
                String[] end = m.split(" ");
                if (end.length != 3)
                    throw new IllegalArgumentException("Invalid result");
                var reason = SessionOutcome.Reason.valueOf(end[1]);
                Color winner = end[2].equals("DRAW") ? null : Color.valueOf(end[2]);
                if (s.isFinished()) {
                    if (!s.outcome().equals(new SessionOutcome<>(winner, reason)))
                        throw new IllegalArgumentException("Result mismatch");
                } else {
                    if (reason == SessionOutcome.Reason.CLAIM && !s.canClaimDraw())
                        throw new IllegalArgumentException("Invalid draw claim");
                    if (reason == SessionOutcome.Reason.CLAIM || reason == SessionOutcome.Reason.AGREEMENT) {
                        if (winner != null)
                            throw new IllegalArgumentException("Draw expected");
                    } else if (reason == SessionOutcome.Reason.RESIGNATION || reason == SessionOutcome.Reason.TIMEOUT) {
                        if (winner == null || winner == s.nextPlayer())
                            throw new IllegalArgumentException("Invalid winner");
                    } else
                        throw new IllegalArgumentException("Unproved result");
                    s.finish(winner, reason);
                }
                continue;
            }
            if (!m.matches("[a-h][1-8][a-h][1-8][qrbn]?"))
                throw new IllegalArgumentException("Invalid move");
            Board.Promotion p = m.length() == 4 ? Board.Promotion.QUEEN : switch (m.charAt(4)) {
                case 'n' -> Board.Promotion.KNIGHT;
                case 'r' -> Board.Promotion.ROOK;
                case 'b' -> Board.Promotion.BISHOP;
                default -> Board.Promotion.QUEEN;
            };
            Position from = new Position(m.substring(0, 2)), to = new Position(m.substring(2, 4));
            var piece = s.snapshot().getPiece(from);
            boolean promotes = piece instanceof Chess.pieces.Pawn pawn && pawn.shouldPromote(to);
            if (promotes != (m.length() == 5))
                throw new IllegalArgumentException("Missing or extraneous promotion");
            if (s.submit(new ChessSession.Action(s.nextPlayer(), from, to, p)) != ChessSession.Result.ACCEPTED)
                throw new IllegalArgumentException("Illegal move: " + m);
        }
        return s;
    }

    public static void save(Path path, ChessSession s) throws IOException {
        GameFiles.write(path, encode(s));
    }

    public static ChessSession load(Path path) throws IOException {
        return decode(GameFiles.read(path));
    }
}
