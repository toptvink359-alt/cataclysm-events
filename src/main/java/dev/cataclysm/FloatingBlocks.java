package dev.cataclysm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;

/**
 * Убирает или роняет куски, потерявшие опору после взрыва. Проверяются только соседи
 * разрушенных блоков. Большой или выходящий за зону взрыва кусок считается опёртым.
 * Падение - это перенос блока вниз без создания сущностей.
 */
public final class FloatingBlocks {

    static final class Scan {
        final ExplosionManager.Job job;
        final ArrayDeque<BlockPos> seeds = new ArrayDeque<>();
        final Set<BlockPos> checked = new HashSet<>();

        Scan(ExplosionManager.Job job) {
            this.job = job;
            for (BlockPos p : job.destroyed) {
                for (Direction dir : Direction.values()) seeds.add(p.relative(dir));
            }
        }
    }

    public static void tick(ServerLevel level, CataclysmData d) {
        int mode = CataclysmConfig.FLOATING.get();
        if (mode == 0) {
            d.scans.clear();
            return;
        }
        if (d.scans.isEmpty()) return;
        Set<Block> excluded = ExplosionManager.excluded();
        int budget = CataclysmConfig.BLOCKS_PER_TICK.get() * 4;
        while (budget > 0 && !d.scans.isEmpty()) {
            Scan scan = d.scans.peek();
            BlockPos seed = scan.seeds.poll();
            if (seed == null) {
                d.scans.poll();
                continue;
            }
            budget--;
            if (scan.checked.contains(seed) || !solidPart(level, seed)) continue;
            List<BlockPos> piece = floatingPiece(level, d, scan, seed, excluded);
            budget -= scan.checked.size() / 50;
            if (piece == null) continue;
            budget -= piece.size() * 4;
            piece.sort(Comparator.comparingInt(BlockPos::getY));
            for (BlockPos p : piece) drop(level, d, p, mode == 2);
        }
    }

    private static boolean solidPart(ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos) || level.isOutsideBuildHeight(pos)) return false;
        BlockState s = level.getBlockState(pos);
        return !s.isAir() && !s.is(Blocks.WATER) && !s.is(Blocks.LAVA) && !s.is(CataclysmMod.SCORCH_FIRE.get());
    }

    /** @return блоки висящего куска или null, если у куска есть опора или его нельзя трогать */
    private static List<BlockPos> floatingPiece(ServerLevel level, CataclysmData d, Scan scan, BlockPos seed, Set<Block> excluded) {
        int limit = CataclysmConfig.FLOATING_LIMIT.get();
        BlockPos center = scan.job.center;
        int reach = (int) Math.ceil(scan.job.radius * 1.5) + 4;
        List<BlockPos> piece = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        open.add(seed);
        seen.add(seed);
        while (!open.isEmpty()) {
            BlockPos p = open.poll();
            BlockState s = level.getBlockState(p);
            boolean anchored = piece.size() >= limit
                    || Math.abs(p.getX() - center.getX()) > reach || Math.abs(p.getZ() - center.getZ()) > reach
                    || p.getY() < center.getY() - scan.job.radius - 2
                    || excluded.contains(s.getBlock()) || d.isProtected(p) || s.getDestroySpeed(level, p) < 0
                    || (s.hasBlockEntity() && CataclysmConfig.KEEP_CONTAINERS.get());
            if (anchored) {
                scan.checked.addAll(seen);
                return null;
            }
            piece.add(p);
            for (Direction dir : Direction.values()) {
                BlockPos next = p.relative(dir);
                if (seen.contains(next) || !solidPart(level, next)) continue;
                seen.add(next);
                open.add(next);
            }
        }
        scan.checked.addAll(seen);
        return piece;
    }

    private static void drop(ServerLevel level, CataclysmData d, BlockPos pos, boolean fall) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return;
        BlockState left = state.getFluidState().createLegacyBlock();
        level.setBlock(pos, left, ExplosionManager.FLAGS);
        d.record(pos, state, left, level.getGameTime());
        if (!fall || state.hasBlockEntity() || !state.isCollisionShapeFullBlock(level, pos)) return;
        BlockPos.MutableBlockPos landing = pos.mutable();
        while (landing.getY() > level.getMinBuildHeight() && level.getBlockState(landing.below()).isAir()) {
            landing.move(Direction.DOWN);
        }
        if (landing.equals(pos) || !level.getBlockState(landing).isAir() || d.isProtected(landing)) return;
        level.setBlock(landing, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        d.record(landing, Blocks.AIR.defaultBlockState(), state, level.getGameTime());
    }

    private FloatingBlocks() {}
}
