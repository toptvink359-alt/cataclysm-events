package dev.cataclysm;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** Падающий снаряд. Полёт рисуется на клиенте, попадание решает только сервер. */
public class BombEntity extends Entity {
    private static final EntityDataAccessor<Integer> TYPE = SynchedEntityData.defineId(BombEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SUB = SynchedEntityData.defineId(BombEntity.class, EntityDataSerializers.BOOLEAN);

    static final double ARTILLERY_GRAVITY = 0.08;

    public BombEntity(EntityType<? extends BombEntity> type, Level level) {
        super(type, level);
        noCulling = true;
    }

    public BombEntity(Level level, BombType bomb, boolean sub, Vec3 pos, Vec3 velocity) {
        this(CataclysmMod.BOMB.get(), level);
        entityData.set(TYPE, bomb.ordinal());
        entityData.set(SUB, sub);
        setPos(pos);
        setDeltaMovement(velocity);
    }

    public BombType bombType() { return BombType.byOrdinal(entityData.get(TYPE)); }
    public boolean isSub() { return entityData.get(SUB); }

    @Override
    public void tick() {
        super.tick();
        Vec3 from = position();
        Vec3 motion = getDeltaMovement();
        if (isSub() || bombType() == BombType.ARTILLERY) {
            motion = motion.add(0, isSub() ? -0.06 : -ARTILLERY_GRAVITY, 0);
            setDeltaMovement(motion);
        }
        Vec3 to = from.add(motion);
        if (level() instanceof ServerLevel server) {
            if (CataclysmData.get(server).isDefendedByAir(BlockPos.containing(to))) {
                AirDefenseBlock.intercept(server, from);
                discard();
                return;
            }
            BlockHitResult hit = server.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this));
            if (hit.getType() != HitResult.Type.MISS) {
                impact(server, hit.getLocation());
                return;
            }
            for (net.minecraft.server.level.ServerPlayer p : server.players()) { // попадание в самого игрока
                var point = p.getBoundingBox().inflate(0.4).clip(from, to);
                if (!p.isSpectator() && !p.isCreative() && point.isPresent()) {
                    impact(server, point.get());
                    return;
                }
            }
            if (to.y < server.getMinBuildHeight() || tickCount > 400) {
                discard();
                return;
            }
            if (bombType() == BombType.CLUSTER && !isSub()
                    && to.y - server.getHeight(Heightmap.Types.MOTION_BLOCKING, getBlockX(), getBlockZ()) < 35) {
                split(server, motion);
                return;
            }
        } else {
            trail(from, motion);
        }
        setPos(to);
    }

    private void trail(Vec3 from, Vec3 motion) {
        int puffs = isSub() ? 1 : (int) Math.max(4, motion.length() * 3);
        for (int i = 0; i < puffs; i++) {
            Vec3 p = from.subtract(motion.scale((double) i / puffs));
            level().addAlwaysVisibleParticle(CataclysmMod.SMOKE.get(), true, p.x, p.y + 0.5, p.z,
                    (random.nextDouble() - 0.5) * 0.04, 0.02, (random.nextDouble() - 0.5) * 0.04);
        }
        level().addAlwaysVisibleParticle(net.minecraft.core.particles.ParticleTypes.FLAME, true,
                from.x, from.y + 0.5, from.z, -motion.x * 0.1, -motion.y * 0.1, -motion.z * 0.1);
    }

    private void split(ServerLevel level, Vec3 motion) {
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8 + random.nextDouble() * 0.5;
            double spread = 0.2 + random.nextDouble() * 0.4;
            Vec3 v = new Vec3(motion.x * 0.3 + Math.cos(a) * spread, -0.2 + random.nextDouble() * 0.4,
                    motion.z * 0.3 + Math.sin(a) * spread);
            level.addFreshEntity(new BombEntity(level, BombType.CLUSTER, true, position(), v));
        }
        level.playSound(null, getX(), getY(), getZ(), CataclysmMod.POP.get(), SoundSource.WEATHER,
                (float) (8 * CataclysmConfig.VOLUME.get()), 1f);
        discard();
    }

    private void impact(ServerLevel level, Vec3 at) {
        ExplosionManager.explode(level, at, bombType(), isSub());
        discard();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) { return distance < 65536; }

    @Override
    protected void defineSynchedData() {
        entityData.define(TYPE, 0);
        entityData.define(SUB, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
