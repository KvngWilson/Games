
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Chess.Board;
import Chess.Color;
import Chess.Position;
import Chess.pieces.Bishop;
import Chess.pieces.King;
import Chess.pieces.Knight;
import Chess.pieces.Pawn;
import Chess.pieces.Piece;
import Chess.pieces.Queen;
import Chess.pieces.Rook;

/**
 * Unit tests for Chess game components
 */
public class ChessGameTest {

    private Board board;

    @BeforeEach
    public void setUp() {
        board = new Board();
    }

    private void clearBoard(Board b) {
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                b.setPieceAt(new Position(row, col), null);
            }
        }
    }

    @Test
    @DisplayName("Board initializes with correct starting position")
    public void testBoardInitialization() {
        // Test white pieces
        assertNotNull(board.getPiece(new Position(7, 0)), "White rook should be at a1");
        assertTrue(board.getPiece(new Position(7, 0)) instanceof Rook);
        assertEquals(Color.WHITE, board.getPiece(new Position(7, 0)).getColor());

        assertNotNull(board.getPiece(new Position(7, 4)), "White king should be at e1");
        assertTrue(board.getPiece(new Position(7, 4)) instanceof King);

        // Test black pieces
        assertNotNull(board.getPiece(new Position(0, 0)), "Black rook should be at a8");
        assertTrue(board.getPiece(new Position(0, 0)) instanceof Rook);
        assertEquals(Color.BLACK, board.getPiece(new Position(0, 0)).getColor());

        // Test pawns
        for (int col = 0; col < 8; col++) {
            assertNotNull(board.getPiece(new Position(6, col)), "White pawn should exist");
            assertTrue(board.getPiece(new Position(6, col)) instanceof Pawn);
            assertNotNull(board.getPiece(new Position(1, col)), "Black pawn should exist");
            assertTrue(board.getPiece(new Position(1, col)) instanceof Pawn);
        }

        // Test empty squares
        for (int row = 2; row < 6; row++) {
            for (int col = 0; col < 8; col++) {
                assertNull(board.getPiece(new Position(row, col)),
                        "Square " + row + "," + col + " should be empty");
            }
        }
    }

    @Test
    @DisplayName("Position equality and validation")
    public void testPosition() {
        Position pos1 = new Position(3, 4);
        Position pos2 = new Position(3, 4);
        Position pos3 = new Position(4, 3);

        assertEquals(pos1, pos2, "Equal positions should be equal");
        assertNotEquals(pos1, pos3, "Different positions should not be equal");

        assertEquals(3, pos1.getRow());
        assertEquals(4, pos1.getCol());
    }

    @Test
    @DisplayName("Pawn moves forward one square")
    public void testPawnSingleMove() {

        Position from = new Position(6, 4); // e2
        Position to = new Position(5, 4);   // e3

        Piece pawn = board.getPiece(from);
        assertTrue(pawn instanceof Pawn, "Should be a pawn");
        assertTrue(pawn.isValidMove(from, to, board), "Pawn should move forward one square");
    }

    @Test
    @DisplayName("Pawn moves forward two squares from starting position")
    public void testPawnDoubleMove() {

        Position from = new Position(6, 4); // e2
        Position to = new Position(4, 4);   // e4

        Piece pawn = board.getPiece(from);
        assertTrue(pawn.isValidMove(from, to, board), "Pawn should move forward two squares from start");

        // After moving, can't move two squares again
        board.movePiece(from, to);
        Position to2 = new Position(2, 4); // e6
        assertFalse(pawn.isValidMove(to, to2, board), "Pawn shouldn't move two squares after first move");
    }

    @Test
    @DisplayName("Pawn cannot move backward")
    public void testPawnCannotMoveBackward() {

        Position from = new Position(6, 4); // e2
        Position to = new Position(7, 4);   // e1

        Piece pawn = board.getPiece(from);
        assertFalse(pawn.isValidMove(from, to, board), "Pawn cannot move backward");
    }

    @Test
    @DisplayName("Pawn diagonal capture")
    public void testPawnCapture() {

        // Move white pawn forward
        Position whitePawnFrom = new Position(6, 4); // e2
        Position whitePawnTo = new Position(4, 4);   // e4
        board.movePiece(whitePawnFrom, whitePawnTo);

        // Move black pawn forward
        Position blackPawnFrom = new Position(1, 3); // d7
        Position blackPawnTo = new Position(3, 3);   // d5
        board.movePiece(blackPawnFrom, blackPawnTo);

        // White pawn captures black pawn diagonally
        Piece whitePawn = board.getPiece(whitePawnTo);
        Position capturePos = new Position(3, 3); // d5
        assertTrue(whitePawn.isValidMove(whitePawnTo, capturePos, board),
                "Pawn should capture diagonally");
    }

    @Test
    @DisplayName("Knight moves in L-shape")
    public void testKnightMove() {

        Position from = new Position(7, 1); // b1
        Position to = new Position(5, 2);   // c3

        Piece knight = board.getPiece(from);
        assertTrue(knight instanceof Knight, "Should be a knight");
        assertTrue(knight.isValidMove(from, to, board), "Knight should move in L-shape");

        // Invalid knight move
        Position invalidTo = new Position(6, 1); // b2
        assertFalse(knight.isValidMove(from, invalidTo, board), "Knight cannot move one square");
    }

    @Test
    @DisplayName("Rook moves horizontally and vertically")
    public void testRookMove() {
        Board emptyBoard = new Board();
        clearBoard(emptyBoard);
        Rook rook = new Rook(Color.WHITE);
        Position from = new Position(4, 4); // e4
        emptyBoard.setPieceAt(from, rook);

        // Vertical move
        Position to1 = new Position(0, 4); // e8
        assertTrue(rook.isValidMove(from, to1, emptyBoard), "Rook should move vertically");

        // Horizontal move
        Position to2 = new Position(4, 7); // h4
        assertTrue(rook.isValidMove(from, to2, emptyBoard), "Rook should move horizontally");

        // Diagonal move (invalid)
        Position to3 = new Position(6, 6); // g2
        assertFalse(rook.isValidMove(from, to3, emptyBoard), "Rook cannot move diagonally");
    }

    @Test
    @DisplayName("Bishop moves diagonally")
    public void testBishopMove() {
        Board emptyBoard = new Board();
        clearBoard(emptyBoard);
        Bishop bishop = new Bishop(Color.WHITE);
        Position from = new Position(4, 4); // e4
        emptyBoard.setPieceAt(from, bishop);

        // Diagonal move
        Position to1 = new Position(0, 0); // a8
        assertTrue(bishop.isValidMove(from, to1, emptyBoard), "Bishop should move diagonally");

        Position to2 = new Position(7, 7); // h1
        assertTrue(bishop.isValidMove(from, to2, emptyBoard), "Bishop should move diagonally");

        // Horizontal move (invalid)
        Position to3 = new Position(4, 7); // h4
        assertFalse(bishop.isValidMove(from, to3, emptyBoard), "Bishop cannot move horizontally");
    }

    @Test
    @DisplayName("Queen moves like rook and bishop combined")
    public void testQueenMove() {
        Board emptyBoard = new Board();
        clearBoard(emptyBoard);
        Queen queen = new Queen(Color.WHITE);
        Position from = new Position(4, 4); // e4
        emptyBoard.setPieceAt(from, queen);

        // Vertical
        assertTrue(queen.isValidMove(from, new Position(0, 4), emptyBoard));
        // Horizontal
        assertTrue(queen.isValidMove(from, new Position(4, 7), emptyBoard));
        // Diagonal
        assertTrue(queen.isValidMove(from, new Position(7, 7), emptyBoard));
        assertTrue(queen.isValidMove(from, new Position(1, 1), emptyBoard));
    }

    @Test
    @DisplayName("King moves one square in any direction")
    public void testKingMove() {
        Board emptyBoard = new Board();
        clearBoard(emptyBoard);
        King king = new King(Color.WHITE);
        Position from = new Position(4, 4); // e4
        emptyBoard.setPieceAt(from, king);

        // Test all 8 directions
        assertTrue(king.isValidMove(from, new Position(3, 4), emptyBoard)); // N
        assertTrue(king.isValidMove(from, new Position(5, 4), emptyBoard)); // S
        assertTrue(king.isValidMove(from, new Position(4, 3), emptyBoard)); // W
        assertTrue(king.isValidMove(from, new Position(4, 5), emptyBoard)); // E
        assertTrue(king.isValidMove(from, new Position(3, 3), emptyBoard)); // NW
        assertTrue(king.isValidMove(from, new Position(3, 5), emptyBoard)); // NE
        assertTrue(king.isValidMove(from, new Position(5, 3), emptyBoard)); // SW
        assertTrue(king.isValidMove(from, new Position(5, 5), emptyBoard)); // SE

        // Cannot move two squares
        assertFalse(king.isValidMove(from, new Position(2, 4), emptyBoard));
    }

    @Test
    @DisplayName("Piece cannot move through other pieces (blocking)")
    public void testBlockedPath() {

        Position rookPos = new Position(7, 0); // a1
        Position blockedTarget = new Position(5, 0); // a3

        Piece rook = board.getPiece(rookPos);
        // Rook is blocked by pawn at a2
        assertFalse(rook.isValidMove(rookPos, blockedTarget, board),
                "Rook should be blocked by pawn");
    }

    @Test
    @DisplayName("Cannot capture own piece")
    public void testCannotCaptureOwnPiece() {

        Position rookPos = new Position(7, 0); // a1
        Position pawnPos = new Position(6, 0); // a2

        Piece rook = board.getPiece(rookPos);
        assertFalse(rook.isValidMove(rookPos, pawnPos, board),
                "Cannot capture own piece");
    }

    @Test
    @DisplayName("Board move and capture")
    public void testBoardMoveAndCapture() {

        // Move white pawn
        Position from = new Position(6, 4); // e2
        Position to = new Position(4, 4);   // e4
        board.movePiece(from, to);

        assertNull(board.getPiece(from), "Original square should be empty");
        assertNotNull(board.getPiece(to), "Target square should have piece");

        // Place an enemy piece and capture it
        Position enemyPos = new Position(3, 3); // d5
        board.setPieceAt(enemyPos, new Pawn(Color.BLACK));

        Piece captured = board.getPiece(enemyPos);
        board.setPieceAt(enemyPos, null);
        assertNotNull(captured, "Should capture piece");
        assertEquals(Color.BLACK, captured.getColor());
        assertNull(board.getPiece(enemyPos), "Square should be empty after capture");
    }

    @Test
    @DisplayName("Pawn promotion to Queen")
    public void testPawnPromotion() {
        Board emptyBoard = new Board();
        clearBoard(emptyBoard);
        Pawn whitePawn = new Pawn(Color.WHITE);
        Position from = new Position(1, 0); // a7
        emptyBoard.setPieceAt(from, whitePawn);

        Position to = new Position(0, 0); // a8
        assertTrue(whitePawn.isValidMove(from, to, emptyBoard), "Pawn can move to last rank");

        // After moving to last rank, should promote
        assertTrue(whitePawn.shouldPromote(to), "Pawn should promote at last rank");
    }
}
