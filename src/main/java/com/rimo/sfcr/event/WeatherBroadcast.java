package com.rimo.sfcr.event;

import com.rimo.sfcr.api.Weather;
import net.minecraft.server.MinecraftServer;
//? if > 1.21.11 {
import net.minecraft.world.level.saveddata.WeatherData;
//? } else {
/*import com.rimo.sfcr.mixin.ServerLevelAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.ServerLevelData;
*///? }

import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

/**
 * Server-side weather event trigger engine (singleton). Holds every registered {@link WeatherTrigger} and runs their
 * prediction dispatch once per server tick cycle.
 * <p>All mutators and the dispatcher are public because they are driven from outside this package:
 * registration comes from {@code ApiInternal}'s weather-broadcast facade, the built-in broadcast trigger is wired in
 * {@code Common.init()}, and {@link #dispatch(MinecraftServer)} must be invoked by {@code Common.onTick} every 20 ticks.
 * These are <b>internal engine methods</b>, not part of the mod's public API surface - downstream mods interact via
 * {@code SfcrApi.getInstance().WEATHER_BROADCAST}.</p>
 *
 * @since 2.9.6
 */
public final class WeatherBroadcast {
	private final CopyOnWriteArrayList<WeatherTrigger> triggers = new CopyOnWriteArrayList<>();

	public WeatherBroadcast() {}

	/**
	 * Register a trigger identified by {@code action} with the given {@code horizonSeconds}; fires only when prediction changes.
	 * The action receives both the dispatching {@link MinecraftServer} and the predicted {@link Weather}.<br>
	 * Re-registering the same {@code action} instance automatically refreshes its horizon instead of being rejected.
	 */
	public void register(int horizonSeconds, BiConsumer<MinecraftServer, Weather> action) {
		for (WeatherTrigger trigger : triggers)
			if (trigger.action == action) {
				trigger.horizon = horizonSeconds;   // duplicate instance -> absorb as a horizon update
				return;
			}
		triggers.add(new WeatherTrigger(horizonSeconds, action));
	}

	/**
	 * Remove every trigger sharing {@code action} - keyed by identity only, since {@code horizon} is mutable via re-register.
	 * @return whether any trigger was removed.
	 */
	public boolean unregister(BiConsumer<MinecraftServer, Weather> action) {
		return triggers.removeIf(trigger -> trigger.action == action);
	}

	/**
	 * Dispatches all registered weather triggers once per server tick cycle (driven by {@code Common.onTick} every 20 ticks).
	 * Each trigger re-evaluates its horizon via the pure prediction helper {@link #predict(MinecraftServer, int)}
	 * and fires only when the predicted value differs from {@code lastPredicted} (initially CLEAR for every trigger).
	 */
	public void dispatch(MinecraftServer server) {
		for (WeatherTrigger trigger : triggers) {
			Weather predicted = predict(server, trigger.horizon);
			if (predicted != trigger.lastPredicted) {
				trigger.lastPredicted = predicted;
				trigger.action.accept(server, predicted);
			}
		}
	}

	/**
	 * Pure weather pre-detection: evaluates live server timer data and returns which {@link Weather} state will be reached within the given horizon.
	 * Reads no mutable engine state - safe for ad-hoc api probes with any horizon value.
	 * @param predictTime look-ahead horizon in <b>seconds</b> (phase timers are converted from ticks by {@code / 20})
	 */
	public static Weather predict(MinecraftServer server, int predictTime) {
		//? if = 1.21.11 {
		/*ServerLevelData data = ((ServerLevelAccessor) server.overworld()).getServerLevelData();
		*///? } else {
		WeatherData data = server.getWeatherData();
		//? }
		int rainTime = data.getRainTime() / 20;  // ticks -> seconds, matching predictTime's unit
		int thunderTime = data.getThunderTime() / 20;
		Weather result;
		if (data.isRaining()) {
			if (data.isThundering()) {
				result = thunderTime < predictTime ? Weather.RAIN : Weather.THUNDER;
			} else {
				result = rainTime < predictTime ? Weather.CLEAR :
						thunderTime < predictTime ? Weather.THUNDER : Weather.RAIN;
			}
		} else {  //clear...
			int clearWeatherTime = data.getClearWeatherTime() / 20;
			if (clearWeatherTime != 0) {  // Notice that only '/weather clear' can set clearTime to non-zero
				result = clearWeatherTime < predictTime ? Weather.RAIN : Weather.CLEAR;
			} else {
				result = rainTime > predictTime ? Weather.CLEAR :
						rainTime < thunderTime ? Weather.RAIN : Weather.THUNDER;
			}
		}

		return result;
	}

	private static final class WeatherTrigger {
		int horizon;   // seconds; refreshed when the same action instance registers again
		final BiConsumer<MinecraftServer, Weather> action;  // also the registration identity key
		Weather lastPredicted = Weather.CLEAR;   // every trigger starts from CLEAR (the former default-current gate)

		WeatherTrigger(int horizon, BiConsumer<MinecraftServer, Weather> action) {
			this.horizon = horizon;
			this.action = action;
		}
	}
}
