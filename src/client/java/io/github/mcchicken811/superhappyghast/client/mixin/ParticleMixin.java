package io.github.mcchicken811.superhappyghast.client.mixin;

import io.github.mcchicken811.superhappyghast.client.DeckParticle;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Moves a particle of a Happy Ghast's block, such as a chip from mining it, to the ghast. */
@Mixin(Particle.class)
@SuppressWarnings("NullAway.Init") // Vanilla initializes the shadowed field.
abstract class ParticleMixin implements DeckParticle {
    @Shadow
    @Final
    protected ClientLevel level;
    @Shadow
    protected double xo;
    @Shadow
    protected double yo;
    @Shadow
    protected double zo;
    @Shadow
    protected double x;
    @Shadow
    protected double y;
    @Shadow
    protected double z;
    @Shadow
    protected double xd;
    @Shadow
    protected double yd;
    @Shadow
    protected double zd;

    @Shadow
    public abstract void setPos(double x, double y, double z);

    @Override
    public void superhappyghast$moveToGhast() {
        DeckRegion region = DeckRegion.at(level, x, y, z);
        if (region == null) {
            return;
        }
        Vec3 at = region.toWorld(x, y, z);
        Vec3 speed = region.directionToWorld(new Vec3(xd, yd, zd));
        setPos(at.x, at.y, at.z);
        xo = at.x;
        yo = at.y;
        zo = at.z;
        xd = speed.x;
        yd = speed.y;
        zd = speed.z;
    }
}
