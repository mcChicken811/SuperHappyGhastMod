package io.github.mcchicken811.superhappyghast.client;

import io.github.mcchicken811.superhappyghast.flight.HoverTurn;
import io.github.mcchicken811.superhappyghast.inertia.GhastInertia;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Steers the hovering ghast this client's player pilots. It turns to where they look only while they move it, so they can
 * look round, build and shoot any way while it hovers still.
 */
public final class HoverSteering {
    // Vanilla tilts a ridden ghast half as far as its pilot looks up or down.
    private static final float PITCH = 0.5F;

    // Client thread only.
    private static final HoverTurn TURN = new HoverTurn();
    private static @Nullable HappyGhast steered;

    private HoverSteering() {}

    /**
     * Returns whether a player moves their mount forward, back or sideways. This is the movement input, whatever it comes
     * from. Going up or down doesn't count, because that doesn't depend on the ghast's heading.
     *
     * @param player the player
     * @return true with any such input
     */
    static boolean isMoving(Player player) {
        return player.xxa != 0.0F || player.zza != 0.0F;
    }

    /**
     * Works out a tick's steering and turns the movement to where the pilot looks. Vanilla asks for the movement once a
     * tick, just before it turns the ghast.
     *
     * @param ghast the ghast
     * @param controller its pilot
     * @param input vanilla's movement, relative to the ghast's heading
     * @return the movement to use
     */
    public static Vec3 input(HappyGhast ghast, Player controller, Vec3 input) {
        if (!steers(ghast, controller)) {
            if (controller == Minecraft.getInstance().player) {
                TURN.reset();
            }
            return input;
        }
        if (steered != ghast) {
            TURN.reset();
            steered = ghast;
        }
        TURN.tick(isMoving(controller) && !FlightControls.isLeaving(ghast), ghast.getYRot(), controller.getYRot(),
                GhastInertia.handling(ghast).yawSlowdown());
        // The other way round from yaw, which turns clockwise seen from above.
        return input.yRot((float) Math.toRadians(-TURN.lead()));
    }

    /**
     * Turns the ghast for a tick, or holds it, in place of vanilla's steering.
     *
     * @param ghast the ghast
     * @param controller its pilot
     * @return false to leave it to vanilla or fly mode
     */
    public static boolean steer(HappyGhast ghast, Player controller) {
        if (!steers(ghast, controller)) {
            return false;
        }
        if (isMoving(controller)) {
            ghast.setXRot(controller.getXRot() * PITCH);
        }
        float yaw = (float) TURN.heading();
        ghast.setYRot(yaw);
        ghast.yRotO = yaw;
        ghast.yBodyRot = yaw;
        ghast.yHeadRot = yaw;
        return true;
    }

    private static boolean steers(HappyGhast ghast, Player controller) {
        return controller == Minecraft.getInstance().player && ghast.canSimulateMovement()
                && !FlightControls.flies(ghast);
    }
}
