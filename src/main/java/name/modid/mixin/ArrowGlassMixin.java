package name.modid.mixin;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractArrow.class)
public abstract class ArrowGlassMixin {
    @Inject(method = "onHitBlock", at = @At("HEAD"))
    private void breakGlass(BlockHitResult hit, CallbackInfo ci) {
        AbstractArrow arrow = (AbstractArrow) (Object) this;
        if (!(arrow.level() instanceof ServerLevel level)
                || !(arrow.getOwner() instanceof AbstractSkeleton)) return;

        if (arrow.getVehicle() == null
                && ((AbstractSkeleton) arrow.getOwner()).getVehicle()
                instanceof net.minecraft.world.entity.monster.Phantom
                && name.modid.AirRaidAI.isWeak(level, hit.getBlockPos())) {
            level.destroyBlock(hit.getBlockPos(), true);
            return;
        }

        BlockState state = level.getBlockState(hit.getBlockPos());
        if (state.is(net.minecraft.world.level.block.Blocks.TINTED_GLASS)) return;
        if (state.is(ConventionalBlockTags.GLASS_BLOCKS)
                || state.is(ConventionalBlockTags.GLASS_PANES)) {
            level.destroyBlock(hit.getBlockPos(), false);
        }
    }
}