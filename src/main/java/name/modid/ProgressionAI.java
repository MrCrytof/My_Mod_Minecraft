package name.modid;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.entity.EntityTypeTest;

public class ProgressionAI {
    // головний регулятор складності: 0.5 легше, 2.0 жорсткіше
    private static final double POWER = 1.0;
    private static final String LEADER = "Вожак";

    public static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (!(entity instanceof Monster mob)) return;
            AttributeInstance health = mob.getAttribute(Attributes.MAX_HEALTH);
            // уже посилений
            if (health == null || health.hasModifier(My_Mod_26_4_1_N1.id("days"))) return;

            double days = Math.min(level.getGameTime() / 24000.0, 25);
            boost(mob, Attributes.MAX_HEALTH, "days", days * 0.02 * POWER);
            boost(mob, Attributes.ATTACK_DAMAGE, "days", days * 0.02 * POWER);

            double roll = mob.getRandom().nextDouble();
            if (mob instanceof Zombie && roll < 0.08 * POWER) {
                name(mob, "Швидкий зомбі");
                boost(mob, Attributes.MOVEMENT_SPEED, "elite", 0.35);
            } else if (mob instanceof Zombie && roll < 0.13 * POWER) {
                name(mob, "Танк");
                boost(mob, Attributes.MAX_HEALTH, "elite", 2.0);
                boost(mob, Attributes.MOVEMENT_SPEED, "elite", -0.2);
            } else if (mob instanceof Zombie && roll < 0.15 * POWER) {
                name(mob, LEADER);
                boost(mob, Attributes.MAX_HEALTH, "elite", 1.5);
                mob.setGlowingTag(true);
            } else if (mob instanceof AbstractSkeleton && roll < 0.1 * POWER) {
                name(mob, "Снайпер");
                boost(mob, Attributes.FOLLOW_RANGE, "elite", 1.0);
            }
            mob.setHealth(mob.getMaxHealth());
        });

        // вожак посилює інших
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            if (level.getGameTime() % 40 != 0) return;
            for (Zombie leader : level.getEntities(EntityTypeTest.forClass(Zombie.class),
                    z -> z.hasCustomName() && z.getCustomName().getString().equals(LEADER))) {
                for (Monster mob : level.getEntities(EntityTypeTest.forClass(Monster.class),
                        m -> m != leader && m.distanceTo(leader) < 16)) {
                    mob.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 0));
                    mob.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 60, 0));
                }
            }
        });
    }

    private static void name(Monster mob, String text) {
        mob.setCustomName(Component.literal(text));
    }

    private static void boost(Monster mob, Holder<Attribute> attribute, String id, double amount) {
        AttributeInstance instance = mob.getAttribute(attribute);
        if (instance != null && !instance.hasModifier(My_Mod_26_4_1_N1.id(id))) {
            instance.addPermanentModifier(new AttributeModifier(My_Mod_26_4_1_N1.id(id),
                    amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }
}