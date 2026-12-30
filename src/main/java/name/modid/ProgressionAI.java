package name.modid;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.entity.EntityTypeTest;

public class ProgressionAI {
    private static final double MAX_DAY = 50;
    private static final String LEADER = "Вожак";

    public static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (!(entity instanceof Monster mob)) return;
            AttributeInstance health = mob.getAttribute(Attributes.MAX_HEALTH);
            if (health == null || health.hasModifier(My_Mod_26_4_1_N1.id("days"))) return;

            double progress = Math.min(level.getOverworldClockTime() / 24000.0, MAX_DAY) / MAX_DAY;
            boost(mob, Attributes.MAX_HEALTH, "days", progress * 0.5);
            boost(mob, Attributes.ATTACK_DAMAGE, "days", progress * 0.5);
            equip(mob, progress);

            double roll = mob.hasCustomName() ? 1.0 : mob.getRandom().nextDouble();
            if (mob instanceof Zombie && roll < 0.08) {
                mob.setCustomName(Component.literal("Швидкий зомбі"));
                boost(mob, Attributes.MOVEMENT_SPEED, "elite", 0.35);
            } else if (mob instanceof Zombie && roll < 0.13) {
                mob.setCustomName(Component.literal("Танк"));
                boost(mob, Attributes.MAX_HEALTH, "elite", 2.0);
                boost(mob, Attributes.MOVEMENT_SPEED, "elite", -0.2);
            } else if (mob instanceof Zombie && roll < 0.15) {
                mob.setCustomName(Component.literal(LEADER));
                boost(mob, Attributes.MAX_HEALTH, "elite", 1.5);
                mob.setGlowingTag(true);
            } else if (mob instanceof AbstractSkeleton && roll < 0.1) {
                mob.setCustomName(Component.literal("Снайпер"));
                boost(mob, Attributes.FOLLOW_RANGE, "elite", 1.0);
            }
            mob.setHealth(mob.getMaxHealth());
        });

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

    private static void equip(Monster mob, double progress) {
        if (!(mob instanceof Zombie) && !(mob instanceof AbstractSkeleton)) return;
        var random = mob.getRandom();

        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET};
        Item[] leather = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE,
                Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
        Item[] iron = {Items.IRON_HELMET, Items.IRON_CHESTPLATE,
                Items.IRON_LEGGINGS, Items.IRON_BOOTS};
        Item[] diamond = {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE,
                Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS};

        for (int i = 0; i < 4; i++) {
            if (random.nextDouble() >= 0.35 * progress || !mob.getItemBySlot(slots[i]).isEmpty()) continue;
            Item item = random.nextDouble() < 0.05 * progress ? diamond[i]
                    : random.nextDouble() < progress ? iron[i] : leather[i];
            mob.setItemSlot(slots[i], new ItemStack(item));
            mob.setDropChance(slots[i], 0.03f);
        }

        if (mob instanceof Zombie && random.nextDouble() < 0.4 * progress
                && mob.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty()) {
            Item[] stone = {Items.STONE_SWORD, Items.STONE_AXE, Items.STONE_PICKAXE, Items.STONE_SHOVEL};
            Item[] better = {Items.IRON_SWORD, Items.IRON_AXE, Items.IRON_PICKAXE, Items.IRON_SHOVEL};
            int kind = random.nextInt(4);
            Item item = random.nextDouble() < progress * 0.7 ? better[kind] : stone[kind];
            mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(item));
            mob.setDropChance(EquipmentSlot.MAINHAND, 0.03f);
        }
    }

    private static void boost(Monster mob, Holder<Attribute> attribute, String id, double amount) {
        AttributeInstance instance = mob.getAttribute(attribute);
        if (instance != null && !instance.hasModifier(My_Mod_26_4_1_N1.id(id))) {
            instance.addPermanentModifier(new AttributeModifier(My_Mod_26_4_1_N1.id(id),
                    amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }
}