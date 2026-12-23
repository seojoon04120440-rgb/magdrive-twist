package com.magdrive_twist;

import com.magdrive_twist.combat.TwistCombat;
import com.magdrive_twist.momentum.MomentumCore;
import com.magdrive_twist.network.ModPackets;
import com.magdrive_twist.registry.ModItems;
import com.magdrive_twist.registry.ModSounds;
import net.fabricmc.api.ModInitializer;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MagDriveTwistMod implements ModInitializer {
	public static final String MOD_ID = "magdrive_twist";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return new Identifier(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModSounds.register();
		ModItems.register();
		ModPackets.registerServer();
		MomentumCore.register();
		TwistCombat.register();
	}
}
