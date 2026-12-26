package com.arcaneguilds.world.tartaros;

import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.QuestFoeAi;
import com.arcaneguilds.quest.StoryFights;
import com.arcaneguilds.quest.StoryMage;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * A soldier (or Captain) a gate demon calls to its fight ({@link GuardRules}). It is part of that fight: it crumbles
 * when its demon is gone, is never saved, and leaves nothing behind.
 */
public class CubeGuard extends StoryMage {
    private static final double SHOWN_HEALTH = 200;

    private GateDemon demon;
    private boolean captain;
    private double toughness = 1;
    private final RaidBlows blows = new RaidBlows();

    public CubeGuard(EntityType<? extends CubeGuard> type, Level level) {
        super(type, level);
        xpReward = 0;
    }

    /** {@code life} is the average full life of the players it comes for; its blows are a share of it. */
    void muster(GateDemon demon, boolean captain, int players, double life) {
        this.demon = demon;
        this.captain = captain;
        int kind = demon.kind();
        var troop = GuardRules.troop(kind);
        toughness = GuardRules.health(kind, captain, players) * demon.dial() / SHOWN_HEALTH;
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(SHOWN_HEALTH);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(life * (captain ? GuardRules.CAPTAIN_BLOW : GuardRules.BLOW));
        if (captain) {
            getAttribute(Attributes.SCALE).setBaseValue(1.3);
            getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(.8);
        }
        setHealth(getMaxHealth());
        setLook(captain ? troop.captainLook() : troop.look(), captain ? troop.captainExtra() : troop.extra());
        int colour = GateBossRules.COLOURS[kind];
        setCustomName(Component.literal(captain ? troop.captain() : troop.soldier()).withStyle(s -> s.withColor(colour)));
        setCustomNameVisible(captain);
        setGlowingTag(captain);
        StoryFights.showTough(this, toughness);
        QuestFoeAi.track(this, captain ? QuestCatalog.Role.MINIBOSS : QuestCatalog.Role.MINION);
    }

    public boolean captain() {
        return captain;
    }

    public double fullHealth() {
        return getMaxHealth() * toughness;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || demon == null || isRemoved()) return;
        if (demon.isRemoved() || !demon.isAlive()) crumble();
        else if (getY() < demon.home().getY() - 6) {                    // it fell off its floor
            if (captain) teleportTo(demon.getX(), demon.getY(), demon.getZ());
            else discard();
        }
    }

    void crumble() {
        if (level() instanceof ServerLevel level)
            level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 12, .3, .6, .3, .02);
        discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_FALL)) return false;
        blows.open(this, source);
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) amount /= (float) toughness;
        return super.hurt(source, amount);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {}

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }
}
