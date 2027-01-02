package com.arcaneguilds.quest;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.land.Land;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.quest.QuestCatalog.Quest;
import com.arcaneguilds.quest.QuestCatalog.Role;
import com.arcaneguilds.quest.QuestCatalog.Task;
import com.arcaneguilds.quest.QuestCatalog.TaskType;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Quest steps that are more than a fight ({@link TaskType#SCENE}): clues to find, suspects to question, a prisoner to walk
 * to the wagon, a camp to sneak through, a relic to seal, people to bring in alive, evidence to save from the fire, a captive
 * to free, ground to hold against waves of crooks or beasts. A scene
 * stands wherever the mage is in the open, belongs to them and their party, builds nothing, and is gone when they are.
 * Magic Council missions ({@link CouncilMissions}) are made of these, and so are the jobs of dark guilds ({@link DarkJobs}),
 * where the Rune Knights are the ones to get past.
 */
public final class QuestScenes {
    private QuestScenes() {}

    /** What a scene step can be: its {@code target}. */
    public static final Set<String> KINDS = Set.of("clues", "accuse", "escort", "sneak", "seal", "arrest", "crates", "vault", "smuggle", "rescue", "hold", "horde");
    /** Those in which there is always a fight. */
    static final Set<String> FIGHTS = Set.of("escort", "seal", "arrest", "rescue", "hold", "horde");
    /** Who stands in the way of a dark guild's jobs. */
    static final List<QuestGen.Foe> KNIGHTS = List.of(QuestGen.Foe.mage("rune_knight", "helm,shoulder,tabard,sword", "Rune Knights", "runes"),
            QuestGen.Foe.mage("rune_knight", "helm,shoulder,tabard,glaive", "Rune Knights", "holy"));
    /** Scenes move every so many ticks. */
    static final int STEP = 4;
    /** Whoever goes further than this from a scene leaves it. */
    private static final double AWAY = 110;

    private static final Map<String, Scene> SCENES = new HashMap<>();
    /** Missions that went wrong on the way: whoever has them earns less trust for it. */
    private static final Set<String> SLOPPY = new HashSet<>();
    private static final Map<UUID, Long> SQUAD_READY = new HashMap<>();

    /** Whether something went wrong in a mage's mission: seen by the guards, the wrong one accused. Forgotten once it is asked. */
    static boolean sloppy(ServerPlayer p, String quest) {
        return SLOPPY.remove(p.getUUID() + "|" + quest);
    }

    private static @Nullable Scene of(ServerPlayer p, Quest q, int step) {
        for (var m : Party.nearby(p)) {
            var s = SCENES.get(m.getUUID() + "|" + q.id() + "|" + step);
            if (s != null && !s.over && s.level == p.serverLevel() && s.sameRoute(p)) return s;
        }
        return null;
    }

    /**
     * Every second while a scene is a mage's next step: sets it up where they are, once they are out in the open. Only for the
     * quest they follow, so the scenes of two missions never mix.
     */
    static void check(ServerPlayer p, Quest q, int step, Task t, int done) {
        if (!(q.id() + "#" + step).equals(Quests.trackedStep(p))) return;
        var s = of(p, q, step);
        if (s != null) {
            s.seen = p.server.getTickCount();
            return;
        }
        var level = p.serverLevel();
        boolean slow = p.server.getTickCount() % 100 < 20;
        if (level.dimension() != Level.OVERWORLD || p.isSpectator() || !p.isAlive()) return;
        if (QuestWorld.calm(level, p.blockPosition()) || Land.claimOwner(level, p.blockPosition()) != null || Land.zoneType(p) != null) {
            if (slow) p.displayClientMessage(Component.literal(q.title() + ": this happens outside. Head out into the open."), true);
            return;
        }
        var fresh = make(p, q, step, t, done);
        if (fresh.begin(p)) {
            var old = SCENES.put(fresh.key, fresh);
            if (old != null) old.end();
            Quests.changed(p);
        } else {
            fresh.end();
            if (slow) p.displayClientMessage(Component.literal(q.title() + ": there is no room for it here. Find more open ground."), true);
        }
    }

    private static Scene make(ServerPlayer p, Quest q, int step, Task t, int done) {
        return switch (t.target()) {
            case "accuse" -> new Suspects(p, q, step, t, done);
            case "escort" -> new Escort(p, q, step, t, done);
            case "sneak" -> new Sneak(p, q, step, t, done);
            case "seal" -> new Seal(p, q, step, t, done);
            case "arrest" -> new Arrest(p, q, step, t, done);
            case "crates" -> new Crates(p, q, step, t, done);
            case "vault" -> new Vault(p, q, step, t, done);
            case "smuggle" -> new Smuggle(p, q, step, t, done);
            case "rescue" -> new Rescue(p, q, step, t, done);
            case "hold", "horde" -> {
                if (QuestFlow.STAGE_3.equals(q.id()) && step == 1 && QuestFlow.ROUTE_SEAL.equals(Quests.route(p, QuestFlow.STAGE_3))) {
                    var drumTask = new Task(TaskType.SCENE, "seal", t.need(), "Silence 3 guarded drum sites",
                            "Drum Site", t.role(), t.at(), t.scale(), t.tint(), t.fx(), t.style(), t.together(), t.look(), "minecraft:note_block");
                    yield new Seal(p, q, step, drumTask, done);
                }
                yield new Hold(p, q, step, t, done);
            }
            default -> new Clues(p, q, step, t, done);
        };
    }

    static void tick(MinecraftServer server) {
        long now = server.getTickCount();
        if (now % STEP != 0) return;
        if (!SCENES.isEmpty()) for (var s : List.copyOf(SCENES.values())) {
            var p = server.getPlayerList().getPlayer(s.owner);
            boolean gone = p == null || !p.isAlive() || p.serverLevel() != s.level || !s.sameRoute(p) || s.left(p, now);
            if (!gone && !s.over) s.tick(p);
            if (gone || s.over) {
                s.end();
                SCENES.values().remove(s);
                if (p != null) Quests.changed(p);
            }
        }
        if (now % 20 == 0) squads(server);
    }

    public static void clear() {
        SCENES.values().forEach(Scene::end);
        SCENES.clear();
        SLOPPY.clear();
        SQUAD_READY.clear();
    }

    /** Whether the scene of a step is under way for a mage, however far it has led them. */
    static boolean running(ServerPlayer p, Quest q, int step) {
        return of(p, q, step) != null;
    }

    /** Where the arrow points for a mage in a scene, or null. */
    static QuestPlaces.@Nullable Place goal(ServerPlayer p, Quest q, int step) {
        var s = of(p, q, step);
        var at = s == null ? null : s.goal(p);
        return at == null ? null : new QuestPlaces.Place(s.level.dimension(), at, 4);
    }

    /** The scene of the step a mage is on right now. Not their squad, nor what is left of the step before. */
    private static @Nullable Scene current(ServerPlayer p) {
        String step = Quests.trackedStep(p);
        return step == null ? null : SCENES.get(p.getUUID() + "|" + step.replace('#', '|'));
    }

    /** The people and things of the scene a mage is in, for tests and staff. */
    public static List<Entity> here(ServerPlayer p) {
        var s = current(p);
        return s == null ? List.of() : List.copyOf(s.here);
    }

    /** Everybody and everything that is around because of a mage's missions, their squad too, for tests. */
    public static List<Entity> everybody(ServerPlayer p) {
        var out = new ArrayList<Entity>();
        for (var s : SCENES.values()) if (s.owner.equals(p.getUUID())) out.addAll(s.here);
        return out;
    }

    /** Whether the lock of the vault {@code p} is at would turn right now, for tests. */
    static boolean ripe(ServerPlayer p) {
        return current(p) instanceof Vault v && v.ripe();
    }

    /** Right-clicks somebody or something in a scene, as {@code p} would. */
    public static void click(ServerPlayer p, Entity e) {
        if (e instanceof SceneMage m && m.scene != null) m.scene.touch(p, m);
        else if (e instanceof SceneProp o && o.scene != null) o.scene.touch(p, o);
    }

    // ---- what every scene can do ----

    abstract static class Scene {
        final String key;
        final UUID owner;
        final Quest q;
        final int step, done;
        final Task t;
        final ServerLevel level;
        final BlockPos at;
        /** On the wrong side of the law. */
        final boolean dark;
        final List<Entity> here = new ArrayList<>();
        /** Foes this scene has called: they leave with it. */
        final List<Mob> foes = new ArrayList<>();
        long seen;
        int age;
        boolean over;

        // Snapshot the route before completion or abandonment clears the owner's saved choice.
        final String drumRoute;

        Scene(ServerPlayer p, Quest q, int step, Task t, int done) {
            drumRoute = QuestFlow.STAGE_3.equals(q.id()) && step == 1 ? Quests.route(p, q.id()) : null;
            this.key = p.getUUID() + "|" + q.id() + "|" + step;
            this.owner = p.getUUID();
            this.q = q;
            this.step = step;
            this.t = t;
            this.dark = DarkJobs.crooked(q.id());
            this.done = done;
            this.level = p.serverLevel();
            this.at = p.blockPosition();
            this.seen = p.server.getTickCount();
        }

        /** Sets the scene. False when there is no room for it. */
        abstract boolean begin(ServerPlayer p);

        void tick(ServerPlayer p) {
            age += STEP;
        }

        /** Somebody right-clicked one of its people or things; strangers can't. */
        final void touch(ServerPlayer p, Entity e) {
            if (over || p.isSpectator()) return;
            if (!mine(p)) {
                p.displayClientMessage(Component.literal(dark ? "Keep walking. You saw nothing." : "This belongs to somebody else's mission.").withStyle(ChatFormatting.GRAY), true);
                return;
            }
            use(p, e);
        }

        void use(ServerPlayer p, Entity e) {}

        /** How much of a blow at one of its people counts: 0 for none. */
        float hurt(SceneMage m, DamageSource source, float amount) {
            return 0;
        }

        BlockPos middle() {
            return at;
        }

        /** Whether it is over for this mage: too far off, or no longer their step. */
        boolean left(ServerPlayer p, long now) {
            return now - seen > 60 || p.distanceToSqr(Vec3.atCenterOf(middle())) > AWAY * AWAY;
        }

        /** Where the arrow points: by default the nearest thing or person of the scene. */
        @Nullable BlockPos goal(ServerPlayer p) {
            Entity best = null;
            for (var e : here) if (!e.isRemoved() && (best == null || e.distanceToSqr(p) < best.distanceToSqr(p))) best = e;
            return best == null ? null : best.blockPosition();
        }

        void end() {
            over = true;
            for (var e : here) e.discard();
            for (var f : foes) if (f.isAlive()) f.discard();
            here.clear();
            foes.clear();
        }

        private boolean sameRoute(ServerPlayer p) {
            return drumRoute == null || (Quests.active(p, q.id()) && drumRoute.equals(Quests.route(p, q.id())));
        }

        final boolean mine(ServerPlayer p) {
            if (!sameRoute(p)) return false;
            if (p.getUUID().equals(owner)) return true;
            var party = com.arcaneguilds.land.Parties.of(owner);
            return party != null && party.members().contains(p.getUUID());
        }

        /** Counts for everybody in the party who is on this step (and matching route for Milestone C). */
        final void advance(int n) {
            var p = level.getServer().getPlayerList().getPlayer(owner);
            if (p == null) return;
            for (var m : Party.nearby(p))
                if (sameRoute(m) && Quests.active(m, q.id()) && Quests.current(q, Quests.progress(m, q.id())) == step)
                    Quests.advance(m, q, step, n);
        }

        final void sloppy() {
            var p = level.getServer().getPlayerList().getPlayer(owner);
            if (p != null) for (var m : Party.nearby(p)) SLOPPY.add(m.getUUID() + "|" + q.id());
        }

        final void say(String text, ChatFormatting colour) {
            for (var p : level.players()) if (mine(p) && p.distanceToSqr(Vec3.atCenterOf(middle())) < AWAY * AWAY)
                p.sendSystemMessage(Component.literal(text).withStyle(colour));
        }

        final void bar(String text) {
            bar(Component.literal(text));
        }

        final void bar(Component text) {
            for (var p : level.players()) if (mine(p) && p.distanceToSqr(Vec3.atCenterOf(middle())) < 60 * 60)
                p.displayClientMessage(text, true);
        }

        final void sound(BlockPos at, SoundEvent s, float pitch) {
            level.playSound(null, at, s, SoundSource.PLAYERS, 1, pitch);
        }

        final SceneProp prop(String item, float size, String name, BlockPos at, int part) {
            var e = ModRegistry.SCENE_PROP.get().create(level);
            e.scene = this;
            e.part = part;
            e.show(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(item))), size);
            if (!name.isEmpty()) {
                e.setCustomName(Component.literal(name).withStyle(ChatFormatting.YELLOW));
                e.setCustomNameVisible(true);
            }
            e.setGlowingTag(true);
            e.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5);
            level.addFreshEntity(e);
            here.add(e);
            return e;
        }

        final SceneMage person(String look, String extra, String name, ChatFormatting colour, BlockPos at, int part) {
            var e = ModRegistry.SCENE_MAGE.get().create(level);
            e.scene = this;
            e.part = part;
            e.setLook(look, extra);
            e.setCustomName(Component.literal(name).withStyle(colour));
            e.setCustomNameVisible(true);
            e.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, level.random.nextFloat() * 360, 0);
            level.addFreshEntity(e);
            here.add(e);
            return e;
        }

        /** Calls ordinary foes of a kind somewhere near a spot. */
        final void call(ServerPlayer p, QuestGen.Foe kind, int count, BlockPos near, double from, double to) {
            for (int i = 0; i < count; i++) {
                var at = spot(level, near, from, to, false);
                if (at == null) continue;
                var foe = Quests.spawnFoe(level, new Task(TaskType.DEFEAT, kind.mob(), 1, "", "", Role.MINION, "", 1, -1, "", kind.style(), false, kind.look(), kind.extra()), q, owner, at);
                if (foe == null) continue;
                StoryFights.armQuest(foe, Quests.foeRating(p, q), Role.MINION, 1);
                foes.add(foe);
            }
        }

        final boolean fighting() {
            foes.removeIf(f -> !f.isAlive());
            return !foes.isEmpty();
        }

        final void puff(Entity e, ParticleOptions what, int n) {
            level.sendParticles(what, e.getX(), e.getY() + e.getBbHeight() / 2, e.getZ(), n, .35, .5, .35, .03);
        }
    }

    /**
     * Open ground at some distance, in what is loaded, on nobody's land. With {@code tidy} only at about the same height.
     * Where there is no ground at all, such as on a great deck or bridge, its floor will do, so that the quest can go on.
     */
    static @Nullable BlockPos spot(ServerLevel level, BlockPos middle, double from, double to, boolean tidy) {
        var ground = spot(level, middle, from, to, tidy, true);
        return ground != null ? ground : spot(level, middle, from, to, tidy, false);
    }

    private static @Nullable BlockPos spot(ServerLevel level, BlockPos middle, double from, double to, boolean tidy, boolean ground) {
        var r = level.getRandom();
        for (int i = 0; i < 40; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = from + r.nextDouble() * (to - from);
            int x = middle.getX() + (int) Math.round(Math.cos(a) * d), z = middle.getZ() + (int) Math.round(Math.sin(a) * d);
            if (!level.hasChunk(x >> 4, z >> 4)) continue;
            var at = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (Math.abs(at.getY() - middle.getY()) > (tidy ? 5 : 8 + d / 5) || !QuestWorld.standable(level, at) || ground && com.arcaneguilds.world.Ground.building(level, at) || QuestWorld.calm(level, at)
                    || Land.claimOwner(level, at) != null || Land.zoneType(level, at) != null) continue;
            return at;
        }
        return null;
    }

    // ---- clues ----

    /** Things left behind round a place. Each tells something about who did it ({@link CaseFile}). */
    private static final class Clues extends Scene {
        private static final String[] THINGS = {"minecraft:leather_boots", "minecraft:string", "minecraft:paper"};
        private final CaseFile file;

        Clues(ServerPlayer p, Quest q, int step, Task t, int done) {
            super(p, q, step, t, done);
            file = CaseFile.of(q.id());
        }

        @Override
        boolean begin(ServerPlayer p) {
            for (int i = done; i < t.need(); i++) {
                var at = spot(level, this.at, 9, 26, false);
                if (at == null) return false;
                prop(THINGS[i % THINGS.length], 1.4f, "", at, i);
            }
            say("Somebody left traces here. Look for the glow, and right-click what you find.", ChatFormatting.AQUA);
            return true;
        }

        @Override
        void use(ServerPlayer p, Entity e) {
            int i = e instanceof SceneProp o ? o.part : 0;
            here.remove(e);
            puff(e, ParticleTypes.END_ROD, 12);
            e.discard();
            sound(e.blockPosition(), SoundEvents.BOOK_PAGE_TURN, 1.2f);
            say("Clue: " + file.clue(i), ChatFormatting.YELLOW);
            advance(1);
            if (here.isEmpty()) over = true;
        }
    }

    // ---- suspects ----

    /** Three people, one of whom did it. A click hears them out, sneaking and clicking accuses. */
    private static final class Suspects extends Scene {
        private final CaseFile file;

        Suspects(ServerPlayer p, Quest q, int step, Task t, int done) {
            super(p, q, step, t, done);
            file = CaseFile.of(q.id());
        }

        @Override
        boolean begin(ServerPlayer p) {
            var middle = spot(level, at, 5, 12, true);
            if (middle == null) return false;
            for (int i = 0; i < file.suspects().size(); i++) {
                var s = file.suspects().get(i);
                var at = i == 0 ? middle : spot(level, middle, 2.5, 4.5, true);
                if (at == null) return false;
                person(s.look(), "", s.title(), ChatFormatting.WHITE, at, i);
            }
            say("Three people could have done it. Right-click one to hear them out. Sneak and right-click to arrest the one who did it.", ChatFormatting.AQUA);
            for (int i = 0; i < t.need() + 2; i++) say("Clue: " + file.clue(i), ChatFormatting.YELLOW);
            return true;
        }

        @Override
        void tick(ServerPlayer p) {
            super.tick(p);
            for (var e : here) if (e instanceof SceneMage m) m.getLookControl().setLookAt(p);
        }

        @Override
        float hurt(SceneMage m, DamageSource source, float amount) {
            if (source.getEntity() instanceof ServerPlayer p) p.displayClientMessage(Component.literal("Questions first. Sneak and right-click to arrest somebody."), true);
            return 0;
        }

        @Override
        void use(ServerPlayer p, Entity e) {
            if (!(e instanceof SceneMage m)) return;
            var who = file.suspects().get(m.part);
            if (!p.isShiftKeyDown()) {
                p.sendSystemMessage(Component.literal(who.title() + ": ").withStyle(ChatFormatting.GOLD).append(Component.literal("\"" + who.words() + "\"").withStyle(ChatFormatting.WHITE)));
                sound(m.blockPosition(), SoundEvents.VILLAGER_AMBIENT, .9f + m.part * .15f);
                return;
            }
            var culprit = file.suspects().get(file.culprit());
            if (m.part == file.culprit()) {
                say(who.title() + ": \"Fine. You are better than they said. But you still have to catch me!\"", ChatFormatting.GREEN);
                sound(m.blockPosition(), SoundEvents.BELL_BLOCK, 1.3f);
            } else {
                sloppy();
                say("It wasn't the " + who.title() + ". While everybody argues, the " + culprit.title() + " laughs and runs.", ChatFormatting.RED);
                sound(m.blockPosition(), SoundEvents.VILLAGER_NO, .8f);
            }
            for (var x : here) puff(x, ParticleTypes.POOF, 14);
            advance(1);
            over = true;
        }
    }

    // ---- a prisoner to deliver ----

    /** A prisoner walks along to the prison wagon, tries to slip away, and has friends on the road. */
    private static final class Escort extends Scene {
        private SceneMage prisoner;
        private BlockPos wagon;
        private double way;
        private int waves, fleeing, calm;

        Escort(ServerPlayer p, Quest q, int step, Task t, int done) {
            super(p, q, step, t, done);
        }

        @Override
        boolean begin(ServerPlayer p) {
            for (double far = 90; far >= 45 && wagon == null; far -= 15) wagon = spot(level, at, far - 15, far, false);
            var by = spot(level, at, 2, 5, true);
            if (wagon == null || by == null) return false;
            way = Math.sqrt(wagon.distSqr(at));
            prisoner = person("prisoner_rags", "", t.name().isBlank() ? "Prisoner" : t.name(), ChatFormatting.GOLD, by, 0);
            prop(dark ? "minecraft:black_banner" : "minecraft:light_blue_banner", 1.6f, dark ? "Hideout" : "Prison Wagon", wagon, 1);
            say(dark ? "The chains are off! Bring your friend to the hideout, " + Math.round(way) + " blocks from here. Right-click them if they lose their nerve."
                    : "Bring the prisoner to the prison wagon, " + Math.round(way) + " blocks from here. Right-click them when they try to run.", ChatFormatting.AQUA);
            calm = 160;
            return true;
        }

        @Override
        BlockPos middle() {
            return prisoner == null ? at : prisoner.blockPosition();
        }

        @Override
        BlockPos goal(ServerPlayer p) {
            return fleeing > 0 ? prisoner.blockPosition() : wagon;
        }

        @Override
        void tick(ServerPlayer p) {
            super.tick(p);
            if (prisoner.isRemoved()) {
                over = true;
                return;
            }
            double left = Math.sqrt(prisoner.blockPosition().distSqr(wagon)), behind = prisoner.distanceTo(p);
            boolean fight = fighting();
            if (left < 7 && !fight && fleeing <= 0) {
                say(dark ? "Old friends pull them inside. \"You really came! Drinks for everybody!\"" : "The Rune Knights at the wagon take over. \"Good work. This one won't get out again.\"", ChatFormatting.GREEN);
                puff(prisoner, ParticleTypes.ENCHANT, 40);
                sound(prisoner.blockPosition(), SoundEvents.IRON_DOOR_CLOSE, .8f);
                advance(1);
                over = true;
                return;
            }
            if (waves < 2 && left < way * (waves == 0 ? .66 : .33)) {
                waves++;
                call(p, foe(q, waves), 2 + Math.min(3, q.rating() / 80), prisoner.blockPosition(), 10, 20);
                say(dark ? waves == 1 ? "\"Halt, in the name of the Magic Council!\"" : "\"They must not reach the hideout! Charge!\"" : waves == 1 ? "\"There they are! Get our friend back!\"" : "\"Last chance! Stop them before the wagon!\"", ChatFormatting.RED);
                sound(prisoner.blockPosition(), SoundEvents.RAID_HORN.value(), 1.3f);
            }
            if (fleeing > 0) {
                fleeing -= STEP;
                var away = prisoner.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(9);
                if (prisoner.getNavigation().isDone()) prisoner.getNavigation().moveTo(prisoner.getX() + away.x, prisoner.getY(), prisoner.getZ() + away.z, 1.05);
                if (fleeing <= 0) {
                    sloppy();
                    say(dark ? "They come back, pale, after shouting your name through half of Brightmarch. That will be in the newspaper." : "The prisoner stumbles, and a passing patrol brings them back. That will be in the report.", ChatFormatting.RED);
                    calm = 300;
                    back(p);
                }
                return;
            }
            if (behind > 30) back(p);
            else if (behind > 3.5) prisoner.getNavigation().moveTo(p, fight ? .9 : behind > 9 ? 1.45 : 1.2);
            else prisoner.getNavigation().stop();
            if (calm > 0) calm -= STEP;
            else if (!fight && left > 16 && level.random.nextInt(45) == 0) {
                fleeing = 20 * 14;
                prisoner.getNavigation().stop();
                say(dark ? "\"I hear boots! I can't do this!\" Your friend panics. Catch them and right-click." : "The prisoner makes a run for it! Catch them and right-click.", ChatFormatting.RED);
                sound(prisoner.blockPosition(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), 1.4f);
            }
        }

        private void back(ServerPlayer p) {
            puff(prisoner, ParticleTypes.POOF, 10);
            prisoner.teleportTo(p.getX(), p.getY(), p.getZ());
        }

        @Override
        void use(ServerPlayer p, Entity e) {
            if (e != prisoner) return;
            if (fleeing > 0) {
                fleeing = 0;
                calm = 260;
                prisoner.getNavigation().stop();
                say(dark ? "\"Sorry. Sorry! I am calm. Lead the way.\"" : "Caught! \"You can't blame me for trying.\"", ChatFormatting.GREEN);
                sound(prisoner.blockPosition(), SoundEvents.CHAIN_PLACE, 1);
                return;
            }
            String[] talk = dark ? new String[]{"Fresh air! I had forgotten what it smells like. Horses, mostly.", "Do we have a plan? Tell me we have a plan.", "Not so loud. Knights have ears. Under the helmets.", "I dug a tunnel for two years. It came out in the kitchen."} : new String[]{"I want a lawyer. And a sandwich.", "My friends will come. You'll see.", "Do you know who I am? No? Good.", "How much do they pay you? I pay double.", "It wasn't me. Fine, it was. But it was funny."};
            p.sendSystemMessage(Component.literal(prisoner.getName().getString() + ": ").withStyle(ChatFormatting.GOLD).append(Component.literal("\"" + talk[level.random.nextInt(talk.length)] + "\"").withStyle(ChatFormatting.WHITE)));
        }
    }

    /** Whose friends come: always the same kind for a mission. */
    private static QuestGen.Foe foe(Quest q, int salt) {
        if (DarkJobs.crooked(q.id())) return KNIGHTS.get(Math.floorMod(salt, KNIGHTS.size()));
        int n = QuestGen.CROOKS.size();
        double middle = Math.min(1, q.rating() / 450.) * (n - 1);
        return QuestGen.CROOKS.get(Math.clamp(Math.round(middle) + Math.floorMod(q.id().hashCode() + salt, 3) - 1, 0, n - 1));
    }

    // ---- undercover ----

    /** A place with guards who look about. Whoever they see too much of is found out, and then it is a fight. */
    private abstract static class Guarded extends Scene {
        private final Map<SceneMage, BlockPos> posts = new HashMap<>();
        double notice;
        boolean alarm;

        Guarded(ServerPlayer p, Quest q, int step, Task t, int done) {
            super(p, q, step, t, done);
        }

        /** Somebody who walks about near a spot and looks. */
        final void guard(BlockPos post, double from, double to, int part) {
            var at = spot(level, post, from, to, false);
            if (at == null) return;
            var kind = foe(q, part);
            boolean plain = kind.look().isEmpty();
            posts.put(person(plain ? "dark_guild_brawler" : kind.look(), plain ? "hood" : kind.extra(), dark ? "Rune Knight" : "Dark Guild Guard", dark ? ChatFormatting.AQUA : ChatFormatting.DARK_PURPLE, at, 100 + part), post);
        }

        /** The guards walk and look. Shows how much they wonder to whoever is within {@code near} of a spot. */
        final void watch(ServerPlayer p, BlockPos middle, double near, double walk) {
            double more = 0;
            for (var e : posts.entrySet()) {
                var m = e.getKey();
                if (m.isRemoved()) continue;
                if (m.getNavigation().isDone() && level.random.nextInt(16) == 0) {
                    var to = spot(level, e.getValue(), 0, walk, false);
                    if (to != null) m.getNavigation().moveTo(to.getX(), to.getY(), to.getZ(), .7);
                }
                for (var x : Party.nearby(p)) more = Math.max(more, QuestSceneRules.notice(m.distanceTo(x), facing(m, x), m.hasLineOfSight(x), x.isShiftKeyDown(), x.isSprinting(), Casting.windingUp(x)));
            }
            notice = Math.max(0, notice + (more > 0 ? more : -1.2));
            if (notice >= 100) {
                raise(p);
                return;
            }
            if (p.distanceToSqr(Vec3.atCenterOf(middle)) < near * near) {
                int full = (int) (notice / 10);
                bar("Suspicion " + "█".repeat(full) + "░".repeat(10 - full) + (more > 4 ? "  They are looking at you!" : ""));
            }
        }

        private static double facing(SceneMage m, ServerPlayer p) {
            var to = p.position().subtract(m.position()).multiply(1, 0, 1).normalize();
            return Vec3.directionFromRotation(0, m.getYHeadRot()).dot(to);
        }

        final void raise(ServerPlayer p) {
            if (alarm) return;
            alarm = true;
            sloppy();
            say(dark ? "\"You there! What have you got? KNIGHTS, TO ME!\" Now they know your face." : "\"That's no friend of ours. Get them!\" The hood didn't fool everybody.", ChatFormatting.RED);
            sound(p.blockPosition(), SoundEvents.RAID_HORN.value(), 1);
            // those who are close enough come running; the others stay out of it
            var near = posts.keySet().stream().filter(m -> !m.isRemoved()).min(java.util.Comparator.comparingDouble(m -> m.distanceToSqr(p))).orElse(null);
            for (var m : posts.keySet()) {
                here.remove(m);
                m.discard();
            }
            call(p, foe(q, 0), Math.max(3, posts.size()), near == null ? p.blockPosition() : near.blockPosition(), 0, 10);
            posts.clear();
        }

        @Override
        float hurt(SceneMage m, DamageSource source, float amount) {
            if (!alarm && QuestFoes.player(source.getEntity()) instanceof ServerPlayer p && mine(p)) raise(p);
            return 0;
        }

        /** Somebody spoke to a guard, which is never clever. */
        final void chat(ServerPlayer p) {
            p.sendSystemMessage(Component.literal(dark ? "Rune Knight: " : "Dark Guild Guard: ").withStyle(dark ? ChatFormatting.AQUA : ChatFormatting.DARK_PURPLE)
                    .append(Component.literal(dark ? "\"Good evening, citizen. Nice hood. Why the hood?\"" : "\"New here? Then don't stand about.\"").withStyle(ChatFormatting.WHITE)));
            notice += 8;
        }

        final boolean busy(ServerPlayer p) {
            if (!alarm || !fighting()) return false;
            p.displayClientMessage(Component.literal("Not while they are after you."), true);
            return true;
        }
    }

    /** A camp and papers to take from it. */
    private static final class Sneak extends Guarded {
        private BlockPos camp;

        Sneak(ServerPlayer p, Quest q, int step, Task t, int done) {
            super(p, q, step, t, done);
        }

        @Override
        boolean begin(ServerPlayer p) {
            camp = spot(level, at, 28, 42, false);
            if (camp == null) camp = spot(level, at, 20, 30, false);
            if (camp == null) return false;
            for (int i = done; i < t.need(); i++) {
                var at = spot(level, camp, i == 0 ? 0 : 5, i == 0 ? 3 : 10, false);
                if (at == null) return false;
                prop(i % 2 == 0 ? "minecraft:writable_book" : "minecraft:map", 1, "", at, i);
            }
            for (int i = 0; i < 5; i++) guard(camp, 3, 12, i);
            say((dark ? "The Rune Knights have made camp ahead. Take " : "You pull a dark guild's hood over your face. Take ") + (t.need() - done)
                    + " papers from the camp: keep out of the guards' sight, sneak, don't run and use no magic.", ChatFormatting.AQUA);
            return true;
        }

        @Override
        BlockPos middle() {
            return camp == null ? at : camp;
        }

        @Override
        BlockPos goal(ServerPlayer p) {
            Entity best = null;
            for (var e : here) if (e instanceof SceneProp && !e.isRemoved() && (best == null || e.distanceToSqr(p) < best.distanceToSqr(p))) best = e;
            return best == null ? camp : best.blockPosition();
        }

        @Override
        void tick(ServerPlayer p) {
            super.tick(p);
            if (!alarm) watch(p, camp, 30, 12);
        }

        @Override
        void use(ServerPlayer p, Entity e) {
            if (!(e instanceof SceneProp)) {
                chat(p);
                return;
            }
            if (busy(p)) return;
            here.remove(e);
            puff(e, ParticleTypes.ENCHANT, 16);
            e.discard();
            sound(e.blockPosition(), SoundEvents.BOOK_PAGE_TURN, 1);
            advance(1);
            if (here.stream().anyMatch(x -> x instanceof SceneProp)) return;
            if (!alarm) say("You have it all, and nobody will ever know who took it.", ChatFormatting.GREEN);
            over = true;
        }
    }

    // ---- goods to smuggle ----

    /** Something heavy to carry to a boat, with patrols on the way. They only care about whoever carries it. */
    private static final class Smuggle extends Guarded {
        private SceneProp crate;
        private BlockPos boat;
        private @Nullable UUID carrier;

        Smuggle(ServerPlayer p, Quest q, int step, Task t, int done) {
            super(p, q, step, t, done);
        }

        @Override
        boolean begin(ServerPlayer p) {
            for (double far = 95; far >= 50 && boat == null; far -= 15) boat = spot(level, at, far - 15, far, false);
            var by = spot(level, at, 3, 8, true);
            if (boat == null || by == null) return false;
            crate = prop(t.extra().isBlank() ? "minecraft:barrel" : t.extra(), 1.6f, t.name(), by, 0);
            prop("minecraft:dark_oak_boat", 2, "Smugglers' Boat", boat, 1);
            for (int i = 0; i < 5; i++) {
                double way = .3 + i * .15;
                guard(BlockPos.containing(at.getX() + (boat.getX() - at.getX()) * way, at.getY(), at.getZ() + (boat.getZ() - at.getZ()) * way), 2, 12, i);
            }
            say("Pick up the " + t.name() + " and bring it to the smugglers' boat, " + Math.round(Math.sqrt(boat.distSqr(at)))
                    + " blocks from here. Patrols look at everybody who carries something: go round them, sneak past, use no magic.", ChatFormatting.AQUA);
            return true;
        }

        private @Nullable ServerPlayer carrier() {
            return carrier == null ? null : level.getPlayerByUUID(carrier) instanceof ServerPlayer c && c.isAlive() ? c : null;
        }

        @Override
        BlockPos middle() {
            var c = carrier();
            return c != null ? c.blockPosition() : crate == null ? at : crate.blockPosition();
        }

        @Override
        BlockPos goal(ServerPlayer p) {
            return carrier == null ? crate.blockPosition() : boat;
        }

        @Override
        void tick(ServerPlayer p) {
            super.tick(p);
            if (carrier == null) return;
            var c = carrier();
            if (c == null) {                                                 // back where it was taken from
                carrier = null;
                crate = prop(t.extra().isBlank() ? "minecraft:barrel" : t.extra(), 1.6f, t.name(), crate.blockPosition(), 0);
                return;
            }
            if (age % 8 == 0) puff(c, ParticleTypes.CRIT, 2);
            if (!alarm) watch(c, c.blockPosition(), 200, 9);
            if (over || c.distanceToSqr(Vec3.atBottomCenterOf(boat)) > 5 * 5 || alarm && fighting()) return;
            say(alarm ? "\"Did you have to bring half the army?\" The boat pushes off in a hurry." : "The boat slips away without a light. Nobody saw a thing.", alarm ? ChatFormatting.YELLOW : ChatFormatting.GREEN);
            sound(boat, SoundEvents.GENERIC_SPLASH, .8f);
            advance(1);
            over = true;
        }

        @Override
        void use(ServerPlayer p, Entity e) {
            if (!(e instanceof SceneProp)) {
                chat(p);
                return;
            }
            if (e != crate) {
                p.displayClientMessage(Component.literal(carrier == null ? "\"Where is the cargo?\"" : "\"Quick, over here!\""), true);
                return;
            }
            if (carrier != null || busy(p)) return;
            carrier = p.getUUID();
            here.remove(crate);
            crate.discard();
            sound(p.blockPosition(), SoundEvents.BARREL_CLOSE, .8f);
            say(p.getGameProfile().getName() + " carries the " + t.name() + ". To the boat!", ChatFormatting.YELLOW);
        }
    }

    // ---- a lock to crack ----

    /** Three tumblers. A needle runs along the lock, and a right-click has to catch it in the light part, which gets narrower. */
    private static final class Vault extends Scene {
        private BlockPos door;
        private int turned, slips;

        Vault(ServerPlayer p, Quest q, int step, Task t, int done) {
            super(p, q, step, t, done);
            turned = done;
        }

        @Override
        boolean begin(ServerPlayer p) {
            door = spot(level, at, 5, 14, true);
            if (door == null) return false;
            prop("minecraft:vault", 2, "Locked", door, 0);
            say("Stand at the lock and listen. Right-click when the needle is in the green: " + (t.need() - turned) + " times. Slip three times and somebody hears it.", ChatFormatting.AQUA);
            return true;
        }

        boolean ripe() {
            return !fighting() && QuestSceneRules.opens(q.id().hashCode(), turned, age);
        }

        @Override
        void tick(ServerPlayer p) {
            super.tick(p);
            if (fighting() || p.distanceToSqr(Vec3.atBottomCenterOf(door)) > 7 * 7) return;
            int needle = QuestSceneRules.needle(turned, age), green = QuestSceneRules.green(q.id().hashCode(), turned), wide = QuestSceneRules.wide(turned);
            var line = Component.empty();
            for (int i = 0; i <= QuestSceneRules.LOCK; i++) {
                boolean in = i >= green && i < green + wide;
                line.append(Component.literal(i == needle ? "█" : "▒").withStyle(i == needle ? in ? ChatFormatting.WHITE : ChatFormatting.GOLD : in ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
            }
            bar(line.append(Component.literal("  " + (turned + 1) + "/" + t.need()).withStyle(ChatFormatting.GRAY)));
            if (needle == green) level.playSound(null, door, SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, .5f, 1.6f);
        }

        @Override
        void use(ServerPlayer p, Entity e) {
            if (fighting()) {
                p.displayClientMessage(Component.literal("Not while they are after you."), true);
                return;
            }
            if (ripe()) {
                turned++;
                sound(door, SoundEvents.IRON_TRAPDOOR_OPEN, .7f + turned * .2f);
                puff(e, ParticleTypes.WAX_ON, 14);
                if (turned >= t.need()) {
                    say(slips == 0 ? "It swings open without a sound. An artist at work." : "It swings open. Grab it all and go!", ChatFormatting.GREEN);
                    puff(e, ParticleTypes.TOTEM_OF_UNDYING, 40);
                    over = true;
                }
                advance(1);
                return;
            }
            slips++;
            sound(door, SoundEvents.ANVIL_LAND, 1.6f);
            if (slips < 3) {
                say("CLANG! " + (slips == 1 ? "Quiet!" : "Once more and they will hear it."), ChatFormatting.RED);
                return;
            }
            slips = 0;
            sloppy();
            say("CLANG! \"Who's there?\" The guards are awake.", ChatFormatting.RED);
            sound(door, SoundEvents.BELL_BLOCK, 1);
            call(p, foe(q, 1), 3 + Math.min(2, q.rating() / 150), door, 8, 16);
        }
    }

    // ---- a relic to seal ----

    /** A banned thing wakes up. Somebody has to stand in its circle until the seal holds, whatever comes. */
    private static final class Seal extends Scene {
        private static final double WIDE = 6;
        private BlockPos relic;
        private int held, waves;

        Seal(ServerPlayer p, Quest q, int step, Task t, int done) {
            super(p, q, step, t, done);
        }

        @Override
        boolean begin(ServerPlayer p) {
            relic = spot(level, at, 8, 20, true);
            if (relic == null) return false;
            prop(t.extra().isBlank() ? "minecraft:echo_shard" : t.extra(), 1.8f, t.name(), relic, 0);
            boolean drum = "Drum Site".equals(t.name());
            say(drum
                    ? "Hold the circle round the Drum Site until the drumming stops. Expect guards."
                    : "Stand in the circle round the " + t.name() + " until the seal holds. It won't like that.", ChatFormatting.AQUA);
            return true;
        }

        @Override
        void tick(ServerPlayer p) {
            super.tick(p);
            boolean in = false;
            for (var m : Party.nearby(p)) in |= mine(m) && m.distanceToSqr(Vec3.atBottomCenterOf(relic)) < WIDE * WIDE;
            int all = QuestSceneRules.SEAL;
            held = Math.clamp(held + (in ? STEP : -STEP / 2), 0, all);
            for (int i = 0; i < 10; i++) {
                double a = (age * .02 + i / 10.) * Math.PI * 2;
                level.sendParticles(in ? ParticleTypes.END_ROD : ParticleTypes.SMOKE, relic.getX() + .5 + Math.cos(a) * WIDE, relic.getY() + .15, relic.getZ() + .5 + Math.sin(a) * WIDE, 1, 0, 0, 0, 0);
            }
            if (in && waves < 3 && held >= all * (.08 + waves * .3)) {
                waves++;
                call(p, waves == 2 ? QuestGen.BEASTS.get(Math.min(QuestGen.BEASTS.size() - 1, q.rating() / 70)) : QuestGen.CROOKS.get(6), 2 + waves / 2 + Math.min(2, q.rating() / 150), relic, 9, 16);
                sound(relic, SoundEvents.WARDEN_HEARTBEAT, .6f);
            }
            int full = held * 10 / all;
            if (held > 0 || in) bar("Seal " + "█".repeat(full) + "░".repeat(10 - full) + (in ? "" : "  Back into the circle!"));
            if (held < all) return;
            boolean drum = "Drum Site".equals(t.name());
            say(drum
                    ? "The Drum Site falls silent. The ground steadies."
                    : "The runes close, and the " + t.name() + " goes quiet. The Council will keep it where nobody finds it.", ChatFormatting.GREEN);
            for (var e : here) puff(e, ParticleTypes.ENCHANT, 80);
            sound(relic, SoundEvents.BEACON_DEACTIVATE, 1);
            advance(1);
            over = true;
        }

        @Override
        BlockPos goal(ServerPlayer p) {
            return relic;
        }
    }

    // ---- wanted alive ----

    /** People on the run. Beaten, they go down on their knees, and a right-click puts the cuffs on. */
    private static final class Arrest extends Scene {
        private static final String[] NAMES = {"Escaped Convict", "Runaway Smuggler", "Wanted Swindler", "Fugitive Mage", "Jailbreaker", "Coach Robber"};

        Arrest(ServerPlayer p, Quest q, int step, Task t, int done) {
            super(p, q, step, t, done);
        }

        @Override
        boolean begin(ServerPlayer p) {
            for (int i = done; i < t.need(); i++) if (!one(p, i)) return false;
            int n = t.need() - done;
            say((n == 1 ? "One is" : n + " are") + " hiding close by. Bring them in alive: beat them, then right-click to put the cuffs on.", ChatFormatting.AQUA);
            return true;
        }

        private boolean one(ServerPlayer p, int i) {
            var at = spot(level, this.at, 14, 34, false);
            if (at == null) return false;
            var kind = foe(q, i);
            boolean boss = t.role() != Role.MINION;
            String look = !t.look().isBlank() ? t.look() : kind.look().isEmpty() ? i % 2 == 0 ? "silver_key_thief" : "cult_raider" : kind.look();
            var e = person(look, t.look().isBlank() ? kind.extra() : t.extra(), t.name().isBlank() ? NAMES[Math.floorMod(q.id().hashCode() + i, NAMES.length)] : t.name(), boss ? ChatFormatting.RED : ChatFormatting.GOLD, at, i);
            var tag = PlayerStore.INSTANCE.extra(e);
            tag.putString(Quests.FOE_QUEST, q.id());
            tag.putUUID(Quests.FOE_OWNER, owner);
            StoryFights.armQuest(e, Quests.foeRating(p, q), t.role(), Party.nearby(p).size());
            QuestFoeAi.track(e, t.role(), t.style().isBlank() ? kind.style() : t.style());
            return true;
        }

        private boolean runs(SceneMage m) {
            return t.role() == Role.MINION && m.part % 2 == 1;
        }

        @Override
        void tick(ServerPlayer p) {
            super.tick(p);
            for (var e : here) {
                if (!(e instanceof SceneMage m) || m.beaten) continue;
                if (!m.isAlive()) continue;
                if (m.getHealth() <= m.getMaxHealth() * QuestSceneRules.GIVES_UP) {
                    kneel(m);
                    continue;
                }
                double far = m.distanceTo(p);
                if (runs(m)) {                                               // every other one would rather run than fight
                    m.setTarget(far < 4 ? p : null);
                    if (far < 13 && m.getNavigation().isDone() && m.distanceToSqr(Vec3.atCenterOf(at)) < 48 * 48) {
                        var away = m.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(10);
                        m.getNavigation().moveTo(m.getX() + away.x, m.getY(), m.getZ() + away.z, 1.15);
                    }
                } else if (m.getTarget() == null && far < 16 && !p.isCreative()) m.setTarget(p);
            }
            for (var e : List.copyOf(here)) if (e.isRemoved() || !e.isAlive()) {       // fell off a cliff: another one turns up
                here.remove(e);
                e.discard();
                if (!one(p, e instanceof SceneMage m ? m.part : 0)) over = true;
            }
        }

        private void kneel(SceneMage m) {
            m.beaten = true;
            m.setTarget(null);
            m.getNavigation().stop();
            m.setNoAi(true);
            m.setPose(Pose.CROUCHING);
            m.setGlowingTag(true);
            m.setCustomName(Component.literal("Gives up: right-click to arrest").withStyle(ChatFormatting.GREEN));
            puff(m, ParticleTypes.LARGE_SMOKE, 8);
            sound(m.blockPosition(), SoundEvents.PLAYER_HURT, .8f);
        }

        @Override
        float hurt(SceneMage m, DamageSource source, float amount) {
            var p = QuestFoes.player(source.getEntity());
            if (m.beaten) {
                if (p != null) p.displayClientMessage(Component.literal("They have given up. Right-click to put the cuffs on."), true);
                return 0;
            }
            if (p != null && !mine(p)) return 0;
            return (float) Math.min(amount, Math.max(0, m.getHealth() - 1));
        }

        @Override
        void use(ServerPlayer p, Entity e) {
            if (!(e instanceof SceneMage m)) return;
            if (!m.beaten) {
                p.displayClientMessage(Component.literal("Not without a fight!"), true);
                return;
            }
            here.remove(m);
            puff(m, ParticleTypes.ENCHANT, 50);
            sound(m.blockPosition(), SoundEvents.CHAIN_PLACE, .8f);
            m.discard();
            say("In the name of the Magic Council, you are under arrest.", ChatFormatting.AQUA);
            advance(1);
            if (here.isEmpty()) over = true;
        }
    }

    // ---- somebody to bring home ----

    /**
     * Somebody is held by crooks: beat the guards, untie them, and see them to the camp through two ambushes. Unlike a
     * prisoner they never run, and nothing can hurt them. The task's {@code name} and {@code look} are the captive's.
     */
    private static final class Rescue extends Scene {
        private static final String[] TALK = {"I knew somebody would come. I didn't know it would be this loud.", "Behind you! Sorry. That was a tree.",
                "They took my boots. Who takes boots?", "When I am home I'll tell everybody your name.", "Is it far? No, don't tell me. Just keep walking."};
        private SceneMage captive;
        private BlockPos camp;
        private double way;
        private int waves;
        private boolean free;

        Rescue(ServerPlayer p, Quest q, int step, Task t, int done) {
            super(p, q, step, t, done);
        }

        @Override
        boolean begin(ServerPlayer p) {
            var post = spot(level, at, 14, 26, false);
            if (post == null) return false;
            for (double far = 70; far >= 40 && camp == null; far -= 15) camp = spot(level, post, far - 15, far, false);
            if (camp == null) return false;
            way = Math.sqrt(camp.distSqr(post));
            captive = person(t.look().isBlank() ? "townsfolk" : t.look(), t.look().isBlank() ? "" : t.extra(), name(), ChatFormatting.GREEN, post, 0);
            captive.setPose(Pose.CROUCHING);
            captive.setGlowingTag(true);
            call(p, foe(q, 0), 3 + Math.min(2, q.rating() / 150), post, 2, 6);
            say(name() + " is held close by. Beat the guards, then right-click to cut the ropes.", ChatFormatting.AQUA);
            return true;
        }

        private String name() {
            return t.name().isBlank() ? "Captive" : t.name();
        }

        @Override
        BlockPos middle() {
            return captive == null ? at : captive.blockPosition();
        }

        @Override
        BlockPos goal(ServerPlayer p) {
            return free ? camp : captive.blockPosition();
        }

        @Override
        void tick(ServerPlayer p) {
            super.tick(p);
            if (captive.isRemoved()) {
                over = true;
                return;
            }
            boolean fight = fighting();
            if (!free) return;
            double left = Math.sqrt(captive.blockPosition().distSqr(camp)), behind = captive.distanceTo(p);
            if (left < 7 && !fight) {
                say(name() + " is safe. \"I won't forget this. Not one bit of it.\"", ChatFormatting.GREEN);
                puff(captive, ParticleTypes.HAPPY_VILLAGER, 30);
                sound(captive.blockPosition(), SoundEvents.PLAYER_LEVELUP, 1.2f);
                advance(1);
                over = true;
                return;
            }
            if (waves < 2 && left < way * (waves == 0 ? .66 : .33)) {
                waves++;
                call(p, foe(q, waves), 2 + Math.min(3, q.rating() / 80), captive.blockPosition(), 9, 18);
                say(waves == 1 ? "\"They are getting away! After them!\"" : "\"Not another step! Nobody walks out on us!\"", ChatFormatting.RED);
                sound(captive.blockPosition(), SoundEvents.RAID_HORN.value(), 1.2f);
            }
            if (behind > 30) {
                puff(captive, ParticleTypes.POOF, 10);
                captive.teleportTo(p.getX(), p.getY(), p.getZ());
            } else if (behind > 3.5) captive.getNavigation().moveTo(p, fight ? .9 : behind > 9 ? 1.45 : 1.2);
            else captive.getNavigation().stop();
        }

        @Override
        float hurt(SceneMage m, DamageSource source, float amount) {
            return 0;
        }

        @Override
        void use(ServerPlayer p, Entity e) {
            if (e != captive) return;
            if (free) {
                p.sendSystemMessage(Component.literal(name() + ": ").withStyle(ChatFormatting.GOLD).append(Component.literal("\"" + TALK[level.random.nextInt(TALK.length)] + "\"").withStyle(ChatFormatting.WHITE)));
                return;
            }
            if (fighting()) {
                p.displayClientMessage(Component.literal("Not while the guards are standing!"), true);
                return;
            }
            free = true;
            captive.setPose(Pose.STANDING);
            prop("minecraft:lime_banner", 1.6f, "Safe Camp", camp, 1);
            sound(captive.blockPosition(), SoundEvents.SHEEP_SHEAR, 1);
            say("The ropes fall. Bring " + name() + " to the camp, " + Math.round(way) + " blocks from here.", ChatFormatting.AQUA);
        }
    }

    // ---- standing your ground ----

    /**
     * A place to defend against as many waves as the task counts. In {@code hold} they are crooks, in {@code horde} beasts:
     * the kind {@code look} names, or whatever fits the rating. A task with a {@code name} brings that leader in the last wave.
     * Whoever leaves the ring for too long loses the ground, and the wave comes again.
     */
    private static final class Hold extends Scene {
        private static final double WIDE = 22;
        private final boolean beasts;
        private BlockPos post;
        private int wave, pause = 60, gone;
        private boolean out;

        Hold(ServerPlayer p, Quest q, int step, Task t, int done) {
            super(p, q, step, t, done);
            beasts = t.target().equals("horde");
            wave = done;
        }

        @Override
        boolean begin(ServerPlayer p) {
            post = spot(level, at, 3, 12, true);
            if (post == null) return false;
            prop(beasts ? "minecraft:campfire" : "minecraft:light_blue_banner", 1.8f, "Hold this ground", post, 0);
            int n = t.need() - done;
            say((n == 1 ? "One wave is" : n + " waves are") + " coming. Hold the ground round the marker.", ChatFormatting.AQUA);
            return true;
        }

        @Override
        BlockPos middle() {
            return post == null ? at : post;
        }

        @Override
        BlockPos goal(ServerPlayer p) {
            var near = foes.stream().filter(LivingEntity::isAlive).min(java.util.Comparator.comparingDouble(f -> f.distanceToSqr(p)));
            return near.map(Entity::blockPosition).orElse(post);
        }

        private QuestGen.Foe kind() {
            if (!beasts) return foe(q, wave);
            for (var b : QuestGen.BEASTS) if (b.mob().equals("arcaneguilds:" + t.look())) return b;
            return QuestGen.BEASTS.get(Math.min(QuestGen.BEASTS.size() - 1, q.rating() / 45 + wave % 2));
        }

        private void send(ServerPlayer p) {
            boolean last = wave == t.need() - 1;
            call(p, kind(), 3 + Math.min(3, wave) + Math.min(2, q.rating() / 200), post, 10, 18);
            if (last && !t.name().isBlank()) leader(p);
            if (foes.isEmpty()) {                                            // no room for them just now
                pause = 40;
                return;
            }
            out = true;
            say(last ? t.name().isBlank() ? "The last wave! Give it everything!" : t.name() + " joins the last wave!" : "Wave " + (wave + 1) + " of " + t.need() + "!", ChatFormatting.RED);
            sound(post, SoundEvents.RAID_HORN.value(), last ? .8f : 1.1f);
        }

        private void leader(ServerPlayer p) {
            var where = spot(level, post, 10, 16, false);
            if (where == null) where = post;
            var k = kind();
            var role = t.role() == Role.MINION ? Role.MINIBOSS : t.role();
            var chief = new Task(TaskType.DEFEAT, beasts ? k.mob() : "arcaneguilds:story_mage", 1, "", t.name(), role, "", t.scale() == 1 ? beasts ? k.size() : 1.2 : t.scale(),
                    t.tint(), "", t.style(), false, beasts ? "" : t.look().isBlank() ? "dark_guild_brawler" : t.look(), beasts ? "" : t.extra());
            var foe = Quests.spawnFoe(level, chief, q, owner, where);
            if (foe == null) return;
            StoryFights.armQuest(foe, Quests.foeRating(p, q), role, Party.nearby(p).size());
            foes.add(foe);
        }

        @Override
        void tick(ServerPlayer p) {
            super.tick(p);
            boolean in = false;
            for (var m : Party.nearby(p)) in |= mine(m) && m.isAlive() && m.distanceToSqr(Vec3.atBottomCenterOf(post)) < WIDE * WIDE;
            for (int i = 0; i < 12; i++) {
                double a = (age * .01 + i / 12.) * Math.PI * 2;
                level.sendParticles(in ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.SMOKE, post.getX() + .5 + Math.cos(a) * WIDE / 2, post.getY() + .2, post.getZ() + .5 + Math.sin(a) * WIDE / 2, 1, 0, 0, 0, 0);
            }
            gone = in ? 0 : gone + STEP;
            if (gone > 20 * 12) {
                gone = 0;
                foes.forEach(Entity::discard);
                foes.clear();
                if (out) say("The ground is lost. Get back to the marker, they will come again.", ChatFormatting.RED);
                out = false;
                pause = 100;
                return;
            }
            if (!in) {
                bar("Back to the marker! " + Math.max(0, 12 - gone / 20));
                return;
            }
            if (!out) {
                if ((pause -= STEP) <= 0) send(p);
                return;
            }
            if (fighting()) {
                bar("Wave " + (wave + 1) + " of " + t.need() + ": " + foes.size() + (foes.size() == 1 ? " foe left" : " foes left"));
                return;
            }
            out = false;
            pause = 80;
            wave++;
            advance(1);
            if (wave < t.need()) return;
            say("They break and run. The ground is yours.", ChatFormatting.GREEN);
            sound(post, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1);
            for (var e : here) puff(e, ParticleTypes.TOTEM_OF_UNDYING, 60);
            over = true;
        }
    }

    // ---- evidence on fire ----

    /** Crates to carry off before the fire has them. */
    private static final class Crates extends Scene {
        private int left = QuestSceneRules.FIRE;

        Crates(ServerPlayer p, Quest q, int step, Task t, int done) {
            super(p, q, step, t, done);
        }

        @Override
        boolean begin(ServerPlayer p) {
            for (int i = done; i < t.need(); i++) {
                var at = spot(level, this.at, 6, 24, false);
                if (at == null) return false;
                prop(dark ? "minecraft:chest" : "minecraft:barrel", 1.7f, dark ? "Loot" : "Evidence", at, i);
            }
            say(dark ? "Somebody rang the bell! The Rune Knights are here in " + QuestSceneRules.FIRE / 20 + " seconds. Grab every crate." : "They set fire to the evidence! Save the crates: " + QuestSceneRules.FIRE / 20 + " seconds.", ChatFormatting.RED);
            sound(at, dark ? SoundEvents.BELL_BLOCK : SoundEvents.FIRECHARGE_USE, .8f);
            return true;
        }

        @Override
        void tick(ServerPlayer p) {
            super.tick(p);
            left -= STEP;
            if (!dark) for (var e : here) {
                puff(e, ParticleTypes.FLAME, 3);
                if (age % 12 == 0) puff(e, ParticleTypes.LARGE_SMOKE, 2);
            }
            if (left > 0) {
                bar((dark ? "They are coming: " : "Evidence burns: ") + (left / 20 + 1) + " s, " + here.size() + " left");
                return;
            }
            int lost = here.size();
            sloppy();
            for (var e : here) puff(e, dark ? ParticleTypes.POOF : ParticleTypes.LAVA, 14);
            say(lost + (lost == 1 ? " crate is" : " crates are") + (dark ? " back with its owner, and they saw your face." : " ash. The rest has to do."), ChatFormatting.RED);
            over = true;
            advance(lost);
        }

        @Override
        void use(ServerPlayer p, Entity e) {
            here.remove(e);
            puff(e, ParticleTypes.CLOUD, 14);
            e.discard();
            sound(e.blockPosition(), dark ? SoundEvents.CHEST_CLOSE : SoundEvents.FIRE_EXTINGUISH, 1.2f);
            if (here.isEmpty()) {
                say(dark ? "Not a crate left. When the knights arrive, they find an empty field." : "Everything is saved. The judges will have a lot to read.", ChatFormatting.GREEN);
                over = true;
            }
            advance(1);
        }
    }

    // ---- a captain's squad ----

    /** Captains of the Council don't fight alone: two Rune Knights come along on their missions. */
    private static final class Squad extends Scene {
        Squad(ServerPlayer p, Quest q) {
            super(p, q, -1, q.tasks().getFirst(), 0);
        }

        @Override
        boolean begin(ServerPlayer p) {
            for (int i = 0; i < 2; i++) {
                var at = spot(level, p.blockPosition(), 3, 8, false);
                if (at == null) continue;
                var k = person("rune_knight", i == 0 ? "helm,shoulder,tabard,glaive" : "helm,shoulder,tabard,sword", "Rune Knight of your squad", ChatFormatting.AQUA, at, i);
                Quests.scale(k, Quests.rating(p), Role.MINIBOSS);
                k.setHealth(k.getMaxHealth());
                puff(k, ParticleTypes.ENCHANT, 40);
            }
            return !here.isEmpty();
        }

        @Override
        boolean left(ServerPlayer p, long now) {
            return now - seen > 60;                                          // they go where the captain goes
        }

        @Override
        void tick(ServerPlayer p) {
            super.tick(p);
            here.removeIf(e -> !e.isAlive());
            var foes = level.getEntitiesOfClass(Mob.class, new AABB(p.blockPosition()).inflate(26), m -> m.isAlive() && PlayerStore.INSTANCE.extra(m).hasUUID(Quests.FOE_OWNER)
                    && owner.equals(PlayerStore.INSTANCE.extra(m).getUUID(Quests.FOE_OWNER)) && !(m instanceof SceneMage s && s.beaten));
            for (var e : here) {
                if (!(e instanceof SceneMage k)) continue;
                if (k.getTarget() == null || !k.getTarget().isAlive() || age % 100 == 0) {
                    LivingEntity best = null;
                    for (var f : foes) if (best == null || f.distanceToSqr(k) < best.distanceToSqr(k)) best = f;
                    k.setTarget(best);
                }
                if (k.getTarget() instanceof SceneMage s && s.beaten) k.setTarget(null);
                if (k.getTarget() != null) continue;
                double far = k.distanceTo(p);
                if (far > 34) k.teleportTo(p.getX(), p.getY(), p.getZ());
                else if (far > 6) k.getNavigation().moveTo(p, 1.25);
            }
        }

        @Override
        float hurt(SceneMage m, DamageSource source, float amount) {
            return source.getEntity() instanceof Mob || source.getEntity() == null ? amount : 0;
        }
    }

    /** Whether a mission step is one the squad comes along for: not where one has to stay unseen or ask questions. */
    private static boolean fight(Task t) {
        return t.type() == TaskType.DEFEAT || t.type() == TaskType.SCENE && Set.of("arrest", "seal", "escort").contains(t.target());
    }

    private static void squads(MinecraftServer server) {
        long now = server.getTickCount();
        for (var p : server.getPlayerList().getPlayers()) {
            String key = "squad|" + p.getUUID();
            var s = SCENES.get(key);
            String tracked = Quests.trackedStep(p);
            var q = tracked == null ? null : QuestCatalog.active().quest(tracked.substring(0, tracked.lastIndexOf('#')));
            int step = tracked == null ? -1 : Integer.parseInt(tracked.substring(tracked.lastIndexOf('#') + 1));
            boolean due = q != null && step >= 0 && CouncilMissions.tier(q.id()) >= 2 && fight(q.tasks().get(step)) && p.level().dimension() == Level.OVERWORLD
                    && !QuestWorld.calm(p.serverLevel(), p.blockPosition()) && Land.claimOwner(p.level(), p.blockPosition()) == null;
            if (s != null) {
                if (!due || s.here.isEmpty()) {
                    if (s.here.isEmpty()) SQUAD_READY.put(p.getUUID(), now + 20 * 60);
                    s.over = true;
                } else s.seen = now;
            } else if (due && now >= SQUAD_READY.getOrDefault(p.getUUID(), 0L)) {
                var fresh = new Squad(p, q);
                if (fresh.begin(p)) SCENES.put(key, fresh);
                SQUAD_READY.values().removeIf(at -> at < now);
                SQUAD_READY.put(p.getUUID(), now + 200);
            }
        }
    }
}
