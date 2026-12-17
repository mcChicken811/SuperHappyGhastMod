package io.github.mcchicken811.superhappyghast.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/**
 * A "Z" that a sleeping Happy Ghast snores out. It drifts up and away from the mouth, swaying a little, grows, and
 * fades at the end, as vanilla's heart and note particles rise.
 */
final class SnoreParticle extends SingleQuadParticle {
    private static final int LIFETIME = 50;
    private static final int FADE_TICKS = 15;
    private static final double RISE = 0.03;
    private static final double SWAY = 0.012;
    // Half the side of the quad, in blocks, as it starts and ends. A ghast is four blocks wide.
    private static final float START_SIZE = 0.25F;
    private static final float END_SIZE = 0.5F;

    private final double driftX;
    private final double driftZ;
    private final double swayPhase;
    private final float sizeScale;

    private SnoreParticle(ClientLevel level, double x, double y, double z, double driftX, double driftZ,
            float sizeScale, TextureAtlasSprite sprite) {
        super(level, x, y, z, sprite);
        this.driftX = driftX;
        this.driftZ = driftZ;
        this.sizeScale = sizeScale;
        swayPhase = random.nextDouble() * Math.PI * 2.0;
        lifetime = LIFETIME;
        hasPhysics = false;
        gravity = 0.0F;
        friction = 1.0F;
        xd = driftX;
        yd = RISE;
        zd = driftZ;
        quadSize = START_SIZE * sizeScale;
    }

    @Override
    public void tick() {
        super.tick();
        // Sway across the way it drifts, so a trail of Zs wanders as in a cartoon.
        double sway = Math.sin(age * 0.2 + swayPhase) * SWAY;
        double length = Math.sqrt(driftX * driftX + driftZ * driftZ);
        double acrossX = length > 0.0 ? -driftZ / length : 1.0;
        double acrossZ = length > 0.0 ? driftX / length : 0.0;
        xd = driftX + acrossX * sway;
        yd = RISE;
        zd = driftZ + acrossZ * sway;
        setAlpha(Math.clamp((lifetime - age) / (float) FADE_TICKS, 0.0F, 1.0F));
    }

    @Override
    public float getQuadSize(float partialTick) {
        float progress = Math.clamp((age + partialTick) / lifetime, 0.0F, 1.0F);
        return (START_SIZE + (END_SIZE - START_SIZE) * progress) * sizeScale;
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }

    /**
     * Makes snore particles. The x and z of the particle's speed give the way it drifts, and its y how large it is,
     * where 1 is the usual size.
     */
    record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z,
                double driftX, double size, double driftZ, RandomSource random) {
            return new SnoreParticle(level, x, y, z, driftX, driftZ, size > 0.0 ? (float) size : 1.0F,
                    sprites.get(random));
        }
    }
}
