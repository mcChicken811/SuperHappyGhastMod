package io.github.mcchicken811.superhappyghast.deck;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Lets sculk sensors and other listening blocks on ghasts notice vanilla's game events, such as steps and doors.
 * Vanilla finds listeners through the chunks around an event, and a region has none.
 *
 * <p>A listener on a ghast gets the event's place in its own region, where the distance is the same and wool on the
 * ghast muffles it. Blocks in the world between the two don't.
 */
public final class DeckVibrations {
    private DeckVibrations() {}

    /**
     * Tells the blocks on every ghast around an event.
     *
     * @param level the level
     * @param event what happened
     * @param position where it happened, which can be in a ghast's region
     * @param context who or what did it
     * @return where it happened in the world, for everyone there
     */
    public static Vec3 post(ServerLevel level, Holder<GameEvent> event, Vec3 position, GameEvent.Context context) {
        DeckRegion source = DeckRegion.at(level, position.x, position.y, position.z);
        Vec3 inWorld = source != null ? source.toWorld(position.x, position.y, position.z) : position;
        double range = 2.0 * event.value().notificationRadius() + 2.0;
        for (HappyGhast ghast : DeckBlocks.near(level, AABB.ofSize(inWorld, range, range, range))) {
            DeckRegion region = new DeckRegion(ghast);
            // A block's own event keeps its exact place, because a sensor ignores being placed itself.
            Vec3 at = region.equals(source) ? position : region.fromWorld(inWorld);
            for (GameEventListener listener : listeners(level, ghast)) {
                if (isInRange(level, listener, at)) {
                    listener.handleGameEvent(level, event, context, at);
                }
            }
        }
        return inWorld;
    }

    // Collected first, because what one of them does can change the blocks.
    private static List<GameEventListener> listeners(ServerLevel level, HappyGhast ghast) {
        List<GameEventListener> listeners = new ArrayList<>();
        for (DeckBlock block : DeckBlocks.of(ghast).all()) {
            BlockEntity entity = block.entity();
            if (entity != null && block.state().getBlock() instanceof EntityBlock type
                    && !block.state().is(DeckRules.INERT)) {
                GameEventListener listener = type.getListener(level, entity);
                if (listener != null) {
                    listeners.add(listener);
                }
            }
        }
        return listeners;
    }

    // As vanilla's EuclideanGameEventListenerRegistry.
    private static boolean isInRange(ServerLevel level, GameEventListener listener, Vec3 at) {
        Vec3 ear = listener.getListenerSource().getPosition(level).orElse(null);
        int radius = listener.getListenerRadius();
        return ear != null && BlockPos.containing(ear).distSqr(BlockPos.containing(at)) <= radius * radius;
    }

    /**
     * Returns where something is for a listener that may be on a ghast.
     *
     * @param level the level
     * @param listener the listener
     * @param position the place in the world
     * @return the place in the listener's region, or the same for a listener in the world
     */
    public static Vec3 nextTo(ServerLevel level, GameEventListener listener, Vec3 position) {
        @Nullable Vec3 ear = listener.getListenerSource().getPosition(level).orElse(null);
        return ear == null || DeckRegion.inRegions(position.y) ? position
                : DeckRegion.nextTo(level, BlockPos.containing(ear), position);
    }
}
