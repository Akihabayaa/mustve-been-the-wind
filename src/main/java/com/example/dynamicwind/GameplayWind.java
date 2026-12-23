package com.example.dynamicwind;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.Projectile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.Set;

/** Server-owned gameplay preferences. The integrated server shares its config with the local UI. */
public final class GameplayWind {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
        .resolve("mustve-been-the-wind-gameplay.json");
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    private record Settings(boolean projectiles, boolean fire, boolean items, Boolean flight, Boolean uplift,
                            Set<WindRule> disabled) {
        Settings {
            disabled = disabled == null ? Set.of() : Set.copyOf(disabled);
        }
    }
    private static volatile Settings settings = load();
    private static volatile Policy remote;

    /** Read-only play payload. Only clients advertising this channel receive it. */
    public record Policy(boolean projectiles, boolean fire, boolean items, boolean flight, boolean uplift, int disabled)
            implements CustomPacketPayload {
        public static final Type<Policy> TYPE = new Type<>(MustVeBeenTheWind.id("gameplay_policy"));
        private static final StreamCodec<RegistryFriendlyByteBuf, Policy> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, Policy::projectiles, ByteBufCodecs.BOOL, Policy::fire,
            ByteBufCodecs.BOOL, Policy::items, ByteBufCodecs.BOOL, Policy::flight,
            ByteBufCodecs.BOOL, Policy::uplift, ByteBufCodecs.INT, Policy::disabled, Policy::new);

        @Override public Type<Policy> type() { return TYPE; }
    }

    public static void init() {
        PayloadTypeRegistry.clientboundPlay().register(Policy.TYPE, Policy.CODEC);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (!ServerPlayNetworking.canSend(handler, Policy.TYPE)) return;
            boolean optional = server.isDedicatedServer() || !server.isPublished();
            Settings local = settings;
            ServerPlayNetworking.send(handler.player, new Policy(optional && local.projectiles(),
                optional && local.fire(), optional && local.items(), local.flight(), local.uplift(), WindRule.mask(local.disabled())));
        });
    }

    public static void useRemotePolicy(Policy policy) {
        remote = policy;
    }

    private GameplayWind() {}

    private static Settings load() {
        var defaults = new Settings(false, false, false, true, true, Set.of());
        if (!Files.exists(FILE)) {
            save(defaults);
            return defaults;
        }
        try (var reader = Files.newBufferedReader(FILE)) {
            var loaded = JSON.fromJson(reader, Settings.class);
            if (loaded == null) return defaults;
            // Older configs omit both Elytra switches. Preserve their original enabled behavior.
            if (loaded.flight() == null || loaded.uplift() == null) {
                var upgraded = new Settings(loaded.projectiles(), loaded.fire(), loaded.items(),
                    !Boolean.FALSE.equals(loaded.flight()), !Boolean.FALSE.equals(loaded.uplift()), loaded.disabled());
                save(upgraded);
                return upgraded;
            }
            return loaded;
        } catch (IOException | JsonParseException ex) {
            MustVeBeenTheWind.LOGGER.warn("Could not read gameplay wind preferences", ex);
            return defaults;
        }
    }

    private static void save(Settings value) {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, JSON.toJson(value));
        } catch (IOException ex) {
            MustVeBeenTheWind.LOGGER.warn("Could not save gameplay wind preferences", ex);
        }
    }

    public static boolean projectiles() { Policy p = remote; return p == null ? settings.projectiles() : p.projectiles(); }
    public static boolean fire() { Policy p = remote; return p == null ? settings.fire() : p.fire(); }
    public static boolean items() { Policy p = remote; return p == null ? settings.items() : p.items(); }
    public static boolean flight() { Policy p = remote; return p == null ? settings.flight() : p.flight(); }
    public static boolean uplift() { Policy p = remote; return p == null ? settings.uplift() : p.uplift(); }

    public static void setProjectiles(boolean value) {
        if (remote != null) return;
        settings = new Settings(value, fire(), items(), flight(), uplift(), settings.disabled());
        save(settings);
    }

    public static void setFire(boolean value) {
        if (remote != null) return;
        settings = new Settings(projectiles(), value, items(), flight(), uplift(), settings.disabled());
        save(settings);
    }

    public static void setItems(boolean value) {
        if (remote != null) return;
        settings = new Settings(projectiles(), fire(), value, flight(), uplift(), settings.disabled());
        save(settings);
    }

    public static void setFlight(boolean value) {
        if (remote != null) return;
        settings = new Settings(projectiles(), fire(), items(), value, uplift(), settings.disabled());
        save(settings);
    }

    public static void setUplift(boolean value) {
        if (remote != null) return;
        settings = new Settings(projectiles(), fire(), items(), flight(), value, settings.disabled());
        save(settings);
    }

    public static boolean enabled(WindRule rule) {
        Policy p = remote;
        return p == null ? !settings.disabled().contains(rule) : (p.disabled() & (1 << rule.ordinal())) == 0;
    }

    public static void toggle(WindRule rule) {
        if (remote != null) return;
        var disabled = EnumSet.noneOf(WindRule.class);
        disabled.addAll(settings.disabled());
        if (!disabled.remove(rule)) disabled.add(rule);
        settings = new Settings(projectiles(), fire(), items(), flight(), uplift(), disabled);
        save(settings);
    }

    public static boolean allowed(ServerLevel level) {
        var server = level.getServer();
        return server.isDedicatedServer() || !server.isPublished();
    }

    public static void deflect(Projectile projectile) {
        if (!projectiles() || !(projectile.level() instanceof ServerLevel level) || !allowed(level)
                || projectile.noPhysics || projectile.isInLava() || projectile.onGround()
                || projectile.getDeltaMovement().lengthSqr() < 1.0e-6) return;
        Wind wind = WindField.at(projectile, 0);
        if (wind == Wind.CALM) return;
        // Limit drift to 0.012 blocks/tick per tick, leaving the projectile's gravity intact.
        double factor = 0.004 / Math.max(1, wind.speed() / 30);
        projectile.setDeltaMovement(projectile.getDeltaMovement().add(
            wind.x() * factor, wind.lift() * 0.08, wind.z() * factor));
        projectile.needsSync = true;
    }
}
