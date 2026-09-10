import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import Shogi.*;
import Shogi.pieces.*;

/**
 * Unit tests for Shogi game components
 */
public class ShogiGameTest {
    
    private Board board;
    
    @BeforeEach
    public void setUp() {
        board = new Board();
    }
    
    @Test
    @DisplayName("Board initializes with correct 9x9 Shogi position")
    public void testBoardInitialization() {
        board.setupInitialPosition();
        
        // Test kings
        ShogiPiece blackKing = board.getPiece(new Position(8, 4));
        assertNotNull(blackKing, "Black king should be at position (8,4)");
        assertTrue(blackKing instanceof King);
        assertEquals(Color.BLACK, blackKing.getColor());
        
        ShogiPiece whiteKing = board.getPiece(new Position(0, 4));
        assertNotNull(whiteKing, "White king should be at position (0,4)");
        assertTrue(whiteKing instanceof King);
        assertEquals(Color.WHITE, whiteKing.getColor());
        
        // Test rooks
        assertNotNull(board.getPiece(new Position(7, 7)), "Black rook should exist");
        assertTrue(board.getPiece(new Position(7, 7)) instanceof Rook);
        
        // Test bishops
        assertNotNull(board.getPiece(new Position(7, 1)), "Black bishop should exist");
        assertTrue(board.getPiece(new Position(7, 1)) instanceof Bishop);
        
        // Test pawns (row 2 for black, row 6 for white)
        for (int col = 0; col < 9; col++) {
            ShogiPiece blackPawn = board.getPiece(new Position(6, col));
            assertNotNull(blackPawn, "Black pawn should exist at col " + col);
            assertTrue(blackPawn instanceof Pawn);
            
            ShogiPiece whitePawn = board.getPiece(new Position(2, col));
            assertNotNull(whitePawn, "White pawn should exist at col " + col);
            assertTrue(whitePawn instanceof Pawn);
        }
        
        // Test empty center rows
        for (int row = 3; row < 6; row++) {
            for (int col = 0; col < 9; col++) {
                assertNull(board.getPiece(new Position(row, col)), 
                    "Center should be empty at " + row + "," + col);
            }
        }
    }
    
    @Test
    @DisplayName("Position equality works correctly")
    public void testPositionEquality() {
        Position pos1 = new Position(3, 5);
        Position pos2 = new Position(3, 5);
        Position pos3 = new Position(5, 3);
        
        assertEquals(pos1.getRow(), pos2.getRow());
        assertEquals(pos1.getCol(), pos2.getCol());
        assertNotEquals(pos1.getRow(), pos3.getRow());
        assertNotEquals(pos1.getCol(), pos3.getCol());
        assertEquals(3, pos1.getRow());
        assertEquals(5, pos1.getCol());
    }
    
    @Test
    @DisplayName("Pawn moves one square forward")
    public void testPawnMove() {
        board.setupInitialPosition();
        
        // Black pawn moves forward (up)
        Position from = new Position(6, 4);
        Position to = new Position(5, 4);
        
        ShogiPiece pawn = board.getPiece(from);
        assertTrue(pawn instanceof Pawn);
        assertTrue(pawn.isValidMove(from, to, board), "Black pawn should move forward");
        
        // Cannot move backward
        assertFalse(pawn.isValidMove(to, from, board), "Pawn cannot move backward");
    }
    
    @Test
    @DisplayName("Gold General movement")
    public void testGoldGeneralMove() {
        Board emptyBoard = new Board();
        GoldGeneral gold = new GoldGeneral(Color.BLACK);
        Position center = new Position(4, 4);
        emptyBoard.placePiece(center, gold);
        
        // Gold can move forward, sideways, and diagonally forward
        assertTrue(gold.isValidMove(center, new Position(3, 4), emptyBoard)); // Forward
        assertTrue(gold.isValidMove(center, new Position(4, 3), emptyBoard)); // Left
        assertTrue(gold.isValidMove(center, new Position(4, 5), emptyBoard)); // Right
        assertTrue(gold.isValidMove(center, new Position(3, 3), emptyBoard)); // Diag forward-left
        assertTrue(gold.isValidMove(center, new Position(3, 5), emptyBoard)); // Diag forward-right
        assertTrue(gold.isValidMove(center, new Position(5, 4), emptyBoard)); // Backward
        
        // Cannot move diagonally backward
        assertFalse(gold.isValidMove(center, new Position(5, 3), emptyBoard));
        assertFalse(gold.isValidMove(center, new Position(5, 5), emptyBoard));
    }
    
    @Test
    @DisplayName("Silver General movement")
    public void testSilverGeneralMove() {
        Board emptyBoard = new Board();
        SilverGeneral silver = new SilverGeneral(Color.BLACK);
        Position center = new Position(4, 4);
        emptyBoard.placePiece(center, silver);
        
        // Silver can move forward and diagonally
        assertTrue(silver.isValidMove(center, new Position(3, 4), emptyBoard)); // Forward
        assertTrue(silver.isValidMove(center, new Position(3, 3), emptyBoard)); // Diag forward
        assertTrue(silver.isValidMove(center, new Position(3, 5), emptyBoard)); // Diag forward
        assertTrue(silver.isValidMove(center, new Position(5, 3), emptyBoard)); // Diag backward
        assertTrue(silver.isValidMove(center, new Position(5, 5), emptyBoard)); // Diag backward
        
        // Cannot move sideways or straight back
        assertFalse(silver.isValidMove(center, new Position(4, 3), emptyBoard));
        assertFalse(silver.isValidMove(center, new Position(4, 5), emptyBoard));
        assertFalse(silver.isValidMove(center, new Position(5, 4), emptyBoard));
    }
    
    @Test
    @DisplayName("Knight movement (Shogi style)")
    public void testKnightMove() {
        board.setupInitialPosition();
        Position from = new Position(8, 1);
        
        // Knight moves 2 forward, 1 sideways
        Position to = new Position(6, 0);
        ShogiPiece knight = board.getPiece(from);
        assertTrue(knight instanceof Knight);
        assertTrue(knight.isValidMove(from, to, board), "Knight should move in L-shape forward");
    }
    
    @Test
    @DisplayName("Lance moves multiple squares forward")
    public void testLanceMove() {
        Board emptyBoard = new Board();
        Lance lance = new Lance(Color.BLACK);
        Position from = new Position(4, 4);
        emptyBoard.placePiece(from, lance);
        
        // Can move any number of squares forward (toward row 0 for black)
        assertTrue(lance.isValidMove(from, new Position(3, 4), emptyBoard));
        assertTrue(lance.isValidMove(from, new Position(2, 4), emptyBoard));
        assertTrue(lance.isValidMove(from, new Position(0, 4), emptyBoard));
        
        // Cannot move backward or sideways
        assertFalse(lance.isValidMove(from, new Position(5, 4), emptyBoard));
        assertFalse(lance.isValidMove(from, new Position(4, 5), emptyBoard));
    }
    
    @Test
    @DisplayName("Rook movement in Shogi")
    public void testRookMove() {
        Board emptyBoard = new Board();
        Rook rook = new Rook(Color.BLACK);
        Position center = new Position(4, 4);
        emptyBoard.placePiece(center, rook);
        
        // Vertical and horizontal movement
        assertTrue(rook.isValidMove(center, new Position(0, 4), emptyBoard));
        assertTrue(rook.isValidMove(center, new Position(8, 4), emptyBoard));
        assertTrue(rook.isValidMove(center, new Position(4, 0), emptyBoard));
        assertTrue(rook.isValidMove(center, new Position(4, 8), emptyBoard));
        
        // Cannot move diagonally
        assertFalse(rook.isValidMove(center, new Position(6, 6), emptyBoard));
    }
    
    @Test
    @DisplayName("Bishop movement in Shogi")
    public void testBishopMove() {
        Board emptyBoard = new Board();
        Bishop bishop = new Bishop(Color.BLACK);
        Position center = new Position(4, 4);
        emptyBoard.placePiece(center, bishop);
        
        // Diagonal movement
        assertTrue(bishop.isValidMove(center, new Position(0, 0), emptyBoard));
        assertTrue(bishop.isValidMove(center, new Position(8, 8), emptyBoard));
        assertTrue(bishop.isValidMove(center, new Position(2, 6), emptyBoard));
        
        // Cannot move straight
        assertFalse(bishop.isValidMove(center, new Position(4, 8), emptyBoard));
    }
    
    @Test
    @DisplayName("Piece promotion")
    public void testPiecePromotion() {
        Pawn pawn = new Pawn(Color.BLACK);
        assertFalse(pawn.isPromoted(), "Pawn should not be promoted initially");
        
        pawn.promote();
        assertTrue(pawn.isPromoted(), "Pawn should be promoted after promotion");
        
        // Promoted piece cannot be promoted again
        pawn.setPromoted(false);
        assertFalse(pawn.isPromoted());
    }
    
    @Test
    @DisplayName("Promotion zone detection")
    public void testPromotionZone() {
        // Black promotion zone is rows 0-2
        assertTrue(board.isInPromotionZone(new Position(0, 4), Color.BLACK));
        assertTrue(board.isInPromotionZone(new Position(1, 4), Color.BLACK));
        assertTrue(board.isInPromotionZone(new Position(2, 4), Color.BLACK));
        assertFalse(board.isInPromotionZone(new Position(3, 4), Color.BLACK));
        
        // White promotion zone is rows 6-8
        assertTrue(board.isInPromotionZone(new Position(6, 4), Color.WHITE));
        assertTrue(board.isInPromotionZone(new Position(7, 4), Color.WHITE));
        assertTrue(board.isInPromotionZone(new Position(8, 4), Color.WHITE));
        assertFalse(board.isInPromotionZone(new Position(5, 4), Color.WHITE));
    }
    
    @Test
    @DisplayName("Piece capture mechanics")
    public void testPieceCapture() {
        board.setupInitialPosition();
        
        Position blackPawnPos = new Position(2, 4);
        ShogiPiece captured = board.capturePiece(blackPawnPos);
        
        assertNotNull(captured, "Should capture piece");
        assertTrue(captured instanceof Pawn);
        assertNull(board.getPiece(blackPawnPos), "Square should be empty after capture");
    }
    
    @Test
    @DisplayName("Hand management - add and remove pieces")
    public void testHandManagement() {
        Player player = new Player("Test", Color.BLACK);
        
        // Add pieces to hand
        Pawn pawn = new Pawn(Color.BLACK);
        player.addToHand(pawn);
        
        String code = pawn.getHandNotation();
        assertNotNull(player.getFromHand(code), "Hand should contain pawn");
        assertTrue(player.getHandDisplay().contains(code), "Hand display should list pawn");
        
        // Remove from hand
        player.removeFromHand(code);
        assertNull(player.getFromHand(code), "Hand should no longer contain pawn");
    }
    
    @Test
    @DisplayName("Promoted rook gains diagonal movement")
    public void testPromotedRookMovement() {
        Board emptyBoard = new Board();
        Rook rook = new Rook(Color.BLACK);
        rook.promote();
        Position center = new Position(4, 4);
        emptyBoard.placePiece(center, rook);
        
        // Still moves like rook
        assertTrue(rook.isValidMove(center, new Position(0, 4), emptyBoard));
        
        // Can now also move one square diagonally
        assertTrue(rook.isValidMove(center, new Position(3, 3), emptyBoard));
        assertTrue(rook.isValidMove(center, new Position(5, 5), emptyBoard));
    }
    
    @Test
    @DisplayName("Promoted bishop gains orthogonal movement")
    public void testPromotedBishopMovement() {
        Board emptyBoard = new Board();
        Bishop bishop = new Bishop(Color.BLACK);
        bishop.promote();
        Position center = new Position(4, 4);
        emptyBoard.placePiece(center, bishop);
        
        // Still moves diagonally
        assertTrue(bishop.isValidMove(center, new Position(0, 0), emptyBoard));
        
        // Can now also move one square orthogonally
        assertTrue(bishop.isValidMove(center, new Position(3, 4), emptyBoard));
        assertTrue(bishop.isValidMove(center, new Position(4, 5), emptyBoard));
    }
}
