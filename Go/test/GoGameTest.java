import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import Go.*;
import java.util.Set;
import java.util.List;

/**
 * Unit tests for Go game components
 */
public class GoGameTest {
    
    private Board board;
    
    @BeforeEach
    public void setUp() {
        board = new Board(9);
    }
    
    @Test
    @DisplayName("Board initializes with correct size")
    public void testBoardInitialization() {
        Board board9 = new Board(9);
        assertEquals(9, board9.getSize());
        
        Board board13 = new Board(13);
        assertEquals(13, board13.getSize());
        
        Board board19 = new Board(19);
        assertEquals(19, board19.getSize());
    }
    
    @Test
    @DisplayName("Empty board has all empty intersections")
    public void testEmptyBoard() {
        for (int row = 0; row < 9; row++) {
            for (int col = 0; col < 9; col++) {
                Position pos = new Position(row, col);
                assertTrue(board.isEmpty(pos), "Position should be empty");
                assertEquals(Stone.EMPTY, board.getStoneAt(pos));
            }
        }
    }
    
    @Test
    @DisplayName("Place and remove stones")
    public void testPlaceAndRemoveStone() {
        Position pos = new Position(4, 4);
        
        // Place black stone
        board.placeStone(pos, Stone.BLACK);
        assertEquals(Stone.BLACK, board.getStoneAt(pos));
        assertFalse(board.isEmpty(pos));
        
        // Remove stone
        board.removeStone(pos);
        assertEquals(Stone.EMPTY, board.getStoneAt(pos));
        assertTrue(board.isEmpty(pos));
        
        // Place white stone
        board.placeStone(pos, Stone.WHITE);
        assertEquals(Stone.WHITE, board.getStoneAt(pos));
    }
    
    @Test
    @DisplayName("Position validation")
    public void testPositionValidation() {
        assertTrue(board.isValidPosition(new Position(0, 0)));
        assertTrue(board.isValidPosition(new Position(8, 8)));
        assertTrue(board.isValidPosition(new Position(4, 4)));
        
        assertFalse(board.isValidPosition(new Position(-1, 0)));
        assertFalse(board.isValidPosition(new Position(0, -1)));
        assertFalse(board.isValidPosition(new Position(9, 0)));
        assertFalse(board.isValidPosition(new Position(0, 9)));
    }
    
    @Test
    @DisplayName("Position equality and hashcode")
    public void testPositionEquality() {
        Position pos1 = new Position(3, 4);
        Position pos2 = new Position(3, 4);
        Position pos3 = new Position(4, 3);
        
        assertEquals(pos1, pos2);
        assertNotEquals(pos1, pos3);
        assertEquals(pos1.hashCode(), pos2.hashCode());
    }
    
    @Test
    @DisplayName("Get neighbors of position")
    public void testGetNeighbors() {
        // Center position has 4 neighbors
        Position center = new Position(4, 4);
        List<Position> neighbors = board.getNeighbors(center);
        assertEquals(4, neighbors.size());
        
        // Corner position has 2 neighbors
        Position corner = new Position(0, 0);
        List<Position> cornerNeighbors = board.getNeighbors(corner);
        assertEquals(2, cornerNeighbors.size());
        
        // Edge position has 3 neighbors
        Position edge = new Position(0, 4);
        List<Position> edgeNeighbors = board.getNeighbors(edge);
        assertEquals(3, edgeNeighbors.size());
    }
    
    @Test
    @DisplayName("Find single stone group")
    public void testFindSingleStone() {
        Position pos = new Position(4, 4);
        board.placeStone(pos, Stone.BLACK);
        
        Set<Position> group = board.findGroup(pos);
        assertEquals(1, group.size());
        assertTrue(group.contains(pos));
    }
    
    @Test
    @DisplayName("Find connected group")
    public void testFindConnectedGroup() {
        // Place connected black stones
        board.placeStone(new Position(4, 4), Stone.BLACK);
        board.placeStone(new Position(4, 5), Stone.BLACK);
        board.placeStone(new Position(5, 4), Stone.BLACK);
        
        Set<Position> group = board.findGroup(new Position(4, 4));
        assertEquals(3, group.size());
        assertTrue(group.contains(new Position(4, 4)));
        assertTrue(group.contains(new Position(4, 5)));
        assertTrue(group.contains(new Position(5, 4)));
    }
    
    @Test
    @DisplayName("Find group does not include different color")
    public void testGroupColorSeparation() {
        // Place mixed stones
        board.placeStone(new Position(4, 4), Stone.BLACK);
        board.placeStone(new Position(4, 5), Stone.BLACK);
        board.placeStone(new Position(5, 4), Stone.WHITE);
        
        Set<Position> blackGroup = board.findGroup(new Position(4, 4));
        assertEquals(2, blackGroup.size());
        assertFalse(blackGroup.contains(new Position(5, 4)));
    }
    
    @Test
    @DisplayName("Calculate liberties for single stone")
    public void testLibertiesSingleStone() {
        Position center = new Position(4, 4);
        board.placeStone(center, Stone.BLACK);
        
        Set<Position> liberties = board.getLiberties(center);
        assertEquals(4, liberties.size()); // 4 adjacent empty spaces
    }
    
    @Test
    @DisplayName("Calculate liberties for group")
    public void testLibertiesGroup() {
        // Create a connected group
        board.placeStone(new Position(4, 4), Stone.BLACK);
        board.placeStone(new Position(4, 5), Stone.BLACK);
        
        Set<Position> liberties = board.getLiberties(new Position(4, 4));
        assertEquals(6, liberties.size()); // Shared liberties counted once
    }
    
    @Test
    @DisplayName("Liberties decrease when surrounded")
    public void testLibertiesDecrease() {
        Position center = new Position(4, 4);
        board.placeStone(center, Stone.BLACK);
        
        // Surround with white stones
        board.placeStone(new Position(3, 4), Stone.WHITE);
        Set<Position> liberties1 = board.getLiberties(center);
        assertEquals(3, liberties1.size());
        
        board.placeStone(new Position(5, 4), Stone.WHITE);
        Set<Position> liberties2 = board.getLiberties(center);
        assertEquals(2, liberties2.size());
        
        board.placeStone(new Position(4, 3), Stone.WHITE);
        Set<Position> liberties3 = board.getLiberties(center);
        assertEquals(1, liberties3.size());
        
        board.placeStone(new Position(4, 5), Stone.WHITE);
        Set<Position> liberties4 = board.getLiberties(center);
        assertEquals(0, liberties4.size()); // Captured
    }
    
    @Test
    @DisplayName("Capture single stone with no liberties")
    public void testCaptureSingleStone() {
        Position victim = new Position(4, 4);
        board.placeStone(victim, Stone.BLACK);
        
        // Surround completely
        board.placeStone(new Position(3, 4), Stone.WHITE);
        board.placeStone(new Position(5, 4), Stone.WHITE);
        board.placeStone(new Position(4, 3), Stone.WHITE);
        board.placeStone(new Position(4, 5), Stone.WHITE);
        
        Set<Position> liberties = board.getLiberties(victim);
        assertTrue(liberties.isEmpty(), "Stone should have no liberties");
    }
    
    @Test
    @DisplayName("Board copy creates independent copy")
    public void testBoardCopy() {
        board.placeStone(new Position(4, 4), Stone.BLACK);
        board.placeStone(new Position(4, 5), Stone.WHITE);
        
        Board copy = board.copy();
        
        assertEquals(board.getStoneAt(new Position(4, 4)), copy.getStoneAt(new Position(4, 4)));
        assertEquals(board.getStoneAt(new Position(4, 5)), copy.getStoneAt(new Position(4, 5)));
        
        // Modify copy
        copy.placeStone(new Position(5, 5), Stone.BLACK);
        
        // Original unchanged
        assertTrue(board.isEmpty(new Position(5, 5)));
        assertFalse(copy.isEmpty(new Position(5, 5)));
    }
    
    @Test
    @DisplayName("Capture counter increments correctly")
    public void testCaptureCounter() {
        assertEquals(0, board.getCaptures(Stone.BLACK));
        assertEquals(0, board.getCaptures(Stone.WHITE));
        
        board.incrementCaptures(Stone.BLACK);
        assertEquals(1, board.getCaptures(Stone.BLACK));
        
        board.incrementCaptures(Stone.BLACK);
        board.incrementCaptures(Stone.BLACK);
        assertEquals(3, board.getCaptures(Stone.BLACK));
        
        board.incrementCaptures(Stone.WHITE);
        assertEquals(1, board.getCaptures(Stone.WHITE));
    }
    
    @Test
    @DisplayName("Stone opposite color")
    public void testStoneOpposite() {
        assertEquals(Stone.WHITE, Stone.BLACK.opposite());
        assertEquals(Stone.BLACK, Stone.WHITE.opposite());
        assertEquals(Stone.EMPTY, Stone.EMPTY.opposite());
    }
    
    @Test
    @DisplayName("Group liberties for complex shape")
    public void testComplexGroupLiberties() {
        // Create L-shaped group
        board.placeStone(new Position(4, 4), Stone.BLACK);
        board.placeStone(new Position(5, 4), Stone.BLACK);
        board.placeStone(new Position(5, 5), Stone.BLACK);
        
        Set<Position> liberties = board.getLiberties(new Position(4, 4));
        
        // Count unique liberties
        assertTrue(liberties.size() >= 7); // L-shape has at least 7 liberties
    }
    
    @Test
    @DisplayName("Empty position has no group")
    public void testEmptyPositionGroup() {
        Position empty = new Position(4, 4);
        Set<Position> group = board.findGroup(empty);
        assertTrue(group.isEmpty(), "Empty position should have no group");
    }
    
    @Test
    @DisplayName("Position toString format")
    public void testPositionToString() {
        Position pos = new Position(0, 0);
        String str = pos.toString();
        assertTrue(str.contains("A") || str.contains("1"), "Should contain coordinate");
    }
    
    @Test
    @DisplayName("Large group detection")
    public void testLargeGroup() {
        // Create a 3x3 solid group
        for (int row = 3; row < 6; row++) {
            for (int col = 3; col < 6; col++) {
                board.placeStone(new Position(row, col), Stone.BLACK);
            }
        }
        
        Set<Position> group = board.findGroup(new Position(4, 4));
        assertEquals(9, group.size(), "Should find all 9 stones in group");
    }
    
    @Test
    @DisplayName("Multiple separate groups")
    public void testMultipleSeparateGroups() {
        // Group 1
        board.placeStone(new Position(0, 0), Stone.BLACK);
        board.placeStone(new Position(0, 1), Stone.BLACK);
        
        // Group 2
        board.placeStone(new Position(8, 8), Stone.BLACK);
        board.placeStone(new Position(8, 7), Stone.BLACK);
        
        Set<Position> group1 = board.findGroup(new Position(0, 0));
        Set<Position> group2 = board.findGroup(new Position(8, 8));
        
        assertEquals(2, group1.size());
        assertEquals(2, group2.size());
        
        // Groups are separate
        assertFalse(group1.contains(new Position(8, 8)));
        assertFalse(group2.contains(new Position(0, 0)));
    }
}
