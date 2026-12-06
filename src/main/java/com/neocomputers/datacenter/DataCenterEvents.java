package com.neocomputers.datacenter;

import com.neocomputers.NeoComputers;
import com.neocomputers.core.registry.ModBlockEntities;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Expoe a bateria do data center como capacidade de energia (FE) para qualquer mod de energia. */
@EventBusSubscriber(modid = NeoComputers.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class DataCenterEvents {
    @SubscribeEvent
    public static void capabilities(RegisterCapabilitiesEvent e) {
        e.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.DATA_CENTER.get(),
                (be, side) -> be.energyStorage());
    }

    private DataCenterEvents() {}
}
