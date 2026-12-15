package io.github.mcchicken811.superhappyghast.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import io.github.mcchicken811.superhappyghast.flight.FlightAttitude;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import io.github.mcchicken811.superhappyghast.seat.GhastSeats;
import io.github.mcchicken811.superhappyghast.seat.SeatChoice;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

/**
 * Draws a Happy Ghast in fly mode and its riders at the ghast's attitude. Vanilla turns a body only by its yaw, so this
 * adds the rest of the turn around it: about the body's centre for the ghast and about the feet for its riders, whose
 * positions already follow their seats.
 */
public final class FlightTilt {
    private static final RenderStateDataKey<Tilt> TILT =
            RenderStateDataKey.create(() -> SuperHappyGhast.MOD_ID + ":flight_tilt");
    private static final Tilt LEVEL = new Tilt(new Quaternionf(), 0.0F, true);

    private FlightTilt() {}

    /**
     * Works out the turn to add to a living entity's drawn yaw.
     *
     * @param entity the entity
     * @param state its render state, with the drawn yaw set
     * @param partialTick the frame's partial tick
     */
    public static void extract(LivingEntity entity, LivingEntityRenderState state, float partialTick) {
        Tilt tilt = LEVEL;
        if (entity instanceof HappyGhast ghast) {
            FlightAttitude attitude = GhastFlight.attitude(ghast);
            if (attitude.active()) {
                tilt = new Tilt(beyondYaw(attitude.rotation(partialTick), state.bodyRot),
                        ghast.getBbHeight() / 2.0F / state.scale, false);
            }
        } else if (entity.getVehicle() instanceof HappyGhast ghast && GhastFlight.attitude(ghast).active()) {
            FlightAttitude attitude = GhastFlight.attitude(ghast);
            Quaterniond rotation = attitude.rotation(partialTick);
            if (GhastSeats.seatOf(ghast, entity) != SeatChoice.FRONT) {
                // Passengers look around freely, so tip them only as far as the ghast's top tips.
                Vector3d up = rotation.transform(new Vector3d(0.0, 1.0, 0.0));
                tilt = new Tilt(new Quaternionf(new Quaterniond().rotationTo(new Vector3d(0.0, 1.0, 0.0), up)), 0.0F,
                        false);
            } else if (attitude.flying()) {
                // The pilot's body faces exactly where the ghast does, and their head turns to what they aim at.
                tilt = new Tilt(beyondYaw(rotation, state.bodyRot), 0.0F, false);
                Vec3 look = entity.getViewVector(partialTick);
                Vector3d local = rotation.transformInverse(new Vector3d(look.x, look.y, look.z));
                state.yRot = (float) Math.toDegrees(Math.atan2(-local.x, local.z));
                state.xRot = (float) -Math.toDegrees(Math.asin(Math.clamp(local.y, -1.0, 1.0)));
            } else {
                tilt = new Tilt(beyondYaw(rotation, Mth.rotLerp(partialTick, ghast.yBodyRotO, ghast.yBodyRot)), 0.0F,
                        false);
            }
        }
        // Render states can be reused, so write the value every frame.
        state.setData(TILT, tilt);
    }

    /**
     * Applies the turn, before vanilla turns the body by its yaw.
     *
     * @param state the render state
     * @param poseStack the pose, at the entity's position and scale
     */
    public static void apply(LivingEntityRenderState state, PoseStack poseStack) {
        @Nullable Tilt tilt = state.getData(TILT);
        if (tilt != null && !tilt.level) {
            poseStack.rotateAround(tilt.turn, 0.0F, tilt.pivotHeight, 0.0F);
        }
    }

    // The world turn that takes a body at this yaw to the full attitude.
    private static Quaternionf beyondYaw(Quaterniond attitude, float yaw) {
        return new Quaternionf(attitude.mul(FlightAttitude.upright(yaw).conjugate(), new Quaterniond()));
    }

    private record Tilt(Quaternionf turn, float pivotHeight, boolean level) {}
}
