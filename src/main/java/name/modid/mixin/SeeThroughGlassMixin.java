package name.modid.mixin;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class SeeThroughGlassMixin {
    @Inject(method = "hasLineOfSight(Lnet/minecraft/world/entity/Entity;)Z",
            at = @At("RETURN"), cancellable = true)
    private void seeThroughGlass(Entity target, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (cir.getReturnValue() || !(self instanceof Monster) || self.level() != target.level()) return;

        Vec3 from = self.getEyePosition();
        Vec3 line = target.getEyePosition().subtract(from);
        if (line.length() > 48) return;

        int steps = (int) (line.length() * 5) + 1;
        for (int i = 1; i < steps; i++) {
            BlockPos pos = BlockPos.containing(from.add(line.scale((double) i / steps)));
            BlockState state = self.level().getBlockState(pos);
            if (state.getCollisionShape(self.level(), pos).isEmpty()) continue;
            if (state.is(net.minecraft.world.level.block.Blocks.TINTED_GLASS)) return;
            if (state.is(ConventionalBlockTags.GLASS_BLOCKS)
                    || state.is(ConventionalBlockTags.GLASS_PANES)) continue;
            return; // тут справжня стіна
        }
        cir.setReturnValue(true);
    }
}