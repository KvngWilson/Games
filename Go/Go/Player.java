// Player.java - Player information
package Go;

public class Player {
    private String name;
    private Stone stoneColor;
    
    public Player(String name, Stone stoneColor) {
        this.name = name;
        this.stoneColor = stoneColor;
    }
    
    public String getName() { return name; }
    public Stone getStoneColor() { return stoneColor; }
}