package snownee.jade.test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

/**
 * A simple water-like fluid used by the demo registrations.
 */
public class DemoFluid extends FlowingFluid {
	private final ResourceKey<Block> blockKey;

	public DemoFluid(Fluid.Properties properties, ResourceKey<Block> blockKey) {
		super(properties);
		this.blockKey = blockKey;
	}

	@Override
	protected boolean canConvertToSource(ServerLevel level) {
		return false;
	}

	@Override
	protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) {
	}

	@Override
	protected int getSlopeFindDistance(LevelReader level) {
		return 4;
	}

	@Override
	protected BlockState createLegacyBlock(FluidState state) {
		return BuiltInRegistries.BLOCK
				.getValueOrThrow(blockKey)
				.defaultBlockState()
				.setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
	}

	@Override
	protected int getDropOff(LevelReader level) {
		return 1;
	}

	@Override
	public int getTickDelay(LevelReader level) {
		return 5;
	}

	@Override
	protected boolean canBeReplacedWith(
			FluidState state,
			BlockGetter level,
			BlockPos pos,
			FluidState fluidState,
			Direction direction) {
		return direction == Direction.DOWN && fluidState.getType() != this;
	}
}
