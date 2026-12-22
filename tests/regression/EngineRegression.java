import common.EngineTransport;
public final class EngineRegression {
    public static void main(String[] args) throws Exception {
        System.setProperty("games.engine.timeout.ms","150");
        try (EngineTransport t = new EngineTransport(args[0])) {
            t.send("go depth 1");
            long start=System.nanoTime();
            try { t.readLine(); throw new AssertionError("Expected timeout"); }
            catch(java.io.IOException expected) { if(t.isAlive() || System.nanoTime()-start>2_000_000_000L) throw new AssertionError("Process not bounded"); }
        } finally { System.clearProperty("games.engine.timeout.ms"); }
        System.setProperty("games.engine.timeout.ms","150");
        try (EngineTransport t=new EngineTransport(args[1])) {
            boolean timedOut=false;
            try { for(int i=0;i<128;i++)t.send("x".repeat(65536)); }
            catch(java.io.IOException expected){timedOut=true;}
            if(!timedOut||t.isAlive())throw new AssertionError("Blocked input was not bounded");
        }finally{System.clearProperty("games.engine.timeout.ms");}
        System.out.println("PASS engine read/write deadlines and cleanup");
    }
}
