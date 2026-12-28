package name.modid;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.Heightmap;

public class AirRaidAI {
    private static final String RAIDER = "Нальотчик";
    private static final Map<UUID, Integer> SECONDS_UP = new HashMap<>();
    private static final Set<UUID> RAIDED = new HashSet<>();

    public static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            if (level.dimension() != Level.OVERWORLD || level.getGameTime() % 20 != 0) return;
            if (!level.isDarkOutside()) RAIDED.clear();

            for (ServerPlayer player : level.players()) {
                UUID id = player.getUUID();
                if (player.isCreative() || player.isSpectator() || !inSky(level, player)) {
                    // коротке падіння чи стрибок не скидає все одразу
                    SECONDS_UP.merge(id, -2, (a, b) -> Math.max(a + b, 0));
                    continue;
                }
                int up = SECONDS_UP.merge(id, 1, (a, b) -> Math.min(a + b, 60));
                if (up >= 60 && level.isDarkOutside()
                        && level.getDifficulty() != Difficulty.PEACEFUL && RAIDED.add(id)) {
                    raid(level, player);
                }
            }

            // таран слабких блоків
            if (level.getGameTime() % 40 != 0) return;
            for (Phantom phantom : level.getEntities(EntityTypeTest.forClass(Phantom.class),
                    p -> p.hasCustomName() && p.getCustomName().getString().equals(RAIDER))) {
                for (BlockPos pos : BlockPos.betweenClosed(
                        phantom.blockPosition().offset(-1, -1, -1),
                        phantom.blockPosition().offset(1, 1, 1))) {
                    if (isWeak(level, pos)) {
                        level.destroyBlock(pos.immutable(), true, phantom);
                        break;
                    }
                }
            }
        });
    }

    public static boolean isWeak(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        float hardness = state.getDestroySpeed(level, pos);
        // скрині та печі не чіпаємо
        return !state.isAir() && hardness >= 0 && hardness <= 3
                && level.getBlockEntity(pos) == null;
    }

    private static boolean inSky(ServerLevel level, ServerPlayer player) {
        int[] heights = new int[8];
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            heights[i] = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (int) (player.getX() + Math.cos(angle) * 32),
                    (int) (player.getZ() + Math.sin(angle) * 32));
        }
        java.util.Arrays.sort(heights);
        // середня висота місцевості навколо
        if (player.getY() - heights[3] < 20) return false;

        // чи є порожнеча під ногами або поруч
        int[][] offsets = {{0, 0}, {3, 0}, {-3, 0}, {0, 3}, {0, -3}};
        for (int[] o : offsets) {
            int air = 0;
            for (int down = 1; down <= 30; down++) {
                BlockPos pos = player.blockPosition().offset(o[0], -down, o[1]);
                air = level.getBlockState(pos).isAir() ? air + 1 : 0;
                if (air >= 8) return true;
            }
        }
        return false;
    }

    private static void raid(ServerLevel level, ServerPlayer player) {
        player.sendSystemMessage(Component.literal("§5З неба чути крила..."));
        for (int i = 0; i < 4; i++) {
            summon(level, player, "");
        }
        if (PressureAI.isBloodNight() && level.getRandom().nextFloat() < 0.25f) {
            summon(level, player, ",Passengers:[{id:\"minecraft:skeleton\","
                    + "equipment:{mainhand:{id:\"minecraft:bow\",count:1}}}]");
        }
    }

    private static void summon(ServerLevel level, ServerPlayer player, String extra) {
        int x = player.getBlockX() + level.getRandom().nextInt(21) - 10;
        int z = player.getBlockZ() + level.getRandom().nextInt(21) - 10;
        int y = player.getBlockY() + 15;
        var server = level.getServer();
        server.getCommands().performPrefixedCommand(
                server.createCommandSourceStack().withSuppressedOutput(),
                "summon minecraft:phantom " + x + " " + y + " " + z
                        + " {CustomName:\"" + RAIDER + "\"" + extra + "}");
    }
}