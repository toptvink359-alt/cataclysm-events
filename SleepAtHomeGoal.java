package dev.cataclysm;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.EnumSet;

/** Ночью идёт к своей кровати и спит, утром встаёт. */
class SleepAtHomeGoal extends Goal {
    private final PathfinderMob mob;
    private int repath;

    SleepAtHomeGoal(PathfinderMob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    private boolean shouldSleep() {
        if (!mob.level().isNight() || mob.getTarget() != null || mob.hurtTime > 0 || !mob.hasRestriction()) return false;
        BlockPos home = mob.getRestrictCenter();
        if (!mob.level().hasChunkAt(home)) return false;
        BlockState s = mob.level().getBlockState(home);
        return s.getBlock() instanceof BedBlock && (mob.isSleeping() || !s.getValue(BedBlock.OCCUPIED));
    }

    @Override
    public boolean canUse() { return shouldSleep(); }

    @Override
    public boolean canContinueToUse() { return shouldSleep(); }

    @Override
    public void tick() {
        if (mob.isSleeping()) return;
        BlockPos home = mob.getRestrictCenter();
        if (home.closerToCenterThan(mob.position(), 2.2)) {
            mob.getNavigation().stop();
            mob.startSleeping(home);
        } else if (--repath <= 0) {
            repath = 40;
            mob.getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 0.8);
        }
    }

    @Override
    public void stop() {
        if (mob.isSleeping()) mob.stopSleeping();
        mob.getNavigation().stop();
    }
}
