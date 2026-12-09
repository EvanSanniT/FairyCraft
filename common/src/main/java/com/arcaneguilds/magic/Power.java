package com.arcaneguilds.magic;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.config.ServerSettings;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.kit.PowerConfig;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Step 2.2 mage power scale: 100 HP baseline via attribute modifier, x10 spell damage vs non-boss
 * monsters, half mob damage taken by mages, and mage bare-fist bonus. Clash math continues to use
 * pre-monster damage and never passes through {@link #monsterMultiplier(LivingEntity)}.
 */
public final class Power {
    private Power() {}

    public static final ResourceLocation MAGE_HEALTH_ID = ArcaneGuilds.id("mage_max_health");
    public static final TagKey<EntityType<?>> BOSSES =
            TagKey.create(Registries.ENTITY_TYPE, ArcaneGuilds.id("bosses"));

    public static PowerConfig config() {
        return MagicKits.power();
    }

    /** True for any non-boss {@link Mob}; excludes players, non-mobs and entities in {@code arcaneguilds:bosses}. */
    public static boolean isNonBossMonster(LivingEntity target) {
        return target instanceof Mob && !target.getType().is(BOSSES);
    }

    /** Monster bonus applied to spells against non-boss mobs (1.0 vs players and bosses). */
    public static float monsterMultiplier(LivingEntity target) {
        return isNonBossMonster(target) ? (float) config().monsterBonus() : 1.0f;
    }

    /** Player/clash damage scale: raw x ServerSettings.damageMultiplier() x MageLevel. */
    public static float playerDamageFor(ServerPlayer caster, float raw) {
        if (raw <= 0f) return 0f;
        float mult = raw * (float) ServerSettings.damageMultiplier();
        return caster == null ? mult : Casting.state(caster).mageLevel().spellDamage(mult);
    }

    /** Applies the monster bonus to an already player-scaled damage value. */
    public static float applyMonsterBonus(LivingEntity target, float playerScaled) {
        return playerScaled * monsterMultiplier(target);
    }

    /** Full spell damage against {@code target}: raw x damageMultiplier x MageLevel x monsterBonus. */
    public static float damageFor(ServerPlayer caster, LivingEntity target, float raw) {
        return applyMonsterBonus(target, playerDamageFor(caster, raw));
    }

    /** Synchronizes {@code mage_max_health} for one player; heals to full only when first applied. */
    public static void syncAttributes(ServerPlayer player) {
        if (player == null) return;
        AttributeInstance attr = player.getAttribute(Attributes.MAX_HEALTH);
        if (attr == null) return;
        boolean chosen = PlayerStore.INSTANCE.magic(player).hasChosen();
        double bonus = config().mageMaxHealth() - 20.0;
        AttributeModifier existing = attr.getModifier(MAGE_HEALTH_ID);
        if (chosen) {
            if (existing == null || Math.abs(existing.amount() - bonus) > 1e-4) {
                boolean firstTime = existing == null;
                if (existing != null) attr.removeModifier(MAGE_HEALTH_ID);
                if (Math.abs(bonus) > 1e-4) {
                    attr.addPermanentModifier(new AttributeModifier(
                            MAGE_HEALTH_ID, bonus, AttributeModifier.Operation.ADD_VALUE));
                }
                if (firstTime) player.setHealth(player.getMaxHealth());
            }
        } else if (existing != null) {
            attr.removeModifier(MAGE_HEALTH_ID);
            if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
        }
    }

    public static void syncAll(MinecraftServer server) {
        if (server == null) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) syncAttributes(p);
    }

    /** Result of scaling incoming attack/mob damage at the start of {@code LivingEntity.hurt}. */
    public record IncomingResult(float amount, boolean mageFistHit, boolean fistMonsterBonus) {}

    /**
     * Applies mage empty-hand fist bonuses (leaving weapons untouched) and halves incoming damage
     * from {@link Mob} attackers onto chosen mages (players, fall, fire and void stay full strength).
     */
    public static IncomingResult scaleIncoming(LivingEntity victim, DamageSource source, float amount, boolean formOverride) {
        PowerConfig cfg = config();
        boolean fistHit = false;
        boolean fistMonster = false;
        if (!formOverride
                && source.getDirectEntity() instanceof ServerPlayer attacker
                && source.is(DamageTypes.PLAYER_ATTACK)
                && attacker.getMainHandItem().isEmpty()
                && PlayerStore.INSTANCE.magic(attacker).hasChosen()) {
            amount = scaleFistAmount(amount, cfg, isNonBossMonster(victim));
            fistHit = amount > 0f;
            fistMonster = isNonBossMonster(victim) && cfg.fistMonsterBonus() > 1.0;
        }
        if (victim instanceof ServerPlayer mage
                && PlayerStore.INSTANCE.magic(mage).hasChosen()
                && source.getEntity() instanceof Mob) {
            amount *= (float) cfg.mobDamageTaken();
        }
        return new IncomingResult(amount, fistHit, fistMonster);
    }

    /** Pure math helper tested in {@code PowerTest}: scales an empty-hand mage punch. */
    public static float scaleFistAmount(float baseAmount, PowerConfig cfg, boolean nonBossMonster) {
        if (baseAmount <= 0f) return baseAmount;
        float withPlayers = baseAmount + (float) cfg.fistBonusVsPlayers();
        return nonBossMonster ? withPlayers * (float) cfg.fistMonsterBonus() : withPlayers;
    }
}
