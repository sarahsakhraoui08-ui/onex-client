package dev.onex.client;

import dev.onex.config.ConfigManager;
import dev.onex.gui.ClickGui;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.text.Text;

final class ClickGuiScreen extends Screen {
    private final ClickGui gui;
    private final ConfigManager config;
    private final KeyBinding openKey;

    ClickGuiScreen(ClickGui gui, ConfigManager config, KeyBinding openKey) {
        super(Text.literal("ONEX CLIENT"));
        this.gui = gui;
        this.config = config;
        this.openKey = openKey;
    }

    @Override public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x70000000);
    }

    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        gui.render(new McCanvas(context), width, height, mouseX, mouseY, System.currentTimeMillis());
    }

    @Override public boolean mouseClicked(Click click, boolean doubled) {
        gui.mouseDown(click.x(), click.y(), click.button());
        return true;
    }

    @Override public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        gui.scroll(vertical);
        return true;
    }

    @Override public boolean keyPressed(KeyInput input) {
        int open = KeyBindingHelper.getBoundKeyOf(openKey).getCode();
        return gui.key(input.key(), open) || super.keyPressed(input);
    }

    @Override public boolean charTyped(CharInput input) {
        gui.type(input.asString());
        return true;
    }

    /** ClickGui handles Escape itself so that it can cancel text entry and key capture first. */
    @Override public boolean shouldCloseOnEsc() { return false; }
    @Override public boolean shouldPause() { return false; }

    @Override public void removed() { config.save(); }
}
