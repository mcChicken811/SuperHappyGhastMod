package io.github.mcchicken811.superhappyghast.flight;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShotFlightTest {
    /** Moves a shot tick by tick as vanilla's AbstractHurtingProjectile does. */
    private static double simulate(int ticks, double carried) {
        double speed = 0.1 + carried;
        double distance = 0.0;
        for (int i = 0; i < ticks; i++) {
            speed = (speed + 0.1) * 0.95;
            distance += speed;
        }
        return distance;
    }

    @Test
    void distanceMatchesVanillasFireballs() {
        for (int ticks : new int[] {1, 5, 20, 100}) {
            assertEquals(simulate(ticks, 0.0), ShotFlight.distance(ticks, 0.0), 1.0E-6);
            assertEquals(simulate(ticks, 1.2), ShotFlight.distance(ticks, 1.2), 1.0E-6);
        }
    }

    @Test
    void aShotAtTheMeetingPointMeetsTheTarget() {
        Vec3 target = new Vec3(5.0, -3.0, 40.0);
        Vec3 velocity = new Vec3(0.25, 0.0, -0.05);
        for (Vec3 ghast : new Vec3[] {Vec3.ZERO, new Vec3(0.0, 0.0, 1.2)}) {
            Vec3 aim = ShotFlight.meetingPoint(Vec3.ZERO, target, velocity, ghast);
            double ticks = (aim.x - target.x) / velocity.x;
            double carried = ShotFlight.carriedSpeed(ghast, aim.normalize());
            assertTrue(ticks > 5.0, "The shot needs time to get there, not " + ticks);
            assertEquals(aim.length(), ShotFlight.distance(ticks, carried), 0.05);
        }
    }

    @Test
    void aimsStraightAtTargetsThatStandStillOrCannotBeCaught() {
        Vec3 target = new Vec3(0.0, 0.0, 30.0);
        assertSame(target, ShotFlight.meetingPoint(Vec3.ZERO, target, Vec3.ZERO, Vec3.ZERO));
        assertSame(target, ShotFlight.meetingPoint(Vec3.ZERO, target, new Vec3(0.0, 0.0, 5.0), Vec3.ZERO));
    }
}
