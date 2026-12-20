package game;

import world.Tiles;
import java.io.*;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import static java.nio.file.StandardCopyOption.*;

public final class Store {
    private static final int MAGIC = 19879;
    private static final int MAX_CELLS = 16_000_000;

    // An exit can change the active level during a playtest. Never restore
    // the previous level's editor state over the destination.
    private static final Map<Integer, byte[]> snapshots = new HashMap<>();

    public static void saveLevel(int num, ArrayList<PhysicsObject> objects, boolean backup) throws IOException {
        if (backup) {
            var bytes = new ByteArrayOutputStream();
            try (var out = new DataOutputStream(bytes)) {
                write(out, num, objects);
            }
            snapshots.put(num, bytes.toByteArray());
            return;
        }
        save(Path.of("level" + num + ".bin").toAbsolutePath(), num, objects);
    }

    static void save(Path target, int num, ArrayList<PhysicsObject> objects) throws IOException {
        Path temp = Files.createTempFile(target.getParent(), "level", ".tmp");
        try {
            try (var out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(temp)))) {
                write(out, num, objects);
            }
            try {
                Files.move(temp, target, ATOMIC_MOVE, REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temp, target, REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private static void write(DataOutputStream out, int num, ArrayList<PhysicsObject> objects) throws IOException {
        validateHeader(Tiles.WIDTH, Tiles.HEIGHT, Tiles.theme);
        // Keep saves usable by earlier releases whenever all fields fit.
        boolean wide = objects.stream().anyMatch(o -> o.tileX > 255 || o.tileY > 255
                || (o instanceof Stella && o.property != num + 1));
        out.writeInt(MAGIC);
        out.writeInt(wide ? 3 : 2);
        out.writeInt(Tiles.WIDTH);
        out.writeInt(Tiles.HEIGHT);
        out.writeInt(Tiles.theme);
        int spawns = 0;
        for (int[] column : Tiles.grid) {
            for (int start = 0; start < column.length;) {
                int value = column[start];
                int end = start + 1;
                while (end < column.length && column[end] == value) end++;
                if (value == 9) spawns += end - start;
                out.writeInt(value);
                out.writeInt(end - start);
                start = end;
            }
        }
        if (spawns != 1) throw new IOException("Place exactly one spawn before saving");
        if (wide) out.writeInt(objects.size());
        for (PhysicsObject o : objects) {
            validateObject(o.getType(), o.tileX, o.tileY, Tiles.WIDTH, Tiles.HEIGHT);
            out.writeByte(o.getType());
            if (wide) {
                out.writeInt(o.tileX);
                out.writeInt(o.tileY);
                out.writeInt(o.property);
            } else {
                out.writeByte(o.tileX);
                out.writeByte(o.tileY);
            }
        }
    }

    private static void validateHeader(int width, int height, int theme) throws IOException {
        if (width <= 0 || height <= 0 || (long) width * height > MAX_CELLS || theme < 1 || theme > 4)
            throw new IOException("Invalid map dimensions or theme");
    }

    private static void validateObject(int type, int x, int y, int width, int height) throws IOException {
        if (type < 1 || type > 5 || x < 0 || y < 0 || x >= width || y >= height)
            throw new IOException("Invalid object " + type + " at " + x + ", " + y);
    }

    public static void loadLevel(int num, Player player, ArrayList<PhysicsObject> objects,
                                 boolean backup) throws IOException {
        int oldTheme = Tiles.theme;
        byte[] snapshot = backup ? snapshots.get(num) : null;
        if (snapshot != null) {
            try (var in = new DataInputStream(new ByteArrayInputStream(snapshot))) {
                read(in, num, player, objects, true);
            }
            snapshots.remove(num);
            if (oldTheme != Tiles.theme) Music.setMusic(Tiles.theme);
            return;
        }
        Path path = Path.of("level" + num + ".bin");
        if (Files.notExists(path)) {
            Tiles.level = num;
            Tiles.theme = 1;
            Tiles.genNew(player, objects);
            player.reset();
            saveLevel(num, objects, false);
        } else {
            try (var in = new DataInputStream(new BufferedInputStream(Files.newInputStream(path)))) {
                read(in, num, player, objects, backup);
            }
        }
        if (oldTheme != 0 && oldTheme != Tiles.theme) Music.setMusic(Tiles.theme);
    }

    // Decode into temporary state. A truncated or invalid record must leave
    // the active level, player and object list untouched.
    static void read(DataInputStream in, int num, Player player, ArrayList<PhysicsObject> objects,
                     boolean backup) throws IOException {
        int first = in.readInt();
        int version = first == MAGIC ? in.readInt() : 1;
        if (first == MAGIC && version != 2 && version != 3) throw new IOException("Unknown level version");
        int width = version == 1 ? first : in.readInt();
        int height = in.readInt();
        int theme = version == 1 ? (num == 3 ? 2 : num == 4 ? 4 : 1) : in.readInt();
        validateHeader(width, height, theme);
        int[][] grid = new int[width][height];
        int spawn = -1;
        for (int cell = 0; cell < width * height;) {
            int tile = in.readInt();
            int count = in.readInt();
            if (tile < 0 || tile > 38 || count <= 0 || count > width * height - cell)
                throw new IOException("Invalid tile run");
            if (tile == 9) {
                if (spawn >= 0 || count != 1) throw new IOException("Duplicate spawn");
                spawn = cell;
            }
            for (int i = 0; i < count; i++, cell++) grid[cell / height][cell % height] = tile;
        }
        if (spawn < 0) throw new IOException("Missing spawn");
        var loaded = new ArrayList<PhysicsObject>();
        boolean wide = version == 3;
        int size = wide ? in.readInt() : 0;
        if (size < 0 || size > width * height) throw new IOException("Invalid object count");
        while (!wide || loaded.size() < size) {
            int type = in.read();
            if (!wide && type == -1) break;
            int x = wide ? in.readInt() : in.readUnsignedByte();
            int y = wide ? in.readInt() : in.readUnsignedByte();
            int destination = wide ? in.readInt() : num + 1;
            validateObject(type, x, y, width, height);
            loaded.add(ObjectFactory.createObject(type, x, y, destination));
        }
        if (wide && in.read() != -1) throw new IOException("Unexpected trailing data");

        Tiles.level = num;
        Tiles.WIDTH = width;
        Tiles.HEIGHT = height;
        Tiles.theme = theme;
        Tiles.grid = grid;
        objects.clear();
        objects.addAll(loaded);
        player.setSpawn(spawn / height, spawn % height);
        if (!backup) player.reset();
    }
}
