package com.rimo.sfcr.api;

/**
 * Static entry of the SFCR public API.
 * <p>Recommended access (the root itself is never null; actual queries read {@code Common} static state
 * such as {@code CONFIG}/{@code DENSITY_DATA}, so make them after platform/common initialization):
 * <pre>{@code
 * SfcrApi.getInstance().CLOUDS.isNoCloudCovered(level, x, y, z);
 * SfcrApi.getInstance().WEATHER_BROADCAST.get();
 * SfcrApi.getInstance().CONFIG.getSharedConfig().getCloudDensityPercent();
 * }</pre>
 *
 * @since 2.9.6
 */
public final class SfcrApi {
	private static volatile Root INSTANCE = null;

	private static synchronized void fill() {
		if (INSTANCE == null)
			INSTANCE = new Root();
	}

	/** Returns the API root, creating it on first use. Never {@code null}. */
	public static Root getInstance() {
		fill();
		return INSTANCE;
	}

	private SfcrApi() {}

	/** The API root: three subsystem namespaces as fields. Shape is stable by construction. */
	public static final class Root {
		/** Cloud occupancy queries. @see {@link IClouds} */
		public final IClouds CLOUDS = new IClouds.Clouds();
		/** Weather pre-detection broadcast query. @see {@link IWeatherBroadcast} */
		public final IWeatherBroadcast WEATHER_BROADCAST = new IWeatherBroadcast.WeatherBroadcast();
		/** Configuration facade: compat read-only queries + typed shared views. @see {@link IConfig} */
		public final IConfig CONFIG = new IConfig.Config();

		private Root() {}

		/** Semantic version of this API surface (major bump on signature-breaking changes). */
		public int getApiVersion() {
			return 1;
		}
	}
}
