package io.github.mcchicken811.superhappyghast.deck;

import com.mojang.serialization.Codec;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.ticks.SavedTick;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * The ticks that a ghast's blocks are waiting for, such as a pressed button's, saved as a chunk saves those of the
 * blocks in the world. Positions are cells.
 */
public final class DeckTimers {
    /** Saves the ticks with the time that was left. */
    public static final Codec<DeckTimers> CODEC = SavedTick.codec(BuiltInRegistries.BLOCK.byNameCodec()).listOf()
            .xmap(DeckTimers::new, DeckTimers::current);

    private List<SavedTick<Block>> loaded;
    private @Nullable DeckBlocks live;

    /** Creates an empty list for a ghast whose blocks wait for nothing. */
    public DeckTimers() {
        this(List.of());
    }

    private DeckTimers(List<SavedTick<Block>> saved) {
        loaded = saved;
    }

    // Hands over what was loaded, the first time.
    List<SavedTick<Block>> attach(DeckBlocks blocks) {
        // As for DeckData, these may still belong to the same ghast in another dimension.
        List<SavedTick<Block>> waiting = live != null && live != blocks ? live.waiting() : loaded;
        live = blocks;
        loaded = List.of();
        return waiting;
    }

    private List<SavedTick<Block>> current() {
        return live != null ? live.waiting() : loaded;
    }
}
