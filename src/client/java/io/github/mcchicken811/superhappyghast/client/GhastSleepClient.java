package io.github.mcchicken811.superhappyghast.client;

import io.github.mcchicken811.superhappyghast.HappyGhastMouth;
import io.github.mcchicken811.superhappyghast.sleep.GhastSleep;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

/**
 * How a sleeping Happy Ghast looks: it breathes in a slow snore, its mouth opening and closing on its snoring face, and
 * each breath out puffs a trail of "Z"s from its mouth.
 *
 * <p>Every client works this out from the ghast's own tick count, so nothing more is sent than whether it sleeps.
 * Each ghast starts at its own point in the breath, so a row of them doesn't snore in step.
 */
public final class GhastSleepClient {
    /** One breath, in ticks: in through a widening mouth, a snore with it open, and out again. */
    public static final int BREATH_TICKS = 80;

    // Where each mouth frame starts in the breath. The breath out starts when the mouth begins to close.
    private static final int OPENING = 30;
    private static final int OPEN = 36;
    private static final int CLOSING = 60;
    private static final int CLOSED = 66;
    // The breath out puffs three Zs, each larger than the last.
    private static final int[] PUFFS = {CLOSING, CLOSING + 7, CLOSING + 14};
    private static final double[] PUFF_SIZES = {0.8, 1.0, 1.25};
    // How fast a Z drifts out to the ghast's side and out of its face, in blocks a tick. Rising at the same time, it
    // clears the eyes by the time it is level with them.
    private static final double DRIFT_SIDEWAYS = 0.03;
    private static final double DRIFT_FORWARD = 0.01;

    private GhastSleepClient() {}

    static void register() {
        ParticleProviderRegistry.getInstance().register(GhastSleep.SNORE, SnoreParticle.Provider::new);
        // Ghasts don't tick while the game is paused, so neither do their breaths.
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level != null && !client.isPaused()) {
                puff(client.level);
            }
        });
    }

    /**
     * Returns the frame of a ghast's snoring face.
     *
     * @param ghast a ghast in the client level
     * @return the mouth frame from 0, closed, to {@link SnoringFacePainter#FRAMES} - 1, wide open, or -1 while it is
     *     awake
     */
    public static int snoreFrame(HappyGhast ghast) {
        if (ghast.isBaby() || !GhastSleep.isAsleep(ghast)) {
            return -1;
        }
        int tick = breathTick(ghast);
        if (tick >= OPEN && tick < CLOSING) {
            return 2;
        }
        return tick >= OPENING && tick < CLOSED ? 1 : 0;
    }

    // Where a ghast is in its breath.
    static int breathTick(HappyGhast ghast) {
        return Math.floorMod(ghast.tickCount + ghast.getId() * 29, BREATH_TICKS);
    }

    private static void puff(ClientLevel level) {
        for (Entity entity : level.entitiesForRendering()) {
            if (!(entity instanceof HappyGhast ghast) || snoreFrame(ghast) < 0) {
                continue;
            }
            int tick = breathTick(ghast);
            for (int i = 0; i < PUFFS.length; i++) {
                if (tick == PUFFS[i]) {
                    snore(level, ghast, PUFF_SIZES[i]);
                }
            }
        }
    }

    // A Z leaves the corner of the mouth and drifts up and out to the ghast's left, as Zs trail off in a cartoon, so
    // it doesn't hide the face.
    private static void snore(ClientLevel level, HappyGhast ghast, double size) {
        Vec3 mouth = HappyGhastMouth.worldPosition(ghast);
        Vector3d forward = HappyGhastMouth.bodyToWorld(ghast).transformDirection(new Vector3d(0.0, 0.0, 1.0))
                .normalize();
        Vector3d left = HappyGhastMouth.bodyToWorld(ghast).transformDirection(new Vector3d(1.0, 0.0, 0.0))
                .normalize();
        level.addParticle(GhastSleep.SNORE, mouth.x + forward.x * 0.3 + left.x * 0.6, mouth.y + 0.2,
                mouth.z + forward.z * 0.3 + left.z * 0.6, left.x * DRIFT_SIDEWAYS + forward.x * DRIFT_FORWARD, size,
                left.z * DRIFT_SIDEWAYS + forward.z * DRIFT_FORWARD);
    }
}
