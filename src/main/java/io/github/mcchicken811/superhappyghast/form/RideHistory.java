package io.github.mcchicken811.superhappyghast.form;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * How long each player has ridden one ghast in the recent past, counted in one-minute buckets of game time.
 *
 * <p>Only the last {@value #WINDOW_MINUTES} minutes count. Older buckets are dropped as new time is recorded.
 * The server thread owns each instance.
 */
public final class RideHistory {
    /** Minutes of riding that count toward a player's score. */
    public static final int WINDOW_MINUTES = 20;

    /** Game ticks in one minute. */
    public static final int TICKS_PER_MINUTE = 1200;

    /** Saves the history with the ghast as a list of buckets. */
    public static final Codec<RideHistory> CODEC = Bucket.CODEC.listOf().xmap(RideHistory::fromBuckets,
            RideHistory::buckets);

    private final Map<UUID, TreeMap<Long, Integer>> ticksByMinute = new HashMap<>();

    /**
     * Counts one tick of riding.
     *
     * @param player the rider
     * @param gameTime the current game time
     */
    public void record(UUID player, long gameTime) {
        long minute = Math.floorDiv(gameTime, TICKS_PER_MINUTE);
        ticksByMinute.computeIfAbsent(player, key -> new TreeMap<>()).merge(minute, 1, Integer::sum);
        prune(gameTime);
    }

    /**
     * Returns how long a player rode within the window.
     *
     * @param player the rider
     * @param gameTime the current game time
     * @return ticks ridden in the last {@value #WINDOW_MINUTES} minutes
     */
    public int recentTicks(UUID player, long gameTime) {
        TreeMap<Long, Integer> minutes = ticksByMinute.get(player);
        if (minutes == null) {
            return 0;
        }
        int total = 0;
        for (int ticks : minutes.tailMap(oldestCountedMinute(gameTime), true).values()) {
            total += ticks;
        }
        return total;
    }

    private static long oldestCountedMinute(long gameTime) {
        return Math.floorDiv(gameTime, TICKS_PER_MINUTE) - (WINDOW_MINUTES - 1);
    }

    private void prune(long gameTime) {
        long oldest = oldestCountedMinute(gameTime);
        ticksByMinute.values().forEach(minutes -> minutes.headMap(oldest, false).clear());
        ticksByMinute.values().removeIf(Map::isEmpty);
    }

    private static RideHistory fromBuckets(List<Bucket> buckets) {
        RideHistory history = new RideHistory();
        for (Bucket bucket : buckets) {
            history.ticksByMinute.computeIfAbsent(bucket.player(), key -> new TreeMap<>())
                    .merge(bucket.minute(), bucket.ticks(), Integer::sum);
        }
        return history;
    }

    private List<Bucket> buckets() {
        List<Bucket> buckets = new ArrayList<>();
        ticksByMinute.forEach((player, minutes) ->
                minutes.forEach((minute, ticks) -> buckets.add(new Bucket(player, minute, ticks))));
        return buckets;
    }

    private record Bucket(UUID player, long minute, int ticks) {
        static final Codec<Bucket> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                UUIDUtil.CODEC.fieldOf("player").forGetter(Bucket::player),
                Codec.LONG.fieldOf("minute").forGetter(Bucket::minute),
                Codec.INT.fieldOf("ticks").forGetter(Bucket::ticks)
        ).apply(instance, Bucket::new));
    }
}
