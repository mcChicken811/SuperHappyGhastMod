package io.github.mcchicken811.superhappyghast.shield;

import net.minecraft.world.item.ItemStack;

/**
 * The raised shield that faces an attack on a ghast. While vanilla works out the damage, the ghast passes it off as the item
 * it blocks with.
 *
 * @param slot the shield's slot
 * @param shield the shield
 * @param yaw which way the ghast would have to look for vanilla to measure the attack's angle from this shield's side
 */
public record ShieldBlock(int slot, ItemStack shield, float yaw) {}
