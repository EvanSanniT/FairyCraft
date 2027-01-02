package com.arcaneguilds.magic;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.land.Parties;
import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.KnownBehaviors;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.progress.Progression;
import com.arcaneguilds.quest.Party;
import com.arcaneguilds.quest.Quests;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Step 4.8b & Phase 4 Part 2: Celestial Spirit companions summoned by drawing a key with X.
 *
 * <p>Each Zodiac and named Silver spirit has its own canon fighting AI, arrival/departure lines,
 * and special rules (Horologium shelter + chat relay + non-chainable cooldown, Aquarius water gate
 * + wide ally-sweeping wave, Cancer fast multi-hit scissor flurries, Virgo burrow launch, Gemini
 * 70% last-spell mimicry, Crux 3 s doze + 10 s reveal, Pyxis compass, Caelum summoner-aimed beam,
 * Plue non-combat helper).
 */
public final class SpiritCompanions {
    private SpiritCompanions() {}

    public static final String SAVE_KEY = "arcaneguilds.spirit_companions";
    public static final float BASE_HEALTH = 30;
    public static final float HEALTH_PER_PRESTIGE = 8;
    public static final double HEALTH_SHARE = 0.15;
    public static final float DAMAGE_SHARE = 0.5f;
    public static final float GEMINI_COPY_POWER = 0.70f;
    public static final float AQUARIUS_ALLY_SHARE = 0.35f;
    public static final int REST_TICKS = 60 * 20;
    public static final float DRAIN_ZODIAC = 1.5f, DRAIN_SILVER = 0.8f, DRAIN_SMALL = 0.4f;
    public static final double FOLLOW = 3.5, TELEPORT = 20, SIGHT = 10;
    public static final int MIN_GAP = 40;

    // Canon durations & cooldowns (Part 4 rule F3: Horologium shelter max 6 s, cooldown >= 12 s)
    public static final int SHELTER_TICKS = 6 * 20;
    public static final int SHELTER_MAX_HITS = 3;
    public static final int SHELTER_COOLDOWN_TICKS = 12 * 20;
    public static final int DOZE_TICKS = 3 * 20;
    public static final int REVEAL_TICKS = 10 * 20;
    public static final int VIRGO_BURROW_TICKS = 8;

    private record Profile(Role role, double chaseSpeed, int gapTicks, float dmgMult,
                           String arriveLine, String leaveLine) {
        Profile(Role role, String arriveLine, String leaveLine) {
            this(role, 1.25, MIN_GAP, 1.0f, arriveLine, leaveLine);
        }
    }

    private static final Map<String, Profile> PROFILES = Map.ofEntries(
            Map.entry("leo", new Profile(Role.MELEE, 1.45, 28, 1.25f,
                    "Leo steps through the starlight.", "Leo tips his brim and fades.")),
            Map.entry("aquarius", new Profile(Role.AREA, 1.25, 38, 1.05f,
                    "Aquarius rises from the water.", "Aquarius washes back to her gate.")),
            Map.entry("aries", new Profile(Role.GUARD, 1.2, 42, 0f,
                    "Aries gathers soft wool beside you.", "Aries bows and drifts away.")),
            Map.entry("taurus", new Profile(Role.MELEE, 1.35, 42, 1.15f,
                    "Taurus hefts his axe to guard the line.", "Taurus shoulders his axe and leaves.")),
            Map.entry("cancer", new Profile(Role.MELEE, 1.55, 18, 1.0f,
                    "Cancer clicks his twin shears ready.", "Cancer snaps his blades shut and departs.")),
            Map.entry("virgo", new Profile(Role.AMBUSH, 1.35, 34, 1.0f,
                    "Virgo kneels ready beneath the soil.", "Virgo slips quietly back below.")),
            Map.entry("gemini", new Profile(Role.GUARD, 1.35, 32, 1.0f,
                    "Gemini shimmer at your side.", "Gemini vanish in twin sparks.")),
            Map.entry("capricorn", new Profile(Role.MELEE, 1.40, 30, 1.10f,
                    "Capricorn takes a steady stance.", "Capricorn salutes and withdraws.")),
            Map.entry("scorpio", new Profile(Role.AREA, 1.25, 36, 1.0f,
                    "Scorpio aims his tail cannon.", "Scorpio fades into settling sand.")),
            Map.entry("sagittarius", new Profile(Role.RANGED, 1.30, 32, 1.0f,
                    "Sagittarius draws an arrow to the cheek.", "Sagittarius lowers his bow and returns.")),
            Map.entry("libra", new Profile(Role.AREA, 1.25, 40, 1.0f,
                    "Libra balances the twin pans.", "Libra lets the weights settle.")),
            Map.entry("pisces", new Profile(Role.AREA, 1.35, 30, 1.0f,
                    "Twin fish circle through the air.", "The twin fish dive back through the gate.")),
            Map.entry("horologium", new Profile(Role.GUARD, 1.15, 45, 0.7f,
                    "Horologium swings his chime ready.", "Horologium closes his brass door.")),
            Map.entry("lyra", new Profile(Role.GUARD, 1.20, 45, 0f,
                    "Lyra plucks a gentle chord.", "Lyra lets the melody fade.")),
            Map.entry("crux", new Profile(Role.GUARD, 1.10, 50, 0.8f,
                    "Crux hums softly, recalling old charts.", "Crux closes his ledger of stars.")),
            Map.entry("pyxis", new Profile(Role.GUARD, 1.30, 40, 0.8f,
                    "Pyxis spins its brass needle.", "Pyxis tucks its compass away.")),
            Map.entry("plue", new Profile(Role.GUARD, 1.25, 40, 0f,
                    "The little dog bounces beside your heels.", "The little dog waves a tiny paw and vanishes.")),
            Map.entry("ophiuchus", new Profile(Role.AMBUSH, 1.35, 36, 1.05f,
                    "Ophiuchus coils out of the dark.", "Ophiuchus slides back through the black gate.")),
            Map.entry("caelum", new Profile(Role.RANGED, 1.30, 32, 1.0f,
                    "Caelum locks into firing trim.", "Caelum folds its wings and returns."))
    );

    /** The spirits each mage has out right now (server side). */
    private static final Map<UUID, List<SpiritCompanion>> OUT = new HashMap<>();
    /** Last qualifying spell cast by each mage (used by Gemini Copy). */
    private static final Map<UUID, String> LAST_SPELL = new HashMap<>();

    // ---------------------------------------------------------------- rules

    public static boolean open(MagicData d) {
        return d != null && d.hasChosen() && d.school == School.CELESTIAL_SPIRIT && d.prestige() >= 1;
    }

    /** How many spirits may be out at once: one from Prestige I, two from Prestige III. */
    public static int slots(MagicData d) {
        return !open(d) ? 0 : d.prestige() >= 3 ? 2 : 1;
    }

    public static boolean isLeo(String key) {
        return key != null && key.endsWith(":key_leo");
    }

    public static boolean isAquarius(String key) {
        return key != null && key.endsWith(":key_aquarius");
    }

    public static boolean isHorologium(String key) {
        return key != null && key.endsWith(":key_horologium");
    }

    public static boolean isCrux(String key) {
        return key != null && key.endsWith(":key_crux");
    }

    /** Mana per second to hold this key's gate open. */
    public static float drain(ArsenalEntry.Rarity rarity, String key) {
        if (isLeo(key)) return 0;
        return switch (rarity) {
            case EPIC, LEGENDARY -> DRAIN_ZODIAC;
            case RARE -> DRAIN_SILVER;
            default -> DRAIN_SMALL;
        };
    }

    public static float maxHealth(MagicData d) {
        return maxHealth(d.prestige(), com.arcaneguilds.magic.progress.Stats.maxHealth(d, Power.config(),
                com.arcaneguilds.magic.progress.Stats.config()));
    }

    /** A spirit grows with its mage: at least {@link #HEALTH_SHARE} of the mage's own health, up to Minecraft's cap. */
    public static float maxHealth(int prestige, double mageHealth) {
        return (float) Math.min(com.arcaneguilds.magic.progress.Stats.GAME_HEALTH_CAP,
                Math.max(BASE_HEALTH + HEALTH_PER_PRESTIGE * Math.max(0, prestige), mageHealth * HEALTH_SHARE));
    }

    /** True if the mage is standing near water or carries a water bottle / bucket for Aquarius. */
    public static boolean hasWater(ServerPlayer p) {
        if (p == null) return false;
        if (p.isInWaterOrBubble()) return true;
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.is(Items.WATER_BUCKET) || stack.is(Items.COD_BUCKET) || stack.is(Items.SALMON_BUCKET)
                    || stack.is(Items.TROPICAL_FISH_BUCKET) || stack.is(Items.PUFFERFISH_BUCKET)
                    || stack.is(Items.AXOLOTL_BUCKET) || stack.is(Items.TADPOLE_BUCKET)) {
                return true;
            }
            if (stack.is(Items.POTION) || stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION)) {
                var contents = stack.get(DataComponents.POTION_CONTENTS);
                if (contents != null && contents.is(Potions.WATER)) return true;
            }
        }
        BlockPos origin = p.blockPosition();
        ServerLevel level = p.serverLevel();
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-6, -3, -6), origin.offset(6, 3, 6))) {
            if (level.getFluidState(pos).is(FluidTags.WATER)) return true;
        }
        return false;
    }

    /** What the spirit itself does: its key's moves, without the ones only the mage casts ({@code mages_own}), in id order. */
    public static List<MoveDef> moves(String key) {
        var out = new ArrayList<MoveDef>();
        for (var m : MagicKits.active().movesOfForm(key))
            if (!m.behavior().flag("mages_own", false)) out.add(m);
        out.sort(java.util.Comparator.comparing(MoveDef::id));
        return out;
    }

    /** The mage's keys, in the order collected (only keys with moves of their own). */
    public static List<ArsenalEntry> keys(MagicData d) {
        var out = new ArrayList<ArsenalEntry>();
        for (var e : ArsenalRules.shelf(MagicKits.active(), d))
            if (e.id().contains(":key_") && !moves(e.id()).isEmpty()) out.add(e);
        return out;
    }

    private static ArsenalEntry entry(MagicData d, String key) {
        for (var e : ArsenalRules.shelf(MagicKits.active(), d))   // one key's moves, not every key's: this runs often
            if (e.id().equals(key)) return key.contains(":key_") && !moves(key).isEmpty() ? e : null;
        return null;
    }

    // ---------------------------------------------------------------- numbers for the duel bots (balance.Allies)

    /** The spirit's name from its key; kept here so tests can read the numbers without a running game. */
    static String spirit(String key) {
        String slug = key.substring(key.indexOf(':') + 1);
        if (slug.startsWith("key_")) slug = slug.substring(4);
        return slug.equals("canis_minor") ? "plue" : slug;
    }

    /** Ticks this spirit waits after {@code m}, as in {@link #serverTick}. */
    public static int restAfter(String key, MoveDef m) {
        if ("arcaneguilds:horologium_shelter".equals(m.id())) return SHELTER_COOLDOWN_TICKS;
        Profile prof = PROFILES.get(spirit(key));
        return Math.max(prof == null ? MIN_GAP : prof.gapTicks(), m.cooldownTicks() * 2);
    }

    /** The share of {@code m}'s damage one use by this spirit deals to a single foe, every hit of a combo counted. */
    public static double strikeShare(String key, MoveDef m) {
        String spirit = spirit(key), move = m.id().substring(m.id().indexOf(':') + 1);
        Profile prof = PROFILES.get(spirit);
        return switch (move) {
            case "wool_bomb", "lyra_lullaby", "plue_shiver", "crux_search", "pyxis_compass" -> 0;
            case "horologium_chime" -> DAMAGE_SHARE * 0.6;
            case "cancer_scissor_cut" -> DAMAGE_SHARE * 5 * 0.28;
            case "capricorn_goat_kick" -> DAMAGE_SHARE * 3 * 0.45;
            case "pisces_twin_fish" -> DAMAGE_SHARE * 2 * 0.65;
            case "sagittarius_arrow_barrage" -> DAMAGE_SHARE * 1.2;
            case "ophiuchus_coil" -> DAMAGE_SHARE * (0.6 + 3 * 0.45);
            case "virgo_dig", "libra_gravity_change", "caelum_beam" -> DAMAGE_SHARE;
            default -> DAMAGE_SHARE * (prof == null ? 1 : prof.dmgMult());
        };
    }

    // ---------------------------------------------------------------- saved choice

    private static CompoundTag saved(ServerPlayer p) {
        return PlayerStore.INSTANCE.extra(p).getCompound(SAVE_KEY);
    }

    private static void store(ServerPlayer p, CompoundTag t) {
        PlayerStore.INSTANCE.extra(p).put(SAVE_KEY, t);
    }

    /** The picked keys, one per slot ("" = empty), at most {@link #slots}. */
    public static List<String> picked(ServerPlayer p) {
        var list = saved(p).getList("picked", Tag.TAG_STRING);
        var out = new ArrayList<String>();
        for (int i = 0; i < list.size(); i++) out.add(list.getString(i));
        return out;
    }

    private static void setPicked(ServerPlayer p, List<String> keys) {
        var t = saved(p);
        var list = new ListTag();
        for (String k : keys) list.add(StringTag.valueOf(k));
        t.put("picked", list);
        store(p, t);
    }

    public static boolean wantsOut(ServerPlayer p) {
        return saved(p).getBoolean("out");
    }

    private static void setOut(ServerPlayer p, boolean out) {
        var t = saved(p);
        t.putBoolean("out", out);
        store(p, t);
    }

    /** Game time until which this key's spirit rests after a knock-out (0 = ready). */
    public static long restingUntil(ServerPlayer p, String key) {
        return saved(p).getCompound("rest").getLong(key);
    }

    private static void rest(ServerPlayer p, String key, long until) {
        var t = saved(p);
        var r = t.getCompound("rest");
        r.putLong(key, until);
        t.put("rest", r);
        store(p, t);
    }

    // ---------------------------------------------------------------- Horologium / Gemini / Aries external hooks

    /** Records the summoner's last real cast spell so Gemini can copy it. */
    public static void noteLastSpell(ServerPlayer p, MoveDef m) {
        if (p == null || m == null) return;
        if (MovementSpells.isMovementSpell(m) || KnownBehaviors.FORM.equals(m.behavior().type())) return;
        if ("arcaneguilds:gemini_copy".equals(m.id())) return;
        LAST_SPELL.put(p.getUUID(), m.id());
    }

    public static MoveDef lastSpell(ServerPlayer p) {
        if (p == null) return null;
        String id = LAST_SPELL.get(p.getUUID());
        return id == null || id.isEmpty() ? null : MagicKits.def(id);
    }

    public static MoveDef copiedMove(SpiritCompanion s) {
        if (s == null || s.copiedMoveId == null || s.copiedMoveId.isEmpty()) return null;
        return MagicKits.def(s.copiedMoveId);
    }

    private static SpiritCompanion activeHorologiumShelter(ServerPlayer p) {
        if (p == null || !(p.level() instanceof ServerLevel level)) return null;
        long now = level.getGameTime();
        for (var s : out(p)) {
            if (isHorologium(s.key()) && s.shelterUntil > now && s.shelterHits > 0) return s;
        }
        return null;
    }

    /** True while the mage is inside Horologium's shelter. */
    public static boolean sheltered(ServerPlayer p) {
        return activeHorologiumShelter(p) != null;
    }

    /**
     * Called from {@link Casting#input}: while sheltered inside Horologium, X or any cast/action key
     * steps the mage out early without swapping their key away or firing the blocked cast.
     */
    public static boolean interceptInput(ServerPlayer p, String action) {
        SpiritCompanion clock = activeHorologiumShelter(p);
        if (clock == null) return false;
        boolean cancelable = "item".equals(action) || "item_back".equals(action) || action.startsWith("start") || "weapon_art".equals(action)
                || action.startsWith("dodge") || "travel".equals(action) || "transform_key".equals(action)
                || "exit".equals(action);
        if (!cancelable) return false;
        endShelter(p, clock, "You step out of Horologium's clock.");
        return true;
    }

    private static void endShelter(ServerPlayer owner, SpiritCompanion clock, String msg) {
        if (clock != null) {
            clock.shelterUntil = 0;
            clock.shelterHits = 0;
            clock.shelterAnchor = null;
            clock.setAiState(SpiritCompanion.STATE_NORMAL);
        }
        if (owner != null) {
            owner.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            if (msg != null && !msg.isEmpty()) say(owner, msg);
        }
    }

    public static String formatHorologiumRelay(String playerName, String text) {
        return "Horologium: \"" + text + ",\" says " + playerName;
    }

    /** Intercepts player chat while sheltered inside Horologium and broadcasts the clock's relay line. */
    public static boolean relayHorologiumChat(ServerPlayer player, Component message) {
        if (!sheltered(player) || message == null || player.server == null
                || com.arcaneguilds.moderation.Moderation.mute(player.server, player.getUUID()) != null) return false;
        Component relayed = Component.literal(formatHorologiumRelay(player.getName().getString(), message.getString()));
        player.server.getPlayerList().broadcastSystemMessage(relayed, false);
        return true;
    }

    /** Damage blocking hook for Horologium shelter (up to 3 hits / 6 s) and Aries wool fall cushion. */
    public static boolean blocksDamage(LivingEntity target, DamageSource source) {
        if (!(target instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel level)) return false;
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypes.FELL_OUT_OF_WORLD))
            return false;
        long now = level.getGameTime();
        SpiritCompanion clock = activeHorologiumShelter(p);
        if (clock != null) {
            boolean attackerHit = source.getEntity() instanceof LivingEntity
                    || source.getDirectEntity() instanceof LivingEntity
                    || (source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile proj
                    && proj.getOwner() instanceof LivingEntity);
            if (attackerHit) {
                clock.shelterHits--;
                var fxMove = MagicKits.def("arcaneguilds:horologium_shelter");
                if (fxMove != null) Casting.companionFx(p, fxMove, clock.position().add(0, 1, 0), p.getEyePosition(), 12, 1.8);
                if (clock.shelterHits <= 0) {
                    endShelter(p, clock, "Horologium's casing shatters after three hits!");
                }
            }
            return true;
        }
        if (source.is(DamageTypeTags.IS_FALL)) {
            for (var s : out(p)) {
                if ("aries".equals(SpiritCompanion.spirit(s.key())) && s.woolUntil > now) {
                    var woolMove = MagicKits.def("arcaneguilds:wool_wall");
                    if (woolMove != null) Casting.companionFx(p, woolMove, p.position(), p.position().add(0, .6, 0), 10, 1.6);
                    return true;
                }
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- player actions

    /**
     * Steps slot {@code slot} to the mage's next key (skipping the other slot's key). Changing a key while it is out
     * sends the old spirit home and calls the new one.
     */
    public static void cycle(ServerPlayer p, int slot) {
        var d = PlayerStore.INSTANCE.magic(p);
        int slots = slots(d);
        if (slot < 0 || slot >= slots) return;
        var keys = keys(d);
        if (keys.isEmpty()) {
            say(p, "You have no key with a spirit to call yet.");
            return;
        }
        var picked = new ArrayList<>(picked(p));
        while (picked.size() < slots) picked.add("");
        String now = picked.get(slot), other = slots > 1 ? picked.get(1 - slot) : "";
        var options = new ArrayList<String>();
        for (var k : keys) if (!k.id().equals(other)) options.add(k.id());
        if (slot == 1) options.add("");
        if (options.isEmpty()) return;
        String next = options.get((options.indexOf(now) + 1) % options.size());
        picked.set(slot, next);
        setPicked(p, picked);
        if (wantsOut(p) && slot == 0) Casting.setDrawnItem(p, next);
        if (wantsOut(p)) refresh(p);
    }

    /** Calls the picked spirits out (drawing the first key), or sends them home; for tests and staff. */
    public static void toggle(ServerPlayer p) {
        var d = PlayerStore.INSTANCE.magic(p);
        if (!open(d)) {
            say(p, "Celestial spirits walk with you from Prestige I.");
            return;
        }
        if (wantsOut(p)) {
            setOut(p, false);
            dismissAll(p);
            say(p, "Your spirits return to the Spirit World.");
            return;
        }
        if (picked(p).stream().allMatch(String::isEmpty)) cycle(p, 0);
        if (picked(p).stream().allMatch(String::isEmpty)) return;
        Casting.setDrawnItem(p, picked(p).get(0));
        setOut(p, true);
        refresh(p);
    }

    /**
     * Drawing a key with X opens its gate and calls its spirit out. Putting keys away dismisses them.
     */
    public static void drawn(ServerPlayer p, ArsenalEntry item) {
        var d = PlayerStore.INSTANCE.magic(p);
        boolean key = item != null && item.id().contains(":key_") && !moves(item.id()).isEmpty();
        if (!key) {
            if (wantsOut(p) || !out(p).isEmpty()) {
                setOut(p, false);
                dismissAll(p);
                say(p, "Your spirits return to the Spirit World.");
            }
            return;
        }
        if (!open(d)) return;
        var picked = new ArrayList<String>();
        picked.add(item.id());
        var before = picked(p);
        String last = before.isEmpty() ? "" : before.get(0);
        if (slots(d) > 1 && !last.isEmpty() && !last.equals(item.id()) && wantsOut(p)) picked.add(last);
        setPicked(p, picked);
        if (isAquarius(item.id()) && !hasWater(p)) {
            refresh(p);
            say(p, "Aquarius needs water nearby or a water bottle in your pack to answer her gate.");
            return;
        }
        setOut(p, true);
        refresh(p);
        long rest = restingUntil(p, item.id()) - p.serverLevel().getGameTime();
        String name = item.title().replace("'s Key", "");
        if (rest > 0) {
            say(p, name + " is resting in the Spirit World for " + (rest + 19) / 20 + " s.");
        } else {
            Profile prof = PROFILES.get(SpiritCompanion.spirit(item.id()));
            say(p, prof != null ? prof.arriveLine() : "Open, gate of " + name + "!");
        }
    }

    // ---------------------------------------------------------------- server tick

    /** Every server tick from {@link Casting#tick}: maintains active shelter/timers and refreshes gates. */
    public static void tick(ServerPlayer p) {
        SpiritCompanion clock = activeHorologiumShelter(p);
        if (clock != null) {
            if (!p.isAlive() || p.isSpectator()) {
                endShelter(p, clock, null);
            } else {
                p.setDeltaMovement(Vec3.ZERO);
                if (clock.shelterAnchor != null && p.position().distanceToSqr(clock.shelterAnchor) > 0.04) {
                    p.teleportTo(clock.shelterAnchor.x, clock.shelterAnchor.y, clock.shelterAnchor.z);
                }
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 10, false, false, false));
                if (clock.shelterAnchor != null) {
                    clock.moveTo(clock.shelterAnchor.x, clock.shelterAnchor.y, clock.shelterAnchor.z, p.getYRot(), 0);
                    clock.setYHeadRot(p.getYRot());
                    clock.yBodyRot = clock.yBodyRotO = p.getYRot();
                }
            }
        } else {
            for (var s : out(p)) {
                if (isHorologium(s.key()) && s.aiState() == SpiritCompanion.STATE_SHELTER) {
                    endShelter(p, s, "Horologium's shelter chimes shut.");
                }
            }
        }

        if (p.tickCount % 10 != 0) return;
        rescue(p);
        var d = PlayerStore.INSTANCE.magic(p);
        if (guest(p)) return;
        if (wantsOut(p) && !picked(p).contains(Casting.drawnItem(p))) {
            setOut(p, false);
        }
        if (!open(d) || !wantsOut(p) || !p.isAlive() || p.isSpectator()) {
            if (OUT.containsKey(p.getUUID())) dismissAll(p);
            return;
        }
        refresh(p);
        if (p.tickCount % 20 == 0) charge(p);
    }

    // ---------------------------------------------------------------- Evan (Dec 24): how they work in the show

    /** Horologium opens his own gate when his mage is about to fall to a monster, at most this often. */
    public static final int RESCUE_REST = 5 * 60 * 20;
    public static final float RESCUE_HEALTH = .3f;
    private static final Map<UUID, Long> RESCUE = new HashMap<>();
    private static final String CLOCK = "arcaneguilds:key_horologium";

    /** True while the clock is here on his own; his gate closes behind him afterwards. */
    private static boolean guest(ServerPlayer p) {
        long until = RESCUE.getOrDefault(p.getUUID(), 0L);
        if (until <= 0) return false;
        for (var s : out(p)) if (isHorologium(s.key()) && s.shelterUntil > 0 && p.isAlive()) return true;
        RESCUE.put(p.getUUID(), -Math.abs(until));
        if (!wantsOut(p)) dismissAll(p);
        return false;
    }

    /** Checked while a mage is hurt: the clock swallows them for a few seconds when a monster has them on the ropes. */
    static void rescue(ServerPlayer p) {
        if (p.getHealth() <= 0 || p.getHealth() > p.getMaxHealth() * RESCUE_HEALTH
                || p.getLastHurtByMob() == null || p.getLastHurtByMob() instanceof ServerPlayer
                || p.tickCount - p.getLastHurtByMobTimestamp() > 20) return;
        var d = PlayerStore.INSTANCE.magic(p);
        if (!open(d) || PracticeArena.active(p) || !d.collection().arsenal().contains(CLOCK) || sheltered(p)) return;
        long now = p.serverLevel().getGameTime();
        long last = Math.abs(RESCUE.getOrDefault(p.getUUID(), -(long) RESCUE_REST));
        if (RESCUE.containsKey(p.getUUID()) && now - last < RESCUE_REST || restingUntil(p, CLOCK) > now) return;
        var shelter = MagicKits.def("arcaneguilds:horologium_shelter");
        if (shelter == null) return;
        SpiritCompanion clock = out(p).stream().filter(s -> isHorologium(s.key())).findFirst().orElse(null);
        if (clock == null) clock = spawn(p, d, CLOCK, OUT.computeIfAbsent(p.getUUID(), u -> new ArrayList<>()), now);
        if (clock == null) return;
        RESCUE.values().removeIf(at -> now - Math.abs(at) >= RESCUE_REST);
        RESCUE.put(p.getUUID(), Math.max(1, now));
        clock.shelterReadyAt = 0;
        startHorologiumShelter(p, clock, shelter, now);
        say(p, "Horologium came on his own! You are safe inside his clock for a moment.");
    }

    /**
     * A key spell from a mage whose spirit is already out: that spirit does it, turning to the target and stepping in,
     * and rests from its own fighting for the moment it takes.
     */
    static void perform(ServerPlayer p, MoveDef m, LivingEntity target) {
        if (m.form() == null || !m.form().contains(":key_") || StarDress.wearing(p, m)) return;
        for (var s : out(p)) {
            if (!s.key().equals(m.form()) || s.aiState() == SpiritCompanion.STATE_SHELTER) continue;
            if (target != null) {
                s.getLookControl().setLookAt(target);
                if (role(s.key()) == Role.MELEE) stepToward(s, target, 2.2);
            } else {
                s.setYRot(p.getYRot());
                s.setYHeadRot(p.getYRot());
            }
            s.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            s.nextMove = Math.max(s.nextMove, p.serverLevel().getGameTime() + 15);
        }
    }

    /** Two spirits out at once join hands this often. */
    public static final int TEAM_REST = 14 * 20;
    static final float TEAM_SHARE = .8f;
    private static final double TEAM_RADIUS = 3.5;
    private static final Map<UUID, Long> TEAM_READY = new HashMap<>();

    /** The team attacks the show names; any other pair simply strikes together. */
    static String teamName(String a, String b) {
        var pair = java.util.Set.of(a, b);
        if (pair.equals(java.util.Set.of("aries", "taurus"))) return "Wool Typhoon";
        if (pair.equals(java.util.Set.of("scorpio", "taurus"))) return "Sandstorm Axe Aldebaran";
        return "";
    }

    /** Both spirits rush the same foe: one blow each, together, that catches what stands close by. */
    private static boolean team(ServerPlayer owner, LivingEntity target, long now) {
        var pair = out(owner);
        if (pair.size() < 2 || now < TEAM_READY.getOrDefault(owner.getUUID(), 0L)) return false;
        for (var s : pair) if (s.distanceTo(target) > 14 || s.aiState() != SpiritCompanion.STATE_NORMAL
                && s.aiState() != SpiritCompanion.STATE_COPIED) return false;
        var blows = new ArrayList<MoveDef>();
        for (var s : pair) {
            MoveDef best = null;
            for (var m : moves(s.key())) if (best == null || m.damage() > best.damage()) best = m;
            if (best == null || best.damage() <= 0) return false;
            blows.add(best);
        }
        TEAM_READY.values().removeIf(at -> at < now);
        TEAM_READY.put(owner.getUUID(), now + TEAM_REST);
        for (int i = 0; i < pair.size(); i++) {
            var s = pair.get(i);
            var m = blows.get(i);
            s.getLookControl().setLookAt(target);
            stepToward(s, target, 3.5);
            s.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            s.nextMove = Math.max(s.nextMove, now + 24);
            Casting.companionFx(owner, m, s.position().add(0, 1, 0),
                    target.position().add(0, target.getBbHeight() * .5, 0), 16, TEAM_RADIUS);
            for (var e : Casting.raidArea(owner, m, target.position(), TEAM_RADIUS, x -> !friendly(s, x))) {
                e.invulnerableTime = 0;
                Casting.spiritHit(owner, m, e, (float) m.damage() * DAMAGE_SHARE * TEAM_SHARE);
            }
        }
        String a = SpiritCompanion.spirit(pair.get(0).key()), b = SpiritCompanion.spirit(pair.get(1).key());
        String name = teamName(a, b);
        say(owner, name.isEmpty() ? "Your spirits strike together!" : name + "!");
        return true;
    }

    /** One second of open gates: spends Mana (skipping Leo, active Horologium shelter, and active Crux search/doze). */
    public static void charge(ServerPlayer p) {
        var d = PlayerStore.INSTANCE.magic(p);
        long now = p.serverLevel().getGameTime();
        float cost = 0;
        for (var s : out(p)) {
            if (isFreeDrain(s, now)) continue;
            var e = entry(d, s.key());
            if (e != null) cost += drain(e.rarity(), s.key());
        }
        if (cost <= 0) return;
        if (d.mana() < cost) {
            for (var s : new ArrayList<>(out(p))) if (!isLeo(s.key())) send(p, s);
            var keepLeo = picked(p).stream().anyMatch(SpiritCompanions::isLeo);
            if (!keepLeo) setOut(p, false);
            say(p, "Your Mana ran dry and the gates closed.");
            return;
        }
        d.bleed(cost);
        PlayerStore.INSTANCE.setMagic(p, d);
    }

    static boolean isFreeDrain(SpiritCompanion s, long now) {
        if (isLeo(s.key())) return true;
        if (isHorologium(s.key()) && s.shelterUntil > now && s.shelterHits > 0) return true;
        return isCrux(s.key()) && (now < s.dozeUntil || now < s.revealUntil);
    }

    /** Spawns missing spirits and sends home any that are no longer picked. */
    static void refresh(ServerPlayer p) {
        var d = PlayerStore.INSTANCE.magic(p);
        var want = new ArrayList<String>();
        var picked = picked(p);
        for (int i = 0; i < Math.min(slots(d), picked.size()); i++) {
            String key = picked.get(i);
            if (key.isEmpty() || entry(d, key) == null) continue;
            if (isAquarius(key) && !hasWater(p)) continue;
            want.add(key);
        }
        var list = OUT.computeIfAbsent(p.getUUID(), u -> new ArrayList<>());
        list.removeIf(s -> s.isRemoved() || !s.isAlive());
        for (var s : new ArrayList<>(list)) if (!want.contains(s.key())) send(p, s);
        long now = p.serverLevel().getGameTime();
        for (String key : want) {
            if (list.stream().anyMatch(s -> s.key().equals(key))) continue;
            if (restingUntil(p, key) > now) continue;
            spawn(p, d, key, list, now);
        }
    }

    private static SpiritCompanion spawn(ServerPlayer p, MagicData d, String key, List<SpiritCompanion> list, long now) {
        var s = ModRegistry.SPIRIT_COMPANION.get().create(p.serverLevel());
        if (s == null) return null;
        s.setKey(key);
        s.setOwner(p);
        var at = beside(p, list.size());
        s.moveTo(at.x, at.y, at.z, p.getYRot(), 0);
        float health = (float) Math.min(com.arcaneguilds.magic.progress.Stats.GAME_HEALTH_CAP,
                maxHealth(d) * ItemUpgrades.of(p, key).spiritHealth());
        var hp = s.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(health);
        s.setHealth(health);
        s.nextMove = now + 20;
        p.serverLevel().addFreshEntity(s);
        list.add(s);
        fx(p, s, "arrive");
        return s;
    }

    private static Vec3 beside(ServerPlayer p, int index) {
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z).lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : new Vec3(look.x, 0, look.z).normalize();
        Vec3 side = new Vec3(-flat.z, 0, flat.x).scale(index == 0 ? 1.6 : -1.6);
        return p.position().add(side).add(flat.scale(-.6));
    }

    public static List<SpiritCompanion> out(ServerPlayer p) {
        var list = OUT.get(p.getUUID());
        if (list == null) return List.of();
        list.removeIf(s -> s.isRemoved() || !s.isAlive());
        return list;
    }

    private static void send(ServerPlayer p, SpiritCompanion s) {
        if (isHorologium(s.key()) && s.shelterHits > 0) endShelter(p, s, null);
        s.setInvisible(false);
        fx(p, s, "leave");
        Profile prof = PROFILES.get(SpiritCompanion.spirit(s.key()));
        if (prof != null) say(p, prof.leaveLine());
        s.discard();
        var list = OUT.get(p.getUUID());
        if (list != null) list.remove(s);
    }

    static void dismissAll(ServerPlayer p) {
        var list = OUT.remove(p.getUUID());
        if (list == null) return;
        for (var s : list) {
            if (isHorologium(s.key()) && s.shelterHits > 0) endShelter(p, s, null);
            s.setInvisible(false);
            if (!s.isRemoved()) fx(p, s, "leave");
            s.discard();
        }
    }

    // ---------------------------------------------------------------- spirit AI tick & skills

    /** A spirit's own tick (server): timers, positioning, target picking, and canon moves. */
    static void serverTick(SpiritCompanion s) {
        if (!(s.level() instanceof ServerLevel level) || s.isDeadOrDying()) return;
        ServerPlayer owner = s.ownerId == null ? null : level.getServer().getPlayerList().getPlayer(s.ownerId);
        if (owner == null || !owner.isAlive() || !out(owner).contains(s)) {
            s.discard();
            return;
        }
        if (owner.level() != level) {
            s.discard();
            return;
        }

        long now = level.getGameTime();
        String spirit = SpiritCompanion.spirit(s.key());
        Profile prof = PROFILES.getOrDefault(spirit, new Profile(role(s.key()), "", ""));

        if (tickOngoingStates(owner, s, level, now, spirit)) return;

        double toOwner = s.distanceTo(owner);
        if (toOwner > TELEPORT) {
            var at = beside(owner, out(owner).indexOf(s));
            s.teleportTo(at.x, at.y, at.z);
            s.getNavigation().stop();
            return;
        }

        // Aquarius despawns if water is no longer needed? Only gate-opening requires water; she stays while Mana holds.
        LivingEntity target = target(owner, s);
        Role activeRole = effectiveRole(s, prof.role());
        if (target == null) {
            if ("pyxis".equals(spirit)) {
                BlockPos qPos = Quests.trackedTargetPos(owner);
                if (qPos != null) lookAtPos(s, Vec3.atCenterOf(qPos));
            }
            if (toOwner > FOLLOW) s.getNavigation().moveTo(owner, 1.15);
            else if (inTheWay(owner, s)) aside(owner, s);
            else s.getNavigation().stop();
            if (s.tickCount % 5 == 0) s.getLookControl().setLookAt(owner);
            return;
        }

        var moves = moves(s.key());
        if (moves.isEmpty()) return;
        MoveDef m = pickMove(owner, s, spirit, activeRole, moves, now);
        MoveDef copied = "gemini".equals(spirit) ? copiedMove(s) : null;
        MoveDef exec = copied != null && "arcaneguilds:gemini_copy".equals(m.id()) ? copied : m;

        double reach = Math.max(3, Math.min(22, exec.range() > 0 ? Math.max(4, exec.range() * .85) : 5.5));
        double want = wantDistance(spirit, activeRole, exec, reach);
        double gap = s.distanceTo(target);
        s.getLookControl().setLookAt(target);
        steer(owner, s, spirit, activeRole, exec, target, toOwner, gap, want, prof.chaseSpeed());

        if (now < s.nextMove) return;
        if (team(owner, target, now)) return;
        if ("horologium".equals(spirit) && "arcaneguilds:horologium_shelter".equals(m.id()) && now < s.shelterReadyAt) {
            // Part 4 rule F3: skip Shelter during its 12 s cooldown; use Chime instead if ready.
            m = moveById(moves, "arcaneguilds:horologium_chime", m);
            exec = m;
        }
        boolean allowFromOwner = "caelum".equals(spirit) && "arcaneguilds:caelum_beam".equals(m.id());
        if (exec.damage() > 0 && !allowFromOwner && !"virgo".equals(spirit)
                && (gap > reach || (!s.hasLineOfSight(target) && !"aquarius".equals(spirit)))) {
            return;
        }

        executeSpiritMove(owner, s, spirit, m, exec, copied != null && exec == copied, target, prof, now);
        s.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        s.moveTurn++;
        int baseGap = "horologium".equals(spirit) && "arcaneguilds:horologium_shelter".equals(m.id())
                ? SHELTER_COOLDOWN_TICKS : Math.max(prof.gapTicks(), exec.cooldownTicks() * 2);
        if (ItemUpgrades.Path.FASTER == ItemUpgrades.of(owner, s.key()).path() && !"horologium".equals(spirit))
            baseGap = ItemUpgrades.of(owner, s.key()).ticks(baseGap);
        s.nextMove = now + (target instanceof ServerPlayer
                ? Math.round(baseGap * com.arcaneguilds.magic.balance.FairFights.spiritRest(out(owner).size())) : baseGap);
    }

    /** Handles multi-tick ongoing states: Horologium shelter, Crux dozing, Virgo burrow, combos, coils, Lyra Mana song. */
    private static boolean tickOngoingStates(ServerPlayer owner, SpiritCompanion s, ServerLevel level,
                                             long now, String spirit) {
        if ("lyra".equals(spirit) && s.songManaTicks > 0) {
            s.songManaTicks--;
            if (s.songManaTicks % 20 == 0) {
                float manaPulse = 2.5f;
                liftMana(owner, manaPulse);
                for (var ally : Party.nearby(owner)) {
                    if (ally != owner && ally.distanceToSqr(s) <= 64) liftMana(ally, manaPulse);
                }
            }
        }
        if (s.comboRemaining > 0 && now >= s.comboNextTick) {
            s.comboRemaining--;
            s.comboNextTick = now + 2;
            Entity raw = level.getEntity(s.comboTargetId);
            if (raw instanceof LivingEntity foe && foe.isAlive() && s.comboMove != null) {
                foe.invulnerableTime = 0;
                Casting.spiritHit(owner, s.comboMove, foe, s.comboDmg);
                if (s.comboPush > 0) pushAway(s.position(), foe, s.comboPush, 0.08);
                Casting.companionFx(owner, s.comboMove, s.position().add(0, 1, 0),
                        foe.position().add(0, foe.getBbHeight() * 0.5, 0), 4, 1.0);
                s.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            } else {
                s.comboRemaining = 0;
            }
        }
        if (s.coilTicks > 0 && s.coilTargetId >= 0) {
            s.coilTicks--;
            Entity raw = level.getEntity(s.coilTargetId);
            if (raw instanceof LivingEntity foe && foe.isAlive() && s.coilMove != null) {
                if (s.coilTicks % 15 == 0) {
                    foe.invulnerableTime = 0;
                    Casting.spiritHit(owner, s.coilMove, foe, s.coilDmg * 0.45f);
                }
            } else {
                s.coilTicks = 0;
            }
        }
        if ("horologium".equals(spirit) && s.shelterUntil > now && s.shelterHits > 0) {
            s.getNavigation().stop();
            return true;
        }
        if ("crux".equals(spirit) && s.dozeUntil > 0) {
            s.getNavigation().stop();
            s.setXRot(35f);
            if (now >= s.dozeUntil) {
                s.dozeUntil = 0;
                completeCruxSearch(owner, s, s.searchMove);
            }
            return true;
        }
        if ("virgo".equals(spirit) && s.burrowUntil > 0) {
            s.getNavigation().stop();
            if (now >= s.burrowUntil) {
                s.burrowUntil = 0;
                completeVirgoDig(owner, s, level);
            }
            return true;
        }
        return false;
    }

    private static Role effectiveRole(SpiritCompanion s, Role base) {
        if ("gemini".equals(SpiritCompanion.spirit(s.key()))) {
            MoveDef copied = copiedMove(s);
            if (copied != null) return copied.range() >= 10 ? Role.RANGED : Role.MELEE;
        }
        return base;
    }

    private static double wantDistance(String spirit, Role role, MoveDef exec, double reach) {
        if ("caelum".equals(spirit) && "arcaneguilds:caelum_beam".equals(exec.id())) return 2.2;
        return switch (role) {
            case MELEE, AMBUSH -> 2.0;
            case RANGED -> Math.min(reach, 8.0);
            case AREA -> Math.min(reach, 4.5);
            case GUARD -> 0;
        };
    }

    private static void steer(ServerPlayer owner, SpiritCompanion s, String spirit, Role role, MoveDef exec,
                              LivingEntity target, double toOwner, double gap, double want, double chaseSpeed) {
        if (role == Role.GUARD || ("caelum".equals(spirit) && "arcaneguilds:caelum_beam".equals(exec.id()))) {
            if (toOwner > 2.5) s.getNavigation().moveTo(owner, 1.25);
            else if (inTheWay(owner, s)) aside(owner, s);
            else s.getNavigation().stop();
        } else if (role == Role.RANGED && gap < 4.0) {
            Vec3 away = s.position().subtract(target.position()).multiply(1, 0, 1);
            if (away.lengthSqr() > 1e-4) {
                Vec3 to = s.position().add(away.normalize().scale(4));
                s.getNavigation().moveTo(to.x, to.y, to.z, 1.3);
            }
        } else if ((exec.damage() > 0 || "aries".equals(spirit)) && gap > want) {
            s.getNavigation().moveTo(target, role == Role.MELEE ? chaseSpeed : 1.2);
        } else {
            s.getNavigation().stop();
        }
    }

    /** Playtest 0.9.7: a spirit close before its mage blocked their view of the fight. */
    static boolean inTheWay(ServerPlayer owner, SpiritCompanion s) {
        Vec3 look = owner.getLookAngle(), to = s.position().subtract(owner.position());
        double flat = Math.sqrt(look.x * look.x + look.z * look.z), away = to.horizontalDistance();
        return away < 4 && flat > 1e-3 && away > 1e-3 && (look.x * to.x + look.z * to.z) / (flat * away) > .5;
    }

    private static void aside(ServerPlayer owner, SpiritCompanion s) {
        var at = beside(owner, out(owner).indexOf(s));
        s.getNavigation().moveTo(at.x, at.y, at.z, 1.25);
    }

    private static MoveDef pickMove(ServerPlayer owner, SpiritCompanion s, String spirit, Role role,
                                    List<MoveDef> moves, long now) {
        boolean pressed = owner.hurtTime > 0 || owner.tickCount - owner.getLastHurtByMobTimestamp() < 40;
        MoveDef m = moves.get(Math.floorMod(s.moveTurn, moves.size()));
        if ("horologium".equals(spirit) && pressed && now >= s.shelterReadyAt) {
            return moveById(moves, "arcaneguilds:horologium_shelter", m);
        }
        if ("gemini".equals(spirit) && (s.copiedMoveId == null || s.copiedMoveId.isEmpty()) && lastSpell(owner) != null) {
            return moveById(moves, "arcaneguilds:gemini_copy", m);
        }
        if (role == Role.GUARD && pressed) {
            for (var g : moves) if (g.damage() <= 0) return g;
        }
        return m;
    }

    private static MoveDef moveById(List<MoveDef> moves, String id, MoveDef fallback) {
        for (var m : moves) if (id.equals(m.id())) return m;
        return fallback;
    }

    // ---------------------------------------------------------------- move execution

    static void executeSpiritMove(ServerPlayer owner, SpiritCompanion s, String spirit, MoveDef declared,
                                  MoveDef exec, boolean isGeminiCopy, LivingEntity target, Profile prof, long now) {
        // 1. Named canon spirits first
        if ("horologium".equals(spirit) && "arcaneguilds:horologium_shelter".equals(declared.id())) {
            startHorologiumShelter(owner, s, declared, now);
            return;
        }
        if ("horologium".equals(spirit)) {
            triggerHorologiumChime(owner, s, declared);
            return;
        }
        if ("aquarius".equals(spirit) && "arcaneguilds:aquarius_tidal_wave".equals(declared.id())) {
            triggerAquariusWave(owner, s, declared, prof);
            return;
        }
        if ("virgo".equals(spirit) && "arcaneguilds:virgo_dig".equals(declared.id())) {
            startVirgoDig(owner, s, declared, target, now);
            return;
        }
        if ("gemini".equals(spirit) && "arcaneguilds:gemini_copy".equals(declared.id()) && !isGeminiCopy) {
            if (triggerGeminiCopy(owner, s, declared)) return;
        }
        if ("crux".equals(spirit) && "arcaneguilds:crux_search".equals(declared.id())) {
            startCruxSearch(owner, s, declared, now);
            return;
        }
        if ("pyxis".equals(spirit) && "arcaneguilds:pyxis_compass".equals(declared.id())) {
            triggerPyxisCompass(owner, s, declared);
            return;
        }
        if ("plue".equals(spirit)) {
            triggerPlueMove(owner, s, declared, target, now);
            return;
        }
        if ("aries".equals(spirit)) {
            triggerAriesMove(owner, s, declared, target, now);
            return;
        }
        if ("lyra".equals(spirit)) {
            triggerLyraMove(owner, s, declared, target);
            return;
        }
        if ("libra".equals(spirit)) {
            triggerLibraMove(owner, s, declared, target, now);
            return;
        }
        if ("caelum".equals(spirit) && "arcaneguilds:caelum_beam".equals(declared.id())) {
            triggerCaelumBeam(owner, s, declared);
            return;
        }
        if ("cancer".equals(spirit) && "arcaneguilds:cancer_scissor_cut".equals(declared.id())) {
            triggerComboStrike(owner, s, declared, target, 5, 0.28f, 0.25, now);
            return;
        }
        if ("capricorn".equals(spirit) && "arcaneguilds:capricorn_goat_kick".equals(declared.id())) {
            triggerComboStrike(owner, s, declared, target, 3, 0.45f, 0.85, now);
            return;
        }
        if ("pisces".equals(spirit) && "arcaneguilds:pisces_twin_fish".equals(declared.id())) {
            triggerComboStrike(owner, s, declared, target, 2, 0.65f, 0.35, now);
            return;
        }
        if ("sagittarius".equals(spirit) && "arcaneguilds:sagittarius_arrow_barrage".equals(declared.id())) {
            triggerSagittariusVolley(owner, s, declared, target, 4);
            return;
        }
        if ("ophiuchus".equals(spirit) && "arcaneguilds:ophiuchus_coil".equals(declared.id())) {
            triggerOphiuchusCoil(owner, s, declared, target, now);
            return;
        }
        if ("taurus".equals(spirit) && "arcaneguilds:taurus_rampage".equals(declared.id())) {
            stepToward(s, target, 2.2);
        } else if ("ophiuchus".equals(spirit) && "arcaneguilds:ophiuchus_snake_strike".equals(declared.id())) {
            stepToward(s, target, 2.4);
        }

        // 2. General faithful execution (for Leo, Scorpio, remaining Zodiac moves, Gemini's 70% copied spell, & all 23 silver keys)
        float share = isGeminiCopy ? GEMINI_COPY_POWER : (DAMAGE_SHARE * prof.dmgMult());
        useFaithfulMove(owner, s, exec, target, share, now);
    }

    /** Public entry point for AI dispatch, scripted triggers, and tests. */
    public static void use(ServerPlayer owner, SpiritCompanion s, MoveDef m, LivingEntity target) {
        long now = owner.serverLevel().getGameTime();
        String spirit = SpiritCompanion.spirit(s.key());
        Profile prof = PROFILES.getOrDefault(spirit, new Profile(role(s.key()), "", ""));
        MoveDef copied = "gemini".equals(spirit) ? copiedMove(s) : null;
        boolean copy = copied != null && "arcaneguilds:gemini_copy".equals(m.id());
        executeSpiritMove(owner, s, spirit, m, copy ? copied : m, copy, target, prof, now);
    }

    /** Test helper: invokes a direct spell hit as the mage (without touching Casting.java). */
    public static void fullPowerHitForTest(ServerPlayer owner, MoveDef m, LivingEntity target) {
        Casting.raidHit(owner, m, target, (float) m.damage());
    }

    // ---------------------------------------------------------------- individual canon skills

    static void startHorologiumShelter(ServerPlayer owner, SpiritCompanion s, MoveDef m, long now) {
        if (now < s.shelterReadyAt || activeHorologiumShelter(owner) != null) return;
        s.shelterAnchor = owner.position();
        s.shelterUntil = now + SHELTER_TICKS;
        s.shelterHits = SHELTER_MAX_HITS;
        s.shelterReadyAt = now + SHELTER_COOLDOWN_TICKS;
        s.setAiState(SpiritCompanion.STATE_SHELTER);
        s.moveTo(s.shelterAnchor.x, s.shelterAnchor.y, s.shelterAnchor.z);
        Casting.companionFx(owner, m, s.shelterAnchor.add(0, 1, 0), owner.getEyePosition(), 24, 1.8);
        say(owner, "Horologium shelters you inside his clock! Press {key:swap_item} or cast to step out.");
    }

    private static void triggerHorologiumChime(ServerPlayer owner, SpiritCompanion s, MoveDef m) {
        Vec3 at = s.position().add(0, 1.0, 0);
        Casting.companionFx(owner, m, at, at.add(0, .5, 0), 12, 4.0);
        for (var e : Casting.raidArea(owner, m, s.position(), 4.0, x -> !friendly(s, x))) {
            Casting.spiritHit(owner, m, e, (float) m.damage() * DAMAGE_SHARE * 0.6f);
            SlowBreak.slow(e, 70, 1, owner);
        }
    }

    static void triggerAquariusWave(ServerPlayer owner, SpiritCompanion s, MoveDef m, Profile prof) {
        Vec3 center = s.position();
        double radius = 5.0;
        Casting.companionFx(owner, m, center.add(0, .8, 0), center.add(0, 1.2, 0), 22, radius);
        float fullDmg = (float) m.damage() * DAMAGE_SHARE * prof.dmgMult();
        float allyDmg = Math.max(1.0f, fullDmg * AQUARIUS_ALLY_SHARE);
        for (LivingEntity e : owner.serverLevel().getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(radius),
                x -> x.isAlive() && x != s && !(x instanceof net.minecraft.world.entity.decoration.ArmorStand)
                        && !(x instanceof net.minecraft.world.entity.npc.Npc))) {
            if (e.distanceToSqr(center) > radius * radius) continue;
            if (e == owner) {
                pushAway(center, owner, 0.85, 0.25);
                continue;
            }
            if (otherOwnedSpirit(s, e)) continue;
            if (isAlly(owner, e)) {
                e.hurt(s.damageSources().mobAttack(s), allyDmg);
                pushAway(center, e, 0.7, 0.2);
                continue;
            }
            Casting.spiritHit(owner, m, e, fullDmg);
            pushAway(center, e, 1.15, 0.35);
        }
    }

    static void startVirgoDig(ServerPlayer owner, SpiritCompanion s, MoveDef m, LivingEntity target, long now) {
        s.burrowMove = m;
        s.burrowTargetId = target == null ? -1 : target.getId();
        s.burrowUntil = now + VIRGO_BURROW_TICKS;
        s.setInvisible(true);
        fx(owner, s, "sink");
    }

    static void completeVirgoDig(ServerPlayer owner, SpiritCompanion s, ServerLevel level) {
        s.setInvisible(false);
        MoveDef m = s.burrowMove != null ? s.burrowMove : MagicKits.def("arcaneguilds:virgo_dig");
        Entity raw = level.getEntity(s.burrowTargetId);
        LivingEntity target = raw instanceof LivingEntity l && l.isAlive() ? l : target(owner, s);
        if (target == null || m == null) return;
        Vec3 at = target.position();
        s.teleportTo(at.x, at.y, at.z);
        fx(owner, s, "rise");
        Casting.companionFx(owner, m, at, at.add(0, 1.8, 0), 16, Math.max(1.5, m.radius()));
        float dmg = (float) m.damage() * DAMAGE_SHARE;
        for (var e : Casting.raidArea(owner, m, at, Math.max(2.5, m.radius()), x -> !friendly(s, x))) {
            Casting.spiritHit(owner, m, e, dmg);
            Vec3 vel = e.getDeltaMovement();
            e.setDeltaMovement(vel.x, Math.max(vel.y, 0) + 0.78, vel.z);
            e.hurtMarked = true;
        }
    }

    static boolean triggerGeminiCopy(ServerPlayer owner, SpiritCompanion s, MoveDef copyMove) {
        MoveDef last = lastSpell(owner);
        if (last == null) return false;
        Vec3 besideOwner = owner.position().add(1.0, 0, 0);
        if (s.distanceTo(owner) > 2.2) s.teleportTo(besideOwner.x, besideOwner.y, besideOwner.z);
        s.copiedMoveId = last.id();
        s.setAiState(SpiritCompanion.STATE_COPIED);
        Integer tint = last.fx().tint();
        if (tint != null) s.setCopiedTint(tint);
        Casting.companionFx(owner, copyMove, owner.getEyePosition(), s.getEyePosition(), 14, 1.6);
        say(owner, "Gemini touched you and copied " + last.title() + " (70% power)!");
        return true;
    }

    static void startCruxSearch(ServerPlayer owner, SpiritCompanion s, MoveDef m, long now) {
        s.searchMove = m;
        s.dozeUntil = now + DOZE_TICKS;
        s.nextMove = Math.max(s.nextMove, now + DOZE_TICKS + 40);
        s.moveTurn++;
        s.setAiState(SpiritCompanion.STATE_DOZING);
        Casting.companionFx(owner, m, s.position().add(0, 1.2, 0), s.position().add(0, 1.8, 0), 20, 1.2);
        say(owner, "Crux nods off to search the stars...");
    }

    static void completeCruxSearch(ServerPlayer owner, SpiritCompanion s, MoveDef m) {
        long now = owner.serverLevel().getGameTime();
        s.setAiState(SpiritCompanion.STATE_NORMAL);
        s.revealUntil = now + REVEAL_TICKS;
        s.nextMove = Math.max(s.nextMove, now + 40);
        MoveDef fxMove = m != null ? m : MagicKits.def("arcaneguilds:crux_search");
        if (fxMove != null) Casting.companionFx(owner, fxMove, s.position().add(0, 1, 0), owner.position().add(0, 1, 0), 18, 6.0);

        int found = 0;
        LivingEntity nearestQuest = null;
        double bestQ = Double.MAX_VALUE;
        for (LivingEntity e : owner.serverLevel().getEntitiesOfClass(LivingEntity.class,
                s.getBoundingBox().inflate(32),
                x -> x.isAlive() && !friendly(s, x)
                        && !(x instanceof net.minecraft.world.entity.decoration.ArmorStand)
                        && !(x instanceof net.minecraft.world.entity.npc.Npc))) {
            boolean hiddenOrEnemy = e.isInvisible() || e instanceof Enemy || Quests.isQuestFoe(e);
            if (!hiddenOrEnemy) continue;
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, REVEAL_TICKS, 0), owner);
            found++;
            if (Quests.isQuestFoe(e)) {
                double d = e.distanceToSqr(owner);
                if (d < bestQ) { bestQ = d; nearestQuest = e; }
            }
        }
        BlockPos qPos = nearestQuest != null ? nearestQuest.blockPosition() : Quests.trackedTargetPos(owner);
        if (qPos != null) {
            int dist = (int) Math.round(Math.sqrt(owner.blockPosition().distSqr(qPos)));
            say(owner, "Crux wakes: " + found + " revealed; quest target " + dist + " blocks away at ("
                    + qPos.getX() + ", " + qPos.getY() + ", " + qPos.getZ() + ").");
        } else {
            say(owner, "Crux wakes: revealed " + found + " hidden or hostile target(s) for 10 s.");
        }
    }

    private static void triggerPyxisCompass(ServerPlayer owner, SpiritCompanion s, MoveDef m) {
        BlockPos questAt = Quests.trackedTargetPos(owner);
        LivingEntity nearestFoe = null;
        double best = 36 * 36;
        for (var e : owner.serverLevel().getEntitiesOfClass(LivingEntity.class, s.getBoundingBox().inflate(36),
                x -> x.isAlive() && !friendly(s, x) && (x instanceof Enemy || Quests.isQuestFoe(x)))) {
            if (Quests.isQuestFoe(e)) { nearestFoe = e; break; }
            double dd = e.distanceToSqr(owner);
            if (dd < best) { best = dd; nearestFoe = e; }
        }
        BlockPos point = nearestFoe != null ? nearestFoe.blockPosition() : questAt;
        if (point != null) {
            lookAtPos(s, Vec3.atCenterOf(point));
            Casting.companionFx(owner, m, s.position().add(0, 1, 0), Vec3.atCenterOf(point), 14, 1.0);
        }
        MobEffectInstance speed = new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 0);
        owner.addEffect(new MobEffectInstance(speed));
        for (var ally : Party.nearby(owner)) {
            if (ally != owner && ally.distanceToSqr(owner) <= 100) ally.addEffect(new MobEffectInstance(speed));
        }
    }

    private static void triggerPlueMove(ServerPlayer owner, SpiritCompanion s, MoveDef m, LivingEntity target, long now) {
        if ("arcaneguilds:plue_cheer".equals(m.id())) {
            owner.heal(1.0f);
            owner.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 0));
            Casting.companionFx(owner, m, s.position().add(0, .8, 0), owner.getEyePosition(), 14, 1.4);
            return;
        }
        // plue_shiver: canon non-fighter -> zero real damage, tiny 10-tick shiver stun
        if (target != null && !friendly(s, target)) {
            Casting.companionFx(owner, m, s.position().add(0, .6, 0), target.getEyePosition(), 12, 2.0);
            Casting.pin(target, now + 10, false, m, true);
            SlowBreak.slow(target, 20, 0, owner);
        }
    }

    private static void triggerAriesMove(ServerPlayer owner, SpiritCompanion s, MoveDef m, LivingEntity target, long now) {
        if ("arcaneguilds:wool_wall".equals(m.id())) {
            s.woolUntil = now + 80;
            owner.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 0));
            owner.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0));
            Casting.companionFx(owner, m, s.position().add(0, 1, 0), owner.position().add(0, 1, 0), 18, 2.0);
            return;
        }
        // wool_bomb: soft wool cloud that slows foes, not rigid walls or big damage
        Vec3 at = target == null ? s.position() : target.position();
        Casting.companionFx(owner, m, s.position().add(0, 1, 0), at.add(0, 1, 0), 16, 3.2);
        for (var e : Casting.raidArea(owner, m, at, 3.5, x -> !friendly(s, x))) {
            SlowBreak.slow(e, 80, 1, owner);
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0), owner);
        }
    }

    private static void triggerLyraMove(ServerPlayer owner, SpiritCompanion s, MoveDef m, LivingEntity target) {
        if ("arcaneguilds:lyra_song".equals(m.id())) {
            owner.heal(3.0f);
            owner.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 0));
            liftMana(owner, 4.0f);
            for (var ally : Party.nearby(owner)) {
                if (ally != owner && ally.distanceToSqr(s) <= 64) {
                    com.arcaneguilds.quest.Helpers.heal(owner, ally, 3.0f);
                    ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 0));
                    liftMana(ally, 4.0f);
                }
            }
            s.songManaTicks = 60;
            s.songMove = m;
            Casting.companionFx(owner, m, s.position().add(0, 1, 0), owner.getEyePosition(), 20, 3.0);
            return;
        }
        // lyra_lullaby: makes foes drowsy (Slowness + Weakness)
        Vec3 at = target == null ? s.position() : target.position();
        Casting.companionFx(owner, m, s.position().add(0, 1, 0), at.add(0, 1, 0), 18, 3.5);
        for (var e : Casting.raidArea(owner, m, at, 3.5, x -> !friendly(s, x))) {
            SlowBreak.slow(e, 80, 2, owner);
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0), owner);
        }
    }

    private static void triggerLibraMove(ServerPlayer owner, SpiritCompanion s, MoveDef m, LivingEntity target, long now) {
        if ("arcaneguilds:libra_balance".equals(m.id())) {
            owner.heal(3.0f);
            owner.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0));
            owner.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0));
            for (var ally : Party.nearby(owner)) {
                if (ally != owner && ally.distanceToSqr(s) <= 64) {
                    com.arcaneguilds.quest.Helpers.heal(owner, ally, 3.0f);
                    ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0));
                    ally.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0));
                }
            }
            Casting.companionFx(owner, m, s.position().add(0, 1, 0), owner.getEyePosition(), 18, 2.5);
            return;
        }
        // libra_gravity_change: pins foes down (heavy gravity, can't jump) or lifts them alternately
        Vec3 at = target == null ? s.position() : target.position();
        Casting.companionFx(owner, m, s.position().add(0, 1, 0), at.add(0, 1, 0), 18, 3.2);
        boolean lift = s.libraLiftNext;
        s.libraLiftNext = !lift;
        float dmg = (float) m.damage() * DAMAGE_SHARE;
        for (var e : Casting.raidArea(owner, m, at, 3.2, x -> !friendly(s, x))) {
            Casting.spiritHit(owner, m, e, dmg);
            if (lift) {
                e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 28, 1), owner);
                Vec3 vel = e.getDeltaMovement();
                e.setDeltaMovement(vel.x, 0.52, vel.z);
                e.hurtMarked = true;
            } else {
                Casting.pin(e, now + 35, true, m, false);
                SlowBreak.slow(e, 50, 3, owner);
            }
        }
    }

    static void triggerCaelumBeam(ServerPlayer owner, SpiritCompanion s, MoveDef m) {
        Vec3 start = owner.getEyePosition().add(owner.getLookAngle().scale(0.6));
        double range = Math.max(12, m.range());
        Vec3 rawEnd = start.add(owner.getLookAngle().scale(range));
        Vec3 end = Casting.raidClip(owner, start, rawEnd);
        Casting.companionFx(owner, m, start, end, 10, Math.max(0.8, m.behavior().num("width", 0.8)));
        float dmg = (float) m.damage() * DAMAGE_SHARE;
        for (var e : Casting.raidLane(owner, start, end, Math.max(0.9, m.behavior().num("width", 0.9)))) {
            if (!friendly(s, e)) Casting.spiritHit(owner, m, e, dmg);
        }
    }

    private static void triggerComboStrike(ServerPlayer owner, SpiritCompanion s, MoveDef m, LivingEntity target,
                                           int totalHits, float perHitFraction, double push, long now) {
        if (target == null) return;
        float perHit = (float) m.damage() * DAMAGE_SHARE * perHitFraction;
        target.invulnerableTime = 0;
        Casting.spiritHit(owner, m, target, perHit);
        if (push > 0) pushAway(s.position(), target, push, 0.08);
        Casting.companionFx(owner, m, s.position().add(0, 1, 0), target.getEyePosition(), 6, 1.0);
        s.comboRemaining = Math.max(0, totalHits - 1);
        s.comboNextTick = now + 2;
        s.comboTargetId = target.getId();
        s.comboMove = m;
        s.comboDmg = perHit;
        s.comboPush = push;
    }

    private static void triggerSagittariusVolley(ServerPlayer owner, SpiritCompanion s, MoveDef m,
                                                 LivingEntity primary, int arrows) {
        if (primary == null) return;
        Vec3 from = s.position().add(0, 1.3, 0);
        float dmg = (float) m.damage() * DAMAGE_SHARE * (1.2f / arrows);
        var candidates = Casting.raidArea(owner, m, primary.position(), 5.0, x -> !friendly(s, x));
        if (!candidates.contains(primary)) candidates.add(0, primary);
        for (int i = 0; i < arrows; i++) {
            LivingEntity tgt = candidates.get(i % candidates.size());
            tgt.invulnerableTime = 0;
            Vec3 to = tgt.position().add((i - 1.5) * 0.25, tgt.getBbHeight() * 0.5, 0);
            int ticks = Math.max(3, (int) Math.round(from.distanceTo(to) / 2.0));
            Casting.companionFx(owner, m, from, to, ticks, 0.5);
            Casting.spiritHit(owner, m, tgt, dmg);
        }
    }

    private static void triggerOphiuchusCoil(ServerPlayer owner, SpiritCompanion s, MoveDef m,
                                             LivingEntity target, long now) {
        if (target == null) return;
        stepToward(s, target, 2.2);
        float dmg = (float) m.damage() * DAMAGE_SHARE;
        Casting.companionFx(owner, m, s.position().add(0, 1, 0), target.getEyePosition(), 16, 1.4);
        Casting.spiritHit(owner, m, target, dmg * 0.6f);
        Casting.pin(target, now + 40, false, m, false);
        target.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0), owner);
        s.coilTargetId = target.getId();
        s.coilTicks = 35;
        s.coilMove = m;
        s.coilDmg = dmg;
    }

    /** Faithful execution of any spell (Leo, Scorpio, Gemini's 70% copied spell, and the 23 silver keys). */
    private static void useFaithfulMove(ServerPlayer owner, SpiritCompanion s, MoveDef m,
                                        LivingEntity target, float share, long now) {
        BehaviorDef b = m.behavior();
        Vec3 from = s.position().add(0, 1.1, 0);
        if (m.damage() <= 0) {
            float heal = (float) b.num("heal_hp", 0);
            if (heal > 0) owner.heal(heal);
            String selfFx = b.text("self_effects", "");
            if (!selfFx.isEmpty()) Casting.applyEffects(owner, selfFx, m.id());
            else owner.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 0, false, true));
            double allyRad = b.num("ally_radius", 0);
            if (allyRad > 0) {
                for (var ally : Party.nearby(owner)) {
                    if (ally != owner && ally.distanceToSqr(s) <= allyRad * allyRad) {
                        if (heal > 0) com.arcaneguilds.quest.Helpers.heal(owner, ally, heal);
                        if (!selfFx.isEmpty()) Casting.applyEffects(ally, selfFx, m.id());
                    }
                }
            }
            Casting.companionFx(owner, m, from, owner.getEyePosition(), 20, 1.6);
            return;
        }
        if (target == null) return;
        Vec3 to = target.position().add(0, target.getBbHeight() * 0.5, 0);
        float dmg = (float) m.damage() * share;
        double rad = Math.max(m.radius(), b.num("area_radius", 0));
        double width = Math.max(0.8, b.num("width", 0.8));
        int ticks = Math.max(4, (int) Math.round(from.distanceTo(to) / 1.6));
        Casting.companionFx(owner, m, from, to, ticks, Math.max(1, rad));

        List<LivingEntity> victims;
        if (KnownBehaviors.LANE.equals(b.type())) {
            Vec3 end = from.add(to.subtract(from).normalize().scale(Math.max(m.range(), 12)));
            victims = Casting.raidLane(owner, from, end, Math.max(width, 1.2));
        } else if (rad >= 2.0) {
            victims = Casting.raidArea(owner, m, to, rad, x -> !friendly(s, x));
        } else {
            victims = List.of(target);
        }

        String eff = b.text("effects", "");
        int burn = b.integer("burn_ticks", 0);
        int stun = b.integer("stun_ticks", 0);
        boolean pin = b.flag("pin", false) || KnownBehaviors.BIND.equals(b.type());
        double kb = b.num("knockback", 0);
        double vy = b.num("vertical_push", 0);

        for (var e : victims) {
            if (friendly(s, e)) continue;
            Casting.spiritHit(owner, m, e, dmg);
            if (!eff.isEmpty()) Casting.applyEffects(e, eff, m.id());
            if (burn > 0) e.igniteForTicks(burn);
            if (stun > 0) Casting.pin(e, now + stun, false, m, true);
            else if (pin) Casting.pin(e, now + Math.max(20, b.integer("duration_ticks", 30)), false, m, false);
            if (kb != 0 || vy != 0) pushAway(s.position(), e, kb, vy);
        }
    }

    // ---------------------------------------------------------------- role lookup & utility helpers

    /** How a spirit fights: what it does in battle decides where it stands. */
    public enum Role { MELEE, RANGED, AREA, GUARD, AMBUSH }

    /** Each spirit's canon role (Gemini starts GUARD, Libra AREA, Lyra GUARD; silver keys keep theirs). */
    public static Role role(String key) {
        String sp = spirit(key);
        Profile prof = PROFILES.get(sp);
        if (prof != null) return prof.role();
        return switch (sp) {
            case "ursa_minor", "perseus", "orion", "lacerta", "draco", "sculptor", "fornax", "pegasus" -> Role.MELEE;
            case "corvus", "sagitta", "phoenix", "tucana", "apus", "cygnus", "andromeda" -> Role.RANGED;
            case "hydra", "delphinus", "triangulum", "cassiopeia" -> Role.AREA;
            case "lepus" -> Role.AMBUSH;
            default -> Role.GUARD;
        };
    }

    private static void liftMana(ServerPlayer p, float amount) {
        if (p == null || amount <= 0) return;
        var d = PlayerStore.INSTANCE.magic(p);
        if (!d.hasChosen()) return;
        d.regen(amount);
        PlayerStore.INSTANCE.setMagic(p, d);
    }

    private static void pushAway(Vec3 origin, LivingEntity target, double horiz, double vert) {
        Vec3 away = target.position().subtract(origin).multiply(1, 0, 1);
        Vec3 dir = away.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : away.normalize();
        Vec3 vel = target.getDeltaMovement();
        target.setDeltaMovement(vel.x + dir.x * horiz, vel.y + vert, vel.z + dir.z * horiz);
        target.hurtMarked = true;
    }

    private static void stepToward(SpiritCompanion s, LivingEntity target, double maxStep) {
        if (target == null) return;
        Vec3 diff = target.position().subtract(s.position()).multiply(1, 0, 1);
        double d = diff.length();
        if (d > 1.8) {
            Vec3 step = diff.normalize().scale(Math.min(maxStep, d - 1.3));
            s.teleportTo(s.getX() + step.x, target.getY(), s.getZ() + step.z);
            s.getNavigation().stop();
        }
    }

    private static void lookAtPos(SpiritCompanion s, Vec3 pos) {
        double dx = pos.x - s.getX();
        double dz = pos.z - s.getZ();
        if (dx * dx + dz * dz < 1e-6) return;
        float yaw = (float) (Math.atan2(-dx, dz) * 180.0 / Math.PI);
        s.setYRot(yaw);
        s.setYHeadRot(yaw);
    }

    /** Who the spirit fights: what its mage is fighting (last hit either way), else a monster near the mage. */
    static LivingEntity target(ServerPlayer owner, SpiritCompanion s) {
        int now = owner.tickCount;
        LivingEntity hit = owner.getLastHurtMob();
        if (fair(owner, s, hit) && now - owner.getLastHurtMobTimestamp() < 200) return hit;
        LivingEntity by = owner.getLastHurtByMob();
        if (fair(owner, s, by) && now - owner.getLastHurtByMobTimestamp() < 200) return by;
        LivingEntity best = null;
        double bestD = SIGHT * SIGHT;
        for (var e : owner.serverLevel().getEntitiesOfClass(LivingEntity.class, owner.getBoundingBox().inflate(SIGHT),
                x -> x instanceof Enemy && fair(owner, s, x))) {
            double dd = e.distanceToSqr(owner);
            if (dd < bestD) { bestD = dd; best = e; }
        }
        return best;
    }

    private static boolean fair(ServerPlayer owner, SpiritCompanion s, LivingEntity e) {
        return e != null && e.isAlive() && !friendly(s, e) && e.distanceTo(owner) < SIGHT * 1.6
                && !(e instanceof ServerPlayer sp && (sp.isCreative() || sp.isSpectator()));
    }

    private static boolean otherOwnedSpirit(SpiritCompanion s, Entity other) {
        return other instanceof SpiritCompanion o && o.ownerId != null && o.ownerId.equals(s.ownerId);
    }

    private static boolean isAlly(ServerPlayer owner, LivingEntity other) {
        if (other instanceof ServerPlayer sp) {
            return GuildData.get(owner.server).sameGuild(owner.getUUID(), sp.getUUID())
                    || Parties.same(owner, sp);
        }
        return other instanceof TamableAnimal pet && owner.getUUID().equals(pet.getOwnerUUID());
    }

    /** The mage, the mage's own spirits and other spirits of the same mage never hurt each other. */
    static boolean friendly(SpiritCompanion s, Entity other) {
        if (other == null) return false;
        if (other == s) return true;
        if (s.ownerId != null && other.getUUID().equals(s.ownerId)) return true;
        return otherOwnedSpirit(s, other);
    }

    /** Knocked out: back to the Spirit World for {@link #REST_TICKS}; it comes out again on its own after that. */
    static void knockedOut(SpiritCompanion s) {
        if (!(s.level() instanceof ServerLevel level) || s.ownerId == null) return;
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(s.ownerId);
        if (owner == null) return;
        if (isHorologium(s.key()) && s.shelterHits > 0) endShelter(owner, s, null);
        rest(owner, s.key(), level.getGameTime() + REST_TICKS);
        var list = OUT.get(owner.getUUID());
        if (list != null) list.remove(s);
        fx(owner, s, "leave");
        var e = entry(PlayerStore.INSTANCE.magic(owner), s.key());
        say(owner, (e == null ? "Your spirit" : e.title().replace("'s Key", "")) + " was knocked out and rests for 60 s.");
    }

    private static void fx(ServerPlayer p, SpiritCompanion s, String kind) {
        var t = new CompoundTag();
        t.putString("phase", "spirit_companion");
        t.putString("kind", kind);
        t.putString("key", s.key());
        t.putDouble("x", s.getX());
        t.putDouble("y", s.getY());
        t.putDouble("z", s.getZ());
        com.arcaneguilds.core.network.ModNetwork.broadcastEffect(p.serverLevel(), s.position(), t);
    }

    private static void say(ServerPlayer p, String text) {
        if (p != null && p.connection != null) p.displayClientMessage(com.arcaneguilds.core.KeyText.of(text), true);
    }

    /** Tests: forget every spirit (they are discarded with their test). */
    public static void resetForTest() {
        OUT.clear();
        LAST_SPELL.clear();
        RESCUE.clear();
        TEAM_READY.clear();
    }
}
