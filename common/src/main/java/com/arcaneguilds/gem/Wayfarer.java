package com.arcaneguilds.gem;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.crate.Crates;
import com.arcaneguilds.land.Duels;
import com.arcaneguilds.land.Land;
import com.arcaneguilds.land.LandRules.ZoneType;
import com.arcaneguilds.staff.StaffSetups;
import com.arcaneguilds.world.edolas.EdolasSpawn;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameRules;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * What the Wayfarer's Lacrima does (docs/crates/DESIGN.md, section 4b). It only works away from other players: a duel,
 * a match, a PvP zone or a blow to or from a player puts it out, Mana included.
 */
public final class Wayfarer {
    private Wayfarer() {}

    private static final int SIGHT = 320;

    private static final class Live {
        boolean lit, away;
        long pvp = Long.MIN_VALUE / 2;
        float exhaustion = -1, healing;
    }

    private static final Map<UUID, Live> LIVE = new HashMap<>();

    static void init() {
        TickEvent.SERVER_POST.register(s -> s.getPlayerList().getPlayers().forEach(Wayfarer::tick));
        PlayerEvent.PLAYER_QUIT.register(p -> {
            // a fight with a player follows them: logging out and in again doesn't light it sooner
            var l = LIVE.remove(p.getUUID());
            int now = p.server.getTickCount();
            LIVE.values().removeIf(o -> !o.lit && o.away && now - o.pvp >= GemRules.PVP_TICKS);
            if (l == null || now - l.pvp >= GemRules.PVP_TICKS) return;
            var left = new Live();
            left.pvp = l.pvp;
            left.away = true;
            LIVE.put(p.getUUID(), left);
        });
        PlayerEvent.PLAYER_RESPAWN.register((p, end, reason) -> {
            // it stays with its owner on death: died() took it out of the bag before that was dropped
            if (owner(p) && !end && !carries(p) && !StaffSetups.testing(p)) hand(p);
        });
        LifecycleEvent.SERVER_STOPPED.register(s -> LIVE.clear());
    }

    public static boolean owner(ServerPlayer p) {
        return GemData.get(p.server).of(p.getUUID()).lacrima;
    }

    private static boolean own(ServerPlayer p, ItemStack s) {
        return s.is(ModRegistry.WAYFARERS_LACRIMA.get()) && p.getUUID().equals(Crates.owner(s));
    }

    static boolean carries(ServerPlayer p) {
        var bag = p.getInventory();
        for (int i = 0; i < bag.getContainerSize(); i++) if (own(p, bag.getItem(i))) return true;
        return false;
    }

    static void hand(ServerPlayer p) {
        var s = new ItemStack(ModRegistry.WAYFARERS_LACRIMA.get());
        CustomData.update(DataComponents.CUSTOM_DATA, s, t -> t.putUUID("owner", p.getUUID()));
        if (!p.getInventory().add(s)) p.sendSystemMessage(Gems.text("lacrima.no_room").withStyle(ChatFormatting.RED));
    }

    /** Before the death drops. */
    public static void died(LivingEntity e) {
        if (!(e instanceof ServerPlayer p) || !owner(p) || p.serverLevel().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;
        var bag = p.getInventory();
        for (int i = 0; i < bag.getContainerSize(); i++) if (own(p, bag.getItem(i))) bag.setItem(i, ItemStack.EMPTY);
    }

    /** Hooked to LIVING_HURT. */
    public static void hurt(LivingEntity victim, DamageSource source) {
        if (!(victim instanceof ServerPlayer v) || !(source.getEntity() instanceof ServerPlayer a) || a == v) return;
        live(v).pvp = v.server.getTickCount();
        live(a).pvp = a.server.getTickCount();
        tick(v);
        tick(a);
    }

    private static Live live(Player p) {
        return LIVE.computeIfAbsent(p.getUUID(), id -> new Live());
    }

    public static boolean lit(ServerPlayer p) {
        var l = LIVE.get(p.getUUID());
        return l != null && l.lit;
    }

    /** On top of what brings Mana back by itself; where nothing does, such as Edolas, this adds nothing. */
    public static float mana(ServerPlayer p) {
        return lit(p) ? GemRules.MANA : 1;
    }

    private static boolean blocked(ServerPlayer p, Live l) {
        return p.server.getTickCount() - l.pvp < GemRules.PVP_TICKS || Duels.inDuel(p) || Land.zoneType(p) == ZoneType.PVP;
    }

    static void flip(ServerPlayer p, ItemStack stack) {
        if (!owner(p) || !own(p, stack)) {
            p.displayClientMessage(Gems.text("lacrima.not_yours").withStyle(ChatFormatting.RED), true);
            return;
        }
        var me = GemData.get(p.server).edit(p.getUUID());
        me.lacrimaOff = !me.lacrimaOff;
        tick(p);
        String key = me.lacrimaOff ? "off" : lit(p) ? "on" : "later";
        p.displayClientMessage(Gems.text("lacrima." + key).withColor(Gems.COLOUR), true);
        p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, .7f, me.lacrimaOff ? .7f : 1.4f);
    }

    private static void tick(ServerPlayer p) {
        if (!owner(p)) return;
        var l = live(p);
        l.away = false;
        boolean lit = !GemData.get(p.server).of(p.getUUID()).lacrimaOff && p.isAlive() && !p.isSpectator() && !blocked(p, l) && carries(p);
        if (lit != l.lit) {
            l.lit = lit;
            l.exhaustion = -1;
            l.healing = 0;
            change(p, Attributes.FALL_DAMAGE_MULTIPLIER, lit ? GemRules.FALL : 0);
            change(p, Attributes.OXYGEN_BONUS, lit ? GemRules.BREATH : 0);
            var sight = p.getEffect(MobEffects.NIGHT_VISION);
            if (!lit && sight != null && ours(sight)) p.removeEffect(MobEffects.NIGHT_VISION);
            ModNetwork.broadcastRank(p, false);
        }
        if (!lit) return;

        var sight = p.getEffect(MobEffects.NIGHT_VISION);
        if (sight == null || ours(sight) && sight.getDuration() < SIGHT - 80)
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, SIGHT, 0, true, false, false));

        var food = p.getFoodData();
        if (l.exhaustion >= 0) food.setExhaustion(GemRules.exhaustion(l.exhaustion, food.getExhaustionLevel()));
        l.exhaustion = food.getExhaustionLevel();

        if (p.getHealth() >= p.getMaxHealth() || EdolasSpawn.foughtWithin(p, GemRules.FIGHT_TICKS)
                || !p.serverLevel().getGameRules().getBoolean(GameRules.RULE_NATURAL_REGENERATION)) l.healing = 0;
        else if ((l.healing += GemRules.naturalHealing(food.getFoodLevel(), food.getSaturationLevel()) * GemRules.HEALTH) >= .5f) {
            p.heal(l.healing);
            l.healing = 0;
        }
    }

    /** The lacrima's own night vision, not a potion's or a spell's. */
    private static boolean ours(MobEffectInstance e) {
        return e.isAmbient() && !e.isVisible() && !e.showIcon() && e.getDuration() <= SIGHT;
    }

    private static void change(ServerPlayer p, Holder<Attribute> what, double by) {
        var at = p.getAttribute(what);
        if (at == null) return;
        var id = ArcaneGuilds.id("wayfarers_lacrima");
        at.removeModifier(id);
        if (by != 0) at.addTransientModifier(new AttributeModifier(id, by, AttributeModifier.Operation.ADD_VALUE));
    }
}
