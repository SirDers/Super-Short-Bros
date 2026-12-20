package game;

import game.state.Editor;
import input.Controls;
import render.Camera;
import world.Tiles;

import java.io.IOException;
import java.util.ArrayList;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;

public class Player extends PhysicsObject {

	private enum Piece { PAWN, KNIGHT, BISHOP, ROOK, QUEEN }
    private Piece piece = Piece.PAWN;
    private int abCoolDown;
    private int specialDirX, specialDirY;

    // Preserve the original launch tick plus eight held ticks.
    private static final int HOLD_TICKS = 8;
    private static final int BUFFER_TICKS = 8;
    private int jumpBuffer, jumping;

    // Death
    private boolean dead = false;
    private double deadFrames = 0;

    private static final String ART = "file:resources/images/";
    private static final String PLAYER = ART + "objects/player/";
    private final Image[] walk = frames("walk");
    private final Image[] run = frames("run");
    private final Image turn = new Image(PLAYER + "turn.png");
    private final Image jump = new Image(PLAYER + "jump.png");
    private final Image runjump = new Image(PLAYER + "run-jump.png");
    private final Image death = new Image(PLAYER + "dead.png");
    private final Image[] pieces = java.util.Arrays.stream(Piece.values())
            .map(piece -> new Image(ART + piece.name().toLowerCase(java.util.Locale.ROOT) + ".png"))
            .toArray(Image[]::new);

    private static Image[] frames(String name) {
        Image[] frames = new Image[4];
        for (int i = 0; i < frames.length; i++) frames[i] = new Image(PLAYER + name + (i + 1) + ".png");
        return frames;
    }

    // Setup camera
	private Camera camera;

    public Player(int tileX, int tileY) {
        this(tileX, tileY, 0.75, 1.75, 0.75/128, 637.0/1920, 35.0/128, 7.0/16);
    }

    public Player(int tileX, int tileY, double WIDTH, double HEIGHT, double ACCELERATION_X, double ACCELERATION_Y,
				  double MAX_SPEED_X, double MAX_SPEED_Y) {
        super(tileX, tileY, WIDTH, HEIGHT, ACCELERATION_X, ACCELERATION_Y, MAX_SPEED_X, MAX_SPEED_Y);
	}

    @Override
    public int getType() {
        return 0;
    }

    @Override
    protected void loadImages() {

    }

	public void start(Camera camera) {
		this.camera = camera;
	}

    @Override
    public void setSpawn(int tileX, int tileY) {
        super.setSpawn(tileX, tileY);

        double spawnYoffset = height/2 - Tiles.SIZE;
        this.spawnY = tileY*Tiles.SIZE - spawnYoffset - TINY;
    }

    @Override
    public void draw(GraphicsContext gc, double cameraX, double cameraY, double alpha) {
        double center = prevX + (x - prevX) * alpha - cameraX;
        double feet = prevY + (y - prevY) * alpha + height / 2 - cameraY;
        double size = Tiles.SIZE * 2.5;
        double signedWidth = dead || Editor.editMode || isFacingRight ? size : -size;
        gc.drawImage(currentFrame(), center - signedWidth / 2,
                feet - Tiles.SIZE * 1.75 - size / 5.25, signedWidth, size);
    }

    private Image currentFrame() {
        if (dead) return death;
        if (Editor.editMode) return walk[0];
        if (Tiles.level == 4) return pieces[piece.ordinal()];
        boolean running = action == Action.RUN;
        if (falling > 1) return running ? runjump : jump;
        if (action == Action.TURN) return turn;
        Image[] clip = running ? run : walk;
        return clip[(int) spriteFrame % clip.length];
    }

    @Override
    public void fixedUpdate(ArrayList<PhysicsObject> objects) {
        if (Editor.editMode) {
            moveEditMode();
        }
        else {
            if (Controls.xAxis() != 0) isFacingRight = Controls.xAxis() > 0;
            changeState();
            if (abCoolDown == 0) {
                speedX();
                speedY();
            }
            if (piece != Piece.PAWN) specialMove();
            moveX();
            moveY();
            changeState();
        }
    }

    private void changeState() {
        // Keep the 1080p layout (54 pixels per tile) on other displays.
        double position = x / Tiles.SIZE;
        Piece next = Tiles.level != 4 || position < 800.0 / 54 ? Piece.PAWN
                : position < 2040.0 / 54 ? Piece.KNIGHT
                : position < 4230.0 / 54 ? Piece.BISHOP
                : position < 6100.0 / 54 ? Piece.ROOK : Piece.QUEEN;
        if (next != piece && abCoolDown > 0) {
            abCoolDown = 0;
            speedX = speedY = 0;
        }
        piece = next;
    }

    public void playDead(ArrayList<PhysicsObject> objects) {
		if (deadFrames == 0) speedY = -accelY*1.5;

		deadFrames += 1;
		if (!Editor.isDevMode()) {
			if (deadFrames >= 180) {
				try {
					dead = false;
					deadFrames = 0;
					reset();
					Store.loadLevel(Tiles.level, this, objects, false);
				} catch (IOException e) {
					e.printStackTrace();
				}
			} else if (deadFrames >= 20) {
				if (speedY < 21) {
					speedY += 1.5;
				}
				y += speedY;
			}
		} else {
			if (deadFrames >= 45) {
				try {
					dead = false;
					deadFrames = 0;
					Store.loadLevel(Tiles.level, this, objects, true);
					Editor.editMode = true;
				} catch (IOException e) {
					e.printStackTrace();
				}
			} else if (deadFrames >= 20) {
				if (speedY < 21) {
					speedY += 1.5;
				}
				y += speedY;
			}
		}

	}

    @Override
    protected void speedX() {
        action = Action.WALK;
        int direction = Controls.xAxis();
        curMaxSpeed = Controls.run() ? maxSpeedX : maxSpeedX * 0.4;
        if (direction == 0 || direction * speedX > curMaxSpeed) {
            if (falling < 4) {
                double target = direction * curMaxSpeed;
                speedX += Math.copySign(Math.min(accelX, Math.abs(target - speedX)), target - speedX);
                if (speedX == 0) spriteFrame = 0;
            }
        } else {
            boolean turning = direction * speedX < 0;
            if (turning) action = Action.TURN;
            speedX = direction * Math.min(curMaxSpeed,
                    direction * speedX + accelX * (turning ? 3 : 1));
            if (Controls.run() && Math.abs(speedX) == maxSpeedX) action = Action.RUN;
        }

        // Speed of walk animation
        frameSpeed = Math.abs(speedX) / 24;
        if (frameSpeed < 0.1)
            frameSpeed = 0.1;
        spriteFrame += frameSpeed;
    }

    @Override
	protected void speedY() {
        super.speedY();

        if (Controls.isPressed(KeyCode.K)) jumpBuffer = BUFFER_TICKS + 1;
        boolean launch = jumpBuffer > 0 && falling < 4;
        if (launch) {
            jumpBuffer = 0;
            jumping = HOLD_TICKS;
            speedY = -accelY;
        } else {
            if (jumpBuffer > 0) jumpBuffer--;
            if (Controls.jump() && jumping > 0) {
                jumping--;
                speedY = -accelY;
            } else {
                jumping = 0;
            }
        }
    }

    protected void specialMove() {
        if (abCoolDown <= 0) {
            if (Controls.isPressed(KeyCode.L)) {
                abCoolDown = 10;
                jumping = jumpBuffer = 0;
                speedX = 0;
                speedY = 0;
                specialDirX = Controls.xAxis();
                specialDirY = Controls.yAxis();
            }
            return;
        }

        if (piece == Piece.KNIGHT) {
            speedX = specialDirX * 2 * maxSpeedX;
            speedY = 0;
        }
        if (piece == Piece.BISHOP) {
            if (specialDirX == 0)
                specialDirX = isFacingRight ? 1 : -1;
            if (specialDirY == 0)
                specialDirY = -1;
            speedX = specialDirX * 2 * maxSpeedX;
            speedY = specialDirY * 2 * maxSpeedX;
        }
        if (piece == Piece.ROOK) {
            if (specialDirX != 0)
                speedX = specialDirX * 2 * maxSpeedX;
            else
                speedY = specialDirY * 2 * maxSpeedX;
        }
        if (piece == Piece.QUEEN) {
            speedX = specialDirX * 2 * maxSpeedX;
            speedY = specialDirY * 2 * maxSpeedX;
        }

        abCoolDown--;
        if (abCoolDown <= 0) {
            speedX = 0;
            speedY = 0;
            jumping = 0;
        }
    }

    @Override
    protected void death(ArrayList<PhysicsObject> objects, ArrayList<PhysicsObject> toRemove) {
        if (y > (Tiles.HEIGHT + 2)*Tiles.SIZE) {
            dead = true;
        } else {
            speedY = -20;
            dead = true;
        }
    }

    @Override
    protected void reset() {
        super.reset();
        if (camera != null) camera.reset(this);
        jumping = jumpBuffer = abCoolDown = specialDirX = specialDirY = 0;
        piece = Piece.PAWN;
        dead = false;
        deadFrames = 0;
    }

    private void moveEditMode() {
        speedX = 7 * (Controls.run() ? 3 : 1) * Controls.xAxis();
        speedY = 7 * (Controls.run() ? 3 : 1) * Controls.yAxis();
        x += speedX;
        y += speedY;

        if (x > Tiles.WIDTH * Tiles.SIZE - width/2) {
            x = Tiles.WIDTH * Tiles.SIZE - width/2;
        }
        if (x < width/2) {
            x = width/2;
        }
        if (y > Tiles.HEIGHT * Tiles.SIZE - height/2) {
            y = Tiles.HEIGHT * Tiles.SIZE - height/2;
        }
        if (y < height/2) {
            y = height/2;
        }
    }

    @Override
    protected void onTileColYUp() {
		jumping = 0;
	}

    @Override
    protected void onTileContact(int tile) {
        if (tile >= 25 && tile <= 28) dead = true;
    }

    void bounce(double surface) {
        y = surface - height / 2;
        speedY = -accelY;
        falling = 4;
        jumping = HOLD_TICKS;
        jumpBuffer = 0;
    }

    public boolean isDead() {
		return dead;
	}
}
