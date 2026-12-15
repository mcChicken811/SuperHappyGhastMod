package io.github.mcchicken811.superhappyghast.flight;

import io.github.mcchicken811.superhappyghast.ShootFireballPayload;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Fly mode on Happy Ghasts: who may use it, the stamina its boost costs, and what it rules out. A ghast not in fly
 * mode hovers, with vanilla's controls.
 *
 * <p>The pilot's client flies the ghast, as it moves any ridden mount, and reports the attitude each tick. The server
 * checks the pilot, drains the stamina, and syncs the attitude to every client that sees the ghast.
 */
public final class GhastFlight {
    /** A ghast's attitude in fly mode, synced for drawing. Absent while hovering, and not saved. */
    public static final AttachmentType<Quaternionfc> ATTITUDE = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "flight_attitude"),
            builder -> builder.syncWith(ByteBufCodecs.QUATERNIONF, AttachmentSyncPredicate.all()));

    /** The ghast's stamina, saved with it and synced for the stamina bar. */
    public static final AttachmentType<FlightStamina> STAMINA = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "flight_stamina"),
            builder -> builder.initializer(() -> FlightStamina.FULL)
                    .persistent(FlightStamina.CODEC)
                    .syncWith(FlightStamina.STREAM_CODEC, AttachmentSyncPredicate.all()));

    /** Ticks without word from the pilot's client before the server ends fly mode. */
    public static final int SILENCE_TICKS = 20;

    // How far other players' view of the attitude moves toward each update, to smooth uneven packets.
    private static final double REMOTE_FOLLOW = 0.5;

    // Server thread only.
    private static final Map<HappyGhast, Session> SESSIONS = new WeakHashMap<>();

    private GhastFlight() {}

    /**
     * Registers the attachments, the pilot's request and the rules for a pilot in fly mode. Call it before other
     * interaction handlers, so a pilot in fly mode can't use them.
     */
    public static void register() {
        FlyPayload.register();
        UseItemCallback.EVENT.register((player, level, hand) -> refuseWhileFlying(player));
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> refuseWhileFlying(player));
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> refuseWhileFlying(player));
        AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> refuseWhileFlying(player));
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> refuseWhileFlying(player));
        // A tilted ghast swings its riders outside its hitbox, where its collisions can't keep them out of walls.
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(source.is(DamageTypes.IN_WALL) && entity.getVehicle() instanceof HappyGhast ghast
                        && attitude(ghast).active()));
    }

    /**
     * Returns this side's attitude for a ghast.
     *
     * @param ghast the ghast
     * @return the attitude, inactive unless the ghast is flying or levelling out
     */
    public static FlightAttitude attitude(HappyGhast ghast) {
        return ((FlyingGhast) ghast).superhappyghast$flightAttitude();
    }

    /**
     * Returns whether a ghast is flying, as far as this side knows.
     *
     * @param ghast the ghast
     * @return true in fly mode, false while levelling out afterwards
     */
    public static boolean inFlyMode(HappyGhast ghast) {
        return ghast.getAttached(ATTITUDE) != null || attitude(ghast).pilotFlies();
    }

    /**
     * Returns whether a player is piloting a ghast in fly mode. Their mouse steers, so they can't use items or the
     * equipment screen. They can still shoot and raise the shields.
     *
     * @param player the player
     * @return true for the front rider of a ghast in fly mode
     */
    public static boolean isFlyModePilot(Player player) {
        HappyGhast ghast = ShootFireballPayload.frontSeatMount(player);
        return ghast != null && inFlyMode(ghast);
    }

    /**
     * Returns a ghast's stamina now.
     *
     * @param ghast the ghast
     * @return the stamina from 0 to 1
     */
    public static double stamina(HappyGhast ghast) {
        return ghast.getAttachedOrElse(STAMINA, FlightStamina.FULL).at(ghast.level().getGameTime());
    }

    /**
     * Returns the ghast a player pilots, which they could switch to fly mode.
     *
     * @param player the player
     * @return the harnessed adult ghast they ride in front, or null
     */
    public static @Nullable HappyGhast pilotedMount(Player player) {
        HappyGhast ghast = ShootFireballPayload.frontSeatMount(player);
        return ghast != null && !ghast.isBaby() && !ghast.getItemBySlot(EquipmentSlot.BODY).isEmpty() ? ghast : null;
    }

    /**
     * Returns where a pilot sees from: above their seat along the body's up direction, which fly mode tilts.
     *
     * @param ghast the ghast
     * @param pilot its front rider
     * @return their eyes in the world
     */
    public static Vec3 pilotEye(HappyGhast ghast, Player pilot) {
        FlightAttitude attitude = attitude(ghast);
        if (!attitude.active()) {
            return pilot.getEyePosition();
        }
        Vector3d up = attitude.rotation().transform(new Vector3d(0.0, pilot.getEyeHeight(), 0.0));
        return pilot.position().add(up.x, up.y, up.z);
    }

    /**
     * Applies a pilot's state on the server: starts, continues or ends fly mode.
     *
     * @param pilot the player
     * @param request their state
     */
    public static void request(Player pilot, FlyPayload request) {
        HappyGhast ghast = pilotedMount(pilot);
        if (ghast == null) {
            return;
        }
        Session session = SESSIONS.get(ghast);
        if (!request.flying()) {
            if (session != null && session.pilot.equals(pilot.getUUID())) {
                stop(ghast);
            }
            return;
        }
        Quaternionf attitude = new Quaternionf(request.attitude());
        float length = attitude.lengthSquared();
        if (!(length > 0.5F && length < 2.0F)) {
            return;
        }
        attitude.normalize();
        if (session == null || !session.pilot.equals(pilot.getUUID())) {
            session = new Session(pilot.getUUID());
            SESSIONS.put(ghast, session);
            pilot.stopUsingItem();
        }
        session.boost = request.boost();
        session.heardAt = ghast.level().getGameTime();
        ghast.setAttached(ATTITUDE, attitude);
    }

    /**
     * Goes back to hovering. The ghast then levels out on every side.
     *
     * @param ghast the ghast, on the server
     */
    public static void stop(HappyGhast ghast) {
        SESSIONS.remove(ghast);
        ghast.removeAttached(ATTITUDE);
    }

    /**
     * Drains a boosting ghast's stamina, and ends fly mode when the pilot leaves or their client goes quiet. On both
     * sides it then advances the attitude. Called at the end of every tick.
     *
     * @param ghast the ghast
     */
    public static void tick(HappyGhast ghast) {
        boolean server = !ghast.level().isClientSide();
        if (server) {
            Session session = SESSIONS.get(ghast);
            if (session != null) {
                tickSession(ghast, session);
            }
        }
        Quaternionfc synced = ghast.getAttached(ATTITUDE);
        attitude(ghast).tick(synced == null ? null : new Quaterniond(synced), ghast.yBodyRot,
                server ? 1.0 : REMOTE_FOLLOW);
    }

    private static void tickSession(HappyGhast ghast, Session session) {
        long now = ghast.level().getGameTime();
        boolean piloted = false;
        for (Entity rider : ghast.getPassengers()) {
            piloted |= rider instanceof Player player && player.getUUID().equals(session.pilot)
                    && pilotedMount(player) == ghast;
        }
        if (session.boost) {
            ghast.setAttached(STAMINA, ghast.getAttachedOrElse(STAMINA, FlightStamina.FULL).boosted(now));
        }
        if (!piloted || now - session.heardAt > SILENCE_TICKS) {
            stop(ghast);
        }
    }

    private static InteractionResult refuseWhileFlying(Player player) {
        return isFlyModePilot(player) ? InteractionResult.FAIL : InteractionResult.PASS;
    }

    private static final class Session {
        final UUID pilot;
        boolean boost;
        long heardAt;

        Session(UUID pilot) {
            this.pilot = pilot;
        }
    }
}
