package name.modid;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.Heightmap;

public class PressureAI {
    private static final int EVERY = 5;
    private static boolean blood;
    private static int seconds;

    public static boolean isBloodNight() {
        return blood;
    }

    public static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            // не дає спати
            if (blood) {
                for (ServerPlayer player : level.players()) {
                    if (player.isSleeping()) {
                        player.stopSleepInBed(true, true);
                        run(level, "title " + player.getScoreboardName()
                                + " actionbar {text:\"Цієї ночі не заснути...\",color:\"red\"}");
                    }
                }
            }

            if (level.getGameTime() % 20 != 0 || level.getDifficulty() == Difficulty.PEACEFUL) return;
            breakThings(level);
            if (level.dimension() != Level.OVERWORLD) return;

            long full = level.getOverworldClockTime();
            long day = full / 24000 + 1;
            long time = full % 24000;
            boolean now = day % EVERY == 0 && time >= 12500 && time < 23500;
            if (now && !blood) seconds = 0;
            blood = now;
            if (!blood) return;

            for (ServerPlayer player : level.players()) {
                if (player.isCreative() || player.isSpectator()) continue;
                player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200, 0, false, false));
                if (seconds % 60 == 0) wave(level, player);
            }
            seconds++;
        });
    }

    private static void wave(ServerLevel level, ServerPlayer player) {
        int near = level.getEntities(EntityTypeTest.forClass(Monster.class),
                m -> m.distanceTo(player) < 48).size();
        if (near > 40) return;

        run(level, "title " + player.getScoreboardName()
                + " title {text:\"КРИВАВА НІЧ\",color:\"dark_red\"}");
        // одна відьма з хвилею, не більше двох поруч
        if (level.getEntities(EntityTypeTest.forClass(net.minecraft.world.entity.monster.Witch.class),
                w -> w.distanceTo(player) < 48).size() < 2) {
            run(level, "summon minecraft:witch " + (player.getBlockX() + 20) + " "
                    + level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    player.getBlockX() + 20, player.getBlockZ())
                    + " " + player.getBlockZ());
        }
        if (seconds == 0) {
            run(level, "summon minecraft:zombie " + (player.getBlockX() - 20) + " "
                    + level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    player.getBlockX() - 20, player.getBlockZ())
                    + " " + player.getBlockZ() + " {CustomName:\"Вожак\"}");
        }
        String[] mobs = {"zombie", "zombie", "zombie", "skeleton", "spider", "creeper"};
        for (int i = 0; i < 12; i++) {
            double angle = level.getRandom().nextDouble() * Math.PI * 2;
            int x = (int) Math.floor(player.getX() + Math.cos(angle) * 24);
            int z = (int) Math.floor(player.getZ() + Math.sin(angle) * 24);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            run(level, "summon minecraft:" + mobs[i % mobs.length] + " " + x + " " + y + " " + z);
        }
    }

    private static void run(ServerLevel level, String command) {
        var server = level.getServer();
        server.getCommands().performPrefixedCommand(
                server.createCommandSourceStack().withSuppressedOutput(), command);
    }

    private static void breakThings(ServerLevel level) {
        for (Monster mob : level.getEntities(EntityTypeTest.forClass(Monster.class), m -> true)) {
            BlockPos at = mob.blockPosition();
            for (BlockPos pos : BlockPos.betweenClosed(at.offset(-1, 0, -1), at.offset(1, 1, 1))) {
                Block block = level.getBlockState(pos).getBlock();
                boolean light = block instanceof TorchBlock || block instanceof LanternBlock;
                boolean door = block instanceof DoorBlock && mob.getTarget() != null
                        && mob.getRandom().nextInt(5) == 0;
                if (light || door || block instanceof BedBlock) {
                    level.destroyBlock(pos.immutable(), true, mob);
                    break;
                }
            }
        }
    }
}