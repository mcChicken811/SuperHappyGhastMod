package io.github.mcchicken811.superhappyghast.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.LeaveGhastPayload;
import io.github.mcchicken811.superhappyghast.ShootFireballPayload;
import io.github.mcchicken811.superhappyghast.shield.GhastShields;
import io.github.mcchicken811.superhappyghast.shield.RaiseShieldsPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * Rebindable keys for riding a Happy Ghast: descend, the mirror of jumping to ascend; leave, which replaces vanilla's
 * sneak-to-dismount; and raise shields, held by the pilot.
 *
 * <p>Both keys work only on servers with the mod. Elsewhere the client keeps vanilla controls, so sneaking still
 * dismounts.
 */
public final class RiderControls {
    /**
     * Active in game while riding a Happy Ghast on a server with the mod. It conflicts only with itself, so the
     * controls screen does not flag the descend key for sharing Shift with sneak. Sneak never reaches the server
     * while this context is active.
     */
    public static final KeyMappingContext RIDING_HAPPY_GHAST = new KeyMappingContext() {
        @Override
        public boolean isActive(Minecraft client) {
            return client.gui.screen() == null && ridesOnSupportingServer(client);
        }

        @Override
        public boolean conflicts(KeyMappingContext other) {
            return other == this;
        }
    };

    /** Translation key of the onboarding prompt, which names the leave key. */
    public static final String LEAVE_PROMPT = "mount.superhappyghast.leave_happy_ghast";

    // Vanilla's HappyGhast.getRiddenInput adds this to the vertical input while the rider jumps.
    private static final float JUMP_LIFT = 0.5F;
    // ...and then scales the whole input by this times the ghast's flying speed.
    private static final float RIDDEN_INPUT_SCALE = 3.9F;

    private static final KeyMapping DESCEND = new KeyMapping("key.superhappyghast.descend", InputConstants.KEY_LSHIFT,
            KeyMapping.Category.MOVEMENT);
    private static final KeyMapping LEAVE = new KeyMapping("key.superhappyghast.leave", InputConstants.KEY_Z,
            KeyMapping.Category.MOVEMENT);
    private static final KeyMapping RAISE_SHIELDS = new KeyMapping("key.superhappyghast.raise_shields",
            InputConstants.KEY_B, KeyMapping.Category.GAMEPLAY);

    // Client thread only. The last raise state sent, so the server hears only changes.
    private static boolean sentRaised;

    private RiderControls() {}

    /** Registers the keys, sends a leave request when the leave key is pressed, and reports the shield key. */
    static void register() {
        KeyMappingHelper.registerKeyMapping(DESCEND, RIDING_HAPPY_GHAST);
        KeyMappingHelper.registerKeyMapping(LEAVE, RIDING_HAPPY_GHAST);
        KeyMappingHelper.registerKeyMapping(RAISE_SHIELDS, RIDING_HAPPY_GHAST);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean pressed = false;
            while (LEAVE.consumeClick()) {
                pressed = true;
            }
            // A fleeing pilot lets go of the flee key first.
            if (pressed && ridesOnSupportingServer(client) && !FleeControls.isFleeing()) {
                ClientPlayNetworking.send(LeaveGhastPayload.INSTANCE);
            }
            boolean raise = holdsShields(client);
            if (raise != sentRaised) {
                // Off the ghast there is nothing to lower. The server lowers the shields itself.
                if (client.player != null && ClientPlayNetworking.canSend(RaiseShieldsPayload.TYPE)) {
                    ClientPlayNetworking.send(new RaiseShieldsPayload(raise));
                }
                sentRaised = raise;
            }
        });
    }

    /**
     * Returns whether this client's player is piloting a Happy Ghast with shields and holding the shield key.
     *
     * @param client the game client
     * @return true while the pilot holds the shields up
     */
    public static boolean holdsShields(Minecraft client) {
        var player = client.player;
        HappyGhast ghast = player != null ? ShootFireballPayload.frontSeatMount(player) : null;
        return ghast != null && !FleeControls.isFleeing() && RAISE_SHIELDS.isDown() && GhastShields.mounts(ghast).any()
                && ClientPlayNetworking.canSend(RaiseShieldsPayload.TYPE);
    }

    /**
     * Returns whether sneak should be withheld from the server, so it no longer dismounts.
     *
     * @param client the game client
     * @return true while riding a Happy Ghast on a server with the mod
     */
    public static boolean replacesSneak(Minecraft client) {
        return ridesOnSupportingServer(client);
    }

    /**
     * Returns whether this client's player is piloting a Happy Ghast and holding the descend key.
     *
     * @param controller the ghast's controlling passenger
     * @return true if the controller is this client's player and holds the descend key
     */
    public static boolean isDescending(Player controller) {
        return controller == Minecraft.getInstance().player && DESCEND.isDown();
    }

    /**
     * Returns the downward ridden input for a held descend key, the exact opposite of a held jump key.
     *
     * @param ghast the ridden ghast
     * @return the amount to subtract from the vertical ridden input
     */
    public static double descentInput(HappyGhast ghast) {
        return JUMP_LIFT * (RIDDEN_INPUT_SCALE * ghast.getAttributeValue(Attributes.FLYING_SPEED));
    }

    /**
     * Returns the prompt shown on boarding a Happy Ghast, naming the current leave key.
     *
     * @param client the game client
     * @return the prompt, or null to keep vanilla's sneak prompt
     */
    public static @Nullable MutableComponent leavePrompt(Minecraft client) {
        return ridesOnSupportingServer(client)
                ? Component.translatable(LEAVE_PROMPT, LEAVE.getTranslatedKeyMessage())
                : null;
    }

    private static boolean ridesOnSupportingServer(Minecraft client) {
        var player = client.player;
        return player != null && player.getVehicle() instanceof HappyGhast
                && ClientPlayNetworking.canSend(LeaveGhastPayload.TYPE);
    }
}
