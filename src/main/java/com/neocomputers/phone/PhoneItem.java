package com.neocomputers.phone;

import com.neocomputers.client.ClientHooks;
import com.neocomputers.core.data.EepromContent;
import com.neocomputers.core.data.PhoneData;
import com.neocomputers.core.registry.ModDataComponents;
import com.neocomputers.core.registry.ModItems;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Celular. Clique direito abre. Com um chip SIM na outra mao, insere o chip. Agachado com uma EEPROM na outra mao instala
 * um sistema proprio (ou app, se o rotulo comecar com "app:"); agachado com a outra mao vazia restaura o NeoOS.
 */
public class PhoneItem extends Item {
    public PhoneItem(Properties props) { super(props); }

    private static boolean isEeprom(ItemStack st) { return st.is(ModItems.EEPROM.get()); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ItemStack off = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        PhoneData pd = stack.getOrDefault(ModDataComponents.PHONE.get(), PhoneData.EMPTY);
        boolean insertingSim = off.is(ModItems.SIM_CARD.get()) && !pd.sim();
        boolean special = player.isShiftKeyDown() || insertingSim;
        if (level.isClientSide) {
            if (!special) ClientHooks.openPhone();
            return InteractionResultHolder.sidedSuccess(stack, true);
        }
        if (!(player instanceof ServerPlayer sp)) return InteractionResultHolder.pass(stack);
        PhoneStore store = PhoneStore.get(sp.server);
        if (!pd.hasId() || !store.exists(pd.id())) {
            pd = new PhoneData(pd.hasId() ? pd.id() : store.allocateId(), pd.sim());
            store.ensure(pd.id());
            stack.set(ModDataComponents.PHONE.get(), pd);
        }
        if (insertingSim) {
            if (!sp.getAbilities().instabuild) off.shrink(1);
            stack.set(ModDataComponents.PHONE.get(), pd.withSim(true));
            PhoneManager.setSim(pd.id(), true);
            sp.displayClientMessage(Component.literal("Chip SIM inserido. Para ter sinal de celular, instale uma antena num ponto alto."), true);
        } else if (player.isShiftKeyDown()) {
            sneakAction(sp, store, pd.id(), off);
        } else {
            PhoneManager.open(sp, pd.id(), pd.sim());
        }
        return InteractionResultHolder.sidedSuccess(stack, false);
    }

    private static void sneakAction(ServerPlayer sp, PhoneStore store, String id, ItemStack off) {
        if (off.isEmpty()) {
            store.setOs(id, "");
            PhoneManager.reboot(id);
            sp.displayClientMessage(Component.literal("NeoOS restaurado. Reiniciando o celular."), true);
        } else if (isEeprom(off)) {
            EepromContent c = off.get(ModDataComponents.EEPROM.get());
            if (c == null || c.code().isBlank()) {
                sp.displayClientMessage(Component.literal("Essa EEPROM esta vazia. Grave o codigo Lua nela primeiro."), true);
                return;
            }
            String label = c.label() == null ? "" : c.label().trim();
            if (label.toLowerCase().startsWith("app:")) {
                String name = label.substring(4).trim();
                boolean ok = store.installApp(id, name, c.code());
                sp.displayClientMessage(Component.literal(ok ? "App \"" + name + "\" instalado."
                        : "Nao deu para instalar (nome so com letras/numeros ate 16, codigo ate 32 KB, maximo de 16 apps)."), true);
            } else {
                boolean ok = store.setOs(id, c.code());
                if (ok) PhoneManager.reboot(id);
                sp.displayClientMessage(Component.literal(ok ? "Sistema personalizado instalado! Reiniciando o celular."
                        : "Codigo grande demais (maximo 64 KB)."), true);
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        super.appendHoverText(stack, ctx, tip, flag);
        PhoneData pd = stack.get(ModDataComponents.PHONE.get());
        if (pd != null && pd.hasId()) {
            tip.add(Component.literal("ID: " + pd.id()).withStyle(ChatFormatting.AQUA));
            tip.add(Component.literal(pd.sim() ? "Chip SIM instalado" : "Sem chip SIM").withStyle(ChatFormatting.GRAY));
        } else {
            tip.add(Component.literal("O ID e criado no primeiro uso").withStyle(ChatFormatting.GRAY));
        }
    }
}
