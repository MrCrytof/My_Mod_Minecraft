package name.modid;

import java.util.EnumSet;
import java.util.List;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.entity.EntityTypeTest;

public class WitchAI extends Goal {
    private final Witch witch;
    private int timer;

    public WitchAI(Witch witch) {
        this.witch = witch;
        setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return !allies().isEmpty();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    private List<? extends Monster> allies() {
        if (!(witch.level() instanceof ServerLevel level)) return List.of();
        return level.getEntities(EntityTypeTest.forClass(Monster.class),
                m -> m != witch && !(m instanceof Witch) && m.isAlive() && m.distanceTo(witch) < 16);
    }

    @Override
    public void tick() {
        if (++timer % 10 != 0 || !(witch.level() instanceof ServerLevel level)) return;
        List<? extends Monster> allies = allies();

        // кого лікувати: еліти (з іменем) важливіші
        Monster patient = null;
        double worst = 0;
        for (Monster mob : allies) {
            double need = (mob.getMaxHealth() - mob.getHealth()) * (mob.hasCustomName() ? 2 : 1);
            if (need > worst) {
                worst = need;
                patient = mob;
            }
        }

        if (patient != null && timer % 40 == 0) {
            patient.heal(6);
            level.sendParticles(ParticleTypes.HEART, patient.getX(),
                    patient.getY() + 2, patient.getZ(), 5, 0.3, 0.3, 0.3, 0);
        }

        // підсилення
        if (timer % 100 == 0) {
            for (Monster mob : allies) {
                mob.addEffect(new MobEffectInstance(MobEffects.SPEED, 120, 0));
                mob.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 120, 0));
            }
        }

        Player player = level.getNearestPlayer(witch, 24);
        if (player != null && !player.isCreative() && witch.distanceTo(player) < 8) {
            witch.getNavigation().moveTo(witch.getX() * 2 - player.getX() ,
                    witch.getY(), witch.getZ() * 2 - player.getZ(), 1.3);
        } else if (patient != null && witch.distanceTo(patient) > 5) {
            witch.getNavigation().moveTo(patient, 1.1);
        }
    }
}