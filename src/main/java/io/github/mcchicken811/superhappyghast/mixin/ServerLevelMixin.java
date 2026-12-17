package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.mcchicken811.superhappyghast.deck.DeckBlock;
import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import io.github.mcchicken811.superhappyghast.deck.DeckTicks;
import io.github.mcchicken811.superhappyghast.deck.DeckVibrations;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockDestructionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockEventData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Moves what Happy Ghasts' deck blocks do from their regions, far above the world, to the ghast. */
@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
    // As far as vanilla shows the cracks of a block in the world.
    @Unique
    private static final double CRACK_RANGE = 32.0;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void superhappyghast$linkTicks(CallbackInfo ci) {
        ServerLevel level = (ServerLevel) (Object) this;
        ((DeckTicks) level.getBlockTicks()).superhappyghast$setLevel(level);
        ((DeckTicks) level.getFluidTicks()).superhappyghast$setLevel(level);
    }

    // Vanilla queues these until the position's chunk ticks, which a region's never does.
    @Inject(method = "blockEvent", at = @At("HEAD"), cancellable = true)
    private void superhappyghast$deckEvent(BlockPos pos, Block block, int a, int b, CallbackInfo ci) {
        ServerLevel level = (ServerLevel) (Object) this;
        DeckRegion region = DeckRegion.at(level, pos);
        if (region == null) {
            return;
        }
        ci.cancel();
        DeckBlocks.of(region.ghast()).queue(new BlockEventData(pos.immutable(), block, a, b));
    }

    @Inject(method = "sendBlockUpdated", at = @At("HEAD"), cancellable = true)
    private void superhappyghast$syncDeckBlock(BlockPos pos, BlockState old, BlockState current, int flags,
            CallbackInfo ci) {
        DeckRegion region = DeckRegion.at((ServerLevel) (Object) this, pos);
        if (region != null) {
            ci.cancel();
            DeckBlock block = region.block(pos);
            if (block != null) {
                block.markDirty();
            }
        }
    }

    // Sculk sensors on ghasts listen too, and everyone in the world hears a ghast's blocks where the ghast is.
    @WrapMethod(method = "gameEvent")
    private void superhappyghast$tellGhasts(Holder<GameEvent> event, Vec3 position, GameEvent.Context context,
            Operation<Void> original) {
        original.call(event, DeckVibrations.post((ServerLevel) (Object) this, event, position, context), context);
    }

    // Others see how far a miner has got if they are near the ghast.
    @Inject(method = "destroyBlockProgress", at = @At("HEAD"), cancellable = true)
    private void superhappyghast$showCracksNearGhast(int id, BlockPos pos, int progress, CallbackInfo ci) {
        ServerLevel level = (ServerLevel) (Object) this;
        DeckRegion region = DeckRegion.at(level, pos);
        if (region == null) {
            return;
        }
        ci.cancel();
        Vec3 at = region.centre(pos);
        for (ServerPlayer player : level.players()) {
            if (player.getId() != id && player.distanceToSqr(at) < Mth.square(CRACK_RANGE)) {
                player.connection.send(new ClientboundBlockDestructionPacket(id, pos, progress));
            }
        }
    }

    // Dropped items, experience and anything else a deck block makes.
    @Inject(method = "addEntity", at = @At("HEAD"))
    private void superhappyghast$spawnAtGhast(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        DeckRegion region = DeckRegion.at((ServerLevel) (Object) this, entity.getX(), entity.getY(), entity.getZ());
        if (region != null) {
            Vec3 at = region.toWorld(entity.getX(), entity.getY(), entity.getZ());
            entity.snapTo(at.x, at.y, at.z, entity.getYRot(), entity.getXRot());
            entity.setDeltaMovement(region.directionToWorld(entity.getDeltaMovement()));
        }
    }

    // The packet keeps the region's position, which the client turns into the ghast's. Only the range check moves.
    @WrapMethod(method = "sendParticles(Lnet/minecraft/server/level/ServerPlayer;ZDDD"
            + "Lnet/minecraft/network/protocol/Packet;)Z")
    private boolean superhappyghast$sendDeckParticles(ServerPlayer player, boolean farAway, double x, double y,
            double z, Packet<?> packet, Operation<Boolean> original) {
        DeckRegion region = DeckRegion.at((ServerLevel) (Object) this, x, y, z);
        if (region == null) {
            return original.call(player, farAway, x, y, z, packet);
        }
        Vec3 at = region.toWorld(x, y, z);
        return original.call(player, farAway, at.x, at.y, at.z, packet);
    }
}
