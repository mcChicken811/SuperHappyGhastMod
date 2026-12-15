package io.github.mcchicken811.superhappyghast.deck;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * One placed fixture.
 *
 * @param type what kind of fixture it is
 * @param item the placed item, one of it, kept for drawing and returned on removal
 * @param facing quarter turns from facing out of the ghast's face toward its left: 0 forward, 1 left, 2 back,
 *     3 right
 */
public record DeckFixture(DeckFixtureType type, ItemStack item, int facing) {
    /** Saved with the ghast. */
    public static final Codec<DeckFixture> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            DeckFixtureTypes.CODEC.fieldOf("type").forGetter(DeckFixture::type),
            ItemStack.CODEC.fieldOf("item").forGetter(DeckFixture::item),
            Codec.INT.optionalFieldOf("facing", 0).forGetter(DeckFixture::facing)
    ).apply(instance, DeckFixture::new));

    /** Synced to clients for drawing. */
    public static final StreamCodec<RegistryFriendlyByteBuf, DeckFixture> STREAM_CODEC = StreamCodec.composite(
            DeckFixtureTypes.STREAM_CODEC, DeckFixture::type,
            ItemStack.STREAM_CODEC, DeckFixture::item,
            ByteBufCodecs.VAR_INT, DeckFixture::facing,
            DeckFixture::new);

    /** Keeps the facing within a turn. */
    public DeckFixture {
        facing = Math.floorMod(facing, 4);
    }
}
