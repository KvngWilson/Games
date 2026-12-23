
import java.util.concurrent.atomic.AtomicLong;

public final class ClockRegression {

    private static void eq(long expected, long actual) {
        if (expected != actual) {
            throw new AssertionError(expected + " != " + actual);
        }
    }

    private static void check(boolean condition) {
        if (!condition) {
            throw new AssertionError("Clock transition failed");
        }
    }

    public static void main(String[] args) {
        AtomicLong now = new AtomicLong();
        var white = Chess.Color.WHITE;
        var black = Chess.Color.BLACK;
        var f = new Chess.GameTimer(100, 50, now::get);
        f.start(white);
        now.addAndGet(40_000_000);
        check(f.completeMove(white));
        eq(110, f.getRemainingTime(white));
        f.start(white);
        now.addAndGet(20_000_000);
        f.endClock();
        eq(90, f.getRemainingTime(white)); // no increment for a stopped clock
        f.start(white);
        now.addAndGet(90_000_000);
        check(!f.completeMove(white));
        eq(0, f.getRemainingTime(white));
        f.start(white);
        check(!f.completeMove(white));
        eq(100, f.getRemainingTime(black));

        var sente = Shogi.Color.BLACK;
        var gote = Shogi.Color.WHITE;
        var b = new Shogi.GameTimer(100, 200, 30, now::get);
        b.start(sente);
        now.addAndGet(110_000_000);
        eq(20, b.getRemainingTime(sente));
        check(b.completeMove(sente));
        eq(30, b.getRemainingTime(sente));
        b.start(sente);
        now.addAndGet(30_000_000);
        check(!b.completeMove(sente));
        eq(0, b.getRemainingTime(sente));
        b.start(sente);
        check(!b.completeMove(sente));
        eq(230, b.getRemainingTime(gote));
        System.out.println("PASS active Chess/Shogi clocks: expiry, increment and byoyomi");
    }
}
