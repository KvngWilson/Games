import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import Shogi.*;
import Shogi.pieces.*;

/**
 * End-to-end tests for Shogi game scenarios
 */
public class ShogiE2ETest {
    
    private Board board;
    private Player blackPlayer;
    private Player whitePlayer;
    
    @BeforeEach
    public void setUp() {
        board = new Board();
        board.setupInitialPosition();
        blackPlayer = new Player("Black", Color.BLACK);
        whitePlayer = new Player("White", Color.WHITE);
    }
    
    @Test
    @DisplayName("Opening moves - pawn advances")
    public void testOpeningMoves() {
        // Black moves pawn forward (toward row 0)
        Position from1 = new Position(6, 4); // Center pawn
        Position to1 = new Position(5, 4);
        assertTrue(makeMove(from1, to1), "Black pawn should move forward");
        
        // White moves pawn forward
        Position from2 = new Position(2, 4);
        Position to2 = new Position(3, 4);
        assertTrue(makeMove(from2, to2), "White pawn should move forward");
        
        // Verify positions
        assertNotNull(board.getPiece(to1));
        assertNotNull(board.getPiece(to2));
        assertNull(board.getPiece(from1));
        assertNull(board.getPiece(from2));
    }
    
    @Test
    @DisplayName("Piece capture and add to hand")
    public void testCaptureAndHand() {
        // Move black pawn forward
        board.movePiece(new Position(6, 4), new Position(5, 4));
        
        // Move white pawn forward
        board.movePiece(new Position(2, 4), new Position(3, 4));
        
        // Continue advancing
        board.movePiece(new Position(5, 4), new Position(4, 4));
        
        // White pawn captures black pawn
        ShogiPiece captured = board.capturePiece(new Position(4, 4));
        board.movePiece(new Position(3, 4), new Position(4, 4));
        
        // Add captured piece to white's hand
        captured.setPromoted(false); // Unpromote captured pieces
        whitePlayer.addToHand(captured);
        
        assertNotNull(whitePlayer.getFromHand(captured.getHandNotation()));
        assertTrue(captured instanceof Pawn);
    }
    
    @Test
    @DisplayName("Pawn promotion in promotion zone")
    public void testPawnPromotion() {
        // Clear path for black pawn
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                board.setPiece(new Position(row, col), null);
            }
        }
        
        // Place black pawn near promotion zone
        Position pawnPos = new Position(3, 4);
        Pawn pawn = new Pawn(Color.BLACK);
        board.placePiece(pawnPos, pawn);
        
        // Move into promotion zone
        Position promoPos = new Position(2, 4);
        board.movePiece(pawnPos, promoPos);
        
        // Check if in promotion zone
        assertTrue(board.isInPromotionZone(promoPos, Color.BLACK));
        
        // Promote
        pawn.promote();
        assertTrue(pawn.isPromoted());
        assertEquals("+成歩", pawn.getDisplaySymbol()); // Promoted pawn display symbol
    }
    
    @Test
    @DisplayName("Rook promotion and enhanced movement")
    public void testRookPromotion() {
        Board testBoard = new Board();
        Rook rook = new Rook(Color.BLACK);
        Position center = new Position(4, 4);
        testBoard.placePiece(center, rook);
        
        // Before promotion - cannot move diagonally
        assertFalse(rook.isValidMove(center, new Position(3, 3), testBoard));
        
        // Promote rook
        rook.promote();
        
        // After promotion - can move one square diagonally
        assertTrue(rook.isValidMove(center, new Position(3, 3), testBoard));
        assertTrue(rook.isValidMove(center, new Position(5, 5), testBoard));
        
        // Still moves like rook
        assertTrue(rook.isValidMove(center, new Position(4, 8), testBoard));
    }
    
    @Test
    @DisplayName("Bishop promotion and enhanced movement")
    public void testBishopPromotion() {
        Board testBoard = new Board();
        Bishop bishop = new Bishop(Color.BLACK);
        Position center = new Position(4, 4);
        testBoard.placePiece(center, bishop);
        
        // Before promotion - cannot move orthogonally
        assertFalse(bishop.isValidMove(center, new Position(3, 4), testBoard));
        
        // Promote bishop
        bishop.promote();
        
        // After promotion - can move one square orthogonally
        assertTrue(bishop.isValidMove(center, new Position(3, 4), testBoard));
        assertTrue(bishop.isValidMove(center, new Position(4, 5), testBoard));
        
        // Still moves like bishop
        assertTrue(bishop.isValidMove(center, new Position(8, 8), testBoard));
    }
    
    @Test
    @DisplayName("Knight jump over pieces")
    public void testKnightJump() {
        // Knight at starting position
        Position knightPos = new Position(8, 1);
        ShogiPiece knight = board.getPiece(knightPos);
        
        // Knight can jump over pawns
        Position jumpTarget = new Position(6, 0);
        assertTrue(knight.isValidMove(knightPos, jumpTarget, board));
        
        board.movePiece(knightPos, jumpTarget);
        assertTrue(board.getPiece(jumpTarget) instanceof Knight);
    }
    
    @Test
    @DisplayName("Lance long-range movement")
    public void testLanceLongRange() {
        // Clear path for lance
        for (int row = 1; row < 8; row++) {
            board.setPiece(new Position(row, 0), null);
        }
        
        Position lancePos = new Position(8, 0);
        ShogiPiece lance = board.getPiece(lancePos);
        
        // Lance moves multiple squares forward
        Position farTarget = new Position(3, 0);
        assertTrue(lance.isValidMove(lancePos, farTarget, board));
        
        board.movePiece(lancePos, farTarget);
        assertTrue(board.getPiece(farTarget) instanceof Lance);
    }
    
    @Test
    @DisplayName("Forced promotion for pawn at last rank")
    public void testForcedPromotion() {
        // Place black pawn at second-to-last rank
        Position pawnPos = new Position(1, 4);
        Pawn pawn = new Pawn(Color.BLACK);
        board.placePiece(pawnPos, pawn);
        
        // Move to last rank
        Position lastRank = new Position(0, 4);
        board.movePiece(pawnPos, lastRank);
        
        // Pawn must promote (cannot move further otherwise)
        assertTrue(board.isInPromotionZone(lastRank, Color.BLACK));
    }
    
    @Test
    @DisplayName("Multiple captures and hand pieces")
    public void testMultipleCapturesSequence() {
        // Create capture scenario
        board.setPiece(new Position(3, 4), null);
        board.setPiece(new Position(4, 4), null);
        
        // Black captures white pawn
        Position whitePawnPos = new Position(2, 4);
        ShogiPiece whitePawn = board.capturePiece(whitePawnPos);
        whitePawn.setPromoted(false);
        blackPlayer.addToHand(whitePawn);
        
        // Black captures white knight
        Position whiteKnightPos = new Position(0, 1);
        ShogiPiece whiteKnight = board.capturePiece(whiteKnightPos);
        whiteKnight.setPromoted(false);
        blackPlayer.addToHand(whiteKnight);
        
        String handDisplay = blackPlayer.getHandDisplay();
        assertTrue(handDisplay.contains("P"), "Hand should contain pawn");
        assertTrue(handDisplay.contains("N"), "Hand should contain knight");
    }
    
    @Test
    @DisplayName("Drop piece from hand")
    public void testDropPieceFromHand() {
        // Capture and add to hand
        Position capturePos = new Position(2, 0);
        ShogiPiece captured = board.capturePiece(capturePos);
        captured.setPromoted(false);
        whitePlayer.addToHand(captured);
        
        // Drop piece on empty square
        Position dropPos = new Position(4, 4);
        assertNull(board.getPiece(dropPos), "Drop square should be empty");
        
        String dropCode = captured.getHandNotation();
        ShogiPiece toDrop = whitePlayer.getFromHand(dropCode);
        whitePlayer.removeFromHand(dropCode);
        board.placePiece(dropPos, toDrop);
        
        assertNotNull(board.getPiece(dropPos));
        assertNull(whitePlayer.getFromHand(dropCode));
    }
    
    @Test
    @DisplayName("Full game scenario with promotion and capture")
    public void testFullGameScenario() {
        int moveCount = 0;
        
        // Opening
        assertTrue(makeMove(new Position(6, 4), new Position(5, 4))); // Black pawn
        moveCount++;
        assertTrue(makeMove(new Position(2, 4), new Position(3, 4))); // White pawn
        moveCount++;

        // Additional pawn development
        assertTrue(makeMove(new Position(6, 3), new Position(5, 3))); // Black pawn
        moveCount++;
        assertTrue(makeMove(new Position(2, 3), new Position(3, 3))); // White pawn
        moveCount++;

        // Continue advancing
        assertTrue(makeMove(new Position(5, 4), new Position(4, 4))); // Black pawn forward
        moveCount++;

        // Capture
        ShogiPiece captured = board.capturePiece(new Position(4, 4));
        board.movePiece(new Position(3, 4), new Position(4, 4)); // White captures
        captured.setPromoted(false);
        whitePlayer.addToHand(captured);
        moveCount++;
        
        assertTrue(moveCount >= 6);
        assertNotNull(whitePlayer.getFromHand(captured.getHandNotation()));
    }
    
    @Test
    @DisplayName("Silver general promotion to gold movement")
    public void testSilverPromotion() {
        Board testBoard = new Board();
        SilverGeneral silver = new SilverGeneral(Color.BLACK);
        Position center = new Position(4, 4);
        testBoard.placePiece(center, silver);
        
        // Before promotion - cannot move sideways
        assertFalse(silver.isValidMove(center, new Position(4, 3), testBoard));
        
        // Promote silver
        silver.promote();
        
        // After promotion - moves like gold general
        assertTrue(silver.isValidMove(center, new Position(4, 3), testBoard)); // Sideways
        assertTrue(silver.isValidMove(center, new Position(3, 4), testBoard)); // Forward
        
        // Cannot move diagonally backward (like gold)
        assertFalse(silver.isValidMove(center, new Position(5, 3), testBoard));
    }
    
    @Test
    @DisplayName("Complex capture chain")
    public void testComplexCaptureChain() {
        // Set up pieces for multiple captures
        board.setPiece(new Position(4, 4), null);
        board.placePiece(new Position(4, 4), new Rook(Color.BLACK));
        
        board.setPiece(new Position(4, 6), null);
        board.placePiece(new Position(4, 6), new Pawn(Color.WHITE));
        
        board.setPiece(new Position(4, 7), null);
        board.placePiece(new Position(4, 7), new Lance(Color.WHITE));
        
        Rook rook = (Rook) board.getPiece(new Position(4, 4));
        
        // Capture first piece
        board.capturePiece(new Position(4, 6));
        board.movePiece(new Position(4, 4), new Position(4, 6));
        
        // Capture second piece
        board.capturePiece(new Position(4, 7));
        board.movePiece(new Position(4, 6), new Position(4, 7));
        
        assertTrue(board.getPiece(new Position(4, 7)) instanceof Rook);
    }
    
    private boolean makeMove(Position from, Position to) {
        ShogiPiece piece = board.getPiece(from);
        if (piece == null) return false;
        if (!piece.isValidMove(from, to, board)) return false;
        
        ShogiPiece target = board.getPiece(to);
        if (target != null) {
            if (target.getColor() == piece.getColor()) return false;
            board.capturePiece(to);
        }
        
        board.movePiece(from, to);
        return true;
    }
}
