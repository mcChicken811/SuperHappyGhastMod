package io.github.mcchicken811.superhappyghast.inertia;

import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.flight.FlightAttitude;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

/**
 * The inertia of a Happy Ghast with blocks on it. The server weighs the blocks whenever one changes, because only it has the
 * data packs, and tells the clients, which move the ghasts they pilot.
 *
 * <p>It only matters while someone pilots the ghast. Without a pilot it floats as in vanilla.
 */
public final class GhastInertia {
    /** The mass of a ghast with blocks. Absent without, and not saved, because the blocks tell. */
    public static final AttachmentType<BodyMass> BODY_MASS = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "body_mass"),
            builder -> builder.syncWith(BodyMass.STREAM_CODEC, AttachmentSyncPredicate.all()));

    /** The most that a load draws out braking and levelling out, so a pilot who leaves isn't kept waiting. */
    public static final double LONGEST_STOP = 2.5;

    // What vanilla keeps of a flying mob's speed each tick.
    private static final double AIR = 0.91;

    private GhastInertia() {}

    /** Registers the attachment and the data that says what blocks weigh. */
    public static void register() {
        BlockMasses.register();
    }

    /**
     * Returns how a ghast handles with what it carries.
     *
     * @param ghast the ghast
     * @return its handling
     */
    public static Handling handling(HappyGhast ghast) {
        BodyMass mass = ghast.getAttached(BODY_MASS);
        return mass == null ? Handling.BARE : new Handling(mass);
    }

    /**
     * Returns how long a ghast takes to level out after fly mode.
     *
     * @param ghast the ghast
     * @return the ticks
     */
    public static int levellingTicks(HappyGhast ghast) {
        return (int) Math.round(FlightAttitude.RECOVERY_TICKS * Math.min(LONGEST_STOP, handling(ghast).tiltSlowdown()));
    }

    /**
     * Weighs a ghast's blocks again if they changed. Called every tick on the server, after its blocks' own.
     *
     * @param ghast the ghast
     */
    public static void tick(HappyGhast ghast) {
        if (ghast.level().isClientSide()) {
            return;
        }
        BodyMass mass = DeckBlocks.of(ghast).mass();
        if (!mass.equals(ghast.getAttachedOrElse(BODY_MASS, BodyMass.BARE))) {
            ghast.setAttached(BODY_MASS, mass.equals(BodyMass.BARE) ? null : mass);
        }
    }

    /**
     * Moves a hovering ghast for a tick by vanilla's code, with its inertia. Vanilla's numbers are an acceleration and the
     * air's drag. A heavier ghast feels less of both, so it ends up as fast but takes longer.
     *
     * <p>A piloted ghast's movement between ticks is that of its centre of mass. The middle of its body also swings round
     * that when it turns or levels out.
     *
     * @param ghast the ghast
     * @param input the movement its pilot asks for
     * @param travel vanilla's movement
     */
    public static void hover(HappyGhast ghast, Vec3 input, Travel travel) {
        if (!ghast.hasAttached(BODY_MASS) || !(ghast.getControllingPassenger() instanceof Player)) {
            travel.by(input);
            return;
        }
        keepSlowMovement(ghast);
        double slowdown = handling(ghast).slowdown();
        boolean air = !ghast.isInWater() && !ghast.isInLava();
        Vec3 swing = air ? swing(ghast) : Vec3.ZERO;
        ghast.addDeltaMovement(swing);
        travel.by(input.scale(1.0 / slowdown));
        if (air) {
            ghast.setDeltaMovement(withoutSwing(ghast.getDeltaMovement().scale(1.0 / AIR), swing)
                    .scale(1.0 - (1.0 - AIR) / slowdown));
        }
    }

    /**
     * Moves a ghast for a tick, and the middle of its body round its centre of mass.
     *
     * @param ghast the ghast
     * @param movement the movement of its centre of mass
     * @param swing how far the body swings
     */
    public static void move(HappyGhast ghast, Vec3 movement, Vec3 swing) {
        ghast.setDeltaMovement(movement.add(swing));
        ghast.move(MoverType.SELF, ghast.getDeltaMovement());
        ghast.setDeltaMovement(withoutSwing(ghast.getDeltaMovement(), swing));
    }

    /**
     * Returns how far the middle of a hovering ghast's body moves in this tick, because the ghast turns about its centre of
     * mass, after its yaw was turned for the tick.
     *
     * @param ghast the ghast, which may be levelling out
     * @return the movement in the world
     */
    public static Vec3 swing(HappyGhast ghast) {
        FlightAttitude attitude = GhastFlight.attitude(ghast);
        Vector3d swing = handling(ghast).swing(
                attitude.active() ? attitude.rotation() : FlightAttitude.upright(ghast.yBodyRotO),
                attitude.upcoming(ghast.yBodyRot, levellingTicks(ghast)));
        return new Vec3(swing.x, swing.y, swing.z);
    }

    // Along an axis where something stopped the body, it stopped the centre of mass too.
    private static Vec3 withoutSwing(Vec3 moved, Vec3 swing) {
        return new Vec3(moved.x == 0.0 ? 0.0 : moved.x - swing.x, moved.y == 0.0 ? 0.0 : moved.y - swing.y,
                moved.z == 0.0 ? 0.0 : moved.z - swing.z);
    }

    /**
     * Gives a piloted ghast back the movement that vanilla just stopped for being too slow. A heavy ghast gains less than
     * that in a tick, so it would never get going. Called before the ghast moves.
     *
     * @param ghast the ghast
     */
    public static void keepSlowMovement(HappyGhast ghast) {
        if (ghast.hasAttached(BODY_MASS) && ghast.getControllingPassenger() instanceof Player) {
            Vec3 before = ((SlowGhast) ghast).superhappyghast$movementBefore();
            Vec3 now = ghast.getDeltaMovement();
            ghast.setDeltaMovement(kept(before.x, now.x), kept(before.y, now.y), kept(before.z, now.z));
        }
    }

    private static double kept(double before, double now) {
        return now == 0.0 && Math.abs(before) < LivingEntity.MIN_MOVEMENT_DISTANCE ? before : now;
    }

    /** Vanilla's movement for a tick. */
    @FunctionalInterface
    public interface Travel {
        /**
         * Moves the ghast.
         *
         * @param input the movement to make
         */
        void by(Vec3 input);
    }
}
