package io.github.mcchicken811.superhappyghast.armor;

import net.fabricmc.fabric.api.item.v1.EnchantingContext;
import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * A piece of Happy Ghast armour, which takes the enchantments in {@link GhastArmor#ENCHANTMENTS}.
 *
 * <p>The pieces are in vanilla's tag for enchantable armour, so Unbreaking is as weak on them as on the player's. Its
 * tag for what Unbreaking goes on doesn't fit, because that is also the one for Mending, which does nothing for a ghast,
 * as mobs don't collect experience.
 */
final class GhastArmorItem extends Item {
    GhastArmorItem(Properties properties) {
        super(properties);
    }

    // Asked by the enchanting table, the anvil and the enchant command. The table never offers curses by itself.
    @Override
    public boolean canBeEnchantedWith(ItemStack stack, Holder<Enchantment> enchantment, EnchantingContext context) {
        return enchantment.is(GhastArmor.ENCHANTMENTS) || super.canBeEnchantedWith(stack, enchantment, context);
    }
}
