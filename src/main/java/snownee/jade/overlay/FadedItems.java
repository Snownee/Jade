package snownee.jade.overlay;

import java.util.IdentityHashMap;
import java.util.Map;

import org.joml.Matrix3x2f;
import org.jspecify.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Items submitted through here are blitted from the vanilla GUI item atlas with a tint alpha instead of an opaque
 * white (see {@code GuiRendererMixin}). The atlas is baked with a depth buffer, so only the nearest surface of the
 * model is stored and no hidden face can show through when the picture is faded.
 */
public final class FadedItems {
	private static final Map<GuiItemRenderState, Float> ALPHAS = new IdentityHashMap<>();

	private FadedItems() {
	}

	public static void submit(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y, float alpha) {
		Minecraft mc = Minecraft.getInstance();
		TrackingItemStackRenderState item = new TrackingItemStackRenderState();
		mc.getItemModelResolver().updateForTopItem(item, stack, ItemDisplayContext.GUI, mc.level, null, 0);
		GuiItemRenderState state = new GuiItemRenderState(new Matrix3x2f(graphics.pose()), item, x, y, graphics.scissorStack.peek());
		graphics.guiRenderState.addItem(state);
		ALPHAS.put(state, alpha);
	}

	public static @Nullable Float take(GuiItemRenderState state) {
		return ALPHAS.remove(state);
	}

	public static void clear() {
		ALPHAS.clear();
	}
}
