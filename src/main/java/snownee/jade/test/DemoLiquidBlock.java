package snownee.jade.test;

import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;

public class DemoLiquidBlock extends LiquidBlock {
	public DemoLiquidBlock(FlowingFluid fluid, BlockBehaviour.Properties properties) {
		super(fluid, properties);
	}

	public FlowingFluid getDemoFluid() {
		return fluid;
	}
}
