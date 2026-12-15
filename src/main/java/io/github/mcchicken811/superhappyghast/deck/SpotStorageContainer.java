package io.github.mcchicken811.superhappyghast.deck;

import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** A live view of one deck spot's stored items. Every change is written back to the ghast and saved with it. */
final class SpotStorageContainer implements Container {
    private final HappyGhast ghast;
    private final DeckSpot spot;
    private final int size;

    SpotStorageContainer(HappyGhast ghast, DeckSpot spot, int size) {
        this.ghast = ghast;
        this.spot = spot;
        this.size = size;
    }

    private List<ItemStack> items() {
        return GhastDeck.storage(ghast).get(spot, size);
    }

    private void write(List<ItemStack> items) {
        ghast.setAttached(GhastDeck.STORAGE, GhastDeck.storage(ghast).with(spot, items));
    }

    @Override
    public int getContainerSize() {
        return size;
    }

    @Override
    public boolean isEmpty() {
        return items().stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return items().get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        List<ItemStack> items = items();
        ItemStack taken = ContainerHelper.removeItem(items, slot, count);
        write(items);
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        List<ItemStack> items = items();
        ItemStack taken = ContainerHelper.takeItem(items, slot);
        write(items);
        return taken;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        List<ItemStack> items = items();
        items.set(slot, stack);
        write(items);
    }

    // Callers may have changed a stack in place, so write the slots back.
    @Override
    public void setChanged() {
        write(items());
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void clearContent() {
        write(List.of());
    }
}
