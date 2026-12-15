package io.github.mcchicken811.superhappyghast.client;

import io.github.mcchicken811.superhappyghast.ShootFireballPayload;
import io.github.mcchicken811.superhappyghast.flight.FlightAttitude;
import io.github.mcchicken811.superhappyghast.flight.PilotView;
import io.github.mcchicken811.superhappyghast.flight.PilotViewSwitch;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The pilot's third-person view. Taking the front seat switches to it and leaving the seat restores the player's own
 * view. The camera stands further back and higher than vanilla's, so the ghast doesn't cover what the crosshair points
 * at. Each part has its own option in {@link ClientConfig}.
 */
public final class PilotCamera {
    private static final int EASE_TICKS = 8;
    // Keeps the view clear of a ceiling, with room for the edges of the screen.
    private static final double WALL_GAP = 0.5;

    // Client thread only.
    private static final PilotViewSwitch<CameraType> SWITCH = new PilotViewSwitch<>(CameraType.THIRD_PERSON_BACK);
    private static boolean piloting;
    private static int ticksPiloting;

    private PilotCamera() {}

    static void register() {
        // Also runs without a level, so leaving a world restores the view too.
        ClientTickEvents.END_CLIENT_TICK.register(PilotCamera::update);
    }

    private static void update(Minecraft client) {
        // The seat syncs a moment after boarding, so this follows the seat rather than the boarding.
        boolean now = client.player != null && ShootFireballPayload.frontSeatMount(client.player) != null;
        if (now && !piloting) {
            // Each time, so a change to the file applies without a restart.
            ClientConfig.load();
            ticksPiloting = 0;
        } else if (now && ticksPiloting < EASE_TICKS) {
            ticksPiloting++;
        }
        piloting = now;
        CameraType view = SWITCH.update(now, ClientConfig.pilotThirdPerson(), client.options.getCameraType());
        if (view != null) {
            client.options.setCameraType(view);
        }
    }

    /**
     * Returns whether the camera stands at the pilot's own place now, away from vanilla's.
     *
     * @param client the game client
     * @return true for a pilot in third person from behind, with the option on
     */
    public static boolean active(Minecraft client) {
        return ClientConfig.pilotCamera() && client.options.getCameraType() == CameraType.THIRD_PERSON_BACK
                && client.player != null && client.getCameraEntity() == client.player
                && ShootFireballPayload.frontSeatMount(client.player) != null;
    }

    /**
     * Returns how far the camera can rise before it would enter a block.
     *
     * @param entity the entity the camera follows
     * @param eyes the camera's position at the entity's eyes
     * @param up the camera's up direction
     * @param wanted how far to rise
     * @return the distance, at most {@code wanted}
     */
    public static double headroom(Entity entity, Vec3 eyes, Vec3 up, double wanted) {
        HitResult hit = entity.level().clip(new ClipContext(eyes, eyes.add(up.scale(wanted + WALL_GAP)),
                ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, entity));
        return hit.getType() == HitResult.Type.MISS ? wanted
                : Math.max(0.0, hit.getLocation().distanceTo(eyes) - WALL_GAP);
    }

    /**
     * Returns where to put the camera.
     *
     * @param entity the entity the camera follows
     * @param vanillaBack how far behind the eyes vanilla puts the camera
     * @param partialTick the frame's partial tick
     * @return the place, or null to leave vanilla's camera alone
     */
    public static @Nullable PilotView view(@Nullable Entity entity, float vanillaBack, float partialTick) {
        if (!(entity instanceof LocalPlayer player) || !active(Minecraft.getInstance())) {
            return null;
        }
        HappyGhast ghast = ShootFireballPayload.frontSeatMount(player);
        if (ghast == null) {
            return null;
        }
        return PilotView.of(ghast.getBbWidth())
                .from(vanillaBack, FlightAttitude.ease((ticksPiloting + partialTick) / EASE_TICKS));
    }
}
