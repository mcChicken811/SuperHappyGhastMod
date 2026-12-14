package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.form.GhastFeeding;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4d;
import org.joml.Vector3d;

/**
 * Locates an adult Happy Ghast's mouth in the world.
 *
 * <p>The mouth is fixed in the ghast's body frame. {@link #bodyToWorld} carries that point through the ghast's
 * current pose. The pose must match how the client draws the body, so a future change that turns the body in a
 * new way needs only an update to {@code bodyToWorld}.
 */
public final class HappyGhastMouth {
    // Geometry of the vanilla adult HappyGhastModel, in model pixels (1/16 block, y down).
    private static final double ROOT_SCALE = 4.0;
    private static final double ROOT_Y = 24.016 * (1.0 - ROOT_SCALE);
    private static final double BODY_PIVOT_Y = 16.0;
    private static final double BODY_HALF_SIZE = 8.0;
    // The textures centre the mouth 12.5 of 16 pixels down the front face, 4.5 below the body's middle.
    private static final double MOUTH_BELOW_BODY_CENTRE = 4.5;
    // The model shrinks the body slightly when the ghast wears a harness.
    private static final double HARNESS_SQUEEZE = 0.9375;
    // LivingEntityRenderer moves the model's origin this far above the entity position.
    private static final double RENDER_ORIGIN_Y = 1.501;

    private HappyGhastMouth() {}

    /**
     * Returns the mouth centre in the body frame, in blocks: x to the ghast's left, y up and z forward.
     *
     * @param harnessed whether the ghast wears a harness, which shrinks the body around its centre
     * @return the mouth offset from the entity position at scale 1 and no rotation
     */
    public static Vec3 localPosition(boolean harnessed) {
        double squeeze = harnessed ? HARNESS_SQUEEZE : 1.0;
        double modelY = ROOT_Y + ROOT_SCALE * (BODY_PIVOT_Y + squeeze * MOUTH_BELOW_BODY_CENTRE);
        double forward = ROOT_SCALE * squeeze * BODY_HALF_SIZE;
        return new Vec3(0.0, RENDER_ORIGIN_Y - modelY / 16.0, forward / 16.0);
    }

    /**
     * Builds the transform from the ghast's body frame to world coordinates.
     *
     * <p>The body turns about its feet by yaw ({@code yBodyRot} plus any transformation turn), then pitch and roll,
     * and scales with the entity. The client currently draws the body upright, so pitch and roll are zero.
     *
     * @param ghast the ghast whose pose to read
     * @return a transform taking body-frame points in blocks to world positions
     */
    public static Matrix4d bodyToWorld(HappyGhast ghast) {
        double pitch = 0.0;
        double roll = 0.0;
        double scale = ghast.getScale();
        return new Matrix4d()
                .translation(ghast.getX(), ghast.getY(), ghast.getZ())
                .rotateY(Math.toRadians(-(ghast.yBodyRot + GhastFeeding.spinDegrees(ghast, 0.0F))))
                .rotateX(pitch)
                .rotateZ(roll)
                .scale(scale);
    }

    /**
     * Returns the world position of the ghast's mouth in its current pose.
     *
     * @param ghast an adult Happy Ghast
     * @return the mouth centre in world coordinates
     */
    public static Vec3 worldPosition(HappyGhast ghast) {
        Vec3 local = localPosition(!ghast.getItemBySlot(EquipmentSlot.BODY).isEmpty());
        Vector3d world = bodyToWorld(ghast).transformPosition(new Vector3d(local.x, local.y, local.z));
        return new Vec3(world.x, world.y, world.z);
    }
}
