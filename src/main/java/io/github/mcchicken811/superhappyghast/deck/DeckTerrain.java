package io.github.mcchicken811.superhappyghast.deck;

import io.github.mcchicken811.superhappyghast.GhastFrame;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaterniond;

import java.util.ArrayList;
import java.util.List;

/**
 * Stops a moving ghast when its blocks meet the world's, as vanilla stops its body, sliding along the other axes.
 *
 * <p>Turning is never stopped, so a block can end up inside terrain. While it is in deep, it stops nothing, and the
 * ghast can always move out.
 */
public final class DeckTerrain {
    // Blocks that turned into a wall by less than this still stop at it. Deeper ones count as stuck.
    private static final double SKIN = 0.2;
    // Below this share of the way a ghast wants to go, stuck blocks let go of it.
    private static final double HELD = 0.25;
    private static final double NOTHING = 1.0E-12;

    private DeckTerrain() {}

    private record Contact(AABB box, List<AABB> terrain) {}

    /**
     * Shortens a ghast's move so that its blocks stop at the world's.
     *
     * @param ghast the ghast
     * @param movement how far its body can move
     * @return how far all of it can move
     */
    public static Vec3 stop(HappyGhast ghast, Vec3 movement) {
        // A pilot's client already did this. The server sees the ghast turned a little differently, and pulling it
        // back would jolt them.
        if (movement.lengthSqr() < NOTHING || DeckBlocks.of(ghast).bounds() == null
                || !ghast.level().isClientSide() && ghast.getControllingPassenger() instanceof Player) {
            return movement;
        }
        List<Contact> contacts = new ArrayList<>();
        boolean stuck = false;
        for (AABB box : boxes(ghast)) {
            List<AABB> terrain = new ArrayList<>();
            for (VoxelShape shape : ghast.level().getBlockCollisions(ghast, box.expandTowards(movement))) {
                terrain.addAll(shape.toAabbs());
            }
            if (terrain.stream().anyMatch(other -> isDeep(box, other))) {
                stuck = true;
            } else if (!terrain.isEmpty()) {
                contacts.add(new Contact(box, terrain));
            }
        }
        if (contacts.isEmpty()) {
            return movement;
        }
        Vec3 allowed = Vec3.ZERO;
        for (Direction.Axis axis : Direction.axisStepOrder(movement)) {
            double distance = movement.get(axis);
            for (Contact contact : contacts) {
                AABB box = contact.box.move(allowed);
                for (AABB terrain : contact.terrain) {
                    distance = limit(axis, box, terrain, distance);
                }
            }
            allowed = allowed.with(axis, distance);
        }
        if (allowed.equals(movement)) {
            return movement;
        }
        if (stuck && allowed.dot(movement) < HELD * movement.lengthSqr()) {
            return movement;
        }
        // The body takes another way now, for instance along a ledge it would have risen over.
        return Entity.collideBoundingBox(ghast, allowed, ghast.getBoundingBox(), ghast.level(), List.of());
    }

    // One upright box for each solid block. A turned one keeps its volume, between the corners it would cut and the
    // ones it would add.
    private static List<AABB> boxes(HappyGhast ghast) {
        Quaterniond rotation = GhastFrame.rotation(ghast);
        DeckPose pose = DeckPose.of(ghast);
        List<AABB> boxes = new ArrayList<>();
        for (DeckBlock block : DeckBlocks.of(ghast).all()) {
            List<AABB> parts = block.solidParts(CollisionContext.empty());
            if (parts.isEmpty()) {
                continue;
            }
            AABB whole = parts.stream().reduce(parts.getFirst(), AABB::minmax);
            AABB around = GhastFrame.turnedBox(GhastFrame.toWorld(ghast, whole.getCenter()), whole, rotation);
            if (pose != null) {
                double scale = Math.sqrt(whole.getXsize() * whole.getZsize() / (around.getXsize() * around.getZsize()));
                boxes.add(AABB.ofSize(around.getCenter(), around.getXsize() * scale, around.getYsize(),
                        around.getZsize() * scale));
            } else {
                double scale = Math.cbrt(volume(whole) / volume(around));
                boxes.add(AABB.ofSize(around.getCenter(), around.getXsize() * scale, around.getYsize() * scale,
                        around.getZsize() * scale));
            }
        }
        return boxes;
    }

    private static double volume(AABB box) {
        return box.getXsize() * box.getYsize() * box.getZsize();
    }

    /**
     * Returns how far a box can move along an axis before it meets another.
     *
     * @param axis the axis
     * @param box the moving box
     * @param other the box in its way
     * @param distance how far it wants to move
     * @return the distance, never turned back
     */
    static double limit(Direction.Axis axis, AABB box, AABB other, double distance) {
        for (Direction.Axis across : Direction.Axis.values()) {
            if (across != axis && overlap(across, box, other) <= skin(across, box, other)) {
                return distance;
            }
        }
        double gap = distance > 0.0 ? other.min(axis) - box.max(axis) : box.min(axis) - other.max(axis);
        return gap < -skin(axis, box, other) || gap >= Math.abs(distance) ? distance
                : Math.copySign(Math.max(gap, 0.0), distance);
    }

    /**
     * Returns whether a box is further inside another than turning against it explains.
     *
     * @param box the moving box
     * @param other the other box
     * @return true if it is stuck in it
     */
    static boolean isDeep(AABB box, AABB other) {
        for (Direction.Axis axis : Direction.Axis.values()) {
            if (overlap(axis, box, other) <= skin(axis, box, other)) {
                return false;
            }
        }
        return true;
    }

    private static double overlap(Direction.Axis axis, AABB box, AABB other) {
        return Math.min(box.max(axis), other.max(axis)) - Math.max(box.min(axis), other.min(axis));
    }

    // Thin blocks, such as doors, are never as deep as the skin.
    private static double skin(Direction.Axis axis, AABB box, AABB other) {
        return Math.min(SKIN, 0.4 * Math.min(box.max(axis) - box.min(axis), other.max(axis) - other.min(axis)));
    }
}
