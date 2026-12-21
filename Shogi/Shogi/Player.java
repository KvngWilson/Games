package Shogi;

import Shogi.pieces.ShogiPiece;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Player {
    private String name;
    private Color color;
    private Map<String, List<ShogiPiece>> hand; // Pieces in hand (captured pieces)
    
    public Player(String name, Color color) {
        this.name = name;
        this.color = color;
        this.hand = new HashMap<>();
        initializeHand();
    }
    
    private void initializeHand() {
        // Initialize empty hand
    }
    
    public String getName() { return name; }
    public Color getColor() { return color; }
    
    public void addToHand(ShogiPiece piece) {
        String key = piece.getHandNotation();
        hand.computeIfAbsent(key, k -> new ArrayList<>()).add(piece);
    }
    
    public ShogiPiece getFromHand(String pieceCode) {
        List<ShogiPiece> pieces = hand.get(pieceCode.toUpperCase());
        if (pieces == null || pieces.isEmpty()) {
            return null;
        }
        return pieces.get(0); // Return first available piece
    }
    
    public void removeFromHand(String pieceCode) {
        List<ShogiPiece> pieces = hand.get(pieceCode.toUpperCase());
        if (pieces != null && !pieces.isEmpty()) {
            pieces.remove(0);
            if (pieces.isEmpty()) {
                hand.remove(pieceCode.toUpperCase());
            }
        }
    }
    
    public String getHandDisplay() {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, List<ShogiPiece>> entry : hand.entrySet()) {
            sb.append(entry.getKey()).append("x").append(entry.getValue().size()).append(" ");
        }
        return sb.toString().trim();
    }

    public Map<String, Integer> getHandCounts() {
        Map<String, Integer> counts = new HashMap<>();
        for (Map.Entry<String, List<ShogiPiece>> entry : hand.entrySet()) {
            counts.put(entry.getKey(), entry.getValue().size());
        }
        return counts;
    }
    
    public String getCapturedPiecesDisplay() {
        // Simplified - same as hand display for now
        return getHandDisplay();
    }
}
