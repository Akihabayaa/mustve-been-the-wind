package com.example.dynamicwind.client;

import com.example.dynamicwind.MustVeBeenTheWind;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import com.mojang.blaze3d.platform.InputConstants;

public class MustVeBeenTheWindClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		WindPolicyClient.init();
		var category = KeyMapping.Category.register(MustVeBeenTheWind.id("wind"));
		var menu = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.mustve-been-the-wind.settings", InputConstants.KEY_K, category));
		var hud = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.mustve-been-the-wind.hud", InputConstants.KEY_J, category));
		var forecast = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.mustve-been-the-wind.forecast", InputConstants.KEY_M, category));
		HudElementRegistry.addLast(MustVeBeenTheWind.id("wind_readout"),
			(graphics, delta) -> WindDebug.hud(graphics));
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			WindControls.checkSession(client);
			while (forecast.consumeClick()) {
				if (client.gui.screen() == null && client.level != null) client.gui.setScreen(new ForecastScreen(null));
			}
			while (menu.consumeClick()) {
				if (client.gui.screen() == null) client.gui.setScreen(new WindScreen(null));
			}
			while (hud.consumeClick()) {
				WindSettings settings = WindSettings.INSTANCE;
				settings.hud = !settings.hud;
				settings.save();
			}
			WindDebug.arrows(client);
			WindEffects.tick(client);
			WindParticles.tick(client);
			WindWeather.tick(client);
			WindBiomes.tick(client);
			WindAudio.tick(client);
			Speedometer.tick(client);
		});
	}
}
