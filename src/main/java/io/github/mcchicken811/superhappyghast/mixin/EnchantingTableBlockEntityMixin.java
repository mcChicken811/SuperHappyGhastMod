package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.EnchantingTableBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Turns the book of an enchanting table on a deck toward the player. */
@Mixin(EnchantingTableBlockEntity.class)
abstract class EnchantingTableBlockEntityMixin {
    @WrapOperation(method = "bookAnimationTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getX()D"))
    private static double superhappyghast$playerX(Player player, Operation<Double> original,
            @Local(argsOnly = true) BlockPos table) {
        return DeckRegion.nextTo(player.level(), table,
                new Vec3(original.call(player), player.getY(), player.getZ())).x;
    }

    @WrapOperation(method = "bookAnimationTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getZ()D"))
    private static double superhappyghast$playerZ(Player player, Operation<Double> original,
            @Local(argsOnly = true) BlockPos table) {
        return DeckRegion.nextTo(player.level(), table,
                new Vec3(player.getX(), player.getY(), original.call(player))).z;
    }
}
