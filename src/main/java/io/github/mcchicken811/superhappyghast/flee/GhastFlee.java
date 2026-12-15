package io.github.mcchicken811.superhappyghast.flee;

import io.github.mcchicken811.superhappyghast.ShootFireballPayload;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import io.github.mcchicken811.superhappyghast.config.ModConfig;
import io.github.mcchicken811.superhappyghast.shield.GhastShields;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Flee mode on Happy Ghasts: who may flee, the stamina it costs, and what fleeing rules out.
 *
 * <p>The pilot's client flies the ghast, as it moves any ridden mount, and reports the attitude each tick. The server
 * checks the pilot, drains the stamina, and syncs the attitude to every client that sees the ghast.
 */
public final class GhastFlee {
    /** The fleeing ghast's attitude, synced for drawing. Absent when not fleeing, and not saved. */
    public static final AttachmentType<Quaternionfc> ATTITUDE = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "flee_attitude"),
            builder -> builder.syncWith(ByteBufCodecs.QUATERNIONF, AttachmentSyncPredicate.all()));

    /** The ghast's stamina, saved with it and synced for the stamina bar. */
    public static final AttachmentType<FleeStamina> STAMINA = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "flee_stamina"),
            builder -> builder.initializer(() -> FleeStamina.FULL)
                    .persistent(FleeStamina.CODEC)
                    .syncWith(FleeStamina.STREAM_CODEC, AttachmentSyncPredicate.all()));

    /** Ticks without word from the pilot's client before the server ends flee mode. */
    public static final int SILENCE_TICKS = 20;

    // How far other players' view of the attitude moves toward each update, to smooth uneven packets.
    private static final double REMOTE_FOLLOW = 0.5;

    // Server thread only.
    private static final Map<HappyGhast, Session> SESSIONS = new WeakHashMap<>();

    // Server thread only.
    private static FleeRules serverRules = FleeRules.DEFAULT;

    private GhastFlee() {}

    /**
     * Registers the attachments, the pilot's request and the rules for a fleeing pilot. Call it before other
     * interaction handlers, so a fleeing pilot can't use them.
     */
    public static void register() {
        FleePayload.register();
        FleeRulesPayload.register();
        // Read the config for each world and on /reload, then tell each player as vanilla sends them its data packs.
        ServerLifecycleEvents.SERVER_STARTING.register(server -> loadRules());
        ServerLifecycleEvents.START_DATA_PACK_RELOAD.register((server, resources) -> loadRules());
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> {
            if (ServerPlayNetworking.canSend(player, FleeRulesPayload.TYPE)) {
                ServerPlayNetworking.send(player, new FleeRulesPayload(serverRules));
            }
        });
        UseItemCallback.EVENT.register((player, level, hand) -> refuseWhileFleeing(player));
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> refuseWhileFleeing(player));
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> refuseWhileFleeing(player));
        AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> refuseWhileFleeing(player));
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> refuseWhileFleeing(player));
        // A tilted ghast swings its riders outside its hitbox, where its collisions can't keep them out of walls.
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(source.is(DamageTypes.IN_WALL) && entity.getVehicle() instanceof HappyGhast ghast
                        && attitude(ghast).active()));
    }

    private static void loadRules() {
        serverRules = ModConfig.load(FabricLoader.getInstance().getConfigDir().resolve(ModConfig.FILE_NAME)).flee();
    }

    /**
     * Returns the rules the server applies. Clients use the copy it sends them.
     *
     * @return the rules from the server's config file
     */
    public static FleeRules serverRules() {
        return serverRules;
    }

    /**
     * Replaces the rules the server applies until the config is next read, without telling clients.
     *
     * @param rules the new rules
     */
    public static void setServerRules(FleeRules rules) {
        serverRules = rules;
    }

    /**
     * Returns this side's attitude for a ghast.
     *
     * @param ghast the ghast
     * @return the attitude, inactive unless the ghast is fleeing or levelling out
     */
    public static FleeAttitude attitude(HappyGhast ghast) {
        return ((FleeingGhast) ghast).superhappyghast$fleeAttitude();
    }

    /**
     * Returns whether a ghast is fleeing, as far as this side knows.
     *
     * @param ghast the ghast
     * @return true in flee mode, false while levelling out afterwards
     */
    public static boolean isFleeing(HappyGhast ghast) {
        return ghast.getAttached(ATTITUDE) != null || attitude(ghast).pilotFlees();
    }

    /**
     * Returns whether a player is piloting a fleeing ghast, which rules out everything but flying it, and
     * shooting if the {@linkplain FleeRules rules} allow it.
     *
     * @param player the player
     * @return true for a fleeing ghast's front rider
     */
    public static boolean isFleeingPilot(Player player) {
        HappyGhast ghast = ShootFireballPayload.frontSeatMount(player);
        return ghast != null && isFleeing(ghast);
    }

    /**
     * Returns a ghast's stamina now.
     *
     * @param ghast the ghast
     * @return the stamina from 0 to 1
     */
    public static double stamina(HappyGhast ghast) {
        return ghast.getAttachedOrElse(STAMINA, FleeStamina.FULL).at(ghast.level().getGameTime());
    }

    /**
     * Returns the ghast a player could flee on, ignoring its stamina.
     *
     * @param player the player
     * @return the harnessed adult ghast they ride in front, or null
     */
    public static @Nullable HappyGhast fleeMount(Player player) {
        HappyGhast ghast = ShootFireballPayload.frontSeatMount(player);
        return ghast != null && !ghast.isBaby() && !ghast.getItemBySlot(EquipmentSlot.BODY).isEmpty() ? ghast : null;
    }

    /**
     * Applies a pilot's flee state on the server: starts, continues or stops fleeing.
     *
     * @param pilot the player
     * @param request their state
     */
    public static void request(Player pilot, FleePayload request) {
        HappyGhast ghast = fleeMount(pilot);
        if (ghast == null) {
            return;
        }
        Session session = SESSIONS.get(ghast);
        if (!request.fleeing()) {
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
            if (!serverRules.canStart(stamina(ghast))) {
                return;
            }
            session = new Session(pilot.getUUID(), attitude);
            SESSIONS.put(ghast, session);
            // The pilot lets go of everything else.
            GhastShields.setRaised(ghast, null);
            pilot.stopUsingItem();
        }
        session.turned += degreesBetween(session.attitude, attitude);
        session.attitude = attitude;
        session.throttle = Integer.signum(request.throttle());
        session.boost = request.boost();
        session.heardAt = ghast.level().getGameTime();
        ghast.setAttached(ATTITUDE, attitude);
    }

    /**
     * Ends flee mode. The ghast then levels out on every side.
     *
     * @param ghast the ghast, on the server
     */
    public static void stop(HappyGhast ghast) {
        SESSIONS.remove(ghast);
        ghast.removeAttached(ATTITUDE);
    }

    /**
     * Drains a fleeing ghast's stamina and ends flee mode when it runs out, the pilot leaves or their client goes
     * quiet. On both sides it then advances the attitude. Called at the end of every tick.
     *
     * @param ghast the ghast
     */
    public static void tick(HappyGhast ghast) {
        boolean server = !ghast.level().isClientSide();
        if (server) {
            Session session = SESSIONS.get(ghast);
            if (session != null) {
                drain(ghast, session);
            }
        }
        Quaternionfc synced = ghast.getAttached(ATTITUDE);
        attitude(ghast).tick(synced == null ? null : new Quaterniond(synced), ghast.yBodyRot,
                server ? 1.0 : REMOTE_FOLLOW);
    }

    private static void drain(HappyGhast ghast, Session session) {
        long now = ghast.level().getGameTime();
        boolean piloted = false;
        for (Entity rider : ghast.getPassengers()) {
            piloted |= rider instanceof Player player && player.getUUID().equals(session.pilot)
                    && fleeMount(player) == ghast;
        }
        FleeStamina before = ghast.getAttachedOrElse(STAMINA, FleeStamina.FULL);
        FleeStamina stamina = serverRules.drain(before,
                FleeStamina.cost(session.throttle, session.boost, session.turned), now);
        session.turned = 0.0;
        if (stamina != before) {
            ghast.setAttached(STAMINA, stamina);
        }
        if (!piloted || serverRules.exhausted(stamina) || now - session.heardAt > SILENCE_TICKS) {
            stop(ghast);
        }
    }

    private static double degreesBetween(Quaternionfc from, Quaternionfc to) {
        // q and -q are the same attitude, so take the shorter way round.
        return Math.toDegrees(2.0 * Math.acos(Math.min(1.0, Math.abs(from.dot(to)))));
    }

    private static InteractionResult refuseWhileFleeing(Player player) {
        return isFleeingPilot(player) ? InteractionResult.FAIL : InteractionResult.PASS;
    }

    private static final class Session {
        final UUID pilot;
        Quaternionfc attitude;
        double turned;
        int throttle;
        boolean boost;
        long heardAt;

        Session(UUID pilot, Quaternionfc attitude) {
            this.pilot = pilot;
            this.attitude = attitude;
        }
    }
}
