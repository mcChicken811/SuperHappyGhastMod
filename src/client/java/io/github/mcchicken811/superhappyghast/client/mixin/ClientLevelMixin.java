package io.github.mcchicken811.superhappyghast.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.mcchicken811.superhappyghast.deck.DeckCell;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;

/** Moves the sounds and particles of Happy Ghasts' deck blocks from their cells, far above the world, to the ghast. */
@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
    // Sound packets round such large coordinates, so deck blocks sound from their centre.
    @WrapMethod(method = "playSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZJ)V")
    private void superhappyghast$playAtGhast(double x, double y, double z, SoundEvent sound, SoundSource source,
            float volume, float pitch, boolean distanceDelay, long seed, Operation<Void> original) {
        DeckCell cell = DeckCell.at((ClientLevel) (Object) this, x, y, z);
        Vec3 at = cell != null ? cell.centre() : new Vec3(x, y, z);
        original.call(at.x, at.y, at.z, sound, source, volume, pitch, distanceDelay, seed);
    }

    @WrapMethod(method = "doAddParticle")
    private void superhappyghast$addAtGhast(ParticleOptions particle, boolean overrideLimiter, boolean alwaysShow,
            double x, double y, double z, double dx, double dy, double dz, Operation<Void> original) {
        DeckCell cell = DeckCell.at((ClientLevel) (Object) this, x, y, z);
        if (cell == null) {
            original.call(particle, overrideLimiter, alwaysShow, x, y, z, dx, dy, dz);
            return;
        }
        Vec3 at = cell.toWorld(x, y, z);
        Vec3 speed = cell.directionToWorld(new Vec3(dx, dy, dz));
        original.call(particle, overrideLimiter, alwaysShow, at.x, at.y, at.z, speed.x, speed.y, speed.z);
    }

    // There is no chunk to redraw.
    @WrapMethod(method = "sendBlockUpdated")
    private void superhappyghast$skipDeckRedraw(BlockPos pos, BlockState old, BlockState current, int flags,
            Operation<Void> original) {
        if (!DeckCell.inCells(pos.getY())) {
            original.call(pos, old, current, flags);
        }
    }
}
