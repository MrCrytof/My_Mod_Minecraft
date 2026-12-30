package name.modid;

import java.util.HashMap;
import java.util.Map;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

public class RewardAI {
    // предмет, кількість від, кількість до, компоненти
    private record Loot(String id, int min, int max, String components) {}

    private static final Map<String, Integer> LAST = new HashMap<>();

    private static Loot item(String id, int min, int max) {
        return new Loot(id, min, max, "");
    }

    private static Loot potion(String type) {
        return new Loot("potion", 1, 1, "\"minecraft:potion_contents\":{potion:\"minecraft:" + type + "\"}");
    }

    private static Loot book(String enchant, int level) {
        return new Loot("enchanted_book", 1, 1,
                "\"minecraft:stored_enchantments\":{\"minecraft:" + enchant + "\":" + level + "}");
    }

    private static final Loot[] FAST = {item("ender_pearl", 1, 2), item("golden_carrot", 2, 5),
            item("sugar", 3, 6), item("wind_charge", 2, 5), item("feather", 3, 8)};
    private static final Loot[] FAST_RARE = {potion("swiftness"), potion("leaping"),
            book("soul_speed", 2)};

    private static final Loot[] TANK = {item("iron_ingot", 2, 5), item("obsidian", 1, 3),
            item("cooked_beef", 3, 6), item("copper_ingot", 4, 10), item("anvil", 1, 1)};
    private static final Loot[] TANK_RARE = {item("diamond", 1, 2), item("golden_apple", 1, 1),
            potion("fire_resistance"), book("protection", 3)};

    private static final Loot[] SNIPER = {item("spectral_arrow", 4, 12), item("arrow", 8, 20),
            item("bone", 3, 7), item("string", 2, 6), item("gunpowder", 2, 5)};
    private static final Loot[] SNIPER_RARE = {book("power", 3), book("infinity", 1),
            item("spyglass", 1, 1), potion("night_vision")};

    public static void register() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            // тільки якщо добив гравець
            if (!(source.getEntity() instanceof ServerPlayer)
                    || !(entity.level() instanceof ServerLevel level) || !entity.hasCustomName()) return;

            switch (entity.getCustomName().getString()) {
                case "Швидкий зомбі" -> reward(level, entity, "fast", FAST, FAST_RARE);
                case "Танк" -> reward(level, entity, "tank", TANK, TANK_RARE);
                case "Снайпер" -> reward(level, entity, "sniper", SNIPER, SNIPER_RARE);
                default -> {}
            }
        });
    }

    private static void reward(ServerLevel level, LivingEntity mob, String key,
                               Loot[] common, Loot[] rare) {
        double days = Math.min(level.getOverworldClockTime() / 24000.0, 50);
        double rareChance = 0.10 + 0.10 * days / 50;
        double commonChance = 0.60;
        if (PressureAI.isBloodNight()) {
            rareChance *= 2;
            commonChance = 0.90;
        }
        if (mob.getRandom().nextDouble() < commonChance) drop(level, mob, key, common);
        if (mob.getRandom().nextDouble() < rareChance) drop(level, mob, key + "_rare", rare);
    }

    private static void drop(ServerLevel level, LivingEntity mob, String key, Loot[] pool) {
        int index = mob.getRandom().nextInt(pool.length);
        // не повторюємо попередній
        if (index == LAST.getOrDefault(key, -1)) index = (index + 1) % pool.length;
        LAST.put(key, index);

        Loot loot = pool[index];
        int count = loot.min() + mob.getRandom().nextInt(loot.max() - loot.min() + 1);
        var server = level.getServer();
        server.getCommands().performPrefixedCommand(
                server.createCommandSourceStack().withSuppressedOutput().withLevel(level),
                "summon minecraft:item " + mob.getX() + " " + (mob.getY() + 0.5) + " " + mob.getZ()
                        + " {Item:{id:\"minecraft:" + loot.id() + "\",count:" + count
                        + ",components:{" + loot.components() + "}}}");
    }
}