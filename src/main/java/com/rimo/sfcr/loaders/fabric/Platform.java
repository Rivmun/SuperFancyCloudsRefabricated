//? if fabric {
package com.rimo.sfcr.loaders.fabric;

import com.rimo.sfcr.api.SfcrApi;
import com.rimo.sfcr.Client;
import com.rimo.sfcr.Common;
import com.rimo.sfcr.DedicatedServer;
import com.rimo.sfcr.loaders.AbstractPlatform;
import com.rimo.sfcr.network.DimensionPayload;
import com.rimo.sfcr.network.UploadRequestPayload;
import com.rimo.sfcr.network.WeatherPayload;
import net.fabricmc.api.*;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
//~ if = 1.21.11 'ClientLevelEvents' -> 'ClientWorldEvents'
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
//~ if = 1.21.11 'ServerEntityLevelChangeEvents' -> 'ServerEntityWorldChangeEvents'
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
//~ if = 1.21.11 'ServerLevelEvents' -> 'ServerWorldEvents'
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import java.nio.file.Path;

public class Platform extends AbstractPlatform implements ModInitializer {
	@Override
	public boolean isDedicatedServer() {
		return FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER;
	}
	@Override
	public boolean isFabric() {
		return true;
	}
	@Override
	public boolean isModLoaded(String id) {
		return FabricLoader.getInstance().isModLoaded(id);
	}
	@Override
	public Path getConfigFolder() {
		return FabricLoader.getInstance().getConfigDir();
	}
	@Override
	protected String getClothID() {
		return "cloth-config2";
	}
	@Override
	public boolean canReceive(ServerPlayer player, CustomPacketPayload.Type<?> type) {
		return ServerPlayNetworking.canSend(player, type);
	}
	@Override
	public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
		ServerPlayNetworking.send(player, payload);
	}
	@Environment(EnvType.CLIENT)
	@Override
	public void sendToServer(CustomPacketPayload payload) {
		ClientPlayNetworking.send(payload);
	}

	@Override
	public void onInitialize() {
		SfcrApi.getInstance();
		Common.init();

		//~ if = 1.21.11 'clientboundPlay()' -> 'playS2C()' {
		PayloadTypeRegistry.clientboundPlay().register(WeatherPayload.TYPE, WeatherPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(DimensionPayload.TYPE, DimensionPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(UploadRequestPayload.TYPE, UploadRequestPayload.CODEC);
		//~ }
		//~ if = 1.21.11 'serverboundPlay()' -> 'playC2S()'
		PayloadTypeRegistry.serverboundPlay().register(DimensionPayload.TYPE, DimensionPayload.CODEC);

		//~ if = 1.21.11 'ServerLevelEvents' -> 'ServerWorldEvents' {
		ServerLevelEvents.LOAD.register((server, level) -> Common.DIMENSION.addDimensionData(level));
		ServerLevelEvents.UNLOAD.register((server, level) -> Common.DIMENSION.removeDimensionData(level));
		//~ }
		ServerTickEvents.END_SERVER_TICK.register(Common.EVENT::onTick);
		//~ if = 1.21.11 'END_LEVEL_TICK' -> 'END_WORLD_TICK'
		ServerTickEvents.END_LEVEL_TICK.register(Common.EVENT::onLevelTick);
		ServerPlayerEvents.JOIN.register(Common.EVENT::onPlayerJoin);
		//~ if = 1.21.11 'ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL' -> 'ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD'
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, oldLevel, newLevel) -> {
			// NOTICE: this event will trigger when player respawn ACROSS dimension, but neoforge / forge does NOT.
			Common.EVENT.onPlayerChangedDimension(player, newLevel);
		});
		ServerPlayerEvents.LEAVE.register(Common.EVENT::onPlayerQuit);
	}

	public static class ClientInit implements ClientModInitializer {
		@Override
		@Environment(EnvType.CLIENT)
		public void onInitializeClient() {
			ClientLifecycleEvents.CLIENT_STARTED.register(client -> Client.init());
			ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
					Client.registerCommands(dispatcher);
			});
			ClientPlayNetworking.registerGlobalReceiver(WeatherPayload.TYPE, (payload, context) ->
					Client.NETWORK.handleWeatherPayload(payload)
			);
			ClientPlayNetworking.registerGlobalReceiver(DimensionPayload.TYPE, (payload, context) ->
					Client.NETWORK.handleDimensionPayload(payload)
			);
			ClientPlayNetworking.registerGlobalReceiver(UploadRequestPayload.TYPE, (payload, context) ->
					Client.NETWORK.handleUploadRequestPayload()
			);

			ClientPlayConnectionEvents.JOIN.register((listener, sender, client) -> Client.EVENT.onJoin());
			// AFTER_CLIENT_LEVEL_CHANGE trigger when Minecraft#setLevel() invoked, contain both player join & changed dimension.
			//~ if = 1.21.11 'ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE' -> 'ClientWorldEvents.AFTER_CLIENT_WORLD_CHANGE'
			ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((client, level) -> Client.EVENT.onLevelChanged(level));
			ClientTickEvents.END_CLIENT_TICK.register(Client.EVENT::onTick);
			ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> Client.EVENT.onQuit(client.player));
		}
	}

	public static class ServerInit implements DedicatedServerModInitializer {
		@Override
		@Environment(EnvType.SERVER)
		public void onInitializeServer() {
			CommandRegistrationCallback.EVENT.register((dispatcher, context, env) ->
					DedicatedServer.registerCommands(dispatcher)
			);
			ServerPlayNetworking.registerGlobalReceiver(DimensionPayload.TYPE, (payload, context) ->
					DedicatedServer.handleDimensionPayload(payload, context.player())
			);
		}
	}
}
//? }
