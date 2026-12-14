package io.github.mcchicken811.superhappyghast.client;

import io.github.mcchicken811.superhappyghast.charge.ChargeIndicator;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.jspecify.annotations.Nullable;

import java.util.function.Supplier;

/**
 * Shows a charge bar in place of the experience or locator bar, following vanilla's rules for a horse's jump bar.
 *
 * <p>Without waypoints the bar shows whenever a charge source is available. With waypoints it shows only while
 * charging or cooling down, so the locator bar stays visible otherwise.
 */
final class ChargeBarHud {
    private ChargeBarHud() {}

    /**
     * Replaces the vanilla info bar.
     *
     * @param source supplies the indicator to show, or null when there is none, such as when the player is not piloting
     */
    static void register(Supplier<@Nullable ChargeIndicator> source) {
        HudElementRegistry.replaceElement(VanillaHudElements.INFO_BAR,
                vanilla -> new Replacement(vanilla, source, true));
        // Locator waypoints draw on top of the info bar. Hide them while the charge bar is showing.
        HudElementRegistry.replaceElement(VanillaHudElements.INFO_BAR_FOREGROUND,
                vanilla -> new Replacement(vanilla, source, false));
    }

    private static @Nullable ChargeIndicator shown(Minecraft minecraft, Supplier<@Nullable ChargeIndicator> source) {
        ChargeIndicator indicator = source.get();
        var player = minecraft.player;
        if (indicator == null || player == null) {
            return null;
        }
        boolean hasWaypoints = player.connection.getWaypointManager().hasWaypoints();
        return !hasWaypoints || indicator.active() ? indicator : null;
    }

    private record Replacement(HudElement vanilla, Supplier<@Nullable ChargeIndicator> source, boolean drawsBar)
            implements HudElement {
        @Override
        public void update(DeltaTracker deltaTracker) {
            vanilla.update(deltaTracker);
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor graphics) {
            Minecraft minecraft = Minecraft.getInstance();
            ChargeIndicator indicator = shown(minecraft, source);
            if (indicator == null) {
                vanilla.extractRenderState(graphics);
            } else if (drawsBar) {
                new ChargeBar(minecraft, indicator).extractBackground(graphics);
            }
        }
    }
}
