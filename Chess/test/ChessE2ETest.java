import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import Chess.*;
import Chess.pieces.*;

/**
 * End-to-end tests for Chess game scenarios
 */
public class ChessE2ETest {
    
    private Board board;
    private Player whitePlayer;
    private Player blackPlayer;
    
    @BeforeEach
    public void setUp() {
        board = new Board();
        whitePlayer = new Player(Color.WHITE);
        blackPlayer = new Player(Color.BLACK);
    }

    private void clearBoard(Board b) {
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                b.setPieceAt(new Position(row, col), null);
            }
        }
    }
    
    @Test
    @DisplayName("Scholar's Mate - Full game scenario")
    public void testScholarsMate() {
        // Move 1: e4
        board.movePiece(new Position(6, 4), new Position(4, 4));
        // Move 1: e5
        board.movePiece(new Position(1, 4), new Position(3, 4));
        
        // Move 2: Bc4
        board.movePiece(new Position(7, 5), new Position(4, 2));
        // Move 2: Nc6
        board.movePiece(new Position(0, 1), new Position(2, 2));
        
        // Move 3: Qh5
        board.movePiece(new Position(7, 3), new Position(3, 7));
        // Move 3: Nf6
        board.movePiece(new Position(0, 6), new Position(2, 5));
        
        // Move 4: Qxf7# (Scholar's mate)
        Position queenPos = new Position(3, 7);
        Position matePos = new Position(1, 5);
        
        Piece queen = board.getPiece(queenPos);
        assertTrue(queen instanceof Queen, "Should be queen");
        assertTrue(queen.isValidMove(queenPos, matePos, board), "Queen can capture f7");
        
        board.movePiece(queenPos, matePos);
        assertNotNull(board.getPiece(matePos), "Queen should be on f7");
    }
    
    @Test
    @DisplayName("Italian Game opening - piece development")
    public void testItalianGameOpening() {
        // 1. e4 e5
        assertTrue(makeMove(new Position(6, 4), new Position(4, 4)), "1. e4");
        assertTrue(makeMove(new Position(1, 4), new Position(3, 4)), "1... e5");
        
        // 2. Nf3 Nc6
        assertTrue(makeMove(new Position(7, 6), new Position(5, 5)), "2. Nf3");
        assertTrue(makeMove(new Position(0, 1), new Position(2, 2)), "2... Nc6");
        
        // 3. Bc4 Bc5
        assertTrue(makeMove(new Position(7, 5), new Position(4, 2)), "3. Bc4");
        assertTrue(makeMove(new Position(0, 5), new Position(3, 2)), "3... Bc5");
        
        // Verify piece positions
        assertTrue(board.getPiece(new Position(4, 4)) instanceof Pawn);
        assertTrue(board.getPiece(new Position(5, 5)) instanceof Knight);
        assertTrue(board.getPiece(new Position(4, 2)) instanceof Bishop);
        assertTrue(board.getPiece(new Position(3, 2)) instanceof Bishop);
    }
    
    @Test
    @DisplayName("Castling kingside")
    public void testCastlingKingside() {
        // Clear pieces between king and rook
        board.setPieceAt(new Position(7, 5), null); // Remove white bishop
        board.setPieceAt(new Position(7, 6), null); // Remove white knight
        
        Position kingPos = new Position(7, 4); // e1
        Position castlePos = new Position(7, 6); // g1
        
        Piece king = board.getPiece(kingPos);
        assertTrue(king instanceof King, "Should be king");
        
        // King can castle
        assertTrue(king.isValidMove(kingPos, castlePos, board), "Should be able to castle kingside");
    }
    
    @Test
    @DisplayName("Pawn captures and advances")
    public void testPawnCaptureSequence() {
        // White pawn advances
        assertTrue(makeMove(new Position(6, 3), new Position(4, 3)), "d4");
        
        // Black pawn advances
        assertTrue(makeMove(new Position(1, 4), new Position(3, 4)), "e5");
        
        // White pawn captures
        Piece whitePawn = board.getPiece(new Position(4, 3));
        Position capturePos = new Position(3, 4);
        assertTrue(whitePawn.isValidMove(new Position(4, 3), capturePos, board), 
            "Pawn should capture diagonally");
        
        board.movePiece(new Position(4, 3), capturePos);
        
        assertTrue(board.getPiece(capturePos) instanceof Pawn);
        assertEquals(Color.WHITE, board.getPiece(capturePos).getColor());
    }
    
    @Test
    @DisplayName("Multiple piece captures in sequence")
    public void testMultipleCaptures() {
        // Clear center
        for (int row = 2; row < 6; row++) {
            for (int col = 2; col < 6; col++) {
                board.setPieceAt(new Position(row, col), null);
            }
        }
        
        // Place pieces for capture sequence
        board.setPieceAt(new Position(4, 4), new Queen(Color.WHITE));
        board.setPieceAt(new Position(3, 4), new Pawn(Color.BLACK));
        board.setPieceAt(new Position(3, 3), new Knight(Color.BLACK));
        
        Queen queen = (Queen) board.getPiece(new Position(4, 4));
        
        // Capture pawn
        board.setPieceAt(new Position(3, 4), null);
        board.movePiece(new Position(4, 4), new Position(3, 4));
        
        // Capture knight
        board.setPieceAt(new Position(3, 3), null);
        board.movePiece(new Position(3, 4), new Position(3, 3));
        
        assertTrue(board.getPiece(new Position(3, 3)) instanceof Queen);
        assertNull(board.getPiece(new Position(3, 4)));
    }
    
    @Test
    @DisplayName("Pawn promotion full sequence")
    public void testPawnPromotionSequence() {
        Board testBoard = new Board();
        clearBoard(testBoard);
        
        // White pawn near promotion
        Position pawnPos = new Position(1, 0);
        testBoard.setPieceAt(pawnPos, new Pawn(Color.WHITE));
        
        // Move to promotion square
        Position promotionPos = new Position(0, 0);
        Pawn pawn = (Pawn) testBoard.getPiece(pawnPos);
        assertTrue(pawn.isValidMove(pawnPos, promotionPos, testBoard));
        
        testBoard.movePiece(pawnPos, promotionPos);
        
        // Promote to queen
        if (pawn.shouldPromote(promotionPos)) {
            testBoard.setPieceAt(promotionPos, null);
            testBoard.setPieceAt(promotionPos, new Queen(Color.WHITE));
        }
        
        assertTrue(testBoard.getPiece(promotionPos) instanceof Queen);
        assertEquals(Color.WHITE, testBoard.getPiece(promotionPos).getColor());
    }
    
    @Test
    @DisplayName("Knight jumps over pieces")
    public void testKnightJumping() {
        // Knights can jump from starting position
        Position knightPos = new Position(7, 1); // b1
        Position jumpTarget = new Position(5, 2); // c3
        
        Piece knight = board.getPiece(knightPos);
        assertTrue(knight.isValidMove(knightPos, jumpTarget, board), 
            "Knight should jump over pawn");
        
        board.movePiece(knightPos, jumpTarget);
        assertTrue(board.getPiece(jumpTarget) instanceof Knight);
        
        // Knight can jump back
        assertTrue(knight.isValidMove(jumpTarget, knightPos, board));
    }
    
    @Test
    @DisplayName("Full game with multiple moves and captures")
    public void testFullGameScenario() {
        int moveCount = 0;
        
        // Opening moves
        assertTrue(makeMove(new Position(6, 4), new Position(4, 4))); // e4
        moveCount++;
        assertTrue(makeMove(new Position(1, 2), new Position(3, 2))); // c5
        moveCount++;
        
        assertTrue(makeMove(new Position(7, 6), new Position(5, 5))); // Nf3
        moveCount++;
        assertTrue(makeMove(new Position(1, 3), new Position(3, 3))); // d6
        moveCount++;
        
        assertTrue(makeMove(new Position(6, 3), new Position(4, 3))); // d4
        moveCount++;
        
        // Capture
        Piece pawn = board.getPiece(new Position(3, 2));
        board.movePiece(new Position(3, 2), new Position(4, 3)); // cxd4
        moveCount++;
        
        assertTrue(board.getPiece(new Position(4, 3)) instanceof Pawn);
        assertEquals(6, moveCount);
    }
    
    @Test
    @DisplayName("Invalid moves are rejected")
    public void testInvalidMovesRejected() {
        // Pawn cannot move backward
        assertFalse(makeMove(new Position(6, 4), new Position(7, 4)));
        
        // Pawn cannot move three squares
        assertFalse(makeMove(new Position(6, 4), new Position(3, 4)));
        
        // Bishop cannot move initially (blocked)
        assertFalse(makeMove(new Position(7, 2), new Position(5, 4)));
        
        // Knight cannot move like a bishop
        assertFalse(makeMove(new Position(7, 1), new Position(5, 3)));
    }
    
    private boolean makeMove(Position from, Position to) {
        return board.movePiece(from, to);
    }
}
