package com.rimo.sfcr;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.rimo.sfcr.api.IClouds;
import com.rimo.sfcr.api.SfcrApi;
import com.rimo.sfcr.config.ConfigScreen;
import com.rimo.sfcr.core.Renderer;
import com.rimo.sfcr.core.RendererDHCompat;
import com.rimo.sfcr.event.EventClient;
import com.rimo.sfcr.event.WeatherBroadcastListener;
import com.rimo.sfcr.network.NetworkClient;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import static com.rimo.sfcr.Common.*;
import static com.rimo.sfcr.PlatformUtil.PLATFORM;

public class Client {
	public static final boolean isDistantHorizonsLoaded = PLATFORM.isModLoaded("distanthorizons");
	public static final boolean isParticleRainLoaded = PLATFORM.isModLoaded("particlerain");
	/**
	 * We cannot detect whether Iris is using vanilla clouds or not in accuracy, because our injected shader was lies beside
	 * shaderpack's cloudpipeline in a same file after iris transformer. Our injector always inject when Iris.reload() invoked.<br>
	 * And the .getCloudSetting() just controlling vanilla renderer, specific cloudpipeline was defined by shaderpack.<br>
	 * Not a simple, stable way to detect our pipeline in use or not.<br>
	 * This flag just used to whether we need to reload Iris pipeline when our config changed (cuz' we injected it, we must recover).
	 */
	public static boolean isIrisLoadedShader = false;
	public static boolean hasServer = false;

	public static boolean isConfigHasBeenOverride = false;
	public static boolean isCustomDimensionConfig = false;
	public static Renderer renderer;
	private static String debugString = "";

	public static final WeatherBroadcastListener WEATHER_BROADCAST_LISTENER = new WeatherBroadcastListener();
	public static final NetworkClient NETWORK = new NetworkClient();
	public static final EventClient EVENT = new EventClient();

	public static void init() {
		renderer = CONFIG.isEnableDHCompat() ? new RendererDHCompat() : new Renderer();
		WEATHER_BROADCAST_LISTENER.addListener(DENSITY_DATA::setNextWeather);  // build-in weather listener
	}

	public static void applyConfigChange(boolean oldEnableDHCompat, boolean oldEnableBottomDim, boolean oldEnableRender) {
		if (oldEnableDHCompat != CONFIG.isEnableDHCompat()) {
			renderer = CONFIG.isEnableDHCompat() ? new RendererDHCompat(renderer) : new Renderer(renderer);
		} else if (! CONFIG.isEnableRender()) {
			renderer.stop();
		}
		if (isIrisLoadedShader && (
				oldEnableRender != CONFIG.isEnableRender() ||
				CONFIG.isEnableRender() && oldEnableBottomDim != CONFIG.isEnableBottomDim()
		)) {
			try {  // reload shader if pipeline was changed
				Class.forName("net.irisshaders.iris.Iris").getDeclaredMethod("reload").invoke(null);
			} catch (Exception ignore) {}
		}
		Renderer.sampler.set(CONFIG);
		renderer.markForResampling();
		WEATHER_BROADCAST.register(CONFIG.getWeatherPreDetectTime(), BROADCAST_ACTION);  // refresh build-in prediction horizon
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	public static void registerClientCommands(CommandDispatcher<?> dispatcher) {
		((CommandDispatcher) dispatcher).register(LiteralArgumentBuilder.literal(Common.MOD_ID + "config").executes(context -> {
			Minecraft client = Minecraft.getInstance();
			if (PLATFORM.isModLoaded(PLATFORM.getClothID())) {
				// CAUTION: use .execute() instead of directly setScreen, otherwise screen will be instantly wipeout on Fabric when chatbox closed.
				client.execute(() -> {
					//? if >= 26.2 {
					client.gui.setScreen(new ConfigScreen().build(client.gui.screen()));
					//? } else {
					/*client.setScreen(new ConfigScreen().build(client.screen));*/
					//? }
				});
			} else {
				if (client.player != null) {
					VersionUtil.sendMessage(client.player,
							Component.translatable("text.traceableprint.config.missing_dependency").getString());
				}
			}
			return 1;
		}));
	}

	public static void updateDebugString() {
		Minecraft minecraft = Minecraft.getInstance();
		if (! minecraft.isLocalServer()) {
			debugString = "[SFCR] pos debug not available in remote game.";
			return;
		}
		Level level = minecraft.level;
		if (level == null)
			return;
		//~ if < 26.2 '.mainCamera()' -> '.getMainCamera()'
		Vec3 pos = minecraft.gameRenderer.mainCamera().position();
		ServerLevel serverLevel = minecraft.hasSingleplayerServer()
			? VersionUtil.findLevel(minecraft.getSingleplayerServer(), level.dimension().identifier())
			: null;
		IClouds api = SfcrApi.getInstance().CLOUDS;
		boolean debugIsCloud = api.isCloud(serverLevel, pos.x, pos.y, pos.z);
		boolean debugIsCloudClient = api.isCloud(null, pos.x, pos.y, pos.z);
		boolean debugIsCloudCovered = !api.isNoCloudCovered(serverLevel, pos.x, pos.y, pos.z);
		boolean debugIsCloudCoveredClient = !api.isNoCloudCovered(null, pos.x, pos.y, pos.z);
		debugString = "[SFCR] C(s):" + (serverLevel == null ? "NaN" : debugIsCloud) +
				", C(c):" + debugIsCloudClient +
				", NC(s):" + (serverLevel == null ? "NaN" : debugIsCloudCovered) +
				", NC(c):" + debugIsCloudCoveredClient;
	}

	public static String getDebugString() {
		return debugString;
	}
}
