package io.github.mcchicken811.superhappyghast.deck;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeckLightTest {
    private static final BlockPos MIDDLE = new BlockPos(0, 0, 0);

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static BlockState lantern() {
        return Blocks.LANTERN.defaultBlockState();
    }

    @Test
    void lightFadesByOneEachStepAndGoesAroundTheBody() {
        DeckLight light = DeckLight.of(Map.of(MIDDLE, lantern()));
        for (int x = 0; x < 20; x++) {
            assertEquals(Math.max(0, 15 - x), light.at(new BlockPos(x, 0, 0)), "At " + x);
        }
        assertEquals(13, light.at(new BlockPos(1, 1, 0)));
        assertEquals(0, light.at(new BlockPos(0, -1, 0)), "The body is solid");
        // Two steps out, then down.
        assertEquals(12, light.at(new BlockPos(2, -1, 0)));
        assertEquals(7, light.at(new BlockPos(1, -5, 0)), "Underneath, round the side");
    }

    @Test
    void theBodyGetsTheAverageOverItsSkin() {
        assertEquals(9, DeckLight.of(Map.of(MIDDLE, lantern())).onBody());
        assertEquals(4, DeckLight.of(Map.of(MIDDLE, Blocks.SOUL_LANTERN.defaultBlockState())).onBody());
        assertEquals(0, DeckLight.of(Map.of(MIDDLE, Blocks.OAK_PLANKS.defaultBlockState())).onBody());
        assertEquals(0, DeckLight.NONE.onBody());
    }

    @Test
    void wallsKeepLightInAndGlassLetsItOut() {
        Map<BlockPos, BlockState> hut = new HashMap<>();
        for (BlockPos cell : BlockPos.betweenClosed(-2, 0, -2, 1, 3, 1)) {
            boolean wall = cell.getX() == -2 || cell.getX() == 1 || cell.getZ() == -2 || cell.getZ() == 1
                    || cell.getY() == 3;
            if (wall) {
                hut.put(cell.immutable(), Blocks.OAK_PLANKS.defaultBlockState());
            }
        }
        hut.put(MIDDLE, lantern());
        DeckLight light = DeckLight.of(Map.copyOf(hut));
        assertEquals(14, light.at(new BlockPos(0, 1, 0)));
        assertEquals(0, light.at(new BlockPos(2, 0, 0)));
        assertEquals(0, light.at(new BlockPos(1, 0, 0)), "Nothing shines into a solid wall");
        hut.put(new BlockPos(1, 0, 0), Blocks.GLASS.defaultBlockState());
        light = DeckLight.of(Map.copyOf(hut));
        assertEquals(13, light.at(new BlockPos(2, 0, 0)));
    }

    @Test
    void slabsStopLightOnlyThroughTheirSolidFace() {
        BlockState slab = Blocks.STONE_SLAB.defaultBlockState();
        BlockPos above = MIDDLE.above();
        DeckLight lower = DeckLight.of(Map.of(MIDDLE, lantern(), above, slab));
        assertEquals(12, lower.at(above), "In from the side, because the solid face is below");
        DeckLight upper = DeckLight.of(Map.of(MIDDLE, lantern(), above,
                slab.setValue(BlockStateProperties.SLAB_TYPE, SlabType.TOP)));
        assertEquals(14, upper.at(above));
    }

    @Test
    void theBrightestOfSeveralLightsCounts() {
        DeckLight light = DeckLight.of(Map.of(MIDDLE, Blocks.SOUL_LANTERN.defaultBlockState(),
                new BlockPos(6, 0, 0), lantern()));
        assertEquals(10, light.at(MIDDLE));
        assertEquals(10, light.at(new BlockPos(1, 0, 0)));
        assertEquals(14, light.at(new BlockPos(5, 0, 0)));
        assertTrue(light.at(new BlockPos(-1, 0, 0)) == 9);
    }
}
