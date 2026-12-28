package dev.cataclysm;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

/** Фургон с припасами. Открывается любым игроком, из него можно только брать. */
public class SupplyTruck extends Entity {
    private final SimpleContainer loot = new SimpleContainer(27) {
        @Override
        public boolean stillValid(Player player) {
            return !SupplyTruck.this.isRemoved() && player.distanceToSqr(SupplyTruck.this) <= 64;
        }
    };

    public SupplyTruck(EntityType<? extends SupplyTruck> type, Level level) {
        super(type, level);
        blocksBuilding = true;
    }

    SimpleContainer loot() { return loot; }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server && tickCount % 20 == 1
                && !SupplyTruckManager.isActive(server, getUUID())) discard();
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (level() instanceof ServerLevel server && SupplyTruckManager.isActive(server, getUUID())
                && !player.isSpectator()) {
            player.openMenu(new SimpleMenuProvider((id, inv, p) -> new TakeOnlyMenu(id, inv, loot),
                    Component.translatable("entity.cataclysm.supply_truck")));
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean isPickable() { return !isRemoved(); }

    @Override
    public boolean canBeCollidedWith() { return true; }

    @Override
    protected void defineSynchedData() {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        NonNullList<ItemStack> list = NonNullList.withSize(27, ItemStack.EMPTY);
        for (int i = 0; i < 27; i++) list.set(i, loot.getItem(i));
        ContainerHelper.saveAllItems(tag, list);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        NonNullList<ItemStack> list = NonNullList.withSize(27, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, list);
        for (int i = 0; i < 27; i++) loot.setItem(i, list.get(i));
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
