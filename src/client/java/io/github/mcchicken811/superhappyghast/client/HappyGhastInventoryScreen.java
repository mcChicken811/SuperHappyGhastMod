package io.github.mcchicken811.superhappyghast.client;

import io.github.mcchicken811.superhappyghast.armor.HappyGhastInventoryMenu;
import io.github.mcchicken811.superhappyghast.shield.ShieldSlot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A Happy Ghast's equipment screen in the horse screen's style: a harness slot where the saddle goes, an armour slot
 * below it, and the ghast in a portrait box ringed by its eleven shield slots, front at the top. The gap in the top
 * row is the mouth's position, which takes no shield.
 *
 * <p>Vanilla's mount screen draws mounts at a fixed 17 pixels per block, which would crop a 4-block ghast, so this
 * screen draws its own layout with a smaller portrait. The panel is taller than the horse's to fit the shields: it
 * reuses the horse texture's top, a plain row stretched down, and its inventory section.
 */
final class HappyGhastInventoryScreen extends AbstractContainerScreen<HappyGhastInventoryMenu> {
    private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("textures/gui/container/horse.png");
    private static final Identifier SLOT = Identifier.withDefaultNamespace("container/slot");
    private static final int WIDTH = 176;
    private static final int HEIGHT = HappyGhastInventoryMenu.INVENTORY_Y + 82;
    // The horse texture: a plain row to stretch, and where its inventory section starts.
    private static final int PLAIN_ROW = 10;
    private static final int HORSE_TOP_ROWS = 17;
    private static final int HORSE_INVENTORY_LABEL_Y = 72;
    private static final int HORSE_HEIGHT = 166;
    // Pixels per block that fit a 4-block ghast and its shields in the portrait box.
    private static final float PORTRAIT_SCALE = 5.5F;

    HappyGhastInventoryScreen(HappyGhastInventoryMenu menu, Inventory inventory) {
        super(menu, inventory, menu.ghast().getDisplayName(), WIDTH, HEIGHT);
    }

    // Empty shield slots name their side, such as "Front shield".
    @Override
    protected void updateSlotWidgets() {
        List<SlotWidget> widgets = new ArrayList<>();
        for (Slot slot : menu.slots) {
            widgets.add(new SlotWidget(slot, minecraft, imageWidth, leftPos, topPos,
                    SlotWidget.defaultTooltipWithCustomEmpty(minecraft, HappyGhastInventoryScreen::emptyTooltip)));
        }
        setSlotWidgets(widgets);
    }

    private static @Nullable Tooltip emptyTooltip(Slot slot) {
        return slot instanceof ShieldSlot shield
                ? Tooltip.create(Component.translatable(shield.side().translationKey()))
                : null;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        int left = (width - imageWidth) / 2;
        int top = (height - imageHeight) / 2;
        int inventoryLabelTop = HappyGhastInventoryMenu.INVENTORY_Y - (84 - HORSE_INVENTORY_LABEL_Y);
        graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, left, top, 0.0F, 0.0F, imageWidth, HORSE_TOP_ROWS, 256, 256);
        for (int y = HORSE_TOP_ROWS; y < inventoryLabelTop; y++) {
            graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, left, top + y, 0.0F, PLAIN_ROW, imageWidth, 1, 256, 256);
        }
        graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, left, top + inventoryLabelTop, 0.0F, HORSE_INVENTORY_LABEL_Y,
                imageWidth, HORSE_HEIGHT - HORSE_INVENTORY_LABEL_Y, 256, 256);
        // The harness and armour slots come first, then the shields. The player's slots are in the texture.
        for (int i = 0; i < menu.slots.size(); i++) {
            Slot slot = menu.slots.get(i);
            if (i < 2 || slot instanceof ShieldSlot) {
                graphics.blitSprite(GuiPipeline.TEXTURED, SLOT, left + slot.x - 1, top + slot.y - 1, 18, 18);
            }
        }
        int boxLeft = left + HappyGhastInventoryMenu.PORTRAIT_X - 1;
        int boxTop = top + HappyGhastInventoryMenu.PORTRAIT_Y - 1;
        int boxSize = HappyGhastInventoryMenu.PORTRAIT_SIZE;
        graphics.fill(boxLeft, boxTop, boxLeft + boxSize, boxTop + boxSize, 0xFF000000);
        EntityPortraitWidget.extractEntityInInventoryFollowsMouse(graphics, boxLeft, boxTop, boxLeft + boxSize,
                boxTop + boxSize, PORTRAIT_SCALE, 0.25F, menu.ghast());
    }
}
