package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.Hopper;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/**
 * Lets hoppers on Happy Ghasts pick up items with Lithium too. It watches for items around a hopper's position, where
 * none of a ghast's ever are, instead of looking for them.
 */
@Mixin(HopperBlockEntity.class)
abstract class HopperBlockEntityMixin {
    @WrapOperation(method = "suckInItems", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/entity/HopperBlockEntity;getItemsAtAndAbove("
                    + "Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/block/entity/Hopper;)"
                    + "Ljava/util/List;"))
    private static List<ItemEntity> superhappyghast$lookAroundGhast(Level level, Hopper hopper,
            Operation<List<ItemEntity>> original) {
        return DeckRegion.at(level, hopper.getLevelX(), hopper.getLevelY(), hopper.getLevelZ()) != null
                ? HopperBlockEntity.getItemsAtAndAbove(level, hopper) : original.call(level, hopper);
    }
}
