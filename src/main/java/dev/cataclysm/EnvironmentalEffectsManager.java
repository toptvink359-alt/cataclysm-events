package dev.cataclysm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Газовые облака, временное загрязнение земли и затухающий огонь. */
public final class EnvironmentalEffectsManager {
    private static final int MAX_FIRES = 400;

    static void addGas(ServerLevel level, CataclysmData d, BlockPos center) {
        CataclysmData.Gas g = new CataclysmData.Gas();
        g.center = center;
        g.radius = 9;
        g.life = 20 * CataclysmConfig.CLOUD_SECONDS.get();
        for (int i = 0; i < 120; i++) {
            int x = center.getX() + level.random.nextInt(17) - 8;
            int z = center.getZ() + level.random.nextInt(17) - 8;
            BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
            BlockState s = level.getBlockState(pos);
            if (s.is(Blocks.GRASS_BLOCK) && !d.isProtected(pos) && CataclysmConfig.DESTROY.get()) {
                g.polluted.put(pos, s);
                level.setBlock(pos, Blocks.PODZOL.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        d.gas.add(g);
        d.setDirty();
    }

    static void ignite(ServerLevel level, CataclysmData d, BlockPos pos, int generation) {
        if (!CataclysmConfig.FIRE.get() || d.fires.size() >= MAX_FIRES || d.isProtected(pos) || !level.hasChunkAt(pos)) return;
        BlockState fire = CataclysmMod.SCORCH_FIRE.get().defaultBlockState();
        if (!level.getBlockState(pos).isAir() || !fire.canSurvive(level, pos)) return;
        level.setBlock(pos, fire, Block.UPDATE_CLIENTS);
        d.fires.put(pos.immutable(), new CataclysmData.Fire(200 + level.random.nextInt(400), generation));
        d.setDirty();
    }

    public static void tick(ServerLevel level, CataclysmData d) {
        long time = level.getGameTime();
        if (time % 10 == 0) tickGas(level, d);
        if (time % 20 == 0) tickFire(level, d);
    }

    private static void tickGas(ServerLevel level, CataclysmData d) {
        Iterator<CataclysmData.Gas> it = d.gas.iterator();
        while (it.hasNext()) {
            CataclysmData.Gas g = it.next();
            if (!level.hasChunkAt(g.center)) continue;
            g.age += 10;
            d.setDirty();
            if (g.age >= g.life || !CataclysmConfig.CLOUDS.get()) {
                g.polluted.forEach((pos, old) -> {
                    if (level.getBlockState(pos).is(Blocks.PODZOL)) level.setBlock(pos, old, Block.UPDATE_CLIENTS);
                });
                it.remove();
                continue;
            }
            double strength = Math.min(1.0, (g.life - g.age) / (20.0 * CataclysmConfig.CLOUD_FADE.get()));
            double r = g.radius * strength;
            Vec3 c = Vec3.atCenterOf(g.center);
            ExplosionManager.send(level, CataclysmMod.GAS.get(), c.add(0, 1.5, 0), (int) (40 * strength) + 4, r * 0.5, 0.01);
            if (!CataclysmConfig.HURT.get()) continue;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(g.center).inflate(r, 4, r))) {
                if (e.position().distanceTo(c) > r + 1 || d.isProtected(e.blockPosition())) continue;
                if (e instanceof net.minecraft.server.level.ServerPlayer p && CataclysmConfig.RADIATION.get()) {
                    SurvivalManager.expose(p); // игроки накапливают дозу постепенно
                    continue;
                }
                e.addEffect(new MobEffectInstance(CataclysmMod.CONTAMINATION.get(), 100));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60));
            }
        }
    }

    private static void tickFire(ServerLevel level, CataclysmData d) {
        List<Map.Entry<BlockPos, Integer>> spread = new ArrayList<>();
        Iterator<Map.Entry<BlockPos, CataclysmData.Fire>> it = d.fires.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            BlockPos pos = entry.getKey();
            CataclysmData.Fire f = entry.getValue();
            if (!level.hasChunkAt(pos)) continue;
            d.setDirty();
            if (!level.getBlockState(pos).is(CataclysmMod.SCORCH_FIRE.get())) {
                it.remove();
                continue;
            }
            f.life -= 20;
            if (f.life <= 0 || level.isRainingAt(pos)) {
                level.removeBlock(pos, false);
                it.remove();
            } else if (f.generation > 0 && level.random.nextInt(8) == 0) {
                Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(level.random);
                spread.add(Map.entry(pos.relative(dir).above(level.random.nextInt(3) - 1), f.generation - 1));
            }
        }
        spread.forEach(e -> ignite(level, d, e.getKey(), e.getValue()));
    }

    private EnvironmentalEffectsManager() {}
}
