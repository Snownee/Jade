package snownee.jade.overlay;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.Format;
import java.text.NumberFormat;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import java.util.regex.Pattern;

import org.apache.commons.lang3.mutable.MutableFloat;
import org.joml.Matrix3x2f;
import org.jspecify.annotations.Nullable;

import com.google.common.base.Suppliers;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import snownee.jade.api.config.IWailaConfig;
import snownee.jade.api.config.IWailaConfig.Overlay;
import snownee.jade.api.fluid.JadeFluidObject;
import snownee.jade.api.theme.IThemeHelper;
import snownee.jade.api.ui.IDisplayHelper;
import snownee.jade.api.ui.Rect2f;
import snownee.jade.mixin.SpriteContentsAccess;
import snownee.jade.util.ClientProxy;
import snownee.jade.util.JadeFont;

public class DisplayHelper implements IDisplayHelper {

	public static final DisplayHelper INSTANCE = new DisplayHelper();
	//https://github.com/mezz/JustEnoughItems/blob/1.16/src/main/java/mezz/jei/plugins/vanilla/ingredients/fluid/FluidStackRenderer.java
	private static final int MIN_FLUID_HEIGHT = 1; // ensure tiny amounts of fluid are still visible
	private static final int FLUID_SAMPLE_GRID = 8;
	private static final float FLUID_ALPHA_LUMINANCE_THRESHOLD = 0.55F;
	private static final float FLUID_ALPHA_MIN = 0.3F;
	private static final Map<TextureAtlasSprite, Integer> FLUID_AVERAGE_COLORS = new WeakHashMap<>();
	private static final Pattern STRIP_COLOR = Pattern.compile("(?i)§[0-9A-F]");
	public static final DecimalFormat dfCommas = new DecimalFormat("0.##");
	public static final DecimalFormat[] dfCommasArray = new DecimalFormat[]{dfCommas, new DecimalFormat("0.#"), new DecimalFormat("0")};
	private static final Supplier<JadeFont> FONT = Suppliers.memoize(() -> new JadeFont(Minecraft.getInstance().font));

	static {
		for (DecimalFormat format : dfCommasArray) {
			format.setRoundingMode(RoundingMode.DOWN);
		}
	}

	private static void renderGuiItemDecorations(
			GuiGraphicsExtractor graphics,
			Font font,
			ItemStack stack,
			int i,
			int j,
			@Nullable String text) {
		if (stack.isEmpty()) {
			return;
		}
		float alpha = INSTANCE.opacity();
		graphics.pose().pushMatrix();
		if (alpha >= 1F) {
			graphics.itemBar(stack, i, j);
		} else if (stack.isBarVisible()) {
			int left = i + 2;
			int top = j + 13;
			fill(graphics, GuiPipeline.DEFAULT, left, top, left + 13, top + 2, Overlay.applyAlpha(-16777216, alpha));
			fill(graphics, GuiPipeline.DEFAULT, left, top, left + stack.getBarWidth(), top + 1, Overlay.applyAlpha(ARGB.opaque(stack.getBarColor()), alpha));
		}
		if (stack.getCount() != 1 || text != null) {
			String s = text == null ? INSTANCE.humanReadableNumber(stack.getCount(), "", false, null) : text;
			boolean smaller = s.length() > 3;
			float scale = smaller ? 0.5F : 0.75F;
			int x = smaller ? 32 : 22;
			int y = smaller ? 23 : 13;
			graphics.pose().pushMatrix();
			graphics.pose().scale(scale);
			int color = Overlay.applyAlpha(IThemeHelper.get().theme().text.itemAmountColor(), alpha);
			graphics.text(font, s, i + x - font.width(s), j + y, color, true);
			graphics.pose().popMatrix();
		}
		graphics.pose().popMatrix();
		ClientProxy.renderItemDecorationsExtra(graphics, font, stack, i, j, text);
	}

	public static void fill(GuiGraphicsExtractor graphics, float minX, float minY, float maxX, float maxY, int color) {
		fill(graphics, GuiPipeline.DEFAULT, minX, minY, maxX, maxY, color);
	}

	public static void fill(
			GuiGraphicsExtractor graphics,
			GuiPipeline renderPipeline,
			float minX,
			float minY,
			float maxX,
			float maxY,
			int color) {
		graphics.guiRenderState.addGuiElement(new FloatColoredRectangleRenderState(
				renderPipeline,
				TextureSetup.noTexture(),
				new Matrix3x2f(graphics.pose()),
				minX,
				minY,
				maxX,
				maxY,
				color,
				color,
				graphics.scissorStack.peek()
		));
	}

	@Override
	public void drawItem(GuiGraphicsExtractor graphics, float x, float y, ItemStack stack, float scale, @Nullable String text) {
		float alpha = opacity();
		if (alpha <= 0F) {
			return;
		}
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(scale);
		if (alpha >= 1F) {
			graphics.fakeItem(stack, 0, 0);
		} else {
			FadedItems.submit(graphics, stack, 0, 0, alpha);
		}
		renderGuiItemDecorations(graphics, font(), stack, 0, 0, text);
		graphics.pose().popMatrix();
	}

	@Override
	public void drawBorder(GuiGraphicsExtractor graphics, Rect2f rectangle, int width, int color, boolean corner) {
		float minX = rectangle.getX();
		float minY = rectangle.getY();
		float maxX = rectangle.getRight();
		float maxY = rectangle.getBottom();
		fill(graphics, minX + width, minY, maxX - width, minY + width, color);
		fill(graphics, minX + width, maxY - width, maxX - width, maxY, color);
		if (corner) {
			fill(graphics, minX, minY, minX + width, maxY, color);
			fill(graphics, maxX - width, minY, maxX, maxY, color);
		} else {
			fill(graphics, minX, minY + width, minX + width, maxY - width, color);
			fill(graphics, maxX - width, minY + width, maxX, maxY - width, color);
		}
	}

	public void drawFluid(
			GuiGraphicsExtractor graphics,
			final float xPosition,
			final float yPosition,
			JadeFluidObject fluid,
			float width,
			float height,
			long capacityMb) {
		drawFluid(graphics, xPosition, yPosition, fluid, width, height, capacityMb, 1F);
	}

	public void drawFluid(
			GuiGraphicsExtractor graphics,
			final float xPosition,
			final float yPosition,
			JadeFluidObject fluid,
			float width,
			float height,
			long capacityMb,
			float alpha) {
		if (fluid.isEmpty()) {
			return;
		}

		long amount = JadeFluidObject.bucketVolume();
		MutableFloat scaledAmount = new MutableFloat((amount * height) / capacityMb);
		if (amount > 0 && scaledAmount.floatValue() < MIN_FLUID_HEIGHT) {
			scaledAmount.setValue(MIN_FLUID_HEIGHT);
		}
		if (scaledAmount.floatValue() > height) {
			scaledAmount.setValue(height);
		}

		ClientProxy.FluidSpriteColor spriteColor = ClientProxy.getFluidSpriteAndColor(fluid);
		int color = spriteColor.color();
		TextureAtlasSprite sprite = spriteColor.sprite();
		if (sprite == null) {
			float maxY = yPosition + height;
			if (color == -1) {
				color = 0xAAAAAAAA;
			}
			fill(graphics, xPosition, maxY - scaledAmount.floatValue(), xPosition + width, maxY, Overlay.applyAlpha(color, alpha));
		} else {
			color = Overlay.applyAlpha(color, opacity() * alpha);
			blitTiledSprite(
					graphics,
					GuiPipeline.TEXTURED,
					sprite,
					xPosition,
					yPosition,
					width,
					height,
					0,
					0,
					16,
					16,
					16,
					16,
					color);
		}
	}

	public float getFluidAlpha(JadeFluidObject fluid) {
		if (fluid.isEmpty() || luminance(IThemeHelper.get().getNormalColor()) <= 0.5F) {
			return 1F;
		}
		ClientProxy.FluidSpriteColor spriteColor = ClientProxy.getFluidSpriteAndColor(fluid);
		int color = spriteColor.color();
		if (color == -1) {
			color = 0xFFFFFFFF;
		}
		TextureAtlasSprite sprite = spriteColor.sprite();
		if (sprite != null) {
			color = ARGB.multiply(getAverageColor(sprite), color);
		}
		// The fluid is blended with the background by its own alpha, so a translucent texture is less bright than its RGB suggests
		float luminance = luminance(color) * ARGB.alphaFloat(color);
		if (luminance <= FLUID_ALPHA_LUMINANCE_THRESHOLD) {
			return 1F;
		}
		float t = (luminance - FLUID_ALPHA_LUMINANCE_THRESHOLD) / (1F - FLUID_ALPHA_LUMINANCE_THRESHOLD);
		return Mth.lerp(t, 1F, FLUID_ALPHA_MIN);
	}

	private static float luminance(int color) {
		return 0.299F * ARGB.redFloat(color) + 0.587F * ARGB.greenFloat(color) + 0.114F * ARGB.blueFloat(color);
	}

	private static int getAverageColor(TextureAtlasSprite sprite) {
		return FLUID_AVERAGE_COLORS.computeIfAbsent(sprite, DisplayHelper::sampleAverageColor);
	}

	private static int sampleAverageColor(TextureAtlasSprite sprite) {
		NativeImage image = ((SpriteContentsAccess) sprite.contents()).getOriginalImage();
		int imageWidth = image.getWidth();
		int imageHeight = image.getHeight();
		long red = 0;
		long green = 0;
		long blue = 0;
		long weight = 0;
		long alphaSum = 0;
		int samples = 0;
		for (int i = 0; i < FLUID_SAMPLE_GRID; i++) {
			int x = Math.min(imageWidth - 1, (2 * i + 1) * imageWidth / (2 * FLUID_SAMPLE_GRID));
			for (int j = 0; j < FLUID_SAMPLE_GRID; j++) {
				int y = Math.min(imageHeight - 1, (2 * j + 1) * imageHeight / (2 * FLUID_SAMPLE_GRID));
				int pixel = image.getPixel(x, y);
				int pixelAlpha = ARGB.alpha(pixel);
				alphaSum += pixelAlpha;
				samples++;
				if (pixelAlpha < 16) {
					continue;
				}
				red += (long) ARGB.red(pixel) * pixelAlpha;
				green += (long) ARGB.green(pixel) * pixelAlpha;
				blue += (long) ARGB.blue(pixel) * pixelAlpha;
				weight += pixelAlpha;
			}
		}
		if (weight == 0) {
			return 0;
		}
		return ARGB.color(
				(int) (alphaSum / samples),
				(int) (red / weight),
				(int) (green / weight),
				(int) (blue / weight));
	}

	public void blitSprite(
			GuiGraphicsExtractor graphics,
			GuiPipeline renderPipeline,
			TextureAtlasSprite textureAtlasSprite,
			float spriteWidth,
			float spriteHeight,
			float uStart,
			float vStart,
			float uSize,
			float vSize,
			float x,
			float y,
			float width,
			float height,
			int color) {
		if (width == 0 || height == 0) {
			return;
		}
		color = Overlay.applyAlpha(color, opacity());
		this.innerBlit(
				graphics,
				renderPipeline,
				textureAtlasSprite.atlasLocation(),
				x,
				x + width,
				y,
				y + height,
				textureAtlasSprite.getU(uStart / spriteWidth),
				textureAtlasSprite.getU((uStart + uSize) / spriteWidth),
				textureAtlasSprite.getV(vStart / spriteHeight),
				textureAtlasSprite.getV((vStart + vSize) / spriteHeight),
				color
		);
	}

	@Override
	public String humanReadableNumber(double number, String unit, boolean milli) {
		return humanReadableNumber(number, unit, milli, dfCommas);
	}

	// https://programming.guide/worlds-most-copied-so-snippet.html
	@Override
	public String humanReadableNumber(double number, String unit, boolean milli, @Nullable Format formatter) {
		if (Mth.equal(number, 0)) {
			return "0" + unit;
		}
		StringBuilder sb = new StringBuilder();
		boolean n = number < 0;
		if (n) {
			number = -number;
			sb.append('-');
		}
		if (milli && number >= 1000) {
			number /= 1000;
			milli = false;
		}
		int exp = formatter == null && number < 10000 ? 0 : (int) Math.log10(number) / 3;
		if (exp > 7) {
			exp = 7;
		}
		if (exp > 0) {
			number /= Math.pow(1000, exp);
		}
		if (formatter == null) {
			if (number < 10) {
				formatter = dfCommasArray[0];
			} else if (number < 100) {
				formatter = dfCommasArray[1];
			} else {
				formatter = dfCommasArray[2];
			}
		}
		if (formatter instanceof NumberFormat numberFormat) {
			sb.append(numberFormat.format(number));
		} else {
			sb.append(formatter.format(new Object[]{number}));
		}
		if (exp == 0) {
			if (milli) {
				sb.append('m');
			}
		} else {
			char pre = "kMGTPEZ".charAt(exp - 1);
			sb.append(pre);
		}
		sb.append(unit);
		return sb.toString();
	}

	@Override
	public void drawText(GuiGraphicsExtractor graphics, String text, float x, float y, int color) {
		drawText(graphics, Component.literal(text), x, y, color);
	}

	@Override
	public void drawText(GuiGraphicsExtractor graphics, FormattedText text, float x, float y, int color) {
		FormattedCharSequence sequence;
		if (text instanceof Component component) {
			sequence = component.getVisualOrderText();
		} else {
			sequence = Language.getInstance().getVisualOrder(text);
		}
		drawText(graphics, sequence, x, y, color);
	}

	@Override
	public void drawText(GuiGraphicsExtractor graphics, FormattedCharSequence text, float x, float y, int color) {
		boolean shadow = IWailaConfig.get().overlay().getTheme().text.shadow();
		color = Overlay.applyAlpha(color, opacity());
		graphics.text(font(), text, (int) x, (int) y, color, shadow);
	}

	@Override
	public MutableComponent stripColor(Component component) {
		if (component.getSiblings().isEmpty() && component.visitUnbounded(s -> {
			if (STRIP_COLOR.matcher(s).find()) {
				return Optional.of(s);
			}
			return Optional.empty();
		}).isEmpty()) {
			return component.copy().withStyle(component.getStyle().withColor((TextColor) null));
		}
		MutableComponent mutableComponent = Component.empty();
		component.visitUnbounded(
				(style, string) -> {
					if (!string.isEmpty()) {
						MutableComponent literal = Component.literal(STRIP_COLOR.matcher(string).replaceAll(""));
						literal.withStyle(style.withColor((TextColor) null));
						mutableComponent.append(literal);
					}
					return Optional.empty();
				}, Style.EMPTY);
		return mutableComponent;
	}

	@Override
	public void blitSprite(
			GuiGraphicsExtractor graphics,
			GuiPipeline renderPipeline,
			Identifier sprite,
			int i,
			int j,
			int k,
			int l) {
		sprite = IThemeHelper.get().theme().mapSprite(sprite);
		graphics.blitSprite(renderPipeline, sprite, i, j, k, l, ARGB.white(opacity()));
	}

	@Override
	public void blitSprite(
			GuiGraphicsExtractor graphics,
			GuiPipeline renderPipeline,
			Identifier sprite,
			int i,
			int j,
			int k,
			int l,
			int color) {
		color = Overlay.applyAlpha(color, opacity());
		sprite = IThemeHelper.get().theme().mapSprite(sprite);
		graphics.blitSprite(renderPipeline, sprite, i, j, k, l, color);
	}

	@Override
	public void blitSprite(
			GuiGraphicsExtractor graphics,
			GuiPipeline renderPipeline,
			Identifier sprite,
			int spriteWidth,
			int spriteHeight,
			int uStart,
			int vStart,
			int x,
			int y,
			int width,
			int height) {
		sprite = IThemeHelper.get().theme().mapSprite(sprite);
		graphics.blitSprite(renderPipeline, sprite, spriteWidth, spriteHeight, uStart, vStart, x, y, width, height);
	}

	@Override
	public void blitSprite(
			GuiGraphicsExtractor graphics,
			GuiPipeline renderPipeline,
			Identifier sprite,
			int spriteWidth,
			int spriteHeight,
			int uStart,
			int vStart,
			int x,
			int y,
			int width,
			int height,
			int color) {
		sprite = IThemeHelper.get().theme().mapSprite(sprite);
		color = Overlay.applyAlpha(color, opacity());
		graphics.blitSprite(renderPipeline, sprite, spriteWidth, spriteHeight, uStart, vStart, x, y, width, height, color);
	}

	public void blitTiledSprite(
			GuiGraphicsExtractor graphics,
			GuiPipeline renderPipeline,
			TextureAtlasSprite textureAtlasSprite,
			float x,
			float y,
			float width,
			float height,
			float uStart,
			float vStart,
			int tileWidth,
			int tileHeight,
			int spriteWidth,
			int spriteHeight,
			int color
	) {
		if (width <= 0 || height <= 0) {
			return;
		}
		if (tileWidth <= 0 || tileHeight <= 0) {
			throw new IllegalArgumentException("Tiled sprite texture size must be positive, got " + tileWidth + "x" + tileHeight);
		}
		for (int i = 0; i < width; i += tileWidth) {
			float u = Math.min(tileWidth, width - i);

			for (int j = 0; j < height; j += tileHeight) {
				float w = Math.min(tileHeight, height - j);
				this.blitSprite(
						graphics,
						renderPipeline,
						textureAtlasSprite,
						spriteWidth,
						spriteHeight,
						uStart,
						vStart,
						u,
						w,
						x + i,
						y + j,
						u,
						w,
						color);
			}
		}
	}

	public void blit(
			GuiGraphicsExtractor graphics,
			GuiPipeline renderPipeline,
			Identifier Identifier,
			int i,
			int j,
			float f,
			float g,
			int k,
			int l,
			int m,
			int n,
			int o) {
		this.blit(graphics, renderPipeline, Identifier, i, j, f, g, k, l, k, l, m, n, o);
	}

	public void blit(
			GuiGraphicsExtractor graphics,
			GuiPipeline renderPipeline,
			Identifier Identifier,
			int i,
			int j,
			float f,
			float g,
			int k,
			int l,
			int m,
			int n) {
		this.blit(graphics, renderPipeline, Identifier, i, j, f, g, k, l, k, l, m, n);
	}

	public void blit(
			GuiGraphicsExtractor graphics,
			GuiPipeline renderPipeline,
			Identifier Identifier,
			int i,
			int j,
			float f,
			float g,
			int k,
			int l,
			int m,
			int n,
			int o,
			int p) {
		this.blit(graphics, renderPipeline, Identifier, i, j, f, g, k, l, m, n, o, p, -1);
	}

	public void blit(
			GuiGraphicsExtractor graphics,
			GuiPipeline renderPipeline,
			Identifier Identifier,
			int i,
			int j,
			float f,
			float g,
			int k,
			int l,
			int m,
			int n,
			int o,
			int p,
			int q
	) {
		this.innerBlit(
				graphics,
				renderPipeline,
				Identifier,
				i,
				i + k,
				j,
				j + l,
				(f + 0.0F) / o,
				(f + m) / o,
				(g + 0.0F) / p,
				(g + n) / p,
				q);
	}

	public void blit(
			GuiGraphicsExtractor graphics,
			Identifier Identifier,
			int i,
			int j,
			int k,
			int l,
			float f,
			float g,
			float h,
			float m) {
		this.innerBlit(graphics, GuiPipeline.TEXTURED, Identifier, i, k, j, l, f, g, h, m, -1);
	}

	private void innerBlit(
			GuiGraphicsExtractor graphics,
			GuiPipeline renderPipeline,
			Identifier sprite,
			float x0,
			float x1,
			float y0,
			float y1,
			float u0,
			float v0,
			float u1,
			float v1,
			int color) {
		TextureHandle texture = Minecraft.getInstance().getTextureManager().getTexture(sprite);
		this.submitBlit(graphics, renderPipeline, texture.textureView(), texture.sampler(), x0, y0, x1, y1, u0, v0, u1, v1, color);
	}

	private void submitBlit(
			GuiGraphicsExtractor graphics,
			GuiPipeline renderPipeline,
			GpuTextureView gpuTextureView,
			GpuSampler sampler,
			float x0,
			float y0,
			float x1,
			float y1,
			float u0,
			float v0,
			float u1,
			float v1,
			int color) {
		graphics.guiRenderState
				.addGuiElement(
						new FloatBlitRenderState(
								renderPipeline,
								TextureSetup.singleTexture(gpuTextureView, sampler),
								new Matrix3x2f(graphics.pose()),
								x0,
								y0,
								x1,
								y1,
								u0,
								v0,
								u1,
								v1,
								color,
								graphics.scissorStack.peek()
						)
				);
	}

	@Override
	public float opacity() {
		return OverlayRenderer.animation.alpha;
	}

	@Override
	public float backgroundOpacity() {
		return OverlayRenderer.animation.showHideAlpha;
	}

	public static Font font() {
		return FONT.get();
	}

	public void blitSprite(
			GuiGraphicsExtractor graphics,
			GuiPipeline renderPipeline,
			Identifier sprite,
			int spriteWidth,
			int spriteHeight,
			int u0,
			int v0,
			float x,
			float y,
			float width,
			float height,
			int color) {
		if (width == 0 || height == 0) {
			return;
		}
		color = Overlay.applyAlpha(color, opacity());
		sprite = IThemeHelper.get().theme().mapSprite(sprite);
		TextureAtlasSprite textureAtlasSprite = graphics.guiSprites.getSprite(sprite);
		this.blitSprite(
				graphics,
				renderPipeline,
				textureAtlasSprite,
				spriteWidth,
				spriteHeight,
				u0,
				v0,
				width,
				height,
				x,
				y,
				width,
				height,
				color);
	}
}
