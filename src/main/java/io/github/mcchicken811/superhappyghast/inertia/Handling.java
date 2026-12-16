package io.github.mcchicken811.superhappyghast.inertia;

import org.joml.Matrix3d;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * How a ghast of some mass answers its controls. It has the two halves of the dynamics.
 *
 * <p><b>The ghast's effort.</b> The controls ask for a velocity and a turn rate. The ghast pushes in proportion to what is
 * missing, which also stops it when the controls ask for nothing. It is no stronger with a load than without, so it reaches
 * the same speeds but takes longer to get there, in proportion to its mass or moment of inertia.
 *
 * <p><b>The body.</b> Force and torque accelerate it by its mass and inertia tensor, as any rigid body. The force moves its
 * centre of mass, and it turns about that. So when a lopsided ghast turns, the middle of its body swings round.
 *
 * <p>A ghast without blocks answers exactly as if it had no inertia of its own: the responses that callers give are for
 * such a ghast. The class has no game dependencies. Times are in ticks and angles in radians.
 */
public final class Handling {
    /** A ghast without blocks. */
    public static final Handling BARE = new Handling(BodyMass.BARE);

    private final BodyMass body;
    private final Matrix3d tensor;
    private final Matrix3d inverse;
    private final double slowdown;
    private final double yawSlowdown;
    private final double tiltSlowdown;

    /**
     * Works out how a ghast handles.
     *
     * @param body its mass and inertia
     */
    public Handling(BodyMass body) {
        this.body = body;
        tensor = body.tensor();
        inverse = tensor.invert(new Matrix3d());
        slowdown = body.mass() / BodyMass.GHAST_MASS;
        yawSlowdown = tensor.m11 / BodyMass.GHAST_MOMENT;
        tiltSlowdown = Math.max(tensor.m00, Math.max(tensor.m11, tensor.m22)) / BodyMass.GHAST_MOMENT;
    }

    /**
     * Returns the mass this is for.
     *
     * @return the mass and inertia
     */
    public BodyMass body() {
        return body;
    }

    /**
     * Returns how many times longer the ghast takes to change its speed than without blocks.
     *
     * @return at least 1
     */
    public double slowdown() {
        return slowdown;
    }

    /**
     * Returns the same for turning on the spot while level.
     *
     * @return at least 1
     */
    public double yawSlowdown() {
        return yawSlowdown;
    }

    /**
     * Returns the same for pitching, yawing or rolling, whichever is slowest.
     *
     * @return at least 1
     */
    public double tiltSlowdown() {
        return tiltSlowdown;
    }

    /**
     * Returns how far the middle of the body moves when the ghast turns about its centre of mass.
     *
     * @param from the ghast's rotation before, from its frame to the world
     * @param to its rotation after
     * @return the movement in the world, none if the centre of mass is in the middle of the body
     */
    public Vector3d swing(Quaterniondc from, Quaterniondc to) {
        return from.transform(body.centre()).sub(to.transform(body.centre()));
    }

    /**
     * Returns how hard the ghast pushes to reach a velocity, whatever it carries.
     *
     * @param wanted the velocity the controls ask for
     * @param current the velocity it has
     * @param response the share of what is missing that a ghast without blocks makes up in a tick
     * @return the force, in kilograms times blocks per tick squared
     */
    public Vector3d force(Vector3dc wanted, Vector3dc current, double response) {
        return wanted.sub(current, new Vector3d()).mul(response * BodyMass.GHAST_MASS);
    }

    /**
     * Returns what a force does to the ghast.
     *
     * @param force the force
     * @return the change of its velocity in a tick
     */
    public Vector3d acceleration(Vector3dc force) {
        return force.div(body.mass(), new Vector3d());
    }

    /**
     * Returns how hard the ghast turns itself to reach a turn rate, whatever it carries. It also holds against the twisting that a spinning
     * lopsided body does by itself, so that the controls keep their meaning.
     *
     * @param wanted the turn rate that the controls ask for, about the ghast's own axes
     * @param current the turn rate it has
     * @param response the share of what is missing that a ghast without blocks makes up in a tick
     * @return the torque, in kilograms times blocks squared per tick squared
     */
    public Vector3d torque(Vector3dc wanted, Vector3dc current, double response) {
        return wanted.sub(current, new Vector3d()).mul(response * BodyMass.GHAST_MOMENT).add(twist(current));
    }

    /**
     * Returns what a torque does to the ghast, by Euler's equation for a rigid body.
     *
     * @param torque the torque about the ghast's own axes
     * @param current the turn rate it has
     * @return the change of its turn rate in a tick
     */
    public Vector3d turnAcceleration(Vector3dc torque, Vector3dc current) {
        return inverse.transform(torque.sub(twist(current), new Vector3d()));
    }

    private Vector3d twist(Vector3dc rate) {
        return rate.cross(tensor.transform(rate, new Vector3d()), new Vector3d());
    }
}
