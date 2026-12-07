package com.neocomputers.phone;

import com.neocomputers.client.ClientHooks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Celular: clique direito liga a sessao no servidor e abre a tela no cliente. */
public class PhoneItem extends Item {
    public PhoneItem(Properties props) { super(props); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) ClientHooks.openPhone();
        else if (player instanceof ServerPlayer sp) PhoneManager.open(sp);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
