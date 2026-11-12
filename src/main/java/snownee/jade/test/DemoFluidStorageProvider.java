package snownee.jade.test;

import java.util.List;

import net.minecraft.resources.Identifier;
import snownee.jade.api.Accessor;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.fluid.JadeFluidObject;
import snownee.jade.api.view.ClientViewGroup;
import snownee.jade.api.view.FluidView;
import snownee.jade.api.view.IClientExtensionProvider;
import snownee.jade.api.view.IServerExtensionProvider;
import snownee.jade.api.view.ViewGroup;

public enum DemoFluidStorageProvider implements IServerExtensionProvider<FluidView.Data>, IClientExtensionProvider<FluidView.Data, FluidView> {
	INSTANCE;

	@Override
	public Identifier getUid() {
		return ExamplePlugin.UID_TEST_COLORED_FLUIDS;
	}

	@Override
	public List<ClientViewGroup<FluidView>> getClientGroups(Accessor<?> accessor, List<ViewGroup<FluidView.Data>> groups) {
		return ClientViewGroup.map(groups, FluidView::readDefault, null);
	}

	@Override
	public List<ViewGroup<FluidView.Data>> getGroups(Accessor<?> accessor) {
		BlockAccessor blockAccessor = (BlockAccessor) accessor;
		DemoLiquidBlock block = (DemoLiquidBlock) blockAccessor.getBlock();
		return List.of(new ViewGroup<>(List.of(new FluidView.Data(
				JadeFluidObject.of(block.getDemoFluid(), 1000),
				1000))));
	}
}
