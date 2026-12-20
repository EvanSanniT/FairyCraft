package com.arcaneguilds.magic;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.progress.MageRank;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Step 4.8 (plan section 6; Evan, Dec 15 and Dec 18): reaching Prestige I releases every mage's Second Origin.
 * <ul>
 *     <li>The release: a 1.5 s eruption (no casting, like a power-up's), a "Second Origin" title card and a sound.
 *     Mages already at Prestige I or higher get it on their next login.</li>
 *     <li>Effect: +25% max Mana and +25% Mana regen, permanent (see {@code Stats.maxMana} and
 *     {@code Stats.regenMultiplier}).</li>
 *     <li>The aura: school colours, growing each prestige, shown in combat (a cast or a hit in the last 5 s), during
 *     the release and during an Arc of Time "Second Origin Release" boost. The K menu's Forms tab hides it.
 *     Body seal marks in the school's colours show during the release and power-ups.</li>
 *     <li>Later prestiges get their own title card.</li>
 * </ul>
 */
public final class SecondOrigin {
    private SecondOrigin() {}

    public static final float MANA_MULT = 1.25f, REGEN_MULT = 1.25f;
    public static final int RELEASE_TICKS = 30, COMBAT_TICKS = 100;
    /** Combat pulses to viewers go out at most this often per player. */
    static final int PULSE_EVERY = 40;
    static final String SAVE_KEY = "arcaneguilds.second_origin";

    private static final Map<ServerPlayer, Long> RELEASING = new WeakHashMap<>();
    private static final Map<ServerPlayer, Long> LAST_PULSE = new WeakHashMap<>();

    /** True once a mage's Second Origin is open: magic chosen and Prestige I or higher. */
    public static boolean open(MagicData d) {
        return d != null && d.hasChosen() && d.prestige() >= 1;
    }

    public static boolean released(ServerPlayer p) {
        return saved(p).getBoolean("released");
    }

    public static boolean auraHidden(ServerPlayer p) {
        return saved(p).getBoolean("hide_aura");
    }

    /** During the release's eruption the mage can't cast yet. */
    public static boolean releasing(ServerPlayer p) {
        Long until = RELEASING.get(p);
        return until != null && now(p) < until;
    }

    /** GameTests: end the eruption so a spell can be cast at once. */
    public static void skipReleaseForTest(ServerPlayer p) {
        RELEASING.remove(p);
    }

    /** Login: a mage already at Prestige I or higher whose Second Origin was never released gets it now. */
    public static void login(ServerPlayer p) {
        if (open(PlayerStore.INSTANCE.magic(p)) && !released(p)) release(p);
    }

    /** After a prestige: the first one releases the Second Origin, later ones get their own title card. */
    public static void prestiged(ServerPlayer p, int prestige) {
        if (prestige < 1) return;
        if (!released(p)) {
            release(p);
            return;
        }
        titleCard(p, Component.literal("Prestige " + MageRank.prestigeRoman(prestige)),
                Component.literal("Your Second Origin runs deeper"));
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, .8f);
        pulse(p, RELEASE_TICKS, "release");
    }

    /** Releases the Second Origin once: the eruption, the title card, the sound and a full Mana bar. */
    public static void release(ServerPlayer p) {
        var save = saved(p);
        save.putBoolean("released", true);
        store(p, save);
        RELEASING.put(p, now(p) + RELEASE_TICKS);
        var d = PlayerStore.INSTANCE.magic(p);
        d.regen(d.maxMana());
        PlayerStore.INSTANCE.setMagic(p, d);
        titleCard(p, Component.literal("Second Origin"), Component.literal("+25% max Mana and Mana regen"));
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1f, .7f);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, .5f, 1.4f);
        if (p.connection != null)
            p.displayClientMessage(Component.translatable("second_origin.arcaneguilds.released"), false);
        pulse(p, RELEASE_TICKS, "release");
        ModNetwork.sync(p);
    }

    /** A cast or a hit: viewers draw the aura for the next 5 s (throttled). */
    public static void combat(ServerPlayer p) {
        if (p == null || !open(PlayerStore.INSTANCE.magic(p)) || auraHidden(p)) return;
        long now = now(p);
        Long last = LAST_PULSE.get(p);
        if (last != null && now - last < PULSE_EVERY) return;
        LAST_PULSE.put(p, now);
        pulse(p, COMBAT_TICKS, "combat");
    }

    /** An Arc of Time "Second Origin Release" boost: the ally shows the aura while it lasts, prestige or not. */
    public static void boosted(ServerPlayer ally, int ticks) {
        pulse(ally, ticks, "boost");
    }

    public static void toggleAura(ServerPlayer p) {
        var save = saved(p);
        save.putBoolean("hide_aura", !save.getBoolean("hide_aura"));
        store(p, save);
        if (save.getBoolean("hide_aura")) pulse(p, 0, "combat");
    }

    private static void pulse(ServerPlayer p, int ticks, String kind) {
        var t = new CompoundTag();
        t.putString("phase", "second_origin");
        t.putInt("owner", p.getId());
        t.putInt("ticks", ticks);
        t.putString("kind", kind);
        t.putInt("prestige", PlayerStore.INSTANCE.magic(p).prestige());
        t.putString("school", PlayerStore.INSTANCE.magic(p).hasChosen() ? PlayerStore.INSTANCE.magic(p).schoolId() : "");
        t.putBoolean("lost", PlayerStore.INSTANCE.magic(p).school != null && PlayerStore.INSTANCE.magic(p).school.lostMagic);
        ModNetwork.broadcastEffect(p.serverLevel(), p.position(), t);
    }

    private static void titleCard(ServerPlayer p, Component title, Component subtitle) {
        if (p.connection == null) return;
        p.connection.send(new ClientboundSetTitlesAnimationPacket(8, 50, 16));
        p.connection.send(new ClientboundSetSubtitleTextPacket(subtitle.copy().withColor(0xFFE9B0)));
        p.connection.send(new ClientboundSetTitleTextPacket(title.copy().withColor(0xFFD36B)));
    }

    private static CompoundTag saved(ServerPlayer p) {
        return PlayerStore.INSTANCE.extra(p).getCompound(SAVE_KEY);
    }

    private static void store(ServerPlayer p, CompoundTag tag) {
        PlayerStore.INSTANCE.extra(p).put(SAVE_KEY, tag);
    }

    private static long now(ServerPlayer p) {
        return p.server.overworld().getGameTime();
    }
}
