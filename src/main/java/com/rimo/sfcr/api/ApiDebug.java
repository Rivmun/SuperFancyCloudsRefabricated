package com.rimo.sfcr.api;

/**
 * Accumulates per-call duration statistics for api invocations while debug logging is on,
 * and renders the aggregated result as a single-line debug string. Internal - not part of the public API surface.
 */
public final class ApiDebug {
	private static final Object debugLock = new Object();
	private static long apiDebugTime = 0L;
	private static int apiCallCounter = 0;
	private static String debugString = "";

	private ApiDebug() {}

	/** Internal - records one api call duration in nanoseconds while debug logging is on. */
	public static void recordApiTime(long duration) {
		synchronized (debugLock) {
			apiDebugTime += duration;
			apiCallCounter ++;
		}
	}

	/** Internal - folds the accumulated counters into {@link #getDebugString()} and resets them. Called once per 20 ticks by Common#onTick. */
	public static void updateDebugString() {
		float time;
		int counter;
		synchronized (debugLock) {
			time = (float) (apiDebugTime / 1e6);
			counter = apiCallCounter;
			apiDebugTime = 0L;
			apiCallCounter = 0;
		}
		if (counter == 0) {
			debugString = "[SFCR] Api hasn't called yet in last 20 ticks.";
			return;
		}
		debugString = String.format("[SFCR] Api was %scall/s, avg %.1fcall/t, cost %.4fms/t, %.4fms/call",
				counter, counter / 20F, time / 20F, time / counter);
	}

	public static String getDebugString() {
		return debugString;
	}
}