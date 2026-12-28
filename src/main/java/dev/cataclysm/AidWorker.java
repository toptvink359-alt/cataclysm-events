package dev.cataclysm;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Работник гуманитарной помощи. */
public class AidWorker extends PathfinderMob {
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(AidWorker.class, EntityDataSerializers.INT);

    public AidWorker(EntityType<? extends AidWorker> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        ((net.minecraft.world.entity.ai.navigation.GroundPathNavigation) getNavigation()).setCanOpenDoors(true);
        if (!level.isClientSide) entityData.set(VARIANT, random.nextInt(3));
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    public int variant() { return entityData.get(VARIANT); }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Marauder.class, 10f, 1.0, 1.25));
        goalSelector.addGoal(2, new ShelterGoal(this));
        goalSelector.addGoal(3, new PanicGoal(this, 1.3));
        goalSelector.addGoal(3, new OpenDoorGoal(this, true));
        goalSelector.addGoal(4, new SleepAtHomeGoal(this));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.8));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!level().isClientSide) {
            if (isSleeping()) stopSleeping();
            CompoundTag data = player.getPersistentData();
            long now = level().getGameTime();
            long wait = data.getLong(SurvivalManager.AID) - now;
            if (wait > 0) {
                player.sendSystemMessage(Component.translatable("cataclysm.aid.wait", wait / 1200 + 1));
            } else {
                data.putLong(SurvivalManager.AID, now + CataclysmConfig.AID_COOLDOWN.get() * 1200L);
                give(player, new ItemStack(Items.BREAD, 3));
                give(player, new ItemStack(CataclysmMod.WATER.get(), 2));
                give(player, new ItemStack(CataclysmMod.IODINE.get()));
                player.sendSystemMessage(Component.translatable("cataclysm.aid.given"));
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    private static void give(Player player, ItemStack stack) {
        if (!player.addItem(stack)) player.drop(stack, false);
    }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(VARIANT, 0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        NpcBase.save(this, variant(), tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(VARIANT, tag.getInt("Variant"));
        NpcBase.loadHome(this, tag);
    }
}
