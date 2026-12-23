package com.magdrive_twist.client.hud;

import com.magdrive_twist.client.MagDriveTwistClient;
import com.magdrive_twist.client.gui.TensionDialScreen;
import net.minecraft.client.MinecraftClient;

/** HUD 가 알아야 하는 화면·키 상태. */
final class MagDriveScreens {
	private MagDriveScreens() {
	}

	static boolean isTuning(MinecraftClient client) {
		return client.currentScreen instanceof TensionDialScreen;
	}

	static String cfopKeyName() {
		return "[" + MagDriveTwistClient.cfopKeyText() + "] CFOP";
	}
}
