package game;

import game.state.Editor;
import render.Camera;
import core.Main;
import world.Tiles;

import java.util.ArrayList;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;

public abstract class PhysicsObject {

	// Physics variables
	public static final double TINY = 0.000001 * Tiles.SIZE / 32;
	protected static final double GRAVITY = 1.0/40;

	protected double MAX_SPEED_X = 21.0/64;
	protected double MAX_SPEED_Y = 7.0/16;
	protected double ACCELERATION_X = 1.0/128;
	protected double ACCELERATION_Y = 637.0/1920;
	protected double WIDTH = 0.75;
	protected double HEIGHT = 0.75;

	protected double maxSpeedX = MAX_SPEED_X * Tiles.SIZE;
	protected double maxSpeedY = MAX_SPEED_Y * Tiles.SIZE;
	protected double accelX = ACCELERATION_X * Tiles.SIZE;
	protected double accelY = ACCELERATION_Y * Tiles.SIZE;
	protected double height = HEIGHT * Tiles.SIZE;
	protected double width = WIDTH * Tiles.SIZE;
	protected double gravity = GRAVITY * Tiles.SIZE;

    protected double x;
    protected double y;
    protected double speedX;
    protected double speedY;
    protected double curMaxSpeed = maxSpeedX;
    protected int falling;

    // Spawn position
    protected int tileX;
    protected int tileY;
    protected double spawnX;
    protected double spawnY;

    // Animation
    protected enum Action { WALK, RUN, TURN }
    protected Action action = Action.WALK;
    protected boolean isFacingRight = true;
    protected double spriteFrame = 0;
    protected double frameSpeed = 0.2;

    // Collision
    protected double prevX;
    protected double prevY;
    protected boolean collisionOn = true;
    protected boolean stompable = false;

    // Spawned
    protected boolean spawned = false;
    protected int frames = 0;

    // Property
    protected int property;

    // Load images
    protected ArrayList<Image> images = new ArrayList<Image>();

    // Constructors

    public PhysicsObject(int tileX, int tileY) {
        this(tileX, tileY, 0.75, 0.75);
    }

    public PhysicsObject(int tileX, int tileY, double width, double height) {
        setSize(width, height);
        setSpawn(tileX, tileY);
        reset();
        loadImages();
    }

    // With size, speed, and acceleration
    public PhysicsObject(int tileX, int tileY, double WIDTH, double HEIGHT, double ACCELERATION_X, double ACCELERATION_Y, double MAX_SPEED_X, double MAX_SPEED_Y) {
        this(tileX, tileY, WIDTH, HEIGHT);
        setAccel(ACCELERATION_X, ACCELERATION_Y);
        setMaxSpeed(MAX_SPEED_X, MAX_SPEED_Y);
	}

    // With property
    public PhysicsObject(int tileX, int tileY, int property) {
        this(tileX, tileY);
        this.property = property;
	}

    // With size, and property
    public PhysicsObject(int tileX, int tileY, double WIDTH, double HEIGHT, int property) {
        this(tileX, tileY, WIDTH, HEIGHT);
        this.property = property;
	}

    // With size, speed, acceleration, and property
    public PhysicsObject(int tileX, int tileY, double WIDTH, double HEIGHT, double ACCELERATION_X, double ACCELERATION_Y, double MAX_SPEED_X, double MAX_SPEED_Y, int property) {
        this(tileX, tileY, WIDTH, HEIGHT, ACCELERATION_X, ACCELERATION_Y, MAX_SPEED_X, MAX_SPEED_Y);
        this.property = property;
	}

    public void setSpawn(int tileX, int tileY) {
        double spawnXoffset = Tiles.SIZE/2.0;
        double spawnYoffset = Tiles.SIZE/2.0;
        this.tileX = tileX;
        this.tileY = tileY;
        this.spawnX = tileX*Tiles.SIZE + spawnXoffset;
        this.spawnY = tileY*Tiles.SIZE + spawnYoffset - TINY;
    }

    protected void setSize(double WIDTH, double HEIGHT) {
        this.WIDTH = WIDTH;
        this.HEIGHT = HEIGHT;
        this.width = WIDTH * Tiles.SIZE;
        this.height = HEIGHT * Tiles.SIZE;
    }

    protected void setAccel(double ACCELERATION_X, double ACCELERATION_Y) {
        this.ACCELERATION_X = ACCELERATION_X;
        this.ACCELERATION_Y = ACCELERATION_Y;
        this.accelX = ACCELERATION_X * Tiles.SIZE;
        this.accelY = ACCELERATION_Y * Tiles.SIZE;
    }

    protected void setMaxSpeed(double MAX_SPEED_X, double MAX_SPEED_Y) {
        this.MAX_SPEED_X = MAX_SPEED_X;
        this.MAX_SPEED_Y = MAX_SPEED_Y;
        this.maxSpeedX = MAX_SPEED_X * Tiles.SIZE;
        this.maxSpeedY = MAX_SPEED_Y * Tiles.SIZE;
    }

    protected abstract void loadImages();

    public abstract int getType();

	public void fixedUpdate(ArrayList<PhysicsObject> objects) {
		// Spawn object when it's in spawnBounds
		boolean xSpawnBounds = (x - width/2 > Camera.x + Tiles.SIZE*2 + Main.CANVAS_WIDTH) || (x + width/2 < Camera.x);
		boolean ySpawnBounds = (y - height/2 > Camera.y + Tiles.SIZE*2 + Main.CANVAS_HEIGHT) || (y + height/2 < Camera.y);
		boolean outOfSpawnBounds = xSpawnBounds || ySpawnBounds;

		if (!spawned && outOfSpawnBounds && !Editor.editMode) {
			x = spawnX;
			y = spawnY;
			savePreviousState();
			return;
		}
		spawned = true;
		frames += 1;

		// Reset object if it leaves bounding area
		boolean xBounds = (x > Camera.x + 1.5*Main.CANVAS_WIDTH) || (x < Camera.x - 1.5* Main.CANVAS_WIDTH);
		boolean yBounds = (y > Camera.y + 2*Main.CANVAS_HEIGHT) || (y < Camera.y - 2*Main.CANVAS_HEIGHT);
		boolean outOfBounds = xBounds || yBounds;

		// If spawn is on screen, dont' reset
		boolean spawnXBounds = (spawnX - width/2 > Camera.x + Main.CANVAS_WIDTH) || (spawnX + width/2 < Camera.x);
		boolean spawnYBounds = (spawnY - height/2 > Camera.y + Main.CANVAS_HEIGHT) || (spawnY + height/2 < Camera.y);
		boolean spawnOutOfBounds = spawnXBounds || spawnYBounds;

		if (Editor.editMode || (outOfBounds && spawnOutOfBounds)) {
			reset();
			return;
		}

		speedX();
        speedY();

        moveX();
        moveY();
	}

    // Physics:
	protected void speedX() {
		// Do nothing
	}

	protected void speedY() {
		// Apply gravity
		speedY += gravity;
        if (speedY > maxSpeedY) {
            speedY = maxSpeedY;
        }
	}

	protected void moveX() {
        if (speedX != 0 && sweepAxis(true, speedX)) {
            speedX = 0;
            onTileColX();
        }
    }

    protected void moveY() {
        falling++;
        if (speedY != 0 && sweepAxis(false, speedY)) {
            if (speedY > 0) {
                falling = 0;
            } else {
                onTileColYUp();
            }
            speedY = 0;
        }
    }

    // Scan the entire leading edge, nearest column or row first. A flush
    // perpendicular face is excluded so a floor never acts as a wall.
    final boolean sweepAxis(boolean horizontal, double distance) {
        int direction = distance > 0 ? 1 : -1;
        double radius = (horizontal ? width : height) / 2;
        double edge = (horizontal ? x : y) + direction * radius;
        double cross = horizontal ? y : x;
        double half = (horizontal ? height : width) / 2;
        int low = cell(cross - half + TINY);
        int high = cell(cross + half - TINY);
        int first = cell(edge + direction * TINY);
        int last = cell(edge + distance + direction * TINY);
        for (int axis = first; axis != last + direction; axis += direction) {
            boolean blocked = false;
            for (int side = low; side <= high; side++) {
                int tile = horizontal ? Tiles.at(axis, side) : Tiles.at(side, axis);
                if (tile == 0 || tile == 9 || tile == 38) continue;
                blocked = true;
                onTileContact(tile);
            }
            if (blocked) {
                double face = (axis + (direction < 0 ? 1 : 0)) * (double) Tiles.SIZE;
                double center = face - direction * radius;
                if (horizontal) x = center;
                else y = center;
                return true;
            }
        }
        if (horizontal) x += distance;
        else y += distance;
        return false;
    }

    private static int cell(double position) {
        return (int) Math.floor(position / Tiles.SIZE);
    }

    protected void onTileContact(int tile) {}
    protected void onTileColX() {}
    protected void onTileColYUp() {}

    public void sensor(ArrayList<PhysicsObject> objects, ArrayList<PhysicsObject> toRemove) {
        if (y > (Tiles.HEIGHT + 2) * Tiles.SIZE) death(objects, toRemove);
    }

    protected void death(ArrayList<PhysicsObject> objects, ArrayList<PhysicsObject> toRemove) {
        toRemove.add(this);
    }

    protected void reset() {
        x = spawnX;
        y = spawnY;
		savePreviousState();
        speedX = 0;
        speedY = 0;
        curMaxSpeed = maxSpeedX;
        falling = 0;
        action = Action.WALK;
        isFacingRight = true;
        spriteFrame = 0;
        frameSpeed = 0.2;
        frames = 0;
        spawned = false;
        collisionOn = true;
        accelX = ACCELERATION_X * Tiles.SIZE;
    }

	// Save previous states
	public void savePreviousState() {
		prevX = x;
		prevY = y;
	}

	public double getX() { return x; }
	public double getY() { return y; }
	public double getPrevX() { return prevX; }
	public double getPrevY() { return prevY; }
	public double getWidth() { return width; }
	public double getHeight() { return height; }
	public double getSpawnX() { return spawnX; }
	public double getSpawnY() { return spawnY; }
	public int getTileX() { return tileX; }
	public int getTileY() { return tileY; }

    public boolean visible() { return Editor.editMode || spawned; }

    public void drawBounds(GraphicsContext gc, double cameraX, double cameraY, double alpha) {
        double left = prevX + (x - prevX) * alpha - width / 2 - cameraX;
        double top = prevY + (y - prevY) * alpha - height / 2 - cameraY;
        gc.setStroke(getType() == 0 ? javafx.scene.paint.Color.CYAN
                : getType() == 1 ? javafx.scene.paint.Color.LIME : javafx.scene.paint.Color.ORANGERED);
        gc.strokeRect(left, top, width, height);
    }

    // Visuals:
    public void draw(GraphicsContext gc, double cameraX, double cameraY, double alpha) {
		double renderX = prevX * (1 - alpha) + x * alpha;
		double renderY = prevY * (1 - alpha) + y * alpha;

		double drawX = renderX - width/2 - cameraX;
        double drawY = renderY - height/2 - cameraY;
        int frameCount = Math.min(4, images.size());

        // Animation
        if (isFacingRight) {
            animate(gc, frameCount, width, drawX, drawY, 1);
        } else {
            animate(gc, frameCount, width, drawX, drawY, -1);
        }
    }

    protected void animate(GraphicsContext gc, int frameCount, double factor, double drawX, double drawY, int flip) {
        int temp = ( ((int) spriteFrame) % frameCount );
        double scaleToWidth = images.get(temp).getWidth()/64;
        double scaleToHeight = images.get(temp).getHeight()/64;

        gc.drawImage(images.get(temp), drawX + Tiles.SIZE*(1 - scaleToWidth)/2, drawY + Tiles.SIZE*(1 - scaleToHeight)/2, flip*factor*scaleToWidth, factor*scaleToHeight);

    }
}
