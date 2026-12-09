package br.tec.vico.bloodmoon;

import com.mojang.serialization.Codec;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Bloodmoon implements ModInitializer {
	public static final String MOD_ID = "bloodmoon";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	public static final AttachmentType<Boolean> ACTIVE = AttachmentRegistry.create(id("active"),
			builder -> builder.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));
	static final AttachmentType<Long> LAST_ANNOUNCED_NIGHT = AttachmentRegistry.createPersistent(id("last_announced_night"), Codec.LONG);

	@Override
	public void onInitialize() {
		var spawner = new BloodmoonSpawner(BloodmoonConfig.load());
		ServerTickEvents.END_LEVEL_TICK.register(spawner::tick);
		LOGGER.info("Initializing Bloodmoon");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
