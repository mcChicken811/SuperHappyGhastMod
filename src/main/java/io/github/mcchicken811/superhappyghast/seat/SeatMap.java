package io.github.mcchicken811.superhappyghast.seat;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Which seat each rider of a ghast sits in.
 *
 * @param seats seat number by rider, numbered as in {@link SeatChoice}
 */
public record SeatMap(Map<UUID, Integer> seats) {
    /** No riders. */
    public static final SeatMap EMPTY = new SeatMap(Map.of());

    /** Synced to every client that sees the ghast, which places riders by it. */
    public static final StreamCodec<ByteBuf, SeatMap> STREAM_CODEC =
            ByteBufCodecs.<ByteBuf, UUID, Integer, Map<UUID, Integer>>map(HashMap::new, UUIDUtil.STREAM_CODEC,
                    ByteBufCodecs.VAR_INT).map(SeatMap::new, SeatMap::seats);

    /** Copies the map so the value never changes. */
    public SeatMap {
        seats = Map.copyOf(seats);
    }

    /**
     * Returns a rider's seat.
     *
     * @param rider the rider's UUID
     * @return the seat, or -1 if the rider has none
     */
    public int seatOf(UUID rider) {
        return seats.getOrDefault(rider, -1);
    }

    /**
     * Returns whether nobody sits in a seat.
     *
     * @param seat the seat
     * @return true if no rider has it
     */
    public boolean isFree(int seat) {
        return !seats.containsValue(seat);
    }

    /**
     * Returns the first free seat, front first.
     *
     * @return the seat, or -1 when all are taken
     */
    public int firstFree() {
        for (int seat = 0; seat < SeatChoice.SEATS; seat++) {
            if (isFree(seat)) {
                return seat;
            }
        }
        return -1;
    }

    /**
     * Returns this map with a rider seated.
     *
     * @param rider the rider's UUID
     * @param seat the seat
     * @return the new map
     */
    public SeatMap with(UUID rider, int seat) {
        Map<UUID, Integer> copy = new HashMap<>(seats);
        copy.put(rider, seat);
        return new SeatMap(copy);
    }

    /**
     * Returns this map without a rider.
     *
     * @param rider the rider's UUID
     * @return the new map
     */
    public SeatMap without(UUID rider) {
        Map<UUID, Integer> copy = new HashMap<>(seats);
        copy.remove(rider);
        return new SeatMap(copy);
    }
}
