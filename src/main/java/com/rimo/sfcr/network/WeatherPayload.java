package com.rimo.sfcr.network;

import com.rimo.sfcr.api.Weather;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jetbrains.annotations.NotNull;

import static com.rimo.sfcr.VersionUtil.getId;

/**
 * api {@link Weather} - use to pre-detect function, sent when weather will be changed.
 */
public record WeatherPayload(Weather weather) implements CustomPacketPayload {
	public static final Type<WeatherPayload> TYPE = new CustomPacketPayload.Type<>(getId("weather_s2c"));
	public static final StreamCodec<FriendlyByteBuf, WeatherPayload> CODEC = StreamCodec.of(
			(buf, value) -> buf.writeInt(value.weather.ordinal()),
			buf -> new WeatherPayload(Weather.values()[buf.readInt()])
	);
	@Override
	public @NotNull Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
