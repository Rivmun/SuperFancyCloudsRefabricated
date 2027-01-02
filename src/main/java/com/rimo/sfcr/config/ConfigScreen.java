package com.rimo.sfcr.config;

import com.rimo.sfcr.Client;
import com.rimo.sfcr.Common;
import com.rimo.sfcr.loaders.AbstractPlatform;
import com.rimo.sfcr.VersionUtil;
import com.rimo.sfcr.api.RefreshSpeed;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import me.shedaniel.clothconfig2.api.Requirement;
import me.shedaniel.clothconfig2.gui.entries.BooleanListEntry;
import me.shedaniel.clothconfig2.impl.builders.DropdownMenuBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;

import java.util.Arrays;
import java.util.Optional;

import static com.rimo.sfcr.Common.CONFIG;
import static com.rimo.sfcr.Common.DENSITY_DATA;
import static com.rimo.sfcr.VersionUtil.p;
import static com.rimo.sfcr.VersionUtil.t;

public class ConfigScreen {
	final ConfigBuilder builder = ConfigBuilder.create();
	final ConfigEntryBuilder entryBuilder = builder.entryBuilder();
	final boolean oldEnableDHCompat = CONFIG.isEnableDHCompat();
	final boolean oldEnableBottomDim = CONFIG.isEnableBottomDim();
	final boolean oldEnableRender = CONFIG.isEnableRender();
	final Identifier dimensionId;
	final ServerLevel serverLevel;
	final boolean isCustomDimension;

	public ConfigScreen() {
//		builder.setGlobalized(true);
//		builder.setGlobalizedExpanded(false);
		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		dimensionId = level != null ? level.dimension().identifier() : Config.OVERWORLD;
		MinecraftServer localServer = minecraft.hasSingleplayerServer() ? minecraft.getSingleplayerServer() : null;
		serverLevel = localServer == null ? null : VersionUtil.findLevel(localServer, dimensionId);
		isCustomDimension = ! dimensionId.equals(Config.OVERWORLD);
	}

	public Screen build(Screen parent) {
		//cull mode
		BooleanListEntry cullMode = entryBuilder
				.startBooleanToggle(t("option.cullMode"),
						CONFIG.getEnableViewCulling())
				.setDefaultValue(false)
				.setTooltip(t("option.cullMode.@Tooltip"))
				.setSaveConsumer(CONFIG::setEnableViewCulling)
				.build();
		//debug
		BooleanListEntry debug = entryBuilder
				.startBooleanToggle(t("option.debug")
						, CONFIG.isEnableDebug())
				.setDefaultValue(false)
				.setTooltip(t("option.debug.@Tooltip"))
				.setSaveConsumer(CONFIG::setEnableDebug)
				.build();
		//dynamic
		BooleanListEntry enableDynamic = entryBuilder
				.startBooleanToggle(t("option.enableWeatherDensity")
						, CONFIG.isEnableDynamic())
				.setDefaultValue(true)
				.setTooltip(t("option.enableWeatherDensity.@Tooltip"))
				.setSaveConsumer(CONFIG::setEnableDynamic)
				.build();
		BooleanListEntry ncnr = entryBuilder
				.startBooleanToggle(t("option.isCloudRain")
						, CONFIG.isEnableCloudRain())
				.setDefaultValue(false)
				.setTooltip(t("option.isCloudRain.@Tooltip"))
				.setSaveConsumer(CONFIG::setEnableCloudRain)
				.build();
		BooleanListEntry enableServer = entryBuilder
				.startBooleanToggle(t("option.enableServer")
						, CONFIG.isEnableServer())
				.setDefaultValue(true)
				.setTooltip(t("option.enableServer.@Tooltip"))
				.setSaveConsumer(CONFIG::setEnableServer)
				.build();
		BooleanListEntry deleteAfterQuit = entryBuilder
				.startBooleanToggle(t("option.deleteDimensionAfterQuit",
								Component.translatable("text.cloth-config.save_and_done")),
						false)
				.setDefaultValue(false)
				.setSaveConsumer(value -> {})
				.setDisplayRequirement(Requirement.isTrue(() -> isCustomDimension))
				.build();
		BooleanListEntry dhCompat = entryBuilder
				.startBooleanToggle(t("option.dHCompat"),
						CONFIG.isEnableDHCompat())
				.setDefaultValue(false)
				.setTooltip(t("option.dHCompat.@Tooltip"))
				.setSaveConsumer(CONFIG::setEnableDHCompat)
				.setRequirement(Requirement.isTrue(() -> AbstractPlatform.getInstance().isDistantHorizonsLoaded()))
				.build();
		BooleanListEntry isBiomeChunk = entryBuilder
				.startBooleanToggle(t("option.isBiomeDensityByChunk")
						, CONFIG.isBiomeDensityByChunk())
				.setDefaultValue(false)
				.setTooltip(t("option.isBiomeDensityByChunk.@Tooltip"))
				.setSaveConsumer(CONFIG::setBiomeDensityByChunk)
				.build();
		// (i love it...
		return builder.setParentScreen(parent)
				.setTransparentBackground(true)
				.setTitle(isCustomDimension ?
						t("title.customDimensionMode", dimensionId) :
						t("title")
				)
				.setSavingRunnable(() -> {
					if (deleteAfterQuit.getValue()) {  // delete custom dimension config
						Config.delete(dimensionId);
						if (serverLevel != null)
							Common.DIMENSION.setDimensionConfig(serverLevel, Common.CONFIG);   // push the common instance as 'non-custom file' identity
						CONFIG.load();
						Client.isCustomDimensionConfig = false;
					} else {  // saving normally
						if (isCustomDimension) {
							SharedConfig dimCopy = new SharedConfig(dimensionId).set(CONFIG);
							if (serverLevel != null)
								Common.DIMENSION.setDimensionConfig(serverLevel, dimCopy);
							Client.isCustomDimensionConfig = true;
							dimCopy.save();
						} else {
							if (serverLevel != null)
								Common.DIMENSION.setDimensionConfig(serverLevel, Common.CONFIG);  // refresh sampler
							CONFIG.save();
						}
					}
					DENSITY_DATA.setConfig(CONFIG);
					Client.applyConfigChange(oldEnableDHCompat, oldEnableBottomDim, oldEnableRender);
				})
				.setFallbackCategory(builder.getOrCreateCategory(t("category.general"))
						// Custom Dimension Warning
						.addEntry(entryBuilder
								.startTextDescription(t("option.customDimensionMode.@PrefixText",
										"§b" + dimensionId
								))
								.setTooltip(t("option.customDimensionMode.@Tooltip"))
								.setDisplayRequirement(Requirement.isTrue(() -> isCustomDimension))
								.build())
						// Config Override Warning
						.addEntry(entryBuilder
								.startTextDescription(t("option.configHasBeenOverride.@PrefixText"))
								.setDisplayRequirement(Requirement.isTrue(() -> Client.isConfigHasBeenOverride))
								.build())
						// enable cloud
						.addEntry(entryBuilder
								.startBooleanToggle(t("option.enableMod")
										, CONFIG.isEnableRender())
								.setDefaultValue(true)
								.setTooltip(t("option.enableMod.@Tooltip"))
								.setSaveConsumer(CONFIG::setEnableRender)
								.build())
						//enable server
						.addEntry(enableServer)
						//cull mode
						.addEntry(cullMode)
						//cull radian multiplier
						.addEntry(entryBuilder
								.startIntSlider(t("option.cullRadianMultiplier")
										,(int) (CONFIG.getCullRadianMultiplier() * 10)
										,5
										,20)
								.setDefaultValue(12)
								.setTextGetter(value -> p(value / 10f + "x"))
								.setTooltip(t("option.cullRadianMultiplier.@Tooltip"))
								.setDisplayRequirement(Requirement.isTrue(cullMode))
								.setSaveConsumer(value -> CONFIG.setCullRadianMultiplier(value / 10f))
								.build())
						//remesh interval
						.addEntry(entryBuilder
								.startIntSlider(t("option.rebuildInterval")
										, CONFIG.getRebuildInterval()
										,0
										,30)
								.setDefaultValue(10)
								.setTextGetter(value -> value == 0 ?
										t("disabled") :
										t("frame", value)
								)
								.setTooltip(t("option.rebuildInterval.@Tooltip"))
								.setDisplayRequirement(Requirement.isTrue(cullMode))
								.setSaveConsumer(CONFIG::setRebuildInterval)
								.build())
						//DEBUG
						.addEntry(debug)
				)
				.setFallbackCategory(builder.getOrCreateCategory(t("category.clouds"))
						//cloud height
						.addEntry(entryBuilder
								.startIntSlider(t("option.cloudHeight")
										, CONFIG.getCloudHeight()
										,-192
										,192)
								.setDefaultValue(0)
								.setTextGetter(value -> value == 0 ?
										t("option.cloudHeight.followVanilla") :
										p(value.toString())
								)
								.setTooltip(t("option.cloudHeight.@Tooltip"))
								.setSaveConsumer(CONFIG::setCloudHeight)
								.build())
						//cloud block size
						.addEntry(entryBuilder
								.startDropdownMenu(t("option.cloudBlockSize")
										, DropdownMenuBuilder.TopCellElementBuilder.of(CONFIG.getCloudBlockSize(), Integer::parseInt))
								.setDefaultValue(12)
								.setSuggestionMode(false)
								.setSelections(Arrays.asList(8, 12, 16))
								.setTooltip(t("option.cloudBlockSize.@Tooltip"))
								.setSaveConsumer(CONFIG::setCloudBlockSize)
								.build())
						//cloud thickness
						.addEntry(entryBuilder
								.startIntSlider(t("option.cloudLayerThickness")
										, CONFIG.getCloudLayerThickness()
										,2
										,65)
								.setDefaultValue(9)
								.setTextGetter(value -> p(String.valueOf(value - 1)))
								.setTooltip(t("option.cloudLayerThickness.@Tooltip"))
								.setSaveConsumer(CONFIG::setCloudLayerThickness)
								.build())
						//cloud distance
						.addEntry(entryBuilder
								.startIntSlider(t("option.cloudRenderDistance")
										, CONFIG.getCloudRenderDistance()
										,31
										,128)
								.setDefaultValue(31)
								.setTextGetter(value -> {
									if (value == 31)
										return t("option.cloudHeight.followVanilla");
									return p(value.toString());
								})
								.setTooltip(t("option.cloudRenderDistance.@Tooltip"))
								.setSaveConsumer(CONFIG::setCloudRenderDistance)
								.build())
						//cloud sample steps
						.addEntry(entryBuilder
								.startIntSlider(t("option.sampleSteps")
										, CONFIG.getSampleSteps()
										,1
										,3)
								.setDefaultValue(2)
								.setTextGetter(value -> p(value.toString()))
								.setTooltip(t("option.sampleSteps.@Tooltip"))
								.setSaveConsumer(CONFIG::setSampleSteps)
								.build())
						//terrain dodge
						.addEntry(entryBuilder
								.startBooleanToggle(t("option.enableTerrainDodge")
										, CONFIG.isEnableTerrainDodge())
								.setDefaultValue(true)
								.setTooltip(t("option.enableTerrainDodge.@Tooltip"))
								.setSaveConsumer(CONFIG::setEnableTerrainDodge)
								.build())
						//cloud color
						.addEntry(entryBuilder
								.startAlphaColorField(t("option.cloudColor")
										, CONFIG.getCloudColor())
								.setDefaultValue(0xB2FFFFFF)
								.setSaveConsumer(CONFIG::setCloudColor)
								.build())
						//dusk blush
						.addEntry(entryBuilder
								.startBooleanToggle(t("option.enableDuskBlush")
										, CONFIG.isEnableDuskBlush())
								.setDefaultValue(true)
								.setTooltip(t("option.enableDuskBlush.@Tooltip"))
								.setSaveConsumer(CONFIG::setEnableDuskBlush)
								.build())
						//bottomDim
						.addEntry(entryBuilder
								.startBooleanToggle(t("option.enableBottomDim")
										, CONFIG.isEnableBottomDim())
								.setDefaultValue(true)
								.setTooltip(t("option.enableBottomDim.@Tooltip"))
								.setSaveConsumer(CONFIG::setEnableBottomDim)
								.build())
				)
				.setFallbackCategory(builder.getOrCreateCategory(t("category.density"))
						// threshold
						.addEntry(entryBuilder
								.startFloatField(t("option.densityThreshold")
										, CONFIG.getDensityThreshold())
								.setDefaultValue(1.3f)
								.setMax(2f)
								.setMin(-1f)
								.setTooltip(t("option.densityThreshold.@Tooltip"))
								.setSaveConsumer(CONFIG::setDensityThreshold)
								.build())
						// threshold multiplier
						.addEntry(entryBuilder
								.startFloatField(t("option.thresholdMultiplier")
										, CONFIG.getThresholdMaxReduction())
								.setDefaultValue(1.5f)
								.setMax(3f)
								.setMin(0f)
								.setTooltip(t("option.thresholdMultiplier.@Tooltip"))
								.setSaveConsumer(CONFIG::setThresholdMaxReduction)
								.build())
						//Dynamic
						.addEntry(enableDynamic)
						//weather group
						.addEntry(entryBuilder
								.startSubCategory(t("option.cloudDensity.@PrefixText"), Arrays.asList(
										//cloud common density
										entryBuilder
												.startIntSlider(t("option.cloudDensity")
														, CONFIG.getCloudDensityPercent()
														,0
														,100)
												.setDefaultValue(25)
												.setTextGetter(value -> p(value + "%"))
												.setSaveConsumer(CONFIG::setCloudDensityPercent)
												.build(),
										//rain density
										entryBuilder
												.startIntSlider(t("option.rainDensity")
														, CONFIG.getRainDensityPercent()
														,0
														,100)
												.setDefaultValue(60)
												.setTextGetter(value -> p(value + "%"))
												.setSaveConsumer(CONFIG::setRainDensityPercent)
												.build(),
										//thunder density
										entryBuilder
												.startIntSlider(t("option.thunderDensity")
														, CONFIG.getThunderDensityPercent()
														,0
														,100)
												.setDefaultValue(90)
												.setTextGetter(value -> p(value + "%"))
												.setSaveConsumer(CONFIG::setThunderDensityPercent)
												.build(),
										//night density
										entryBuilder
												.startIntSlider(t("option.densityAtNight"),
														(int) (CONFIG.getDensityAtNight() * 10),
														0,
														10)
												.setDefaultValue(7)
												.setTextGetter(value -> p(value * 10 + "%"))
												.setSaveConsumer(value -> CONFIG.setDensityAtNight(value / 10f))
												.build(),
										//weather pre-detect time
										entryBuilder
												.startIntSlider(t("option.weatherPreDetectTime")
														, CONFIG.getWeatherPreDetectTime()
														,0
														,30)
												.setDefaultValue(5)
												.setTextGetter(value -> value == 0 ?
														t("disabled") :
														t("second", value)
												)
												.setTooltip(t("option.weatherPreDetectTime.@Tooltip"))
												.setSaveConsumer(CONFIG::setWeatherPreDetectTime)
												.build(),
										//cloud refresh speed
										entryBuilder
												.startEnumSelector(t("option.cloudRefreshSpeed")
														, RefreshSpeed.class
														, CONFIG.getNormalRefreshSpeed())
												.setDefaultValue(RefreshSpeed.SLOW)
												.setEnumNameProvider(value -> ((RefreshSpeed) value).getName())
												.setTooltip(t("option.cloudRefreshSpeed.@Tooltip"))
												.setSaveConsumer(CONFIG::setNormalRefreshSpeed)
												.build(),
										//weather refresh speed
										entryBuilder
												.startEnumSelector(t("option.weatherRefreshSpeed")
														, RefreshSpeed.class
														, CONFIG.getWeatherRefreshSpeed())
												.setDefaultValue(RefreshSpeed.FAST)
												.setEnumNameProvider(value -> ((RefreshSpeed) value).getName())
												.setTooltip(t("option.weatherRefreshSpeed.@Tooltip"))
												.setSaveConsumer(CONFIG::setWeatherRefreshSpeed)
												.build(),
										//density changing speed
										entryBuilder
												.startEnumSelector(t("option.densityChangingSpeed")
														, RefreshSpeed.class
														, CONFIG.getDensityChangingSpeed())
												.setDefaultValue(RefreshSpeed.SLOW)
												.setEnumNameProvider(value -> ((RefreshSpeed) value).getName())
												.setTooltip(t("option.densityChangingSpeed.@Tooltip"))
												.setSaveConsumer(CONFIG::setDensityChangingSpeed)
												.build(),
										//smooth change
										entryBuilder
												.startBooleanToggle(t("option.enableSmoothChange")
														, CONFIG.isEnableSmoothChange())
												.setDefaultValue(false)
												.setTooltip(t("option.enableSmoothChange.@Tooltip"))
												.setSaveConsumer(CONFIG::setEnableSmoothChange)
												.setRequirement(Requirement.isTrue(debug))
												.build()
								))
								.setExpanded(true)
								.setDisplayRequirement(Requirement.isTrue(enableDynamic))
								.build())
						//biome group
						.addEntry(entryBuilder
								.startSubCategory(t("option.precipitationDensity.@PrefixText"), Arrays.asList(
										//snow
										entryBuilder
												.startIntSlider(t("option.snowDensity")
														, CONFIG.getSnowDensity()
														,0
														,100)
												.setDefaultValue(60)
												.setTextGetter(value -> p(value + "%"))
												.setSaveConsumer(CONFIG::setSnowDensity)
												.build(),
										//rain
										entryBuilder
												.startIntSlider(t("option.rainPrecipitationDensity")
														, CONFIG.getRainDensity()
														,0
														,100)
												.setDefaultValue(90)
												.setTextGetter(value -> p(value + "%"))
												.setSaveConsumer(CONFIG::setRainDensity)
												.build(),
										//none
										entryBuilder
												.startIntSlider(t("option.noneDensity")
														, CONFIG.getNoneDensity()
														,0
														,100)
												.setDefaultValue(0)
												.setTextGetter(value -> p(value + "%"))
												.setSaveConsumer(CONFIG::setNoneDensity)
												.build(),
										//biome density affect by chunk
										isBiomeChunk,
										//biome density detect loaded chunk
										entryBuilder
												.startBooleanToggle(t("option.isBiomeDensityUseLoadedChunk")
														, CONFIG.isBiomeUseLoadedChunk())
												.setDefaultValue(false)
												.setTooltip(t("option.isBiomeDensityUseLoadedChunk.@Tooltip"))
												.setSaveConsumer(CONFIG::setBiomeUseLoadedChunk)
												.setDisplayRequirement(Requirement.isTrue(isBiomeChunk))
												.build(),
										//biome filter
										entryBuilder
												.startStrList(t("option.biomeFilter")
														, CONFIG.getBiomeFilterList())
												.setDefaultValue(Config.DEF_BIOME_FILTER_LIST)
												.setTooltip(t("option.biomeFilter.@Tooltip"))
												.setSaveConsumer(CONFIG::setBiomeFilterList)
												.build()
								))
								.setExpanded(true)
								.setDisplayRequirement(Requirement.isTrue(enableDynamic))
								.build())
				)
				.setFallbackCategory(builder.getOrCreateCategory(t("category.compat"))
						//NO CLOUD NO RAIN
						.addEntry(ncnr)
						//NO CLOUD NO RAIN logically
						.addEntry(entryBuilder
								.startBooleanToggle(t("option.cloudRainLogically"),
										CONFIG.isCloudRainLogically())
								.setDefaultValue(false)
								.setTooltip(t("option.cloudRainLogically.@Tooltip"))
								.setSaveConsumer(CONFIG::setCloudRainLogically)
								.setDisplayRequirement(Requirement.isTrue(ncnr))
								.setRequirement(Requirement.isTrue(enableServer))
								.build())
						//particle rain
						.addEntry(entryBuilder
								.startBooleanToggle(t("option.particleRainCompat"),
										CONFIG.isEnableParticleRainCompat())
								.setDefaultValue(false)
								.setTooltip(t("option.particleRainCompat.@Tooltip"))
								.setSaveConsumer(CONFIG::setEnableParticleRainCompat)
								.setDisplayRequirement(Requirement.isTrue(ncnr))
								.setRequirement(Requirement.isTrue(() -> AbstractPlatform.getInstance().isParticleRainLoaded()))
								.build()
						)
						//custom dimension
						.addEntry(entryBuilder
								.startTextDescription(t("option.dimensionCompat.@PrefixText",
										(Client.isCustomDimensionConfig ? "§a" : "§c") + dimensionId
								))
								.setTooltip(t("option.dimensionCompat.@Tooltip"))
								.build())
						//delete config after quit
						.addEntry(deleteAfterQuit)
						//distant horizons
						.addEntry(dhCompat)
						//distant horizons renderdistance
						.addEntry(entryBuilder
								.startIntSlider(t("option.DHCompat.enhanceDistance"),
										(int) (CONFIG.getDhRenderRangeMultiplier() * 10),
										10,
										40)
								.setDefaultValue(10)
								.setTextGetter(value -> p(value / 10F + "x"))
								.setTooltip(t("option.DHCompat.enhanceDistance.@Tooltip"))
								.setDisplayRequirement(Requirement.isTrue(dhCompat))
								.setSaveConsumer(value -> CONFIG.setDhRenderRangeMultiplier(value / 10F))
								.build())
						.addEntry(entryBuilder
								.startBooleanToggle(t("option.isThreadifyDHRemesh"),
										CONFIG.isThreadifyDHRemesh())
								.setTooltip(t("option.isThreadifyDHRemesh.@Tooltip"))
								.setSaveConsumer(CONFIG::setThreadifyDHRemesh)
								.setDisplayRequirement(Requirement.isTrue(dhCompat))
								.build())
						//seasons
						.addEntry(entryBuilder
								.startStrList(t("option.seasonCompat", Common.seasonHandler != null ?
												Common.seasonHandler.getClass().getSimpleName() :
												"§4null"
										),
										CONFIG.getSeasonDensityPercentMap())
								.setDefaultValue(SharedConfig.DEF_SEASON_DENSITY_MAP)
								.setInsertButtonEnabled(false)
								.setDeleteButtonEnabled(false)
								.setTooltip(t("option.seasonCompat.@Tooltip"))
								.setSaveConsumer(CONFIG::setSeasonDensityPercentMap)
								.setErrorSupplier(str -> {
									try {
										Common.seasonHandler.castStringToDensityMap(str.get(0));
									} catch (IllegalArgumentException e) {
										return Optional.of(p(e.getLocalizedMessage()));
									} catch (Exception ignored) {}
									return Optional.empty();
								})
								.setRequirement(Requirement.isTrue(() -> Common.seasonHandler != null))
								.build())
				)
				.build();
	}
}
