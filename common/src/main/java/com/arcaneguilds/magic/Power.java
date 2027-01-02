package com.arcaneguilds.magic;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.config.ServerSettings;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.balance.FairFights;
import com.arcaneguilds.magic.kit.PowerConfig;
import com.arcaneguilds.magic.progress.Stat;
import com.arcaneguilds.magic.progress.Stats;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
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
 * Mage power scale (Step 2.2) + seven-stat integration (Step 2.4): 100+ HP & Speed attributes,
 * Magic Power on spells, Strength on fists/form melee, and Defense after mob halving. Clash math
 * continues to use {@link #playerDamageFor(ServerPlayer, float)} without Magic Power or monster bonus.
 */
public final class Power {
    private Power() {}

    public static final ResourceLocation MAGE_HEALTH_ID = ArcaneGuilds.id("mage_max_health");
    public static final ResourceLocation MAGE_SPEED_ID = ArcaneGuilds.id("mage_speed");
    public static final ResourceLocation MAGE_STEADY_ID = ArcaneGuilds.id("mage_tank_steady");
    public static final TagKey<EntityType<?>> BOSSES =
            TagKey.create(Registries.ENTITY_TYPE, ArcaneGuilds.id("bosses"));

    public static PowerConfig config() {
        return MagicKits.power();
    }

    /** Step 2.8: a game number as players read it (x display_scale), e.g. 100 HP reads "1,000". */
    public static String shown(double raw) {
        return String.format(java.util.Locale.ROOT, "%,d", config().shown(raw));
    }

    /** True for any non-boss {@link Mob}; excludes players, Celestial spirits, non-mobs and entities in {@code arcaneguilds:bosses}. */
    public static boolean isNonBossMonster(LivingEntity target) {
        return target instanceof Mob && !(target instanceof SpiritCompanion) && !target.getType().is(BOSSES);
    }

    /** Monster bonus applied to spells against non-boss mobs (1.0 vs players and bosses). */
    public static float monsterMultiplier(LivingEntity target) {
        return isNonBossMonster(target) ? (float) config().monsterBonus() : 1.0f;
    }

    /** Clash/base damage scale: raw x ServerSettings.damageMultiplier() (no Magic Power or monster bonus). */
    public static float playerDamageFor(ServerPlayer caster, float raw) {
        if (raw <= 0f) return 0f;
        return raw * (float) ServerSettings.damageMultiplier();
    }

    /** Applies the monster bonus to an already scaled damage value. */
    public static float applyMonsterBonus(LivingEntity target, float playerScaled) {
        return playerScaled * monsterMultiplier(target);
    }

    /** Applies Magic Power and monster bonus to a player-scaled spell hit. */
    public static float applySpellScale(ServerPlayer caster, LivingEntity target, float playerScaled) {
        return applySpellScale(Stats.magicPowerMultiplier(caster), target, playerScaled);
    }

    /** Applies a pre-snapshotted Magic Power multiplier and monster bonus to a spell hit. */
    public static float applySpellScale(float magicPowerMultiplier, LivingEntity target, float playerScaled) {
        if (playerScaled <= 0f) return 0f;
        return applyMonsterBonus(target, playerScaled * magicPowerMultiplier);
    }

    /** Full spell damage against {@code target}: raw x damageMultiplier x magicPower x monsterBonus. */
    public static float damageFor(ServerPlayer caster, LivingEntity target, float raw) {
        return applySpellScale(caster, target, playerDamageFor(caster, raw));
    }

    /** Form melee damage against {@code target}: raw x damageMultiplier x strength x monsterBonus. */
    public static float formMeleeDamageFor(ServerPlayer caster, LivingEntity target, float raw) {
        return applyMonsterBonus(target, playerDamageFor(caster, raw) * Stats.strengthMultiplier(caster));
    }

    static float weaponMeleeDamageFor(ServerPlayer caster, LivingEntity target, float raw) {
        double monster = isNonBossMonster(target) ? config().fistMonsterBonus() : 1;
        return playerDamageFor(caster, raw) * Stats.strengthMultiplier(caster)
                * TravelModes.giantPower(caster) * (float) monster;
    }

    /** Synchronizes {@code mage_max_health} and {@code mage_speed}; heals to full only when first applied. */
    /**
     * PR 160 zeroed vanilla armour with this modifier. Evan (Dec 20, later): vanilla armour keeps its normal stats,
     * they are just small next to FairyCraft power, so the old modifier is only removed from players who still carry it.
     */
    public static final ResourceLocation VANILLA_ARMOUR_OFF_ID = ArcaneGuilds.id("vanilla_armour_off");

    /** Removes the old vanilla-armour-off modifier, if a player still has it. */
    static void vanillaArmourBack(ServerPlayer player) {
        for (var holder : java.util.List.of(Attributes.ARMOR, Attributes.ARMOR_TOUGHNESS)) {
            AttributeInstance attr = player.getAttribute(holder);
            if (attr != null && attr.getModifier(VANILLA_ARMOUR_OFF_ID) != null) attr.removeModifier(VANILLA_ARMOUR_OFF_ID);
        }
    }

    public static void syncAttributes(ServerPlayer player) {
        if (player == null) return;
        vanillaArmourBack(player);
        MagicData data = PlayerStore.INSTANCE.magic(player);
        boolean chosen = data.hasChosen();
        AttributeInstance healthAttr = player.getAttribute(Attributes.MAX_HEALTH);
        if (healthAttr != null) {
            double targetMax = Math.min(Stats.GAME_HEALTH_CAP, Stats.maxHealth(data, config(), Stats.config()));
            double bonus = targetMax - 20.0;
            AttributeModifier existing = healthAttr.getModifier(MAGE_HEALTH_ID);
            if (chosen) {
                if (existing == null || Math.abs(existing.amount() - bonus) > 1e-4) {
                    boolean firstTime = existing == null;
                    if (existing != null) healthAttr.removeModifier(MAGE_HEALTH_ID);
                    if (Math.abs(bonus) > 1e-4) {
                        healthAttr.addPermanentModifier(new AttributeModifier(
                                MAGE_HEALTH_ID, bonus, AttributeModifier.Operation.ADD_VALUE));
                    }
                    if (firstTime) player.setHealth(player.getMaxHealth());
                    else if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
                }
            } else if (existing != null) {
                healthAttr.removeModifier(MAGE_HEALTH_ID);
                if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
            }
        }
        AttributeInstance speedAttr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttr != null) {
            double speedBonus = chosen ? Stats.speedBonus(data.stat(Stat.SPEED), Stats.config()) : 0.0;
            // Step 2.8: Speed magics move 10% faster on top of the Speed stat.
            if (chosen && MagicKits.role(data) == com.arcaneguilds.magic.kit.MagicRole.SPEED)
                speedBonus += com.arcaneguilds.magic.kit.MagicRole.SPEED_BONUS;
            AttributeModifier existingSpeed = speedAttr.getModifier(MAGE_SPEED_ID);
            if (chosen && speedBonus > 1e-6) {
                if (existingSpeed == null || Math.abs(existingSpeed.amount() - speedBonus) > 1e-6) {
                    if (existingSpeed != null) speedAttr.removeModifier(MAGE_SPEED_ID);
                    speedAttr.addPermanentModifier(new AttributeModifier(
                            MAGE_SPEED_ID, speedBonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
                }
            } else if (existingSpeed != null) {
                speedAttr.removeModifier(MAGE_SPEED_ID);
            }
        }
        // Evan (Dec 11): tanks need strong defense, so they also shrug off part of every knockback.
        AttributeInstance steadyAttr = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (steadyAttr != null) {
            boolean tank = chosen && MagicKits.role(data) == com.arcaneguilds.magic.kit.MagicRole.TANK;
            boolean has = steadyAttr.getModifier(MAGE_STEADY_ID) != null;
            if (tank && !has)
                steadyAttr.addPermanentModifier(new AttributeModifier(MAGE_STEADY_ID,
                        com.arcaneguilds.magic.kit.MagicRole.TANK_STEADY, AttributeModifier.Operation.ADD_VALUE));
            else if (!tank && has) steadyAttr.removeModifier(MAGE_STEADY_ID);
        }
        Armour.syncAttributes(player);
        Casting.syncScale(player);
        Nature.syncAttributes(player, chosen);
        TakeOver.syncAttributes(player, chosen ? Casting.anyForm(player) : null);
    }

    public static void syncAll(MinecraftServer server) {
        if (server == null) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) syncAttributes(p);
    }

    /** Result of scaling incoming attack/mob damage at the start of {@code LivingEntity.hurt}. */
    public record IncomingResult(float amount, boolean mageFistHit, boolean fistMonsterBonus) {}

    /**
     * Applies mage empty-hand fist + Strength bonuses (leaving weapons untouched), halves incoming
     * damage from {@link Mob} attackers onto chosen mages, and applies Defense reduction after
     * mob halving on combat/magic damage.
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
            amount = scaleFistAmount(amount, cfg, isNonBossMonster(victim)) * Stats.strengthMultiplier(attacker)
                    * TravelModes.giantPower(attacker);
            fistHit = amount > 0f;
            fistMonster = isNonBossMonster(victim) && cfg.fistMonsterBonus() > 1.0;
        }
        if (victim instanceof ServerPlayer mage) {
            var data = PlayerStore.INSTANCE.magic(mage);
            boolean chosen = data.hasChosen();
            boolean cursed = source.is(com.arcaneguilds.world.tartaros.GateBosses.CURSE);
            float raw = amount;
            if (chosen && !cursed && source.getEntity() instanceof Mob) amount *= (float) cfg.mobDamageTaken();
            if (amount > 0f && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                var armour = Armour.totals(mage);
                amount = Armour.environmentalDamage(armour.bonus(), source, amount);
                if (source.getEntity() != null || source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC)) {
                    int own = chosen ? data.stat(Stat.DEFENSE) : 0;
                    int defense = Stats.pointsWithGear(own, armour.defense());
                    double reduction = PowerUps.defense(source, Stats.defenseReduction(defense, Stats.config()));
                    float before = amount;
                    amount *= (float) Math.max(0.0, 1.0 - reduction);
                    boolean contact = !source.is(DamageTypeTags.BYPASSES_ARMOR);
                    amount = Armour.combatDamage(armour, contact, amount);
                    if (cursed) {
                        // Curses are not magic: hidden armour softens them by at most CURSE_GEAR_SHARE (step 4.7),
                        // so boss gear never turns Memento Mori into a light hit (it needs a party of 4).
                        double bare = PowerUps.defense(source, Stats.defenseReduction(own, Stats.config()));
                        float ungeared = before * (float) Math.max(0.0, 1.0 - bare);
                        amount = Math.max(amount, ungeared * (1f - Armour.CURSE_GEAR_SHARE));
                    }
                    if (chosen && MagicKits.role(data) == com.arcaneguilds.magic.kit.MagicRole.TANK)
                        amount *= com.arcaneguilds.magic.kit.MagicRole.TANK_TAKEN;
                }
                // a Curse is a share of the mage's whole life, so it is neither halved nor thinned out by great health
                if (cursed) amount = com.arcaneguilds.world.tartaros.GateBossRules.curseLands(raw, amount, mage.getMaxHealth());
                else amount /= (float) Stats.healthScale(data);
            }
        }
        if (victim instanceof ServerPlayer hurt && source.getEntity() instanceof ServerPlayer attacker && hurt != attacker) {
            amount *= pvpDial(attacker, hurt);
            var fair = com.arcaneguilds.land.Duels.fairTerms(attacker, hurt);
            var from = PlayerStore.INSTANCE.magic(attacker);
            var school = MagicKits.active().schools().get(from.schoolId());
            if (school != null && !source.is(DamageTypes.PLAYER_ATTACK))
                amount *= (float) com.arcaneguilds.magic.progress.StatPower.even(school.id(), school.statWeights(),
                        school.role(), fair != null ? fair.level() : from.level(),
                        fair != null ? fair.prestige() : from.prestige(), Stats.config());
            if (fair != null) amount *= (float) FairDuel.scale(attacker, hurt, fair, source.is(DamageTypes.PLAYER_ATTACK));
        }
        if (!(victim instanceof ServerPlayer) && source.getEntity() instanceof ServerPlayer mage && !source.is(DamageTypes.PLAYER_ATTACK)
                && PlayerStore.INSTANCE.magic(mage).hasChosen())
            amount *= (float) FairFights.monsterDealt(PlayerStore.INSTANCE.magic(mage).schoolId());
        amount = com.arcaneguilds.quest.StoryFights.taken(victim, source, amount);
        if (victim instanceof ServerPlayer hurt) com.arcaneguilds.quest.BossFights.struck(hurt, source, amount);
        return new IncomingResult(amount, fistHit, fistMonster);
    }

    /** Both schools' dials for one player hitting another (balance.json); players without a magic have none. */
    private static float pvpDial(ServerPlayer attacker, ServerPlayer victim) {
        var from = PlayerStore.INSTANCE.magic(attacker);
        var to = PlayerStore.INSTANCE.magic(victim);
        double dial = 1;
        if (from.hasChosen()) dial *= FairFights.pvpDealt(from.schoolId(),
                Stats.everyStatFights(from.prestige(), Stats.config()), from.level(), from.prestige());
        if (to.hasChosen()) dial *= FairFights.pvpTaken(to.schoolId(), MagicKits.role(to),
                Stats.everyStatFights(to.prestige(), Stats.config()), to.level(), to.prestige());
        var form = Casting.heldForm(attacker);
        if (form != null) dial *= FairFights.formDial(form.id(), from.level());
        form = Casting.heldForm(victim);
        if (form != null) dial /= FairFights.formDial(form.id(), to.level());
        if (from.hasChosen() && to.hasChosen())
            dial *= FairFights.slayerEdge(from.schoolId(), to.schoolId(),
                            Stats.everyStatFights(Math.min(from.prestige(), to.prestige()), Stats.config()),
                            Math.min(from.level(), to.level()),
                            Math.min(from.prestige(), to.prestige()))
                    * FairFights.showEdge(from.schoolId(), to.schoolId())
                    * FairFights.tankPierce(from.schoolId(), MagicKits.role(to));
        return (float) dial;
    }

    /** Pure math helper tested in {@code PowerTest}: scales an empty-hand mage punch. */
    public static float scaleFistAmount(float baseAmount, PowerConfig cfg, boolean nonBossMonster) {
        if (baseAmount <= 0f) return baseAmount;
        float withPlayers = baseAmount + (float) cfg.fistBonusVsPlayers();
        return nonBossMonster ? withPlayers * (float) cfg.fistMonsterBonus() : withPlayers;
    }
}
