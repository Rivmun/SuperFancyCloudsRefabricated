package com.rimo.sfcr.event;

import com.rimo.sfcr.core.Renderer;
import com.rimo.sfcr.core.Sampler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.Random;

import static com.rimo.sfcr.Client.*;
import static com.rimo.sfcr.Common.*;

public final class EventClient {
	public void onJoin() {
		if (! hasServer)
			Renderer.sampler.setSeed(new Random().nextLong());  //get a random seed before server sent.
	}
	public void onLevelChanged(Level level) {
		if (level == null)
			return;
		Sampler sampler = Renderer.sampler.set(level);   //always refresh level reference.
		Identifier dimensionName = level.dimension().identifier();
		if (! hasServer || ! CONFIG.isEnableServer()) {  //if not sfcr server or disabled server config, read config by client itself.
			isCustomDimensionConfig = CONFIG.load(dimensionName);
			isConfigHasBeenOverride = false;
			sampler.set(CONFIG);
		}
		if (seasonHandler != null)
			Renderer.sampler.setDensityBySeason(seasonHandler.getSeasonDensityPercent(level));
	}

	public void onTick(Minecraft client) {
		net.minecraft.client.multiplayer.ClientLevel level = client.level;
		if (! CONFIG.isEnableRender() || level == null || level.getGameTime() % 20 != 0)
			return;
		if (! client.isLocalServer()) {
			if (! hasServer)
				DENSITY_DATA.updateWeatherClient(level);
			DENSITY_DATA.updateWeatherDensity(level);
		}
		if (client.player != null)
			DENSITY_DATA.updateBiomeDensity(client.player);
		if (seasonHandler != null && level.getGameTime() % 24000 == 0)
			Renderer.sampler.setDensityBySeason(seasonHandler.getSeasonDensityPercent(level));
		updateDebugString();
	}

	public void onQuit(@Nullable LocalPlayer player) {
		if (player == null)
			return;
		hasServer = false;
		isCustomDimensionConfig = false;
		isConfigHasBeenOverride = false;
		if (renderer != null)
			renderer.stop();
		CONFIG.load();
		DIMENSION.clearDimensionCache();
	}
}
