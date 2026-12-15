package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Finds the side of a deck sign the player is on, to write on that side. */
@Mixin(SignBlockEntity.class)
abstract class SignBlockEntityMixin {
    @WrapOperation(method = "getSlotPlayerIsFacing", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getX()D"))
    private double superhappyghast$playerX(Player player, Operation<Double> original) {
        return superhappyghast$besideSign(player, new Vec3(original.call(player), player.getY(), player.getZ())).x;
    }

    @WrapOperation(method = "getSlotPlayerIsFacing", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getZ()D"))
    private double superhappyghast$playerZ(Player player, Operation<Double> original) {
        return superhappyghast$besideSign(player, new Vec3(player.getX(), player.getY(), original.call(player))).z;
    }

    @Unique
    private Vec3 superhappyghast$besideSign(Player player, Vec3 position) {
        return DeckRegion.nextTo(player.level(), ((SignBlockEntity) (Object) this).getBlockPos(), position);
    }
}
