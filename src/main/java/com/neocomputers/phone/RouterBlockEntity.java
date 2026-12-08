package com.neocomputers.phone;

import com.neocomputers.core.NCConfig;
import com.neocomputers.core.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Roteador: emite Wi-Fi (alcance fixo) enquanto existir. */
public class RouterBlockEntity extends BlockEntity {
    public RouterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ROUTER.get(), pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide) SignalRegistry.setRouter(level, worldPosition, NCConfig.WIFI_RANGE.get());
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide) SignalRegistry.setRouter(level, worldPosition, 0);
    }
}
