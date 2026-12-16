package io.github.mcchicken811.superhappyghast.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.LeaveGhastPayload;
import io.github.mcchicken811.superhappyghast.charge.ChargeIndicator;
import io.github.mcchicken811.superhappyghast.flight.AimCircle;
import io.github.mcchicken811.superhappyghast.flight.FlightAttitude;
import io.github.mcchicken811.superhappyghast.flight.FlightCursor;
import io.github.mcchicken811.superhappyghast.flight.FlightModel;
import io.github.mcchicken811.superhappyghast.flight.FlightInput;
import io.github.mcchicken811.superhappyghast.flight.FlyPayload;
import io.github.mcchicken811.superhappyghast.flight.FlightStamina;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import io.github.mcchicken811.superhappyghast.inertia.GhastInertia;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

/**
 * Fly mode for this client's player. The mode key switches the piloted ghast between hovering, with vanilla's controls,
 * and fly mode, which flies it like a spaceship: the mouse drags a cursor the ghast turns toward, forward and back set
 * the speed, left and right roll, jump and a descend key move along the ghast's own up and down, and a held key boosts
 * while the stamina lasts.
 *
 * <p>This client flies the ghast itself, as vanilla does for any ridden mount, and tells the server the attitude each
 * tick. The server owns the stamina. The client works out the same drain ahead of it, so the bar doesn't lag.
 */
public final class FlightControls {
    /**
     * The keys that only work in fly mode. They are active with the riding keys but separate from them, so the controls
     * screen doesn't flag the boost for sharing Shift with the hover mode descend key, which does nothing in fly mode.
     */
    public static final KeyMappingContext FLYING = new KeyMappingContext() {
        @Override
        public boolean isActive(Minecraft client) {
            return RiderControls.RIDING_HAPPY_GHAST.isActive(client);
        }

        @Override
        public boolean conflicts(KeyMappingContext other) {
            return other == this;
        }
    };

    // Vanilla's flying speed for a Happy Ghast. A ghast with another speed flies faster or slower to match.
    private static final double NORMAL_FLYING_SPEED = 0.05;
    // Vanilla turns the view this many degrees per unit of scaled mouse movement.
    private static final double DEGREES_PER_MOUSE_UNIT = 0.15;
    // Longest frame, in seconds, for the cursor to catch up on, so it doesn't jump after a stall.
    private static final double MAX_FRAME = 0.1;
    // Ticks without the server confirming fly mode before going back to hovering. Short gaps are normal after
    // switching twice quickly, or when the connection stalls.
    private static final int CONFIRM_TICKS = 60;
    // Ticks after a boost before trusting the server's stamina over this client's, so late updates have arrived.
    private static final int SETTLE_TICKS = 20;

    // Share of its speed a ghast without blocks keeps each tick while its pilot waits to leave. From full boost it stops in about the
    // time it takes to level out.
    private static final double BRAKING = 0.82;
    // Blocks per tick slow enough to step off.
    private static final double STOPPED_SPEED = 0.02;
    // Ticks to wait for the ghast to stop before leaving anyway, and then for the server to dismount the pilot.
    private static final int LEAVE_TICKS = 60;

    private static final KeyMapping TOGGLE = new KeyMapping("key.superhappyghast.toggle_fly_mode",
            InputConstants.KEY_X, ModKeys.CATEGORY);
    private static final KeyMapping BOOST = new KeyMapping("key.superhappyghast.fly_boost",
            InputConstants.KEY_LSHIFT, ModKeys.CATEGORY);
    private static final KeyMapping DESCEND = new KeyMapping("key.superhappyghast.fly_descend",
            InputConstants.KEY_LCONTROL, ModKeys.CATEGORY);

    private static final FlightCursor CURSOR = new FlightCursor();
    // Keeps its size between flights.
    private static final AimCircle CIRCLE = new AimCircle();

    // Client thread only.
    private static long lastFrame = System.nanoTime();
    private static @Nullable Flight flight;
    // The ghast this client last piloted, whose attitude follows the local flight rather than the server.
    private static @Nullable HappyGhast piloted;

    // The ghast the pilot is waiting to leave, which is levelling out and stopping first.
    private static @Nullable HappyGhast leaving;
    private static int leavingTicks;
    private static boolean leaveSent;

    private FlightControls() {}

    /** Registers the mode, boost and descend keys and switches modes. */
    static void register() {
        KeyMappingHelper.registerKeyMapping(TOGGLE, RiderControls.RIDING_HAPPY_GHAST);
        KeyMappingHelper.registerKeyMapping(BOOST, FLYING);
        KeyMappingHelper.registerKeyMapping(DESCEND, FLYING);
        // Before the ghast ticks, so a change of mode applies to the whole tick.
        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            if (!client.isPaused()) {
                // The ghast has moved on since the last frame.
                lookThroughCross(1.0F);
                update(client);
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!client.isPaused()) {
                FlightCamera.endTick(client);
                FlightAim.update(client);
            }
        });
    }

    /**
     * Returns whether this client's player flies a ghast in fly mode.
     *
     * @return true while fly mode is on
     */
    public static boolean inFlyMode() {
        return flight != null;
    }

    /**
     * Handles the leave key for a pilot in fly mode, or whose ghast is still levelling out after it. The ghast goes back
     * to hovering and stops, and the pilot gets off once it is upright and still, so they end up standing on it.
     *
     * @param client the game client
     * @return true if the pilot now waits to leave, false to leave at once
     */
    static boolean leaveWhenStill(Minecraft client) {
        HappyGhast ghast = client.player != null && supported() ? GhastFlight.pilotedMount(client.player) : null;
        if (ghast == null || (flight == null && !GhastFlight.attitude(ghast).active())) {
            return false;
        }
        if (leaving == null) {
            leaving = ghast;
            leavingTicks = 0;
            leaveSent = false;
        }
        return true;
    }

    /**
     * Returns whether a ghast is stopping so its pilot can get off.
     *
     * @param ghast the ghast
     * @return true while this client's player waits to leave it
     */
    public static boolean isLeaving(HappyGhast ghast) {
        return leaving == ghast;
    }

    /**
     * Slows a ghast for one tick, in place of vanilla's flying, while its pilot waits to leave.
     *
     * @param ghast the ghast
     */
    public static void brake(HappyGhast ghast) {
        double slowdown = Math.min(GhastInertia.LONGEST_STOP, GhastInertia.handling(ghast).slowdown());
        GhastInertia.move(ghast, ghast.getDeltaMovement().scale(1.0 - (1.0 - BRAKING) / slowdown),
                GhastInertia.swing(ghast));
    }

    /**
     * Returns whether this client flies a ghast in fly mode.
     *
     * @param ghast the ghast
     * @return true for the ghast in fly mode this client's player pilots
     */
    public static boolean flies(HappyGhast ghast) {
        return flight != null && flight.ghast == ghast;
    }

    /**
     * Returns the cursor to draw.
     *
     * @return the flight cursor, or null while hovering
     */
    public static @Nullable FlightCursor cursor() {
        return flight != null ? CURSOR : null;
    }

    /**
     * Returns the aiming circle around the cursor.
     *
     * @return the circle
     */
    public static AimCircle circle() {
        return CIRCLE;
    }

    /**
     * Resizes the aiming circle with the mouse wheel instead of switching items, unless the wheel zooms the camera.
     *
     * @param x vanilla's scaled sideways scroll. macOS turns the wheel sideways while Shift, the boost, is held.
     * @param y vanilla's scaled scroll, positive away from the player
     * @return whether the circle took the scroll
     */
    public static boolean scrollCircle(double x, double y) {
        if (flight == null) {
            return false;
        }
        CIRCLE.scroll(y != 0.0 ? y : -x);
        return true;
    }

    /**
     * Returns the stamina to show in place of the shot charge.
     *
     * @return the stamina, or null while hovering
     */
    static @Nullable ChargeIndicator staminaShown() {
        Flight current = flight;
        return current == null ? null
                : new Stamina((float) current.stamina.at(current.ghast.level().getGameTime()));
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

    /** Moves the cursor toward where the mouse has dragged it. Called every frame, after the mouse is read. */
    public static void followMouse() {
        long now = System.nanoTime();
        double seconds = (now - lastFrame) / 1.0E9;
        lastFrame = now;
        if (flight != null) {
            CURSOR.follow(Math.min(seconds, MAX_FRAME));
        }
    }

    /**
     * Turns the pilot's look to the cross in fly mode, for using items, reaching and attacking. The view itself stays on
     * the ghast. Called once the camera is in place for a frame, because that decides what the cross covers.
     *
     * @param partialTick the fraction of a tick to look from
     */
    public static void lookThroughCross(float partialTick) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        Vec3 direction = FlightAim.pilotLook(client, partialTick);
        if (player != null && direction != null) {
            double across = Math.hypot(direction.x, direction.z);
            look(player, Math.toDegrees(Math.atan2(-direction.x, direction.z)),
                    Math.toDegrees(Math.atan2(-direction.y, across)));
        }
    }

    // Sets the last tick's look too, so nothing between ticks lags behind.
    private static void look(LocalPlayer player, double yaw, double pitch) {
        player.setYRot(player.getYRot() + Mth.wrapDegrees((float) yaw - player.getYRot()));
        player.setXRot((float) pitch);
        player.yRotO = player.getYRot();
        player.xRotO = player.getXRot();
    }

    /**
     * Turns the ghast for one tick, in place of vanilla's steering.
     *
     * @param ghast the ghast in fly mode
     */
    public static void steer(HappyGhast ghast) {
        Flight current = flight;
        if (current == null) {
            return;
        }
        FlightInput input = readInput(Minecraft.getInstance(), current);
        ghast.addDeltaMovement(current.model.carry(GhastInertia.handling(ghast)));
        current.model.turn(input);
        current.input = input;
        var attitude = current.model.attitude();
        GhastFlight.attitude(ghast).pilot(true, new Quaterniond(attitude));

        float yaw = (float) FlightAttitude.heading(attitude);
        float pitch = (float) FlightAttitude.pitch(attitude);
        ghast.setYRot(ghast.getYRot() + Mth.wrapDegrees(yaw - ghast.getYRot()));
        ghast.setXRot(pitch * 0.5F);
        ghast.yBodyRot = ghast.getYRot();
        ghast.yHeadRot = ghast.getYRot();
        send(current);
    }

    /**
     * Moves the ghast for one tick, in place of vanilla's flying.
     *
     * @param ghast the ghast in fly mode
     */
    public static void move(HappyGhast ghast) {
        Flight current = flight;
        if (current != null) {
            GhastInertia.keepSlowMovement(ghast);
            double flyingSpeed = ghast.getAttributeValue(Attributes.FLYING_SPEED);
            GhastInertia.move(ghast, current.model.velocity(ghast.getDeltaMovement(), current.input,
                    flyingSpeed / NORMAL_FLYING_SPEED, FlightModel.riseSpeed(flyingSpeed),
                    GhastRocketsClient.flyPush(ghast)),
                    current.model.swing());
        }
    }

    private static void update(Minecraft client) {
        LocalPlayer player = client.player;
        HappyGhast ghast = player != null && supported() ? GhastFlight.pilotedMount(player) : null;
        if (piloted != null && piloted != ghast) {
            GhastFlight.attitude(piloted).pilot(false, null);
        }
        piloted = ghast;
        boolean pressed = false;
        while (TOGGLE.consumeClick()) {
            pressed = true;
        }

        Flight current = flight;
        if (current != null) {
            boolean confirmed = current.ghast.getAttached(GhastFlight.ATTITUDE) != null;
            current.unconfirmedTicks = confirmed ? 0 : current.unconfirmedTicks + 1;
            if (pressed || leaving != null || ghast != current.ghast || current.unconfirmedTicks > CONFIRM_TICKS) {
                FlightCamera.beginChange(client);
                flight = null;
                if (player != null) {
                    // Hovering turns the ghast to the pilot's look, so look the way it already faces.
                    look(player, FlightAttitude.heading(current.model.attitude()),
                            FlightAttitude.pitch(current.model.attitude()));
                }
                if (player != null && supported()) {
                    ClientPlayNetworking.send(FlyPayload.HOVER);
                }
            }
        } else if (pressed && ghast != null && player != null) {
            // Going back to fly mode also calls off leaving.
            leaving = null;
            FlightCamera.beginChange(client);
            start(ghast);
        }
        updateLeaving(ghast);
        if (ghast != null) {
            Flight now = flight;
            GhastFlight.attitude(ghast).pilot(true, now != null ? new Quaterniond(now.model.attitude()) : null);
        }
    }

    private static void updateLeaving(@Nullable HappyGhast ghast) {
        HappyGhast left = leaving;
        if (left == null) {
            return;
        }
        leavingTicks++;
        if (ghast != left || (leaveSent && leavingTicks > LEAVE_TICKS)) {
            leaving = null;
        } else if (!leaveSent) {
            boolean still = flight == null && !GhastFlight.attitude(left).active()
                    && left.getDeltaMovement().length() < STOPPED_SPEED;
            if (still || leavingTicks > LEAVE_TICKS) {
                ClientPlayNetworking.send(LeaveGhastPayload.INSTANCE);
                // Keep the ghast still until the server has taken the pilot off.
                leaveSent = true;
                leavingTicks = 0;
            }
        }
    }

    private static void start(HappyGhast ghast) {
        FlightAttitude attitude = GhastFlight.attitude(ghast);
        Flight started = new Flight(ghast, new FlightModel(attitude.active() ? attitude.rotation()
                : FlightAttitude.upright(ghast.yBodyRot)));
        CURSOR.centre();
        // Each time, so a change to the file applies without a restart.
        ClientConfig.load();
        flight = started;
        // Tell the server before the ghast's first fly mode movement.
        send(started);
    }

    private static void send(Flight current) {
        ClientPlayNetworking.send(new FlyPayload(true, new Quaternionf(current.model.attitude()),
                current.input.boost()));
    }

    private static FlightInput readInput(Minecraft client, Flight current) {
        boolean boost = current.boosts(BOOST.isDown());
        if (client.gui.screen() != null) {
            // The mouse is busy with the screen, so fly straight on. The cursor keeps its place.
            return FlightInput.CRUISE;
        }
        Options options = client.options;
        return new FlightInput(CURSOR.pitchInput(), CURSOR.yawInput(), axis(options.keyRight, options.keyLeft),
                axis(options.keyUp, options.keyDown), axis(options.keyJump, DESCEND), boost);
    }

    private static int axis(KeyMapping positive, KeyMapping negative) {
        return (positive.isDown() ? 1 : 0) - (negative.isDown() ? 1 : 0);
    }

    private static boolean supported() {
        return ClientPlayNetworking.canSend(FlyPayload.TYPE);
    }

    /** One stretch of fly mode, from switching to it until hovering again. */
    private static final class Flight {
        final HappyGhast ghast;
        final FlightModel model;
        FlightStamina stamina;
        FlightInput input = FlightInput.CRUISE;
        int unconfirmedTicks;
        private long boostedAt;
        // Set when the stamina runs out, until the key is let go and some stamina is back.
        private boolean exhausted;

        Flight(HappyGhast ghast, FlightModel model) {
            this.ghast = ghast;
            this.model = model;
            long now = ghast.level().getGameTime();
            stamina = new FlightStamina(GhastFlight.stamina(ghast), now);
            boostedAt = now - SETTLE_TICKS;
            exhausted = stamina.level() < FlightStamina.MIN_TO_RECOVER;
        }

        /** Uses a tick's stamina if the ghast can boost, and returns whether it does. */
        boolean boosts(boolean held) {
            long now = ghast.level().getGameTime();
            if (exhausted && !held && stamina.at(now) >= FlightStamina.MIN_TO_RECOVER) {
                exhausted = false;
            }
            if (held && !exhausted) {
                stamina = stamina.boosted(now);
                boostedAt = now;
                exhausted = stamina.level() <= 0.0;
                return true;
            }
            if (now - boostedAt > SETTLE_TICKS) {
                stamina = ghast.getAttachedOrElse(GhastFlight.STAMINA, FlightStamina.FULL);
            }
            return false;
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
