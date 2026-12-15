package io.github.mcchicken811.superhappyghast.deck;

import io.github.mcchicken811.superhappyghast.GhastFrame;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Places a block on a deck spot as if the player had used it on the ground there. Blocks turn toward the player in the
 * ghast's frame, whichever way the ghast faces.
 */
final class DeckPlaceContext extends BlockPlaceContext {
    private final Vec3 toPlayer;
    private final Direction facingPlayer;
    private final boolean attachesToFloor;

    DeckPlaceContext(Player player, InteractionHand hand, ItemStack stack, DeckCell cell, boolean attachesToFloor) {
        super(player.level(), player, hand, stack, onGround(cell.anchor()));
        DeckSpot spot = cell.spot();
        this.toPlayer = GhastFrame.toLocal(cell.ghast(), player.position())
                .subtract(spot.left(), DeckSpot.TOP, spot.forward());
        this.attachesToFloor = attachesToFloor;
        this.facingPlayer = Math.abs(toPlayer.z) >= Math.abs(toPlayer.x)
                ? (toPlayer.z >= 0.0 ? Direction.SOUTH : Direction.NORTH)
                : (toPlayer.x >= 0.0 ? Direction.EAST : Direction.WEST);
    }

    private static BlockHitResult onGround(BlockPos anchor) {
        return new BlockHitResult(Vec3.atBottomCenterOf(anchor), Direction.UP, anchor, false);
    }

    @Override
    public Direction getHorizontalDirection() {
        return facingPlayer.getOpposite();
    }

    @Override
    public float getRotation() {
        // The yaw of a player who looks from where they stand toward the spot.
        return (float) Math.toDegrees(Math.atan2(toPlayer.x, -toPlayer.z));
    }

    @Override
    public Direction getNearestLookingDirection() {
        return getNearestLookingDirections()[0];
    }

    @Override
    public Direction getNearestLookingVerticalDirection() {
        return Direction.DOWN;
    }

    // Level with the player, because the ghast's top is usually above them. Things that hang on a face, such as
    // grindstones and buttons, stand on the ghast.
    @Override
    public Direction[] getNearestLookingDirections() {
        Direction ahead = getHorizontalDirection();
        Direction side = ahead.getClockWise();
        return attachesToFloor
                ? new Direction[] {Direction.DOWN, ahead, side, side.getOpposite(), ahead.getOpposite(), Direction.UP}
                : new Direction[] {ahead, Direction.DOWN, side, side.getOpposite(), ahead.getOpposite(), Direction.UP};
    }
}
