package io.github.mcchicken811.superhappyghast.deck;

import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import io.github.mcchicken811.superhappyghast.form.GhastFeeding;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Where a level ghast stands and which way it faces, for turning its blocks' boxes into the world.
 *
 * <p>Minecraft only collides with upright boxes along the world's axes. At quarter turns a block's boxes stay exactly
 * that. At other angles each box is cut into slices at most {@link #SLICE} wide, and each slice gets the turned box's
 * extent along its middle. A wall then has small steps instead of filling the square around it.
 */
final class DeckPose {
    /** The widest slice of a turned box, in blocks. */
    static final double SLICE = 0.25;

    // A body this close to a quarter turn counts as square. Squaring a yaw leaves a rounding error.
    private static final double SQUARE_DEGREES = 0.1;
    private static final double EPSILON = 1.0E-7;

    private final Vec3 position;
    private final double cos;
    private final double sin;
    private final boolean square;

    /**
     * Creates a pose.
     *
     * @param position the ghast's feet
     * @param yawDegrees its body's yaw
     */
    DeckPose(Vec3 position, double yawDegrees) {
        long quarters = Math.round(yawDegrees / 90.0);
        this.position = position;
        this.square = Math.abs(yawDegrees - quarters * 90.0) < SQUARE_DEGREES;
        if (square) {
            int quarter = Math.floorMod(quarters, 4);
            this.cos = quarter == 0 ? 1.0 : quarter == 2 ? -1.0 : 0.0;
            this.sin = quarter == 1 ? 1.0 : quarter == 3 ? -1.0 : 0.0;
        } else {
            this.cos = Math.cos(Math.toRadians(yawDegrees));
            this.sin = Math.sin(Math.toRadians(yawDegrees));
        }
    }

    /**
     * Returns a ghast's pose.
     *
     * @param ghast the ghast
     * @return the pose, or null while flying or levelling out tilts it
     */
    static @Nullable DeckPose of(HappyGhast ghast) {
        return GhastFlight.inFlyMode(ghast) || GhastFlight.attitude(ghast).active() ? null
                : new DeckPose(ghast.position(), ghast.yBodyRot + (double) GhastFeeding.spinDegrees(ghast, 0.0F));
    }

    /**
     * Converts a point into the ghast's frame.
     *
     * @param world the point in the world
     * @return the point as left, up and forward from the ghast's feet
     */
    Vec3 toLocal(Vec3 world) {
        double x = world.x - position.x;
        double z = world.z - position.z;
        return new Vec3(x * cos + z * sin, world.y - position.y, z * cos - x * sin);
    }

    /**
     * Returns the smallest box in the ghast's frame around a box in the world.
     *
     * @param world the box in the world
     * @return the box around it
     */
    AABB toLocal(AABB world) {
        Vec3 centre = toLocal(world.getCenter());
        double halfX = (world.getXsize() * Math.abs(cos) + world.getZsize() * Math.abs(sin)) / 2.0;
        double halfZ = (world.getXsize() * Math.abs(sin) + world.getZsize() * Math.abs(cos)) / 2.0;
        return new AABB(centre.x - halfX, world.minY - position.y, centre.z - halfZ, centre.x + halfX,
                world.maxY - position.y, centre.z + halfZ);
    }

    /**
     * Turns a box into the world.
     *
     * @param local a box in the ghast's frame
     * @return one exact box at a quarter turn, or the slices that follow the turned box
     */
    List<AABB> toWorld(AABB local) {
        double minY = position.y + local.minY;
        double maxY = position.y + local.maxY;
        double[] xs = new double[4];
        double[] zs = new double[4];
        double minX = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY;
        double maxZ = Double.NEGATIVE_INFINITY;
        for (int corner = 0; corner < 4; corner++) {
            // In order around the footprint.
            double x = corner == 0 || corner == 3 ? local.minX : local.maxX;
            double z = corner < 2 ? local.minZ : local.maxZ;
            xs[corner] = position.x + (x * cos - z * sin);
            zs[corner] = position.z + (z * cos + x * sin);
            minX = Math.min(minX, xs[corner]);
            maxX = Math.max(maxX, xs[corner]);
            minZ = Math.min(minZ, zs[corner]);
            maxZ = Math.max(maxZ, zs[corner]);
        }
        if (square) {
            return List.of(new AABB(minX, minY, minZ, maxX, maxY, maxZ));
        }
        int slices = Mth.ceil((maxX - minX) / SLICE);
        double width = (maxX - minX) / slices;
        List<AABB> boxes = new ArrayList<>(slices);
        for (int slice = 0; slice < slices; slice++) {
            double left = minX + slice * width;
            double middle = left + width / 2.0;
            double near = Double.POSITIVE_INFINITY;
            double far = Double.NEGATIVE_INFINITY;
            for (int corner = 0; corner < 4; corner++) {
                int next = (corner + 1) % 4;
                double from = Math.min(xs[corner], xs[next]);
                double to = Math.max(xs[corner], xs[next]);
                if (middle < from || middle > to || to - from < EPSILON) {
                    continue;
                }
                double z = Mth.lerp((middle - xs[corner]) / (xs[next] - xs[corner]), zs[corner], zs[next]);
                near = Math.min(near, z);
                far = Math.max(far, z);
            }
            if (far - near > EPSILON) {
                boxes.add(new AABB(left, minY, near, left + width, maxY, far));
            }
        }
        return boxes;
    }
}
