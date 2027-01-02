package com.arcaneguilds.quest;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.land.Parties;
import com.arcaneguilds.magic.SpiritCompanion;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

/**
 * The foes a quest raises in the open world belong to the player on the quest (Evan, Dec 23 2026): only they and their
 * {@code /party} can hurt them, and those foes can't hurt anybody else. World events, the Faces and everything a quest
 * didn't raise stay open to all.
 */
public final class QuestFoes {
    private QuestFoes() {}

    static void init() {
        EntityEvent.LIVING_HURT.register((victim, source, amount) ->
                victim.level().isClientSide || allowed(victim, source) ? EventResult.pass() : EventResult.interruptFalse());
    }

    /** The player whose quest raised {@code e}, or null when anybody may fight it. */
    public static UUID owner(Entity e) {
        if (!(e instanceof Mob)) return null;
        var tag = PlayerStore.INSTANCE.extra(e);
        // Events and Faces use the same tags with a quest that isn't in the catalog.
        if (!tag.hasUUID(Quests.FOE_OWNER) || QuestCatalog.active().quest(tag.getString(Quests.FOE_QUEST)) == null) return null;
        return tag.getUUID(Quests.FOE_OWNER);
    }

    /** Whether {@code p} may fight {@code foe}: always, unless it is the foe of someone outside their party. */
    public static boolean mayFight(ServerPlayer p, Entity foe) {
        UUID owner = owner(foe);
        if (owner == null || owner.equals(p.getUUID())) return true;
        if (StoryBattles.contains(foe)) return true;           // whoever is inside a private copy was invited
        var party = Parties.of(owner);
        if (party == null || !party.members().contains(p.getUUID())) return false;
        var tag = PlayerStore.INSTANCE.extra(foe);
        if (!QuestFlow.STAGE_3.equals(tag.getString(Quests.FOE_QUEST))) return true;
        var leader = p.server.getPlayerList().getPlayer(owner);
        return leader != null && Quests.active(leader, QuestFlow.STAGE_3) && Quests.active(p, QuestFlow.STAGE_3)
                && Quests.route(leader, QuestFlow.STAGE_3).equals(Quests.route(p, QuestFlow.STAGE_3));
    }

    static boolean allowed(LivingEntity victim, DamageSource source) {
        if (source == null) return true;
        if (victim instanceof ServerPlayer p) return mayFight(p, source.getEntity());
        var attacker = player(source.getEntity());
        if (attacker == null || mayFight(attacker, victim)) return true;
        attacker.displayClientMessage(Component.literal("This foe belongs to someone else's quest.")
                .withStyle(ChatFormatting.GRAY), true);
        return false;
    }

    /** The player behind an attack: themselves, or the owner of the pet or spirit that made it. */
    public static ServerPlayer player(Entity attacker) {
        if (attacker instanceof ServerPlayer p) return p;
        if (attacker instanceof SpiritCompanion spirit && spirit.ownerId() != null
                && spirit.level().getPlayerByUUID(spirit.ownerId()) instanceof ServerPlayer p) return p;
        if (attacker instanceof OwnableEntity pet && pet.getOwner() instanceof ServerPlayer p) return p;
        return null;
    }

    /** Sends a foe that turned on a bystander back to its own quest. */
    static void keepToItsQuest(Mob foe) {
        if (!(foe.getTarget() instanceof ServerPlayer p) || mayFight(p, foe)) return;
        UUID owner = owner(foe);
        Player back = owner == null ? null : foe.level().getPlayerByUUID(owner);
        foe.setTarget(back != null && back.isAlive() && !back.isCreative() && !back.isSpectator() ? back : null);
    }
}
