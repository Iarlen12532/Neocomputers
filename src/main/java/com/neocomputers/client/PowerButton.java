package com.neocomputers.client;

import com.neocomputers.NeoComputers;
import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Botao redondo de ligar com o simbolo de power (textura do OpenComputers, CC0). */
public class PowerButton extends AbstractWidget {
    private static final ResourceLocation TEX =
            ResourceLocation.fromNamespaceAndPath(NeoComputers.MOD_ID, "textures/gui/button_power.png");
    private final Runnable onPress;
    private final BooleanSupplier on;

    public PowerButton(int x, int y, BooleanSupplier on, Runnable onPress) {
        super(x, y, 18, 18, Component.literal("Power"));
        this.on = on;
        this.onPress = onPress;
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
        float u = isHoveredOrFocused() ? 18f : 0f;
        float v = on.getAsBoolean() ? 18f : 0f;
        g.blit(TEX, getX(), getY(), u, v, 18, 18, 36, 36);
    }

    @Override public void onClick(double mx, double my) { onPress.run(); }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput out) { defaultButtonNarrationText(out); }
}
