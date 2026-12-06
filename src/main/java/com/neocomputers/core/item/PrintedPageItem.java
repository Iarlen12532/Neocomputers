package com.neocomputers.core.item;

import com.neocomputers.client.ClientHooks;
import com.neocomputers.core.data.PageContent;
import com.neocomputers.core.registry.ModDataComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Pagina impressa pela impressora. Clique direito para ler. */
public class PrintedPageItem extends Item {
    public PrintedPageItem(Properties props) { super(props); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide && stack.get(ModDataComponents.PAGE.get()) != null) ClientHooks.openPage(stack);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        PageContent p = stack.get(ModDataComponents.PAGE.get());
        if (p == null) return;
        int n = 0;
        for (String l : p.lines()) {
            if (n++ >= 3) { tip.add(Component.literal("...").withStyle(ChatFormatting.DARK_GRAY)); break; }
            tip.add(Component.literal(l.length() > 40 ? l.substring(0, 40) : l).withStyle(ChatFormatting.GRAY));
        }
        if (p.imgW() > 0) tip.add(Component.literal("[imagem " + p.imgW() + "x" + p.imgH() + "]").withStyle(ChatFormatting.DARK_AQUA));
    }
}
