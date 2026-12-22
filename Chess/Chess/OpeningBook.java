package Chess;

import java.io.*;
import java.util.*;

/**
 * Chess opening book loader and query interface
 * Uses the Lichess chess-openings database (TSV format)
 */
public class OpeningBook {
    private final Map<String, Opening> openingsByName; // Name -> opening
    private final String databasePath;
    
    private static final String[] DATABASE_FILES = {"a.tsv", "b.tsv", "c.tsv", "d.tsv", "e.tsv"};
    
    /**
     * Create opening book with path to database
     */
    public OpeningBook(String databasePath) {
        this.databasePath = databasePath;
        this.openingsByName = new HashMap<>();
    }
    
    /**
     * Load opening book from database files
     */
    public boolean loadOpeningBook() {
        openingsByName.clear();
        try {
            int totalOpenings = 0;
            
            for (String filename : DATABASE_FILES) {
                File file = new File(databasePath, filename);
                if (!file.exists()) {
                    System.err.println("Opening database file not found: " + file.getPath());
                    continue;
                }
                
                try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                    String line;
                    boolean isHeader = true;
                    
                    while ((line = reader.readLine()) != null) {
                        // Skip header
                        if (isHeader) {
                            isHeader = false;
                            continue;
                        }
                        
                        // Parse TSV: ECO \t Name \t PGN
                        String[] parts = line.split("\t", 3);
                        if (parts.length >= 3) {
                            String eco = parts[0].trim();
                            String name = parts[1].trim();
                            String pgn = parts[2].trim();
                            
                            Opening opening = new Opening(eco, name, pgn);
                            
                            // Index by name
                            openingsByName.put(name.toLowerCase(Locale.ROOT), opening);
                            
                            totalOpenings++;
                        }
                    }
                }
            }
            
            System.out.println("Opening book loaded: " + totalOpenings + " openings");
            return !openingsByName.isEmpty();
            
        } catch (IOException e) {
            openingsByName.clear();
            System.err.println("Error loading opening book: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * Get closest matching opening based on move prefix
     */
    public Opening findClosestOpening(String partialMoveSequence) {
        
        Opening closest = null;
        int maxMatchLength = 0;
        
        for (Opening opening : openingsByName.values()) {
            if (opening.pgn.startsWith(partialMoveSequence)) {
                if (opening.pgn.length() > maxMatchLength) {
                    maxMatchLength = opening.pgn.length();
                    closest = opening;
                }
            }
        }
        
        return closest;
    }
    
    /**
     * Represents a single opening
     */
    public static class Opening {
        public final String ecoCode; // E.g., "C96"
        public final String name; // E.g., "Ruy Lopez, Closed Defense, 9. h3"
        public final String pgn; // E.g., "1. e4 e5 2. Nf3 Nc6 3. Bb5 a6 4. Ba4 Nf6 5. O-O Be7 6. Re1 b5 7. Bb3 d6 8. c3 O-O 9. h3"
        
        public Opening(String ecoCode, String name, String pgn) {
            this.ecoCode = ecoCode;
            this.name = name;
            this.pgn = pgn;
        }
        
        @Override
        public String toString() {
            return String.format("[%s] %s\n%s", ecoCode, name, pgn);
        }
    }
}
