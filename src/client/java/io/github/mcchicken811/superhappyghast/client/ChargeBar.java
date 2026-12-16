package io.github.mcchicken811.superhappyghast.client;

import io.github.mcchicken811.superhappyghast.charge.ChargeIndicator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.contextualbar.ContextualBar;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Draws a {@link ChargeIndicator} in the experience bar's place, exactly as vanilla draws a horse's jump bar.
 *
 * <p>It uses vanilla's {@link ContextualBar} layout and jump bar sprites, so resource packs restyle both bars alike.
 * Vanilla's own jump bar cannot be reused here because it reads the player's jumping mount directly.
 */
final class ChargeBar implements ContextualBar {
    private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("hud/jump_bar_background");
    private static final Identifier COOLDOWN = Identifier.withDefaultNamespace("hud/jump_bar_cooldown");
    private static final Identifier PROGRESS = Identifier.withDefaultNamespace("hud/jump_bar_progress");

    // Vanilla's bar has two halves of nine cells, each 9 pixels wide with a line between cells and two lines in the middle.
    // Only the last two cells are orange. This is the first of them, with the line after it.
    private static final int ORANGE_CELL = 162;
    private static final int CELL = 10;
    private static final int HALF = 91;

    private final Minecraft minecraft;
    private final ChargeIndicator indicator;

    ChargeBar(Minecraft minecraft, ChargeIndicator indicator) {
        this.minecraft = minecraft;
        this.indicator = indicator;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        int left = left(minecraft.getWindow());
        int top = top(minecraft.getWindow());
        graphics.blitSprite(GuiPipeline.TEXTURED, BACKGROUND, left, top, WIDTH, HEIGHT);
        if (indicator.coolingDown()) {
            graphics.blitSprite(GuiPipeline.TEXTURED, COOLDOWN, left, top, WIDTH, HEIGHT);
        } else {
            int progress = Mth.lerpDiscrete(indicator.charge(), 0, WIDTH);
            if (indicator.orange()) {
                orange(graphics, left, top, progress);
            } else if (progress > 0) {
                graphics.blitSprite(GuiPipeline.TEXTURED, PROGRESS, WIDTH, HEIGHT, 0, 0, left, top, progress, HEIGHT);
            }
        }
    }

    // Repeats the orange cell along the bar, so resource packs apply here too.
    private static void orange(GuiGraphicsExtractor graphics, int left, int top, int progress) {
        piece(graphics, left, top, progress, 0, 0, 1);
        for (int half = 0; half <= HALF; half += HALF) {
            for (int x = half + 1; x < half + HALF - 1; x += CELL) {
                // Short of the bar's end, which has its corners cut.
                piece(graphics, left, top, progress, ORANGE_CELL, x, Math.min(CELL, WIDTH - 1 - x));
            }
        }
        // The second line in the middle, and the bar's own end.
        piece(graphics, left, top, progress, ORANGE_CELL + CELL - 1, HALF, 1);
        piece(graphics, left, top, progress, WIDTH - 1, WIDTH - 1, 1);
    }

    private static void piece(GuiGraphicsExtractor graphics, int left, int top, int progress, int from, int to, int width) {
        int shown = Math.min(width, progress - to);
        if (shown > 0) {
            graphics.blitSprite(GuiPipeline.TEXTURED, PROGRESS, WIDTH, HEIGHT, from, 0, left + to, top, shown, HEIGHT);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
    }
}
