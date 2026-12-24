package com.rezeromod;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Petelgeuse Romanee-Conti (Tembellik Baspiskoposu).
 * Simdilik gorunumu vanilla bir buyucu (Evoker); ozel model sonra eklenecek.
 * Boss, ozel isminden taninir; yetenekleri her 5 tickte kontrol edilir.
 */
public final class BetelgeuseBoss {
	public static final String NAME = "Petelgeuse Roman\u00e9e-Conti";
	private static final String NAME_PREFIX = "Petelgeuse";
	private static final float MAX_HEALTH = 300.0f;

	private BetelgeuseBoss() {}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(BetelgeuseBoss::tick);
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof Mob m && isBoss(m)) onDeath((ServerLevel) m.level(), m);
		});
	}

	public static boolean isBoss(Mob m) {
		return m.hasCustomName() && m.getCustomName().getString().startsWith(NAME_PREFIX);
	}

	// ---------------------------------------------------------------- spawn

	public static Mob spawn(ServerLevel level, ServerPlayer p) {
		Mob boss = EntityTypes.WITHER_SKELETON.create(level, EntitySpawnReason.MOB_SUMMONED);
		if (boss == null) return null;

		Vec3 pos = p.position().add(p.getLookAngle().scale(6.0));
		boss.setPos(pos.x, p.getY(), pos.z);

		var hp = boss.getAttribute(Attributes.MAX_HEALTH);
		if (hp != null) hp.setBaseValue(MAX_HEALTH);
		var kb = boss.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
		if (kb != null) kb.setBaseValue(0.6);
		boss.setHealth(MAX_HEALTH);

		boss.setCustomName(Component.literal(NAME));
		boss.setCustomNameVisible(true);
		boss.setPersistenceRequired();
		boss.setTarget(p);

		level.addFreshEntity(boss);
		level.sendParticles(ParticleTypes.SQUID_INK, pos.x, p.getY() + 1.0, pos.z, 80, 0.6, 1.0, 0.6, 0.08);
		Spells.sound(level, pos, SoundEvents.ELDER_GUARDIAN_CURSE, 0.5f);
		Msg.send(p, Component.translatable("message.rezero.boss_spawn"), false);
		return boss;
	}

	// ----------------------------------------------------------------- tick

	private static void tick(MinecraftServer server) {
		int t = server.getTickCount();
		if (t % 5 != 0) return;

		Set<Mob> bosses = new LinkedHashSet<>();
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			ServerLevel lvl = (ServerLevel) p.level();
			bosses.addAll(lvl.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(48.0),
				m -> m.isAlive() && isBoss(m)));
		}
		for (Mob b : bosses) act((ServerLevel) b.level(), b, t);
	}

	private static void act(ServerLevel level, Mob boss, int t) {
		float ratio = boss.getHealth() / boss.getMaxHealth();

		// Yakindaki oyunculara boss cani
		if (t % 10 == 0) {
			AABB area = boss.getBoundingBox().inflate(48.0);
			for (ServerPlayer pl : level.getEntitiesOfClass(ServerPlayer.class, area)) {
				Msg.send(pl, Component.translatable("hud.rezero.boss",
					(int) Math.ceil(boss.getHealth()), (int) MAX_HEALTH), true);
			}
		}

		// Karanlik aura
		if (t % 10 == 0) {
			level.sendParticles(ParticleTypes.SQUID_INK, boss.getX(), boss.getY() + 1.0, boss.getZ(),
				6, 0.5, 0.8, 0.5, 0.02);
		}

		// Faz 3: delirme
		if (ratio < 0.25f && t % 20 == 0) {
			boss.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 1));
			boss.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 60, 1));
		}

		LivingEntity target = boss.getTarget();
		if (target == null || !target.isAlive()) return;
		int offset = Math.floorMod(boss.getId(), 20) * 5;

		// Gorunmez Eller: hedefi kendine ceker (her 5 saniyede)
		if (t % 100 == offset) unseenHands(level, boss, target);

		// Faz 2: yer sarsintisi + karanlik kure (her 8 saniyede)
		if (ratio < 0.5f && t % 160 == Math.floorMod(offset, 160)) shockwave(level, boss);
	}

	// ------------------------------------------------------------ yetenekler

	private static void unseenHands(ServerLevel level, Mob boss, LivingEntity target) {
		double dist = boss.distanceTo(target);
		if (dist < 4.0 || dist > 30.0) return;

		Vec3 from = boss.getEyePosition();
		Vec3 to = target.position().add(0, target.getBbHeight() / 2, 0);
		Spells.beam(level, from, to, ParticleTypes.WITCH);
		Spells.beam(level, from.add(0.3, 0, 0), to, ParticleTypes.SQUID_INK);
		Spells.beam(level, from.add(-0.3, 0, 0), to, ParticleTypes.SQUID_INK);

		target.hurtServer(level, level.damageSources().mobAttack(boss), 6.0f);

		Vec3 dir = boss.position().subtract(target.position()).normalize();
		double pull = Math.min(dist - 2.5, 9.0);
		Vec3 dest = target.position().add(dir.scale(pull));
		if (target instanceof ServerPlayer sp) {
			sp.teleportTo(level, dest.x, sp.getY(), dest.z, Set.of(), sp.getYRot(), sp.getXRot(), true);
		} else {
			target.setPos(dest.x, target.getY(), dest.z);
		}
		Spells.sound(level, dest, SoundEvents.ENDERMAN_TELEPORT, 0.6f);
	}

	private static void shockwave(ServerLevel level, Mob boss) {
		Vec3 c = boss.position();
		double r = 7.0;
		AABB box = new AABB(c.x - r, c.y - 3, c.z - r, c.x + r, c.y + 3, c.z + r);
		for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, box)) {
			p.hurtServer(level, level.damageSources().mobAttack(boss), 8.0f);
			p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
			p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1));
		}
		ShamakZones.add(level, c.add(0, 1, 0), 6.0, 120, boss.getUUID());
		Spells.ring(level, c, 3.0, ParticleTypes.SQUID_INK);
		Spells.ring(level, c, 7.0, ParticleTypes.WITCH);
		Spells.sound(level, c, SoundEvents.ELDER_GUARDIAN_CURSE, 0.7f);
	}

	// ---------------------------------------------------------------- olum

	private static void onDeath(ServerLevel level, Mob boss) {
		Vec3 p = boss.position();
		level.sendParticles(ParticleTypes.SQUID_INK, p.x, p.y + 1.0, p.z, 120, 0.8, 1.2, 0.8, 0.1);
		drop(level, p, new ItemStack(ModItems.UNSEEN_HAND_TOME));
		drop(level, p, new ItemStack(ModItems.MANA_CRYSTAL, 6));
		drop(level, p, new ItemStack(ModItems.WITCH_FACTOR));
		for (ServerPlayer pl : level.getEntitiesOfClass(ServerPlayer.class, boss.getBoundingBox().inflate(48.0))) {
			Msg.send(pl, Component.translatable("message.rezero.boss_dead"), false);
		}
	}

	private static void drop(ServerLevel level, Vec3 p, ItemStack stack) {
		level.addFreshEntity(new ItemEntity(level, p.x, p.y + 0.5, p.z, stack));
	}
}
