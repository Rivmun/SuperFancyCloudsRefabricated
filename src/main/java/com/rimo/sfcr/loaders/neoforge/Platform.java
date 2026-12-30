//? if neoforge {
/*package com.rimo.sfcr.loaders.neoforge;

import com.rimo.sfcr.api.SfcrApi;
import com.rimo.sfcr.Client;
import com.rimo.sfcr.Common;
import com.rimo.sfcr.DedicatedServer;
import com.rimo.sfcr.PlatformUtil;
import com.rimo.sfcr.network.DimensionPayload;
import com.rimo.sfcr.network.UploadRequestPayload;
import com.rimo.sfcr.network.WeatherPayload;
import com.rimo.sfcr.config.ConfigScreen;
import com.rimo.sfcr.config.MissingConfigLibScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.nio.file.Path;

@Mod(Common.MOD_ID)
@EventBusSubscriber(modid = Common.MOD_ID)
public class Platform {
	public Platform() {
		PlatformUtil.PLATFORM = new PlatformUtil.IPlatform() {
			@Override
			public boolean canReceive(ServerPlayer player, CustomPacketPayload.Type<?> type) {
				return player.connection.hasChannel(type);
			}
			@Override
			public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
				PacketDistributor.sendToPlayer(player, payload);
			}
			@OnlyIn(Dist.CLIENT)
			@Override
			public void sendToServer(CustomPacketPayload payload) {
				ClientPacketDistributor.sendToServer(payload);
			}
			@Override
			public boolean isModLoaded(String id) {
				return ModList.get().isLoaded(id);
			}
			@Override
			public Path getConfigFolder() {
				return FMLPaths.CONFIGDIR.get();
			}
			@Override
			public boolean isFabric() {
				return false;
			}
			@Override
			public String getClothID() {
				return "cloth_config";
			}
		};
		SfcrApi.getInstance();
		Common.init();
	}
	@SubscribeEvent
	public static void registerPayloadType(RegisterPayloadHandlersEvent event) {
		final PayloadRegistrar registrar = event.registrar("1");
		registrar.commonToClient(WeatherPayload.TYPE, WeatherPayload.CODEC);
		registrar.commonToClient(UploadRequestPayload.TYPE, UploadRequestPayload.CODEC);
	}
	@SubscribeEvent
	public static void onLevelLoad(LevelEvent.Load event) {
		if (event.getLevel() instanceof ServerLevel serverLevel)  //this event invoked both on client/server, we must ensure it only runs on server
			Common.DIMENSION.addDimensionData(serverLevel);
	}
	@SubscribeEvent
	public static void onLevelUnload(LevelEvent.Unload event) {
		if (event.getLevel() instanceof ServerLevel serverLevel)
			Common.DIMENSION.removeDimensionData(serverLevel);
	}
	@SubscribeEvent
	public static void onTick(ServerTickEvent.Post event) {
		Common.EVENT.onTick(event.getServer());
	}
	@SubscribeEvent
	public static void onLevelTick(LevelTickEvent.Post event) {
		if (event.getLevel() instanceof ServerLevel serverLevel)
			Common.EVENT.onLevelTick(serverLevel);
	}
	@SubscribeEvent
	public static void onJoin(PlayerEvent.PlayerLoggedInEvent event) {
		Common.EVENT.onPlayerJoin((ServerPlayer) event.getEntity());
	}
	@SubscribeEvent
	public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
		if (event.getEntity() instanceof ServerPlayer player)
			Common.EVENT.onPlayerChangedDimension(player, player.level());
	}
	// on neoforge, respawn ACROSS dimension does not trigger ChangedDimensionEvent, here fix it.
	@SubscribeEvent
	public static void onRespawn(PlayerEvent.Clone event) {
		if (event.getEntity() instanceof ServerPlayer newPlayer && newPlayer.level() != event.getOriginal().level())
			Common.EVENT.onPlayerChangedDimension(newPlayer, newPlayer.level());
	}
	@SubscribeEvent
	public static void onQuit(PlayerEvent.PlayerLoggedOutEvent event) {
		Common.EVENT.onPlayerQuit((ServerPlayer) event.getEntity());
	}

	@OnlyIn(Dist.CLIENT)
	@EventBusSubscriber(modid = Common.MOD_ID, value = Dist.CLIENT)
	public static class ClientInit {
		@SubscribeEvent
		public static void clientInit(FMLClientSetupEvent event) {
			Client.init();

			ModList modList = ModList.get();
			modList.getModContainerById(Common.MOD_ID).ifPresent(container ->
					container.registerExtensionPoint(IConfigScreenFactory.class, (modContainer, parentScreen) ->
							modList.isLoaded("cloth_config") ?
									new ConfigScreen().build(parentScreen) :
									new MissingConfigLibScreen(parentScreen)
					)
			);
		}
		@SubscribeEvent
		public static void registerCommand(RegisterClientCommandsEvent event) {
			if (! ModList.get().isLoaded("cloth_config"))
				return;
			event.getDispatcher().register(Commands.literal(Common.MOD_ID + "config").executes(context -> {
				Client.openConfigScreen();
				return 1;
			}));
		}
		@SubscribeEvent
		public static void registerPayload(RegisterPayloadHandlersEvent event) {
			event.registrar("1").commonBidirectional(DimensionPayload.TYPE, DimensionPayload.CODEC,
					(payload, context) -> {},  // Do nothing on toServer packet.
					(payload, context) -> Client.NETWORK.handleDimensionPayload(payload)
			);
		}
		@SubscribeEvent
		public static void registerPayloadHandler(RegisterClientPayloadHandlersEvent event) {
			event.register(WeatherPayload.TYPE, (payload, context) -> Client.NETWORK.handleWeatherPayload(payload));
			event.register(UploadRequestPayload.TYPE, (payload, context) -> Client.NETWORK.handleUploadRequestPayload());
		}
		@SubscribeEvent
		public static void onJoin(ClientPlayerNetworkEvent.LoggingIn event) {
			Client.EVENT.onJoin();
			Client.EVENT.onLevelChanged(event.getPlayer().level());  // CLONE event no trigger when player first join a level
		}
		// PlayerChangedDimensionEvent only trigger on logical side, when logical side is remote, that event will never trigger on client.
		// ClientPlayerNetworkEvent.Clone trigger both change dimension & respawn ACROSS dimension, here must use it.
		@SubscribeEvent
		public static void onChangedDimension(ClientPlayerNetworkEvent.Clone event) {
			if (event.getOldPlayer().level() != event.getNewPlayer().level())  // filter out respawn in same dimension...
				Client.EVENT.onLevelChanged(event.getNewPlayer().level());
		}
		@SubscribeEvent
		public static void onClientTick(ClientTickEvent.Post event) {
			Client.EVENT.onTick(Minecraft.getInstance());
		}
		@SubscribeEvent
		public static void onQuit(ClientPlayerNetworkEvent.LoggingOut event) {
			Client.EVENT.onQuit(event.getPlayer());
		}
	}

	@OnlyIn(Dist.DEDICATED_SERVER)
	@EventBusSubscriber(modid = Common.MOD_ID, value = Dist.DEDICATED_SERVER)
	public static class ServerInit {
		@SubscribeEvent
		public static void registerNetwork(RegisterPayloadHandlersEvent event) {
			event.registrar("1").commonBidirectional(DimensionPayload.TYPE, DimensionPayload.CODEC,
					(payload, context) -> DedicatedServer.handleDimensionPayload(payload, context.player()),
					(payload, context) -> {}  // Wants to handler a toClient packet on DedicatedServer? ur joking...
			);
		}
		@SubscribeEvent
		public static void registerCommand(RegisterCommandsEvent event) {
			DedicatedServer.registerCommand(event.getDispatcher());
		}
	}
}
*///? }
