package io.github.mcchicken811.superhappyghast.deck;

import io.github.mcchicken811.superhappyghast.GhastFrame;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import io.github.mcchicken811.superhappyghast.seat.GhastSeats;
import io.github.mcchicken811.superhappyghast.seat.SeatChoice;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniondc;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.OptionalDouble;

/**
 * Sleeping in beds on ghasts. Vanilla does the sleeping, and keeps the bed's position, which is in the ghast's region.
 * This puts sleepers where the bed is in the world, and keeps them in it when the ghast moves or tilts.
 */
public final class DeckBeds {
    // Vanilla's: how far above the mattress sleepers lie, and how far away a bed can be used.
    private static final double ABOVE_BED = 0.125;
    private static final double REACH = 3.0;
    private static final double REACH_UP = 2.0;

    private DeckBeds() {}

    /**
     * Returns the region of the ghast that someone sleeps on.
     *
     * @param sleeper anyone
     * @return the region, or null for someone awake or in a bed in the world
     */
    public static @Nullable DeckRegion region(LivingEntity sleeper) {
        BlockPos bed = sleeper.getSleepingPos().orElse(null);
        return bed != null ? DeckRegion.at(sleeper.level(), bed) : null;
    }

    /**
     * Returns whether a bed on a ghast is near enough for a player to lie down in, by vanilla's limits.
     *
     * @param player the player
     * @param region the ghast's region
     * @param bed either half of the bed
     * @return true if the player can reach it
     */
    public static boolean isReachable(Player player, DeckRegion region, BlockPos bed) {
        Vec3 distance = region.fromWorld(player.position()).subtract(Vec3.atBottomCenterOf(bed));
        return Math.abs(distance.x) <= REACH && Math.abs(distance.y) <= REACH_UP && Math.abs(distance.z) <= REACH;
    }

    /**
     * Returns where a sleeper lies.
     *
     * @param region the ghast's region
     * @param bed the bed's head
     * @param height how high the bed is
     * @param position the ghast's position
     * @param rotation the ghast's rotation
     * @return the place in the world
     */
    private static Vec3 lying(DeckRegion region, BlockPos bed, double height, Vec3 position, Quaterniondc rotation) {
        Vec3 local = region.toLocal(Vec3.upFromBottomCenterOf(bed, height + ABOVE_BED));
        return position.add(GhastFrame.fromFeet(region.ghast(), local, rotation));
    }

    /**
     * Returns where a sleeper on a ghast lies between two ticks, for drawing.
     *
     * @param sleeper the sleeper
     * @param partialTick the fraction of the current tick
     * @return the place in the world, or null for someone who doesn't sleep on a ghast
     */
    public static @Nullable Vec3 lying(LivingEntity sleeper, float partialTick) {
        BlockPos bed = sleeper.getSleepingPos().orElse(null);
        DeckRegion region = region(sleeper);
        if (bed == null || region == null) {
            return null;
        }
        OptionalDouble height = height(sleeper.level(), region, bed);
        return height.isEmpty() ? null : lying(region, bed, height.getAsDouble(),
                region.ghast().getPosition(partialTick), GhastFrame.rotation(region.ghast(), partialTick));
    }

    private static OptionalDouble height(Level level, DeckRegion region, BlockPos bed) {
        BlockState state = region.stateAt(bed);
        return state.getBlock() instanceof AbstractBedBlock block ? block.getSleepHeight(state, level, bed)
                : OptionalDouble.empty();
    }

    /**
     * Lays someone in a bed on a ghast.
     *
     * @param sleeper who lies down
     * @param region the ghast's region
     * @param bed the bed's head
     * @param height how high the bed is
     */
    public static void layDown(LivingEntity sleeper, DeckRegion region, BlockPos bed, double height) {
        sleeper.setPos(lying(region, bed, height, region.ghast().position(), GhastFrame.rotation(region.ghast())));
    }

    /**
     * Keeps a sleeper in their bed after the ghast has moved. Does nothing for anyone else.
     *
     * @param sleeper the sleeper
     */
    public static void follow(LivingEntity sleeper) {
        Vec3 at = lying(sleeper, 1.0F);
        if (at != null) {
            sleeper.setPos(at);
            sleeper.setDeltaMovement(Vec3.ZERO);
            sleeper.resetFallDistance();
        }
    }

    // On the server sleepers move with the ghast, because vanilla puts players back after their own tick.
    static void carry(HappyGhast ghast) {
        if (!(ghast.level() instanceof ServerLevel level)) {
            return;
        }
        for (ServerPlayer player : List.copyOf(level.players())) {
            DeckRegion region = region(player);
            if (region != null && region.ghast() == ghast) {
                follow(player);
                level.getChunkSource().move(player);
            }
        }
    }

    /**
     * Returns whether a player needn't be waited for, because they sleep on a ghast that someone else pilots.
     *
     * @param ghast the ghast
     * @param player the player
     * @return true if the ghast can fly on with them
     */
    public static boolean isCarried(HappyGhast ghast, Player player) {
        DeckRegion region = region(player);
        return region != null && region.ghast() == ghast
                && GhastSeats.riderIn(ghast, SeatChoice.FRONT) instanceof Player;
    }

    /**
     * Gets someone out of a bed on a ghast, beside it if there is room. Follows {@code LivingEntity.stopSleeping}.
     *
     * @param sleeper the sleeper
     * @param region the ghast's region
     * @param bed the bed's head
     */
    public static void getUp(LivingEntity sleeper, DeckRegion region, BlockPos bed) {
        Level level = sleeper.level();
        BlockState state = region.stateAt(bed);
        if (!(state.getBlock() instanceof AbstractBedBlock block)) {
            return;
        }
        level.setBlockAndUpdate(bed, state.setValue(AbstractBedBlock.OCCUPIED, false));
        block.onStopSleeping(level, bed);
        float facing = yaw(GhastFrame.directionToLocal(region.ghast(),
                Vec3.directionFromRotation(0.0F, sleeper.getYRot())));
        Vec3 standing = AbstractBedBlock.findStandUpPosition(sleeper.getType(), level, bed,
                state.getValue(AbstractBedBlock.FACING), facing)
                .orElseGet(() -> Vec3.upFromBottomCenterOf(bed.above(), 0.1));
        Vec3 look = region.directionToWorld(Vec3.atBottomCenterOf(bed).subtract(standing));
        sleeper.setPos(region.toWorld(standing.x, standing.y, standing.z));
        sleeper.setYRot(yaw(look));
        sleeper.setXRot(0.0F);
    }

    private static float yaw(Vec3 direction) {
        return (float) Mth.wrapDegrees(Math.toDegrees(Mth.atan2(direction.z, direction.x)) - 90.0);
    }

    /**
     * Seats a player who woke up on a ghast in flight, where nobody can stand.
     *
     * @param player the player
     * @param ghast the ghast
     */
    public static void sitUp(ServerPlayer player, HappyGhast ghast) {
        if (player.isAlive() && ghast.isAlive() && GhastFlight.attitude(ghast).active()
                && GhastSeats.firstOpen(ghast) >= 0) {
            player.startRiding(ghast);
        }
    }
}
