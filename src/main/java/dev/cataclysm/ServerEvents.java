package dev.cataclysm;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class ServerEvents {

    @SubscribeEvent
    public void onTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)
                || level.dimension() != Level.OVERWORLD) return;
        CataclysmData d = CataclysmData.get(level);
        BombardmentManager.tick(level, d);
        ExplosionManager.tick(level, d);
        EnvironmentalEffectsManager.tick(level, d);
        RestorationManager.tick(level, d);
    }

    // Всё, что игрок поставил или сломал сам, больше не восстанавливается.
    @SubscribeEvent
    public void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
            CataclysmData.get(level).forget(event.getPos());
        }
    }

    @SubscribeEvent
    public void onBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
            CataclysmData.get(level).forget(event.getPos());
        }
    }

    @SubscribeEvent
    public void onJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) Network.warningTo(player);
    }

    @SubscribeEvent
    public void onCommands(RegisterCommandsEvent event) {
        CataclysmCommands.register(event.getDispatcher());
    }
}
