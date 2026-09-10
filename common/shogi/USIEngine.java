package common.shogi;

import common.GameEngine;
import java.io.*;

/**
 * Shogi engine adapter implementing common GameEngine interface
 * Wraps USI protocol for shogi engines like Apery
 */
public abstract class USIEngine implements GameEngine {
    protected Process engineProcess;
    protected BufferedReader reader;
    protected BufferedWriter writer;
    protected String enginePath;
    protected String engineName;
    protected int searchDepth;
    protected int hashSizeMb;
    protected int threads;
    protected boolean initialized;

    public USIEngine(String enginePath) {
        this.enginePath = enginePath;
        this.searchDepth = 12;
        this.hashSizeMb = 256;
        this.threads = Runtime.getRuntime().availableProcessors();
        this.initialized = false;
    }

    @Override
    public boolean initialize() {
        try {
            engineProcess = new ProcessBuilder(enginePath).start();
            reader = new BufferedReader(new InputStreamReader(engineProcess.getInputStream()));
            writer = new BufferedWriter(new OutputStreamWriter(engineProcess.getOutputStream()));

            // Send USI command
            sendCommand("usi");
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.contains("id name")) {
                    engineName = line.substring(8).trim();
                }
                if (line.equals("usiok")) {
                    break;
                }
            }

            // Set options
            sendCommand("setoption name USI_Hash value " + hashSizeMb);
            sendCommand("setoption name USI_Threads value " + threads);
            sendCommand("isready");
            
            while ((line = reader.readLine()) != null) {
                if (line.equals("readyok")) {
                    initialized = true;
                    return true;
                }
            }
        } catch (IOException e) {
            System.err.println("Failed to initialize engine: " + e.getMessage());
            return false;
        }
        return false;
    }

    @Override
    public void shutdown() {
        if (engineProcess != null) {
            try {
                sendCommand("quit");
                engineProcess.waitFor();
            } catch (Exception e) {
                engineProcess.destroy();
            }
        }
        initialized = false;
    }

    @Override
    public boolean isReady() {
        return initialized && engineProcess != null && engineProcess.isAlive();
    }

    @Override
    public String getEngineName() {
        return engineName != null ? engineName : "Unknown Engine";
    }

    @Override
    public void setSearchDepth(int depth) {
        this.searchDepth = depth;
    }

    @Override
    public void setHashSize(int sizeMb) {
        this.hashSizeMb = sizeMb;
        if (initialized) {
            sendCommand("setoption name USI_Hash value " + sizeMb);
        }
    }

    @Override
    public void setThreads(int threads) {
        this.threads = threads;
        if (initialized) {
            sendCommand("setoption name USI_Threads value " + threads);
        }
    }

    /**
     * Send command to engine
     */
    protected void sendCommand(String command) {
        try {
            writer.write(command + "\n");
            writer.flush();
        } catch (IOException e) {
            System.err.println("Failed to send command: " + e.getMessage());
        }
    }

    /**
     * Read response until a terminating line
     */
    protected String readUntil(String terminator) throws IOException {
        StringBuilder response = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            response.append(line).append("\n");
            if (line.startsWith(terminator)) {
                break;
            }
        }
        return response.toString();
    }
}
