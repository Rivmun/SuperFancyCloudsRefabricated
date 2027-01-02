# 2.9.6
- Refactor sampler to fix NCNR logically function get weird result causing by concurrent violation.
  - Now NCNR logically function no longer 'experimental'.
- Fix '/sfcrconfig' not working on Fabric since 2.9.5.
- Fix biomeFilterList not working since 2.0.
- Open compatibility for ParticleRain on Neoforge (Congratulate they're release full fox version :)
- **Large internal refactor**, to reorganize code structure. And--
### Introducing SFCR API v1
For developer, use 'com.rimo.sfcr.api.SfcrApi' to access SFCR subsystem.
- SfcrApi.CLOUDS: isCloud/isNoCloudCovered for scan SFCR cloud grid status.
- SfcrApi.WEATHER_BROADCAST: get weather prediction, register listener or predictor into SFCR.
- SfcrApi.CONFIG: access/edit/manage SFCR custom dimension config system.

# 2.9.5.3
- Fix a indexOutOfBound crash when move into cloudLayer.
- Improved culling performance (but still less efficiency).

# 2.9.5.2
- Fix a crash when player change cloudLayerThickness while standing above near cloudLayer.
  - Cloud now refresh instantly when config was changed.
- Improved mixin compatibility of NCNR function for other mods.
- Small internal improved.

# 2.9.5
Critical fix about custom dimension config function. (Thanks to @rpfurlong)
- Fix config cannot back to default when player leave custom dimension.
  - That leads default config file will be overwritten or deleted if you 'Save Changes' or 'Delete Current File' in configScreen.
  - And other strange issue that I cannot expect...
- Fix logical side mem leaks that causing player cannot receive any SFCR packet after respawn.
- Fix cloud sample seed will re-random when play change dimension or respawn across dimension on Neoforge.
- Fix client did nothing after player change dimension or respawn on NeoForge remote server.
  - Cloud sampler keep sampling the old (unloaded) level, breaks biome/rain-based dynamic features.
  - And per-dimension config self-load was also skipped when enableServer is disabled.
- Critical fix for 1.21.11-neoforge startup crash causing shader compile error that bundled incorrect shader file.
- Impl Forgix again to mergeJar. Now fabric & neoforge was compressed into single file for 26.x version.
  - Optimize code structure to get a high compression level.
- Add a simple screen to notify player install Cloth Config instead of red config button.
- Remove useless MixinTargetNotFound warning log out on game launch.

# 2.9.4.2
- Fix cloud will stop to refresh when fly through the top of cloudLayer with DHCompat is enabled.
- Finally fix cloudMesh sometimes cannot trigger to rebuild when player only move up / down.
  - Now we can only draw 6 inner faces when player inside cloudCell in vanilla.
- Fix vanilla draw call may be invoked useless when DHCompat is enabled.
- Fix dripping water cannot be controlled by NCNR.
- Minor internal improved.

# 2.9.4.1
- Re-add isBiomeUseLoadedChunk option.
- Now clouds can be set to fully(?) opaque.
  - Default cloudColor now set to 0xB2FFFFFF (as same as vanilla).
  - ?: vanilla always have a little transparency in 2.0 that IDK why...
- Improved (but not fully fix) NCNRLogically performance, again...
- Improved debug performance.
  - Add '/sfcr debug api' command for dedicated server to debug NCNRLogically performance remotely.
- Internal biomeDetect improved.
- Internal mixin improved.
- Support mc26.3.

# 2.9.4
- Fix compatibility for Iris. Now 2.0 can work with shaderpacks.
  - Remember switch cloudType to 'Vanilla' in IrisConfig -> ShaderPackSettings -> Sky/Atmosphere -> Clouds.
  - Note that specific display effect based on specific shaderpacks.
- Fix NCNRLogically function potentially stuck server tick.
- Fix a potentially NPE in mixinPlugin.
- Add isCloud api function.

# 2.9.3.1
- Support mc26.2.
- Fix an issue that rebuild interval becomes shorter when fps is extremely high (thanks to Vulkan :P).
- Fix DhRenderRangeMulti not functioning.

# 2.9.3
Critical fixes about network.
- Fix network issue between client-dedicatedServer which is installed SFCR both.
  - Fix dimension payload register that causing client cannot log in.
  - Fix dedicated server crash when boot on fabric.
- Fix custom dimension feature no functioning when changed dimension on fabric.
- Fix server command will override by client command when connect to a server on fabric.
  - client command `/sfcr` now rename to `/sfcrconfig` to prevent that issue.
- Fix config will meaningless reload when open createNewWorld screen & connectingServer screen.
- Fix server config forgot to save after server command callback.
- Remove biomeDetectUseLoadedChunk option cuz it code already remove.
- Slightly improved threshold calculation.
- Mod icon update & other small fix.

# 2.9.2
Dozens of fixes & optimizations here.
### Compatibility
- Refactor Distant Horizons Compat to apply bottomDim, alpha etc.
  - Fix cloudLayer flicker when mesh changing for DH 3.0.
  - Fix DH cloud no removed but frozen when SFCR render is disabled.
  - Add an option for threaded remeshing DH cloud.
- Update ParticleRain compat version to  v4-beta.8+.
- Now terrainDodge no longer detect `SKY_LIGHT` but `block.isAir()`.
- Remove arch-api dependencies cuz' it no update, still...
### Function
- Fix terrainDodge calculating out a wrong position.
- Fix biomeDetectUseChunk calculating out a wrong position.
### Improves & Bugfixes
- Improved usability of custom dimension, now you can create/delete custom dimension config file in game.
    - Optimize config IO.
    - Move config to subfolder `.minecraft/config/sfcr/`. Old config will be moved automatically when loaded.
    - Remove unshared config from custom dimension config file.
    - Add an option to delete current custom config file when exiting configScreen.
- SFCR packet will not send to player who wasn't have SFCR installed.
- Fix weather density has stop to update when 'enableServer' is disabled.
- Bump version to .9 to reduce confuse.

# 2.9.1
- remove arch-api dependencies cuz' it no update yet.
- disabled DHCompat cuz' it no update yet.
- update ParticleRain compat version to v4-beta.8+.
- bump version to reduce confuse.

# 2.2.0
Use stonecutter to manager multi-version.

For technical reason, there is no more merged jar will release. Please select the correct version for the loader you are using.

Full changelog see 1.9.0, here just for 2.x
### Change
- View culling default disabled because its efficiency is no good.
- Slightly refactor renderer, for:
### Fix
- Fix cloud block size cannot change.
- Fix No Cloud No Rain pos calculation incorrectly that makes rain particles jumped in/out when player moving across border of cloud cover zone.
- Fix cloud refresh lag when Y changed that cause cloud bottom missing when player fell from sky.
