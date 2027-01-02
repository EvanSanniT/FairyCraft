package com.arcaneguilds.quest;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.progress.Stats;
import com.arcaneguilds.quest.QuestCatalog.Role;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * How tough the foes of quests are, in private story battles and out in the world, from {@code data/arcaneguilds/quest_fights.json}. The bot run
 * ({@code StoryFightPlaytest}) found that bosses fell in one to three seconds, because spells hit monsters ten times as
 * hard and Minecraft stops health at {@value Stats#GAME_HEALTH_CAP}. Here a foe gets the health its fight should last
 * for. What doesn't fit in the health bar becomes toughness: every hit counts for that much less. A foe also braces
 * itself against damage that comes too fast, so a strong magic wins sooner but never at once.
 *
 * @param easierUntil from this rating on a fight is at its full strength; the first chapters are softer
 * @param easier      how strong a fight at rating 1 is, compared with that
 * @param worldDamage how hard lords of the wild and the captains of town attacks hit, compared with a quest's boss: nobody
 *                    chose those fights, or came prepared
 * @param angryBelow  the share of its health at which a boss gets angry, and its big attacks come faster
 */
public record StoryFights(Map<Role, Dial> dials, int easierUntil, double easier, double angryBelow, double angrySpecial, double worldDamage) {
    /** What a role's usual health and damage are multiplied with, the ticks between its big attacks, how many
     * seconds of steady damage it should stand before it braces, the least speed it runs at, and the share of its health
     * it has at rating 1. */
    public record Dial(double health, double damage, int specialEvery, double lasts, double speed, double easierHealth) {}

    static final String TOUGH = "arcaneguilds.story_tough", ROLE_RATING = "arcaneguilds.story_rating";
    /** Damage counts as recent for about this long. */
    private static final double RECENT_TICKS = 80;

    /** The share of its health a foe lost lately. */
    private static final class Pace {
        double recent, health = -1;
        long at;
    }

    private static final Map<LivingEntity, Pace> PACES = new WeakHashMap<>();

    private static volatile StoryFights active;

    public static StoryFights active() {
        var a = active;
        return a != null ? a : (active = bundled());
    }

    static StoryFights bundled() {
        try (InputStream in = StoryFights.class.getClassLoader().getResourceAsStream("data/arcaneguilds/quest_fights.json")) {
            return parse(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static void reload(ResourceManager manager) {
        try (InputStream in = manager.open(ResourceLocation.fromNamespaceAndPath("arcaneguilds", "quest_fights.json"))) {
            active = parse(in);
        } catch (IOException | RuntimeException e) {
            com.mojang.logging.LogUtils.getLogger().error("quest_fights.json could not be read; story fights keep their bundled numbers", e);
            active = bundled();
        }
    }

    static StoryFights parse(InputStream in) {
        JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        var dials = new EnumMap<Role, Dial>(Role.class);
        for (Role r : Role.values()) {
            String key = r.name().toLowerCase(Locale.ROOT);
            var d = o.getAsJsonObject("roles").getAsJsonObject(key);
            double soft = d.has("easier_health") ? d.get("easier_health").getAsDouble() : o.get("easier").getAsDouble();
            dials.put(r, new Dial(d.get("health").getAsDouble(), d.get("damage").getAsDouble(),
                    d.get("special_every").getAsInt(), d.get("lasts").getAsDouble(), d.get("speed").getAsDouble(), soft));
        }
        return new StoryFights(Map.copyOf(dials), o.get("easier_until").getAsInt(), o.get("easier").getAsDouble(),
                o.get("angry_below").getAsDouble(), o.get("angry_special").getAsDouble(), o.get("world_boss_damage").getAsDouble());
    }

    /** How much of its full strength a fight at {@code rating} has. */
    public double ease(int rating) {
        return ease(rating, easier);
    }

    private double ease(int rating, double from) {
        double way = Math.clamp((rating - 1) / (double) Math.max(1, easierUntil - 1), 0, 1);
        return from + (1 - from) * way;
    }

    public double health(int rating, Role role) {
        var d = dials.get(role);
        return d.health * ease(rating, d.easierHealth);
    }

    public double damage(int rating, Role role) {
        return dials.get(role).damage * ease(rating);
    }

    /** Ticks between the big attacks of a foe with this share of its health left. */
    public int specialEvery(Role role, double left) {
        double every = dials.get(role).specialEvery;
        return (int) Math.round(role == Role.BOSS && left < angryBelow ? every * angrySpecial : every);
    }

    // ------------------------------------------------------------------ on a foe

    /** Makes a fresh story foe as tough as its fight should be. {@code base} is its body's own health. */
    static void arm(Mob foe, double base, int rating, Role role, int party) {
        var f = active();
        double players = role == Role.MINION ? 1 : com.arcaneguilds.magic.balance.FairFights.partyHealthMult(party);
        setHealth(foe, Math.max(role.leastHealth, base) * QuestRating.health(rating, role) * players * f.health(rating, role));
        foe.setHealth(foe.getMaxHealth());
        var hit = foe.getAttribute(Attributes.ATTACK_DAMAGE);
        if (hit != null) hit.setBaseValue(hit.getBaseValue() * f.damage(rating, role));
        var speed = foe.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.setBaseValue(Math.max(speed.getBaseValue(), f.dials.get(role).speed));
        PlayerStore.INSTANCE.extra(foe).putInt(ROLE_RATING, rating);
    }

    /** The same for a boss that came by itself: a lord of the wild or the captain of a town attack. */
    static void armWorldBoss(Mob foe, double base, int rating, int party) {
        arm(foe, base, rating, Role.BOSS, party);
        var hit = foe.getAttribute(Attributes.ATTACK_DAMAGE);
        if (hit != null) hit.setBaseValue(hit.getBaseValue() * active().worldDamage);
    }

    private static final String QUEST = "arcaneguilds.quest_fight";

    /** Makes a foe of a quest out in the world as tough as those of the story battles. */
    static void armQuest(Mob foe, int rating, Role role, int party) {
        var body = (net.minecraft.world.entity.EntityType<? extends LivingEntity>) foe.getType();
        arm(foe, net.minecraft.world.entity.ai.attributes.DefaultAttributes.getSupplier(body).getBaseValue(Attributes.MAX_HEALTH), rating, role, party);
        PlayerStore.INSTANCE.extra(foe).putBoolean(QUEST, true);
    }

    /** Whether a fallen foe was a real test for {@code p}: a boss or its right hand, of a quest or out in the wild, about as strong as they are. */
    public static boolean worthy(net.minecraft.server.level.ServerPlayer p, LivingEntity dead) {
        if (!(dead instanceof Mob foe)) return false;
        var extra = PlayerStore.INSTANCE.extra(foe);
        return QuestFoeAi.big(foe) && extra.getInt(ROLE_RATING) >= Quests.rating(p) * .9;
    }

    /** Whether a foe fights by the numbers of quest_fights.json: in a story battle, or for a quest out in the world. */
    static boolean tuned(LivingEntity foe) {
        return StoryBattles.contains(foe) || foe instanceof Mob m && PlayerStore.INSTANCE.extra(m).getBoolean(QUEST);
    }

    /** Multiplies the health a foe has in all, without healing it. */
    static void moreHealth(Mob foe, double times) {
        double left = foe.getHealth() * tough(foe);
        setHealth(foe, foe.getAttributeBaseValue(Attributes.MAX_HEALTH) * tough(foe) * times);
        foe.setHealth((float) (left / tough(foe)));
    }

    private static void setHealth(Mob foe, double all) {
        double shown = Math.min(Stats.GAME_HEALTH_CAP, all);
        foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(shown);
        PlayerStore.INSTANCE.extra(foe).putDouble(TOUGH, all / shown);
    }

    /** Marks a foe (a Tartaros demon or guard) that divides each blow by {@code tough} itself, so damage numbers show the whole blow. */
    public static void showTough(Mob foe, double tough) {
        PlayerStore.INSTANCE.extra(foe).putDouble(TOUGH, tough);
    }

    static double tough(LivingEntity foe) {
        double t = foe instanceof Mob ? PlayerStore.INSTANCE.extra(foe).getDouble(TOUGH) : 0;
        return t > 0 ? t : 1;
    }

    /** What a hit of {@code amount} counts for on {@code victim}. */
    public static float taken(LivingEntity victim, DamageSource source, float amount) {
        if (JupiterCannon.core(victim)) return amount <= 0 ? amount : 1;
        if (!(victim instanceof Mob foe) || amount <= 0 || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || !PlayerStore.INSTANCE.extra(foe).contains(ROLE_RATING) || !tuned(foe) && !PlayerStore.INSTANCE.extra(foe).contains(WildLords.TAG)) return amount;
        double max = foe.getMaxHealth(), now = foe.getHealth() / max;
        long time = foe.level().getGameTime();
        var pace = PACES.computeIfAbsent(foe, k -> new Pace());
        pace.recent *= Math.exp((pace.at - time) / RECENT_TICKS);
        if (pace.health >= 0) pace.recent += Math.max(0, pace.health - now);
        pace.health = now;
        pace.at = time;
        var extra = PlayerStore.INSTANCE.extra(foe);
        double lasts = active().dials.get(Role.valueOf(extra.getString(QuestFoeAi.FOE_ROLE))).lasts
                * active().ease(extra.getInt(ROLE_RATING));
        return BossFights.hit(foe, source, (float) (max * braced(amount / tough(foe) / max, pace.recent, RECENT_TICKS / 20 / lasts)));
    }

    /**
     * The share of its health a foe loses to a hit worth {@code hit}, after it lost {@code recent} lately. Damage at the
     * {@code steady} pace counts half; the faster it comes, the less each bit counts, but a bigger hit always does more.
     */
    public static double braced(double hit, double recent, double steady) {
        double low = 0, high = hit;
        for (int i = 0; i < 24; i++) {
            double c = (low + high) / 2, fast = (recent + c / 2) / steady;
            if (c * (1 + fast * fast) < hit) low = c;
            else high = c;
        }
        return (low + high) / 2;
    }

    /** The damage number to show for health a foe really lost: its toughness is part of its health, so it counts. */
    public static float shown(LivingEntity victim, float lost) {
        return (float) (lost * tough(victim));
    }
}
