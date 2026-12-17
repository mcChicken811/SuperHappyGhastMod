package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.mcchicken811.superhappyghast.deck.DeckExplosion;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

/**
 * Lets explosions reach the blocks on Happy Ghasts. Vanilla then breaks them, drops them and lights further TNT. This
 * adds to what vanilla's search found instead of joining in, because Lithium has a search of its own.
 */
@Mixin(ServerExplosion.class)
// Vanilla initializes the shadowed fields.
@SuppressWarnings("NullAway.Init")
abstract class ServerExplosionMixin {
    @Shadow
    @Final
    private ServerLevel level;

    @Shadow
    @Final
    private ExplosionDamageCalculator damageCalculator;

    @ModifyExpressionValue(method = "explode", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/ServerExplosion;calculateExplodedPositions()Ljava/util/List;"))
    private List<BlockPos> superhappyghast$reachGhasts(List<BlockPos> original) {
        ServerExplosion explosion = (ServerExplosion) (Object) this;
        if (explosion.getBlockInteraction() == Explosion.BlockInteraction.KEEP) {
            return original;
        }
        List<BlockPos> onGhasts = DeckExplosion.reached(level, explosion, damageCalculator);
        if (onGhasts.isEmpty()) {
            return original;
        }
        List<BlockPos> all = new ArrayList<>(original);
        all.addAll(onGhasts);
        return all;
    }
}
