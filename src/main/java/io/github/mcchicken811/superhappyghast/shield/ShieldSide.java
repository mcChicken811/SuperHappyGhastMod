package io.github.mcchicken811.superhappyghast.shield;

import java.util.Locale;

/**
 * A side of the ghast's body that holds three shields.
 *
 * <p>Shield slots run front, back, left, right, three per side. On the front and back, position 0 is on the ghast's
 * left. On the left and right, position 0 is at the front. That matches the equipment screen, which reads like a
 * map with the ghast facing up.
 *
 * <p>The front's middle position, {@link #MOUTH_SLOT}, sits in front of the mouth and never holds a shield, so the
 * {@value #MOUNTABLE} other slots are the ones players can fill.
 */
public enum ShieldSide {
    /** The face side. */
    FRONT,
    /** The side opposite the face. */
    BACK,
    /** The ghast's own left. */
    LEFT,
    /** The ghast's own right. */
    RIGHT;

    /** Shields on each side. */
    public static final int PER_SIDE = 3;

    /** Shield positions on the whole ghast, including the mouth's. */
    public static final int SLOTS = PER_SIDE * 4;

    /** The front's middle position, in front of the mouth. It holds no shield, so shots leave the mouth freely. */
    public static final int MOUTH_SLOT = 1; // FRONT position 1

    /** Positions that can hold a shield: all but the mouth's. */
    public static final int MOUNTABLE = SLOTS - 1;

    /**
     * Returns whether a position can hold a shield.
     *
     * @param slot a shield slot
     * @return false only for {@link #MOUTH_SLOT}
     */
    public static boolean mountable(int slot) {
        return slot != MOUTH_SLOT;
    }

    /**
     * Returns the shield slot of the nth mountable position, skipping the mouth's.
     *
     * @param index 0 to {@value #MOUNTABLE} minus 1
     * @return the shield slot
     */
    public static int mountableSlot(int index) {
        return index < MOUTH_SLOT ? index : index + 1;
    }

    /**
     * Returns the slot of a position on this side.
     *
     * @param position 0 to 2, as described on the class
     * @return the slot, from 0 to {@value #SLOTS} minus 1
     */
    public int slot(int position) {
        return ordinal() * PER_SIDE + position;
    }

    /**
     * Returns the side a slot is on.
     *
     * @param slot a shield slot
     * @return its side
     */
    public static ShieldSide of(int slot) {
        return values()[slot / PER_SIDE];
    }

    /**
     * Returns a slot's position along its side.
     *
     * @param slot a shield slot
     * @return 0 to 2, as described on the class
     */
    public static int position(int slot) {
        return slot % PER_SIDE;
    }

    /**
     * Returns the translation key naming this side's slots, such as "Front shield".
     *
     * @return the translation key
     */
    public String translationKey() {
        return "container.superhappyghast.shield." + name().toLowerCase(Locale.ROOT);
    }
}
