package com.rimo.sfcr.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jetbrains.annotations.NotNull;

import static com.rimo.sfcr.VersionUtil.getId;

/**
 * an empty packet to notice client upload its config
 */
public record UploadRequestPayload() implements CustomPacketPayload {
	public static final Type<UploadRequestPayload> TYPE = new CustomPacketPayload.Type<>(getId("upload_request_s2c"));
	public static final StreamCodec<FriendlyByteBuf, UploadRequestPayload> CODEC = StreamCodec.of(
			((buf, value) -> {}),
			buf -> new UploadRequestPayload()
	);
	@Override
	public @NotNull Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}