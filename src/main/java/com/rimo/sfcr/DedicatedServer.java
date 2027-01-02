package com.rimo.sfcr;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.rimo.sfcr.api.ApiDebug;
import com.rimo.sfcr.config.SharedConfig;
import com.rimo.sfcr.loaders.AbstractPlatform;
import com.rimo.sfcr.network.DimensionPayload;
import com.rimo.sfcr.network.UploadRequestPayload;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.player.Player;

import static com.rimo.sfcr.Common.*;
import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public class DedicatedServer {
	public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(literal(MOD_ID)
				.then(literal("help")
						.requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
						.executes(context -> {
							VersionUtil.sendSystemMessage(context, "- - - - - SFCR Help Page - - - - -");
							VersionUtil.sendSystemMessage(context, "/sfcr help - Show this page.");
							VersionUtil.sendSystemMessage(context, "/sfcr status - Show current dimension's config.");
							VersionUtil.sendSystemMessage(context, "/sfcr service [true|false] - Set SFCR server activity.");
							VersionUtil.sendSystemMessage(context, "/sfcr logical [true|false] - Set whether NCNR function affect to logical behavior.");
							VersionUtil.sendSystemMessage(context, "/sfcr debug [true|false] - Set SFCR should output more log or not.");
							VersionUtil.sendSystemMessage(context, "/sfcr upload - upload your current config to server as current dimension specific config.");
							return 1;
						})
				)
				.then(literal("status")
						.requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
						.executes(context -> {
							ServerLevel level = context.getSource().getLevel();
							Identifier id = level.dimension().identifier();
							SharedConfig cached = DIMENSION.getDimensionConfig(level);
							if (cached == null) {   // absent from cache entirely
								VersionUtil.sendSystemMessage(context, "§4[SFCRe] Got an error that config cache of " + id + " is not found, please re-enter dimension or reload server.");
								LOGGER.error("{} unable to print config for {} at {}. It shouldn't be happened...", MOD_ID, context.getSource().getTextName(), id);
							} else if (cached == CONFIG && ! id.equals(SharedConfig.OVERWORLD)) {   // cached but not an independent file
								VersionUtil.sendSystemMessage(context, "[SFCRe] This dimension '" + id + "' has no config.");
								VersionUtil.sendSystemMessage(context, "[SFCRe] Use '/sfcr upload' to upload your current config to server.");
							} else {
								VersionUtil.sendSystemMessage(context, "[SFCRe] Dimension config of '" + id + "' are:");
								VersionUtil.sendSystemMessage(context, cached.toString());
							}
							return 1;
						})
				)
				.then(literal("service")
						.requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
						.then(argument("e", BoolArgumentType.bool())
								.executes(context -> {
									CONFIG.setEnableServer(context.getArgument("e", Boolean.class));
									CONFIG.save();  //dedicated server not replaced config instance while dimension load, we can save() directly.
									VersionUtil.sendSystemMessage(context, "[SFCRe] service status changed!");
									return 1;
								})
						)
				)
				.then(literal("logical")
						.requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
						.then(argument("e", BoolArgumentType.bool())
								.executes(context -> {
									CONFIG.setCloudRainLogically(context.getArgument("e", Boolean.class));
									CONFIG.save();
									VersionUtil.sendSystemMessage(context, "[SFCRe] NoCloudNoRain for logical side status changed!");
									return 1;
								})
						)
				)
				.then(literal("debug")
						.requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
						.then(argument("e", BoolArgumentType.bool())
								.executes(context -> {
									CONFIG.setEnableDebug(context.getArgument("e", Boolean.class));
									CONFIG.save();
									VersionUtil.sendSystemMessage(context, "[SFCRe] Debug status changed!");
									return 1;
								})
						)
						.then(literal("api")
								.executes(context -> {
									new Thread(() -> {
										boolean oldDebug = CONFIG.isEnableDebug();
										CONFIG.setEnableDebug(true);
										try {
											Thread.sleep(1500);
										} catch (InterruptedException e) {
											Thread.currentThread().interrupt();
										}
										context.getSource().getServer().execute(() ->
												VersionUtil.sendSystemMessage(context, ApiDebug.getDebugString())
										);
										CONFIG.setEnableDebug(oldDebug);
									}).start();
									return 1;
								})
						)
				)
				.then(literal("upload")
						.requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_OWNER))
						.executes(context -> {
							ServerPlayer player = context.getSource().getPlayer();
							if (player == null) {
								VersionUtil.sendSystemMessage(context, "§4[SFCRe] Please cast it from client!");
								return 1;
							}
							if (! NETWORK.hasPlayer(player)) {
								VersionUtil.sendSystemMessage(context, "§4[SFCRe] You need to install SFCR first!");
								return 1;
							}
							AbstractPlatform.getInstance().sendToPlayer(player, new UploadRequestPayload());
							return 1;
						})
				)
		);
	}

	/**
	 * Shared Config Receiver<br>
	 * allows server can get a new dimension config uploaded by player
	 */
	public static void handleDimensionPayload(DimensionPayload payload, Player player) {
		Identifier id = payload.id();
		SharedConfig config = payload.config();
		if (! player.permissions().hasPermission(Permissions.COMMANDS_OWNER)) {  //check permission again
			VersionUtil.sendMessage(player, "§4[SFCRe] Your permission is not enough to upload config!");
			LOGGER.warn("{} was refuse a configJson uploaded by {} because his/her permission check was fail. But why he/she can use 'upload' command?",
					MOD_ID, player.getName().getString());
			return;
		}
		if (config == null) {  // decode failed or no config carried - nothing to save
			VersionUtil.sendMessage(player, "§4[SFCRe] You upload a config that server cannot read, please check your mod version!");
			LOGGER.error("{} receive a broken config of {}, uploaded by {}", MOD_ID, id, player.getName().getString());
			return;
		}
		VersionUtil.sendMessage(player, "[SFCRe] Config was successful upload!");
		LOGGER.info("{} receive a config of {}, uploaded by {}", MOD_ID, id, player.getName().getString());

		SharedConfig effective = config;
		if (id.equals(SharedConfig.OVERWORLD)) {  // the decoded instance is not CONFIG; merge into the global singleton instead of saving a detached copy
			CONFIG.set(config);
			CONFIG.save();
			effective = CONFIG;
		} else {
			config.save();
		}

		if (player instanceof ServerPlayer serverPlayer) {
			ServerLevel target = VersionUtil.findLevel(serverPlayer.level().getServer(), id);
			if (target != null)
				DIMENSION.setDimensionConfig(target, effective);
		}
	}
}
