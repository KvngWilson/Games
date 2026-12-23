package Go;

import java.io.IOException;
import java.nio.file.Path;

import common.GameFiles;

public final class GoRecord {

    private GoRecord() {
    }

    public static String encode(GoSession s) {
        StringBuilder out = new StringBuilder("GAMES/1 GO\n").append(s.snapshot().getSize()).append(' ').append(s.koRule()).append(' ').append(s.scoringRule()).append(' ').append(s.komi()).append('\n');
        for (GoSession.Turn t : s.history()) {
            out.append(t.color().name()).append(' ');
            switch (t.action()) {
                case GoSession.Place p ->
                    out.append("PLACE ").append(p.position().getRow()).append(' ').append(p.position().getCol());
                case GoSession.MarkDead p ->
                    out.append("DEAD ").append(p.position().getRow()).append(' ').append(p.position().getCol());
                case GoSession.Pass ignored ->
                    out.append("PASS");
                case GoSession.AcceptScore ignored ->
                    out.append("ACCEPT");
                case GoSession.Resume ignored ->
                    out.append("RESUME");
                case GoSession.Resign ignored ->
                    out.append("RESIGN");
            }
            out.append('\n');
        }
        return out.toString();
    }

    public static GoSession decode(String text) {
        String[] lines = text.strip().split("\\R");
        if (lines.length < 2 || !lines[0].equals("GAMES/1 GO")) {
            throw new IllegalArgumentException("Invalid Go record");
        }
        String[] config = lines[1].split(" ");
        if (config.length != 4) {
            throw new IllegalArgumentException("Invalid configuration");
        }
        GoSession s = new GoSession(Integer.parseInt(config[0]), Board.KoRule.valueOf(config[1]), Board.ScoringRule.valueOf(config[2]), Double.parseDouble(config[3]));
        for (int i = 2; i < lines.length; i++) {
            String[] a = lines[i].split(" ");
            if (a.length < 2 || Stone.valueOf(a[0]) != s.nextPlayer()) {
                throw new IllegalArgumentException("Wrong side");
            }
            GoSession.Action action = switch (a[1]) {
                case "PLACE" ->
                    new GoSession.Place(pos(a));
                case "DEAD" ->
                    new GoSession.MarkDead(pos(a));
                case "PASS" ->
                    new GoSession.Pass();
                case "ACCEPT" ->
                    new GoSession.AcceptScore();
                case "RESUME" ->
                    new GoSession.Resume();
                case "RESIGN" ->
                    new GoSession.Resign();
                default ->
                    throw new IllegalArgumentException("Invalid action");
            };
            if (!(action instanceof GoSession.Place) && !(action instanceof GoSession.MarkDead) && a.length != 2) {
                throw new IllegalArgumentException("Invalid action arguments");
            }
            if (s.submit(action) != Board.MoveResult.OK) {
                throw new IllegalArgumentException("Illegal Go action");
            }
        }
        return s;
    }

    private static Position pos(String[] a) {
        if (a.length != 4) {
            throw new IllegalArgumentException("Invalid coordinates");
        
        }return new Position(Integer.parseInt(a[2]), Integer.parseInt(a[3]));
    }

    public static void save(Path path, GoSession s) throws IOException {
        GameFiles.write(path, encode(s));
    }

    public static GoSession load(Path path) throws IOException {
        return decode(GameFiles.read(path));
    }
}
