package io.github.mcchicken811.superhappyghast.client;

import io.github.mcchicken811.superhappyghast.flight.FlightAttitude;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import io.github.mcchicken811.superhappyghast.inertia.GhastInertia;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

/**
 * The pilot's view in fly mode. It is fixed to the ghast like a cockpit, so it pitches and rolls with it, and eases in and
 * out of that view by a quaternion turn rather than cutting. In the pilot's third-person view it trails the ghast's turns,
 * as {@link PilotCamera} says.
 *
 * <p>Rotations here are the camera's: from view space (x right, y up, looking along -z) to the world.
 */
public final class FlightCamera {
    // Ticks to ease into the cockpit view. Easing out lasts as long as the ghast takes to level out.
    private static final int ENTER_TICKS = 8;

    // Client thread only. How far the view was from its new base when the mode changed, and how long ago.
    private static final Quaterniond OFFSET = new Quaterniond();
    private static int age;
    private static int duration;
    private static @Nullable Quaterniondc changingFrom;

    private FlightCamera() {}

    /**
     * Returns the view rotation to use instead of the player's own.
     *
     * @param entity the entity the camera follows
     * @param partialTick the frame's partial tick
     * @return the rotation, or null to leave vanilla's view alone
     */
    public static @Nullable Quaterniond rotation(Entity entity, float partialTick) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (entity != player || player == null || (!FlightControls.inFlyMode() && age >= duration)) {
            return null;
        }
        return view(player, partialTick).mul(PilotCamera.turnBehind(partialTick));
    }

    /**
     * Returns how to move the camera so the pilot's eyes stay above their seat along the ghast's up direction.
     *
     * @param entity the entity the camera follows
     * @param eyeHeight the eye height vanilla added straight up
     * @param partialTick the frame's partial tick
     * @return the shift in blocks, zero on a level ghast
     */
    public static Vec3 eyeShift(Entity entity, double eyeHeight, float partialTick) {
        if (entity == Minecraft.getInstance().player && entity instanceof LocalPlayer player
                && GhastFlight.pilotedMount(player) instanceof HappyGhast ghast
                && GhastFlight.attitude(ghast).active()) {
            Vector3d up = GhastFlight.attitude(ghast).rotation(partialTick).transform(new Vector3d(0.0, 1.0, 0.0));
            return new Vec3(up.x, up.y - 1.0, up.z).scale(eyeHeight);
        }
        return Vec3.ZERO;
    }

    /** Remembers the current view, just before fly mode turns on or off. */
    static void beginChange(Minecraft client) {
        LocalPlayer player = client.player;
        changingFrom = player != null ? view(player, 1.0F) : null;
    }

    /** Advances the easing, and after a change of mode starts it from the remembered view. */
    static void endTick(Minecraft client) {
        LocalPlayer player = client.player;
        Quaterniondc from = changingFrom;
        if (from != null && player != null) {
            base(player, 0.0F).conjugate().mul(from, OFFSET);
            age = 0;
            duration = FlightControls.inFlyMode() ? ENTER_TICKS : player.getVehicle() instanceof HappyGhast ghast
                    ? GhastInertia.levellingTicks(ghast) : FlightAttitude.RECOVERY_TICKS;
        } else if (age < duration) {
            age++;
        }
        changingFrom = null;
    }

    // The view as turned for fly mode or on the way back from it, without trailing.
    private static Quaterniond view(LocalPlayer player, float partialTick) {
        Quaterniond view = base(player, partialTick);
        if (age < duration) {
            double left = FlightAttitude.ease((age + partialTick) / duration);
            view.mul(OFFSET.slerp(new Quaterniond(), left, new Quaterniond()));
        }
        return view;
    }

    // The view without easing: along the ghast's face in fly mode, or the player's own look.
    private static Quaterniond base(LocalPlayer player, float partialTick) {
        if (FlightControls.inFlyMode() && player.getVehicle() instanceof HappyGhast ghast
                && GhastFlight.attitude(ghast).active()) {
            return GhastFlight.attitude(ghast).rotation(partialTick).rotateY(Math.PI);
        }
        // As vanilla's Camera.setRotation.
        return new Quaterniond().rotationYXZ(Math.PI - Math.toRadians(player.getViewYRot(partialTick)),
                -Math.toRadians(player.getViewXRot(partialTick)), 0.0);
    }
}
