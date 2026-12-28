package dev.cataclysm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Батарея ПВО. Позиции установок хранятся в данных мира. */
public class AirDefenseBlock extends Block {
    public AirDefenseBlock(Properties properties) { super(properties); }

    static void intercept(ServerLevel level, Vec3 at) {
        ExplosionManager.send(level, ParticleTypes.EXPLOSION, at, 3, 0.8, 0);
        ExplosionManager.send(level, ParticleTypes.FIREWORK, at, 40, 0.3, 0.25);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.WEATHER, 6f, 0.8f);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (level instanceof ServerLevel server && server.dimension() == Level.OVERWORLD) {
            CataclysmData d = CataclysmData.get(server);
            d.batteries.add(pos.immutable());
            d.setDirty();
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moving) {
        if (!state.is(now.getBlock()) && level instanceof ServerLevel server && server.dimension() == Level.OVERWORLD) {
            CataclysmData d = CataclysmData.get(server);
            d.batteries.remove(pos);
            d.setDirty();
        }
        super.onRemove(state, level, pos, now, moving);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide) {
            player.displayClientMessage(CataclysmConfig.AIR_DEFENSE.get()
                    ? Component.translatable("cataclysm.aa.active", CataclysmConfig.AIR_RADIUS.get())
                    : Component.translatable("cataclysm.aa.disabled"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
