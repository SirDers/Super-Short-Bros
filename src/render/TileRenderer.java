package render;

import game.state.Editor;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import static world.Tiles.*;

public final class TileRenderer {
    public static Image image(int index) {
        return tileImage[index];
    }

    private static final Image[] tileImage = new Image[] {
            new Image("file:resources/images/tiles/eraser.png"),
            new Image("file:resources/images/tiles/plain-brown.png"),
            new Image("file:resources/images/tiles/plain-purple.png"),
            new Image("file:resources/images/tiles/grass-1.png"),
            new Image("file:resources/images/tiles/grass-2.png"),
            new Image("file:resources/images/tiles/grass-3.png"),
            new Image("file:resources/images/tiles/grass-4.png"),
            new Image("file:resources/images/tiles/grass-5.png"),
            new Image("file:resources/images/tiles/grass-6.png"),
            new Image("file:resources/images/objects/player/walk1.png"),
            new Image("file:resources/images/objects/Stella.png"),
            new Image("file:resources/images/objects/enemies/asteo/asteo-1.png"),
            new Image("file:resources/images/tiles/eraseObjects.png"),
            new Image("file:resources/images/objects/enemies/rasteo/rasteo-1.png"),
            new Image("file:resources/images/objects/enemies/masteo/masteo-1.png"),
            new Image("file:resources/images/objects/enemies/soliseye.png"),
            new Image("file:resources/images/tiles/future-1.png"),
            new Image("file:resources/images/tiles/future-2.png"),
            new Image("file:resources/images/tiles/future-3.png"),
            new Image("file:resources/images/tiles/future-4.png"),
            new Image("file:resources/images/tiles/future-5.png"),
            new Image("file:resources/images/tiles/future-6.png"),
            new Image("file:resources/images/tiles/future-7.png"),
            new Image("file:resources/images/tiles/future-8.png"),
            new Image("file:resources/images/tiles/future-9.png"),
            new Image("file:resources/images/tiles/spike-1.png"),
            new Image("file:resources/images/tiles/spike-2.png"),
            new Image("file:resources/images/tiles/spike-3.png"),
            new Image("file:resources/images/tiles/spike-4.png"),
            new Image("file:resources/images/tiles/grass2-1.png"),
            new Image("file:resources/images/tiles/grass2-2.png"),
            new Image("file:resources/images/tiles/grass2-3.png"),
            new Image("file:resources/images/tiles/grass2-4.png"),
            new Image("file:resources/images/tiles/grass2-5.png"),
            new Image("file:resources/images/tiles/grass2-6.png"),
            new Image("file:resources/images/tiles/grass2-7.png"),
            new Image("file:resources/images/tiles/grass2-8.png"),
            new Image("file:resources/images/tiles/grass2-9.png"),
            new Image("file:resources/images/tiles/grass2-mg.png"),
            new Image("file:resources/images/tiles/objectEdit.png"),
    };

    public static void render(GraphicsContext gc, double cameraX, double cameraY) {
        int firstX = Math.max(0, (int) Math.floor(cameraX / SIZE));
        int firstY = Math.max(0, (int) Math.floor(cameraY / SIZE));
        int endX = Math.min(WIDTH, (int) Math.ceil((cameraX + gc.getCanvas().getWidth()) / SIZE));
        int endY = Math.min(HEIGHT, (int) Math.ceil((cameraY + gc.getCanvas().getHeight()) / SIZE));
        for (int x = firstX; x < endX; x++) {
            for (int y = firstY; y < endY; y++) {
                double left = x * SIZE - cameraX;
                double top = y * SIZE - cameraY;
                if (Editor.editMode) {
                    gc.setStroke(Color.rgb(220, 220, 220, 0.1));
                    gc.setLineWidth(2);
                    gc.strokeRect(left, top, SIZE, SIZE);
                }
                drawTile(gc, grid[x][y], left, top, false);
            }
        }
    }

    public static void drawTile(GraphicsContext gc, int index, double drawX, double drawY, boolean isEdit) {
        if (index == 9) {
            if (Editor.editMode)
                gc.drawImage(tileImage[index], drawX - SIZE * 0.75, drawY - SIZE * (0.75 + 2.5 / 5.25), SIZE * 2.5, SIZE * 2.5);
            return;
        }
        if (index != 0 || isEdit)
            gc.drawImage(tileImage[index], drawX, drawY, SIZE, SIZE);
    }

}
