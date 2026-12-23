
public final class FormatRegression {

    public static void main(String[] args) throws Exception {
        Chess.Board chess = new Chess.Board();
        chess.movePiece(new Chess.Position("e2"), new Chess.Position("e4"));
        String fen = chess.getFEN();
        if (!Chess.Board.fromFEN(fen).getFEN().equals(fen)) {
            throw new AssertionError("FEN round trip");
        }
        String rights = "r3k2r/8/8/8/8/8/8/R3K2R b Qk - 10 8";
        if (!Chess.Board.fromFEN(rights).getFEN().equals(rights)) {
            throw new AssertionError("FEN castling");
        }
        Shogi.Board shogi = new Shogi.Board();
        shogi.setupInitialPosition();
        Shogi.Player sente = new Shogi.Player("Sente", Shogi.Color.BLACK), gote = new Shogi.Player("Gote", Shogi.Color.WHITE);
        sente.addToHand(new Shogi.pieces.Pawn(Shogi.Color.BLACK));
        String sfen = Shogi.SfenCodec.encode(shogi, sente, gote, Shogi.Color.WHITE, 5);
        var decoded = Shogi.SfenCodec.decode(sfen);
        if (!Shogi.SfenCodec.encode(decoded.board(), decoded.sente(), decoded.gote(), decoded.next(), decoded.moveNumber()).equals(sfen)) {
            throw new AssertionError("SFEN round trip");
        }
        Go.GoSession go = new Go.GoSession(9);
        go.submit(new Go.GoSession.Place(new Go.Position(1, 2)));
        go.submit(new Go.GoSession.Pass());
        go.submit(new Go.GoSession.Place(new Go.Position(3, 4)));
        go.submit(new Go.GoSession.Resign());
        String sgf = Go.SgfCodec.encode(go, 6.5);
        var replay = Go.SgfCodec.decode(sgf);
        if (!replay.session().snapshot().positionKey().equals(go.snapshot().positionKey()) || !Go.SgfCodec.encode(replay.session(), replay.komi()).equals(sgf)) {
            throw new AssertionError("SGF replay");
        }
        var file = java.nio.file.Files.createTempFile("game-format-", ".sgf");
        try {
            common.GameFiles.write(file, sgf);
            if (!common.GameFiles.read(file).equals(sgf)) {
                throw new AssertionError("persistence");
        
            }} finally {
            java.nio.file.Files.deleteIfExists(file);
        }
        System.out.println("PASS FEN, SFEN, restricted SGF replay and UTF-8 persistence");
    }
}
