package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.mcchicken811.superhappyghast.deck.DeckBlock;
import io.github.mcchicken811.superhappyghast.deck.DeckCell;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockEventPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Moves what Happy Ghasts' deck blocks do from their cells, far above the world, to the ghast. */
@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
    // Vanilla queues these until the position's chunk ticks, which a cell's never does.
    @Inject(method = "blockEvent", at = @At("HEAD"), cancellable = true)
    private void superhappyghast$deckEvent(BlockPos pos, Block block, int a, int b, CallbackInfo ci) {
        ServerLevel level = (ServerLevel) (Object) this;
        DeckCell cell = DeckCell.at(level, pos);
        if (cell == null) {
            return;
        }
        ci.cancel();
        DeckBlock deckBlock = cell.block();
        if (deckBlock != null && deckBlock.event(block, a, b)) {
            level.getServer().getPlayerList().broadcast(null, pos.getX(), pos.getY(), pos.getZ(), 64.0,
                    level.dimension(), new ClientboundBlockEventPacket(pos, block, a, b));
        }
    }

    @Inject(method = "sendBlockUpdated", at = @At("HEAD"), cancellable = true)
    private void superhappyghast$syncDeckBlock(BlockPos pos, BlockState old, BlockState current, int flags,
            CallbackInfo ci) {
        DeckCell cell = DeckCell.at((ServerLevel) (Object) this, pos);
        if (cell != null) {
            ci.cancel();
            DeckBlock block = cell.block();
            if (block != null) {
                block.markDirty();
            }
        }
    }

    // Dropped items, experience and anything else a deck block makes.
    @Inject(method = "addEntity", at = @At("HEAD"))
    private void superhappyghast$spawnAtGhast(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        DeckCell cell = DeckCell.at((ServerLevel) (Object) this, entity.getX(), entity.getY(), entity.getZ());
        if (cell != null) {
            Vec3 at = cell.toWorld(entity.getX(), entity.getY(), entity.getZ());
            entity.snapTo(at.x, at.y, at.z, entity.getYRot(), entity.getXRot());
        }
    }

    // The packet keeps the cell's position, which the client turns into the ghast's. Only the range check moves.
    @WrapMethod(method = "sendParticles(Lnet/minecraft/server/level/ServerPlayer;ZDDD"
            + "Lnet/minecraft/network/protocol/Packet;)Z")
    private boolean superhappyghast$sendDeckParticles(ServerPlayer player, boolean farAway, double x, double y,
            double z, Packet<?> packet, Operation<Boolean> original) {
        DeckCell cell = DeckCell.at((ServerLevel) (Object) this, x, y, z);
        if (cell == null) {
            return original.call(player, farAway, x, y, z, packet);
        }
        Vec3 at = cell.toWorld(x, y, z);
        return original.call(player, farAway, at.x, at.y, at.z, packet);
    }
}
