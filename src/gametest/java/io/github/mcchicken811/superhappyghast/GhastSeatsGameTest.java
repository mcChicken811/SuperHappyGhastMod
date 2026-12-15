package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.seat.GhastSeats;
import io.github.mcchicken811.superhappyghast.seat.SeatChoice;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

public class GhastSeatsGameTest {
    private static HappyGhast ghast(GameTestHelper test) {
        HappyGhast ghast = test.spawnWithNoFreeWill(EntityTypes.HAPPY_GHAST, 3, 1, 2);
        ghast.setYRot(0.0F);
        ghast.yBodyRot = 0.0F;
        return ghast;
    }

    /**
     * A player standing 4 blocks out from one side of a ghast facing south, at mid height, looking at it.
     *
     * @param seat the seat on the side to stand at
     */
    private static Player playerAt(GameTestHelper test, HappyGhast ghast, int seat) {
        // The ghast faces south (+z), so its left is east (+x). Each player faces the ghast.
        Vec3 out = switch (seat) {
            case SeatChoice.FRONT -> new Vec3(0, 0, 4);
            case SeatChoice.BACK -> new Vec3(0, 0, -4);
            case SeatChoice.LEFT -> new Vec3(4, 0, 0);
            default -> new Vec3(-4, 0, 0);
        };
        float yaw = switch (seat) {
            case SeatChoice.FRONT -> 180.0F;
            case SeatChoice.BACK -> 0.0F;
            case SeatChoice.LEFT -> 90.0F;
            default -> -90.0F;
        };
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        Vec3 feet = ghast.getBoundingBox().getCenter().add(out).subtract(0, player.getEyeHeight(), 0);
        player.snapTo(feet.x, feet.y, feet.z, yaw, 0.0F);
        return player;
    }

    @GameTest
    public void clickingASideTakesThatSeat(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        for (int seat : new int[] {SeatChoice.BACK, SeatChoice.LEFT, SeatChoice.RIGHT, SeatChoice.FRONT}) {
            Player player = playerAt(test, ghast, seat);
            test.assertTrue(GhastSeats.clickedSeat(ghast, player) == seat, "Looking at side " + seat + " picked "
                    + GhastSeats.clickedSeat(ghast, player));
            test.assertTrue(GhastSeats.board(ghast, player), "Player could not board seat " + seat);
            test.assertTrue(GhastSeats.seatOf(ghast, player) == seat, "Player should sit in seat " + seat);
            // The rider sits over that side: the left seat is on the ghast's left, east of its centre.
            ghast.positionRider(player);
            Vec3 offset = player.position().subtract(ghast.position());
            test.assertTrue(switch (seat) {
                case SeatChoice.FRONT -> offset.z > 1.0;
                case SeatChoice.BACK -> offset.z < -1.0;
                case SeatChoice.LEFT -> offset.x > 1.0;
                default -> offset.x < -1.0;
            }, "Seat " + seat + " is at the wrong place: " + offset);
        }
        test.succeed();
    }

    @GameTest
    public void takenSeatLeavesThePlayerOff(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player first = playerAt(test, ghast, SeatChoice.FRONT);
        Player second = playerAt(test, ghast, SeatChoice.FRONT);
        test.assertTrue(GhastSeats.board(ghast, first), "First player could not board");
        test.assertFalse(GhastSeats.board(ghast, second), "Second player took a taken seat");
        test.assertTrue(second.getVehicle() == null, "Second player should still be standing");
        test.succeed();
    }

    @GameTest
    public void onlyTheFrontSeatSteersAndRidersKeepTheirSeats(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player back = playerAt(test, ghast, SeatChoice.BACK);
        Player front = playerAt(test, ghast, SeatChoice.FRONT);
        test.assertTrue(GhastSeats.board(ghast, back), "Back rider could not board");
        test.assertTrue(ShootFireballPayload.frontSeatMount(back) == null, "The first aboard should not steer from the back");
        test.assertTrue(GhastSeats.riderIn(ghast, SeatChoice.FRONT) == null, "Front seat should be empty");
        test.assertTrue(GhastSeats.board(ghast, front), "Front rider could not board");
        test.assertTrue(ShootFireballPayload.frontSeatMount(front) == ghast, "The front seat should steer");

        front.stopRiding();
        test.assertTrue(GhastSeats.seatOf(ghast, back) == SeatChoice.BACK, "Back rider should keep their seat");
        test.assertTrue(GhastSeats.riderIn(ghast, SeatChoice.FRONT) == null, "Nobody should move to the front");
        test.assertTrue(ShootFireballPayload.frontSeatMount(back) == null, "Back rider should not steer");
        test.succeed();
    }

    @GameTest
    public void rightClickingAHarnessedGhastSeatsByAim(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        ghast.setItemSlot(EquipmentSlot.BODY, new ItemStack(Items.HARNESS.white()));
        Player player = playerAt(test, ghast, SeatChoice.LEFT);
        // The same path as a real click: vanilla's interaction, then the ghast's ride.
        player.interactOn(ghast, InteractionHand.MAIN_HAND, ghast.getBoundingBox().getCenter().add(2, 0, 0));
        test.assertTrue(player.getVehicle() == ghast, "Right-clicking should board the ghast");
        test.assertTrue(GhastSeats.seatOf(ghast, player) == SeatChoice.LEFT, "Player should sit on the left");
        test.succeed();
    }
}
