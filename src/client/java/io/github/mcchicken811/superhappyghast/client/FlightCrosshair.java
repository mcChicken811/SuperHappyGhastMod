package io.github.mcchicken811.superhappyghast.client;

import com.mojang.blaze3d.platform.Window;
import io.github.mcchicken811.superhappyghast.flight.CrosshairPixels;
import io.github.mcchicken811.superhappyghast.flight.FlightCursor;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the flight cursor in place of the crosshair: a circle the mouse drags, joined to the screen's centre by a thin
 * line if the player turned that on in {@link ClientConfig}. A second circle around it shows that a shot has something to hit. The small cross marks where the shot goes:
 * the circle's centre, or where a locked aim points, which sways at first. It shows in every camera view, because it is
 * how the pilot steers and aims. All of it inverts the colours behind it, as vanilla's crosshair does.
 */
final class FlightCrosshair implements HudElement {
    // Sizes in GUI pixels.
    private static final double TARGET_GAP = 3.0;
    private static final int CROSS_INNER = 1;
    private static final int CROSS_LENGTH = 3;
    private static final float THICKNESS = 0.75F;

    private final HudElement vanilla;

    private FlightCrosshair(HudElement vanilla) {
        this.vanilla = vanilla;
    }

    static void register() {
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, FlightCrosshair::new);
    }

    @Override
    public void update(DeltaTracker deltaTracker) {
        vanilla.update(deltaTracker);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        FlightCursor cursor = FlightControls.cursor();
        if (cursor == null) {
            vanilla.extractRenderState(graphics);
            return;
        }
        // In the window's own pixels, because inverting must hit each one exactly once.
        Window window = Minecraft.getInstance().getWindow();
        int scale = window.getGuiScale();
        double height = window.getHeight();
        double centreX = window.getWidth() / 2.0;
        double centreY = height / 2.0;
        int thickness = Math.max(1, Math.round(THICKNESS * scale));
        CrosshairPixels pixels = new CrosshairPixels(window.getWidth(), window.getHeight(), thickness);
        double x = pixels.snap(centreX + cursor.x() * height * FlightCursor.SCREEN_REACH);
        double y = pixels.snap(centreY + cursor.y() * height * FlightCursor.SCREEN_REACH);
        double radius = FlightControls.circle().radius() * height;
        pixels.ring(x, y, radius);
        if (FlightAim.onTarget()) {
            pixels.ring(x, y, radius + TARGET_GAP * scale);
        }
        double distance = Math.hypot(x - centreX, y - centreY);
        if (distance > radius && ClientConfig.cursorLine()) {
            // Up to the circle's inner edge, so they always touch.
            double share = 1.0 - (radius - thickness / 2.0) / distance;
            pixels.line(centreX, centreY, centreX + (x - centreX) * share, centreY + (y - centreY) * share);
        }
        // The aim as of this frame, between ticks.
        Vec3 aim = FlightAim.lockedAim(graphics.deltaTracker().getGameTimeDeltaPartialTick(true));
        FlightAim.OnScreen locked = aim == null ? null
                : FlightAim.onScreen(Minecraft.getInstance().gameRenderer.mainCamera(), aim);
        pixels.cross(locked != null ? centreX + locked.x() * height : x,
                locked != null ? centreY + locked.y() * height : y, CROSS_INNER * scale, CROSS_LENGTH * scale);
        graphics.nextStratum();
        InvertedPixels.draw(graphics, pixels, scale);
    }
}
