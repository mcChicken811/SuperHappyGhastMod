package io.github.mcchicken811.superhappyghast.shield;

import net.minecraft.world.Container;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * A live view of a ghast's mounted shields for its equipment menu on the server. Every change is written back to
 * the ghast, which syncs it to clients. Container slots skip the mouth's position, so index n is
 * {@link ShieldSide#mountableSlot} n.
 */
public final class ShieldMountContainer implements Container {
    private final HappyGhast ghast;

    /**
     * Creates the view.
     *
     * @param ghast the ghast, on the server
     */
    public ShieldMountContainer(HappyGhast ghast) {
        this.ghast = ghast;
    }

    @Override
    public int getContainerSize() {
        return ShieldSide.MOUNTABLE;
    }

    @Override
    public boolean isEmpty() {
        return !GhastShields.mounts(ghast).any();
    }

    @Override
    public ItemStack getItem(int index) {
        return GhastShields.mounts(ghast).get(ShieldSide.mountableSlot(index));
    }

    @Override
    public ItemStack removeItem(int index, int count) {
        ItemStack stack = getItem(index);
        if (stack.isEmpty() || count <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = stack.copyWithCount(Math.min(count, stack.getCount()));
        ItemStack rest = stack.copyWithCount(stack.getCount() - taken.getCount());
        GhastShields.setShield(ghast, ShieldSide.mountableSlot(index), rest.isEmpty() ? ItemStack.EMPTY : rest);
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int index) {
        ItemStack stack = getItem(index);
        GhastShields.setShield(ghast, ShieldSide.mountableSlot(index), ItemStack.EMPTY);
        return stack;
    }

    @Override
    public void setItem(int index, ItemStack stack) {
        GhastShields.setShield(ghast, ShieldSide.mountableSlot(index), stack);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean canPlaceItem(int index, ItemStack stack) {
        return GhastShields.isShield(stack);
    }

    // Callers may have changed a stack in place, so write the slots back to sync them.
    @Override
    public void setChanged() {
        ghast.setAttached(GhastShields.MOUNTS, new ShieldMounts(GhastShields.mounts(ghast).stacks()));
    }

    @Override
    public boolean stillValid(Player player) {
        return ghast.isAlive();
    }

    @Override
    public void clearContent() {
        ghast.setAttached(GhastShields.MOUNTS, ShieldMounts.EMPTY);
    }
}
