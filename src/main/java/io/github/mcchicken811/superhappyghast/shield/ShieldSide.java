package io.github.mcchicken811.superhappyghast.shield;

import java.util.Locale;

/**
 * A side of the ghast's body that holds three shields.
 *
 * <p>Shield slots run front, back, left, right, three per side. On the front and back, position 0 is on the ghast's
 * left. On the left and right, position 0 is at the front. That matches the equipment screen, which reads like a
 * map with the ghast facing up.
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

    /** Shield slots on the whole ghast. */
    public static final int SLOTS = PER_SIDE * 4;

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
