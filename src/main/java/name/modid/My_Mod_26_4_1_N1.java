package name.modid;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;

public class My_Mod_26_4_1_N1 implements ModInitializer {
	public static final String MOD_ID = "my_mod_26_4_1_n1";

	@Override
	public void onInitialize() {
		SkeletonAI.register();
		HearingAI.register();
		TeamAI.register();
		PressureAI.register();
		ProgressionAI.register();
		AirRaidAI.register();
		RewardAI.register();
		EliteLook.register();
		BossAI.register();
		RelicAI.register();
		Relics.register();
		RelicSlot.register();

	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}