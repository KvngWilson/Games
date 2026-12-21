package common;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;

/** Owns one line-oriented engine process. A failed exchange invalidates the process. */
public final class EngineTransport implements AutoCloseable {
    private final Process process;
    private final BufferedWriter writer;
    private final BlockingQueue<String> lines = new ArrayBlockingQueue<>(4096);
    private volatile boolean eof;
    private long deadline;
    private final long timeoutMillis;

    public EngineTransport(String executable) throws IOException {
        timeoutMillis = Long.getLong("games.engine.timeout.ms", 30_000L);
        if (timeoutMillis <= 0 || timeoutMillis > 3_600_000) throw new IllegalArgumentException("Invalid engine timeout");
        process = new ProcessBuilder(executable).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        writer = new BufferedWriter(new OutputStreamWriter(process.getOutputStream(), StandardCharsets.UTF_8));
        Thread reader = new Thread(() -> {
            try (BufferedReader in = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = in.readLine()) != null) {
                    if (!lines.offer(line)) { close(); break; }
                }
            } catch (IOException ignored) { } finally { eof = true; }
        }, "game-engine-output");
        reader.setDaemon(true); reader.start();
        deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMillis);
    }
    public boolean isAlive() { return process.isAlive(); }
    public void send(String command) throws IOException {
        if (command.indexOf('\n') >= 0 || command.indexOf('\r') >= 0) throw new IOException("Multiline engine command");
        if (!isAlive()) throw new EOFException("Engine not running");
        if (command.equals("uci") || command.equals("usi") || command.equals("isready") || command.startsWith("go "))
            deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMillis);
        try { writer.write(command); writer.newLine(); writer.flush(); }
        catch (IOException ex) { close(); throw ex; }
    }
    public String readLine() throws IOException {
        try {
            while (true) {
                long left = deadline - System.nanoTime();
                if (left <= 0) throw new IOException("Engine response deadline exceeded");
                String line = lines.poll(Math.min(left, TimeUnit.MILLISECONDS.toNanos(50)), TimeUnit.NANOSECONDS);
                if (line != null) return line;
                if (eof && lines.isEmpty()) throw new EOFException("Engine exited before response");
            }
        } catch (InterruptedException ex) { Thread.currentThread().interrupt(); close(); throw new InterruptedIOException("Engine interrupted"); }
        catch (IOException ex) { close(); throw ex; }
    }
    @Override public void close() {
        process.descendants().forEach(ProcessHandle::destroyForcibly);
        process.destroyForcibly();
        try { process.waitFor(500, TimeUnit.MILLISECONDS); }
        catch (InterruptedException ex) { Thread.currentThread().interrupt(); }
    }
}
