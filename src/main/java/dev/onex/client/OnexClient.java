package dev.onex.client;

import dev.onex.config.ConfigManager;
import dev.onex.events.Events;
import dev.onex.gui.ClickGui;
import dev.onex.hud.HudRenderer;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Fabric entry point. Everything that touches Minecraft lives in this package. */
public final class OnexClient implements ClientModInitializer {
    private static final Logger LOG = LoggerFactory.getLogger("onexclient");

    private final Onex onex = new Onex();
    private final HudRenderer hud = new HudRenderer(onex);
    private final GameReader reader = new GameReader(onex.state);
    private final GameEffects effects = new GameEffects(onex);
    private final Set<Integer> held = new HashSet<>();
    private ConfigManager config;
    private ClickGui clickGui;
    private KeyBinding openKey;
    private boolean useWasDown, wasInWorld;

    @Override
    public void onInitializeClient() {
        config = new ConfigManager(onex, FabricLoader.getInstance().getConfigDir().resolve("onexclient"));
        if (!config.load()) LOG.info("No readable ONEX configuration, using defaults");

        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.onexclient.open",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, KeyBinding.Category.MISC));
        clickGui = new ClickGui(onex, config, new ClickGui.Host() {
            @Override public String keyName(int code) {
                return InputUtil.Type.KEYSYM.createFromCode(code).getLocalizedText().getString();
            }
            @Override public void openHudEditor() {
                MinecraftClient.getInstance().setScreen(new HudEditorScreen(onex, config));
            }
            @Override public void close() {
                MinecraftClient.getInstance().setScreen(null);
            }
            @Override public void clickSound() {
                effects.clickSound();
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        ClientPreAttackCallback.EVENT.register((client, player, clickCount) -> {
            for (int i = 0; i < clickCount; i++) onex.events.post(new Events.LeftClick(System.currentTimeMillis()));
            return false;
        });
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient()) onex.events.post(new Events.Attack(entity.getId(), System.currentTimeMillis()));
            return ActionResult.PASS;
        });
        HudElementRegistry.addLast(Identifier.of("onexclient", "hud"), (context, tickCounter) -> renderHud(context));
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (context, tickCounter) -> {
            if (onex.modules.get("crosshair").enabled() && MinecraftClient.getInstance().options.getPerspective().isFirstPerson()) {
                hud.crosshair(new McCanvas(context), context.getScaledWindowWidth(), context.getScaledWindowHeight());
            } else {
                vanilla.render(context, tickCounter);
            }
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            effects.restore(client);
            config.save();
        });
    }

    private void tick(MinecraftClient client) {
        long now = System.currentTimeMillis();
        reader.read(client);
        onex.events.post(new Events.Tick(onex.state, now));
        effects.tick(client);

        boolean inWorld = client.player != null;
        if (wasInWorld && !inWorld) config.save();
        wasInWorld = inWorld;

        while (openKey.wasPressed()) {
            if (client.currentScreen == null) {
                clickGui.opened();
                client.setScreen(new ClickGuiScreen(clickGui, config, openKey));
            }
        }
        moduleKeys(client, now);

        boolean useDown = client.currentScreen == null && client.options.useKey.isPressed();
        if (useDown && !useWasDown) onex.events.post(new Events.RightClick(now));
        useWasDown = useDown;
    }

    private void moduleKeys(MinecraftClient client, long now) {
        for (Module m : onex.modules.all()) {
            if (m.key == Module.NO_KEY || (m.mode != null && m.mode != onex.modules.activeMode)) continue;
            if (!InputUtil.isKeyPressed(client.getWindow(), m.key)) continue;
            // a key held while a screen is open must not fire when the screen closes
            if (!held.contains(m.key) && client.currentScreen == null) {
                m.toggle();
                Module notes = onex.modules.get("notifications");
                if (notes.enabled()) {
                    onex.notifications.push(m.name + (m.enabled() ? " enabled" : " disabled"), now,
                            (long) notes.number("seconds") * 1000);
                }
            }
        }
        held.clear();
        for (Module m : onex.modules.all()) {
            if (m.key != Module.NO_KEY && InputUtil.isKeyPressed(client.getWindow(), m.key)) held.add(m.key);
        }
    }

    private void renderHud(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden || client.currentScreen instanceof HudEditorScreen
                || client.getDebugHud().shouldShowDebugHud()) return;
        reader.readCamera(client);
        onex.now = System.currentTimeMillis();
        McCanvas canvas = new McCanvas(context);
        int w = context.getScaledWindowWidth(), h = context.getScaledWindowHeight();
        hud.overlays(canvas, w, h);
        hud.panels(canvas, w, h, false);
        hud.notifications(canvas, w, h);
    }
}
