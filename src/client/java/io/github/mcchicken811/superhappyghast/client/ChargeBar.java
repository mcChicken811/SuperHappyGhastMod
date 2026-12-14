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
            if (progress > 0) {
                graphics.blitSprite(GuiPipeline.TEXTURED, PROGRESS, WIDTH, HEIGHT, 0, 0, left, top, progress, HEIGHT);
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
    }
}
