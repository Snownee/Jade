package snownee.jade.test;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributeHandler;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import snownee.jade.api.JadeIds;

/**
 * Registers a set of water-like fluids with distinct tint colors for development demos.
 *
 * <p>Available fluids are {@code pink_fluid}, {@code green_fluid}, {@code light_blue_fluid},
 * {@code yellow_fluid}, {@code white_fluid} and {@code black_fluid}. Use
 * {@code /setblock ~ ~ ~ jade:pink_fluid} to place one, or get a bucket with
 * {@code /give @s jade:pink_fluid_bucket}. Looking at the fluid block will make Jade show a
 * colored fluid bar.</p>
 */
public enum DemoFluids {
	PINK("pink_fluid", "Pink Fluid", 0xFFFFE0EF, MapColor.COLOR_PINK, true),
	GREEN("green_fluid", "Green Fluid", 0xFF34C759, MapColor.COLOR_GREEN, false),
	LIGHT_BLUE("light_blue_fluid", "Light Blue Fluid", 0xFF5BC8FF, MapColor.COLOR_LIGHT_BLUE, false),
	YELLOW("yellow_fluid", "Yellow Fluid", 0xFFFFFF33, MapColor.COLOR_YELLOW, true),
	WHITE("white_fluid", "White Fluid", 0xFFFFFFFF, MapColor.SNOW, true),
	BLACK("black_fluid", "Black Fluid", 0xFF1A1A1A, MapColor.COLOR_BLACK, false);

	private final String path;
	private final String displayName;
	private final int color;
	private final MapColor mapColor;
	private final boolean opaque;

	DemoFluids(String path, String displayName, int color, MapColor mapColor, boolean opaque) {
		this.path = path;
		this.displayName = displayName;
		this.color = color;
		this.mapColor = mapColor;
		this.opaque = opaque;
	}

	public Identifier id() {
		return JadeIds.JADE(path);
	}

	public ResourceKey<Fluid> fluidKey() {
		return ResourceKey.create(Registries.FLUID, id());
	}

	public ResourceKey<Block> blockKey() {
		return ResourceKey.create(Registries.BLOCK, id());
	}

	public ResourceKey<Item> bucketKey() {
		return ResourceKey.create(Registries.ITEM, JadeIds.JADE(path + "_bucket"));
	}

	public String displayName() {
		return displayName;
	}

	public int color() {
		return color;
	}

	public boolean opaque() {
		return opaque;
	}

	public Fluid fluid() {
		return BuiltInRegistries.FLUID.getValueOrThrow(fluidKey());
	}

	public static void register() {
		for (DemoFluids demo : values()) {
			demo.registerOne();
		}
	}

	private void registerOne() {
		ResourceKey<Block> blockKey = blockKey();
		ResourceKey<Item> bucketKey = bucketKey();
		Fluid.Properties properties = Fluid.Properties.of()
				.bucketItem(bucketKey)
				.soundEvent(SoundEvents.BUCKET_FILL)
				.dripParticle(ParticleTypes.DRIPPING_WATER)
				.explosionResistance(100F)
				.drag(0.8F)
				.fogType(FogType.WATER)
				.fallDistanceMultiplier(0F);
		DemoFluid fluid = new DemoFluid(properties, blockKey);
		Registry.register(BuiltInRegistries.FLUID, fluidKey(), fluid);

		DemoLiquidBlock block = new DemoLiquidBlock(fluid, BlockBehaviour.Properties.of()
				.mapColor(mapColor)
				.liquid()
				.noCollision()
				.strength(100F)
				.noLootTable()
				.replaceable()
				.pushReaction(PushReaction.PUSH_PULL)
				.setId(blockKey)
				.overrideDescription(displayName));
		Registry.register(BuiltInRegistries.BLOCK, blockKey, block);

		BucketItem bucket = new BucketItem(fluid, new Item.Properties()
				.stacksTo(1)
				.setId(bucketKey)
				.overrideDescription(displayName + " Bucket")
				.component(DataComponents.ITEM_MODEL, Identifier.withDefaultNamespace("water_bucket")));
		Registry.register(BuiltInRegistries.ITEM, bucketKey, bucket);

		FluidVariantAttributes.register(fluid, new FluidVariantAttributeHandler() {
			@Override
			public Component getName(FluidVariant fluidVariant) {
				return Component.literal(displayName());
			}

			@Override
			public int getAssociatedColor(FluidVariant fluidVariant) {
				return color();
			}
		});
	}
}
