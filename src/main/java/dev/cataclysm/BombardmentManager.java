package dev.cataclysm;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Расписание, воздушная тревога и запуск снарядов. Работает только на сервере. */
public final class BombardmentManager {

    public static void tick(ServerLevel level, CataclysmData d) {
        switch (d.phase) {
            case IDLE -> tickIdle(level, d);
            case WARNING -> tickWarning(level, d);
            case ACTIVE -> tickActive(level, d);
        }
    }

    private static void tickIdle(ServerLevel level, CataclysmData d) {
        if (!CataclysmConfig.AUTO.get() || d.paused || level.players().isEmpty()) return;
        if (d.nextEvent < 0) schedule(level, d);
        d.setDirty();
        if (--d.nextEvent <= 0 && !start(level, d, null)) d.nextEvent = 200;
    }

    private static void schedule(ServerLevel level, CataclysmData d) {
        int a = CataclysmConfig.MIN_INTERVAL.get(), b = CataclysmConfig.MAX_INTERVAL.get();
        int min = Math.min(a, b), max = Math.max(a, b);
        d.nextEvent = (min + level.random.nextInt(max - min + 1)) * 20;
    }

    /** @param forced тип события или null для случайного */
    public static boolean start(ServerLevel level, CataclysmData d, BombType forced) {
        return begin(level, d, forced, null);
    }

    /** Удар по указанной точке (сигнальная ракетница). Защищённые ПВО места не принимаются. */
    public static boolean startAt(ServerLevel level, CataclysmData d, BombType type, BlockPos at) {
        if (d.isProtected(at) || !level.isPositionEntityTicking(at)) return false;
        return begin(level, d, type, at);
    }

    private static boolean begin(ServerLevel level, CataclysmData d, BombType forced, BlockPos fixed) {
        if (d.phase != CataclysmData.Phase.IDLE || level.players().isEmpty()) return false;
        BombType type = forced != null ? forced : pick(level.random);
        if (fixed != null) d.targetPlayer = null;
        BlockPos target = fixed != null ? fixed : chooseTarget(level, d);
        if (type == null || target == null) return false;
        d.type = type;
        d.target = target;
        d.repeatsLeft = level.random.nextInt(100) < CataclysmConfig.REPEAT_CHANCE.get() ? CataclysmConfig.REPEAT_COUNT.get() : 0;
        long key = CataclysmData.districtKey(target);
        CataclysmData.District district = d.districts.computeIfAbsent(key, k -> new CataclysmData.District());
        district.hits++;
        district.lastHit = level.getGameTime();
        d.lastDistrict = key;
        if (d.reportTimer > 0) report(level, d); // итоги прошлого удара до сброса счётчиков
        d.casualties.clear();
        d.eventDestroyed = 0;
        d.phase = CataclysmData.Phase.WARNING;
        d.timer = CataclysmConfig.WARNING_SECONDS.get() * 20;
        if (type == BombType.HEAVY) d.timer += 200;
        d.repairs.clear();
        d.setDirty();
        broadcast(level, Component.translatable("cataclysm.warn." + type.id())
                .withStyle(type.format));
        Network.warning(level, d, true);
        return true;
    }

    private static BombType pick(RandomSource random) {
        List<BombType> pool = new ArrayList<>();
        int total = 0;
        for (BombType t : BombType.values()) {
            if (t.enabled() && t.weight() > 0) {
                pool.add(t);
                total += t.weight();
            }
        }
        if (total <= 0) return null;
        int roll = random.nextInt(total);
        for (BombType t : pool) {
            roll -= t.weight();
            if (roll < 0) return t;
        }
        return null;
    }

    /** Выбор цели: игрок или район. Недавно поражённые и сильно разрушенные районы выбираются реже. */
    private static BlockPos chooseTarget(ServerLevel level, CataclysmData d) {
        d.targetPlayer = null;
        List<ServerPlayer> players = level.players().stream()
                .filter(p -> !p.isSpectator() && !d.isProtected(p.blockPosition())).toList();
        if (players.isEmpty()) return null;
        if (level.random.nextInt(100) < CataclysmConfig.PLAYER_EVENT.get()) {
            // недавно выбранных игроков пропускаем
            List<ServerPlayer> fresh = players.stream().filter(p -> !d.recentTargets.contains(p.getUUID())).toList();
            List<ServerPlayer> pool = fresh.isEmpty() ? players : fresh;
            ServerPlayer p = pool.get(level.random.nextInt(pool.size()));
            d.targetPlayer = p.getUUID();
            d.recentTargets.addLast(p.getUUID());
            while (d.recentTargets.size() > Math.max(1, players.size() / 2)) d.recentTargets.removeFirst();
            return p.blockPosition();
        }
        long now = level.getGameTime();
        long cooldown = CataclysmConfig.DISTRICT_COOLDOWN.get() * 20L;
        d.districts.values().removeIf(v -> v.damage <= 0 && now - v.lastHit > cooldown * 4);
        int dist = CataclysmConfig.TARGET_DISTANCE.get();
        List<BlockPos> candidates = new ArrayList<>();
        List<Double> weights = new ArrayList<>();
        double total = 0;
        for (int i = 0; i < 24; i++) {
            ServerPlayer p = players.get(level.random.nextInt(players.size()));
            int x = p.getBlockX() + level.random.nextInt(dist * 2 + 1) - dist;
            int z = p.getBlockZ() + level.random.nextInt(dist * 2 + 1) - dist;
            BlockPos probe = new BlockPos(x, p.getBlockY(), z);
            if (!level.isPositionEntityTicking(probe) || d.isProtected(probe)) continue;
            double weight = 1;
            long key = CataclysmData.districtKey(probe);
            CataclysmData.District v = d.districts.get(key);
            if (CataclysmConfig.QUEUE.get()) {
                if (v != null) {
                    if (now - v.lastHit < cooldown) weight *= CataclysmConfig.DISTRICT_PRIORITY.get() / 100.0;
                    weight /= 1 + v.hits * 0.25 + v.damage / 2000.0;
                }
                if (key == d.lastDistrict) weight *= 0.05;
            }
            weight = Math.max(weight, 0.001);
            candidates.add(new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z));
            weights.add(weight);
            total += weight;
        }
        double roll = level.random.nextDouble() * total;
        for (int i = 0; i < candidates.size(); i++) {
            roll -= weights.get(i);
            if (roll <= 0) return candidates.get(i);
        }
        return candidates.isEmpty() ? null : candidates.get(candidates.size() - 1);
    }

    private static void tickWarning(ServerLevel level, CataclysmData d) {
        d.setDirty();
        if (--d.timer <= 0) {
            d.phase = CataclysmData.Phase.ACTIVE;
            d.shellsLeft = shells(d.type);
            d.timer = 0;
            Network.warning(level, d, false);
        } else if (d.timer % 20 == 0) {
            Network.warning(level, d, false);
        }
    }

    private static void tickActive(ServerLevel level, CataclysmData d) {
        d.setDirty();
        if (d.shellsLeft > 0) {
            if (--d.timer <= 0) {
                launch(level, d);
                d.shellsLeft--;
                d.timer = d.type == BombType.DRONE || d.type == BombType.NUCLEAR ? 40 + level.random.nextInt(40)
                        : 8 + level.random.nextInt(d.type == BombType.HEAVY ? 50 : 24);
                if (d.shellsLeft == 0) d.timer = 100;
            }
        } else if (--d.timer <= 0) {
            if (d.repeatsLeft > 0) {
                d.repeatsLeft--;
                d.shellsLeft = shells(d.type);
                d.timer = CataclysmConfig.REPEAT_PAUSE.get() * 20;
                broadcast(level, Component.translatable("cataclysm.repeat")
                        .withStyle(d.type.format));
                return;
            }
            finish(level, d);
        }
    }

    private static int shells(BombType type) {
        int base = switch (type) {
            case HEAVY -> Math.max(1, CataclysmConfig.SHELLS.get() / 3);
            case NUCLEAR -> CataclysmConfig.NUCLEAR_SHELLS.get();
            case DRONE -> CataclysmConfig.DRONE_COUNT.get();
            default -> CataclysmConfig.SHELLS.get();
        };
        return Math.max(1, (int) Math.round(base * AttackTuning.of(type, AttackTuning.Tune.INTENSITY)));
    }

    private static void launchDrone(ServerLevel level, CataclysmData d) {
        ServerPlayer victim = d.targetPlayer == null ? null : level.getServer().getPlayerList().getPlayer(d.targetPlayer);
        if (victim == null) { // ближайший к цели игрок в выживании
            double best = 96 * 96;
            for (ServerPlayer p : level.players()) {
                double dist = p.blockPosition().distSqr(d.target);
                if (!p.isCreative() && !p.isSpectator() && dist < best) {
                    best = dist;
                    victim = p;
                }
            }
        }
        if (victim != null && (victim.level() != level || victim.isCreative() || victim.isSpectator()
                || d.isProtected(victim.blockPosition()))) victim = null;
        Vec3 point = victim != null ? victim.position() : Vec3.atCenterOf(d.target);
        for (int attempt = 0; attempt < 8; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2, far = attempt < 4 ? 40 : 16;
            Vec3 from = point.add(Math.cos(angle) * far, 22, Math.sin(angle) * far);
            if (!level.isPositionEntityTicking(BlockPos.containing(from))) continue;
            level.addFreshEntity(new DroneEntity(level, from, victim, point));
            return;
        }
    }

    /** Навесная траектория: снаряд летит сбоку по дуге. Гравитация как в BombEntity. */
    private static void launchArtillery(ServerLevel level, Vec3 aim) {
        int ticks = CataclysmConfig.ARTILLERY_FLIGHT.get();
        for (int attempt = 0; attempt < 8; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2, far = attempt < 4 ? 50 : 20;
            Vec3 from = aim.add(Math.cos(angle) * far, 6, Math.sin(angle) * far);
            if (!level.isPositionEntityTicking(BlockPos.containing(from))) continue;
            Vec3 velocity = new Vec3((aim.x - from.x) / ticks,
                    (aim.y - from.y + BombEntity.ARTILLERY_GRAVITY * ticks * (ticks + 1) / 2) / ticks,
                    (aim.z - from.z) / ticks);
            level.addFreshEntity(new BombEntity(level, BombType.ARTILLERY, false, from, velocity));
            return;
        }
    }

    private static void launch(ServerLevel level, CataclysmData d) {
        RandomSource r = level.random;
        if (!ShrapnelManager.roomForTemporary(level)) return;
        if (d.type == BombType.DRONE) {
            launchDrone(level, d);
            return;
        }
        double speed = switch (d.type) {
            case ARTILLERY, DRONE -> 1.0; // своя траектория
            case CLUSTER -> CataclysmConfig.SPEED_CLUSTER.get();
            case NUCLEAR -> CataclysmConfig.SPEED_GAS.get();
            case HEAVY -> CataclysmConfig.SPEED_HEAVY.get();
            case PHOSPHORUS -> CataclysmConfig.SPEED_PHOSPHORUS.get();
        };
        ServerPlayer target = d.targetPlayer == null ? null : level.getServer().getPlayerList().getPlayer(d.targetPlayer);
        if (target != null && (target.level() != level || !target.isAlive() || target.isSpectator()
                || d.isProtected(target.blockPosition()))) target = null;
        double x, z;
        Vec3 aim = null;
        int roll = r.nextInt(100);
        if (target != null && roll < CataclysmConfig.DIRECT_CHANCE.get()) {
            aim = target.position(); // прямое наведение на текущую позицию игрока
            x = aim.x;
            z = aim.z;
        } else if (target != null && roll < CataclysmConfig.DIRECT_CHANCE.get() + CataclysmConfig.NEAR_CHANCE.get()) {
            double angle = r.nextDouble() * Math.PI * 2, len = 4 + r.nextDouble() * 8;
            x = target.getX() + Math.cos(angle) * len;
            z = target.getZ() + Math.sin(angle) * len;
        } else {
            int radius = CataclysmConfig.ZONE_RADIUS.get();
            double angle = r.nextDouble() * Math.PI * 2, len = Math.sqrt(r.nextDouble()) * radius;
            x = d.target.getX() + Math.cos(angle) * len;
            z = d.target.getZ() + Math.sin(angle) * len;
        }
        if (!level.isPositionEntityTicking(BlockPos.containing(x, d.target.getY(), z))) return;
        if (aim == null) aim = new Vec3(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z)), z);
        if (d.type == BombType.ARTILLERY) {
            launchArtillery(level, aim);
        } else {
            Vec3 from = aim.add(r.nextInt(21) - 10, 90, r.nextInt(21) - 10);
            level.addFreshEntity(new BombEntity(level, d.type, false, from, aim.subtract(from).normalize().scale(speed)));
        }
        level.playSound(null, aim.x, aim.y + 12, aim.z, CataclysmMod.WHISTLE.get(), net.minecraft.sounds.SoundSource.WEATHER,
                (float) (6 * CataclysmConfig.VOLUME.get() * AttackTuning.of(d.type, AttackTuning.Tune.SOUND)), 0.85f + r.nextFloat() * 0.3f);
    }

    public static void finish(ServerLevel level, CataclysmData d) {
        d.phase = CataclysmData.Phase.IDLE;
        d.shellsLeft = 0;
        d.repeatsLeft = 0;
        d.targetPlayer = null;
        d.timer = 0;
        d.restoreTimer = 0;
        d.reportTimer = 200; // дроны и очередь разрушений ещё могут работать
        schedule(level, d);
        d.setDirty();
        broadcast(level, Component.translatable("cataclysm.all_clear").withStyle(net.minecraft.ChatFormatting.AQUA));
        Network.warning(level, d, true);
    }

    static void broadcast(ServerLevel level, Component message) {
        News.all(level, message);
    }

    public static void tickReport(ServerLevel level, CataclysmData d) {
        if (d.reportTimer > 0) {
            d.setDirty();
            if (--d.reportTimer == 0) report(level, d);
        }
    }

    private static void report(ServerLevel level, CataclysmData d) {
        d.reportTimer = 0;
        if (d.eventDestroyed > 0) News.all(level, Component.translatable("cataclysm.news.damage"));
        if (CataclysmConfig.NEWS_STATS.get()) {
            News.all(level, Component.translatable("cataclysm.news.casualties", d.casualties.size()));
        }
    }

    private BombardmentManager() {}
}
