package com.rimo.sfcr.network;

import com.rimo.sfcr.api.Weather;
import com.rimo.sfcr.config.SharedConfig;
import com.rimo.sfcr.core.DimensionCache;
import com.rimo.sfcr.loaders.AbstractPlatform;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static com.rimo.sfcr.Common.*;

public final class NetworkServer {
	private final Set<UUID> playerWithSfcr = ConcurrentHashMap.newKeySet();

	public void addPlayer(ServerPlayer player) {
		playerWithSfcr.add(player.getUUID());
	}
	public void removePlayer(ServerPlayer player) {
		playerWithSfcr.remove(player.getUUID());
	}
	public boolean hasPlayer(ServerPlayer player) {
		return playerWithSfcr.contains(player.getUUID());
	}

	/** Broadcast a predicted {@link Weather} to all SFCR-capable players; called by Data's built-in broadcast trigger. */
	public void sendWeatherPayload(MinecraftServer server, Weather weather) {
		if (! CONFIG.isEnableServer())
			return;
		playerWithSfcr.forEach(uuid ->
				AbstractPlatform.getInstance().sendToPlayer(server.getPlayerList().getPlayer(uuid), new WeatherPayload(weather))
		);
		if (CONFIG.isEnableDebug())
			LOGGER.info("{} broadcast next weather: {}", MOD_ID, weather);
	}

	/**
	 * Dimension Packet Sender<br>
	 * if player's dimension doesn't have specific config, {@code null} will be sent, to notice client load config by itself.
	 * @see com.rimo.sfcr.network.NetworkClient#handleDimensionPayload
	 */
	public void sendDimensionPayload(ServerPlayer player, ServerLevel level) {
		MinecraftServer server = player.level().getServer();
		boolean isHost = ! server.isSingleplayerOwner(new NameAndId(player.getGameProfile()));
		if (! isHost && (! CONFIG.isEnableServer() || ! playerWithSfcr.contains(player.getUUID())))
			return;
		Identifier id = level.dimension().identifier();
		DimensionCache.DimensionData data = DIMENSION.getDimensionData(level);
		SharedConfig config = data.config() == CONFIG && ! id.equals(SharedConfig.OVERWORLD) ? null : data.config();
		AbstractPlatform.getInstance().sendToPlayer(player, new DimensionPayload(
				id,
				config,
				getSeed(level)
		));
		if (CONFIG.isEnableDebug())
			LOGGER.info("{} send dimension '{}' packet to {}", MOD_ID, id, player.getName().getString());
	}
}
