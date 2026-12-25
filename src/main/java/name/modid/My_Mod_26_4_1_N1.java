package name.modid;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;

public class My_Mod_26_4_1_N1 implements ModInitializer {
	public static final String MOD_ID = "my_mod_26_4_1_n1";

	@Override
	public void onInitialize() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			// раз на 1,5 секунди
			if (level.getGameTime() % 30 != 0) return;
			if (level.getGameTime() % 30 != 0) return;

			for (Zombie zombie : level.getEntities(EntityTypeTest.forClass(Zombie.class), z -> true)) {
				breakBlocks(level, zombie);
			}
		});
	}

	private static void breakBlocks(ServerLevel level, Zombie zombie) {
		LivingEntity target = zombie.getTarget();
		if (target == null || zombie.distanceTo(target) < 2) return;
		// ламає, тільки коли вперся або не має куди йти
		if (!zombie.horizontalCollision && !zombie.getNavigation().isDone()) return;

		double dx = target.getX() - zombie.getX();
		double dz = target.getZ() - zombie.getZ();
		Direction dir = Math.abs(dx) > Math.abs(dz)
				? (dx > 0 ? Direction.EAST : Direction.WEST)
				: (dz > 0 ? Direction.SOUTH : Direction.NORTH);

		BlockPos front = zombie.blockPosition().relative(dir);
		// спочатку блок на рівні голови, потім біля ніг
		for (BlockPos pos : new BlockPos[]{front.above(), front}) {
			BlockState state = level.getBlockState(pos);
			float hardness = state.getDestroySpeed(level, pos);
			if (!state.getCollisionShape(level, pos).isEmpty() && hardness >= 0 && hardness <= 3) {
				level.destroyBlock(pos, true, zombie);
				return;
			}
		}
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}