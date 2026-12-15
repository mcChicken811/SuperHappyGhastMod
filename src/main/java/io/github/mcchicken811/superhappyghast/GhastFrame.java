package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.flight.FlightAttitude;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import io.github.mcchicken811.superhappyghast.form.GhastFeeding;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;

/**
 * Converts between world positions and a Happy Ghast's own frame, where x points to its left, y up and z out of its
 * face, measured from its feet.
 *
 * <p>The frame turns with the ghast's body, as it is drawn, including the transformation turn, so things attached
 * to the body stay where the player sees them. While anyone rides, vanilla keeps the body at the ghast's yaw, where
 * the seats are. An empty ghast's body lags its yaw. A ghast in fly mode also pitches and rolls about its body's
 * centre.
 */
public final class GhastFrame {
    private GhastFrame() {}

    /**
     * Returns the rotation from the ghast's frame to the world: its body yaw, or its whole attitude while it flies and
     * levels out afterwards, plus any transformation turn.
     *
     * @param ghast the ghast
     * @return the rotation, about the body's centre
     */
    public static Quaterniond rotation(HappyGhast ghast) {
        FlightAttitude attitude = GhastFlight.attitude(ghast);
        Quaterniond rotation = attitude.active() ? new Quaterniond(attitude.rotation())
                : FlightAttitude.upright(ghast.yBodyRot);
        return rotation.rotateY(Math.toRadians(-GhastFeeding.spinDegrees(ghast, 0.0F)));
    }

    /**
     * Returns the rotation from the ghast's frame to the world between the last tick and this one, for drawing.
     *
     * @param ghast the ghast
     * @param partialTick the fraction of the current tick
     * @return the rotation, about the body's centre
     */
    public static Quaterniond rotation(HappyGhast ghast, float partialTick) {
        FlightAttitude attitude = GhastFlight.attitude(ghast);
        Quaterniond rotation = attitude.active() ? attitude.rotation(partialTick)
                : FlightAttitude.upright(Mth.rotLerp(partialTick, ghast.yBodyRotO, ghast.yBodyRot));
        return rotation.rotateY(Math.toRadians(-GhastFeeding.spinDegrees(ghast, partialTick)));
    }

    /**
     * Returns the height of the body's centre, which it turns about, above the ghast's position.
     *
     * @param ghast the ghast
     * @return half the ghast's height, in blocks
     */
    public static double centreHeight(HappyGhast ghast) {
        return ghast.getBbHeight() / 2.0;
    }

    /**
     * Converts a world position into the ghast's frame.
     *
     * @param ghast the ghast
     * @param world a world position
     * @return the position as left, up and forward from the ghast's feet
     */
    public static Vec3 toLocal(HappyGhast ghast, Vec3 world) {
        return toLocal(ghast, world, ghast.position(), rotation(ghast));
    }

    /**
     * Converts a world position into the ghast's frame as drawn between ticks.
     *
     * @param ghast the ghast
     * @param world a world position
     * @param position the ghast's position at that moment
     * @param rotation the body's rotation at that moment
     * @return the position as left, up and forward from the ghast's feet
     */
    public static Vec3 toLocal(HappyGhast ghast, Vec3 world, Vec3 position, Quaterniondc rotation) {
        double centre = centreHeight(ghast);
        Vec3 offset = world.subtract(position);
        Vector3d local = rotation.transformInverse(new Vector3d(offset.x, offset.y - centre, offset.z));
        return new Vec3(local.x, local.y + centre, local.z);
    }

    /**
     * Converts a position in the ghast's frame into the world.
     *
     * @param ghast the ghast
     * @param local left, up and forward from the ghast's feet
     * @return the world position
     */
    public static Vec3 toWorld(HappyGhast ghast, Vec3 local) {
        return ghast.position().add(fromFeet(ghast, local, rotation(ghast)));
    }

    /**
     * Returns where a point on a turned body is, seen from the ghast's position.
     *
     * @param ghast the ghast
     * @param local left, up and forward from the ghast's feet
     * @param rotation the body's rotation, from {@link #rotation(HappyGhast)} or between ticks
     * @return the offset from the ghast's position, along the world's axes
     */
    public static Vec3 fromFeet(HappyGhast ghast, Vec3 local, Quaterniondc rotation) {
        double centre = centreHeight(ghast);
        Vector3d offset = rotation.transform(new Vector3d(local.x, local.y - centre, local.z));
        return new Vec3(offset.x, offset.y + centre, offset.z);
    }

    /**
     * Converts a direction in the world into the ghast's frame.
     *
     * @param ghast the ghast
     * @param direction a world direction
     * @return the direction as left, up and forward
     */
    public static Vec3 directionToLocal(HappyGhast ghast, Vec3 direction) {
        Vector3d local = rotation(ghast).transformInverse(new Vector3d(direction.x, direction.y, direction.z));
        return new Vec3(local.x, local.y, local.z);
    }

    /**
     * Returns the smallest upright box around a turned one.
     *
     * @param centre the turned box's centre
     * @param box a box of its size, anywhere, before turning
     * @param rotation how it is turned
     * @return the box around it, along the world's axes
     */
    public static AABB turnedBox(Vec3 centre, AABB box, Quaterniondc rotation) {
        Vector3d x = rotation.transform(new Vector3d(box.getXsize() / 2.0, 0.0, 0.0)).absolute();
        Vector3d y = rotation.transform(new Vector3d(0.0, box.getYsize() / 2.0, 0.0)).absolute();
        Vector3d z = rotation.transform(new Vector3d(0.0, 0.0, box.getZsize() / 2.0)).absolute();
        Vector3d half = x.add(y).add(z);
        return new AABB(centre.x - half.x, centre.y - half.y, centre.z - half.z, centre.x + half.x, centre.y + half.y,
                centre.z + half.z);
    }
}
