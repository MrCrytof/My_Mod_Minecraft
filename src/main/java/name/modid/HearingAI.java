package name.modid;

import java.util.HashMap;
import java.util.Map;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.entity.EntityTypeTest;

public class HearingAI {
    // куди моб іде перевірити
    private static final Map<Monster, Clue> CLUES = new HashMap<>();

    private record Clue(BlockPos pos, long until) {}

    public static void register() {
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
            if (level instanceof ServerLevel server) makeNoise(server, player, pos, 24);
        });

        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (level instanceof ServerLevel server) {
                // поставлене світло видно далеко
                int radius = isLight(player.getItemInHand(hand)) ? 32 : 12;
                makeNoise(server, player, hit.getBlockPos(), radius);
            }
            return InteractionResult.PASS;
        });

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level instanceof ServerLevel server) makeNoise(server, player, entity.blockPosition(), 16);
            return InteractionResult.PASS;
        });

        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            if (level.getGameTime() % 10 != 0) return;

            for (Player player : level.players()) {
                if (player.isSprinting()) makeNoise(level, player, player.blockPosition(), 16);
                if (isLight(player.getItemInHand(InteractionHand.MAIN_HAND))
                        || isLight(player.getItemInHand(InteractionHand.OFF_HAND))) {
                    makeNoise(level, player, player.blockPosition(), 24);
                }
            }

            // пам'ять і поклик
            for (Monster mob : level.getEntities(EntityTypeTest.forClass(Monster.class),
                    m -> m.getTarget() instanceof Player)) {
                if (!(mob.getTarget() instanceof Player player) || !mob.hasLineOfSight(player)) continue;
                BlockPos seen = player.blockPosition().immutable();
                CLUES.put(mob, new Clue(seen, level.getGameTime() + 400));
                call(level, seen, mob.blockPosition(), 20);
            }

            CLUES.entrySet().removeIf(entry -> {
                Monster mob = entry.getKey();
                if (mob.isRemoved()) return true;
                if (mob.level() != level) return false;

                Clue clue = entry.getValue();
                if (level.getGameTime() > clue.until()) return true;
                if (mob.getTarget() != null) return false;

                BlockPos pos = clue.pos();
                if (mob.blockPosition().closerThan(pos, 2)) {
                    // дійшов і обшукує навколо
                    pos = pos.offset(mob.getRandom().nextInt(13) - 6, 0,
                            mob.getRandom().nextInt(13) - 6);
                    entry.setValue(new Clue(pos, clue.until()));
                }
                mob.getNavigation().moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 1.1);
                return false;
            });
        });
    }

    private static boolean isLight(ItemStack stack) {
        return stack.getItem() instanceof BlockItem item
                && item.getBlock().defaultBlockState().getLightEmission() > 0;
    }

    private static void call(ServerLevel level, BlockPos clue, BlockPos from, int radius) {
        for (Monster mob : level.getEntities(EntityTypeTest.forClass(Monster.class),
                m -> m.getTarget() == null && m.blockPosition().closerThan(from, radius))) {
            CLUES.put(mob, new Clue(clue, level.getGameTime() + 300));
        }
    }

    private static void makeNoise(ServerLevel level, Player player, BlockPos pos, int radius) {
        if (RelicAI.has(player, "mask")) return;
        if (player.isShiftKeyDown() || player.isCreative() || player.isSpectator()) return;
        if (player.getHealth() < player.getMaxHealth() / 2) radius *= 2;
        call(level, pos.immutable(), pos, radius);
    }
}