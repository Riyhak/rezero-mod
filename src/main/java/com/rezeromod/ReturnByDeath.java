package com.rezeromod;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

import java.util.Set;

/** Subaru'nun yetenegi: oldugunda son kayit noktasina geri doner. */
public final class ReturnByDeath {
	private ReturnByDeath() {}

	public static void init() {
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
			if (!(entity instanceof ServerPlayer p)) return true;
			PlayerData d = ReZeroState.get(p.getUUID());
			if (!d.returnByDeath || d.save == null) return true;
			trigger(p, d);
			return false; // olumu iptal et
		});
	}

	private static void trigger(ServerPlayer p, PlayerData d) {
		ServerLevel from = (ServerLevel) p.level();
		MinecraftServer server = from.getServer();
		ServerLevel to = ReZeroState.levelOf(server, d.save.dim);

		d.deaths++;

		// Olum noktasinda kara duman
		from.sendParticles(ParticleTypes.SQUID_INK, p.getX(), p.getY() + 1.0, p.getZ(),
			80, 0.4, 0.8, 0.4, 0.08);
		from.playSound((Player) null, p.getX(), p.getY(), p.getZ(),
			SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 1.0f, 0.6f);

		// Dirilis
		p.setHealth(p.getMaxHealth());
		p.getFoodData().setFoodLevel(20);
		p.clearFire();
		p.removeAllEffects();
		p.fallDistance = 0;
		p.setAirSupply(p.getMaxAirSupply());
		d.mana = PlayerData.MAX_MANA / 2;
		d.scentTicks = 6000; // 5 dakika Cadi Kokusu

		p.teleportTo(to, d.save.x, d.save.y, d.save.z, Set.of(), d.save.yaw, d.save.pitch, true);

		// Travma: gozler kararir, bas doner
		p.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 200, 0));
		p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0));
		p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 1));

		to.sendParticles(ParticleTypes.REVERSE_PORTAL, d.save.x, d.save.y + 1.0, d.save.z,
			60, 0.4, 0.8, 0.4, 0.1);
		to.playSound((Player) null, d.save.x, d.save.y, d.save.z,
			SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 0.5f);

		Msg.send(p, Component.translatable("message.rezero.returned", d.deaths), false);
		Msg.send(p, Component.translatable("message.rezero.scent"), false);
	}
}
