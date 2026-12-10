package com.neocomputers.core.block;

import com.mojang.serialization.MapCodec;
import com.neocomputers.client.ClientHooks;
import com.neocomputers.core.blockentity.ComputerCaseBlockEntity;
import com.neocomputers.core.menu.LaptopMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import com.neocomputers.core.registry.ModBlockEntities;
import com.neocomputers.devices.CompactComputerBlockEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Computador compacto (estilo notebook): clique abre a tela, agachado + clique liga/desliga. */
public class CompactComputerBlock extends BaseEntityBlock implements com.neocomputers.datacenter.GridBlock {
    public static final MapCodec<CompactComputerBlock> CODEC = simpleCodec(CompactComputerBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private final LaptopModel model;
    private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

    public CompactComputerBlock(Properties props) { this(props, LaptopModel.GAMING); }

    public CompactComputerBlock(Properties props, LaptopModel model) {
        super(props);
        this.model = model;
        for (Direction d : Direction.Plane.HORIZONTAL) shapes.put(d, ShapeUtil.build(d, model.boxes));
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public LaptopModel model() { return model; }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return shapes.get(s.getValue(FACING));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new CompactComputerBlockEntity(pos, state); }

    /** Clique: liga (se tem processador) e abre a tela. Shift + clique: abre a parte interna para trocar o processador. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return openInterior(level, pos, player);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ComputerCaseBlockEntity be) {
            be.powerOn();
            if (!be.isPowered()) player.displayClientMessage(
                    Component.literal("Sem processador. Segure Shift e clique no notebook para abrir a parte interna."), true);
        }
        if (level.isClientSide) ClientHooks.openScreenAt(pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Abre a interface do chip. Tambem chamado por ComponentItem (shift + clique com uma peca na mao). */
    public static InteractionResult openInterior(Level level, BlockPos pos, Player player) {
        if (!level.isClientSide && player instanceof ServerPlayer sp
                && level.getBlockEntity(pos) instanceof CompactComputerBlockEntity be) {
            sp.openMenu(new SimpleMenuProvider(
                    (id, inv, p) -> new LaptopMenu(id, inv, pos, be.menuData(), be.inventory()),
                    Component.literal(be.model().title)),
                    buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ComputerCaseBlockEntity be) {
            be.dropContents(level, pos);
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, ModBlockEntities.COMPACT_COMPUTER.get(), ComputerCaseBlockEntity::serverTick);
    }
}
