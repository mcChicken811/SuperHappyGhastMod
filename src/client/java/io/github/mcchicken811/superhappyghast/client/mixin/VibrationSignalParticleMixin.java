package io.github.mcchicken811.superhappyghast.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.VibrationSignalParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

/** Makes vibrations fly to sculk sensors on Happy Ghasts where the ghasts are, also while they move. */
@Mixin(VibrationSignalParticle.class)
abstract class VibrationSignalParticleMixin extends SingleQuadParticle {
    private VibrationSignalParticleMixin(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
        super(level, x, y, z, sprite);
    }

    @ModifyExpressionValue(method = {"<init>", "tick"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/gameevent/PositionSource;getPosition("
                    + "Lnet/minecraft/world/level/Level;)Ljava/util/Optional;"))
    private Optional<Vec3> superhappyghast$flyToGhast(Optional<Vec3> original) {
        return original.map(at -> {
            DeckRegion region = DeckRegion.at(level, at.x, at.y, at.z);
            return region != null ? region.toWorld(at.x, at.y, at.z) : at;
        });
    }
}
