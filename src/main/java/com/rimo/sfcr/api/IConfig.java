package com.rimo.sfcr.api;

import com.rimo.sfcr.Common;
import com.rimo.sfcr.config.SharedConfig;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

/**
 * Configuration entry point. The three compat queries report effective states from the global config;
 * the two {@code getSharedConfig} overloads return live, writable typed instances (see {@link ISharedConfig}).
 *
 * @since 2.9.6
 */
public interface IConfig {

	/** Effective DH-compat state ({@code true} only when enabled AND Distant Horizons is loaded). Read-only. */
	boolean isDhCompatEnabled();

	/** Effective particle-rain compat state as reported by {@code Config} (stored enable flag gated by render being enabled).
	 * It does not re-check the current {@code enableCloudRain} flag on every call; that gating is applied when
	 * {@code setEnableParticleRainCompat} is invoked. Read-only. */
	boolean isParticleRainCompatEnabled();

	/** Whether NCNR affects logical behavior (cloud rain on — which itself requires rendering enabled — and server side enabled). Read-only. */
	boolean isCloudRainLogicallyEnabled();

	/** The globally effective shared config instance ({@code Common.CONFIG}) - live object; writes are in-memory only. */
	ISharedConfig getSharedConfig();

	/**
	 * The cached per-dimension config OBJECT (server side), keyed by the exact {@link ServerLevel} instance.<br>
	 * @return for the overworld, always the global {@code Common.CONFIG}; otherwise {@code null} when this exact level
	 *         instance is absent from cache <em>or</em> the entry carries no dedicated content;
	 *         any other live object holds that dimension's dedicated config
	 */
	@Nullable ISharedConfig getSharedConfig(ServerLevel level);

	/**
	 * Create a fresh, detached per-dimension config bound to {@code level.dimension().identifier()}, seeded with the current global values.
	 * The instance is not cached until it is installed with {@link #setSharedConfig(ServerLevel, ISharedConfig)}; mutations before installation affect only this instance.<br>
	 * @return {@code null} when {@code level} is {@code null} or its dimension is the overworld (which has no dedicated config).
	 */
	@Nullable ISharedConfig createSharedConfig(ServerLevel level);

	/**
	 * Install a dedicated config into an already-cached {@link ServerLevel} entry, preserving and rebinding its sampler.
	 * This only refreshes the cache; persisting to disk is the caller's responsibility (e.g. via {@code ISharedConfig.save()}).<br>
	 * @return {@code false} when the level is uncached (not loaded), or the config is null, the global instance, bound to the overworld, or bound to a different dimension than {@code level};
	 *         {@code true} only after the cache entry has been replaced.
	 */
	boolean setSharedConfig(ServerLevel level, ISharedConfig config);

	final class Config implements IConfig {

		@Override
		public boolean isDhCompatEnabled() { return Common.CONFIG.isEnableDHCompat(); }

		@Override
		public boolean isParticleRainCompatEnabled() { return Common.CONFIG.isEnableParticleRainCompat(); }

		@Override
		public boolean isCloudRainLogicallyEnabled() { return Common.CONFIG.isCloudRainLogically(); }

		@Override
		public ISharedConfig getSharedConfig() { return Common.CONFIG; }

		@Override
		public @Nullable ISharedConfig getSharedConfig(ServerLevel level) {
			if (level.dimension().identifier().equals(SharedConfig.OVERWORLD))
				return Common.CONFIG;
			ISharedConfig config = Common.DIMENSION.getDimensionConfig(level);
			if (config == Common.CONFIG) {
				return null;
			}
			return config;
		}

		@Override
		public @Nullable ISharedConfig createSharedConfig(ServerLevel level) {
			if (level == null)
				return null;
			Identifier name = level.dimension().identifier();
			if (name.equals(SharedConfig.OVERWORLD))
				return null;
			return new SharedConfig(name).set(Common.CONFIG);
		}

		@Override
		public boolean setSharedConfig(ServerLevel level, ISharedConfig config) {
			if (level == null || !(config instanceof SharedConfig config1) || config1 == Common.CONFIG)
				return false;
			Identifier id = level.dimension().identifier();
			if (id.equals(SharedConfig.OVERWORLD) || !config1.isConfigOf(id))
				return false;
			return Common.DIMENSION.setDimensionConfig(level, config1);
		}
	}
}
