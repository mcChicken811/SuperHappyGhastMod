package io.github.mcchicken811.superhappyghast.inertia;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.joml.Matrix3d;
import org.joml.Vector3d;

/**
 * The mass of a ghast with its blocks, where its centre of mass is, and its inertia tensor. In the ghast's frame: x to its
 * left, y up and z out of its face, from the middle of the ghast's body.
 *
 * <p>The moments are about the middle of the body, because blocks are easy to add there. The ghast turns about its centre
 * of mass, so {@link #tensor} gives those about that.
 *
 * <p>The tensor is symmetric, so six numbers give it: the moments about the axes, and the products that make a lopsided
 * ghast turn unevenly.
 *
 * @param mass in kilograms
 * @param x how far the centre of mass is to the left of the body's middle, in blocks
 * @param y how far up it is
 * @param z how far toward the face it is
 * @param xx the moment about x, for pitching, in kilograms times blocks squared
 * @param yy the moment about y, for yawing
 * @param zz the moment about z, for rolling
 * @param xy the product for x and y
 * @param xz the product for x and z
 * @param yz the product for y and z
 */
public record BodyMass(double mass, double x, double y, double z, double xx, double yy, double zz, double xy, double xz, double yz) {
    /** The width of the ghast's body in blocks. */
    public static final double BODY = 4.0;

    /** A ghast weighs as much as wool of its size: 500 kilograms for each of its 64 blocks. */
    public static final double GHAST_MASS = 500.0 * BODY * BODY * BODY;

    /** The moment of a ghast without blocks, the same about every axis: that of an even cube. */
    public static final double GHAST_MOMENT = GHAST_MASS * BODY * BODY / 6.0;

    /** A ghast without blocks. */
    public static final BodyMass BARE = new BodyMass(GHAST_MASS, 0.0, 0.0, 0.0, GHAST_MOMENT, GHAST_MOMENT, GHAST_MOMENT, 0.0, 0.0, 0.0);

    /** Synced to the clients, which fly their own ghasts. */
    public static final StreamCodec<ByteBuf, BodyMass> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, BodyMass::mass,
            ByteBufCodecs.DOUBLE, BodyMass::x,
            ByteBufCodecs.DOUBLE, BodyMass::y,
            ByteBufCodecs.DOUBLE, BodyMass::z,
            ByteBufCodecs.DOUBLE, BodyMass::xx,
            ByteBufCodecs.DOUBLE, BodyMass::yy,
            ByteBufCodecs.DOUBLE, BodyMass::zz,
            ByteBufCodecs.DOUBLE, BodyMass::xy,
            ByteBufCodecs.DOUBLE, BodyMass::xz,
            ByteBufCodecs.DOUBLE, BodyMass::yz,
            BodyMass::new);

    /**
     * Adds a block, as an even cube one block wide that can't turn by itself.
     *
     * @param kilograms its mass
     * @param left how far its middle is to the left of the body's middle, in blocks
     * @param up how far up
     * @param ahead how far toward the face
     * @return the mass with it
     */
    public BodyMass with(double kilograms, double left, double up, double ahead) {
        double own = kilograms / 6.0;
        double total = mass + kilograms;
        // A block that weighs nothing on nothing has no centre.
        double share = total > 0.0 ? kilograms / total : 0.0;
        return new BodyMass(total, x + (left - x) * share, y + (up - y) * share, z + (ahead - z) * share,
                xx + own + kilograms * (up * up + ahead * ahead),
                yy + own + kilograms * (left * left + ahead * ahead),
                zz + own + kilograms * (left * left + up * up),
                xy - kilograms * left * up,
                xz - kilograms * left * ahead,
                yz - kilograms * up * ahead);
    }

    /**
     * Returns where the centre of mass is.
     *
     * @return from the middle of the body, in the ghast's frame
     */
    public Vector3d centre() {
        return new Vector3d(x, y, z);
    }

    /**
     * Returns the inertia tensor about the centre of mass, by the parallel axis theorem.
     *
     * @return a new matrix
     */
    public Matrix3d tensor() {
        double aboutXY = xy + mass * x * y;
        double aboutXZ = xz + mass * x * z;
        double aboutYZ = yz + mass * y * z;
        return new Matrix3d(xx - mass * (y * y + z * z), aboutXY, aboutXZ,
                aboutXY, yy - mass * (x * x + z * z), aboutYZ,
                aboutXZ, aboutYZ, zz - mass * (x * x + y * y));
    }
}
