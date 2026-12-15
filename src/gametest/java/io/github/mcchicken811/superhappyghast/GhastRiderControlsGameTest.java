package io.github.mcchicken811.superhappyghast;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.level.GameType;

public class GhastRiderControlsGameTest {
    @GameTest
    public void leaveRequestDismountsAnySeat(GameTestHelper test) {
        HappyGhast ghast = test.spawnWithNoFreeWill(EntityTypes.HAPPY_GHAST, 3, 1, 2);
        Player pilot = test.makeMockPlayer(GameType.SURVIVAL);
        Player passenger = test.makeMockPlayer(GameType.SURVIVAL);
        test.assertTrue(pilot.startRiding(ghast, true, false), "Pilot could not mount");
        test.assertTrue(passenger.startRiding(ghast, true, false), "Passenger could not mount");

        test.assertTrue(LeaveGhastPayload.leave(passenger), "Back-seat rider should leave");
        test.assertTrue(passenger.getVehicle() == null && ghast.getFirstPassenger() == pilot,
                "Only the back-seat rider should have left");
        test.assertTrue(LeaveGhastPayload.leave(pilot), "Pilot should leave");
        test.assertTrue(pilot.getVehicle() == null && !ghast.isVehicle(), "Ghast should be empty");
        test.assertFalse(LeaveGhastPayload.leave(pilot), "A player on foot has nothing to leave");
        test.succeed();
    }

    @GameTest
    public void leaveRequestIgnoresOtherVehicles(GameTestHelper test) {
        Boat boat = test.spawn(EntityTypes.OAK_BOAT, 3, 1, 2);
        Player rider = test.makeMockPlayer(GameType.SURVIVAL);
        test.assertTrue(rider.startRiding(boat, true, false), "Rider could not board the boat");
        test.assertFalse(LeaveGhastPayload.leave(rider), "Leave request should not apply to a boat");
        test.assertTrue(rider.getVehicle() == boat, "Rider should still be in the boat");
        test.succeed();
    }
}
