package dev.cataclysm;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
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
        FloatingBlocks.tick(level, d);
        NpcSpawner.tick(level, d);
        ShrapnelManager.tick(level, d);
        ConstructionCrews.tick(level, d);
        SupplyTruckManager.tick(level, d);
        BombardmentManager.tickReport(level, d);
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
        if (event.getEntity() instanceof ServerPlayer player) {
            Network.warningTo(player);
            SupplyTruckManager.tell(player);
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer p && p.tickCount % 20 == 0) {
            SurvivalManager.second(p);
        }
    }

    @SubscribeEvent
    public void onClone(PlayerEvent.Clone event) {
        SurvivalManager.copy(event.getOriginal(), event.getEntity(), event.isWasDeath());
    }

    @SubscribeEvent
    public void onDrink(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer p && event.getItem().is(Items.POTION)
                && PotionUtils.getPotion(event.getItem()) == Potions.WATER) {
            SurvivalManager.drink(p, CataclysmConfig.WATER_RESTORE.get());
        }
    }

    @SubscribeEvent
    public void onCommands(RegisterCommandsEvent event) {
        CataclysmCommands.register(event.getDispatcher());
        Factions.register(event.getDispatcher());
    }

    /** Мародёры не ранят своих. */
    @SubscribeEvent
    public void onAttack(net.minecraftforge.event.entity.living.LivingAttackEvent event) {
        if (event.getSource().getEntity() instanceof Marauder && event.getEntity() instanceof ServerPlayer p
                && Factions.of(p) == Factions.Side.MARAUDERS) event.setCanceled(true);
    }

    /**
     * Кипячение на костре. Приготовление, дым, сохранение и выпадение при разрушении
     * выполняет сам костёр; мод задаёт только время из настроек.
     */
    @SubscribeEvent
    public void onCampfire(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        var stack = event.getItemStack();
        if (!stack.is(CataclysmMod.DIRTY_WATER.get())) return;
        var level = event.getLevel();
        var state = level.getBlockState(event.getPos());
        if (!(level.getBlockEntity(event.getPos())
                instanceof net.minecraft.world.level.block.entity.CampfireBlockEntity campfire)) return;
        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        if (!(level instanceof ServerLevel) || !(event.getEntity() instanceof ServerPlayer player)) return;
        boolean soul = state.is(net.minecraft.world.level.block.Blocks.SOUL_CAMPFIRE);
        if (!CataclysmConfig.BOILING.get() || (soul && !CataclysmConfig.BOIL_SOUL.get())
                || !state.getValue(net.minecraft.world.level.block.CampfireBlock.LIT)) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("cataclysm.water.no_boil"), true);
            return;
        }
        var placed = player.getAbilities().instabuild ? stack.copy() : stack;
        boolean ok = campfire.placeFood(player, placed, CataclysmConfig.BOIL_SECONDS.get() * 20);
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                ok ? "cataclysm.water.boiling" : "cataclysm.water.full"), true);    }
}
