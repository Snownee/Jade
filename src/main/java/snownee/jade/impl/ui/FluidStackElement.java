package snownee.jade.impl.ui;

import java.util.Objects;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import snownee.jade.api.fluid.JadeFluidObject;
import snownee.jade.overlay.DisplayHelper;
import snownee.jade.util.ClientProxy;
import snownee.jade.util.ComponentHolders;

public class FluidStackElement extends ProgressOverlayElement {

	private final JadeFluidObject fluid;
	private float alpha = 1F;

	public FluidStackElement(JadeFluidObject fluid) {
		this.fluid = Objects.requireNonNull(fluid);
		width = height = 16;
	}

	public void setAlpha(float alpha) {
		this.alpha = alpha;
	}

	public JadeFluidObject getFluid() {
		return fluid;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
		if (fluid.isEmpty()) {
			return;
		}
		if (floatingRect == null) {
			DisplayHelper.INSTANCE.drawFluid(graphics, getX(), getY(), fluid, width, height, JadeFluidObject.bucketVolume(), alpha);
		} else {
			DisplayHelper.INSTANCE.drawFluid(
					graphics,
					floatingRect.getX(),
					floatingRect.getY(),
					fluid,
					floatingRect.getWidth(),
					floatingRect.getHeight(),
					JadeFluidObject.bucketVolume(),
					alpha);
		}
		if (mouseX != -1 && getRectangle().containsPoint(mouseX, mouseY)) {
			setHoverEffect(
					graphics,
					fluid.getTooltip(Item.TooltipContext.of(Minecraft.getInstance().level), null, ClientProxy.getTooltipFlag()));
		}
	}

	@Override
	public @Nullable Component getNarration() {
		return null;
	}

	@Override
	public boolean copyToClipboard(KeyboardHandler keyboardHandler) {
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		if (connection == null) {
			return false;
		}
		keyboardHandler.setClipboard(ComponentHolders.serialize(fluid.typeHolder(), fluid.getComponents(), connection.registryAccess()));
		return true;
	}
}
