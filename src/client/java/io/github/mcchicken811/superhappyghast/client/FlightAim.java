package io.github.mcchicken811.superhappyghast.client;

import io.github.mcchicken811.superhappyghast.flight.FlightCursor;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

/**
 * Finds where the flight cursor points in the world. Only the client can, because it depends on the field of view and
 * on where the camera is.
 */
public final class FlightAim {
    // As far as the server looks for a block.
    private static final double RANGE = 128.0;

    // Client thread only. The pilot's eyes in the last frame, before third person moved the camera back from them.
    private static Vec3 lastEyes = Vec3.ZERO;

    private FlightAim() {}

    /**
     * Remembers where the pilot's eyes were in the frame being drawn.
     *
     * @param eyes the camera's position before third person moves it back
     */
    public static void seenFrom(Vec3 eyes) {
        lastEyes = eyes;
    }

    /**
     * Returns the direction from the pilot's eyes to what the cursor covers on screen.
     *
     * <p>The third-person camera looks from behind the eyes, so the same cursor covers a different point than it would
     * from them. This finds the covered point first. The front view faces the pilot, where the cursor covers nothing
     * ahead, so there it aims as in first person.
     *
     * @param client the game client
     * @return a unit vector in the world, or null while hovering
     */
    public static @Nullable Vec3 direction(Minecraft client) {
        FlightCursor cursor = FlightControls.cursor();
        LocalPlayer player = client.player;
        HappyGhast ghast = player != null ? GhastFlight.pilotedMount(player) : null;
        if (cursor == null || player == null || ghast == null) {
            return null;
        }
        Camera camera = client.gameRenderer.mainCamera();
        Vector3d body = cursor.direction(camera.getFov());
        Vector3d turned = GhastFlight.attitude(ghast).rotation().transform(new Vector3d(body));
        Vec3 direction = new Vec3(turned.x, turned.y, turned.z);
        if (client.options.getCameraType() != CameraType.THIRD_PERSON_BACK) {
            return direction;
        }
        Vec3 eye = GhastFlight.pilotEye(ghast, player);
        Vector3d back = GhastFlight.attitude(ghast).rotation().transform(
                new Vector3d(0.0, 0.0, -lastEyes.distanceTo(camera.position())));
        // Start level with the eyes, so nothing between the camera and the ghast counts.
        Vec3 from = eye.add(back.x, back.y, back.z).add(direction.scale(back.length() / body.z));
        Vec3 to = from.add(direction.scale(RANGE));
        HitResult hit = player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        return (hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : to).subtract(eye).normalize();
    }
}
