package name.modid;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.Vec3;

public class SkeletonAI {
    public static void register() {
        // стрільба на випередження
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (!(entity instanceof AbstractArrow arrow) || arrow.tickCount > 0) return;
            if (!(arrow.getOwner() instanceof AbstractSkeleton skeleton)) return;
            LivingEntity target = skeleton.getTarget();
            double speed = arrow.getDeltaMovement().length();
            if (target == null || speed < 0.5) return;

            Vec3 move = target.getKnownMovement();
            Vec3 aim = new Vec3(target.getX(), target.getY(0.5), target.getZ());
            double time = aim.distanceTo(arrow.position()) / speed;
            Vec3 future = aim.add(move.x * time, 0, move.z * time);
            time = future.distanceTo(arrow.position()) / speed;
            future = aim.add(move.x * time, 0, move.z * time);

            Vec3 d = future.subtract(arrow.position());
            // 0.025 * t^2 компенсує падіння стріли
            arrow.shoot(d.x, d.y + 0.025 * time * time, d.z, (float) speed, skeleton.hasCustomName() ? 0.0f : 2.0f);
        });

        // відступ
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            for (AbstractSkeleton skeleton : level.getEntities(
                    EntityTypeTest.forClass(AbstractSkeleton.class), s -> true)) {
                LivingEntity target = skeleton.getTarget();
                if (target == null || !skeleton.onGround() || skeleton.distanceTo(target) > 6) continue;

                Vec3 away = new Vec3(skeleton.getX() - target.getX(), 0,
                        skeleton.getZ() - target.getZ()).normalize().scale(0.15);
                // якщо позаду стіна, підстрибує
                double y = skeleton.horizontalCollision ? 0.42 : skeleton.getDeltaMovement().y;
                skeleton.setDeltaMovement(away.x, y, away.z);
            }
        });
    }
}