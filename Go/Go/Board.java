// Board.java - Go board implementation
package Go;

import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.ArrayList;

public class Board {
    private Stone[][] grid;
    private int size;
    private int blackCaptures;
    private int whiteCaptures;
    
    public Board(int size) {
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
            if (colChar >= 'I') colChar++; // Skip 'I' in Go coordinates
            sb.append(colChar).append(" ");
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
            if (colChar >= 'I') colChar++;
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
        return pos.getRow() >= 0 && pos.getRow() < size && 
               pos.getCol() >= 0 && pos.getCol() < size;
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
        Set<Position> visited = new HashSet<>();
        List<Position> toVisit = new ArrayList<>();
        toVisit.add(start);
        
        while (!toVisit.isEmpty()) {
            Position current = toVisit.remove(0);
            
            if (visited.contains(current)) {
                continue;
            }
            
            if (getStoneAt(current) == color) {
                group.add(current);
                visited.add(current);
                
                // Add neighbors to visit
                for (Position neighbor : getNeighbors(current)) {
                    if (!visited.contains(neighbor)) {
                        toVisit.add(neighbor);
                    }
                }
            }
        }
        
        return group;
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
        Board copy = new Board(size);
        copy.blackCaptures = this.blackCaptures;
        copy.whiteCaptures = this.whiteCaptures;
        
        for (int i = 0; i < size; i++) {
            System.arraycopy(this.grid[i], 0, copy.grid[i], 0, size);
        }
        
        return copy;
    }
}
