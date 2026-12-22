package launcher;

import javax.swing.*;
import java.util.Arrays;

/** Unified entry point for the packaged board games. */
public final class GamesLauncher {
    private GamesLauncher() {}
    public static void main(String[] args) {
        String game=args.length==0?"":args[0];
        if(game.equals("--version")) { System.out.println("Games 0.3.0"); return; }
        if(game.equals("--help")) { System.out.println("Games [chess|shogi|go] [--cli] [game arguments] | --version | --help"); return; }
        if(game.isEmpty()) {
            SwingUtilities.invokeLater(() -> {
                String choice=(String)JOptionPane.showInputDialog(null,"Choose a game","Games",JOptionPane.QUESTION_MESSAGE,null,new String[]{"Chess","Shogi","Go"},"Chess");
                if(choice!=null) launch(choice.toLowerCase(java.util.Locale.ROOT),new String[0]);
            });
        } else launch(game,Arrays.copyOfRange(args,1,args.length));
    }
    private static void launch(String game,String[] args) {
        if (args.length > 0 && args[0].equals("--cli")) {
            String[] rest = Arrays.copyOfRange(args, 1, args.length);
            switch (game) {
                case "chess" -> Chess.ChessGame.main(rest);
                case "shogi" -> Shogi.ShogiGame.main(rest);
                case "go" -> Go.GoGame.main(rest);
                default -> throw new IllegalArgumentException("Unknown game: " + game);
            }
            return;
        }
        switch(game) {
            case "chess" -> Chess.ChessGUI.main(args);
            case "shogi" -> Shogi.ShogiGUI.main(args);
            case "go" -> Go.GoGUI.main(args);
            default -> throw new IllegalArgumentException("Unknown game: "+game);
        }
    }
}
