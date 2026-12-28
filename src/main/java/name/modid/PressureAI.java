package name.modid;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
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
    private static final int EVERY = 3; // кожна яка ніч кривава
    private static boolean wasDark;
    private static int nights;

    public static boolean isBloodNight() {
        return wasDark && nights % EVERY == 0;
    }

    public static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            if (level.getGameTime() % 20 != 0 || level.getDifficulty() == Difficulty.PEACEFUL) return;

            breakThings(level);

            if (level.dimension() != Level.OVERWORLD) return;
            boolean dark = level.isDarkOutside();
            if (dark && !wasDark && ++nights % EVERY == 0) bloodNight(level);
            wasDark = dark;
        });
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

    private static void bloodNight(ServerLevel level) {
        String[] mobs = {"zombie", "zombie", "zombie", "skeleton", "spider", "creeper"};
        var server = level.getServer();
        var source = server.createCommandSourceStack().withSuppressedOutput();

        for (ServerPlayer player : level.players()) {
            if (player.isCreative() || player.isSpectator()) continue;
            player.sendSystemMessage(Component.literal("§4Настала кривава ніч..."));

            for (int i = 0; i < 12; i++) {
                double angle = level.getRandom().nextDouble() * Math.PI * 2;
                int x = (int) (player.getX() + Math.cos(angle) * 22);
                int z = (int) (player.getZ() + Math.sin(angle) * 22);
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                server.getCommands().performPrefixedCommand(source,
                        "summon minecraft:" + mobs[i % mobs.length] + " " + x + " " + y + " " + z);
            }
        }
    }
}