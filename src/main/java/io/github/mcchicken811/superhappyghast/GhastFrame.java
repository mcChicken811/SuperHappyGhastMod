package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.form.GhastFeeding;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.phys.Vec3;

/**
 * Converts between world positions and a Happy Ghast's own frame, where x points to its left, y up and z out of its
 * face, measured from its feet.
 *
 * <p>The frame turns with the ghast's body, as it is drawn, including the transformation turn, so things attached
 * to the body stay where the player sees them. While anyone rides, vanilla keeps the body at the ghast's yaw, where
 * the seats are. An empty ghast's body lags its yaw.
 */
public final class GhastFrame {
    private GhastFrame() {}

    /**
     * Returns the frame's yaw: the ghast's body yaw plus any transformation turn, as for its mouth.
     *
     * @param ghast the ghast
     * @return the yaw in degrees
     */
    public static double yaw(HappyGhast ghast) {
        return ghast.yBodyRot + GhastFeeding.spinDegrees(ghast, 0.0F);
    }

    /**
     * Converts a world position into the ghast's frame.
     *
     * @param ghast the ghast
     * @param world a world position
     * @return the position as left, up and forward from the ghast's feet
     */
    public static Vec3 toLocal(HappyGhast ghast, Vec3 world) {
        double yaw = Math.toRadians(yaw(ghast));
        Vec3 offset = world.subtract(ghast.position());
        double left = offset.x * Math.cos(yaw) + offset.z * Math.sin(yaw);
        double forward = -offset.x * Math.sin(yaw) + offset.z * Math.cos(yaw);
        return new Vec3(left, offset.y, forward);
    }

    /**
     * Converts a position in the ghast's frame into the world.
     *
     * @param ghast the ghast
     * @param local left, up and forward from the ghast's feet
     * @return the world position
     */
    public static Vec3 toWorld(HappyGhast ghast, Vec3 local) {
        double yaw = Math.toRadians(yaw(ghast));
        double x = local.x * Math.cos(yaw) - local.z * Math.sin(yaw);
        double z = local.x * Math.sin(yaw) + local.z * Math.cos(yaw);
        return ghast.position().add(x, local.y, z);
    }
}
