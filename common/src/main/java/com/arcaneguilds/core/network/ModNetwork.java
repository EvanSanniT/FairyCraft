package com.arcaneguilds.core.network;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.config.ServerSettings;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.*;
import com.arcaneguilds.magic.balance.BalanceReport;
import com.arcaneguilds.magic.balance.PowerScore;
import com.arcaneguilds.magic.client.ClientPayloads;
import com.arcaneguilds.magic.kit.KitCatalog;
import com.arcaneguilds.magic.kit.MoveDef;

import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;

import io.netty.buffer.ByteBuf;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class ModNetwork {
    private ModNetwork() {}

    private static final java.util.Map<ServerPlayer, Long> receipts = new java.util.WeakHashMap<>();
    /** How many menu requests a player has left: {@value #BURST} at once, and {@value #A_SECOND} more every second. */
    private static final java.util.Map<ServerPlayer, double[]> allowance = new java.util.WeakHashMap<>();
    private static final double BURST = 40, A_SECOND = 20;

    /** Whether this request may be dealt with. Nobody clicks this fast; a program that floods the server is ignored. */
    static boolean allowed(ServerPlayer p, long nanos) {
        double[] a = allowance.computeIfAbsent(p, k -> new double[]{BURST, nanos});
        a[0] = Math.min(BURST, a[0] + (nanos - a[1]) / 1e9 * A_SECOND);
        a[1] = nanos;
        if (a[0] < 1) return false;
        a[0]--;
        return true;
    }

    public record Intent(String action, String school, int revision, long sequence)
            implements CustomPacketPayload {
        /** Longest intent action name and payload (a whole loadout of move ids fits). */
        public static final int MAX_ACTION = 32, MAX_PAYLOAD = 1024;
        static final Type<Intent> TYPE = new Type<>(ArcaneGuilds.id("ledger_intent"));
        static final StreamCodec<ByteBuf, Intent> CODEC =
                StreamCodec.composite(
                        // Evan's crash (Dec 11): "practice_loadout" and "form_loadout_set" are 16 characters and a
                        // loadout's move ids run past 64, so the old 12/64 limits crashed the client on send.
                        ByteBufCodecs.stringUtf8(MAX_ACTION),
                        Intent::action,
                        ByteBufCodecs.stringUtf8(MAX_PAYLOAD),
                        Intent::school,
                        ByteBufCodecs.VAR_INT,
                        Intent::revision,
                        ByteBufCodecs.VAR_LONG,
                        Intent::sequence,
                        Intent::new);

        public Type<Intent> type() {
            return TYPE;
        }
    }

    public record State(CompoundTag tag) implements CustomPacketPayload {
        static final Type<State> TYPE = new Type<>(ArcaneGuilds.id("ledger_state"));
        static final StreamCodec<ByteBuf, State> CODEC =
                ByteBufCodecs.COMPOUND_TAG.map(State::new, State::tag);

        public Type<State> type() {
            return TYPE;
        }
    }

    public record Effect(CompoundTag tag) implements CustomPacketPayload {
        public static final Type<Effect> TYPE = new Type<>(ArcaneGuilds.id("cast_effect"));
        static final StreamCodec<ByteBuf, Effect> CODEC =
                ByteBufCodecs.COMPOUND_TAG.map(Effect::new, Effect::tag);

        public Type<Effect> type() {
            return TYPE;
        }
    }

    public record Catalog(CompoundTag tag) implements CustomPacketPayload {
        public static final Type<Catalog> TYPE = new Type<>(ArcaneGuilds.id("magic_catalog"));
        // The full post-3.10 magic catalog exceeds the ordinary 2 MiB NBT accounting budget, and step 4.6's
        // pool waves grow it towards the 1 MiB custom payload limit. So the tag travels gzip-compressed
        // (moves repeat the same keys, so it shrinks several times) with its own bounded decode budget.
        static final long DECODE_BUDGET = 32L * 1024 * 1024;
        static final int MAX_WIRE_BYTES = 1024 * 1024 - 4096;
        static final StreamCodec<ByteBuf, Catalog> CODEC = StreamCodec.of(
                (buf, c) -> ByteBufCodecs.byteArray(MAX_WIRE_BYTES).encode(buf, compress(c.tag())),
                buf -> new Catalog(decompress(ByteBufCodecs.byteArray(MAX_WIRE_BYTES).decode(buf))));

        static byte[] compress(CompoundTag tag) {
            var out = new java.io.ByteArrayOutputStream();
            try {
                net.minecraft.nbt.NbtIo.writeCompressed(tag, out);
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            return out.toByteArray();
        }

        static CompoundTag decompress(byte[] bytes) {
            try {
                return net.minecraft.nbt.NbtIo.readCompressed(new java.io.ByteArrayInputStream(bytes),
                        net.minecraft.nbt.NbtAccounter.create(DECODE_BUDGET));
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        }

        public Type<Catalog> type() {
            return TYPE;
        }
    }

    private static volatile net.minecraft.server.MinecraftServer activeServer;

    public static void register() {
        Handshake.register();
        dev.architectury.event.events.common.LifecycleEvent.SERVER_STARTING.register(s -> activeServer = s);
        dev.architectury.event.events.common.LifecycleEvent.SERVER_STOPPED.register(s -> activeServer = null);
        MagicKits.setOnReload(() -> {
            var s = activeServer;
            if (s != null) {
                com.arcaneguilds.magic.progress.Stats.recomputeAll(s);
                com.arcaneguilds.magic.Power.syncAll(s);
                broadcastCatalog(s);
                for (ServerPlayer player : s.getPlayerList().getPlayers()) sync(player);
            }
        });
        if (Platform.getEnvironment() == Env.CLIENT) {
            NetworkManager.registerReceiver(
                    NetworkManager.s2c(),
                    State.TYPE,
                    State.CODEC,
                    (m, c) -> c.queue(() -> ClientPayloads.sync(m.tag)));
            NetworkManager.registerReceiver(
                    NetworkManager.s2c(),
                    Effect.TYPE,
                    Effect.CODEC,
                    (m, c) -> c.queue(() -> ClientPayloads.effect(m.tag)));
            NetworkManager.registerReceiver(
                    NetworkManager.s2c(),
                    Catalog.TYPE,
                    Catalog.CODEC,
                    (m, c) -> c.queue(() -> ClientPayloads.catalog(m.tag)));
        } else {
            NetworkManager.registerS2CPayloadType(State.TYPE, State.CODEC);
            NetworkManager.registerS2CPayloadType(Effect.TYPE, Effect.CODEC);
            NetworkManager.registerS2CPayloadType(Catalog.TYPE, Catalog.CODEC);
        }
        NetworkManager.registerReceiver(
                NetworkManager.c2s(),
                Intent.TYPE,
                Intent.CODEC,
                (m, c) ->
                        c.queue(
                                () -> {
                                    if (!(c.getPlayer() instanceof ServerPlayer p)) return;
                                    if (m.sequence <= receipts.getOrDefault(p, 0L)) return;
                                    receipts.put(p, m.sequence);
                                    if (!m.action.equals("charge_stop") && !allowed(p, System.nanoTime())) return;
                                    var d = PlayerStore.INSTANCE.magic(p);
                                    switch (m.action) {
                                        case "powerup_toggle", "powerup_equip" -> {
                                            if (m.revision != d.revision) send(p, false, true);
                                            // Step 4.2 (Evan, Dec 18): H is the transformation key. A school with a
                                            // power-up of its own (Dragon Force, dual modes...) toggles it; any other
                                            // school transforms into (or leaves) its equipped transformation.
                                            else if (m.action.equals("powerup_toggle")) {
                                                if (com.arcaneguilds.magic.PowerUps.hasOwn(p, d)) com.arcaneguilds.magic.PowerUps.toggle(p);
                                                else com.arcaneguilds.magic.Casting.input(p, "transform_key");
                                            }
                                            else com.arcaneguilds.magic.PowerUps.equip(p, m.school);
                                        }
                                        case "armour_equip", "armour_buy" -> {
                                            if (m.revision == d.revision)
                                                com.arcaneguilds.magic.Armour.intent(p, m.action, m.school);
                                        }
                                        case "stat_add" -> {
                                            var stat = java.util.Arrays.stream(com.arcaneguilds.magic.progress.Stat.values())
                                                    .filter(st -> st.name().equals(m.school)).findFirst().orElse(null);
                                            com.arcaneguilds.magic.progress.Stats.spend(p, stat);
                                        }
                                        // Step 4.3: the Quest Book asks for its pages; a node click picks the HUD's quest.
                                        case "guide_goals" -> com.arcaneguilds.core.guide.Goals.open(p);
                                        case "atlas_refresh" -> com.arcaneguilds.quest.BrightAtlas.send(p, false);
                                        case "quest_book" -> com.arcaneguilds.quest.Quests.openBook(p);
                                        case "spell_picked" -> com.arcaneguilds.quest.Quests.onAction(p, "pick_spell");
                                        case "staff_view" -> com.arcaneguilds.staff.StaffPanel.intent(p, m.school, false);
                                        case "staff_run" -> com.arcaneguilds.staff.StaffPanel.intent(p, m.school, true);
                                        case "quest_take" -> com.arcaneguilds.quest.Quests.take(p, m.school);
                                        case "quest_track" -> com.arcaneguilds.quest.Quests.track(p, m.school);
                                        case "quest_report" -> com.arcaneguilds.quest.Quests.reportField(p, m.school);
                                        case "quest_continue" -> com.arcaneguilds.quest.Quests.continueField(p, m.school);
                                        case "rematch_start" -> com.arcaneguilds.quest.BossRematches.handleIntent(p, m.school);
                                        case "pandemonium" -> com.arcaneguilds.quest.Pandemonium.act(p, m.school);
                                        case "sky_labyrinth" -> com.arcaneguilds.quest.SkyLabyrinth.act(p, m.school);
                                        case "council_board" -> com.arcaneguilds.quest.GuildBoard.actCouncil(p, m.school);
                                        case "reputation" -> com.arcaneguilds.law.LawPage.act(p, m.school);
                                        case "gems" -> com.arcaneguilds.gem.Gems.act(p, m.school);
                                        case "pet" -> com.arcaneguilds.pet.Pets.act(p, m.school);
                                        case "crate" -> com.arcaneguilds.crate.Crates.act(p, m.school);
                                        case "guild_board" -> com.arcaneguilds.quest.GuildBoard.act(p, m.school);
                                        case "charge_start" -> {
                                            com.arcaneguilds.quest.Quests.onAction(p, "charge_mana");  // Part 10 tutorial
                                            com.arcaneguilds.magic.ManaCharge.start(p);
                                        }
                                        case "charge_stop" -> com.arcaneguilds.magic.ManaCharge.stop(p);
                                        case "prestige_up" -> com.arcaneguilds.magic.progress.Progression.prestigeUp(p);
                                        case "lost_review", "lost_accept", "lost_decline" ->
                                                com.arcaneguilds.magic.LostMagic.respond(p, m.action, m.school, m.revision);
                                        case "bind" -> {
                                            if (!ServerSettings.schoolEnabled(School.find(m.school))) {
                                                p.displayClientMessage(Component.literal(
                                                        "That magic is turned off on this server."), true);
                                                send(p, false, true);
                                            } else if (!bindSchool(p, School.find(m.school), m.revision))
                                                send(p, false, true);
                                        }
                                        case "try" -> {
                                            if (School.find(m.school) != null && !School.find(m.school).lostMagic
                                                    && ServerSettings.schoolEnabled(School.find(m.school)))
                                                PracticeArena.enter(p, School.find(m.school));
                                            else p.displayClientMessage(Component.literal(
                                                    "That magic is turned off on this server."), true);
                                        }
                                        case "leave_try" -> PracticeArena.leave(p);
                                        case "state" -> send(p, false, true);
                                        case "claim" -> claim(p);
                                        case "loadout_set", "preset_save", "preset_load", "form_loadout_set" -> loadoutIntent(p, m.action, m.school);
                                        case "practice_loadout" -> {
                                            // "<item id>|<move ids>" tries an item's bar.
                                            int bar = m.school.indexOf('|');
                                            var ids = java.util.Arrays.stream(m.school.substring(bar + 1).split(","))
                                                    .map(String::trim).filter(x -> !x.isEmpty()).toList();
                                            PracticeArena.enterLoadout(p, bar < 0 ? "" : m.school.substring(0, bar), ids);
                                        }
                                        case "hold_form" -> {
                                            // Step 4.2: which transformation H takes (a partial form or the full form).
                                            if (com.arcaneguilds.magic.Casting.hasForm(p))
                                                p.displayClientMessage(Component.literal(
                                                        "Leave your transformation before picking another."), true);
                                            else com.arcaneguilds.magic.FormSlots.pickHold(
                                                    com.arcaneguilds.magic.MagicKits.active(), d, m.school);
                                            send(p, false, true);
                                        }
                                        case "equip_form" -> {
                                            // Step 2.5: one transformation equipped at a time; swap only while not transformed.
                                            if (com.arcaneguilds.magic.Casting.hasForm(p))
                                                p.displayClientMessage(Component.literal(
                                                        "Leave your transformation before equipping another."), true);
                                            else com.arcaneguilds.magic.FormSlots.equip(
                                                    com.arcaneguilds.magic.MagicKits.active(), d, m.school);
                                            send(p, false, true);
                                        }
                                        case "unison" -> {
                                            if (m.revision == d.revision) UnisonRaids.press(p);
                                        }
                                        case "gear_show" -> {              // Evan (Dec 20): show armour on the body
                                            try {
                                                var gs = com.arcaneguilds.magic.kit.ArmourCatalog.Slot.valueOf(m.school.toUpperCase(java.util.Locale.ROOT));
                                                com.arcaneguilds.magic.gear.GearSlots.toggleShown(p, gs);
                                                send(p, false, false);
                                            } catch (IllegalArgumentException ignored) {}
                                        }
                                        case "exceed_toggle" -> {
                                            if (m.revision == d.revision) {
                                                d.setLost(d.lost().withHideExceed(!d.lost().hideExceed()));
                                                send(p, false, false);
                                                broadcastRank(p, false);
                                            }
                                        }
                                        case "wardrobe_equip" -> {
                                            if (com.arcaneguilds.magic.cosmetic.Wardrobe.equip(p, m.school)) {
                                                send(p, false, false);
                                            }
                                        }
                                        case "exceed_look" -> com.arcaneguilds.magic.cosmetic.ExceedLooks.set(p, m.school);
                                        case "look_hide" -> com.arcaneguilds.magic.cosmetic.Wardrobe.toggleHidden(p, m.school);
                                        case "mark_place" -> com.arcaneguilds.magic.cosmetic.Wardrobe.placeMark(p, m.school);
                                        case "mark_draw" -> com.arcaneguilds.magic.cosmetic.GuildMark.save(p, m.school);
                                        case "spirit_call" -> {           // step 4.8b
                                            if (m.revision == d.revision) {
                                                com.arcaneguilds.magic.SpiritCompanions.toggle(p);
                                                send(p, false, false);
                                            }
                                        }
                                        case "armour_up" -> com.arcaneguilds.magic.ArmourUpgrades.upgrade(p, m.school);
                                        case "armour_power" -> com.arcaneguilds.magic.ArmourUpgrades.pick(p, m.school);
                                        case "item_upgrade" -> com.arcaneguilds.magic.ItemUpgrades.upgrade(p, m.school);
                                        case "item_carry" -> {
                                            // "<place 0-3>|<item id>"
                                            if (m.school.length() > 2 && m.school.charAt(1) == '|')
                                                com.arcaneguilds.magic.HolderItems.carry(p, m.school.charAt(0) - '0', m.school.substring(2));
                                        }
                                        case "item_buy" -> com.arcaneguilds.land.HolderShop.buy(p, m.school);
                                        case "item_lean" -> com.arcaneguilds.magic.ItemUpgrades.lean(p, m.school);
                                        case "spirit_pick" -> {
                                            if (m.revision == d.revision) {
                                                int slot = "1".equals(m.school) ? 1 : 0;
                                                com.arcaneguilds.magic.SpiritCompanions.cycle(p, slot);
                                                send(p, false, false);
                                            }
                                        }
                                        case "aura_toggle" -> {
                                            if (m.revision == d.revision) {
                                                com.arcaneguilds.magic.SecondOrigin.toggleAura(p);
                                                send(p, false, false);
                                            }
                                        }
                                        case "break_free" -> Casting.breakFreePress(p);
                                        case "vehicle_cannon", "vehicle_boost" -> {
                                            if (p.getVehicle() instanceof com.arcaneguilds.world.edolas.vehicle.LacrimaVehicle vehicle) {
                                                if (m.action.equals("vehicle_cannon")) vehicle.fireCannon(p);
                                                else vehicle.boost(p);
                                            }
                                        }
                                        case "start", "start1", "start2", "start3", "start4",
                                                "release", "release1", "release2", "release3", "release4",
                                                "cancel", "exit", "item", "item_back", "travel", "exceed_tap", "exceed_rush", "weapon_swing", "weapon_art", "weapon_ammo" -> {
                                            if (m.revision == d.revision)
                                                Casting.input(p, m.action);
                                        }
                                        case "dodge", "dodge1", "dodge2", "dodge_pick" -> {
                                            if (m.revision == d.revision)
                                                Casting.input(p, m.action, m.school);
                                        }
                                    }
                                }));
    }

    /**
     * Step 2.6: {@code loadout_set} (comma-separated move ids), {@code preset_save} / {@code preset_load}
     * ("0".."2"). Moves change only at the guild hall (a Loadout Lacrima for now). Public for GameTests.
     */
    public static boolean loadoutIntent(ServerPlayer p, String action, String payload) {
        var d = PlayerStore.INSTANCE.magic(p);
        var catalog = com.arcaneguilds.magic.MagicKits.active();
        boolean ok;
        if (!com.arcaneguilds.magic.LoadoutRules.canSwap(p)) {
            p.displayClientMessage(Component.literal(
                    "Visit a Loadout Lacrima at your guild hall to change moves."), true);
            ok = false;
        } else if (action.equals("form_loadout_set")) {
            // Step 2.9: "<form move id>|<move ids, comma-separated>" saves that form's own loadout.
            int bar = payload.indexOf('|');
            String key = bar < 0 ? payload : payload.substring(0, bar);
            var form = catalog.move(key);
            var ids = bar < 0 ? java.util.List.<String>of() : java.util.Arrays.stream(payload.substring(bar + 1).split(","))
                    .map(String::trim).filter(x -> !x.isEmpty()).toList();
            // Step 2.14: the same intent saves an Arsenal item's own loadout ("<entry id>|<move ids>").
            var item = form == null ? com.arcaneguilds.magic.ItemKits.item(catalog, d, key) : null;
            if (item != null) {
                String why = com.arcaneguilds.magic.ItemKits.problem(catalog, d, item, ids);
                ok = why == null;
                if (!ok) p.displayClientMessage(Component.literal(why), true);
                else {
                    com.arcaneguilds.magic.ItemKits.set(catalog, d, item, ids);
                    p.displayClientMessage(Component.literal(item.title() + " loadout saved."), true);
                }
                send(p, false, true);
                return ok;
            }
            String why = com.arcaneguilds.magic.LoadoutRules.formProblem(catalog, d, form, ids);
            ok = why == null;
            if (!ok) p.displayClientMessage(Component.literal(why), true);
            else {
                Casting.clear(p);
                com.arcaneguilds.magic.LoadoutRules.setForm(catalog, d, form, ids);
                p.displayClientMessage(Component.literal(form.title() + " loadout saved."), true);
            }
        } else if (action.equals("loadout_set")) {
            var ids = java.util.Arrays.stream(payload.split(","))
                    .map(String::trim).filter(x -> !x.isEmpty()).toList();
            String why = com.arcaneguilds.magic.LoadoutRules.problem(catalog, d, ids);
            ok = why == null;
            if (!ok) p.displayClientMessage(Component.literal(why), true);
            else {
                Casting.clear(p);
                com.arcaneguilds.magic.LoadoutRules.set(catalog, d, ids);
                p.displayClientMessage(Component.literal("Loadout saved."), true);
            }
        } else {
            int index = payload.length() == 1 ? payload.charAt(0) - '0' : -1;
            boolean save = action.equals("preset_save");
            ok = save ? com.arcaneguilds.magic.LoadoutRules.savePreset(catalog, d, index)
                    : com.arcaneguilds.magic.LoadoutRules.loadPreset(catalog, d, index);
            if (ok && !save) Casting.clear(p);
            p.displayClientMessage(Component.literal(ok
                    ? (save ? "Preset saved." : "Preset loaded.")
                    : "That preset can't be used."), true);
        }
        send(p, false, true);
        return ok;
    }

    /** Signs the Ledger: binds an unbound player to {@code school}. A first-ever pick also starts the tutorial. */
    public static boolean bindSchool(ServerPlayer p, School school, int revision) {
        if (p.isSpectator() || !p.isAlive()) return false;
        var d = PlayerStore.INSTANCE.magic(p);
        boolean first = d.revision == 0;     // a staff reset or a Lost Magic leaves a higher revision
        if (!d.bind(school, revision)) return false;
        PracticeArena.leave(p);
        com.arcaneguilds.magic.Power.syncAttributes(p);
        claim(p);
        broadcastRank(p, false);
        if (first) {
            com.arcaneguilds.quest.Quests.welcome(p);
            com.arcaneguilds.world.edolas.vehicle.StarterBike.grant(p);
        }
        return true;
    }

    public static void claim(ServerPlayer p) {
        var d = PlayerStore.INSTANCE.magic(p);
        com.arcaneguilds.magic.Power.syncAttributes(p);
        if (d.hasChosen())
            for (int i = 0; i < d.school.foci().size(); i++) {
                if ((d.pending & (1 << i)) == 0 || p.getInventory().getFreeSlot() < 0) continue;
                var stack = new ItemStack(ModRegistry.FOCI.get(d.school.foci().get(i)).get());
                var tag = new CompoundTag();
                tag.putUUID("owner", p.getUUID());
                tag.putInt("revision", d.revision);
                stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
                if (p.getInventory().add(stack)) d.pending &= ~(1 << i);
            }
        sync(p);
    }

    /**
     * Holder moves need one of their bound items. Hand-held foci must be in the main hand; keys
     * (Celestial Spirit) work from anywhere in the player's inventory.
     */
    public static void sendCatalog(ServerPlayer p) {
        if (p.connection == null || !NetworkManager.canPlayerReceive(p, Catalog.TYPE)) return;
        NetworkManager.sendToPlayer(p, raidCatalogPacket());
    }

    private static Catalog raidCatalogPacket() {
        var tag = com.arcaneguilds.magic.kit.KitCatalogNbt.write(
                MagicKits.active(), MagicKits.power(), MagicKits.progression(), MagicKits.stats());
        UnisonRaids.writeCatalog(tag);
        return new Catalog(tag);
    }

    public static void broadcastCatalog(net.minecraft.server.MinecraftServer server) {
        var packet = raidCatalogPacket();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.connection != null && NetworkManager.canPlayerReceive(p, Catalog.TYPE))
                NetworkManager.sendToPlayer(p, packet);
        }
    }

    public static boolean owns(ServerPlayer p, com.arcaneguilds.magic.kit.MoveDef def) {
        if (def == null) return false;
        java.util.List<String> items = def.requiresItems();
        if (items.isEmpty()) return true;
        if (def.behavior().flag("step49", false)) {
            var mage = Casting.state(p);
            return def.school().equals(mage.schoolId()) && items.contains(def.form())
                    && def.form().equals(Casting.drawnItem(p)) && mage.collection().arsenal().contains(def.form());
        }
        int rev = Casting.state(p).revision;
        boolean practicing = PracticeArena.active(p);
        if (def.inventoryFocus()) {
            String keyPrefix = "arcaneguilds:celestial_key_";
            if (items.stream().anyMatch(id -> id.startsWith(keyPrefix))) {
                if (matchesFocus(p, p.getMainHandItem(), items, rev, practicing)
                        || matchesFocus(p, p.getOffhandItem(), items, rev, practicing)) return true;
                items = items.stream().filter(id -> id.startsWith(keyPrefix)
                        && Casting.drawnItem(p).equals("arcaneguilds:key_" + id.substring(keyPrefix.length()))).toList();
                if (items.isEmpty()) return false;
            }
            var inv = p.getInventory();
            for (int slot = 0; slot < inv.getContainerSize(); slot++)
                if (matchesFocus(p, inv.getItem(slot), items, rev, practicing)) return true;
            return false;
        }
        return matchesFocus(p, p.getMainHandItem(), items, rev, practicing);
    }

    private static boolean matchesFocus(
            ServerPlayer p, ItemStack stack, java.util.List<String> items, int revision, boolean practicing) {
        if (stack.isEmpty()) return false;
        for (String id : items) {
            var focus = ModRegistry.FOCI.get(id.substring(id.indexOf(':') + 1));
            if (focus == null || !stack.is(focus.get())) continue;
            var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            if (tag.hasUUID("owner")
                    && p.getUUID().equals(tag.getUUID("owner"))
                    && tag.getInt("revision") == revision
                    && tag.getBoolean(PracticeArena.PRACTICE_ITEM_TAG) == practicing)
                return true;
        }
        return false;
    }

    public static void recover(ServerPlayer p) {
        var d = PlayerStore.INSTANCE.magic(p);
        if (d.focusMask() == 0 || com.arcaneguilds.magic.HolderItems.linked(MagicKits.active(), d)) return;
        d.revision++;
        d.pending = d.focusMask();
        claim(p);
    }

    public static void sync(ServerPlayer p) {
        send(p, false, false);
    }

    /**
     * Only the Mana bar moved. Mana comes back every second and forms drain it twice a second, so this never carries
     * the mage's spells and items along: working those out each time froze the server (playtest 0.9.7).
     */
    public static void syncMana(ServerPlayer p) {
        if (p == null || p.connection == null || !NetworkManager.canPlayerReceive(p, Effect.TYPE)) return;
        var d = Casting.state(p);
        var t = new CompoundTag();
        t.putString("phase", "mana");
        t.putFloat("mana", d.mana());
        t.putFloat("max", d.maxMana());
        NetworkManager.sendToPlayer(p, new Effect(t));
    }

    /** What a mage's spells, forms and items look like in the K menu, and everything it was worked out from. */
    private record Kit(KitCatalog catalog, MagicData data, String school, int level, int prestige, Object forms,
                       Object loadout, Object collection, boolean dev, CompoundTag tag) {
        boolean fits(KitCatalog c, MagicData d, boolean devMode) {
            return catalog == c && data == d && school.equals(d.schoolId()) && level == d.level()
                    && prestige == d.prestige() && forms == d.forms() && loadout == d.loadout()
                    && collection == d.collection() && dev == devMode;
        }
    }

    private static final java.util.Map<ServerPlayer, Kit> KITS = new java.util.WeakHashMap<>();

    /** The mage's kit, worked out again only when their magic, level, loadouts or items changed. Never edit it. */
    public static CompoundTag kitTag(ServerPlayer p, KitCatalog catalog, MagicData d, boolean devMode) {
        var kit = KITS.get(p);
        if (kit == null || !kit.fits(catalog, d, devMode)) {
            kit = new Kit(catalog, d, d.schoolId(), d.level(), d.prestige(), d.forms(), d.loadout(), d.collection(),
                    devMode, buildKit(catalog, d, devMode));
            KITS.put(p, kit);
        }
        return kit.tag;
    }

    public static void openChoiceScreen(ServerPlayer p) {
        send(p, true, false);
    }

    private static volatile java.util.function.BiConsumer<ServerPlayer, CompoundTag> rankSinkForTest;

    public static void setRankSinkForTest(java.util.function.BiConsumer<ServerPlayer, CompoundTag> sink) {
        rankSinkForTest = sink;
    }

    public static void sendRankTo(ServerPlayer viewer, ServerPlayer target) {
        if (viewer == null || target == null) return;
        CompoundTag tag = rankTag(target, false);
        var sink = rankSinkForTest;
        if (sink != null) sink.accept(viewer, tag);
        if (viewer.connection == null || !NetworkManager.canPlayerReceive(viewer, Effect.TYPE)) return;
        NetworkManager.sendToPlayer(viewer, new Effect(tag));
    }

    public static void broadcastRank(ServerPlayer target, boolean pop) {
        if (target == null || target.server == null) return;
        CompoundTag tag = rankTag(target, pop);
        var sink = rankSinkForTest;
        var packet = new Effect(tag);
        for (ServerPlayer viewer : target.serverLevel().players()) {
            if (sink != null) sink.accept(viewer, tag);
            if (viewer.connection != null && NetworkManager.canPlayerReceive(viewer, Effect.TYPE)) {
                NetworkManager.sendToPlayer(viewer, packet);
            }
        }
    }

    private static volatile java.util.function.BiConsumer<ServerPlayer, CompoundTag> effectSinkForTest;

    public static void setEffectSinkForTest(java.util.function.BiConsumer<ServerPlayer, CompoundTag> sink) {
        effectSinkForTest = sink;
    }

    /** Sends one effect tag (it carries its own "phase") to this player only. */
    public static void sendEffect(ServerPlayer p, CompoundTag t) {
        if (p == null || t == null) return;
        var sink = effectSinkForTest;
        if (sink != null) sink.accept(p, t);
        if (p.connection == null || !NetworkManager.canPlayerReceive(p, Effect.TYPE)) return;
        NetworkManager.sendToPlayer(p, new Effect(t));
    }

    /** Broadcasts an effect tag to every player within 64 blocks of {@code at}. */
    public static void broadcastEffect(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 at,
                                       CompoundTag t) {
        if (level == null || at == null || t == null) return;
        var sink = effectSinkForTest;
        for (var viewer : level.players()) {
            if (viewer.distanceToSqr(at) > 64 * 64) continue;
            if (sink != null) sink.accept(viewer, t);
            if (viewer.connection == null || !NetworkManager.canPlayerReceive(viewer, Effect.TYPE)) continue;
            NetworkManager.sendToPlayer(viewer, new Effect(t.copy()));
        }
    }

    /**
     * Step 2.18: tells everyone near which movement form a mage holds ("" when none), so other players see
     * Animal Soul: Bird's feathered wings.
     */
    public static void broadcastTravel(net.minecraft.world.entity.Entity p, String kind) {
        var t = new CompoundTag();
        t.putString("phase", "travel");
        t.putInt("owner", p.getId());
        t.putString("kind", kind == null ? "" : kind);
        for (var viewer : ((net.minecraft.server.level.ServerLevel) p.level()).players()) {
            if (viewer.connection == null || viewer.distanceToSqr(p) > 64 * 64
                    || !NetworkManager.canPlayerReceive(viewer, Effect.TYPE)) continue;
            NetworkManager.sendToPlayer(viewer, new Effect(t.copy()));
        }
    }

    /** Step 2.19: a tap movement form ({@code kind} = blink or bolt) went from {@code from} to {@code to}. */
    public static void broadcastTravelTap(net.minecraft.world.entity.Entity p, String kind, net.minecraft.world.phys.Vec3 from,
                                          net.minecraft.world.phys.Vec3 to) {
        var t = new CompoundTag();
        t.putString("phase", "travel_tap");
        t.putInt("owner", p.getId());
        t.putString("kind", kind);
        t.putDouble("fx", from.x);
        t.putDouble("fy", from.y);
        t.putDouble("fz", from.z);
        t.putDouble("tx", to.x);
        t.putDouble("ty", to.y);
        t.putDouble("tz", to.z);
        for (var viewer : ((net.minecraft.server.level.ServerLevel) p.level()).players()) {
            if (viewer.connection == null || viewer.distanceToSqr(p) > 64 * 64
                    || !NetworkManager.canPlayerReceive(viewer, Effect.TYPE)) continue;
            NetworkManager.sendToPlayer(viewer, new Effect(t.copy()));
        }
    }

    public static void sendDummyDps(ServerPlayer owner, int dummyEntityId, double dps5s, float lastHit) {
        if (owner == null || owner.connection == null
                || !NetworkManager.canPlayerReceive(owner, Effect.TYPE)) return;
        var t = new CompoundTag();
        t.putString("phase", "dummy_dps");
        t.putInt("owner", dummyEntityId);
        t.putDouble("dps", dps5s);
        t.putFloat("last_hit", lastHit);
        NetworkManager.sendToPlayer(owner, new Effect(t));
    }

    private static CompoundTag rankTag(ServerPlayer target, boolean pop) {
        var d = PlayerStore.INSTANCE.magic(target);
        var t = new CompoundTag();
        t.putString("phase", "rank_sync");
        t.putInt("owner", target.getId());
        t.putBoolean("chosen", d.hasChosen());
        t.putInt("level", d.level());
        t.putInt("rank", d.rank().ordinal());
        t.putInt("prestige", d.prestige());
        t.putBoolean("pop", pop);
        t.putInt("stars", com.arcaneguilds.law.Law.stars(target));
        t.putBoolean("guild_master", com.arcaneguilds.law.Law.master(target));
        t.putInt("council", com.arcaneguilds.law.CouncilSeats.sign(target));
        t.putBoolean("champion", com.arcaneguilds.land.DuelChampions.is(target));
        // Step 3.2 (3.1 rec 2): Lost Magic mages wear a gold-trimmed seal.
        t.putBoolean("lost", d.school != null && d.school.lostMagic);
        // Evan (Dec 13): prestiged mages shed their element's motes; viewers need the school to draw them.
        t.putString("school", d.hasChosen() ? d.schoolId() : "");
        t.putBoolean("hide_exceed", d.lost().hideExceed());
        com.arcaneguilds.magic.cosmetic.ExceedLooks.writeState(target, com.arcaneguilds.magic.Exceeds.forSchool(t.getString("school")), t);
        // Dec 20: the cosmetic column is what viewers draw on this player's body (head, chest, legs, feet).
        var looks = new net.minecraft.nbt.ListTag();
        for (var slot : com.arcaneguilds.magic.kit.ArmourCatalog.Slot.values()) {
            var stack = com.arcaneguilds.magic.gear.GearSlots.look(target, slot);
            looks.add(stack.isEmpty() ? new CompoundTag() : stack.save(target.registryAccess()));
        }
        t.put("cosmetics", looks);
        com.arcaneguilds.magic.cosmetic.Wardrobe.writeRank(target, t);
        t.put("pet", com.arcaneguilds.pet.Pets.shown(target));
        t.putBoolean("wayfarer", com.arcaneguilds.gem.Wayfarer.lit(target) && !target.isInvisible());
        t.putString("requip", com.arcaneguilds.magic.Armour.look(target));
        var item = com.arcaneguilds.magic.ItemKits.item(MagicKits.active(), d, Casting.drawnItem(target));
        if (item != null) t.putString("held", item.id());   // what viewers draw in this player's hand
        return t;
    }

    private static net.minecraft.nbt.ListTag ids(java.util.List<String> list) {
        var tag = new net.minecraft.nbt.ListTag();
        for (String id : list) tag.add(net.minecraft.nbt.StringTag.valueOf(id));
        return tag;
    }

    private static String powerTooltip(KitCatalog catalog, MoveDef move, String contextId) {
        var school = catalog.schools().get(move.school());
        var item = school == null ? null : school.arsenal().stream()
                .filter(entry -> BalanceReport.itemMove(move, entry))
                .filter(entry -> entry.id().equals(contextId) || entry.form().equals(contextId)
                        || entry.fullForm().equals(contextId))
                .findFirst().orElse(null);
        if (item == null && school != null) {
            item = school.arsenal().stream().filter(entry -> BalanceReport.itemMove(move, entry)).findFirst().orElse(null);
        }
        return BalanceReport.row(move, school, PowerScore.tier(move, school, item), MagicKits.balanceBands(), catalog.moves()).tooltip();
    }

    private static CompoundTag shallow(CompoundTag from) {
        var out = new CompoundTag();
        for (String key : from.getAllKeys()) out.put(key, from.get(key));
        return out;
    }

    private static CompoundTag buildKit(KitCatalog catalog, MagicData d, boolean devMode) {
        var t = new CompoundTag();
        var formsTag = new CompoundTag();
        var equippedForm = com.arcaneguilds.magic.FormSlots.equipped(catalog, d);
        formsTag.putString("equipped", equippedForm == null ? "" : equippedForm.id());
        formsTag.put("options", ids(com.arcaneguilds.magic.FormSlots.equippable(catalog, d).stream()
                .map(com.arcaneguilds.magic.kit.MoveDef::id).toList()));
        var unlockedTag = new net.minecraft.nbt.ListTag();
        for (String id : d.forms().unlocked()) unlockedTag.add(net.minecraft.nbt.StringTag.valueOf(id));
        formsTag.put("unlocked", unlockedTag);
        var holdPartial = com.arcaneguilds.magic.FormSlots.holdPartial(catalog, d);
        formsTag.putString("hold", holdPartial == null ? com.arcaneguilds.magic.FormSlots.FULL_PICK : holdPartial.id());
        formsTag.put("hold_options", ids(com.arcaneguilds.magic.FormSlots.heldPartials(catalog, d).stream()
                .map(com.arcaneguilds.magic.kit.MoveDef::id).toList()));
        t.put("forms", formsTag);
        // Step 2.6 loadout: what the menu needs (carried, known, presets, slots for the rank, swap allowed here).
        var loadoutTag = new CompoundTag();
        loadoutTag.put("active", ids(com.arcaneguilds.magic.LoadoutRules.active(catalog, d).stream()
                .map(com.arcaneguilds.magic.kit.MoveDef::id).toList()));
        var itemsKnown = com.arcaneguilds.magic.ItemKits.Known.of(catalog, d);
        var known = itemsKnown.moves();
        loadoutTag.put("known", ids(known.stream().map(MoveDef::id).toList()));
        if (devMode) {
            var power = new CompoundTag();
            for (var move : known) power.putString(move.id(), powerTooltip(catalog, move, ""));
            t.put("move_power", power);
        }
        var presetsTag = new net.minecraft.nbt.ListTag();
        for (var preset : d.loadout().presets()) presetsTag.add(ids(preset));
        loadoutTag.put("presets", presetsTag);
        loadoutTag.putInt("slots", com.arcaneguilds.magic.LoadoutRules.slots(d));
        // Step 2.9: each held transformation's own loadout (what casts in it, and what may go in it).
        var formLoadouts = new CompoundTag();
        for (var form : com.arcaneguilds.magic.LoadoutRules.loadoutForms(catalog, d)) {
            var ft = new CompoundTag();
            var choices = com.arcaneguilds.magic.LoadoutRules.formChoices(known, form);
            ft.put("active", ids(com.arcaneguilds.magic.LoadoutRules.activeInForm(catalog, d, form, choices).stream()
                    .map(com.arcaneguilds.magic.kit.MoveDef::id).toList()));
            ft.put("choices", ids(choices.stream().map(MoveDef::id).toList()));
            if (devMode) {
                var power = new CompoundTag();
                for (var move : choices) power.putString(move.id(), powerTooltip(catalog, move, form.id()));
                ft.put("move_power", power);
            }
            formLoadouts.put(form.id(), ft);
        }
        // Step 2.14: each Arsenal item with spells has its own loadout too, in the same map (keyed by entry id).
        for (var item : com.arcaneguilds.magic.ItemKits.items(catalog, d)) {
            var it = new CompoundTag();
            var choices = com.arcaneguilds.magic.ItemKits.choices(itemsKnown, item);
            it.put("active", ids(com.arcaneguilds.magic.ItemKits.active(catalog, d, item, itemsKnown, choices).stream()
                    .map(com.arcaneguilds.magic.kit.MoveDef::id).toList()));
            it.put("choices", ids(choices.stream().map(MoveDef::id).toList()));
            if (devMode) {
                var power = new CompoundTag();
                for (var move : choices) power.putString(move.id(), powerTooltip(catalog, move, item.id()));
                it.put("move_power", power);
            }
            it.putString("title", item.title());
            it.putBoolean("item", true);
            it.putBoolean("soul", item.isSoul());
            if (!item.fullForm().isEmpty()) it.putString("full_form", item.fullForm());
            formLoadouts.put(item.id(), it);
        }
        loadoutTag.put("forms", formLoadouts);
        t.put("loadout", loadoutTag);
        // Step 2.7: uses per known move (mastery stars on the Techniques cards).
        var usesTag = new CompoundTag();
        for (var km : known)
            usesTag.putInt(km.id(), d.collection().uses(km.id()));
        t.put("uses", usesTag);
        var arsenalTag = new CompoundTag();
        arsenalTag.putInt("capacity", com.arcaneguilds.magic.ArsenalRules.capacity(d));
        arsenalTag.put("entries", ids(com.arcaneguilds.magic.ArsenalRules.shelf(catalog, d).stream()
                .map(com.arcaneguilds.magic.kit.ArsenalEntry::id).toList()));
        t.put("arsenal", arsenalTag);
        return t;
    }

    private static void send(ServerPlayer p, boolean open, boolean reply) {
        if (p.connection == null || !NetworkManager.canPlayerReceive(p, State.TYPE)) return;
        NetworkManager.sendToPlayer(p, new State(stateTag(p, open, reply)));
    }

    /** Everything the mage's own screen knows about them. */
    public static CompoundTag stateTag(ServerPlayer p, boolean open, boolean reply) {
        var persistent = PlayerStore.INSTANCE.magic(p);
        boolean devMode = persistent.devMode() && p.hasPermissions(2);
        var d = Casting.state(p);
        var t = new CompoundTag();
        t.putString("school", d.schoolId());
        com.arcaneguilds.magic.LostMagic.writeCard(p, d, t);
        com.arcaneguilds.magic.PowerUps.writeState(p, persistent, t);
        t.putBoolean("practice", PracticeArena.active(p));
        // Step 2.14: the Arsenal item in hand ("" for none) and its name, for the HUD.
        var drawn = com.arcaneguilds.magic.ItemKits.item(com.arcaneguilds.magic.MagicKits.active(), d,
                Casting.drawnItem(p));
        t.putString("item", drawn == null ? "" : drawn.id());
        t.putString("item_title", drawn == null ? "" : drawn.title());
        com.arcaneguilds.magic.WeaponArts.sync(p, persistent, t);
        com.arcaneguilds.magic.Armour.sync(p, t);
        com.arcaneguilds.magic.cosmetic.Wardrobe.writeState(p, t);
        com.arcaneguilds.pet.Pets.writeState(p, t);
        com.arcaneguilds.gem.Gems.writeState(p, t);
        com.arcaneguilds.quest.Quests.writeHud(p, t);
        long nowTick = p.server == null ? 0L : p.server.overworld().getGameTime();
        var chain = com.arcaneguilds.magic.ChainTracker.snapshot(p.getUUID(), nowTick);
        t.putInt("chain_count", chain.count());
        t.putLong("chain_until", chain.until());
        var opening = com.arcaneguilds.magic.Openings.snapshot(p.getUUID(), nowTick);
        t.putInt("opening_bonus", opening.percent());
        t.putLong("opening_until", opening.until());
        // Step 2.13: a school try-out (unbound mage) and a bound mage's loadout practice look different on the HUD.
        if (PracticeArena.active(p)) t.putString("practice_kind", PracticeArena.kind(p));
        t.putInt("revision", persistent.revision);
        t.putInt("pending", persistent.pending);
        t.putFloat("mana", d.mana());
        t.putFloat("max", d.maxMana());
        var prog = MagicKits.progression();
        t.putInt("level", persistent.level());
        t.putLong("xp", persistent.xp());
        t.putInt("prestige", persistent.prestige());
        t.putString("rank", persistent.rank().letter);
        t.putFloat("xp_frac", com.arcaneguilds.magic.progress.XpCurve.progressFraction(
                persistent.xp(), persistent.level(), persistent.prestige(), prog));
        // Step 2.17 (Evan's pick 3): XP still needed for the next level and for the next rank, for the K menu.
        int maxLv = prog.maxLevel();
        int curLv = persistent.level();
        long curXp = persistent.xp();
        t.putLong("xp_to_next", curLv >= maxLv ? 0L
                : Math.max(0L, com.arcaneguilds.magic.progress.XpCurve.xpForLevel(curLv + 1, persistent.prestige(), prog) - curXp));
        int rankLv = 0;
        for (int lv = curLv + 1; lv <= maxLv; lv++)
            if (com.arcaneguilds.magic.progress.MageRank.forLevel(lv) != persistent.rank()) {
                rankLv = lv;
                break;
            }
        t.putInt("next_rank_level", rankLv);
        t.putString("next_rank", rankLv == 0 ? "" : com.arcaneguilds.magic.progress.MageRank.forLevel(rankLv).letter);
        t.putLong("xp_to_rank", rankLv == 0 ? 0L
                : Math.max(0L, com.arcaneguilds.magic.progress.XpCurve.xpForLevel(rankLv, persistent.prestige(), prog) - curXp));
        var statsTag = new CompoundTag();
        for (var st : com.arcaneguilds.magic.progress.Stat.values()) {
            statsTag.putInt(st.id, d.stat(st));
        }
        if (!PracticeArena.active(p)) {
            statsTag.putInt("defense", com.arcaneguilds.magic.progress.Stats.pointsWithGear(
                    d.stat(com.arcaneguilds.magic.progress.Stat.DEFENSE), t.getCompound("armour").getInt("defense")));
        }
        t.put("stats", statsTag);
        t.putBoolean("manual_stats", persistent.isManualStats());
        t.putInt("unspent_points", persistent.unspentPoints());
        t.putDouble("health_scale", com.arcaneguilds.magic.progress.Stats.healthScale(persistent));
        t.putLong("jewel", com.arcaneguilds.land.Jewels.balance(p));
        t.putInt("clashes_won", persistent.clashesWon());
        var rec = persistent.records();
        var recTag = new CompoundTag();
        recTag.putFloat("biggest_hit", rec.biggestHit());
        recTag.putFloat("strongest_struggle", rec.strongestStruggle());
        recTag.putInt("most_clashes_minute", rec.mostClashesMinute());
        recTag.putInt("bosses_defeated", rec.bossesDefeated());
        recTag.putInt("highest_level", rec.highestLevel());
        recTag.put("raids", UnisonRaids.discoveryTag(rec));
        t.put("records", recTag);
        t.putLong("unison_ready", persistent.readyAt(UnisonRaids.COOLDOWN_ID));
        var catalog = com.arcaneguilds.magic.MagicKits.active();
        var kit = kitTag(p, catalog, persistent, devMode);
        for (String key : kit.getAllKeys()) t.put(key, kit.get(key));
        // These two also say things that change by themselves, so they get a tag of their own round the shared parts.
        var loadoutTag = shallow(kit.getCompound("loadout"));
        loadoutTag.putBoolean("can_swap", com.arcaneguilds.magic.LoadoutRules.canSwap(p));
        t.put("loadout", loadoutTag);
        var arsenalTag = shallow(kit.getCompound("arsenal"));
        if (com.arcaneguilds.magic.HolderItems.linked(catalog, persistent)) {
            arsenalTag.put("carried", ids(com.arcaneguilds.magic.HolderItems.carried(catalog, persistent).stream()
                    .map(com.arcaneguilds.magic.kit.ArsenalEntry::id).toList()));
            com.arcaneguilds.land.HolderShop.writeState(p, catalog.schools().get(persistent.schoolId()), arsenalTag);
        }
        t.put("arsenal", arsenalTag);
        t.putInt(
                "cooldown",
                (int) Math.clamp(d.ready - p.server.overworld().getGameTime(), 0L, 1000L));
        t.putBoolean("spent", Casting.finisherSpent(p));
        t.putBoolean("pinned", Casting.isPinned(p));
        t.putInt("break_free_cd", Casting.breakFreeCooldown(p));
        // The two spell slots: move id, cost, cooldown left and its full length (for the sweep).
        long time = p.server.overworld().getGameTime();
        var first = Casting.slotDef(p, d, 1);
        // A legacy one-move school fires the same move from both keys: show it once.
        t.putBoolean("either", first != null && first.equals(Casting.slotDef(p, d, 2)));
        t.putBoolean("hands_empty", Casting.handsEmpty(p, d));   // the bar's spells wait for their item
        var heldForm = Casting.heldForm(p);
        t.putString("in_form", heldForm == null ? "" : heldForm.id());
        // Step 2.18: the movement form (V) this magic has, and the one held now, for the HUD and wings.
        // Step 3.12c: Dragon Slayers summon their Exceed companion on B instead.
        var exceed = com.arcaneguilds.magic.Exceeds.forSchool(d.schoolId());
        var exceedActive = com.arcaneguilds.magic.Exceeds.activeExceed(p);
        t.putString("exceed", exceed == null ? "" : exceed.slug());
        t.putString("exceed_name", exceed == null ? "" : com.arcaneguilds.magic.cosmetic.ExceedLooks.name(p, exceed));
        com.arcaneguilds.magic.cosmetic.ExceedLooks.writeState(p, exceed, t);
        t.putString("exceed_tap", exceed == null ? "" : exceed.tapName());
        t.putBoolean("exceed_unlocked", exceed != null && com.arcaneguilds.magic.Exceeds.unlocked(p));
        t.putBoolean("exceed_carrying", exceedActive != null);
        t.putBoolean("mana_charging", com.arcaneguilds.magic.ManaCharge.charging(p));
        t.putBoolean("exceed_hidden", persistent.lost().hideExceed());
        t.putBoolean("second_origin", com.arcaneguilds.magic.SecondOrigin.open(persistent));
        t.putBoolean("aura_hidden", com.arcaneguilds.magic.SecondOrigin.auraHidden(p));
        // Step 4.8b: Celestial companions (slots, picked keys, out or not).
        com.arcaneguilds.magic.ItemUpgrades.writeState(p, t);
        t.putInt("spirit_slots", com.arcaneguilds.magic.SpiritCompanions.slots(persistent));
        t.putBoolean("spirit_out", com.arcaneguilds.magic.SpiritCompanions.wantsOut(p));
        var spiritPicks = new net.minecraft.nbt.ListTag();
        for (String k : com.arcaneguilds.magic.SpiritCompanions.picked(p)) spiritPicks.add(net.minecraft.nbt.StringTag.valueOf(k));
        t.put("spirit_picked", spiritPicks);
        t.putInt("exceed_cd", com.arcaneguilds.magic.Exceeds.cooldown(p));
        t.putInt("exceed_tap_cd", com.arcaneguilds.magic.Exceeds.tapCooldown(p));
        t.putInt("exceed_rush", com.arcaneguilds.magic.Exceeds.rushing(p));
        t.putInt("exceed_rush_cd", com.arcaneguilds.magic.Exceeds.rushCooldown(p));
        if (exceed != null) {
            boolean unlocked = com.arcaneguilds.magic.Exceeds.unlocked(p);
            t.putBoolean("travel_locked", !unlocked);
            t.putString("travel", exceedActive == null ? "" : exceedActive.lookId());
            t.putString("travel_title", unlocked ? t.getString("exceed_name") + ": Aera" : "");
            t.putFloat("travel_drain", exceedActive == null ? 0f : com.arcaneguilds.magic.Exceeds.drainPerSec(p));
            t.putInt("travel_cd", com.arcaneguilds.magic.Exceeds.cooldown(p));
        } else {
            var travel = com.arcaneguilds.magic.TravelModes.activeMode(p);
            var travelOwn = com.arcaneguilds.magic.TravelModes.unlocked(p)
                    ? com.arcaneguilds.magic.TravelModes.modeFor(d.schoolId()) : null;
            t.putString("travel", travel == null ? "" : travel.kind().name().toLowerCase(java.util.Locale.ROOT));
            t.putString("travel_title", travelOwn == null ? "" : travelOwn.title());
            t.putBoolean("travel_locked", travelOwn == null && com.arcaneguilds.magic.TravelModes.modeFor(d.schoolId()) != null);
            t.putFloat("travel_drain", travel == null ? 0f : travel.drain(com.arcaneguilds.magic.TravelModes.growth(p)));
            t.putInt("travel_cd", com.arcaneguilds.magic.TravelModes.cooldown(p));
        }
        // Step 2.11: the full form's Mana drain per second, for the HUD's time-left bar.
        t.putFloat("form_drain", heldForm == null ? 0f
                : (float) heldForm.behavior().num("drain_per_sec", Casting.FORM_DRAIN));
        for (int slot = 1; slot <= com.arcaneguilds.magic.MagicData.Loadout.MAX_SLOTS; slot++) {
            var m = Casting.shownSlot(p, d, slot);
            if (m == null || slot == 2 && m.equals(first)) continue;
            t.putString("slot" + slot, m.id());
            if (devMode) {
                String context = heldForm != null ? heldForm.id() : drawn != null ? drawn.id() : "";
                t.putString("slot_power" + slot, powerTooltip(catalog, m, context));
            }
            t.putInt("cost" + slot, com.arcaneguilds.magic.progress.Mastery.cost(d, m));
            t.putInt("lvl" + slot, com.arcaneguilds.magic.progress.Mastery.level(persistent, m));
            long gapLeft = Math.max(0L, d.lastCast() + com.arcaneguilds.magic.MagicData.CAST_GAP - time);
            long moveLeft = Math.max(0L, d.readyAt(m) - time);
            t.putInt("cd" + slot, (int) Math.clamp(Math.max(moveLeft, gapLeft), 0L, 6000L));
            int cd = Casting.displayCooldown(persistent, m);
            t.putInt("cdt" + slot, moveLeft >= gapLeft || moveLeft > 0 ? cd : com.arcaneguilds.magic.MagicData.CAST_GAP);
        }
        var dodge = Casting.activeDodge(p, d);
        t.putString("dodge_id", dodge == null ? "" : dodge.id());
        t.putInt("dodge_cd", dodge == null ? 0 : (int) Math.clamp(d.readyAt(dodge) - time, 0L, 6000L));
        t.putInt("dodge_cdt", dodge == null ? 0 : (int) Math.round(
                com.arcaneguilds.magic.progress.Mastery.cooldownTicks(persistent, dodge) * ServerSettings.cooldownMultiplier()));
        t.putInt("dodge_cost", dodge == null ? 0 : com.arcaneguilds.magic.progress.Mastery.cost(d, dodge));
        t.putInt("dodge_pick", Casting.dodgePick(p));
        t.putBoolean("open", open);
        t.putBoolean("enrollment_reply", reply);
        return t;
    }
}
