package dev.onex.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.sound.SoundEvents;

/** The few client-side changes ONEX makes to the game, each of them undone when disabled. */
final class GameEffects {
    private final Onex onex;
    private boolean addedNightVision;
    private Object savedParticles;

    GameEffects(Onex onex) { this.onex = onex; }

    void tick(MinecraftClient client) {
        fullbright(client);
        particles(client);
    }

    private void fullbright(MinecraftClient client) {
        if (client.player == null) {
            addedNightVision = false;
            return;
        }
        if (onex.modules.get("fullbright").enabled()) {
            if (!client.player.hasStatusEffect(StatusEffects.NIGHT_VISION)) {
                client.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION,
                        StatusEffectInstance.INFINITE, 0, false, false, false));
                addedNightVision = true;
            }
        } else if (addedNightVision) {
            client.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
            addedNightVision = false;
        }
    }

    private void particles(MinecraftClient client) {
        Module module = onex.modules.get("particles");
        SimpleOption<?> option = client.options.getParticles();
        if (module.enabled()) {
            if (savedParticles == null) savedParticles = option.getValue();
            // vanilla order is ALL, DECREASED, MINIMAL
            Object[] values = ((Enum<?>) savedParticles).getDeclaringClass().getEnumConstants();
            int index = switch (module.choice("amount")) {
                case "All" -> 0;
                case "Decreased" -> 1;
                default -> 2;
            };
            set(option, values[index]);
        } else if (savedParticles != null) {
            set(option, savedParticles);
            savedParticles = null;
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> void set(SimpleOption<T> option, Object value) {
        if (option.getValue() != value) option.setValue((T) value);
    }

    void restore(MinecraftClient client) {
        if (savedParticles != null) {
            set(client.options.getParticles(), savedParticles);
            savedParticles = null;
            client.options.write();
        }
    }

    void clickSound() {
        float volume = (float) onex.global.volume.value;
        if (volume > 0) {
            MinecraftClient.getInstance().getSoundManager()
                    .play(PositionedSoundInstance.ui(SoundEvents.UI_BUTTON_CLICK.value(), 1.0f, volume));
        }
    }
}
