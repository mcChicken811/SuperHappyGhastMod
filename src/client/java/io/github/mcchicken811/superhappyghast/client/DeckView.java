package io.github.mcchicken811.superhappyghast.client;

import io.github.mcchicken811.superhappyghast.GhastFrame;
import io.github.mcchicken811.superhappyghast.deck.DeckBlock;
import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import io.github.mcchicken811.superhappyghast.deck.DeckShading;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.jspecify.annotations.Nullable;

/**
 * What vanilla's block renderer sees around a ghast's blocks for one frame, by their positions in the ghast's region:
 * the other blocks, the light in every cell, and which way the world's light falls on the turned ghast.
 *
 * <p>The level would answer the same, but it works out where the ghast is each time. Smooth lighting asks for the same
 * few cells hundreds of times, so this does that once and remembers the light.
 */
final class DeckView implements BlockAndTintGetter {
    private static final int NOT_KNOWN = -1;

    private final ClientLevel level;
    private final HappyGhast ghast;
    private final DeckRegion region;
    private final DeckBlocks blocks;
    private final Vec3 position;
    private final Quaterniond rotation;
    private final CardinalLighting shading;
    private final Long2IntMap light = new Long2IntOpenHashMap();

    DeckView(ClientLevel level, HappyGhast ghast, float partialTick) {
        this.level = level;
        this.ghast = ghast;
        this.region = new DeckRegion(ghast);
        this.blocks = DeckBlocks.of(ghast);
        this.position = ghast.getPosition(partialTick);
        this.rotation = GhastFrame.rotation(ghast, partialTick);
        this.shading = DeckShading.turned(level.cardinalLighting(), rotation);
        light.defaultReturnValue(NOT_KNOWN);
    }

    @Override
    public int getBrightness(LightLayer layer, BlockPos pos) {
        long key = pos.asLong();
        int known = light.get(key);
        if (known == NOT_KNOWN) {
            BlockPos cell = region.cell(pos);
            BlockPos at = BlockPos.containing(position.add(GhastFrame.fromFeet(ghast,
                    region.toLocal(Vec3.atCenterOf(pos)), rotation)));
            known = LightCoordsUtil.pack(
                    blocks.light(LightLayer.BLOCK, cell, level.getBrightness(LightLayer.BLOCK, at)),
                    blocks.light(LightLayer.SKY, cell, level.getBrightness(LightLayer.SKY, at)));
            light.put(key, known);
        }
        return layer == LightLayer.BLOCK ? LightCoordsUtil.block(known) : LightCoordsUtil.sky(known);
    }

    @Override
    public CardinalLighting cardinalLighting() {
        return shading;
    }

    // As for vanilla's moving blocks, the colour of grass and leaves is that of one biome, where the ghast is.
    @Override
    public int getBlockTint(BlockPos pos, ColorResolver color) {
        BlockPos at = ghast.blockPosition();
        return color.getColor(level.getBiome(at).value(), at.getX(), at.getZ());
    }

    @Override
    public LevelLightEngine getLightEngine() {
        return level.getLightEngine();
    }

    @Override
    public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
        DeckBlock block = region.block(pos);
        return block != null ? block.entity() : null;
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        return region.stateAt(pos);
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return getBlockState(pos).getFluidState();
    }

    @Override
    public int getHeight() {
        return level.getHeight();
    }

    @Override
    public int getMinY() {
        return level.getMinY();
    }
}
