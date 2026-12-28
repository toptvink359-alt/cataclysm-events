package dev.cataclysm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/** Сохраняемое состояние мода для верхнего мира. */
public class CataclysmData extends SavedData {
    public static final int MAX_RECORDS = 100_000;

    public enum Phase { IDLE, WARNING, ACTIVE }

    public record Damage(BlockState before, BlockState after, long time) {}

    public static class Gas {
        BlockPos center;
        int radius, age, life;
        final Map<BlockPos, BlockState> polluted = new HashMap<>();
    }

    public static class Fire {
        int life, generation;
        Fire(int life, int generation) { this.life = life; this.generation = generation; }
    }

    public static class District {
        int hits, damage;
        long lastHit;
    }

    public static class Smoke {
        final BlockPos pos;
        int life = 200;
        Smoke(BlockPos pos) { this.pos = pos; }
    }

    public record Zone(BlockPos center, int radius) {
        boolean contains(BlockPos p) {
            long dx = p.getX() - center.getX(), dz = p.getZ() - center.getZ();
            return dx * dx + dz * dz <= (long) radius * radius;
        }
    }

    // сохраняется
    Phase phase = Phase.IDLE;
    BombType type = BombType.ARTILLERY;
    BlockPos target = BlockPos.ZERO;
    int timer, shellsLeft, nextEvent = -1, restoreTimer;
    boolean paused;
    int repeatsLeft;
    UUID targetPlayer;
    final Map<Long, District> districts = new HashMap<>();
    final LinkedHashMap<BlockPos, Damage> damage = new LinkedHashMap<>();
    final List<Gas> gas = new ArrayList<>();
    final Map<BlockPos, Fire> fires = new HashMap<>();
    final Map<String, Zone> zones = new LinkedHashMap<>();

    // только на время работы сервера
    final ArrayDeque<ExplosionManager.Job> blasts = new ArrayDeque<>();
    final ArrayDeque<BlockPos> repairs = new ArrayDeque<>();
    final ArrayDeque<FloatingBlocks.Scan> scans = new ArrayDeque<>();
    final ArrayDeque<Smoke> smokes = new ArrayDeque<>();
    final Set<BlockPos> batteries = new HashSet<>();
    final ArrayDeque<UUID> recentTargets = new ArrayDeque<>();
    long lastDistrict = Long.MIN_VALUE;

    // итоги последней бомбардировки (сохраняются)
    final Set<UUID> casualties = new HashSet<>();
    int eventDestroyed, reportTimer;

    /** Пострадавшим считается человек (игрок, NPC, житель); каждый только один раз. */
    void casualty(net.minecraft.world.entity.LivingEntity e) {
        if (e instanceof net.minecraft.world.entity.player.Player || e instanceof AidWorker || e instanceof Marauder
                || e instanceof Builder || e instanceof net.minecraft.world.entity.npc.AbstractVillager) {
            if (casualties.add(e.getUUID())) setDirty();
        }
    }

    static long districtKey(BlockPos pos) {
        int size = CataclysmConfig.DISTRICT_SIZE.get();
        return net.minecraft.world.level.ChunkPos.asLong(Math.floorDiv(pos.getX(), size), Math.floorDiv(pos.getZ(), size));
    }

    public static CataclysmData get(ServerLevel level) {
        ServerLevel over = level.getServer().overworld();
        HolderGetter<Block> blocks = over.holderLookup(Registries.BLOCK);
        return over.getDataStorage().computeIfAbsent(tag -> load(tag, blocks), CataclysmData::new, "cataclysm_events");
    }

    public void record(BlockPos pos, BlockState before, BlockState after, long time) {
        Damage old = damage.remove(pos);
        if (old == null) districts.computeIfAbsent(districtKey(pos), k -> new District()).damage++;
        damage.put(pos.immutable(), new Damage(old != null ? old.before() : before, after, time));
        if (damage.size() > MAX_RECORDS) {
            Iterator<BlockPos> it = damage.keySet().iterator();
            it.next();
            it.remove();
        }
        setDirty();
    }

    public void forget(BlockPos pos) {
        if (damage.remove(pos) != null) {
            District district = districts.get(districtKey(pos));
            if (district != null && district.damage > 0) district.damage--;
            setDirty();
        }
    }

    /** Защищено ли место от ударов: ручная зона или ПВО. */
    public boolean isProtected(BlockPos pos) {
        return isZone(pos) || isDefendedByAir(pos);
    }

    public boolean isDefendedByAir(BlockPos pos) {
        if (batteries.isEmpty() || !CataclysmConfig.AIR_DEFENSE.get()) return false;
        long radius = CataclysmConfig.AIR_RADIUS.get();
        for (BlockPos b : batteries) {
            long dx = pos.getX() - b.getX(), dz = pos.getZ() - b.getZ();
            if (dx * dx + dz * dz <= radius * radius) return true;
        }
        return false;
    }

    public boolean isZone(BlockPos pos) {
        for (Zone z : zones.values()) if (z.contains(pos)) return true;
        return false;
    }

    private static CataclysmData load(CompoundTag tag, HolderGetter<Block> blocks) {
        CataclysmData d = new CataclysmData();
        d.phase = Phase.values()[Math.floorMod(tag.getInt("phase"), Phase.values().length)];
        d.type = BombType.byOrdinal(tag.getInt("type"));
        d.target = BlockPos.of(tag.getLong("target"));
        d.timer = tag.getInt("timer");
        d.shellsLeft = tag.getInt("shells");
        d.nextEvent = tag.getInt("next");
        d.restoreTimer = tag.getInt("restoreTimer");
        d.paused = tag.getBoolean("paused");
        d.repeatsLeft = tag.getInt("repeats");
        d.eventDestroyed = tag.getInt("eventDestroyed");
        d.reportTimer = tag.getInt("reportTimer");
        for (Tag t : tag.getList("casualties", Tag.TAG_INT_ARRAY)) d.casualties.add(NbtUtils.loadUUID(t));
        for (long packed : tag.getLongArray("batteries")) d.batteries.add(BlockPos.of(packed));
        if (tag.hasUUID("targetPlayer")) d.targetPlayer = tag.getUUID("targetPlayer");
        for (Tag t : tag.getList("districts", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            District district = new District();
            district.hits = c.getInt("hits");
            district.damage = c.getInt("damage");
            district.lastHit = c.getLong("last");
            d.districts.put(c.getLong("key"), district);
        }
        for (Tag t : tag.getList("damage", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            d.damage.put(BlockPos.of(c.getLong("p")), new Damage(
                    NbtUtils.readBlockState(blocks, c.getCompound("b")),
                    NbtUtils.readBlockState(blocks, c.getCompound("a")), c.getLong("t")));
        }
        for (Tag t : tag.getList("gas", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            Gas g = new Gas();
            g.center = BlockPos.of(c.getLong("p"));
            g.radius = c.getInt("r");
            g.age = c.getInt("age");
            g.life = c.getInt("life");
            for (Tag u : c.getList("polluted", Tag.TAG_COMPOUND)) {
                CompoundTag pc = (CompoundTag) u;
                g.polluted.put(BlockPos.of(pc.getLong("p")), NbtUtils.readBlockState(blocks, pc.getCompound("s")));
            }
            d.gas.add(g);
        }
        for (Tag t : tag.getList("fires", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            d.fires.put(BlockPos.of(c.getLong("p")), new Fire(c.getInt("life"), c.getInt("gen")));
        }
        for (Tag t : tag.getList("zones", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            d.zones.put(c.getString("name"), new Zone(BlockPos.of(c.getLong("p")), c.getInt("r")));
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("phase", phase.ordinal());
        tag.putInt("type", type.ordinal());
        tag.putLong("target", target.asLong());
        tag.putInt("timer", timer);
        tag.putInt("shells", shellsLeft);
        tag.putInt("next", nextEvent);
        tag.putInt("restoreTimer", restoreTimer);
        tag.putBoolean("paused", paused);
        tag.putInt("repeats", repeatsLeft);
        tag.putInt("eventDestroyed", eventDestroyed);
        tag.putInt("reportTimer", reportTimer);
        ListTag hurt = new ListTag();
        casualties.forEach(id -> hurt.add(NbtUtils.createUUID(id)));
        tag.put("casualties", hurt);
        tag.putLongArray("batteries", batteries.stream().mapToLong(BlockPos::asLong).toArray());
        if (targetPlayer != null) tag.putUUID("targetPlayer", targetPlayer);
        ListTag districtList = new ListTag();
        districts.forEach((key, district) -> {
            CompoundTag c = new CompoundTag();
            c.putLong("key", key);
            c.putInt("hits", district.hits);
            c.putInt("damage", district.damage);
            c.putLong("last", district.lastHit);
            districtList.add(c);
        });
        tag.put("districts", districtList);
        ListTag dl = new ListTag();
        damage.forEach((p, v) -> {
            CompoundTag c = new CompoundTag();
            c.putLong("p", p.asLong());
            c.put("b", NbtUtils.writeBlockState(v.before()));
            c.put("a", NbtUtils.writeBlockState(v.after()));
            c.putLong("t", v.time());
            dl.add(c);
        });
        tag.put("damage", dl);
        ListTag gl = new ListTag();
        for (Gas g : gas) {
            CompoundTag c = new CompoundTag();
            c.putLong("p", g.center.asLong());
            c.putInt("r", g.radius);
            c.putInt("age", g.age);
            c.putInt("life", g.life);
            ListTag pl = new ListTag();
            g.polluted.forEach((p, s) -> {
                CompoundTag pc = new CompoundTag();
                pc.putLong("p", p.asLong());
                pc.put("s", NbtUtils.writeBlockState(s));
                pl.add(pc);
            });
            c.put("polluted", pl);
            gl.add(c);
        }
        tag.put("gas", gl);
        ListTag fl = new ListTag();
        fires.forEach((p, f) -> {
            CompoundTag c = new CompoundTag();
            c.putLong("p", p.asLong());
            c.putInt("life", f.life);
            c.putInt("gen", f.generation);
            fl.add(c);
        });
        tag.put("fires", fl);
        ListTag zl = new ListTag();
        zones.forEach((name, z) -> {
            CompoundTag c = new CompoundTag();
            c.putString("name", name);
            c.putLong("p", z.center().asLong());
            c.putInt("r", z.radius());
            zl.add(c);
        });
        tag.put("zones", zl);
        return tag;
    }
}
