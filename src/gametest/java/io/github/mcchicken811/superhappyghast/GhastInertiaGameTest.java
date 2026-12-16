package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import io.github.mcchicken811.superhappyghast.inertia.BlockMasses;
import io.github.mcchicken811.superhappyghast.inertia.BodyMass;
import io.github.mcchicken811.superhappyghast.inertia.GhastInertia;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.Map;

/** Weighing the blocks on a ghast. */
public class GhastInertiaGameTest {
    private static void set(HappyGhast ghast, BlockPos cell, BlockState state) {
        ghast.level().setBlockAndUpdate(new DeckRegion(ghast).anchor(cell), state);
    }

    private static void expect(GameTestHelper test, HappyGhast ghast, double load, String when) {
        BodyMass mass = ghast.getAttached(GhastInertia.BODY_MASS);
        double carried = (mass != null ? mass.mass() : BodyMass.GHAST_MASS) - BodyMass.GHAST_MASS;
        test.assertTrue(Math.abs(carried - load) < 1.0E-6, when + " the ghast carries " + carried + ", not " + load);
        test.assertTrue(load > 0.0 || mass == null, "Without blocks there should be nothing to sync");
    }

    @GameTest
    public void everyBlockPlacedOrBrokenCounts(GameTestHelper test) {
        HappyGhast ghast = test.spawnWithNoFreeWill(EntityTypes.HAPPY_GHAST, 3, 1, 3);
        BlockPos corner = new BlockPos(-2, 0, -2);
        expect(test, ghast, 0.0, "At first");
        set(ghast, corner, Blocks.OAK_PLANKS.defaultBlockState());
        set(ghast, corner.above(), Blocks.GOLD_BLOCK.defaultBlockState());
        test.runAfterDelay(2, () -> {
            expect(test, ghast, 500.0 + 19_300.0, "With planks and gold");
            BodyMass expected = BodyMass.BARE.with(500.0, -1.5, 2.5, -1.5).with(19_300.0, -1.5, 3.5, -1.5);
            test.assertTrue(expected.equals(ghast.getAttached(GhastInertia.BODY_MASS)), "The inertia is "
                    + ghast.getAttached(GhastInertia.BODY_MASS) + ", not " + expected);
            ghast.level().destroyBlock(new DeckRegion(ghast).anchor(corner.above()), false);
            test.runAfterDelay(2, () -> {
                expect(test, ghast, 500.0, "Without the gold");
                set(ghast, corner, Blocks.AIR.defaultBlockState());
                test.runAfterDelay(2, () -> {
                    expect(test, ghast, 0.0, "With nothing left");
                    test.assertTrue(DeckBlocks.of(ghast).count() == 0, "The blocks should be gone");
                    test.succeed();
                });
            });
        });
    }

    @GameTest
    public void blocksWeighWhatTheyDoOnValkyrienSkiesShips(GameTestHelper test) {
        Map.of("stone", 2_500.0, "oak_log", 800.0, "white_wool", 500.0, "iron_block", 7_850.0, "cobblestone_stairs",
                1_800.0, "torch", 5.0, "chest", 1_000.0, "glass", 2_000.0,
                // These are newer than its data.
                "tuff_brick_stairs", 1_350.0, "cherry_leaves", 250.0).forEach((name, mass) -> {
            double actual = BlockMasses.of(BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(name))
                    .defaultBlockState());
            test.assertTrue(actual == mass, name + " weighs " + actual + ", not " + mass);
        });
        BlockState slab = Blocks.STONE_SLAB.defaultBlockState();
        test.assertTrue(BlockMasses.of(slab) == 1_250.0 && BlockMasses.of(slab.setValue(BlockStateProperties.SLAB_TYPE,
                SlabType.DOUBLE)) == 2_500.0, "Two slabs should weigh twice as much as one");
        test.assertTrue(BlockMasses.of(Blocks.AIR.defaultBlockState()) == 0.0, "Air should weigh nothing");
        test.succeed();
    }
}
