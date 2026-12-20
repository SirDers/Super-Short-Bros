/*
 * README:
 *
 * This game functions very well, but the programming underneath is NOT good.
 *
 * When I first started making this project, I planned on making a very simple
 * platformer with no tile-scrolling, and tiles that are either just 0 or 1,
 * (1 being ground, 0 being air).
 *
 * Development went much faster than I expected, so I just kept adding to it:
 * including tile-scrolling, level saving/loading, art, animations, importing
 * third-party audio, etc.
 *
 * Because I was so focused on development and adding new things to the project,
 * alongside learning Java and JavaFX, you will find terrible coding practices
 * and wrong use of standard Java coding conventions, as well as a lack of
 * comments.
 *
 * With every update, I still add to the project, and only occasionally
 * restructure some parts of the code if it's quick and easy to make better;
 * sometimes adding more comments.
 *
 * I'm more focused on my current projects, so please take a look at those to
 * see how I've improved as a software engineer.
 */

package core;

import game.Contacts;
import game.Music;
import game.PhysicsObject;
import game.Player;
import game.Store;
import game.state.Editor;
import input.Controls;
import input.Mouse;
import render.Backdrop;
import render.Camera;
import render.TileRenderer;
import world.Tiles;

import java.io.IOException;
import java.awt.Dimension;
import java.awt.Toolkit;
import java.util.ArrayList;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import game.state.TileEditor;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

public class Main extends Application {
    private static int TILE_COUNT_Y = 21; // Visible tiles vertically
    public static int CANVAS_WIDTH;
    public static int CANVAS_HEIGHT;

    private Canvas canvas;
    private StackPane root;
    private GraphicsContext gc;
    private Camera camera;
    private Backdrop backdrop;
    private Backdrop layer0;
    private Backdrop layer1;

    private Player player;
    private boolean showBounds;
    private ArrayList<PhysicsObject> objects = new ArrayList<PhysicsObject>();
    private ArrayList<PhysicsObject> toRemove = new ArrayList<>();

    private final FixedStep clock = new FixedStep();

    AnimationTimer gameLoop = new AnimationTimer() {
        private long previousTime = 0; // Time passed last frame in nanoseconds


        @Override
        public void handle(long now) {
            if (previousTime == 0) {
                previousTime = now;
                return;
            }

            double deltaTime = (now - previousTime) / 1_000_000_000.0; // Time between frames in seconds
            previousTime = now;
            double alpha = clock.advance(deltaTime, Main.this::tick);
            update(alpha, clock.frameSeconds());
        }
    };

    @Override
    public void start(Stage stage) {
    	// Get computer screen resolution
        Toolkit toolkit = Toolkit.getDefaultToolkit();
        Dimension screenSize = toolkit.getScreenSize();
        CANVAS_WIDTH = (int) screenSize.getWidth();
        CANVAS_HEIGHT = (int) screenSize.getHeight();

        // Set tile size relative to resolution
    	Tiles.SIZE = (int) (CANVAS_HEIGHT / (TILE_COUNT_Y - 1));

        // Weird glitch where if Tiles.SIZE is less than 29 it crashes?
        if (Tiles.SIZE < 29) Tiles.SIZE = 29;

        // Initialize Canvas and GraphicsContext
        canvas = new Canvas(CANVAS_WIDTH, CANVAS_HEIGHT);
        canvas.getGraphicsContext2D().setImageSmoothing(false);
        gc = canvas.getGraphicsContext2D();

        // Initialize game components
        player = new Player(0, 0);
        camera = new Camera(CANVAS_WIDTH, CANVAS_HEIGHT);
        backdrop = new Backdrop();
        layer0 = new Backdrop();
        layer1 = new Backdrop();

        // Add Canvas to the Scene
        root = new StackPane();
        root.getChildren().add(canvas);
        canvas.widthProperty().bind(root.widthProperty());
        canvas.heightProperty().bind(root.heightProperty());

        Scene scene = new Scene(root);
        stage.setScene(scene);
        stage.setTitle("Super Short Bros.");
        stage.show();
        stage.setFullScreen(true);

        // Handle input
        Controls.setup(scene);
        Mouse.setup(scene);
        stage.focusedProperty().addListener((observable, old, focused) -> {
            if (!focused) {
                Controls.clear();
                Mouse.isDown = false;
            }
        });

        // Setup objects before level load
        player.start(camera);

        // Set and load level
        Tiles.level = 1;

        try {
			Store.loadLevel(Tiles.level, player, objects, false);
		} catch (IOException e) {
			e.printStackTrace();
            stage.close();
            return;
		}

        // Initialize Music after stage
        Music.setup(stage);

        // Start game loop
        gameLoop.start();
    }

    private void tick() {
        savePreviousStates();
        fixedUpdate();
        Controls.endFrame();
    }

    private void savePreviousStates() {
        player.savePreviousState();
        for (PhysicsObject object : objects) {
            object.savePreviousState();
        }
    }

    private void fixedUpdate() {
        if (Controls.isPressed(KeyCode.F4)) clock.toggleClassic();
        if (Controls.isPressed(KeyCode.F3)) showBounds = !showBounds;
        Editor.keyCheck(player, objects);
        TileEditor.editor(player, objects);
    	if (!player.isDead()) {
            // Update objects
            player.fixedUpdate(objects);
            for (PhysicsObject object : objects) {
                object.fixedUpdate(objects);
            }

            // Resolve physics
            if (!Editor.editMode) {
            	toRemove.clear();
                Contacts.resolve(player, objects, toRemove);
                objects.removeAll(toRemove);
            }
    	} else {
    		player.playDead(objects);
    	}
    }

    private void update(double alpha, double dt) {
        if (!player.isDead()) camera.update(player, alpha, dt);
        render(alpha);
    }

    private void render(double alpha) {
    	gc.setFill(Color.rgb(100, 200, 250));
        gc.fillRect(0, 0, CANVAS_WIDTH, CANVAS_HEIGHT);

        backdrop.draw(gc, camera.getX(), camera.getY(), 0, 1);
        layer1.draw(gc, camera.getX(), camera.getY(), 0.2, 2);
        layer0.draw(gc, camera.getX(), camera.getY()-80, 0.4, 3);

        // Temporary loop
        layer1.draw(gc, camera.getX() - 64/0.2 * Tiles.SIZE, camera.getY(), 0.2, 2);
        layer0.draw(gc, camera.getX() - 64/0.4 * Tiles.SIZE, camera.getY()-80, 0.4, 3);

        // Darken background
        gc.setFill(Color.rgb(0, 0, 0, 0.2));
        if (Tiles.theme == 4) gc.setFill(Color.rgb(0, 0, 0, 0.3));
        gc.fillRect(0, 0, CANVAS_WIDTH, CANVAS_HEIGHT);

        TileRenderer.render(gc, camera.getX(), camera.getY());
        TileEditor.renderEdit(gc, player);

        // Draw objects
        for (PhysicsObject object : objects) {
            if (object.visible()) object.draw(gc, camera.getX(), camera.getY(), alpha);
        }
        player.draw(gc, camera.getX(), camera.getY(), alpha);

        if (showBounds) {
            gc.save();
            gc.setLineWidth(1.5);
            for (PhysicsObject object : objects) {
                if (object.visible()) object.drawBounds(gc, camera.getX(), camera.getY(), alpha);
            }
            player.drawBounds(gc, camera.getX(), camera.getY(), alpha);
            gc.restore();
        }
        Editor.render(gc);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
