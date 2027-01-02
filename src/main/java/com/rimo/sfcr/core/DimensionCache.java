package com.rimo.sfcr.core;

import com.rimo.sfcr.Common;
import com.rimo.sfcr.config.SharedConfig;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.ConcurrentHashMap;

import static com.rimo.sfcr.Common.*;

/**
 * Runtime custom dimension config/sampler cache manager<br>
 * cached each loaded dimension config/sampler instance for clouds statu sync between client/server,
 *  to reduce IO pressure and provide cloud statu sampling on logical side.<br>
 *  Instantiated and held in {@link Common#DIMENSION}.
 */
public final class DimensionCache {
	public record DimensionData(@Nullable SharedConfig config, Sampler sampler) {}
	private final ConcurrentHashMap<ServerLevel, DimensionData> DIMENSION_CACHE = new ConcurrentHashMap<>();

	/**
	 * Load a dimension config into cache, or refresh its config and sampler.<br>
	 * Notice that if configFile of this dimension doesn't exist, the {@link Common#CONFIG} will be present in this DimensionData,
	 *  as same as the dimension is {@link SharedConfig#OVERWORLD}.
	 * @return the newest cache of this Level.
	 */
	private DimensionData loadDimensionData(ServerLevel level) {
		Identifier name = level.dimension().identifier();
		if (CONFIG.isEnableDebug())
			LOGGER.info("{} load dimensionData {} into cache...", MOD_ID, name);
		SharedConfig config = new SharedConfig(name);
		SharedConfig config1 = config.load() ? config : CONFIG;  // if that dimension not have its own config file, push global CONFIG instance as flag.
		return DIMENSION_CACHE.compute(level, (key, existing) -> {
			if (existing == null) {   // new dimension data
				Sampler sampler = new Sampler().set(Common.getSeed(level), level, config1);
				return new DimensionData(config1, sampler);
			} else {  // refresh cache... same ServerLevel instance: keep its sampler (seed/noise) and only rebind config + level.
				existing.sampler.set(config1, level);
				return new DimensionData(config1, existing.sampler());
			}
		});
	}

	/**
	 * @see #loadDimensionData(ServerLevel)
	 */
	public DimensionData getDimensionData(ServerLevel level) {
		DimensionData data = DIMENSION_CACHE.get(level);
		if (data == null)
			data = loadDimensionData(level);  // lazy-load only when the exact instance is absent
		return data;
	}

	/**
	 * @see #loadDimensionData(ServerLevel)
	 */
	public void addDimensionData(ServerLevel level) {
		loadDimensionData(level);
	}

	public void removeDimensionData(ServerLevel level) {
		DIMENSION_CACHE.remove(level);
	}

	/**
	 * Get the cached per-dimension config OBJECT.<br>
	 * @return tri-state by object identity:<br>
	 *         {@code null} - this dimension is absent from cache;<br>
	 *         the global instance itself ({@code == Common.CONFIG}) - cached but carrying no dedicated content (historically serialized as "''"); effective values fall back to the global config<br>
	 *         any other live object - a dedicated-content SharedConfig owned by this dimension.<br>
	 *         api consumers can recover the same tri-state via {@code SfcrApi.getInstance().CONFIG.getSharedConfig(id)} comparing against the no-arg overload's instance
	 */
	public @Nullable SharedConfig getDimensionConfig(ServerLevel level) {
		DimensionData data = DIMENSION_CACHE.get(level);
		return data == null ? null : data.config();
	}

	/**
	 * Refresh a cached dimension entry from a live config OBJECT.<br>
	 * Remember push global {@link Common#CONFIG} instance as the identity if this dimension has not specific config.<br>
	 * @return {@code true} only when an entry for this exact level instance was already cached and refreshed (existing sampler preserved and rebound).
	 */
	public boolean setDimensionConfig(ServerLevel level, SharedConfig config) {
		return DIMENSION_CACHE.computeIfPresent(level, (key, existing) -> {
			existing.sampler.set(config);
			return new DimensionData(config, existing.sampler());
		}) != null;
	}

	public void clearDimensionCache() {
		DIMENSION_CACHE.clear();
	}

	/** Returns the sampler for this exact ServerLevel instance; lazily loads it when the instance is absent from cache. */
	public @Nullable Sampler querySampler(ServerLevel level) {
		DimensionData data = getDimensionData(level);
		return data.sampler;
	}
}
