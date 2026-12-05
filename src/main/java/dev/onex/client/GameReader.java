package dev.onex.client;

import dev.onex.utilities.GameState;
import dev.onex.utilities.ItemInfo;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.Camera;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Copies what the HUD needs out of the game into the plain GameState. */
final class GameReader {
    private static final double ENTITY_RANGE = 64;
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private final GameState s;
    private int ticks;

    GameReader(GameState state) {
        this.s = state;
        s.javaVersion = System.getProperty("java.version");
        s.gameVersion = version("minecraft");
        s.loaderVersion = version("fabricloader");
        s.modCount = FabricLoader.getInstance().getAllMods().size();
    }

    private static String version(String mod) {
        return FabricLoader.getInstance().getModContainer(mod)
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");
    }

    void readCamera(MinecraftClient client) {
        Camera camera = client.gameRenderer.getCamera();
        Vec3d pos = camera.getCameraPos();
        s.camX = pos.x;
        s.camY = pos.y;
        s.camZ = pos.z;
        s.camYaw = camera.getYaw();
        s.camPitch = camera.getPitch();
        // FOV effects such as sprinting are not included, so overlays can drift slightly while they apply
        s.fov = client.options.getFov().getValue();
    }

    void read(MinecraftClient client) {
        ClientPlayerEntity p = client.player;
        ClientWorld world = client.world;
        s.inWorld = p != null && world != null;
        if (!s.inWorld) {
            s.entities.clear();
            s.target = null;
            return;
        }
        s.singleplayer = client.isInSingleplayer();
        s.x = p.getX();
        s.y = p.getY();
        s.z = p.getZ();
        Vec3d v = p.getVelocity();
        s.velX = v.x;
        s.velY = v.y;
        s.velZ = v.z;
        s.yaw = p.getYaw();
        s.pitch = p.getPitch();
        s.onGround = p.isOnGround();
        s.sprinting = p.isSprinting();
        s.sneaking = p.isSneaking();
        s.gliding = p.isGliding();
        s.usingItem = p.isUsingItem();
        s.useTicks = p.getItemUseTime();
        s.blocking = p.isBlocking();
        s.fallDistance = p.fallDistance;
        s.health = p.getHealth();
        s.maxHealth = p.getMaxHealth();
        s.absorption = p.getAbsorptionAmount();
        s.food = p.getHungerManager().getFoodLevel();
        s.saturation = p.getHungerManager().getSaturationLevel();
        s.attackCooldown = p.getAttackCooldownProgress(0);
        s.itemCooldown = p.getItemCooldownManager().getCooldownProgress(p.getMainHandStack(), 0);

        s.mainHand = item(p.getMainHandStack());
        s.offHand = item(p.getOffHandStack());
        for (int i = 0; i < ARMOR.length; i++) s.armor[i] = item(p.getEquippedStack(ARMOR[i]));
        s.inventory.clear();
        for (int i = 0; i < 36; i++) s.inventory.add(item(p.getInventory().getStack(i)));

        s.effects.clear();
        for (StatusEffectInstance effect : p.getStatusEffects()) {
            // skip the hidden night vision that Fullbright adds
            if (!effect.shouldShowIcon() && effect.isInfinite()) continue;
            s.effects.add(new GameState.Effect(effect.getEffectType().value().getName().getString(),
                    effect.getAmplifier(), effect.isInfinite() ? -1 : effect.getDuration()));
        }

        readEntities(client, world, p);
        readWorld(client, world, p);
        if (ticks++ % 10 == 0) readSlow(client, p);
    }

    private void readEntities(MinecraftClient client, ClientWorld world, ClientPlayerEntity p) {
        s.entities.clear();
        s.target = null;
        int total = 0;
        for (Entity e : world.getEntities()) {
            if (e == p) continue;
            total++;
            double distance = p.distanceTo(e);
            if (distance > ENTITY_RANGE) continue;
            String type = Registries.ENTITY_TYPE.getId(e.getType()).getPath();
            float health = 0, max = 0;
            boolean blocking = false;
            String name = e.getName().getString();
            if (e instanceof LivingEntity living) {
                health = living.getHealth();
                max = living.getMaxHealth();
                blocking = living.isBlocking();
            } else if (e instanceof ItemEntity dropped) {
                name = dropped.getStack().getCount() + "x " + dropped.getStack().getName().getString();
            }
            // line of sight is a ray cast, so only do it for the entity kinds that get overlays
            boolean visible = (max > 0 || type.endsWith("minecart") || type.equals("end_crystal"))
                    && !e.isInvisible() && p.canSee(e);
            GameState.Entity info = new GameState.Entity(e.getId(), name, type, e.getX(), e.getY(), e.getZ(),
                    e.getHeight(), health, max, distance, visible, blocking);
            s.entities.add(info);
            if (e == client.targetedEntity && max > 0) s.target = info;
        }
        s.entityCount = total;
    }

    private void readWorld(MinecraftClient client, ClientWorld world, ClientPlayerEntity p) {
        BlockPos pos = p.getBlockPos();
        s.biome = world.getBiome(pos).getKey().map(k -> k.getValue().getPath()).orElse("unknown");
        s.light = world.getLightLevel(pos);
        s.dayTime = world.getTimeOfDay();
        s.weather = world.isThundering() ? "Thunder" : world.isRaining() ? "Rain" : "Clear";
        s.dimension = world.getRegistryKey().getValue().getPath();
        s.difficulty = world.getDifficulty().getName();
        s.block = "-";
        s.blockId = "";
        s.blockPos = "-";
        s.blockTopClear = false;
        HitResult hit = client.crosshairTarget;
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos at = blockHit.getBlockPos();
            BlockState state = world.getBlockState(at);
            s.blockId = Registries.BLOCK.getId(state.getBlock()).getPath();
            s.block = state.getBlock().getName().getString();
            s.blockPos = at.getX() + " " + at.getY() + " " + at.getZ();
            s.blockTopClear = world.getBlockState(at.up()).isAir();
        }
    }

    private void readSlow(MinecraftClient client, ClientPlayerEntity p) {
        s.fps = client.getCurrentFps();
        Runtime r = Runtime.getRuntime();
        s.memory = (r.totalMemory() - r.freeMemory()) / 1048576 + " / " + r.maxMemory() / 1048576 + " MB";
        ClientPlayNetworkHandler handler = client.getNetworkHandler();
        if (handler == null) return;
        PlayerListEntry entry = handler.getPlayerListEntry(p.getUuid());
        s.ping = entry == null ? 0 : entry.getLatency();
        s.serverBrand = handler.getBrand() == null ? "unknown" : handler.getBrand();
        s.serverType = client.isInSingleplayer() ? "Integrated server" : "Remote server";
        s.packetsIn = handler.getConnection().getAveragePacketsReceived();
        s.packetsOut = handler.getConnection().getAveragePacketsSent();
    }

    private static ItemInfo item(ItemStack stack) {
        if (stack.isEmpty()) return ItemInfo.EMPTY;
        Map<String, Integer> enchantments = new HashMap<>();
        ItemEnchantmentsComponent component = stack.getOrDefault(DataComponentTypes.ENCHANTMENTS, ItemEnchantmentsComponent.DEFAULT);
        for (RegistryEntry<Enchantment> e : component.getEnchantments()) {
            e.getKey().ifPresent(k -> enchantments.put(k.getValue().getPath(), component.getLevel(e)));
        }
        return new ItemInfo(Registries.ITEM.getId(stack.getItem()).getPath(), stack.getName().getString(), stack.getCount(),
                stack.isDamageable() ? stack.getDamage() : 0, stack.isDamageable() ? stack.getMaxDamage() : 0,
                enchantments, stack.copy());
    }
}
