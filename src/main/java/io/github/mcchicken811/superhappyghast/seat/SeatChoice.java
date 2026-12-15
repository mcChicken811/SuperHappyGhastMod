package io.github.mcchicken811.superhappyghast.seat;

/**
 * Picks the seat on the side of the ghast a player clicked. The class has no game dependencies so it can be checked
 * outside the game.
 */
public final class SeatChoice {
    /** The pilot's seat over the face. Seats are numbered as vanilla's passenger attachment points. */
    public static final int FRONT = 0;
    /** The seat on the ghast's right. */
    public static final int RIGHT = 1;
    /** The seat over the back. */
    public static final int BACK = 2;
    /** The seat on the ghast's left. */
    public static final int LEFT = 3;
    /** Seats on a Happy Ghast. */
    public static final int SEATS = 4;

    private SeatChoice() {}

    /**
     * Returns the seat nearest a point on the ghast, in the ghast's frame.
     *
     * @param left the point's offset from the ghast's centre toward its left
     * @param forward the point's offset from the ghast's centre toward its face
     * @return the seat on the side the point is furthest toward
     */
    public static int seatFor(double left, double forward) {
        if (Math.abs(forward) >= Math.abs(left)) {
            return forward >= 0.0 ? FRONT : BACK;
        }
        return left >= 0.0 ? LEFT : RIGHT;
    }
}
