package com.example.dynamicwind;

import com.example.dynamicwind.GameplayWind.Policy;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;

import java.nio.file.Files;

/** In-process join, policy replacement and disconnect using the production play codec. */
public final class WindSyncChecks {
    public static void main(String[] args) throws Exception {
        var dir = Files.createTempDirectory("wind-policy-");
        var server = dir.resolve("server.json");
        var client = dir.resolve("client.json");
        try {
            GameplayWind.loadConfig(server);
            GameplayWind.setProjectiles(true);
            GameplayWind.setFire(true);
            GameplayWind.setItems(true);
            GameplayWind.setUplift(false);
            for (WindRule rule : WindRule.values()) {
                if (!rule.enabled(WindRule.STRUCTURE_MASK)) GameplayWind.toggle(rule);
            }
            GameplayWind.loadConfig(server);
            Policy dedicated = GameplayWind.serverPolicy(true);
            Policy lan = GameplayWind.serverPolicy(false);
            check(dedicated.equals(new Policy(true, true, true, true, false, 0x3f000)), "dedicated policy");
            check(lan.equals(new Policy(false, false, false, true, false, 0x3f000)), "LAN restrictions");

            GameplayWind.loadConfig(client);
            GameplayWind.toggle(WindRule.WEATHER);
            String saved = Files.readString(client);
            Policy local = new Policy(false, false, false, true, true, 1);
            verify(local);
            join(dedicated);
            GameplayWind.toggle(WindRule.TUNNELS);
            GameplayWind.setFlight(false);
            verify(dedicated);
            GameplayWind.useRemotePolicy(null);
            verify(local);
            join(lan);

            // Pin the original wire order independently of WindRule.ordinal().
            String[] wire = ("WEATHER GUSTS HIGHWAYS THERMALS BIOMES ALTITUDE TERRAIN COASTS TEMPERATURE "
                + "PRESSURE CORIOLIS BELTS SHELTER PASSAGES OPENINGS COURTYARDS TUNNELS VORTICES").split(" ");
            check(WindRule.values().length <= Integer.SIZE, "policy mask capacity");
            check(wire.length == WindRule.values().length, "new rules must be appended to the wire format");
            for (int bit = 0; bit < wire.length; bit++) {
                var rule = WindRule.valueOf(wire[bit]);
                join(new Policy(true, false, true, false, true, 1 << bit));
                for (var other : WindRule.values()) {
                    check(GameplayWind.enabled(other) == (rule != other), "flag " + rule + " vs " + other);
                }
            }
            GameplayWind.useRemotePolicy(null);
            verify(local);
            check(saved.equals(Files.readString(client)), "remote settings leaked to disk");
            System.out.println("Wind sync checks passed for dedicated and LAN policies and "
                + WindRule.values().length + " individual flags.");
        } finally {
            GameplayWind.useRemotePolicy(null);
            Files.deleteIfExists(server);
            Files.deleteIfExists(client);
            Files.deleteIfExists(dir);
        }
    }

    private static void join(Policy expected) {
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            Policy.CODEC.encode(buf, expected);
            check(buf.readableBytes() == 9 && buf.getInt(5) == expected.disabled(), "policy wire layout");
            Policy received = Policy.CODEC.decode(buf);
            check(!buf.isReadable() && expected.equals(received), "policy payload");
            GameplayWind.useRemotePolicy(received);
            verify(expected);
        } finally {
            buf.release();
        }
    }

    private static void verify(Policy expected) {
        Policy actual = new Policy(GameplayWind.projectiles(), GameplayWind.fire(), GameplayWind.items(),
            GameplayWind.flight(), GameplayWind.uplift(), GameplayWind.disabledMask());
        check(expected.equals(actual), "expected " + expected + ", got " + actual);
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
