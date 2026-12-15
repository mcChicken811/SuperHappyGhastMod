package io.github.mcchicken811.superhappyghast;

import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.phys.Vec3;

/**
 * Converts between world positions and a Happy Ghast's own frame, where x points to its left, y up and z out of its
 * face, measured from its feet. The frame turns with the ghast's yaw, as vanilla's seats do.
 */
public final class GhastFrame {
    private GhastFrame() {}

    /**
     * Converts a world position into the ghast's frame.
     *
     * @param ghast the ghast
     * @param world a world position
     * @return the position as left, up and forward from the ghast's feet
     */
    public static Vec3 toLocal(HappyGhast ghast, Vec3 world) {
        double yaw = Math.toRadians(ghast.getYRot());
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
        double yaw = Math.toRadians(ghast.getYRot());
        double x = local.x * Math.cos(yaw) - local.z * Math.sin(yaw);
        double z = local.x * Math.sin(yaw) + local.z * Math.cos(yaw);
        return ghast.position().add(x, local.y, z);
    }
}
