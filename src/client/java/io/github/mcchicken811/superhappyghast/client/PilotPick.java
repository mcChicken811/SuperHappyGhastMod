package io.github.mcchicken811.superhappyghast.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.function.Supplier;

/**
 * Makes a hovering pilot in third person reach for what the crosshair covers. Vanilla looks from their eyes along their
 * look, which runs below the crosshair. The look itself can't turn instead, because the camera and the ghast follow it.
 */
public final class PilotPick {
    // Client thread only. Set just while vanilla works out what the crosshair hits.
    private static @Nullable Vec3 direction;

    private PilotPick() {}

    /**
     * Runs vanilla's search for what the crosshair hits, along the line from the pilot's eyes to what it covers.
     *
     * @param partialTick the frame's partial tick
     * @param search the search
     * @return what it found
     */
    public static HitResult aimed(float partialTick, Supplier<HitResult> search) {
        direction = FlightAim.throughCrosshair(Minecraft.getInstance(), partialTick, true);
        try {
            return search.get();
        } finally {
            direction = null;
        }
    }

    /**
     * Returns the direction an entity looks in.
     *
     * @param entity the entity
     * @param look its own look
     * @return the line to the crosshair for this client's player during the search, otherwise {@code look}
     */
    public static Vec3 look(Entity entity, Vec3 look) {
        Vec3 aimed = direction;
        return aimed != null && entity == Minecraft.getInstance().player ? aimed : look;
    }
}
