package com.arcaneguilds.core.registry;

import com.arcaneguilds.block.RequestBoardBlock;
import com.arcaneguilds.block.ShapedIceBlock;

import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;

import java.util.function.Supplier;

public final class ModRegistry {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create("arcaneguilds", Registries.BLOCK);
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create("arcaneguilds", Registries.ITEM);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create("arcaneguilds", Registries.CREATIVE_MODE_TAB);
    public static final DeferredRegister<net.minecraft.world.entity.EntityType<?>> ENTITIES =
            DeferredRegister.create("arcaneguilds", Registries.ENTITY_TYPE);
    public static final DeferredRegister<net.minecraft.world.effect.MobEffect> MOB_EFFECTS =
            DeferredRegister.create("arcaneguilds", Registries.MOB_EFFECT);
    public static final DeferredRegister<net.minecraft.world.level.levelgen.structure.StructureType<?>> STRUCTURES =
            DeferredRegister.create("arcaneguilds", Registries.STRUCTURE_TYPE);
    public static final DeferredRegister<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> STRUCTURE_PIECES =
            DeferredRegister.create("arcaneguilds", Registries.STRUCTURE_PIECE);

    public static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS =
            DeferredRegister.create("arcaneguilds", Registries.MENU);
    /** A city shopkeeper's trades. */
    public static final dev.architectury.registry.registries.RegistrySupplier<net.minecraft.world.inventory.MenuType<com.arcaneguilds.land.TradeMenu>>
            TRADE_MENU = MENUS.register("trades", () -> dev.architectury.registry.menu.MenuRegistry.ofExtended(com.arcaneguilds.land.TradeMenu::read));

    /** The quest landmarks that turn up in the wild. */
    private static final DeferredRegister<net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType<?>> STRUCTURE_PLACEMENTS =
            DeferredRegister.create("arcaneguilds", Registries.STRUCTURE_PLACEMENT);
    public static final Supplier<net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType<com.arcaneguilds.quest.WildSpread>> WILD_SPREAD =
            STRUCTURE_PLACEMENTS.register("wild_spread", () -> () -> com.arcaneguilds.quest.WildSpread.CODEC);
    public static final Supplier<net.minecraft.world.level.levelgen.structure.StructureType<com.arcaneguilds.quest.WildLandmark>> WILD_LANDMARK =
            STRUCTURES.register("wild_landmark", () -> () -> com.arcaneguilds.quest.WildLandmark.CODEC);
    public static final Supplier<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> WILD_LANDMARK_PIECE =
            STRUCTURE_PIECES.register("wild_landmark", () -> (context, tag) -> new com.arcaneguilds.quest.WildLandmark.Piece(tag));

    /** Edolas E1.3: the X-Ball lets Earth Land magic work in Edolas. */
    public static final Supplier<net.minecraft.world.effect.MobEffect> X_BALL_EFFECT =
            MOB_EFFECTS.register("x_ball", com.arcaneguilds.world.edolas.XBallEffect::new);
    /** The gem shop's own item: buffs that only work away from other players (see com.arcaneguilds.gem.Wayfarer). */
    public static final Supplier<Item> WAYFARERS_LACRIMA = ITEMS.register("wayfarers_lacrima", () -> new com.arcaneguilds.gem.WayfarerItem(
            new Item.Properties().stacksTo(1).fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC)));

    public static final Supplier<Item> X_BALL =
            ITEMS.register("x_ball", () -> new com.arcaneguilds.world.edolas.XBallItem(
                    new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.RARE)));

    /** The solid, invisible columns of an Ice-Make: Shield wall (not blocks: magic never changes terrain). */
    public static final Supplier<net.minecraft.world.entity.EntityType<com.arcaneguilds.magic.IceWallPart>>
            ICE_WALL =
                    ENTITIES.register(
                            "ice_wall",
                            () ->
                                    net.minecraft.world.entity.EntityType.Builder
                                            .<com.arcaneguilds.magic.IceWallPart>of(
                                                    com.arcaneguilds.magic.IceWallPart::new,
                                                    net.minecraft.world.entity.MobCategory.MISC)
                                            .sized(
                                                    com.arcaneguilds.magic.IceWallPart.SIZE,
                                                    (float) (2 * com.arcaneguilds.magic.IceGuard.HEIGHT))
                                            .noSave()
                                            .noSummon()
                                            .fireImmune()
                                            .clientTrackingRange(8)
                                            .updateInterval(20)
                                            .build("ice_wall"));

    /** The solid, invisible columns of the grounded walls (Iron Rock Wall, Solid Script: Guard): 2 blocks tall, like the ice wall. */
    public static final Supplier<net.minecraft.world.entity.EntityType<com.arcaneguilds.magic.IceWallPart>>
            ROCK_WALL =
                    ENTITIES.register(
                            "rock_wall",
                            () ->
                                    net.minecraft.world.entity.EntityType.Builder
                                            .<com.arcaneguilds.magic.IceWallPart>of(
                                                    com.arcaneguilds.magic.IceWallPart::new,
                                                    net.minecraft.world.entity.MobCategory.MISC)
                                            .sized(
                                                    com.arcaneguilds.magic.IceWallPart.SIZE,
                                                    (float) (2 * com.arcaneguilds.magic.Casting.ROCK_HALF_HEIGHT))
                                            .noSave()
                                            .noSummon()
                                            .fireImmune()
                                            .clientTrackingRange(8)
                                            .updateInterval(20)
                                            .build("rock_wall"));

    // Preserve saved stacks and registry IDs as ordinary inert items.
    static {
        for (String id :
                java.util.List.of(
                        "ember_staff",
                        "tide_staff",
                        "gale_staff",
                        "terra_staff",
                        "storm_staff",
                        "frost_staff",
                        "silver_star_key",
                        "golden_star_key",
                        "dragon_lacrima"))
            ITEMS.register(id, () -> new Item(new Item.Properties().stacksTo(1)));
    }

    /** Edolas E1.6: dropped by a Rift Guardian; three different ones open the Anima Gate. */
    public static final Supplier<Item> ANIMA_FRAGMENT =
            ITEMS.register("anima_fragment", () -> new com.arcaneguilds.world.edolas.AnimaFragmentItem(
                    new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));

    public static final java.util.Map<String, Supplier<Item>> FOCI =
            new java.util.LinkedHashMap<>();

    private static final java.util.List<String> FOCUS_IDS = java.util.List.of(
            "heavens_wheel_blade",
            "cana_magic_deck",
            "alzack_focus",
            "bisca_focus",
            "celestial_key_leo",
            "celestial_key_aquarius",
            "seith_dolls",
            "edolas_staff_bundle",
            "archenemy_sword");

    static {
        for (String focus : FOCUS_IDS)
            FOCI.put(focus, ITEMS.register(focus, () -> new Item(new Item.Properties().stacksTo(1))));
    }

    public static final Supplier<ShapedIceBlock> SHAPED_ICE =
            BLOCKS.register(
                    "shaped_ice",
                    () ->
                            new ShapedIceBlock(
                                    Properties.of()
                                            .mapColor(MapColor.ICE)
                                            .strength(0.5F)
                                            .friction(0.98F)
                                            .sound(SoundType.GLASS)
                                            .noOcclusion()
                                            .noLootTable()
                                            .isValidSpawn((s, l, p, e) -> false)
                                            .isRedstoneConductor((s, l, p) -> false)
                                            .isSuffocating((s, l, p) -> false)
                                            .isViewBlocking((s, l, p) -> false)));
    public static final Supplier<RequestBoardBlock> REQUEST_BOARD =
            BLOCKS.register(
                    "request_board",
                    () ->
                            new RequestBoardBlock(
                                    Properties.ofFullCopy(
                                            net.minecraft.world.level.block.Blocks.OAK_PLANKS)));
    public static final Supplier<BlockItem> REQUEST_BOARD_ITEM =
            ITEMS.register(
                    "request_board",
                    () -> new BlockItem(REQUEST_BOARD.get(), new Item.Properties()));
    /** The big board of pinned requests every new guild gets; nothing but its own item comes from it. */
    public static final Supplier<com.arcaneguilds.block.QuestBoardBlock> QUEST_BOARD =
            BLOCKS.register(
                    "quest_board",
                    () ->
                            new com.arcaneguilds.block.QuestBoardBlock(
                                    Properties.of()
                                            .mapColor(MapColor.WOOD)
                                            .strength(2.0F, 1200.0F)
                                            .sound(SoundType.WOOD)
                                            .noOcclusion()
                                            .noLootTable()
                                            .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final Supplier<BlockItem> QUEST_BOARD_ITEM =
            ITEMS.register(
                    "quest_board",
                    () -> new BlockItem(QUEST_BOARD.get(), new Item.Properties().stacksTo(16)));
    /**
     * Step 2.6: where mages change their move loadout until Brad's guild hall exists. Ops place it
     * (creative tab only, no recipe); it glows softly and can't be pushed by pistons.
     */
    public static final Supplier<net.minecraft.world.level.block.Block> LOADOUT_LACRIMA =
            BLOCKS.register(
                    "loadout_lacrima",
                    () ->
                            new net.minecraft.world.level.block.Block(
                                    Properties.of()
                                            .mapColor(MapColor.COLOR_CYAN)
                                            .strength(3.0F, 1200.0F)
                                            .sound(SoundType.AMETHYST)
                                            .lightLevel(s -> 9)
                                            .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final Supplier<BlockItem> LOADOUT_LACRIMA_ITEM =
            ITEMS.register(
                    "loadout_lacrima",
                    () -> new BlockItem(LOADOUT_LACRIMA.get(), new Item.Properties()));
    /** Step S1.8: the Celestial Gate, a physical gate to the Spirit World (crafted; glows; pistons can't move it). */
    public static final Supplier<com.arcaneguilds.block.CelestialGateBlock> CELESTIAL_GATE =
            BLOCKS.register(
                    "celestial_gate",
                    () ->
                            new com.arcaneguilds.block.CelestialGateBlock(
                                    Properties.of()
                                            .mapColor(MapColor.GOLD)
                                            .strength(4.0F, 1200.0F)
                                            .sound(SoundType.AMETHYST)
                                            .lightLevel(s -> 11)
                                            .noOcclusion()
                                            .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final Supplier<BlockItem> CELESTIAL_GATE_ITEM =
            ITEMS.register(
                    "celestial_gate",
                    () -> new BlockItem(CELESTIAL_GATE.get(), new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    /** The starlight in the ring of the Gate of Keys, the way into the Spirit World. No item: only the gate has it. */
    public static final Supplier<com.arcaneguilds.block.StarVeilBlock> STAR_VEIL =
            BLOCKS.register(
                    "star_veil",
                    () ->
                            new com.arcaneguilds.block.StarVeilBlock(
                                    Properties.of()
                                            .mapColor(MapColor.COLOR_PURPLE)
                                            .strength(-1.0F, 3600000.0F)
                                            .sound(SoundType.AMETHYST)
                                            .lightLevel(s -> 10)
                                            .noCollission()
                                            .noOcclusion()
                                            .noLootTable()
                                            .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    /** Step 2.7: teaches one move to a mage of its magic; tradeable; ops give them (no creative tab entry). */
    public static final Supplier<Item> SPELL_SCROLL =
            ITEMS.register(
                    "spell_scroll",
                    () -> new com.arcaneguilds.magic.item.SpellScrollItem(
                            new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    /** The Mage's Guidebook: opens the Guide tab. New mages get one; crafted from a book and a feather. */
    public static final Supplier<Item> GUIDEBOOK =
            ITEMS.register("guidebook", () -> new com.arcaneguilds.core.guide.GuidebookItem(
                    new Item.Properties().stacksTo(1)));
    // ---- Step 3.2: Lost Magic teachers and their items ----
    public static final Supplier<net.minecraft.world.entity.EntityType<com.arcaneguilds.magic.LostTeacher>>
            DRAGON_TEACHER = teacher("dragon_teacher", 4.0f, 7.0f),
            SHRINE_KEEPER = teacher("shrine_keeper", 1.0f, 3.4f),
            MIRROR_DEMON = teacher("mirror_demon", 0.6f, 1.8f);

    /** Step S1.4: the hosts of the Zodiac Isles. Never saved: the isles put them back when a player comes near. */
    public static final Supplier<net.minecraft.world.entity.EntityType<com.arcaneguilds.world.spirit.ZodiacHost>>
            ZODIAC_HOST = ENTITIES.register("zodiac_host", () -> net.minecraft.world.entity.EntityType.Builder
                    .<com.arcaneguilds.world.spirit.ZodiacHost>of(com.arcaneguilds.world.spirit.ZodiacHost::new,
                            net.minecraft.world.entity.MobCategory.MISC)
                    .sized(0.7f, 2.4f).nameTagOffset(3.3f).noSave()     // over the halo
                    .fireImmune().clientTrackingRange(10).build("zodiac_host"));

    /** Step 4.8b: a Celestial mage's spirit companion. Never saved: SpiritCompanions calls it out again. */
    public static final Supplier<net.minecraft.world.entity.EntityType<com.arcaneguilds.magic.SpiritCompanion>>
            SPIRIT_COMPANION = ENTITIES.register("spirit_companion", () -> net.minecraft.world.entity.EntityType.Builder
                    .<com.arcaneguilds.magic.SpiritCompanion>of(com.arcaneguilds.magic.SpiritCompanion::new,
                            net.minecraft.world.entity.MobCategory.MISC)
                    .sized(0.8f, 1.9f).noSave().noSummon().fireImmune().clientTrackingRange(10).build("spirit_companion"));

    /** Step T1.4: the gate bosses of Tartaros. Never saved: GateBosses raises one when someone enters its arena. */
    public static final Supplier<net.minecraft.world.entity.EntityType<com.arcaneguilds.world.tartaros.GateDemon>>
            GATE_DEMON = ENTITIES.register("gate_demon", () -> net.minecraft.world.entity.EntityType.Builder
                    .<com.arcaneguilds.world.tartaros.GateDemon>of(com.arcaneguilds.world.tartaros.GateDemon::new,
                            net.minecraft.world.entity.MobCategory.MISC)
                    .sized(1.2f, 3.2f).nameTagOffset(4.7f).noSave()     // over the horns and crowns
                    .fireImmune().clientTrackingRange(10).build("gate_demon"));

    /** Step 4.3: quest givers. Saved with the world where staff put them ({@code /fc quest npc <id>}). */
    public static final Supplier<net.minecraft.world.entity.EntityType<com.arcaneguilds.quest.QuestNpc>>
            QUEST_NPC = ENTITIES.register("quest_npc", () -> net.minecraft.world.entity.EntityType.Builder
                    .<com.arcaneguilds.quest.QuestNpc>of(com.arcaneguilds.quest.QuestNpc::new,
                            net.minecraft.world.entity.MobCategory.MISC)
                    .sized(0.6f, 1.95f).fireImmune().clientTrackingRange(10).build("quest_npc"));

    /** The people of Fiore's towns. Never saved: TownLife brings them out while players are near. */
    public static final Supplier<net.minecraft.world.entity.EntityType<com.arcaneguilds.quest.Townsperson>>
            TOWNSPERSON = ENTITIES.register("townsperson", () -> net.minecraft.world.entity.EntityType.Builder
                    .<com.arcaneguilds.quest.Townsperson>of(com.arcaneguilds.quest.Townsperson::new,
                            net.minecraft.world.entity.MobCategory.MISC)
                    .sized(0.6f, 1.95f).noSave().fireImmune().clientTrackingRange(6).build("townsperson"));

    /** People beside the roads: farmers, innkeepers, peddlers, travellers. Saved with the land they were made with. */
    public static final Supplier<net.minecraft.world.entity.EntityType<com.arcaneguilds.quest.Wayfarer>>
            WAYFARER = ENTITIES.register("wayfarer", () -> net.minecraft.world.entity.EntityType.Builder
                    .<com.arcaneguilds.quest.Wayfarer>of(com.arcaneguilds.quest.Wayfarer::new,
                            net.minecraft.world.entity.MobCategory.MISC)
                    .sized(0.6f, 1.95f).fireImmune().clientTrackingRange(6).build("wayfarer"));

    /** Part 1: private story-battle warp portals (invisible to players without that live step or rematch). */
    public static final Supplier<net.minecraft.world.entity.EntityType<com.arcaneguilds.quest.StoryWarp>>
            STORY_WARP = ENTITIES.register("story_warp", () -> net.minecraft.world.entity.EntityType.Builder
                    .<com.arcaneguilds.quest.StoryWarp>of(com.arcaneguilds.quest.StoryWarp::new,
                            net.minecraft.world.entity.MobCategory.MISC)
                    .sized(1.6f, 2.4f).noSave().fireImmune().clientTrackingRange(10).build("story_warp"));

    /** Show-look: human story enemies on the player model with shaded skins and optional 3D extra layers. */
    public static final Supplier<net.minecraft.world.entity.EntityType<com.arcaneguilds.quest.StoryMage>>
            STORY_MAGE = ENTITIES.register("story_mage", () -> net.minecraft.world.entity.EntityType.Builder
                    .<com.arcaneguilds.quest.StoryMage>of(com.arcaneguilds.quest.StoryMage::new,
                            net.minecraft.world.entity.MobCategory.MONSTER)
                    .sized(0.6f, 1.95f).clientTrackingRange(10).build("story_mage"));

    /** The Magic Council's officers, who come for the wanted. */
    public static final Supplier<net.minecraft.world.entity.EntityType<com.arcaneguilds.law.RuneKnight>>
            RUNE_KNIGHT = ENTITIES.register("rune_knight", () -> net.minecraft.world.entity.EntityType.Builder
                    .<com.arcaneguilds.law.RuneKnight>of(com.arcaneguilds.law.RuneKnight::new,
                            net.minecraft.world.entity.MobCategory.MISC)
                    .sized(0.6f, 1.95f).noSave().clientTrackingRange(10).build("rune_knight"));

    /** The holograms over the nine seats of the Magic Council. Never saved. */
    public static final Supplier<net.minecraft.world.entity.EntityType<com.arcaneguilds.law.SeatHologram>>
            SEAT_HOLOGRAM = ENTITIES.register("seat_hologram", () -> net.minecraft.world.entity.EntityType.Builder
                    .<com.arcaneguilds.law.SeatHologram>of(com.arcaneguilds.law.SeatHologram::new,
                            net.minecraft.world.entity.MobCategory.MISC)
                    .sized(1f, 4.4f).noSave().fireImmune().clientTrackingRange(5).updateInterval(20).build("seat_hologram"));

    /** The soldiers a gate demon of Tartaros calls to its fight. Never saved. */
    public static final Supplier<net.minecraft.world.entity.EntityType<com.arcaneguilds.world.tartaros.CubeGuard>>
            CUBE_GUARD = ENTITIES.register("cube_guard", () -> net.minecraft.world.entity.EntityType.Builder
                    .<com.arcaneguilds.world.tartaros.CubeGuard>of(com.arcaneguilds.world.tartaros.CubeGuard::new,
                            net.minecraft.world.entity.MobCategory.MONSTER)
                    .sized(0.6f, 1.95f).noSave().fireImmune().clientTrackingRange(10).build("cube_guard"));

    /** People and things in quest scenes (QuestScenes): suspects, prisoners, clues. Never saved. */
    public static final Supplier<net.minecraft.world.entity.EntityType<com.arcaneguilds.quest.SceneMage>>
            SCENE_MAGE = ENTITIES.register("scene_mage", () -> net.minecraft.world.entity.EntityType.Builder
                    .<com.arcaneguilds.quest.SceneMage>of(com.arcaneguilds.quest.SceneMage::new,
                            net.minecraft.world.entity.MobCategory.MISC)
                    .sized(0.6f, 1.95f).noSave().clientTrackingRange(10).build("scene_mage"));
    public static final Supplier<net.minecraft.world.entity.EntityType<com.arcaneguilds.quest.SceneProp>>
            SCENE_PROP = ENTITIES.register("scene_prop", () -> net.minecraft.world.entity.EntityType.Builder
                    .<com.arcaneguilds.quest.SceneProp>of(com.arcaneguilds.quest.SceneProp::new,
                            net.minecraft.world.entity.MobCategory.MISC)
                    .sized(0.9f, 1f).noSave().fireImmune().clientTrackingRange(8).build("scene_prop"));

    /** Show-look: custom low-poly beasts, demons, and dragons for story fights. */
    public static final Supplier<net.minecraft.world.entity.EntityType<com.arcaneguilds.quest.StoryBeast>>
            STORY_BEAST = ENTITIES.register("story_beast", () -> net.minecraft.world.entity.EntityType.Builder
                    .<com.arcaneguilds.quest.StoryBeast>of(com.arcaneguilds.quest.StoryBeast::new,
                            net.minecraft.world.entity.MobCategory.MONSTER)
                    .sized(1.4f, 2.8f).clientTrackingRange(12).build("story_beast"));

    /** The engine and the carriages of the Fiore Railway's trains. */
    public static final dev.architectury.registry.registries.RegistrySupplier<net.minecraft.world.entity.EntityType<com.arcaneguilds.quest.RailCar>>
            RAIL_CAR = ENTITIES.register("rail_car", () -> net.minecraft.world.entity.EntityType.Builder
                    .<com.arcaneguilds.quest.RailCar>of(com.arcaneguilds.quest.RailCar::new,
                            net.minecraft.world.entity.MobCategory.MISC)
                    .sized(4.5f, 4.5f).noSave().fireImmune().clientTrackingRange(12).updateInterval(1).build("rail_car"));

    private static Supplier<net.minecraft.world.entity.EntityType<com.arcaneguilds.magic.LostTeacher>> teacher(
            String id, float width, float height) {
        return ENTITIES.register(id, () -> net.minecraft.world.entity.EntityType.Builder
                .<com.arcaneguilds.magic.LostTeacher>of(com.arcaneguilds.magic.LostTeacher::new,
                        net.minecraft.world.entity.MobCategory.MISC)
                .sized(width, height).fireImmune().clientTrackingRange(10).build(id));
    }

    public static final java.util.List<String> LACRIMA_ELEMENTS =
            java.util.List.of("fire", "iron", "sky", "lightning", "white", "shadow", "poison");
    public static final java.util.List<String> TOME_MAGICS =
            java.util.List.of("crash", "memory_make", "arc_of_time", "arc_of_embodiment");
    public static final java.util.List<String> MEMENTOS = java.util.List.of(
            "fire_dragon", "iron_dragon", "sky_dragon", "lightning_dragon", "white_dragon", "shadow_dragon",
            "poison_dragon", "sky_god", "lightning_god", "fire_god", "ice_devil");
    public static final java.util.Map<String, Supplier<Item>> LOST_ITEMS = new java.util.LinkedHashMap<>();

    static {
        for (String el : LACRIMA_ELEMENTS)
            LOST_ITEMS.put("dragon_lacrima_" + el, ITEMS.register("dragon_lacrima_" + el, () ->
                    new com.arcaneguilds.magic.LostItem(com.arcaneguilds.magic.LostItem.Kind.LACRIMA, el,
                            new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC))));
        for (String m : TOME_MAGICS)
            LOST_ITEMS.put("lost_tome_" + m, ITEMS.register("lost_tome_" + m, () ->
                    new com.arcaneguilds.magic.LostItem(com.arcaneguilds.magic.LostItem.Kind.TOME,
                            "arcaneguilds:" + m + "_tome",
                            new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC))));
        for (String t : MEMENTOS)
            LOST_ITEMS.put("teacher_memento_" + t, ITEMS.register("teacher_memento_" + t, () ->
                    new com.arcaneguilds.magic.LostItem.Memento(t,
                            new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE))));
    }

    public static final Supplier<Item> BACKPACK = ITEMS.register("backpack", com.arcaneguilds.magic.gear.BackpackItem::new);

    /** Step 4.7 (Evan, Dec 19): found / quest armour comes in sealed caches, one per rarity. */
    /** Evan (Dec 20): FairyCraft armour pieces, one item per slot; the set is stored on the stack. */
    public static final java.util.Map<com.arcaneguilds.magic.kit.ArmourCatalog.Slot, Supplier<Item>> FAIRY_ARMOUR =
            new java.util.EnumMap<>(com.arcaneguilds.magic.kit.ArmourCatalog.Slot.class);

    static {
        for (var slot : com.arcaneguilds.magic.kit.ArmourCatalog.Slot.values())
            FAIRY_ARMOUR.put(slot, ITEMS.register("fairy_armour_" + slot.id(), () ->
                    new com.arcaneguilds.magic.gear.FairyArmourItem(slot, new Item.Properties().stacksTo(1))));
    }

    public static final java.util.Map<com.arcaneguilds.magic.kit.ArsenalEntry.Rarity, Supplier<Item>> ARMOUR_CACHES =
            new java.util.EnumMap<>(com.arcaneguilds.magic.kit.ArsenalEntry.Rarity.class);

    static {
        for (var r : com.arcaneguilds.magic.kit.ArsenalEntry.Rarity.values()) {
            var vanilla = switch (r) {
                case COMMON -> net.minecraft.world.item.Rarity.COMMON;
                case UNCOMMON -> net.minecraft.world.item.Rarity.UNCOMMON;
                case RARE -> net.minecraft.world.item.Rarity.RARE;
                case EPIC, LEGENDARY -> net.minecraft.world.item.Rarity.EPIC;
            };
            String name = "armour_cache_" + r.name().toLowerCase(java.util.Locale.ROOT);
            ARMOUR_CACHES.put(r, ITEMS.register(name, () ->
                    new com.arcaneguilds.magic.ArmourCache(r, new Item.Properties().stacksTo(16).rarity(vanilla))));
        }
    }

    /** What bosses drop to upgrade armour with: the usual material of each family and its rare one. */
    public static final java.util.Map<com.arcaneguilds.magic.ArmourUpgrades.Family, java.util.List<Supplier<Item>>> BOSS_MATERIALS =
            new java.util.EnumMap<>(com.arcaneguilds.magic.ArmourUpgrades.Family.class);

    static {
        for (var f : com.arcaneguilds.magic.ArmourUpgrades.Family.values()) BOSS_MATERIALS.put(f, java.util.List.of(
                ITEMS.register(f.ids()[0], () -> new com.arcaneguilds.magic.BossMaterial(f, new Item.Properties().rarity(net.minecraft.world.item.Rarity.UNCOMMON))),
                ITEMS.register(f.ids()[1], () -> new com.arcaneguilds.magic.BossMaterial(f, new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC)))));
    }

    /** Leads to something buried in the wild. */
    public static final Supplier<Item> TREASURE_MAP = ITEMS.register("treasure_map", () -> new com.arcaneguilds.quest.TreasureMap(new Item.Properties().stacksTo(16)));
    /** Off a Bramble Stag, once in a while: a hunter's trophy. */
    public static final Supplier<Item> BRAMBLE_ANTLER = ITEMS.register("bramble_antler", () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    /** Warms in the bag and hatches into a pet. */
    public static final Supplier<Item> MYSTERY_EGG = ITEMS.register("mystery_egg", () -> new com.arcaneguilds.pet.MysteryEgg(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));

    /** Ten of each on a server, numbered. */
    public static final java.util.Map<com.arcaneguilds.relic.Relic, Supplier<Item>> RELICS = new java.util.EnumMap<>(com.arcaneguilds.relic.Relic.class);

    static {
        for (var r : com.arcaneguilds.relic.Relic.values())
            RELICS.put(r, ITEMS.register("relic_" + r.id(), () -> new com.arcaneguilds.relic.RelicItem(r, new Item.Properties().stacksTo(1).fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC))));
    }

    /** Five torn pieces make a map to a vault that opens once. */
    public static final Supplier<Item> VAULT_MAP = ITEMS.register("vault_map", () -> new com.arcaneguilds.quest.VaultMap(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final java.util.Map<com.arcaneguilds.quest.MapPiece.Part, Supplier<Item>> MAP_PIECES = new java.util.EnumMap<>(com.arcaneguilds.quest.MapPiece.Part.class);

    static {
        for (var part : com.arcaneguilds.quest.MapPiece.Part.values())
            MAP_PIECES.put(part, ITEMS.register("map_piece_" + (part.ordinal() + 1), () -> new com.arcaneguilds.quest.MapPiece(part, new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.UNCOMMON))));
    }

    /** Strong against monsters, each with a catch. */
    public static final java.util.Map<com.arcaneguilds.curse.Curse, Supplier<Item>> CURSES = new java.util.EnumMap<>(com.arcaneguilds.curse.Curse.class);

    static {
        for (var c : com.arcaneguilds.curse.Curse.values())
            CURSES.put(c, ITEMS.register("curse_" + c.id(), () -> new com.arcaneguilds.curse.CurseItem(c, new Item.Properties().stacksTo(1).fireResistant().rarity(net.minecraft.world.item.Rarity.RARE))));
    }

    /** Step 4.9: school magic items come in sealed satchels, one per rarity. */
    public static final java.util.Map<com.arcaneguilds.magic.kit.ArsenalEntry.Rarity, Supplier<Item>> ITEM_SATCHELS =
            new java.util.EnumMap<>(com.arcaneguilds.magic.kit.ArsenalEntry.Rarity.class);

    static {
        for (var r : com.arcaneguilds.magic.kit.ArsenalEntry.Rarity.values()) {
            var vanilla = switch (r) {
                case COMMON -> net.minecraft.world.item.Rarity.COMMON;
                case UNCOMMON -> net.minecraft.world.item.Rarity.UNCOMMON;
                case RARE -> net.minecraft.world.item.Rarity.RARE;
                case EPIC, LEGENDARY -> net.minecraft.world.item.Rarity.EPIC;
            };
            String name = "item_satchel_" + r.name().toLowerCase(java.util.Locale.ROOT);
            ITEM_SATCHELS.put(r, ITEMS.register(name, () ->
                    new com.arcaneguilds.magic.ItemSatchel(r, new Item.Properties().stacksTo(16).rarity(vanilla))));
        }
    }

    public static final Supplier<CreativeModeTab> TAB =
            TABS.register(
                    "main",
                    () ->
                            CreativeTabRegistry.create(
                                    builder ->
                                            builder.title(
                                                            Component.translatable(
                                                                    "itemGroup.arcaneguilds"))
                                                    .icon(
                                                            () ->
                                                                    new ItemStack(
                                                                            REQUEST_BOARD_ITEM
                                                                                    .get()))
                                                    .displayItems(
                                                            (params, out) -> {
                                                                out.accept(
                                                                        REQUEST_BOARD_ITEM.get());
                                                                out.accept(QUEST_BOARD_ITEM.get());
                                                                out.accept(
                                                                        LOADOUT_LACRIMA_ITEM.get());
                                                                out.accept(GUIDEBOOK.get());
                                                                out.accept(CELESTIAL_GATE_ITEM.get());
                                                                LOST_ITEMS.values().forEach(i -> out.accept(i.get()));
                                                                out.accept(BACKPACK.get());
                                                                ARMOUR_CACHES.values().forEach(i -> out.accept(i.get()));
                                                                BOSS_MATERIALS.values().forEach(l -> l.forEach(i -> out.accept(i.get())));
                                                                out.accept(TREASURE_MAP.get());
                                                                out.accept(BRAMBLE_ANTLER.get());
                                                                out.accept(MYSTERY_EGG.get());
                                                                ITEM_SATCHELS.values().forEach(i -> out.accept(i.get()));
                                                                com.arcaneguilds.crate.CrateRegistry.ITEMS.values().forEach(i -> out.accept(i.get()));
                                                                com.arcaneguilds.crate.CrateRegistry.PODIUM_ITEMS.values().forEach(i -> out.accept(i.get()));
                                                                com.arcaneguilds.crate.CrateRegistry.KEYS.values().forEach(i -> out.accept(i.get()));
                                                                com.arcaneguilds.crate.CrateRegistry.FRAGMENTS.values().forEach(i -> out.accept(i.get()));
                                                                out.accept(WAYFARERS_LACRIMA.get());
                                                                out.accept(ANIMA_FRAGMENT.get());
                                                                out.accept(X_BALL.get());
                                                                com.arcaneguilds.world.edolas.terrain.EdolasTerrain.tabItems()
                                                                        .forEach(i -> out.accept(i.get()));
                                                                com.arcaneguilds.world.edolas.lacrima.EdolasRegistry.tabItems()
                                                                        .forEach(i -> out.accept(i.get()));
                                                                com.arcaneguilds.world.edolas.vehicle.VehicleRegistry.tabItems()
                                                                        .forEach(i -> out.accept(i.get()));
                                                                out.accept(com.arcaneguilds.world.edolas.hall.HallRegistry.GUILD_SIGIL.get());
                                                                com.arcaneguilds.world.edolas.parkour.ParkourRegistry.tabItems()
                                                                        .forEach(i -> out.accept(i.get()));
                                                                out.accept(com.arcaneguilds.world.edolas.station.StationRegistry.STATION_ITEM.get());
                                                                com.arcaneguilds.world.edolas.wanted.WantedRegistry.tabItems()
                                                                        .forEach(i -> out.accept(i.get()));
                                                                com.arcaneguilds.world.edolas.arms.ArmsRegistry.tabItems()
                                                                        .forEach(i -> out.accept(i.get()));
                                                                com.arcaneguilds.world.edolas.mobs.MobsRegistry.tabItems()
                                                                        .forEach(i -> out.accept(i.get()));
                                                                com.arcaneguilds.quest.WildMobs.tabItems()
                                                                        .forEach(i -> out.accept(i.get()));
                                                                com.arcaneguilds.world.edolas.raid.RaidRegistry.set()
                                                                        .forEach(i -> out.accept(i.get()));
                                                                out.accept(com.arcaneguilds.world.edolas.counterpart.CounterpartRegistry.MIRROR_CHARM.get());
                                                            })));

    private ModRegistry() {}

    public static void register() {
        com.arcaneguilds.world.edolas.lacrima.EdolasRegistry.init();
        com.arcaneguilds.world.edolas.vehicle.VehicleRegistry.init();
        com.arcaneguilds.world.edolas.hall.HallRegistry.init();
        com.arcaneguilds.world.edolas.terrain.EdolasTerrain.init();
        com.arcaneguilds.world.edolas.parkour.ParkourRegistry.init();
        com.arcaneguilds.world.edolas.station.StationRegistry.init();
        com.arcaneguilds.world.edolas.wanted.WantedRegistry.init();
        com.arcaneguilds.world.edolas.arms.ArmsRegistry.init();
        com.arcaneguilds.world.edolas.mobs.MobsRegistry.init();
        com.arcaneguilds.quest.WildMobs.init();
        com.arcaneguilds.world.edolas.counterpart.CounterpartRegistry.init();
        com.arcaneguilds.world.edolas.boss.BossRegistry.init();
        com.arcaneguilds.world.edolas.raid.RaidRegistry.init();
        com.arcaneguilds.crate.CrateRegistry.init();  // before BLOCKS and ITEMS register: it adds to them
        BLOCKS.register();
        ITEMS.register();
        ENTITIES.register();
        com.arcaneguilds.crate.CrateRegistry.registerLast();
        STRUCTURES.register();
        STRUCTURE_PIECES.register();
        STRUCTURE_PLACEMENTS.register();
        MOB_EFFECTS.register();
        MENUS.register();
        TABS.register();
    }
}
