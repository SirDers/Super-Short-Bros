package game;

import java.util.ArrayList;

/** One contact pass after every body has integrated the same tick. */
public final class Contacts {
    private Contacts() {}

    public static void resolve(Player player, ArrayList<PhysicsObject> objects,
                               ArrayList<PhysicsObject> removed) {
        player.sensor(objects, removed);
        Stella exit = null;
        double surface = Double.POSITIVE_INFINITY;
        for (PhysicsObject body : objects) {
            if (!body.spawned) continue;
            body.sensor(objects, removed);
            if (!body.collisionOn || removed.contains(body)) continue;
            if (body instanceof Stella star) {
                if (overlaps(player, star)) exit = star;
            } else if (body.stompable && crossedTop(player, body)) {
                surface = Math.min(surface, body.y - body.height / 2);
            } else if (overlaps(player, body)) {
                player.death(objects, removed);
            }
        }

        // Lethal contact wins over a bounce, then an exit. Defer loading
        // until no iterator is using the old level's objects.
        if (!player.isDead() && Double.isFinite(surface)) {
            for (PhysicsObject body : objects) {
                if (body.spawned && body.collisionOn && body.stompable && crossedTop(player, body)) {
                    body.death(objects, removed);
                }
            }
            player.bounce(surface);
        } else if (!player.isDead() && exit != null) {
            exit.nextLevel(objects, player);
            return;
        }

        for (int i = 0; i < objects.size(); i++) {
            if (!(objects.get(i) instanceof Enemy a) || !a.spawned || !a.collisionOn) continue;
            for (int j = i + 1; j < objects.size(); j++) {
                if (objects.get(j) instanceof Enemy b && b.spawned && b.collisionOn && overlaps(a, b)) {
                    separate(a, b);
                }
            }
        }
    }

    private static boolean overlaps(PhysicsObject a, PhysicsObject b) {
        return Math.abs(a.x - b.x) < (a.width + b.width) / 2
            && Math.abs(a.y - b.y) < (a.height + b.height) / 2;
    }

    private static boolean crossedTop(PhysicsObject a, PhysicsObject b) {
        double gap = b.prevY - a.prevY - (a.height + b.height) / 2;
        double closing = (a.y - a.prevY) - (b.y - b.prevY);
        if (gap < -PhysicsObject.TINY || closing <= 0 || closing < gap) return false;
        double t = Math.max(0, gap / closing);
        double dx = (a.prevX - b.prevX) * (1 - t) + (a.x - b.x) * t;
        return Math.abs(dx) < (a.width + b.width) / 2;
    }

    private static void separate(Enemy a, Enemy b) {
        double depthX = (a.width + b.width) / 2 - Math.abs(a.x - b.x);
        double depthY = (a.height + b.height) / 2 - Math.abs(a.y - b.y);
        if (depthY < depthX) {
            Enemy upper = a.y < b.y ? a : b;
            Enemy lower = upper == a ? b : a;
            if (upper.speedY >= lower.speedY) {
                upper.sweepAxis(false, -depthY);
                upper.speedY = lower.speedY;
                upper.falling = 0;
            }
        } else {
            Enemy left = a.x < b.x ? a : b;
            Enemy right = left == a ? b : a;
            double oldLeft = left.x;
            left.sweepAxis(true, -depthX / 2);
            double oldRight = right.x;
            double shift = depthX - (oldLeft - left.x);
            if (shift > 0 && right.sweepAxis(true, shift)) {
                double remainder = shift - (right.x - oldRight);
                if (remainder > PhysicsObject.TINY) left.sweepAxis(true, -remainder);
            }
            left.accelX = -Math.abs(left.accelX);
            right.accelX = Math.abs(right.accelX);
        }
    }
}
