package io.github.mcchicken811.superhappyghast;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

/**
 * A soul fireball, fired by a bone ghast. It flies and burns like a {@link ChargedFireball}, but it burns with soul
 * fire and hits {@value #DAMAGE_MULTIPLIER} times as hard.
 *
 * <p>Where its explosion would set fire, it sets soul fire instead. Vanilla soul fire only survives on soul sand or
 * soul soil, so the block under each flame becomes soul sand. Unbreakable blocks and blocks that hold contents are
 * left alone.
 */
public class SoulFireball extends ChargedFireball {
    /** Soul fireballs deal this many times the impact damage of a charged fireball of the same charge. */
    public static final float DAMAGE_MULTIPLIER = 1.5F;

    // Vanilla's explosion lights about one in three open spots it reaches.
    private static final int FIRE_CHANCE = 3;

    /**
     * Creates a soul fireball for loading or for spawning on a client.
     *
     * @param type the registered entity type
     * @param level the level it belongs to
     */
    public SoulFireball(EntityType<? extends SoulFireball> type, Level level) {
        super(type, level);
    }

    /**
     * Creates a soul fireball launched by a mob. It starts at the owner's feet.
     *
     * @param level the level to spawn in
     * @param owner the mob credited with the shot
     * @param direction the flight direction
     * @param strength the charged strength, before the soul fire damage bonus
     */
    public SoulFireball(Level level, LivingEntity owner, Vec3 direction, FireballStrength strength) {
        super(SuperHappyGhastEntities.SOUL_FIREBALL, level, owner, direction, empowered(strength));
    }

    /**
     * Applies the soul fire damage bonus.
     *
     * @param strength a charged strength
     * @return the same strength with {@value #DAMAGE_MULTIPLIER} times the impact damage
     */
    public static FireballStrength empowered(FireballStrength strength) {
        return new FireballStrength(strength.size(), strength.impactDamage() * DAMAGE_MULTIPLIER,
                strength.explosionPower());
    }

    @Override
    protected void explode(ServerLevel level) {
        float power = strength().explosionPower();
        if (power <= 0.0F) {
            return;
        }
        boolean grief = level.getGameRules().get(GameRules.MOB_GRIEFING);
        level.explode(this, getX(), getY(), getZ(), power, false, Level.ExplosionInteraction.MOB);
        if (grief) {
            igniteWithSoulFire(level, position(), power, getRandom());
        }
    }

    /**
     * Sets soul fire across open ground within a radius, as an explosion sets fire, turning the ground under each
     * flame into soul sand.
     *
     * @param level the level
     * @param centre the explosion centre
     * @param radius how far the fire reaches, in blocks
     * @param random decides which spots catch fire
     */
    public static void igniteWithSoulFire(ServerLevel level, Vec3 centre, float radius, RandomSource random) {
        int reach = Mth.ceil(radius);
        BlockPos origin = BlockPos.containing(centre);
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-reach, -reach, -reach),
                origin.offset(reach, reach, reach))) {
            if (Vec3.atCenterOf(pos).distanceToSqr(centre) > radius * radius || random.nextInt(FIRE_CHANCE) != 0
                    || !level.getBlockState(pos).isAir()) {
                continue;
            }
            BlockPos groundPos = pos.below();
            BlockState ground = level.getBlockState(groundPos);
            if (!ground.isSolidRender()) {
                continue;
            }
            if (!ground.is(BlockTags.SOUL_FIRE_BASE_BLOCKS)) {
                if (ground.hasBlockEntity() || ground.getDestroySpeed(level, groundPos) < 0.0F) {
                    continue;
                }
                level.setBlockAndUpdate(groundPos, Blocks.SOUL_SAND.defaultBlockState());
            }
            level.setBlockAndUpdate(pos.immutable(), BaseFireBlock.getState(level, pos));
        }
    }
}
