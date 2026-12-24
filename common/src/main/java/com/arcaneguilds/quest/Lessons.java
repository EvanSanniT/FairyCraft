package com.arcaneguilds.quest;

import com.arcaneguilds.core.KeyText;
import com.arcaneguilds.core.launch.Welcome;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.progress.Mastery;
import com.arcaneguilds.quest.QuestCatalog.Kind;
import com.arcaneguilds.quest.QuestCatalog.Quest;
import com.arcaneguilds.quest.QuestCatalog.Task;
import com.arcaneguilds.quest.QuestCatalog.TaskType;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * What makes the tutorial hands-on: each step tells the player what to press (with their own keys), notices when they
 * do it, says so, and gives the next one. A {@code hit} step with a {@code target} raises a practice target that stands
 * still and is gone again when the step is done, the player leaves or the server restarts.
 */
public final class Lessons {
    private Lessons() {}

    /** Marks a practice target, so one saved in a chunk isn't loaded back. */
    static final String TARGET_TAG = "arcaneguilds.lesson_target";
    /** How far in front of the player it stands, and how far they may stray before it moves to them. */
    static final int TARGET_AHEAD = 5, TARGET_RANGE = 24;

    private record Target(Mob mob, String quest) {}

    private static final Map<UUID, Target> TARGETS = new HashMap<>();

    static void init() {
        EntityEvent.ADD.register((entity, level) -> !level.isClientSide && entity.getTags().contains(TARGET_TAG)
                && TARGETS.values().stream().noneMatch(t -> t.mob() == entity)
                ? EventResult.interruptFalse() : EventResult.pass());
    }

    static boolean is(Quest q) {
        var c = QuestCatalog.active().chapter(q.chapter());
        return c != null && c.kind() == Kind.TUTORIAL;
    }

    // ------------------------------------------------------------------ telling the player what to do

    /** Shows the live step: a chat line that stays, and the action bar. {@code done}: they just finished the one before. */
    static void prompt(ServerPlayer p, Quest q, boolean done) {
        int at = Quests.current(q, Quests.progress(p, q.id()));
        if (at < 0) return;
        String text = TrainingGrounds.away(p, q) ? TrainingGrounds.walk(q) + ". The arrow shows the way."
                : Quests.taskText(QuestCatalog.active(), q.tasks().get(at));
        var line = Component.literal("Step " + (at + 1) + " of " + q.tasks().size() + ": ").withStyle(ChatFormatting.AQUA)
                .append(KeyText.of(text).withStyle(ChatFormatting.WHITE));
        p.sendSystemMessage(line);
        p.displayClientMessage(line, true);
        if (done) {
            Mastery.banner(p, "✔ " + q.title() + " " + at + "/" + q.tasks().size());
            p.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, .8f, 1.3f);
        } else TrainingGrounds.offer(p);
    }

    /** Repeats the live tutorial step ({@code /guide tutorial}). False when the player isn't on one. */
    public static boolean remind(ServerPlayer p) {
        for (String id : Quests.log(p).getCompound("active").getAllKeys()) {
            var q = QuestCatalog.active().quest(id);
            if (q == null || !is(q)) continue;
            Quests.track(p, id);
            if (Quests.current(q, Quests.progress(p, id)) >= 0) prompt(p, q, false);
            else p.sendSystemMessage(Component.literal("Return to the "
                    + QuestCatalog.active().npcs().get(q.turnIn()).title() + "."));
            return true;
        }
        return false;
    }

    /** A tutorial quest was finished: on to the next lesson, or the send-off after the last. */
    static void finished(ServerPlayer p, Quest q, boolean first) {
        if (Quests.startLesson(p)) return;
        var next = Quests.nextLesson(p);
        if (next != null) {
            var giver = QuestCatalog.active().npcs().get(next.giver());
            if (giver != null) p.sendSystemMessage(Component.literal("Talk to the " + giver.title()
                    + " for your next lesson.").withStyle(ChatFormatting.AQUA));
        } else if (first && Quests.log(p).getCompound("active").getAllKeys().stream()
                .map(QuestCatalog.active()::quest).noneMatch(o -> o != null && is(o))) {
            Mastery.banner(p, "Tutorial complete! +" + Jewels.amount(q.reward().jewel()));
            p.sendSystemMessage(Component.literal("Tutorial complete! ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                    .append(Component.literal("Next: ").append(Welcome.next(p).line())
                            .withStyle(s -> s.withBold(false).withColor(ChatFormatting.WHITE))));
            // Where quests live in their village, the line above already leads there instead of back to the city.
            if (TrainingGrounds.on(p) && !QuestVillage.stands(p.server)) p.sendSystemMessage(Component.literal("You're ready. ").withStyle(ChatFormatting.AQUA)
                    .append(Welcome.button(Component.literal("Back to spawn"), "/spawn")));
        }
    }

    // ------------------------------------------------------------------ the practice target

    /** Keeps a practice target near a player on a {@code hit} step that asks for one. */
    static void target(ServerPlayer p, Quest q, Task t) {
        if (t.target().isBlank()) return;
        var old = TARGETS.get(p.getUUID());
        var range = TrainingGrounds.range(p, q);
        if (old != null && old.mob().isAlive() && old.quest().equals(q.id()) && old.mob().level() == p.level()
                && (range != null || old.mob().distanceToSqr(p) < TARGET_RANGE * TARGET_RANGE)) return;
        clear(p.getUUID());
        var level = p.serverLevel();
        if (!(EntityType.byString(t.target()).map(type -> type.create(level)).orElse(null) instanceof Mob mob)) return;
        float look = range != null ? range.yaw() : p.getYRot() + 180;
        double yaw = Math.toRadians(p.getYRot());
        BlockPos at = range != null ? lane(range) : BlockPos.containing(p.getX() - Math.sin(yaw) * TARGET_AHEAD, p.getY(), p.getZ() + Math.cos(yaw) * TARGET_AHEAD);
        BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);
        if (Math.abs(ground.getY() - at.getY()) > 6) ground = at;
        if (!level.getBlockState(ground).getCollisionShape(level, ground).isEmpty()) ground = p.blockPosition();
        mob.moveTo(ground.getX() + .5, ground.getY(), ground.getZ() + .5, look, 0);
        mob.setYHeadRot(look);
        mob.setYBodyRot(look);
        mob.setNoAi(true);
        mob.setSilent(true);
        mob.setGlowingTag(true);
        mob.setPersistenceRequired();
        if (!t.name().isBlank()) {
            mob.setCustomName(Component.literal(t.name()).withStyle(ChatFormatting.GOLD));
            mob.setCustomNameVisible(true);
        }
        var health = mob.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) health.setBaseValue(1000);
        mob.setHealth(mob.getMaxHealth());
        mob.addTag(TARGET_TAG);
        TARGETS.put(p.getUUID(), new Target(mob, q.id()));
        level.addFreshEntity(mob);
    }

    /** The first free lane of the range, so mages who practise together each have their own target. */
    private static BlockPos lane(TrainingGrounds.Range range) {
        for (var at : range.lanes())
            if (TARGETS.values().stream().noneMatch(t -> t.mob().isAlive() && t.mob().blockPosition().closerThan(at, 2))) return at;
        return range.lanes().getFirst();
    }

    /** The practice target raised for this player, or null. */
    public static LivingEntity targetOf(ServerPlayer p) {
        var t = TARGETS.get(p.getUUID());
        return t == null || !t.mob().isAlive() ? null : t.mob();
    }

    private static void clear(UUID owner) {
        var t = TARGETS.remove(owner);
        if (t != null) t.mob().discard();
    }

    /** Takes away targets nobody needs any more. */
    static void tick(MinecraftServer server) {
        TrainingGrounds.tick(server);
        for (UUID id : java.util.List.copyOf(TARGETS.keySet())) {
            var p = server.getPlayerList().getPlayer(id);
            if (p == null || !needed(p, TARGETS.get(id).quest())) clear(id);
        }
    }

    /** Called when a step moves on, so the target goes at once. */
    static void moved(ServerPlayer p) {
        var t = TARGETS.get(p.getUUID());
        if (t != null && !needed(p, t.quest())) clear(p.getUUID());
    }

    private static boolean needed(ServerPlayer p, String quest) {
        var q = QuestCatalog.active().quest(quest);
        if (q == null || !Quests.active(p, quest)) return false;
        int at = Quests.current(q, Quests.progress(p, quest));
        return at >= 0 && q.tasks().get(at).type() == TaskType.HIT;
    }

    /** An action the world can already show as done: armour that is on, or a magic with no second move to pick. */
    static boolean alreadyDone(ServerPlayer p, Task t) {
        return "wear_armour".equals(t.target()) ? com.arcaneguilds.core.guide.Goals.wearsArmour(p) : nothingToPick(p, t);
    }

    /** A magic that carries a single move has nothing to pick: that step does itself. */
    private static boolean nothingToPick(ServerPlayer p, Task t) {
        var d = PlayerStore.INSTANCE.magic(p);
        return "pick_spell".equals(t.target()) && d.hasChosen() && Casting.slotDef(p, d, 2) == null;
    }
}
