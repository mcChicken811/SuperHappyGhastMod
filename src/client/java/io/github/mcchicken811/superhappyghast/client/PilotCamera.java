package io.github.mcchicken811.superhappyghast.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.GhastFrame;
import io.github.mcchicken811.superhappyghast.ShootFireballPayload;
import io.github.mcchicken811.superhappyghast.deck.DeckBlock;
import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.deck.DeckGrid;
import io.github.mcchicken811.superhappyghast.flight.CameraZoom;
import io.github.mcchicken811.superhappyghast.flight.ChaseMotion;
import io.github.mcchicken811.superhappyghast.flight.FlightAttitude;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import io.github.mcchicken811.superhappyghast.flight.PilotFraming;
import io.github.mcchicken811.superhappyghast.flight.PilotView;
import io.github.mcchicken811.superhappyghast.flight.PilotViewSwitch;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The pilot's third-person view. Taking the front seat switches to it and leaving the seat restores the player's own
 * view. The camera stands where the whole ghast and everything built on it are on screen, as {@link PilotFraming} works
 * out: clear of the crosshair while hovering, and with their middle in the middle of the screen in fly mode. The mouse wheel brings it nearer or further. {@link ChaseMotion} lets it trail the
 * ghast's movement, and its turns in fly mode. {@link ClientConfig} has options for each part.
 */
public final class PilotCamera {
    // Height in GUI pixels of the hotbar with the experience bar, hearts and food above it.
    private static final double HUD_HEIGHT = 40.0;
    // Ticks in which the camera covers about two thirds of the way to its place.
    private static final double EASE = 4.0;
    // Keeps the view clear of walls beside and above the eyes, with room for the edges of the screen.
    private static final double WALL_GAP = 0.5;
    // The pilot's head above their eyes, and half the width of their shoulders.
    private static final double HEAD = 0.3;
    private static final double SHOULDERS = 0.4;

    // Degrees between the pilot's look and the ghast's face.
    private static final double ROUND_FROM = 30.0;
    private static final double ROUND_FULLY = 50.0;
    // Blocks above the pilot's eyes where the crosshair passes while they look round. The camera is then as near as for a
    // bare ghast, however large the build, so that squares are easy to aim at.
    private static final double OVER_HEAD = 0.8;

    // Where the parts to show are in their list: the ghast, its pilot, and then the blocks on it.
    private static final int GHAST = 0;
    private static final int BLOCKS = 2;

    private static final KeyMapping SCROLL_AS_USUAL = new KeyMapping("key.superhappyghast.scroll_as_usual",
            InputConstants.KEY_LALT, ModKeys.CATEGORY);

    // Client thread only.
    private static final PilotViewSwitch<CameraType> SWITCH = new PilotViewSwitch<>(CameraType.THIRD_PERSON_BACK);
    private static boolean piloting;
    private static boolean justBoarded;
    private static PilotFraming.Side side = PilotFraming.Side.BELOW;
    // Where the camera is, on its way to where it should be. Null before the first frame in this view.
    private static @Nullable PilotView view;
    // In ticks of the ghast's age.
    private static double lastFrame;
    // How far the camera is on its way to the place for looking round, from 0 to 1.
    private static double round;
    // How far the camera is on its way to fly mode's place behind the middle of the ghast and its build, from 0 to 1.
    private static double centred;
    // That middle, from the pilot's eyes in the view's axes, as far as the camera is on its way there. The camera swings
    // round it when it trails.
    private static final Vector3d PIVOT = new Vector3d();
    // Keeps its setting between rides.
    private static final CameraZoom ZOOM = new CameraZoom();
    // The distance in blocks without zooming.
    private static double usualBack = PilotFraming.FARTHEST;
    // The nearest that zooming can bring the camera, in blocks.
    private static double closestBack;
    private static final ChaseMotion MOTION = new ChaseMotion();

    private PilotCamera() {}

    static void register() {
        KeyMappingHelper.registerKeyMapping(SCROLL_AS_USUAL, RiderControls.RIDING_HAPPY_GHAST);
        // Also runs without a level, so leaving a world restores the view too.
        ClientTickEvents.END_CLIENT_TICK.register(PilotCamera::update);
    }

    private static void update(Minecraft client) {
        // The seat syncs a moment after boarding, so this follows the seat rather than the boarding.
        boolean now = client.player != null && ShootFireballPayload.frontSeatMount(client.player) != null;
        if (now && !piloting) {
            // Each time, so a change to the file applies without a restart.
            ClientConfig.load();
            justBoarded = true;
        }
        piloting = now;
        CameraType type = SWITCH.update(now, ClientConfig.pilotThirdPerson(), client.options.getCameraType());
        if (type != null) {
            client.options.setCameraType(type);
        }
        if (!active(client)) {
            view = null;
            side = PilotFraming.Side.BELOW;
        }
        if (!client.isPaused()) {
            trail(client.player != null ? ShootFireballPayload.frontSeatMount(client.player) : null);
        }
    }

    // In every view, so the camera is already where it should be when the pilot switches to this one.
    private static void trail(@Nullable HappyGhast ghast) {
        if (ghast == null) {
            MOTION.reset();
            return;
        }
        Vector3d turned = new Vector3d();
        FlightAttitude attitude = GhastFlight.attitude(ghast);
        // While hovering, the view follows the mouse at once.
        if (FlightControls.flies(ghast) && attitude.flying()) {
            // From the ghast's axes to those of a view along its face.
            turned = ChaseMotion.turnBetween(attitude.rotation(0.0), attitude.rotation(1.0)).mul(-1.0, 1.0, -1.0);
        }
        Vec3 moved = ghast.getPosition(1.0F).subtract(ghast.getPosition(0.0F));
        MOTION.tick(turned, new Vector3d(moved.x, moved.y, moved.z));
    }

    /**
     * Returns how far the pilot's view has fallen behind the ghast's turns.
     *
     * @param partialTick the frame's partial tick
     * @return the turn from the view fixed to the ghast, in that view's axes, or none in any other view
     */
    static Quaterniond turnBehind(float partialTick) {
        return trails() ? MOTION.turn(partialTick) : new Quaterniond();
    }

    private static boolean trails() {
        return ClientConfig.cameraMotion() && active(Minecraft.getInstance());
    }

    /**
     * Zooms with the mouse wheel, instead of what scrolling does otherwise.
     *
     * @param x vanilla's scaled sideways scroll. macOS turns the wheel sideways while Shift is held.
     * @param y vanilla's scaled scroll, positive away from the player
     * @return whether the camera took the scroll. It doesn't in another view, or with the key held that scrolls as usual.
     */
    public static boolean scroll(double x, double y) {
        if (!active(Minecraft.getInstance()) || SCROLL_AS_USUAL.isDown()) {
            return false;
        }
        ZOOM.scroll(y != 0.0 ? y : -x, usualBack, closestBack);
        return true;
    }

    /**
     * Returns whether the camera stands at the pilot's own place now, away from vanilla's.
     *
     * @param client the game client
     * @return true for a pilot in third person from behind, with the option on
     */
    public static boolean active(Minecraft client) {
        return ClientConfig.pilotCamera() && client.options.getCameraType() == CameraType.THIRD_PERSON_BACK
                && client.player != null && client.getCameraEntity() == client.player
                && ShootFireballPayload.frontSeatMount(client.player) != null;
    }

    /**
     * Returns how far the camera can move before it would enter a block.
     *
     * @param entity the entity the camera follows
     * @param eyes the camera's position at the entity's eyes
     * @param wanted where it should go from there
     * @return as much of {@code wanted} as there is room for
     */
    public static Vec3 room(Entity entity, Vec3 eyes, Vec3 wanted) {
        double length = wanted.length();
        if (length < 1.0E-6) {
            return wanted;
        }
        HitResult hit = entity.level().clip(new ClipContext(eyes, eyes.add(wanted.scale((length + WALL_GAP) / length)),
                ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, entity));
        return hit.getType() == HitResult.Type.MISS ? wanted
                : wanted.scale(Math.max(0.0, hit.getLocation().distanceTo(eyes) - WALL_GAP) / length);
    }

    /**
     * Returns where to put the camera, and moves it on its way there.
     *
     * @param entity the entity the camera follows
     * @param eyes the camera's position at the entity's eyes
     * @param rotation the camera's rotation, as {@link FlightCamera} turned it
     * @param vanillaBack how far behind the eyes vanilla puts the camera
     * @param partialTick the frame's partial tick
     * @return the place, or null to leave vanilla's camera alone
     */
    public static @Nullable PilotView follow(@Nullable Entity entity, Vec3 eyes, Quaterniondc rotation,
            float vanillaBack, float partialTick) {
        Minecraft client = Minecraft.getInstance();
        HappyGhast ghast = entity instanceof LocalPlayer player && active(client)
                ? ShootFireballPayload.frontSeatMount(player) : null;
        if (ghast == null) {
            return null;
        }
        double now = ghast.tickCount + partialTick;
        double share = view == null ? 1.0 : 1.0 - Math.exp(-Math.max(0.0, now - lastFrame) / EASE);
        lastFrame = now;
        // The usual place doesn't depend on how far the view trails.
        Quaterniond followed = new Quaterniond(rotation).mul(turnBehind(partialTick).conjugate());
        PilotView goal = goal(client, ghast, eyes, followed, vanillaBack, partialTick, share);
        // Boarding starts from vanilla's place. Coming back with F5 doesn't.
        PilotView next = view != null ? view.toward(goal, share)
                : justBoarded ? new PilotView(0.0, 0.0, vanillaBack) : goal;
        justBoarded = false;
        view = next;
        return trails() ? MOTION.place(next, PIVOT, followed, partialTick) : next;
    }

    private static PilotView goal(Minecraft client, HappyGhast ghast, Vec3 eyes, Quaterniondc rotation,
            float vanillaBack, float partialTick, double share) {
        Vec3 position = ghast.getPosition(partialTick);
        Quaterniond body = GhastFrame.rotation(ghast, partialTick);
        Vec3 localEyes = GhastFrame.toLocal(ghast, eyes, position, body);
        // The ghast and its pilot, then what is built on it.
        List<AABB> parts = body(ghast, localEyes);
        for (DeckBlock block : DeckBlocks.of(ghast).all()) {
            parts.add(new AABB(block.cell()).move(0.0, DeckGrid.TOP, 0.0));
        }
        // The choice of side and the least distance come from the view straight ahead, so they change only with the
        // build and not while the pilot looks around.
        PilotFraming ahead = framing(client);
        // The view's own rotation, with the steepness and the turn it has from the ghast.
        PilotFraming now = framing(client);
        Quaterniond toView = new Quaterniond(rotation).conjugate().mul(body);
        Vector3d corner = new Vector3d();
        double usual = vanillaBack;
        for (int index = 0; index < parts.size(); index++) {
            AABB part = parts.get(index);
            for (int i = 0; i < 8; i++) {
                corner.set((i & 1) == 0 ? part.minX : part.maxX, (i & 2) == 0 ? part.minY : part.maxY,
                        (i & 4) == 0 ? part.minZ : part.maxZ).sub(localEyes.x, localEyes.y, localEyes.z);
                // The ghast's left is the left of a view along its face.
                ahead.add(-corner.x, corner.y, -corner.z);
                toView.transform(corner);
                now.add(corner.x, corner.y, corner.z);
            }
            if (index == BLOCKS - 1) {
                usual = Math.max(vanillaBack, ahead.distance(PilotFraming.Side.BELOW));
            }
        }
        boolean flying = FlightControls.inFlyMode();
        side = ahead.choose(side, usual);
        PilotView fitting = now.view(side, Math.max(usual, ahead.distance(side)));
        PilotView clear = now.zoomed(side, fitting, ZOOM.factor());
        // Eased by itself too, so the camera gathers speed when the pilot presses or lets go of a movement key.
        round += (lookingRound(client, toView) - round) * share;
        PilotView hovering = clear.toward(new PilotView(0.0, OVER_HEAD, usual * ZOOM.factor()), round);

        Vector3d middle = middle(parts).sub(localEyes.x, localEyes.y, localEyes.z);
        double around = Math.max(usual, ahead.distanceAround(-middle.x, middle.y));
        toView.transform(middle);
        PilotView behind = now.centred(middle.x, middle.y, Math.max(around, now.distanceAround(middle.x, middle.y)));
        usualBack = flying ? behind.back() : fitting.back();
        closestBack = flying ? now.closest() : 0.0;
        // Eased by itself for the same reason, when the mode changes.
        centred += ((flying ? 1.0 : 0.0) - centred) * share;
        middle.mul(centred, PIVOT);
        return hovering.toward(now.centred(middle.x, middle.y, behind.back() * ZOOM.factor()), centred);
    }

    // The middle of the box around the ghast and its build. The pilot doesn't count.
    private static Vector3d middle(List<AABB> parts) {
        AABB all = parts.get(GHAST);
        for (AABB block : parts.subList(BLOCKS, parts.size())) {
            all = all.minmax(block);
        }
        Vec3 centre = all.getCenter();
        return new Vector3d(centre.x, centre.y, centre.z);
    }

    // Whether a hovering pilot looks round at their own ghast, from 0 to 1. The crosshair then has to pass over it, not
    // clear of it, so they can click what is on it. The ghast holds its heading until they move it.
    private static double lookingRound(Minecraft client, Quaterniondc toView) {
        if (client.player == null || FlightControls.inFlyMode() || HoverSteering.isMoving(client.player)) {
            return 0.0;
        }
        Vector3d face = toView.transform(new Vector3d(0.0, 0.0, 1.0));
        Vector3d up = toView.transform(new Vector3d(0.0, 1.0, 0.0));
        // How far the face is to the side of the view, around the ghast's own up direction.
        Vector3d ahead = new Vector3d(0.0, 0.0, -1.0);
        ahead.sub(up.mul(up.dot(ahead), new Vector3d()));
        if (ahead.length() < 1.0E-3) {
            return 0.0;
        }
        double degrees = Math.toDegrees(face.angle(ahead));
        return FlightAttitude.ease((degrees - ROUND_FROM) / (ROUND_FULLY - ROUND_FROM));
    }

    // In the ghast's frame.
    private static List<AABB> body(HappyGhast ghast, Vec3 eyes) {
        double half = ghast.getBbWidth() / 2.0;
        List<AABB> parts = new ArrayList<>();
        parts.add(new AABB(-half, 0.0, -half, half, ghast.getBbHeight(), half));
        parts.add(new AABB(eyes.x - SHOULDERS, eyes.y - HEAD, eyes.z - SHOULDERS,
                eyes.x + SHOULDERS, eyes.y + HEAD, eyes.z + SHOULDERS));
        return parts;
    }

    private static PilotFraming framing(Minecraft client) {
        var window = client.getWindow();
        // The player's setting. The camera's own value changes with speed and would move the camera.
        return new PilotFraming(client.options.fov().get(), (double) window.getWidth() / window.getHeight(),
                client.gui.hud.isHidden() ? 0.0 : HUD_HEIGHT / window.getGuiScaledHeight());
    }
}
