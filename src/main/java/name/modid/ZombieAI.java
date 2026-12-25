package name.modid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class ZombieAI extends Goal {
    private final Zombie zombie;
    private BlockPos breaking;
    private BlockPos pillar;
    private int progress;
    private int cooldown;
    private int blocks = 8;

    public ZombieAI(Zombie zombie) {
        this.zombie = zombie;
    }

    @Override
    public boolean canUse() {
        LivingEntity target = zombie.getTarget();
        return target != null && target.isAlive();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = zombie.getTarget();
        if (target == null) return;
        if (cooldown > 0) cooldown--;

        Level level = zombie.level();

        // ставить блок під себе, коли підстрибнув
        if (pillar != null) {
            if (zombie.getY() >= pillar.getY() + 1) {
                level.setBlockAndUpdate(pillar, Blocks.DIRT.defaultBlockState());
                blocks--;
                pillar = null;
                cooldown = 15;
            } else if (blocks > 0 && zombie.onGround() && cooldown == 0) {
                pillar = null;
            }
            return;
        }

        double dx = target.getX() - zombie.getX();
        double dz = target.getZ() - zombie.getZ();
        double flat = Math.sqrt(dx * dx + dz * dz);
        double dy = target.getY() - zombie.getY();
        BlockPos feet = zombie.blockPosition();

        // копає вниз
        if (dy <= -2 && flat < 2) {
            dig(level, feet.below());
            return;
        }

        // будується вгору
        if (dy >= 2 && flat < 4) {
            if (solid(level, feet.above(2))) {
                dig(level, feet.above(2));
            } else if (zombie.onGround() && cooldown == 0
                    && level.getBlockState(feet).canBeReplaced()) {
                stopDigging();
                pillar = feet;
                cooldown = 10;
                zombie.getJumpControl().jump();
            }
            return;
        }

        // ламає перешкоду попереду
        if (flat > 1.5 && (zombie.horizontalCollision || zombie.getNavigation().isDone())) {
            Direction dir = Math.abs(dx) > Math.abs(dz)
                    ? (dx > 0 ? Direction.EAST : Direction.WEST)
                    : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
            BlockPos front = feet.relative(dir);
            if (solid(level, front.above())) dig(level, front.above());
            else if (solid(level, front)) dig(level, front);
            else stopDigging();
        } else {
            stopDigging();
        }
    }

    private void dig(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        float hardness = state.getDestroySpeed(level, pos);
        if (!solid(level, pos) || hardness < 0 || hardness > 3) {
            stopDigging();
            return;
        }
        if (!pos.equals(breaking)) {
            stopDigging();
            breaking = pos.immutable();
        }
        int needed = 10 + (int) (hardness * 25);
        progress++;
        level.destroyBlockProgress(zombie.getId(), pos, progress * 10 / needed);
        if (progress >= needed) {
            level.destroyBlock(pos, true, zombie);
            stopDigging();
        }
    }

    private void stopDigging() {
        if (breaking != null) {
            zombie.level().destroyBlockProgress(zombie.getId(), breaking, -1);
        }
        breaking = null;
        progress = 0;
    }

    private static boolean solid(Level level, BlockPos pos) {
        return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    @Override
    public void stop() {
        stopDigging();
        pillar = null;
    }
}