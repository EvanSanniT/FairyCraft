package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.*;
import com.arcaneguilds.magic.kit.KnownBehaviors;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.world.edolas.vehicle.LacrimaVehicle;
import com.arcaneguilds.world.edolas.vehicle.VehiclePart;
import com.arcaneguilds.world.edolas.vehicle.client.VehicleSounds;
import com.mojang.blaze3d.platform.InputConstants;

import dev.architectury.event.events.client.ClientGuiEvent;
import dev.architectury.event.events.client.ClientPlayerEvent;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.registry.client.keymappings.KeyMappingRegistry;

import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;

public final class ClientEvents {
    // Controls (Evan, 2026-12-07): hold Shift and scroll to pick a move, R casts the picked move,
    // V leaves a form, K opens the Ledger. No key per slot, so it keeps working with four slots.
    public static final KeyMapping CAST = key("cast", 82),
            EXIT = key("exit_form", 86),
            LEDGER = key("ledger", 75),
            // Step 2.14: draws the next Arsenal item (its own spell bar), or puts the last one away. X by default.
            ITEM = key("swap_item", 88),
            // Holder items (Evan, Dec 24): X draws the next item, Shift + X the one before; the gun's ammo moved to G.
            AMMO = key("change_ammo", 71),
            // Evan (Dec 20, 23:05 UTC): H uses the movement form and calls or lands the Exceed.
            TRAVEL = key("movement_form", 72),
            // Hold C to charge Mana (new id so old saved G bindings go).
            CHARGE = key("charge_mana_hold", 67),
            // Evan (Dec 21): keys most players never press stay unbound so they don't take up letters. Unison Raid needs a
            // partner and is rare; new id so old saved U bindings don't carry over. Bind it under Controls.
            UNISON = key("unison_raid", InputConstants.UNKNOWN.getValue()),
            RIDE = key("ride", InputConstants.KEY_J),
            // Step 3.12b / Evan (Dec 21): Z casts the best unlocked dodge (the Exceed's rush has its own key, B, below).
            DODGE = key("dodge_key", 90),
            // Evan (Dec 26): B is a rush for the Exceed that carries you.
            RUSH = key("exceed_rush", 66),
            // Step 4.5 / Evan (Dec 21): spell wheel is unbound by default (new id so old Z bindings go too).
            WHEEL = key("spell_wheel_unbound", InputConstants.UNKNOWN.getValue());

    /** Whether the item this move needs is out, the same way the server's {@code ModNetwork.owns} looks for it. */
    private static boolean holdsItem(net.minecraft.world.entity.player.Player player, MoveDef move, String drawn) {
        if (move.behavior().flag("item", false)) return !drawn.isEmpty();
        var items = move.requiresItems();
        if (items.isEmpty() || isFocus(player.getMainHandItem(), items)) return true;
        if (!move.inventoryFocus()) return false;
        String keyPrefix = "arcaneguilds:celestial_key_";
        if (items.stream().anyMatch(id -> id.startsWith(keyPrefix)))
            return isFocus(player.getOffhandItem(), items) || items.stream().anyMatch(id -> id.startsWith(keyPrefix)
                    && drawn.equals("arcaneguilds:key_" + id.substring(keyPrefix.length())));
        var inv = player.getInventory();
        for (int slot = 0; slot < inv.getContainerSize(); slot++) if (isFocus(inv.getItem(slot), items)) return true;
        return false;
    }

    private static boolean isFocus(net.minecraft.world.item.ItemStack stack, java.util.List<String> items) {
        return !stack.isEmpty() && items.contains(
                net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
    }

    private static KeyMapping key(String name, int code) {
        return new KeyMapping(
                "key.arcaneguilds." + name,
                InputConstants.Type.KEYSYM,
                code,
                "key.categories.arcaneguilds");
    }

    /** Step 2.18: the short V hint for a movement form ("run", "blink", "stop"). */
    static String travelVerb(String title, boolean held) {
        if (held) return title.contains("Aera") ? "land" : "stop";
        String t = title.toLowerCase(java.util.Locale.ROOT);
        return t.contains("aera") ? "fly"
                : t.contains("blink") || t.contains("step") ? "blink" : t.contains("lightning") ? "bolt"
                : t.contains("wind") || t.contains("glide") || t.contains("ride") || t.contains("gravity") ? "ride"
                : t.contains("bird") || t.contains("wings") ? "wings" : t.contains("giant") ? "giant"
                : t.contains("thrust") || t.contains("jump") || t.contains("vault") || t.contains("leap")
                        || t.contains("dash") ? "dash" : "run";
    }

    static String glyph(KeyMapping key) {
        return key.getTranslatedKeyMessage().getString();
    }

    static boolean held;
    /** The picked move slot (0-based); Shift + mouse wheel moves it. */
    static int selected;

    /**
     * Shift + wheel cycles the picked move instead of the hotbar. Wheel down goes to the next slot,
     * up to the previous; it wraps round the slots the school has.
     */
    static boolean scroll(Minecraft mc, double amount) {
        if (mc.player == null || mc.screen != null || amount == 0 || !mc.options.keyShift.isDown()) return false;
        int slots = slotCount();
        if (slots <= 1) return false;
        selected = Math.floorMod(selected + (amount < 0 ? 1 : -1), slots);
        SpellHud.picked();
        // The tutorial's pick step: the server can't see the wheel, so tell it while it is asking.
        if (ClientPayloads.state.getCompound("quest").getString("action").equals("pick_spell"))
            ClientPayloads.intent("spell_picked", "");
        return true;
    }

    /** How many move slots the bound school has (two in Phase 1, up to four later). */
    static int slotCount() {
        var s = ClientPayloads.state;
        int n = 0;
        while (n < 4 && !s.getString("slot" + (n + 1)).isEmpty()) n++;
        return n;
    }
    /** The cast key being held (1 or 2), or 0. One cast at a time; the server also spaces casts. */
    private static int heldSlot;
    private static boolean jumpWasDown;

    /** Every FairyCraft key, for the one-time clash check (KeyClash). */
    static final java.util.List<KeyMapping> ALL_KEYS =
            java.util.List.of(CAST, EXIT, LEDGER, ITEM, AMMO, TRAVEL, CHARGE, UNISON, DODGE, RUSH, WHEEL, RIDE);

    /** Where our banners start at the top: under Jade's box, which names what you look at there. */
    private static final int BANNER_Y = dev.architectury.platform.Platform.isModLoaded("jade") ? 48 : 14;
    private static final boolean MINIMAP = dev.architectury.platform.Platform.isModLoaded("xaerominimap");

    public static void tick(Minecraft mc) {
        KeyClash.tick(mc, ALL_KEYS);

        if (mc.player == null) return;
        LedgerEffects.tick();
        LightEffects.tick(mc);
        LedgerEffects.tickParticles(mc);
        LookBench.tick(mc);
        WingsClient.tick(mc);
        VehicleSounds.tick(mc);
        boolean jumpDown = mc.options.keyJump.isDown();
        if (jumpDown && !jumpWasDown && mc.screen == null && ClientPayloads.state.getBoolean("pinned")) {
            ClientPayloads.intent("break_free", "");
        }
        jumpWasDown = jumpDown;
        if (ClientPayloads.open
                && mc.player.tickCount > 24
                && mc.player.isAlive()
                && mc.screen == null
                && !mc.player.isUsingItem()) {
            ClientPayloads.open = false;
            mc.setScreen(new MagicChoiceScreen());
        }
        // Step 2.5: magic is fixed after the pick, so K opens the player menu from then on.
        // Step 2.13: trying a school still opens the Ledger (to bind it or end the try), not the player menu.
        while (LEDGER.consumeClick())
            if (mc.screen == null)
                mc.setScreen(School.find(ClientPayloads.state.getString("school")) != null && !schoolTrial()
                        ? new PlayerMenuScreen() : new MagicChoiceScreen());
        int slots = slotCount();
        if (slots > 0 && selected >= slots) selected = 0;
        while (WHEEL.consumeClick())
            if (mc.screen == null) SpellWheelScreen.open(mc, selected);
        var driven = mc.player.getVehicle() instanceof LacrimaVehicle vehicle
                && vehicle.getControllingPassenger() == mc.player ? vehicle : null;
        while (CAST.consumeClick())
            if (mc.screen == null && heldSlot == 0) {
                if (driven != null && driven.fitted(VehiclePart.CANNON))
                    ClientPayloads.intent("vehicle_cannon", "");
                else {
                    heldSlot = Math.max(1, Math.min(slots, selected + 1));
                    ClientPayloads.intent("start" + heldSlot, "");
                }
            }
        if (heldSlot != 0 && (!CAST.isDown() || mc.screen != null)) {
            ClientPayloads.intent(mc.screen == null ? "release" + heldSlot : "cancel", "");
            heldSlot = 0;
        }
        held = heldSlot != 0;
        // Evan (Dec 19): one key, V, for every transformation: Slayer power-ups (Dragon Force, dual modes...),
        // Take Over and other forms, and leaving any of them.
        while (EXIT.consumeClick()) if (mc.screen == null) ClientPayloads.intent("powerup_toggle", "");
        while (ITEM.consumeClick()) if (mc.screen == null) ClientPayloads.intent(mc.player.isShiftKeyDown() ? "item_back" : "item", "");
        while (AMMO.consumeClick()) if (mc.screen == null) ClientPayloads.intent("weapon_ammo", "");
        while (RIDE.consumeClick()) if (mc.screen == null && mc.player != null) mc.player.connection.sendCommand("drive");
        while (UNISON.consumeClick()) if (mc.screen == null) ClientPayloads.intent("unison", "");
        // Hold C to charge Mana; letting go (or opening a screen) stops it.
        boolean chargeDown = CHARGE.isDown() && mc.screen == null;
        if (chargeDown != chargeWas) ClientPayloads.intent(chargeDown ? "charge_start" : "charge_stop", "");
        chargeWas = chargeDown;
        while (CHARGE.consumeClick()) { }
        // H uses the movement form, and calls or lands the Exceed.
        while (TRAVEL.consumeClick()) if (mc.screen == null && mc.player != null) ClientPayloads.intent("travel", "");
        while (RUSH.consumeClick())
            if (mc.screen == null && ClientPayloads.state.getBoolean("exceed_carrying")) ClientPayloads.intent("exceed_rush", "");
        // Z dodges with the best dodge unlocked (the Rank C one from Rank C). While an Exceed carries you,
        // Z fires its tap instead.
        while (DODGE.consumeClick()) {
            if (mc.screen == null && mc.player != null) {
                if (driven != null && driven.fitted(VehiclePart.BOOST))
                    ClientPayloads.intent("vehicle_boost", "");
                else if (ClientPayloads.state.getBoolean("exceed_carrying")) ClientPayloads.intent("exceed_tap", "");
                else ClientPayloads.intent("dodge", dodgeDir(mc));
            }
        }
    }

    private static boolean chargeWas;

    private static String dodgeDir(Minecraft mc) {
        return mc.player.input.forwardImpulse < -0.1f ? "back"
                : mc.player.input.leftImpulse > 0.1f ? "left"
                : mc.player.input.leftImpulse < -0.1f ? "right" : "forward";
    }

    /** The movement form's key, as the HUD and Ledger show it (H, Evan Dec 20). */
    public static String formKey() {
        return glyph(TRAVEL);
    }

    public static boolean drawnWeapon() { return ClientPayloads.state.getBoolean("weapon_drawn"); }

    public static void weaponSwing() { ClientPayloads.intent("weapon_swing", ""); }

    public static boolean weaponArtClick() {
        if (!ClientPayloads.state.getBoolean("weapon_art")) return false;
        ClientPayloads.intent("weapon_art", "");
        return true;
    }

    public static void logout() {
        LookBench.reset();
        held = false;
        heldSlot = 0;
        jumpWasDown = false;
        selected = 0;
        ClientPayloads.clear();
    }

    public static void init() {
        com.arcaneguilds.magic.progress.Stats.setClientSpeedProvider(
                p -> ClientPayloads.isLocalPlayer(p)
                        ? ClientPayloads.syncedStat(com.arcaneguilds.magic.progress.Stat.SPEED)
                        : 0);
        com.arcaneguilds.core.registry.ModRegistry.TRADE_MENU.listen(type -> dev.architectury.registry.menu.MenuRegistry
                .registerScreenFactory(type, com.arcaneguilds.land.client.TradeScreen::new));
        LookBench.init();
        AutoBench.init();
        com.arcaneguilds.core.guide.GuidebookItem.opener = GuideTab::open;
        com.arcaneguilds.world.edolas.client.EdolasClient.init();
        MagicFx.init();
        RegionalWeather.init();
        WingsClient.init();
        dev.architectury.registry.ReloadListenerRegistry.register(
                net.minecraft.server.packs.PackType.CLIENT_RESOURCES,
                (net.minecraft.server.packs.resources.ResourceManagerReloadListener)
                        manager -> {
                            com.arcaneguilds.magic.client.fx.FxModels.clear();
                            VoxelModel.reload();
                        });
        // The ice wall's solid columns are invisible: the client draws the ice from the guard message.
        dev.architectury.registry.client.level.entity.EntityRendererRegistry.register(
                com.arcaneguilds.core.registry.ModRegistry.ICE_WALL,
                net.minecraft.client.renderer.entity.NoopRenderer::new);
        dev.architectury.registry.client.level.entity.EntityRendererRegistry.register(
                com.arcaneguilds.core.registry.ModRegistry.ROCK_WALL,
                net.minecraft.client.renderer.entity.NoopRenderer::new);
        dev.architectury.registry.client.level.entity.EntityRendererRegistry.register(
                com.arcaneguilds.core.registry.ModRegistry.RAIL_CAR, com.arcaneguilds.quest.client.RailCarRenderer::new);
        // Step 3.2: Lost Magic teachers are drawn by the fx pass (TeacherFx), like the walls.
        dev.architectury.registry.client.level.entity.EntityRendererRegistry.register(
                com.arcaneguilds.core.registry.ModRegistry.MIRROR_DEMON, MirrorDemonRenderer::new);
        // Step S1.4: the Zodiac hosts are drawn by the fx pass too (TeacherFx.host); the renderer adds their title.
        dev.architectury.registry.client.level.entity.EntityRendererRegistry.register(
                com.arcaneguilds.core.registry.ModRegistry.ZODIAC_HOST,
                net.minecraft.client.renderer.entity.NoopRenderer::new);
        // Step 4.8b: Celestial companions are drawn by the fx pass (TeacherFx), like the Zodiac hosts.
        dev.architectury.registry.client.level.entity.EntityRendererRegistry.register(
                com.arcaneguilds.core.registry.ModRegistry.SPIRIT_COMPANION,
                net.minecraft.client.renderer.entity.NoopRenderer::new);
        // Evan (Dec 20): every armour set has its own icons, picked by the set on the piece.
        // Registered at client setup, once the items exist.
        dev.architectury.event.events.client.ClientLifecycleEvent.CLIENT_SETUP.register(mc -> {
            dev.architectury.registry.client.rendering.BlockEntityRendererRegistry.register(
                    com.arcaneguilds.crate.CrateRegistry.BLOCK_ENTITY.get(), CrateRenderer::new);
            dev.architectury.registry.client.rendering.BlockEntityRendererRegistry.register(
                    com.arcaneguilds.crate.CrateRegistry.PODIUM_ENTITY.get(), CratePodiumRenderer::new);
            for (var slot : com.arcaneguilds.magic.kit.ArmourCatalog.Slot.values())
                dev.architectury.registry.item.ItemPropertiesRegistry.register(
                        com.arcaneguilds.core.registry.ModRegistry.FAIRY_ARMOUR.get(slot).get(),
                        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("arcaneguilds", "armour_set"),
                        (stack, level, entity, seed) -> ArmourWorn.predicate(stack));
        });
        // Step 4.3: quest givers on the player model, in their own outfits.
        dev.architectury.registry.client.level.entity.EntityRendererRegistry.register(
                com.arcaneguilds.core.registry.ModRegistry.QUEST_NPC,
                com.arcaneguilds.quest.client.QuestNpcRenderer::new);
        dev.architectury.registry.client.level.entity.EntityRendererRegistry.register(
                com.arcaneguilds.core.registry.ModRegistry.TOWNSPERSON,
                com.arcaneguilds.quest.client.TownspersonRenderer::new);
        dev.architectury.registry.client.level.entity.EntityRendererRegistry.register(
                com.arcaneguilds.core.registry.ModRegistry.WAYFARER,
                com.arcaneguilds.quest.client.TownspersonRenderer::new);
        dev.architectury.registry.client.level.entity.EntityRendererRegistry.register(
                com.arcaneguilds.core.registry.ModRegistry.STORY_WARP,
                com.arcaneguilds.quest.client.StoryWarpRenderer::new);
        dev.architectury.registry.client.level.entity.EntityRendererRegistry.register(
                com.arcaneguilds.core.registry.ModRegistry.STORY_MAGE,
                com.arcaneguilds.quest.client.StoryMageRenderer::new);
        dev.architectury.registry.client.level.entity.EntityRendererRegistry.register(
                com.arcaneguilds.core.registry.ModRegistry.CUBE_GUARD,
                com.arcaneguilds.quest.client.StoryMageRenderer::new);
        dev.architectury.registry.client.level.entity.EntityRendererRegistry.register(
                com.arcaneguilds.core.registry.ModRegistry.RUNE_KNIGHT,
                com.arcaneguilds.quest.client.StoryMageRenderer::new);
        dev.architectury.registry.client.level.entity.EntityRendererRegistry.register(
                com.arcaneguilds.core.registry.ModRegistry.SCENE_MAGE,
                com.arcaneguilds.quest.client.StoryMageRenderer::new);
        dev.architectury.registry.client.level.entity.EntityRendererRegistry.register(
                com.arcaneguilds.core.registry.ModRegistry.SCENE_PROP,
                com.arcaneguilds.quest.client.ScenePropRenderer::new);
        dev.architectury.registry.client.level.entity.EntityRendererRegistry.register(
                com.arcaneguilds.core.registry.ModRegistry.STORY_BEAST,
                com.arcaneguilds.quest.client.StoryBeastRenderer::new);
        // Step T1.4: the gate demons are box models (Evan, Dec 16: the blocky look); the fx pass adds their glows.
        dev.architectury.registry.client.level.entity.EntityRendererRegistry.register(
                com.arcaneguilds.core.registry.ModRegistry.GATE_DEMON,
                com.arcaneguilds.world.tartaros.client.DemonRenderer::new);
        for (var teacher : java.util.List.of(com.arcaneguilds.core.registry.ModRegistry.DRAGON_TEACHER,
                com.arcaneguilds.core.registry.ModRegistry.SHRINE_KEEPER))
            dev.architectury.registry.client.level.entity.EntityRendererRegistry.register(teacher,
                    net.minecraft.client.renderer.entity.NoopRenderer::new);
        // E2.4: lacrima vehicles.
        for (var frame : com.arcaneguilds.world.edolas.vehicle.VehicleFrame.values())
            dev.architectury.registry.client.level.entity.EntityRendererRegistry.register(
                    com.arcaneguilds.world.edolas.vehicle.VehicleRegistry.type(frame),
                    ctx -> new com.arcaneguilds.world.edolas.vehicle.client.VehicleRenderer(ctx, frame));
        // E3.2/E3.4: the Royal Army and Edolas's creatures, each on its own model.
        com.arcaneguilds.world.edolas.mobs.client.EdolasMobRenderers.register();
        // The folk of the wild biomes.
        com.arcaneguilds.quest.client.WildRenderers.register();
        dev.architectury.registry.client.level.entity.EntityRendererRegistry.register(
                com.arcaneguilds.core.registry.ModRegistry.SEAT_HOLOGRAM, com.arcaneguilds.law.client.SeatHologramRenderer::new);
        // E3.6: counterparts, in their owners' mirrored skins.
        dev.architectury.registry.client.level.entity.EntityRendererRegistry.register(
                com.arcaneguilds.world.edolas.counterpart.CounterpartRegistry.COUNTERPART,
                com.arcaneguilds.world.edolas.counterpart.client.CounterpartRenderer::new);
        // E3.7: the captains wear the army model; their waves and slices are drawn by BossFx.
        com.arcaneguilds.world.edolas.mobs.client.EdolasMobRenderers.registerCaptains();
        com.arcaneguilds.world.edolas.raid.client.RaidRenderers.register();  // E4.2
        dev.architectury.registry.client.level.entity.EntityRendererRegistry.register(
                com.arcaneguilds.world.edolas.boss.BossRegistry.MARK, net.minecraft.client.renderer.entity.NoopRenderer::new);
        KeyMappingRegistry.register(CAST);
        dev.architectury.event.events.client.ClientRawInputEvent.MOUSE_SCROLLED.register(
                // Evan (Dec 11): Shift + mouse wheel did nothing while the trackpad worked. On macOS (and some mice)
                // holding Shift turns the wheel into a sideways scroll, so take the sideways amount when there is no
                // up/down one.
                (client, amountX, amountY) -> scroll(client, amountY != 0 ? amountY : amountX)
                        ? dev.architectury.event.EventResult.interruptFalse()
                        : dev.architectury.event.EventResult.pass());
        KeyMappingRegistry.register(EXIT);
        KeyMappingRegistry.register(LEDGER);
        KeyMappingRegistry.register(ITEM);
        KeyMappingRegistry.register(AMMO);
        KeyMappingRegistry.register(TRAVEL);
        KeyMappingRegistry.register(CHARGE);
        KeyMappingRegistry.register(UNISON);
        KeyMappingRegistry.register(RIDE);
        KeyMappingRegistry.register(DODGE);
        GearLook.init();
        KeyMappingRegistry.register(WHEEL);
        ClientTickEvent.CLIENT_POST.register(ClientEvents::tick);
        // Step 2.20: hovering movement forms steer the mage's own body before it moves each tick.
        ClientTickEvent.CLIENT_PRE.register(HoverMotion::tick);
        ClientTickEvent.CLIENT_POST.register(SlayerSenses::tick);
        ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(p -> logout());
        ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(p -> com.arcaneguilds.world.edolas.counterpart.client.MirrorSkins.clear());
        ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(p -> com.arcaneguilds.world.edolas.client.RiftSky.clear());  // E4.3
        ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(p -> JourneyHud.clear());
        ClientPlayerEvent.CLIENT_PLAYER_JOIN.register(p -> com.arcaneguilds.core.network.Handshake.hello());
        ClientGuiEvent.RENDER_HUD.register((g, dt) -> com.arcaneguilds.world.edolas.client.LensFlare.draw(g));  // first: under the HUD
        ClientGuiEvent.RENDER_HUD.register((g, dt) -> draw(g));
        ClientGuiEvent.RENDER_HUD.register((g, dt) -> JourneyHud.draw(g));  // E3.8
        ClientGuiEvent.RENDER_HUD.register((g, dt) -> QuestBook.hud(g));  // Step 4.3
        ClientGuiEvent.RENDER_HUD.register((g, dt) -> com.arcaneguilds.law.client.LawClient.hud(g));
    }

    /** True for chosen/trial mages (vanilla health hearts are skipped while armor and absorption stay). */
    public static boolean shouldHideVanillaHearts() {
        var mc = Minecraft.getInstance();
        return mc.player != null && com.arcaneguilds.magic.progress.Stats.hideVanillaHearts(
                !ClientPayloads.state.getString("school").isEmpty());
    }

    /** Renders only vanilla absorption hearts for NeoForge when {@code PLAYER_HEALTH} is canceled. */
    public static void drawAbsorptionHearts(
            GuiGraphics g,
            net.minecraft.world.entity.player.Player player,
            int xLeft,
            int yBase,
            int rowHeight,
            int absorption) {
        if (absorption <= 0) return;
        boolean hc = player.level().getLevelData().isHardcore();
        var container = net.minecraft.resources.ResourceLocation.withDefaultNamespace(
                hc ? "hud/heart/container_hardcore" : "hud/heart/container");
        var full = net.minecraft.resources.ResourceLocation.withDefaultNamespace(
                hc ? "hud/heart/absorbing_hardcore_full" : "hud/heart/absorbing_full");
        var half = net.minecraft.resources.ResourceLocation.withDefaultNamespace(
                hc ? "hud/heart/absorbing_hardcore_half" : "hud/heart/absorbing_half");
        int hearts = net.minecraft.util.Mth.ceil(absorption / 2.0);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        for (int i = hearts - 1; i >= 0; i--) {
            int row = i / 10;
            int col = i % 10;
            int hx = xLeft + col * 8;
            int hy = yBase - row * rowHeight;
            g.blitSprite(container, hx, hy, 9, 9);
            int val = i * 2;
            if (val + 1 < absorption) g.blitSprite(full, hx, hy, 9, 9);
            else if (val + 1 == absorption) g.blitSprite(half, hx, hy, 9, 9);
        }
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }

    /** Step 2.14: true when the mage holds Arsenal items with spells (their loadouts come with the state). */
    static boolean hasItems(net.minecraft.nbt.CompoundTag s) {
        var per = s.getCompound("loadout").getCompound("forms");
        for (String k : per.getAllKeys()) if (per.getCompound(k).getBoolean("item")) return true;
        return false;
    }

    /** Step 2.13: an unbound mage trying a school in the practice arena. */
    static boolean schoolTrial() {
        var s = ClientPayloads.state;
        return s.getBoolean("practice") && "school".equals(s.getString("practice_kind"));
    }

    /** Step 2.13: a bound mage practising a drafted loadout in the practice arena. */
    static boolean loadoutTrial() {
        var s = ClientPayloads.state;
        return s.getBoolean("practice") && !"school".equals(s.getString("practice_kind"));
    }

    static void draw(GuiGraphics g) {
        var mc = Minecraft.getInstance();
        var s = ClientPayloads.state;
        if (mc.player == null
                || mc.options.hideGui
                || mc.getDebugOverlay().showDebugScreen()
                || mc.screen instanceof MagicChoiceScreen
                || mc.screen instanceof PlayerMenuScreen
                || s.isEmpty()) {
            hudShown = false;
            return;
        }
        var school = School.find(s.getString("school"));
        int lv = Math.max(1, s.getInt("level"));
        int prestige = Math.max(0, s.getInt("prestige"));
        var rank = com.arcaneguilds.magic.progress.MageRank.forLevel(lv);
        float xpFrac = Math.clamp(s.getFloat("xp_frac"), 0f, 1f);
        String action = (school == null ? "Open Ledger [" : "Open Menu [") + glyph(LEDGER) + "]";
        // Step 2.15: the key hints after the picked spell; they drop to their own line when they don't fit.
        StringBuilder actionHints = new StringBuilder();
        long since = mc.level.getGameTime() - ClientPayloads.syncedAt;
        // Step 2.6: 2-4 slots, as many as the rank carries (or the moves sent, whichever is more).
        int allowed = Math.clamp(s.getCompound("loadout").getInt("slots"), 0, 4);
        int n = Math.clamp(Math.max(slotCount(), allowed), 2, 4);
        MoveDef[] slots = new MoveDef[n];
        int[] cds = new int[n], totals = new int[n], costs = new int[n];
        boolean[] usable = new boolean[n];
        HudMath.BlockReason[] reasons = new HudMath.BlockReason[n];
        // Only the picked slot casts on the cast key; the others show the Shift + wheel hint.
        String[] keys = new String[n];
        for (int i = 0; i < n; i++) keys[i] = selected == i ? glyph(CAST) : "⇧";
        // Evan (Dec 11): the partial Satan Soul spell is gone; Soul Extinctor's mini transformation is Satan Soul now.
        boolean inSatanSoul = LedgerEffects.hasForm(mc.player.getId(), "arcaneguilds:soul_extinctor");
        boolean exceedCarrying = s.getBoolean("exceed_carrying");
        if (school != null) {
            StringBuilder line = new StringBuilder();
            for (int i = 0; i < n; i++) {
                slots[i] = MagicKits.def(s.getString("slot" + (i + 1)));
                if (slots[i] == null) continue;
                cds[i] = (int) Math.max(0, s.getInt("cd" + (i + 1)) - since);
                totals[i] = s.getInt("cdt" + (i + 1));
                costs[i] = s.getInt("cost" + (i + 1));
                boolean isFinisher = KnownBehaviors.FINISHER.equals(slots[i].behavior().type());
                String reqForm = slots[i].behavior().text("required_form", "");
                boolean formOk = !isFinisher || slots[i].behavior().integer("mini_form_ticks", 0) > 0
                        || (LedgerEffects.hasForm(mc.player.getId(), reqForm) && !s.getBoolean("spent"));
                boolean persistentForm = KnownBehaviors.FORM.equals(slots[i].behavior().type())
                        && slots[i].behavior().flag("persist", true);
                // Empty hands: the cast key draws this item first, so its spells show as ready.
                boolean needsItem = !s.getBoolean("hands_empty") && !holdsItem(mc.player, slots[i], s.getString("item"));
                boolean canForm = formOk && (!persistentForm || !LedgerEffects.hasForm(mc.player.getId(), slots[i].id()));
                reasons[i] = HudMath.blockReason(cds[i], s.getFloat("mana"), costs[i], canForm, !needsItem);
                usable[i] = s.getFloat("mana") >= costs[i] && canForm && !needsItem;
                if (i == selected && !s.getBoolean("hands_empty"))
                    line.append(net.minecraft.network.chat.Component.translatableWithFallback(
                            slots[i].translationKey(), slots[i].title()).getString())
                            .append(" [").append(glyph(CAST)).append("]");
            }
            if (s.getBoolean("mana_charging"))
                actionHints.append("Charging Mana (hold ").append(glyph(CHARGE)).append(")");
            if (exceedCarrying) {
                String tap = s.getString("exceed_tap");
                actionHints.append(glyph(RUSH)).append(" rush · ").append(glyph(DODGE)).append(" ").append(tap.isEmpty() ? "Exstallian Tap" : tap)
                        .append(" · ").append(glyph(TRAVEL)).append(" land");
            }
            if (!exceedCarrying && line.length() > 0 && slotCount() > 1) actionHints.append("⇧Scroll");
            // Step 2.14 (Evan's pick 4): with items on the shelf, say which key draws them.
            if (!exceedCarrying && line.length() > 0 && hasItems(s))
                actionHints.append(actionHints.length() > 0 ? " · " : "").append(glyph(ITEM)).append(" items");
            // Step 2.18: the movement form, named by what it does (on its own key since Dec 11).
            String travelTitle = s.getString("travel_title");
            if (!exceedCarrying && line.length() > 0 && !travelTitle.isEmpty() && s.getString("in_form").isEmpty())
                actionHints.append(actionHints.length() > 0 ? " · " : "").append(glyph(TRAVEL)).append(" ")
                        .append(travelVerb(travelTitle, !s.getString("travel").isEmpty()));
            else if (!exceedCarrying && line.length() > 0 && s.getBoolean("travel_locked") && s.getString("in_form").isEmpty())
                actionHints.append(actionHints.length() > 0 ? " · " : "").append(glyph(TRAVEL)).append(" at Prestige ")
                        .append(com.arcaneguilds.magic.progress.MageRank.prestigeRoman(
                                com.arcaneguilds.magic.TravelModes.UNLOCK_PRESTIGE));
            // Holder items: empty hands cast nothing, so the bar says how to get a gun in hand.
            var kit = MagicKits.active().schools().get(school.id);
            if (line.length() == 0 && kit != null && kit.itemsOnly() && s.getString("in_form").isEmpty())
                line.append("Draw an item [").append(glyph(ITEM)).append("]");
            if (line.length() > 0) action = line.toString();
        }
        int cd = Math.max(cds[0], cds[1]);
        var f = mc.font;
        // Step 2.12 (Evan's pick 2): any full form names itself in the title (it used to say "Demon").
        MoveDef fullForm = MagicKits.def(s.getString("in_form"));
        var titleComp = (fullForm != null ? net.minecraft.network.chat.Component.literal(
                        com.arcaneguilds.magic.FormSlots.shortName(fullForm))
                // Practice labels come before partial Satan Soul, so a Demon try-out still says what it is.
                : school != null && schoolTrial()
                        ? net.minecraft.network.chat.Component.literal("Trying " + school.title().getString())
                : school != null && loadoutTrial()
                        ? net.minecraft.network.chat.Component.literal("Practice · " + school.title().getString())
                // Step 2.14: a drawn Arsenal item names itself.
                : school != null && !s.getString("item_title").isEmpty()
                        ? net.minecraft.network.chat.Component.literal(s.getString("item_title"))
                // Step 2.18: a held movement form names itself while it is up.
                : school != null && !s.getString("travel").isEmpty()
                        ? net.minecraft.network.chat.Component.literal(s.getString("travel_title"))
                : inSatanSoul ? net.minecraft.network.chat.Component.literal("Satan Soul")
                : school == null ? net.minecraft.network.chat.Component.literal("Unbound mage")
                        : school.title())
                .copy().withStyle(net.minecraft.ChatFormatting.BOLD);
        String rankBadge = com.arcaneguilds.magic.progress.MageRank.formatLabel(lv, prestige);
        String jewelText = com.arcaneguilds.land.Jewels.amount(s.getLong("jewel"));
        // Step 2.13: in the practice arena the Jewel line shows the dummy's damage readout instead, and the
        // last line says how to finish (an unbound mage has no rank, Jewel or XP worth showing yet).
        boolean trial = school != null && s.getBoolean("practice");
        if (!s.getBoolean("practice") && !AutoBench.running()) ClientPayloads.resetBestDummyDps();
        var dps = trial ? ClientPayloads.dummyDps(mc.level.getGameTime()) : null;
        double best = ClientPayloads.bestDummyDps();
        // Step 2.14 (Evan's pick 2): the dummy line also keeps this session's best DPS.
        if (trial)
            jewelText = dps == null
                    ? (best > 0 ? "Best " + com.arcaneguilds.magic.Power.shown(best) + " DPS · hit the dummy"
                            : "Hit the dummy to test damage")
                    : "DPS " + com.arcaneguilds.magic.Power.shown(dps.dps()) + " · best "
                            + com.arcaneguilds.magic.Power.shown(best) + " · last "
                            + com.arcaneguilds.magic.Power.shown(dps.lastHit());
        String trialHint = !trial ? ""
                : schoolTrial() ? "Bind or end: Ledger [" + glyph(LEDGER) + "]"
                : "End practice: Menu [" + glyph(LEDGER) + "]";
        String hpText = "HP " + com.arcaneguilds.magic.Power.shown(Math.ceil(ClientPayloads.shownHealth(mc.player.getHealth())))
                + "/" + com.arcaneguilds.magic.Power.shown(ClientPayloads.shownHealth(mc.player.getMaxHealth()));
        // Evan (Dec 9): stats live in the K menu, and Mana already shows above the spell slots, so the side
        // box keeps rank, HP and Jewel only.
        // Step 2.15 (Evan: "the side panel goes past the HUD"): the box measures every line it draws, never
        // grows past a third of the screen, trims what still doesn't fit, and grows down for a wrapped line.
        // Evan (Dec 10): "the side panel has too much info, only show what is necessary". A bound mage outside
        // practice sees the title, rank + XP and HP only: the picked spell and its keys are on the spell bar, and
        // Jewel and cooldowns live in the K menu and on the slots. An unbound mage still gets "Open Ledger", and
        // practice keeps its DPS readout and the way out.
        boolean lean = !trial && school != null;
        String bottomLine = lean ? "" : trial ? trialHint
                : cd > 0 && !(school == School.DEMON && inSatanSoul) && fullForm == null
                        ? "Recovering " + ((cd + 19) / 20) + "s" : "";
        boolean tryRow = trial && schoolTrial();
        var role = tryRow ? com.arcaneguilds.magic.MagicKits.role(school.id) : null;
        boolean roleChip = role != null && role != com.arcaneguilds.magic.kit.MagicRole.NONE;
        int tryRowW = !tryRow ? 0 : (roleChip ? f.width(role.label) + 13 : 0) + f.width("Starters only");
        String hints = actionHints.toString();
        String oneLine = hints.isEmpty() ? action : action + " · " + hints;
        int lvlW = 12 + f.width(rankBadge);
        // Step 2.18 (Evan, Dec 10: "we don't want it to take up the whole screen"): a fifth of the screen at most,
        // short lines, and Jewel sits on the rank row instead of its own line outside practice.
        // A little wider than step 2.18's fifth of the screen (Evan, Dec 10), now that it holds less.
        // Practice has more to say, and nothing else on screen needs the room.
        int maxW = trial ? Math.clamp(g.guiWidth() / 3, 110, 200) : Math.max(110, Math.min(170, g.guiWidth() / 4));
        // The damage line drops its last parts, not its last letters, when it is too long.
        while (trial && f.width(jewelText) > maxW - 12 && jewelText.contains(" · "))
            jewelText = jewelText.substring(0, jewelText.lastIndexOf(" · "));
        boolean jewelRow = !trial;
        String jewelShort = "";
        long powerReady = s.getLong("powerup_ready") - mc.level.getGameTime();
        var power = com.arcaneguilds.magic.MagicKits.active().powerUps().get(s.getString("powerup_equipped"));
        String powerLine = lean && power != null ? net.minecraft.network.chat.Component.translatable(
                !s.getString("powerup_active").isEmpty() ? "powerup.arcaneguilds.hud_active"
                        : powerReady > 0 ? "powerup.arcaneguilds.hud_cooling" : "powerup.arcaneguilds.hud_ready",
                glyph(EXIT), powerReady > 0 ? (powerReady + 19) / 20 : power.title()).getString() : "";
        int want = Math.max(f.width(titleComp), Math.max(lvlW, tryRowW));
        want = Math.max(want, f.width(powerLine));
        want = Math.max(want, Math.max(f.width(hpText), Math.max(jewelRow ? 0 : f.width(jewelText), f.width(bottomLine))));
        if (!lean)
            want = Math.max(want, f.width(oneLine));
        int w = Math.clamp(want + 12, 110, maxW);
        int inner = w - 12;
        // What doesn't fit on a line goes on below it: a cut-off key is no help to somebody new.
        var body = lean || oneLine.isEmpty() ? java.util.List.<net.minecraft.util.FormattedCharSequence>of() : f.split(net.minecraft.network.chat.Component.literal(oneLine), inner);
        var foot = bottomLine.isEmpty() ? java.util.List.<net.minecraft.util.FormattedCharSequence>of() : f.split(net.minecraft.network.chat.Component.literal(bottomLine), inner);
        // Xaero's Minimap sits in the top left corner and, with its coordinates, takes 31% of the height at any
        // window size; the panel goes under it.
        int x = 6, y = g.guiHeight() <= 160 ? 6 : MINIMAP ? g.guiHeight() * 33 / 100 : g.guiHeight() / 4;
        int syOff = y + 2;
        int actionY = syOff + (jewelRow ? 48 : 58);
        int lastY = actionY + 9 * Math.max(0, body.size() + foot.size() - 1);
        int boxH = lean ? syOff + 48 - y + (powerLine.isEmpty() ? 0 : 11) : Math.max(jewelRow ? 69 : 79, lastY + 10 - y);
        // The spell slots, cooldowns and Mana bar sit right of the hotbar (SpellHud), or stacked on narrow screens.
        SpellHud.draw(g, school, slots, cds, totals, costs, usable, reasons, s.getFloat("mana"), s.getFloat("max"), keys,
                allowed > 0 ? Math.max(allowed, slotCount()) : n);
        SlayerHud.draw(g);
        if (power != null && school != null)
            SlayerHud.powerRing(g, power, school.id, powerReady, !s.getString("powerup_active").isEmpty(),
                    glyph(EXIT));
        hudShown = true;
        hudX0 = x;
        hudY0 = y;
        hudX1 = x + w;
        hudY1 = y + boxH;
        hudGuiW = g.guiWidth();
        hudGuiH = g.guiHeight();
        GemHud.draw(g, f, x, y - 1);
        // Parchment and ink like the K menu (Evan, Dec 9), kept see-through so the world shows behind it.
        int ink = PlayerMenuScreen.INK, muted = PlayerMenuScreen.MUTED;
        g.fill(x, y, x + w, y + boxH, 0xb08a6a44);
        g.fill(x + 1, y + 1, x + w - 1, y + boxH - 1, 0xb4f4e4c2);
        g.fill(x + 1, y + 1, x + w - 1, y + 14, 0xc8dcbd84);
        g.fill(x + 1, y + 14, x + w - 1, y + 15, 0xb08a6a44);
        g.fill(x + 1, y + 1, x + 3, y + boxH - 1, PlayerMenuScreen.accentFor(school));
        GemHud.trim(g, x, y, w, boxH);
        g.drawString(f, fit(f, titleComp, inner), x + 6, y + 4, ink, false);
        if (tryRow) {
            // Step 2.13: a try-out shows the magic's role and that nothing is kept, not an empty rank.
            int rx = x + 6;
            if (roleChip) {
                int right = rx + f.width(role.label) + 8;
                g.fill(rx, y + 17, right, y + 28, 0xff000000 | role.colour);
                g.fill(rx + 1, y + 18, right - 1, y + 27, 0xff2b1d12);
                g.drawString(f, role.label, rx + 4, y + 19, 0xff000000 | role.colour, false);
                rx = right + 5;
            }
            g.drawString(f, fit(f, "Starters only", x + w - 6 - rx), rx, y + 19, muted, false);
            g.fill(x + 6, y + 29, x + w - 6, y + 31, 0x50000000);
        } else {
            // Rank chip in the rank colour, then "Lv 63 · B II" in ink.
            g.fill(x + 6, y + 17, x + 15, y + 27, ink);
            g.fill(x + 7, y + 18, x + 14, y + 26, 0xff000000 | rank.color);
            g.drawString(f, rank.letter, x + 8, y + 18, ink, false);
            // Jewel on the right of the rank row when both fit, else just the rank.
            int jw = f.width(jewelShort);
            boolean jewelFits = jewelRow && f.width(rankBadge) + 12 + 6 + jw <= inner;
            g.drawString(f, fit(f, rankBadge, inner - 12 - (jewelFits ? jw + 6 : 0)), x + 18, y + 18, ink, false);
            if (jewelFits) g.drawString(f, jewelShort, x + w - 6 - jw, y + 18, 0xff7a5410, false);
            g.fill(x + 6, y + 29, x + w - 6, y + 31, 0x50000000);
            g.fill(x + 6, y + 29, x + 6 + (int) ((w - 12) * xpFrac), y + 31, 0xff000000 | rank.color);
            g.fill(x + 6, y + 29, x + 6 + (int) ((w - 12) * xpFrac), y + 30, 0x60ffffff);
        }

        float hpRatio = Math.clamp(mc.player.getHealth() / Math.max(1f, mc.player.getMaxHealth()), 0f, 1f);
        boolean lowHp = hpRatio > 0f && hpRatio < 0.25f;
        float pulse = lowHp && !LedgerEffects.low()
                ? (float) (0.5 + 0.5 * Math.sin(mc.level.getGameTime() * 0.45))
                : (lowHp ? 1.0f : 0.0f);
        int hpTextColor = lowHp ? (pulse > 0.5f ? 0xffc0141c : 0xff7a1d22) : 0xff8e2630;
        int hpBarColor = lowHp ? (pulse > 0.5f ? 0xffff2e2e : 0xffcc3535) : 0xffd24a55;
        g.drawString(f, fit(f, hpText, inner), x + 6, syOff + 32, hpTextColor, false);
        g.fill(x + 6, syOff + 42, x + w - 6, syOff + 44, 0x50000000);
        g.fill(x + 6, syOff + 42, x + 6 + (int) ((w - 12) * hpRatio), syOff + 44, hpBarColor);
        g.fill(x + 6, syOff + 42, x + 6 + (int) ((w - 12) * hpRatio), syOff + 43, 0x60ffffff);
        if (!powerLine.isEmpty()) g.drawString(f, fit(f, powerLine, inner), x + 6, syOff + 47, muted, false);
        if (!jewelRow)
            g.drawString(f, fit(f, jewelText, inner), x + 6, syOff + 48, trial && dps == null ? muted : 0xff7a5410, false);
        int lineY = actionY;
        for (var l : body) {
            g.drawString(f, l, x + 6, lineY, ink, false);
            lineY += 9;
        }
        for (var l : foot) {
            g.drawString(f, l, x + 6, lineY, muted, false);
            lineY += 9;
        }
        long popUntil = ClientPayloads.ownRankPopUntil();
        if (popUntil > mc.level.getGameTime()) {
            var popRank = ClientPayloads.ownRankPopRank();
            String banner = "RANK UP · " + popRank.title;
            int bw = f.width(banner) + 18;
            int by = BANNER_Y;
            int bx = QuestBook.besides(g, bw, by, 16);
            g.fill(bx, by, bx + bw, by + 16, 0xb0221918);
            g.fill(bx, by, bx + 2, by + 16, popRank.color);
            g.fill(bx + bw - 2, by, bx + bw, by + 16, popRank.color);
            g.drawString(f, banner, bx + 9, by + 4, popRank.color);
        }
        long bestUntil = ClientPayloads.newBestUntil();
        if (bestUntil > mc.level.getGameTime()) {
            // Under the rank-up banner when both show at once.
            String banner = ClientPayloads.newBestText();
            int gold = 0xff000000 | ClientPayloads.NEW_BEST_GOLD;
            int bw = f.width(banner) + 18;
            int by = popUntil > mc.level.getGameTime() ? BANNER_Y + 20 : BANNER_Y;
            int bx = QuestBook.besides(g, bw, by, 16);
            g.fill(bx, by, bx + bw, by + 16, 0xb0221918);
            g.fill(bx, by, bx + 2, by + 16, gold);
            g.fill(bx + bw - 2, by, bx + bw, by + 16, gold);
            g.drawString(f, banner, bx + 9, by + 4, gold);
        }
    }

    /** Step 2.15: {@code text} cut to {@code width} pixels with an ellipsis, so no line runs past the box. */
    static String fit(net.minecraft.client.gui.Font f, String text, int width) {
        if (f.width(text) <= width) return text;
        return f.plainSubstrByWidth(text, Math.max(0, width - f.width("..."))) + "...";
    }

    static net.minecraft.network.chat.Component fit(net.minecraft.client.gui.Font f,
            net.minecraft.network.chat.Component text, int width) {
        if (f.width(text) <= width) return text;
        // Measured in its own style: bold letters are wider.
        return net.minecraft.network.chat.Component.literal(f.substrByWidth(text, Math.max(0, width - f.width("..."))).getString() + "...")
                .withStyle(text.getStyle());
    }

    /** The side HUD box in GUI pixels, as last drawn; world callouts step around it (step 2.5). */
    static boolean hudShown;
    static int hudX0, hudY0, hudX1, hudY1, hudGuiW = 1, hudGuiH = 1;
}
