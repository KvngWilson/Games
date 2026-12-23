package Chess;

import Chess.pieces.Bishop;
import Chess.pieces.King;
import Chess.pieces.Knight;
import Chess.pieces.Pawn;
import Chess.pieces.Piece;
import Chess.pieces.Queen;
import Chess.pieces.Rook;

public class Board {
    private final Piece[][] squares;
    private Position enPassantTarget;
    private Color sideToMove = Color.WHITE;
    private int halfmoveClock;
    private int fullmoveNumber = 1;

    public Board() {
        this(false);
    }

    private Board(boolean skipInit) {
        squares = new Piece[8][8];
        if (!skipInit) {
            initializeBoard();
        }
    }

    private void initializeBoard() {
        squares[0][0] = new Rook(Color.BLACK);
        squares[0][1] = new Knight(Color.BLACK);
        squares[0][2] = new Bishop(Color.BLACK);
        squares[0][3] = new Queen(Color.BLACK);
        squares[0][4] = new King(Color.BLACK);
        squares[0][5] = new Bishop(Color.BLACK);
        squares[0][6] = new Knight(Color.BLACK);
        squares[0][7] = new Rook(Color.BLACK);

        squares[7][0] = new Rook(Color.WHITE);
        squares[7][1] = new Knight(Color.WHITE);
        squares[7][2] = new Bishop(Color.WHITE);
        squares[7][3] = new Queen(Color.WHITE);
        squares[7][4] = new King(Color.WHITE);
        squares[7][5] = new Bishop(Color.WHITE);
        squares[7][6] = new Knight(Color.WHITE);
        squares[7][7] = new Rook(Color.WHITE);

        for (int i = 0; i < 8; i++) {
            squares[1][i] = new Pawn(Color.BLACK);
            squares[6][i] = new Pawn(Color.WHITE);
        }

    }

    public void printBoard() {
        System.out.println("\n a b c d e f g h");
        System.out.println(" +-----------------+");

        for (int row = 0; row < 8; row++) {
            System.out.print((8 - row) + "|");
            for (int col = 0; col < 8; col++) {
                Piece piece = squares[row][col];
                if (piece == null) {
                    System.out.print(".");
                } else {
                    System.out.print(piece.getSymbol() + " ");
                }
            }
            System.out.println("|" + (8 - row));
        }
        System.out.println(" +-----------------+");
        System.out.println(" a b c d e f g h \n");
    }

    public int halfmoveClock() {
        return halfmoveClock;
    }

    public int fullmoveNumber() {
        return fullmoveNumber;
    }

    public Piece getPiece(Position pos) {
        return squares[pos.getRow()][pos.getCol()];
    }

    public boolean isEmpty(Position pos) {
        return getPiece(pos) == null;
    }

    public boolean isEnemy(Position pos, Color color) {
        Piece piece = getPiece(pos);
        return piece != null && piece.getColor() != color;
    }

    public void setPieceAt(Position pos, Piece piece) {
        squares[pos.getRow()][pos.getCol()] = piece;
    }

    public boolean movePiece(Position from, Position to) {
        return movePiece(from, to, Promotion.QUEEN);
    }

    public enum Promotion {
        QUEEN, ROOK, BISHOP, KNIGHT
    }

    public boolean movePiece(Position from, Position to, Promotion promotion) {
        if (promotion == null || !isLegalMove(from, to))
            return false;
        Piece moving = getPiece(from);
        applyUnchecked(from, to);
        if (moving instanceof Pawn pawn && pawn.shouldPromote(to)) {
            Piece promoted = switch (promotion) {
                case QUEEN -> new Queen(moving.getColor());
                case ROOK -> new Rook(moving.getColor());
                case BISHOP -> new Bishop(moving.getColor());
                case KNIGHT -> new Knight(moving.getColor());
            };
            promoted.markMoved();
            setPieceAt(to, promoted);
        }
        return true;
    }

    private static boolean inBounds(Position pos) {
        return pos != null && pos.getRow() >= 0 && pos.getRow() < 8
                && pos.getCol() >= 0 && pos.getCol() < 8;
    }

    public boolean isLegalMove(Position from, Position to) {
        if (!inBounds(from) || !inBounds(to) || from.equals(to))
            return false;
        Piece piece = getPiece(from);
        Piece target = getPiece(to);
        if (piece == null || target instanceof King || !piece.isValidMove(from, to, this))
            return false;
        Board test = clone();
        test.applyUnchecked(from, to);
        return !test.isInCheck(piece.getColor());
    }

    public boolean hasLegalMoves(Color color) {
        for (int r = 0; r < 8; r++)
            for (int c = 0; c < 8; c++) {
                Position from = new Position(r, c);
                Piece piece = getPiece(from);
                if (piece == null || piece.getColor() != color)
                    continue;
                for (int tr = 0; tr < 8; tr++)
                    for (int tc = 0; tc < 8; tc++) {
                        if (isLegalMove(from, new Position(tr, tc)))
                            return true;
                    }
            }
        return false;
    }

    public boolean isEnPassantCapture(Position from, Position to, Color color) {
        if (!inBounds(from) || !inBounds(to) || !to.equals(enPassantTarget) || !isEmpty(to))
            return false;
        int direction = color == Color.WHITE ? -1 : 1;
        if (to.getRow() - from.getRow() != direction || Math.abs(to.getCol() - from.getCol()) != 1)
            return false;
        Piece victim = getPiece(new Position(from.getRow(), to.getCol()));
        return victim instanceof Pawn && victim.getColor() != color;
    }

    public Piece getCapturedPiece(Position from, Position to) {
        Piece piece = getPiece(from);
        if (piece instanceof Pawn && isEnPassantCapture(from, to, piece.getColor())) {
            return getPiece(new Position(from.getRow(), to.getCol()));
        }
        return getPiece(to);
    }

    private void applyUnchecked(Position from, Position to) {
        Piece piece = getPiece(from);
        boolean capture = getCapturedPiece(from, to) != null;
        boolean enPassant = piece instanceof Pawn && isEnPassantCapture(from, to, piece.getColor());
        if (enPassant)
            setPieceAt(new Position(from.getRow(), to.getCol()), null);
        setPieceAt(to, piece);
        setPieceAt(from, null);
        piece.markMoved();
        if (piece instanceof King && Math.abs(from.getCol() - to.getCol()) == 2) {
            int rookCol = to.getCol() == 6 ? 7 : 0;
            int targetCol = to.getCol() == 6 ? 5 : 3;
            Position rookFrom = new Position(from.getRow(), rookCol);
            Piece rook = getPiece(rookFrom);
            setPieceAt(new Position(from.getRow(), targetCol), rook);
            setPieceAt(rookFrom, null);
            rook.markMoved();
        }
        enPassantTarget = piece instanceof Pawn && Math.abs(from.getRow() - to.getRow()) == 2
                ? new Position((from.getRow() + to.getRow()) / 2, from.getCol())
                : null;
        halfmoveClock = piece instanceof Pawn || capture ? 0 : halfmoveClock + 1;
        if (piece.getColor() == Color.BLACK)
            fullmoveNumber++;
        sideToMove = piece.getColor() == Color.WHITE ? Color.BLACK : Color.WHITE;
    }

    public boolean isInCheck(Color color) {
        for (int r = 0; r < 8; r++)
            for (int c = 0; c < 8; c++) {
                Piece piece = squares[r][c];
                if (piece instanceof King && piece.getColor() == color) {
                    return isSquareAttacked(new Position(r, c), color == Color.WHITE ? Color.BLACK : Color.WHITE);
                }
            }
        // Allow existing callers to construct isolated piece-test positions.
        return false;
    }

    // Attack geometry is independent of legality (including pins and castling).
    public boolean isSquareAttacked(Position target, Color attacker) {
        for (int r = 0; r < 8; r++)
            for (int c = 0; c < 8; c++) {
                Piece p = squares[r][c];
                if (p == null || p.getColor() != attacker)
                    continue;
                int dr = target.getRow() - r, dc = target.getCol() - c;
                int ar = Math.abs(dr), ac = Math.abs(dc);
                if (ar + ac == 0)
                    continue;
                if (p instanceof Pawn) {
                    if (dr == (attacker == Color.WHITE ? -1 : 1) && ac == 1)
                        return true;
                } else if (p instanceof King) {
                    if (ar <= 1 && ac <= 1)
                        return true;
                } else if (p instanceof Knight) {
                    if (ar * ac == 2)
                        return true;
                } else {
                    boolean straight = dr == 0 || dc == 0;
                    boolean diagonal = ar == ac;
                    if (!(straight && (p instanceof Rook || p instanceof Queen))
                            && !(diagonal && (p instanceof Bishop || p instanceof Queen)))
                        continue;
                    int rr = r + Integer.signum(dr), cc = c + Integer.signum(dc);
                    while (rr != target.getRow() || cc != target.getCol()) {
                        if (squares[rr][cc] != null)
                            break;
                        rr += Integer.signum(dr);
                        cc += Integer.signum(dc);
                    }
                    if (rr == target.getRow() && cc == target.getCol())
                        return true;
                }
            }
        return false;
    }

    /**
     * Generate FEN (Forsyth-Edwards Notation) for the current board position
     * This is used for detecting repetition and position tracking
     */
    public String getFEN() {
        StringBuilder fen = new StringBuilder();

        // Piece placement
        for (int row = 0; row < 8; row++) {
            int emptyCount = 0;
            for (int col = 0; col < 8; col++) {
                Piece piece = squares[row][col];
                if (piece == null) {
                    emptyCount++;
                } else {
                    if (emptyCount > 0) {
                        fen.append(emptyCount);
                        emptyCount = 0;
                    }
                    fen.append(fenCharForPiece(piece));
                }
            }
            if (emptyCount > 0) {
                fen.append(emptyCount);
            }
            if (row < 7) {
                fen.append("/");
            }
        }

        String rights = castlingRights();
        return fen + " " + (sideToMove == Color.WHITE ? "w" : "b") + " " + rights + " "
                + (enPassantTarget == null ? "-" : enPassantTarget.toString())
                + " " + halfmoveClock + " " + fullmoveNumber;
    }

    /**
     * Loads a syntactically valid six-field FEN; not a proof of historical
     * reachability.
     */
    public static Board fromFEN(String fen) {
        String[] fields = java.util.Objects.requireNonNull(fen).trim().split("\\s+");
        if (fields.length != 6)
            throw new IllegalArgumentException("Expected six FEN fields");
        Board board = new Board(true);
        String[] ranks = fields[0].split("/", -1);
        if (ranks.length != 8)
            throw new IllegalArgumentException("Expected eight ranks");
        int whiteKings = 0, blackKings = 0;
        for (int r = 0; r < 8; r++) {
            int c = 0;
            for (char ch : ranks[r].toCharArray()) {
                if (ch >= '1' && ch <= '8') {
                    c += ch - '0';
                    continue;
                }
                if (c >= 8)
                    throw new IllegalArgumentException("Rank overflow");
                Color color = Character.isUpperCase(ch) ? Color.WHITE : Color.BLACK;
                Piece piece = switch (Character.toLowerCase(ch)) {
                    case 'p' -> new Pawn(color);
                    case 'r' -> new Rook(color);
                    case 'n' -> new Knight(color);
                    case 'b' -> new Bishop(color);
                    case 'q' -> new Queen(color);
                    case 'k' -> new King(color);
                    default -> throw new IllegalArgumentException("Unknown FEN piece");
                };
                if (piece instanceof King) {
                    if (color == Color.WHITE)
                        whiteKings++;
                    else
                        blackKings++;
                }
                if (piece instanceof Pawn && (r == 0 || r == 7))
                    throw new IllegalArgumentException("Pawn on promotion rank");
                board.squares[r][c++] = piece;
            }
            if (c != 8)
                throw new IllegalArgumentException("Rank width");
        }
        if (whiteKings != 1 || blackKings != 1)
            throw new IllegalArgumentException("Expected one king per side");
        board.sideToMove = switch (fields[1]) {
            case "w" -> Color.WHITE;
            case "b" -> Color.BLACK;
            default -> throw new IllegalArgumentException("Invalid side");
        };
        if (!fields[2].matches("-|K?Q?k?q?"))
            throw new IllegalArgumentException("Invalid castling rights");
        for (int r = 0; r < 8; r++)
            for (int c = 0; c < 8; c++) {
                Piece piece = board.squares[r][c];
                if (piece == null)
                    continue;
                boolean white = piece.getColor() == Color.WHITE;
                int home = white ? 7 : 0;
                if (piece instanceof King && !(r == home && c == 4
                        && (fields[2].contains(white ? "K" : "k") || fields[2].contains(white ? "Q" : "q"))))
                    piece.markMoved();
                if (piece instanceof Rook && !(r == home && ((c == 0 && fields[2].contains(white ? "Q" : "q"))
                        || (c == 7 && fields[2].contains(white ? "K" : "k")))))
                    piece.markMoved();
                if (piece instanceof Pawn && r != (white ? 6 : 1))
                    piece.markMoved();
            }
        if (!board.castlingRights().equals(fields[2]))
            throw new IllegalArgumentException("Castling rights inconsistent with pieces");
        if (!fields[3].equals("-")) {
            if (!fields[3].matches("[a-h][36]"))
                throw new IllegalArgumentException("Invalid en passant target");
            Position target = new Position(fields[3]);
            int row = board.sideToMove == Color.WHITE ? 2 : 5;
            Piece pawn = board.squares[row + (board.sideToMove == Color.WHITE ? 1 : -1)][target.getCol()];
            if (target.getRow() != row || !board.isEmpty(target) || !(pawn instanceof Pawn)
                    || pawn.getColor() == board.sideToMove)
                throw new IllegalArgumentException("Inconsistent en passant target");
            board.enPassantTarget = target;
        }
        if (!fields[4].matches("[0-9]+") || !fields[5].matches("[0-9]+"))
            throw new IllegalArgumentException("Invalid FEN counters");
        board.halfmoveClock = Integer.parseInt(fields[4]);
        board.fullmoveNumber = Integer.parseInt(fields[5]);
        if (board.fullmoveNumber < 1)
            throw new IllegalArgumentException("Invalid fullmove number");
        return board;
    }

    public Color getSideToMove() {
        return sideToMove;
    }

    private String castlingRights() {
        StringBuilder rights = new StringBuilder();
        for (Color color : new Color[] { Color.WHITE, Color.BLACK }) {
            int row = color == Color.WHITE ? 7 : 0;
            Piece king = squares[row][4];
            if (!(king instanceof King) || king.getColor() != color || king.hasMoved())
                continue;
            for (int col : new int[] { 7, 0 }) {
                Piece rook = squares[row][col];
                if (rook instanceof Rook && rook.getColor() == color && !rook.hasMoved()) {
                    char right = col == 7 ? 'K' : 'Q';
                    rights.append(color == Color.WHITE ? right : Character.toLowerCase(right));
                }
            }
        }
        return rights.length() == 0 ? "-" : rights.toString();
    }

    public String getRepetitionKey() {
        String[] fields = getFEN().split(" ");
        String ep = "-";
        if (enPassantTarget != null) {
            int row = enPassantTarget.getRow() + (sideToMove == Color.WHITE ? 1 : -1);
            for (int dc : new int[] { -1, 1 }) {
                Position from = new Position(row, enPassantTarget.getCol() + dc);
                if (inBounds(from) && getPiece(from) instanceof Pawn
                        && getPiece(from).getColor() == sideToMove && isLegalMove(from, enPassantTarget)) {
                    ep = fields[3];
                    break;
                }
            }
        }
        return fields[0] + " " + fields[1] + " " + fields[2] + " " + ep;
    }

    /**
     * Get FEN character for a piece (uppercase for white, lowercase for black)
     */
    private char fenCharForPiece(Piece piece) {
        String className = piece.getClass().getSimpleName();
        char symbol;
        switch (className) {
            case "Pawn":
                symbol = 'P';
                break;
            case "Rook":
                symbol = 'R';
                break;
            case "Knight":
                symbol = 'N';
                break;
            case "Bishop":
                symbol = 'B';
                break;
            case "Queen":
                symbol = 'Q';
                break;
            case "King":
                symbol = 'K';
                break;
            default:
                symbol = '?';
        }
        return piece.getColor() == Color.WHITE ? symbol : Character.toLowerCase(symbol);
    }

    @Override
    public Board clone() {
        Board cloned = new Board(true);
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                cloned.squares[row][col] = squares[row][col] == null ? null : squares[row][col].copy();
            }
        }
        cloned.enPassantTarget = enPassantTarget;
        cloned.sideToMove = sideToMove;
        cloned.halfmoveClock = halfmoveClock;
        cloned.fullmoveNumber = fullmoveNumber;
        return cloned;
    }
}
