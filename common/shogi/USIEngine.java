package common.shogi;

import common.GameEngine;
import java.io.*;

/**
 * Shogi engine adapter implementing common GameEngine interface
 * Wraps USI protocol for shogi engines like Apery
 */
public abstract class USIEngine implements GameEngine {
    protected common.EngineTransport transport;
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
        shutdown();
        try {
            transport = new common.EngineTransport(enginePath);

            // Send USI command
            sendCommand("usi");
            String line;
            while ((line = transport.readLine()) != null) {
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
            
            while ((line = transport.readLine()) != null) {
                if (line.equals("readyok")) {
                    initialized = true;
                    return true;
                }
            }
        } catch (IOException | java.io.UncheckedIOException e) {
            if (transport != null) transport.close();
            initialized = false;
            System.err.println("Failed to initialize engine: " + e.getMessage());
            return false;
        }
        return false;
    }

    @Override
    public synchronized void shutdown() {
        initialized = false;
        if (transport != null) transport.close();
    }

    @Override
    public boolean isReady() {
        return initialized && transport != null && transport.isAlive();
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
            transport.send(command);
        } catch (IOException e) {
            initialized = false;
            if (transport != null) transport.close();
            throw new java.io.UncheckedIOException(e); // Do not continue a failed exchange
            // System.err.println("Failed to send command: " + e.getMessage());
        }
    }

    /**
     * Read response until a terminating line
     */
    protected String readUntil(String terminator) throws IOException {
        StringBuilder response = new StringBuilder();
        String line;
        while ((line = transport.readLine()) != null) {
            response.append(line).append("\n");
            if (line.startsWith(terminator)) {
                break;
            }
        }
        return response.toString();
    }
}
