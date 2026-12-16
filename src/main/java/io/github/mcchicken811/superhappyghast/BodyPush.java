package io.github.mcchicken811.superhappyghast;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Keeps players and mobs out of a Happy Ghast's body, where its shields don't cover it. Vanilla pushes them too, but so
 * gently that anyone can walk in.
 *
 * <p>Like vanilla's, the push works on both sides: the server moves mobs, and each player's own client moves the player.
 */
public final class BodyPush {
    // Blocks a tick at which something leaves, at the edge and for each block it is inside.
    private static final double LEAVING = 0.1;
    private static final double DEEPER = 0.3;
    // The most one tick adds. More than a sprinting player gains from running, so they can't hold against it, but
    // something fast still gets some way in and isn't thrown back.
    private static final double STRONGEST = 0.25;
    // Whoever is this little below the ghast's back, in blocks, stands on it while it rises.
    private static final double ON_TOP = 0.5;

    private BodyPush() {}

    /**
     * Pushes something that overlaps a ghast out through the nearest side.
     *
     * @param ghast the ghast
     * @param touched what vanilla found to push
     */
    public static void push(HappyGhast ghast, Entity touched) {
        // Whoever rides something moves with it.
        Entity entity = touched.getRootVehicle();
        if (ghast.isBaby() || !(entity instanceof LivingEntity) || entity instanceof HappyGhast || entity.noPhysics
                || ghast.noPhysics || !entity.isPushable()
                || entity instanceof Leashable leashed && leashed.getLeashHolder() == ghast) {
            return;
        }
        AABB body = ghast.getBoundingBox();
        AABB box = entity.getBoundingBox();
        if (!body.intersects(box) || box.minY > body.maxY - ON_TOP) {
            return;
        }
        double x = entity.getX() - ghast.getX();
        double z = entity.getZ() - ghast.getZ();
        double reach = (body.getXsize() + box.getXsize()) / 2.0;
        boolean alongX = Math.abs(x) > Math.abs(z);
        double out = alongX ? x : z;
        double sign = out < 0.0 ? -1.0 : 1.0;
        Vec3 movement = entity.getDeltaMovement();
        double leaving = (alongX ? movement.x : movement.z) * sign;
        double missing = LEAVING + DEEPER * (reach - Math.abs(out)) - leaving;
        if (missing > 0.0) {
            double push = Math.min(missing, STRONGEST) * sign;
            entity.push(alongX ? push : 0.0, 0.0, alongX ? 0.0 : push);
        }
    }
}
