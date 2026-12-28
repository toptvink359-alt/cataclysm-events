package dev.cataclysm;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.List;

/** Редкое появление NPC возле кроватей, то есть в населённых местах. */
public final class NpcSpawner {

    public static void tick(ServerLevel level, CataclysmData d) {
        long time = level.getGameTime();
        if (level.players().isEmpty()) return;
        if (time % 600 == 300 && CataclysmConfig.AID.get()) spawnAid(level, d);
        if (time % (CataclysmConfig.MARAUDER_INTERVAL.get() * 20L) == 0 && CataclysmConfig.MARAUDERS.get()
                && d.phase == CataclysmData.Phase.IDLE && level.getDifficulty() != Difficulty.PEACEFUL) {
            spawnMarauders(level, d);
        }
    }

    private static List<BlockPos> beds(ServerLevel level, BlockPos center) {
        return level.getPoiManager().findAll(type -> type.is(PoiTypes.HOME), pos -> true, center, 64, PoiManager.Occupancy.ANY)
                .filter(level::isPositionEntityTicking).limit(32).toList();
    }

    private static ServerPlayer randomPlayer(ServerLevel level) {
        return level.players().get(level.random.nextInt(level.players().size()));
    }

    private static void spawnAid(ServerLevel level, CataclysmData d) {
        if (level.getEntities(CataclysmMod.AID_WORKER.get(), e -> true).size() >= CataclysmConfig.AID_MAX.get()) return;
        List<BlockPos> beds = beds(level, randomPlayer(level).blockPosition());
        if (beds.isEmpty()) return;
        BlockPos bed = beds.get(level.random.nextInt(beds.size()));
        // не больше одного работника на окрестность
        if (!level.getEntitiesOfClass(AidWorker.class, new net.minecraft.world.phys.AABB(bed).inflate(64)).isEmpty()) return;
        spawn(level, d, CataclysmMod.AID_WORKER.get(), bed, bed);
    }

    private static void spawnMarauders(ServerLevel level, CataclysmData d) {
        int room = CataclysmConfig.MARAUDER_MAX.get() - level.getEntities(CataclysmMod.MARAUDER.get(), e -> true).size();
        if (room <= 0) return;
        ServerPlayer player = randomPlayer(level);
        int angle = level.random.nextInt(360);
        double distance = 32 + level.random.nextInt(32);
        BlockPos around = player.blockPosition().offset((int) (Math.cos(Math.toRadians(angle)) * distance), 0,
                (int) (Math.sin(Math.toRadians(angle)) * distance));
        CataclysmData.District district = d.districts.get(CataclysmData.districtKey(around));
        boolean ruined = district != null && district.damage > 100;
        if (!ruined && level.random.nextInt(4) != 0) return; // в целых местах появляются редко

        List<BlockPos> beds = beds(level, around);
        BlockPos home = beds.isEmpty() ? null : beds.get(level.random.nextInt(beds.size()));
        BlockPos at = home != null ? home : around;
        int count = Math.min(room, 1 + level.random.nextInt(3));
        int spawned = 0;
        for (int i = 0; i < count; i++) {
            if (spawn(level, d, CataclysmMod.MARAUDER.get(), at, home)) spawned++;
        }
        if (spawned == 0) return;
        float volume = CataclysmConfig.VOLUME.get().floatValue();
        for (ServerPlayer p : level.players()) {
            if (p.blockPosition().distSqr(at) > 96 * 96) continue;
            p.sendSystemMessage(Component.translatable("cataclysm.marauders").withStyle(ChatFormatting.RED));
            if (CataclysmConfig.SIRENS.get() && volume > 0) {
                p.playNotifySound(CataclysmMod.STREET_THREAT.get(), SoundSource.WEATHER, volume, 1f);
            }
        }
    }

    /** Ищет свободное место на твёрдом полу рядом с точкой, не ближе 24 блоков к игрокам. */
    private static <T extends PathfinderMob> boolean spawn(ServerLevel level, CataclysmData d, EntityType<T> type,
                                                           BlockPos near, BlockPos home) {
        for (int attempt = 0; attempt < 20; attempt++) {
            int x = near.getX() + level.random.nextInt(7) - 3;
            int z = near.getZ() + level.random.nextInt(7) - 3;
            BlockPos pos = home != null ? new BlockPos(x, near.getY(), z)
                    : new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (!level.isPositionEntityTicking(pos) || d.isProtected(pos)
                    || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                    || !level.noCollision(type.getAABB(x + 0.5, pos.getY(), z + 0.5))) continue;
            boolean marauder = type == CataclysmMod.MARAUDER.get();
            if (marauder && level.hasNearbyAlivePlayer(x, pos.getY(), z, 24)) continue;
            Mob mob = type.spawn(level, pos, MobSpawnType.EVENT);
            if (mob == null) return false;
            if (home != null) mob.restrictTo(home, 32);
            return true;
        }
        return false;
    }

    private NpcSpawner() {}
}
