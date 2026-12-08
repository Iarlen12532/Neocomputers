package com.neocomputers.datacenter;

import com.mojang.serialization.MapCodec;
import com.neocomputers.core.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Refrigerador: cada um mantem N data centers da rede em temperatura (config coolerCapacity). Ventoinhas animadas no cliente. */
public class CoolerBlock extends BaseEntityBlock implements GridConductor {
    public static final MapCodec<CoolerBlock> CODEC = simpleCodec(CoolerBlock::new);

    public CoolerBlock(Properties props) { super(props); }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }

    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new CoolerBlockEntity(pos, state); }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide
                ? createTickerHelper(type, ModBlockEntities.COOLER.get(), CoolerBlockEntity::clientTick)
                : null;
    }
}
