package com.rimo.sfcr.api;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

import com.rimo.sfcr.Client;
import com.rimo.sfcr.Common;
import com.rimo.sfcr.loaders.AbstractPlatform;
import net.minecraft.server.MinecraftServer;

/**
 * @since 2.9.6
 */
public interface IWeatherBroadcast {

	/**
	 * Returns the most recent stored weather state ({@code DensityData.nextWeather}): on a client this is normally
	 * the last broadcast received from the server (SFCR pushes it about once per second); on a server-side
	 * tick it reflects the latest dispatch of the built-in broadcast trigger. No platform/thread check is performed -
	 * callers should only rely on it as "the last stored state", not as proof that a client reception happened.
	 * Returns {@link Weather#CLEAR} before any reception / update.
	 */
	Weather get();

	/**
	 * Server-side prediction entry: runs SFCR's pre-detection algorithm against live weather timer data.<br>
	 * Use {@code Common.CONFIG.getWeatherPreDetectTime()} as the horizon for mod-config semantics, or any other value
	 * to probe what weather changes fall within a different look-ahead window. This call is pure: it does not
	 * modify stored {@code Data} state ({@code nextWeather}).
	 * @param server      live hosting/dedicated server instance supplying raw timers
	 * @param predictTime look-ahead horizon in <b>seconds</b> (phase timers are converted from ticks by {@code / 20})
	 */
	Weather get(MinecraftServer server, int predictTime);

	/**
	 * Registers a server-side event trigger with a caller-supplied look-ahead window ({@code horizonSeconds}, in seconds).
	 * The listener is evaluated once per 20 ticks alongside the built-in prediction; it starts from {@link Weather#CLEAR}
	 * and fires only when the predicted {@link Weather} at that horizon differs from its last fired value. Runs on the server thread.
	 * The action receives both the dispatching {@link MinecraftServer} and the predicted {@link Weather}.<br>
	 * Re-registering the same {@code listener} instance automatically refreshes its horizon (no separate update call needed).
	 */
	void registerBroadcast(BiConsumer<MinecraftServer, Weather> listener, int horizonSeconds);

	/** Removes every trigger sharing the same {@code listener} instance (keyed by identity only; {@code horizon} is mutable via re-register). @return whether any trigger was removed. */
	boolean unregisterBroadcast(BiConsumer<MinecraftServer, Weather> listener);

	/**
	 * Registers a client-side event trigger fired on every received {@code WeatherPayload}.
	 * The server only sends that payload when its built-in prediction changes, so each push means "weather about to change".
	 * Runs on the client thread. On a dedicated server it is rejected with warning (the payload never arrives
	 * there); use {@link #registerBroadcast(BiConsumer, int)} for server-side triggers instead.
	 */
	void registerBroadcastListener(Consumer<Weather> listener);

	/** Removes one previously registered broadcast listener. @return whether a listener was removed. */
	boolean unregisterBroadcastListener(Consumer<Weather> listener);

	final class WeatherBroadcast implements IWeatherBroadcast {

		@Override
		public Weather get() { return Common.DENSITY_DATA.getNextWeather(); }

		@Override
		public Weather get(MinecraftServer server, int predictTime) {
			return com.rimo.sfcr.event.WeatherBroadcast.predict(server, predictTime);
		}

		@Override
		public void registerBroadcast(BiConsumer<MinecraftServer, Weather> listener, int horizonSeconds) {
			Common.WEATHER_BROADCAST.register(horizonSeconds, listener);
		}

		@Override
		public boolean unregisterBroadcast(BiConsumer<MinecraftServer, Weather> listener) {
			return Common.WEATHER_BROADCAST.unregister(listener);
		}

		@Override
		public void registerBroadcastListener(Consumer<Weather> listener) {
			if (AbstractPlatform.getInstance().isDedicatedServer()) {
				rejectOnDedicatedServer();
				return;
			}
			Client.WEATHER_BROADCAST_LISTENER.addListener(listener);
		}

		// log out the call stacks for other developer who register client trigger on dedicated server.
		private static void rejectOnDedicatedServer() {
			StringBuilder str = new StringBuilder();
			int shown = 0;
			for (StackTraceElement e : Thread.currentThread().getStackTrace()) {
				if (e.getClassName().startsWith("com.rimo.sfcr."))  // drop our own stack...
					continue;
				str.append("\n    ").append(e);
				if (++shown == 5)
					break;
			}
			Common.LOGGER.warn("{} refuse registerBroadcastListener() on a dedicated server - WeatherPayload never arrives here, " +
					"so this trigger would never fire. If you're developer, please check your call below and use " +
					"registerBroadcast(server, weather, horizonSeconds) instead, call from {}", Common.MOD_ID, str);
		}

		@Override
		public boolean unregisterBroadcastListener(Consumer<Weather> listener) {
			return Client.WEATHER_BROADCAST_LISTENER.removeListener(listener);
		}
	}
}
