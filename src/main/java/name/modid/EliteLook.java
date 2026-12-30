package name.modid;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.entity.EntityTypeTest;

public class EliteLook {
    public static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            if (level.getGameTime() % 10 != 0) return;

            for (Monster mob : level.getEntities(EntityTypeTest.forClass(Monster.class),
                    m -> m.hasCustomName())) {
                switch (mob.getCustomName().getString()) {
                    case "Швидкий зомбі" -> {
                        if (isNew(mob)) {
                            style(level, mob, -0.15, 7, 0);
                            leather(mob, EquipmentSlot.HEAD, Items.LEATHER_HELMET, 0xD02020);
                            leather(mob, EquipmentSlot.FEET, Items.LEATHER_BOOTS, 0xD02020);
                        }
                        particles(level, mob, ParticleTypes.SMOKE, 0.2);
                    }
                    case "Танк" -> {
                        if (isNew(mob)) {
                            style(level, mob, 0.4, 15, 8);
                            leather(mob, EquipmentSlot.HEAD, Items.LEATHER_HELMET, 0x222222);
                            leather(mob, EquipmentSlot.CHEST, Items.LEATHER_CHESTPLATE, 0x222222);
                            leather(mob, EquipmentSlot.LEGS, Items.LEATHER_LEGGINGS, 0x222222);
                            leather(mob, EquipmentSlot.FEET, Items.LEATHER_BOOTS, 0x222222);
                        }
                        particles(level, mob, ParticleTypes.POOF, 0.1);
                    }
                    case "Снайпер" -> {
                        if (isNew(mob)) {
                            style(level, mob, 0.1, 11, 0);
                            leather(mob, EquipmentSlot.HEAD, Items.LEATHER_HELMET, 0x2E6B2E);
                            leather(mob, EquipmentSlot.CHEST, Items.LEATHER_CHESTPLATE, 0x2E6B2E);
                        }
                        particles(level, mob, ParticleTypes.HAPPY_VILLAGER, 1.2);
                    }
                    case "Вожак" -> {
                        if (isNew(mob)) {
                            style(level, mob, 0.6, 15, 4);
                            wear(mob, EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
                        }
                        particles(level, mob, ParticleTypes.FLAME, 1.2);
                    }
                    default -> {}
                }
            }
        });
    }

    private static boolean isNew(Monster mob) {
        AttributeInstance scale = mob.getAttribute(Attributes.SCALE);
        return scale != null && !scale.hasModifier(My_Mod_26_4_1_N1.id("look"));
    }

    private static void style(ServerLevel level, Monster mob, double size,
                              double armor, double toughness) {
        double progress = Math.min(level.getOverworldClockTime() / 24000.0, 50) / 50;
        add(mob, Attributes.SCALE, size, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        add(mob, Attributes.ARMOR, armor * progress, AttributeModifier.Operation.ADD_VALUE);
        add(mob, Attributes.ARMOR_TOUGHNESS, toughness * progress,
                AttributeModifier.Operation.ADD_VALUE);

        // прибираємо випадкову броню від прогресії
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            mob.setItemSlot(slot, ItemStack.EMPTY);
        }
    }

    private static void add(Monster mob, Holder<Attribute> attribute, double amount,
                            AttributeModifier.Operation operation) {
        AttributeInstance instance = mob.getAttribute(attribute);
        if (instance != null && !instance.hasModifier(My_Mod_26_4_1_N1.id("look"))) {
            instance.addPermanentModifier(new AttributeModifier(
                    My_Mod_26_4_1_N1.id("look"), amount, operation));
        }
    }

    private static void leather(Monster mob, EquipmentSlot slot, Item item, int color) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.DYED_COLOR, new DyedItemColor(color));
        wear(mob, slot, stack);
    }

    private static void wear(Monster mob, EquipmentSlot slot, ItemStack stack) {
        mob.setItemSlot(slot, stack);
        mob.setDropChance(slot, 0f);
    }

    private static void particles(ServerLevel level, Monster mob,
                                  ParticleOptions type, double height) {
        level.sendParticles(type, mob.getX(), mob.getY() + height, mob.getZ(),
                4, 0.3, 0.3, 0.3, 0);
    }
}