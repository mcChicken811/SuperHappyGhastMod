package io.github.mcchicken811.superhappyghast.inertia;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BodyMassTest {
    private static final double EPSILON = 1.0E-6;

    @Test
    void aGhastBuiltFromItsOwnBlocksWeighsAndTurnsLikeOne() {
        BodyMass built = new BodyMass(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
        for (double x = -1.5; x < 2.0; x++) {
            for (double y = -1.5; y < 2.0; y++) {
                for (double z = -1.5; z < 2.0; z++) {
                    built = built.with(500.0, x, y, z);
                }
            }
        }
        assertEquals(BodyMass.GHAST_MASS, built.mass(), EPSILON);
        for (double moment : new double[] {built.xx(), built.yy(), built.zz()}) {
            assertEquals(BodyMass.GHAST_MOMENT, moment, EPSILON);
        }
        for (double product : new double[] {built.xy(), built.xz(), built.yz()}) {
            assertEquals(0.0, product, EPSILON);
        }
    }

    @Test
    void aBlockCountsByHowFarOutItIs() {
        // A block of 600 kilograms, 3 to the left and 4 up.
        BodyMass loaded = BodyMass.BARE.with(600.0, 3.0, 4.0, 0.0);
        assertEquals(BodyMass.GHAST_MASS + 600.0, loaded.mass());
        assertEquals(100.0 + 600.0 * 16.0, loaded.xx() - BodyMass.GHAST_MOMENT, EPSILON);
        assertEquals(100.0 + 600.0 * 9.0, loaded.yy() - BodyMass.GHAST_MOMENT, EPSILON);
        assertEquals(100.0 + 600.0 * 25.0, loaded.zz() - BodyMass.GHAST_MOMENT, EPSILON);
        assertEquals(-600.0 * 12.0, loaded.xy(), EPSILON);
        // The same on the other side balances it.
        assertEquals(0.0, loaded.with(600.0, -3.0, 4.0, 0.0).xy(), EPSILON);
    }

    @Test
    void theCentreOfMassMovesTowardTheLoad() {
        // As heavy as the ghast, 6 up: halfway there.
        BodyMass loaded = BodyMass.BARE.with(BodyMass.GHAST_MASS, 0.0, 6.0, 0.0);
        assertEquals(0.0, loaded.centre().distance(0.0, 3.0, 0.0), EPSILON);
        // Each is 3 away from it. Turning about the axis through both is as before, plus the block's own moment.
        double own = BodyMass.GHAST_MASS / 6.0;
        assertEquals(BodyMass.GHAST_MOMENT + own + 2.0 * BodyMass.GHAST_MASS * 9.0, loaded.tensor().m00, EPSILON);
        assertEquals(BodyMass.GHAST_MOMENT + own, loaded.tensor().m11, EPSILON);
    }

    @Test
    void theTensorDoesntDependOnWhereTheBodyIsMeasuredFrom() {
        BodyMass nothing = new BodyMass(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
        BodyMass here = nothing.with(500.0, 1.0, 2.0, 3.0).with(900.0, -2.0, 0.5, 1.0).with(70.0, 4.0, 4.0, -3.0);
        BodyMass there = nothing.with(500.0, 11.0, -5.0, 3.5).with(900.0, 8.0, -6.5, 1.5).with(70.0, 14.0, -3.0, -2.5);
        assertEquals(0.0, here.centre().add(10.0, -7.0, 0.5).distance(there.centre()), EPSILON);
        assertEquals(true, here.tensor().equals(there.tensor(), 1.0E-6));
    }
}
