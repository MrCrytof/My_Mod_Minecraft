package name.modid;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class SpiderAI extends Goal {
    private final Spider spider;
    private BlockPos web;
    private int webTime;
    private int webCooldown;
    private int leapCooldown;

    public SpiderAI(Spider spider) {
        this.spider = spider;
    }

    @Override
    public boolean canUse() {
        LivingEntity target = spider.getTarget();
        return target != null && target.isAlive();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = spider.getTarget();
        if (target == null) return;
        if (webCooldown > 0) webCooldown--;
        if (leapCooldown > 0) leapCooldown--;
        if (web != null && --webTime <= 0) removeWeb();

        double distance = spider.distanceTo(target);

        // стрибок на випередження
        if (leapCooldown == 0 && distance > 4 && distance < 12
                && spider.onGround() && spider.hasLineOfSight(target)) {
            Vec3 future = target.position().add(target.getKnownMovement().scale(10));
            Vec3 d = future.subtract(spider.position());
            Vec3 flat = new Vec3(d.x, 0, d.z).normalize().scale(Math.min(distance * 0.12, 1.2));
            spider.setDeltaMovement(flat.x, 0.5, flat.z);
            leapCooldown = 60;
        }

        // павутина під ноги
        if (webCooldown == 0 && web == null && distance < 3) {
            Level level = spider.level();
            BlockPos pos = target.blockPosition();
            if (level.getBlockState(pos).isAir()) {
                level.setBlockAndUpdate(pos, Blocks.COBWEB.defaultBlockState());
                web = pos;
                webTime = 100;
                webCooldown = 200;
            }
        }
    }

    @Override
    public void stop() {
        removeWeb();
    }

    private void removeWeb() {
        if (web != null && spider.level().getBlockState(web).is(Blocks.COBWEB)) {
            spider.level().removeBlock(web, false);
        }
        web = null;
    }
}