package Shogi;

import java.io.*;

/**
 * Interface to Shogi engine using USI protocol (Universal Shogi Interface).
 * Similar to UCI for chess, USI is the standard protocol for Shogi engines.
 * Supports engines like: YaneuraOu, Gikou, Elmo, etc.
 */
public class ShogiEngine {
    private Process engineProcess;
    private BufferedReader engineOutput;
    private BufferedWriter engineInput;
    private boolean isInitialized;
    private int searchDepth;
    private long timePerMove;
    private long byoyomiTime;
    private String enginePath;
    private String engineName;
    private int threads;
    private int hashSizeMb;
    
    /**
     * Create engine with default path (looks for "shogi-engine" in PATH)
     */
    public ShogiEngine() throws IOException {
        this(detectEnginePath());
    }
    
    /**
     * Create engine with specific path
     */
    public ShogiEngine(String enginePath) throws IOException {
        this.enginePath = enginePath;
        this.searchDepth = 10; // Default search depth
        this.timePerMove = 3000; // 3 seconds per move
        this.byoyomiTime = 1000; // 1 second byoyomi default
        this.threads = Math.max(1, Runtime.getRuntime().availableProcessors());
        this.hashSizeMb = 256;
        this.isInitialized = false;
        initializeEngine();
    }
    
    private void initializeEngine() throws IOException {
        try {
            // Start engine process
            ProcessBuilder pb = new ProcessBuilder(enginePath);
            pb.redirectErrorStream(true);
            engineProcess = pb.start();
            
            engineOutput = new BufferedReader(new InputStreamReader(engineProcess.getInputStream()));
            engineInput = new BufferedWriter(new OutputStreamWriter(engineProcess.getOutputStream()));
            
            // Send USI handshake
            sendRawCommand("usi");
            
            // Wait for usiok response
            String line;
            while ((line = readLine()) != null) {
                if (line.startsWith("id name")) {
                    engineName = line.substring("id name".length()).trim();
                }
                if (line.equals("usiok")) {
                    break;
                }
            }

            // Configure common USI options (Apery and most engines)
            setOptionSafe("USI_Hash", hashSizeMb);
            setOptionSafe("USI_Threads", threads);
            setOptionSafe("USI_Ponder", "false");
            
            // Set ready
            sendRawCommand("isready");
            
            // Wait for readyok
            while ((line = readLine()) != null) {
                if (line.equals("readyok")) {
                    isInitialized = true;
                    break;
                }
            }
            
            if (!isInitialized) {
                throw new IOException("Engine failed to initialize");
            }
            
        } catch (IOException e) {
            System.err.println("Engine not found. Computer play disabled.");
            System.err.println("To enable: Build Apery in ./apery or install another USI engine");
            throw e;
        }
    }

    private static String detectEnginePath() {
        String[] candidates = new String[] {
            "apery/bin/apery",
            "apery/bin/apery.exe",
            "apery/src/apery",
            "apery/src/apery.exe",
            "../apery/bin/apery",
            "../apery/bin/apery.exe",
            "../apery/src/apery",
            "../apery/src/apery.exe",
            "shogi-engine"
        };

        for (String path : candidates) {
            if (new File(path).exists()) {
                return path;
            }
        }

        return "shogi-engine";
    }
    
    /**
     * Get best move for given SFEN position
     */
    public String getBestMove(String sfen) throws IOException {
        return getBestMoveWithTime(sfen, timePerMove, byoyomiTime);
    }
    
    /**
     * Get best move with specific time limit
     */
    public String getBestMoveWithTime(String sfen, long timeMs) throws IOException {
        return getBestMoveWithTime(sfen, timeMs, byoyomiTime);
    }

    /**
     * Get best move with default time control
     */
    public String getBestMoveWithTime(String sfen) throws IOException {
        return getBestMoveWithTime(sfen, timePerMove, byoyomiTime);
    }

    /**
     * Get best move with time limit and byoyomi
     */
    public String getBestMoveWithTime(String sfen, long timeMs, long byoyomiMs) throws IOException {
        if (!isInitialized) {
            throw new IOException("Engine not initialized");
        }
        
        // Set position
        sendPosition(sfen);
        
        // Start search
        sendCommand("go btime " + timeMs + " wtime " + timeMs + " byoyomi " + byoyomiMs);
        
        // Wait for bestmove response
        String line;
        while ((line = readLine()) != null) {
            if (line.startsWith("bestmove")) {
                String[] parts = line.split(" ");
                if (parts.length >= 2) {
                    return parts[1];
                }
            }
        }
        
        return null;
    }
    
    /**
     * Get best move with depth limit
     */
    public String getBestMoveWithDepth(String sfen, int depth) throws IOException {
        if (!isInitialized) {
            throw new IOException("Engine not initialized");
        }

        sendPosition(sfen);
        sendCommand("go depth " + depth);
        
        String line;
        while ((line = readLine()) != null) {
            if (line.startsWith("bestmove")) {
                String[] parts = line.split(" ");
                if (parts.length >= 2) {
                    return parts[1];
                }
            }
        }
        
        return null;
    }
    
    /**
     * Evaluate position (returns score in centipawns, from engine's perspective)
     */
    public int evaluatePosition(String sfen) throws IOException {
        if (!isInitialized) {
            return 0;
        }

        sendPosition(sfen);
        sendCommand("go depth " + searchDepth);
        
        int score = 0;
        String line;
        Integer mateIn = null;
        
        while ((line = readLine()) != null) {
            if (line.startsWith("info") && line.contains("score cp")) {
                // Parse score from info line
                String[] parts = line.split(" ");
                for (int i = 0; i < parts.length - 1; i++) {
                    if (parts[i].equals("cp")) {
                        try {
                            score = Integer.parseInt(parts[i + 1]);
                        } catch (NumberFormatException e) {
                            // Ignore parse errors
                        }
                    }
                }
            } else if (line.startsWith("info") && line.contains("score mate")) {
                String[] parts = line.split(" ");
                for (int i = 0; i < parts.length - 1; i++) {
                    if (parts[i].equals("mate")) {
                        try {
                            mateIn = Integer.parseInt(parts[i + 1]);
                        } catch (NumberFormatException e) {
                            // Ignore parse errors
                        }
                    }
                }
            } else if (line.startsWith("bestmove")) {
                break;
            }
        }

        if (mateIn != null) {
            return mateIn > 0 ? 100000 : -100000;
        }

        return score;
    }

    /**
     * Analyze position with depth and return detailed stats
     */
    public AnalysisResult analyzePosition(String sfen, int depth) throws IOException {
        if (!isInitialized) {
            throw new IOException("Engine not initialized");
        }

        sendPosition(sfen);
        AnalysisResult result = new AnalysisResult();
        sendCommand("go depth " + depth);

        String line;
        while ((line = readLine()) != null) {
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
     * Set search depth
     */
    public void setSearchDepth(int depth) {
        this.searchDepth = depth;
    }
    
    /**
     * Set time per move
     */
    public void setTimePerMove(long timeMs) {
        this.timePerMove = timeMs;
    }

    /**
     * Set byoyomi time per move
     */
    public void setByoyomiTime(long byoyomiMs) {
        this.byoyomiTime = byoyomiMs;
    }

    /**
     * Set engine threads
     */
    public void setThreads(int threads) throws IOException {
        this.threads = Math.max(1, threads);
        if (isInitialized) {
            setOption("USI_Threads", this.threads);
        }
    }

    /**
     * Set engine hash size (MB)
     */
    public void setHashSizeMb(int hashSizeMb) throws IOException {
        this.hashSizeMb = Math.max(32, hashSizeMb);
        if (isInitialized) {
            setOption("USI_Hash", this.hashSizeMb);
        }
    }
    
    /**
     * Shutdown engine
     */
    public void shutdown() {
        try {
            if (engineInput != null) {
                sendRawCommand("quit");
                engineInput.close();
            }
            if (engineOutput != null) {
                engineOutput.close();
            }
            if (engineProcess != null) {
                engineProcess.destroy();
            }
        } catch (IOException e) {
            // Ignore errors during shutdown
        }
    }
    
    private void sendCommand(String command) throws IOException {
        if (!isInitialized) {
            throw new IOException("Engine not initialized");
        }
        sendRawCommand(command);
    }

    private void sendRawCommand(String command) throws IOException {
        engineInput.write(command);
        engineInput.newLine();
        engineInput.flush();
    }
    
    private String readLine() throws IOException {
        return engineOutput.readLine();
    }
    
    public boolean isInitialized() {
        return isInitialized;
    }
    
    /**
     * Get engine information
     */
    public String getEngineInfo() {
        String name = (engineName == null || engineName.isEmpty()) ? "Shogi Engine" : engineName;
        return String.format("%s (Path: %s, Depth: %d, Time: %dms, Byoyomi: %dms)", 
            name, enginePath, searchDepth, timePerMove, byoyomiTime);
    }

    private void setOption(String name, int value) throws IOException {
        sendRawCommand("setoption name " + name + " value " + value);
    }

    private void setOption(String name, String value) throws IOException {
        sendRawCommand("setoption name " + name + " value " + value);
    }

    private void setOptionSafe(String name, int value) {
        try {
            setOption(name, value);
        } catch (IOException e) {
            // Ignore unsupported options
        }
    }

    private void setOptionSafe(String name, String value) {
        try {
            setOption(name, value);
        } catch (IOException e) {
            // Ignore unsupported options
        }
    }

    private String normalizeSfen(String sfen) {
        if (sfen == null || sfen.trim().isEmpty()) {
            return "startpos";
        }
        if ("startpos".equals(sfen.trim())) {
            return "startpos";
        }
        if (sfen.contains(" ")) {
            return sfen;
        }
        return sfen + " b - 1";
    }

    private void sendPosition(String sfen) throws IOException {
        String normalized = normalizeSfen(sfen);
        if ("startpos".equals(normalized)) {
            sendCommand("position startpos");
        } else {
            sendCommand("position sfen " + normalized);
        }
    }

    private void parseInfoLine(String line, AnalysisResult result) {
        String[] parts = line.split(" ");
        for (int i = 0; i < parts.length - 1; i++) {
            switch (parts[i]) {
                case "depth":
                    result.depth = parseIntSafe(parts[i + 1]);
                    break;
                case "seldepth":
                    result.selectiveDepth = parseIntSafe(parts[i + 1]);
                    break;
                case "nodes":
                    result.nodes = parseLongSafe(parts[i + 1]);
                    break;
                case "nps":
                    result.nodesPerSecond = parseLongSafe(parts[i + 1]);
                    break;
                case "time":
                    result.timeMs = parseLongSafe(parts[i + 1]);
                    break;
                case "cp":
                    result.scoreCP = parseIntSafe(parts[i + 1]);
                    break;
                case "mate":
                    result.mateIn = parseIntSafe(parts[i + 1]);
                    break;
                case "pv":
                    if (i + 1 < parts.length) {
                        StringBuilder pv = new StringBuilder();
                        for (int j = i + 1; j < parts.length; j++) {
                            pv.append(parts[j]).append(" ");
                        }
                        result.principalVariation = pv.toString().trim();
                    }
                    return;
                default:
                    break;
            }
        }
    }

    private int parseIntSafe(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private long parseLongSafe(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    /**
     * Analysis result from USI engine
     */
    public static class AnalysisResult {
        public int depth;
        public int selectiveDepth;
        public long nodes;
        public long nodesPerSecond;
        public long timeMs;
        public int scoreCP;
        public int mateIn; // positive means side to move mates
        public String principalVariation;
        public String bestMove;
    }
}
