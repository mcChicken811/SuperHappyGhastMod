package io.github.mcchicken811.superhappyghast.deck;

import com.mojang.serialization.Codec;
import io.github.mcchicken811.superhappyghast.seat.SeatChoice;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The spots on a harnessed Happy Ghast's top where a fixture can stand: the four corners and the middles of the left,
 * back and right edges. The front edge's middle is the pilot's seat, so it takes no fixture.
 *
 * <p>Each side middle is also a passenger seat. A fixture there blocks the seat, and a rider there blocks the spot.
 * Positions are in the ghast's frame: +left is its left and +forward points out of its face.
 */
public enum DeckSpot {
    /** The front-left corner. */
    FRONT_LEFT(1, 1, -1),
    /** The middle of the left edge, on the left seat. */
    LEFT(1, 0, SeatChoice.LEFT),
    /** The back-left corner. */
    BACK_LEFT(1, -1, -1),
    /** The middle of the back edge, on the back seat. */
    BACK(0, -1, SeatChoice.BACK),
    /** The back-right corner. */
    BACK_RIGHT(-1, -1, -1),
    /** The middle of the right edge, on the right seat. */
    RIGHT(-1, 0, SeatChoice.RIGHT),
    /** The front-right corner. */
    FRONT_RIGHT(-1, 1, -1);

    /** Saves a spot by its name. */
    public static final Codec<DeckSpot> CODEC = Codec.STRING.xmap(DeckSpot::valueOf, DeckSpot::name);

    /** Height of the harnessed top above the ghast's feet, where riders sit and fixtures stand. */
    public static final double TOP = 4.0;

    /** Distance from the ghast's centre line to an edge spot, keeping a full block's footprint on the 4-block top. */
    public static final double EDGE = 1.5;

    private final double left;
    private final double forward;
    private final int seat;

    DeckSpot(int left, int forward, int seat) {
        this.left = left * EDGE;
        this.forward = forward * EDGE;
        this.seat = seat;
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
     * @return a seat from {@link SeatChoice}, or -1 for a corner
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
     * Returns the spot nearest a point over the top, by horizontal distance.
     *
     * @param left the point's offset toward the ghast's left
     * @param forward the point's offset toward the ghast's face
     * @return the nearest spot, or null when the pilot's seat at the front middle is nearer
     */
    public static @Nullable DeckSpot nearest(double left, double forward) {
        DeckSpot best = null;
        // The pilot's seat counts as a candidate, so aiming at it picks nothing.
        double bestDistance = distanceSquared(0.0, EDGE, left, forward);
        for (DeckSpot spot : values()) {
            double distance = distanceSquared(spot.left, spot.forward, left, forward);
            if (distance < bestDistance) {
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
