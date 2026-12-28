package dev.cataclysm;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.util.*;

/**
 * Восстанавливает только то, что разрушил мод, и только если блок
 * с тех пор никто не менял.
 */
public final class RestorationManager {

    public static void tick(ServerLevel level, CataclysmData d) {
        if (d.phase != CataclysmData.Phase.IDLE || !d.blasts.isEmpty()) return;
        if (!d.repairs.isEmpty()) {
            if (level.getGameTime() % CataclysmConfig.RESTORE_TICKS.get() == 0) repairNext(level, d);
            return;
        }
        if (!CataclysmConfig.RESTORE.get() || level.players().isEmpty()) return;
        if (++d.restoreTimer >= CataclysmConfig.RESTORE_INTERVAL.get() * 20) {
            d.restoreTimer = 0;
            start(level, d, CataclysmConfig.RESTORE_DELAY.get() * 20L);
        }
        d.setDirty();
    }

    /** @return сколько блоков поставлено в очередь */
    public static int start(ServerLevel level, CataclysmData d, long minAge) {
        if (d.phase != CataclysmData.Phase.IDLE || !d.repairs.isEmpty()) return 0;
        long now = level.getGameTime();
        List<BlockPos> ready = new ArrayList<>();
        for (var e : d.damage.entrySet()) {
            if (now - e.getValue().time() >= minAge && level.hasChunkAt(e.getKey())) ready.add(e.getKey());
        }
        if (ready.isEmpty()) return 0;
        BlockPos center = ready.get(level.random.nextInt(ready.size()));
        int r = CataclysmConfig.RESTORE_RADIUS.get();
        List<BlockPos> area = new ArrayList<>();
        for (BlockPos p : ready) {
            if (Math.abs(p.getX() - center.getX()) <= r && Math.abs(p.getZ() - center.getZ()) <= r) area.add(p);
        }
        // снизу вверх: сначала опоры, потом стены и крыши
        area.sort(Comparator.<BlockPos>comparingInt(BlockPos::getY).thenComparingDouble(p -> p.distSqr(center)));
        d.repairs.addAll(area.subList(0, Math.min(area.size(), CataclysmConfig.RESTORE_LIMIT.get())));
        ConstructionCrews.begin(level, center);
        BombardmentManager.broadcast(level, Component.translatable("cataclysm.restore.start")
                .withStyle(ChatFormatting.GREEN));
        return d.repairs.size();
    }

    private static void repairNext(ServerLevel level, CataclysmData d) {
        BlockPos pos = d.repairs.poll();
        CataclysmData.Damage dmg = d.damage.get(pos);
        if (dmg == null || !level.hasChunkAt(pos)) return;
        BlockState now = level.getBlockState(pos);
        boolean ourFire = dmg.after().isAir() && now.is(CataclysmMod.SCORCH_FIRE.get());
        if (now != dmg.after() && !ourFire) {
            d.forget(pos); // блок изменил игрок или мир - не трогаем
        } else {
            BlockState before = dmg.before();
            // не замуровываем живых существ: попробуем в другой раз
            if (!level.isUnobstructed(before, pos, CollisionContext.empty())) return;
            level.setBlock(pos, before, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            d.fires.remove(pos);
            d.forget(pos);
            Vec3 c = Vec3.atCenterOf(pos);
            ExplosionManager.send(level, CataclysmMod.REPAIR.get(), c, 6, 0.5, 0.02);
            ExplosionManager.send(level, ParticleTypes.HAPPY_VILLAGER, c, 2, 0.5, 0);
            if (level.random.nextInt(3) == 0) {
                level.playSound(null, pos, CataclysmMod.CHIME.get(), SoundSource.BLOCKS,
                        (float) (0.8 * CataclysmConfig.VOLUME.get()), 0.8f + level.random.nextFloat() * 0.5f);
            }
        }
        if (d.repairs.isEmpty()) {
            BombardmentManager.broadcast(level, Component.translatable("cataclysm.restore.done").withStyle(ChatFormatting.GREEN));
        }
    }

    private RestorationManager() {}
}
