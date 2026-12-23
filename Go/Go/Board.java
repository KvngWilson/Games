// Board.java - Go board implementation
package Go;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class Board {

    private Stone[][] grid;
    private int size;
    private int blackCaptures;
    private int whiteCaptures;
    private Position koPoint;

    public enum KoRule {
        SIMPLE, POSITIONAL_SUPERKO
    }

    public enum ScoringRule {
        TERRITORY, AREA
    }
    private final KoRule koRule;
    private final Set<String> history = new HashSet<>();

    public record Score(double black, double white) {}

    public Board(int size) {
        this(size, KoRule.SIMPLE);
    }

    public Board(int size, KoRule koRule) {
        if (size < 1 || size > 25) {
            throw new IllegalArgumentException("Unsupported board size");
        }
        this.koRule = java.util.Objects.requireNonNull(koRule);
        this.size = size;
        grid = new Stone[size][size];
        blackCaptures = 0;
        whiteCaptures = 0;
        clearBoard();
    }

    private void clearBoard() {
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                grid[i][j] = Stone.EMPTY;
            }
        }
    }

    public String display() {
        StringBuilder sb = new StringBuilder();

        // Column labels
        sb.append("   ");
        for (int col = 0; col < size; col++) {
            char colChar = (char) ('A' + col);
            if (colChar >= 'I') {
                colChar++; // Skip 'I' in Go coordinates

                        }sb.append(colChar).append(" ");
        }
        sb.append("\n");

        // Top border
        sb.append("  ┌");
        for (int col = 0; col < size - 1; col++) {
            sb.append("──┬");
        }
        sb.append("──┐\n");

        // Board rows
        for (int row = 0; row < size; row++) {
            sb.append(String.format("%2d│", row + 1));

            for (int col = 0; col < size; col++) {
                Stone stone = grid[row][col];
                sb.append(stone.getSymbol());

                if (col < size - 1) {
                    sb.append("─");
                }
            }
            sb.append("│").append(row + 1).append("\n");

            if (row < size - 1) {
                sb.append("  ├");
                for (int col = 0; col < size - 1; col++) {
                    sb.append("──┼");
                }
                sb.append("──┤\n");
            }
        }

        // Bottom border
        sb.append("  └");
        for (int col = 0; col < size - 1; col++) {
            sb.append("──┴");
        }
        sb.append("──┘\n");

        // Column labels (bottom)
        sb.append("   ");
        for (int col = 0; col < size; col++) {
            char colChar = (char) ('A' + col);
            if (colChar >= 'I') {
                colChar++;
            }
            sb.append(colChar).append(" ");
        }

        return sb.toString();
    }

    public Stone getStoneAt(Position pos) {
        return grid[pos.getRow()][pos.getCol()];
    }

    public void placeStone(Position pos, Stone stone) {
        grid[pos.getRow()][pos.getCol()] = stone;
    }

    public void removeStone(Position pos) {
        grid[pos.getRow()][pos.getCol()] = Stone.EMPTY;
    }

    public boolean isEmpty(Position pos) {
        return getStoneAt(pos) == Stone.EMPTY;
    }

    public boolean isValidPosition(Position pos) {
        return pos.getRow() >= 0 && pos.getRow() < size
                && pos.getCol() >= 0 && pos.getCol() < size;
    }

    public List<Position> getNeighbors(Position pos) {
        List<Position> neighbors = new ArrayList<>();
        int[][] directions = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

        for (int[] dir : directions) {
            Position neighbor = new Position(pos.getRow() + dir[0], pos.getCol() + dir[1]);
            if (isValidPosition(neighbor)) {
                neighbors.add(neighbor);
            }
        }

        return neighbors;
    }

    public Set<Position> findGroup(Position start) {
        Set<Position> group = new HashSet<>();
        if (!isValidPosition(start) || isEmpty(start)) {
            return group;
        }
        Stone color = getStoneAt(start);
        Deque<Position> queue = new ArrayDeque<>();
        queue.add(start);
        group.add(start);
        while (!queue.isEmpty()) {
            for (Position next : getNeighbors(queue.removeFirst())) {
                if (getStoneAt(next) == color && group.add(next)) {
                    queue.addLast(next);
                }
            }
        }
        return group;
    }

    public enum MoveResult {
        OK, INVALID, OCCUPIED, KO, SUPERKO, SUICIDE
    }

    public MoveResult play(Position pos, Stone color) {
        if (pos == null || color == null || color == Stone.EMPTY || !isValidPosition(pos)) {
            return MoveResult.INVALID;
        }
        if (!isEmpty(pos)) {
            return MoveResult.OCCUPIED;
        }
        if (pos.equals(koPoint)) {
            return MoveResult.KO;
        }
        Board next = copyPosition();
        next.placeStone(pos, color);
        Set<Position> captured = new HashSet<>();
        for (Position neighbor : next.getNeighbors(pos)) {
            if (next.getStoneAt(neighbor) != color.opposite()) {
                continue;
            }
            Set<Position> group = next.findGroup(neighbor);
            if (next.getGroupLiberties(group).isEmpty()) {
                captured.addAll(group);
            }
        }
        for (Position prisoner : captured) {
            next.removeStone(prisoner);
            next.incrementCaptures(color);
        }
        Set<Position> own = next.findGroup(pos);
        Set<Position> liberties = next.getGroupLiberties(own);
        if (liberties.isEmpty()) {
            return MoveResult.SUICIDE;
        }
        next.koPoint = captured.size() == 1 && own.size() == 1 && liberties.size() == 1
                ? captured.iterator().next() : null;
        if (koRule == KoRule.POSITIONAL_SUPERKO) {
            String previous = positionKey(), resulting = next.positionKey();
            if (history.contains(resulting) || previous.equals(resulting)) {
                return MoveResult.SUPERKO;
            }
            history.add(previous);
            history.add(resulting);
        }
        grid = next.grid;
        blackCaptures = next.blackCaptures;
        whiteCaptures = next.whiteCaptures;
        koPoint = next.koPoint;
        return MoveResult.OK;
    }

    public String positionKey() {
        StringBuilder key = new StringBuilder(size * size);
        for (Stone[] row : grid) {
            for (Stone stone : row) {
                key.append((char) ('0' + stone.ordinal()));
            }
        }
        return key.toString();
    }

    /**
     * Dead intersections must be jointly agreed; entire connected groups are
     * removed.
     */
    public Score score(ScoringRule rule, double komi, Set<Position> agreedDead) {
        java.util.Objects.requireNonNull(rule);
        if (!Double.isFinite(komi)) {
            throw new IllegalArgumentException("Invalid komi");
        }
        Board b = copyPosition();
        Set<Position> dead = new HashSet<>();
        for (Position p : agreedDead) {
            if (p == null || !isValidPosition(p) || isEmpty(p)) {
                throw new IllegalArgumentException("Invalid dead stone");
            }
            dead.addAll(findGroup(p));
        }
        for (Position p : dead) {
            b.incrementCaptures(b.getStoneAt(p).opposite());
            b.removeStone(p);
        }
        double black = b.countTerritory(Stone.BLACK), white = b.countTerritory(Stone.WHITE) + komi;
        if (rule == ScoringRule.TERRITORY) {
            black += b.blackCaptures;
            white += b.whiteCaptures;
        } else {
            for (Stone[] row : b.grid) {
                for (Stone stone : row) {
                    if (stone == Stone.BLACK) {
                        black++;
                    } else if (stone == Stone.WHITE) {
                        white++;
                    }
                }
            }
        }
        return new Score(black, white);
    }

    public Position getKoPoint() {
        return koPoint;
    }

    public void pass() {
        koPoint = null;
    }

    // Counts empty regions bordering exactly one color. Dead stones must be adjudicated first.
    public int countTerritory(Stone color) {
        if (color != Stone.BLACK && color != Stone.WHITE) {
            return 0;
        }
        Set<Position> visited = new HashSet<>();
        int territory = 0;
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                Position start = new Position(r, c);
                if (!isEmpty(start) || !visited.add(start)) {
                    continue;
                }
                Deque<Position> queue = new ArrayDeque<>();
                queue.add(start);
                EnumSet<Stone> border = EnumSet.noneOf(Stone.class);
                int count = 0;
                while (!queue.isEmpty()) {
                    count++;
                    for (Position neighbor : getNeighbors(queue.removeFirst())) {
                        Stone stone = getStoneAt(neighbor);
                        if (stone == Stone.EMPTY) {
                            if (visited.add(neighbor)) {
                                queue.addLast(neighbor);
                            }
                        } else {
                            border.add(stone);
                        }
                    }
                }
                if (border.size() == 1 && border.contains(color)) {
                    territory += count;
                }
            }
        }
        return territory;
    }

    public Set<Position> getLiberties(Position pos) {
        Set<Position> liberties = new HashSet<>();

        if (!isValidPosition(pos) || isEmpty(pos)) {
            return liberties;
        }

        Stone color = getStoneAt(pos);
        Set<Position> group = findGroup(pos);
        return getGroupLiberties(group);
    }

    public Set<Position> getGroupLiberties(Set<Position> group) {
        Set<Position> liberties = new HashSet<>();

        for (Position pos : group) {
            for (Position neighbor : getNeighbors(pos)) {
                if (isEmpty(neighbor)) {
                    liberties.add(neighbor);
                }
            }
        }

        return liberties;
    }

    public void incrementCaptures(Stone color) {
        if (color == Stone.BLACK) {
            blackCaptures++;
        } else if (color == Stone.WHITE) {
            whiteCaptures++;
        }
    }

    public int getCaptures(Stone color) {
        if (color == Stone.BLACK) {
            return blackCaptures;
        } else {
            return whiteCaptures;
        }
    }

    public int getSize() {
        return size;
    }

    public Board copy() {
        Board copy = copyPosition();
        copy.history.addAll(history);
        return copy;
    }

    /**
     * A trial board does not require repetition history; only the live board
     * validates it.
     */
    private Board copyPosition() {
        Board copy = new Board(size, koRule);
        copy.koPoint = koPoint;
        copy.blackCaptures = this.blackCaptures;
        copy.whiteCaptures = this.whiteCaptures;

        for (int i = 0; i < size; i++) {
            System.arraycopy(this.grid[i], 0, copy.grid[i], 0, size);
        }

        return copy;
    }
}
