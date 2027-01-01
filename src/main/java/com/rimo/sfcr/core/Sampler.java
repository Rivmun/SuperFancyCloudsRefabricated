package com.rimo.sfcr.core;

import com.rimo.sfcr.Common;
import com.rimo.sfcr.config.Config;
import com.rimo.sfcr.config.SharedConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

import java.util.List;

import static com.rimo.sfcr.Common.DENSITY_DATA;

/**
 * Independent sampler for any side uses
 * @since 1.9 / 2.2
 */
public class Sampler {
	private volatile Snapshot state = new Snapshot(
			null,
			null,
			9,
			12,
			192.33F,
			true,
			false,
			true,
			2,
			1.3f,
			1.5f,
			List.copyOf(SharedConfig.DEF_BIOME_FILTER_LIST),
			60,
			90,
			0,
			0.7F,
			25,
			31,
			false,
			1F
	);

	public synchronized Sampler setSeed(long seed) {
		state = state.rebuild(seed, null, null, null);
		return this;
	}

	public synchronized Sampler set(Level level) {
		state = state.rebuild(null, level, null, null);
		return this;
	}

	public synchronized Sampler set(SharedConfig config) {
		state = state.rebuild(null, null, config, null);
		return this;
	}

	public synchronized void setDensityBySeason(float percent) {
		state = state.rebuild(null, null, null, percent);
	}

	public synchronized Sampler set(long seed, Level level, SharedConfig config) {
		state = state.rebuild(seed, level, config, null);
		return this;
	}

	public synchronized Sampler set(SharedConfig config, Level level) {
		state = state.rebuild(null, level, config, null);
		return this;
	}

	public synchronized Sampler set(long seed, SharedConfig config) {
		state = state.rebuild(seed, null, config, null);
		return this;
	}

	private record GridPos(int x, int y, int z) {}

	public boolean isCloudCovered(double x, double y, double z) {
		Snapshot snapshot = state;
		GridPos grid = snapshot.transformToGridPos(x, y, z);
		if (grid == null)
			return false;
		for (int i = snapshot.cloudThick() - 1; i >= 0; i--) {
			if (isGridHasCloud(grid.x(), i, grid.z(), DENSITY_DATA.densityByWeather, DensityData.DEFAULT_BIOME_DENSITY, snapshot))
				return grid.y() <= i;
		}
		return false;
	}

	public boolean isCloud(double x, double y, double z) {
		Snapshot snapshot = state;
		GridPos grid = snapshot.transformToGridPos(x, y, z);
		if (grid == null)
			return false;
		if (grid.y() < 0 || grid.y() >= snapshot.cloudThick())
			return false;
		return isGridHasCloud(grid.x(), grid.y(), grid.z(), DENSITY_DATA.densityByWeather, DensityData.DEFAULT_BIOME_DENSITY, snapshot);
	}

	// Per-instance per-thread sampling cache to prevent concurrent violation makes sampling result inconsistence between client / server.
	private final ThreadLocal<GridCache> gridCache = ThreadLocal.withInitial(GridCache::new);
	private static final ThreadLocal<BlockPos.MutableBlockPos> TERRAIN_POS =
			ThreadLocal.withInitial(BlockPos.MutableBlockPos::new);

	private static final class GridCache {
		int lastBlockX;
		int lastBlockZ;
		Snapshot lastSnapshot;
		boolean chunkLoaded;
		float densityMultiplier = 1F;
		double timeOffset = 0.0;
		float thresholdF = 0.5F;
	}

	/**
	 * @see #isCloudCovered(double, double, double)
	 * @see Renderer#getCloudGrid(int, int, int)
	 */
	boolean[][][] getGrid(int startX, int startZ, int width, int height, float densityByWeather, float densityByBiome) {
		Snapshot snapshot = state;
		boolean[][][] grid = new boolean[width][width][height];
		for (int cx = 0; cx < width; cx++) {
			for (int cz = 0; cz < width; cz++) {
				for (int cy = 0; cy < height; cy++) {
					grid[cx][cz][cy] = isGridHasCloud(startX + cx, cy, startZ + cz, densityByWeather, densityByBiome, snapshot);
				}
			}
		}
		return grid;
	}

	private boolean isGridHasCloud(int x, int y, int z, float densityByWeather, float densityByBiome, Snapshot snapshot) {
		if (snapshot.level() == null || snapshot.cloudNoise() == null || Float.isNaN(snapshot.cloudHeight()))
			return false;
		Level level = snapshot.level();
		long time = level.getGameTime();
		int xOffsetNoDelta = (int) (time * 0.03F);  //remember the input x is grid pos that contains time offset, we must remove it when turns it to world pos.
		int blockX = x * snapshot.cloudBlockSize() - xOffsetNoDelta;
		int blockZ = z * snapshot.cloudBlockSize();

		GridCache cache = gridCache.get();
		if (cache.lastBlockX != blockX || cache.lastBlockZ != blockZ || cache.lastSnapshot != snapshot) {
			cache.lastBlockX = blockX;
			cache.lastBlockZ = blockZ;
			cache.lastSnapshot = snapshot;
			cache.chunkLoaded = level.hasChunk(blockX / 16, blockZ / 16);

			if (snapshot.enableDynamic()) {
				cache.densityMultiplier = snapshot.getDensityMultiplier(time, snapshot.densityBySeason());
				cache.timeOffset = time / 20.0;

				if (sampleBiomePerColumn(snapshot)) {  // biome sampling are different between server / client...
					BlockPos pos = findSuitableBlockPos(blockX, blockZ, snapshot);
					densityByBiome = snapshot.getBiomeDensityOrDefault(pos, densityByBiome);
				}
				cache.thresholdF = snapshot.thresholdFormula(densityByWeather, densityByBiome);
			} else {
				cache.densityMultiplier = 1F;
				cache.timeOffset = 0.0;
				cache.thresholdF = snapshot.threshold();
			}
		}

		if (snapshot.terrainDodge() && cache.chunkLoaded && !level.isEmptyBlock(TERRAIN_POS.get().set(
				(int) (blockX + snapshot.cloudBlockSize() / 2F),
				(int) (snapshot.cloudHeight() + (y + 0.5F) * snapshot.cloudBlockSize() / 2F),
				(int) (blockZ + snapshot.cloudBlockSize() / 2F)
		)))
			return false;

		return snapshot.getCloudSampleProxy(cache.timeOffset, x, y, z, densityByWeather) * cache.densityMultiplier > cache.thresholdF;
	}

	/**
	 * ServerSide: cannot ensure which player pos it will use, we only call level.getBiome directly.<br>
	 * Verified vanilla's getBiome is pure noise math, no risk of chunk IO. So this solution is permitted.
	 */
	protected boolean sampleBiomePerColumn(Snapshot snapshot) {
		return true;
	}

	/**
	 * ServerSide: biomeType is affected by Y, use level.getHeight to get surface biome.<br>
	 * But getHeight will return 0/minY when chunk unloaded (verified by AI digging), in that case we use level.getSeaLevel as Y pos.
	 */
	protected @Nullable BlockPos findSuitableBlockPos(int blockX, int blockZ, Snapshot snapshot) {
		Level level = snapshot.level();
		if (level.hasChunk(blockX / 16, blockZ / 16))
			return new BlockPos(blockX, level.getHeight(Heightmap.Types.MOTION_BLOCKING, blockX, blockZ), blockZ);
		return new BlockPos(blockX, level.getSeaLevel(), blockZ);
	}

	public static class Client extends Sampler {
		/**
		 * ClientSide: provide some switchers to improved visual effect, we must resolve them.<br>
		 * If biomeByChunk is disabled, use DensityData.densityByBiome (get from player pos).
		 * It's input param of isGridHasCloud, so in this case we do nothing on biome sampling.<br>
		 * @see Client#findSuitableBlockPos
		 */
		@Override
		protected boolean sampleBiomePerColumn(Snapshot snapshot) {
			return snapshot.biomeByChunk();
		}

		/**
		 * ClientSide: biome sampling can be smoother when use loaded chunk, we provide this switcher.<br>
		 * If biomeUseLoadedChunk is
		 * <ul>
		 * <li><b>off</b>, simply level.getBiome is enough, see {@link Sampler#findSuitableBlockPos};</li>
		 * <li><b>on</b>, still 2 case: if chunk was
		 *   <ul>
		 *   <li><b>loaded</b>, as same as biomeUseLoadedChunk is off;</li>
		 *   <li><b>unloaded</b>, step from cloudPos to playerPos to find first loaded chunk, get its biome.
		 *       in this case we also limited step count to prevent player change their pos leads dead loop, when step is running.</li>
		 *   </ul>
		 * </li>
		 * </ul>
		 */
		@Override
		protected @Nullable BlockPos findSuitableBlockPos(int blockX, int blockZ, Snapshot snapshot) {
			if (!snapshot.biomeUseLoadedChunk())
				return super.findSuitableBlockPos(blockX, blockZ, snapshot);

			Level level = snapshot.level();
			if (level.hasChunk(blockX / 16, blockZ / 16)) {
				int topY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, blockX, blockZ);
				return new BlockPos(blockX, topY, blockZ);
			}

			LocalPlayer player = Minecraft.getInstance().player;
			if (player == null)
				return null;

			double cloudPosX = blockX;
			double cloudPosZ = blockZ;
			double cloudRelPosX = cloudPosX - player.position().x;
			double cloudRelPosZ = cloudPosZ - player.position().z;
			double length = Math.sqrt(cloudRelPosX * cloudRelPosX + cloudRelPosZ * cloudRelPosZ);
			if (length < 1e-8)
				return player.blockPosition();
			double unitX = (cloudRelPosX / length) * -16;
			double unitZ = (cloudRelPosZ / length) * -16;

			int maxSteps = snapshot.cloudRenderDistance();
			while (maxSteps-- > 0 && cloudRelPosX * unitX + cloudRelPosZ * unitZ < 0) {
				if (level.hasChunk((int) (cloudPosX / 16), (int) (cloudPosZ / 16))) {
					int topY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) cloudPosX, (int) cloudPosZ);
					return new BlockPos((int) cloudPosX, topY, (int) cloudPosZ);
				}
				cloudPosX -= unitX;
				cloudPosZ -= unitZ;
				cloudRelPosX -= unitX;
				cloudRelPosZ -= unitZ;
			}

			return null;
		}
	}

	/**
	 * Data snapshot for sampling calculation, to prevent concurrent violation.<br>
	 * It contains some pure calculator who just access the cache data, and sampling core.
	 */
	private record Snapshot(
			Level level,
			SimplexNoise cloudNoise,
			int cloudThick,
			int cloudBlockSize,
			float cloudHeight,
			boolean enableDynamic,
			boolean biomeByChunk,
			boolean terrainDodge,
			int steps,
			float threshold,
			float reduction,
			List<String> biomeFilterList,
			int snowDensity,
			int rainDensity,
			int noneDensity,
			float densityAtNight,
			int cloudDensityPercent,
			int cloudRenderDistance,
			boolean biomeUseLoadedChunk,
			float densityBySeason
	) {

		Snapshot rebuild(@Nullable Long seed, @Nullable Level newLevel, @Nullable SharedConfig config, @Nullable Float seasonPercent) {
			return new Snapshot(
					newLevel == null ? level() : newLevel,
					seed == null ? cloudNoise() : new SimplexNoise(RandomSource.create(seed)),
					config == null ? cloudThick() : config.getCloudLayerThickness(),
					config == null ? cloudBlockSize() : config.getCloudBlockSize(),
					config == null ? cloudHeight() : 192.33F + config.getCloudHeight(),
					config == null ? enableDynamic() : config.isEnableDynamic(),
					config == null ? biomeByChunk() : config.isBiomeDensityByChunk(),
					config == null ? terrainDodge() : config.isEnableTerrainDodge(),
					config == null ? steps() : config.getSampleSteps(),
					config == null ? threshold() : config.getDensityThreshold(),
					config == null ? reduction() : config.getThresholdMaxReduction(),
					config == null ? biomeFilterList() : List.copyOf(config.getBiomeFilterList()),
					config == null ? snowDensity() : config.getSnowDensity(),
					config == null ? rainDensity() : config.getRainDensity(),
					config == null ? noneDensity() : config.getNoneDensity(),
					config == null ? densityAtNight() : config.getDensityAtNight(),
					config == null ? cloudDensityPercent() : config.getCloudDensityPercent(),
					config == null ? cloudRenderDistance() : config.getCloudRenderDistance(),
					config == null ? biomeUseLoadedChunk()
							: config instanceof Config && ((Config) config).isBiomeUseLoadedChunk(),
					seasonPercent == null ? densityBySeason() : seasonPercent / 100F
			);
		}

		@Nullable GridPos transformToGridPos(double x, double y, double z) {
			if (level() == null)
				return null;
			return new GridPos(
					(int) Math.floor((x + level().getGameTime() * 0.03F) / cloudBlockSize()),
					(int) Math.floor((y - cloudHeight()) / cloudBlockSize() * 2),
					(int) Math.floor(z / cloudBlockSize() + 0.33F)
			);
		}

		float thresholdFormula(float weather, float biome) {
			return threshold() - reduction() * weather * biome;
		}

		boolean isFilterListHasBiome(Holder<Biome> biome) {
			if (biomeFilterList().contains(biome.unwrapKey().orElse(Biomes.THE_VOID).identifier().toString()))
				return true;
			for (TagKey<Biome> tag : biome.tags().toList()) {
				if (biomeFilterList().contains("#" + tag.location().toString()))
					return true;
			}
			return false;
		}

		float getDownfall(Biome.Precipitation precipitation) {
			if (precipitation.equals(Biome.Precipitation.SNOW))
				return snowDensity() / 100f;
			if (precipitation.equals(Biome.Precipitation.RAIN))
				return rainDensity() / 100f;
			return noneDensity() / 100f;
		}

		float getDensityMultiplier(long worldTime, float densityBySeason) {
			float m = 1F;
			float time = (worldTime % 24000L);
			if (time > 13000F || time < 1000F) {  // decreased density at night
				float remapTime = (time < 1000F ? time + 11000F : time - 13000F) / 12000F;
				float curveFactor = (float) Math.pow(4 * remapTime * (1 - remapTime), 0.5);  //smooth it...
				m = 1 - curveFactor * (1 - densityAtNight());
			}
			return m * densityBySeason;
		}

		float getBiomeDensityOrDefault(BlockPos pos, float defaultDensityByBiome) {
			if (pos == null || level() == null)
				return defaultDensityByBiome;
			Holder<Biome> biome = level().getBiome(pos);
			if (isFilterListHasBiome(biome))
				return defaultDensityByBiome;
			return getDownfall(biome.value().getPrecipitationAt(pos, level().getSeaLevel()));
		}

		private static final float baseFreq = 0.05f;
		private static final float baseTimeFactor = 0.01f;

		private static final float l1Freq = 0.09f;
		private static final float l1TimeFactor = 0.02f;

		private static final float l2Freq = 0.001f;
		private static final float l2TimeFactor = 0.1f;

		//~ if > 26.2 '.getValue' -> '.get' {
		double getCloudSample(double timeOffset, double cx, double cy, double cz) {
			SimplexNoise cloudNoise = cloudNoise();
			double cloudVal = cloudNoise.get(
					(cx + (timeOffset * baseTimeFactor)) * baseFreq,
					(cy - (timeOffset * baseTimeFactor * 2)) * baseFreq,
					cz * baseFreq
			);
			if (steps() > 1) {
				double cloudVal1 = cloudNoise.get(
						(cx + (timeOffset * l1TimeFactor)) * l1Freq,
						(cy - (timeOffset * l1TimeFactor)) * l1Freq,
						cz * l1Freq
				);
				double cloudVal2 = 1;
				if (steps() > 2) {
					cloudVal2 = cloudNoise.get(
							(cx + (timeOffset * l2TimeFactor)) * l2Freq,
							0,
							cz * l2Freq
					);
					//Smooth floor function...
					cloudVal2 *= 3;
					cloudVal2 = (cloudVal2 - (Math.sin(Math.PI * 2 * cloudVal2) / (Math.PI * 2))) / 2.0f;		// (3*x-sin(2*3.1415926*3*x/(2*3.1415926)))/2
				}
				cloudVal = ((cloudVal + (cloudVal1 * 0.8f)) / 1.8f) * cloudVal2;
			}
			return cloudVal * remappedValue(1 - (cy + 1) / cloudThick());		//cloudVal ~ [-1, 2]
		}
		//~ }

		static double remappedValue(double noise) {
			return (Math.pow(Math.sin(Math.toRadians(((noise * 180) + 302) * 1.15)), 0.28) + noise - 0.5f) * 2;
			// ((sin((((1-(x+1)/32)*180+302)*1.15)/3.1415926)^0.28)+(1-(x+1)/32)-0.5)*2, 32=height
		}

		double getCloudSampleProxy(double timeOffset, double cx, double cy, double cz, float densityByWeather) {
			double sample = getCloudSample(timeOffset, cx, cy, cz);
			if (level() != null && level().isRaining() && enableDynamic()) {  //make cloud top more continuous when rain
				float clearDensity = cloudDensityPercent() / 100f + 1;
				float currentDensity = densityByWeather + 1;
				float cyMax = cloudThick();
				final float MAX_ADD = 3F;
				sample += Math.pow(cy / cyMax, 2) * Math.max((1 - clearDensity / Math.max(clearDensity, currentDensity)) * MAX_ADD, 0);
			}
			return sample;
		}
	}
}
