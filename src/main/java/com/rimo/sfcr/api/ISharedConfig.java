package com.rimo.sfcr.api;

import java.util.List;

/**
 * The typed configuration surface of SFCR shared config values - implemented directly by
 * {@code com.rimo.sfcr.config.SharedConfig} (and therefore also its child {@code Config}).<br>
 * Setters mutate the instance in memory only; call {@link #save()} to persist this instance into its own dimension-specific config file.
 *
 * @since 2.9.6
 */
public interface ISharedConfig {

	/**
	 * Persist this instance's live values into its own dimension-specific config file path.
	 * @return {@code false} if this instance {@code dimensionName} is invalid, or the IO failure.<br>
	 *         default config must .save via {@link com.rimo.sfcr.Common#CONFIG}, otherwise {@code false}.
	 */
	boolean save();

	boolean isEnableRender();
	void setEnableRender(boolean enable);

	int getCloudHeight();
	void setCloudHeight(int height);

	int getCloudBlockSize();
	void setCloudBlockSize(int size);

	int getCloudLayerThickness();
	void setCloudLayerThickness(int thickness);

	int getSampleSteps();
	void setSampleSteps(int steps);

	int getCloudColor();
	void setCloudColor(int color);

	float getDensityThreshold();
	void setDensityThreshold(float density);

	float getThresholdMaxReduction();
	void setThresholdMaxReduction(float multiplier);

	boolean isEnableDynamic();
	void setEnableDynamic(boolean enable);

	/** Pre-detection window (seconds) used by the weather pre-detect algorithm. */
	int getWeatherPreDetectTime();
	void setWeatherPreDetectTime(int time);

	int getCloudDensityPercent();
	void setCloudDensityPercent(int density);

	int getRainDensityPercent();
	void setRainDensityPercent(int density);

	int getThunderDensityPercent();
	void setThunderDensityPercent(int density);

	float getDensityAtNight();
	void setDensityAtNight(float density);

	RefreshSpeed getNormalRefreshSpeed();
	void setNormalRefreshSpeed(RefreshSpeed speed);

	RefreshSpeed getWeatherRefreshSpeed();
	void setWeatherRefreshSpeed(RefreshSpeed speed);

	RefreshSpeed getDensityChangingSpeed();
	void setDensityChangingSpeed(RefreshSpeed speed);

	int getSnowDensity();
	void setSnowDensity(int density);

	int getRainDensity();
	void setRainDensity(int density);

	int getNoneDensity();
	void setNoneDensity(int density);

	boolean isBiomeDensityByChunk();
	void setBiomeDensityByChunk(boolean enable);

	/** Returns a defensive copy; mutating the returned list does not change the stored config. */
	List<String> getBiomeFilterList();
	/** Null input is rejected (no assignment, previous value kept). The stored value is a defensive copy. */
	void setBiomeFilterList(List<String> list);

	/** Cloud render distance, clamped to 192 on write. */
	int getCloudRenderDistance();
	void setCloudRenderDistance(int distance);

	boolean isEnableTerrainDodge();
	void setEnableTerrainDodge(boolean enable);

	boolean isEnableBottomDim();
	void setEnableBottomDim(boolean enable);

	boolean isEnableDuskBlush();
	void setEnableDuskBlush(boolean enable);

	/** Read value is gated by render being enabled; the setter stores the raw flag. */
	boolean isEnableCloudRain();
	void setEnableCloudRain(boolean enable);

	/** Returns a defensive copy; mutating the returned list does not change the stored config. */
	List<String> getSeasonDensityPercentMap();
	/** Only a single-element list is accepted; null, empty, or multi-element input is rejected (previous value kept).
	 * The stored value is a defensive copy of that sole entry — every consumer reads index 0 only.
	 * Side effect: when the global season handler is loaded, that entry is also re-parsed into that shared handler. */
	void setSeasonDensityPercentMap(List<String> list);
}
