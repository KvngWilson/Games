package Shogi;

import Shogi.pieces.ShogiPiece;
import java.io.Serializable;

/**
 * Represents a single move in Shogi with complete notation support.
 * Supports both regular moves and piece drops.
 */
public class Move implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private final Position from;
    private final Position to;
    private final ShogiPiece movedPiece;
    private final ShogiPiece capturedPiece;
    private final boolean wasPromoted;
    private final boolean isDrop;
    
    // For regular moves
    public Move(Position from, Position to, ShogiPiece movedPiece, ShogiPiece capturedPiece) {
        this.from = from;
        this.to = to;
        this.movedPiece = movedPiece.copy();
        this.capturedPiece = capturedPiece==null?null:capturedPiece.copy();
        this.wasPromoted = false;
        this.isDrop = false;
    }
    
    // For promoted moves
    public Move(Position from, Position to, ShogiPiece movedPiece, ShogiPiece capturedPiece, boolean wasPromoted) {
        this.from = from;
        this.to = to;
        this.movedPiece = movedPiece.copy();
        this.capturedPiece = capturedPiece==null?null:capturedPiece.copy();
        this.wasPromoted = wasPromoted;
        this.isDrop = false;
    }
    
    // For piece drops
    public Move(Position to, ShogiPiece droppedPiece) {
        this.from = null;
        this.to = to;
        this.movedPiece = droppedPiece.copy();
        this.capturedPiece = null;
        this.wasPromoted = false;
        this.isDrop = true;
    }
    
    public Position getFrom() {
        return from;
    }
    
    public Position getTo() {
        return to;
    }
    
    public ShogiPiece getMovedPiece() {
        return movedPiece.copy();
    }
    
    public ShogiPiece getCapturedPiece() {
        return capturedPiece==null?null:capturedPiece.copy();
    }
    
    public boolean wasPromoted() {
        return wasPromoted;
    }
    
    public boolean isDrop() {
        return isDrop;
    }
    
    public boolean isCapture() {
        return capturedPiece != null;
    }
    
    /**
     * Generate Japanese notation (SFEN/CSA style)
     * Examples: "7六歩", "8五銀", "P*5e" (drop)
     */
    public String getNotation() {
        if (isDrop) {
            String pieceChar = getPieceCharacter(movedPiece);
            return pieceChar + "*" + to.toAlgebraic();
        }
        
        StringBuilder notation = new StringBuilder();
        
        // Add piece character
        notation.append(getPieceCharacter(movedPiece));
        
        // Add destination
        notation.append(to.toAlgebraic());
        
        // Add promotion marker if promoted
        // The promoted piece character already includes the promotion marker.
        
        // Add capture marker if piece was captured
        if (isCapture()) {
            notation.append("x");
        }
        
        return notation.toString();
    }
    
    /**
     * Get single character representation of piece
     */
    private String getPieceCharacter(ShogiPiece piece) {
        if (piece == null) return "?";
        
        String className = piece.getClass().getSimpleName();
        
        switch (className) {
            case "King": return "K";
            case "Rook": return piece.isPromoted() ? "+R" : "R";
            case "Bishop": return piece.isPromoted() ? "+B" : "B";
            case "GoldGeneral": return "G";
            case "SilverGeneral": return piece.isPromoted() ? "+S" : "S";
            case "Knight": return piece.isPromoted() ? "+N" : "N";
            case "Lance": return piece.isPromoted() ? "+L" : "L";
            case "Pawn": return piece.isPromoted() ? "+P" : "P";
            default: return "?";
        }
    }
    
    @Override
    public String toString() {
        if (isDrop) {
            return String.format("%s*%s (drop)", getPieceCharacter(movedPiece), to.toAlgebraic());
        }
        
        return String.format("%s: %s→%s%s%s", 
            getPieceCharacter(movedPiece),
            from.toAlgebraic(), 
            to.toAlgebraic(),
            wasPromoted ? "+" : "",
            isCapture() ? "x" : "");
    }
    
    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof Move)) return false;
        Move other = (Move) obj;
        
        if (isDrop != other.isDrop) return false;
        
        if (isDrop) {
            return to.equals(other.to) && 
                   movedPiece.getClass().equals(other.movedPiece.getClass());
        }
        
        return from.equals(other.from) && 
               to.equals(other.to) &&
               wasPromoted == other.wasPromoted;
    }
    
    @Override
    public int hashCode() {
        int result = to.hashCode();
        if (!isDrop) {
            result = 31 * result + from.hashCode();
        }
        result = 31 * result + (wasPromoted ? 1 : 0);
        result = 31 * result + (isDrop ? 1 : 0);
        return result;
    }
}
