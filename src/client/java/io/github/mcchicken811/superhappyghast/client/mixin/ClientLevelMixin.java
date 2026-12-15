package io.github.mcchicken811.superhappyghast.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Moves the sounds and particles of Happy Ghasts' deck blocks from their regions, far above the world, to the ghast. */
@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
    @WrapMethod(method = "playSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZJ)V")
    private void superhappyghast$playAtGhast(double x, double y, double z, SoundEvent sound, SoundSource source,
            float volume, float pitch, boolean distanceDelay, long seed, Operation<Void> original) {
        DeckRegion region = DeckRegion.at((ClientLevel) (Object) this, x, y, z);
        Vec3 at = region != null ? region.toWorld(x, y, z) : new Vec3(x, y, z);
        original.call(at.x, at.y, at.z, sound, source, volume, pitch, distanceDelay, seed);
    }

    @WrapMethod(method = "doAddParticle")
    private void superhappyghast$addAtGhast(ParticleOptions particle, boolean overrideLimiter, boolean alwaysShow,
            double x, double y, double z, double dx, double dy, double dz, Operation<Void> original) {
        DeckRegion region = DeckRegion.at((ClientLevel) (Object) this, x, y, z);
        if (region == null) {
            original.call(particle, overrideLimiter, alwaysShow, x, y, z, dx, dy, dz);
            return;
        }
        Vec3 at = region.toWorld(x, y, z);
        Vec3 speed = region.directionToWorld(new Vec3(dx, dy, dz));
        original.call(particle, overrideLimiter, alwaysShow, at.x, at.y, at.z, speed.x, speed.y, speed.z);
    }

    // The sound of mining goes straight to the sound engine.
    @ModifyVariable(method = "playBreakingSound", at = @At("HEAD"), argsOnly = true)
    private BlockPos superhappyghast$mineOnGhast(BlockPos pos) {
        DeckRegion region = DeckRegion.at((ClientLevel) (Object) this, pos);
        return region != null ? BlockPos.containing(region.centre(pos)) : pos;
    }

    // There is no chunk to redraw.
    @WrapMethod(method = "sendBlockUpdated")
    private void superhappyghast$skipDeckRedraw(BlockPos pos, BlockState old, BlockState current, int flags,
            Operation<Void> original) {
        if (!DeckRegion.inRegions(pos.getY())) {
            original.call(pos, old, current, flags);
        }
    }
}
