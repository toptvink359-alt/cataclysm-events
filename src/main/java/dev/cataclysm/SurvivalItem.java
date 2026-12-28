package dev.cataclysm;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** Йод, чистая и сырая вода: пьются удержанием правой кнопки. */
public class SurvivalItem extends Item {
    public enum Kind { IODINE, WATER, DIRTY }

    private final Kind kind;

    public SurvivalItem(Kind kind) {
        super(new Item.Properties().stacksTo(16));
        this.kind = kind;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.DRINK; }

    @Override
    public int getUseDuration(ItemStack stack) { return 32; }

    @Override
    public SoundEvent getDrinkingSound() {
        return kind == Kind.IODINE ? CataclysmMod.IODINE_USE.get() : SoundEvents.GENERIC_DRINK;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof Player player) {
            if (!level.isClientSide) {
                if (kind == Kind.IODINE) SurvivalManager.takeIodine(player);
                else drink(level, player);
            }
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
                if (kind != Kind.IODINE) {
                    ItemStack empty = new ItemStack(kind == Kind.DIRTY ? CataclysmMod.FLASK.get() : Items.GLASS_BOTTLE);
                    if (!player.addItem(empty)) player.drop(empty, false);
                }
            }
        }
        return stack;
    }

    private void drink(Level level, Player player) {
        int amount = CataclysmConfig.WATER_RESTORE.get();
        if (kind == Kind.DIRTY && CataclysmConfig.BOILING.get()) {
            amount = Math.max(1, amount / 2);
            if (level.random.nextInt(100) < CataclysmConfig.DIRTY_SICK_CHANCE.get()) {
                player.addEffect(new MobEffectInstance(MobEffects.HUNGER, 600));
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160));
            }
        }
        SurvivalManager.drink(player, amount);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
