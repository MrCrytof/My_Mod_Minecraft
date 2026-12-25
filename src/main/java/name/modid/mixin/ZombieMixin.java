package name.modid.mixin;

import name.modid.ZombieAI;

import name.modid.TeamAI;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Zombie.class)
public abstract class ZombieMixin extends Monster {
    protected ZombieMixin(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void addSmartGoal(CallbackInfo ci) {
        this.goalSelector.addGoal(1, new TeamAI.Surround((Zombie) (Object) this));
        this.goalSelector.addGoal(1, new ZombieAI((Zombie) (Object) this));
    }
}