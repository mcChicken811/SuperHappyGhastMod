package io.github.mcchicken811.superhappyghast.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.function.Supplier;

/**
 * Makes a pilot in third person click, use and throw at what the crosshair covers. Vanilla goes from their eyes along
 * their look, which runs beside the camera's line of sight. The look itself can't stay turned, because the camera and the
 * ghast follow it, so it turns only while vanilla needs it. In fly mode the look already follows the cross.
 */
public final class PilotPick {
    // Client thread only. Set just while vanilla works out what the crosshair hits.
    private static @Nullable Sight sight;

    private PilotPick() {}

    /**
     * Runs vanilla's search for what the crosshair hits, along the line from the pilot's eyes to what it covers.
     *
     * @param partialTick the frame's partial tick
     * @param search the search
     * @return what it found
     */
    public static HitResult aimed(float partialTick, Supplier<HitResult> search) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        FlightAim.Line line = FlightAim.line(client, partialTick);
        if (line == null || player == null) {
            return search.get();
        }
        Vec3 covered = FlightAim.covered(player, line, true);
        sight = new Sight(line.camera(), covered, FlightControls.inFlyMode() ? null
                : covered.subtract(player.getEyePosition(partialTick)).normalize());
        try {
            return search.get();
        } finally {
            sight = null;
        }
    }

    /**
     * Returns the camera's line of sight during a pilot's search for what the crosshair hits.
     *
     * @return the line, or null when the crosshair follows the player's eyes
     */
    static @Nullable Sight sight() {
        return sight;
    }

    /**
     * Returns the direction an entity looks in.
     *
     * @param entity the entity
     * @param look its own look
     * @return the line to the crosshair for this client's player during the search, otherwise {@code look}
     */
    public static Vec3 look(Entity entity, Vec3 look) {
        Sight now = sight;
        return now != null && now.fromEyes != null && entity == Minecraft.getInstance().player ? now.fromEyes : look;
    }

    /**
     * Uses an item with a hovering pilot looking at what the crosshair covers, so things they throw go there. The server
     * takes the look from the client.
     *
     * @param entity the player using it
     * @param tellServer whether to send the look first, for uses whose packet doesn't carry it
     * @param use the use
     * @param <T> what it returns
     * @return its result
     */
    public static <T> T turned(Entity entity, boolean tellServer, Supplier<T> use) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        Vec3 aim = entity == player ? FlightAim.throughCrosshair(client, 1.0F, true) : null;
        if (aim == null || player == null) {
            return use.get();
        }
        float yaw = player.getYRot();
        float pitch = player.getXRot();
        player.setYRot((float) Math.toDegrees(Math.atan2(-aim.x, aim.z)));
        player.setXRot((float) Math.toDegrees(Math.atan2(-aim.y, Math.hypot(aim.x, aim.z))));
        try {
            if (tellServer) {
                player.connection.send(new ServerboundMovePlayerPacket.Rot(player.getYRot(), player.getXRot(),
                        player.onGround(), player.horizontalCollision));
            }
            return use.get();
        } finally {
            player.setYRot(yaw);
            player.setXRot(pitch);
        }
    }

    /**
     * A line of sight from the camera.
     *
     * @param camera where the camera is
     * @param covered the first block or entity on it beyond the pilot's eyes, leaving out their own ghast and its blocks
     * @param fromEyes the direction from the eyes to {@code covered}, or null if their look already goes there
     */
    record Sight(Vec3 camera, Vec3 covered, @Nullable Vec3 fromEyes) {}
}
