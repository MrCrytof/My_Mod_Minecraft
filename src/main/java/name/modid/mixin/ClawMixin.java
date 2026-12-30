package name.modid.mixin;

import name.modid.RelicAI;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class ClawMixin {
    @Inject(method = "onClimbable", at = @At("RETURN"), cancellable = true)
    private void climbWalls(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Player player && player.horizontalCollision
                && RelicAI.has(player, "claw")) {
            cir.setReturnValue(true);
        }
    }
}