package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractBedBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Makes the rules for sleeping those of the place where the ghast is, for beds on Happy Ghasts. */
@Mixin(AbstractBedBlock.class)
abstract class AbstractBedBlockMixin {
    @ModifyVariable(method = "getBedRule", at = @At("HEAD"), argsOnly = true)
    private BlockPos superhappyghast$rulesAtGhast(BlockPos pos, @Local(argsOnly = true) Level level) {
        DeckRegion region = DeckRegion.at(level, pos);
        return region != null ? BlockPos.containing(region.centre(pos)) : pos;
    }
}
