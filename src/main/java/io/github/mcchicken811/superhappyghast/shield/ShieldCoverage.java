package io.github.mcchicken811.superhappyghast.shield;

/**
 * Decides which mounted shield, if any, covers a projectile or another attack hitting the ghast.
 *
 * <p>The projectile's horizontal heading picks the side it hits, and where it is along that side picks one of the
 * side's three shields. For other attacks, where they come from decides both. Projectiles falling or rising steeper than {@value #STEEPEST_DEGREES} degrees hit the top or
 * bottom, which no shield covers. The class has no game dependencies so it can be checked outside the game.
 */
public final class ShieldCoverage {
    /** Projectiles steeper than this, in degrees from horizontal, are not covered. */
    public static final double STEEPEST_DEGREES = 75.0;

    private static final double STEEPEST_RATIO = Math.tan(Math.toRadians(90.0 - STEEPEST_DEGREES));

    private ShieldCoverage() {}

    /**
     * Returns the slot that covers a projectile. All values are in the ghast's body frame, where +left is the
     * ghast's left and +forward points out of its face.
     *
     * @param left the projectile's offset from the ghast's centre toward its left
     * @param forward the projectile's offset from the ghast's centre toward its face
     * @param moveLeft the projectile's motion toward the ghast's left
     * @param moveForward the projectile's motion toward the ghast's face
     * @param moveUp the projectile's upward motion
     * @param halfWidth half the ghast's width
     * @return the covering slot, or -1 when the projectile hits the top or bottom or isn't moving
     */
    public static int slotFor(double left, double forward, double moveLeft, double moveForward, double moveUp,
            double halfWidth) {
        double horizontal = Math.hypot(moveLeft, moveForward);
        if (horizontal == 0.0 || horizontal < STEEPEST_RATIO * Math.abs(moveUp)) {
            return -1;
        }
        // A projectile moving toward the ghast's back hits its front, and so on.
        ShieldSide side;
        double along;
        if (Math.abs(moveForward) >= Math.abs(moveLeft)) {
            side = moveForward < 0.0 ? ShieldSide.FRONT : ShieldSide.BACK;
            along = left;
        } else {
            side = moveLeft < 0.0 ? ShieldSide.LEFT : ShieldSide.RIGHT;
            along = forward;
        }
        return side.slot(position(along, halfWidth));
    }

    /**
     * Returns the slot that covers an attack from a place, such as a zombie's or an explosion's. Values are in the ghast's
     * body frame, from its centre.
     *
     * @param left how far the attacker is toward the ghast's left
     * @param forward how far it is out of the ghast's face
     * @param up how far it is up
     * @param halfWidth half the ghast's width
     * @param halfHeight half the ghast's height
     * @param beside whether it is known not to be above or below the ghast. A ghast standing at an angle has corners that
     *     reach over those beside it.
     * @return the covering slot, or -1 when the attack comes from the top or bottom
     */
    public static int slotFrom(double left, double forward, double up, double halfWidth, double halfHeight,
            boolean beside) {
        double furthest = Math.max(Math.abs(left), Math.abs(forward));
        boolean overOrUnder = !beside && furthest <= halfWidth && Math.abs(up) >= halfHeight;
        if (overOrUnder || furthest == 0.0 || Math.hypot(left, forward) < STEEPEST_RATIO * Math.abs(up)) {
            return -1;
        }
        if (Math.abs(forward) >= Math.abs(left)) {
            return (forward > 0.0 ? ShieldSide.FRONT : ShieldSide.BACK).slot(position(left, halfWidth));
        }
        return (left > 0.0 ? ShieldSide.LEFT : ShieldSide.RIGHT).slot(position(forward, halfWidth));
    }

    // Which third of a side.
    private static int position(double along, double halfWidth) {
        double third = halfWidth / 3.0;
        return along > third ? 0 : along < -third ? 2 : 1;
    }
}
