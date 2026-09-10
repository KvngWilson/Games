package Chess;

import java.io.*;
import java.util.*;

/**
 * Chess opening book loader and query interface
 * Uses the Lichess chess-openings database (TSV format)
 */
public class OpeningBook {
    private Map<String, List<Opening>> openingsByECO; // ECO code -> list of openings
    private Map<String, Opening> openingsByName; // Name -> opening
    private String databasePath;
    private boolean isLoaded;
    
    private static final String[] DATABASE_FILES = {"a.tsv", "b.tsv", "c.tsv", "d.tsv", "e.tsv"};
    
    /**
     * Create opening book with path to database
     */
    public OpeningBook(String databasePath) {
        this.databasePath = databasePath;
        this.openingsByECO = new HashMap<>();
        this.openingsByName = new HashMap<>();
        this.isLoaded = false;
    }
    
    /**
     * Load opening book from database files
     */
    public boolean loadOpeningBook() {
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
                            
                            // Index by ECO
                            openingsByECO.computeIfAbsent(eco, k -> new ArrayList<>()).add(opening);
                            
                            // Index by name
                            openingsByName.put(name.toLowerCase(), opening);
                            
                            totalOpenings++;
                        }
                    }
                }
            }
            
            isLoaded = true;
            System.out.println("Opening book loaded: " + totalOpenings + " openings");
            return true;
            
        } catch (IOException e) {
            System.err.println("Error loading opening book: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * Find opening by ECO code
     */
    public List<Opening> getOpeningsByECO(String ecoCode) {
        if (!isLoaded) {
            return Collections.emptyList();
        }
        
        List<Opening> openings = openingsByECO.get(ecoCode);
        return openings != null ? new ArrayList<>(openings) : Collections.emptyList();
    }
    
    /**
     * Find opening by name
     */
    public Opening getOpeningByName(String name) {
        if (!isLoaded) {
            return null;
        }
        
        return openingsByName.get(name.toLowerCase());
    }
    
    /**
     * Get all ECO codes
     */
    public Set<String> getAllECOCodes() {
        if (!isLoaded) {
            return Collections.emptySet();
        }
        
        return new HashSet<>(openingsByECO.keySet());
    }
    
    /**
     * Search openings by keyword in name
     */
    public List<Opening> searchByKeyword(String keyword) {
        if (!isLoaded) {
            return Collections.emptyList();
        }
        
        List<Opening> results = new ArrayList<>();
        String lowerKeyword = keyword.toLowerCase();
        
        for (Opening opening : openingsByName.values()) {
            if (opening.name.toLowerCase().contains(lowerKeyword)) {
                results.add(opening);
            }
        }
        
        return results;
    }
    
    /**
     * Get opening for a specific move sequence (PGN)
     */
    public Opening findOpeningByMoves(String moveSequence) {
        if (!isLoaded) {
            return null;
        }
        
        // Try to find exact match
        for (Opening opening : openingsByName.values()) {
            if (opening.pgn.startsWith(moveSequence)) {
                return opening;
            }
        }
        
        return null;
    }
    
    /**
     * Get closest matching opening based on move prefix
     */
    public Opening findClosestOpening(String partialMoveSequence) {
        if (!isLoaded) {
            return null;
        }
        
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
     * Get all openings by category (e.g., all "Ruy Lopez" variations)
     */
    public List<Opening> getOpeningsByCategory(String category) {
        if (!isLoaded) {
            return Collections.emptyList();
        }
        
        List<Opening> results = new ArrayList<>();
        String lowerCategory = category.toLowerCase();
        
        for (Opening opening : openingsByName.values()) {
            if (opening.name.toLowerCase().contains(lowerCategory)) {
                results.add(opening);
            }
        }
        
        Collections.sort(results, (a, b) -> a.name.compareTo(b.name));
        return results;
    }
    
    /**
     * Get statistics about loaded openings
     */
    public String getStatistics() {
        if (!isLoaded) {
            return "Opening book not loaded";
        }
        
        StringBuilder sb = new StringBuilder();
        sb.append("Opening Book Statistics:\n");
        sb.append("Total ECO codes: ").append(openingsByECO.size()).append("\n");
        sb.append("Total openings: ").append(openingsByName.size()).append("\n");
        
        int maxOpeningsPerECO = 0;
        for (List<Opening> openings : openingsByECO.values()) {
            if (openings.size() > maxOpeningsPerECO) {
                maxOpeningsPerECO = openings.size();
            }
        }
        sb.append("Max variations per ECO: ").append(maxOpeningsPerECO);
        
        return sb.toString();
    }
    
    /**
     * Check if book is loaded
     */
    public boolean isLoaded() {
        return isLoaded;
    }
    
    /**
     * Represents a single opening
     */
    public static class Opening {
        public String ecoCode; // E.g., "C96"
        public String name; // E.g., "Ruy Lopez, Closed Defense, 9. h3"
        public String pgn; // E.g., "1. e4 e5 2. Nf3 Nc6 3. Bb5 a6 4. Ba4 Nf6 5. O-O Be7 6. Re1 b5 7. Bb3 d6 8. c3 O-O 9. h3"
        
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
