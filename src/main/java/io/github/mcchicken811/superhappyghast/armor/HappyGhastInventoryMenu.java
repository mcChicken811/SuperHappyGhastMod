package io.github.mcchicken811.superhappyghast.armor;

import io.github.mcchicken811.superhappyghast.shield.ShieldMountContainer;
import io.github.mcchicken811.superhappyghast.shield.ShieldSide;
import io.github.mcchicken811.superhappyghast.shield.ShieldSlot;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractMountInventoryMenu;
import net.minecraft.world.inventory.ArmorSlot;
import net.minecraft.world.item.ItemStack;

/**
 * A Happy Ghast's equipment screen, laid out like a horse's: the harness where a horse's saddle goes and the armour
 * where a horse's armour goes. Both slots edit the ghast's equipment directly. Eleven shield slots surround the
 * portrait like a map with the ghast facing up: front above, back below, left and right beside it. The front's
 * middle position, in front of the mouth, is left empty.
 *
 * <p>It builds on vanilla's mount menu, so shift-clicking, validity checks and the mount screen packet work as they
 * do for horses. The shields take the place of a horse's chest, so shift-clicking a shield fills the first free
 * shield slot.
 */
public final class HappyGhastInventoryMenu extends AbstractMountInventoryMenu {
    private static final Identifier HARNESS_SLOT_SPRITE = Identifier.withDefaultNamespace("container/slot/saddle");
    private static final Identifier ARMOR_SLOT_SPRITE = Identifier.withDefaultNamespace("container/slot/chestplate");

    /** Left edge of the portrait box, inside the shield slots. */
    public static final int PORTRAIT_X = 71;
    /** Top edge of the portrait box. */
    public static final int PORTRAIT_Y = 36;
    /** Width and height of the portrait box, the space of three slots. */
    public static final int PORTRAIT_SIZE = 3 * 18;
    /** Top edge of the player's inventory, moved down to make room for the shields. */
    public static final int INVENTORY_Y = 122;

    private final HappyGhast ghast;

    /**
     * Creates the menu on either side.
     *
     * @param containerId the menu's window id
     * @param playerInventory the viewing player's inventory
     * @param ghast the ghast whose equipment is shown
     */
    public HappyGhastInventoryMenu(int containerId, Inventory playerInventory, HappyGhast ghast) {
        this(containerId, playerInventory, ghast.level().isClientSide() ? new ClientShields()
                : new ShieldMountContainer(ghast), ghast);
    }

    private HappyGhastInventoryMenu(int containerId, Inventory playerInventory, Container mountInventory,
            HappyGhast ghast) {
        super(containerId, playerInventory, mountInventory, ghast);
        this.ghast = ghast;
        addSlot(new ArmorSlot(ghast.createEquipmentSlotContainer(EquipmentSlot.BODY), ghast, EquipmentSlot.BODY, 0,
                8, 18, HARNESS_SLOT_SPRITE));
        addSlot(new ArmorSlot(ghast.createEquipmentSlotContainer(GhastArmor.SLOT), ghast, GhastArmor.SLOT, 0, 8, 36,
                ARMOR_SLOT_SPRITE) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(GhastArmor.TAG) && super.mayPlace(stack);
            }
        });
        // The mouth's position has no slot, leaving a gap above the portrait.
        for (int index = 0; index < ShieldSide.MOUNTABLE; index++) {
            int slot = ShieldSide.mountableSlot(index);
            addSlot(new ShieldSlot(mountInventory, index, slot, slotX(slot), slotY(slot)));
        }
        addStandardInventorySlots(playerInventory, 8, INVENTORY_Y);
    }

    /**
     * Returns the ghast this menu edits.
     *
     * @return the ghast
     */
    public HappyGhast ghast() {
        return ghast;
    }

    /**
     * Returns where a shield slot sits in the screen.
     *
     * @param slot the shield slot
     * @return the slot's x position
     */
    public static int slotX(int slot) {
        int position = ShieldSide.position(slot);
        return switch (ShieldSide.of(slot)) {
            case FRONT, BACK -> PORTRAIT_X + position * 18;
            case LEFT -> PORTRAIT_X - 18;
            case RIGHT -> PORTRAIT_X + PORTRAIT_SIZE;
        };
    }

    /**
     * Returns where a shield slot sits in the screen.
     *
     * @param slot the shield slot
     * @return the slot's y position
     */
    public static int slotY(int slot) {
        int position = ShieldSide.position(slot);
        return switch (ShieldSide.of(slot)) {
            case FRONT -> PORTRAIT_Y - 18;
            case BACK -> PORTRAIT_Y + PORTRAIT_SIZE;
            case LEFT, RIGHT -> PORTRAIT_Y + position * 18;
        };
    }

    @Override
    protected boolean hasInventoryChanged(Container container) {
        return false;
    }

    /** The client's copy of the shields, which the menu fills from the server. */
    private static final class ClientShields extends SimpleContainer {
        ClientShields() {
            super(ShieldSide.MOUNTABLE);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }
}
