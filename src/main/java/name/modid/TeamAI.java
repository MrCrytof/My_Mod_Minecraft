package name.modid;

import java.util.EnumSet;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.entity.EntityTypeTest;

public class TeamAI {
    public static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            if (level.getGameTime() % 5 != 0) return;

            // відбігають від крипера, що вибухає
            for (Creeper creeper : level.getEntities(
                    EntityTypeTest.forClass(Creeper.class), Creeper::isIgnited)) {
                for (Monster mob : level.getEntities(EntityTypeTest.forClass(Monster.class),
                        m -> m != creeper && m.distanceTo(creeper) < 5)) {
                    double x = mob.getX() + (mob.getX() - creeper.getX()) * 2;
                    double z = mob.getZ() + (mob.getZ() - creeper.getZ()) * 2;
                    mob.getNavigation().moveTo(x, mob.getY(), z, 1.3);
                }
            }

            // скелет сідає на павука
            for (AbstractSkeleton skeleton : level.getEntities(
                    EntityTypeTest.forClass(AbstractSkeleton.class),
                    s -> s.getTarget() != null && !s.isPassenger())) {
                for (Spider spider : level.getEntities(EntityTypeTest.forClass(Spider.class),
                        s -> !s.isVehicle() && s.distanceTo(skeleton) < 3)) {
                    skeleton.startRiding(spider);
                    break;
                }
            }
        });
    }

    // оточення
    public static class Surround extends Goal {
        private final Zombie zombie;
        private int timer;

        public Surround(Zombie zombie) {
            this.zombie = zombie;
            setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = zombie.getTarget();
            if (target == null) return false;
            double distance = zombie.distanceTo(target);
            return distance > 6 && distance < 20 && zombie.hasLineOfSight(target)
                    && !zombie.level().getEntitiesOfClass(
                    Zombie.class,
                    zombie.getBoundingBox().inflate(12),
                    z -> z != zombie && z.distanceTo(zombie) < 12
            ).isEmpty();
        }

        @Override
        public void tick() {
            LivingEntity target = zombie.getTarget();
            if (target == null || ++timer % 5 != 0) return;
            // у кожного свій бік
            double angle = Math.floorMod(zombie.getId(), 8) * Math.PI / 4;
            zombie.getNavigation().moveTo(target.getX() + Math.cos(angle) * 4,
                    target.getY(), target.getZ() + Math.sin(angle) * 4, 1.1);
        }
    }
}