package com.rezeromod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Buyu uygulamalari. "ul" = guclendirilmis hali (Shift basili tutarken kullan).
 * Dondurulen deger: buyu basariyla kullanildi mi (mana ancak o zaman harcanir).
 */
public final class Spells {
	private Spells() {}

	// ------------------------------------------------------------ yardimcilar

	private static void sound(ServerLevel level, Vec3 pos, SoundEvent ev, float pitch) {
		level.playSound((Player) null, pos.x, pos.y, pos.z, ev, SoundSource.PLAYERS, 1.0f, pitch);
	}

	private static boolean blocked(ServerLevel level, Vec3 pos) {
		BlockPos bp = BlockPos.containing(pos);
		return !level.getBlockState(bp).getCollisionShape(level, bp).isEmpty();
	}

	/** Bakilan yonde ilk canliyi bulur (blokta durur). */
	private static LivingEntity targetEntity(ServerLevel level, ServerPlayer p, double range) {
		Vec3 eye = p.getEyePosition();
		Vec3 look = p.getLookAngle();
		for (double d = 1.0; d <= range; d += 0.5) {
			Vec3 pos = eye.add(look.scale(d));
			if (blocked(level, pos)) break;
			AABB box = new AABB(pos.x - 0.6, pos.y - 0.6, pos.z - 0.6, pos.x + 0.6, pos.y + 0.6, pos.z + 0.6);
			List<LivingEntity> hit = level.getEntitiesOfClass(LivingEntity.class, box,
				e -> e != p && e.isAlive() && !e.isSpectator());
			if (!hit.isEmpty()) return hit.get(0);
		}
		return null;
	}

	/** Bakilan nokta: canliya ya da bloga kadar. */
	private static Vec3 aimPoint(ServerLevel level, ServerPlayer p, double range) {
		Vec3 eye = p.getEyePosition();
		Vec3 look = p.getLookAngle();
		Vec3 last = eye.add(look.scale(1.0));
		for (double d = 1.0; d <= range; d += 0.5) {
			Vec3 pos = eye.add(look.scale(d));
			if (blocked(level, pos)) break;
			last = pos;
			AABB box = new AABB(pos.x - 0.5, pos.y - 0.5, pos.z - 0.5, pos.x + 0.5, pos.y + 0.5, pos.z + 0.5);
			if (!level.getEntitiesOfClass(LivingEntity.class, box, e -> e != p && e.isAlive()).isEmpty()) break;
		}
		return last;
	}

	private static List<LivingEntity> hostilesAround(ServerLevel level, Vec3 c, double r, ServerPlayer p) {
		AABB box = new AABB(c.x - r, c.y - r, c.z - r, c.x + r, c.y + r, c.z + r);
		return level.getEntitiesOfClass(LivingEntity.class, box, e ->
			e != p && e.isAlive()
				&& e.getType().getCategory() == MobCategory.MONSTER
				&& e.distanceToSqr(c) <= r * r);
	}

	private static void hurt(ServerLevel level, ServerPlayer p, LivingEntity e, float amount) {
		e.hurtServer(level, level.damageSources().playerAttack(p), amount);
	}

	private static void beam(ServerLevel level, Vec3 from, Vec3 to, ParticleOptions particle) {
		Vec3 dir = to.subtract(from);
		double len = dir.length();
		if (len < 0.01) return;
		Vec3 step = dir.scale(1.0 / len);
		for (double d = 0; d < len; d += 0.4) {
			Vec3 pt = from.add(step.scale(d));
			level.sendParticles(particle, pt.x, pt.y, pt.z, 1, 0.02, 0.02, 0.02, 0.0);
		}
	}

	private static void ring(ServerLevel level, Vec3 c, double r, ParticleOptions particle) {
		for (int i = 0; i < 48; i++) {
			double a = i * (Math.PI * 2 / 48);
			level.sendParticles(particle, c.x + Math.cos(a) * r, c.y + 0.2, c.z + Math.sin(a) * r,
				1, 0, 0.05, 0, 0.0);
		}
	}

	// ----------------------------------------------------------------- Shamak

	/** Shamak (Yin): karanlik kure. Ul Shamak daha genis ve uzun surer. */
	public static boolean shamak(ServerLevel level, ServerPlayer p, boolean ul) {
		Vec3 c = aimPoint(level, p, ul ? 24 : 16);
		double radius = ul ? 7.0 : 5.0;
		int ticks = ul ? 260 : 160;
		ShamakZones.add(level, c, radius, ticks, p.getUUID());
		level.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y, c.z, 40, radius / 3, radius / 3, radius / 3, 0.02);
		sound(level, c, SoundEvents.ENDERMAN_TELEPORT, 0.5f);
		return true;
	}

	// ------------------------------------------------------------------ Minya

	/** Minya (Buz): tek hedefe buz mizragi. Ul Minya: etrafindaki dusmanlari dondurur. */
	public static boolean minya(ServerLevel level, ServerPlayer p, boolean ul) {
		if (ul) {
			Vec3 c = p.position();
			for (LivingEntity e : hostilesAround(level, c, 6.0, p)) {
				hurt(level, p, e, 9.0f);
				e.setTicksFrozen(400);
				e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 3));
				level.sendParticles(ParticleTypes.SNOWFLAKE, e.getX(), e.getY() + 1, e.getZ(), 20, 0.3, 0.5, 0.3, 0.05);
			}
			ring(level, c, 3.0, ParticleTypes.SNOWFLAKE);
			ring(level, c, 6.0, ParticleTypes.SNOWFLAKE);
			level.sendParticles(ParticleTypes.SNOWFLAKE, c.x, c.y + 1, c.z, 80, 2.5, 1.0, 2.5, 0.1);
			sound(level, c, SoundEvents.GLASS_BREAK, 0.6f);
			return true;
		}
		LivingEntity target = targetEntity(level, p, 20.0);
		if (target == null) return false;
		hurt(level, p, target, 7.0f);
		target.setTicksFrozen(300);
		target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 2));
		beam(level, p.getEyePosition().add(0, -0.3, 0), target.position().add(0, target.getBbHeight() / 2, 0),
			ParticleTypes.SNOWFLAKE);
		level.sendParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getY() + 1, target.getZ(),
			25, 0.3, 0.5, 0.3, 0.05);
		sound(level, target.position(), SoundEvents.GLASS_BREAK, 1.2f);
		return true;
	}

	// ------------------------------------------------------------------- Fula

	/** Fula (Ruzgar): ileri dogru ruzgar bicagi. Ul Fula daha uzun, genis ve guclu. */
	public static boolean fula(ServerLevel level, ServerPlayer p, boolean ul) {
		double length = ul ? 16.0 : 10.0;
		double width = ul ? 1.6 : 0.9;
		float damage = ul ? 10.0f : 6.0f;
		Vec3 eye = p.getEyePosition();
		Vec3 look = p.getLookAngle();
		Set<LivingEntity> hit = new LinkedHashSet<>();

		for (double d = 1.0; d <= length; d += 0.5) {
			Vec3 pos = eye.add(look.scale(d));
			if (blocked(level, pos)) break;
			level.sendParticles(ParticleTypes.CLOUD, pos.x, pos.y - 0.3, pos.z, 2, width / 3, 0.1, width / 3, 0.01);
			if (((int) (d * 2)) % 4 == 0) {
				level.sendParticles(ParticleTypes.SWEEP_ATTACK, pos.x, pos.y - 0.3, pos.z, 1, 0, 0, 0, 0);
			}
			AABB box = new AABB(pos.x - width, pos.y - width, pos.z - width, pos.x + width, pos.y + width, pos.z + width);
			hit.addAll(level.getEntitiesOfClass(LivingEntity.class, box, e -> e != p && e.isAlive()));
		}

		if (hit.isEmpty()) {
			sound(level, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f);
			return true; // bos da olsa ruzgar essin
		}
		for (LivingEntity e : hit) {
			hurt(level, p, e, damage);
			double force = ul ? 1.8 : 1.2;
			e.push(look.x * force, ul ? 0.5 : 0.3, look.z * force);
		}
		sound(level, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f);
		return true;
	}

	// -------------------------------------------------------------------- Goa

	/** Goa (Ates): bakilan noktada ates patlamasi. Ul Goa daha genis ve yakici. */
	public static boolean goa(ServerLevel level, ServerPlayer p, boolean ul) {
		Vec3 c = aimPoint(level, p, 22.0);
		double radius = ul ? 5.0 : 2.8;
		float damage = ul ? 10.0f : 6.0f;
		float burnSeconds = ul ? 10.0f : 6.0f;

		AABB box = new AABB(c.x - radius, c.y - radius, c.z - radius, c.x + radius, c.y + radius, c.z + radius);
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box,
			e -> e != p && e.isAlive() && e.distanceToSqr(c) <= radius * radius)) {
			hurt(level, p, e, damage);
			e.igniteForSeconds(burnSeconds);
		}

		beam(level, p.getEyePosition().add(0, -0.3, 0), c, ParticleTypes.FLAME);
		level.sendParticles(ParticleTypes.FLAME, c.x, c.y, c.z, ul ? 160 : 70, radius / 2, radius / 3, radius / 2, 0.05);
		level.sendParticles(ParticleTypes.LAVA, c.x, c.y, c.z, ul ? 30 : 12, radius / 2, 0.3, radius / 2, 0.0);
		ring(level, c, radius, ParticleTypes.FLAME);
		sound(level, c, SoundEvents.FIRECHARGE_USE, 0.7f);
		return true;
	}

	// ------------------------------------------------------------ Gorunmez El

	/** Gorunmez El: hedefi uzaktan kendine ceker. Ul: havaya kaldirip yere vurur. */
	public static boolean unseenHand(ServerLevel level, ServerPlayer p, boolean ul) {
		LivingEntity target = targetEntity(level, p, ul ? 28.0 : 22.0);
		if (target == null) return false;

		Vec3 from = target.position();
		Vec3 to = p.position();
		Vec3 dir = to.subtract(from);
		double len = Math.max(0.1, Math.sqrt(dir.x * dir.x + dir.z * dir.z));

		if (ul) {
			// Kaldir ve firlat: yukari savrulur, dusunce hasar alir
			hurt(level, p, target, 8.0f);
			target.push(0.0, 1.3, 0.0);
			target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 2));
			target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
		} else {
			hurt(level, p, target, 4.0f);
			double pull = Math.min(2.0, 0.35 + len * 0.12);
			target.push(dir.x / len * pull, 0.35, dir.z / len * pull);
		}

		// Gorunmez eller: mor/kara parcacik cizgileri
		Vec3 start = p.getEyePosition().add(0, -0.4, 0);
		Vec3 end = target.position().add(0, target.getBbHeight() / 2, 0);
		beam(level, start, end, ParticleTypes.WITCH);
		beam(level, start.add(0.25, 0.1, 0), end, ParticleTypes.SQUID_INK);
		beam(level, start.add(-0.25, -0.1, 0), end, ParticleTypes.SQUID_INK);
		level.sendParticles(ParticleTypes.WITCH, end.x, end.y, end.z, 25, 0.4, 0.5, 0.4, 0.05);
		sound(level, target.position(), SoundEvents.ENDERMAN_TELEPORT, 0.6f);
		return true;
	}

	// ------------------------------------------------------------------- Hoom

	/** Hoom (sifa): kendini ve yakindaki oyunculari iyilestirir. Ul Hoom daha guclu ve genis. */
	public static boolean hoom(ServerLevel level, ServerPlayer p, boolean ul) {
		float amount = ul ? 12.0f : 6.0f;
		double radius = ul ? 8.0 : 5.0;
		boolean healedAny = false;

		AABB box = new AABB(p.getX() - radius, p.getY() - radius, p.getZ() - radius,
			p.getX() + radius, p.getY() + radius, p.getZ() + radius);
		for (ServerPlayer other : level.getEntitiesOfClass(ServerPlayer.class, box,
			e -> e.isAlive() && e.distanceToSqr(p) <= radius * radius)) {
			if (other.getHealth() >= other.getMaxHealth()) continue;
			other.heal(amount);
			if (ul) other.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
			level.sendParticles(ParticleTypes.HEART, other.getX(), other.getY() + 1.5, other.getZ(),
				8, 0.4, 0.4, 0.4, 0.02);
			healedAny = true;
		}
		if (!healedAny) return false;

		ring(level, p.position(), radius * 0.6, ParticleTypes.HAPPY_VILLAGER);
		sound(level, p.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f);
		return true;
	}
}
