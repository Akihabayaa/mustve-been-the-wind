package com.example.dynamicwind.client;

import com.example.dynamicwind.*;
import com.example.dynamicwind.api.WindApi;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import java.util.Arrays;

/** Disposable superflat world, default gameplay config. Only loaded by the integration init script. */
public final class WindIntegration implements FabricClientGameTest {
    private static volatile GameplayWind.Policy received;
    private static volatile double sink;

    @Override
    @SuppressWarnings("unchecked")
    public void runTest(ClientGameTestContext context) {
        var type = GameplayWind.Policy.TYPE;
        var receiver = (ClientPlayNetworking.PlayPayloadHandler<GameplayWind.Policy>)
            ClientPlayNetworking.unregisterGlobalReceiver(type.id());
        ClientPlayNetworking.registerGlobalReceiver(type, (packet, ctx) -> {
            received = packet;
            receiver.receive(packet, ctx);
        });
        try (var world = context.worldBuilder().create()) {
            context.waitTicks(45);
            if (received == null || received.disabled() != GameplayWind.disabledMask()) {
                throw new AssertionError("Server join policy missing or inconsistent");
            }
            System.out.println("Wind integration received " + received);
            var server = context.computeOnClient(mc -> mc.getSingleplayerServer());
            var center = context.computeOnClient(mc -> mc.player.blockPosition().offset(6, 2, 0));
            WindField.setOverride(Wind.forced(20, 90, false, false));
            var room = server.submit(() -> {
                var level = server.overworld();
                for (int x = -3; x <= 3; x++) {
                    for (int z = -3; z <= 3; z++) {
                        for (int y = -2; y <= 2; y++) {
                            if (Math.abs(x) == 3 || Math.abs(z) == 3 || Math.abs(y) == 2) {
                                level.setBlockAndUpdate(center.offset(x, y, z), Blocks.STONE.defaultBlockState());
                            }
                        }
                    }
                }
            });
            context.waitFor(mc -> room.isDone());
            room.join();
            for (var block : new net.minecraft.world.level.block.Block[]{Blocks.GLASS, Blocks.AIR, Blocks.GLASS_PANE}) {
                var edit = server.submit(() -> server.overworld().setBlockAndUpdate(center.west(3), block.defaultBlockState()));
                context.waitFor(mc -> edit.isDone() && mc.level.getBlockState(center.west(3)).is(block));
                edit.join();
                context.waitTicks(12);
                var remote = server.submit(() -> WindApi.local(server.overworld(), center));
                context.waitFor(mc -> remote.isDone());
                var local = context.computeOnClient(mc -> WindApi.local(mc.level, center));
                System.out.println("Wind integration " + block + " client=" + local + " server=" + remote.join());
                if ((block == Blocks.AIR) != (local.speed() > 0) || local.speed() >= 20
                        || Math.abs(local.speed() - remote.join().speed()) > 0.1) {
                    throw new AssertionError("Window exposure mismatch");
                }
            }
            var passage = center.south(9);
            for (boolean roof : new boolean[]{false, true}) {
                var build = server.submit(() -> {
                    var level = server.overworld();
                    for (int x = -8; x <= 8; x++) {
                        for (int z = -2; z <= 2; z++) {
                            for (int y = -2; y <= 2; y++) {
                                if (Math.abs(z) == 2 || y == -2 || (roof && y == 2)) {
                                    level.setBlockAndUpdate(passage.offset(x, y, z), Blocks.STONE.defaultBlockState());
                                }
                            }
                        }
                    }
                });
                context.waitFor(mc -> build.isDone());
                build.join();
                context.waitTicks(15);
                var remote = server.submit(() -> WindApi.local(server.overworld(), passage));
                context.waitFor(mc -> remote.isDone());
                var local = context.computeOnClient(mc -> WindApi.local(mc.level, passage));
                System.out.println("Wind integration roof=" + roof + " client=" + local + " server=" + remote.join());
                if (!local.equals(remote.join()) || local.speed() <= 20 || (roof && local.south() != 0)) {
                    throw new AssertionError("Passage flow mismatch");
                }
            }
            WindField.setOverride(null);
            try {
                context.runOnClient(mc -> profile(mc.level, center));
            } catch (ReflectiveOperationException ex) {
                throw new AssertionError(ex);
            }
            context.setScreen(() -> new WindScreen(null));
            context.waitTicks(4);
            context.setScreen(() -> new ForecastScreen(null));
            context.waitTicks(12);
            context.takeScreenshot("wind-map");
            context.setScreen(() -> null);
            context.waitTicks(3);
            var field = server.submit(() -> {
                var pl = server.overworld().players().getFirst();
                var src = server.createCommandSourceStack().withPosition(pl.position());
                for (String command : new String[]{"time set noon", "fill ~-3 ~-1 ~2 ~2 ~-1 ~5 farmland[moisture=7]",
                        "fill ~-3 ~ ~2 ~2 ~ ~5 wheat[age=7]", "fill ~-3 ~ ~4 ~2 ~ ~4 short_grass"}) {
                    server.getCommands().performPrefixedCommand(src, command);
                }
            });
            context.waitFor(mc -> field.isDone());
            field.join();
            WindField.setOverride(Wind.forced(32, 90, false, false));
            boolean arrows = context.computeOnClient(mc -> WindSettings.INSTANCE.arrows);
            try {
                context.runOnClient(mc -> {
                    WindSettings.INSTANCE.arrows = false;
                    mc.player.setYRot(0);
                    mc.player.setXRot(15);
                });
                context.waitFor(mc -> mc.level.getBlockState(mc.player.blockPosition().south(3)).is(Blocks.WHEAT));
                context.waitTicks(120);
                context.runOnClient(mc -> {
                    if (!mc.level.getBlockState(mc.player.blockPosition().south(3)).is(Blocks.WHEAT)) {
                        throw new AssertionError("Wheat missing from the test field");
                    }
                });
                context.takeScreenshot("wind-wheat-a");
                context.waitTicks(12);
                context.takeScreenshot("wind-wheat-b");
            } finally {
                context.runOnClient(mc -> WindSettings.INSTANCE.arrows = arrows);
            }
        } finally {
            WindField.setOverride(null);
            ClientPlayNetworking.unregisterGlobalReceiver(type.id());
            ClientPlayNetworking.registerGlobalReceiver(type, receiver);
        }
    }

    private static void profile(Level level, BlockPos center) throws ReflectiveOperationException {
        var field = Class.forName("com.example.dynamicwind.StructureWind").getDeclaredField("CACHE");
        field.setAccessible(true);
        var cache = (ThreadLocal<?>) field.get(null);
        var points = new BlockPos[256];
        for (int i = 0; i < points.length; i++) points[i] = center.offset(i % 16 - 8, 0, i / 16 - 8);
        for (String mode : new String[]{"regional", "cold", "warm"}) {
            long[] times = new long[101];
            for (int round = -150; round < times.length; round++) {
                if (mode.equals("cold")) {
                    cache.remove();
                    // Allocate the new cache outside the timed interval.
                    WindApi.local(level, center.above(8));
                }
                double sum = 0;
                long start = System.nanoTime();
                for (var pos : points) {
                    var wind = mode.equals("regional") ? WindApi.forecast(level, pos, 0) : WindApi.local(level, pos);
                    sum += wind.speed();
                }
                if (round >= 0) times[round] = System.nanoTime() - start;
                sink = sum;
            }
            Arrays.sort(times);
            System.out.printf("Wind profile %s 256 queries median=%.3f ms p95=%.3f ms%n",
                mode, times[50] / 1e6, times[95] / 1e6);
        }
    }
}
