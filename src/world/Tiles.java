package world;

import game.PhysicsObject;
import game.Player;
import java.util.ArrayList;

public final class Tiles {
    public static int SIZE = 40; // Tile size in pixels
    public static int WIDTH = 128; // Number of tiles horizontally in the level
    public static int HEIGHT = 40; // Number of tiles vertically in the level

    public static int level;
    public static int[][] grid;

    public static int theme;

    public static void genNew(Player player, ArrayList<PhysicsObject> objects) {
        // Set width and height
        WIDTH = 100;
        HEIGHT = 20;

        grid = new int[WIDTH][HEIGHT];

        // Remove objects
        objects.clear();

        // Set spawn
        player.setSpawn(3, HEIGHT - 3);
        grid[3][HEIGHT - 3] = 9;

        // Generate starting ground
        for (int i = 0 ; i < 7 ; i++) {
            grid[i][HEIGHT - 1] = 4;
            grid[i][HEIGHT - 2] = 7;
        }
        grid[7][HEIGHT - 1] = 5;
		grid[7][HEIGHT - 2] = 8;
    }

    public static int getTileType(double x, double y) {
        int tileX = (int) Math.floor(x / Tiles.SIZE);
        int tileY = (int) Math.floor(y / Tiles.SIZE);
        return at(tileX, tileY);
    }

    public static int at(int tileX, int tileY) {
        if (tileX >= 0 && tileX < WIDTH) {
            if (tileY >= 0 && tileY < HEIGHT) {
                return grid[tileX][tileY];
            } else {
                return 0;
            }
        } else {
            return 1;
        }
    }

    public void setTileType(double x, double y, int type) {
        int tileX = (int) Math.floor(x / Tiles.SIZE);
        int tileY = (int) Math.floor(y / Tiles.SIZE);
        if (tileX >= 0 && tileX < WIDTH && tileY >= 0 && tileY < HEIGHT) {
            grid[tileX][tileY] = type;
        }
    }
}
