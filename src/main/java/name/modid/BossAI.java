package name.modid;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.entity.EntityTypeTest;

public class BossAI {
    private static final String LEADER = "Вожак";
    private static final Set<String> BARS = new HashSet<>();
    private static final Set<String> LAST = new HashSet<>();
    private static final Set<String> RELICS_DONE = new HashSet<>();

    // група: "предмет кількість компоненти"
    private static final String[][] GROUPS = {
            {"diamond 3", "netherite_scrap 1", "emerald 12", "gold_block 2"},
            {"saddle 1", "diamond_horse_armor 1", "name_tag 2", "lead 3",
                    "music_disc_13 1", "zombie_head 1", "horse_spawn_egg 1"},
            {"ender_pearl 4", "firework_rocket 16", "wind_charge 12",
                    "shulker_box 1", "recovery_compass 1"},
            {book("mending", 1), book("fortune", 3), book("looting", 3), "experience_bottle 24"},
            {"golden_apple 3", "enchanted_golden_apple 1", "totem_of_undying 1", "golden_carrot 16"}};

    private static final String[][] RELICS = {
            {"heart", "red_dye", "Серце вожака"},
            {"mask", "echo_shard", "Маска тиші"},
            {"crown", "gold_nugget", "Корона зграї"},
            {"feather", "feather", "Пір’їна фантома"},
            {"claw", "prismarine_shard", "Кіготь павука"}};

    private static String book(String enchant, int level) {
        return "enchanted_book 1 \"minecraft:stored_enchantments\":{\"minecraft:"
                + enchant + "\":" + level + "}";
    }

    public static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            if (level.getGameTime() % 20 != 0) return;
            Set<String> alive = new HashSet<>();
            String dim = level.dimension().toString();

            for (Zombie boss : level.getEntities(EntityTypeTest.forClass(Zombie.class),
                    z -> isLeader(z) && z.isAlive())) {
                String id = My_Mod_26_4_1_N1.MOD_ID + ":boss_" + boss.getId();
                alive.add(dim + "|" + id);
                toughen(boss);

                if (BARS.add(dim + "|" + id)) {
                    run(level, "bossbar add " + id + " \"Вожак\"");
                    run(level, "bossbar set " + id + " color red");
                }
                run(level, "bossbar set " + id + " max " + (int) boss.getMaxHealth());
                run(level, "bossbar set " + id + " value " + (int) boss.getHealth());
                run(level, "bossbar set " + id + " players @a[x=" + boss.getBlockX()
                        + ",y=" + boss.getBlockY() + ",z=" + boss.getBlockZ() + ",distance=..40]");

                // рев раз на 30 секунд
                if (boss.getTarget() instanceof Player && level.getGameTime() % 600 == 0) roar(level, boss);
            }

            // прибираємо смуги зниклих вожаків
            BARS.removeIf(key -> {
                if (!key.startsWith(dim + "|") || alive.contains(key)) return false;
                run(level, "bossbar remove " + key.substring(dim.length() + 1));
                return true;
            });
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof Zombie boss && isLeader(boss)
                    && source.getEntity() instanceof ServerPlayer
                    && boss.level() instanceof ServerLevel level) {
                reward(level, boss);
            }
        });
    }

    private static boolean isLeader(Zombie z) {
        return z.hasCustomName() && z.getCustomName().getString().equals(LEADER);
    }

    private static void toughen(Zombie boss) {
        var health = boss.getAttribute(Attributes.MAX_HEALTH);
        if (health == null || health.hasModifier(My_Mod_26_4_1_N1.id("boss"))) return;
        health.addPermanentModifier(new AttributeModifier(My_Mod_26_4_1_N1.id("boss"),
                2.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        boss.setHealth(boss.getMaxHealth());
    }

    private static void roar(ServerLevel level, Zombie boss) {
        String at = boss.getX() + " " + boss.getY() + " " + boss.getZ();
        run(level, "playsound minecraft:entity.ravager.roar hostile @a " + at + " 2 0.8");

        var near = level.getEntities(EntityTypeTest.forClass(Zombie.class),
                z -> z.distanceTo(boss) < 20);
        if (near.size() < 12) {
            for (int i = 0; i < 3; i++) {
                run(level, "summon minecraft:zombie " + (boss.getX() + i - 1) + " "
                        + boss.getY() + " " + (boss.getZ() + 1));
            }
        }
        run(level, "effect give @e[type=minecraft:zombie,x=" + boss.getBlockX()
                + ",y=" + boss.getBlockY() + ",z=" + boss.getBlockZ()
                + ",distance=..16] minecraft:strength 8 0");
    }

    private static void reward(ServerLevel level, Zombie boss) {
        var random = boss.getRandom();

        // 2 предмети з різних груп, без повторів минулого разу
        int first = random.nextInt(GROUPS.length);
        int second = (first + 1 + random.nextInt(GROUPS.length - 1)) % GROUPS.length;
        Set<String> now = new HashSet<>();
        for (int group : new int[]{first, second}) {
            List<String> options = new ArrayList<>(List.of(GROUPS[group]));
            options.removeAll(LAST);
            String pick = options.get(random.nextInt(options.size()));
            if ((pick.startsWith("enchanted_golden") || pick.startsWith("totem"))
                    && random.nextFloat() < 0.75f) pick = "golden_apple 3";
            now.add(pick);
            String[] part = pick.split(" ", 3);
            drop(level, boss, part[0], Integer.parseInt(part[1]), part.length > 2 ? part[2] : "");
        }
        LAST.clear();
        LAST.addAll(now);

        // реліквія
        double days = Math.min(level.getOverworldClockTime() / 24000.0, 50);
        if (random.nextDouble() >= 0.08 + 0.07 * days / 50) return;

        if (RELICS_DONE.size() >= RELICS.length) RELICS_DONE.clear();
        List<String[]> left = new ArrayList<>();
        for (String[] r : RELICS) {
            if (!RELICS_DONE.contains(r[0])) left.add(r);
        }
        String[] relic = left.get(random.nextInt(left.size()));
        RELICS_DONE.add(relic[0]);

        var entity = new net.minecraft.world.entity.item.ItemEntity(level,
                boss.getX(), boss.getY() + 0.5, boss.getZ(),
                new net.minecraft.world.item.ItemStack(Relics.ALL.get(relic[0])));
        entity.setGlowingTag(true);
        level.addFreshEntity(entity);
    }

    private static void drop(ServerLevel level, Zombie mob, String id, int count, String components) {
        run(level, "summon minecraft:item " + mob.getX() + " " + (mob.getY() + 0.5) + " " + mob.getZ()
                + " {Glowing:1b,Item:{id:\"minecraft:" + id + "\",count:" + count
                + ",components:{" + components + "}}}");
    }

    private static void run(ServerLevel level, String command) {
        var server = level.getServer();
        server.getCommands().performPrefixedCommand(
                server.createCommandSourceStack().withSuppressedOutput().withLevel(level), command);
    }
}