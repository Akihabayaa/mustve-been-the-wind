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
    private static Path file;
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    private record Settings(boolean projectiles, boolean fire, boolean items, Boolean flight, Boolean uplift,
                            Set<WindRule> disabled) {
        Settings {
            disabled = disabled == null ? Set.of() : Set.copyOf(disabled);
        }
    }
    private static final Settings DEFAULTS = new Settings(false, false, false, true, true, Set.of());
    private static volatile Policy local = policy(DEFAULTS);
    private static volatile Policy remote;

    /** Read-only play payload. Only clients advertising this channel receive it. */
    public record Policy(boolean projectiles, boolean fire, boolean items, boolean flight, boolean uplift, int disabled)
            implements CustomPacketPayload {
        public static final Type<Policy> TYPE = new Type<>(MustVeBeenTheWind.id("gameplay_policy"));
        static final StreamCodec<RegistryFriendlyByteBuf, Policy> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, Policy::projectiles, ByteBufCodecs.BOOL, Policy::fire,
            ByteBufCodecs.BOOL, Policy::items, ByteBufCodecs.BOOL, Policy::flight,
            ByteBufCodecs.BOOL, Policy::uplift, ByteBufCodecs.INT, Policy::disabled, Policy::new);

        @Override public Type<Policy> type() { return TYPE; }
    }

    public static void init() {
        loadConfig(FabricLoader.getInstance().getConfigDir().resolve("mustve-been-the-wind-gameplay.json"));
        PayloadTypeRegistry.clientboundPlay().register(Policy.TYPE, Policy.CODEC);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (!ServerPlayNetworking.canSend(handler, Policy.TYPE)) return;
            boolean optional = server.isDedicatedServer() || !server.isPublished();
            ServerPlayNetworking.send(handler.player, serverPolicy(optional));
        });
    }

    public static void useRemotePolicy(Policy policy) {
        remote = policy;
    }

    private GameplayWind() {}

    static Policy serverPolicy(boolean optional) {
        Policy p = local;
        return optional ? p : new Policy(false, false, false, p.flight(), p.uplift(), p.disabled());
    }

    // Compile JSON rule names into the wire format once, outside the sampling path.
    private static Policy policy(Settings value) {
        return new Policy(value.projectiles(), value.fire(), value.items(), value.flight(), value.uplift(),
            WindRule.mask(value.disabled()));
    }

    static void loadConfig(Path path) {
        file = path;
        local = policy(load());
    }

    private static Settings load() {
        if (!Files.exists(file)) {
            save(DEFAULTS);
            return DEFAULTS;
        }
        try (var reader = Files.newBufferedReader(file)) {
            var loaded = JSON.fromJson(reader, Settings.class);
            if (loaded == null) return DEFAULTS;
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
            return DEFAULTS;
        }
    }

    private static void save(Settings value) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, JSON.toJson(value));
        } catch (IOException ex) {
            MustVeBeenTheWind.LOGGER.warn("Could not save gameplay wind preferences", ex);
        }
    }

    private static Policy effective() {
        Policy p = remote;
        return p == null ? local : p;
    }

    private static void update(Policy next) {
        if (remote != null) return;
        local = next;
        var disabled = EnumSet.noneOf(WindRule.class);
        for (var rule : WindRule.values()) if (!rule.enabled(next.disabled())) disabled.add(rule);
        save(new Settings(next.projectiles(), next.fire(), next.items(), next.flight(), next.uplift(), disabled));
    }

    public static boolean projectiles() { return effective().projectiles(); }
    public static boolean fire() { return effective().fire(); }
    public static boolean items() { return effective().items(); }
    public static boolean flight() { return effective().flight(); }
    public static boolean uplift() { return effective().uplift(); }
    public static int disabledMask() { return effective().disabled(); }

    public static void setProjectiles(boolean value) {
        update(new Policy(value, fire(), items(), flight(), uplift(), disabledMask()));
    }

    public static void setFire(boolean value) {
        update(new Policy(projectiles(), value, items(), flight(), uplift(), disabledMask()));
    }

    public static void setItems(boolean value) {
        update(new Policy(projectiles(), fire(), value, flight(), uplift(), disabledMask()));
    }

    public static void setFlight(boolean value) {
        update(new Policy(projectiles(), fire(), items(), value, uplift(), disabledMask()));
    }

    public static void setUplift(boolean value) {
        update(new Policy(projectiles(), fire(), items(), flight(), value, disabledMask()));
    }

    public static boolean enabled(WindRule rule) {
        return rule.enabled(disabledMask());
    }

    public static void toggle(WindRule rule) {
        update(new Policy(projectiles(), fire(), items(), flight(), uplift(), disabledMask() ^ (1 << rule.ordinal())));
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
