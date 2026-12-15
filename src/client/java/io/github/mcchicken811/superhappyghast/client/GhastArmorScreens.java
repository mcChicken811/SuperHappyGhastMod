package io.github.mcchicken811.superhappyghast.client;

import io.github.mcchicken811.superhappyghast.armor.HappyGhastInventoryMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;

/** Opens the Happy Ghast equipment screen for a menu the server has started. */
public final class GhastArmorScreens {
    private GhastArmorScreens() {}

    /**
     * Shows the screen.
     *
     * @param minecraft the game client
     * @param menu the menu, already set as the player's open container
     * @param inventory the player's inventory
     */
    public static void open(Minecraft minecraft, HappyGhastInventoryMenu menu, Inventory inventory) {
        minecraft.gui.setScreen(new HappyGhastInventoryScreen(menu, inventory));
    }
}
