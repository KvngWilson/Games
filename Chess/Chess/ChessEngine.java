package Chess;

import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * Interface to Stockfish chess engine for move evaluation and analysis
 */
public class ChessEngine {
    private Process engineProcess;
    private BufferedWriter engineInput;
    private BufferedReader engineOutput;
    private int skillLevel; // 0-20 (default 20 = maximum strength)
    private int searchDepth; // How deep to analyze (default 20)
    private long timePerMove; // Milliseconds per move (default 5000)
    private boolean isReady;
    
    private static final String STOCKFISH_PATH = "stockfish"; // Assumes stockfish in PATH
    
    /**
     * Initialize the chess engine
     */
    public ChessEngine() throws IOException {
        this.skillLevel = 20;
        this.searchDepth = 20;
        this.timePerMove = 5000; // 5 seconds default
        this.isReady = false;
        initializeEngine();
    }
    
    /**
     * Initialize Stockfish process
     */
    private void initializeEngine() throws IOException {
        try {
            // Start Stockfish process
            ProcessBuilder pb = new ProcessBuilder(System.getProperty("games.stockfish.path", STOCKFISH_PATH));
            pb.redirectError(ProcessBuilder.Redirect.DISCARD);
            engineProcess = pb.start();
            
            engineInput = new BufferedWriter(
                new OutputStreamWriter(engineProcess.getOutputStream()));
            engineOutput = new BufferedReader(
                new InputStreamReader(engineProcess.getInputStream()));
            
            // Send UCI command to initialize
            sendCommand("uci");
            waitForResponse("uciok");
            
            // Configure engine
            setOption("Skill Level", skillLevel);
            setOption("Threads", Runtime.getRuntime().availableProcessors());
            setOption("Hash", 256); // 256 MB hash table
            
            sendCommand("isready");
            waitForResponse("readyok");
            
            isReady = true;
        } catch (IOException e) {
            if (engineProcess != null) engineProcess.destroyForcibly();
            System.err.println("Failed to start Stockfish engine: " + e.getMessage());
            throw e;
        }
    }
    
    /**
     * Set engine option
     */
    private void setOption(String name, int value) throws IOException {
        sendCommand("setoption name " + name + " value " + value);
    }
    
    /**
     * Set engine option (string value)
     */
    private void setOption(String name, String value) throws IOException {
        sendCommand("setoption name " + name + " value " + value);
    }
    
    /**
     * Send command to engine
     */
    private void sendCommand(String command) throws IOException {
        if (engineInput == null || engineProcess == null || !engineProcess.isAlive()) {
            throw new IOException("Engine process not running");
        }
        engineInput.write(command);
        engineInput.newLine();
        engineInput.flush();
    }
    
    /**
     * Wait for engine response
     */
    private void waitForResponse(String expectedLine) throws IOException {
        String line;
        while ((line = engineOutput.readLine()) != null) {
            if (line.equals(expectedLine)) {
                return;
            }
        }
        throw new EOFException("Engine exited before " + expectedLine);
    }
    
    /**
     * Get best move for a position
     */
    public String getBestMove(String fen) throws IOException {
        if (!isReady) {
            throw new IOException("Engine not initialized");
        }
        
        // Set position
        sendCommand("position fen " + fen);
        
        // Search for best move
        sendCommand("go depth " + searchDepth);
        
        // Parse response
        String bestMove = null;
        String line;
        while ((line = engineOutput.readLine()) != null) {
            if (line.startsWith("bestmove")) {
                String[] parts = line.split(" ");
                if (parts.length >= 2) {
                    bestMove = parts[1];
                }
                break;
            }
        }
        
        return bestMove;
    }
    
    /**
     * Get best move with time control
     */
    public String getBestMoveWithTime(String fen) throws IOException {
        if (!isReady) {
            throw new IOException("Engine not initialized");
        }
        
        // Set position
        sendCommand("position fen " + fen);
        
        // Search with time limit
        sendCommand("go movetime " + timePerMove);
        
        // Parse response
        String bestMove = null;
        String line;
        while ((line = engineOutput.readLine()) != null) {
            if (line.startsWith("bestmove")) {
                String[] parts = line.split(" ");
                if (parts.length >= 2) {
                    bestMove = parts[1];
                }
                break;
            }
        }
        
        return bestMove;
    }
    
    /**
     * Evaluate position (get centipawn score)
     */
    public int evaluatePosition(String fen) throws IOException {
        if (!isReady) {
            throw new IOException("Engine not initialized");
        }
        
        // Set position
        sendCommand("position fen " + fen);
        
        // Search for evaluation
        sendCommand("go depth " + searchDepth);
        
        // Parse response for score
        int score = 0;
        String line;
        while ((line = engineOutput.readLine()) != null) {
            if (line.contains("score cp")) {
                // Parse: info depth 20 seldepth 25 multipv 1 score cp 45 nodes 1000000 nps 50000000 time 20 pv e2e4
                String[] parts = line.split(" ");
                for (int i = 0; i < parts.length - 1; i++) {
                    if (parts[i].equals("cp")) {
                        score = Integer.parseInt(parts[i + 1]);
                        break;
                    }
                }
            } else if (line.startsWith("bestmove")) {
                break;
            }
        }
        
        return score;
    }
    
    /**
     * Analyze position with depth and return detailed stats
     */
    public AnalysisResult analyzePosition(String fen, int depth) throws IOException {
        if (!isReady) {
            throw new IOException("Engine not initialized");
        }
        
        // Set position
        sendCommand("position fen " + fen);
        
        // Search with specific depth
        AnalysisResult result = new AnalysisResult();
        sendCommand("go depth " + depth);
        
        String line;
        while ((line = engineOutput.readLine()) != null) {
            // Parse info lines
            if (line.startsWith("info")) {
                parseInfoLine(line, result);
            } else if (line.startsWith("bestmove")) {
                String[] parts = line.split(" ");
                if (parts.length >= 2) {
                    result.bestMove = parts[1];
                }
                break;
            }
        }
        
        return result;
    }
    
    /**
     * Parse info line from engine
     */
    private void parseInfoLine(String line, AnalysisResult result) {
        String[] parts = line.split(" ");
        for (int i = 0; i < parts.length - 1; i++) {
            switch (parts[i]) {
                case "depth":
                    result.depth = Integer.parseInt(parts[i + 1]);
                    break;
                case "seldepth":
                    result.selectiveDepth = Integer.parseInt(parts[i + 1]);
                    break;
                case "nodes":
                    result.nodes = Long.parseLong(parts[i + 1]);
                    break;
                case "nps":
                    result.nodesPerSecond = Long.parseLong(parts[i + 1]);
                    break;
                case "time":
                    result.timeMs = Long.parseLong(parts[i + 1]);
                    break;
                case "cp":
                    result.scoreCP = Integer.parseInt(parts[i + 1]);
                    break;
                case "mate":
                    result.mateIn = Integer.parseInt(parts[i + 1]);
                    break;
                case "pv":
                    // Principal variation (best line)
                    if (i + 1 < parts.length) {
                        StringBuilder pv = new StringBuilder();
                        for (int j = i + 1; j < parts.length; j++) {
                            if (pv.length() > 0) pv.append(" ");
                            pv.append(parts[j]);
                        }
                        result.principalVariation = pv.toString();
                    }
                    i = parts.length; // Exit loop
                    break;
            }
        }
    }
    
    /**
     * Set skill level (0-20)
     */
    public void setSkillLevel(int level) throws IOException {
        if (level < 0 || level > 20) {
            throw new IllegalArgumentException("Skill level must be 0-20");
        }
        this.skillLevel = level;
        setOption("Skill Level", level);
    }
    
    /**
     * Set search depth
     */
    public void setSearchDepth(int depth) {
        this.searchDepth = depth;
    }
    
    /**
     * Set time per move (milliseconds)
     */
    public void setTimePerMove(long timeMs) {
        this.timePerMove = timeMs;
    }
    
    /**
     * Get engine name and version
     */
    public String getEngineInfo() {
        return "Stockfish Chess Engine (Skill Level: " + skillLevel + ")";
    }
    
    /**
     * Shutdown the engine
     */
    public void shutdown() {
        try {
            if (engineInput != null) {
                sendCommand("quit");
            }
            if (engineProcess != null) {
                engineProcess.destroy();
            }
            isReady = false;
        } catch (IOException e) {
            System.err.println("Error shutting down engine: " + e.getMessage());
        }
    }
    
    /**
     * Check if engine is ready
     */
    public boolean isEngineReady() {
        return isReady;
    }
    
    /**
     * Result of position analysis
     */
    public static class AnalysisResult {
        public int depth;
        public int selectiveDepth;
        public long nodes;
        public long nodesPerSecond;
        public long timeMs;
        public int scoreCP; // Centipawns
        public int mateIn; // Number of moves to mate (0 if not mate)
        public String principalVariation; // Best line found
        public String bestMove;
        
        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append("Depth: ").append(depth).append("\n");
            if (mateIn > 0) {
                sb.append("Mate in ").append(mateIn).append("\n");
            } else {
                sb.append("Score: ").append(scoreCP / 100.0).append(" pawns\n");
            }
            sb.append("Best Move: ").append(bestMove).append("\n");
            sb.append("Time: ").append(timeMs).append("ms\n");
            sb.append("Nodes: ").append(nodes).append(" (").append(nodesPerSecond).append(" nps)\n");
            if (principalVariation != null && !principalVariation.isEmpty()) {
                sb.append("Line: ").append(principalVariation);
            }
            return sb.toString();
        }
    }
}
