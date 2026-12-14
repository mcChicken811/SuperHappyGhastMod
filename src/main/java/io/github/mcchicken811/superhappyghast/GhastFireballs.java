package io.github.mcchicken811.superhappyghast;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

final class GhastFireballs {
    // Server thread only. Reject duplicate packets without retaining unloaded mounts.
    private static final Map<HappyGhast, Integer> LAST_SHOT_TICK = new WeakHashMap<>();

    private GhastFireballs() {}

    static void fire(Player rider, boolean aimingAtBlock) {
        HappyGhast ghast = ShootFireballPayload.frontSeatMount(rider);
        if (ghast == null || !(rider.level() instanceof ServerLevel level)) {
            return;
        }
        if (LAST_SHOT_TICK.getOrDefault(ghast, -1) == ghast.tickCount) {
            return;
        }

        // Mounted players send their rotation before this packet. Head animation can lag behind.
        Vec3 look = rider.getLookAngle();
        HitResult hit = null;
        if (aimingAtBlock) {
            Vec3 eye = rider.getEyePosition();
            Vec3 end = eye.add(look.scale(rider.blockInteractionRange()));
            hit = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, rider));
        }
        Vec3 origin = ghast.getEyePosition();
        Vec3 direction = aim(origin, look, hit);
        // Vanilla projectiles ignore their owner's passenger group until they clear it.
        LargeFireball fireball = new LargeFireball(level, ghast, direction, 1);
        fireball.setPos(origin);
        if (level.addFreshEntity(fireball)) {
            LAST_SHOT_TICK.put(ghast, ghast.tickCount);
            ghast.playSound(SoundEvents.GHAST_SHOOT, 1.0F, 1.0F);
        }
    }

    private static Vec3 aim(Vec3 origin, Vec3 look, @Nullable HitResult hit) {
        if (hit != null && hit.getType() == HitResult.Type.BLOCK) {
            Vec3 toBlock = hit.getLocation().subtract(origin);
            if (toBlock.lengthSqr() > 1.0E-8) {
                return toBlock.normalize();
            }
        }
        return look;
    }
}
