package com.rezeromod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Mana (Od) ve Return by Death durumunu tutar, kaydeder ve her tick isler. */
public final class ReZeroState {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Type MAP_TYPE = new TypeToken<Map<String, PlayerData>>() {}.getType();
	private static Map<String, PlayerData> data = new HashMap<>();

	/** Otomatik kayit noktasi araligi: 3 dakika (tick). */
	private static final int AUTO_SAVE_POINT_INTERVAL = 3600;

	private ReZeroState() {}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> load());
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			save();
			ShamakZones.clear();
		});
		ServerTickEvents.END_SERVER_TICK.register(ReZeroState::tick);
	}

	public static PlayerData get(UUID id) {
		return data.computeIfAbsent(id.toString(), k -> new PlayerData());
	}

	// ---------------------------------------------------------------- mana

	public static boolean spendMana(ServerPlayer p, int cost) {
		if (p.isCreative()) return true;
		PlayerData d = get(p.getUUID());
		if (d.mana < cost) return false;
		d.mana -= cost;
		return true;
	}

	public static void addMana(ServerPlayer p, int amount) {
		PlayerData d = get(p.getUUID());
		d.mana = Math.min(PlayerData.MAX_MANA, d.mana + amount);
	}

	// ---------------------------------------------------------- save point

	/** Dimension adini dondurur; Overworld/Nether/End disindakilerde null. */
	private static String dimName(ServerLevel level) {
		if (level.dimension() == Level.OVERWORLD) return "overworld";
		if (level.dimension() == Level.NETHER) return "nether";
		if (level.dimension() == Level.END) return "end";
		return null;
	}

	public static ServerLevel levelOf(MinecraftServer server, String name) {
		ResourceKey<Level> key = switch (name) {
			case "nether" -> Level.NETHER;
			case "end" -> Level.END;
			default -> Level.OVERWORLD;
		};
		ServerLevel level = server.getLevel(key);
		return level != null ? level : server.overworld();
	}

	public static boolean setSavePoint(ServerPlayer p) {
		ServerLevel level = (ServerLevel) p.level();
		String dim = dimName(level);
		if (dim == null) return false;
		PlayerData.SavePoint sp = new PlayerData.SavePoint();
		sp.dim = dim;
		sp.x = p.getX();
		sp.y = p.getY();
		sp.z = p.getZ();
		sp.yaw = p.getYRot();
		sp.pitch = p.getXRot();
		get(p.getUUID()).save = sp;
		return true;
	}

	private static boolean isSafe(ServerPlayer p) {
		if (!p.onGround()) return false;
		if (p.getHealth() < p.getMaxHealth() * 0.5f) return false;
		List<LivingEntity> hostiles = p.level().getEntitiesOfClass(
			LivingEntity.class,
			p.getBoundingBox().inflate(16.0),
			e -> e.getType().getCategory() == MobCategory.MONSTER
		);
		return hostiles.isEmpty();
	}

	// ---------------------------------------------------------------- tick

	private static void tick(MinecraftServer server) {
		int t = server.getTickCount();
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			PlayerData d = get(p.getUUID());

			// Od yenilenmesi: saniyede 4 mana
			if (t % 5 == 0 && d.mana < PlayerData.MAX_MANA) d.mana++;

			// Return by Death: oyun kendi "kayit noktasini" belirler
			if (d.returnByDeath && t % AUTO_SAVE_POINT_INTERVAL == 0 && isSafe(p)) {
				if (setSavePoint(p)) {
					Msg.send(p, Component.translatable("message.rezero.save_point"), true);
				}
			}

			// Cadi Kokusu: yakindaki canavarlar seni hedef alir
			if (d.scentTicks > 0) {
				d.scentTicks--;
				if (t % 20 == 0) {
					ServerLevel lvl = (ServerLevel) p.level();
					for (Mob m : lvl.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(32.0),
						e -> e.getType().getCategory() == MobCategory.MONSTER)) {
						if (m.getTarget() == null) m.setTarget(p);
					}
					lvl.sendParticles(ParticleTypes.SQUID_INK, p.getX(), p.getY() + 1.0, p.getZ(), 4, 0.4, 0.6, 0.4, 0.01);
				}
			}

			// Buyu kitabi elindeyken mana goster
			if (t % 10 == 0) {
				var item = p.getMainHandItem().getItem();
				if (item instanceof SpellItem || item == ModItems.MANA_CRYSTAL) {
					Msg.send(p, 
						Component.translatable("hud.rezero.mana", d.mana, PlayerData.MAX_MANA), true);
				}
			}
		}
		if (t % 6000 == 0) save();
	}

	// ------------------------------------------------------------ dosya IO

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("rezero_state.json");
	}

	public static void load() {
		Path f = file();
		if (!Files.exists(f)) return;
		try {
			String json = Files.readString(f);
			Map<String, PlayerData> loaded = GSON.fromJson(json, MAP_TYPE);
			if (loaded != null) data = loaded;
		} catch (Exception e) {
			ReZeroMod.LOGGER.error("rezero_state.json okunamadi", e);
		}
	}

	public static void save() {
		try {
			Files.createDirectories(file().getParent());
			Files.writeString(file(), GSON.toJson(data, MAP_TYPE));
		} catch (IOException e) {
			ReZeroMod.LOGGER.error("rezero_state.json yazilamadi", e);
		}
	}
}
