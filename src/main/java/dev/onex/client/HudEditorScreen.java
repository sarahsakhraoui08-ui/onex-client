package dev.onex.client;

import dev.onex.config.ConfigManager;
import dev.onex.hud.HudEditor;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

final class HudEditorScreen extends Screen {
    private final HudEditor editor;
    private final ConfigManager config;

    HudEditorScreen(Onex onex, ConfigManager config) {
        super(Text.literal("ONEX HUD Editor"));
        this.config = config;
        this.editor = new HudEditor(onex, config::save, config::load, this::close);
    }

    @Override public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // the editor draws its own dimming so that preview mode shows the plain game
    }

    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        editor.render(new McCanvas(context), width, height, mouseX, mouseY);
    }

    @Override public boolean mouseClicked(Click click, boolean doubled) {
        editor.mouseDown(click.x(), click.y(), click.button());
        return true;
    }

    @Override public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        editor.mouseDrag(click.x(), click.y());
        return true;
    }

    @Override public boolean mouseReleased(Click click) {
        editor.mouseUp();
        return true;
    }

    @Override public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        editor.scroll(mouseX, mouseY, vertical);
        return true;
    }

    @Override public boolean keyPressed(KeyInput input) {
        if (editor.previewing()) {
            editor.key();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override public boolean shouldPause() { return false; }
    @Override public void removed() { config.save(); }
}
