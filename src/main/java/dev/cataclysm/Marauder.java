package dev.cataclysm;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Мародёр с железным топором. */
public class Marauder extends Monster {
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(Marauder.class, EntityDataSerializers.INT);

    public Marauder(EntityType<? extends Marauder> type, Level level) {
        super(type, level);
        ((net.minecraft.world.entity.ai.navigation.GroundPathNavigation) getNavigation()).setCanOpenDoors(true);
        if (!level.isClientSide) {
            entityData.set(VARIANT, random.nextInt(3));
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
            setDropChance(EquipmentSlot.MAINHAND, 0.05f);
        }
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 24)
                .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.FOLLOW_RANGE, 40);
    }

    public int variant() { return entityData.get(VARIANT); }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SleepAtHomeGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, false));
        goalSelector.addGoal(3, new OpenDoorGoal(this, true));
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8f));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                // спящий замечает только того, кто подошёл вплотную
                target -> distanceTo(target) <= (isSleeping() ? 4 : CataclysmConfig.MARAUDER_DETECT.get())));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AidWorker.class, 40, true, false,
                target -> CataclysmConfig.NPC_HUNTED.get() && !isSleeping()
                        && distanceTo(target) <= CataclysmConfig.MARAUDER_DETECT.get()));
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        if (target instanceof Player player && Factions.of(player) == Factions.Side.MARAUDERS) return false;
        return !(target instanceof Marauder) && super.canAttack(target);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        if (target != null && (distanceTo(target) > CataclysmConfig.MARAUDER_CHASE.get() || !canAttack(target))) {
            setTarget(null);
            getNavigation().stop();
        }
    }

    @Override
    protected net.minecraft.world.InteractionResult mobInteract(Player player, net.minecraft.world.InteractionHand hand) {
        if (hand == net.minecraft.world.InteractionHand.MAIN_HAND
                && player instanceof net.minecraft.server.level.ServerPlayer p) {
            if (Factions.of(p) == Factions.Side.MARAUDERS) {
                if (isSleeping()) stopSleeping();
                setTarget(null);
                Trading.open(p, this);
                return net.minecraft.world.InteractionResult.SUCCESS;
            }
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
        if (level().isClientSide) return;
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(CataclysmConfig.MARAUDER_HEALTH.get());
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(CataclysmConfig.MARAUDER_DAMAGE.get());
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(CataclysmConfig.MARAUDER_SPEED.get());
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(CataclysmConfig.MARAUDER_CHASE.get());
        if (tickCount == 0 && getHealth() >= 24f) setHealth(getMaxHealth());
    }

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
