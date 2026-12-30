package com.rimo.sfcr.network;

import com.google.gson.JsonSyntaxException;
import com.rimo.sfcr.config.SharedConfig;
import net.minecraft.resources.Identifier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import static com.rimo.sfcr.Common.LOGGER;
import static com.rimo.sfcr.Common.MOD_ID;
import static com.rimo.sfcr.VersionUtil.getId;

/**
 * Contains:<br>
 * 1.String dimensionName - use to load specific config, sent when player join at first time and dimension change. <br>
 * 2.SharedConfig config - the dimension's dedicated shared config ({@code null} when there is no dedicated content)<br>
 * 3.Long seed - use to init sampler.
 */
public record DimensionPayload(Identifier id, @Nullable SharedConfig config, long seed) implements CustomPacketPayload {
	public static final Type<DimensionPayload> TYPE = new CustomPacketPayload.Type<>(getId("dimension"));
	public static final StreamCodec<FriendlyByteBuf, DimensionPayload> CODEC = StreamCodec.of(
			((buf, value) -> {
				buf.writeUtf(value.id.toString());
				buf.writeUtf(value.config == null ? "" : value.config.toString());
				buf.writeLong(value.seed);
			}),
			buf -> {
				String rawId = buf.readUtf();
				String configJson = buf.readUtf();
				long seed = buf.readLong();
				int colon = rawId.indexOf(':');
				if (colon < 0)
					throw new IllegalArgumentException("Invalid dimension id '" + rawId + "', expect exactly one ':' like minecraft:overworld");
				Identifier id = getId(rawId.substring(0, colon), rawId.substring(colon + 1));
				if (! configJson.isEmpty()) {
					try {
						return new DimensionPayload(id, new SharedConfig(id).fromString(configJson), seed);
					} catch (JsonSyntaxException e) {
						LOGGER.error("{} cannot read sharedConfig sent for '{}'", MOD_ID, rawId);
					}
				}
				return new DimensionPayload(id, null, seed);
			}
	);
	@Override
	public @NotNull Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
