package dev.cataclysm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/**
 * Бригады строителей. Время считается по игровому времени мира, поэтому таймер переживает перезапуск.
 * expires == -1: идут работы. Очередь ремонта опустела - начинается отсчёт.
 */
public final class ConstructionCrews extends SavedData {
    private static final class Crew {
        BlockPos center;
        long expires = -1, started;
        boolean spawned;
    }

    private final Map<UUID, Crew> crews = new LinkedHashMap<>();

    private static ConstructionCrews get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage()
                .computeIfAbsent(ConstructionCrews::load, ConstructionCrews::new, "cataclysm_crews");
    }

    static boolean active(ServerLevel level, UUID id) {
        if (id == null || !CataclysmConfig.BUILDERS.get()) return false;
        Crew c = get(level).crews.get(id);
        return c != null && (c.expires < 0 || level.getGameTime() < c.expires);
    }

    /** Началось восстановление. Соседняя бригада переиспользуется, чтобы не плодить дубли. */
    static void begin(ServerLevel level, BlockPos center) {
        if (!CataclysmConfig.BUILDERS.get()) return;
        ConstructionCrews data = get(level);
        Crew crew = null;
        for (Crew c : data.crews.values()) if (c.center.distSqr(center) <= 48 * 48) crew = c;
        if (crew == null) {
            crew = new Crew();
            crew.center = center.immutable();
            data.crews.put(UUID.randomUUID(), crew);
        }
        crew.expires = -1;
        crew.started = level.getGameTime();
        data.setDirty();
    }

    public static void tick(ServerLevel level, CataclysmData d) {
        if (level.getGameTime() % 20 != 0) return;
        ConstructionCrews data = get(level);
        if (data.crews.isEmpty()) return;
        long now = level.getGameTime();
        Iterator<Map.Entry<UUID, Crew>> it = data.crews.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            Crew c = entry.getValue();
            if (!CataclysmConfig.BUILDERS.get() || (c.expires >= 0 && now >= c.expires)) {
                UUID id = entry.getKey();
                level.getEntities(CataclysmMod.BUILDER.get(), b -> b.belongsTo(id)).forEach(Builder::discard);
                it.remove();
                data.setDirty();
                continue;
            }
            if (c.expires < 0 && (d.repairs.isEmpty()
                    || now - c.started > CataclysmConfig.BUILDER_MAX_WORK.get() * 1200L)) {
                c.expires = now + CataclysmConfig.BUILDER_LINGER.get() * 20L;
                data.setDirty();
            }
            if (!c.spawned && level.isPositionEntityTicking(c.center)) {
                c.spawned = spawn(level, entry.getKey(), c.center) > 0;
                data.setDirty();
            }
        }
    }

    private static int spawn(ServerLevel level, UUID id, BlockPos center) {
        int wanted = CataclysmConfig.BUILDER_COUNT.get(), radius = CataclysmConfig.BUILDER_RADIUS.get(), done = 0;
        var type = CataclysmMod.BUILDER.get();
        for (int attempt = 0; attempt < wanted * 15 && done < wanted; attempt++) {
            int x = center.getX() + level.random.nextInt(radius * 2 + 1) - radius;
            int z = center.getZ() + level.random.nextInt(radius * 2 + 1) - radius;
            BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (!level.isPositionEntityTicking(pos)
                    || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                    || !level.noCollision(type.getAABB(x + 0.5, pos.getY(), z + 0.5))) continue;
            Builder b = type.spawn(level, pos, MobSpawnType.EVENT);
            if (b == null) continue;
            b.assign(id);
            b.restrictTo(pos, 8);
            done++;
        }
        return done;
    }

    private static ConstructionCrews load(CompoundTag tag) {
        ConstructionCrews data = new ConstructionCrews();
        for (Tag t : tag.getList("crews", Tag.TAG_COMPOUND)) {
            CompoundTag n = (CompoundTag) t;
            Crew c = new Crew();
            c.center = BlockPos.of(n.getLong("center"));
            c.expires = n.getLong("expires");
            c.started = n.getLong("started");
            c.spawned = n.getBoolean("spawned");
            data.crews.put(n.getUUID("id"), c);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        crews.forEach((id, c) -> {
            CompoundTag n = new CompoundTag();
            n.putUUID("id", id);
            n.putLong("center", c.center.asLong());
            n.putLong("expires", c.expires);
            n.putLong("started", c.started);
            n.putBoolean("spawned", c.spawned);
            list.add(n);
        });
        tag.put("crews", list);
        return tag;
    }
}
