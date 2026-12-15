package io.github.mcchicken811.superhappyghast.mixin;

import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads an arrow's base damage, which vanilla keeps private, to work out a deflecting shield's wear. */
@Mixin(AbstractArrow.class)
public interface AbstractArrowAccessor {
    /**
     * Returns the arrow's base damage.
     *
     * @return the base damage before speed and enchantments
     */
    @Accessor("baseDamage")
    double superhappyghast$baseDamage();
}
