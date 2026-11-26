package com.battlecraft.pneumaticexpress.block;

import com.battlecraft.pneumaticexpress.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.fluids.FluidPropagator;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Transparent multi-directional fluid and pneumatic pipe with identical mechanics to Create's FluidPipeBlock.
 */
public class TransparentFluidPipeBlock extends FluidPipeBlock {
    public static final MapCodec<TransparentFluidPipeBlock> CODEC = simpleCodec(TransparentFluidPipeBlock::new);

    public TransparentFluidPipeBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends PipeBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntityType<? extends FluidPipeBlockEntity> getBlockEntityType() {
        return ModBlockEntities.TRANSPARENT_FLUID_PIPE.get();
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        if (tryRemoveBracket(context)) {
            Level level = context.getLevel();
            BlockPos pos = context.getClickedPos();
            if (!level.isClientSide) {
                BlockState current = level.getBlockState(pos);
                Direction.Axis preferred = FluidPropagator.getStraightPipeAxis(current);
                Direction preferredDir = preferred == null
                        ? Direction.UP
                        : Direction.get(Direction.AxisDirection.POSITIVE, preferred);
                BlockState updated = updateBlockState(current, preferredDir, null, level, pos);
                if (updated != current) {
                    level.setBlockAndUpdate(pos, updated);
                }
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return !state.getValue(BlockStateProperties.WATERLOGGED);
    }
}
