package com.rimo.sfcr.event;

import com.rimo.sfcr.api.ApiDebug;
import com.rimo.sfcr.core.DimensionCache;
import com.rimo.sfcr.loaders.AbstractPlatform;
import com.rimo.sfcr.mixin.Plugin;
import com.rimo.sfcr.network.WeatherPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import static com.rimo.sfcr.Common.*;

public final class EventServer {
	public void onPlayerJoin(ServerPlayer player) {
		if (AbstractPlatform.getInstance().canReceive(player, WeatherPayload.TYPE)) {
			NETWORK.addPlayer(player);
		} else {
			return;
		}
		NETWORK.sendDimensionPayload(player, player.level());
	}

	public void onPlayerChangedDimension(ServerPlayer player, ServerLevel destination) {
		NETWORK.sendDimensionPayload(player, destination);
	}

	public void onPlayerQuit(ServerPlayer player) {
		NETWORK.removePlayer(player);
	}

	public void onTick(MinecraftServer server) {
		if (server.getTickCount() % 20 != 0)
			return;
		// Weather is a common stat between different level, just check once
		WEATHER_BROADCAST.dispatch(server);
		// update
		DENSITY_DATA.updateWeatherDensity(server.overworld());

		//debug
		if (CONFIG.isEnableDebug()) {
			ApiDebug.updateDebugString();
			Plugin.checkMixinApplied();
		}
	}

	public void onLevelTick(ServerLevel level) {
		if (seasonHandler == null)
			return;
		if (level.getGameTime() % 24000 != 0)
			return;
		// season base on time, but different level may have different time, so we must update it in level tick instead of server.
		DimensionCache.DimensionData data = DIMENSION.getDimensionData(level);
		if (data == null)
			return;
		data.sampler().setDensityBySeason(seasonHandler.getSeasonDensityPercent(level));
	}
}
