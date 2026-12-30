package com.rimo.sfcr.event;

import com.rimo.sfcr.api.Weather;

import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Client-side weather broadcast listener engine (singleton). Holds every registered {@link Consumer} fired on each received
 * {@code WeatherPayload}.
 * <p>The mutators and the notify pass are public because they are driven from outside this package: registration comes from
 * {@code ApiInternal}'s weather-broadcast facade, and {@link #notifyAll(Weather)} is invoked by
 * {@code Client.handleWeatherPayload} on every push. These are <b>internal engine methods</b>, not part of the mod's public API surface.</p>
 *
 * @since 2.9.6
 */
public final class WeatherBroadcastListener {
	private final CopyOnWriteArrayList<Consumer<Weather>> listeners = new CopyOnWriteArrayList<>();

	public WeatherBroadcastListener() {}

	/** Register a listener fired on every received {@code WeatherPayload}. @see {@link #notifyAll(Weather)} */
	public void addListener(Consumer<Weather> listener) {
		listeners.add(listener);
	}

	/** Remove one previously registered listener. @return whether a listener was removed. */
	public boolean removeListener(Consumer<Weather> listener) {
		return listeners.remove(listener);
	}

	/** Push the received {@link Weather} to every registered trigger (client thread; driven by {@code Client.handleWeatherPayload}). */
	public void notifyAll(Weather weather) {
		for (Consumer<Weather> listener : listeners)
			listener.accept(weather);
	}
}
