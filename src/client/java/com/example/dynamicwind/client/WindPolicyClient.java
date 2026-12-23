package com.example.dynamicwind.client;

import com.example.dynamicwind.GameplayWind;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

final class WindPolicyClient {
    static void init() {
        ClientPlayNetworking.registerGlobalReceiver(GameplayWind.Policy.TYPE, (policy, context) -> {
            // The integrated server already shares settings with its owner and updates them live.
            if (!context.client().hasSingleplayerServer()) GameplayWind.useRemotePolicy(policy);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> GameplayWind.useRemotePolicy(null));
    }
}
