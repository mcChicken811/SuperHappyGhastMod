package io.github.mcchicken811.superhappyghast.armor;

import net.minecraft.world.entity.animal.happyghast.HappyGhast;

/** Added to server players by a mixin, so they can open a Happy Ghast's equipment screen. */
public interface GhastInventoryOpener {
    /**
     * Opens the ghast's equipment screen the way vanilla opens a horse's.
     *
     * @param ghast the ghast to show
     */
    void superhappyghast$openHappyGhastInventory(HappyGhast ghast);
}
