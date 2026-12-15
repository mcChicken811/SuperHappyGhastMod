package io.github.mcchicken811.superhappyghast.deck;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * One block standing on the deck, as saved with the ghast and synced to clients.
 *
 * <p>The block's directions are the ghast's: south is out of its face, east is its left and up is up from its top.
 *
 * @param state the block
 * @param item the item that placed it, returned on removal if the block itself would drop nothing. Not synced.
 * @param clientData what its block entity shows to clients, such as a sign's text. Not saved, because the block entity
 *     itself is saved in {@link DeckData}.
 */
public record DeckFixture(BlockState state, ItemStack item, CompoundTag clientData) {
    private static final Codec<DeckFixture> CURRENT_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlockState.CODEC.fieldOf("state").forGetter(DeckFixture::state),
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("placed_by", ItemStack.EMPTY).forGetter(DeckFixture::item)
    ).apply(instance, (state, item) -> new DeckFixture(state, item, new CompoundTag())));

    // Chests placed before every block could be: an item and its quarter turns from facing forward toward the left.
    private static final Codec<DeckFixture> CHEST_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStack.CODEC.fieldOf("item").forGetter(DeckFixture::item),
            Codec.INT.optionalFieldOf("facing", 0).forGetter(fixture -> 0)
    ).apply(instance, DeckFixture::fromChest));

    /** Saved with the ghast. */
    public static final Codec<DeckFixture> CODEC = Codec.withAlternative(CURRENT_CODEC, CHEST_CODEC);

    /** Synced to clients for drawing and predicting. */
    public static final StreamCodec<RegistryFriendlyByteBuf, DeckFixture> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.idMapper(Block::stateById, Block::getId), DeckFixture::state,
            ByteBufCodecs.TRUSTED_COMPOUND_TAG, DeckFixture::clientData,
            (state, clientData) -> new DeckFixture(state, ItemStack.EMPTY, clientData));

    private static DeckFixture fromChest(ItemStack item, int facing) {
        BlockState state = item.getItem() instanceof BlockItem block ? block.getBlock().defaultBlockState()
                : Blocks.CHEST.defaultBlockState();
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, turned(facing));
        }
        return new DeckFixture(state, item, new CompoundTag());
    }

    /**
     * Returns a block direction for quarter turns from the ghast's face toward its left.
     *
     * @param quarterTurns 0 for forward, 1 for left, 2 for back and 3 for right
     * @return the direction as block code sees it
     */
    static Direction turned(int quarterTurns) {
        return switch (Math.floorMod(quarterTurns, 4)) {
            case 0 -> Direction.SOUTH;
            case 1 -> Direction.EAST;
            case 2 -> Direction.NORTH;
            default -> Direction.WEST;
        };
    }
}
