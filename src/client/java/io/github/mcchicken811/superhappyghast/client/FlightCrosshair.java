package io.github.mcchicken811.superhappyghast.client;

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
 * line. A second circle around it shows that a shot has something to hit. The small cross marks where the shot goes:
 * the circle's centre, or where a locked aim points, which sways at first. It shows in every camera view, because it is how the pilot
 * steers and aims.
 */
final class FlightCrosshair implements HudElement {
    // Sizes in GUI pixels.
    private static final double TARGET_GAP = 3.0;
    private static final double CROSS_INNER = 1.0;
    private static final double CROSS_OUTER = 4.0;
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
        double height = graphics.guiHeight();
        double x = graphics.guiWidth() / 2.0 + cursor.x() * height * FlightCursor.SCREEN_REACH;
        double y = height / 2.0 + cursor.y() * height * FlightCursor.SCREEN_REACH;
        double crossX = x;
        double crossY = y;
        // The aim as of this frame, between ticks.
        Vec3 aim = FlightAim.lockedAim(graphics.deltaTracker().getGameTimeDeltaPartialTick(true));
        FlightAim.OnScreen locked = aim == null ? null
                : FlightAim.onScreen(Minecraft.getInstance().gameRenderer.mainCamera(), aim);
        if (locked != null) {
            crossX = graphics.guiWidth() / 2.0 + locked.x() * height;
            crossY = height / 2.0 + locked.y() * height;
        }
        double radius = FlightControls.circle().radius() * height;
        graphics.nextStratum();
        for (boolean edge : new boolean[] {true, false}) {
            float thickness = edge ? THICKNESS + 1.0F : THICKNESS;
            int colour = edge ? EDGE : COLOUR;
            circle(graphics, x, y, radius, thickness, colour);
            if (FlightAim.onTarget()) {
                circle(graphics, x, y, radius + TARGET_GAP, thickness, colour);
            }
            tether(graphics, x, y, radius, thickness, colour);
            cross(graphics, crossX, crossY, thickness, colour);
        }
    }

    private static void circle(GuiGraphicsExtractor graphics, double x, double y, double radius, float thickness,
            int colour) {
        // Enough segments to look round at any size.
        int segments = Math.clamp(Math.round(radius * 2.0), 24, 96);
        for (int i = 0; i < segments; i++) {
            double from = 2.0 * Math.PI * i / segments;
            double to = 2.0 * Math.PI * (i + 1) / segments;
            line(graphics, x + radius * Math.cos(from), y + radius * Math.sin(from), x + radius * Math.cos(to),
                    y + radius * Math.sin(to), thickness, colour);
        }
    }

    // The line from the screen's centre to the circle's edge.
    private static void tether(GuiGraphicsExtractor graphics, double x, double y, double radius, float thickness,
            int colour) {
        double centreX = graphics.guiWidth() / 2.0;
        double centreY = graphics.guiHeight() / 2.0;
        double distance = Math.hypot(x - centreX, y - centreY);
        if (distance > radius) {
            double edge = 1.0 - radius / distance;
            line(graphics, centreX, centreY, centreX + (x - centreX) * edge, centreY + (y - centreY) * edge, thickness,
                    colour);
        }
    }

    private static void cross(GuiGraphicsExtractor graphics, double x, double y, float thickness, int colour) {
        for (int quarter = 0; quarter < 4; quarter++) {
            double angle = quarter * Math.PI / 2.0;
            double dx = Math.cos(angle);
            double dy = Math.sin(angle);
            line(graphics, x + dx * CROSS_INNER, y + dy * CROSS_INNER, x + dx * CROSS_OUTER, y + dy * CROSS_OUTER,
                    thickness, colour);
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
