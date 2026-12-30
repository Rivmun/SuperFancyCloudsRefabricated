package com.rimo.sfcr.api;

import com.rimo.sfcr.Client;
import com.rimo.sfcr.Common;
import com.rimo.sfcr.core.Sampler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Cloud occupancy queries exposed by SFCR.<br>
 * Single merged form with a nullable {@code Level}:<br>
 * <ul>
 *   <li>Non-null {@code Level} first queries the per-dimension cached sampler only when it is an exact
 *       {@link net.minecraft.server.level.ServerLevel} instance; such a lookup may lazily load it. Other levels never
 *       consult the cache and fall back directly to the renderer.</li>
 *   <li>If no usable sampler is available (including {@code null}), the query degrades to the client render grid
 *       ({@code Client.renderer}) when a renderer is active and rendering is enabled.</li>
 *   <li>When neither source is available, the defaults are {@code false} for {@link #isCloud} and
 *       {@code true} for {@link #isNoCloudCovered}: an unqueryable point is treated as having no cloud.</li>
 * </ul>
 *
 * @since 2.9.6
 */
public interface IClouds {

	/**
	 * Whether the given point has NO cloud covering it above (i.e. open to sky).
	 * <p>Cache-first, then render-grid fallback; {@code true} when no queryable context exists.</p>
	 */
	boolean isNoCloudCovered(@Nullable Level level, double x, double y, double z);

	/**
	 * Whether the given point contains a cloudBlock.
	 * <p>Cache-first, then render-grid fallback; {@code false} when no queryable context exists.</p>
	 */
	boolean isCloud(@Nullable Level level, double x, double y, double z);

	final class Clouds implements IClouds {

		@Override
		public boolean isNoCloudCovered(Level level, double x, double y, double z) {
			long time = System.nanoTime();
			boolean result = _isNoCloudCovered(level, x, y, z);
			if (Common.CONFIG.isEnableDebug())
				ApiDebug.recordApiTime(System.nanoTime() - time);
			return result;
		}

		@Override
		public boolean isCloud(Level level, double x, double y, double z) {
			long time = System.nanoTime();
			boolean result = _isCloud(level, x, y, z);
			if (Common.CONFIG.isEnableDebug())
				ApiDebug.recordApiTime(System.nanoTime() - time);
			return result;
		}

		// Cache-first, then render-grid fallback. No session validation yet: a bare cache hit is trusted.
		private static boolean _isNoCloudCovered(@Nullable Level level, double x, double y, double z) {
			Sampler sampler = queryCachedSampler(level);
			if (sampler != null)
				return !sampler.isCloudCovered(x, y, z);
			// Degraded renderer path; unknown context defaults to "no cloud covered".
			return !(Client.renderer != null && Common.CONFIG.isEnableRender() && Client.renderer.isCloudCovered(x, y, z));
		}

		private static boolean _isCloud(@Nullable Level level, double x, double y, double z) {
			Sampler sampler = queryCachedSampler(level);
			if (sampler != null)
				return sampler.isCloud(x, y, z);
			// Degraded renderer path; unknown context defaults to "no cloud".
			return Client.renderer != null && Common.CONFIG.isEnableRender() && Client.renderer.isCloud(x, y, z);
		}

		private static @Nullable Sampler queryCachedSampler(@Nullable Level level) {
			// Only an exact ServerLevel instance can hit the cache (lazily loading when absent); other levels fall back to the renderer.
			return level instanceof ServerLevel serverLevel ? Common.DIMENSION.querySampler(serverLevel) : null;
		}

	}
}
