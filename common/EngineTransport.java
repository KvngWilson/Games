package common;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.InterruptedIOException;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Bounded line-oriented process transport. Each adapter serializes protocol
 * exchanges.
 */
public final class EngineTransport implements AutoCloseable {

    private static final int MAX_LINE = 65_536;
    private final Process process;
    private final BufferedWriter writer;
    private final ExecutorService writes = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "game-engine-input");
        t.setDaemon(true);
        return t;
    });
    private final BlockingQueue<String> lines = new ArrayBlockingQueue<>(4096);
    private final AtomicBoolean closed = new AtomicBoolean();
    private final Thread shutdownHook;
    private volatile boolean eof;
    private volatile long deadline;
    private final long timeoutMillis;

    public EngineTransport(String executable) throws IOException {
        timeoutMillis = Long.getLong("games.engine.timeout.ms", 30_000L);
        if (timeoutMillis <= 0 || timeoutMillis > 3_600_000) {
            throw new IllegalArgumentException("Invalid engine timeout");
        }
        process = new ProcessBuilder(executable).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        writer = new BufferedWriter(new OutputStreamWriter(process.getOutputStream(), StandardCharsets.UTF_8));
        shutdownHook = new Thread(this::close, "game-engine-cleanup");
        Runtime.getRuntime().addShutdownHook(shutdownHook);
        deadline = newDeadline();
        Thread reader = new Thread(() -> {
            try (BufferedReader in = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = readBounded(in)) != null) {
                    if (!lines.offer(line)) {
                        close();
                        break;
                    }
                }
            } catch (IOException ex) {
                close();
            } finally {
                eof = true;
            }
        }, "game-engine-output");
        reader.setDaemon(true);
        reader.start();
    }

    private static String readBounded(Reader in) throws IOException {
        StringBuilder line = new StringBuilder();
        for (int c; (c = in.read()) != -1;) {
            if (c == '\n') {
                return line.toString().stripTrailing();
            }
            if (line.length() >= MAX_LINE) {
                throw new IOException("Engine output line too long");
            }
            line.append((char) c);
        }
        return line.isEmpty() ? null : line.toString().stripTrailing();
    }

    private long newDeadline() {
        return System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMillis);
    }

    public boolean isAlive() {
        return !closed.get() && process.isAlive();
    }

    public synchronized void send(String command) throws IOException {
        if (command == null || command.length() > MAX_LINE || command.indexOf('\n') >= 0 || command.indexOf('\r') >= 0) {
            throw new IOException("Invalid engine command");
        }
        if (!isAlive()) {
            throw new EOFException("Engine not running");
        }
        if (command.equals("uci") || command.equals("usi") || command.equals("isready") || command.startsWith("go ")
                || command.startsWith("position ")) {
            deadline = newDeadline();
        }
        try {
            writeWithin(command, timeoutMillis);
        } catch (IOException ex) {
            close();
            throw ex;
        }
    }

    private void writeWithin(String command, long millis) throws IOException {
        Future<?> future;
        try {
            future = writes.submit(() -> {
                writer.write(command);
                writer.newLine();
                writer.flush();
                return null;
            });
        } catch (RejectedExecutionException ex) {
            throw new IOException("Engine writer closed", ex);
        }
        try {
            future.get(millis, TimeUnit.MILLISECONDS);
        } catch (TimeoutException ex) {
            future.cancel(true);
            throw new IOException("Engine write deadline exceeded", ex);
        } catch (InterruptedException ex) {
            future.cancel(true);
            Thread.currentThread().interrupt();
            throw new InterruptedIOException("Engine write interrupted");
        } catch (ExecutionException ex) {
            throw new IOException("Engine write failed", ex.getCause());
        }
    }

    public String readLine() throws IOException {
        try {
            while (true) {
                if (closed.get()) {
                    throw new EOFException("Engine closed");
                }
                long left = deadline - System.nanoTime();
                if (left <= 0) {
                    throw new IOException("Engine response deadline exceeded");
                }
                String line = lines.poll(Math.min(left, TimeUnit.MILLISECONDS.toNanos(50)), TimeUnit.NANOSECONDS);
                if (line != null) {
                    return line;
                }
                if (eof && lines.isEmpty()) {
                    throw new EOFException("Engine exited before response");
                }
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            close();
            throw new InterruptedIOException("Engine interrupted");
        } catch (IOException ex) {
            close();
            throw ex;
        }
    }

    /**
     * Graceful protocol shutdown with a short hard upper bound.
     */
    public void quit() {
        if (isAlive())
            try {
            writeWithin("quit", 250);
            process.waitFor(250, TimeUnit.MILLISECONDS);
        } catch (IOException ignored) {
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } finally {
            close();
        } else {
            close();
        }
    }

    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        writes.shutdownNow();
        process.descendants().forEach(ProcessHandle::destroyForcibly);
        if (process.isAlive()) {
            process.destroyForcibly();
        }
        try {
            process.waitFor(500, TimeUnit.MILLISECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
        try {
            Runtime.getRuntime().removeShutdownHook(shutdownHook);
        } catch (IllegalStateException ignored) {
        }
    }
}
