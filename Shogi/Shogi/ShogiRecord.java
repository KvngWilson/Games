package Shogi;

import java.io.IOException;
import java.nio.file.Path;

import common.GameFiles;
import common.SessionOutcome;

public final class ShogiRecord {

    private ShogiRecord() {
    }

    private static String pos(Position p) {
        return p.getRow() + " " + p.getCol();
    }

    public static String encode(ShogiSession s) {
        StringBuilder out = new StringBuilder("GAMES/1 SHOGI\n");
        for (Move m : s.history()) {
            if (m.isDrop()) {
                out.append("D ").append(m.getMovedPiece().getHandNotation()).append(' ').append(pos(m.getTo())); 
            }else {
                out.append("M ").append(pos(m.getFrom())).append(' ').append(pos(m.getTo())).append(' ').append(m.wasPromoted());
            }
            out.append('\n');
        }
        if (s.outcome() != null) {
            out.append("END ").append(s.outcome().reason()).append(' ').append(s.outcome().winner() == null ? "DRAW" : s.outcome().winner().name()).append('\n');
        }
        return out.toString();
    }

    public static ShogiSession decode(String text) {
        String[] lines = text.strip().split("\\R");
        if (!lines[0].equals("GAMES/1 SHOGI")) {
            throw new IllegalArgumentException("Invalid shogi record");
        }
        ShogiSession s = new ShogiSession();
        for (int i = 1; i < lines.length; i++) {
            String[] a = lines[i].split(" ");
            if (a[0].equals("END")) {
                if (i != lines.length - 1 || a.length != 3) {
                    throw new IllegalArgumentException("Invalid result");
                }
                var reason = SessionOutcome.Reason.valueOf(a[1]);
                Color winner = a[2].equals("DRAW") ? null : Color.valueOf(a[2]);
                if (s.isFinished()) {
                    if (!s.outcome().equals(new SessionOutcome<>(winner, reason))) {
                        throw new IllegalArgumentException("Result mismatch");
                
                    }} else {
                    if (reason == SessionOutcome.Reason.AGREEMENT) {
                        if (winner != null) {
                            throw new IllegalArgumentException("Draw expected");
                    
                        }} else if (reason == SessionOutcome.Reason.RESIGNATION || reason == SessionOutcome.Reason.TIMEOUT) {
                        if (winner == null || winner == s.nextPlayer()) {
                            throw new IllegalArgumentException("Invalid winner");
                    
                        }} else {
                        throw new IllegalArgumentException("Unproved result");
                    }
                    s.finish(winner, reason);
                }
                continue;
            }
            ShogiSession.Action action;
            if (a.length == 6 && a[0].equals("M") && (a[5].equals("true") || a[5].equals("false"))) {
                action = new ShogiSession.Play(s.nextPlayer(), pos(a, 1), pos(a, 3), Boolean.parseBoolean(a[5])); 
            }else if (a.length == 4 && a[0].equals("D")) {
                action = new ShogiSession.Drop(s.nextPlayer(), a[1], pos(a, 2)); 
            }else {
                throw new IllegalArgumentException("Invalid action");
            }
            if (s.submit(action) != ShogiSession.Result.ACCEPTED) {
                throw new IllegalArgumentException("Illegal Shogi action");
            }
        }
        return s;
    }

    private static Position pos(String[] a, int i) {
        return new Position(Integer.parseInt(a[i]), Integer.parseInt(a[i + 1]));
    }

    public static void save(Path path, ShogiSession s) throws IOException {
        GameFiles.write(path, encode(s));
    }

    public static ShogiSession load(Path path) throws IOException {
        return decode(GameFiles.read(path));
    }
}
