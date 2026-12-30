package name.modid;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.entity.EntityTypeTest;

public class RelicAI {
    public static boolean has(Player player, String relic) {
        var item = Relics.ALL.get(relic);
        return item != null && RelicSlot.get(player).getItem() == item;
    }
    public static void register() {
        // пір’їна
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(entity instanceof Player player && source.is(DamageTypeTags.IS_FALL)
                        && has(player, "feather")));

        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            // серце
            for (Player player : level.players()) {
                var health = player.getAttribute(Attributes.MAX_HEALTH);
                if (health == null) continue;
                var id = My_Mod_26_4_1_N1.id("heart");
                if (has(player, "heart")) {
                    if (!health.hasModifier(id)) health.addTransientModifier(
                            new AttributeModifier(id, 8, AttributeModifier.Operation.ADD_VALUE));
                } else if (health.hasModifier(id)) {
                    health.removeModifier(id);
                    if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
                }
            }

            // корона
            if (PressureAI.isBloodNight()) return;
            for (Zombie zombie : level.getEntities(EntityTypeTest.forClass(Zombie.class),
                    z -> !z.hasCustomName() && z.getTarget() instanceof Player)) {
                Player player = (Player) zombie.getTarget();
                if (has(player, "crown") && zombie.getLastHurtByMob() != player) zombie.setTarget(null);
            }
        });
    }
}