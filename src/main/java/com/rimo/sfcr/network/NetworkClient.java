package com.rimo.sfcr.network;

import com.rimo.sfcr.api.Weather;
import com.rimo.sfcr.config.Config;
import com.rimo.sfcr.config.SharedConfig;
import com.rimo.sfcr.core.Renderer;
import com.rimo.sfcr.loaders.AbstractPlatform;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;

import static com.rimo.sfcr.Common.*;
import static com.rimo.sfcr.Client.*;

public final class NetworkClient {
	public void handleDimensionPayload(DimensionPayload payload) {
		Identifier name = payload.id();
		SharedConfig config = payload.config();
		long seed = payload.seed();
		hasServer = true;
		if (config != null && CONFIG.isEnableServer()) {
			CONFIG.set(config);
			if (! Minecraft.getInstance().isLocalServer())  //singleplayer override itself? ur joking...
				isConfigHasBeenOverride = true;
			isCustomDimensionConfig = ! name.equals(Config.OVERWORLD);
			if (CONFIG.isEnableDebug())
				LOGGER.info("{} receive sharedConfig of '{}'", MOD_ID, name);
		} else {
			isCustomDimensionConfig = CONFIG.load(name);  //Client trying to load dimension config if server not send...
			isConfigHasBeenOverride = false;
			if (CONFIG.isEnableDebug())
				LOGGER.info("{} receive dimension id '{}'", MOD_ID, name);
		}
		Renderer.sampler.set(seed, CONFIG);
	}

	public void handleWeatherPayload(WeatherPayload payload) {
		Weather weather = payload.weather();
		WEATHER_BROADCAST_LISTENER.notifyAll(weather);   // push the received Weather to registered triggers
		if (CONFIG.isEnableDebug())
			LOGGER.info("{} receive weather: {}", MOD_ID, weather);
	}

	//upload request receiver & shared config sender
	public void handleUploadRequestPayload() {
		Level level = Minecraft.getInstance().level;
		if (level == null)
			return;
		Identifier name = level.dimension().identifier();
		AbstractPlatform.getInstance().sendToServer(new DimensionPayload(
				name,
				new SharedConfig(name).set(CONFIG),
				0L
		));
		if (CONFIG.isEnableDebug())
			LOGGER.info("{} send current config to server", MOD_ID);
	}
}
