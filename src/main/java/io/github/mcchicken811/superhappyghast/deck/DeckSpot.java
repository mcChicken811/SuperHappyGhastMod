package io.github.mcchicken811.superhappyghast.deck;

import com.mojang.serialization.Codec;
import io.github.mcchicken811.superhappyghast.seat.SeatChoice;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * The spots on a harnessed Happy Ghast's top where a block can stand.
 *
 * <p>Seven are for any block: the four corners and the middles of the left, back and right edges. The front edge's
 * middle is the pilot's seat, so it takes no block. Each side middle is also a passenger seat. A block there blocks the
 * seat, and a rider there blocks the spot.
 *
 * <p>The half-block gaps between those, and beside the pilot, are eight more spots for small decorations such as
 * lanterns and skulls. They don't affect seats.
 *
 * <p>Positions are in the ghast's frame: +left is its left and +forward points out of its face.
 */
public enum DeckSpot {
    /** The front-left corner. */
    FRONT_LEFT(DeckSpot.EDGE, DeckSpot.EDGE, -1, false),
    /** The middle of the left edge, on the left seat. */
    LEFT(DeckSpot.EDGE, 0.0, SeatChoice.LEFT, false),
    /** The back-left corner. */
    BACK_LEFT(DeckSpot.EDGE, -DeckSpot.EDGE, -1, false),
    /** The middle of the back edge, on the back seat. */
    BACK(0.0, -DeckSpot.EDGE, SeatChoice.BACK, false),
    /** The back-right corner. */
    BACK_RIGHT(-DeckSpot.EDGE, -DeckSpot.EDGE, -1, false),
    /** The middle of the right edge, on the right seat. */
    RIGHT(-DeckSpot.EDGE, 0.0, SeatChoice.RIGHT, false),
    /** The front-right corner. */
    FRONT_RIGHT(-DeckSpot.EDGE, DeckSpot.EDGE, -1, false),
    /** The gap between the pilot and the front-left corner. */
    GAP_FRONT_LEFT(DeckSpot.GAP, DeckSpot.EDGE, -1, true),
    /** The gap between the front-left corner and the left edge's middle. */
    GAP_LEFT_FRONT(DeckSpot.EDGE, DeckSpot.GAP, -1, true),
    /** The gap between the left edge's middle and the back-left corner. */
    GAP_LEFT_BACK(DeckSpot.EDGE, -DeckSpot.GAP, -1, true),
    /** The gap between the back-left corner and the back edge's middle. */
    GAP_BACK_LEFT(DeckSpot.GAP, -DeckSpot.EDGE, -1, true),
    /** The gap between the back edge's middle and the back-right corner. */
    GAP_BACK_RIGHT(-DeckSpot.GAP, -DeckSpot.EDGE, -1, true),
    /** The gap between the back-right corner and the right edge's middle. */
    GAP_RIGHT_BACK(-DeckSpot.EDGE, -DeckSpot.GAP, -1, true),
    /** The gap between the right edge's middle and the front-right corner. */
    GAP_RIGHT_FRONT(-DeckSpot.EDGE, DeckSpot.GAP, -1, true),
    /** The gap between the front-right corner and the pilot. */
    GAP_FRONT_RIGHT(-DeckSpot.GAP, DeckSpot.EDGE, -1, true);

    /** Saves a spot by its name. */
    public static final Codec<DeckSpot> CODEC = Codec.STRING.xmap(DeckSpot::valueOf, DeckSpot::name);

    /** Height of the harnessed top above the ghast's feet, where riders sit and fixtures stand. */
    public static final double TOP = 4.0;

    /** Distance from the ghast's centre line to an edge spot, keeping a full block's footprint on the 4-block top. */
    public static final double EDGE = 1.5;

    /** Distance along an edge from its middle to the centre of a gap between two full blocks. */
    public static final double GAP = 0.75;

    private final double left;
    private final double forward;
    private final int seat;
    private final boolean small;

    DeckSpot(double left, double forward, int seat, boolean small) {
        this.left = left;
        this.forward = forward;
        this.seat = seat;
        this.small = small;
    }

    /**
     * Returns the spot's centre toward the ghast's left.
     *
     * @return the offset in blocks
     */
    public double left() {
        return left;
    }

    /**
     * Returns the spot's centre toward the ghast's face.
     *
     * @return the offset in blocks
     */
    public double forward() {
        return forward;
    }

    /**
     * Returns the seat this spot stands on.
     *
     * @return a seat from {@link SeatChoice}, or -1 for a corner or a gap
     */
    public int seat() {
        return seat;
    }

    /**
     * Converts a point in this spot's block into the ghast's frame. The block's east is the ghast's left and its south
     * is out of the ghast's face.
     *
     * @param inBlock a point from the block's lowest corner, 0 to 1 within the block
     * @return the point as left, up and forward from the ghast's feet
     */
    public Vec3 fromBlock(Vec3 inBlock) {
        return inBlock.add(left - 0.5, TOP, forward - 0.5);
    }

    /**
     * Converts a point in the ghast's frame into this spot's block.
     *
     * @param local the point as left, up and forward from the ghast's feet
     * @return the point from the block's lowest corner
     */
    public Vec3 toBlock(Vec3 local) {
        return local.subtract(left - 0.5, TOP, forward - 0.5);
    }

    /**
     * Returns whether this is a half-block gap that only takes small decorations.
     *
     * @return false for a spot that takes any block
     */
    public boolean small() {
        return small;
    }

    /**
     * Returns the space for a block on this spot: a full block, or a gap's half block between its neighbours.
     *
     * @return the space, from the block's lowest corner
     */
    public VoxelShape space() {
        if (!small) {
            return Shapes.block();
        }
        // The gap is narrow along the edge it is on.
        return Math.abs(left) < EDGE ? Shapes.box(0.25, 0.0, 0.0, 0.75, 1.0, 1.0)
                : Shapes.box(0.0, 0.0, 0.25, 1.0, 1.0, 0.75);
    }

    /**
     * Returns the spot nearest a point over the top, by horizontal distance.
     *
     * @param left the point's offset toward the ghast's left
     * @param forward the point's offset toward the ghast's face
     * @param decoration whether to consider the gaps for small decorations too
     * @return the nearest spot, or null when the pilot's seat at the front middle is nearer
     */
    public static @Nullable DeckSpot nearest(double left, double forward, boolean decoration) {
        DeckSpot best = null;
        // The pilot's seat counts as a candidate, so aiming at it picks nothing.
        double bestDistance = distanceSquared(0.0, EDGE, left, forward);
        for (DeckSpot spot : values()) {
            double distance = distanceSquared(spot.left, spot.forward, left, forward);
            if (distance < bestDistance && (decoration || !spot.small)) {
                best = spot;
                bestDistance = distance;
            }
        }
        return best;
    }

    /**
     * Returns the spot standing on a seat.
     *
     * @param seat a seat from {@link SeatChoice}
     * @return the spot, or null for the front seat, which no spot covers
     */
    public static @Nullable DeckSpot onSeat(int seat) {
        for (DeckSpot spot : values()) {
            if (spot.seat == seat) {
                return spot;
            }
        }
        return null;
    }

    private static double distanceSquared(double left, double forward, double pointLeft, double pointForward) {
        return (left - pointLeft) * (left - pointLeft) + (forward - pointForward) * (forward - pointForward);
    }
}
