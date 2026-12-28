package dev.cataclysm;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

import javax.annotation.Nullable;
import java.util.List;

/** Сигнальная ракетница: объявляет тревогу для точки, на которую смотрит игрок. */
public class SignalItem extends Item {
    private final BombType type;

    public SignalItem(BombType type) {
        super(new Item.Properties().stacksTo(1));
        this.type = type;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server && server.dimension() == Level.OVERWORLD) {
            HitResult hit = player.pick(96, 1f, false);
            if (hit.getType() == HitResult.Type.BLOCK) {
                boolean ok = BombardmentManager.startAt(server, CataclysmData.get(server), type,
                        BlockPos.containing(hit.getLocation()));
                player.displayClientMessage(Component.translatable(
                        ok ? "cataclysm.cmd.started" : "cataclysm.cmd.start_failed"), true);
                if (ok) player.getCooldowns().addCooldown(this, 200);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
