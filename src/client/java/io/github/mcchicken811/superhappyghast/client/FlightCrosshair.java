package io.github.mcchicken811.superhappyghast.client;

import io.github.mcchicken811.superhappyghast.flight.FlightCursor;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Draws the flight cursor in place of the crosshair: a circle the mouse drags, joined to the screen's centre by a thin
 * line. It shows in every camera view, because it is how the pilot steers.
 */
final class FlightCrosshair implements HudElement {
    private static final double CIRCLE_RADIUS = 6.0;
    private static final int CIRCLE_SEGMENTS = 24;
    // The cursor's limit, as a share of the screen's height.
    private static final double REACH = 0.3;
    private static final float THICKNESS = 0.75F;
    private static final int COLOUR = 0xE6FFFFFF;
    // A dark edge keeps the thin lines visible against clouds and sky.
    private static final int EDGE = 0x66000000;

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
        graphics.nextStratum();
        draw(graphics, cursor, THICKNESS + 1.0F, EDGE);
        draw(graphics, cursor, THICKNESS, COLOUR);
    }

    private static void draw(GuiGraphicsExtractor graphics, FlightCursor cursor, float thickness, int colour) {
        double centreX = graphics.guiWidth() / 2.0;
        double centreY = graphics.guiHeight() / 2.0;
        double x = centreX + cursor.x() * graphics.guiHeight() * REACH;
        double y = centreY + cursor.y() * graphics.guiHeight() * REACH;
        for (int i = 0; i < CIRCLE_SEGMENTS; i++) {
            double from = 2.0 * Math.PI * i / CIRCLE_SEGMENTS;
            double to = 2.0 * Math.PI * (i + 1) / CIRCLE_SEGMENTS;
            line(graphics, x + CIRCLE_RADIUS * Math.cos(from), y + CIRCLE_RADIUS * Math.sin(from),
                    x + CIRCLE_RADIUS * Math.cos(to), y + CIRCLE_RADIUS * Math.sin(to), thickness, colour);
        }
        double distance = Math.hypot(x - centreX, y - centreY);
        if (distance > CIRCLE_RADIUS) {
            double edge = 1.0 - CIRCLE_RADIUS / distance;
            line(graphics, centreX, centreY, centreX + (x - centreX) * edge, centreY + (y - centreY) * edge, thickness,
                    colour);
        }
    }

    // GUI fills are whole pixels, so draw a unit square stretched and turned into place.
    private static void line(GuiGraphicsExtractor graphics, double fromX, double fromY, double toX, double toY,
            float thickness, int colour) {
        graphics.pose().pushMatrix();
        graphics.pose().translate((float) fromX, (float) fromY);
        graphics.pose().rotate((float) Math.atan2(toY - fromY, toX - fromX));
        graphics.pose().scale((float) Math.hypot(toX - fromX, toY - fromY), thickness);
        graphics.pose().translate(0.0F, -0.5F);
        graphics.fill(0, 0, 1, 1, colour);
        graphics.pose().popMatrix();
    }
}
