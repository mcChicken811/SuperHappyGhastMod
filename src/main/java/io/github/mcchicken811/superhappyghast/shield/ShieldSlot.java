package io.github.mcchicken811.superhappyghast.shield;

import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** One of the eleven shield slots in a Happy Ghast's equipment screen. It holds one shield. */
public final class ShieldSlot extends Slot {
    /** The empty-slot icon, the same shield outline vanilla shows in the off-hand slot. */
    public static final Identifier EMPTY_ICON = Identifier.withDefaultNamespace("container/slot/shield");

    private final int shieldSlot;

    /**
     * Creates the slot.
     *
     * @param shields the ghast's shields, one container slot per mountable position
     * @param index the container slot
     * @param shieldSlot the shield slot, numbered as in {@link ShieldSide}
     * @param x the slot's x position in the screen
     * @param y the slot's y position in the screen
     */
    public ShieldSlot(Container shields, int index, int shieldSlot, int x, int y) {
        super(shields, index, x, y, Slot.Section.EQUIPMENT);
        this.shieldSlot = shieldSlot;
    }

    /**
     * Returns the side this slot mounts its shield on.
     *
     * @return the side
     */
    public ShieldSide side() {
        return ShieldSide.of(shieldSlot);
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return GhastShields.isShield(stack);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public Identifier getNoItemIcon() {
        return EMPTY_ICON;
    }
}
