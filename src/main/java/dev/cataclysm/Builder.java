package dev.cataclysm;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.util.UUID;

/** Временный строитель бригады восстановления. Исчезает, когда бригада закрыта. */
public class Builder extends PathfinderMob {
    private UUID crew;

    public Builder(EntityType<? extends Builder> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        blocksBuilding = false; // не мешает ставить восстанавливаемые блоки
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.25);
    }

    void assign(UUID id) {
        crew = id;
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SHOVEL));
        setDropChance(EquipmentSlot.MAINHAND, 0f);
    }

    boolean belongsTo(UUID id) { return id.equals(crew); }

    boolean onDuty() {
        return level() instanceof ServerLevel server && ConstructionCrews.active(server, crew);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.2));
        goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 0.8));
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        // проверка и после загрузки чанка: бригада могла закрыться, пока он был выгружен
        if (tickCount % 20 == 1 && !onDuty()) {
            discard();
            return;
        }
        if (tickCount % 30 == 0 && random.nextBoolean()) swing(InteractionHand.MAIN_HAND);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer p) Trading.open(p, this);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return !source.is(DamageTypes.IN_WALL) && super.hurt(source, amount);
    }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (crew != null) tag.putUUID("Crew", crew);
        if (hasRestriction()) tag.putLong("Home", getRestrictCenter().asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Crew")) crew = tag.getUUID("Crew");
        if (tag.contains("Home")) restrictTo(net.minecraft.core.BlockPos.of(tag.getLong("Home")), 8);
    }
}
