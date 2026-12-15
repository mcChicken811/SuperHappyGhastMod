package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Accepts clicks on deck blocks, although their region is above the world's height limit, and doesn't take someone
 * standing on them for a cheater who floats.
 */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerGamePacketListenerImplMixin {
    @ModifyExpressionValue(method = "handleUseItemOn", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;getMaxY()I"))
    private int superhappyghast$useAboveLimit(int maxY, @Local(argsOnly = true) ServerboundUseItemOnPacket packet) {
        return DeckRegion.inRegions(packet.hitResult().getBlockPos().getY()) ? Integer.MAX_VALUE : maxY;
    }

    @ModifyReturnValue(method = "noBlocksAround", at = @At("RETURN"))
    private boolean superhappyghast$standsOnGhast(boolean original, Entity entity) {
        return original && DeckBlocks.near(entity.level(), entity.getBoundingBox().inflate(0.0625)
                .expandTowards(0.0, -0.55, 0.0)).isEmpty();
    }
}
