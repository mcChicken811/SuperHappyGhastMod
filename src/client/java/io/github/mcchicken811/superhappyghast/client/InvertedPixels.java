package io.github.mcchicken811.superhappyghast.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.mcchicken811.superhappyghast.flight.CrosshairPixels;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import org.jspecify.annotations.Nullable;

/**
 * Inverts the colours behind some pixels, with the blending of vanilla's crosshair. It is one HUD element, so nothing
 * can come between its parts or draw them in another order.
 *
 * @param pixels the pixels, in the window's own resolution
 * @param guiScale how many of them make up a GUI pixel
 * @param pose the GUI's transform
 * @param scissorArea the area to draw in, or null for everywhere
 * @param bounds the area it covers, or null if nothing is in view
 */
record InvertedPixels(CrosshairPixels pixels, int guiScale, Matrix3x2fc pose, @Nullable ScreenRectangle scissorArea,
        @Nullable ScreenRectangle bounds) implements GuiElementRenderState {
    // Vanilla's blend inverts in proportion to the colour drawn, so white inverts fully.
    private static final int WHITE = 0xFFFFFFFF;

    static void draw(GuiGraphicsExtractor graphics, CrosshairPixels pixels, int guiScale) {
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle scissor = graphics.scissorStack.peek();
        ScreenRectangle screen = new ScreenRectangle(0, 0, graphics.guiWidth(), graphics.guiHeight())
                .transformMaxBounds(pose);
        graphics.guiRenderState.addGuiElement(new InvertedPixels(pixels, guiScale, pose, scissor,
                scissor != null ? scissor.intersection(screen) : screen));
    }

    @Override
    public GuiPipeline pipeline() {
        return GuiPipeline.INVERT;
    }

    @Override
    public TextureSetup textureSetup() {
        return TextureSetup.noTexture();
    }

    @Override
    public void buildVertices(VertexConsumer vertices) {
        float scale = guiScale;
        pixels.forEachRun((row, from, to) -> {
            vertices.addVertexWith2DPose(pose, from / scale, row / scale).setColor(WHITE);
            vertices.addVertexWith2DPose(pose, from / scale, (row + 1) / scale).setColor(WHITE);
            vertices.addVertexWith2DPose(pose, to / scale, (row + 1) / scale).setColor(WHITE);
            vertices.addVertexWith2DPose(pose, to / scale, row / scale).setColor(WHITE);
        });
    }
}
