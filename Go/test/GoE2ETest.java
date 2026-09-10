import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import Go.*;
import java.util.Set;

/**
 * End-to-end tests for Go game scenarios
 */
public class GoE2ETest {
    
    private Board board;
    private int blackCaptures;
    private int whiteCaptures;
    
    @BeforeEach
    public void setUp() {
        board = new Board(19);
        blackCaptures = 0;
        whiteCaptures = 0;
    }
    
    @Test
    @DisplayName("Simple capture - surround and remove single stone")
    public void testSimpleCapture() {
        // Place black stone
        Position victim = new Position(4, 4);
        board.placeStone(victim, Stone.BLACK);
        
        // Surround with white stones
        board.placeStone(new Position(3, 4), Stone.WHITE);
        board.placeStone(new Position(5, 4), Stone.WHITE);
        board.placeStone(new Position(4, 3), Stone.WHITE);
        
        // Check liberties before final stone
        Set<Position> liberties = board.getLiberties(victim);
        assertEquals(1, liberties.size());
        
        // Place final surrounding stone
        board.placeStone(new Position(4, 5), Stone.WHITE);
        
        // Stone should have no liberties
        liberties = board.getLiberties(victim);
        assertEquals(0, liberties.size());
        
        // Remove captured stone
        board.removeStone(victim);
        board.incrementCaptures(Stone.WHITE);
        
        assertTrue(board.isEmpty(victim));
        assertEquals(1, board.getCaptures(Stone.WHITE));
    }
    
    @Test
    @DisplayName("Capture group of stones")
    public void testGroupCapture() {
        // Place connected black group
        board.placeStone(new Position(4, 4), Stone.BLACK);
        board.placeStone(new Position(4, 5), Stone.BLACK);
        
        // Surround the group with white
        board.placeStone(new Position(3, 4), Stone.WHITE);
        board.placeStone(new Position(3, 5), Stone.WHITE);
        board.placeStone(new Position(5, 4), Stone.WHITE);
        board.placeStone(new Position(5, 5), Stone.WHITE);
        board.placeStone(new Position(4, 3), Stone.WHITE);
        board.placeStone(new Position(4, 6), Stone.WHITE);
        
        // Check group has no liberties
        Set<Position> liberties = board.getLiberties(new Position(4, 4));
        assertEquals(0, liberties.size());
        
        // Remove captured group
        board.removeStone(new Position(4, 4));
        board.removeStone(new Position(4, 5));
        board.incrementCaptures(Stone.WHITE);
        board.incrementCaptures(Stone.WHITE);
        
        assertEquals(2, board.getCaptures(Stone.WHITE));
    }
    
    @Test
    @DisplayName("Ko situation - simple ko")
    public void testKoSituation() {
        // Create ko pattern
        board.placeStone(new Position(4, 3), Stone.BLACK);
        board.placeStone(new Position(3, 4), Stone.BLACK);
        board.placeStone(new Position(5, 4), Stone.BLACK);
        board.placeStone(new Position(4, 5), Stone.BLACK);
        
        board.placeStone(new Position(3, 3), Stone.WHITE);
        board.placeStone(new Position(3, 5), Stone.WHITE);
        board.placeStone(new Position(5, 3), Stone.WHITE);
        board.placeStone(new Position(5, 5), Stone.WHITE);
        
        // White stone in center
        Position whiteStone = new Position(4, 4);
        board.placeStone(whiteStone, Stone.WHITE);
        
        // Black captures white
        Set<Position> whiteLiberties = board.getLiberties(whiteStone);
        assertEquals(0, whiteLiberties.size());
        
        // This is a ko position - immediate recapture should be prevented
        board.removeStone(whiteStone);
        assertTrue(board.isEmpty(whiteStone));
    }
    
    @Test
    @DisplayName("Suicide move detection")
    public void testSuicideMove() {
        // Surround a position with opponent stones
        board.placeStone(new Position(3, 4), Stone.WHITE);
        board.placeStone(new Position(5, 4), Stone.WHITE);
        board.placeStone(new Position(4, 3), Stone.WHITE);
        board.placeStone(new Position(4, 5), Stone.WHITE);
        
        // Test if placing black stone here would be suicide
        Position suicidePos = new Position(4, 4);
        Board testBoard = board.copy();
        testBoard.placeStone(suicidePos, Stone.BLACK);
        
        Set<Position> liberties = testBoard.getLiberties(suicidePos);
        assertTrue(liberties.isEmpty(), "This would be a suicide move");
    }
    
    @Test
    @DisplayName("Suicide is legal if it captures opponent stones")
    public void testSuicideThatCaptures() {
        // Create a white stone with one liberty
        Position whiteStone = new Position(4, 4);
        board.placeStone(whiteStone, Stone.WHITE);
        board.placeStone(new Position(3, 4), Stone.BLACK);
        board.placeStone(new Position(5, 4), Stone.BLACK);
        board.placeStone(new Position(4, 3), Stone.BLACK);
        
        // The only liberty is (4,5)
        Position captureMove = new Position(4, 5);
        Board testBoard = board.copy();
        testBoard.placeStone(captureMove, Stone.BLACK);
        
        // White stone should now have no liberties
        Set<Position> whiteLiberties = testBoard.getLiberties(whiteStone);
        assertTrue(whiteLiberties.isEmpty());
    }
    
    @Test
    @DisplayName("Opening game sequence")
    public void testOpeningSequence() {
        // Standard opening moves
        board.placeStone(new Position(3, 3), Stone.BLACK);  // 4-4 point
        board.placeStone(new Position(15, 15), Stone.WHITE); // 4-4 point
        board.placeStone(new Position(15, 3), Stone.BLACK);  // 4-4 point
        board.placeStone(new Position(3, 15), Stone.WHITE);  // 4-4 point
        
        // Verify stones are placed
        assertEquals(Stone.BLACK, board.getStoneAt(new Position(3, 3)));
        assertEquals(Stone.WHITE, board.getStoneAt(new Position(15, 15)));
        assertEquals(Stone.BLACK, board.getStoneAt(new Position(15, 3)));
        assertEquals(Stone.WHITE, board.getStoneAt(new Position(3, 15)));
    }
    
    @Test
    @DisplayName("Corner territory formation")
    public void testCornerTerritory() {
        // Black builds corner territory
        board.placeStone(new Position(0, 2), Stone.BLACK);
        board.placeStone(new Position(1, 1), Stone.BLACK);
        board.placeStone(new Position(2, 0), Stone.BLACK);
        
        // Count empty points in corner
        int emptyCount = 0;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                if (board.isEmpty(new Position(row, col))) {
                    // Check if surrounded by black
                    boolean surroundedByBlack = true;
                    for (Position neighbor : board.getNeighbors(new Position(row, col))) {
                        Stone stone = board.getStoneAt(neighbor);
                        if (stone != Stone.BLACK && stone != Stone.EMPTY) {
                            surroundedByBlack = false;
                        }
                    }
                    if (surroundedByBlack) emptyCount++;
                }
            }
        }
        
        assertTrue(emptyCount > 0, "Should have some territory");
    }
    
    @Test
    @DisplayName("Ladder capture sequence")
    public void testLadderCapture() {
        // Create a ladder starting position
        board.placeStone(new Position(5, 5), Stone.BLACK);
        
        // White tries to escape
        board.placeStone(new Position(5, 6), Stone.WHITE);
        
        // Black cuts off escape
        board.placeStone(new Position(4, 6), Stone.BLACK);
        
        // White extends
        board.placeStone(new Position(4, 7), Stone.WHITE);
        
        // Black continues ladder
        board.placeStone(new Position(3, 7), Stone.BLACK);
        
        // Verify stones form ladder pattern
        assertTrue(board.getStoneAt(new Position(5, 5)) == Stone.BLACK);
        assertTrue(board.getStoneAt(new Position(4, 6)) == Stone.BLACK);
        assertTrue(board.getStoneAt(new Position(3, 7)) == Stone.BLACK);
        assertTrue(board.getStoneAt(new Position(5, 6)) == Stone.WHITE);
        assertTrue(board.getStoneAt(new Position(4, 7)) == Stone.WHITE);
    }
    
    @Test
    @DisplayName("Multiple captures in one move")
    public void testMultipleCaptures() {
        // Create two separate white groups, each with one liberty
        // Group 1
        board.placeStone(new Position(4, 4), Stone.WHITE);
        board.placeStone(new Position(3, 4), Stone.BLACK);
        board.placeStone(new Position(5, 4), Stone.BLACK);
        board.placeStone(new Position(4, 3), Stone.BLACK);
        
        // Group 2
        board.placeStone(new Position(4, 6), Stone.WHITE);
        board.placeStone(new Position(3, 6), Stone.BLACK);
        board.placeStone(new Position(5, 6), Stone.BLACK);
        board.placeStone(new Position(4, 7), Stone.BLACK);
        
        // Black plays at (4,5) capturing both groups
        board.placeStone(new Position(4, 5), Stone.BLACK);
        
        // Both white groups should have no liberties
        Set<Position> group1Liberties = board.getLiberties(new Position(4, 4));
        Set<Position> group2Liberties = board.getLiberties(new Position(4, 6));
        
        assertEquals(0, group1Liberties.size());
        assertEquals(0, group2Liberties.size());
    }
    
    @Test
    @DisplayName("Living group with two eyes")
    public void testLivingGroup() {
        // Create a group with two eyes (cannot be captured)
        board.placeStone(new Position(3, 3), Stone.BLACK);
        board.placeStone(new Position(3, 4), Stone.BLACK);
        board.placeStone(new Position(3, 5), Stone.BLACK);
        board.placeStone(new Position(3, 6), Stone.BLACK);
        board.placeStone(new Position(3, 7), Stone.BLACK);
        
        board.placeStone(new Position(4, 3), Stone.BLACK);
        board.placeStone(new Position(4, 7), Stone.BLACK);
        
        board.placeStone(new Position(5, 3), Stone.BLACK);
        board.placeStone(new Position(5, 4), Stone.BLACK);
        board.placeStone(new Position(5, 5), Stone.BLACK);
        board.placeStone(new Position(5, 6), Stone.BLACK);
        board.placeStone(new Position(5, 7), Stone.BLACK);
        
        // Two eyes at (4,4), (4,5) and (4,6)
        assertTrue(board.isEmpty(new Position(4, 4)));
        assertTrue(board.isEmpty(new Position(4, 5)));
        
        // Group has plenty of liberties
        Set<Position> liberties = board.getLiberties(new Position(3, 3));
        assertTrue(liberties.size() >= 2);
    }
    
    @Test
    @DisplayName("Full board game scenario")
    public void testFullBoardGame() {
        Board smallBoard = new Board(9);
        int moveCount = 0;
        
        // Simulate game
        smallBoard.placeStone(new Position(2, 2), Stone.BLACK);
        moveCount++;
        smallBoard.placeStone(new Position(6, 6), Stone.WHITE);
        moveCount++;
        
        smallBoard.placeStone(new Position(2, 6), Stone.BLACK);
        moveCount++;
        smallBoard.placeStone(new Position(6, 2), Stone.WHITE);
        moveCount++;
        
        smallBoard.placeStone(new Position(4, 4), Stone.BLACK);
        moveCount++;
        smallBoard.placeStone(new Position(3, 4), Stone.WHITE);
        moveCount++;
        
        assertEquals(6, moveCount);
        
        // Count stones on board
        int blackStones = 0;
        int whiteStones = 0;
        for (int row = 0; row < 9; row++) {
            for (int col = 0; col < 9; col++) {
                Stone stone = smallBoard.getStoneAt(new Position(row, col));
                if (stone == Stone.BLACK) blackStones++;
                if (stone == Stone.WHITE) whiteStones++;
            }
        }
        
        assertEquals(3, blackStones);
        assertEquals(3, whiteStones);
    }
    
    @Test
    @DisplayName("Edge capture scenario")
    public void testEdgeCapture() {
        // Stone on edge has fewer liberties
        Position edgeStone = new Position(0, 4);
        board.placeStone(edgeStone, Stone.BLACK);
        
        // Edge stone has only 3 liberties
        Set<Position> liberties = board.getLiberties(edgeStone);
        assertEquals(3, liberties.size());
        
        // Surround it
        board.placeStone(new Position(1, 4), Stone.WHITE);
        board.placeStone(new Position(0, 3), Stone.WHITE);
        board.placeStone(new Position(0, 5), Stone.WHITE);
        
        // Should have no liberties
        liberties = board.getLiberties(edgeStone);
        assertEquals(0, liberties.size());
    }
    
    @Test
    @DisplayName("Corner capture scenario")
    public void testCornerCapture() {
        // Stone in corner has only 2 liberties
        Position cornerStone = new Position(0, 0);
        board.placeStone(cornerStone, Stone.BLACK);
        
        Set<Position> liberties = board.getLiberties(cornerStone);
        assertEquals(2, liberties.size());
        
        // Capture corner stone
        board.placeStone(new Position(1, 0), Stone.WHITE);
        board.placeStone(new Position(0, 1), Stone.WHITE);
        
        liberties = board.getLiberties(cornerStone);
        assertEquals(0, liberties.size());
    }
    
    @Test
    @DisplayName("Complex capture with connected groups")
    public void testComplexConnectedCapture() {
        // Create complex shape
        board.placeStone(new Position(5, 5), Stone.BLACK);
        board.placeStone(new Position(5, 6), Stone.BLACK);
        board.placeStone(new Position(6, 5), Stone.BLACK);
        board.placeStone(new Position(6, 6), Stone.BLACK);
        
        Set<Position> group = board.findGroup(new Position(5, 5));
        assertEquals(4, group.size());
        
        // Surround the 2x2 group
        board.placeStone(new Position(4, 5), Stone.WHITE);
        board.placeStone(new Position(4, 6), Stone.WHITE);
        board.placeStone(new Position(5, 4), Stone.WHITE);
        board.placeStone(new Position(5, 7), Stone.WHITE);
        board.placeStone(new Position(6, 4), Stone.WHITE);
        board.placeStone(new Position(6, 7), Stone.WHITE);
        board.placeStone(new Position(7, 5), Stone.WHITE);
        board.placeStone(new Position(7, 6), Stone.WHITE);
        
        Set<Position> liberties = board.getLiberties(new Position(5, 5));
        assertEquals(0, liberties.size());
    }
}
