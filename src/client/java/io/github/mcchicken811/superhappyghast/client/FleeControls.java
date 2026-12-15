package io.github.mcchicken811.superhappyghast.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.charge.ChargeIndicator;
import io.github.mcchicken811.superhappyghast.flee.FleeAttitude;
import io.github.mcchicken811.superhappyghast.flee.FleeCursor;
import io.github.mcchicken811.superhappyghast.flee.FleeFlight;
import io.github.mcchicken811.superhappyghast.flee.FleeInput;
import io.github.mcchicken811.superhappyghast.flee.FleePayload;
import io.github.mcchicken811.superhappyghast.flee.FleeRules;
import io.github.mcchicken811.superhappyghast.flee.FleeRulesPayload;
import io.github.mcchicken811.superhappyghast.flee.FleeStamina;
import io.github.mcchicken811.superhappyghast.flee.GhastFlee;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

/**
 * Flee mode for this client's player. Holding the flee key flies the ghast like a spaceship: the mouse drags a cursor
 * the ghast turns toward, forward and back set the speed, left and right roll, and a held key boosts.
 *
 * <p>This client flies the ghast itself, as vanilla does for any ridden mount, and tells the server the attitude and
 * controls each tick. The server owns the stamina. The client works out the same drain ahead of it, so the bar doesn't
 * lag.
 */
public final class FleeControls {
    /**
     * Active with the riding keys but separate from them, so the controls screen doesn't flag the boost for sharing
     * Shift with the descend key. Descending does nothing while fleeing, and boosting nothing otherwise.
     */
    public static final KeyMappingContext BOOSTING = new KeyMappingContext() {
        @Override
        public boolean isActive(Minecraft client) {
            return RiderControls.RIDING_HAPPY_GHAST.isActive(client);
        }

        @Override
        public boolean conflicts(KeyMappingContext other) {
            return other == this;
        }
    };

    // Vanilla's flying speed for a Happy Ghast. A ghast with another speed flees faster or slower to match.
    private static final double NORMAL_FLYING_SPEED = 0.05;
    // Vanilla turns the view this many degrees per unit of scaled mouse movement.
    private static final double DEGREES_PER_MOUSE_UNIT = 0.15;
    // Ticks without the server confirming the flight before giving up. A short gap is normal after pressing the key
    // again quickly, while the last flight's end is still on its way.
    private static final int CONFIRM_TICKS = 20;

    private static final KeyMapping FLEE = new KeyMapping("key.superhappyghast.flee", InputConstants.KEY_X,
            KeyMapping.Category.MOVEMENT);
    private static final KeyMapping BOOST = new KeyMapping("key.superhappyghast.flee_boost",
            InputConstants.KEY_LSHIFT, KeyMapping.Category.MOVEMENT);

    private static final FleeCursor CURSOR = new FleeCursor();

    // Client thread only.
    private static @Nullable Flight flight;
    // The ghast this client last piloted, whose attitude follows the local flight rather than the server.
    private static @Nullable HappyGhast piloted;
    // Set when flee mode ends by itself, so the key must be let go before it can start again.
    private static boolean needsRelease;
    // The current server's rules.
    private static FleeRules rules = FleeRules.DEFAULT;

    private FleeControls() {}

    /** Registers the flee and boost keys and starts and stops flee mode with them. */
    static void register() {
        KeyMappingHelper.registerKeyMapping(FLEE, RiderControls.RIDING_HAPPY_GHAST);
        KeyMappingHelper.registerKeyMapping(BOOST, BOOSTING);
        ClientPlayNetworking.registerGlobalReceiver(FleeRulesPayload.TYPE, (payload, context) ->
                rules = payload.rules());
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) ->
                client.execute(() -> rules = FleeRules.DEFAULT));
        // Before the ghast ticks, so a change of mode applies to the whole tick.
        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            if (!client.isPaused()) {
                update(client);
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!client.isPaused()) {
                FleeCamera.endTick(client);
            }
        });
    }

    /**
     * Returns whether this client's player is fleeing.
     *
     * @return true while flee mode is on
     */
    public static boolean isFleeing() {
        return flight != null;
    }

    /**
     * Returns whether flee mode keeps this client's player from shooting.
     *
     * @return true while fleeing, unless the server's rules allow shooting
     */
    static boolean blocksShooting() {
        return flight != null && !rules.allowShooting();
    }

    /**
     * Returns whether this client flies a ghast in flee mode.
     *
     * @param ghast the ghast
     * @return true for the fleeing ghast this client's player pilots
     */
    public static boolean flies(HappyGhast ghast) {
        return flight != null && flight.ghast == ghast;
    }

    /**
     * Returns the cursor to draw.
     *
     * @return the flee cursor, or null when not fleeing
     */
    static @Nullable FleeCursor cursor() {
        return flight != null ? CURSOR : null;
    }

    /**
     * Returns the stamina to show in place of the shot charge: while fleeing, and while the key is held without enough
     * stamina to flee.
     *
     * @param client the game client
     * @return the stamina, or null to show the shot charge
     */
    static @Nullable ChargeIndicator staminaShown(Minecraft client) {
        Flight current = flight;
        if (current != null) {
            return new Stamina((float) current.stamina.at(current.ghast.level().getGameTime()));
        }
        HappyGhast ghast = client.player != null ? GhastFlee.fleeMount(client.player) : null;
        return ghast != null && FLEE.isDown() && supported() ? new Stamina((float) GhastFlee.stamina(ghast)) : null;
    }

    /**
     * Drags the cursor with the mouse instead of turning the player's view.
     *
     * @param x vanilla's scaled movement right
     * @param y vanilla's scaled movement down
     * @return whether the cursor took the movement
     */
    public static boolean dragCursor(double x, double y) {
        if (flight == null) {
            return false;
        }
        CURSOR.drag(x * DEGREES_PER_MOUSE_UNIT, y * DEGREES_PER_MOUSE_UNIT);
        return true;
    }

    /**
     * Drops queued presses of every key a fleeing pilot can't use, so they don't act once fleeing ends.
     *
     * @param options the game options
     */
    public static void dropBlockedPresses(Options options) {
        for (KeyMapping slot : options.keyHotbarSlots) {
            drain(slot);
        }
        drain(options.keyInventory);
        drain(options.keyQuickActions);
        drain(options.keySwapOffhand);
        drain(options.keyDrop);
        drain(options.keyAttack);
        drain(options.keyUse);
        drain(options.keyPickItem);
    }

    /**
     * Turns the ghast for one tick, in place of vanilla's steering, and faces the pilot the same way.
     *
     * @param ghast the fleeing ghast
     */
    public static void steer(HappyGhast ghast) {
        Flight current = flight;
        LocalPlayer player = Minecraft.getInstance().player;
        if (current == null || player == null) {
            return;
        }
        FleeInput input = readInput(Minecraft.getInstance().options);
        double turned = current.flight.turn(input);
        current.input = input;
        current.stamina = rules.drain(current.stamina, FleeStamina.cost(input.throttle(), input.boost(), turned),
                ghast.level().getGameTime());
        var attitude = current.flight.attitude();
        GhastFlee.attitude(ghast).pilot(true, new Quaterniond(attitude));

        float yaw = (float) FleeAttitude.heading(attitude);
        float pitch = (float) FleeAttitude.pitch(attitude);
        ghast.setYRot(ghast.getYRot() + Mth.wrapDegrees(yaw - ghast.getYRot()));
        ghast.setXRot(pitch * 0.5F);
        ghast.yBodyRot = ghast.getYRot();
        ghast.yHeadRot = ghast.getYRot();
        player.setYRot(player.getYRot() + Mth.wrapDegrees(yaw - player.getYRot()));
        player.setXRot(pitch);
        send(current);
    }

    /**
     * Moves the ghast for one tick, in place of vanilla's flying.
     *
     * @param ghast the fleeing ghast
     */
    public static void move(HappyGhast ghast) {
        Flight current = flight;
        if (current != null) {
            double scale = ghast.getAttributeValue(Attributes.FLYING_SPEED) / NORMAL_FLYING_SPEED;
            ghast.setDeltaMovement(current.flight.velocity(ghast.getDeltaMovement(), current.input, scale));
            ghast.move(MoverType.SELF, ghast.getDeltaMovement());
        }
    }

    private static void update(Minecraft client) {
        LocalPlayer player = client.player;
        HappyGhast ghast = player != null && supported() ? GhastFlee.fleeMount(player) : null;
        if (piloted != null && piloted != ghast) {
            GhastFlee.attitude(piloted).pilot(false, null);
        }
        piloted = ghast;
        boolean held = FLEE.isDown();
        needsRelease &= held;

        Flight current = flight;
        if (current != null) {
            boolean confirmed = current.ghast.getAttached(GhastFlee.ATTITUDE) != null;
            current.unconfirmedTicks = confirmed ? 0 : current.unconfirmedTicks + 1;
            boolean refused = current.unconfirmedTicks > CONFIRM_TICKS;
            boolean exhausted = rules.exhausted(current.stamina);
            if (ghast != current.ghast || !held || refused || exhausted) {
                FleeCamera.beginChange(client);
                needsRelease = held;
                flight = null;
                if (player != null && supported()) {
                    ClientPlayNetworking.send(FleePayload.STOP);
                }
            }
        } else if (ghast != null && player != null && held && !needsRelease) {
            if (rules.canStart(GhastFlee.stamina(ghast))) {
                FleeCamera.beginChange(client);
                start(client, player, ghast);
            }
        }
        if (ghast != null) {
            Flight now = flight;
            GhastFlee.attitude(ghast).pilot(true, now != null ? new Quaterniond(now.flight.attitude()) : null);
        }
    }

    private static void start(Minecraft client, LocalPlayer player, HappyGhast ghast) {
        FleeAttitude attitude = GhastFlee.attitude(ghast);
        Flight started = new Flight(ghast, new FleeFlight(attitude.active() ? attitude.rotation()
                : FleeAttitude.upright(ghast.yBodyRot)), new FleeStamina(GhastFlee.stamina(ghast),
                ghast.level().getGameTime()));
        CURSOR.centre();
        flight = started;
        player.stopUsingItem();
        if (client.gameMode != null) {
            client.gameMode.stopDestroyBlock();
        }
        // Tell the server before the ghast's first flee movement.
        send(started);
    }

    private static void send(Flight current) {
        ClientPlayNetworking.send(new FleePayload(true, new Quaternionf(current.flight.attitude()),
                current.input.throttle(), current.input.boost()));
    }

    private static FleeInput readInput(Options options) {
        int throttle = axis(options.keyUp, options.keyDown);
        return new FleeInput(CURSOR.pitchInput(), CURSOR.yawInput(), axis(options.keyRight, options.keyLeft), throttle,
                BOOST.isDown());
    }

    private static int axis(KeyMapping positive, KeyMapping negative) {
        return (positive.isDown() ? 1 : 0) - (negative.isDown() ? 1 : 0);
    }

    private static boolean supported() {
        return ClientPlayNetworking.canSend(FleePayload.TYPE);
    }

    private static void drain(KeyMapping key) {
        while (key.consumeClick()) {
            // Dropped.
        }
    }

    /** One stretch of fleeing, from pressing the key to letting go. */
    private static final class Flight {
        final HappyGhast ghast;
        final FleeFlight flight;
        FleeStamina stamina;
        FleeInput input = FleeInput.CRUISE;
        int unconfirmedTicks;

        Flight(HappyGhast ghast, FleeFlight flight, FleeStamina stamina) {
            this.ghast = ghast;
            this.flight = flight;
            this.stamina = stamina;
        }
    }

    private record Stamina(float charge) implements ChargeIndicator {
        @Override
        public boolean coolingDown() {
            return false;
        }

        // Always worth showing, even empty or beside waypoints.
        @Override
        public boolean active() {
            return true;
        }
    }
}
