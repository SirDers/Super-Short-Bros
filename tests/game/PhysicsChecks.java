package game;

import game.state.Editor;
import input.Controls;
import javafx.application.Platform;
import javafx.scene.input.KeyCode;
import world.Tiles;
import java.util.ArrayList;
import java.nio.file.*;
import java.io.*;
import java.util.Arrays;

public class PhysicsChecks {
    static final ArrayList<PhysicsObject> objects = new ArrayList<>();
    static Player player;
    static void setup() {
        Editor.editMode = false;
        Tiles.SIZE = 54;
        Tiles.WIDTH = 100;
        Tiles.HEIGHT = 20;
        Tiles.level = 1;
        Tiles.grid = new int[100][20];
        for (int[] column : Tiles.grid) column[16] = 1;
        objects.clear();
        for (KeyCode code : KeyCode.values()) Controls.keyReleased(code);
        Controls.endFrame();
        player = new Player(5,15);
    }
    static void step() {
        player.savePreviousState();
        player.fixedUpdate(objects);
        Controls.endFrame();
    }
    static void check(boolean condition, String name) {
        if (!condition) throw new AssertionError(name);
    }
    static void near(double value, double expected, String name) {
        check(Math.abs(value - expected) < 1e-6, name + " was " + value);
    }
    static void baseline(int run, int hold, int duration, double height, double endX) {
        setup();
        if (run > 0) {
            Controls.keyPressed(KeyCode.D);
            Controls.keyPressed(KeyCode.J);
            for (int i=0;i<run;i++) step();
        }
        double floor = player.y, apex = floor;
        Controls.keyPressed(KeyCode.K);
        int ticks = 0;
        do {
            if (ticks == hold) Controls.keyReleased(KeyCode.K);
            step();
            apex = Math.min(player.y, apex);
            ticks++;
        } while (player.falling > 0 && ticks < 120);
        check(ticks == duration, "jump duration " + ticks);
        near((floor-apex)/Tiles.SIZE, height, "apex");
        // The old run acceleration overshot the cap by 1/512 tile for one tick.
        check(Math.abs(player.x/Tiles.SIZE - endX) <= 0.002, "horizontal travel");
    }
    static Enemy enemy(int type, double x, double y) {
        Enemy e = (Enemy) ObjectFactory.createObject(type, 5, 15, 0);
        e.x = x;
        e.y = y;
        e.spawned = true;
        e.savePreviousState();
        objects.add(e);
        return e;
    }

    static void terrain() {
        setup();
        Tiles.grid[7][14] = 1;
        player.speedX = 3 * Tiles.SIZE;
        player.moveX();
        near(player.x + player.width/2, 7 * Tiles.SIZE, "wall sweep");
        player.speedX = -Tiles.SIZE;
        player.moveX();
        near(player.x + player.width/2, 6 * Tiles.SIZE, "floor seam");
        Tiles.grid[5][13] = 1;
        Controls.keyPressed(KeyCode.K);
        step();
        near(player.y - player.height/2, 14 * Tiles.SIZE, "ceiling");
        step();
        check(player.speedY > 0, "ceiling cancels jump");
        setup();
        Tiles.grid[5][16] = 25;
        step();
        check(player.isDead(), "spikes");
        setup();
        Controls.keyPressed(KeyCode.K);
        Controls.keyReleased(KeyCode.K);
        step();
        check(player.speedY < 0, "quick tap");
    }

    static void contacts() {
        setup();
        Enemy e = enemy(2,player.x,player.y);
        player.speedY = 1;
        Contacts.resolve(player,objects,new ArrayList<>());
        check(player.isDead() && !e.isDead, "falling side hit");

        setup();
        e = enemy(2,player.x,player.y);
        player.prevY = e.y - (player.height + e.height)/2 - 2;
        player.y = player.prevY + 4;
        Contacts.resolve(player,objects,new ArrayList<>());
        near(player.y + player.height/2, e.y - e.height/2, "stomp surface");
        check(!player.isDead() && e.isDead && player.speedY < 0, "stomp bounce");

        setup();
        e = enemy(2,player.x + Tiles.SIZE,player.y);
        e.x -= Tiles.SIZE/4.0;
        Contacts.resolve(player,objects,new ArrayList<>());
        check(player.isDead(), "moving into stationary player");

        setup();
        e = enemy(2,player.x,player.y);
        e.spawned = false;
        Contacts.resolve(player,objects,new ArrayList<>());
        check(!player.isDead(), "sleeping enemy");
        e.onTileColX();
        e.reset();
        check(!e.spawned && e.accelX < 0, "patrol reset");

        setup();
        Tiles.level = 4;
        player.x = 15 * Tiles.SIZE;
        Controls.keyPressed(KeyCode.A);
        Controls.keyPressed(KeyCode.L);
        step();
        step();
        double x = player.x;
        step();
        check(player.x < x, "knight to pawn");
    }

    static void smokeLevel() throws IOException {
        core.Main.CANVAS_WIDTH = 1920;
        core.Main.CANVAS_HEIGHT = 1080;
        var camera = new render.Camera(1920,1080);
        camera.reset(player);
        var gc = new javafx.scene.canvas.Canvas(960,540).getGraphicsContext2D();
        var removed = new ArrayList<PhysicsObject>();
        for (int i = 0; i < 60 && !player.isDead(); i++) {
            camera.update(player,1,1.0/60);
            step();
            for (var o : objects) {
                o.savePreviousState();
                o.fixedUpdate(objects);
            }
            removed.clear();
            Contacts.resolve(player,objects,removed);
            objects.removeAll(removed);
        }
        render.TileRenderer.render(gc,player.x - 480,player.y - 270);
        for (var o : objects) {
            o.draw(gc,camera.getX(),camera.getY(),0.5);
            o.drawBounds(gc,camera.getX(),camera.getY(),0.5);
        }
        player.draw(gc,camera.getX(),camera.getY(),0.5);
        player.drawBounds(gc,camera.getX(),camera.getY(),0.5);
        check(Double.isFinite(player.y) && !player.isDead(), "spawn " + Tiles.level);
    }

    static void transitions() throws IOException {
        // Simulate crossing an exit without starting the music player.
        for (boolean death : new boolean[]{false, true}) {
            setup();
            Tiles.grid[5][15] = 9;
            Tiles.theme = 1;
            Tiles.grid[1][1] = 17;
            Store.saveLevel(1,objects,true);
            try (var in = new DataInputStream(Files.newInputStream(Path.of("level2.bin")))) {
                Store.read(in,2,player,objects,false);
            }
            int count = objects.size();
            objects.clear();
            if (death) {
                player.death(objects,new ArrayList<>());
                for (int i = 0; i < 45; i++) player.playDead(objects);
            } else {
                Controls.keyPressed(KeyCode.DIGIT0);
                Editor.keyCheck(player,objects);
            }
            check(Editor.editMode && !player.isDead() && Tiles.level == 2 && objects.size() == count,
                    death ? "death after exit" : "editor after exit");
            Tiles.theme = 1;
            Store.loadLevel(1,player,objects,true);
            check(Tiles.level == 1 && Tiles.grid[1][1] == 17, "retain source edits");
        }
    }

    static void pacing() {
        setup();
        var camera = new render.Camera(960,540);
        var clock = new core.FixedStep();
        Controls.keyPressed(KeyCode.D);
        Controls.keyPressed(KeyCode.J);
        double worst = 0;
        for (int i = 0; i < 180; i++) {
            double elapsed = 1.0/60;
            if (i >= 80) elapsed += (i % 2 == 0 ? 0.008 : -0.008);
            if (i == 140) elapsed = 0.2;
            double before = camera.getX();
            double alpha = clock.advance(elapsed, PhysicsChecks::step);
            camera.update(player,alpha,clock.frameSeconds());
            if (i >= 80) {
                double travel = (camera.getX() - before) / player.maxSpeedX;
                worst = Math.max(worst, Math.abs(travel - 1));
            }
        }
        System.out.printf("Peak camera step error %.2f%%%n", worst * 100);
        check(worst < 0.15, "camera pacing");
    }

    static void levels() throws IOException {
        setup();
        for (int n = 0; n <= 5; n++) {
            try (var in = new DataInputStream(Files.newInputStream(Path.of("level" + n + ".bin")))) {
                Store.read(in, n, player, objects, false);
            }
            check(Tiles.grid[player.tileX][player.tileY] == 9, "existing spawn " + n);
            if (n >= 1 && n <= 4) smokeLevel();
        }
        Tiles.WIDTH = 272;
        Tiles.grid = new int[272][Tiles.HEIGHT];
        Tiles.grid[5][12] = 9;
        objects.clear();
        for (int x : new int[]{255,256,271}) objects.add(ObjectFactory.createObject(2,x,12,0));
        Path file = Files.createTempFile("short-bros-test", ".bin");
        try {
            Store.save(file, 3, objects);
            byte[] saved = Files.readAllBytes(file);
            objects.clear();
            try (var in = new DataInputStream(Files.newInputStream(file))) {
                Store.read(in,3,player,objects,false);
            }
            check(objects.size() == 3 && objects.get(0).tileX == 255 && objects.get(1).tileX == 256
                    && objects.get(2).tileX == 271, "wide coordinate round trip");
            int[][] before = Tiles.grid;
            try (var in = new DataInputStream(new ByteArrayInputStream(saved,0,saved.length-1))) {
                Store.read(in,2,player,objects,false);
                throw new AssertionError("accepted truncated file");
            } catch (EOFException expected) {
                check(Tiles.grid == before && Tiles.level == 3 && objects.size() == 3, "partial load");
            }
            Tiles.grid[5][12] = 0;
            try {
                Store.save(file,3,objects);
                throw new AssertionError("accepted missing spawn");
            } catch (IOException expected) {
                check(Arrays.equals(saved, Files.readAllBytes(file)), "previous save preserved");
            }
            Tiles.grid[5][12] = 9;
            Store.saveLevel(3,objects,true);
            objects.clear();
            Store.loadLevel(3,player,objects,true);
            check(objects.size() == 3, "playtest restore");
        } finally {
            Files.deleteIfExists(file);
        }
    }

    public static void main(String[] args) throws IOException {
        Platform.startup(() -> {});
        try {
            baseline(0,1,28,2.369791667,5.5);
            baseline(0,30,43,5.023958333,5.5);
            baseline(60,30,43,5.023958333,27.421875);
            for (int fps : new int[]{30,60,144}) {
                setup();
                Controls.keyPressed(KeyCode.D);
                Controls.keyPressed(KeyCode.J);
                var clock = new core.FixedStep();
                for (int i = 0; i < fps; i++) clock.advance(1.0/fps, PhysicsChecks::step);
                near(player.x/Tiles.SIZE, 27.419921875 - 43 * 35.0/128, "clock " + fps);
            }
            terrain();
            contacts();
            levels();
            pacing();
            transitions();
            System.out.println("Physics and level checks passed");
        } finally {
            Platform.exit();
        }
    }
}
