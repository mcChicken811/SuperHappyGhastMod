package io.github.mcchicken811.superhappyghast.seat;

import io.github.mcchicken811.superhappyghast.GhastFrame;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import io.github.mcchicken811.superhappyghast.deck.GhastDeck;
import io.github.mcchicken811.superhappyghast.flight.FlightAttitude;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Seats on Happy Ghasts. A player who clicks a harnessed ghast sits in the seat on the side they clicked, and keeps
 * it until they get off. Only the front seat steers, so a ghast with an empty front seat has no pilot.
 *
 * <p>Vanilla seats riders by their order of boarding, so the first aboard always steers. This class replaces that
 * order with a seat per rider, synced to clients so every client places riders the same way.
 */
public final class GhastSeats {
    /** Each rider's seat. Synced, not saved: riders take a seat again when they board after loading. */
    public static final AttachmentType<SeatMap> SEATS = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "seats"),
            builder -> builder.initializer(() -> SeatMap.EMPTY)
                    .syncWith(SeatMap.STREAM_CODEC, AttachmentSyncPredicate.all()));

    // Server thread only. The seat a clicking player is about to take.
    private static final Map<Player, Integer> CHOSEN = new WeakHashMap<>();

    private GhastSeats() {}

    /** Loads this class so its attachment registers during mod initialization. */
    public static void register() {}

    /**
     * Returns a ghast's seats.
     *
     * @param ghast the ghast
     * @return each rider's seat
     */
    public static SeatMap seats(HappyGhast ghast) {
        return ghast.getAttachedOrElse(SEATS, SeatMap.EMPTY);
    }

    /**
     * Returns a rider's seat.
     *
     * @param ghast the ghast
     * @param rider the rider
     * @return the seat, or -1 if the rider has none yet
     */
    public static int seatOf(HappyGhast ghast, Entity rider) {
        return seats(ghast).seatOf(rider.getUUID());
    }

    /**
     * Returns who sits in a seat.
     *
     * @param ghast the ghast
     * @param seat the seat
     * @return the rider, or null if the seat is free
     */
    public static @Nullable Entity riderIn(HappyGhast ghast, int seat) {
        SeatMap seats = seats(ghast);
        for (Entity rider : ghast.getPassengers()) {
            if (seats.seatOf(rider.getUUID()) == seat) {
                return rider;
            }
        }
        return null;
    }

    /**
     * Returns whether a rider could sit in a seat now.
     *
     * @param ghast the ghast
     * @param seat the seat
     * @return true if nobody sits there and no deck fixture stands on it
     */
    public static boolean isOpen(HappyGhast ghast, int seat) {
        return seats(ghast).isFree(seat) && !GhastDeck.blocksSeat(ghast, seat);
    }

    /**
     * Returns the first open seat, front first.
     *
     * @param ghast the ghast
     * @return the seat, or -1 when every seat is taken or blocked
     */
    public static int firstOpen(HappyGhast ghast) {
        for (int seat = 0; seat < SeatChoice.SEATS; seat++) {
            if (isOpen(ghast, seat)) {
                return seat;
            }
        }
        return -1;
    }

    /**
     * Seats a player who clicked a harnessed ghast in the seat on the side they clicked. A taken seat, or one a deck
     * fixture stands on, leaves them standing.
     *
     * @param ghast the ghast, on the server
     * @param player the clicking player
     * @return whether the player boarded
     */
    public static boolean board(HappyGhast ghast, Player player) {
        int seat = clickedSeat(ghast, player);
        if (!isOpen(ghast, seat)) {
            return false;
        }
        CHOSEN.put(player, seat);
        try {
            return player.startRiding(ghast);
        } finally {
            CHOSEN.remove(player);
        }
    }

    /**
     * Returns the seat on the side of the ghast a player is looking at.
     *
     * @param ghast the ghast
     * @param player the player
     * @return the seat
     */
    public static int clickedSeat(HappyGhast ghast, Player player) {
        // The server has the rotation the player clicked with. Aim past the ghast so a far click still lands.
        Vec3 eye = player.getEyePosition();
        AABB box = ghast.getBoundingBox();
        Vec3 reach = eye.add(player.getLookAngle().scale(eye.distanceTo(box.getCenter()) + box.getXsize()));
        Vec3 point = box.clip(eye, reach).orElse(eye);
        // In the frame of the body the player sees. While anyone rides, it matches the yaw vanilla seats turn with.
        Vec3 local = GhastFrame.toLocal(ghast, point);
        return SeatChoice.seatFor(local.x, local.z);
    }

    /**
     * Gives a new rider a seat: the one they clicked, or else the first open seat, front first.
     *
     * @param ghast the ghast
     * @param rider the rider who just boarded
     */
    public static void onBoarded(HappyGhast ghast, Entity rider) {
        if (ghast.level().isClientSide()) {
            return;
        }
        SeatMap seats = seats(ghast);
        Integer chosen = rider instanceof Player player ? CHOSEN.remove(player) : null;
        int seat = chosen != null && isOpen(ghast, chosen) ? chosen : firstOpen(ghast);
        if (seat >= 0) {
            ghast.setAttached(SEATS, seats.with(rider.getUUID(), seat));
        }
    }

    /**
     * Frees a leaving rider's seat. The other riders stay where they are.
     *
     * @param ghast the ghast
     * @param rider the rider who got off
     */
    public static void onLeft(HappyGhast ghast, Entity rider) {
        if (!ghast.level().isClientSide() && seats(ghast).seatOf(rider.getUUID()) >= 0) {
            ghast.setAttached(SEATS, seats(ghast).without(rider.getUUID()));
        }
    }

    /**
     * Returns where a rider sits relative to the ghast's feet. On a tilted ghast the seat turns with the body, and the
     * point allows for vanilla placing the rider straight below it, so the rider sits along the body's up direction.
     *
     * @param ghast the ghast
     * @param rider the rider
     * @param dimensions the ghast's current dimensions, which carry its seat positions
     * @return the seat's position, or null to place the rider as vanilla does until its seat syncs
     */
    public static @Nullable Vec3 seatPosition(HappyGhast ghast, Entity rider, EntityDimensions dimensions) {
        int seat = seatOf(ghast, rider);
        if (seat < 0) {
            return null;
        }
        FlightAttitude attitude = GhastFlight.attitude(ghast);
        if (!attitude.active()) {
            return dimensions.attachments().getClamped(EntityAttachment.PASSENGER, seat, ghast.getYRot());
        }
        Vec3 level = dimensions.attachments().getClamped(EntityAttachment.PASSENGER, seat, 0.0F);
        double centre = GhastFrame.centreHeight(ghast);
        double sitting = rider.getVehicleAttachmentPoint(ghast).y;
        Vector3d feet = attitude.rotation().transform(new Vector3d(level.x, level.y - sitting - centre, level.z));
        return new Vec3(feet.x, feet.y + centre + sitting, feet.z);
    }
}
