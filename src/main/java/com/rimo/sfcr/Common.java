package com.rimo.sfcr;

import com.rimo.sfcr.core.DimensionCache;
import com.rimo.sfcr.event.EventServer;
import com.rimo.sfcr.network.NetworkServer;
import com.rimo.sfcr.api.Weather;
import com.rimo.sfcr.config.Config;
import com.rimo.sfcr.core.AbstractSeasonCompat;
import com.rimo.sfcr.core.DensityData;
import com.rimo.sfcr.event.WeatherBroadcast;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.BiConsumer;

public class Common {
	public static final String MOD_ID = "sfcr";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	public static final Config CONFIG = Config.getInstance();
	public static final DensityData DENSITY_DATA = new DensityData(CONFIG);

	public static final WeatherBroadcast WEATHER_BROADCAST = new WeatherBroadcast();
	public static final NetworkServer NETWORK = new NetworkServer();
	public static final EventServer EVENT = new EventServer();
	public static final DimensionCache DIMENSION = new DimensionCache();

	public static AbstractSeasonCompat seasonHandler = AbstractSeasonCompat.getInstance(CONFIG);
	// Built-in broadcast trigger
	public static final BiConsumer<MinecraftServer, Weather> BROADCAST_ACTION = (server, predicted) -> {
		DENSITY_DATA.setNextWeather(predicted);
		NETWORK.sendWeatherPayload(server, predicted);
	};

	public static void init() {
		WEATHER_BROADCAST.register(CONFIG.getWeatherPreDetectTime(), BROADCAST_ACTION);
	}

	public static long getSeed(ServerLevel level) {
		return level.getSeed() >> 5 & 0x7FFFFFFFFFFFFFFFL;  // don't send actually seed for anti-cheat
	}

	//Debug
	public static void exceptionCatcher(Exception e) {
		StringBuilder text = new StringBuilder(MOD_ID + " got an error:\n" + e.toString());
		for (StackTraceElement i : e.getStackTrace()) {
			text.append("\n    at ").append(i.toString());
		}
		LOGGER.error(text.toString());
	}
}
