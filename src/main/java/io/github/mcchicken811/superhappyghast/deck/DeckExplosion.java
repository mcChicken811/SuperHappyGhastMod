package io.github.mcchicken811.superhappyghast.deck;

import io.github.mcchicken811.superhappyghast.GhastFrame;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Finds the blocks on ghasts that an explosion reaches. It follows the same rays as vanilla's
 * {@code ServerExplosion.calculateExplodedPositions}, which only knows the world's blocks, turned with the ghast.
 *
 * <p>The ghast's other blocks, its body and the world's blocks all weaken a ray on its way. The body does so as the dirt
 * that block code sees there. A ghast's blocks don't shelter anything in the world.
 */
public final class DeckExplosion {
    // Vanilla's numbers: rays through every cell on the outside of a cube, and what a step costs them.
    private static final int RAYS = 16;
    private static final float STEP = 0.3F;
    private static final float STEP_COST = 0.22500001F;
    private static final float STRONGEST = 1.3F;

    private DeckExplosion() {}

    /**
     * Finds the blocks on every ghast around an explosion that it breaks or triggers.
     *
     * @param level the level
     * @param explosion the explosion
     * @param calculator how it treats blocks
     * @return their positions in their ghasts' regions, empty at once when no ghast nearby carries a block
     */
    public static List<BlockPos> reached(ServerLevel level, Explosion explosion,
            ExplosionDamageCalculator calculator) {
        double reach = explosion.radius() * STRONGEST / STEP_COST * STEP;
        List<HappyGhast> ghasts = DeckBlocks.near(level, AABB.ofSize(explosion.center(), 2.0 * reach, 2.0 * reach,
                2.0 * reach));
        if (ghasts.isEmpty()) {
            return List.of();
        }
        Set<BlockPos> reached = new LinkedHashSet<>();
        for (HappyGhast ghast : ghasts) {
            new Blast(level, explosion, calculator, ghast, reach).collect(reached);
        }
        return new ArrayList<>(reached);
    }

    private static final class Blast {
        private final ServerLevel level;
        private final Explosion explosion;
        private final ExplosionDamageCalculator calculator;
        private final DeckRegion region;
        private final double reach;
        private final AABB build;

        Blast(ServerLevel level, Explosion explosion, ExplosionDamageCalculator calculator, HappyGhast ghast,
                double reach) {
            this.level = level;
            this.explosion = explosion;
            this.calculator = calculator;
            this.region = new DeckRegion(ghast);
            this.reach = reach;
            AABB bounds = DeckBlocks.of(ghast).bounds();
            this.build = bounds == null ? new AABB(BlockPos.ZERO) : bounds.move(region.fromLocal(Vec3.ZERO));
        }

        void collect(Set<BlockPos> reached) {
            Vec3 centre = region.fromWorld(explosion.center());
            RandomSource random = level.getRandom();
            for (int x = 0; x < RAYS; x++) {
                for (int y = 0; y < RAYS; y++) {
                    for (int z = 0; z < RAYS; z++) {
                        if (x % (RAYS - 1) != 0 && y % (RAYS - 1) != 0 && z % (RAYS - 1) != 0) {
                            continue;
                        }
                        Vec3 direction = new Vec3(x, y, z).scale(2.0 / (RAYS - 1)).subtract(1.0, 1.0, 1.0).normalize();
                        // Most rays miss the build, and the world's blocks are vanilla's to find.
                        if (build.contains(centre) || build.clip(centre, centre.add(direction.scale(reach))).isPresent()) {
                            follow(centre, direction, explosion.radius() * (0.7F + random.nextFloat() * 0.6F), reached);
                        }
                    }
                }
            }
        }

        private void follow(Vec3 centre, Vec3 direction, float strength, Set<BlockPos> reached) {
            Vec3 step = direction.scale(STEP);
            Vec3 worldStep = region.directionToWorld(step);
            Vec3 at = centre;
            Vec3 worldAt = explosion.center();
            for (float left = strength; left > 0.0F; left -= STEP_COST) {
                BlockPos pos = BlockPos.containing(at);
                BlockState state = region.stateAt(pos);
                boolean onGhast = !state.isAir() && !DeckGrid.isBody(region.cell(pos));
                BlockPos met = pos;
                if (state.isAir()) {
                    met = BlockPos.containing(worldAt);
                    state = level.getBlockState(met);
                }
                Optional<Float> resistance = calculator.getBlockExplosionResistance(explosion, level, met, state,
                        state.getFluidState());
                if (resistance.isPresent()) {
                    left -= (resistance.get() + STEP) * STEP;
                }
                if (onGhast && left > 0.0F && calculator.shouldBlockExplode(explosion, level, pos, state, left)) {
                    reached.add(pos);
                }
                at = at.add(step);
                worldAt = worldAt.add(worldStep);
            }
        }
    }
}
