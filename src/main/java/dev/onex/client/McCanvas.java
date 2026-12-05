package dev.onex.client;

import dev.onex.utilities.Canvas;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

final class McCanvas implements Canvas {
    private static final Identifier LOGO = Identifier.of("onexclient", "textures/logo.png");
    private final DrawContext context;
    private final TextRenderer font = MinecraftClient.getInstance().textRenderer;

    McCanvas(DrawContext context) { this.context = context; }

    @Override public void fill(int x, int y, int w, int h, int argb) {
        if (w > 0 && h > 0) context.fill(x, y, x + w, y + h, argb);
    }
    @Override public void text(String text, int x, int y, int argb) { context.drawText(font, text, x, y, argb, false); }
    @Override public int textWidth(String text) { return font.getWidth(text); }
    @Override public void clip(int x, int y, int w, int h) { context.enableScissor(x, y, x + w, y + h); }
    @Override public void unclip() { context.disableScissor(); }
    @Override public void push(float x, float y, float scale) {
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(x, y);
        context.getMatrices().scale(scale, scale);
    }
    @Override public void pop() { context.getMatrices().popMatrix(); }
    @Override public void item(Object handle, int x, int y) {
        if (handle instanceof ItemStack stack) context.drawItem(stack, x, y);
    }
    @Override public void logo(int x, int y, int size) {
        context.drawTexture(RenderPipelines.GUI_TEXTURED, LOGO, x, y, 0, 0, size, size, size, size);
    }
}
