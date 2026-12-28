package dev.cataclysm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Path;

import java.util.EnumSet;

/** Во время тревоги уйти под крышу и ждать отбоя. Поиск не чаще раза в 10 секунд. */
class ShelterGoal extends Goal {
    private final PathfinderMob mob;
    private BlockPos shelter;
    private int nextSearch, repath;

    ShelterGoal(PathfinderMob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
    }

    private boolean alarm() {
        return CataclysmConfig.NPC_SHELTER.get() && mob.level() instanceof ServerLevel level
                && CataclysmData.get(level).phase != CataclysmData.Phase.IDLE;
    }

    @Override
    public boolean canUse() {
        if (!alarm() || mob.tickCount < nextSearch) return false;
        if (shelter == null || !roofed(shelter)) shelter = search();
        if (shelter == null) {
            nextSearch = mob.tickCount + 200; // зданий рядом нет: ведём себя как обычно
            return false;
        }
        return true;
    }

    @Override
    public boolean canContinueToUse() { return shelter != null && alarm(); }

    @Override
    public void stop() {
        shelter = null;
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (shelter.closerToCenterThan(mob.position(), 1.8)) {
            mob.getNavigation().stop();
        } else if (--repath <= 0) {
            repath = 20;
            mob.getNavigation().moveTo(shelter.getX() + 0.5, shelter.getY(), shelter.getZ() + 0.5, 1.2);
        }
    }

    /** Крыша не выше 10 блоков и твёрдый пол: дом, а не глубокая пещера. */
    private boolean roofed(BlockPos pos) {
        var level = mob.level();
        if (!level.hasChunkAt(pos) || level.canSeeSky(pos)) return false;
        if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) return false;
        if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) return false;
        int roof = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) - pos.getY();
        return roof >= 2 && roof <= 10;
    }

    private boolean reachable(BlockPos pos) {
        Path path = mob.getNavigation().createPath(pos, 1);
        return path != null && path.canReach();
    }

    private BlockPos search() {
        if (mob.hasRestriction()) { // свой дом в первую очередь: клетка рядом с кроватью
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos p = mob.getRestrictCenter().relative(dir);
                if (roofed(p) && reachable(p)) return p;
            }
        }
        var random = mob.getRandom();
        BlockPos best = null;
        int paths = 0;
        for (int i = 0; i < 80 && paths < 6; i++) {
            BlockPos p = mob.blockPosition().offset(random.nextInt(33) - 16, random.nextInt(7) - 3, random.nextInt(33) - 16);
            if (!roofed(p) || (best != null && p.distSqr(mob.blockPosition()) >= best.distSqr(mob.blockPosition()))) continue;
            paths++; // построение пути - самая дорогая часть, ограничиваем
            if (reachable(p)) best = p;
        }
        return best;
    }
}
