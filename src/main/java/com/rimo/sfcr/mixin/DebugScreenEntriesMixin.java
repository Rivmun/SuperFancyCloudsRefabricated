package com.rimo.sfcr.mixin;

import com.rimo.sfcr.api.ApiDebug;
import com.rimo.sfcr.Client;
import com.rimo.sfcr.VersionUtil;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
//? if > 26.3 {
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.components.debug.DebugGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.resources.ResourceKey;
//? } else
//import org.spongepowered.asm.mixin.Shadow;

import static com.rimo.sfcr.Client.renderer;
import static com.rimo.sfcr.Common.DENSITY_DATA;

@Mixin(DebugScreenEntries.class)
public class DebugScreenEntriesMixin {
	@Unique	private static final Identifier sfcr$ID = VersionUtil.getId("debug");

	//? if > 26.3 {
	@Unique	private static final ResourceKey<DebugScreenEntry> sfcr$KEY = ResourceKey.create(ClientRegistries.DEBUG_SCREEN_ENTRY, sfcr$ID);
	@Unique	private static final DebugGroup sfcr$GROUP = DebugGroup.Builder.titleless().build();

	@Inject(method = "bootstrap(Lnet/minecraft/core/WritableRegistry;)V", at = @At("TAIL"))
	private static void sfcr$registerDebugEntryBootstrap(WritableRegistry<DebugScreenEntry> registry, CallbackInfo ci) {
		// Evaluate the debug text lazily inside display() so heavy mod statics
		// (Client/RENDERER/DATA) are not pulled in during the early bootstrap phase,
		// before the loader entrypoint has constructed its AbstractPlatform implementation.
		Registry.register(registry, sfcr$KEY, (displayer, level, levelChunk, levelChunk2) -> displayer.addToGroup(sfcr$GROUP, List.of(
				renderer.getDebugString(),
				DENSITY_DATA.getDebugString(),
				ApiDebug.getDebugString(),
				Client.getDebugString()
		)));
	}
	//? } else {
	/*@Shadow public static Identifier register(Identifier resourceLocation, DebugScreenEntry debugScreenEntry) {return null;}

	@Inject(method = "<clinit>()V", at = @At("RETURN"))
	private static void sfcr$registerDebugEntry(CallbackInfo ci) {
		register(sfcr$ID, (displayer, level, levelChunk, levelChunk2) -> {
			displayer.addToGroup(sfcr$ID, List.of(
					renderer.getDebugString(),
					DENSITY_DATA.getDebugString(),
					ApiDebug.getDebugString(),
					Client.getDebugString()
			));
		});
	}
	*///? }
}
