package io.github.mcchicken811.superhappyghast.client;

import io.github.mcchicken811.superhappyghast.armor.HappyGhastInventoryMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * A Happy Ghast's equipment screen, drawn like vanilla's horse screen: the horse background, a harness slot where the
 * saddle goes, an armour slot below it and the ghast in the portrait box.
 *
 * <p>Vanilla's mount screen draws mounts at a fixed 17 pixels per block, which would crop a 4-block ghast, so this
 * screen draws the same layout with a smaller portrait.
 */
final class HappyGhastInventoryScreen extends AbstractContainerScreen<HappyGhastInventoryMenu> {
    private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("textures/gui/container/horse.png");
    private static final Identifier SLOT = Identifier.withDefaultNamespace("container/slot");
    // Pixels per block that fit a 4-block ghast in the 52-pixel portrait box.
    private static final float PORTRAIT_SCALE = 5.5F;

    HappyGhastInventoryScreen(HappyGhastInventoryMenu menu, Inventory inventory) {
        super(menu, inventory, menu.ghast().getDisplayName());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        int left = (width - imageWidth) / 2;
        int top = (height - imageHeight) / 2;
        graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, left, top, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        graphics.blitSprite(GuiPipeline.TEXTURED, SLOT, left + 7, top + 17, 18, 18);
        graphics.blitSprite(GuiPipeline.TEXTURED, SLOT, left + 7, top + 35, 18, 18);
        EntityPortraitWidget.extractEntityInInventoryFollowsMouse(graphics, left + 26, top + 18, left + 78, top + 70,
                PORTRAIT_SCALE, 0.25F, menu.ghast());
    }
}
