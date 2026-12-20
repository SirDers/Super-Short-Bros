package game.state;

import static world.Tiles.*;
import world.Tiles;

import game.ObjectFactory;
import game.PhysicsObject;
import game.Player;
import render.TileRenderer;
import input.Controls;
import input.Mouse;
import render.Camera;

import java.util.ArrayList;

import javafx.geometry.VPos;
import javafx.scene.canvas.GraphicsContext;

import javafx.scene.input.KeyCode;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;

public final class TileEditor {
    private static int brush = 1;
    private static int editSet = 0;

    // Edit tile position
    private static double drawEditTileX = 0;
    private static double drawEditTileY = 0;

    // Edit group
    private static int[][] tileKeyMap = {
            {
                9,
                1, 1,
                2, 2, 2, 2, 2, 2,
                3,
                4,
                5,
                0,
                5, 5,
                6,
                7, 7, 7, 7, 7, 7, 7, 7, 7,
                8, 8, 8, 8
            },
            {
                2, 2, 2, 2, 2, 2, 2, 2, 2, 2
            }
            };

	private static int[] objectMap = {
			0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
			1,
			2,
			0,
			3,
			4,
			5,
			0, 0, 0, 0, 0, 0, 0, 0, 0
	};

    // Tile list
    public static void renderEdit(GraphicsContext gc, Player player) {
        if (!Editor.editMode) return;

        TileRenderer.drawTile(gc, brush, drawEditTileX, drawEditTileY, true);

        drawEditBox(gc, 16, 8, 0); // Edit Mode
        switch (editSet) {
            case 1:
                drawEditBox(gc, 1, 0, 30); // Plain Orange tiles
                break;
            default: // 0
                drawEditBox(gc, 0, 0, 1); // Plain tiles
                drawEditBox(gc, 1, 0, 6); // Grass tiles
                drawEditBox(gc, 2, 0, 9); // Spawn tile
                drawEditBox(gc, 3, 0, 10); // Stella
                drawEditBox(gc, 4, 0, 11); // Asteos
                drawEditBox(gc, 5, 0, 15); // Soliseye
                drawEditBox(gc, 6, 0, 16); // Future tiles
                drawEditBox(gc, 7, 0, 25); // Spike tiles
                break;
        }

        drawEditBox(gc, 8, 0, 39); // Edit Set
        drawEditBox(gc, 0, 1, 0); // Eraser
    }

    public static void editor(Player player, ArrayList<PhysicsObject> objects) {
        if (Editor.editMode) {
            getBrush();

            int tileX = (int) (Math.floor((Mouse.x + Camera.x) / SIZE));
            int tileY = (int) (Math.floor((Mouse.y + Camera.y) / SIZE));

            // Editing Tile:
            double offsetX = Camera.x % SIZE;
            double offsetY = Camera.y % SIZE;
            drawEditTileX = (int) ((Mouse.x + offsetX) / SIZE) * SIZE - offsetX;
            drawEditTileY = (int) ((Mouse.y + offsetY) / SIZE) * SIZE - offsetY;

            // Edit level:
            if (Mouse.isDown && tileX >= 0 && tileX < WIDTH && tileY >= 0 && tileY < HEIGHT
                    && editLevel(objects, player, tileX, tileY)) Editor.setChanged(true);
        }
    }

    private static boolean editLevel(ArrayList<PhysicsObject> objects, Player player, int x, int y) {
        if (brush == 12) return objects.removeIf(o -> o.getTileX() == x && o.getTileY() == y);
        if (brush < objectMap.length && objectMap[brush] != 0) {
            for (PhysicsObject o : objects) {
                if (o.getTileX() == x && o.getTileY() == y) return false;
            }
            objects.add(ObjectFactory.createObject(objectMap[brush], x, y, level + 1));
            return true;
        }
        if (grid[x][y] == brush || grid[x][y] == 9) return false;
        if (brush == 9) {
            grid[player.getTileX()][player.getTileY()] = 0;
            player.setSpawn(x, y);
        }
        grid[x][y] = brush;
        return true;
    }

    private static void getBrush() {
        if (Controls.isPressed(KeyCode.DIGIT1)) {
            nextBrush(1);
        }
        if (Controls.isPressed(KeyCode.DIGIT2)) {
            nextBrush(2);
        }
        if (Controls.isPressed(KeyCode.DIGIT3)) {
            nextBrush(3);
        }
        if (Controls.isPressed(KeyCode.DIGIT4)) {
            nextBrush(4);
        }
        if (Controls.isPressed(KeyCode.DIGIT5)) {
            nextBrush(5);
        }
        if (Controls.isPressed(KeyCode.DIGIT6)) {
            nextBrush(6);
        }
        if (Controls.isPressed(KeyCode.DIGIT7)) {
            nextBrush(7);
        }
        if (Controls.isPressed(KeyCode.DIGIT8)) {
            nextBrush(8);
        }
        if (Controls.isPressed(KeyCode.DIGIT9)) {
            nextEditSet(9);
        }

        if (Controls.isPressed(KeyCode.Q)) {
            if (brush == 0)
                brush = 12;
            else
                brush = 0;
        }
    }

    private static void nextBrush(int key) {

        if (editSet == 1) {
            if (key != 2) return;

			if (brush != 0 && brush != 12) brush -= 29;
		}

        for ( int i = 0 ; i < tileKeyMap[editSet].length ; i++) {
            if (brush < tileKeyMap[editSet].length - 1)
                brush += 1;
            else
                brush = 0;

            if (tileKeyMap[editSet][brush] == key) {
                if (editSet == 1) {
                    brush += 29;
                }
                return;
            }
        }
    }

    private static void nextEditSet(int key) {
        if (editSet < tileKeyMap.length - 1)
			editSet += 1;
		else
			editSet = 0;

        if (editSet == 0) {
			brush = 6;
		} else if (editSet == 1) {
			brush = 29;
		}
    }

    private static void drawEditBox(GraphicsContext gc, int col, int row, int tile) {
        double xPos = col * 1.8 * SIZE;
        double yPos = row * 2 * SIZE;
        double offset = SIZE/2;
        double curvature = 0.4 * SIZE;
        double boxSize = 1.4 * SIZE;

        gc.setFill(Color.gray(0.7, 0.8));
        gc.setStroke(Color.gray(0, 0.8));
        gc.setLineWidth(0.075 * SIZE);
        gc.fillRoundRect(xPos + offset, yPos + offset, boxSize, boxSize, curvature, curvature);
        gc.strokeRoundRect(xPos + offset, yPos + offset, boxSize, boxSize, curvature, curvature);

		gc.drawImage(TileRenderer.image(tile), xPos + 0.05*SIZE + 1.4*offset, yPos + 0.05*SIZE + 1.4*offset, SIZE*0.9, SIZE*0.9);
        //drawTile(gc, tile, xPos + 1.4*offset, yPos + 1.4*offset, true);

        // Draw letter/number
        String str = Integer.toString(col+1);
        switch(row) {
        case 1:
            str = "Q";
            break;
        case 8:
            str = "0";
            break;
        }

        gc.setLineWidth(3);
        gc.setFill(Color.WHITE);
		gc.setFont(Font.font(15));
		gc.setTextAlign(TextAlignment.CENTER);
		gc.setTextBaseline(VPos.CENTER);

		offset += 10;
        gc.strokeText(str, xPos + offset, yPos + offset);
        gc.fillText(str, xPos + offset, yPos + offset);
    }
}
