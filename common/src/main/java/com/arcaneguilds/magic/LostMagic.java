package com.arcaneguilds.magic;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.kit.LostDef;
import com.arcaneguilds.magic.progress.Stat;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.WeakHashMap;

/** A source offers a permanent switch. The server owns both confirmation and expiry. */
public final class LostMagic {
    private LostMagic() {}
    public static final long OFFER_TICKS = 7L * 24000;
    private static final Map<ServerPlayer, MagicData.Lost> confirming = new WeakHashMap<>();
    /** Step 3.2 (3.1 rec 6): an op can undo a switch for 60 s. Memory only, never saved. */
    private record Snapshot(net.minecraft.nbt.Tag data, long until) {}
    private static final Map<java.util.UUID, Snapshot> undo = new java.util.HashMap<>();
    public static final long UNDO_TICKS = 1200;

    public static LostDef rules(School school) {
        if (school == null || !school.lostMagic) return null;
        var def = MagicKits.active().enabled().get(school.id);
        return def == null ? null : def.lost();
    }

    public static boolean offer(ServerPlayer p, School school, String source, int gen) {
        var d = PlayerStore.INSTANCE.magic(p);
        var rules = rules(school);
        long now = p.server.overworld().getGameTime();
        if (rules == null || !rules.acceptsGeneration(gen) || source == null || source.isBlank()
                || d.school == school || d.lost().pending(now) || d.lost().declined().contains(source)) return false;
        d.setLost(d.lost().withOffer(school.id, now + OFFER_TICKS, source, gen));
        d.revision++;
        ModNetwork.sync(p);
        p.displayClientMessage(Component.translatable("lost.arcaneguilds.offered", school.title()), false);
        return true;
    }

    public static void switchSchool(MagicData d, School school) {
        var lost = d.lost().awakened();
        int manaPoints = d.stat(Stat.ETHERNANO);
        d.rebind(school);
        d.retainManaPoints(manaPoints);
        var kit = MagicKits.active().schools().get(school.id);
        d.setLoadout(new MagicData.Loadout(kit.starterMoves(), java.util.List.of(), java.util.List.of()));
        d.setCollection(MagicData.Collection.EMPTY);
        d.setForms(MagicData.Forms.EMPTY);
        d.setLost(lost);
        d.clampMana();
    }

    public static void respond(ServerPlayer p, String action, String id, int revision) {
        var d = PlayerStore.INSTANCE.magic(p);
        var offer = d.lost();
        if (revision != d.revision || !offer.offer().equals(id) || !offer.pending(p.server.overworld().getGameTime())) {
            ModNetwork.sync(p);
            return;
        }
        var school = School.find(id);
        if (rules(school) == null) return;
        switch (action) {
            case "lost_review" -> confirming.put(p, offer);
            case "lost_decline" -> {
                confirming.remove(p);
                d.setLost(offer.dismiss(true));
                d.revision++;
            }
            case "lost_accept" -> {
                if (confirming.remove(p) != offer) return;
                PracticeArena.leave(p);
                PowerUps.stop(p, false);
                Casting.clear(p);
                MagicData.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, d).result().ifPresent(tag ->
                        undo.put(p.getUUID(), new Snapshot(tag, p.server.overworld().getGameTime() + UNDO_TICKS)));
                switchSchool(d, school);
                Power.syncAttributes(p);
                ModNetwork.broadcastRank(p, true);
                p.server.getPlayerList().broadcastSystemMessage(
                        Component.translatable("lost.arcaneguilds.awakened", p.getDisplayName(), school.title()), false);
                com.arcaneguilds.core.launch.Firsts.claim(p, "lost_magic", "mage to awaken Lost Magic");
                com.arcaneguilds.core.launch.Firsts.claim(p, "lost_" + id.replaceAll("[^A-Za-z0-9_]", "_"),
                        school.title().getString());
                LostSources.onAccepted(p, offer);
            }
            default -> { return; }
        }
        ModNetwork.sync(p);
    }

    public static boolean undo(ServerPlayer p) {
        var snap = undo.remove(p.getUUID());
        if (snap == null || p.server.overworld().getGameTime() > snap.until()) return false;
        var restored = MagicData.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, snap.data()).result().orElse(null);
        if (restored == null) return false;
        PowerUps.stop(p, false);
        var previous = PlayerStore.INSTANCE.magic(p).lost();
        restored.setLost(restored.lost().withPowerUp(restored.lost().equippedPowerup(),
                Math.max(previous.powerupReady(), restored.lost().powerupReady())));
        Casting.clear(p);
        PlayerStore.INSTANCE.setMagic(p, restored);
        restored.revision++;
        Power.syncAttributes(p);
        ModNetwork.claim(p);
        ModNetwork.sync(p);
        ModNetwork.broadcastRank(p, false);
        return true;
    }

    public static boolean clearOffer(ServerPlayer p) {
        var d = PlayerStore.INSTANCE.magic(p);
        if (d.lost().offer().isEmpty()) return false;
        confirming.remove(p);
        d.setLost(d.lost().dismiss(false));
        d.revision++;
        ModNetwork.sync(p);
        return true;
    }

    public static void writeCard(ServerPlayer p, MagicData d, CompoundTag t) {
        var l = d.lost();
        if (!l.pending(p.server.overworld().getGameTime())) return;
        t.putString("lost_offer", l.offer());
        t.putLong("lost_expires", l.offerExpires());
        t.putBoolean("lost_confirm", confirming.get(p) == l);
        // Step 3.2 (Evan picked 3.1 rec 1): the card previews what the player would switch to.
        var school = School.find(l.offer());
        var kit = school == null ? null : MagicKits.active().schools().get(school.id);
        var rules = rules(school);
        if (kit != null) {
            t.putString("lost_role", kit.role().id());
            var moves = new net.minecraft.nbt.ListTag();
            for (String m : kit.starterMoves()) moves.add(net.minecraft.nbt.StringTag.valueOf(m));
            t.put("lost_moves", moves);
        }
        if (rules != null) t.putString("lost_element", rules.element());
    }
}
