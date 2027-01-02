package com.rimo.sfcr.loaders;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import java.nio.file.Path;
import java.util.Objects;

/**
 * <b>Platform Abstract Layer</b><br>
 * Platform specific function calls out of loaders package must go through this layer,
 *  to make code completely consistent between platforms at the bytecode level,
 *  then the Forgix plugin can merge them into one. (on the unobf version)<br>
 * Each loader's {@code Platform} class extends and implements this, so {@link #instance} is
 *  auto-assigned by the protected constructor <b>only once</b> (more than once throws).<br>
 * Then the static {@code AbstractPlatform.getInstance()} can be accessed at anywhere.<br>
 *
 * @since 2.9.6 - Refactor from PlatformUtil.IPlatform
 */
public abstract class AbstractPlatform {
	private static volatile AbstractPlatform instance;

	protected AbstractPlatform() {
		synchronized (AbstractPlatform.class) {
			if (instance != null)
				throw new IllegalStateException("SFCR PLATFORM has already been initialized - entrypoint assigned it twice?");
			instance = this;
		}
	}

	public static AbstractPlatform getInstance() {
		return Objects.requireNonNull(instance, "SFCR PLATFORM not initialized yet: a loader entrypoint must construct its Platform before this access");
	}

	/*
	 * Write any common method here, then implement them in each loaders.<platformName>.Platform
	 *  and call with 'AbstractPlatform.getInstance().methodName()'
	 */

	public abstract boolean isDedicatedServer();
	public abstract boolean isModLoaded(String id);
	public abstract Path getConfigFolder();
	public boolean isFabric() {return false;}
	// Cloth Config's modId between Fabric and Neoforge/Forge are different.
	protected abstract String getClothID();
	public abstract boolean canReceive(ServerPlayer player, CustomPacketPayload.Type<?> type);
	public abstract void sendToPlayer(ServerPlayer player, CustomPacketPayload payload);
	public abstract void sendToServer(CustomPacketPayload payload);
	// The API config scan needs them, but a renderer cannot exist on a dedicated server so they must stay false there.
	public final boolean isDistantHorizonsLoaded() {return !isDedicatedServer() && isModLoaded("distanthorizons");}
	public final boolean isParticleRainLoaded() {return !isDedicatedServer() && isModLoaded("particlerain");}
	public final boolean isClothLoaded() {return isModLoaded(getClothID());}
}
