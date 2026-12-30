package com.rimo.sfcr;

import com.mojang.brigadier.context.CommandContext;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import static com.rimo.sfcr.Common.MOD_ID;

public class VersionUtil {
	public static Identifier getId(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	public static Identifier getId(String namespace, String path) {
		return Identifier.fromNamespaceAndPath(namespace, path);
	}

	public static float getLastFrameDuration() {
		return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
	}

	public static void sendSystemMessage(CommandContext<CommandSourceStack> c, String message) {
		c.getSource().sendSystemMessage(Component.nullToEmpty(message));
	}

	public static @Nullable ServerLevel findLevel(MinecraftServer server, Identifier id) {
		for (ServerLevel level : server.getAllLevels())
			if (level.dimension().identifier().equals(id))
				return level;
		return null;
	}

	public static void sendMessage(Player player, String message) {
		//? if = 1.21.11 {
		/*player.displayClientMessage(Component.nullToEmpty(message), false);
		*///? } else {
		player.sendSystemMessage(Component.nullToEmpty(message));
		//? }
	}
}
