package io.github.mcchicken811.superhappyghast.deck;

import io.github.mcchicken811.superhappyghast.GhastFrame;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.function.Supplier;

/**
 * Shows blocks on a ghast which way a player looks from their point of view. Blocks turn to the player's look when they
 * are placed or used, but the ghast can face and tilt any way.
 */
public final class DeckView {
    private DeckView() {}

    /**
     * Runs a player's click on a block. If the block is on a ghast, the player's look is turned into the ghast's frame
     * meanwhile.
     *
     * @param player the player
     * @param pos the clicked block's position
     * @param click the click
     * @param <T> what the click returns
     * @return the click's result
     */
    public static <T> T during(Player player, BlockPos pos, Supplier<T> click) {
        DeckRegion region = DeckRegion.at(player.level(), pos);
        if (region == null) {
            return click.get();
        }
        float yaw = player.getYRot();
        float headYaw = player.getYHeadRot();
        float pitch = player.getXRot();
        Vec3 look = GhastFrame.directionToLocal(region.ghast(), Vec3.directionFromRotation(pitch, yaw));
        // Straight up or down has no yaw of its own, so it keeps the player's.
        float turned = look.horizontalDistanceSqr() > 1.0E-6
                ? (float) Math.toDegrees(Math.atan2(-look.x, look.z)) : yaw - region.ghast().yBodyRot;
        player.setYRot(turned);
        player.setYHeadRot(turned);
        player.setXRot((float) -Math.toDegrees(Math.asin(Math.clamp(look.y, -1.0, 1.0))));
        try {
            return click.get();
        } finally {
            player.setYRot(yaw);
            player.setYHeadRot(headYaw);
            player.setXRot(pitch);
        }
    }
}
