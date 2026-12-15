package io.github.mcchicken811.superhappyghast.deck;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * One side's working blocks on a ghast's deck, with their block entities. The server's are the real ones, and publish
 * each change to the {@link GhastDeck#DECK} attachment. A client's follow that attachment.
 */
public final class DeckBlocks {
    // How long a client trusts its own prediction of a change before going back to what the server last said.
    private static final int PREDICTION_TICKS = 40;

    private final HappyGhast ghast;
    private final Map<DeckSpot, DeckBlock> blocks = new EnumMap<>(DeckSpot.class);
    private Deck followed = Deck.EMPTY;
    private int predictedUntil = -1;

    /**
     * Creates the blocks of a ghast, to be filled from its attachments on first use.
     *
     * @param ghast the ghast
     */
    public DeckBlocks(HappyGhast ghast) {
        this.ghast = ghast;
    }

    /**
     * Returns this side's blocks on a ghast, up to date with its attachments.
     *
     * @param ghast the ghast
     * @return the blocks
     */
    public static DeckBlocks of(HappyGhast ghast) {
        DeckBlocks blocks = ((DeckCarrier) ghast).superhappyghast$deckBlocks();
        Deck deck = GhastDeck.deck(ghast);
        if (blocks.followed != deck) {
            blocks.follow(deck);
        }
        return blocks;
    }

    /**
     * Returns the block on a spot.
     *
     * @param spot the spot
     * @return the block, or null if the spot is free
     */
    public @Nullable DeckBlock get(DeckSpot spot) {
        return blocks.get(spot);
    }

    /**
     * Returns every block on the deck.
     *
     * @return the blocks
     */
    public Collection<DeckBlock> all() {
        return blocks.values();
    }

    /**
     * Returns the brightest light any block on the deck gives off.
     *
     * @return a light level, 0 for none
     */
    public int light() {
        int light = 0;
        for (DeckBlock block : blocks.values()) {
            light = Math.max(light, block.state().getLightEmission());
        }
        return light;
    }

    // Brings the blocks in line with the attachment after loading, a sync or a direct change.
    private void follow(Deck deck) {
        followed = deck;
        predictedUntil = -1;
        DeckData data = ghast.level() instanceof ServerLevel && !deck.fixtures().isEmpty() ? data() : null;
        for (DeckSpot spot : DeckSpot.values()) {
            DeckFixture fixture = deck.get(spot);
            DeckBlock block = blocks.get(spot);
            if (fixture == null) {
                if (block != null) {
                    blocks.remove(spot);
                    block.discard();
                }
                continue;
            }
            if (block == null) {
                block = new DeckBlock(this, new DeckCell(ghast, spot), fixture.item());
                blocks.put(spot, block);
            }
            block.follow(fixture, data != null ? data.take(spot) : null);
        }
    }

    private DeckData data() {
        DeckData data = ghast.getAttachedOrCreate(GhastDeck.DATA);
        data.attach(this);
        return data;
    }

    /**
     * Changes the block on a spot, as {@code Level.setBlock} does for a block in the world. The client only predicts
     * the change.
     *
     * @param spot the spot
     * @param state the new block, or air to remove it
     * @param flags vanilla's block update flags
     * @return true if the block changed
     */
    public boolean set(DeckSpot spot, BlockState state, int flags) {
        DeckBlock block = blocks.get(spot);
        if (block == null) {
            if (state.isAir() || !DeckRules.fits(spot, state)) {
                return false;
            }
            block = new DeckBlock(this, new DeckCell(ghast, spot), new ItemStack(state.getBlock()));
            blocks.put(spot, block);
        } else if (!state.isAir() && !state.is(block.state().getBlock()) && !DeckRules.fits(spot, state)) {
            return false;
        }
        boolean changed = block.change(state, flags);
        if (ghast.level().isClientSide()) {
            predictedUntil = ghast.tickCount + PREDICTION_TICKS;
        } else {
            publish();
        }
        return changed;
    }

    // Called while a block is changing to air, before its side effects run.
    void removed(DeckBlock block) {
        blocks.remove(block.spot(), block);
    }

    // Sends the blocks as they are now, if clients would see a difference.
    private void publish() {
        Map<DeckSpot, DeckFixture> fixtures = new EnumMap<>(DeckSpot.class);
        boolean same = followed.fixtures().size() == blocks.size();
        for (DeckBlock block : blocks.values()) {
            DeckFixture fixture = block.publish();
            fixtures.put(block.spot(), fixture);
            same &= fixture.equals(followed.get(block.spot()));
        }
        if (!same) {
            data();
            followed = new Deck(fixtures);
            ghast.setAttached(GhastDeck.DECK, followed);
        }
    }

    /** Runs every block's own ticks, then sends what changed. Called once a tick on each side. */
    void tick() {
        List<DeckBlock> ticking = new ArrayList<>(blocks.values());
        boolean changed = false;
        for (DeckBlock block : ticking) {
            if (blocks.get(block.spot()) == block) {
                block.tick();
                changed |= block.takeDirty();
            }
        }
        if (!ghast.level().isClientSide()) {
            if (changed) {
                publish();
            }
        } else if (predictedUntil >= 0 && ghast.tickCount > predictedUntil) {
            follow(followed);
        }
    }

    /** Writes the contents of every block entity, for saving. */
    void save(Map<DeckSpot, CompoundTag> into) {
        for (DeckBlock block : blocks.values()) {
            CompoundTag tag = block.save();
            if (tag != null) {
                into.put(block.spot(), tag);
            }
        }
    }
}
