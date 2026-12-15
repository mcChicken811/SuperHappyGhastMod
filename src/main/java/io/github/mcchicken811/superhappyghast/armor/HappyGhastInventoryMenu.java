package io.github.mcchicken811.superhappyghast.armor;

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
 * where a horse's armour goes. Both slots edit the ghast's equipment directly.
 *
 * <p>It builds on vanilla's mount menu, so shift-clicking, validity checks and the mount screen packet work as they
 * do for horses. The ghast has no chest, so the mount container is empty.
 */
public final class HappyGhastInventoryMenu extends AbstractMountInventoryMenu {
    private static final Identifier HARNESS_SLOT_SPRITE = Identifier.withDefaultNamespace("container/slot/saddle");
    private static final Identifier ARMOR_SLOT_SPRITE = Identifier.withDefaultNamespace("container/slot/chestplate");

    private final HappyGhast ghast;

    /**
     * Creates the menu on either side.
     *
     * @param containerId the menu's window id
     * @param playerInventory the viewing player's inventory
     * @param ghast the ghast whose equipment is shown
     */
    public HappyGhastInventoryMenu(int containerId, Inventory playerInventory, HappyGhast ghast) {
        this(containerId, playerInventory, new SimpleContainer(0), ghast);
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
        addStandardInventorySlots(playerInventory, 8, 84);
    }

    /**
     * Returns the ghast this menu edits.
     *
     * @return the ghast
     */
    public HappyGhast ghast() {
        return ghast;
    }

    @Override
    protected boolean hasInventoryChanged(Container container) {
        return false;
    }
}
