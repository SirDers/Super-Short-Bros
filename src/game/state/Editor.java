package game.state;

import core.Main;
import game.Music;
import game.PhysicsObject;
import game.Player;
import game.Store;
import input.Controls;
import world.Tiles;

import java.io.IOException;
//import java.util.Scanner;
import java.util.ArrayList;

import javafx.geometry.VPos;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.KeyCode;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;

public class Editor {

	private static boolean devMode = true;
	public static boolean editMode = true;

	private static String notif = "";
	private static int frames = 0;
	private static boolean changed = false;

	public static void keyCheck(Player player, ArrayList<PhysicsObject> objects) {

		boolean toggleDev = Controls.isPressed(KeyCode.MINUS);
        boolean leaveEditor = editMode && (toggleDev || Controls.isPressed(KeyCode.DIGIT0));
        boolean returnToEditor = !editMode && devMode && !toggleDev && Controls.isPressed(KeyCode.DIGIT0);
        try {
            if (leaveEditor) {
                Store.saveLevel(Tiles.level, objects, true);
                editMode = false;
            } else if (returnToEditor) {
                Store.loadLevel(Tiles.level, player, objects, true);
                editMode = true;
            }
            if (toggleDev) devMode = !devMode;
        } catch (IOException ex) {
            notif = ex.getMessage();
            return;
        }
        if (!devMode) return;

        // Handle notification time
		if (!notif.isEmpty() && !notif.equals("Unsaved changes")) {
			frames += 1;
			if (frames > 180) {
				notif = "";
			}
		} else {
			frames = 0;
		}

		// Checks for changes
		if (changed) {
			changed = false;
            notif = "Unsaved changes";
		}

		if (editMode) {
            // P: Saves level
            if (Controls.isPressed(KeyCode.P)) {
                try {
					Store.saveLevel(Tiles.level, objects, false);
                    notif = "Saved level " + Tiles.level + "!";
                } catch (IOException e) {
                    e.printStackTrace();
                    notif = e.getMessage();
                }
            }

            // T: Changes theme
            if (Controls.isPressed(KeyCode.T)) {
                if (Tiles.theme < 4)
                    Tiles.theme += 1;
                else {
                    Tiles.theme = 1;
                }
                Music.setMusic(Tiles.theme);
                changed = true;
            }

            int dx = (Controls.isPressed(KeyCode.RIGHT) ? 1 : 0) - (Controls.isPressed(KeyCode.LEFT) ? 1 : 0);
            int dy = (Controls.isPressed(KeyCode.UP) ? 1 : 0) - (Controls.isPressed(KeyCode.DOWN) ? 1 : 0);
            if (dx != 0 || dy != 0) resize(player, objects, dx, dy);
        }
    }

    public static void render(GraphicsContext gc) {
		if (!devMode) return;

		// Edit Mode text
		gc.setStroke(Color.BLACK);
		gc.setLineWidth(4);
		gc.setFill(Color.LIME);
		gc.setFont(Font.font(20));
		gc.setTextAlign(TextAlignment.RIGHT);
		gc.setTextBaseline(VPos.BOTTOM);

		gc.strokeText("Edit Mode", Main.CANVAS_WIDTH - 10, Main.CANVAS_HEIGHT - 10);
		gc.fillText("Edit Mode", Main.CANVAS_WIDTH - 10, Main.CANVAS_HEIGHT - 10);

		// Notification text
		gc.setStroke(Color.BLACK);
		gc.setLineWidth(4);
        gc.setFill(Color.WHITE);
		gc.setFont(Font.font(20));
		gc.setTextAlign(TextAlignment.LEFT);
		gc.setTextBaseline(VPos.BOTTOM);

        gc.strokeText(notif, 10, Main.CANVAS_HEIGHT - 10);
        gc.fillText(notif, 10, Main.CANVAS_HEIGHT - 10);
	}

	private static void resize(Player player, ArrayList<PhysicsObject> objects, int dx, int dy) {
        int w = Tiles.WIDTH + dx;
        int h = Tiles.HEIGHT + dy;
        if (w < 1 || h < 20 || (long) w * h > 16_000_000) return;
        if (player.getTileX() >= w || player.getTileY() + dy < 0) return;
        for (PhysicsObject o : objects) {
            if (o.getTileX() >= w || o.getTileY() + dy < 0) return;
        }
        int[][] grid = new int[w][h];
        for (int x = 0; x < Math.min(w, Tiles.WIDTH); x++) {
            System.arraycopy(Tiles.grid[x], Math.max(0, -dy), grid[x], Math.max(0, dy), Math.min(h, Tiles.HEIGHT));
        }
        Tiles.grid = grid;
        Tiles.WIDTH = w;
        Tiles.HEIGHT = h;
        player.setSpawn(player.getTileX(), player.getTileY() + dy);
        for (PhysicsObject o : objects) o.setSpawn(o.getTileX(), o.getTileY() + dy);
        changed = true;
    }

    public static boolean isChanged() {
		return changed;
	}

	public static void setChanged(boolean changed) {
		Editor.changed = changed;
	}

	public static boolean isDevMode() {
		return devMode;
	}

	public static void setDevMode(boolean devMode) {
		Editor.devMode = devMode;
	}

}
