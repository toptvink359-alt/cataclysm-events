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
        if (d.phase != CataclysmData.Phase.IDLE || level.players().isEmpty()) return false;
        BombType type = forced != null ? forced : pick(level.random);
        BlockPos target = chooseTarget(level, d);
        if (type == null || target == null) return false;
        d.type = type;
        d.target = target;
        d.phase = CataclysmData.Phase.WARNING;
        d.timer = CataclysmConfig.WARNING_SECONDS.get() * 20;
        if (type == BombType.HEAVY) d.timer += 200;
        d.repairs.clear();
        d.setDirty();
        broadcast(level, Component.translatable("cataclysm.warn." + type.id(), target.getX(), target.getZ())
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

    private static BlockPos chooseTarget(ServerLevel level, CataclysmData d) {
        int dist = CataclysmConfig.TARGET_DISTANCE.get();
        List<ServerPlayer> players = level.players();
        for (int attempt = 0; attempt < 24; attempt++) {
            ServerPlayer p = players.get(level.random.nextInt(players.size()));
            int x = p.getBlockX() + level.random.nextInt(dist * 2 + 1) - dist;
            int z = p.getBlockZ() + level.random.nextInt(dist * 2 + 1) - dist;
            BlockPos probe = new BlockPos(x, p.getBlockY(), z);
            if (!level.isPositionEntityTicking(probe) || d.isProtected(probe)) continue;
            return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
        }
        return null;
    }

    private static void tickWarning(ServerLevel level, CataclysmData d) {
        d.setDirty();
        if (--d.timer <= 0) {
            d.phase = CataclysmData.Phase.ACTIVE;
            d.shellsLeft = CataclysmConfig.SHELLS.get();
            if (d.type == BombType.HEAVY) d.shellsLeft = Math.max(1, d.shellsLeft / 3);
            d.timer = 0;
            Network.warning(level, d, false);
        } else if (d.timer % 20 == 0) {
            Network.warning(level, d, d.timer % 200 == 0);
        }
    }

    private static void tickActive(ServerLevel level, CataclysmData d) {
        d.setDirty();
        if (d.shellsLeft > 0) {
            if (--d.timer <= 0) {
                launch(level, d);
                d.shellsLeft--;
                d.timer = 8 + level.random.nextInt(d.type == BombType.HEAVY ? 50 : 24);
                if (d.shellsLeft == 0) d.timer = 200;
            }
        } else if (--d.timer <= 0) {
            finish(level, d);
        }
    }

    private static void launch(ServerLevel level, CataclysmData d) {
        RandomSource r = level.random;
        int radius = CataclysmConfig.ZONE_RADIUS.get();
        double angle = r.nextDouble() * Math.PI * 2, len = Math.sqrt(r.nextDouble()) * radius;
        int x = d.target.getX() + (int) (Math.cos(angle) * len);
        int z = d.target.getZ() + (int) (Math.sin(angle) * len);
        if (!level.isPositionEntityTicking(new BlockPos(x, d.target.getY(), z))) return;
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        Vec3 aim = new Vec3(x + 0.5, ground, z + 0.5);
        Vec3 from = aim.add(r.nextInt(31) - 15, 90, r.nextInt(31) - 15);
        double speed = d.type == BombType.HEAVY ? 1.1 : 1.8;
        BombEntity bomb = new BombEntity(level, d.type, false, from, aim.subtract(from).normalize().scale(speed));
        level.addFreshEntity(bomb);
        level.playSound(null, x, ground + 12, z, CataclysmMod.WHISTLE.get(), net.minecraft.sounds.SoundSource.WEATHER,
                (float) (6 * CataclysmConfig.VOLUME.get()), 0.85f + r.nextFloat() * 0.3f);
    }

    public static void finish(ServerLevel level, CataclysmData d) {
        d.phase = CataclysmData.Phase.IDLE;
        d.shellsLeft = 0;
        d.timer = 0;
        d.restoreTimer = 0;
        schedule(level, d);
        d.setDirty();
        broadcast(level, Component.translatable("cataclysm.all_clear").withStyle(net.minecraft.ChatFormatting.AQUA));
        Network.warning(level, d, true);
    }

    static void broadcast(ServerLevel level, Component message) {
        level.getServer().getPlayerList().broadcastSystemMessage(message, false);
    }

    private BombardmentManager() {}
}
