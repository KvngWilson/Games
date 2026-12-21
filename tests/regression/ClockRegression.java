import common.*;
import java.util.concurrent.atomic.AtomicLong;
public final class ClockRegression {
    private static void eq(long expected,long actual) { if(expected!=actual) throw new AssertionError(expected+" != "+actual); }
    public static void main(String[] args) {
        AtomicLong now=new AtomicLong();
        FischerTimer f=new FischerTimer(2,100,50,now::get);
        f.start(0); now.addAndGet(40_000_000); f.stop(); eq(110,f.getRemainingTime(0));
        f.start(0); now.addAndGet(110_000_000); f.stop(); eq(0,f.getRemainingTime(0)); f.start(0); eq(0,f.getRemainingTime(0));
        ByoyomiTimer b=new ByoyomiTimer(2,100,30,now::get);
        b.start(0); now.addAndGet(110_000_000); eq(20,b.getRemainingTime(0)); b.stop(); eq(30,b.getRemainingTime(0));
        b.start(0); now.addAndGet(30_000_000); b.stop(); eq(0,b.getRemainingTime(0));
        System.out.println("PASS deterministic clock expiry, increment and byoyomi");
    }
}
