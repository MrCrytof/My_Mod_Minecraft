package name.modid;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.Heightmap;

public class AirRaidAI {
    private static final String RAIDER = "Нальотчик";
    private static final int BASE_SECONDS = 300;
    private static final Map<UUID, Integer> UP = new HashMap<>();
    private static final Map<UUID, Integer> WAIT = new HashMap<>();

    public static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            if (level.dimension() != Level.OVERWORLD || level.getGameTime() % 20 != 0) return;
            if (level.getDifficulty() == Difficulty.PEACEFUL) {
                WAIT.clear();
                return;
            }
            long time = level.getOverworldClockTime() % 24000;
            boolean night = time >= 13000 && time < 23000;
            if (!night) WAIT.clear();

            List<? extends Phantom> raiders = level.getEntities(EntityTypeTest.forClass(Phantom.class),
                    p -> p.hasCustomName() && p.getCustomName().getString().equals(RAIDER));

            for (ServerPlayer player : level.players()) {
                if (player.isCreative() || player.isSpectator()) continue;
                UUID id = player.getUUID();
                boolean base = isBase(level, player);
                int seconds = Math.max(0, Math.min(BASE_SECONDS,
                        UP.getOrDefault(id, 0) + (base ? 1 : -2)));
                UP.put(id, seconds);
                if (!night) continue;

                Integer wait = WAIT.get(id);
                if (wait == null) {
                    if (base && seconds >= BASE_SECONDS) {
                        raid(level, player, raiders.size());
                        WAIT.put(id, 60);
                    }
                    continue;
                }
                for (Phantom phantom : raiders) {
                    if (phantom.getTarget() == null) phantom.setTarget(player);
                }
                if (PressureAI.isBloodNight()) {
                    if (wait > 0) {
                        WAIT.put(id, wait - 1);
                    } else {
                        raid(level, player, raiders.size());
                        WAIT.put(id, 60);
                    }
                }
            }

            for (Phantom phantom : raiders) {
                ram(level, phantom);
                drop(phantom);
            }
        });
    }

    private static void raid(ServerLevel level, ServerPlayer player, int alive) {
        boolean blood = PressureAI.isBloodNight();
        player.sendSystemMessage(Component.literal(blood
                ? "§cДесант! Забирайся з бази!" : "§5З неба чути крила..."));

        String[] riders = {"creeper", "skeleton", "zombie", "zombie"};
        for (int i = 0; i < 4 && alive + i < 10; i++) {
            int x = player.getBlockX() + level.getRandom().nextInt(21) - 10;
            int z = player.getBlockZ() + level.getRandom().nextInt(21) - 10;
            String passenger = "";
            if (blood) {
                passenger = ",Passengers:[{id:\"minecraft:" + riders[i] + "\""
                        + (i == 1 ? ",equipment:{mainhand:{id:\"minecraft:bow\",count:1}}" : "")
                        + "}]";
            }
            run(level, "summon minecraft:phantom " + x + " " + (player.getBlockY() + 15) + " " + z
                    + " {CustomName:\"" + RAIDER + "\"" + passenger + "}");
        }

        long day = level.getOverworldClockTime() / 24000 + 1;
        double tntChance = 0.25 * Math.min(day, 50) / 50.0;
        if (blood && level.getRandom().nextDouble() < tntChance) {
            run(level, "summon minecraft:tnt " + player.getX() + " " + (player.getY() + 8)
                    + " " + player.getZ() + " {fuse:70}");
            player.sendSystemMessage(Component.literal("§cЗверху летить TNT!"));
        }
    }

    // скидає десант над гравцем або через 15 секунд
    private static void drop(Phantom phantom) {
        if (!(phantom.getTarget() instanceof ServerPlayer player) || phantom.getPassengers().isEmpty()) return;
        boolean above = Math.hypot(phantom.getX() - player.getX(), phantom.getZ() - player.getZ()) < 6
                && phantom.getY() > player.getY() + 2;
        if (!above && phantom.tickCount < 300) return;

        for (Entity rider : List.copyOf(phantom.getPassengers())) {
            rider.stopRiding();
            if (!above) rider.teleportTo(player.getX(), player.getY() + 6, player.getZ());
            if (rider instanceof Mob mob) {
                mob.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0));
                mob.setTarget(player);
            }
        }
    }

    private static void ram(ServerLevel level, Phantom phantom) {
        BlockPos at = phantom.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
            if (isWeak(level, pos)) {
                level.destroyBlock(pos.immutable(), true, phantom);
                return;
            }
        }
    }

    public static boolean isWeak(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        float hardness = state.getDestroySpeed(level, pos);
        return !state.isAir() && hardness >= 0 && hardness <= 3
                && level.getBlockEntity(pos) == null;
    }

    private static boolean isBase(ServerLevel level, ServerPlayer player) {
        int[] heights = new int[8];
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            heights[i] = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (int) (player.getX() + Math.cos(angle) * 32),
                    (int) (player.getZ() + Math.sin(angle) * 32));
        }
        java.util.Arrays.sort(heights);
        if (player.getY() - heights[3] < 30) return false;

        boolean bed = false;
        boolean chest = false;
        BlockPos at = player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-8, -4, -8), at.offset(8, 4, 8))) {
            Block block = level.getBlockState(pos).getBlock();
            if (block instanceof BedBlock) bed = true;
            if (block instanceof ChestBlock || block instanceof BarrelBlock) chest = true;
        }
        return bed && chest;
    }

    private static void run(ServerLevel level, String command) {
        var server = level.getServer();
        server.getCommands().performPrefixedCommand(
                server.createCommandSourceStack().withSuppressedOutput(), command);
    }
}