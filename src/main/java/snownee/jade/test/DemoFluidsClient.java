package snownee.jade.test;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRenderHandler;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.Fluid;

public final class DemoFluidsClient {
	private DemoFluidsClient() {
	}

	public static void register() {
		for (DemoFluids demo : DemoFluids.values()) {
			Fluid fluid = demo.fluid();
			Identifier still = Identifier.withDefaultNamespace(demo.opaque() ? "block/white_concrete" : "block/water_still");
			Identifier flowing = Identifier.withDefaultNamespace(demo.opaque() ? "block/white_concrete" : "block/water_flow");
			Material overlay = demo.opaque() ? null : new Material(Identifier.withDefaultNamespace("block/water_overlay"));
			FluidRenderingRegistry.register(fluid, new FluidModel.Unbaked(
					new Material(still),
					new Material(flowing),
					overlay,
					BlockTintSources.constant(demo.color())));
			FluidVariantRendering.register(fluid, new FluidVariantRenderHandler() {
				@Override
				public int getColor(
						FluidVariant fluidVariant,
						@Nullable BlockAndTintGetter level,
						@Nullable BlockPos pos) {
					return demo.color();
				}
			});
		}
	}
}
