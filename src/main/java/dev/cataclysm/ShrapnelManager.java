package dev.cataclysm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Осколки (полёт рисуется частицами, сущностью становится только застрявший в земле)
 * и периодическая очистка временных объектов мода.
 */
public final class ShrapnelManager {
    private static final String TAG = "CataclysmShard";

    /** @param intercepted обломки сбитого дрона: падают и внутри зоны ПВО, никого не раня */
    static void burst(ServerLevel level, CataclysmData d, Vec3 at, int count, boolean intercepted) {
        if (!CataclysmConfig.SHRAPNEL.get()) return;
        var random = level.random;
        double range = CataclysmConfig.SHRAPNEL_RANGE.get();
        float damage = CataclysmConfig.SHRAPNEL_DAMAGE.get().floatValue();
        int alive = shards(level).size();
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2, len = 2 + random.nextDouble() * range;
            double dx = Math.cos(angle), dz = Math.sin(angle);
            if (i < 40) { // count = 0: параметры задают направление полёта частицы
                for (ServerPlayer p : level.players()) {
                    level.sendParticles(p, ParticleTypes.CRIT, false, at.x, at.y + 0.5, at.z, 0,
                            dx, 0.2 + random.nextDouble() * 0.6, dz, len * 0.12);
                }
            }
            int x = (int) Math.floor(at.x + dx * len), z = (int) Math.floor(at.z + dz * len);
            if (!level.hasChunkAt(new BlockPos(x, (int) at.y, z))) continue;
            BlockPos land = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (intercepted ? d.isZone(land) : d.isProtected(land)) continue;
            if (!intercepted && damage > 0 && CataclysmConfig.HURT.get()) {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(land).inflate(0.7))) {
                    if (e.hurt(level.damageSources().generic(), damage)) d.casualty(e);
                }
            }
            if (CataclysmConfig.SHRAPNEL_DROP.get() && alive < CataclysmConfig.MAX_SHARDS.get()
                    && random.nextInt(100) < CataclysmConfig.SHRAPNEL_STAY.get()) {
                ItemEntity item = new ItemEntity(level, x + 0.5, land.getY() + 0.1, z + 0.5,
                        new ItemStack(CataclysmMod.SHRAPNEL.get()), 0, 0, 0);
                item.getPersistentData().putBoolean(TAG, true);
                item.lifespan = CataclysmConfig.SHARD_LIFETIME.get() * 20;
                item.setPickUpDelay(20);
                level.addFreshEntity(item);
                alive++;
            }
        }
    }

    private static List<ItemEntity> shards(ServerLevel level) {
        return new ArrayList<>(level.getEntities(EntityType.ITEM, e -> e.getPersistentData().getBoolean(TAG)));
    }

    public static void tick(ServerLevel level, CataclysmData d) {
        if (!CataclysmConfig.CLEANUP.get()
                || level.getGameTime() % (CataclysmConfig.CLEANUP_INTERVAL.get() * 20L) != 0) return;
        // только помеченные модом предметы: вещи и постройки игроков не трогаются
        List<ItemEntity> shards = shards(level);
        shards.sort(Comparator.comparingInt((ItemEntity e) -> e.getAge()).reversed());
        int extra = shards.size() - CataclysmConfig.MAX_SHARDS.get();
        int lifetime = CataclysmConfig.SHARD_LIFETIME.get() * 20;
        for (int i = 0; i < shards.size(); i++) {
            if (i < extra || shards.get(i).getAge() > lifetime) shards.get(i).discard();
        }
        level.getEntities(CataclysmMod.BOMB.get(), e -> e.tickCount > 400).forEach(e -> e.discard());
        level.getEntities(CataclysmMod.DRONE.get(), e -> e.tickCount > 700).forEach(e -> e.discard());
        while (d.smokes.size() > CataclysmConfig.MAX_TEMPORARY.get()) d.smokes.removeFirst();
    }

    /** Есть ли место для ещё одного летящего объекта. */
    static boolean roomForTemporary(ServerLevel level) {
        return level.getEntities(CataclysmMod.BOMB.get(), e -> true).size()
                + level.getEntities(CataclysmMod.DRONE.get(), e -> true).size() < CataclysmConfig.MAX_TEMPORARY.get();
    }

    private ShrapnelManager() {}
}
