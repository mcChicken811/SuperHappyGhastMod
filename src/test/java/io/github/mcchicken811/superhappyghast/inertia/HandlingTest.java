package io.github.mcchicken811.superhappyghast.inertia;

import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HandlingTest {
    private static final double RESPONSE = 0.25;

    private static void assertClose(Vector3d expected, Vector3d actual, double off, String message) {
        assertTrue(expected.distance(actual) <= off, message + ": expected " + expected + ", got " + actual);
    }

    /** Blocks in a row from a cell's middle. */
    private static BodyMass row(double mass, double x, double y, double z, double dx, double dy, double dz, int count) {
        BodyMass body = BodyMass.BARE;
        for (int i = 0; i < count; i++) {
            body = body.with(mass, x + dx * i, y + dy * i, z + dz * i);
        }
        return body;
    }

    @Test
    void aBareGhastAnswersAsIfItHadNoInertia() {
        Vector3d wanted = new Vector3d(0.05, -0.03, 0.07);
        Vector3d rate = new Vector3d(-0.02, 0.04, 0.01);
        Vector3d expected = new Vector3d(wanted).sub(rate).mul(RESPONSE);
        Handling bare = Handling.BARE;
        assertClose(expected, bare.turnAcceleration(bare.torque(wanted, rate, RESPONSE), rate), 1.0E-12, "Turning");
        assertClose(expected, bare.acceleration(bare.force(wanted, rate, RESPONSE)), 1.0E-12, "Moving");
        assertEquals(1.0, bare.slowdown());
        assertEquals(1.0, bare.yawSlowdown(), 1.0E-12);
        assertEquals(1.0, bare.tiltSlowdown(), 1.0E-12);
    }

    @Test
    void theGhastPushesAsHardWithAnyLoad() {
        Vector3d wanted = new Vector3d(0.0, 0.0, 0.5);
        // Four times as heavy.
        Handling loaded = new Handling(BodyMass.BARE.with(3.0 * BodyMass.GHAST_MASS, 0.0, 2.5, 0.0));
        Vector3d bareForce = Handling.BARE.force(wanted, new Vector3d(), RESPONSE);
        Vector3d force = loaded.force(wanted, new Vector3d(), RESPONSE);
        assertEquals(bareForce.z, force.z, 1.0E-9);
        assertEquals(0.25, loaded.acceleration(force).z / Handling.BARE.acceleration(bareForce).z, 1.0E-9);
        // Force is mass times acceleration.
        assertClose(force, loaded.acceleration(force).mul(loaded.body().mass()), 1.0E-6, "F = ma");
    }

    @Test
    void torqueWithoutControlsKeepsAngularMomentum() {
        // A lopsided body left alone tumbles, but its momentum stays in the world. Small steps, so the sums are exact.
        Handling body = new Handling(row(2_400.0, -1.5, 2.5, -1.5, 1.0, 0.0, 0.3, 12));
        Vector3d rate = new Vector3d(0.05, 0.02, -0.04);
        var tensor = body.body().tensor();
        var attitude = new org.joml.Quaterniond();
        Vector3d before = attitude.transform(tensor.transform(new Vector3d(rate)));
        double energy = rate.dot(tensor.transform(new Vector3d(rate)));
        int parts = 2_000;
        for (int i = 0; i < 100 * parts; i++) {
            rate.fma(1.0 / parts, body.turnAcceleration(new Vector3d(), rate));
            double angle = rate.length();
            attitude.rotateAxis(angle / parts, rate.x / angle, rate.y / angle, rate.z / angle);
        }
        Vector3d after = attitude.transform(tensor.transform(new Vector3d(rate)));
        assertClose(before, after, 0.01 * before.length(), "Angular momentum");
        assertEquals(energy, rate.dot(tensor.transform(new Vector3d(rate))), 0.01 * energy);
    }

    @Test
    void aLongBuildTurnsSlowerAboutSomeAxesThanOthers() {
        // A plank of wood to the left: easy to pitch, hard to yaw and roll.
        Handling plank = new Handling(row(500.0, 1.5, 2.5, -0.5, 1.0, 0.0, 0.0, 20));
        double[] share = new double[3];
        for (int axis = 0; axis < 3; axis++) {
            Vector3d wanted = new Vector3d().setComponent(axis, 0.05);
            Vector3d change = plank.turnAcceleration(plank.torque(wanted, new Vector3d(), RESPONSE), new Vector3d());
            share[axis] = change.get(axis) / (0.05 * RESPONSE);
        }
        assertTrue(share[0] > 0.5, "Pitching should change little, but is " + share[0]);
        assertTrue(share[1] < 0.1 && share[2] < 0.1, "Yaw and roll should be slower: " + share[1] + ", " + share[2]);
    }

    @Test
    void everyBuildGetsCloserToWhatTheControlsAskForWithoutSwingingPast() {
        Random random = new Random(811);
        for (int build = 0; build < 400; build++) {
            BodyMass body = BodyMass.BARE;
            // Up to gold, up to 50 blocks, anywhere a ghast can carry them, in a clump so that it is lopsided.
            double mass = 20.0 * Math.pow(965.0, random.nextDouble());
            Vector3d clump = new Vector3d(random.nextInt(100) - 50, random.nextInt(100) - 50, random.nextInt(100) - 50);
            for (int i = random.nextInt(50); i >= 0; i--) {
                body = body.with(mass, clump.x + random.nextInt(5), clump.y + random.nextInt(5), clump.z + random.nextInt(5));
            }
            Handling handling = new Handling(body);
            Vector3d wanted = new Vector3d(random.nextDouble() - 0.5, random.nextDouble() - 0.5, random.nextDouble() - 0.5)
                    .mul(0.15);
            Vector3d rate = new Vector3d();
            double missing = wanted.length();
            for (int tick = 0; tick < 1_000; tick++) {
                rate.add(handling.turnAcceleration(handling.torque(wanted, rate, RESPONSE), rate));
                double now = rate.distance(wanted);
                // Once it is there, only rounding is left.
                assertTrue(now < missing || now < 1.0E-12, "Build " + build + " got further from the turn it was asked for");
                missing = now;
            }
            // In the slowest direction, what is missing shrinks by a share of the response in each tick.
            double slowest = body.xx() + body.yy() + body.zz();
            assertTrue(missing <= wanted.length() * Math.pow(1.0 - RESPONSE * BodyMass.GHAST_MOMENT / slowest, 1_000)
                    + 1.0E-9, "Build " + build + " is too slow, " + missing + " short");
        }
    }
}
