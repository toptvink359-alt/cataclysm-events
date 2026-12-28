package dev.cataclysm;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.UUID;

/**
 * Дрон-камикадзе. Летит прямо на цель и не обходит стены: врезается и взрывается,
 * поэтому застрять в геометрии не может. Движение считает только сервер.
 */
public class DroneEntity extends Entity {
    private static final int LIFETIME = 600;
    private UUID target;
    private Vec3 aim = Vec3.ZERO;

    public DroneEntity(EntityType<? extends DroneEntity> type, Level level) {
        super(type, level);
        noCulling = true;
    }

    DroneEntity(Level level, Vec3 pos, ServerPlayer player, Vec3 fallback) {
        this(CataclysmMod.DRONE.get(), level);
        setPos(pos);
        target = player == null ? null : player.getUUID();
        aim = player == null ? fallback : player.getEyePosition();
        setDeltaMovement(aim.subtract(pos).normalize().scale(CataclysmConfig.DRONE_SPEED.get()));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) {
            if (tickCount % 3 == 0) {
                level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 0.2, getZ(), 0, 0.02, 0);
            }
            setPos(position().add(getDeltaMovement()));
            return;
        }
        ServerPlayer player = target == null ? null : server.getServer().getPlayerList().getPlayer(target);
        if (player != null && player.level() == server && player.isAlive() && !player.isSpectator()) {
            aim = player.getEyePosition();
        }
        Vec3 from = position();
        Vec3 wanted = aim.subtract(from).normalize().scale(CataclysmConfig.DRONE_SPEED.get());
        Vec3 motion = getDeltaMovement().scale(0.85).add(wanted.scale(0.15));
        Vec3 to = from.add(motion);
        if (CataclysmData.get(server).isDefendedByAir(blockPosition())) {
            AirDefenseBlock.intercept(server, from);
            discard();
            return;
        }
        var hit = server.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this));
        if (hit.getType() != HitResult.Type.MISS) {
            detonate(server, hit.getLocation().subtract(motion.normalize().scale(0.3)));
        } else if (to.distanceTo(aim) < 1.5 || tickCount > LIFETIME) {
            detonate(server, to);
        } else {
            setDeltaMovement(motion);
            setPos(to);
            hasImpulse = true;
            if (tickCount % 8 == 0) {
                server.playSound(null, getX(), getY(), getZ(), CataclysmMod.DRONE_BUZZ.get(), SoundSource.WEATHER,
                        (float) (2.5 * CataclysmConfig.VOLUME.get()), 1f);
            }
        }
    }

    private void detonate(ServerLevel level, Vec3 at) {
        ExplosionManager.explode(level, at, BombType.DRONE, false);
        discard();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) { return distance < 65536; }

    @Override
    protected void defineSynchedData() {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
