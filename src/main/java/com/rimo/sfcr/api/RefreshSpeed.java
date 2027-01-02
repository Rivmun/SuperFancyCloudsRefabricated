package com.rimo.sfcr.api;

import net.minecraft.network.chat.Component;

import static com.rimo.sfcr.VersionUtil.t;

public enum RefreshSpeed {
	// keys resolve to text.sfcr.enum.cloudRefreshSpeed.* — VersionUtil#t is a trivial static method,
	// so evaluating it here cannot pull any client-only class into this enum's initialization.
	VERY_SLOW(40, t("enum.cloudRefreshSpeed.VERY_SLOW")),
	SLOW(30, t("enum.cloudRefreshSpeed.SLOW")),
	NORMAL(20, t("enum.cloudRefreshSpeed.NORMAL")),
	FAST(10, t("enum.cloudRefreshSpeed.FAST")),
	VERY_FAST(5, t("enum.cloudRefreshSpeed.VERY_FAST"));

	private final int value;
	private final Component name;

	RefreshSpeed(int value, Component name) {
		this.value = value;
		this.name = name;
	}

	public int getValue() {
		return value;
	}

	public Component getName() {
		return name;
	}
}
