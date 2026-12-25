package name.modid;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class CreeperAI extends Goal {
    private final Creeper creeper;
    private BlockPos cover;
    private int hideTicks;
    private int timer;

    public CreeperAI(Creeper creeper) {
        this.creeper = creeper;
        setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = creeper.getTarget();
        return target != null && target.isAlive();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = creeper.getTarget();
        if (target == null) return;
        if (hideTicks > 0) hideTicks--;
        if (++timer % 10 != 0) return;

        double distance = creeper.distanceTo(target);
        Vec3 look = target.getViewVector(1.0f);
        Vec3 toCreeper = creeper.position().subtract(target.position()).normalize();
        boolean seen = look.dot(toCreeper) > 0.5 && target.hasLineOfSight(creeper);

        // стіна між крипером і гравцем, обходу немає
        if (distance < 8 && !target.hasLineOfSight(creeper)) {
            var path = creeper.getNavigation().createPath(target, 0);
            if ((path == null || !path.canReach())
                    && (creeper.horizontalCollision || creeper.getNavigation().isDone())) {
                creeper.ignite();
                return;
            }
        }

        if (seen && distance > 4 && hideTicks == 0) {
            cover = findCover(target);
            if (cover != null) hideTicks = 60;
        }
        if (hideTicks > 0 && cover != null && distance > 4) {
            creeper.getNavigation().moveTo(
                    cover.getX() + 0.5, cover.getY(), cover.getZ() + 0.5, 1.3);
            return;
        }

        if (!seen && look.dot(toCreeper) > -0.3 && distance > 5) {
            // точка за спиною гравця
            Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
            Vec3 back = target.position().subtract(flat.scale(4));
            if (creeper.getNavigation().moveTo(back.x, back.y, back.z, 1.2)) return;
        }
        creeper.getNavigation().moveTo(target, 1.2);
    }

    // найближче місце, якого гравець не бачить
    private BlockPos findCover(LivingEntity target) {
        Level level = creeper.level();
        BlockPos start = creeper.blockPosition();
        BlockPos best = null;
        for (BlockPos pos : BlockPos.betweenClosed(start.offset(-6, -1, -6), start.offset(6, 1, 6))) {
            if (!empty(level, pos) || !empty(level, pos.above()) || empty(level, pos.below())) continue;
            if (best != null && pos.distSqr(start) >= best.distSqr(start)) continue;

            Vec3 head = new Vec3(pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5);
            HitResult hit = level.clip(new ClipContext(target.getEyePosition(), head,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target));
            if (hit.getType() == HitResult.Type.BLOCK) best = pos.immutable();
        }
        return best;
    }

    private static boolean empty(Level level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }
}