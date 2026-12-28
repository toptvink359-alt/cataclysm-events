package dev.cataclysm;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** Йод и бутылка воды: пьются удержанием правой кнопки. */
public class SurvivalItem extends Item {
    private final boolean iodine;

    public SurvivalItem(boolean iodine) {
        super(new Item.Properties().stacksTo(16));
        this.iodine = iodine;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.DRINK; }

    @Override
    public int getUseDuration(ItemStack stack) { return 32; }

    @Override
    public SoundEvent getDrinkingSound() {
        return iodine ? CataclysmMod.IODINE_USE.get() : SoundEvents.GENERIC_DRINK;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof Player player) {
            if (!level.isClientSide) {
                if (iodine) SurvivalManager.takeIodine(player);
                else SurvivalManager.drink(player, CataclysmConfig.WATER_RESTORE.get());
            }
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
                if (!iodine) {
                    ItemStack empty = new ItemStack(Items.GLASS_BOTTLE);
                    if (!player.addItem(empty)) player.drop(empty, false);
                }
            }
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
